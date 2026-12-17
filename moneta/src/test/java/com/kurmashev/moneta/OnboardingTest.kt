package com.kurmashev.moneta

import android.content.Context
import com.kurmashev.moneta.data.GeminiCheck
import com.kurmashev.moneta.data.GeminiCheck.Outcome
import com.kurmashev.moneta.data.PrefsBackup
import com.kurmashev.moneta.data.Setup
import com.kurmashev.moneta.data.StatusEngine
import com.kurmashev.moneta.data.StatusEngine.State
import com.kurmashev.moneta.google.GoogleSync
import com.kurmashev.moneta.ui.healthLines
import com.kurmashev.moneta.ui.integrityResult
import com.kurmashev.moneta.ui.leftText
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * ZENI Onboarding 2.0 и ZENI Status (ТЗ 17.12.2026, п.15). Данные вымышленные.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OnboardingTest {
    private val app get() = MonetaApp.instance
    private val prefs get() = app.prefs

    @Before fun reset() {
        app.getSharedPreferences("setup", Context.MODE_PRIVATE).edit().clear().commit()
        prefs.userName = ""
    }

    // ---------- Приветствие ----------

    @Test fun greeting_byLocalHour() {
        assertEquals("Доброе утро, Адиль", Setup.greeting(5, "Адиль"))
        assertEquals("Доброе утро, Адиль", Setup.greeting(11, "Адиль"))
        assertEquals("Добрый день, Адиль", Setup.greeting(12, "Адиль"))
        assertEquals("Добрый день, Адиль", Setup.greeting(16, "Адиль"))
        assertEquals("Добрый вечер, Адиль", Setup.greeting(17, "Адиль"))
        assertEquals("Добрый вечер, Адиль", Setup.greeting(22, "Адиль"))
        assertEquals("Доброй ночи, Адиль", Setup.greeting(23, "Адиль"))
        assertEquals("Доброй ночи, Адиль", Setup.greeting(0, "Адиль"))
        assertEquals("Доброй ночи, Адиль", Setup.greeting(4, "Адиль"))
    }

    @Test fun greeting_withoutName_isNeutral() {
        assertEquals("Добрый вечер", Setup.greeting(19, ""))
        assertEquals("Добрый вечер", Setup.greeting(19, "   \n "))
    }

    @Test fun name_isCleaned() {
        assertEquals("Тест Тестов", Setup.cleanName("  Тест \n  Тестов "))
        assertEquals(40, Setup.cleanName("а".repeat(100)).length)
        prefs.userName = "  Тест  "
        assertEquals("Тест", prefs.userName)
    }

    // ---------- Прогресс мастера ----------

    private fun sp() = app.getSharedPreferences("setup", Context.MODE_PRIVATE)

    @Test fun progress_survivesAndSkipsAreRemembered() {
        Setup.flow = Setup.Flow.IN_PROGRESS; Setup.step = Setup.GEMINI
        Setup.skip(Setup.GOOGLE); Setup.skip(Setup.PUSH); Setup.unskip(Setup.PUSH)
        assertEquals(Setup.Flow.IN_PROGRESS, Setup.flow)
        assertEquals(Setup.GEMINI, Setup.step)
        assertEquals(setOf(Setup.GOOGLE), Setup.skipped)
        Setup.step = 99
        assertEquals("шаг не выходит за пределы мастера", Setup.STEPS, Setup.step)
    }

    @Test fun wizard_opensOnlyForNewInstallOrUnfinished() {
        val base = prefs.baseCurrency
        try {
            prefs.baseCurrency = "KZT"
            assertFalse("у того, кто уже пользуется ZENI, мастер сам не открывается", Setup.opensAtLaunch("KZT"))
            assertEquals("старый пользователь считается прошедшим настройку", Setup.Flow.COMPLETED, Setup.flow)
            sp().edit().clear().commit()
            prefs.baseCurrency = ""
            wizardNewInstall()
        } finally { prefs.baseCurrency = base }
    }

    private fun wizardNewInstall() {
        assertTrue("новая установка", Setup.opensAtLaunch(""))
        assertEquals(Setup.Flow.IN_PROGRESS, Setup.flow)
        assertEquals(Setup.PROFILE, Setup.step)
        Setup.step = Setup.PUSH
        assertTrue("после перезапуска продолжается с того же шага", Setup.opensAtLaunch(""))
        assertEquals(Setup.PUSH, Setup.step)
        assertTrue("валюту выбрали, мастер не закончен — продолжаем", Setup.opensAtLaunch("KZT"))
        Setup.complete(skippedAll = false)
        assertFalse("после завершения мастер больше не открывается", Setup.opensAtLaunch("KZT"))
    }

    // ---------- Жизненный цикл мастера (ONB-001, ONB-002) ----------

    @Test fun flow_legacyUsersAreNotReset() {
        sp().edit().putBoolean("finished", true).commit()
        assertEquals("прошёл мастер в 2.0", Setup.Flow.COMPLETED, Setup.flow)
        assertTrue(Setup.finished)

        sp().edit().clear().putBoolean("active", true).putInt("step", Setup.GEMINI).commit()
        assertEquals("мастер был открыт в 2.0 — продолжается", Setup.Flow.IN_PROGRESS, Setup.flow)
        assertEquals("шаги до текущего считаются пройденными", Setup.GEMINI, Setup.resumeStep("KZT"))

        sp().edit().clear().commit()
        prefs.userName = ""
        val base = prefs.baseCurrency
        try {
            prefs.baseCurrency = "KZT"
            assertEquals("валюта уже выбрана — пользователь ZENI до мастера", Setup.Flow.COMPLETED, Setup.flow)
            sp().edit().clear().commit()
            prefs.baseCurrency = ""
            assertEquals("новая установка", Setup.Flow.NOT_STARTED, Setup.flow)
            assertFalse(Setup.finished)
        } finally { prefs.baseCurrency = base }
    }

    @Test fun resume_startsAtFirstUnfinishedStep() {
        Setup.flow = Setup.Flow.IN_PROGRESS
        assertEquals("без валюты — сразу к валюте не раньше профиля", Setup.PROFILE, Setup.resumeStep(""))
        Setup.markDone(Setup.PROFILE); Setup.markDone(Setup.CURRENCY); Setup.skip(Setup.GOOGLE)
        assertEquals(Setup.GEMINI, Setup.resumeStep("KZT"))
        Setup.markDone(Setup.GOOGLE)
        assertFalse("отмеченный пройденным больше не пропущен", Setup.GOOGLE in Setup.skipped)
        (Setup.GEMINI until Setup.STATUS).forEach { Setup.skip(it) }
        assertEquals("остался только экран состояния", Setup.STATUS, Setup.resumeStep("KZT"))
    }

    @Test fun complete_allSteps_isPermanent() {
        Setup.flow = Setup.Flow.IN_PROGRESS
        (1 until Setup.STATUS).forEach { Setup.markDone(it) }
        Setup.complete(skippedAll = false)
        assertEquals(Setup.Flow.COMPLETED, Setup.flow)
        assertTrue(Setup.finished)
        assertFalse(Setup.opensAtLaunch("KZT"))
        // «перезапуск» и «обновление»: настройки мастера читаются заново из файла — состояние то же
        assertEquals(Setup.Flow.COMPLETED, Setup.Flow.valueOf(sp().getString("flow", "")!!))
    }

    @Test fun complete_withSkippedSteps_countsAsFinished() {
        Setup.flow = Setup.Flow.IN_PROGRESS
        Setup.markDone(Setup.PROFILE); Setup.markDone(Setup.CURRENCY)
        (Setup.GOOGLE until Setup.STATUS).forEach { Setup.skip(it) }
        Setup.complete(skippedAll = false)
        assertEquals(Setup.Flow.COMPLETED, Setup.flow)
        assertTrue(Setup.finished)
        assertTrue("пропущенные шаги помнятся — их настраивают потом", Setup.GOOGLE in Setup.skipped)
    }

    @Test fun skipWholeWizard_countsAsFinished() {
        Setup.flow = Setup.Flow.IN_PROGRESS
        Setup.complete(skippedAll = true)
        assertEquals(Setup.Flow.SKIPPED, Setup.flow)
        assertTrue(Setup.finished)
        assertFalse(Setup.opensAtLaunch("KZT"))
    }

    @Test fun manualRerun_doesNotUndoCompletion() {
        Setup.flow = Setup.Flow.IN_PROGRESS
        Setup.complete(skippedAll = false)
        // повторный проход: шаги отмечаются, мастер закрыт пропуском всего — завершённое не превращается в «пропущено»
        Setup.markDone(Setup.PROFILE)
        Setup.complete(skippedAll = true)
        assertEquals(Setup.Flow.COMPLETED, Setup.flow)
    }

    @Test fun temporaryGeminiError_doesNotResetWizard() {
        Setup.flow = Setup.Flow.IN_PROGRESS
        Setup.complete(skippedAll = false)
        Setup.recordGemini("TEMPORARY", "gemini-test", "AIzaFAKE0000000000000000001234")
        Setup.recordGemini("NO_INTERNET", "gemini-test", "AIzaFAKE0000000000000000001234")
        assertEquals(Setup.Flow.COMPLETED, Setup.flow)
        assertFalse(Setup.opensAtLaunch("KZT"))
    }

    @Test fun geminiSuccessTime_isRememberedForThisKey() {
        val key = "AIzaFAKE0000000000000000001234"
        assertEquals(0L, Setup.geminiOkAtFor(key))
        Setup.recordGeminiWorks("gemini-test", key)
        val okAt = Setup.geminiOkAtFor(key)
        assertTrue(okAt > 0)
        Setup.recordGemini("TEMPORARY", "gemini-test", key, "HTTP 503 UNAVAILABLE: test")
        assertEquals("временный сбой не стирает последний успех", okAt, Setup.geminiOkAtFor(key))
        assertEquals("HTTP 503 UNAVAILABLE: test", Setup.geminiCheckDetail)
        Setup.recordGemini("TEMPORARY", "gemini-test", "AIzaFAKE0000000000000000005678")
        assertEquals("новый ключ — успехов ещё не было", 0L, Setup.geminiOkAtFor("AIzaFAKE0000000000000000005678"))
    }

    @Test fun integrity_notCheckedUntilRecorded() {
        assertEquals(0L, Setup.integrityAt("fin"))
        Setup.recordIntegrity("fin", "OK", "нарушений нет")
        assertTrue(Setup.integrityAt("fin") > 0)
        assertEquals("OK", Setup.integrityLevel("fin"))
        assertEquals(0L, Setup.integrityAt("kn"))
    }

    @Test fun integrityResult_worstLevelCounts() {
        assertEquals("OK" to "нарушений нет", integrityResult(listOf("ERROR" to 0, "INFO" to 5)))
        assertEquals("WARN", integrityResult(listOf("WARN" to 2, "INFO" to 1)).first)
        assertEquals("ERROR" to "ошибок 1, замечаний 2", integrityResult(listOf("ERROR" to 1, "WARN" to 2)))
    }

    @Test fun geminiCheck_belongsToTheSavedKeyOnly() {
        Setup.recordGemini("OK", "gemini-test", "AIzaFAKE0000000000000000001234")
        assertEquals("OK", Setup.geminiCheckFor("AIzaFAKE0000000000000000001234"))
        assertEquals("ключ сменили — старая проверка не считается", "", Setup.geminiCheckFor("AIzaFAKE0000000000000000005678"))
        assertEquals("", Setup.geminiCheckFor(""))
        assertFalse("сам ключ в настройках мастера не хранится",
            app.getSharedPreferences("setup", Context.MODE_PRIVATE).all.values.any { it.toString().contains("FAKE") })
    }

    // ---------- Проверка ключа Gemini ----------

    @Test fun gemini_errorsAreDistinguished() {
        assertEquals(Outcome.BAD_KEY, GeminiCheck.classify(400, "INVALID_ARGUMENT", "API key not valid. Please pass a valid API key."))
        assertEquals(Outcome.BAD_KEY, GeminiCheck.classify(400, "INVALID_ARGUMENT", "API key expired. Please renew the API key."))
        assertEquals(Outcome.BAD_KEY, GeminiCheck.classify(403, "PERMISSION_DENIED", "Your API key was reported as leaked."))
        assertEquals(Outcome.REGION, GeminiCheck.classify(400, "FAILED_PRECONDITION", "User location is not supported for the API use."))
        assertEquals(Outcome.QUOTA, GeminiCheck.classify(429, "RESOURCE_EXHAUSTED", "Quota exceeded"))
        assertEquals(Outcome.MODEL_UNAVAILABLE, GeminiCheck.classify(404, "NOT_FOUND", "models/gemini-x is not found for API version v1beta"))
        assertEquals(Outcome.BILLING, GeminiCheck.classify(400, "FAILED_PRECONDITION", "This model requires billing to be enabled"))
        assertEquals(Outcome.API_DISABLED, GeminiCheck.classify(403, "PERMISSION_DENIED",
            "Generative Language API has not been used in project 1 before or it is disabled"))
        assertEquals("перегрузка — только если Google так и сказал", Outcome.OVERLOADED,
            GeminiCheck.classify(503, "UNAVAILABLE", "The model is overloaded. Please try again later."))
        assertEquals(Outcome.TEMPORARY, GeminiCheck.classify(500, "INTERNAL", "An internal error has occurred"))
        assertEquals(Outcome.TEMPORARY, GeminiCheck.classify(503, "UNAVAILABLE", "Service unavailable"))
        assertEquals(Outcome.TIMEOUT, GeminiCheck.classify(504, "DEADLINE_EXCEEDED", "Deadline exceeded"))
        assertEquals(Outcome.UNKNOWN, GeminiCheck.classify(418, "", "teapot"))
        assertEquals(Outcome.NO_INTERNET, GeminiCheck.classify(java.net.UnknownHostException("host")))
        assertEquals(Outcome.TIMEOUT, GeminiCheck.classify(java.net.SocketTimeoutException("slow")))
        listOf(Outcome.NO_INTERNET, Outcome.QUOTA, Outcome.TEMPORARY, Outcome.OVERLOADED, Outcome.TIMEOUT).forEach {
            assertTrue("${it.name} — временный сбой", GeminiCheck.temporary(it))
        }
        listOf(Outcome.BAD_KEY, Outcome.BILLING, Outcome.API_DISABLED, Outcome.MODEL_UNAVAILABLE, Outcome.OK).forEach {
            assertFalse("${it.name} — не временный", GeminiCheck.temporary(it))
        }
        assertFalse("о перегрузке говорим, только если она подтверждена",
            GeminiCheck.text(Outcome.TEMPORARY).title.contains("перегруж", true) || GeminiCheck.text(Outcome.TEMPORARY).why.contains("перегруж", true))
    }

    @Test fun gemini_keyIsMasked() {
        val key = "AIzaFAKEKEY0000000000000000wxyz"
        val m = GeminiCheck.mask(key)
        assertTrue(m.startsWith("AIza") && m.endsWith("wxyz"))
        assertFalse("середина ключа скрыта", m.contains("FAKEKEY"))
        assertEquals("•••••", GeminiCheck.mask("short"))
        assertTrue(GeminiCheck.looksLikeKey(key))
        assertFalse(GeminiCheck.looksLikeKey("AIza FAKE KEY with spaces 0000000"))
        assertFalse(GeminiCheck.looksLikeKey("123"))
    }

    @Test fun gemini_everyOutcomeHasAnExplanation() {
        Outcome.values().forEach { o ->
            val t = GeminiCheck.text(o)
            assertTrue(o.name, t.title.isNotBlank() && t.why.isNotBlank())
            if (o != Outcome.OK) assertTrue("${o.name}: не сказано, что делать", t.action.isNotBlank())
        }
    }

    // ---------- ZENI Status ----------

    private val now = 1_800_000_000_000L
    private fun allGood() = StatusEngine.Inputs(
        now = now, name = "Тест", base = "KZT",
        googleOn = true, googleEmail = "test@example.com", sheetId = "fake", lastSync = now - 60_000, lastBackup = now - 60_000,
        geminiKey = "ENCRYPTED", geminiCheck = "OK", geminiModel = "gemini-test", geminiCheckAt = now - 60_000,
        pushAccess = true, listenerConnected = true, linkedBanks = 2, knownBanks = 2,
        batteryUnrestricted = true, postNotifications = true, appearanceTouched = true,
        canAuthenticate = true, lockOn = true, updateCheckAt = now - 60_000, updateCheckOk = true,
        integrityAt = now - 60_000, integrityLevel = "OK", knIntegrityAt = now - 60_000, knIntegrityLevel = "OK",
        rateDay = "2027-01-15", geminiOkAt = now - 60_000, lastPushAt = now - 60_000, version = "ZENI 9.9.9 · сборка 999")

    private fun state(i: StatusEngine.Inputs, id: String) = StatusEngine.build(i).first { it.id == id }.state

    @Test fun status_allReady_is100() {
        val s = StatusEngine.summarize(StatusEngine.build(allGood()))
        assertEquals(100, s.percent)
        assertTrue(s.complete)
        assertTrue(s.left.isEmpty())
        assertTrue("всё работает: ни ошибок, ни предупреждений, ни «не проверено»", s.healthy && s.notChecked.isEmpty())
    }

    @Test fun status_noFalseGreen_forUncheckedGeminiKey() {
        val i = allGood().copy(geminiCheck = "")
        assertEquals("ключ сохранён, но не проверен — не зелёный", State.NOT_CHECKED, state(i, "gemini"))
        assertEquals(State.N_A, state(i, "model"))
        val s = StatusEngine.summarize(StatusEngine.build(i))
        assertEquals("ключ настроен — процент настройки полный", 100, s.percent)
        assertTrue(s.notChecked.any { it.id == "gemini" })
    }

    @Test fun status_temporaryGeminiError_keeps100AndIsATemporaryWarning() {
        val i = allGood().copy(geminiCheck = "OVERLOADED")
        val checks = StatusEngine.build(i)
        assertEquals(State.UNAVAILABLE, checks.first { it.id == "gemini" }.state)
        val s = StatusEngine.summarize(checks)
        assertEquals("временный сбой не значит «не настроено»", 100, s.percent)
        assertTrue(s.complete)
        assertTrue(s.left.isEmpty())
        assertEquals(listOf("gemini"), s.temporary.map { it.id })
        assertTrue(s.errors.isEmpty())
        val lines = healthLines(s).map { it.second }
        assertTrue(lines.toString(), lines.contains("1 временное предупреждение: Gemini недоступен"))
        assertEquals("Настройка завершена", leftText(s.left.size))
        assertTrue("ключ вводить заново не просим", checks.first { it.id == "gemini" }.target == StatusEngine.Target.GEMINI_RECHECK)
    }

    @Test fun status_integrity_isNotGreenBeforeCheck() {
        val i = allGood().copy(integrityAt = 0, integrityLevel = "", knIntegrityAt = 0, knIntegrityLevel = "")
        assertEquals(State.NOT_CHECKED, state(i, "integrity"))
        assertEquals(State.NOT_CHECKED, state(i, "kn_integrity"))
        assertEquals(State.OK, state(allGood(), "integrity"))
        assertEquals(State.ERROR, state(allGood().copy(integrityLevel = "ERROR", integritySummary = "ошибок 1"), "integrity"))
        assertEquals(State.WARN, state(allGood().copy(knIntegrityLevel = "WARN"), "kn_integrity"))
        val s = StatusEngine.summarize(StatusEngine.build(i))
        assertEquals("непроверенное не снижает процент настройки", 100, s.percent)
        assertFalse("и не зелёное", s.healthy && s.notChecked.isEmpty())
    }

    @Test fun status_disabledByUser_isNotAFault() {
        val i = allGood().copy(lockOn = false, skipped = setOf(Setup.SECURITY))
        val s = StatusEngine.summarize(StatusEngine.build(i))
        assertEquals(State.OFF, state(i, "lock"))
        assertEquals(100, s.percent)
        assertTrue(s.errors.isEmpty() && s.warnings.isEmpty())
        assertTrue(healthLines(s).any { it.second.startsWith("Отключено вами: 1") })
    }

    @Test fun status_criticalErrorIsNotHiddenByHighPercent() {
        val s = StatusEngine.summarize(StatusEngine.build(allGood().copy(lastSyncOk = false)))
        assertEquals(100, s.percent)
        assertEquals("sync", s.errors.single().id)
        assertEquals("ошибки идут первыми в «Требует внимания»", "sync", s.attention.first().id)
        assertTrue(healthLines(s).first().second.startsWith("1 ошибка:"))
    }

    @Test fun status_tenSections_noDuplicateChecks() {
        val checks = StatusEngine.build(allGood())
        assertEquals("каждая проверка — один раз", checks.size, checks.map { it.id }.toSet().size)
        assertEquals(10, StatusEngine.Group.values().size)
        StatusEngine.Group.values().forEach { g -> assertTrue("раздел ${g.title} пуст", checks.any { it.group == g }) }
    }

    @Test fun status_unfinishedWizard_isShown() {
        assertEquals(State.WARN, state(allGood().copy(wizardFinished = false), "wizard"))
        assertEquals(State.INFO, state(allGood(), "wizard"))
    }

    @Test fun status_geminiErrorsAndTemporaryProblems() {
        assertEquals(State.ERROR, state(allGood().copy(geminiCheck = "BAD_KEY"), "gemini"))
        assertEquals(State.ERROR, state(allGood().copy(geminiCheck = "REGION"), "gemini"))
        assertEquals(State.UNAVAILABLE, state(allGood().copy(geminiCheck = "NO_INTERNET"), "gemini"))
        assertEquals(State.UNAVAILABLE, state(allGood().copy(geminiCheck = "QUOTA"), "gemini"))
        assertEquals(State.ERROR, state(allGood().copy(geminiCheck = "MODEL_UNAVAILABLE"), "model"))
        assertEquals(State.UNAVAILABLE, state(allGood().copy(geminiCheck = "TIMEOUT"), "gemini"))
        assertEquals(State.ERROR, state(allGood().copy(geminiCheck = "BILLING"), "gemini"))
        assertEquals("ключ принят, недоступна только модель", State.OK, state(allGood().copy(geminiCheck = "MODEL_UNAVAILABLE"), "gemini"))
        assertEquals(State.OK, state(allGood().copy(geminiKey = "PLAIN_FALLBACK"), "gemini"))
        assertEquals(State.WARN, state(allGood().copy(geminiKey = "PLAIN_FALLBACK"), "keystore"))
        assertEquals(State.ERROR, state(allGood().copy(geminiKey = "UNREADABLE"), "gemini"))
    }

    @Test fun status_skippedAndNotApplicable_areNotCountedAsMissing() {
        val i = allGood().copy(googleOn = false, geminiKey = "NONE", geminiCheck = "", skipped = setOf(Setup.GOOGLE, Setup.GEMINI))
        val checks = StatusEngine.build(i)
        assertEquals(State.OFF, checks.first { it.id == "google" }.state)
        assertEquals(State.OFF, checks.first { it.id == "gemini" }.state)
        assertEquals("без Google таблица неприменима", State.N_A, checks.first { it.id == "sync" }.state)
        assertEquals(State.N_A, checks.first { it.id == "backup" }.state)
        val s = StatusEngine.summarize(checks)
        assertEquals("пропущенное не снижает процент", 100, s.percent)
        assertEquals(2, s.skipped.size)
    }

    @Test fun status_notSkipped_lowersPercent_andErrorsComeFirst() {
        val i = allGood().copy(googleOn = false, name = "", lockOn = false)
        val s = StatusEngine.summarize(StatusEngine.build(i))
        assertTrue(s.percent < 100)
        assertEquals(State.NOT_SET, s.left.first { it.id == "google" }.state)
        val withError = StatusEngine.summarize(StatusEngine.build(allGood().copy(googleOn = true, needSignIn = true, name = "")))
        assertEquals("google", withError.attention.first().id)
        assertEquals(State.ERROR, withError.attention.first().state)
    }

    @Test fun status_everyProblemHasCauseConsequenceAndFix() {
        val worst = StatusEngine.Inputs(now = now, googleOn = true, needSignIn = true, lastSyncOk = false,
            geminiKey = "UNREADABLE", pushAccess = true, listenerConnected = false, batteryUnrestricted = false,
            postNotifications = false, canAuthenticate = true, updateCheckAt = 0)
        StatusEngine.build(worst).filter { it.problem && it.state != State.CHECKING && it.id != "wizard" }.forEach {
            assertTrue("${it.id}: нет кнопки исправления", it.fix.isNotBlank())
            assertTrue("${it.id}: не сказано, к чему это ведёт", it.consequence.isNotBlank())
        }
    }

    @Test fun status_restoreDecisionPending_isWarning() {
        assertEquals(State.WARN, state(allGood().copy(restoreOffer = true), "sync"))
        assertEquals(State.ERROR, state(allGood().copy(lastSyncOk = false), "sync"))
        assertEquals(State.WARN, state(allGood().copy(lastBackup = now - 5 * 86_400_000L), "backup"))
    }

    @Test fun leftText_plurals() {
        assertEquals("Настройка завершена", leftText(0))
        assertEquals("Осталось настроить 1 функцию", leftText(1))
        assertEquals("Осталось настроить 3 функции", leftText(3))
        assertEquals("Осталось настроить 5 функций", leftText(5))
        assertEquals("Осталось настроить 11 функций", leftText(11))
        assertEquals("Осталось настроить 21 функцию", leftText(21))
    }

    // ---------- Имя в облачной копии и защита облака ----------

    @Test fun userName_goesIntoBackupAndBack() {
        assertTrue("userName" in PrefsBackup.APP_KEYS)
        prefs.userName = "Тест"
        val json = PrefsBackup.export(app, PrefsBackup.APP, PrefsBackup.APP_KEYS)
        prefs.userName = ""
        PrefsBackup.restorePrefs(app, PrefsBackup.APP, json, overwrite = true, only = PrefsBackup.APP_KEYS)
        assertEquals("Тест", prefs.userName)
    }

    @Test fun noBaseCurrency_nothingIsWrittenToCloud() {
        val base = prefs.baseCurrency
        try {
            prefs.baseCurrency = ""
            val r = runBlocking { GoogleSync.run(app, token0 = "fake-token") }
            assertFalse(r.ok)
            assertEquals(GoogleSync.NO_BASE_MESSAGE, r.message)
        } finally { prefs.baseCurrency = base }
    }
}
