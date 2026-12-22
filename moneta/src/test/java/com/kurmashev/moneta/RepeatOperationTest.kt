package com.kurmashev.moneta

import com.kurmashev.moneta.data.*
import org.junit.Assert.*
import org.junit.Test

/** «Повторить операцию» (1.7.29): чем заполняется форма. Данные вымышленные. Экран — RepeatScreenTest */
class RepeatOperationTest {
    private val now = startOfDay(System.currentTimeMillis()) + 12 * 3_600_000L
    private val cash = AccountEntity(id = "cash", name = "Наличные", currency = "THB")
    private val transport = CategoryEntity(id = "tr", name = "Транспорт", type = OpType.EXPENSE, icon = "taxi", color = 0)
    private val metro = CategoryEntity(id = "metro", name = "Метро", type = OpType.EXPENSE, icon = "taxi", color = 0, parentId = "tr")
    private val cats = listOf(transport, metro)
    private val op = OperationEntity(id = "o1", type = OpType.EXPENSE, amount = 64.0, currency = "THB", amountBase = 832.0, rate = 13.0,
        accountId = "cash", categoryId = "metro", date = now, comment = "Линия", tripId = "trip", rateManual = true)

    @Test fun sameDay_everythingCopied() {
        assertEquals(QuickInput.Repeat(OpType.EXPENSE, 64.0, "cash", "metro", "Линия", 13.0, true, "trip"),
            QuickInput.repeat(op, listOf(cash), cats, now))
    }

    @Test fun anotherDay_rateAndTripOfThatDay() {
        val r = QuickInput.repeat(op, listOf(cash), cats, now + 86_400_000L)!!
        assertEquals(64.0, r.amount!!, 0.0); assertEquals("metro", r.categoryId)
        assertNull(r.manualRate); assertNull(r.tripId); assertFalse(r.sameDay)
    }

    @Test fun accountGoneOrOtherCurrency_amountNotCopied() {
        assertNull(QuickInput.repeat(op, emptyList(), cats, now)!!.amount)
        val r = QuickInput.repeat(op, listOf(cash.copy(currency = "KZT")), cats, now)!!
        assertNull(r.amount); assertNull(r.accountId); assertNull(r.manualRate)
        assertNull(QuickInput.repeat(op, listOf(cash), listOf(transport), now)!!.categoryId)
    }

    @Test fun refundAndDeleted_notRepeated() {
        assertNull(QuickInput.repeat(op.copy(amount = -64.0), listOf(cash), cats, now))
        assertFalse(QuickInput.canRepeat(op.copy(deleted = true)))
    }
}
