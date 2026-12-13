package com.kurmashev.moneta

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.kurmashev.moneta.data.AppDb
import com.kurmashev.moneta.data.DevSeed
import com.kurmashev.moneta.data.OpType
import com.kurmashev.moneta.data.ReceiptStatus
import com.kurmashev.moneta.google.GoogleSync
import com.kurmashev.moneta.google.SheetFormat
import com.kurmashev.moneta.receipt.ReceiptAi
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Assume.assumeFalse
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * ZENI и ZENI DEV: основная сборка не изменилась, DEV изолирована (Application ID, файлы на Диске, тестовый набор).
 * Тесты основной сборки идут в testDebugUnitTest, тесты DEV — в testDevUnitTest (CI запускает оба).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class EnvTest {
    private fun db() = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDb::class.java).allowMainThreadQueries().build()

    @Test fun mainBuildKeepsIdentityAndFileNames() {
        assumeFalse(BuildConfig.DEV)
        assertEquals("com.kurmashev.moneta", BuildConfig.APPLICATION_ID)
        assertFalse(Env.DEV)
        assertEquals("moneta-backup-", Env.FINANCE_PREFIX)
        assertEquals("zeni-knowledge-", GoogleSync.KNOWLEDGE_PREFIX)
        assertEquals("zeni-manifest-", GoogleSync.MANIFEST_PREFIX)
        assertEquals("zeni-v9-final-", GoogleSync.V9_FINAL_PREFIX)
        assertEquals("zeni-safety-", GoogleSync.SAFETY_PREFIX)
        assertEquals("main", Env.driveTag("main"))
        assertEquals("ZENI — мои финансы", SheetFormat.TITLE)
    }

    @Test fun testDataGeneratorRefusesOutsideDev() = runBlocking {
        assumeFalse(BuildConfig.DEV)
        val db = db()
        db.dao().upsertAccount(com.kurmashev.moneta.data.AccountEntity(name = "Реальный счёт", currency = "KZT"))
        val e = runCatching { DevSeed.recreate(db) }.exceptionOrNull()
        assertTrue(e is IllegalStateException)
        assertEquals("данные не тронуты", 1, db.dao().accountsOnce().size)
        db.close()
    }

    @Test fun devBuildIsIsolated() = runBlocking {
        assumeTrue(BuildConfig.DEV)
        assertEquals("com.kurmashev.moneta.dev", BuildConfig.APPLICATION_ID)
        assertTrue(Env.DEV)
        // Ни один префикс DEV не совпадает с началом имён файлов основной ZENI и наоборот: поиск и чистка копий не пересекаются
        val main = listOf("moneta-backup-", "zeni-knowledge-", "zeni-manifest-", "zeni-v9-final-", "zeni-safety-", "zeni-safety-kn-")
        val dev = listOf(Env.FINANCE_PREFIX, GoogleSync.KNOWLEDGE_PREFIX, GoogleSync.MANIFEST_PREFIX, GoogleSync.V9_FINAL_PREFIX,
            GoogleSync.SAFETY_PREFIX, GoogleSync.SAFETY_KN_PREFIX)
        for (d in dev) for (m in main) { assertFalse("$d vs $m", d.startsWith(m)); assertFalse("$m vs $d", m.startsWith(d)) }
        assertTrue(dev.all { it.startsWith("zeni-dev-") })
        assertEquals("dev-main", Env.driveTag("main"))
        assertEquals("dev-receipts", Env.driveTag("receipts"))
        assertTrue(SheetFormat.TITLE.startsWith("ZENI DEV"))
        assertNull("обновления из GitHub в DEV выключены", com.kurmashev.moneta.update.Updater.check(ApplicationProvider.getApplicationContext()))
        assertFalse("уведомления банков в DEV выключены по умолчанию", MonetaApp.instance.prefs.devPushOn)
    }

    @Test fun devTestDataSetIsCompleteAndConsistent() = runBlocking {
        assumeTrue(BuildConfig.DEV)
        val db = db()
        val s = DevSeed.recreate(db, "KZT")
        val dao = db.dao()
        val accounts = dao.accountsOnce().filter { !it.deleted }
        assertEquals(setOf("KZT", "USD", "EUR", "THB"), accounts.map { it.currency }.toSet())
        assertTrue(accounts.all { it.name.startsWith("Тест") })
        val ops = dao.operationsOnce()
        assertTrue(ops.any { it.type == OpType.INCOME } && ops.any { it.type == OpType.EXPENSE })
        assertEquals(3, dao.transfersOnce().size)
        assertTrue(dao.categoriesOnce().any { it.parentId != null })
        // Чеки: сумма позиций = итог = сумма операции чека
        val receipts = dao.receiptsOnce()
        assertEquals(3, receipts.size)
        for (r in receipts) {
            assertEquals(ReceiptStatus.CONFIRMED, r.status)
            val items = ReceiptAi.itemsFromJson(r.itemsJson)
            assertEquals(r.total, items.sumOf { it.sum }, 0.001)
            assertEquals(r.total, ops.filter { it.receiptId == r.id }.sumOf { it.amount }, 0.001)
            assertTrue(items.all { it.opId != null && ops.any { o -> o.id == it.opId } })
        }
        assertEquals(3, s.notifications)
        assertTrue(db.kn().merchantsAll().size >= 3 && db.kn().productsAll().size >= 4)
        val trip = dao.tripsOnce().single()
        assertTrue(ops.any { it.tripId == trip.id })
        assertEquals(2, dao.budgetsOnce().size)
        assertEquals(2, dao.recurringOnce().size)
        // Повторное создание очищает и создаёт тот же набор заново (без дублей)
        DevSeed.recreate(db, "KZT")
        assertEquals(ops.size, dao.operationsOnce().size)
        assertEquals(4, dao.accountsOnce().size)
        db.close()
    }
}
