package com.kurmashev.moneta

import com.kurmashev.moneta.ui.Appearance
import com.kurmashev.moneta.ui.Backdrop
import com.kurmashev.moneta.ui.C
import com.kurmashev.moneta.ui.HeaderArt
import com.kurmashev.moneta.ui.rootPage
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** ZENI — Adaptive Background Engine 1.0 (ТЗ владельца 15.12.2026) */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BackdropTest {
    private val prefs get() = MonetaApp.instance.getSharedPreferences("appearance", 0)

    @After fun reset() {
        prefs.edit().remove("backdrop").commit(); Backdrop.load(); Appearance.themeId = "zeni"
    }

    @Test fun zeniClassic_sixBackgrounds_defaultFirstOn100() {
        assertEquals(listOf("vault", "candles", "temple", "coins", "silver", "dollar"), Backdrop.setsFor("zeni").map { it.id })
        prefs.edit().remove("backdrop").commit(); Backdrop.load()
        val c = Backdrop.cfg("zeni")
        assertEquals("vault", c.id); assertTrue(c.on); assertEquals(100, c.intensity)
        Appearance.themeId = "zeni"
        assertEquals("vault", Backdrop.current()!!.id)
    }

    @Test fun japaneseZen_sixOwnBackgrounds_defaultFirst() {
        assertEquals(listOf("pagoda", "charms", "enso", "torii", "bridge", "garden"), Backdrop.setsFor("zen").map { it.id })
        prefs.edit().remove("backdrop").commit(); Backdrop.load()
        Appearance.themeId = "zen"
        assertEquals("pagoda", Backdrop.current()!!.id)
        assertTrue("фоны Classic к Zen не применяются", Backdrop.setsFor("zen").none { it.id == "vault" })
    }

    @Test fun obsidian_sixOwnBackgrounds_defaultFirst() {
        assertEquals(listOf("vault", "bank", "reserve", "door", "charts", "waves"), Backdrop.setsFor("obsidian").map { it.id })
        prefs.edit().remove("backdrop").commit(); Backdrop.load()
        Appearance.themeId = "obsidian"
        assertEquals("vault", Backdrop.current()!!.id)
        assertEquals("свои картинки, не Classic", R.drawable.bg_obsidian_vault_top, Backdrop.current()!!.top)
    }

    @Test fun emerald_sixOwnBackgrounds_defaultFirst() {
        assertEquals(listOf("crystals", "temple", "gems", "bank", "vault", "charts"), Backdrop.setsFor("emerald").map { it.id })
        prefs.edit().remove("backdrop").commit(); Backdrop.load()
        Appearance.themeId = "emerald"
        assertEquals(R.drawable.bg_emerald_crystals_top, Backdrop.current()!!.top)
    }

    @Test fun sakura_sixOwnBackgrounds_defaultFirst() {
        assertEquals(listOf("coins", "arrow", "candles", "petals", "ribbon", "branch"), Backdrop.setsFor("sakura").map { it.id })
        prefs.edit().remove("backdrop").commit(); Backdrop.load()
        Appearance.themeId = "sakura"
        assertEquals(R.drawable.bg_sakura_coins_top, Backdrop.current()!!.top)
    }

    @Test fun midnight_sixOwnBackgrounds_defaultFirst() {
        assertEquals(listOf("bars", "coin", "reserve", "network", "wallet", "city"), Backdrop.setsFor("midnight").map { it.id })
        prefs.edit().remove("backdrop").commit(); Backdrop.load()
        Appearance.themeId = "midnight"
        assertEquals(R.drawable.bg_midnight_bars_top, Backdrop.current()!!.top)
    }

    @Test fun arctic_sixOwnBackgrounds_defaultFirst() {
        assertEquals(listOf("vault", "icons", "crystal", "candles", "aurora", "waves"), Backdrop.setsFor("arctic").map { it.id })
        prefs.edit().remove("backdrop").commit(); Backdrop.load()
        Appearance.themeId = "arctic"
        assertEquals(R.drawable.bg_arctic_vault_top, Backdrop.current()!!.top)
    }

    @Test fun mono_sixOwnBackgrounds_defaultFirst() {
        assertEquals(listOf("briefcase", "bull", "exchange", "bars", "globe", "vault"), Backdrop.setsFor("mono").map { it.id })
        prefs.edit().remove("backdrop").commit(); Backdrop.load()
        Appearance.themeId = "mono"
        assertEquals(R.drawable.bg_mono_briefcase_top, Backdrop.current()!!.top)
        // у ZENI Classic свой набор — монохромные фоны туда не попадают
        assertFalse(Backdrop.setsFor("zeni").any { it.top == R.drawable.bg_mono_briefcase_top })
    }

    @Test fun cyber_sixOwnBackgrounds_defaultFirst() {
        assertEquals(listOf("market", "vault", "crypto", "bank", "coin", "city"), Backdrop.setsFor("cyber").map { it.id })
        prefs.edit().remove("backdrop").commit(); Backdrop.load()
        Appearance.themeId = "cyber"
        assertEquals(R.drawable.bg_cyber_market_top, Backdrop.current()!!.top); assertTrue(Backdrop.active)
        // у ZENI Classic свой набор — неоновые фоны туда не попадают
        assertFalse(Backdrop.setsFor("zeni").any { it.top == R.drawable.bg_cyber_market_top })
    }

    @Test fun everyTheme_hasOwnSixBackgrounds() {
        // с 1.7.28 у всех девяти тем свой набор; тема без набора осталась бы с оригинальным оформлением
        for (t in com.kurmashev.moneta.ui.THEMES) {
            assertEquals(t.id, 6, Backdrop.setsFor(t.id).size)
        }
        Backdrop.update("cyber") { it.copy(on = false) }
        Appearance.themeId = "cyber"
        assertNull("выключен — оригинальное оформление", Backdrop.current()); assertFalse(Backdrop.active)
    }

    @Test fun perTheme_choiceIntensityAndOff_savedAndRestored() {
        Appearance.themeId = "zeni"
        Backdrop.update("zeni") { it.copy(id = "temple", intensity = 40) }
        assertEquals(0.4f, Backdrop.alpha(), 1e-6f)
        Backdrop.load()                                   // как после перезапуска
        assertEquals(Backdrop.Cfg("temple", true, 40), Backdrop.cfg("zeni"))
        Backdrop.update("zeni") { it.copy(on = false) }
        Backdrop.load()
        assertNull("выключен — оригинальное оформление", Backdrop.current())
        assertEquals("выбор фона сохраняется и при выключении", "temple", Backdrop.cfg("zeni").id)
        Backdrop.update("zeni") { it.copy(on = true, intensity = 0) }
        assertNull("0 % — фон не рисуется", Backdrop.current())
    }

    @Test fun unknownIdFromFuture_fallsBackToFirst() {
        val m = Backdrop.parse("""{"zeni":{"id":"из-будущей-версии","on":true,"intensity":250},"emerald":{"id":"none","on":false,"intensity":50}}""")
        assertEquals(Backdrop.Cfg("vault", true, 100), m["zeni"])
        assertEquals(Backdrop.Cfg("none", false, 50), m["emerald"])
        assertEquals(m, Backdrop.parse(Backdrop.toJson(m)))
    }

    @Test fun cardsTranslucent_andHeaderArtHidden_onlyWithBackground() {
        Appearance.themeId = "zeni"; Backdrop.update("zeni") { Backdrop.Cfg("vault") }
        assertTrue(C.Card.alpha < 1f); assertNull(HeaderArt.current())
        Backdrop.update("zeni") { it.copy(on = false) }
        assertEquals(1f, C.Card.alpha, 1e-6f)
    }

    // ---- геометрия трёх сегментов ----

    @Test fun shortPage_fillsScreen_bottomAtScreenBottom() {
        // страница 800 px на экране 2000 px: фон всё равно до низа экрана
        val l = Backdrop.layout(0f, 800f, 2000f, 1080f, 941, 529, 941, 680)
        assertEquals(0f, l.topY, 0f); assertEquals(2000f, l.bottomY, 0f)
        assertEquals(529f * 1080 / 941, l.topH, 0.01f)      // пропорции верха сохранены (масштаб только по ширине)
        assertEquals(680f * 1080 / 941, l.bottomH, 0.01f)
    }

    @Test fun longPage_bottomAtEndOfContent_scrollsWithIt() {
        // прокручено на 1500 из страницы 6000 px: верх ушёл вверх, низ — в конце страницы
        val l = Backdrop.layout(-1500f, 4500f, 2000f, 1080f, 941, 529, 941, 680)
        assertEquals(-1500f, l.topY, 0f); assertEquals(4500f, l.bottomY, 0f)
        // раскрыли категории (+700 px): низ ушёл дальше, размеры украшений те же
        val l2 = Backdrop.layout(-1500f, 5200f, 2000f, 1080f, 941, 529, 941, 680)
        assertEquals(5200f, l2.bottomY, 0f); assertEquals(l.bottomH, l2.bottomH, 0f)
    }

    /** BG-001: фон — от верха экрана (под заголовком и фильтрами), низ — в конце содержимого списка */
    @Test fun bg001_rootLayer_startsAtScreenTop_notUnderHeader() {
        // «Операции»: заголовок и фильтры 200 px, список начинается ниже; страница списка 1500 px
        val (top, bottom) = Backdrop.rootPage(0f, 1500f, listTopInRoot = 200f)
        assertEquals("в начале фон у верхнего края экрана, а не под заголовком", 0f, top, 0f)
        assertEquals(1700f, bottom, 0f)
        // прокрутили на 600: фон уходит вверх вместе со страницей (рисуется только в границах экрана — clipRect)
        val (t2, b2) = Backdrop.rootPage(-600f, 900f, 200f)
        assertEquals(-600f, t2, 0f); assertEquals(1100f, b2, 0f)
    }

    @Test fun bg001_headersTransparent_onlyWithBackground() {
        Appearance.themeId = "zeni"; Backdrop.update("zeni") { Backdrop.Cfg("vault") }
        assertEquals("заголовок и фильтры поверх фона, без чёрной плашки", 0f, C.Header.alpha, 0f)
        Backdrop.update("zeni") { it.copy(on = false) }
        assertEquals(1f, C.Header.alpha, 0f)
    }
}
