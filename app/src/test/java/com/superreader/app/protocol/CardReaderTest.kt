package com.superreader.app.protocol

import com.superreader.app.data.BankBins
import com.superreader.app.data.GlobalBankBins
import com.superreader.app.model.CardCategory
import com.superreader.app.model.CardProtocol
import com.superreader.app.model.TransactionDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.StringReader

class CardReaderTest {
    private fun read(responses: Map<String, ByteArray>, transport: FakeCardTransport = FakeCardTransport(responses = responses)) =
        CardReader(transport, Fixtures.database, clock = { 1_700_000_000_000L }).read()

    @Test
    fun readsTUnionEpCard() {
        val report = read(Fixtures.tuCard)

        assertFalse(report.partial)
        assertEquals("洪城一卡通", report.identity.title)
        assertEquals("上海 · 交通联合", report.identity.subtitle)
        assertEquals("上海", report.identity.city)
        assertEquals("上海市", report.identity.province)
        assertEquals("31047300123456789", report.identity.number)
        assertEquals("2024-01-01", report.identity.validFrom)
        assertEquals("2034-12-31", report.identity.validTo)
        assertTrue(report.identity.fields.any { it.label == "制卡时间" })

        assertEquals(12345L, report.balanceCents)
        assertEquals("交通联合余额", report.primaryWallet?.label)
        assertEquals(1, report.transactionCount)
        val transaction = report.transactions.single()
        assertEquals("人民广场", transaction.title)
        assertEquals("2026-10-20", transaction.date)
        assertEquals("08:31:00", transaction.time)
        assertEquals(300L, transaction.amountCents)
        assertEquals(TransactionDirection.SPEND, transaction.direction)
        assertEquals("2号线 · 上海 · 出站", transaction.subtitle)
        assertEquals(12345L, transaction.balanceAfterCents)
        assertFalse(report.applications.isEmpty())
        assertFalse(report.rawFiles.isEmpty())
        assertFalse(report.logs.isEmpty())
    }

    @Test
    fun tUnionCardSkipsUnrelatedPrivateAndOverseasProbes() {
        val transport = FakeCardTransport(responses = Fixtures.tuCard)
        CardReader(transport, Fixtures.database, clock = { 1_700_000_000_000L }).read()

        assertFalse(transport.commands.any { it.contains("5041592E41505059") })
        assertFalse(transport.commands.any { it.contains("315449432E494341") })
        assertFalse(transport.commands.any { it.contains("D4100000030001") })
    }

    @Test
    fun largeBinTableProviderIsOnlyLoadedForActualPaymentApp() {
        var loads = 0
        val provider: () -> BankBins = {
            loads++
            BankBins.empty()
        }

        CardReader(
            FakeCardTransport(responses = Fixtures.tuCard),
            Fixtures.database,
            clock = { 1_700_000_000_000L },
            bankBinsProvider = provider
        ).read()
        assertEquals(0, loads)

        CardReader(
            FakeCardTransport(responses = Fixtures.unionPayCard),
            Fixtures.database,
            clock = { 1_700_000_000_000L },
            bankBinsProvider = provider
        ).read()
        assertEquals(1, loads)
    }

    @Test
    fun readsCityUnionCard() {
        val report = read(Fixtures.cuCard)

        assertFalse(report.partial)
        assertEquals("城市一卡通", report.identity.title)
        assertEquals("上海 · CityUnion", report.identity.subtitle)
        assertEquals("12345678", report.identity.number)
        assertEquals("城市一卡通 · 互联互通", report.identity.cardType)
        assertEquals(8000L, report.balanceCents)

        assertEquals(2, report.transactionCount)
        val spend = report.transactions.first { it.direction == TransactionDirection.SPEND }
        val topUp = report.transactions.first { it.direction == TransactionDirection.TOP_UP }
        assertEquals("延安东路外滩", spend.title)
        assertEquals(200L, spend.amountCents)
        assertEquals("71路 · 上海", spend.subtitle)
        assertEquals("充值", topUp.title)
        assertEquals(5000L, topUp.amountCents)
        assertEquals("上海 · 电子钱包充值", topUp.subtitle)
    }

    @Test
    fun readsTransitAndUnionPayDualApplicationCard() {
        val report = read(Fixtures.tuCard + Fixtures.unionPayCard)

        assertFalse(report.partial)
        assertEquals(CardCategory.DUAL, report.identity.category)
        assertEquals(
            listOf(CardProtocol.T_UNION, CardProtocol.UNIONPAY),
            report.identity.protocols
        )
        assertEquals("洪城一卡通", report.identity.title)
        assertEquals("31047300123456789", report.identity.number)
        assertTrue(report.identity.fields.any { it.label == "另含应用" && it.value == "银联借记卡" })
        assertTrue(
            report.identity.fields.any {
                it.label == "银行卡号（脱敏）" && it.value == "622202 **** 7890"
            }
        )

        assertEquals(2, report.wallets.size)
        assertTrue(report.wallets.any { it.protocol == CardProtocol.T_UNION && it.balanceCents == 12345L })
        assertTrue(report.wallets.any { it.protocol == CardProtocol.UNIONPAY && it.balanceCents == 10000L })
        assertEquals(1, report.transactions.size)
        assertEquals(2, report.applications.size)
        assertTrue(report.applications.any { it.protocol == CardProtocol.UNIONPAY })

        // 只有一个银行应用时保持合并视图，不出现银行应用切换器
        assertTrue(report.variants.isEmpty())
    }

    @Test
    fun readsTUnionAndCityUnionDualChannelCard() {
        val transport = FakeCardTransport(
            channelResponses = mapOf(
                "TU" to Fixtures.tuCard,
                "CU" to Fixtures.cuCard
            )
        )
        val report = read(emptyMap(), transport)

        assertFalse(report.partial)
        assertEquals(CardCategory.TRANSIT, report.identity.category)
        assertEquals(
            listOf(CardProtocol.T_UNION, CardProtocol.CITY_UNION),
            report.identity.protocols
        )
        assertEquals("洪城一卡通", report.identity.title)
        assertEquals("31047300123456789", report.identity.number)
        assertTrue(report.identity.fields.any { it.label == "另含交通应用" && it.value == "城市一卡通" })
        assertTrue(report.identity.fields.any { it.label == "交易通道" && it.value == "TU 交通联合 · CU 城市一卡通" })
        assertTrue(report.identity.note.orEmpty().contains("双通道"))

        assertEquals(2, report.wallets.size)
        assertTrue(report.wallets.any { it.protocol == CardProtocol.T_UNION && it.balanceCents == 12345L })
        assertTrue(report.wallets.any { it.protocol == CardProtocol.CITY_UNION && it.balanceCents == 8000L })
        assertEquals(3, report.transactions.size)
        assertEquals(1, report.transactions.count { it.protocol == CardProtocol.T_UNION })
        assertEquals(2, report.transactions.count { it.protocol == CardProtocol.CITY_UNION })
        assertEquals(2, report.applications.size)
        assertTrue(report.variants.isEmpty())
    }

    @Test
    fun readsTUnionAndMacauPassDualApplicationCard() {
        val transport = FakeCardTransport(
            channelResponses = mapOf(
                "TU" to Fixtures.tuCard,
                "MP" to macauTable()
            )
        )
        val report = CardReader(
            transport,
            Fixtures.database,
            clock = { 1_700_000_000_000L },
            experimental = true
        ).read()

        assertFalse(report.partial)
        assertEquals(CardCategory.TRANSIT, report.identity.category)
        assertEquals(
            listOf(CardProtocol.T_UNION, CardProtocol.MACAU_PASS),
            report.identity.protocols
        )
        assertTrue(report.identity.fields.any { it.label == "另含交通应用" && it.value == "澳门通" })
        assertTrue(
            report.identity.fields.any {
                it.label == "澳门通 · 卡号" && it.value.contains("****")
            }
        )
        assertTrue(
            report.identity.fields.any {
                it.label == "交易通道" && it.value == "TU 交通联合 · MP 澳门通"
            }
        )
        assertTrue(report.identity.note.orEmpty().contains("多应用交通卡"))

        assertEquals(2, report.wallets.size)
        assertTrue(report.wallets.any { it.protocol == CardProtocol.T_UNION && it.balanceCents == 12345L })
        assertTrue(report.wallets.any { it.protocol == CardProtocol.MACAU_PASS && it.balanceCents == 800L })
        assertEquals(6, report.transactions.size)
        assertEquals(1, report.transactions.count { it.protocol == CardProtocol.T_UNION })
        assertEquals(5, report.transactions.count { it.protocol == CardProtocol.MACAU_PASS })
        assertTrue(report.variants.isEmpty())
    }

    @Test
    fun mergesThreeTransitApplicationsOnOneIsoDepCard() {
        val transport = FakeCardTransport(
            channelResponses = mapOf(
                "TU" to Fixtures.tuCard,
                "CU" to Fixtures.cuCard,
                "MP" to macauTable()
            )
        )
        val report = CardReader(
            transport,
            Fixtures.database,
            clock = { 1_700_000_000_000L },
            experimental = true
        ).read()

        assertEquals(
            listOf(CardProtocol.T_UNION, CardProtocol.CITY_UNION, CardProtocol.MACAU_PASS),
            report.identity.protocols
        )
        assertEquals(
            2,
            report.identity.fields.count { it.label == "另含交通应用" }
        )
        assertTrue(
            report.identity.fields.any {
                it.label == "交易通道" &&
                    it.value == "TU 交通联合 · CU 城市一卡通 · MP 澳门通"
            }
        )
        assertEquals(3, report.wallets.size)
        assertEquals(8, report.transactions.size)
    }

    private fun macauTable(): Map<String, ByteArray> {
        val info = Hex.bytes("000108530000000001010000F6305140F630514020260722204607228600")
        val records = listOf(
            "00030000000000001E0900000001147620261011205703",
            "0002000000000000280900000002022820261011194413",
            "0001000000000000000900000004325020261011193202",
            "00020000000000009602FFFF0301055520261011162141",
            "0001000000000000640200000000000020260722125140"
        )
        return buildMap {
            put("00A404000AB0C4C3C5CDA8C7AEB0FC00", Hex.bytes("6F0C840AB0C4C3C5CDA8C7AEB0FC"))
            put("00B0950000", info)
            put("805C000204", Hex.bytes("000000B4"))
            records.forEachIndexed { index, hex ->
                put("00B2%02XC417".format(index + 1), Hex.bytes(hex))
            }
        }
    }

    @Test
    fun enrichesUnionPayIdentityFromBinDatabase() {
        val bins = BankBins.parse(StringReader("622202\t中国工商银行\tDC\t储蓄卡\t16\n"))
        val report = CardReader(
            FakeCardTransport(responses = Fixtures.unionPayCard),
            Fixtures.database,
            clock = { 1_700_000_000_000L },
            bankBins = bins
        ).read()

        assertEquals("中国工商银行 · 储蓄卡", report.identity.title)
        assertEquals("中国工商银行（BIN 推断）", report.identity.issuer)
        assertEquals("储蓄卡", report.identity.cardType)
        assertEquals("622202", report.identity.bin)
        assertTrue(report.identity.fields.any { it.label == "卡 BIN" && it.value == "622202" })
        assertTrue(report.identity.fields.any { it.label == "卡种（BIN）" && it.value == "储蓄卡" })
        assertTrue(report.identity.note.orEmpty().contains("离线 BIN"))
    }

    @Test
    fun showsProductNameAndLevelInTitle() {
        val bins = BankBins.parse(StringReader("622202\t中国工商银行\tDC\t储蓄卡\t16\n"))
            .withProductNames(
                BankBins.parseProductNames(StringReader("622202\t中国工商银行\t测试储蓄卡\t金卡\n"))
            )
        val report = CardReader(
            FakeCardTransport(responses = Fixtures.unionPayCard),
            Fixtures.database,
            clock = { 1_700_000_000_000L },
            bankBins = bins
        ).read()

        assertEquals("中国工商银行 · 测试储蓄卡 · 金卡", report.identity.title)
        assertEquals("储蓄卡", report.identity.cardType)
        assertTrue(report.identity.fields.any { it.label == "卡产品名" && it.value == "测试储蓄卡" })
        assertTrue(report.identity.fields.any { it.label == "卡等级" && it.value == "金卡" })
        assertTrue(report.identity.note.orEmpty().contains("卡产品名"))
    }

    @Test
    fun showsGlobalBinFallbackWithSourceAndIssuerCountry() {
        val global = GlobalBankBins.parse(
            StringReader("1\tGlobal Test Bank\tDC\t借记卡\t经典卡\tUnionPay\tUS\tUnited States\n"),
            StringReader("622202\t1\n")
        )
        val report = CardReader(
            FakeCardTransport(responses = Fixtures.unionPayCard),
            Fixtures.database,
            clock = { 1_700_000_000_000L },
            bankBins = BankBins.empty().withGlobal(global)
        ).read()

        assertEquals("Global Test Bank · 借记卡 · 经典卡", report.identity.title)
        assertEquals("Global Test Bank（全球 BIN 推断）", report.identity.issuer)
        assertEquals("美国", report.identity.country)
        assertTrue(report.identity.fields.any { it.label == "卡等级" && it.value == "经典卡" })
        assertTrue(report.identity.fields.any { it.label == "BIN 来源" && it.value == "全球公开离线库" })
        assertTrue(report.identity.fields.any { it.label == "BIN 发卡地" && it.value == "美国" })
        assertTrue(report.identity.note.orEmpty().contains("全球 BIN"))
    }

    @Test
    fun identifiesDomesticVisaCardByBin() {
        val bins = BankBins.parse(
            StringReader("476173\t中国银行\tCC\t信用卡\t16\n")
        )
        val report = CardReader(
            FakeCardTransport(responses = Fixtures.visaCard),
            Fixtures.database,
            clock = { 1_700_000_000_000L },
            bankBins = bins
        ).read()

        assertEquals("中国银行 · Visa 信用卡", report.identity.title)
        assertEquals("中国银行（BIN 推断）", report.identity.issuer)
        assertEquals("信用卡", report.identity.cardType)
        assertEquals("476173", report.identity.bin)
        assertTrue(report.identity.fields.any { it.label == "卡组织" && it.value == "Visa" })
        assertFalse(report.identity.fields.any { it.label.contains("卡产品") })
    }

    @Test
    fun fallsBackWhenBinIsNotInDatabase() {
        val report = CardReader(
            FakeCardTransport(responses = Fixtures.unionPayCard),
            Fixtures.database,
            clock = { 1_700_000_000_000L },
            bankBins = BankBins.empty()
        ).read()

        assertEquals("银联借记卡", report.identity.title)
        assertNull(report.identity.issuer)
        assertEquals("622202", report.identity.bin)
        assertTrue(report.identity.fields.any { it.label == "BIN 识别" })
    }

    @Test
    fun readsVisaEmvCardAndMasksPan() {
        val report = read(Fixtures.visaCard)

        assertFalse(report.partial)
        assertEquals(CardCategory.BANK, report.identity.category)
        assertEquals(listOf(CardProtocol.VISA), report.identity.protocols)
        assertEquals("Visa 银行卡", report.identity.title)
        assertEquals("4761731234567890", report.identity.number)
        assertTrue(report.identity.numberSensitive)
        assertEquals("476173 **** 7890", report.identity.maskedNumber(false))
        assertEquals("2024-01-01", report.identity.validFrom)
        assertEquals("2030-12-31", report.identity.validTo)
        assertEquals("中国", report.identity.country)

        assertEquals(10000L, report.balanceCents)
        assertTrue(report.primaryWallet?.note.orEmpty().contains("不等于银行账户余额"))
        assertTrue(report.warnings.any { it.contains("账户余额") })
        assertEquals(1, report.applications.size)
        assertTrue(report.applications.single().fields.any { it.value == "476173 **** 7890" })
    }

    @Test
    fun pureBankCardSkipsUnrelatedTransitProbes() {
        val transport = FakeCardTransport(responses = Fixtures.unionPayCard)
        val report = CardReader(transport, Fixtures.database, clock = { 1_700_000_000_000L }).read()

        assertEquals(CardCategory.BANK, report.identity.category)
        assertFalse(transport.commands.any { it.contains("5041592E41505059") })
        assertFalse(transport.commands.any { it.contains("315449432E494341") })
        assertFalse(transport.commands.any { it.contains("D4100000030001") })
        assertFalse(transport.commands.any { it.contains("B0C4C3C5CDA8C7AEB0FC") })
    }

    @Test
    fun readsDualBrandMastercardAndExposesUnionPayVariant() {
        val report = read(Fixtures.dualBrandCard)

        assertFalse(report.partial)
        assertEquals(CardCategory.BANK, report.identity.category)
        assertEquals(listOf(CardProtocol.MASTERCARD), report.identity.protocols)
        assertEquals("万事达信用卡", report.identity.title)
        assertEquals("信用卡", report.identity.cardType)
        assertEquals("5366123456789012", report.identity.number)
        assertEquals("2031-08-31", report.identity.validTo)
        assertEquals(10000L, report.balanceCents)

        assertEquals(2, report.variants.size)
        assertEquals(CardProtocol.MASTERCARD, report.variants[0].protocol)
        assertEquals(CardProtocol.UNIONPAY, report.variants[1].protocol)
        assertEquals("银联信用卡", report.variants[1].identity.title)
        assertEquals("信用卡", report.variants[1].identity.cardType)
        assertEquals(10000L, report.variants[1].wallets.single().balanceCents)
        assertEquals(2, report.applications.size)
    }

    @Test
    fun readsExpiryFromTrack2WhenTag5F24Missing() {
        val responses = Fixtures.visaCard.toMutableMap()
        val track2 = Fixtures.track2("4761731234567890D30031011234567890")
        val body = Hex.bytes("5A084761731234567890") +
            byteArrayOf(0x57, track2.size.toByte()) + track2 +
            Hex.bytes("5F25032401015F2A0201569F7906000000010000")
        responses["00B2010C00"] = byteArrayOf(0x70, body.size.toByte()) + body
        val report = read(responses)

        assertEquals("2030-03-31", report.identity.validTo)
        assertTrue(report.identity.fields.any { it.label == "有效期来源" && it.value.contains("57") })
    }

    @Test
    fun keepsPartialDataWhenCardLeavesField() {
        val transport = FakeCardTransport(responses = Fixtures.tuCard)
        transport.loseTagOn = "805C000204"
        val report = read(Fixtures.tuCard, transport)

        assertTrue(report.partial)
        assertEquals("读卡未完成", report.identity.title)
        assertTrue(report.warnings.any { it.contains("读卡中断") })
        assertTrue(report.rawFiles.any { it.note == "发卡信息" })
        assertNotNull(report.logs.firstOrNull { it.response.contains("通信中断") })
    }
}
