package com.kurmashev.moneta

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.testing.WorkManagerTestInitHelper
import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.push.Classifier
import com.kurmashev.moneta.push.PushProcessor
import com.kurmashev.moneta.push.PushRouting
import com.kurmashev.moneta.ui.feeKey
import com.kurmashev.moneta.ui.rateText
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
 * BANK-003 (без новой миграции): пополнение без источника — не доход, а выбор назначения;
 * односторонний перевод с фактическими суммами обеих сторон и отдельной комиссией; маршруты — только подсказки;
 * вторая половина перевода связывается с уже записанным переводом без дубля, но не по одной сумме и времени.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BankTransferTest {
    private lateinit var ctx: Context
    private val dao get() = MonetaApp.dao
    private val KASPI = "kz.kaspi.mobile"
    private val HOUR = 3_600_000L

    @Before fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        WorkManagerTestInitHelper.initializeTestWorkManager(ctx)
        MonetaApp.instance.prefs.baseCurrency = "KZT"
    }

    private lateinit var kaspi: AccountEntity
    private lateinit var sber: AccountEntity
    private lateinit var shop: CategoryEntity

    private suspend fun setup() {
        shop = CategoryEntity(name = "Продукты", type = OpType.EXPENSE, icon = "cart", color = 0)
        dao.upsertCategory(shop)
        dao.upsertCategory(CategoryEntity(name = "Другое", type = OpType.EXPENSE, icon = "other", color = 0))
        dao.upsertCategory(CategoryEntity(name = "Зарплата", type = OpType.INCOME, icon = "salary", color = 0))
        kaspi = AccountEntity(name = "Kaspi Gold", currency = "KZT"); dao.upsertAccount(kaspi)
        sber = AccountEntity(name = "Сбербанк", currency = "RUB"); dao.upsertAccount(sber)
    }

    private suspend fun topUp(amount: String, t: Long, key: String) =
        PushProcessor.handle(dao, "KZT", KASPI, "Kaspi.kz", "Kaspi Gold", "Пополнение $amount ₸", t, key)

    private suspend fun pending() = dao.pendingPush(0L, Long.MAX_VALUE)

    @Test fun decide_topUpWithoutSource_isReview_clearIncomeStaysIncome() {
        val accs = listOf(AccountEntity(id = "g", name = "Kaspi Gold", currency = "KZT"))
        val t1 = "Kaspi Gold\nПополнение 31 500 ₸"
        val p1 = Classifier.classify(KASPI, "Kaspi.kz", "Kaspi Gold", "Пополнение 31 500 ₸")!!
        val d1 = PushRouting.decide(t1, p1, accs, null)
        assertTrue(d1.toString(), d1 is PushRouting.Decision.Review && d1.reason == PushRouting.TOPUP_REASON && d1.account?.id == "g")
        // пользователь уже подтверждал этого отправителя как доход — доход
        assertTrue(PushRouting.decide(t1, p1, accs, null, incomeKnown = true) is PushRouting.Decision.Op)
        // зарплата — явный доход
        val t2 = "Kaspi Gold\nЗачисление зарплаты 300 000 ₸"
        val p2 = Classifier.classify(KASPI, "Kaspi.kz", "Kaspi Gold", "Зачисление зарплаты 300 000 ₸")!!
        assertTrue(PushRouting.decide(t2, p2, accs, null) is PushRouting.Decision.Op)
        // покупка не затронута
        val t3 = "Kaspi Gold\nПокупка 5 000 ₸ MAGNUM"
        assertTrue(PushRouting.decide(t3, Classifier.classify(KASPI, "Kaspi.kz", "Kaspi Gold", "Покупка 5 000 ₸ MAGNUM")!!, accs, null)
            is PushRouting.Decision.Op)
    }

    @Test fun topUp_isNotRecordedAsIncome_salaryIs() = runBlocking {
        setup()
        val t = System.currentTimeMillis()
        assertTrue(topUp("31 500", t, "k1"))
        assertEquals("пополнение без источника доходом не записано", 0, dao.operationsOnce().size)
        val item = pending().single()
        assertEquals(PushRouting.TOPUP_REASON, item.reason)
        assertEquals(kaspi.id, item.accountId); assertEquals(31500.0, item.amount, 0.0); assertEquals("KZT", item.currency)
        assertEquals(PushStatus.REVIEW, dao.pushLogOnce().single().status)

        PushProcessor.handle(dao, "KZT", KASPI, "Kaspi.kz", "Kaspi Gold", "Зачисление зарплаты 300 000 ₸", t + HOUR, "k2")
        val op = dao.operationsOnce().single()
        assertEquals(OpType.INCOME, op.type); assertEquals(300000.0, op.amount, 0.0)
    }

    @Test fun oneSidedTransfer_actualAmounts_feeOnce_routeRemembered() = runBlocking {
        setup()
        val t = System.currentTimeMillis()
        topUp("31 500", t, "k1")
        val item = pending().single()
        // курс для комиссии в ₽ — в базе: без курса комиссия больше не записывается 1:1, и тест не зависит от сети
        dao.upsertRates(listOf(RateEntity(Rates.day(t), "KZT", 500.0), RateEntity(Rates.day(t), "RUB", 100.0)))
        // пользователь выбрал Сбербанк и ввёл фактическое списание 63 000 ₽ и комиссию 300 ₽
        PushProcessor.confirmTransfer(dao, item, sber, kaspi, 63000.0, 31500.0, fee = 300.0)

        val tr = dao.transfersOnce().single()
        assertEquals(sber.id, tr.fromAccountId); assertEquals(kaspi.id, tr.toAccountId)
        assertEquals(63000.0, tr.fromAmount, 0.0); assertEquals(31500.0, tr.toAmount, 0.0)
        assertEquals(item.time, tr.date)
        // доходов нет, комиссия — один расход со счёта списания, привязанный к переводу
        val ops = dao.operationsOnce()
        assertEquals(1, ops.size)
        val fee = ops.single()
        assertEquals(OpType.EXPENSE, fee.type); assertEquals(300.0, fee.amount, 0.0); assertEquals("RUB", fee.currency)
        assertEquals(sber.id, fee.accountId); assertEquals(feeKey(tr.id), fee.importKey)
        assertEquals(0, pending().size)
        val log = dao.pushLogOnce().single()
        assertEquals(PushStatus.MANUAL, log.status)
        val links = dao.linksOfLog(log.id)
        assertTrue(links.any { it.refId == tr.id && it.kind == PushLinkEntity.TRANSFER })
        assertTrue(links.any { it.refId == fee.id && it.kind == PushLinkEntity.OP })
        // маршрут запомнен как подсказка
        assertEquals(1, dao.route(sber.id, kaspi.id)!!.uses)
        // курс — по фактическим суммам
        assertEquals("1 ₸ = 2 ₽", rateText(63000.0, "RUB", 31500.0, "KZT"))
    }

    @Test fun laterSecondHalf_linksToExistingTransfer_noDuplicate() = runBlocking {
        setup()
        val t = System.currentTimeMillis()
        topUp("31 500", t, "k1")
        PushProcessor.confirmTransfer(dao, pending().single(), sber, kaspi, 63000.0, 31500.0)
        val tr = dao.transfersOnce().single()

        // позже приходит списание со Сбербанка — та же сторона, точная сумма, ровно один перевод
        PushProcessor.handle(dao, "KZT", "ru.sberbankmobile", "СберБанк", "Сбербанк", "Перевод 63 000 ₽ на карту другого банка", t + 10 * 60_000L, "s1")
        assertEquals("второго перевода нет", 1, dao.transfersOnce().size)
        assertEquals(0, dao.operationsOnce().size)
        assertEquals(0, pending().size)
        val second = dao.pushLogOnce().first { it.notifKey == "s1" }
        assertEquals(PushStatus.AUTO, second.status)
        assertEquals(sber.id, second.accountId)
        assertTrue(dao.linksOfLog(second.id).any { it.refId == tr.id && it.kind == PushLinkEntity.TRANSFER })
        assertEquals(2, dao.logsOfRefOnce(tr.id).size)
    }

    @Test fun secondHalfAlreadyWaiting_isClosedByTheSameTransfer() = runBlocking {
        setup()
        val t = System.currentTimeMillis()
        PushProcessor.handle(dao, "KZT", "ru.sberbankmobile", "СберБанк", "Сбербанк", "Перевод 63 000 ₽ на карту другого банка", t, "s1")
        topUp("31 500", t + 5 * 60_000L, "k1")
        assertEquals(2, pending().size)
        val kItem = pending().first { it.accountId == kaspi.id }
        PushProcessor.confirmTransfer(dao, kItem, sber, kaspi, 63000.0, 31500.0)
        val tr = dao.transfersOnce().single()
        assertEquals("обе половины закрыты одним переводом", 0, pending().size)
        assertEquals(2, dao.logsOfRefOnce(tr.id).size)
        assertEquals(0, dao.operationsOnce().size)
    }

    @Test fun amountAndTimeAlone_doNotLink() = runBlocking {
        setup()
        val halyk = AccountEntity(name = "Halyk Bank", currency = "KZT"); dao.upsertAccount(halyk)
        val t = System.currentTimeMillis()
        // два вручную записанных перевода на Kaspi с одинаковой суммой — совпадение не единственное
        dao.upsertTransfer(TransferEntity(fromAccountId = sber.id, toAccountId = kaspi.id, fromAmount = 63000.0, toAmount = 31500.0, date = t - HOUR))
        dao.upsertTransfer(TransferEntity(fromAccountId = sber.id, toAccountId = kaspi.id, fromAmount = 62000.0, toAmount = 31500.0, date = t - 2 * HOUR))
        topUp("31 500", t, "k1")
        assertEquals("неоднозначно — на проверку, без связи", 1, pending().size)
        // та же сумма и время, но другой счёт — не связываем
        PushProcessor.handle(dao, "KZT", "kz.halyk", "Halyk", "Halyk Bank", "Пополнение 31 500 ₸", t + 4 * 60_000L, "h1")
        assertEquals(2, dao.transfersOnce().size)
        assertTrue(dao.pushLinksOnce().none { it.kind == PushLinkEntity.TRANSFER })
        assertEquals(0, dao.operationsOnce().size)
    }

    @Test fun ownCash_andRefund_areNotIncome() = runBlocking {
        setup()
        val t = System.currentTimeMillis()
        topUp("20 000", t, "k1")
        PushProcessor.confirmCashDeposit(dao, pending().single(), kaspi, 20000.0)
        val tr = dao.transfersOnce().single()
        assertEquals(kaspi.id, tr.toAccountId)
        val cash = dao.accountsOnce().first { it.id == tr.fromAccountId }
        assertEquals("KZT", cash.currency)
        assertEquals(0, dao.operationsOnce().size)

        topUp("5 000", t + 2 * HOUR, "k2")
        PushProcessor.confirmRefund(dao, "KZT", pending().single(), 5000.0, kaspi, shop)
        val op = dao.operationsOnce().single()
        assertEquals(OpType.EXPENSE, op.type); assertEquals(-5000.0, op.amount, 0.0); assertEquals(shop.id, op.categoryId)
        assertNotNull(dao.pushLogOnce().firstOrNull { it.notifKey == "k2" && it.status == PushStatus.MANUAL })
        assertTrue(dao.operationsOnce().none { it.type == OpType.INCOME })
    }
}
