package com.kurmashev.moneta.data

import android.content.Context
import com.kurmashev.moneta.MonetaApp

/**
 * ZENI Onboarding 2.0 (ТЗ 17.12.2026): прогресс мастера первой настройки и приветствие.
 *
 * Прогресс хранится в отдельном файле настроек «setup» только на этом телефоне: это состояние мастера,
 * а не данные владельца, — в облачную копию оно не попадает. Имя владельца хранится в основных настройках
 * («moneta», ключ userName) и восстанавливается из копии вместе с остальными настройками приложения.
 * Мастер ничего не удаляет и не сбрасывает: повторный запуск только показывает шаги заново.
 */
object Setup {
    const val STEPS = 8

    /** Номера шагов мастера — по ТЗ, в его порядке */
    const val PROFILE = 1
    const val GOOGLE = 2
    const val CURRENCY = 3
    const val GEMINI = 4
    const val PUSH = 5
    const val LOOK = 6
    const val SECURITY = 7
    const val STATUS = 8

    /** Обязательный шаг один — основная валюта: без неё не считаются итоги. Остальные можно пропустить */
    fun optional(step: Int) = step != CURRENCY

    fun title(step: Int) = when (step) {
        PROFILE -> "Знакомство"
        GOOGLE -> "Google и восстановление"
        CURRENCY -> "Основная валюта"
        GEMINI -> "Умный сканер чеков"
        PUSH -> "Уведомления банков"
        LOOK -> "Персонализация"
        SECURITY -> "Безопасность"
        else -> "ZENI Status"
    }

    private fun sp() = MonetaApp.instance.getSharedPreferences("setup", Context.MODE_PRIVATE)

    /** Мастер первой настройки открыт и ещё не завершён — после перезапуска ZENI откроется на том же шаге */
    var active: Boolean
        get() = sp().getBoolean("active", false)
        set(v) = sp().edit().putBoolean("active", v).apply()

    /**
     * Открыть ли мастер при запуске ZENI: только новая установка (валюта не выбрана) или незаконченный мастер.
     * Тем, кто уже пользуется ZENI, мастер сам не показывается — обновление ничего не навязывает и не сбрасывает.
     * Новая установка отмечается как начатый мастер, чтобы после перезапуска продолжить с того же шага.
     */
    fun opensAtLaunch(base: String): Boolean {
        if (base.isEmpty() && !active) { active = true; step = PROFILE }
        return base.isEmpty() || active
    }

    /** Шаг, на котором остановились (1..8) */
    var step: Int
        get() = sp().getInt("step", PROFILE).coerceIn(1, STEPS)
        set(v) = sp().edit().putInt("step", v.coerceIn(1, STEPS)).apply()

    /** Шаги, которые владелец сознательно пропустил («Настроить позже») — ZENI Status показывает их отдельно */
    var skipped: Set<Int>
        get() = sp().getStringSet("skipped", emptySet())!!.mapNotNull { it.toIntOrNull() }.toSet()
        set(v) = sp().edit().putStringSet("skipped", v.map { it.toString() }.toSet()).apply()

    fun skip(step: Int) { skipped = skipped + step }
    /** Шаг всё-таки настроили — он больше не «пропущен» */
    fun unskip(step: Int) { if (step in skipped) skipped = skipped - step }

    /** Мастер пройден до конца хотя бы раз */
    var finished: Boolean
        get() = sp().getBoolean("finished", false)
        set(v) = sp().edit().putBoolean("finished", v).apply()

    /** Последняя проверка ключа Gemini: результат (GeminiCheck.Outcome.name), модель и время. Сам ключ здесь не хранится */
    var geminiCheck: String
        get() = sp().getString("geminiCheck", "") ?: ""
        set(v) = sp().edit().putString("geminiCheck", v).apply()
    var geminiCheckModel: String
        get() = sp().getString("geminiCheckModel", "") ?: ""
        set(v) = sp().edit().putString("geminiCheckModel", v).apply()
    var geminiCheckAt: Long
        get() = sp().getLong("geminiCheckAt", 0)
        set(v) = sp().edit().putLong("geminiCheckAt", v).apply()
    /** Отпечаток ключа (последние 4 символа), для которого записан результат: ключ сменили — результат больше не действует */
    var geminiCheckTail: String
        get() = sp().getString("geminiCheckTail", "") ?: ""
        set(v) = sp().edit().putString("geminiCheckTail", v).apply()

    fun recordGemini(outcome: String, model: String, key: String) {
        sp().edit().putString("geminiCheck", outcome).putString("geminiCheckModel", model)
            .putLong("geminiCheckAt", System.currentTimeMillis()).putString("geminiCheckTail", key.trim().takeLast(4)).apply()
    }

    /** Результат проверки относится к ключу, который сейчас сохранён */
    fun geminiCheckFor(key: String): String = if (key.isNotBlank() && key.trim().takeLast(4) == geminiCheckTail) geminiCheck else ""

    /** Последняя проверка обновлений: время и удалась ли она (для ZENI Status) */
    var updateCheckAt: Long
        get() = sp().getLong("updateCheckAt", 0)
        set(v) = sp().edit().putLong("updateCheckAt", v).apply()
    var updateCheckOk: Boolean
        get() = sp().getBoolean("updateCheckOk", true)
        set(v) = sp().edit().putBoolean("updateCheckOk", v).apply()

    /** Владелец начал без копии с Диска — в мастере это уже решено, повторно не спрашиваем */
    var freshStart: Boolean
        get() = sp().getBoolean("freshStart", false)
        set(v) = sp().edit().putBoolean("freshStart", v).apply()

    // ---------------- Приветствие ----------------

    enum class DayPart(val hello: String) {
        MORNING("Доброе утро"), DAY("Добрый день"), EVENING("Добрый вечер"), NIGHT("Доброй ночи")
    }

    /** Время суток по местному часу: 5–11 утро, 12–16 день, 17–22 вечер, остальное — ночь */
    fun dayPart(hour: Int): DayPart = when (hour) {
        in 5..11 -> DayPart.MORNING
        in 12..16 -> DayPart.DAY
        in 17..22 -> DayPart.EVENING
        else -> DayPart.NIGHT
    }

    /** «Добрый вечер, Адиль»; без имени — нейтрально, «Добрый вечер» */
    fun greeting(hour: Int, name: String): String {
        val n = cleanName(name)
        return dayPart(hour).hello + if (n.isEmpty()) "" else ", $n"
    }

    /** Имя как его ввели: без лишних пробелов и переводов строк, не длиннее 40 символов */
    fun cleanName(name: String): String = name.replace(Regex("\\s+"), " ").trim().take(40)

    fun currentHour(): Int = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
}
