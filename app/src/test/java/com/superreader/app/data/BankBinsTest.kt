package com.superreader.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.StringReader

class BankBinsTest {

    @Test
    fun longestPrefixWins() {
        val bins = BankBins.parse(
            StringReader(
                "6222\t测试银行\tDC\t储蓄卡\t19\n" +
                    "622202\t中国工商银行\tDC\t储蓄卡\t19\n"
            )
        )

        val match = bins.lookup("6222021234567890123")
        assertEquals("622202", match?.bin?.prefix)
        assertEquals("中国工商银行", match?.bin?.bankName)
        assertFalse(match?.ambiguous ?: true)
    }

    @Test
    fun duplicatePrefixUsesPanLength() {
        val bins = BankBins.parse(
            StringReader(
                "622162\t中国光大银行\tCC\t信用卡\t16\n" +
                    "622162\t九江银行\tDC\t储蓄卡\t19\n"
            )
        )

        assertEquals("中国光大银行", bins.lookup("6221621234567890")?.bin?.bankName)
        assertEquals("九江银行", bins.lookup("6221621234567890123")?.bin?.bankName)
    }

    @Test
    fun duplicatePrefixWithoutLengthMatchIsMarkedAmbiguous() {
        val bins = BankBins.parse(
            StringReader(
                "622162\t中国光大银行\tCC\t信用卡\t16\n" +
                    "622162\t九江银行\tDC\t储蓄卡\t19\n"
            )
        )

        val match = bins.lookup("622162123456789012")
        assertNotNull(match)
        assertTrue(match?.ambiguous ?: false)
    }

    @Test
    fun ignoresInvalidAndTooShortRows() {
        val bins = BankBins.parse(
            StringReader(
                "# comment\n" +
                    "123\t短前缀银行\tDC\t储蓄卡\t16\n" +
                    "62220A\t非数字银行\tDC\t储蓄卡\t16\n" +
                    "622202\t中国工商银行\tDC\t储蓄卡\t16\n"
            )
        )

        assertEquals("中国工商银行", bins.lookup("6222021234567890")?.bin?.bankName)
        assertEquals(null, bins.lookup("1234567890"))
    }

    @Test
    fun readsProductNameColumnForAnyBank() {
        val bins = BankBins.parse(
            StringReader(
                "456351\t中国银行\tDC\t储蓄卡\t19\t长城电子借记卡\n" +
                    "622202\t中国工商银行\tDC\t储蓄卡\t19\n"
            )
        )

        assertEquals("中国银行", bins.lookup("4563511234567890123")?.bin?.bankName)
        assertEquals("储蓄卡", bins.lookup("4563511234567890123")?.bin?.cardTypeName)
        assertEquals("长城电子借记卡", bins.lookup("4563511234567890123")?.bin?.productName)
        assertEquals("中国工商银行", bins.lookup("6222021234567890123")?.bin?.bankName)
        assertEquals(null, bins.lookup("6222021234567890123")?.bin?.productName)
    }

    @Test
    fun readsProductNamesOutsideTheOriginalThreeBanks() {
        val bins = BankBins.parse(
            StringReader(
                "622588\t招商银行\tDC\t储蓄卡\t16\t一卡通\n" +
                    "622162\t中国光大银行\tCC\t信用卡\t16\t阳光信用卡\n"
            )
        )

        assertEquals("一卡通", bins.lookup("6225881234567890")?.bin?.productName)
        assertEquals("阳光信用卡", bins.lookup("6221621234567890")?.bin?.productName)
    }

    @Test
    fun appliesProductNameAndLevelOnlyWhenBankMatches() {
        val bins = BankBins.parse(
            StringReader(
                "400221\t中国银行\tDC\t储蓄卡\t16\n" +
                    "622202\t中国工商银行\tDC\t储蓄卡\t19\n"
            )
        )
        val products = BankBins.parseProductNames(
            StringReader(
                "400221\t中国银行\t长城跨境通（VISA）\t金卡\n" +
                    "400221\t其他银行\t不应命中\t钻石卡\n" +
                    "622202\t中国工商银行\tE时代卡\n"
            )
        )

        val named = bins.withProductNames(products)
        assertEquals("长城跨境通（VISA）", named.lookup("4002211234567890")?.bin?.productName)
        assertEquals("金卡", named.lookup("4002211234567890")?.bin?.cardLevel)
        assertEquals("E时代卡", named.lookup("6222021234567890123")?.bin?.productName)
        assertEquals(null, named.lookup("6222021234567890123")?.bin?.cardLevel)
    }

    @Test
    fun ignoresInvalidProductRows() {
        val products = BankBins.parseProductNames(
            StringReader(
                "# comment\n" +
                    "123\t中国银行\t短前缀\t金卡\n" +
                    "40022A\t中国银行\t非数字\t金卡\n" +
                    "400221\t中国银行\t\t金卡\n" +
                    "400221\t中国银行\t长城跨境通（VISA）\t金卡\n"
            )
        )

        assertEquals(1, products.size)
        assertEquals("长城跨境通（VISA）", products.values.first().name)
        assertEquals("金卡", products.values.first().level)
    }

    @Test
    fun keepsRowsWithEmptyExpectedLength() {
        val bins = BankBins.parse(
            StringReader(
                "621442\t香港上海汇丰银行\tDC\t储蓄卡\t\n" +
                    "622202\t中国工商银行\tDC\t储蓄卡\t19\n"
            )
        )

        assertEquals("香港上海汇丰银行", bins.lookup("6214421234567890")?.bin?.bankName)
        assertEquals("中国工商银行", bins.lookup("6222021234567890123")?.bin?.bankName)
    }

    @Test
    fun bundledAssetContainsKnownBins() {
        val file = File("src/main/assets/data/bank_bins.tsv")
        assertTrue("BIN asset missing: ${file.absolutePath}", file.isFile)
        val bins = file.bufferedReader(Charsets.UTF_8).use(BankBins::parse)

        val icbc = bins.lookup("6222021234567890123")
        assertEquals("中国工商银行", icbc?.bin?.bankName)
        assertEquals("储蓄卡", icbc?.bin?.cardTypeName)
        assertEquals("622202", icbc?.bin?.prefix)

        assertEquals("招商银行", bins.lookup("6225881234567890")?.bin?.bankName)
        assertEquals("中国建设银行", bins.lookup("4367421234567890123")?.bin?.bankName)
    }

    @Test
    fun bundledAssetMatchesDomesticForeignCurrencyCards() {
        val file = File("src/main/assets/data/bank_bins.tsv")
        assertTrue("BIN asset missing: ${file.absolutePath}", file.isFile)
        val bins = file.bufferedReader(Charsets.UTF_8).use(BankBins::parse)

        val bocVisa = bins.lookup("4096661234567890")
        assertEquals("中国银行", bocVisa?.bin?.bankName)
        assertEquals("信用卡", bocVisa?.bin?.cardTypeName)

        val cmbAmex = bins.lookup("370285123456789")
        assertEquals("招商银行", cmbAmex?.bin?.bankName)
        assertEquals("信用卡", cmbAmex?.bin?.cardTypeName)

        assertEquals("中国银行", bins.lookup("5248651234567890")?.bin?.bankName)
        assertEquals("中国银行", bins.lookup("4563511234567890123")?.bin?.bankName)
        assertEquals("中国银行", bins.lookup("2233001234567890")?.bin?.bankName)
    }

    @Test
    fun bundledAssetMatchesHongKongMacaoTaiwanBanks() {
        val file = File("src/main/assets/data/bank_bins.tsv")
        assertTrue("BIN asset missing: ${file.absolutePath}", file.isFile)
        val bins = file.bufferedReader(Charsets.UTF_8).use(BankBins::parse)

        assertEquals("香港上海汇丰银行", bins.lookup("6214421234567890")?.bin?.bankName)
        assertEquals("恒生银行", bins.lookup("6214401234567890")?.bin?.bankName)
        assertEquals("中国银行（香港）", bins.lookup("6202021234567890")?.bin?.bankName)
        assertEquals("创兴银行", bins.lookup("6210871234567890")?.bin?.bankName)

        assertEquals("永亨银行（澳门）", bins.lookup("4020671234567890")?.bin?.bankName)
        assertEquals("大西洋银行", bins.lookup("4003631234567890")?.bin?.bankName)

        assertEquals("中国信托商业银行", bins.lookup("3560511234567890")?.bin?.bankName)
        assertEquals("渣打银行（台湾）", bins.lookup("3560551234567890")?.bin?.bankName)
    }

    @Test
    fun publicAssetHasNoProductNameColumn() {
        val file = File("src/main/assets/data/bank_bins.tsv")
        assertTrue("BIN asset missing: ${file.absolutePath}", file.isFile)
        val rows = file.readLines().filter { it.isNotBlank() && !it.startsWith("#") }
        assertTrue(rows.isNotEmpty())
        assertTrue("public BIN asset must stay at 5 columns", rows.all { it.split('\t').size == 5 })

        val bins = StringReader(rows.joinToString("\n")).use(BankBins::parse)
        assertEquals(null, bins.lookup("6222021234567890123")?.bin?.productName)
    }

    @Test
    fun stableProductAssetOnlyCoversThreeBanks() {
        val file = File("src/main/assets/data/bank_products.tsv")
        assertTrue("product asset missing: ${file.absolutePath}", file.isFile)
        val rows = file.readLines()
            .filter { it.isNotBlank() && !it.startsWith("#") }
            .map { it.split('\t') }
        assertTrue(rows.isNotEmpty())
        assertEquals(
            setOf("中国银行", "中国建设银行", "中国工商银行"),
            rows.map { it[1] }.toSet()
        )
        assertTrue(rows.all { it.size in 3..4 && it[2].isNotBlank() })
        assertTrue(rows.any { it[0] == "622202" && it[2] == "E时代卡" })
        assertTrue(rows.any { it[0] == "400221" && it[2] == "长城跨境通（VISA）" && it[3] == "金卡" })
    }

    @Test
    fun promotedProductAssetCoversManyBanks() {
        val file = File("src/experimental/assets/data/bank_products.tsv")
        assertTrue("product asset missing: ${file.absolutePath}", file.isFile)
        val rows = file.readLines()
            .filter { it.isNotBlank() && !it.startsWith("#") }
            .map { it.split('\t') }
        assertTrue(rows.size > 1000)
        val banks = rows.map { it[1] }.toSet()
        assertTrue("promoted product asset should cover more than 100 banks", banks.size > 100)
        assertTrue(rows.all { it.size in 3..4 && it[2].isNotBlank() })
        assertTrue(rows.any { it[0] == "622588" && it[1] == "招商银行" && it[2] == "一卡通" })
        assertTrue(rows.any { it[0] == "622202" && it[1] == "中国工商银行" && it[2] == "E时代卡" })
        assertTrue(rows.any { it[0] == "377138" && it[2] == "美国运通人民币卡" && it[3] == "金卡（经典系列）" })
        assertTrue(rows.any { it[0] == "52079089" && it[2] == "万事网联卡" && it[3] == "白金卡" })
    }

    @Test
    fun bundledProductTablesApplyNamesAndLevels() {
        val file = File("src/main/assets/data/bank_bins.tsv")
        assertTrue("BIN asset missing: ${file.absolutePath}", file.isFile)
        val bins = file.bufferedReader(Charsets.UTF_8).use(BankBins::parse)

        val stableFile = File("src/main/assets/data/bank_products.tsv")
        val stableProducts = stableFile.bufferedReader(Charsets.UTF_8).use(BankBins::parseProductNames)
        val stable = bins.withProductNames(stableProducts)
        val boc = stable.lookup("4002211234567890")
        assertEquals("中国银行", boc?.bin?.bankName)
        assertEquals("长城跨境通（VISA）", boc?.bin?.productName)
        assertEquals("金卡", boc?.bin?.cardLevel)
        assertEquals(null, stable.lookup("377138123456789")?.bin?.productName)

        val promotedFile = File("src/experimental/assets/data/bank_products.tsv")
        val promotedProducts = promotedFile.bufferedReader(Charsets.UTF_8).use(BankBins::parseProductNames)
        val promoted = bins.withProductNames(promotedProducts)

        val citicAmex = promoted.lookup("377138123456789")
        assertEquals("中信银行", citicAmex?.bin?.bankName)
        assertEquals("美国运通人民币卡", citicAmex?.bin?.productName)
        assertEquals("金卡（经典系列）", citicAmex?.bin?.cardLevel)

        val cgbPlatinum = promoted.lookup("5207908912345678")
        assertEquals("52079089", cgbPlatinum?.bin?.prefix)
        assertEquals("广发银行", cgbPlatinum?.bin?.bankName)
        assertEquals("万事网联卡", cgbPlatinum?.bin?.productName)
        assertEquals("白金卡", cgbPlatinum?.bin?.cardLevel)

        val cgbWorld = promoted.lookup("5207908812345678")
        assertEquals("52079088", cgbWorld?.bin?.prefix)
        assertEquals("世界卡", cgbWorld?.bin?.cardLevel)

        val bocShared = promoted.lookup("4002921234567890")
        assertEquals("长城跨境通（VISA） / 公派留学专用卡", bocShared?.bin?.productName)
        assertEquals("白金卡", bocShared?.bin?.cardLevel)

        val postal = promoted.lookup("5217581234567890")
        assertEquals("中国邮政储蓄银行", postal?.bin?.bankName)
        assertEquals("万事网联卡 / 万事网联DIY卡", postal?.bin?.productName)
        assertEquals("普卡（原金卡）", postal?.bin?.cardLevel)
    }

    @Test
    fun globalAssetMatchesCardsOutsideTheCuratedTable() {
        val bins = loadGlobal()

        val us = bins.lookup("6011111234567890")
        assertEquals("Discover Bank", us?.bin?.bankName)
        assertEquals("US", us?.bin?.countryCode)
        assertEquals("Discover", us?.bin?.brand)
        assertEquals("信用卡", us?.bin?.cardTypeName)
        assertEquals("个人卡", us?.bin?.cardLevel)
        assertTrue(us?.bin?.global == true)
        assertEquals("601111", us?.bin?.prefix)

        val gb = bins.lookup("4021471234567890")
        assertEquals("Barclays Bank PLC", gb?.bin?.bankName)
        assertEquals("GB", gb?.bin?.countryCode)

        val jp = bins.lookup("5208061234567890")
        assertEquals("Mitsubishi UFJ Nicos Co., LTD.", jp?.bin?.bankName)
        assertEquals("JP", jp?.bin?.countryCode)
        assertEquals("Mastercard", jp?.bin?.brand)
        assertEquals("公司卡", jp?.bin?.cardLevel)
        assertFalse(jp?.ambiguous ?: true)

        assertEquals(null, bins.lookup("1234567890"))
        assertEquals(null, bins.lookup("52080"))
    }

    @Test
    fun globalTableFillsGapsAndCuratedTableWins() {
        val global = loadGlobal()

        val fallback = BankBins.empty().withGlobal(global)
        assertEquals("Discover Bank", fallback.lookup("6011111234567890")?.bin?.bankName)

        val curated = BankBins.parse(StringReader("601111\t本地精选银行\tCC\t信用卡\t16"))
        val match = curated.withGlobal(global).lookup("6011111234567890")
        assertEquals("本地精选银行", match?.bin?.bankName)
        assertFalse(match?.bin?.global ?: true)
    }

    private fun loadGlobal(): GlobalBankBins {
        val metaFile = File("src/experimental/assets/data/bank_bins_global_meta.tsv")
        val mapFile = File("src/experimental/assets/data/bank_bins_global.tsv")
        assertTrue("global meta asset missing: ${metaFile.absolutePath}", metaFile.isFile)
        assertTrue("global map asset missing: ${mapFile.absolutePath}", mapFile.isFile)
        return metaFile.bufferedReader(Charsets.UTF_8).use { meta ->
            mapFile.bufferedReader(Charsets.UTF_8).use { map ->
                GlobalBankBins.parse(meta, map)
            }
        }
    }

    @Test
    fun bundledAssetMatchesDongguanInternationalHongKongCards() {
        val file = File("src/main/assets/data/bank_bins.tsv")
        assertTrue("BIN asset missing: ${file.absolutePath}", file.isFile)
        val bins = file.bufferedReader(Charsets.UTF_8).use(BankBins::parse)

        val unionPay = bins.lookup("6224544212345678")
        assertEquals("东莞银行（国际）", unionPay?.bin?.bankName)
        assertEquals("62245442", unionPay?.bin?.prefix)
        assertEquals("借记卡", unionPay?.bin?.cardTypeName)

        val mastercard = bins.lookup("5434644012345678")
        assertEquals("东莞银行（国际）", mastercard?.bin?.bankName)
        assertEquals("543464", mastercard?.bin?.prefix)
        assertFalse(mastercard?.ambiguous ?: true)
    }

    @Test
    fun bundledAssetMatchesReportedHongKongAndForeignCurrencyCards() {
        val file = File("src/main/assets/data/bank_bins.tsv")
        assertTrue("BIN asset missing: ${file.absolutePath}", file.isFile)
        val bins = file.bufferedReader(Charsets.UTF_8).use(BankBins::parse)

        val citicInternational = bins.lookup("5460991234567890")
        assertEquals("中信银行（国际）", citicInternational?.bin?.bankName)
        assertEquals("借记卡", citicInternational?.bin?.cardTypeName)

        val citicAmex = bins.lookup("377138123456789")
        assertEquals("中信银行", citicAmex?.bin?.bankName)

        val cgbAmex = bins.lookup("370330123456789")
        assertEquals("广发银行", cgbAmex?.bin?.bankName)
        assertEquals("借记卡", cgbAmex?.bin?.cardTypeName)

        val pingAnAmex = bins.lookup("370129123456789")
        assertEquals("平安银行", pingAnAmex?.bin?.bankName)

        val bocMastercard = bins.lookup("5297741234567890")
        assertEquals("中国银行", bocMastercard?.bin?.bankName)
        assertEquals("借记卡", bocMastercard?.bin?.cardTypeName)

        val icbcMastercard = bins.lookup("5459011234567890")
        assertEquals("中国工商银行", icbcMastercard?.bin?.bankName)
        assertEquals("借记卡", icbcMastercard?.bin?.cardTypeName)

        assertEquals("招商银行", bins.lookup("5256121234567890")?.bin?.bankName)
    }
}
