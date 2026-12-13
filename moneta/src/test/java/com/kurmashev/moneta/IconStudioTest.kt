package com.kurmashev.moneta

import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.push.PushProcessor
import com.kurmashev.moneta.ui.ICONS
import com.kurmashev.moneta.ui.IconLibrary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Этап 5: ZENI Icon Studio — хранение оформления без миграции, контраст, цвета и библиотека иконок */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class IconStudioTest {

    @Test fun oldKeys_stayExactlyAsBefore() {
        listOf("cafe", "cart", "wallet", "art:wallet_rm", "img:abc.png").forEach { k ->
            val l = IconLook.parse(k)
            assertTrue(k, l.plain)
            assertEquals("старый ключ не меняется при сохранении", k, l.encode())
        }
    }

    @Test fun look_roundTrip_andUnknownParamsIgnored() {
        val l = IconLook("m:LocalPizza", style = IconLook.GRADIENT, shape = IconLook.SQUARE, outlined = true,
            glyphColor = 0xFF111111, color2 = 0xFFE5534B, color3 = 0xFF5B8DEF, angle = 45, role = "restaurant")
        val k = l.encode()
        assertEquals(l, IconLook.parse(k))
        assertEquals("m:LocalPizza", IconLook.glyphOf(k))
        // параметр из будущей версии не мешает
        assertEquals(IconLook.SOFT, IconLook.parse("cafe~st=soft,zz=9").style)
        assertNull(IconLook.parse("cafe~st=wrong").style)
    }

    @Test fun changingGlyph_keepsRole_dropsPerIconStyle() {
        // оформление общее («Внешний вид»): у отдельной иконки остаются только символ и роль
        val k = IconLook.withGlyph("cafe~st=solid,sh=square", "m:LocalPizza")
        val l = IconLook.parse(k)
        assertEquals("m:LocalPizza", l.glyph); assertNull(l.style); assertNull(l.shape)
        assertEquals("роль прежнего ключа сохраняется", "cafe", IconLook.roleOf(k))
        assertEquals("m:LocalPizza~r=cafe", IconLook.symbolOnly("m:LocalPizza~st=gradient,c2=FFE5534B,r=cafe"))
        assertEquals("cafe", IconLook.symbolOnly("cafe~st=duo,o=1"))
        // своё фото заменяет всё
        assertEquals("img:x.png", IconLook.pick(k, "img:x.png"))
        assertEquals("wallet", IconLook.pick("img:x.png", "wallet"))
    }

    @Test fun commonIconStyle_defaultsToOldChoice() {
        val p = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>().getSharedPreferences("appearance", 0)
        p.edit().clear().putBoolean("zeniBrand", true).putBoolean("design15", true).putBoolean("soft", false).commit()
        com.kurmashev.moneta.ui.Appearance.load()
        assertEquals("старый выбор «Яркие круги» сохраняется", IconLook.SOLID, com.kurmashev.moneta.ui.Appearance.iconStyle)
        assertEquals("", com.kurmashev.moneta.ui.Appearance.iconShape)
        com.kurmashev.moneta.ui.Appearance.iconStyle = IconLook.GRADIENT; com.kurmashev.moneta.ui.Appearance.iconShape = IconLook.SQUARE
        com.kurmashev.moneta.ui.Appearance.save(); com.kurmashev.moneta.ui.Appearance.load()
        assertEquals(IconLook.GRADIENT, com.kurmashev.moneta.ui.Appearance.iconStyle)
        assertEquals(IconLook.SQUARE, com.kurmashev.moneta.ui.Appearance.iconShape)
        p.edit().clear().commit(); com.kurmashev.moneta.ui.Appearance.load()
    }

    @Test fun pushCategoryGuess_stillFindsRestyledCategory() {
        val cafe = CategoryEntity(id = "c", name = "Кафе", type = OpType.EXPENSE, icon = IconLook.withGlyph("restaurant", "m:LocalPizza"), color = 0)
        val other = CategoryEntity(id = "o", name = "Другое", type = OpType.EXPENSE, icon = "other", color = 0)
        assertEquals("c", PushProcessor.pickCategory(listOf(other, cafe), OpType.EXPENSE, "restaurant")?.id)
    }

    @Test fun contrast_symbolAlwaysReadable() {
        assertEquals(Contrast.INK, Contrast.onColor(0xFFFFD54F))
        assertEquals(Contrast.WHITE, Contrast.onColor(0xFF1E3A8A))
        val dark = 0xFF202020L; val card = 0xFF121212L
        assertTrue(Contrast.ratio(Contrast.readable(dark, card), card) >= 3.0)
        val ok = 0xFFF2B655L
        assertEquals("читаемый цвет не трогаем", ok, Contrast.readable(ok, card))
    }

    @Test fun colorModels_roundTrip() {
        listOf(0xFFFFBA1A, 0xFF4CC38A, 0xFF5B8DEF, 0xFF000000, 0xFFFFFFFF, 0xFF808080).forEach { c ->
            fun close(a: Long, b: Long) = listOf(16, 8, 0).all { s -> Math.abs(((a shr s) and 0xFF) - ((b shr s) and 0xFF)) <= 1 }
            assertTrue("HSL ${IconLook.hex(c)}", close(c, Hsl.of(c).toArgb()))
            assertTrue("HSV ${IconLook.hex(c)}", close(c, Hsv.of(c).toArgb()))
        }
        assertEquals(0xFFFFBA1AL, IconLook.unhex("#ffba1a"))
        assertEquals(0x80FFBA1AL, IconLook.unhex("80FFBA1A"))
        assertNull(IconLook.unhex("XYZ"))
    }

    @Test fun library_allIconsExist_inBothVariants() {
        val missing = IconLibrary.ALL.filter { i ->
            val n = IconLibrary.nameOf(i.key)!!
            IconLibrary.material(n, false) == null || IconLibrary.vector(i.key, true) == null
        }.map { it.name }
        assertTrue("нет в библиотеке: $missing", missing.isEmpty())
        assertTrue("нет в этой версии Material: ${IconLibrary.dropped.distinct()}", IconLibrary.dropped.isEmpty())
        assertTrue("иконок: ${IconLibrary.ALL.size}", IconLibrary.ALL.size >= 500)
        assertEquals(32, IconLibrary.GROUPS.size)
        // все прежние иконки есть в студии под старыми ключами
        ICONS.keys.forEach { k -> assertTrue(k, IconLibrary.ALL.any { it.key == k }); assertNotNull(k, IconLibrary.vector(k, true)) }
    }

    @Test fun library_searchRussianAndEnglish() {
        assertTrue(IconLibrary.search("кофе").any { it.key == "cafe" })
        assertTrue(IconLibrary.search("pizza").any { it.key == "m:LocalPizza" })
        assertTrue(IconLibrary.search("такси").any { it.key == "taxi" })
        assertTrue(IconLibrary.search("дрон").any { it.key == "drone" })
        assertTrue(IconLibrary.search("абракадабра").isEmpty())
    }
}
