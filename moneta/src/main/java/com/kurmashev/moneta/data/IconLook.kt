package com.kurmashev.moneta.data

/**
 * ZENI Icon Studio (ICON-002, COLOR-003): оформление иконки категории или счёта.
 *
 * Хранится в том же поле `icon`, что и раньше, в виде «ключ~параметры», например
 * `m:LocalPizza~st=gradient,sh=rounded,c2=FFE5534B,a=135`. Основной цвет — по-прежнему поле `color`
 * (его же берут графики и диаграммы). Миграция базы не нужна, резервные копии и Google Таблица
 * переносят строку как есть. Ключ без «~» (все старые записи и старые копии) рисуется ровно как раньше.
 */
data class IconLook(
    val glyph: String,
    /** soft | solid | gradient | duo | outline; null — как раньше (по настройке «Мягкие иконки») */
    val style: String? = null,
    /** circle | rounded | square | none; null — форма по стилю, как раньше */
    val shape: String? = null,
    /** Контурный символ вместо заполненного */
    val outlined: Boolean = false,
    /** Цвет символа; null — подбирается автоматически, чтобы читался */
    val glyphColor: Long? = null,
    /** Второй и третий цвет: градиент; второй — подложка двухцветного стиля */
    val color2: Long? = null,
    val color3: Long? = null,
    /** Направление градиента в градусах: 0 — слева направо, 90 — сверху вниз */
    val angle: Int = 135,
    /**
     * Прежний ключ, если символ сменили в студии («cafe», «taxi», «wallet»…). По нему приложение по-прежнему
     * узнаёт категорию при разборе уведомлений и счёт наличных — смена картинки ничего не ломает.
     */
    val role: String? = null
) {
    /** Без оформления — рисуется ровно как раньше */
    val plain: Boolean
        get() = style == null && shape == null && !outlined && glyphColor == null && color2 == null && color3 == null

    val isDefault: Boolean get() = plain && (role == null || role == glyph)

    fun withGlyph(g: String): IconLook {
        if (g == glyph) return this
        val r = role ?: glyph.takeIf { !it.startsWith("m:") && !it.startsWith("art:") && !it.startsWith("img:") && it.isNotEmpty() }
        return copy(glyph = g, role = r)
    }

    fun encode(): String {
        if (isDefault) return glyph
        val p = mutableListOf<String>()
        style?.let { p += "st=$it" }
        shape?.let { p += "sh=$it" }
        if (outlined) p += "o=1"
        glyphColor?.let { p += "g=${hex(it)}" }
        color2?.let { p += "c2=${hex(it)}" }
        color3?.let { p += "c3=${hex(it)}" }
        if (style == GRADIENT && angle != 135) p += "a=$angle"
        if (role != null && role != glyph) p += "r=$role"
        return glyph + SEP + p.joinToString(",")
    }

    companion object {
        const val SEP = '~'
        const val SOFT = "soft"; const val SOLID = "solid"; const val GRADIENT = "gradient"; const val DUO = "duo"; const val OUTLINE = "outline"
        const val CIRCLE = "circle"; const val ROUNDED = "rounded"; const val SQUARE = "square"; const val NONE = "none"
        val STYLES = listOf(SOFT, SOLID, GRADIENT, OUTLINE, DUO)
        val SHAPES = listOf(CIRCLE, ROUNDED, SQUARE, NONE)

        /** Только сам символ — для сравнения ключей («wallet», «invest» и т.п.) */
        fun glyphOf(key: String): String = key.substringBefore(SEP)

        fun parse(key: String): IconLook {
            val i = key.indexOf(SEP)
            if (i < 0) return IconLook(key)
            var l = IconLook(key.substring(0, i))
            key.substring(i + 1).split(',').forEach { kv ->
                val k = kv.substringBefore('='); val v = kv.substringAfter('=', "")
                l = when (k) {
                    "st" -> if (v in STYLES) l.copy(style = v) else l
                    "sh" -> if (v in SHAPES) l.copy(shape = v) else l
                    "o" -> l.copy(outlined = v == "1")
                    "g" -> unhex(v)?.let { l.copy(glyphColor = it) } ?: l
                    "c2" -> unhex(v)?.let { l.copy(color2 = it) } ?: l
                    "c3" -> unhex(v)?.let { l.copy(color3 = it) } ?: l
                    "r" -> if (v.isNotBlank() && v.all { it.isLetterOrDigit() || it == '_' }) l.copy(role = v) else l
                    "a" -> v.toIntOrNull()?.let { l.copy(angle = ((it % 360) + 360) % 360) } ?: l
                    else -> l          // неизвестный параметр из будущей версии — пропускаем
                }
            }
            return l
        }

        /** Роль иконки: прежний ключ, если символ меняли, иначе сам символ */
        fun roleOf(key: String): String = parse(key).let { it.role ?: it.glyph }

        private fun custom(g: String) = g.startsWith("art:") || g.startsWith("img:")

        /**
         * Только символ и роль. Оформление теперь общее для всех иконок («Внешний вид»), поэтому
         * параметры стиля из ключа отбрасываются (если они остались от тестовой сборки — не мешают).
         */
        fun symbolOnly(key: String): String = parse(key).let { IconLook(it.glyph, role = it.role) }.encode()

        /** Заменить символ, сохранив прежнюю роль */
        fun withGlyph(key: String, glyph: String): String = IconLook(glyphOf(key), role = parse(key).role).withGlyph(glyph).encode()

        /** Выбор в быстрой сетке: свой рисунок или фото заменяют всё, обычная иконка сохраняет роль */
        fun pick(current: String, glyph: String): String =
            if (custom(glyph) || custom(glyphOf(current))) glyph else withGlyph(current, glyph)

        fun hex(c: Long): String = "%08X".format(c and 0xFFFFFFFFL)

        /** «FFBA1A», «#FFBA1A», «80FFBA1A» → цвет ARGB; иначе null */
        fun unhex(s: String): Long? {
            val t = s.trim().removePrefix("#")
            if (!t.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) return null
            return when (t.length) {
                6 -> 0xFF000000L or t.toLong(16)
                8 -> t.toLong(16)
                else -> null
            }
        }
    }
}

/** Контраст по WCAG: чтобы символ читался на подложке (COLOR-002) */
object Contrast {
    const val WHITE = 0xFFFFFFFFL
    const val INK = 0xFF141414L

    private fun ch(c: Long, shift: Int): Double {
        val v = ((c shr shift) and 0xFF) / 255.0
        return if (v <= 0.03928) v / 12.92 else Math.pow((v + 0.055) / 1.055, 2.4)
    }

    fun luminance(c: Long): Double = 0.2126 * ch(c, 16) + 0.7152 * ch(c, 8) + 0.0722 * ch(c, 0)

    fun ratio(a: Long, b: Long): Double {
        val la = luminance(a); val lb = luminance(b)
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    /** Белый или почти чёрный — что читается лучше */
    fun onColor(bg: Long): Long = if (ratio(WHITE, bg) >= ratio(INK, bg)) WHITE else INK

    /** Наложение цвета fg с прозрачностью alpha на непрозрачный bg */
    fun blend(fg: Long, alpha: Double, bg: Long): Long {
        fun m(s: Int) = (((fg shr s) and 0xFF) * alpha + ((bg shr s) and 0xFF) * (1 - alpha)).toLong().coerceIn(0, 255)
        return 0xFF000000L or (m(16) shl 16) or (m(8) shl 8) or m(0)
    }

    /** Средний цвет (для символа на градиенте) */
    fun average(cs: List<Long>): Long {
        fun a(s: Int) = cs.map { (it shr s) and 0xFF }.average().toLong()
        return 0xFF000000L or (a(16) shl 16) or (a(8) shl 8) or a(0)
    }

    /**
     * Сделать цвет читаемым на фоне: меняем только светлоту, оттенок сохраняется.
     * Если уже читается (контраст ≥ min) — возвращаем как есть.
     */
    fun readable(fg: Long, bg: Long, min: Double = 3.0): Long {
        val opaque = fg or 0xFF000000L
        if (ratio(opaque, bg) >= min) return fg
        val hsl = Hsl.of(opaque)
        val lighter = luminance(bg) < 0.4
        var l = hsl.l
        repeat(40) {
            l = (if (lighter) l + 0.025f else l - 0.025f).coerceIn(0f, 1f)
            val c = hsl.copy(l = l).toArgb()
            if (ratio(c, bg) >= min) return (fg and 0xFF000000L) or (c and 0xFFFFFFL)
        }
        return if (lighter) WHITE else INK
    }
}

/** HSL (оттенок 0–360, насыщенность и светлота 0–1) — как ползунки на макете */
data class Hsl(val h: Float, val s: Float, val l: Float) {
    fun toArgb(alpha: Int = 255): Long {
        val c = (1 - Math.abs(2 * l - 1)) * s
        val hp = (h % 360f) / 60f
        val x = c * (1 - Math.abs(hp % 2 - 1))
        val (r1, g1, b1) = when {
            hp < 1 -> Triple(c, x, 0f); hp < 2 -> Triple(x, c, 0f); hp < 3 -> Triple(0f, c, x)
            hp < 4 -> Triple(0f, x, c); hp < 5 -> Triple(x, 0f, c); else -> Triple(c, 0f, x)
        }
        val m = l - c / 2
        fun b(v: Float) = Math.round(((v + m) * 255f)).toLong().coerceIn(0, 255)
        return (alpha.toLong() shl 24) or (b(r1) shl 16) or (b(g1) shl 8) or b(b1)
    }

    companion object {
        fun of(c: Long): Hsl {
            val r = ((c shr 16) and 0xFF) / 255f; val g = ((c shr 8) and 0xFF) / 255f; val b = (c and 0xFF) / 255f
            val mx = maxOf(r, g, b); val mn = minOf(r, g, b); val d = mx - mn
            val l = (mx + mn) / 2
            if (d == 0f) return Hsl(0f, 0f, l)
            val s = d / (1 - Math.abs(2 * l - 1))
            val h = when (mx) {
                r -> 60 * (((g - b) / d) % 6)
                g -> 60 * ((b - r) / d + 2)
                else -> 60 * ((r - g) / d + 4)
            }
            return Hsl((h + 360) % 360, s.coerceIn(0f, 1f), l)
        }
    }
}

/** HSV — для цветового круга (оттенок по углу, насыщенность по радиусу, яркость ползунком) */
data class Hsv(val h: Float, val s: Float, val v: Float) {
    fun toArgb(alpha: Int = 255): Long {
        val c = v * s
        val hp = (h % 360f) / 60f
        val x = c * (1 - Math.abs(hp % 2 - 1))
        val (r1, g1, b1) = when {
            hp < 1 -> Triple(c, x, 0f); hp < 2 -> Triple(x, c, 0f); hp < 3 -> Triple(0f, c, x)
            hp < 4 -> Triple(0f, x, c); hp < 5 -> Triple(x, 0f, c); else -> Triple(c, 0f, x)
        }
        val m = v - c
        fun b(q: Float) = Math.round(((q + m) * 255f)).toLong().coerceIn(0, 255)
        return (alpha.toLong() shl 24) or (b(r1) shl 16) or (b(g1) shl 8) or b(b1)
    }

    companion object {
        fun of(c: Long): Hsv {
            val r = ((c shr 16) and 0xFF) / 255f; val g = ((c shr 8) and 0xFF) / 255f; val b = (c and 0xFF) / 255f
            val mx = maxOf(r, g, b); val mn = minOf(r, g, b); val d = mx - mn
            val h = when {
                d == 0f -> 0f
                mx == r -> 60 * (((g - b) / d) % 6)
                mx == g -> 60 * ((b - r) / d + 2)
                else -> 60 * ((r - g) / d + 4)
            }
            return Hsv((h + 360) % 360, if (mx == 0f) 0f else d / mx, mx)
        }
    }
}
