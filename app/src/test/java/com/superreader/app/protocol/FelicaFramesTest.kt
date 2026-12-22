package com.superreader.app.protocol

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class FelicaFramesTest {
    private val idm = Hex.bytes("0123456789ABCDEF")

    @Test
    fun pollingFrameUsesLittleEndianSystemCode() {
        assertArrayEquals(
            Hex.bytes("060008800100"),
            FelicaFrames.polling(0x8008)
        )
    }

    @Test
    fun requestServiceFrameIncludesIdmCountAndSystemCode() {
        assertArrayEquals(
            Hex.bytes("0D020123456789ABCDEF010880"),
            FelicaFrames.requestService(idm, 0x8008)
        )
    }

    @Test
    fun requestSystemCodeFrameContainsOnlyIdm() {
        assertArrayEquals(
            Hex.bytes("0A0C0123456789ABCDEF"),
            FelicaFrames.requestSystemCodes(idm)
        )
    }

    @Test
    fun readWithoutEncryptionFrameMatchesNfcFFraming() {
        assertArrayEquals(
            Hex.bytes("10060123456789ABCDEF011701018000"),
            FelicaFrames.readWithoutEncryption(idm, 0x0117, 0)
        )
    }

    @Test
    fun readWithoutEncryptionFrameSupportsMultipleBlocks() {
        assertArrayEquals(
            Hex.bytes("12060123456789ABCDEF010F090280008001"),
            FelicaFrames.readWithoutEncryption(idm, 0x090F, intArrayOf(0, 1))
        )
    }

    @Test
    fun stripsOptionalLengthByte() {
        val frame = Hex.bytes("0F030123456789ABCDEF0000010117")
        assertArrayEquals(
            Hex.bytes("030123456789ABCDEF0000010117"),
            FelicaFrames.stripLength(frame)
        )
        val withoutLength = Hex.bytes("030123456789ABCDEF0000010117")
        assertArrayEquals(withoutLength, FelicaFrames.stripLength(withoutLength))
    }

    @Test
    fun statusFlagsAreLittleEndian() {
        val ok = Hex.bytes("070123456789ABCDEF000001" + "00".repeat(16))
        assertEquals(0, FelicaFrames.status(ok))
        val busy = Hex.bytes("070123456789ABCDEF0102")
        assertEquals(0x0201, FelicaFrames.status(busy))
    }
}
