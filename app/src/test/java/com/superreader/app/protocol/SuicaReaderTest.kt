package com.superreader.app.protocol

import com.superreader.app.model.CardProtocol
import com.superreader.app.model.TransactionDirection
import com.superreader.app.model.TransactionMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class SuicaReaderTest {
    private val idm = Hex.bytes("0123456789ABCDEF")
    private val scanTime = 1_780_000_000_000L

    @Test
    fun readsSuicaBalanceAndHistory() {
        val transport = FakeFelica()
        val report = CardReader(
            transport,
            Fixtures.database,
            clock = { scanTime },
            experimental = true
        ).read()

        assertEquals("Suica / PASMO", report.identity.title)
        assertEquals(listOf(CardProtocol.SUICA), report.identity.protocols)
        assertEquals("0123456789ABCDEF", report.identity.number)
        assertEquals("日本", report.identity.country)
        assertTrue(report.identity.note.orEmpty().contains("无法仅凭该字段区分"))
        assertTrue(report.identity.fields.any { it.label == "卡种代号" && it.value.contains("2") })
        assertEquals(1, report.wallets.size)
        assertEquals("Suica / PASMO 余额", report.wallets.first().label)
        assertEquals(180_000L, report.wallets.first().balanceCents)
        assertEquals("JPY", report.wallets.first().currency)
        assertEquals("¥1,800", Hex.money(report.wallets.first().balanceCents, "JPY"))

        assertEquals(1, report.transactions.size)
        val bus = report.transactions.single()
        assertEquals("2026-10-20", bus.date)
        assertEquals("日本公交乘车", bus.title)
        assertEquals("日本 · 巴士线路 0102 / 站点 0304", bus.subtitle)
        assertEquals(20_000L, bus.amountCents)
        assertEquals(TransactionDirection.SPEND, bus.direction)
        assertEquals(TransactionMode.BUS, bus.mode)
        assertEquals(180_000L, bus.balanceAfterCents)
        assertEquals(CardProtocol.SUICA, bus.protocol)

        assertTrue(report.rawFiles.any { it.note == "交易历史 #0" })
        assertTrue(report.applications.any { it.protocol == CardProtocol.SUICA })
        assertTrue(transport.commands.first().startsWith("0D02"))
        assertTrue(transport.commands.any { it.startsWith("10060123456789ABCDEF018B00018000") })
        assertTrue(transport.commands.any { it.startsWith("2A060123456789ABCDEF010F090E8000") })
        assertTrue(report.warnings.any { it.contains("日本 IC 卡仅读取余额") })
        assertFalse(report.warnings.any { it.contains("未识别到八达通") })
    }

    @Test
    fun identifiesIcocaByCardCode() {
        val report = CardReader(
            FakeFelica(cardByte = 0x30),
            Fixtures.database,
            clock = { scanTime },
            experimental = true
        ).read()

        assertEquals("ICOCA", report.identity.title)
        assertEquals(listOf(CardProtocol.ICOCA), report.identity.protocols)
        assertEquals("西日本旅客铁道（JR 西日本）", report.identity.issuer)
        assertTrue(report.identity.note.orEmpty().contains("卡种代号 3"))
        assertTrue(report.identity.fields.any { it.label == "卡种代号" && it.value.contains("3") })
        assertEquals("ICOCA 余额", report.wallets.single().label)
        assertEquals(CardProtocol.ICOCA, report.wallets.single().protocol)
        assertEquals(CardProtocol.ICOCA, report.transactions.single().protocol)
    }

    @Test
    fun balanceLimitMatchesSuicaCap() {
        assertTrue(SuicaReader.isValidBalance(0))
        assertTrue(SuicaReader.isValidBalance(20_000))
        assertFalse(SuicaReader.isValidBalance(20_001))
        assertFalse(SuicaReader.isValidBalance(-1))
    }

    @Test
    fun topUpAndSpendDirectionsFollowBalanceDelta() {
        val topUp = Hex.bytes("09020000355401020304B80B00000000")
        val charge = SuicaReader.parseHistoryBlock(topUp, 2000, 0)
        assertEquals("Suica 充值", charge?.title)
        assertEquals(TransactionDirection.TOP_UP, charge?.direction)
        assertEquals(TransactionMode.TOP_UP, charge?.mode)
        assertEquals(100_000L, charge?.amountCents)
        assertEquals(300_000L, charge?.balanceAfterCents)

        val spend = Hex.bytes("050D0000355401020304080700000000")
        val trip = SuicaReader.parseHistoryBlock(spend, 2000, 0)
        assertEquals(TransactionDirection.SPEND, trip?.direction)
        assertEquals(TransactionMode.BUS, trip?.mode)
        assertEquals(20_000L, trip?.amountCents)
    }

    @Test
    fun zeroFareRecordIsNotShownAsSpend() {
        val entry = Hex.bytes("030C0000355401020304080700000000")
        val record = SuicaReader.parseHistoryBlock(entry, 1800, 0)

        assertEquals(0L, record?.amountCents)
        assertEquals("日本铁路进出站", record?.title)
        assertEquals(TransactionDirection.OTHER, record?.direction)
        assertFalse(record?.title.orEmpty().contains("消费"))
    }

    @Test
    fun skipsHistoryWithoutOlderBalance() {
        val newest = Hex.bytes("050D0000355401020304080700000000")

        assertEquals(
            "日本公交乘车",
            SuicaReader.parseHistoryBlock(newest, 2000, 0)?.title
        )
        assertEquals(
            null,
            SuicaReader.parseHistoryBlock(newest, null, 0)
        )
    }

    private class FakeFelica(cardByte: Int = 0x20) : FelicaTransport {
        override val uidHex: String = "0123456789ABCDEF"
        override val tech: String = "NfcF"
        override var timeoutMs: Int = 3000
        val commands = mutableListOf<String>()
        private var connected = false

        private val attribute = Hex.bytes(
            "0000000000000000" + String.format("%02X", cardByte) + "00000807000000"
        )
        private val newest = Hex.bytes("050D0000355401020304080700000000")
        private val older = Hex.bytes("09020000355300000000D00700000000")

        override fun connect() {
            connected = true
        }

        override fun close() {
            connected = false
        }

        override fun idm(): ByteArray = Hex.bytes(uidHex)

        override fun transceive(command: ByteArray): ByteArray {
            check(connected) { "transport is not connected" }
            commands += Hex.string(command)
            return when (command[1].toInt() and 0xFF) {
                FelicaFrames.CMD_REQUEST_SERVICE -> failStatus(FelicaFrames.RSP_REQUEST_SERVICE)
                FelicaFrames.CMD_READ_WITHOUT_ENCRYPTION -> {
                    val service = ((command[12].toInt() and 0xFF) shl 8) or
                        (command[11].toInt() and 0xFF)
                    when (service) {
                        0x0117 -> failStatus(FelicaFrames.RSP_READ_WITHOUT_ENCRYPTION)
                        0x008B -> reply(
                            FelicaFrames.RSP_READ_WITHOUT_ENCRYPTION,
                            byteArrayOf(0x01) + attribute
                        )
                        0x090F -> {
                            val count = command[13].toInt() and 0xFF
                            val blocks = (0 until count).flatMap { index ->
                                val number = command[15 + index * 2].toInt() and 0xFF
                                when (number) {
                                    0 -> newest.toList()
                                    1 -> older.toList()
                                    else -> ByteArray(16).toList()
                                }
                            }.toByteArray()
                            reply(
                                FelicaFrames.RSP_READ_WITHOUT_ENCRYPTION,
                                byteArrayOf(count.toByte()) + blocks
                            )
                        }
                        else -> failStatus(FelicaFrames.RSP_READ_WITHOUT_ENCRYPTION)
                    }
                }
                else -> throw IOException("unexpected command")
            }
        }

        private fun reply(command: Int, data: ByteArray): ByteArray {
            val body = idm() + byteArrayOf(0x00, 0x00) + data
            return byteArrayOf((body.size + 2).toByte(), command.toByte()) + body
        }

        private fun failStatus(command: Int): ByteArray =
            byteArrayOf(12, command.toByte()) + idm() +
                byteArrayOf(0xFF.toByte(), 0xFF.toByte())
    }
}
