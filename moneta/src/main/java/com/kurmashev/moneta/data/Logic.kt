package com.kurmashev.moneta.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Calendar
import java.util.Locale

// ---------------- Валюты ----------------

data class Currency(val code: String, val symbol: String, val name: String)

val CURRENCIES = listOf(
    Currency("KZT", "₸", "Казахстанский тенге"),
    Currency("RUB", "₽", "Российский рубль"),
    Currency("BDT", "৳", "Бангладешская така"),
    Currency("USD", "$", "Доллар США"),
    Currency("EUR", "€", "Евро"),
    Currency("UZS", "сўм", "Узбекский сум"),
    Currency("KGS", "с", "Киргизский сом"),
    Currency("BYN", "Br", "Белорусский рубль"),
    Currency("UAH", "₴", "Украинская гривна"),
    Currency("TRY", "₺", "Турецкая лира"),
    Currency("THB", "฿", "Тайский бат"),
    Currency("AED", "د.إ", "Дирхам ОАЭ"),
    Currency("VND", "₫", "Вьетнамский донг"),
    Currency("JPY", "¥", "Японская иена"),
    Currency("CNY", "元", "Китайский юань"),
    Currency("KRW", "₩", "Южнокорейская вона"),
    Currency("INR", "₹", "Индийская рупия"),
    Currency("GBP", "£", "Фунт стерлингов"),
    Currency("GEL", "₾", "Грузинский лари"),
    Currency("AMD", "֏", "Армянский драм"),
    Currency("AZN", "₼", "Азербайджанский манат"),
    Currency("MYR", "RM", "Малайзийский ринггит"),
    Currency("IDR", "Rp", "Индонезийская рупия"),
    // Криптовалюта: курс берётся рыночный (USDT ≈ USD, но не приравнивается к нему)
    Currency("USDT", "USDT", "Tether (USDT)")
)

fun symbol(code: String) = CURRENCIES.firstOrNull { it.code == code }?.symbol ?: code

/** Свой форматтер на поток: DecimalFormat не рассчитан на одновременную работу, а суммы форматируются и в фоновых расчётах */
private val FMT_LOCAL = ThreadLocal.withInitial { DecimalFormat("#,##0.##", DecimalFormatSymbols(Locale.US).apply {
    groupingSeparator = ' '; decimalSeparator = ','
}) }
private val FMT: DecimalFormat get() = FMT_LOCAL.get()!!

/** Копейки-«хвосты» от сложения дробных чисел (−0,0000001) считаем нулём, чтобы не было «−0» */
fun clean(v: Double): Double = if (kotlin.math.abs(v) < 0.005) 0.0 else v

fun money(v: Double): String = FMT.format(clean(v))
fun money(v: Double, cur: String): String = if (Privacy.hide) "••• ${symbol(cur)}" else moneyRaw(v, cur)

/** Сумма всегда видна (для таблицы, имён файлов и т. п.) */
/** Сумма со знаком «+»/«−»; ноль — всегда нейтральный «0 ₸», без знака (UI-009) */
fun signedMoney(sign: String, v: Double, cur: String): String =
    if (clean(v) == 0.0 && !Privacy.hide) money(0.0, cur) else sign + money(v, cur)

fun moneyRaw(v: Double, cur: String): String = "${FMT.format(clean(v))} ${symbol(cur)}"

/** 👁 Скрытие сумм на экране. Состояние Compose — экраны перерисовываются сразу. */
object Privacy {
    var hide by androidx.compose.runtime.mutableStateOf(false)
}

/** Короткая запись больших сумм: 9,79 млн */
fun moneyShort(v: Double, cur: String): String =
    if (Privacy.hide) "••• ${symbol(cur)}"
    else if (kotlin.math.abs(v) >= 1_000_000) "${DecimalFormat("0.##", DecimalFormatSymbols(Locale.US).apply { decimalSeparator = ',' }).format(v / 1_000_000)} млн ${symbol(cur)}"
    else money(v, cur)

// ---------------- Периоды ----------------

enum class PeriodType(val label: String) { DAY("День"), WEEK("Неделя"), MONTH("Месяц"), YEAR("Год"), PERIOD("Период") }

/** Свой период (вкладка «Период»): даты «с — по» или «за всё время». Запоминается между запусками. */
object CustomPeriod {
    private val p get() = com.kurmashev.moneta.MonetaApp.instance.getSharedPreferences("period", 0)
    var from: Long
        get() = p.getLong("from", range(PeriodType.MONTH, 0).from)
        set(v) = p.edit().putLong("from", v).apply()
    var to: Long
        get() = p.getLong("to", startOfDay(System.currentTimeMillis()))
        set(v) = p.edit().putLong("to", v).apply()
    var allTime: Boolean
        get() = p.getBoolean("all", false)
        set(v) = p.edit().putBoolean("all", v).apply()
}

data class DateRange(val from: Long, val to: Long, val label: String)

private val MONTHS = arrayOf("Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
    "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь")
private val MONTHS_GEN = arrayOf("января", "февраля", "марта", "апреля", "мая", "июня",
    "июля", "августа", "сентября", "октября", "ноября", "декабря")
private val MONTHS_SHORT = arrayOf("янв", "фев", "мар", "апр", "мая", "июн",
    "июл", "авг", "сен", "окт", "ноя", "дек")
private val WEEKDAYS = arrayOf("воскресенье", "понедельник", "вторник", "среда", "четверг", "пятница", "суббота")

fun range(type: PeriodType, offset: Int, now: Calendar = Calendar.getInstance()): DateRange {
    val c = (now.clone() as Calendar).apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }
    when (type) {
        PeriodType.DAY -> {
            c.add(Calendar.DAY_OF_YEAR, offset)
            val from = c.timeInMillis
            val label = "${c.get(Calendar.DAY_OF_MONTH)} ${MONTHS_GEN[c.get(Calendar.MONTH)]} ${c.get(Calendar.YEAR)}"
            c.add(Calendar.DAY_OF_YEAR, 1)
            return DateRange(from, c.timeInMillis, label)
        }
        PeriodType.WEEK -> {
            c.firstDayOfWeek = Calendar.MONDAY
            val shift = (c.get(Calendar.DAY_OF_WEEK) + 5) % 7 // дней от понедельника
            c.add(Calendar.DAY_OF_YEAR, -shift + offset * 7)
            val from = c.timeInMillis
            val a = "${c.get(Calendar.DAY_OF_MONTH)} ${MONTHS_SHORT[c.get(Calendar.MONTH)]}"
            c.add(Calendar.DAY_OF_YEAR, 6)
            val b = "${c.get(Calendar.DAY_OF_MONTH)} ${MONTHS_SHORT[c.get(Calendar.MONTH)]}"
            c.add(Calendar.DAY_OF_YEAR, 1)
            return DateRange(from, c.timeInMillis, "$a – $b")
        }
        PeriodType.MONTH -> {
            c.set(Calendar.DAY_OF_MONTH, 1)
            c.add(Calendar.MONTH, offset)
            val from = c.timeInMillis
            val label = "${MONTHS[c.get(Calendar.MONTH)]} ${c.get(Calendar.YEAR)}"
            c.add(Calendar.MONTH, 1)
            return DateRange(from, c.timeInMillis, label)
        }
        PeriodType.PERIOD -> {
            if (CustomPeriod.allTime) return DateRange(0L, Long.MAX_VALUE, "За всё время")
            val a = minOf(CustomPeriod.from, CustomPeriod.to); val b = maxOf(CustomPeriod.from, CustomPeriod.to)
            val ca = Calendar.getInstance().apply { timeInMillis = a }; val cb = Calendar.getInstance().apply { timeInMillis = b }
            fun l(x: Calendar) = "${x.get(Calendar.DAY_OF_MONTH)} ${MONTHS_SHORT[x.get(Calendar.MONTH)]} ${x.get(Calendar.YEAR)}"
            return DateRange(startOfDay(a), startOfDay(b) + 86_400_000L, "${l(ca)} – ${l(cb)}")
        }
        PeriodType.YEAR -> {
            c.set(Calendar.DAY_OF_YEAR, 1)
            c.add(Calendar.YEAR, offset)
            val from = c.timeInMillis
            val label = "${c.get(Calendar.YEAR)}"
            c.add(Calendar.YEAR, 1)
            return DateRange(from, c.timeInMillis, label)
        }
    }
}

/** «27 ноября, пятница» */
fun dayTitle(ms: Long): String {
    val c = Calendar.getInstance().apply { timeInMillis = ms }
    val today = Calendar.getInstance()
    val sameYear = c.get(Calendar.YEAR) == today.get(Calendar.YEAR)
    val d = range(PeriodType.DAY, 0).from
    return when {
        ms >= d && ms < d + 86_400_000L -> "Сегодня"
        ms >= d - 86_400_000L && ms < d -> "Вчера"
        else -> "${c.get(Calendar.DAY_OF_MONTH)} ${MONTHS_GEN[c.get(Calendar.MONTH)]}" +
            (if (sameYear) "" else " ${c.get(Calendar.YEAR)}") + ", ${WEEKDAYS[c.get(Calendar.DAY_OF_WEEK) - 1]}"
    }
}

/** Календарь на поток: новый на каждую из тысяч операций — дорого (как в PERF-001). Пояс — текущий на каждый вызов */
private val DAY_CAL = ThreadLocal.withInitial { Calendar.getInstance() }

fun startOfDay(ms: Long): Long = DAY_CAL.get()!!.apply {
    timeZone = java.util.TimeZone.getDefault(); timeInMillis = ms
    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
}.timeInMillis

// ---------------- Балансы ----------------

/** Баланс каждого счёта в его валюте */
fun balances(
    accounts: List<AccountEntity>,
    ops: List<OperationEntity>,
    transfers: List<TransferEntity>
): Map<String, Double> {
    val m = HashMap<String, Double>()
    accounts.forEach { m[it.id] = it.initialBalance }
    ops.forEach { o ->
        val s = if (o.type == OpType.INCOME) o.amount else -o.amount
        m[o.accountId] = (m[o.accountId] ?: 0.0) + s
    }
    transfers.forEach { t ->
        m[t.fromAccountId] = (m[t.fromAccountId] ?: 0.0) - t.fromAmount
        m[t.toAccountId] = (m[t.toAccountId] ?: 0.0) + t.toAmount
    }
    // округляем до копеек: иначе 0,1 + 0,2 − 0,3 даёт −0,0000…01, счёт красный и «−0 ₸»
    return m.mapValues { Math.round(it.value * 100) / 100.0 }.mapValues { clean(it.value) }
}

// ---------------- Калькулятор ----------------

/** «1000+250-50» → 1200. Поддерживает + и −, запятую и точку. */
fun evalExpr(expr: String): Double? = calc(expr)?.let { Math.round(it * 100) / 100.0 }

/** Есть ли в строке действия (тогда под суммой показываем «= результат») */
fun isExpression(s: String) = s.trim().drop(1).any { it in "+-−*/×÷()" }

/**
 * Калькулятор: + − × ÷ и скобки, запятая или точка. «(1500+200)×3» → 5100.
 * Незакрытые скобки закрываются сами, лишний знак в конце отбрасывается — удобно для «живого» ответа.
 */
fun calc(expr: String): Double? {
    var s = expr.filterNot { it.isWhitespace() || it == '\u00A0' || it == '\u202F' }
        .replace('×', '*').replace('÷', '/').replace('−', '-').replace(',', '.')
    while (s.isNotEmpty() && s.last() in "+-*/(") s = s.dropLast(1)
    if (s.isEmpty()) return null
    s += ")".repeat(maxOf(0, s.count { it == '(' } - s.count { it == ')' }))
    var i = 0
    fun peek() = if (i < s.length) s[i] else '\u0000'
    fun expression(): Double? {
        fun factor(): Double? {
            return when {
                peek() == '-' -> { i++; factor()?.let { -it } }
                peek() == '+' -> { i++; factor() }
                peek() == '(' -> { i++; val v = expression(); if (peek() != ')') return null; i++; v }
                else -> {
                    val st = i
                    while (peek().isDigit() || peek() == '.') i++
                    s.substring(st, i).toDoubleOrNull()
                }
            }
        }
        fun term(): Double? {
            var v = factor() ?: return null
            while (peek() == '*' || peek() == '/') {
                val op = s[i++]
                val r = factor() ?: return null
                v = if (op == '*') v * r else { if (r == 0.0) return null; v / r }
            }
            return v
        }
        var v = term() ?: return null
        while (peek() == '+' || peek() == '-') {
            val op = s[i++]
            val r = term() ?: return null
            v = if (op == '+') v + r else v - r
        }
        return v
    }
    val v = expression() ?: return null
    return if (i == s.length && !v.isNaN() && !v.isInfinite()) v else null
}

// ---------------- Подкатегории ----------------

/** id категории → id её верхней категории (у верхней — она сама) */
fun rootMap(cats: List<CategoryEntity>): Map<String, String> {
    val ids = cats.associateBy { it.id }
    return cats.associate { c -> c.id to (c.parentId?.takeIf { ids.containsKey(it) } ?: c.id) }
}

/** Полное имя: «Транспорт › Такси» */
fun fullName(c: CategoryEntity, cats: List<CategoryEntity>): String =
    c.parentId?.let { p -> cats.firstOrNull { it.id == p }?.let { "${it.name} › ${c.name}" } } ?: c.name

/** Верхние категории типа: часто используемые (по usage) первыми, дальше — по порядку */
fun orderByUsage(cats: List<CategoryEntity>, usage: Map<String, Int>): List<CategoryEntity> {
    val root = rootMap(cats)
    val perRoot = HashMap<String, Int>()
    usage.forEach { (id, n) -> root[id]?.let { r -> perRoot[r] = (perRoot[r] ?: 0) + n } }
    return cats.filter { it.parentId == null }
        .sortedWith(compareByDescending<CategoryEntity> { perRoot[it.id] ?: 0 }.thenBy { it.sort }.thenBy { it.name })
}
