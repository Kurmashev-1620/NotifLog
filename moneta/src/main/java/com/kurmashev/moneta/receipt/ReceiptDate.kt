package com.kurmashev.moneta.receipt

import java.util.Calendar

/**
 * Проверка года в распознанной дате чека. Нейросеть иногда читает год неверно (короткая запись «09.12.20», плохая печать):
 * чек сфотографирован сегодня, а дата — 2020 год. Если день и месяц совпадают с недавней датой (до 45 дней до съёмки),
 * а распознанный год — далеко, предлагается тот же день и месяц в году съёмки (или прошлом). Исходный ответ не меняется.
 */
object ReceiptDate {
    private const val DAY = 86_400_000L

    /** Исправленная дата или null, если дата правдоподобна или исправить однозначно нельзя */
    fun fix(date: Long, shotAt: Long): Long? {
        if (date <= 0 || shotAt <= 0) return null
        if (kotlin.math.abs(shotAt - date) <= 180 * DAY) return null
        val src = Calendar.getInstance().apply { timeInMillis = date }
        val shotYear = Calendar.getInstance().apply { timeInMillis = shotAt }.get(Calendar.YEAR)
        val cands = listOf(shotYear, shotYear - 1).map { y -> (src.clone() as Calendar).apply { set(Calendar.YEAR, y) }.timeInMillis }
            .filter { c -> c <= shotAt + DAY && shotAt - c <= 45 * DAY }
        return cands.singleOrNull()
    }

    /** Время съёмки чека: создание записи, для старых чеков — последнее изменение */
    fun shotAt(createdAt: Long, updatedAt: Long) = if (createdAt > 0) createdAt else updatedAt
}
