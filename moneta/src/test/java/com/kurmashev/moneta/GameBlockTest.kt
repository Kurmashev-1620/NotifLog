package com.kurmashev.moneta

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.kurmashev.moneta.data.*
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

/** Блок 1 остатка ТЗ: серии, «расходов не было», календарь, задания, настройки и игровой прогресс в копии */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GameBlockTest {
    private lateinit var ctx: Context
    private val food = CategoryEntity("food", "Еда", OpType.EXPENSE, "restaurant", 0xFFFF9800)
    private val acc = AccountEntity(id = "a", name = "Kaspi", currency = "KZT")

    @Before fun setUp() {
        ctx = ApplicationProvider.getApplicationContext(); Progress.clear(ctx)
        ctx.getSharedPreferences("appearance", 0).edit().clear().apply()
    }

    private fun at(y: Int, m0: Int, d: Int, h: Int = 12) = Calendar.getInstance().apply { clear(); set(y, m0, d, h, 0) }.timeInMillis
    private fun day(y: Int, m0: Int, d: Int) = startOfDay(at(y, m0, d))
    private fun op(amount: Double, date: Long, type: String = OpType.EXPENSE, receipt: String? = null, deleted: Boolean = false) =
        OperationEntity(id = newId(), type = type, amount = amount, currency = "KZT", amountBase = amount, accountId = "a",
            categoryId = "food", date = date, source = Source.MANUAL, receiptId = receipt, deleted = deleted)
    private fun input(ops: List<OperationEntity>, now: Long) =
        Progress.Input(ops, emptyList(), 0, 0, listOf(acc), emptyList(), listOf(food), Progress.load(ctx), now)

    @Test fun streak_pauseOfOneDay_keepsSeries_bestNeverLost() {
        val now = at(2026, 11, 12)
        // 1..5 декабря подряд, 6-го пропуск, 7..8 — серия продолжается
        val days = (1..5).map { day(2026, 11, it) } + listOf(day(2026, 11, 7), day(2026, 11, 8))
        val s = Progress.streak(days.toSet(), at(2026, 11, 9))
        assertEquals(7, s.current); assertEquals(7, s.best); assertEquals(7, s.days); assertFalse(s.today)
        // два пропуска подряд — новая серия, но лучший результат и все дни остаются
        val later = days + listOf(day(2026, 11, 11), day(2026, 11, 12))
        val s2 = Progress.streak(later.toSet(), now)
        assertEquals(2, s2.current); assertEquals(7, s2.best); assertEquals(9, s2.days); assertTrue(s2.today)
        // давно не было записей — текущей серии нет
        assertEquals(0, Progress.streak(days.toSet(), at(2026, 11, 20)).current)
    }

    @Test fun noSpend_createsNoOperation_onlyWithoutExpenses_andCountsForStreak() {
        val now = at(2026, 11, 12)
        val ops = listOf(op(500.0, at(2026, 11, 11)), op(100.0, at(2026, 11, 12), type = OpType.INCOME))
        assertTrue(Progress.markNoSpend(ctx, ops, now, now))                     // сегодня только доход — можно
        assertFalse(Progress.markNoSpend(ctx, ops, at(2026, 11, 11), now))      // вчера был расход — нельзя
        assertFalse(Progress.canMarkNoSpend(ops, at(2026, 11, 13), now))        // будущий день — нельзя
        assertFalse(Progress.canMarkNoSpend(ops, at(2026, 10, 30), now))        // больше недели назад — нельзя
        assertTrue(Progress.markNoSpend(ctx, ops, at(2026, 11, 10), now))       // забытый день на неделе — можно
        val st = Progress.compute(input(ops, now))
        assertEquals(3, st.streak.current)
        assertEquals(3, st.days)                                                 // «дней учёта» = дни с записями + отметки, как в серии
        assertEquals(st.streak.days, st.days)
        assertEquals(5 + 5, st.dataXp)                                               // отметка опыта не даёт
        Progress.unmarkNoSpend(ctx, at(2026, 11, 10))
        assertEquals(2, Progress.compute(input(ops, now)).streak.current)
    }

    @Test fun calendar_modesAndDayStates() {
        val now = at(2026, 11, 12)
        val ops = listOf(op(300.0, at(2026, 11, 1), receipt = "r1"), op(200.0, at(2026, 11, 1), receipt = "r1"),
            op(1000.0, at(2026, 11, 2), type = OpType.INCOME), op(50.0, at(2026, 11, 3), deleted = true))
        val marks = setOf(day(2026, 11, 4), day(2026, 11, 1))
        val cells = Daily.month(2026, 11, ops, Daily.Mode.SPENT, marks, now)
        assertEquals(31, cells.size)
        assertEquals(Daily.State.RECORDED, cells[0].state); assertFalse(cells[0].noSpend)   // отметка при расходах не действует
        assertEquals(1, cells[0].receipts); assertEquals(500.0, cells[0].spent, 0.0)
        assertEquals(Daily.State.EMPTY, cells[2].state)                                     // удалённая операция — день без записей
        assertEquals(Daily.State.NO_SPEND, cells[3].state); assertTrue(cells[3].noSpend)
        assertEquals(0, cells[3].level)
        assertEquals(Daily.State.FUTURE, cells[20].state); assertEquals(0, cells[20].level)
        assertEquals(4, Daily.month(2026, 11, ops, Daily.Mode.INCOME, marks, now)[1].level)
        assertEquals(0, Daily.month(2026, 11, ops, Daily.Mode.INCOME, marks, now)[0].level)
        assertEquals(4, Daily.month(2026, 11, ops, Daily.Mode.RECEIPTS, marks, now)[0].level)
        val act = Daily.month(2026, 11, ops, Daily.Mode.ACTIVITY, marks, now)
        assertTrue(act[3].level >= 1)                                                       // отметка — тоже учёт
        val y = Daily.year(2026, ops, Daily.Mode.OPS, marks, now)
        assertEquals(365, y.size); assertEquals(1, y[0].day)
        assertEquals(2, y.first { it.start == day(2026, 11, 1) }.ops)
    }

    @Test fun tasks_dailyAndMonthly_claimedOncePerPeriod_andCanBeTurnedOff() {
        val now = at(2026, 11, 12)
        val ops = listOf(op(10.0, now))
        val s = Progress.compute(input(ops, now))
        val dayTask = s.tasks.first { it.id == "day_log" }
        assertTrue(dayTask.done); assertEquals(Progress.DAY, dayTask.scope)
        assertTrue(s.tasks.any { it.id == "m_days" && it.scope == Progress.MONTH })
        val got = Progress.claimTasks(ctx, s)
        assertEquals(5, got)
        assertEquals(0, Progress.claimTasks(ctx, Progress.compute(input(ops, now))))
        // на следующий день задание дня снова доступно
        val next = at(2026, 11, 13)
        assertEquals(5, Progress.claimTasks(ctx, Progress.compute(input(ops + op(20.0, next), next))))
        // задания выключены — ничего не показывается и не начисляется, опыт сохраняется
        val xp = Progress.compute(input(ops, next)).xp
        Progress.setSettings(ctx, Progress.Settings(tasks = false))
        val off = Progress.compute(input(ops, next))
        assertTrue(off.tasks.isEmpty()); assertEquals(xp, off.xp)
    }

    @Test fun achievements_haveRarity_andUnlockShownOnce() {
        val now = at(2026, 11, 12)
        val ops = listOf(op(10.0, now))
        val s = Progress.compute(input(ops, now))
        assertTrue(Progress.Rarity.values().all { r -> s.achievements.any { it.rarity == r } })
        assertEquals(s.achievements.size, s.achievements.map { it.id }.toSet().size)
        // первый запуск: старые достижения без анимации
        assertTrue(Progress.newlyUnlocked(ctx, s).isEmpty())
        // новая серия из 7 дней — достижение показывается один раз
        val week = (6..12).map { op(10.0, at(2026, 11, it)) }
        val s2 = Progress.compute(input(week, now))
        val fresh = Progress.newlyUnlocked(ctx, s2)
        // Game 2.0: серия — лестница, 7 дней открывают и «Разминку» (3), и «Неделю учёта» (7)
        // одинаковая трата 7 дней подряд открывает ещё и секретный «День сурка» (этап 3)
        assertEquals(setOf("streak3", "streak7", "groundhog"), fresh.map { it.id }.toSet())
        fresh.forEach { Progress.markSeen(ctx, it.id) }
        assertTrue(Progress.newlyUnlocked(ctx, s2).isEmpty())
    }

    @Test fun backup_gameProgressMerged_nothingLostOnPhone() {
        val now = at(2026, 11, 12)
        Progress.markWeekReview(ctx, at(2026, 10, 2))
        Progress.markNoSpend(ctx, emptyList(), now, now)
        Progress.setSettings(ctx, Progress.Settings(showXp = false))
        val json = PrefsBackup.export(ctx, PrefsBackup.GAME)
        assertFalse(JSONObject(json).has("sortWeek"))
        // на телефоне уже свой прогресс и свои настройки
        Progress.clear(ctx)
        Progress.markWeekReview(ctx, now)
        Progress.setSettings(ctx, Progress.Settings(showXp = true))
        assertTrue(PrefsBackup.mergeGame(ctx, json))
        val log = Progress.load(ctx)
        assertEquals(2, log.weekReviews.size)                 // своё + из копии
        assertTrue(startOfDay(now) in log.noSpend)
        assertTrue(log.settings.showXp)                       // настройка телефона важнее
        assertFalse(PrefsBackup.mergeGame(ctx, "не json"))
        assertEquals(2, Progress.load(ctx).weekReviews.size)
    }

    @Test fun backup_appearance_onlyWhenNotChangedOnPhone_withoutLock() {
        val p = ctx.getSharedPreferences("appearance", 0)
        p.edit().putString("theme", "light").putBoolean("lock", true).putBoolean("hide", true).putFloat("scale", 1.12f).apply()
        val json = PrefsBackup.export(ctx, PrefsBackup.APPEARANCE)
        p.edit().clear().putString("theme", "zeni").apply()
        assertTrue(PrefsBackup.restoreAppearance(ctx, json))
        assertEquals("light", p.getString("theme", null)); assertEquals(1.12f, p.getFloat("scale", 0f), 0.001f)
        assertFalse(p.getBoolean("lock", false)); assertFalse(p.getBoolean("hide", false))
        // владелец уже менял оформление на этом телефоне — копия его не трогает
        p.edit().putString("theme", "zeni").putBoolean("touched", true).apply()
        assertFalse(PrefsBackup.restoreAppearance(ctx, json))
        assertEquals("zeni", p.getString("theme", null))
    }

    @Test fun font_systemByDefault_andRestoredFromCopy() {
        val p = ctx.getSharedPreferences("appearance", 0)
        p.edit().clear().commit()
        com.kurmashev.moneta.ui.Appearance.load()
        assertFalse("новая установка — системный шрифт", com.kurmashev.moneta.ui.Appearance.brandFont)
        // копия с выбранным Manrope, затем телефон после переустановки — полное восстановление возвращает выбор
        p.edit().putBoolean("font", true).commit()
        val json = PrefsBackup.export(ctx, PrefsBackup.APPEARANCE)
        p.edit().clear().putBoolean("touched", true).commit(); com.kurmashev.moneta.ui.Appearance.load()
        assertTrue(PrefsBackup.restoreAppearance(ctx, json, force = true))
        com.kurmashev.moneta.ui.Appearance.load()
        assertTrue(com.kurmashev.moneta.ui.Appearance.brandFont)
        p.edit().clear().commit()
    }
}
