package com.superreader.app.protocol

import com.superreader.app.model.CardApplication
import com.superreader.app.model.CardCategory
import com.superreader.app.model.CardField
import com.superreader.app.model.CardIdentity
import com.superreader.app.model.CardProtocol
import com.superreader.app.model.TransactionInfo
import com.superreader.app.model.TransactionDirection
import com.superreader.app.model.TransactionMode
import com.superreader.app.model.WalletInfo
import com.superreader.app.model.statusFor

// 读卡识途与 NFSee 的逆向结果：这些卡用私有 DF 名称选择，而不是标准 AID。
// NFSee 实测 SUXIN.DDF01 可无 PIN 读取基础信息与余额；本读取器从不发送 PIN VERIFY。
class LocalTransitReader(
    private val channel: ApduChannel,
    private val session: ReadSession
) {
    private data class Profile(
        val nameHex: String,
        val nameLabel: String,
        val title: String,
        val subtitle: String,
        val issuer: String,
        val city: String?,
        val province: String?,
        val cardType: String,
        val yct: Boolean = false,
        val numberBytes: IntRange? = null,
        val numberAsInt: Boolean = false,
        val issueBytes: IntRange? = null,
        val expiryBytes: IntRange? = null,
        val balanceUsage: Int = 2,
        val readTransactions: Boolean = true,
        val note: String = DEFAULT_NOTE
    )

    fun read(): Boolean {
        var matched: Profile? = null
        var fci = ByteArray(0)
        val candidates = if (session.hasTransit) transitTargets() else PROFILES
        for (candidate in candidates) {
            if (channel.remainingMs() <= 0) break
            val response = channel.selectDfName(
                candidate.nameHex,
                "探测${candidate.title}（${candidate.nameLabel}）"
            )
            if (response.ok) {
                matched = candidate
                fci = response.data
                break
            }
        }
        if (matched != null) return readProfile(matched, fci)
        // 根文件回退只用于尚未识别出交通应用的卡，避免在 TU/CU 应用内误读。
        if (session.hasTransit) return false
        return readBeijingRoot()
    }

    /**
     * 岭南通 PAY.APPY 必须是卡片首个被选中的目录；部分双标卡先选交联后
     * 会锁住 PAY.TICL。因此在标准 TU/CU 扫描前只尝试一次 YCT1。
     */
    fun readLingnanEarly(): Boolean {
        if (channel.remainingMs() <= 0) return false
        val profile = PROFILES.firstOrNull { it.nameHex == YCT1 } ?: return false
        val response = selectLingnanName(YCT1, "探测岭南通（PAY.APPY）")
        if (!response.ok) return false
        return readProfile(profile, response.data)
    }

    private fun selectLingnanName(nameHex: String, note: String): ApduResponse {
        // 岭南通部分卡要求 Case 4（带 Le=00）选择 PAY.APPY/PAY.TICL；
        // 先试带 Le 命令，失败再保留旧版短选择命令。
        val name = Hex.bytes(nameHex)
        val case4 = byteArrayOf(0x00, 0xA4.toByte(), 0x04, 0x00, name.size.toByte()) + name + byteArrayOf(0x00)
        val first = channel.transceiveRaw(case4, note)
        if (first.ok) return first
        return channel.selectDfName(nameHex, note)
    }

    // 旧版北京一卡通不按 DF 名称选择：先读根文件 0x04，识别 1000 前缀后选 1001。
    private fun readBeijingRoot(): Boolean {
        if (channel.remainingMs() <= 0) return false
        val root = channel.readBinary(0x04, 0, 0x20, "探测北京一卡通根文件")
        if (!root.ok || root.data.size < 32) return false
        val marker = (root.data[0].toInt() and 0xFF) shl 8 or (root.data[1].toInt() and 0xFF)
        if (marker != 0x1000) return false
        val select = channel.selectFile("1001")
        if (!select.ok) return false
        return readProfile(BEIJING_ROOT, select.data, root.data, 0x04)
    }

    private fun readProfile(
        profile: Profile,
        fci: ByteArray,
        infoOverride: ByteArray? = null,
        infoSfi: Int = 0x15
    ): Boolean {
        session.markTransit()
        session.addRaw(profile.nameHex, CardProtocol.LOCAL_TRANSIT, 0, 0, fci, "${profile.title} FCI")

        val tlv = runCatching { BerTlv.parse(fci) }.getOrDefault(emptyList())
        val fciLabel = runCatching { BerTlv.firstText(tlv, 0x50) }.getOrNull()
            ?.takeIf { text -> text.all { it.isLetterOrDigit() || it in " .-_/" } }
        val pan = BerTlv.first(tlv, 0x5A)?.let(Hex::bcdOrNull)
            ?.takeIf { it.length in 8..19 }

        val info = infoOverride ?: run {
            val first = if (profile.title == "天府通") {
                channel.readBinary(0x15, 0, 0x1E, "读取${profile.title}发卡信息")
            } else null
            (first?.takeIf { it.ok } ?: channel.readBinary(
                0x15,
                0,
                0xC0,
                "读取${profile.title}发卡信息"
            )).takeIf { it.ok }?.data?.takeIf { it.isNotEmpty() }
        }
        if (info != null) {
            session.addRaw(
                profile.nameHex,
                CardProtocol.LOCAL_TRANSIT,
                infoSfi,
                0,
                info,
                if (infoOverride == null) "发卡信息" else "根文件"
            )
        }

        var activeName = profile.nameHex
        if (profile.yct && profile.nameHex == YCT1) {
            val yct2 = selectLingnanName(YCT2, "切换岭南通 YCT2 应用")
            if (yct2.ok) {
                activeName = YCT2
                session.addRaw(YCT2, CardProtocol.LOCAL_TRANSIT, 0, 0, yct2.data, "YCT2 FCI")
            }
        }

        val number = cardNumber(profile, info) ?: pan
        val validFrom = tlvDate(tlv, 0x5F25) ?: infoDate(info, profile.issueBytes)
        val validTo = tlvDate(tlv, 0x5F24) ?: infoDate(info, profile.expiryBytes)

        val balanceResponse = channel.electronicWalletBalance(
            note = "查询${profile.title}余额",
            usage = profile.balanceUsage
        )
        val balance = balanceResponse.takeIf { it.ok }?.let {
            session.addRaw(activeName, CardProtocol.LOCAL_TRANSIT, 0, 0, it.data, "电子钱包余额")
            TransitParsing.parseLocalWalletBalance(it.data)
        }

        val fields = mutableListOf<CardField>()
        session.addFieldIfValue(fields, "私有应用名", profile.nameLabel, mono = true)
        session.addFieldIfValue(fields, "FCI 标签", fciLabel)
        session.addFieldIfValue(fields, "卡内编号", number, mono = true)
        session.addFieldIfValue(fields, "应用生效", validFrom)
        session.addFieldIfValue(fields, "应用失效", validTo)
        fields += CardField("芯片应用", profile.cardType)

        val identity = CardIdentity(
            title = profile.title,
            subtitle = profile.subtitle,
            category = CardCategory.TRANSIT,
            number = number,
            numberLabel = if (profile.numberBytes != null || profile.yct) "卡内编号" else "卡号",
            numberSensitive = true,
            issuer = profile.issuer,
            city = profile.city,
            province = profile.province,
            validFrom = validFrom,
            validTo = validTo,
            cardType = profile.cardType,
            status = statusFor(validTo),
            protocols = listOf(CardProtocol.LOCAL_TRANSIT),
            note = profile.note,
            fields = fields
        )
        session.setTransitIdentity(identity, identity.title)

        if (balance != null) {
            session.addWallet(
                WalletInfo(
                    label = "${profile.title}余额",
                    balanceCents = balance,
                    protocol = CardProtocol.LOCAL_TRANSIT,
                    note = "实验读取，按分换算",
                    source = balanceCommandLabel(profile.balanceUsage)
                )
            )
        }

        session.addApplication(
            CardApplication(
                aid = profile.nameHex,
                label = profile.nameLabel,
                protocol = CardProtocol.LOCAL_TRANSIT,
                fields = listOf(
                    CardField("标准", "地方交通卡（实验）", mono = true),
                    CardField("选择方式", if (profile == BEIJING_ROOT) "根文件 0x04 → 1001" else "私有 DF 名称", mono = true),
                    CardField("余额命令", balanceCommandLabel(profile.balanceUsage), mono = true)
                ),
                note = if (profile.readTransactions) "私有应用读取" else "基础信息与余额读取，不读取交易"
            )
        )

        if (profile.readTransactions) {
            when {
                profile.title == "天府通" -> {
                    // 天府通本地主钱包：地铁/公交/其他流水分别在 0x18/0x10/0x09；
                    // 0x1A 是统计/附加区，不能把其普通记录一律当充值。
                    readRecords(profile, activeName, intArrayOf(0x18, 0x10, 0x09), maxRecords = 31)
                    readTianfuCountRecords()
                }
                profile.yct -> readRecords(profile, activeName, intArrayOf(0x18), maxRecords = 31)
                else -> readRecords(profile, activeName)
            }
        }
         return true
    }

    private fun cardNumber(profile: Profile, info: ByteArray?): String? {
        if (profile.yct) {
            return info?.takeIf { it.size >= 18 }
                ?.let { Hex.string(it.copyOfRange(8, 18)) }
                ?.takeIf { it != "00000000000000000000" && it != "FFFFFFFFFFFFFFFFFF" }
        }
        val range = profile.numberBytes ?: return null
        if (info == null || info.size <= range.last) return null
        val value = if (profile.numberAsInt) {
            Hex.long(info.copyOfRange(range.first, range.last + 1)).toULong().toString()
        } else {
            Hex.string(info.copyOfRange(range.first, range.last + 1))
        }
        return value.takeIf { it.any { ch -> ch != '0' } && !it.all { ch -> ch == 'F' } }
    }

    private fun infoDate(info: ByteArray?, range: IntRange?): String? {
        if (info == null || range == null || info.size <= range.last) return null
        val bcd = Hex.bcd(info.copyOfRange(range.first, range.last + 1))
        return bcd.takeIf { it.length == 8 }?.let(TransitParsing::formatDate)
    }

    private fun tlvDate(tlv: List<TlvNode>, tag: Int): String? =
        BerTlv.firstHex(tlv, tag)?.let(Hex::parseDate)?.let(Hex::isoDate)

    private fun balanceCommandLabel(usage: Int): String =
        "BALANCE CHECK 80 5C 00 %02X 04".format(usage and 0x03)

    private fun readRecords(
        profile: Profile,
        activeName: String,
        sfis: IntArray = intArrayOf(0x18, 0x1A),
        maxRecords: Int = 10
    ) {
        val transactions = mutableListOf<TransactionInfo>()
        for (sfi in sfis) {
            var blankStreak = 0
            for (record in 1..maxRecords) {
                if (channel.remainingMs() <= 0) break
                val response = channel.readRecord(
                    sfi,
                    record,
                    le = 0x17,
                    note = "读取${profile.title}交易记录 #$record"
                )
                if (!response.ok || response.data.isEmpty()) break
                if (response.data.all { it.toInt() == 0 } || response.data.all { it.toInt() == 0xFF }) {
                    blankStreak++
                    if (blankStreak >= 2) break
                    continue
                }
                blankStreak = 0
                session.addRaw(
                    activeName,
                    CardProtocol.LOCAL_TRANSIT,
                    sfi,
                    record,
                    response.data,
                    "交易记录（原始）"
                )
                val transaction = TransitParsing.parseFareRecord(
                    data = response.data,
                    protocol = CardProtocol.LOCAL_TRANSIT,
                    sfi = sfi,
                    index = record,
                    cardCityCode = null,
                    // 地方标准的城市编码与 TU/CU 不通用，先只显示卡内终端号，避免误配站点。
                    db = null
                )
                if (transaction != null &&
                    transaction.date.isNotBlank() &&
                    transaction.time.isNotBlank() &&
                    transaction.amountCents in 0..1_000_000L
                ) {
                    transactions += transaction
                }
            }
        }
        transactions.forEach(session::addTransaction)
        if (transactions.isEmpty()) {
            session.warnOnce("${profile.title}未读取到可解析的交易记录（实验）")
        }
    }

    /**
     * 天府通次卡：主钱包之后 SELECT 1002，读取 DF 1002 下的次卡流水（0x18 地铁、0x09 公交）。
     * 次卡记录第 5–8 字节是次数而不是金额，单独写入 countDelta，避免当成人民币。
     */
    private fun readTianfuCountRecords() {
        val select = channel.selectFile("1002")
        if (!select.ok) return
        session.addRaw("1002", CardProtocol.LOCAL_TRANSIT, 0, 0, select.data, "天府通次卡目录 1002")
        for (sfi in intArrayOf(0x18, 0x09)) {
            var blankStreak = 0
            for (record in 1..31) {
                if (channel.remainingMs() <= 0) break
                val response = channel.readRecord(
                    sfi,
                    record,
                    le = 0x17,
                    note = "读取天府通次卡流水 #$record"
                )
                if (!response.ok || response.data.isEmpty()) break
                val data = response.data
                if (data.size < 23) break
                if (data.all { it.toInt() == 0 } || data.all { it.toInt() == 0xFF }) {
                    blankStreak++
                    if (blankStreak >= 2) break
                    continue
                }
                blankStreak = 0
                session.addRaw("1002", CardProtocol.LOCAL_TRANSIT, sfi, record, data, "次卡流水（原始）")
                val type = data[9].toInt() and 0xFF
                val credit = type == 0x02 || type == 0x12
                val debit = type == 0x06 || type == 0x09
                if (!credit && !debit) continue
                val date = TransitParsing.formatDate(TransitParsing.bcd(data, 16, 20))
                val time = TransitParsing.formatTime(TransitParsing.bcd(data, 20, 23))
                if (date.isBlank() || time.isBlank()) continue
                val count = Hex.long(data.copyOfRange(5, 9)).toInt().coerceIn(0, 100_000)
                if (count == 0) continue
                val terminal = TransitParsing.bcd(data, 10, 16).ifBlank {
                    Hex.string(data.copyOfRange(10, 16))
                }
                session.addTransaction(
                    TransactionInfo(
                        id = "tft-count-$sfi-$record-$date$time",
                        date = date,
                        time = time,
                        amountCents = 0,
                        direction = if (credit) TransactionDirection.TOP_UP else TransactionDirection.SPEND,
                        mode = TransactionMode.OTHER,
                        title = if (credit) "次卡充次" else "次卡扣次",
                        subtitle = "天府通次卡 · DF 1002 · 终端 $terminal",
                        terminal = terminal,
                        protocol = CardProtocol.LOCAL_TRANSIT,
                        rawHex = Hex.string(data),
                        countDelta = if (credit) count else -count
                    )
                )
            }
        }
    }

    private fun transitTargets(): List<Profile> = targetsFor(session)

    companion object {
        private val LINGNAN_IINS = listOf("31048703", "31048709", "31048710", "31048724")

        /** 已有交联/城市一卡通应用时，只对明确的地方联名卡继续探测私有本地钱包。 */
        fun hasKnownDualTransitTarget(session: ReadSession): Boolean =
            targetsFor(session).isNotEmpty()

        private fun targetsFor(session: ReadSession): List<Profile> {
            val identity = session.transitIdentity
            val number = identity?.number.orEmpty().filter { it.isDigit() }
            val labels = listOfNotNull(session.transitTitle, identity?.title, identity?.subtitle).joinToString(" ")
            return when {
                number.startsWith("31047800") || labels.contains("天府通") ->
                    PROFILES.filter { it.title == "天府通" }
                number.startsWith("31048704") || labels.contains("深圳通") ->
                    PROFILES.filter { it.title == "深圳通" }
                LINGNAN_IINS.any { number.startsWith(it) } ||
                    listOf("岭南通", "羊城通", "五邑通", "广佛通").any { labels.contains(it) } ->
                    PROFILES.filter { it.yct }
                else -> emptyList()
            }
        }

        private const val YCT1 = "5041592E41505059"
        private const val YCT2 = "5041592E5449434C"
        private const val DEFAULT_NOTE =
            "实验功能：按私有 DF 名称识别，余额与交易解析尚未在真卡上验收；不发送密码校验或写卡命令。"
        private const val SUXIN_NOTE =
            "实验功能：NFSee 验证该应用可无 PIN 读取基础信息与余额；本应用不发送 PIN VERIFY，也不写卡。"

        private val BEIJING_ROOT = Profile(
            nameHex = "1001",
            nameLabel = "1001 · 北京一卡通根文件",
            title = "北京一卡通",
            subtitle = "北京市政交通一卡通 · 北京市",
            issuer = "北京市政交通一卡通有限公司",
            city = "北京",
            province = "北京市",
            cardType = "北京一卡通 · 地方交通卡",
            numberBytes = 0..7,
            issueBytes = 24..27,
            expiryBytes = 28..31,
            note = "实验功能：NFSee 的旧版北京一卡通根文件路径，余额与记录尚未在真卡上验收；不写卡。"
        )

        private val PROFILES = listOf(
            Profile(
                nameHex = YCT1,
                nameLabel = "YCT1 · PAY.APPY",
                title = "岭南通",
                subtitle = "岭南通 · 广东省",
                issuer = "广东岭南通股份有限公司",
                city = null,
                province = "广东省",
                cardType = "岭南通 · 地方交通卡",
                yct = true
            ),
            Profile(
                nameHex = YCT2,
                nameLabel = "YCT2 · PAY.TICL",
                title = "岭南通",
                subtitle = "岭南通 · 广东省",
                issuer = "广东岭南通股份有限公司",
                city = null,
                province = "广东省",
                cardType = "岭南通 · 地方交通卡",
                yct = true
            ),
            Profile(
                nameHex = "5041592E535A54",
                nameLabel = "PAY.SZT",
                title = "深圳通",
                subtitle = "深圳通 · 深圳市",
                issuer = "深圳市深圳通有限公司",
                city = "深圳",
                province = "广东省",
                cardType = "深圳通 · 地方交通卡",
                numberBytes = 16..19,
                numberAsInt = true,
                issueBytes = 20..23,
                expiryBytes = 24..27
            ),
            Profile(
                nameHex = "D156000015B9ABB9B2D3A6D3C3",
                nameLabel = "天府通私有应用",
                title = "天府通",
                subtitle = "天府通 · 成都市",
                issuer = "成都天府通金融服务股份有限公司",
                city = "成都",
                province = "四川省",
                cardType = "天府通 · 地方交通卡"
            ),
            Profile(
                nameHex = "535A504B5F5A5959",
                nameLabel = "SZPK_ZYY",
                title = "苏州通",
                subtitle = "苏州通 · 苏州市",
                issuer = "苏州市民卡有限公司",
                city = "苏州",
                province = "江苏省",
                cardType = "苏州通 · 地方交通卡"
            ),
            Profile(
                nameHex = "91560000144D4F542E424D4143303031",
                nameLabel = "MOT.BMAC001",
                title = "北京一卡通",
                subtitle = "北京市政交通一卡通 · 北京市",
                issuer = "北京市政交通一卡通有限公司",
                city = "北京",
                province = "北京市",
                cardType = "北京一卡通 · 地方交通卡"
            ),
            Profile(
                nameHex = "4150312E5748435443",
                nameLabel = "AP1.WHCTC",
                title = "武汉通",
                subtitle = "武汉城市一卡通 · 武汉市",
                issuer = "武汉城市一卡通有限公司",
                city = "武汉",
                province = "湖北省",
                cardType = "武汉通 · 地方交通卡",
                numberBytes = 12..19,
                issueBytes = 20..23,
                expiryBytes = 24..27
            ),
            Profile(
                nameHex = "535558494E2E4444463031",
                nameLabel = "SUXIN.DDF01",
                title = "苏州市民卡",
                subtitle = "苏州通 · 苏州市",
                issuer = "苏州市民卡有限公司",
                city = "苏州",
                province = "江苏省",
                cardType = "苏州市民卡 · 地方交通卡",
                numberBytes = 0..7,
                issueBytes = 20..23,
                expiryBytes = 24..27,
                balanceUsage = 1,
                readTransactions = false,
                note = SUXIN_NOTE
            )
        )
    }
}
