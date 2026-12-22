package com.superreader.app.protocol

import com.superreader.app.data.TransitDatabase

object Fixtures {
    private fun bcd(value: String): ByteArray = Hex.bytes(value)

    private fun ascii(value: String): ByteArray = value.toByteArray(Charsets.US_ASCII)

    fun track2(value: String): ByteArray {
        val out = ByteArray((value.length + 1) / 2)
        for (index in out.indices) {
            val hi = nibble(value[index * 2])
            val lo = if (index * 2 + 1 < value.length) nibble(value[index * 2 + 1]) else 0x0F
            out[index] = ((hi shl 4) or lo).toByte()
        }
        return out
    }

    private fun nibble(char: Char): Int = if (char == 'D') 0x0D else char - '0'

    val database: TransitDatabase = TransitDatabase.from(
        tuCities = mapOf(
            "2900" to TransitDatabase.City("2900", "上海市", "上海", "Shanghai")
        ),
        cuCities = mapOf(
            "2000" to TransitDatabase.City("2000", "上海市", "上海")
        ),
        cardNames = mapOf(
            "31047300" to "洪城一卡通"
        ),
        stations = listOf(
            TransitDatabase.Station("TU", "2900", "上海", "地铁", "0012", "2号线", "人民广场"),
            // 合肥、广州、深圳一类的表按终端机号建码，整串终端号才是编码（读卡识途 README 里的“18文件，终端号”）
            TransitDatabase.Station("TU", "2900", "上海", "地铁", "290000123456", "2号线", "人民广场"),
            TransitDatabase.Station("CU", "2000", "上海", "公交", "200000000055", "71路", "延安东路外滩")
        )
    )

    fun tuInfo(): ByteArray = bcd("0355421000000000") +
        byteArrayOf(0x01, 0x01) +
        bcd("00031047300123456789") +
        bcd("20240101") +
        bcd("20341231") +
        byteArrayOf(0x00, 0x00)

    fun tuManagement(): ByteArray = bcd("00000156") +
        bcd("0031") +
        bcd("2900") +
        bcd("0001") +
        byteArrayOf(0x02, 0x00, 0x00)

    fun tuJourney(): ByteArray = byteArrayOf(0x02) +
        byteArrayOf(0x00, 0x00) +
        bcd("290000123456") +
        byteArrayOf(0x01) +
        bcd("00120000000000") +
        bcd("0000012C") +
        bcd("00003039") +
        bcd("20261020083000") +
        bcd("2900") +
        bcd("00000000000000")

    fun tuFare(): ByteArray = bcd("0001") +
        bcd("000000") +
        bcd("0000012C") +
        byteArrayOf(0x06) +
        bcd("290000123456") +
        bcd("20261020") +
        bcd("083100")

    fun cuInfo(): ByteArray = bcd("0001") +
        bcd("2000") +
        byteArrayOf(0x01, 0x01) +
        bcd("0000") +
        byteArrayOf(0x01, 0x01) +
        bcd("0001") +
        bcd("0000000012345678") +
        bcd("20230101") +
        bcd("20330101") +
        bcd("0000")

    fun cuSpend(): ByteArray = bcd("0001") +
        bcd("000000") +
        bcd("000000C8") +
        byteArrayOf(0x06) +
        bcd("200000000055") +
        bcd("20261021") +
        bcd("120000")

    fun cuTopUp(): ByteArray = bcd("0002") +
        bcd("000000") +
        bcd("00001388") +
        byteArrayOf(0x02) +
        bcd("200000000055") +
        bcd("20261022") +
        bcd("090000")

    val tuCard: Map<String, ByteArray> = mapOf(
        "00A4040008A00000063201010500" to Hex.bytes("6F118407A000000632010105A506500454554550"),
        "00B0950000" to tuInfo(),
        "00B0970000" to tuManagement(),
        "805C000204" to bcd("00003039"),
        "00B201F400" to tuJourney(),
        "00B201C417" to tuFare()
    )

    val cuCard: Map<String, ByteArray> = mapOf(
        "00A4040009A0000000038698070100" to Hex.bytes("6F138409A00000000386980701A506500443554355"),
        "00B0950000" to cuInfo(),
        "805C000204" to bcd("00001F40"),
        "00B201C417" to cuSpend(),
        "00B201D417" to cuTopUp()
    )

    val dualBrandCard: Map<String, ByteArray> = mapOf(
        "00A404000E325041592E5359532E444446303100" to
            bcd("6F21840E325041592E5359532E4444463031A50F610D4F07A000000004101050024D43"),
        "00A4040007A000000004101000" to
            bcd("6F248407A0000000041010A5195011") + ascii("Mastercard Credit") + bcd("9F38039F6604"),
        "00A4040008A00000033301010200" to
            bcd("6F238408A000000333010102A517500F") + ascii("UnionPay Credit") + bcd("9F38039F6604"),
        "80A800000683043600000000" to
            Hex.bytes("770A82021980940408010100"),
        "00B2010C00" to Hex.bytes(
            "701E5A0853661234567890125F24033108315F2A020156" +
                "9F7906000000010000"
        )
    )

    val unionPayCard: Map<String, ByteArray> = mapOf(
        "00A404000E325041592E5359532E444446303100" to
            bcd("6F22840E325041592E5359532E4444463031A510610E4F08A00000033301010150025550"),
        "00A4040008A00000033301010100" to
            bcd("6F228408A000000333010101A516500E") + ascii("UnionPay Debit") + bcd("9F38039F6604"),
        "80A800000683043600000000" to
            Hex.bytes("770A82021980940408010100"),
        "00B2010C00" to Hex.bytes(
            "701E5A0862220212345678905F24033008315F2A0201569F7906000000010000"
        )
    )

    val visaCard: Map<String, ByteArray> = mapOf(
        "00A404000E325041592E5359532E444446303100" to
            Hex.bytes("6F23840E325041592E5359532E4444463031A511610F4F07A0000000031010500456495341"),
        "00A4040007A000000003101000" to
            Hex.bytes("6F178407A0000000031010A50C5004564953419F38039F6604"),
        "80A800000683043600000000" to
            Hex.bytes("770A82021980940408010100"),
        "00B2010C00" to Hex.bytes(
            "70325A0847617312345678905F24033012315F2503240101" +
                "5F280201569F0702FF005F2A0201565F3401019F7906000000010000"
        )
    )
}
