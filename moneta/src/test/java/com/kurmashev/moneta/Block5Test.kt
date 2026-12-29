package com.kurmashev.moneta

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.kurmashev.moneta.data.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

/** Блок 5: комиссии в итоге поездки, «Мастер бюджета», задание «Обзор месяца» */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Block5Test {
    private lateinit var ctx: Context
    private val food = CategoryEntity("food", "Еда", OpType.EXPENSE, "restaurant", 0xFFFF9800)
    private val fees = CategoryEntity("fees", "Комиссии", OpType.EXPENSE, "fee", 0xFF9AA5A0)
    private val acc = AccountEntity(id = "a", name = "Kaspi", currency = "KZT")
    private fun at(y: Int, m0: Int, d: Int) = Calendar.getInstance().apply { clear(); set(y, m0, d, 12, 0) }.timeInMillis
    private fun op(amount: Double, date: Long, cat: String = "food", trip: String? = null, key: String? = null, type: String = OpType.EXPENSE) =
        OperationEntity(id = newId(), type = type, amount = amount, currency = "KZT", amountBase = amount, accountId = "a",
            categoryId = cat, date = date, tripId = trip, importKey = key)

    @Before fun setUp() { ctx = ApplicationProvider.getApplicationContext(); Progress.clear(ctx) }

    @Test fun trip_feesShownSeparately_includedInTotalOnce() {
        val t = TripEntity(id = "t", name = "Таиланд", country = "Таиланд", currency = "THB", start = at(2026, 11, 21), end = at(2027, 0, 2))
        val ops = listOf(op(10000.0, at(2026, 11, 22), trip = "t"), op(500.0, at(2026, 11, 22), "fees", "t"),
            op(300.0, at(2026, 11, 23), trip = "t", key = "fee:abc"), op(2000.0, at(2026, 11, 24), trip = "t", type = OpType.INCOME))
        val s = TripStats.of(t, ops, { it }, at(2027, 0, 5), TripStats.feeOf(listOf(food, fees)))
        assertEquals(10800.0, s.total, 0.001)
        assertEquals(800.0, s.fees, 0.001)
        assertEquals(10800.0, s.net, 0.001)     // доход 2000 в поездке стоимость не уменьшает (TRIP-INC-001)
        assertEquals(300.0, TripStats.of(t, ops, { it }, at(2027, 0, 5)).fees, 0.001)     // без категорий — только комиссия перевода
    }

    @Test fun budgetMaster_onlyFinishedMonths_afterBudgetExisted_withRealSpending() {
        val now = at(2026, 11, 12)
        val b = BudgetEntity(id = "b", categoryId = "food", amount = 10_000.0, currency = "KZT", updatedAt = at(2026, 8, 1))
        val ops = (1..6).map { op(1000.0, at(2026, 10, it)) } +              // ноябрь: 6 000 из 10 000 — в рамках
            (1..6).map { op(2000.0, at(2026, 9, it)) } +                     // октябрь: 12 000 — превышен
            (1..6).map { op(100.0, at(2026, 8, it + 2)) } +                  // сентябрь: бюджет заведён 1-го — не считается
            (1..6).map { op(50_000.0, at(2026, 11, it)) }                    // текущий месяц не завершён — не считается
        assertEquals(1, Progress.budgetMonths(listOf(b), ops, listOf(food), emptyList(), "KZT", now))
        assertEquals(0, Progress.budgetMonths(listOf(b.copy(updatedAt = now)), ops, listOf(food), emptyList(), "KZT", now))
        assertEquals(0, Progress.budgetMonths(listOf(b), (1..3).map { op(10.0, at(2026, 10, it)) }, listOf(food), emptyList(), "KZT", now))
        val s = Progress.compute(Progress.Input(ops, emptyList(), 0, 0, listOf(acc), emptyList(), listOf(food), Progress.load(ctx), now, 1), emptySet())
        assertTrue(s.achievements.first { it.id == "budget" }.done)
        val s0 = Progress.compute(Progress.Input(ops, emptyList(), 0, 0, listOf(acc), emptyList(), listOf(food), Progress.load(ctx), now), emptySet())
        assertFalse(s0.achievements.first { it.id == "budget" }.done)
    }

    @Test fun monthReviewTask() {
        val now = at(2026, 11, 12)
        fun st() = Progress.compute(Progress.Input(emptyList(), emptyList(), 0, 0, listOf(acc), emptyList(), listOf(food), Progress.load(ctx), now), emptySet())
        assertFalse(st().tasks.first { it.id == "m_review" }.done)
        Progress.markMonthReview(ctx, now)
        assertTrue(st().tasks.first { it.id == "m_review" }.done)
    }
}
