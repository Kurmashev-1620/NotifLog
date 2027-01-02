package com.kurmashev.moneta

import com.kurmashev.moneta.scan.*
import com.kurmashev.moneta.ui.ScanFrame
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.cos
import kotlin.math.sin

/** Камера чеков: поиск чека в кадре, слежение, бережная обрезка */
class ReceiptFinderTest {
    private val wood = 0x46322A; private val paper = 0xE8E6E0; private val skin = 0xC08A70

    /** Кадр 120×160: чек с «текстом» с центром (cx, cy), повёрнутый на deg; hand — рука снизу слева */
    private fun scene(cx: Int, cy: Int, deg: Double = 0.0, w: Int = 46, h: Int = 96, bg: Int = wood, hand: Boolean = false) = Frame.of(120, 160) { x, y ->
        val a = Math.toRadians(deg); val dx = (x - cx).toDouble(); val dy = (y - cy).toDouble()
        val u = dx * cos(a) + dy * sin(a); val v = -dx * sin(a) + dy * cos(a)
        val inside = u > -w / 2 && u < w / 2 && v > -h / 2 && v < h / 2
        if (hand && x < 40 && y in 60..100) skin
        else if (inside) (if ((v + 200).toInt() % 6 == 0 && u > -w / 2 + 4 && u < w / 4) 0x808080 else paper)
        else if ((x * 7 + y * 13) % 11 == 0) bg + 0x060606 else bg
    }

    @Test fun followsReceipt_leftAndRight() {
        val l = ReceiptFinder.find(scene(35, 80))!!; val r = ReceiptFinder.find(scene(85, 80))!!
        assertEquals(35 / 120f, l.center.x, 0.03f); assertEquals(85 / 120f, r.center.x, 0.03f)
        assertEquals((35 - 23) / 120f, l.p[0].x, 0.03f); assertEquals((80 - 48) / 160f, l.p[0].y, 0.03f)
        assertFalse(l.cut); assertTrue(l.neat(0.75f))
    }

    @Test fun tiltedReceipt_cornersInOrder() {
        val q = ReceiptFinder.find(scene(60, 80, 12.0))!!
        assertTrue(q.p[0].x < q.p[1].x && q.p[3].x < q.p[2].x && q.p[0].y < q.p[3].y && q.p[1].y < q.p[2].y)
        assertEquals(0.5f, q.center.x, 0.03f); assertTrue(q.neat(0.75f))
    }

    @Test fun handIsNotReceipt() {
        val q = ReceiptFinder.find(scene(68, 80, hand = true))!!
        assertTrue("рука в рамку не попала: ${q.p}", q.p.minOf { it.x } > 0.25f)
    }

    @Test fun emptyTable_nothingFound() {
        assertNull(ReceiptFinder.find(scene(-300, 0)))
        assertNull("белый стол без чека", ReceiptFinder.find(Frame.of(120, 160) { _, _ -> 0xEEEEEE }))
    }

    @Test fun receiptOutOfFrame_notStraightened() {
        val q = ReceiptFinder.find(scene(60, 120, h = 120))!!
        assertTrue(q.cut); assertFalse("обрезанный кадром чек не выравниваем", q.neat(0.75f))
    }

    /** Чек в руке: найденный угол ушёл внутрь. Вырезаем прямоугольник вокруг — строка «TOTAL» слева внизу остаётся */
    @Test fun crookedReceipt_keepsCorner() {
        val q = Quad(listOf(Pt(.13f, .12f), Pt(.84f, .12f), Pt(.97f, .96f), Pt(.30f, .82f)))
        assertFalse(q.neat(0.75f))
        val b = q.bounds(0.04f); assertTrue(b[0] < .19f && b[1] < .12f && b[2] > .97f && b[3] > .96f)
    }

    @Test fun tracker_shootsOnlyWhenStill() {
        val t = ReceiptTracker(holdMs = 900, lostMs = 450)
        val a = Quad(listOf(Pt(.2f, .2f), Pt(.6f, .2f), Pt(.6f, .8f), Pt(.2f, .8f)))
        fun moved(d: Float) = Quad(a.p.map { Pt(it.x + d, it.y) })
        t.update(a, 0); t.update(moved(.01f), 500); assertTrue(t.progress in 0.5f..0.6f)
        t.update(moved(.2f), 800); assertEquals("сдвинули — отсчёт заново", 0f, t.progress)
        t.update(null, 1000); assertNotNull("один пропущенный кадр не сбивает", t.target)
        t.update(moved(.2f), 1750); assertTrue(t.ready)
        t.update(null, 2300); assertNull("чек убрали", t.target); assertFalse(t.ready)
    }

    @Test fun tracker_waitsWhileCut() {
        val t = ReceiptTracker(); val q = Quad(listOf(Pt(0f, .2f), Pt(.6f, .2f), Pt(.6f, .8f), Pt(0f, .8f)))
        t.update(q, 0); t.update(q, 5000); assertFalse("чек не помещается — сам не снимает", t.ready)
    }

    @Test fun rotation() {
        assertEquals(Pt(.3f, .8f), sensorPoint(.2f, .3f, 90).let { Pt(it.x, Math.round(it.y * 100) / 100f) })
        assertEquals(Pt(.2f, .3f), sensorPoint(.2f, .3f, 0))
        val p = sensorPoint(.2f, .3f, 270); assertEquals(.7f, p.x, .001f); assertEquals(.2f, p.y, .001f)
    }

    @Test fun styles() {
        assertEquals(4, ScanFrame.entries.size); assertEquals(ScanFrame.AIM, ScanFrame.of("нет такого"))
        assertEquals(ScanFrame.AIM, ScanFrame.MARKET.next)
        ScanFrame.entries.forEach { assertEquals(it, ScanFrame.of(it.id)) }
    }
}
