package com.kurmashev.moneta

import com.kurmashev.moneta.receipt.ReceiptDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar

/** Ошибка года в распознанной дате чека: 09.12.2020 при съёмке 09.12.2026 → 09.12.2026; правдоподобные даты не трогаются */
class ReceiptDateTest {
    private fun at(y: Int, m: Int, d: Int, h: Int = 13) = Calendar.getInstance().apply { clear(); set(y, m - 1, d, h, 33) }.timeInMillis

    @Test fun wrongYear_fixed_toShotYear() {
        assertEquals(at(2026, 12, 9), ReceiptDate.fix(at(2020, 12, 9), at(2026, 12, 9, 15)))
        assertEquals(at(2026, 12, 1), ReceiptDate.fix(at(2021, 12, 1), at(2026, 12, 9)))            // неделю назад
        assertEquals(at(2025, 12, 30), ReceiptDate.fix(at(2020, 12, 30), at(2026, 1, 3)))            // через Новый год — прошлый год
    }

    @Test fun plausibleOrAmbiguous_notTouched() {
        assertNull(ReceiptDate.fix(at(2026, 11, 20), at(2026, 12, 9)))                                // обычный недавний чек
        assertNull(ReceiptDate.fix(at(2020, 6, 15), at(2026, 12, 9)))                                 // день и месяц не недавние — не угадываем
        assertNull(ReceiptDate.fix(at(2020, 12, 9), 0))
    }
}
