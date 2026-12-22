package com.superreader.app.protocol

import com.superreader.app.data.TransitDatabase
import com.superreader.app.model.CardProtocol
import com.superreader.app.model.TransactionDirection
import com.superreader.app.model.TransactionFlag
import com.superreader.app.model.TransactionMode
import com.superreader.app.model.inferTransactionFlags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 真卡回归：卡阅实验室 2026-11-05 读到的北京互通卡（发卡城市 1000）在黄山（3710）坐公交的记录。
 * 读卡识途显示「黄山市 · 公交」，卡阅曾显示「地铁 · 16号线 · 北京」，这里用随包的站点表原样跑一遍，
 * 防止解析偏移和查表匹配再回到旧的错误结论。
 */
class TransitRealRecordTest {
    private val db: TransitDatabase by lazy {
        TransitDatabase.load { name -> File("src/main/assets/$name").inputStream() }
    }

    private val huangshanJourney = Hex.bytes(
        "060000413180089363020015010D4D6300000000C8000001F420250804164546000012393710FFFFFFFF000000000000"
    )
    private val huangshanFare = Hex.bytes("0005000000000000C80941318008936320250804164546")
    private val huangshanJourney2 = Hex.bytes(
        "060000413101925078020015001A300B00000000C8000002BC20250729073942000012393710FFFFFFFF000000000000"
    )
    private val huangshanFare2 = Hex.bytes("0004000000000000C80941310192507820250729073942")
    private val beijingTopUp = Hex.bytes("0005000000000003840200000000000020250119221949")

    private fun parseJourney(data: ByteArray) =
        TransitParsing.parseJourneyRecord(data, db, 1, cardCityCode = "1000")!!

    @Test
    fun journeyUsesTheRideCityInsteadOfTheIssuingCity() {
        val journey = parseJourney(huangshanJourney)

        assertEquals("黄山", journey.city)
        assertEquals(TransactionMode.BUS, journey.mode)
        assertNull(journey.line)
        assertNull(journey.station)
        assertEquals("公交 乘车", journey.title)
        assertTrue("subtitle=${journey.subtitle}", journey.subtitle!!.contains("黄山"))
    }

    @Test
    fun everyJourneyRecordOfThatRideResolvesTheSameCity() {
        val journeys = listOf(parseJourney(huangshanJourney), parseJourney(huangshanJourney2))

        assertTrue(journeys.all { it.city == "黄山" })
        assertTrue(journeys.none { it.line != null })
        assertEquals(listOf(200L, 200L), journeys.map { it.amountCents })
    }

    @Test
    fun fareRecordInheritsTheRideCityAndTransitKind() {
        val journey = parseJourney(huangshanJourney)
        val fare = TransitParsing.parseFareRecord(
            data = huangshanFare,
            protocol = CardProtocol.T_UNION,
            sfi = 0x18,
            index = 1,
            cardCityCode = "1000",
            db = db,
            journeyByTerminal = mapOf(journey.terminal.orEmpty() to journey)
        )!!

        assertEquals("黄山", fare.city)
        assertEquals("公交 消费", fare.title)
        assertEquals(TransactionMode.BUS, fare.mode)
        assertNull(fare.line)
    }

    @Test
    fun oneBusRideIsListedOnce() {
        val merged = TransitParsing.mergeJourneysAndFares(
            listOf(parseJourney(huangshanJourney)),
            listOf(
                TransitParsing.parseFareRecord(
                    data = huangshanFare,
                    protocol = CardProtocol.T_UNION,
                    sfi = 0x18,
                    index = 1,
                    cardCityCode = "1000",
                    db = db
                )!!
            )
        )

        assertEquals(1, merged.size)
        assertEquals("黄山", merged.single().city)
        // 公交记录的 0015 是十六进制线路号，按十进制应显示为 21 路
        assertTrue("subtitle=${merged.single().subtitle}", merged.single().subtitle!!.contains("卡内线路码 21"))
    }

    @Test
    fun huangshanRidesOnTheBeijingCardAreMarkedOutOfCity() {
        val journey1 = parseJourney(huangshanJourney)
        val journey2 = parseJourney(huangshanJourney2)
        val fares = listOf(huangshanFare, huangshanFare2).mapIndexed { index, data ->
            val journey = if (index == 0) journey1 else journey2
            TransitParsing.parseFareRecord(
                data = data,
                protocol = CardProtocol.T_UNION,
                sfi = 0x18,
                index = index + 1,
                cardCityCode = "1000",
                db = db,
                journeyByTerminal = mapOf(journey.terminal.orEmpty() to journey)
            )!!
        }

        val merged = TransitParsing.mergeJourneysAndFares(listOf(journey1, journey2), fares)
        val flagged = inferTransactionFlags(merged, issuingCity = "北京")

        assertEquals(2, flagged.size)
        assertTrue(flagged.all { it.city == "黄山" })
        assertTrue(flagged.all { TransactionFlag.OUT_OF_CITY in it.flags })
    }

    @Test
    fun rechargeKeepsTheIssuingCity() {
        val topUp = TransitParsing.parseFareRecord(
            data = beijingTopUp,
            protocol = CardProtocol.T_UNION,
            sfi = 0x18,
            index = 3,
            cardCityCode = "1000",
            db = db
        )!!

        assertEquals(TransactionDirection.TOP_UP, topUp.direction)
        assertEquals("充值", topUp.title)
        assertEquals("北京", topUp.city)
    }

    /** 外地终端号加城市码前缀曾经撞上北京 16 号线的行级编码 1000，现在不允许部分匹配。 */
    @Test
    fun terminalOfAnotherCityResolvesNothingInBeijing() {
        assertNull(db.resolveStation("TU", "1000", listOf("413180089363")))
        assertNull(db.resolveStation("TU", "1000", listOf("0015010D4D6300")))
    }

    @Test
    fun coveredCitiesStillResolveLinesAndStations() {
        val beijing = db.resolveStation("TU", "1000", listOf("01000A00000000"))
        assertEquals("1号线", beijing?.line)
        assertEquals("公主坟", beijing?.station)

        val shanghai = db.resolveStation("TU", "2900", listOf("00010011000000"))
        assertEquals("1号线", shanghai?.line)
        assertEquals("莘庄", shanghai?.station)

        val hangzhou = db.resolveStation("CU", "3100", listOf("01028402"))
        assertEquals("七堡", hangzhou?.station)
    }
}
