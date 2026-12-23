package com.superreader.app.protocol

import com.superreader.app.model.CardApplication
import com.superreader.app.model.CardCategory
import com.superreader.app.model.CardField
import com.superreader.app.model.CardIdentity
import com.superreader.app.model.CardProtocol
import com.superreader.app.model.TransactionInfo
import com.superreader.app.model.WalletInfo
import com.superreader.app.model.statusFor

class CityUnionReader(
    private val channel: ApduChannel,
    private val session: ReadSession
) {
    fun read() {
        val select = channel.selectAid(AID)
        if (!select.ok) return
        session.markTransit()
        session.addRaw(AID, CardProtocol.CITY_UNION, 0, 0, select.data, "FCI")

        val info = channel.readBinary(0x15, 0, 0x1E).takeIf { it.ok }
            ?.data?.takeIf { it.isNotEmpty() }
            ?: channel.readBinary(0x15, 0, 0).takeIf { it.ok }
                ?.data?.takeIf { it.isNotEmpty() }
        if (info != null) session.addRaw(AID, CardProtocol.CITY_UNION, 0x15, 0, info, "发卡信息")

        var balance: Long? = null
        var balanceResponse = channel.electronicWalletBalance(usage = 2)
        if (!balanceResponse.ok) balanceResponse = channel.electronicWalletBalance(usage = 1)
        if (balanceResponse.ok) {
            balance = TransitParsing.parseLocalWalletBalance(balanceResponse.data)
            if (balance != null) {
                session.addRaw(AID, CardProtocol.CITY_UNION, 0, 0, balanceResponse.data, "电子钱包余额")
            }
        }

        val issuer = info?.takeIf { it.size >= 2 }?.let { Hex.string(it.copyOfRange(0, 2)) }
        val cityCode = info?.takeIf { it.size >= 4 }?.let { Hex.string(it.copyOfRange(2, 4)) }
            ?.takeIf { it.any { ch -> ch != '0' } }
        val city = session.db?.cityName("CU", cityCode)
        val province = session.db?.provinceName("CU", cityCode)
        val sequence = info?.takeIf { it.size >= 20 }?.let { Hex.string(it.copyOfRange(12, 20)) }
            ?.trimStart('0')?.ifBlank { null }
        val validFrom = info?.takeIf { it.size >= 24 }?.let { Hex.bcd(it.copyOfRange(20, 24)) }
            ?.takeIf { it.length == 8 }?.let(TransitParsing::formatDate)
        val validTo = info?.takeIf { it.size >= 28 }?.let { Hex.bcd(it.copyOfRange(24, 28)) }
            ?.takeIf { it.length == 8 }?.let(TransitParsing::formatDate)
        val industry = info?.getOrNull(5)?.toInt()?.and(0xFF)
        val version = info?.getOrNull(9)?.toInt()?.and(0xFF)
        val interopEnabled = info?.getOrNull(8)?.toInt()?.and(0xFF)?.let { it != 0 }
        val interopCode = info?.takeIf { it.size >= 12 }?.let { Hex.string(it.copyOfRange(10, 12)) }

        val fields = mutableListOf<CardField>()
        session.addFieldIfValue(fields, "发卡方代码", issuer, mono = true)
        session.addFieldIfValue(fields, "城市代码", cityCode, mono = true)
        session.addFieldIfValue(fields, "行业代码", industry?.let { "0x%02X".format(it) }, mono = true)
        session.addFieldIfValue(fields, "应用版本", version?.let { "0x%02X".format(it) }, mono = true)
        session.addFieldIfValue(fields, "互联互通标识", interopCode?.takeIf { it != "0000" }, mono = true)
        session.addFieldIfValue(
            fields,
            "互联互通启用",
            interopEnabled?.let { if (it) "是" else "否" }
        )
        session.addFieldIfValue(fields, "应用序列号", sequence, mono = true)
        session.addFieldIfValue(fields, "应用生效", validFrom)
        session.addFieldIfValue(fields, "应用失效", validTo)
        fields += CardField("芯片应用", "CityUnion · 城市一卡通")

        val identity = CardIdentity(
            title = "城市一卡通",
            subtitle = listOfNotNull(city, "CityUnion").joinToString(" · ").ifBlank { "城市一卡通电子钱包" },
            category = CardCategory.TRANSIT,
            number = sequence,
            numberLabel = "应用序列号",
            numberSensitive = true,
            issuer = issuer?.let { "发卡方代码 $it" },
            city = city,
            province = province,
            validFrom = validFrom,
            validTo = validTo,
            cardType = if (interopEnabled == true) "城市一卡通 · 互联互通" else "城市一卡通",
            status = statusFor(validTo),
            protocols = listOf(CardProtocol.CITY_UNION),
            note = "GB/T 31778 城市一卡通电子钱包",
            fields = fields
        )
        session.setTransitIdentity(identity, identity.title)

        if (balance != null) {
            session.addWallet(
                WalletInfo(
                    label = "城市一卡通余额",
                    balanceCents = balance,
                    protocol = CardProtocol.CITY_UNION,
                    source = "BALANCE CHECK 80 5C"
                )
            )
        } else {
            session.warnOnce("城市一卡通余额读取失败，卡内可能没有电子钱包或已锁定")
        }

        session.addApplication(
            CardApplication(
                aid = AID,
                label = "CityUnion",
                protocol = CardProtocol.CITY_UNION,
                fields = listOf(
                    CardField("标准", "GB/T 31778-2015", mono = true),
                    CardField("余额命令", "80 5C 00 02 04", mono = true)
                )
            )
        )

        val transactions = mutableListOf<TransactionInfo>()
        // CJ/T 331：0x18/0x10/0x1A 为本地消费/充值；0x06/0x19 为异地消费通道。
        // 0x1A 中也可能出现异地消费（类型 06/09），分类由记录类型决定而不是只看 SFI。
        for (sfi in listOf(0x18, 0x10, 0x1A, 0x06, 0x19)) {
            readFareFile(sfi, cityCode, transactions)
        }
        transactions.forEach(session::addTransaction)
        if (transactions.isEmpty()) {
            session.warnOnce("城市一卡通内未读取到交易记录")
        }
    }

    private fun readFareFile(sfi: Int, cardCity: String?, target: MutableList<TransactionInfo>) {
        var zeroStreak = 0
        for (record in 1..20) {
            if (channel.remainingMs() <= 0) break
            val response = channel.readRecord(sfi, record, le = if (sfi == 0x19) 0 else 0x17)
            if (!response.ok) break
            val data = response.data
            if (data.isEmpty()) break
            session.addRaw(
                AID,
                CardProtocol.CITY_UNION,
                sfi,
                record,
                data,
                when (sfi) {
                    0x1A -> "充值记录"
                    0x06, 0x19 -> "异地消费记录"
                    else -> "消费记录"
                }
            )
            if (data.all { it.toInt() == 0 } || data.all { it.toInt() == 0xFF }) {
                zeroStreak++
                if (zeroStreak >= 2) break
                continue
            }
            zeroStreak = 0
            TransitParsing.parseFareRecord(
                data = data,
                protocol = CardProtocol.CITY_UNION,
                sfi = sfi,
                index = record,
                cardCityCode = cardCity,
                db = session.db
            )?.let { target += it }
        }
    }

    companion object {
        const val AID = "A00000000386980701"
    }
}
