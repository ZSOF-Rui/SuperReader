package com.superreader.app.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gemalto.jp2.JP2Decoder
import com.superreader.app.BuildConfig
import com.superreader.app.data.SavedCardStore
import com.superreader.app.data.buildDiagnosticText
import com.superreader.app.model.CardApplication
import com.superreader.app.model.CardCategory
import com.superreader.app.model.CardField
import com.superreader.app.model.CardIdentity
import com.superreader.app.model.CardProtocol
import com.superreader.app.model.CardVariant
import com.superreader.app.model.RawFile
import com.superreader.app.model.ReadReport
import com.superreader.app.model.TransactionInfo
import com.superreader.app.model.WalletInfo
import com.superreader.app.model.inferTransactionFlags
import com.superreader.app.protocol.Hex
import com.superreader.app.protocol.OctopusCardNumber
import com.superreader.app.ui.components.AccordionPanel
import com.superreader.app.ui.components.KeyValue
import com.superreader.app.ui.components.MetaTag
import com.superreader.app.ui.components.Panel
import com.superreader.app.ui.components.ProtocolTag
import com.superreader.app.ui.components.SectionHeader
import com.superreader.app.ui.components.SimpleTopBar
import com.superreader.app.ui.components.StatusTag
import com.superreader.app.ui.components.TransactionListItem
import com.superreader.app.ui.components.protocolColors
import com.superreader.app.ui.theme.Amber
import com.superreader.app.ui.theme.AmberSoft
import com.superreader.app.ui.theme.BankBlue
import com.superreader.app.ui.theme.BankBlueSoft
import com.superreader.app.ui.theme.Danger
import com.superreader.app.ui.theme.Hairline
import com.superreader.app.ui.theme.Ink
import com.superreader.app.ui.theme.InkSecondary
import com.superreader.app.ui.theme.Inset
import com.superreader.app.ui.theme.Mist
import com.superreader.app.ui.theme.OnAccent
import com.superreader.app.ui.theme.Paper
import com.superreader.app.ui.theme.Pine
import com.superreader.app.ui.theme.PineSoft
import com.superreader.app.ui.theme.Subtle

@Composable
fun ResultScreen(
    report: ReadReport,
    fromHistory: Boolean,
    showFullPan: Boolean,
    savedName: String?,
    onTogglePan: () -> Unit,
    onSave: (String) -> Unit,
    onSaveNote: (String, String?) -> Unit,
    onSaveOctopusNumber: (String) -> Boolean,
    onBack: () -> Unit,
    onRescan: () -> Unit
) {
    var expandedTransaction by rememberSaveable { mutableStateOf<String?>(null) }
    var noteEditing by remember { mutableStateOf<TransactionInfo?>(null) }
    var saveDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    var photoToSave by remember { mutableStateOf<Bitmap?>(null) }
    val photoSaver = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/jpeg")
    ) { uri ->
        val bitmap = photoToSave
        photoToSave = null
        if (uri == null || bitmap == null) return@rememberLauncherForActivityResult
        val saved = runCatching {
            context.contentResolver.openOutputStream(uri)?.use { output ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 95, output)
            } ?: false
        }.getOrDefault(false)
        Toast.makeText(
            context,
            if (saved) "证件照已保存" else "证件照保存失败",
            Toast.LENGTH_SHORT
        ).show()
    }
    var showExportDialog by remember { mutableStateOf(false) }
    var editOctopusNumber by remember { mutableStateOf(false) }
    var octopusNumberInput by remember { mutableStateOf("") }
    var diagnosticText by remember { mutableStateOf<String?>(null) }
    val diagnosticSaver = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        val text = diagnosticText
        diagnosticText = null
        if (uri == null || text == null) return@rememberLauncherForActivityResult
        val saved = runCatching {
            context.contentResolver.openOutputStream(uri)?.use { output ->
                output.write(text.toByteArray(Charsets.UTF_8))
                true
            } ?: false
        }.getOrDefault(false)
        Toast.makeText(
            context,
            if (saved) "诊断文本已导出，卡号已脱敏" else "诊断文本导出失败",
            Toast.LENGTH_SHORT
        ).show()
    }
    var selectedVariantId by rememberSaveable(report.uid) {
        mutableStateOf(report.variants.firstOrNull()?.id)
    }
    val activeVariant = report.variants.firstOrNull { it.id == selectedVariantId }
        ?: report.variants.firstOrNull()
    val identity = activeVariant?.identity ?: report.identity
    val wallets = activeVariant?.wallets ?: report.wallets
    val sourceTransactions = activeVariant?.transactions ?: report.transactions
    val transactions = remember(sourceTransactions, identity.city) {
        inferTransactionFlags(sourceTransactions, identity.city)
    }
    val isDocument = identity.category == CardCategory.DOCUMENT
    val isSource = identity.category == CardCategory.SOURCE
    val hasBank = identity.category == CardCategory.BANK ||
        identity.category == CardCategory.DUAL ||
        identity.protocols.any { it in BANK_PROTOCOLS }
    val warnings = remember(report.warnings, report.demo) {
        report.warnings
            .filterNot { report.demo && it.startsWith("演示数据") }
            .distinct()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SimpleTopBar(
            title = "读卡结果",
            onBack = onBack,
            actions = {
                TextButton(
                    onClick = { showExportDialog = true },
                    modifier = Modifier.heightIn(min = 44.dp)
                ) {
                    Text("导出", color = Pine)
                }
                if (!report.demo) {
                    TextButton(
                        onClick = { saveDialog = true },
                        modifier = Modifier.heightIn(min = 44.dp)
                    ) {
                        Text(if (savedName != null) "已保存" else "保存", color = Pine)
                    }
                }
                TextButton(onClick = onRescan, modifier = Modifier.heightIn(min = 44.dp)) {
                    Text("重新读取", color = Pine)
                }
            }
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (report.demo) {
                item { NoticeBanner("演示数据", "用于展示读取结果的示例，不会写入历史记录。") }
            } else if (fromHistory) {
                item { NoticeBanner("来自本机历史", "已隐藏完整卡号与原始 APDU；如需完整数据请重新读卡。") }
            } else if (isDocument) {
                item {
                    NoticeBanner(
                        "证件数据不自动写入历史",
                        "机读区信息只用于本次 BAC 认证，默认不落盘；点右上角「保存」才会完整存入本机卡包。"
                    )
                }
            }

            if (report.variants.size > 1) {
                item {
                    VariantSwitcher(
                        variants = report.variants,
                        selectedId = activeVariant?.id,
                        onSelect = { selectedVariantId = it }
                    )
                }
            }

            item {
                IdentityPanel(
                    report = report,
                    identity = identity,
                    savedName = savedName,
                    showFullPan = showFullPan,
                    onTogglePan = onTogglePan
                )
            }

            if (OctopusCardNumber.hasOctopus(report) ||
                identity.protocols.count { it.isTransit } > 1
            ) {
                item {
                    TransitAppNumbersPanel(
                        identity = identity,
                        showFullPan = showFullPan,
                        hasOctopus = OctopusCardNumber.hasOctopus(report),
                        onEditOctopusNumber = {
                            octopusNumberInput = identity.fields
                                .firstOrNull { it.label == OctopusCardNumber.NUMBER_FIELD }
                                ?.value
                                ?.takeIf { value -> value.any { it.isDigit() } }
                                .orEmpty()
                            editOctopusNumber = true
                        }
                    )
                }
            }

            if (isDocument && report.photoJpeg != null) {
                item {
                    DocumentPhotoPanel(
                        bytes = report.photoJpeg,
                        onSave = { bitmap ->
                            photoToSave = bitmap
                            val stamp = java.text.SimpleDateFormat(
                                "yyyyMMdd-HHmmss",
                                java.util.Locale.US
                            ).format(java.util.Date())
                            photoSaver.launch("证件照-$stamp.jpg")
                        }
                    )
                }
            }

            if (!isDocument && !isSource) {
                item {
                    BalancePanel(
                        wallets = wallets,
                        category = identity.category,
                        hasTransit = identity.protocols.any { it.isTransit }
                    )
                }

                item {
                    SectionHeader(title = "交易记录", subtitle = transactionSubtitle(transactions, hasBank))
                }
                item {
                    TransactionPanel(
                        transactions = transactions,
                        expandedId = expandedTransaction,
                        showChannel = identity.protocols.count { it.isTransit } > 1 ||
                            transactions.map { it.protocol }.filter { it.isTransit }.distinct().size > 1,
                        onToggle = { id ->
                            expandedTransaction = if (expandedTransaction == id) null else id
                        },
                        onEditNote = if (report.demo) {
                            null
                        } else {
                            { transaction -> noteEditing = transaction }
                        }
                    )
                }
            }

            item {
                CardInfoPanel(identity.fields, title = if (isDocument) "证件信息" else "卡片信息")
            }

            if (!isSource) item {
                AccordionPanel(
                    title = if (isDocument) "证件应用" else "支付应用",
                    subtitle = "${report.applications.size} 个应用 · 点击展开",
                    initiallyExpanded = false
                ) {
                    if (report.applications.isEmpty()) {
                        EmptyText("未记录到支付应用。")
                    } else {
                        report.applications.forEachIndexed { index, application ->
                            ApplicationBlock(
                                application = application,
                                active = application.aid == activeVariant?.applicationAid
                            )
                            if (index < report.applications.lastIndex) {
                                Divider()
                            }
                        }
                    }
                }
            }

            item {
                AccordionPanel(
                    title = "原始文件与 APDU",
                    subtitle = buildString {
                        if (report.tech.isNotBlank()) append(report.tech).append(" · ")
                        append("${report.rawFiles.size} 个文件 · ${report.logs.size} 条指令 · 点击展开")
                    },
                    initiallyExpanded = false
                ) {
                    if (report.rawFiles.isEmpty() && report.logs.isEmpty()) {
                        EmptyText("历史记录不保存原始 APDU。")
                    }
                    if (report.rawFiles.isNotEmpty()) {
                        Text(
                            text = "卡内文件",
                            style = MaterialTheme.typography.titleSmall,
                            color = Ink
                        )
                        Spacer(Modifier.height(8.dp))
                        report.rawFiles.take(24).forEach { raw ->
                            RawFileBlock(raw)
                            Spacer(Modifier.height(8.dp))
                        }
                        if (report.rawFiles.size > 24) {
                            Text(
                                text = "仅显示前 24 个文件，共 ${report.rawFiles.size} 个。",
                                style = MaterialTheme.typography.bodySmall,
                                color = Mist
                            )
                        }
                    }
                    if (report.logs.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "APDU 指令",
                            style = MaterialTheme.typography.titleSmall,
                            color = Ink
                        )
                        Spacer(Modifier.height(8.dp))
                        report.logs.take(40).forEach { log ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Inset)
                                    .padding(10.dp)
                            ) {
                                if (!log.note.isNullOrBlank()) {
                                    Text(
                                        text = log.note,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkSecondary
                                    )
                                    Spacer(Modifier.height(4.dp))
                                }
                                Text(
                                    text = "→ ${log.command}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = Pine
                                )
                                Text(
                                    text = "← ${log.response}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = InkSecondary
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                        if (report.logs.size > 40) {
                            Text(
                                text = "仅显示前 40 条指令，共 ${report.logs.size} 条。",
                                style = MaterialTheme.typography.bodySmall,
                                color = Mist
                            )
                        }
                    }
                }
            }

            if (warnings.isNotEmpty()) {
                item {
                    AccordionPanel(
                        title = "说明与提醒",
                        subtitle = "${warnings.size} 条 · 点击展开",
                        initiallyExpanded = false
                    ) {
                        warnings.forEach { warning ->
                            Row(modifier = Modifier.padding(vertical = 4.dp)) {
                                Box(
                                    Modifier
                                        .padding(top = 7.dp)
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(Amber)
                                )
                                Spacer(Modifier.width(9.dp))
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

            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                ) {
                    Text(
                        text = buildString {
                            append("读取于 ")
                            append(Hex.prettyDateTime(report.scannedAtEpochMs) ?: "未知时间")
                            if (report.uid.isNotBlank()) append(" · UID ${report.uid}")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Mist
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = buildString {
                            append("卡阅在本机完成读取与解析，不上传卡片数据")
                            if (hasBank) {
                                append("；银行卡账户余额与完整账单不在芯片中，卡种与发卡行由离线 BIN 库推断")
                            }
                            append("；换乘、时段等推断信息仅供参考。")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Mist,
                        lineHeight = 19.sp
                    )
                }
            }
        }
    }

    noteEditing?.let { transaction ->
        TransactionNoteDialog(
            transaction = transaction,
            onDismiss = { noteEditing = null },
            onConfirm = { note ->
                onSaveNote(transaction.fingerprint(), note)
                noteEditing = null
            }
        )
    }

    if (saveDialog) {
        NameDialog(
            title = when {
                savedName != null && isDocument -> "重命名这张证件"
                savedName != null -> "重命名这张卡"
                else -> "保存到本机"
            },
            initial = savedName ?: SavedCardStore.defaultName(report),
            onDismiss = { saveDialog = false },
            onConfirm = { name ->
                onSave(name)
                saveDialog = false
            }
        )
    }

    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = { Text("导出诊断文本", color = Ink) },
            text = {
                Text(
                    text = "将生成一份文本文件，包含脱敏卡号、交易记录、卡片公开字段、原始文件和 APDU。" +
                        "原始数据可能包含芯片公开信息，请勿公开分享。历史记录读取时不含原始 APDU。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExportDialog = false
                        diagnosticText = buildDiagnosticText(
                            report = report,
                            transactions = transactions,
                            versionName = BuildConfig.VERSION_NAME,
                            versionCode = BuildConfig.VERSION_CODE
                        )
                        val stamp = java.text.SimpleDateFormat(
                            "yyyyMMdd-HHmmss",
                            java.util.Locale.US
                        ).format(java.util.Date())
                        diagnosticSaver.launch("SuperReader-诊断-$stamp.txt")
                    }
                ) {
                    Text("导出", color = Pine)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExportDialog = false }) {
                    Text("取消", color = Mist)
                }
            },
            containerColor = Paper
        )
    }

    if (editOctopusNumber) {
        AlertDialog(
            onDismissRequest = { editOctopusNumber = false },
            title = { Text("记录八达通卡号", color = Ink) },
            text = {
                Column {
                    Text(
                        text = "请填写实体卡面或八达通 App 中的 8 位或 9 位八达通卡号。" +
                            "它和 FeliCa IDm 是两个不同的号码；该号码只保存在本机并与本次 IDm 关联。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSecondary
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = octopusNumberInput,
                        onValueChange = { value ->
                            if (value.length <= 16 && value.all { it.isDigit() || it in "()（） " }) {
                                octopusNumberInput = value
                            }
                        },
                        label = { Text("八达通卡号") },
                        placeholder = { Text("例如 12345678(9)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (onSaveOctopusNumber(octopusNumberInput)) {
                            editOctopusNumber = false
                        }
                    },
                    modifier = Modifier.heightIn(min = 44.dp)
                ) { Text("保存到本机", color = Pine) }
            },
            dismissButton = {
                TextButton(
                    onClick = { editOctopusNumber = false },
                    modifier = Modifier.heightIn(min = 44.dp)
                ) { Text("取消", color = Mist) }
            },
            containerColor = Paper
        )
    }
}

@Composable
private fun TransitAppNumbersPanel(
    identity: CardIdentity,
    showFullPan: Boolean,
    hasOctopus: Boolean,
    onEditOctopusNumber: () -> Unit
) {
    val rows = mutableListOf<Pair<String, String>>()
    identity.number?.takeIf { it.isNotBlank() }?.let { _ ->
        val label = when {
            identity.protocols.contains(CardProtocol.T_UNION) &&
                identity.numberLabel.contains("交通联合") -> identity.numberLabel
            identity.numberLabel.contains("FeliCa IDm", ignoreCase = true) -> "FeliCa IDm（芯片识别码）"
            else -> identity.numberLabel
        }
        rows += label to identity.maskedNumber(showFullPan).orEmpty()
    }
    identity.fields.forEach { field ->
        val isAppNumber = field.label == OctopusCardNumber.IDM_FIELD ||
            field.label == OctopusCardNumber.NUMBER_FIELD ||
            field.label.endsWith(" · 卡号") ||
            field.label.endsWith(" · FeliCa IDm")
        if (isAppNumber) {
            val display = if (field.label == OctopusCardNumber.IDM_FIELD) {
                "${field.value}（芯片识别码，不是卡面卡号）"
            } else {
                field.value
            }
            if (rows.none { it.second == display || it.second == field.value }) {
                rows += field.label to display
            }
        }
    }
    if (hasOctopus && (identity.fields.none { it.label == OctopusCardNumber.NUMBER_FIELD } ||
            identity.fields.any { it.label == OctopusCardNumber.NUMBER_FIELD && it.value.startsWith("未补录") })
    ) {
        rows.removeAll { it.first == OctopusCardNumber.NUMBER_FIELD }
        rows += OctopusCardNumber.NUMBER_FIELD to "尚未补录"
    }

    Panel {
        Text("应用卡号", style = MaterialTheme.typography.titleMedium, color = Ink)
        Spacer(Modifier.height(4.dp))
        Text(
            text = "各交通应用号码分开显示；FeliCa IDm 是芯片识别码，八达通卡面号码可在本机补录。",
            style = MaterialTheme.typography.bodySmall,
            color = Mist
        )
        rows.forEach { (label, value) ->
            Spacer(Modifier.height(10.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = Mist)
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                fontFamily = FontFamily.Monospace,
                color = Ink,
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (hasOctopus) {
            Spacer(Modifier.height(8.dp))
            TextButton(
                onClick = onEditOctopusNumber,
                modifier = Modifier.heightIn(min = 44.dp)
            ) {
                Text(
                    if (rows.any { it.first == OctopusCardNumber.NUMBER_FIELD && it.second != "尚未补录" }) {
                        "修改八达通卡号"
                    } else {
                        "补录八达通卡号"
                    },
                    color = Pine
                )
            }
        }
    }
}

@Composable
private fun VariantSwitcher(
    variants: List<CardVariant>,
    selectedId: String?,
    onSelect: (String) -> Unit
) {
    val selected = variants.firstOrNull { it.id == selectedId } ?: variants.first()
    Panel(padding = 14.dp) {
        Text(
            text = "支付应用",
            style = MaterialTheme.typography.titleSmall,
            color = Ink
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = "同一张卡有 ${variants.size} 个应用，卡号、有效期、余额与交易会随应用切换。",
            style = MaterialTheme.typography.bodySmall,
            color = Mist
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            variants.forEach { variant ->
                val isActive = variant.id == selected.id
                val (fg, bg) = protocolColors(variant.protocol)
                val label = variant.label
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (isActive) fg else bg)
                        .clickable { onSelect(variant.id) }
                        .heightIn(min = 44.dp)
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isActive) OnAccent else fg
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        val hasPboc = variants.any { it.protocol == CardProtocol.UNIONPAY }
        Text(
            text = if (hasPboc && selected.protocol != CardProtocol.UNIONPAY) {
                "当前显示「${selected.label}」；可切换到银联 PBOC 查看另一套应用数据。"
            } else {
                "当前显示「${selected.label}」的应用。"
            },
            style = MaterialTheme.typography.bodySmall,
            color = InkSecondary
        )
    }
}

@Composable
private fun IdentityPanel(
    report: ReadReport,
    identity: CardIdentity,
    savedName: String?,
    showFullPan: Boolean,
    onTogglePan: () -> Unit
) {
    val customTitle = savedName?.takeIf { it.isNotBlank() && it != identity.title }
    val displayTitle = customTitle ?: identity.title
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (identity.protocols.isEmpty()) {
                    MetaTag(if (identity.category == CardCategory.SOURCE) "仅源数据" else "未知应用")
                } else {
                    identity.protocols.take(2).forEach { ProtocolTag(it) }
                }
            }
            StatusTag(identity.status)
            if (report.partial) {
                Spacer(Modifier.width(6.dp))
                MetaTag("部分数据", Amber, AmberSoft)
            }
        }
        Spacer(Modifier.height(12.dp))
        if (identity.category == CardCategory.DOCUMENT) {
            DocumentIdentityTitle(displayTitle, Ink)
        } else {
            Text(
                text = displayTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = Ink
            )
        }
        val subtitleText = if (customTitle != null) identity.title else identity.subtitle
        if (!subtitleText.isNullOrBlank()) {
            Spacer(Modifier.height(3.dp))
            Text(
                text = subtitleText,
                style = MaterialTheme.typography.bodyMedium,
                color = InkSecondary
            )
        }

        if (identity.number != null) {
            Spacer(Modifier.height(14.dp))
            Text(identity.numberLabel, style = MaterialTheme.typography.labelSmall, color = Mist)
            Spacer(Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = identity.maskedNumber(showFullPan).orEmpty(),
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = FontFamily.Monospace,
                    color = Ink,
                    modifier = Modifier.weight(1f)
                )
                if (identity.numberSensitive) {
                    TextButton(onClick = onTogglePan, modifier = Modifier.heightIn(min = 44.dp)) {
                        Text(
                            when {
                                identity.category == CardCategory.DOCUMENT && showFullPan -> "隐藏号码"
                                identity.category == CardCategory.DOCUMENT -> "显示完整号码"
                                showFullPan -> "隐藏卡号"
                                else -> "显示完整卡号"
                            },
                            color = Pine
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            KeyValue(
                label = if (identity.category == CardCategory.DOCUMENT) "签发国/地区" else "归属城市",
                value = if (identity.category == CardCategory.DOCUMENT) {
                    identity.country
                } else {
                    listOfNotNull(identity.city, identity.province).distinct().joinToString(" · ").ifBlank { null }
                },
                modifier = Modifier.weight(1f)
            )
            KeyValue(
                label = "有效期",
                value = listOfNotNull(identity.validFrom, identity.validTo).joinToString(" → ").ifBlank { null },
                modifier = Modifier.weight(1f)
            )
        }
        if (!identity.issuer.isNullOrBlank() && identity.issuer != identity.title) {
            KeyValue(
                label = if (identity.category == CardCategory.DOCUMENT) "签发机关" else "发卡方",
                value = identity.issuer
            )
        }
        // 银行卡的“余额/账单不在芯片内”统一放在页脚一处，卡头不再重复同一段免责声明。
        val headerNote = identity.note?.takeIf { note ->
            identity.category != CardCategory.BANK || !note.contains("账户余额")
        }
        if (!headerNote.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = headerNote,
                style = MaterialTheme.typography.bodySmall,
                color = Mist
            )
        }
    }
}

@Composable
private fun DocumentIdentityTitle(text: String, color: Color) {
    BoxWithConstraints {
        val fontScale = LocalDensity.current.fontScale
        val fitted = (maxWidth.value / text.length.coerceAtLeast(1) / fontScale * 0.94f)
            .coerceIn(15f, 24f)
        Text(
            text = text,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontSize = fitted.sp,
                lineHeight = (fitted * 1.25f).sp
            ),
            color = color,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun DocumentPhotoPanel(bytes: ByteArray, onSave: (Bitmap) -> Unit) {
    val bitmap = remember(bytes) {
        runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull()
            ?: runCatching {
                if (JP2Decoder.isJPEG2000(bytes)) JP2Decoder(bytes).decode() else null
            }.getOrNull()
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Paper,
        border = BorderStroke(1.dp, Hairline)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(104.dp)
                    .aspectRatio(3f / 4f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(PineSoft),
                contentAlignment = Alignment.Center
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "证件芯片照片",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = "无法解码",
                        style = MaterialTheme.typography.bodySmall,
                        color = Mist
                    )
                }
            }
            Spacer(Modifier.width(16.dp))
            Column {
                Text(
                    text = "芯片证件照",
                    style = MaterialTheme.typography.titleSmall,
                    color = Ink
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "EF.DG2 · ${bytes.size / 1024} KB",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "照片直接取自证件芯片，未做修饰。",
                    style = MaterialTheme.typography.bodySmall,
                    color = Mist
                )
                Spacer(Modifier.height(6.dp))
                TextButton(
                    onClick = { bitmap?.let(onSave) },
                    enabled = bitmap != null,
                    modifier = Modifier.heightIn(min = 44.dp)
                ) {
                    Text(
                        text = "保存证件照",
                        color = if (bitmap != null) Pine else Mist
                    )
                }
                Text(
                    text = "保存为 JPEG 到本机所选位置",
                    style = MaterialTheme.typography.bodySmall,
                    color = Mist
                )
            }
        }
    }
}

@Composable
private fun BalancePanel(wallets: List<WalletInfo>, category: CardCategory, hasTransit: Boolean) {
    Panel {
        Text("卡内余额", style = MaterialTheme.typography.titleMedium, color = Ink)
        if (wallets.isEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (category == CardCategory.BANK || category == CardCategory.DUAL) {
                    "未读取到电子现金余额。银行卡账户余额不在芯片中，需要银行 App 或柜面查询。"
                } else if (hasTransit) {
                    "未读取到电子钱包余额。部分卡需要密钥或已锁定。"
                } else {
                    "这张卡没有公开可读的余额。"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = InkSecondary
            )
        } else {
            wallets.forEachIndexed { index, wallet ->
                if (index > 0) {
                    Spacer(Modifier.height(10.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(Subtle)
                    )
                    Spacer(Modifier.height(10.dp))
                }
                Row(verticalAlignment = Alignment.Bottom) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(wallet.label, style = MaterialTheme.typography.bodyMedium, color = InkSecondary)
                        if (!wallet.note.isNullOrBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = wallet.note,
                                style = MaterialTheme.typography.bodySmall,
                                color = Mist
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = Hex.money(wallet.balanceCents, wallet.currency),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (wallet.protocol == CardProtocol.T_UNION) Pine else Ink
                    )
                }
            }
        }
    }
}

@Composable
private fun TransactionPanel(
    transactions: List<TransactionInfo>,
    expandedId: String?,
    showChannel: Boolean,
    onToggle: (String) -> Unit,
    onEditNote: ((TransactionInfo) -> Unit)?
) {
    if (transactions.isEmpty()) {
        Panel(padding = 8.dp) {
            Box(Modifier.padding(10.dp)) {
                EmptyText("没有读取到交易记录。银行卡通常不公开账单，交通卡可能只保存最近若干条。")
            }
        }
        return
    }
    // 交易列表不再嵌套独立滚动窗口：随外层页面一起滚动，长截屏可完整收录。
    // 超过预览条数时默认折叠，由底部按钮展开全部，避免一次渲染整棵长列表。
    var showAll by rememberSaveable { mutableStateOf(false) }
    val collapsible = transactions.size > TRANSACTION_COLLAPSED_ROWS
    val visible = if (collapsible && !showAll) {
        transactions.take(TRANSACTION_COLLAPSED_ROWS)
    } else {
        transactions
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = Paper,
        border = BorderStroke(1.dp, Hairline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
        ) {
            visible.forEachIndexed { index, transaction ->
                TransactionListItem(
                    transaction = transaction,
                    expanded = expandedId == transaction.id,
                    showChannel = showChannel,
                    onToggleDetails = { onToggle(transaction.id) },
                    onEditNote = onEditNote?.let { edit -> { edit(transaction) } }
                )
                if (index < visible.lastIndex) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp)
                            .height(1.dp)
                            .background(Subtle)
                    )
                }
            }
            if (collapsible) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                        .height(1.dp)
                        .background(Subtle)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showAll = !showAll }
                        .heightIn(min = 44.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (showAll) "收起" else "展开全部 ${transactions.size} 条",
                        style = MaterialTheme.typography.labelLarge,
                        color = Pine
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = if (showAll) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                        contentDescription = null,
                        tint = Pine,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

private const val TRANSACTION_COLLAPSED_ROWS = 6

@Composable
private fun CardInfoPanel(fields: List<CardField>, title: String = "卡片信息") {
    val filtered = fields.filterNot { field ->
        // AID 属于技术参数，统一收进“支付应用”折叠面板，主卡片信息不再平铺。
        field.label == "应用序列号" || field.label == "卡号" || field.label.contains("AID")
    }
    Panel {
        SectionHeader(title = title)
        Spacer(Modifier.height(6.dp))
        if (filtered.isEmpty()) {
            EmptyText("没有更多公开字段。")
        } else {
            filtered.forEachIndexed { index, field ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 9.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = field.label,
                        style = MaterialTheme.typography.bodySmall,
                        color = Mist,
                        modifier = Modifier.width(104.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = field.value,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Ink,
                        fontFamily = if (field.mono) FontFamily.Monospace else null,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (index < filtered.lastIndex) {
                    Divider()
                }
            }
        }
    }
}

@Composable
private fun ApplicationBlock(application: CardApplication, active: Boolean) {
    Column(modifier = Modifier.padding(bottom = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = application.label,
                style = MaterialTheme.typography.titleSmall,
                color = Ink,
                modifier = Modifier.weight(1f)
            )
            if (active) {
                Spacer(Modifier.width(6.dp))
                MetaTag("当前应用", Pine, PineSoft)
            }
            Spacer(Modifier.width(6.dp))
            ProtocolTag(application.protocol)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = application.aid,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            color = InkSecondary
        )
        if (!application.note.isNullOrBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(application.note, style = MaterialTheme.typography.bodySmall, color = Mist)
        }
        application.fields.forEach { field ->
            Spacer(Modifier.height(4.dp))
            Row {
                Text(
                    text = field.label,
                    style = MaterialTheme.typography.bodySmall,
                    color = Mist,
                    modifier = Modifier.width(96.dp)
                )
                Text(
                    text = field.value,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary,
                    fontFamily = if (field.mono) FontFamily.Monospace else null,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun RawFileBlock(raw: RawFile) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Inset)
            .padding(10.dp)
    ) {
        Text(
            text = listOfNotNull(
                raw.note,
                "SFI 0x${raw.sfi.toString(16).uppercase().padStart(2, '0')}",
                if (raw.record > 0) "#${raw.record}" else null
            ).joinToString(" · "),
            style = MaterialTheme.typography.labelSmall,
            color = InkSecondary
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = raw.hex,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            color = Pine
        )
    }
}

@Composable
private fun NoticeBanner(title: String, message: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = PineSoft
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(Pine))
            Spacer(Modifier.width(10.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, color = Pine)
                Text(message, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
            }
        }
    }
}

@Composable
private fun Divider() {
    Box(
        Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(Subtle)
    )
}

@Composable
private fun EmptyText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = InkSecondary
    )
}

@Composable
private fun TransactionNoteDialog(
    transaction: TransactionInfo,
    onDismiss: () -> Unit,
    onConfirm: (String?) -> Unit
) {
    var value by remember(transaction.id) { mutableStateOf(transaction.note.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (transaction.note.isNullOrBlank()) "添加交易备注" else "编辑交易备注",
                color = Ink
            )
        },
        text = {
            Column {
                Text(
                    text = listOfNotNull(
                        transaction.date,
                        transaction.time,
                        transaction.title
                    ).filter { it.isNotBlank() }.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it.take(120) },
                    label = { Text("备注") },
                    placeholder = { Text("例如：出差去杭州、换乘 2 号线") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "只保存在本机，不会写入卡片，也不会上传。",
                    style = MaterialTheme.typography.bodySmall,
                    color = Mist
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(value.trim().ifBlank { null }) }) {
                Text("保存", color = Pine)
            }
        },
        dismissButton = {
            Row {
                if (!transaction.note.isNullOrBlank()) {
                    TextButton(onClick = { onConfirm(null) }) {
                        Text("删除备注", color = Danger)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("取消", color = Mist)
                }
            }
        },
        containerColor = Paper
    )
}

private fun transactionSubtitle(transactions: List<TransactionInfo>, hasBank: Boolean): String {
    if (transactions.isEmpty()) {
        return if (hasBank) "银行卡芯片通常不保存消费账单" else "卡内没有可读记录"
    }
    val inferred = transactions.any { transaction -> transaction.flags.any { it.inferred } }
    val archived = transactions.count { it.archived }
    val channels = transactions.map { it.protocol }.filter { it.isTransit }.distinct()
    return buildString {
        append("共 ${transactions.size} 条")
        if (archived > 0) append(" · 本机另存 $archived 条")
        if (channels.size > 1) {
            append(" · ").append(channels.joinToString("/") { it.badge }).append(" 多通道已合并")
        }
        append(" · 时间倒序")
        if (inferred) append(" · 换乘/时段/异地为推断")
    }
}

private val BANK_PROTOCOLS = setOf(
    CardProtocol.UNIONPAY,
    CardProtocol.VISA,
    CardProtocol.MASTERCARD,
    CardProtocol.AMEX,
    CardProtocol.JCB,
    CardProtocol.DISCOVER,
    CardProtocol.OTHER_PAYMENT
)
