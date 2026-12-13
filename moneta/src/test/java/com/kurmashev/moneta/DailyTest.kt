package com.kurmashev.moneta

import com.kurmashev.moneta.data.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

/** ZENI Daily и финансовый календарь: только реальные операции, сравнение со средним — лишь при достаточной истории */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DailyTest {
    private val food = CategoryEntity("food", "Еда", OpType.EXPENSE, "restaurant", 0xFFFF9800)
    private val lunch = CategoryEntity("lunch", "Обед", OpType.EXPENSE, "restaurant", 0xFFFF9800, parentId = "food")
    private val shop = CategoryEntity("shop", "Магазин", OpType.EXPENSE, "cart", 0xFF4CAF50)
    private val pay = CategoryEntity("pay", "Зарплата", OpType.INCOME, "work", 0xFF2196F3)
    private val cats = listOf(food, lunch, shop, pay)

    private fun at(y: Int, m0: Int, d: Int, h: Int = 12) =
        Calendar.getInstance().apply { clear(); set(y, m0, d, h, 0) }.timeInMillis

    private fun op(amount: Double, cat: String, date: Long, type: String = OpType.EXPENSE, receipt: String? = null, deleted: Boolean = false) =
        OperationEntity(type = type, amount = amount, currency = "KZT", amountBase = amount, accountId = "a", categoryId = cat,
            date = date, receiptId = receipt, deleted = deleted)

    @Test fun dayTotals_countsOnlyThatDay_andIgnoresDeleted() {
        val ops = listOf(
            op(1000.0, "lunch", at(2026, 11, 10, 13), receipt = "r1"),
            op(500.0, "shop", at(2026, 11, 10, 18), receipt = "r1"),
            op(300.0, "food", at(2026, 11, 10, 9)),
            op(999.0, "shop", at(2026, 11, 10, 20), deleted = true),
            op(700.0, "shop", at(2026, 11, 11, 10)),
            op(5000.0, "pay", at(2026, 11, 10, 10), type = OpType.INCOME))
        val d = Daily.of(at(2026, 11, 10), ops, cats)
        assertEquals(1800.0, d.spent, 0.001)
        assertEquals(5000.0, d.earned, 0.001)
        assertEquals(3, d.purchases)
        assertEquals(1, d.receipts)
        assertEquals(2, d.categories)            // «Еда» (вместе с «Обед») и «Магазин»
        assertEquals(4, d.lines.size)
        assertEquals("Еда", d.lines.first().title) // 09:00 — первая по времени
        assertEquals("Обед", d.lines[2].sub)
        assertTrue(d.summary!!.contains("Еда"))
        assertNull("мало истории — без сравнения", d.vsAverage)
    }

    @Test fun vsAverage_needsSevenDaysOfHistory() {
        val hist = (1..10).map { op(1000.0, "shop", at(2026, 10, 20 + it)) }   // 21–30 ноября по 1000
        val today = op(800.0, "shop", at(2026, 11, 1))
        val d = Daily.of(at(2026, 11, 1), hist + today, cats)
        assertEquals(-20, d.vsAverage)
        // только 3 дня истории — сравнения нет
        val short = listOf(op(1000.0, "shop", at(2026, 10, 28)), today)
        assertNull(Daily.of(at(2026, 11, 1), short, cats).vsAverage)
    }

    @Test fun emptyDay_hasNoSummary() {
        val d = Daily.of(at(2026, 11, 5), emptyList(), cats)
        assertEquals(0.0, d.spent, 0.0); assertNull(d.summary); assertNull(d.vsAverage)
    }

    @Test fun calendar_levelsAndBlanks() {
        val ops = listOf(op(100.0, "shop", at(2026, 11, 1)), op(100.0, "shop", at(2026, 11, 1)),
            op(100.0, "shop", at(2026, 11, 1)), op(100.0, "shop", at(2026, 11, 1)),
            op(5000.0, "shop", at(2026, 11, 2)), op(1.0, "shop", at(2026, 10, 30)))
        val act = Daily.month(2026, 11, ops, bySpend = false)
        assertEquals(31, act.size)
        assertEquals(4, act[0].ops); assertEquals(4, act[0].level)
        assertEquals(1, act[1].ops); assertTrue(act[1].level in 1..2)
        assertEquals(0, act[2].level)
        val sp = Daily.month(2026, 11, ops, bySpend = true)
        assertEquals(4, sp[1].level); assertTrue(sp[0].level < 4)
        assertEquals(1, Daily.leadingBlanks(2026, 11))   // 1 декабря 2026 — вторник
    }
}
