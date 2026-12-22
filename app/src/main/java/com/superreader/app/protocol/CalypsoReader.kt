package com.superreader.app.protocol

import com.superreader.app.model.CardApplication
import com.superreader.app.model.CardCategory
import com.superreader.app.model.CardField
import com.superreader.app.model.CardIdentity
import com.superreader.app.model.CardProtocol
import com.superreader.app.model.CardStatus
import com.superreader.app.model.statusFor
import java.time.LocalDate

// Metrodroid 的 Calypso 家族公开文件路径。只读环境、ICC、合约列表与事件日志原文；
// 不解析票价，不尝试密钥，也不发送任何写卡命令。
class CalypsoReader(
    private val channel: ApduChannel,
    private val session: ReadSession
) {
    private data class Network(
        val title: String,
        val subtitle: String,
        val issuer: String?,
        val city: String?,
        val country: String?
    )

    fun read(): Boolean {
        var aid: String? = null
        var fci = ByteArray(0)
        for (candidate in AIDS) {
            if (channel.remainingMs() <= 0) break
            val response = channel.selectAid(candidate, "探测 Calypso 应用 $candidate")
            if (response.ok) {
                aid = candidate
                fci = response.data
                break
            }
        }
        val selectedAid = aid ?: return false

        session.markTransit()
        session.addRaw(selectedAid, CardProtocol.CALYPSO, 0, 0, fci, "Calypso FCI")

        val environment = readFileRecord(0x07, 1, "读取 Calypso 票务环境")
        if (environment != null) {
            session.addRaw(selectedAid, CardProtocol.CALYPSO, 0x07, 1, environment, "票务环境")
        }
        val icc = readFileRecord(0x02, 1, "读取 Calypso ICC") ?: readSelectedRecord(
            "0002",
            1,
            "读取 Calypso ICC（文件选择）"
        )
        if (icc != null) {
            session.addRaw(selectedAid, CardProtocol.CALYPSO, 0x02, 1, icc, "ICC 制造信息")
        }

        var contractRecords = 0
        for (record in 1..4) {
            if (channel.remainingMs() <= 0) break
            val data = readFileRecord(0x1E, record, "读取 Calypso 合约列表 #$record") ?: break
            session.addRaw(selectedAid, CardProtocol.CALYPSO, 0x1E, record, data, "合约列表（原始）")
            contractRecords++
        }

        var logRecords = 0
        for (record in 1..5) {
            if (channel.remainingMs() <= 0) break
            val data = readFileRecord(0x08, record, "读取 Calypso 事件日志 #$record") ?: break
            if (data.all { it.toInt() == 0 }) break
            session.addRaw(selectedAid, CardProtocol.CALYPSO, 0x08, record, data, "事件日志（原始）")
            logRecords++
        }

        val network = environment?.let(::identify) ?: GENERIC
        val serial = icc?.takeIf { it.size >= 20 }?.let { Hex.string(it.copyOfRange(12, 20)) }
            ?.takeIf { it.any { ch -> ch != '0' } }
        val manufacture = icc?.takeIf { it.size >= 27 }?.let {
            val days = ((it[25].toInt() and 0xFF) shl 8) or (it[26].toInt() and 0xFF)
            runCatching { LocalDate.of(1990, 1, 1).plusDays(days.toLong()).toString() }.getOrNull()
        }
        val networkId = environment?.let(::networkIdHex)

        val fields = mutableListOf<CardField>()
        session.addFieldIfValue(fields, "Calypso 应用", Hex.ascii(Hex.bytes(selectedAid)), mono = true)
        session.addFieldIfValue(fields, "网络 ID", networkId, mono = true)
        session.addFieldIfValue(fields, "芯片序列号", serial, mono = true)
        session.addFieldIfValue(fields, "制卡日期", manufacture)
        if (contractRecords > 0) fields += CardField("合约记录", "$contractRecords 条（原文）")
        if (logRecords > 0) fields += CardField("事件日志", "$logRecords 条（原文）")
        fields += CardField("读取范围", "票务环境 / ICC / 合约 / 日志；未解析票价与余额")

        val identity = CardIdentity(
            title = network.title,
            subtitle = network.subtitle,
            category = CardCategory.TRANSIT,
            number = serial,
            numberLabel = "芯片序列号",
            numberSensitive = true,
            issuer = network.issuer,
            city = network.city,
            country = network.country,
            cardType = "Calypso · ${network.title}",
            status = CardStatus.UNKNOWN,
            protocols = listOf(CardProtocol.CALYPSO),
            note = "实验功能：Metrodroid 的 Calypso 公开文件路径。只读取环境、ICC、合约与日志原文，" +
                "未解析票价与余额；不尝试密钥、不写卡、不上传。",
            fields = fields
        )
        session.setTransitIdentity(identity, identity.title)

        session.addApplication(
            CardApplication(
                aid = selectedAid,
                label = "Calypso",
                protocol = CardProtocol.CALYPSO,
                fields = listOf(
                    CardField("应用", Hex.ascii(Hex.bytes(selectedAid)), mono = true),
                    CardField("标准", "Calypso / ISO 7816-4", mono = true),
                    CardField("读取方式", "公开文件读取（无密钥）", mono = true)
                ),
                note = "Metrodroid Calypso 公开文件兼容"
            )
        )
        if (contractRecords == 0 && logRecords == 0) {
            session.warnOnce("Calypso 应用已识别，但未读取到合约或事件日志公开记录。")
        }
        return true
    }

    private fun readFileRecord(sfi: Int, record: Int, note: String): ByteArray? {
        val response = channel.readRecord(sfi, record, 0x1D, note)
        return response.takeIf { it.ok }?.data?.takeIf { it.isNotEmpty() }
    }

    private fun readSelectedRecord(fileId: String, record: Int, note: String): ByteArray? {
        if (!channel.selectFile(fileId).ok) return null
        val response = channel.readRecord(0, record, 0x1D, note)
        return response.takeIf { it.ok }?.data?.takeIf { it.isNotEmpty() }
    }

    private fun networkIdHex(environment: ByteArray): String {
        val value = if (environment.size >= 4) bits(environment, 13, 24) else 0L
        return "0x%06X".format(value)
    }

    private fun identify(environment: ByteArray): Network {
        if (environment.isEmpty()) return GENERIC
        if (environment.size >= 4 && Hex.long(environment.copyOfRange(0, 4)) == 0x7D0L) {
            return VENEZIA
        }
        val network24 = bits(environment, 13, 24)
        NETWORKS[network24]?.let { return it }
        when (network24) {
            0x124001L -> return OPUS
            0x56001L -> return MOBIB
        }
        if (bits(environment, 5, 24) == 0x380100L) return PISA
        val ravKav = bits(environment, 3, 20)
        if (ravKav == 0x37602L || ravKav == 0x37603L) return RAVKAV
        if (network24 shr 12 == 0x250L) return INTERCODE
        if (bits(environment, 13, 12) == 0x131L) return LISBOA
        return GENERIC
    }

    private fun bits(data: ByteArray, offset: Int, length: Int): Long {
        if (offset < 0 || length <= 0 || (offset + length + 7) / 8 > data.size) return 0
        var value = 0L
        for (index in 0 until length) {
            val bitIndex = offset + index
            val bit = (data[bitIndex / 8].toInt() shr (7 - bitIndex % 8)) and 1
            value = (value shl 1) or bit.toLong()
        }
        return value
    }

    private companion object {
        private val AIDS = listOf(
            "315449432E494341", // 1TIC.ICA
            "334D54522E494341"  // 3MTR.ICA
        )

        private val GENERIC = Network(
            title = "Calypso 交通卡",
            subtitle = "Calypso · 公开文件读取",
            issuer = null,
            city = null,
            country = null
        )

        private val NETWORKS = mapOf(
            0x250901L to Network("Navigo", "Navigo · 巴黎", "Île-de-France Mobilités", "巴黎", "法国"),
            0x250916L to Network("Tisséo", "Tisséo · 图卢兹", "Tisséo Collectivités", "图卢兹", "法国"),
            0x250064L to Network("TaM", "TaM · 蒙彼利埃", "Transports de l'agglomération de Montpellier", "蒙彼利埃", "法国"),
            0x250000L to Network("Pass Pass", "Pass Pass · 里尔", "Ilévia", "里尔", "法国"),
            0x250502L to Network("Oura", "Oura · 格勒诺布尔", "M tag", "格勒诺布尔", "法国"),
            0x250908L to Network("Korrigo", "Korrigo · 布列塔尼", "BreizhGo", "布列塔尼", "法国"),
            0x250920L to Network("Envibus", "Envibus · 昂蒂布", "Envibus", "昂蒂布", "法国"),
            0x250921L to Network("Gironde", "Gironde · 波尔多", "TransGironde", "波尔多", "法国")
        )

        private val OPUS = Network("Opus", "Opus · 蒙特利尔", "STM", "蒙特利尔", "加拿大")
        private val MOBIB = Network("Mobib", "Mobib · 布鲁塞尔", "STIB", "布鲁塞尔", "比利时")
        private val PISA = Network("Pisa", "Pisa · 比萨", "CTT Nord Pisa", "比萨", "意大利")
        private val RAVKAV = Network("Rav-Kav", "Rav-Kav · 以色列", "Transportation Ministry", null, "以色列")
        private val INTERCODE = Network("Intercode", "Intercode · 法国", null, null, "法国")
        private val LISBOA = Network("Lisboa Viva", "Lisboa Viva · 里斯本", null, "里斯本", "葡萄牙")
        private val VENEZIA = Network("Venezia", "Venezia · 威尼斯", "ACTV", "威尼斯", "意大利")
    }
}
