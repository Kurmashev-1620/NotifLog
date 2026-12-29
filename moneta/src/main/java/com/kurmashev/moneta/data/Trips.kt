package com.kurmashev.moneta.data

import org.json.JSONObject
import java.util.Calendar

/**
 * Travel Engine 2.0. Путешествие — одна сущность с одним ID (TripEntity, Room v10 без изменений): даты начала и завершения,
 * этап определяется по календарю при открытии приложения и при обработке новой операции — фоновый запуск в полночь не нужен.
 * end = null — поездка без даты завершения (так были созданы поездки до 2.0, они остаются «в путешествии», пока их не завершат).
 */
object TripStatus {
    enum class State(val label: String) { PLANNED("Подготовка"), ACTIVE("В путешествии"), FINISHED("Завершено") }

    fun dayStart(ms: Long): Long = Calendar.getInstance().apply { timeInMillis = ms; set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
    fun dayEnd(ms: Long): Long = dayStart(ms) + 86_400_000L - 1

    /**
     * Начало календарного дня `ms` (дата — как её выбрали на телефоне) по часовому поясу поездки.
     * tz = null — как на телефоне (поездки без пояса работают как раньше).
     */
    fun dayStartIn(ms: Long, tz: java.util.TimeZone?): Long {
        if (tz == null) return dayStart(ms)
        val local = Calendar.getInstance().apply { timeInMillis = ms }
        return Calendar.getInstance(tz).apply {
            clear(); set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH))
        }.timeInMillis
    }
    fun dayEndIn(ms: Long, tz: java.util.TimeZone?): Long {
        if (tz == null) return dayEnd(ms)
        val local = Calendar.getInstance().apply { timeInMillis = ms }
        return Calendar.getInstance(tz).apply {
            clear(); set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH)); add(Calendar.DAY_OF_MONTH, 1)
        }.timeInMillis - 1
    }

    /** Первый и последний момент поездки с учётом её часового пояса (TRAVEL-002) */
    fun startOf(t: TripEntity): Long = dayStartIn(t.start, TripRules.tzOf(t.id))
    fun endOf(t: TripEntity): Long? = t.end?.let { dayEndIn(it, TripRules.tzOf(t.id)) }

    /** Этап по календарным датам: день начала и день завершения входят в путешествие (по часовому поясу поездки) */
    fun of(t: TripEntity, at: Long = System.currentTimeMillis()): State {
        val tz = TripRules.tzOf(t.id)
        return when {
            at < dayStartIn(t.start, tz) -> State.PLANNED
            t.end != null && at > dayEndIn(t.end, tz) -> State.FINISHED
            else -> State.ACTIVE
        }
    }

    /** Совместимость со старыми вызовами */
    @Suppress("UNUSED_PARAMETER") fun of(t: TripEntity, activeId: String, now: Long): State = of(t, now)

    /** Поездки, идущие в этот день. Несколько сразу — неоднозначно, выбирать произвольно нельзя */
    fun activeAt(trips: List<TripEntity>, at: Long): List<TripEntity> = trips.filter { !it.deleted && of(it, at) == State.ACTIVE }

    /** Единственная поездка на эту дату или null (нет поездки или их несколько) */
    fun singleAt(trips: List<TripEntity>, at: Long): TripEntity? = activeAt(trips, at).singleOrNull()

    /** Порядок в выборе: идущие, будущие (ближайшая первой), завершённые (последняя первой) */
    fun ordered(trips: List<TripEntity>, @Suppress("UNUSED_PARAMETER") activeId: String = "", now: Long = System.currentTimeMillis()): List<Pair<TripEntity, State>> =
        trips.filter { !it.deleted }.map { it to of(it, now) }.sortedWith(compareBy<Pair<TripEntity, State>> {
            when (it.second) { State.ACTIVE -> 0; State.PLANNED -> 1; State.FINISHED -> 2 } }
            .thenBy { if (it.second == State.FINISHED) -(it.first.end ?: 0L) else it.first.start })

    /** Путешествие нового чека по умолчанию — по правилам привязки (TripRules); выбор виден и меняется до сохранения */
    fun defaultFor(trips: List<TripEntity>, @Suppress("UNUSED_PARAMETER") activeId: String = "", at: Long = System.currentTimeMillis()): String? =
        singleAt(trips, at)?.takeIf { TripRules.modeOf(it.id) == TripRules.Mode.AUTO }?.id

    /** Календарные дни поездки (включительно); без даты завершения — по сегодня */
    fun days(t: TripEntity, now: Long = System.currentTimeMillis()): Int =
        (((dayStart(t.end ?: now) - dayStart(t.start)) / 86_400_000L).toInt() + 1).coerceAtLeast(1)
}

/**
 * Режимы привязки новых операций (для каждой поездки отдельно). Хранятся в настройках приложения (JSON) и в резервной копии.
 * Поездка без записи — создана до 2.0: AUTO, как она и работала (настройку владельца молча не меняем). Новые — SMART.
 */
object TripRules {
    enum class Mode(val title: String, val hint: String) {
        MANUAL("Только вручную", "Путешествие выбирается самостоятельно"),
        SMART("Интеллектуальные предложения", "Предлагать поездку по счёту, категории и истории покупок"),
        AUTO("Автоматически во время поездки", "Новые траты в даты поездки — в неё, кроме исключений")
    }

    /** Источник настроек: в приложении — prefs; в тестах подменяется */
    @Volatile var store: () -> String = { com.kurmashev.moneta.MonetaApp.instance.prefs.tripRules }
    @Volatile var save: (String) -> Unit = { com.kurmashev.moneta.MonetaApp.instance.prefs.tripRules = it }

    private fun json(): JSONObject = try { JSONObject(store().ifBlank { "{}" }) } catch (_: Exception) { JSONObject() }

    fun modeOf(tripId: String): Mode = json().optJSONObject(tripId)?.optString("mode")?.let { m -> Mode.values().firstOrNull { it.name == m } } ?: Mode.AUTO

    fun setMode(tripId: String, mode: Mode) { val j = json(); j.put(tripId, (j.optJSONObject(tripId) ?: JSONObject()).put("mode", mode.name)); save(j.toString()) }

    /** TRAVEL-002: часовой пояс поездки (ID вроде «Asia/Bangkok»); нет записи — как на телефоне */
    fun tzId(tripId: String): String? = json().optJSONObject(tripId)?.optString("tz")?.takeIf { it.isNotBlank() }
    fun tzOf(tripId: String): java.util.TimeZone? = tzId(tripId)?.let { id ->
        java.util.TimeZone.getTimeZone(id).takeIf { it.id == id }      // неизвестный ID Java заменяет на GMT — такой не берём
    }
    fun setTz(tripId: String, tz: String?) {
        val j = json(); val o = j.optJSONObject(tripId) ?: JSONObject()
        if (tz.isNullOrBlank()) o.remove("tz") else o.put("tz", tz)
        j.put(tripId, o); save(j.toString())
    }

    /**
     * TRAVEL-005: исключения для всех поездок — категории (с подкатегориями) и продавцы, траты которых сами
     * в поездку не попадают (рассрочки, коммунальные, AliExpress…). Вручную привязать их можно всегда.
     * Хранятся в тех же настройках под ключом «*» (не ID поездки), попадают в резервную копию вместе с режимами.
     */
    data class Exclusions(val categories: List<String> = emptyList(), val merchants: List<String> = emptyList())
    private const val EXCL = "*"

    fun exclusions(): Exclusions {
        val o = json().optJSONObject(EXCL) ?: return Exclusions()
        fun list(k: String) = o.optJSONArray(k)?.let { a -> (0 until a.length()).map { a.optString(it) }.filter { it.isNotBlank() } } ?: emptyList()
        return Exclusions(list("cats"), list("merchants"))
    }

    fun setExclusions(e: Exclusions) {
        val j = json()
        j.put(EXCL, JSONObject().put("cats", org.json.JSONArray(e.categories.distinct()))
            .put("merchants", org.json.JSONArray(e.merchants.map { it.trim().lowercase() }.filter { it.isNotBlank() }.distinct())))
        save(j.toString())
    }

    /** Трата исключена: её категория или родительская категория в списке, либо продавец содержит исключённое название */
    fun excluded(categoryId: String?, merchant: String, cats: List<CategoryEntity> = emptyList(), e: Exclusions = exclusions()): Boolean {
        if (categoryId != null) {
            if (categoryId in e.categories) return true
            val parent = cats.firstOrNull { it.id == categoryId }?.parentId
            if (parent != null && parent in e.categories) return true
        }
        val m = merchant.trim().lowercase()
        return m.isNotEmpty() && e.merchants.any { it.length >= 3 && m.contains(it) }
    }

    /** Восстановление из копии: записи, которых нет на телефоне, добавляются; свои настройки не перезаписываются */
    fun merge(fromBackup: String) {
        val add = try { JSONObject(fromBackup) } catch (_: Exception) { return }
        val j = json(); var changed = false
        add.keys().forEach { k -> if (!j.has(k)) { j.put(k, add.get(k)); changed = true } }
        if (changed) save(j.toString())
    }

    /** Предложение поездки для новой операции. confident — можно отметить сразу; иначе только подсказать */
    data class Suggestion(val trip: TripEntity, val confident: Boolean, val why: String)

    /** Регулярные платежи (рассрочки, кредиты, подписки) автоматически не включаются — только вручную */
    fun isRecurring(o: OperationEntity) = o.tags.contains("регулярный") || o.tags.contains("рассрочк")

    fun suggest(
        date: Long, account: AccountEntity?, categoryId: String?, recurring: Boolean,
        trips: List<TripEntity>, history: List<OperationEntity>,
        merchant: String = "", cats: List<CategoryEntity> = emptyList(), type: String = OpType.EXPENSE
    ): Suggestion? {
        if (type == OpType.INCOME) return null                              // доход (зарплата и т. п.) — не трата поездки
        val trip = TripStatus.singleAt(trips, date) ?: return null         // нет поездки или их несколько — не выбираем произвольно
        if (recurring) return null
        if (excluded(categoryId, merchant, cats)) return null               // исключения владельца — никогда сами
        return when (modeOf(trip.id)) {
            Mode.MANUAL -> null
            Mode.AUTO -> Suggestion(trip, true, "автоматически: даты поездки")
            Mode.SMART -> {
                // счёт в местной валюте поездки (наличные, местная карта) — сильный признак; валюта самой траты — нет
                if (account != null && account.currency == trip.currency) return Suggestion(trip, true, "счёт в валюте поездки")
                // категория, которую владелец обычно относил к поездкам (≥3 случая, ≥60%)
                if (categoryId != null) {
                    val same = history.filter { it.categoryId == categoryId && !it.deleted && it.type == OpType.EXPENSE }.takeLast(40)
                    if (same.size >= 3 && same.count { it.tripId != null } >= same.size * 0.6) return Suggestion(trip, true, "категория обычно в поездках")
                }
                Suggestion(trip, false, "даты поездки")
            }
        }
    }
}

/**
 * Итог путешествия — только из связанных операций (копий сумм нет). Расходы — по курсу операции в основной валюте.
 * Возврат покупки в ZENI — отрицательный расход (OpConvert.toRefund, «Возврат покупки» во «Входящих»): он и уменьшает
 * стоимость. Доходы (зарплата и т. п.), даже привязанные к поездке, стоимость НЕ уменьшают (TRIP-INC-001, 30.12.2026):
 * раньше любой доход в датах поездки вычитался как «возврат» и занижал траты. Переводы между своими счетами — не расходы
 * (они не операции), комиссии — отдельные операции-расходы. Средний расход в день — только траты в даты поездки.
 */
object TripStats {
    data class Summary(
        val total: Double, val refunds: Double, val net: Double, val before: Double, val during: Double, val after: Double,
        val perDay: Double?, val days: Int, val ops: Int, val receipts: Int,
        val byCategory: List<Pair<String, Double>>, val byCurrency: List<Pair<String, Double>>,
        /** Комиссии (банка, снятия, перевода) — уже входят в total, показываются отдельной строкой */
        val fees: Double = 0.0,
        /** Доходов, привязанных к поездке раньше, — в стоимость не входят (показываем пометку) */
        val incomes: Int = 0
    )

    /** Комиссия: отдельная операция комиссии перевода или расход в категории «Комиссии» */
    fun feeOf(cats: List<CategoryEntity>): (OperationEntity) -> Boolean {
        val root = rootMap(cats); val byId = cats.associateBy { it.id }
        val names = setOf("комиссии", "комиссия", "комиссии банка")
        return { o -> o.importKey?.startsWith("fee:") == true ||
            (byId[root[o.categoryId] ?: o.categoryId]?.let { it.icon == "fee" || it.name.trim().lowercase() in names } == true) }
    }

    fun of(
        t: TripEntity, ops: List<OperationEntity>, rootOf: (String) -> String, now: Long = System.currentTimeMillis(),
        isFee: (OperationEntity) -> Boolean = { it.importKey?.startsWith("fee:") == true }
    ): Summary {
        val mine = ops.filter { it.tripId == t.id && !it.deleted }
        val exp = mine.filter { it.type == OpType.EXPENSE }
        val incomes = mine.filter { it.type == OpType.INCOME }
        val s = TripStatus.startOf(t); val e = TripStatus.endOf(t) ?: Long.MAX_VALUE
        val before = exp.filter { it.date < s }.sumOf { it.amountBase }
        val during = exp.filter { it.date in s..e }.sumOf { it.amountBase }
        val after = exp.filter { it.date > e }.sumOf { it.amountBase }
        val total = exp.filter { it.amountBase > 0 }.sumOf { it.amountBase }
        val refunds = -exp.filter { it.amountBase < 0 }.sumOf { it.amountBase }   // возвраты покупок — отрицательные расходы
        val elapsed = if (TripStatus.of(t, now) == TripStatus.State.PLANNED) 0 else
            (((TripStatus.dayStart(minOf(t.end ?: now, now)) - TripStatus.dayStart(t.start)) / 86_400_000L).toInt() + 1).coerceAtLeast(1)
        return Summary(total, refunds, total - refunds, before, during, after,
            if (elapsed > 0 && during > 0) during / elapsed else null, TripStatus.days(t, now), mine.size, mine.mapNotNull { it.receiptId }.distinct().size,
            exp.groupBy { rootOf(it.categoryId) }.mapValues { v -> v.value.sumOf { it.amountBase } }.toList().sortedByDescending { it.second },
            exp.groupBy { it.currency }.mapValues { v -> v.value.sumOf { it.amount } }.toList().sortedByDescending { it.second },
            exp.filter(isFee).sumOf { it.amountBase }, incomes.size)
    }
}
