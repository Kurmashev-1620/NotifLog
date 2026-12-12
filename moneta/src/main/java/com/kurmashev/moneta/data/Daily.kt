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

    /** Время записи известно, если это не ровно полночь (импорт без времени ставит 00:00:00.000) */
    fun timeKnown(ms: Long): Boolean {
        val c = Calendar.getInstance().apply { timeInMillis = ms }
        return !(c.get(Calendar.HOUR_OF_DAY) == 0 && c.get(Calendar.MINUTE) == 0 && c.get(Calendar.SECOND) == 0 && c.get(Calendar.MILLISECOND) == 0)
    }

    /** «Молоко, Хлеб, Кофе и ещё 3» — товары из чека как есть, без догадок */
    fun receiptItems(r: ReceiptEntity, max: Int = 4): String {
        val names = try { com.kurmashev.moneta.receipt.ReceiptAi.itemsFromJson(r.itemsJson) } catch (_: Exception) { emptyList() }
            .map { it.name.trim() }.filter { it.isNotEmpty() }
        if (names.isEmpty()) return ""
        val more = names.size - max
        return names.take(max).joinToString(", ") + if (more > 0) " и ещё $more" else ""
    }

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

    /** HEATMAP-001: что показывает интенсивность цвета */
    enum class Mode(val title: String) {
        ACTIVITY("Активность"), SPENT("Расходы"), INCOME("Доходы"), OPS("Операции"), RECEIPTS("Чеки")
    }

    /**
     * Состояние дня. EMPTY — записей нет: это не значит, что трат не было. NO_SPEND — владелец сам отметил
     * «расходов не было» и расходов в этот день не записано. RECORDED — есть записи.
     */
    enum class State { FUTURE, EMPTY, NO_SPEND, RECORDED }

    /** Ячейка календаря: значение выбранного показателя и уровень 0..4 для цвета */
    data class Cell(val start: Long, val day: Int, val ops: Int, val spent: Double, val level: Int,
                    val earned: Double = 0.0, val receipts: Int = 0, val state: State = State.RECORDED, val noSpend: Boolean = false)

    /** Совместимость: прежний календарь «Активность (число операций) / Расходы» */
    fun month(year: Int, month0: Int, ops: List<OperationEntity>, bySpend: Boolean): List<Cell> =
        month(year, month0, ops, if (bySpend) Mode.SPENT else Mode.OPS, emptySet(), Long.MAX_VALUE)

    fun month(year: Int, month0: Int, ops: List<OperationEntity>, mode: Mode, noSpend: Set<Long>, now: Long): List<Cell> {
        val c = Calendar.getInstance().apply { clear(); set(year, month0, 1) }
        val n = c.getActualMaximum(Calendar.DAY_OF_MONTH)
        return range(year, month0, n, ops, mode, noSpend, now)
    }

    /** Год целиком (для годового вида, как календарь вкладов GitHub) */
    fun year(year: Int, ops: List<OperationEntity>, mode: Mode, noSpend: Set<Long>, now: Long): List<Cell> {
        val c = Calendar.getInstance().apply { clear(); set(year, 0, 1) }
        return range(year, 0, c.getActualMaximum(Calendar.DAY_OF_YEAR), ops, mode, noSpend, now)
    }

    private fun range(year: Int, month0: Int, n: Int, ops: List<OperationEntity>, mode: Mode, noSpend: Set<Long>, now: Long): List<Cell> {
        val cal = Calendar.getInstance()
        val starts = (0 until n).map { i -> cal.clear(); cal.set(year, month0, 1); cal.add(Calendar.DAY_OF_YEAR, i); cal.timeInMillis }
        val from = starts.first()
        val to = cal.apply { clear(); set(year, month0, 1); add(Calendar.DAY_OF_YEAR, n) }.timeInMillis
        val byDay = ops.filter { !it.deleted && it.date >= from && it.date < to }.groupBy { startOfDay(it.date) }
        val marks = noSpend.map { startOfDay(it) }.toSet()
        val today = if (now == Long.MAX_VALUE) Long.MAX_VALUE else startOfDay(now)
        data class Raw(val s: Long, val k: Int, val sp: Double, val inc: Double, val rec: Int, val st: State, val ns: Boolean)
        val raw = starts.map { s ->
            val list = byDay[s].orEmpty()
            val sp = r2(spentOf(list)); val inc = r2(list.filter { it.type == OpType.INCOME }.sumOf { it.amountBase })
            val rec = list.mapNotNull { it.receiptId }.distinct().size
            val hasExp = list.any { it.type == OpType.EXPENSE && it.amount > 0 }
            val ns = s in marks && !hasExp
            val st = when { s > today -> State.FUTURE; list.isNotEmpty() -> State.RECORDED; ns -> State.NO_SPEND; else -> State.EMPTY }
            Raw(s, list.size, sp, inc, rec, st, ns)
        }
        fun value(r: Raw): Double = when (mode) {
            Mode.ACTIVITY -> if (r.k + r.rec > 0) (r.k + r.rec).toDouble() else if (r.ns) 0.5 else 0.0
            Mode.SPENT -> r.sp
            Mode.INCOME -> r.inc
            Mode.OPS -> r.k.toDouble()
            Mode.RECEIPTS -> r.rec.toDouble()
        }
        val max = raw.filter { it.st != State.FUTURE }.maxOfOrNull { value(it) } ?: 0.0
        return raw.map { r ->
            val v = if (r.st == State.FUTURE) 0.0 else value(r)
            val lvl = if (v <= 0 || max <= 0) 0 else (1 + (v / max * 3.999).toInt()).coerceIn(1, 4)
            val c = Calendar.getInstance().apply { timeInMillis = r.s }
            Cell(r.s, c.get(Calendar.DAY_OF_MONTH), r.k, r.sp, lvl, r.inc, r.rec, r.st, r.ns)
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
