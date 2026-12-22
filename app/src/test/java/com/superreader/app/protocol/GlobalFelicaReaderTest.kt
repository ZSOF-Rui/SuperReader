package com.superreader.app.protocol

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GlobalFelicaReaderTest {
    private val idm = Hex.bytes("0123456789ABCDEF")

    @Test
    fun identifiesOctopusFromSystemCodeList() {
        val transport = FakeFelica(
            mapOf(
                "0A0C0123456789ABCDEF" to frame(
                    0x0D,
                    idm + byteArrayOf(0x02) + Hex.bytes("8008") + Hex.bytes("0003")
                )
            )
        )
        val session = ReadSession(null)

        assertTrue(GlobalFelicaReader(transport, session).read())
        assertEquals("八达通", session.transitIdentity?.title)
        assertEquals("系统码 / 公开服务块；未认证、未写卡", field(session, "读取范围"))
        assertTrue(session.rawFiles.any { it.note == "Request System Code" })
    }

    @Test
    fun readsEdyPublicServicesWithoutAuthentication() {
        val transport = FakeFelica(
            responses = mapOf(
                "0A0C0123456789ABCDEF" to frame(
                    0x0D,
                    idm + byteArrayOf(0x01) + Hex.bytes("FE00")
                ),
                "0D020123456789ABCDEF010B11" to frame(
                    0x03,
                    idm + Hex.bytes("0000010000")
                ),
                "0D020123456789ABCDEF011713" to frame(
                    0x03,
                    idm + Hex.bytes("0000010000")
                ),
                "0D020123456789ABCDEF010F17" to frame(
                    0x03,
                    idm + Hex.bytes("0000010000")
                ),
                "10060123456789ABCDEF010B11018000" to frame(
                    0x07,
                    idm + Hex.bytes("000001") + ByteArray(16) { 0x11 }
                ),
                "10060123456789ABCDEF011713018000" to frame(
                    0x07,
                    idm + Hex.bytes("000001") + ByteArray(16) { 0x22 }
                ),
                "10060123456789ABCDEF010F17018000" to frame(
                    0x07,
                    idm + Hex.bytes("000001") + ByteArray(16) { 0x33 }
                )
            )
        )
        val session = ReadSession(null)

        assertTrue(GlobalFelicaReader(transport, session).read())
        assertEquals("Edy", session.transitIdentity?.title)
        assertEquals("3 / 3 项", field(session, "公开服务"))
        assertTrue(session.rawFiles.count { it.note?.startsWith("Edy ") == true } == 3)
    }

    @Test
    fun ignoresUnknownSystemCodes() {
        val transport = FakeFelica(
            mapOf(
                "0A0C0123456789ABCDEF" to frame(
                    0x0D,
                    idm + byteArrayOf(0x01) + Hex.bytes("1234")
                )
            )
        )
        val session = ReadSession(null)

        assertFalse(GlobalFelicaReader(transport, session).read())
        assertEquals(null, session.transitIdentity)
    }

    private fun field(session: ReadSession, label: String): String? =
        session.transitIdentity?.fields?.firstOrNull { it.label == label }?.value

    private fun frame(command: Int, body: ByteArray): ByteArray =
        byteArrayOf((body.size + 2).toByte(), command.toByte()) + body

    private class FakeFelica(private val responses: Map<String, ByteArray>) : FelicaTransport {
        override val uidHex: String = "0123456789ABCDEF"
        override val tech: String = "NfcF"
        override var timeoutMs: Int = 3000
        val commands = mutableListOf<String>()

        override fun connect() = Unit

        override fun close() = Unit

        override fun idm(): ByteArray = Hex.bytes(uidHex)

        override fun transceive(command: ByteArray): ByteArray {
            val hex = Hex.string(command)
            commands += hex
            return responses[hex] ?: byteArrayOf(0x00, 0x00)
        }
    }
}
