package com.superreader.app.protocol

import com.superreader.app.model.CardField
import com.superreader.app.model.CardProtocol
import com.superreader.app.model.ReadReport

/**
 * 八达通卡面 8/9 位号码不是 FeliCa IDm，也不在 0x0117 免密余额块中。
 * 官方查询需要 OCAP 在线查询；本应用保持离线只读，因此支持用户按 IDm 在本机补录卡面号码，
 * 并把“八达通卡号”和“FeliCa IDm（芯片识别码）”作为两个字段分别展示。
 */
object OctopusCardNumber {
    const val IDM_FIELD = "八达通 · FeliCa IDm"
    const val NUMBER_FIELD = "八达通卡号"

    fun normalize(raw: String): String? {
        val digits = raw.filter { it.isDigit() }
        return when (digits.length) {
            8 -> digits
            9 -> "${digits.take(8)}(${digits.last()})"
            else -> null
        }
    }

    fun idmOf(report: ReadReport): String? {
        report.identity.fields.firstOrNull { it.label == IDM_FIELD }?.value
            ?.takeIf { it.isNotBlank() }
            ?.let { return it }
        val identity = report.identity
        if (CardProtocol.OCTOPUS in identity.protocols &&
            identity.numberLabel.contains("FeliCa IDm", ignoreCase = true)
        ) {
            return identity.number?.takeIf { it.isNotBlank() }
        }
        return null
    }

    fun hasOctopus(report: ReadReport): Boolean =
        CardProtocol.OCTOPUS in report.identity.protocols ||
            report.applications.any { it.protocol == CardProtocol.OCTOPUS } ||
            report.wallets.any { it.protocol == CardProtocol.OCTOPUS } ||
            idmOf(report) != null

    fun enrich(report: ReadReport, idm: String, number: String): ReadReport {
        if (idm.isBlank() || number.isBlank()) return report
        val fields = report.identity.fields
            .filterNot { it.label == NUMBER_FIELD || it.label == IDM_FIELD }
            .toMutableList()
        fields += CardField(IDM_FIELD, idm, mono = true)
        fields += CardField(NUMBER_FIELD, number, mono = true)
        val standalone = CardProtocol.OCTOPUS in report.identity.protocols &&
            CardProtocol.T_UNION !in report.identity.protocols
        val identity = if (standalone) {
            report.identity.copy(
                number = number,
                numberLabel = NUMBER_FIELD,
                numberSensitive = false,
                fields = fields
            )
        } else {
            report.identity.copy(fields = fields)
        }
        return report.copy(identity = identity)
    }

    fun withCardNumberHint(report: ReadReport): ReadReport {
        if (!hasOctopus(report)) return report
        val fields = report.identity.fields
            .filterNot { it.label == NUMBER_FIELD }
            .toMutableList()
        val idm = idmOf(report)
        if (idm != null && fields.none { it.label == IDM_FIELD }) {
            fields += CardField(IDM_FIELD, idm, mono = true)
        }
        fields += CardField(NUMBER_FIELD, "未补录（卡内公开块不含八达通卡面号码）")
        return report.copy(identity = report.identity.copy(fields = fields))
    }
}
