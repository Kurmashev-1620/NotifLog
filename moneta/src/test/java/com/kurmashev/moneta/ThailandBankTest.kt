package com.kurmashev.moneta

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.testing.WorkManagerTestInitHelper
import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.push.Fx
import com.kurmashev.moneta.push.PushProcessor
import com.kurmashev.moneta.push.PushRouting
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
}
