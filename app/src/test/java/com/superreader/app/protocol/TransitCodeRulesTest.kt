package com.superreader.app.protocol

import com.superreader.app.data.TransitDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File

/**
 * 分城市识别方式的取位规则测试。编码位置取自读卡识途 tripreader-data 各城市 README 的
 * 「识别方式」一行；常州没有单独 README 取位说明，按上游 reader_device 的
 * 「3040 + 站点码」终端号取第 5-8 位。只用有数据文件的城市，断言的编码都是真实行。
 */
class TransitCodeRulesTest {
    private val db: TransitDatabase =
        TransitDatabase.load { name -> File("src/main/assets/$name").inputStream() }

    @Test
    fun fuzhouStationsComeFromChars3And4Plus7And8() {
        // 卡内字段前两位是别的数，线路 02 在第 3-4 位，站点 31 在第 7-8 位
        val station = db.resolveStation(
            standard = "TU",
            cityCode = "3910",
            rawCandidates = listOf("00020031000000"),
            codeField = "00020031000000"
        )
        assertEquals("2号线", station?.line)
        assertEquals("苏洋", station?.station)
    }

    @Test
    fun fuzhouKeepsTheLineWhenTheStationIsUnknown() {
        val station = db.resolveStation(
            standard = "TU",
            cityCode = "3910",
            rawCandidates = listOf("00020000000000"),
            codeField = "00020000000000"
        )
        assertEquals("2号线", station?.line)
        assertEquals("", station?.station)
    }

    @Test
    fun guiyangUsesTheSameExtraction() {
        val station = db.resolveStation(
            standard = "TU",
            cityCode = "7010",
            rawCandidates = listOf("00010001000000"),
            codeField = "00010001000000"
        )
        assertEquals("1号线", station?.line)
        assertEquals("窦官", station?.station)
    }

    @Test
    fun qingdaoStationsComeFromTerminalChars9To12() {
        val terminal = "452000000121"
        val station = db.resolveStation(
            standard = "TU",
            cityCode = "4520",
            rawCandidates = listOf(terminal),
            terminal = terminal
        )
        assertEquals("1号线", station?.line)
        assertEquals("王家港", station?.station)
    }

    @Test
    fun changzhouMetroStationComesFromTerminalChars5To8() {
        // 读卡识途的常州终端号是「3040 + 站点编码」，站点落在第 5-8 位
        val terminal = "304001030000"
        val station = db.resolveStation(
            standard = "TU",
            cityCode = "3040",
            rawCandidates = listOf(terminal),
            terminal = terminal
        )
        assertEquals("1号线", station?.line)
        assertEquals("南夏墅", station?.station)
    }

    @Test
    fun changzhouSecondLineUsesTheSameWindow() {
        val terminal = "304002080000"
        val station = db.resolveStation(
            standard = "TU",
            cityCode = "3040",
            rawCandidates = listOf(terminal),
            terminal = terminal
        )
        assertEquals("2号线", station?.line)
        assertEquals("青枫公园", station?.station)
    }

    @Test
    fun xianShortTerminalCodeGivesTheLineOnly() {
        val terminal = "791000000001"
        val station = db.resolveStation(
            standard = "TU",
            cityCode = "7910",
            rawCandidates = listOf(terminal),
            terminal = terminal
        )
        assertEquals("1号线", station?.line)
        assertEquals("", station?.station)
    }

    @Test
    fun citiesWithoutARuleStillRefuseShortCodes() {
        // 深圳表里有 2、24 一类运营商码，但上游没写取位方式，放开就等于让终端号去撞。
        val field = "00240000000000"
        assertNull(
            db.resolveStation(
                standard = "CU",
                cityCode = "5180",
                rawCandidates = listOf(field),
                codeField = field,
                terminal = field
            )
        )
    }

    @Test
    fun rulesOnlyApplyToTheirOwnCity() {
        // 同一个字段拿到北京去查，不能因为福州的取位规则而认出 2 号线。
        val field = "00020031000000"
        val station = db.resolveStation(
            standard = "TU",
            cityCode = "1000",
            rawCandidates = listOf(field),
            codeField = field
        )
        assertNull(station)
    }
}
