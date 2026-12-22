package com.superreader.app.protocol

import com.superreader.app.model.ApduLogEntry
import com.superreader.app.model.CardApplication
import com.superreader.app.model.CardCategory
import com.superreader.app.model.CardField
import com.superreader.app.model.CardIdentity
import com.superreader.app.model.CardProtocol
import com.superreader.app.model.CardStatus

// SAK 0x28 双接口 CPU 卡的 MIFARE 兼容区，以及普通 MIFARE Classic 门禁/校园卡。
// 尝试公开/出厂默认 Key A，外加用户在设置里为本机卡片导入的密钥；不破解、不写卡。
class CampusClassicReader(
    private val transport: MifareBlockTransport,
    private val session: ReadSession,
    private val dualInterface: Boolean = false,
    private val extraKeys: List<PublicKeyLibrary.Key> = emptyList()
) {
    fun read(): Boolean {
        val sectorCount = transport.sectorCount
        if (sectorCount <= 0) return false

        val keys = PublicKeyLibrary.forCard(extraKeys)
        var attempts = 0
        val sector0Opened = openReadableSector(0, listOf(1, 2), keys)
        val sector0Key = sector0Opened?.key

        val block0 = if (sector0Key != null) readBlock(0) else null
        val block1 = if (sector0Key != null) readBlock(1) else null
        val block2 = if (sector0Key != null) readBlock(2) else null
        // 块 3 是扇区尾块，只取 GPB（第 9 字节）；绝不保存 Key A/Key B 或访问位原文。
        val block3 = if (sector0Key != null) readBlock(3) else null
        val gpb = block3?.getOrNull(9)?.toInt()?.and(0xFF)
        val manufacturer = block0?.let(GlobalCardCatalog::parseManufacturerBlock)
        val hasData = listOfNotNull(block1, block2).any { data ->
            data.any { (it.toInt() and 0xFF) != 0xFF && it.toInt() != 0 }
        }
        if (!dualInterface && !hasData) return false

        val mad = if (block1 != null && block2 != null) {
            GlobalCardCatalog.parseMad(block1, block2, gpb)
        } else {
            null
        }

        var readableSectors = if (sector0Key != null) 1 else 0
        var storedBlocks = 0
        val usedKeys = linkedSetOf<String>()
        sector0Key?.let { usedKeys += it.label }
        block0?.let {
            session.addRawHex("MIFARE", CardProtocol.UNKNOWN, 0, 0, Hex.string(it), "扇区 0 块 0（厂商块）")
            storedBlocks++
        }
        block1?.let {
            session.addRawHex("MIFARE", CardProtocol.UNKNOWN, 0, 1, Hex.string(it), "扇区 0 块 1")
            storedBlocks++
        }
        block2?.let {
            session.addRawHex("MIFARE", CardProtocol.UNKNOWN, 0, 2, Hex.string(it), "扇区 0 块 2")
            storedBlocks++
        }

        var maxAttemptsReached = false
        if (sector0Key != null) {
            for (sector in 1 until sectorCount) {
                if (storedBlocks >= MAX_STORED_BLOCKS) break
                if (attempts >= MAX_AUTH_ATTEMPTS) {
                    maxAttemptsReached = true
                    break
                }
                val perSector = blocksPerSector(sector)
                val first = firstBlock(sector)
                val opened = openReadableSector(sector, listOf(first), keys) ?: continue
                val key = opened.key
                usedKeys += key.label
                readableSectors++
                for (offset in 0 until perSector - 1) {
                    val data = readBlock(first + offset) ?: continue
                    session.addRawHex(
                        "MIFARE",
                        CardProtocol.UNKNOWN,
                        sector,
                        offset,
                        Hex.string(data),
                        "扇区 $sector 块 $offset"
                    )
                    storedBlocks++
                    if (storedBlocks >= MAX_STORED_BLOCKS) break
                }
            }
        }

        val fields = mutableListOf<CardField>()
        transport.uidHex?.takeIf { it.isNotBlank() }?.let {
            fields += CardField("UID", it, mono = true)
        }
        fields += CardField("芯片", transport.typeLabel)
        fields += CardField("扇区数", sectorCount.toString(), mono = true)
        fields += CardField(
            "卡类型",
            if (dualInterface) {
                "双接口 CPU 卡（ISO-DEP + MIFARE Classic 兼容区）"
            } else {
                "MIFARE Classic 门禁/校园卡"
            }
        )
        if (manufacturer != null) {
            fields += CardField(
                "BCC",
                if (manufacturer.bccValid) {
                    "%02X（校验通过）".format(manufacturer.bcc)
                } else {
                    "%02X（校验失败，应为 %02X）".format(manufacturer.bcc, manufacturer.expectedBcc)
                },
                mono = true
            )
            fields += CardField(
                "SAK",
                "%02Xh · %s".format(manufacturer.sak, GlobalCardCatalog.sakLabel(manufacturer.sak)),
                mono = true
            )
            fields += CardField("ATQA", "%04Xh".format(manufacturer.atqa), mono = true)
        } else {
            transport.sak?.let {
                fields += CardField(
                    "SAK",
                    "%02Xh · %s".format(it, GlobalCardCatalog.sakLabel(it)),
                    mono = true
                )
            }
            transport.atqa?.let { fields += CardField("ATQA", "%04Xh".format(it), mono = true) }
        }
        fields += CardField(
            "可读扇区",
            if (sector0Key != null) {
                "$readableSectors / $sectorCount（公开密钥）"
            } else {
                "0 / $sectorCount（受保护）"
            }
        )
        if (usedKeys.isNotEmpty()) {
            fields += CardField("公开密钥", usedKeys.joinToString(" / "), mono = true)
        }
        fields += CardField(
            "GPB",
            when {
                sector0Key == null -> "未读取（扇区 0 受保护）"
                gpb == null -> "未读取（扇区 0 块 3 不可读）"
                else -> GlobalCardCatalog.gpbLabel(gpb)
            },
            mono = true
        )
        fields += CardField(
            "MAD",
            when {
                sector0Key == null -> "未读取（扇区 0 受保护）"
                mad == null -> "未发现（非 MAD 格式）"
                !mad.crcValid && mad.entries.isEmpty() -> "未发现有效 MAD（CRC 失败）"
                else -> mad.summary
            },
            mono = true
        )
        block0?.let { fields += CardField("厂商块", Hex.string(it), mono = true) }
        manufacturer?.manufacturerHex
            ?.takeIf { it != "0000000000000000" && it != "FFFFFFFFFFFFFFFF" }
            ?.let { fields += CardField("厂商数据", it, mono = true) }
        fields += CardField("发卡单位", "未从公开数据确认；保存后可在卡包中重命名")
        fields += CardField("读取范围", "MIFARE 公开扇区；未破解、未写卡")
        fields += CardField("解析状态", "未识别业务应用；余额、消费与门禁权限需发卡方密钥")
        if (maxAttemptsReached) {
            fields += CardField("读取限制", "认证尝试达到 $MAX_AUTH_ATTEMPTS 次后停止")
        }

        val identity = CardIdentity(
            title = if (dualInterface) "校园卡 · 双接口 CPU 卡" else "校园卡 / 门禁卡",
            subtitle = if (dualInterface) {
                "MIFARE Classic 兼容区 · 只读公开扇区"
            } else {
                "${transport.typeLabel} · 只读公开扇区"
            },
            category = CardCategory.SOURCE,
            number = transport.uidHex,
            numberLabel = "UID",
            numberSensitive = false,
            cardType = if (dualInterface) {
                "双接口 CPU 卡 · 仅公开数据"
            } else {
                "MIFARE Classic 门禁/校园卡 · 仅公开数据"
            },
            status = CardStatus.UNKNOWN,
            protocols = emptyList(),
            note = if (dualInterface) {
                "这张卡同时提供 ISO-DEP 与 MIFARE Classic 接口，常见于 SAK 0x28 双接口 CPU 校园卡。" +
                    "CPU 应用需要发卡方密钥，本应用未读取；MIFARE 兼容区只尝试公开/出厂默认密钥，" +
                    "未破解、未写卡。可在卡包中重命名以标注学校。"
            } else {
                "这张卡按 MIFARE Classic 门禁/校园卡识别；只尝试公开/出厂默认密钥，" +
                    "未破解、未写卡，余额与门禁权限需发卡方密钥。可在卡包中重命名以标注用途。"
            },
            fields = fields
        )
        session.setSourceIdentity(identity)
        session.addApplication(
            CardApplication(
                aid = "MIFARE",
                label = if (dualInterface) "双接口 CPU 卡（MIFARE 兼容区）" else "校园 / 门禁卡",
                protocol = CardProtocol.UNKNOWN,
                fields = listOf(
                    CardField("读取方式", "公开/出厂默认 Key A", mono = true),
                    CardField("可读扇区", "$readableSectors / $sectorCount", mono = true)
                ),
                note = "只读公开扇区；未破解、未写卡"
            )
        )
        session.extraLogs += ApduLogEntry(
            command = "MIFARE AUTH/READ",
            response = "可读扇区 $readableSectors/$sectorCount · 块 $storedBlocks",
            note = "仅公开密钥；未破解、未写卡"
        )
        session.warnOnce(
            if (dualInterface) {
                "已识别为双接口 CPU 卡；MIFARE 兼容区读取 $readableSectors/$sectorCount 个扇区，" +
                    "CPU 应用与受保护扇区未读取，未破解、未写卡。"
            } else {
                "已按 MIFARE Classic 门禁/校园卡识别；读取 $readableSectors/$sectorCount 个公开扇区，" +
                    "未破解、未写卡。"
            }
        )
        if (sector0Key == null) {
            session.warnOnce("扇区 0 未被公开密钥打开；已按芯片类型识别，未尝试专有密钥。")
        }
        if (manufacturer != null && !manufacturer.bccValid) {
            session.warnOnce(
                "厂商块 BCC 校验失败（UID 异或应为 %02X，块内为 %02X）；" +
                    "厂商块可能被改写或不是标准 MIFARE 格式。".format(
                        manufacturer.expectedBcc,
                        manufacturer.bcc
                    )
            )
        }
        if (manufacturer != null &&
            ((transport.sak != null && transport.sak != manufacturer.sak) ||
                (transport.atqa != null && transport.atqa != manufacturer.atqa))
        ) {
            session.warnOnce(
                "厂商块 SAK/ATQA 与 NFC 层不一致（块内 %02X/%04X，NFC 层 %02X/%04X）；" +
                    "厂商块可能被改写。".format(
                        manufacturer.sak,
                        manufacturer.atqa,
                        transport.sak ?: manufacturer.sak,
                        transport.atqa ?: manufacturer.atqa
                    )
            )
        }
        if (sector0Key != null && block3 == null) {
            session.warnOnce("扇区 0 块 3（GPB）不可读；MAD 版本与类型未知。")
        }
        if (gpb == 0x69) {
            session.warnOnce("GPB 为 69h（非个性化）；MAD 目录仅供参考。")
        }
        if (mad != null && !mad.crcValid && (mad.entries.isNotEmpty() || mad.madAvailable == true)) {
            session.warnOnce(
                "MAD CRC 校验失败（块内 %02X，按 AN10787 应为 %02X）；AID 列表仅供参考。".format(
                    mad.crc,
                    mad.computedCrc
                )
            )
        }
        if (mad?.version == 2 && sectorCount < 17) {
            session.warnOnce(
                "GPB 标记为 MAD2，但当前卡只有 $sectorCount 个扇区（无扇区 0x10）；" +
                    "GPB 与容量矛盾，可能是非标准写入。"
            )
        }
        if (mad != null && mad.madAvailable == false && mad.crcValid &&
            mad.entries.isNotEmpty() && gpb != 0x69
        ) {
            session.warnOnce("GPB 的 DA 位为 0（MAD 未启用），但块 1/2 含有效 MAD；仅按原始数据展示。")
        }
        return true
    }

    private data class OpenedSector(val key: PublicKeyLibrary.Key, val keyA: Boolean)

    private fun openReadableSector(
        sector: Int,
        probeBlocks: List<Int>,
        keys: List<PublicKeyLibrary.Key>
    ): OpenedSector? {
        for (key in keys) {
            for (keyA in listOf(true, false)) {
                val authenticated = runCatching {
                    transport.authenticateSector(sector, key.bytes, keyA)
                }.getOrDefault(false)
                if (!authenticated) continue
                val readable = probeBlocks.all { block ->
                    val data = runCatching { transport.readBlock(block) }.getOrNull()
                    data != null && data.size == 16
                }
                if (readable) return OpenedSector(key, keyA)
            }
        }
        return null
    }

    private fun readBlock(absolute: Int): ByteArray? =
        runCatching { transport.readBlock(absolute) }.getOrNull()

    private fun blocksPerSector(sector: Int): Int = if (sector < 32) 4 else 16

    private fun firstBlock(sector: Int): Int =
        if (sector < 32) sector * 4 else 128 + (sector - 32) * 16

    private companion object {
        const val MAX_STORED_BLOCKS = 96
        const val MAX_AUTH_ATTEMPTS = 168
    }
}
