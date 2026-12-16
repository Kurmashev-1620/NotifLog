package com.kurmashev.moneta

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.testing.WorkManagerTestInitHelper
import com.kurmashev.moneta.data.ReceiptEntity
import com.kurmashev.moneta.knowledge.KnProduct
import com.kurmashev.moneta.knowledge.KnProductAlias
import com.kurmashev.moneta.knowledge.KnStatus
import com.kurmashev.moneta.knowledge.KnText
import com.kurmashev.moneta.knowledge.PriceIntel
import com.kurmashev.moneta.knowledge.ProductSplit
import com.kurmashev.moneta.receipt.ReceiptAi
import com.kurmashev.moneta.receipt.ReceiptItem
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * «Другой товар»: «Маргарита», по ошибке отмеченная как «Пепперони», отделяется в свой товар —
 * история цен разделяется, суммы и операции не меняются. Данные вымышленные.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ProductSplitTest {
    private val db get() = MonetaApp.instance.db
    private val pep = "MINI PIZZA \"PEPPERONI\""
    private val mar = "MINI-PIZZA \"MARGARITA\""
    private val t0 = 1_800_000_000_000L + 10 * 3_600_000L

    @Before fun setUp() {
        WorkManagerTestInitHelper.initializeTestWorkManager(ApplicationProvider.getApplicationContext<Context>())
    }

    private fun item(raw: String, name: String, sum: Double, pid: String?) =
        ReceiptItem(name, 1.0, sum, sum, "Кафе", opId = "op-$raw", raw = raw, productId = pid)

    @Test fun relink_onlyThatSpellingOfThatProduct() {
        val l = listOf(item(mar, "Маргарита", 110.0, "p1"), item(pep, "Пепперони", 160.0, "p1"), item(mar, "Маргарита", 110.0, "p2"))
        val (out, n) = ProductSplit.relink(l, "p1", KnText.norm(mar), "pNew")
        assertEquals(1, n)
        assertEquals(listOf("pNew", "p1", "p2"), out.map { it.productId })
        assertEquals("сумма и операция не меняются", l.map { it.sum to it.opId }, out.map { it.sum to it.opId })
    }

    @Test fun margaritaSplitFromPepperoni_historySeparated() = runBlocking {
        val kn = db.kn(); val dao = db.dao()
        val p = KnProduct("p-pep-test", pep, KnText.norm(pep), nameUser = "Мини-пицца «Пепперони»", createdAt = t0, updatedAt = t0)
        kn.upsertProduct(p)
        kn.upsertProductAlias(KnProductAlias(KnText.norm(pep), "", p.id, pep, KnStatus.PRINTED, t0, t0))
        kn.upsertProductAlias(KnProductAlias(KnText.norm(mar), "", p.id, mar, KnStatus.PRINTED, t0, t0))
        dao.upsertReceipt(ReceiptEntity("r-1", t0, "Столовая", 160.0, "BDT", "a", "", ReceiptAi.itemsToJson(listOf(item(pep, "Мини-пицца «Пепперони»", 160.0, p.id)))))
        dao.upsertReceipt(ReceiptEntity("r-2", t0 + 86_400_000L, "Столовая", 110.0, "BDT", "a", "", ReceiptAi.itemsToJson(listOf(item(mar, "Мини-пицца «Маргарита»", 110.0, p.id)))))

        val r = ProductSplit.split(db, p.id, mar)!!
        assertEquals(1, r.moved)
        assertEquals("название — как в чеке у владельца", "Мини-пицца «Маргарита»", r.product.nameUser)
        assertNotEquals(p.id, r.product.id)

        val obs = PriceIntel.observations(dao.receiptsOnce())
        assertEquals(listOf(160.0), obs[p.id]!!.map { it.price })
        assertEquals(listOf(110.0), obs[r.product.id]!!.map { it.price })
        assertNull("у «Пепперони» больше нет сравнения с «Маргаритой»", PriceIntel.lastChange(obs[p.id]!!))
        assertTrue("написание ушло от старого товара", kn.aliasesOfProduct(p.id).filter { !it.deleted }.none { it.norm == KnText.norm(mar) })
        assertTrue("и принадлежит новому", kn.aliasesOfProduct(r.product.id).any { !it.deleted && it.norm == KnText.norm(mar) })
        assertEquals("сумма чека не изменилась", 110.0, dao.receiptsOnce().first { it.id == "r-2" }.total, 0.0)
    }

    @Test fun mainSpelling_notSplit() = runBlocking {
        val p = KnProduct("p-solo", pep, KnText.norm(pep))
        db.kn().upsertProduct(p)
        assertNull(ProductSplit.split(db, p.id, pep))
    }
}
