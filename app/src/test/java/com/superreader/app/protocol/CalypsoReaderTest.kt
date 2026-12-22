package com.superreader.app.protocol

import com.superreader.app.model.CardProtocol
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalypsoReaderTest {
    private val selectTic = "00A4040008315449432E49434100"
    private val fci = Hex.bytes("6F00")

    // 0x250901 (Navigo) 从第 13 位开始、长 24 位。
    private val navigoEnvironment = Hex.bytes("0001284808000000")
    private val icc = Hex.bytes(
        "000000000000000000000000" + "1234567890123456" + "00000000000000"
    )

    @Test
    fun identifiesNavigoAndReadsPublicFiles() {
        val transport = FakeCardTransport(
            responses = mapOf(
                selectTic to fci,
                "00B2013C1D" to navigoEnvironment,
                "00B201141D" to icc,
                "00B201F41D" to Hex.bytes("01020304"),
                "00B201441D" to Hex.bytes("AABBCCDD")
            )
        )
        val report = CardReader(
            transport,
            Fixtures.database,
            clock = { 1_780_000_000_000L },
            experimental = true
        ).read()

        assertEquals("Navigo", report.identity.title)
        assertEquals(listOf(CardProtocol.CALYPSO), report.identity.protocols)
        assertEquals("1234567890123456", report.identity.number)
        assertEquals("Calypso", report.applications.single().label)
        assertTrue(report.identity.fields.any { it.label == "网络 ID" && it.value == "0x250901" })
        assertTrue(report.rawFiles.any { it.note == "票务环境" })
        assertTrue(report.rawFiles.any { it.note == "合约列表（原始）" })
        assertTrue(report.rawFiles.any { it.note == "事件日志（原始）" })
        assertTrue(report.wallets.isEmpty())
        assertTrue(transport.commands.none { it.startsWith("0020") })
        assertTrue(
            transport.commands.none {
                it.startsWith("00D6") || it.startsWith("80D6") ||
                    it.startsWith("00DA") || it.startsWith("80DA")
            }
        )
    }

    @Test
    fun unknownNetworkFallsBackToGenericCalypso() {
        val transport = FakeCardTransport(
            responses = mapOf(
                selectTic to fci,
                "00B2013C1D" to Hex.bytes("0000000000000000")
            )
        )
        val report = CardReader(
            transport,
            Fixtures.database,
            clock = { 1_780_000_000_000L },
            experimental = true
        ).read()

        assertEquals("Calypso 交通卡", report.identity.title)
        assertTrue(report.warnings.any { it.contains("Calypso") })
    }
}
