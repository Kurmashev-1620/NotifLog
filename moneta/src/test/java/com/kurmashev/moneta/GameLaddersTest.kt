package com.kurmashev.moneta

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.kurmashev.moneta.data.*
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

/** Game 2.0, этап 2: лестницы, секретные и календарные, путешествия и порядок, витрина, ближайшее достижение */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GameLaddersTest {
    private lateinit var ctx: Context
    private val food = CategoryEntity("food", "Еда", OpType.EXPENSE, "restaurant", 0xFFFF9800)
    private val acc = AccountEntity(id = "a", name = "Kaspi", currency = "KZT")

    @Before fun setUp() { ctx = ApplicationProvider.getApplicationContext(); Progress.clear(ctx) }

    private fun at(y: Int, m0: Int, d: Int, h: Int = 12, min: Int = 30) =
        Calendar.getInstance().apply { clear(); set(y, m0, d, h, min) }.timeInMillis
    private fun op(date: Long, amount: Double = 500.0, comment: String = "", currency: String = "KZT") =
        OperationEntity(type = OpType.EXPENSE, amount = amount, currency = currency, amountBase = amount, accountId = "a",
            categoryId = "food", date = date, comment = comment)
    private fun compute(ops: List<OperationEntity>, now: Long, trips: List<TripEntity> = emptyList(), inbox: Int = -1, dup: Int = 0) =
        Progress.compute(Progress.Input(ops, emptyList(), 0, 0, listOf(acc), trips, listOf(food), Progress.load(ctx), now,
            inbox = inbox, dupReviewed = dup))
    private fun done(s: Progress.State, id: String) = s.achievements.first { it.id == id }.done

    @Test fun ladders_eightByFive_oldIdsKept_rarityGrows() {
        assertEquals(8, Progress.LADDERS.size)
        assertTrue(Progress.LADDERS.all { it.tiers.size == 5 })
        val s = compute(listOf(op(at(2026, 11, 10))), at(2026, 11, 10))
        assertEquals(s.achievements.size, s.achievements.map { it.id }.toSet().size)
        assertTrue(s.achievements.count { it.group.startsWith("ladder:") } == 40)
        listOf("streak7", "streak30", "receipts", "products", "shops", "explorer", "analyst", "archive").forEach { id ->
            assertTrue(id, s.achievements.any { it.id == id && it.group.startsWith("ladder:") })
        }
        val streak = s.achievements.filter { it.group == "ladder:streak" }
        assertEquals(Progress.TIER_RARITY, streak.map { it.rarity })
        assertEquals(Progress.Rarity.MYTHIC, streak.last().rarity)
    }

    @Test fun ladder_opsAndDays_tiersOpenInOrder() {
        val ops = (1..30).map { op(at(2026, 10, it)) } + (1..80).map { op(at(2026, 10, 1)) }   // 110 операций, 30 дней
        val s = compute(ops, at(2026, 10, 30))
        assertTrue(done(s, "ops100")); assertFalse(done(s, "ops1000"))
        assertTrue(done(s, "days30")); assertFalse(done(s, "days100"))
        assertTrue(done(s, "streak3")); assertTrue(done(s, "streak7")); assertTrue(done(s, "streak30")); assertFalse(done(s, "streak100"))
        val next = s.achievements.first { it.id == "ops1000" }
        assertEquals(110, next.have); assertEquals(1000, next.need)
    }

    @Test fun secrets_hiddenUntilDone_withClue() {
        val s = compute(listOf(op(at(2026, 11, 10))), at(2026, 11, 10))
        val secret = s.achievements.filter { it.secret }
        assertTrue(secret.size >= 10)
        assertTrue(secret.all { it.clue.isNotBlank() && (it.group == "secret" || it.group.startsWith("ref:")) })
    }

    @Test fun calendarSecrets() {
        val now = at(2026, 11, 20)
        val s = compute(listOf(
            op(at(2026, 1, 13), comment = "обед"),                 // пятница, 13 февраля 2026
            op(at(2026, 4, 22), comment = "Pizza Hut"),            // 22 мая — пицца
            op(at(2025, 11, 31)),                                  // 31 декабря
            op(at(2024, 1, 29)),                                   // 29 февраля 2024
            op(at(2026, 5, 1), amount = 50.0)                      // меньше 100
        ), now)
        listOf("fri13", "pizza", "newyear", "feb29", "kopeck").forEach { assertTrue(it, done(s, it)) }
        assertFalse(done(s, "hours24")); assertFalse(done(s, "night"))
    }

    @Test fun timeSecrets_ignoreDateOnlyRecords() {
        val now = at(2026, 11, 20)
        val night = (1..10).map { op(at(2026, 10, it, h = 2)) }
        assertTrue(done(compute(night, now), "night"))
        // запись без времени (ровно полночь) время суток не засчитывает
        val midnight = (1..10).map { op(at(2026, 10, it, h = 0, min = 0)) }
        assertFalse(done(compute(midnight, now), "night"))
        val allHours = (0..23).map { h -> op(at(2026, 10, 5, h = h, min = 15)) }
        assertTrue(done(compute(allHours, now), "hours24"))
    }

    @Test fun travelAndOrder() {
        val now = at(2026, 11, 20)
        val cur = listOf("KZT", "THB", "USD", "EUR", "BDT").map { c -> op(at(2026, 10, 3), currency = c) }
        val trips = listOf("Таиланд", "Вьетнам", "Турция", "Грузия", "ОАЭ").map { TripEntity(name = it, country = it, currency = "USD", start = at(2026, 1, 1)) }
        val s = compute(cur + (1..10).map { op(at(2026, 9, it)) }, now, trips, inbox = 0, dup = 1)
        assertTrue(done(s, "currencies5")); assertTrue(done(s, "countries5"))
        assertTrue(done(s, "inbox0")); assertTrue(done(s, "sherlock"))
        assertTrue(done(s, "nouncat"))                                    // октябрь: 10 расходов, все с категорией
        assertFalse(done(compute(cur, now, inbox = 3), "inbox0"))
    }

    @Test fun showcase_maxThree_toggle() {
        assertEquals(listOf("a"), Progress.toggleShowcase(ctx, "a"))
        Progress.toggleShowcase(ctx, "b"); Progress.toggleShowcase(ctx, "c")
        assertEquals(listOf("b", "c", "d"), Progress.toggleShowcase(ctx, "d"))   // старое уступает место
        assertEquals(listOf("b", "d"), Progress.toggleShowcase(ctx, "c"))        // повторное — убирает
        assertEquals(listOf("b", "d"), Progress.showcase(ctx))
    }

    @Test fun nearest_isClosestUnfinishedNotSecret() {
        val s = compute((1..95).map { op(at(2026, 10, 1 + it % 28)) }, at(2026, 10, 30))
        val n = Progress.nearest(s.achievements)!!
        assertFalse(n.done); assertFalse(n.secret)
        assertTrue(s.achievements.filter { !it.done && !it.secret && it.need > 0 && it.have > 0 }.all { it.ratio <= n.ratio })
    }
}
