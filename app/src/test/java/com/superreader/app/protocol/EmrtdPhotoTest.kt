package com.superreader.app.protocol

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EmrtdPhotoTest {
    private val jpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte()) +
        ByteArray(300) { index -> index.toByte() } +
        byteArrayOf(0xFF.toByte(), 0xD9.toByte())

    @Test
    fun extractsBitFromCbeffStructure() {
        val dg2 = tlv(
            0x75,
            tlv(
                0x7F61,
                byteArrayOf(0x02, 0x01, 0x08) + tlv(0x7F60, tlv(0xA1, tlv(0x5F2E, jpeg)))
            )
        )

        val extracted = EmrtdPhoto.extract(dg2)!!
        assertArrayEquals(jpeg, extracted.bytes)
        assertEquals("JPEG", extracted.format)
        assertEquals("JPEG", EmrtdPhoto.format(extracted.bytes))
    }

    @Test
    fun acceptsAlternateBitTag() {
        val dg2 = tlv(0x75, tlv(0x7F61, tlv(0x7F2E, jpeg)))

        assertArrayEquals(jpeg, EmrtdPhoto.extract(dg2)!!.bytes)
    }

    @Test
    fun fallsBackToJpegMarkers() {
        val dg2 = tlv(0x75, byteArrayOf(0x01, 0x02, 0x03, 0x04) + jpeg)

        assertArrayEquals(jpeg, EmrtdPhoto.extract(dg2)!!.bytes)
    }

    @Test
    fun findsJpegBehindBinaryHeader() {
        val dg2 = tlv(
            0x75,
            tlv(0x7F61, tlv(0x7F60, tlv(0xA1, tlv(0x5F2E, byteArrayOf(0, 0, 0, 14) + jpeg))))
        )

        val extracted = EmrtdPhoto.extract(dg2)!!
        assertArrayEquals(jpeg, extracted.bytes)
        assertEquals("JPEG", extracted.format)
    }

    @Test
    fun extractsRawJpeg2000Codestream() {
        val j2k = byteArrayOf(0xFF.toByte(), 0x4F, 0xFF.toByte(), 0x51) +
            ByteArray(300) { index -> index.toByte() } +
            byteArrayOf(0xFF.toByte(), 0xD9.toByte())
        val dg2 = tlv(0x75, tlv(0x7F61, tlv(0x7F2E, byteArrayOf(0, 0, 0, 8) + j2k)))

        val extracted = EmrtdPhoto.extract(dg2)!!
        assertEquals("JPEG 2000", extracted.format)
        assertArrayEquals(j2k, extracted.bytes)
    }

    @Test
    fun trimsTrailingBytesAfterJpeg2000EndMarker() {
        val j2k = byteArrayOf(0xFF.toByte(), 0x4F, 0xFF.toByte(), 0x51) +
            ByteArray(300) { index -> index.toByte() } +
            byteArrayOf(0xFF.toByte(), 0xD9.toByte())
        val dg2 = tlv(
            0x75,
            tlv(0x7F61, tlv(0x7F2E, j2k + "CBEFF-PADDING".toByteArray()))
        )

        val extracted = EmrtdPhoto.extract(dg2)!!
        assertEquals("JPEG 2000", extracted.format)
        assertArrayEquals(j2k, extracted.bytes)
    }

    @Test
    fun trimsTrailingBytesAfterJpeg2000Boxes() {
        val signature = byteArrayOf(
            0x00, 0x00, 0x00, 0x0C, 0x6A, 0x50, 0x20, 0x20,
            0x0D, 0x0A, 0x87.toByte(), 0x0A
        )
        val ftyp = byteArrayOf(
            0x00, 0x00, 0x00, 0x14, 0x66, 0x74, 0x79, 0x70,
            0x6A, 0x70, 0x32, 0x20, 0x00, 0x00, 0x00, 0x00,
            0x6A, 0x70, 0x32, 0x20
        )
        val payload = ByteArray(300) { index -> (index + 1).toByte() }
        val codestream = byteArrayOf(
            0x00, 0x00, 0x01, 0x34, 0x6A, 0x70, 0x32, 0x63
        ) + payload
        val jp2 = signature + ftyp + codestream
        val dg2 = tlv(0x75, tlv(0x7F61, tlv(0x5F2E, jp2 + ByteArray(64) { 0x55 })))

        val extracted = EmrtdPhoto.extract(dg2)!!
        assertEquals("JPEG 2000", extracted.format)
        assertArrayEquals(jp2, extracted.bytes)
    }

    @Test
    fun returnsNullForUnknownData() {
        assertNull(EmrtdPhoto.extract(tlv(0x75, ByteArray(64) { 0x11 })))
    }

    @Test
    fun detectsJpeg2000() {
        val jp2 = byteArrayOf(
            0x00, 0x00, 0x00, 0x0C, 0x6A, 0x50, 0x20, 0x20,
            0x0D, 0x0A, 0x87.toByte(), 0x0A
        ) + ByteArray(280) { index -> index.toByte() }

        assertEquals("JPEG 2000", EmrtdPhoto.format(jp2))
    }

    private fun tlv(tag: Int, value: ByteArray): ByteArray {
        val tagBytes = if (tag <= 0xFF) {
            byteArrayOf(tag.toByte())
        } else {
            byteArrayOf((tag ushr 8).toByte(), tag.toByte())
        }
        val length = when {
            value.size < 0x80 -> byteArrayOf(value.size.toByte())
            value.size <= 0xFF -> byteArrayOf(0x81.toByte(), value.size.toByte())
            else -> byteArrayOf(
                0x82.toByte(),
                (value.size ushr 8).toByte(),
                value.size.toByte()
            )
        }
        return tagBytes + length + value
    }
}
