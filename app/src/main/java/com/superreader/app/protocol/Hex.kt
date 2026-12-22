package com.superreader.app.protocol

import java.math.BigInteger
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.util.Locale

object Hex {
    private val HEX = "0123456789ABCDEF".toCharArray()

    fun bytes(value: String): ByteArray {
        val clean = value.filterNot { it.isWhitespace() || it == ':' || it == '-' }
        require(clean.length % 2 == 0) { "hex length must be even" }
        val out = ByteArray(clean.length / 2)
        for (i in out.indices) {
            val hi = Character.digit(clean[i * 2], 16)
            val lo = Character.digit(clean[i * 2 + 1], 16)
            require(hi >= 0 && lo >= 0) { "invalid hex" }
            out[i] = ((hi shl 4) or lo).toByte()
        }
        return out
    }

    fun string(data: ByteArray, space: Boolean = false): String {
        val sb = StringBuilder(data.size * 2 + if (space) data.size else 0)
        data.forEachIndexed { index, byte ->
            val v = byte.toInt() and 0xFF
            if (space && index > 0) sb.append(' ')
            sb.append(HEX[v ushr 4]).append(HEX[v and 0x0F])
        }
        return sb.toString()
    }

    fun bcd(data: ByteArray): String {
        val sb = StringBuilder(data.size * 2)
        for (byte in data) {
            val hi = (byte.toInt() ushr 4) and 0x0F
            val lo = byte.toInt() and 0x0F
            if (hi > 9 || lo > 9) return ""
            sb.append(hi).append(lo)
        }
        return sb.toString()
    }

    fun bcdOrNull(data: ByteArray): String? = bcd(data).takeIf { it.isNotEmpty() }

    fun bcdLong(data: ByteArray): Long? = bcd(data).toLongOrNull()

    fun long(data: ByteArray): Long {
        var value = 0L
        for (byte in data) value = (value shl 8) or (byte.toLong() and 0xFF)
        return value
    }

    fun int(data: ByteArray): Int = long(data).toInt()

    fun decimal(data: ByteArray): String = BigInteger(1, data).toString()

    fun reversed(data: ByteArray): ByteArray = data.reversedArray()

    fun ascii(data: ByteArray): String {
        val text = data.toString(Charsets.US_ASCII)
        return text.trimEnd('\u0000', ' ').trim()
    }

    fun nibble(byte: Byte): Int = byte.toInt() and 0xFF

    fun parseDate(raw: String?): LocalDate? {
        if (raw == null) return null
        val digits = raw.filter { it.isDigit() }
        val candidates = when (digits.length) {
            4 -> listOf("20$digits")
            6 -> listOf("20$digits", digits)
            8 -> listOf(digits)
            else -> return null
        }
        for (candidate in candidates) {
            val parsed = runCatching {
                LocalDate.parse(candidate, DateTimeFormatter.ofPattern("uuuuMMdd").withResolverStyle(ResolverStyle.STRICT))
            }.getOrNull()
            if (parsed != null && parsed.year in 1990..2099) return parsed
        }
        return null
    }

    fun parseDateTime(date: String?, time: String?): LocalDateTime? {
        val d = parseDate(date) ?: return null
        val digits = time?.filter { it.isDigit() }.orEmpty()
        if (digits.length < 4) return d.atStartOfDay()
        val hh = digits.substring(0, 2).toIntOrNull() ?: return d.atStartOfDay()
        val mm = digits.substring(2, 4).toIntOrNull() ?: return d.atStartOfDay()
        val ss = if (digits.length >= 6) digits.substring(4, 6).toIntOrNull() ?: 0 else 0
        if (hh !in 0..23 || mm !in 0..59 || ss !in 0..59) return d.atStartOfDay()
        return d.atTime(hh, mm, ss)
    }

    fun isoDate(date: LocalDate?): String? = date?.format(DateTimeFormatter.ISO_LOCAL_DATE)

    fun prettyDate(raw: String?): String? {
        val date = parseDate(raw) ?: return raw?.takeIf { it.isNotBlank() }
        return date.format(DateTimeFormatter.ofPattern("yyyy.MM.dd"))
    }

    fun prettyDateTime(epochMillis: Long?): String? {
        if (epochMillis == null) return null
        return java.time.Instant.ofEpochMilli(epochMillis)
            .atZone(java.time.ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm:ss"))
    }

    fun maskNumber(number: String): String {
        val clean = number.filter { it.isLetterOrDigit() || it == '*' }
        return when {
            clean.length <= 4 -> clean
            clean.length <= 8 -> clean.take(2) + " **** " + clean.takeLast(2)
            clean.length <= 12 -> clean.take(4) + " **** " + clean.takeLast(4)
            else -> clean.take(6) + " **** " + clean.takeLast(4)
        }
    }

    fun maskPanTail(bin: String, tail: String): String = "$bin **** $tail"

    fun money(cents: Long?, currency: String = "CNY"): String {
        if (cents == null) return "—"
        val code = currency.uppercase(Locale.ROOT)
        val sign = if (cents < 0) "-" else ""
        val abs = kotlin.math.abs(cents)
        val symbol = when (code) {
            "CNY", "RMB", "JPY" -> "¥"
            "HKD" -> "HK$"
            "MOP" -> "MOP "
            "TWD" -> "NT$"
            "USD" -> "$"
            "SGD" -> "S$"
            "KRW" -> "₩"
            "EUR" -> "€"
            "GBP" -> "£"
            else -> if (currency.length == 3) "$currency " else ""
        }
        val amount = if (code == "JPY" || code == "KRW") {
            String.format(Locale.US, "%,d", abs / 100)
        } else {
            String.format(Locale.US, "%,.2f", abs / 100.0)
        }
        return "$symbol$sign$amount"
    }

    fun moneyPlain(cents: Long): String = String.format(Locale.US, "%.2f", cents / 100.0)

    fun last4(number: String?): String? = number?.filter { it.isDigit() }?.takeLast(4)?.takeIf { it.length >= 4 }
}
