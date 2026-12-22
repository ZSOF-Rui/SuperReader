package com.superreader.app.protocol

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GlobalClassicReaderTest {
    private val oysterBlock1 = Hex.bytes("964142434445464748494A4B4C4D0101")

    @Test
    fun identifiesOysterAndReadsOpenSectors() {
        val transport = FakeClassic(
            blocks = mapOf(
                1 to oysterBlock1,
                2 to ByteArray(16) { 0xFF.toByte() },
                4 to Hex.bytes("00112233445566778899AABBCCDDEEFF")
            ),
            openSectors = setOf(0, 1)
        )
        val session = ReadSession(null)

        assertTrue(GlobalClassicReader(transport, session).read())
        assertEquals("Oyster", session.transitIdentity?.title)
        assertEquals("2 / 16（公开密钥）", field(session, "可读扇区"))
        assertTrue(session.rawFiles.any { it.sfi == 1 && it.record == 0 })
        assertTrue(session.warnings.any { it.contains("未暴力破解") })
        assertTrue(session.extraLogs.any { it.command == "MIFARE AUTH/READ" })
    }

    @Test
    fun reads4kHighSectorsAtAbsoluteBlock128() {
        val transport = FakeClassic(
            blocks = mapOf(
                1 to oysterBlock1,
                2 to ByteArray(16) { 0xFF.toByte() },
                128 to Hex.bytes("AABBCCDDEEFF00112233445566778899")
            ),
            openSectors = setOf(0, 32),
            sectors = 40
        )
        val session = ReadSession(null)

        assertTrue(GlobalClassicReader(transport, session).read())
        assertEquals("2 / 40（公开密钥）", field(session, "可读扇区"))
        assertTrue(session.rawFiles.any { it.sfi == 32 && it.record == 0 })
    }

    @Test
    fun ignoresUnknownMifareClassicCards() {
        val transport = FakeClassic(
            blocks = mapOf(1 to ByteArray(16), 2 to ByteArray(16)),
            openSectors = setOf(0, 1)
        )
        val session = ReadSession(null)

        assertFalse(GlobalClassicReader(transport, session).read())
        assertEquals(null, session.transitIdentity)
    }

    @Test
    fun returnsFalseWhenNoPublicKeyOpensSectorZero() {
        val transport = FakeClassic(
            blocks = mapOf(1 to oysterBlock1, 2 to ByteArray(16) { 0xFF.toByte() }),
            openSectors = emptySet()
        )
        val session = ReadSession(null)

        assertFalse(GlobalClassicReader(transport, session).read())
        assertEquals(null, session.transitIdentity)
    }

    private fun field(session: ReadSession, label: String): String? =
        session.transitIdentity?.fields?.firstOrNull { it.label == label }?.value

    private class FakeClassic(
        private val blocks: Map<Int, ByteArray>,
        private val openSectors: Set<Int>,
        private val sectors: Int = 16
    ) : MifareBlockTransport {
        override val uidHex: String = "11223344556677"
        override val tech: String = "MifareClassic"
        override var timeoutMs: Int = 3000
        override val sectorCount: Int = sectors
        override val typeLabel: String = "MIFARE Classic"

        override fun connect() = Unit

        override fun close() = Unit

        override fun transceive(command: ByteArray): ByteArray = ByteArray(0)

        override fun authenticateSector(sector: Int, key: ByteArray, keyA: Boolean): Boolean =
            sector in openSectors

        override fun readBlock(block: Int): ByteArray =
            blocks[block] ?: throw IllegalStateException("block $block unavailable")
    }
}
