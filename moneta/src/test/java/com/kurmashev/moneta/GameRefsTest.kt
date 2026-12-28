package com.kurmashev.moneta

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.receipt.ReceiptAi
import com.kurmashev.moneta.receipt.ReceiptItem
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

/** Game 2.0, этап 3: отсылки — Кийосаки, фильмы, Уолл-стрит и крипта; отметка «пассивный доход» */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GameRefsTest {
    private lateinit var ctx: Context
    private val food = CategoryEntity("food", "Еда", OpType.EXPENSE, "restaurant", 0xFFFF9800)
    private val salary = CategoryEntity("sal", "Зарплата", OpType.INCOME, "work", 0xFF4CAF50)
    private val cashback = CategoryEntity("cb", "Кэшбэк", OpType.INCOME, "savings", 0xFF4CAF50)
    private val gifts = CategoryEntity("gift", "Подарки", OpType.INCOME, "gift", 0xFF4CAF50)
    private val cats = listOf(food, salary, cashback, gifts)
    private val card = AccountEntity(id = "card", name = "Kaspi", currency = "KZT", icon = "card")
    private val save = AccountEntity(id = "save", name = "Депозит", currency = "KZT", icon = "savings")
    private val now = at(2026, 11, 20)

    @Before fun setUp() { ctx = ApplicationProvider.getApplicationContext(); Progress.clear(ctx) }

    private fun at(y: Int, m0: Int, d: Int) = Calendar.getInstance().apply { clear(); set(y, m0, d, 12, 30) }.timeInMillis
    private fun exp(date: Long, amount: Double, cat: String = "food", acc: String = "card", currency: String = "KZT", comment: String = "") =
        OperationEntity(type = OpType.EXPENSE, amount = amount, currency = currency, amountBase = amount, accountId = acc,
            categoryId = cat, date = date, comment = comment)
    private fun inc(date: Long, amount: Double, cat: String = "sal", acc: String = "card") =
        OperationEntity(type = OpType.INCOME, amount = amount, currency = "KZT", amountBase = amount, accountId = acc, categoryId = cat, date = date)

    private fun compute(ops: List<OperationEntity>, accounts: List<AccountEntity> = listOf(card, save),
                        transfers: List<TransferEntity> = emptyList(), balances: Map<String, Double> = emptyMap(),
                        receipts: List<ReceiptEntity> = emptyList(), base: String = "KZT") =
        Progress.compute(Progress.Input(ops, receipts, 0, 0, accounts, emptyList(), cats, Progress.load(ctx), now,
            transfers = transfers, balancesBase = balances, base = base, passive = Progress.passiveCats(ctx, cats)))
    private fun done(s: Progress.State, id: String) = s.achievements.first { it.id == id }.done

    /** n месяцев подряд, заканчивая прошлым (ноябрь 2026): доход и расход по формулам от номера месяца */
    private fun months(n: Int, income: (Int) -> Double, expense: (Int) -> Double, incCat: String = "sal"): List<OperationEntity> =
        (0 until n).flatMap { k ->
            val c = Calendar.getInstance().apply { timeInMillis = at(2026, 10, 5); add(Calendar.MONTH, -(n - 1 - k)) }
            listOf(inc(c.timeInMillis, income(k), incCat), exp(c.timeInMillis + 86_400_000, expense(k)))
        }

    @Test fun passive_byNameAndToggle() {
        assertEquals(setOf("cb"), Progress.passiveCats(ctx, cats))
        Progress.setPassive(ctx, "gift", true); Progress.setPassive(ctx, "cb", false)
        assertEquals(setOf("gift"), Progress.passiveCats(ctx, cats))
    }

    @Test fun refs_groupedIntoThreeSections() {
        val s = compute(listOf(exp(now, 500.0)))
        assertTrue(s.achievements.count { it.group == "ref:kiyosaki" } >= 15)
        assertTrue(s.achievements.count { it.group == "ref:film" } >= 15)
        assertTrue(s.achievements.count { it.group == "ref:wallstreet" } >= 12)
        assertEquals(s.achievements.size, s.achievements.map { it.id }.toSet().size)
    }

    @Test fun kiyosaki_passiveAndQuadrants() {
        val ops = months(3, { 100_000.0 }, { 60_000.0 }) + months(3, { 70_000.0 }, { 0.0 }, incCat = "cb")
        val s = compute(ops)
        listOf("richdad", "quadE", "quadI", "bull").forEach { assertTrue(it, done(s, it)) }
        assertTrue(done(s, "ratexit"))                 // пассивные 70 000 ≥ расходов 60 000
        assertFalse(done(s, "quadS"))
        assertFalse(done(s, "poordad"))
    }

    @Test fun films_monthComparisons() {
        val s = compute(months(3, { k -> 100_000.0 + k * 10_000 }, { k -> 80_000.0 - k * 20_000 }))
        assertTrue(done(s, "bigshort"))               // 80 → 60 тыс.: −25%
        assertTrue(done(s, "happiness"))              // доходы 100 → 110 → 120 тыс.
        assertTrue(done(s, "greed"))                  // отложено больше 30%
        assertTrue(done(s, "bear"))
        assertFalse(done(s, "wolf"))
        val rich = compute(months(1, { 1_200_000.0 }, { 100_000.0 }))
        assertTrue(done(rich, "wolf"))
        assertFalse(done(compute(months(1, { 1_200_000.0 }, { 100_000.0 }), base = "USD"), "wolf"))
    }

    @Test fun ratRace_andPoorDad() {
        assertTrue(done(compute(months(3, { 100_000.0 }, { 98_000.0 })), "ratrace"))
        assertTrue(done(compute(months(1, { 50_000.0 }, { 70_000.0 })), "poordad"))
    }

    @Test fun capital_moonAndMillionaire() {
        // капитал сейчас 1,5 млн; в ноябре пришло +200 тыс. чистыми → в октябре было 1,3 млн → рост 15%
        val s = compute(months(2, { k -> if (k == 1) 250_000.0 else 100_000.0 }, { k -> if (k == 1) 50_000.0 else 100_000.0 }),
            balances = mapOf("card" to 1_500_000.0))
        assertTrue(done(s, "moon")); assertTrue(done(s, "slumdog"))
    }

    @Test fun accounts_crypto_gold_credit_payself() {
        val gold = AccountEntity(id = "g", name = "Золото", currency = "KZT")
        val silver = AccountEntity(id = "s", name = "Серебро", currency = "KZT")
        val usdt = AccountEntity(id = "u", name = "Binance", currency = "USDT")
        val credit = AccountEntity(id = "cr", name = "Кредит", currency = "KZT", icon = "credit")
        val ops = months(3, { 300_000.0 }, { 100_000.0 }) + exp(at(2026, 10, 9), 5.0, acc = "u", currency = "USDT")
        val tr = ops.filter { it.type == OpType.INCOME }.map { TransferEntity(fromAccountId = "card", toAccountId = "save", fromAmount = 30_000.0,
            toAmount = 30_000.0, date = it.date + 86_400_000) } + TransferEntity(fromAccountId = "card", toAccountId = "cr", fromAmount = 1.0, toAmount = 1.0, date = now)
        val s = compute(ops, listOf(card, save, gold, silver, usdt, credit), tr)
        listOf("goldacc", "silveracc", "digitalgold", "manifesto", "satoshi", "lannister", "payself", "asset").forEach { assertTrue(it, done(s, it)) }
    }

    @Test fun receipts_penAndHalfPrice() {
        fun rec(items: List<ReceiptItem>) = ReceiptEntity(date = now, store = "Office Market", total = 100.0, currency = "KZT", accountId = "",
            imagePath = "", itemsJson = ReceiptAi.itemsToJson(items), status = ReceiptStatus.CONFIRMED)
        val s = compute(listOf(exp(now, 500.0)), receipts = listOf(rec(listOf(
            ReceiptItem("Ручка шариковая синяя", 1.0, 150.0, 150.0, "Канцелярия"),
            ReceiptItem("Сыр", 1.0, 1000.0, 1000.0, "Продукты", priceOriginal = 2500.0)))))
        assertTrue(done(s, "pen")); assertTrue(done(s, "godfather"))
        val open = compute(listOf(exp(now, 500.0)), receipts = listOf(rec(listOf(ReceiptItem("Open Kitchen суп", 1.0, 900.0, 900.0, "Еда")))))
        assertFalse(done(open, "pen"))                // «open» — не ручка
    }

    @Test fun secrets_terminalAndGroundhog() {
        val ops = (1..7).map { exp(at(2026, 10, it), 450.0) } + exp(at(2026, 10, 20), 3000.0, comment = "Аэропорт Алматы")
        val s = compute(ops)
        assertTrue(done(s, "groundhog")); assertTrue(done(s, "terminal"))
        assertFalse(done(compute((1..6).map { exp(at(2026, 10, it), 450.0) }), "groundhog"))
    }

    @Test fun savings_scroogeAndHold() {
        val ops = months(3, { 200_000.0 }, { 100_000.0 }) + inc(at(2026, 1, 1), 50_000.0, acc = "save")
        val s = compute(ops, balances = mapOf("save" to 400_000.0, "card" to 10_000.0))
        assertTrue(done(s, "scrooge"))                // 400 тыс. ≥ 3 × 100 тыс.
        assertTrue(done(s, "dumbmoney"))              // с февраля ни одного снятия с депозита
        val spent = compute(ops + exp(at(2026, 10, 30), 1000.0, acc = "save"), balances = mapOf("save" to 400_000.0))
        assertFalse(done(spent, "dumbmoney"))
    }
}
