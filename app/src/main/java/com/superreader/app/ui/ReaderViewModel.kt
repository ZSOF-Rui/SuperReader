package com.superreader.app.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import android.nfc.Tag
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.superreader.app.BuildConfig
import com.superreader.app.bridge.BridgeCard
import com.superreader.app.bridge.BridgeStatus
import com.superreader.app.bridge.NfcBridgeServer
import com.superreader.app.data.BankBins
import com.superreader.app.data.buildDiagnosticText
import com.superreader.app.data.DemoCards
import com.superreader.app.data.HistoryEntry
import com.superreader.app.data.HistoryStore
import com.superreader.app.data.OctopusNumberStore
import com.superreader.app.data.SavedCard
import com.superreader.app.data.SavedCardStore
import com.superreader.app.data.SettingsStore
import com.superreader.app.data.ThemeMode
import com.superreader.app.data.ThemeStyle
import com.superreader.app.data.TransactionLedgerStore
import com.superreader.app.data.TransitDatabase
import com.superreader.app.data.UpdateCheckResult
import com.superreader.app.data.UpdateChecker
import com.superreader.app.data.UpdateRelease
import com.superreader.app.model.CardCategory
import com.superreader.app.model.CardProtocol
import com.superreader.app.model.DocumentInput
import com.superreader.app.model.ReadReport
import com.superreader.app.model.ReadStage
import com.superreader.app.model.mergeTrips
import com.superreader.app.protocol.CardKeyStore
import com.superreader.app.protocol.CardReader
import com.superreader.app.protocol.CardTransport
import com.superreader.app.protocol.IsoDepTransport
import com.superreader.app.protocol.LabProbe
import com.superreader.app.protocol.LabReport
import com.superreader.app.protocol.NfcFTransport
import com.superreader.app.protocol.OctopusCardNumber
import com.superreader.app.protocol.PairedCardMerger
import com.superreader.app.protocol.PublicKeyLibrary
import com.superreader.app.protocol.SourceCardReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

enum class AppScreen {
    HOME,
    HISTORY,
    SAVED,
    DOCUMENT,
    SETTINGS,
    SUPPORT,
    ABOUT,
    BRIDGE,
    LAB,
    RESULT
}

data class ReaderUiState(
    val screen: AppScreen = AppScreen.HOME,
    val nfcSupported: Boolean = true,
    val nfcEnabled: Boolean = false,
    val reading: Boolean = false,
    val stage: ReadStage = ReadStage.IDLE,
    val progress: String = "正在等待卡片…",
    val report: ReadReport? = null,
    val reportFromHistory: Boolean = false,
    val returnScreen: AppScreen = AppScreen.HOME,
    val aboutReturn: AppScreen = AppScreen.HOME,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val themeStyle: ThemeStyle = ThemeStyle.BRAND,
    val autoSaveHistory: Boolean = true,
    val showFullPan: Boolean = false,
    val history: List<HistoryEntry> = emptyList(),
    val savedCards: List<SavedCard> = emptyList(),
    val savedId: String? = null,
    val savedName: String? = null,
    val documentInput: DocumentInput? = null,
    val bridgeStatus: BridgeStatus = BridgeStatus(),
    val labReport: LabReport? = null,
    val labWriteTest: Boolean = false,
    val labError: String? = null,
    val waitingForOctopusFeliCa: Boolean = false,
    val cardKeys: List<CardKeyStore.Entry> = emptyList(),
    val ledgerCardCount: Int = 0,
    val startupUpdate: UpdateRelease? = null,
    val message: String? = null
)

class ReaderViewModel(application: Application) : AndroidViewModel(application) {
    private val database: TransitDatabase by lazy { TransitDatabase.get(application) }
    private val octopusNumberStore by lazy { OctopusNumberStore(application) }
    private val bankBins: BankBins by lazy {
        BankBins.fromAssets(
            application,
            includeProductNames = true,
            includeGlobal = BuildConfig.PREVIEW || BuildConfig.DEV
        )
    }
    private val historyStore = HistoryStore(application)
    private val appContext: Context = application
    private val savedCardStore = SavedCardStore(application)
    private val ledgerStore = TransactionLedgerStore(application)
    private val settingsStore = SettingsStore(application)
    private val busy = AtomicBoolean(false)
    private val startupUpdateChecked = AtomicBoolean(false)
    private var bridgeServer: NfcBridgeServer? = null
    private var bridgeJob: Job? = null
    private var awaitingOctopusReport: ReadReport? = null
    private var awaitingOctopusBridgeWaiting: Boolean = false
    private var octopusWaitJob: Job? = null

    private val _state = MutableStateFlow(
        ReaderUiState(
            history = historyStore.load(),
            savedCards = withLedger(savedCardStore.load()),
            themeMode = settingsStore.themeMode(),
            themeStyle = settingsStore.themeStyle(),
            autoSaveHistory = settingsStore.autoSaveHistory(),
            cardKeys = CardKeyStore.load(application),
            ledgerCardCount = ledgerStore.cardCount()
        )
    )
    val state = _state.asStateFlow()

    init {
        // 只预热相对较小的站点表；BIN 大表延迟到确实识别出银行卡应用后再加载，避免拖慢启动与交通卡首连。
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { database }
        }
    }

    private fun withLedger(cards: List<SavedCard>): List<SavedCard> {
        if (cards.isEmpty()) return cards
        val reports = runCatching {
            ledgerStore.overlayReports(cards.map { it.report })
        }.getOrDefault(cards.map { it.report })
        return cards.mapIndexed { index, card ->
            val report = reports.getOrElse(index) { card.report }
            if (report === card.report) card else card.copy(report = report)
        }
    }

    fun refreshNfc(supported: Boolean, enabled: Boolean) {
        _state.update { it.copy(nfcSupported = supported, nfcEnabled = enabled) }
    }

    fun checkStartupUpdate() {
        if (!startupUpdateChecked.compareAndSet(false, true)) return
        viewModelScope.launch {
            val result = runCatching {
                UpdateChecker.check(
                    currentCode = BuildConfig.VERSION_CODE,
                    channel = BuildConfig.UPDATE_CHANNEL,
                    expectedPackage = UpdateChecker.expectedPackage(),
                    currentBuildId = BuildConfig.BUILD_ID,
                    currentBuiltAt = BuildConfig.BUILD_TIME
                )
            }.getOrNull() ?: return@launch
            when (result) {
                is UpdateCheckResult.Available -> {
                    val release = result.release
                    val alreadyPrompted =
                        settingsStore.promptedUpdateKey() == release.promptKey ||
                            (release.buildId.isNullOrBlank() &&
                                release.versionCode <= settingsStore.promptedUpdateCode())
                    if (!alreadyPrompted) {
                        _state.update { it.copy(startupUpdate = release) }
                    }
                }
                is UpdateCheckResult.UpToDate -> {
                    val latest = result.latest
                    maybeShowStartupNotice(
                        if (latest != null) {
                            "启动检查更新：已是最新 ${latest.versionName} (${latest.versionCode})"
                        } else {
                            "启动检查更新：已是最新版本"
                        }
                    )
                }
                is UpdateCheckResult.Failed -> {
                    maybeShowStartupNotice("启动检查更新失败，可在设置中重试")
                }
            }
        }
    }

    private fun maybeShowStartupNotice(text: String) {
        if (BuildConfig.EDITION != "stable" && BuildConfig.EDITION != "preview") return
        if (settingsStore.startupNoticeBuildId() == BuildConfig.BUILD_ID) return
        settingsStore.saveStartupNoticeBuildId(BuildConfig.BUILD_ID)
        showMessage(text)
    }

    fun dismissStartupUpdate() {
        val release = _state.value.startupUpdate ?: return
        settingsStore.savePromptedUpdateCode(release.versionCode)
        settingsStore.savePromptedUpdateKey(release.promptKey)
        _state.update { it.copy(startupUpdate = null) }
    }

    fun readTag(transport: CardTransport) {
        if (_state.value.screen == AppScreen.DOCUMENT && _state.value.documentInput == null) {
            transport.close()
            return
        }
        val pendingDocument = _state.value.documentInput
        if (pendingDocument != null && transport !is IsoDepTransport) {
            transport.close()
            showMessage("证件读取需要 ISO-DEP 卡片，请重新贴证或返回首页。")
            return
        }
        val pendingOctopus = awaitingOctopusReport
        if (pendingOctopus != null && transport !is NfcFTransport) {
            clearOctopusWait()
        }
        if (!busy.compareAndSet(false, true)) {
            transport.close()
            return
        }
        val bridgeWaiting = bridgeServer?.isWaitingForCard() == true
        if (bridgeWaiting) bridgeServer?.markReading()
        _state.update {
            it.copy(
                reading = true,
                stage = ReadStage.CONNECTING,
                progress = "正在连接卡片…",
                report = null,
                reportFromHistory = false,
                showFullPan = false,
                message = null,
                waitingForOctopusFeliCa = it.waitingForOctopusFeliCa && transport is NfcFTransport
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            var report = runCatching {
                CardReader(
                    transport,
                    database,
                    document = pendingDocument,
                    bankBinsProvider = { bankBins },
                    experimental = BuildConfig.EXPERIMENTAL,
                    cardKeys = importedKeys()
                ).read { progress ->
                    _state.update {
                        it.copy(
                            stage = progress.stage,
                            progress = progress.message.ifBlank { it.progress }
                        )
                    }
                }
            }.getOrNull()?.withMergedTrips()

            val baseOctopus = pendingOctopus?.takeIf { transport is NfcFTransport }
            if (report != null && baseOctopus != null) {
                val merged = PairedCardMerger.mergeTUnionOctopus(baseOctopus, report)
                clearOctopusWait()
                report = merged ?: baseOctopus.copy(
                    warnings = (baseOctopus.warnings +
                        "NFC-F 应答未识别为八达通，已保留交通联合结果").distinct()
                )
            }
            if (report == null) {
                if (baseOctopus != null) {
                    val pendingBridge = awaitingOctopusBridgeWaiting
                    clearOctopusWait()
                    val partial = baseOctopus.copy(
                        warnings = (baseOctopus.warnings +
                            "已切换 NFC-F 尝试读取八达通，但 FeliCa 读取失败；已保留交通联合结果").distinct()
                    )
                    finalizeReport(partial, pendingBridge)
                    return@launch
                }
                busy.set(false)
                if (bridgeWaiting) bridgeServer?.failPending("read-failed")
                _state.update {
                    it.copy(
                        reading = false,
                        stage = ReadStage.ERROR,
                        progress = "",
                        message = "读卡失败，请重新贴卡"
                    )
                }
                return@launch
            }

            val needsOctopusFeliCa = BuildConfig.EXPERIMENTAL &&
                pendingDocument == null &&
                transport is IsoDepTransport &&
                awaitingOctopusReport == null &&
                CardProtocol.OCTOPUS !in report.identity.protocols &&
                PairedCardMerger.isOctopusTUnion(report)
            if (needsOctopusFeliCa) {
                awaitingOctopusReport = report
                awaitingOctopusBridgeWaiting = bridgeWaiting
                busy.set(false)
                _state.update {
                    it.copy(
                        reading = true,
                        stage = ReadStage.READING_TRANSIT,
                        progress = "已读取交通联合，正在切换 FeliCa 读取八达通…请保持贴卡",
                        waitingForOctopusFeliCa = true,
                        report = null
                    )
                }
                octopusWaitJob?.cancel()
                octopusWaitJob = viewModelScope.launch {
                    delay(OCTOPUS_WAIT_MS)
                    val base = awaitingOctopusReport ?: return@launch
                    val bridge = awaitingOctopusBridgeWaiting
                    awaitingOctopusReport = null
                    awaitingOctopusBridgeWaiting = false
                    val warned = base.copy(
                        warnings = (base.warnings +
                            "已切换 NFC-F 尝试读取八达通，但未检测到 FeliCa 应答；已保留交通联合结果").distinct()
                    )
                    finalizeReport(warned, bridge)
                }
                return@launch
            }

            finalizeReport(report, bridgeWaiting)
        }
    }

    private fun clearOctopusWait() {
        octopusWaitJob?.cancel()
        octopusWaitJob = null
        awaitingOctopusReport = null
        awaitingOctopusBridgeWaiting = false
        if (_state.value.waitingForOctopusFeliCa) {
            _state.update { it.copy(waitingForOctopusFeliCa = false) }
        }
    }

    private fun finalizeReport(report: ReadReport, bridgeWaiting: Boolean) {
        val prepared = applyOctopusNumbers(report)
        if (bridgeWaiting) {
            bridgeServer?.deliver(
                BridgeCard(
                    title = prepared.identity.title,
                    category = prepared.identity.category.display,
                    text = buildDiagnosticText(
                        prepared,
                        prepared.transactions,
                        BuildConfig.VERSION_NAME,
                        BuildConfig.VERSION_CODE
                    ),
                    scannedAt = prepared.scannedAtEpochMs,
                    partial = prepared.partial
                )
            )
        }

        val shouldSave = _state.value.autoSaveHistory &&
            !prepared.demo &&
            prepared.identity.protocols.isNotEmpty() &&
            prepared.identity.category != CardCategory.DOCUMENT
        val storedReport = if (shouldSave || prepared.transactions.isNotEmpty()) {
            runCatching { ledgerStore.mergeReport(prepared) }.getOrDefault(prepared)
        } else {
            prepared
        }
        val history = if (!shouldSave) {
            _state.value.history
        } else {
            runCatching { historyStore.add(storedReport) }.getOrElse { _state.value.history }
        }
        val ledgerCount = runCatching { ledgerStore.cardCount() }
            .getOrDefault(_state.value.ledgerCardCount)
        _state.update {
            it.copy(
                reading = false,
                screen = AppScreen.RESULT,
                stage = ReadStage.DONE,
                progress = "",
                report = storedReport,
                reportFromHistory = false,
                returnScreen = it.previousScreen(),
                showFullPan = false,
                history = history,
                ledgerCardCount = ledgerCount,
                savedId = null,
                savedName = null,
                documentInput = null,
                waitingForOctopusFeliCa = false
            )
        }
        busy.set(false)
    }

    private fun applyOctopusNumbers(report: ReadReport): ReadReport {
        if (!OctopusCardNumber.hasOctopus(report)) return report
        val idm = OctopusCardNumber.idmOf(report)
        val saved = idm?.let { runCatching { octopusNumberStore.get(it) }.getOrNull() }
        return if (!saved.isNullOrBlank() && idm != null) {
            OctopusCardNumber.enrich(report, idm, saved)
        } else {
            OctopusCardNumber.withCardNumberHint(report)
        }
    }

    /** 把用户从实体卡面读到的 8/9 位八达通卡号仅保存在本机，并按 FeliCa IDm 关联。 */
    fun setOctopusNumber(raw: String): Boolean {
        val report = _state.value.report ?: return false
        val idm = OctopusCardNumber.idmOf(report)
        if (idm == null) {
            showMessage("当前结果未找到八达通 FeliCa IDm")
            return false
        }
        val number = OctopusCardNumber.normalize(raw)
        if (number == null) {
            showMessage("请输入卡面 8 位或 9 位八达通卡号")
            return false
        }
        octopusNumberStore.save(idm, number)
        _state.update { it.copy(report = OctopusCardNumber.enrich(report, idm, number)) }
        showMessage("八达通卡号已仅保存在本机")
        return true
    }

    fun readSourceTag(tag: Tag) {
        if (_state.value.screen == AppScreen.DOCUMENT && _state.value.documentInput == null) {
            return
        }
        if (_state.value.documentInput != null) {
            showMessage("证件读取需要 ISO-DEP 卡片，请重新贴证或返回首页。")
            return
        }
        if (!busy.compareAndSet(false, true)) return
        val bridgeWaiting = bridgeServer?.isWaitingForCard() == true
        if (bridgeWaiting) bridgeServer?.markReading()
        _state.update {
            it.copy(
                reading = true,
                stage = ReadStage.CONNECTING,
                progress = "正在读取公开源数据…",
                report = null,
                reportFromHistory = false,
                showFullPan = false,
                message = null
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            val report = runCatching { SourceCardReader.buildReport(tag) }.getOrNull()
            if (report == null) {
                busy.set(false)
                if (bridgeWaiting) bridgeServer?.failPending("read-failed")
                _state.update {
                    it.copy(
                        reading = false,
                        stage = ReadStage.ERROR,
                        progress = "",
                        message = "读取源数据失败，请重新贴卡"
                    )
                }
                return@launch
            }

            if (bridgeWaiting) {
                bridgeServer?.deliver(
                    BridgeCard(
                        title = report.identity.title,
                        category = report.identity.category.display,
                        text = buildDiagnosticText(
                            report,
                            report.transactions,
                            BuildConfig.VERSION_NAME,
                            BuildConfig.VERSION_CODE
                        ),
                        scannedAt = report.scannedAtEpochMs,
                        partial = report.partial
                    )
                )
            }

            _state.update {
                it.copy(
                    reading = false,
                    screen = AppScreen.RESULT,
                    stage = ReadStage.DONE,
                    progress = "",
                    report = report,
                    reportFromHistory = false,
                    returnScreen = it.previousScreen(),
                    showFullPan = false,
                    savedId = null,
                    savedName = null,
                    documentInput = null
                )
            }
            busy.set(false)
        }
    }

    fun openDemo(card: com.superreader.app.data.DemoCard) {
        if (busy.get()) return
        val report = DemoCards.create(card).withMergedTrips()
        _state.update {
            it.copy(
                screen = AppScreen.RESULT,
                report = report,
                reportFromHistory = false,
                returnScreen = it.previousScreen(),
                showFullPan = false,
                reading = false,
                savedId = null,
                savedName = null
            )
        }
    }

    fun openHistoryEntry(entry: HistoryEntry) {
        val report = runCatching {
            ledgerStore.overlayReport(entry.report(), includeArchive = false)
        }.getOrDefault(entry.report()).withMergedTrips()
        _state.update {
            it.copy(
                screen = AppScreen.RESULT,
                report = report,
                reportFromHistory = true,
                returnScreen = it.previousScreen(),
                showFullPan = false,
                savedId = null,
                savedName = null
            )
        }
    }

    fun openHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            val history = runCatching { historyStore.load() }.getOrDefault(_state.value.history)
            _state.update { it.copy(screen = AppScreen.HISTORY, history = history) }
        }
    }

    fun openSavedCards() {
        viewModelScope.launch(Dispatchers.IO) {
            val stored = runCatching { savedCardStore.load() }.getOrDefault(_state.value.savedCards)
            val cards = runCatching { withLedger(stored) }.getOrDefault(stored)
            _state.update { it.copy(screen = AppScreen.SAVED, savedCards = cards) }
        }
    }

    fun openDocument() {
        if (busy.get()) return
        _state.update {
            it.copy(
                screen = AppScreen.DOCUMENT,
                documentInput = null,
                report = null,
                reportFromHistory = false,
                showFullPan = false,
                savedId = null,
                savedName = null
            )
        }
    }

    fun startDocumentRead(input: DocumentInput) {
        _state.update { it.copy(documentInput = input, message = null) }
    }

    fun cancelDocumentRead() {
        _state.update { it.copy(documentInput = null) }
    }

    fun openSavedCard(card: SavedCard) {
        val report = runCatching { ledgerStore.overlayReport(card.report) }
            .getOrDefault(card.report)
            .withMergedTrips()
        _state.update {
            it.copy(
                screen = AppScreen.RESULT,
                report = report,
                reportFromHistory = false,
                returnScreen = AppScreen.SAVED,
                showFullPan = false,
                savedId = card.id,
                savedName = card.name
            )
        }
    }

    fun saveCurrentCard(name: String) {
        val report = _state.value.report ?: return
        if (report.demo) return
        val existingId = _state.value.savedId
        viewModelScope.launch(Dispatchers.IO) {
            val storedReport = runCatching { ledgerStore.mergeReport(report) }
                .getOrDefault(report)
            val cards = runCatching {
                if (existingId != null) {
                    savedCardStore.rename(existingId, name)
                } else {
                    savedCardStore.save(storedReport, name)
                }
            }.getOrDefault(_state.value.savedCards)
            val active = cards.firstOrNull { it.id == existingId }
                ?: cards.firstOrNull()
            val mergedCards = runCatching { withLedger(cards) }.getOrDefault(cards)
            _state.update {
                it.copy(
                    savedCards = mergedCards,
                    savedId = active?.id ?: it.savedId,
                    savedName = active?.name ?: it.savedName,
                    message = "已保存到本机"
                )
            }
        }
    }

    fun saveTransactionNote(fingerprint: String, note: String?) {
        val report = _state.value.report ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val updated = runCatching { ledgerStore.setNote(report, fingerprint, note) }.getOrNull()
            if (updated == null) {
                _state.update { it.copy(message = "备注保存失败") }
                return@launch
            }
            _state.update { state ->
                val cards = state.savedCards.map { card ->
                    if (card.id == state.savedId) card.copy(report = updated) else card
                }
                state.copy(
                    report = updated,
                    savedCards = cards,
                    message = if (note.isNullOrBlank()) "已删除备注" else "备注已保存到本机"
                )
            }
        }
    }

    fun clearLedger() {
        viewModelScope.launch(Dispatchers.IO) {
            ledgerStore.clear()
            _state.update {
                it.copy(ledgerCardCount = 0, message = "已清空本机交易累计")
            }
        }
    }

    fun renameSavedCard(id: String, name: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val cards = runCatching { withLedger(savedCardStore.rename(id, name)) }
                .getOrDefault(_state.value.savedCards)
            _state.update {
                it.copy(
                    savedCards = cards,
                    savedName = if (it.savedId == id) name else it.savedName
                )
            }
        }
    }

    fun deleteSavedCard(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val cards = runCatching { withLedger(savedCardStore.delete(id)) }
                .getOrDefault(_state.value.savedCards)
            _state.update {
                it.copy(
                    savedCards = cards,
                    savedId = if (it.savedId == id) null else it.savedId,
                    savedName = if (it.savedId == id) null else it.savedName
                )
            }
        }
    }

    fun openSettings() {
        _state.update { it.copy(screen = AppScreen.SETTINGS) }
    }

    fun openBridge() {
        if (!BuildConfig.DEV || BuildConfig.LAB) return
        _state.update { it.copy(screen = AppScreen.BRIDGE) }
    }

    fun startBridge() {
        if (!BuildConfig.DEV || BuildConfig.LAB || bridgeServer != null) return
        val server = NfcBridgeServer()
        val started = runCatching { server.start() }.isSuccess
        if (!started) {
            _state.update {
                it.copy(
                    bridgeStatus = BridgeStatus(
                        error = "无法在 8848–8857 端口启动监听，请检查是否有其他应用占用端口"
                    )
                )
            }
            return
        }
        bridgeServer = server
        bridgeJob = viewModelScope.launch {
            server.status.collect { status ->
                _state.update { it.copy(bridgeStatus = status) }
            }
        }
    }

    fun stopBridge() {
        bridgeJob?.cancel()
        bridgeJob = null
        bridgeServer?.stop()
        bridgeServer = null
        _state.update { it.copy(bridgeStatus = BridgeStatus()) }
    }

    fun closeBridge() {
        stopBridge()
        backHome()
    }

    fun openLab() {
        if (!BuildConfig.LAB) return
        _state.update {
            it.copy(
                screen = AppScreen.LAB,
                labReport = null,
                labError = null,
                reading = false,
                showFullPan = false
            )
        }
    }

    fun setLabWriteTest(enabled: Boolean) {
        if (!BuildConfig.LAB) return
        _state.update { it.copy(labWriteTest = enabled) }
    }

    fun isLabActive(): Boolean = BuildConfig.LAB && _state.value.screen == AppScreen.LAB

    private fun importedKeys(): List<PublicKeyLibrary.Key> =
        CardKeyStore.keysFor(appContext)

    fun importCardKeys(text: String): Int {
        val added = CardKeyStore.add(appContext, text)
        _state.update {
            it.copy(
                cardKeys = CardKeyStore.load(appContext),
                message = if (added > 0) {
                    "已导入 $added 把密钥，仅保存在本机"
                } else {
                    "未识别到 12 位十六进制密钥"
                }
            )
        }
        return added
    }

    fun importCardKeysFrom(uri: Uri): Int {
        val text = runCatching {
            appContext.contentResolver.openInputStream(uri)?.use {
                String(it.readBytes(), Charsets.UTF_8)
            }
        }.getOrNull()
        if (text.isNullOrBlank()) {
            _state.update { it.copy(message = "密钥文件读取失败") }
            return 0
        }
        return importCardKeys(text)
    }

    fun removeCardKey(index: Int) {
        CardKeyStore.removeAt(appContext, index)
        _state.update { it.copy(cardKeys = CardKeyStore.load(appContext)) }
    }

    fun clearCardKeys() {
        CardKeyStore.clear(appContext)
        _state.update { it.copy(cardKeys = emptyList(), message = "已清空本机密钥") }
    }

    fun runLabProbe(tag: Tag) {
        if (!isLabActive()) return
        if (!busy.compareAndSet(false, true)) return
        val writeTest = _state.value.labWriteTest
        _state.update {
            it.copy(
                reading = true,
                stage = ReadStage.IDENTIFYING,
                progress = if (writeTest) "深度探测并执行写入恢复测试…" else "深度探测中，请保持卡片贴合…",
                labError = null,
                message = null
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            val report = runCatching {
                LabProbe(tag, writeTest, importedKeys(), db = database).run()
            }.getOrNull()
            busy.set(false)
            _state.update {
                it.copy(
                    reading = false,
                    stage = if (report != null) ReadStage.DONE else ReadStage.ERROR,
                    progress = "",
                    labReport = report ?: it.labReport,
                    labError = if (report == null) "深度探测失败，请重新贴卡" else null
                )
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        settingsStore.saveThemeMode(mode)
        _state.update { it.copy(themeMode = mode) }
    }

    fun setThemeStyle(style: ThemeStyle) {
        settingsStore.saveThemeStyle(style)
        _state.update { it.copy(themeStyle = style) }
    }

    fun setAutoSaveHistory(enabled: Boolean) {
        settingsStore.saveAutoSaveHistory(enabled)
        _state.update { it.copy(autoSaveHistory = enabled) }
    }

    fun openSupport() {
        _state.update { it.copy(screen = AppScreen.SUPPORT) }
    }

    fun openAbout() {
        _state.update {
            it.copy(
                screen = AppScreen.ABOUT,
                aboutReturn = if (it.screen == AppScreen.SETTINGS) AppScreen.SETTINGS else AppScreen.HOME
            )
        }
    }

    fun backFromAbout() {
        _state.update {
            it.copy(
                screen = it.aboutReturn,
                aboutReturn = AppScreen.HOME
            )
        }
    }

    fun backHome() {
        clearOctopusWait()
        if (_state.value.screen == AppScreen.BRIDGE) stopBridge()
        _state.update {
            it.copy(
                screen = AppScreen.HOME,
                report = null,
                reportFromHistory = false,
                aboutReturn = AppScreen.HOME,
                showFullPan = false,
                savedId = null,
                savedName = null,
                documentInput = null
            )
        }
    }

    fun backFromResult() {
        clearOctopusWait()
        val target = _state.value.returnScreen
        _state.update {
            it.copy(
                screen = target,
                report = null,
                reportFromHistory = false,
                showFullPan = false,
                savedId = null,
                savedName = null,
                documentInput = null
            )
        }
    }

    fun togglePan() {
        _state.update { it.copy(showFullPan = !it.showFullPan) }
    }

    fun deleteHistory(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val history = runCatching { historyStore.delete(id) }.getOrElse { _state.value.history }
            _state.update { it.copy(history = history) }
        }
    }

    fun clearHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            val history = runCatching { historyStore.clear() }.getOrElse { emptyList() }
            _state.update { it.copy(history = history) }
        }
    }

    fun showMessage(message: String) {
        _state.update { it.copy(message = message) }
    }

    fun clearMessage() {
        _state.update { it.copy(message = null) }
    }

    private companion object {
        const val OCTOPUS_WAIT_MS = 15_000L
    }
}

private fun ReaderUiState.previousScreen(): AppScreen =
    when (screen) {
        AppScreen.HOME, AppScreen.DOCUMENT, AppScreen.SETTINGS, AppScreen.ABOUT,
        AppScreen.RESULT -> AppScreen.HOME
        AppScreen.SAVED -> AppScreen.SAVED
        else -> screen
    }

private fun ReadReport.withMergedTrips(): ReadReport = copy(
    transactions = mergeTrips(transactions),
    variants = variants.map { variant ->
        variant.copy(transactions = mergeTrips(variant.transactions))
    }
)
