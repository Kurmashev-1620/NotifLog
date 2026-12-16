package com.kurmashev.moneta

import com.kurmashev.moneta.knowledge.PriceIntel
import com.kurmashev.moneta.knowledge.PriceIntel.Obs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.TimeZone

/** Список «Коллекции»: у каждого товара видно, подорожал ли он к прошлой покупке, на сколько и на сколько процентов. */
class CollectionPriceChangeTest {
    private val tz = TimeZone.getTimeZone("Asia/Dhaka")
    private val t0 = 1_800_000_000_000L + 10 * 3_600_000L   // не полночь
    private val day = 86_400_000L

    private fun o(id: String, at: Long, price: Double, store: String = "Столовая") =
        Obs(id, 0, at, store, store.lowercase(), "BDT", 1.0, price, price, PriceIntel.Source.RECEIPT, null)

    private val money: (Double) -> String = { "%.0f ৳".format(it) }

    @Test fun pricierBread_upWithAmountAndPercent() {
        val d = PriceIntel.lastChange(listOf(o("r1", t0, 80.0), o("r2", t0 + day, 90.0)), tz)!!
        assertEquals(PriceIntel.Dir.UP, d.dir)
        assertEquals("▲ +10 ৳ · +12.5%", PriceIntel.shortChange(d, money).replace(',', '.'))
    }

    @Test fun cheaper_down() {
        val d = PriceIntel.lastChange(listOf(o("r1", t0, 100.0), o("r2", t0 + day, 75.0)), tz)!!
        assertEquals("▼ −25 ৳ · −25%", PriceIntel.shortChange(d, money))
    }

    @Test fun samePrice_noChange() {
        val d = PriceIntel.lastChange(listOf(o("r1", t0, 40.0), o("r2", t0 + day, 40.0)), tz)!!
        assertEquals("= без изменений", PriceIntel.shortChange(d, money))
    }

    @Test fun lastOfThree_comparedWithPrevious_notFirst() {
        val d = PriceIntel.lastChange(listOf(o("r1", t0, 50.0), o("r3", t0 + 2 * day, 60.0), o("r2", t0 + day, 55.0)), tz)!!
        assertEquals(5.0, d.abs, 1e-9)
    }

    @Test fun singlePurchase_nothingToCompare() {
        assertNull(PriceIntel.lastChange(listOf(o("r1", t0, 50.0)), tz))
    }
}
