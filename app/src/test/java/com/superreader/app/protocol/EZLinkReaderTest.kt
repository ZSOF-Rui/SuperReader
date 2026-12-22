package com.superreader.app.protocol

import com.superreader.app.model.CardProtocol
import com.superreader.app.model.TransactionDirection
import com.superreader.app.model.TransactionMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EZLinkReaderTest {
    private val selectFile = "00A4000002400000"
    private val purseCommand = "9032030000"
    private val historyFirst = "90320300010000"
    private val historySecond = "90320300010300"

    private val mrt = Hex.bytes("30FFFF6A3BD136084142432D44454620")
    private val bus = Hex.bytes("31FFFFA43BD1BBA05356433139372020")
    private val topUp = Hex.bytes("750013883BD28E904E4F4E4520202020")

    private fun purse(can: String = "1001234567890123"): ByteArray {
        val data = ByteArray(63)
        data[0] = 0x02
        data[1] = 0x01
        data[2] = 0x00
        data[3] = 0x0B
        data[4] = 0xB8.toByte()
        Hex.bytes(can).copyInto(data, 8)
        Hex.bytes("0000000012345678").copyInto(data, 16)
        data[24] = 0x33
        data[25] = 0x5C
        data[26] = 0x29
        data[27] = 0x60
        data[40] = 0x03
        mrt.copyInto(data, 46)
        return data
    }

    @Test
    fun readsEzLinkPurseAndHistory() {
        val transport = FakeCardTransport(
            responses = mapOf(
                selectFile to ByteArray(0),
                purseCommand to purse(),
                historyFirst to mrt + bus + topUp,
                historySecond to topUp
            )
        )
        val report = CardReader(
            transport,
            Fixtures.database,
            clock = { 1_780_000_000_000L },
            experimental = true
        ).read()

        assertEquals("EZ-Link", report.identity.title)
        assertEquals(listOf(CardProtocol.EZLINK), report.identity.protocols)
        assertEquals("1001234567890123", report.identity.number)
        assertEquals("EZ-Link 易通卡", report.identity.issuer)
        assertEquals("新加坡", report.identity.city)
        assertEquals("新加坡", report.identity.country)
        assertEquals("2024-01-01", report.identity.validFrom)
        assertEquals("2030-12-31", report.identity.validTo)
        assertEquals("CEPAS 储值卡 · 电子钱包", report.identity.cardType)

        assertEquals(1, report.wallets.size)
        assertEquals(3_000L, report.wallets.first().balanceCents)
        assertEquals("SGD", report.wallets.first().currency)
        assertEquals("S$30.00", Hex.money(report.wallets.first().balanceCents, "SGD"))

        assertEquals(3, report.transactions.size)
        val top = report.transactions.first()
        assertEquals("EZ-Link 充值", top.title)
        assertEquals("2026-10-21", top.date)
        assertEquals("09:00:00", top.time)
        assertEquals(5_000L, top.amountCents)
        assertEquals(TransactionDirection.TOP_UP, top.direction)
        assertEquals(TransactionMode.TOP_UP, top.mode)

        val busTrip = report.transactions.first { it.title == "新加坡巴士" }
        assertEquals("2026-10-20", busTrip.date)
        assertEquals("18:00:00", busTrip.time)
        assertEquals(92L, busTrip.amountCents)
        assertEquals(TransactionDirection.SPEND, busTrip.direction)
        assertEquals(TransactionMode.BUS, busTrip.mode)
        assertEquals("新加坡 · 巴士线路 197", busTrip.subtitle)

        val mrtTrip = report.transactions.first { it.title == "新加坡地铁" }
        assertEquals("2026-10-20", mrtTrip.date)
        assertEquals("08:30:00", mrtTrip.time)
        assertEquals(150L, mrtTrip.amountCents)
        assertEquals(TransactionMode.METRO, mrtTrip.mode)
        assertEquals("新加坡 · ABC → DEF", mrtTrip.subtitle)

        assertTrue(report.rawFiles.any { it.note == "CEPAS 钱包 3" })
        assertTrue(report.rawFiles.count { it.note == "CEPAS 交易记录" } == 3)
        assertTrue(report.rawFiles.any { it.note == "CEPAS 最近一笔交易" })
        assertTrue(report.applications.any { it.protocol == CardProtocol.EZLINK })
        assertTrue(report.warnings.any { it.contains("EZ-Link / NETS FlashPay 仅读取钱包") })
        assertTrue(transport.commands.contains(purseCommand))
        assertTrue(transport.commands.contains(historyFirst))
        assertTrue(transport.commands.contains(historySecond))
    }

    @Test
    fun readsNetsFlashPayPurseAndHistory() {
        val can = "1111234567890123"
        val transport = FakeCardTransport(
            responses = mapOf(
                selectFile to ByteArray(0),
                purseCommand to purse(can),
                historyFirst to mrt + bus + topUp,
                historySecond to topUp
            )
        )
        val report = CardReader(
            transport,
            Fixtures.database,
            clock = { 1_780_000_000_000L },
            experimental = true
        ).read()

        assertEquals("NETS FlashPay", report.identity.title)
        assertEquals(listOf(CardProtocol.NETS_FLASHPAY), report.identity.protocols)
        assertEquals(can, report.identity.number)
        assertEquals("NETS 星网电子付款", report.identity.issuer)
        assertEquals(CardProtocol.NETS_FLASHPAY, report.wallets.single().protocol)
        assertTrue(report.transactions.all { it.protocol == CardProtocol.NETS_FLASHPAY })
        assertTrue(report.applications.any { it.protocol == CardProtocol.NETS_FLASHPAY })
        assertTrue(report.rawFiles.all { it.protocol == CardProtocol.NETS_FLASHPAY })
    }

    @Test
    fun suppressesDatesWhenExpiryPrecedesCreation() {
        val reversed = purse()
        Hex.bytes("2960").copyInto(reversed, 24)
        Hex.bytes("335C").copyInto(reversed, 26)
        val transport = FakeCardTransport(
            responses = mapOf(
                selectFile to ByteArray(0),
                purseCommand to reversed
            )
        )
        val report = CardReader(
            transport,
            Fixtures.database,
            clock = { 1_780_000_000_000L },
            experimental = true
        ).read()

        assertEquals(null, report.identity.validFrom)
        assertEquals(null, report.identity.validTo)
        assertTrue(report.warnings.any { it.contains("失效日早于生效日") })
    }

    @Test
    fun decodesSignedAmountsAndRejectsCreationRecords() {
        assertEquals(-150, EZLinkReader.signed24(mrt, 1))
        assertEquals(5000, EZLinkReader.signed24(topUp, 1))
        assertEquals(
            null,
            EZLinkReader.parseRecord(Hex.bytes("F00000003BD136084E4F4E4520202020"), "EZ-Link")
        )
    }
}
