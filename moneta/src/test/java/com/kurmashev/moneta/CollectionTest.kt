package com.kurmashev.moneta

import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.knowledge.*
import com.kurmashev.moneta.receipt.ReceiptAi
import com.kurmashev.moneta.receipt.ReceiptItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

/** Блок 2: Price Tracker и Collection — только чтение, разные фасовки не объединяются, валюты не пересчитываются */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CollectionTest {
    private fun at(d: Int, m0: Int = 11) = Calendar.getInstance().apply { clear(); set(2026, m0, d, 12, 0) }.timeInMillis
    private val half = KnProduct("p-half", "COCA COLA 0.5L", "coca cola 0.5l", brand = "Coca-Cola", volumeMl = 500.0, status = KnStatus.USER, createdAt = at(1))
    private val one = KnProduct("p-one", "COCA COLA 1L", "coca cola 1l", brand = "Coca-Cola", volumeMl = 1000.0, createdAt = at(1, 0))
    private val other = KnProduct("p-milk", "МОЛОКО 1Л", "молоко 1l", volumeMl = 1000.0)
    private val products = listOf(half, one, other)

    private fun receipt(id: String, store: String, date: Long, cur: String, vararg items: ReceiptItem, status: String = ReceiptStatus.CONFIRMED, deleted: Boolean = false) =
        ReceiptEntity(id = id, date = date, store = store, total = items.sumOf { it.sum }, currency = cur, accountId = "a", imagePath = "",
            itemsJson = ReceiptAi.itemsToJson(items.toList()), status = status, deleted = deleted)
    private fun item(p: String?, price: Double, qty: Double = 1.0, op: String? = null) =
        ReceiptItem("x", qty, price, price * qty, "Еда", opId = op, productId = p)

    private val receipts = listOf(
        receipt("r1", "Magnum Cash&Carry", at(1), "KZT", item("p-half", 400.0, op = "o1"), item("p-milk", 600.0)),
        receipt("r2", "MAGNUM CASH & CARRY", at(5), "KZT", item("p-half", 450.0, qty = 2.0)),
        receipt("r3", "Small", at(7), "KZT", item("p-half", 380.0), item("p-one", 600.0)),
        receipt("r4", "7-Eleven", at(22), "THB", item("p-half", 20.0)),
        receipt("r5", "Small", at(8), "KZT", item("p-half", 1.0), status = ReceiptStatus.FAILED),
        receipt("r6", "Small", at(9), "KZT", item("p-half", 2.0), deleted = true)
    )

    @Test fun priceHistory_perCurrency_noTodayRate_onlyConfirmedReceipts() {
        val pr = ZeniCollection.prices(half, receipts)
        assertEquals(listOf("r4", "r3", "r2", "r1"), pr.map { it.receiptId })
        assertEquals(800.0, pr.first { it.receiptId == "r1" }.perUnit!!, 0.001)          // 400 ₸ за 0,5 л = 800 ₸ за литр
        assertEquals("л", pr.first().unit)
        val st = ZeniCollection.stats(pr)
        assertEquals("KZT", st[0].currency); assertEquals(3, st[0].count)
        assertEquals(380.0, st[0].last, 0.0); assertEquals(380.0, st[0].min, 0.0); assertEquals(450.0, st[0].max, 0.0)
        assertEquals(410.0, st[0].avg, 0.0)
        assertEquals("THB", st[1].currency); assertEquals(20.0, st[1].last, 0.0)            // баты отдельно, без пересчёта
        // одинаковые магазины с разным написанием — один магазин
        val cmp = ZeniCollection.storeCompare(pr).filter { it.currency == "KZT" }
        assertEquals(2, cmp.size)
        assertEquals("Small", cmp.first().store)                                             // дешевле в среднем — первым
    }

    @Test fun variants_differentPacks_notMerged_comparedPerLitre() {
        val c = ZeniCollection.productCard(half, products, receipts, emptyList(), emptyList(), emptyList(), emptyList())
        assertEquals(4, c.purchases)
        assertEquals(listOf("p-one"), c.variants.map { it.product.id })                     // молоко — не фасовка колы
        assertEquals(600.0, c.variants.first().perUnit!!, 0.001)
        assertEquals(0, ZeniCollection.prices(one, receipts).count { it.receiptId == "r1" }) // 1 л не получает цены 0,5 л
        assertEquals("500 мл", ZeniCollection.size(half)); assertEquals("1 л", ZeniCollection.size(one))
    }

    @Test fun productRows_newAndConfirmed() {
        val rows = ZeniCollection.productRows(products, receipts, at(12))
        val h = rows.first { it.product.id == "p-half" }
        assertEquals(4, h.purchases); assertTrue(h.isNew); assertTrue(h.confirmed); assertEquals(20.0, h.last!!.price, 0.0)
        val o = rows.first { it.product.id == "p-one" }
        assertTrue(!o.isNew)
        assertEquals(1, rows.first { it.product.id == "p-milk" }.purchases)
    }

    @Test fun stores_merchantOnlyWhenSpellingIsUnambiguous_rulesShown() {
        val m = KnMerchant("m-1", "Magnum", "magnum cash carry", businessType = "супермаркет")
        val m2 = KnMerchant("m-2", "Small A", "small"); val m3 = KnMerchant("m-3", "Small B", "small x")
        val aliases = listOf(KnMerchantAlias("magnum cash carry", "m-1", "Magnum Cash&Carry"),
            KnMerchantAlias("small", "m-2", "Small"), KnMerchantAlias("small", "m-3", "Small"))
        val rows = ZeniCollection.storeRows(receipts, listOf(m, m2, m3), aliases)
        assertEquals(setOf("magnum cash carry", "small", "7 eleven"), rows.map { it.key }.toSet())
        val mag = rows.first { it.key == "magnum cash carry" }
        assertEquals("Magnum", mag.name); assertEquals(2, mag.receipts); assertEquals(1900.0, mag.totals["KZT"]!!, 0.0)
        assertNull(rows.first { it.key == "small" }.merchant)                              // одно написание — два профиля: не выбираем
        val food = CategoryEntity("food", "Еда", OpType.EXPENSE, "restaurant", 0)
        val op = OperationEntity(id = "o1", type = OpType.EXPENSE, amount = 1000.0, currency = "KZT", amountBase = 1000.0,
            accountId = "a", categoryId = "food", date = at(1), receiptId = "r1")
        val card = ZeniCollection.storeCard("magnum cash carry", receipts, listOf(m, m2, m3), aliases, products, listOf(op), listOf(food),
            listOf(MerchantRuleEntity("magnum cash&carry", "", "food")),
            listOf(KnRule("r-1", RuleScope.MERCHANT_ALL, merchantId = "m-1", categoryId = "food", confirmed = true)))
        assertEquals(950.0, card.average["KZT"]!!, 0.0)
        assertEquals(at(1), card.first); assertEquals(at(5), card.last)
        assertEquals(listOf("Еда"), card.categories)
        assertEquals(2, card.rules.size)
        assertEquals("COCA COLA 0.5L", card.topProducts.first().first); assertEquals(2, card.topProducts.first().second)
        assertEquals("супермаркет", card.type)
    }
}
