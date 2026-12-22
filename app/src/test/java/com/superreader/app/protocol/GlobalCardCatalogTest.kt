package com.superreader.app.protocol

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GlobalCardCatalogTest {
    @Test
    fun desfireMatchesSingleIdCards() {
        assertEquals("Opal", GlobalCardCatalog.matchDesfire(setOf(0x314553))?.card?.title)
        assertEquals("Clipper", GlobalCardCatalog.matchDesfire(setOf(0x9011F2))?.card?.title)
    }

    @Test
    fun mykiRequiresBothApplicationIds() {
        assertNull(GlobalCardCatalog.matchDesfire(setOf(0x11F2)))
        assertEquals(
            "Myki",
            GlobalCardCatalog.matchDesfire(setOf(0x11F2, 0xF010F2))?.card?.title
        )
    }

    @Test
    fun hslMatchesEitherApplicationId() {
        assertEquals("HSL", GlobalCardCatalog.matchDesfire(setOf(0x1120EF))?.card?.title)
        assertEquals("HSL", GlobalCardCatalog.matchDesfire(setOf(0x1420EF))?.card?.title)
    }

    @Test
    fun prestoRequiresSerialApplication() {
        assertNull(GlobalCardCatalog.matchDesfire(setOf(0x2000)))
        assertEquals(
            "PRESTO",
            GlobalCardCatalog.matchDesfire(setOf(0x2000, 0xFF30FF))?.card?.title
        )
    }

    @Test
    fun atHopAndNolRequireSerialApplication() {
        assertNull(GlobalCardCatalog.matchDesfire(setOf(0x4055)))
        assertEquals(
            "AT HOP",
            GlobalCardCatalog.matchDesfire(setOf(0x4055, 0xFFFFFF))?.card?.title
        )
        assertEquals(
            "Nol",
            GlobalCardCatalog.matchDesfire(setOf(0x4078, 0xFFFFFF))?.card?.title
        )
    }

    @Test
    fun desfireProbeListCoversKnownApplicationIds() {
        val probes = GlobalCardCatalog.desfireProbeIds()
        assertTrue(0x314553 in probes)
        assertTrue(0x11F2 in probes)
        assertTrue(0x2000 in probes)
        assertTrue(0x4055 in probes)
        assertTrue(0x4078 in probes)
    }

    @Test
    fun felicaMatchesSystemCodes() {
        assertEquals("八达通", GlobalCardCatalog.matchFelica(setOf(0x8008))?.card?.title)
        assertEquals("KMT", GlobalCardCatalog.matchFelica(0x90B7)?.card?.title)
        assertEquals("Edy", GlobalCardCatalog.matchFelica(setOf(0xFE00, 0x12FC))?.card?.title)
        assertNull(GlobalCardCatalog.matchFelica(setOf(0x1234)))
    }

    @Test
    fun classicMatchesOysterMagic() {
        val block1 = Hex.bytes("964142434445464748494A4B4C4D0101")
        val block2 = ByteArray(16) { 0xFF.toByte() }
        assertEquals("Oyster", GlobalCardCatalog.matchClassic(block1, block2)?.card?.title)
    }

    @Test
    fun classicMatchesNextfareTapMagic() {
        val block1 = Hex.bytes("00" + "16181A1B1C1D1E1F010101010101" + "00")
        val block2 = ByteArray(16)
        assertEquals("TAP", GlobalCardCatalog.matchClassic(block1, block2)?.card?.title)
    }

    @Test
    fun ultralightMatchesHslSignature() {
        val pages = ByteArray(64)
        pages[16] = 0x10
        pages[17] = 0x92.toByte()
        pages[18] = 0x46
        pages[19] = 0x21
        assertEquals("HSL", GlobalCardCatalog.matchUltralight(pages)?.card?.title)
    }

    @Test
    fun ultralightMatchesMrtSignature() {
        val pages = ByteArray(64)
        pages[12] = 0x20
        pages[13] = 0x4F
        pages[14] = 0x24
        pages[15] = 0x00
        assertEquals("MRT Ultralight", GlobalCardCatalog.matchUltralight(pages)?.card?.title)
    }

    @Test
    fun ultralightDoesNotMatchBlankPages() {
        assertNull(GlobalCardCatalog.matchUltralight(ByteArray(64)))
    }

    // AN10787 Table 11 样本：块 1 首字节 0x89 为 CRC，Info=0x01，AID 低字节在前。
    private val an10787Block1 = Hex.bytes("89010108010801080000000000000400")
    private val an10787Block2 = Hex.bytes("03100310021002100000000000001130")

    @Test
    fun crc8MadMatchesCatalogueCheckValue() {
        assertEquals(0x99, GlobalCardCatalog.crc8Mad(Hex.bytes("313233343536373839")))
    }

    @Test
    fun crc8MadMatchesAn10787Sample() {
        val input = Hex.bytes("01010801080108000000000000040003100310021002100000000000001130")
        assertEquals(0x89, GlobalCardCatalog.crc8Mad(input))
    }

    @Test
    fun parseMadFollowsAn10787Layout() {
        val mad = GlobalCardCatalog.parseMad(an10787Block1, an10787Block2, 0xC1)
        assertNotNull(mad)
        mad!!
        assertEquals(0x89, mad.crc)
        assertEquals(0x89, mad.computedCrc)
        assertTrue(mad.crcValid)
        assertEquals(1, mad.version)
        assertEquals(1, mad.publisherSector)
        assertEquals(true, mad.madAvailable)
        assertEquals(true, mad.multiApplication)
        assertFalse(mad.nonPersonalized)
        assertEquals(9, mad.entries.size)
        assertEquals(8, mad.aids.size)
        assertEquals(0x0801, mad.entries.first { it.sector == 1 }.aid)
        assertEquals(0x0004, mad.entries.first { it.sector == 7 }.aid)
        assertEquals("持卡人信息", mad.entries.first { it.sector == 7 }.specialLabel)
        assertEquals(0x1003, mad.entries.first { it.sector == 8 }.aid)
        assertEquals(0x3011, mad.entries.first { it.sector == 15 }.aid)
        assertEquals(
            listOf(0x0801, 0x0801, 0x0801, 0x1003, 0x1003, 0x1002, 0x1002, 0x3011),
            mad.aids
        )
        assertTrue(mad.summary.contains("v1"))
        assertTrue(mad.summary.contains("CRC 89 通过"))
        assertTrue(mad.summary.contains("发行方扇区 1"))
        assertTrue(mad.summary.contains("S1=0801"))
        assertTrue(mad.summary.contains("S7=0004（持卡人信息）"))
    }

    @Test
    fun parseMadFlagsCrcMismatch() {
        val corrupt = an10787Block1.copyOf()
        corrupt[2] = 0x02
        val mad = GlobalCardCatalog.parseMad(corrupt, an10787Block2, 0xC1)
        assertNotNull(mad)
        assertFalse(mad!!.crcValid)
        assertEquals(0x89, mad.crc)
        assertNotEquals(0x89, mad.computedCrc)
        assertTrue(mad.summary.contains("CRC 89 失败"))
    }

    @Test
    fun parseMadWithoutGpbLeavesVersionUnknown() {
        val mad = GlobalCardCatalog.parseMad(an10787Block1, an10787Block2)
        assertNotNull(mad)
        assertNull(mad!!.version)
        assertNull(mad.madAvailable)
        assertNull(mad.multiApplication)
        assertFalse(mad.nonPersonalized)
        assertEquals(1, mad.publisherSector)
    }

    @Test
    fun parseMadRecognizesNonPersonalizedGpb() {
        val mad = GlobalCardCatalog.parseMad(an10787Block1, an10787Block2, 0x69)
        assertNotNull(mad)
        assertTrue(mad!!.nonPersonalized)
        assertEquals(false, mad.madAvailable)
        assertNull(mad.version)
        assertTrue(mad.summary.startsWith("未个性化"))
    }

    @Test
    fun parseMadRejectsShortBlocks() {
        assertNull(GlobalCardCatalog.parseMad(ByteArray(15), ByteArray(16)))
        assertNull(GlobalCardCatalog.parseMad(ByteArray(16), ByteArray(15)))
    }

    @Test
    fun parseManufacturerBlockDecodesUidSakAtqaAndBcc() {
        val block0 = Hex.bytes("A1B2C3D4042804000000000000000000")
        val parsed = GlobalCardCatalog.parseManufacturerBlock(block0)
        assertNotNull(parsed)
        parsed!!
        assertEquals("A1B2C3D4", parsed.uidHex)
        assertEquals(0x04, parsed.bcc)
        assertEquals(0x04, parsed.expectedBcc)
        assertTrue(parsed.bccValid)
        assertEquals(0x28, parsed.sak)
        assertEquals(0x0004, parsed.atqa)
        assertEquals("0000000000000000", parsed.manufacturerHex)
    }

    @Test
    fun parseManufacturerBlockFlagsBadBcc() {
        val block0 = Hex.bytes("A1B2C3D4422804000000000000000000")
        val parsed = GlobalCardCatalog.parseManufacturerBlock(block0)
        assertNotNull(parsed)
        assertEquals(0x42, parsed!!.bcc)
        assertEquals(0x04, parsed.expectedBcc)
        assertFalse(parsed.bccValid)
    }
}
