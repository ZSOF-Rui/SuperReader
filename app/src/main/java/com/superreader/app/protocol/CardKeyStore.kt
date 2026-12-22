package com.superreader.app.protocol

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * 本机导入的 MIFARE Classic 密钥。只用于读取用户自己的卡：公开密钥试不开的扇区，
 * 再用这里导入的密钥按 Key A / Key B 各试一次；不做字典爆破、不破解、不写卡。
 * 密钥值只留在本机应用目录，不写进诊断导出与读卡报告。
 */
object CardKeyStore {
    const val MAX_KEYS = 32
    const val KEY_BYTES = 6

    data class Entry(val label: String, val hex: String)

    private const val FILE_NAME = "card_keys.json"

    /** 允许 6 字节密钥的常见写法：A0A1A2A3A4A5、A0:A1:...、a0 a1 …、以及带标签的整行文本。 */
    fun normalize(text: String): String? {
        val compact = text.uppercase()
            .filter { it.isDigit() || it in 'A'..'F' }
        return compact.takeIf { it.length == KEY_BYTES * 2 }
    }

    /**
     * 解析一段文本，每行一把密钥：
     * - `A0A1A2A3A4A5`
     * - `A0A1A2A3A4A5 食堂扇区`
     * - `食堂扇区: A0A1A2A3A4A5`
     * - `# 注释`、`// 注释` 与空行忽略
     */
    fun parse(text: String): List<Entry> {
        val out = mutableListOf<Entry>()
        for (rawLine in text.lineSequence()) {
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("#") || line.startsWith("//")) continue
            val withoutComment = line.substringBefore("#").substringBefore("//").trim()
            if (withoutComment.isEmpty()) continue

            val parts = withoutComment.split(':', ' ', '\t', '=').filter { it.isNotBlank() }
            val hex = parts.firstNotNullOfOrNull { normalize(it) } ?: continue
            val label = parts.filter { normalize(it) == null }.joinToString(" ").take(24)
            if (out.none { it.hex == hex }) out += Entry(label.ifBlank { "导入密钥" }, hex)
        }
        return out
    }

    fun load(context: Context): List<Entry> = runCatching {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.exists()) return emptyList()
        val array = JSONArray(file.readText(Charsets.UTF_8))
        (0 until array.length()).mapNotNull { i ->
            val item = array.optJSONObject(i) ?: return@mapNotNull null
            val hex = normalize(item.optString("hex")) ?: return@mapNotNull null
            Entry(item.optString("label").ifBlank { "导入密钥" }, hex)
        }
    }.getOrDefault(emptyList())

    fun save(context: Context, entries: List<Entry>): Boolean = runCatching {
        val array = JSONArray()
        entries.take(MAX_KEYS).forEach { entry ->
            array.put(JSONObject().put("label", entry.label).put("hex", entry.hex))
        }
        File(context.filesDir, FILE_NAME).writeText(array.toString(), Charsets.UTF_8)
        true
    }.getOrDefault(false)

    fun add(context: Context, text: String): Int {
        val existing = load(context).toMutableList()
        var added = 0
        parse(text).forEach { entry ->
            if (existing.size >= MAX_KEYS) return@forEach
            if (existing.none { it.hex == entry.hex }) {
                existing += entry
                added++
            }
        }
        return if (added == 0 || !save(context, existing)) 0 else added
    }

    fun removeAt(context: Context, index: Int): Boolean {
        val entries = load(context).toMutableList()
        if (index < 0 || index >= entries.size) return false
        entries.removeAt(index)
        return save(context, entries)
    }

    fun clear(context: Context): Boolean {
        runCatching { File(context.filesDir, FILE_NAME).delete() }
        return !File(context.filesDir, FILE_NAME).exists()
    }

    /** 读卡时用：公开密钥在前，导入密钥在后，保证原有卡的识别顺序不变。 */
    fun keysFor(context: Context): List<PublicKeyLibrary.Key> = keys(load(context))

    fun keys(entries: List<Entry>): List<PublicKeyLibrary.Key> = entries.map { entry ->
        PublicKeyLibrary.Key(
            label = entry.label,
            hex = entry.hex,
            source = "本机导入（仅用于读取自己的卡）"
        )
    }
}
