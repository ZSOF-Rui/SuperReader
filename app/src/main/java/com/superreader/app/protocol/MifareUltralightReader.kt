package com.superreader.app.protocol

import com.superreader.app.model.ApduLogEntry
import com.superreader.app.model.CardApplication
import com.superreader.app.model.CardCategory
import com.superreader.app.model.CardField
import com.superreader.app.model.CardIdentity
import com.superreader.app.model.CardProtocol
import com.superreader.app.model.CardStatus

// NFSee 的 MIFARE Ultralight / NTAG 公开存储区读取。
// 只发送 GET_VERSION 与 READ，不尝试密码、PWD_AUTH、写页或克隆。
class MifareUltralightReader(
    private val transport: MifareUltralightTransport,
    private val session: ReadSession
) {
    fun read(): Boolean {
        val version = transceive(byteArrayOf(0x60), "GET_VERSION")
        if (version.size < 8) return false
        val parsed = parseVersion(version) ?: return false

        val dump = StringBuilder()
        var page = 0
        while (page < parsed.pageCount) {
            val command = byteArrayOf(0x30, (page and 0xFF).toByte())
            val block = transceive(command, "READ 页面 0x%02X".format(page))
            if (block.size < 16) break
            val pages = block.copyOfRange(0, 16)
            dump.append(Hex.string(pages))
            session.addRawHex(
                "MIFARE",
                CardProtocol.UNKNOWN,
                0x30,
                page,
                Hex.string(pages),
                "页面 0x%02X 起（4 页）".format(page)
            )
            page += 4
        }
        val memoryHex = dump.toString().take(parsed.realSize * 2)

        runCatching { transport.close() }
        val ndefRecords = SourceCardReader.readNdef(transport.tag)
        ndefRecords.forEachIndexed { index, record ->
            session.addRawHex(
                "NDEF",
                CardProtocol.UNKNOWN,
                0x4E44,
                index,
                record.payloadHex,
                "NDEF #${index + 1} ${record.summary}"
            )
        }

        val fields = mutableListOf(
            CardField("芯片厂商", parsed.vendor),
            CardField("产品类型", parsed.productType),
            CardField("产品子类型", parsed.productSubtype),
            CardField("版本", parsed.productVersion, mono = true),
            CardField("存储容量", parsed.storageLabel)
        )
        session.addFieldIfValue(fields, "产品型号", parsed.productName)
        fields += CardField("已读取", "${memoryHex.length / 2} 字节公开存储区")
        fields += CardField(
            "NDEF",
            if (ndefRecords.isEmpty()) "未发现或不可读" else "${ndefRecords.size} 条记录"
        )
        ndefRecords.forEachIndexed { index, record ->
            fields += CardField(
                "NDEF #${index + 1}",
                "${record.summary} · ${record.payloadPreview}",
                mono = true
            )
        }
        fields += CardField("读取范围", "GET_VERSION / READ；未尝试密码或写卡")

        val matched = GlobalCardCatalog.matchUltralight(Hex.bytes(memoryHex))
        if (matched != null) {
            session.markTransit()
            fields += CardField("识别依据", "Metrodroid 公开页面签名")
            fields += CardField("解析状态", "已识别卡种；余额与交易解析待后续版本")
            val identity = CardIdentity(
                title = matched.card.title,
                subtitle = matched.card.subtitle,
                category = CardCategory.TRANSIT,
                number = transport.uidHex,
                numberLabel = "UID",
                numberSensitive = false,
                issuer = matched.card.issuer,
                city = matched.card.city,
                country = matched.card.country,
                cardType = matched.card.cardType,
                status = CardStatus.UNKNOWN,
                protocols = listOf(CardProtocol.GLOBAL_TRANSIT),
                note = matched.card.note,
                fields = fields
            )
            session.setTransitIdentity(identity, identity.title)
            session.addApplication(
                CardApplication(
                    aid = "MIFARE",
                    label = matched.card.title,
                    protocol = CardProtocol.GLOBAL_TRANSIT,
                    fields = listOf(
                        CardField("标准", parsed.productType, mono = true),
                        CardField("读取方式", "GET_VERSION / READ 公开页面", mono = true),
                        CardField("识别依据", "Metrodroid 页面签名", mono = true)
                    ),
                    note = "Metrodroid Ultralight 页面签名兼容"
                )
            )
            session.warnOnce(
                "已按 Metrodroid 公开页面签名识别 ${matched.card.title}；" +
                    "只读公开页面，未尝试密码，余额与交易解析待后续版本。"
            )
        } else {
            session.setSourceIdentity(
                CardIdentity(
                    title = parsed.productName.ifBlank { "MIFARE Ultralight / NTAG" },
                    subtitle = "仅公开存储区 · 未尝试密码",
                    category = CardCategory.SOURCE,
                    number = transport.uidHex,
                    numberLabel = "UID",
                    numberSensitive = false,
                    cardType = "NFC 标签 · 仅源数据",
                    status = CardStatus.UNKNOWN,
                    protocols = emptyList(),
                    note = "NFSee 的 Ultralight/NTAG 公开信息路径：读取芯片版本与可读存储区，" +
                        "不尝试 PWD_AUTH、不写页、不克隆、不上传。",
                    fields = fields
                )
            )
            session.warnOnce("仅读取 Ultralight/NTAG 公开存储区；未尝试密码、写卡或克隆。")
        }
        return true
    }

    private fun transceive(command: ByteArray, note: String): ByteArray {
        val result = runCatching { transport.transceive(command) }.getOrNull()
        session.extraLogs += ApduLogEntry(
            command = Hex.string(command),
            response = result?.let(Hex::string) ?: "读取失败",
            note = note
        )
        return result ?: ByteArray(0)
    }

    data class Version(
        val vendor: String,
        val productType: String,
        val productSubtype: String,
        val productVersion: String,
        val productName: String,
        val storageLabel: String,
        val realSize: Int
    ) {
        val pageCount: Int get() = realSize / 4
    }

    companion object {
        fun parseVersion(version: ByteArray): Version? {
            if (version.size < 8) return null
            val vendorId = version[0].toInt() and 0xFF
            val vendor = if (vendorId == 0x04) "NXP Semiconductor" else "未知（0x%02X）".format(vendorId)
            val type = version[1].toInt() and 0xFF
            val subtype = version[2].toInt() and 0xFF
            val major = version[3].toInt() and 0xFF
            val minor = version[4].toInt() and 0xFF
            val storageCode = version[5].toInt() and 0xFF

            val base = 1 shl (storageCode shr 1)
            var realSize = base
            var storageLabel = if ((storageCode and 1) == 1) {
                "$base–${base * 2} 字节"
            } else {
                "$base 字节"
            }
            var productType = "未知"
            var productName = ""
            var productVersion = "$major.$minor"

            when (type) {
                0x03 -> {
                    productType = "MIFARE Ultralight"
                    if (major == 0x01) productVersion = "EV1 · $minor"
                }
                0x04 -> {
                    productType = "NTAG"
                    if (subtype == 0x02) {
                        when (storageCode) {
                            0x0F -> { productName = "NTAG213"; realSize = 45 * 4 }
                            0x11 -> { productName = "NTAG215"; realSize = 135 * 4 }
                            0x13 -> { productName = "NTAG216"; realSize = 231 * 4 }
                        }
                        if (productName.isNotBlank()) storageLabel = "$realSize 字节"
                    }
                }
            }

            val productSubtype = when (subtype) {
                0x01 -> "17 pF"
                0x02 -> "50 pF"
                else -> "0x%02X".format(subtype)
            }
            return Version(
                vendor = vendor,
                productType = productType,
                productSubtype = productSubtype,
                productVersion = productVersion,
                productName = productName,
                storageLabel = storageLabel,
                realSize = realSize
            )
        }
    }
}
