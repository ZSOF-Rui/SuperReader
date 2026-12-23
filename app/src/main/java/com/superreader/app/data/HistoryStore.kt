package com.superreader.app.data

import android.content.Context
import com.superreader.app.model.CardApplication
import com.superreader.app.model.CardCategory
import com.superreader.app.model.CardField
import com.superreader.app.model.CardIdentity
import com.superreader.app.model.CardProtocol
import com.superreader.app.model.CardStatus
import com.superreader.app.model.TransactionDirection
import com.superreader.app.model.TransactionInfo
import com.superreader.app.model.TransactionMode
import com.superreader.app.model.WalletInfo
import com.superreader.app.protocol.Hex
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class HistoryEntry(
    val id: String,
    val scannedAt: Long,
    val title: String,
    val subtitle: String?,
    val category: String,
    val number: String?,
    val numberLabel: String,
    val issuer: String?,
    val city: String?,
    val province: String?,
    val validFrom: String?,
    val validTo: String?,
    val cardType: String?,
    val status: String,
    val protocols: List<String>,
    val country: String?,
    val note: String?,
    val fields: List<CardField>,
    val wallets: List<WalletInfo>,
    val applications: List<CardApplication>,
    val transactions: List<TransactionInfo>,
    val warnings: List<String>,
    val uid: String,
    val tech: String,
    val partial: Boolean
) {
    val balanceCents: Long? get() = wallets.firstOrNull()?.balanceCents

    fun identity(): CardIdentity = CardIdentity(
        title = title,
        subtitle = subtitle,
        category = runCatching { CardCategory.valueOf(category) }.getOrDefault(CardCategory.UNKNOWN),
        number = number,
        numberLabel = numberLabel,
        numberSensitive = false,
        issuer = issuer,
        city = city,
        province = province,
        validFrom = validFrom,
        validTo = validTo,
        cardType = cardType,
        status = runCatching { CardStatus.valueOf(status) }.getOrDefault(CardStatus.UNKNOWN),
        protocols = protocols.mapNotNull { name -> runCatching { CardProtocol.valueOf(name) }.getOrNull() },
        country = country,
        note = note,
        fields = fields
    )

    fun report(): com.superreader.app.model.ReadReport = com.superreader.app.model.ReadReport(
        uid = uid,
        tech = tech,
        scannedAtEpochMs = scannedAt,
        identity = identity(),
        wallets = wallets,
        transactions = transactions,
        applications = applications,
        rawFiles = emptyList(),
        logs = emptyList(),
        warnings = warnings,
        partial = partial,
        demo = false
    )

    fun protocolsDisplay(): String = protocols.mapNotNull {
        runCatching { CardProtocol.valueOf(it).display }.getOrNull()
    }.joinToString(" · ")

    fun timeLabel(): String = Hex.prettyDateTime(scannedAt).orEmpty()

    companion object {
        fun from(report: com.superreader.app.model.ReadReport): HistoryEntry {
            val identity = report.identity
            return HistoryEntry(
                id = "${report.scannedAtEpochMs}-${report.uid.takeLast(6)}",
                scannedAt = report.scannedAtEpochMs,
                title = identity.title,
                subtitle = identity.subtitle,
                category = identity.category.name,
                number = identity.number?.let(Hex::maskNumber),
                numberLabel = identity.numberLabel,
                issuer = identity.issuer,
                city = identity.city,
                province = identity.province,
                validFrom = identity.validFrom,
                validTo = identity.validTo,
                cardType = identity.cardType,
                status = identity.status.name,
                protocols = identity.protocols.map { it.name },
                country = identity.country,
                note = identity.note,
                fields = sanitizeFields(identity.fields),
                wallets = report.wallets,
                applications = report.applications.map { it.copy(fields = sanitizeFields(it.fields)) },
                transactions = report.transactions.map { it.copy(rawHex = null) },
                warnings = report.warnings,
                uid = report.uid,
                tech = report.tech,
                partial = report.partial
            )
        }
    }
}

class HistoryStore(context: Context) {
    private val file = File(context.filesDir, "read_history.json")

    fun load(): List<HistoryEntry> {
        if (!file.exists()) return emptyList()
        return runCatching {
            val root = JSONObject(file.readText(Charsets.UTF_8))
            val array = root.optJSONArray("entries") ?: return emptyList()
            buildList {
                for (index in 0 until array.length()) {
                    array.optJSONObject(index)?.let { decodeEntry(it) }?.let(::add)
                }
            }.sortedByDescending { it.scannedAt }
        }.getOrDefault(emptyList())
    }

    fun add(report: com.superreader.app.model.ReadReport): List<HistoryEntry> {
        val entry = HistoryEntry.from(report)
        val next = (listOf(entry) + load().filterNot { it.id == entry.id }).take(MAX_ENTRIES)
        write(next)
        return next
    }

    fun delete(id: String): List<HistoryEntry> {
        val next = load().filterNot { it.id == id }
        write(next)
        return next
    }

    fun clear(): List<HistoryEntry> {
        write(emptyList())
        return emptyList()
    }

    private fun write(entries: List<HistoryEntry>) {
        runCatching {
            val array = JSONArray()
            entries.forEach { array.put(encodeEntry(it)) }
            val root = JSONObject().put("version", 1).put("entries", array)
            val temp = File(file.parentFile, file.name + ".tmp")
            temp.writeText(root.toString(), Charsets.UTF_8)
            if (!temp.renameTo(file)) {
                file.writeText(root.toString(), Charsets.UTF_8)
                temp.delete()
            }
        }
    }

    private fun encodeEntry(entry: HistoryEntry): JSONObject = JSONObject().apply {
        put("id", entry.id)
        put("scannedAt", entry.scannedAt)
        put("title", entry.title)
        putNullable("subtitle", entry.subtitle)
        put("category", entry.category)
        putNullable("number", entry.number)
        put("numberLabel", entry.numberLabel)
        putNullable("issuer", entry.issuer)
        putNullable("city", entry.city)
        putNullable("province", entry.province)
        putNullable("validFrom", entry.validFrom)
        putNullable("validTo", entry.validTo)
        putNullable("cardType", entry.cardType)
        put("status", entry.status)
        put("protocols", JSONArray(entry.protocols))
        putNullable("country", entry.country)
        putNullable("note", entry.note)
        put("fields", JSONArray().apply { entry.fields.forEach { put(encodeField(it)) } })
        put("wallets", JSONArray().apply { entry.wallets.forEach { put(encodeWallet(it)) } })
        put("applications", JSONArray().apply { entry.applications.forEach { put(encodeApplication(it)) } })
        put("transactions", JSONArray().apply { entry.transactions.forEach { put(encodeTransaction(it)) } })
        put("warnings", JSONArray(entry.warnings))
        put("uid", entry.uid)
        put("tech", entry.tech)
        put("partial", entry.partial)
    }

    private fun encodeField(field: CardField): JSONObject = JSONObject().apply {
        put("label", field.label)
        put("value", field.value)
        put("mono", field.mono)
        put("sensitive", field.sensitive)
    }

    private fun encodeWallet(wallet: WalletInfo): JSONObject = JSONObject().apply {
        put("label", wallet.label)
        put("balanceCents", wallet.balanceCents)
        put("currency", wallet.currency)
        put("protocol", wallet.protocol.name)
        putNullable("note", wallet.note)
        putNullable("source", wallet.source)
    }

    private fun encodeApplication(application: CardApplication): JSONObject = JSONObject().apply {
        put("aid", application.aid)
        put("label", application.label)
        put("protocol", application.protocol.name)
        put("fields", JSONArray().apply { application.fields.forEach { put(encodeField(it)) } })
        putNullable("note", application.note)
    }

    private fun encodeTransaction(transaction: TransactionInfo): JSONObject = JSONObject().apply {
        put("id", transaction.id)
        put("date", transaction.date)
        put("time", transaction.time)
        put("epochMillis", transaction.epochMillis ?: JSONObject.NULL)
        put("amountCents", transaction.amountCents)
        put("currency", transaction.currency)
        put("direction", transaction.direction.name)
        put("mode", transaction.mode.name)
        put("title", transaction.title)
        putNullable("subtitle", transaction.subtitle)
        putNullable("city", transaction.city)
        putNullable("line", transaction.line)
        putNullable("station", transaction.station)
        putNullable("terminal", transaction.terminal)
        put("balanceAfterCents", transaction.balanceAfterCents ?: JSONObject.NULL)
        put("protocol", transaction.protocol.name)
        putNullable("note", transaction.note)
        put("archived", transaction.archived)
        put("countDelta", transaction.countDelta ?: JSONObject.NULL)
    }

    private fun decodeEntry(json: JSONObject): HistoryEntry? {
        val title = json.optString("title")
        val scannedAt = json.optLong("scannedAt")
        if (title.isBlank() || scannedAt <= 0) return null
        return HistoryEntry(
            id = json.optString("id", scannedAt.toString()),
            scannedAt = scannedAt,
            title = title,
            subtitle = json.stringOrNull("subtitle"),
            category = json.optString("category", CardCategory.UNKNOWN.name),
            number = json.stringOrNull("number"),
            numberLabel = json.optString("numberLabel", "卡号"),
            issuer = json.stringOrNull("issuer"),
            city = json.stringOrNull("city"),
            province = json.stringOrNull("province"),
            validFrom = json.stringOrNull("validFrom"),
            validTo = json.stringOrNull("validTo"),
            cardType = json.stringOrNull("cardType"),
            status = json.optString("status", CardStatus.UNKNOWN.name),
            protocols = json.optJSONArray("protocols").stringList(),
            country = json.stringOrNull("country"),
            note = json.stringOrNull("note"),
            fields = json.optJSONArray("fields").objects().mapNotNull(::decodeField),
            wallets = json.optJSONArray("wallets").objects().mapNotNull(::decodeWallet),
            applications = json.optJSONArray("applications").objects().mapNotNull(::decodeApplication),
            transactions = json.optJSONArray("transactions").objects().mapNotNull(::decodeTransaction),
            warnings = json.optJSONArray("warnings").stringList(),
            uid = json.optString("uid"),
            tech = json.optString("tech"),
            partial = json.optBoolean("partial")
        )
    }

    private fun decodeField(json: JSONObject): CardField? {
        val label = json.optString("label")
        if (label.isBlank()) return null
        return CardField(
            label = label,
            value = json.optString("value"),
            mono = json.optBoolean("mono"),
            sensitive = json.optBoolean("sensitive")
        )
    }

    private fun decodeWallet(json: JSONObject): WalletInfo? {
        val label = json.optString("label")
        if (label.isBlank()) return null
        return WalletInfo(
            label = label,
            balanceCents = json.optLong("balanceCents"),
            currency = json.optString("currency", "CNY"),
            protocol = runCatching { CardProtocol.valueOf(json.optString("protocol")) }
                .getOrDefault(CardProtocol.UNKNOWN),
            note = json.stringOrNull("note"),
            source = json.stringOrNull("source")
        )
    }

    private fun decodeApplication(json: JSONObject): CardApplication? {
        val aid = json.optString("aid")
        if (aid.isBlank()) return null
        return CardApplication(
            aid = aid,
            label = json.optString("label", aid),
            protocol = runCatching { CardProtocol.valueOf(json.optString("protocol")) }
                .getOrDefault(CardProtocol.UNKNOWN),
            fields = json.optJSONArray("fields").objects().mapNotNull(::decodeField),
            note = json.stringOrNull("note")
        )
    }

    private fun decodeTransaction(json: JSONObject): TransactionInfo? {
        val title = json.optString("title")
        if (title.isBlank()) return null
        return TransactionInfo(
            id = json.optString("id", title),
            date = json.optString("date"),
            time = json.optString("time"),
            epochMillis = json.longOrNull("epochMillis"),
            amountCents = json.optLong("amountCents"),
            currency = json.optString("currency", "CNY"),
            direction = runCatching { TransactionDirection.valueOf(json.optString("direction")) }
                .getOrDefault(TransactionDirection.OTHER),
            mode = runCatching { TransactionMode.valueOf(json.optString("mode")) }
                .getOrDefault(TransactionMode.OTHER),
            title = title,
            subtitle = json.stringOrNull("subtitle"),
            city = json.stringOrNull("city"),
            line = json.stringOrNull("line"),
            station = json.stringOrNull("station"),
            terminal = json.stringOrNull("terminal"),
            balanceAfterCents = json.longOrNull("balanceAfterCents"),
            protocol = runCatching { CardProtocol.valueOf(json.optString("protocol")) }
                .getOrDefault(CardProtocol.UNKNOWN),
            note = json.stringOrNull("note"),
            archived = json.optBoolean("archived"),
            rawHex = null,
            countDelta = if (json.has("countDelta") && !json.isNull("countDelta")) json.optInt("countDelta") else null
        )
    }

    companion object {
        private const val MAX_ENTRIES = 30
    }
}

private fun sanitizeFields(fields: List<CardField>): List<CardField> =
    fields.filterNot { it.label.contains("卡号") || it.label == "应用序列号" }

private fun JSONObject.putNullable(key: String, value: String?) {
    put(key, value ?: JSONObject.NULL)
}

private fun JSONObject.stringOrNull(key: String): String? =
    if (isNull(key)) null else optString(key).takeIf { it.isNotBlank() }

private fun JSONObject.longOrNull(key: String): Long? =
    if (isNull(key)) null else optLong(key)

private fun JSONArray?.stringList(): List<String> {
    if (this == null) return emptyList()
    return buildList {
        for (index in 0 until length()) {
            optString(index).takeIf { it.isNotBlank() }?.let(::add)
        }
    }
}

private fun JSONArray?.objects(): List<JSONObject> {
    if (this == null) return emptyList()
    return buildList {
        for (index in 0 until length()) {
            optJSONObject(index)?.let(::add)
        }
    }
}
