package com.superreader.app.data

import android.content.Context
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader

class TransitDatabase private constructor(
    private val tuCities: Map<String, City>,
    private val cuCities: Map<String, City>,
    private val cardNames: Map<String, String>,
    private val stationsByCity: Map<String, List<Station>>,
    private val codeRules: Map<String, List<CodeRule>> = emptyMap()
) {
    data class City(
        val code: String,
        val province: String,
        val name: String,
        val nameEn: String? = null
    )

    data class Station(
        val standard: String,
        val cityCode: String,
        val city: String,
        val type: String,
        val code: String,
        val line: String,
        val station: String
    )

    /**
     * 读卡识途每个城市单独写了识别方式，多数城市就是「1E 文件，线路和站点」整串查表，
     * 少数城市把线路和站点写在编码字段的固定几位上（福州/贵阳「3-4位+7-8位」、
     * 青岛/西安「终端号9-12位」、常州「终端号5-8位」），这种取法对别的城市只会造成误认，
     * 所以按城市代码生效。
     */
    data class CodeRule(
        val source: String,
        val start1: Int,
        val end1: Int,
        val start2: Int?,
        val end2: Int?
    )

    fun city(protocolCode: String, code: String?): City? {
        if (code.isNullOrBlank()) return null
        val normalized = normalizeCode(code)
        // 交通联合 0x17 城市码存在同城别名（如天津 1121、南京 3018），
        // 不能直接拿别名去查只按标准城市码建立的目录。
        val key = if (protocolCode == "TU") TU_CITY_ALIASES[normalized] ?: normalized else normalized
        return if (protocolCode == "CU") cuCities[key] ?: tuCities[key] else tuCities[key] ?: cuCities[key]
    }

    fun cityName(protocolCode: String, code: String?): String? = city(protocolCode, code)?.name

    fun provinceName(protocolCode: String, code: String?): String? = city(protocolCode, code)?.province

    fun isKnownCity(protocolCode: String, code: String?): Boolean = city(protocolCode, code) != null

    /** 该城市在线路站点库里是否有数据；没有时界面上要能说清是库未覆盖，而不是没读到。 */
    fun hasStations(protocolCode: String, code: String?): Boolean {
        if (code.isNullOrBlank()) return false
        return stationsByCity["$protocolCode|${normalizeCode(code)}"]?.isNotEmpty() == true ||
            stationsByCity[otherStandard(protocolCode) + "|" + normalizeCode(code)]?.isNotEmpty() == true
    }

    fun stationCityCount(): Int = stationsByCity.keys.map { it.substringAfter('|') }.distinct().size

    fun cardName(cardNumber: String?): String? {
        val digits = cardNumber?.filter { it.isDigit() } ?: return null
        if (digits.length < 6) return null
        for (length in minOf(8, digits.length) downTo 6) {
            cardNames[digits.take(length)]?.let { return it }
        }
        return null
    }

    /**
     * 读卡识途/交通联合公开号段中带县级市的发卡地补充。县级市没有单独的
     * 标准城市码，不能用地级市表硬套，只在 IIN 明确命中时作为发卡地显示。
     */
    fun issuerPlace(cardNumber: String?): City? {
        val digits = cardNumber?.filter { it.isDigit() } ?: return null
        if (digits.length < 8) return null
        return ISSUER_PLACES[digits.take(8)]
    }

    /**
     * 实验室用来解释“为什么没认出线路/站点”：把最终候选、取位规则、表覆盖情况和命中行
     * 一起交出来。正常读卡仍走 [resolveStation]，两者共用同一套判定，避免报告与界面不一致。
     */
    data class Lookup(
        val standard: String,
        val cityCode: String?,
        val cityName: String?,
        val tableStandard: String?,
        val tableRows: Int,
        val rules: List<CodeRule>,
        val candidates: List<String>,
        val ruleCandidates: List<String>,
        val matched: Station?
    ) {
        val hasTable: Boolean get() = tableRows > 0
        val hasRule: Boolean get() = rules.isNotEmpty()
    }

    fun lookup(
        standard: String,
        cityCode: String?,
        rawCandidates: List<String>,
        preferredTypes: Set<String> = emptySet(),
        codeField: String? = null,
        terminal: String? = null
    ): Lookup {
        val cityKey = cityCode?.takeIf { it.isNotBlank() }?.let(::normalizeCode)
        // 同一城市的站点表可能只存在于 TU 或 CU 口径下（上海、杭州等两边都有），
        // 因此按城市代码找表时两个标准都要看，否则卡里读到 2900 却只有 2000 的表就全空。
        val direct = cityKey?.let { stationsByCity["$standard|$it"] }
        val fallback = cityKey?.let { stationsByCity["${otherStandard(standard)}|$it"] }
        val rows = direct ?: fallback
        val tableStandard = when {
            direct != null -> standard
            fallback != null -> otherStandard(standard)
            else -> null
        }
        val rules = cityKey?.let { codeRules[it] }.orEmpty()
        val fromRules = rules.flatMap { ruleCandidates(it, codeField, terminal) }
        // 杭州之类的表把城市代码写进编码前缀（310001028402），卡里只给后半段，
        // 所以再补一份加了城市码的整串；整串仍然只允许完整相等。
        val candidates = rawCandidates
            .filter { it.isNotBlank() }
            .flatMap { candidateForms(it) + listOfNotNull(cityKey?.plus(it)) }
            .plus(fromRules)
            .distinct()
        // 只有城市自己声明了取位规则时，才允许那种两位的线路级编码参与匹配；
        // 深圳一类的两位运营商码没有取位说明，放开就等于让任意终端号后两位去撞线路。
        val minCodeLength = if (rules.isEmpty()) 3 else 2

        var best: Station? = null
        var bestScore = 0L
        for (row in rows.orEmpty()) {
            if (row.code.length < minCodeLength) continue
            // 只认整条编码命中。卡里的终端机号和编码字段各城市长度、进制都不统一，
            // 允许子串匹配就等于拿终端号里任意一段去撞线路号：北京行级编码 1000
            // 既是城市码又是 16 号线，任何以 1000 开头的候选都会被说成北京地铁。
            val matched = candidates.any { it.equals(row.code, ignoreCase = true) }
            if (!matched) continue
            val typeBonus = when {
                preferredTypes.isEmpty() -> 0
                row.type in preferredTypes -> 40
                else -> 0
            }
            val score = typeBonus.toLong() +
                (if (row.station.isNotBlank()) 100_000L else 0L) +
                (if (row.line.isNotBlank()) 10_000L else 0L) +
                row.code.length
            if (score > bestScore) {
                best = row
                bestScore = score
            }
        }
        return Lookup(
            standard = standard,
            cityCode = cityKey,
            cityName = city(standard, cityKey)?.name,
            tableStandard = tableStandard,
            tableRows = rows?.size ?: 0,
            rules = rules,
            candidates = candidates,
            ruleCandidates = fromRules,
            matched = best
        )
    }

    fun resolveStation(
        standard: String,
        cityCode: String?,
        rawCandidates: List<String>,
        preferredTypes: Set<String> = emptySet(),
        codeField: String? = null,
        terminal: String? = null
    ): Station? = lookup(standard, cityCode, rawCandidates, preferredTypes, codeField, terminal).matched

    private fun otherStandard(standard: String): String = if (standard == "TU") "CU" else "TU"

    /**
     * 卡里给出的编码可能是 16 进制，也可能是同一段字节的 10 进制写法（读卡识途的分城市
     * 说明里两种都有），库里则按发卡方习惯只存其中一种，所以两种形式都要试。
     */
    private fun candidateForms(raw: String): List<String> {
        val out = linkedSetOf(raw)
        val hex = raw.filter { it.isDigit() || it.uppercaseChar() in 'A'..'F' }
        if (hex.length < 4 || hex.length != raw.length) return out.toList()
        for (length in listOf(4, 6, 8)) {
            if (hex.length < length) continue
            val part = hex.take(length)
            out += part
            val decimal = part.toLongOrNull(16)?.toString() ?: continue
            out += decimal
            out += decimal.padStart(length, '0')
        }
        return out.toList()
    }

    /** 按识别方式里写的位数（从 1 开始，含两端）取一段；字段不够长就放弃这条规则。 */
    private fun positionSlice(field: String?, start: Int, end: Int): String? {
        if (field.isNullOrBlank() || start < 1 || end < start) return null
        if (field.length < end) return null
        return field.substring(start - 1, end)
    }

    private fun ruleCandidates(rule: CodeRule, codeField: String?, terminal: String?): List<String> {
        val field = if (rule.source == "terminal") terminal else codeField
        val first = positionSlice(field, rule.start1, rule.end1) ?: return emptyList()
        val second = rule.start2?.let { positionSlice(field, it, rule.end2 ?: return@let null) }
        return if (second == null) listOf(first) else listOf(first, first + second)
    }

    fun stationByCode(standard: String, cityCode: String, code: String): Station? {
        val rows = stationsByCity["$standard|${normalizeCode(cityCode)}"] ?: return null
        return rows.firstOrNull { it.code.equals(code, ignoreCase = true) }
    }

    companion object {
        private val TU_CITY_ALIASES = mapOf(
            "1121" to "1100", // 天津
            "3018" to "3010", // 南京
            "0755" to "5850", // 珠海
            "7835" to "5850", // 珠海
            "3000" to "4610", // 济宁
            "5180" to "5840", // 深圳
            "9101" to "0344", // 香港
            "9102" to "0446"  // 澳门
        )

        private val ISSUER_PLACES = mapOf(
            "31049102" to City("1100", "天津", "天津"),
            "31048937" to City("", "吉林省", "镇赉县"),
            "31048938" to City("", "吉林省", "通榆县"),
            "31048947" to City("", "吉林省", "扶余市"),
            "31048948" to City("", "吉林省", "长岭县")
        )

        @Volatile
        private var instance: TransitDatabase? = null

        fun get(context: Context): TransitDatabase =
            instance ?: synchronized(this) {
                instance ?: load(context.applicationContext.assets::open).also { instance = it }
            }

        fun load(open: (String) -> InputStream): TransitDatabase {
            val tuCities = readCities(open("data/cities_tu.csv"), withEnglish = true)
            val cuCities = readCities(open("data/cities_cu.csv"), withEnglish = false)
            val names = readCardNames(open("data/card_names.csv"))
            val stations = readStations(open("data/transit_map.csv"))
            val rules = readCodeRules(open("data/transit_code_rules.csv"))
            return TransitDatabase(tuCities, cuCities, names, stations, rules)
        }

        fun from(
            tuCities: Map<String, City>,
            cuCities: Map<String, City>,
            cardNames: Map<String, String>,
            stations: List<Station>
        ): TransitDatabase {
            val grouped = stations.groupBy { "${it.standard}|${normalizeCode(it.cityCode)}" }
            return TransitDatabase(tuCities, cuCities, cardNames, grouped)
        }

        private fun normalizeCode(code: String): String =
            code.trim().uppercase().padStart(4, '0')

        private fun readCities(stream: InputStream, withEnglish: Boolean): Map<String, City> {
            val out = linkedMapOf<String, City>()
            readCsv(stream) { row ->
                if (row.size >= 3 && row[0].isNotBlank()) {
                    val code = normalizeCode(row[0])
                    out[code] = if (withEnglish) {
                        City(code, row[1], row.getOrElse(3) { row[2] }, row.getOrNull(2))
                    } else {
                        City(code, row[1], row[2])
                    }
                }
            }
            return out
        }

        private fun readCardNames(stream: InputStream): Map<String, String> {
            val out = hashMapOf<String, String>()
            readCsv(stream) { row ->
                if (row.size >= 3 && row[0].isNotBlank() && row[2].isNotBlank()) {
                    out[row[0].trim().uppercase()] = row[2].trim()
                }
            }
            return out
        }

        private fun readStations(stream: InputStream): Map<String, List<Station>> {
            val out = hashMapOf<String, MutableList<Station>>()
            val seen = hashSetOf<String>()
            readCsv(stream) { row ->
                if (row.size >= 7) {
                    val standard = row[0].trim().uppercase()
                    val cityCode = normalizeCode(row[1])
                    val code = row[4].trim()
                    if (standard.isNotBlank() && code.isNotBlank()) {
                        val key = "$standard|$cityCode|$code|${row[6]}"
                        if (seen.add(key)) {
                            out.getOrPut("$standard|$cityCode") { mutableListOf() }
                                .add(Station(standard, cityCode, row[2], row[3], code, row[5], row[6]))
                        }
                    }
                }
            }
            return out
        }

        private fun readCodeRules(stream: InputStream): Map<String, List<CodeRule>> {
            val out = hashMapOf<String, MutableList<CodeRule>>()
            readCsv(stream) { row ->
                val city = row.getOrNull(0)?.trim().orEmpty()
                val source = row.getOrNull(1)?.trim()?.lowercase().orEmpty()
                val start1 = row.getOrNull(2)?.trim()?.toIntOrNull()
                val end1 = row.getOrNull(3)?.trim()?.toIntOrNull()
                val start2 = row.getOrNull(4)?.trim()?.toIntOrNull()
                val end2 = row.getOrNull(5)?.trim()?.toIntOrNull()
                if (city.isBlank() || start1 == null || end1 == null) return@readCsv
                if (source != "code" && source != "terminal") return@readCsv
                out.getOrPut(normalizeCode(city)) { mutableListOf() }
                    .add(CodeRule(source, start1, end1, start2, end2))
            }
            return out
        }

        private fun readCsv(stream: InputStream, onRow: (List<String>) -> Unit) {
            BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { reader ->
                val header = reader.readLine() ?: return
                if (header.contains('\uFEFF')) header.replace("\uFEFF", "")
                var line = reader.readLine()
                while (line != null) {
                    if (line.isNotBlank()) onRow(parseCsvLine(line))
                    line = reader.readLine()
                }
            }
        }

        private fun parseCsvLine(line: String): List<String> {
            if (!line.contains('"')) return line.split(',')
            val out = mutableListOf<String>()
            val current = StringBuilder()
            var quoted = false
            var index = 0
            while (index < line.length) {
                val ch = line[index]
                when {
                    ch == '"' && quoted && index + 1 < line.length && line[index + 1] == '"' -> {
                        current.append('"')
                        index++
                    }
                    ch == '"' -> quoted = !quoted
                    ch == ',' && !quoted -> {
                        out += current.toString()
                        current.clear()
                    }
                    else -> current.append(ch)
                }
                index++
            }
            out += current.toString()
            return out
        }
    }
}
