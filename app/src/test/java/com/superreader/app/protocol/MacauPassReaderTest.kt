package com.superreader.app.protocol

import com.superreader.app.model.CardProtocol
import com.superreader.app.model.TransactionDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MacauPassReaderTest {
    private val selectMain = "00A404000AB0C4C3C5CDA8C7AEB0FC00"
    private val selectFallback = "00A404000B414D544A4156414341524400"
    private val info = Hex.bytes("000108530000000001010000F6305140F630514020260722204607228600")
    private val records = listOf(
        "00030000000000001E0900000001147620261011205703",
        "0002000000000000280900000002022820261011194413",
        "0001000000000000000900000004325020261011193202",
        "00020000000000009602FFFF0301055520261011162141",
        "0001000000000000640200000000000020260722125140"
    )
    private val fci = Hex.bytes("6F0C840AB0C4C3C5CDA8C7AEB0FC")

    private fun responses(): Map<String, ByteArray> = buildMap {
        put(selectMain, fci)
        put("00B0950000", info)
        put("805C000204", Hex.bytes("000000B4"))
        records.forEachIndexed { index, hex ->
            put("00B2%02XC417".format(index + 1), Hex.bytes(hex))
        }
    }

    @Test
    fun readsMacauPassThroughCardReader() {
        val transport = FakeCardTransport(responses = responses())
        val report = CardReader(
            transport,
            Fixtures.database,
            clock = { 1_780_000_000_000L },
            experimental = true
        ).read()

        assertEquals("澳门通", report.identity.title)
        assertEquals(listOf(CardProtocol.MACAU_PASS), report.identity.protocols)
        assertEquals("F6305140", report.identity.number)
        assertEquals("2026-07-22", report.identity.validFrom)
        assertEquals("2046-07-22", report.identity.validTo)
        assertEquals(1, report.wallets.size)
        assertEquals(800L, report.wallets.first().balanceCents)
        assertEquals("MOP", report.wallets.first().currency)
        assertEquals("MOP 8.00", Hex.money(report.wallets.first().balanceCents, "MOP"))
        assertEquals(5, report.transactions.size)
        val latest = report.transactions.first()
        assertEquals("2026-10-11", latest.date)
        assertEquals("20:57:03", latest.time)
        assertEquals(300L, latest.amountCents)
        assertEquals(TransactionDirection.SPEND, latest.direction)
        assertTrue(latest.subtitle.orEmpty().contains("公交终端"))
        val topUp = report.transactions.first { it.time == "16:21:41" }
        assertEquals(1500L, topUp.amountCents)
        assertEquals(TransactionDirection.TOP_UP, topUp.direction)
    }

    @Test
    fun macauClaimStopsFallbackToTMoney() {
        val transport = FakeCardTransport(
            responses = mapOf(selectMain to fci, "00B0950000" to info)
        )
        val report = CardReader(
            transport,
            Fixtures.database,
            clock = { 1_780_000_000_000L },
            experimental = true
        ).read()

        assertEquals("澳门通", report.identity.title)
        assertTrue(report.wallets.isEmpty())
        assertTrue(report.warnings.any { it.contains("澳门通余额读取失败") })
        assertFalse(transport.commands.any { it.startsWith("00A4040007D4100000030001") })
    }

    @Test
    fun retailSpendShowsMerchantTerminal() {
        val retail = Hex.bytes(records[0]).also { it[9] = 0x01 }
        val table = responses().toMutableMap()
        table["00B201C417"] = retail
        val report = CardReader(
            FakeCardTransport(responses = table),
            Fixtures.database,
            clock = { 1_780_000_000_000L },
            experimental = true
        ).read()
        val latest = report.transactions.first()

        assertEquals(com.superreader.app.model.TransactionMode.RETAIL, latest.mode)
        assertTrue(latest.subtitle.orEmpty().contains("商户终端"))
    }

    @Test
    fun fallsBackThroughAmtJavaCard() {
        val transport = FallbackTransport(responses())
        val channel = ApduChannel(transport)
        channel.connect()
        val session = ReadSession(Fixtures.database)
        MacauPassReader(channel, session).read()

        assertEquals(1, session.wallets.size)
        assertEquals(800L, session.wallets.first().balanceCents)
        assertEquals(5, session.transactions.size)
        assertTrue(transport.mainSelects >= 2)
        assertTrue(session.warnings.any { it.contains("AMTJAVACARD") })
    }

    private class FallbackTransport(
        private val table: Map<String, ByteArray>
    ) : CardTransport {
        override val uidHex: String? = "04A1B2C3D4E5F6"
        override val tech: String = "IsoDep / NfcA"
        override var timeoutMs: Int = 3000
        var mainSelects = 0
        private var connected = false

        override fun connect() {
            connected = true
        }

        override fun close() {
            connected = false
        }

        override fun transceive(command: ByteArray): ByteArray {
            check(connected) { "transport is not connected" }
            val hex = Hex.string(command)
            if (hex == "00A404000AB0C4C3C5CDA8C7AEB0FC00") {
                mainSelects++
                if (mainSelects == 1) return Hex.bytes("6A82")
            }
            if (hex == "00A404000B414D544A4156414341524400") {
                return Hex.bytes("6F009000")
            }
            val data = table[hex] ?: return Hex.bytes("6A82")
            return data + Hex.bytes("9000")
        }
    }
}
