package com.kurmashev.moneta.receipt

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.kurmashev.moneta.MonetaApp
import com.kurmashev.moneta.data.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

/*
 * Фоновая очередь чеков (ZENI-001/002).
 *
 * Было: распознавание шло в корутине экрана «Чек», а фото сохранялось только при нажатии «Сохранить».
 * Свернули или закрыли приложение — корутина отменялась вместе с экраном, и чек пропадал.
 *
 * Стало:
 *   1. Сразу после съёмки фото пишется в постоянную память приложения (filesDir, не кэш): оригинал и
 *      подготовленная копия. Затем — запись в базе со статусом QUEUED. Только после этого экран отпускает пользователя.
 *   2. Распознаёт ReceiptWorker (WorkManager): не зависит от экрана, ждёт сеть, повторяет с паузой,
 *      одна задача на чек (уникальное имя по id) — один чек не обрабатывается дважды одновременно.
 *   3. Результат сохраняется в базе (READY) — его не потерять, даже если экран закрыт. Приходит уведомление.
 *   4. При каждом запуске приложения очередь сверяется с базой: незавершённые чеки снова ставятся в работу.
 * Операции создаются только после проверки пользователем (ReceiptSaver).
 */
object ReceiptQueue {

    /** Работа, которая должна пережить закрытие экрана (сохранение фото, подтверждение чека) */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /**
     * 1.7.1 (требование D): товарные группы для запроса — живое дерево с телефона (с группами, добавленными владельцем)
     * и «фокус» — корни групп, к которым уже относятся известные товары: их ветки идут в запрос на всю глубину.
     */
    suspend fun promptTaxa(): ReceiptAi.Tree = try {
        val kn = MonetaApp.instance.db.kn()
        val live = kn.taxaAll().filter { !it.deleted }.sortedWith(compareBy({ it.sort }, { it.id }))
        val byId = live.associateBy { it.id }
        val focus = kn.productsAll().filter { !it.deleted }
            .mapNotNull { p -> com.kurmashev.moneta.knowledge.Taxonomy.ancestors(p.taxonId, byId).lastOrNull()?.id }.toSet()
        if (live.isEmpty()) ReceiptAi.Tree() else ReceiptAi.Tree(live.map { it.id to it.nameRu }, focus, live.associate { it.id to it.parentId })
    } catch (_: Exception) { ReceiptAi.Tree() }


    /** Срок одного прохода распознавания (все модели) — чтобы чек не висел «распознаётся» без конца */
    const val RUN_BUDGET_MS = 150_000L
    /** «распознаётся» дольше этого, а распознавание в приложении не идёт — задачу остановил Android: перезапуск */
    const val STUCK_MS = 4 * 60_000L

    /** Ход распознавания для экрана: что делается сейчас и с какого момента (только пока идёт в этом процессе) */
    data class Progress(val text: String, val startedAt: Long, val attempt: Int)
    val progress = kotlinx.coroutines.flow.MutableStateFlow<Map<String, Progress>>(emptyMap())
    internal fun setProgress(id: String, p: Progress?) {
        progress.value = if (p == null) progress.value - id else progress.value + (id to p)
    }

    /** Чек числится «распознаётся», но распознавание не идёт и давно не обновлялся — завис */
    fun isStuck(r: ReceiptEntity, now: Long, running: Set<String>): Boolean =
        !r.deleted && r.status == ReceiptStatus.PROCESSING && r.id !in running && now - r.updatedAt > STUCK_MS

    /** Зависшие чеки — снова в очередь (вызывается с экрана «Чек»); финансовых данных не касается */
    suspend fun unstick(ctx: Context) = withContext(Dispatchers.IO) {
        val dao = MonetaApp.dao
        val now = System.currentTimeMillis()
        val running = progress.value.keys
        dao.receiptsOnce().filter { isStuck(it, now, running) }.forEach { r ->
            dao.upsertReceipt(r.copy(status = ReceiptStatus.QUEUED, error = "Распознавание прервалось — запущено заново", updatedAt = now))
            schedule(ctx, r.id, replace = true)
        }
    }

    fun dir(ctx: Context) = File(ctx.filesDir, "receipts").apply { mkdirs() }
    fun originalFile(ctx: Context, id: String) = File(dir(ctx), "$id-orig.jpg")
    fun processedFile(ctx: Context, id: String) = File(dir(ctx), "$id.jpg")

    sealed class Added {
        data class Ok(val receipt: ReceiptEntity) : Added()
        data class Duplicate(val existing: ReceiptEntity) : Added()
        /** Снимок очень похож на уже загруженный (другое фото того же документа?). Сохранён, но в нейросеть
         *  не отправлен, пока владелец не решит: «Распознать» или «Не нужен» (RECEIPT-003) */
        data class Similar(val receipt: ReceiptEntity, val existing: ReceiptEntity) : Added()
    }

    fun sha256(b: ByteArray): String = MessageDigest.getInstance("SHA-256").digest(b).joinToString("") { "%02x".format(it) }

    /** Фото со сканера или из галереи → в очередь. Возвращается, когда фото уже надёжно сохранено. */
    suspend fun add(ctx: Context, uri: Uri): Added = withContext(Dispatchers.IO) {
        val dao = MonetaApp.dao
        val original = ctx.contentResolver.openInputStream(uri)!!.use { it.readBytes() }
        val sum = sha256(original)
        // точная копия файла: уже есть чек с этим снимком — повторно в Gemini не отправляем
        dao.receiptByChecksum(sum)?.let { return@withContext Added.Duplicate(it) }
        val prepared = ReceiptImage.prepare(ctx, uri)
        // почти тот же кадр (повторное фото / скриншот того же чека) среди чеков последних 60 дней
        val h = ReceiptImage.hashOf(prepared)
        val since = System.currentTimeMillis() - 60L * 86_400_000
        val similar = if (h == null) null else dao.receiptsOnce().filter { (it.createdAt.takeIf { c -> c > 0 } ?: it.date) >= since }
            .firstOrNull { o -> ReceiptImage.hashOfFile(o.imagePath)?.let { ReceiptImage.distance(it, h) <= ReceiptImage.SIMILAR } == true }
        val id = newId()
        // сначала файлы (через временное имя — недописанный файл не выдаём за готовый), потом запись в базе
        fun write(f: File, b: ByteArray) {
            val tmp = File(f.parentFile, f.name + ".part")
            tmp.writeBytes(b)
            if (!tmp.renameTo(f)) { f.writeBytes(b); tmp.delete() }
        }
        write(originalFile(ctx, id), original)
        val proc = processedFile(ctx, id)
        write(proc, prepared)
        val now = System.currentTimeMillis()
        val r = ReceiptEntity(
            id = id, date = now, store = "", total = 0.0, currency = "", accountId = "",
            imagePath = proc.absolutePath, itemsJson = "[]", createdAt = now, checksum = sum,
            // похожий снимок ждёт решения владельца (HOLD): не в очереди, при следующем запуске сам не распознаётся
            status = if (similar != null) ReceiptStatus.HOLD else ReceiptStatus.QUEUED,
            error = if (similar != null) "Похож на чек «${similar.store.ifBlank { "чек" }}» — решите, распознавать ли" else ""
        )
        dao.upsertReceipt(r)
        if (similar != null) return@withContext Added.Similar(r, similar)
        schedule(ctx, id)
        Added.Ok(r)
    }

    /** Владелец решил: это другая покупка — распознать (HOLD → очередь) */
    suspend fun release(ctx: Context, id: String) = withContext(Dispatchers.IO) {
        val dao = MonetaApp.dao
        val r = dao.receipt(id) ?: return@withContext
        if (r.deleted || r.status != ReceiptStatus.HOLD) return@withContext
        dao.upsertReceipt(r.copy(status = ReceiptStatus.QUEUED, error = "", updatedAt = System.currentTimeMillis()))
        schedule(ctx, id)
    }

    /** На какой из сохранённых чеков похож этот снимок (для экрана чека в статусе HOLD); null — уже не найден */
    suspend fun similarTo(r: ReceiptEntity): ReceiptEntity? = withContext(Dispatchers.IO) {
        val h = ReceiptImage.hashOfFile(r.imagePath) ?: return@withContext null
        MonetaApp.dao.receiptsOnce().filter { it.id != r.id && !it.deleted }
            .firstOrNull { o -> ReceiptImage.hashOfFile(o.imagePath)?.let { ReceiptImage.distance(it, h) <= ReceiptImage.SIMILAR } == true }
    }

    /** Владелец решил: снимок не нужен (повтор) — убираем чек и файлы; в нейросеть он не отправлялся */
    suspend fun discard(ctx: Context, id: String) = withContext(Dispatchers.IO) {
        val dao = MonetaApp.dao
        val r = dao.receipt(id) ?: return@withContext
        WorkManager.getInstance(ctx).cancelUniqueWork("receipt-$id")
        dao.upsertReceipt(r.copy(deleted = true, updatedAt = System.currentTimeMillis()))
        originalFile(ctx, id).delete(); processedFile(ctx, id).delete()
    }

    /** Поставить распознавание в очередь (повторный вызов для того же чека ничего не дублирует) */
    fun schedule(ctx: Context, id: String, replace: Boolean = false) {
        val req = OneTimeWorkRequestBuilder<ReceiptWorker>()
            .setInputData(workDataOf("id" to id))
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .addTag("receipt")
            .build()
        WorkManager.getInstance(ctx).enqueueUniqueWork("receipt-$id",
            if (replace) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP, req)
    }

    /** Повторить вручную (после ошибки) */
    suspend fun retry(ctx: Context, id: String) {
        val dao = MonetaApp.dao
        val r = dao.receipt(id) ?: return
        dao.upsertReceipt(r.copy(status = ReceiptStatus.QUEUED, error = "", attempts = 0, updatedAt = System.currentTimeMillis()))
        schedule(ctx, id, replace = true)
    }

    /** Остановить распознавание: чек остаётся, его можно заполнить вручную */
    suspend fun cancel(ctx: Context, id: String) {
        WorkManager.getInstance(ctx).cancelUniqueWork("receipt-$id")
        val dao = MonetaApp.dao
        val r = dao.receipt(id) ?: return
        if (r.status in ReceiptStatus.ACTIVE)
            dao.upsertReceipt(r.copy(status = ReceiptStatus.FAILED, error = "Распознавание остановлено — можно повторить или заполнить вручную",
                updatedAt = System.currentTimeMillis()))
    }

    /**
     * Запустить очередь сейчас (появилась сеть, сохранили ключ, открыли приложение): ждущие чеки — без паузы повтора.
     * Идущее распознавание не трогаем.
     */
    suspend fun kick(ctx: Context) = withContext(Dispatchers.IO) {
        MonetaApp.dao.receiptsOnce().filter { !it.deleted && it.status in ReceiptStatus.ACTIVE && it.status != ReceiptStatus.PROCESSING }
            .forEach { schedule(ctx, it.id, replace = true) }
    }

    /** Страховка раз в час: зависшие — в очередь, ждущие — в работу (даже если приложение не открывали) */
    fun schedulePeriodic(ctx: Context) {
        val req = androidx.work.PeriodicWorkRequestBuilder<ReceiptSweepWorker>(1, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build()
        WorkManager.getInstance(ctx).enqueueUniquePeriodicWork("receipt-sweep", androidx.work.ExistingPeriodicWorkPolicy.KEEP, req)
    }

    /** Пока приложение живо: сеть появилась — очередь сразу в работу, не дожидаясь паузы повтора */
    fun watchNetwork(ctx: Context) {
        val cm = ctx.getSystemService(android.net.ConnectivityManager::class.java) ?: return
        try {
            cm.registerDefaultNetworkCallback(object : android.net.ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: android.net.Network) {
                    scope.launch { try { kotlinx.coroutines.delay(3000); kick(ctx) } catch (_: Exception) {} }
                }
            })
        } catch (_: Exception) {}
    }

    /**
     * При запуске: незавершённые чеки — снова в работу (процесс могли выгрузить посреди распознавания),
     * осиротевшие файлы без записи в базе (сбой между записью файла и базы) — удалить.
     */
    suspend fun reconcile(ctx: Context) = withContext(Dispatchers.IO) {
        val dao = MonetaApp.dao
        val all = dao.receiptsOnce()
        for (r in all) {
            if (r.status in ReceiptStatus.ACTIVE) {
                if (r.status == ReceiptStatus.PROCESSING)
                    dao.upsertReceipt(r.copy(status = ReceiptStatus.QUEUED, updatedAt = System.currentTimeMillis()))
                // открыли приложение — ждущие чеки пробуются сразу, а не через накопившуюся паузу повтора
                schedule(ctx, r.id, replace = true)
            }
        }
        val known = all.map { it.id }.toHashSet() + dao.allReceiptIds()
        val hourAgo = System.currentTimeMillis() - 3_600_000
        dir(ctx).listFiles()?.forEach { f ->
            val id = f.name.removeSuffix(".part").removeSuffix(".jpg").removeSuffix("-orig")
            if (f.lastModified() < hourAgo && (f.name.endsWith(".part") || id !in known)) f.delete()
        }
    }

    // ---------------- Уведомления ----------------

    private const val CHANNEL = "receipts"

    fun notify(ctx: Context, r: ReceiptEntity, ok: Boolean, items: Int) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel(CHANNEL) == null)
            nm.createNotificationChannel(NotificationChannel(CHANNEL, "Распознавание чеков", NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(ctx, r.id.hashCode(),
            Intent(ctx, com.kurmashev.moneta.ui.ZeniActivity::class.java).putExtra("route", "receipt/${r.id}")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(ctx, CHANNEL) else @Suppress("DEPRECATION") Notification.Builder(ctx)
        // суммы в уведомлении не показываем — оно видно на экране блокировки
        val title = if (ok) "Чек распознан — ${r.store.ifBlank { "чек" }}, ${items} ${plural(items)}" else "Чек не распознан"
        val text = if (ok) "Проверьте перед сохранением" else r.error.ifBlank { "Откройте, чтобы повторить или заполнить вручную" }
        try {
            nm.notify(9000 + (r.id.hashCode() and 0xFFF), b.setSmallIcon(com.kurmashev.moneta.R.drawable.ic_stat)
                .setContentTitle(title).setContentText(text).setContentIntent(open).setAutoCancel(true)
                .setVisibility(Notification.VISIBILITY_PRIVATE).build())
        } catch (_: SecurityException) {}
    }

    fun plural(n: Int) = when {
        n % 10 == 1 && n % 100 != 11 -> "позиция"
        n % 10 in 2..4 && n % 100 !in 12..14 -> "позиции"
        else -> "позиций"
    }

}

/** Распознаёт один чек в фоне. Экран для этого не нужен. */
class ReceiptWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val id = inputData.getString("id") ?: return Result.failure()
        val dao = MonetaApp.dao
        val prefs = MonetaApp.instance.prefs
        val r0 = dao.receipt(id) ?: return Result.success()
        if (r0.deleted || r0.status !in ReceiptStatus.ACTIVE) return Result.success()   // уже готов, отменён или удалён
        fun now() = System.currentTimeMillis()
        if (prefs.geminiKey.isBlank()) {
            // без ключа чек ждёт в очереди; как только ключ сохранят — очередь запускается сразу (ReceiptQueue.kick)
            val r = r0.copy(status = ReceiptStatus.RETRY, error = "Не задан ключ Gemini — «Чек» → ⚙. Чек ждёт в очереди.", updatedAt = now())
            dao.upsertReceipt(r)
            return Result.retry()
        }
        val file = File(r0.imagePath)
        if (!file.exists()) {
            dao.upsertReceipt(r0.copy(status = ReceiptStatus.FAILED, error = "Файл фото не найден", updatedAt = now()))
            return Result.success()
        }
        val r = r0.copy(status = ReceiptStatus.PROCESSING, attempts = r0.attempts + 1, updatedAt = now())
        dao.upsertReceipt(r)
        val startedAt = now()
        ReceiptQueue.setProgress(id, ReceiptQueue.Progress("Готовлю запрос", startedAt, r.attempts))
        // 1.7.x: справочник категорий «id | название» — без сумм, счетов и истории
        val cats = dao.categoriesOnce().filter { it.type == OpType.EXPENSE && it.parentId == null }.map { "${it.id} | ${it.name}" }
        // Пока нейросеть думала, пользователь мог остановить распознавание, заполнить чек вручную или удалить его —
        // тогда результат не записываем поверх его решения
        suspend fun stillMine() = dao.receipt(id)?.let { !it.deleted && it.status == ReceiptStatus.PROCESSING } == true
        val stats = ReceiptAi.Stats()
        return try { work(id, r, file, cats, startedAt, stats) { stillMine() } } finally { ReceiptQueue.setProgress(id, null) }
    }

    private suspend fun work(id: String, r0: ReceiptEntity, file: File, cats: List<String>, startedAt: Long, stats: ReceiptAi.Stats,
                             stillMine: suspend () -> Boolean): Result {
        val dao = MonetaApp.dao
        val prefs = MonetaApp.instance.prefs
        fun now() = System.currentTimeMillis()
        var r = r0
        return try {
            val tree = ReceiptQueue.promptTaxa()
            val res = try {
                ReceiptAi.recognizeFull(prefs.geminiKey, prefs.geminiModel, file.readBytes(), cats, rounds = 1, stats = stats, tree = tree,
                    budgetMs = ReceiptQueue.RUN_BUDGET_MS,
                    onStatus = { ReceiptQueue.setProgress(id, ReceiptQueue.Progress(it, startedAt, r.attempts)) })
            } catch (e: Exception) { RecognitionLog.recordRun(applicationContext, id, stats, ""); throw e }
            RecognitionLog.recordRun(applicationContext, id, stats, res.model)
            if (!stillMine()) return Result.success()
            val d = res.data
            if (d.items.isEmpty() && d.total <= 0) {
                r = r.copy(status = ReceiptStatus.FAILED, error = "На фото не нашлось чека — переснимите ровнее или заполните вручную",
                    resultJson = res.raw, model = res.model, updatedAt = now())
                dao.upsertReceipt(r); ReceiptQueue.notify(applicationContext, r, false, 0)
                return Result.success()
            }
            // дата с чека (если распознана), иначе — время съёмки
            val date = try {
                val day = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).parse(d.date)!!
                if (Rates.day(day.time) == Rates.day(r.createdAt)) r.createdAt
                else java.util.Calendar.getInstance().apply { time = day; set(java.util.Calendar.HOUR_OF_DAY, 12) }.timeInMillis
            } catch (_: Exception) { r.createdAt }
            r = r.copy(status = ReceiptStatus.READY, store = d.store, total = d.total, currency = d.currency, date = date,
                itemsJson = ReceiptAi.itemsToJson(d.items), resultJson = res.raw, model = res.model, error = "", updatedAt = now())
            dao.upsertReceipt(r)
            android.util.Log.i("ZENI", "Чек ${r.id}: ${res.model}, ${res.ms} мс, попытка ${r.attempts}")
            ReceiptQueue.notify(applicationContext, r, true, d.items.size)
            Result.success()
        } catch (e: ReceiptAi.AiException) {
            // 15.12.2026 (требование владельца): никакой сбой связи, серверов, нейросети или ключа не выводит чек
            // из очереди — он ждёт и повторяется сам, без предела попыток, пока не распознается
            if (!stillMine()) return Result.success()
            val st = if (e.kind == ReceiptAi.Fail.NETWORK) ReceiptStatus.WAITING_NETWORK else ReceiptStatus.RETRY
            val msg = if (e.badKey) "Ключ Gemini не подошёл — исправьте в «Чек» → ⚙. Чек ждёт в очереди и распознается сам."
                      else e.message ?: "Ошибка распознавания — повторю сам"
            r = r.copy(status = st, error = msg, updatedAt = now())
            dao.upsertReceipt(r)
            if (e.badKey && r.attempts == 1) ReceiptQueue.notify(applicationContext, r, false, 0)
            Result.retry()
        } catch (e: kotlinx.coroutines.CancellationException) {
            // Android остановил задачу (экономия батареи, лимит фоновой работы): не оставляем «распознаётся» навсегда —
            // чек снова в очереди, WorkManager продолжит сам
            kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
                if (stillMine()) dao.upsertReceipt(r.copy(status = ReceiptStatus.QUEUED,
                    error = "Android приостановил распознавание — продолжится автоматически", updatedAt = now()))
            }
            throw e
        } catch (e: Exception) {
            if (!stillMine()) return Result.success()
            dao.upsertReceipt(r.copy(status = ReceiptStatus.RETRY, error = "Сбой: ${e.javaClass.simpleName} — повторю сам", updatedAt = now()))
            Result.retry()
        }
    }
}

/** Раз в час: страховка очереди чеков (ZENI, 15.12.2026) */
class ReceiptSweepWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        try { ReceiptQueue.unstick(applicationContext); ReceiptQueue.kick(applicationContext) } catch (_: Exception) {}
        return Result.success()
    }
}
