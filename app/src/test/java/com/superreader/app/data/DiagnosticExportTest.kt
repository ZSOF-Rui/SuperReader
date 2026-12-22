package com.superreader.app.data

import com.superreader.app.model.CardApplication
import com.superreader.app.model.CardCategory
import com.superreader.app.model.CardField
import com.superreader.app.model.CardIdentity
import com.superreader.app.model.CardProtocol
import com.superreader.app.model.ReadReport
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DiagnosticExportTest {

    private val fullNumber = "31049914000123456"

    private fun report() = ReadReport(
        uid = "04A1B2C3D4E5F6",
        tech = "IsoDep / NfcA",
        scannedAtEpochMs = 0L,
        identity = CardIdentity(
            title = "测试交通卡",
            category = CardCategory.TRANSIT,
            number = fullNumber,
            numberSensitive = true,
            protocols = listOf(CardProtocol.T_UNION),
            fields = listOf(
                CardField("应用序列号", "000$fullNumber"),
                CardField("城市代码", "3710"),
                CardField("内部标识", "9988776655443322", sensitive = true)
            )
        ),
        applications = listOf(
            CardApplication(
                aid = "A000000632010105",
                label = "TUEP",
                protocol = CardProtocol.T_UNION,
                fields = listOf(CardField("卡号", "6222021234567890123"))
            )
        )
    )

    @Test
    fun masksCardNumberAndNumberLikeFields() {
        val text = buildDiagnosticText(report(), emptyList(), "1.4.0", 8)
        assertFalse(text.contains(fullNumber))
        assertFalse(text.contains("6222021234567890123"))
        assertTrue(text.contains("310499 **** 3456"))
        assertTrue(text.contains("城市代码: 3710"))
    }

    @Test
    fun masksSensitiveFieldsEvenWithoutNumberMatch() {
        val text = buildDiagnosticText(report(), emptyList(), "1.4.0", 8)
        assertFalse(text.contains("9988776655443322"))
        assertTrue(text.contains("998877 **** 3322"))
    }
}
