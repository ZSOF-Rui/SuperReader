package com.superreader.app.protocol

import com.superreader.app.data.TransitDatabase
import com.superreader.app.model.CardProtocol
import com.superreader.app.model.TransactionDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TransitParsingTest {
    @Test
    fun readsWalletBalance() {
        assertEquals(12345L, TransitParsing.parseWalletBalance(Hex.bytes("00003039")))
        assertEquals(12345L, TransitParsing.parseWalletBalance(Hex.bytes("80003039")))
        assertNull(TransitParsing.parseWalletBalance(Hex.bytes("0030")))
    }

    @Test
    fun readsCityUnionAndLocalWalletBalanceAfterStatusByte() {
        assertEquals(1000L, TransitParsing.parseLocalWalletBalance(Hex.bytes("000003E8")) ?: -1L)
        assertEquals(100L, TransitParsing.parseLocalWalletBalance(Hex.bytes("80000064")) ?: -1L)
        assertEquals(-100L, TransitParsing.parseLocalWalletBalance(Hex.bytes("00FFFF9C")) ?: 1L)
        assertNull(TransitParsing.parseLocalWalletBalance(Hex.bytes("0030")))
    }

    @Test
    fun cityUnionForeignConsumptionInSfi1AStaysSpendAndDoesNotUseIssuerCityFallback() {
        // 类型 06（消费）即使在 0x1A 文件里也是消费，不能因为 SFI 当成充值。
        val spend = Fixtures.cuSpend().copyOf().also {
            it[10] = 0x99.toByte(); it[11] = 0x99.toByte()
        }
        val txn = TransitParsing.parseFareRecord(
            data = spend,
            protocol = CardProtocol.CITY_UNION,
            sfi = 0x1A,
            index = 1,
            cardCityCode = "2000",
            db = Fixtures.database
        )!!
        assertEquals(TransactionDirection.SPEND, txn.direction)
        assertNull("发卡城市不能冒充实际用卡城市", txn.city)

        val tuFareUnknown = Fixtures.tuFare().copyOf().also {
            "999900000001".chunked(2).forEachIndexed { i, hex -> it[10 + i] = hex.toInt(16).toByte() }
        }
        val tu = TransitParsing.parseFareRecord(
            data = tuFareUnknown,
            protocol = CardProtocol.T_UNION,
            sfi = 0x18,
            index = 1,
            cardCityCode = "2900",
            db = Fixtures.database
        )!!
        assertEquals(TransactionDirection.SPEND, tu.direction)
        assertNull("公交无实际城市证据时不能显示发卡城市", tu.city)
    }

    @Test
    fun readsEmvBalance() {
        assertEquals(10000L, TransitParsing.emvBalance(Hex.bytes("000000010000")))
        assertEquals(300L, TransitParsing.emvBalance(Hex.bytes("0000012C")))
        assertEquals(300L, TransitParsing.emvBalance(Hex.bytes("000000000000012C")))
        assertNull(TransitParsing.emvBalance(Hex.bytes("00")))
    }

    @Test
    fun formatsCardTimestamps() {
        assertEquals("2026-10-20", TransitParsing.formatDate("20261020"))
        assertEquals("08:31:00", TransitParsing.formatTime("083100"))
        assertEquals("", TransitParsing.formatDate("20261340"))
        assertEquals("", TransitParsing.formatTime("256100"))
    }

    @Test
    fun parsesTUnionJourneyWithStation() {
        val transaction = TransitParsing.parseJourneyRecord(Fixtures.tuJourney(), Fixtures.database, 1)
        assertTrue(transaction != null)
        transaction!!
        assertEquals("人民广场", transaction.title)
        assertEquals("2号线 · 上海 · 出站", transaction.subtitle)
        assertEquals("上海", transaction.city)
        assertEquals(300L, transaction.amountCents)
        assertEquals(12345L, transaction.balanceAfterCents)
        assertEquals(TransactionDirection.EXIT, transaction.direction)
        assertEquals(CardProtocol.T_UNION, transaction.protocol)
    }

    @Test
    fun parsesCityUnionFareWithStation() {
        val transaction = TransitParsing.parseFareRecord(
            data = Fixtures.cuSpend(),
            protocol = CardProtocol.CITY_UNION,
            sfi = 0x18,
            index = 1,
            cardCityCode = "2000",
            db = Fixtures.database
        )
        assertTrue(transaction != null)
        transaction!!
        assertEquals("延安东路外滩", transaction.title)
        assertEquals("71路 · 上海", transaction.subtitle)
        assertEquals("上海", transaction.city)
        assertEquals(200L, transaction.amountCents)
        assertEquals(TransactionDirection.SPEND, transaction.direction)
    }

    @Test
    fun marksRechargeByFileAndType() {
        val byFile = TransitParsing.parseFareRecord(
            data = Fixtures.cuTopUp(),
            protocol = CardProtocol.CITY_UNION,
            sfi = 0x1A,
            index = 1,
            cardCityCode = "2000",
            db = Fixtures.database
        )
        assertEquals(TransactionDirection.TOP_UP, byFile?.direction)
        assertEquals("充值", byFile?.title)
        assertEquals(5000L, byFile?.amountCents)

        val byType = TransitParsing.parseFareRecord(
            data = Fixtures.cuTopUp(),
            protocol = CardProtocol.CITY_UNION,
            sfi = 0x18,
            index = 2,
            cardCityCode = "2000",
            db = Fixtures.database
        )
        assertEquals(TransactionDirection.TOP_UP, byType?.direction)
    }

    @Test
    fun mergesFareWithExitJourney() {
        val journey = TransitParsing.parseJourneyRecord(Fixtures.tuJourney(), Fixtures.database, 1)!!
        val fare = TransitParsing.parseFareRecord(
            data = Fixtures.tuFare(),
            protocol = CardProtocol.T_UNION,
            sfi = 0x18,
            index = 1,
            cardCityCode = "2900",
            db = Fixtures.database,
            journeyByTerminal = mapOf(journey.terminal.orEmpty() to journey)
        )!!
        val merged = TransitParsing.mergeJourneysAndFares(listOf(journey), listOf(fare))
        assertEquals(1, merged.size)
        assertEquals("人民广场", merged.single().title)
        assertEquals("2026-10-20", merged.single().date)
        assertEquals("08:31:00", merged.single().time)
        assertEquals(TransactionDirection.SPEND, merged.single().direction)
        assertEquals(12345L, merged.single().balanceAfterCents)
    }

    @Test
    fun resolvesJourneyStationFromCardCityWhenRecordHasNoCityBytes() {
        val shortJourney = Fixtures.tuJourney().copyOfRange(0, 32)
        val transaction = TransitParsing.parseJourneyRecord(
            data = shortJourney,
            db = Fixtures.database,
            index = 1,
            cardCityCode = "2900"
        )
        assertTrue(transaction != null)
        transaction!!
        assertEquals("人民广场", transaction.title)
        assertEquals("2号线 · 上海 · 出站", transaction.subtitle)
        assertEquals("2026-10-20", transaction.date)
    }

    @Test
    fun fallsBackToTerminalCityForJourneyRecordsWithoutCityBytes() {
        val shortJourney = Fixtures.tuJourney().copyOfRange(0, 32)
        val transaction = TransitParsing.parseJourneyRecord(shortJourney, Fixtures.database, 1)
        assertTrue(transaction != null)
        assertEquals("人民广场", transaction!!.title)
    }

    @Test
    fun showsTheCardOwnCodeWhenTheCityTableHasNoMatchingStation() {
        val transaction = TransitParsing.parseJourneyRecord(
            data = unknownJourneyStation(),
            db = Fixtures.database,
            index = 2,
            cardCityCode = "2900"
        )

        assertTrue(transaction != null)
        transaction!!
        assertNull(transaction.station)
        assertNull(transaction.line)
        assertTrue("subtitle=${transaction.subtitle}", transaction.subtitle!!.startsWith("线路/站点码 0099"))
        assertTrue(transaction.subtitle!!.contains("上海"))
    }

    @Test
    fun showsBusLineCodeAsDecimalWithoutAStationTable() {
        val db = TransitDatabase.from(
            tuCities = mapOf("2900" to TransitDatabase.City("2900", "上海市", "上海")),
            cuCities = emptyMap(),
            cardNames = emptyMap(),
            stations = emptyList()
        )
        val bus = Fixtures.tuJourney().copyOfRange(0, 32).also {
            it[0] = 0x06
            it[9] = 0x02
            it[10] = 0x00
            it[11] = 0x6C
        }

        val transaction = TransitParsing.parseJourneyRecord(bus, db, 1, cardCityCode = "2900")!!

        assertEquals("公交 乘车", transaction.title)
        assertEquals("卡内线路码 108", transaction.subtitle!!.split(" · ").first())
    }

    @Test
    fun showsCardLineCodeWhenTheStationTableNamesADifferentLine() {
        val db = TransitDatabase.from(
            tuCities = mapOf("2900" to TransitDatabase.City("2900", "上海市", "上海")),
            cuCities = emptyMap(),
            cardNames = emptyMap(),
            stations = listOf(
                TransitDatabase.Station("TU", "2900", "上海", "公交", "290000123456", "999路", "测试站")
            )
        )
        val bus = Fixtures.tuJourney().copyOfRange(0, 32).also {
            it[0] = 0x06
            it[9] = 0x02
            it[10] = 0x00
            it[11] = 0x6C
        }

        val transaction = TransitParsing.parseJourneyRecord(bus, db, 1)!!

        assertEquals("999路 · 卡内线路码 108 · 上海 · 乘车", transaction.subtitle)
    }

    @Test
    fun hidesDuplicateCardLineCodeWhenTheStationTableAgrees() {
        val db = TransitDatabase.from(
            tuCities = mapOf("2900" to TransitDatabase.City("2900", "上海市", "上海")),
            cuCities = emptyMap(),
            cardNames = emptyMap(),
            stations = listOf(
                TransitDatabase.Station("TU", "2900", "上海", "公交", "290000123456", "108路", "测试站")
            )
        )
        val bus = Fixtures.tuJourney().copyOfRange(0, 32).also {
            it[0] = 0x06
            it[9] = 0x02
            it[10] = 0x00
            it[11] = 0x6C
        }

        val transaction = TransitParsing.parseJourneyRecord(bus, db, 1)!!

        assertEquals("108路 · 上海 · 乘车", transaction.subtitle)
    }

    @Test
    fun journeyRecordFieldsMatchTheLabDiagnostics() {
        val bus = Fixtures.tuJourney().also { it[9] = 0x02 }
        val fields = TransitParsing.journeyRecordFields(bus)

        assertTrue("fields=$fields", fields.contains("类型=02"))
        assertTrue("fields=$fields", fields.contains("终端=290000123456"))
        assertTrue("fields=$fields", fields.contains("子类型=02"))
        assertTrue("fields=$fields", fields.contains("编码=00120000000000"))
        assertTrue("fields=$fields", fields.contains("线路号=18"))

        val metro = TransitParsing.journeyRecordFields(Fixtures.tuJourney())
        assertTrue("fields=$metro", !metro.contains("线路号="))
    }

    @Test
    fun keepsJourneyCodeWhenMergedIntoAFareRecord() {
        val journey = TransitParsing.parseJourneyRecord(unknownJourneyStation(), Fixtures.database, 2, "2900")!!

        val merged = TransitParsing.mergeJourneysAndFares(listOf(journey), listOf(journey.copy(rawHex = "FARE")))

        assertEquals(1, merged.size)
        assertTrue("subtitle=${merged.single().subtitle}", merged.single().subtitle!!.contains("线路/站点码 0099"))
    }

    @Test
    fun keepsCardLineCodeWhenMergedAndTheStationTableNamesALine() {
        val db = TransitDatabase.from(
            tuCities = mapOf("2900" to TransitDatabase.City("2900", "上海市", "上海")),
            cuCities = emptyMap(),
            cardNames = emptyMap(),
            stations = listOf(
                TransitDatabase.Station("TU", "2900", "上海", "公交", "290000123456", "999路", "测试站")
            )
        )
        val bus = Fixtures.tuJourney().copyOfRange(0, 32).also {
            it[0] = 0x06
            it[9] = 0x02
            it[10] = 0x00
            it[11] = 0x6C
        }
        val journey = TransitParsing.parseJourneyRecord(bus, db, 1)!!

        val merged = TransitParsing.mergeJourneysAndFares(listOf(journey), listOf(journey.copy(rawHex = "FARE")))

        assertEquals("999路 · 卡内线路码 108 · 上海 · 乘车", merged.single().subtitle)
    }

    /** 终端号与编码字段都不在站点表里的一条 1E 记录，模拟小城市卡片。 */
    private fun unknownJourneyStation(): ByteArray =
        Fixtures.tuJourney().copyOfRange(0, 32).also {
            Hex.bytes("290000777777").copyInto(it, destinationOffset = 3)
            it[10] = 0x00
            it[11] = 0x99.toByte()
        }

    @Test
    fun stationLookupNeedsACityCode() {
        assertNull(Fixtures.database.resolveStation("TU", null, listOf("00120000000000")))
    }

    @Test
    fun resolvesFareStationFromTerminalCityWhenCardCityMissing() {
        val transaction = TransitParsing.parseFareRecord(
            data = Fixtures.tuFare(),
            protocol = CardProtocol.T_UNION,
            sfi = 0x18,
            index = 1,
            cardCityCode = null,
            db = Fixtures.database
        )
        assertTrue(transaction != null)
        transaction!!
        assertEquals("人民广场", transaction.title)
        assertEquals("2号线", transaction.line)
        assertEquals("上海", transaction.city)
    }

    @Test
    fun matchesDecimalStationCodeWhenCardWritesTheSameBytesInHex() {
        val db = TransitDatabase.from(
            tuCities = mapOf("2900" to TransitDatabase.City("2900", "上海市", "上海")),
            cuCities = emptyMap(),
            cardNames = emptyMap(),
            stations = listOf(
                TransitDatabase.Station("TU", "2900", "上海", "公交", "0018", "18路", "渡口")
            )
        )
        val station = db.resolveStation("TU", "2900", listOf("00120000000000"))
        assertEquals("18路", station?.line)
        assertEquals("渡口", station?.station)
    }

    @Test
    fun findsStationsRecordedUnderTheOtherStandardForTheSameCity() {
        val db = TransitDatabase.from(
            tuCities = mapOf("2900" to TransitDatabase.City("2900", "上海市", "上海")),
            cuCities = mapOf("2000" to TransitDatabase.City("2000", "上海市", "上海")),
            cardNames = emptyMap(),
            stations = listOf(
                TransitDatabase.Station("CU", "2900", "上海", "地铁", "0012", "2号线", "人民广场")
            )
        )
        val station = db.resolveStation("TU", "2900", listOf("00120000000000"))
        assertEquals("人民广场", station?.station)
        assertTrue(db.hasStations("TU", "2900"))
        assertEquals(1, db.stationCityCount())
    }
}
