package com.superreader.app.protocol

import java.io.IOException

class FakeCardTransport(
    override val uidHex: String? = "04A1B2C3D4E5F6",
    override val tech: String = "IsoDep / NfcA",
    private val responses: Map<String, ByteArray> = emptyMap(),
    private val channelResponses: Map<String, Map<String, ByteArray>> = emptyMap(),
    private val rawResponses: Map<String, ByteArray> = emptyMap()
) : CardTransport {
    override var timeoutMs: Int = 3000
    val commands = mutableListOf<String>()
    var loseTagAfter: Int? = null
    var loseTagOn: String? = null
    private var connected = false
    private var activeChannel: String? = null

    override fun connect() {
        connected = true
    }

    override fun close() {
        connected = false
    }

    override fun transceive(command: ByteArray): ByteArray {
        check(connected) { "transport is not connected" }
        val hex = Hex.string(command)
        commands += hex
        if (hex == loseTagOn || loseTagAfter?.let { commands.size > it } == true) {
            throw IOException("Tag was lost")
        }
        if (hex.startsWith("00A40400")) {
            channelResponses.entries
                .firstOrNull { (_, table) -> table.containsKey(hex) }
                ?.let { activeChannel = it.key }
        }
        val channelTable = activeChannel?.let(channelResponses::get)
        val response = channelTable?.get(hex) ?: responses[hex]
        rawResponses[hex]?.let { return it.copyOf() }
        return response?.copyOf()?.plus(byteArrayOf(0x90.toByte(), 0x00))
            ?: byteArrayOf(0x6A, 0x82.toByte())
    }
}
