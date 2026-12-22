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
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.abs

class EZLinkReader(
    private val channel: ApduChannel,
    private val session: ReadSession
) {
    fun read(): Boolean {
        val select = channel.selectFile(FILE_CEPAS)
        if (!select.ok) return false

        val purseResponse = channel.transceive(PURSE_COMMAND, "读取 CEPAS 钱包（90 32 03 00 00）")
        val purse = purseResponse.takeIf { it.ok }?.data
        if (purse == null || purse.size < 47) {
            session.warnOnce("已选择 CEPAS 文件 4000，但钱包数据不可读")
            return true
        }
        val balanceCents = signed24(purse, 2)
        if (balanceCents !in MIN_BALANCE_CENTS..MAX_BALANCE_CENTS) {
            session.warnOnce("CEPAS 钱包余额字段异常，未按 EZ-Link 解析")
            return true
        }

        val can = Hex.string(purse.copyOfRange(8, 16))
            .takeIf { it != "0000000000000000" }
        val cardName = when {
            can == null -> "CEPAS 储值卡"
            can.startsWith("100") -> "EZ-Link"
            can.startsWith("111") -> "NETS FlashPay"
            else -> "CEPAS 储值卡"
        }
        val issuer = when (cardName) {
            "EZ-Link" -> "EZ-Link 易通卡"
            "NETS FlashPay" -> "NETS 星网电子付款"
            else -> "CEPAS 储值卡发行方"
        }
        val protocol = if (cardName == "NETS FlashPay") {
            CardProtocol.NETS_FLASHPAY
        } else {
            CardProtocol.EZLINK
        }

        session.markTransit()
        session.addRaw(AID, protocol, 0x4000, 0, select.data, "FCI")
        session.addRaw(AID, protocol, 0x4000, 3, purse, "CEPAS 钱包 3")
        // 公开资料的布局是 24..25 失效、26..27 生效；真卡未核验，先后矛盾时不展示日期
        val rawExpiry = daysToDate(purse, 24)
        val rawCreation = daysToDate(purse, 26)
        val datesConsistent = rawExpiry == null || rawCreation == null || rawExpiry >= rawCreation
        val creation = rawCreation.takeIf { datesConsistent }
        val expiry = rawExpiry.takeIf { datesConsistent }
        if (!datesConsistent) {
            session.warnOnce("CEPAS 钱包的失效日早于生效日，日期字段未展示")
        }
        val version = purse[0].toInt() and 0xFF
        val purseStatus = purse[1].toInt() and 0xFF
        val csn = Hex.string(purse.copyOfRange(16, 24))

        val fields = mutableListOf(
            CardField("标准", "CEPAS 1.0", mono = true),
            CardField("文件", "3F00 / 4000", mono = true),
            CardField("钱包", "Purse 3", mono = true),
            CardField("CEPAS 版本", version.toString(), mono = true),
            CardField("钱包状态", String.format("0x%02X", purseStatus), mono = true)
        )
        session.addFieldIfValue(fields, "应用生效", creation)
        session.addFieldIfValue(fields, "应用失效", expiry)
        session.addFieldIfValue(fields, "CAN", can, mono = true)
        session.addFieldIfValue(
            fields,
            "CSN（脱敏）",
            csn.takeIf { it != "0000000000000000" }?.let(Hex::maskNumber),
            mono = true
        )
        fields += CardField("余额命令", "90 32 03 00 00", mono = true)
        fields += CardField("交易记录", "90 32 03 00 01 NN", mono = true)

        val identity = CardIdentity(
            title = cardName,
            subtitle = "$cardName · 新加坡",
            category = CardCategory.TRANSIT,
            number = can,
            numberLabel = "CAN 卡号",
            numberSensitive = can != null,
            issuer = issuer,
            city = "新加坡",
            country = "新加坡",
            validFrom = creation,
            validTo = expiry,
            cardType = "CEPAS 储值卡 · 电子钱包",
            status = statusFor(expiry),
            protocols = listOf(protocol),
            note = "CEPAS 钱包（Purse 3）通过 ISO 7816 文件 4000 读取；交易记录站点只显示卡内代码，" +
                "实验功能尚未在真卡上验收。",
            fields = fields
        )
        if (session.transitIdentity == null) {
            session.setTransitIdentity(identity, identity.title)
        } else {
            session.warnOnce("检测到 CEPAS 钱包，已并入本卡余额与交易记录")
        }

        session.addWallet(
            WalletInfo(
                label = "$cardName 余额",
                balanceCents = balanceCents.toLong(),
                currency = "SGD",
                protocol = protocol,
                source = "90 32 03 00 00"
            )
        )

        session.addApplication(
            CardApplication(
                aid = "3F004000",
                label = "$cardName (CEPAS)",
                protocol = protocol,
                fields = listOf(
                    CardField("标准", "CEPAS 1.0", mono = true),
                    CardField("文件", "3F00 / 4000", mono = true),
                    CardField("钱包", "Purse 3", mono = true),
                    CardField("交易记录", "Purse 3 history", mono = true)
                )
            )
        )

        val history = readHistory(purse)
        history.forEachIndexed { index, record ->
            session.addRaw(AID, protocol, 0x4000, 0x100 + index, record, "CEPAS 交易记录")
        }
        if (purse.size >= 62) {
            val last = purse.copyOfRange(46, 62)
            session.addRaw(AID, protocol, 0x4000, 0x200, last, "CEPAS 最近一笔交易")
            parseRecord(last, cardName, protocol)?.let(session::addTransaction)
        }
        history.forEach { record ->
            parseRecord(record, cardName, protocol)?.let(session::addTransaction)
        }

        if (history.isEmpty()) {
            session.warnOnce("CEPAS 余额已读取，但交易记录为空或不可读")
        }
        session.warnOnce("实验功能：EZ-Link / NETS FlashPay 仅读取钱包与交易记录，站点名未解析")
        return true
    }

    private fun readHistory(purse: ByteArray): List<ByteArray> {
        val collected = LinkedHashMap<String, ByteArray>()

        fun collect(data: ByteArray) {
            var offset = 0
            while (offset + RECORD_SIZE <= data.size) {
                val record = data.copyOfRange(offset, offset + RECORD_SIZE)
                offset += RECORD_SIZE
                if (record.all { it.toInt() == 0 }) continue
                if (parseRecord(record, "") == null) continue
                collected[Hex.string(record)] = record
            }
        }

        val first = channel.transceive(HISTORY_FIRST, "读取 CEPAS 交易记录")
        if (first.ok) collect(first.data)

        val count = (purse[40].toInt() and 0xFF).coerceIn(1, MAX_HISTORY)
        val second = channel.transceive(historyCommand(count), "读取 CEPAS 交易记录 $count 条")
        if (second.ok) collect(second.data)

        return collected.values.toList()
    }

    companion object {
        const val AID = "3F004000"
        const val FILE_CEPAS = "4000"
        private const val RECORD_SIZE = 16
        private const val MAX_HISTORY = 20
        private const val MIN_BALANCE_CENTS = -10_000L
        private const val MAX_BALANCE_CENTS = 200_000L
        private const val MAX_AMOUNT_CENTS = 100_000
        private const val MAX_EPOCH_SECONDS = 4_100_000_000L
        private const val TYPE_RETAIL = 1
        private const val TYPE_TOP_UP_OLD = 3
        private const val TYPE_SERVICE = 4
        private const val TYPE_CREATION = 5
        private const val TYPE_MRT = 48
        private const val TYPE_BUS = 49
        private const val TYPE_TOP_UP = 117
        private const val TYPE_BUS_REFUND = 118
        private const val TYPE_CREATION_ALT = 0xF0

        private val PURSE_COMMAND = byteArrayOf(0x90.toByte(), 0x32, 0x03, 0x00, 0x00)
        private val HISTORY_FIRST =
            byteArrayOf(0x90.toByte(), 0x32, 0x03, 0x00, 0x01, 0x00, 0x00)
        private fun historyCommand(count: Int) =
            byteArrayOf(0x90.toByte(), 0x32, 0x03, 0x00, 0x01, count.toByte(), 0x00)

        private val EPOCH_DATE: LocalDate = LocalDate.of(1995, 1, 1)
        private val EPOCH_START: LocalDateTime = EPOCH_DATE.atStartOfDay()
        private val SINGAPORE: ZoneId = ZoneId.of("Asia/Singapore")
        private val DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd")
        private val TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss")

        internal fun parseRecord(
            data: ByteArray,
            cardName: String,
            protocol: CardProtocol = CardProtocol.EZLINK
        ): TransactionInfo? {
            if (data.size != RECORD_SIZE) return null
            val type = data[0].toInt() and 0xFF
            if (type == TYPE_CREATION || type == TYPE_CREATION_ALT) return null
            if (type !in setOf(
                    TYPE_RETAIL, TYPE_TOP_UP_OLD, TYPE_SERVICE, TYPE_MRT,
                    TYPE_BUS, TYPE_TOP_UP, TYPE_BUS_REFUND
                )
            ) {
                return null
            }
            val amount = signed24(data, 1)
            if (abs(amount) > MAX_AMOUNT_CENTS) return null
            val seconds = Hex.long(data.copyOfRange(4, 8))
            if (seconds <= 0 || seconds > MAX_EPOCH_SECONDS) return null
            val timestamp = EPOCH_START.plusSeconds(seconds)
            if (timestamp.year !in 1995..2100) return null

            val userData = userText(data)
            val topUp = type == TYPE_TOP_UP || type == TYPE_TOP_UP_OLD
            val refund = type == TYPE_BUS_REFUND
            val direction = when {
                topUp || refund -> TransactionDirection.TOP_UP
                amount < 0 -> TransactionDirection.SPEND
                type == TYPE_MRT || type == TYPE_BUS || type == TYPE_RETAIL ||
                    type == TYPE_SERVICE -> TransactionDirection.SPEND
                amount > 0 -> TransactionDirection.TOP_UP
                else -> TransactionDirection.OTHER
            }
            val mode = when {
                topUp -> TransactionMode.TOP_UP
                refund || type == TYPE_BUS -> TransactionMode.BUS
                type == TYPE_MRT -> TransactionMode.METRO
                type == TYPE_RETAIL || type == TYPE_SERVICE -> TransactionMode.RETAIL
                else -> TransactionMode.OTHER
            }
            val title = when {
                topUp -> "$cardName 充值"
                refund -> "巴士退款"
                type == TYPE_MRT -> "新加坡地铁"
                type == TYPE_BUS -> "新加坡巴士"
                type == TYPE_RETAIL -> "零售消费"
                type == TYPE_SERVICE -> "服务费"
                else -> "$cardName 交易"
            }
            val detail = when {
                type == TYPE_BUS && userData.length > 3 &&
                    (userData.startsWith("SVC") || userData.startsWith("BUS")) ->
                    userData.substring(3).take(4).replace(" ", "").takeIf { it.isNotBlank() }
                        ?.let { "巴士线路 $it" }
                type == TYPE_MRT && userData.length >= 7 &&
                    (userData[3] == '-' || userData[3] == ' ') ->
                    "${userData.substring(0, 3)} → ${userData.substring(4, 7)}"
                topUp -> userData.takeIf { it.isNotBlank() }?.let { "充值终端 $it" }
                else -> userData.takeIf { it.isNotBlank() }?.let { "商户 $it" }
            }
            val subtitle = listOfNotNull(
                "新加坡",
                detail?.takeIf { it.isNotBlank() },
                cardName.takeIf { name -> detail.isNullOrBlank() }
            ).joinToString(" · ")

            return TransactionInfo(
                id = "EZLINK-$type-$seconds-${Hex.string(data)}",
                date = timestamp.format(DATE_FORMAT),
                time = timestamp.format(TIME_FORMAT),
                epochMillis = timestamp.atZone(SINGAPORE).toInstant().toEpochMilli(),
                amountCents = abs(amount).toLong(),
                currency = "SGD",
                direction = direction,
                mode = mode,
                title = title,
                subtitle = subtitle,
                terminal = userData.takeIf { it.isNotBlank() && !topUp && type != TYPE_MRT },
                protocol = protocol,
                rawHex = Hex.string(data)
            )
        }

        internal fun signed24(data: ByteArray, offset: Int): Int {
            val value = ((data[offset].toInt() and 0xFF) shl 16) or
                ((data[offset + 1].toInt() and 0xFF) shl 8) or
                (data[offset + 2].toInt() and 0xFF)
            return if (value and 0x800000 != 0) value - 0x1000000 else value
        }

        private fun daysToDate(data: ByteArray, offset: Int): String? {
            if (data.size < offset + 2) return null
            val days = ((data[offset].toInt() and 0xFF) shl 8) or (data[offset + 1].toInt() and 0xFF)
            if (days <= 0) return null
            val date = EPOCH_DATE.plusDays(days.toLong())
            if (date.year !in 1995..2100) return null
            return date.format(DATE_FORMAT)
        }

        private fun userText(data: ByteArray): String {
            val builder = StringBuilder(8)
            for (index in 8 until 16) {
                val value = data[index].toInt() and 0xFF
                if (value in 0x20..0x7E) builder.append(value.toChar())
            }
            return builder.toString().trim()
        }
    }
}
