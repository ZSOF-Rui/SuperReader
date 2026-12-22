package com.superreader.app.protocol

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CardKeyStoreTest {
    @Test
    fun normalizesEveryCommonKeyNotation() {
        val expected = "A0A1A2A3A4A5"
        assertEquals(expected, CardKeyStore.normalize("a0a1a2a3a4a5"))
        assertEquals(expected, CardKeyStore.normalize("A0 A1 A2 A3 A4 A5"))
        assertEquals(expected, CardKeyStore.normalize("A0:A1:A2:A3:A4:A5"))
        assertEquals(expected, CardKeyStore.parse("Key A: a0-a1-a2-a3-a4-a5").single().hex)
    }

    @Test
    fun rejectsKeysThatAreNotSixBytes() {
        assertNull(CardKeyStore.normalize("A0A1A2A3A4"))
        assertNull(CardKeyStore.normalize("A0A1A2A3A4Z5"))
        assertNull(CardKeyStore.normalize(""))
    }

    @Test
    fun keepsLabelSeparateFromKeyAndSkipsComments() {
        val entries = CardKeyStore.parse(
            """
            # 宿舍楼门禁
            A0A1A2A3A4A5 宿管扇区
            图书馆: 112233445566
            // 注释行
            """.trimIndent()
        )
        assertEquals(2, entries.size)
        assertEquals("A0A1A2A3A4A5", entries[0].hex)
        assertEquals("宿管扇区", entries[0].label)
        assertEquals("112233445566", entries[1].hex)
        assertEquals("图书馆", entries[1].label)
    }

    @Test
    fun dropsDuplicateKeysWithinOneImport() {
        val entries = CardKeyStore.parse("A0A1A2A3A4A5 第一次\nA0A1A2A3A4A5 第二次")
        assertEquals(1, entries.size)
    }

    @Test
    fun importedKeysComeAfterPublicKeysAndAreDeduplicated() {
        val extra = CardKeyStore.keys(
            listOf(
                CardKeyStore.Entry("出厂默认", "FFFFFFFFFFFF"),
                CardKeyStore.Entry("宿管扇区", "ABCDEF012345"),
                CardKeyStore.Entry("食堂", "112233445566")
            )
        )
        val keys = PublicKeyLibrary.forCard(extra)
        val hexes = keys.map { it.hex }
        assertEquals(PublicKeyLibrary.MIFARE_CLASSIC.size + 2, hexes.size)
        assertEquals(hexes.distinct(), hexes)
        assertEquals("112233445566", hexes.last())
        assertEquals("本机导入（仅用于读取自己的卡）", keys.last().source)
    }

    @Test
    fun withoutImportsTheListIsTheBuiltInOne() {
        assertEquals(PublicKeyLibrary.MIFARE_CLASSIC, PublicKeyLibrary.forCard(emptyList()))
    }
}
