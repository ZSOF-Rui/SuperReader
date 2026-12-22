package com.superreader.app.protocol

import com.superreader.app.model.CardProtocol
import com.superreader.app.model.TransactionDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TMoneyReaderTest {
    private val select = "00A4040007D410000003000100"
    private val balance = "904C000004"

    private fun purseInfo(): ByteArray {
        val data = ByteArray(39)
        data[0] = 0x00
        data[1] = 0x01
        data[2] = 0x01
        data[3] = 0x08
        Hex.bytes("1234567890123456").copyInto(data, 4)
        Hex.bytes("20240101").copyInto(data, 17)
        Hex.bytes("20341231").copyInto(data, 21)
        data[25] = 0x01
        return data
    }

    private fun fci(): ByteArray = byteArrayOf(0xB0.toByte(), 0x27) + purseInfo()

    private fun record(type: Int, balance: String, cost: String, terminal: String, time: String): ByteArray =
        byteArrayOf(type.toByte(), 0x00) +
            Hex.bytes(balance) +
            Hex.bytes("00000000") +
            Hex.bytes(cost) +
            Hex.bytes(terminal) +
            Hex.bytes("00000000") +
            Hex.bytes(time)

    @Test
    fun readsTMoneyThroughCardReader() {
        val transport = FakeCardTransport(
            responses = mapOf(
                select to fci(),
                balance to Hex.bytes("00001388"),
                "00B2012400" to record(
                    1, "00001388", "000004E2", "0000000000001234", "20261020123000"
                ),
                "00B2022400" to record(
                    2, "00003A98", "00002710", "0000000000005678", "20261021090000"
                )
            )
        )
        val report = CardReader(
            transport,
            Fixtures.database,
            clock = { 1_780_000_000_000L },
            experimental = true
        ).read()

        assertEquals("T-money", report.identity.title)
        assertEquals(listOf(CardProtocol.T_MONEY), report.identity.protocols)
        assertEquals("韩国", report.identity.country)
        assertEquals("首尔", report.identity.city)
        assertEquals("韩国智能卡株式会社（T-money）", report.identity.issuer)
        assertEquals("预付交通卡", report.identity.cardType)
        assertEquals("1234567890123456", report.identity.number)
        assertEquals("2024-01-01", report.identity.validFrom)
        assertEquals("2034-12-31", report.identity.validTo)

        assertEquals(1, report.wallets.size)
        assertEquals(500_000L, report.wallets.first().balanceCents)
        assertEquals("KRW", report.wallets.first().currency)

        assertEquals(2, report.transactions.size)
        val spend = report.transactions.first { it.direction == TransactionDirection.SPEND }
        assertEquals("2026-10-20", spend.date)
        assertEquals("12:30:00", spend.time)
        assertEquals("T-money 消费", spend.title)
        assertEquals(125_000L, spend.amountCents)
        assertEquals(500_000L, spend.balanceAfterCents)
        assertTrue(spend.subtitle.orEmpty().contains("终端 0000001234"))

        val topUp = report.transactions.first { it.direction == TransactionDirection.TOP_UP }
        assertEquals("2026-10-21", topUp.date)
        assertEquals("09:00:00", topUp.time)
        assertEquals("T-money 充值", topUp.title)
        assertEquals(1_000_000L, topUp.amountCents)
        assertEquals(1_500_000L, topUp.balanceAfterCents)

        assertTrue(report.rawFiles.any { it.note == "T-money 余额" })
        assertTrue(report.rawFiles.any { it.note == "Purse Info (B0)" })
        assertTrue(report.applications.any { it.protocol == CardProtocol.T_MONEY })
        assertTrue(report.warnings.any { it.contains("T-money 仅读取余额与交易文件") })
        assertFalse(transport.commands.any { it.startsWith("00A40000024000") })
    }

    @Test
    fun formatsWonWithoutDecimals() {
        assertEquals("₩1,234", Hex.money(123_400L, "KRW"))
        assertEquals("₩5,000", Hex.money(500_000L, "KRW"))
    }

    @Test
    fun walletBalanceDisplaysWonAsInteger() {
        val transport = FakeCardTransport(
            responses = mapOf(select to fci(), balance to Hex.bytes("000004D2"))
        )
        val report = CardReader(
            transport,
            Fixtures.database,
            clock = { 1_780_000_000_000L },
            experimental = true
        ).read()

        val wallet = report.wallets.single()
        assertEquals("KRW", wallet.currency)
        assertEquals(123_400L, wallet.balanceCents)
        assertEquals("₩1,234", Hex.money(wallet.balanceCents, wallet.currency))
    }

    @Test
    fun tMoneyClaimStopsFallbackToEzLink() {
        val transport = FakeCardTransport(
            responses = mapOf(select to fci(), balance to ByteArray(0))
        )
        val report = CardReader(
            transport,
            Fixtures.database,
            clock = { 1_780_000_000_000L },
            experimental = true
        ).read()

        assertTrue(report.warnings.any { it.contains("T-money 余额查询失败") })
        assertFalse(transport.commands.any { it.startsWith("00A40000024000") })
    }

    @Test
    fun ignoresRecordsWithInvalidType() {
        val data = record(3, "00001388", "000004E2", "0000000000001234", "20261020123000")
        assertEquals(null, TMoneyReader.parseRecord(data, 1))
    }
}
