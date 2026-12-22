package com.kurmashev.moneta

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import androidx.work.testing.WorkManagerTestInitHelper
import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.ui.AddScreen
import com.kurmashev.moneta.ui.OpRow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** «Повторить операцию» (1.7.29): копия для формы и запись второй такой же операции. Данные вымышленные. */
@RunWith(RobolectricTestRunner::class)
// Как в CollectionScreenTest: с фоновой работой MonetaApp Compose в тесте не «успокаивается», поэтому приложение простое,
// а MonetaApp создаётся без onCreate — только база и настройки
@Config(sdk = [34], application = android.app.Application::class)
class RepeatOperationTest {
    @get:Rule val compose = createComposeRule()

    private val now = startOfDay(System.currentTimeMillis()) + 12 * 3_600_000L
    private val cash = AccountEntity(id = "cash", name = "Наличные", currency = "THB")
    private val transport = CategoryEntity(id = "tr", name = "Транспорт", type = OpType.EXPENSE, icon = "taxi", color = 0)
    private val metro = CategoryEntity(id = "metro", name = "Метро", type = OpType.EXPENSE, icon = "taxi", color = 0, parentId = "tr")
    private val cats = listOf(transport, metro)
    private val op = OperationEntity(id = "o1", type = OpType.EXPENSE, amount = 64.0, currency = "THB", amountBase = 832.0, rate = 13.0,
        accountId = "cash", categoryId = "metro", date = now, comment = "Линия", tripId = "trip", rateManual = true)

    @Before fun setUp() {
        WorkManagerTestInitHelper.initializeTestWorkManager(ApplicationProvider.getApplicationContext())
        val app = MonetaApp()
        android.content.ContextWrapper::class.java.getDeclaredMethod("attachBaseContext", android.content.Context::class.java)
            .apply { isAccessible = true }.invoke(app, ApplicationProvider.getApplicationContext<android.content.Context>())
        MonetaApp::class.java.getDeclaredField("instance").apply { isAccessible = true }.set(null, app)
        app.prefs.baseCurrency = "THB"
    }

    /** Store — один на все тесты и может помнить базу предыдущего теста: кладём данные прямо в его поток */
    private fun <T> put(flow: StateFlow<T>, v: T) {
        val f = flow.javaClass.declaredFields.first { StateFlow::class.java.isAssignableFrom(it.type) }.apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST") (f.get(flow) as MutableStateFlow<T>).value = v
    }

    @Test fun sameDay_everythingCopied() {
        assertEquals(QuickInput.Repeat(OpType.EXPENSE, 64.0, "cash", "metro", "Линия", 13.0, true, "trip"),
            QuickInput.repeat(op, listOf(cash), cats, now))
    }

    @Test fun anotherDay_rateAndTripOfThatDay() {
        val r = QuickInput.repeat(op, listOf(cash), cats, now + 86_400_000L)!!
        assertEquals(64.0, r.amount!!, 0.0); assertEquals("metro", r.categoryId)
        assertNull(r.manualRate); assertNull(r.tripId); assertFalse(r.sameDay)
    }

    @Test fun accountGoneOrOtherCurrency_amountNotCopied() {
        assertNull(QuickInput.repeat(op, emptyList(), cats, now)!!.amount)
        val r = QuickInput.repeat(op, listOf(cash.copy(currency = "KZT")), cats, now)!!
        assertNull(r.amount); assertNull(r.accountId); assertNull(r.manualRate)
        assertNull(QuickInput.repeat(op, listOf(cash), listOf(transport), now)!!.categoryId)
    }

    @Test fun refundAndDeleted_notRepeated() {
        assertNull(QuickInput.repeat(op.copy(amount = -64.0), listOf(cash), cats, now))
        assertFalse(QuickInput.canRepeat(op.copy(deleted = true)))
    }

    @Test fun row_longPressRepeats_tapStillEdits() {
        val log = mutableListOf<String>()
        compose.setContent { OpRow(op, metro, "Наличные", { log += "repeat $it" }) { log += "edit" } }
        compose.onNodeWithText("Метро").performTouchInput { longClick() }
        compose.onNodeWithText("Метро").performClick()
        assertEquals(listOf("repeat o1", "edit"), log)
    }

    @Test fun form_filled_writesOnlyAfterAdd_secondIndependentOperation() {
        val dao = MonetaApp.dao
        // исходная — из чека, с меткой и строкой импорта: в копию это не попадает
        val src = op.copy(amountBase = 64.0, rate = 1.0, rateManual = false, tripId = null, receiptId = "r1", importKey = "k1",
            tags = "#тест", source = Source.PUSH, date = System.currentTimeMillis() - 1000)
        runBlocking { dao.upsertAccount(cash); cats.forEach { dao.upsertCategory(it) }; dao.upsertOperation(src) }
        put(Store.accounts, listOf(cash)); put(Store.categories, cats); put(Store.trips, emptyList()); put(Store.ops, listOf(src))
        var done = false
        compose.setContent { AddScreen(initialType = OpType.EXPENSE, editId = null, copyId = "o1", onDone = { done = true }) }
        compose.waitUntil(10_000) { try { compose.onNodeWithText("Линия").assertExists(); true } catch (_: AssertionError) { false } }
        assertEquals("до «Добавить» ничего не записано", 1, runBlocking { dao.operationsOnce().size })
        compose.onNodeWithText("Добавить").performClick()
        compose.waitUntil(10_000) { done }
        val ops = runBlocking { dao.operationsOnce() }
        assertEquals(2, ops.size)
        val n = ops.single { it.id != "o1" }
        assertEquals(64.0, n.amount, 0.0); assertEquals(64.0, n.amountBase, 0.0); assertEquals("THB", n.currency)
        assertEquals("cash", n.accountId); assertEquals("metro", n.categoryId); assertEquals("Линия", n.comment)
        assertTrue(n.date > src.date)
        assertNull(n.receiptId); assertNull(n.importKey); assertEquals("", n.tags); assertEquals(Source.MANUAL, n.source)
        assertEquals("исходная не изменилась", src, ops.single { it.id == "o1" })
    }
}
