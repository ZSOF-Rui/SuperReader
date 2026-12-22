package com.superreader.app.protocol

import com.superreader.app.model.CardCategory
import com.superreader.app.model.CardIdentity
import com.superreader.app.model.CardProtocol
import com.superreader.app.model.CardStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VariantLabelsTest {
    private fun sessionWith(vararg apps: PaymentAppRead): ReadSession =
        ReadSession(null).apply { apps.forEach(::addPaymentApp) }

    private fun mcApp(aid: String, pan: String): PaymentAppRead {
        val protocols = listOf(CardProtocol.MASTERCARD)
        return PaymentAppRead(
            aid = aid,
            protocol = CardProtocol.MASTERCARD,
            label = "万事达 · 借记卡",
            identity = CardIdentity(
                title = "万事达借记卡",
                subtitle = "Debit Mastercard",
                category = CardCategory.BANK,
                number = pan,
                numberSensitive = true,
                cardType = "借记卡",
                status = CardStatus.ACTIVE,
                protocols = protocols
            ),
            wallets = emptyList(),
            transactions = emptyList(),
            preferred = aid == "A0000000041010"
        )
    }

    private fun variants(vararg apps: PaymentAppRead) =
        CardReader(FakeCardTransport(), null).buildVariants(sessionWith(*apps), emptyList(), emptyList())

    @Test
    fun mergesSameMastercardDebitAppIntoOneVariant() {
        val result = variants(
            mcApp("A0000000041010", "5273750000006420"),
            mcApp("A0000000043060", "5273750000006420")
        )

        assertEquals(1, result.size)
        assertEquals("万事达 · 借记卡", result.single().label)
    }

    @Test
    fun mergesSamePanAppsEvenWhenDebitWordingDiffers() {
        val stored = mcApp("A0000000041010", "377138000000001")
        val other = mcApp("A0000000250101", "377138000000001").copy(
            protocol = CardProtocol.AMEX,
            identity = mcApp("A0000000250101", "377138000000001").identity.copy(
                title = "中信银行 · 储蓄卡",
                subtitle = "AMEX DEBIT",
                cardType = "储蓄卡",
                protocols = listOf(CardProtocol.AMEX)
            )
        )
        val storedAmex = stored.copy(
            protocol = CardProtocol.AMEX,
            identity = stored.identity.copy(
                title = "中信银行 · 借记卡",
                cardType = "借记卡",
                protocols = listOf(CardProtocol.AMEX)
            )
        )

        val result = variants(storedAmex, other)

        assertEquals(1, result.size)
        assertEquals("美国运通 · 借记卡", result.single().label)
    }

    @Test
    fun keepsDistinctSuffixForDifferentPan() {
        val result = variants(
            mcApp("A0000000041010", "5273750000006420"),
            mcApp("A0000000043060", "5273750000007711")
        )

        assertEquals(2, result.size)
        assertEquals(listOf("万事达 · 借记卡 · 6420", "万事达 · 借记卡 · 7711"), result.map { it.label }.sorted())
        assertTrue(result.all { it.label.startsWith("万事达 · 借记卡 · ") })
    }

    @Test
    fun mergesAmexChinaDebitAppsWithDifferentPanAndDebitWording() {
        val domestic = mcApp("A000000790010602", "3771380000000010").copy(
            protocol = CardProtocol.AMEX,
            label = "AMEX CHINA Debit",
            identity = mcApp("A000000790010602", "3771380000000010").identity.copy(
                title = "中信银行 · 储蓄卡",
                subtitle = "AMEX CHINA Debit",
                issuer = "中信银行（BIN 推断）",
                cardType = "储蓄卡",
                protocols = listOf(CardProtocol.AMEX)
            )
        )
        val international = mcApp("A000000025010602", "3771380000000028").copy(
            protocol = CardProtocol.AMEX,
            label = "AMEX Debit",
            identity = mcApp("A000000025010602", "3771380000000028").identity.copy(
                title = "中信银行 · 借记卡",
                subtitle = "AMEX Debit",
                issuer = "中信银行（BIN 推断）",
                cardType = "借记卡",
                protocols = listOf(CardProtocol.AMEX)
            )
        )

        val result = variants(domestic, international)

        assertEquals(1, result.size)
        assertEquals("美国运通 · 储蓄卡", result.single().label)
        assertEquals("3771380000000010", result.single().identity.number)
    }
}
