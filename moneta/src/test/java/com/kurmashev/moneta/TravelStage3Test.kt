package com.kurmashev.moneta

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.testing.WorkManagerTestInitHelper
import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.push.PushProcessor
import com.kurmashev.moneta.ui.isoOfFlag
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

/**
 * Travel Engine, этап 3 (без миграции): исключения по категориям и продавцам (TRAVEL-005), явный выбор поездки
 * во «Входящих» (TRAVEL-003), часовой пояс поездки (TRAVEL-002). Данные — тестовые.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TravelStage3Test {
    private lateinit var ctx: Context
    private val dao get() = MonetaApp.dao
    private val DAY = 86_400_000L
    private var rules = ""
    private val oldStore = TripRules.store
    private val oldSave = TripRules.save
    private val oldTz = TimeZone.getDefault()

    @Before fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        WorkManagerTestInitHelper.initializeTestWorkManager(ctx)
        MonetaApp.instance.prefs.baseCurrency = "KZT"
        rules = ""
        TripRules.store = { rules }; TripRules.save = { rules = it }
    }

    @After fun tearDown() {
        TripRules.store = oldStore; TripRules.save = oldSave
        TimeZone.setDefault(oldTz)
    }

    private val now = System.currentTimeMillis()
    private val trip = TripEntity(id = "trip-th", name = "Таиланд", country = "Таиланд", currency = "THB",
        start = now - 2 * DAY, end = now + 2 * DAY)
    private val acc = AccountEntity(id = "acc", name = "Kaspi Gold", currency = "KZT")
    private val bills = CategoryEntity(id = "bills", name = "Коммунальные", type = OpType.EXPENSE, icon = "home", color = 0)
    private val water = CategoryEntity(id = "water", name = "Вода", type = OpType.EXPENSE, icon = "home", color = 0, parentId = "bills")
    private val cafe = CategoryEntity(id = "cafe", name = "Кафе", type = OpType.EXPENSE, icon = "cafe", color = 0)
    private val cats = listOf(bills, water, cafe)

    private fun sug(cat: String?, merchant: String = "") =
        TripRules.suggest(now, acc, cat, false, listOf(trip), emptyList(), merchant, cats)

    @Test fun exclusions_categoryParentAndMerchant_neverAutomatic() {
        assertTrue("без исключений — как раньше (AUTO)", sug("cafe")!!.confident)
        TripRules.setExclusions(TripRules.Exclusions(categories = listOf("bills"), merchants = listOf("  AliExpress ", "ab")))
        assertNull("исключённая категория", sug("bills"))
        assertNull("её подкатегория", sug("water"))
        assertNull("исключённый продавец, по вхождению и без регистра", sug("cafe", "ALIEXPRESS.COM order 42"))
        assertNotNull("короткое название (<3 букв) не исключает", sug("cafe", "Abu Cafe"))
        assertNotNull("обычная трата в поездке", sug("cafe", "Starbucks"))
        // исключения не трогают режимы поездок и переживают восстановление из копии
        assertEquals(TripRules.Mode.AUTO, TripRules.modeOf("trip-th"))
        val saved = rules; rules = ""
        TripRules.merge(saved)
        assertEquals(listOf("bills"), TripRules.exclusions().categories)
        assertEquals(listOf("aliexpress", "ab"), TripRules.exclusions().merchants)
        // удалить исключение
        TripRules.setExclusions(TripRules.exclusions().copy(categories = emptyList()))
        assertNotNull(sug("water"))
    }

    @Test fun timezone_tripDaysCountedInTripZone() {
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Dhaka"))                 // телефон: UTC+6
        val day = Calendar.getInstance().apply { clear(); set(2026, Calendar.DECEMBER, 21) }.timeInMillis   // 21.12 по телефону
        val t = TripEntity(id = "tz", name = "Япония", country = "Япония", currency = "JPY", start = day, end = day + 5 * DAY)
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { clear(); set(2026, Calendar.DECEMBER, 20, 16, 0) }.timeInMillis
        // 20.12 16:00 UTC: в Токио уже 21.12 01:00, в Дакке ещё 20.12 22:00
        assertEquals("без пояса — как на телефоне", TripStatus.State.PLANNED, TripStatus.of(t, utc))
        TripRules.setTz("tz", "Asia/Tokyo")
        assertEquals(TripStatus.State.ACTIVE, TripStatus.of(t, utc))
        assertEquals(Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { clear(); set(2026, Calendar.DECEMBER, 20, 15, 0) }.timeInMillis,
            TripStatus.startOf(t))
        // неизвестный пояс не превращается в GMT
        TripRules.setTz("tz", "Mars/Olympus")
        assertNull(TripRules.tzOf("tz"))
        assertEquals(TripStatus.State.PLANNED, TripStatus.of(t, utc))
        TripRules.setTz("tz", null)
        assertNull(TripRules.tzId("tz"))
        assertEquals("TH", isoOfFlag("🇹🇭")); assertNull(isoOfFlag(""))
    }

    private fun item(merchant: String) = PushItemEntity(time = now, sourceKey = "kz.kaspi.mobile", app = "Kaspi.kz", title = "Kaspi Gold",
        text = "Покупка 5 000 ₸ $merchant", amount = 5000.0, currency = "KZT", type = OpType.EXPENSE, merchant = merchant, score = 50)

    @Test fun inbox_explicitTripChoice_wins() = runBlocking {
        cats.forEach { dao.upsertCategory(it) }
        dao.upsertAccount(acc); dao.upsertTrip(trip)
        suspend fun save(merchant: String, choice: PushProcessor.TripChoice): String? {
            val it = item(merchant); dao.upsertPush(it)
            PushProcessor.confirm(dao, "KZT", it, OpType.EXPENSE, 5000.0, acc, cafe, false, choice)
            return dao.operationsOnce().first { o -> o.comment == merchant }.tripId
        }
        assertEquals("как раньше: в даты поездки (AUTO)", "trip-th", save("Cafe One", PushProcessor.TripChoice.Auto))
        assertNull("«Без путешествия» главнее режима AUTO", save("Cafe Two", PushProcessor.TripChoice.Picked(null)))
        TripRules.setExclusions(TripRules.Exclusions(merchants = listOf("aliexpress")))
        assertNull("исключение — само не привязывается", save("AliExpress", PushProcessor.TripChoice.Auto))
        assertEquals("вручную — можно всегда", "trip-th", save("AliExpress Store", PushProcessor.TripChoice.Picked("trip-th")))
        assertFalse(dao.operationsOnce().any { it.amount != 5000.0 })
    }
}
