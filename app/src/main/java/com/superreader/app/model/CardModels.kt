package com.superreader.app.model

import com.superreader.app.protocol.Hex
import java.time.LocalDate

enum class CardProtocol(val display: String, val short: String, val badge: String) {
    T_UNION("交通联合", "T-Union", "TU"),
    CITY_UNION("城市一卡通", "CityUnion", "CU"),
    OCTOPUS("八达通", "Octopus", "OP"),
    MACAU_PASS("澳门通", "Macau Pass", "MP"),
    EASYCARD("悠游卡", "EasyCard", "EC"),
    T_MONEY("T-money", "T-money", "TM"),
    SUICA("Suica / PASMO", "Suica/PASMO", "SU"),
    ICOCA("ICOCA", "ICOCA", "IC"),
    EZLINK("EZ-Link", "EZ-Link", "EZ"),
    NETS_FLASHPAY("NETS FlashPay", "NETS", "NF"),
    LOCAL_TRANSIT("地方交通卡", "Local", "LT"),
    CALYPSO("Calypso 交通卡", "Calypso", "CY"),
    GLOBAL_TRANSIT("全球交通卡", "Global", "GT"),
    UNIONPAY("银联 PBOC", "UnionPay", "UP"),
    VISA("Visa", "Visa", "VI"),
    MASTERCARD("万事达", "Mastercard", "MC"),
    AMEX("美国运通", "Amex", "AX"),
    JCB("JCB", "JCB", "JC"),
    DISCOVER("Discover", "Discover", "DS"),
    OTHER_PAYMENT("EMV 支付应用", "EMV", "EMV"),
    EMRTD("电子证件", "eMRTD", "ID"),
    UNKNOWN("未知应用", "Unknown", "?");

    val isTransit: Boolean get() = this == T_UNION || this == CITY_UNION ||
        this == OCTOPUS || this == MACAU_PASS || this == EASYCARD ||
        this == T_MONEY || this == SUICA || this == ICOCA || this == EZLINK ||
        this == NETS_FLASHPAY || this == LOCAL_TRANSIT || this == CALYPSO ||
        this == GLOBAL_TRANSIT
    val isBank: Boolean get() =
        this == UNIONPAY || this == VISA || this == MASTERCARD || this == AMEX ||
            this == JCB || this == DISCOVER || this == OTHER_PAYMENT
    val isDocument: Boolean get() = this == EMRTD
}

enum class CardCategory(val display: String) {
    TRANSIT("交通卡"),
    BANK("银行卡"),
    DUAL("双标卡"),
    DOCUMENT("电子证件"),
    SOURCE("源数据卡"),
    UNKNOWN("未知卡")
}

enum class DocumentKind(val display: String, val shortDisplay: String = display) {
    AUTO("自动识别"),
    PASSPORT("护照"),
    HK_MACAO("往来港澳通行证"),
    TAIWAN("往来台湾通行证"),
    HOME_RETURN("港澳居民来往内地通行证", "回乡证"),
    TAIWAN_COMPATRIOT("台湾居民来往大陆通行证", "台胞证")
}

data class DocumentInput(
    val kind: DocumentKind = DocumentKind.AUTO,
    val documentNumber: String,
    val birthDate: String,
    val expiryDate: String
)

enum class CardStatus(val display: String) {
    ACTIVE("有效"),
    EXPIRING("即将到期"),
    EXPIRED("已过期"),
    UNKNOWN("有效期未知")
}

enum class TransactionDirection {
    SPEND,
    TOP_UP,
    ENTRY,
    EXIT,
    OTHER
}

enum class TransactionMode(val display: String) {
    METRO("地铁"),
    BUS("公交"),
    FERRY("轮渡"),
    TAXI("出租"),
    RETAIL("消费"),
    TOP_UP("充值"),
    OTHER("其他")
}

data class CardField(
    val label: String,
    val value: String,
    val mono: Boolean = false,
    val sensitive: Boolean = false
)

data class CardIdentity(
    val title: String,
    val subtitle: String? = null,
    val category: CardCategory = CardCategory.UNKNOWN,
    val number: String? = null,
    val numberLabel: String = "卡号",
    val numberSensitive: Boolean = false,
    val issuer: String? = null,
    val city: String? = null,
    val province: String? = null,
    val validFrom: String? = null,
    val validTo: String? = null,
    val cardType: String? = null,
    val status: CardStatus = CardStatus.UNKNOWN,
    val protocols: List<CardProtocol> = emptyList(),
    val country: String? = null,
    val bin: String? = null,
    val note: String? = null,
    val fields: List<CardField> = emptyList()
) {
    fun maskedNumber(showFull: Boolean): String? {
        val value = number ?: return null
        if (showFull || !numberSensitive) return value
        return Hex.maskNumber(value)
    }
}

data class WalletInfo(
    val label: String,
    val balanceCents: Long,
    val currency: String = "CNY",
    val protocol: CardProtocol,
    val note: String? = null,
    val source: String? = null
)

data class TransactionInfo(
    val id: String,
    val date: String,
    val time: String,
    val epochMillis: Long? = null,
    val amountCents: Long = 0,
    val currency: String = "CNY",
    val direction: TransactionDirection = TransactionDirection.OTHER,
    val mode: TransactionMode = TransactionMode.OTHER,
    val title: String,
    val subtitle: String? = null,
    val city: String? = null,
    val line: String? = null,
    val station: String? = null,
    val terminal: String? = null,
    val balanceAfterCents: Long? = null,
    val protocol: CardProtocol = CardProtocol.UNKNOWN,
    val rawHex: String? = null,
    val flags: List<TransactionFlag> = emptyList(),
    val note: String? = null,
    val archived: Boolean = false,
    /** 次卡充次/扣次的有符号次数；金额字段留空时用于展示次数。 */
    val countDelta: Int? = null
) {
    val sortKey: String get() = date + time
    val hasFare: Boolean get() = direction == TransactionDirection.SPEND || direction == TransactionDirection.TOP_UP

    fun fingerprint(): String {
        val base = listOf(
            protocol.name,
            date,
            time,
            amountCents.toString(),
            direction.name,
            terminal.orEmpty(),
            station.orEmpty(),
            line.orEmpty(),
            city.orEmpty(),
            title
        ).joinToString("|")
        return if (date.isBlank() && time.isBlank()) "$base|$id" else base
    }
}

data class CardApplication(
    val aid: String,
    val label: String,
    val protocol: CardProtocol,
    val fields: List<CardField> = emptyList(),
    val note: String? = null
)

data class CardVariant(
    val id: String,
    val protocol: CardProtocol,
    val label: String,
    val identity: CardIdentity,
    val wallets: List<WalletInfo> = emptyList(),
    val transactions: List<TransactionInfo> = emptyList(),
    val applicationAid: String? = null
)

data class RawFile(
    val aid: String,
    val protocol: CardProtocol,
    val sfi: Int,
    val record: Int,
    val hex: String,
    val note: String? = null
)

data class ApduLogEntry(
    val command: String,
    val response: String,
    val note: String? = null,
    val elapsedMs: Long = 0
)

data class ReadReport(
    val uid: String,
    val tech: String,
    val scannedAtEpochMs: Long,
    val identity: CardIdentity,
    val wallets: List<WalletInfo> = emptyList(),
    val transactions: List<TransactionInfo> = emptyList(),
    val applications: List<CardApplication> = emptyList(),
    val variants: List<CardVariant> = emptyList(),
    val rawFiles: List<RawFile> = emptyList(),
    val logs: List<ApduLogEntry> = emptyList(),
    val warnings: List<String> = emptyList(),
    val partial: Boolean = false,
    val demo: Boolean = false,
    val photoJpeg: ByteArray? = null
) {
    val primaryWallet: WalletInfo? get() = wallets.firstOrNull()
    val balanceCents: Long? get() = primaryWallet?.balanceCents
    val transactionCount: Int get() = transactions.size
}

enum class ReadStage {
    IDLE,
    NFC_OFF,
    WAITING,
    CONNECTING,
    IDENTIFYING,
    READING_TRANSIT,
    READING_PAYMENT,
    READING_DOCUMENT,
    PARSING,
    DONE,
    ERROR
}

data class ReadProgress(
    val stage: ReadStage,
    val message: String = ""
)

fun statusFor(validTo: String?, now: LocalDate = LocalDate.now()): CardStatus {
    val date = Hex.parseDate(validTo) ?: return CardStatus.UNKNOWN
    return when {
        date.isBefore(now) -> CardStatus.EXPIRED
        date.isBefore(now.plusDays(90)) -> CardStatus.EXPIRING
        else -> CardStatus.ACTIVE
    }
}

fun protocolTone(protocol: CardProtocol): String = when (protocol) {
    CardProtocol.T_UNION -> "transit"
    CardProtocol.CITY_UNION -> "city"
    CardProtocol.OCTOPUS -> "octopus"
    CardProtocol.MACAU_PASS -> "macau"
    CardProtocol.EASYCARD -> "easycard"
    CardProtocol.T_MONEY -> "tmoney"
    CardProtocol.SUICA -> "suica"
    CardProtocol.ICOCA -> "suica"
    CardProtocol.EZLINK -> "ezlink"
    CardProtocol.NETS_FLASHPAY -> "ezlink"
    CardProtocol.LOCAL_TRANSIT -> "local"
    CardProtocol.UNIONPAY -> "unionpay"
    CardProtocol.VISA -> "visa"
    CardProtocol.MASTERCARD -> "mastercard"
    CardProtocol.AMEX -> "amex"
    CardProtocol.EMRTD -> "document"
    else -> "neutral"
}
