package com.kurmashev.moneta.data

/** Расчёты для экрана «Аналитика» — чистые функции, проверяются тестами */
object Analytics {
    data class Summary(
        val income: Double, val expense: Double, val savingsRate: Double?,   // доля сбережений 0..1 (null — доходов не было)
        val perDay: Double, val days: Int
    )
    data class Delta(val categoryId: String, val now: Double, val before: Double) {
        val diff get() = now - before
        val pct get() = if (before > 0) diff / before * 100 else null
    }
    data class Merchant(val name: String, val sum: Double, val count: Int)

    fun summary(ops: List<OperationEntity>, from: Long, to: Long, now: Long = System.currentTimeMillis()): Summary {
        val list = ops.filter { it.date in from until to }
        val inc = list.filter { it.type == OpType.INCOME }.sumOf { it.amountBase }
        val exp = list.filter { it.type == OpType.EXPENSE }.sumOf { it.amountBase }
        // текущий период считаем по прошедшим дням
        val end = minOf(to, maxOf(from + 1, now))
        val days = maxOf(1, ((end - from + 86_399_999L) / 86_400_000L).toInt())
        return Summary(inc, exp, if (inc > 0) (inc - exp) / inc else null, exp / days, days)
    }

    /** Изменения расходов по верхним категориям к прошлому периоду — самые заметные первыми */
    fun deltas(ops: List<OperationEntity>, cats: List<CategoryEntity>, now: DateRange, before: DateRange): List<Delta> {
        val root = rootMap(cats)
        fun sums(r: DateRange) = ops.filter { it.type == OpType.EXPENSE && it.date >= r.from && it.date < r.to }
            .groupBy { root[it.categoryId] ?: it.categoryId }.mapValues { e -> e.value.sumOf { it.amountBase } }
        val a = sums(now); val b = sums(before)
        return (a.keys + b.keys).map { Delta(it, a[it] ?: 0.0, b[it] ?: 0.0) }
            .filter { kotlin.math.abs(it.diff) >= 1 }.sortedByDescending { kotlin.math.abs(it.diff) }
    }

    /** Магазины (по комментарию операции) — где тратится больше всего */
    fun merchants(ops: List<OperationEntity>, from: Long, to: Long, top: Int = 7): List<Merchant> =
        ops.filter { it.type == OpType.EXPENSE && it.date in from until to && it.comment.isNotBlank() && it.amount > 0 }
            .groupBy { it.comment.trim().lowercase() }
            .map { (_, l) -> Merchant(l.first().comment.trim(), l.sumOf { it.amountBase }, l.size) }
            .sortedByDescending { it.sum }.take(top)
}
