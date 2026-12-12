package com.kurmashev.moneta

import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.knowledge.*
import com.kurmashev.moneta.knowledge.ZeniInsights.Kind
import com.kurmashev.moneta.receipt.ReceiptAi
import com.kurmashev.moneta.receipt.ReceiptItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

/** Блок 3: наблюдения считаются локально, только при достаточных данных, у каждого есть период, способ и операции */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class InsightsTest {
    private val DAY = 86_400_000L
    private val now = Calendar.getInstance().apply { clear(); set(2026, 11, 12, 12, 0) }.timeInMillis
    private val food = CategoryEntity(id = "food", name = "Еда", type = OpType.EXPENSE, icon = "x", color = 0)
    private val cafe = CategoryEntity(id = "cafe", name = "Кафе", type = OpType.EXPENSE, icon = "x", color = 0, parentId = "food")
    private val taxi = CategoryEntity(id = "taxi", name = "Такси", type = OpType.EXPENSE, icon = "x", color = 0)
    private val cats = listOf(food, cafe, taxi)
    private fun op(daysAgo: Int, amount: Double, cat: String = "food", type: String = OpType.EXPENSE, deleted: Boolean = false, receipt: String? = null, id: String? = null,
                   trip: String? = null) =
        OperationEntity(id = id ?: "o-$daysAgo-$cat-$amount-$type-$trip", type = type, amount = amount, currency = "KZT", amountBase = amount,
            accountId = "a", categoryId = cat, date = now - daysAgo * DAY, deleted = deleted, receiptId = receipt, tripId = trip)

    private fun build(ops: List<OperationEntity>, budgets: List<BudgetState> = emptyList(),
                      receipts: List<ReceiptEntity> = emptyList(), products: List<KnProduct> = emptyList()) =
        ZeniInsights.build(ops, cats, "KZT", now, receipts, products, budgets, emptyList())

    @Test fun categoryChange_withSubcategories_periodMethodAndOps() {
        val ops = (1..12).map { op(it, 1000.0, if (it % 2 == 0) "cafe" else "food") } + (35..46).map { op(it, 500.0) }
        val l = build(ops)
        val ch = l.first { it.kind == Kind.CATEGORY_CHANGE }
        assertEquals("«Еда»: больше на 100 %", ch.title)                // кафе — подкатегория еды, считается вместе
        assertEquals(24, ch.opIds.size)
        assertTrue(ch.period.isNotBlank() && ch.method.isNotBlank() && ch.source.contains("переводы"))
        assertTrue(l.any { it.kind == Kind.AVG_PURCHASE && it.title.contains("выросла на 100 %") })
        assertTrue(l.any { it.kind == Kind.CATEGORY_SHARE })
    }

    @Test fun tooLittleData_noInsights_deletedAndIncomeIgnored() {
        val ops = (1..5).map { op(it, 1000.0) } + (35..40).map { op(it, 100.0) } +
            (1..20).map { op(it, 9999.0, deleted = true) } + (1..20).map { op(it, 5000.0, type = OpType.INCOME) }
        assertTrue(build(ops).isEmpty())
    }

    @Test fun smallChange_notShown() {
        val ops = (1..12).map { op(it, 1000.0) } + (35..46).map { op(it, 950.0) }        // +5 % — не наблюдение
        val l = build(ops)
        assertFalse(l.any { it.kind == Kind.CATEGORY_CHANGE || it.kind == Kind.AVG_PURCHASE })
    }

    @Test fun budget_onlyFrom80Percent() {
        val b1 = BudgetEntity(id = "b1", categoryId = "taxi", amount = 10_000.0, currency = "KZT")
        val b2 = BudgetEntity(id = "b2", categoryId = "food", amount = 10_000.0, currency = "KZT")
        val ops = listOf(op(0, 8500.0, "taxi"))
        val l = build(ops, listOf(BudgetState(b1, 8500.0, "Такси"), BudgetState(b2, 5000.0, "Еда")))
        val b = l.single { it.kind == Kind.BUDGET }
        assertEquals("«Такси»: использовано 85 % бюджета", b.title)
        assertEquals(listOf(ops[0].id), b.opIds)
    }

    @Test fun priceChange_sameCurrencyOnly_linkedToOps() {
        val p = KnProduct("p-1", "МОЛОКО", "молоко")
        fun r(id: String, daysAgo: Int, price: Double, cur: String = "KZT") = ReceiptEntity(id = id, date = now - daysAgo * DAY, store = "Small",
            total = price, currency = cur, accountId = "a", imagePath = "",
            itemsJson = ReceiptAi.itemsToJson(listOf(ReceiptItem("МОЛОКО", 1.0, price, price, "Еда", productId = "p-1"))),
            status = ReceiptStatus.CONFIRMED)
        val receipts = listOf(r("r1", 100, 400.0), r("r2", 50, 420.0), r("r3", 5, 480.0), r("r4", 3, 10.0, "THB"))
        val ops = listOf(op(100, 400.0, receipt = "r1", id = "x1"), op(5, 480.0, receipt = "r3", id = "x3"))
        val i = build(ops, receipts = receipts, products = listOf(p)).single { it.kind == Kind.PRICE_CHANGE }
        assertEquals("МОЛОКО: подорожал на 20 %", i.title)
        assertEquals("KZT", i.currency)
        assertEquals(listOf("x3", "x1"), i.opIds)
    }

    @Test fun incompletePreviousWindow_noComparison() {
        // сейчас записано много, раньше — мало (пробел в учёте или импорт): сравнивать нельзя, даже при большой разнице
        val ops = (1..29).flatMap { d -> listOf(op(d, 300.0), op(d, 400.0, "taxi"), op(d, 200.0, "cafe")) } +
            (31..40).map { op(it, 60_000.0) }
        val l = build(ops)
        assertFalse(l.any { it.kind == Kind.CATEGORY_CHANGE || it.kind == Kind.AVG_PURCHASE })
        assertFalse(ZeniInsights.comparable(ops.filter { it.date > now - 30 * DAY }, ops.filter { it.date <= now - 30 * DAY }))
    }

    @Test fun tripExpenses_notInComparisons() {
        val ops = (1..12).map { op(it, 1000.0) } + (35..46).map { op(it, 1000.0) } +
            (1..12).map { op(it, 50_000.0, "taxi", trip = "th") }                  // поездка в текущем окне
        val l = build(ops)
        assertFalse(l.any { it.kind == Kind.CATEGORY_CHANGE || it.kind == Kind.AVG_PURCHASE })
        assertTrue(l.none { k -> k.kind == Kind.CATEGORY_CHANGE && k.opIds.any { it.endsWith("-th") } })
    }
}
