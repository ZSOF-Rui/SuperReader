package com.superreader.app.protocol

import com.superreader.app.model.CardCategory
import com.superreader.app.model.CardIdentity
import com.superreader.app.model.CardProtocol
import com.superreader.app.model.CardStatus
import com.superreader.app.model.ReadReport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OctopusCardNumberTest {
    @Test
    fun normalizesEightOrNineDigitOctopusNumbers() {
        assertEquals("12345678", OctopusCardNumber.normalize("12345678"))
        assertEquals("12345678(9)", OctopusCardNumber.normalize("123456789"))
        assertEquals("12345678(9)", OctopusCardNumber.normalize("12345678（9）"))
        assertEquals(null, OctopusCardNumber.normalize("1234567"))
    }

    @Test
    fun keepsIdmSeparateFromPrintedOctopusNumber() {
        val report = ReadReport(
            uid = "UID",
            tech = "IsoDep / NfcF",
            scannedAtEpochMs = 1L,
            identity = CardIdentity(
                title = "八达通 · 全国通卡",
                category = CardCategory.TRANSIT,
                number = "3104850012345678901",
                numberLabel = "交通联合卡号",
                numberSensitive = true,
                status = CardStatus.ACTIVE,
                protocols = listOf(CardProtocol.T_UNION, CardProtocol.OCTOPUS),
                fields = listOf(
                    com.superreader.app.model.CardField(
                        OctopusCardNumber.IDM_FIELD,
                        "0123456789ABCDEF",
                        mono = true
                    )
                )
            )
        )

        assertEquals("0123456789ABCDEF", OctopusCardNumber.idmOf(report))
        val enriched = OctopusCardNumber.enrich(report, "0123456789ABCDEF", "12345678(9)")
        assertNotNull(enriched.identity.fields.firstOrNull {
            it.label == OctopusCardNumber.NUMBER_FIELD && it.value == "12345678(9)"
        })
        assertNotNull(enriched.identity.fields.firstOrNull {
            it.label == OctopusCardNumber.IDM_FIELD && it.value == "0123456789ABCDEF"
        })
    }

    @Test
    fun standaloneOctopusShowsCardNumberAsPrimaryAfterEnrichment() {
        val report = ReadReport(
            uid = "0123456789ABCDEF",
            tech = "NfcF",
            scannedAtEpochMs = 1L,
            identity = CardIdentity(
                title = "八达通",
                category = CardCategory.TRANSIT,
                number = "0123456789ABCDEF",
                numberLabel = "FeliCa IDm（芯片识别码）",
                status = CardStatus.ACTIVE,
                protocols = listOf(CardProtocol.OCTOPUS)
            )
        )

        val enriched = OctopusCardNumber.enrich(report, "0123456789ABCDEF", "12345678(9)")
        assertEquals("12345678(9)", enriched.identity.number)
        assertEquals(OctopusCardNumber.NUMBER_FIELD, enriched.identity.numberLabel)
        assertTrue(enriched.identity.fields.any { it.label == OctopusCardNumber.IDM_FIELD })
    }
}
