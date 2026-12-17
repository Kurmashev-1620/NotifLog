package com.kurmashev.moneta

import android.content.Context
import com.kurmashev.moneta.data.GeminiCheck
import com.kurmashev.moneta.data.GeminiCheck.Outcome
import com.kurmashev.moneta.data.PrefsBackup
import com.kurmashev.moneta.data.Setup
import com.kurmashev.moneta.data.StatusEngine
import com.kurmashev.moneta.data.StatusEngine.State
import com.kurmashev.moneta.google.GoogleSync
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

    @Test fun progress_survivesAndSkipsAreRemembered() {
        Setup.active = true; Setup.step = Setup.GEMINI
        Setup.skip(Setup.GOOGLE); Setup.skip(Setup.PUSH); Setup.unskip(Setup.PUSH)
        assertTrue(Setup.active)
        assertEquals(Setup.GEMINI, Setup.step)
        assertEquals(setOf(Setup.GOOGLE), Setup.skipped)
        Setup.step = 99
        assertEquals("шаг не выходит за пределы мастера", Setup.STEPS, Setup.step)
    }

    @Test fun wizard_opensOnlyForNewInstallOrUnfinished() {
        assertFalse("у того, кто уже пользуется ZENI, мастер сам не открывается", Setup.opensAtLaunch("KZT"))
        assertFalse(Setup.active)
        assertTrue("новая установка", Setup.opensAtLaunch(""))
        assertTrue(Setup.active)
        assertEquals(Setup.PROFILE, Setup.step)
        Setup.step = Setup.PUSH
        assertTrue("после перезапуска продолжается с того же шага", Setup.opensAtLaunch(""))
        assertEquals(Setup.PUSH, Setup.step)
        assertTrue("валюту выбрали, мастер не закончен — продолжаем", Setup.opensAtLaunch("KZT"))
        Setup.active = false
        assertFalse(Setup.opensAtLaunch("KZT"))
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
        assertEquals(Outcome.TEMPORARY, GeminiCheck.classify(503, "UNAVAILABLE", "The model is overloaded"))
        assertEquals(Outcome.UNKNOWN, GeminiCheck.classify(418, "", "teapot"))
        assertEquals(Outcome.NO_INTERNET, GeminiCheck.classify(java.net.UnknownHostException("host")))
        assertEquals(Outcome.TEMPORARY, GeminiCheck.classify(java.net.SocketTimeoutException("slow")))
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
        canAuthenticate = true, lockOn = true, updateCheckAt = now - 60_000, updateCheckOk = true)

    private fun state(i: StatusEngine.Inputs, id: String) = StatusEngine.build(i).first { it.id == id }.state

    @Test fun status_allReady_is100() {
        val s = StatusEngine.summarize(StatusEngine.build(allGood()))
        assertEquals(100, s.percent)
        assertTrue(s.complete)
        assertTrue(s.left.isEmpty())
    }

    @Test fun status_noFalseGreen_forUncheckedGeminiKey() {
        val i = allGood().copy(geminiCheck = "")
        assertEquals(State.WARN, state(i, "gemini"))
        assertEquals(State.N_A, state(i, "model"))
        assertTrue(StatusEngine.summarize(StatusEngine.build(i)).percent < 100)
    }

    @Test fun status_geminiErrorsAndTemporaryProblems() {
        assertEquals(State.ERROR, state(allGood().copy(geminiCheck = "BAD_KEY"), "gemini"))
        assertEquals(State.ERROR, state(allGood().copy(geminiCheck = "REGION"), "gemini"))
        assertEquals(State.UNAVAILABLE, state(allGood().copy(geminiCheck = "NO_INTERNET"), "gemini"))
        assertEquals(State.UNAVAILABLE, state(allGood().copy(geminiCheck = "QUOTA"), "gemini"))
        assertEquals(State.ERROR, state(allGood().copy(geminiCheck = "MODEL_UNAVAILABLE"), "model"))
        assertEquals(State.WARN, state(allGood().copy(geminiKey = "PLAIN_FALLBACK"), "gemini"))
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
        assertEquals("google", withError.left.first().id)
        assertEquals(State.ERROR, withError.left.first().state)
    }

    @Test fun status_everyProblemHasCauseConsequenceAndFix() {
        val worst = StatusEngine.Inputs(now = now, googleOn = true, needSignIn = true, lastSyncOk = false,
            geminiKey = "UNREADABLE", pushAccess = true, listenerConnected = false, batteryUnrestricted = false,
            postNotifications = false, canAuthenticate = true, updateCheckAt = 0)
        StatusEngine.build(worst).filter { it.problem && it.state != State.CHECKING }.forEach {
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
        assertEquals("Всё настроено", leftText(0))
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
