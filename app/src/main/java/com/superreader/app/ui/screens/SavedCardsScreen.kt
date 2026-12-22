package com.superreader.app.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.superreader.app.data.SavedCard
import com.superreader.app.protocol.Hex
import com.superreader.app.ui.components.MetaTag
import com.superreader.app.ui.components.Panel
import com.superreader.app.ui.components.ProtocolTag
import com.superreader.app.ui.components.SimpleTopBar
import com.superreader.app.ui.components.StatusTag
import com.superreader.app.ui.theme.Hairline
import com.superreader.app.ui.theme.Ink
import com.superreader.app.ui.theme.InkSecondary
import com.superreader.app.ui.theme.Mist
import com.superreader.app.ui.theme.Paper
import com.superreader.app.ui.theme.Pine

@Composable
fun SavedCardsScreen(
    cards: List<SavedCard>,
    onBack: () -> Unit,
    onOpen: (SavedCard) -> Unit,
    onRename: (String, String) -> Unit,
    onDelete: (String) -> Unit,
    onReadCard: () -> Unit
) {
    var renaming by remember { mutableStateOf<SavedCard?>(null) }
    var deleting by remember { mutableStateOf<SavedCard?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        SimpleTopBar(title = "我的卡包", onBack = onBack)
        if (cards.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Panel {
                        Text("还没有保存的卡片或证件", style = MaterialTheme.typography.titleMedium, color = Ink)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "读卡或读证后点右上角「保存」，完整字段会保存在这里，并可自定义名称。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkSecondary
                        )
                        Spacer(Modifier.height(16.dp))
                        OutlinedButton(
                            onClick = onReadCard,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Hairline)
                        ) { Text("去读一张卡", color = Pine) }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(
                        text = "手动保存 · 保留完整卡号、字段与原始数据 · 仅保存在本机",
                        style = MaterialTheme.typography.bodySmall,
                        color = Mist
                    )
                }
                items(cards, key = { it.id }) { card ->
                    SavedCardRow(
                        card = card,
                        onClick = { onOpen(card) },
                        onRename = { renaming = card },
                        onDelete = { deleting = card }
                    )
                }
            }
        }
    }

    renaming?.let { card ->
        NameDialog(
            title = "重命名卡片",
            initial = card.name,
            onDismiss = { renaming = null },
            onConfirm = { name ->
                onRename(card.id, name)
                renaming = null
            }
        )
    }

    deleting?.let { card ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("删除已保存的卡片？") },
            text = { Text("${card.name} 的完整读取数据将被删除，无法恢复。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete(card.id)
                        deleting = null
                    }
                ) { Text("删除") }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun SavedCardRow(
    card: SavedCard,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    val identity = card.report.identity
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Paper,
        border = BorderStroke(1.dp, Hairline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(start = 16.dp, top = 14.dp, bottom = 14.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    identity.protocols.firstOrNull()?.let { ProtocolTag(it) }
                    Spacer(Modifier.width(8.dp))
                    StatusTag(identity.status)
                    if (card.report.partial) {
                        Spacer(Modifier.width(6.dp))
                        MetaTag("部分数据")
                    }
                }
                Spacer(Modifier.height(7.dp))
                Text(
                    text = card.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = Ink,
                    maxLines = 1
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = listOfNotNull(
                        identity.subtitle,
                        identity.number?.let(Hex::maskNumber)
                    ).joinToString(" · ").ifBlank { identity.title },
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary,
                    maxLines = 1
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    text = listOfNotNull(
                        Hex.prettyDateTime(card.savedAt),
                        "${card.report.transactions.size} 条交易"
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = Mist
                )
            }
            IconButton(onClick = onRename, modifier = Modifier.size(44.dp)) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = "重命名",
                    tint = Mist,
                    modifier = Modifier.size(19.dp)
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(44.dp)) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "删除",
                    tint = Mist,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
internal fun NameDialog(
    title: String,
    initial: String,
    confirmText: String = "保存",
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var value by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it.take(40) },
                    label = { Text("名称") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "留空将使用卡片默认名称。",
                    style = MaterialTheme.typography.bodySmall,
                    color = Mist
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(value.trim()) },
                modifier = Modifier.heightIn(min = 44.dp)
            ) { Text(confirmText, color = Pine) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 44.dp)) {
                Text("取消")
            }
        }
    )
}
