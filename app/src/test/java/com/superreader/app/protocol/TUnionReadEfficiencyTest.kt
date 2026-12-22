package com.superreader.app.protocol

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TUnionReadEfficiencyTest {
    @Test
    fun stopsAfterTwoBlankJourneyAndFareRecords() {
        val transport = BlankRecordTransport()
        val channel = ApduChannel(transport)
        channel.connect()
        val session = ReadSession(Fixtures.database)

        TUnionReader(channel, session, readCardholder = false).read()

        val journeyReads = transport.commands.count { it.startsWith("00B2") && it.substring(6, 8) == "F4" }
        val fareReads = transport.commands.count { it.startsWith("00B2") && it.substring(6, 8) == "C4" }
        assertTrue("journeyReads=$journeyReads", journeyReads <= 2)
        assertTrue("fareReads=$fareReads", fareReads <= 2)
        assertTrue(session.transactions.isEmpty())
    }

    private class BlankRecordTransport : CardTransport {
        override val uidHex: String = "01020304"
        override val tech: String = "IsoDep / NfcA"
        override var timeoutMs: Int = 1500
        val commands = mutableListOf<String>()
        private var connected = false

        override fun connect() {
            connected = true
        }

        override fun close() {
            connected = false
        }

        override fun transceive(command: ByteArray): ByteArray {
            check(connected)
            val hex = Hex.string(command)
            commands += hex
            val body = when {
                hex == "00A4040008A00000063201010500" ->
                    Hex.bytes("6F0B8407A000000632010105")
                hex == "00B0950000" -> Hex.bytes("01011000FFFFFFFF0201" + "0".repeat(20) + "240101203012310000")
                hex == "00B0970000" -> Hex.bytes("00000156100010000001" + "00".repeat(52))
                hex == "805C000204" -> Hex.bytes("00000000")
                hex.startsWith("00B2") && (hex.substring(6, 8) == "F4" || hex.substring(6, 8) == "C4") ->
                    if (hex.substring(6, 8) == "F4") ByteArray(32) else ByteArray(23)
                else -> return byteArrayOf(0x6A.toByte(), 0x82.toByte())
            }
            return body + byteArrayOf(0x90.toByte(), 0x00)
        }
    }
}
