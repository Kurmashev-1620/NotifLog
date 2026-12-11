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

/**
 * Этап 4 (UX-002, UX-003): текст подтверждения после записи и подсказки быстрого ввода.
 * Чистые расчёты по списку операций, без записи в базу. Данные — тестовые.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class QuickSaveTest {
    private val DAY = 86_400_000L
    private val now = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 13); set(Calendar.MINUTE, 0) }
    private val t = now.timeInMillis
    private val cafe = CategoryEntity(id = "cafe", name = "Кафе", type = OpType.EXPENSE, icon = "cafe", color = 0)
    private val roin = CategoryEntity(id = "roin", name = "Столовая Роин Ворлд", type = OpType.EXPENSE, icon = "cafe", color = 0, parentId = "cafe")
    private val food = CategoryEntity(id = "food", name = "Продукты", type = OpType.EXPENSE, icon = "cart", color = 0)
    private val cats = listOf(cafe, roin, food)

    private fun op(cat: String, amount: Double, at: Long, comment: String = "", type: String = OpType.EXPENSE, acc: String = "bdt",
                   cur: String = "BDT", deleted: Boolean = false) =
        OperationEntity(type = type, amount = amount, currency = cur, amountBase = amount, accountId = acc, categoryId = cat, date = at,
            comment = comment, deleted = deleted)

    @Test fun summary_expense_withTodayTotalAndBudget() {
        val saved = op("roin", 220.0, t, "Столовая")
        val ops = listOf(saved, op("food", 500.0, t - 3_600_000L), op("food", 1000.0, t - 2 * DAY), op("food", 50.0, t, deleted = true))
        val budget = BudgetEntity(categoryId = "cafe", amount = 5000.0, currency = "BDT")
        val l = SaveSummary.build(saved, false, cats, ops, listOf(budget), emptyList(), emptyList(), "BDT", now)
        assertEquals("Операция записана", l.title)
        assertEquals("−" + moneyRaw(220.0, "BDT"), l.amount)
        assertEquals("Кафе · Столовая Роин Ворлд", l.category)
        assertEquals("Расходы сегодня", l.todayLabel)
        assertEquals("сегодня — 220 + 500, вчерашние и удалённые не считаются", moneyRaw(720.0, "BDT"), l.todayValue)
        assertEquals("Остаток бюджета «Кафе»", l.budgetLabel)
        assertEquals(moneyRaw(4780.0, "BDT"), l.budgetValue)
        assertTrue(!l.budgetOver)
        // без бюджета строки нет
        assertNull(SaveSummary.build(saved, false, cats, ops, emptyList(), emptyList(), emptyList(), "BDT", now).budgetLabel)
        assertTrue(l.negative)
    }

    @Test fun summary_edit_pastDay_income_noBudget() {
        val past = op("food", 300.0, t - 5 * DAY)
        val l = SaveSummary.build(past, true, cats, listOf(past), listOf(BudgetEntity(amount = 100.0, currency = "BDT")), emptyList(), emptyList(), "BDT", now)
        assertEquals("Изменения сохранены", l.title)
        assertNull("запись не на сегодня — итог дня не показываем", l.todayValue)
        assertTrue(l.budgetLabel!!.contains("Все расходы за месяц"))
        val inc = op("food", 1000.0, t, type = OpType.INCOME)
        val li = SaveSummary.build(inc, false, cats, listOf(inc), listOf(BudgetEntity(amount = 100.0, currency = "BDT")), emptyList(), emptyList(), "BDT", now)
        assertEquals("+" + moneyRaw(1000.0, "BDT"), li.amount)
        assertNull("у дохода бюджета нет", li.budgetLabel)
        assertEquals("Доходы сегодня", li.todayLabel); assertEquals(moneyRaw(1000.0, "BDT"), li.todayValue)
    }

    @Test fun templates_frequentFirst_onlyRealPurchases() {
        val ops = listOf(
            op("roin", 220.0, t - DAY, "Столовая"), op("roin", 250.0, t - 2 * DAY, "столовая "), op("roin", 200.0, t - 3 * DAY, "Столовая"),
            op("food", 900.0, t - DAY, "Agora"),
            op("food", -100.0, t, "Возврат"),                               // возврат — не шаблон
            op("food", 70.0, t, ""),                                         // без продавца
            op("food", 999.0, t - 200 * DAY, "Старое"),                      // старше 90 дней
            op("food", 50.0, t, "Удалённое", deleted = true),
            op("food", 5000.0, t, "Зарплата", type = OpType.INCOME))
        val tpl = QuickInput.templates(ops, OpType.EXPENSE, t)
        assertEquals(listOf("Столовая", "Agora"), tpl.map { it.comment })
        assertEquals(3, tpl[0].times); assertEquals(220.0, tpl[0].amount, 0.0); assertEquals("roin", tpl[0].categoryId)
        assertEquals(listOf("Зарплата"), QuickInput.templates(ops, OpType.INCOME, t).map { it.comment })
    }

    @Test fun matches_suggestCategoryByMerchant() {
        val ops = listOf(op("roin", 220.0, t - DAY, "Столовая Роин"), op("roin", 220.0, t - 2 * DAY, "Столовая Роин"),
            op("food", 900.0, t - DAY, "Agora Gulshan"), op("cafe", 300.0, t - DAY, "Кафе у столовой"))
        assertEquals(emptyList<QuickInput.Template>(), QuickInput.matches(ops, OpType.EXPENSE, "с"))
        val m = QuickInput.matches(ops, OpType.EXPENSE, "стол")
        assertEquals("начало названия — первым", "Столовая Роин", m.first().comment)
        assertEquals(2, m.size)
        assertEquals("food", QuickInput.matches(ops, OpType.EXPENSE, "agora").single().categoryId)
    }

    @Test fun saveSound_shortAndNotClipped() {
        val pcm = com.kurmashev.moneta.ui.SaveSound.samples
        assertTrue("около 0,2 с", pcm.size in 8000..12000)
        val peak = pcm.maxOf { kotlin.math.abs(it.toInt()) }
        assertTrue("слышно", peak > 3000)
        assertTrue("без перегрузки", peak < Short.MAX_VALUE)
    }
}
