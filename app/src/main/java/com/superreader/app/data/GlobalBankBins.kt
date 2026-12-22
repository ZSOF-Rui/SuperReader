package com.superreader.app.data

import android.content.Context
import java.io.Reader

class GlobalBankBins private constructor(
    private val bins: IntArray,
    private val metaRefs: IntArray,
    private val metas: List<BankBin>
) {
    fun lookup(pan: String?): BankBinMatch? {
        val digits = pan.orEmpty().filter { it in '0'..'9' }
        if (digits.length < PREFIX_LENGTH) return null
        val key = digits.substring(0, PREFIX_LENGTH).toIntOrNull() ?: return null
        val index = bins.binarySearch(key)
        if (index < 0) return null
        val raw = metaRefs[index]
        val ambiguous = raw < 0
        val meta = metas.getOrNull((if (ambiguous) -raw else raw) - 1) ?: return null
        return BankBinMatch(
            meta.copy(
                prefix = key.toString().padStart(PREFIX_LENGTH, '0'),
                global = true
            ),
            ambiguous = ambiguous
        )
    }

    companion object {
        private const val PREFIX_LENGTH = 6
        private const val META_ASSET = "data/bank_bins_global_meta.tsv"
        private const val MAP_ASSET = "data/bank_bins_global.tsv"

        fun fromAssets(context: Context): GlobalBankBins {
            val metas = context.assets.open(META_ASSET).bufferedReader(Charsets.UTF_8)
                .use(::parseMeta)
            val (bins, refs) = context.assets.open(MAP_ASSET).bufferedReader(Charsets.UTF_8)
                .use { parseMap(it, metas.size) }
            return GlobalBankBins(bins, refs, metas)
        }

        fun parse(metaReader: Reader, mapReader: Reader): GlobalBankBins {
            val metas = parseMeta(metaReader)
            val (bins, refs) = parseMap(mapReader, metas.size)
            return GlobalBankBins(bins, refs, metas)
        }

        private fun parseMeta(reader: Reader): List<BankBin> {
            val metas = mutableListOf<BankBin>()
            reader.buffered().forEachLine { raw ->
                val line = raw.trim()
                if (line.isEmpty() || line.startsWith("#")) return@forEachLine
                val p = line.split('\t')
                if (p.size < 8) return@forEachLine
                val id = p[0].toIntOrNull() ?: return@forEachLine
                if (id != metas.size + 1) return@forEachLine
                val bankName = p[1].trim()
                if (bankName.isEmpty()) return@forEachLine
                val typeCode = p[2].trim()
                metas += BankBin(
                    prefix = "",
                    bankName = bankName,
                    typeCode = typeCode,
                    cardTypeName = p[3].trim().ifBlank { typeCode },
                    expectedLength = null,
                    cardLevel = p[4].trim().ifBlank { null },
                    brand = p[5].trim().ifBlank { null },
                    countryCode = p[6].trim().ifBlank { null },
                    countryName = p[7].trim().ifBlank { null },
                    global = true
                )
            }
            return metas
        }

        private fun parseMap(reader: Reader, metaCount: Int): Pair<IntArray, IntArray> {
            var bins = IntArray(4096)
            var refs = IntArray(4096)
            var size = 0
            reader.buffered().forEachLine { raw ->
                val line = raw.trim()
                if (line.isEmpty() || line.startsWith("#")) return@forEachLine
                val p = line.split('\t')
                if (p.size < 2) return@forEachLine
                val key = p[0].toIntOrNull() ?: return@forEachLine
                val ref = p[1].toIntOrNull() ?: return@forEachLine
                if (ref == 0 || kotlin.math.abs(ref) > metaCount) return@forEachLine
                if (size > 0 && key <= bins[size - 1]) return@forEachLine
                if (size == bins.size) {
                    bins = bins.copyOf(bins.size * 2)
                    refs = refs.copyOf(refs.size * 2)
                }
                bins[size] = key
                refs[size] = ref
                size++
            }
            return bins.copyOf(size) to refs.copyOf(size)
        }
    }
}
