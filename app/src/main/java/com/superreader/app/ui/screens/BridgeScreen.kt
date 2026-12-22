package com.superreader.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.superreader.app.bridge.BridgeStatus
import com.superreader.app.protocol.Hex
import com.superreader.app.ui.components.MetaTag
import com.superreader.app.ui.components.Panel
import com.superreader.app.ui.components.SectionHeader
import com.superreader.app.ui.components.SimpleTopBar
import com.superreader.app.ui.theme.Amber
import com.superreader.app.ui.theme.Hairline
import com.superreader.app.ui.theme.Ink
import com.superreader.app.ui.theme.InkSecondary
import com.superreader.app.ui.theme.Mist
import com.superreader.app.ui.theme.Paper
import com.superreader.app.ui.theme.Pine
import com.superreader.app.ui.theme.PineSoft
import kotlinx.coroutines.delay

@Composable
fun BridgeScreen(
    status: BridgeStatus,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onBack: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1600)
            copied = false
        }
    }

    val address = status.addresses.firstOrNull()
    val pairingText = if (address != null && status.port > 0) {
        "http://$address:${status.port}\n配对码：${status.token}"
    } else {
        ""
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SimpleTopBar(title = "手机读卡桥接", onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Panel {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MetaTag("开发版", color = Pine, background = PineSoft)
                        MetaTag("只读", color = InkSecondary)
                        MetaTag("局域网", color = InkSecondary)
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "把手机当作电脑的读卡器",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Ink
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "电脑上的卡阅开发版通过局域网连接这台手机。电脑发起读卡后，你把卡片贴近手机，手机会读取并回传脱敏诊断文本。电脑不接触 NFC，也不接收原始 APDU。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSecondary
                    )
                }
            }

            item {
                Panel {
                    SectionHeader(
                        title = "桥接状态",
                        subtitle = "只在打开本页且应用位于前台时监听"
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        status.error != null -> Amber
                                        status.waiting || status.reading -> Amber
                                        status.running -> Pine
                                        else -> Hairline
                                    }
                                )
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = when {
                                status.error != null -> status.error
                                status.reading -> "正在读取卡片…"
                                status.waiting -> "电脑正在等待，请把卡片贴近手机"
                                status.running -> "正在监听，等待电脑连接"
                                else -> "未开启"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = if (status.error != null) Amber else Ink
                        )
                    }

                    if (status.running) {
                        Spacer(Modifier.height(14.dp))
                        Text("连接地址", style = MaterialTheme.typography.labelSmall, color = Mist)
                        Spacer(Modifier.height(4.dp))
                        if (status.addresses.isEmpty()) {
                            Text(
                                text = "未发现局域网地址，请先连接 Wi-Fi 或电脑的手机热点。",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Amber
                            )
                        } else {
                            status.addresses.forEach { host ->
                                Text(
                                    text = "http://$host:${status.port}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Ink,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text("配对码", style = MaterialTheme.typography.labelSmall, color = Mist)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = status.token,
                            style = MaterialTheme.typography.headlineSmall,
                            color = Pine,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    if (pairingText.isNotBlank()) {
                                        clipboard.setText(AnnotatedString(pairingText))
                                        copied = true
                                    }
                                },
                                enabled = pairingText.isNotBlank(),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp),
                                shape = MaterialTheme.shapes.medium,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Pine,
                                    contentColor = Paper
                                )
                            ) {
                                Text(if (copied) "已复制" else "复制配对信息")
                            }
                            OutlinedButton(
                                onClick = onStop,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp),
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Text("停止桥接", color = Ink)
                            }
                        }
                        if (status.served > 0) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "已处理 ${status.served} 次请求",
                                style = MaterialTheme.typography.bodySmall,
                                color = Mist
                            )
                        }
                    } else {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "开启后会生成一次性配对码，并监听 8848–8857 中的空闲端口。停止桥接或离开本页即关闭监听。",
                            style = MaterialTheme.typography.bodySmall,
                            color = Mist
                        )
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = onStart,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            shape = MaterialTheme.shapes.medium,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Pine,
                                contentColor = Paper
                            )
                        ) {
                            Text("开启局域网桥接")
                        }
                    }
                }
            }

            if (status.lastTitle != null) {
                item {
                    Panel {
                        SectionHeader(
                            title = "最近一次回传",
                            subtitle = status.lastAt.takeIf { it > 0 }
                                ?.let { Hex.prettyDateTime(it) }
                                ?: "刚刚"
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = status.lastTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = Ink
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "完整脱敏诊断文本已发送给电脑；卡号、证件号在文本中保持掩码。",
                            style = MaterialTheme.typography.bodySmall,
                            color = Mist
                        )
                    }
                }
            }

            item {
                Panel {
                    SectionHeader(title = "电脑端怎么连", subtitle = "Windows 开发版 · 手机读卡")
                    Spacer(Modifier.height(12.dp))
                    StepRow("1", "让电脑和手机连同一个局域网", "电脑接手机热点，或两者接同一个 Wi-Fi。")
                    StepRow("2", "在 Windows 开发版选择「手机读卡」", "输入上方地址与配对码，点「等待贴卡」。")
                    StepRow("3", "把卡片贴近手机", "手机读取完成后自动回传，电脑显示诊断文本。")
                    StepRow("4", "再读一张", "电脑会重新发起等待；也可以先复制上次结果。")
                }
            }

            item {
                Panel {
                    SectionHeader(title = "边界", subtitle = "为什么这不是遥控写卡器")
                    Spacer(Modifier.height(10.dp))
                    Bullet("只回传诊断文本：电脑不能发送 APDU，也不能指定选择哪个应用或文件。")
                    Bullet("只读：不提供写卡、圈存、消费、克隆或模拟指令。")
                    Bullet("配对码 + 局域网限制：只接受同一局域网内的请求，所有请求都要配对码。")
                    Bullet("前台限定：锁屏、切到后台或离开本页会立即停止监听。")
                    Bullet("开发版限定：正式版与预览版没有这段代码入口；各版本的更新检查只读取版本清单。")
                }
            }

            item {
                Text(
                    text = "开发版实验功能，未在真机与真卡上完成桥接验收。请只读取本人持有或已授权的卡片。",
                    style = MaterialTheme.typography.bodySmall,
                    color = Mist,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun StepRow(number: String, title: String, detail: String) {
    Row(modifier = Modifier.padding(vertical = 8.dp)) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(PineSoft),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number,
                style = MaterialTheme.typography.labelLarge,
                color = Pine
            )
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall, color = Ink)
            Spacer(Modifier.height(2.dp))
            Text(detail, style = MaterialTheme.typography.bodySmall, color = Mist)
        }
    }
}

@Composable
private fun Bullet(text: String) {
    Row(modifier = Modifier.padding(vertical = 4.dp)) {
        Text("·", style = MaterialTheme.typography.bodyMedium, color = Pine)
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
    }
}
