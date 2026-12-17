package com.kurmashev.moneta.data

/**
 * ZENI Status Engine (Onboarding 2.0, ТЗ п.8; Status 2.0 — ТЗ 17.12.2026, STATUS-001…005): единый реестр проверок ZENI.
 *
 * Чистая логика без Android: на вход — снимок уже известного состояния ([Inputs]), на выход — список проверок,
 * разложенных по 10 разделам, и сводка. Сбор снимка (настройки, разрешения Android) — в ui/StatusCenter.kt.
 * Здесь нет сетевых запросов: дорогие проверки (Gemini, целостность) ZENI делает только по кнопке, а сюда приходит
 * их записанный результат.
 *
 * Три разных вопроса не смешиваются (STATUS-001):
 *  - настроена ли функция — процент настройки, только по проверкам с setup = true; «Не настроено» его снижает;
 *  - работает ли она сейчас — предупреждения и ошибки; временный сбой Gemini или интернета процент НЕ снижает;
 *  - выполнялась ли проверка — «Не проверено» нейтрально, не зелёное.
 * Отключённое владельцем («Отключено вами») — не неисправность и в процент не входит.
 */
object StatusEngine {
    enum class State(val label: String) {
        OK("Работает"), NOT_SET("Не настроено"), CHECKING("Проверяется"), WARN("Внимание"), ERROR("Требуется исправление"),
        OFF("Отключено вами"), N_A("Неприменимо"), UNAVAILABLE("Временно недоступно"),
        /** Проверка ещё не выполнялась — нейтрально (STATUS-004) */
        NOT_CHECKED("Не проверено"),
        /** Справочная строка (количество, время) — не оценка */
        INFO("Сведения")
    }

    /** Куда ведёт кнопка исправления */
    enum class Target { PROFILE, CURRENCY, GOOGLE, GEMINI, GEMINI_RECHECK, PUSH, LISTENER_SETTINGS, LISTENER_REBIND, BATTERY,
        POST_NOTIFICATIONS, BANKS, APPEARANCE, SECURITY, DEVICE_SECURITY, UPDATE, INTEGRITY, KN_INTEGRITY, WIZARD_CONTINUE, NONE }

    /** Разделы ZENI Status (STATUS-002) — в порядке ТЗ */
    enum class Group(val title: String) {
        PROFILE("Профиль и основная валюта"), GOOGLE("Google и синхронизация"), BACKUP("Резервное копирование"),
        AI("Gemini и сканер чеков"), BANK("Банковские уведомления"), DATA("Финансовая база данных"),
        KNOWLEDGE("Knowledge Engine и коллекция"), SECURITY("Безопасность"), LOOK("Оформление"),
        APP("Версия приложения и обновления")
    }

    data class Check(
        val id: String, val group: Group, val title: String, val state: State,
        /** Коротко, что сейчас: «Адиль», «KZT», «сегодня в 14:20» */
        val value: String = "",
        /** Причина и последствие — для проблем */
        val cause: String = "", val consequence: String = "",
        val fix: String = "", val target: Target = Target.NONE,
        /** Шаг мастера, который можно пропустить и к которому относится проверка (0 — нет) */
        val step: Int = 0,
        /** Это пункт настройки (входит в процент настройки), а не проверка работоспособности */
        val setup: Boolean = false
    ) {
        val counted get() = state != State.N_A && state != State.OFF && state != State.INFO
        /** Требует внимания владельца */
        val problem get() = state == State.ERROR || state == State.WARN || state == State.UNAVAILABLE || state == State.NOT_SET
    }

    data class Summary(
        /** Процент настройки: настроенные пункты / все применимые и не отключённые пункты настройки */
        val percent: Int, val ready: Int, val total: Int,
        /** Не настроено (пункты настройки) */
        val left: List<Check>,
        /** Отключено вами */
        val skipped: List<Check>,
        val errors: List<Check>,
        /** Предупреждения, включая временные */
        val warnings: List<Check>,
        /** Временно недоступно (часть warnings) */
        val temporary: List<Check>,
        val notChecked: List<Check>,
        /** Всё, что требует внимания: ошибки, затем предупреждения, затем не настроенное */
        val attention: List<Check>
    ) {
        /** Всё настроено — даже если что-то временно не работает */
        val complete get() = left.isEmpty()
        /** Всё настроено и работает */
        val healthy get() = complete && errors.isEmpty() && warnings.isEmpty()
    }

    fun summarize(checks: List<Check>): Summary {
        val setup = checks.filter { it.setup && it.counted }
        val ready = setup.count { it.state != State.NOT_SET }
        val percent = if (setup.isEmpty()) 100 else ready * 100 / setup.size   // вниз: 100% только когда всё настроено
        val errors = checks.filter { it.state == State.ERROR }
        val warnings = checks.filter { it.state == State.WARN || it.state == State.UNAVAILABLE }
        val left = checks.filter { it.state == State.NOT_SET }
        return Summary(percent, ready, setup.size, left, checks.filter { it.state == State.OFF }, errors, warnings,
            checks.filter { it.state == State.UNAVAILABLE }, checks.filter { it.state == State.NOT_CHECKED },
            errors + warnings + left)
    }

    /** Самое важное состояние группы: ошибка → предупреждение → не настроено → не проверено → работает */
    fun worst(checks: List<Check>): State? {
        val order = listOf(State.ERROR, State.WARN, State.UNAVAILABLE, State.NOT_SET, State.NOT_CHECKED, State.CHECKING, State.OK, State.OFF)
        return checks.map { it.state }.filter { it in order }.minByOrNull { order.indexOf(it) }
    }

    /** Снимок состояния. null у разрешений — неизвестно или не бывает на этой версии Android */
    data class Inputs(
        val now: Long,
        val name: String = "",
        val base: String = "",
        val skipped: Set<Int> = emptySet(),
        /** Мастер первой настройки завершён (Setup.finished) */
        val wizardFinished: Boolean = true,
        // Google
        val googleOn: Boolean = false, val googleEmail: String = "", val needSignIn: Boolean = false,
        val sheetId: String = "", val lastSync: Long = 0, val lastSyncOk: Boolean = true, val lastSyncMessage: String = "",
        val dirty: Boolean = false,
        val lastBackup: Long = 0, val backupHeld: String = "", val restoreOffer: Boolean = false,
        // данные
        val migrationBlock: String? = null,
        /** Последняя проверка целостности: время, OK / WARN / ERROR, коротко что нашлось; 0 — не проверялась */
        val integrityAt: Long = 0, val integrityLevel: String = "", val integritySummary: String = "",
        val knIntegrityAt: Long = 0, val knIntegrityLevel: String = "", val knIntegritySummary: String = "",
        /** День последних курсов «yyyy-MM-dd» и свежие ли они (не старше двух дней) */
        val rateDay: String = "", val rateFresh: Boolean = true,
        // Gemini: NONE / ENCRYPTED / PLAIN_FALLBACK / UNREADABLE; результат последней проверки этого ключа (GeminiCheck.Outcome)
        val geminiKey: String = "NONE", val geminiCheck: String = "", val geminiModel: String = "", val geminiCheckAt: Long = 0,
        val geminiOkAt: Long = 0, val geminiDetail: String = "",
        // уведомления банков
        val pushAccess: Boolean = false, val listenerConnected: Boolean? = null, val linkedBanks: Int = 0, val knownBanks: Int = 0,
        val batteryUnrestricted: Boolean? = null, val postNotifications: Boolean? = null,
        val lastPushAt: Long = 0, val inbox: Int = 0,
        // приложение
        val appearanceTouched: Boolean = false, val themeName: String = "",
        val canAuthenticate: Boolean = false, val lockOn: Boolean = false,
        val updateCheckAt: Long = 0, val updateCheckOk: Boolean = true,
        val version: String = ""
    )

    private const val HOUR = 3_600_000L
    private const val DAY = 24 * HOUR

    fun ago(now: Long, t: Long): String {
        val d = now - t
        return when {
            d < 2 * 60_000L -> "только что"
            d < HOUR -> "${d / 60_000L} мин назад"
            d < DAY -> "${d / HOUR} ч назад"
            else -> "${d / DAY} дн назад"
        }
    }

    fun build(i: Inputs): List<Check> {
        val out = ArrayList<Check>()
        val skip = i.skipped

        // ---- 1. Профиль и основная валюта ----
        out += when {
            i.name.isNotBlank() -> Check("profile", Group.PROFILE, "Профиль", State.OK, i.name.trim(), setup = true)
            Setup.PROFILE in skip -> Check("profile", Group.PROFILE, "Профиль", State.OFF, "без имени", step = Setup.PROFILE,
                fix = "Указать имя", target = Target.PROFILE, setup = true)
            else -> Check("profile", Group.PROFILE, "Профиль", State.NOT_SET, "имя не указано",
                cause = "ZENI не знает, как к вам обращаться.", consequence = "Приветствие будет без имени.",
                fix = "Указать имя", target = Target.PROFILE, step = Setup.PROFILE, setup = true)
        }
        out += if (i.base.isNotBlank()) Check("currency", Group.PROFILE, "Основная валюта", State.OK, i.base, setup = true)
        else Check("currency", Group.PROFILE, "Основная валюта", State.NOT_SET, "не выбрана",
            cause = "Основная валюта не выбрана.", consequence = "Итоги и диаграммы не считаются, синхронизация не начинается.",
            fix = "Выбрать", target = Target.CURRENCY, step = Setup.CURRENCY, setup = true)
        out += if (i.wizardFinished) Check("wizard", Group.PROFILE, "Первоначальная настройка", State.INFO, "завершена")
        else Check("wizard", Group.PROFILE, "Первоначальная настройка", State.WARN, "не завершена",
            cause = "Мастер первой настройки начат, но не завершён.", consequence = "Он откроется при следующем запуске ZENI.",
            fix = "Продолжить", target = Target.WIZARD_CONTINUE)

        // ---- 2. Google и синхронизация ----
        out += when {
            i.googleOn && i.needSignIn -> Check("google", Group.GOOGLE, "Аккаунт Google", State.ERROR, i.googleEmail,
                cause = "Вход в Google устарел.", consequence = "Синхронизация и резервные копии остановлены.",
                fix = "Войти снова", target = Target.GOOGLE, step = Setup.GOOGLE, setup = true)
            i.googleOn -> Check("google", Group.GOOGLE, "Аккаунт Google", State.OK, i.googleEmail.ifBlank { "подключён" }, setup = true)
            Setup.GOOGLE in skip -> Check("google", Group.GOOGLE, "Аккаунт Google", State.OFF, "не подключён",
                consequence = "Данные хранятся только на телефоне.", fix = "Подключить", target = Target.GOOGLE,
                step = Setup.GOOGLE, setup = true)
            else -> Check("google", Group.GOOGLE, "Аккаунт Google", State.NOT_SET, "не подключён",
                cause = "Облачное резервное копирование отключено.",
                consequence = "При удалении приложения, поломке или потере телефона данные могут быть потеряны.",
                fix = "Подключить", target = Target.GOOGLE, step = Setup.GOOGLE, setup = true)
        }
        if (!i.googleOn) {
            out += Check("sync", Group.GOOGLE, "Google Таблица", State.N_A, "нужен аккаунт Google")
            out += Check("backup", Group.BACKUP, "Резервная копия на Диске", State.N_A, "нужен аккаунт Google")
        } else {
            out += when {
                i.needSignIn -> Check("sync", Group.GOOGLE, "Google Таблица", State.N_A, "ждёт входа в Google")
                i.restoreOffer -> Check("sync", Group.GOOGLE, "Google Таблица", State.WARN, "ждёт решения о копии",
                    cause = "На Диске есть копии, а вы ещё не решили, восстанавливать ли их.",
                    consequence = "До решения ZENI не пишет ни в таблицу, ни в копии.", fix = "Решить", target = Target.GOOGLE)
                i.lastSync == 0L && i.lastSyncOk -> Check("sync", Group.GOOGLE, "Google Таблица", State.NOT_CHECKED,
                    "синхронизации ещё не было", fix = "Открыть", target = Target.GOOGLE)
                !i.lastSyncOk -> Check("sync", Group.GOOGLE, "Google Таблица", State.ERROR, "последняя синхронизация с ошибкой",
                    cause = i.lastSyncMessage.ifBlank { "Синхронизация не удалась." }.take(200),
                    consequence = "Свежие изменения не попадают в таблицу.", fix = "Открыть", target = Target.GOOGLE)
                i.now - i.lastSync > 2 * DAY -> Check("sync", Group.GOOGLE, "Google Таблица", State.WARN, ago(i.now, i.lastSync),
                    cause = "Синхронизации не было больше двух дней.", consequence = "Таблица может отставать от телефона.",
                    fix = "Синхронизировать", target = Target.GOOGLE)
                else -> Check("sync", Group.GOOGLE, "Google Таблица", State.OK, "синхронизирована " + ago(i.now, i.lastSync))
            }
            if (!i.needSignIn) out += Check("pending", Group.GOOGLE, "Изменения на телефоне", State.INFO,
                if (i.dirty) "ждут отправки" else "всё отправлено")
            out += when {
                i.needSignIn -> Check("backup", Group.BACKUP, "Резервная копия на Диске", State.N_A, "ждёт входа в Google")
                i.backupHeld.isNotBlank() -> Check("backup", Group.BACKUP, "Резервная копия на Диске", State.WARN, "не обновлена защитой",
                    cause = i.backupHeld.take(200), consequence = "Последняя исправная копия сохранена, новая не записана.",
                    fix = "Проверить", target = Target.GOOGLE)
                i.lastBackup == 0L -> Check("backup", Group.BACKUP, "Резервная копия на Диске", State.WARN, "ещё не сделана",
                    cause = "Копии на Диске ещё нет.", consequence = "Восстановиться пока не из чего.", fix = "Сделать копию", target = Target.GOOGLE)
                i.now - i.lastBackup > 3 * DAY -> Check("backup", Group.BACKUP, "Резервная копия на Диске", State.WARN, ago(i.now, i.lastBackup),
                    cause = "Копия старше трёх дней.", consequence = "При восстановлении потеряются изменения за эти дни.",
                    fix = "Сделать копию", target = Target.GOOGLE)
                else -> Check("backup", Group.BACKUP, "Резервная копия на Диске", State.OK, "последняя копия " + ago(i.now, i.lastBackup))
            }
        }

        // ---- 4. Gemini и сканер чеков (STATUS-003) ----
        val gTitle = "Ключ Gemini"
        val okAt = if (i.geminiOkAt > 0) "последний успех " + ago(i.now, i.geminiOkAt) else "успешных проверок ещё не было"
        out += when (i.geminiKey) {
            "NONE" -> if (Setup.GEMINI in skip) Check("gemini", Group.AI, gTitle, State.OFF, "не подключён",
                consequence = "Чеки распознаются только после подключения; вручную вводить можно.", fix = "Подключить",
                target = Target.GEMINI, step = Setup.GEMINI, setup = true)
            else Check("gemini", Group.AI, gTitle, State.NOT_SET, "не подключён",
                cause = "Ключ Gemini не добавлен.", consequence = "Фото чеков не распознаются автоматически.",
                fix = "Подключить", target = Target.GEMINI, step = Setup.GEMINI, setup = true)
            "UNREADABLE" -> Check("gemini", Group.AI, gTitle, State.ERROR, "не читается",
                cause = "Сохранённый ключ не удаётся расшифровать (так бывает после переноса на другой телефон).",
                consequence = "Чеки не распознаются.", fix = "Ввести заново", target = Target.GEMINI, step = Setup.GEMINI, setup = true)
            else -> when (val o = i.geminiCheck) {
                // ключ сохранён, но ни разу не проверялся: не зелёное и не ошибка — «Не проверено»
                "" -> Check("gemini", Group.AI, gTitle, State.NOT_CHECKED, "ключ сохранён",
                    fix = "Проверить", target = Target.GEMINI_RECHECK, setup = true)
                GeminiCheck.Outcome.OK.name -> Check("gemini", Group.AI, gTitle, State.OK,
                    "работает · проверено " + ago(i.now, i.geminiCheckAt), fix = "Проверить снова", target = Target.GEMINI_RECHECK, setup = true)
                // ключ принят, недоступны модели — это отдельная проверка «Модель Gemini»
                GeminiCheck.Outcome.MODEL_UNAVAILABLE.name -> Check("gemini", Group.AI, gTitle, State.OK, "ключ принят",
                    fix = "Проверить снова", target = Target.GEMINI_RECHECK, setup = true)
                else -> {
                    val outcome = runCatching { GeminiCheck.Outcome.valueOf(o) }.getOrDefault(GeminiCheck.Outcome.UNKNOWN)
                    val t = GeminiCheck.text(outcome)
                    when {
                        // временный сбой: ключ настроен; повторить проверку, а не вводить ключ заново
                        GeminiCheck.temporary(outcome) -> Check("gemini", Group.AI, gTitle, State.UNAVAILABLE,
                            t.title.lowercase() + " · " + okAt, cause = t.why, consequence = t.action,
                            fix = "Проверить снова", target = Target.GEMINI_RECHECK, setup = true)
                        outcome == GeminiCheck.Outcome.BAD_KEY || outcome == GeminiCheck.Outcome.BILLING ||
                            outcome == GeminiCheck.Outcome.API_DISABLED -> Check("gemini", Group.AI, gTitle, State.ERROR,
                            t.title.lowercase(), cause = t.why, consequence = t.action,
                            fix = "Заменить ключ", target = Target.GEMINI, setup = true)
                        outcome == GeminiCheck.Outcome.REGION -> Check("gemini", Group.AI, gTitle, State.ERROR,
                            t.title.lowercase(), cause = t.why, consequence = t.action,
                            fix = "Проверить снова", target = Target.GEMINI_RECHECK, setup = true)
                        else -> Check("gemini", Group.AI, gTitle, State.WARN, t.title.lowercase() + " · " + okAt,
                            cause = t.why, consequence = t.action, fix = "Проверить снова", target = Target.GEMINI_RECHECK, setup = true)
                    }
                }
            }
        }
        out += when {
            i.geminiKey == "NONE" || i.geminiKey == "UNREADABLE" -> Check("model", Group.AI, "Модель Gemini", State.N_A, "нужен ключ")
            i.geminiCheck == GeminiCheck.Outcome.OK.name -> Check("model", Group.AI, "Модель Gemini", State.OK, i.geminiModel)
            i.geminiCheck == GeminiCheck.Outcome.MODEL_UNAVAILABLE.name -> Check("model", Group.AI, "Модель Gemini", State.ERROR, "недоступна",
                cause = GeminiCheck.text(GeminiCheck.Outcome.MODEL_UNAVAILABLE).why, consequence = "Чеки не распознаются.",
                fix = "Проверить снова", target = Target.GEMINI_RECHECK)
            else -> Check("model", Group.AI, "Модель Gemini", State.N_A, "проверяется вместе с ключом")
        }

        // ---- 5. Банковские уведомления ----
        out += when {
            i.pushAccess -> Check("push", Group.BANK, "Доступ к уведомлениям", State.OK, "разрешён", setup = true)
            Setup.PUSH in skip -> Check("push", Group.BANK, "Доступ к уведомлениям", State.OFF, "ручной режим",
                consequence = "Операции из уведомлений банков не появляются сами.", fix = "Включить",
                target = Target.LISTENER_SETTINGS, step = Setup.PUSH, setup = true)
            else -> Check("push", Group.BANK, "Доступ к уведомлениям", State.NOT_SET, "не разрешён",
                cause = "ZENI не может читать уведомления банков.", consequence = "Расходы по картам придётся вводить вручную.",
                fix = "Разрешить", target = Target.LISTENER_SETTINGS, step = Setup.PUSH, setup = true)
        }
        if (!i.pushAccess) {
            listOf("listener" to "Служба уведомлений", "banks" to "Банки и счета", "battery" to "Фоновая работа").forEach { (id, t) ->
                out += Check(id, Group.BANK, t, State.N_A, "нужен доступ к уведомлениям")
            }
        } else {
            out += when (i.listenerConnected) {
                true -> Check("listener", Group.BANK, "Служба уведомлений", State.OK, "подключена")
                false -> Check("listener", Group.BANK, "Служба уведомлений", State.WARN, "не подключена",
                    cause = "Доступ разрешён, но Android ещё не подключил службу ZENI.",
                    consequence = "Новые уведомления банков могут не записываться.", fix = "Перезапустить", target = Target.LISTENER_REBIND)
                null -> Check("listener", Group.BANK, "Служба уведомлений", State.NOT_CHECKED, "состояние службы неизвестно")
            }
            out += when {
                i.linkedBanks > 0 -> Check("banks", Group.BANK, "Банки и счета", State.OK, "привязано: ${i.linkedBanks}")
                i.knownBanks > 0 -> Check("banks", Group.BANK, "Банки и счета", State.WARN, "банки не привязаны к счетам",
                    cause = "Уведомления банков приходят, но не привязаны к счетам ZENI.",
                    consequence = "Операции попадают во «Входящие» и ждут, пока вы выберете счёт.", fix = "Привязать", target = Target.BANKS)
                else -> Check("banks", Group.BANK, "Банки и счета", State.NOT_CHECKED, "уведомлений банков ещё не было",
                    fix = "Открыть", target = Target.BANKS)
            }
            out += when (i.batteryUnrestricted) {
                true -> Check("battery", Group.BANK, "Фоновая работа", State.OK, "без ограничений")
                false -> Check("battery", Group.BANK, "Фоновая работа", State.WARN, "ограничена экономией заряда",
                    cause = "Android может останавливать ZENI в фоне.", consequence = "Часть уведомлений банков может потеряться.",
                    fix = "Снять ограничение", target = Target.BATTERY)
                null -> Check("battery", Group.BANK, "Фоновая работа", State.N_A, "")
            }
            out += Check("lastpush", Group.BANK, "Последнее уведомление банка", State.INFO,
                if (i.lastPushAt > 0) ago(i.now, i.lastPushAt) else "ещё не было")
        }
        out += Check("inbox", Group.BANK, "Ждут проверки", State.INFO, if (i.inbox == 0) "нет" else "${i.inbox} — на главной значок 🔔")
        out += when (i.postNotifications) {
            true -> Check("notify", Group.BANK, "Уведомления ZENI", State.OK, "разрешены")
            false -> Check("notify", Group.BANK, "Уведомления ZENI", State.WARN, "запрещены",
                cause = "ZENI не может показывать свои уведомления.",
                consequence = "Вы не увидите сообщения о новых операциях и чеках.", fix = "Разрешить", target = Target.POST_NOTIFICATIONS)
            null -> Check("notify", Group.BANK, "Уведомления ZENI", State.N_A, "")
        }

        // ---- 6. Финансовая база данных (STATUS-004: зелёное — только по результату проверки) ----
        out += if (i.migrationBlock == null) Check("db", Group.DATA, "Синхронизация после обновления базы", State.OK, "не заблокирована")
        else Check("db", Group.DATA, "Синхронизация после обновления базы", State.ERROR, "остановлена",
            cause = i.migrationBlock, consequence = "Пока вы не проверите данные, ZENI не пишет в таблицу и копии.",
            fix = "Подробнее", target = Target.NONE)
        out += integrity("integrity", Group.DATA, "Целостность финансовой базы", i.now, i.integrityAt, i.integrityLevel,
            i.integritySummary, Target.INTEGRITY)
        out += when {
            i.rateDay.isEmpty() -> Check("rates", Group.DATA, "Курсы валют", State.WARN, "не загружены",
                cause = "Курсов валют на телефоне нет.", consequence = "Суммы в других валютах не пересчитываются в основную.",
                fix = "Синхронизировать", target = Target.GOOGLE)
            !i.rateFresh -> Check("rates", Group.DATA, "Курсы валют", State.WARN, "на ${i.rateDay}",
                cause = "Курсы старше двух дней.", consequence = "Пересчёт других валют может быть неточным.",
                fix = "Синхронизировать", target = Target.GOOGLE)
            else -> Check("rates", Group.DATA, "Курсы валют", State.OK, "на ${i.rateDay}")
        }

        // ---- 7. Knowledge Engine и коллекция ----
        out += integrity("kn_integrity", Group.KNOWLEDGE, "Целостность базы знаний", i.now, i.knIntegrityAt, i.knIntegrityLevel,
            i.knIntegritySummary, Target.KN_INTEGRITY)

        // ---- 8. Безопасность ----
        out += when {
            i.lockOn -> Check("lock", Group.SECURITY, "Вход по отпечатку или PIN", State.OK, "включён", setup = true)
            !i.canAuthenticate -> Check("lock", Group.SECURITY, "Вход по отпечатку или PIN", State.N_A, "на телефоне нет блокировки экрана",
                fix = "Настроить телефон", target = Target.DEVICE_SECURITY)
            Setup.SECURITY in skip -> Check("lock", Group.SECURITY, "Вход по отпечатку или PIN", State.OFF, "выключен",
                fix = "Включить", target = Target.SECURITY, step = Setup.SECURITY, setup = true)
            else -> Check("lock", Group.SECURITY, "Вход по отпечатку или PIN", State.NOT_SET, "выключен",
                cause = "ZENI открывается без проверки.", consequence = "Любой, у кого в руках телефон, увидит ваши финансы.",
                fix = "Включить", target = Target.SECURITY, step = Setup.SECURITY, setup = true)
        }
        out += when (i.geminiKey) {
            "ENCRYPTED" -> Check("keystore", Group.SECURITY, "Хранение ключа Gemini", State.OK, "зашифрован (Android Keystore)")
            "PLAIN_FALLBACK" -> Check("keystore", Group.SECURITY, "Хранение ключа Gemini", State.WARN, "без шифрования",
                cause = "Хранилище ключей Android на этом телефоне недоступно — ключ сохранён без шифрования.",
                consequence = "Ключ не попадает в копии и таблицу, но защищён только песочницей приложения.",
                fix = "Ввести заново", target = Target.GEMINI)
            else -> Check("keystore", Group.SECURITY, "Хранение ключа Gemini", State.N_A, "ключа нет")
        }

        // ---- 9. Оформление ----
        val theme = i.themeName.ifBlank { "стандартное" }
        out += when {
            i.appearanceTouched -> Check("look", Group.LOOK, "Оформление", State.OK, theme, setup = true)
            Setup.LOOK in skip -> Check("look", Group.LOOK, "Оформление", State.OFF, theme, fix = "Настроить",
                target = Target.APPEARANCE, step = Setup.LOOK, setup = true)
            else -> Check("look", Group.LOOK, "Оформление", State.OK, theme, setup = true)
        }

        // ---- 10. Версия приложения и обновления ----
        if (i.version.isNotBlank()) out += Check("version", Group.APP, "Версия", State.INFO, i.version)
        out += when {
            i.updateCheckAt == 0L -> Check("update", Group.APP, "Проверка обновлений", State.NOT_CHECKED, "ещё не проверялось",
                fix = "Проверить", target = Target.UPDATE)
            !i.updateCheckOk -> Check("update", Group.APP, "Проверка обновлений", State.UNAVAILABLE, "не удалось проверить",
                cause = "Последняя проверка не дошла до GitHub (нет связи).", consequence = "Новая версия может остаться незамеченной.",
                fix = "Проверить", target = Target.UPDATE)
            i.now - i.updateCheckAt > 7 * DAY -> Check("update", Group.APP, "Проверка обновлений", State.WARN, ago(i.now, i.updateCheckAt),
                cause = "Обновления не проверялись больше недели.", consequence = "Вы можете пропустить исправления.",
                fix = "Проверить", target = Target.UPDATE)
            else -> Check("update", Group.APP, "Проверка обновлений", State.OK, "проверено " + ago(i.now, i.updateCheckAt),
                fix = "Проверить", target = Target.UPDATE)
        }
        return out
    }

    /** Проверка целостности по сохранённому результату: без проверки — «Не проверено», а не зелёное */
    private fun integrity(id: String, g: Group, title: String, now: Long, at: Long, level: String, summary: String, t: Target): Check {
        val whenText = "проверено " + ago(now, at)
        return when {
            at == 0L -> Check(id, g, title, State.NOT_CHECKED, "проверка не выполнялась", fix = "Проверить", target = t)
            level == "ERROR" -> Check(id, g, title, State.ERROR, "$whenText · ${summary.ifBlank { "есть ошибки" }}",
                cause = "Проверка нашла ошибки в связях или суммах.", consequence = "Ничего не исправлено автоматически — нужно посмотреть список.",
                fix = "Проверить снова", target = t)
            level == "WARN" -> Check(id, g, title, State.WARN, "$whenText · ${summary.ifBlank { "есть замечания" }}",
                cause = "Проверка нашла замечания.", consequence = "Данные не изменены; посмотрите список, решение за вами.",
                fix = "Проверить снова", target = t)
            else -> Check(id, g, title, State.OK, "$whenText · ${summary.ifBlank { "нарушений нет" }}", fix = "Проверить снова", target = t)
        }
    }
}
