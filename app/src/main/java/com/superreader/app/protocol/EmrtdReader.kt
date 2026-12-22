package com.superreader.app.protocol

import com.superreader.app.model.CardApplication
import com.superreader.app.model.CardCategory
import com.superreader.app.model.CardField
import com.superreader.app.model.CardIdentity
import com.superreader.app.model.CardProtocol
import com.superreader.app.model.CardStatus
import com.superreader.app.model.DocumentInput
import com.superreader.app.model.DocumentKind
import com.superreader.app.model.statusFor
import java.time.LocalDate
import java.util.Locale

class EmrtdReader(
    private val channel: ApduChannel,
    private val session: ReadSession
) {
    fun detect(): Boolean {
        if (!selectApplication()) return false
        session.addApplication(
            CardApplication(
                aid = AID,
                label = "电子机读旅行证件（eMRTD）",
                protocol = CardProtocol.EMRTD,
                note = "检测到 ICAO 9303 证件应用；需要输入证件号码、出生日期与有效期后才能读取机读区。"
            )
        )
        return true
    }

    // Returns false only when the eMRTD application is absent. If the application is
    // present but BAC fails, the failure is recorded and the exception is rethrown so
    // the caller does not fall back to payment/transit readers.
    fun read(input: DocumentInput): Boolean {
        if (!selectApplication()) return false
        try {
            val identity = readDocument(input)
            session.setDocumentIdentity(identity)
            session.markDocument()
            return true
        } catch (failure: Throwable) {
            val message = failure.message ?: failure.javaClass.simpleName
            session.setDocumentIdentity(failureIdentity(message))
            session.markDocument()
            session.warnOnce("证件读取失败：$message")
            session.addApplication(
                CardApplication(
                    aid = AID,
                    label = "电子机读旅行证件（eMRTD）",
                    protocol = CardProtocol.EMRTD,
                    note = "读取失败：$message"
                )
            )
            throw failure
        }
    }

    private fun readDocument(input: DocumentInput): CardIdentity {
        val birthDate = parseIsoDate(input.birthDate, "出生日期")
        val expiryDate = parseIsoDate(input.expiryDate, "有效期")
        val standardInfo = EmrtdCrypto.mrzInformation(input.documentNumber, birthDate, expiryDate)
        val permitInfo = EmrtdCrypto.permitMrzInformation(
            input.documentNumber,
            birthDate,
            expiryDate
        )
        // Passports use the ICAO order. Card permits print their access code
        // as number + valid-until + birth, so try that order first for them.
        val attempts = when (input.kind) {
            DocumentKind.HK_MACAO, DocumentKind.TAIWAN,
            DocumentKind.HOME_RETURN, DocumentKind.TAIWAN_COMPATRIOT -> listOf(
                permitInfo to true,
                standardInfo to false
            )
            else -> listOf(
                standardInfo to false,
                permitInfo to true
            )
        }
        var secure: EmrtdSecureMessaging? = null
        var usedPermitOrder = false
        var lastFailure: Throwable? = null
        var rejectedOrders = 0
        for ((index, attempt) in attempts.withIndex()) {
            val (info, permitOrder) = attempt
            try {
                secure = authenticate(info)
                usedPermitOrder = permitOrder
                break
            } catch (failure: EmrtdBacException) {
                lastFailure = failure
                rejectedOrders++
                if (index < attempts.lastIndex) runCatching { selectApplication() }
            }
        }
        val active = secure ?: run {
            val failure = lastFailure ?: EmrtdException("BAC 认证失败")
            if (rejectedOrders > 1) {
                throw EmrtdException("${failure.message}（已尝试两种机读码密钥顺序）", failure)
            }
            throw failure
        }
        if (usedPermitOrder) {
            session.warnOnce("已按通行证机读码顺序（号码 + 有效期 + 出生日期）完成 BAC 认证。")
        }

        val dg1 = readFile(active, EF_DG1.toInt(), "EF.DG1", maxSize = 4096)
        val dg1Content = parseDg1(dg1)
        val rawHex = Hex.string(dg1)
        session.addRawHex(AID, CardProtocol.EMRTD, 1, 1, rawHex, "EF.DG1 机读区")
        val photo = readPhoto(secure)
        photo.bytes?.let(session::setDocumentPhoto)
        photo.error?.let(session::warnOnce)
        val mrz = when (dg1Content) {
            is Dg1Content.Mrz -> dg1Content.document
            is Dg1Content.Raw -> return buildRawIdentity(
                input,
                dg1Content,
                dg1.size,
                photo,
                readAdditionalName(active)
            )
        }
        val kind = EmrtdMrz.inferKind(
            input.kind,
            mrz.documentCode,
            mrz.issuingState,
            mrz.documentNumber,
            mrz.format
        )
        if (input.kind != DocumentKind.AUTO && kind != input.kind) {
            session.warnOnce("所选证件类型与芯片机读区不一致，已按芯片内容显示。")
        }
        if (!mrz.checkDigitsValid) {
            session.warnOnce("机读区校验位不完全匹配，显示内容以芯片原文为准。")
        }
        if (mrz.birthDate == null || mrz.expiryDate == null) {
            session.warnOnce("机读区日期字段无法解析，已保留原始机读码。")
        }
        val country = EmrtdMrz.countryName(mrz.issuingState)
        val additionalName = if (mrz.format == MrzFormat.CN_CARD ||
            mrz.format == MrzFormat.CN_HOME_RETURN ||
            mrz.format == MrzFormat.CN_TAIWAN
        ) {
            readAdditionalName(active)
        } else {
            null
        }
        val identity = buildIdentity(mrz, kind, country, photo, additionalName)
        session.addApplication(
            CardApplication(
                aid = AID,
                label = "电子机读旅行证件（eMRTD）",
                protocol = CardProtocol.EMRTD,
                fields = buildList {
                    add(CardField("机读区格式", EmrtdMrz.formatLabel(mrz)))
                    add(CardField("访问控制", "BAC · 3DES · ISO 9797-1 MAC"))
                    add(CardField("读取文件", fileList(photo), mono = true))
                    photo.bytes?.let { add(CardField("证件照", "EF.DG2 · ${it.size / 1024} KB · ${photo.format}")) }
                },
                note = "已通过 BAC 建立安全通道，读取机读区与证件照。"
            )
        )
        return identity
    }

    private fun buildIdentity(
        mrz: MrzDocument,
        kind: DocumentKind,
        country: String,
        photo: PhotoResult,
        additionalName: String? = null
    ): CardIdentity {
        val chinesePermit = mrz.format == MrzFormat.CN_CARD ||
            mrz.format == MrzFormat.CN_HOME_RETURN ||
            mrz.format == MrzFormat.CN_TAIWAN
        val issuer = when {
            chinesePermit -> "中华人民共和国出入境管理局"
            mrz.issuingState.uppercase(Locale.US) == "CHN" -> "中华人民共和国国家移民管理局"
            else -> "$country 签发机关"
        }
        val validTo = mrz.expiryDate?.toString()
        val formatLabel = EmrtdMrz.formatLabel(mrz)
        val fields = buildList {
            add(CardField("证件类型", documentKindLabel(kind, mrz.documentCode)))
            if (mrz.surname.isNotBlank()) add(CardField("姓", mrz.surname))
            if (mrz.givenNames.isNotBlank()) add(CardField("名", mrz.givenNames))
            additionalName
                ?.takeIf { it.isNotBlank() && !it.equals(mrz.fullName, ignoreCase = true) }
                ?.let { add(CardField("姓名（芯片）", it)) }
            add(CardField("性别", mrz.sexDisplay))
            mrz.birthDate?.let { add(CardField("出生日期", Hex.prettyDate(it.toString()).orEmpty())) }
            add(CardField("国籍", EmrtdMrz.countryName(mrz.nationality)))
            add(CardField("签发国/地区", country))
            mrz.personalNumber?.let { add(CardField("个人编号", it, mono = true)) }
            add(CardField("机读区格式", formatLabel))
            add(
                CardField(
                    "校验位",
                    if (mrz.checkDigitsValid) "文件内校验位正确" else "部分校验位不匹配"
                )
            )
            add(CardField("访问控制", "BAC（3DES + ISO 9797-1 MAC）"))
            add(CardField("读取文件", fileList(photo), mono = true))
            photo.bytes?.let {
                add(CardField("证件照", "EF.DG2 · ${it.size / 1024} KB · ${photo.format}"))
            }
            mrz.lines.forEachIndexed { index, line ->
                val label = when (mrz.format) {
                    MrzFormat.CN_CARD -> when (index) {
                        0 -> "机读区 1（证件码）"
                        1 -> "机读区 2（姓名）"
                        else -> "机读区 3（芯片附加）"
                    }
                    MrzFormat.CN_HOME_RETURN, MrzFormat.CN_TAIWAN -> when (index) {
                        0 -> "机读区 1（号码与日期）"
                        1 -> "机读区 2（姓名内码）"
                        else -> "机读区 3（拉丁姓名）"
                    }
                    else -> "机读区 ${index + 1}"
                }
                add(CardField(label, line, mono = true))
            }
        }
        return CardIdentity(
            title = EmrtdMrz.title(kind, mrz.issuingState),
            subtitle = if (chinesePermit) {
                "${country}签发 · $formatLabel"
            } else {
                "${country}签发 · ICAO 9303 ${mrz.format.display}"
            },
            category = CardCategory.DOCUMENT,
            number = mrz.documentNumber,
            numberLabel = "证件号码",
            numberSensitive = true,
            issuer = issuer,
            city = null,
            province = null,
            validFrom = null,
            validTo = validTo,
            cardType = documentKindLabel(kind, mrz.documentCode),
            status = statusFor(validTo),
            protocols = listOf(CardProtocol.EMRTD),
            country = country,
            note = when (mrz.format) {
                MrzFormat.CN_CARD ->
                    "读取芯片内 EF.DG1 机读区与 EF.DG2 证件照；机读区不包含性别字段，性别以证面视读区为准；指纹与签发记录需要扩展访问控制，不在读取范围内。"
                MrzFormat.CN_HOME_RETURN, MrzFormat.CN_TAIWAN ->
                    "读取芯片内 EF.DG1 机读区与 EF.DG2 证件照；机读区 2 为姓名内码，界面显示机读区 3 的拉丁姓名与芯片姓名；指纹与签发记录需要扩展访问控制，不在读取范围内。"
                else ->
                    "读取芯片内 EF.DG1 机读区与 EF.DG2 证件照；指纹与签发记录需要扩展访问控制，不在读取范围内。"
            },
            fields = fields
        )
    }

    private fun documentKindLabel(kind: DocumentKind, documentCode: String): String = when (kind) {
        DocumentKind.PASSPORT -> "电子护照"
        DocumentKind.HK_MACAO -> "电子往来港澳通行证"
        DocumentKind.TAIWAN -> "电子往来台湾通行证"
        DocumentKind.HOME_RETURN -> "电子港澳居民来往内地通行证"
        DocumentKind.TAIWAN_COMPATRIOT -> "电子台湾居民来往大陆通行证"
        DocumentKind.AUTO -> when {
            documentCode.startsWith("P") -> "电子护照"
            documentCode == "CR" -> "港澳居民来往内地通行证"
            documentCode == "CT" -> "台湾居民来往大陆通行证"
            else -> "电子机读证件"
        }
    }

    private fun buildRawIdentity(
        input: DocumentInput,
        content: Dg1Content.Raw,
        dg1Size: Int,
        photo: PhotoResult,
        additionalName: String?
    ): CardIdentity {
        session.warnOnce("该证件机读区不是标准 ICAO 文本格式，已按输入的证件信息显示。")
        val number = input.documentNumber.uppercase(Locale.US)
        val rawText = content.text.ifBlank { "（空）" }
        val identity = CardIdentity(
            title = rawDocumentTitle(input.kind),
            subtitle = "ICAO 9303 · DG1 非标准机读区",
            category = CardCategory.DOCUMENT,
            number = number,
            numberLabel = "证件号码",
            numberSensitive = true,
            issuer = "中华人民共和国国家移民管理局",
            status = statusFor(input.expiryDate),
            protocols = listOf(CardProtocol.EMRTD),
            country = "中国",
            note = "证件机读区未采用标准 MRZ 格式；证面信息取自用户输入，芯片原文见「机读区原文」。",
            fields = buildList {
                add(CardField("证件类型", documentKindLabel(input.kind, "")))
                additionalName?.takeIf { it.isNotBlank() }?.let { add(CardField("姓名", it)) }
                add(CardField("证件号码", number, mono = true))
                input.birthDate.takeIf { it.isNotBlank() }?.let {
                    add(CardField("出生日期", Hex.prettyDate(it) ?: it))
                }
                input.expiryDate.takeIf { it.isNotBlank() }?.let {
                    add(CardField("有效期至", Hex.prettyDate(it) ?: it))
                }
                add(CardField("机读区长度", "${content.text.length} 字符 · DG1 $dg1Size 字节"))
                add(CardField("机读区原文", rawText, mono = true))
                add(CardField("访问控制", "BAC（3DES + ISO 9797-1 MAC）"))
                add(CardField("读取文件", fileList(photo), mono = true))
                photo.bytes?.let {
                    add(CardField("证件照", "EF.DG2 · ${it.size / 1024} KB · ${photo.format}"))
                }
            }
        )
        session.addApplication(
            CardApplication(
                aid = AID,
                label = "电子机读旅行证件（eMRTD）",
                protocol = CardProtocol.EMRTD,
                fields = listOf(
                    CardField("机读区格式", "非标准 DG1"),
                    CardField("访问控制", "BAC · 3DES · ISO 9797-1 MAC"),
                    CardField("读取文件", fileList(photo), mono = true)
                ) + listOfNotNull(
                    photo.bytes?.let { CardField("证件照", "EF.DG2 · ${it.size / 1024} KB · ${photo.format}") }
                ),
                note = "已通过 BAC 建立安全通道；DG1 不是标准机读区，已按输入信息显示。"
            )
        )
        return identity
    }

    private fun rawDocumentTitle(kind: DocumentKind): String = when (kind) {
        DocumentKind.PASSPORT -> "中华人民共和国护照"
        DocumentKind.HK_MACAO -> "往来港澳通行证"
        DocumentKind.TAIWAN -> "往来台湾通行证"
        DocumentKind.HOME_RETURN -> "港澳居民来往内地通行证"
        DocumentKind.TAIWAN_COMPATRIOT -> "台湾居民来往大陆通行证"
        DocumentKind.AUTO -> "电子机读证件"
    }

    private fun selectApplication(): Boolean {
        var lastSw = 0
        var lastError = 0
        for (p2 in intArrayOf(0x0C, 0x00)) {
            val command = byteArrayOf(
                0x00, 0xA4.toByte(), 0x04, p2.toByte(), 0x07
            ) + Hex.bytes(AID) + byteArrayOf(0x00)
            val response = channel.transceiveRaw(command, "选择 eMRTD 应用")
            lastSw = response.sw
            when (response.sw) {
                0x9000 -> return true
                0x6A82, 0x6A81, 0x6A88, 0x6A86 -> Unit
                else -> lastError = response.sw
            }
        }
        if (lastError != 0) throw swFailure(lastError, "选择电子证件应用")
        return when (lastSw) {
            0x6A82, 0x6A81, 0x6A88, 0x6A86 -> false
            else -> false
        }
    }

    private fun getChallenge(): ByteArray {
        val response = channel.transceiveRaw(
            byteArrayOf(0x00, 0x84.toByte(), 0x00, 0x00, 0x08),
            "GET CHALLENGE"
        )
        if (!response.ok || response.data.size != 8) {
            throw swFailure(response.sw, "获取证件挑战值")
        }
        return response.data
    }

    private fun authenticate(mrzInfo: String): EmrtdSecureMessaging {
        val staticKeys = EmrtdCrypto.deriveBacKeys(mrzInfo)
        val rndIcc = getChallenge()
        val rndIfd = EmrtdCrypto.randomBytes(8)
        val kIfd = EmrtdCrypto.randomBytes(16)
        val eIfd = EmrtdCrypto.tripleDesEncrypt(
            staticKeys.kenc,
            rndIfd + rndIcc + kIfd
        )
        val mIfd = EmrtdCrypto.mac(staticKeys.kmac, eIfd)
        val authResponse = sendExternalAuthenticate(eIfd, mIfd)
        if (isBacKeyRejection(authResponse.sw)) {
            throw EmrtdBacException(
                "BAC 认证失败（SW ${String.format(Locale.US, "%04X", authResponse.sw)}）：" +
                    "证件号码、出生日期或有效期与芯片记录不一致，请对照证面重新核对后贴证"
            )
        }
        if (authResponse.sw == 0x6982) {
            throw EmrtdBacException("证件安全状态不满足（SW 6982），请重新贴证")
        }
        if (!authResponse.ok) throw swFailure(authResponse.sw, "BAC 认证")

        val parsed = EmrtdBac.parseResponse(staticKeys, authResponse.data, rndIcc, rndIfd)
        if (!parsed.macVerified) {
            session.warnOnce("证件认证响应未带可校验的 M_IC，已按挑战值校验继续。")
        }
        val sessionKeys = EmrtdCrypto.deriveSessionKeys(kIfd, parsed.kIcc)
        val initialSsc = rndIcc.copyOfRange(4, 8) + rndIfd.copyOfRange(4, 8)
        return EmrtdSecureMessaging(sessionKeys, initialSsc)
    }

    private fun sendExternalAuthenticate(eIfd: ByteArray, mIfd: ByteArray): ApduResponse {
        val body = eIfd + mIfd
        val response = channel.transceiveRaw(
            byteArrayOf(0x00, 0x82.toByte(), 0x00, 0x00, 0x28) + body + byteArrayOf(0x28),
            "EXTERNAL AUTHENTICATE（BAC）"
        )
        if (response.ok || isBacRejection(response.sw)) return response
        // Only a length rejection means the command itself was not evaluated;
        // resending a rejected authentication would burn another counted attempt.
        if (!isLengthRejection(response.sw)) return response
        // Chips that reject Le=0x28 during BAC accept the same command with Le=0.
        return channel.transceiveRaw(
            byteArrayOf(0x00, 0x82.toByte(), 0x00, 0x00, 0x28) + body + byteArrayOf(0x00),
            "EXTERNAL AUTHENTICATE（BAC，Le=0 重试）"
        )
    }

    private fun isBacKeyRejection(sw: Int): Boolean =
        sw == 0x6300 || sw == 0x6984

    private fun isBacRejection(sw: Int): Boolean =
        isBacKeyRejection(sw) || sw == 0x6982

    private fun isLengthRejection(sw: Int): Boolean =
        (sw ushr 8) == 0x6C || sw == 0x6700

    // Card permits without a TD1 record keep the holder's name in DG11.
    private fun readAdditionalName(secure: EmrtdSecureMessaging): String? {
        if (channel.remainingMs() < 2000) return null
        return runCatching {
            val file = readFile(secure, EF_DG11.toInt(), "EF.DG11", maxSize = 16 * 1024)
            val value = BerTlv.walk(BerTlv.parse(file))
                .firstOrNull { it.tag == 0x5F0E }
                ?.value
                ?: return@runCatching null
            String(value, Charsets.UTF_8).trim().takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    private fun readFile(
        secure: EmrtdSecureMessaging,
        fileId: Int,
        label: String,
        maxSize: Int
    ): ByteArray {
        selectFile(secure, fileId, label)
        val header = readBinary(secure, 0, 8, label)
        val total = tlvTotalLength(header)
            ?: throw EmrtdException("$label 文件头无法解析")
        if (total < 2 || total > maxSize) throw EmrtdException("$label 文件长度异常（$total 字节）")
        val output = ByteArray(total)
        var offset = 0
        while (offset < total) {
            if (channel.remainingMs() < 800) throw EmrtdException("$label 读取超时")
            val length = minOf(0xE0, total - offset)
            val chunk = readBinary(secure, offset, length, label)
            if (chunk.isEmpty()) break
            val copy = minOf(chunk.size, total - offset)
            chunk.copyInto(output, offset, 0, copy)
            offset += copy
        }
        if (offset < total) throw EmrtdException("$label 读取不完整")
        return output
    }

    private fun selectFile(secure: EmrtdSecureMessaging, fileId: Int, label: String) {
        val clear = byteArrayOf(
            0x00, 0xA4.toByte(), 0x02, 0x0C, 0x02,
            ((fileId ushr 8) and 0xFF).toByte(),
            (fileId and 0xFF).toByte()
        )
        val response = sendSecure(secure, clear, null, "选择 $label")
        if (response.status != 0x9000) throw swFailure(response.status, "选择 $label")
    }

    private fun readBinary(
        secure: EmrtdSecureMessaging,
        offset: Int,
        length: Int,
        label: String
    ): ByteArray {
        val clear = byteArrayOf(
            0x00,
            0xB0.toByte(),
            ((offset ushr 8) and 0xFF).toByte(),
            (offset and 0xFF).toByte()
        )
        val response = sendSecure(secure, clear, length, "读取 $label @$offset")
        if (response.status != 0x9000) throw swFailure(response.status, "读取 $label")
        return response.data
    }

    private fun readPhoto(secure: EmrtdSecureMessaging): PhotoResult {
        if (channel.remainingMs() < 3000) {
            return PhotoResult(null, null, "读取时间不足，证件照未读取")
        }
        return try {
            val file = readFile(secure, EF_DG2.toInt(), "EF.DG2", maxSize = 64 * 1024)
            val image = EmrtdPhoto.extract(file)
            if (image == null) {
                PhotoResult(null, null, "EF.DG2 中未找到可识别的照片数据")
            } else {
                PhotoResult(image.bytes, image.format, null)
            }
        } catch (failure: Throwable) {
            PhotoResult(
                null,
                null,
                "证件照读取失败：${failure.message ?: failure.javaClass.simpleName}"
            )
        }
    }

    private fun fileList(photo: PhotoResult): String = buildList {
        add("EF.DG1（0x0101）")
        if (photo.bytes != null) add("EF.DG2（0x0102）")
    }.joinToString(" · ")

    private fun sendSecure(
        secure: EmrtdSecureMessaging,
        clearCommand: ByteArray,
        expectedLength: Int?,
        note: String
    ): SecureResponse {
        val protectedCommand = secure.protect(clearCommand, expectedLength)
        val response = channel.transceiveRaw(protectedCommand, note)
        if (!response.ok) throw swFailure(response.sw, note)
        return secure.unprotect(response.data)
    }

    private fun parseDg1(file: ByteArray): Dg1Content {
        val nodes = BerTlv.parse(file)
        val mrzBytes = BerTlv.first(nodes, 0x5F1F)
            ?: throw EmrtdException("EF.DG1 中未找到机读区（5F1F）")
        val raw = String(mrzBytes, Charsets.US_ASCII).trimEnd('\u0000')
        val mrz = EmrtdMrz.parse(raw)
        return if (mrz != null) Dg1Content.Mrz(mrz) else Dg1Content.Raw(raw)
    }

    private fun tlvTotalLength(header: ByteArray): Int? {
        if (header.size < 2) return null
        val first = header[1].toInt() and 0xFF
        if (first < 0x80) return 2 + first
        val count = first and 0x7F
        if (count == 0 || count > 3 || header.size < 2 + count) return null
        var length = 0
        for (index in 0 until count) {
            length = (length shl 8) or (header[2 + index].toInt() and 0xFF)
        }
        return 2 + count + length
    }

    private fun parseIsoDate(value: String, label: String): LocalDate =
        runCatching { LocalDate.parse(value) }
            .getOrElse { throw EmrtdException("$label 应为 YYYY-MM-DD 格式") }

    private fun failureIdentity(message: String): CardIdentity = CardIdentity(
        title = "电子证件读取未完成",
        subtitle = "ICAO 9303 · BAC",
        category = CardCategory.DOCUMENT,
        number = null,
        numberLabel = "证件号码",
        issuer = null,
        status = CardStatus.UNKNOWN,
        protocols = listOf(CardProtocol.EMRTD),
        note = message,
        fields = listOf(CardField("访问控制", "BAC（3DES + ISO 9797-1 MAC）"))
    )

    private fun swFailure(sw: Int, stage: String): EmrtdException {
        val status = String.format(Locale.US, "%04X", sw)
        val message = when (sw) {
            0x6300 -> "BAC 验证失败：证件号码、出生日期或有效期与芯片记录不一致"
            0x6982 -> "证件安全状态不满足：请核对机读区信息后重新贴证"
            0x6983 -> "证件芯片已锁定（认证失败次数过多）"
            0x6984 -> "证件数据不可用（SW 6984）"
            0x6A81 -> "证件芯片不支持该功能"
            0x6A82 -> "未找到电子证件所需的文件"
            0x6D00, 0x6E00 -> "证件不支持 BAC 访问，可能仅支持 PACE"
            else -> "$stage 失败（SW $status）"
        }
        return EmrtdException(message)
    }

    companion object {
        const val AID = "A0000002471001"
        const val EF_DG1 = 0x0101
        const val EF_DG2 = 0x0102
        const val EF_DG11 = 0x010B
    }
}

private class EmrtdBacException(message: String) : EmrtdException(message)

private data class PhotoResult(
    val bytes: ByteArray?,
    val format: String?,
    val error: String?
)

private sealed interface Dg1Content {
    data class Mrz(val document: MrzDocument) : Dg1Content
    data class Raw(val text: String) : Dg1Content
}
