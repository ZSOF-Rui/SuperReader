package com.superreader.app.protocol

/**
 * 交通联合 EP 应用的 SFI 0x16「持卡人基本信息文件」（规范 0x37 字节）。
 * 01 卡类型标识、02 职工标识、03–22 姓名（20 字节）、23–54 证件号码（32 字节）、55 证件类型。
 * 姓名按发卡方习惯写 GBK 或 ASCII；证件号可能是 ASCII 数字，也可能是 BCD，两种都试。
 * 内容属于个人身份信息，只在开发版和实验室版读取，仅用于本机验证。
 */
object TUnionCardholder {
    data class Info(
        val cardType: Int?,
        val employeeFlag: Int?,
        val name: String?,
        val idNumber: String?,
        val idType: Int?
    )

    fun parse(data: ByteArray): Info? {
        if (data.isEmpty()) return null
        val name = if (data.size > 2) text(data.copyOfRange(2, minOf(22, data.size))) else null
        val id = if (data.size > 22) number(data.copyOfRange(22, minOf(54, data.size))) else null
        return Info(
            cardType = byte(data, 0),
            employeeFlag = byte(data, 1),
            name = name,
            idNumber = id,
            idType = byte(data, 54)
        )
    }

    private fun byte(data: ByteArray, index: Int): Int? =
        data.getOrNull(index)?.toInt()?.and(0xFF)

    private fun text(raw: ByteArray): String? {
        val bytes = raw
            .takeWhile { (it.toInt() and 0xFF) != 0 && (it.toInt() and 0xFF) != 0xFF }
            .toByteArray()
        if (bytes.isEmpty()) return null
        val gbk = runCatching { String(bytes, charset("GBK")) }.getOrNull()
            ?.trim('\u0000', ' ', '\u3000').orEmpty()
        return when {
            gbk.isNotEmpty() && !gbk.contains('\uFFFD') -> gbk
            else -> Hex.ascii(bytes).takeIf { it.isNotBlank() && it.all { ch -> ch in ' '..'~' } }
        }
    }

    private fun number(raw: ByteArray): String? {
        val bytes = raw
            .takeWhile { (it.toInt() and 0xFF) != 0 && (it.toInt() and 0xFF) != 0xFF }
            .toByteArray()
        if (bytes.isEmpty()) return null
        val text = bytes.toString(Charsets.US_ASCII).trim()
        if (text.length >= 8 && text.all { it.isLetterOrDigit() }) return text
        return Hex.bcd(bytes).takeIf { it.length >= 8 } ?: Hex.string(bytes)
    }
}
