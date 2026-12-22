package com.superreader.app.protocol

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class HexTest {
    @Test
    fun parsesAndFormatsHex() {
        val bytes = Hex.bytes("00 A4 04 00")
        assertEquals("00A40400", Hex.string(bytes))
        assertEquals("00 A4 04 00", Hex.string(bytes, space = true))
        assertEquals(0x00A40400, Hex.int(bytes))
    }

    @Test
    fun bcdRejectsNonDecimalNibble() {
        assertEquals("123456", Hex.bcd(Hex.bytes("123456")))
        assertEquals("", Hex.bcd(Hex.bytes("1A3456")))
    }

    @Test
    fun parsesDatesStrictly() {
        assertEquals(LocalDate.of(2026, 10, 20), Hex.parseDate("20261020"))
        assertEquals(LocalDate.of(2026, 10, 20), Hex.parseDate("261020"))
        assertNull(Hex.parseDate("20261340"))
    }

    @Test
    fun masksCardNumbers() {
        assertEquals("476173 **** 7890", Hex.maskNumber("4761731234567890"))
        assertEquals("3123 **** 6789", Hex.maskNumber("3123456789"))
        assertEquals("3123 **** 5678", Hex.maskNumber("312345678"))
        assertEquals("31 **** 67", Hex.maskNumber("31234567"))
    }

    @Test
    fun formatsMoney() {
        assertEquals("¥123.45", Hex.money(12345))
        assertEquals("¥-1.00", Hex.money(-100))
        assertEquals("—", Hex.money(null))
    }

    @Test
    fun parsesDateTime() {
        val millis = TransitParsing.epoch("2026-10-20", "08:31:00")
        assertTrue(millis != null && millis > 0)
    }
}
