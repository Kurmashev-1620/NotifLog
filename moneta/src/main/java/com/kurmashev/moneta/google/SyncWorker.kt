package com.kurmashev.moneta.google

import android.content.Context
import androidx.work.*
import com.kurmashev.moneta.MonetaApp
import java.util.concurrent.TimeUnit

/** Фоновая синхронизация: при открытии/сворачивании приложения и раз в 6 часов */
class SyncWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val prefs = MonetaApp.instance.prefs
        if (!prefs.googleOn) return Result.success()
        // Плановая проверка: если ничего не менялось ни тут, ни в таблице — не тратим трафик
        if (inputData.getBoolean(CHECK_ONLY, false) && !prefs.dirty &&
            System.currentTimeMillis() - prefs.lastSync < 6 * 3_600_000L &&
            !GoogleSync.sheetChanged(applicationContext)
        ) return Result.success()
        val r = GoogleSync.run(applicationContext)
        return when {
            r.ok || r.needSignIn -> Result.success()
            runAttemptCount < 3 -> Result.retry()
            else -> Result.failure()
        }
    }

    companion object {
        private val net = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

        /** Синхронизировать вскоре (через delaySec) — несколько вызовов подряд склеиваются в один */
        fun soon(ctx: Context, delaySec: Long = 5) {
            if (!MonetaApp.instance.prefs.googleOn) return
            val req = OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(net)
                .setInitialDelay(delaySec, TimeUnit.SECONDS)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(ctx).enqueueUniqueWork("sync", ExistingWorkPolicy.REPLACE, req)
        }

        private const val CHECK_ONLY = "checkOnly"

        /** Раз в 15 минут (минимум Android) — проверка, не поменяли ли таблицу на компьютере */
        fun periodic(ctx: Context) {
            if (!MonetaApp.instance.prefs.googleOn) return
            val wm = WorkManager.getInstance(ctx)
            wm.cancelUniqueWork("sync-periodic") // старое расписание раз в 6 часов
            val req = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(net)
                .setInputData(workDataOf(CHECK_ONLY to true))
                .build()
            wm.enqueueUniquePeriodicWork("sync-check", ExistingPeriodicWorkPolicy.KEEP, req)
        }

        fun cancelAll(ctx: Context) {
            WorkManager.getInstance(ctx).cancelUniqueWork("sync")
            WorkManager.getInstance(ctx).cancelUniqueWork("sync-periodic")
            WorkManager.getInstance(ctx).cancelUniqueWork("sync-check")
        }
    }
}
