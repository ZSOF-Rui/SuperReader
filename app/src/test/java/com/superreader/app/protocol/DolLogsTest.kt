package com.superreader.app.protocol

import com.superreader.app.model.CardProtocol
import com.superreader.app.model.TransactionDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DolLogsTest {
    private val recordOne = Hex.bytes(
        "9A032601019F21031230009F0206000000000500" +
            "9C01009F4E0474657374"
    )

    private val pbocFormat = Hex.bytes(
        "9A039F21039F02069F03069F1A025F2A029F4E149C019F3602"
    )

    private val pbocRecord = Hex.bytes(
        "260825140544" +
            "000000500000" +
            "000000000000" +
            "0156" +
            "0156" +
            "54455354204D45524348414E5420202020202020" +
            "00" +
            "0015"
    )

    @Test
    fun fallsBackToTaggedRecordsWhenLogFormatMissing() {
        val transport = FakeCardTransport(
            responses = mapOf(
                "80CA9F4D00" to Hex.bytes("9F4D020802"),
                "00B2010C00" to recordOne
            )
        )
        val channel = ApduChannel(transport)
        channel.connect()
        val session = ReadSession(null)

        val transactions = DolLogs.readLogs(
            channel,
            session,
            "A000000333010101",
            CardProtocol.UNIONPAY,
            0x9F4D,
            0x9F4F
        )

        assertEquals(1, transactions.size)
        val transaction = transactions.single()
        assertEquals("2026-01-01", transaction.date)
        assertEquals("12:30:00", transaction.time)
        assertEquals(500L, transaction.amountCents)
        assertEquals(TransactionDirection.SPEND, transaction.direction)
        assertEquals("test", transaction.subtitle)
        assertTrue(session.warnings.any { it.contains("按标签解析") })
    }

    @Test
    fun shiftsLogEntrySfiByThreeBits() {
        val transport = FakeCardTransport(
            responses = mapOf(
                "80CA9F4D00" to Hex.bytes("9F4D021802"),
                "00B2011C00" to recordOne
            )
        )
        val channel = ApduChannel(transport)
        channel.connect()

        val transactions = DolLogs.readLogs(
            channel,
            ReadSession(null),
            "A000000333010101",
            CardProtocol.UNIONPAY,
            0x9F4D,
            0x9F4F
        )

        assertEquals(1, transactions.size)
        assertTrue(transport.commands.contains("00B2011C00"))
        assertTrue(transport.commands.none { it == "00B201C400" || it == "00B201CC00" })
    }

    @Test
    fun acceptsPlainSfiWhenShiftedValueIsOutOfRange() {
        val transport = FakeCardTransport(
            responses = mapOf(
                "80CA9F4D00" to Hex.bytes("9F4D020102"),
                "00B2010C00" to recordOne
            )
        )
        val channel = ApduChannel(transport)
        channel.connect()

        val transactions = DolLogs.readLogs(
            channel,
            ReadSession(null),
            "A000000333010101",
            CardProtocol.UNIONPAY,
            0x9F4D,
            0x9F4F
        )

        assertEquals(1, transactions.size)
        assertTrue(transport.commands.contains("00B2010C00"))
    }

    @Test
    fun givesUpWithoutSfi() {
        val transport = FakeCardTransport(
            responses = mapOf("80CA9F4D00" to Hex.bytes("9F4D020002"))
        )
        val channel = ApduChannel(transport)
        channel.connect()

        val transactions = DolLogs.readLogs(
            channel,
            ReadSession(null),
            "A000000333010101",
            CardProtocol.UNIONPAY,
            0x9F4D,
            0x9F4F
        )

        assertEquals(0, transactions.size)
    }

    @Test
    fun `reads pboc log from fci entry with plain sfi`() {
        val transport = FakeCardTransport(
            responses = mapOf("00B2015C00" to pbocRecord)
        )
        val channel = ApduChannel(transport)
        channel.connect()

        val transactions = DolLogs.readLogs(
            channel,
            ReadSession(null),
            "A000000333010101",
            CardProtocol.UNIONPAY,
            0x9F4D,
            0x9F4F,
            entryFromFci = Hex.bytes("0B0A"),
            formatFromFci = pbocFormat
        )

        val transaction = transactions.single()
        assertEquals("2026-08-25", transaction.date)
        assertEquals("14:05:44", transaction.time)
        assertEquals(500000L, transaction.amountCents)
        assertEquals(TransactionDirection.SPEND, transaction.direction)
        assertEquals("TEST MERCHANT", transaction.subtitle)
        assertTrue(transport.commands.contains("00B2015C00"))
        assertTrue(transport.commands.none { it == "80CA9F4D00" })
    }

    @Test
    fun `uses plain pboc sfi instead of shifting 0x0b to sfi 1`() {
        val transport = FakeCardTransport(
            responses = mapOf("00B2015C00" to pbocRecord)
        )
        val channel = ApduChannel(transport)
        channel.connect()

        val transactions = DolLogs.readLogs(
            channel,
            ReadSession(null),
            "A000000333010101",
            CardProtocol.UNIONPAY,
            0x9F4D,
            0x9F4F,
            entryFromFci = Hex.bytes("0B01"),
            formatFromFci = pbocFormat
        )

        assertEquals(1, transactions.size)
        assertTrue(transport.commands.none { it == "00B2010C00" })
    }

    @Test
    fun `falls back to pboc 45 byte log format when 9f4f is missing`() {
        val transport = FakeCardTransport(
            responses = mapOf(
                "80CA9F4D00" to Hex.bytes("9F4D020B02"),
                "00B2015C00" to pbocRecord
            )
        )
        val channel = ApduChannel(transport)
        channel.connect()
        val session = ReadSession(null)

        val transactions = DolLogs.readLogs(
            channel,
            session,
            "A000000333010101",
            CardProtocol.UNIONPAY,
            0x9F4D,
            0x9F4F
        )

        val transaction = transactions.single()
        assertEquals("2026-08-25", transaction.date)
        assertEquals(500000L, transaction.amountCents)
        assertTrue(session.warnings.any { it.contains("PBOC 45 字节日志") })
    }

    @Test
    fun `accepts pboc record wrapped in template 70`() {
        val transport = FakeCardTransport(
            responses = mapOf(
                "00B2015C00" to byteArrayOf(0x70, 0x2D) + pbocRecord
            )
        )
        val channel = ApduChannel(transport)
        channel.connect()

        val transactions = DolLogs.readLogs(
            channel,
            ReadSession(null),
            "A000000333010101",
            CardProtocol.UNIONPAY,
            0x9F4D,
            0x9F4F,
            entryFromFci = Hex.bytes("0B01"),
            formatFromFci = pbocFormat
        )

        assertEquals(1, transactions.size)
        assertEquals("2026-08-25", transactions.single().date)
    }

    @Test
    fun `resolves station for transit log from terminal number and card city`() {
        val transport = FakeCardTransport(
            responses = mapOf(
                "80CA9F4D00" to Hex.bytes("9F4D020802"),
                "00B2010C00" to Hex.bytes(
                    "9A032601019F21031230009F02060000000005009C01009F1C06290000123456"
                )
            )
        )
        val channel = ApduChannel(transport)
        channel.connect()

        val transactions = DolLogs.readLogs(
            channel,
            ReadSession(Fixtures.database),
            TUnionReader.EP_AID,
            CardProtocol.T_UNION,
            0x9F4D,
            0x9F4F,
            cityCode = "2900"
        )

        val transaction = transactions.single()
        assertEquals("人民广场", transaction.title)
        assertEquals("2号线 · 上海 · 电子现金消费", transaction.subtitle)
        assertEquals("290000123456", transaction.terminal)
    }

    @Test
    fun `keeps terminal empty when the log carries no readable text`() {
        val transport = FakeCardTransport(
            responses = mapOf(
                "80CA9F4D00" to Hex.bytes("9F4D020802"),
                "00B2010C00" to Hex.bytes("9A032601019F21031230009F02060000000005009C01009F1C02FFFF")
            )
        )
        val channel = ApduChannel(transport)
        channel.connect()

        val transactions = DolLogs.readLogs(
            channel,
            ReadSession(Fixtures.database),
            TUnionReader.EP_AID,
            CardProtocol.T_UNION,
            0x9F4D,
            0x9F4F,
            cityCode = null
        )

        assertEquals("电子现金消费", transactions.single().title)
        assertNull(transactions.single().terminal)
    }
}
