package com.superreader.app.protocol

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CampusClassicReaderTest {
    private val block0 = Hex.bytes("A1B2C3D4042804000000000000000000")
    private val madBlock1 = Hex.bytes("89010108010801080000000000000400")
    private val madBlock2 = Hex.bytes("03100310021002100000000000001130")
    private val gpbBlock = ByteArray(16).also { it[9] = 0xC1.toByte() }

    @Test
    fun identifiesDualInterfaceCardAndReadsPublicSectors() {
        val transport = FakeClassic(
            blocks = mapOf(
                0 to block0,
                1 to madBlock1,
                2 to madBlock2,
                3 to gpbBlock,
                4 to Hex.bytes("00112233445566778899AABBCCDDEEFF")
            ),
            openSectors = setOf(0, 1)
        )
        val session = ReadSession(null)

        assertTrue(CampusClassicReader(transport, session, dualInterface = true).read())
        assertEquals("校园卡 · 双接口 CPU 卡", session.sourceIdentity?.title)
        assertEquals("2 / 16（公开密钥）", field(session, "可读扇区"))
        assertEquals("04（校验通过）", field(session, "BCC"))
        assertEquals("28h · ISO-DEP + MIFARE Classic 1K 兼容", field(session, "SAK"))
        assertEquals("0004h", field(session, "ATQA"))
        assertEquals("C1h · MAD1 · MAD 可用 · 多应用", field(session, "GPB"))
        val mad = field(session, "MAD").orEmpty()
        assertTrue(mad.contains("v1"))
        assertTrue(mad.contains("CRC 89 通过"))
        assertTrue(mad.contains("发行方扇区 1"))
        assertTrue(mad.contains("S1=0801"))
        assertTrue(mad.contains("S7=0004（持卡人信息）"))
        assertTrue(field(session, "卡类型")?.contains("双接口") == true)
        assertTrue(session.rawFiles.any { it.sfi == 0 && it.record == 0 })
        assertTrue(session.rawFiles.any { it.sfi == 1 && it.record == 0 })
        assertFalse(session.rawFiles.any { it.sfi == 0 && it.record == 3 })
        assertTrue(session.warnings.any { it.contains("双接口 CPU 卡") && it.contains("未破解") })
        assertTrue(session.applications.any { it.label.contains("双接口") })
        assertFalse(session.hasTransit)
    }

    @Test
    fun identifiesProtectedDualInterfaceCardWithoutPublicKeys() {
        val transport = FakeClassic(
            blocks = mapOf(0 to block0),
            openSectors = emptySet()
        )
        val session = ReadSession(null)

        assertTrue(CampusClassicReader(transport, session, dualInterface = true).read())
        assertEquals("校园卡 · 双接口 CPU 卡", session.sourceIdentity?.title)
        assertEquals("0 / 16（受保护）", field(session, "可读扇区"))
        assertEquals("未读取（扇区 0 受保护）", field(session, "MAD"))
        assertEquals("未读取（扇区 0 受保护）", field(session, "GPB"))
        assertEquals("28h · ISO-DEP + MIFARE Classic 1K 兼容", field(session, "SAK"))
        assertEquals("0004h", field(session, "ATQA"))
        assertNull(field(session, "BCC"))
        assertTrue(session.warnings.any { it.contains("未被公开密钥打开") })
        assertTrue(session.warnings.any { it.contains("未尝试专有密钥") })
    }

    @Test
    fun doesNotClaimBlankMifareCardWithoutDualInterface() {
        val transport = FakeClassic(
            blocks = mapOf(
                0 to block0,
                1 to ByteArray(16) { 0xFF.toByte() },
                2 to ByteArray(16) { 0xFF.toByte() }
            ),
            openSectors = setOf(0)
        )
        val session = ReadSession(null)

        assertFalse(CampusClassicReader(transport, session).read())
        assertNull(session.sourceIdentity)
    }

    @Test
    fun claimsPersonalizedMifareCardWithoutDualInterface() {
        val transport = FakeClassic(
            blocks = mapOf(0 to block0, 1 to madBlock1, 2 to madBlock2, 3 to gpbBlock),
            openSectors = setOf(0)
        )
        val session = ReadSession(null)

        assertTrue(CampusClassicReader(transport, session).read())
        assertEquals("校园卡 / 门禁卡", session.sourceIdentity?.title)
        assertEquals("MIFARE Classic 门禁/校园卡", field(session, "卡类型"))
        assertEquals("1 / 16（公开密钥）", field(session, "可读扇区"))
    }

    @Test
    fun onlyTriesBuiltInPublicKeysAndNeverSendsRawCommands() {
        val transport = FakeClassic(
            blocks = mapOf(0 to block0),
            openSectors = emptySet()
        )
        val session = ReadSession(null)

        CampusClassicReader(transport, session, dualInterface = true).read()

        val allowed = PublicKeyLibrary.MIFARE_CLASSIC.map { it.hex }.toSet()
        assertTrue(transport.keysTried.isNotEmpty())
        assertTrue(transport.keysTried.all { it in allowed })
        assertEquals(0, transport.transceiveCalls)
    }

    @Test
    fun reads4kHighSectorsAtAbsoluteBlock128() {
        val transport = FakeClassic(
            blocks = mapOf(
                0 to block0,
                1 to madBlock1,
                2 to madBlock2,
                3 to gpbBlock,
                128 to Hex.bytes("AABBCCDDEEFF00112233445566778899")
            ),
            openSectors = setOf(0, 32),
            sectors = 40
        )
        val session = ReadSession(null)

        assertTrue(CampusClassicReader(transport, session, dualInterface = true).read())
        assertEquals("2 / 40（公开密钥）", field(session, "可读扇区"))
        assertTrue(session.rawFiles.any { it.sfi == 32 && it.record == 0 })
    }

    @Test
    fun warnsWhenManufacturerBlockBccIsInvalid() {
        val transport = FakeClassic(
            blocks = mapOf(
                0 to Hex.bytes("A1B2C3D4422804000000000000000000"),
                1 to madBlock1,
                2 to madBlock2,
                3 to gpbBlock
            ),
            openSectors = setOf(0)
        )
        val session = ReadSession(null)

        assertTrue(CampusClassicReader(transport, session).read())
        assertEquals("42（校验失败，应为 04）", field(session, "BCC"))
        assertTrue(session.warnings.any { it.contains("BCC 校验失败") })
    }

    @Test
    fun warnsWhenMadCrcIsInvalid() {
        val corrupt = madBlock1.copyOf().also { it[2] = 0x02 }
        val transport = FakeClassic(
            blocks = mapOf(0 to block0, 1 to corrupt, 2 to madBlock2, 3 to gpbBlock),
            openSectors = setOf(0)
        )
        val session = ReadSession(null)

        assertTrue(CampusClassicReader(transport, session).read())
        assertTrue(field(session, "MAD")?.contains("CRC 89 失败") == true)
        assertTrue(session.warnings.any { it.contains("MAD CRC 校验失败") })
    }

    @Test
    fun warnsWhenGpbClaimsMad2OnOneKilobyteCard() {
        val mad2Gpb = ByteArray(16).also { it[9] = 0x82.toByte() }
        val transport = FakeClassic(
            blocks = mapOf(0 to block0, 1 to madBlock1, 2 to madBlock2, 3 to mad2Gpb),
            openSectors = setOf(0)
        )
        val session = ReadSession(null)

        assertTrue(CampusClassicReader(transport, session, dualInterface = true).read())
        assertEquals("82h · MAD2 · MAD 可用 · 单应用", field(session, "GPB"))
        assertTrue(session.warnings.any { it.contains("MAD2") && it.contains("矛盾") })
    }

    @Test
    fun reportsGpbWhenBlock3IsUnreadable() {
        val transport = FakeClassic(
            blocks = mapOf(0 to block0, 1 to madBlock1, 2 to madBlock2),
            openSectors = setOf(0)
        )
        val session = ReadSession(null)

        assertTrue(CampusClassicReader(transport, session, dualInterface = true).read())
        assertEquals("未读取（扇区 0 块 3 不可读）", field(session, "GPB"))
        assertTrue(session.warnings.any { it.contains("块 3（GPB）不可读") })
    }

    private fun field(session: ReadSession, label: String): String? =
        session.sourceIdentity?.fields?.firstOrNull { it.label == label }?.value

    private class FakeClassic(
        private val blocks: Map<Int, ByteArray>,
        private val openSectors: Set<Int>,
        private val sectors: Int = 16
    ) : MifareBlockTransport {
        val keysTried = mutableListOf<String>()
        var transceiveCalls = 0

        override val uidHex: String = "A1B2C3D4"
        override val tech: String = "IsoDep / NfcA / MifareClassic"
        override var timeoutMs: Int = 3000
        override val sectorCount: Int = sectors
        override val typeLabel: String = "MIFARE Classic"
        override val sak: Int = 0x28
        override val atqa: Int = 0x0004

        override fun connect() = Unit

        override fun close() = Unit

        override fun transceive(command: ByteArray): ByteArray {
            transceiveCalls++
            return ByteArray(0)
        }

        override fun authenticateSector(sector: Int, key: ByteArray, keyA: Boolean): Boolean {
            keysTried += Hex.string(key)
            return sector in openSectors
        }

        override fun readBlock(block: Int): ByteArray =
            blocks[block] ?: throw IllegalStateException("block $block unavailable")
    }
}
