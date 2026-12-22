package com.superreader.app.protocol

import com.superreader.app.model.CardProtocol
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class OctopusReaderTest {
    private val idm = Hex.bytes("0123456789ABCDEF")
    private val scanTime = 1_780_000_000_000L

    @Test
    fun systemCodeIsOctopus8008() {
        assertEquals(0x8008, OctopusReader.SYSTEM_CODE)
        assertEquals("8008", OctopusReader.SYSTEM_CODE_HEX)
    }

    @Test
    fun balanceUsesNewOffsetAtOrAbove500() {
        val exact = Hex.bytes("000001F4") + ByteArray(12)
        val zero = OctopusReader.decodeBalance(exact)!!
        assertEquals(0L, zero.cents)
        assertEquals(500, zero.offset)
        assertFalse(zero.legacyFallback)

        val balance512 = Hex.bytes("00000200") + ByteArray(12)
        val normal = OctopusReader.decodeBalance(balance512)!!
        assertEquals(120L, normal.cents)
        assertEquals(500, normal.offset)
        assertFalse(normal.legacyFallback)
    }

    @Test
    fun balanceFallsBackToLegacyOffsetBelow500() {
        val block400 = Hex.bytes("00000190") + ByteArray(12)
        val fallback = OctopusReader.decodeBalance(block400)!!
        assertEquals(500L, fallback.cents)
        assertEquals(350, fallback.offset)
        assertTrue(fallback.legacyFallback)

        val block350 = Hex.bytes("0000015E") + ByteArray(12)
        val zero = OctopusReader.decodeBalance(block350)!!
        assertEquals(0L, zero.cents)
        assertTrue(zero.legacyFallback)

        val block349 = Hex.bytes("0000015D") + ByteArray(12)
        assertNull(OctopusReader.decodeBalance(block349))
    }

    @Test
    fun rejectsShortOrImplausibleBlocks() {
        assertNull(OctopusReader.decodeBalance(ByteArray(3)))
        val huge = Hex.bytes("00186A01") + ByteArray(12)
        assertNull(OctopusReader.decodeBalance(huge))
    }

    @Test
    fun legacyFallbackWorksAtCurrentScanTime() {
        val block = Hex.bytes("00000168") + ByteArray(12)
        val transport = FakeFelica(block)
        val report = CardReader(
            transport,
            Fixtures.database,
            clock = { scanTime },
            experimental = true
        ).read()

        assertEquals(1, report.wallets.size)
        assertEquals(100L, report.wallets.first().balanceCents)
        assertEquals("HKD", report.wallets.first().currency)
        assertTrue(report.warnings.any { it.contains("旧版 HK$3.50 回退") })
        assertEquals(
            "HK$3.50（旧版回退）",
            report.identity.fields.first { it.label == "余额偏移" }.value
        )
        assertEquals(
            "raw < 500，按旧版 350 解析；新版会解释为负余额",
            report.identity.fields.first { it.label == "偏移说明" }.value
        )
        assertTrue(report.identity.note?.contains("可能低 HK$15.00") == true)
        assertTrue(report.wallets.first().note?.contains("旧版 350") == true)
        assertTrue(transport.commands.first().startsWith("0D02"))
        assertTrue(transport.commands[1].startsWith("1006"))
    }

    @Test
    fun readsOctopusThroughCardReader() {
        val block = Hex.bytes("000001F6") + ByteArray(12)
        val transport = FakeFelica(block)
        val report = CardReader(
            transport,
            Fixtures.database,
            clock = { scanTime },
            experimental = true
        ).read()

        assertEquals("八达通", report.identity.title)
        assertEquals(listOf(CardProtocol.OCTOPUS), report.identity.protocols)
        assertEquals("0123456789ABCDEF", report.identity.number)
        assertEquals(1, report.wallets.size)
        assertEquals(20L, report.wallets.first().balanceCents)
        assertEquals("HKD", report.wallets.first().currency)
        assertEquals(CardProtocol.OCTOPUS, report.wallets.first().protocol)
        assertEquals(
            "HK$5.00（新版默认）",
            report.identity.fields.first { it.label == "余额偏移" }.value
        )
        assertEquals(
            "默认按新版 500；2017 前旧卡若未更新，可能低 HK$15.00",
            report.identity.fields.first { it.label == "偏移说明" }.value
        )
        assertTrue(report.identity.note?.contains("可能低 HK$15.00") == true)
        assertTrue(report.wallets.first().note?.contains("新版 500") == true)
        assertFalse(report.warnings.any { it.contains("回退解析") })
        assertEquals(1, report.applications.size)
        assertTrue(report.logs.size >= 2)
        assertTrue(report.warnings.any { it.contains("交易记录为加密专用服务") })
        assertTrue(transport.commands.first().startsWith("0D02"))
        assertTrue(transport.commands[1].startsWith("1006"))
    }

    private class FakeFelica(private val block: ByteArray) : FelicaTransport {
        override val uidHex: String = "0123456789ABCDEF"
        override val tech: String = "NfcF"
        override var timeoutMs: Int = 3000
        val commands = mutableListOf<String>()
        private var connected = false

        override fun connect() {
            connected = true
        }

        override fun close() {
            connected = false
        }

        override fun idm(): ByteArray = Hex.bytes(uidHex)

        override fun transceive(command: ByteArray): ByteArray {
            check(connected) { "transport is not connected" }
            val hex = Hex.string(command)
            commands += hex
            return when {
                hex.startsWith("0C02") -> frame(
                    FelicaFrames.RSP_REQUEST_SERVICE,
                    byteArrayOf(0x00, 0x00, 0x01, 0x17, 0x01)
                )
                hex.startsWith("1006") -> frame(
                    FelicaFrames.RSP_READ_WITHOUT_ENCRYPTION,
                    byteArrayOf(0x00, 0x00, 0x01) + block
                )
                else -> throw IOException("unexpected command $hex")
            }
        }

        private fun frame(command: Int, body: ByteArray): ByteArray =
            byteArrayOf((body.size + 10).toByte(), command.toByte()) + idm() + body
    }
}
