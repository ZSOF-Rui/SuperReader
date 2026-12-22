package com.superreader.app.protocol

import android.nfc.Tag
import android.nfc.tech.IsoDep
import android.nfc.tech.MifareClassic
import android.nfc.tech.MifareUltralight
import android.nfc.tech.NfcA
import android.nfc.tech.NfcF
import android.os.Build
import com.superreader.app.BuildConfig
import com.superreader.app.data.TransitDatabase

// 实验室版专用：越界读取与一次性写入恢复测试。
// 所有入口都由 BuildConfig.LAB 控制；正式/预览/开发版不会实例化本文件中的写入逻辑。
data class LabLine(
    val label: String,
    val value: String,
    val mono: Boolean = true
)

data class LabSection(
    val title: String,
    val lines: List<LabLine>
)

data class LabReport(
    val uid: String,
    val tech: String,
    val scannedAtEpochMs: Long,
    val sections: List<LabSection>,
    val warnings: List<String> = emptyList(),
    val appVersion: String = "",
    val device: String = "",
    val elapsedMs: Long = 0
) {
    fun toText(): String = buildString {
        appendLine("卡阅实验室 · 深度探测")
        if (appVersion.isNotBlank()) appendLine("应用: $appVersion")
        if (device.isNotBlank()) appendLine("设备: $device")
        appendLine("UID: $uid")
        appendLine("技术: $tech")
        appendLine("时间: ${Hex.prettyDateTime(scannedAtEpochMs) ?: scannedAtEpochMs.toString()}")
        if (elapsedMs > 0) appendLine("耗时: $elapsedMs ms")
        sections.forEach { section ->
            appendLine()
            appendLine("== ${section.title} ==")
            section.lines.forEach { line ->
                if (line.label.isBlank()) {
                    appendLine(line.value)
                } else {
                    appendLine("${line.label}: ${line.value}")
                }
            }
        }
        if (warnings.isNotEmpty()) {
            appendLine()
            appendLine("== 提醒 ==")
            warnings.forEach { appendLine("- $it") }
        }
        appendLine()
        appendLine("说明：本报告来自卡阅实验室版，包含尾块与可能的写入测试记录，请勿公开分享。")
    }
}

object LabAidCatalog {
    data class Aid(val hex: String, val label: String)

    // 只使用公开规范、公开文档或厂商公开示例中的 AID / DF 名称。
    val ISO_AIDS: List<Aid> = listOf(
        Aid("315041592E5359532E4444463031", "PSE"),
        Aid("325041592E5359532E4444463031", "PPSE"),
        Aid("A000000632010105", "交通联合/城市应用 0105"),
        Aid("A000000632010106", "交通联合/城市应用 0106"),
        Aid("A00000000386980701", "城市一卡通公共应用"),
        Aid("5041592E41505059", "岭南通 YCT1"),
        Aid("5041592E5449434C", "岭南通 YCT2"),
        Aid("5041592E535A54", "深圳通 PAY.SZT"),
        Aid("D156000015B9ABB9B2D3A6D3C3", "天府通"),
        Aid("535A504B5F5A5959", "苏州通 SZPK_ZYY"),
        Aid("91560000144D4F542E424D4143303031", "北京一卡通 MOT.BMAC001"),
        Aid("4150312E5748435443", "武汉通 AP1.WHCTC"),
        Aid("535558494E2E4444463031", "苏州市民卡 SUXIN.DDF01"),
        Aid("315449432E494341", "Calypso 1TIC.ICA"),
        Aid("334D54522E494341", "Calypso 3MTR.ICA"),
        Aid("A000000333010101", "PBOC 借记"),
        Aid("A000000333010102", "PBOC 贷记"),
        Aid("A000000333010103", "PBOC 准贷记"),
        Aid("A000000333010104", "PBOC 电子现金"),
        Aid("A000000333010106", "PBOC 扩展"),
        Aid("A0000000031010", "Visa"),
        Aid("A000000003101001", "Visa 扩展"),
        Aid("A0000000032010", "Visa Electron"),
        Aid("A0000000033010", "Visa Interlink"),
        Aid("A0000000041010", "Mastercard"),
        Aid("A0000000043060", "Maestro"),
        Aid("A0000000046000", "Mastercard Cirrus"),
        Aid("A0000000651010", "JCB"),
        Aid("A0000001523010", "Discover"),
        Aid("A0000001524010", "Discover 扩展"),
        Aid("A0000002771010", "UnionPay 测试"),
        Aid("A0000003241010", "American Express"),
        Aid("A00000002501", "American Express 旧版"),
        Aid("A0000002471001", "eMRTD"),
        Aid("B0C4C3C5CDA8C7AEB0FC", "澳门通"),
        Aid("414D544A41564143415244", "AMTJAVACARD 中转应用"),
        Aid("D4100000030001", "T-money")
    )

    val FILE_IDS: List<String> = listOf(
        "3F00", "2F00", "2FE2", "4000", "4001", "4100", "4200",
        "4300", "4400", "5000", "5100", "5200", "5300"
    )

    data class FelicaService(val code: Int, val label: String)

    // 仅列出本应用其他读取器已经使用、且来自公开资料的服务码。
    val FELICA_SERVICES: List<FelicaService> = listOf(
        FelicaService(0x0117, "八达通余额"),
        FelicaService(0x008B, "日本交通 IC 属性"),
        FelicaService(0x090F, "日本交通 IC 历史"),
        FelicaService(0x110B, "Edy 卡号"),
        FelicaService(0x1317, "Edy 余额"),
        FelicaService(0x170F, "Edy 使用记录"),
        FelicaService(0x300B, "KMT 卡号"),
        FelicaService(0x1017, "KMT 余额"),
        FelicaService(0x200F, "KMT 使用记录"),
        FelicaService(0x100B, "MRTJ 卡号"),
        FelicaService(0x10D7, "MRTJ 余额")
    )
}

/**
 * 实验室报告里的交通记录解释。正式读卡走 TransitParsing，这里只做同一套判定的说明输出：
 * 城市来源、表覆盖、取位规则、候选码与命中行，便于拿真卡结果逐条核对是卡、表还是取位的问题。
 */
internal object LabTransitDecode {
    fun journey(data: ByteArray, db: TransitDatabase?, cardCityCode: String?): List<LabLine> {
        if (data.size < 17) return emptyList()
        val subtype = data.getOrElse(9) { 0 }.toInt() and 0xFF
        val terminal = TransitParsing.bcd(data, 3, 9).ifBlank {
            Hex.string(data.copyOfRange(3, minOf(9, data.size)))
        }
        val usageCity = TransitParsing.journeyUsageCity(data, db)
        val terminalCity = terminal.take(4).takeIf { it.length == 4 && db?.isKnownCity("TU", it) == true }
        val cityCode = usageCity ?: terminalCity ?: cardCityCode
        val source = when {
            usageCity != null -> "1E 尾部城市码"
            terminalCity != null -> "终端前 4 位"
            cardCityCode != null -> "发卡城市（兜底）"
            else -> "无"
        }
        val rawCode = Hex.string(data.copyOfRange(10, 17))
        val lookup = db?.lookup(
            standard = "TU",
            cityCode = cityCode,
            rawCandidates = listOf(rawCode, terminal),
            preferredTypes = TransitParsing.preferredTypesForSubtype(subtype),
            codeField = rawCode,
            terminal = terminal
        )
        val lineRaw = Hex.string(data.copyOfRange(10, 12))
        val lineDecimal = if (subtype == 0x02 || subtype == 0x13) Hex.decimal(data.copyOfRange(10, 12)) else null
        return buildList {
            add(LabLine("  城市/表", cityText("TU", cityCode, source, cardCityCode, terminal, lookup)))
            add(LabLine("  解析", resolutionText(lookup, cityCode)))
            add(
                LabLine(
                    "  线路码",
                    buildString {
                        append(lineRaw)
                        if (lineDecimal != null) {
                            append(" → ").append(lineDecimal).append("（公交：十六进制线路号转十进制）")
                        } else {
                            append("（非公交记录，地铁为线路+站点打包码，不折算）")
                        }
                        if (data.size >= 14) {
                            append(" · 12-13 字节 ").append(Hex.string(data.copyOfRange(12, 14)))
                        }
                        if (data.size >= 16) {
                            append(" · 14-15 字节 ").append(Hex.string(data.copyOfRange(14, 16)))
                        }
                    }
                )
            )
            if (lookup != null && lookup.matched == null) add(LabLine("  候选", candidatesText(lookup)))
        }
    }

    fun fare(data: ByteArray, db: TransitDatabase?, cardCityCode: String?): List<LabLine> {
        if (data.size < 0x17) return emptyList()
        val terminalBcd = TransitParsing.bcd(data, 10, 16)
        val terminalHex = Hex.string(data.copyOfRange(10, 16))
        val terminal = terminalBcd.ifBlank { terminalHex }
        val terminalCity = terminalBcd.take(4).takeIf { it.length == 4 && db?.isKnownCity("TU", it) == true }
        // 18 消费记录本身没有城市字段，正式读卡会与同日的 1E 记录配对取乘车城市；
        // 实验室不配对，所以这里按发卡城市兜底，并在文本里说明。
        val cityCode = cardCityCode ?: terminalCity
        val source = when {
            cardCityCode != null -> "发卡城市（18 无城市字段）"
            terminalCity != null -> "终端前 4 位"
            else -> "无"
        }
        val lookup = db?.lookup(
            standard = "TU",
            cityCode = cityCode,
            rawCandidates = listOf(terminalBcd, terminalHex),
            terminal = terminal
        )
        return buildList {
            add(LabLine("  城市/表", cityText("TU", cityCode, source, cardCityCode, terminal, lookup)))
            add(LabLine("  解析", resolutionText(lookup, cityCode)))
            if (lookup != null && lookup.matched == null) add(LabLine("  候选", candidatesText(lookup)))
        }
    }

    private fun cityText(
        standard: String,
        cityCode: String?,
        source: String,
        cardCityCode: String?,
        terminal: String,
        lookup: TransitDatabase.Lookup?
    ): String = buildString {
        append("使用城市 ")
        if (cityCode == null) {
            append("未知")
        } else {
            append(cityCode).append("（").append(lookup?.cityName ?: "未收录").append("）")
        }
        append(" · 来源 ").append(source)
        if (!cardCityCode.isNullOrBlank() && cardCityCode != cityCode) {
            append(" · 发卡城市 ").append(cardCityCode)
        }
        append(" · 终端 ").append(terminal.ifBlank { "—" })
        append(" · ")
        when {
            lookup == null -> append("未加载站点库")
            !lookup.hasTable -> append("$standard 站点表未收录")
            else -> {
                append(lookup.tableStandard ?: standard).append(" 表 ").append(lookup.tableRows).append(" 行")
                if (lookup.rules.isEmpty()) {
                    append(" · 无取位规则（仅整串）")
                } else {
                    append(" · 规则 ").append(lookup.rules.joinToString(" ") { ruleText(it) })
                }
            }
        }
    }

    private fun resolutionText(lookup: TransitDatabase.Lookup?, cityCode: String?): String {
        if (cityCode == null) return "未命中：城市未知（记录里没有已知城市码）"
        if (lookup == null) return "未命中：站点库未加载"
        if (!lookup.hasTable) return "未命中：城市 $cityCode 未收录站点表"
        val station = lookup.matched
            ?: return "未命中：${lookup.candidates.size} 个候选都没有整串命中"
        return buildString {
            if (station.line.isNotBlank()) append(station.line).append(" ")
            append(station.station.ifBlank { "（站点未知）" })
            if (station.type.isNotBlank()) append(" · ").append(station.type)
            append(" · 命中码 ").append(station.code)
        }
    }

    private fun candidatesText(lookup: TransitDatabase.Lookup): String = buildString {
        append(lookup.candidates.joinToString(" ").ifBlank { "无" })
        if (lookup.ruleCandidates.isNotEmpty()) {
            append(" · 规则取位 ").append(lookup.ruleCandidates.joinToString(" "))
        }
    }

    private fun ruleText(rule: TransitDatabase.CodeRule): String {
        val second = if (rule.end2 != null) "+${rule.start2}-${rule.end2}" else ""
        return "${rule.source} ${rule.start1}-${rule.end1}$second"
    }
}

class LabProbe(
    private val tag: Tag,
    private val writeTest: Boolean,
    private val extraKeys: List<PublicKeyLibrary.Key> = emptyList(),
    private val now: () -> Long = System::currentTimeMillis,
    private val db: TransitDatabase? = null
) {
    fun run(): LabReport {
        val started = System.currentTimeMillis()
        val warnings = mutableListOf<String>()
        val sections = mutableListOf<LabSection>()
        val tech = tag.techList
            .map { it.substringAfterLast('.') }
            .joinToString(" / ")
        val uid = tag.id?.let(Hex::string).orEmpty()

        val basic = mutableListOf<LabLine>()
        basic += LabLine("UID", uid.ifBlank { "—" })
        basic += LabLine("技术", tech.ifBlank { "—" })
        runCatching {
            NfcA.get(tag)?.let { nfcA ->
                val atqaBytes = nfcA.atqa
                if (atqaBytes.size >= 2) {
                    val atqa = (atqaBytes[0].toInt() and 0xFF) or
                        ((atqaBytes[1].toInt() and 0xFF) shl 8)
                    basic += LabLine("ATQA", "%04Xh".format(atqa))
                }
                basic += LabLine("SAK", "%02Xh".format(nfcA.sak.toInt() and 0xFF))
            }
        }
        sections += LabSection("标签", basic)

        val isoDep = IsoDep.get(tag)
        if (isoDep != null) {
            val probe = LabIsoProbe(isoDep, warnings, db)
            sections += probe.run()
            runCatching { isoDep.close() }
        }

        val mifare = MifareClassic.get(tag)
        if (mifare != null) {
            val transport = MifareClassicTransport(mifare)
            transport.timeoutMs = 3000
            val connected = runCatching { transport.connect() }.isSuccess
            if (connected) {
                sections += LabMifareProbe(transport, writeTest, extraKeys).run(warnings)
                runCatching { transport.close() }
            } else {
                warnings += "MIFARE Classic 连接失败，卡片可能正在被其他技术占用"
            }
        }

        val ultralight = MifareUltralight.get(tag)
        if (ultralight != null && mifare == null && isoDep == null) {
            sections += LabUltralightProbe(ultralight, warnings).run()
        }

        val nfcF = NfcF.get(tag)
        if (nfcF != null) {
            val systemCodeBytes = runCatching { nfcF.systemCode }.getOrNull()
            val systemCode = if (systemCodeBytes != null && systemCodeBytes.size >= 2) {
                ((systemCodeBytes[0].toInt() and 0xFF) shl 8) or
                    (systemCodeBytes[1].toInt() and 0xFF)
            } else {
                0
            }
            val manufacturer = runCatching {
                nfcF.manufacturer?.let { Hex.string(it, space = true) }
            }.getOrNull()
            sections += LabFelicaProbe(
                transport = NfcFTransport(nfcF),
                systemCode = systemCode,
                manufacturer = manufacturer,
                warnings = warnings
            ).run()
        }

        if (isoDep == null && mifare == null && ultralight == null && nfcF == null) {
            warnings += "当前实验室深度探测覆盖 ISO-DEP、MIFARE Classic、Ultralight/NTAG 与 FeliCa；这张卡的其他技术只读取了 UID 与技术列表。"
        }

        return LabReport(
            uid = uid,
            tech = tech,
            scannedAtEpochMs = now(),
            sections = sections,
            warnings = warnings,
            appVersion = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
            device = "${Build.MODEL} · Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})",
            elapsedMs = System.currentTimeMillis() - started
        )
    }
}

private class LabIsoProbe(
    private val isoDep: IsoDep,
    private val warnings: MutableList<String>,
    private val db: TransitDatabase? = null
) {
    private var alive = true
    private val started = System.currentTimeMillis()
    private var deadline = started + BUDGET_MS

    fun run(): List<LabSection> {
        val sections = mutableListOf<LabSection>()
        val lines = mutableListOf<LabLine>()
        val connected = runCatching {
            isoDep.connect()
            isoDep.timeout = 2500
        }.isSuccess
        lines += LabLine("连接", if (connected) "成功" else "失败")
        lines += LabLine("Historical bytes", runCatching {
            isoDep.historicalBytes?.let { Hex.string(it, space = true) } ?: "无"
        }.getOrDefault("读取失败"))
        lines += LabLine("Hi-layer response", runCatching {
            isoDep.hiLayerResponse?.let { Hex.string(it, space = true) } ?: "无"
        }.getOrNull() ?: "读取失败")
        lines += LabLine("扩展长度 APDU", runCatching {
            if (isoDep.isExtendedLengthApduSupported) "支持" else "不支持"
        }.getOrDefault("未知"))
        if (!connected) {
            warnings += "ISO-DEP 连接失败，未发送 APDU"
            sections += LabSection("ISO-DEP", lines)
            return sections
        }

        lines += LabLine("", "—— 公开 AID / DF 名称探测 ——")
        for (aid in LabAidCatalog.ISO_AIDS) {
            if (budgetExceeded()) {
                warnings += "ISO-DEP 探测达到 ${BUDGET_MS / 1000} 秒预算，后续命令已停止"
                break
            }
            val response = transceive(selectAidCommand(aid.hex)) ?: break
            val value = if (response.data.isNotEmpty()) {
                "SW ${sw(response.sw)} · ${Hex.string(response.data)}"
            } else {
                "SW ${sw(response.sw)}"
            }
            lines += LabLine("${aid.label} ${aid.hex}", value)
        }

        lines += LabLine("", "—— SELECT MF / 文件 ID ——")
        for (fid in LabAidCatalog.FILE_IDS) {
            if (budgetExceeded()) break
            val selected = transceive(selectFileCommand(fid)) ?: break
            lines += LabLine("选择 $fid", "SW ${sw(selected.sw)}")
        }

        lines += LabLine("", "—— GET DATA ——")
        listOf(0x9F7E, 0x9F4F, 0x004F).forEach { tag ->
            if (budgetExceeded()) return@forEach
            val response = transceive(
                byteArrayOf(0x80.toByte(), 0xCA.toByte(), (tag ushr 8).toByte(), tag.toByte(), 0x00)
            ) ?: return@forEach
            lines += LabLine(
                "GET DATA %04X".format(tag),
                "SW ${sw(response.sw)}" + if (response.data.isNotEmpty()) " · ${Hex.string(response.data)}" else ""
            )
        }

        lines += LabLine("", "—— SFI 1–30 读二进制 ——")
        var sfiHits = 0
        for (sfi in 1..30) {
            if (budgetExceeded()) break
            val response = transceive(readBinarySfiCommand(sfi)) ?: break
            if (response.sw == 0x9000) {
                sfiHits++
                lines += LabLine(
                    "SFI %02X".format(sfi),
                    if (response.data.isEmpty()) "SW 9000 · 空" else "SW 9000 · ${Hex.string(response.data)}"
                )
            }
        }
        if (sfiHits == 0) {
            // 这一轮扫描发生在 MF/3F00 上下文里，交通应用内的 SFI 要到下一节选中 AID 才读得到，
            // 不说清会让人以为卡片没有短文件。
            lines += LabLine("结果", "当前应用下没有可读的 SFI 文件（全部非 9000；交通应用内的文件见下一节深读）")
        }

        lines += LabLine("", "—— SFI 1–30 记录扫描（当前所选应用下）——")
        var recordHits = 0
        for (sfi in 1..30) {
            if (budgetExceeded()) break
            var read = 0
            while (read < MAX_RECORDS_PER_SFI) {
                val record = read + 1
                if (budgetExceeded()) break
                val response = transceive(readRecordCommand(sfi, record)) ?: break
                if (response.sw != 0x9000) break
                read++
                recordHits++
                lines += LabLine(
                    "SFI %02X #%d".format(sfi, record),
                    if (response.data.isEmpty()) "SW 9000 · 空" else "SW 9000 · ${Hex.string(response.data)}"
                )
            }
        }
        if (recordHits == 0) {
            lines += LabLine("结果", "当前应用下没有可读的 SFI 记录（全部非 9000；交通应用的 18/1E 记录见下一节深读）")
        }

        sections += LabSection("ISO-DEP 深度探测", lines)
        deadline = System.currentTimeMillis() + TRANSIT_BUDGET_MS
        sections += LabSection("交通应用记录深读", transitLines())
        if (!alive) warnings += "ISO-DEP 通信中断，已保留中断前的响应"
        return sections
    }

    /**
     * 按交通联合的文件布局把 15/17/18/1A/1E 与电子现金日志逐条读出来，并附上按偏移拆开的字段，
     * 用于确认真卡的线路、站点与城市代码到底落在哪几个字节。
     */
    private fun transitLines(): List<LabLine> {
        val out = mutableListOf<LabLine>()
        var cardCity: String? = null
        for (aid in listOf(TUnionReader.EP_AID, TUnionReader.EC_AID)) {
            if (budgetExceeded() || !alive) {
                warnings += "交通应用深读达到 ${TRANSIT_BUDGET_MS / 1000} 秒预算，后续记录已停止"
                break
            }
            val select = transceive(selectAidCommand(aid)) ?: break
            if (select.sw != 0x9000) {
                out += LabLine("SELECT $aid", "SW ${sw(select.sw)}")
                continue
            }
            out += LabLine("", "—— $aid ——")
            val fci = DolLogs.decodeTagged(select.data)
            out += LabLine("FCI 标签", fci.keys.sorted().joinToString(" ") { BerTlv.tagString(it) }.ifBlank { "无" })

            val entries = listOf(0x9F4D to 0x9F4F, 0xDF4D to 0xDF4F)
            val logSfis = linkedSetOf<Int>()
            var logDol: ByteArray? = null
            for ((entryTag, formatTag) in entries) {
                fci[entryTag]?.let { sfiOf(it).takeIf { s -> s in 1..30 }?.let(logSfis::add) }
                fci[formatTag]?.let {
                    logDol = it
                    out += LabLine("FCI 日志格式 %s".format(BerTlv.tagString(formatTag)), Hex.string(it))
                }
            }
            for (tag in listOf(0x9F4D, 0xDF4D, 0x9F4F, 0xDF4F)) {
                if (budgetExceeded() || fci.containsKey(tag)) continue
                val response = transceive(getDataCommand(tag)) ?: continue
                if (response.sw == 0x9000 && response.data.isNotEmpty()) {
                    out += LabLine("GET DATA %04X".format(tag), Hex.string(response.data))
                    val value = DolLogs.decodeTagged(response.data)[tag] ?: response.data
                    if (tag == 0x9F4D || tag == 0xDF4D) {
                        sfiOf(value).takeIf { s -> s in 1..30 }?.let(logSfis::add)
                    } else {
                        logDol = value
                    }
                }
            }

            for (sfi in listOf(0x15, 0x16, 0x17)) {
                if (budgetExceeded()) break
                // 0x16 只在电子钱包应用里有定义；电子现金应用读到的是另一套文件，不加解读。
                if (sfi == 0x16 && aid != TUnionReader.EP_AID) continue
                val binary = transceive(readBinarySfiCommand(sfi)) ?: continue
                if (binary.sw == 0x9000 && binary.data.isNotEmpty()) {
                    out += LabLine("READ BINARY SFI %02X".format(sfi), Hex.string(binary.data))
                    if (sfi == 0x15 && aid == TUnionReader.EP_AID && binary.data.size >= 20) {
                        val serial = Hex.bcd(binary.data.copyOfRange(10, 20)).trimStart('0')
                        if (serial.startsWith(PairedCardMerger.OCTOPUS_TUNION_IIN)) {
                            out += LabLine("卡种提示", "八达通 · 全国通卡（交通联合号段 ${serial.take(8)}）")
                            warnings += "检测到八达通全国通：当前标签只暴露 Type-A/ISO-DEP，未包含 NfcF；" +
                                "普通读卡会切换 NFC-F 继续读取八达通标准，实验室报告需再次贴卡确认"
                        }
                    }
                    if (sfi == 0x16) {
                        val holder = TUnionCardholder.parse(binary.data)
                        out += LabLine(
                            "持卡人信息",
                            buildString {
                                append("长度 ${binary.data.size}（规范 55）")
                                holder?.cardType?.let { append(" · 卡类型 %02X".format(it)) }
                                holder?.employeeFlag?.let { append(" · 职工标识 %02X".format(it)) }
                                holder?.name?.let { append(" · 姓名 ").append(it) }
                                holder?.idNumber?.let { append(" · 证件 ").append(Hex.maskNumber(it)) }
                                holder?.idType?.let { append(" · 证件类型 %02X".format(it)) }
                                append(" · 仅本机验证，勿分享")
                            }
                        )
                    }
                    if (sfi == 0x17 && binary.data.size >= 8) {
                        val code = TransitParsing.bcd(binary.data, 6, 8)
                        if (code.length == 4 && code != "0000") cardCity = code
                        out += LabLine(
                            "管理信息城市代码",
                            code + "（" + (db?.cityName("TU", code) ?: "未收录") + "）" +
                                " · 卡种 ${"%02X".format(binary.data.getOrElse(10) { 0 }.toInt() and 0xFF)}"
                        )
                    }
                }
            }

            if (!budgetExceeded()) {
                val balance = transceive(
                    byteArrayOf(0x80.toByte(), 0x5C, 0x00, 0x02, 0x04)
                )
                if (balance != null && balance.sw == 0x9000) {
                    out += LabLine("BALANCE CHECK 80 5C", Hex.string(balance.data))
                }
            }
            if (!budgetExceeded()) {
                val cash = transceive(getDataCommand(0x9F79))
                if (cash != null && cash.sw == 0x9000 && cash.data.isNotEmpty()) {
                    out += LabLine("GET DATA 9F79", Hex.string(cash.data))
                }
            }

            readFareRecords(out, cardCity)
            readExtensionRecords(out)
            readJourneyRecords(out, cardCity)
            readLogRecords(out, logSfis.toList(), logDol)
        }
        if (out.isEmpty()) out += LabLine("结果", "卡内没有可选中的交通联合应用")
        return out
    }

    private fun readFareRecords(out: MutableList<LabLine>, cardCity: String?) {
        for (record in 1..30) {
            if (budgetExceeded()) return
            val command = byteArrayOf(
                0x00, 0xB2.toByte(), record.toByte(),
                (((0x18 and 0x1F) shl 3) or 0x04).toByte(), 0x17
            )
            val response = transceive(command) ?: return
            if (response.sw != 0x9000 || response.data.isEmpty()) return
            val data = response.data
            out += LabLine("消费记录 18 #$record", Hex.string(data))
            if (data.size >= 0x17) {
                out += LabLine(
                    "  字段",
                    "金额=${Hex.long(data.copyOfRange(5, 9))} 类型=%02X".format(data[9].toInt() and 0xFF) +
                        " 终端BCD=${TransitParsing.bcd(data, 10, 16)} 终端HEX=${Hex.string(data.copyOfRange(10, 16))}" +
                        " 日期=${TransitParsing.bcd(data, 16, 20)} 时间=${TransitParsing.bcd(data, 20, 23)}"
                )
                out += LabTransitDecode.fare(data, db, cardCity)
            }
        }
    }

    private fun readJourneyRecords(out: MutableList<LabLine>, cardCity: String?) {
        for (record in 1..30) {
            if (budgetExceeded()) return
            val response = transceive(readRecordCommand(0x1E, record)) ?: return
            if (response.sw != 0x9000 || response.data.isEmpty()) return
            val data = response.data
            out += LabLine("旅程记录 1E #$record", Hex.string(data))
            if (data.size >= 17) {
                out += LabLine("  字段", TransitParsing.journeyRecordFields(data))
                out += LabTransitDecode.journey(data, db, cardCity)
            }
            if (data.size >= 32) {
                out += LabLine(
                    "  后半",
                    "金额=${Hex.long(data.copyOfRange(17, 21))} 余额=${Hex.long(data.copyOfRange(21, 25))}" +
                        " 时间=${TransitParsing.bcd(data, 25, 32)}" +
                        // 使用城市在记录尾部，实测在第 36 字节（FFFF 段之前），整段尾部一并导出便于核对偏移
                        if (data.size >= 38) {
                            " 城市=${TransitParsing.bcd(data, 36, 38)} 尾段=${Hex.string(data.copyOfRange(32, data.size))}"
                        } else {
                            " 城市=记录不足38字节"
                        }
                )
            }
        }
    }

    private fun readExtensionRecords(out: MutableList<LabLine>) {
        for (record in 1..8) {
            if (budgetExceeded()) return
            val response = transceive(readRecordCommand(0x1A, record)) ?: return
            if (response.sw != 0x9000 || response.data.isEmpty()) return
            out += LabLine("行业扩展 1A #$record", Hex.string(response.data))
        }
    }

    private fun readLogRecords(out: MutableList<LabLine>, sfis: List<Int>, dol: ByteArray?) {
        for (sfi in sfis.filter { it in 1..30 }.distinct()) {
            for (record in 1..12) {
                if (budgetExceeded()) return
                val response = transceive(readRecordCommand(sfi, record)) ?: return
                if (response.sw != 0x9000 || response.data.isEmpty()) break
                out += LabLine("日志 SFI %02X #%d".format(sfi, record), Hex.string(response.data))
                val tagged = DolLogs.decodeTagged(response.data)
                if (tagged.isNotEmpty()) {
                    out += LabLine(
                        "  标签",
                        tagged.entries.joinToString(" ") { "${BerTlv.tagString(it.key)}=${text(it.value)}" }
                    )
                }
                dol?.let { logDol ->
                    val values = DolLogs.decodeLoose(logDol, unwrap70(response.data))
                    if (values.isNotEmpty()) {
                        out += LabLine(
                            "  按日志格式拆分",
                            values.entries.joinToString(" ") { "${BerTlv.tagString(it.key)}=${text(it.value)}" }
                        )
                    }
                }
            }
        }
    }

    private fun unwrap70(record: ByteArray): ByteArray {
        val nodes = runCatching { BerTlv.parse(record) }.getOrNull() ?: return record
        return if (nodes.size == 1 && nodes[0].tag == 0x70) nodes[0].value else record
    }

    private fun text(bytes: ByteArray): String {
        val ascii = Hex.ascii(bytes)
        val printable = ascii.isNotBlank() && !ascii.contains('?')
        val gbk = runCatching { String(bytes, charset("GBK")) }.getOrNull()
            ?.trim('\u0000', ' ')?.trim().orEmpty()
        return when {
            printable -> ascii
            gbk.isNotBlank() && !gbk.contains('\uFFFD') -> gbk
            else -> Hex.bcd(bytes).ifBlank { Hex.string(bytes) }
        }
    }

    private fun sfiOf(entry: ByteArray): Int {
        val raw = entry.firstOrNull()?.toInt()?.and(0xFF) ?: return 0
        return if (raw % 8 == 0 && raw / 8 in 1..30) raw / 8 else if (raw in 1..30) raw else 0
    }

    private fun getDataCommand(tag: Int): ByteArray =
        byteArrayOf(0x80.toByte(), 0xCA.toByte(), (tag ushr 8).toByte(), tag.toByte(), 0x00)

    private fun budgetExceeded(): Boolean = System.currentTimeMillis() > deadline

    private fun selectAidCommand(hex: String): ByteArray {
        val aid = Hex.bytes(hex)
        return byteArrayOf(0x00, 0xA4.toByte(), 0x04, 0x00, aid.size.toByte()) + aid + byteArrayOf(0x00)
    }

    private fun selectFileCommand(hex: String): ByteArray {
        val fid = Hex.bytes(hex)
        return byteArrayOf(0x00, 0xA4.toByte(), 0x00, 0x00, fid.size.toByte()) + fid + byteArrayOf(0x00)
    }

    private fun readBinarySfiCommand(sfi: Int): ByteArray =
        byteArrayOf(0x00, 0xB0.toByte(), (0x80 or (sfi and 0x1F)).toByte(), 0x00, 0x00)

    private fun readRecordCommand(sfi: Int, record: Int): ByteArray =
        byteArrayOf(
            0x00,
            0xB2.toByte(),
            record.toByte(),
            (((sfi and 0x1F) shl 3) or 0x04).toByte(),
            0x00
        )

    private fun transceive(command: ByteArray): LabResponse? {
        if (!alive) return null
        val raw = runCatching { isoDep.transceive(command) }.getOrElse { error ->
            alive = false
            warnings += "ISO-DEP 命令中断：${error.message ?: error.javaClass.simpleName}"
            return null
        }
        if (raw.size < 2) {
            alive = false
            warnings += "ISO-DEP 响应不足 2 字节"
            return null
        }
        var data = raw.copyOfRange(0, raw.size - 2)
        var status = ((raw[raw.size - 2].toInt() and 0xFF) shl 8) or (raw[raw.size - 1].toInt() and 0xFF)
        var guard = 0
        while ((status ushr 8) == 0x61 && guard < 4) {
            guard++
            val next = runCatching {
                isoDep.transceive(byteArrayOf(0x00, 0xC0.toByte(), 0x00, 0x00, (status and 0xFF).toByte()))
            }.getOrElse {
                alive = false
                return LabResponse(data, status)
            }
            if (next.size < 2) break
            data += next.copyOfRange(0, next.size - 2)
            status = ((next[next.size - 2].toInt() and 0xFF) shl 8) or (next[next.size - 1].toInt() and 0xFF)
        }
        return LabResponse(data, status)
    }

    private data class LabResponse(val data: ByteArray, val sw: Int)

    private fun sw(value: Int): String = String.format("%04X", value)

    private companion object {
        const val BUDGET_MS = 20_000L
        const val TRANSIT_BUDGET_MS = 20_000L
        const val MAX_RECORDS_PER_SFI = 8
    }
}

internal class LabMifareProbe(
    private val transport: MifareBlockTransport,
    private val writeTest: Boolean,
    private val extraKeys: List<PublicKeyLibrary.Key> = emptyList()
) {
    private data class OpenedSector(val key: PublicKeyLibrary.Key, val keyA: Boolean)

    private data class ScratchBlock(
        val sector: Int,
        val block: Int,
        val original: ByteArray,
        val opened: OpenedSector
    )

    fun run(warnings: MutableList<String>): List<LabSection> {
        val sections = mutableListOf<LabSection>()
        val summary = mutableListOf<LabLine>()
        summary += LabLine("UID", transport.uidHex ?: "—")
        summary += LabLine("芯片", transport.typeLabel)
        summary += LabLine("扇区数", transport.sectorCount.toString())
        transport.sak?.let { summary += LabLine("SAK", "%02Xh".format(it)) }
        transport.atqa?.let { summary += LabLine("ATQA", "%04Xh".format(it)) }
        sections += LabSection("MIFARE 概要", summary)

        val keys = PublicKeyLibrary.forCard(extraKeys)
        val startedAt = System.currentTimeMillis()
        var readableSectors = 0
        var readableBlocks = 0
        var scratch: ScratchBlock? = null
        var block0: ByteArray? = null
        var mad1: ByteArray? = null
        var mad2: ByteArray? = null
        var gpb: Int? = null

        for (sector in 0 until transport.sectorCount) {
            if (System.currentTimeMillis() - startedAt > MIFARE_BUDGET_MS) {
                warnings += "MIFARE 深读达到 ${MIFARE_BUDGET_MS / 1000} 秒预算，扇区 $sector 及之后已停止"
                break
            }
            val first = firstBlock(sector)
            val probeBlock = if (sector == 0) 1 else first
            val opened = openReadableSector(sector, probeBlock, keys)
            if (opened == null) {
                sections += LabSection(
                    "扇区 $sector",
                    listOf(LabLine("状态", "内置与导入密钥的 Key A/B 均无法打开；未做字典遍历"))
                )
                continue
            }
            readableSectors++
            val perSector = blocksPerSector(sector)
            val lines = mutableListOf<LabLine>()
            lines += LabLine(
                "解锁密钥",
                if (opened.key.source.startsWith("本机导入")) {
                    // 导入密钥的原文不写进报告，只标出是哪一条，避免导出时泄露
                    "${opened.key.label}（Key ${if (opened.keyA) "A" else "B"}）· 本机导入，值不导出"
                } else {
                    "${opened.key.label}（Key ${if (opened.keyA) "A" else "B"}）· ${opened.key.hex}"
                }
            )
            for (offset in 0 until perSector) {
                val block = first + offset
                val data = runCatching { transport.readBlock(block) }.getOrNull()
                if (data == null) {
                    lines += LabLine("块 $block", "读取失败")
                    continue
                }
                readableBlocks++
                if (block == 0) block0 = data.copyOf()
                if (sector == 0 && block == 1) mad1 = data.copyOf()
                if (sector == 0 && block == 2) mad2 = data.copyOf()
                val trailer = offset == perSector - 1
                if (trailer && sector == 0 && data.size > 9) gpb = data[9].toInt() and 0xFF
                lines += LabLine(
                    "块 $block${if (trailer) "（尾块：Key A/访问位/Key B）" else ""}",
                    Hex.string(data, space = true)
                )
                if (trailer) {
                    LabMifareDecode.trailerAccess(data)?.let { access ->
                        lines += LabLine("访问位", access)
                    }
                    lines += LabLine(
                        "尾块说明",
                        "Key A 在 MIFARE Classic 上通常读回全 0；访问位与 Key B 按卡配置可能可见"
                    )
                } else {
                    LabMifareDecode.valueBlock(data)?.let { decoded ->
                        lines += LabLine("值块解析", decoded)
                    }
                }
                if (!trailer && sector > 0 && scratch == null &&
                    data.all { it == 0x00.toByte() } &&
                    (opened.key.hex == "FFFFFFFFFFFF" || opened.key.hex == "000000000000")
                ) {
                    scratch = ScratchBlock(sector, block, data.copyOf(), opened)
                }
            }
            sections += LabSection("扇区 $sector", lines)
        }

        madSection(block0, mad1, mad2, gpb)?.let { sections += it }

        sections += LabSection(
            "读取统计",
            listOf(
                LabLine("可读扇区", "$readableSectors / ${transport.sectorCount}"),
                LabLine("可读块", readableBlocks.toString()),
                LabLine(
                    "密钥范围",
                    if (extraKeys.isEmpty()) {
                        "仅内置公开/出厂默认值；未破解、未尝试专有密钥"
                    } else {
                        "内置公开/出厂默认值 + 本机导入 ${extraKeys.size} 把；未破解、未做字典遍历"
                    }
                )
            )
        )

        sections += if (!writeTest) {
            LabSection("写入测试", listOf(LabLine("状态", "未启用；本次未写入任何数据")))
        } else {
            val candidate = scratch
            if (candidate == null) {
                warnings += "写入测试已启用，但没有找到可安全测试的块"
                LabSection(
                    "写入测试",
                    listOf(
                        LabLine(
                            "状态",
                            "已跳过：需要扇区 ≥ 1、内容全 0、且由出厂默认密钥打开的数据块"
                        )
                    )
                )
            } else {
                runWriteTest(candidate, warnings)
            }
        }

        return sections
    }

    private fun madSection(
        block0: ByteArray?,
        mad1: ByteArray?,
        mad2: ByteArray?,
        gpb: Int?
    ): LabSection? {
        val lines = mutableListOf<LabLine>()
        block0?.let { block ->
            GlobalCardCatalog.parseManufacturerBlock(block)?.let { info ->
                lines += LabLine("UID", info.uidHex)
                lines += LabLine(
                    "厂商块 BCC",
                    "%02X（应为 %02X）· %s".format(
                        info.bcc,
                        info.expectedBcc,
                        if (info.bccValid) "通过" else "失败"
                    )
                )
                lines += LabLine("SAK / ATQA", "%02Xh / %04Xh".format(info.sak, info.atqa))
                lines += LabLine("厂商数据", info.manufacturerHex)
            }
        }
        if (mad1 != null && mad2 != null) {
            GlobalCardCatalog.parseMad(mad1, mad2, gpb)?.let { mad ->
                lines += LabLine("MAD 概要", mad.summary)
                lines += LabLine("GPB", gpb?.let { "%02Xh（扇区 0 尾块第 9 字节）".format(it) } ?: "未读到")
                mad.entries.forEach { entry ->
                    lines += LabLine(
                        "扇区 ${entry.sector}",
                        "%04X".format(entry.aid) + (entry.specialLabel?.let { "（$it）" } ?: "")
                    )
                }
                if (mad.entries.isEmpty() && mad.crcValid) {
                    lines += LabLine("应用", "无已注册的 MAD 应用")
                }
            }
        }
        return if (lines.isEmpty()) null else LabSection("MAD 与厂商块", lines)
    }

    private fun openReadableSector(
        sector: Int,
        probeBlock: Int,
        keys: List<PublicKeyLibrary.Key>
    ): OpenedSector? {
        for (key in keys) {
            for (keyA in listOf(true, false)) {
                val authenticated = runCatching {
                    transport.authenticateSector(sector, key.bytes, keyA)
                }.getOrDefault(false)
                if (!authenticated) continue
                val probe = runCatching { transport.readBlock(probeBlock) }.getOrNull()
                if (probe != null && probe.size == 16) {
                    return OpenedSector(key, keyA)
                }
            }
        }
        return null
    }

    private fun runWriteTest(candidate: ScratchBlock, warnings: MutableList<String>): LabSection {
        val lines = mutableListOf<LabLine>()
        var writeOk = false
        var restoreOk = false
        var error: Throwable? = null
        lines += LabLine("测试块", "扇区 ${candidate.sector} · 块 ${candidate.block}")
        lines += LabLine("原始数据", Hex.string(candidate.original, space = true))
        lines += LabLine("备份", "已保存 ${candidate.original.size} 字节；测试结束立即恢复")

        try {
            if (!runCatching {
                    transport.authenticateSector(
                        candidate.sector,
                        candidate.opened.key.bytes,
                        candidate.opened.keyA
                    )
                }.getOrDefault(false)
            ) {
                throw IllegalStateException("写入前重新认证失败")
            }
            val marker = Hex.bytes(MARKER_HEX)
            transport.writeBlock(candidate.block, marker)
            lines += LabLine("写入标记", Hex.string(marker, space = true))
            val readBack = transport.readBlock(candidate.block)
            writeOk = readBack.contentEquals(marker)
            lines += LabLine(
                "写入校验",
                if (writeOk) "通过" else "失败，读回 ${Hex.string(readBack, space = true)}"
            )
        } catch (throwable: Throwable) {
            error = throwable
            lines += LabLine("写入异常", throwable.message ?: throwable.javaClass.simpleName)
        } finally {
            val restored = runCatching {
                if (!transport.authenticateSector(
                        candidate.sector,
                        candidate.opened.key.bytes,
                        candidate.opened.keyA
                    )
                ) {
                    throw IllegalStateException("恢复前重新认证失败")
                }
                transport.writeBlock(candidate.block, candidate.original)
            }.isSuccess
            val readBack = runCatching { transport.readBlock(candidate.block) }.getOrNull()
            restoreOk = restored && readBack != null && readBack.contentEquals(candidate.original)
            lines += LabLine(
                "恢复原始数据",
                if (restoreOk) {
                    "通过 · 已还原 ${Hex.string(candidate.original, space = true)}"
                } else {
                    "失败！请立即用备份手动恢复；读回 ${readBack?.let { Hex.string(it, space = true) } ?: "读取失败"}"
                }
            )
        }

        if (!writeOk) warnings += "写入测试未通过写入校验，请检查卡片状态"
        if (!restoreOk) {
            warnings += "写入测试未能确认恢复原始数据；请勿继续在该块写入，并保留本报告"
        }
        if (error != null && writeOk) warnings += "写入过程中出现异常，但校验结果已记录"
        lines += LabLine(
            "结果",
            if (writeOk && restoreOk) "通过：写入可读、已恢复" else "未通过：请查看上方步骤"
        )
        return LabSection("写入测试", lines)
    }

    private fun blocksPerSector(sector: Int): Int = if (sector < 32) 4 else 16

    private fun firstBlock(sector: Int): Int =
        if (sector < 32) sector * 4 else 128 + (sector - 32) * 16

    private companion object {
        const val MARKER_HEX = "4C41422D54455354A55A010203040506"
        const val MIFARE_BUDGET_MS = 25_000L
    }
}

internal object LabMifareDecode {
    fun valueBlock(data: ByteArray): String? {
        if (data.size != 16) return null
        val value = littleEndianInt(data, 0)
        val inverted = littleEndianInt(data, 4)
        val copy = littleEndianInt(data, 8)
        val address = data[12].toInt() and 0xFF
        val addressInverted = data[13].toInt() and 0xFF
        val addressCopy = data[14].toInt() and 0xFF
        val addressInvertedCopy = data[15].toInt() and 0xFF
        val valid = (value.inv() == inverted) &&
            value == copy &&
            (address xor 0xFF) == addressInverted &&
            address == addressCopy &&
            addressInverted == addressInvertedCopy
        if (!valid) return null
        return "值 $value · 地址 $address · 结构有效"
    }

    fun trailerAccess(data: ByteArray): String? {
        if (data.size != 16) return null
        val invertedC1C2 = data[6].toInt() and 0xFF
        val c1AndInvertedC3 = data[7].toInt() and 0xFF
        val c2C3 = data[8].toInt() and 0xFF
        val c1 = (c1AndInvertedC3 shr 4) and 0x0F
        val c2 = c2C3 and 0x0F
        val c3 = (c2C3 shr 4) and 0x0F
        val valid = (c1 xor (invertedC1C2 and 0x0F)) == 0x0F &&
            (c2 xor ((invertedC1C2 shr 4) and 0x0F)) == 0x0F &&
            (c3 xor (c1AndInvertedC3 and 0x0F)) == 0x0F
        if (!valid) {
            return "原始 ${Hex.string(data.copyOfRange(6, 9), space = true)} · 校验位不一致，按原始字节保留"
        }
        val perBlock = (0 until 4).joinToString(" · ") { index ->
            val bits = ((c1 shr index) and 1) shl 2 or
                ((c2 shr index) and 1) shl 1 or
                ((c3 shr index) and 1)
            "块$index ${bits.toString(2).padStart(3, '0')}"
        }
        return "$perBlock · 有效"
    }

    private fun littleEndianInt(data: ByteArray, offset: Int): Int =
        (data[offset].toInt() and 0xFF) or
            ((data[offset + 1].toInt() and 0xFF) shl 8) or
            ((data[offset + 2].toInt() and 0xFF) shl 16) or
            ((data[offset + 3].toInt() and 0xFF) shl 24)
}

internal class LabUltralightProbe(
    private val ultralight: MifareUltralight,
    private val warnings: MutableList<String>
) {
    fun run(): LabSection {
        val lines = mutableListOf<LabLine>()
        val connected = runCatching {
            ultralight.connect()
            ultralight.timeout = 2500
        }.isSuccess
        lines += LabLine("连接", if (connected) "成功" else "失败")
        if (!connected) {
            warnings += "Ultralight/NTAG 连接失败，未读取页面"
            return LabSection("Ultralight / NTAG", lines)
        }
        try {
            val versionRaw = runCatching { ultralight.transceive(byteArrayOf(0x60)) }.getOrNull()
            val version = versionRaw?.let(MifareUltralightReader::parseVersion)
            if (version != null) {
                lines += LabLine("芯片厂商", version.vendor)
                lines += LabLine("产品类型", version.productType)
                lines += LabLine("产品型号", version.productName.ifBlank { "—" })
                lines += LabLine("产品子类型", version.productSubtype)
                lines += LabLine("版本", version.productVersion)
                lines += LabLine("容量", version.storageLabel)
                lines += LabLine("GET_VERSION", Hex.string(versionRaw, space = true))
            } else {
                lines += LabLine(
                    "GET_VERSION",
                    versionRaw?.takeIf { it.isNotEmpty() }?.let { Hex.string(it, space = true) } ?: "无响应"
                )
                warnings += "GET_VERSION 无有效响应（部分早期 Ultralight 不支持），改用直接读页"
            }

            val pageCount = version?.pageCount?.takeIf { it in 4..256 } ?: 16
            lines += LabLine("", "—— 页 0–${pageCount - 1} 原始数据 ——")
            var page = 0
            var pagesRead = 0
            while (page < pageCount) {
                val block = runCatching {
                    ultralight.transceive(byteArrayOf(0x30, (page and 0xFF).toByte()))
                }.getOrNull()
                if (block == null || block.size < 16) {
                    warnings += "Ultralight 读取在页 0x%02X 中断".format(page)
                    break
                }
                for (index in 0 until 4) {
                    val current = page + index
                    if (current >= pageCount) break
                    val pageBytes = block.copyOfRange(index * 4, index * 4 + 4)
                    lines += LabLine(
                        "页 %02X".format(current),
                        Hex.string(pageBytes, space = true) + pageNote(current, pageBytes)
                    )
                    pagesRead++
                }
                page += 4
            }
            lines += LabLine("读取统计", "$pagesRead 页 · 未尝试 PWD_AUTH、写页或克隆")

            lines += LabLine("", "—— 关键页说明 ——")
            lines += LabLine("锁定字节", "页 2 记录块 0–2 的锁定位；页 3 为 OTP 与锁定高位")
            val cc = runCatching {
                ultralight.transceive(byteArrayOf(0x30, 0x04))
            }.getOrNull()
            if (cc != null && cc.size >= 4) {
                val magic = (cc[0].toInt() and 0xFF) == 0xE1 && (cc[1].toInt() and 0xFF) == 0x10
                lines += LabLine(
                    "NDEF 能力容器",
                    if (magic) {
                        "存在（E1 10，Type 2 Tag）· ${Hex.string(cc.copyOfRange(0, 4), space = true)}"
                    } else {
                        "未发现 E1 10 签名 · 页 4 原始 ${Hex.string(cc.copyOfRange(0, 4), space = true)}"
                    }
                )
            } else {
                lines += LabLine("NDEF 能力容器", "页 4 不可读")
            }
        } finally {
            runCatching { ultralight.close() }
        }
        return LabSection("Ultralight / NTAG", lines)
    }

    private fun pageNote(page: Int, data: ByteArray): String = when (page) {
        0, 1 -> " · UID"
        2 -> " · 锁定字节"
        3 -> " · OTP / 锁定高位"
        4 -> if (data.size >= 2 &&
            (data[0].toInt() and 0xFF) == 0xE1 &&
            (data[1].toInt() and 0xFF) == 0x10
        ) {
            " · NDEF 能力容器"
        } else {
            " · 能力容器"
        }
        else -> ""
    }
}

internal class LabFelicaProbe(
    private val transport: FelicaTransport,
    private val systemCode: Int,
    private val manufacturer: String?,
    private val warnings: MutableList<String>
) {
    fun run(): LabSection {
        val lines = mutableListOf<LabLine>()
        val connected = runCatching { transport.connect() }.isSuccess
        lines += LabLine("连接", if (connected) "成功" else "失败")
        lines += LabLine(
            "IDm",
            transport.idm().takeIf { it.isNotEmpty() }?.let { Hex.string(it, space = true) } ?: "—"
        )
        lines += LabLine("当前系统码", "%04Xh".format(systemCode))
        if (!manufacturer.isNullOrBlank()) {
            lines += LabLine("Manufacturer", manufacturer)
        }
        if (!connected) {
            warnings += "FeliCa 连接失败，未发送命令"
            return LabSection("FeliCa", lines)
        }
        try {
            val channel = FelicaChannel(transport)
            val systems = runCatching { channel.readSystemCodes() }.getOrDefault(emptyList())
            if (systems.isEmpty()) {
                lines += LabLine("系统码列表", channel.lastError ?: "未返回")
            } else {
                lines += LabLine("系统码列表", systems.joinToString(" / ") { "%04X".format(it) })
            }

            lines += LabLine("", "—— 公开服务码探测 ——")
            var available = 0
            var readable = 0
            for (service in LabAidCatalog.FELICA_SERVICES) {
                val granted = runCatching { channel.requestService(service.code) }.getOrDefault(false)
                val label = "%04X %s".format(service.code, service.label)
                if (!granted) {
                    lines += LabLine(label, "不可用（${channel.lastError ?: "状态非 0"}）")
                    continue
                }
                available++
                val blocks = runCatching {
                    channel.readBlocks(service.code, intArrayOf(0, 1, 2, 3))
                }.getOrNull()
                if (blocks.isNullOrEmpty()) {
                    lines += LabLine(label, "可用 · 读取失败（${channel.lastError ?: "无数据"}）")
                    continue
                }
                readable++
                blocks.forEachIndexed { index, block ->
                    lines += LabLine("$label #$index", Hex.string(block, space = true))
                }
            }
            lines += LabLine(
                "统计",
                "可用服务 $available / ${LabAidCatalog.FELICA_SERVICES.size} · 成功读块 $readable"
            )
            lines += LabLine(
                "说明",
                "服务码来自公开资料；不可用不代表卡片不支持该业务，只表示当前公开服务码未直接开放"
            )
        } finally {
            runCatching { transport.close() }
        }
        return LabSection("FeliCa 服务探测", lines)
    }
}
