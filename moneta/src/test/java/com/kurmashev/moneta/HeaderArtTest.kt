package com.kurmashev.moneta

import com.kurmashev.moneta.ui.Appearance
import com.kurmashev.moneta.ui.Backdrop
import com.kurmashev.moneta.ui.HeaderArt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Картинка в шапке главного экрана (15.12.2026): выбор, значение по умолчанию, свой набор у светлых тем, сохранение. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HeaderArtTest {
    private val prefs get() = MonetaApp.instance.getSharedPreferences("appearance", 0)

    // фон приложения (Backdrop) у ZENI Classic скрывает картинку в шапке — здесь проверяем саму картинку
    // шапку проверяем без фона приложения (при фоне картинки в шапке нет); Arctic с 1.7.24 тоже с фоном
    @org.junit.Before fun noBackdrop() {
        com.kurmashev.moneta.ui.Backdrop.update("zeni") { it.copy(on = false) }
        com.kurmashev.moneta.ui.Backdrop.update("arctic") { it.copy(on = false) }
    }
    @org.junit.After fun resetBackdrop() { prefs.edit().remove("backdrop").commit(); com.kurmashev.moneta.ui.Backdrop.load() }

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
        Appearance.headerArt = "bars"; Appearance.themeId = "zeni"; assertNotNull(HeaderArt.current())
    }

    @Test fun lightThemes_ownSet_autoMatchesTheme() {
        assertEquals(listOf("auto", "gold", "mint", "sky", "maple", "none"), HeaderArt.LIGHT.map { it.id })
        assertEquals("auto", HeaderArt.lightIdOf(null)); assertEquals("auto", HeaderArt.lightIdOf("bars"))
        Appearance.headerArt = "rise"; Appearance.headerArtLight = "auto"
        // у Japanese Zen с 1.7.17 свой фон приложения — при нём картинки в шапке нет; проверяем шапку без фона
        Backdrop.update("zen") { it.copy(on = false) }
        Backdrop.update("sakura") { it.copy(on = false) }
        Appearance.themeId = "zen"; assertEquals(R.drawable.header_light_maple, HeaderArt.current())
        Appearance.themeId = "arctic"; assertEquals(R.drawable.header_light_sky, HeaderArt.current())
        Appearance.themeId = "sakura"; assertEquals(R.drawable.header_light_gold, HeaderArt.current())
        Appearance.headerArtLight = "mint"; assertEquals(R.drawable.header_light_mint, HeaderArt.current())
        Appearance.headerArtLight = "none"; assertNull(HeaderArt.current())
        // тёмная тема помнит свой выбор
        Appearance.themeId = "zeni"; assertEquals(R.drawable.header_art_rise, HeaderArt.current())
        Appearance.headerArt = "bars"; Appearance.headerArtLight = "auto"
        Backdrop.update("zen") { it.copy(on = true) }
        Backdrop.update("sakura") { it.copy(on = true) }
    }

    @Test fun zenWithBackground_headerArtHidden() {
        Backdrop.update("zen") { Backdrop.Cfg("pagoda") }
        Appearance.themeId = "zen"; assertNull("фон приложения уже рисует верх страницы", HeaderArt.current())
    }

    @Test fun choice_savedAndLoaded() {
        prefs.edit().clear().putBoolean("zeniBrand", true).putBoolean("design15", true).commit()
        Appearance.load(); assertEquals("bars", Appearance.headerArt)          // по умолчанию — первая картинка
        Appearance.headerArt = "dunes"; Appearance.save()
        assertEquals("dunes", prefs.getString("headerArt", null))
        Appearance.headerArt = "bars"; Appearance.load(); assertEquals("dunes", Appearance.headerArt)
        assertEquals("auto", Appearance.headerArtLight)
        Appearance.headerArtLight = "sky"; Appearance.save()
        Appearance.headerArtLight = "auto"; Appearance.load(); assertEquals("sky", Appearance.headerArtLight)
        Appearance.headerArt = "bars"; Appearance.headerArtLight = "auto"; Appearance.save(false)
    }
}
