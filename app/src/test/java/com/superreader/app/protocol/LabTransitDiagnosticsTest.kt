package com.superreader.app.protocol

import com.superreader.app.data.TransitDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 实验室交通诊断的取数说明：同一套 lookup 既给正式读卡用，也给报告里的“为什么没认出”用，
 * 测试断言报告必须带出城市来源、表覆盖、规则取位与命中行。
 */
class LabTransitDiagnosticsTest {
    private val db: TransitDatabase =
        TransitDatabase.load { name -> File("src/main/assets/$name").inputStream() }

    @Test
    fun lookupExplainsFuzhouRuleMatch() {
        val lookup = db.lookup(
            standard = "TU",
            cityCode = "3910",
            rawCandidates = listOf("00020031000000"),
            codeField = "00020031000000"
        )
        assertEquals("福州", lookup.cityName)
        assertTrue(lookup.hasTable)
        assertTrue(lookup.hasRule)
        assertTrue(lookup.ruleCandidates.contains("0231"))
        assertEquals("2号线", lookup.matched?.line)
        assertEquals("苏洋", lookup.matched?.station)
    }

    @Test
    fun lookupKeepsTheReasonWhenNoCandidateMatches() {
        // 03 号线不在福州表里，命中失败时仍要保留候选与规则取位供人工核对。
        val lookup = db.lookup(
            standard = "TU",
            cityCode = "3910",
            rawCandidates = listOf("00030099000000"),
            codeField = "00030099000000"
        )
        assertTrue(lookup.hasTable)
        assertNull(lookup.matched)
        assertTrue(lookup.ruleCandidates.contains("03"))
        assertTrue(lookup.candidates.contains("00030099000000"))
    }

    @Test
    fun lookupFallsBackToTheOtherStandardTable() {
        // 北京只有 TU 口径的站点表，CU 口径查询仍应找到并说明实际用的是哪套表。
        val lookup = db.lookup("CU", "1000", listOf("00000000000000"))
        assertEquals("TU", lookup.tableStandard)
        assertEquals(641, lookup.tableRows)
    }

    @Test
    fun lookupWithoutCitySaysTheTableIsMissing() {
        val lookup = db.lookup("TU", null, listOf("00020031000000"))
        assertNull(lookup.cityName)
        assertFalse(lookup.hasTable)
        assertNull(lookup.matched)
    }

    @Test
    fun journeyDecodePrintsCitySourceAndMatchedLine() {
        val data = ByteArray(40)
        data[0] = 0x01
        // 终端 391000000001
        data[3] = 0x39
        data[4] = 0x10
        data[5] = 0x00
        data[6] = 0x00
        data[7] = 0x00
        data[8] = 0x01
        data[9] = 0x01
        // 编码字段 00020031000000
        data[10] = 0x00
        data[11] = 0x02
        data[12] = 0x00
        data[13] = 0x31
        // 尾部使用城市 3910
        data[32] = 0x39
        data[33] = 0x10

        val lines = LabTransitDecode.journey(data, db, null)
        val text = lines.joinToString("\n") { "${it.label}=${it.value}" }
        assertTrue(text.contains("1E 尾部城市码"))
        assertTrue(text.contains("福州"))
        assertTrue(text.contains("2号线"))
        assertTrue(text.contains("苏洋"))
    }

    @Test
    fun fareDecodeExplainsTheMissingCityField() {
        val data = ByteArray(0x17)
        // 终端 391000000001 写在 10..16
        data[10] = 0x39
        data[11] = 0x10
        data[12] = 0x00
        data[13] = 0x00
        data[14] = 0x00
        data[15] = 0x01

        val lines = LabTransitDecode.fare(data, db, "3910")
        val text = lines.joinToString("\n") { "${it.label}=${it.value}" }
        assertTrue(text.contains("18 无城市字段"))
        assertTrue(text.contains("福州"))
    }
}
