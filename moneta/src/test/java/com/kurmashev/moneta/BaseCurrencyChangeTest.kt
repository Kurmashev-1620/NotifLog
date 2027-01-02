package com.kurmashev.moneta

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.testing.WorkManagerTestInitHelper
import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.google.GoogleSync
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate
import java.time.ZoneId

/**
 * STAB-CUR-001 (GitHub #14): смена основной валюты без некорректного пересчёта.
 * Данные вымышленные. Курсы в базу кладутся заранее на каждый нужный день (и на сегодня) —
 * так ни старый, ни новый код не ходит в интернет: курс «есть в базе» или «его нет совсем».
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BaseCurrencyChangeTest {
    private val dao get() = MonetaApp.dao
    private val prefs get() = MonetaApp.instance.prefs
    private lateinit var http: (String) -> String
    private lateinit var usd: AccountEntity
    private lateinit var kzt: AccountEntity
    private lateinit var rub: AccountEntity
    private lateinit var food: CategoryEntity

    private val day0 = noon(2026, 3, 9)    // раньше
    private val day1 = noon(2026, 3, 10)   // позже
    private val today get() = Rates.day(System.currentTimeMillis())

    private fun noon(y: Int, m: Int, d: Int) =
        LocalDate.of(y, m, d).atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()
    private val prefsDir get() = File(ctx.dataDir, "shared_prefs")

    @Before fun setUp() {
        WorkManagerTestInitHelper.initializeTestWorkManager(ctx)
        BaseCurrency.unconfirmed = null
        prefs.baseCurrency = "USD"
        http = Rates.http; Rates.http = { throw java.io.IOException("в тестах сети нет") }
    }

    @After fun tearDown() {
        prefsDir.setWritable(true)
        BaseCurrency.unconfirmed = null
        Rates.http = http
    }

    /** Отказ записи настроек: папка настроек только для чтения — commit() вернёт false, память и диск разойдутся */
    private fun breakPrefsDisk() {
        assertTrue("файл настроек на диске", File(prefsDir, "moneta.xml").exists())
        assertTrue(prefsDir.setWritable(false))
        // проверка самой имитации: если запись всё же прошла (например, под root), тест падает, а не пропускается —
        // зелёный прогон значит, что отказ записи действительно случился
        assertFalse("отказ записи не сымитирован", ctx.getSharedPreferences("probe", 0).edit().putString("x", "y").commit())
    }

    /** Снимок файла настроек на диске в этот момент (как если бы процесс сейчас завершился) */
    private fun snapshotDisk(): File = File(prefsDir, "moneta.xml").copyTo(File(ctx.cacheDir, "snap-${System.nanoTime()}.xml"))

    /** «Перезапуск»: новый объект настроек, прочитанный с диска из снимка (без кеша памяти процесса) */
    private fun prefsAfterRestart(name: String, snap: File = File(prefsDir, "moneta.xml")): Prefs {
        snap.copyTo(File(prefsDir, "$name.xml"), overwrite = true)
        return Prefs(ctx.getSharedPreferences(name, 0))
    }

    private fun diskText(name: String) = File(prefsDir, "$name.xml").readText()

    private suspend fun setup() {
        usd = AccountEntity(name = "Card USD", currency = "USD"); dao.upsertAccount(usd)
        kzt = AccountEntity(name = "Card KZT", currency = "KZT"); dao.upsertAccount(kzt)
        rub = AccountEntity(name = "Card RUB", currency = "RUB"); dao.upsertAccount(rub)
        food = CategoryEntity(name = "Продукты", type = OpType.EXPENSE, icon = "cart", color = 0); dao.upsertCategory(food)
        // «на день есть хоть какие-то курсы» — значит, скачивать нечего; нужного курса при этом может не быть
        dao.upsertRates(listOf(RateEntity(Rates.day(day0), "EUR", 0.9), RateEntity(Rates.day(day1), "EUR", 0.9), RateEntity(today, "EUR", 0.9)))
    }

    private fun op(amount: Double, currency: String, amountBase: Double, date: Long, acc: AccountEntity, rate: Double = 1.0,
                   manual: Boolean = false) = OperationEntity(
        type = OpType.EXPENSE, amount = amount, currency = currency, amountBase = amountBase, rate = rate, rateManual = manual,
        accountId = acc.id, categoryId = food.id, date = date, updatedAt = 1_000L
    )

    /**
     * Что делает экран «Ещё → Основная валюта» по нажатию «Пересчитать».
     * До исправления (main на 17.12.2026) экран после пересчёта сам ставил новую валюту при любом исходе;
     * теперь валюту ставит BaseCurrency.change — и только если пересчёт прошёл целиком.
     * Сети в тестах нет: network = false (курсы лежат в базе заранее).
     */
    private suspend fun switchBase(old: String, new: String): BaseCurrency.Outcome =
        BaseCurrency.change(dao, old, new, network = false) { _, _ -> }

    private fun assertConsistent(o: OperationEntity) {
        if (o.amount != 0.0) assertEquals("amountBase = amount × rate", o.amountBase, o.amount * o.rate, 1e-6)
    }

    // ---------- нет курса ----------

    /** Пример из задачи: основная USD, операция 100 USD, курса KZT нет. Нельзя записать «100» как тенге */
    @Test fun noRate_changeCancelled_baseAndOperationsUnchanged() = runBlocking {
        setup()
        val o = op(100.0, "USD", 100.0, day1, usd); dao.upsertOperation(o)
        val r = switchBase("USD", "KZT")
        assertEquals("основная валюта не меняется", "USD", prefs.baseCurrency)
        assertEquals("операция не тронута", o, dao.operationById(o.id))
        assertTrue(r is BaseCurrency.Outcome.Blocked)
        assertEquals(listOf(Rates.day(day1)), (r as BaseCurrency.Outcome.Blocked).missingDays)
        assertTrue("понятное сообщение", BaseCurrency.message(r, "KZT").contains("Смена отменена"))
        assertEquals("отметки незавершённой смены нет", "", prefs.baseChange)
    }

    /** Частичный кеш: на один день курс есть, на другой нет — ничего не пересчитывается частично */
    @Test fun partialRates_noPartialRecalculation() = runBlocking {
        setup()
        dao.upsertRates(listOf(RateEntity(Rates.day(day1), "KZT", 500.0)))
        val a = op(100.0, "USD", 100.0, day1, usd); dao.upsertOperation(a)
        val b = op(50.0, "USD", 50.0, day0, usd); dao.upsertOperation(b)
        switchBase("USD", "KZT")
        assertEquals("USD", prefs.baseCurrency)
        assertEquals(a, dao.operationById(a.id))
        assertEquals(b, dao.operationById(b.id))
    }

    /** Исторический курс не подменяется будущим: курс есть только после дня операции */
    @Test fun onlyLaterRate_notUsedForEarlierOperation() = runBlocking {
        setup()
        dao.upsertRates(listOf(RateEntity(Rates.day(day1), "KZT", 500.0)))
        val b = op(50.0, "USD", 50.0, day0, usd); dao.upsertOperation(b)
        switchBase("USD", "KZT")
        assertEquals("USD", prefs.baseCurrency)
        assertEquals("курс 10 марта не применяется к 9 марта", 50.0, dao.operationById(b.id)!!.amountBase, 0.0)
    }

    // ---------- курс есть ----------

    /** Возврат (отрицательная сумма) пересчитывается с тем же курсом, что и покупка; amountBase = amount × rate */
    @Test fun negativeRefund_rateConsistentWithAmountBase() = runBlocking {
        setup()
        dao.upsertRates(listOf(RateEntity(Rates.day(day1), "KZT", 500.0)))
        val buy = op(100.0, "USD", 100.0, day1, usd); dao.upsertOperation(buy)
        val refund = op(-40.0, "USD", -40.0, day1, usd); dao.upsertOperation(refund)
        switchBase("USD", "KZT")
        assertEquals("KZT", prefs.baseCurrency)
        val b = dao.operationById(buy.id)!!; val r = dao.operationById(refund.id)!!
        assertEquals(50_000.0, b.amountBase, 1e-6); assertEquals(500.0, b.rate, 1e-9)
        assertEquals(-20_000.0, r.amountBase, 1e-6)
        assertEquals("курс возврата — как у покупки, не 1.0", 500.0, r.rate, 1e-9)
        assertEquals(-40.0, r.amount, 0.0); assertEquals("USD", r.currency)
        assertConsistent(b); assertConsistent(r)
    }

    /** Ручной курс сохраняется: старая сумма в основной × курс старая→новая; связи и исходные данные не меняются */
    @Test fun manualRate_keptAndLinksPreserved() = runBlocking {
        setup()
        // рыночный RUB (90 за USD) есть, но у операции свой курс 0,0125 — по нему и должна остаться
        dao.upsertRates(listOf(RateEntity(Rates.day(day1), "KZT", 500.0), RateEntity(Rates.day(day1), "RUB", 90.0)))
        val o = op(1_000.0, "RUB", 12.5, day1, rub, rate = 0.0125, manual = true)
            .copy(receiptId = "rc-1", importKey = "imp-1", tripId = "trip-1", comment = "Магазин", tags = "еда")
        dao.upsertOperation(o)
        switchBase("USD", "KZT")
        val n = dao.operationById(o.id)!!
        assertEquals(6_250.0, n.amountBase, 1e-6)
        assertEquals(6.25, n.rate, 1e-9)
        assertTrue(n.rateManual)
        assertEquals(o.copy(amountBase = n.amountBase, rate = n.rate, updatedAt = n.updatedAt), n)
        assertConsistent(n)
    }

    /** Операции уже в новой валюте курса не требуют: сумма в основной = сумма операции */
    @Test fun operationsInNewCurrency_needNoRate() = runBlocking {
        setup()
        val o = op(5_000.0, "KZT", 10.0, day1, kzt, rate = 0.002); dao.upsertOperation(o)
        switchBase("USD", "KZT")
        assertEquals("KZT", prefs.baseCurrency)
        val n = dao.operationById(o.id)!!
        assertEquals(5_000.0, n.amountBase, 0.0); assertEquals(1.0, n.rate, 0.0)
    }

    /** Нулевая операция: сумма в основной 0, курс 1.0 — как и раньше */
    @Test fun zeroOperation_semanticsUnchanged() = runBlocking {
        setup()
        dao.upsertRates(listOf(RateEntity(Rates.day(day1), "KZT", 500.0)))
        val o = op(0.0, "USD", 0.0, day1, usd); dao.upsertOperation(o)
        switchBase("USD", "KZT")
        val n = dao.operationById(o.id)!!
        assertEquals(0.0, n.amountBase, 0.0); assertEquals(1.0, n.rate, 0.0)
    }

    /** Удалённые записи не трогаются (их восстанавливает «вернуть счёт» по времени изменения) */
    @Test fun deletedOperations_untouched() = runBlocking {
        setup()
        dao.upsertRates(listOf(RateEntity(Rates.day(day1), "KZT", 500.0)))
        val d = op(70.0, "USD", 70.0, day1, usd).copy(deleted = true); dao.upsertOperation(d)
        val live = op(10.0, "USD", 10.0, day1, usd); dao.upsertOperation(live)
        switchBase("USD", "KZT")
        assertEquals(d, dao.operationById(d.id))
        assertEquals(5_000.0, dao.operationById(live.id)!!.amountBase, 1e-6)
    }

    // ---------- повтор ----------

    /** Повторное нажатие (или повтор после перезапуска) с той же старой валютой не пересчитывает второй раз */
    @Test fun repeatedChange_doesNotConvertTwice() = runBlocking {
        setup()
        dao.upsertRates(listOf(RateEntity(Rates.day(day1), "KZT", 500.0)))
        val o = op(100.0, "USD", 100.0, day1, usd); dao.upsertOperation(o)
        switchBase("USD", "KZT")
        assertEquals(50_000.0, dao.operationById(o.id)!!.amountBase, 1e-6)
        switchBase("USD", "KZT")
        assertEquals("второй раз не умножается", 50_000.0, dao.operationById(o.id)!!.amountBase, 1e-6)
        assertEquals("KZT", prefs.baseCurrency)
    }

    // ---------- после исправления: приближённый курс, сбой, перезапуск, синхронизация ----------

    /** Курс с ближайшего предыдущего дня допустим, но отмечается в итоге (не путается с курсом на сам день) */
    @Test fun earlierDayRate_usedAndReported() = runBlocking {
        setup()
        dao.upsertRates(listOf(RateEntity(Rates.day(day0), "KZT", 480.0)))
        val o = op(10.0, "USD", 10.0, day1, usd); dao.upsertOperation(o)
        val r = switchBase("USD", "KZT") as BaseCurrency.Outcome.Done
        assertEquals(4_800.0, dao.operationById(o.id)!!.amountBase, 1e-6)
        assertEquals(listOf(Rates.day(day1)), r.earlierDays)
        assertTrue(BaseCurrency.message(r, "KZT").contains("ближайшего предыдущего дня"))
    }

    /** Курс двухмесячной давности — не «курс предыдущего дня»: смена отменяется, а не считает молча по старому */
    @Test fun staleRate_changeCancelled() = runBlocking {
        setup()
        dao.upsertRates(listOf(RateEntity(Rates.day(noon(2026, 1, 9)), "KZT", 400.0)))
        val o = op(10.0, "USD", 10.0, day1, usd); dao.upsertOperation(o)
        assertTrue(switchBase("USD", "KZT") is BaseCurrency.Outcome.Blocked)
        assertEquals("USD", prefs.baseCurrency); assertEquals(o, dao.operationById(o.id))
        // граница: 7 дней ещё годится, 8 — нет
        dao.upsertRates(listOf(RateEntity(Rates.day(noon(2026, 3, 2)), "KZT", 470.0)))
        assertEquals(null, BaseCurrency.resolve(dao, Rates.day(day1), "USD", "KZT"))
        assertEquals(470.0, BaseCurrency.resolve(dao, Rates.day(day0), "USD", "KZT")!!.factor, 1e-9)
    }

    /** На день есть курсы других валют, а нужной нет — она докачивается, и курс берётся точный */
    @Test fun missingPair_isDownloaded() = runBlocking {
        setup()
        val asked = java.util.concurrent.CopyOnWriteArrayList<String>()   // приложение при запуске само качает сегодняшний курс — его не считаем
        Rates.http = { u -> asked += u; """{"usd":{"kzt":505.0,"eur":0.9}}""" }
        val o = op(10.0, "USD", 10.0, day1, usd); dao.upsertOperation(o)
        val r = BaseCurrency.change(dao, "USD", "KZT") as BaseCurrency.Outcome.Done
        assertEquals(1, asked.count { it.contains(Rates.day(day1)) }); assertTrue(r.earlierDays.isEmpty())
        assertEquals(5_050.0, dao.operationById(o.id)!!.amountBase, 1e-6)
    }

    /** Нет интернета и нет курсов за много дней: отмена после первого же дня, без сотен попыток по 8 секунд */
    @Test fun offline_stopsAtFirstMissingDay() = runBlocking {
        setup()
        val calls = java.util.concurrent.atomic.AtomicInteger()
        Rates.http = { u -> if ("2026-02" in u) calls.incrementAndGet(); throw java.io.IOException("нет сети") }
        for (i in 1..20) dao.upsertOperation(op(10.0, "USD", 10.0, noon(2026, 2, i), usd))
        assertTrue(BaseCurrency.change(dao, "USD", "KZT") is BaseCurrency.Outcome.Blocked)
        assertTrue("попыток: $calls", calls.get() in 1..2)
    }

    /** Уведомление банка во время смены ждёт и считается уже в новой валюте */
    @Test fun notificationWaits_andUsesNewBase() = runBlocking {
        var seen = ""
        val hold = CompletableDeferred<Unit>(); val started = CompletableDeferred<Unit>()
        val change = async(kotlinx.coroutines.Dispatchers.Default) {
            com.kurmashev.moneta.push.PushProcessor.paused { started.complete(Unit); hold.await(); prefs.baseCurrency = "KZT" }
        }
        started.await()
        val push = async(kotlinx.coroutines.Dispatchers.Default) {
            com.kurmashev.moneta.push.PushProcessor.handle(dao, { prefs.baseCurrency.also { seen = it } }, "com.test", "Тест", "Привет", "не финансовое", day1)
        }
        delay(200); assertEquals("пока идёт смена — ждёт", "", seen)
        hold.complete(Unit); change.await(); push.await()
        assertEquals("KZT", seen)
    }

    /** Сбой внутри транзакции: ни одна операция не изменена, валюта прежняя, отметки нет */
    @Test fun failureInsideTransaction_rollsBackEverything() = runBlocking {
        setup()
        dao.upsertRates(listOf(RateEntity(Rates.day(day1), "KZT", 500.0)))
        val a = op(100.0, "USD", 100.0, day1, usd); dao.upsertOperation(a)
        val b = op(-5.0, "USD", -5.0, day1, usd); dao.upsertOperation(b)
        val failed = runCatching {
            GoogleSync.exclusive { BaseCurrency.apply(dao, prefs, "USD", "KZT") { throw IllegalStateException("сбой") } }
        }
        assertTrue(failed.isFailure)
        assertEquals(a, dao.operationById(a.id)); assertEquals(b, dao.operationById(b.id))
        assertEquals("USD", prefs.baseCurrency)
        assertEquals("", prefs.baseChange)
    }

    /** Приложение закрылось после записи операций, но до записи валюты: при запуске смена доводится */
    @Test fun restartAfterCommit_finishesChange() = runBlocking {
        setup()
        val stamp = 5_000L
        val o = op(100.0, "USD", 100.0, day1, usd)
        dao.upsertOperation(o.copy(amountBase = 50_000.0, rate = 500.0, updatedAt = stamp))   // транзакция записалась
        assertTrue(prefs.startBaseChange("USD>KZT>$stamp>1"))
        BaseCurrency.recover(dao, prefs)
        assertEquals("KZT", prefs.baseCurrency)
        assertEquals("", prefs.baseChange)
        // и повторное нажатие уже ничего не умножает
        assertTrue(switchBase("USD", "KZT") is BaseCurrency.Outcome.Blocked)
        assertEquals(50_000.0, dao.operationById(o.id)!!.amountBase, 1e-6)
    }

    /** Приложение закрылось до конца транзакции: операции прежние — отметка снимается, валюта прежняя */
    @Test fun restartBeforeCommit_cancelsChange() = runBlocking {
        setup()
        val o = op(100.0, "USD", 100.0, day1, usd); dao.upsertOperation(o)
        assertTrue(prefs.startBaseChange("USD>KZT>5000>1"))
        BaseCurrency.recover(dao, prefs)
        assertEquals("USD", prefs.baseCurrency)
        assertEquals("", prefs.baseChange)
        assertEquals(o, dao.operationById(o.id))
    }

    /** Пока синхронизация (таблица, копии) держит замок, смена ждёт и не меняет базу посередине */
    @Test fun changeWaitsForSync() = runBlocking {
        setup()
        dao.upsertRates(listOf(RateEntity(Rates.day(day1), "KZT", 500.0)))
        val o = op(100.0, "USD", 100.0, day1, usd); dao.upsertOperation(o)
        val inSync = CompletableDeferred<Unit>(); val release = CompletableDeferred<Unit>()
        val sync = async { GoogleSync.exclusive { inSync.complete(Unit); release.await() } }
        inSync.await()
        val change = async { switchBase("USD", "KZT") }
        delay(300)
        assertFalse("пересчёт ждёт синхронизацию", change.isCompleted)
        assertEquals(o, dao.operationById(o.id))
        assertEquals("USD", prefs.baseCurrency)
        release.complete(Unit); sync.await()
        assertTrue(change.await() is BaseCurrency.Outcome.Done)
        assertEquals("KZT", prefs.baseCurrency)
        assertEquals(50_000.0, dao.operationById(o.id)!!.amountBase, 1e-6)
    }

    // ---------- отказ записи настроек (проверка STAB-CUR-001, 19.12.2026) ----------

    /** Отметка не легла на диск → операции в Room не пишутся, валюта прежняя — и в памяти, и на диске */
    @Test fun prefsWriteFails_beforeRoomCommit_nothingChanged() = runBlocking {
        setup()
        dao.upsertRates(listOf(RateEntity(Rates.day(day1), "KZT", 500.0)))
        val o = op(100.0, "USD", 100.0, day1, usd); dao.upsertOperation(o)
        assertTrue(prefs.finishBaseChange("USD"))          // на диске: USD, отметки нет
        breakPrefsDisk()
        val r = switchBase("USD", "KZT")
        assertTrue(r is BaseCurrency.Outcome.Blocked)
        assertTrue(BaseCurrency.message(r, "KZT").contains("не изменены"))
        assertEquals("операция в Room не тронута", o, dao.operationById(o.id))
        assertEquals("USD", prefs.baseCurrency); assertEquals("", prefs.baseChange)
        assertEquals(null, BaseCurrency.unconfirmed)
        assertEquals(null, BaseCurrency.syncBlockReason(prefs))
        val snap = snapshotDisk()
        prefsDir.setWritable(true)
        val disk = prefsAfterRestart("restart1", snap)
        assertEquals("на диске прежняя валюта", "USD", disk.baseCurrency)
        assertEquals("на диске нет отметки", "", disk.baseChange)
        BaseCurrency.recover(dao, disk)
        assertEquals("USD", disk.baseCurrency); assertEquals(o, dao.operationById(o.id))
    }

    /**
     * Room записал пересчёт, а новую валюту диск не подтвердил → не «готово» и не «не изменено»; синхронизация стоит;
     * после перезапуска (настройки с диска) смена доводится без повторного пересчёта
     */
    @Test fun prefsWriteFails_afterRoomCommit_recoveredAfterRestart() = runBlocking {
        setup()
        dao.upsertRates(listOf(RateEntity(Rates.day(day1), "KZT", 500.0)))
        val o = op(100.0, "USD", 100.0, day1, usd); dao.upsertOperation(o)
        assertTrue(prefs.finishBaseChange("USD"))
        // отказ диска — внутри транзакции, после того как отметка уже записана
        val r = GoogleSync.exclusive { BaseCurrency.apply(dao, prefs, "USD", "KZT") { breakPrefsDisk() } }
        val snap = snapshotDisk()                            // процесс «завершился» здесь
        assertTrue("не Done", r is BaseCurrency.Outcome.Unconfirmed)
        val msg = BaseCurrency.message(r, "KZT")
        assertFalse("не «не изменены»", msg.contains("не изменены"))
        assertEquals("пересчёт в Room записан", 50_000.0, dao.operationById(o.id)!!.amountBase, 1e-6)
        assertEquals("KZT", BaseCurrency.unconfirmed)
        assertTrue("синхронизация и копии стоят", BaseCurrency.syncBlockReason(prefs) != null)
        // повтор смены не пересчитывает второй раз
        assertTrue(switchBase("USD", "KZT") is BaseCurrency.Outcome.Blocked)
        assertTrue(switchBase("KZT", "USD") is BaseCurrency.Outcome.Blocked)
        assertEquals(50_000.0, dao.operationById(o.id)!!.amountBase, 1e-6)

        // «перезапуск»: память процесса потеряна, настройки — как на диске
        prefsDir.setWritable(true)
        BaseCurrency.unconfirmed = null
        val disk = prefsAfterRestart("restart2", snap)
        assertEquals("на диске ещё старая валюта", "USD", disk.baseCurrency)
        assertTrue("на диске отметка незавершённой смены", disk.baseChange.startsWith("USD>KZT>"))
        assertTrue(BaseCurrency.syncBlockReason(disk) != null)
        BaseCurrency.recover(dao, disk)
        assertEquals("KZT", disk.baseCurrency)
        assertEquals("", disk.baseChange)
        assertEquals(null, BaseCurrency.syncBlockReason(disk))
        assertTrue("новая валюта на диске", diskText("restart2").contains("<string name=\"base\">KZT</string>"))
        assertFalse("отметка снята на диске", diskText("restart2").contains("baseChange\""))
        assertEquals("без повторного пересчёта", 50_000.0, dao.operationById(o.id)!!.amountBase, 1e-6)
        BaseCurrency.recover(dao, disk)
        assertEquals(50_000.0, dao.operationById(o.id)!!.amountBase, 1e-6)
    }

    /** Тот же отказ, но приложение не перезапускалось: при следующей попытке (синхронизации) запись повторяется */
    @Test fun prefsWriteFails_afterRoomCommit_repairedInSameRun() = runBlocking {
        setup()
        dao.upsertRates(listOf(RateEntity(Rates.day(day1), "KZT", 500.0)))
        val o = op(100.0, "USD", 100.0, day1, usd); dao.upsertOperation(o)
        assertTrue(prefs.finishBaseChange("USD"))
        GoogleSync.exclusive { BaseCurrency.apply(dao, prefs, "USD", "KZT") { breakPrefsDisk() } }
        BaseCurrency.recover(dao, prefs)                    // диск всё ещё не пишет
        assertEquals("KZT", BaseCurrency.unconfirmed)
        prefsDir.setWritable(true)
        BaseCurrency.recover(dao, prefs)                    // как в начале синхронизации
        assertEquals(null, BaseCurrency.unconfirmed)
        assertEquals(null, BaseCurrency.syncBlockReason(prefs))
        val disk = prefsAfterRestart("restart3")
        assertEquals("KZT", disk.baseCurrency); assertEquals("", disk.baseChange)
        assertEquals(50_000.0, dao.operationById(o.id)!!.amountBase, 1e-6)
    }

    /**
     * Повторная проверка 19.12.2026 (df7dc63e): пустая база → USD меняется на KZT → финальная запись настроек не
     * подтверждена → владелец сохраняет первую операцию обычным путём экрана ввода → процесс завершается до повторной
     * записи. После перезапуска (настройки — с диска) операция и основная валюта должны быть согласованы.
     */
    @Test fun emptyBase_prefsWriteFails_thenFirstOperation_consistentAfterRestart() = runBlocking {
        setup()                                              // счета есть, операций нет
        val day = System.currentTimeMillis()
        dao.upsertRates(listOf(RateEntity(Rates.day(day), "KZT", 500.0)))
        assertTrue(dao.operationsOnce().isEmpty())
        assertTrue(prefs.finishBaseChange("USD"))
        val r = GoogleSync.exclusive { BaseCurrency.apply(dao, prefs, "USD", "KZT") { breakPrefsDisk() } }
        assertTrue("не Done", r is BaseCurrency.Outcome.Unconfirmed)
        assertEquals("в памяти — новая валюта", "KZT", prefs.baseCurrency)

        // Первая операция — шаги экрана «Добавить» (AddScreen.save): валюта из памяти, курс счёта к ней,
        // сумма в основной = round(amount × rate × 100) / 100, затем TagsToSubs.place и upsertOperation
        val base = prefs.baseCurrency
        val accCur = usd.currency
        val rate = if (accCur != base) Rates.rate(dao, day, accCur, base, network = false)!! else 1.0
        val amount = 20.0
        val draft = OperationEntity(type = OpType.EXPENSE, amount = amount, currency = accCur,
            amountBase = Math.round(amount * rate * 100) / 100.0, rate = rate, accountId = usd.id, categoryId = food.id,
            date = day, rateManual = false, updatedAt = System.currentTimeMillis())
        val saved = TagsToSubs.place(dao, draft).also { dao.upsertOperation(it) }
        assertEquals("сумма в основной посчитана в KZT", 10_000.0, saved.amountBase, 1e-6)
        val snap = snapshotDisk()                            // процесс завершился до повторной записи настроек

        // перезапуск: память процесса потеряна, настройки — с диска
        prefsDir.setWritable(true)
        BaseCurrency.unconfirmed = null
        val disk = prefsAfterRestart("restart4", snap)
        assertTrue("на диске — отметка смены и при пустой базе", disk.baseChange.startsWith("USD>KZT>"))
        BaseCurrency.recoverAtStart({ dao }, disk)
        assertEquals("основная валюта после перезапуска", "KZT", disk.baseCurrency)
        assertEquals("", disk.baseChange)
        assertTrue(diskText("restart4").contains("<string name=\"base\">KZT</string>"))
        val o = dao.operationById(saved.id)!!
        assertEquals("операция не пересчитывалась", saved, o)
        // согласованность: сумма в основной = сумма × курс валюты операции к основной валюте на диске
        assertEquals(o.amount * Rates.rate(dao, o.date, o.currency, disk.baseCurrency, network = false)!!, o.amountBase, 1e-6)
        assertConsistent(o)
    }
}
