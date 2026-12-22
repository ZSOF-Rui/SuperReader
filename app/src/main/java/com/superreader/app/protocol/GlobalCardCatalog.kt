package com.superreader.app.protocol

// Metrodroid 各交通卡工厂的公开识别字段（应用 ID、FeliCa 系统码、扇区魔数、Ultralight 页面签名）。
// 这里只记录识别所需常量与公开卡名，不复用 GPL 源码。读取范围仍限于公开命令与公开密钥。
object GlobalCardCatalog {
    data class Card(
        val title: String,
        val subtitle: String,
        val cardType: String,
        val issuer: String? = null,
        val city: String? = null,
        val country: String? = null,
        val note: String = "Metrodroid 公开识别字段；仅显示原始数据，未解析余额与交易。"
    )

    data class DesfireEntry(
        val required: Set<Int> = emptySet(),
        val anyOf: Set<Int>,
        val probes: Set<Int> = anyOf,
        val card: Card
    ) {
        fun matches(appIds: Set<Int>): Boolean =
            appIds.containsAll(required) && anyOf.any { it in appIds }
    }

    data class FelicaEntry(
        val systemCodes: Set<Int>,
        val card: Card,
        val services: List<FelicaService> = emptyList()
    )

    data class FelicaService(val code: Int, val label: String)

    data class ClassicEntry(val card: Card, val match: (ByteArray, ByteArray) -> Boolean)

    data class UltralightEntry(val card: Card, val match: (ByteArray) -> Boolean)

    private const val DESFIRE_NOTE =
        "Metrodroid 公开 DESFire 应用 ID；只枚举应用与文件，不尝试密钥，未读取余额与交易。"

    val DESFIRE: List<DesfireEntry> = listOf(
        entry(0x314553, "Opal", "Opal · 悉尼 · 澳大利亚", "Transport for NSW", "悉尼", "澳大利亚"),
        entry(0x9011F2, "Clipper", "Clipper · 旧金山 · 美国", "Metropolitan Transportation Commission", "旧金山", "美国"),
        entry(0x3010F2, "ORCA", "ORCA · 西雅图 · 美国", "Sound Transit / ORCA", "西雅图", "美国"),
        entry(
            required = setOf(0x11F2, 0xF010F2),
            anyOf = setOf(0x11F2, 0xF010F2),
            probes = setOf(0x11F2),
            title = "Myki",
            subtitle = "Myki · 维多利亚州 · 澳大利亚",
            issuer = "Public Transport Victoria",
            city = null,
            country = "澳大利亚",
            note = "Metrodroid 要求同时存在 0x11F2 与 0xF010F2；只枚举公开应用，不尝试密钥。"
        ),
        entry(
            anyOf = setOf(0x1120EF, 0x1420EF),
            title = "HSL",
            subtitle = "HSL · 赫尔辛基 · 芬兰",
            issuer = "Helsingin seudun liikenne",
            city = "赫尔辛基",
            country = "芬兰"
        ),
        entry(0x10AB, "Waltti", "Waltti · 芬兰", "Waltti", null, "芬兰"),
        entry(0x121EF, "Tampere", "Tampere · 坦佩雷 · 芬兰", "Tampereen joukkoliikenne", "坦佩雷", "芬兰"),
        entry(0xB006F2, "metroCARD", "metroCARD · 阿德莱德 · 澳大利亚", "Adelaide Metro", "阿德莱德", "澳大利亚"),
        entry(0x107F2, "Hafilat", "Hafilat · 阿布扎比 · 阿联酋", "Department of Municipalities and Transport", "阿布扎比", "阿联酋"),
        entry(0xAF1122, "Leap", "Leap · 爱尔兰", "Transport for Ireland", null, "爱尔兰"),
        entry(0xE010F2, "Hop Fastpass", "Hop Fastpass · 波特兰 · 美国", "TriMet", "波特兰", "美国"),
        entry(0xF080F3, "MagnaCarta", "MagnaCarta · 德国", null, null, "德国"),
        entry(0x5F8415, "Intercard", "Intercard · 德国 / 瑞士", "Intercard", null, "德国 / 瑞士"),
        entry(0x43544B, "TPF card", "TPF card · 弗里堡 · 瑞士", "Transports publics fribourgeois", "弗里堡", "瑞士"),
        entry(0x10000, "Nextfare DesFire", "Nextfare DESFire · 多地区", null, null, null),
        entry(0x6013F2, "HOLO", "HOLO · 瓦胡岛 · 美国", "Honolulu Authority for Rapid Transportation", "檀香山", "美国"),
        entry(0x8057, "Nortic", "Nortic (NSD) · 北欧", null, null, "北欧"),
        entry(
            required = setOf(0x2000),
            anyOf = setOf(0xFF30FF),
            probes = setOf(0x2000),
            title = "PRESTO",
            subtitle = "PRESTO · 安大略 · 加拿大",
            issuer = "Metrolinx",
            city = null,
            country = "加拿大",
            note = "Metrodroid 要求同时存在 0x2000 与 0xFF30FF；只枚举公开应用，不尝试密钥。"
        ),
        entry(0x422201, "IstanbulKart", "IstanbulKart · 伊斯坦布尔 · 土耳其", "Istanbul Metropolitan Municipality", "伊斯坦布尔", "土耳其"),
        entry(
            required = setOf(0x4055),
            anyOf = setOf(0xFFFFFF),
            probes = setOf(0x4055),
            title = "AT HOP",
            subtitle = "AT HOP · 奥克兰 · 新西兰",
            issuer = "Auckland Transport",
            city = "奥克兰",
            country = "新西兰"
        ),
        entry(
            required = setOf(0x4078),
            anyOf = setOf(0xFFFFFF),
            probes = setOf(0x4078),
            title = "Nol",
            subtitle = "Nol · 迪拜 · 阿联酋",
            issuer = "Roads and Transport Authority",
            city = "迪拜",
            country = "阿联酋"
        )
    )

    private val DESFIRE_PROBES: Map<Int, DesfireEntry> =
        DESFIRE.flatMap { entry -> entry.probes.map { it to entry } }.toMap()

    val FELICA: List<FelicaEntry> = listOf(
        felica(0x8008, "八达通", "Octopus · 香港", "Octopus Cards Limited", "香港", "中国香港"),
        felica(0x8005, "深圳通", "深圳通 · 深圳", "深圳通有限公司", "深圳", "中国"),
        felica(0x0003, "Suica / PASMO", "Suica / PASMO · 日本", "JR East / PASMO 协议", null, "日本"),
        felica(
            0xFE00, "Edy", "Edy · 日本（FeliCa 公共领域）", "楽天Edy", null, "日本",
            note = "0xFE00 是 FeliCa 公共领域，可能由多种服务共用；仅当 Edy 服务码可读时才确认。",
            services = listOf(
                FelicaService(0x110B, "Edy 卡号"),
                FelicaService(0x1317, "Edy 余额"),
                FelicaService(0x170F, "Edy 使用记录")
            )
        ),
        felica(
            0x90B7, "KMT", "KMT · 雅加达 · 印度尼西亚", "PT Jaklingko", "雅加达", "印度尼西亚",
            services = listOf(
                FelicaService(0x300B, "KMT 卡号"),
                FelicaService(0x1017, "KMT 余额"),
                FelicaService(0x200F, "KMT 使用记录")
            )
        ),
        felica(
            0x9373, "MRTJ", "MRTJ · 雅加达 · 印度尼西亚", "MRT Jakarta", "雅加达", "印度尼西亚",
            services = listOf(
                FelicaService(0x100B, "MRTJ 卡号"),
                FelicaService(0x10D7, "MRTJ 余额")
            )
        ),
        felica(0x88B4, "FeliCa Lite", "FeliCa Lite · 通用", null, null, null),
        felica(0x12FC, "NDEF", "FeliCa NDEF · 通用", null, null, null)
    )

    val CLASSIC: List<ClassicEntry> = listOf(
        ClassicEntry(
            Card(
                title = "Oyster",
                subtitle = "Oyster · 伦敦 · 英国",
                cardType = "MIFARE Classic 交通卡 · Oyster",
                issuer = "Transport for London",
                city = "伦敦",
                country = "英国",
                note = "按 Metrodroid 的 Oyster 扇区 0 魔数识别；Oyster 专有密钥不在公开库中。"
            )
        ) { block1, block2 ->
            Hex.string(block1) == "964142434445464748494A4B4C4D0101" &&
                block2.all { (it.toInt() and 0xFF) == 0xFF }
        },
        ClassicEntry(
            Card(
                title = "Go card",
                subtitle = "Go card · 布里斯班 · 澳大利亚",
                cardType = "MIFARE Classic 交通卡 · Nextfare",
                issuer = "TransLink",
                city = "布里斯班",
                country = "澳大利亚",
                note = "按 Metrodroid 的 Nextfare 系统码识别；完整余额与交易解析尚未接入。"
            )
        ) { block1, _ ->
            block1.size >= 15 &&
                Hex.string(block1.copyOfRange(1, 9)) == "16181A1B1C1D1E1F" &&
                (
                    Hex.string(block1.copyOfRange(9, 15)) == "5A5B20212223" ||
                        Hex.string(block1.copyOfRange(9, 15)) == "202122230101"
                    )
        },
        ClassicEntry(
            Card(
                title = "TAP",
                subtitle = "Transit Access Pass · 洛杉矶 · 美国",
                cardType = "MIFARE Classic 交通卡 · Nextfare",
                issuer = "LA Metro",
                city = "洛杉矶",
                country = "美国",
                note = "按 Metrodroid 的 Nextfare 扇区 0 魔数识别；完整余额与交易解析尚未接入。"
            )
        ) { block1, block2 ->
            block1.size >= 15 &&
                Hex.string(block1.copyOfRange(1, 15)) == "16181A1B1C1D1E1F010101010101" &&
                block2.size >= 4 && block2.copyOfRange(0, 4).all { it.toInt() == 0 }
        },
        ClassicEntry(
            Card(
                title = "Go-To card",
                subtitle = "Go-To card · 明尼阿波利斯 · 美国",
                cardType = "MIFARE Classic 交通卡 · Nextfare",
                issuer = "Metro Transit",
                city = "明尼阿波利斯",
                country = "美国",
                note = "按 Metrodroid 的 Nextfare 扇区 0 魔数识别；完整余额与交易解析尚未接入。"
            )
        ) { block1, block2 ->
            block1.size >= 15 &&
                Hex.string(block1.copyOfRange(1, 15)) == "16181A1B1C1D1E1F010101010101" &&
                Hex.string(block2) == "3F332211C0CCDDEE3F33221101FE01FE"
        },
        ClassicEntry(
            Card(
                title = "Nextfare 交通卡",
                subtitle = "Nextfare · 多地区",
                cardType = "MIFARE Classic 交通卡 · Nextfare",
                note = "扇区 0 命中 Nextfare 魔数，但未匹配具体城市；只显示公开块原文。"
            )
        ) { block1, _ ->
            block1.size >= 9 &&
                Hex.string(block1.copyOfRange(1, 9)) == "16181A1B1C1D1E1F"
        }
    )

    val ULTRALIGHT: List<UltralightEntry> = listOf(
        UltralightEntry(
            Card(
                title = "HSL",
                subtitle = "HSL · 赫尔辛基 · 芬兰",
                cardType = "MIFARE Ultralight 交通卡 · HSL",
                issuer = "Helsingin seudun liikenne",
                city = "赫尔辛基",
                country = "芬兰",
                note = "按 Metrodroid 的 Ultralight 页面 4 签名识别；只读公开页面。"
            )
        ) { pages ->
            bits(pages, 4 * 32, 4) in 1..2 && bits(pages, 4 * 32 + 8, 24) == 0x924621L
        },
        UltralightEntry(
            Card(
                title = "MRT Ultralight",
                subtitle = "MRT Ultralight · 雅加达 · 印度尼西亚",
                cardType = "MIFARE Ultralight 交通卡 · MRT",
                issuer = "MRT Jakarta",
                city = "雅加达",
                country = "印度尼西亚",
                note = "按 Metrodroid 的页面 3 签名识别；后段页面受密码保护，未尝试密码。"
            )
        ) { pages -> pageInt(pages, 3, 0, 4) == 0x204F2400 },
        UltralightEntry(
            Card(
                title = "OV-chipkaart (single-use)",
                subtitle = "OV-chipkaart 单程票 · 荷兰",
                cardType = "MIFARE Ultralight 交通卡 · OV-chipkaart",
                issuer = "OV-chipkaart",
                city = null,
                country = "荷兰",
                note = "按 Metrodroid 的页面 4 首字节识别；只读公开页面。"
            )
        ) { pages ->
            val first = pageInt(pages, 4, 0, 1)
            first == 0xC0 || first == 0xC8
        },
        UltralightEntry(
            Card(
                title = "Pisa Ultralight",
                subtitle = "Pisa · 比萨 · 意大利",
                cardType = "MIFARE Ultralight 交通卡 · Pisa",
                issuer = "CTT Nord Pisa",
                city = "比萨",
                country = "意大利",
                note = "按 Metrodroid 的页面 4 网络 ID 0x380100 识别；只读公开页面。"
            )
        ) { pages -> pageInt(pages, 4, 0, 3) == 0x380100 },
        UltralightEntry(
            Card(
                title = "Venezia Ultralight",
                subtitle = "Venezia · 威尼斯 · 意大利",
                cardType = "MIFARE Ultralight 交通卡 · Venezia",
                issuer = "ACTV",
                city = "威尼斯",
                country = "意大利",
                note = "按 Metrodroid 的页面 3 签名识别；只读公开页面。"
            )
        ) { pages ->
            pageInt(pages, 3, 0, 2) in setOf(0x30DE, 0x3186, 0x4CA8, 0x6221)
        },
        UltralightEntry(
            Card(
                title = "Troika Ultralight",
                subtitle = "Troika · 莫斯科 · 俄罗斯",
                cardType = "MIFARE Ultralight 交通卡 · Troika",
                issuer = "Московский транспорт",
                city = "莫斯科",
                country = "俄罗斯",
                note = "按 Metrodroid 的页面 4 卡型位识别；只读公开页面。"
            )
        ) { pages -> bits(pages, 4 * 8, 10) in setOf(0x117L, 0x108L, 0x106L) },
        UltralightEntry(
            Card(
                title = "Ventra",
                subtitle = "Ventra · 芝加哥 · 美国",
                cardType = "MIFARE Ultralight 交通卡 · Ventra",
                issuer = "Chicago Transit Authority",
                city = "芝加哥",
                country = "美国",
                note = "按 Metrodroid 的 Ultralight 页面签名识别；只读公开页面。"
            )
        ) { pages -> ventraFamily(pages) && (pageInt(pages, 5, 2, 1) and 0x80) == 0 },
        UltralightEntry(
            Card(
                title = "Compass",
                subtitle = "Compass · 温哥华 · 加拿大",
                cardType = "MIFARE Ultralight 交通卡 · Compass",
                issuer = "TransLink",
                city = "温哥华",
                country = "加拿大",
                note = "按 Metrodroid 的 Ultralight 页面签名识别；只读公开页面。"
            )
        ) { pages -> ventraFamily(pages) && (pageInt(pages, 5, 2, 1) and 0x80) != 0 }
    )

    fun matchDesfire(appIds: Set<Int>): DesfireEntry? =
        DESFIRE.firstOrNull { it.matches(appIds) }

    fun matchDesfireProbe(appId: Int): DesfireEntry? = DESFIRE_PROBES[appId]

    fun desfireProbeIds(): List<Int> = DESFIRE_PROBES.keys.sorted()

    fun matchFelica(systemCodes: Set<Int>): FelicaEntry? =
        FELICA.firstOrNull { entry -> entry.systemCodes.any { it in systemCodes } }

    fun matchFelica(code: Int): FelicaEntry? =
        FELICA.firstOrNull { code in it.systemCodes }

    fun matchClassic(block1: ByteArray, block2: ByteArray): ClassicEntry? =
        CLASSIC.firstOrNull { it.match(block1, block2) }

    fun matchUltralight(pages: ByteArray): UltralightEntry? =
        ULTRALIGHT.firstOrNull { it.match(pages) }

    // AN10787：MAD 的 AID 在块内低字节在前；块 1 = CRC + Info + 扇区 1..7，
    // 块 2 = 扇区 8..15；版本与 MAD 开关在扇区 0 块 3 的 GPB（第 9 字节）。
    data class MadEntry(val sector: Int, val aid: Int) {
        val specialLabel: String?
            get() = when (aid) {
                0x0001 -> "缺陷扇区"
                0x0002 -> "保留"
                0x0003 -> "附加目录"
                0x0004 -> "持卡人信息"
                0x0005 -> "超出容量"
                else -> null
            }

        val isRegistered: Boolean get() = aid > 0x0005
    }

    data class MadInfo(
        val crc: Int,
        val computedCrc: Int,
        val crcValid: Boolean,
        val infoByte: Int,
        val publisherSector: Int?,
        val entries: List<MadEntry>,
        val gpb: Int?,
        val version: Int?,
        val madAvailable: Boolean?,
        val multiApplication: Boolean?,
        val nonPersonalized: Boolean
    ) {
        val aids: List<Int> get() = entries.filter { it.isRegistered }.map { it.aid }

        val summary: String
            get() {
                val versionText = when {
                    nonPersonalized -> "未个性化"
                    gpb == null -> "版本未知"
                    madAvailable == false -> "MAD 未启用"
                    version == 1 -> "v1"
                    version == 2 -> "v2"
                    else -> "版本未知"
                }
                return buildString {
                    append(versionText)
                    append(" · CRC ")
                    append("%02X".format(crc))
                    append(if (crcValid) " 通过" else " 失败（应为 %02X）".format(computedCrc))
                    publisherSector?.let { append(" · 发行方扇区 ").append(it) }
                    if (entries.isEmpty()) {
                        if (crcValid) append(" · 无已注册应用")
                    } else {
                        append(" · ")
                        append(
                            entries.joinToString(" ") { entry ->
                                "S${entry.sector}=%04X".format(entry.aid) +
                                    (entry.specialLabel?.let { "（$it）" } ?: "")
                            }
                        )
                    }
                }
            }
    }

    data class ManufacturerBlock(
        val uidHex: String,
        val bcc: Int,
        val expectedBcc: Int,
        val bccValid: Boolean,
        val sak: Int,
        val atqa: Int,
        val manufacturerHex: String
    )

    // CRC-8/MIFARE-MAD：多项式 0x1D（x^8+x^4+x^3+x^2+1），初值 0xC7，
    // 高位在前；AN10787 写作“预置 0xE3”是位反转后的等价初值。
    fun crc8Mad(data: ByteArray): Int {
        var crc = 0xC7
        for (byte in data) {
            crc = crc xor (byte.toInt() and 0xFF)
            repeat(8) {
                crc = if ((crc and 0x80) != 0) {
                    (crc shl 1) xor 0x1D
                } else {
                    crc shl 1
                } and 0xFF
            }
        }
        return crc and 0xFF
    }

    fun parseMad(block1: ByteArray, block2: ByteArray, gpb: Int? = null): MadInfo? {
        if (block1.size < 16 || block2.size < 16) return null
        val crc = block1[0].toInt() and 0xFF
        val info = block1[1].toInt() and 0xFF
        val input = ByteArray(31)
        input[0] = block1[1]
        block1.copyInto(input, destinationOffset = 1, startIndex = 2, endIndex = 16)
        block2.copyInto(input, destinationOffset = 15, startIndex = 0, endIndex = 16)
        val computed = crc8Mad(input)

        val version = when {
            gpb == null || (gpb and 0x80) == 0 -> null
            (gpb and 0x03) == 0x01 -> 1
            (gpb and 0x03) == 0x02 -> 2
            else -> null
        }
        val publisher = (if (version == 2) info and 0x3F else info and 0x0F).takeIf { it != 0 }

        val entries = mutableListOf<MadEntry>()
        for (index in 0 until 7) {
            entries += madEntry(1 + index, block1[2 + index * 2], block1[3 + index * 2])
        }
        for (index in 0 until 8) {
            entries += madEntry(8 + index, block2[index * 2], block2[index * 2 + 1])
        }
        val assigned = entries.filter { it.aid != 0x0000 && it.aid != 0xFFFF }

        return MadInfo(
            crc = crc,
            computedCrc = computed,
            crcValid = crc == computed,
            infoByte = info,
            publisherSector = publisher,
            entries = assigned,
            gpb = gpb,
            version = version,
            madAvailable = gpb?.let { (it and 0x80) != 0 },
            multiApplication = gpb?.let { (it and 0x40) != 0 },
            nonPersonalized = gpb == 0x69
        )
    }

    fun gpbLabel(gpb: Int): String {
        val madAvailable = (gpb and 0x80) != 0
        val multiApplication = (gpb and 0x40) != 0
        val version = when (gpb and 0x03) {
            0x01 -> "MAD1"
            0x02 -> "MAD2"
            else -> "MAD 版本未知"
        }
        return "%02Xh · %s · %s · %s%s".format(
            gpb,
            version,
            if (madAvailable) "MAD 可用" else "MAD 未启用",
            if (multiApplication) "多应用" else "单应用",
            if (gpb == 0x69) " · 非个性化" else ""
        )
    }

    fun parseManufacturerBlock(block0: ByteArray): ManufacturerBlock? {
        if (block0.size < 16) return null
        val uid = block0.copyOfRange(0, 4)
        val expectedBcc = uid.fold(0) { acc, byte -> acc xor (byte.toInt() and 0xFF) }
        val bcc = block0[4].toInt() and 0xFF
        return ManufacturerBlock(
            uidHex = Hex.string(uid),
            bcc = bcc,
            expectedBcc = expectedBcc,
            bccValid = bcc == expectedBcc,
            sak = block0[5].toInt() and 0xFF,
            atqa = (block0[6].toInt() and 0xFF) or ((block0[7].toInt() and 0xFF) shl 8),
            manufacturerHex = Hex.string(block0.copyOfRange(8, 16))
        )
    }

    fun sakLabel(sak: Int): String = when (sak) {
        0x08 -> "MIFARE Classic 1K"
        0x18 -> "MIFARE Classic 4K"
        0x28 -> "ISO-DEP + MIFARE Classic 1K 兼容"
        0x38 -> "ISO-DEP + MIFARE Classic 4K 兼容"
        0x09 -> "MIFARE Mini"
        0x20 -> "ISO-DEP（CPU 卡）"
        else -> "未归类"
    }

    private fun madEntry(sector: Int, low: Byte, high: Byte): MadEntry =
        MadEntry(sector, (low.toInt() and 0xFF) or ((high.toInt() and 0xFF) shl 8))

    private fun entry(
        appId: Int,
        title: String,
        subtitle: String,
        issuer: String?,
        city: String?,
        country: String?,
        note: String = DESFIRE_NOTE
    ): DesfireEntry = entry(setOf(appId), title, subtitle, issuer, city, country, note)

    private fun entry(
        required: Set<Int>,
        title: String,
        subtitle: String,
        issuer: String?,
        city: String?,
        country: String?,
        note: String = DESFIRE_NOTE
    ): DesfireEntry = entry(
        required = required,
        anyOf = required,
        probes = required,
        title = title,
        subtitle = subtitle,
        issuer = issuer,
        city = city,
        country = country,
        note = note
    )

    private fun entry(
        required: Set<Int> = emptySet(),
        anyOf: Set<Int>,
        probes: Set<Int> = required + anyOf,
        title: String,
        subtitle: String,
        issuer: String?,
        city: String?,
        country: String?,
        note: String = DESFIRE_NOTE
    ): DesfireEntry = DesfireEntry(
        required = required,
        anyOf = anyOf,
        probes = probes,
        card = Card(
            title = title,
            subtitle = subtitle,
            cardType = "DESFire 交通卡 · $title",
            issuer = issuer,
            city = city,
            country = country,
            note = note
        )
    )

    private fun felica(
        systemCode: Int,
        title: String,
        subtitle: String,
        issuer: String?,
        city: String?,
        country: String?,
        note: String = "Metrodroid 公开 FeliCa 系统码；只读公开服务与块，未解析余额与交易。",
        services: List<FelicaService> = emptyList()
    ): FelicaEntry = FelicaEntry(
        systemCodes = setOf(systemCode),
        card = Card(
            title = title,
            subtitle = subtitle,
            cardType = "FeliCa 交通卡 · $title",
            issuer = issuer,
            city = city,
            country = country,
            note = note
        ),
        services = services
    )

    private fun ventraFamily(pages: ByteArray): Boolean {
        if (pages.size < 7 * 4) return false
        val head = pageInt(pages, 4, 0, 3)
        if (head != 0x0A0400 && head != 0x0A0800) return false
        if (pageInt(pages, 5, 1, 1) != 1) return false
        if (pageInt(pages, 5, 3, 1) != 0) return false
        return pageInt(pages, 6, 0, 3) == 0
    }

    private fun pageInt(pages: ByteArray, page: Int, offset: Int, length: Int): Int {
        val start = page * 4 + offset
        if (start < 0 || length <= 0 || start + length > pages.size) return -1
        var value = 0
        for (index in 0 until length) {
            value = (value shl 8) or (pages[start + index].toInt() and 0xFF)
        }
        return value
    }

    private fun bits(data: ByteArray, offset: Int, length: Int): Long {
        if (offset < 0 || length <= 0 || (offset + length + 7) / 8 > data.size) return -1
        var value = 0L
        for (index in 0 until length) {
            val bitIndex = offset + index
            val bit = (data[bitIndex / 8].toInt() shr (7 - bitIndex % 8)) and 1
            value = (value shl 1) or bit.toLong()
        }
        return value
    }
}
