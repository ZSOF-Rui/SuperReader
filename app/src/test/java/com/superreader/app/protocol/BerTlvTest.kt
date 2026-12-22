package com.superreader.app.protocol

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BerTlvTest {
    @Test
    fun parsesPpseDirectory() {
        val data = Hex.bytes(
            "6F23840E325041592E5359532E4444463031A511610F4F07A0000000031010500456495341"
        )
        val nodes = BerTlv.parse(data)
        assertEquals(0x6F, nodes.first().tag)
        assertEquals("A0000000031010", BerTlv.first(nodes, 0x4F)?.let(Hex::string))
        assertEquals("VISA", BerTlv.first(nodes, 0x50)?.let(Hex::ascii))
        assertEquals(0x61, BerTlv.walk(nodes).first { it.tag == 0x61 }.tag)
    }

    @Test
    fun parsesConstructedAndLengthForms() {
        val data = Hex.bytes("70105A08" + "4761731234567890" + "5F2403301231")
        val nodes = BerTlv.parse(data)
        assertEquals(0x70, nodes.first().tag)
        assertEquals(2, nodes.first().children.size)
        assertEquals("301231", BerTlv.first(nodes, 0x5F24)?.let(Hex::string))
    }

    @Test
    fun parsesDolEntries() {
        val dol = BerTlv.parseDol(Hex.bytes("9F66049F02069F3704"))
        assertTrue(dol != null)
        assertEquals(listOf(0x9F66, 0x9F02, 0x9F37), dol!!.map { it.tag })
        assertEquals(listOf(4, 6, 4), dol.map { it.length })
        assertEquals(listOf(0, 4, 10), dol.map { it.offset })
    }

    @Test
    fun decodesDolValues() {
        val decoded = BerTlv.decodeDol(
            Hex.bytes("9F02069F3704"),
            Hex.bytes("000000000100AABBCCDD")
        )
        assertEquals("000000000100", decoded?.get(0x9F02)?.let(Hex::string))
        assertEquals("AABBCCDD", decoded?.get(0x9F37)?.let(Hex::string))
        assertNull(BerTlv.decodeDol(Hex.bytes("9F0206"), Hex.bytes("00")))
    }

    @Test
    fun handlesLongFormLength() {
        val value = "00".repeat(0x82)
        val nodes = BerTlv.parse(Hex.bytes("5A8182$value"))
        assertEquals(0x82, nodes.first().value.size)
    }

    @Test
    fun parsesVisaRecordTags() {
        val data = Hex.bytes(
            "70325A0847617312345678905F24033012315F2503240101" +
                "5F280201569F0702FF005F2A0201565F3401019F7906000000010000"
        )
        val nodes = BerTlv.parse(data)
        assertEquals(8, nodes.first().children.size)
        assertEquals("000000010000", BerTlv.first(nodes, 0x9F79)?.let(Hex::string))
        assertEquals("000000010000", BerTlv.values(nodes)[0x9F79]?.first()?.let(Hex::string))
    }
}
