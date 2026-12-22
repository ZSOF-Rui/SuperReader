package com.superreader.app.protocol

import com.superreader.app.data.TransitDatabase
import com.superreader.app.model.CardProtocol
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TUnionCompositeWalletTest {
    private fun database() = TransitDatabase.from(
        tuCities = mapOf("1000" to TransitDatabase.City("1000", "北京市", "北京")),
        cuCities = emptyMap(),
        cardNames = mapOf("31051700" to "北京互通卡"),
        stations = emptyList()
    )

    private fun responses(): Map<String, ByteArray> {
        val info = Hex.bytes(
            "01011000FFFFFFFF0201" +
                "03105170009999999999" +
                "240710204407100000"
        )
        val management = Hex.bytes(
            "00000156100010000001" + "00".repeat(52)
        )
        val epFci = Hex.bytes("6F0B8407A000000632010105")
        val ecFci = Hex.bytes(
            "6F188408A000000632010106" +
                "A50C500A4D4F545F545F43415348"
        )
        return mapOf(
            "00A4040008A00000063201010500" to epFci,
            "00B0950000" to info,
            "00B0970000" to management,
            "805C000204" to Hex.bytes("00000000"),
            "00A4040008A00000063201010600" to ecFci,
            "80CA9F7900" to Hex.bytes("000000000000")
        )
    }

    @Test
    fun readsBeijingPassCompositeWalletAsNamedExtensionWallet() {
        val channel = ApduChannel(FakeCardTransport(responses = responses()))
        channel.connect()
        val session = ReadSession(database())

        TUnionReader(channel, session, readCardholder = false).read()

        val identity = session.transitIdentity!!
        assertEquals(CardProtocol.T_UNION, identity.protocols.single())
        assertTrue(identity.title.contains("北京Pass"))
        assertTrue(identity.fields.any { it.label == "交联拓展钱包" && it.value.contains("MOT_T_CASH") })
        assertTrue(session.applications.any { it.aid == TUnionReader.EC_AID && it.label.contains("交联拓展钱包") })
        assertEquals(listOf("交通联合余额", "交联拓展钱包"), session.wallets.map { it.label })
        assertEquals(listOf(0L, 0L), session.wallets.map { it.balanceCents })
        assertEquals("01011000", identity.fields.single { it.label == "发卡机构标识" }.value)
    }
}
