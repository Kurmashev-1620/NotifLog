package com.kurmashev.moneta

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.testing.WorkManagerTestInitHelper
import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.knowledge.ManualPurchase
import com.kurmashev.moneta.knowledge.PriceIntel
import com.kurmashev.moneta.receipt.ReceiptAi
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Collection 2.0, приёмка C: покупка из коллекции без чека. Данные вымышленные. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ManualPurchaseTest {
    private val dao get() = MonetaApp.dao
    private val hour = 3_600_000L

    @Before fun setUp() {
        val ctx: Context = ApplicationProvider.getApplicationContext()
        WorkManagerTestInitHelper.initializeTestWorkManager(ctx)
        MonetaApp.instance.prefs.baseCurrency = "KZT"
    }

    private suspend fun acc(): AccountEntity {
        dao.upsertCategory(CategoryEntity(name = "Продукты", type = OpType.EXPENSE, icon = "cart", color = 0))
        dao.upsertCategory(CategoryEntity(name = "Другое", type = OpType.EXPENSE, icon = "other", color = 0))
        return AccountEntity(name = "Тестовая карта", currency = "KZT").also { dao.upsertAccount(it) }
    }

    @Test fun bread_80_then_90_oneDebitEach_priceHistory() = runBlocking {
        val a = acc()
        val t = 1_800_000_000_000L + 10 * hour
        val first = ManualPurchase.save(ManualPurchase.Plan("Semargo International", null, t, "KZT", a, "Продукты",
            listOf(ManualPurchase.Line(null, "Хлеб белый", 1.0, 80.0), ManualPurchase.Line(null, "Молоко", 0.0, 420.0))))
        assertTrue("$first", first is ManualPurchase.Result.Saved)
        first as ManualPurchase.Result.Saved
        assertEquals("новый товар создан, позиция без количества не вошла", 1, first.productsCreated)
        val r1 = dao.receipt(first.receiptId)!!
        assertEquals(ReceiptStatus.CONFIRMED, r1.status); assertTrue(PriceIntel.isManual(r1))
        val pid = ReceiptAi.itemsFromJson(r1.itemsJson).single().productId!!

        // вторая покупка того же хлеба по 90 — из коллекции (productId известен)
        val second = ManualPurchase.save(ManualPurchase.Plan("Semargo International", null, t + 24 * hour, "KZT", a, "Продукты",
            listOf(ManualPurchase.Line(pid, "Хлеб белый", 2.0, 90.0)))) as ManualPurchase.Result.Saved
        assertEquals("товар не задублирован", 0, second.productsCreated)

        val ops = dao.operationsOnce().filter { !it.deleted }
        assertEquals("по одному списанию на покупку", 2, ops.size)
        assertEquals(80.0 + 180.0, ops.sumOf { it.amount }, 0.001)
        val h = PriceIntel.observations(dao.receiptsOnce())[pid]!!
        assertEquals(2, h.size)
        val d = PriceIntel.timeline(h).first().second!!
        assertEquals(10.0, d.abs, 1e-9); assertEquals(12.5, d.pct!!, 1e-9)
        assertEquals(PriceIntel.Source.MANUAL, h.last().source)
        assertEquals("ассортимент магазина — один товар", 1, PriceIntel.assortment(PriceIntel.observations(dao.receiptsOnce()), "Semargo International").size)
    }

    @Test fun linkedToBankPush_noSecondDebit_andEmptyPlanRejected() = runBlocking {
        val a = acc()
        val push = OperationEntity(type = OpType.EXPENSE, amount = 160.0, currency = "KZT", amountBase = 160.0, accountId = a.id,
            categoryId = dao.categoriesOnce().first { it.name == "Другое" }.id, date = System.currentTimeMillis(), comment = "Semargo", source = Source.PUSH)
        dao.upsertOperation(push)
        val out = ManualPurchase.save(ManualPurchase.Plan("Semargo International", null, push.date, "KZT", a, "Продукты",
            listOf(ManualPurchase.Line(null, "Хлеб", 2.0, 80.0)), linkOpId = push.id))
        assertTrue((out as ManualPurchase.Result.Saved).linked)
        assertEquals("трата из уведомления дополнена, второго списания нет", 1, dao.operationsOnce().count { !it.deleted })
        val bad = ManualPurchase.save(ManualPurchase.Plan("Semargo", null, push.date, "KZT", a, "Продукты", listOf(ManualPurchase.Line(null, "Хлеб", 1.0, 0.0))))
        assertTrue("цена неизвестна — покупка не сохраняется", bad is ManualPurchase.Result.Error)
        assertEquals(1, dao.receiptsOnce().count { !it.deleted })
    }
}
