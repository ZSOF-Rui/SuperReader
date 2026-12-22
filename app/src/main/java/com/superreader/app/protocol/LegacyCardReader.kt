package com.superreader.app.protocol

import com.superreader.app.model.CardApplication
import com.superreader.app.model.CardCategory
import com.superreader.app.model.CardField
import com.superreader.app.model.CardIdentity
import com.superreader.app.model.CardProtocol
import com.superreader.app.model.CardStatus
import com.superreader.app.model.TransactionInfo
import com.superreader.app.model.WalletInfo
import com.superreader.app.model.statusFor

// NFSee 的校园卡 / 二代身份证 / DESFire 版本路径。全部只读，不发送 PIN、密钥或写卡命令。
class LegacyCardReader(
    private val channel: ApduChannel,
    private val session: ReadSession
) {
    fun readCampus(): Boolean {
        if (!isTypeB()) return false
        val select = channel.selectAid(CityUnionReader.AID, "探测清华校园卡（CityUnion）")
        if (!select.ok) return false
        val extension = channel.readBinary(0x16, 0, 0x26, "读取校园卡扩展信息")
        if (!extension.ok || extension.data.size < 38) return false

        val name = gbk(extension.data, 0, 20)
        if (name.isBlank() || name.none { it.code in CJK_RANGE }) return false
        val studentNumber = gbk(extension.data, 28, 38)
            .filter { it.isLetterOrDigit() || it == '-' }
        // 清华学号为 8–12 位数字；这条约束避免把普通 CityUnion 卡的持卡人姓名误认成校园卡。
        if (studentNumber.length !in 8..12 || !studentNumber.all { it.isDigit() }) return false

        session.markTransit()
        session.addRaw(CityUnionReader.AID, CardProtocol.LOCAL_TRANSIT, 0, 0, select.data, "FCI")
        session.addRaw(CityUnionReader.AID, CardProtocol.LOCAL_TRANSIT, 0x16, 0, extension.data, "校园卡扩展信息")

        var internalNumber: String? = null
        var dueDate: String? = null
        var writtenDueDate: String? = null
        if (channel.selectFile("3F00").ok) {
            val info = channel.readBinary(0x15, 0, 0x21, "读取校园卡内部信息")
            if (info.ok && info.data.size >= 18) {
                session.addRaw(CityUnionReader.AID, CardProtocol.LOCAL_TRANSIT, 0x15, 0, info.data, "校园卡内部信息")
                internalNumber = Hex.string(info.data.copyOfRange(6, 10))
                    .takeIf { it.any { ch -> ch != '0' } }
                dueDate = shortDate(Hex.string(info.data.copyOfRange(12, 15)))
                writtenDueDate = shortDate(Hex.string(info.data.copyOfRange(15, 18)))
            }
        }

        val balanceResponse = channel.electronicWalletBalance(
            note = "查询清华校园卡余额",
            usage = 1
        )
        val balance = balanceResponse.takeIf { it.ok }?.let {
            session.addRaw(CityUnionReader.AID, CardProtocol.LOCAL_TRANSIT, 0, 0, it.data, "电子钱包余额")
            TransitParsing.parseWalletBalance(it.data)
        }

        val transactions = mutableListOf<TransactionInfo>()
        for (record in 1..10) {
            if (channel.remainingMs() <= 0) break
            val response = channel.readRecord(0x18, record, le = 0x17, note = "读取校园卡交易记录 #$record")
            if (!response.ok || response.data.isEmpty()) break
            if (response.data.all { it.toInt() == 0 }) break
            session.addRaw(CityUnionReader.AID, CardProtocol.LOCAL_TRANSIT, 0x18, record, response.data, "交易记录（原始）")
            TransitParsing.parseFareRecord(
                data = response.data,
                protocol = CardProtocol.LOCAL_TRANSIT,
                sfi = 0x18,
                index = record,
                cardCityCode = null,
                db = null
            )?.takeIf { it.date.isNotBlank() && it.time.isNotBlank() }?.let { transactions += it }
        }
        transactions.forEach(session::addTransaction)
        if (transactions.isEmpty()) {
            session.warnOnce("清华校园卡未读取到可解析的交易记录（实验）")
        }

        val fields = mutableListOf<CardField>()
        fields += CardField("姓名", name)
        fields += CardField("学号", studentNumber, mono = true)
        session.addFieldIfValue(fields, "内部编号", internalNumber, mono = true)
        session.addFieldIfValue(fields, "芯片到期", dueDate)
        session.addFieldIfValue(fields, "卡面到期", writtenDueDate)
        fields += CardField("芯片应用", "校园卡 · CityUnion 扩展")

        val identity = CardIdentity(
            title = "清华大学校园卡",
            subtitle = "校园卡 · 北京市",
            category = CardCategory.TRANSIT,
            number = studentNumber,
            numberLabel = "学号",
            numberSensitive = true,
            issuer = "清华大学",
            city = "北京",
            province = "北京市",
            validTo = dueDate,
            cardType = "校园卡 · CityUnion 扩展",
            status = statusFor(dueDate),
            protocols = listOf(CardProtocol.LOCAL_TRANSIT),
            note = "实验功能：按 NFSee 的清华校园卡扩展读取姓名、学号、余额与交易；未在真卡上验收。",
            fields = fields
        )
        session.setTransitIdentity(identity, identity.title)

        if (balance != null) {
            session.addWallet(
                WalletInfo(
                    label = "校园卡余额",
                    balanceCents = balance,
                    protocol = CardProtocol.LOCAL_TRANSIT,
                    note = "实验读取，按分换算",
                    source = "BALANCE CHECK 80 5C 00 01 04"
                )
            )
        }

        session.addApplication(
            CardApplication(
                aid = CityUnionReader.AID,
                label = "清华校园卡",
                protocol = CardProtocol.LOCAL_TRANSIT,
                fields = listOf(
                    CardField("标准", "CityUnion 扩展（NFSee）", mono = true),
                    CardField("余额命令", "80 5C 00 01 04", mono = true),
                    CardField("交易记录", "00 B2 nn C4 17", mono = true)
                ),
                note = "校园卡扩展读取，不写卡"
            )
        )
        return true
    }

    fun readChinaId(): Boolean {
        if (!isTypeB()) return false
        val serial = channel.transceive(
            byteArrayOf(0x00, 0x36, 0x00, 0x00, 0x08),
            "读取二代身份证芯片序列号"
        )
        if (!serial.ok || serial.data.size < 8) return false
        if (serial.data.copyOfRange(0, 8).all { it.toInt() == 0 }) return false

        val select = channel.selectDfName("6002", "选择二代身份证管理文件")
        if (!select.ok) return false
        val read = channel.transceive(
            byteArrayOf(0x80.toByte(), 0xB0.toByte(), 0x00, 0x00, 0x20),
            "读取二代身份证管理号"
        )
        if (!read.ok || read.data.size < 16) return false
        val management = Hex.string(read.data.copyOfRange(0, 16))
        if (management.all { it == '0' } || management.all { it == 'F' }) return false

        val guid = Hex.string(serial.data.copyOfRange(0, 8))
        session.addRawHex("6002", CardProtocol.UNKNOWN, 0, 0, Hex.string(read.data), "二代身份证管理号")
        session.setSourceIdentity(
            CardIdentity(
                title = "居民身份证（二代）",
                subtitle = "仅读取芯片 GUID 与管理号",
                category = CardCategory.SOURCE,
                number = guid,
                numberLabel = "芯片 GUID",
                numberSensitive = false,
                cardType = "居民身份证 · 仅源数据",
                status = CardStatus.UNKNOWN,
                protocols = emptyList(),
                note = "本应用只读取二代身份证芯片的 GUID 与管理号，不读取姓名、住址、照片，" +
                    "不做身份证解码、不写卡、不上传。",
                fields = listOf(
                    CardField("芯片 GUID", guid, mono = true),
                    CardField("管理号", management, mono = true),
                    CardField("读取范围", "GUID / 管理号；未读取个人资料")
                )
            )
        )
        session.warnOnce("二代身份证仅显示 GUID 与管理号；未读取姓名、住址或照片。")
        return true
    }

    fun readDesfire(): Boolean {
        val first = channel.transceive(
            byteArrayOf(0x90.toByte(), 0x60, 0x00, 0x00, 0x00),
            "DESFire GetVersion"
        )
        if (first.sw != 0x91AF || first.data.size < 6) return false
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

        var production = ""
        if (third.data.size >= 14) {
            val week = bcdByte(third.data[12])
            val year = bcdByte(third.data[13])
            if (week != null && year != null) production = "20%02d 年第 %02d 周".format(year, week)
        }

        session.addRaw("DESFire", CardProtocol.UNKNOWN, 0, 0, hardware, "GetVersion 硬件信息")
        session.addRaw("DESFire", CardProtocol.UNKNOWN, 0, 1, second.data, "GetVersion 软件信息")
        session.addRaw("DESFire", CardProtocol.UNKNOWN, 0, 2, third.data, "GetVersion 生产信息")

        runCatching { channel.close() }
        val ndefRecords = SourceCardReader.readNdef(channel.tag)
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
            CardField("芯片厂商", vendor),
            CardField("产品类型", type, mono = true),
            CardField("产品子类型", subtype, mono = true),
            CardField("版本", version, mono = true),
            CardField("存储容量", storage),
            CardField(
                "NDEF",
                if (ndefRecords.isEmpty()) "未发现或不可读" else "${ndefRecords.size} 条记录"
            )
        )
        session.addFieldIfValue(fields, "生产日期", production)
        ndefRecords.forEachIndexed { index, record ->
            fields += CardField(
                "NDEF #${index + 1}",
                "${record.summary} · ${record.payloadPreview}",
                mono = true
            )
        }
        fields += CardField("读取范围", "公开版本信息 / NDEF；未读取应用数据或密钥")

        session.setSourceIdentity(
            CardIdentity(
                title = "MIFARE DESFire",
                subtitle = "仅公开版本信息",
                category = CardCategory.SOURCE,
                number = channel.uidHex,
                numberLabel = "UID",
                numberSensitive = false,
                cardType = "MIFARE DESFire · 仅源数据",
                status = CardStatus.UNKNOWN,
                protocols = emptyList(),
                note = "本应用只读取 DESFire 的公开版本信息，不读取受密钥保护的应用数据，" +
                    "不尝试密钥、不写卡、不上传。",
                fields = fields
            )
        )
        session.warnOnce("DESFire 仅显示公开版本信息；未读取应用数据，也未尝试密钥。")
        return true
    }

    private fun isTypeB(): Boolean =
        channel.tech.contains("NfcB", ignoreCase = true)

    private fun gbk(data: ByteArray, start: Int, end: Int): String {
        if (end > data.size) return ""
        val slice = data.copyOfRange(start, end)
        val cut = slice.indexOfFirst { it.toInt() == 0 }
        val bytes = if (cut >= 0) slice.copyOfRange(0, cut) else slice
        return runCatching { String(bytes, charset("GBK")).trim() }.getOrDefault("")
    }

    private fun shortDate(hex: String): String? {
        if (hex.length != 6 || !hex.all { it.isDigit() }) return null
        return "20${hex.substring(0, 2)}-${hex.substring(2, 4)}-${hex.substring(4, 6)}"
    }

    private fun bcdByte(value: Byte): Int? {
        val high = (value.toInt() shr 4) and 0x0F
        val low = value.toInt() and 0x0F
        if (high > 9 || low > 9) return null
        return high * 10 + low
    }

    private companion object {
        val CJK_RANGE = 0x4E00..0x9FFF
    }
}
