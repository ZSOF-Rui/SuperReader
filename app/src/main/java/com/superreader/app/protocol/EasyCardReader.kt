package com.superreader.app.protocol

import com.superreader.app.model.ApduLogEntry
import com.superreader.app.model.CardApplication
import com.superreader.app.model.CardCategory
import com.superreader.app.model.CardField
import com.superreader.app.model.CardIdentity
import com.superreader.app.model.CardProtocol
import com.superreader.app.model.TransactionDirection
import com.superreader.app.model.TransactionInfo
import com.superreader.app.model.TransactionMode
import com.superreader.app.model.WalletInfo
import com.superreader.app.model.statusFor
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class EasyCardReader(
    private val transport: MifareBlockTransport,
    private val session: ReadSession
) {
    private data class OpenedSector(val key: PublicKeyLibrary.Key, val keyA: Boolean)

    private val publicKeys: List<PublicKeyLibrary.Key> = PublicKeyLibrary.forCard(emptyList())
    private val openedSectors = mutableMapOf<Int, OpenedSector>()

    fun read(): Boolean {
        val magic = readBlock(0, 1, "校验扇区 0") ?: return false
        if (!magic.contentEquals(MAGIC)) {
            session.warnOnce("这张 MIFARE Classic 卡不是悠游卡（扇区 0 标识不匹配）")
            return false
        }
        session.markTransit()

        val uid = transport.uidHex
        val fields = mutableListOf<CardField>()
        session.addFieldIfValue(fields, "MIFARE UID", uid, mono = true)
        fields += CardField("芯片", transport.typeLabel)
        fields += CardField("扇区数", transport.sectorCount.toString(), mono = true)
        fields += CardField("读取方式", "MIFARE Classic 默认 Key A")
        fields += CardField("余额位置", "扇区 2 · 块 0", mono = true)
        fields += CardField("加值位置", "扇区 2 · 块 2", mono = true)

        val identity = CardIdentity(
            title = "悠游卡",
            subtitle = "EasyCard · 中国台湾",
            category = CardCategory.TRANSIT,
            number = uid,
            numberLabel = "MIFARE UID",
            numberSensitive = false,
            issuer = "悠遊卡股份有限公司",
            city = "台北",
            country = "中国台湾",
            cardType = "悠游卡 · 非接触储值卡",
            status = statusFor(null),
            protocols = listOf(CardProtocol.EASYCARD),
            note = "MIFARE Classic 默认密钥读取；实验功能，余额与最近记录尚未在真卡上验收。",
            fields = fields
        )
        session.setTransitIdentity(identity, identity.title)

        val balanceBlock = readBlock(2, 0, "读取余额")
        val balanceUnits = balanceBlock?.let { littleEndian(it, 0, 4) }
        val balanceCents = balanceUnits?.times(100)
        if (balanceCents != null) {
            session.addRaw("MIFARE", CardProtocol.EASYCARD, 2, 0, balanceBlock!!, "悠游卡余额")
            session.addWallet(
                WalletInfo(
                    label = "悠游卡余额",
                    balanceCents = balanceCents,
                    currency = "TWD",
                    protocol = CardProtocol.EASYCARD,
                    source = "MIFARE Classic sector 2 block 0"
                )
            )
        } else {
            session.warnOnce("悠游卡余额读取失败")
        }

        session.addApplication(
            CardApplication(
                aid = "MIFARE",
                label = "EasyCard",
                protocol = CardProtocol.EASYCARD,
                fields = listOf(
                    CardField("标准", "MIFARE Classic 1K", mono = true),
                    CardField("标识", Hex.string(MAGIC), mono = true)
                )
            )
        )

        readRecords()
        session.warnOnce("实验功能：悠游卡仅尝试公开默认密钥，未做密钥破解")
        return true
    }

    private fun readRecords() {
        val seen = hashSetOf<Long>()
        readBlock(2, 2, "读取加值记录")?.let { data ->
            parseRecord(data, 2, 2, topUp = true)?.let { transaction ->
                session.addRaw("MIFARE", CardProtocol.EASYCARD, 2, 2, data, "悠游卡加值记录")
                if (seen.add(transaction.epochMillis ?: -1L)) {
                    session.addTransaction(transaction)
                }
            }
        }
        val sectors = listOf(3 to listOf(1, 2), 4 to listOf(0, 1, 2), 5 to listOf(0, 1, 2))
        for ((sector, blocks) in sectors) {
            for (block in blocks) {
                val data = readBlock(sector, block, "读取交易记录 扇区 $sector 块 $block") ?: continue
                if (data.all { it.toInt() == 0 }) continue
                val transaction = parseRecord(data, sector, block, topUp = false) ?: continue
                session.addRaw("MIFARE", CardProtocol.EASYCARD, sector, block, data, "悠游卡交易记录")
                if (seen.add(transaction.epochMillis ?: -1L)) {
                    session.addTransaction(transaction)
                }
            }
        }
    }

    private fun readBlock(sector: Int, block: Int, note: String): ByteArray? {
        val absolute = sector * BLOCKS_PER_SECTOR + block
        val opened = openedSectors[sector] ?: findReadableSector(sector, absolute)
        if (opened == null) {
            session.warnOnce("MIFARE Classic 扇区 $sector 无法用公开/出厂默认密钥读取：未尝试其他密钥或破解")
            return null
        }
        val started = System.nanoTime()
        val data = runCatching { transport.readBlock(absolute) }.getOrElse { error ->
            session.extraLogs += ApduLogEntry(
                command = "READ BLOCK ${absolute.toString(16).uppercase()}",
                response = "读取失败: ${error.message ?: error.javaClass.simpleName}",
                note = note
            )
            return null
        }
        session.extraLogs += ApduLogEntry(
            command = "AUTH S$sector (${if (opened.keyA) "Key A" else "Key B"}) / READ B$block",
            response = Hex.string(data),
            note = "$note · 绝对块 $absolute · ${opened.key.label}",
            elapsedMs = (System.nanoTime() - started) / 1_000_000
        )
        return data
    }

    /**
     * 认证成功不等于当前密钥有读权限：MIFARE Classic 的访问位可以让 Key A 只认证通过、
     * 却只允许 Key B 读数据块。逐个尝试公开/出厂默认密钥的两侧，并以实际读到 16 字节
     * 数据块作为成功条件；仍不遍历字典、不破解专有密钥。
     */
    private fun findReadableSector(sector: Int, probeBlock: Int): OpenedSector? {
        for (key in publicKeys) {
            for (keyA in listOf(true, false)) {
                val authenticated = runCatching {
                    transport.authenticateSector(sector, key.bytes, keyA)
                }.getOrDefault(false)
                if (!authenticated) continue
                val probe = runCatching { transport.readBlock(probeBlock) }.getOrNull()
                if (probe != null && probe.size == 16) {
                    return OpenedSector(key, keyA).also { openedSectors[sector] = it }
                }
            }
        }
        return null
    }

    private fun parseRecord(data: ByteArray, sector: Int, block: Int, topUp: Boolean): TransactionInfo? {
        if (data.size < 16) return null
        val timestamp = littleEndian(data, 1, 4)
        if (timestamp !in 946_684_800L..4_102_444_800L) return null
        val endTap = (data[5].toInt() and 0xFF) == 0x11
        val amountUnits = littleEndian(data, 6, 2)
        val location = data[11].toInt() and 0xFF
        val machine = littleEndian(data, 12, 4)
        val time = Instant.ofEpochSecond(timestamp).atZone(TAIPEI)
        val date = time.format(DATE_FORMAT)
        val clock = time.format(TIME_FORMAT)
        val mode = when {
            topUp -> TransactionMode.TOP_UP
            location == 5 -> TransactionMode.BUS
            location == 1 -> TransactionMode.RETAIL
            else -> TransactionMode.METRO
        }
        val direction: TransactionDirection
        val title: String
        if (topUp) {
            direction = TransactionDirection.TOP_UP
            title = "悠游卡加值"
        } else if (amountUnits > 0) {
            direction = TransactionDirection.SPEND
            title = when (mode) {
                TransactionMode.BUS -> "公车扣款"
                TransactionMode.RETAIL -> "小额消费"
                else -> "捷运扣款"
            }
        } else if (mode == TransactionMode.METRO) {
            direction = if (endTap) TransactionDirection.EXIT else TransactionDirection.ENTRY
            title = if (endTap) "捷运出站" else "捷运进站"
        } else {
            return null
        }
        val place = when (mode) {
            TransactionMode.BUS -> "公车"
            TransactionMode.RETAIL -> "商户位置码 $location · 机器 %08X".format(machine)
            else -> "站位代码 $location"
        }
        return TransactionInfo(
            id = "EASYCARD-$sector-$block-${Hex.string(data)}",
            date = date,
            time = clock,
            epochMillis = timestamp * 1000,
            amountCents = amountUnits * 100,
            currency = "TWD",
            direction = direction,
            mode = mode,
            title = title,
            subtitle = "台北 · $place",
            city = "台北",
            terminal = String.format("位置 %d · 机器 %08X", location, machine),
            protocol = CardProtocol.EASYCARD,
            rawHex = Hex.string(data)
        )
    }

    private fun littleEndian(data: ByteArray, start: Int, length: Int): Long {
        if (start < 0 || length <= 0 || start + length > data.size) return 0
        return Hex.long(data.copyOfRange(start, start + length).reversedArray())
    }

    companion object {
        val MAGIC = Hex.bytes("0E140001070208030904081000000000")
        val DEFAULT_KEY = ByteArray(6) { 0xFF.toByte() }
        private const val BLOCKS_PER_SECTOR = 4
        private val TAIPEI: ZoneId = ZoneId.of("Asia/Taipei")
        private val DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
        private val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")
    }
}
