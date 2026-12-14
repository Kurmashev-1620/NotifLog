package com.kurmashev.moneta

import com.kurmashev.moneta.google.GoogleSync
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Резерв в Google Таблице: копия режется на части по ячейкам и собирается обратно без потерь */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TableVaultTest {
    private val big = buildString { repeat(130_000) { append(('а' + it % 32)) } }   // > 3 ячеек

    @Test fun roundTrip_bigTextsAndUnicode() {
        val parts = listOf("finance" to big, "knowledge" to """{"kind":"knowledge","товары":["молоко 1 л","хлеб"]}""", "manifest" to "{}")
        val rows = GoogleSync.vaultRows(parts, "14.12.2026 08:00")
        assertTrue("ни одна ячейка не длиннее лимита Google", rows.all { r -> r.all { it.toString().length <= 50_000 } })
        // Google возвращает номера частей числами (целыми или дробными) — оба варианта читаются
        val asSheets: List<List<Any?>> = rows.mapIndexed { i, r -> if (i == 0) r else listOf(r[0], (r[1] as Int).toDouble(), r[2], r[3]) }
        val (stamp, texts) = GoogleSync.vaultParse(asSheets)
        assertEquals("14.12.2026 08:00", stamp)
        assertEquals(big, texts["finance"])
        assertEquals(parts[1].second, texts["knowledge"])
        assertEquals("{}", texts["manifest"])
    }

    @Test fun missingPart_dropsThatKindOnly() {
        val rows = GoogleSync.vaultRows(listOf("finance" to big, "knowledge" to "k"), "x").toMutableList()
        rows.removeAt(2)   // потеряна вторая часть финансов
        val (_, texts) = GoogleSync.vaultParse(rows)
        assertNull("неполная копия финансов не восстанавливается", texts["finance"])
        assertEquals("k", texts["knowledge"])
    }

    @Test fun emptySheet_givesNothing() {
        val (stamp, texts) = GoogleSync.vaultParse(emptyList())
        assertNull(stamp); assertTrue(texts.isEmpty())
    }
}
