package com.superreader.app.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TransactionFlagsTest {
    @Test
    fun marksZeroFareAsFree() {
        val result = inferTransactionFlags(
            listOf(ride("a", "2026-10-20", "12:00:00", 0, TransactionMode.BUS))
        )
        assertEquals(listOf(TransactionFlag.FREE), result.single().flags)
    }

    @Test
    fun marksDifferentModeWithinWindowAsTransfer() {
        val result = inferTransactionFlags(
            listOf(
                ride("a", "2026-10-20", "08:00:00", 400, TransactionMode.METRO),
                ride("b", "2026-10-20", "08:30:00", 200, TransactionMode.BUS)
            )
        )
        assertTrue(result.first { it.id == "a" }.flags.isEmpty())
        assertEquals(listOf(TransactionFlag.TRANSFER), result.first { it.id == "b" }.flags)
    }

    @Test
    fun marksZeroFareAfterRideAsFreeTransfer() {
        val result = inferTransactionFlags(
            listOf(
                ride("a", "2026-10-20", "08:00:00", 400, TransactionMode.METRO),
                ride("b", "2026-10-20", "08:30:00", 0, TransactionMode.BUS)
            )
        )
        assertEquals(listOf(TransactionFlag.FREE_TRANSFER), result.first { it.id == "b" }.flags)
    }

    @Test
    fun doesNotMarkSameModeAsTransferWithoutRideIdentity() {
        val result = inferTransactionFlags(
            listOf(
                ride("a", "2026-10-20", "08:00:00", 200, TransactionMode.BUS),
                ride("b", "2026-10-20", "08:20:00", 200, TransactionMode.BUS)
            )
        )
        assertTrue(result.all { it.flags.isEmpty() })
    }

    @Test
    fun marksSameModeOnAnotherTerminalAsTransfer() {
        val result = inferTransactionFlags(
            listOf(
                ride("a", "2026-10-20", "08:00:00", 200, TransactionMode.BUS, terminal = "371000000001"),
                ride("b", "2026-10-20", "08:20:00", 200, TransactionMode.BUS, terminal = "371000000002")
            )
        )
        assertEquals(listOf(TransactionFlag.TRANSFER), result.first { it.id == "b" }.flags)
    }

    @Test
    fun marksSameModeZeroFareOnAnotherTerminalAsFreeTransfer() {
        val result = inferTransactionFlags(
            listOf(
                ride("a", "2026-10-20", "08:00:00", 200, TransactionMode.BUS, terminal = "371000000001"),
                ride("b", "2026-10-20", "08:20:00", 0, TransactionMode.BUS, terminal = "371000000002")
            )
        )
        assertEquals(listOf(TransactionFlag.FREE_TRANSFER), result.first { it.id == "b" }.flags)
    }

    @Test
    fun marksRideOutsideTheIssuingCity() {
        val result = inferTransactionFlags(
            listOf(
                ride("a", "2026-10-20", "08:00:00", 200, TransactionMode.BUS, city = "黄山")
            ),
            issuingCity = "北京"
        )
        assertEquals(listOf(TransactionFlag.OUT_OF_CITY), result.single().flags)
    }

    @Test
    fun keepsRideCityWithoutIssuingCityOrSameCity() {
        val ride = ride("a", "2026-10-20", "08:00:00", 200, TransactionMode.BUS, city = "黄山")
        assertTrue(inferTransactionFlags(listOf(ride)).single().flags.isEmpty())
        assertTrue(inferTransactionFlags(listOf(ride), issuingCity = "黄山").single().flags.isEmpty())
    }

    @Test
    fun marksTaxiOrRetailOutsideTheIssuingCity() {
        val result = inferTransactionFlags(
            listOf(
                ride("taxi", "2026-10-20", "09:00:00", 2300, TransactionMode.TAXI, city = "上海"),
                ride("retail", "2026-10-20", "17:00:00", 800, TransactionMode.RETAIL, city = "上海")
            ),
            issuingCity = "北京"
        )
        assertTrue(result.all { it.flags == listOf(TransactionFlag.OUT_OF_CITY) })
    }

    @Test
    fun keepsTopUpOutsideTheIssuingCityUnflagged() {
        val topUp = ride(
            id = "top",
            date = "2026-10-20",
            time = "09:00:00",
            amount = 5000,
            mode = TransactionMode.TOP_UP,
            direction = TransactionDirection.TOP_UP,
            city = "上海"
        )
        val result = inferTransactionFlags(listOf(topUp), issuingCity = "北京")
        assertTrue(result.single().flags.isEmpty())
    }

    @Test
    fun doesNotMarkOutsideWindowOrAcrossDays() {
        val result = inferTransactionFlags(
            listOf(
                ride("a", "2026-10-20", "08:00:00", 400, TransactionMode.METRO),
                ride("b", "2026-10-20", "10:00:00", 200, TransactionMode.BUS),
                ride("c", "2026-10-21", "08:10:00", 200, TransactionMode.BUS)
            )
        )
        assertTrue(result.all { it.flags.isEmpty() })
    }

    @Test
    fun marksDawnAndNightWindows() {
        val result = inferTransactionFlags(
            listOf(
                ride("dawn", "2026-10-20", "06:15:00", 200, TransactionMode.BUS),
                ride("night", "2026-10-20", "23:10:00", 200, TransactionMode.BUS)
            )
        )
        assertEquals(listOf(TransactionFlag.DAWN), result.first { it.id == "dawn" }.flags)
        assertEquals(listOf(TransactionFlag.NIGHT), result.first { it.id == "night" }.flags)
    }

    @Test
    fun keepsTopUpAndNonRideRecordsUntouched() {
        val topUp = ride(
            id = "top",
            date = "2026-10-20",
            time = "06:15:00",
            amount = 5000,
            mode = TransactionMode.TOP_UP,
            direction = TransactionDirection.TOP_UP
        )
        val result = inferTransactionFlags(listOf(topUp))
        assertTrue(result.single().flags.isEmpty())
    }

    private fun ride(
        id: String,
        date: String,
        time: String,
        amount: Long,
        mode: TransactionMode,
        direction: TransactionDirection = TransactionDirection.SPEND,
        city: String? = null,
        terminal: String? = null
    ) = TransactionInfo(
        id = id,
        date = date,
        time = time,
        amountCents = amount,
        direction = direction,
        mode = mode,
        title = "测试",
        city = city,
        terminal = terminal
    )
}
