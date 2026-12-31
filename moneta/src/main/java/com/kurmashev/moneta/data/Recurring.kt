package com.kurmashev.moneta.data

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.room.withTransaction
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.kurmashev.moneta.MonetaApp
import java.util.Calendar
import java.util.concurrent.TimeUnit

object Recurring {
    /*
     * День платежа 29–31 в коротком месяце сдвигается (31 января → 28 февраля), и дальше срок считался уже от 28-го — навсегда.
     * Исходный день хранится в самом сроке, в секундах и миллисекундах (…:59,931 — платёж 31-го): без новой колонки базы,
     * попадает в копию вместе со сроком, на показ и напоминания не влияет.
     */
    private const val MARK_SEC = 59
    private const val MARK_MS = 900

    /** Исходный день месяца, если он записан в сроке, иначе — день самой даты */
    fun payDay(ms: Long): Int {
        val c = Calendar.getInstance().apply { timeInMillis = ms }
        val day = c.get(Calendar.MILLISECOND) - MARK_MS
        return if (c.get(Calendar.SECOND) == MARK_SEC && day in 29..31) day else c.get(Calendar.DAY_OF_MONTH)
    }

    fun next(ms: Long, period: String): Long = Calendar.getInstance().apply {
        val day = payDay(ms)
        timeInMillis = ms
        if (period == "week") { add(Calendar.WEEK_OF_YEAR, 1); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0); return@apply }
        set(Calendar.DAY_OF_MONTH, 1)
        add(if (period == "year") Calendar.YEAR else Calendar.MONTH, 1)
        set(Calendar.DAY_OF_MONTH, minOf(day, getActualMaximum(Calendar.DAY_OF_MONTH)))
        set(Calendar.SECOND, if (day >= 29) MARK_SEC else 0)
        set(Calendar.MILLISECOND, if (day >= 29) MARK_MS + day else 0)
    }.timeInMillis

    fun periodName(p: String) = when (p) { "week" -> "каждую неделю"; "year" -> "каждый год"; else -> "каждый месяц" }

    /** Сколько это в месяц (для сводки «в месяц ≈») */
    fun perMonth(r: RecurringEntity) = when (r.period) { "week" -> r.amount * 52 / 12; "year" -> r.amount / 12; else -> r.amount }

    /** Срок наступил (сегодня или раньше) */
    fun due(r: RecurringEntity, now: Long = System.currentTimeMillis()) = startOfDay(r.nextDate) <= startOfDay(now)

    /** SAVED — записано; ALREADY — этот срок уже записан или пропущен; NO_RATE — нет курса, спросить и повторить с manualRate */
    enum class Recorded { SAVED, ALREADY, NO_RATE }

    /**
     * «Записать»: создать операцию на дату платежа и перенести срок вперёд — одной транзакцией. Второе нажатие видит, что срок
     * уже перенесён, и ничего не пишет.
     */
    suspend fun record(dao: MonetaDao, r: RecurringEntity, amount: Double = r.amount, date: Long = minOf(r.nextDate, System.currentTimeMillis()),
                       manualRate: Double? = null): Recorded {
        val base = MonetaApp.instance.prefs.baseCurrency
        val rate = if (r.currency == base) 1.0 else manualRate?.takeIf { it > 0 } ?: Rates.rate(dao, date, r.currency, base) ?: return Recorded.NO_RATE
        return MonetaApp.instance.db.withTransaction {
            val fresh = dao.recurringOnce().firstOrNull { it.id == r.id }
            if (fresh == null || fresh.nextDate != r.nextDate) return@withTransaction Recorded.ALREADY
            dao.upsertOperation(OperationEntity(
                type = r.type, amount = amount, currency = r.currency, amountBase = Math.round(amount * rate * 100) / 100.0, rate = rate,
                accountId = r.accountId, categoryId = r.categoryId, date = date, comment = r.name, rateManual = manualRate != null && r.currency != base,
                tags = "регулярный", tripId = null   // регулярные (рассрочки, подписки) в поездку сами не попадают
            ))
            skip(dao, fresh)
            Recorded.SAVED
        }
    }

    /** «Пропустить»: в этот раз не платили — просто следующий срок */
    suspend fun skip(dao: MonetaDao, r: RecurringEntity) {
        var n = next(r.nextDate, r.period)
        while (due(r.copy(nextDate = n))) n = next(n, r.period)
        dao.upsertRecurring(r.copy(nextDate = n, updatedAt = System.currentTimeMillis()))
    }

    /** Подсказки из истории: одно и то же (по комментарию) в 3+ разных месяцах за полгода, суммы близкие */
    data class Suggestion(val name: String, val amount: Double, val currency: String, val accountId: String, val categoryId: String, val type: String, val day: Int)

    fun suggest(ops: List<OperationEntity>, existing: List<RecurringEntity>, now: Long = System.currentTimeMillis()): List<Suggestion> {
        val from = now - 183L * 86_400_000L
        val known = existing.map { it.name.trim().lowercase() }.toSet()
        return ops.filter { it.date >= from && it.comment.isNotBlank() && it.amount > 0 }
            .groupBy { it.comment.trim().lowercase() to it.type }
            .filter { (k, _) -> k.first !in known }
            .mapNotNull { (_, list) ->
                val months = list.map { val c = Calendar.getInstance().apply { timeInMillis = it.date }; c.get(Calendar.YEAR) * 12 + c.get(Calendar.MONTH) }.toSet()
                if (months.size < 3) return@mapNotNull null
                val sorted = list.map { it.amount }.sorted(); val med = sorted[sorted.size / 2]
                if (list.count { kotlin.math.abs(it.amount - med) <= med * 0.15 } < 3) return@mapNotNull null
                val last = list.maxBy { it.date }
                Suggestion(last.comment.trim(), med, last.currency, last.accountId, last.categoryId, last.type,
                    Calendar.getInstance().apply { timeInMillis = last.date }.get(Calendar.DAY_OF_MONTH))
            }.sortedByDescending { it.amount }.take(5)
    }

    fun schedule(ctx: Context) {
        val req = PeriodicWorkRequestBuilder<RecurringWorker>(6, TimeUnit.HOURS).build()
        WorkManager.getInstance(ctx).enqueueUniquePeriodicWork("recurring-check", ExistingPeriodicWorkPolicy.KEEP, req)
    }
}

/** Напоминание в день платежа (одно на каждый срок) */
class RecurringWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val dao = MonetaApp.dao
        val p = applicationContext.getSharedPreferences("recurring_alerts", 0)
        val due = dao.recurringOnce().filter { it.remind && Recurring.due(it) }
        val nm = applicationContext.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel("recurring") == null)
            nm.createNotificationChannel(NotificationChannel("recurring", "Регулярные платежи", NotificationManager.IMPORTANCE_DEFAULT))
        for (r in due) {
            val key = "${r.id}:${Rates.day(r.nextDate)}"
            if (p.getBoolean(key, false)) continue
            p.edit().putBoolean(key, true).apply()
            val open = PendingIntent.getActivity(applicationContext, 4,
                Intent(applicationContext, com.kurmashev.moneta.ui.ZeniActivity::class.java).putExtra("route", "recurring")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(applicationContext, "recurring")
                else @Suppress("DEPRECATION") Notification.Builder(applicationContext)
            try {
                nm.notify(7000 + (r.id.hashCode() and 0xFFF), b.setSmallIcon(com.kurmashev.moneta.R.drawable.ic_stat)
                    .setContentTitle(if (r.type == OpType.INCOME) "Ожидается: ${r.name}" else "Пора оплатить: ${r.name}")
                    .setContentText("${moneyRaw(r.amount, r.currency)} — откройте ZENI, чтобы записать или пропустить")
                    .setContentIntent(open).setAutoCancel(true).build())
            } catch (_: SecurityException) {}
        }
        return Result.success()
    }
}
