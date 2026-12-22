package com.superreader.app.protocol

object FelicaFrames {
    const val CMD_POLLING = 0x00
    const val CMD_REQUEST_SERVICE = 0x02
    const val CMD_READ_WITHOUT_ENCRYPTION = 0x06
    const val CMD_REQUEST_SYSTEM_CODE = 0x0C
    const val RSP_REQUEST_SERVICE = 0x03
    const val RSP_READ_WITHOUT_ENCRYPTION = 0x07
    const val RSP_REQUEST_SYSTEM_CODE = 0x0D

    fun polling(systemCode: Int): ByteArray = frame(
        CMD_POLLING,
        byteArrayOf(systemCode.lowByte(), systemCode.highByte(), 0x01, 0x00)
    )

    fun requestSystemCodes(idm: ByteArray): ByteArray {
        require(idm.size == 8) { "FeliCa IDm 必须是 8 字节" }
        return frame(CMD_REQUEST_SYSTEM_CODE, idm)
    }

    fun requestService(idm: ByteArray, serviceCode: Int): ByteArray {
        require(idm.size == 8) { "FeliCa IDm 必须是 8 字节" }
        return frame(
            CMD_REQUEST_SERVICE,
            idm + byteArrayOf(0x01, serviceCode.lowByte(), serviceCode.highByte())
        )
    }

    fun readWithoutEncryption(idm: ByteArray, serviceCode: Int, block: Int): ByteArray =
        readWithoutEncryption(idm, serviceCode, intArrayOf(block))

    fun readWithoutEncryption(idm: ByteArray, serviceCode: Int, blocks: IntArray): ByteArray {
        require(idm.size == 8) { "FeliCa IDm 必须是 8 字节" }
        require(blocks.isNotEmpty()) { "至少读取一个块" }
        require(blocks.size <= 0xFF) { "块数量过多" }
        require(blocks.all { it in 0..0xFF }) { "块号必须在 0..255" }
        val body = ByteArray(12 + blocks.size * 2)
        idm.copyInto(body, 0)
        body[8] = 0x01
        body[9] = serviceCode.lowByte()
        body[10] = serviceCode.highByte()
        body[11] = blocks.size.toByte()
        blocks.forEachIndexed { index, block ->
            body[12 + index * 2] = 0x80.toByte()
            body[13 + index * 2] = block.toByte()
        }
        return frame(CMD_READ_WITHOUT_ENCRYPTION, body)
    }

    fun stripLength(raw: ByteArray): ByteArray =
        if (raw.size > 1 && (raw[0].toInt() and 0xFF) == raw.size) {
            raw.copyOfRange(1, raw.size)
        } else {
            raw
        }

    fun status(response: ByteArray): Int {
        if (response.size < 11) return -1
        return (response[9].toInt() and 0xFF) or ((response[10].toInt() and 0xFF) shl 8)
    }

    private fun frame(command: Int, body: ByteArray): ByteArray {
        val out = ByteArray(body.size + 2)
        out[0] = (out.size and 0xFF).toByte()
        out[1] = command.toByte()
        body.copyInto(out, 2)
        return out
    }

    private fun Int.lowByte(): Byte = (this and 0xFF).toByte()

    private fun Int.highByte(): Byte = ((this shr 8) and 0xFF).toByte()
}
