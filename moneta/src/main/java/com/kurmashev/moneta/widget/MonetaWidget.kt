package com.kurmashev.moneta.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.kurmashev.moneta.MonetaApp
import com.kurmashev.moneta.R
import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.ui.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch

/** Виджет на рабочий стол: траты за сегодня и месяц, бюджет, кнопки «Расход», «Доход», «Чек» */
class MonetaWidget : AppWidgetProvider() {

    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) = render(ctx, mgr, ids)

    companion object {
        private fun open(ctx: Context, route: String, code: Int): PendingIntent =
            PendingIntent.getActivity(ctx, code,
                Intent(ctx, MainActivity::class.java).putExtra("route", route)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

        fun render(ctx: Context, mgr: AppWidgetManager = AppWidgetManager.getInstance(ctx),
                   ids: IntArray = mgr.getAppWidgetIds(ComponentName(ctx, MonetaWidget::class.java))) {
            if (ids.isEmpty()) return
            val base = MonetaApp.instance.prefs.baseCurrency.ifEmpty { "KZT" }
            val ops = Store.ops.value.filter { it.type == OpType.EXPENSE }
            val today = range(PeriodType.DAY, 0)
            val month = range(PeriodType.MONTH, 0)
            val t = ops.filter { it.date >= today.from && it.date < today.to }.sumOf { it.amountBase }
            val m = ops.filter { it.date >= month.from && it.date < month.to }.sumOf { it.amountBase }
            val budget = Store.budgets.value.firstOrNull { it.tripId == null && it.categoryId == null }
            val trip = Store.trips.value.firstOrNull { it.id == MonetaApp.instance.prefs.activeTripId && it.end == null }
            val v = RemoteViews(ctx.packageName, R.layout.widget_moneta)
            v.setTextViewText(R.id.w_today, money(t, base))
            v.setTextViewText(R.id.w_month, money(m, base))
            val line = when {
                trip != null -> "✈ ${trip.name}"
                budget != null -> if (m <= budget.amount) "бюджет: осталось ${money(budget.amount - m, base)}"
                    else "бюджет превышен на ${money(m - budget.amount, base)}"
                else -> null
            }
            v.setViewVisibility(R.id.w_budget, if (line == null) View.GONE else View.VISIBLE)
            if (line != null) v.setTextViewText(R.id.w_budget, line)
            v.setOnClickPendingIntent(R.id.w_expense, open(ctx, "add/EXPENSE", 11))
            v.setOnClickPendingIntent(R.id.w_income, open(ctx, "add/INCOME", 12))
            v.setOnClickPendingIntent(R.id.w_scan, open(ctx, "scan", 13))
            v.setOnClickPendingIntent(R.id.w_root, open(ctx, "home", 14))
            mgr.updateAppWidget(ids, v)
        }

        /** Перерисовываем виджет, когда меняются операции или бюджеты */
        @OptIn(FlowPreview::class)
        fun watch(scope: CoroutineScope) {
            scope.launch {
                combine(Store.ops, Store.budgets, Store.trips) { _, _, _ -> }.debounce(800).collect {
                    try { render(MonetaApp.instance) } catch (_: Exception) {}
                }
            }
        }
    }
}
