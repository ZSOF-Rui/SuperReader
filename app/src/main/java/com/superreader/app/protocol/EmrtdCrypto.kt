package com.superreader.app.protocol

import java.security.MessageDigest
import java.security.SecureRandom
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

data class BacKeys(val kenc: ByteArray, val kmac: ByteArray)

// ICAO Doc 9303 Part 11: BAC key derivation, 3DES and ISO/IEC 9797-1 MAC algorithm 3.
object EmrtdCrypto {
    private val random = SecureRandom()
    private val zeroIv = ByteArray(8)
    private val mrzDate = DateTimeFormatter.ofPattern("yyMMdd", Locale.US)

    fun checkDigit(value: String): Char {
        val weights = intArrayOf(7, 3, 1)
        var sum = 0
        value.uppercase(Locale.US).forEachIndexed { index, char ->
            val digit = when {
                char in '0'..'9' -> char - '0'
                char in 'A'..'Z' -> char - 'A' + 10
                else -> 0
            }
            sum += digit * weights[index % weights.size]
        }
        return ('0' + (sum % 10))
    }

    fun mrzInformation(documentNumber: String, birthDate: LocalDate, expiryDate: LocalDate): String {
        val field = normalizeDocumentNumber(documentNumber)
        val birth = birthDate.format(mrzDate)
        val expiry = expiryDate.format(mrzDate)
        return buildString(24) {
            append(field).append(checkDigit(field))
            append(birth).append(checkDigit(birth))
            append(expiry).append(checkDigit(expiry))
        }
    }

    // The 2014/2016 card permits print a 30-character machine-readable code
    // whose core is the document number, then valid-until, then date of birth
    // — the reverse of the ICAO 9303 MRZ information order. Some permit chips
    // derive the BAC key from that printed order.
    fun permitMrzInformation(
        documentNumber: String,
        birthDate: LocalDate,
        expiryDate: LocalDate
    ): String {
        val field = normalizeDocumentNumber(documentNumber)
        val birth = birthDate.format(mrzDate)
        val expiry = expiryDate.format(mrzDate)
        return buildString(24) {
            append(field).append(checkDigit(field))
            append(expiry).append(checkDigit(expiry))
            append(birth).append(checkDigit(birth))
        }
    }

    private fun normalizeDocumentNumber(documentNumber: String): String =
        documentNumber.uppercase(Locale.US)
            .filter { it.isLetterOrDigit() || it == '<' }
            .padEnd(9, '<')
            .take(9)

    fun deriveBacKeys(mrzInfo: String): BacKeys {
        require(mrzInfo.length == 24) { "MRZ information must be 24 characters" }
        val seed = sha1(mrzInfo.toByteArray(Charsets.US_ASCII)).copyOfRange(0, 16)
        return BacKeys(
            kenc = adjustParity(sha1(seed + byteArrayOf(0, 0, 0, 1)).copyOfRange(0, 16)),
            kmac = adjustParity(sha1(seed + byteArrayOf(0, 0, 0, 2)).copyOfRange(0, 16))
        )
    }

    fun deriveSessionKeys(kIfd: ByteArray, kIcc: ByteArray): BacKeys {
        require(kIfd.size == 16 && kIcc.size == 16) { "Session seeds must be 16 bytes" }
        val seed = ByteArray(16) { index -> (kIfd[index].toInt() xor kIcc[index].toInt()).toByte() }
        return BacKeys(
            kenc = adjustParity(sha1(seed + byteArrayOf(0, 0, 0, 1)).copyOfRange(0, 16)),
            kmac = adjustParity(sha1(seed + byteArrayOf(0, 0, 0, 2)).copyOfRange(0, 16))
        )
    }

    // ICAO 9303 Part 11 Appendix D: set the DES parity bit so each key byte has odd parity.
    private fun adjustParity(key: ByteArray): ByteArray {
        for (index in key.indices) {
            val high = key[index].toInt() and 0xFE
            val ones = Integer.bitCount(high)
            key[index] = (high or if (ones % 2 == 0) 1 else 0).toByte()
        }
        return key
    }

    fun randomBytes(count: Int): ByteArray = ByteArray(count).also(random::nextBytes)

    fun tripleDesEncrypt(key: ByteArray, data: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("DESede/CBC/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(expandDesKey(key), "DESede"), IvParameterSpec(zeroIv))
        return cipher.doFinal(data)
    }

    fun tripleDesDecrypt(key: ByteArray, data: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("DESede/CBC/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(expandDesKey(key), "DESede"), IvParameterSpec(zeroIv))
        return cipher.doFinal(data)
    }

    fun pad(data: ByteArray): ByteArray {
        val padding = 8 - (data.size % 8)
        return data.copyOf(data.size + padding).also {
            it[data.size] = 0x80.toByte()
        }
    }

    fun unpad(data: ByteArray): ByteArray? {
        var index = data.lastIndex
        while (index >= 0 && data[index] == 0.toByte()) index--
        if (index < 0 || data[index] != 0x80.toByte()) return null
        return data.copyOf(index)
    }

    // ISO/IEC 9797-1 MAC algorithm 3 with padding method 2: DES-CBC with K1,
    // then decrypt the last block with K2 and encrypt it again with K1.
    fun mac(key: ByteArray, data: ByteArray): ByteArray {
        require(key.size >= 16) { "MAC key must contain K1 and K2" }
        val k1 = key.copyOfRange(0, 8)
        val k2 = key.copyOfRange(8, 16)
        var block = ByteArray(8)
        pad(data).asList().chunked(8).forEach { chunk ->
            val merged = ByteArray(8) { index -> (block[index].toInt() xor chunk[index].toInt()).toByte() }
            block = desEcb(k1, merged, encrypt = true)
        }
        return desEcb(k1, desEcb(k2, block, encrypt = false), encrypt = true)
    }

    private fun desEcb(key: ByteArray, data: ByteArray, encrypt: Boolean): ByteArray {
        val cipher = Cipher.getInstance("DES/ECB/NoPadding")
        val mode = if (encrypt) Cipher.ENCRYPT_MODE else Cipher.DECRYPT_MODE
        cipher.init(mode, SecretKeySpec(key, "DES"))
        return cipher.doFinal(data)
    }

    private fun expandDesKey(key: ByteArray): ByteArray {
        if (key.size >= 24) return key.copyOf(24)
        require(key.size >= 16) { "3DES key must be 16 or 24 bytes" }
        return key.copyOf(24).also { key.copyInto(it, 16, 0, 8) }
    }

    private fun sha1(data: ByteArray): ByteArray =
        MessageDigest.getInstance("SHA-1").digest(data)
}

data class BacResponse(val kIcc: ByteArray, val macVerified: Boolean)

// ICAO 9303 Part 11 §4.3.4.2: the EXTERNAL AUTHENTICATE response data is
// E_IC (32 bytes, 3DES-CBC with Kenc) followed by M_IC (8 bytes, ISO 9797-1
// MAC with Kmac). Some cards wrap the pair in a bare 0x40 TLV; some old
// implementations answer with plain 32-byte data, which is still accepted
// only after the challenge values inside it are verified.
object EmrtdBac {
    fun parseResponse(
        staticKeys: BacKeys,
        response: ByteArray,
        rndIcc: ByteArray,
        rndIfd: ByteArray
    ): BacResponse {
        val payload = unwrap(response)
            ?: throw EmrtdException(
                "证件认证响应格式异常（${response.size} 字节：${Hex.string(response)}）"
            )
        val eIc = payload.copyOfRange(0, 32)
        val plain = runCatching {
            EmrtdCrypto.tripleDesDecrypt(staticKeys.kenc, eIc)
        }.getOrNull()
        if (plain != null && matches(plain, rndIcc, rndIfd)) {
            val macVerified = payload.size >= 40 && MessageDigest.isEqual(
                EmrtdCrypto.mac(staticKeys.kmac, eIc),
                payload.copyOfRange(32, 40)
            )
            return BacResponse(plain.copyOfRange(16, 32), macVerified)
        }
        if (payload.size == 32 && matches(payload, rndIcc, rndIfd)) {
            return BacResponse(payload.copyOfRange(16, 32), false)
        }
        throw EmrtdException("证件认证挑战值不匹配，请重新贴证")
    }

    private fun unwrap(data: ByteArray): ByteArray? = when {
        data.size == 40 || data.size == 32 -> data
        data.size == 42 && data[0] == 0x40.toByte() && (data[1].toInt() and 0xFF) == 0x28 ->
            data.copyOfRange(2, 42)
        else -> runCatching { BerTlv.first(BerTlv.parse(data), 0x40) }
            .getOrNull()
            ?.takeIf { it.size == 40 || it.size == 32 }
    }

    private fun matches(plain: ByteArray, rndIcc: ByteArray, rndIfd: ByteArray): Boolean =
        plain.size >= 32 &&
            MessageDigest.isEqual(plain.copyOfRange(0, 8), rndIcc) &&
            MessageDigest.isEqual(plain.copyOfRange(8, 16), rndIfd)
}

class EmrtdSecureMessaging(private val keys: BacKeys, initialSsc: ByteArray) {
    private var ssc = initialSsc.copyOf(8)

    fun protect(command: ByteArray, expectedLength: Int? = null): ByteArray {
        require(command.size >= 4) { "Command header missing" }
        require(expectedLength == null || expectedLength in 1..0xFF) { "Le out of range" }
        val clearHeader = command.copyOfRange(0, 4)
        val clearData = if (command.size > 4) {
            val lc = command[4].toInt() and 0xFF
            require(lc > 0 && command.size >= 5 + lc) { "Command data length mismatch" }
            command.copyOfRange(5, 5 + lc)
        } else {
            ByteArray(0)
        }
        val do87 = if (clearData.isNotEmpty()) {
            val encrypted = EmrtdCrypto.tripleDesEncrypt(
                keys.kenc,
                EmrtdCrypto.pad(clearData)
            )
            tlv(0x87, byteArrayOf(0x01) + encrypted)
        } else {
            ByteArray(0)
        }
        val do97 = expectedLength?.let { tlv(0x97, byteArrayOf(it.toByte())) } ?: ByteArray(0)
        val maskedHeader = byteArrayOf(0x0C, clearHeader[1], clearHeader[2], clearHeader[3])
        // The MAC header is the four-byte APDU header padded to one DES block;
        // Lc itself is not part of the MAC input (ICAO 9303 Part 11).
        val do8e = tlv(
            0x8E,
            EmrtdCrypto.mac(
                keys.kmac,
                nextSsc() + EmrtdCrypto.pad(maskedHeader) + do87 + do97
            )
        )
        val bodyLength = do87.size + do97.size + do8e.size
        require(bodyLength <= 0xFF) { "Protected command too long" }
        val protectedHeader = byteArrayOf(
            0x0C,
            clearHeader[1],
            clearHeader[2],
            clearHeader[3],
            bodyLength.toByte()
        )
        return protectedHeader + do87 + do97 + do8e + byteArrayOf(0x00)
    }

    fun unprotect(response: ByteArray): SecureResponse {
        if (response.size < 12 ||
            response[response.size - 10] != 0x8E.toByte() ||
            response[response.size - 9] != 0x08.toByte()
        ) {
            throw EmrtdException("安全报文缺少 MAC（DO8E）")
        }
        val do8eValue = response.copyOfRange(response.size - 8, response.size)
        val prefix = response.copyOfRange(0, response.size - 10)
        val nodes = BerTlv.parse(prefix)
        val do87 = BerTlv.walk(nodes).firstOrNull { it.tag == 0x87 }
        val do85 = BerTlv.walk(nodes).firstOrNull { it.tag == 0x85 }
        val do99 = BerTlv.walk(nodes).firstOrNull { it.tag == 0x99 }
            ?: throw EmrtdException("安全报文缺少状态（DO99）")

        val expected = EmrtdCrypto.mac(keys.kmac, nextSsc() + prefix)
        if (!MessageDigest.isEqual(expected, do8eValue)) {
            throw EmrtdException("证件响应 MAC 校验失败，数据可能被篡改")
        }

        val status = if (do99.value.size == 2) {
            ((do99.value[0].toInt() and 0xFF) shl 8) or (do99.value[1].toInt() and 0xFF)
        } else 0x9000

        val data = when {
            do87 != null -> {
                val encrypted = if (do87.value.firstOrNull()?.toInt() == 0x01) {
                    do87.value.copyOfRange(1, do87.value.size)
                } else {
                    do87.value
                }
                EmrtdCrypto.unpad(EmrtdCrypto.tripleDesDecrypt(keys.kenc, encrypted))
                    ?: throw EmrtdException("证件安全报文填充异常")
            }
            do85 != null -> do85.value
            else -> ByteArray(0)
        }
        return SecureResponse(data, status)
    }

    private fun nextSsc(): ByteArray {
        for (index in ssc.lastIndex downTo 0) {
            ssc[index] = (ssc[index] + 1).toByte()
            if (ssc[index] != 0.toByte()) break
        }
        return ssc.copyOf()
    }

    private fun tlv(tag: Int, value: ByteArray): ByteArray {
        val header = if (value.size < 0x80) {
            byteArrayOf(tag.toByte(), value.size.toByte())
        } else {
            byteArrayOf(tag.toByte(), 0x81.toByte(), value.size.toByte())
        }
        return header + value
    }
}

data class SecureResponse(val data: ByteArray, val status: Int)

open class EmrtdException(message: String, cause: Throwable? = null) : Exception(message, cause)
