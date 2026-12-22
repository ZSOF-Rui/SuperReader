package com.superreader.app.data

import com.superreader.app.model.ReadReport
import com.superreader.app.model.CardProtocol
import com.superreader.app.model.TransactionInfo
import com.superreader.app.protocol.Hex

fun buildDiagnosticText(
    report: ReadReport,
    transactions: List<TransactionInfo>,
    versionName: String,
    versionCode: Int
): String = buildString {
    appendLine("卡阅 SuperReader 诊断报告")
    appendLine("应用版本: $versionName ($versionCode)")
    appendLine("读取时间: ${Hex.prettyDateTime(report.scannedAtEpochMs).orEmpty()}")
    appendLine("卡片名称: ${report.identity.title}")
    appendLine("卡片类别: ${report.identity.category.display}")
    appendLine("UID: ${report.uid}")
    appendLine("技术: ${report.tech}")
    appendLine("协议: ${report.identity.protocols.joinToString { it.display }}")
    appendLine("卡号: ${report.identity.number?.let(Hex::maskNumber) ?: "未读取"}")
    appendLine("发卡方: ${report.identity.issuer ?: "芯片未公开"}")
    appendLine("城市/省份: ${listOfNotNull(report.identity.city, report.identity.province).joinToString(" / ").ifBlank { "未读取" }}")
    appendLine("有效期: ${listOfNotNull(report.identity.validFrom, report.identity.validTo).joinToString(" - ").ifBlank { "未读取" }}")
    appendLine("读取状态: ${if (report.partial) "部分读取" else "完整读取"}")
    appendLine()

    if (report.identity.fields.isNotEmpty()) {
        appendLine("== 卡片字段 ==")
        report.identity.fields.forEach { field ->
            appendLine("${field.label}: ${maskNumberLike(field.label, field.value, report.identity.number, field.sensitive)}")
        }
        appendLine()
    }

    if (report.wallets.isNotEmpty()) {
        appendLine("== 钱包 ==")
        report.wallets.forEach { wallet ->
            appendLine(
                "${wallet.label}: ${Hex.money(wallet.balanceCents, wallet.currency)}" +
                    " · ${wallet.protocol.display}" +
                    (wallet.source?.let { " · $it" } ?: "")
            )
        }
        appendLine()
    }

    appendLine("== 交易记录（${transactions.size} 条）==")
    if (transactions.isEmpty()) {
        appendLine("无")
    } else {
        transactions.forEachIndexed { index, transaction ->
            val flags = transaction.flags.joinToString("、") { it.display }
            appendLine(
                buildString {
                    append("${index + 1}. ${transaction.date} ${transaction.time}")
                    append(" | ${transaction.direction.name}/${transaction.mode.display}")
                    if (transaction.protocol != CardProtocol.UNKNOWN) {
                        append(" | 通道 ${transaction.protocol.badge} ${transaction.protocol.display}")
                    }
                    append(" | ${Hex.money(transaction.amountCents, transaction.currency)}")
                    append(" | ${transaction.title}")
                    transaction.subtitle?.takeIf { it.isNotBlank() }?.let { append(" | $it") }
                    transaction.terminal?.takeIf { it.isNotBlank() }?.let { append(" | 终端 $it") }
                    transaction.balanceAfterCents?.let {
                        append(" | 余额 ${Hex.money(it, transaction.currency)}")
                    }
                    if (flags.isNotBlank()) append(" | 标记 $flags")
                    transaction.note?.takeIf { it.isNotBlank() }?.let { append(" | 备注 $it") }
                }
            )
            transaction.rawHex?.takeIf { it.isNotBlank() }?.let {
                appendLine("   RAW $it")
            }
        }
    }
    appendLine()

    if (report.applications.isNotEmpty()) {
        appendLine("== 支付/证件应用（${report.applications.size} 个）==")
        report.applications.forEach { application ->
            appendLine("${application.label} · ${application.protocol.display} · AID ${application.aid}")
            application.fields.forEach { field ->
                appendLine("  ${field.label}: ${maskNumberLike(field.label, field.value, report.identity.number, field.sensitive)}")
            }
        }
        appendLine()
    }

    appendLine("== 卡内原始文件（${report.rawFiles.size} 个）==")
    if (report.rawFiles.isEmpty()) {
        appendLine("历史记录不保存原始文件。")
    } else {
        report.rawFiles.forEach { raw ->
            appendLine(
                "AID ${raw.aid} · ${raw.protocol.display} · SFI 0x" +
                    raw.sfi.toString(16).uppercase().padStart(2, '0') +
                    " · #${raw.record}" +
                    (raw.note?.let { " · $it" } ?: "")
            )
            appendLine(raw.hex)
        }
    }
    appendLine()

    appendLine("== APDU 指令（${report.logs.size} 条）==")
    if (report.logs.isEmpty()) {
        appendLine("历史记录不保存 APDU。")
    } else {
        report.logs.forEach { log ->
            log.note?.takeIf { it.isNotBlank() }?.let { appendLine("# $it") }
            appendLine("→ ${log.command}")
            appendLine("← ${log.response}")
        }
    }
    appendLine()

    if (report.warnings.isNotEmpty()) {
        appendLine("== 提醒 ==")
        report.warnings.forEach { appendLine("- $it") }
        appendLine()
    }

    appendLine("说明：本文件由用户主动导出，卡号已脱敏；原始 APDU 与交易记录可能包含芯片公开数据，请勿公开分享。")
}

private val NUMBER_LABEL_HINTS = listOf("卡号", "序列号", "账号", "证件号", "PAN")

private fun maskNumberLike(label: String, value: String, number: String?, sensitive: Boolean): String {
    if (sensitive || NUMBER_LABEL_HINTS.any { label.contains(it, ignoreCase = true) }) {
        return Hex.maskNumber(value)
    }
    val target = number?.filter(Char::isDigit).orEmpty()
    if (target.length < 8) return value
    val digits = value.filter(Char::isDigit)
    return if (digits.contains(target)) Hex.maskNumber(value) else value
}
