package com.kurmashev.moneta

import com.kurmashev.moneta.data.AccountEntity
import com.kurmashev.moneta.data.OpType
import com.kurmashev.moneta.data.OperationEntity
import com.kurmashev.moneta.data.PeriodType
import com.kurmashev.moneta.data.TransferEntity
import com.kurmashev.moneta.data.balances
import com.kurmashev.moneta.data.evalExpr
import com.kurmashev.moneta.data.money
import com.kurmashev.moneta.data.range
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar

class LogicTest {

    @Test fun calculator() {
        assertEquals(1200.0, evalExpr("1000+250-50")!!, 0.001)
        assertEquals(12.5, evalExpr("12,5")!!, 0.001)
        assertEquals(10.75, evalExpr("10.25+0.5")!!, 0.001)
        assertNull(evalExpr(""))
    }

    @Test fun moneyFormat() {
        assertEquals("551 516,77", money(551516.77))
        assertEquals("10 000", money(10000.0))
    }

    @Test fun balancesWithTransfers() {
        val a = AccountEntity(id = "a", name = "A", currency = "KZT", initialBalance = 1000.0)
        val b = AccountEntity(id = "b", name = "B", currency = "BDT")
        val ops = listOf(
            OperationEntity(type = OpType.EXPENSE, amount = 200.0, currency = "KZT", amountBase = 200.0,
                accountId = "a", categoryId = "c", date = 0),
            OperationEntity(type = OpType.INCOME, amount = 50.0, currency = "KZT", amountBase = 50.0,
                accountId = "a", categoryId = "c", date = 0)
        )
        val tr = listOf(TransferEntity(fromAccountId = "a", toAccountId = "b", fromAmount = 300.0, toAmount = 70.0, date = 0))
        val m = balances(listOf(a, b), ops, tr)
        assertEquals(550.0, m["a"]!!, 0.001)
        assertEquals(70.0, m["b"]!!, 0.001)
    }

    @Test fun periods() {
        val now = Calendar.getInstance().apply { set(2026, Calendar.NOVEMBER, 27, 15, 0) }
        assertEquals("Ноябрь 2026", range(PeriodType.MONTH, 0, now).label)
        assertEquals("Октябрь 2026", range(PeriodType.MONTH, -1, now).label)
        assertEquals("23 ноя – 29 ноя", range(PeriodType.WEEK, 0, now).label)
        assertEquals("2025", range(PeriodType.YEAR, -1, now).label)
        val d = range(PeriodType.DAY, 0, now)
        assertEquals(86_400_000L, d.to - d.from)
    }
}

class SubcategoryTest {
    private fun c(id: String, parent: String? = null, sort: Int = 0) =
        com.kurmashev.moneta.data.CategoryEntity(id = id, name = id, type = "EXPENSE", icon = "other", color = 0, parentId = parent, sort = sort)

    @org.junit.Test fun rootsAndUsageOrder() {
        val cats = listOf(c("food", sort = 1), c("transport", sort = 2), c("taxi", "transport"), c("fuel", "transport"))
        val root = com.kurmashev.moneta.data.rootMap(cats)
        org.junit.Assert.assertEquals("transport", root["taxi"])
        org.junit.Assert.assertEquals("food", root["food"])
        // такси + бензин чаще еды → «Транспорт» первым
        val order = com.kurmashev.moneta.data.orderByUsage(cats, mapOf("taxi" to 3, "fuel" to 2, "food" to 4)).map { it.id }
        org.junit.Assert.assertEquals(listOf("transport", "food"), order)
        org.junit.Assert.assertEquals("transport › taxi", com.kurmashev.moneta.data.fullName(cats[2], cats))
    }
}

class CalcTest {
    private fun eq(e: Double, s: String) = org.junit.Assert.assertEquals(e, com.kurmashev.moneta.data.calc(s)!!, 1e-9)
    @org.junit.Test fun basics() {
        eq(1200.0, "1000+250−50")
        eq(5100.0, "(1500+200)×3")
        eq(5100.0, "(1500+200)*3")
        eq(2.5, "5÷2")
        eq(1234.5, "1 234,5")
        eq(7.0, "1+2*3")
        eq(9.0, "(1+2)*3")
        eq(-4.0, "-(2+2)")
        eq(30.0, "(10+5)×2+")     // лишний знак в конце
        eq(15.0, "(10+5")         // незакрытая скобка
        org.junit.Assert.assertNull(com.kurmashev.moneta.data.calc("5/0"))
        org.junit.Assert.assertNull(com.kurmashev.moneta.data.calc("abc"))
        org.junit.Assert.assertEquals(1200.0, com.kurmashev.moneta.data.evalExpr("1000+250-50")!!, 0.0)
    }
}

class TripTablesTest {
    @org.junit.Test fun buildsListAndBlocks() {
        val d = com.kurmashev.moneta.data.CategoryEntity(id = "home", name = "Жильё", type = "EXPENSE", icon = "hotel", color = 0)
        val bike = com.kurmashev.moneta.data.CategoryEntity(id = "bike", name = "Аренда байка", type = "EXPENSE", icon = "bike", color = 0, parentId = null)
        val t = com.kurmashev.moneta.data.TripEntity(id = "t1", name = "Таиланд", country = "Таиланд", currency = "THB",
            start = 1_800_000_000_000L, end = 1_800_000_000_000L + 9 * 86_400_000L)
        fun op(cat: String, v: Double) = com.kurmashev.moneta.data.OperationEntity(type = "EXPENSE", amount = v, currency = "KZT",
            amountBase = v, accountId = "a", categoryId = cat, date = t.start + 1000, tripId = "t1")
        val s = com.kurmashev.moneta.google.TripTables.build(listOf(t), listOf(op("home", 60000.0), op("bike", 40000.0), op("home", 0.0).copy(tripId = null)),
            listOf(d, bike), emptyList(), "KZT", java.util.TimeZone.getTimeZone("UTC"))
        org.junit.Assert.assertEquals("t1", s.rows[1][0])
        org.junit.Assert.assertEquals(100000.0, s.rows[1][7])
        val total = s.rows[s.totalRows.single()]
        org.junit.Assert.assertEquals("ИТОГО", total[1])
        org.junit.Assert.assertEquals(100000.0, total[2])
        // первая строка блока после заголовка — самая крупная категория
        org.junit.Assert.assertEquals("Жильё", s.rows[s.headRows[1] + 1][1])
    }
}

class BudgetTest {
    @org.junit.Test fun monthAndTripBudgets() {
        val now = java.util.Calendar.getInstance()
        val food = com.kurmashev.moneta.data.CategoryEntity(id = "food", name = "Еда", type = "EXPENSE", icon = "cart", color = 0)
        val cafe = com.kurmashev.moneta.data.CategoryEntity(id = "cafe", name = "Кафе", type = "EXPENSE", icon = "cafe", color = 0, parentId = "food")
        fun op(cat: String, v: Double, cur: String = "KZT", trip: String? = null) = com.kurmashev.moneta.data.OperationEntity(
            type = "EXPENSE", amount = if (cur == "THB") v / 15 else v, currency = cur, amountBase = v, accountId = "a",
            categoryId = cat, date = now.timeInMillis, tripId = trip)
        val ops = listOf(op("food", 1000.0), op("cafe", 500.0), op("other", 200.0), op("cafe", 1500.0, "THB", "t"))
        val cats = listOf(food, cafe)
        val b = com.kurmashev.moneta.data.BudgetEntity(categoryId = "food", amount = 4000.0, currency = "KZT")
        org.junit.Assert.assertEquals(3000.0, com.kurmashev.moneta.data.Budgets.spent(b, ops, cats, emptyList(), "KZT", now), 0.01)
        val all = com.kurmashev.moneta.data.BudgetEntity(amount = 5000.0, currency = "KZT")
        org.junit.Assert.assertEquals(3200.0, com.kurmashev.moneta.data.Budgets.spent(all, ops, cats, emptyList(), "KZT", now), 0.01)
        // бюджет поездки в батах: трата в батах берётся как есть
        val trip = com.kurmashev.moneta.data.BudgetEntity(tripId = "t", amount = 300.0, currency = "THB")
        org.junit.Assert.assertEquals(100.0, com.kurmashev.moneta.data.Budgets.spent(trip, ops, cats, emptyList(), "KZT", now), 0.01)
    }
}

class CandlesTest {
    @org.junit.Test fun incomeAndSpendingBuildCandles() {
        val c = java.util.Calendar.getInstance(); c.set(2026, 10, 2, 12, 0)   // 2 ноября
        val d1 = c.timeInMillis
        val pts = listOf(d1 to 2408.40, d1 + 3600_000 to -600.0, d1 + 7200_000 to -960.0,       // день 1
            d1 + 86_400_000 to 2408.40)                                                          // день 2: снова доход
        val day = com.kurmashev.moneta.data.Candles.build(pts, com.kurmashev.moneta.data.PeriodType.DAY, d1 + 86_400_000)
        org.junit.Assert.assertEquals(2, day.size)
        val a = day[0]
        org.junit.Assert.assertEquals(0.0, a.open, 0.001)
        org.junit.Assert.assertEquals(2408.40, a.high, 0.001)
        org.junit.Assert.assertEquals(848.40, a.close, 0.001)
        org.junit.Assert.assertTrue(a.up)
        org.junit.Assert.assertEquals(3256.80, day[1].close, 0.001)
        // за месяц — одна свеча: максимум с учётом второго дохода
        val m = com.kurmashev.moneta.data.Candles.build(pts, com.kurmashev.moneta.data.PeriodType.MONTH, d1 + 86_400_000)
        org.junit.Assert.assertEquals(1, m.size)
        org.junit.Assert.assertEquals(3256.80, m[0].high, 0.001)
        org.junit.Assert.assertEquals(0.0, m[0].low, 0.001)
    }

    @org.junit.Test fun convertsByRateOfTheDay() {
        val rates = listOf(com.kurmashev.moneta.data.RateEntity("2026-11-01", "KZT", 500.0),
            com.kurmashev.moneta.data.RateEntity("2026-11-20", "KZT", 450.0))
        val c = java.util.Calendar.getInstance(); c.set(2026, 10, 10, 12, 0)
        val o = com.kurmashev.moneta.data.OperationEntity(type = "EXPENSE", amount = 10000.0, currency = "KZT", amountBase = 10000.0,
            accountId = "a", categoryId = "x", date = c.timeInMillis)
        val p = com.kurmashev.moneta.data.Candles.points(listOf(o), rates, "KZT")
        org.junit.Assert.assertEquals(-20.0, p.single().second, 0.001)
    }
}

class RetentionTest {
    @org.junit.Test fun keepsDaysWeeksMonths() {
        val today = java.time.LocalDate.parse("2026-12-03")
        val names = (0..400).map { "moneta-backup-${today.minusDays(it.toLong())}.json" }
        val keep = com.kurmashev.moneta.data.Retention.keep(names, "2026-12-03")
        org.junit.Assert.assertTrue(keep.contains("moneta-backup-2026-12-03.json"))
        org.junit.Assert.assertTrue(keep.contains("moneta-backup-${today.minusDays(29)}.json"))
        org.junit.Assert.assertFalse(keep.contains("moneta-backup-${today.minusDays(400)}.json"))
        // 30 дней + примерно 8 недель + примерно 9 месяцев
        org.junit.Assert.assertTrue(keep.size in 45..52)
    }
}

class AnalyticsTest {
    @org.junit.Test fun summaryAndDeltas() {
        fun op(t: String, v: Double, d: Long, cat: String = "food") = com.kurmashev.moneta.data.OperationEntity(type = t, amount = v,
            currency = "KZT", amountBase = v, accountId = "a", categoryId = cat, date = d, comment = "Magnum")
        val day = 86_400_000L
        val now = com.kurmashev.moneta.data.DateRange(10 * day, 20 * day, "now")
        val before = com.kurmashev.moneta.data.DateRange(0, 10 * day, "before")
        val ops = listOf(op("INCOME", 100000.0, 11 * day), op("EXPENSE", 30000.0, 12 * day), op("EXPENSE", 10000.0, 2 * day))
        val s = com.kurmashev.moneta.data.Analytics.summary(ops, now.from, now.to, 30 * day)
        org.junit.Assert.assertEquals(0.7, s.savingsRate!!, 0.0001)
        org.junit.Assert.assertEquals(3000.0, s.perDay, 0.01)
        val d = com.kurmashev.moneta.data.Analytics.deltas(ops, emptyList(), now, before).single()
        org.junit.Assert.assertEquals(20000.0, d.diff, 0.01)
        org.junit.Assert.assertEquals(200.0, d.pct!!, 0.01)
    }

    @org.junit.Test fun xlsxIsZip() {
        val b = com.kurmashev.moneta.data.Export.xlsx(listOf("Операции" to listOf(listOf<Any>("Дата", "Сумма"), listOf<Any>("01.12.2026", 1500.5))))
        org.junit.Assert.assertEquals('P'.code.toByte(), b[0]); org.junit.Assert.assertEquals('K'.code.toByte(), b[1])
        val csv = String(com.kurmashev.moneta.data.Export.csv(listOf(listOf<Any>("a;b", 1.5))), Charsets.UTF_8)
        org.junit.Assert.assertTrue(csv.contains("\"a;b\";1,5"))
    }
}
