package com.kurmashev.moneta

import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.google.*
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

/**
 * ZENI — Google Sheets Professional Light: порядок листов и постоянные ID, светлая палитра без тёмных заливок,
 * строгие технические листы без объединений, повторяемость раскладки, финансовые расчёты (группы счетов без пересечений,
 * переводы не доходы/расходы, норма за год — не среднее месячных, деление на ноль — «н/п»), формулы с разделителями ru_RU,
 * фильтры не перезаписываются. Данные — тестовые.
 */
class ProSheetsTest {
    private val tz = TimeZone.getTimeZone("Asia/Dhaka")
    private fun at(y: Int, m: Int, d: Int) = Calendar.getInstance(tz).apply { clear(); set(y, m - 1, d, 12, 0) }.timeInMillis

    private val food = CategoryEntity(id = "c1", name = "Продукты", type = OpType.EXPENSE, icon = "cart", color = 0)
    private val cafe = CategoryEntity(id = "c3", name = "Кафе", type = OpType.EXPENSE, icon = "restaurant", color = 0)
    private val cafeSub = CategoryEntity(id = "c4", name = "Столовая", type = OpType.EXPENSE, icon = "restaurant", color = 0, parentId = "c3")
    private val salary = CategoryEntity(id = "c2", name = "Зарплата", type = OpType.INCOME, icon = "salary", color = 0)
    private val accs = listOf(
        AccountEntity(id = "a1", name = "Карта", currency = "KZT", kind = "card"),
        AccountEntity(id = "a2", name = "Депозит", currency = "KZT", kind = "deposit"),
        AccountEntity(id = "a3", name = "Брокер", currency = "USD", kind = "invest"),
        AccountEntity(id = "a4", name = "Кошелёк", currency = "KZT"),                 // тип не назначен
        AccountEntity(id = "a5", name = "Скрытый", currency = "KZT", kind = "cash", hidden = true))
    private fun op(id: String, type: String, sum: Double, cat: String, date: Long, acc: String = "a1") =
        OperationEntity(id = id, type = type, amount = sum, currency = "KZT", amountBase = sum, accountId = acc, categoryId = cat, date = date)
    private val ops = listOf(
        op("o1", OpType.EXPENSE, 300.0, "c1", at(2025, 6, 10)),                       // 2025: доходов нет
        op("o2", OpType.INCOME, 1000.0, "c2", at(2026, 3, 5)),
        op("o3", OpType.EXPENSE, 250.0, "c1", at(2026, 3, 7)),
        op("o4", OpType.EXPENSE, 150.0, "c4", at(2026, 11, 20)))
    private val transfer = TransferEntity(id = "t1", fromAccountId = "a1", toAccountId = "a2", fromAmount = 200.0, toAmount = 200.0, date = at(2026, 4, 1))
    private val now = Calendar.getInstance(tz).apply { clear(); set(2026, Calendar.DECEMBER, 8, 12, 0) }
    private fun input(budgets: List<BudgetEntity> = emptyList()) = Boards.Input(ops, listOf(transfer), listOf(food, cafe, cafeSub, salary), accs,
        mapOf("a1" to 1000.0, "a2" to 2000.0, "a3" to 10.0, "a4" to 500.0, "a5" to 9999.0),
        listOf(RateEntity("2026-12-08", "KZT", 500.0), RateEntity("2026-12-08", "USD", 1.0)),
        budgets, emptyList(), emptyList(), 0, "KZT", now, tz)

    @Test fun sheetOrder_idsStable_twoUserSheetsFirst_calcHidden() {
        val s = Pro.SHEETS
        assertEquals(listOf(SheetRows.DASH, Pro.OVERVIEW), s.take(2).map { it.title })
        assertEquals(listOf(0, 7, 1, 2, 3, 4, 6, 5), s.take(8).map { it.id })                        // прежние sheetId
        assertEquals(listOf("Операции", "Переводы", "Счета", "Категории"), s.drop(2).take(4).map { it.title })  // названия технических листов прежние
        val layout = ProFormat.layout(emptyList(), "ZENI")
        val calc = (0 until layout.length()).mapNotNull { layout.getJSONObject(it).optJSONObject("addSheet")?.getJSONObject("properties") }
            .single { it.getInt("sheetId") == Pro.CALC_ID }
        assertEquals(Pro.CALC, calc.getString("title")); assertTrue(calc.getBoolean("hidden"))
    }

    @Test fun lightPalette_noDarkFills_technicalWithoutMerges_repeatable() {
        val existing = listOf(SheetFormat.SheetInfo(1, "Операции", listOf(11, 12), 2, listOf(99)), SheetFormat.SheetInfo(7, "Обзор", emptyList(), 0, emptyList()))
        val req = ProFormat.layout(existing, "ZENI")
        val all = (0 until req.length()).map { req.getJSONObject(it) }
        // повторное применение: прежние чередования, условные форматы и графики снимаются, новые добавляются по одному на лист
        assertEquals(2, all.count { it.has("deleteBanding") }); assertEquals(2, all.count { it.has("deleteConditionalFormatRule") })
        assertEquals(1, all.count { it.has("deleteEmbeddedObject") })
        assertEquals(ProFormat.TECH.size, all.count { it.has("addBanding") })
        assertEquals(ProFormat.TECH.size, all.count { it.has("setBasicFilter") })
        assertTrue(all.none { it.has("mergeCells") })                                                  // в технических листах нет объединений
        assertTrue(all.any { it.optJSONObject("updateSheetProperties")?.getJSONObject("properties")?.optString("title") == Pro.OVERVIEW })
        // ни одной тёмной заливки во всём оформлении, включая пользовательские листы
        val i = input()
        val boards = JSONArray().apply {
            listOf(ProFormat.layout(existing, "ZENI"), ProFormat.board(Pro.dashboard(i), emptyList()), ProFormat.board(Pro.overview(i), emptyList()),
                ProFormat.calc(Pro.calc(i)), SheetFormat.analysis(emptyList(), SheetFormat.LIGHT)).forEach { a -> for (k in 0 until a.length()) put(a.get(k)) }
        }
        fun dark(o: Any?): Boolean = when (o) {
            is JSONObject -> o.keys().asSequence().any { k -> (k == "backgroundColor" && o.optJSONObject(k)?.let { c ->
                c.optDouble("red", 0.0) < 0.3 && c.optDouble("green", 0.0) < 0.3 && c.optDouble("blue", 0.0) < 0.3 } == true) || dark(o.opt(k)) }
            is JSONArray -> (0 until o.length()).any { dark(o.get(it)) }
            else -> false
        }
        assertFalse(dark(boards))
        // графики: нативные, без сглаживания капитала, кольцевые — для долей
        val charts = (0 until boards.length()).map { boards.getJSONObject(it) }.filter { it.has("addChart") }.map { it.toString() }
        assertTrue(charts.isNotEmpty())
        assertTrue(charts.filter { it.contains("\"chartType\":\"LINE\"") }.all { it.contains("\"lineSmoothing\":false") })
        assertTrue(charts.any { it.contains("\"pieHole\":0.5") })
    }

    @Test fun money_groupsDisjoint_transfersNotIncome_yearRateNotAverage_zeroIncomeNotApplicable() {
        val i = input()
        val c = Pro.Calc(i)
        // группы счетов не пересекаются и в сумме дают общий капитал (скрытый счёт — не в итого)
        assertEquals(i.total, Pro.Group.values().sumOf { c.groupSum(it) }, 0.01)
        assertEquals(0.0, c.groupSum(Pro.Group.UNKNOWN), 0.01)
        assertEquals(1500.0, c.groupSum(Pro.Group.AVAILABLE), 0.01)                                     // «Кошелёк» без типа — авто, как в приложении
        assertEquals(Pro.Group.UNKNOWN, Pro.group(""))
        // переводы — не доходы и не расходы
        assertEquals(1000.0, i.ops.filter { it.type == OpType.INCOME }.sumOf { it.amountBase }, 0.0)
        val v = Pro.overview(i).values()
        val y26 = v.first { it.getOrNull(1) == "2026 (не завершён)" }
        assertEquals(1000.0, y26[2]); assertEquals(400.0, y26[3]); assertEquals(600.0, y26[4])
        assertEquals(0.6, y26[5] as Double, 1e-9)                                                       // (1000 − 400) / 1000
        val y25 = v.first { it.getOrNull(1) == "2025" }
        assertEquals("н/п", y25[5])                                                                     // доходов нет — неприменимо
        assertEquals(300.0 / 7, y25[6] as Double, 1.0)                                                  // июнь–декабрь
        // капитал на конец текущего месяца = текущий капитал
        val calc = Pro.calc(i).values()
        val lastCap = calc.drop(1).last { it[0] != "" }[1] as Double
        assertEquals(Math.round(i.total).toDouble(), lastCap, 0.0)
        // подкатегория — в столбце «верхний уровень» своей категорией-родителем
        assertEquals("Кафе", Pro.rootOf(ops[3], i))
        // все строки пользовательских листов одной ширины (запись без сдвигов)
        listOf(Pro.dashboard(i), Pro.overview(i), Pro.calc(i)).forEach { b -> assertEquals(1, b.values().map { it.size }.toSet().size) }
    }

    @Test fun formulas_localizedForRu_balanced_referExistingSheets() {
        val i = input(listOf(BudgetEntity(id = "b1", categoryId = "c1", amount = 500.0, currency = "KZT")))
        val sheets = Pro.SHEETS.map { it.title }.toSet()
        listOf(Pro.dashboard(i), Pro.overview(i), Pro.calc(i)).flatMap { it.formulaCells() }.forEach { (_, _, f) ->
            assertTrue(f.startsWith("="))
            val ru = Analysis.localize(f, true)
            var q = false; var depth = 0
            ru.forEach { ch -> if (ch == '"') q = !q else if (!q) { if (ch == ',') error("запятая вне кавычек: $ru"); if (ch == '(') depth++; if (ch == ')') depth-- } }
            assertEquals("скобки: $f", 0, depth); assertFalse("кавычки: $f", q)
            // дробных чисел в формулах нет: «30.4375» в таблице с русским языком — ошибка разбора (#ERROR!)
            assertFalse("дробное число: $f", Regex("\\d\\.\\d").containsMatchIn(f.replace(Regex("\"[^\"]*\""), "")))
            Regex("'([^']+)'!").findAll(f).forEach { m -> assertTrue("лист ${m.groupValues[1]}", m.groupValues[1] in sheets) }
            // деление защищено: норма — через IF(доходы>0), доли — только для непустых строк
            if (f.contains("/") && f.contains("Z")) assertTrue(f, f.contains("IF(") || f.contains("IFERROR") || f.contains("MAX("))
        }
        // 12 графиков, когда бюджеты есть; без бюджетов — 11 и пояснение вместо выдуманных значений
        assertEquals(12, Pro.dashboard(i).charts.size)
        val noBudgets = Pro.dashboard(input())
        assertEquals(11, noBudgets.charts.size)
        assertTrue(noBudgets.values().flatten().any { it.toString().contains("бюджеты не настроены") })
    }

    @Test fun accountsWithoutType_autoGroupLikeApp_restUnknown() {
        val dep = AccountEntity(id = "x1", name = "СберДепозит", currency = "RUB")
        val bybit = AccountEntity(id = "x2", name = "Bybit", currency = "USD", icon = "savings")
        val inv = AccountEntity(id = "x3", name = "BCC Инвестиции", currency = "KZT")
        val card = AccountEntity(id = "x4", name = "Kaspi Gold", currency = "KZT")
        val typed = AccountEntity(id = "x5", name = "Депозит", currency = "KZT", kind = "card")       // назначенный тип важнее названия
        assertEquals(Pro.Group.SAVINGS, Pro.groupOf(dep)); assertEquals(Pro.Group.SAVINGS, Pro.groupOf(bybit))
        assertEquals(Pro.Group.INVEST, Pro.groupOf(inv)); assertEquals(Pro.Group.AVAILABLE, Pro.groupOf(card))
        assertEquals(Pro.Group.CRYPTO, Pro.groupOf(AccountEntity(id = "x6", name = "Binance", currency = "USD")))
        assertEquals(Pro.Group.AVAILABLE, Pro.groupOf(typed))
        assertTrue(Pro.typeLabel(dep).endsWith("(авто)"))
    }

    @Test fun existingMerges_removedBeforeFreezing() {
        // основная таблица: старые листы с объединёнными ячейками — снятие объединений идёт раньше закрепления столбцов
        val existing = listOf(SheetFormat.SheetInfo(9, "Регулярные", emptyList(), 0, emptyList(), 26), SheetFormat.SheetInfo(7, "Обзор", emptyList(), 0, emptyList(), 26))
        val req = ProFormat.layout(existing, "ZENI")
        val all = (0 until req.length()).map { req.getJSONObject(it) }
        val firstUnmerge9 = all.indexOfFirst { it.optJSONObject("unmergeCells")?.getJSONObject("range")?.optInt("sheetId", -1) == 9 }
        val freeze9 = all.indexOfFirst { o -> o.optJSONObject("updateSheetProperties")?.getJSONObject("properties")?.let {
            it.optInt("sheetId") == 9 && it.has("gridProperties") && it.getJSONObject("gridProperties").has("frozenColumnCount") } == true }
        assertTrue(firstUnmerge9 >= 0 && freeze9 > firstUnmerge9)
    }

    @Test fun filters_allOption_andGarbageIgnored() {
        val i = input()
        val calc = Pro.calc(i)
        val v = calc.values()
        // в каждом выпадающем списке первым идёт «Все»
        listOf(37, 38, 39, 40).forEach { col -> assertEquals(Pro.ALL, v[1][col]) }
        // ячейки фильтров читает только «Расчёты» (проверенные значения), остальные формулы — уже проверенные
        val f = calc.formulaCells().associate { (r, c, x) -> (r to c) to x }
        assertTrue(f.getValue(13 to 42).contains("ISNUMBER('Дашборд'!\$B\$6)"))                       // год «6675307» — не год
        assertTrue(f.getValue(19 to 42).contains("\"${Pro.ALL}\""))
        val direct = listOf(Pro.dashboard(i), Pro.overview(i)).flatMap { it.formulaCells() }.map { it.third } +
            calc.formulaCells().filter { (r, c, _) -> !(c == 42 && r in 13..19) && !(c == 45 && r in 6..7) }.map { it.third }
        assertTrue(direct.none { it.contains("'Дашборд'!\$B\$6") || it.contains("'Финансовый обзор'!\$B\$6") })
    }

    @Test fun filterRows_notClearedNorWritten() {
        val d = Pro.dashboard(input())
        assertTrue(Pro.DASH_INPUT_ROW in d.inputRows)
        val blocks = d.writableRowBlocks(3000)
        assertTrue(blocks.none { Pro.DASH_INPUT_ROW in it })
        assertEquals(3000 - 1, blocks.sumOf { it.count() })
        assertEquals("AQ", Pro.colA1(42)); assertEquals("AZ", Pro.colA1(51)); assertEquals("A", Pro.colA1(0))
    }

    @Test fun technicalTables_budgetsAndRecurring_strictRows() {
        val i = input(listOf(BudgetEntity(id = "b1", categoryId = "c1", amount = 100.0, currency = "KZT")))
        val rows = Pro.budgetRows(i)
        assertEquals(Pro.BUDGETS_HEADER.size, rows.single().size)
        assertEquals("b1", rows.single()[0])                                                            // постоянный ID
        assertTrue(Pro.recurringRows(i).isEmpty())
        assertTrue(rows.single().all { it !is String || !it.startsWith("=") })                           // значения, не формулы
    }

    @Test fun backToDark_unfreezesColumnsBeforeMerging() {
        // таблица была в светлом оформлении (столбцы закреплены) — тёмное снимает закрепление столбцов до объединения ячеек
        val existing = SheetFormat.SHEETS.map { SheetFormat.SheetInfo(it.id, it.title, emptyList(), 0, emptyList(), 26) }
        val all = SheetFormat.layout(existing).let { r -> (0 until r.length()).map { r.getJSONObject(it) } }
        val firstMerge = all.indexOfFirst { it.has("mergeCells") }
        SheetFormat.SHEETS.forEach { d ->
            val unfreeze = all.indexOfFirst { o -> o.optJSONObject("updateSheetProperties")?.let { u ->
                u.getJSONObject("properties").optInt("sheetId", -1) == d.id && u.getString("fields").contains("frozenColumnCount") &&
                    u.getJSONObject("properties").getJSONObject("gridProperties").optInt("frozenColumnCount", -1) == 0 } == true }
            assertTrue("лист ${d.title}", unfreeze >= 0 && (firstMerge < 0 || unfreeze < firstMerge))
        }
    }
}
