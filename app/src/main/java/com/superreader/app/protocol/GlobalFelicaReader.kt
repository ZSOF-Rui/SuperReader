package com.superreader.app.protocol

import com.superreader.app.model.CardApplication
import com.superreader.app.model.CardCategory
import com.superreader.app.model.CardField
import com.superreader.app.model.CardIdentity
import com.superreader.app.model.CardProtocol
import com.superreader.app.model.CardStatus

// Metrodroid FeliCa 识别路径：Request System Code 与 Request Service / Read Without Encryption
// 都是公开的免认证命令。这里只读取公开服务块原文，不尝试认证、不写卡。
class GlobalFelicaReader(
    private val transport: FelicaTransport,
    private val session: ReadSession
) {
    fun read(): Boolean {
        val channel = FelicaChannel(transport, session.extraLogs)
        val systemCodes = channel.readSystemCodes()
        if (systemCodes.isEmpty()) return false

        val entry = GlobalCardCatalog.matchFelica(systemCodes.toSet()) ?: return false
        session.addRawHex(
            "FELICA",
            CardProtocol.GLOBAL_TRANSIT,
            FelicaFrames.CMD_REQUEST_SYSTEM_CODE,
            0,
            systemCodes.joinToString("") { "%04X".format(it) },
            "Request System Code"
        )
        session.markTransit()

        var servicesRead = 0
        entry.services.forEach { service ->
            if (!channel.requestService(service.code)) return@forEach
            val block = channel.readBlock(service.code, 0) ?: return@forEach
            servicesRead++
            session.addRawHex(
                "FELICA",
                CardProtocol.GLOBAL_TRANSIT,
                service.code,
                0,
                Hex.string(block),
                "${entry.card.title} ${service.label}"
            )
        }

        val fields = mutableListOf(
            CardField(
                "FeliCa 系统码",
                systemCodes.joinToString(" / ") { "%04X".format(it) },
                mono = true
            ),
            CardField("识别依据", "Metrodroid 公开系统码", mono = true)
        )
        if (entry.services.isNotEmpty()) {
            fields += CardField(
                "公开服务",
                if (servicesRead == 0) "未读取到公开块" else "$servicesRead / ${entry.services.size} 项"
            )
            entry.services.forEach { service ->
                fields += CardField("服务 ${"%04X".format(service.code)}", service.label)
            }
        }
        fields += CardField("读取范围", "系统码 / 公开服务块；未认证、未写卡")
        fields += CardField("解析状态", "已识别卡种；余额与交易解析待后续版本")

        val identity = CardIdentity(
            title = entry.card.title,
            subtitle = entry.card.subtitle,
            category = CardCategory.TRANSIT,
            number = transport.uidHex,
            numberLabel = "FeliCa IDm",
            numberSensitive = false,
            issuer = entry.card.issuer,
            city = entry.card.city,
            country = entry.card.country,
            cardType = entry.card.cardType,
            status = CardStatus.UNKNOWN,
            protocols = listOf(CardProtocol.GLOBAL_TRANSIT),
            note = entry.card.note,
            fields = fields
        )
        session.setTransitIdentity(identity, identity.title)
        session.addApplication(
            CardApplication(
                aid = entry.systemCodes.joinToString("/") { "%04X".format(it) },
                label = entry.card.title,
                protocol = CardProtocol.GLOBAL_TRANSIT,
                fields = listOf(
                    CardField("标准", "FeliCa", mono = true),
                    CardField("系统码", systemCodes.joinToString(" / ") { "%04X".format(it) }, mono = true),
                    CardField("读取方式", "公开命令；未认证", mono = true)
                ),
                note = "Metrodroid FeliCa 系统码兼容"
            )
        )
        session.warnOnce(
            "已按 Metrodroid 公开 FeliCa 系统码识别 ${entry.card.title}；" +
                "本版本只读取公开服务块，未解析余额与交易。"
        )
        return true
    }
}
