package com.kurmashev.moneta.data

import java.util.Calendar

/**
 * ZENI Wrapped — итоги года карточками. Только по реальным записям; карточка, для которой мало данных, не показывается.
 * Ничего не придумывается: нет повода — нет карточки.
 */
object Wrapped {
    data class Card(val id: String, val label: String, val value: String, val title: String, val note: String)

    /** Периоды итогов (WRAPPED-001): день, неделя, месяц, квартал, год, всё время */
    enum class Span(val title: String) { DAY("День"), WEEK("Неделя"), MONTH("Месяц"), QUARTER("Квартал"), YEAR("Год"), ALL("Всё время") }
    data class Period(val span: Span, val from: Long, val to: Long, val label: String, val headline: String)

    private val Q = arrayOf("I", "II", "III", "IV")

    /** Период с номером offset (0 — текущий, −1 — предыдущий). Для «всего времени» offset не важен. */
    fun period(span: Span, offset: Int, ops: List<OperationEntity>, now: Long = System.currentTimeMillis()): Period {
        val cal = Calendar.getInstance().apply { timeInMillis = now }
        return when (span) {
            Span.DAY -> range(PeriodType.DAY, offset, cal).let { Period(span, it.from, it.to, it.label, "Твой день") }
            Span.WEEK -> range(PeriodType.WEEK, offset, cal).let { Period(span, it.from, it.to, it.label, "Твоя неделя") }
            Span.MONTH -> range(PeriodType.MONTH, offset, cal).let { Period(span, it.from, it.to, it.label, "Твой месяц") }
            Span.YEAR -> yearRange(cal.get(Calendar.YEAR) + offset).let { (a, b) ->
                val y = cal.get(Calendar.YEAR) + offset; Period(span, a, b, "$y", "Твой $y год") }
            Span.QUARTER -> {
                val c = Calendar.getInstance().apply { clear(); set(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) / 3 * 3, 1) }
                c.add(Calendar.MONTH, offset * 3)
                val a = c.timeInMillis; val q = c.get(Calendar.MONTH) / 3; val y = c.get(Calendar.YEAR)
                c.add(Calendar.MONTH, 3)
                Period(span, a, c.timeInMillis, "${Q[q]} квартал $y", "Твой квартал")
            }
            Span.ALL -> {
                val first = ops.filter { !it.deleted }.minOfOrNull { it.date } ?: now
                Period(span, startOfDay(first), Long.MAX_VALUE, "За всё время", "Вся твоя история")
            }
        }
    }

    fun years(ops: List<OperationEntity>): List<Int> =
        ops.filter { !it.deleted }.map { Calendar.getInstance().apply { timeInMillis = it.date }.get(Calendar.YEAR) }.distinct().sortedDescending()

    private fun yearRange(y: Int): Pair<Long, Long> {
        val c = Calendar.getInstance().apply { clear(); set(y, 0, 1) }
        val a = c.timeInMillis; c.add(Calendar.YEAR, 1)
        return a to c.timeInMillis
    }

    private val COFFEE = listOf("кофе", "coffee", "кофейн", "латте", "капучино", "starbucks")

    /** Итоги года (прежний вызов) */
    fun cards(
        year: Int, ops: List<OperationEntity>, cats: List<CategoryEntity>, receipts: List<ReceiptEntity>, trips: List<TripEntity>,
        fmt: (Double) -> String
    ): List<Card> {
        val (a, b) = yearRange(year)
        return cards(Period(Span.YEAR, a, b, "$year", "Твой $year год"), ops, cats, receipts, trips, fmt = fmt)
    }

    /**
     * Итоги за любой период. fmt отвечает за все суммы: для экспорта картинкой туда передаётся «скрыто»,
     * и ни одна сумма не попадает на изображение.
     */
    fun cards(
        p: Period, ops: List<OperationEntity>, cats: List<CategoryEntity>, receipts: List<ReceiptEntity>, trips: List<TripEntity>,
        labels: Map<String, Set<String>> = emptyMap(), fmt: (Double) -> String
    ): List<Card> {
        val from = p.from; val to = p.to
        val long = p.span == Span.QUARTER || p.span == Span.YEAR || p.span == Span.ALL
        val word = when (p.span) { Span.DAY -> "за день"; Span.WEEK -> "за неделю"; Span.MONTH -> "за месяц"; Span.QUARTER -> "за квартал"
            Span.YEAR -> "за год"; Span.ALL -> "за всё время" }
        val list = ops.filter { !it.deleted && it.date >= from && it.date < to }
        if (list.isEmpty()) return emptyList()
        val exp = list.filter { it.type == OpType.EXPENSE }
        val byId = cats.associateBy { it.id }; val roots = rootMap(cats)
        val out = mutableListOf<Card>()
        val days = list.map { startOfDay(it.date) }.toSet().size
        val spent = exp.sumOf { it.amountBase }; val earned = list.filter { it.type == OpType.INCOME }.sumOf { it.amountBase }
        out += Card("year", p.headline, "${list.size}", plural(list.size, "операция записана", "операции записаны", "операций записано"),
            "Записи в $days ${plural(days, "дне", "днях", "днях")}. Расходы: ${fmt(spent)}" + (if (earned > 0) ", доходы: ${fmt(earned)}." else "."))

        // самое частое место: продавец из чеков или повторяющийся комментарий (частота — не значит «любимое»)
        val minPlace = if (long || p.span == Span.MONTH) 5 else 3
        val rec = receipts.filter { !it.deleted && it.status == ReceiptStatus.CONFIRMED && it.date >= from && it.date < to }
        val placeByReceipt = rec.filter { it.store.isNotBlank() }.groupBy { it.store.trim().lowercase() }.maxByOrNull { it.value.size }
        val placeByComment = exp.filter { it.comment.isNotBlank() }.groupBy { it.comment.trim().lowercase() }.maxByOrNull { it.value.size }
        when {
            placeByReceipt != null && placeByReceipt.value.size >= minPlace && placeByReceipt.value.size >= (placeByComment?.value?.size ?: 0) ->
                out += Card("place", "Чаще всего", "${placeByReceipt.value.size}", "чеков из «${placeByReceipt.value.first().store.trim()}»",
                    "Самое частое место по чекам $word.")
            placeByComment != null && placeByComment.value.size >= minPlace ->
                out += Card("place", "Чаще всего", "${placeByComment.value.size}", "покупок «${placeByComment.value.first().comment.trim()}»",
                    "На это ушло ${fmt(placeByComment.value.sumOf { it.amountBase })}.")
        }

        // главная категория
        val catSums = exp.groupBy { roots[it.categoryId] ?: it.categoryId }.mapValues { e -> e.value.sumOf { it.amountBase } }.filter { it.value > 0 }
        if (catSums.size >= 2 && spent > 0) {
            val top = catSums.maxBy { it.value }
            val share = Math.round(top.value / catSums.values.sum() * 100)
            out += Card("category", "Главная категория", "$share %", "расходов — «${byId[top.key]?.name ?: "Без категории"}»", "Это ${fmt(top.value)} $word.")
        }

        // месяцы: только для квартала, года и всего времени, нужно хотя бы 3 месяца с расходами
        val months = exp.groupBy { Calendar.getInstance().apply { timeInMillis = it.date }.let { c -> c.get(Calendar.YEAR) * 12 + c.get(Calendar.MONTH) } }
            .mapValues { e -> e.value.sumOf { it.amountBase } }.filter { it.value > 0 }
        if (long && months.size >= 3) {
            val hi = months.maxBy { it.value }; val lo = months.minBy { it.value }
            fun name(k: Int) = Daily.monthTitle(k / 12, k % 12).let { if (p.span == Span.ALL) it else it.substringBefore(" ") }
            out += Card("months", "Самый дорогой месяц", name(hi.key), "расходы ${fmt(hi.value)}",
                "Самый спокойный — ${name(lo.key).lowercase()}: ${fmt(lo.value)}.")
        }

        // финансовый результат: только если есть и доходы, и расходы
        if (earned > 0 && spent > 0) {
            val diff = earned - spent
            out += Card("result", "Финансовый результат", (if (diff >= 0) "+" else "−") + fmt(kotlin.math.abs(diff)),
                if (diff >= 0) "доходы больше расходов" else "расходы больше доходов",
                "Доходы ${fmt(earned)}, расходы ${fmt(spent)} $word. Переводы между своими счетами не входят.")
        }

        // средняя покупка
        val buys = exp.filter { it.amount > 0 }
        if (buys.size >= 5) out += Card("avg", "Средняя покупка", fmt(buys.sumOf { it.amountBase } / buys.size),
            "за одну операцию расхода", "Посчитано по ${buys.size} ${plural(buys.size, "расходу", "расходам", "расходам")} $word.")

        // валюты
        val curs = list.map { it.currency }.distinct()
        if (curs.size >= 2) out += Card("currencies", "Валюты", "${curs.size}", plural(curs.size, "валюта", "валюты", "валют"),
            "Операции были в ${curs.sorted().joinToString(", ")}.")

        // назначение покупок (метки владельца): самая крупная по сумме, если отмечено хотя бы 3 покупки
        val inPeriod = list.map { it.id }.toSet()
        Purpose.totals(labels.filterKeys { it in inPeriod }, list).filter { it.value.first >= 3 }.maxByOrNull { it.value.second }?.let { (l, v) ->
            out += Card("purpose", "Назначение", "${v.first}", plural(v.first, "покупка", "покупки", "покупок") + " «$l»",
                "На них ушло ${fmt(v.second)} $word. Метки ставите только вы.")
        }

        // поездки
        val yTrips = trips.filter { !it.deleted && it.start < to && (it.end ?: Long.MAX_VALUE) >= from }
        val tripOps = list.filter { it.tripId != null && yTrips.any { t -> t.id == it.tripId } }
        if (yTrips.isNotEmpty() && tripOps.isNotEmpty()) {
            val countries = yTrips.map { it.country }.filter { it.isNotBlank() }.distinct()
            out += Card("trips", "Путешествия", "${yTrips.size}", plural(yTrips.size, "поездка", "поездки", "поездок") +
                (if (countries.isNotEmpty()) ": ${countries.joinToString(", ")}" else ""),
                "В поездках потрачено ${fmt(tripOps.filter { it.type == OpType.EXPENSE }.sumOf { it.amountBase })}.")
        }

        // чеки
        if (rec.size >= 3) {
            val known = rec.flatMap { r -> runCatching { com.kurmashev.moneta.receipt.ReceiptAi.itemsFromJson(r.itemsJson) }.getOrDefault(emptyList()) }
                .mapNotNull { it.productId }.distinct().size
            out += Card("receipts", "Чеки", "${rec.size}", plural(rec.size, "чек отсканирован", "чека отсканировано", "чеков отсканировано"),
                if (known > 0) "В них $known ${plural(known, "известный товар", "известных товара", "известных товаров")}." else "Каждый чек — точнее учёт по товарам.")
        }

        // кофе
        val coffee = exp.filter { o ->
            val names = listOfNotNull(byId[o.categoryId]?.name, o.comment).joinToString(" ").lowercase()
            COFFEE.any { it in names }
        }
        if (coffee.size >= 5) out += Card("coffee", "Кофе", "${coffee.size}", plural(coffee.size, "покупка кофе", "покупки кофе", "покупок кофе"),
            "На кофе ушло ${fmt(coffee.sumOf { it.amountBase })}.")
        return out
    }

    fun plural(n: Int, one: String, few: String, many: String): String {
        val m10 = n % 10; val m100 = n % 100
        return when { m10 == 1 && m100 != 11 -> one; m10 in 2..4 && m100 !in 12..14 -> few; else -> many }
    }
}
