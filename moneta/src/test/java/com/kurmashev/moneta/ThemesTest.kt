package com.kurmashev.moneta

import com.kurmashev.moneta.ui.Appearance
import com.kurmashev.moneta.ui.LIGHT_THEME
import com.kurmashev.moneta.ui.Palette
import com.kurmashev.moneta.ui.THEMES
import com.kurmashev.moneta.ui.themeIdOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Темы по концепции владельца 14.12.2026: ZENI Classic не меняется и остаётся основной, остальные восемь — новые. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ThemesTest {

    @Test fun zeniClassic_unchanged_andFirst() {
        assertEquals(Palette("zeni", "ZENI Classic", false, 0xFF000000, 0xFF000000, 0xFF121212, 0xFF1C1C1C,
            0xFFFFC107, 0xFF000000, 0xFFFFC857, 0xFFFFFFFF, 0xFF999999, 0xFFFF304F, 0xFF00D084), THEMES[0])
        assertEquals(listOf("zeni", "zen", "obsidian", "emerald", "sakura", "midnight", "arctic", "mono", "cyber"), THEMES.map { it.id })
        assertEquals(listOf("zen", "sakura", "arctic"), THEMES.filter { it.light }.map { it.id })
        assertTrue(THEMES.any { it.id == LIGHT_THEME && it.light })
    }

    @Test fun oldThemeIds_mapToNew_unknownToClassic() {
        assertEquals("obsidian", themeIdOf("graphite")); assertEquals("cyber", themeIdOf("exchange"))
        assertEquals("midnight", themeIdOf("ocean")); assertEquals("arctic", themeIdOf("light")); assertEquals("zen", themeIdOf("sand"))
        assertEquals("emerald", themeIdOf("emerald")); assertEquals("system", themeIdOf("system"))
        assertEquals("zeni", themeIdOf(null)); assertEquals("zeni", themeIdOf("из-будущей-версии"))
    }

    @Test fun savedOldTheme_loadsAsNew() {
        val p = MonetaApp.instance.getSharedPreferences("appearance", 0)
        p.edit().clear().putBoolean("zeniBrand", true).putBoolean("design15", true).putString("theme", "light").commit()
        Appearance.load()
        assertEquals("arctic", Appearance.themeId); assertEquals("arctic", Appearance.palette.id)
        Appearance.themeId = "ocean"
        assertEquals("midnight", Appearance.palette.id)
        Appearance.themeId = "zeni"
    }

    private fun lum(c: Long): Double {
        fun ch(v: Long) = (v / 255.0).let { if (it <= 0.03928) it / 12.92 else Math.pow((it + 0.055) / 1.055, 2.4) }
        return 0.2126 * ch((c shr 16) and 0xFF) + 0.7152 * ch((c shr 8) and 0xFF) + 0.0722 * ch(c and 0xFF)
    }
    private fun contrast(a: Long, b: Long): Double { val x = lum(a); val y = lum(b); return (maxOf(x, y) + 0.05) / (minOf(x, y) + 0.05) }

    @Test fun everyTheme_readable() {
        THEMES.forEach { t ->
            assertTrue("${t.id}: текст на фоне", contrast(t.text, t.bg) >= 4.5)
            assertTrue("${t.id}: текст на карточке", contrast(t.text, t.card) >= 4.5)
            assertTrue("${t.id}: подписи на карточке", contrast(t.dim, t.card) >= 4.5)
            assertTrue("${t.id}: «+» на акценте", contrast(t.onAccent, t.accent) >= 4.5)
            assertTrue("${t.id}: расходы", contrast(t.expense, t.card) >= 4.5)
            assertTrue("${t.id}: доходы", contrast(t.income, t.card) >= 4.5)
        }
    }
}
