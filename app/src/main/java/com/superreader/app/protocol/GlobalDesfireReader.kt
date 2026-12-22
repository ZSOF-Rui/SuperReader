package com.superreader.app.protocol

import com.superreader.app.model.CardApplication
import com.superreader.app.model.CardCategory
import com.superreader.app.model.CardField
import com.superreader.app.model.CardIdentity
import com.superreader.app.model.CardProtocol
import com.superreader.app.model.CardStatus

// Metrodroid DESFire 识别路径：GetVersion、GetApplicationIDs、SelectApplication、GetFileIDs。
// 全部为公开命令；不认证、不读受保护文件、不发送写命令。
class GlobalDesfireReader(
    private val channel: ApduChannel,
    private val session: ReadSession
) {
    data class VersionInfo(
        val hardware: ByteArray,
        val software: ByteArray,
        val production: ByteArray,
        val vendor: String,
        val type: String,
        val subtype: String,
        val version: String,
        val storage: String,
        val productionDate: String
    )

    fun read(): Boolean {
        if (channel.remainingMs() <= 0) return false
        val info = readVersion() ?: return false
        session.addRawHex("DESFIRE", CardProtocol.GLOBAL_TRANSIT, 0x60, 0, Hex.string(info.hardware), "GetVersion 硬件信息")
        session.addRawHex("DESFIRE", CardProtocol.GLOBAL_TRANSIT, 0x60, 1, Hex.string(info.software), "GetVersion 软件信息")
        session.addRawHex("DESFIRE", CardProtocol.GLOBAL_TRANSIT, 0x60, 2, Hex.string(info.production), "GetVersion 生产信息")

        val appIds = readApplicationIds()
        if (appIds.isNotEmpty()) {
            session.addRawHex(
                "DESFIRE",
                CardProtocol.GLOBAL_TRANSIT,
                0x6A,
                0,
                appIds.joinToString("") { "%06X".format(it) },
                "GetApplicationIDs"
            )
        }

        var entry = if (appIds.isNotEmpty()) {
            GlobalCardCatalog.matchDesfire(appIds.toSet())
                ?: appIds.firstNotNullOfOrNull(GlobalCardCatalog::matchDesfireProbe)
        } else null
        var matchedAppId = appIds.firstOrNull { id ->
            entry?.probes?.contains(id) == true
        }

        if (entry == null) {
            // GetApplicationIDs 在部分 EV1 上需要认证；SelectApplication 是免费命令，
            // 因此按公开应用 ID 逐个探测，避免因枚举失败漏掉可识别卡种。
            for (candidate in GlobalCardCatalog.desfireProbeIds()) {
                if (channel.remainingMs() <= 0) break
                if (selectApplication(candidate)) {
                    entry = GlobalCardCatalog.matchDesfireProbe(candidate)
                    matchedAppId = candidate
                    if (entry != null) break
                }
            }
        }

        val matched = entry ?: return false
        val card = matched.card
        val appId = matchedAppId ?: matched.probes.first()
        val files = readApplicationFiles(appId, card.title)
        session.markTransit()

        val fields = mutableListOf(
            CardField("芯片厂商", info.vendor),
            CardField("产品类型", info.type, mono = true),
            CardField("产品子类型", info.subtype, mono = true),
            CardField("芯片版本", info.version, mono = true),
            CardField("存储容量", info.storage),
            CardField("DESFire 应用 ID", "%06X".format(appId), mono = true)
        )
        session.addFieldIfValue(fields, "生产日期", info.productionDate)
        if (appIds.isNotEmpty()) {
            fields += CardField(
                "应用列表",
                appIds.joinToString(" / ") { "%06X".format(it) },
                mono = true
            )
        }
        if (files >= 0) {
            fields += CardField("公开文件", if (files == 0) "未列出" else "$files 个（仅文件 ID）")
        }
        fields += CardField(
            "读取范围",
            "GetVersion / 应用枚举 / 文件列表；未认证、未读受保护文件"
        )
        fields += CardField("解析状态", "已识别卡种；余额与交易解析待后续版本")

        val identity = CardIdentity(
            title = card.title,
            subtitle = card.subtitle,
            category = CardCategory.TRANSIT,
            number = channel.uidHex,
            numberLabel = "卡 UID",
            numberSensitive = false,
            issuer = card.issuer,
            city = card.city,
            country = card.country,
            cardType = card.cardType,
            status = CardStatus.UNKNOWN,
            protocols = listOf(CardProtocol.GLOBAL_TRANSIT),
            note = card.note,
            fields = fields
        )
        session.setTransitIdentity(identity, identity.title)
        session.addApplication(
            CardApplication(
                aid = "%06X".format(appId),
                label = card.title,
                protocol = CardProtocol.GLOBAL_TRANSIT,
                fields = listOf(
                    CardField("标准", "MIFARE DESFire", mono = true),
                    CardField("应用 ID", "%06X".format(appId), mono = true),
                    CardField("读取方式", "公开命令；未认证", mono = true)
                ),
                note = "Metrodroid DESFire 应用 ID 兼容"
            )
        )
        session.warnOnce(
            "已按 Metrodroid 公开应用 ID 识别 ${card.title}；本版本只读取公开应用/文件列表，" +
                "未尝试密钥，未解析余额与交易。"
        )
        return true
    }

    private fun readVersion(): VersionInfo? {
        val first = channel.transceive(
            byteArrayOf(0x90.toByte(), 0x60, 0x00, 0x00, 0x00),
            "DESFire GetVersion"
        )
        if (first.sw != 0x91AF || first.data.size < 6) return null
        val second = channel.transceive(
            byteArrayOf(0x90.toByte(), 0xAF.toByte(), 0x00, 0x00, 0x00),
            "DESFire GetVersion 2"
        )
        val third = channel.transceive(
            byteArrayOf(0x90.toByte(), 0xAF.toByte(), 0x00, 0x00, 0x00),
            "DESFire GetVersion 3"
        )

        val hardware = first.data
        val vendorId = hardware[0].toInt() and 0xFF
        val vendor = if (vendorId == 0x04) "NXP Semiconductor" else "未知（0x%02X）".format(vendorId)
        val type = "0x%02X".format(hardware[1].toInt() and 0xFF)
        val subtype = "0x%02X".format(hardware[2].toInt() and 0xFF)
        val version = "${hardware[3].toInt() and 0xFF}.${hardware[4].toInt() and 0xFF}"
        val storageCode = hardware[5].toInt() and 0xFF
        val storageBase = 1 shl (storageCode shr 1)
        val storage = if (storageCode and 1 == 1) {
            "$storageBase–${storageBase * 2} 字节"
        } else {
            "$storageBase 字节"
        }

        var productionDate = ""
        if (third.data.size >= 14) {
            val week = bcdByte(third.data[12])
            val year = bcdByte(third.data[13])
            if (week != null && year != null) productionDate = "20%02d 年第 %02d 周".format(year, week)
        }
        return VersionInfo(
            hardware = hardware,
            software = second.data,
            production = third.data,
            vendor = vendor,
            type = type,
            subtype = subtype,
            version = version,
            storage = storage,
            productionDate = productionDate
        )
    }

    private fun readApplicationIds(): List<Int> {
        val response = channel.transceive(
            byteArrayOf(0x90.toByte(), 0x6A, 0x00, 0x00, 0x00),
            "DESFire GetApplicationIDs"
        )
        if (!response.desfireOk()) return emptyList()
        return response.data.toList().chunked(3).mapNotNull { bytes ->
            if (bytes.size != 3) null else {
                ((bytes[0].toInt() and 0xFF) shl 16) or
                    ((bytes[1].toInt() and 0xFF) shl 8) or
                    (bytes[2].toInt() and 0xFF)
            }
        }
    }

    private fun selectApplication(appId: Int): Boolean {
        val command = byteArrayOf(
            0x90.toByte(), 0x5A, 0x00, 0x00, 0x03,
            (appId shr 16).toByte(), (appId shr 8).toByte(), appId.toByte(), 0x00
        )
        return channel.transceive(command, "DESFire SelectApplication %06X".format(appId)).desfireOk()
    }

    private fun readApplicationFiles(appId: Int, title: String): Int {
        if (!selectApplication(appId)) return -1
        val response = channel.transceive(
            byteArrayOf(0x90.toByte(), 0x6F, 0x00, 0x00, 0x00),
            "DESFire GetFileIDs"
        )
        if (!response.desfireOk()) return -1
        val fileIds = response.data.map { it.toInt() and 0xFF }.take(12)
        if (fileIds.isEmpty()) return 0
        session.addRawHex(
            "DESFIRE",
            CardProtocol.GLOBAL_TRANSIT,
            0x6F,
            appId,
            fileIds.joinToString("") { "%02X".format(it) },
            "$title 文件 ID"
        )
        fileIds.forEach { fileId ->
            if (channel.remainingMs() <= 0) return@forEach
            val settings = channel.transceive(
                byteArrayOf(0x90.toByte(), 0xF5.toByte(), 0x00, 0x00, 0x01, fileId.toByte(), 0x00),
                "DESFire GetFileSettings 文件 $fileId"
            )
            if (settings.desfireOk()) {
                session.addRawHex(
                    "DESFIRE",
                    CardProtocol.GLOBAL_TRANSIT,
                    0xF5,
                    fileId,
                    Hex.string(settings.data),
                    "$title 文件 $fileId 设置"
                )
            }
        }
        return fileIds.size
    }

    private fun ApduResponse.desfireOk(): Boolean = sw == 0x9000 || sw == 0x9100

    private fun bcdByte(value: Byte): Int? {
        val high = (value.toInt() shr 4) and 0x0F
        val low = value.toInt() and 0x0F
        if (high > 9 || low > 9) return null
        return high * 10 + low
    }
}
