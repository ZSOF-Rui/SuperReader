package com.superreader.app.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.superreader.app.BuildConfig
import com.superreader.app.data.UpdateRelease
import com.superreader.app.model.ReadStage
import com.superreader.app.ui.components.NfcWaves
import com.superreader.app.ui.screens.AboutScreen
import com.superreader.app.ui.screens.BridgeScreen
import com.superreader.app.ui.screens.DocumentScreen
import com.superreader.app.ui.screens.HistoryScreen
import com.superreader.app.ui.screens.HomeScreen
import com.superreader.app.ui.screens.LabScreen
import com.superreader.app.ui.screens.ResultScreen
import com.superreader.app.ui.screens.SavedCardsScreen
import com.superreader.app.ui.screens.SettingsScreen
import com.superreader.app.ui.screens.SupportScreen
import com.superreader.app.ui.theme.CanvasBg
import com.superreader.app.ui.theme.Ink
import com.superreader.app.ui.theme.InkSecondary
import com.superreader.app.ui.theme.Mist
import com.superreader.app.ui.theme.Paper
import com.superreader.app.ui.theme.Pine
import com.superreader.app.ui.theme.PineDeep
import com.superreader.app.ui.theme.PineSoft
import kotlinx.coroutines.delay

@Composable
fun SuperReaderApp(viewModel: ReaderViewModel, onOpenNfcSettings: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        delay(900)
        viewModel.checkStartupUpdate()
    }

    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearMessage()
    }

    BackHandler(enabled = state.reading || state.screen != AppScreen.HOME) {
        if (state.reading) return@BackHandler
        when (state.screen) {
            AppScreen.RESULT -> viewModel.backFromResult()
            AppScreen.DOCUMENT -> {
                if (state.documentInput != null) viewModel.cancelDocumentRead() else viewModel.backHome()
            }
            AppScreen.HISTORY, AppScreen.SAVED, AppScreen.SETTINGS -> viewModel.backHome()
            AppScreen.SUPPORT -> viewModel.openSettings()
            AppScreen.ABOUT -> viewModel.backFromAbout()
            AppScreen.BRIDGE -> viewModel.closeBridge()
            AppScreen.LAB -> viewModel.backHome()
            AppScreen.HOME -> Unit
        }
    }

    Scaffold(
        containerColor = CanvasBg,
        contentWindowInsets = WindowInsets.safeDrawing.exclude(WindowInsets.ime),
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (state.screen) {
                AppScreen.HOME -> HomeScreen(
                    state = state,
                    onHistory = viewModel::openHistory,
                    onSaved = viewModel::openSavedCards,
                    onDocument = viewModel::openDocument,
                    onSettings = viewModel::openSettings,
                    onHistoryEntry = viewModel::openHistoryEntry,
                    onDemo = viewModel::openDemo,
                    onLab = viewModel::openLab,
                    onOpenNfcSettings = onOpenNfcSettings
                )

                AppScreen.DOCUMENT -> DocumentScreen(
                    pending = state.documentInput,
                    nfcEnabled = state.nfcEnabled,
                    onBack = viewModel::backHome,
                    onStart = viewModel::startDocumentRead,
                    onCancel = viewModel::cancelDocumentRead,
                    onOpenNfcSettings = onOpenNfcSettings
                )

                AppScreen.HISTORY -> HistoryScreen(
                    history = state.history,
                    onBack = viewModel::backHome,
                    onEntry = viewModel::openHistoryEntry,
                    onDelete = viewModel::deleteHistory,
                    onClear = viewModel::clearHistory,
                    onDemo = viewModel::openDemo
                )

                AppScreen.SAVED -> SavedCardsScreen(
                    cards = state.savedCards,
                    onBack = viewModel::backHome,
                    onOpen = viewModel::openSavedCard,
                    onRename = viewModel::renameSavedCard,
                    onDelete = viewModel::deleteSavedCard,
                    onReadCard = viewModel::backHome
                )

                AppScreen.SETTINGS -> SettingsScreen(
                    themeMode = state.themeMode,
                    themeStyle = state.themeStyle,
                    autoSaveHistory = state.autoSaveHistory,
                    historyCount = state.history.size,
                    ledgerCardCount = state.ledgerCardCount,
                    cardKeys = state.cardKeys,
                    onThemeMode = viewModel::setThemeMode,
                    onThemeStyle = viewModel::setThemeStyle,
                    onAutoSaveHistory = viewModel::setAutoSaveHistory,
                    onClearHistory = viewModel::clearHistory,
                    onClearLedger = viewModel::clearLedger,
                    onImportKeys = { viewModel.importCardKeys(it) },
                    onImportKeysFromFile = { viewModel.importCardKeysFrom(it) },
                    onRemoveCardKey = viewModel::removeCardKey,
                    onClearCardKeys = viewModel::clearCardKeys,
                    onSupport = viewModel::openSupport,
                    onAbout = viewModel::openAbout,
                    onBridge = viewModel::openBridge,
                    onBack = viewModel::backHome
                )

                AppScreen.BRIDGE -> BridgeScreen(
                    status = state.bridgeStatus,
                    onStart = viewModel::startBridge,
                    onStop = viewModel::stopBridge,
                    onBack = viewModel::closeBridge
                )

                AppScreen.SUPPORT -> SupportScreen(onBack = viewModel::openSettings)

                AppScreen.ABOUT -> AboutScreen(onBack = viewModel::backFromAbout)

                AppScreen.LAB -> LabScreen(
                    report = state.labReport,
                    writeTest = state.labWriteTest,
                    error = state.labError,
                    cardKeys = state.cardKeys,
                    onWriteTestChange = viewModel::setLabWriteTest,
                    onImportKeys = { viewModel.importCardKeys(it) },
                    onImportKeysFromFile = { viewModel.importCardKeysFrom(it) },
                    onRemoveCardKey = viewModel::removeCardKey,
                    onClearCardKeys = viewModel::clearCardKeys,
                    onClear = { viewModel.openLab() },
                    onBack = viewModel::backHome
                )

                AppScreen.RESULT -> {
                    val report = state.report
                    if (report == null) {
                        LaunchedEffect(Unit) { viewModel.backHome() }
                    } else {
                        ResultScreen(
                            report = report,
                            fromHistory = state.reportFromHistory,
                            showFullPan = state.showFullPan,
                            savedName = state.savedName,
                            onTogglePan = viewModel::togglePan,
                            onSave = viewModel::saveCurrentCard,
                            onSaveNote = viewModel::saveTransactionNote,
                            onSaveOctopusNumber = viewModel::setOctopusNumber,
                            onBack = viewModel::backFromResult,
                            onRescan = viewModel::backHome
                        )
                    }
                }
            }

            if (state.reading) {
                ReadingOverlay(state, document = state.documentInput != null)
            }
        }
    }

    state.startupUpdate?.let { release ->
        StartupUpdateDialog(
            release = release,
            onDownload = {
                runCatching {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse(release.downloadUrl))
                    )
                }
                viewModel.dismissStartupUpdate()
            },
            onDismiss = viewModel::dismissStartupUpdate
        )
    }
}

@Composable
private fun StartupUpdateDialog(
    release: UpdateRelease,
    onDownload: () -> Unit,
    onDismiss: () -> Unit
) {
    val sameVersion = release.versionCode == BuildConfig.VERSION_CODE
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (sameVersion) "发现 ${release.versionName} 的新构建" else "发现新版本 ${release.versionName}",
                color = Ink
            )
        },
        text = {
            Column {
                Text(
                    text = buildString {
                        if (sameVersion) {
                            append("公开构建已更新，版本号仍是 ${release.versionName} (${release.versionCode})")
                        } else {
                            append("当前版本低于公开版本 ${release.versionName} (${release.versionCode})")
                        }
                        release.sizeBytes?.let { append(" · ${formatUpdateSize(it)}") }
                        append(" · 来源：${release.source.label}")
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Ink
                )
                release.buildId?.takeIf { it.isNotBlank() }?.let { buildId ->
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "构建标识：$buildId",
                        style = MaterialTheme.typography.bodySmall,
                        color = Mist
                    )
                }
                if (release.notes.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    release.notes.take(4).forEach { note ->
                        Text(
                            text = "· $note",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "启动时只读取版本清单，不上传卡片数据。下载后请核对 SHA-256；同一构建只提示一次，也可在设置中再次检查。",
                    style = MaterialTheme.typography.bodySmall,
                    color = Mist
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDownload) {
                Text("打开下载", color = Pine)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("稍后", color = InkSecondary)
            }
        },
        containerColor = Paper
    )
}

private fun formatUpdateSize(bytes: Long): String =
    if (bytes >= 1024 * 1024) {
        "%.1f MB".format(bytes / 1024.0 / 1024.0)
    } else {
        "%d KB".format(bytes / 1024)
    }

@Composable
private fun ReadingOverlay(state: ReaderUiState, document: Boolean) {
    val transition = rememberInfiniteTransition(label = "reading-pulse")
    val scale by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "reading-scale"
    )

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {},
        color = CanvasBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(148.dp)
                    .clip(CircleShape)
                    .background(PineSoft)
                    .graphicsLayer(scaleX = scale, scaleY = scale),
                contentAlignment = Alignment.Center
            ) {
                NfcWaves(modifier = Modifier.size(width = 86.dp, height = 86.dp))
            }
            Spacer(Modifier.height(28.dp))
            Text(
                text = if (document) "正在读取证件" else "正在读卡",
                style = MaterialTheme.typography.headlineSmall,
                color = Ink
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = state.progress.ifBlank { "正在等待卡片…" },
                style = MaterialTheme.typography.bodyMedium,
                color = InkSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(22.dp))
            LinearProgressIndicator(
                modifier = Modifier
                    .width(196.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(50)),
                color = Pine,
                trackColor = PineSoft
            )
            Spacer(Modifier.height(26.dp))
            val steps = if (document) {
                listOf(
                    "连接" to ReadStage.CONNECTING,
                    "识别" to ReadStage.IDENTIFYING,
                    "证件认证" to ReadStage.READING_DOCUMENT,
                    "整理" to ReadStage.PARSING
                )
            } else {
                listOf(
                    "连接" to ReadStage.CONNECTING,
                    "识别" to ReadStage.IDENTIFYING,
                    "交通卡" to ReadStage.READING_TRANSIT,
                    "银行卡" to ReadStage.READING_PAYMENT,
                    "整理" to ReadStage.PARSING
                )
            }
            val order = steps.map { it.second }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                steps.forEach { (label, stage) ->
                    StageDot(label, state.stage, stage, order)
                }
            }
            Spacer(Modifier.height(26.dp))
            Text(
                text = if (document) {
                    "请保持证件贴合手机背面，不要移动"
                } else {
                    "请保持卡片贴合手机背面，不要移动"
                },
                style = MaterialTheme.typography.bodySmall,
                color = Mist,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (document) {
                    "BAC 认证与机读区读取通常需要 2–5 秒"
                } else {
                    "读取通常需要 1–3 秒，银行卡应用会稍慢"
                },
                style = MaterialTheme.typography.bodySmall,
                color = Mist,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun StageDot(
    label: String,
    current: ReadStage,
    stage: ReadStage,
    order: List<ReadStage>
) {
    val currentIndex = order.indexOf(current).let { if (it < 0) 0 else it }
    val index = order.indexOf(stage).let { if (it < 0) 0 else it }
    val (dot, text) = when {
        index < currentIndex -> Pine to InkSecondary
        index == currentIndex -> Pine to Pine
        else -> Mist.copy(alpha = 0.45f) to Mist.copy(alpha = 0.6f)
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(if (index == currentIndex) 7.dp else 5.dp)
                .clip(CircleShape)
                .background(dot)
        )
        Spacer(Modifier.height(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = text
        )
    }
}
