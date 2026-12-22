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

// 仅覆盖 PBOC/ISO-DEP 卡种；MIFARE 版布局未经证实，未实现
class MacauPassReader(
    private val channel: ApduChannel,
    private val session: ReadSession
) {
    fun read(): Boolean {
        var select = channel.selectAid(AID, "选择澳门通 $AID")
        if (!select.ok) {
            // AMTJAVACARD 回退只用于原本未识别出交通应用的旧澳门通卡；
            // 双标卡已命中交通联合时不再多发两轮探测。
            if (session.hasTransit) return false
            val fallback = channel.selectAid(FALLBACK_AID, "选择 AMTJAVACARD 中转应用")
            if (!fallback.ok) return false
            select = channel.selectAid(AID, "重新选择澳门通 $AID")
            if (!select.ok) return false
            session.warnOnce("通过 AMTJAVACARD 中转应用访问澳门通")
        }

        session.markTransit()
        session.addRaw(AID, CardProtocol.MACAU_PASS, 0, 0, select.data, "FCI")

        val info = extractInfo(select.data)
        if (info != null) {
            session.addRaw(AID, CardProtocol.MACAU_PASS, 0x15, 0, info, "基本应用信息")
        }

        val cardNumber = info?.takeIf { it.size >= 20 }
            ?.let { Hex.string(it.copyOfRange(16, 20)) }
            ?.takeIf { it != "00000000" && it != "FFFFFFFF" }
        val validFrom = info?.takeIf { it.size >= 24 }
            ?.let { TransitParsing.formatDate(Hex.bcd(it.copyOfRange(20, 24))) }
            ?.takeIf { it.isNotBlank() }
        val validTo = info?.takeIf { it.size >= 28 }
            ?.let { TransitParsing.formatDate(Hex.bcd(it.copyOfRange(24, 28))) }
            ?.takeIf { it.isNotBlank() }
        val issuer = info?.takeIf { it.size >= 8 }?.let { Hex.string(it.copyOfRange(0, 2)) }
        val cityCode = info?.takeIf { it.size >= 6 }?.let { Hex.string(it.copyOfRange(2, 4)) }

        val balanceResponse = channel.electronicWalletBalance()
        val rawBalance = balanceResponse.takeIf { it.ok }?.let {
            session.addRaw(AID, CardProtocol.MACAU_PASS, 0, 0, it.data, "电子钱包余额")
            TransitParsing.parseWalletBalance(it.data)
        }
        // 余额单位是 0.1 MOP，×10 转分，再扣 MOP 10 备用金（公开资料，待真卡复核）
        val balanceCents = rawBalance?.let { it * 10 - RESERVE_CENTS }

        val fields = mutableListOf<CardField>()
        session.addFieldIfValue(fields, "发卡方标识", issuer, mono = true)
        session.addFieldIfValue(fields, "地区代码", cityCode, mono = true)
        session.addFieldIfValue(fields, "卡号", cardNumber, mono = true)
        session.addFieldIfValue(fields, "应用生效", validFrom)
        session.addFieldIfValue(fields, "应用失效", validTo)
        fields += CardField("标准", "PBOC 电子钱包", mono = true)
        fields += CardField("余额单位", "0.1 MOP", mono = true)
        fields += CardField("备用金", "MOP 10.00")

        val identity = CardIdentity(
            title = "澳门通",
            subtitle = "Macau Pass · 中国澳门",
            category = CardCategory.TRANSIT,
            number = cardNumber,
            numberLabel = "卡号",
            numberSensitive = true,
            issuer = "澳门通股份有限公司",
            city = "澳门",
            province = "澳门特别行政区",
            country = "中国澳门",
            validFrom = validFrom,
            validTo = validTo,
            cardType = "澳门通 · 电子钱包",
            status = statusFor(validTo),
            protocols = listOf(CardProtocol.MACAU_PASS),
            note = "PBOC 电子钱包，余额已扣除 MOP 10.00 备用金；实验功能，尚未在真卡上验收。",
            fields = fields
        )
        val hadTransitIdentity = session.transitIdentity != null
        session.setTransitIdentity(identity, identity.title)
        if (hadTransitIdentity) {
            session.warnOnce("检测到澳门通钱包，已并入本卡余额与交易记录")
        }

        if (balanceCents != null) {
            session.addWallet(
                WalletInfo(
                    label = "澳门通余额",
                    balanceCents = balanceCents,
                    currency = "MOP",
                    protocol = CardProtocol.MACAU_PASS,
                    note = "已扣除 MOP 10.00 备用金",
                    source = "BALANCE CHECK 80 5C 00 02 04"
                )
            )
        } else {
            session.warnOnce("澳门通余额读取失败，卡内电子钱包可能不可用")
        }

        session.addApplication(
            CardApplication(
                aid = AID,
                label = "Macau Pass",
                protocol = CardProtocol.MACAU_PASS,
                fields = listOf(
                    CardField("标准", "PBOC 电子钱包", mono = true),
                    CardField("余额命令", "80 5C 00 02 04", mono = true),
                    CardField("交易文件", "SFI 0x18", mono = true)
                )
            )
        )

        readTrades()
        return true
    }

    private fun extractInfo(fci: ByteArray): ByteArray? {
        if (fci.isNotEmpty()) {
            val nested = runCatching {
                BerTlv.first(BerTlv.parse(fci), 0x9F0C)
            }.getOrNull()
            if (nested != null && nested.size >= 28) return nested
        }
        val response = channel.readBinary(0x15, 0, 0, "读取澳门通基本信息")
        return response.takeIf { it.ok }?.data?.takeIf { it.isNotEmpty() }
    }

    private fun readTrades() {
        for (record in 1..10) {
            val response = channel.readRecord(0x18, record, le = 0x17, note = "读取澳门通交易记录 #$record")
            if (!response.ok || response.data.isEmpty()) break
            if (response.data.all { it.toInt() == 0 }) break
            session.addRaw(AID, CardProtocol.MACAU_PASS, 0x18, record, response.data, "交易记录")
            parseTrade(response.data, record)?.let(session::addTransaction)
        }
    }

    private fun parseTrade(data: ByteArray, index: Int): TransactionInfo? {
        if (data.size < 23) return null
        val date = TransitParsing.formatDate(Hex.bcd(data.copyOfRange(16, 20)))
        if (date.isBlank()) return null
        val time = TransitParsing.formatTime(Hex.bcd(data.copyOfRange(20, 23)))
        // 交易金额 [6..9) 为大端，单位 0.1 MOP
        val amountUnits = Hex.long(data.copyOfRange(6, 9))
        val type = data[9].toInt() and 0xFF
        val terminalBcd = Hex.bcd(data.copyOfRange(10, 16))
        val terminal = terminalBcd.ifBlank { Hex.string(data.copyOfRange(10, 16)) }
        val topUp = type == 0x02
        val direction = if (topUp) TransactionDirection.TOP_UP else TransactionDirection.SPEND
        val mode = when {
            topUp -> TransactionMode.TOP_UP
            type == 0x09 -> TransactionMode.BUS
            else -> TransactionMode.RETAIL
        }
        val title = when {
            topUp -> "澳门通充值"
            type == 0x09 -> "澳门通公交"
            else -> "澳门通消费"
        }
        return TransactionInfo(
            id = "MACAU_PASS-18-$index-${Hex.string(data)}",
            date = date,
            time = time,
            epochMillis = TransitParsing.epoch(date, time),
            amountCents = amountUnits * 10,
            currency = "MOP",
            direction = direction,
            mode = mode,
            title = title,
            subtitle = if (topUp || terminal.isBlank()) {
                "澳门 · 澳门通"
            } else if (type == 0x09) {
                "澳门 · 公交终端 $terminal"
            } else {
                "澳门 · 商户终端 $terminal"
            },
            city = "澳门",
            terminal = terminal.ifBlank { null },
            protocol = CardProtocol.MACAU_PASS,
            rawHex = Hex.string(data)
        )
    }

    companion object {
        const val AID = "B0C4C3C5CDA8C7AEB0FC"
        const val FALLBACK_AID = "414D544A41564143415244"
        private const val RESERVE_CENTS = 1000L
    }
}
