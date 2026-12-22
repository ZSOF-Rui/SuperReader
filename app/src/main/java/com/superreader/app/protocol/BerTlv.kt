package com.superreader.app.protocol

data class TlvNode(
    val tag: Int,
    val value: ByteArray,
    val children: List<TlvNode> = emptyList(),
    val raw: ByteArray = ByteArray(0)
) {
    val isConstructed: Boolean get() = children.isNotEmpty() || (tag and 0x20) != 0
}

data class DolEntry(val tag: Int, val length: Int, val offset: Int)

object BerTlv {
    private const val MAX_DEPTH = 8

    fun parse(data: ByteArray): List<TlvNode> {
        val out = mutableListOf<TlvNode>()
        var index = 0
        while (index < data.size) {
            val parsed = parseOne(data, index, 0) ?: break
            out += parsed.first
            index = parsed.second
        }
        return out
    }

    private fun parseOne(data: ByteArray, start: Int, depth: Int): Pair<TlvNode, Int>? {
        if (start + 2 > data.size || depth > MAX_DEPTH) return null
        var index = start
        val first = data[index].toInt() and 0xFF
        var tag = first
        index++
        if ((first and 0x1F) == 0x1F) {
            var count = 1
            while (index < data.size && count < 4) {
                val b = data[index].toInt() and 0xFF
                tag = (tag shl 8) or b
                index++
                count++
                if ((b and 0x80) == 0) break
            }
        }
        if (index >= data.size) return null
        val lengthByte = data[index].toInt() and 0xFF
        index++
        val length: Int
        if (lengthByte < 0x80) {
            length = lengthByte
        } else {
            val count = lengthByte and 0x7F
            if (count == 0 || count > 3 || index + count > data.size) return null
            var value = 0
            repeat(count) {
                value = (value shl 8) or (data[index].toInt() and 0xFF)
                index++
            }
            length = value
        }
        if (length < 0 || index + length > data.size) return null
        val value = data.copyOfRange(index, index + length)
        val rawEnd = index + length
        val constructed = (first and 0x20) != 0
        val children = if (constructed && value.isNotEmpty()) parse(value) else emptyList()
        return TlvNode(tag, value, children, data.copyOfRange(start, rawEnd)) to rawEnd
    }

    fun walk(nodes: List<TlvNode>): List<TlvNode> {
        val out = mutableListOf<TlvNode>()
        fun visit(list: List<TlvNode>) {
            for (node in list) {
                out += node
                if (node.children.isNotEmpty()) visit(node.children)
            }
        }
        visit(nodes)
        return out
    }

    fun values(nodes: List<TlvNode>): Map<Int, List<ByteArray>> {
        val out = linkedMapOf<Int, MutableList<ByteArray>>()
        for (node in walk(nodes)) {
            out.getOrPut(node.tag) { mutableListOf() }.add(node.value)
        }
        return out
    }

    fun first(nodes: List<TlvNode>, tag: Int): ByteArray? =
        walk(nodes).firstOrNull { it.tag == tag }?.value

    fun firstText(nodes: List<TlvNode>, tag: Int): String? {
        val value = first(nodes, tag) ?: return null
        val byBcd = Hex.bcdOrNull(value)
        if (byBcd != null && byBcd.length >= 2) return byBcd
        return Hex.ascii(value).takeIf { it.isNotBlank() }
    }

    fun firstHex(nodes: List<TlvNode>, tag: Int): String? = first(nodes, tag)?.let(Hex::string)

    fun parseDol(data: ByteArray): List<DolEntry>? {
        val out = mutableListOf<DolEntry>()
        var index = 0
        var offset = 0
        while (index < data.size) {
            val first = data[index].toInt() and 0xFF
            index++
            var tag = first
            if ((first and 0x1F) == 0x1F) {
                while (index < data.size) {
                    val b = data[index].toInt() and 0xFF
                    tag = (tag shl 8) or b
                    index++
                    if ((b and 0x80) == 0) break
                }
            }
            if (index >= data.size) return null
            val length = data[index].toInt() and 0xFF
            index++
            if (length > 0x7F) return null
            out += DolEntry(tag, length, offset)
            offset += length
        }
        return out.takeIf { it.isNotEmpty() }
    }

    fun decodeDol(format: ByteArray, value: ByteArray): Map<Int, ByteArray>? {
        val dol = parseDol(format) ?: return null
        if (dol.sumOf { it.length } != value.size) return null
        val out = linkedMapOf<Int, ByteArray>()
        for (entry in dol) {
            if (entry.offset + entry.length > value.size) return null
            out[entry.tag] = value.copyOfRange(entry.offset, entry.offset + entry.length)
        }
        return out
    }

    fun tagString(tag: Int): String {
        if (tag <= 0xFF) return String.format("%02X", tag)
        if (tag <= 0xFFFF) return String.format("%04X", tag)
        if (tag <= 0xFFFFFF) return String.format("%06X", tag)
        return String.format("%08X", tag)
    }
}
