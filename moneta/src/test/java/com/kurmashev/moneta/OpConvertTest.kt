package com.kurmashev.moneta

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.testing.WorkManagerTestInitHelper
import com.kurmashev.moneta.data.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** BANK-003, часть 2: преобразование записанных операций — атомарно, без двойного учёта, со связями и предпросмотром */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OpConvertTest {
    private val dao get() = MonetaApp.dao
    private lateinit var kaspi: AccountEntity
    private lateinit var sber: AccountEntity
    private lateinit var salary: CategoryEntity
    private lateinit var shop: CategoryEntity

    @Before fun setUp() {
        val ctx: Context = ApplicationProvider.getApplicationContext()
        WorkManagerTestInitHelper.initializeTestWorkManager(ctx)
        MonetaApp.instance.prefs.baseCurrency = "KZT"
    }

    private suspend fun setup() {
        kaspi = AccountEntity(name = "Kaspi Gold", currency = "KZT", initialBalance = 100_000.0); dao.upsertAccount(kaspi)
        sber = AccountEntity(name = "Сбербанк", currency = "RUB", initialBalance = 50_000.0); dao.upsertAccount(sber)
        salary = CategoryEntity(name = "Прочие доходы", type = OpType.INCOME, icon = "salary", color = 0); dao.upsertCategory(salary)
        shop = CategoryEntity(name = "Продукты", type = OpType.EXPENSE, icon = "cart", color = 0); dao.upsertCategory(shop)
    }

    private suspend fun bal() = balances(dao.accountsOnce(), dao.operationsOnce().filter { !it.deleted }, dao.transfersOnce().filter { !it.deleted })

    private fun income(amount: Double) = OperationEntity(type = OpType.INCOME, amount = amount, currency = "KZT", amountBase = amount,
        accountId = kaspi.id, categoryId = salary.id, date = 1_765_000_000_000L, comment = "Пополнение")

    @Test fun incomeToTransfer_keepsReceiver_debitsSource_noDouble() = runBlocking {
        setup()
        val op = income(31_500.0); dao.upsertOperation(op)
        dao.upsertLinks(listOf(PushLinkEntity("log1", op.id, PushLinkEntity.OP)))
        val before = bal()
        val p = OpConvert.previewToTransfer(op, sber, 5_600.0)
        assertNull(p.blocked); assertEquals(-31_500.0, p.incomeBase, 0.001)
        val tr = OpConvert.toTransfer(dao, op, sber, 5_600.0)
        val after = bal()
        assertEquals("получатель не меняется", before[kaspi.id]!!, after[kaspi.id]!!, 0.001)
        assertEquals("списание с источника", before[sber.id]!! - 5_600.0, after[sber.id]!!, 0.001)
        assertTrue(dao.operationById(op.id)!!.deleted)
        assertEquals(OpConvert.PREFIX + op.id, dao.transferById(tr.id)!!.importKey)
        assertEquals(op.id, OpConvert.originOf(tr.importKey))
        assertEquals(listOf("log1"), dao.linksOfRef(tr.id).map { it.logId })
        assertTrue(dao.linksOfRef(op.id).isEmpty())
        assertNotNull("маршрут запомнен как подсказка", dao.route(sber.id, kaspi.id))
        // повторно ту же операцию не преобразовать
        assertTrue(runCatching { OpConvert.toTransfer(dao, op.copy(deleted = true), sber, 1.0) }.isFailure)
    }

    @Test fun expenseToTransfer_andBack() = runBlocking {
        setup()
        val op = OperationEntity(type = OpType.EXPENSE, amount = 10_000.0, currency = "KZT", amountBase = 10_000.0,
            accountId = kaspi.id, categoryId = shop.id, date = 1_765_000_000_000L)
        dao.upsertOperation(op)
        val before = bal()
        val tr = OpConvert.toTransfer(dao, op, sber, 1_780.0)
        assertEquals(before[kaspi.id]!!, bal()[kaspi.id]!!, 0.001)
        assertEquals(before[sber.id]!! + 1_780.0, bal()[sber.id]!!, 0.001)
        // перевод → расход: на Сбербанк деньги не пришли
        val p = OpConvert.previewFromTransfer(tr, OpType.EXPENSE, 10_000.0)
        assertEquals(listOf(kaspi.id to 0.0, sber.id to -1_780.0), p.balances)
        val back = OpConvert.fromTransfer(dao, tr, OpType.EXPENSE, shop, kaspi, 1.0)
        assertEquals(before, bal())
        assertTrue(dao.transferById(tr.id)!!.deleted)
        assertEquals(OpConvert.PREFIX + tr.id, back.importKey)
        assertEquals(10_000.0, back.amountBase, 0.001)
    }

    @Test fun transferToIncome_returnsSourceBalance() = runBlocking {
        setup()
        val tr = TransferEntity(fromAccountId = sber.id, toAccountId = kaspi.id, fromAmount = 5_600.0, toAmount = 31_500.0, date = 1_765_000_000_000L)
        dao.upsertTransfer(tr)
        dao.upsertLinks(listOf(PushLinkEntity("log2", tr.id, PushLinkEntity.TRANSFER)))
        val before = bal()
        val op = OpConvert.fromTransfer(dao, tr, OpType.INCOME, salary, kaspi, 1.0)
        assertEquals(before[kaspi.id]!!, bal()[kaspi.id]!!, 0.001)
        assertEquals(before[sber.id]!! + 5_600.0, bal()[sber.id]!!, 0.001)
        assertEquals(31_500.0, op.amount, 0.001)
        assertEquals(PushLinkEntity.OP, dao.linksOfRef(op.id).single().kind)
        // счёт не из перевода — отказ
        assertTrue(runCatching { OpConvert.fromTransfer(dao, tr.copy(id = "x"), OpType.INCOME, salary, sber, 1.0) }.isFailure)
    }

    @Test fun incomeToRefund_sameId_notIncome_balanceSame() = runBlocking {
        setup()
        val op = income(2_000.0); dao.upsertOperation(op)
        val before = bal()
        val n = OpConvert.toRefund(dao, op, shop)
        assertEquals(op.id, n.id)
        val saved = dao.operationById(op.id)!!
        assertEquals(OpType.EXPENSE, saved.type); assertEquals(-2_000.0, saved.amount, 0.001); assertEquals(shop.id, saved.categoryId)
        assertTrue(saved.tags.contains("возврат"))
        assertEquals("остаток не меняется", before, bal())
        val p = OpConvert.previewRefund(op)
        assertEquals(-2_000.0, p.incomeBase, 0.001); assertEquals(-2_000.0, p.expenseBase, 0.001)
    }

    @Test fun blocked_receiptAndFeeAndSameAccount() {
        val k = AccountEntity(id = "k", name = "K", currency = "KZT")
        val base = OperationEntity(type = OpType.INCOME, amount = 1.0, currency = "KZT", amountBase = 1.0, accountId = "k", categoryId = "c", date = 0)
        assertNotNull(OpConvert.blockReason(base.copy(receiptId = "r")))
        assertNotNull(OpConvert.blockReason(base.copy(importKey = "fee:t")))
        assertNotNull(OpConvert.blockReason(base.copy(amount = -1.0)))
        assertNotNull(OpConvert.previewToTransfer(base, k, 1.0).blocked)
        assertNotNull(OpConvert.previewToTransfer(base, k.copy(id = "z"), 0.0).blocked)
        assertNull(OpConvert.previewToTransfer(base, k.copy(id = "z"), 1.0).blocked)
    }
}
