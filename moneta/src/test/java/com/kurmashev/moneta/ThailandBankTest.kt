package com.kurmashev.moneta

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.testing.WorkManagerTestInitHelper
import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.push.Fx
import com.kurmashev.moneta.push.PushProcessor
import com.kurmashev.moneta.push.PushRouting
import com.kurmashev.moneta.receipt.ReceiptAi
import com.kurmashev.moneta.receipt.ReceiptBankMatch
import com.kurmashev.moneta.receipt.ReceiptItem
import com.kurmashev.moneta.receipt.ReceiptPlan
import com.kurmashev.moneta.receipt.ReceiptSaver
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Подготовка к поездке в Таиланд: уведомления Kaspi в батах со списанием в тенге.
 * Покупка, снятие наличных в кошелёк батов, возврат по другому курсу, возврат без исходной покупки — не доход.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ThailandBankTest {
    private lateinit var ctx: Context
    private val dao get() = MonetaApp.dao
    private val KASPI = "kz.kaspi.mobile"
    private val DAY = 86_400_000L

    @Before fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        WorkManagerTestInitHelper.initializeTestWorkManager(ctx)
        MonetaApp.instance.prefs.baseCurrency = "KZT"
    }

    private suspend fun setup(): AccountEntity {
        listOf("Продукты" to "cart", "Другое" to "other").forEach { (n, i) ->
            dao.upsertCategory(CategoryEntity(name = n, type = OpType.EXPENSE, icon = i, color = 0))
        }
        // есть категория доходов — раньше возврат без исходной покупки мог попасть сюда
        dao.upsertCategory(CategoryEntity(name = "Зарплата", type = OpType.INCOME, icon = "salary", color = 0))
        val gold = AccountEntity(name = "Kaspi Gold", currency = "KZT")
        dao.upsertAccount(gold)
        return gold
    }

    private suspend fun push(text: String, time: Long, key: String) =
        PushProcessor.handle(dao, "KZT", KASPI, "Kaspi.kz", "Kaspi Gold", text, time, key)

    @Test fun purchaseInBaht_chargedInTenge_withOriginalKept() = runBlocking {
        val gold = setup()
        push("Покупка: 350,00 ฿ (5 180,00 ₸)\nSUPERMARKET PHUKET\nДоступно: 100 000,00 ₸", System.currentTimeMillis(), "p1")
        val op = dao.operationsOnce().single()
        assertEquals(OpType.EXPENSE, op.type)
        assertEquals(5180.0, op.amount, 0.001)
        assertEquals("KZT", op.currency)
        assertEquals(gold.id, op.accountId)
        val fx = Fx.parse(op.tags)!!
        assertEquals(350.0, fx.amount, 0.001); assertEquals("THB", fx.currency)
        assertEquals(14.8, fx.rate, 0.005)
    }

    @Test fun cashWithdrawalInBaht_goesToBahtWallet_asTransfer_notExpense() = runBlocking {
        val gold = setup()
        val cash = AccountEntity(name = "Наличные ฿", currency = "THB", icon = "wallet"); dao.upsertAccount(cash)
        push("Снятие наличных: 5 000,00 ฿ (74 000,00 ₸)\nATM KRUNGSRI\nДоступно: 26 000,00 ₸", System.currentTimeMillis(), "w1")
        assertTrue(dao.operationsOnce().none { it.type == OpType.EXPENSE && it.amount > 1000 })
        val tr = dao.transfersOnce().single()
        assertEquals(gold.id, tr.fromAccountId); assertEquals(cash.id, tr.toAccountId)
        assertEquals(74000.0, tr.fromAmount, 0.001)
        assertEquals(5000.0, tr.toAmount, 0.001)
    }

    @Test fun refundInBaht_atOtherRate_reducesOriginalCategory_notIncome() = runBlocking {
        setup()
        val t = System.currentTimeMillis() - 3 * DAY
        push("Покупка: 350,00 ฿ (5 180,00 ₸)\nSUPERMARKET PHUKET\nДоступно: 100 000,00 ₸", t, "p1")
        val purchase = dao.operationsOnce().single()
        push("Возврат: 350,00 ฿ (5 110,00 ₸)\nSUPERMARKET PHUKET\nДоступно: 105 110,00 ₸", t + 3 * DAY - 60_000, "r1")
        val ops = dao.operationsOnce()
        assertTrue("возврат не должен стать доходом: $ops", ops.none { it.type == OpType.INCOME })
        val refund = ops.single { it.id != purchase.id }
        assertEquals(OpType.EXPENSE, refund.type)
        assertEquals(-5110.0, refund.amount, 0.001)              // фактически вернулось в тенге
        assertEquals(purchase.categoryId, refund.categoryId)
    }

    @Test fun refundWithoutOriginal_goesToReview_notIncome() = runBlocking {
        setup()
        push("Возврат: 900,00 ฿ (13 300,00 ₸)\nAGODA HOTEL BOOKING\nДоступно: 113 300,00 ₸", System.currentTimeMillis(), "r2")
        assertTrue(dao.operationsOnce().isEmpty())
        val item = dao.pendingPush(0, Long.MAX_VALUE).single()
        assertEquals(PushRouting.REFUND_REASON, item.reason)
        assertEquals(13300.0, item.amount, 0.001); assertEquals("KZT", item.currency)
        // подтверждение «Возврат покупки» — отрицательный расход, остаток растёт ровно на сумму возврата
        val acc = dao.accountsOnce().first { it.name == "Kaspi Gold" }
        val cat = dao.categoriesOnce().first { it.name == "Другое" }
        PushProcessor.confirmRefund(dao, "KZT", item, item.amount, acc, cat)
        val o = dao.operationsOnce().single()
        assertEquals(OpType.EXPENSE, o.type); assertEquals(-13300.0, o.amount, 0.001)
        assertNotNull(dao.logsOfRefOnce(o.id).singleOrNull())
    }

    // ---------------- Чек в батах и уведомление банка в тенге — одна оплата ----------------

    private suspend fun thaiReceipt(acc: AccountEntity, time: Long): ReceiptEntity {
        val items = listOf(ReceiptItem("Вода", 1.0, 150.0, 150.0, "Продукты", raw = "Water"), ReceiptItem("Фрукты", 1.0, 200.0, 200.0, "Продукты", raw = "Fruit"))
        val r = ReceiptEntity(date = time, store = "SUPERMARKET PHUKET", total = 350.0, currency = "THB", accountId = acc.id,
            imagePath = "", itemsJson = ReceiptAi.itemsToJson(items), status = ReceiptStatus.READY)
        dao.upsertReceipt(r)
        return r
    }
    private val items = listOf(ReceiptItem("Вода", 1.0, 150.0, 150.0, "Продукты", raw = "Water"), ReceiptItem("Фрукты", 1.0, 200.0, 200.0, "Продукты", raw = "Fruit"))

    @Test fun pushFirst_thenReceiptInBaht_linksToBankCharge_noSecondExpense() = runBlocking {
        val gold = setup()
        val t = System.currentTimeMillis() - 60_000
        push("Покупка: 350,00 ฿ (5 180,00 ₸)\nSUPERMARKET PHUKET\nДоступно: 100 000,00 ₸", t, "p1")
        val bank = dao.operationsOnce().single()
        val c = ReceiptBankMatch.candidates(dao.operationsOnce(), 350.0, "THB", t + 30_000)
        assertEquals(listOf(bank.id), c.map { it.id })
        // чек в той же валюте, что и карта, по другой сумме — не та оплата
        assertTrue(ReceiptBankMatch.candidates(dao.operationsOnce(), 350.0, "KZT", t).isEmpty())
        val r = thaiReceipt(gold, t + 30_000)
        val out = ReceiptSaver.confirm(ReceiptSaver.Draft(r.id, r.store, r.date, "THB", 350.0, items, ReceiptPlan.Mode.ITEMS, false, gold, bank.id, listOf(null, null)))
        assertTrue(out.toString(), out is ReceiptSaver.Outcome.Saved && out.linked)
        val ops = dao.operationsOnce()
        assertEquals(5180.0, ops.sumOf { it.amount }, 0.001)          // ровно списание банка, второго расхода нет
        assertTrue(ops.all { it.currency == "KZT" && it.receiptId == r.id })
    }

    @Test fun receiptFirst_thenPushInTenge_notCountedTwice_amountsUnchanged() = runBlocking {
        val gold = setup()
        val t = System.currentTimeMillis() - 120_000
        dao.upsertRates(listOf(RateEntity(com.kurmashev.moneta.data.Rates.day(t), "KZT", 510.0), RateEntity(com.kurmashev.moneta.data.Rates.day(t), "THB", 34.5)))
        val r = thaiReceipt(gold, t)
        val out = ReceiptSaver.confirm(ReceiptSaver.Draft(r.id, r.store, r.date, "THB", 350.0, items, ReceiptPlan.Mode.ITEMS, false, gold, null, listOf(null, null)))
        assertTrue(out.toString(), out is ReceiptSaver.Outcome.Saved)
        val before = dao.operationsOnce().map { it.id to it.amount }.toSet()
        push("Покупка: 350,00 ฿ (5 180,00 ₸)\nSUPERMARKET PHUKET\nДоступно: 100 000,00 ₸", t + 60_000, "p2")
        val ops = dao.operationsOnce()
        assertEquals(before, ops.map { it.id to it.amount }.toSet())   // ни новой траты, ни изменения сумм
        val l = dao.pushLogOnce().single()
        assertEquals(PushStatus.AUTO, l.status)
        assertTrue(l.rules, l.rules.contains("второй раз не списано"))
    }

    @Test fun paidBy_rules() {
        assertTrue(ReceiptBankMatch.paidBy(5000.0, "KZT", 5000.0, "KZT", 5000.0, "KZT", null, ""))
        assertTrue(ReceiptBankMatch.paidBy(5173.9, "KZT", 350.0, "THB", 5180.0, "KZT", 350.0, "THB"))
        assertTrue(!ReceiptBankMatch.paidBy(5173.9, "KZT", 350.0, "THB", 5180.0, "KZT", 351.0, "THB"))
        assertTrue(!ReceiptBankMatch.paidBy(5173.9, "KZT", 350.0, "USD", 5180.0, "KZT", 350.0, "THB"))
        assertTrue(!ReceiptBankMatch.paidBy(5173.9, "KZT", 350.0, "THB", 5180.0, "KZT", null, ""))
    }

    // ---------------- Комиссии ----------------

    @Test fun withdrawalWithFeeInTenge_transferPlusSeparateFee_once() = runBlocking {
        val gold = setup()
        val cash = AccountEntity(name = "Наличные ฿", currency = "THB", icon = "wallet"); dao.upsertAccount(cash)
        val text = "Снятие наличных: 5 000,00 ฿ (74 000,00 ₸)\nКомиссия: 1 110,00 ₸\nATM KRUNGSRI\nДоступно: 24 890,00 ₸"
        val t = System.currentTimeMillis()
        push(text, t, "w2")
        val tr = dao.transfersOnce().single()
        assertEquals(gold.id, tr.fromAccountId); assertEquals(cash.id, tr.toAccountId)
        assertEquals(74000.0, tr.fromAmount, 0.001); assertEquals(5000.0, tr.toAmount, 0.001)
        val fee = dao.operationsOnce().single()
        assertEquals(OpType.EXPENSE, fee.type); assertEquals(1110.0, fee.amount, 0.001); assertEquals("KZT", fee.currency)
        assertEquals(gold.id, fee.accountId)
        // то же уведомление повторно (Android) — ни второго перевода, ни второй комиссии
        push(text, t + 1000, "w2")
        assertEquals(1, dao.transfersOnce().size); assertEquals(1, dao.operationsOnce().size)
    }

    @Test fun feeInOtherCurrency_isNotGuessed_goesToReview() = runBlocking {
        setup()
        push("Покупка: 350,00 ฿ (5 180,00 ₸)\nКомиссия: 50,00 ฿\nSUPERMARKET PHUKET\nДоступно: 94 770,00 ₸", System.currentTimeMillis(), "f1")
        assertTrue(dao.operationsOnce().isEmpty())
        val item = dao.pendingPush(0, Long.MAX_VALUE).single()
        assertTrue(item.reason, item.reason.startsWith("Комиссия указана в THB"))
    }
}
