package com.kurmashev.moneta

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.kurmashev.moneta.data.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

/** Геймификация: опыт за качество учёта и без накрутки; Wrapped — только карточки с реальными данными */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ProgressWrappedTest {
    private lateinit var ctx: Context
    private val food = CategoryEntity("food", "Еда", OpType.EXPENSE, "restaurant", 0xFFFF9800)
    private val coffee = CategoryEntity("coffee", "Кофе", OpType.EXPENSE, "coffee", 0xFF795548, parentId = "food")
    private val other = CategoryEntity("other", "Другое", OpType.EXPENSE, "other", 0xFF9AA5A0)
    private val cats = listOf(food, coffee, other)
    private val acc = AccountEntity(id = "a", name = "Kaspi", currency = "KZT")

    @Before fun setUp() { ctx = ApplicationProvider.getApplicationContext(); Progress.clear(ctx) }

    private fun at(y: Int, m0: Int, d: Int) = Calendar.getInstance().apply { clear(); set(y, m0, d, 12, 0) }.timeInMillis
    private fun op(amount: Double, cat: String, date: Long, source: String = Source.MANUAL, deleted: Boolean = false,
                   comment: String = "", receipt: String? = null, id: String = newId()) =
        OperationEntity(id = id, type = OpType.EXPENSE, amount = amount, currency = "KZT", amountBase = amount, accountId = "a",
            categoryId = cat, date = date, source = source, deleted = deleted, comment = comment, receiptId = receipt)
    private fun input(ops: List<OperationEntity>, receipts: List<ReceiptEntity> = emptyList(), rules: Int = 0, now: Long = at(2026, 11, 10)) =
        Progress.Input(ops, receipts, rules, 0, listOf(acc), emptyList(), cats, Progress.load(ctx), now)

    @Test fun levels() {
        // Game 2.0: 1000 уровней, кривая А
        assertEquals("Стажёр", Progress.level(0).name)
        assertEquals(2, Progress.level(10).number)
        assertEquals("Аналитик Уолл-стрит", Progress.level(21885).name)
        assertNull(Progress.level(1_000_000).to)
    }

    @Test fun xp_isDerivedFromData_noGainFromDeleteOrImport() {
        val d = at(2026, 11, 8)
        val a = op(100.0, "food", d, id = "x1"); val b = op(200.0, "food", d)
        val base = listOf(a, b, op(50.0, "food", d, source = Source.IMPORT), op(70.0, "food", d, deleted = true))
        val r = ReceiptEntity(date = d, store = "Magnum", total = 300.0, currency = "KZT", accountId = "a", imagePath = "", itemsJson = "[]")
        val s1 = Progress.compute(input(base, listOf(r), rules = 1))
        assertEquals(2 * 5 + 15 + 15, s1.dataXp)
        // удалить и записать ту же операцию заново — опыт тот же
        val again = base.map { if (it.id == "x1") it.copy(deleted = true) else it } + a.copy(id = "x2")
        assertEquals(s1.xp, Progress.compute(input(again, listOf(r), rules = 1)).xp)
    }

    @Test fun importedHistory_analyzedByOpRules_onlyWhenOwnerApplies() {
        val d1 = at(2024, 0, 5); val d2 = at(2024, 0, 6)
        val ops = listOf(op(10.0, "food", d1, source = Source.IMPORT), op(20.0, "food", d1, source = Source.IMPORT),
            op(30.0, "food", d2, source = Source.IMPORT), op(1.0, "food", d2, source = Source.IMPORT, deleted = true),
            op(40.0, "food", at(2026, 11, 8)))
        val off = Progress.compute(input(ops))
        assertEquals(5, off.dataXp); assertEquals(3, off.historyOps)
        val r = Progress.analyzeHistory(ops, off)
        assertEquals(3, r.ops); assertEquals(2, r.days); assertEquals(15, r.xp); assertEquals(20 + off.achXp, r.xpAfter)
        assertEquals(d1, r.from)
        Progress.setHistory(ctx, true)
        assertEquals(5 + 3 * Progress.XP_OP, Progress.compute(input(ops)).dataXp)   // по тем же правилам, что и новые
        Progress.setHistory(ctx, false)
        assertEquals(5, Progress.compute(input(ops)).dataXp)
    }

    @Test fun reviewsAndReconcile_countOncePerPeriod() {
        val now = at(2026, 11, 10)
        assertTrue(Progress.markWeekReview(ctx, now)); assertFalse(Progress.markWeekReview(ctx, now + 3600_000))
        assertTrue(Progress.markReconcile(ctx, "a", true, now)); assertFalse(Progress.markReconcile(ctx, "a", true, now + 60_000))
        val s = Progress.compute(input(listOf(op(10.0, "food", now)), now = now))
        assertEquals(5 + Progress.XP_WEEK + Progress.XP_RECONCILE, s.dataXp)
        assertTrue(s.achievements.first { it.id == "exact" }.done)
        assertTrue(s.tasks.first { it.id == "review" }.done)
        // задание засчитывается один раз
        val got = Progress.claimTasks(ctx, s)
        assertTrue(got >= 40)
        assertEquals(0, Progress.claimTasks(ctx, s))
    }

    @Test fun sortTask_tracksSnapshotOfUncategorized() {
        val now = at(2026, 11, 10)
        val u1 = op(10.0, "other", now, id = "u1"); val u2 = op(20.0, "missing", now, id = "u2")
        val snap = Progress.sortSnapshot(ctx, Progress.weekKey(now), Progress.uncategorized(listOf(u1, u2), cats))
        assertEquals(setOf("u1", "u2"), snap)
        val fixed = listOf(u1.copy(categoryId = "food"), u2)
        val t = Progress.compute(input(fixed, now = now), snap).tasks.first { it.id == "sort" }
        assertEquals(1, t.have); assertEquals(2, t.need)
    }

    @Test fun wrapped_hidesCardsWithoutData() {
        val fmt: (Double) -> String = { "%.0f".format(it) }
        assertTrue(Wrapped.cards(2026, emptyList(), cats, emptyList(), emptyList(), fmt).isEmpty())
        val few = listOf(op(100.0, "food", at(2026, 2, 1)), op(50.0, "food", at(2026, 2, 2)))
        assertEquals(listOf("year"), Wrapped.cards(2026, few, cats, emptyList(), emptyList(), fmt).map { it.id })
        val many = (1..6).map { op(500.0, "coffee", at(2026, it, 3), comment = "Coffee Boom") } + op(9000.0, "other", at(2026, 5, 9))
        val ids = Wrapped.cards(2026, many, cats, emptyList(), emptyList(), fmt).map { it.id }
        assertTrue("place" in ids); assertTrue("coffee" in ids); assertTrue("months" in ids); assertTrue("category" in ids)
        assertFalse("trips" in ids); assertFalse("receipts" in ids)
        assertEquals("покупки кофе", Wrapped.plural(3, "покупка кофе", "покупки кофе", "покупок кофе"))
        assertEquals("покупок кофе", Wrapped.plural(11, "покупка кофе", "покупки кофе", "покупок кофе"))
    }
}
