package com.kurmashev.moneta.data

import java.util.Calendar

/**
 * ZENI Daily и финансовый календарь (по макетам владельца). Только реальные операции, без выдуманных чисел;
 * переводы между своими счетами расходом не считаются. Логика без UI — проверяется тестами.
 */
object Daily {
    const val DAY = 86_400_000L

    data class Line(val op: OperationEntity, val title: String, val sub: String, val icon: String, val color: Long)

    data class Day(
        val start: Long,
        val spent: Double,              // расходы в основной валюте (возвраты уменьшают)
        val earned: Double,
        val purchases: Int,             // расходы с положительной суммой
        val receipts: Int,
        val categories: Int,            // разных корневых категорий расходов
        /** Сравнение со средним расходом дня за 30 прошлых дней: −15 — на 15 % меньше; null — мало истории */
        val vsAverage: Int?,
        val lines: List<Line>,
        val summary: String?            // «Итоги дня» по фактам; null — нечего сказать
    )

    fun dayOps(ops: List<OperationEntity>, start: Long) = ops.filter { !it.deleted && it.date >= start && it.date < start + DAY }

    private fun spentOf(list: List<OperationEntity>) = list.filter { it.type == OpType.EXPENSE }.sumOf { it.amountBase }

    fun of(dayMs: Long, ops: List<OperationEntity>, cats: List<CategoryEntity>): Day {
        val start = startOfDay(dayMs)
        val today = dayOps(ops, start).sortedBy { it.date }
        val roots = rootMap(cats)
        val byId = cats.associateBy { it.id }
        val exp = today.filter { it.type == OpType.EXPENSE }
        val spent = r2(spentOf(today))
        val earned = r2(today.filter { it.type == OpType.INCOME }.sumOf { it.amountBase })
        val lines = today.map { o ->
            val c = byId[o.categoryId]; val root = byId[roots[o.categoryId] ?: o.categoryId] ?: c
            val sub = listOfNotNull(c?.takeIf { it.id != root?.id }?.name, o.comment.takeIf { it.isNotBlank() }).joinToString(" · ")
            Line(o, root?.name ?: "Без категории", sub, (root ?: c)?.icon ?: "other", (root ?: c)?.color ?: 0)
        }
        // средний расход дня: 30 дней до этого дня, но не раньше первой операции; нужно хотя бы 7 дней истории
        val first = ops.filter { !it.deleted }.minOfOrNull { it.date }
        val vs = if (first == null || spent <= 0) null else {
            val from = maxOf(start - 30 * DAY, startOfDay(first))
            val days = ((start - from) / DAY).toInt()
            if (days < 7) null else {
                val avg = spentOf(ops.filter { !it.deleted && it.date >= from && it.date < start }) / days
                if (avg <= 0) null else Math.round((spent - avg) / avg * 100).toInt()
            }
        }
        val catSums = exp.groupBy { roots[it.categoryId] ?: it.categoryId }.mapValues { e -> e.value.sumOf { it.amountBase } }
            .filter { it.value > 0 }
        val summary = when {
            today.isEmpty() -> null
            spent > 0 && catSums.isNotEmpty() -> {
                val top = catSums.maxBy { it.value }
                val share = Math.round(top.value / catSums.values.sum() * 100).toInt()
                val name = byId[top.key]?.name ?: "Без категории"
                if (catSums.size == 1) "Все расходы дня — «$name»." else "Больше всего ушло на «$name» — $share % расходов дня."
            }
            earned > 0 -> "Расходов не было, только поступления."
            else -> null
        }
        return Day(start, spent, earned, exp.count { it.amount > 0 }, today.mapNotNull { it.receiptId }.distinct().size,
            catSums.size, vs, lines, summary)
    }

    /** Календарь месяца: значение дня — число операций (активность) или расходы; уровень 0..4 для цвета ячейки */
    data class Cell(val start: Long, val day: Int, val ops: Int, val spent: Double, val level: Int)

    fun month(year: Int, month0: Int, ops: List<OperationEntity>, bySpend: Boolean): List<Cell> {
        val c = Calendar.getInstance().apply { clear(); set(year, month0, 1) }
        val n = c.getActualMaximum(Calendar.DAY_OF_MONTH)
        val from = c.timeInMillis
        c.add(Calendar.MONTH, 1)
        val inMonth = ops.filter { !it.deleted && it.date >= from && it.date < c.timeInMillis }
        val cal = Calendar.getInstance()
        val raw = (1..n).map { d ->
            cal.clear(); cal.set(year, month0, d)
            val s = cal.timeInMillis
            val list = dayOps(inMonth, s)
            Triple(s, list.size, r2(spentOf(list)))
        }
        val max = raw.maxOfOrNull { if (bySpend) it.third else it.second.toDouble() } ?: 0.0
        return raw.mapIndexed { i, (s, k, sp) ->
            val v = if (bySpend) sp else k.toDouble()
            val lvl = if (v <= 0 || max <= 0) 0 else (1 + (v / max * 3.999).toInt()).coerceIn(1, 4)
            Cell(s, i + 1, k, sp, lvl)
        }
    }

    /** Пустых клеток перед 1-м числом при неделе с понедельника */
    fun leadingBlanks(year: Int, month0: Int): Int {
        val c = Calendar.getInstance().apply { clear(); set(year, month0, 1) }
        return (c.get(Calendar.DAY_OF_WEEK) + 5) % 7
    }

    private val MONTH = arrayOf("Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
        "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь")
    private val MONTH_GEN = arrayOf("января", "февраля", "марта", "апреля", "мая", "июня",
        "июля", "августа", "сентября", "октября", "ноября", "декабря")
    private val WD = arrayOf("воскресенье", "понедельник", "вторник", "среда", "четверг", "пятница", "суббота")

    fun monthTitle(year: Int, month0: Int) = "${MONTH[month0]} $year"

    /** «четверг, 10 декабря» */
    fun fullDate(ms: Long): String {
        val c = Calendar.getInstance().apply { timeInMillis = ms }
        val y = if (c.get(Calendar.YEAR) == Calendar.getInstance().get(Calendar.YEAR)) "" else " ${c.get(Calendar.YEAR)}"
        return "${WD[c.get(Calendar.DAY_OF_WEEK) - 1]}, ${c.get(Calendar.DAY_OF_MONTH)} ${MONTH_GEN[c.get(Calendar.MONTH)]}$y"
    }

    fun dayMonth(ms: Long): String {
        val c = Calendar.getInstance().apply { timeInMillis = ms }
        return "${c.get(Calendar.DAY_OF_MONTH)} ${MONTH_GEN[c.get(Calendar.MONTH)]}"
    }

    private fun r2(v: Double) = Math.round(v * 100) / 100.0
}
