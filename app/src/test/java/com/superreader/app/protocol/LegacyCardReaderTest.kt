package com.superreader.app.protocol

import com.superreader.app.model.CardProtocol
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LegacyCardReaderTest {
    private val selectCityUnion = "00A4040009A0000000038698070100"
    private val fci = Hex.bytes("6F00")

    private fun campusExtension(): ByteArray {
        val bytes = ByteArray(38)
        Hex.bytes("D5C5C8FD").copyInto(bytes, 0)
        "2023012345".toByteArray(Charsets.US_ASCII).copyInto(bytes, 28)
        return bytes
    }

    @Test
    fun readsTsinghuaCampusExtension() {
        val transport = FakeCardTransport(
            tech = "IsoDep / NfcB",
            responses = mapOf(
                selectCityUnion to fci,
                "00B0960026" to campusExtension(),
                "805C000104" to Hex.bytes("000003E8")
            )
        )
        val report = CardReader(
            transport,
            Fixtures.database,
            clock = { 1_780_000_000_000L },
            experimental = true
        ).read()

        assertEquals("清华大学校园卡", report.identity.title)
        assertEquals(listOf(CardProtocol.LOCAL_TRANSIT), report.identity.protocols)
        assertEquals("2023012345", report.identity.number)
        assertTrue(report.identity.fields.any { it.label == "姓名" && it.value == "张三" })
        assertEquals(1000L, report.wallets.single().balanceCents)
        assertTrue(transport.commands.contains("805C000104"))
        assertTrue(transport.commands.none { it.startsWith("0020") })
    }

    @Test
    fun ordinaryCityUnionCardIsNotMistakenForCampusCard() {
        val transport = FakeCardTransport(
            tech = "IsoDep / NfcB",
            responses = mapOf(
                selectCityUnion to fci,
                "00B0960026" to ByteArray(38)
            )
        )
        val report = CardReader(
            transport,
            Fixtures.database,
            clock = { 1_780_000_000_000L },
            experimental = true
        ).read()

        assertTrue(report.identity.title != "清华大学校园卡")
    }

    @Test
    fun readsChinaResidentIdGuidOnly() {
        val transport = FakeCardTransport(
            tech = "IsoDep / NfcB",
            responses = mapOf(
                "0036000008" to Hex.bytes("0123456789ABCDEF"),
                "00A40400026002" to fci,
                "80B0000020" to Hex.bytes("12345678901234567890ABCDEF123456")
            )
        )
        val channel = ApduChannel(transport)
        channel.connect()
        val session = ReadSession(null)
        assertTrue(LegacyCardReader(channel, session).readChinaId())
        assertEquals("居民身份证（二代）", session.sourceIdentity?.title)
        assertEquals("0123456789ABCDEF", session.sourceIdentity?.number)
    }

    @Test
    fun readsChinaResidentIdThroughFullReader() {
        val transport = FakeCardTransport(
            tech = "IsoDep / NfcB",
            responses = mapOf(
                "0036000008" to Hex.bytes("0123456789ABCDEF"),
                "00A40400026002" to fci,
                "80B0000020" to Hex.bytes("12345678901234567890ABCDEF123456")
            )
        )
        val report = CardReader(
            transport,
            Fixtures.database,
            clock = { 1_780_000_000_000L },
            experimental = true
        ).read()

        assertEquals("居民身份证（二代）", report.identity.title)
        assertEquals("0123456789ABCDEF", report.identity.number)
        assertTrue(report.identity.fields.any { it.label == "管理号" })
        assertTrue(report.identity.fields.none { it.label == "姓名" })
        assertTrue(transport.commands.none { it.startsWith("0020") })
    }

    @Test
    fun readsDesfireVersionWithoutKeys() {
        val transport = FakeCardTransport(
            rawResponses = mapOf(
                "9060000000" to Hex.bytes("04040401010091AF"),
                "90AF000000" to Hex.bytes("00000000000000000000000010249100")
            )
        )
        val report = CardReader(
            transport,
            Fixtures.database,
            clock = { 1_780_000_000_000L },
            experimental = true
        ).read()

        assertEquals("MIFARE DESFire", report.identity.title)
        assertEquals("040404010100", report.rawFiles.first { it.note == "GetVersion 硬件信息" }.hex)
        assertTrue(
            transport.commands.none {
                it.startsWith("90AA") || it.startsWith("903D") ||
                    it.startsWith("90D6") || it.startsWith("90FC")
            }
        )
        assertNotNull(report.identity.fields.firstOrNull { it.label == "产品类型" })
    }
}
