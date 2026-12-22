package com.superreader.app.protocol

// EF.DG2 wraps the holder's portrait in a CBEFF structure:
// 75 -> 7F61 -> 7F60 -> A1 -> 5F2E. Some issuers use 7F2E instead, a few
// cards add a binary header before the image, and some Chinese permits store
// a raw JPEG 2000 codestream. Scan for image signatures instead of trusting
// the first byte of the biometric data block.
internal object EmrtdPhoto {
    data class PhotoImage(val bytes: ByteArray, val format: String)

    private val JPEG_SOI = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte())
    private val JPEG_EOI = byteArrayOf(0xFF.toByte(), 0xD9.toByte())
    private val PNG_SIGNATURE = byteArrayOf(
        0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
    )
    private val PNG_IEND = byteArrayOf(
        0x49, 0x45, 0x4E, 0x44, 0xAE.toByte(), 0x42, 0x60, 0x82.toByte()
    )
    private val JP2_SIGNATURE = byteArrayOf(
        0x00, 0x00, 0x00, 0x0C, 0x6A, 0x50, 0x20, 0x20,
        0x0D, 0x0A, 0x87.toByte(), 0x0A
    )
    private val J2K_SIGNATURE = byteArrayOf(0xFF.toByte(), 0x4F, 0xFF.toByte(), 0x51)
    private val BMP_SIGNATURE = byteArrayOf(0x42, 0x4D)
    private const val MIN_IMAGE = 128

    fun extract(file: ByteArray): PhotoImage? {
        val candidates = mutableListOf<ByteArray>()
        val nodes = runCatching { BerTlv.parse(file) }.getOrNull()
        if (nodes != null) {
            BerTlv.walk(nodes).forEach { node ->
                if ((node.tag == 0x5F2E || node.tag == 0x7F2E) && node.value.size > 256) {
                    candidates += node.value
                }
            }
        }
        candidates += file
        return candidates
            .flatMap(::collectImages)
            .maxByOrNull { it.bytes.size }
    }

    fun format(image: ByteArray): String = when {
        image.startsWith(JPEG_SOI) -> "JPEG"
        image.startsWith(PNG_SIGNATURE) -> "PNG"
        image.startsWith(JP2_SIGNATURE) || image.startsWith(J2K_SIGNATURE) -> "JPEG 2000"
        image.startsWith(BMP_SIGNATURE) -> "BMP"
        else -> "未知格式"
    }

    private fun collectImages(data: ByteArray): List<PhotoImage> {
        val out = mutableListOf<PhotoImage>()
        var index = 0
        while (index < data.size) {
            val image = imageAt(data, index)
            if (image == null) {
                index++
            } else {
                out += image.first
                index = maxOf(image.second, index + 1)
            }
        }
        return out
    }

    private fun imageAt(data: ByteArray, index: Int): Pair<PhotoImage, Int>? {
        if (data.startsWith(JPEG_SOI, index)) {
            val end = indexOf(data, JPEG_EOI, index + JPEG_SOI.size)
            if (end < 0 || end + JPEG_EOI.size - index < MIN_IMAGE) return null
            val imageEnd = end + JPEG_EOI.size
            return PhotoImage(data.copyOfRange(index, imageEnd), "JPEG") to imageEnd
        }
        if (data.startsWith(PNG_SIGNATURE, index)) {
            val end = indexOf(data, PNG_IEND, index + PNG_SIGNATURE.size)
            if (end < 0) return null
            val imageEnd = end + PNG_IEND.size
            return PhotoImage(data.copyOfRange(index, imageEnd), "PNG") to imageEnd
        }
        if (data.startsWith(JP2_SIGNATURE, index)) {
            val imageEnd = jp2End(data, index)
            if (imageEnd - index < MIN_IMAGE) return null
            return PhotoImage(data.copyOfRange(index, imageEnd), "JPEG 2000") to imageEnd
        }
        if (data.startsWith(J2K_SIGNATURE, index)) {
            val imageEnd = j2kEnd(data, index)
            if (imageEnd - index < MIN_IMAGE) return null
            return PhotoImage(data.copyOfRange(index, imageEnd), "JPEG 2000") to imageEnd
        }
        if (data.startsWith(BMP_SIGNATURE, index) && data.size >= index + 6) {
            val size = (data[index + 2].toInt() and 0xFF) or
                ((data[index + 3].toInt() and 0xFF) shl 8) or
                ((data[index + 4].toInt() and 0xFF) shl 16) or
                ((data[index + 5].toInt() and 0xFF) shl 24)
            if (size < MIN_IMAGE || index + size > data.size) return null
            val imageEnd = index + size
            return PhotoImage(data.copyOfRange(index, imageEnd), "BMP") to imageEnd
        }
        return null
    }

    // The JP2 container delimits every box, so trailing CBEFF padding can be
    // cut away by following the box lengths.
    private fun jp2End(data: ByteArray, start: Int): Int {
        var position = start + JP2_SIGNATURE.size
        var end = position
        while (position + 8 <= data.size) {
            val length = readInt32(data, position)
            val type = String(data, position + 4, 4, Charsets.US_ASCII)
            if (length == 0) return data.size
            if (length < 8 || length > data.size - position) return end
            position += length
            end = position
            if (type == "jp2c") return end
        }
        return end
    }

    // A raw codestream ends with the EOC marker, which byte stuffing keeps out
    // of the entropy-coded data.
    private fun j2kEnd(data: ByteArray, start: Int): Int {
        var index = data.size - JPEG_EOI.size
        while (index >= start + J2K_SIGNATURE.size) {
            if (data[index] == JPEG_EOI[0] && data[index + 1] == JPEG_EOI[1]) {
                return index + JPEG_EOI.size
            }
            index--
        }
        return data.size
    }

    private fun readInt32(data: ByteArray, offset: Int): Int =
        ((data[offset].toInt() and 0xFF) shl 24) or
            ((data[offset + 1].toInt() and 0xFF) shl 16) or
            ((data[offset + 2].toInt() and 0xFF) shl 8) or
            (data[offset + 3].toInt() and 0xFF)

    private fun ByteArray.startsWith(prefix: ByteArray, offset: Int = 0): Boolean {
        if (offset < 0 || offset + prefix.size > size) return false
        for (index in prefix.indices) {
            if (this[offset + index] != prefix[index]) return false
        }
        return true
    }

    private fun indexOf(data: ByteArray, needle: ByteArray, from: Int = 0): Int {
        if (needle.isEmpty() || data.size < needle.size) return -1
        for (index in from..data.size - needle.size) {
            var match = true
            for (offset in needle.indices) {
                if (data[index + offset] != needle[offset]) {
                    match = false
                    break
                }
            }
            if (match) return index
        }
        return -1
    }
}
