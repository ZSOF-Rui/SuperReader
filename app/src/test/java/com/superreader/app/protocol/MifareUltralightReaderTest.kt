package com.superreader.app.protocol

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MifareUltralightReaderTest {
    private class FakeUltralight(
        private val delegate: FakeCardTransport
    ) : MifareUltralightTransport {
        override val uidHex: String? get() = delegate.uidHex
        override val tech: String get() = delegate.tech
        override var timeoutMs: Int
            get() = delegate.timeoutMs
            set(value) { delegate.timeoutMs = value }

        override fun connect() = delegate.connect()
        override fun close() = delegate.close()
        override fun transceive(command: ByteArray): ByteArray = delegate.transceive(command)
    }

    @Test
    fun readsVersionAndPublicMemory() {
        val transport = FakeCardTransport(
            tech = "NfcA / MifareUltralight",
            responses = mapOf(
                "60" to Hex.bytes("04040201000F0300"),
                "3000" to Hex.bytes("000102030405060708090A0B0C0D0E0F")
            )
        )
        val session = ReadSession(null)
        transport.connect()
        assertTrue(MifareUltralightReader(FakeUltralight(transport), session).read())

        val identity = session.sourceIdentity
        assertNotNull(identity)
        assertEquals("NTAG213", identity!!.title)
        assertEquals("04A1B2C3D4E5F6", identity.number)
        assertTrue(identity.fields.any { it.label == "存储容量" && it.value == "180 字节" })
        assertTrue(identity.fields.any { it.label == "已读取" && it.value == "16 字节公开存储区" })
        assertTrue(session.rawFiles.any { it.note == "页面 0x00 起（4 页）" })
        assertTrue(transport.commands.none { it.startsWith("35") })
        assertTrue(transport.commands.none { it.startsWith("A2") })
        assertTrue(transport.commands.none { it.startsWith("1B") })
    }

    @Test
    fun parsesNtag215AndUltralightEv1Versions() {
        val ntag215 = MifareUltralightReader.parseVersion(Hex.bytes("0404020100110300"))
        assertNotNull(ntag215)
        assertEquals("NTAG215", ntag215!!.productName)
        assertEquals(540, ntag215.realSize)
        assertEquals(135, ntag215.pageCount)

        val ultralight = MifareUltralightReader.parseVersion(Hex.bytes("04030101000B0300"))
        assertNotNull(ultralight)
        assertEquals("MIFARE Ultralight", ultralight!!.productType)
        assertEquals("EV1 · 0", ultralight.productVersion)
        assertEquals(32, ultralight.realSize)
    }

    @Test
    fun rejectsShortVersionResponse() {
        val transport = FakeCardTransport(responses = mapOf("60" to Hex.bytes("0404")))
        val session = ReadSession(null)
        transport.connect()
        assertTrue(!MifareUltralightReader(FakeUltralight(transport), session).read())
        assertTrue(transport.commands == listOf("60"))
    }
}
