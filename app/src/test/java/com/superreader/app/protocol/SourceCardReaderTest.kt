package com.superreader.app.protocol

import com.superreader.app.model.CardCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SourceCardReaderTest {
    @Test
    fun buildsUidOnlyIdentity() {
        val identity = SourceCardReader.buildIdentity(
            uid = "04AABBCCDD",
            tech = "NfcA / Ndef",
            records = emptyList(),
            noteSuffix = "FeliCa 卡仅显示 IDm 与可读的 NDEF 源数据。"
        )

        assertEquals("门禁 / 校园 / 会员卡", identity.title)
        assertEquals(CardCategory.SOURCE, identity.category)
        assertTrue(identity.protocols.isEmpty())
        assertEquals("04AABBCCDD", identity.number)
        assertEquals("UID", identity.numberLabel)
        assertFalse(identity.numberSensitive)
        assertTrue(identity.note.orEmpty().contains("不做密钥破解"))
        assertTrue(identity.note.orEmpty().contains("FeliCa 卡仅显示 IDm"))
        assertTrue(identity.fields.any { it.label == "UID" && it.value == "04AABBCCDD" })
        assertTrue(identity.fields.any { it.label == "射频技术" && it.value == "NfcA / Ndef" })
        assertTrue(identity.fields.any { it.label == "NDEF" && it.value.contains("未发现") })
        assertTrue(identity.fields.any { it.label == "读取范围" })
    }

    @Test
    fun handlesMissingUid() {
        val identity = SourceCardReader.buildIdentity(null, "", emptyList())

        assertNull(identity.number)
        assertTrue(identity.fields.none { it.label == "UID" })
        assertTrue(identity.fields.any { it.label == "射频技术" && it.value == "NFC" })
    }

    @Test
    fun listsNdefRecordsWithTruncation() {
        val record = NdefRecordInfo(
            tnf = 1,
            typeHex = "54",
            payloadSize = 600,
            payloadHex = "41".repeat(512),
            truncated = true
        )

        assertTrue(record.summary.contains("TNF=1"))
        assertTrue(record.summary.contains("600 B"))
        assertTrue(record.summary.contains("已截断"))
        assertEquals(161, record.payloadPreview.length)

        val identity = SourceCardReader.buildIdentity("04AABBCCDD", "NfcA / Ndef", listOf(record))
        assertTrue(identity.fields.any { it.label == "NDEF" && it.value.contains("1 条记录") })
        assertTrue(identity.fields.any { it.label == "NDEF #1" && it.value.contains("TNF=1") })
    }

    @Test
    fun unknownIsoDepCardFallsBackToSourceData() {
        val transport = FakeCardTransport()
        val report = CardReader(
            transport,
            Fixtures.database,
            experimental = true
        ).read()

        assertEquals(CardCategory.SOURCE, report.identity.category)
        assertEquals("门禁 / 校园 / 会员卡", report.identity.title)
        assertEquals("04A1B2C3D4E5F6", report.identity.number)
        assertTrue(report.identity.protocols.isEmpty())
        assertTrue(report.wallets.isEmpty())
        assertTrue(report.transactions.isEmpty())
        assertTrue(report.warnings.any { it.contains("仅显示 UID / NDEF") })
        assertFalse(report.warnings.any { it.contains("未识别到已知") })
        assertFalse(report.identity.fields.any { it.label == "制卡时间" })
    }
}
