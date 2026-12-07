package com.kurmashev.moneta.data

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.kurmashev.moneta.MonetaApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Состояние бюджета: сколько потрачено из лимита */
data class BudgetState(val budget: BudgetEntity, val spent: Double, val title: String) {
    val ratio get() = if (budget.amount > 0) spent / budget.amount else 0.0
    val left get() = budget.amount - spent
}

object Budgets {
    /** Сколько потрачено по бюджету (в валюте бюджета) */
    fun spent(
        b: BudgetEntity, ops: List<OperationEntity>, cats: List<CategoryEntity>, rates: List<RateEntity>,
        base: String, now: Calendar = Calendar.getInstance()
    ): Double {
        val root = rootMap(cats)
        val list = if (b.tripId != null) ops.filter { it.tripId == b.tripId && it.type == OpType.EXPENSE }
        else {
            val r = range(PeriodType.MONTH, 0, now)
            ops.filter { it.type == OpType.EXPENSE && it.date >= r.from && it.date < r.to }
        }.filter { b.categoryId == null || (root[it.categoryId] ?: it.categoryId) == b.categoryId }
        val sumBase = list.sumOf { it.amountBase }
        if (b.currency == base) return sumBase
        // сумма в валюте бюджета: траты в ней берём как есть, остальные пересчитываем
        val native = list.filter { it.currency == b.currency }.sumOf { it.amount }
        val otherBase = list.filter { it.currency != b.currency }.sumOf { it.amountBase }
        return native + (Rates.convertLatest(rates, otherBase, base, b.currency) ?: 0.0)
    }

    fun title(b: BudgetEntity, cats: List<CategoryEntity>, trips: List<TripEntity>): String {
        val c = b.categoryId?.let { id -> cats.firstOrNull { it.id == id }?.name }
        val t = b.tripId?.let { id -> trips.firstOrNull { it.id == id }?.name }
        return listOfNotNull(t, c).joinToString(" · ").ifEmpty { "Все расходы за месяц" }
    }

    fun states(
        budgets: List<BudgetEntity>, ops: List<OperationEntity>, cats: List<CategoryEntity>, trips: List<TripEntity>,
        rates: List<RateEntity>, base: String
    ): List<BudgetState> = budgets.map { BudgetState(it, spent(it, ops, cats, rates, base), title(it, cats, trips)) }
}

/** Уведомления «потрачено 80%» и «бюджет превышен» — по одному на бюджет за месяц/поездку */
object BudgetWatcher {
    private const val CHANNEL = "budgets"

    @OptIn(FlowPreview::class)
    fun start(scope: CoroutineScope) {
        scope.launch {
            combine(Store.budgets, Store.ops, Store.categories, Store.trips, Store.rates) { b, o, c, t, r -> Triple(b, Triple(o, c, t), r) }
                .debounce(1500)
                .collect { (b, oct, r) ->
                    if (b.isEmpty()) return@collect
                    val (o, c, t) = oct
                    val base = MonetaApp.instance.prefs.baseCurrency
                    Budgets.states(b, o, c, t, r, base).forEach { check(it) }
                }
        }
    }

    private fun check(s: BudgetState) {
        val level = when { s.ratio >= 1.0 -> 100; s.ratio >= 0.8 -> 80; else -> return }
        val period = s.budget.tripId ?: SimpleDateFormat("yyyy-MM", Locale.US).format(Date())
        val key = "${s.budget.id}:$period:$level"
        val p = MonetaApp.instance.getSharedPreferences("budget_alerts", 0)
        if (p.getBoolean(key, false)) return
        p.edit().putBoolean(key, true).apply()
        if (level == 100) p.edit().putBoolean("${s.budget.id}:$period:80", true).apply()
        val cur = s.budget.currency
        notify(
            s.budget.id.hashCode(),
            if (level == 100) "Бюджет превышен: ${s.title}" else "Потрачено 80%: ${s.title}",
            if (level == 100) "Потрачено ${money(s.spent, cur)} из ${money(s.budget.amount, cur)}"
            else "Осталось ${money(s.left, cur)} из ${money(s.budget.amount, cur)}"
        )
    }

    private fun notify(id: Int, title: String, text: String) {
        val ctx: Context = MonetaApp.instance
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel(CHANNEL) == null)
            nm.createNotificationChannel(NotificationChannel(CHANNEL, "Бюджеты", NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(ctx, 3,
            Intent(ctx, com.kurmashev.moneta.ui.ZeniActivity::class.java).putExtra("route", "budgets")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(ctx, CHANNEL) else @Suppress("DEPRECATION") Notification.Builder(ctx)
        try {
            nm.notify(9000 + (id and 0xFFF), b.setSmallIcon(com.kurmashev.moneta.R.drawable.ic_stat)
                .setContentTitle(title).setContentText(text).setContentIntent(open).setAutoCancel(true).build())
        } catch (_: SecurityException) {}
    }
}
