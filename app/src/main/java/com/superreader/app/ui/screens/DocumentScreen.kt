package com.superreader.app.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.superreader.app.BuildConfig
import com.superreader.app.model.DocumentInput
import com.superreader.app.model.DocumentKind
import com.superreader.app.ui.components.AccordionPanel
import com.superreader.app.ui.components.NfcWaves
import com.superreader.app.ui.components.Panel
import com.superreader.app.ui.components.SectionHeader
import com.superreader.app.ui.components.SimpleTopBar
import com.superreader.app.ui.theme.Amber
import com.superreader.app.ui.theme.AmberSoft
import com.superreader.app.ui.theme.Hairline
import com.superreader.app.ui.theme.Ink
import com.superreader.app.ui.theme.InkSecondary
import com.superreader.app.ui.theme.Mist
import com.superreader.app.ui.theme.Paper
import com.superreader.app.ui.theme.Pine
import com.superreader.app.ui.theme.PineDeep
import com.superreader.app.ui.theme.PineSoft
import java.time.LocalDate

@Composable
fun DocumentScreen(
    pending: DocumentInput?,
    nfcEnabled: Boolean,
    onBack: () -> Unit,
    onStart: (DocumentInput) -> Unit,
    onCancel: () -> Unit,
    onOpenNfcSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        SimpleTopBar(title = "证件读取", onBack = onBack)
        if (pending != null) {
            DocumentWaiting(
                kind = pending.kind,
                nfcEnabled = nfcEnabled,
                onCancel = onCancel,
                onOpenNfcSettings = onOpenNfcSettings
            )
        } else {
            DocumentForm(onStart = onStart)
        }
    }
}

@Composable
private fun DocumentForm(onStart: (DocumentInput) -> Unit) {
    var kind by rememberSaveable { mutableStateOf(DocumentKind.AUTO) }
    var number by rememberSaveable { mutableStateOf("") }
    var birth by rememberSaveable { mutableStateOf("") }
    var expiry by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                AccordionPanel(
                    title = "读取与隐私",
                    subtitle = "BAC 认证、数据处理与联网说明",
                    initiallyExpanded = false
                ) {
                    Text(
                        text = if (BuildConfig.EDITION == "lab") {
                            "电子护照与卡式通行证芯片受 BAC 保护，需要用证件机读区信息生成密钥。以下三项只在本机内存中参与认证，不写入历史、不上传；实验室版启动时与手动检查更新会读取版本清单，不启用读卡桥接。"
                        } else if (BuildConfig.EDITION == "dev" || BuildConfig.EDITION == "preview") {
                            "电子护照与卡式通行证芯片受 BAC 保护，需要用证件机读区信息生成密钥。以下三项只在本机内存中参与认证，不写入历史、不上传；本版在启动时与手动检查更新、以及局域网读卡桥接时联网，读卡数据不会上传。"
                        } else {
                            "电子护照与卡式通行证芯片受 BAC 保护，需要用证件机读区信息生成密钥。以下三项只在本机内存中参与认证，不写入历史、不上传；仅在启动时与手动检查更新时访问版本清单，读卡数据不会上传。"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                }
            }

            item { SectionHeader(title = "证件类型", subtitle = "不确定时保持自动识别") }

            item { DocumentKindGrid(selected = kind, onSelect = { kind = it }) }

            item {
                Panel(padding = 0.dp) {
                    DocumentField(
                        value = number,
                        onValueChange = { raw ->
                            number = raw.uppercase().filter { it.isLetterOrDigit() }.take(9)
                            error = null
                        },
                        label = "证件号码",
                        placeholder = "机读区中的号码，如 E12345678",
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Characters,
                            keyboardType = KeyboardType.Ascii
                        )
                    )
                    DocumentField(
                        value = birth,
                        onValueChange = {
                            birth = it.filter { c -> c.isDigit() }.take(8)
                            error = null
                        },
                        label = "出生日期",
                        placeholder = "YYYY-MM-DD",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        visualTransformation = DateMask
                    )
                    DocumentField(
                        value = expiry,
                        onValueChange = {
                            expiry = it.filter { c -> c.isDigit() }.take(8)
                            error = null
                        },
                        label = "有效期至",
                        placeholder = "YYYY-MM-DD",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        visualTransformation = DateMask
                    )
                    error?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = Amber,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            item {
                Panel {
                    Text(
                        text = "支持范围",
                        style = MaterialTheme.typography.titleSmall,
                        color = Ink
                    )
                    Spacer(Modifier.height(6.dp))
                    val devRange = if (BuildConfig.PREVIEW) {
                        "· 电子港澳居民来往内地通行证（CR 机读码，实验）\n" +
                            "· 电子台湾居民来往大陆通行证（CT 机读码，实验）\n" +
                            "两项新证件在预览版与开发版提供，按 2012/2015 版卡式证件机读码解析，尚未完成真卡验收。\n"
                    } else {
                        ""
                    }
                    Text(
                        text = "· 中国普通电子护照（TD3 机读区）\n" +
                            "· 2014 版电子往来港澳通行证（卡式 TD1）\n" +
                            "· 2016 版电子往来台湾通行证（卡式 TD1）\n" +
                            devRange +
                            "读取 DG1 机读区与 DG2 证件照；指纹等需扩展访问控制的数据不读取。证件类型与芯片内容不一致时，以芯片为准。",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Paper,
            shadowElevation = 10.dp,
            border = BorderStroke(1.dp, Hairline)
        ) {
            Button(
                onClick = {
                    error = validate(number, birth, expiry)
                    if (error == null) {
                        onStart(
                            DocumentInput(
                                kind = kind,
                                documentNumber = number.trim().uppercase(),
                                birthDate = normalizeDate(birth),
                                expiryDate = normalizeDate(expiry)
                            )
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .height(48.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PineDeep,
                    contentColor = Color.White
                )
            ) {
                Text("开始读取证件")
            }
        }
    }
}

@Composable
private fun DocumentKindGrid(
    selected: DocumentKind,
    onSelect: (DocumentKind) -> Unit
) {
    val kinds = buildList {
        add(DocumentKind.AUTO)
        add(DocumentKind.PASSPORT)
        add(DocumentKind.HK_MACAO)
        add(DocumentKind.TAIWAN)
        if (BuildConfig.PREVIEW) {
            add(DocumentKind.HOME_RETURN)
            add(DocumentKind.TAIWAN_COMPATRIOT)
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        kinds.chunked(2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                row.forEach { kind ->
                    DocumentKindChip(
                        label = kind.display,
                        selected = selected == kind,
                        modifier = Modifier.weight(1f),
                        onClick = { onSelect(kind) }
                    )
                }
                if (row.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun DocumentField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    keyboardOptions: KeyboardOptions,
    visualTransformation: VisualTransformation = VisualTransformation.None
) {
    val focusRequester = remember { FocusRequester() }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { focusRequester.requestFocus() }
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Mist
        )
        Spacer(Modifier.height(5.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester),
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = Ink),
            cursorBrush = SolidColor(Pine),
            keyboardOptions = keyboardOptions,
            visualTransformation = visualTransformation,
            decorationBox = { innerTextField ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 26.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Mist
                        )
                    }
                    innerTextField()
                }
            }
        )
        Spacer(Modifier.height(10.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Hairline)
        )
    }
}

@Composable
private fun DocumentKindChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(56.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) PineDeep else Paper,
        border = BorderStroke(1.dp, if (selected) PineDeep else Hairline)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = if (selected) Color.White else Ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun DocumentWaiting(
    kind: DocumentKind,
    nfcEnabled: Boolean,
    onCancel: () -> Unit,
    onOpenNfcSettings: () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "document-wait")
    val scale by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "document-scale"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 28.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(16.dp))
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
        Spacer(Modifier.height(20.dp))
        Text(
            text = "请将${if (kind == DocumentKind.AUTO) "证件" else kind.shortDisplay}贴近手机背面",
            style = MaterialTheme.typography.headlineSmall,
            color = Ink,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (kind.shortDisplay != kind.display) {
                "${kind.display} · 读取需要 BAC 认证，通常 2–5 秒。"
            } else {
                "正在等待电子证件芯片。读取需要 BAC 认证，通常 2–5 秒。"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = InkSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "请保持证件贴合，不要移动或移开。",
            style = MaterialTheme.typography.bodySmall,
            color = Mist,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(18.dp))
        if (!nfcEnabled) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = AmberSoft
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "NFC 未开启",
                        style = MaterialTheme.typography.titleSmall,
                        color = Ink,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onOpenNfcSettings, modifier = Modifier.heightIn(min = 44.dp)) {
                        Text("去开启", color = Amber)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        OutlinedButton(
            onClick = onCancel,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, Hairline)
        ) {
            Text("取消等待", color = InkSecondary)
        }
        Spacer(Modifier.height(12.dp))
    }
}

private fun validate(number: String, birth: String, expiry: String): String? {
    val cleanNumber = number.filter { it.isLetterOrDigit() }
    if (cleanNumber.length < 5) return "请填写机读区中的证件号码（至少 5 位）"
    if (cleanNumber.length > 9) return "证件号码不超过 9 位，请检查是否填入了其他内容"
    val birthDate = parseDate(birth) ?: return "出生日期格式应为 YYYY-MM-DD"
    val expiryDate = parseDate(expiry) ?: return "有效期格式应为 YYYY-MM-DD"
    if (birthDate.isAfter(LocalDate.now())) return "出生日期不能晚于今天"
    if (expiryDate.isBefore(birthDate)) return "有效期不能早于出生日期"
    return null
}

private val DateMask = VisualTransformation { text ->
    val digits = text.text.filter { it.isDigit() }.take(8)
    val shown = buildString {
        append(digits.take(4))
        if (digits.length > 4) {
            append('-')
            append(digits.substring(4, minOf(6, digits.length)))
        }
        if (digits.length > 6) {
            append('-')
            append(digits.substring(6))
        }
    }
    TransformedText(
        AnnotatedString(shown),
        object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val o = offset.coerceIn(0, digits.length)
                return when {
                    o <= 4 -> o
                    o <= 6 -> o + 1
                    else -> o + 2
                }
            }

            override fun transformedToOriginal(offset: Int): Int {
                val t = offset.coerceIn(0, shown.length)
                return when {
                    t <= 4 -> t
                    t <= 6 -> t - 1
                    t == 7 -> 6
                    else -> t - 2
                }.coerceIn(0, digits.length)
            }
        }
    )
}

private fun normalizeDate(value: String): String {
    val digits = value.filter { it.isDigit() }
    return if (digits.length == 8) {
        "${digits.substring(0, 4)}-${digits.substring(4, 6)}-${digits.substring(6, 8)}"
    } else {
        value.trim()
    }
}

private fun parseDate(value: String): LocalDate? =
    runCatching { LocalDate.parse(normalizeDate(value)) }.getOrNull()
