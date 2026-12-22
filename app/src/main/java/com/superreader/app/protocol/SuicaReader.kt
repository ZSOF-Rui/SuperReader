package com.superreader.app.protocol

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
import java.time.LocalDate
import java.time.ZoneId

class SuicaReader(
    private val transport: FelicaTransport,
    private val session: ReadSession
) {
    fun read(): Boolean {
        val idm = transport.idm()
        if (idm.size != 8) return false
        val channel = FelicaChannel(transport, session.extraLogs)
        val attribute = channel.readBlock(SERVICE_ATTRIBUTE, 0) ?: return false
        if (attribute.size < 16) {
            session.warnOnce("日本 IC 卡属性块长度异常，未解析余额")
            return true
        }
        val balanceYen = littleEndian(attribute, 11, 2)
        if (!isValidBalance(balanceYen)) {
            session.warnOnce("日本 IC 卡余额字段异常（$balanceYen 日元），未按日本交通 IC 解析")
            return true
        }
        val cardCode = (attribute[8].toInt() and 0xFF) ushr 4
        val areaCode = attribute[8].toInt() and 0x0F
        val brand = brandFor(cardCode)

        session.markTransit()
        session.addRaw(AID, brand.protocol, SERVICE_ATTRIBUTE, 0, attribute, "属性信息（余额）")

        val history = readHistory(channel)
        val records = history.takeWhile { it.size == 16 && it[0].toInt() != 0 }
        records.forEachIndexed { index, block ->
            session.addRaw(AID, brand.protocol, SERVICE_HISTORY, index, block, "交易历史 #$index")
        }

        val fields = mutableListOf(
            CardField("系统代码", "0003", mono = true),
            CardField("属性服务", "008B", mono = true),
            CardField("历史服务", "090F", mono = true),
            CardField("卡种/地域字节", String.format("%02X", attribute[8]), mono = true),
            CardField("卡种代号", "$cardCode（${brand.codeLabel}）"),
            CardField("地域代号", "$areaCode（仅原始值，未解析）", mono = true),
            CardField("交易历史", "${records.size} 条（最多 $HISTORY_BLOCKS 条）"),
            CardField("读取方式", "FeliCa 06 Read Without Encryption", mono = true)
        )
        if (records.isEmpty()) {
            fields += CardField("历史状态", "未读取到交易历史")
        }

        val identity = CardIdentity(
            title = brand.title,
            subtitle = brand.subtitle,
            category = CardCategory.TRANSIT,
            number = Hex.string(idm),
            numberLabel = "FeliCa IDm",
            numberSensitive = false,
            issuer = brand.issuer,
            country = "日本",
            cardType = "日本交通 IC 卡 · 电子钱包",
            status = statusFor(null),
            protocols = listOf(brand.protocol),
            note = brand.note + " 余额与历史均来自无密钥服务；站名需要离线站名库，实验功能仅显示站码。",
            fields = fields
        )
        session.setTransitIdentity(identity, identity.title)

        session.addWallet(
            WalletInfo(
                label = brand.walletLabel,
                balanceCents = balanceYen * 100L,
                currency = "JPY",
                protocol = brand.protocol,
                source = "FeliCa 008B / block 00"
            )
        )

        session.addApplication(
            CardApplication(
                aid = SYSTEM_CODE_HEX,
                label = "${brand.title} (FeliCa)",
                protocol = brand.protocol,
                fields = listOf(
                    CardField("标准", "FeliCa / JIS X 6319-4", mono = true),
                    CardField("System Code", SYSTEM_CODE_HEX, mono = true),
                    CardField("卡种代号", cardCode.toString(), mono = true),
                    CardField("余额服务", "008B", mono = true),
                    CardField("历史服务", "090F", mono = true)
                )
            )
        )

        records.forEachIndexed { index, block ->
            val previousBalance = records.getOrNull(index + 1)?.let { littleEndian(it, 10, 2) }
            parseHistoryBlock(
                block,
                previousBalance,
                index,
                brand.transactionBrand,
                brand.protocol
            )?.let(session::addTransaction)
        }

        if (records.isEmpty()) {
            session.warnOnce("日本 IC 卡余额已读取，但交易历史读取失败或为空：${channel.lastError ?: "服务不可用"}")
        }
        session.warnOnce("实验功能：日本 IC 卡仅读取余额与最近 $HISTORY_BLOCKS 条历史，未解析站名与定期券")
        return true
    }

    private fun readHistory(channel: FelicaChannel): List<ByteArray> {
        val collected = mutableListOf<ByteArray>()
        var start = 0
        while (start < HISTORY_BLOCKS) {
            val count = minOf(HISTORY_CHUNK, HISTORY_BLOCKS - start)
            val blocks = channel.readBlocks(
                SERVICE_HISTORY,
                IntArray(count) { start + it }
            ) ?: break
            collected += blocks
            if (blocks.size < count) break
            if (blocks.any { block -> block.all { it.toInt() == 0 } }) break
            start += count
        }
        return collected
    }

    internal data class JapanIcBrand(
        val title: String,
        val subtitle: String,
        val issuer: String,
        val protocol: CardProtocol,
        val codeLabel: String,
        val walletLabel: String,
        val transactionBrand: String,
        val note: String
    )

    companion object {
        const val AID = "0003"
        const val SYSTEM_CODE_HEX = "0003"
        const val SERVICE_ATTRIBUTE = 0x008B
        const val SERVICE_HISTORY = 0x090F
        const val HISTORY_BLOCKS = 20
        private const val HISTORY_CHUNK = 14
        // Suica/PASMO 等日本交通 IC 的余额上限为 20,000 日元
        private const val MAX_BALANCE_YEN = 20_000
        private val TOKYO: ZoneId = ZoneId.of("Asia/Tokyo")
        private val DATE_FORMAT = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd")
        private val TIMESTAMP_FORMAT = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

        internal fun isValidBalance(yen: Int): Boolean = yen in 0..MAX_BALANCE_YEN

        // 008B 属性块 byte 8：高 4 位卡种代号，低 4 位地域代号；
        // 代号 2 为 Suica / PASMO / PiTaPa / TOICA 共用，公开字段无法再细分。
        internal fun brandFor(cardCode: Int): JapanIcBrand = when (cardCode) {
            3 -> JapanIcBrand(
                title = "ICOCA",
                subtitle = "ICOCA · 日本交通 IC 卡",
                issuer = "西日本旅客铁道（JR 西日本）",
                protocol = CardProtocol.ICOCA,
                codeLabel = "ICOCA",
                walletLabel = "ICOCA 余额",
                transactionBrand = "ICOCA",
                note = "根据 FeliCa 属性块 008B 的卡种代号 3 识别为 ICOCA；" +
                    "余额与历史按日本交通 IC 共同布局读取。"
            )
            2 -> JapanIcBrand(
                title = "Suica / PASMO",
                subtitle = "Suica / PASMO · 日本交通 IC 卡",
                issuer = "JR 东日本 / PASMO 协议",
                protocol = CardProtocol.SUICA,
                codeLabel = "Suica / PASMO / PiTaPa / TOICA 共用",
                walletLabel = "Suica / PASMO 余额",
                transactionBrand = "Suica / PASMO",
                note = "FeliCa 属性块 008B 的卡种代号 2 由 Suica、PASMO、PiTaPa、TOICA 共用，" +
                    "无法仅凭该字段区分具体品牌；余额与历史按共同布局读取。"
            )
            else -> JapanIcBrand(
                title = "日本交通 IC",
                subtitle = "FeliCa · 日本交通 IC 卡",
                issuer = "日本交通 IC 卡发行方",
                protocol = CardProtocol.SUICA,
                codeLabel = "未识别（仅原始值）",
                walletLabel = "日本交通 IC 余额",
                transactionBrand = "日本交通 IC",
                note = "未能识别 FeliCa 属性块 008B 的卡种代号；" +
                    "仅按日本交通 IC 共同布局读取余额与历史。"
            )
        }

        internal fun parseHistoryBlock(
            block: ByteArray,
            previousBalance: Int?,
            index: Int,
            transactionBrand: String = "Suica",
            protocol: CardProtocol = CardProtocol.SUICA
        ): TransactionInfo? {
            if (block.size < 16) return null
            val console = block[0].toInt() and 0xFF
            if (console == 0) return null
            val rawDate = be16(block, 4)
            if (rawDate == 0) return null
            val year = 2000 + ((rawDate ushr 9) and 0x7F)
            val month = (rawDate ushr 5) and 0x0F
            val day = rawDate and 0x1F
            val date = runCatching { LocalDate.of(year, month, day) }.getOrNull() ?: return null

            val type = block[1].toInt() and 0x7F
            val isCharge = type == 0x02 || type == 0x14 || type == 0x48 ||
                console == 0x09 || console == 0x1F
            val isProduct = type == 0x46 || console == 0xC7 || console == 0xC8
            val isBus = console == 0x05 || type == 0x0D || type == 0x0F ||
                type == 0x1F || type == 0x23

            val balanceYen = littleEndian(block, 10, 2)
            val fare = previousBalance?.minus(balanceYen) ?: return null
            val direction = when {
                fare < 0 -> TransactionDirection.TOP_UP
                fare > 0 -> TransactionDirection.SPEND
                isCharge -> TransactionDirection.TOP_UP
                else -> TransactionDirection.OTHER
            }
            val amount = kotlin.math.abs(fare)
            // 余额未变通常是进出站或物贩记录，不能当成 0 元消费
            val title = when {
                isCharge -> "$transactionBrand 充值"
                isProduct -> "$transactionBrand 购物"
                isBus -> "日本公交乘车"
                fare == 0 -> "日本铁路进出站"
                else -> "日本铁路乘车"
            }
            val mode = when {
                isCharge -> TransactionMode.TOP_UP
                isProduct -> TransactionMode.RETAIL
                isBus -> TransactionMode.BUS
                else -> TransactionMode.METRO
            }
            val clock = if (isProduct) productTime(block) else ""
            val epoch = if (clock.isNotBlank()) {
                runCatching {
                    java.time.LocalDateTime.parse("${date.format(DATE_FORMAT)} $clock", TIMESTAMP_FORMAT)
                        .atZone(TOKYO).toInstant().toEpochMilli()
                }.getOrNull()
            } else {
                date.atStartOfDay(TOKYO).toInstant().toEpochMilli()
            }
            val subtitle = when {
                isCharge -> "日本 · 充值终端"
                isProduct -> "日本 · 商户/物贩终端"
                isBus -> "日本 · 巴士线路 ${hex16(block, 6)} / 站点 ${hex16(block, 8)}"
                else -> "日本 · 线路 ${hex8(block[6])} 站 ${hex8(block[7])} → " +
                    "线路 ${hex8(block[8])} 站 ${hex8(block[9])}"
            }
            return TransactionInfo(
                id = "${protocol.name}-$index-${Hex.string(block)}",
                date = date.format(DATE_FORMAT),
                time = clock,
                epochMillis = epoch,
                amountCents = amount * 100L,
                currency = "JPY",
                direction = direction,
                mode = mode,
                title = title,
                subtitle = subtitle,
                balanceAfterCents = balanceYen * 100L,
                protocol = protocol,
                rawHex = Hex.string(block)
            )
        }

        private fun productTime(block: ByteArray): String {
            val packed = be16(block, 6)
            val hour = (packed ushr 11) and 0x1F
            val minute = (packed ushr 5) and 0x3F
            val second = (packed and 0x1F) * 2
            if (hour !in 0..23 || minute !in 0..59 || second !in 0..59) return ""
            return String.format("%02d:%02d:%02d", hour, minute, second)
        }

        private fun be16(data: ByteArray, offset: Int): Int =
            ((data[offset].toInt() and 0xFF) shl 8) or (data[offset + 1].toInt() and 0xFF)

        private fun littleEndian(data: ByteArray, offset: Int, length: Int): Int {
            var value = 0
            for (index in offset + length - 1 downTo offset) {
                value = (value shl 8) or (data[index].toInt() and 0xFF)
            }
            return value
        }

        private fun hex16(data: ByteArray, offset: Int): String =
            String.format("%02X%02X", data[offset], data[offset + 1])

        private fun hex8(value: Byte): String = String.format("%02X", value)
    }
}
