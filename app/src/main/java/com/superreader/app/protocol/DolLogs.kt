package com.superreader.app.protocol

import com.superreader.app.data.TransitDatabase
import com.superreader.app.model.CardProtocol
import com.superreader.app.model.TransactionDirection
import com.superreader.app.model.TransactionInfo

object DolLogs {
    private data class LogFormat(val dol: ByteArray, val length: Int)

    private data class LogEntry(val sfiCandidates: List<Int>, val count: Int)

    private enum class RecordMode { DOL, TAGGED, PBOC_DEFAULT }

    private data class DecodedRecord(val values: Map<Int, ByteArray>, val mode: RecordMode)

    // JR/T 0025.13 表 9：交易日志格式 9F4F 的推荐值，共 45 字节。
    private val PBOC_LOG_FORMAT = Hex.bytes(
        "9A039F21039F02069F03069F1A025F2A029F4E149C019F3602"
    )
    private val PBOC_LOG_LENGTH = 45

    fun readLogs(
        channel: ApduChannel,
        session: ReadSession,
        aid: String,
        protocol: CardProtocol,
        entryTag: Int,
        formatTag: Int,
        entryFromFci: ByteArray? = null,
        formatFromFci: ByteArray? = null,
        limit: Int = 20,
        cashLabel: String = "电子现金",
        cityCode: String? = null
    ): List<TransactionInfo> {
        if (channel.remainingMs() <= 800) return emptyList()

        val format = resolveFormat(channel, session, aid, protocol, formatTag, formatFromFci)

        val entrySources = mutableListOf<ByteArray>()
        entryFromFci?.let(entrySources::add)
        var fetchedEntry = false
        if (entrySources.isEmpty() && channel.remainingMs() > 800) {
            fetchedEntry = true
            val response = channel.getData(entryTag, "读取日志入口 ${BerTlv.tagString(entryTag)}")
            if (response.ok) entrySources += response.data
        }

        var sawEntry = false
        var result = emptyList<TransactionInfo>()
        for (source in entrySources) {
            val entry = parseEntry(source, entryTag, formatTag) ?: continue
            sawEntry = true
            result = readEntry(channel, session, aid, protocol, entry, format, formatTag, limit, cashLabel, cityCode)
            if (result.isNotEmpty()) return result
        }

        if (result.isEmpty() && !fetchedEntry && channel.remainingMs() > 1200) {
            val response = channel.getData(entryTag, "读取日志入口 ${BerTlv.tagString(entryTag)}（GET DATA）")
            if (response.ok) {
                val entry = parseEntry(response.data, entryTag, formatTag)
                if (entry != null) {
                    sawEntry = true
                    result = readEntry(
                        channel, session, aid, protocol, entry, format, formatTag, limit, cashLabel, cityCode
                    )
                }
            }
        }

        if (sawEntry && result.isEmpty()) {
            session.warnOnce("卡内有交易日志入口 ${BerTlv.tagString(entryTag)}，但没有读出可解析的记录")
        }
        return result
    }

    private fun resolveFormat(
        channel: ApduChannel,
        session: ReadSession,
        aid: String,
        protocol: CardProtocol,
        formatTag: Int,
        formatFromFci: ByteArray?
    ): LogFormat? {
        var format = formatFromFci?.let { parseFormat(it, formatTag) }
        if (format == null && channel.remainingMs() > 800) {
            val response = channel.getData(formatTag, "读取日志格式 ${BerTlv.tagString(formatTag)}")
            if (response.ok) format = parseFormat(response.data, formatTag)
        }
        format?.let {
            session.addRaw(aid, protocol, 0, 0, it.dol, "日志格式 ${BerTlv.tagString(formatTag)}")
        }
        return format
    }

    private fun parseFormat(data: ByteArray, tag: Int): LogFormat? {
        val inner = unwrap(data, tag) ?: return null
        val entries = BerTlv.parseDol(inner) ?: return null
        val length = entries.sumOf { it.length }
        if (length < 8 || length > 512) return null
        return LogFormat(inner, length)
    }

    private fun parseEntry(data: ByteArray, tag: Int, formatTag: Int): LogEntry? {
        val inner = unwrap(data, tag) ?: return null
        if (inner.size < 2) return null
        val raw = inner[0].toInt() and 0xFF
        val count = inner[1].toInt() and 0xFF
        if (count == 0) return null

        val candidates = linkedSetOf<Int>()
        // EMV encodes the SFI as SFI<<3; PBOC stores the bare SFI (0x0B for
        // the transaction log), so a multiple-of-eight raw value is ambiguous
        // and both readings have to be validated against the record length.
        if (raw % 8 == 0 && (raw ushr 3) in 1..30) candidates += raw ushr 3
        if (raw in 1..30) candidates += raw
        if (candidates.isEmpty()) return null
        val fallbackSfi = if (formatTag == 0xDF4F) 0x0C else 0x0B
        if (fallbackSfi !in candidates) candidates += fallbackSfi
        return LogEntry(candidates.toList(), count)
    }

    private fun readEntry(
        channel: ApduChannel,
        session: ReadSession,
        aid: String,
        protocol: CardProtocol,
        entry: LogEntry,
        format: LogFormat?,
        formatTag: Int,
        limit: Int,
        cashLabel: String,
        cityCode: String?
    ): List<TransactionInfo> {
        for (sfi in entry.sfiCandidates) {
            if (channel.remainingMs() <= 200) break
            val label = "读交易日志 SFI 0x${sfi.toString(16).uppercase()} #"
            val first = channel.readRecord(sfi, 1, note = "$label" + "1")
            if (!first.ok || first.data.isEmpty()) continue
            val decoded = decodeRecord(first.data, format) ?: continue
            val firstTransaction = parseTransaction(
                decoded.values, protocol, 1, first.data, cashLabel, session.db, cityCode
            ) ?: continue

            if (format == null) {
                val message = when (decoded.mode) {
                    RecordMode.TAGGED ->
                        "卡内未提供可解析的交易日志格式（${BerTlv.tagString(formatTag)}），已按标签解析记录"
                    else ->
                        "卡内未提供交易日志格式（${BerTlv.tagString(formatTag)}），已按 PBOC 45 字节日志解析"
                }
                session.warnOnce(message)
            }

            session.addRaw(aid, protocol, sfi, 1, first.data, "交易日志")
            val out = mutableListOf(firstTransaction)
            for (record in 2..entry.count.coerceAtMost(limit)) {
                if (channel.remainingMs() <= 0) break
                val response = channel.readRecord(sfi, record, note = "$label" + record)
                if (!response.ok || response.data.isEmpty()) break
                val values = decodeRecord(response.data, format)?.values ?: break
                val transaction = parseTransaction(
                    values, protocol, record, response.data, cashLabel, session.db, cityCode
                ) ?: break
                session.addRaw(aid, protocol, sfi, record, response.data, "交易日志")
                out += transaction
            }
            return out
        }
        return emptyList()
    }

    private fun decodeRecord(record: ByteArray, format: LogFormat?): DecodedRecord? {
        if (format != null) {
            val body = unwrapRecord(record, format.length)
            if (body != null && body.size == format.length) {
                val values = decodeLoose(format.dol, body)
                if (looksTransactional(values)) return DecodedRecord(values, RecordMode.DOL)
            }
        }
        val tagged = decodeFullTlv(record)
        if (tagged != null && tagged[0x9A]?.size == 3 && looksTransactional(tagged)) {
            return DecodedRecord(tagged, RecordMode.TAGGED)
        }
        val body = unwrapRecord(record, PBOC_LOG_LENGTH)
        if (body != null && body.size == PBOC_LOG_LENGTH) {
            val values = decodeLoose(PBOC_LOG_FORMAT, body)
            if (looksTransactional(values)) return DecodedRecord(values, RecordMode.PBOC_DEFAULT)
        }
        return null
    }

    private fun looksTransactional(values: Map<Int, ByteArray>): Boolean =
        values[0x9A]?.size == 3 || values[0x9F02]?.size == 6

    private fun unwrapRecord(record: ByteArray, expected: Int): ByteArray? {
        if (record.size == expected) return record
        val nodes = runCatching { BerTlv.parse(record) }.getOrNull() ?: return null
        if (nodes.size != 1 || nodes[0].tag != 0x70) return null
        return nodes[0].value.takeIf { it.size == expected }
    }

    private fun decodeFullTlv(record: ByteArray): Map<Int, ByteArray>? {
        val nodes = runCatching { BerTlv.parse(record) }.getOrNull() ?: return null
        if (nodes.isEmpty() || nodes.sumOf { it.raw.size } != record.size) return null
        val out = linkedMapOf<Int, ByteArray>()
        BerTlv.walk(nodes).forEach { node -> if (node.value.isNotEmpty()) out[node.tag] = node.value }
        return out
    }

    fun decodeLoose(format: ByteArray, value: ByteArray): Map<Int, ByteArray> {
        val entries = BerTlv.parseDol(format) ?: return emptyMap()
        val out = linkedMapOf<Int, ByteArray>()
        var offset = 0
        for (entry in entries) {
            if (entry.length <= 0 || offset + entry.length > value.size) break
            out[entry.tag] = value.copyOfRange(offset, offset + entry.length)
            offset += entry.length
        }
        return out
    }

    fun decodeTagged(record: ByteArray): Map<Int, ByteArray> {
        val nodes = runCatching { BerTlv.parse(record) }.getOrNull() ?: return emptyMap()
        val out = linkedMapOf<Int, ByteArray>()
        BerTlv.walk(nodes).forEach { node -> if (node.value.isNotEmpty()) out[node.tag] = node.value }
        return out
    }

    private fun unwrap(data: ByteArray, tag: Int): ByteArray? {
        if (data.isEmpty()) return null
        val nodes = runCatching { BerTlv.parse(data) }.getOrNull()
        val inner = nodes?.let { BerTlv.first(it, tag) }
        return inner ?: data
    }

    private fun parseTransaction(
        values: Map<Int, ByteArray>,
        protocol: CardProtocol,
        index: Int,
        raw: ByteArray,
        cashLabel: String,
        db: TransitDatabase?,
        cityCode: String?
    ): TransactionInfo? {
        if (values.isEmpty()) return null
        val dateRaw = values[0x9A]?.let { Hex.bcd(it) }.orEmpty()
        val date = if (dateRaw.length == 6) TransitParsing.formatDate("20$dateRaw") else ""
        val time = values[0x9F21]?.let { Hex.bcd(it) }?.let(TransitParsing::formatTime).orEmpty()
        val amount = values[0x9F02]?.let { Hex.bcdLong(it) }
            ?: values[0x9F03]?.let { Hex.bcdLong(it) }
            ?: 0L
        val type = values[0x9C]?.firstOrNull()?.toInt()?.and(0xFF)
        val merchant = readableText(values[0x9F4E])
        val terminal = readableText(values[0x9F1C])
            ?: values[0x9F35]?.let { Hex.bcd(it) }?.trimEnd('F')?.takeIf { it.length >= 6 }
        val balance = values[0x9F79]?.let(TransitParsing::emvBalance)
        val standard = when (protocol) {
            CardProtocol.T_UNION -> "TU"
            CardProtocol.CITY_UNION -> "CU"
            else -> null
        }
        // 交通卡的日志里没有 1E 旅程记录，线路站点只能从 9F4E 的文本或终端号里碰运气
        val station = if (standard != null && db != null) {
            db.resolveStation(
                standard = standard,
                cityCode = cityCode,
                rawCandidates = listOfNotNull(merchant, terminal)
            )
        } else null
        val city = station?.city
        val line = station?.line
        val stationName = station?.station
        val direction = when (type) {
            0x20 -> TransactionDirection.TOP_UP
            0x00, 0x09 -> TransactionDirection.SPEND
            else -> TransactionDirection.OTHER
        }
        val cashTitle = when (direction) {
            TransactionDirection.TOP_UP -> if (cashLabel == "电子现金") "电子现金退款" else "${cashLabel}退款"
            TransactionDirection.SPEND -> if (cashLabel == "电子现金") "电子现金消费" else "${cashLabel}消费"
            else -> if (cashLabel == "电子现金") "电子现金交易" else "${cashLabel}交易"
        }
        if (date.isEmpty() && time.isEmpty() && amount == 0L && merchant == null) return null

        return TransactionInfo(
            id = "${protocol.name}-DOL-$index-${Hex.string(raw)}",
            date = date,
            time = time,
            epochMillis = TransitParsing.epoch(date, time),
            amountCents = amount,
            direction = direction,
            title = stationName ?: merchant?.takeIf { direction == TransactionDirection.SPEND } ?: cashTitle,
            subtitle = listOfNotNull(line, city, merchant ?: cashTitle)
                .joinToString(" · ")
                .ifBlank { "芯片交易日志" },
            city = city,
            line = line,
            station = stationName,
            terminal = terminal,
            balanceAfterCents = balance,
            protocol = protocol,
            rawHex = Hex.string(raw)
        )
    }

    /** 9F4E / 9F1C 既可能是 ASCII，也可能是 GBK 站名，还可能是纯数字终端号；按可辨识度依次回退。 */
    private fun readableText(bytes: ByteArray?): String? {
        if (bytes == null || bytes.isEmpty()) return null
        val ascii = Hex.ascii(bytes)
        if (isPlainText(ascii)) return ascii
        val gbk = runCatching { String(bytes, charset("GBK")) }.getOrNull()
            ?.trim('\u0000', ' ')?.trim().orEmpty()
        if (isPlainText(gbk)) return gbk
        return Hex.bcd(bytes).takeIf { it.length >= 4 }
    }

    /** 商户名与站名里不会出现控制字符或替换符；出现了说明这段字节其实是 BCD，不能当成文本显示。 */
    private fun isPlainText(text: String): Boolean =
        text.isNotBlank() &&
            !text.contains('?') &&
            !text.contains('\uFFFD') &&
            text.none { it.code < 0x20 || it.code == 0x7F }
}
