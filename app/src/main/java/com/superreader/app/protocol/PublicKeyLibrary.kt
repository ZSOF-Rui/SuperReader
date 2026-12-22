package com.superreader.app.protocol

// 仅收录公开规范、公开示例或厂商出厂默认值。Metrodroid 本身不内置交通卡密钥，
// 需要用户自行导入 .farebotkeys；因此这里不包含任何逆向或社区泄漏的专有密钥。
object PublicKeyLibrary {
    data class Key(
        val label: String,
        val hex: String,
        val source: String
    ) {
        val bytes: ByteArray get() = Hex.bytes(hex)
    }

    val MIFARE_CLASSIC: List<Key> = listOf(
        Key(
            label = "MAD 公开密钥",
            hex = "A0A1A2A3A4A5",
            source = "MIFARE Application Directory 公开示例密钥；NFSee 同样使用"
        ),
        Key(
            label = "MAD 公开密钥 B",
            hex = "89ECA97F8C2A",
            source = "MIFARE Application Directory / Proxmark 公开默认密钥；部分卡只允许 Key B 读取数据块"
        ),
        Key(
            label = "NDEF 公开密钥",
            hex = "D3F7D3F7D3F7",
            source = "NFC Forum NDEF 公开示例密钥；NFSee 同样使用"
        ),
        Key(
            label = "出厂默认密钥",
            hex = "FFFFFFFFFFFF",
            source = "NXP MIFARE Classic 出厂默认密钥"
        ),
        Key(
            label = "全零默认密钥",
            hex = "000000000000",
            source = "部分旧卡保留的公开默认值"
        )
    )

    /**
     * 本机导入的密钥排在公开密钥之后，按十六进制去重。
     * 导入密钥只用于用户自己的卡，读取时仍每把密钥每个扇区各试一次，不做字典遍历。
     */
    fun forCard(extra: List<Key>): List<Key> {
        if (extra.isEmpty()) return MIFARE_CLASSIC
        val seen = HashSet(MIFARE_CLASSIC.map { it.hex })
        return MIFARE_CLASSIC + extra.filter { seen.add(it.hex) }
    }
}
