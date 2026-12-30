package com.kurmashev.moneta

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.kurmashev.moneta.data.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

/** PERF-001 (30.12.2026): «Мой прогресс» тормозил при открытии — расчёт ускорен и ушёл в фон */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ProgressPerfTest {
    private lateinit var ctx: Context
    private val tz0 = TimeZone.getDefault()
    @Before fun setUp() { ctx = ApplicationProvider.getApplicationContext(); Progress.clear(ctx) }
    @After fun tearDown() { TimeZone.setDefault(tz0) }

    private fun at(y: Int, m0: Int, d: Int, h: Int = 12) = Calendar.getInstance().apply { clear(); set(y, m0, d, h, 30) }.timeInMillis

    @Test fun keys_sameFormatAsBefore() {
        val t = at(2026, 0, 5)
        assertEquals("2026-01", Progress.monthKey(t))
        assertEquals("2026-01-05", Progress.dayKey(t))
        assertEquals("2026-12", Progress.monthKey(at(2026, 11, 31)))
        assertEquals("2026-12-31", Progress.dayKey(at(2026, 11, 31)))
    }

    @Test fun keys_followTimezoneChange() {
        // поездка: пояс телефона сменился — ключ дня считается в новом поясе, а не в запомненном
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Almaty"))
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { clear(); set(2026, 11, 31, 20, 0) }.timeInMillis
        val almaty = Progress.dayKey(utc)
        TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"))
        val ny = Progress.dayKey(utc)
        assertEquals("2027-01-01", almaty); assertEquals("2026-12-31", ny)
    }

    @Test fun compute_fiveThousandOps_isFast() {
        val food = CategoryEntity("food", "Еда", OpType.EXPENSE, "restaurant", 0)
        val sal = CategoryEntity("sal", "Зарплата", OpType.INCOME, "work", 0)
        val acc = AccountEntity(id = "a", name = "Kaspi", currency = "KZT")
        val start = at(2023, 0, 1)
        val ops = (0 until 5000).map { k ->
            val d = start + k * 5L * 3_600_000                     // каждые 5 часов, ~3 года
            if (k % 40 == 0) OperationEntity(type = OpType.INCOME, amount = 300_000.0, currency = "KZT", amountBase = 300_000.0, accountId = "a", categoryId = "sal", date = d)
            else OperationEntity(type = OpType.EXPENSE, amount = 1000.0 + k % 700, currency = "KZT", amountBase = 1000.0 + k % 700, accountId = "a", categoryId = "food", date = d)
        }
        val now = at(2026, 11, 30)
        val input = Progress.Input(ops, emptyList(), 3, 50, listOf(acc), emptyList(), listOf(food, sal), Progress.load(ctx), now,
            base = "KZT", balancesBase = mapOf("a" to 500_000.0))
        Progress.compute(input)                                     // прогрев
        val t0 = System.nanoTime()
        val s = Progress.compute(input)
        val ms = (System.nanoTime() - t0) / 1_000_000
        println("PERF-001: compute 5000 ops = $ms ms")
        assertTrue(s.achievements.size > 100)
        assertTrue("расчёт слишком долгий: $ms мс", ms < 1500)
    }
}
