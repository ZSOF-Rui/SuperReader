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

class TMoneyReader(
    private val channel: ApduChannel,
    private val session: ReadSession
) {
    fun read(): Boolean {
        val select = channel.selectAid(AID, "选择 T-money 应用 $AID")
        if (!select.ok) return false

        val balanceResponse = channel.transceive(BALANCE_COMMAND, "查询 T-money 余额")
        if (!balanceResponse.ok || balanceResponse.data.size < 4) {
            session.warnOnce("T-money 余额查询失败：${balanceResponse.status}")
            return true
        }
        val balanceWon = Hex.long(balanceResponse.data.copyOfRange(0, 4))
        if (balanceWon > MAX_BALANCE_WON) {
            session.warnOnce("T-money 余额字段异常，未按 T-money 卡解析")
            return true
        }

        session.markTransit()
        session.addRaw(AID, CardProtocol.T_MONEY, 0, 0, balanceResponse.data, "T-money 余额")

        val purseInfo = runCatching {
            BerTlv.first(BerTlv.parse(select.data), TAG_PURSE_INFO)
        }.getOrNull()
        if (purseInfo != null && purseInfo.isNotEmpty()) {
            session.addRaw(AID, CardProtocol.T_MONEY, 1, 0, purseInfo, "Purse Info (B0)")
        }

        val cardType = purseInfo?.getOrNull(0)?.toInt()?.and(0xFF)
        val idCenter = purseInfo?.getOrNull(3)?.toInt()?.and(0xFF)
        val userCode = purseInfo?.getOrNull(25)?.toInt()?.and(0xFF)
        val csn = purseInfo?.takeIf { it.size >= 12 }
            ?.let { Hex.bcd(it.copyOfRange(4, 12)) }
            ?.takeIf { it.isNotBlank() && it != "0000000000000000" }
        val issueDate = purseDate(purseInfo, 17)
        val expiryDate = purseDate(purseInfo, 21)

        val fields = mutableListOf<CardField>()
        session.addFieldIfValue(fields, "发卡中心", idCenter?.let(::issuerName))
        if (idCenter != null) fields += CardField("发卡中心代码", String.format("0x%02X", idCenter), mono = true)
        session.addFieldIfValue(fields, "卡类型", cardType?.let(::cardTypeName))
        session.addFieldIfValue(fields, "持卡人类别", userCode?.let(::userCodeName))
        session.addFieldIfValue(fields, "应用生效", issueDate)
        session.addFieldIfValue(fields, "应用失效", expiryDate)
        fields += CardField("标准", "KS X 6924", mono = true)
        fields += CardField("余额命令", "90 4C 00 00 04", mono = true)
        fields += CardField("交易文件", "SFI 4 · 记录", mono = true)

        val identity = CardIdentity(
            title = "T-money",
            subtitle = "T-money · 韩国",
            category = CardCategory.TRANSIT,
            number = csn,
            numberLabel = "卡号",
            numberSensitive = csn != null,
            issuer = idCenter?.let(::issuerName),
            city = "首尔",
            country = "韩国",
            validFrom = issueDate,
            validTo = expiryDate,
            cardType = cardType?.let(::cardTypeName) ?: "T-money · 交通卡",
            status = statusFor(expiryDate),
            protocols = listOf(CardProtocol.T_MONEY),
            note = "KS X 6924 预付/后付交通卡；余额与交易记录来自公开的 90 4C 与 SFI 4 文件，" +
                "实验功能尚未在真卡上验收。",
            fields = fields
        )
        session.setTransitIdentity(identity, identity.title)

        session.addWallet(
            WalletInfo(
                label = "T-money 余额",
                balanceCents = balanceWon * 100,
                currency = "KRW",
                protocol = CardProtocol.T_MONEY,
                source = "90 4C 00 00 04"
            )
        )

        session.addApplication(
            CardApplication(
                aid = AID,
                label = "T-money (KS X 6924)",
                protocol = CardProtocol.T_MONEY,
                fields = listOf(
                    CardField("标准", "KS X 6924", mono = true),
                    CardField("AID", AID, mono = true),
                    CardField("交易文件", "SFI 4", mono = true)
                )
            )
        )

        readTransactions()
        session.warnOnce("实验功能：T-money 仅读取余额与交易文件，未在真卡上验收")
        return true
    }

    private fun readTransactions() {
        for (record in 1..MAX_RECORDS) {
            if (channel.remainingMs() <= 500) break
            val response = channel.readRecord(FILE_TRANSACTION, record, note = "读取 T-money 交易记录 #$record")
            if (!response.ok || response.data.isEmpty()) break
            val data = response.data
            if (data.all { it.toInt() == 0 }) break
            session.addRaw(AID, CardProtocol.T_MONEY, FILE_TRANSACTION, record, data, "T-money 交易记录")
            parseRecord(data, record)?.let(session::addTransaction)
        }
    }

    companion object {
        const val AID = "D4100000030001"
        const val FILE_TRANSACTION = 4
        private const val TAG_PURSE_INFO = 0xB0
        private const val MAX_BALANCE_WON = 20_000_000L
        private const val MAX_RECORDS = 30
        private val BALANCE_COMMAND = byteArrayOf(0x90.toByte(), 0x4C, 0x00, 0x00, 0x04)

        // 卡内金额按“韩元×100”存储，与 cents 口径一致；记录内余额/金额均为大端；Hex.money 对 KRW 按整数显示
        internal fun parseRecord(data: ByteArray, record: Int): TransactionInfo? {
            if (data.size < 33) return null
            val type = data[0].toInt() and 0xFF
            if (type != 1 && type != 2) return null
            val balanceAfter = Hex.long(data.copyOfRange(2, 6))
            val cost = Hex.long(data.copyOfRange(10, 14))
            val timestamp = Hex.bcd(data.copyOfRange(26, 33))
            if (timestamp.length != 14) return null
            val date = TransitParsing.formatDate(timestamp.take(8))
            val time = TransitParsing.formatTime(timestamp.takeLast(6))
            if (date.isBlank() || time.isBlank()) return null
            val terminal = Hex.bcd(data.copyOfRange(14, 22))
                .ifBlank { Hex.string(data.copyOfRange(14, 22)) }
            val topUp = type == 2
            return TransactionInfo(
                id = "TMONEY-$record-${Hex.string(data)}",
                date = date,
                time = time,
                epochMillis = TransitParsing.epoch(date, time),
                amountCents = cost * 100,
                currency = "KRW",
                direction = if (topUp) TransactionDirection.TOP_UP else TransactionDirection.SPEND,
                mode = if (topUp) TransactionMode.TOP_UP else TransactionMode.OTHER,
                title = if (topUp) "T-money 充值" else "T-money 消费",
                subtitle = if (terminal.isBlank()) "韩国 · T-money" else "韩国 · 商户/终端 ${terminal.takeLast(10)}",
                terminal = terminal.takeIf { it.isNotBlank() },
                balanceAfterCents = balanceAfter * 100,
                protocol = CardProtocol.T_MONEY,
                rawHex = Hex.string(data)
            )
        }

        private fun purseDate(data: ByteArray?, offset: Int): String? {
            if (data == null || data.size < offset + 4) return null
            return TransitParsing.formatDate(Hex.bcd(data.copyOfRange(offset, offset + 4)))
                .takeIf { it.isNotBlank() }
        }

        internal fun cardTypeName(code: Int): String = when (code) {
            0x00 -> "预付交通卡"
            0x10 -> "后付交通卡"
            0x15 -> "手机后付交通卡"
            else -> String.format("交通卡（类型 0x%02X）", code)
        }

        internal fun userCodeName(code: Int): String = when (code) {
            0x01 -> "普通"
            0x02 -> "儿童"
            0x03 -> "青少年"
            0x04 -> "敬老"
            0x05 -> "残障"
            0x11 -> "巴士"
            0x12 -> "货车"
            0xFF -> "停用"
            else -> String.format("类别 0x%02X", code)
        }

        internal fun issuerName(code: Int): String = when (code) {
            0x01 -> "韩国金融结算院"
            0x02 -> "A-Cash"
            0x03 -> "Mybi"
            0x05 -> "V-Cash"
            0x06 -> "Mondex Korea"
            0x07 -> "韩国道路公社"
            0x08 -> "韩国智能卡株式会社（T-money）"
            0x09 -> "KORAIL Networks"
            0x0B -> "EB Card"
            0x0C -> "首尔市巴士运输事业组合"
            0x0D -> "Cardnet"
            else -> "韩国交通卡发行方"
        }
    }
}
