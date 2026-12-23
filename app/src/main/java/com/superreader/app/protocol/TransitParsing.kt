package com.superreader.app.protocol

import com.superreader.app.data.TransitDatabase
import com.superreader.app.model.CardProtocol
import com.superreader.app.model.TransactionDirection
import com.superreader.app.model.TransactionInfo
import com.superreader.app.model.TransactionMode
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.abs

object TransitParsing {
    private val DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    fun parseWalletBalance(data: ByteArray): Long? {
        if (data.size < 4) return null
        val raw = Hex.long(data.copyOfRange(data.size - 4, data.size))
        return if (raw and 0x80000000L != 0L) {
            val low = raw and 0x7FFFFFFFL
            if (low <= 1_000_000L) low else raw - 0x1_0000_0000L
        } else {
            raw
        }
    }

    /**
     * 地方钱包（天府通、岭南通、CityUnion 的 80 5C 响应）首字节常是状态/预留，
     * 后 3 字节才是金额。首字节不是符号位，不能直接按 32 位有符号数解释。
     */
    fun parseLocalWalletBalance(data: ByteArray): Long? {
        if (data.size < 4) return null
        val tail = data.copyOfRange(data.size - 3, data.size)
        val unsigned = Hex.long(tail)
        val signed = unsigned - 0x1000000L
        return if (tail[0].toInt().and(0xFF) == 0xFF && signed > -100_000L) signed else unsigned
    }

    fun emvBalance(value: ByteArray?, exponent: Int = 2): Long? {
        if (value == null) return null
        val raw = when (value.size) {
            6 -> Hex.bcdLong(value)
            4 -> Hex.long(value)
            8 -> Hex.long(value.copyOfRange(4, 8))
            else -> null
        } ?: return null
        val power = 2 - exponent.coerceIn(0, 3)
        val scaled = if (power >= 0) {
            var result = raw
            repeat(power) { result *= 10 }
            result
        } else {
            var divisor = 1L
            repeat(-power) { divisor *= 10 }
            raw / divisor
        }
        return scaled
    }

    fun bcd(data: ByteArray, start: Int, end: Int): String {
        if (start < 0 || end > data.size || start >= end) return ""
        return Hex.bcd(data.copyOfRange(start, end))
    }

    fun parseFareRecord(
        data: ByteArray,
        protocol: CardProtocol,
        sfi: Int,
        index: Int,
        cardCityCode: String?,
        db: TransitDatabase?,
        journeyByTerminal: Map<String, TransactionInfo> = emptyMap()
    ): TransactionInfo? {
        if (data.size < 0x17) return null
        if (data.all { it.toInt() == 0 }) return null

        val amount = Hex.long(data.copyOfRange(5, 9))
        val type = data[9].toInt() and 0xFF
        val terminalBcd = bcd(data, 10, 16)
        val terminalHex = Hex.string(data.copyOfRange(10, 16))
        val terminal = terminalBcd.ifBlank { terminalHex }
        val date = formatDate(bcd(data, 16, 20))
        val time = formatTime(bcd(data, 20, 23))
        val rawHex = Hex.string(data)
        val standard = if (protocol == CardProtocol.T_UNION) "TU" else "CU"
        val direction = when (protocol) {
            CardProtocol.CITY_UNION -> when (type) {
                0x02 -> TransactionDirection.TOP_UP
                0x06, 0x09 -> TransactionDirection.SPEND
                else -> return null
            }
            else -> when {
                sfi == 0x1A || type == 0x02 || type == 0x12 -> TransactionDirection.TOP_UP
                type == 0x06 || type == 0x09 -> TransactionDirection.SPEND
                else -> TransactionDirection.OTHER
            }
        }
        // CU 的 0x1A 可能是异地消费、0x06 可能是充值或异地消费，必须看记录类型；
        // 不能只看 SFI 就把整份文件当充值或消费。
        if (protocol == CardProtocol.CITY_UNION && (date.isBlank() || time.isBlank())) return null
        val terminalCity = terminalBcd.take(4).takeIf { it.length == 4 && db?.isKnownCity(standard, it) == true }
        val recordCity = when (protocol) {
            CardProtocol.CITY_UNION -> terminalCity
            else -> terminalCity ?: cardCityCode?.takeIf { db?.isKnownCity("TU", it) == true }
        }
        val journey = journeyByTerminal[terminal]
            ?.takeIf { it.protocol == CardProtocol.T_UNION }
            ?.takeIf { pairsWithJourney(it, date, time) }
        val lookupCity = when (protocol) {
            CardProtocol.CITY_UNION -> recordCity
            else -> recordCity ?: cardCityCode?.takeIf { db?.isKnownCity("TU", it) == true }
        }
        val station = if (journey == null && lookupCity != null) {
            db?.resolveStation(
                standard = standard,
                cityCode = lookupCity,
                rawCandidates = listOf(terminalBcd, terminalHex),
                terminal = terminal
            )
        } else null
        // 乘车记录不能无条件使用发卡城市兜底：只有站点表明确命中，或充值记录可归属发卡地。
        val city = station?.city ?: journey?.city ?: when {
            direction == TransactionDirection.TOP_UP && recordCity != null ->
                db?.cityName(standard, recordCity)
            protocol == CardProtocol.CITY_UNION -> null
            else -> null
        }
        val line = station?.line ?: journey?.line
        val stationName = (station?.station ?: journey?.station)?.takeIf { it.isNotBlank() }

        val kind = station?.type?.takeIf { it.isNotBlank() } ?: journeyKind(journey)
        val title = when {
            direction == TransactionDirection.TOP_UP -> "充值"
            !stationName.isNullOrBlank() -> stationName
            !kind.isNullOrBlank() -> "$kind 消费"
            else -> "公共交通消费"
        }
        val subtitle = when (direction) {
            TransactionDirection.TOP_UP -> listOfNotNull(city, "电子钱包充值").joinToString(" · ")
            else -> listOfNotNull(
                line,
                city,
                // 没有线路名时至少说清是公交还是地铁，说不清才写“公共交通”；城市都不知道时不猜。
                if (line == null && city != null) kind ?: "公共交通" else null,
                // 18 消费记录里没有线路字段，只有终端机号；无线路时显示终端号便于按城市补表
                if (line == null && terminal.isNotBlank()) "终端 $terminal" else null
            )
                .joinToString(" · ")
                .ifBlank { terminal.takeIf { it.isNotBlank() }?.let { "终端 $it" }.orEmpty() }
        }

        return TransactionInfo(
            id = "${protocol.name}-$sfi-$index-$rawHex",
            date = date,
            time = time,
            epochMillis = epoch(date, time),
            amountCents = amount,
            direction = direction,
            mode = if (direction == TransactionDirection.TOP_UP) {
                TransactionMode.TOP_UP
            } else {
                modeFor(station?.type ?: journeyKind(journey))
            },
            title = title,
            subtitle = subtitle.ifBlank { null },
            city = city,
            line = line,
            station = stationName,
            terminal = terminal,
            balanceAfterCents = null,
            protocol = protocol,
            rawHex = rawHex
        )
    }

    fun parseJourneyRecord(
        data: ByteArray,
        db: TransitDatabase?,
        index: Int = 0,
        cardCityCode: String? = null
    ): TransactionInfo? {
        if (data.size < 32) return null
        if (data.all { it.toInt() == 0 }) return null

        val type = data[0].toInt() and 0xFF
        val subtype = data[9].toInt() and 0xFF
        val terminal = bcd(data, 3, 9).ifBlank { Hex.string(data.copyOfRange(3, 9)) }
        val recordCity = journeyUsageCity(data, db)
        // 乘车城市优先于发卡城市：外地刷卡时卡里的城市是发卡方，用它的线路表查
        // 本次乘车记录只会得到别的城市的线路名。
        val evidenceCity = recordCity
            ?: terminal.take(4).takeIf { db?.isKnownCity("TU", it) == true }
        // 站点查询允许用发卡城市表作为最后尝试，但展示城市只采用记录证据或实际命中站点，
        // 避免把“未写入乘车城市”的公交记录误标成发卡城市。
        val lookupCity = evidenceCity ?: cardCityCode?.takeIf { db?.isKnownCity("TU", it) == true }
        val rawCode = Hex.string(data.copyOfRange(10, 17))
        val preferred = preferredTypesForSubtype(subtype)
        val station = db?.resolveStation(
            standard = "TU",
            cityCode = lookupCity,
            rawCandidates = listOf(rawCode, terminal),
            preferredTypes = preferred,
            codeField = rawCode,
            terminal = terminal
        )
        // 站点库只覆盖少数城市；查不到线路名时把卡里的编码字段给出，便于按城市补表。
        // 公交记录的 10、11 字节按 4 位十六进制存线路号（读卡识途对淮南的说明是 0079→121 路），
        // 地铁则常见 0100 这种“线路+站点”打包码，所以只在公交记录里折算成十进制。
        val lineName = station?.line?.takeIf { it.isNotBlank() }
        val lineCode = if ((subtype == 0x02 || subtype == 0x13) && data.size >= 12) {
            Hex.decimal(data.copyOfRange(10, 12)).takeIf { it != "0" }
        } else null
        // 线路名和卡内线路号是两条独立信息：站点表给出“121路”时，卡里仍可能写着别的号，
        // 只有两者数字一致才省略，避免同一线路在列表里出现两遍。
        val cardCode = when {
            lineName == null && lineCode != null -> "卡内线路码 $lineCode"
            lineName == null && lineCode == null ->
                rawCode.take(4).takeIf { it != "0000" }?.let { "线路/站点码 $it" }
            lineName != null && lineCode != null && !lineNumberMatches(lineName, lineCode) ->
                "卡内线路码 $lineCode"
            else -> null
        }
        val direction = when (type) {
            0x01, 0x03 -> TransactionDirection.ENTRY
            0x02, 0x04 -> TransactionDirection.EXIT
            // 0x06 之类是一趟车只写一条的乘车记录，不能因为查到了地铁线路就当进站：
            // 进站记录不参与配对，同一趟车会在消费记录之外再多出一条。
            else -> TransactionDirection.OTHER
        }
        val fallbackType = when (subtype) {
            0x01 -> "地铁"
            0x02, 0x13 -> "公交"
            else -> "公共交通"
        }
        val kind = station?.type ?: fallbackType
        val action = when (direction) {
            TransactionDirection.ENTRY -> "进站"
            TransactionDirection.EXIT -> "出站"
            else -> "乘车"
        }
        val stationName = station?.station?.takeIf { it.isNotBlank() }
        val timestamp = bcd(data, 25, 32)
        val date = formatDate(timestamp.take(8))
        val time = formatTime(timestamp.takeLast(6))
        val amount = Hex.long(data.copyOfRange(17, 21))
        val balance = Hex.long(data.copyOfRange(21, 25))
        val city = station?.city ?: db?.cityName("TU", evidenceCity)
        val title = stationName ?: "$kind $action"
        val subtitle = listOfNotNull(
            lineName,
            cardCode,
            city,
            action
        ).joinToString(" · ")

        return TransactionInfo(
            id = "T_UNION-1E-$index-${Hex.string(data)}",
            date = date,
            time = time,
            epochMillis = epoch(date, time),
            amountCents = amount,
            direction = direction,
            mode = modeFor(kind),
            title = title,
            subtitle = subtitle.ifBlank { null },
            city = city,
            line = lineName,
            station = stationName,
            terminal = terminal,
            balanceAfterCents = balance,
            protocol = CardProtocol.T_UNION,
            rawHex = Hex.string(data)
        )
    }

    /**
     * 1E 旅程记录的字段摘要。正常版的记录详情与实验室报告共用这一份解码，
     * 避免两处对编码、子类型和公交线路号的解释出现偏差。
     */
    fun journeyRecordFields(data: ByteArray): String {
        if (data.size < 10) return ""
        val type = data[0].toInt() and 0xFF
        val subtype = data[9].toInt() and 0xFF
        val terminal = bcd(data, 3, 9).ifBlank { Hex.string(data.copyOfRange(3, minOf(9, data.size))) }
        val code = Hex.string(data.copyOfRange(10, minOf(17, data.size)))
        val lineCode = if ((subtype == 0x02 || subtype == 0x13) && data.size >= 12) {
            Hex.decimal(data.copyOfRange(10, 12))
        } else null
        return buildString {
            append("类型=%02X".format(type))
            append(" 终端=").append(terminal)
            append(" 子类型=%02X".format(subtype))
            append(" 编码=").append(code)
            if (lineCode != null) append(" 线路号=").append(lineCode)
        }
    }

    private fun lineNumberMatches(lineName: String, lineCode: String): Boolean =
        lineName.filter { it.isDigit() }.trimStart('0').ifEmpty { "0" } ==
            lineCode.trimStart('0').ifEmpty { "0" }

    /**
     * 1E 旅程记录里的乘车城市。实测北京互通卡在黄山坐公交，记录尾部是
     * `…20250804164546 0000 1239 3710 FFFFFFFF 000000000000`，使用城市 3710 在第 36 字节，
     * 不是紧跟时间戳的那两字节；各发卡方尾部字段数不一，所以按字节对齐扫一遍尾部，
     * 取第一个已知城市代码。查不到时返回 null，由调用方决定退回到哪一级城市。
     */
    fun journeyUsageCity(data: ByteArray, db: TransitDatabase?): String? {
        if (db == null || data.size < 34) return null
        var index = 32
        while (index + 2 <= data.size) {
            val code = bcd(data, index, index + 2)
            if (code.length == 4 && code != "0000" && db.isKnownCity("TU", code)) return code
            index += 2
        }
        return null
    }

    /** 1E 记录第 10 字节的子类型决定这张表里该优先地铁还是公交；实验室诊断与正式解析共用。 */
    fun preferredTypesForSubtype(subtype: Int): Set<String> = when (subtype) {
        0x01 -> setOf("地铁", "城际", "铁路", "轻轨", "快轨", "磁浮", "有轨电车")
        0x02, 0x13 -> setOf("公交", "BRT", "bus", "定制公交")
        else -> emptySet()
    }

    fun mergeJourneysAndFares(
        journeys: List<TransactionInfo>,
        fares: List<TransactionInfo>
    ): List<TransactionInfo> {
        if (journeys.isEmpty()) return fares
        if (fares.isEmpty()) return journeys
        val remaining = journeys.toMutableList()
        val merged = mutableListOf<TransactionInfo>()

        for (fare in fares) {
            val fareSeconds = seconds(fare.time)
            val match = remaining
                // 地铁的进出站是两条记录，出站那条和消费记录合并；公交一类只有一条
                // 0x06 乘车记录，不合并就会同一趟车显示两条。
                .filter { it.direction == TransactionDirection.EXIT || it.direction == TransactionDirection.OTHER }
                .filter { it.date == fare.date }
                .filter { it.terminal == fare.terminal || (it.amountCents > 0 && it.amountCents == fare.amountCents) }
                .filter {
                    val delta = abs(seconds(it.time) - fareSeconds)
                    fareSeconds < 0 || seconds(it.time) < 0 || delta <= 240
                }
                .minByOrNull { abs(seconds(it.time) - fareSeconds) }
            if (match == null) {
                merged += fare
            } else {
                remaining.remove(match)
                val action = if (match.direction == TransactionDirection.EXIT) "出站" else "乘车"
                // 线路名和卡内线路码可能在同一条记录上同时存在，合并时不能只保留 line 字段。
                val journeyLine = listOfNotNull(
                    match.line?.takeIf { it.isNotBlank() },
                    match.subtitle
                        ?.split(" · ")
                        ?.firstOrNull { it.startsWith("卡内线路码") || it.startsWith("线路/站点码") }
                ).distinct().joinToString(" · ").takeIf { it.isNotBlank() }
                merged += fare.copy(
                    title = match.title,
                    subtitle = listOfNotNull(
                        journeyLine,
                        match.city,
                        action
                    ).joinToString(" · ").ifBlank { fare.subtitle },
                    city = match.city,
                    line = match.line,
                    station = match.station,
                    mode = match.mode,
                    terminal = fare.terminal,
                    balanceAfterCents = match.balanceAfterCents
                )
            }
        }
        return merged + remaining
    }

    fun formatDate(raw: String?): String {
        val clean = raw?.filter { it.isDigit() } ?: return ""
        if (clean.length != 8) return ""
        val date = Hex.parseDate(clean) ?: return ""
        return date.format(DATE_FORMAT)
    }

    fun formatTime(raw: String?): String {
        val clean = raw?.filter { it.isDigit() } ?: return ""
        if (clean.length != 6) return ""
        val hh = clean.substring(0, 2).toIntOrNull() ?: return ""
        val mm = clean.substring(2, 4).toIntOrNull() ?: return ""
        val ss = clean.substring(4, 6).toIntOrNull() ?: return ""
        if (hh !in 0..23 || mm !in 0..59 || ss !in 0..59) return ""
        return "%02d:%02d:%02d".format(hh, mm, ss)
    }

    fun epoch(date: String, time: String): Long? {
        val parsed = Hex.parseDateTime(date, time) ?: return null
        return parsed.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    /** 18 消费记录自己没有交通类型字段，只能从配对的 1E 旅程记录里取。 */
    private fun journeyKind(journey: TransactionInfo?): String? = when (journey?.mode) {
        TransactionMode.METRO -> "地铁"
        TransactionMode.BUS -> "公交"
        TransactionMode.FERRY -> "轮渡"
        TransactionMode.TAXI -> "出租"
        else -> null
    }

    /** 同一台闸机/刷卡机会反复出现，只有同一天且时间相近的记录才是同一趟车。 */
    private fun pairsWithJourney(journey: TransactionInfo, date: String, time: String): Boolean {
        if (date.isNotBlank() && journey.date != date) return false
        val fareSeconds = seconds(time)
        val journeySeconds = seconds(journey.time)
        if (fareSeconds < 0 || journeySeconds < 0) return true
        return abs(fareSeconds - journeySeconds) <= 240
    }

    private fun modeFor(type: String?): TransactionMode {
        val text = type.orEmpty()
        return when {
            text.contains("地铁") || text.contains("轨道") || text.contains("轻轨") ||
                text.contains("城际") || text.contains("铁路") -> TransactionMode.METRO
            text.contains("公交") || text.contains("BRT", ignoreCase = true) -> TransactionMode.BUS
            text.contains("轮渡") || text.contains("水运") -> TransactionMode.FERRY
            text.contains("出租") -> TransactionMode.TAXI
            text.contains("充值") -> TransactionMode.TOP_UP
            text.contains("消费") -> TransactionMode.RETAIL
            else -> TransactionMode.OTHER
        }
    }

    private fun seconds(time: String): Int {
        val digits = time.filter { it.isDigit() }
        if (digits.length < 4) return -1
        val hh = digits.substring(0, 2).toIntOrNull() ?: return -1
        val mm = digits.substring(2, 4).toIntOrNull() ?: return -1
        val ss = if (digits.length >= 6) digits.substring(4, 6).toIntOrNull() ?: 0 else 0
        return hh * 3600 + mm * 60 + ss
    }
}
