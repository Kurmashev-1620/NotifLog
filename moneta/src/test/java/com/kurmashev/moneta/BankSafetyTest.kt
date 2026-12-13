package com.kurmashev.moneta

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.testing.WorkManagerTestInitHelper
import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.push.Classifier
import com.kurmashev.moneta.push.PushProcessor
import com.kurmashev.moneta.push.TxKind
import com.kurmashev.moneta.push.TxType
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Защиты, перенесённые из ветки codex/zeni (13.12.2026): кешбэк в тексте покупки, одноразовые пароли, двойное подтверждение,
 * ложные дубликаты, однозначная склейка перевода из двух уведомлений.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BankSafetyTest {
    private lateinit var ctx: Context
    private val dao get() = MonetaApp.dao

    @Before fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        WorkManagerTestInitHelper.initializeTestWorkManager(ctx)
        MonetaApp.instance.prefs.baseCurrency = "KZT"
    }

    private suspend fun cats() {
        listOf("Продукты" to "cart", "Другое" to "other").forEach { (n, i) ->
            dao.upsertCategory(CategoryEntity(name = n, type = OpType.EXPENSE, icon = i, color = 0))
        }
        dao.upsertCategory(CategoryEntity(name = "Зарплата", type = OpType.INCOME, icon = "salary", color = 0))
    }

    // ---------------- Классификатор ----------------

    @Test fun purchaseWithCashbackNote_staysExpenseForFullAmount() {
        val p = Classifier.classify("kz.kaspi.mobile", "Kaspi.kz", "Kaspi Gold",
            "Покупка 5 000 ₸ MAGNUM\nНачислен кешбэк: 50 ₸\nДоступно: 10 000 ₸")!!
        assertEquals(TxType.EXPENSE, p.type)
        assertNotEquals(TxKind.CASHBACK, p.kind)
        assertEquals(5000.0, p.amount, 0.001)
    }

    @Test fun realCashbackCredit_isStillIncome() {
        val p = Classifier.classify("kz.kaspi.mobile", "Kaspi.kz", "Kaspi Gold", "Начислен кешбэк 1 250 ₸")!!
        assertEquals(TxKind.CASHBACK, p.kind)
        assertEquals(TxType.INCOME, p.type)
    }

    @Test fun oneTimePasswords_areNeverFinancial_evenFromTrustedSource() {
        assertNull(Classifier.classify("other.bank", "Bank", "Card", "OTP 123456 for payment of 70 USD. Balance: 120 USD", trust = 1))
        assertNull(Classifier.classify("kz.kaspi.mobile", "Kaspi.kz", "Kaspi", "Одноразовый пароль 4821 для оплаты 5 000 ₸", trust = 1))
        assertNull(Classifier.classify("other.bank", "Bank", "Card", "Код подтверждения 739204. Покупка 12 000 ₸", trust = 1))
    }

    @Test fun cardMaskIsNotTakenForPassword() {
        assertNotNull(Classifier.classify("kz.kaspi.mobile", "Kaspi.kz", "Kaspi Gold", "Покупка 2 500 ₸ карта *1234 MAGNUM. Доступно 30 000 ₸"))
    }

    // ---------------- Двойное подтверждение ----------------

    @Test fun doubleConfirm_writesOneOperation() = runBlocking {
        cats()
        val acc = AccountEntity(name = "Kaspi Gold", currency = "KZT"); dao.upsertAccount(acc)
        PushProcessor.handle(dao, "KZT", "kz.kaspi.mobile", "Kaspi.kz", "Kaspi Gold", "Пополнение 31 500 ₸", System.currentTimeMillis(), "k1")
        val item = dao.pendingPush(0, Long.MAX_VALUE).single()
        val salary = dao.categoriesOnce().first { it.name == "Зарплата" }
        listOf(1, 2).map { async { PushProcessor.confirm(dao, "KZT", item, OpType.INCOME, 31500.0, acc, salary, false) } }.awaitAll()
        PushProcessor.confirm(dao, "KZT", item, OpType.INCOME, 31500.0, acc, salary, false)  // устаревший экран
        assertEquals(1, dao.operationsOnce().size)
        // отклонить уже подтверждённое нельзя
        PushProcessor.dismiss(dao, item, false)
        assertEquals(1, dao.operationsOnce().size)
    }

    @Test fun doubleConfirmTransfer_writesOneTransfer() = runBlocking {
        cats()
        val kaspi = AccountEntity(name = "Kaspi Gold", currency = "KZT"); dao.upsertAccount(kaspi)
        val cash = AccountEntity(name = "Наличные", currency = "KZT"); dao.upsertAccount(cash)
        PushProcessor.handle(dao, "KZT", "kz.kaspi.mobile", "Kaspi.kz", "Kaspi Gold", "Пополнение 31 500 ₸", System.currentTimeMillis(), "k2")
        val item = dao.pendingPush(0, Long.MAX_VALUE).single()
        repeat(2) { PushProcessor.confirmTransfer(dao, item, cash, kaspi, 31500.0, 31500.0) }
        assertEquals(1, dao.transfersOnce().size)
        // неверный ввод ничего не пишет
        PushProcessor.confirmTransfer(dao, item, kaspi, kaspi, 1.0, 1.0)
        assertEquals(1, dao.transfersOnce().size)
    }

    // ---------------- Дубликаты ----------------

    @Test fun twoPurchasesSameAmountSameChannel_areBothKept_pushPlusSmsIsOne() = runBlocking {
        cats()
        val t = System.currentTimeMillis()
        // счёт не найден → обе на проверку
        PushProcessor.handle(dao, "KZT", "com.test.bank", "Тест Банк", "Карта", "Покупка 2 500 ₸ Кофейня", t, "a")
        PushProcessor.handle(dao, "KZT", "com.test.bank", "Тест Банк", "Карта", "Покупка 2 500 ₸ Аптека", t + 60_000, "b")
        assertEquals("две разные покупки на одну сумму — не дубль", 2, dao.pendingPush(0, Long.MAX_VALUE).size)
        // то же списание пришло SMS (другой канал) — дубль
        PushProcessor.handle(dao, "KZT", "com.android.messaging", "SMS", "TESTBANK", "Покупка 2 500 ₸ Кофейня", t + 90_000, "c")
        assertEquals(2, dao.pendingPush(0, Long.MAX_VALUE).size)
        // точный повтор того же уведомления — дубль
        PushProcessor.handle(dao, "KZT", "com.test.bank", "Тест Банк", "Карта", "Покупка 2 500 ₸ Аптека", t + 60_000, "b2")
        assertEquals(2, dao.pendingPush(0, Long.MAX_VALUE).size)
    }

    // ---------------- Перевод из двух уведомлений ----------------

    @Test fun ambiguousSecondHalf_isNotGlued() = runBlocking {
        cats()
        val kaspi = AccountEntity(name = "Kaspi Gold", currency = "KZT"); dao.upsertAccount(kaspi)
        val halyk = AccountEntity(name = "Halyk Card", currency = "KZT"); dao.upsertAccount(halyk)
        val dep = AccountEntity(name = "Депозит Отбасы", currency = "KZT"); dao.upsertAccount(dep)
        val t = System.currentTimeMillis()
        PushProcessor.handle(dao, "KZT", "kz.kaspi.mobile", "Kaspi.kz", "Kaspi Gold", "Перевод 70 000 ₸ клиенту", t, "a")
        PushProcessor.handle(dao, "KZT", "kz.halyk.onlinebank", "Halyk", "Halyk Card", "Перевод 70 000 ₸ клиенту", t + 30_000, "b")
        PushProcessor.handle(dao, "KZT", "kz.otbasy", "Отбасы", "Депозит Отбасы", "Поступил перевод 70 000 ₸", t + 60_000, "c")
        assertEquals("две подходящие половины — не угадываем", 0, dao.transfersOnce().size)
    }

    @Test fun matchingBankReference_gluesTheRightHalf() = runBlocking {
        cats()
        val kaspi = AccountEntity(name = "Kaspi Gold", currency = "KZT"); dao.upsertAccount(kaspi)
        val halyk = AccountEntity(name = "Halyk Card", currency = "KZT"); dao.upsertAccount(halyk)
        val dep = AccountEntity(name = "Депозит Отбасы", currency = "KZT"); dao.upsertAccount(dep)
        val t = System.currentTimeMillis()
        PushProcessor.handle(dao, "KZT", "kz.kaspi.mobile", "Kaspi.kz", "Kaspi Gold", "Перевод 70 000 ₸ клиенту RRN 123456789012", t, "a")
        PushProcessor.handle(dao, "KZT", "kz.otbasy", "Отбасы", "Депозит Отбасы", "Поступил перевод 70 000 ₸ RRN 999999999999", t + 30_000, "b")
        assertEquals("номера операций разные — не склеиваем", 0, dao.transfersOnce().size)
        PushProcessor.handle(dao, "KZT", "kz.otbasy", "Отбасы", "Депозит Отбасы", "Поступил перевод 70 000 ₸ RRN 123456789012", t + 60_000, "c")
        val tr = dao.transfersOnce().single()
        assertEquals(kaspi.id, tr.fromAccountId)
        assertEquals(dep.id, tr.toAccountId)
    }
}
