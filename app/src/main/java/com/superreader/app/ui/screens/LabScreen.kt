package com.superreader.app.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.superreader.app.protocol.CardKeyStore
import com.superreader.app.protocol.Hex
import com.superreader.app.protocol.LabReport
import com.superreader.app.protocol.PublicKeyLibrary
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class LabPage(val title: String) {
    MENU("实验室"),
    KEYS("密钥库"),
    READ("读卡"),
    DATA("数据")
}

@Composable
fun LabScreen(
    report: LabReport?,
    writeTest: Boolean,
    error: String?,
    cardKeys: List<CardKeyStore.Entry>,
    onWriteTestChange: (Boolean) -> Unit,
    onImportKeys: (String) -> Unit,
    onImportKeysFromFile: (Uri) -> Unit,
    onRemoveCardKey: (Int) -> Unit,
    onClearCardKeys: () -> Unit,
    onClear: () -> Unit,
    onBack: () -> Unit
) {
    var page by remember { mutableStateOf(LabPage.MENU) }
    var confirmWrite by remember { mutableStateOf(false) }
    var reportAtEntry by remember { mutableStateOf<Long?>(null) }
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        val text = report?.toText()
        if (uri != null && text != null) {
            val written = runCatching {
                val stream = context.contentResolver.openOutputStream(uri)
                    ?: error("无法打开导出文件")
                stream.use { it.write(text.toByteArray(Charsets.UTF_8)) }
            }
            val message = if (written.isSuccess) {
                "报告已导出"
            } else {
                "导出失败：${written.exceptionOrNull()?.message ?: "未知错误"}"
            }
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
    }

    BackHandler(enabled = page != LabPage.MENU) { page = LabPage.MENU }

    LaunchedEffect(report?.scannedAtEpochMs) {
        val stamp = report?.scannedAtEpochMs
        if (page == LabPage.READ && stamp != null && stamp != reportAtEntry) {
            page = LabPage.DATA
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SimpleTopBar(
            title = page.title,
            onBack = {
                if (page == LabPage.MENU) onBack() else page = LabPage.MENU
            },
            actions = {
                if (page == LabPage.DATA && report != null) {
                    TextButton(
                        onClick = {
                            val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US)
                                .format(Date(report.scannedAtEpochMs))
                            runCatching {
                                exportLauncher.launch("卡阅实验室-$stamp.txt")
                            }.onFailure {
                                Toast.makeText(
                                    context,
                                    "无法打开导出界面",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        },
                        modifier = Modifier.heightIn(min = 44.dp)
                    ) {
                        Text("导出", color = Pine)
                    }
                    TextButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(report.toText()))
                            Toast.makeText(context, "报告已复制", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.heightIn(min = 44.dp)
                    ) {
                        Text("复制", color = Pine)
                    }
                }
            }
        )

        when (page) {
            LabPage.MENU -> LabMenuPage(
                report = report,
                writeTest = writeTest,
                cardKeys = cardKeys,
                onOpenKeys = { page = LabPage.KEYS },
                onOpenRead = {
                    reportAtEntry = report?.scannedAtEpochMs
                    page = LabPage.READ
                },
                onOpenData = { page = LabPage.DATA }
            )

            LabPage.KEYS -> LabKeysPage(
                cardKeys = cardKeys,
                onImportKeys = onImportKeys,
                onImportKeysFromFile = onImportKeysFromFile,
                onRemoveCardKey = onRemoveCardKey,
                onClearCardKeys = onClearCardKeys
            )

            LabPage.READ -> LabReadPage(
                report = report,
                writeTest = writeTest,
                error = error,
                onWriteTestChange = { checked ->
                    if (checked) confirmWrite = true else onWriteTestChange(false)
                },
                onOpenData = { page = LabPage.DATA }
            )

            LabPage.DATA -> LabDataPage(
                report = report,
                writeTest = writeTest,
                onClear = {
                    onClear()
                    reportAtEntry = null
                },
                onOpenRead = {
                    reportAtEntry = report?.scannedAtEpochMs
                    page = LabPage.READ
                }
            )
        }
    }

    if (confirmWrite) {
        AlertDialog(
            onDismissRequest = { confirmWrite = false },
            title = { Text("启用写入恢复测试？", color = Ink) },
            text = {
                Text(
                    text = "贴卡后会改写一个全 0/全 FF 的数据块，并立即写回原值。如果中途移开卡片，" +
                        "该块可能停留在测试标记；报告会记录原始数据用于人工恢复。请只在归你所有的卡上使用。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary
                )
            },
            dismissButton = {
                TextButton(onClick = { confirmWrite = false }) {
                    Text("取消", color = InkSecondary)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onWriteTestChange(true)
                        confirmWrite = false
                    }
                ) {
                    Text("我明白，启用", color = Danger)
                }
            },
            containerColor = Paper
        )
    }
}

@Composable
private fun LabMenuPage(
    report: LabReport?,
    writeTest: Boolean,
    cardKeys: List<CardKeyStore.Entry>,
    onOpenKeys: () -> Unit,
    onOpenRead: () -> Unit,
    onOpenData: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Panel {
                SectionHeader(
                    title = "仅用于你自己的卡",
                    subtitle = "越界读取与写入测试不会出现在正式、预览或开发版"
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "实验室把密钥库、读卡与数据放在一起：先准备本机密钥，再贴卡深度探测，" +
                        "最后在数据页核对尾块、MAD、交通线路站点与写入测试结果。" +
                        "请确认卡片归你所有，并保留报告以便追溯。",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
            }
        }

        item {
            Panel {
                SectionHeader(title = "工具", subtitle = "三个入口共用本页状态")
                Spacer(Modifier.height(4.dp))
                LabNavRow(
                    title = "密钥库",
                    detail = if (cardKeys.isEmpty()) {
                        "尚未导入；内置 ${PublicKeyLibrary.MIFARE_CLASSIC.size} 把公开密钥"
                    } else {
                        "已导入 ${cardKeys.size} / ${CardKeyStore.MAX_KEYS} 把，仅存本机"
                    },
                    trailing = "进入",
                    onClick = onOpenKeys
                )
                LabDivider()
                LabNavRow(
                    title = "读卡",
                    detail = if (writeTest) {
                        "写入恢复测试已启用：备份 → 写入 → 读回 → 恢复 → 再校验"
                    } else {
                        "贴卡即开始深度探测；只读，不写入"
                    },
                    trailing = "贴卡",
                    onClick = onOpenRead
                )
                LabDivider()
                LabNavRow(
                    title = "数据",
                    detail = if (report == null) {
                        "还没有本次报告"
                    } else {
                        "共 ${report.sections.size} 个区块 · " +
                            Hex.prettyDateTime(report.scannedAtEpochMs)
                    },
                    trailing = if (report == null) "空" else "查看",
                    onClick = onOpenData
                )
            }
        }

        item {
            Panel {
                SectionHeader(
                    title = "探测范围",
                    subtitle = "保持卡片贴合手机背面 5–15 秒"
                )
                Spacer(Modifier.height(10.dp))
                LabHint("ISO-DEP", "ATS/Historical bytes、公开 AID、SELECT MF/EF、SFI 与记录扫描")
                LabHint("MIFARE Classic", "全扇区转储，含尾块原始字节；解析值块与访问位")
                LabHint("MAD 与厂商块", "AN10787 CRC、GPB 版本、已注册应用与厂商块 BCC")
                LabHint("Ultralight / NTAG", "GET_VERSION、完整页面转储、锁定位与 NDEF 能力容器")
                LabHint("FeliCa", "IDm、系统码列表、公开服务码与 0–3 块原始数据")
                LabHint("交通记录", "18/1E 记录按城市表解析线路与站点，并给出命中或未命中原因")
                LabHint("导出", "数据页可导出完整 TXT 或复制文本；不自动上传")
            }
        }
    }
}

@Composable
private fun LabKeysPage(
    cardKeys: List<CardKeyStore.Entry>,
    onImportKeys: (String) -> Unit,
    onImportKeysFromFile: (Uri) -> Unit,
    onRemoveCardKey: (Int) -> Unit,
    onClearCardKeys: () -> Unit
) {
    var showKeyPaste by remember { mutableStateOf(false) }
    var keyPasteText by remember { mutableStateOf("") }
    var showClearKeys by remember { mutableStateOf(false) }
    val keyFilePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onImportKeysFromFile(uri) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Panel {
                SectionHeader(
                    title = "本机密钥",
                    subtitle = "只用来读你自己的校园卡与门禁卡"
                )
                Spacer(Modifier.height(4.dp))
                LabNavRow(
                    title = "从文件导入",
                    detail = "txt / csv 均可，每行一把 12 位十六进制密钥，可带标签",
                    trailing = "选择",
                    onClick = { keyFilePicker.launch(arrayOf("*/*")) }
                )
                LabDivider()
                LabNavRow(
                    title = "粘贴密钥",
                    detail = "例如 A0A1A2A3A4A5 宿舍门禁",
                    trailing = "粘贴",
                    onClick = { showKeyPaste = true }
                )
                cardKeys.forEachIndexed { index, entry ->
                    LabDivider()
                    LabKeyRow(
                        label = entry.label,
                        maskedHex = maskKey(entry.hex),
                        onRemove = { onRemoveCardKey(index) }
                    )
                }
                if (cardKeys.isNotEmpty()) {
                    LabDivider()
                    LabNavRow(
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
                        "不做字典爆破。密钥值只留在本机应用目录，不写进读卡报告与导出文件，界面也只显示首尾各几位。",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "读卡时请先在这里导入密钥，再回到读卡页贴卡；导入后无需重启应用。",
                    style = MaterialTheme.typography.bodySmall,
                    color = Mist
                )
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
private fun LabReadPage(
    report: LabReport?,
    writeTest: Boolean,
    error: String?,
    onWriteTestChange: (Boolean) -> Unit,
    onOpenData: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Panel {
                SectionHeader(
                    title = "贴卡即开始",
                    subtitle = "保持卡片贴合手机背面 5–15 秒"
                )
                Spacer(Modifier.height(10.dp))
                LabHint("ISO-DEP", "ATS/Historical bytes、公开 AID、SELECT MF/EF、SFI 与记录扫描")
                LabHint("MIFARE Classic", "全扇区转储，含尾块原始字节；解析值块与访问位")
                LabHint("MAD 与厂商块", "AN10787 CRC、GPB 版本、已注册应用与厂商块 BCC")
                LabHint("Ultralight / NTAG", "GET_VERSION、完整页面转储、锁定位与 NDEF 能力容器")
                LabHint("FeliCa", "IDm、系统码列表、公开服务码与 0–3 块原始数据")
                LabHint("交通记录", "18/1E 记录按城市表解析线路与站点")
                if (error != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = Danger
                    )
                }
            }
        }

        item {
            Panel {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "写入恢复测试",
                            style = MaterialTheme.typography.titleSmall,
                            color = Ink
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (writeTest) {
                                "贴卡后：备份 → 写入标记 → 读回校验 → 恢复 → 再校验"
                            } else {
                                "关闭时只读；不会向卡片写入任何数据"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Mist
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Switch(checked = writeTest, onCheckedChange = onWriteTestChange)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "只改一个全 0/全 FF 的普通数据块，不碰密钥、访问位与厂商块；" +
                        "中途移开卡片会让该块停在测试标记，报告会保留原始数据供人工恢复。",
                    style = MaterialTheme.typography.bodySmall,
                    color = Mist
                )
            }
        }

        if (report != null) {
            item {
                Panel {
                    SectionHeader(
                        title = "已有本次报告",
                        subtitle = Hex.prettyDateTime(report.scannedAtEpochMs)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "共 ${report.sections.size} 个区块。再次贴卡会覆盖这份报告。",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                    Spacer(Modifier.height(6.dp))
                    TextButton(
                        onClick = onOpenData,
                        modifier = Modifier.heightIn(min = 44.dp)
                    ) {
                        Text("查看数据", color = Pine)
                    }
                }
            }
        }
    }
}

@Composable
private fun LabDataPage(
    report: LabReport?,
    writeTest: Boolean,
    onClear: () -> Unit,
    onOpenRead: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (report == null) {
            item {
                Panel {
                    SectionHeader(
                        title = "还没有报告",
                        subtitle = "先去读卡页贴卡深度探测"
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "探测完成后，尾块、MAD、交通线路站点与写入测试结果都会出现在这里，" +
                            "并可通过右上角导出为 TXT 留存。",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                    Spacer(Modifier.height(6.dp))
                    TextButton(
                        onClick = onOpenRead,
                        modifier = Modifier.heightIn(min = 44.dp)
                    ) {
                        Text("去读卡", color = Pine)
                    }
                }
            }
            return@LazyColumn
        }

        item {
            Panel {
                SectionHeader(
                    title = "本次探测",
                    subtitle = Hex.prettyDateTime(report.scannedAtEpochMs)
                )
                Spacer(Modifier.height(8.dp))
                LabField("UID", report.uid.ifBlank { "—" })
                LabField("技术", report.tech.ifBlank { "—" })
                if (report.appVersion.isNotBlank()) LabField("应用", report.appVersion)
                if (report.device.isNotBlank()) LabField("设备", report.device)
                LabField("区块", "${report.sections.size} 个")
                if (report.elapsedMs > 0) LabField("耗时", "${report.elapsedMs} ms")
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "长报告请点右上角“导出”保存为 TXT；剪贴板复制可能被部分应用截断。",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
                if (writeTest) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "本报告对应的读卡启用了写入测试；请查看“写入测试”区块确认是否恢复成功。",
                        style = MaterialTheme.typography.bodySmall,
                        color = Danger
                    )
                }
                Spacer(Modifier.height(6.dp))
                TextButton(
                    onClick = onClear,
                    modifier = Modifier.heightIn(min = 44.dp)
                ) {
                    Text("清空本次报告", color = InkSecondary)
                }
            }
        }

        report.sections.forEach { section ->
            item {
                Panel {
                    SectionHeader(title = section.title)
                    Spacer(Modifier.height(6.dp))
                    section.lines.forEach { line ->
                        if (line.label.isBlank()) {
                            Text(
                                text = line.value,
                                style = MaterialTheme.typography.labelSmall,
                                color = Mist,
                                modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                            )
                        } else {
                            LabField(
                                label = line.label,
                                value = line.value,
                                mono = line.mono
                            )
                        }
                    }
                }
            }
        }

        if (report.warnings.isNotEmpty()) {
            item {
                Panel {
                    SectionHeader(title = "提醒", subtitle = "来自本次实验室探测")
                    Spacer(Modifier.height(8.dp))
                    report.warnings.forEach { warning ->
                        Row(modifier = Modifier.padding(vertical = 3.dp)) {
                            Text(
                                text = "· ",
                                style = MaterialTheme.typography.bodySmall,
                                color = Danger
                            )
                            Text(
                                text = warning,
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LabNavRow(
    title: String,
    detail: String,
    trailing: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .heightIn(min = 64.dp)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = Ink)
            Spacer(Modifier.height(2.dp))
            Text(text = detail, style = MaterialTheme.typography.bodySmall, color = Mist)
        }
        Spacer(Modifier.width(10.dp))
        Text(text = trailing, style = MaterialTheme.typography.labelLarge, color = Pine)
    }
}

@Composable
private fun LabKeyRow(label: String, maskedHex: String, onRemove: () -> Unit) {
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

@Composable
private fun LabHint(title: String, detail: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(PineSoft.copy(alpha = 0.5f))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = Pine,
            modifier = Modifier.width(96.dp)
        )
        Text(
            text = detail,
            style = MaterialTheme.typography.bodySmall,
            color = InkSecondary
        )
    }
}

@Composable
private fun LabField(label: String, value: String, mono: Boolean = true) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Mist
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = Ink,
            fontFamily = if (mono) FontFamily.Monospace else null
        )
    }
}

@Composable
private fun LabDivider() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp)
            .height(1.dp)
            .background(Hairline)
    )
}

/** 界面上不完整显示密钥值，避免截图泄露；删除后重新导入即可。 */
private fun maskKey(hex: String): String =
    if (hex.length <= 8) "****" else "${hex.take(4)} ···· ${hex.takeLast(2)}"
