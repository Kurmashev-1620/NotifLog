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

    /**
     * Строку листа «Операции» не берём в приложение, если: операция удалена в приложении (удалённое не возвращается);
     * строка не менялась; строка была, а операции больше нет (удалена); история хешей пуста — верим приложению.
     */
    fun skipOpRow(oid: String, gone: Set<String>, lastHash: String?, hash: String, existsLocally: Boolean): Boolean = when {
        oid.isNotEmpty() && oid in gone -> true
        oid.isNotEmpty() && lastHash == hash -> true
        oid.isNotEmpty() && !existsLocally && lastHash != null -> true
        oid.isNotEmpty() && existsLocally && lastHash == null -> true
        else -> false
    }


    const val OPS = "Операции"
    const val TRANSFERS = "Переводы"
    const val ACCOUNTS = "Счета"
    const val CATEGORIES = "Категории"
    const val DASH = "Дашборд"
    const val RECEIPTS = "Чеки"
    const val TRIPS = "Путешествия"
    /** Travel Engine 2.0: A–F читаются при восстановлении (как раньше); K–N — возвраты, полная стоимость, бюджет, режим привязки */
    val TRIPS_HEADER = listOf("ID", "Поездка", "Страна", "Валюта", "Начало", "Конец", "Дней", "Потрачено", "Потрачено, местн.", "В день поездки",
        "Возвраты", "Полная стоимость", "Бюджет", "Привязка")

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
        "Комментарий", "Теги", "Источник", "Изменено", "Поездка", "ID счёта", "ID чека"
    )
    val TRANSFERS_HEADER = listOf("ID", "Дата", "Со счёта", "На счёт", "Списано", "Валюта", "Зачислено", "Валюта", "Комментарий",
        "ID со счёта", "ID на счёт")
    val ACCOUNTS_HEADER = listOf("ID", "Счёт", "Валюта", "Начальный остаток", "Баланс", "Баланс в основной", "Не в итого", "Иконка", "Названия в уведомлениях", "Закрыт",
        // v9: два новых столбца в конце; тип — системный идентификатор (cash, card, bank…), пусто — «Не указан»
        "Тип", "Избранное",
        // Collection 2.0 (CLOUD-002): порядок счёта — чтобы восстановление только из таблицы вернуло порядок после перетаскивания
        "Порядок")
    fun categoriesHeader(base: String) = listOf("ID", "Название", "Тип", "Иконка", "Цвет", "Родитель",
        "Операций", "Всего, ${symbol(base)}", "За 12 мес., ${symbol(base)}", "Последняя", "Порядок")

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
            o.comment, o.tags, sourceName(o.source), msToSerial(o.updatedAt, tz), o.tripId?.let { trips[it]?.name } ?: "",
            // связи по ID, а не по названию: переименование или закрытие счёта их не рвёт (восстановление на новом телефоне)
            o.accountId, o.receiptId ?: ""
        )

    fun transferRow(t: TransferEntity, accs: Map<String, AccountEntity>, tz: TimeZone): List<Any> {
        val f = accs[t.fromAccountId]; val to = accs[t.toAccountId]
        return listOf(
            t.id, msToSerial(t.date, tz), f?.name ?: "", to?.name ?: "", round2(t.fromAmount), f?.currency ?: "",
            round2(t.toAmount), to?.currency ?: "", t.comment, t.fromAccountId, t.toAccountId
        )
    }

    fun accountRow(a: AccountEntity, balance: Double, balanceBase: Double?): List<Any> = listOf(
        a.id, a.name, a.currency, round2(a.initialBalance), round2(balance), balanceBase?.let { round2(it) } ?: "",
        if (a.hidden) "да" else "", a.icon, a.aliases, if (a.deleted) "да" else "",
        a.kind, if (a.favorite) "да" else "", a.sort
    )

    /** Сколько операций у категории, сумма за всё время и за 12 месяцев, дата последней (для листа «Категории») */
    data class CatStats(val count: Int, val total: Double, val year: Double, val last: Long?)

    fun catStats(ops: List<OperationEntity>, since: Long): Map<String, CatStats> =
        ops.groupBy { it.categoryId }.mapValues { (_, l) ->
            CatStats(l.size, l.sumOf { it.amountBase }, l.filter { it.date >= since }.sumOf { it.amountBase }, l.maxOfOrNull { it.date })
        }

    fun categoryRow(c: CategoryEntity, parentName: String = "", st: CatStats? = null, tz: TimeZone = TimeZone.getDefault()): List<Any> = listOf(
        c.id, c.name, typeName(c.type), c.icon, String.format("#%06X", c.color and 0xFFFFFFL), parentName
    ) + (if (st == null) listOf<Any>(0, 0.0, 0.0, "") else listOf<Any>(st.count, Math.round(st.total).toDouble(),
        Math.round(st.year).toDouble(), st.last?.let { msToSerial(startOfDay(it), tz) } ?: "")) + listOf<Any>(c.sort)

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
        base: String, tz: TimeZone, now: Long = System.currentTimeMillis(), budgets: List<BudgetEntity> = emptyList()
    ): TripSheet {
        val rows = ArrayList<List<Any>>()
        val titles = ArrayList<Int>(); val heads = ArrayList<Int>(); val totals = ArrayList<Int>()
        val root = rootMap(cats)
        val byId = cats.associateBy { it.id }
        fun days(t: TripEntity) = ((((t.end ?: now) - startOfDay(t.start)) / 86_400_000L) + 1).toInt().coerceAtLeast(1)
        fun local(v: Double, cur: String) = Rates.convertLatest(rates, v, base, cur)?.let { r0(it) } ?: ""

        heads += rows.size
        rows += SheetRows.TRIPS_HEADER.mapIndexed { i, h -> if (i == 7 || i == 9 || i == 10 || i == 11) "$h, ${symbol(base)}" else h }
        val sorted = trips.sortedByDescending { it.start }
        sorted.forEach { t ->
            // всё — из связанных операций; копий сумм нет. «В день поездки» — только траты в даты поездки
            val st = TripStats.of(t, ops, { root[it] ?: it }, now)
            val budget = budgets.firstOrNull { it.tripId == t.id && it.categoryId == null && !it.deleted }
            rows += listOf(t.id, t.name, t.country, t.currency, SheetRows.msToSerial(t.start, tz),
                t.end?.let { SheetRows.msToSerial(it, tz) } ?: "идёт", st.days, r0(st.total), local(st.total, t.currency),
                st.perDay?.let { r0(it) } ?: "", r0(st.refunds), r0(st.net),
                budget?.let { "${r0(it.amount).toLong()} ${it.currency}" } ?: "", TripRules.modeOf(t.id).name)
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
