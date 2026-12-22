package com.superreader.app.protocol

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TUnionCardholderTest {
    private fun holderFile(
        name: String,
        id: String,
        cardType: Int = 0x00,
        employee: Int = 0x01,
        idType: Int = 0x01
    ): ByteArray {
        val out = ByteArray(55) { 0xFF.toByte() }
        out[0] = cardType.toByte()
        out[1] = employee.toByte()
        val nameBytes = name.toByteArray(charset("GBK"))
        assertTrue(nameBytes.size <= 20)
        nameBytes.copyInto(out, 2)
        val idBytes = id.toByteArray(Charsets.US_ASCII)
        assertTrue(idBytes.size <= 32)
        idBytes.copyInto(out, 22)
        out[54] = idType.toByte()
        return out
    }

    @Test
    fun readsNameAndAsciiId() {
        val info = TUnionCardholder.parse(holderFile("张三", "110101199001011234"))!!

        assertEquals("张三", info.name)
        assertEquals("110101199001011234", info.idNumber)
        assertEquals(0, info.cardType)
        assertEquals(1, info.employeeFlag)
        assertEquals(1, info.idType)
    }

    @Test
    fun readsBcdIdPaddedWithZeros() {
        val file = ByteArray(55)
        Hex.bytes("110101199001011234").copyInto(file, 22)
        file[54] = 0x01

        val info = TUnionCardholder.parse(file)!!

        assertEquals("110101199001011234", info.idNumber)
        assertNull(info.name)
    }

    @Test
    fun stopsAtPaddingBytes() {
        val file = ByteArray(55) { 0x00 }
        "李四".toByteArray(charset("GBK")).copyInto(file, 2)
        "E12345678".toByteArray(Charsets.US_ASCII).copyInto(file, 22)
        file[54] = 0x02

        val info = TUnionCardholder.parse(file)!!

        assertEquals("李四", info.name)
        assertEquals("E12345678", info.idNumber)
        assertEquals(2, info.idType)
    }

    @Test
    fun returnsNullForEmptyFile() {
        assertNull(TUnionCardholder.parse(ByteArray(0)))
    }

    @Test
    fun readerReadsCardholderFileWhenAllowed() {
        val channel = ApduChannel(FakeCardTransport(responses = cardResponses()))
        channel.connect()
        val session = ReadSession(Fixtures.database)

        TUnionReader(channel, session, readCardholder = true).read()

        val fields = session.transitIdentity!!.fields
        assertEquals("张三", fields.single { it.label == "持卡人姓名" }.value)
        assertEquals("110101 **** 1234", fields.single { it.label == "证件号码（脱敏）" }.value)
        assertTrue(fields.any { it.label == "持卡人文件" })
        assertTrue(session.warnings.any { it.contains("请勿导出分享") })
        assertTrue(session.rawFiles.any { it.sfi == 0x16 && it.note == "持卡人基本信息" })
    }

    @Test
    fun readerSkipsCardholderFileWhenDisallowed() {
        val transport = FakeCardTransport(responses = cardResponses())
        val channel = ApduChannel(transport)
        channel.connect()
        val session = ReadSession(Fixtures.database)

        TUnionReader(channel, session, readCardholder = false).read()

        assertFalse(transport.commands.any { it.startsWith("00B096") })
        assertTrue(session.transitIdentity!!.fields.none { it.label == "持卡人姓名" })
    }

    private fun cardResponses(): Map<String, ByteArray> = mapOf(
        "00A4040008A00000063201010500" to Hex.bytes("6F0A8407A000000632010105"),
        "00B09500C0" to ByteArray(32),
        "00B09700C0" to ByteArray(8),
        "00B0960000" to holderFile("张三", "110101199001011234"),
        "805C000204" to Hex.bytes("000003E8")
    )
}
