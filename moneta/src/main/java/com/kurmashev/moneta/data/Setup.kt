package com.kurmashev.moneta.data

import android.content.Context
import com.kurmashev.moneta.MonetaApp

/**
 * ZENI Onboarding 2.0 / 2.1 (ТЗ 17.12.2026): жизненный цикл мастера первой настройки, результаты проверок и приветствие.
 *
 * Прогресс хранится в отдельном файле настроек «setup» только на этом телефоне: это состояние мастера,
 * а не данные владельца, — в облачную копию оно не попадает. Имя владельца хранится в основных настройках
 * («moneta», ключ userName) и восстанавливается из копии вместе с остальными настройками приложения.
 * Мастер ничего не удаляет и не сбрасывает: повторный запуск только показывает шаги заново и не меняет [flow].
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

    // ---------------- Жизненный цикл мастера (Onboarding 2.1, ONB-001/002) ----------------
    //
    // Три независимых состояния не смешиваются:
    //  1) завершён ли мастер первой настройки — [flow] (здесь);
    //  2) настроена ли отдельная функция — смотрит ZENI Status по фактическим настройкам (StatusEngine);
    //  3) работает ли функция прямо сейчас — тоже ZENI Status (результаты проверок, разрешения Android).
    // Сбой Gemini, Google, интернета или банка меняет только (3) и никогда не возвращает мастер.

    enum class Flow { NOT_STARTED, IN_PROGRESS, COMPLETED, SKIPPED }

    /**
     * Состояние мастера. В 1.7.26 его не было — при первом чтении переводится из старых отметок один раз:
     * мастер был завершён → COMPLETED; мастер открыт при запуске и не закончен → IN_PROGRESS;
     * валюта уже выбрана (ZENI пользовались до мастера) → COMPLETED — настройки существующих владельцев не сбрасываются;
     * иначе — новая установка, NOT_STARTED.
     */
    var flow: Flow
        get() {
            val v = sp().getString("flow", null)
            if (v != null) return runCatching { Flow.valueOf(v) }.getOrDefault(Flow.COMPLETED)
            val legacy = when {
                sp().getBoolean("finished", false) -> Flow.COMPLETED
                sp().getBoolean("active", false) -> Flow.IN_PROGRESS
                MonetaApp.instance.prefs.baseCurrency.isNotEmpty() -> Flow.COMPLETED
                else -> Flow.NOT_STARTED
            }
            // у незаконченного мастера 1.7.26 шаги до текущего считаются пройденными (кроме пропущенных)
            val edit = sp().edit().putString("flow", legacy.name)
            if (legacy == Flow.IN_PROGRESS && !sp().contains("done"))
                edit.putStringSet("done", (1 until step).filter { it !in skipped }.map { it.toString() }.toSet())
            edit.apply()
            return legacy
        }
        set(v) = sp().edit().putString("flow", v.name).apply()

    /** Первоначальная настройка закончена — полностью или с пропусками («Пропустить всё» тоже считается) */
    val finished: Boolean get() = flow.let { it == Flow.COMPLETED || it == Flow.SKIPPED }

    /**
     * Открыть ли мастер при запуске ZENI: новая установка (валюта не выбрана) или начатый и не законченный мастер.
     * Завершённый мастер после перезапуска и обновления не открывается. Без валюты ZENI работать не может, поэтому
     * при пустой валюте мастер открывается всегда — на шаге валюты, если остальное уже пройдено.
     */
    fun opensAtLaunch(base: String): Boolean {
        if (base.isEmpty() && flow == Flow.NOT_STARTED) { flow = Flow.IN_PROGRESS; step = PROFILE }
        return base.isEmpty() || flow == Flow.IN_PROGRESS
    }

    /** Шаг, на котором стоял мастер (1..8) — только положение; продолжать — с [resumeStep] */
    var step: Int
        get() = sp().getInt("step", PROFILE).coerceIn(1, STEPS)
        set(v) = sp().edit().putInt("step", v.coerceIn(1, STEPS)).apply()

    /** Шаги, которые владелец прошёл кнопкой «Продолжить» */
    var done: Set<Int>
        get() = sp().getStringSet("done", emptySet())!!.mapNotNull { it.toIntOrNull() }.toSet()
        set(v) = sp().edit().putStringSet("done", v.map { it.toString() }.toSet()).apply()

    /** Шаги, которые владелец сознательно пропустил («Настроить позже») — ZENI Status показывает их отдельно */
    var skipped: Set<Int>
        get() = sp().getStringSet("skipped", emptySet())!!.mapNotNull { it.toIntOrNull() }.toSet()
        set(v) = sp().edit().putStringSet("skipped", v.map { it.toString() }.toSet()).apply()

    fun skip(step: Int) { skipped = skipped + step; if (step in done) done = done - step }
    /** Шаг всё-таки настроили — он больше не «пропущен» */
    fun unskip(step: Int) { if (step in skipped) skipped = skipped - step }
    /** Шаг пройден («Продолжить») */
    fun markDone(step: Int) { done = done + step; unskip(step) }

    /**
     * Первый незавершённый шаг (ни пройден, ни пропущен). Валюта без выбранной основной валюты — всегда незавершённая.
     * Все шаги пройдены — последний шаг, ZENI Status, где мастер завершают.
     */
    fun resumeStep(base: String): Int {
        val closed = done + skipped
        return (1..STEPS).firstOrNull { s -> (s == CURRENCY && base.isEmpty()) || s !in closed } ?: STATUS
    }

    /** «Завершить настройку» или «Пропустить всё»: постоянная отметка, мастер больше сам не появляется */
    fun complete(skippedAll: Boolean) {
        val e = sp().edit()
        // повторный проход завершённого мастера с «Пропустить всё» не понижает COMPLETED до SKIPPED
        val next = if (skippedAll && flow != Flow.COMPLETED) Flow.SKIPPED else Flow.COMPLETED
        e.putString("flow", next.name).putLong("completedAt", System.currentTimeMillis()).putInt("step", PROFILE)
        if (!skippedAll) e.putStringSet("done", (done + STATUS).map { it.toString() }.toSet())
        e.apply()
    }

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

    /** Подробности последнего ответа Google: «HTTP 503 UNAVAILABLE: …» — без ключа */
    var geminiCheckDetail: String
        get() = sp().getString("geminiCheckDetail", "") ?: ""
        set(v) = sp().edit().putString("geminiCheckDetail", v).apply()
    /** Последний успешный ответ Gemini этому ключу — проверка по кнопке или распознанный чек */
    var geminiOkAt: Long
        get() = sp().getLong("geminiOkAt", 0)
        set(v) = sp().edit().putLong("geminiOkAt", v).apply()

    fun recordGemini(outcome: String, model: String, key: String, detail: String = "") {
        val tail = key.trim().takeLast(4)
        val now = System.currentTimeMillis()
        val e = sp().edit()
        if (tail != geminiCheckTail) e.putLong("geminiOkAt", 0)   // другой ключ — его успехов ещё не было
        if (outcome == "OK") e.putLong("geminiOkAt", now)
        e.putString("geminiCheck", outcome).putString("geminiCheckModel", model).putLong("geminiCheckAt", now)
            .putString("geminiCheckTail", tail).putString("geminiCheckDetail", detail.take(300)).apply()
    }

    /** Чек распознан: Gemini фактически работает с этим ключом — временный сбой больше не показывается */
    fun recordGeminiWorks(model: String, key: String) = recordGemini("OK", model, key)

    /** Время последнего успеха — только для сохранённого сейчас ключа */
    fun geminiOkAtFor(key: String): Long = if (key.isNotBlank() && key.trim().takeLast(4) == geminiCheckTail) geminiOkAt else 0

    // ---------------- Проверки целостности (STATUS-004) ----------------
    // Результат последней проверки по кнопке «Проверить»: без проверки ZENI Status показывает «Не проверено»,
    // а не зелёный цвет. Количество записей целостность не подтверждает.

    /** kind: "fin" — финансовая база, "kn" — база знаний. level: OK / WARN / ERROR; summary — коротко, что нашлось */
    fun recordIntegrity(kind: String, level: String, summary: String) {
        sp().edit().putLong("integrity_${kind}_at", System.currentTimeMillis()).putString("integrity_${kind}_level", level)
            .putString("integrity_${kind}_summary", summary.take(200)).apply()
    }
    fun integrityAt(kind: String): Long = sp().getLong("integrity_${kind}_at", 0)
    fun integrityLevel(kind: String): String = sp().getString("integrity_${kind}_level", "") ?: ""
    fun integritySummary(kind: String): String = sp().getString("integrity_${kind}_summary", "") ?: ""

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
