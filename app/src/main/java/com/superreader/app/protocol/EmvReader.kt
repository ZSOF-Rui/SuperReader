package com.superreader.app.protocol

import com.superreader.app.data.BankBin
import com.superreader.app.data.BankBins
import com.superreader.app.model.CardApplication
import com.superreader.app.model.CardCategory
import com.superreader.app.model.CardField
import com.superreader.app.model.CardIdentity
import com.superreader.app.model.CardProtocol
import com.superreader.app.model.TransactionInfo
import com.superreader.app.model.WalletInfo
import com.superreader.app.model.statusFor
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.Random

class EmvReader(
    private val channel: ApduChannel,
    private val session: ReadSession,
    private val bankBins: BankBins? = null,
    private val bankBinsProvider: (() -> BankBins?)? = null
) {
    private data class DirectoryApp(
        val aid: String,
        val label: String?,
        val priority: Int?
    )

    private data class AflEntry(
        val sfi: Int,
        val start: Int,
        val end: Int
    )

    private data class AppRead(
        val aid: String,
        val network: CardProtocol,
        val label: String,
        val pan: String?,
        val isEc: Boolean,
        val identity: CardIdentity,
        val application: CardApplication,
        val wallet: WalletInfo?,
        val transactions: List<TransactionInfo>,
        val warnings: List<String>
    )

    private val random = Random()

    fun read() {
        val directoryApps = readDirectory()
        val apps = if (directoryApps.isEmpty() && session.hasTransit) {
            // 已经确认是交通卡且 PPSE 没有列出支付应用时，不再盲扫 6 个银行卡 AID。
            emptyList()
        } else {
            probeMissingApps(directoryApps)
        }
        if (apps.isEmpty()) {
            session.warnOnce("未发现 EMV/PBOC 支付应用（PPSE 无响应或卡片只支持接触式接口）")
            return
        }

        val reads = mutableListOf<AppRead>()
        for (app in apps.take(6)) {
            if (channel.remainingMs() <= 900) break
            val result = runCatching { readApp(app) }.getOrElse { error ->
                session.warnOnce("读取支付应用 ${app.aid} 失败：${error.message ?: error.javaClass.simpleName}")
                null
            }
            if (result != null) {
                reads += result
                session.markPayment()
                result.warnings.forEach(session::warnOnce)
                session.addApplication(result.application)
            }
        }

        if (reads.isEmpty()) {
            session.warnOnce(
                if (channel.remainingMs() <= 900) {
                    "读卡时间已用尽，银行卡应用未读完；请重新贴卡"
                } else {
                    "支付应用存在但无法读取公开信息"
                }
            )
            return
        }

        // 双标卡默认展示境外卡组织应用（Visa / 万事达），银联 PBOC 作为可切换项
        val primary = reads.firstOrNull { it.network in FOREIGN_NETWORKS && it.pan != null && !it.isEc }
            ?: reads.firstOrNull { it.pan != null && !it.isEc }
            ?: reads.firstOrNull { it.pan != null }
            ?: reads.first()

        reads.forEach { result ->
            session.addPaymentApp(
                PaymentAppRead(
                    aid = result.aid,
                    protocol = result.network,
                    label = result.label,
                    identity = result.identity,
                    wallets = listOfNotNull(result.wallet),
                    transactions = result.transactions,
                    preferred = result === primary
                )
            )
        }

        session.setBankIdentity(primary.identity)
        primary.wallet?.let(session::addWallet)
        primary.transactions.forEach(session::addTransaction)

        if (reads.size > 1) {
            session.warnOnce(
                if (reads.map { it.network }.distinct().size > 1) {
                    "该卡包含 ${reads.size} 个支付应用，可切换查看不同卡组织应用"
                } else {
                    "该卡包含 ${reads.size} 个支付应用，同卡组织的同产品或同卡号应用会合并展示"
                }
            )
        }
        session.warnOnce(BANK_CHIP_WARNING)
    }

    private fun readDirectory(): List<DirectoryApp> {
        val ppse = channel.selectAid(PPSE_AID, "选择 PPSE 2PAY.SYS.DDF01")
        if (ppse.ok) {
            session.addRaw(PPSE_AID, CardProtocol.OTHER_PAYMENT, 0, 0, ppse.data, "PPSE FCI")
            val entries = directoryEntries(ppse.data)
            if (entries.isNotEmpty()) return filterApps(entries)
        }

        val pse = channel.selectAid(PSE_AID, "选择 PSE 1PAY.SYS.DDF01")
        if (!pse.ok) return emptyList()
        session.addRaw(PSE_AID, CardProtocol.OTHER_PAYMENT, 0, 0, pse.data, "PSE FCI")
        val direct = directoryEntries(pse.data)
        val sfi = BerTlv.first(BerTlv.parse(pse.data), 0x88)?.firstOrNull()?.toInt()?.and(0xFF)
        val fromRecords = mutableListOf<DirectoryApp>()
        if (sfi != null && sfi in 1..30) {
            for (record in 1..10) {
                val response = channel.readRecord(sfi, record, note = "读支付应用目录 #$record")
                if (!response.ok || response.data.isEmpty()) break
                session.addRaw(PSE_AID, CardProtocol.OTHER_PAYMENT, sfi, record, response.data, "应用目录")
                fromRecords += directoryEntries(response.data)
            }
        }
        return filterApps((direct + fromRecords).distinctBy { it.aid })
    }

    // 部分双标卡的 PPSE 只列出其中一个应用，主动探测另一标的应用以便切换
    private fun probeMissingApps(found: List<DirectoryApp>): List<DirectoryApp> {
        if (channel.remainingMs() < 4000) return found
        val networks = found.map { resolveNetwork(it.aid, it.label, null) }.toSet()
        val hasForeign = networks.any { it in FOREIGN_NETWORKS }
        val hasUnionPay = CardProtocol.UNIONPAY in networks
        val candidates = when {
            found.isEmpty() -> listOf(
                "A000000333010101", "A000000333010102", "A000000333010104",
                "A0000000031010", "A0000000041010", "A0000000043060"
            )
            hasForeign && !hasUnionPay -> listOf(
                "A000000333010101", "A000000333010102", "A000000333010103",
                "A000000333010104"
            )
            hasUnionPay && !hasForeign -> listOf(
                "A0000000031010", "A0000000041010", "A0000000043060", "A00000002501"
            )
            else -> emptyList()
        }
        val existing = found.map { it.aid.uppercase() }.toSet()
        val extra = mutableListOf<DirectoryApp>()
        for (aid in candidates) {
            if (aid in existing || extra.any { it.aid == aid }) continue
            if (channel.remainingMs() < 2500) break
            val response = channel.selectAid(aid, "探测支付应用 $aid")
            if (!response.ok) continue
            session.addRaw(aid, CardProtocol.OTHER_PAYMENT, 0, 0, response.data, "探测 FCI")
            val label = runCatching {
                BerTlv.first(BerTlv.parse(response.data), 0x50)
                    ?.let(Hex::ascii)
                    ?.takeIf { it.isNotBlank() }
            }.getOrNull()
            extra += DirectoryApp(aid, label, 90)
        }
        return (found + extra).distinctBy { it.aid.uppercase() }
    }

    private fun filterApps(apps: List<DirectoryApp>): List<DirectoryApp> {
        val excluded = setOf(
            PPSE_AID, PSE_AID,
            CityUnionReader.AID, TUnionReader.EP_AID, TUnionReader.EC_AID
        )
        return apps
            .filter { it.aid.length in 10..32 && it.aid.length % 2 == 0 }
            .filter { it.aid.uppercase() !in excluded }
            .filterNot { it.aid.uppercase().startsWith("A000000632") }
            .distinctBy { it.aid.uppercase() }
            .sortedWith(compareBy<DirectoryApp> { it.priority ?: 99 })
    }

    private fun directoryEntries(data: ByteArray): List<DirectoryApp> {
        val roots = runCatching { BerTlv.parse(data) }.getOrDefault(emptyList())
        if (roots.isEmpty()) return emptyList()
        val groups = mutableListOf<DirectoryApp>()

        fun visit(nodes: List<TlvNode>) {
            for (node in nodes) {
                if (node.tag == 0x61) {
                    val aid = node.children.firstOrNull { it.tag == 0x4F }?.value
                    if (aid != null && aid.size in 5..16) {
                        val label = node.children.firstOrNull { it.tag == 0x50 }?.value
                            ?.let(Hex::ascii)?.takeIf { it.isNotBlank() }
                        val priority = node.children.firstOrNull { it.tag == 0x87 }?.value
                            ?.firstOrNull()?.toInt()?.and(0xFF)
                        groups += DirectoryApp(Hex.string(aid), label, priority)
                    }
                }
                if (node.children.isNotEmpty()) visit(node.children)
            }
        }
        visit(roots)

        if (groups.isEmpty()) {
            val aids = BerTlv.walk(roots).filter { it.tag == 0x4F }.map { it.value }
            val labels = BerTlv.walk(roots).filter { it.tag == 0x50 }.map { it.value }
            aids.forEachIndexed { index, aid ->
                if (aid.size in 5..16) {
                    groups += DirectoryApp(
                        Hex.string(aid),
                        labels.getOrNull(index)?.let(Hex::ascii)?.takeIf { it.isNotBlank() },
                        null
                    )
                }
            }
        }
        return groups
    }

    private fun readApp(app: DirectoryApp): AppRead? {
        val select = channel.selectAid(app.aid, "选择支付应用 ${app.aid}")
        if (!select.ok) return null
        val fciNodes = runCatching { BerTlv.parse(select.data) }.getOrDefault(emptyList())
        val label = BerTlv.first(fciNodes, 0x50)?.let(Hex::ascii)?.takeIf { it.isNotBlank() }
            ?: app.label
        session.addRaw(app.aid, resolveNetwork(app.aid, label, null), 0, 0, select.data, "FCI")
        val pdol = BerTlv.first(fciNodes, 0x9F38)
        val fciVersion = BerTlv.first(fciNodes, 0x9F09)
        val aipFromFci = BerTlv.first(fciNodes, 0x82)
        var network = resolveNetwork(app.aid, label, null)
        val isEc = isElectronicCash(app.aid, label)

        val gpo = readGpo(pdol, fciVersion)
        val tags = linkedMapOf<Int, ByteArray>()
        collectTags(fciNodes, tags)
        val fciLogEntry = BerTlv.first(fciNodes, 0x9F4D)
        val fciLogFormat = BerTlv.first(fciNodes, 0x9F4F)
        val fciCashLogEntry = BerTlv.first(fciNodes, 0xDF4D)
        val fciCashLogFormat = BerTlv.first(fciNodes, 0xDF4F)
        var aip: ByteArray? = aipFromFci
        var afl: ByteArray? = null
        if (gpo != null) {
            val gpoNodes = runCatching { BerTlv.parse(gpo) }.getOrDefault(emptyList())
            aip = BerTlv.first(gpoNodes, 0x82) ?: aip
            afl = BerTlv.first(gpoNodes, 0x94)
            if (afl == null) {
                val template80 = BerTlv.first(gpoNodes, 0x80)
                if (template80 != null && template80.size > 2) {
                    aip = template80.copyOfRange(0, 2)
                    afl = template80.copyOfRange(2, template80.size)
                }
            }
            collectTags(gpoNodes, tags)
        }

        val records = readRecords(app.aid, network, afl)
        records.forEach { collectTags(it, tags) }

        val track2 = tags[0x57]?.let(::decodeTrack2)
        val pan = (tags[0x5A]?.let(::decodeBcdString)
            ?: track2?.substringBefore('D')?.substringBefore('='))
            ?.filter { it.isDigit() }
            ?.takeIf { it.length in 12..19 }
        if (network == CardProtocol.OTHER_PAYMENT) network = resolveNetwork(app.aid, label, pan)
        val labelText = label?.takeIf { it.isNotBlank() } ?: network.display

        var expiry = tags[0x5F24]?.let(::decodeExpiry)
        val expiryFromTrack = expiry == null && track2 != null
        if (expiry == null) expiry = track2?.let(::track2Expiry)
        val effective = tags[0x5F25]?.let(::decodeExpiry)
        var country = tags[0x5F28]?.let(::bcdOrAscii)?.takeIf { it.isNotBlank() }
        val sequence = tags[0x5F34]?.firstOrNull()?.toInt()?.and(0xFF)
        val appVersion = tags[0x9F09] ?: fciVersion
        val appUsage = tags[0x9F07]?.let(Hex::string)
        var currencyCode = tags[0x5F2A]?.let(::bcdOrAscii)
            ?: tags[0x9F42]?.let(::bcdOrAscii)
            ?: tags[0x9F51]?.let(::bcdOrAscii)
        var exponentValue = tags[0x9F44]?.firstOrNull()?.toInt()?.and(0xFF)
        val cardholderName = tags[0x5F20]?.let(Hex::ascii)?.takeIf { it.isNotBlank() }

        if (expiry == null && channel.remainingMs() > 1200) {
            expiry = readTagData(0x5F24, "读取有效期")?.let(::decodeExpiry)
        }
        if (currencyCode.isNullOrBlank() && channel.remainingMs() > 1200) {
            currencyCode = readTagData(0x9F42, "读取应用货币")
                ?.let(::bcdOrAscii)
                ?.takeIf { it.length == 3 }
        }
        if (exponentValue == null && channel.remainingMs() > 1200) {
            exponentValue = readTagData(0x9F44, "读取货币指数")?.firstOrNull()?.toInt()?.and(0xFF)
        }
        if (country.isNullOrBlank() && channel.remainingMs() > 1200) {
            country = readTagData(0x5F28, "读取发卡国家")?.let(::bcdOrAscii)
        }

        val numericCurrency = currencyCode?.filter { it.isDigit() }?.takeIf { it.length == 3 }
        val currency = currencyIso(numericCurrency)
        val exponent = exponentValue ?: defaultExponent(currency)

        val balanceValue = tags[0x9F79] ?: readTagData(0x9F79, "读取电子现金余额")
        val balance = TransitParsing.emvBalance(balanceValue, exponent)

        val cashLabel = if (isEc) "电子现金" else "芯片"
        val hasCash = isEc || tags.containsKey(0x9F79) || balance != null
        val logTransactions = buildList {
            if (hasCash || fciLogEntry != null || channel.remainingMs() > 4000) {
                addAll(
                    runCatching {
                        DolLogs.readLogs(
                            channel, session, app.aid, network, 0x9F4D, 0x9F4F,
                            entryFromFci = fciLogEntry,
                            formatFromFci = fciLogFormat,
                            limit = if (isEc) 10 else 8,
                            cashLabel = cashLabel
                        )
                    }.getOrElse {
                        session.warnOnce("交易日志读取超时，已保留其他信息")
                        emptyList()
                    }
                )
            }
            if (tags.containsKey(0xDF4D) && channel.remainingMs() > 2500) {
                addAll(
                    runCatching {
                        DolLogs.readLogs(
                            channel, session, app.aid, network, 0xDF4D, 0xDF4F,
                            entryFromFci = fciCashLogEntry,
                            formatFromFci = fciCashLogFormat,
                            limit = 10,
                            cashLabel = cashLabel
                        )
                    }.getOrElse {
                        session.warnOnce("圈存日志读取超时，已保留其他信息")
                        emptyList()
                    }
                )
            }
        }.map { if (it.currency == "CNY" && currency != "CNY") it.copy(currency = currency) else it }

        val atcValue = tags[0x9F36] ?: if (channel.remainingMs() > 1000) {
            runCatching { readTagData(0x9F36, "读取交易计数器") }.getOrNull()
        } else {
            null
        }
        val onlineAtcValue = tags[0x9F13] ?: if (channel.remainingMs() > 1000) {
            runCatching { readTagData(0x9F13, "读取联机交易计数器") }.getOrNull()
        } else {
            null
        }

        // BIN 表很大，只有确实读到银行卡应用与卡号后才加载，避免拖慢启动和交通卡读取。
        val binMatch = (bankBins ?: bankBinsProvider?.invoke())?.lookup(pan)
        val binInfo = binMatch?.bin
        val networkPrefix = if (network == CardProtocol.UNIONPAY) "" else "${network.short} "
        val kind = if (isEc) {
            cardKind(network, app.aid, label, true)
        } else {
            binInfo?.cardTypeName ?: cardKind(network, app.aid, label, false)
        }
        val title = if (binInfo == null) {
            cardTitle(network, kind)
        } else if (isEc) {
            "${binInfo.bankName} · ${networkPrefix}电子现金"
        } else {
            listOfNotNull(
                binInfo.bankName,
                binInfo.productName ?: "${networkPrefix}${binInfo.cardTypeName}",
                binInfo.cardLevel
            ).joinToString(" · ")
        }
        val emvCountry = countryName(country)
        val binCountry = binInfo?.let(::binCountryName)
        val fields = mutableListOf<CardField>()
        fields += CardField("应用标识 AID", app.aid, mono = true)
        fields += CardField("卡组织", network.display)
        fields += CardField(if (binInfo != null && !isEc) "卡种（BIN）" else "卡种", kind)
        binInfo?.productName?.let { fields += CardField("卡产品名", it) }
        binInfo?.cardLevel?.let { fields += CardField("卡等级", it) }
        binInfo?.brand?.let { brand ->
            if (network == CardProtocol.OTHER_PAYMENT || network == CardProtocol.UNKNOWN) {
                fields += CardField("BIN 卡组织", brand)
            }
        }
        if (binInfo != null) {
            fields += CardField("卡 BIN", binInfo.prefix, mono = true)
            if (binInfo.global) fields += CardField("BIN 来源", "全球公开离线库")
            if (binMatch?.ambiguous == true) {
                fields += CardField(
                    "BIN 匹配",
                    if (binInfo.global) "该号段对应多个发行方，已显示其中一个"
                    else "该号段对应多个发卡行，已按卡号长度选择"
                )
            }
            val expected = binInfo.expectedLength
            if (!isEc && expected != null && pan != null && pan.length != expected) {
                fields += CardField("BIN 校验", "卡号长度 ${pan.length} 与 BIN 记录 $expected 不一致")
            }
        } else if (pan != null) {
            fields += CardField("卡 BIN", pan.take(6), mono = true)
            fields += CardField("BIN 识别", "离线库未收录该卡号段")
        }
        session.addFieldIfValue(fields, "应用标签", label)
        session.addFieldIfValue(fields, "应用优先级", app.priority?.toString())
        session.addFieldIfValue(fields, "应用版本", appVersion?.let(Hex::string), mono = true)
        session.addFieldIfValue(fields, "应用用途控制", appUsage, mono = true)
        session.addFieldIfValue(fields, "发卡国家代码", country, mono = true)
        session.addFieldIfValue(fields, "发卡国家", emvCountry)
        if (emvCountry == null && binCountry != null) {
            fields += CardField("BIN 发卡地", binCountry)
        }
        session.addFieldIfValue(fields, "货币代码", numericCurrency, mono = true)
        session.addFieldIfValue(fields, "应用货币", currency)
        session.addFieldIfValue(fields, "货币指数", exponentValue?.toString())
        session.addFieldIfValue(fields, "有效期", expiry)
        if (expiryFromTrack) session.addFieldIfValue(fields, "有效期来源", "磁道数据 57")
        session.addFieldIfValue(fields, "应用生效", effective)
        session.addFieldIfValue(fields, "PAN 序列号", sequence?.toString())
        session.addFieldIfValue(fields, "交易计数器 9F36", atcValue?.let(::counterText))
        session.addFieldIfValue(fields, "联机交易计数器 9F13", onlineAtcValue?.let(::counterText))
        session.addFieldIfValue(fields, "AIP", aip?.let(Hex::string), mono = true)
        session.addFieldIfValue(fields, "AFL", afl?.let(Hex::string), mono = true)
        session.addFieldIfValue(fields, "持卡人姓名", cardholderName)
        session.addFieldIfValue(fields, "芯片能力", "EMV / PBOC 非接触")

        val baseNote = when {
            binInfo != null ->
                "芯片公开卡号、有效期与应用信息；账户余额与账单不在芯片内。发卡行与卡种由离线 BIN 库推断，仅供参考。"
            pan != null ->
                "芯片公开卡号、有效期与应用信息；账户余额与账单不在芯片内。离线 BIN 库未收录该卡号段，发卡行与卡种以卡面为准。"
            else ->
                "芯片公开有效期与应用信息；卡号未公开，无法通过 BIN 识别发卡行。"
        }
        val binNote = when {
            binInfo?.global == true -> " 全球 BIN 数据来自公开离线库，仅供参考。"
            binInfo?.productName != null -> " 卡产品名与卡等级来自公开号段整理，仅供参考。"
            else -> ""
        }
        val identity = CardIdentity(
            title = title,
            subtitle = labelText,
            category = CardCategory.BANK,
            number = pan,
            numberLabel = "卡号",
            numberSensitive = true,
            issuer = binInfo?.let {
                "${it.bankName}（${if (it.global) "全球 BIN" else "BIN"} 推断）"
            },
            city = null,
            province = null,
            validFrom = effective,
            validTo = expiry,
            cardType = kind,
            status = statusFor(expiry),
            protocols = listOf(network),
            country = emvCountry ?: binCountry,
            bin = binInfo?.prefix ?: pan?.take(6),
            note = baseNote + binNote,
            fields = fields
        )

        val wallet = balance?.let {
            WalletInfo(
                label = if (isEc) "电子现金余额" else "芯片电子现金",
                balanceCents = it,
                currency = currency,
                protocol = network,
                source = if (tags.containsKey(0x9F79)) "标签 9F79" else "GET DATA 9F79",
                note = listOfNotNull(
                    labelText,
                    if (currency != "CNY") "应用货币 $currency" else null,
                    "仅芯片电子现金余额，不等于银行账户余额"
                ).joinToString(" · ")
            )
        }
        val warnings = mutableListOf<String>()
        if (pan == null) warnings += "银行卡号未在芯片中公开"
        if (balance == null && isEc) warnings += "电子现金余额读取失败或该应用没有余额"
        if (gpo == null) warnings += "支付应用 ${app.aid} 的 GPO 失败，已尝试直接读取记录文件"
        if (records.isEmpty()) warnings += "支付应用 ${app.aid} 未读取到记录文件"
        if (expiry == null) warnings += "支付应用 ${app.aid} 未公开有效期，无法判断卡片是否到期"
        if (network == CardProtocol.OTHER_PAYMENT) warnings += "支付应用 ${app.aid} 的卡组织未识别，已按应用标签展示"

        val application = CardApplication(
            aid = app.aid,
            label = labelText,
            protocol = network,
            fields = buildList {
                add(CardField("类型", kind))
                add(CardField("卡号", pan?.let(Hex::maskNumber) ?: "芯片未公开", mono = pan != null))
                expiry?.let { add(CardField("有效期", it)) }
                add(CardField("应用货币", currency))
                balance?.let { add(CardField("电子现金余额", Hex.money(it, currency))) }
                if (logTransactions.isNotEmpty()) {
                    add(
                        CardField(
                            if (isEc) "电子现金日志" else "芯片交易日志",
                            "${logTransactions.size} 条"
                        )
                    )
                }
            },
            note = when {
                isEc -> "电子现金应用"
                kind == "信用卡" -> "信用卡应用"
                kind == "借记卡" -> "借记卡应用"
                else -> null
            }
        )

        return AppRead(app.aid, network, labelText, pan, isEc, identity, application, wallet, logTransactions, warnings)
    }

    private fun readGpo(pdol: ByteArray?, fciVersion: ByteArray?): ByteArray? {
        val candidates = buildList {
            if (pdol != null) add(buildPdolData(pdol, fciVersion) ?: ByteArray(0))
            add(ByteArray(0))
        }.distinctBy(Hex::string)
        for ((index, data) in candidates.withIndex()) {
            val label = if (index == 0 && data.isNotEmpty()) "GPO 初始化交易" else "GPO 空 PDOL 重试"
            val commandData = byteArrayOf(0x83.toByte(), data.size.toByte()) + data
            var response = channel.getProcessingOptions(commandData, label)
            if (!response.ok) {
                val noLe = byteArrayOf(0x80.toByte(), 0xA8.toByte(), 0x00, 0x00, commandData.size.toByte()) + commandData
                response = channel.transceive(noLe, "$label（不带 Le）")
            }
            if (response.ok && response.data.isNotEmpty()) return response.data
        }
        return null
    }

    private fun buildPdolData(pdol: ByteArray, fciVersion: ByteArray?): ByteArray? {
        val entries = BerTlv.parseDol(pdol) ?: return null
        val total = entries.sumOf { it.length }
        if (total <= 0 || total > 255) return null
        val out = ByteArray(total)
        var offset = 0
        for (entry in entries) {
            val value = when (entry.tag) {
                0x9F66 -> byteArrayOf(0x36, 0x00, 0x00, 0x00)
                0x9F02, 0x9F03 -> ByteArray(6)
                0x9F1A, 0x5F2A -> byteArrayOf(0x01, 0x56)
                0x9F35 -> byteArrayOf(0x22)
                0x9F33 -> byteArrayOf(0xE0.toByte(), 0xF8.toByte(), 0xC8.toByte())
                0x9F40 -> byteArrayOf(0xF0.toByte(), 0x00, 0xF0.toByte(), 0xA0.toByte(), 0x01)
                0x9F37 -> ByteArray(4).also { random.nextBytes(it) }
                0x9F09 -> fciVersion ?: ByteArray(2)
                0x9F34 -> byteArrayOf(0x42, 0x03, 0x00)
                0x9F36 -> byteArrayOf(0x00, 0x01)
                0x9F7A -> byteArrayOf(0x00)
                else -> ByteArray(entry.length)
            }
            val copy = minOf(entry.length, value.size)
            System.arraycopy(value, 0, out, offset, copy)
            offset += entry.length
        }
        return out
    }

    private fun readRecords(aid: String, protocol: CardProtocol, afl: ByteArray?): List<List<TlvNode>> {
        val records = mutableListOf<List<TlvNode>>()
        val entries = parseAfl(afl)
        if (entries.isNotEmpty()) {
            var count = 0
            for (entry in entries) {
                if (entry.sfi !in 1..30) continue
                for (record in entry.start..entry.end) {
                    if (count >= 32 || channel.remainingMs() <= 0) break
                    val response = channel.readRecord(entry.sfi, record)
                    if (!response.ok) break
                    session.addRaw(aid, protocol, entry.sfi, record, response.data, "银行卡记录")
                    runCatching { BerTlv.parse(response.data) }.getOrNull()?.let { records += it }
                    count++
                }
            }
            if (records.any { hasCardData(it) }) return records
        }

        val probed = probeRecords(aid, protocol)
        if (probed.isNotEmpty()) records += probed
        return records
    }

    private fun probeRecords(aid: String, protocol: CardProtocol): List<List<TlvNode>> {
        val found = mutableListOf<List<TlvNode>>()
        for (sfi in 1..10) {
            var sfiFound = false
            for (record in 1..4) {
                if (channel.remainingMs() <= 0) break
                val response = channel.readRecord(sfi, record)
                if (!response.ok) break
                session.addRaw(aid, protocol, sfi, record, response.data, "探测记录")
                val nodes = runCatching { BerTlv.parse(response.data) }.getOrNull() ?: break
                if (hasCardData(nodes)) {
                    found += nodes
                    sfiFound = true
                    break
                }
            }
            if (sfiFound) break
        }
        return found
    }

    private fun hasCardData(nodes: List<TlvNode>): Boolean {
        val values = BerTlv.values(nodes)
        return values.containsKey(0x5A) || values.containsKey(0x57) ||
            values.containsKey(0x5F24) || values.containsKey(0x9F79)
    }

    private fun parseAfl(afl: ByteArray?): List<AflEntry> {
        if (afl == null || afl.size < 4) return emptyList()
        val out = mutableListOf<AflEntry>()
        var index = 0
        while (index + 4 <= afl.size) {
            val sfi = (afl[index].toInt() ushr 3) and 0x1F
            val start = afl[index + 1].toInt() and 0xFF
            val end = afl[index + 2].toInt() and 0xFF
            if (sfi in 1..30 && start in 1..end) {
                out += AflEntry(sfi, start, end)
            }
            index += 4
        }
        return out
    }

    private fun collectTags(nodes: List<TlvNode>, target: MutableMap<Int, ByteArray>) {
        for (node in BerTlv.walk(nodes)) {
            if (node.children.isEmpty()) target.putIfAbsent(node.tag, node.value)
        }
    }

    private fun tagValue(data: ByteArray, tag: Int): ByteArray? {
        val nodes = runCatching { BerTlv.parse(data) }.getOrNull() ?: return null
        return BerTlv.first(nodes, tag)
    }

    private fun resolveNetwork(aid: String, label: String?, pan: String?): CardProtocol {
        val upper = aid.uppercase()
        val fromAid = when {
            upper.startsWith("A000000333") -> CardProtocol.UNIONPAY
            upper.startsWith("A000000003") -> CardProtocol.VISA
            upper.startsWith("A000000004") -> CardProtocol.MASTERCARD
            upper.startsWith("A000000025") -> CardProtocol.AMEX
            upper.startsWith("A000000065") -> CardProtocol.JCB
            upper.startsWith("A000000152") -> CardProtocol.DISCOVER
            else -> CardProtocol.OTHER_PAYMENT
        }
        if (fromAid != CardProtocol.OTHER_PAYMENT) return fromAid
        networkFromLabel(label)?.let { return it }
        networkFromPan(pan)?.let { return it }
        return CardProtocol.OTHER_PAYMENT
    }

    private fun networkFromLabel(label: String?): CardProtocol? {
        val text = label.orEmpty().lowercase(Locale.ROOT)
        if (text.isBlank()) return null
        return when {
            text.contains("mastercard") || text.contains("maestro") || text.contains("万事达") ->
                CardProtocol.MASTERCARD
            text.contains("unionpay") || text.contains("quickpass") || text.contains("银联") ||
                text.contains("闪付") -> CardProtocol.UNIONPAY
            text.contains("american express") || text.contains("amex") || text.contains("运通") ->
                CardProtocol.AMEX
            text.contains("visa") -> CardProtocol.VISA
            text.contains("jcb") -> CardProtocol.JCB
            text.contains("discover") -> CardProtocol.DISCOVER
            else -> null
        }
    }

    private fun networkFromPan(pan: String?): CardProtocol? {
        val digits = pan?.filter { it.isDigit() } ?: return null
        if (digits.length < 6) return null
        val prefix2 = digits.take(2).toIntOrNull() ?: return null
        val prefix4 = digits.take(4).toIntOrNull() ?: return null
        return when {
            digits.startsWith("4") -> CardProtocol.VISA
            prefix2 in 51..55 || prefix4 in 2221..2720 -> CardProtocol.MASTERCARD
            digits.startsWith("34") || digits.startsWith("37") -> CardProtocol.AMEX
            digits.startsWith("35") -> CardProtocol.JCB
            digits.startsWith("6011") || prefix2 == 65 ||
                prefix4 in 644..649 -> CardProtocol.DISCOVER
            digits.startsWith("62") -> CardProtocol.UNIONPAY
            else -> null
        }
    }

    private fun isElectronicCash(aid: String, label: String?): Boolean {
        val upper = aid.uppercase()
        if (upper.startsWith("A000000333") && upper.endsWith("0104")) return true
        val text = label.orEmpty().lowercase(Locale.ROOT)
        return text.contains("电子现金") || text.contains("e-cash") || text.contains("ecash") ||
            text.contains("electronic cash")
    }

    private fun cardKind(network: CardProtocol, aid: String, label: String?, isEc: Boolean): String {
        if (isEc) return "电子现金"
        val text = label.orEmpty().lowercase(Locale.ROOT)
        val creditWords = listOf("credit", "信用卡", "贷记")
        val debitWords = listOf("debit", "electron", "借记", "储蓄")
        val prepaidWords = listOf("prepaid", "预付")
        if (network == CardProtocol.UNIONPAY) {
            return when {
                creditWords.any { text.contains(it) } -> "信用卡"
                debitWords.any { text.contains(it) } -> "借记卡"
                prepaidWords.any { text.contains(it) } -> "预付卡"
                aid.endsWith("0102") || aid.endsWith("0103") -> "信用卡"
                aid.endsWith("0101") -> "借记卡"
                else -> "银行卡"
            }
        }
        return when {
            creditWords.any { text.contains(it) } -> "信用卡"
            debitWords.any { text.contains(it) } -> "借记卡"
            prepaidWords.any { text.contains(it) } -> "预付卡"
            else -> "银行卡"
        }
    }

    private fun cardTitle(network: CardProtocol, kind: String): String {
        val brand = when (network) {
            CardProtocol.UNIONPAY -> "银联"
            CardProtocol.MASTERCARD -> "万事达"
            CardProtocol.AMEX -> "美国运通"
            CardProtocol.VISA -> "Visa"
            CardProtocol.JCB -> "JCB"
            CardProtocol.DISCOVER -> "Discover"
            else -> "EMV 支付应用"
        }
        return if (brand.any { it in '\u4e00'..'\u9fff' }) "$brand$kind" else "$brand $kind"
    }

    private fun bcdOrAscii(data: ByteArray): String {
        val bcd = Hex.bcd(data)
        if (bcd.isNotBlank()) return bcd
        return Hex.ascii(data).filter { it.isLetterOrDigit() }
    }

    private fun readTagData(tag: Int, note: String): ByteArray? {
        if (channel.remainingMs() < 800) return null
        val response = channel.getData(tag, note)
        if (!response.ok || response.data.isEmpty()) return null
        return tagValue(response.data, tag) ?: response.data
    }

    private fun counterText(data: ByteArray): String = "${Hex.long(data)}（${Hex.string(data)}）"

    private fun currencyIso(numeric: String?): String = when (numeric) {
        null -> "CNY"
        "156" -> "CNY"
        "344" -> "HKD"
        "446" -> "MOP"
        "840" -> "USD"
        "978" -> "EUR"
        "826" -> "GBP"
        "392" -> "JPY"
        "410" -> "KRW"
        "702" -> "SGD"
        "036" -> "AUD"
        "124" -> "CAD"
        "756" -> "CHF"
        "764" -> "THB"
        "458" -> "MYR"
        "608" -> "PHP"
        "704" -> "VND"
        "356" -> "INR"
        "643" -> "RUB"
        "949" -> "TRY"
        "784" -> "AED"
        "682" -> "SAR"
        "901" -> "TWD"
        "352" -> "ISK"
        "578" -> "NOK"
        "752" -> "SEK"
        "208" -> "DKK"
        "616" -> "PLN"
        "203" -> "CZK"
        "348" -> "HUF"
        "946" -> "RON"
        "710" -> "ZAR"
        "484" -> "MXN"
        "986" -> "BRL"
        "032" -> "ARS"
        "152" -> "CLP"
        "170" -> "COP"
        "604" -> "PEN"
        "414" -> "KWD"
        "048" -> "BHD"
        "512" -> "OMR"
        "788" -> "TND"
        else -> numeric
    }

    private fun defaultExponent(currency: String): Int = when (currency) {
        "JPY", "KRW", "CLP", "ISK", "VND" -> 0
        "KWD", "BHD", "OMR", "TND" -> 3
        else -> 2
    }

    private fun track2Expiry(track2: String): String? {
        val tail = track2.substringAfter('D', "").substringBefore('=')
        val digits = tail.filter { it.isDigit() }
        if (digits.length < 4) return null
        val year = digits.take(2).toIntOrNull() ?: return null
        val month = digits.substring(2, 4).toIntOrNull() ?: return null
        if (month !in 1..12) return null
        return runCatching {
            YearMonth.of(2000 + year, month).atEndOfMonth()
                .format(DateTimeFormatter.ISO_LOCAL_DATE)
        }.getOrNull()
    }

    private fun decodeBcdString(data: ByteArray): String? {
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
        return sb.toString().takeIf { it.length >= 8 }
    }

    private fun decodeTrack2(data: ByteArray): String? {
        val sb = StringBuilder()
        for (byte in data) {
            val hi = (byte.toInt() ushr 4) and 0x0F
            val lo = byte.toInt() and 0x0F
            when (hi) {
                in 0..9 -> sb.append(hi)
                0x0D -> sb.append('D')
                0x0F -> return sb.toString().takeIf { it.length > 4 }
                else -> return null
            }
            when (lo) {
                in 0..9 -> sb.append(lo)
                0x0D -> sb.append('D')
                0x0F -> return sb.toString().takeIf { it.length > 4 }
                else -> return null
            }
        }
        return sb.toString().takeIf { it.length > 4 }
    }

    private fun decodeExpiry(data: ByteArray): String? {
        return when (data.size) {
            3 -> Hex.bcd(data)?.takeIf { it.length == 6 }?.let { TransitParsing.formatDate("20$it") }
            4 -> Hex.bcd(data)?.takeIf { it.length == 8 }?.let(TransitParsing::formatDate)
            else -> null
        }
    }

    private fun countryName(code: String?): String? = when (val key = code?.trimStart('0')?.ifBlank { "000" }) {
        null, "000" -> null
        "156" -> "中国"
        "344" -> "中国香港"
        "446" -> "中国澳门"
        "840" -> "美国"
        "392" -> "日本"
        "410" -> "韩国"
        "826" -> "英国"
        "250" -> "法国"
        "276" -> "德国"
        "702" -> "新加坡"
        else -> key
    }

    private fun binCountryName(bin: BankBin): String? {
        val code = bin.countryCode
        if (code != null) {
            val localized = runCatching {
                Locale.Builder()
                    .setRegion(code.uppercase(Locale.ROOT))
                    .build()
                    .getDisplayCountry(Locale.SIMPLIFIED_CHINESE)
            }.getOrNull()
            if (!localized.isNullOrBlank() && !localized.equals(code, ignoreCase = true)) {
                return localized
            }
        }
        return bin.countryName
    }

    companion object {
        const val PPSE_AID = "325041592E5359532E4444463031"
        const val PSE_AID = "315041592E5359532E4444463031"
        const val BANK_CHIP_WARNING =
            "银行卡的账户余额、完整账单和发卡行名称不会存储在芯片中；BIN 识别结果来自内置离线库，仅供参考。"

        private val FOREIGN_NETWORKS = setOf(
            CardProtocol.VISA,
            CardProtocol.MASTERCARD,
            CardProtocol.AMEX,
            CardProtocol.JCB,
            CardProtocol.DISCOVER
        )
    }
}
