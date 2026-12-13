package com.kurmashev.moneta

import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.ui.WrappedImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

/** Блок 4: Wrapped за любой период; при экспорте картинкой суммы скрыты по умолчанию */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WrappedPeriodsTest {
    private val DAY = 86_400_000L
    private fun at(y: Int, m0: Int, d: Int) = Calendar.getInstance().apply { clear(); set(y, m0, d, 12, 0) }.timeInMillis
    private val now = at(2026, 11, 12)
    private val cats = listOf(
        CategoryEntity(id = "food", name = "Еда", type = OpType.EXPENSE, icon = "x", color = 0),
        CategoryEntity(id = "salary", name = "Зарплата", type = OpType.INCOME, icon = "x", color = 0))
    private var n = 0
    private fun op(date: Long, amount: Double, type: String = OpType.EXPENSE, cur: String = "KZT", comment: String = "") =
        OperationEntity(id = "o${n++}", type = type, amount = amount, currency = cur, amountBase = amount, accountId = "a",
            categoryId = if (type == OpType.INCOME) "salary" else "food", date = date, comment = comment)

    @Test fun periods_haveRightBounds() {
        val q = Wrapped.period(Wrapped.Span.QUARTER, 0, emptyList(), now)
        assertEquals(at(2026, 9, 1) - 12 * 3600_000L, q.from)
        assertEquals("IV квартал 2026", q.label)
        val pq = Wrapped.period(Wrapped.Span.QUARTER, -1, emptyList(), now)
        assertEquals("III квартал 2026", pq.label)
        val y = Wrapped.period(Wrapped.Span.YEAR, -1, emptyList(), now)
        assertEquals("2025", y.label)
        val all = Wrapped.period(Wrapped.Span.ALL, 0, listOf(op(at(2019, 4, 3), 10.0)), now)
        assertEquals(startOfDay(at(2019, 4, 3)), all.from); assertEquals(Long.MAX_VALUE, all.to)
        val d = Wrapped.period(Wrapped.Span.DAY, 0, emptyList(), now)
        assertEquals(startOfDay(now), d.from); assertEquals(startOfDay(now) + DAY, d.to)
    }

    @Test fun week_onlyOpsOfThatWeek_noMonthsCard() {
        val ops = (0..3).map { op(now - it * DAY, 1000.0, comment = "Magnum") } + op(now - 40 * DAY, 99999.0)
        val p = Wrapped.period(Wrapped.Span.WEEK, 0, ops, now)
        val inWeek = ops.count { it.date >= p.from && it.date < p.to }
        val c = Wrapped.cards(p, ops, cats, emptyList(), emptyList()) { "%.0f".format(it) }
        assertEquals("Твоя неделя", c.first().label)
        assertEquals("$inWeek", c.first().value)
        assertFalse(c.any { it.id == "months" })
        assertFalse(c.any { it.note.contains("99999") })
    }

    @Test fun result_currencies_and_hiddenExport() {
        val ops = (1..6).map { op(at(2026, 10, it), 1000.0) } + op(at(2026, 10, 20), 50000.0, OpType.INCOME) +
            op(at(2026, 10, 21), 300.0, cur = "THB")
        val p = Wrapped.period(Wrapped.Span.MONTH, -1, ops, now)
        assertEquals("Ноябрь 2026", p.label)
        val shown = Wrapped.cards(p, ops, cats, emptyList(), emptyList()) { "%.0f".format(it) }
        val r = shown.first { it.id == "result" }
        assertEquals("+43700", r.value)
        assertTrue(shown.any { it.id == "currencies" && it.value == "2" })
        assertTrue(shown.any { it.id == "avg" })
        // экспорт без сумм: ни одного числа из сумм, карточек результата и средней покупки нет
        val hidden = WrappedImage.forExport(Wrapped.cards(p, ops, cats, emptyList(), emptyList()) { WrappedImage.HIDDEN }, amounts = false)
        assertFalse(hidden.any { it.id == "result" || it.id == "avg" })
        val text = hidden.joinToString(" ") { "${it.value} ${it.title} ${it.note}" }
        listOf("1000", "50000", "6300", "300").forEach { assertFalse(it, text.contains(it)) }
        assertTrue(text.contains(WrappedImage.HIDDEN))
        val bmp = WrappedImage.render(p, hidden)
        assertEquals(1080, bmp.width); assertTrue(bmp.height > 400)
    }

    @Test fun oldYearCall_stillWorks_andNoFavouriteClaim() {
        val ops = (1..6).map { op(at(2026, it, 3), 500.0, comment = "Coffee Boom") }
        val c = Wrapped.cards(2026, ops, cats, emptyList(), emptyList()) { "%.0f".format(it) }
        assertEquals("Твой 2026 год", c.first().label)
        val place = c.first { it.id == "place" }
        assertEquals("Чаще всего", place.label)
        assertFalse(c.any { it.label.contains("Любим") })
    }
}
