package com.kurmashev.moneta

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.testing.WorkManagerTestInitHelper
import com.kurmashev.moneta.data.ReceiptEntity
import com.kurmashev.moneta.data.ReceiptStatus
import com.kurmashev.moneta.receipt.ReceiptAi
import com.kurmashev.moneta.receipt.ReceiptQueue
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 15.12.2026: чек висел «распознаётся…» 10–20 минут без ошибки и без хода работы.
 * Срок на весь перебор моделей, «зависший» чек снова в очередь, ход распознавания для экрана.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ReceiptStuckTest {
    private lateinit var ctx: Context
    private val dao get() = MonetaApp.dao

    @Before fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        WorkManagerTestInitHelper.initializeTestWorkManager(ctx)
        // при старте приложение само сверяет очередь чеков (reconcile) в фоне — дождаться, иначе гонка с тестом
        runBlocking { ReceiptQueue.scope.coroutineContext[kotlinx.coroutines.Job]!!.children.forEach { it.join() } }
    }

    private fun rec(id: String, status: String, updatedAt: Long) = ReceiptEntity(id = id, date = updatedAt, store = "", total = 0.0,
        currency = "", accountId = "", imagePath = "/x.jpg", itemsJson = "[]", status = status, createdAt = updatedAt, updatedAt = updatedAt)

    @Test fun isStuck_onlyOldProcessing_notRunningHere() {
        val now = 10_000_000L
        val old = now - ReceiptQueue.STUCK_MS - 1
        assertTrue(ReceiptQueue.isStuck(rec("a", ReceiptStatus.PROCESSING, old), now, emptySet()))
        assertFalse("идёт в приложении — не трогаем", ReceiptQueue.isStuck(rec("a", ReceiptStatus.PROCESSING, old), now, setOf("a")))
        assertFalse("недавно начат", ReceiptQueue.isStuck(rec("a", ReceiptStatus.PROCESSING, now - 60_000), now, emptySet()))
        assertFalse("в очереди — не завис", ReceiptQueue.isStuck(rec("a", ReceiptStatus.QUEUED, old), now, emptySet()))
        assertFalse(ReceiptQueue.isStuck(rec("a", ReceiptStatus.PROCESSING, old).copy(deleted = true), now, emptySet()))
    }

    @Test fun unstick_returnsStuckToQueue_leavesOthers() = runBlocking {
        val now = System.currentTimeMillis()
        dao.upsertReceipt(rec("stuck1", ReceiptStatus.PROCESSING, now - ReceiptQueue.STUCK_MS - 60_000))
        dao.upsertReceipt(rec("fresh1", ReceiptStatus.PROCESSING, now - 30_000))
        dao.upsertReceipt(rec("ready1", ReceiptStatus.READY, now - ReceiptQueue.STUCK_MS - 60_000))
        ReceiptQueue.unstick(ctx)
        // в тестах WorkManager выполняет задачу сразу: перезапущенный чек тут же распознаётся заново
        // (без ключа Gemini — понятная ошибка); главное — он больше не висит «распознаётся»
        val s = dao.receipt("stuck1")!!
        assertTrue(s.status, s.status != ReceiptStatus.PROCESSING)
        assertTrue(s.error, s.error.contains("заново") || s.error.contains("ключ"))
        assertEquals(ReceiptStatus.PROCESSING, dao.receipt("fresh1")!!.status)
        assertEquals(ReceiptStatus.READY, dao.receipt("ready1")!!.status)
    }

    @Test fun budgetExceeded_givesRetryableTimeout_withoutRequests() = runBlocking {
        val stats = ReceiptAi.Stats()
        try {
            ReceiptAi.recognizeFull("ключ-для-теста", "", ByteArray(10), emptyList(), rounds = 1, stats = stats, budgetMs = -1)
            fail("должна быть ошибка «долго не отвечает»")
        } catch (e: ReceiptAi.AiException) {
            assertTrue(e.message!!, e.message!!.contains("долго не отвечает"))
            assertTrue("повторяется сама", e.retryable)
            assertEquals(0, stats.requests)
        }
    }

    @Test fun progress_setAndCleared() {
        ReceiptQueue.setProgress("p1", ReceiptQueue.Progress("Gemini читает чек (m)", 1L, 1))
        assertEquals("Gemini читает чек (m)", ReceiptQueue.progress.value["p1"]!!.text)
        ReceiptQueue.setProgress("p1", null)
        assertFalse(ReceiptQueue.progress.value.containsKey("p1"))
    }

    @Test fun netReason_plainWords() {
        assertTrue(ReceiptAi.netReason(java.net.UnknownHostException("generativelanguage.googleapis.com")).contains("адрес Google не найден"))
        assertTrue(ReceiptAi.netReason(javax.net.ssl.SSLHandshakeException("bad cert")).contains("защищённое соединение"))
        assertTrue(ReceiptAi.netReason(java.net.SocketException("reset")).contains("оборвалось"))
    }

    /** Требование владельца 15.12.2026: сбой не выводит чек из очереди, сколько бы попыток ни было */
    @Test fun neverFailsOut_manyAttempts_staysQueued() = runBlocking {
        MonetaApp.instance.prefs.geminiKey = ""
        val now = System.currentTimeMillis()
        dao.upsertReceipt(rec("keep1", ReceiptStatus.RETRY, now).copy(attempts = 25))
        // работник чека напрямую — как его запустил бы WorkManager
        val res = androidx.work.testing.TestListenableWorkerBuilder<com.kurmashev.moneta.receipt.ReceiptWorker>(ctx)
            .setInputData(androidx.work.workDataOf("id" to "keep1")).setRunAttemptCount(25).build().doWork()
        assertTrue("повтор, а не конец", res is androidx.work.ListenableWorker.Result.Retry)
        val r = dao.receipt("keep1")!!
        assertTrue(r.status, r.status in ReceiptStatus.ACTIVE)
        assertFalse(r.deleted)
        assertTrue(r.error, r.error.contains("в очереди"))
    }

    @Test fun kick_restartsWaiting_notDone() = runBlocking {
        MonetaApp.instance.prefs.geminiKey = ""
        val now = System.currentTimeMillis()
        dao.upsertReceipt(rec("wait1", ReceiptStatus.WAITING_NETWORK, now - 3_600_000))
        dao.upsertReceipt(rec("done1", ReceiptStatus.CONFIRMED, now - 3_600_000))
        ReceiptQueue.kick(ctx)
        val wm = androidx.work.WorkManager.getInstance(ctx)
        assertTrue("ждущий чек снова поставлен в работу", wm.getWorkInfosForUniqueWork("receipt-wait1").get().any { !it.state.isFinished })
        assertTrue("сохранённый не трогаем", wm.getWorkInfosForUniqueWork("receipt-done1").get().isEmpty())
        assertEquals(ReceiptStatus.CONFIRMED, dao.receipt("done1")!!.status)
    }
}
