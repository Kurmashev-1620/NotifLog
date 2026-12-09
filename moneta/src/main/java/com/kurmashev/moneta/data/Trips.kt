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

    /** Этап по календарным датам: день начала и день завершения входят в путешествие */
    fun of(t: TripEntity, at: Long = System.currentTimeMillis()): State = when {
        at < dayStart(t.start) -> State.PLANNED
        t.end != null && at > dayEnd(t.end) -> State.FINISHED
        else -> State.ACTIVE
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
        trips: List<TripEntity>, history: List<OperationEntity>
    ): Suggestion? {
        val trip = TripStatus.singleAt(trips, date) ?: return null         // нет поездки или их несколько — не выбираем произвольно
        if (recurring) return null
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
 * Возвраты (доходы, привязанные к поездке) уменьшают чистую стоимость. Переводы между своими счетами — не расходы
 * (они не операции), комиссии — отдельные операции-расходы. Средний расход в день — только траты в даты поездки.
 */
object TripStats {
    data class Summary(
        val total: Double, val refunds: Double, val net: Double, val before: Double, val during: Double, val after: Double,
        val perDay: Double?, val days: Int, val ops: Int, val receipts: Int,
        val byCategory: List<Pair<String, Double>>, val byCurrency: List<Pair<String, Double>>
    )

    fun of(t: TripEntity, ops: List<OperationEntity>, rootOf: (String) -> String, now: Long = System.currentTimeMillis()): Summary {
        val mine = ops.filter { it.tripId == t.id && !it.deleted }
        val exp = mine.filter { it.type == OpType.EXPENSE }
        val ref = mine.filter { it.type == OpType.INCOME }
        val s = TripStatus.dayStart(t.start); val e = t.end?.let { TripStatus.dayEnd(it) } ?: Long.MAX_VALUE
        val before = exp.filter { it.date < s }.sumOf { it.amountBase }
        val during = exp.filter { it.date in s..e }.sumOf { it.amountBase }
        val after = exp.filter { it.date > e }.sumOf { it.amountBase }
        val total = exp.sumOf { it.amountBase }
        val refunds = ref.sumOf { it.amountBase }
        val elapsed = if (TripStatus.of(t, now) == TripStatus.State.PLANNED) 0 else
            (((TripStatus.dayStart(minOf(t.end ?: now, now)) - TripStatus.dayStart(t.start)) / 86_400_000L).toInt() + 1).coerceAtLeast(1)
        return Summary(total, refunds, total - refunds, before, during, after,
            if (elapsed > 0 && during > 0) during / elapsed else null, TripStatus.days(t, now), mine.size, mine.mapNotNull { it.receiptId }.distinct().size,
            exp.groupBy { rootOf(it.categoryId) }.mapValues { v -> v.value.sumOf { it.amountBase } }.toList().sortedByDescending { it.second },
            exp.groupBy { it.currency }.mapValues { v -> v.value.sumOf { it.amount } }.toList().sortedByDescending { it.second })
    }
}
