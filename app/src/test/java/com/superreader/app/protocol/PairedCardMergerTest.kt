package com.superreader.app.protocol

import com.superreader.app.model.CardCategory
import com.superreader.app.model.CardIdentity
import com.superreader.app.model.CardProtocol
import com.superreader.app.model.CardStatus
import com.superreader.app.model.ReadReport
import com.superreader.app.model.WalletInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PairedCardMergerTest {
    private fun report(
        protocol: CardProtocol,
        title: String,
        number: String,
        wallet: WalletInfo,
        tech: String,
        numberLabel: String = "卡号"
    ) = ReadReport(
        uid = "01020304",
        tech = tech,
        scannedAtEpochMs = 1_780_000_000_000L,
        identity = CardIdentity(
            title = title,
            category = CardCategory.TRANSIT,
            number = number,
            numberLabel = numberLabel,
            status = CardStatus.ACTIVE,
            protocols = listOf(protocol)
        ),
        wallets = listOf(wallet)
    )

    @Test
    fun mergesOctopusTUnionWithFeliCaWalletIntoOneCard() {
        val tUnion = report(
            CardProtocol.T_UNION,
            "八达通·全国通卡",
            "3104850012345678901",
            WalletInfo("交通联合余额", 1234L, "CNY", CardProtocol.T_UNION),
            "IsoDep / NfcA"
        )
        val octopus = report(
            CardProtocol.OCTOPUS,
            "八达通",
            "0123456789ABCDEF",
            WalletInfo("八达通余额", 5678L, "HKD", CardProtocol.OCTOPUS),
            "NfcF",
            numberLabel = "FeliCa IDm"
        )

        val merged = PairedCardMerger.mergeTUnionOctopus(tUnion, octopus)

        assertNotNull(merged)
        assertEquals(
            listOf(CardProtocol.T_UNION, CardProtocol.OCTOPUS),
            merged!!.identity.protocols
        )
        assertEquals("八达通 · 全国通卡", merged.identity.title)
        assertEquals(2, merged.wallets.size)
        assertEquals(listOf(1234L, 5678L), merged.wallets.map { it.balanceCents })
        assertTrue(merged.identity.fields.any { it.label == "另含交通应用" && it.value.contains("八达通") })
        assertTrue(
            merged.identity.fields.any {
                it.label == "八达通 · FeliCa IDm" && it.value == "0123456789ABCDEF"
            }
        )
        assertTrue(merged.warnings.any { it.contains("已继续读取八达通 FeliCa") })
    }
}
