package com.kurmashev.moneta.data

import java.util.Calendar

/** Свеча: значения — накопленный итог «доходы − расходы» в долларах */
data class Candle(
    val start: Long, val open: Double, val high: Double, val low: Double, val close: Double,
    val income: Double, val expense: Double, val count: Int
) {
    val up get() = close >= open
}

/*
 * График «капитала» как у биржи. Каждая операция переводится в доллары по курсу своего дня,
 * доход поднимает линию, расход опускает. Свеча за интервал: открытие — где были в начале,
 * закрытие — где в конце, максимум/минимум — крайние точки внутри интервала.
 * Переводы между своими счетами не влияют (деньги не появляются и не исчезают).
 */
object Candles {

    /** Курсы по валютам, отсортированные по дате — для быстрого поиска курса на день */
    class RateBook(rates: List<RateEntity>) {
        private val byCur = rates.groupBy { it.currency }.mapValues { e -> e.value.sortedBy { it.date } }
        /** Сколько единиц валюты за 1 USD на день day (yyyy-MM-dd): ближайший курс не позже, иначе самый ранний */
        fun perUsd(cur: String, day: String): Double? {
            if (cur == "USD") return 1.0
            val list = byCur[cur] ?: return null
            var lo = 0; var hi = list.lastIndex; var best = -1
            while (lo <= hi) { val m = (lo + hi) / 2; if (list[m].date <= day) { best = m; lo = m + 1 } else hi = m - 1 }
            return (if (best >= 0) list[best] else list.first()).perUsd.takeIf { it > 0 }
        }
    }

    /** Операции в основной валюте (по курсу дня операции, как они и записаны) */
    fun pointsBase(ops: List<OperationEntity>): List<Pair<Long, Double>> =
        ops.sortedBy { it.date }.map { o -> o.date to if (o.type == OpType.INCOME) o.amountBase else -o.amountBase }

    /** Операции в долларах со знаком (+ доход, − расход), по времени */
    fun points(ops: List<OperationEntity>, rates: List<RateEntity>, base: String): List<Pair<Long, Double>> {
        val book = RateBook(rates)
        return ops.sortedBy { it.date }.mapNotNull { o ->
            val day = Rates.day(o.date)
            val usd = book.perUsd(o.currency, day)?.let { o.amount / it }
                ?: book.perUsd(base, day)?.let { o.amountBase / it }
                ?: return@mapNotNull null
            o.date to if (o.type == OpType.INCOME) usd else -usd
        }
    }

    fun bucketStart(ms: Long, type: PeriodType): Long = Calendar.getInstance().apply {
        timeInMillis = ms
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        when (type) {
            PeriodType.WEEK -> { firstDayOfWeek = Calendar.MONDAY; set(Calendar.DAY_OF_WEEK, Calendar.MONDAY); if (timeInMillis > ms) add(Calendar.WEEK_OF_YEAR, -1) }
            PeriodType.MONTH -> set(Calendar.DAY_OF_MONTH, 1)
            PeriodType.YEAR -> set(Calendar.DAY_OF_YEAR, 1)
            else -> {}
        }
    }.timeInMillis

    fun next(start: Long, type: PeriodType): Long = Calendar.getInstance().apply {
        timeInMillis = start
        when (type) {
            PeriodType.WEEK -> add(Calendar.WEEK_OF_YEAR, 1)
            PeriodType.MONTH -> add(Calendar.MONTH, 1)
            PeriodType.YEAR -> add(Calendar.YEAR, 1)
            else -> add(Calendar.DAY_OF_YEAR, 1)
        }
    }.timeInMillis

    /** Свечи от первой операции до now; пустые интервалы — «плоские» свечи, чтобы шкала времени была ровной */
    fun build(points: List<Pair<Long, Double>>, type: PeriodType, now: Long = System.currentTimeMillis(), startLevel: Double = 0.0): List<Candle> {
        if (points.isEmpty()) return emptyList()
        val out = ArrayList<Candle>()
        // FIN-001: начинаем с начальных остатков счетов, а не с нуля — иначе график не «капитал», а сумма потоков,
        // и в начале истории уходит в минус (тот самый «минимум −3 553 ₸»)
        var level = startLevel
        var i = 0
        var start = bucketStart(points.first().first, type)
        val last = bucketStart(maxOf(now, points.last().first), type)
        while (start <= last) {
            val end = next(start, type)
            val open = level; var hi = level; var lo = level; var inc = 0.0; var exp = 0.0; var n = 0
            while (i < points.size && points[i].first < end) {
                val v = points[i].second
                level += v; n++
                if (v >= 0) inc += v else exp -= v
                if (level > hi) hi = level
                if (level < lo) lo = level
                i++
            }
            out += Candle(start, open, hi, lo, level, inc, exp, n)
            start = end
        }
        return out
    }

    /** Скользящая средняя закрытий */
    fun ma(c: List<Candle>, n: Int): List<Double?> = c.indices.map { i ->
        if (i + 1 < n) null else (i - n + 1..i).sumOf { c[it].close } / n
    }
}
