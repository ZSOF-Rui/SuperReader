package com.superreader.app.protocol

import android.nfc.Tag
import android.nfc.tech.Ndef
import com.superreader.app.model.CardCategory
import com.superreader.app.model.CardField
import com.superreader.app.model.CardIdentity
import com.superreader.app.model.CardProtocol
import com.superreader.app.model.CardStatus
import com.superreader.app.model.RawFile
import com.superreader.app.model.ReadReport

data class NdefRecordInfo(
    val tnf: Int,
    val typeHex: String,
    val payloadSize: Int,
    val payloadHex: String,
    val truncated: Boolean = false
) {
    val summary: String
        get() = "TNF=$tnf · TYPE=${typeHex.ifBlank { "—" }} · $payloadSize B" +
            if (truncated) "（已截断）" else ""

    val payloadPreview: String
        get() = if (payloadHex.length <= PREVIEW_CHARS) payloadHex else payloadHex.take(PREVIEW_CHARS) + "…"

    private companion object {
        const val PREVIEW_CHARS = 160
    }
}

object SourceCardReader {
    private const val NDEF_SFI = 0x4E44
    private const val MAX_PAYLOAD_BYTES = 512

    fun readNdef(tag: Tag?): List<NdefRecordInfo> {
        val ndef = tag?.let { runCatching { Ndef.get(it) }.getOrNull() } ?: return emptyList()
        return try {
            ndef.connect()
            ndef.ndefMessage?.records.orEmpty().map { record ->
                val payload = record.payload ?: ByteArray(0)
                val type = record.type ?: ByteArray(0)
                val stored = payload.copyOfRange(0, minOf(payload.size, MAX_PAYLOAD_BYTES))
                NdefRecordInfo(
                    tnf = record.tnf.toInt(),
                    typeHex = Hex.string(type),
                    payloadSize = payload.size,
                    payloadHex = Hex.string(stored),
                    truncated = payload.size > stored.size
                )
            }
        } catch (_: Throwable) {
            emptyList()
        } finally {
            runCatching { ndef.close() }
        }
    }

    fun buildIdentity(
        uid: String?,
        tech: String,
        records: List<NdefRecordInfo>,
        noteSuffix: String? = null
    ): CardIdentity {
        val techText = tech.ifBlank { "NFC" }
        val fields = buildList {
            if (!uid.isNullOrBlank()) add(CardField("UID", uid, mono = true))
            add(CardField("射频技术", techText))
            add(
                CardField(
                    "NDEF",
                    if (records.isEmpty()) "未发现或不可读" else "${records.size} 条记录"
                )
            )
            records.forEachIndexed { index, record ->
                add(
                    CardField(
                        "NDEF #${index + 1}",
                        "${record.summary} · ${record.payloadPreview}",
                        mono = true
                    )
                )
            }
            add(CardField("读取范围", "UID / NDEF / 公开技术参数；受保护扇区不读取"))
        }
        return CardIdentity(
            title = "门禁 / 校园 / 会员卡",
            subtitle = "仅源数据 · 不读取受保护扇区",
            category = CardCategory.SOURCE,
            number = uid,
            numberLabel = "UID",
            numberSensitive = false,
            issuer = null,
            city = null,
            country = null,
            cardType = "非接触卡 · 仅源数据",
            status = CardStatus.UNKNOWN,
            protocols = emptyList(),
            note = "这类卡常见于门禁、校园卡、会员卡与 NFC 标签。本应用只显示 UID 与 NDEF 原文，" +
                "不解析业务含义；MIFARE Classic / DESFire 的受保护扇区需要密钥，" +
                "本应用不做密钥破解，也不写卡或克隆。" + (noteSuffix ?: ""),
            fields = fields
        )
    }

    fun buildReport(tag: Tag, clock: () -> Long = System::currentTimeMillis): ReadReport {
        val uid = tag.id?.let(Hex::string).orEmpty()
        val tech = tag.techList
            .map { it.substringAfterLast('.') }
            .joinToString(" / ")
        val records = readNdef(tag)
        val identity = buildIdentity(uid, tech, records)
        val rawFiles = records.mapIndexed { index, record ->
            RawFile(
                aid = "NDEF",
                protocol = CardProtocol.UNKNOWN,
                sfi = NDEF_SFI,
                record = index,
                hex = record.payloadHex,
                note = "NDEF #${index + 1} ${record.summary}"
            )
        }
        return ReadReport(
            uid = uid,
            tech = tech,
            scannedAtEpochMs = clock(),
            identity = identity,
            rawFiles = rawFiles,
            warnings = listOf("仅读取 UID / NDEF 等公开源数据；未尝试密钥、写卡或克隆。")
        )
    }
}
