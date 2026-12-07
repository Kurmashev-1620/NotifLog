package com.kurmashev.moneta.knowledge

import java.util.Locale

/*
 * Нормализация написаний и единиц измерения (ZENI-INTELLIGENCE.md, раздел 4).
 * «MISSHA AIRY FIT TEA TREE 19G» и «Missha Airy Fit Tea Tree 19 g» дают одну строку; «19 г» = «19g» = «0.019 kg».
 * Похожесть строк — только для поиска кандидатов: сама по себе она никогда не означает «тот же товар».
 */
object KnText {
    /** Латиница, похожая на кириллицу, и наоборот: «Kосметика» (латинская K) ≈ «Косметика» */
    private val CYR_TO_LAT = mapOf('а' to 'a', 'в' to 'b', 'е' to 'e', 'к' to 'k', 'м' to 'm', 'н' to 'h', 'о' to 'o', 'р' to 'p',
        'с' to 'c', 'т' to 't', 'у' to 'y', 'х' to 'x')
    private val LAT_TO_CYR = CYR_TO_LAT.entries.associate { (k, v) -> v to k }

    /** Слово, написанное смесью алфавитов, приводится к преобладающему */
    private fun fixMixed(w: String): String {
        val cyr = w.count { it in 'а'..'я' }; val lat = w.count { it in 'a'..'z' }
        if (cyr == 0 || lat == 0) return w
        return if (cyr >= lat) w.map { LAT_TO_CYR[it] ?: it }.joinToString("") else w.map { CYR_TO_LAT[it] ?: it }.joinToString("")
    }

    /** Нормализованное написание: регистр, ё, смешанные алфавиты, знаки, единицы («19 g» → «19g») */
    fun norm(s: String): String {
        var t = s.lowercase(Locale.ROOT).replace('ё', 'е').replace(',', '.')
        t = t.replace(Regex("[^\\p{L}\\p{N}.]+"), " ")
        // число и единица — слитно и в одной записи: 19 g / 19 гр / 19 г → 19g
        t = UNIT_RE.replace(t) { m -> num(m.groupValues[1]) + (UNITS[m.groupValues[2]]?.first ?: m.groupValues[2]) }
        return t.split(' ').filter { it.isNotBlank() && it != "." }.joinToString(" ") { fixMixed(it.trim('.')) }.trim()
    }

    fun tokens(s: String): Set<String> = norm(s).split(' ').filter { it.isNotEmpty() }.toSet()

    private fun num(s: String): String {
        val d = s.toDoubleOrNull() ?: return s
        return if (d == Math.floor(d)) d.toLong().toString() else d.toString()
    }

    /** Единица → (каноническая запись, множитель к базовой: г / мл / шт) */
    private val UNITS: Map<String, Pair<String, Double>> = mapOf(
        "g" to ("g" to 1.0), "gr" to ("g" to 1.0), "gm" to ("g" to 1.0), "г" to ("g" to 1.0), "гр" to ("g" to 1.0),
        "kg" to ("kg" to 1000.0), "кг" to ("kg" to 1000.0), "mg" to ("mg" to 0.001), "мг" to ("mg" to 0.001),
        "ml" to ("ml" to 1.0), "мл" to ("ml" to 1.0), "l" to ("l" to 1000.0), "л" to ("l" to 1000.0), "ltr" to ("l" to 1000.0), "lt" to ("l" to 1000.0),
        "cl" to ("cl" to 10.0), "oz" to ("oz" to 28.3495),
        "pcs" to ("pcs" to 1.0), "pc" to ("pcs" to 1.0), "шт" to ("pcs" to 1.0), "pack" to ("pcs" to 1.0)
    )
    private val UNIT_RE = Regex("(?<![\\p{L}\\d.])(\\d+(?:\\.\\d+)?)\\s*(kg|кг|mg|мг|gm|gr|гр|g|г|ml|мл|ltr|lt|cl|l|л|oz|pcs|pc|шт|pack)(?![\\p{L}])")
    private val PACK_RE = Regex("(?<![\\p{L}\\d])(?:x\\s*(\\d+)|(\\d+)\\s*x(?![\\p{L}]))")

    data class Measures(val massG: Double? = null, val volumeMl: Double? = null, val packCount: Int? = null)

    /** Масса, объём и количество в упаковке — только если они явно есть в строке; иначе null */
    fun measures(raw: String): Measures {
        val t = raw.lowercase(Locale.ROOT).replace(',', '.')
        var mass: Double? = null; var vol: Double? = null; var pack: Int? = null
        UNIT_RE.findAll(t).forEach { m ->
            val v = m.groupValues[1].toDoubleOrNull() ?: return@forEach
            val (canon, k) = UNITS[m.groupValues[2]] ?: return@forEach
            when (canon) {
                "g", "kg", "mg", "oz" -> if (mass == null) mass = round3(v * k)
                "ml", "l", "cl" -> if (vol == null) vol = round3(v * k)
                "pcs" -> if (pack == null) pack = v.toInt()
            }
        }
        if (pack == null) PACK_RE.find(t)?.let { m -> pack = (m.groupValues[1].ifEmpty { m.groupValues[2] }).toIntOrNull() }
        return Measures(mass, vol, pack)
    }

    private fun round3(v: Double) = Math.round(v * 1000) / 1000.0

    /** Сходство наборов слов (Жаккар), только для выбора кандидатов */
    fun similarity(a: String, b: String): Double {
        val x = tokens(a); val y = tokens(b)
        if (x.isEmpty() || y.isEmpty()) return 0.0
        return x.intersect(y).size.toDouble() / x.union(y).size
    }

    /** Расстояние Левенштейна (опечатки распознавания, разные регистры одного названия категории) */
    fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        val d = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            var prev = d[0]; d[0] = i
            for (j in 1..b.length) {
                val t = d[j]
                d[j] = minOf(d[j] + 1, d[j - 1] + 1, prev + if (a[i - 1] == b[j - 1]) 0 else 1)
                prev = t
            }
        }
        return d[b.length]
    }
}
