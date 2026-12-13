package com.kurmashev.moneta.google

import com.kurmashev.moneta.data.*
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/*
 * Листы-сводки Google Таблицы: «Дашборд», «Обзор», «Бюджеты», «Регулярные».
 * Они только для чтения и целиком пересобираются при каждой синхронизации:
 * значения, оформление и графики. Здесь — чистые функции без сети и Android (их проверяют тесты),
 * а в JSON для Google Sheets их превращает SheetFormat.board().
 */

/** Стили ячеек. Одни и те же для всей таблицы — минималистично: белый фон, тёмный текст, один серый для второстепенного */
enum class St { TITLE, SUBTITLE, SECTION, HEAD, HEAD_R, CARD, CARD_LABEL, CARD_VALUE, CARD_SUB, TOTAL, POS, NEG, WARN, MUTED, NOTE, BOLD }

data class Area(val r0: Int, val r1: Int, val c0: Int, val c1: Int)   // [r0, r1) × [c0, c1)
data class Styled(val a: Area, val st: St)
data class NumFmt(val a: Area, val pattern: String, val type: String = "NUMBER")

/** График: строки [r0, r1) — первая с заголовками; столбец domain — подписи, series — ряды */
data class ChartSpec(
    val kind: String,              // COLUMN | BAR | LINE | PIE (кольцевая, Professional Light)
    val title: String,
    val r0: Int, val r1: Int,
    val domain: Int, val series: List<Int>,
    val colors: List<Long>,
    val row: Int, val col: Int, val width: Int, val height: Int,
    val legend: Boolean = true,
    /** Professional Light: лист-источник данных (null — тот же лист), подписи осей, подписи значений, накопление рядов */
    val sourceSheet: Int? = null, val xTitle: String = "", val yTitle: String = "", val dataLabels: Boolean = false,
    val stacked: Boolean = false, val percent: Boolean = false
)

class Board(val sheetId: Int, val title: String) {
    private val cells = HashMap<Long, Any>()
    val styles = ArrayList<Styled>()
    val formats = ArrayList<NumFmt>()
    val charts = ArrayList<ChartSpec>()
    val merges = ArrayList<Area>()
    val widths = LinkedHashMap<Int, Int>()
    val heights = LinkedHashMap<Int, Int>()
    val hidden = ArrayList<Int>()        // скрытые столбцы (данные для графиков)
    var rows = 0; private set
    var cols = 0; private set
    /** Формулы (пишутся с USER_ENTERED после значений) — Professional Light */
    val formulas = LinkedHashMap<Long, String>()
    /** Строки с ячейками ввода владельца (фильтры): приложение их не очищает и не перезаписывает */
    val inputRows = HashSet<Int>()

    fun formula(r: Int, c: Int, f: String) {
        formulas[r * 1000L + c] = f
        rows = max(rows, r + 1); cols = max(cols, c + 1)
    }

    /** Формулы: (строка, столбец, формула) */
    fun formulaCells(): List<Triple<Int, Int, String>> = formulas.map { (k, f) -> Triple((k / 1000).toInt(), (k % 1000).toInt(), f) }

    /** Диапазоны строк для записи и очистки, без строк ввода: [r0, r1) */
    fun writableRowBlocks(maxRow: Int = rows): List<IntRange> {
        val out = ArrayList<IntRange>(); var start = 0
        for (r in 0..maxRow) if (r == maxRow || r in inputRows) { if (r > start) out += start until r; start = r + 1 }
        return out
    }

    fun put(r: Int, c: Int, v: Any?) {
        if (v == null) return
        cells[r * 1000L + c] = v
        rows = max(rows, r + 1); cols = max(cols, c + 1)
    }

    fun get(r: Int, c: Int): Any? = cells[r * 1000L + c]

    fun style(r0: Int, r1: Int, c0: Int, c1: Int, st: St) { styles += Styled(Area(r0, r1, c0, c1), st) }
    fun fmt(r0: Int, r1: Int, c0: Int, c1: Int, pattern: String, type: String = "NUMBER") { formats += NumFmt(Area(r0, r1, c0, c1), pattern, type) }

    /** Плотная сетка значений от A1 */
    fun values(): List<List<Any>> = (0 until rows).map { r -> (0 until cols).map { c -> cells[r * 1000L + c] ?: "" } }

    // ---------- Готовые блоки ----------

    fun header(title: String, subtitle: String) {
        put(1, 1, title); style(1, 2, 1, 2, St.TITLE); heights[1] = 44
        put(2, 1, subtitle); style(2, 3, 1, 2, St.SUBTITLE)
    }

    fun section(r: Int, c: Int, c1: Int, text: String) {
        put(r, c, text); style(r, r + 1, c, c1, St.SECTION); heights[r] = 30
    }

    fun note(r: Int, c: Int, text: String) { put(r, c, text); style(r, r + 1, c, c + 1, St.NOTE) }

    /**
     * Таблица: заголовок + строки (+ итоговая). formats — номер столбца внутри таблицы → формат чисел.
     * Возвращает номер строки сразу после таблицы.
     */
    fun table(
        r: Int, c: Int, head: List<String>, body: List<List<Any?>>,
        formats: Map<Int, String> = emptyMap(), total: List<Any?>? = null
    ): Int {
        head.forEachIndexed { i, h -> put(r, c + i, h) }
        style(r, r + 1, c, c + 1, St.HEAD)
        if (head.size > 1) style(r, r + 1, c + 1, c + head.size, St.HEAD_R)
        body.forEachIndexed { i, row -> row.forEachIndexed { j, v -> put(r + 1 + i, c + j, v) } }
        var end = r + 1 + body.size
        if (total != null) {
            total.forEachIndexed { j, v -> put(end, c + j, v) }
            style(end, end + 1, c, c + head.size, St.TOTAL)
            end++
        }
        formats.forEach { (j, p) -> fmt(r + 1, end, c + j, c + j + 1, p) }
        // ширина таблицы «держит» сетку, даже если последние ячейки пустые
        cols = max(cols, c + head.size); rows = max(rows, end)
        return end
    }

    /** Карточка с показателем: подпись, крупное число, пояснение. Занимает 2 столбца и 3 строки. */
    fun card(r: Int, c: Int, label: String, value: Any, sub: String, valueFmt: String) {
        put(r, c, label); put(r + 1, c, value); put(r + 2, c, sub)
        for (i in 0..2) merges += Area(r + i, r + i + 1, c, c + 2)
        style(r, r + 3, c, c + 2, St.CARD)
        style(r, r + 1, c, c + 2, St.CARD_LABEL)
        style(r + 1, r + 2, c, c + 2, St.CARD_VALUE)
        style(r + 2, r + 3, c, c + 2, St.CARD_SUB)
        fmt(r + 1, r + 2, c, c + 2, valueFmt)
        heights[r] = 26; heights[r + 1] = 38; heights[r + 2] = 24
    }
}

object Boards {
    const val DASH_ID = 0
    const val OVERVIEW_ID = 7
    const val BUDGETS_ID = 8
    const val RECURRING_ID = 9

    const val OVERVIEW = "Обзор"
    const val BUDGETS = "Бюджеты"
    const val RECURRING = "Регулярные"

    // Цвета (общие для всей таблицы)
    const val INK = 0x111827L
    const val MUTED = 0x6B7280L
    const val LINE = 0xE5E7EBL
    const val SOFT = 0xF5F6F8L
    const val GREEN = 0x15803DL
    const val RED = 0xB91C1CL
    const val AMBER = 0xB45309L
    const val GRAY = 0x9CA3AFL

    private val SHORT = arrayOf("Янв", "Фев", "Мар", "Апр", "Май", "Июн", "Июл", "Авг", "Сен", "Окт", "Ноя", "Дек")
    private val FULL = arrayOf("Январь", "Февраль", "Март", "Апрель", "Май", "Июнь", "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь")

    /** Всё, что нужно сводкам */
    class Input(
        val ops: List<OperationEntity>,
        val transfers: List<TransferEntity>,
        val cats: List<CategoryEntity>,
        val accounts: List<AccountEntity>,
        val balances: Map<String, Double>,
        val rates: List<RateEntity>,
        val budgets: List<BudgetEntity>,
        val recurring: List<RecurringEntity>,
        val trips: List<TripEntity>,
        val receipts: Int,
        val base: String,
        val now: Calendar = Calendar.getInstance(),
        val tz: TimeZone = TimeZone.getDefault()
    ) {
        val sym = symbol(base)
        val money = "#,##0\" $sym\""
        val moneySigned = "+#,##0\" $sym\";[Red]-#,##0\" $sym\";0\" $sym\""
        val byId = cats.associateBy { it.id }
        val root = rootMap(cats)
        fun rootName(cid: String) = byId[root[cid] ?: cid]?.name ?: "Без категории"

        private val cal = Calendar.getInstance()
        fun mkey(ms: Long): Int { cal.timeInMillis = ms; return cal.get(Calendar.YEAR) * 12 + cal.get(Calendar.MONTH) }
        val nowKey = now.get(Calendar.YEAR) * 12 + now.get(Calendar.MONTH)
        fun label(key: Int) = "${SHORT[key % 12]} ${key / 12}"
        fun fullLabel(key: Int) = "${FULL[key % 12]} ${key / 12}"

        val visibleAcc = accounts.filter { !it.hidden }.map { it.id }.toHashSet()
        val inc = HashMap<Int, Double>(); val exp = HashMap<Int, Double>()
        /** Чистый поток по видимым счетам — для восстановления капитала по месяцам */
        val flow = HashMap<Int, Double>()
        init {
            ops.forEach { o ->
                val k = mkey(o.date)
                if (o.type == OpType.INCOME) inc[k] = (inc[k] ?: 0.0) + o.amountBase
                else exp[k] = (exp[k] ?: 0.0) + o.amountBase
                if (o.accountId in visibleAcc) flow[k] = (flow[k] ?: 0.0) + if (o.type == OpType.INCOME) o.amountBase else -o.amountBase
            }
        }
        fun incOf(k: Int) = inc[k] ?: 0.0
        fun expOf(k: Int) = exp[k] ?: 0.0

        fun inBase(a: AccountEntity) = Rates.convertLatest(rates, balances[a.id] ?: 0.0, a.currency, base)
        val total = accounts.filter { !it.hidden }.sumOf { inBase(it) ?: 0.0 }
        /** Накопления: по типу счёта, если владелец его назначил; иначе — как раньше, по значку и названию */
        fun isSaving(a: AccountEntity) = if (a.kind.isNotEmpty()) a.kind in setOf("deposit", "savings", "invest", "crypto") else
            com.kurmashev.moneta.data.IconLook.roleOf(a.icon) in setOf("savings", "invest", "crypto") ||
            a.name.lowercase().let { n -> listOf("депозит", "вклад", "накоп", "сбереж", "invest", "deposit").any { n.contains(it) } }
        val savings = accounts.filter { !it.hidden && isSaving(it) }.sumOf { inBase(it) ?: 0.0 }

        /** Капитал на конец месяца key: сегодняшний минус всё, что пришло/ушло позже (переводы между своими счетами не меняют сумму) */
        fun capitalAt(key: Int): Double = total - flow.filterKeys { it > key }.values.sum()

        val firstKey = ops.minOfOrNull { it.date }?.let { mkey(it) } ?: nowKey
        val years: List<Int> = (firstKey / 12..nowKey / 12).toList().takeLast(7)

        fun monthRange(back: Int) = range(PeriodType.MONTH, -back, now)
        fun expByRoot(from: Long, to: Long) = ops.filter { it.type == OpType.EXPENSE && it.date >= from && it.date < to }
            .groupBy { rootName(it.categoryId) }.mapValues { e -> e.value.sumOf { it.amountBase } }
        fun incByRoot(from: Long, to: Long) = ops.filter { it.type == OpType.INCOME && it.date >= from && it.date < to }
            .groupBy { rootName(it.categoryId) }.mapValues { e -> e.value.sumOf { it.amountBase } }

        fun serial(ms: Long) = SheetRows.msToSerial(startOfDay(ms), tz)
        fun r0(v: Double) = Math.round(v).toDouble()
        fun ratio(a: Double, b: Double): Any = if (b > 0) a / b else ""
        /** «12 345 ₸» — для подписей в карточках */
        fun m0(v: Double): String {
            val f = java.text.DecimalFormat("#,##0", java.text.DecimalFormatSymbols(Locale.US).apply { groupingSeparator = ' ' })
            return "${f.format(Math.round(v))} $sym"
        }
    }

    private const val DATE = "dd.mm.yyyy"
    private const val PCT = "0%"
    private const val NUM = "#,##0"
    private const val NUM_SIGNED = "+#,##0;[Red]-#,##0;0"
    private const val CHANGE = "[Red]▲ 0%;[Green]▼ 0%;0%"   // для расходов рост — плохо (красный)

    private fun stamp(i: Input): String {
        val f = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.US).apply { timeZone = i.tz }
        return "Обновлено ${f.format(Date(i.now.timeInMillis))} · все суммы в ${i.base} ${i.sym}, по последнему курсу"
    }

    /** Полоска заполнения бюджета: ▰▰▰▱▱ */
    fun bar(ratio: Double, n: Int = 10): String {
        val k = (ratio.coerceIn(0.0, 1.0) * n).roundToInt()
        return "▰".repeat(k) + "▱".repeat(n - k)
    }

    // ======================= Дашборд =======================

    fun dashboard(i: Input): Board {
        val b = Board(DASH_ID, SheetRows.DASH)
        val L = 1; val R = 8
        b.widths[0] = 24; b.widths[L] = 170; (2..6).forEach { b.widths[it] = 104 }
        b.widths[7] = 28; b.widths[R] = 170; (9..13).forEach { b.widths[it] = 104 }
        b.header("ZENI", stamp(i))

        val m = i.monthRange(0); val pm = i.monthRange(1)
        val mInc = i.incOf(i.nowKey); val mExp = i.expOf(i.nowKey)
        val pInc = i.incOf(i.nowKey - 1); val pExp = i.expOf(i.nowKey - 1)
        val dayOfMonth = i.now.get(Calendar.DAY_OF_MONTH)
        val daysInMonth = i.now.getActualMaximum(Calendar.DAY_OF_MONTH)
        val perDay = mExp / dayOfMonth
        val month = i.fullLabel(i.nowKey)

        fun pctText(a: Double, b0: Double) = if (b0 > 0) {
            val p = ((a - b0) / b0 * 100).roundToInt(); if (p >= 0) "▲ $p%" else "▼ ${-p}%"
        } else "—"
        fun m0(v: Double) = i.m0(v)

        b.card(4, 1, "Капитал", i.r0(i.total), "за месяц ${if (mInc - mExp >= 0) "+" else "−"}${m0(abs(mInc - mExp))}", i.money)
        b.card(4, 3, "Доходы · ${SHORT[i.nowKey % 12].lowercase()}", i.r0(mInc), "прошлый месяц ${m0(pInc)}", i.money)
        // сравниваем с тем же числом прошлого месяца, иначе в начале месяца всегда «▼ 100%»
        val sameDays = i.ops.filter { it.type == OpType.EXPENSE && it.date >= pm.from && it.date < pm.from + (i.now.timeInMillis - m.from) }
            .sumOf { it.amountBase }
        b.card(4, 5, "Расходы · ${SHORT[i.nowKey % 12].lowercase()}", i.r0(mExp), "${pctText(mExp, sameDays)} к тем же дням прошлого", i.money)
        b.card(4, 8, "Сбережения · ${SHORT[i.nowKey % 12].lowercase()}", i.r0(mInc - mExp),
            if (mInc > 0) "норма сбережений ${((mInc - mExp) / mInc * 100).roundToInt()}%" else "доходов пока не было", i.moneySigned)
        b.card(4, 10, "Тратите в день", i.r0(perDay), "прогноз на месяц ${m0(perDay * daysInMonth)}", i.money)
        b.card(4, 12, "Накопления", i.r0(i.savings),
            if (i.total > 0) "${(i.savings / i.total * 100).roundToInt()}% капитала" else "депозиты и инвестиции", i.money)

        // ---- второй ряд показателей: только факты из данных ----
        val mOps = i.ops.filter { it.date >= m.from && it.date < m.to }
        val pOps = i.ops.count { it.date >= pm.from && it.date < pm.to }
        val mTr = i.transfers.count { it.date >= m.from && it.date < m.to }
        val active = i.accounts.size
        b.card(8, 1, "Операций · ${SHORT[i.nowKey % 12].lowercase()}", mOps.size.toDouble(), "прошлый месяц $pOps", "0")
        b.card(8, 3, "Переводов · ${SHORT[i.nowKey % 12].lowercase()}", mTr.toDouble(), "между своими счетами", "0")
        b.card(8, 5, "Чеков", i.receipts.toDouble(), "сохранено в приложении", "0")
        b.card(8, 8, "Активных счетов", active.toDouble(), "в итоге: ${i.accounts.count { !it.hidden }}", "0")
        val net = mInc - mExp; val pNet = pInc - pExp
        b.card(8, 10, "Поток к прошлому месяцу", i.r0(net - pNet), "прошлый месяц ${if (pNet >= 0) "+" else "−"}${m0(abs(pNet))}", i.moneySigned)
        b.card(8, 12, "Без курса", i.accounts.count { !it.hidden && i.inBase(it) == null && (i.balances[it.id] ?: 0.0) != 0.0 }.toDouble(),
            "счетов не вошло в капитал", "0")

        // ---- 12 месяцев ----
        var r = 13
        b.section(r, L, L + 6, "Доходы и расходы · 12 месяцев")
        b.section(r, R, R + 6, "Динамика")
        val keys = (11 downTo 0).map { i.nowKey - it }
        val monthRows = keys.map { k ->
            listOf<Any?>(i.label(k), i.r0(i.incOf(k)), i.r0(i.expOf(k)), i.r0(i.incOf(k) - i.expOf(k)),
                i.ratio(i.incOf(k) - i.expOf(k), i.incOf(k)), i.r0(i.capitalAt(k)))
        }
        val sInc = keys.sumOf { i.incOf(it) }; val sExp = keys.sumOf { i.expOf(it) }
        val tStart = r + 1
        val tEnd = b.table(tStart, L, listOf("Месяц", "Доходы", "Расходы", "Сбережения", "Норма", "Капитал"), monthRows,
            mapOf(1 to NUM, 2 to NUM, 3 to NUM_SIGNED, 4 to PCT, 5 to NUM),
            listOf("Итого за год", i.r0(sInc), i.r0(sExp), i.r0(sInc - sExp), i.ratio(sInc - sExp, sInc), ""))
        b.style(tStart + 1, tEnd - 1, L + 1, L + 2, St.POS)
        b.charts += ChartSpec("COLUMN", "Доходы (зелёный) и расходы (красный)", tStart, tStart + 13, L, listOf(L + 1, L + 2), listOf(GREEN, RED),
            tStart, R, 170 + 5 * 104, 13 * 21 + 30)
        r = tEnd + 2

        // ---- счета по типам | капитал ----
        b.section(r, L, L + 6, "Счета по типам")
        b.section(r, R, R + 6, "Капитал · 12 месяцев")
        val byKind = i.accounts.filter { !it.hidden }.groupBy { if (AccountKind.known(it.kind)) it.kind else AccountKind.NONE }
            .map { (k, l) -> Triple(AccountKind.label(k), l.size, l.sumOf { a -> i.inBase(a) ?: 0.0 }) }.sortedByDescending { it.third }
        val kEnd = b.table(r + 1, L, listOf("Тип", "Счетов", "В ${i.sym}", "Доля"),
            byKind.map { (n, c, v) -> listOf<Any?>(n, c, i.r0(v), i.ratio(v, i.total)) },
            mapOf(2 to NUM_SIGNED, 3 to PCT), listOf("Итого", byKind.sumOf { it.second }, i.r0(i.total), 1.0))
        if (i.accounts.none { it.kind.isNotEmpty() }) b.note(kEnd, L, "Типы счетов назначаются в приложении: счёт → карандаш → «Тип счёта»")
        b.charts += ChartSpec("LINE", "Капитал на конец месяца", tStart, tStart + 13, L, listOf(L + 5), listOf(INK),
            r + 1, R, 170 + 5 * 104, 260, legend = false)
        r = max(kEnd + 1, r + 14) + 1

        // ---- по валютам | последние операции ----
        b.section(r, L, L + 6, "По валютам")
        b.section(r, R, R + 6, "Последние операции")
        val byCur = i.accounts.filter { !it.hidden }.groupBy { it.currency }.map { (c, l) ->
            val native = l.sumOf { i.balances[it.id] ?: 0.0 }
            val inB = l.mapNotNull { i.inBase(it) }.sumOf { it }
            listOf<Any?>(c, native, if (l.all { i.inBase(it) != null }) i.r0(inB) else "нет курса", i.ratio(inB, i.total))
        }.sortedByDescending { (it[2] as? Double) ?: 0.0 }
        val curEnd = b.table(r + 1, L, listOf("Валюта", "Остаток", "В ${i.sym}", "Доля"), byCur,
            mapOf(1 to "#,##0.00;-#,##0.00", 2 to NUM_SIGNED, 3 to PCT))
        val accName0 = i.accounts.associate { it.id to it.name }
        val recent = i.ops.sortedByDescending { it.date }.take(12)
        val recEnd0 = if (recent.isEmpty()) { b.note(r + 1, R, "Операций пока нет"); r + 2 }
        else b.table(r + 1, R, listOf("Дата", "Категория", "Счёт", "Сумма", "Валюта"),
            recent.map { o -> listOf<Any?>(i.serial(o.date), i.byId[o.categoryId]?.let { c -> fullName(c, i.cats) } ?: "",
                accName0[o.accountId] ?: "", if (o.type == OpType.INCOME) o.amount else -o.amount, o.currency) },
            mapOf(0 to DATE, 3 to "+#,##0.00;[Red]-#,##0.00"))
        r = max(curEnd, recEnd0) + 2

        // ---- категории месяца ----
        b.section(r, L, L + 6, "Расходы · $month")
        b.section(r, R, R + 6, "Структура расходов")
        val cur = i.expByRoot(m.from, m.to)
        val prev = i.expByRoot(pm.from, pm.to)
        val y = i.monthRange(11)
        val avg = i.expByRoot(y.from, m.to).mapValues { it.value / 12 }
        val sorted = cur.entries.sortedByDescending { it.value }
        val top = sorted.take(12)
        val rest = sorted.drop(12)
        val catRows = top.map { (n, v) ->
            listOf<Any?>(n, i.r0(v), i.ratio(v, mExp), i.r0(prev[n] ?: 0.0),
                (prev[n] ?: 0.0).let { p -> if (p > 0) (v - p) / p else "новое" }, i.r0(avg[n] ?: 0.0))
        } + if (rest.isNotEmpty()) listOf(listOf<Any?>("Остальное (${rest.size})", i.r0(rest.sumOf { it.value }),
            i.ratio(rest.sumOf { it.value }, mExp), "", "", "")) else emptyList()
        val cStart = r + 1
        val cEnd = if (catRows.isEmpty()) { b.note(cStart, L, "В этом месяце расходов ещё не было"); cStart + 1 }
        else b.table(cStart, L, listOf("Категория", "Сумма", "Доля", "Прошлый мес.", "Изменение", "Среднее в мес."), catRows,
            mapOf(1 to NUM, 2 to PCT, 3 to NUM, 4 to CHANGE, 5 to NUM),
            listOf("Итого", i.r0(mExp), 1.0, i.r0(pExp), if (pExp > 0) (mExp - pExp) / pExp else "", i.r0(avg.values.sum())))
        if (catRows.isNotEmpty()) b.charts += ChartSpec("BAR", "", cStart, cStart + 1 + catRows.size, L, listOf(L + 1), listOf(INK),
            cStart, R, 170 + 5 * 104, max(140, (catRows.size + 1) * 21 + 24), legend = false)
        r = max(cEnd, cStart + 7) + 2

        // ---- крупные траты | бюджеты ----
        b.section(r, L, L + 6, "Крупные траты · $month")
        b.section(r, R, R + 6, "Бюджеты · $month")
        val accName = i.accounts.associate { it.id to it.name }
        val big = i.ops.filter { it.type == OpType.EXPENSE && it.date >= m.from && it.date < m.to }
            .sortedByDescending { it.amountBase }.take(10)
        val bigEnd = if (big.isEmpty()) { b.note(r + 1, L, "Пока пусто"); r + 2 }
        else b.table(r + 1, L, listOf("Дата", "Категория", "Сумма", "Счёт", "Комментарий"),
            big.map { listOf<Any?>(i.serial(it.date), i.byId[it.categoryId]?.let { c -> fullName(c, i.cats) } ?: "", i.r0(it.amountBase),
                accName[it.accountId] ?: "", it.comment.ifBlank { it.tags }) },
            mapOf(0 to DATE, 2 to NUM))
        val budEnd = budgetTable(b, i, r + 1, R, compact = true)
        r = max(bigEnd, budEnd) + 2

        // ---- регулярные | счета ----
        b.section(r, L, L + 6, "Ближайшие регулярные платежи")
        b.section(r, R, R + 6, "Счета")
        val rec = i.recurring.sortedBy { it.nextDate }.take(10)
        val recEnd = if (rec.isEmpty()) { b.note(r + 1, L, "Регулярные платежи не заданы — «Ещё → Регулярные» в приложении"); r + 2 }
        else b.table(r + 1, L, listOf("Дата", "Название", "Сумма", "Валюта", "Период"),
            rec.map { listOf<Any?>(i.serial(it.nextDate), it.name, if (it.type == OpType.INCOME) it.amount else -it.amount,
                it.currency, Recurring.periodName(it.period)) },
            mapOf(0 to DATE, 2 to "+#,##0.##;-#,##0.##"))
        val accs = i.accounts.filter { !it.hidden }.map { it to (i.inBase(it) ?: 0.0) }.sortedByDescending { it.second }
        val shown = accs.take(12)
        val accRows = shown.map { (a, v) -> listOf<Any?>(a.name, (i.balances[a.id] ?: 0.0), a.currency, i.r0(v), i.ratio(v, i.total)) } +
            if (accs.size > 12) listOf(listOf<Any?>("Остальные (${accs.size - 12})", "", "", i.r0(accs.drop(12).sumOf { it.second }), "")) else emptyList()
        val accEnd = b.table(r + 1, R, listOf("Счёт", "Баланс", "Валюта", "В ${i.sym}", "Доля"), accRows,
            mapOf(1 to "#,##0.00;-#,##0.00", 3 to NUM_SIGNED, 4 to PCT), listOf("Итого", "", "", i.r0(i.total), 1.0))
        r = max(recEnd, accEnd) + 2

        // ---- где тратите | доходы ----
        b.section(r, L, L + 6, "Где тратите больше всего · $month")
        b.section(r, R, R + 6, "Доходы · $month")
        val places = Analytics.merchants(i.ops, m.from, m.to, 10)
        val plEnd = if (places.isEmpty()) { b.note(r + 1, L, "Места берутся из комментариев к тратам"); r + 2 }
        else b.table(r + 1, L, listOf("Место", "Сумма", "Покупок", "Средний чек"),
            places.map { listOf<Any?>(it.name, i.r0(it.sum), it.count, i.r0(it.sum / it.count)) }, mapOf(1 to NUM, 3 to NUM))
        val incs = i.incByRoot(m.from, m.to).entries.sortedByDescending { it.value }
        val incEnd = if (incs.isEmpty()) { b.note(r + 1, R, "Доходов в этом месяце ещё не было"); r + 2 }
        else b.table(r + 1, R, listOf("Источник", "Сумма", "Доля", "Прошлый мес."),
            incs.map { (n, v) -> listOf<Any?>(n, i.r0(v), i.ratio(v, mInc), i.r0(i.incByRoot(pm.from, pm.to)[n] ?: 0.0)) },
            mapOf(1 to NUM, 2 to PCT, 3 to NUM), listOf("Итого", i.r0(mInc), 1.0, i.r0(pInc)))
        r = max(plEnd, incEnd) + 1
        b.note(r, L, "Лист пересобирается при каждой синхронизации — правки здесь не сохранятся. Данные правьте на листах «Операции», «Переводы», «Счета», «Категории».")
        return b
    }

    /** Таблица бюджетов (на дашборде — компактная). Возвращает строку после неё. */
    private fun budgetTable(b: Board, i: Input, r: Int, c: Int, compact: Boolean): Int {
        val states = Budgets.states(i.budgets, i.ops, i.cats, i.trips, i.rates, i.base)
            .filter { !compact || it.budget.tripId == null || i.trips.any { t -> t.id == it.budget.tripId && t.end == null } }
            .sortedByDescending { it.ratio }
        if (states.isEmpty()) { b.note(r, c, "Бюджеты не заданы — «Ещё → Бюджеты» в приложении"); return r + 1 }
        fun name(s: BudgetState) = s.title + if (s.budget.currency != i.base) " (${s.budget.currency})" else ""
        val end = if (compact) b.table(r, c, listOf("Бюджет", "Лимит", "Потрачено", "Осталось", "%", "Шкала"),
            states.map { s -> listOf<Any?>(name(s), i.r0(s.budget.amount), i.r0(s.spent), i.r0(s.left), s.ratio, bar(s.ratio)) },
            mapOf(1 to NUM, 2 to NUM, 3 to NUM_SIGNED, 4 to PCT))
        else b.table(r, c, listOf("Бюджет", "На что", "Лимит", "Валюта", "Потрачено", "Осталось", "%", "Шкала"),
            states.map { s -> listOf<Any?>(name(s), if (s.budget.tripId != null) "поездка" else "месяц",
                s.budget.amount, s.budget.currency, i.r0(s.spent), i.r0(s.left), s.ratio, bar(s.ratio)) },
            mapOf(2 to NUM, 4 to NUM, 5 to NUM_SIGNED, 6 to PCT))
        val barCol = c + if (compact) 5 else 7
        states.forEachIndexed { k, s ->
            val st = when { s.ratio > 1 -> St.NEG; s.ratio >= 0.8 -> St.WARN; else -> St.POS }
            b.style(r + 1 + k, r + 2 + k, barCol, barCol + 1, st)
        }
        return end
    }

    // ======================= Обзор =======================

    fun overview(i: Input): Board {
        val b = Board(OVERVIEW_ID, OVERVIEW)
        b.widths[0] = 24; b.widths[1] = 180; (2..21).forEach { b.widths[it] = 100 }
        b.header("Обзор", stamp(i))

        val allInc = i.inc.values.sum(); val allExp = i.exp.values.sum()
        val y12 = (0..11).map { i.nowKey - it }
        val inc12 = y12.sumOf { i.incOf(it) }; val exp12 = y12.sumOf { i.expOf(it) }
        b.card(4, 1, "Капитал", i.r0(i.total), "на всех счетах, кроме скрытых", i.money)
        b.card(4, 3, "Накопления", i.r0(i.savings), "депозиты, инвестиции, крипта", i.money)
        b.card(4, 5, "На повседневных", i.r0(i.total - i.savings), "карты и наличные", i.money)
        b.card(4, 7, "Доходы за 12 мес.", i.r0(inc12), "в среднем ${i.m0(inc12 / 12)} в мес.", i.money)
        b.card(4, 9, "Расходы за 12 мес.", i.r0(exp12), "в среднем ${i.m0(exp12 / 12)} в мес.", i.money)
        b.card(4, 11, "Норма сбережений", if (inc12 > 0) (inc12 - exp12) / inc12 else 0.0,
            "за 12 месяцев; за всё время ${if (allInc > 0) ((allInc - allExp) / allInc * 100).roundToInt() else 0}%", PCT)

        // ---- Счета ----
        var r = 9
        b.section(r, 1, 7, "Счета")
        b.section(r, 8, 14, "Где лежат деньги")
        fun kind(a: AccountEntity) = when { a.hidden -> "не в итого"; i.isSaving(a) -> "накопления"; else -> "повседневный" }
        val order = mapOf("накопления" to 0, "повседневный" to 1, "не в итого" to 2)
        val all = i.accounts.map { it to (i.inBase(it) ?: 0.0) }
        val empty = all.filter { abs(i.balances[it.first.id] ?: 0.0) < 0.005 }
        val accs = (all - empty.toSet())
            .sortedWith(compareBy<Pair<AccountEntity, Double>> { order[kind(it.first)] }.thenByDescending { it.second })
        val aStart = r + 1
        val aEnd = b.table(aStart, 1, listOf("Счёт", "Тип", "Валюта", "Баланс", "В ${i.sym}", "Доля"),
            accs.map { (a, v) -> listOf<Any?>(a.name, kind(a), a.currency, i.balances[a.id] ?: 0.0, i.r0(v), if (a.hidden) "" else i.ratio(v, i.total)) },
            mapOf(3 to "#,##0.00;-#,##0.00", 4 to NUM_SIGNED, 5 to PCT), listOf("Итого", "", "", "", i.r0(i.total), 1.0)) +
            if (empty.isEmpty()) 0 else 1
        if (empty.isNotEmpty()) b.note(aEnd - 1, 1, "Пустые счета (${empty.size}): " + empty.joinToString(", ") { it.first.name })
        accs.forEachIndexed { k, (a, _) -> if (a.hidden) b.style(aStart + 1 + k, aStart + 2 + k, 1, 7, St.MUTED) }
        val visible = accs.filter { !it.first.hidden }
        if (visible.isNotEmpty()) b.charts += ChartSpec("BAR", "", aStart, aStart + 1 + visible.size, 1, listOf(5), listOf(INK),
            aStart, 8, 6 * 100, max(160, (visible.size + 1) * 21 + 24), legend = false)
        r = max(aEnd, aStart + 9) + 2

        // ---- По годам ----
        b.section(r, 1, 8, "По годам")
        b.section(r, 9, 15, "Доходы и расходы по годам")
        val years = i.years
        val yStart = r + 1
        val yearRows = years.map { y ->
            val ks = (0..11).map { y * 12 + it }.filter { it <= i.nowKey && it >= i.firstKey }
            val yi = ks.sumOf { i.incOf(it) }; val ye = ks.sumOf { i.expOf(it) }
            val n = i.ops.count { o -> i.mkey(o.date) / 12 == y }
            listOf<Any?>(y.toString(), i.r0(yi), i.r0(ye), i.r0(yi - ye), i.ratio(yi - ye, yi), i.r0(ye / max(1, ks.size)), n)
        }
        val yEnd = b.table(yStart, 1, listOf("Год", "Доходы", "Расходы", "Сбережения", "Норма", "Расход в мес.", "Операций"), yearRows,
            mapOf(1 to NUM, 2 to NUM, 3 to NUM_SIGNED, 4 to PCT, 5 to NUM, 6 to NUM),
            listOf("За всё время", i.r0(allInc), i.r0(allExp), i.r0(allInc - allExp), i.ratio(allInc - allExp, allInc),
                i.r0(allExp / max(1, i.nowKey - i.firstKey + 1)), i.ops.size))
        b.charts += ChartSpec("COLUMN", "Доходы (зелёный) и расходы (красный) по годам", yStart, yStart + 1 + years.size, 1, listOf(2, 3), listOf(GREEN, RED),
            yStart, 9, 600, max(200, (years.size + 2) * 21 + 60))
        r = max(yEnd, yStart + 10) + 2

        // ---- Матрицы по месяцам ----
        val w = years.size + 1
        fun matrix(r0: Int, c0: Int, title: String, value: (Int) -> Double?, total: Boolean, fmt: String): Int {
            b.section(r0, c0, c0 + w, title)
            val rows = (0..11).map { m ->
                listOf<Any?>(FULL[m]) + years.map { y -> val k = y * 12 + m; if (k > i.nowKey || k < i.firstKey) "" else value(k)?.let { i.r0(it) } ?: "" }
            }
            val tot = if (total) listOf<Any?>("Итого") + years.map { y ->
                i.r0((0..11).map { y * 12 + it }.filter { it <= i.nowKey && it >= i.firstKey }.sumOf { value(it) ?: 0.0 })
            } else null
            return b.table(r0 + 1, c0, listOf("Месяц") + years.map { it.toString() }, rows,
                (1..years.size).associateWith { fmt }, tot)
        }
        val c2 = 1 + w + 1
        val m1 = max(
            matrix(r, 1, "Доходы по месяцам", { i.incOf(it) }, true, NUM),
            matrix(r, c2, "Расходы по месяцам", { i.expOf(it) }, true, NUM)
        )
        r = m1 + 2
        val m2 = max(
            matrix(r, 1, "Сбережения по месяцам", { i.incOf(it) - i.expOf(it) }, true, NUM_SIGNED),
            matrix(r, c2, "Капитал на конец месяца", { i.capitalAt(it) }, false, NUM)
        )
        r = m2 + 2

        // ---- Капитал: график ----
        b.section(r, 1, 14, "Капитал по месяцам")
        val capKeys = (i.firstKey..i.nowKey).toList()
        val hc = 24 // данные для графика — в скрытых столбцах
        b.hidden += hc; b.hidden += hc + 1
        val capEnd = b.table(r + 1, hc, listOf("Месяц", "Капитал"), capKeys.map { listOf<Any?>(i.label(it), i.r0(i.capitalAt(it))) }, mapOf(1 to NUM))
        b.charts += ChartSpec("LINE", "", r + 1, capEnd, hc, listOf(hc + 1), listOf(INK), r + 1, 1, 180 + 12 * 100, 300, legend = false)
        r += 17

        // ---- Категории по годам ----
        fun byYears(r0: Int, title: String, type: String): Int {
            b.section(r0, 1, 1 + years.size + 3, title)
            val sums = HashMap<String, DoubleArray>()
            i.ops.filter { it.type == type }.forEach { o ->
                val yi = years.indexOf(i.mkey(o.date) / 12); if (yi < 0) return@forEach
                sums.getOrPut(i.rootName(o.categoryId)) { DoubleArray(years.size) }[yi] += o.amountBase
            }
            val all = sums.values.sumOf { it.sum() }
            val rows = sums.entries.sortedByDescending { it.value.sum() }.map { (n, a) ->
                listOf<Any?>(n) + a.map { i.r0(it) } + listOf(i.r0(a.sum()), i.ratio(a.sum(), all))
            }
            if (rows.isEmpty()) { b.note(r0 + 1, 1, "Нет данных"); return r0 + 2 }
            val fm = (1..years.size + 1).associateWith { NUM } + mapOf(years.size + 2 to PCT)
            return b.table(r0 + 1, 1, listOf("Категория") + years.map { it.toString() } + listOf("Всего", "Доля"), rows, fm,
                listOf<Any?>("Итого") + years.indices.map { k -> i.r0(sums.values.sumOf { it[k] }) } + listOf(i.r0(all), 1.0))
        }
        r = byYears(r, "Расходы по категориям и годам", OpType.EXPENSE) + 2
        r = byYears(r, "Доходы по источникам и годам", OpType.INCOME) + 2

        // ---- Накопления ----
        b.section(r, 1, 7, "Накопления")
        val sav = i.accounts.filter { !it.hidden && i.isSaving(it) }.map { it to (i.inBase(it) ?: 0.0) }.sortedByDescending { it.second }
        r = if (sav.isEmpty()) { b.note(r + 1, 1, "Накопительными считаются счета с иконкой копилки, инвестиций или крипты, а также «Депозит…» и «Вклад…»"); r + 3 }
        else b.table(r + 1, 1, listOf("Счёт", "Валюта", "Баланс", "В ${i.sym}", "Доля накоплений", "Доля капитала"),
            sav.map { (a, v) -> listOf<Any?>(a.name, a.currency, i.balances[a.id] ?: 0.0, i.r0(v), i.ratio(v, i.savings), i.ratio(v, i.total)) },
            mapOf(2 to "#,##0.00", 3 to NUM, 4 to PCT, 5 to PCT),
            listOf("Итого", "", "", i.r0(i.savings), 1.0, i.ratio(i.savings, i.total))) + 2

        // ---- Прочее ----
        b.section(r, 1, 4, "Прочее")
        val recExp = i.recurring.filter { it.type == OpType.EXPENSE }
            .sumOf { Rates.convertLatest(i.rates, Recurring.perMonth(it), it.currency, i.base) ?: 0.0 }
        val first = i.ops.minOfOrNull { it.date }
        val facts = listOf(
            listOf<Any?>("Первая запись", first?.let { i.serial(it) } ?: "—"),
            listOf<Any?>("Операций", i.ops.size),
            listOf<Any?>("Переводов между счетами", i.transfers.size),
            listOf<Any?>("Счетов", i.accounts.size),
            listOf<Any?>("Категорий", i.cats.size),
            listOf<Any?>("Поездок", i.trips.size),
            listOf<Any?>("Сканированных чеков", i.receipts),
            listOf<Any?>("Регулярные расходы в месяц, ${i.sym}", i.r0(recExp)),
            listOf<Any?>("Средний расход в день за 12 мес., ${i.sym}", i.r0(exp12 / 365))
        )
        facts.forEachIndexed { k, row -> b.put(r + 1 + k, 1, row[0]); b.put(r + 1 + k, 3, row[1]) }
        b.fmt(r + 1, r + 2, 3, 4, DATE, "DATE"); b.fmt(r + 2, r + 1 + facts.size, 3, 4, NUM)
        b.style(r + 1, r + 1 + facts.size, 1, 2, St.MUTED)
        return b
    }

    // ======================= Бюджеты =======================

    fun budgets(i: Input): Board {
        val b = Board(BUDGETS_ID, BUDGETS)
        b.widths[0] = 24; b.widths[1] = 220; (2..9).forEach { b.widths[it] = 104 }
        b.header("Бюджеты", stamp(i))
        var r = 4
        b.section(r, 1, 9, "Лимиты · ${i.fullLabel(i.nowKey)}")
        r = budgetTable(b, i, r + 1, 1, compact = false) + 2

        val monthly = i.budgets.filter { it.tripId == null }
        if (monthly.isNotEmpty()) {
            b.section(r, 1, 9, "Траты по бюджетам за 6 месяцев, ${i.sym}")
            val keys = (5 downTo 0).map { i.nowKey - it }
            val rows = monthly.map { bu ->
                val title = Budgets.title(bu, i.cats, i.trips)
                listOf<Any?>(title) + keys.map { k ->
                    i.r0(i.ops.filter { o -> o.type == OpType.EXPENSE && i.mkey(o.date) == k &&
                        (bu.categoryId == null || (i.root[o.categoryId] ?: o.categoryId) == bu.categoryId) }.sumOf { it.amountBase })
                } + listOf(i.r0(Rates.convertLatest(i.rates, bu.amount, bu.currency, i.base) ?: bu.amount))
            }
            val start = r + 1
            r = b.table(start, 1, listOf("Бюджет") + keys.map { i.label(it) } + listOf("Лимит"), rows,
                (1..7).associateWith { NUM }) + 1
            // месяцы с превышением — красным
            rows.forEachIndexed { k, row ->
                val lim = row.last() as Double
                for (j in 1..6) if (lim > 0 && ((row[j] as? Double) ?: 0.0) > lim) b.style(start + 1 + k, start + 2 + k, 1 + j, 2 + j, St.NEG)
            }
        }
        b.note(r + 1, 1, "Бюджеты задаются в приложении: «Ещё → Бюджеты». Этот лист только для просмотра.")
        return b
    }

    // ======================= Регулярные =======================

    fun recurring(i: Input): Board {
        val b = Board(RECURRING_ID, RECURRING)
        b.widths[0] = 24; b.widths[1] = 200; (2..10).forEach { b.widths[it] = 110 }
        b.header("Регулярные платежи", stamp(i))
        fun pm(r: RecurringEntity) = Rates.convertLatest(i.rates, Recurring.perMonth(r), r.currency, i.base) ?: 0.0
        val e = i.recurring.filter { it.type == OpType.EXPENSE }.sumOf { pm(it) }
        val n = i.recurring.filter { it.type == OpType.INCOME }.sumOf { pm(it) }
        b.card(4, 1, "Расходы в месяц", i.r0(e), "все регулярные платежи", i.money)
        b.card(4, 3, "Доходы в месяц", i.r0(n), "зарплата и другие", i.money)
        b.card(4, 5, "В год", i.r0(e * 12), "регулярных расходов", i.money)
        var r = 9
        b.section(r, 1, 10, "Список")
        val acc = i.accounts.associate { it.id to it.name }
        val list = i.recurring.sortedBy { it.nextDate }
        r = if (list.isEmpty()) { b.note(r + 1, 1, "Пока нет — добавьте в приложении: «Ещё → Регулярные»"); r + 3 }
        else b.table(r + 1, 1, listOf("Название", "Тип", "Сумма", "Валюта", "Период", "В месяц, ${i.sym}", "Следующий", "Счёт", "Категория"),
            list.map { x -> listOf<Any?>(x.name, SheetRows.typeName(x.type), x.amount, x.currency, Recurring.periodName(x.period),
                i.r0(pm(x)), i.serial(x.nextDate), acc[x.accountId] ?: "", i.byId[x.categoryId]?.let { fullName(it, i.cats) } ?: "") },
            mapOf(2 to "#,##0.##", 5 to NUM, 6 to DATE)) + 2
        val sugg = Recurring.suggest(i.ops, i.recurring, i.now.timeInMillis)
        if (sugg.isNotEmpty()) {
            b.section(r, 1, 10, "Похоже на регулярные (по истории)")
            r = b.table(r + 1, 1, listOf("Название", "Тип", "Сумма", "Валюта", "Число месяца"),
                sugg.map { listOf<Any?>(it.name, SheetRows.typeName(it.type), it.amount, it.currency, it.day) },
                mapOf(2 to "#,##0.##")) + 1
            b.note(r, 1, "Добавить их можно в приложении — там же появится подсказка.")
        }
        return b
    }

    fun all(i: Input) = listOf(dashboard(i), overview(i), budgets(i), recurring(i))
}
