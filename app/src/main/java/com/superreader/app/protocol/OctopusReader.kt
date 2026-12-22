package com.superreader.app.protocol

import com.superreader.app.model.CardApplication
import com.superreader.app.model.CardCategory
import com.superreader.app.model.CardField
import com.superreader.app.model.CardIdentity
import com.superreader.app.model.CardProtocol
import com.superreader.app.model.WalletInfo
import com.superreader.app.model.statusFor

class OctopusReader(
    private val transport: FelicaTransport,
    private val session: ReadSession
) {
    fun read(): Boolean {
        val idm = transport.idm()
        if (idm.size != 8) {
            session.warnOnce("八达通读取失败：FeliCa IDm 长度异常")
            return false
        }
        val channel = FelicaChannel(transport, session.extraLogs)
        val serviceOk = channel.requestService(SERVICE_BALANCE)
        val serviceError = channel.lastError
        val block = channel.readBlock(SERVICE_BALANCE, 0)
        if (block == null) {
            if (serviceOk) {
                session.warnOnce("八达通余额读取失败：${channel.lastError ?: "卡片已锁定或余额服务不可用"}")
            } else {
                session.warnOnce(
                    "未识别到八达通应用：${channel.lastError ?: serviceError ?: "服务不可用"}"
                )
            }
            return serviceOk
        }
        if (!serviceOk && serviceError != null) {
            session.warnOnce("八达通服务查询异常，已直接读取余额：$serviceError")
        }

        val decoded = decodeBalance(block)
        val balance = decoded?.cents
        session.markTransit()
        session.addRaw(SYSTEM_CODE_HEX, CardProtocol.OCTOPUS, SERVICE_BALANCE, 0, block, "八达通余额块")

        val baseFields = mutableListOf(
            CardField(OctopusCardNumber.IDM_FIELD, Hex.string(idm), mono = true),
            CardField("系统代码", SYSTEM_CODE_HEX, mono = true),
            CardField("余额服务", SERVICE_BALANCE_HEX, mono = true),
            CardField(
                "余额偏移",
                if (decoded?.legacyFallback == true) "HK$3.50（旧版回退）" else "HK$5.00（新版默认）"
            ),
            CardField(
                "偏移说明",
                if (decoded?.legacyFallback == true) {
                    "raw < 500，按旧版 350 解析；新版会解释为负余额"
                } else {
                    "默认按新版 500；2017 前旧卡若未更新，可能低 HK$15.00"
                }
            ),
            CardField("读取方式", "FeliCa 06 Read Without Encryption", mono = true),
            CardField("芯片应用", "FeliCa · Octopus")
        )
        val identity = CardIdentity(
            title = "八达通",
            subtitle = "Octopus · 中国香港",
            category = CardCategory.TRANSIT,
            number = Hex.string(idm),
            numberLabel = "FeliCa IDm（芯片识别码）",
            numberSensitive = false,
            issuer = "Octopus Cards Limited",
            city = "香港",
            country = "中国香港",
            cardType = "八达通 · 电子钱包",
            status = statusFor(null),
            protocols = listOf(CardProtocol.OCTOPUS),
            note = "FeliCa System Code 8008，余额默认按新版偏移 500 换算；旧卡若未在 2017 后更新，可能低 HK$15.00。FeliCa IDm 是芯片识别码，不是卡面 8/9 位八达通卡号；卡面号码可在结果页本机补录（卡内公开块不含该号码，官方 OCAP 查询需要联网）。交易记录位于加密专用服务，无密钥条件下不读取。",
            fields = baseFields
        )
        session.setTransitIdentity(identity, identity.title)

        if (decoded == null) {
            session.warnOnce("八达通余额块数值异常，未显示余额")
        } else {
            if (decoded.legacyFallback) {
                session.warnOnce(
                    "八达通余额原始值低于新版偏移，已按旧版 HK$3.50 回退解析；" +
                        "若为新版卡负余额，显示值可能偏高，待真卡复核。"
                )
            }
            session.addWallet(
                WalletInfo(
                    label = "八达通余额",
                    balanceCents = decoded.cents,
                    currency = "HKD",
                    protocol = CardProtocol.OCTOPUS,
                    note = if (decoded.legacyFallback) "已扣除卡内偏移（旧版 350）" else "已扣除卡内偏移（新版 500）",
                    source = "FeliCa 0117 / block 00"
                )
            )
        }

        session.addApplication(
            CardApplication(
                aid = SYSTEM_CODE_HEX,
                label = "Octopus",
                protocol = CardProtocol.OCTOPUS,
                fields = listOf(
                    CardField("标准", "FeliCa / JIS X 6319-4", mono = true),
                    CardField("System Code", SYSTEM_CODE_HEX, mono = true),
                    CardField("Balance Service", SERVICE_BALANCE_HEX, mono = true)
                )
            )
        )
        session.warnOnce("实验功能：八达通仅读取余额；交易记录为加密专用服务，无密钥不读取")
        return true
    }

    companion object {
        const val SYSTEM_CODE = 0x8008
        const val SYSTEM_CODE_HEX = "8008"
        const val SERVICE_BALANCE = 0x0117
        const val SERVICE_BALANCE_HEX = "0117"
        private const val NEW_OFFSET = 500
        private const val LEGACY_OFFSET = 350
        private const val MAX_RAW = 100_000L

        // 2017-10 起八达通允许透支 HK$50，余额偏移从 350 改为 500；卡内无可读发行日期，
        // Metrodroid 等实现默认按 500 解析。raw < 500 时按旧版 350 回退，避免旧卡低余额读成 null。
        internal fun decodeBalance(block: ByteArray): OctopusBalance? {
            if (block.size < 4) return null
            val raw = Hex.long(block.copyOfRange(0, 4))
            if (raw > MAX_RAW) return null
            return when {
                raw >= NEW_OFFSET -> OctopusBalance((raw - NEW_OFFSET) * 10, NEW_OFFSET, false)
                raw >= LEGACY_OFFSET -> OctopusBalance((raw - LEGACY_OFFSET) * 10, LEGACY_OFFSET, true)
                else -> null
            }
        }
    }
}

internal data class OctopusBalance(
    val cents: Long,
    val offset: Int,
    val legacyFallback: Boolean
)
