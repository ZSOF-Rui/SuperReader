package com.superreader.app.protocol

import com.superreader.app.model.CardCategory
import com.superreader.app.model.CardProtocol
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GlobalDesfireReaderTest {
    private val hardware = Hex.bytes("040101010018")
    private val versionData = Hex.bytes("0401010100180500000000000326")

    @Test
    fun readsOpalApplicationsWithoutAuthentication() {
        val transport = FakeCardTransport(
            rawResponses = mapOf(
                "9060000000" to hardware + Hex.bytes("91AF"),
                "90AF000000" to versionData + Hex.bytes("9100"),
                "906A000000" to Hex.bytes("314553") + Hex.bytes("9100"),
                "905A00000331455300" to Hex.bytes("9100"),
                "906F000000" to Hex.bytes("0102") + Hex.bytes("9100"),
                "90F50000010100" to Hex.bytes("0000EEE00F00") + Hex.bytes("9100"),
                "90F50000010200" to Hex.bytes("0000EEE00F00") + Hex.bytes("9100")
            )
        )
        val report = readReport(transport)

        assertEquals("Opal", report.identity.title)
        assertEquals(CardCategory.TRANSIT, report.identity.category)
        assertEquals(listOf(CardProtocol.GLOBAL_TRANSIT), report.identity.protocols)
        assertTrue(report.rawFiles.any { it.note == "GetApplicationIDs" })
        assertTrue(report.applications.any { it.label == "Opal" })
        assertTrue(report.warnings.any { it.contains("未尝试密钥") })
    }

    @Test
    fun probesKnownApplicationsWhenEnumerationFails() {
        val transport = FakeCardTransport(
            rawResponses = mapOf(
                "9060000000" to hardware + Hex.bytes("91AF"),
                "90AF000000" to versionData + Hex.bytes("9100"),
                "906A000000" to Hex.bytes("6A81"),
                "905A00000331455300" to Hex.bytes("9100"),
                "906F000000" to Hex.bytes("01") + Hex.bytes("9100"),
                "90F50000010100" to Hex.bytes("0000EEE00F00") + Hex.bytes("9100")
            )
        )
        val report = readReport(transport)

        assertEquals("Opal", report.identity.title)
        assertTrue(transport.commands.contains("905A00000331455300"))
    }

    @Test
    fun ignoresUnknownDesfireCards() {
        val transport = FakeCardTransport(
            rawResponses = mapOf(
                "9060000000" to hardware + Hex.bytes("91AF"),
                "90AF000000" to versionData + Hex.bytes("9100"),
                "906A000000" to Hex.bytes("111111") + Hex.bytes("9100")
            )
        )
        val session = ReadSession(null)
        val channel = ApduChannel(transport).also { it.connect() }
        val claimed = GlobalDesfireReader(channel, session).read()

        assertFalse(claimed)
        assertEquals(null, session.transitIdentity)
    }

    @Test
    fun neverSendsAuthenticateOrFileReadCommands() {
        val transport = FakeCardTransport(
            rawResponses = mapOf(
                "9060000000" to hardware + Hex.bytes("91AF"),
                "90AF000000" to versionData + Hex.bytes("9100"),
                "906A000000" to Hex.bytes("314553") + Hex.bytes("9100"),
                "905A00000331455300" to Hex.bytes("9100"),
                "906F000000" to Hex.bytes("01") + Hex.bytes("9100"),
                "90F50000010100" to Hex.bytes("0000EEE00F00") + Hex.bytes("9100")
            )
        )
        readReport(transport)

        assertFalse(transport.commands.any { it.startsWith("90AE") })
        assertFalse(transport.commands.any { it.startsWith("90BD") })
    }

    private fun readReport(transport: FakeCardTransport) = CardReader(
        transport = transport,
        experimental = true
    ).read()
}
