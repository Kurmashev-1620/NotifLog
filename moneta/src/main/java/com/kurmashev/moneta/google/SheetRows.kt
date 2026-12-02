package com.kurmashev.moneta.google

import com.kurmashev.moneta.data.*
import java.math.BigDecimal
import java.math.RoundingMode
import java.security.MessageDigest
import java.util.Calendar
import java.util.TimeZone

/*
 * Как данные выглядят в Google Таблице.
 * Чистые функции без Android — их проверяют юнит-тесты.
 */
object SheetRows {

    const val OPS = "Операции"
    const val TRANSFERS = "Переводы"
    const val ACCOUNTS = "Счета"
    const val CATEGORIES = "Категории"
    const val DASH = "Дашборд"
    const val RECEIPTS = "Чеки"
    const val TRIPS = "Путешествия"
    val TRIPS_HEADER = listOf("ID", "Поездка", "Страна", "Валюта", "Начало", "Конец", "Дней", "Потрачено", "Потрачено, местн.", "В день")

    val RECEIPTS_HEADER = listOf("ID", "Дата", "Магазин", "Сумма", "Валюта", "Позиций", "Счёт", "Фото чека", "Товары")

    fun receiptRow(r: ReceiptEntity, accs: Map<String, AccountEntity>, tz: TimeZone): List<Any> {
        val items = try { org.json.JSONArray(r.itemsJson) } catch (_: Exception) { org.json.JSONArray() }
        val names = (0 until items.length()).joinToString("; ") { items.getJSONObject(it).optString("name") }
        return listOf(
            r.id, msToSerial(r.date, tz), r.store, round2(r.total), r.currency, items.length(),
            accs[r.accountId]?.name ?: "",
            r.driveFileId?.let { "https://drive.google.com/file/d/$it/view" } ?: "",
            names
        )
    }

    fun opsHeader(base: String) = listOf(
        "ID", "Дата", "Тип", "Сумма", "Валюта", "Сумма в $base", "Курс", "Категория", "Счёт",
        "Комментарий", "Теги", "Источник", "Изменено", "Поездка"
    )
    val TRANSFERS_HEADER = listOf("ID", "Дата", "Со счёта", "На счёт", "Списано", "Валюта", "Зачислено", "Валюта", "Комментарий")
    val ACCOUNTS_HEADER = listOf("ID", "Счёт", "Валюта", "Начальный остаток", "Баланс", "Баланс в основной", "Не в итого", "Иконка")
    val CATEGORIES_HEADER = listOf("ID", "Название", "Тип", "Иконка", "Цвет", "Родитель")

    fun typeName(t: String) = if (t == OpType.INCOME) "Доход" else "Расход"
    fun typeFrom(s: String) = if (s.trim().lowercase().startsWith("дох") || s.trim().lowercase() == "income") OpType.INCOME else OpType.EXPENSE
    fun sourceName(s: String) = when (s) {
        Source.PUSH -> "Уведомление"; Source.RECEIPT -> "Чек"; Source.IMPORT -> "Импорт"; else -> "Вручную"
    }

    // ---------- Даты: в таблице храним «серийное число» Excel/Sheets по местному времени ----------

    fun msToSerial(ms: Long, tz: TimeZone = TimeZone.getDefault()): Double {
        val local = ms + tz.getOffset(ms)
        return round6(local / 86_400_000.0 + 25569.0)
    }

    fun serialToMs(serial: Double, tz: TimeZone = TimeZone.getDefault()): Long {
        val days = Math.floor(serial).toInt()
        val c = Calendar.getInstance(tz)
        c.clear()
        c.set(1899, Calendar.DECEMBER, 30)
        c.add(Calendar.DAY_OF_YEAR, days)
        return c.timeInMillis + Math.round((serial - days) * 86_400_000L)
    }

    private fun round6(v: Double) = BigDecimal(v).setScale(6, RoundingMode.HALF_UP).toDouble()
    private fun round2(v: Double) = BigDecimal(v).setScale(2, RoundingMode.HALF_UP).toDouble()
    private fun round8(v: Double) = BigDecimal(v).setScale(8, RoundingMode.HALF_UP).toDouble()

    // ---------- Строки ----------

    fun opRow(o: OperationEntity, cats: Map<String, CategoryEntity>, accs: Map<String, AccountEntity>, tz: TimeZone,
              trips: Map<String, TripEntity> = emptyMap()): List<Any> =
        listOf(
            o.id, msToSerial(o.date, tz), typeName(o.type), round2(o.amount), o.currency, round2(o.amountBase),
            round8(o.rate), cats[o.categoryId]?.name ?: "", accs[o.accountId]?.name ?: "",
            o.comment, o.tags, sourceName(o.source), msToSerial(o.updatedAt, tz), o.tripId?.let { trips[it]?.name } ?: ""
        )

    fun transferRow(t: TransferEntity, accs: Map<String, AccountEntity>, tz: TimeZone): List<Any> {
        val f = accs[t.fromAccountId]; val to = accs[t.toAccountId]
        return listOf(
            t.id, msToSerial(t.date, tz), f?.name ?: "", to?.name ?: "", round2(t.fromAmount), f?.currency ?: "",
            round2(t.toAmount), to?.currency ?: "", t.comment
        )
    }

    fun accountRow(a: AccountEntity, balance: Double, balanceBase: Double?): List<Any> = listOf(
        a.id, a.name, a.currency, round2(a.initialBalance), round2(balance), balanceBase?.let { round2(it) } ?: "",
        if (a.hidden) "да" else "", a.icon
    )

    fun categoryRow(c: CategoryEntity, parentName: String = ""): List<Any> = listOf(
        c.id, c.name, typeName(c.type), c.icon, String.format("#%06X", c.color and 0xFFFFFFL), parentName
    )

    // ---------- Сравнение строк: что пользователь поменял на компьютере ----------

    /** Одинаковое представление значения, записанного нами и прочитанного из таблицы */
    fun norm(v: Any?): String = when (v) {
        null -> ""
        is Number -> BigDecimal(v.toString()).setScale(6, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
        else -> v.toString().trim().let { s ->
            // число, пришедшее строкой
            s.toBigDecimalOrNull()?.setScale(6, RoundingMode.HALF_UP)?.stripTrailingZeros()?.toPlainString() ?: s
        }
    }

    /** Хеш строки без колонки «Изменено» (её меняем мы сами) */
    fun hash(row: List<Any?>, width: Int): String {
        val cells = (0 until width).map { norm(row.getOrNull(it)) }
        val md = MessageDigest.getInstance("SHA-1").digest(cells.joinToString("\u001F").toByteArray())
        return md.joinToString("") { "%02x".format(it) }
    }

    fun num(v: Any?): Double? = when (v) {
        is Number -> v.toDouble()
        is String -> com.kurmashev.moneta.data.ImportParser.num(v)
        else -> null
    }

    fun str(v: Any?): String = when (v) {
        null -> ""
        is Number -> norm(v)
        else -> v.toString().trim()
    }
}

// ======================= Дашборд =======================

data class DashMonth(val label: String, val income: Double, val expense: Double)
data class DashData(
    val months: List<DashMonth>,
    val monthCats: List<Pair<String, Double>>,
    val yearCats: List<Pair<String, Double>>,
    val accounts: List<List<Any>>,
    val monthIncome: Double,
    val monthExpense: Double,
    val total: Double
)

object Dashboard {
    private val SHORT = arrayOf("Янв", "Фев", "Мар", "Апр", "Май", "Июн", "Июл", "Авг", "Сен", "Окт", "Ноя", "Дек")

    /** Сводка для листа «Дашборд»: 12 месяцев, категории месяца и года, счета */
    fun build(
        ops: List<OperationEntity>, cats: List<CategoryEntity>, accounts: List<AccountEntity>,
        balances: Map<String, Double>, rates: List<RateEntity>, base: String, now: Calendar = Calendar.getInstance()
    ): DashData {
        val root = rootMap(cats)
        val byId = cats.associateBy { it.id }
        val catName = cats.associate { it.id to (byId[root[it.id]]?.name ?: it.name) }
        val months = (11 downTo 0).map { back ->
            val r = range(PeriodType.MONTH, -back, now)
            val inR = ops.filter { it.date >= r.from && it.date < r.to }
            val c = Calendar.getInstance().apply { timeInMillis = r.from }
            DashMonth(
                "${SHORT[c.get(Calendar.MONTH)]} ${c.get(Calendar.YEAR) % 100}",
                inR.filter { it.type == OpType.INCOME }.sumOf { it.amountBase },
                inR.filter { it.type == OpType.EXPENSE }.sumOf { it.amountBase }
            )
        }
        fun cat(from: Long, to: Long) = ops.filter { it.type == OpType.EXPENSE && it.date >= from && it.date < to }
            .groupBy { catName[it.categoryId] ?: "Без категории" }
            .map { (k, v) -> k to v.sumOf { it.amountBase } }
            .sortedByDescending { it.second }
        val m = range(PeriodType.MONTH, 0, now)
        val y = range(PeriodType.YEAR, 0, now)
        val monthOps = ops.filter { it.date >= m.from && it.date < m.to }
        var total = 0.0
        val accRows = accounts.map { a ->
            val b = balances[a.id] ?: 0.0
            val bb = Rates.convertLatest(rates, b, a.currency, base)
            if (!a.hidden && bb != null) total += bb
            listOf<Any>(a.name, Math.round(b * 100) / 100.0, a.currency, bb?.let { Math.round(it * 100) / 100.0 } ?: "")
        }
        return DashData(
            months, cat(m.from, m.to), cat(y.from, y.to), accRows,
            monthOps.filter { it.type == OpType.INCOME }.sumOf { it.amountBase },
            monthOps.filter { it.type == OpType.EXPENSE }.sumOf { it.amountBase },
            total
        )
    }
}

// ======================= Лист «Путешествия» =======================

/** Готовый лист: строки и номера строк-заголовков (их выделяем жирным) */
data class TripSheet(val rows: List<List<Any>>, val titleRows: List<Int>, val headRows: List<Int>, val totalRows: List<Int>)

object TripTables {
    private fun r0(v: Double) = Math.round(v).toDouble()

    /**
     * Вверху — список поездок (по нему поездки восстанавливаются на новом телефоне),
     * ниже — по таблице на каждую поездку: категории и подкатегории, суммы в основной и местной валюте, доля, в день.
     */
    fun build(
        trips: List<TripEntity>, ops: List<OperationEntity>, cats: List<CategoryEntity>, rates: List<RateEntity>,
        base: String, tz: TimeZone, now: Long = System.currentTimeMillis()
    ): TripSheet {
        val rows = ArrayList<List<Any>>()
        val titles = ArrayList<Int>(); val heads = ArrayList<Int>(); val totals = ArrayList<Int>()
        val root = rootMap(cats)
        val byId = cats.associateBy { it.id }
        fun days(t: TripEntity) = ((((t.end ?: now) - startOfDay(t.start)) / 86_400_000L) + 1).toInt().coerceAtLeast(1)
        fun local(v: Double, cur: String) = Rates.convertLatest(rates, v, base, cur)?.let { r0(it) } ?: ""

        heads += rows.size
        rows += SheetRows.TRIPS_HEADER.mapIndexed { i, h -> if (i == 7 || i == 9) "$h, ${symbol(base)}" else h }
        val sorted = trips.sortedByDescending { it.start }
        sorted.forEach { t ->
            val spent = ops.filter { it.tripId == t.id && it.type == OpType.EXPENSE }.sumOf { it.amountBase }
            rows += listOf(t.id, t.name, t.country, t.currency, SheetRows.msToSerial(t.start, tz),
                t.end?.let { SheetRows.msToSerial(it, tz) } ?: "идёт", days(t), r0(spent), local(spent, t.currency), r0(spent / days(t)))
        }
        sorted.forEach { t ->
            val exp = ops.filter { it.tripId == t.id && it.type == OpType.EXPENSE }
            if (exp.isEmpty()) return@forEach
            val total = exp.sumOf { it.amountBase }
            val d = days(t)
            rows += listOf(""); titles += rows.size
            rows += listOf("", t.name, "${t.country} · ${t.currency} · дней: $d" + if (t.end == null) " (идёт)" else "")
            heads += rows.size
            rows += listOf("", "Категория", "Сумма, ${symbol(base)}", "Сумма, ${symbol(t.currency)}", "Доля", "В день, ${symbol(base)}")
            exp.groupBy { root[it.categoryId] ?: it.categoryId }.mapValues { e -> e.value }
                .entries.sortedByDescending { e -> e.value.sumOf { it.amountBase } }
                .forEach { (rid, list) ->
                    val s = list.sumOf { it.amountBase }
                    rows += listOf("", byId[rid]?.name ?: "Без категории", r0(s), local(s, t.currency),
                        "${Math.round(s / total * 100)}%", r0(s / d))
                    list.filter { it.categoryId != rid }.groupBy { it.categoryId }
                        .entries.sortedByDescending { e -> e.value.sumOf { it.amountBase } }
                        .forEach { (cid, l) ->
                            val ss = l.sumOf { it.amountBase }
                            rows += listOf("", "    › ${byId[cid]?.name ?: "?"}", r0(ss), local(ss, t.currency), "", "")
                        }
                }
            totals += rows.size
            rows += listOf("", "ИТОГО", r0(total), local(total, t.currency), "100%", r0(total / d))
        }
        return TripSheet(rows, titles, heads, totals)
    }
}
