package com.superreader.app.protocol

import android.nfc.tech.MifareClassic
import com.superreader.app.data.BankBins
import com.superreader.app.data.TransitDatabase
import com.superreader.app.model.CardCategory
import com.superreader.app.model.CardField
import com.superreader.app.model.CardIdentity
import com.superreader.app.model.CardProtocol
import com.superreader.app.model.CardStatus
import com.superreader.app.model.CardVariant
import com.superreader.app.model.DocumentInput
import com.superreader.app.model.ReadProgress
import com.superreader.app.model.ReadReport
import com.superreader.app.model.ReadStage
import com.superreader.app.model.TransactionInfo
import com.superreader.app.model.WalletInfo
import com.superreader.app.model.statusFor

class CardReader(
    private val transport: CardTransport,
    private val database: TransitDatabase? = null,
    private val clock: () -> Long = System::currentTimeMillis,
    private val document: DocumentInput? = null,
    private val bankBins: BankBins? = null,
    private val bankBinsProvider: (() -> BankBins?)? = null,
    private val experimental: Boolean = false,
    private val cardKeys: List<PublicKeyLibrary.Key> = emptyList()
) {
    fun read(onProgress: (ReadProgress) -> Unit = {}): ReadReport {
        val channel = ApduChannel(transport)
        val session = ReadSession(database)

        fun progress(stage: ReadStage, message: String) {
            runCatching { onProgress(ReadProgress(stage, message)) }
        }

        try {
            progress(ReadStage.CONNECTING, "正在连接卡片…")
            if (document == null && experimental && transport is FelicaTransport) {
                transport.connect()
                transport.timeoutMs = 3000
                progress(ReadStage.READING_TRANSIT, "读取八达通余额…")
                val octopusClaimed = OctopusReader(transport, session).read()
                var claimed = octopusClaimed
                if (!octopusClaimed) {
                    progress(ReadStage.READING_TRANSIT, "读取日本交通 IC 卡…")
                    val suicaClaimed = SuicaReader(transport, session).read()
                    if (suicaClaimed) {
                        session.warnings.removeAll { it.contains("未识别到八达通") }
                    }
                    claimed = suicaClaimed
                }
                if (!claimed) {
                    progress(ReadStage.READING_TRANSIT, "尝试识别全球 FeliCa 卡…")
                    val globalClaimed = GlobalFelicaReader(transport, session).read()
                    if (!globalClaimed) {
                        progress(ReadStage.READING_TRANSIT, "读取卡内公开源数据…")
                        applySourceIdentity(transport, session, "FeliCa 卡仅显示 IDm 与可读的 NDEF 源数据。")
                    }
                }
            } else if (document == null && experimental && transport is MifareBlockTransport) {
                transport.connect()
                transport.timeoutMs = 3000
                progress(ReadStage.READING_TRANSIT, "读取悠游卡…")
                val easyCardClaimed = EasyCardReader(transport, session).read()
                var classicClaimed = easyCardClaimed
                if (!easyCardClaimed) {
                    progress(ReadStage.READING_TRANSIT, "尝试按公开密钥识别全球 MIFARE Classic 卡…")
                    classicClaimed = GlobalClassicReader(transport, session, cardKeys).read()
                }
                if (!classicClaimed) {
                    progress(ReadStage.READING_TRANSIT, "尝试读取 MIFARE 公开扇区…")
                    classicClaimed = CampusClassicReader(transport, session, extraKeys = cardKeys).read()
                }
                if (!classicClaimed) {
                    progress(ReadStage.READING_TRANSIT, "读取卡内公开源数据…")
                    applySourceIdentity(transport, session, "MIFARE 卡仅显示 UID 与可读的 NDEF 源数据。")
                }
            } else if (document == null && experimental && transport is MifareUltralightTransport) {
                channel.connect()
                channel.setBudget(10_000)
                progress(ReadStage.READING_TRANSIT, "读取 NFC 标签公开存储区…")
                val claimed = MifareUltralightReader(transport, session).read()
                if (!claimed) {
                    progress(ReadStage.READING_TRANSIT, "读取卡内公开源数据…")
                    applySourceIdentity(transport, session, "MIFARE Ultralight 仅显示 UID 与可读的 NDEF 源数据。")
                }
            } else {
                channel.connect()
                if (document != null) {
                    channel.setTimeout(10_000)
                    channel.setBudget(30_000)
                    progress(ReadStage.READING_DOCUMENT, "读取证件机读区…")
                    val present = EmrtdReader(channel, session).read(document)
                    if (!present) {
                        session.warnOnce("未检测到 ICAO 电子证件应用，已按普通 NFC 卡读取。")
                        readCards(channel, session, ::progress)
                    }
                } else {
                    channel.setBudget(22_000)
                    readCards(channel, session, ::progress)
                    if (!session.hasTransit && !session.hasPayment) {
                        val detected = runCatching { EmrtdReader(channel, session).detect() }
                            .getOrDefault(false)
                        if (detected) {
                            session.warnOnce("检测到电子证件芯片。请从首页进入「证件读取」，输入证件号码、出生日期与有效期后重新贴证。")
                        } else {
                            val legacy = LegacyCardReader(channel, session)
                            val idClaimed = experimental && legacy.readChinaId()
                            progress(ReadStage.READING_TRANSIT, "尝试识别全球 DESFire 卡…")
                            val globalClaimed = !idClaimed && experimental &&
                                GlobalDesfireReader(channel, session).read()
                            val desfireClaimed = !idClaimed && !globalClaimed && experimental &&
                                legacy.readDesfire()
                            if (!idClaimed && !globalClaimed && !desfireClaimed) {
                                runCatching { channel.close() }
                                val classicClaimed = experimental &&
                                    readMifareCompat(transport.tag, session, ::progress)
                                if (!classicClaimed) {
                                    progress(ReadStage.READING_TRANSIT, "读取卡内公开源数据…")
                                    applySourceIdentity(
                                        transport,
                                        session,
                                        "ISO-DEP 卡仅显示 UID 与可读的 NDEF 源数据。"
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } catch (failure: Throwable) {
            session.partial = true
            val message = failure.message ?: failure.javaClass.simpleName
            val prefix = if (failure is CardGoneException) "读卡中断" else "读卡异常"
            session.warnOnce("$prefix：$message")
            progress(ReadStage.ERROR, "$prefix：$message")
        } finally {
            channel.close()
        }

        progress(ReadStage.PARSING, "整理卡内数据…")
        return buildReport(channel, session)
    }

    private fun applySourceIdentity(
        transport: CardTransport,
        session: ReadSession,
        noteSuffix: String? = null
    ) {
        runCatching { transport.close() }
        val records = SourceCardReader.readNdef(transport.tag)
        session.setSourceIdentity(
            SourceCardReader.buildIdentity(transport.uidHex, transport.tech, records, noteSuffix)
        )
        records.forEachIndexed { index, record ->
            session.addRawHex(
                "NDEF",
                CardProtocol.UNKNOWN,
                NDEF_SFI,
                index,
                record.payloadHex,
                "NDEF #${index + 1} ${record.summary}"
            )
        }
        session.warnOnce("仅显示 UID / NDEF 等公开源数据；未尝试密钥、写卡或克隆。")
    }

    private fun readMifareCompat(
        tag: android.nfc.Tag?,
        session: ReadSession,
        progress: (ReadStage, String) -> Unit
    ): Boolean {
        val mifare = tag?.let { runCatching { MifareClassic.get(it) }.getOrNull() } ?: return false
        val classic = MifareClassicTransport(mifare)
        return try {
            progress(ReadStage.READING_TRANSIT, "尝试读取 MIFARE 兼容区公开扇区…")
            classic.connect()
            classic.timeoutMs = 3000
            CampusClassicReader(classic, session, dualInterface = true, extraKeys = cardKeys).read()
        } catch (_: Throwable) {
            false
        } finally {
            runCatching { classic.close() }
        }
    }

    private fun readCards(
        channel: ApduChannel,
        session: ReadSession,
        progress: (ReadStage, String) -> Unit
    ) {
        progress(ReadStage.IDENTIFYING, "识别卡内应用…")
        progress(ReadStage.READING_TRANSIT, "读取交通卡应用…")
        if (experimental) {
            // 岭南通双标卡 APPY 必须先选；失败仅多一条 SELECT，不影响后续 TU/CU。
            LocalTransitReader(channel, session).readLingnanEarly()
        }
        TUnionReader(channel, session).read()
        val campusClaimed = if (experimental) {
            progress(ReadStage.READING_TRANSIT, "探测校园卡扩展…")
            LegacyCardReader(channel, session).readCampus()
        } else false
        if (!campusClaimed) {
            CityUnionReader(channel, session).read()
        }
        progress(ReadStage.READING_PAYMENT, "读取银行卡应用…")
        EmvReader(channel, session, bankBins, bankBinsProvider).read()
        if (experimental) {
            // 纯银行卡已由 PPSE/EMV 明确识别，不再继续一轮私有 DF、Calypso 与海外交通 AID 探测。
            // 先试 AID 型海外交通应用，命中后不再付出私有 DF/Calypso 的额外探测时间。
            progress(ReadStage.READING_TRANSIT, "尝试读取澳门通应用…")
            val macauClaimed = if (!session.hasPayment || session.hasTransit) {
                MacauPassReader(channel, session).read()
            } else false
            if (!macauClaimed && !session.hasTransit && !session.hasPayment) {
                progress(ReadStage.READING_TRANSIT, "尝试读取 T-money 应用…")
                val tMoneyClaimed = TMoneyReader(channel, session).read()
                if (!tMoneyClaimed) {
                    progress(ReadStage.READING_TRANSIT, "尝试读取 EZ-Link 应用…")
                    EZLinkReader(channel, session).read()
                }
            }
            if (!session.hasTransit && !session.hasPayment) {
                progress(ReadStage.READING_TRANSIT, "尝试读取地方交通卡…")
                LocalTransitReader(channel, session).read()
                progress(ReadStage.READING_TRANSIT, "尝试读取 Calypso 公开文件…")
                CalypsoReader(channel, session).read()
            } else if (session.hasTransit && !session.hasPayment &&
                CardProtocol.LOCAL_TRANSIT !in session.transitIdentities &&
                LocalTransitReader.hasKnownDualTransitTarget(session)
            ) {
                // 天府通、岭南通等全国通/联名卡同时有交联和私有本地钱包；
                // 已命中交联后继续按 IIN/卡名定向读取本地钱包与天府通次卡。
                progress(ReadStage.READING_TRANSIT, "读取联名卡本地钱包…")
                LocalTransitReader(channel, session).read()
            }
        }
    }

    private fun buildReport(channel: ApduChannel, session: ReadSession): ReadReport {
        val transactions = session.transactions
            .distinctBy { transactionKey(it) }
            .sortedWith(
                compareByDescending<TransactionInfo> { it.date + it.time }
                    .thenByDescending { it.amountCents }
            )
        val wallets = session.wallets.distinctBy { "${it.protocol}|${it.label}|${it.balanceCents}|${it.currency}" }

        if (transactions.isNotEmpty()) {
            session.warnings.removeAll { it.contains("未读取到交易记录") }
        }
        if (wallets.isEmpty() && session.hasTransit) {
            session.warnOnce("未读取到卡内余额")
        }
        if (session.partial) {
            session.warnOnce("读卡过程中断，已保留成功读取的部分数据")
        }
        if (!session.hasTransit && !session.hasPayment && !session.hasDocument &&
            session.sourceIdentity == null
        ) {
            session.warnOnce("未识别到已知的交通卡或银行卡应用，可能不是标准非接触 CPU 卡")
        }

        val identity = mergeIdentity(session, channel)
        return ReadReport(
            uid = channel.uidHex.orEmpty(),
            tech = channel.tech,
            scannedAtEpochMs = clock(),
            identity = identity,
            wallets = wallets,
            transactions = transactions,
            applications = session.applications,
            variants = buildVariants(session, wallets, transactions),
            rawFiles = session.rawFiles,
            logs = channel.logs + session.extraLogs,
            warnings = session.warnings,
            partial = session.partial,
            demo = false,
            photoJpeg = session.documentPhoto
        )
    }

    internal fun buildVariants(
        session: ReadSession,
        wallets: List<WalletInfo>,
        transactions: List<TransactionInfo>
    ): List<CardVariant> {
        if (session.documentIdentity != null) return emptyList()
        if (session.paymentApps.size <= 1) return emptyList()
        val transit = mergeTransitIdentities(session)
        val transitWallets = wallets.filter { it.protocol.isTransit }
        val transitTransactions = transactions.filter { it.protocol.isTransit }

        // 同网络、同卡号的应用并入一个变体（例如万事达主应用与 Maestro 副应用），
        // 避免同一账户因卡种文案不同（储蓄卡/借记卡）出现两个几乎相同的条目。
        val grouped = session.paymentApps
            .sortedByDescending { it.preferred }
            .groupBy(::paymentVariantGroupKey)

        val built = grouped.map { (_, apps) ->
            val primary = apps.first()
            val variantIdentity = if (transit != null) {
                combineTransitBank(transit, primary.identity)
            } else {
                primary.identity
            }
            val variant = CardVariant(
                id = primary.aid,
                protocol = primary.protocol,
                label = listOfNotNull(primary.protocol.display, primary.identity.cardType)
                    .distinct()
                    .joinToString(" · "),
                identity = variantIdentity,
                wallets = (transitWallets + apps.flatMap { it.wallets })
                    .distinctBy { "${it.protocol}|${it.balanceCents}|${it.currency}" },
                transactions = (transitTransactions + apps.flatMap { it.transactions })
                    .distinctBy(::transactionKey)
                    .sortedWith(
                        compareByDescending<TransactionInfo> { it.date + it.time }
                            .thenByDescending { it.amountCents }
                    ),
                applicationAid = primary.aid
            )
            Triple(variant, primary.identity.number, primary.label)
        }

        val labelCounts = built.groupingBy { it.first.label }.eachCount()
        return built.map { (variant, pan, appLabel) ->
            if ((labelCounts[variant.label] ?: 0) <= 1) {
                variant
            } else {
                val suffix = pan?.takeLast(4)?.takeIf { it.length == 4 }
                    ?: appLabel.orEmpty().take(12).takeIf { it.isNotBlank() }
                    ?: variant.applicationAid.orEmpty().takeLast(4)
                variant.copy(label = "${variant.label} · $suffix")
            }
        }
    }

    private fun mergeIdentity(session: ReadSession, channel: ApduChannel): CardIdentity {
        val document = session.documentIdentity
        val transit = mergeTransitIdentities(session)
        val bank = session.bankIdentity
        val source = session.sourceIdentity
        val base = when {
            document != null -> document
            transit != null && bank != null -> combineTransitBank(transit, bank)
            transit != null -> transit
            bank != null -> bank
            source != null -> source
            else -> {
                val uid = channel.uidHex
                CardIdentity(
                    title = if (session.partial) "读卡未完成" else "未识别的非接触卡",
                    subtitle = channel.tech.ifBlank { "NFC / ISO 14443" },
                    category = CardCategory.UNKNOWN,
                    number = null,
                    issuer = null,
                    status = CardStatus.UNKNOWN,
                    protocols = emptyList(),
                    note = if (session.partial) "卡片在读取过程中离开感应区或应用不可访问。" else "未匹配到交通联合、城市一卡通或 EMV/PBOC 应用。",
                    fields = buildList {
                        if (!uid.isNullOrBlank()) add(CardField("UID", uid, mono = true))
                        if (channel.tech.isNotBlank()) add(CardField("射频技术", channel.tech))
                        errorField(session)?.let { add(it) }
                    }
                )
            }
        }

        val fields = base.fields.toMutableList()
        if (base.category != CardCategory.DOCUMENT &&
            base.category != CardCategory.SOURCE &&
            fields.none { it.label == "制卡时间" }
        ) {
            fields += CardField(
                "制卡时间",
                base.validFrom?.let { "芯片未公开（可参考应用生效日期）" } ?: "芯片未公开"
            )
        }
        return base.copy(
            fields = fields,
            status = if (base.status == CardStatus.UNKNOWN) statusFor(base.validTo) else base.status
        )
    }

    private fun mergeTransitIdentities(session: ReadSession): CardIdentity? {
        val primary = session.transitIdentity ?: return null
        val secondaries = session.transitIdentities.entries
            .filter { (protocol, _) -> protocol != primary.protocols.firstOrNull() }
            .map { it.value }
        if (secondaries.isEmpty()) return primary
        return combineTransitChannels(primary, secondaries)
    }

    private fun combineTransitChannels(
        primary: CardIdentity,
        secondaries: List<CardIdentity>
    ): CardIdentity {
        val protocols = (primary.protocols + secondaries.flatMap { it.protocols }).distinct()
        val channelText = protocols.joinToString(" · ") { "${it.badge} ${it.display}" }
        val isTuCu = protocols == listOf(CardProtocol.T_UNION, CardProtocol.CITY_UNION)
        return primary.copy(
            category = CardCategory.TRANSIT,
            protocols = protocols,
            fields = primary.fields + buildList {
                secondaries.forEach { secondary ->
                    addAll(TransitChannelFields.forSecondary(secondary))
                }
                add(CardField("交易通道", channelText))
            },
            note = if (isTuCu) {
                "交通联合 + 城市一卡通双通道；交易记录已合并，并按 TU / CU 标注所属通道。"
            } else {
                "${protocols.joinToString(" + ") { it.display }} 多应用交通卡；" +
                    "交易记录已合并，并按 $channelText 标注所属通道。"
            },
            status = statusFor(
                (listOfNotNull(primary.validTo) + secondaries.mapNotNull { it.validTo })
                    .maxOrNull()
            )
        )
    }

    private fun combineTransitBank(transit: CardIdentity, bank: CardIdentity): CardIdentity = transit.copy(
        category = CardCategory.DUAL,
        protocols = (transit.protocols + bank.protocols).distinct(),
        fields = transit.fields + buildList {
            add(CardField("另含应用", bank.title))
            bank.issuer?.let { add(CardField("银行卡发卡行", it)) }
            bank.cardType?.let { add(CardField("银行卡种", it)) }
            bank.number?.let { add(CardField("银行卡号（脱敏）", Hex.maskNumber(it), mono = true)) }
            bank.validTo?.let { add(CardField("银行卡有效期", Hex.prettyDate(it) ?: it)) }
        },
        note = "交通卡 + 银行卡双应用；银行卡账户信息不在芯片内公开。",
        status = statusFor(transit.validTo ?: bank.validTo)
    )

    private fun errorField(session: ReadSession): CardField? =
        session.warnings.firstOrNull { it.startsWith("读卡") }?.let { CardField("状态", it) }

    private fun transactionKey(transaction: TransactionInfo): String = listOf(
        transaction.protocol.name,
        transaction.date,
        transaction.time,
        transaction.amountCents.toString(),
        transaction.direction.name,
        transaction.terminal.orEmpty(),
        transaction.station.orEmpty(),
        transaction.title
    ).joinToString("|")

    /**
     * 一张实体卡上的不同支付应用通常以 PAN 区分账户；但中信等人民币美国运通借记卡
     * 会同时个人化境内 AMEX China 与境外 AMEX 两套 AID，并可能给出不同 PAN。
     * 对同一卡组织、同一发卡行、同一卡种（储蓄卡/借记卡只视为措辞差异）的应用合并展示，
     * 避免把同一张实体卡显示成两张储蓄卡。其他卡组织仍只按同网络同 PAN 合并。
     */
    private fun paymentVariantGroupKey(app: PaymentAppRead): String {
        if (app.protocol == CardProtocol.AMEX) {
            val kind = normalizedCardKind(app.identity.cardType)
            val issuer = app.identity.issuer?.trim().orEmpty()
            if (kind.isNotBlank() && issuer.isNotBlank()) {
                return "${app.protocol.name}|$issuer|$kind"
            }
        }
        return listOf(
            app.protocol.name,
            app.identity.number ?: "aid:${app.aid}"
        ).joinToString("|")
    }

    private fun normalizedCardKind(value: String?): String = when (value?.trim().orEmpty()) {
        "储蓄卡", "借记卡" -> "借记卡"
        "贷记卡", "信用卡" -> "信用卡"
        else -> value?.trim().orEmpty()
    }

    private companion object {
        const val NDEF_SFI = 0x4E44
    }
}
