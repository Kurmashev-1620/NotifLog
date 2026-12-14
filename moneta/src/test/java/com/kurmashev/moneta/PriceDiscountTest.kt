package com.kurmashev.moneta

import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.google.ReceiptTables
import com.kurmashev.moneta.google.SheetRows
import com.kurmashev.moneta.knowledge.PriceIntel
import com.kurmashev.moneta.knowledge.PriceIntel.Status
import com.kurmashev.moneta.receipt.ReceiptAi
import com.kurmashev.moneta.receipt.ReceiptItem
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.TimeZone

/**
 * PRICE-002 (docs/ZENI-COLLECTION-2.md §06): обычная и фактически уплаченная цена различаются.
 * Пример ТЗ: скидка 100 → 80, следующая покупка за 100 — уплаченная цена +25 %, но рост обычной цены не доказан.
 * Данные вымышленные.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PriceDiscountTest {
    private val tz = TimeZone.getTimeZone("Asia/Almaty")
    private val day = 86_400_000L
    private val t0 = 1_800_000_000_000L + 10 * 3_600_000L
    private val money: (Double) -> String = { v -> if (v == Math.floor(v)) "${v.toLong()} ₸" else "%.2f ₸".format(v) }

    private fun r(id: String, at: Long, item: ReceiptItem, resultJson: String = "") = ReceiptEntity(
        id = id, date = at, store = "Магазин у дома", total = item.sum, currency = "KZT", accountId = "a", imagePath = "",
        itemsJson = ReceiptAi.itemsToJson(listOf(item)), status = ReceiptStatus.CONFIRMED, resultJson = resultJson)

    private fun cheese(sum: Double, price: Double = sum, orig: Double? = null, disc: Double? = null, raw: String? = null) =
        ReceiptItem("Сыр", 1.0, price, sum, "Продукты", productId = "p-cheese", raw = raw, priceOriginal = orig, discount = disc)

    @Test fun tzExample_discount100to80_thenFull100_paidUp25_regularNotProven() {
        // Gemini часто пишет в price цену до скидки, а в sum — уже со скидкой: уплачено считается по сумме строки
        val list = listOf(r("1", t0, cheese(80.0, price = 100.0, orig = 100.0, disc = 20.0)), r("2", t0 + day, cheese(100.0)))
        val h = PriceIntel.observations(list)["p-cheese"]!!
        assertEquals(80.0, h[0].price, 1e-9); assertEquals(100.0, h[0].regular!!, 1e-9); assertEquals(20.0, h[0].discount!!, 1e-9)
        assertNull("скидка неизвестна — обычная цена не придумывается", h[1].regular)
        val d = PriceIntel.timeline(h, tz).first().second!!
        assertEquals(20.0, d.abs, 1e-9); assertEquals(25.0, d.pct!!, 1e-9)
        assertNull("обычная цена второй покупки неизвестна — её изменение не утверждаем", d.regular)
        val note = PriceIntel.discountNote(null, d, money)!!
        assertTrue(note, note.contains("в прошлый раз была скидка, обычная 100 ₸"))
    }

    @Test fun bothRegularKnown_regularChangeSeparately() {
        val list = listOf(r("1", t0, cheese(80.0, orig = 100.0, disc = 20.0)), r("2", t0 + day, cheese(90.0, disc = 20.0)))
        val h = PriceIntel.observations(list)["p-cheese"]!!
        assertEquals(110.0, h[1].regular!!, 1e-9)   // 90 + 20 / 1
        val d = PriceIntel.timeline(h, tz).first().second!!
        assertEquals(12.5, d.pct!!, 1e-9)
        assertEquals(10.0, d.regular!!.abs, 1e-9); assertEquals(10.0, d.regular!!.pct!!, 1e-9)
        assertTrue(PriceIntel.discountNote(null, d, money)!!.contains("обычная +10 ₸ / +10%"))
    }

    @Test fun checkBeforeSave_takesDiscountFromItem() {
        val obs = PriceIntel.observations(listOf(r("1", t0, cheese(100.0))))
        val c = PriceIntel.check("p-cheese", "Магазин у дома", "KZT", cheese(85.0, price = 100.0, orig = 100.0, disc = 15.0), t0 + day, obs, tz = tz)
        assertEquals(Status.DOWN, c.status); assertEquals(-15.0, c.delta!!.abs, 1e-9)
        assertEquals(100.0, c.now!!.regular!!, 1e-9)
        assertTrue(PriceIntel.discountNote(c.now, c.delta, money)!!.startsWith("сейчас скидка −15 ₸, обычная 100 ₸"))
        // без скидки пояснения нет
        assertNull(PriceIntel.discountNote(PriceIntel.check("p-cheese", "Магазин у дома", "KZT", 100.0, t0 + day, obs, tz = tz).now,
            null, money))
    }

    @Test fun origNotAbovePaid_isNotDiscount() {
        val p = PriceIntel.price(cheese(100.0, orig = 100.0))!!
        assertEquals(100.0, p.paid, 1e-9); assertNull(p.regular); assertNull(p.discount)
    }

    private fun result(items: JSONArray, discountTotal: Double? = null) = JSONObject().put("store", "Магазин у дома").put("currency", "KZT")
        .put("total", 80.0).put("items", items).apply { if (discountTotal != null) put("discount_total", discountTotal) }.toString()

    private fun line(raw: String, sum: Double, orig: Double?, disc: Double?) = JSONObject().put("name", "Сыр").put("raw", raw)
        .put("qty", 1.0).put("price", orig ?: sum).put("sum", sum).put("category", "Продукты")
        .put("price_original", orig ?: JSONObject.NULL).put("discount", disc ?: JSONObject.NULL)

    @Test fun oldReceipt_discountFromGeminiAnswer_whenItemMatches() {
        val res = result(JSONArray().put(line("СЫР ГАУДА 1ШТ", 80.0, 100.0, 20.0)))
        val old = r("1", t0, cheese(80.0, raw = "СЫР ГАУДА 1ШТ"), res)          // сохранён до PRICE-002: в позиции полей нет
        assertEquals(100.0, PriceIntel.observations(listOf(old))["p-cheese"]!!.single().regular!!, 1e-9)
        // владелец изменил позицию (другая строка) — скидку из ответа не переносим
        val edited = r("2", t0, cheese(80.0, raw = "СЫР ДРУГОЙ"), res)
        assertNull(PriceIntel.observations(listOf(edited))["p-cheese"]!!.single().regular)
        // число позиций не совпадает — тоже не переносим
        val res2 = result(JSONArray().put(line("СЫР ГАУДА 1ШТ", 80.0, 100.0, 20.0)).put(line("ХЛЕБ", 50.0, null, null)))
        assertNull(PriceIntel.observations(listOf(r("3", t0, cheese(80.0, raw = "СЫР ГАУДА 1ШТ"), res2)))["p-cheese"]!!.single().regular)
    }

    @Test fun receiptWideDiscount_marksPartial_unlessSameAsItemDiscounts() {
        val sep = r("1", t0, cheese(100.0, raw = "СЫР"), result(JSONArray().put(line("СЫР", 100.0, null, null)), discountTotal = 20.0))
        val o = PriceIntel.observations(listOf(sep))["p-cheese"]!!.single()
        assertTrue(o.partial); assertEquals("скидка на весь чек не учтена в цене", PriceIntel.obsNote(o, money))
        val same = r("2", t0, cheese(80.0, raw = "СЫР"), result(JSONArray().put(line("СЫР", 80.0, 100.0, 20.0)), discountTotal = 20.0))
        assertFalse(PriceIntel.observations(listOf(same))["p-cheese"]!!.single().partial)
    }

    @Test fun parseAndJson_keepRegularAndDiscount() {
        val parsed = ReceiptAi.parse(result(JSONArray().put(line("СЫР", 80.0, 100.0, 20.0)).put(line("ХЛЕБ", 50.0, null, 0.0))))
        assertEquals(100.0, parsed.items[0].priceOriginal!!, 1e-9); assertEquals(20.0, parsed.items[0].discount!!, 1e-9)
        assertNull(parsed.items[1].priceOriginal); assertNull("скидка 0 — нет скидки", parsed.items[1].discount)
        val back = ReceiptAi.itemsFromJson(ReceiptAi.itemsToJson(parsed.items))
        assertEquals(parsed.items, back)
        assertFalse(JSONArray(ReceiptAi.itemsToJson(listOf(parsed.items[1]))).getJSONObject(0).has("discount"))
    }

    @Test fun itemsSheet_regularAndDiscountColumns_comeBack() {
        val acc = AccountEntity(name = "Kaspi Gold", currency = "KZT")
        val rec = r("r1", t0, cheese(80.0, price = 100.0, orig = 100.0, disc = 20.0)).copy(accountId = acc.id)
        val rows: List<List<Any?>> = ReceiptTables.items(listOf(rec), emptyMap(), emptyMap(), mapOf(acc.id to acc), tz)
        assertEquals(19, ReceiptTables.ITEMS_HEADER.size)
        assertEquals(ReceiptTables.ITEMS_HEADER.size, rows[0].size)
        assertEquals("Цена до скидки", ReceiptTables.ITEMS_HEADER[17]); assertEquals("Скидка", ReceiptTables.ITEMS_HEADER[18])
        assertEquals(100.0, rows[0][17]); assertEquals(20.0, rows[0][18])
        val back = ReceiptTables.fromSheet(listOf(SheetRows.receiptRow(rec, mapOf(acc.id to acc), tz)), rows, emptySet(),
            mapOf(acc.name to acc), emptyMap(), "/f", tz).single()
        val item = ReceiptAi.itemsFromJson(back.itemsJson).single()
        assertEquals(100.0, item.priceOriginal!!, 1e-9); assertEquals(20.0, item.discount!!, 1e-9)
        // старые строки «Позиций» без двух новых столбцов читаются как раньше
        val short = rows.map { it.take(17) }
        val old = ReceiptTables.fromSheet(listOf(SheetRows.receiptRow(rec, mapOf(acc.id to acc), tz)), short, emptySet(),
            mapOf(acc.name to acc), emptyMap(), "/f", tz).single()
        assertNull(ReceiptAi.itemsFromJson(old.itemsJson).single().discount)
    }
}
