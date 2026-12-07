package com.kurmashev.moneta

import androidx.compose.ui.text.AnnotatedString
import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.ui.GroupDigits
import com.kurmashev.moneta.ui.balanceSteps
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

/** ZENI 1.6.1 — Design Polishing: проверки, которые не зависят от экрана */
class DesignPolishTest {

    private fun day(d: Int, h: Int = 12) = Calendar.getInstance().apply { clear(); set(2026, Calendar.DECEMBER, d, h, 0) }.timeInMillis
    private fun op(type: String, amount: Double, date: Long, acc: String = "a") =
        OperationEntity(type = type, amount = amount, currency = "KZT", amountBase = amount, accountId = acc, categoryId = "c", date = date)

    // ---- UI-005: ступенчатый график остатка ----

    @Test fun steps_includeInitialBalanceAndEarlierHistory() {
        // начальный остаток 1 000; −200 до периода; +50 в периоде → баланс 850
        val ops = listOf(op(OpType.EXPENSE, 200.0, day(1)), op(OpType.INCOME, 50.0, day(5)))
        val since = day(3, 0)
        val s = balanceSteps("a", 850.0, since, day(7), ops, emptyList())
        assertEquals(800.0, s.first().v, 0.0)          // 1 000 − 200: начальный остаток и прошлое учтены
        assertEquals(since, s.first().t)
        assertEquals(listOf(50.0), s.filter { it.delta != 0.0 }.map { it.delta })
        assertEquals(850.0, s.last().v, 0.0)            // последняя точка = текущий баланс
    }

    @Test fun steps_noChangesInPeriod_isFlatLine() {
        val ops = listOf(op(OpType.EXPENSE, 270_500.0, day(1)))
        val s = balanceSteps("a", 0.0, day(4, 0), day(7), ops, emptyList())
        assertEquals(2, s.size)
        assertTrue(s.all { it.v == 0.0 && it.delta == 0.0 })   // горизонтальная линия на уровне остатка
        val s2 = balanceSteps("a", 70_000.0, day(4, 0), day(7), emptyList(), emptyList())
        assertTrue(s2.size == 2 && s2.all { it.v == 70_000.0 })
    }

    @Test fun steps_sameDayChangesMerged_transfersIncludedLikeBalances() {
        val ops = listOf(op(OpType.EXPENSE, 100.0, day(5, 9)), op(OpType.EXPENSE, 50.0, day(5, 18)), op(OpType.INCOME, 10.0, day(6)))
        val tr = listOf(TransferEntity(fromAccountId = "a", toAccountId = "b", fromAmount = 30.0, toAmount = 30.0, date = day(6, 15)),
            TransferEntity(fromAccountId = "a", toAccountId = "a", fromAmount = 5.0, toAmount = 7.0, date = day(6, 16)))
        val bal = balances(listOf(AccountEntity(id = "a", name = "A", currency = "KZT", initialBalance = 1000.0),
            AccountEntity(id = "b", name = "B", currency = "KZT")), ops, tr).getValue("a")
        val s = balanceSteps("a", bal, day(1, 0), day(7), ops, tr)
        assertEquals(1000.0, s.first().v, 0.0)
        assertEquals(listOf(-150.0, -18.0), s.filter { it.delta != 0.0 }.map { it.delta })   // 5-е: −150; 6-е: +10 −30 −5 +7
        assertEquals(bal, s.last().v, 0.0)
    }

    // ---- UI-009: без «−0» ----

    @Test fun signedMoney_zeroIsNeutral() {
        assertEquals(money(0.0, "KZT"), signedMoney("−", 0.0, "KZT"))
        assertEquals(money(0.0, "KZT"), signedMoney("−", -0.004, "KZT"))
        assertEquals("−" + money(12.5, "KZT"), signedMoney("−", 12.5, "KZT"))
        assertEquals("0 ₸", money(-0.001, "KZT"))
        assertEquals("1 234 567,89 ₸", money(1234567.89, "KZT"))
    }

    // ---- UI-006: разделители разрядов в поле суммы ----

    @Test fun groupDigits_displayOnly() {
        fun t(s: String) = GroupDigits.filter(AnnotatedString(s))
        assertEquals("12 500", t("12500").text.text)
        assertEquals("1 234 567,891", t("1234567,891").text.text)
        assertEquals("1 500*3+200 000", t("1500*3+200000").text.text)
        assertEquals("850", t("850").text.text)
        listOf("12500", "1234567,891", "1500*3+200000", "").forEach { src ->
            val m = t(src).offsetMapping
            for (o in 0..src.length) assertEquals(o, m.transformedToOriginal(m.originalToTransformed(o)))
        }
    }

    // ---- Тег → подкатегория: разбор ----
    @Test fun tagParsing() {
        assertEquals("Проезд", TagsToSubs.tagOf("#Проезд", "", Source.MANUAL))
        assertEquals("Проезд", TagsToSubs.tagOf("Такси #проезд до вокзала", "", Source.PUSH))
        assertEquals("Билет", TagsToSubs.tagOf("Астана Петропавловск", "Билет", Source.IMPORT))
        assertEquals("Жилье", TagsToSubs.tagOf("Документы", "#Жилье", Source.IMPORT))
        assertEquals(null, TagsToSubs.tagOf("Чек #123", "", Source.MANUAL))
        assertEquals(null, TagsToSubs.tagOf("ORDER#AB", "", Source.MANUAL))
        assertEquals(null, TagsToSubs.tagOf("Возврат", "возврат", Source.PUSH))
        assertEquals(null, TagsToSubs.tagOf("", "регулярный", Source.MANUAL))
        assertEquals(null, TagsToSubs.tagOf("", "Проезд", Source.MANUAL))   // поле tags вне импорта — не тег владельца
    }
}
