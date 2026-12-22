package com.superreader.app.protocol

import com.superreader.app.model.ApduLogEntry

class FelicaChannel(
    private val transport: FelicaTransport,
    private val logs: MutableList<ApduLogEntry>? = null
) {
    var lastError: String? = null
        private set

    fun requestService(serviceCode: Int): Boolean {
        val idm = transport.idm()
        if (idm.size != 8) {
            lastError = "FeliCa IDm 长度异常"
            return false
        }
        val response = transmit(
            FelicaFrames.requestService(idm, serviceCode),
            "FeliCa Request Service ${String.format("%04X", serviceCode)}"
        ) ?: return false
        if (response.isEmpty() ||
            (response[0].toInt() and 0xFF) != FelicaFrames.RSP_REQUEST_SERVICE
        ) {
            lastError = "Request Service 响应异常"
            return false
        }
        val status = FelicaFrames.status(response)
        if (status != 0) {
            lastError = "Request Service 状态 ${String.format("%04X", status)}"
            return false
        }
        return true
    }

    fun readSystemCodes(): List<Int> {
        val idm = transport.idm()
        if (idm.size != 8) {
            lastError = "FeliCa IDm 长度异常"
            return emptyList()
        }
        val response = transmit(
            FelicaFrames.requestSystemCodes(idm),
            "FeliCa Request System Code"
        ) ?: return emptyList()
        if (response.isEmpty() ||
            (response[0].toInt() and 0xFF) != FelicaFrames.RSP_REQUEST_SYSTEM_CODE
        ) {
            lastError = "Request System Code 响应异常"
            return emptyList()
        }
        if (response.size < 10) {
            lastError = "Request System Code 响应过短"
            return emptyList()
        }
        val declared = response[9].toInt() and 0xFF
        val available = ((response.size - 10) / 2).coerceAtMost(declared)
        return (0 until available).map { index ->
            ((response[10 + index * 2].toInt() and 0xFF) shl 8) or
                (response[11 + index * 2].toInt() and 0xFF)
        }
    }

    fun readBlock(serviceCode: Int, block: Int): ByteArray? =
        readBlocks(serviceCode, intArrayOf(block))?.firstOrNull()

    fun readBlocks(serviceCode: Int, blocks: IntArray): List<ByteArray>? {
        val idm = transport.idm()
        if (idm.size != 8) {
            lastError = "FeliCa IDm 长度异常"
            return null
        }
        val response = transmit(
            FelicaFrames.readWithoutEncryption(idm, serviceCode, blocks),
            "FeliCa Read Without Encryption ${serviceCode.toString(16).uppercase()} #${blocks.first()}" +
                if (blocks.size > 1) " x${blocks.size}" else ""
        ) ?: return null
        if (response.isEmpty() ||
            (response[0].toInt() and 0xFF) != FelicaFrames.RSP_READ_WITHOUT_ENCRYPTION
        ) {
            lastError = "读块响应异常"
            return null
        }
        val status = FelicaFrames.status(response)
        if (status != 0) {
            lastError = "读块状态 ${String.format("%04X", status)}"
            return null
        }
        if (response.size < 12) {
            lastError = "读块响应过短"
            return null
        }
        val count = response[11].toInt() and 0xFF
        if (count < 1 || response.size < 12 + count * 16) {
            lastError = "读块数量异常"
            return null
        }
        return (0 until count).map { index ->
            response.copyOfRange(12 + index * 16, 12 + (index + 1) * 16)
        }
    }

    private fun transmit(command: ByteArray, note: String): ByteArray? {
        val started = System.nanoTime()
        val raw = try {
            transport.transceive(command)
        } catch (error: Throwable) {
            lastError = error.message ?: error.javaClass.simpleName
            logs?.add(
                ApduLogEntry(
                    command = Hex.string(command),
                    response = "通信中断: ${lastError}",
                    note = note,
                    elapsedMs = (System.nanoTime() - started) / 1_000_000
                )
            )
            return null
        }
        val response = FelicaFrames.stripLength(raw)
        logs?.add(
            ApduLogEntry(
                command = Hex.string(command),
                response = Hex.string(response),
                note = note,
                elapsedMs = (System.nanoTime() - started) / 1_000_000
            )
        )
        return response
    }
}
