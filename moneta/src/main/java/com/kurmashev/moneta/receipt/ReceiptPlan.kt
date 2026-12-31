package com.kurmashev.moneta.receipt

import kotlin.math.abs

/*
 * Как чек превращается в записи (ZENI-010/013). Это только раскладка суммы — без базы и Android,
 * поэтому проверяется тестами.
 *
 * Инвариант: сумма всех строк ровно равна итогу чека (до копейки). Скидки, налоги и округление
 * распределяются пропорционально, копеечный остаток — в самую крупную строку.
 * Одна покупка = одно списание со счёта, сколько бы строк ни показывалось.
 */
object ReceiptPlan {

    enum class Mode(val title: String) {
        ONE("Одной операцией"), CATEGORIES("По категориям"), ITEMS("По товарам");
        companion object { fun of(s: String?) = values().firstOrNull { it.name == s } ?: ITEMS }
    }

    /** Строка будущей записи: категория (название), сумма в валюте чека, комментарий, какие позиции чека в неё входят */
    data class Line(val category: String, val amount: Double, val comment: String, val items: List<Int> = emptyList(),
                    /** TRAVEL-001: путешествие записи (null — вне путешествия) */
                    val trip: String? = null)

    /**
     * trips — путешествие каждой позиции (параллельно items; пусто — у всех null). Позиции разных путешествий никогда не
     * смешиваются в одной записи: итог сначала делится между путешествиями пропорционально позициям (в копейках, сумма та же),
     * затем внутри каждого — по выбранному режиму. В режиме «Одной операцией» это даёт по одной записи на путешествие.
     */
    fun build(items: List<ReceiptItem>, total: Double, mode: Mode, store: String, trips: List<String?> = emptyList()): List<Line> {
        if (total <= 0) return emptyList()
        fun tripOf(i: Int) = trips.getOrNull(i)
        val real = items.withIndex().filter { it.value.sum > 0 }
        if (real.isEmpty()) return listOf(Line(items.firstOrNull()?.category ?: "Другое", round2(total), store, items.indices.toList(), tripOf(0)))
        val groups = real.groupBy { tripOf(it.index) }
        if (groups.size <= 1) return plain(real, total, mode, store).map { it.copy(trip = groups.keys.firstOrNull()) }
        val ordered = groups.entries.sortedByDescending { e -> e.value.sumOf { it.value.sum } }
        val amounts = allocate(ordered.map { e -> e.value.sumOf { it.value.sum } }, total)
        return ordered.flatMapIndexed { k, e -> plain(e.value, amounts[k], mode, store).map { it.copy(trip = e.key) } }
    }

    /** Позиции относятся к разным путешествиям (или часть — вне путешествия) */
    fun mixedTrips(items: List<ReceiptItem>, trips: List<String?>): Boolean =
        items.indices.filter { items[it].sum > 0 }.map { trips.getOrNull(it) }.distinct().size > 1

    private fun plain(real: List<IndexedValue<ReceiptItem>>, total: Double, mode: Mode, store: String): List<Line> {
        return when (mode) {
            Mode.ONE -> {
                val main = real.groupBy { it.value.category }.maxByOrNull { e -> e.value.sumOf { it.value.sum } }!!.key
                listOf(Line(main, round2(total), store, real.map { it.index }))
            }
            Mode.CATEGORIES -> {
                val groups = real.groupBy { it.value.category }.entries.sortedByDescending { e -> e.value.sumOf { it.value.sum } }
                val amounts = allocate(groups.map { e -> e.value.sumOf { it.value.sum } }, total)
                groups.mapIndexed { i, e -> Line(e.key, amounts[i], names(e.value.map { it.value }), e.value.map { it.index }) }
            }
            Mode.ITEMS -> {
                val amounts = allocate(real.map { it.value.sum }, total)
                real.mapIndexed { i, it -> Line(it.value.category, amounts[i], itemComment(it.value), listOf(it.index)) }
            }
        }
    }

    fun itemComment(i: ReceiptItem): String {
        val q = if (i.qty > 0 && abs(i.qty - 1.0) > 1e-9) " ×" + (if (i.qty == Math.floor(i.qty)) i.qty.toLong().toString() else i.qty.toString()) else ""
        return (i.name + q).take(80)
    }

    private fun names(list: List<ReceiptItem>) = list.joinToString(", ") { it.name }.let { if (it.length > 80) it.take(78) + "…" else it }

    /**
     * Делит total пропорционально весам, работая в копейках: сумма результата == total точно.
     * Метод наибольших остатков — копейки достаются строкам с самой большой дробной частью.
     */
    fun allocate(weights: List<Double>, total: Double): List<Double> {
        val cents = Math.round(total * 100)
        val sum = weights.sum()
        if (weights.isEmpty()) return emptyList()
        if (sum <= 0) return weights.mapIndexed { i, _ -> if (i == 0) cents / 100.0 else 0.0 }
        val exact = weights.map { it / sum * cents }
        val floor = LongArray(exact.size) { Math.floor(exact[it]).toLong() }
        var rest = cents - floor.sum()
        val order = exact.indices.sortedByDescending { exact[it] - floor[it] }
        var k = 0
        while (rest > 0) { val j = order[k % order.size]; floor[j] = floor[j] + 1L; rest--; k++ }
        while (rest < 0) { val j = order[k % order.size]; floor[j] = floor[j] - 1L; rest++; k++ }
        return floor.map { it / 100.0 }
    }

    /** Расхождение: сумма позиций vs итог чека (скидка, налог, округление или ошибка распознавания) */
    fun mismatch(items: List<ReceiptItem>, total: Double): Double = round2(total - items.sumOf { it.sum })

    fun round2(v: Double) = Math.round(v * 100) / 100.0
}

/*
 * Продавцы (ZENI-008/009). Магазин хранится подкатегорией внутри категории покупки:
 * «Продукты → KC BAZAR», «Кафе → KFC». Чтобы не плодить «Sopura Silk Mills» и «Sopura Silk Mills Ltd.»,
 * сравниваем по нормализованному имени: без регистра, знаков и юридических форм (Ltd, LLC, ТОО, ИП…).
 * Разные по сути названия не объединяем — только одинаковые после такой очистки.
 */
object Merchants {
    private val LEGAL = setOf("ltd", "llc", "limited", "inc", "co", "corp", "plc", "pvt", "gmbh", "too", "тоо", "ооо", "ип", "ао", "зао", "оао", "ao")

    private val NOT_WORD = Regex("[^\\p{L}\\p{N}]+")

    fun norm(name: String): String =
        name.lowercase().replace('ё', 'е')
            .split(NOT_WORD).filter { it.isNotEmpty() && it !in LEGAL }
            .joinToString(" ")

    /** Одно и то же? Только при совпадении очищенных имён (и непустых) */
    fun same(a: String, b: String): Boolean = norm(a).isNotEmpty() && norm(a) == norm(b)

    /** Красивое имя для новой подкатегории: без юридической формы, как на чеке */
    fun display(name: String): String {
        val words = name.trim().split(Regex("\\s+"))
        val kept = words.filter { w -> w.lowercase().trim('.', ',', '"', '«', '»') !in LEGAL }
        return kept.joinToString(" ").trim().trim(',', '.').ifEmpty { name.trim() }.take(40)
    }
}
