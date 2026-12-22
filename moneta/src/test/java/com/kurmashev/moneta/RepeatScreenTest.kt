package com.kurmashev.moneta

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import androidx.work.testing.WorkManagerTestInitHelper
import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.ui.AddScreen
import com.kurmashev.moneta.ui.OpRow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * «Повторить операцию» (1.7.29): долгое нажатие и запись второй такой же операции через сам экран. Данные вымышленные.
 * Приложение простое (как в CollectionScreenTest), MonetaApp создаётся без onCreate — только база и настройки.
 * instrumentedPackages — свой «чистый Android» для этого класса: иначе Store и Compose помнят состояние прежних тестов,
 * и Compose не «успокаивается» ещё до начала теста.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class, instrumentedPackages = ["zeni.isolated.repeat"])
class RepeatScreenTest {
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
            .also { it.isAccessible = true }.invoke(app, ApplicationProvider.getApplicationContext<android.content.Context>())
        MonetaApp::class.java.getDeclaredField("instance").also { it.isAccessible = true }.set(null, app)
        app.prefs.baseCurrency = "THB"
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
        var done = false
        compose.setContent { AddScreen(initialType = OpType.EXPENSE, editId = null, copyId = "o1", onDone = { done = true }) }
        compose.waitUntil(10_000) { compose.onAllNodesWithText("Линия").fetchSemanticsNodes().isNotEmpty() && compose.onAllNodesWithText("Наличные").fetchSemanticsNodes().isNotEmpty() }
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
