package com.superreader.app.protocol

import com.superreader.app.model.ApduLogEntry
import java.io.IOException

class CardGoneException(message: String, cause: Throwable? = null) : IOException(message, cause)

data class ApduResponse(
    val data: ByteArray,
    val sw: Int
) {
    val ok: Boolean get() = sw == 0x9000
    val status: String get() = String.format("%04X", sw)
    val dataHex: String get() = Hex.string(data)
}

class ApduChannel(
    private val transport: CardTransport,
    private val maxLogs: Int = 240
) {
    val logs = mutableListOf<ApduLogEntry>()
    var fatalError: Throwable? = null
        private set
    private var deadlineNanos: Long = Long.MAX_VALUE

    val uidHex: String? get() = transport.uidHex
    val tech: String get() = transport.tech
    val tag: android.nfc.Tag? get() = transport.tag

    fun connect() {
        transport.connect()
    }

    fun close() {
        runCatching { transport.close() }
    }

    fun setBudget(milliseconds: Long) {
        deadlineNanos = System.nanoTime() + milliseconds * 1_000_000
    }

    fun remainingMs(): Long =
        if (deadlineNanos == Long.MAX_VALUE) Long.MAX_VALUE
        else ((deadlineNanos - System.nanoTime()) / 1_000_000).coerceAtLeast(0)

    fun setTimeout(milliseconds: Int) {
        runCatching { transport.timeoutMs = milliseconds }
    }

    fun transceive(command: ByteArray, note: String? = null): ApduResponse {
        fatalError?.let { throw CardGoneException("卡片连接已中断", it) }
        if (remainingMs() <= 0) throw CardGoneException("读卡超时")

        var current = command
        var collected = ByteArray(0)
        var finalSw = 0
        var retriedLe = false
        var getResponseCount = 0

        while (true) {
            val raw = rawTransceive(current, note, getResponseCount > 0)
            if (raw.size < 2) {
                finalSw = 0x6F00
                break
            }
            finalSw = ((raw[raw.size - 2].toInt() and 0xFF) shl 8) or (raw[raw.size - 1].toInt() and 0xFF)
            val body = raw.copyOfRange(0, raw.size - 2)
            collected += body

            val sw1 = finalSw ushr 8
            val sw2 = finalSw and 0xFF
            when {
                sw1 == 0x6C && !retriedLe && current.isNotEmpty() -> {
                    retriedLe = true
                    collected = collected.copyOfRange(0, collected.size - body.size)
                    current = current.copyOf()
                    current[current.lastIndex] = sw2.toByte()
                }
                sw1 == 0x61 && getResponseCount < 8 -> {
                    getResponseCount++
                    current = byteArrayOf(0x00, 0xC0.toByte(), 0x00, 0x00, sw2.toByte())
                }
                else -> break
            }
        }

        if (logs.size < maxLogs) {
            logs += ApduLogEntry(
                command = Hex.string(command),
                response = Hex.string(collected) + String.format("%04X", finalSw),
                note = note
            )
        }
        return ApduResponse(collected, finalSw)
    }

    // eMRTD secure messaging binds every response to a send-sequence counter, so
    // transparent 6C/61 retries would desynchronize the MAC chain.
    fun transceiveRaw(command: ByteArray, note: String? = null): ApduResponse {
        fatalError?.let { throw CardGoneException("卡片连接已中断", it) }
        if (remainingMs() <= 0) throw CardGoneException("读卡超时")
        val raw = rawTransceive(command, note, false)
        if (raw.size < 2) throw CardGoneException("卡片响应不完整")
        val sw = ((raw[raw.size - 2].toInt() and 0xFF) shl 8) or (raw[raw.size - 1].toInt() and 0xFF)
        val body = raw.copyOfRange(0, raw.size - 2)
        if (logs.size < maxLogs) {
            logs += ApduLogEntry(
                command = Hex.string(command),
                response = Hex.string(body) + String.format("%04X", sw),
                note = note
            )
        }
        return ApduResponse(body, sw)
    }

    private fun rawTransceive(command: ByteArray, note: String?, getResponse: Boolean): ByteArray {
        if (System.nanoTime() > deadlineNanos) throw CardGoneException("读卡超时")
        return try {
            transport.transceive(command)
        } catch (error: Throwable) {
            fatalError = error
            if (logs.size < maxLogs) {
                logs += ApduLogEntry(
                    command = Hex.string(command),
                    response = "通信中断: ${error.message ?: error.javaClass.simpleName}",
                    note = if (getResponse) "GET RESPONSE" else note
                )
            }
            throw CardGoneException(error.message ?: "卡片已离开感应区", error)
        }
    }

    fun selectAid(aidHex: String, note: String? = "选择应用 $aidHex"): ApduResponse {
        val aid = Hex.bytes(aidHex)
        require(aid.size <= 16) { "AID 过长" }
        val command = byteArrayOf(
            0x00, 0xA4.toByte(), 0x04, 0x00, aid.size.toByte()
        ) + aid + byteArrayOf(0x00)
        return transceive(command, note)
    }

    // 地方标准卡按 DF 名称选择，命令不带 Le 字节（读卡识途同样构造）。
    fun selectDfName(nameHex: String, note: String? = null): ApduResponse {
        val name = Hex.bytes(nameHex)
        require(name.size <= 16) { "DF 名称过长" }
        var command = byteArrayOf(0x00, 0xA4.toByte(), 0x04, 0x00, name.size.toByte()) + name
        var response = transceiveRaw(command, note ?: "选择文件 $nameHex")
        if ((response.sw ushr 8) == 0x6C) {
            command += byteArrayOf((response.sw and 0xFF).toByte())
            response = transceiveRaw(command, note)
        }
        var data = response.data
        var sw = response.sw
        var guard = 0
        while ((sw ushr 8) == 0x61 && guard < 8) {
            guard++
            val next = transceiveRaw(
                byteArrayOf(0x00, 0xC0.toByte(), 0x00, 0x00, (sw and 0xFF).toByte()),
                "GET RESPONSE"
            )
            data += next.data
            sw = next.sw
        }
        return ApduResponse(data, sw)
    }

    fun selectFile(fileId: String): ApduResponse {
        val id = Hex.bytes(fileId)
        val command = byteArrayOf(0x00, 0xA4.toByte(), 0x00, 0x00, id.size.toByte()) + id + byteArrayOf(0x00)
        return transceive(command, "选择文件 $fileId")
    }

    fun readBinary(sfi: Int, offset: Int = 0, le: Int = 0, note: String? = null): ApduResponse {
        val p1 = 0x80 or (sfi and 0x1F)
        val command = byteArrayOf(
            0x00, 0xB0.toByte(), p1.toByte(), offset.toByte(), le.toByte()
        )
        return transceive(command, note ?: "读二进制文件 SFI 0x${sfi.toString(16).uppercase()}")
    }

    fun readRecord(sfi: Int, record: Int, le: Int = 0, note: String? = null): ApduResponse {
        val p2 = ((sfi and 0x1F) shl 3) or 0x04
        val command = byteArrayOf(
            0x00, 0xB2.toByte(), record.toByte(), p2.toByte(), le.toByte()
        )
        return transceive(command, note ?: "读记录 SFI 0x${sfi.toString(16).uppercase()} #$record")
    }

    fun getData(tag: Int, note: String? = null): ApduResponse {
        val command = byteArrayOf(
            0x80.toByte(), 0xCA.toByte(), (tag ushr 8).toByte(), tag.toByte(), 0x00
        )
        return transceive(command, note ?: "取数据 ${BerTlv.tagString(tag)}")
    }

    fun electronicWalletBalance(note: String? = null, usage: Int = 2): ApduResponse {
        val command = byteArrayOf(0x80.toByte(), 0x5C, 0x00, (usage and 0x03).toByte(), 0x04)
        return transceive(command, note ?: "查询电子钱包余额")
    }

    fun getProcessingOptions(data: ByteArray, note: String? = null): ApduResponse {
        val command = byteArrayOf(0x80.toByte(), 0xA8.toByte(), 0x00, 0x00, data.size.toByte()) + data + byteArrayOf(0x00)
        return transceive(command, note ?: "GPO")
    }
}
