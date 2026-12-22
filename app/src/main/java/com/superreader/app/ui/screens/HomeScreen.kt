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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.superreader.app.BuildConfig
import com.superreader.app.data.DemoCard
import com.superreader.app.data.HistoryEntry
import com.superreader.app.model.CardProtocol
import com.superreader.app.protocol.Hex
import com.superreader.app.ui.ReaderUiState
import com.superreader.app.ui.components.BrandMark
import com.superreader.app.ui.components.NfcCardMark
import com.superreader.app.ui.components.Panel
import com.superreader.app.ui.components.SectionHeader
import com.superreader.app.ui.theme.Amber
import com.superreader.app.ui.theme.AmberSoft
import com.superreader.app.ui.theme.DocBg
import com.superreader.app.ui.theme.DocFg
import com.superreader.app.ui.theme.Hairline
import com.superreader.app.ui.theme.HeroBg
import com.superreader.app.ui.theme.Ink
import com.superreader.app.ui.theme.InkSecondary
import com.superreader.app.ui.theme.Mist
import com.superreader.app.ui.theme.Paper
import com.superreader.app.ui.theme.Pine
import com.superreader.app.ui.theme.PineSoft
import com.superreader.app.ui.theme.Subtle

@Composable
fun HomeScreen(
    state: ReaderUiState,
    onHistory: () -> Unit,
    onSaved: () -> Unit,
    onDocument: () -> Unit,
    onSettings: () -> Unit,
    onHistoryEntry: (HistoryEntry) -> Unit,
    onDemo: (DemoCard) -> Unit,
    onLab: () -> Unit,
    onOpenNfcSettings: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BrandMark(size = 42.dp)
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "卡阅",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Ink,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onHistory, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.AutoMirrored.Filled.List, contentDescription = "历史记录", tint = Ink)
                }
                IconButton(onClick = onSaved, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.Star, contentDescription = "我的卡包", tint = Ink)
                }
                IconButton(onClick = onSettings, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.Settings, contentDescription = "设置", tint = Ink)
                }
            }
            Text(
                text = "交通卡 · 银行卡 · 电子证件 · 离线读懂芯片信息",
                style = MaterialTheme.typography.bodySmall,
                color = Mist,
                modifier = Modifier.padding(start = 54.dp, top = 2.dp)
            )
        }

        if (state.nfcSupported) {
            item {
                NfcBanner(
                    enabled = state.nfcEnabled,
                    onOpenSettings = onOpenNfcSettings
                )
            }
        }

        item {
            ScanHero(
                nfcReady = state.nfcSupported && state.nfcEnabled,
                onDemo = onDemo
            )
        }

        item {
            DocumentEntry(onClick = onDocument)
        }

        if (BuildConfig.LAB) {
            item {
                LabEntry(onClick = onLab)
            }
        }

        if (state.history.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "最近读取",
                    subtitle = "历史只保存在本机",
                    trailing = {
                        TextButton(onClick = onHistory, modifier = Modifier.heightIn(min = 44.dp)) {
                            Text("全部", color = Pine)
                        }
                    }
                )
            }
            item {
                Panel(padding = 6.dp) {
                    state.history.take(3).forEachIndexed { index, entry ->
                        HistoryCompactRow(entry = entry, onClick = { onHistoryEntry(entry) })
                        if (index < minOf(2, state.history.lastIndex)) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp)
                                    .height(1.dp)
                                    .background(Subtle)
                            )
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(2.dp))
            Text(
                text = when {
                    BuildConfig.EDITION == "lab" ->
                        "实验室版：可读 MIFARE 尾块并可选写入恢复测试；请只在归你所有的卡上使用。"
                    BuildConfig.EDITION == "dev" || BuildConfig.EDITION == "preview" ->
                        "只读设计：不写卡、不克隆、不上传卡片数据；仅局域网桥接与启动/手动更新检查使用网络。"
                    else ->
                        "只读设计：不写卡、不克隆、不上传卡片数据；仅启动时与手动检查更新访问版本清单。"
                },
                style = MaterialTheme.typography.bodySmall,
                color = Mist,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun DocumentEntry(onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = Paper,
        border = BorderStroke(1.dp, Hairline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(DocBg),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "证",
                    style = MaterialTheme.typography.titleMedium,
                    color = DocFg
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "读取电子证件",
                    style = MaterialTheme.typography.titleSmall,
                    color = Ink
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "护照 · 港澳台通行证 · BAC 认证",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = "进入",
                style = MaterialTheme.typography.labelLarge,
                color = Pine
            )
        }
    }
}

@Composable
private fun LabEntry(onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = Paper,
        border = BorderStroke(1.dp, AmberSoft)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(AmberSoft),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Lab",
                    style = MaterialTheme.typography.labelMedium,
                    color = Amber
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "实验室深度探测",
                    style = MaterialTheme.typography.titleSmall,
                    color = Ink
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "ATS · 全量 AID · 文件树 · 尾块 · 写入恢复测试",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = "实验",
                style = MaterialTheme.typography.labelLarge,
                color = Amber
            )
        }
    }
}

@Composable
private fun NfcBanner(enabled: Boolean, onOpenSettings: () -> Unit) {
    val background = if (enabled) PineSoft else AmberSoft
    val dot = if (enabled) Pine else Amber
    val title = if (enabled) "NFC 已开启" else "NFC 未开启"
    val detail = if (enabled) {
        "将卡片贴近手机背面上半部分，会自动开始读取。"
    } else {
        "打开 NFC 后，贴卡即可自动读取。"
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = background
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(9.dp).clip(CircleShape).background(dot))
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = Ink)
                Text(detail, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
            }
            if (!enabled) {
                TextButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.heightIn(min = 44.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = Amber)
                ) {
                    Text("去开启")
                }
            }
        }
    }
}

@Composable
private fun ScanHero(nfcReady: Boolean, onDemo: (DemoCard) -> Unit) {
    val transition = rememberInfiniteTransition(label = "nfc-breathe")
    val scale by transition.animateFloat(
        initialValue = 0.97f,
        targetValue = 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600),
            repeatMode = RepeatMode.Reverse
        ),
        label = "nfc-scale"
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = Paper,
        border = BorderStroke(1.dp, Hairline)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 150.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(HeroBg)
                    .padding(vertical = 18.dp, horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                NfcCardMark(
                    modifier = Modifier
                        .fillMaxWidth(0.74f)
                        .aspectRatio(5f / 3f)
                        .graphicsLayer(scaleX = scale, scaleY = scale)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .clip(RoundedCornerShape(50))
                        .background(Paper)
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = if (nfcReady) "等待贴卡" else "演示可用",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (nfcReady) Pine else Amber
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            Text(
                text = "把卡片贴在手机背面",
                style = MaterialTheme.typography.titleLarge,
                color = Ink,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (BuildConfig.EXPERIMENTAL) {
                    "识别到 ISO-DEP、FeliCa 或 MIFARE Classic 卡片后自动读取，请保持贴合约 2 秒。"
                } else {
                    "识别到 ISO-DEP 卡片后自动读取，请保持贴合约 2 秒。"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = InkSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(18.dp))
            Text(
                text = "没有实体卡？先看演示",
                style = MaterialTheme.typography.labelSmall,
                color = Mist,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            val demoRows = listOf(
                DemoCard.TRANSIT to "交通卡",
                DemoCard.BANK to "银行卡"
            )
            demoRows.chunked(2).forEachIndexed { index, row ->
                if (index > 0) Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    row.forEach { (card, label) ->
                        OutlinedButton(
                            onClick = { onDemo(card) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Hairline),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Text(
                                text = label,
                                color = Pine,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryCompactRow(entry: HistoryEntry, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val protocol = entry.protocols.firstOrNull()
            ?.let { name -> runCatching { CardProtocol.valueOf(name) }.getOrNull() }
            ?: CardProtocol.UNKNOWN
        Surface(
            modifier = Modifier.size(38.dp),
            shape = CircleShape,
            color = if (protocol == CardProtocol.UNKNOWN) Subtle else PineSoft
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = protocol.badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = Pine,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (!entry.number.isNullOrBlank()) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = Hex.maskNumber(entry.number),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = Mist,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = entry.timeLabel(),
                style = MaterialTheme.typography.bodySmall,
                color = Mist,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(10.dp))
        entry.balanceCents?.let {
            Text(
                text = Hex.money(it),
                style = MaterialTheme.typography.titleSmall,
                fontFamily = FontFamily.Monospace,
                color = Ink,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
