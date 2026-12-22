package com.superreader.app.data

import com.superreader.app.model.ApduLogEntry
import com.superreader.app.model.CardApplication
import com.superreader.app.model.CardCategory
import com.superreader.app.model.CardField
import com.superreader.app.model.CardIdentity
import com.superreader.app.model.CardProtocol
import com.superreader.app.model.CardStatus
import com.superreader.app.model.CardVariant
import com.superreader.app.model.RawFile
import com.superreader.app.model.ReadReport
import com.superreader.app.model.TransactionDirection
import com.superreader.app.model.TransactionInfo
import com.superreader.app.model.TransactionMode
import com.superreader.app.model.WalletInfo

enum class DemoCard(val label: String) {
    TRANSIT("黄山交通联合卡"),
    BANK("中行 Visa 借记卡"),
    DUAL_VISA("双标 Visa 卡"),
    PBOC_CREDIT("银联信用卡")
}

private const val DEMO_WARNING = "演示数据：用于展示界面与读取结果，不是真实卡片。"
private const val BANK_WARNING = "银行卡的账户余额、完整账单和发卡行名称不会存储在芯片中；BIN 识别结果来自内置离线库，仅供参考。"

object DemoCards {
    fun create(card: DemoCard): ReadReport = when (card) {
        DemoCard.TRANSIT -> transit()
        DemoCard.BANK -> visaCredit()
        DemoCard.DUAL_VISA -> dualVisa()
        DemoCard.PBOC_CREDIT -> pbocCredit()
    }

    private fun transit(): ReadReport {
        val now = System.currentTimeMillis()
        val identity = CardIdentity(
            title = "黄山交通联合卡",
            subtitle = "黄山 · 交通联合",
            category = CardCategory.TRANSIT,
            number = "31049914000123456",
            numberLabel = "应用序列号",
            numberSensitive = true,
            issuer = "黄山市公共交通有限公司",
            city = "黄山",
            province = "安徽",
            validFrom = "2024-01-01",
            validTo = "2034-12-31",
            cardType = "交通联合卡 · 卡种 0x02",
            status = CardStatus.ACTIVE,
            protocols = listOf(CardProtocol.T_UNION),
            note = "交通联合电子钱包应用（EP）；演示数据。",
            fields = listOf(
                CardField("发卡机构标识", "0355421000000000", mono = true),
                CardField("城市代码", "3710", mono = true),
                CardField("省级代码", "0034", mono = true),
                CardField("国际代码", "00000156", mono = true),
                CardField("互通卡种", "0001", mono = true),
                CardField("卡种代码", "0x02", mono = true),
                CardField("应用类型", "0x01", mono = true),
                CardField("应用版本", "0x01", mono = true),
                CardField("应用序列号", "00031049914000123456", mono = true),
                CardField("应用生效", "2024-01-01"),
                CardField("应用失效", "2034-12-31"),
                CardField("芯片应用", "交通联合 · 电子钱包 EP"),
                CardField("制卡时间", "芯片未公开（可参考应用生效日期）")
            )
        )
        val transactions = listOf(
            TransactionInfo(
                id = "demo-tu-1",
                date = "2026-10-20",
                time = "08:31:00",
                amountCents = 200,
                direction = TransactionDirection.SPEND,
                mode = TransactionMode.BUS,
                title = "屯溪老街",
                subtitle = "公交 1路 · 黄山",
                city = "黄山",
                line = "1路",
                station = "屯溪老街",
                terminal = "371000123456",
                balanceAfterCents = 4560,
                protocol = CardProtocol.T_UNION,
                rawHex = "000100000037100012345600120000000000000000C80000303920261020083000371000000000000000"
            ),
            TransactionInfo(
                id = "demo-tu-2",
                date = "2026-10-19",
                time = "18:42:00",
                amountCents = 200,
                direction = TransactionDirection.SPEND,
                mode = TransactionMode.BUS,
                title = "黄山北站",
                subtitle = "公交 21路 · 黄山",
                city = "黄山",
                line = "21路",
                station = "黄山北站",
                terminal = "371000654321",
                balanceAfterCents = 4760,
                protocol = CardProtocol.T_UNION
            ),
            TransactionInfo(
                id = "demo-tu-3",
                date = "2026-10-18",
                time = "09:10:00",
                amountCents = 5000,
                direction = TransactionDirection.TOP_UP,
                mode = TransactionMode.TOP_UP,
                title = "充值",
                subtitle = "黄山 · 电子钱包充值",
                city = "黄山",
                terminal = "371000112233",
                balanceAfterCents = 4960,
                protocol = CardProtocol.T_UNION
            ),
            TransactionInfo(
                id = "demo-tu-4",
                date = "2026-10-20",
                time = "08:02:00",
                amountCents = 0,
                direction = TransactionDirection.ENTRY,
                mode = TransactionMode.BUS,
                title = "屯溪老街",
                subtitle = "公交 1路 · 黄山 · 上车",
                city = "黄山",
                line = "1路",
                station = "屯溪老街",
                terminal = "371000123456",
                protocol = CardProtocol.T_UNION
            )
        )
        return ReadReport(
            uid = "04A1B2C3D4E5F6",
            tech = "IsoDep / NfcA",
            scannedAtEpochMs = now,
            identity = identity,
            wallets = listOf(
                WalletInfo(
                    label = "交通联合余额",
                    balanceCents = 4760,
                    protocol = CardProtocol.T_UNION,
                    source = "BALANCE CHECK 80 5C",
                    note = "以卡内电子钱包为准"
                )
            ),
            transactions = transactions,
            applications = listOf(
                CardApplication(
                    aid = "A000000632010105",
                    label = "TUEP",
                    protocol = CardProtocol.T_UNION,
                    fields = listOf(
                        CardField("应用类型", "EP 电子钱包"),
                        CardField("余额命令", "80 5C 00 02 04", mono = true)
                    )
                )
            ),
            rawFiles = listOf(
                RawFile("A000000632010105", CardProtocol.T_UNION, 0x15, 0, "035542100000000001010003104991400012345620240101203412310000", "发卡信息"),
                RawFile("A000000632010105", CardProtocol.T_UNION, 0, 0, "00003039", "电子钱包余额")
            ),
            logs = listOf(
                ApduLogEntry("00A4040008A00000063201010500", "6F118407A000000632010105A5065004545545509000", "选择应用 A000000632010105"),
                ApduLogEntry("00B0950000", "0355421000000000010100031049914000123456202401012034123100009000", "读二进制文件 SFI 0x15"),
                ApduLogEntry("805C000204", "000030399000", "查询电子钱包余额")
            ),
            warnings = listOf(DEMO_WARNING),
            partial = false,
            demo = true
        )
    }

    private fun visaCredit(): ReadReport {
        val now = System.currentTimeMillis()
        val identity = CardIdentity(
            title = "中国银行 · 长城跨境通（VISA） · 金卡",
            subtitle = "VISA DEBIT",
            category = CardCategory.BANK,
            number = "4002211234567890",
            numberLabel = "卡号",
            numberSensitive = true,
            issuer = "中国银行（BIN 推断）",
            validFrom = "2024-01-01",
            validTo = "2030-12-31",
            cardType = "储蓄卡",
            status = CardStatus.ACTIVE,
            protocols = listOf(CardProtocol.VISA),
            country = "中国",
            note = "银行卡芯片只公开卡片与应用信息；账户余额和账单不在芯片内。卡产品名与卡等级来自公开号段整理，仅供参考。演示数据。",
            fields = listOf(
                CardField("应用标识 AID", "A0000000031010", mono = true),
                CardField("卡组织", "Visa"),
                CardField("卡种（BIN）", "储蓄卡"),
                CardField("卡产品名", "长城跨境通（VISA）"),
                CardField("卡等级", "金卡"),
                CardField("卡 BIN", "400221", mono = true),
                CardField("应用标签", "VISA DEBIT"),
                CardField("应用货币", "CNY (156)"),
                CardField("发卡国家代码", "0156", mono = true),
                CardField("发卡国家", "中国"),
                CardField("有效期", "2030-12-31"),
                CardField("应用生效", "2024-01-01"),
                CardField("PAN 序列号", "1"),
                CardField("AIP", "1980", mono = true),
                CardField("AFL", "08010100", mono = true),
                CardField("芯片能力", "EMV / PBOC 非接触"),
                CardField("制卡时间", "芯片未公开（可参考应用生效日期）")
            )
        )
        return ReadReport(
            uid = "0477AABBCCDDEE",
            tech = "IsoDep / NfcA",
            scannedAtEpochMs = now,
            identity = identity,
            wallets = listOf(
                WalletInfo(
                    label = "电子现金余额",
                    balanceCents = 1250,
                    protocol = CardProtocol.VISA,
                    source = "GET DATA 9F79",
                    note = "CNY · 仅芯片电子现金余额，不等于银行账户余额"
                )
            ),
            transactions = listOf(
                TransactionInfo(
                    id = "demo-visa-1",
                    date = "2026-10-15",
                    time = "12:20:00",
                    amountCents = 350,
                    direction = TransactionDirection.SPEND,
                    mode = TransactionMode.RETAIL,
                    title = "便利店消费",
                    subtitle = "电子现金 · 上海",
                    city = "上海",
                    balanceAfterCents = 1250,
                    protocol = CardProtocol.VISA
                )
            ),
            applications = listOf(
                CardApplication(
                    aid = "A0000000031010",
                    label = "VISA DEBIT",
                    protocol = CardProtocol.VISA,
                    fields = listOf(
                        CardField("类型", "储蓄卡"),
                        CardField("卡号", "400221 **** 7890", mono = true),
                        CardField("有效期", "2030-12-31"),
                        CardField("电子现金余额", "¥12.50")
                    )
                )
            ),
            rawFiles = listOf(
                RawFile("A0000000031010", CardProtocol.VISA, 1, 1, "70325A0840022112345678905F2403301231", "银行卡记录")
            ),
            logs = listOf(
                ApduLogEntry("00A404000E325041592E5359532E444446303100", "6F23840E325041592E5359532E4444463031A511610F4F07A00000000310105004564953419000", "选择 PPSE"),
                ApduLogEntry("00A4040007A000000003101000", "6F178407A0000000031010A50C5004564953419F38039F66049000", "选择支付应用"),
                ApduLogEntry("80A800000683043600000000", "770A820219809404080101009000", "GPO")
            ),
            warnings = listOf(BANK_WARNING, DEMO_WARNING),
            partial = false,
            demo = true
        )
    }

    private fun dualVisa(): ReadReport {
        val now = System.currentTimeMillis()
        val validTo = "2031-08-31"
        val pan = "4761738854321004"
        val visaIdentity = CardIdentity(
            title = "Visa 信用卡",
            subtitle = "Visa · 信用卡",
            category = CardCategory.BANK,
            number = pan,
            numberLabel = "卡号",
            numberSensitive = true,
            validFrom = "2024-09-01",
            validTo = validTo,
            cardType = "信用卡",
            status = CardStatus.ACTIVE,
            protocols = listOf(CardProtocol.VISA),
            country = "中国",
            note = "双标卡：默认展示 Visa 应用，可切换到银联 PBOC 应用。演示数据。",
            fields = listOf(
                CardField("应用标识 AID", "A0000000031010", mono = true),
                CardField("应用标签", "VISA CREDIT"),
                CardField("应用货币", "CNY (156)"),
                CardField("有效期", validTo),
                CardField("应用生效", "2024-09-01"),
                CardField("PAN 序列号", "1"),
                CardField("AIP", "1980", mono = true),
                CardField("AFL", "08010100", mono = true),
                CardField("双标卡", "另含银联 PBOC 应用，可在结果页切换"),
                CardField("制卡时间", "芯片未公开（可参考应用生效日期）")
            )
        )
        val upIdentity = visaIdentity.copy(
            title = "银联信用卡",
            subtitle = "银联 PBOC · 信用卡",
            protocols = listOf(CardProtocol.UNIONPAY),
            note = "双标卡的银联 PBOC 应用；演示数据。",
            fields = listOf(
                CardField("应用标识 AID", "A000000333010102", mono = true),
                CardField("应用标签", "UnionPay Credit"),
                CardField("应用货币", "CNY (156)"),
                CardField("有效期", validTo),
                CardField("应用生效", "2024-09-01"),
                CardField("PAN 序列号", "1"),
                CardField("卡种", "信用卡"),
                CardField("AIP", "1980", mono = true),
                CardField("AFL", "08010100", mono = true),
                CardField("双标卡", "另含 Visa 应用，可在结果页切换"),
                CardField("制卡时间", "芯片未公开（可参考应用生效日期）")
            )
        )
        val visaWallet = WalletInfo(
            label = "电子现金余额",
            balanceCents = 8800,
            protocol = CardProtocol.VISA,
            source = "GET DATA 9F79",
            note = "仅芯片电子现金余额，不等于银行账户余额"
        )
        val upWallet = visaWallet.copy(protocol = CardProtocol.UNIONPAY, source = "标签 9F79")
        val visaTransactions = listOf(
            TransactionInfo(
                id = "demo-visa-dual-1",
                date = "2026-10-21",
                time = "19:05:00",
                amountCents = 1200,
                direction = TransactionDirection.SPEND,
                mode = TransactionMode.RETAIL,
                title = "便利店消费",
                subtitle = "电子现金 · 上海",
                city = "上海",
                balanceAfterCents = 8800,
                protocol = CardProtocol.VISA
            )
        )
        val upTransactions = visaTransactions.map {
            it.copy(id = "demo-up-1", protocol = CardProtocol.UNIONPAY)
        }
        val visaApplication = CardApplication(
            aid = "A0000000031010",
            label = "VISA CREDIT",
            protocol = CardProtocol.VISA,
            fields = listOf(
                CardField("类型", "信用卡"),
                CardField("卡号", "476173 **** 1004", mono = true),
                CardField("有效期", validTo),
                CardField("电子现金余额", "¥88.00")
            ),
            note = "Visa 信用应用（默认）"
        )
        val upApplication = CardApplication(
            aid = "A000000333010102",
            label = "UnionPay Credit",
            protocol = CardProtocol.UNIONPAY,
            fields = listOf(
                CardField("类型", "信用卡"),
                CardField("卡号", "476173 **** 1004", mono = true),
                CardField("有效期", validTo),
                CardField("卡种", "信用卡")
            ),
            note = "银联 PBOC 应用"
        )
        return ReadReport(
            uid = "04C1D2E3F4A5B6",
            tech = "IsoDep / NfcA",
            scannedAtEpochMs = now,
            identity = visaIdentity,
            wallets = listOf(visaWallet),
            transactions = visaTransactions,
            applications = listOf(visaApplication, upApplication),
            variants = listOf(
                CardVariant(
                    id = "A0000000031010",
                    protocol = CardProtocol.VISA,
                    label = "Visa · 信用卡",
                    identity = visaIdentity,
                    wallets = listOf(visaWallet),
                    transactions = visaTransactions,
                    applicationAid = "A0000000031010"
                ),
                CardVariant(
                    id = "A000000333010102",
                    protocol = CardProtocol.UNIONPAY,
                    label = "银联 PBOC · 信用卡",
                    identity = upIdentity,
                    wallets = listOf(upWallet),
                    transactions = upTransactions,
                    applicationAid = "A000000333010102"
                )
            ),
            rawFiles = listOf(
                RawFile("A0000000031010", CardProtocol.VISA, 1, 1, "70325A0847617388543210045F2403310831", "Visa 记录"),
                RawFile("A000000333010102", CardProtocol.UNIONPAY, 1, 1, "70325A0847617388543210045F2403310831", "银联记录")
            ),
            logs = listOf(
                ApduLogEntry("00A404000E325041592E5359532E444446303100", "6F23840E325041592E5359532E4444463031A511610F4F07A00000000310105004564953419000", "选择 PPSE"),
                ApduLogEntry("00A4040007A000000003101000", "6F178407A0000000031010A50C5004564953419F38039F66049000", "选择 Visa 应用"),
                ApduLogEntry("00A4040007A00000033301010200", "6F108407A000000333010102A50550035550439000", "选择银联应用")
            ),
            warnings = listOf(
                BANK_WARNING,
                "这张卡包含 Visa 与银联两个支付应用，默认展示 Visa 应用。",
                DEMO_WARNING
            ),
            partial = false,
            demo = true
        )
    }

    private fun pbocCredit(): ReadReport {
        val now = System.currentTimeMillis()
        val validTo = "2029-06-30"
        val identity = CardIdentity(
            title = "银联信用卡",
            subtitle = "银联 PBOC · 信用卡",
            category = CardCategory.BANK,
            number = "6225881234567890",
            numberLabel = "卡号",
            numberSensitive = true,
            validFrom = "2023-07-01",
            validTo = validTo,
            cardType = "信用卡",
            status = CardStatus.ACTIVE,
            protocols = listOf(CardProtocol.UNIONPAY),
            country = "中国",
            note = "PBOC 信用应用；芯片内不保存账单与账户余额。演示数据。",
            fields = listOf(
                CardField("应用标识 AID", "A000000333010103", mono = true),
                CardField("应用标签", "UnionPay Credit"),
                CardField("应用货币", "CNY (156)"),
                CardField("有效期", validTo),
                CardField("应用生效", "2023-07-01"),
                CardField("PAN 序列号", "1"),
                CardField("卡种", "信用卡"),
                CardField("AIP", "1980", mono = true),
                CardField("AFL", "08010100", mono = true),
                CardField("芯片能力", "PBOC 非接触"),
                CardField("制卡时间", "芯片未公开（可参考应用生效日期）")
            )
        )
        return ReadReport(
            uid = "04D9E8F7A6B5C4",
            tech = "IsoDep / NfcA",
            scannedAtEpochMs = now,
            identity = identity,
            wallets = emptyList(),
            transactions = emptyList(),
            applications = listOf(
                CardApplication(
                    aid = "A000000333010103",
                    label = "UnionPay Credit",
                    protocol = CardProtocol.UNIONPAY,
                    fields = listOf(
                        CardField("类型", "信用卡"),
                        CardField("卡号", "622588 **** 7890", mono = true),
                        CardField("有效期", validTo)
                    ),
                    note = "银联信用应用"
                )
            ),
            rawFiles = listOf(
                RawFile("A000000333010103", CardProtocol.UNIONPAY, 1, 1, "70325A0862258812345678905F2403290630", "银行卡记录")
            ),
            logs = listOf(
                ApduLogEntry("00A4040007A00000033301010300", "6F108407A000000333010103A50550035550439000", "选择银联应用")
            ),
            warnings = listOf(BANK_WARNING, DEMO_WARNING),
            partial = false,
            demo = true
        )
    }
}
