package com.kurmashev.moneta.data

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.kurmashev.moneta.MonetaApp
import java.util.Calendar
import java.util.concurrent.TimeUnit

object Recurring {
    fun next(ms: Long, period: String): Long = Calendar.getInstance().apply {
        timeInMillis = ms
        when (period) {
            "week" -> add(Calendar.WEEK_OF_YEAR, 1)
            "year" -> add(Calendar.YEAR, 1)
            else -> add(Calendar.MONTH, 1)
        }
    }.timeInMillis

    fun periodName(p: String) = when (p) { "week" -> "каждую неделю"; "year" -> "каждый год"; else -> "каждый месяц" }

    /** Сколько это в месяц (для сводки «в месяц ≈») */
    fun perMonth(r: RecurringEntity) = when (r.period) { "week" -> r.amount * 52 / 12; "year" -> r.amount / 12; else -> r.amount }

    /** Срок наступил (сегодня или раньше) */
    fun due(r: RecurringEntity, now: Long = System.currentTimeMillis()) = startOfDay(r.nextDate) <= startOfDay(now)

    /** «Записать»: создать операцию на дату платежа и перенести срок вперёд */
    suspend fun record(dao: MonetaDao, r: RecurringEntity, amount: Double = r.amount, date: Long = minOf(r.nextDate, System.currentTimeMillis())) {
        val base = MonetaApp.instance.prefs.baseCurrency
        val rate = if (r.currency == base) 1.0 else Rates.rate(dao, date, r.currency, base) ?: 1.0
        dao.upsertOperation(OperationEntity(
            type = r.type, amount = amount, currency = r.currency, amountBase = amount * rate, rate = rate,
            accountId = r.accountId, categoryId = r.categoryId, date = date, comment = r.name,
            tags = "регулярный", tripId = null   // регулярные (рассрочки, подписки) в поездку сами не попадают
        ))
        skip(dao, r)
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
