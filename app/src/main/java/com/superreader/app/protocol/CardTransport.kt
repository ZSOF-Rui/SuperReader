package com.superreader.app.protocol

import android.nfc.Tag
import android.nfc.tech.IsoDep

interface CardTransport {
    val uidHex: String?
    val tech: String
    var timeoutMs: Int
    val tag: Tag? get() = null

    fun connect()
    fun close()
    fun transceive(command: ByteArray): ByteArray
}

class IsoDepTransport(private val isoDep: IsoDep) : CardTransport {
    override val uidHex: String?
        get() = isoDep.tag?.id?.let(Hex::string)

    override val tech: String
        get() = isoDep.tag?.techList
            ?.map { it.substringAfterLast('.') }
            ?.joinToString(" / ")
            .orEmpty()

    override val tag: Tag? get() = isoDep.tag

    override var timeoutMs: Int
        get() = isoDep.timeout
        set(value) {
            isoDep.timeout = value
        }

    override fun connect() {
        isoDep.connect()
        // ISO-DEP 的失败选择通常立即返回 SW；1.5 秒已足够覆盖常见卡片，缩短无响应时的等待。
        isoDep.timeout = 1500
    }

    override fun close() {
        isoDep.close()
    }

    override fun transceive(command: ByteArray): ByteArray = isoDep.transceive(command)
}
