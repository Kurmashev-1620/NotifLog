package com.kurmashev.moneta

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.receipt.Merchants
import com.kurmashev.moneta.receipt.ReceiptAi
import com.kurmashev.moneta.receipt.ReceiptDup
import com.kurmashev.moneta.receipt.ReceiptItem
import com.kurmashev.moneta.ui.HomeSummary
import com.kurmashev.moneta.ui.SeenSizes
import com.kurmashev.moneta.ui.photoSample
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.Random
import java.util.TimeZone

/** PERF-002: расчёты ушли в фон и ускорены — результаты обязаны совпадать с прежними. Данные вымышленные */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SmoothPerfTest {
    private val tz0 = TimeZone.getDefault()
    @After fun tearDown() { TimeZone.setDefault(tz0) }

    private fun at(y: Int, m0: Int, d: Int, h: Int = 12) = Calendar.getInstance().apply { clear(); set(y, m0, d, h, 30) }.timeInMillis

    // ---------------- Дубликаты чеков ----------------

    /** Прежний поиск: каждый чек с каждым */
    private fun pairsOld(all: List<ReceiptEntity>, isDifferent: (ReceiptEntity, ReceiptEntity) -> Boolean): List<ReceiptDup.Pair2> {
        val live = all.filter { !it.deleted && it.status != ReceiptStatus.REJECTED && it.status != ReceiptStatus.HOLD && it.status !in ReceiptStatus.ACTIVE }
        val seen = HashSet<String>()
        val out = ArrayList<ReceiptDup.Pair2>()
        for (r in live) for (m in ReceiptDup.check(r, live)) {
            val p = ReceiptDup.Pair2(r, m.other, m.level, m.reasons)
            if (!seen.add(p.key)) continue
            if (isDifferent(r, m.other)) continue
            out += p
        }
        return out.sortedWith(compareBy<ReceiptDup.Pair2> { it.level.ordinal }.thenByDescending { maxOf(it.a.date, it.b.date) })
    }

    private fun receipt(id: String, store: String, date: Long, total: Double, cur: String = "KZT", sum: String = "",
                        status: String = ReceiptStatus.CONFIRMED, item: String = "Молоко", number: String = "") =
        ReceiptEntity(id = id, date = date, store = store, total = total, currency = cur, accountId = "a", imagePath = "", checksum = sum, status = status,
            itemsJson = ReceiptAi.itemsToJson(listOf(ReceiptItem(item, 1.0, total, total, "Еда"))),
            resultJson = if (number.isEmpty()) "" else """{"number":"$number","time":"12:30"}""")

    @Test fun duplicates_samePhotoOnOtherDay_isFound() {
        val a = receipt("a", "Магнум", at(2026, 10, 1), 500.0, sum = "s1")
        val b = receipt("b", "Small", at(2026, 11, 20), 900.0, "USD", sum = "s1")      // всё другое, кроме фото
        val p = ReceiptDup.pairs(listOf(a, b)) { _, _ -> false }
        assertEquals(1, p.size); assertEquals(ReceiptDup.Level.LIKELY, p.single().level)
    }

    @Test fun duplicates_noStoreName_neverMatchByEmptyName() {
        val a = receipt("a", "", at(2026, 10, 1), 500.0); val b = receipt("b", "ТОО", at(2026, 10, 1), 500.0)
        assertEquals("", Merchants.norm(b.store))
        assertTrue(ReceiptDup.pairs(listOf(a, b)) { _, _ -> false }.isEmpty())
    }

    @Test fun duplicates_sameAsFullSearch_onRandomReceipts() {
        val stores = listOf("Магнум", "ТОО «Магнум»", "MAGNUM", "Small", "7-Eleven", "7 Eleven Ltd.", "", "ООО", "Ёлка", "елка")
        val statuses = listOf(ReceiptStatus.CONFIRMED, ReceiptStatus.CONFIRMED, ReceiptStatus.READY, ReceiptStatus.REJECTED, ReceiptStatus.HOLD, ReceiptStatus.QUEUED)
        var found = 0
        for (seed in 1L..20L) {
            val rnd = Random(seed)
            val all = List(70) { k ->
                receipt("r$k", stores[rnd.nextInt(stores.size)], at(2026, 11, 1 + rnd.nextInt(4), rnd.nextInt(24)), 100.0 * (1 + rnd.nextInt(3)),
                    if (rnd.nextInt(4) == 0) "THB" else "KZT", if (rnd.nextInt(3) == 0) "s${rnd.nextInt(8)}" else "",
                    statuses[rnd.nextInt(statuses.size)], if (rnd.nextBoolean()) "Молоко" else "Хлеб", if (rnd.nextInt(3) == 0) "${rnd.nextInt(2)}" else "")
                    .copy(deleted = rnd.nextInt(12) == 0)
            }
            val diff = { a: ReceiptEntity, b: ReceiptEntity -> (a.id.hashCode() + b.id.hashCode()) % 7 == 0 }
            val new = ReceiptDup.pairs(all, diff)
            assertEquals("те же пары, причины и порядок (seed $seed)", pairsOld(all, diff), new)
            found += new.size
        }
        assertTrue("проверка не пустая", found > 100)
    }

    // ---------------- Начало дня ----------------

    private fun startOfDayOld(ms: Long): Long = Calendar.getInstance().apply {
        timeInMillis = ms
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    @Test fun startOfDay_sameAsBefore_inEveryZone_evenAfterZoneChange() {
        val rnd = Random(5)
        val from = at(2019, 0, 1); val span = 9L * 365 * 86_400_000
        // Сан-Паулу и Бейрут переводили часы в полночь: начала дня 00:00 там иногда не бывает
        repeat(3) {
            for (z in listOf("Asia/Almaty", "Asia/Dhaka", "Asia/Bangkok", "America/New_York", "America/Sao_Paulo", "Asia/Beirut", "Europe/Berlin", "UTC")) {
                TimeZone.setDefault(TimeZone.getTimeZone(z))
                repeat(400) {
                    val t = from + (rnd.nextDouble() * span).toLong()
                    assertEquals("$z $t", startOfDayOld(t), startOfDay(t))
                }
            }
        }
    }

    // ---------------- Лента «Операции» ----------------

    private val cats = listOf(
        CategoryEntity("food", "Еда", OpType.EXPENSE, "restaurant", 0), CategoryEntity("cafe", "Кафе", OpType.EXPENSE, "restaurant", 0, parentId = "food"),
        CategoryEntity("sal", "Зарплата", OpType.INCOME, "work", 0))
    private val accounts = listOf(AccountEntity(id = "a", name = "Kaspi", currency = "KZT"), AccountEntity(id = "b", name = "Наличные", currency = "THB"))
    private val ops: List<OperationEntity> by lazy {
        val rnd = Random(11)
        List(600) { k ->
            val inc = rnd.nextInt(8) == 0
            OperationEntity(id = "o$k", type = if (inc) OpType.INCOME else OpType.EXPENSE, amount = 50.0 * (1 + rnd.nextInt(60)), currency = "KZT",
                amountBase = 50.0 * (1 + rnd.nextInt(60)), accountId = if (rnd.nextBoolean()) "a" else "b",
                categoryId = if (inc) "sal" else if (rnd.nextBoolean()) "food" else "cafe", date = at(2026, 10, 1) + rnd.nextInt(60 * 24) * 3_600_000L,
                comment = listOf("", "Обед", "такси")[rnd.nextInt(3)], tags = if (rnd.nextInt(5) == 0) "#Проезд" else "",
                source = if (rnd.nextInt(3) == 0) Source.PUSH else Source.MANUAL, receiptId = if (rnd.nextInt(6) == 0) "r" else null,
                tripId = if (rnd.nextInt(4) == 0) "t" else null)
        }.sortedByDescending { it.date }
    }
    private val transfers: List<TransferEntity> by lazy {
        List(40) { TransferEntity(id = "t$it", fromAccountId = if (it % 2 == 0) "a" else "x", toAccountId = "b", fromAmount = 100.0 * it, toAmount = 10.0,
            date = at(2026, 10, 1) + it * 30L * 3_600_000, comment = if (it % 3 == 0) "Обед" else "") }.sortedByDescending { it.date }
    }

    /** Прежний отбор экрана «Операции» */
    private fun feedOld(q: OpsQuery): List<Pair<Long, List<Any>>> {
        val catMap = cats.associateBy { it.id }; val accMap = accounts.associateBy { it.id }; val root = rootMap(cats)
        val num = q.text.replace(" ", "").replace(',', '.').toDoubleOrNull()
        val o = ops.filter { o ->
            (q.type == "all" || q.type == o.type) && (q.trip == null || (if (q.trip == "none") o.tripId == null else o.tripId == q.trip)) &&
                (q.account == null || o.accountId == q.account) && (q.category == null || o.categoryId == q.category || root[o.categoryId] == q.category) &&
                (q.source == null || o.source == q.source) && (!q.receipt || o.receiptId != null) &&
                (q.text.isEmpty() || o.comment.lowercase().contains(q.text) || o.tags.lowercase().contains(q.text) ||
                    catMap[o.categoryId]?.name?.lowercase()?.contains(q.text) == true || catMap[root[o.categoryId]]?.name?.lowercase()?.contains(q.text) == true ||
                    accMap[o.accountId]?.name?.lowercase()?.contains(q.text) == true ||
                    (num != null && (kotlin.math.abs(o.amount - num) < 0.01 || money(o.amount).replace(" ", "").startsWith(q.text.replace(" ", "")))))
        }
        val t = if ((q.type != "all" && q.type != "transfer") || q.category != null || q.source != null || q.receipt || q.trip != null) emptyList()
        else transfers.filter { t ->
            (q.account == null || t.fromAccountId == q.account || t.toAccountId == q.account) &&
                (q.text.isEmpty() || t.comment.lowercase().contains(q.text) || accMap[t.fromAccountId]?.name?.lowercase()?.contains(q.text) == true ||
                    accMap[t.toAccountId]?.name?.lowercase()?.contains(q.text) == true || (num != null && kotlin.math.abs(t.fromAmount - num) < 0.01))
        }
        return ((if (q.type == "transfer") emptyList() else o).map { startOfDayOld(it.date) to (it as Any) } + t.map { startOfDayOld(it.date) to (it as Any) })
            .groupBy({ it.first }, { it.second }).toSortedMap(compareByDescending { it })
            .map { (d, v) -> d to v.sortedByDescending { if (it is OperationEntity) it.date else (it as TransferEntity).date } }
    }

    @Test fun feed_sameAsBefore_forAllFilters() {
        val input = OpsFeed.Input(ops, transfers, cats, accounts)
        val queries = listOf(OpsQuery(), OpsQuery("обед"), OpsQuery("еда"), OpsQuery("наличные"), OpsQuery("1 500"), OpsQuery("15"), OpsQuery("нет такого"),
            OpsQuery(type = OpType.EXPENSE), OpsQuery(type = OpType.INCOME), OpsQuery(type = "transfer"), OpsQuery("обед", type = "transfer"),
            OpsQuery(account = "a"), OpsQuery(category = "food"), OpsQuery(category = "cafe"), OpsQuery(source = Source.PUSH), OpsQuery(receipt = true),
            OpsQuery(trip = "none"), OpsQuery(trip = "t"), OpsQuery("проезд", account = "b", trip = "t"))
        queries.forEach { q ->
            val r = OpsFeed.build(q, input)
            assertEquals("$q", feedOld(q), r.days.map { it.start to it.rows })
            val flat = r.days.flatMap { it.rows }.filterIsInstance<OperationEntity>()
            assertEquals("$q", flat.map { it.id }.toSet(), r.ops.map { it.id }.toSet())
            assertEquals(flat.filter { it.type == OpType.EXPENSE }.sumOf { it.amountBase }, r.expense, 0.001)
            assertEquals(r.days.sumOf { it.income }, r.income, 0.001)
        }
        assertTrue(OpsFeed.build(OpsQuery(), input).days.size > 30)
    }

    @Test fun feed_cache_onlyForSameQueryAndSameData() {
        val input = OpsFeed.Input(ops, transfers, cats, accounts)
        val r = OpsFeed.build(OpsQuery("обед"), input)
        assertSame(r, OpsFeed.cached(OpsQuery("обед"), OpsFeed.Input(ops, transfers, cats, accounts)))
        assertNull(OpsFeed.cached(OpsQuery("такси"), input))
        assertNull(OpsFeed.cached(OpsQuery("обед"), OpsFeed.Input(ops.toList(), transfers, cats, accounts)))
        assertFalse(OpsQuery().filtered); assertTrue(OpsQuery(receipt = true).filtered)
    }

    // ---------------- Главная ----------------

    @Test fun homeSummary_rootsSubcategoriesAndShares() {
        fun op(id: String, cat: String, base: Double, cur: String = "KZT", amount: Double = base) =
            OperationEntity(id = id, type = OpType.EXPENSE, amount = amount, currency = cur, amountBase = base, accountId = "a", categoryId = cat, date = 1)
        val list = listOf(op("1", "food", 100.0), op("2", "cafe", 300.0), op("3", "cafe", 600.0, "THB", 40.0),
            op("4", "sal", 999.0).copy(type = OpType.INCOME))
        val s = HomeSummary.of(list, cats, OpType.EXPENSE, null, "KZT")
        assertEquals(listOf("KZT", "THB"), s.present); assertNull(s.filter)
        assertEquals(1000.0, s.periodSum, 0.0)
        assertEquals(listOf("food"), s.slices.map { it.category.id }); assertEquals(1.0, s.slices.single().share, 0.0)
        assertEquals(listOf<Pair<String?, Double>>("cafe" to 900.0, null to 100.0), s.subBreak["food"])
        val thb = HomeSummary.of(list, cats, OpType.EXPENSE, "THB", "KZT")
        assertEquals(40.0, thb.periodSum, 0.0)
        assertNull("валюты нет в периоде — фильтр снят", HomeSummary.of(list, cats, OpType.EXPENSE, "USD", "KZT").filter)
    }

    // ---------------- Мелочи ----------------

    @Test fun money_sameTextFromManyThreads() {
        // суммы форматируются и на экране, и в фоновых расчётах: общий DecimalFormat давал бы испорченный текст
        val nums = List(3000) { it * 1234.56 }
        val want = nums.map { money(it) }
        val bad = java.util.concurrent.atomic.AtomicInteger()
        List(4) { Thread { nums.forEachIndexed { i, n -> if (money(n) != want[i]) bad.incrementAndGet() } }.also { it.start() } }.forEach { it.join() }
        assertEquals(0, bad.get())
    }

    @Test fun backdrop_extent_exactNearScreen_averageFarAway() {
        val s = SeenSizes()
        s.put(0, 100); s.put(1, 50); s.put(2, 60); s.put(2, 90)                 // размер строки изменился
        assertEquals(80.0, s.average(), 0.0)
        assertEquals(100f + 50f + 2 * 10, s.extent(0, 2, 10), 0f)
        assertEquals(90f + 80f, s.extent(2, 4, 0), 0f)                          // невиденная строка — средняя
        assertEquals(0f, s.extent(5, 5, 10), 0f)
        assertEquals(1000 * 90f, s.extent(3, 1003, 10), 0f)
    }

    @Test fun photoSample_neverNarrowerThanScreen() {
        assertEquals(1, photoSample(1200, 1080)); assertEquals(2, photoSample(1200, 540)); assertEquals(4, photoSample(4320, 1080))
        assertEquals(1, photoSample(0, 1080)); assertEquals(1, photoSample(800, 0))
    }

    @Test fun badgeCount_andOneOperation_readFromDb() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), AppDb::class.java).allowMainThreadQueries().build()
        val dao = db.dao()
        listOf(ReceiptStatus.READY, ReceiptStatus.FAILED, ReceiptStatus.HOLD, ReceiptStatus.CONFIRMED, ReceiptStatus.QUEUED)
            .forEachIndexed { i, st -> dao.upsertReceipt(receipt("r$i", "Магнум", 1L, 1.0, status = st)) }
        dao.upsertReceipt(receipt("gone", "Магнум", 1L, 1.0, status = ReceiptStatus.READY).copy(deleted = true))
        assertEquals(3, dao.receiptCount(ReceiptStatus.ATTENTION.toList()).first())
        dao.upsertOperation(ops.first())
        assertEquals(ops.first(), dao.operationById(ops.first().id)); assertNull(dao.operationById("нет"))
        db.close()
    }

    @Test fun secret_needsMigration_onlyWithOldPlainValue() {
        val p = ApplicationProvider.getApplicationContext<Context>().getSharedPreferences("perf_secret", 0)
        p.edit().clear().putString(SecretStore.ENC, "x").commit()
        assertFalse("ключ уже зашифрован — Keystore при запуске не нужен", SecretStore.needsMigration(p))
        p.edit().putString(SecretStore.PLAIN, "AIzaTEST-not-a-real-key-123").commit()
        assertTrue(SecretStore.needsMigration(p))
    }
}
