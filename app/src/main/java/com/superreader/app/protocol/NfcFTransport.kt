package com.superreader.app.protocol

import android.nfc.Tag
import android.nfc.tech.NfcF

interface FelicaTransport : CardTransport {
    fun idm(): ByteArray
}

class NfcFTransport(private val nfcF: NfcF) : FelicaTransport {
    override val uidHex: String? get() = nfcF.tag?.id?.let(Hex::string)
    override val tech: String get() = nfcF.tag?.techList
        ?.map { it.substringAfterLast('.') }?.joinToString(" / ").orEmpty()
    override val tag: Tag? get() = nfcF.tag
    override var timeoutMs: Int = 3000
        set(value) {
            field = value
            runCatching { nfcF.timeout = value.coerceIn(1, 10_000) }
        }
    override fun connect() {
        nfcF.connect()
        nfcF.timeout = timeoutMs.coerceIn(1, 10_000)
    }

    override fun close() {
        runCatching { nfcF.close() }
    }

    override fun transceive(command: ByteArray): ByteArray = nfcF.transceive(command)

    override fun idm(): ByteArray = nfcF.tag?.id ?: ByteArray(0)
}
