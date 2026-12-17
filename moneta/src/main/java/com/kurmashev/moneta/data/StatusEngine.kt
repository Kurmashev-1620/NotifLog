package com.kurmashev.moneta.data

/**
 * ZENI Status Engine (Onboarding 2.0, ТЗ п.8): единый реестр проверок готовности ZENI.
 *
 * Чистая логика без Android: на вход — снимок уже известного состояния ([Inputs]), на выход — список проверок
 * и процент готовности. Сбор снимка (настройки, разрешения Android) — в ui/StatusCenter.kt. Здесь нет сетевых
 * запросов: дорогие проверки (Gemini, облако) ZENI делает только по кнопке, а сюда приходит их записанный результат.
 *
 * Правила: процент считается по применимым и не отключённым владельцем проверкам; «Готово» только если проверка
 * действительно прошла (не проверялось — не зелёное); пропущенные владельцем показываются отдельно и в процент не входят.
 */
object StatusEngine {
    enum class State(val label: String) {
        OK("Готово"), NOT_SET("Не настроено"), CHECKING("Проверяется"), WARN("Внимание"), ERROR("Ошибка"),
        OFF("Отключено вами"), N_A("Неприменимо"), UNAVAILABLE("Временно недоступно")
    }

    /** Куда ведёт кнопка исправления */
    enum class Target { PROFILE, CURRENCY, GOOGLE, GEMINI, PUSH, LISTENER_SETTINGS, LISTENER_REBIND, BATTERY, POST_NOTIFICATIONS,
        BANKS, APPEARANCE, SECURITY, DEVICE_SECURITY, UPDATE, NONE }

    enum class Group(val title: String) { BASIC("Основное"), CLOUD("Google и копии"), AI("Сканер чеков"), BANK("Уведомления банков"),
        APP("Приложение") }

    data class Check(
        val id: String, val group: Group, val title: String, val state: State,
        /** Коротко, что сейчас: «Адиль», «KZT», «сегодня в 14:20» */
        val value: String = "",
        /** Причина и последствие — для проблем */
        val cause: String = "", val consequence: String = "",
        val fix: String = "", val target: Target = Target.NONE,
        /** Шаг мастера, который можно пропустить и к которому относится проверка (0 — нет) */
        val step: Int = 0
    ) {
        val counted get() = state != State.N_A && state != State.OFF
        val problem get() = counted && state != State.OK
    }

    data class Summary(val percent: Int, val ready: Int, val total: Int, val left: List<Check>, val skipped: List<Check>,
                       val errors: Int) {
        val complete get() = total > 0 && ready == total
    }

    fun summarize(checks: List<Check>): Summary {
        val counted = checks.filter { it.counted }
        val ready = counted.count { it.state == State.OK }
        val percent = if (counted.isEmpty()) 0 else ready * 100 / counted.size   // вниз: 100% только когда всё готово
        val order = listOf(State.ERROR, State.WARN, State.NOT_SET, State.UNAVAILABLE, State.CHECKING)
        return Summary(percent, ready, counted.size, counted.filter { it.problem }.sortedBy { order.indexOf(it.state) },
            checks.filter { it.state == State.OFF }, counted.count { it.state == State.ERROR })
    }

    /** Снимок состояния. null у разрешений — неизвестно или не бывает на этой версии Android */
    data class Inputs(
        val now: Long,
        val name: String = "",
        val base: String = "",
        val skipped: Set<Int> = emptySet(),
        // Google
        val googleOn: Boolean = false, val googleEmail: String = "", val needSignIn: Boolean = false,
        val sheetId: String = "", val lastSync: Long = 0, val lastSyncOk: Boolean = true, val lastSyncMessage: String = "",
        val lastBackup: Long = 0, val backupHeld: String = "", val restoreOffer: Boolean = false,
        // данные
        val migrationBlock: String? = null,
        // Gemini: NONE / ENCRYPTED / PLAIN_FALLBACK / UNREADABLE; результат последней проверки этого ключа (GeminiCheck.Outcome)
        val geminiKey: String = "NONE", val geminiCheck: String = "", val geminiModel: String = "", val geminiCheckAt: Long = 0,
        // уведомления банков
        val pushAccess: Boolean = false, val listenerConnected: Boolean? = null, val linkedBanks: Int = 0, val knownBanks: Int = 0,
        val batteryUnrestricted: Boolean? = null, val postNotifications: Boolean? = null,
        // приложение
        val appearanceTouched: Boolean = false,
        val canAuthenticate: Boolean = false, val lockOn: Boolean = false,
        val updateCheckAt: Long = 0, val updateCheckOk: Boolean = true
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

        // ---- Основное ----
        out += when {
            i.name.isNotBlank() -> Check("profile", Group.BASIC, "Профиль", State.OK, i.name.trim())
            Setup.PROFILE in skip -> Check("profile", Group.BASIC, "Профиль", State.OFF, "без имени", step = Setup.PROFILE,
                fix = "Указать имя", target = Target.PROFILE)
            else -> Check("profile", Group.BASIC, "Профиль", State.NOT_SET, "имя не указано",
                cause = "ZENI не знает, как к вам обращаться.", consequence = "Приветствие будет без имени.",
                fix = "Указать имя", target = Target.PROFILE, step = Setup.PROFILE)
        }
        out += if (i.base.isNotBlank()) Check("currency", Group.BASIC, "Основная валюта", State.OK, i.base)
        else Check("currency", Group.BASIC, "Основная валюта", State.ERROR, "не выбрана",
            cause = "Основная валюта не выбрана.", consequence = "Итоги и диаграммы не считаются, синхронизация не начинается.",
            fix = "Выбрать", target = Target.CURRENCY, step = Setup.CURRENCY)
        out += if (i.migrationBlock == null) Check("db", Group.BASIC, "База данных на телефоне", State.OK, "проверки после обновления пройдены")
        else Check("db", Group.BASIC, "База данных на телефоне", State.ERROR, "нужна проверка",
            cause = i.migrationBlock, consequence = "Пока вы не проверите данные, ZENI не пишет в таблицу и копии.",
            fix = "Подробнее", target = Target.NONE)

        // ---- Google и копии ----
        out += when {
            i.googleOn && i.needSignIn -> Check("google", Group.CLOUD, "Аккаунт Google", State.ERROR, i.googleEmail,
                cause = "Вход в Google устарел.", consequence = "Синхронизация и резервные копии остановлены.",
                fix = "Войти снова", target = Target.GOOGLE, step = Setup.GOOGLE)
            i.googleOn -> Check("google", Group.CLOUD, "Аккаунт Google", State.OK, i.googleEmail.ifBlank { "подключён" })
            Setup.GOOGLE in skip -> Check("google", Group.CLOUD, "Аккаунт Google", State.OFF, "не подключён",
                consequence = "Данные хранятся только на телефоне.", fix = "Подключить", target = Target.GOOGLE, step = Setup.GOOGLE)
            else -> Check("google", Group.CLOUD, "Аккаунт Google", State.NOT_SET, "не подключён",
                cause = "Облачное резервное копирование отключено.",
                consequence = "При удалении приложения, поломке или потере телефона данные могут быть потеряны.",
                fix = "Подключить", target = Target.GOOGLE, step = Setup.GOOGLE)
        }
        if (!i.googleOn) {
            out += Check("sync", Group.CLOUD, "Google Таблица", State.N_A, "нужен аккаунт Google")
            out += Check("backup", Group.CLOUD, "Резервная копия на Диске", State.N_A, "нужен аккаунт Google")
        } else {
            out += when {
                i.restoreOffer -> Check("sync", Group.CLOUD, "Google Таблица", State.WARN, "ждёт решения о копии",
                    cause = "На Диске есть копии, а вы ещё не решили, восстанавливать ли их.",
                    consequence = "До решения ZENI не пишет ни в таблицу, ни в копии.", fix = "Решить", target = Target.GOOGLE)
                i.lastSync == 0L && i.lastSyncOk -> Check("sync", Group.CLOUD, "Google Таблица", State.WARN, "ещё не синхронизировалась",
                    cause = "Первой синхронизации ещё не было.", consequence = "В таблице пока нет ваших данных.",
                    fix = "Открыть", target = Target.GOOGLE)
                !i.lastSyncOk -> Check("sync", Group.CLOUD, "Google Таблица", State.ERROR, "последняя синхронизация с ошибкой",
                    cause = i.lastSyncMessage.ifBlank { "Синхронизация не удалась." }.take(200),
                    consequence = "Свежие изменения не попадают в таблицу.", fix = "Открыть", target = Target.GOOGLE)
                i.now - i.lastSync > 2 * DAY -> Check("sync", Group.CLOUD, "Google Таблица", State.WARN, ago(i.now, i.lastSync),
                    cause = "Синхронизации не было больше двух дней.", consequence = "Таблица может отставать от телефона.",
                    fix = "Синхронизировать", target = Target.GOOGLE)
                else -> Check("sync", Group.CLOUD, "Google Таблица", State.OK, ago(i.now, i.lastSync))
            }
            out += when {
                i.backupHeld.isNotBlank() -> Check("backup", Group.CLOUD, "Резервная копия на Диске", State.WARN, "не обновлена защитой",
                    cause = i.backupHeld.take(200), consequence = "Последняя исправная копия сохранена, новая не записана.",
                    fix = "Проверить", target = Target.GOOGLE)
                i.lastBackup == 0L -> Check("backup", Group.CLOUD, "Резервная копия на Диске", State.WARN, "ещё не сделана",
                    cause = "Копии на Диске ещё нет.", consequence = "Восстановиться пока не из чего.", fix = "Сделать копию", target = Target.GOOGLE)
                i.now - i.lastBackup > 3 * DAY -> Check("backup", Group.CLOUD, "Резервная копия на Диске", State.WARN, ago(i.now, i.lastBackup),
                    cause = "Копия старше трёх дней.", consequence = "При восстановлении потеряются изменения за эти дни.",
                    fix = "Сделать копию", target = Target.GOOGLE)
                else -> Check("backup", Group.CLOUD, "Резервная копия на Диске", State.OK, ago(i.now, i.lastBackup))
            }
        }

        // ---- Сканер чеков ----
        val gTitle = "Ключ Gemini"
        out += when (i.geminiKey) {
            "NONE" -> if (Setup.GEMINI in skip) Check("gemini", Group.AI, gTitle, State.OFF, "не подключён",
                consequence = "Чеки распознаются только после подключения; вручную вводить можно.", fix = "Подключить",
                target = Target.GEMINI, step = Setup.GEMINI)
            else Check("gemini", Group.AI, gTitle, State.NOT_SET, "не подключён",
                cause = "Ключ Gemini не добавлен.", consequence = "Фото чеков не распознаются автоматически.",
                fix = "Подключить", target = Target.GEMINI, step = Setup.GEMINI)
            "UNREADABLE" -> Check("gemini", Group.AI, gTitle, State.ERROR, "не читается",
                cause = "Сохранённый ключ не удаётся расшифровать (так бывает после переноса на другой телефон).",
                consequence = "Чеки не распознаются.", fix = "Ввести заново", target = Target.GEMINI, step = Setup.GEMINI)
            else -> {
                val plain = i.geminiKey == "PLAIN_FALLBACK"
                when (val o = i.geminiCheck) {
                    "" -> Check("gemini", Group.AI, gTitle, State.WARN, "сохранён, не проверялся",
                        cause = "Ключ ещё не проверяли здесь.", consequence = "Неизвестно, примет ли его Google.",
                        fix = "Проверить", target = Target.GEMINI)
                    GeminiCheck.Outcome.OK.name -> if (plain) Check("gemini", Group.AI, gTitle, State.WARN, "работает, без шифрования",
                        cause = "Хранилище ключей Android недоступно — ключ сохранён без шифрования.",
                        consequence = "Ключ защищён слабее обычного.", fix = "Подробнее", target = Target.GEMINI)
                    else Check("gemini", Group.AI, gTitle, State.OK, "работает · ${ago(i.now, i.geminiCheckAt)}")
                    else -> {
                        val outcome = runCatching { GeminiCheck.Outcome.valueOf(o) }.getOrDefault(GeminiCheck.Outcome.UNKNOWN)
                        val t = GeminiCheck.text(outcome)
                        val st = when (outcome) {
                            GeminiCheck.Outcome.BAD_KEY, GeminiCheck.Outcome.REGION, GeminiCheck.Outcome.BILLING,
                            GeminiCheck.Outcome.API_DISABLED -> State.ERROR
                            GeminiCheck.Outcome.NO_INTERNET, GeminiCheck.Outcome.TEMPORARY, GeminiCheck.Outcome.QUOTA -> State.UNAVAILABLE
                            else -> State.WARN
                        }
                        Check("gemini", Group.AI, gTitle, st, t.title.lowercase(), cause = t.why, consequence = t.action,
                            fix = "Проверить снова", target = Target.GEMINI)
                    }
                }
            }
        }
        out += when {
            i.geminiCheck == GeminiCheck.Outcome.OK.name -> Check("model", Group.AI, "Модель Gemini", State.OK, i.geminiModel)
            i.geminiCheck == GeminiCheck.Outcome.MODEL_UNAVAILABLE.name -> Check("model", Group.AI, "Модель Gemini", State.ERROR, "недоступна",
                cause = GeminiCheck.text(GeminiCheck.Outcome.MODEL_UNAVAILABLE).why, consequence = "Чеки не распознаются.",
                fix = "Проверить снова", target = Target.GEMINI)
            else -> Check("model", Group.AI, "Модель Gemini", State.N_A, "проверяется вместе с ключом")
        }

        // ---- Уведомления банков ----
        out += when {
            i.pushAccess -> Check("push", Group.BANK, "Доступ к уведомлениям", State.OK, "разрешён")
            Setup.PUSH in skip -> Check("push", Group.BANK, "Доступ к уведомлениям", State.OFF, "ручной режим",
                consequence = "Операции из уведомлений банков не появляются сами.", fix = "Включить",
                target = Target.LISTENER_SETTINGS, step = Setup.PUSH)
            else -> Check("push", Group.BANK, "Доступ к уведомлениям", State.NOT_SET, "не разрешён",
                cause = "ZENI не может читать уведомления банков.", consequence = "Расходы по картам придётся вводить вручную.",
                fix = "Разрешить", target = Target.LISTENER_SETTINGS, step = Setup.PUSH)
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
                null -> Check("listener", Group.BANK, "Служба уведомлений", State.CHECKING, "проверяется")
            }
            out += when {
                i.linkedBanks > 0 -> Check("banks", Group.BANK, "Банки и счета", State.OK, "привязано: ${i.linkedBanks}")
                i.knownBanks > 0 -> Check("banks", Group.BANK, "Банки и счета", State.NOT_SET, "банки не привязаны к счетам",
                    cause = "Уведомления банков приходят, но не привязаны к счетам ZENI.",
                    consequence = "Операции попадают во «Входящие» и ждут, пока вы выберете счёт.", fix = "Привязать", target = Target.BANKS)
                else -> Check("banks", Group.BANK, "Банки и счета", State.WARN, "уведомлений банков ещё не было",
                    cause = "ZENI ещё не видел ни одного уведомления банка.",
                    consequence = "Привязать банк к счёту можно после первого уведомления.", fix = "Открыть", target = Target.BANKS)
            }
            out += when (i.batteryUnrestricted) {
                true -> Check("battery", Group.BANK, "Фоновая работа", State.OK, "без ограничений")
                false -> Check("battery", Group.BANK, "Фоновая работа", State.WARN, "ограничена экономией заряда",
                    cause = "Android может останавливать ZENI в фоне.", consequence = "Часть уведомлений банков может потеряться.",
                    fix = "Снять ограничение", target = Target.BATTERY)
                null -> Check("battery", Group.BANK, "Фоновая работа", State.N_A, "")
            }
        }
        out += when (i.postNotifications) {
            true -> Check("notify", Group.BANK, "Уведомления ZENI", State.OK, "разрешены")
            false -> Check("notify", Group.BANK, "Уведомления ZENI", State.WARN, "запрещены",
                cause = "ZENI не может показывать свои уведомления.",
                consequence = "Вы не увидите сообщения о новых операциях и чеках.", fix = "Разрешить", target = Target.POST_NOTIFICATIONS)
            null -> Check("notify", Group.BANK, "Уведомления ZENI", State.N_A, "")
        }

        // ---- Приложение ----
        out += when {
            i.appearanceTouched -> Check("look", Group.APP, "Оформление", State.OK, "настроено вами")
            Setup.LOOK in skip -> Check("look", Group.APP, "Оформление", State.OFF, "стандартное", fix = "Настроить",
                target = Target.APPEARANCE, step = Setup.LOOK)
            else -> Check("look", Group.APP, "Оформление", State.OK, "стандартное")
        }
        out += when {
            i.lockOn -> Check("lock", Group.APP, "Вход по отпечатку или PIN", State.OK, "включён")
            !i.canAuthenticate -> Check("lock", Group.APP, "Вход по отпечатку или PIN", State.N_A, "на телефоне нет блокировки экрана",
                fix = "Настроить телефон", target = Target.DEVICE_SECURITY)
            Setup.SECURITY in skip -> Check("lock", Group.APP, "Вход по отпечатку или PIN", State.OFF, "выключен",
                fix = "Включить", target = Target.SECURITY, step = Setup.SECURITY)
            else -> Check("lock", Group.APP, "Вход по отпечатку или PIN", State.NOT_SET, "выключен",
                cause = "ZENI открывается без проверки.", consequence = "Любой, у кого в руках телефон, увидит ваши финансы.",
                fix = "Включить", target = Target.SECURITY, step = Setup.SECURITY)
        }
        out += when {
            i.updateCheckAt == 0L -> Check("update", Group.APP, "Проверка обновлений", State.WARN, "ещё не проверялось",
                cause = "ZENI ещё не проверял новые версии.", consequence = "Вы можете пропустить исправления.",
                fix = "Проверить", target = Target.UPDATE)
            !i.updateCheckOk -> Check("update", Group.APP, "Проверка обновлений", State.UNAVAILABLE, "не удалось проверить",
                cause = "Последняя проверка не дошла до GitHub (нет связи).", consequence = "Новая версия может остаться незамеченной.",
                fix = "Проверить", target = Target.UPDATE)
            i.now - i.updateCheckAt > 7 * DAY -> Check("update", Group.APP, "Проверка обновлений", State.WARN, ago(i.now, i.updateCheckAt),
                cause = "Обновления не проверялись больше недели.", consequence = "Вы можете пропустить исправления.",
                fix = "Проверить", target = Target.UPDATE)
            else -> Check("update", Group.APP, "Проверка обновлений", State.OK, ago(i.now, i.updateCheckAt))
        }
        return out
    }
}
