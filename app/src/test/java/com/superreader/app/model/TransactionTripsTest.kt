package com.superreader.app.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TransactionTripsTest {
    private fun transaction(
        id: String,
        time: String,
        direction: TransactionDirection,
        station: String,
        line: String = "1路",
        amount: Long = 0,
        balance: Long? = null
    ) = TransactionInfo(
        id = id,
        date = "2026-10-20",
        time = time,
        amountCents = amount,
        direction = direction,
        mode = TransactionMode.BUS,
        title = station,
        subtitle = "公交 $line · 黄山",
        city = "黄山",
        line = line,
        station = station,
        terminal = "371000123456",
        balanceAfterCents = balance,
        protocol = CardProtocol.T_UNION,
        rawHex = "00"
    )

    @Test
    fun `entry and fare on the same ride become one trip`() {
        val entry = transaction("entry", "08:02:00", TransactionDirection.ENTRY, "屯溪老街")
        val fare = transaction(
            "fare",
            "08:31:00",
            TransactionDirection.SPEND,
            "屯溪老街",
            amount = 200,
            balance = 4560
        )

        val merged = mergeTrips(listOf(entry, fare))

        assertEquals(1, merged.size)
        assertEquals(TransactionDirection.SPEND, merged.single().direction)
        assertEquals(200L, merged.single().amountCents)
        assertEquals(4560L, merged.single().balanceAfterCents)
        assertEquals("屯溪老街", merged.single().title)
    }

    @Test
    fun `entry exit and fare keep the whole route in one object`() {
        val entry = transaction("entry", "08:02:00", TransactionDirection.ENTRY, "龙翔桥")
        val exit = transaction("exit", "08:30:00", TransactionDirection.EXIT, "武林广场")
        val fare = transaction(
            "fare",
            "08:30:00",
            TransactionDirection.SPEND,
            "武林广场",
            amount = 300,
            balance = 4260
        )

        val merged = mergeTrips(listOf(entry, fare, exit))

        assertEquals(1, merged.size)
        assertEquals("龙翔桥 → 武林广场", merged.single().title)
        assertEquals(300L, merged.single().amountCents)
        assertEquals(TransactionDirection.SPEND, merged.single().direction)
    }

    @Test
    fun `rides on different dates are not merged`() {
        val first = transaction("first", "08:02:00", TransactionDirection.ENTRY, "屯溪老街")
            .copy(date = "2026-10-19")
        val second = transaction(
            "second",
            "08:31:00",
            TransactionDirection.SPEND,
            "屯溪老街",
            amount = 200,
            balance = 4560
        )

        val merged = mergeTrips(listOf(first, second))

        assertEquals(2, merged.size)
    }

    @Test
    fun `unrelated records stay separate`() {
        val entry = transaction("entry", "08:02:00", TransactionDirection.ENTRY, "屯溪老街")
            .copy(terminal = "371000111111", city = "黄山")
        val fare = transaction(
            "fare",
            "18:31:00",
            TransactionDirection.SPEND,
            "黄山北站",
            line = "21路",
            amount = 200,
            balance = 4560
        ).copy(terminal = "371000222222")

        val merged = mergeTrips(listOf(entry, fare))

        assertEquals(2, merged.size)
        assertTrue(merged.any { it.direction == TransactionDirection.ENTRY })
    }

    @Test
    fun `unresolved metro entry and exit still show both directions`() {
        val entry = transaction("entry", "08:02:00", TransactionDirection.ENTRY, "")
            .copy(line = null, subtitle = "北京 · 进站")
        val exit = transaction("exit", "08:30:00", TransactionDirection.EXIT, "")
            .copy(line = null, subtitle = "北京 · 出站")

        val merged = mergeTrips(listOf(entry, exit))

        assertEquals(1, merged.size)
        assertEquals("进站 → 出站", merged.single().title)
    }

    @Test
    fun `metro entry pairs with exit even when line city and terminal differ`() {
        val entry = transaction("entry", "08:02:00", TransactionDirection.ENTRY, "进站A")
            .copy(mode = TransactionMode.METRO, line = "1号线", city = null, terminal = "gate-in")
        val exit = transaction("exit", "08:35:00", TransactionDirection.EXIT, "出站B")
            .copy(mode = TransactionMode.METRO, line = "2号线", city = null, terminal = "gate-out")

        val merged = mergeTrips(listOf(entry, exit))

        assertEquals(1, merged.size)
        assertEquals("进站A → 出站B", merged.single().title)
    }

    @Test
    fun `city union and t union records with same fare never collapse into one protocol`() {
        val tu = transaction("tu", "08:30:00", TransactionDirection.SPEND, "人民广场", amount = 300)
            .copy(protocol = CardProtocol.T_UNION)
        val cu = transaction("cu", "08:30:00", TransactionDirection.SPEND, "人民广场", amount = 300)
            .copy(protocol = CardProtocol.CITY_UNION)

        val merged = mergeTrips(listOf(tu, cu))

        assertEquals(2, merged.size)
        assertEquals(setOf(CardProtocol.T_UNION, CardProtocol.CITY_UNION), merged.map { it.protocol }.toSet())
    }
}
