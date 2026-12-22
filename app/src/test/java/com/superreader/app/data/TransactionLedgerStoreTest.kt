package com.superreader.app.data

import com.superreader.app.model.CardCategory
import com.superreader.app.model.CardIdentity
import com.superreader.app.model.CardProtocol
import com.superreader.app.model.ReadReport
import com.superreader.app.model.TransactionDirection
import com.superreader.app.model.TransactionInfo
import com.superreader.app.model.TransactionMode
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class TransactionLedgerStoreTest {

    private val directory: File = Files.createTempDirectory("ledger").toFile()
    private val file = File(directory, "transaction_ledger.json")
    private val store = TransactionLedgerStore(file) { 1_800_000_000_000L }

    @After
    fun tearDown() {
        directory.deleteRecursively()
    }

    @Test
    fun mergeKeepsRecordsOlderThanTheCardWindow() {
        val first = report(transactions = (1..30).map { transaction(it) })
        assertEquals(30, store.mergeReport(first).transactions.size)

        val second = report(transactions = (6..35).map { transaction(it) })
        val merged = store.mergeReport(second).transactions

        assertEquals(35, merged.size)
        assertEquals(35, merged.map { it.fingerprint() }.distinct().size)
        assertEquals(30, merged.count { !it.archived })
        assertEquals(5, merged.count { it.archived })
        assertTrue(merged.filter { it.archived }.all { it.date <= "2026-10-05" })
        assertEquals("2026-10-35", merged.first().date)
    }

    @Test
    fun repeatedReadsDoNotDuplicateTheOverlap() {
        store.mergeReport(report(transactions = (1..30).map { transaction(it) }))
        store.mergeReport(report(transactions = (6..35).map { transaction(it) }))
        val third = store.mergeReport(report(transactions = (6..35).map { transaction(it) }))

        assertEquals(35, third.transactions.size)
        assertEquals(35, third.transactions.map { it.fingerprint() }.distinct().size)
    }

    @Test
    fun fingerprintIgnoresReaderAssignedId() {
        store.mergeReport(report(transactions = listOf(transaction(10, id = "tx-000"))))
        val merged = store.mergeReport(
            report(transactions = listOf(transaction(10, id = "tx-017")))
        ).transactions

        assertEquals(1, merged.size)
    }

    @Test
    fun noteSurvivesLaterReadsAndCanBeDeleted() {
        val first = store.mergeReport(report(transactions = (1..30).map { transaction(it) }))
        val target = first.transactions.first { it.date == "2026-10-05" }
        val noted = store.setNote(first, target.fingerprint(), "出差去杭州")
        assertEquals("出差去杭州", noted.transactions.first { it.date == "2026-10-05" }.note)

        val second = store.mergeReport(report(transactions = (6..35).map { transaction(it) }))
        val archived = second.transactions.first { it.date == "2026-10-05" }
        assertTrue(archived.archived)
        assertEquals("出差去杭州", archived.note)

        val cleared = store.setNote(second, archived.fingerprint(), null)
        assertNull(cleared.transactions.first { it.date == "2026-10-05" }.note)
    }

    @Test
    fun overlayAddsArchivedRecordsWithoutWritingTheSnapshot() {
        store.mergeReport(report(transactions = (1..30).map { transaction(it) }))
        store.mergeReport(report(transactions = (20..40).map { transaction(it) }))

        val historySnapshot = report(transactions = (20..30).map { transaction(it) })
        val overlay = store.overlayReport(historySnapshot)

        assertEquals(40, overlay.transactions.size)
        assertEquals(29, overlay.transactions.count { it.archived })
        assertEquals(11, historySnapshot.transactions.size)
    }

    @Test
    fun clearRemovesEverything() {
        store.mergeReport(report(transactions = (1..30).map { transaction(it) }))
        assertEquals(1, store.cardCount())
        store.clear()
        assertEquals(0, store.cardCount())
        assertFalse(file.exists())
    }

    @Test
    fun overlayIsIdempotentForArchivedRecords() {
        store.mergeReport(report(transactions = (1..30).map { transaction(it) }))
        store.mergeReport(report(transactions = (20..40).map { transaction(it) }))

        val once = store.overlayReport(report(transactions = (20..30).map { transaction(it) }))
        val twice = store.overlayReport(once)

        assertEquals(40, twice.transactions.size)
        assertEquals(29, once.transactions.count { it.archived })
        assertEquals(29, twice.transactions.count { it.archived })
    }

    @Test
    fun demoReportsAreNeverStoredOrAnnotated() {
        val demo = report(transactions = (1..3).map { transaction(it) }).copy(demo = true)
        assertEquals(demo, store.mergeReport(demo))

        val noted = store.setNote(demo, demo.transactions.first().fingerprint(), "演示备注")
        assertEquals(0, store.cardCount())
        assertNull(noted.transactions.first().note)
        assertFalse(file.exists())
    }

    private fun report(
        uid: String = "04A1B2C3D4E5F6",
        transactions: List<TransactionInfo>
    ): ReadReport = ReadReport(
        uid = uid,
        tech = "ISO 14443-4",
        scannedAtEpochMs = 1L,
        identity = CardIdentity(
            title = "测试交通卡",
            category = CardCategory.TRANSIT,
            protocols = listOf(CardProtocol.T_UNION)
        ),
        transactions = transactions
    )

    private fun transaction(
        index: Int,
        id: String = "tx-$index",
        amount: Long = 200
    ): TransactionInfo = TransactionInfo(
        id = id,
        date = "2026-10-${index.toString().padStart(2, '0')}",
        time = "08:${(index % 60).toString().padStart(2, '0')}",
        amountCents = amount,
        direction = TransactionDirection.SPEND,
        mode = TransactionMode.METRO,
        title = "地铁",
        terminal = "terminal-$index",
        protocol = CardProtocol.T_UNION
    )
}
