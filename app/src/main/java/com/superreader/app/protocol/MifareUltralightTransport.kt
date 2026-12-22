package com.superreader.app.protocol

import android.nfc.Tag
import android.nfc.tech.MifareUltralight

interface MifareUltralightTransport : CardTransport

class AndroidMifareUltralightTransport(
    private val mifare: MifareUltralight
) : MifareUltralightTransport {
    override val uidHex: String?
        get() = mifare.tag?.id?.let(Hex::string)

    override val tech: String
        get() = mifare.tag?.techList
            ?.map { it.substringAfterLast('.') }
            ?.joinToString(" / ")
            .orEmpty()

    override val tag: Tag? get() = mifare.tag

    override var timeoutMs: Int = 3000
        set(value) {
            field = value
            runCatching { mifare.timeout = value.coerceIn(1, 10_000) }
        }

    override fun connect() {
        mifare.connect()
        mifare.timeout = timeoutMs.coerceIn(1, 10_000)
    }

    override fun close() {
        runCatching { mifare.close() }
    }

    override fun transceive(command: ByteArray): ByteArray = mifare.transceive(command)
}
