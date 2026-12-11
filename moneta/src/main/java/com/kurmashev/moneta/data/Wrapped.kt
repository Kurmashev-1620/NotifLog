package com.kurmashev.moneta.data

import java.util.Calendar

/**
 * ZENI Wrapped — итоги года карточками. Только по реальным записям; карточка, для которой мало данных, не показывается.
 * Ничего не придумывается: нет повода — нет карточки.
 */
object Wrapped {
    data class Card(val id: String, val label: String, val value: String, val title: String, val note: String)

    fun years(ops: List<OperationEntity>): List<Int> =
        ops.filter { !it.deleted }.map { Calendar.getInstance().apply { timeInMillis = it.date }.get(Calendar.YEAR) }.distinct().sortedDescending()

    private fun yearRange(y: Int): Pair<Long, Long> {
        val c = Calendar.getInstance().apply { clear(); set(y, 0, 1) }
        val a = c.timeInMillis; c.add(Calendar.YEAR, 1)
        return a to c.timeInMillis
    }

    private val COFFEE = listOf("кофе", "coffee", "кофейн", "латте", "капучино", "starbucks")

    fun cards(
        year: Int, ops: List<OperationEntity>, cats: List<CategoryEntity>, receipts: List<ReceiptEntity>, trips: List<TripEntity>,
        fmt: (Double) -> String
    ): List<Card> {
        val (from, to) = yearRange(year)
        val list = ops.filter { !it.deleted && it.date >= from && it.date < to }
        if (list.isEmpty()) return emptyList()
        val exp = list.filter { it.type == OpType.EXPENSE }
        val byId = cats.associateBy { it.id }; val roots = rootMap(cats)
        val out = mutableListOf<Card>()
        val days = list.map { startOfDay(it.date) }.toSet().size
        val spent = exp.sumOf { it.amountBase }; val earned = list.filter { it.type == OpType.INCOME }.sumOf { it.amountBase }
        out += Card("year", "Твой $year год", "${list.size}", "операций записано",
            "Записи в $days ${plural(days, "дне", "днях", "днях")}. Расходы: ${fmt(spent)}" + (if (earned > 0) ", доходы: ${fmt(earned)}." else "."))

        // любимое место: продавец из чеков или повторяющийся комментарий, не меньше 5 покупок
        val rec = receipts.filter { !it.deleted && it.status == ReceiptStatus.CONFIRMED && it.date >= from && it.date < to }
        val placeByReceipt = rec.filter { it.store.isNotBlank() }.groupBy { it.store.trim().lowercase() }.maxByOrNull { it.value.size }
        val placeByComment = exp.filter { it.comment.isNotBlank() }.groupBy { it.comment.trim().lowercase() }.maxByOrNull { it.value.size }
        when {
            placeByReceipt != null && placeByReceipt.value.size >= 5 && placeByReceipt.value.size >= (placeByComment?.value?.size ?: 0) ->
                out += Card("place", "Любимое место", "${placeByReceipt.value.size}", "чеков из «${placeByReceipt.value.first().store.trim()}»",
                    "Самое частое место по чекам за год.")
            placeByComment != null && placeByComment.value.size >= 5 ->
                out += Card("place", "Любимое место", "${placeByComment.value.size}", "покупок «${placeByComment.value.first().comment.trim()}»",
                    "На это ушло ${fmt(placeByComment.value.sumOf { it.amountBase })}.")
        }

        // главная категория
        val catSums = exp.groupBy { roots[it.categoryId] ?: it.categoryId }.mapValues { e -> e.value.sumOf { it.amountBase } }.filter { it.value > 0 }
        if (catSums.size >= 2 && spent > 0) {
            val top = catSums.maxBy { it.value }
            val share = Math.round(top.value / catSums.values.sum() * 100)
            out += Card("category", "Главная категория", "$share %", "расходов — «${byId[top.key]?.name ?: "Без категории"}»", "Это ${fmt(top.value)} за год.")
        }

        // месяцы: нужно хотя бы 3 месяца с расходами
        val months = exp.groupBy { Calendar.getInstance().apply { timeInMillis = it.date }.get(Calendar.MONTH) }
            .mapValues { e -> e.value.sumOf { it.amountBase } }.filter { it.value > 0 }
        if (months.size >= 3) {
            val hi = months.maxBy { it.value }; val lo = months.minBy { it.value }
            out += Card("months", "Самый дорогой месяц", Daily.monthTitle(year, hi.key).substringBefore(" "), "расходы ${fmt(hi.value)}",
                "Самый спокойный — ${Daily.monthTitle(year, lo.key).substringBefore(" ").lowercase()}: ${fmt(lo.value)}.")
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
        if (rec.size >= 3) out += Card("receipts", "Чеки", "${rec.size}", plural(rec.size, "чек отсканирован", "чека отсканировано", "чеков отсканировано"),
            "Каждый чек — точнее учёт по товарам.")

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
