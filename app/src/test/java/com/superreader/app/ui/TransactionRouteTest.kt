package com.superreader.app.ui

import com.superreader.app.model.CardProtocol
import com.superreader.app.model.TransactionDirection
import com.superreader.app.model.TransactionInfo
import com.superreader.app.model.TransactionMode
import com.superreader.app.ui.components.transactionRoute
import org.junit.Assert.assertEquals
import org.junit.Test

class TransactionRouteTest {
    private fun transaction(
        title: String,
        subtitle: String,
        city: String? = null,
        line: String? = null
    ) = TransactionInfo(
        id = "test",
        date = "2026-12-22",
        time = "12:00:00",
        amountCents = 200,
        direction = TransactionDirection.SPEND,
        mode = TransactionMode.BUS,
        title = title,
        subtitle = subtitle,
        city = city,
        line = line,
        protocol = CardProtocol.T_UNION
    )

    @Test
    fun `shows bus line code from subtitle in row caption`() {
        val bus = transaction("公交 乘车", "卡内线路码 21 · 黄山 · 乘车", "黄山")

        assertEquals("黄山 · 卡内线路码 21", transactionRoute(bus))
    }

    @Test
    fun `shows merchant terminal when non transit card has no line`() {
        val retail = transaction("澳门通消费", "澳门 · 商户终端 123456", "澳门")

        assertEquals("澳门 · 商户终端 123456", transactionRoute(retail))
    }

    @Test
    fun `shows product terminal for overseas card without city`() {
        val product = transaction("Suica 购物", "日本 · 物贩终端")

        assertEquals("日本 · 物贩终端", transactionRoute(product))
    }
}
