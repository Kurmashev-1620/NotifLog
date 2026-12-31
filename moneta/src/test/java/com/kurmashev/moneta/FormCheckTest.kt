package com.kurmashev.moneta

import com.kurmashev.moneta.ui.FormCheck
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Проверка сумм в формах: неверный ввод не сохраняется молча и не превращается в ноль */
class FormCheckTest {

    @Test fun initialBalance_emptyIsZero_invalidIsRejected() {
        assertEquals(0.0, FormCheck.initialBalance("")!!, 0.0)
        assertEquals(0.0, FormCheck.initialBalance("  ")!!, 0.0)
        assertEquals(15000.5, FormCheck.initialBalance("15 000,5")!!, 0.0)
        assertEquals(-2500.0, FormCheck.initialBalance("-2500")!!, 0.0)
        listOf("abc", "12abc", "-", "1.2.3", "10/0").forEach { assertNull(it, FormCheck.initialBalance(it)) }
    }

    @Test fun amountError_explainsReason() {
        assertNull(FormCheck.amountError("", tried = false))
        assertEquals("Введите сумму", FormCheck.amountError("", tried = true))
        assertEquals("Проверьте сумму", FormCheck.amountError("сто", tried = false))
        assertEquals("Сумма должна быть больше нуля", FormCheck.amountError("0", tried = false))
        assertEquals("Сумма должна быть больше нуля", FormCheck.amountError("-5", tried = false))
        assertNull(FormCheck.amountError("1500*3+200", tried = false))
    }
}
