package com.superreader.app.protocol

import com.superreader.app.model.CardProtocol
import com.superreader.app.model.TransactionDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalTransitReaderTest {
    private val selectYct1 = "00A40400085041592E41505059"
    private val selectYct2 = "00A40400085041592E5449434C"
    private val selectYct1Le = "00A40400085041592E4150505900"
    private val selectYct2Le = "00A40400085041592E5449434C00"
    private val selectSzt = "00A40400075041592E535A54"
    private val selectTft = "00A404000DD156000015B9ABB9B2D3A6D3C3"
    private val selectWhctc = "00A40400094150312E5748435443"
    private val selectSuxin = "00A404000B535558494E2E4444463031"

    private val yctFci = Hex.bytes("6F1184085041592E41505059A5055003594354")
    private val sztFci = Hex.bytes("6F0984075041592E535A54")
    private val yctInfo = Hex.bytes(
        "0000000000000000" + "12345678901234567890" + "000000000000000000000000"
    )
    private val yctRecord = Hex.bytes("00000000000000012C0612345600000020261020083000")

    private fun infoWithNumberAt(
        start: Int,
        numberHex: String,
        issue: String = "20240101",
        expiry: String = "20341231"
    ): ByteArray {
        val bytes = ByteArray(32)
        val number = Hex.bytes(numberHex)
        number.copyInto(bytes, start)
        Hex.bytes(issue).copyInto(bytes, 20)
        Hex.bytes(expiry).copyInto(bytes, 24)
        return bytes
    }

    @Test
    fun readsLingNanTongThroughPrivateDfName() {
        val transport = FakeCardTransport(
            responses = mapOf(
                selectYct1 to yctFci,
                selectYct2 to yctFci,
                "00B09500C0" to yctInfo,
                "805C000204" to Hex.bytes("000003E8"),
                "00B201C417" to yctRecord
            )
        )
        val report = CardReader(
            transport,
            Fixtures.database,
            clock = { 1_780_000_000_000L },
            experimental = true
        ).read()

        assertEquals("岭南通", report.identity.title)
        assertEquals(listOf(CardProtocol.LOCAL_TRANSIT), report.identity.protocols)
        assertEquals("12345678901234567890", report.identity.number)
        assertEquals("CNY", report.wallets.single().currency)
        assertEquals(1000L, report.wallets.single().balanceCents)
        assertEquals("YCT1 · PAY.APPY", report.applications.single().label)

        val transaction = report.transactions.single()
        assertEquals("2026-10-20", transaction.date)
        assertEquals("08:30:00", transaction.time)
        assertEquals(300L, transaction.amountCents)
        assertEquals(TransactionDirection.SPEND, transaction.direction)
        assertEquals("公共交通消费", transaction.title)
        assertEquals("终端 123456000000", transaction.subtitle)
    }

    @Test
    fun probesInOrderAndStopsAfterShenZhenTong() {
        val transport = FakeCardTransport(responses = mapOf(selectSzt to sztFci))
        val report = CardReader(
            transport,
            Fixtures.database,
            clock = { 1_780_000_000_000L },
            experimental = true
        ).read()

        assertEquals("深圳通", report.identity.title)
        assertEquals(listOf(CardProtocol.LOCAL_TRANSIT), report.identity.protocols)
        assertNull(report.identity.number)
        assertTrue(report.transactions.isEmpty())
        assertTrue(transport.commands.contains(selectYct1))
        assertTrue(transport.commands.contains(selectYct2))
        assertTrue(transport.commands.contains(selectSzt))
        assertFalse(transport.commands.contains(selectTft))
        assertTrue(report.warnings.any { it.contains("深圳通未读取到可解析的交易记录") })
    }

    @Test
    fun readsShenZhenTongIntegerNumberAndDates() {
        val transport = FakeCardTransport(
            responses = mapOf(
                selectSzt to sztFci,
                "00B09500C0" to infoWithNumberAt(16, "00003039"),
                "805C000204" to Hex.bytes("000003E8")
            )
        )
        val report = CardReader(
            transport,
            Fixtures.database,
            clock = { 1_780_000_000_000L },
            experimental = true
        ).read()

        assertEquals("深圳通", report.identity.title)
        assertEquals("12345", report.identity.number)
        assertEquals("2024-01-01", report.identity.validFrom)
        assertEquals("2034-12-31", report.identity.validTo)
        assertEquals(1000L, report.wallets.single().balanceCents)
    }

    @Test
    fun readsWuHanTongThroughPrivateDfName() {
        val transport = FakeCardTransport(
            responses = mapOf(
                selectWhctc to sztFci,
                "00B09500C0" to infoWithNumberAt(12, "1234567890123456"),
                "805C000204" to Hex.bytes("000003E8")
            )
        )
        val report = CardReader(
            transport,
            Fixtures.database,
            clock = { 1_780_000_000_000L },
            experimental = true
        ).read()

        assertEquals("武汉通", report.identity.title)
        assertEquals("1234567890123456", report.identity.number)
        assertEquals("2024-01-01", report.identity.validFrom)
        assertEquals("2034-12-31", report.identity.validTo)
        assertEquals(1000L, report.wallets.single().balanceCents)
        assertTrue(transport.commands.contains("805C000204"))
    }

    @Test
    fun selectsSuxinWithoutPinAndSkipsTransactions() {
        val transport = FakeCardTransport(
            responses = mapOf(
                selectSuxin to sztFci,
                "00B09500C0" to infoWithNumberAt(0, "0000000012345678"),
                "805C000104" to Hex.bytes("000003E8")
            )
        )
        val report = CardReader(
            transport,
            Fixtures.database,
            clock = { 1_780_000_000_000L },
            experimental = true
        ).read()

        assertEquals("苏州市民卡", report.identity.title)
        assertEquals("0000000012345678", report.identity.number)
        assertEquals(1000L, report.wallets.single().balanceCents)
        assertTrue(transport.commands.contains("805C000104"))
        assertFalse(transport.commands.any { it.startsWith("00B2") })
        assertTrue(transport.commands.none { it.startsWith("0020") })
        assertTrue(
            transport.commands.none {
                it.startsWith("00D6") || it.startsWith("80D6") ||
                    it.startsWith("00DA") || it.startsWith("80DA")
            }
        )
    }

    @Test
    fun readsBeiJingRootFileFallback() {
        val root = ByteArray(32)
        Hex.bytes("1000000012345678").copyInto(root, 0)
        Hex.bytes("20240101").copyInto(root, 24)
        Hex.bytes("20341231").copyInto(root, 28)
        val transport = FakeCardTransport(
            responses = mapOf(
                "00B0840020" to root,
                "00A4000002100100" to Hex.bytes("6F00"),
                "805C000204" to Hex.bytes("000003E8")
            )
        )
        val report = CardReader(
            transport,
            Fixtures.database,
            clock = { 1_780_000_000_000L },
            experimental = true
        ).read()

        assertEquals("北京一卡通", report.identity.title)
        assertEquals("1000000012345678", report.identity.number)
        assertEquals("2024-01-01", report.identity.validFrom)
        assertEquals("2034-12-31", report.identity.validTo)
        assertEquals(1000L, report.wallets.single().balanceCents)
        assertTrue(transport.commands.contains("00A4000002100100"))
    }

    @Test
    fun neverSendsPinVerifyOrWriteCommands() {
        val transport = FakeCardTransport(
            responses = mapOf(
                selectYct1 to yctFci,
                "00B09500C0" to yctInfo,
                "805C000204" to Hex.bytes("00000064"),
                "00B201C417" to yctRecord
            )
        )
        CardReader(
            transport,
            Fixtures.database,
            clock = { 1_780_000_000_000L },
            experimental = true
        ).read()

        assertTrue(transport.commands.none { it.startsWith("0020") })
        assertTrue(
            transport.commands.none {
                it.startsWith("00D6") || it.startsWith("80D6") ||
                    it.startsWith("00DA") || it.startsWith("80DA")
            }
        )
    }

    @Test
    fun readsLingNanLocalWalletAlongsideTUnionOnDualCard() {
        val tuInfoDual = Fixtures.tuInfo().copyOf().also {
            Hex.bytes("00031048703123456789").copyInto(it, 10)
        }
        val transport = FakeCardTransport(
            responses = mapOf(
                selectYct1Le to yctFci,
                selectYct2Le to yctFci,
                "00B09500C0" to yctInfo,
                "805C000204" to Hex.bytes("000003E8"),
                "00B201C417" to yctRecord,
                "00A4040008A00000063201010500" to
                    Hex.bytes("6F0B8407A000000632010105"),
                "00B0950000" to tuInfoDual,
                "00B0970000" to Fixtures.tuManagement()
            )
        )
        val report = CardReader(
            transport,
            Fixtures.database,
            clock = { 1_780_000_000_000L },
            experimental = true
        ).read()

        assertTrue(report.identity.protocols.contains(CardProtocol.LOCAL_TRANSIT))
        assertTrue(report.identity.protocols.contains(CardProtocol.T_UNION))
        assertTrue(report.wallets.any { it.label.contains("岭南通") && it.balanceCents == 1000L })
        assertTrue(report.wallets.any { it.protocol == CardProtocol.T_UNION })
        assertTrue(report.transactions.any { it.protocol == CardProtocol.LOCAL_TRANSIT })
    }

    @Test
    fun readsTianfuLocalWalletAndCountCardOnTUnionDualCard() {
        val transport = TianfuDualTransport()
        val report = CardReader(
            transport,
            Fixtures.database,
            clock = { 1_780_000_000_000L },
            experimental = true
        ).read()

        assertTrue(report.identity.protocols.contains(CardProtocol.T_UNION))
        assertTrue(report.identity.protocols.contains(CardProtocol.LOCAL_TRANSIT))
        assertTrue(report.wallets.any { it.label == "天府通余额" && it.balanceCents == 1000L })
        val localTransactions = report.transactions.filter { it.protocol == CardProtocol.LOCAL_TRANSIT }
        assertTrue(localTransactions.any { it.title != "次卡扣次" && it.title != "次卡充次" && it.amountCents == 200L })
        assertTrue(localTransactions.any { it.title == "次卡扣次" && it.countDelta == -1 })
        assertTrue(localTransactions.any { it.title == "次卡充次" && it.countDelta == 2 })
    }

    private class TianfuDualTransport : CardTransport {
        override val uidHex: String = "04A1B2C3D4E5F6"
        override val tech: String = "IsoDep / NfcA"
        override var timeoutMs: Int = 3000
        private var connected = false
        private var mode = ""

        private fun ok(body: ByteArray): ByteArray = body + byteArrayOf(0x90.toByte(), 0x00)
        private fun countRecord(type: Int, count: Int): ByteArray =
            Hex.bytes("0001" + "000000" + "%08X".format(count) + "%02X".format(type) + "123456000000" + "20261020" + "083000")

        override fun connect() { connected = true }
        override fun close() { connected = false }
        override fun transceive(command: ByteArray): ByteArray {
            check(connected)
            val hex = Hex.string(command)
            return when {
                hex == "00A4040008A00000063201010500" -> {
                    mode = "TU"
                    ok(Hex.bytes("6F0B8407A000000632010105"))
                }
                hex == "00B0950000" && mode == "TU" -> {
                    val info = Fixtures.tuInfo().copyOf()
                    Hex.bytes("00031047800123456789").copyInto(info, 10)
                    ok(info)
                }
                hex == "00B0970000" && mode == "TU" -> ok(Fixtures.tuManagement())
                hex == "805C000204" -> ok(Hex.bytes("000003E8"))
                hex == "00A404000DD156000015B9ABB9B2D3A6D3C3" -> {
                    mode = "TFT"
                    ok(Hex.bytes("6F00"))
                }
                hex == "00B095001E" && mode == "TFT" -> ok(ByteArray(30))
                hex == "00B201C417" && mode == "TFT" -> ok(Fixtures.cuSpend())
                hex == "00A4000002100200" -> {
                    mode = "COUNT"
                    ok(Hex.bytes("6F00"))
                }
                hex == "00B201C417" && mode == "COUNT" -> ok(countRecord(0x06, 1))
                hex == "00B2014C17" && mode == "COUNT" -> ok(countRecord(0x02, 2))
                else -> byteArrayOf(0x6A, 0x82.toByte())
            }
        }
    }
}
