package com.kurmashev.moneta

import com.kurmashev.moneta.data.ReceiptEntity
import com.kurmashev.moneta.data.ReceiptStatus
import com.kurmashev.moneta.knowledge.PriceIntel
import com.kurmashev.moneta.knowledge.PriceIntel.Status
import com.kurmashev.moneta.receipt.ReceiptAi
import com.kurmashev.moneta.receipt.ReceiptItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.TimeZone

/** Collection 2.0, PRICE-002: примеры из docs/ZENI-COLLECTION-2.md §06 и приёмки B. Данные вымышленные. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PriceIntelTest {
    private val tz = TimeZone.getTimeZone("Asia/Almaty")
    private val day = 86_400_000L
    private val t0 = 1_800_000_000_000L + 10 * 3_600_000L   // не полночь: время покупки известно

    private fun r(id: String, at: Long, price: Double, store: String = "Магазин у дома", pid: String? = "p-bread", qty: Double = 1.0,
                  status: String = ReceiptStatus.CONFIRMED, model: String = "", cur: String = "KZT") = ReceiptEntity(
        id = id, date = at, store = store, total = price * qty, currency = cur, accountId = "a", imagePath = "",
        itemsJson = ReceiptAi.itemsToJson(listOf(ReceiptItem("Хлеб", qty, price, price * qty, "Продукты", productId = pid))),
        status = status, model = model)

    @Test fun example_80_80_90_95_85() {
        val list = listOf(r("1", t0, 80.0), r("2", t0 + day, 80.0), r("3", t0 + 2 * day, 90.0),
            r("4", t0 + 3 * day, 95.0, model = PriceIntel.MANUAL_MODEL), r("5", t0 + 4 * day, 85.0))
        val h = PriceIntel.observations(list)["p-bread"]!!
        assertEquals("две покупки по 80 — обе сохраняются", 5, h.size)
        val tl = PriceIntel.timeline(h, tz).reversed().map { it.second }
        assertNull(tl[0])
        assertEquals(PriceIntel.Dir.SAME, tl[1]!!.dir); assertEquals(0.0, tl[1]!!.pct!!, 1e-9)
        assertEquals(10.0, tl[2]!!.abs, 1e-9); assertEquals(12.5, tl[2]!!.pct!!, 1e-9)
        assertEquals(5.0, tl[3]!!.abs, 1e-9); assertEquals(5.56, tl[3]!!.pct!!, 0.005)
        assertEquals(-10.0, tl[4]!!.abs, 1e-9); assertEquals(-10.53, tl[4]!!.pct!!, 0.005)
        assertEquals(PriceIntel.Source.MANUAL, h[3].source)
    }

    @Test fun rejectedOrUnconfirmed_doNotCount_and80to70() {
        val list = listOf(r("1", t0, 80.0), r("2", t0 + day, 70.0), r("x", t0 + 2 * day, 999.0, status = ReceiptStatus.REJECTED),
            r("y", t0 + 2 * day, 999.0, status = ReceiptStatus.READY))
        val obs = PriceIntel.observations(list)
        assertEquals(2, obs["p-bread"]!!.size)
        val c = PriceIntel.check("p-bread", "Магазин у дома", "KZT", 75.0, t0 + 3 * day, obs, tz = tz)
        assertEquals(Status.UP, c.status); assertEquals(5.0, c.delta!!.abs, 1e-9)
        val d = PriceIntel.timeline(obs["p-bread"]!!, tz).first().second!!
        assertEquals(-10.0, d.abs, 1e-9); assertEquals(-12.5, d.pct!!, 1e-9)
    }

    @Test fun statuses_newProduct_firstInStore_unknown_noPrice_currency() {
        val obs = PriceIntel.observations(listOf(r("1", t0, 80.0)))
        assertEquals(Status.UNKNOWN_PRODUCT, PriceIntel.check(null, "Магазин у дома", "KZT", 80.0, t0 + day, obs, tz = tz).status)
        assertEquals(Status.NEW_PRODUCT, PriceIntel.check("p-milk", "Магазин у дома", "KZT", 80.0, t0 + day, obs, tz = tz).status)
        assertEquals(Status.FIRST_IN_STORE, PriceIntel.check("p-bread", "Другой магазин", "KZT", 80.0, t0 + day, obs, tz = tz).status)
        assertEquals("другая валюта не сравнивается", Status.FIRST_IN_STORE,
            PriceIntel.check("p-bread", "Магазин у дома", "THB", 3.0, t0 + day, obs, tz = tz).status)
        assertEquals(Status.NO_PRICE, PriceIntel.check("p-bread", "Магазин у дома", "KZT", null, t0 + day, obs, tz = tz).status)
        assertEquals(Status.SAME, PriceIntel.check("p-bread", "Магазин у дома", "KZT", 80.0, t0 + day, obs, tz = tz).status)
    }

    @Test fun zeroBase_noPercent_andQtyComparesUnitPrice() {
        val obs = PriceIntel.observations(listOf(r("1", t0, 0.0001).copy(itemsJson = ReceiptAi.itemsToJson(
            listOf(ReceiptItem("Хлеб", 2.0, 0.0, 0.0, "Продукты", productId = "p-bread")))), r("2", t0 + day, 90.0, qty = 2.0)))
        val h = obs["p-bread"]!!
        assertEquals("цена неизвестна — не наблюдение", 1, h.size)
        assertEquals("сравнение по цене за единицу, не по сумме строки", 90.0, h[0].price, 1e-9)
        val zero = PriceIntel.delta(h[0].copy(price = 0.0), 10.0)
        assertNull(zero.pct)
    }

    @Test fun sameDayWithoutTime_orderNotClaimed_oldReceiptImportedLater() {
        val midnight = run { val c = java.util.Calendar.getInstance(tz); c.timeInMillis = t0
            c.set(java.util.Calendar.HOUR_OF_DAY, 0); c.set(java.util.Calendar.MINUTE, 0); c.set(java.util.Calendar.SECOND, 0); c.set(java.util.Calendar.MILLISECOND, 0); c.timeInMillis }
        val obs = PriceIntel.observations(listOf(r("1", midnight, 80.0), r("2", midnight, 90.0)))
        assertEquals("один день, время неизвестно — без разницы", Status.NO_PRICE,
            PriceIntel.check("p-bread", "Магазин у дома", "KZT", 85.0, midnight + 5 * 3_600_000L, obs, tz = tz).status)
        // старый чек, загруженный позже, встаёт по дате покупки, а не по дате загрузки
        val later = PriceIntel.observations(listOf(r("new", t0 + 10 * day, 100.0), r("old", t0, 80.0)))
        val tl = PriceIntel.timeline(later["p-bread"]!!, tz)
        assertEquals("new", tl[0].first.receiptId); assertEquals(25.0, tl[0].second!!.pct!!, 1e-9)
    }

    @Test fun assortment_onePerProduct_manyPurchases() {
        val list = (0 until 100).map { r("r$it", t0 + it * day, 80.0 + (it % 3)) }
        val a = PriceIntel.assortment(PriceIntel.observations(list), "Магазин у дома")
        assertEquals("100 покупок хлеба — один товар в ассортименте", 1, a.size)
        assertEquals(100, a[0].purchases)
    }
}
