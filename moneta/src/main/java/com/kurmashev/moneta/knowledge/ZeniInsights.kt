package com.kurmashev.moneta.knowledge

import com.kurmashev.moneta.data.BudgetState
import com.kurmashev.moneta.data.CategoryEntity
import com.kurmashev.moneta.data.OpType
import com.kurmashev.moneta.data.OperationEntity
import com.kurmashev.moneta.data.PeriodType
import com.kurmashev.moneta.data.ReceiptEntity
import com.kurmashev.moneta.data.Recurring
import com.kurmashev.moneta.data.RecurringEntity
import com.kurmashev.moneta.data.range
import com.kurmashev.moneta.data.rootMap
import com.kurmashev.moneta.data.startOfDay
import java.util.Calendar
import kotlin.math.abs

/*
 * ZENI Insights (ТЗ INSIGHT-001). Все показатели считаются на телефоне по вашим записям, без Gemini и без отправки данных.
 * У каждого наблюдения есть период, исходные данные, способ расчёта и список операций, из которых оно получено.
 * Пороги нужны, чтобы не показывать «наблюдения» по двум-трём случайным покупкам. Выводов о том, хорошо это или плохо, нет.
 */
object ZeniInsights {
    enum class Kind { CATEGORY_CHANGE, CATEGORY_SHARE, AVG_PURCHASE, PRICE_CHANGE, RECURRING, BUDGET, WEEKDAY }

    data class Insight(
        val id: String, val kind: Kind, val title: String, val text: String,
        val period: String, val source: String, val method: String,
        val opIds: List<String>, val value: Double = 0.0, val currency: String? = null
    )

    const val DAY = 86_400_000L
    private val WD = arrayOf("", "воскресеньям", "понедельникам", "вторникам", "средам", "четвергам", "пятницам", "субботам")

    private fun pct(now: Double, before: Double) = if (before > 0) Math.round((now - before) / before * 100).toInt() else null
    private fun expenses(ops: List<OperationEntity>, from: Long, to: Long) =
        ops.filter { !it.deleted && it.type == OpType.EXPENSE && it.date >= from && it.date < to }

    /** Траты поездки разовые: в сравнениях «до и после» и по дням недели их нет, иначе билеты и отель исказят среднее */
    private fun routine(l: List<OperationEntity>) = l.filter { it.tripId == null }

    /**
     * Периоды сопоставимы, только если в обоих записано примерно одинаково: числа операций различаются не больше чем вдвое
     * и в каждом есть записи хотя бы в 10 днях. Иначе разница покажет пробел в учёте (или импорт), а не изменение трат.
     */
    fun comparable(a: List<OperationEntity>, b: List<OperationEntity>): Boolean {
        if (a.size < 10 || b.size < 10) return false
        if (a.size > b.size * 2 || b.size > a.size * 2) return false
        return a.map { startOfDay(it.date) }.toSet().size >= 10 && b.map { startOfDay(it.date) }.toSet().size >= 10
    }

    fun build(
        ops: List<OperationEntity>, cats: List<CategoryEntity>, base: String, now: Long,
        receipts: List<ReceiptEntity> = emptyList(), products: List<KnProduct> = emptyList(),
        budgets: List<BudgetState> = emptyList(), recurring: List<RecurringEntity> = emptyList(),
        money: (Double, String) -> String = { v, c -> "%.2f %s".format(v, c) }
    ): List<Insight> {
        val out = mutableListOf<Insight>()
        val today = startOfDay(now)
        val end = today + DAY
        val a = end - 30 * DAY; val b = a - 30 * DAY
        val cur = expenses(ops, a, end); val prev = expenses(ops, b, a)
        val curR = routine(cur); val prevR = routine(prev)
        val same = comparable(curR, prevR)
        val root = rootMap(cats); val byId = cats.associateBy { it.id }
        fun rootOf(o: OperationEntity) = root[o.categoryId] ?: o.categoryId
        fun name(id: String) = byId[id]?.name ?: "Без категории"
        val period30 = "последние 30 дней и 30 дней до них"
        val src30 = "расходы ${curR.size} и ${prevR.size} операций в основной валюте ($base); переводы между счетами и траты поездок не входят"

        // 1. Изменение расходов категории к сопоставимому периоду
        if (same) {
            val sa = curR.groupBy(::rootOf).mapValues { e -> e.value.sumOf { it.amountBase } }
            val sb = prevR.groupBy(::rootOf).mapValues { e -> e.value.sumOf { it.amountBase } }
            val total = maxOf(sa.values.sum(), sb.values.sum())
            (sa.keys + sb.keys).mapNotNull { k ->
                val x = sa[k] ?: 0.0; val y = sb[k] ?: 0.0
                val p = pct(x, y) ?: return@mapNotNull null
                val n = prevR.count { rootOf(it) == k }
                if (n < 3 || abs(p) < 25 || abs(x - y) < total * 0.05) null else Triple(k, p, x - y)
            }.maxByOrNull { abs(it.third) }?.let { (k, p, d) ->
                out += Insight("cat-change-$k", Kind.CATEGORY_CHANGE,
                    "«${name(k)}»: ${if (p > 0) "больше" else "меньше"} на ${abs(p)} %",
                    "За последние 30 дней на «${name(k)}» ушло ${money(sa[k] ?: 0.0, base)}, за 30 дней до этого — ${money(sb[k] ?: 0.0, base)}.",
                    period30, src30, "сумма расходов категории вместе с подкатегориями; изменение = (сейчас − раньше) / раньше",
                    (curR + prevR).filter { rootOf(it) == k }.sortedByDescending { it.date }.map { it.id }, d, base)
            }
        }

        // 2. Большая доля одной категории
        if (cur.size >= 10) {
            val total = cur.sumOf { it.amountBase }
            if (total > 0) cur.groupBy(::rootOf).mapValues { e -> e.value.sumOf { it.amountBase } }.maxByOrNull { it.value }?.let { (k, v) ->
                val share = Math.round(v / total * 100).toInt()
                if (share >= 35) out += Insight("cat-share-$k", Kind.CATEGORY_SHARE, "«${name(k)}» — $share % расходов",
                    "Из ${money(total, base)} расходов за 30 дней на «${name(k)}» пришлось ${money(v, base)}.",
                    "последние 30 дней", "расходы ${cur.size} операций в основной валюте ($base)",
                    "доля = расходы категории / все расходы за период", cur.filter { rootOf(it) == k }.sortedByDescending { it.date }.map { it.id },
                    share.toDouble(), base)
            }
        }

        // 3. Средний размер покупки
        val pa = curR.filter { it.amount > 0 }; val pb = prevR.filter { it.amount > 0 }
        if (same && comparable(pa, pb)) {
            val ma = pa.sumOf { it.amountBase } / pa.size; val mb = pb.sumOf { it.amountBase } / pb.size
            val p = pct(ma, mb)
            if (p != null && abs(p) >= 20) out += Insight("avg-purchase", Kind.AVG_PURCHASE,
                "Средняя покупка ${if (p > 0) "выросла" else "уменьшилась"} на ${abs(p)} %",
                "Сейчас в среднем ${money(ma, base)} за покупку, раньше ${money(mb, base)}.",
                period30, "покупок ${pa.size} и ${pb.size}; учитываются только расходы, без трат поездок",
                "средняя = сумма покупок / их число", pa.sortedByDescending { it.date }.map { it.id }, p.toDouble(), base)
        }

        // 4. Изменение цены товара (по чекам, в одной валюте, без пересчёта)
        if (products.isNotEmpty() && receipts.isNotEmpty()) {
            val from = now - 180 * DAY
            products.filter { !it.deleted }.mapNotNull { p ->
                val pr = ZeniCollection.prices(p, receipts).filter { it.date >= from }
                val cur0 = pr.groupBy { it.currency }.maxByOrNull { it.value.size } ?: return@mapNotNull null
                val l = cur0.value.sortedBy { it.date }
                if (l.size < 3) return@mapNotNull null
                val first = l.first().price; val last = l.last().price
                val pc = pct(last, first) ?: return@mapNotNull null
                if (abs(pc) < 10) null else Triple(p, l, pc)
            }.maxByOrNull { abs(it.third) }?.let { (p, l, pc) ->
                val c = l.last().currency
                out += Insight("price-${p.id}", Kind.PRICE_CHANGE,
                    "${ZeniCollection.title(p)}: ${if (pc > 0) "подорожал" else "подешевел"} на ${abs(pc)} %",
                    "Первая цена за полгода ${money(l.first().price, c)}, последняя ${money(l.last().price, c)}.",
                    "последние 180 дней", "${l.size} покупок по чекам в $c",
                    "сравнение первой и последней цены за штуку в одной валюте; другие валюты не пересчитываются",
                    l.map { it.receiptId }.toSet().let { ids -> ops.filter { !it.deleted && it.receiptId in ids }.sortedByDescending { it.date }.map { it.id } },
                    pc.toDouble(), c)
            }
        }

        // 5. Повторяющийся платёж, которого нет в «Регулярных платежах»
        Recurring.suggest(ops.filter { !it.deleted && it.type == OpType.EXPENSE }, recurring, now).firstOrNull()?.let { s ->
            val related = ops.filter { !it.deleted && it.type == s.type && it.comment.trim().equals(s.name, true) && it.date >= now - 183 * DAY }
            out += Insight("rec-${s.name.lowercase()}", Kind.RECURRING, "Похоже на регулярный платёж: «${s.name}»",
                "Около ${money(s.amount, s.currency)} примерно ${s.day}-го числа, в трёх и более месяцах. Его можно добавить в «Регулярные платежи».",
                "последние 6 месяцев", "${related.size} операций с этим комментарием",
                "одинаковый комментарий в 3+ разных месяцах, суммы в пределах 15 % от средней", related.sortedByDescending { it.date }.map { it.id },
                s.amount, s.currency)
        }

        // 6. Бюджет (в том числе бюджет поездки) близок к лимиту
        budgets.filter { !it.budget.deleted && it.budget.amount > 0 && it.ratio >= 0.8 }.maxByOrNull { it.ratio }?.let { st ->
            val b = st.budget
            val list = if (b.tripId != null) ops.filter { !it.deleted && it.tripId == b.tripId && it.type == OpType.EXPENSE }
            else {
                val r = range(PeriodType.MONTH, 0, Calendar.getInstance().apply { timeInMillis = now })
                expenses(ops, r.from, r.to)
            }.filter { b.categoryId == null || rootOf(it) == b.categoryId }
            val p = Math.round(st.ratio * 100).toInt()
            out += Insight("budget-${b.id}", Kind.BUDGET, "«${st.title}»: использовано $p % бюджета",
                "Потрачено ${money(st.spent, b.currency)} из ${money(b.amount, b.currency)}, осталось ${money(maxOf(0.0, st.left), b.currency)}.",
                if (b.tripId != null) "вся поездка" else "текущий месяц", "${list.size} операций",
                "как на экране «Бюджеты»: траты в валюте бюджета берутся как есть, остальные — по последнему курсу", list.sortedByDescending { it.date }.map { it.id },
                st.ratio, b.currency)
        }

        // 7. Распределение по дням недели
        val w = routine(expenses(ops, end - 91 * DAY, end)).filter { it.amount > 0 }
        val days = w.map { startOfDay(it.date) }.toSet().size
        // все 13 недель должны быть в истории: если учёт начат позже, деление на 13 занизит средние
        val since = ops.filter { !it.deleted }.minOfOrNull { it.date } ?: end
        if (w.size >= 30 && days >= 20 && since < end - 91 * DAY) {
            val byWd = w.groupBy { Calendar.getInstance().apply { timeInMillis = it.date }.get(Calendar.DAY_OF_WEEK) }
                .mapValues { e -> e.value.sumOf { it.amountBase } / 13.0 }
            val avg = byWd.values.sum() / 7.0
            byWd.maxByOrNull { it.value }?.let { (wd, v) ->
                if (avg > 0 && v >= avg * 1.4) out += Insight("weekday-$wd", Kind.WEEKDAY,
                    "Больше всего тратится по ${WD[wd]}",
                    "В среднем ${money(v, base)} в такой день недели при ${money(avg, base)} в среднем за день.",
                    "последние 13 недель", "${w.size} покупок в основной валюте ($base), без трат поездок",
                    "сумма расходов по дню недели / 13 недель", w.filter { Calendar.getInstance().apply { timeInMillis = it.date }.get(Calendar.DAY_OF_WEEK) == wd }
                        .sortedByDescending { it.date }.map { it.id }, v, base)
            }
        }
        return out
    }
}
