package com.kurmashev.moneta

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.testing.WorkManagerTestInitHelper
import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.receipt.ReceiptAi
import com.kurmashev.moneta.receipt.ReceiptItem
import com.kurmashev.moneta.receipt.ReceiptPlan
import com.kurmashev.moneta.receipt.ReceiptSaver
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Travel Engine 2.0, этап 1 (TRAVEL-001, TRAVEL-009): путешествие выбирается для чека до сохранения и для позиций;
 * позиции разных путешествий не смешиваются в одной записи; сумма чека, списание и остаток не зависят от выбора;
 * у сохранённого чека меняется только принадлежность записей. Данные — тестовые.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TravelReceiptTest {
    private lateinit var ctx: Context
    private val dao get() = MonetaApp.dao
    private val thai = TripEntity(id = "trip-th", name = "Таиланд 2026–2027", country = "Таиланд", currency = "THB", start = System.currentTimeMillis() + 10 * 86_400_000L)

    @Before fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        WorkManagerTestInitHelper.initializeTestWorkManager(ctx)
        MonetaApp.instance.prefs.baseCurrency = "KZT"
        MonetaApp.instance.prefs.activeTripId = ""
    }

    private fun items() = listOf(
        ReceiptItem("Жареное яйцо", 1.0, 50.0, 50.0, "Кафе"), ReceiptItem("Овощной салат", 1.0, 70.0, 70.0, "Кафе"),
        ReceiptItem("Манная каша", 1.0, 30.0, 30.0, "Кафе"), ReceiptItem("Шампунь", 1.0, 70.0, 70.0, "Гигиена"))

    private suspend fun setup(): AccountEntity {
        listOf("Кафе", "Гигиена", "Другое").forEach { dao.upsertCategory(CategoryEntity(name = it, type = OpType.EXPENSE, icon = "other", color = 0)) }
        dao.upsertTrip(thai)
        return AccountEntity(name = "Такка", currency = "KZT").also { dao.upsertAccount(it) }
    }

    private suspend fun receipt(): String {
        val id = newId()
        dao.upsertReceipt(ReceiptEntity(id = id, date = System.currentTimeMillis(), store = "Столовая", total = 220.0, currency = "KZT",
            accountId = "", imagePath = "", itemsJson = ReceiptAi.itemsToJson(items()), status = ReceiptStatus.READY))
        return id
    }

    @Test fun plan_splitsByTrip_totalKept_inEveryMode() {
        val trips = listOf("trip-th", null, null, "trip-th")
        ReceiptPlan.Mode.values().forEach { mode ->
            val lines = ReceiptPlan.build(items(), 220.0, mode, "Столовая", trips)
            assertEquals("$mode: итог тот же", 220.0, lines.sumOf { it.amount }, 1e-9)
            lines.forEach { l -> assertEquals("$mode: в записи одно путешествие", 1, l.items.map { trips[it] }.distinct().size); assertEquals(trips[l.items.first()], l.trip) }
            assertEquals(120.0, lines.filter { it.trip == "trip-th" }.sumOf { it.amount }, 1e-9)
        }
        assertEquals(2, ReceiptPlan.build(items(), 220.0, ReceiptPlan.Mode.ONE, "Столовая", trips).size)   // «одной» — по записи на путешествие
        assertTrue(ReceiptPlan.mixedTrips(items(), trips))
        assertFalse(ReceiptPlan.mixedTrips(items(), items().map { null }))
        // без путешествий — как раньше
        assertEquals(ReceiptPlan.build(items(), 220.0, ReceiptPlan.Mode.CATEGORIES, "S").map { it.amount },
            ReceiptPlan.build(items(), 220.0, ReceiptPlan.Mode.CATEGORIES, "S", items().map { null }).map { it.amount })
    }

    @Test fun activeTrip_receiptSavedOutsideTrip_whenChosen() = runBlocking {
        val acc = setup()
        MonetaApp.instance.prefs.activeTripId = thai.id                     // идёт поездка
        val rid = receipt()
        val out = ReceiptSaver.confirm(ReceiptSaver.Draft(rid, "Столовая", System.currentTimeMillis(), "KZT", 220.0, items(),
            ReceiptPlan.Mode.ITEMS, false, acc, null, items().map { null }))           // владелец выбрал «Без путешествия»
        assertTrue("$out", out is ReceiptSaver.Outcome.Saved)
        val ops = dao.opsOfReceipt(rid)
        assertTrue(ops.all { it.tripId == null })
        assertEquals(220.0, ops.sumOf { it.amount }, 1e-9)
    }

    @Test fun mixedReceipt_oneMode_twoRecords_oneDebit() = runBlocking {
        val acc = setup()
        val rid = receipt()
        val trips = listOf(thai.id, thai.id, thai.id, null)
        ReceiptSaver.confirm(ReceiptSaver.Draft(rid, "Столовая", System.currentTimeMillis(), "KZT", 220.0, items(), ReceiptPlan.Mode.ONE, false, acc, null, trips))
        val ops = dao.opsOfReceipt(rid)
        assertEquals(2, ops.size)
        assertEquals(150.0, ops.single { it.tripId == thai.id }.amount, 1e-9); assertEquals(70.0, ops.single { it.tripId == null }.amount, 1e-9)
        assertEquals(-220.0, balances(listOf(acc), dao.operationsOnce(), emptyList())[acc.id]!!, 1e-9)   // одно списание на сумму чека
        // позиции знают свои записи
        val saved = ReceiptAi.itemsFromJson(dao.receipt(rid)!!.itemsJson)
        assertEquals(thai.id, dao.operationById(saved[0].opId!!)!!.tripId); assertNull(dao.operationById(saved[3].opId!!)!!.tripId)
    }

    @Test fun savedReceipt_bulkTripChange_onlyLinkChanges() = runBlocking {
        val acc = setup()
        MonetaApp.instance.prefs.activeTripId = thai.id
        val rid = receipt()
        ReceiptSaver.confirm(ReceiptSaver.Draft(rid, "Столовая", System.currentTimeMillis(), "KZT", 220.0, items(), ReceiptPlan.Mode.ITEMS, false, acc, null))
        val before = dao.opsOfReceipt(rid)
        assertTrue(before.all { it.tripId == thai.id })                       // прежнее поведение без выбора: активное путешествие
        val bal = balances(listOf(acc), dao.operationsOnce(), emptyList())[acc.id]!!
        assertEquals(4, ReceiptSaver.setTrip(before.map { it.id }, null))     // весь чек — вне путешествия
        val after = dao.opsOfReceipt(rid)
        assertTrue(after.all { it.tripId == null })
        before.forEach { b -> val a = after.single { it.id == b.id }
            assertEquals(b.amount, a.amount, 0.0); assertEquals(b.accountId, a.accountId); assertEquals(b.categoryId, a.categoryId)
            assertEquals(b.date, a.date); assertEquals(b.rate, a.rate, 0.0); assertEquals(b.receiptId, a.receiptId) }
        assertEquals(bal, balances(listOf(acc), dao.operationsOnce(), emptyList())[acc.id]!!, 1e-9)
        assertEquals(0, ReceiptSaver.setTrip(before.map { it.id }, null))     // повтор — без изменений
    }

    @Test fun tripStatus_order() {
        val now = 1_000_000_000_000L
        val a = TripEntity(id = "a", name = "A", country = "", currency = "", start = now - 1000)
        val p = TripEntity(id = "p", name = "P", country = "", currency = "", start = now + 1000)
        val f = TripEntity(id = "f", name = "F", country = "", currency = "", start = now - 5000, end = now - 2000)
        assertEquals(TripStatus.State.ACTIVE, TripStatus.of(a, "a", now)); assertEquals(TripStatus.State.PLANNED, TripStatus.of(p, "a", now))
        assertEquals(TripStatus.State.FINISHED, TripStatus.of(f, "a", now))
        assertEquals(listOf("a", "p", "f"), TripStatus.ordered(listOf(f, p, a), "a", now).map { it.first.id })
        assertNull(TripStatus.defaultFor(listOf(f), "f"))                      // завершённое — не по умолчанию
    }
}
