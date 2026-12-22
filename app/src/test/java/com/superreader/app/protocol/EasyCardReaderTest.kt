package com.superreader.app.protocol

import com.superreader.app.model.CardCategory
import com.superreader.app.model.CardProtocol
import com.superreader.app.model.TransactionDirection
import com.superreader.app.model.TransactionMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class EasyCardReaderTest {
    private val blocks = mapOf(
        1 to Hex.bytes("0E140001070208030904081000000000"),
        8 to Hex.bytes("F50000000AFFFFFFF500000000FF00FF"),
        10 to Hex.bytes("A0BD8BF351306400F500E12E46C03100"),
        13 to Hex.bytes("610FCD6E52110F004A001232A4331200"),
        16 to Hex.bytes("6110CC6E520000004A001233AABBCC00"),
        17 to Hex.bytes("6100CA6E52000A004A00120511223300")
    )

    @Test
    fun readsEasyCardThroughCardReader() {
        val report = CardReader(
            FakeMifare(blocks),
            Fixtures.database,
            clock = { 1_780_000_000_000L },
            experimental = true
        ).read()

        assertEquals("悠游卡", report.identity.title)
        assertEquals(listOf(CardProtocol.EASYCARD), report.identity.protocols)
        assertEquals("DEADBEEF", report.identity.number)
        assertEquals(1, report.wallets.size)
        assertEquals(24_500L, report.wallets.first().balanceCents)
        assertEquals("TWD", report.wallets.first().currency)
        assertEquals("NT$245.00", Hex.money(report.wallets.first().balanceCents, "TWD"))
        assertEquals(4, report.transactions.size)

        val latest = report.transactions.first()
        assertEquals("2013-10-29", latest.date)
        assertEquals("04:46:07", latest.time)
        assertEquals(1_500L, latest.amountCents)
        assertEquals(TransactionDirection.SPEND, latest.direction)
        assertEquals(TransactionMode.METRO, latest.mode)

        val entry = report.transactions.first { it.time == "04:41:52" }
        assertEquals(TransactionDirection.ENTRY, entry.direction)
        assertEquals(0L, entry.amountCents)

        val bus = report.transactions.first { it.time == "04:33:04" }
        assertEquals(TransactionMode.BUS, bus.mode)
        assertEquals(1_000L, bus.amountCents)

        val topUp = report.transactions.first { it.time == "16:58:37" }
        assertEquals(TransactionDirection.TOP_UP, topUp.direction)
        assertEquals(10_000L, topUp.amountCents)
        assertTrue(report.warnings.any { it.contains("默认密钥") })
    }

    @Test
    fun rejectsNonEasyCardMagic() {
        val report = CardReader(
            FakeMifare(blocks + (1 to ByteArray(16))),
            Fixtures.database,
            clock = { 1_780_000_000_000L },
            experimental = true
        ).read()

        assertEquals(CardCategory.SOURCE, report.identity.category)
        assertEquals("门禁 / 校园 / 会员卡", report.identity.title)
        assertTrue(report.identity.protocols.isEmpty())
        assertTrue(report.wallets.isEmpty())
        assertTrue(report.warnings.any { it.contains("不是悠游卡") })
        assertTrue(report.warnings.any { it.contains("仅显示 UID / NDEF") })
    }

    @Test
    fun reportsAuthenticationFailureWithoutCrackingKeys() {
        val report = CardReader(
            FakeMifare(blocks, allowedSectors = setOf(1, 2, 3, 4, 5)),
            Fixtures.database,
            clock = { 1_780_000_000_000L },
            experimental = true
        ).read()

        assertEquals(CardCategory.SOURCE, report.identity.category)
        assertTrue(report.identity.protocols.isEmpty())
        assertTrue(
            report.warnings.any {
                it.contains("无法用公开/出厂默认密钥读取") && it.contains("破解")
            }
        )
    }

    @Test
    fun readsEasyCardWhenPublicMadKeyBOpensDataBlocks() {
        val report = CardReader(
            KeyBOnlyMifare(blocks),
            Fixtures.database,
            clock = { 1_780_000_000_000L },
            experimental = true
        ).read()

        assertEquals("悠游卡", report.identity.title)
        assertEquals(listOf(CardProtocol.EASYCARD), report.identity.protocols)
        assertEquals(24_500L, report.wallets.single().balanceCents)
        assertEquals(4, report.transactions.size)
    }

    private class FakeMifare(
        private val blocks: Map<Int, ByteArray>,
        private val allowedSectors: Set<Int> = (0..15).toSet()
    ) : MifareBlockTransport {
        override val uidHex: String = "DEADBEEF"
        override val tech: String = "MifareClassic / NfcA"
        override var timeoutMs: Int = 3000
        override val sectorCount: Int = 16
        override val typeLabel: String = "MIFARE Classic 1K"
        private var connected = false

        override fun connect() {
            connected = true
        }

        override fun close() {
            connected = false
        }

        override fun transceive(command: ByteArray): ByteArray {
            check(connected) { "transport is not connected" }
            throw IOException("raw MIFARE commands are not used")
        }

        override fun authenticateSector(sector: Int, key: ByteArray, keyA: Boolean): Boolean =
            sector in allowedSectors

        override fun readBlock(block: Int): ByteArray = blocks[block] ?: ByteArray(16)
    }

    private class KeyBOnlyMifare(
        private val blocks: Map<Int, ByteArray>
    ) : MifareBlockTransport {
        override val uidHex: String = "DEADBEEF"
        override val tech: String = "IsoDep / NfcA / MifareClassic"
        override var timeoutMs: Int = 3000
        override val sectorCount: Int = 16
        override val typeLabel: String = "MIFARE Classic"
        private var connected = false
        private var openedWithKeyB = false

        override fun connect() {
            connected = true
        }

        override fun close() {
            connected = false
        }

        override fun transceive(command: ByteArray): ByteArray {
            check(connected) { "transport is not connected" }
            throw IOException("raw MIFARE commands are not used")
        }

        override fun authenticateSector(sector: Int, key: ByteArray, keyA: Boolean): Boolean {
            val madA = key.contentEquals(Hex.bytes("A0A1A2A3A4A5"))
            val madB = key.contentEquals(Hex.bytes("89ECA97F8C2A"))
            openedWithKeyB = !keyA && madB && sector in setOf(0, 2, 3, 4, 5)
            // Key A 可以认证通过，但访问位只允许 Key B 读取数据块。
            return openedWithKeyB || (keyA && madA && sector in setOf(0, 2, 3, 4, 5))
        }

        override fun readBlock(block: Int): ByteArray {
            if (!openedWithKeyB) throw IOException("访问位拒绝 Key A 读取")
            return blocks[block] ?: throw IOException("block $block unavailable")
        }
    }
}
