package com.superreader.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.superreader.app.model.CardProtocol
import com.superreader.app.model.CardStatus
import com.superreader.app.model.TransactionDirection
import com.superreader.app.model.TransactionFlag
import com.superreader.app.model.TransactionInfo
import com.superreader.app.model.TransactionMode
import com.superreader.app.protocol.Hex
import com.superreader.app.protocol.TransitParsing
import com.superreader.app.ui.theme.Amber
import com.superreader.app.ui.theme.BankBlue
import com.superreader.app.ui.theme.Danger
import com.superreader.app.ui.theme.Hairline
import com.superreader.app.ui.theme.Ink
import com.superreader.app.ui.theme.InkSecondary
import com.superreader.app.ui.theme.Inset
import com.superreader.app.ui.theme.LocalAppPalette
import com.superreader.app.ui.theme.Mist
import com.superreader.app.ui.theme.Paper
import com.superreader.app.ui.theme.Pine
import com.superreader.app.ui.theme.PineSoft
import com.superreader.app.ui.theme.Subtle

@Composable
fun Panel(
    modifier: Modifier = Modifier,
    padding: androidx.compose.ui.unit.Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = Paper,
        border = BorderStroke(1.dp, Hairline)
    ) {
        Column(modifier = Modifier.padding(padding), content = content)
    }
}

@Composable
fun AccordionPanel(
    title: String,
    subtitle: String,
    initiallyExpanded: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(initiallyExpanded) }
    Panel(padding = 16.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable { expanded = !expanded }
                .heightIn(min = 52.dp),
            verticalAlignment = Alignment.CenterVertically // align-items: center
        ) {
            // flex: 1; min-width: 0 —— 标题与摘要单行省略，避免挤压右侧箭头
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Mist,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Icon(
                imageVector = if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                contentDescription = if (expanded) "收起" else "展开",
                tint = InkSecondary,
                modifier = Modifier.size(22.dp)
            )
        }
        if (expanded) {
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Ink)
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Mist)
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun KeyValue(
    label: String,
    value: String?,
    mono: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (value.isNullOrBlank()) return
    Column(modifier = modifier.padding(vertical = 7.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Mist)
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = Ink,
            fontFamily = if (mono) FontFamily.Monospace else null
        )
    }
}

@Composable
fun ProtocolTag(protocol: CardProtocol, modifier: Modifier = Modifier) {
    val (fg, bg) = protocolColors(protocol)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = bg
    ) {
        Text(
            text = protocol.display,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

// 标签统一走中性底 + 细描边：在白底上仍有清晰边界，又不至于像色块那样抢文字。
// 语义靠 5dp 圆点区分，文字保持中性色，长列表里扫读更快。
@Composable
private fun TagPill(
    text: String,
    modifier: Modifier = Modifier,
    contentColor: Color = InkSecondary,
    background: Color = Subtle,
    borderColor: Color? = Hairline,
    dotColor: Color? = null,
    compact: Boolean = false
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = background,
        border = borderColor?.let { BorderStroke(1.dp, it) }
    ) {
        Row(
            modifier = Modifier.padding(
                start = if (dotColor != null) 8.dp else if (compact) 7.dp else 10.dp,
                end = if (compact) 7.dp else 10.dp,
                top = if (compact) 2.dp else 4.dp,
                bottom = if (compact) 2.dp else 4.dp
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun ChannelBadge(protocol: CardProtocol) {
    TagPill(text = protocol.badge, contentColor = InkSecondary, compact = true)
}

@Composable
fun StatusTag(status: CardStatus) {
    val dot = when (status) {
        CardStatus.ACTIVE -> Pine
        CardStatus.EXPIRING -> Amber
        CardStatus.EXPIRED -> Danger
        CardStatus.UNKNOWN -> Mist
    }
    TagPill(text = status.display, contentColor = Ink, dotColor = dot)
}

@Composable
fun MetaTag(text: String, color: Color = InkSecondary, background: Color = Subtle) {
    TagPill(
        text = text,
        contentColor = color,
        background = background,
        // 彩色底本身已有边界，只有中性底需要描边补清晰度。
        borderColor = if (background == Subtle) Hairline else null
    )
}

@Composable
fun SimpleTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "返回",
                    tint = Ink
                )
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = Ink,
            modifier = Modifier.weight(1f)
        )
        actions()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransactionListItem(
    transaction: TransactionInfo,
    expanded: Boolean,
    onToggleDetails: () -> Unit,
    showChannel: Boolean = false,
    onEditNote: (() -> Unit)? = null
) {
    // 1E 旅程记录才有线路号/子类型这类字段；18 消费记录只有 23 字节，不能按同一偏移解释。
    val journeyFields = remember(transaction.protocol, transaction.rawHex) {
        if (transaction.protocol != CardProtocol.T_UNION) return@remember null
        val bytes = transaction.rawHex
            ?.takeIf { it.length >= 64 }
            ?.let { runCatching { Hex.bytes(it) }.getOrNull() }
            ?.takeIf { it.size >= 32 }
            ?: return@remember null
        TransitParsing.journeyRecordFields(bytes).takeIf { it.isNotBlank() }
    }
    val hasDetails = transaction.rawHex != null || onEditNote != null
    // 城市 · 线路 · 时间：结构化字段优先，缺少线路名时从副标题里找线路号。
    val route = transactionRoute(transaction)
    val dateTime = listOfNotNull(
        transaction.date.takeIf { it.isNotBlank() },
        transaction.time.take(5).takeIf { it.isNotBlank() }
    ).joinToString(" ")
    val captionLead = route.ifBlank { transaction.subtitle.orEmpty().trim() }
    val caption = listOfNotNull(
        captionLead.takeIf { it.isNotBlank() },
        dateTime.takeIf { it.isNotBlank() }
    ).joinToString(" · ")

    // 一笔交易只对应一个列表项；展开内容仍属于该项，不再在行下追加独立文字按钮。
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (hasDetails) {
                        Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onToggleDetails)
                    } else {
                        Modifier
                    }
                )
                .padding(vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically // align-items: center
        ) {
            DirectionMark(transaction) // 左侧图标：固定 36dp，不参与拉伸
            Spacer(Modifier.width(12.dp))
            // flex: 1; min-width: 0 —— weight 分走剩余宽度，所有文本单行省略兜底
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showChannel && transaction.protocol.isTransit) {
                        ChannelBadge(transaction.protocol)
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        text = transaction.title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (caption.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = caption,
                        style = MaterialTheme.typography.bodySmall,
                        color = Mist,
                        maxLines = 2,
                        softWrap = true
                    )
                }
                if (!transaction.note.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "备注 · ${transaction.note}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Pine,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (transaction.flags.isNotEmpty() || transaction.archived) {
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (transaction.archived) MetaTag("本机留存")
                        transaction.flags.forEach { flag -> FlagChip(flag) }
                        if (transaction.flags.any { it.inferred }) {
                            Text(
                                text = "推断",
                                style = MaterialTheme.typography.labelSmall,
                                color = Mist,
                                modifier = Modifier.padding(top = 3.dp)
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            // flex-shrink: 0 —— 金额列不参与压缩，金额与余额各自单行
            val isDirectionMark = transaction.direction == TransactionDirection.ENTRY ||
                transaction.direction == TransactionDirection.EXIT
            Column(
                modifier = Modifier.widthIn(min = 72.dp),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = amountText(transaction),
                    // 进站/出站是状态而非金额，用小号标签字重，避免与金额争夺视觉层级。
                    style = if (isDirectionMark) {
                        MaterialTheme.typography.labelLarge
                    } else {
                        MaterialTheme.typography.titleMedium
                    },
                    fontWeight = if (isDirectionMark) FontWeight.Medium else FontWeight.SemiBold,
                    color = amountColor(transaction.direction),
                    maxLines = 1,
                    softWrap = false
                )
                val balance = if (transaction.countDelta == null) transaction.balanceAfterCents else null
                if (balance != null) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "余额 ${Hex.money(balance, transaction.currency)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Mist,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
        if (expanded && hasDetails) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 48.dp, bottom = 12.dp)
            ) {
                if (!journeyFields.isNullOrBlank()) {
                    Text(
                        text = "记录字段",
                        style = MaterialTheme.typography.labelSmall,
                        color = Mist
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = journeyFields,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = InkSecondary,
                        lineHeight = 19.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Inset)
                            .padding(10.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                }
                if (transaction.rawHex != null) {
                    Text(
                        text = "原始数据",
                        style = MaterialTheme.typography.labelSmall,
                        color = Mist
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = transaction.rawHex,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = InkSecondary,
                        lineHeight = 19.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Inset)
                            .padding(10.dp)
                    )
                }
                if (onEditNote != null) {
                    if (transaction.rawHex != null) Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onEditNote)
                            .heightIn(min = 44.dp)
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (transaction.note.isNullOrBlank()) "添加备注" else "编辑备注",
                            style = MaterialTheme.typography.labelLarge,
                            color = Pine
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DirectionMark(transaction: TransactionInfo) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = transactionIcon(transaction),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(20.dp)
        )
    }
}

private fun transactionIcon(transaction: TransactionInfo): ImageVector = when (transaction.mode) {
    TransactionMode.METRO -> TransportIcons.Metro
    TransactionMode.BUS -> TransportIcons.Bus
    TransactionMode.FERRY -> TransportIcons.Ferry
    TransactionMode.TAXI -> TransportIcons.Taxi
    TransactionMode.RETAIL -> TransportIcons.Retail
    TransactionMode.TOP_UP -> TransportIcons.TopUp
    TransactionMode.OTHER -> when (transaction.direction) {
        TransactionDirection.ENTRY -> TransportIcons.Entry
        TransactionDirection.EXIT -> TransportIcons.Exit
        else -> TransportIcons.Receipt
    }
}

@Composable
private fun FlagChip(flag: TransactionFlag) {
    val dot = when (flag) {
        TransactionFlag.FREE, TransactionFlag.FREE_TRANSFER -> Pine
        TransactionFlag.TRANSFER -> BankBlue
        TransactionFlag.OUT_OF_CITY -> Amber
        TransactionFlag.DAWN, TransactionFlag.NIGHT -> BankBlue
    }
    TagPill(text = flag.display, contentColor = Ink, dotColor = dot, compact = true)
}

private val LINE_LABEL = Regex(
    "(卡内线路码\\s*\\d+|线路/站点码\\s*[0-9A-Fa-f]+|线路\\s*\\d+|\\d+\\s*号线|\\d+\\s*路|Line\\s*\\d+)",
    RegexOption.IGNORE_CASE
)

internal fun transactionRoute(transaction: TransactionInfo): String {
    val city = transaction.city?.trim().orEmpty()
    val line = transaction.line?.trim()?.takeIf { it.isNotBlank() }
        ?: transaction.subtitle
            ?.split(" · ")
            ?.firstOrNull { LINE_LABEL.containsMatchIn(it) }
            ?.trim()
    val actionWords = setOf("进站", "出站", "乘车", "消费", "充值")
    val fallback = if (line == null) {
        val segments = transaction.subtitle
            ?.split(" · ")
            ?.map { it.trim() }
            ?.filter { it.isNotBlank() && it != city && it !in actionWords }
            .orEmpty()
        segments.joinToString(" · ").takeIf { it.isNotBlank() }
    } else null
    return listOf(city, line ?: fallback.orEmpty())
        .filter { it.isNotBlank() }
        .distinct()
        .joinToString(" · ")
}

private fun amountText(transaction: TransactionInfo): String {
    transaction.countDelta?.let { delta ->
        return when (transaction.direction) {
            TransactionDirection.TOP_UP -> "+${kotlin.math.abs(delta)} 次"
            TransactionDirection.SPEND -> "−${kotlin.math.abs(delta)} 次"
            else -> "${kotlin.math.abs(delta)} 次"
        }
    }
    return when (transaction.direction) {
        TransactionDirection.TOP_UP -> "+" + Hex.money(transaction.amountCents, transaction.currency)
        TransactionDirection.SPEND ->
            if (transaction.amountCents == 0L) Hex.money(0, transaction.currency)
            else "−" + Hex.money(transaction.amountCents, transaction.currency)
        TransactionDirection.ENTRY -> "进站"
        TransactionDirection.EXIT -> "出站"
        TransactionDirection.OTHER ->
            if (transaction.amountCents > 0) Hex.money(transaction.amountCents, transaction.currency) else ""
    }
}

@Composable
private fun amountColor(direction: TransactionDirection): Color = when (direction) {
    TransactionDirection.TOP_UP -> Pine
    TransactionDirection.SPEND -> Ink
    TransactionDirection.ENTRY, TransactionDirection.EXIT -> InkSecondary
    TransactionDirection.OTHER -> InkSecondary
}

@Composable
fun protocolColors(protocol: CardProtocol): Pair<Color, Color> {
    val palette = LocalAppPalette.current
    return when (protocol) {
        CardProtocol.T_UNION -> Pine to PineSoft
        CardProtocol.CITY_UNION -> palette.ferry to palette.ferrySoft
        CardProtocol.OCTOPUS -> palette.bus to palette.busSoft
        CardProtocol.MACAU_PASS -> palette.jcb to palette.jcbSoft
        CardProtocol.EASYCARD -> palette.bankBlue to palette.bankBlueSoft
        CardProtocol.T_MONEY -> palette.retail to palette.retailSoft
        CardProtocol.SUICA -> palette.taxi to palette.taxiSoft
        CardProtocol.ICOCA -> palette.taxi to palette.taxiSoft
        CardProtocol.EZLINK -> palette.metro to palette.metroSoft
        CardProtocol.NETS_FLASHPAY -> palette.metro to palette.metroSoft
        CardProtocol.LOCAL_TRANSIT -> palette.ferry to palette.ferrySoft
        CardProtocol.CALYPSO -> palette.metro to palette.metroSoft
        CardProtocol.UNIONPAY -> palette.unionpay to palette.unionpaySoft
        CardProtocol.VISA -> palette.bankBlue to palette.bankBlueSoft
        CardProtocol.MASTERCARD -> palette.amber to palette.amberSoft
        CardProtocol.AMEX -> palette.amex to palette.amexSoft
        CardProtocol.JCB -> palette.jcb to palette.jcbSoft
        CardProtocol.DISCOVER -> palette.discover to palette.discoverSoft
        CardProtocol.EMRTD -> palette.slate to palette.slateSoft
        else -> palette.inkSecondary to palette.subtle
    }
}
