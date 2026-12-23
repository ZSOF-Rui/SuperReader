package com.superreader.app.data

import android.content.Context
import com.superreader.app.model.CardCategory
import com.superreader.app.model.CardProtocol
import com.superreader.app.model.CardVariant
import com.superreader.app.model.ReadReport
import com.superreader.app.model.TransactionDirection
import com.superreader.app.model.TransactionFlag
import com.superreader.app.model.TransactionInfo
import com.superreader.app.model.TransactionMode
import com.superreader.app.model.mergeTrips
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * 按卡片 UID 累积每次读到的交易。卡内通常只保留最近 30 条，账本把历次读卡
 * 见到的记录合并去重后留在本机，并单独保存用户备注。备注只按交易指纹关联，
 * 不写入卡片。
 */
class TransactionLedgerStore(
    private val file: File,
    private val clock: () -> Long = System::currentTimeMillis
) {
    constructor(context: Context, clock: () -> Long = System::currentTimeMillis) :
        this(File(context.filesDir, FILE_NAME), clock)

    fun keyFor(report: ReadReport): String {
        val uid = report.uid.trim()
        if (uid.isNotBlank()) return "uid:$uid"
        val number = report.identity.number?.filter { it.isDigit() }?.takeLast(6).orEmpty()
        return "card:${report.identity.title}|$number"
    }

    fun cardCount(): Int = load().cards.keys.count { !it.contains(VARIANT_MARK) }

    fun mergeReport(report: ReadReport): ReadReport {
        if (report.demo ||
            report.identity.category == CardCategory.DOCUMENT ||
            report.identity.category == CardCategory.SOURCE
        ) {
            return report
        }
        val baseKey = keyFor(report)
        val snapshot = load()
        val notes = snapshot.notes
        val now = clock()
        val mergedTop = merge(snapshot.cards[baseKey]?.transactions.orEmpty(), report.transactions, notes, baseKey)
        val mergedVariants = report.variants.map { variant ->
            val variantKey = variantKey(baseKey, variant)
            variant.copy(
                transactions = merge(
                    snapshot.cards[variantKey]?.transactions.orEmpty(),
                    variant.transactions,
                    notes,
                    baseKey
                )
            )
        }
        val cards = snapshot.cards.toMutableMap()
        val title = report.identity.title
        cards[baseKey] = LedgerCard(baseKey, report.uid, title, now, mergedTop)
        report.variants.forEachIndexed { index, variant ->
            val variantKey = variantKey(baseKey, variant)
            cards[variantKey] = LedgerCard(
                variantKey,
                report.uid,
                "${title} · ${variant.label}",
                now,
                mergedVariants[index].transactions
            )
        }
        write(cards, notes)
        return report.copy(transactions = mergedTop, variants = mergedVariants)
    }

    fun overlayReport(report: ReadReport, includeArchive: Boolean = true): ReadReport =
        overlay(report, load(), includeArchive)

    fun overlayReports(reports: List<ReadReport>): List<ReadReport> {
        val snapshot = load()
        return reports.map { overlay(it, snapshot, includeArchive = true) }
    }

    private fun overlay(report: ReadReport, snapshot: Snapshot, includeArchive: Boolean): ReadReport {
        if (report.demo ||
            report.identity.category == CardCategory.DOCUMENT ||
            report.identity.category == CardCategory.SOURCE
        ) {
            return report
        }
        val baseKey = keyFor(report)
        val notes = snapshot.notes
        val top = if (includeArchive) {
            merge(snapshot.cards[baseKey]?.transactions.orEmpty(), report.transactions, notes, baseKey)
        } else {
            mergeTrips(applyNotes(report.transactions, notes, baseKey))
        }
        val variants = report.variants.map { variant ->
            val transactions = if (includeArchive) {
                merge(
                    snapshot.cards[variantKey(baseKey, variant)]?.transactions.orEmpty(),
                    variant.transactions,
                    notes,
                    baseKey
                )
            } else {
                mergeTrips(applyNotes(variant.transactions, notes, baseKey))
            }
            variant.copy(transactions = transactions)
        }
        return report.copy(transactions = top, variants = variants)
    }

    fun setNote(report: ReadReport, fingerprint: String, note: String?): ReadReport {
        if (report.demo ||
            report.identity.category == CardCategory.DOCUMENT ||
            report.identity.category == CardCategory.SOURCE
        ) {
            return report
        }
        val baseKey = keyFor(report)
        val snapshot = load()
        val notes = snapshot.notes.toMutableMap()
        val noteKey = noteKey(baseKey, fingerprint)
        if (note.isNullOrBlank()) {
            notes.remove(noteKey)
        } else {
            notes[noteKey] = note.trim().take(MAX_NOTE_LENGTH)
        }
        write(snapshot.cards, notes)
        val cleaned = report.copy(
            transactions = report.transactions.map { transaction ->
                if (transaction.fingerprint() == fingerprint) transaction.copy(note = null) else transaction
            },
            variants = report.variants.map { variant ->
                variant.copy(
                    transactions = variant.transactions.map { transaction ->
                        if (transaction.fingerprint() == fingerprint) {
                            transaction.copy(note = null)
                        } else {
                            transaction
                        }
                    }
                )
            }
        )
        return overlayReport(cleaned)
    }

    fun clear() {
        runCatching { file.delete() }
    }

    private fun merge(
        old: List<TransactionInfo>,
        fresh: List<TransactionInfo>,
        notes: Map<String, String>,
        baseKey: String
    ): List<TransactionInfo> {
        // 账本叠加过的报告里，archived 记录来自本机留存，不能当成本次新读。
        val incoming = fresh.filterNot { it.archived }
        val retained = fresh.filter { it.archived }
        val oldByFingerprint = old.associateBy { it.fingerprint() }
        val retainedByFingerprint = retained.associateBy { it.fingerprint() }
        val incomingFingerprints = incoming.mapTo(HashSet()) { it.fingerprint() }
        val archivedByFingerprint = LinkedHashMap<String, TransactionInfo>()
        old.forEach { archivedByFingerprint[it.fingerprint()] = it }
        retained.forEach { archivedByFingerprint[it.fingerprint()] = it }
        val merged = buildList {
            incoming.forEach { transaction ->
                val fingerprint = transaction.fingerprint()
                add(
                    transaction.copy(
                        note = notes[noteKey(baseKey, fingerprint)]
                            ?: transaction.note
                            ?: oldByFingerprint[fingerprint]?.note
                            ?: retainedByFingerprint[fingerprint]?.note,
                        archived = false
                    )
                )
            }
            archivedByFingerprint.forEach { (fingerprint, transaction) ->
                if (fingerprint !in incomingFingerprints) {
                    add(
                        transaction.copy(
                            note = notes[noteKey(baseKey, fingerprint)] ?: transaction.note,
                            archived = true
                        )
                    )
                }
            }
        }
        return mergeTrips(merged).take(MAX_TRANSACTIONS)
    }

    private fun applyNotes(
        transactions: List<TransactionInfo>,
        notes: Map<String, String>,
        baseKey: String
    ): List<TransactionInfo> = transactions.map { transaction ->
        transaction.copy(note = notes[noteKey(baseKey, transaction.fingerprint())] ?: transaction.note)
    }

    private fun load(): Snapshot {
        if (!file.exists()) return Snapshot(emptyMap(), emptyMap())
        return runCatching {
            val root = JSONObject(file.readText(Charsets.UTF_8))
            val cards = buildMap {
                val array = root.optJSONArray("cards") ?: JSONArray()
                for (index in 0 until array.length()) {
                    val json = array.optJSONObject(index) ?: continue
                    val key = json.optString("key")
                    if (key.isBlank()) continue
                    put(
                        key,
                        LedgerCard(
                            key = key,
                            uid = json.optString("uid"),
                            title = json.optString("title"),
                            updatedAt = json.optLong("updatedAt"),
                            transactions = json.optJSONArray("transactions")
                                .objects()
                                .mapNotNull(::decodeTransaction)
                        )
                    )
                }
            }
            val notes = buildMap {
                val json = root.optJSONObject("notes") ?: JSONObject()
                json.keys().forEach { key ->
                    json.optString(key).takeIf { it.isNotBlank() }?.let { put(key, it) }
                }
            }
            Snapshot(cards, notes)
        }.getOrDefault(Snapshot(emptyMap(), emptyMap()))
    }

    private fun write(cards: Map<String, LedgerCard>, notes: Map<String, String>) {
        runCatching {
            val pruned = cards.values
                .sortedByDescending { it.updatedAt }
                .take(MAX_CARDS)
            val cardArray = JSONArray()
            pruned.forEach { card ->
                cardArray.put(
                    JSONObject().apply {
                        put("key", card.key)
                        put("uid", card.uid)
                        put("title", card.title)
                        put("updatedAt", card.updatedAt)
                        put("transactions", JSONArray().apply {
                            card.transactions.forEach { put(encodeTransaction(it)) }
                        })
                    }
                )
            }
            val noteObject = JSONObject()
            notes.forEach { (key, note) -> noteObject.put(key, note) }
            val root = JSONObject()
                .put("version", 1)
                .put("cards", cardArray)
                .put("notes", noteObject)
            val temp = File(file.parentFile, file.name + ".tmp")
            temp.writeText(root.toString(), Charsets.UTF_8)
            if (!temp.renameTo(file)) {
                file.writeText(root.toString(), Charsets.UTF_8)
                temp.delete()
            }
        }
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
        put("flags", JSONArray(transaction.flags.map { it.name }))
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
            flags = json.optJSONArray("flags").stringList()
                .mapNotNull { name -> runCatching { TransactionFlag.valueOf(name) }.getOrNull() },
            countDelta = if (json.has("countDelta") && !json.isNull("countDelta")) json.optInt("countDelta") else null
        )
    }

    private data class Snapshot(
        val cards: Map<String, LedgerCard>,
        val notes: Map<String, String>
    )

    private data class LedgerCard(
        val key: String,
        val uid: String,
        val title: String,
        val updatedAt: Long,
        val transactions: List<TransactionInfo>
    )

    companion object {
        private const val FILE_NAME = "transaction_ledger.json"
        private const val MAX_TRANSACTIONS = 400
        private const val MAX_CARDS = 200
        private const val MAX_NOTE_LENGTH = 120
        private const val VARIANT_MARK = "#v:"

        private fun variantKey(baseKey: String, variant: CardVariant): String =
            "$baseKey$VARIANT_MARK${variant.id}"

        private fun noteKey(baseKey: String, fingerprint: String): String =
            "$baseKey|$fingerprint"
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
