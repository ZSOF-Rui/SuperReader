package com.superreader.app.protocol

import com.superreader.app.model.ApduLogEntry
import com.superreader.app.model.CardApplication
import com.superreader.app.model.CardCategory
import com.superreader.app.model.CardField
import com.superreader.app.model.CardIdentity
import com.superreader.app.model.CardProtocol
import com.superreader.app.model.CardStatus

// Metrodroid MIFARE Classic 识别路径。尝试公开规范 / 出厂默认密钥，
// 外加用户在设置里为本机卡片导入的密钥；
// 读取可打开的扇区并显示块原文；不暴力破解、不写卡。
class GlobalClassicReader(
    private val transport: MifareBlockTransport,
    private val session: ReadSession,
    private val extraKeys: List<PublicKeyLibrary.Key> = emptyList()
) {
    fun read(): Boolean {
        val keys = PublicKeyLibrary.forCard(extraKeys)
        val sector0 = openReadableSector(0, listOf(1, 2), keys) ?: return false
        val block0 = readBlock(0)
        val block1 = readBlock(1) ?: return false
        val block2 = readBlock(2) ?: return false
        // 只从扇区尾块取 GPB，不保存 Key A/Key B 或访问位原文。
        val block3 = readBlock(3)
        val gpb = block3?.getOrNull(9)?.toInt()?.and(0xFF)

        val entry = GlobalCardCatalog.matchClassic(block1, block2) ?: return false
        session.markTransit()

        val mad = GlobalCardCatalog.parseMad(block1, block2, gpb)
        val manufacturer = block0?.let(GlobalCardCatalog::parseManufacturerBlock)
        val usedKeys = linkedSetOf(sector0.key.label)
        block0?.let {
            session.addRawHex("MIFARE", CardProtocol.GLOBAL_TRANSIT, 0, 0, Hex.string(it), "扇区 0 块 0（厂商块）")
        }
        session.addRawHex("MIFARE", CardProtocol.GLOBAL_TRANSIT, 0, 1, Hex.string(block1), "扇区 0 块 1")
        session.addRawHex("MIFARE", CardProtocol.GLOBAL_TRANSIT, 0, 2, Hex.string(block2), "扇区 0 块 2")

        var readableSectors = 1
        var storedBlocks = 3
        var attempts = keys.size
        var maxAttemptsReached = false
        for (sector in 1 until transport.sectorCount) {
            if (storedBlocks >= MAX_STORED_BLOCKS) break
            if (attempts >= MAX_AUTH_ATTEMPTS) {
                maxAttemptsReached = true
                break
            }
            val perSector = blocksPerSector(sector)
            val first = firstBlock(sector)
            val opened = openReadableSector(sector, listOf(first), keys) ?: continue
            usedKeys += opened.key.label
            readableSectors++
            for (offset in 0 until perSector - 1) {
                val data = readBlock(first + offset) ?: continue
                session.addRawHex(
                    "MIFARE",
                    CardProtocol.GLOBAL_TRANSIT,
                    sector,
                    offset,
                    Hex.string(data),
                    "扇区 $sector 块 $offset"
                )
                storedBlocks++
                if (storedBlocks >= MAX_STORED_BLOCKS) break
            }
        }

        val fields = mutableListOf<CardField>()
        session.addFieldIfValue(fields, "MIFARE UID", transport.uidHex, mono = true)
        fields += CardField("芯片", transport.typeLabel)
        fields += CardField("扇区数", transport.sectorCount.toString(), mono = true)
        fields += CardField("可读扇区", "$readableSectors / ${transport.sectorCount}（公开密钥）")
        fields += CardField("公开密钥", usedKeys.joinToString(" / "), mono = true)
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
        }
        gpb?.let { fields += CardField("GPB", GlobalCardCatalog.gpbLabel(it), mono = true) }
        if (mad != null) {
            fields += CardField("MAD", mad.summary, mono = true)
        }
        fields += CardField("读取范围", "公开密钥可读扇区；未破解、未写卡")
        fields += CardField("解析状态", "已识别卡种；余额与交易解析待后续版本")
        if (maxAttemptsReached) {
            fields += CardField("读取限制", "认证尝试达到 $MAX_AUTH_ATTEMPTS 次后停止")
        }

        val identity = CardIdentity(
            title = entry.card.title,
            subtitle = entry.card.subtitle,
            category = CardCategory.TRANSIT,
            number = transport.uidHex,
            numberLabel = "MIFARE UID",
            numberSensitive = false,
            issuer = entry.card.issuer,
            city = entry.card.city,
            country = entry.card.country,
            cardType = entry.card.cardType,
            status = CardStatus.UNKNOWN,
            protocols = listOf(CardProtocol.GLOBAL_TRANSIT),
            note = entry.card.note,
            fields = fields
        )
        session.setTransitIdentity(identity, identity.title)
        session.addApplication(
            CardApplication(
                aid = "MIFARE",
                label = entry.card.title,
                protocol = CardProtocol.GLOBAL_TRANSIT,
                fields = listOf(
                    CardField("标准", transport.typeLabel, mono = true),
                    CardField("读取方式", "公开密钥 Key A", mono = true),
                    CardField("可读扇区", "$readableSectors / ${transport.sectorCount}", mono = true)
                ),
                note = "Metrodroid MIFARE Classic 公开密钥兼容"
            )
        )
        session.extraLogs += ApduLogEntry(
            command = "MIFARE AUTH/READ",
            response = "可读扇区 $readableSectors/${transport.sectorCount} · 块 $storedBlocks",
            note = "仅公开密钥；未破解、未写卡"
        )
        session.warnOnce(
            "已按公开密钥识别 ${entry.card.title}，读取 $readableSectors/${transport.sectorCount} 个扇区；" +
                "未暴力破解、未写卡，余额与交易解析待后续版本。"
        )
        if (manufacturer != null && !manufacturer.bccValid) {
            session.warnOnce(
                "厂商块 BCC 校验失败（UID 异或应为 %02X，块内为 %02X）；" +
                    "厂商块可能被改写或不是标准 MIFARE 格式。".format(
                        manufacturer.expectedBcc,
                        manufacturer.bcc
                    )
            )
        }
        if (mad != null && !mad.crcValid && mad.madAvailable == true) {
            session.warnOnce(
                "MAD CRC 校验失败（块内 %02X，按 AN10787 应为 %02X）；AID 列表仅供参考。".format(
                    mad.crc,
                    mad.computedCrc
                )
            )
        }
        if (mad?.version == 2 && transport.sectorCount < 17) {
            session.warnOnce(
                "GPB 标记为 MAD2，但当前卡只有 ${transport.sectorCount} 个扇区（无扇区 0x10）；" +
                    "GPB 与容量矛盾，可能是非标准写入。"
            )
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
        const val MAX_STORED_BLOCKS = 150
        const val MAX_AUTH_ATTEMPTS = 168
    }
}
