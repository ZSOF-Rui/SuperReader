package com.superreader.app.protocol

import com.superreader.app.model.DocumentKind
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class MrzFormat(val display: String, val lineCount: Int, val lineLength: Int) {
    TD1("TD1", 3, 30),
    TD2("TD2", 2, 36),
    TD3("TD3", 2, 44),
    CN_CARD("中国通行证机读码", 3, 30),
    CN_HOME_RETURN("港澳居民来往内地通行证机读码", 3, 30),
    CN_TAIWAN("台湾居民来往大陆通行证机读码", 3, 30)
}

data class MrzDocument(
    val format: MrzFormat,
    val lines: List<String>,
    val documentCode: String,
    val issuingState: String,
    val surname: String,
    val givenNames: String,
    val documentNumber: String,
    val nationality: String,
    val birthDate: LocalDate?,
    val sex: String,
    val expiryDate: LocalDate?,
    val personalNumber: String?,
    val checkDigitsValid: Boolean
) {
    val fullName: String get() = listOf(surname, givenNames).filter { it.isNotBlank() }.joinToString(" ")

    val sexDisplay: String
        get() = when {
            sex.equals("M", ignoreCase = true) -> "男"
            sex.equals("F", ignoreCase = true) -> "女"
            sex == "<" -> "未注明"
            // 2014/2015 版通行证机读码没有性别字段，别把“没有”显示成“未注明”。
            format == MrzFormat.CN_CARD -> "机读区无此字段 · 以证面为准"
            else -> "未注明"
        }
}

object EmrtdMrz {
    private val mrzDate = DateTimeFormatter.ofPattern("yyMMdd", Locale.US)
    private val WEIGHTS = intArrayOf(7, 3, 1)

    fun parse(raw: String): MrzDocument? {
        val clean = raw.uppercase(Locale.US).filter { it.isLetterOrDigit() || it == '<' }
        if (clean.length >= 60) {
            val first = clean.substring(0, 30)
            if (first.startsWith("CR") && isChinesePermitLayout(first, 9)) {
                return parseChinesePermit(clean, MrzFormat.CN_HOME_RETURN, "CR", 9, 30)
            }
            if (first.startsWith("CT") && isChinesePermitLayout(first, 8)) {
                return parseChinesePermit(clean, MrzFormat.CN_TAIWAN, "CT", 8, 26)
            }
            if (isCnCard(first)) return parseCnCard(clean)
        }
        val format = when (clean.length) {
            90 -> MrzFormat.TD1
            72 -> MrzFormat.TD2
            88 -> MrzFormat.TD3
            else -> when {
                clean.length > 88 -> MrzFormat.TD3
                clean.length > 72 -> MrzFormat.TD1
                else -> return null
            }
        }
        if (clean.length < format.lineCount * format.lineLength) return null
        val lines = (0 until format.lineCount).map { index ->
            clean.substring(index * format.lineLength, (index + 1) * format.lineLength)
        }
        return when (format) {
            MrzFormat.TD3 -> parseTd3(lines)
            MrzFormat.TD1 -> parseTd1(lines)
            MrzFormat.TD2 -> parseTd2(lines)
            MrzFormat.CN_CARD -> parseCnCard(clean)
            MrzFormat.CN_HOME_RETURN,
            MrzFormat.CN_TAIWAN -> null
        }
    }

    // Chinese card permits use a 30-character permit code on the card face and
    // a further two lines in the chip. The printed line still follows the
    // ICAO check-digit scheme, so it can be told apart from a TD1 record.
    fun isCnCard(first: String): Boolean {
        if (first.length != 30) return false
        val code = first.substring(0, 2)
        if (code != "CS" && code != "CD") return false
        if (first[12] != '<' || first[20] != '<') return false
        val number = first.substring(2, 11)
        val expiry = first.substring(13, 19)
        val birth = first.substring(21, 27)
        if (number.any { !it.isLetterOrDigit() }) return false
        if (!expiry.all { it.isDigit() } || !birth.all { it.isDigit() }) return false
        return EmrtdCrypto.checkDigit(number) == first[11] &&
            EmrtdCrypto.checkDigit(expiry) == first[19] &&
            EmrtdCrypto.checkDigit(birth) == first[27]
    }

    private fun parseCnCard(clean: String): MrzDocument {
        // Some chips store the last line shorter than 30 characters, so pad the
        // record before slicing the three fixed-width lines.
        val record = clean.take(90).padEnd(90, '<')
        val lines = (0 until 3).map { index ->
            record.substring(index * 30, (index + 1) * 30)
        }
        val first = lines[0]
        val number = first.substring(2, 11)
        val expiryRaw = first.substring(13, 19)
        val birthRaw = first.substring(21, 27)
        val checks = listOf(
            EmrtdCrypto.checkDigit(number) == first[11],
            EmrtdCrypto.checkDigit(expiryRaw) == first[19],
            EmrtdCrypto.checkDigit(birthRaw) == first[27],
            checkDigitSkippingFillers(first.substring(2, 28)) == first[29]
        )
        val names = parseCnCardName(lines[1])
        return MrzDocument(
            format = MrzFormat.CN_CARD,
            lines = lines,
            documentCode = first.substring(0, 2),
            issuingState = "CHN",
            surname = names.first,
            givenNames = names.second,
            documentNumber = number,
            nationality = "CHN",
            birthDate = parseDate(birthRaw, birth = true),
            sex = "",
            expiryDate = parseDate(expiryRaw, birth = false),
            personalNumber = null,
            checkDigitsValid = checks.all { it }
        )
    }

    // The chip's second line starts with a 12-character issuing-office code;
    // the last 18 characters hold the Latinised name (padded with fillers).
    private fun parseCnCardName(line: String): Pair<String, String> {
        if (line.length < 18) return "" to ""
        return splitNames(line.takeLast(18))
    }

    // The 2012 home-return permit ("CR") and the 2015 Taiwan compatriot
    // permit ("CT") share the same 30-character line layout: document number,
    // expiry, holder sex and birth date, with ICAO check digits. The chip's
    // second line carries a GBK inner-code name and is not displayed; the
    // third line holds the Latinised name.
    private fun isChinesePermitLayout(first: String, numberLength: Int): Boolean {
        if (first.length < 30) return false
        val number = first.substring(2, 2 + numberLength)
        if (number.any { !it.isLetterOrDigit() }) return false
        val expiry = first.substring(15, 21)
        val birth = first.substring(23, 29)
        if (!expiry.all { it.isDigit() } || !birth.all { it.isDigit() }) return false
        if (first[22] !in "MF<") return false
        if (EmrtdCrypto.checkDigit(expiry) != first[21]) return false
        if (EmrtdCrypto.checkDigit(birth) != first[29]) return false
        return if (numberLength == 9) {
            EmrtdCrypto.checkDigit(number) == first[11]
        } else {
            !first[10].isDigit() || EmrtdCrypto.checkDigit(number) == first[10]
        }
    }

    // The permit number check digit closes the second line, so when a chip
    // stores fewer than 90 characters the name line may be one character short
    // instead of padded. Anchor the Latin-name line on the record end.
    private fun chinesePermitLines(clean: String): List<String> {
        val record = clean.take(90)
        if (record.length == 90) {
            return (0 until 3).map { record.substring(it * 30, (it + 1) * 30) }
        }
        if (record.length in 60 until 90) {
            val nameLineEnd = if (record[59].isDigit()) 60 else record.length - 30
            if (nameLineEnd in 30..60) {
                val nameLine = record.substring(30, nameLineEnd)
                val latinLine = record.substring(nameLineEnd)
                if (latinLine.length <= 30) {
                    return listOf(
                        record.substring(0, 30),
                        nameLine.padEnd(30, '<'),
                        latinLine.padEnd(30, '<')
                    )
                }
            }
        }
        return (0 until 3).map { index ->
            record.padEnd(90, '<').substring(index * 30, (index + 1) * 30)
        }
    }

    private fun parseChinesePermit(
        clean: String,
        format: MrzFormat,
        code: String,
        numberLength: Int,
        nameLength: Int
    ): MrzDocument {
        val lines = chinesePermitLines(clean)
        val first = lines[0]
        val number = first.substring(2, 2 + numberLength)
        val expiryRaw = first.substring(15, 21)
        val birthRaw = first.substring(23, 29)
        val checks = buildList {
            add(EmrtdCrypto.checkDigit(expiryRaw) == first[21])
            add(EmrtdCrypto.checkDigit(birthRaw) == first[29])
            if (numberLength == 9) {
                add(EmrtdCrypto.checkDigit(number) == first[11])
            } else if (first[10].isDigit()) {
                add(EmrtdCrypto.checkDigit(number) == first[10])
            }
        }
        val names = splitNames(lines[2].take(nameLength))
        return MrzDocument(
            format = format,
            lines = lines,
            documentCode = code,
            issuingState = "CHN",
            surname = names.first,
            givenNames = names.second,
            documentNumber = number,
            nationality = "CHN",
            birthDate = parseDate(birthRaw, birth = true),
            sex = first[22].toString(),
            expiryDate = parseDate(expiryRaw, birth = false),
            personalNumber = null,
            checkDigitsValid = checks.all { it }
        )
    }

    // The total check digit of the permit code ignores the '<' separators
    // instead of treating them as zero.
    private fun checkDigitSkippingFillers(input: String): Char {
        var sum = 0
        var index = 0
        for (char in input) {
            if (char == '<') continue
            val value = when {
                char.isDigit() -> char - '0'
                char in 'A'..'Z' -> char - 'A' + 10
                else -> 0
            }
            sum += value * WEIGHTS[index % 3]
            index++
        }
        return '0' + (sum % 10)
    }

    private fun parseTd3(lines: List<String>): MrzDocument {
        val first = lines[0]
        val second = lines[1]
        val names = splitNames(first.substring(5))
        val documentNumber = second.substring(0, 9)
        val birthRaw = second.substring(13, 19)
        val expiryRaw = second.substring(21, 27)
        val checks = listOf(
            EmrtdCrypto.checkDigit(documentNumber) == second[9],
            EmrtdCrypto.checkDigit(birthRaw) == second[19],
            EmrtdCrypto.checkDigit(expiryRaw) == second[27]
        )
        return MrzDocument(
            format = MrzFormat.TD3,
            lines = lines,
            documentCode = first.substring(0, 2).replace("<", ""),
            issuingState = first.substring(2, 5).replace("<", ""),
            surname = names.first,
            givenNames = names.second,
            documentNumber = documentNumber.replace("<", ""),
            nationality = second.substring(10, 13).replace("<", ""),
            birthDate = parseDate(birthRaw, birth = true),
            sex = second[20].toString(),
            expiryDate = parseDate(expiryRaw, birth = false),
            personalNumber = second.substring(28, 42).replace("<", "").takeIf { it.isNotBlank() },
            checkDigitsValid = checks.all { it }
        )
    }

    private fun parseTd1(lines: List<String>): MrzDocument {
        val first = lines[0]
        val second = lines[1]
        val names = splitNames(lines[2])
        val documentNumber = first.substring(5, 14)
        val birthRaw = second.substring(0, 6)
        val expiryRaw = second.substring(8, 14)
        val checks = listOf(
            EmrtdCrypto.checkDigit(documentNumber) == first[14],
            EmrtdCrypto.checkDigit(birthRaw) == second[6],
            EmrtdCrypto.checkDigit(expiryRaw) == second[14]
        )
        return MrzDocument(
            format = MrzFormat.TD1,
            lines = lines,
            documentCode = first.substring(0, 2).replace("<", ""),
            issuingState = first.substring(2, 5).replace("<", ""),
            surname = names.first,
            givenNames = names.second,
            documentNumber = documentNumber.replace("<", ""),
            nationality = second.substring(15, 18).replace("<", ""),
            birthDate = parseDate(birthRaw, birth = true),
            sex = second[7].toString(),
            expiryDate = parseDate(expiryRaw, birth = false),
            personalNumber = first.substring(15, 30).replace("<", "").takeIf { it.isNotBlank() },
            checkDigitsValid = checks.all { it }
        )
    }

    private fun parseTd2(lines: List<String>): MrzDocument {
        val first = lines[0]
        val second = lines[1]
        val names = splitNames(first.substring(5))
        val documentNumber = second.substring(0, 9)
        val birthRaw = second.substring(13, 19)
        val expiryRaw = second.substring(21, 27)
        val checks = listOf(
            EmrtdCrypto.checkDigit(documentNumber) == second[9],
            EmrtdCrypto.checkDigit(birthRaw) == second[19],
            EmrtdCrypto.checkDigit(expiryRaw) == second[27]
        )
        return MrzDocument(
            format = MrzFormat.TD2,
            lines = lines,
            documentCode = first.substring(0, 2).replace("<", ""),
            issuingState = first.substring(2, 5).replace("<", ""),
            surname = names.first,
            givenNames = names.second,
            documentNumber = documentNumber.replace("<", ""),
            nationality = second.substring(10, 13).replace("<", ""),
            birthDate = parseDate(birthRaw, birth = true),
            sex = second[20].toString(),
            expiryDate = parseDate(expiryRaw, birth = false),
            personalNumber = second.substring(28, 35).replace("<", "").takeIf { it.isNotBlank() },
            checkDigitsValid = checks.all { it }
        )
    }

    private fun splitNames(field: String): Pair<String, String> {
        val index = field.indexOf("<<")
        if (index < 0) {
            return field.replace("<", " ").trim() to ""
        }
        val surname = field.substring(0, index).replace("<", " ").trim()
        val given = field.substring(index + 2).replace("<", " ").trim()
        return surname to given
    }

    private fun parseDate(raw: String, birth: Boolean): LocalDate? {
        if (raw.length != 6 || raw.any { !it.isDigit() }) return null
        val year = raw.substring(0, 2).toInt()
        val now = LocalDate.now()
        val fullYear = if (birth) {
            if (year > now.year % 100) 1900 + year else 2000 + year
        } else {
            if (year < 80) 2000 + year else 1900 + year
        }
        return runCatching {
            LocalDate.parse(
                "%04d%s".format(fullYear, raw.substring(2)),
                DateTimeFormatter.ofPattern("uuuuMMdd", Locale.US)
            )
        }.getOrNull()
    }

    fun countryName(code: String): String = when (code.uppercase(Locale.US)) {
        "CHN" -> "中国"
        "HKG" -> "中国香港"
        "MAC" -> "中国澳门"
        "TWN" -> "中国台湾"
        "USA" -> "美国"
        "GBR" -> "英国"
        "JPN" -> "日本"
        "KOR" -> "韩国"
        "SGP" -> "新加坡"
        "MYS" -> "马来西亚"
        "THA" -> "泰国"
        "AUS" -> "澳大利亚"
        "CAN" -> "加拿大"
        "FRA" -> "法国"
        "DEU" -> "德国"
        "ITA" -> "意大利"
        "ESP" -> "西班牙"
        "NLD" -> "荷兰"
        "CHE" -> "瑞士"
        "RUS" -> "俄罗斯"
        "IND" -> "印度"
        "BRA" -> "巴西"
        "NZL" -> "新西兰"
        else -> code.uppercase(Locale.US).ifBlank { "未知" }
    }

    fun inferKind(
        requested: DocumentKind,
        documentCode: String,
        issuingState: String,
        documentNumber: String,
        format: MrzFormat? = null
    ): DocumentKind {
        val code = documentCode.uppercase(Locale.US)
        if (format == MrzFormat.CN_HOME_RETURN || code == "CR") {
            return DocumentKind.HOME_RETURN
        }
        if (format == MrzFormat.CN_TAIWAN || code == "CT") {
            return DocumentKind.TAIWAN_COMPATRIOT
        }
        if (format == MrzFormat.CN_CARD || code == "CS" || code == "CD") {
            return when (code) {
                "CS" -> DocumentKind.HK_MACAO
                "CD" -> DocumentKind.TAIWAN
                else -> if (requested != DocumentKind.AUTO) requested else DocumentKind.AUTO
            }
        }
        if (requested != DocumentKind.AUTO) return requested
        val number = documentNumber.uppercase(Locale.US)
        if (code.startsWith("P")) return DocumentKind.PASSPORT
        if (issuingState.uppercase(Locale.US) == "CHN") {
            when (number.firstOrNull()) {
                'C' -> return DocumentKind.HK_MACAO
                'L', 'T' -> return DocumentKind.TAIWAN
            }
        }
        return when (code) {
            "I", "A", "C" -> DocumentKind.AUTO
            else -> DocumentKind.AUTO
        }
    }

    fun formatLabel(mrz: MrzDocument): String = when (mrz.format) {
        MrzFormat.CN_CARD -> when (mrz.documentCode.uppercase(Locale.US)) {
            "CS" -> "2014 版往来港澳通行证机读码"
            "CD" -> "2015 版往来台湾通行证机读码"
            else -> "中国通行证机读码"
        }
        MrzFormat.CN_HOME_RETURN -> "2012 版港澳居民来往内地通行证机读码"
        MrzFormat.CN_TAIWAN -> "2015 版台湾居民来往大陆通行证机读码"
        else -> "ICAO 9303 ${mrz.format.display}"
    }

    fun title(kind: DocumentKind, issuingState: String): String {
        val chinese = issuingState.uppercase(Locale.US) == "CHN"
        return when (kind) {
            DocumentKind.PASSPORT -> if (chinese) "中华人民共和国护照" else "电子护照"
            DocumentKind.HK_MACAO -> if (chinese) "往来港澳通行证" else "电子旅行证件"
            DocumentKind.TAIWAN -> if (chinese) "往来台湾通行证" else "电子旅行证件"
            DocumentKind.HOME_RETURN -> "港澳居民来往内地通行证"
            DocumentKind.TAIWAN_COMPATRIOT -> "台湾居民来往大陆通行证"
            DocumentKind.AUTO -> if (chinese) "中华人民共和国电子证件" else "电子旅行证件"
        }
    }
}
