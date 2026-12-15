package com.kurmashev.moneta

import com.kurmashev.moneta.ui.Appearance
import com.kurmashev.moneta.ui.HeaderArt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Картинка в шапке главного экрана (15.12.2026): выбор, значение по умолчанию, светлые темы, сохранение. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HeaderArtTest {
    private val prefs get() = MonetaApp.instance.getSharedPreferences("appearance", 0)

    @Test fun ids_defaultAndUnknown() {
        assertEquals(listOf("bars", "dunes", "bank", "rise", "none"), HeaderArt.ALL.map { it.id })
        assertEquals("bars", HeaderArt.idOf(null)); assertEquals("bars", HeaderArt.idOf("из-будущей-версии"))
        assertEquals("none", HeaderArt.idOf("none")); assertEquals("bank", HeaderArt.idOf("bank"))
        // выбор из 1.7.8 переходит на новые картинки
        assertEquals("bars", HeaderArt.idOf("vault")); assertEquals("rise", HeaderArt.idOf("chart")); assertEquals("bank", HeaderArt.idOf("columns"))
    }

    @Test fun darkShows_lightAndNoneHide() {
        Appearance.themeId = "zeni"; Appearance.headerArt = "rise"
        assertEquals(R.drawable.header_art_rise, HeaderArt.current())
        Appearance.headerArt = "none"; assertNull(HeaderArt.current())
        Appearance.headerArt = "bars"; Appearance.themeId = "arctic"; assertNull("светлая тема — без картинки", HeaderArt.current())
        Appearance.themeId = "zeni"; assertNotNull(HeaderArt.current())
    }

    @Test fun choice_savedAndLoaded() {
        prefs.edit().clear().putBoolean("zeniBrand", true).putBoolean("design15", true).commit()
        Appearance.load(); assertEquals("bars", Appearance.headerArt)          // по умолчанию — первая картинка
        Appearance.headerArt = "dunes"; Appearance.save()
        assertEquals("dunes", prefs.getString("headerArt", null))
        Appearance.headerArt = "bars"; Appearance.load(); assertEquals("dunes", Appearance.headerArt)
        Appearance.headerArt = "bars"; Appearance.save(false)
    }
}
