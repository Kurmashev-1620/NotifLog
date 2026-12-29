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
        MonetaApp.instance.prefs.activeTripId = ""; MonetaApp.instance.prefs.tripRules = ""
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
        val now = System.currentTimeMillis()
        val going = TripEntity(id = "trip-go", name = "Идёт", country = "", currency = "THB", start = now - 86_400_000L)   // поездка до 2.0: без даты конца, режим AUTO
        dao.upsertTrip(going)
        val rid = receipt()
        ReceiptSaver.confirm(ReceiptSaver.Draft(rid, "Столовая", System.currentTimeMillis(), "KZT", 220.0, items(), ReceiptPlan.Mode.ITEMS, false, acc, null))
        val before = dao.opsOfReceipt(rid)
        assertTrue(before.all { it.tripId == going.id })                      // без выбора на экране: поездка по датам и режиму AUTO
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

    @Test fun tripStatus_byDates_overlapNotPicked() {
        val day = 86_400_000L
        val now = TripStatus.dayStart(System.currentTimeMillis()) + 12 * 3_600_000L
        val p = TripEntity(id = "p", name = "P", country = "", currency = "THB", start = now + 10 * day, end = now + 20 * day)
        val a = TripEntity(id = "a", name = "A", country = "", currency = "THB", start = now - day, end = now + 2 * day)
        val f = TripEntity(id = "f", name = "F", country = "", currency = "", start = now - 30 * day, end = now - 20 * day)
        assertEquals(TripStatus.State.PLANNED, TripStatus.of(p, now)); assertEquals(TripStatus.State.ACTIVE, TripStatus.of(a, now))
        assertEquals(TripStatus.State.FINISHED, TripStatus.of(f, now))
        assertEquals(TripStatus.State.ACTIVE, TripStatus.of(a, TripStatus.dayEnd(a.end!!)))          // день завершения входит в поездку
        assertEquals(TripStatus.State.FINISHED, TripStatus.of(a, TripStatus.dayEnd(a.end!!) + 1))
        assertEquals(listOf("a", "p", "f"), TripStatus.ordered(listOf(f, p, a), now = now).map { it.first.id })
        val b = a.copy(id = "b", name = "B")
        assertEquals(null, TripStatus.singleAt(listOf(a, b), now))                                     // пересечение — не выбирать произвольно
    }

    @Test fun rules_modes_exceptions_evidence() {
        var store = "{}"
        TripRules.store = { store }; TripRules.save = { store = it }
        try {
            val now = System.currentTimeMillis()
            val t = TripEntity(id = "t", name = "Таиланд", country = "Таиланд", currency = "THB", start = now - 86_400_000L, end = now + 5 * 86_400_000L)
            val kaspi = AccountEntity(id = "k", name = "Kaspi Gold", currency = "KZT"); val cash = AccountEntity(id = "c", name = "Наличные ฿", currency = "THB")
            assertEquals(TripRules.Mode.AUTO, TripRules.modeOf("t"))                                     // поездка до 2.0 — как работала
            assertTrue(TripRules.suggest(now, kaspi, null, false, listOf(t), emptyList())!!.confident)
            assertNull(TripRules.suggest(now, kaspi, null, true, listOf(t), emptyList()))               // рассрочка/регулярный — никогда сам
            assertNull(TripRules.suggest(now + 30 * 86_400_000L, kaspi, null, false, listOf(t), emptyList()))   // после завершения — нет
            TripRules.setMode("t", TripRules.Mode.SMART)
            assertTrue(TripRules.suggest(now, cash, null, false, listOf(t), emptyList())!!.confident)    // счёт в местной валюте
            assertFalse(TripRules.suggest(now, kaspi, "cat", false, listOf(t), emptyList())!!.confident) // только даты — недостаточно
            val hist = (1..4).map { OperationEntity(type = OpType.EXPENSE, amount = 1.0, currency = "KZT", amountBase = 1.0, accountId = "k", categoryId = "hotel", date = now, tripId = "old") }
            assertTrue(TripRules.suggest(now, kaspi, "hotel", false, listOf(t), hist)!!.confident)       // категория обычно в поездках
            TripRules.setMode("t", TripRules.Mode.MANUAL)
            assertNull(TripRules.suggest(now, cash, null, false, listOf(t), emptyList()))
            TripRules.merge("""{"t":{"mode":"AUTO"},"x":{"mode":"SMART"}}""")                        // копия не перезаписывает свои настройки
            assertEquals(TripRules.Mode.MANUAL, TripRules.modeOf("t")); assertEquals(TripRules.Mode.SMART, TripRules.modeOf("x"))
        } finally {
            TripRules.store = { MonetaApp.instance.prefs.tripRules }; TripRules.save = { MonetaApp.instance.prefs.tripRules = it }
        }
    }

    @Test fun stats_fullCost_beforeDuringAfter_refunds_perDayOnlyDuring() {
        val day = 86_400_000L
        val s0 = TripStatus.dayStart(System.currentTimeMillis()) - 20 * day
        val t = TripEntity(id = "t", name = "T", country = "", currency = "THB", start = s0, end = TripStatus.dayEnd(s0 + 9 * day))    // 10 дней
        fun e(v: Double, d: Long, type: String = OpType.EXPENSE) = OperationEntity(type = type, amount = v, currency = "KZT", amountBase = v, accountId = "a", categoryId = "c", date = d, tripId = "t")
        // возврат покупки — отрицательный расход; зарплата (доход) в датах поездки стоимость не уменьшает (TRIP-INC-001)
        val ops = listOf(e(200000.0, s0 - 30 * day), e(100000.0, s0 + day), e(50000.0, s0 + 5 * day), e(5000.0, s0 + 12 * day), e(-15000.0, s0 + 13 * day),
            e(300000.0, s0 + 2 * day, OpType.INCOME),
            OperationEntity(type = OpType.EXPENSE, amount = 999.0, currency = "KZT", amountBase = 999.0, accountId = "a", categoryId = "c", date = s0 + day))  // не в поездке
        val st = TripStats.of(t, ops, { it })
        assertEquals(355000.0, st.total, 0.0); assertEquals(200000.0, st.before, 0.0); assertEquals(150000.0, st.during, 0.0); assertEquals(-10000.0, st.after, 0.0)
        assertEquals(15000.0, st.refunds, 0.0); assertEquals(340000.0, st.net, 0.0); assertEquals(1, st.incomes)
        assertEquals(15000.0, st.perDay!!, 1e-9)                                                          // 150 000 / 10 дней, без билетов заранее
        assertEquals(10, st.days)
    }
}
