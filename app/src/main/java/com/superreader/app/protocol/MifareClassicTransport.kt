package com.superreader.app.protocol

import android.nfc.Tag
import android.nfc.tech.MifareClassic
import android.nfc.tech.NfcA
import java.io.IOException

interface MifareBlockTransport : CardTransport {
    val sectorCount: Int
    val typeLabel: String
    val sak: Int? get() = null
    val atqa: Int? get() = null
    fun authenticateSector(sector: Int, key: ByteArray, keyA: Boolean = true): Boolean
    fun readBlock(block: Int): ByteArray

    // 只有实验室版会调用；正式、预览与开发版的读取器不会走到这里。
    fun writeBlock(block: Int, data: ByteArray) {
        throw UnsupportedOperationException("该传输不支持写入")
    }
}

class MifareClassicTransport(private val mifare: MifareClassic) : MifareBlockTransport {
    override val uidHex: String? get() = mifare.tag?.id?.let(Hex::string)
    override val tech: String get() = mifare.tag?.techList
        ?.map { it.substringAfterLast('.') }?.joinToString(" / ").orEmpty()
    override val tag: Tag? get() = mifare.tag
    override var timeoutMs: Int = 3000
        set(value) {
            field = value
            runCatching { mifare.timeout = value.coerceIn(1, 10_000) }
        }

    override val sectorCount: Int get() = mifare.sectorCount

    override val sak: Int?
        get() = runCatching { tag?.let { NfcA.get(it) }?.sak?.toInt()?.and(0xFF) }.getOrNull()

    override val atqa: Int?
        get() = runCatching {
            val value = tag?.let { NfcA.get(it) }?.atqa
            if (value == null || value.size < 2) {
                null
            } else {
                (value[0].toInt() and 0xFF) or ((value[1].toInt() and 0xFF) shl 8)
            }
        }.getOrNull()

    override val typeLabel: String
        get() = when (mifare.type) {
            MifareClassic.TYPE_CLASSIC -> "MIFARE Classic"
            MifareClassic.TYPE_PLUS -> "MIFARE Plus"
            MifareClassic.TYPE_PRO -> "MIFARE Pro"
            else -> "MIFARE"
        }

    override fun connect() {
        mifare.connect()
        mifare.timeout = timeoutMs.coerceIn(1, 10_000)
    }

    override fun close() {
        runCatching { mifare.close() }
    }

    override fun transceive(command: ByteArray): ByteArray = mifare.transceive(command)

    override fun authenticateSector(sector: Int, key: ByteArray, keyA: Boolean): Boolean =
        runCatching {
            if (keyA) {
                mifare.authenticateSectorWithKeyA(sector, key)
            } else {
                mifare.authenticateSectorWithKeyB(sector, key)
            }
        }.getOrDefault(false)

    override fun readBlock(block: Int): ByteArray {
        val data = mifare.readBlock(block)
        if (data.size == 2 &&
            (data[0].toInt() and 0xFF) == 0x10 &&
            (data[1].toInt() and 0xFF) == 0xB2
        ) {
            throw IOException("MIFARE 读取失败：NFC 控制器返回 10 B2（RF 超时/命令不支持）")
        }
        if (data.size != MifareClassic.BLOCK_SIZE) {
            throw IOException("MIFARE 块长度异常：${data.size} 字节")
        }
        return data
    }

    override fun writeBlock(block: Int, data: ByteArray) {
        require(data.size == MifareClassic.BLOCK_SIZE) { "MIFARE 块必须为 16 字节" }
        mifare.writeBlock(block, data)
    }
}
