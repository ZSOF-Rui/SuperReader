package com.superreader.app.data

import android.content.Context
import java.io.Reader

data class BankBin(
    val prefix: String,
    val bankName: String,
    val typeCode: String,
    val cardTypeName: String,
    val expectedLength: Int?,
    val productName: String? = null,
    val cardLevel: String? = null,
    val brand: String? = null,
    val countryCode: String? = null,
    val countryName: String? = null,
    val global: Boolean = false
)

data class BankBinMatch(
    val bin: BankBin,
    val ambiguous: Boolean = false
)

internal data class ProductKey(val prefix: String, val bankName: String)

internal data class ProductInfo(val name: String, val level: String? = null)

class BankBins private constructor(
    private val byLength: Map<Int, Map<String, List<BankBin>>>,
    private val global: GlobalBankBins? = null
) {
    fun lookup(pan: String?): BankBinMatch? = lookupLocal(pan) ?: global?.lookup(pan)

    private fun lookupLocal(pan: String?): BankBinMatch? {
        val digits = pan.orEmpty().filter { it in '0'..'9' }
        if (digits.length < MIN_PREFIX) return null
        for (length in minOf(MAX_PREFIX, digits.length) downTo MIN_PREFIX) {
            val candidates = byLength[length]?.get(digits.substring(0, length)) ?: continue
            return choose(candidates, digits.length)
        }
        return null
    }

    private fun choose(candidates: List<BankBin>, panLength: Int): BankBinMatch {
        if (candidates.size == 1) return BankBinMatch(candidates.first())
        val exact = candidates.filter { it.expectedLength == panLength }
        val chosen = exact.singleOrNull() ?: exact.firstOrNull() ?: candidates.first()
        return BankBinMatch(chosen, ambiguous = exact.size != 1)
    }

    internal fun withProductNames(products: Map<ProductKey, ProductInfo>): BankBins {
        if (products.isEmpty()) return this
        val table = byLength.mapValues { (_, byPrefix) ->
            byPrefix.mapValues { (prefix, bins) ->
                bins.map { bin ->
                    products[ProductKey(prefix, bin.bankName)]?.let { product ->
                        bin.copy(
                            productName = product.name,
                            cardLevel = product.level ?: bin.cardLevel
                        )
                    } ?: bin
                }
            }
        }
        return BankBins(table, global)
    }

    internal fun withGlobal(table: GlobalBankBins?): BankBins =
        if (table == null) this else BankBins(byLength, table)

    companion object {
        private const val ASSET = "data/bank_bins.tsv"
        private const val PRODUCT_ASSET = "data/bank_products.tsv"
        private const val MIN_PREFIX = 4
        private const val MAX_PREFIX = 10

        @Volatile
        private var cachedBase: BankBins? = null

        @Volatile
        private var cachedWithProducts: BankBins? = null

        @Volatile
        private var cachedGlobal: BankBins? = null
        private val lock = Any()

        fun fromAssets(
            context: Context,
            includeProductNames: Boolean = false,
            includeGlobal: Boolean = false
        ): BankBins {
            val cache = when {
                includeGlobal -> cachedGlobal
                includeProductNames -> cachedWithProducts
                else -> cachedBase
            }
            cache?.let { return it }
            synchronized(lock) {
                val current = when {
                    includeGlobal -> cachedGlobal
                    includeProductNames -> cachedWithProducts
                    else -> cachedBase
                }
                current?.let { return it }
                val loaded = runCatching {
                    val base = context.assets.open(ASSET).bufferedReader(Charsets.UTF_8).use(::parse)
                    val named = if (includeProductNames) {
                        val products = context.assets.open(PRODUCT_ASSET)
                            .bufferedReader(Charsets.UTF_8)
                            .use(::parseProductNames)
                        base.withProductNames(products)
                    } else {
                        base
                    }
                    if (includeGlobal) {
                        val global = runCatching { GlobalBankBins.fromAssets(context) }.getOrNull()
                        named.withGlobal(global)
                    } else {
                        named
                    }
                }.getOrDefault(empty())
                when {
                    includeGlobal -> cachedGlobal = loaded
                    includeProductNames -> cachedWithProducts = loaded
                    else -> cachedBase = loaded
                }
                return loaded
            }
        }

        fun empty(): BankBins = BankBins(emptyMap())

        fun parse(reader: Reader): BankBins {
            val table = mutableMapOf<Int, MutableMap<String, MutableList<BankBin>>>()
            reader.buffered().forEachLine { raw ->
                val line = raw.trim()
                if (line.isEmpty() || line.startsWith("#")) return@forEachLine
                val parts = raw.trimEnd('\r').split('\t')
                if (parts.size < 5) return@forEachLine
                val prefix = parts[0].trim()
                if (prefix.length !in MIN_PREFIX..MAX_PREFIX || prefix.any { it !in '0'..'9' }) {
                    return@forEachLine
                }
                val bankName = parts[1].trim()
                if (bankName.isEmpty()) return@forEachLine
                val typeCode = parts[2].trim()
                val cardTypeName = parts[3].trim().ifBlank { typeCode }
                val expectedLength = parts[4].trim().toIntOrNull()?.takeIf { it in 12..19 }
                val productName = parts.getOrNull(5)?.trim()?.takeIf { it.isNotEmpty() }
                val bin = BankBin(prefix, bankName, typeCode, cardTypeName, expectedLength, productName)
                table.getOrPut(prefix.length) { mutableMapOf() }
                    .getOrPut(prefix) { mutableListOf() }
                    .add(bin)
            }
            return BankBins(table)
        }

        internal fun parseProductNames(reader: Reader): Map<ProductKey, ProductInfo> {
            val products = mutableMapOf<ProductKey, ProductInfo>()
            reader.buffered().forEachLine { raw ->
                val line = raw.trim()
                if (line.isEmpty() || line.startsWith("#")) return@forEachLine
                val parts = raw.trimEnd('\r').split('\t')
                if (parts.size < 3) return@forEachLine
                val prefix = parts[0].trim()
                if (prefix.length !in MIN_PREFIX..MAX_PREFIX || prefix.any { it !in '0'..'9' }) {
                    return@forEachLine
                }
                val bankName = parts[1].trim()
                val productName = parts[2].trim()
                if (productName.isEmpty()) return@forEachLine
                val level = parts.getOrNull(3)?.trim()?.takeIf { it.isNotEmpty() }
                products[ProductKey(prefix, bankName)] = ProductInfo(productName, level)
            }
            return products
        }
    }
}
