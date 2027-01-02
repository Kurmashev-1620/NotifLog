package com.kurmashev.moneta.scan

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/** Точка кадра в долях: 0..1 по ширине и высоте */
data class Pt(val x: Float, val y: Float)

/** Углы чека: верхний левый, верхний правый, нижний правый, нижний левый */
data class Quad(val p: List<Pt>) {
    val center: Pt get() = Pt(p.map { it.x }.average().toFloat(), p.map { it.y }.average().toFloat())

    /** Раздвинуть от центра: запас, чтобы край чека не срезать */
    fun grow(k: Float): Quad { val c = center; return Quad(p.map { Pt((c.x + (it.x - c.x) * k).coerceIn(0f, 1f), (c.y + (it.y - c.y) * k).coerceIn(0f, 1f)) }) }

    fun mix(o: Quad, k: Float) = Quad(p.mapIndexed { i, a -> Pt(a.x + (o.p[i].x - a.x) * k, a.y + (o.p[i].y - a.y) * k) })

    /** Наибольший сдвиг угла */
    fun shift(o: Quad): Float = p.indices.maxOf { hypot(p[it].x - o.p[it].x, p[it].y - o.p[it].y) }

    /** Чек упирается в край кадра — часть могла не поместиться */
    val cut: Boolean get() = p.any { it.x < EDGE || it.x > 1 - EDGE || it.y < EDGE || it.y > 1 - EDGE }

    /**
     * Похоже на ровный лист: весь в кадре, углы почти прямые, противоположные стороны близки по длине. Только такой чек выравниваем;
     * согнутый, закрытый рукой или обрезанный кадром — просто вырезаем с запасом, чтобы не потерять строки и итог.
     * aspect — ширина кадра, делённая на высоту.
     */
    fun neat(aspect: Float): Boolean {
        fun len(a: Int, b: Int) = hypot((p[a].x - p[b].x) * aspect, p[a].y - p[b].y)
        fun near(a: Float, b: Float) = min(a, b) / max(a, b) > 0.88f
        // углы близки к прямым (±11°)
        fun square(i: Int): Boolean {
            val c = p[i]; val a = p[(i + 3) % 4]; val b = p[(i + 1) % 4]
            val ax = (a.x - c.x) * aspect; val ay = a.y - c.y; val bx = (b.x - c.x) * aspect; val by = b.y - c.y
            return abs(ax * bx + ay * by) < 0.19f * hypot(ax, ay) * hypot(bx, by)
        }
        return !cut && (0..3).all { square(it) } && near(len(0, 1), len(3, 2)) && near(len(0, 3), len(1, 2))
    }

    /** Прямоугольник вокруг чека с запасом: слева, сверху, справа, снизу */
    fun bounds(pad: Float): FloatArray = floatArrayOf((p.minOf { it.x } - pad).coerceIn(0f, 1f), (p.minOf { it.y } - pad).coerceIn(0f, 1f),
        (p.maxOf { it.x } + pad).coerceIn(0f, 1f), (p.maxOf { it.y } + pad).coerceIn(0f, 1f))

    companion object {
        const val EDGE = 0.012f
        val FULL = Quad(listOf(Pt(0f, 0f), Pt(1f, 0f), Pt(1f, 1f), Pt(0f, 1f)))
        val IDLE = Quad(listOf(Pt(.2f, .16f), Pt(.8f, .16f), Pt(.8f, .84f), Pt(.2f, .84f)))
    }
}

/** Точка повёрнутого «как надо» кадра → точка исходного изображения датчика. rot — на сколько градусов кадр повернуть по часовой */
fun sensorPoint(u: Float, v: Float, rot: Int): Pt = when (((rot % 360) + 360) % 360) {
    90 -> Pt(v, 1 - u); 180 -> Pt(1 - u, 1 - v); 270 -> Pt(1 - v, u); else -> Pt(u, v)
}

/** Уменьшенный кадр: яркость, насыщенность и «теплота» цвета (красный минус синий), 0..255 */
class Frame(val w: Int, val h: Int, val luma: IntArray, val sat: IntArray, val warm: IntArray) {
    companion object {
        /** rgb(x, y) — цвет точки уменьшенного кадра, 0xRRGGBB */
        inline fun of(w: Int, h: Int, rgb: (Int, Int) -> Int): Frame {
            val l = IntArray(w * h); val s = IntArray(w * h); val t = IntArray(w * h)
            for (y in 0 until h) for (x in 0 until w) {
                val c = rgb(x, y); val i = y * w + x
                val r = c shr 16 and 255; val g = c shr 8 and 255; val b = c and 255
                l[i] = (r * 77 + g * 150 + b * 29) shr 8; s[i] = maxOf(r, g, b) - minOf(r, g, b); t[i] = (r - b).coerceAtLeast(0)
            }
            return Frame(w, h, l, s, t)
        }
    }
}

/**
 * Поиск чека в кадре без сторонних библиотек и сети: чек — светлое и почти бесцветное пятно, похожее на четырёхугольник.
 * Берём несколько порогов «бумажности», у каждого — крупные пятна, вокруг пятна строим четырёхугольник и выбираем лучший.
 * Ошибся — не страшно: снимок показывается до сохранения, там же можно взять весь кадр.
 */
object ReceiptFinder {
    private const val MIN_AREA = 0.05f
    private const val MAX_AREA = 0.94f
    private const val MIN_SCORE = 0.60f

    fun find(f: Frame): Quad? {
        val n = f.w * f.h
        if (n < 400) return null
        var best: Quad? = null; var bestScore = MIN_SCORE
        // второй проход вычитает тёплые цвета: отделяет бумагу от руки, которая её держит
        for (skin in booleanArrayOf(false, true)) {
            val s = blur(IntArray(n) { (f.luma[it] - if (skin) 3 * f.warm[it] else f.sat[it]).coerceIn(0, 255) }, f.w, f.h)
            val base = otsu(s)
            for (d in intArrayOf(0, -22, 22, 40)) {
                val t = base + d
                if (t < 30 || t > 245) continue
                val mask = close(BooleanArray(n) { s[it] > t }, f.w, f.h, max(1, min(f.w, f.h) / 60))
                for (blob in blobs(mask, f.w, f.h, (n * MIN_AREA).toInt())) {
                    val q = quadOf(hull(blob, f.w)) ?: continue
                    var sc = score(q, blob.size, s, f.w, f.h)
                    val found = order(q, f.w, f.h)
                    if (found.cut) sc -= 0.06f                       // при прочих равных — тот, что в кадре целиком
                    if (sc > bestScore) { bestScore = sc; best = found }
                }
            }
        }
        return best
    }

    /** Насколько четырёхугольник похож на чек: заполнен бумагой, край контрастный, форма разумная */
    private fun score(q: List<DoubleArray>, filled: Int, s: IntArray, w: Int, h: Int): Float {
        val a = area(q); val part = (a / (w * h)).toFloat()
        if (part < MIN_AREA || part > MAX_AREA) return 0f
        for (i in 0..3) {
            val p = q[(i + 3) % 4]; val c = q[i]; val n = q[(i + 1) % 4]
            val ax = p[0] - c[0]; val ay = p[1] - c[1]; val bx = n[0] - c[0]; val by = n[1] - c[1]
            val la = hypot(ax, ay); val lb = hypot(bx, by)
            if (min(la, lb) < min(w, h) * 0.10) return 0f
            if (abs((ax * bx + ay * by) / (la * lb)) > 0.64) return 0f          // угол острее ~50° — не чек
        }
        val fill = (filled / a).toFloat().coerceAtMost(1f)
        // контраст: внутри светлее, чем снаружи. Сторона вдоль края кадра контраста не даёт
        val cx = q.sumOf { it[0] } / 4; val cy = q.sumOf { it[1] } / 4
        var good = 0; var all = 0
        for (i in 0..3) for (k in 1..15) {
            val u = k / 16.0; val b = q[(i + 1) % 4]
            val x = q[i][0] + (b[0] - q[i][0]) * u; val y = q[i][1] + (b[1] - q[i][1]) * u
            val l = hypot(x - cx, y - cy); val dx = (x - cx) / l * 3; val dy = (y - cy) / l * 3
            val ox = (x + dx).toInt(); val oy = (y + dy).toInt(); val ix = (x - dx).toInt(); val iy = (y - dy).toInt()
            if (ix !in 0 until w || iy !in 0 until h) continue
            all++
            if (ox !in 0 until w || oy !in 0 until h) continue          // сторона по краю кадра: границы бумаги там не видно
            if (s[iy * w + ix] - s[oy * w + ox] > 14) good++
        }
        if (all < 20) return 0f
        return fill * 0.5f + good.toFloat() / all * 0.4f + min(part / 0.3f, 1f) * 0.1f
    }

    private fun otsu(s: IntArray): Int {
        val hist = IntArray(256); s.forEach { hist[it]++ }
        val sum = s.sumOf { it.toLong() }.toDouble(); var b = 0.0; var wb = 0; var best = 0.0; var t = 127
        for (i in 0..255) {
            wb += hist[i]; if (wb == 0) continue
            val wf = s.size - wb; if (wf == 0) break
            b += i.toDouble() * hist[i]
            val d = b / wb - (sum - b) / wf; val v = wb.toDouble() * wf * d * d
            if (v > best) { best = v; t = i }
        }
        return t
    }

    private fun blur(s: IntArray, w: Int, h: Int): IntArray {
        val o = IntArray(s.size)
        for (y in 0 until h) for (x in 0 until w) {
            var a = 0; var c = 0
            for (j in max(0, y - 1)..min(h - 1, y + 1)) for (i in max(0, x - 1)..min(w - 1, x + 1)) { a += s[j * w + i]; c++ }
            o[y * w + x] = a / c
        }
        return o
    }

    /** Расширить и сузить: строки текста не должны дырявить и разрезать бумагу */
    private fun close(m: BooleanArray, w: Int, h: Int, r: Int) = spread(spread(m, w, h, r, true), w, h, r, false)

    private fun spread(m: BooleanArray, w: Int, h: Int, r: Int, v: Boolean): BooleanArray {
        fun pass(a: BooleanArray, dx: Int, dy: Int) = BooleanArray(a.size) { i ->
            val x = i % w; val y = i / w; var hit = a[i] == v
            var k = 1
            while (!hit && k <= r) {
                for (sg in intArrayOf(-1, 1)) { val xx = x + dx * k * sg; val yy = y + dy * k * sg
                    if (xx in 0 until w && yy in 0 until h && a[yy * w + xx] == v) hit = true }
                k++
            }
            if (hit) v else !v
        }
        return pass(pass(m, 1, 0), 0, 1)
    }

    private fun blobs(m: BooleanArray, w: Int, h: Int, minSize: Int): List<IntArray> {
        val seen = BooleanArray(m.size); val stack = IntArray(m.size); val out = ArrayList<IntArray>()
        for (st in m.indices) {
            if (!m[st] || seen[st]) continue
            var top = 0; var cnt = 0; stack[top++] = st; seen[st] = true
            val got = IntArray(m.size)
            while (top > 0) {
                val i = stack[--top]; got[cnt++] = i; val x = i % w; val y = i / w
                if (x > 0 && m[i - 1] && !seen[i - 1]) { seen[i - 1] = true; stack[top++] = i - 1 }
                if (x < w - 1 && m[i + 1] && !seen[i + 1]) { seen[i + 1] = true; stack[top++] = i + 1 }
                if (y > 0 && m[i - w] && !seen[i - w]) { seen[i - w] = true; stack[top++] = i - w }
                if (y < h - 1 && m[i + w] && !seen[i + w]) { seen[i + w] = true; stack[top++] = i + w }
            }
            if (cnt >= minSize) out += got.copyOf(cnt)
        }
        return out.sortedByDescending { it.size }.take(3)
    }

    /** Выпуклая оболочка пятна */
    private fun hull(blob: IntArray, w: Int): List<DoubleArray> {
        val lo = HashMap<Int, IntArray>()
        for (i in blob) { val y = i / w; val x = i % w; val r = lo.getOrPut(y) { intArrayOf(x, x) }; if (x < r[0]) r[0] = x; if (x > r[1]) r[1] = x }
        val p = lo.flatMap { (y, r) -> listOf(doubleArrayOf(r[0].toDouble(), y.toDouble()), doubleArrayOf(r[0].toDouble(), y + 1.0),
            doubleArrayOf(r[1] + 1.0, y.toDouble()), doubleArrayOf(r[1] + 1.0, y + 1.0)) }.sortedWith(compareBy({ it[0] }, { it[1] }))
        fun cross(o: DoubleArray, a: DoubleArray, b: DoubleArray) = (a[0] - o[0]) * (b[1] - o[1]) - (a[1] - o[1]) * (b[0] - o[0])
        fun half(l: List<DoubleArray>): MutableList<DoubleArray> {
            val s = ArrayList<DoubleArray>()
            for (q in l) { while (s.size >= 2 && cross(s[s.size - 2], s.last(), q) <= 0) s.removeAt(s.size - 1); s += q }
            s.removeAt(s.size - 1); return s
        }
        return half(p) + half(p.reversed())
    }

    /** Из оболочки — четыре угла: убираем стороны, продлевая соседние, пока прибавка площади наименьшая */
    private fun quadOf(h: List<DoubleArray>): List<DoubleArray>? {
        val p = h.toMutableList()
        while (p.size > 4) {
            var bi = -1; var bc = Double.MAX_VALUE; var bp: DoubleArray? = null
            for (i in p.indices) {
                val a = p[(i + p.size - 1) % p.size]; val b = p[i]; val c = p[(i + 1) % p.size]; val d = p[(i + 2) % p.size]
                val x1 = b[0] - a[0]; val y1 = b[1] - a[1]; val x2 = c[0] - d[0]; val y2 = c[1] - d[1]
                val det = x1 * y2 - y1 * x2; if (abs(det) < 1e-9) continue
                val t = ((d[0] - a[0]) * y2 - (d[1] - a[1]) * x2) / det; val u = ((d[0] - a[0]) * y1 - (d[1] - a[1]) * x1) / det
                if (t < 1 || u < 1) continue
                val x = doubleArrayOf(a[0] + x1 * t, a[1] + y1 * t)
                val add = abs((c[0] - b[0]) * (x[1] - b[1]) - (c[1] - b[1]) * (x[0] - b[0])) / 2
                if (add < bc) { bc = add; bi = i; bp = x }
            }
            if (bi < 0) return null
            val j = (bi + 1) % p.size
            p[bi] = bp!!; p.removeAt(j)
        }
        return p.takeIf { it.size == 4 }
    }

    private fun area(q: List<DoubleArray>): Double = abs(q.indices.sumOf { q[it][0] * q[(it + 1) % q.size][1] - q[(it + 1) % q.size][0] * q[it][1] }) / 2

    private fun order(q: List<DoubleArray>, w: Int, h: Int): Quad {
        val cx = q.sumOf { it[0] } / 4; val cy = q.sumOf { it[1] } / 4
        val s = q.sortedBy { atan2(it[1] - cy, it[0] - cx) }
        val st = s.indices.minByOrNull { s[it][0] + s[it][1] }!!
        return Quad(List(4) { val e = s[(st + it) % 4]; Pt((e[0] / w).toFloat().coerceIn(0f, 1f), (e[1] / h).toFloat().coerceIn(0f, 1f)) })
    }
}

/**
 * Слежение: плавно ведёт прицел за чеком, терпит пропуски отдельных кадров и решает, когда снимать самому.
 * Время передаётся снаружи — поведение проверяется тестами.
 */
class ReceiptTracker(private val holdMs: Long = 900, private val lostMs: Long = 450) {
    /** Последнее найденное место; null — чека нет */
    var target: Quad? = null; private set
    /** 0..1 — сколько ещё держать ровно */
    var progress = 0f; private set
    val ready: Boolean get() = progress >= 1f
    val tooClose: Boolean get() = target?.cut == true
    private var anchor: Quad? = null
    private var since = 0L
    private var seen = 0L

    fun update(q: Quad?, now: Long) {
        if (q == null) {
            if (target != null && now - seen > lostMs) reset()
            return
        }
        seen = now
        target = q
        val a = anchor
        if (a == null || a.shift(q) > STILL || q.cut) { anchor = q; since = now; progress = 0f }
        else progress = ((now - since).toFloat() / holdMs).coerceIn(0f, 1f)
    }

    fun reset() { target = null; anchor = null; progress = 0f }

    companion object { const val STILL = 0.035f }
}
