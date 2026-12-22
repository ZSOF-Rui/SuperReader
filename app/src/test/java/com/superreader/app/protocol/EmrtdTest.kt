package com.superreader.app.protocol

import com.superreader.app.model.DocumentInput
import com.superreader.app.model.DocumentKind
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class EmrtdTest {

    @Test
    fun `check digits match ICAO specimen`() {
        assertEquals('3', EmrtdCrypto.checkDigit("L898902C<"))
        assertEquals('1', EmrtdCrypto.checkDigit("690806"))
        assertEquals('6', EmrtdCrypto.checkDigit("940623"))
    }

    @Test
    fun `MRZ information uses 9-character document field`() {
        val info = EmrtdCrypto.mrzInformation(
            "L898902C",
            LocalDate.of(1969, 8, 6),
            LocalDate.of(1994, 6, 23)
        )
        assertEquals("L898902C<369080619406236", info)
    }

    @Test
    fun `BAC keys match ICAO test vector`() {
        val keys = EmrtdCrypto.deriveBacKeys("L898902C<369080619406236")
        assertEquals("AB94FDECF2674FDFB9B391F85D7F76F2", Hex.string(keys.kenc))
        assertEquals("7962D9ECE03D1ACD4C76089DCE131543", Hex.string(keys.kmac))
    }

    @Test
    fun `permit MRZ information puts expiry before birth`() {
        val birth = LocalDate.of(1990, 1, 2)
        val expiry = LocalDate.of(2030, 12, 31)
        assertEquals(
            "C12345678" + "8" + "301231" + "6" + "900102" + "2",
            EmrtdCrypto.permitMrzInformation("C12345678", birth, expiry)
        )
        assertEquals(
            "C12345678" + "8" + "900102" + "2" + "301231" + "6",
            EmrtdCrypto.mrzInformation("C12345678", birth, expiry)
        )
    }

    @Test
    fun `TD3 MRZ parses passport fields`() {
        val raw = "P<UTOERIKSSON<<ANNA<MARIA<<<<<<<<<<<<<<<<<<<" +
            "L898902C<3UTO7408122F1204159ZE184226B<<<<<10"
        val mrz = EmrtdMrz.parse(raw)
        assertNotNull(mrz)
        mrz!!
        assertEquals(MrzFormat.TD3, mrz.format)
        assertEquals("ERIKSSON", mrz.surname)
        assertEquals("ANNA MARIA", mrz.givenNames)
        assertEquals("L898902C", mrz.documentNumber)
        assertEquals("UTO", mrz.issuingState)
        assertEquals("UTO", mrz.nationality)
        assertEquals(LocalDate.of(1974, 8, 12), mrz.birthDate)
        assertEquals(LocalDate.of(2012, 4, 15), mrz.expiryDate)
        assertEquals("F", mrz.sex)
        assertEquals("女", mrz.sexDisplay)
        assertEquals("ZE184226B", mrz.personalNumber)
        assertTrue(mrz.checkDigitsValid)
    }

    @Test
    fun `TD1 MRZ parses permit fields`() {
        val raw = "I<UTOD231458907<<<<<<<<<<<<<<<" +
            "7408122F1204159UTO<<<<<<<<<<<6" +
            "ERIKSSON<<ANNA<MARIA<<<<<<<<<<"
        val mrz = EmrtdMrz.parse(raw)
        assertNotNull(mrz)
        mrz!!
        assertEquals(MrzFormat.TD1, mrz.format)
        assertEquals("ERIKSSON", mrz.surname)
        assertEquals("ANNA MARIA", mrz.givenNames)
        assertEquals("D23145890", mrz.documentNumber)
        assertEquals(LocalDate.of(1974, 8, 12), mrz.birthDate)
        assertEquals(LocalDate.of(2012, 4, 15), mrz.expiryDate)
        assertTrue(mrz.checkDigitsValid)
    }

    @Test
    fun `Chinese permit machine readable code parses as CN_CARD`() {
        val raw = "CSCK08462943<3602254<0712110<8" +
            "NFMFLDMMOOKDZHANG<<CHENGRUI<<<" +
            "MAAC161134<<<<<<<<<<<<<<<<<<"
        val mrz = EmrtdMrz.parse(raw)
        assertNotNull(mrz)
        mrz!!
        assertEquals(MrzFormat.CN_CARD, mrz.format)
        assertEquals("CS", mrz.documentCode)
        assertEquals("CK0846294", mrz.documentNumber)
        assertEquals(LocalDate.of(2007, 12, 11), mrz.birthDate)
        assertEquals(LocalDate.of(2036, 2, 25), mrz.expiryDate)
        assertEquals("ZHANG", mrz.surname)
        assertEquals("CHENGRUI", mrz.givenNames)
        assertEquals("CHN", mrz.issuingState)
        assertEquals("CHN", mrz.nationality)
        assertEquals(3, mrz.lines.size)
        assertTrue(mrz.checkDigitsValid)
        assertTrue(mrz.sex.isBlank())
        assertEquals("机读区无此字段 · 以证面为准", mrz.sexDisplay)
        assertEquals("2014 版往来港澳通行证机读码", EmrtdMrz.formatLabel(mrz))
    }

    @Test
    fun `Chinese permit specimen from the 2014 specification parses`() {
        val raw = "CSC000000004<2404200<8108038<6" + "<".repeat(30) + "<".repeat(30)
        val mrz = EmrtdMrz.parse(raw)
        assertNotNull(mrz)
        mrz!!
        assertEquals(MrzFormat.CN_CARD, mrz.format)
        assertEquals("C00000000", mrz.documentNumber)
        assertEquals(LocalDate.of(1981, 8, 3), mrz.birthDate)
        assertEquals(LocalDate.of(2024, 4, 20), mrz.expiryDate)
        assertTrue(mrz.checkDigitsValid)
    }

    @Test
    fun `home return permit sample parses number, dates and sex`() {
        val raw = "CRH1234567830002212119F8108038" +
            "NGKELMPONBPJLBLOAABA1234567842" +
            "ZHENG<JIAN<<YANG<BEN<<<<<<<<<<"
        val mrz = EmrtdMrz.parse(raw)
        assertNotNull(mrz)
        mrz!!
        assertEquals(MrzFormat.CN_HOME_RETURN, mrz.format)
        assertEquals("CR", mrz.documentCode)
        assertEquals("H12345678", mrz.documentNumber)
        assertEquals(LocalDate.of(1981, 8, 3), mrz.birthDate)
        assertEquals(LocalDate.of(2022, 12, 11), mrz.expiryDate)
        assertEquals("F", mrz.sex)
        assertEquals("女", mrz.sexDisplay)
        assertEquals("ZHENG JIAN", mrz.surname)
        assertEquals("YANG BEN", mrz.givenNames)
        assertTrue(mrz.checkDigitsValid)
        assertEquals("2012 版港澳居民来往内地通行证机读码", EmrtdMrz.formatLabel(mrz))
    }

    @Test
    fun `Taiwan compatriot permit sample parses number, dates and sex`() {
        val raw = "CT00000000<00262006084F8108038" +
            "NGKELMPONBPJLBLOAABR000000001" +
            "ZHENG<JIAN<<YANG<BEN<<<<<<3500"
        val mrz = EmrtdMrz.parse(raw)
        assertNotNull(mrz)
        mrz!!
        assertEquals(MrzFormat.CN_TAIWAN, mrz.format)
        assertEquals("CT", mrz.documentCode)
        assertEquals("00000000", mrz.documentNumber)
        assertEquals(LocalDate.of(1981, 8, 3), mrz.birthDate)
        assertEquals(LocalDate.of(2020, 6, 8), mrz.expiryDate)
        assertEquals("F", mrz.sex)
        assertEquals("女", mrz.sexDisplay)
        assertEquals("ZHENG JIAN", mrz.surname)
        assertEquals("YANG BEN", mrz.givenNames)
        assertTrue(mrz.checkDigitsValid)
        assertEquals("2015 版台湾居民来往大陆通行证机读码", EmrtdMrz.formatLabel(mrz))
    }

    @Test
    fun `permit document codes select the new document kinds`() {
        assertEquals(
            DocumentKind.HOME_RETURN,
            EmrtdMrz.inferKind(
                DocumentKind.AUTO,
                "CR",
                "CHN",
                "H12345678",
                MrzFormat.CN_HOME_RETURN
            )
        )
        assertEquals(
            DocumentKind.TAIWAN_COMPATRIOT,
            EmrtdMrz.inferKind(
                DocumentKind.AUTO,
                "CT",
                "CHN",
                "00000000",
                MrzFormat.CN_TAIWAN
            )
        )
        assertEquals(
            "港澳居民来往内地通行证",
            EmrtdMrz.title(DocumentKind.HOME_RETURN, "CHN")
        )
        assertEquals(
            "台湾居民来往大陆通行证",
            EmrtdMrz.title(DocumentKind.TAIWAN_COMPATRIOT, "CHN")
        )
    }

    @Test
    fun `permit document codes select the Chinese document kind`() {
        assertEquals(
            DocumentKind.HK_MACAO,
            EmrtdMrz.inferKind(
                DocumentKind.AUTO,
                "CS",
                "CHN",
                "CK0846294",
                MrzFormat.CN_CARD
            )
        )
        assertEquals(
            DocumentKind.TAIWAN,
            EmrtdMrz.inferKind(
                DocumentKind.AUTO,
                "CD",
                "CHN",
                "D12345678",
                MrzFormat.CN_CARD
            )
        )
        assertEquals(
            DocumentKind.PASSPORT,
            EmrtdMrz.inferKind(DocumentKind.AUTO, "P", "CHN", "E12345678")
        )
    }

    @Test
    fun `BAC authentication values match ICAO worked example`() {
        val keys = EmrtdCrypto.deriveBacKeys("L898902C<369080619406236")
        val rndIcc = Hex.bytes("4608F91988702212")
        val rndIfd = Hex.bytes("781723860C06C226")
        val kIfd = Hex.bytes("0B795240CB7049B01C19B33E32804F0B")
        val eIfd = EmrtdCrypto.tripleDesEncrypt(keys.kenc, rndIfd + rndIcc + kIfd)
        assertEquals(
            "72C29C2371CC9BDB65B779B8E8D37B29ECC154AA56A8799FAE2F498F76ED92F2",
            Hex.string(eIfd)
        )
        assertEquals("5F1448EEA8AD90A7", Hex.string(EmrtdCrypto.mac(keys.kmac, eIfd)))
    }

    @Test
    fun `EXTERNAL AUTHENTICATE response is E_IC followed by M_IC`() {
        val keys = EmrtdCrypto.deriveBacKeys("L898902C<369080619406236")
        val rndIcc = Hex.bytes("4608F91988702212")
        val rndIfd = Hex.bytes("781723860C06C226")
        val kIfd = Hex.bytes("0B795240CB7049B01C19B33E32804F0B")
        val eIc = Hex.bytes(
            "46B9342A41396CD7386BF5803104D7CEDC122B9132139BAF2EEDC94EE178534F"
        )
        val mIc = Hex.bytes("2F2D235D074D7449")

        val parsed = EmrtdBac.parseResponse(keys, eIc + mIc, rndIcc, rndIfd)
        assertTrue(parsed.macVerified)
        assertEquals("0B4F80323EB3191CB04970CB4052790B", Hex.string(parsed.kIcc))

        val session = EmrtdCrypto.deriveSessionKeys(kIfd, parsed.kIcc)
        assertEquals("979EC13B1CBFE9DCD01AB0FED307EAE5", Hex.string(session.kenc))
        assertEquals("F1CB1F1FB5ADF208806B89DC579DC1F8", Hex.string(session.kmac))
        assertEquals(
            "887022120C06C226",
            Hex.string(rndIcc.copyOfRange(4, 8) + rndIfd.copyOfRange(4, 8))
        )
    }

    @Test
    fun `secure messaging matches ICAO select EF COM vector`() {
        val keys = BacKeys(
            Hex.bytes("979EC13B1CBFE9DCD01AB0FED307EAE5"),
            Hex.bytes("F1CB1F1FB5ADF208806B89DC579DC1F8")
        )
        val secure = EmrtdSecureMessaging(keys, Hex.bytes("887022120C06C226"))
        val protectedCommand = secure.protect(
            byteArrayOf(0x00, 0xA4.toByte(), 0x02, 0x0C, 0x02, 0x01, 0x1E)
        )
        assertEquals(
            "0CA4020C158709016375432908C044F68E08BF8B92D635FF24F800",
            Hex.string(protectedCommand)
        )

        val result = secure.unprotect(Hex.bytes("990290008E08FA855A5D4C50A8ED"))
        assertEquals(0x9000, result.status)
        assertArrayEquals(ByteArray(0), result.data)
    }

    @Test
    fun `secure messaging read binary sequence matches ICAO example`() {
        val keys = BacKeys(
            Hex.bytes("979EC13B1CBFE9DCD01AB0FED307EAE5"),
            Hex.bytes("F1CB1F1FB5ADF208806B89DC579DC1F8")
        )
        val secure = EmrtdSecureMessaging(keys, Hex.bytes("887022120C06C226"))
        secure.protect(byteArrayOf(0x00, 0xA4.toByte(), 0x02, 0x0C, 0x02, 0x01, 0x1E))
        secure.unprotect(Hex.bytes("990290008E08FA855A5D4C50A8ED"))

        val firstRead = secure.protect(Hex.bytes("00B00000"), expectedLength = 0x04)
        assertEquals(
            "0CB000000D9701048E08ED6705417E96BA5500",
            Hex.string(firstRead)
        )
        val firstResponse = secure.unprotect(
            Hex.bytes("8709019FF0EC34F9922651990290008E08AD55CC17140B2DED")
        )
        assertEquals(0x9000, firstResponse.status)
        assertEquals("60145F01", Hex.string(firstResponse.data))

        val secondRead = secure.protect(Hex.bytes("00B00004"), expectedLength = 0x12)
        assertEquals(
            "0CB000040D9701128E082EA28A70F3C7B53500",
            Hex.string(secondRead)
        )
        val secondResponse = secure.unprotect(
            Hex.bytes(
                "871901FB9235F4E4037F2327DCC8964F1F9B8C30F42C8E2FFF224A" +
                    "990290008E08C8B2787EAEA07D74"
            )
        )
        assertEquals(0x9000, secondResponse.status)
        assertEquals(
            "04303130365F36063034303030305C026175",
            Hex.string(secondResponse.data)
        )
    }

    @Test
    fun `BAC response wrapped in 0x40 is accepted`() {
        val keys = EmrtdCrypto.deriveBacKeys("L898902C<369080619406236")
        val rndIcc = Hex.bytes("4608F91988702212")
        val rndIfd = Hex.bytes("781723860C06C226")
        val eIc = Hex.bytes(
            "46B9342A41396CD7386BF5803104D7CEDC122B9132139BAF2EEDC94EE178534F"
        )
        val mIc = Hex.bytes("2F2D235D074D7449")
        val wrapped = byteArrayOf(0x40, 0x28) + eIc + mIc
        val parsed = EmrtdBac.parseResponse(keys, wrapped, rndIcc, rndIfd)
        assertEquals("0B4F80323EB3191CB04970CB4052790B", Hex.string(parsed.kIcc))
    }

    @Test
    fun `BAC response with altered MAC still proves the challenge`() {
        val keys = EmrtdCrypto.deriveBacKeys("L898902C<369080619406236")
        val rndIcc = Hex.bytes("4608F91988702212")
        val rndIfd = Hex.bytes("781723860C06C226")
        val eIc = Hex.bytes(
            "46B9342A41396CD7386BF5803104D7CEDC122B9132139BAF2EEDC94EE178534F"
        )
        val parsed = EmrtdBac.parseResponse(keys, eIc + ByteArray(8), rndIcc, rndIfd)
        assertEquals(false, parsed.macVerified)
        assertEquals("0B4F80323EB3191CB04970CB4052790B", Hex.string(parsed.kIcc))
    }

    @Test
    fun `secure messaging protects command data and verifies response MAC`() {
        val keys = EmrtdCrypto.deriveBacKeys("L898902C<369080619406236")
        val secure = EmrtdSecureMessaging(keys, ByteArray(7) + byteArrayOf(1))
        val protected = secure.protect(
            byteArrayOf(0x00, 0xA4.toByte(), 0x02, 0x0C, 0x02, 0x01, 0x01)
        )
        assertEquals(0x0C, protected[0].toInt() and 0xFF)
        assertTrue(protected.contains(0x87.toByte()))
        assertTrue(protected.contains(0x8E.toByte()))
        assertEquals(0x00, protected.last().toInt() and 0xFF)

        val readBinary = secure.protect(
            byteArrayOf(0x00, 0xB0.toByte(), 0x00, 0x00),
            expectedLength = 0x20
        )
        assertTrue(readBinary.contains(0x97.toByte()))
        assertTrue(readBinary.contains(0x8E.toByte()))

        val data = byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10)
        val encrypted = EmrtdCrypto.tripleDesEncrypt(keys.kenc, EmrtdCrypto.pad(data))
        val do87 = byteArrayOf(0x87.toByte(), (encrypted.size + 1).toByte(), 0x01) + encrypted
        val do99 = byteArrayOf(0x99.toByte(), 0x02, 0x90.toByte(), 0x00)
        val prefix = do87 + do99
        val ssc = ByteArray(7) + byteArrayOf(2)
        val mac = EmrtdCrypto.mac(keys.kmac, ssc + prefix)
        val response = prefix + byteArrayOf(0x8E.toByte(), 0x08) + mac

        val verifier = EmrtdSecureMessaging(keys, ByteArray(7) + byteArrayOf(1))
        val result = verifier.unprotect(response)
        assertEquals(0x9000, result.status)
        assertArrayEquals(data, result.data)
    }

    @Test
    fun `padding always appends 0x80 even for aligned data`() {
        assertEquals(16, EmrtdCrypto.pad(ByteArray(8)).size)
        assertEquals(0x80, EmrtdCrypto.pad(ByteArray(8))[8].toInt() and 0xFF)
    }

    @Test
    fun `BAC falls back to the permit key order on SW 6984`() {
        val transport = FakeBacTransport(
            accept = FakeBacTransport.Order.PERMIT
        )
        val session = ReadSession(null)
        val failure = runCatching {
            EmrtdReader(ApduChannel(transport), session).read(document(DocumentKind.AUTO))
        }.exceptionOrNull()

        assertNotNull(failure)
        assertTrue(failure!!.message.orEmpty().contains("未找到电子证件所需的文件"))
        assertEquals(2, transport.challengeCount())
        assertTrue(session.warnings.any { it.contains("通行证机读码顺序") })
    }

    @Test
    fun `BAC falls back to the ICAO key order on SW 6984`() {
        val transport = FakeBacTransport(
            accept = FakeBacTransport.Order.STANDARD
        )
        val session = ReadSession(null)
        val failure = runCatching {
            EmrtdReader(ApduChannel(transport), session).read(document(DocumentKind.HK_MACAO))
        }.exceptionOrNull()

        assertNotNull(failure)
        assertTrue(failure!!.message.orEmpty().contains("未找到电子证件所需的文件"))
        assertEquals(2, transport.challengeCount())
        assertTrue(session.warnings.none { it.contains("通行证机读码顺序") })
    }

    @Test
    fun `BAC rejection does not resend the same authentication`() {
        val transport = FakeBacTransport(accept = null)
        val failure = runCatching {
            EmrtdReader(ApduChannel(transport), ReadSession(null))
                .read(document(DocumentKind.AUTO))
        }.exceptionOrNull()

        assertNotNull(failure)
        assertEquals(2, transport.challengeCount())
        assertEquals(2, transport.authenticateCount())
        assertTrue(failure!!.message.orEmpty().contains("SW 6984"))
        assertTrue(failure.message.orEmpty().contains("已尝试两种机读码密钥顺序"))
    }

    @Test
    fun `locked chip is reported without trying the other key order`() {
        val transport = FakeBacTransport(accept = null, rejection = 0x6983)
        val failure = runCatching {
            EmrtdReader(ApduChannel(transport), ReadSession(null))
                .read(document(DocumentKind.AUTO))
        }.exceptionOrNull()

        assertNotNull(failure)
        assertTrue(failure!!.message.orEmpty().contains("锁定"))
        assertEquals(1, transport.challengeCount())
        assertEquals(1, transport.authenticateCount())
    }

    private fun document(kind: DocumentKind) = DocumentInput(
        kind = kind,
        documentNumber = "C12345678",
        birthDate = "1990-01-02",
        expiryDate = "2030-12-31"
    )
}

private class FakeBacTransport(
    private val accept: Order?,
    private val rejection: Int = 0x6984
) : CardTransport {
    enum class Order { STANDARD, PERMIT }

    override val uidHex: String? = "04A1B2C3D4E5F6"
    override val tech: String = "IsoDep"
    override var timeoutMs: Int = 3000
    val commands = mutableListOf<String>()
    private val rndIcc = Hex.bytes("4608F91988702212")
    private val kIcc = Hex.bytes("0B4F80323EB3191CB04970CB4052790B")
    private val birth = LocalDate.of(1990, 1, 2)
    private val expiry = LocalDate.of(2030, 12, 31)

    override fun connect() = Unit
    override fun close() = Unit

    fun challengeCount(): Int = commands.count { it.startsWith("0084000008") }

    fun authenticateCount(): Int = commands.count { it.startsWith("00820000") }

    override fun transceive(command: ByteArray): ByteArray {
        commands += Hex.string(command)
        return when {
            command.size > 2 && command[1] == 0xA4.toByte() && command[2] == 0x04.toByte() ->
                sw(0x9000)
            command.size == 5 && command[1] == 0x84.toByte() ->
                rndIcc + sw(0x9000)
            command.size > 45 && command[1] == 0x82.toByte() ->
                authenticate(command)
            else -> sw(0x6A82)
        }
    }

    private fun authenticate(command: ByteArray): ByteArray {
        val eIfd = command.copyOfRange(5, 37)
        val mIfd = command.copyOfRange(37, 45)
        val candidates = listOf(
            Order.STANDARD to EmrtdCrypto.mrzInformation("C12345678", birth, expiry),
            Order.PERMIT to EmrtdCrypto.permitMrzInformation("C12345678", birth, expiry)
        )
        for ((order, info) in candidates) {
            val keys = EmrtdCrypto.deriveBacKeys(info)
            if (Hex.string(EmrtdCrypto.mac(keys.kmac, eIfd)) != Hex.string(mIfd)) continue
            if (order != accept) return sw(rejection)
            val plain = EmrtdCrypto.tripleDesDecrypt(keys.kenc, eIfd)
            val rndIfd = plain.copyOfRange(0, 8)
            val eIc = EmrtdCrypto.tripleDesEncrypt(keys.kenc, rndIcc + rndIfd + kIcc)
            val mIc = EmrtdCrypto.mac(keys.kmac, eIc)
            return byteArrayOf(0x40, 0x28) + eIc + mIc + sw(0x9000)
        }
        return sw(rejection)
    }

    private fun sw(value: Int) =
        byteArrayOf((value ushr 8).toByte(), value.toByte())
}
