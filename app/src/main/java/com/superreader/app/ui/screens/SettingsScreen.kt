package com.superreader.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.superreader.app.BuildConfig
import com.superreader.app.data.SourceStatus
import com.superreader.app.data.ThemeMode
import com.superreader.app.data.ThemeStyle
import com.superreader.app.data.UpdateCheckResult
import com.superreader.app.data.UpdateChecker
import com.superreader.app.protocol.CardKeyStore
import com.superreader.app.protocol.PublicKeyLibrary
import kotlinx.coroutines.launch
import com.superreader.app.ui.components.Panel
import com.superreader.app.ui.components.SectionHeader
import com.superreader.app.ui.components.SimpleTopBar
import com.superreader.app.ui.theme.Danger
import com.superreader.app.ui.theme.Hairline
import com.superreader.app.ui.theme.Ink
import com.superreader.app.ui.theme.InkSecondary
import com.superreader.app.ui.theme.Mist
import com.superreader.app.ui.theme.Paper
import com.superreader.app.ui.theme.Pine
import com.superreader.app.ui.theme.PineSoft

@Composable
fun SettingsScreen(
    themeMode: ThemeMode,
    themeStyle: ThemeStyle,
    autoSaveHistory: Boolean,
    historyCount: Int,
    ledgerCardCount: Int,
    cardKeys: List<CardKeyStore.Entry>,
    onThemeMode: (ThemeMode) -> Unit,
    onThemeStyle: (ThemeStyle) -> Unit,
    onAutoSaveHistory: (Boolean) -> Unit,
    onClearHistory: () -> Unit,
    onClearLedger: () -> Unit,
    onImportKeys: (String) -> Unit,
    onImportKeysFromFile: (Uri) -> Unit,
    onRemoveCardKey: (Int) -> Unit,
    onClearCardKeys: () -> Unit,
    onSupport: () -> Unit,
    onAbout: () -> Unit,
    onBridge: () -> Unit,
    onBack: () -> Unit
) {
    var showUpdate by remember { mutableStateOf(false) }
    var showClearHistory by remember { mutableStateOf(false) }
    var showClearLedger by remember { mutableStateOf(false) }
    var showThemePicker by remember { mutableStateOf(false) }
    var updateChecking by remember { mutableStateOf(false) }
    var updateResult by remember { mutableStateOf<UpdateCheckResult?>(null) }
    var keysPage by remember { mutableStateOf(false) }
    val updateScope = rememberCoroutineScope()
    val context = LocalContext.current

    fun checkForUpdates() {
        showUpdate = true
        updateChecking = true
        updateResult = null
        updateScope.launch {
            updateResult = UpdateChecker.check(
                currentCode = BuildConfig.VERSION_CODE,
                channel = BuildConfig.UPDATE_CHANNEL,
                expectedPackage = UpdateChecker.expectedPackage(),
                currentBuildId = BuildConfig.BUILD_ID,
                currentBuiltAt = BuildConfig.BUILD_TIME
            )
            updateChecking = false
        }
    }

    BackHandler(enabled = keysPage) { keysPage = false }

    if (keysPage) {
        MifareKeysPage(
            cardKeys = cardKeys,
            onImportKeys = onImportKeys,
            onImportKeysFromFile = onImportKeysFromFile,
            onRemoveCardKey = onRemoveCardKey,
            onClearCardKeys = onClearCardKeys,
            onBack = { keysPage = false }
        )
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SimpleTopBar(title = "设置", onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Panel {
                    SectionHeader(
                        title = "外观",
                        subtitle = if (BuildConfig.PREVIEW) {
                            "主题颜色与明暗模式"
                        } else {
                            "跟随系统会随手机深色模式自动切换"
                        }
                    )
                    Spacer(Modifier.height(10.dp))
                    if (BuildConfig.PREVIEW) {
                        ThemeSettingRow(
                            style = themeStyle,
                            onClick = { showThemePicker = true }
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    ThemeMode.entries.forEachIndexed { index, mode ->
                        ThemeOption(
                            mode = mode,
                            selected = themeMode == mode,
                            onClick = { onThemeMode(mode) }
                        )
                        if (index < ThemeMode.entries.lastIndex) {
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                }
            }

            item {
                Panel {
                    SectionHeader(
                        title = "读卡与数据",
                        subtitle = "历史只保存在本机，不会上传"
                    )
                    Spacer(Modifier.height(6.dp))
                    AutoSaveRow(enabled = autoSaveHistory, onEnabled = onAutoSaveHistory)
                    Divider()
                    SettingRow(
                        title = "清空读卡历史",
                        detail = if (historyCount > 0) {
                            "本机 $historyCount 条脱敏摘要，我的卡包不受影响"
                        } else {
                            "暂无历史记录"
                        },
                        trailing = if (historyCount > 0) "清空" else "无记录",
                        enabled = historyCount > 0,
                        onClick = { showClearHistory = true }
                    )
                    Divider()
                    SettingRow(
                        title = "本机交易累计",
                        detail = if (ledgerCardCount > 0) {
                            "$ledgerCardCount 张卡的历次交易与备注，只存在本机"
                        } else {
                            "读卡后自动合并历次交易，突破卡内 30 条上限"
                        },
                        trailing = if (ledgerCardCount > 0) "清空" else "暂无",
                        enabled = ledgerCardCount > 0,
                        onClick = { showClearLedger = true }
                    )
                    Divider()
                    SettingRow(
                        title = "MIFARE 密钥库",
                        detail = if (cardKeys.isEmpty()) {
                            "尚未导入，内置 ${PublicKeyLibrary.MIFARE_CLASSIC.size} 把公开密钥"
                        } else {
                            "已导入 ${cardKeys.size} / ${CardKeyStore.MAX_KEYS} 把，只存在本机"
                        },
                        trailing = "管理",
                        onClick = { keysPage = true }
                    )
                }
            }

            if (BuildConfig.DEV && !BuildConfig.LAB) {
                item {
                    Panel(padding = 8.dp) {
                        SettingRow(
                            title = "手机读卡桥接",
                            detail = "让 Windows 开发版调用这台手机的 NFC",
                            trailing = "开发版",
                            onClick = onBridge
                        )
                    }
                }
            }

            item {
                Panel(padding = 8.dp) {
                    SettingRow(
                        title = "支持与隐私",
                        detail = "支持标准、读卡限制、权限与数据来源",
                        onClick = onSupport
                    )
                    Divider()
                    SettingRow(
                        title = "检查更新",
                        detail = "启动时会自动检查；也可从这里从官网、GitHub 与镜像三路复查",
                        trailing = "检查",
                        onClick = { checkForUpdates() }
                    )
                    Divider()
                    SettingRow(
                        title = "关于卡阅",
                        detail = "版本 ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · 应用介绍",
                        onClick = onAbout
                    )
                }
            }

            item {
                Column(modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) {
                    Text(
                        text = "卡阅 ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.labelSmall,
                        color = Mist
                    )
                    if (BuildConfig.EDITION == "lab") {
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "实验室版使用独立包名，仅供本人测试自己的卡：可读 MIFARE 尾块，并可选写入恢复测试。它不进入官网、镜像、GitHub Release 或更新清单；更新检查按预览通道比较。请勿分发。",
                            style = MaterialTheme.typography.bodySmall,
                            color = Mist
                        )
                    } else if (BuildConfig.EDITION == "dev") {
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "开发版与正式版、预览版使用独立包名，可同时安装；三者的历史与卡包互不相通。开发版包含四套配色、两种实验证件、全量卡产品名与手机读卡桥接。",
                            style = MaterialTheme.typography.bodySmall,
                            color = Mist
                        )
                    } else if (BuildConfig.EDITION == "preview") {
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "预览版与正式版、开发版使用独立包名，可同时安装；三者的历史与卡包互不相通。预览版包含四套配色、两种实验证件、全量卡产品名与手机读卡桥接。",
                            style = MaterialTheme.typography.bodySmall,
                            color = Mist
                        )
                    }
                }
            }
        }
    }

    if (showClearHistory) {
        AlertDialog(
            onDismissRequest = { showClearHistory = false },
            title = { Text("清空读卡历史？", color = Ink) },
            text = {
                Text(
                    text = "将删除本机保存的 $historyCount 条脱敏摘要，无法恢复。我的卡包不受影响。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary
                )
            },
            dismissButton = {
                TextButton(onClick = { showClearHistory = false }) {
                    Text("取消", color = InkSecondary)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearHistory()
                        showClearHistory = false
                    }
                ) {
                    Text("清空", color = Danger)
                }
            },
            containerColor = Paper
        )
    }

    if (showClearLedger) {
        AlertDialog(
            onDismissRequest = { showClearLedger = false },
            title = { Text("清空本机交易累计？", color = Ink) },
            text = {
                Text(
                    text = "将删除本机累计的 $ledgerCardCount 张卡交易记录与全部交易备注，无法恢复。我的卡包与读卡历史不受影响。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary
                )
            },
            dismissButton = {
                TextButton(onClick = { showClearLedger = false }) {
                    Text("取消", color = InkSecondary)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearLedger()
                        showClearLedger = false
                    }
                ) {
                    Text("清空", color = Danger)
                }
            },
            containerColor = Paper
        )
    }

    if (showThemePicker) {
        AlertDialog(
            onDismissRequest = { showThemePicker = false },
            title = { Text("主题颜色", color = Ink) },
            text = {
                Column {
                    ThemeStyle.entries.forEachIndexed { index, style ->
                        ThemeChoiceRow(
                            style = style,
                            selected = themeStyle == style,
                            onClick = {
                                onThemeStyle(style)
                                showThemePicker = false
                            }
                        )
                        if (index < ThemeStyle.entries.lastIndex) {
                            Spacer(Modifier.height(6.dp))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "四套配色都支持浅色、深色与跟随系统；主题只改变颜色，不改字体、圆角与页面结构。",
                        style = MaterialTheme.typography.bodySmall,
                        color = Mist
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemePicker = false }) {
                    Text("关闭", color = Pine)
                }
            },
            containerColor = Paper
        )
    }

    if (showUpdate) {
        AlertDialog(
            onDismissRequest = { if (!updateChecking) showUpdate = false },
            title = { Text("检查更新", color = Ink) },
            text = {
                Column {
                    Text(
                        text = "当前版本：${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Ink
                    )
                    Spacer(Modifier.height(10.dp))
                    if (updateChecking) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = Pine
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "正在同时查询官网、GitHub 与镜像…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Ink
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "只读取版本清单，不上传卡片数据。",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    } else {
                        when (val result = updateResult) {
                            is UpdateCheckResult.Available -> UpdateAvailableContent(result)
                            is UpdateCheckResult.UpToDate -> UpdateUpToDateContent(result)
                            is UpdateCheckResult.Failed -> UpdateFailedContent(result)
                            null -> Text(
                                text = "尚未检查。",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                    }
                }
            },
            confirmButton = {
                when (val result = updateResult) {
                    is UpdateCheckResult.Available -> TextButton(onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(result.release.downloadUrl))
                        runCatching { context.startActivity(intent) }
                        showUpdate = false
                    }) {
                        Text("打开下载", color = Pine)
                    }
                    is UpdateCheckResult.Failed -> TextButton(onClick = { checkForUpdates() }) {
                        Text("重试", color = Pine)
                    }
                    else -> TextButton(onClick = { showUpdate = false }) {
                        Text("关闭", color = Pine)
                    }
                }
            },
            dismissButton = if (!updateChecking && updateResult is UpdateCheckResult.Available) {
                {
                    TextButton(onClick = { showUpdate = false }) {
                        Text("稍后", color = InkSecondary)
                    }
                }
            } else {
                null
            },
            containerColor = Paper
        )
    }
}

@Composable
private fun MifareKeysPage(
    cardKeys: List<CardKeyStore.Entry>,
    onImportKeys: (String) -> Unit,
    onImportKeysFromFile: (Uri) -> Unit,
    onRemoveCardKey: (Int) -> Unit,
    onClearCardKeys: () -> Unit,
    onBack: () -> Unit
) {
    var showKeyPaste by remember { mutableStateOf(false) }
    var keyPasteText by remember { mutableStateOf("") }
    var showClearKeys by remember { mutableStateOf(false) }
    val keyFilePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onImportKeysFromFile(uri) }

    Column(modifier = Modifier.fillMaxSize()) {
        SimpleTopBar(title = "MIFARE 密钥库", onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Panel {
                    SectionHeader(
                        title = "本机密钥",
                        subtitle = if (BuildConfig.LAB) {
                            "只存在本机，与实验室 → 密钥库共用同一份数据"
                        } else {
                            "只用来读自己的校园卡、门禁卡与会员卡"
                        }
                    )
                    Spacer(Modifier.height(6.dp))
                    SettingRow(
                        title = "从文件导入",
                        detail = "txt / csv 均可，每行一把 12 位十六进制密钥，可带标签",
                        trailing = "选择",
                        onClick = { keyFilePicker.launch(arrayOf("*/*")) }
                    )
                    Divider()
                    SettingRow(
                        title = "粘贴密钥",
                        detail = "例如 A0A1A2A3A4A5 宿舍门禁",
                        trailing = "粘贴",
                        onClick = { showKeyPaste = true }
                    )
                    cardKeys.forEachIndexed { index, entry ->
                        Divider()
                        KeyRow(
                            label = entry.label,
                            maskedHex = maskKey(entry.hex),
                            onRemove = { onRemoveCardKey(index) }
                        )
                    }
                    if (cardKeys.isNotEmpty()) {
                        Divider()
                        SettingRow(
                            title = "清空密钥库",
                            detail = "已导入 ${cardKeys.size} / ${CardKeyStore.MAX_KEYS} 把，删除后本机不再保留",
                            trailing = "清空",
                            onClick = { showClearKeys = true }
                        )
                    }
                }
            }

            item {
                Panel {
                    SectionHeader(title = "使用边界", subtitle = "读到什么取决于卡与密钥")
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "内置 ${PublicKeyLibrary.MIFARE_CLASSIC.size} 把公开密钥始终排在最前；" +
                            "导入密钥只在公开密钥打不开扇区时按 Key A、Key B 各试一次，" +
                            "不做字典爆破。密钥值只留在本机应用目录，不写进读卡报告与诊断导出，界面也只显示首尾各几位。",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "导入后无需重启应用；返回设置或直接贴卡即可使用。",
                        style = MaterialTheme.typography.bodySmall,
                        color = Mist
                    )
                }
            }
        }
    }

    if (showKeyPaste) {
        AlertDialog(
            onDismissRequest = { showKeyPaste = false },
            title = { Text("粘贴密钥", color = Ink) },
            text = {
                Column {
                    OutlinedTextField(
                        value = keyPasteText,
                        onValueChange = { keyPasteText = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = false,
                        label = { Text("每行一把，可带标签") },
                        placeholder = { Text("A0A1A2A3A4A5 宿舍门禁") },
                        textStyle = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "支持空格、冒号与短横线分隔；只保留 12 位十六进制的 6 字节密钥。",
                        style = MaterialTheme.typography.bodySmall,
                        color = Mist
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showKeyPaste = false }) {
                    Text("取消", color = InkSecondary)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onImportKeys(keyPasteText)
                        keyPasteText = ""
                        showKeyPaste = false
                    }
                ) {
                    Text("导入", color = Pine)
                }
            },
            containerColor = Paper
        )
    }

    if (showClearKeys) {
        AlertDialog(
            onDismissRequest = { showClearKeys = false },
            title = { Text("清空密钥库？", color = Ink) },
            text = {
                Text(
                    text = "将删除本机导入的 ${cardKeys.size} 把密钥，读卡时只剩内置公开密钥。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary
                )
            },
            dismissButton = {
                TextButton(onClick = { showClearKeys = false }) {
                    Text("取消", color = InkSecondary)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearCardKeys()
                        showClearKeys = false
                    }
                ) {
                    Text("清空", color = Danger)
                }
            },
            containerColor = Paper
        )
    }
}

@Composable
private fun UpdateAvailableContent(result: UpdateCheckResult.Available) {
    val sameVersion = result.release.versionCode == BuildConfig.VERSION_CODE
    Text(
        text = if (sameVersion) {
            "发现 ${result.release.versionName} 的新构建"
        } else {
            "发现新版本 ${result.release.versionName} (${result.release.versionCode})"
        },
        style = MaterialTheme.typography.titleSmall,
        color = Ink
    )
    if (sameVersion) {
        Spacer(Modifier.height(4.dp))
        Text(
            text = "版本号未变，公开构建已在 ${result.release.buildId ?: "新构建"} 更新。",
            style = MaterialTheme.typography.bodySmall,
            color = InkSecondary
        )
    }
    Spacer(Modifier.height(4.dp))
    Text(
        text = "来源：${result.release.source.label}",
        style = MaterialTheme.typography.bodySmall,
        color = InkSecondary
    )
    if (result.release.notes.isNotEmpty()) {
        Spacer(Modifier.height(8.dp))
        result.release.notes.take(4).forEach { note ->
            Text(
                text = "· $note",
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary
            )
        }
    }
    Spacer(Modifier.height(8.dp))
    Text(
        text = sourceStatusText(result.statuses),
        style = MaterialTheme.typography.bodySmall,
        color = Mist
    )
    Spacer(Modifier.height(6.dp))
    Text(
        text = "下载后请核对 SHA-256；只从官网、GitHub 或镜像站获取安装包。",
        style = MaterialTheme.typography.bodySmall,
        color = Mist
    )
}

@Composable
private fun UpdateUpToDateContent(result: UpdateCheckResult.UpToDate) {
    Text(
        text = "当前已是最新版本。",
        style = MaterialTheme.typography.titleSmall,
        color = Ink
    )
    result.latest?.let { latest ->
        Spacer(Modifier.height(4.dp))
        Text(
            text = "公开最新：${latest.versionName} (${latest.versionCode})",
            style = MaterialTheme.typography.bodySmall,
            color = InkSecondary
        )
    }
    Spacer(Modifier.height(8.dp))
    Text(
        text = sourceStatusText(result.statuses),
        style = MaterialTheme.typography.bodySmall,
        color = Mist
    )
}

@Composable
private fun UpdateFailedContent(result: UpdateCheckResult.Failed) {
    Text(
        text = "检查失败",
        style = MaterialTheme.typography.titleSmall,
        color = Ink
    )
    Spacer(Modifier.height(6.dp))
    result.statuses.forEach { status ->
        Text(
            text = "${status.source.label}：${status.detail}",
            style = MaterialTheme.typography.bodySmall,
            color = InkSecondary
        )
    }
    Spacer(Modifier.height(8.dp))
    Text(
        text = "请检查网络后重试；也可直接访问官网下载。",
        style = MaterialTheme.typography.bodySmall,
        color = Mist
    )
}

private fun sourceStatusText(statuses: List<SourceStatus>): String =
    statuses.joinToString(" · ") { status ->
        "${status.source.label}：${if (status.ok) status.detail else "失败"}"
    }

@Composable
private fun AutoSaveRow(enabled: Boolean, onEnabled: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("自动保存读卡历史", style = MaterialTheme.typography.titleSmall, color = Ink)
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (enabled) {
                    "成功读卡后保留脱敏摘要，最多 30 条"
                } else {
                    "已关闭；读卡结果仍会显示，可手动保存到卡包"
                },
                style = MaterialTheme.typography.bodySmall,
                color = Mist
            )
        }
        Spacer(Modifier.width(10.dp))
        Switch(checked = enabled, onCheckedChange = onEnabled)
    }
}

@Composable
private fun ThemeSettingRow(style: ThemeStyle, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .heightIn(min = 64.dp)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            styleSwatches(style).forEach { color ->
                Box(
                    Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(color)
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text("主题颜色", style = MaterialTheme.typography.titleSmall, color = Ink)
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${style.display} · ${style.tagline}",
                style = MaterialTheme.typography.bodySmall,
                color = Mist
            )
        }
        Text("选择", style = MaterialTheme.typography.labelLarge, color = Pine)
    }
}

@Composable
private fun ThemeChoiceRow(
    style: ThemeStyle,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = if (selected) PineSoft else Paper
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                styleSwatches(style).forEach { color ->
                    Box(
                        Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(color)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(style.display, style = MaterialTheme.typography.titleSmall, color = Ink)
                Spacer(Modifier.height(2.dp))
                Text(style.tagline, style = MaterialTheme.typography.bodySmall, color = Mist)
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = "已选择",
                    tint = Pine,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

private fun styleSwatches(style: ThemeStyle): List<Color> = when (style) {
    ThemeStyle.BRAND -> listOf(Color(0xFF0B6B5D), Color(0xFFD9EFE9), Color(0xFFB45309))
    ThemeStyle.BUSINESS -> listOf(Color(0xFF0E2B25), Color(0xFFA9854E), Color(0xFFF3EEE4))
    ThemeStyle.TECH -> listOf(Color(0xFF04080D), Color(0xFF4DE2FF), Color(0xFF4DFFB8))
    ThemeStyle.AZURE -> listOf(Color(0xFF2F7FD1), Color(0xFFB8F0DD), Color(0xFFD9E8FF))
}

@Composable
private fun ThemeOption(mode: ThemeMode, selected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = if (selected) PineSoft else Paper
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(if (selected) Pine else Hairline),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = Paper,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = mode.display,
                    style = MaterialTheme.typography.titleSmall,
                    color = Ink
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = when (mode) {
                        ThemeMode.SYSTEM -> "浅色 / 深色随系统设置切换"
                        ThemeMode.LIGHT -> "始终使用浅色界面"
                        ThemeMode.DARK -> "始终使用深色界面"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Mist
                )
            }
        }
    }
}

@Composable
private fun SettingRow(
    title: String,
    detail: String,
    onClick: () -> Unit,
    trailing: String = "进入",
    enabled: Boolean = true
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .heightIn(min = 64.dp)
            .height(IntrinsicSize.Min)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically // align-items: center
    ) {
        // flex: 1; min-width: 0
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (enabled) Ink else Mist
            )
            Spacer(Modifier.height(2.dp))
            Text(text = detail, style = MaterialTheme.typography.bodySmall, color = Mist)
        }
        Spacer(Modifier.width(12.dp))
        // 右侧容器撑满整行高度并居中，保证与左列整体垂直对齐
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .widthIn(min = 56.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) Pine else Mist,
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.End
            )
        }
    }
}

@Composable
private fun KeyRow(label: String, maskedHex: String, onRemove: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, style = MaterialTheme.typography.titleSmall, color = Ink)
            Spacer(Modifier.height(2.dp))
            Text(text = maskedHex, style = MaterialTheme.typography.bodySmall, color = Mist)
        }
        TextButton(onClick = onRemove) {
            Text("删除", color = Danger)
        }
    }
}

/** 界面上不完整显示密钥值，避免截图泄露；删除后重新导入即可。 */
private fun maskKey(hex: String): String =
    if (hex.length <= 8) hex else "${hex.take(4)} ···· ${hex.takeLast(2)}"

@Composable
private fun Divider() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp)
            .height(1.dp)
            .background(Hairline)
    )
}
