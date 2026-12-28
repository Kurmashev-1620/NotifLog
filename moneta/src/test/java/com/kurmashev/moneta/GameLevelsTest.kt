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

/** Game 2.0, этап 1 (docs/ZENI-GAME-2.md): 1000 уровней по кривой А, ранги, опыт за достижения, плашки */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GameLevelsTest {
    private lateinit var ctx: Context
    private val food = CategoryEntity("food", "Еда", OpType.EXPENSE, "restaurant", 0xFFFF9800)
    private val acc = AccountEntity(id = "a", name = "Kaspi", currency = "KZT")

    @Before fun setUp() { ctx = ApplicationProvider.getApplicationContext(); Progress.clear(ctx) }

    private fun at(y: Int, m0: Int, d: Int) = Calendar.getInstance().apply { clear(); set(y, m0, d, 12, 0) }.timeInMillis
    private fun op(date: Long) = OperationEntity(type = OpType.EXPENSE, amount = 500.0, currency = "KZT", amountBase = 500.0,
        accountId = "a", categoryId = "food", date = date)
    private fun input(ops: List<OperationEntity>, now: Long) =
        Progress.Input(ops, emptyList(), 0, 0, listOf(acc), emptyList(), listOf(food), Progress.load(ctx), now)

    @Test fun curveA_costsAndTotal() {
        assertEquals(10, Progress.levelCost(1))
        assertEquals(31, Progress.levelCost(100))
        assertEquals(181, Progress.levelCost(500))
        assertEquals(430, Progress.levelCost(999))
        assertEquals(0, Progress.xpFor(1))
        assertEquals(1897, Progress.xpFor(100))
        assertEquals(192_826, Progress.xpFor(1000))
        // цена каждого следующего уровня не меньше предыдущего
        assertTrue((1 until 999).all { Progress.levelCost(it + 1) >= Progress.levelCost(it) })
    }

    @Test fun level_boundaries() {
        assertEquals(1, Progress.level(9).number)
        assertEquals(2, Progress.level(10).number)
        assertEquals(1000, Progress.level(192_826).number)
        assertNull(Progress.level(192_826).to)
        assertEquals(999, Progress.level(192_825).number)
        // опыт владельца 28.12.2026: 21 885 XP → 367-й уровень, ранг «Аналитик Уолл-стрит»
        val me = Progress.level(21_885)
        assertEquals(367, me.number); assertEquals("Аналитик Уолл-стрит", me.name)
        assertTrue(me.from <= 21_885 && me.to!! > 21_885)
    }

    @Test fun ranks_every50Levels() {
        assertEquals(21, Progress.RANKS.size)
        assertEquals("Стажёр", Progress.rankName(1)); assertEquals("Стажёр", Progress.rankName(49))
        assertEquals("Копилка", Progress.rankName(50)); assertEquals("Легенда ZENI", Progress.rankName(1000))
        assertEquals(400 to "Портфельный управляющий", Progress.nextRank(367))
        assertNull(Progress.nextRank(1000))
    }

    @Test fun achievements_giveXp_andAreNeverLost() {
        val now = at(2026, 11, 12)
        val s = Progress.compute(input(listOf(op(now)), now))
        val first = s.achievements.first { it.id == "first" }
        assertTrue(first.done)
        assertEquals(Progress.Rarity.COMMON.xp, s.achXp)
        assertEquals(s.dataXp + s.achXp, s.xp)
        assertTrue(s.lines.any { it.title == Progress.ACH_LINE && it.xp == s.achXp })
        // достижение уже получено (seen), данные удалены — оно и его опыт остаются
        Progress.markSeen(ctx, "first")
        val empty = Progress.compute(input(emptyList(), now))
        assertTrue(empty.achievements.first { it.id == "first" }.done)
        assertEquals(Progress.Rarity.COMMON.xp, empty.achXp)
    }

    @Test fun fx_fewAchievementsOneByOne_manyAsBatch() {
        val a = Progress.Achievement("x", "X", "", true, rarity = Progress.Rarity.RARE)
        val two = GameFx.plan(listOf(a, a.copy(id = "y")), 5, 5)
        assertEquals(2, two.size); assertTrue(two.all { it is GameFx.Ev.Ach })
        val many = GameFx.plan((1..5).map { a.copy(id = "a$it") }, 5, 5)
        assertEquals(listOf(GameFx.Ev.Batch(5, 5 * 75)), many)
    }

    @Test fun fx_levelAndRank() {
        assertTrue(GameFx.plan(emptyList(), 10, 10).isEmpty())                       // тот же уровень — ничего
        assertTrue(GameFx.plan(emptyList(), 12, 11).isEmpty())                       // опыт уменьшился — ничего
        assertEquals(listOf(GameFx.Ev.Level(12)), GameFx.plan(emptyList(), 10, 12))  // несколько уровней сразу — одна плашка
        assertEquals(listOf(GameFx.Ev.Rank(50, "Копилка")), GameFx.plan(emptyList(), 49, 50))
        // первый показ после перехода на 1000 уровней — праздник с пояснением; у новичка — тишина
        assertEquals(listOf(GameFx.Ev.Rank(367, "Аналитик Уолл-стрит", intro = true)), GameFx.plan(emptyList(), 0, 367))
        assertTrue(GameFx.plan(emptyList(), 0, 1).isEmpty())
        assertEquals(listOf(GameFx.Ev.Level(3)), GameFx.plan(emptyList(), 0, 3))
        // сначала достижения, потом уровень
        val a = Progress.Achievement("x", "X", "", true)
        val p = GameFx.plan(listOf(a), 10, 11)
        assertTrue(p[0] is GameFx.Ev.Ach && p[1] is GameFx.Ev.Level)
    }

    @Test fun lastLevel_storedAndBackedUp() {
        assertEquals(0, Progress.lastLevel(ctx))
        Progress.setLastLevel(ctx, 367)
        assertEquals(367, Progress.lastLevel(ctx))
    }
}
