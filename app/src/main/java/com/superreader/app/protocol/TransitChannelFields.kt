package com.superreader.app.protocol

import com.superreader.app.model.CardField
import com.superreader.app.model.CardIdentity

/**
 * 同一张实体卡上的第二套交通应用：既保留它的应用名，也直接给出该应用自己的号码标签。
 * 交通联合、八达通、澳门通等号码互不相等，不能只展示主应用的卡号。
 */
internal object TransitChannelFields {
    fun forSecondary(secondary: CardIdentity): List<CardField> = buildList {
        val protocol = secondary.protocols.firstOrNull()
        val appLabel = protocol?.display ?: "副应用"
        add(CardField("另含交通应用", secondary.title))
        secondary.cardType?.takeIf { it.isNotBlank() && it != secondary.title }?.let {
            add(CardField("另含应用类型", it))
        }
        secondary.number?.takeIf { it.isNotBlank() }?.let { number ->
            val numberLabel = secondary.numberLabel.takeIf { it.isNotBlank() } ?: "卡号/序列号"
            val shown = if (secondary.numberSensitive) Hex.maskNumber(number) else number
            add(CardField("$appLabel · $numberLabel", shown, mono = true))
        }
        secondary.city?.takeIf { it.isNotBlank() }?.let {
            add(CardField("另含应用城市", it))
        }
        secondary.validTo?.let {
            add(CardField("另含应用有效期", Hex.prettyDate(it) ?: it))
        }
    }
}
