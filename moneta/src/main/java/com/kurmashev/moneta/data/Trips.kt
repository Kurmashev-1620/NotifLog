package com.kurmashev.moneta.data

/**
 * Travel Engine 2.0 (этап 1). Состояние поездки выводится из существующей модели без новых полей базы (Room v10 не меняется):
 * активная — выбрана в режиме путешественника и не завершена; запланированная — не завершена и ещё не началась;
 * завершённая — есть дата окончания. «Архив» — отдельное поле, появится на этапе 2 после согласования миграции.
 */
object TripStatus {
    enum class State(val label: String) { ACTIVE("В путешествии"), PLANNED("Планирование"), OPEN("Не начато"), FINISHED("Завершено") }

    fun of(t: TripEntity, activeId: String, now: Long = System.currentTimeMillis()): State = when {
        t.end != null -> State.FINISHED
        t.id == activeId -> State.ACTIVE
        t.start > now -> State.PLANNED
        else -> State.OPEN
    }

    /** Порядок в выборе путешествия: активное, запланированные (ближайшее первым), прочие, завершённые (последнее первым) */
    fun ordered(trips: List<TripEntity>, activeId: String, now: Long = System.currentTimeMillis()): List<Pair<TripEntity, State>> =
        trips.filter { !it.deleted }.map { it to of(it, activeId, now) }.sortedWith(compareBy<Pair<TripEntity, State>> { it.second.ordinal }
            .thenBy { if (it.second == State.FINISHED) -(it.first.end ?: 0L) else it.first.start })

    /** Путешествие по умолчанию для нового чека: активное (как и раньше) — но выбор виден и меняется до сохранения */
    fun defaultFor(trips: List<TripEntity>, activeId: String): String? =
        trips.firstOrNull { it.id == activeId && !it.deleted && it.end == null }?.id
}
