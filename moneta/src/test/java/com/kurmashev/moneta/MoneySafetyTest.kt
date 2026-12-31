package com.kurmashev.moneta

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.testing.WorkManagerTestInitHelper
import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.push.Fx
import com.kurmashev.moneta.push.PushProcessor
import com.kurmashev.moneta.push.PushRouting
import com.kurmashev.moneta.receipt.ReceiptAi
import com.kurmashev.moneta.receipt.ReceiptItem
import com.kurmashev.moneta.receipt.ReceiptPlan
import com.kurmashev.moneta.receipt.ReceiptSaver
import com.kurmashev.moneta.ui.feeKey
import com.kurmashev.moneta.ui.parseRate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

/**
 * Аудит денежной логики 31.12.2026: чужая валюта, нет курса, повторы и потери операций, комиссии, закрытые счета,
 * регулярные платежи, смена основной валюты. Сеть подменена, данные вымышленные.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MoneySafetyTest {
    private val dao get() = MonetaApp.dao
    private val KASPI = "kz.kaspi.mobile"
    private val SMS = "com.google.android.apps.messaging"
    private lateinit var gold: AccountEntity
    private lateinit var shop: CategoryEntity
    private val realHttp = Rates.http

    @Before fun setUp() {
        val ctx: Context = ApplicationProvider.getApplicationContext()
        WorkManagerTestInitHelper.initializeTestWorkManager(ctx)
        MonetaApp.instance.prefs.baseCurrency = "KZT"
        Rates.http = { throw java.io.IOException("нет сети") }
        runBlocking {
            shop = CategoryEntity(name = "Продукты", type = OpType.EXPENSE, icon = "cart", color = 0); dao.upsertCategory(shop)
            dao.upsertCategory(CategoryEntity(name = "Другое", type = OpType.EXPENSE, icon = "other", color = 0))
            dao.upsertCategory(CategoryEntity(name = "Зарплата", type = OpType.INCOME, icon = "salary", color = 0))
            gold = AccountEntity(name = "Kaspi Gold", currency = "KZT"); dao.upsertAccount(gold)
        }
    }

    @After fun tearDown() { Rates.http = realHttp }

    private suspend fun push(text: String, time: Long, key: String) =
        PushProcessor.handle(dao, "KZT", KASPI, "Kaspi.kz", "Kaspi Gold", text, time, key)
    private suspend fun sms(text: String, time: Long, key: String) =
        PushProcessor.handle(dao, "KZT", SMS, "Сообщения", "KASPI", "Kaspi Gold: $text", time, key)
    private suspend fun pending() = dao.pendingPush(0L, Long.MAX_VALUE)
    private suspend fun balance(a: AccountEntity) = balances(dao.accountsOnce(), dao.operationsOnce(), dao.transfersOnce())[a.id] ?: 0.0
    private suspend fun rates(vararg r: Pair<String, Double>, at: Long = System.currentTimeMillis()) =
        dao.upsertRates(r.map { RateEntity(Rates.day(at), it.first, it.second) })

    // ---------------- 1. Уведомление в чужой валюте ----------------

    @Test fun usdNotification_onTengeAccount_needsRealCharge() = runBlocking {
        push("Покупка 23,20 \$ OPENAI", System.currentTimeMillis(), "u1")
        val item = pending().single()
        assertEquals("USD", item.currency); assertEquals(gold.id, item.accountId)
        // суммой в долларах подтвердить нельзя — ни расходом, ни наличными, ни возвратом, ни переводом
        val other = AccountEntity(name = "Другой", currency = "KZT"); dao.upsertAccount(other)
        assertEquals(PushProcessor.Confirm.WRONG_CURRENCY, PushProcessor.confirm(dao, "KZT", item, OpType.EXPENSE, 23.2, gold, shop, false))
        assertEquals(PushProcessor.Confirm.WRONG_CURRENCY, PushProcessor.confirmCashDeposit(dao, item, gold, 23.2))
        assertEquals(PushProcessor.Confirm.WRONG_CURRENCY, PushProcessor.confirmRefund(dao, "KZT", item, 23.2, gold, shop))
        assertEquals(PushProcessor.Confirm.WRONG_CURRENCY, PushProcessor.confirmTransfer(dao, item, gold, other, 23.2, 23.2))
        assertTrue(dao.operationsOnce().isEmpty() && dao.transfersOnce().isEmpty()); assertEquals(1, pending().size)
        // фактическое списание в тенге — записывается в валюте счёта, исходная сумма остаётся пометкой
        assertEquals(PushProcessor.Confirm.SAVED,
            PushProcessor.confirm(dao, "KZT", item, OpType.EXPENSE, 11001.44, gold, shop, false, amountCurrency = "KZT"))
        val op = dao.operationsOnce().single()
        assertEquals("KZT", op.currency); assertEquals(11001.44, op.amount, 0.0); assertEquals(11001.44, op.amountBase, 0.0)
        assertEquals("USD", Fx.parse(op.tags)!!.currency); assertEquals(23.2, Fx.parse(op.tags)!!.amount, 0.001)
        assertEquals(-11001.44, balance(gold), 0.001)
    }

    // ---------------- 2. Отказ и отмена ----------------

    @Test fun declined_onlyInJournal_canBeSentToReview() = runBlocking {
        push("Отказ: недостаточно средств. Покупка 5 000 ₸ MAGNUM", System.currentTimeMillis(), "d1")
        assertTrue(dao.operationsOnce().isEmpty()); assertTrue(pending().isEmpty())
        val l = dao.pushLogOnce().single()
        assertEquals(PushStatus.REJECTED, l.status); assertEquals(PushRouting.DECLINED_REASON, l.reason)
        assertTrue(PushProcessor.reviewAgain(dao, l))
        assertTrue("повторное нажатие второй карточки не создаёт", !PushProcessor.reviewAgain(dao, l))
        assertEquals(5000.0, pending().single().amount, 0.0)
        assertEquals(PushStatus.REVIEW, dao.logById(l.id)!!.status)
        assertTrue("сама операция не создаётся", dao.operationsOnce().isEmpty())
    }

    @Test fun cancelledPurchase_returnsMoney_once() = runBlocking {
        val t = System.currentTimeMillis() - 3_600_000L
        push("Покупка 5 000 ₸ MAGNUM", t, "c1")
        push("Отмена покупки 5 000 ₸ MAGNUM", t + 1_800_000L, "c2")
        assertEquals("баланс как до покупки", 0.0, balance(gold), 0.001)
        val back = dao.operationsOnce().single { it.amount < 0 }
        assertEquals(OpType.EXPENSE, back.type)
        // SMS о той же отмене — не второй возврат
        sms("Отмена покупки 5 000 ₸ MAGNUM", t + 1_830_000L, "c3")
        assertEquals(2, dao.operationsOnce().size)
    }

    @Test fun cancelWithoutPurchase_goesToReview_evenWithMerchantRule() = runBlocking {
        dao.upsertMerchantRule(MerchantRuleEntity("magnum", OpType.EXPENSE, shop.id))
        push("Отмена покупки 7 000 ₸ MAGNUM", System.currentTimeMillis(), "c4")
        assertTrue(dao.operationsOnce().isEmpty())
        assertEquals(PushRouting.REFUND_REASON, pending().single().reason)
    }

    // ---------------- 5. Нет курса ----------------

    @Test fun noRate_isNeverSavedOneToOne_push() = runBlocking {
        val usd = AccountEntity(name = "Долларовая", currency = "USD", aliases = "USDCARD"); dao.upsertAccount(usd)
        PushProcessor.handle(dao, "KZT", "com.test.bank", "Тест Банк", "USDCARD", "Покупка 20 \$ SHOP. Доступно 80 \$", System.currentTimeMillis(), "n1")
        assertTrue("без курса автозаписи нет", dao.operationsOnce().isEmpty())
        val item = pending().single()
        assertEquals(PushRouting.noRateReason("USD", "KZT"), item.reason)
        assertEquals(PushProcessor.Confirm.NO_RATE, PushProcessor.confirm(dao, "KZT", item, OpType.EXPENSE, 20.0, usd, shop, false))
        assertTrue(dao.operationsOnce().isEmpty()); assertEquals(1, pending().size)
        assertEquals(PushProcessor.Confirm.SAVED,
            PushProcessor.confirm(dao, "KZT", item, OpType.EXPENSE, 20.0, usd, shop, false, manualRate = 500.0))
        val op = dao.operationsOnce().single()
        assertEquals(10000.0, op.amountBase, 0.0); assertEquals(500.0, op.rate, 0.0); assertTrue(op.rateManual)
    }

    private suspend fun receipt(currency: String): ReceiptSaver.Draft {
        val items = listOf(ReceiptItem("Вода", 1.0, 45.0, 45.0, "Продукты"))
        val r = ReceiptEntity(date = System.currentTimeMillis(), store = "Kiosk", total = 45.0, currency = currency, accountId = gold.id, imagePath = "",
            itemsJson = ReceiptAi.itemsToJson(items), status = ReceiptStatus.READY)
        dao.upsertReceipt(r)
        return ReceiptSaver.Draft(r.id, "Kiosk", r.date, currency, 45.0, items, ReceiptPlan.Mode.ITEMS, false, gold, null, listOf(null))
    }

    @Test fun receipt_withoutRate_asks_thenSavesWithEnteredRate() = runBlocking {
        rates("KZT" to 500.0)                                   // курсы на день есть, а SGD среди них нет
        val d = receipt("SGD")
        assertEquals(ReceiptSaver.Outcome.NoRate("SGD", "KZT"), ReceiptSaver.confirm(d))
        assertTrue(dao.operationsOnce().isEmpty()); assertEquals(ReceiptStatus.READY, dao.receipt(d.receiptId)!!.status)
        val out = ReceiptSaver.confirm(d.copy(rates = mapOf(ReceiptSaver.rateKey("SGD", "KZT") to 380.0)))
        assertTrue("$out", out is ReceiptSaver.Outcome.Saved)
        assertEquals(17100.0, dao.operationsOnce().single().amount, 0.001)
    }

    @Test fun missingCurrency_isDownloaded() = runBlocking {
        rates("KZT" to 500.0)
        Rates.http = { """{"usd":{"kzt":500,"sgd":1.25}}""" }
        assertEquals(400.0, Rates.rate(dao, System.currentTimeMillis(), "SGD", "KZT")!!, 1e-9)
        val out = ReceiptSaver.confirm(receipt("SGD"))
        assertTrue("$out", out is ReceiptSaver.Outcome.Saved)
        assertEquals(18000.0, dao.operationsOnce().single().amount, 0.001)
    }

    @Test fun import_withoutRate_writesNothing_thenUsesEnteredRate() = runBlocking {
        val t = System.currentTimeMillis()
        val p = ParsedImport(listOf(ImpOp(OpType.EXPENSE, t, "Еда", "Карта $", 10.0, "USD", 0.0, "", "", "", "k#0")), emptyList(), mapOf("Карта $" to "USD"), null)
        val e = try { Importer.apply(dao, p, "KZT") {}; null } catch (x: Importer.NoRate) { x }
        assertEquals("USD", e?.from)
        assertTrue(dao.operationsOnce().isEmpty()); assertEquals("счёт тоже не создан", 1, dao.accountsOnce().size)
        Importer.apply(dao, p, "KZT", mapOf("USD" to 500.0)) {}
        assertEquals(5000.0, dao.operationsOnce().single().amountBase, 0.001)
    }

    @Test fun rateInput() {
        assertEquals(380.5, parseRate(" 380,5 ")!!, 0.0)
        assertNull(parseRate("0")); assertNull(parseRate("-1")); assertNull(parseRate("abc"))
    }

    // ---------------- 6. Вторая такая же покупка ----------------

    @Test fun secondPurchase_otherBalanceOrMerchant_isRecorded() = runBlocking {
        val t = System.currentTimeMillis()
        push("Покупка 120 ₸ BUS. Доступно 1 000 ₸", t, "a1")
        push("Покупка 120 ₸ BUS. Доступно 880 ₸", t + 60_000, "a2")
        assertEquals("два билета — две траты", 2, dao.operationsOnce().size)
        push("Покупка 120 ₸ KIOSK", t + 90_000, "a3")
        // продавец новый, но у a1/a2 продавец BUS — третья трата
        assertEquals(3, dao.operationsOnce().size)
        assertTrue(pending().isEmpty())
        // SMS о тех же трёх — ни одной новой
        sms("Покупка 120 ₸ BUS. Доступно 1 000 ₸", t + 91_000, "s1"); sms("Покупка 120 ₸ BUS. Доступно 880 ₸", t + 92_000, "s2")
        sms("Покупка 120 ₸ KIOSK", t + 93_000, "s3")
        assertEquals(3, dao.operationsOnce().size)
    }

    @Test fun secondPurchase_smsFirst_thenPushes_isRecorded() = runBlocking {
        val t = System.currentTimeMillis()
        sms("Покупка 120 ₸ BUS. Доступно 1 000 ₸", t, "s1")
        push("Покупка 120 ₸ BUS. Доступно 1 000 ₸", t + 5_000, "p1")
        assertEquals("пуш и SMS — одна трата", 1, dao.operationsOnce().size)
        push("Покупка 120 ₸ BUS. Доступно 880 ₸", t + 60_000, "p2")
        assertEquals(2, dao.operationsOnce().size)
    }

    @Test fun sameText_isNotLost_goesToReview_androidRepeatIsNot() = runBlocking {
        val t = System.currentTimeMillis()
        push("Покупка 120 ₸ BUS", t, "a1")
        push("Покупка 120 ₸ BUS", t + 2_000, "a1")               // Android обновил то же уведомление
        assertTrue(pending().isEmpty()); assertEquals(1, dao.operationsOnce().size)
        push("Покупка 120 ₸ BUS", t + 60_000, "a2")              // другое уведомление с тем же текстом — решает владелец
        assertEquals(1, dao.operationsOnce().size)
        val item = pending().single()
        assertEquals(PushRouting.REPEAT_REASON, item.reason)
        assertEquals(PushProcessor.Confirm.SAVED, PushProcessor.confirm(dao, "KZT", item, OpType.EXPENSE, 120.0, gold, shop, false))
        assertEquals(-240.0, balance(gold), 0.001)
    }

    // ---------------- 7. Пуш и SMS одновременно ----------------

    @Test fun pushAndSms_atTheSameMoment_oneOperation() = runBlocking {
        val t = System.currentTimeMillis()
        repeat(15) { i ->
            val sum = 1_000 + i
            listOf(async(Dispatchers.IO) { push("Покупка $sum ₸ MAGNUM", t + i, "p$i") }, async(Dispatchers.IO) { sms("Покупка $sum ₸ MAGNUM", t + i + 1, "s$i") }).awaitAll()
            assertEquals("покупка на $sum ₸", 1, dao.operationsOnce().count { it.amount == sum.toDouble() })
        }
    }

    // ---------------- 9. Комиссия ----------------

    @Test fun ownTransferWithFee_feeIsRecorded() = runBlocking {
        val dep = AccountEntity(name = "Депозит Отбасы", currency = "KZT"); dao.upsertAccount(dep)
        PushProcessor.handle(dao, "KZT", KASPI, "Kaspi.kz", "Kaspi.kz", "Перевод 10 000 ₸ с Kaspi Gold на Депозит Отбасы, комиссия 150 ₸", System.currentTimeMillis(), "f1")
        val tr = dao.transfersOnce().single()
        assertEquals(10000.0, tr.fromAmount, 0.0)
        val fee = dao.operationsOnce().single()
        assertEquals(150.0, fee.amount, 0.0); assertEquals(gold.id, fee.accountId); assertEquals(feeKey(tr.id), fee.importKey)
        assertEquals(-10150.0, balance(gold), 0.001); assertEquals(10000.0, balance(dep), 0.001)
    }

    @Test fun manualConfirm_withFee_twoLinkedOperations() = runBlocking {
        push("Покупка: 350,00 ฿ (5 180,00 ₸)\nКомиссия: 50,00 ฿\nSUPERMARKET PHUKET\nДоступно: 94 770,00 ₸", System.currentTimeMillis(), "f2")
        val item = pending().single()
        assertEquals("комиссия видна карточке", 50.0, PushProcessor.reparse(item)!!.fee, 0.0)
        PushProcessor.confirm(dao, "KZT", item, OpType.EXPENSE, 5180.0, gold, shop, false, fee = 740.0)
        val ops = dao.operationsOnce()
        assertEquals(listOf(740.0, 5180.0), ops.map { it.amount }.sorted())
        assertEquals(2, dao.linksOfLog(dao.pushLogOnce().single().id).size)
        assertEquals(-5920.0, balance(gold), 0.001)
    }

    // ---------------- 3. Закрытый счёт ----------------

    @Test fun closedAccount_staysInOldOperation() {
        val closed = AccountEntity(id = "old", name = "Старая", currency = "THB", deleted = true)
        val live = listOf(AccountEntity(id = "a", name = "A", currency = "KZT"), AccountEntity(id = "b", name = "B", currency = "KZT"))
        assertEquals("old", AccountPick.of("old", live, listOf(closed), isNew = false)?.id)
        assertEquals("Старая (удалён)", AccountPick.title(closed))
        assertNull("неизвестный счёт не подменяется первым", AccountPick.of("нет", live, listOf(closed), isNew = false))
        assertEquals("b", AccountPick.of("b", live, listOf(closed), isNew = false)?.id)
        assertEquals("новая операция — первый действующий", "a", AccountPick.of("old", live, listOf(closed), isNew = true)?.id)
        assertEquals("b", AccountPick.of("a", live, emptyList(), isNew = true, exclude = "a")?.id)
    }

    // ---------------- 4. Перевод из формы ----------------

    @Test fun transferSavedTwice_isOneTransferAndOneFee() = runBlocking {
        val dep = AccountEntity(name = "Депозит", currency = "KZT"); dao.upsertAccount(dep)
        val tr = TransferEntity(id = "draft", fromAccountId = gold.id, toAccountId = dep.id, fromAmount = 1000.0, toAmount = 1000.0, date = 1_800_000_000_000L)
        repeat(2) { TransferSave.save(dao, tr, "KZT", dep.name, 50.0, 1.0, "draft-fee") }
        assertEquals(1, dao.transfersOnce().size)
        val fee = dao.operationsOnce().single()
        assertEquals(50.0, fee.amount, 0.0); assertEquals(feeKey(tr.id), fee.importKey)
        // комиссию убрали при правке
        TransferSave.save(dao, tr, "KZT", dep.name, 0.0, 1.0, "draft-fee", fee)
        assertTrue(dao.operationsOnce().isEmpty())
    }

    // ---------------- 10–11. Регулярные платежи ----------------

    private fun day(y: Int, m: Int, d: Int) = Calendar.getInstance().apply { clear(); set(y, m - 1, d, 12, 0) }.timeInMillis
    private fun dm(ms: Long) = Calendar.getInstance().apply { timeInMillis = ms }.let { "${it.get(Calendar.DAY_OF_MONTH)}.${it.get(Calendar.MONTH) + 1}" }

    @Test fun recurring_recordedTwice_isOneOperation() = runBlocking {
        val r = RecurringEntity(name = "Аренда", amount = 100.0, currency = "KZT", accountId = gold.id, categoryId = shop.id,
            nextDate = System.currentTimeMillis() - 60_000)
        dao.upsertRecurring(r)
        val out = listOf(1, 2).map { async(Dispatchers.IO) { Recurring.record(dao, r) } }.awaitAll()
        assertEquals(setOf(Recurring.Recorded.SAVED, Recurring.Recorded.ALREADY), out.toSet())
        assertEquals(1, dao.operationsOnce().size)
        assertNotEquals(r.nextDate, dao.recurringOnce().single().nextDate)
    }

    @Test fun recurring_withoutRate_asks() = runBlocking {
        val r = RecurringEntity(name = "Подписка", amount = 10.0, currency = "USD", accountId = gold.id, categoryId = shop.id, nextDate = System.currentTimeMillis() - 60_000)
        dao.upsertRecurring(r)
        assertEquals(Recurring.Recorded.NO_RATE, Recurring.record(dao, r))
        assertTrue(dao.operationsOnce().isEmpty()); assertEquals("срок не сдвинут", r.nextDate, dao.recurringOnce().single().nextDate)
        assertEquals(Recurring.Recorded.SAVED, Recurring.record(dao, r, manualRate = 500.0))
        assertEquals(5000.0, dao.operationsOnce().single().amountBase, 0.0)
    }

    @Test fun recurring_keepsOriginalDay() {
        val seen = ArrayList<String>(); var d = day(2027, 1, 31)
        repeat(4) { d = Recurring.next(d, "month"); seen += dm(d) }
        assertEquals(listOf("28.2", "31.3", "30.4", "31.5"), seen)
        assertEquals("28.2", dm(Recurring.next(day(2028, 2, 29), "year")))
        assertEquals("високосный год — снова 29-е", "29.2",
            dm(generateSequence(day(2028, 2, 29)) { Recurring.next(it, "year") }.elementAt(4)))
        assertEquals("обычный день не меняется", "15.2", dm(Recurring.next(day(2027, 1, 15), "month")))
        assertEquals("7.2", dm(Recurring.next(day(2027, 1, 31), "week")))
    }

    // ---------------- 12. Смена основной валюты ----------------

    @Test fun baseCurrencyChange_refundKeepsRate() = runBlocking {
        rates("KZT" to 500.0, "RUB" to 100.0)
        dao.upsertOperation(OperationEntity(id = "r", type = OpType.EXPENSE, amount = -1000.0, currency = "KZT", amountBase = -1000.0,
            accountId = gold.id, categoryId = shop.id, date = System.currentTimeMillis()))
        BaseCurrency.change(dao, "KZT", "RUB") { _, _ -> }
        val o = dao.operationById("r")!!
        assertEquals(-200.0, o.amountBase, 1e-6); assertEquals(0.2, o.rate, 1e-9)
    }
}
