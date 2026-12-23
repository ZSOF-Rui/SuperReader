package com.superreader.app.data

import android.content.Context
import com.superreader.app.model.ApduLogEntry
import com.superreader.app.model.CardApplication
import com.superreader.app.model.CardCategory
import com.superreader.app.model.CardField
import com.superreader.app.model.CardIdentity
import com.superreader.app.model.CardProtocol
import com.superreader.app.model.CardStatus
import com.superreader.app.model.CardVariant
import com.superreader.app.model.RawFile
import com.superreader.app.model.ReadReport
import com.superreader.app.model.TransactionDirection
import com.superreader.app.model.TransactionInfo
import com.superreader.app.model.TransactionMode
import com.superreader.app.model.WalletInfo
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Base64

data class SavedCard(
    val id: String,
    val name: String,
    val savedAt: Long,
    val report: ReadReport
)

class SavedCardStore(
    context: Context,
    private val clock: () -> Long = System::currentTimeMillis
) {
    private val file = File(context.filesDir, "saved_cards.json")

    fun load(): List<SavedCard> {
        if (!file.exists()) return emptyList()
        return runCatching {
            val root = JSONObject(file.readText(Charsets.UTF_8))
            val array = root.optJSONArray("entries") ?: return emptyList()
            buildList {
                for (index in 0 until array.length()) {
                    array.optJSONObject(index)?.let(::decodeEntry)?.let(::add)
                }
            }.sortedByDescending { it.savedAt }
        }.getOrDefault(emptyList())
    }

    fun save(report: ReadReport, name: String): List<SavedCard> {
        val now = clock()
        val entry = SavedCard(
            id = "saved-$now-${report.uid.takeLast(4)}",
            name = name.trim().ifBlank { defaultName(report) }.take(MAX_NAME),
            savedAt = now,
            report = report
        )
        val next = (listOf(entry) + load()).take(MAX_ENTRIES)
        write(next)
        return next
    }

    fun rename(id: String, name: String): List<SavedCard> {
        val trimmed = name.trim().take(MAX_NAME)
        if (trimmed.isBlank()) return load()
        val next = load().map { if (it.id == id) it.copy(name = trimmed) else it }
        write(next)
        return next
    }

    fun delete(id: String): List<SavedCard> {
        val next = load().filterNot { it.id == id }
        write(next)
        return next
    }

    private fun write(entries: List<SavedCard>) {
        runCatching {
            val array = JSONArray()
            entries.forEach { entry ->
                array.put(
                    JSONObject().apply {
                        put("id", entry.id)
                        put("name", entry.name)
                        put("savedAt", entry.savedAt)
                        put("report", ReportCodec.encode(entry.report))
                    }
                )
            }
            val root = JSONObject().put("version", 1).put("entries", array)
            val temp = File(file.parentFile, file.name + ".tmp")
            temp.writeText(root.toString(), Charsets.UTF_8)
            if (!temp.renameTo(file)) {
                file.writeText(root.toString(), Charsets.UTF_8)
                temp.delete()
            }
        }
    }

    private fun decodeEntry(json: JSONObject): SavedCard? {
        val id = json.optString("id")
        val name = json.optString("name")
        val savedAt = json.optLong("savedAt")
        val report = json.optJSONObject("report")?.let(ReportCodec::decode) ?: return null
        if (id.isBlank() || savedAt <= 0) return null
        return SavedCard(
            id = id,
            name = name.ifBlank { defaultName(report) },
            savedAt = savedAt,
            report = report
        )
    }

    companion object {
        private const val MAX_ENTRIES = 100
        private const val MAX_NAME = 40

        fun defaultName(report: ReadReport): String {
            val identity = report.identity
            val tail = identity.number?.filter { it.isDigit() }?.takeLast(4)
            return if (tail != null && tail.length == 4) {
                "${identity.title} · $tail"
            } else {
                identity.title
            }
        }
    }
}

private object ReportCodec {
    fun encode(report: ReadReport): JSONObject = JSONObject().apply {
        put("uid", report.uid)
        put("tech", report.tech)
        put("scannedAtEpochMs", report.scannedAtEpochMs)
        put("identity", encodeIdentity(report.identity))
        put("wallets", JSONArray().apply { report.wallets.forEach { put(encodeWallet(it)) } })
        put("transactions", JSONArray().apply { report.transactions.forEach { put(encodeTransaction(it)) } })
        put("applications", JSONArray().apply { report.applications.forEach { put(encodeApplication(it)) } })
        put("variants", JSONArray().apply { report.variants.forEach { put(encodeVariant(it)) } })
        put("rawFiles", JSONArray().apply { report.rawFiles.forEach { put(encodeRawFile(it)) } })
        put("logs", JSONArray().apply { report.logs.forEach { put(encodeLog(it)) } })
        put("warnings", JSONArray(report.warnings))
        put("partial", report.partial)
        put("demo", report.demo)
        put(
            "photo",
            report.photoJpeg?.let { Base64.getEncoder().encodeToString(it) } ?: JSONObject.NULL
        )
    }

    fun decode(json: JSONObject): ReadReport? {
        val identity = json.optJSONObject("identity")?.let(::decodeIdentity) ?: return null
        return ReadReport(
            uid = json.optString("uid"),
            tech = json.optString("tech"),
            scannedAtEpochMs = json.optLong("scannedAtEpochMs"),
            identity = identity,
            wallets = json.optJSONArray("wallets").objects().mapNotNull(::decodeWallet),
            transactions = json.optJSONArray("transactions").objects().mapNotNull(::decodeTransaction),
            applications = json.optJSONArray("applications").objects().mapNotNull(::decodeApplication),
            variants = json.optJSONArray("variants").objects().mapNotNull(::decodeVariant),
            rawFiles = json.optJSONArray("rawFiles").objects().mapNotNull(::decodeRawFile),
            logs = json.optJSONArray("logs").objects().mapNotNull(::decodeLog),
            warnings = json.optJSONArray("warnings").stringList(),
            partial = json.optBoolean("partial"),
            demo = json.optBoolean("demo"),
            photoJpeg = json.stringOrNull("photo")
                ?.let { runCatching { Base64.getDecoder().decode(it) }.getOrNull() }
        )
    }

    private fun encodeIdentity(identity: CardIdentity): JSONObject = JSONObject().apply {
        put("title", identity.title)
        putNullable("subtitle", identity.subtitle)
        put("category", identity.category.name)
        putNullable("number", identity.number)
        put("numberLabel", identity.numberLabel)
        put("numberSensitive", identity.numberSensitive)
        putNullable("issuer", identity.issuer)
        putNullable("city", identity.city)
        putNullable("province", identity.province)
        putNullable("validFrom", identity.validFrom)
        putNullable("validTo", identity.validTo)
        putNullable("cardType", identity.cardType)
        put("status", identity.status.name)
        put("protocols", JSONArray(identity.protocols.map { it.name }))
        putNullable("country", identity.country)
        putNullable("bin", identity.bin)
        putNullable("note", identity.note)
        put("fields", JSONArray().apply { identity.fields.forEach { put(encodeField(it)) } })
    }

    private fun decodeIdentity(json: JSONObject): CardIdentity? {
        val title = json.optString("title")
        if (title.isBlank()) return null
        return CardIdentity(
            title = title,
            subtitle = json.stringOrNull("subtitle"),
            category = runCatching { CardCategory.valueOf(json.optString("category")) }
                .getOrDefault(CardCategory.UNKNOWN),
            number = json.stringOrNull("number"),
            numberLabel = json.optString("numberLabel", "卡号"),
            numberSensitive = json.optBoolean("numberSensitive"),
            issuer = json.stringOrNull("issuer"),
            city = json.stringOrNull("city"),
            province = json.stringOrNull("province"),
            validFrom = json.stringOrNull("validFrom"),
            validTo = json.stringOrNull("validTo"),
            cardType = json.stringOrNull("cardType"),
            status = runCatching { CardStatus.valueOf(json.optString("status")) }
                .getOrDefault(CardStatus.UNKNOWN),
            protocols = json.optJSONArray("protocols").stringList()
                .mapNotNull { name -> runCatching { CardProtocol.valueOf(name) }.getOrNull() },
            country = json.stringOrNull("country"),
            bin = json.stringOrNull("bin"),
            note = json.stringOrNull("note"),
            fields = json.optJSONArray("fields").objects().mapNotNull(::decodeField)
        )
    }

    private fun encodeField(field: CardField): JSONObject = JSONObject().apply {
        put("label", field.label)
        put("value", field.value)
        put("mono", field.mono)
        put("sensitive", field.sensitive)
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

    private fun encodeWallet(wallet: WalletInfo): JSONObject = JSONObject().apply {
        put("label", wallet.label)
        put("balanceCents", wallet.balanceCents)
        put("currency", wallet.currency)
        put("protocol", wallet.protocol.name)
        putNullable("note", wallet.note)
        putNullable("source", wallet.source)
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

    private fun encodeApplication(application: CardApplication): JSONObject = JSONObject().apply {
        put("aid", application.aid)
        put("label", application.label)
        put("protocol", application.protocol.name)
        put("fields", JSONArray().apply { application.fields.forEach { put(encodeField(it)) } })
        putNullable("note", application.note)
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

    private fun encodeVariant(variant: CardVariant): JSONObject = JSONObject().apply {
        put("id", variant.id)
        put("protocol", variant.protocol.name)
        put("label", variant.label)
        put("identity", encodeIdentity(variant.identity))
        put("wallets", JSONArray().apply { variant.wallets.forEach { put(encodeWallet(it)) } })
        put("transactions", JSONArray().apply { variant.transactions.forEach { put(encodeTransaction(it)) } })
        putNullable("applicationAid", variant.applicationAid)
    }

    private fun decodeVariant(json: JSONObject): CardVariant? {
        val id = json.optString("id")
        val identity = json.optJSONObject("identity")?.let(::decodeIdentity) ?: return null
        if (id.isBlank()) return null
        return CardVariant(
            id = id,
            protocol = runCatching { CardProtocol.valueOf(json.optString("protocol")) }
                .getOrDefault(CardProtocol.UNKNOWN),
            label = json.optString("label"),
            identity = identity,
            wallets = json.optJSONArray("wallets").objects().mapNotNull(::decodeWallet),
            transactions = json.optJSONArray("transactions").objects().mapNotNull(::decodeTransaction),
            applicationAid = json.stringOrNull("applicationAid")
        )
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
        putNullable("rawHex", transaction.rawHex)
        putNullable("note", transaction.note)
        put("archived", transaction.archived)
        put("countDelta", transaction.countDelta ?: JSONObject.NULL)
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
            rawHex = json.stringOrNull("rawHex"),
            note = json.stringOrNull("note"),
            archived = json.optBoolean("archived"),
            countDelta = if (json.has("countDelta") && !json.isNull("countDelta")) json.optInt("countDelta") else null
        )
    }

    private fun encodeRawFile(raw: RawFile): JSONObject = JSONObject().apply {
        put("aid", raw.aid)
        put("protocol", raw.protocol.name)
        put("sfi", raw.sfi)
        put("record", raw.record)
        put("hex", raw.hex)
        putNullable("note", raw.note)
    }

    private fun decodeRawFile(json: JSONObject): RawFile? {
        val aid = json.optString("aid")
        if (aid.isBlank()) return null
        return RawFile(
            aid = aid,
            protocol = runCatching { CardProtocol.valueOf(json.optString("protocol")) }
                .getOrDefault(CardProtocol.UNKNOWN),
            sfi = json.optInt("sfi"),
            record = json.optInt("record"),
            hex = json.optString("hex"),
            note = json.stringOrNull("note")
        )
    }

    private fun encodeLog(log: ApduLogEntry): JSONObject = JSONObject().apply {
        put("command", log.command)
        put("response", log.response)
        putNullable("note", log.note)
        put("elapsedMs", log.elapsedMs)
    }

    private fun decodeLog(json: JSONObject): ApduLogEntry? {
        val command = json.optString("command")
        if (command.isBlank()) return null
        return ApduLogEntry(
            command = command,
            response = json.optString("response"),
            note = json.stringOrNull("note"),
            elapsedMs = json.optLong("elapsedMs")
        )
    }
}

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
