package com.kurmashev.moneta

import com.kurmashev.moneta.data.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** TRIP-INC-001 (30.12.2026): зарплата и другие доходы в датах поездки не уменьшают её стоимость и сами к ней не привязываются */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TripIncomeTest {
    private var rules = "{}"
    private val day = 86_400_000L
    private val now = System.currentTimeMillis()
    private val trip = TripEntity(id = "th", name = "Таиланд", country = "Таиланд", currency = "THB",
        start = TripStatus.dayStart(now) - 5 * day, end = TripStatus.dayEnd(now + 5 * day))
    private val kaspi = AccountEntity(id = "k", name = "Kaspi", currency = "KZT")
    private val sber = AccountEntity(id = "s", name = "Сбербанк", currency = "RUB")

    @Before fun setUp() { TripRules.store = { rules }; TripRules.save = { rules = it } }
    @After fun tearDown() { TripRules.store = { MonetaApp.instance.prefs.tripRules }; TripRules.save = { MonetaApp.instance.prefs.tripRules = it } }

    private fun op(type: String, amount: Double, trip: String? = "th") = OperationEntity(type = type, amount = amount, currency = "KZT",
        amountBase = amount, accountId = "k", categoryId = "c", date = now, tripId = trip)

    @Test fun salaryInTrip_doesNotReduceCost() {
        val s = TripStats.of(trip, listOf(op(OpType.EXPENSE, 50_000.0), op(OpType.INCOME, 400_000.0)), { it }, now)
        assertEquals(50_000.0, s.total, 0.0)
        assertEquals(0.0, s.refunds, 0.0)
        assertEquals(50_000.0, s.net, 0.0)
        assertEquals(1, s.incomes)
    }

    @Test fun purchaseRefund_stillReducesCost() {
        val s = TripStats.of(trip, listOf(op(OpType.EXPENSE, 50_000.0), op(OpType.EXPENSE, -8_000.0)), { it }, now)
        assertEquals(50_000.0, s.total, 0.0); assertEquals(8_000.0, s.refunds, 0.0); assertEquals(42_000.0, s.net, 0.0)
    }

    @Test fun income_neverSuggestedForTrip_evenInAutoMode() {
        TripRules.setMode("th", TripRules.Mode.AUTO)
        assertNotNull(TripRules.suggest(now, kaspi, null, false, listOf(trip), emptyList()))                  // расход — как раньше
        assertNull(TripRules.suggest(now, sber, null, false, listOf(trip), emptyList(), type = OpType.INCOME)) // зарплата — нет
    }
}
