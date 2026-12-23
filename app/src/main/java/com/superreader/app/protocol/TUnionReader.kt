package com.superreader.app.protocol

import com.superreader.app.BuildConfig
import com.superreader.app.model.CardApplication
import com.superreader.app.model.CardField
import com.superreader.app.model.CardIdentity
import com.superreader.app.model.CardProtocol
import com.superreader.app.model.CardStatus
import com.superreader.app.model.TransactionDirection
import com.superreader.app.model.TransactionInfo
import com.superreader.app.model.WalletInfo
import com.superreader.app.model.statusFor

class TUnionReader(
    private val channel: ApduChannel,
    private val session: ReadSession,
    // 0x16 是持卡人姓名与证件号，只在开发版和实验室版读取；预览版的 DEV=true，不能拿它当开关。
    private val readCardholder: Boolean = BuildConfig.EDITION == "dev" || BuildConfig.LAB
) {
    private var epCardName: String? = null
    private var epCityCode: String? = null
    private var extensionWalletLabel: String? = null
    private var extensionWalletRawLabel: String? = null

    fun read() {
        readEp()
        readEc()
        applyExtensionWalletInfo()
    }

    private fun readEp() {
        val select = channel.selectAid(EP_AID)
        if (!select.ok) return
        session.markTransit()
        val nodes = runCatching { BerTlv.parse(select.data) }.getOrDefault(emptyList())
        val label = nodes.let { BerTlv.first(it, 0x50) }?.let(Hex::ascii)
            ?.takeIf { it.isNotBlank() } ?: "T-Union EP"
        session.addRaw(EP_AID, CardProtocol.T_UNION, 0, 0, select.data, "FCI")

        val info = readFile(0x15)
        if (info != null) session.addRaw(EP_AID, CardProtocol.T_UNION, 0x15, 0, info, "发卡信息")

        val management = readFile(0x17)
        if (management != null) session.addRaw(EP_AID, CardProtocol.T_UNION, 0x17, 0, management, "管理信息")

        val cardholder = if (readCardholder) readFile(0x16) else null
        if (cardholder != null) {
            session.addRaw(EP_AID, CardProtocol.T_UNION, 0x16, 0, cardholder, "持卡人基本信息")
        }

        var balance: Long? = null
        val balanceResponse = channel.electronicWalletBalance()
        if (balanceResponse.ok) {
            balance = TransitParsing.parseWalletBalance(balanceResponse.data)
            session.addRaw(EP_AID, CardProtocol.T_UNION, 0, 0, balanceResponse.data, "电子钱包余额")
        }

        var latestTravelCity = ""
        var latestTime = ""
        var latestBalance: Long? = null
        val managementCity = management?.takeIf { it.size >= 8 }?.let { Hex.string(it.copyOfRange(6, 8)) }
            ?.takeIf { it.any { ch -> ch != '0' } }
        val journeys = mutableListOf<TransactionInfo>()
        var zeroJourneyStreak = 0
        for (record in 1..30) {
            if (channel.remainingMs() <= 0) break
            val response = channel.readRecord(0x1E, record)
            if (!response.ok) break
            val data = response.data
            if (data.isEmpty()) break
            session.addRaw(EP_AID, CardProtocol.T_UNION, 0x1E, record, data, "旅程记录")
            if (data.size < 32 || data.all { it.toInt() == 0 }) {
                zeroJourneyStreak++
                if (zeroJourneyStreak >= 2) break
                continue
            }
            zeroJourneyStreak = 0

            val timestamp = TransitParsing.bcd(data, 25, 32)
            if (timestamp > latestTime) {
                latestTime = timestamp
                TransitParsing.journeyUsageCity(data, session.db)?.let { latestTravelCity = it }
                latestBalance = Hex.long(data.copyOfRange(21, 25))
            }
            TransitParsing.parseJourneyRecord(
                data = data,
                db = session.db,
                index = record,
                cardCityCode = managementCity
            )?.let { journeys += it }
        }

        // 0x18 本身没有乘车城市字段；只能依靠同终端 1E 旅程或终端城市前缀，
        // 0x17 发卡城市及“最近一次乘车城市”都不能当成这笔消费的实际城市。
        val fareCityCode: String? = null
        // 18 消费记录里没有线路站点字段，只有同一台终端、同一时间的 1E 旅程记录能给出来，
        // 所以按终端号建索引；进站记录不算，它对应的是另一台闸机。
        val journeysByTerminal = journeys
            .filter { !it.terminal.isNullOrBlank() && it.direction != TransactionDirection.ENTRY }
            .associateBy { it.terminal.orEmpty() }
        val fareRecords = mutableListOf<TransactionInfo>()
        var zeroFareStreak = 0
        for (record in 1..30) {
            if (channel.remainingMs() <= 0) break
            val response = channel.readRecord(0x18, record, le = 0x17)
            if (!response.ok) break
            val data = response.data
            if (data.isEmpty()) break
            session.addRaw(EP_AID, CardProtocol.T_UNION, 0x18, record, data, "消费记录")
            if (data.all { it.toInt() == 0 }) {
                zeroFareStreak++
                if (zeroFareStreak >= 2) break
                continue
            }
            zeroFareStreak = 0
            TransitParsing.parseFareRecord(
                data = data,
                protocol = CardProtocol.T_UNION,
                sfi = 0x18,
                index = record,
                cardCityCode = fareCityCode,
                db = session.db,
                journeyByTerminal = journeysByTerminal
            )?.let { fareRecords += it }
        }

        var extensionRecords = 0
        for (record in 1..6) {
            if (channel.remainingMs() <= 0) break
            val response = channel.readRecord(0x1A, record)
            if (!response.ok || response.data.isEmpty()) break
            if (response.data.all { it.toInt() == 0 }) break
            session.addRaw(EP_AID, CardProtocol.T_UNION, 0x1A, record, response.data, "行业扩展记录")
            extensionRecords++
        }

        if (balance == null) balance = latestBalance

        // 0x15 发卡信息前 4 字节是 8 位发卡机构 BCD，之后是应用类型/版本与序列号；
        // 早期实现取 8 字节会把后面填充的 FF 一并显示成发卡机构。
        val issuerHex = info?.takeIf { it.size >= 4 }?.let { Hex.string(it.copyOfRange(0, 4)) }
        val sequence = info?.takeIf { it.size >= 20 }?.let { infoValue(it, 10, 20) }
        val number = sequence?.let { seq ->
            val bcd = Hex.bcd(seq)
            when {
                bcd.isNotEmpty() -> bcd.trimStart('0').ifBlank { bcd }
                else -> Hex.string(seq).trimStart('0').ifBlank { Hex.string(seq) }
            }
        }
        val name = session.db?.cardName(number)
        val issuerCity = session.db?.city("TU", managementCity)
            ?: session.db?.issuerPlace(number)
        val city = issuerCity?.name
        val province = issuerCity?.province
        val validFrom = info?.takeIf { it.size >= 24 }?.let { infoValue(it, 20, 24) }?.let(Hex::bcd)
            ?.takeIf { it.length == 8 }?.let(TransitParsing::formatDate)
        val validTo = info?.takeIf { it.size >= 28 }?.let { infoValue(it, 24, 28) }?.let(Hex::bcd)
            ?.takeIf { it.length == 8 }?.let(TransitParsing::formatDate)
        val kindCode = management?.getOrNull(10)?.toInt()?.and(0xFF)
        val interop = management?.takeIf { it.size >= 10 }?.let { infoValue(it, 8, 10) }?.let(Hex::string)
        val appType = info?.getOrNull(8)?.toInt()?.and(0xFF)
        val appVersion = info?.getOrNull(9)?.toInt()?.and(0xFF)
        val provinceCode = management?.takeIf { it.size >= 6 }?.let { Hex.string(it.copyOfRange(4, 6)) }
        val countryCode = management?.takeIf { it.size >= 4 }?.let { Hex.string(it.copyOfRange(0, 4)) }

        val fields = mutableListOf<CardField>()
        session.addFieldIfValue(fields, "发卡机构标识", issuerHex, mono = true)
        session.addFieldIfValue(fields, "城市代码", managementCity, mono = true)
        session.addFieldIfValue(fields, "省级代码", provinceCode, mono = true)
        session.addFieldIfValue(fields, "国际代码", countryCode, mono = true)
        session.addFieldIfValue(fields, "互通卡种", interop?.takeIf { it != "0000" }, mono = true)
        session.addFieldIfValue(fields, "卡种代码", kindCode?.takeIf { it != 0 }?.let { "0x%02X".format(it) }, mono = true)
        session.addFieldIfValue(fields, "应用类型", appType?.let { "0x%02X".format(it) }, mono = true)
        session.addFieldIfValue(fields, "应用版本", appVersion?.let { "0x%02X".format(it) }, mono = true)
        session.addFieldIfValue(fields, "应用序列号", sequence?.let(Hex::string), mono = true)
        session.addFieldIfValue(fields, "应用生效", validFrom)
        session.addFieldIfValue(fields, "应用失效", validTo)
        session.addFieldIfValue(fields, "行业扩展记录", extensionRecords.takeIf { it > 0 }?.let { "$it 条（0x1A）" })
        if (cardholder != null) {
            val holder = TUnionCardholder.parse(cardholder)
            session.addFieldIfValue(fields, "持卡人姓名", holder?.name)
            session.addFieldIfValue(fields, "证件类型", holder?.idType?.let { "0x%02X".format(it) }, mono = true)
            session.addFieldIfValue(fields, "证件号码（脱敏）", holder?.idNumber?.let(Hex::maskNumber), mono = true)
            session.addFieldIfValue(fields, "0x16 卡类型", holder?.cardType?.let { "0x%02X".format(it) }, mono = true)
            session.addFieldIfValue(fields, "0x16 职工标识", holder?.employeeFlag?.let { "0x%02X".format(it) }, mono = true)
            session.addFieldIfValue(fields, "持卡人文件", "${cardholder.size} 字节（0x16，仅本机验证）")
        }
        fields += CardField("芯片应用", "交通联合 · 电子钱包 EP")

        epCardName = name
        epCityCode = managementCity
        if (extensionRecords > 0) {
            session.warnOnce("卡内发现 $extensionRecords 条行业扩展记录（0x1A），格式由发卡方定义，已保留原始数据")
        }
        if (cardholder != null) {
            session.warnOnce("已读取持卡人基本信息（0x16），含姓名与证件号码，仅开发版/实验室版本机验证，请勿导出分享")
        }

        val title = name ?: "交通联合卡"
        val subtitle = listOfNotNull(city, if (name != null) "交通联合" else null)
            .joinToString(" · ")
            .ifBlank { "交通联合电子钱包" }
        val identity = CardIdentity(
            title = title,
            subtitle = subtitle,
            category = com.superreader.app.model.CardCategory.TRANSIT,
            number = number,
            numberLabel = "交通联合卡号",
            numberSensitive = true,
            issuer = name ?: issuerHex,
            city = city,
            province = province,
            validFrom = validFrom,
            validTo = validTo,
            cardType = if (kindCode != null && kindCode != 0) "交通联合卡 · 卡种 0x%02X".format(kindCode) else "交通联合卡",
            status = statusFor(validTo),
            protocols = listOf(CardProtocol.T_UNION),
            note = "交通联合电子钱包应用（EP）",
            fields = fields
        )
        session.setTransitIdentity(identity, title)

        if (balance != null) {
            session.addWallet(
                WalletInfo(
                    label = "交通联合余额",
                    balanceCents = balance,
                    protocol = CardProtocol.T_UNION,
                    source = "BALANCE CHECK 80 5C",
                    note = name
                )
            )
        } else {
            session.warnOnce("交通联合余额读取失败，卡内可能没有电子钱包或已锁定")
        }

        session.addApplication(
            CardApplication(
                aid = EP_AID,
                label = label,
                protocol = CardProtocol.T_UNION,
                fields = buildList {
                    add(CardField("应用类型", "EP 电子钱包"))
                    add(CardField("余额命令", "80 5C 00 02 04", mono = true))
                    if (extensionRecords > 0) add(CardField("行业扩展", "$extensionRecords 条（0x1A）"))
                }
            )
        )

        val merged = TransitParsing.mergeJourneysAndFares(journeys, fareRecords)
        merged.forEach(session::addTransaction)
        if (merged.isEmpty()) {
            session.warnOnce("交通联合卡内未读取到交易记录")
        } else if (merged.none { !it.line.isNullOrBlank() }) {
            // 按乘车城市而不是发卡城市说明：外地刷卡时发卡城市往往有线路表，本次乘车城市却没有。
            val rideCities = merged.mapNotNull { it.city }.distinct().joinToString("、").ifBlank { "未知" }
            session.warnOnce(
                "交易记录未匹配到线路（乘车城市 $rideCities，本机线路站点库覆盖 " +
                    "${session.db?.stationCityCount() ?: 0} 个城市），只显示终端机号与卡内编码。"
            )
        }
    }

    private fun readEc() {
        val select = channel.selectAid(EC_AID)
        if (!select.ok) return
        session.markTransit()
        session.addRaw(EC_AID, CardProtocol.T_UNION, 0, 0, select.data, "FCI")

        val tags = linkedMapOf<Int, ByteArray>()
        fun absorb(data: ByteArray) {
            runCatching { BerTlv.values(BerTlv.parse(data)) }.getOrNull()?.forEach { (tag, values) ->
                values.firstOrNull()?.let { tags.putIfAbsent(tag, it) }
            }
        }
        absorb(select.data)
        for ((sfi, record) in listOf(2 to 1, 3 to 1, 8 to 1)) {
            if (channel.remainingMs() <= 0) break
            val response = channel.readRecord(sfi, record)
            if (!response.ok) continue
            session.addRaw(EC_AID, CardProtocol.T_UNION, sfi, record, response.data, "电子现金信息")
            absorb(response.data)
        }

        val df11 = tags[0xDF11]
        val issuer = df11?.takeIf { it.size >= 8 }?.let { Hex.string(it.copyOfRange(0, 8)) }
        // DF11 的卡号偏移随发卡方而异，猜错会把卡名认成别的城市，因此只信标准 5A
        val pan = tags[0x5A]?.let(::pan)
        val validFrom = managementDate(tags, 0xDF25, 0x5F25)
        val validTo = managementDate(tags, 0xDF24, 0x5F24)
        val name = session.db?.cardName(pan)

        val balanceResponse = channel.getData(0x9F79, "读取电子现金余额 9F79")
        val balance = if (balanceResponse.ok) {
            val value = tagValue(balanceResponse.data, 0x9F79) ?: balanceResponse.data
            TransitParsing.emvBalance(value)
        } else null

        val logs = mutableListOf<TransactionInfo>()
        if (tags.containsKey(0x9F4D) || tags.containsKey(0xDF4D)) {
            if (tags.containsKey(0x9F4D)) {
                logs += DolLogs.readLogs(
                    channel, session, EC_AID, CardProtocol.T_UNION, 0x9F4D, 0x9F4F,
                    cityCode = epCityCode
                )
            }
            if (tags.containsKey(0xDF4D)) {
                logs += DolLogs.readLogs(
                    channel, session, EC_AID, CardProtocol.T_UNION, 0xDF4D, 0xDF4F,
                    cityCode = epCityCode
                )
            }
        }

        val cityCode = epCityCode
        val city = session.db?.cityName("TU", cityCode)
        val province = session.db?.provinceName("TU", cityCode)
        val fields = mutableListOf<CardField>()
        session.addFieldIfValue(fields, "发卡机构标识", issuer, mono = true)
        session.addFieldIfValue(fields, "城市代码", cityCode, mono = true)
        session.addFieldIfValue(fields, "卡号", pan?.let(Hex::maskNumber), mono = true)
        session.addFieldIfValue(fields, "应用生效", validFrom)
        session.addFieldIfValue(fields, "应用失效", validTo)
        fields += CardField("芯片应用", "交通联合 · 电子现金 EC")

        val identity = CardIdentity(
            title = name ?: "交通联合卡（电子现金）",
            subtitle = listOfNotNull(city, if (name != null) "交通联合" else null)
                .joinToString(" · ")
                .ifBlank { "交通联合电子现金" },
            category = com.superreader.app.model.CardCategory.TRANSIT,
            number = pan,
            numberLabel = "卡号",
            numberSensitive = true,
            issuer = name ?: issuer,
            city = city,
            province = province,
            validFrom = validFrom,
            validTo = validTo,
            cardType = "交通联合卡 · 电子现金",
            status = statusFor(validTo),
            protocols = listOf(CardProtocol.T_UNION),
            note = "交通联合电子现金应用（EC，TLV / DOL）",
            fields = fields
        )
        session.setTransitIdentity(identity, identity.title)

        val rawLabel = tags[0x50]?.let(Hex::ascii)?.trim()?.takeIf { it.isNotBlank() }
        val extensionWallet = rawLabel.equals("MOT_T_CASH", ignoreCase = true)
        val displayLabel = when {
            extensionWallet -> "交联拓展钱包"
            rawLabel.equals("MOT_T_EP", ignoreCase = true) -> "交通联合电子钱包"
            rawLabel != null -> rawLabel
            else -> "T-Union EC"
        }
        if (extensionWallet) {
            extensionWalletLabel = displayLabel
            extensionWalletRawLabel = rawLabel
        }
        if (balance != null) {
            session.addWallet(
                WalletInfo(
                    label = when {
                        extensionWallet -> "交联拓展钱包"
                        session.wallets.any { it.protocol == CardProtocol.T_UNION } -> "电子现金余额"
                        else -> "交通联合余额"
                    },
                    balanceCents = balance,
                    protocol = CardProtocol.T_UNION,
                    source = "GET DATA 9F79",
                    note = epCardName ?: name
                )
            )
        }
        session.addApplication(
            CardApplication(
                aid = EC_AID,
                label = displayLabel,
                protocol = CardProtocol.T_UNION,
                fields = buildList {
                    add(CardField("应用类型", "EC 电子现金"))
                    pan?.let { add(CardField("卡号", Hex.maskNumber(it), mono = true)) }
                    if (logs.isNotEmpty()) add(CardField("交易日志", "${logs.size} 条（DOL）"))
                }
            )
        )
        logs.forEach(session::addTransaction)
    }

    private fun applyExtensionWalletInfo() {
        val current = session.transitIdentity ?: return
        val rawLabel = extensionWalletRawLabel ?: return
        val fields = current.fields.toMutableList()
        val walletField = "交联拓展钱包"
        if (fields.none { it.label == walletField }) {
            fields += CardField(walletField, "$rawLabel · 电子现金（EC）", mono = true)
        }
        val beijingPass = epCardName == "北京互通卡"
        val title = if (beijingPass) "北京Pass（北京互通卡）" else current.title
        val cardType = if (beijingPass) "北京Pass · 交联拓展钱包" else current.cardType
        session.updateTransitIdentity(
            current.copy(
                title = title,
                cardType = cardType,
                fields = fields,
                note = "交通联合电子钱包应用（EP）与交联拓展钱包（MOT_T_CASH / EC）；两类钱包分别展示。"
            ),
            title
        )
        session.warnOnce("发现 ${extensionWalletLabel ?: "交联拓展钱包"}（MOT_T_CASH / EC），已单独列出钱包余额与应用")
    }

    private fun readFile(sfi: Int): ByteArray? {
        val response = channel.readBinary(sfi, 0, 0)
        return response.takeIf { it.ok }?.data?.takeIf { it.isNotEmpty() }
    }

    private fun infoValue(data: ByteArray, start: Int, end: Int): ByteArray? =
        if (start >= 0 && end <= data.size && start < end) data.copyOfRange(start, end) else null

    private fun managementDate(tags: Map<Int, ByteArray>, managementTag: Int, shortTag: Int): String? {
        tags[managementTag]?.takeIf { it.size == 4 }?.let { Hex.bcd(it) }
            ?.takeIf { it.length == 8 }?.let { return TransitParsing.formatDate(it) }
        tags[shortTag]?.takeIf { it.size == 3 }?.let { Hex.bcd(it) }
            ?.takeIf { it.length == 6 }?.let { return TransitParsing.formatDate("20$it") }
        return null
    }

    private fun tagValue(data: ByteArray, tag: Int): ByteArray? {
        val nodes = runCatching { BerTlv.parse(data) }.getOrNull() ?: return null
        return BerTlv.first(nodes, tag)
    }

    private fun pan(data: ByteArray): String? {
        val sb = StringBuilder()
        for (byte in data) {
            val hi = (byte.toInt() ushr 4) and 0x0F
            val lo = byte.toInt() and 0x0F
            if (hi == 0x0F && lo == 0x0F) continue
            if (hi > 9) return null
            sb.append(hi)
            if (lo == 0x0F) break
            if (lo > 9) return null
            sb.append(lo)
        }
        return sb.toString().takeIf { it.length >= 12 }
    }

    companion object {
        const val EP_AID = "A000000632010105"
        const val EC_AID = "A000000632010106"
    }
}
