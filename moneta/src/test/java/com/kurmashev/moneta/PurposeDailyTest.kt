package com.kurmashev.moneta

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.receipt.ReceiptAi
import com.kurmashev.moneta.receipt.ReceiptItem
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

/** Блок 4: назначение покупки (метки отдельно от операций) и товары из чеков в Daily */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PurposeDailyTest {
    private lateinit var ctx: Context
    private val food = CategoryEntity(id = "food", name = "Еда", type = OpType.EXPENSE, icon = "x", color = 0)
    private fun op(id: String, amount: Double, type: String = OpType.EXPENSE, deleted: Boolean = false) =
        OperationEntity(id = id, type = type, amount = amount, currency = "KZT", amountBase = amount, accountId = "a",
            categoryId = "food", date = 1_000_000L, deleted = deleted)

    @Before fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        ctx.getSharedPreferences(Purpose.PREFS, 0).edit().clear().commit()
    }

    @Test fun labels_storedSeparately_multipleAllowed_noCategoryDuplicates() {
        val o = op("o1", 5000.0)
        Purpose.set(ctx, o.id, setOf("для дома", "подарок"))
        assertEquals(setOf("для дома", "подарок"), Purpose.of(ctx, o.id))
        assertEquals("", o.tags)                                                             // операция не меняется
        assertNotNull(Purpose.addCustom(ctx, "Еда", listOf(food)))                           // повтор категории — нельзя
        assertNotNull(Purpose.addCustom(ctx, "Для дома", listOf(food)))                      // уже есть
        assertNotNull(Purpose.addCustom(ctx, " ", listOf(food)))
        assertNull(Purpose.addCustom(ctx, "для кота", listOf(food)))
        assertTrue("для кота" in Purpose.all(ctx))
        Purpose.set(ctx, o.id, emptySet())
        assertTrue(Purpose.of(ctx, o.id).isEmpty())
        assertFalse(Purpose.allOps(ctx).containsKey(o.id))
    }

    @Test fun totals_onlyLiveExpenses() {
        val labels = mapOf("o1" to setOf("подарок"), "o2" to setOf("подарок", "для семьи"), "o3" to setOf("подарок"), "i1" to setOf("подарок"))
        val ops = listOf(op("o1", 1000.0), op("o2", 2000.0), op("o3", 9999.0, deleted = true), op("i1", 500.0, OpType.INCOME))
        val t = Purpose.totals(labels, ops)
        assertEquals(2 to 3000.0, t["подарок"])
        assertEquals(1 to 2000.0, t["для семьи"])
    }

    @Test fun backup_phoneLabelsWin_customUnion() {
        Purpose.set(ctx, "o1", setOf("подарок")); Purpose.set(ctx, "o2", setOf("для дома"))
        Purpose.addCustom(ctx, "для кота", emptyList())
        val json = Purpose.export(ctx)
        ctx.getSharedPreferences(Purpose.PREFS, 0).edit().clear().commit()
        Purpose.set(ctx, "o1", setOf("для себя"))
        Purpose.addCustom(ctx, "для дачи", emptyList())
        assertTrue(Purpose.merge(ctx, json))
        assertEquals(setOf("для себя"), Purpose.of(ctx, "o1"))                               // на телефоне уже отмечено — не трогаем
        assertEquals(setOf("для дома"), Purpose.of(ctx, "o2"))
        assertTrue(Purpose.custom(ctx).containsAll(listOf("для кота", "для дачи")))
    }

    @Test fun daily_receiptItems_and_unknownTime() {
        val r = ReceiptEntity(id = "r", date = 0, store = "S", total = 0.0, currency = "KZT", accountId = "a", imagePath = "",
            itemsJson = ReceiptAi.itemsToJson((1..6).map { ReceiptItem("Товар $it", 1.0, 10.0, 10.0, "Еда") }))
        assertEquals("Товар 1, Товар 2, Товар 3, Товар 4 и ещё 2", Daily.receiptItems(r))
        val midnight = Calendar.getInstance().apply { clear(); set(2026, 11, 1, 0, 0, 0) }.timeInMillis
        assertFalse(Daily.timeKnown(midnight))
        assertTrue(Daily.timeKnown(midnight + 13 * 3600_000L + 5 * 60_000L))
    }

    @Test fun wrapped_purposeCard_fromThreeMarkedPurchases() {
        val now = Calendar.getInstance().apply { clear(); set(2026, 11, 12, 12, 0) }.timeInMillis
        val ops = (1..3).map { op("g$it", 1000.0 * it).copy(date = now - it * 3600_000L) }
        val p = Wrapped.period(Wrapped.Span.MONTH, 0, ops, now)
        val c = Wrapped.cards(p, ops, listOf(food), emptyList(), emptyList(), { "%.0f".format(it) },
            ops.associate { it.id to setOf("подарок") })
        val card = c.first { it.id == "purpose" }
        assertEquals("3", card.value); assertTrue(card.title.contains("подарок")); assertTrue(card.note.contains("6000"))
    }
}
