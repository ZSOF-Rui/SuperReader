package com.superreader.app.protocol

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LabProbeTest {

    @Test
    fun aidCatalogUsesUniqueUppercaseHex() {
        val aids = LabAidCatalog.ISO_AIDS
        assertEquals(aids.size, aids.map { it.hex }.toSet().size)
        aids.forEach { aid ->
            assertTrue(aid.label.isNotBlank())
            assertEquals(0, aid.hex.length % 2)
            assertTrue(aid.hex.all { it in "0123456789ABCDEF" })
        }
        assertTrue(aids.any { it.hex == "315041592E5359532E4444463031" })
        assertTrue(aids.any { it.hex == "A000000333010101" })
        assertTrue(aids.any { it.hex == "A0000002471001" })
        assertTrue(LabAidCatalog.FILE_IDS.all { it.length == 4 })
    }

    @Test
    fun reportTextContainsSectionsAndWarnings() {
        val report = LabReport(
            uid = "04AABBCC",
            tech = "IsoDep / NfcA",
            scannedAtEpochMs = 0,
            sections = listOf(
                LabSection("测试区块", listOf(LabLine("A", "B"), LabLine("", "子标题")))
            ),
            warnings = listOf("测试提醒")
        )

        val text = report.toText()

        assertTrue(text.contains("== 测试区块 =="))
        assertTrue(text.contains("A: B"))
        assertTrue(text.contains("子标题"))
        assertTrue(text.contains("测试提醒"))
        assertTrue(text.contains("请勿公开分享"))
    }

    @Test
    fun reportTextPrintsMetadataWhenPresent() {
        val report = LabReport(
            uid = "04AABBCC",
            tech = "NfcF",
            scannedAtEpochMs = 0,
            sections = emptyList(),
            appVersion = "0.1.0-lab3 (3)",
            device = "Test Device · Android 15 (SDK 35)",
            elapsedMs = 4321
        )

        val text = report.toText()

        assertTrue(text.contains("应用: 0.1.0-lab3 (3)"))
        assertTrue(text.contains("设备: Test Device · Android 15 (SDK 35)"))
        assertTrue(text.contains("耗时: 4321 ms"))
    }

    @Test
    fun decodesMifareValueBlock() {
        val value = 100
        val inverted = value.inv()
        val data = byteArrayOf(
            value.toByte(), (value shr 8).toByte(), (value shr 16).toByte(), (value shr 24).toByte(),
            inverted.toByte(), (inverted shr 8).toByte(), (inverted shr 16).toByte(), (inverted shr 24).toByte(),
            value.toByte(), (value shr 8).toByte(), (value shr 16).toByte(), (value shr 24).toByte(),
            0x05, 0xFA.toByte(), 0x05, 0xFA.toByte()
        )

        val decoded = LabMifareDecode.valueBlock(data)

        assertEquals("值 100 · 地址 5 · 结构有效", decoded)
        assertEquals(null, LabMifareDecode.valueBlock(ByteArray(16)))
    }

    @Test
    fun decodesMifareTrailerAccessBits() {
        val data = Hex.bytes("FFFFFFFFFFFFFF078069FFFFFFFFFFFF")

        val decoded = LabMifareDecode.trailerAccess(data)

        assertEquals("块0 000 · 块1 000 · 块2 000 · 块3 001 · 有效", decoded)
        assertTrue(
            LabMifareDecode.trailerAccess(ByteArray(16))!!.contains("校验位不一致")
        )
    }

    @Test
    fun dumpsTrailersAndRestoresWriteTestBlock() {
        val fake = FakeClassic(openKeys = setOf("FFFFFFFFFFFF"))
        val sections = LabMifareProbe(fake, writeTest = true).run(mutableListOf())

        val sector0 = sections.first { it.title == "扇区 0" }
        assertTrue(sector0.lines.any { it.label.contains("块 3") && it.label.contains("尾块") })

        val write = sections.first { it.title == "写入测试" }
        assertTrue(write.lines.any { it.value.contains("通过：写入可读、已恢复") })
        assertTrue(fake.wroteMarker)
        assertTrue(fake.writes >= 2)
        assertArrayEquals(ByteArray(16), fake.blocks[4])
    }

    @Test
    fun reportsMadAndManufacturerBlock() {
        val fake = FakeClassic(openKeys = setOf("FFFFFFFFFFFF"))
        val sections = LabMifareProbe(fake, writeTest = false).run(mutableListOf())

        val mad = sections.first { it.title == "MAD 与厂商块" }
        assertTrue(mad.lines.any { it.label == "厂商块 BCC" && it.value.contains("通过") })
        assertTrue(mad.lines.any { it.label == "SAK / ATQA" && it.value.contains("28h / 0004h") })
        assertTrue(mad.lines.any { it.label == "MAD 概要" })
        assertTrue(mad.lines.any { it.label == "GPB" && it.value.contains("扇区 0 尾块第 9 字节") })
    }

    @Test
    fun doesNotWriteWhenDisabled() {
        val fake = FakeClassic(openKeys = setOf("FFFFFFFFFFFF"))
        val sections = LabMifareProbe(fake, writeTest = false).run(mutableListOf())

        assertEquals(0, fake.writes)
        assertTrue(sections.first { it.title == "写入测试" }.lines.any { it.value.contains("未启用") })
    }

    @Test
    fun skipsWriteTestWhenSectorUsesNonFactoryKey() {
        val fake = FakeClassic(openKeys = setOf("A0A1A2A3A4A5"))
        val warnings = mutableListOf<String>()
        val sections = LabMifareProbe(fake, writeTest = true).run(warnings)

        assertEquals(0, fake.writes)
        assertTrue(sections.first { it.title == "写入测试" }.lines.any { it.value.contains("已跳过") })
        assertTrue(warnings.any { it.contains("没有找到") })
    }

    @Test
    fun reportsProtectedSectorsWithoutKeys() {
        val fake = FakeClassic(openKeys = emptySet())
        val sections = LabMifareProbe(fake, writeTest = false).run(mutableListOf())

        assertTrue(sections.first { it.title == "扇区 0" }.lines.any { it.value.contains("均无法打开") })
        assertFalse(sections.any { it.title == "写入测试" && it.lines.any { line -> line.value.contains("通过") } })
    }

    @Test
    fun keepsImportedKeyValuesOutOfTheReport() {
        val fake = FakeClassic(openKeys = setOf("ABCDEF012345"))
        val imported = PublicKeyLibrary.Key(
            label = "宿管扇区",
            hex = "ABCDEF012345",
            source = "本机导入（仅用于读取自己的卡）"
        )
        val warnings = mutableListOf<String>()

        val sections = LabMifareProbe(fake, writeTest = true, extraKeys = listOf(imported)).run(warnings)
        val text = LabReport("A1B2C3D4", "MifareClassic", 0L, sections, warnings).toText()

        assertFalse(text.contains("ABCDEF012345"))
        assertTrue(text.contains("宿管扇区（Key A）· 本机导入，值不导出"))
        assertTrue(text.contains("本机导入 1 把"))
        // 扇区靠导入密钥打开时没有可安全写入的空白块，实验室不会用这把密钥写卡
        assertEquals(0, fake.writes)
    }

    private class FakeClassic(private val openKeys: Set<String>) : MifareBlockTransport {
        val blocks = mutableMapOf<Int, ByteArray>()
        var writes = 0
        var wroteMarker = false

        init {
            for (block in 0 until 64) {
                blocks[block] = when {
                    block == 0 -> Hex.bytes("A1B2C3D4042804009010150100000000")
                    block % 4 == 3 -> ByteArray(16) { 0xFF.toByte() }
                    else -> ByteArray(16)
                }
            }
        }

        override val uidHex: String = "A1B2C3D4"
        override val tech: String = "IsoDep / NfcA / MifareClassic"
        override var timeoutMs: Int = 3000
        override val sectorCount: Int = 16
        override val typeLabel: String = "MIFARE Classic"
        override val sak: Int = 0x28
        override val atqa: Int = 0x0004

        override fun connect() = Unit

        override fun close() = Unit

        override fun transceive(command: ByteArray): ByteArray = ByteArray(0)

        override fun authenticateSector(sector: Int, key: ByteArray, keyA: Boolean): Boolean =
            Hex.string(key) in openKeys

        override fun readBlock(block: Int): ByteArray = blocks[block]!!.copyOf()

        override fun writeBlock(block: Int, data: ByteArray) {
            writes++
            wroteMarker = wroteMarker || Hex.string(data) == "4C41422D54455354A55A010203040506"
            blocks[block] = data.copyOf()
        }
    }
}
