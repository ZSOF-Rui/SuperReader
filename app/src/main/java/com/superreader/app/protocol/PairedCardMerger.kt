package com.superreader.app.protocol

import com.superreader.app.model.CardCategory
import com.superreader.app.model.CardField
import com.superreader.app.model.CardProtocol
import com.superreader.app.model.ReadReport

/**
 * 八达通全国通等 Type-A/Type-F 复合卡在 Android 上一次贴卡通常只会暴露一种射频技术。
 * 交通联合侧识别为 31048500 号段后，由界面切换到仅轮询 NFC-F 再读八达通侧，
 * 这里把两次读取的公开结果合并为一张卡，两个钱包余额保持独立。
 */
object PairedCardMerger {
    const val OCTOPUS_TUNION_IIN = "31048500"

    fun isOctopusTUnion(report: ReadReport): Boolean {
        val identity = report.identity
        if (CardProtocol.T_UNION !in identity.protocols) return false
        return identity.number?.filter { it.isDigit() }?.startsWith(OCTOPUS_TUNION_IIN) == true ||
            identity.title.contains("八达通")
    }

    fun mergeTUnionOctopus(tunion: ReadReport, octopus: ReadReport): ReadReport? {
        if (!isOctopusTUnion(tunion)) return null
        if (CardProtocol.OCTOPUS !in octopus.identity.protocols) return null
        val first = tunion.identity
        val second = octopus.identity
        val protocols = (first.protocols + second.protocols).distinct()
        val title = "八达通 · 全国通卡"
        val mergedFields = (first.fields + second.fields)
            .distinctBy { it.label to it.value }
            .toMutableList()
            .apply {
                TransitChannelFields.forSecondary(second).forEach { field ->
                    if (none { it.label == field.label && it.value == field.value }) add(field)
                }
                if (none { it.label == "交易通道" }) {
                    add(
                        CardField(
                            "交易通道",
                            protocols.joinToString(" · ") { "${it.badge} ${it.display}" }
                        )
                    )
                }
            }
        val identity = first.copy(
            title = title,
            subtitle = "Octopus · 交通联合",
            category = CardCategory.TRANSIT,
            city = second.city ?: first.city,
            country = second.country ?: first.country,
            protocols = protocols,
            issuer = listOfNotNull(first.issuer, second.issuer)
                .distinct()
                .joinToString(" / ")
                .ifBlank { null },
            note = "八达通全国通复合卡同时提供交通联合与 FeliCa 八达通应用；两套钱包余额分别展示，交易记录仍受各自卡内权限限制。",
            fields = mergedFields
        )
        return tunion.copy(
            tech = listOf(tunion.tech, octopus.tech)
                .filter { it.isNotBlank() }
                .distinct()
                .joinToString(" / "),
            identity = identity,
            wallets = (tunion.wallets + octopus.wallets).distinctBy {
                listOf(it.protocol.name, it.label, it.balanceCents, it.currency).joinToString("|")
            },
            transactions = (tunion.transactions + octopus.transactions)
                .distinctBy { listOf(it.protocol.name, it.id).joinToString("|") },
            applications = (tunion.applications + octopus.applications).distinctBy {
                "${it.protocol.name}|${it.aid}"
            },
            rawFiles = (tunion.rawFiles + octopus.rawFiles).distinctBy {
                listOf(it.aid, it.sfi, it.record, it.hex).joinToString("|")
            },
            logs = tunion.logs + octopus.logs,
            warnings = (
                tunion.warnings +
                    "已继续读取八达通 FeliCa 标准（System Code 8008），八达通余额与交通联合余额分别列出" +
                    octopus.warnings
                ).distinct(),
            partial = tunion.partial || octopus.partial
        )
    }
}
