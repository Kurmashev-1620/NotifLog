package com.kurmashev.moneta.data

/**
 * Game 2.0: что показать поверх экрана после пересчёта прогресса. Чистая логика, без Android:
 * новые достижения (до 3 — по одному, больше — одной сводной плашкой), затем новый уровень или ранг.
 */
object GameFx {
    sealed class Ev {
        data class Ach(val a: Progress.Achievement) : Ev()
        data class Batch(val count: Int, val xp: Int) : Ev()
        data class Level(val level: Int) : Ev()
        /** intro — первый показ после перехода на 1000 уровней */
        data class Rank(val level: Int, val title: String, val intro: Boolean = false) : Ev()
    }

    const val BATCH_FROM = 4

    /**
     * lastLevel — последний показанный уровень (0 — ещё не показывали). Уровень, до которого уже дошли, второй раз
     * не празднуется: сохраняется наибольший показанный.
     */
    fun plan(newly: List<Progress.Achievement>, lastLevel: Int, level: Int): List<Ev> {
        val out = ArrayList<Ev>()
        if (newly.size >= BATCH_FROM) out += Ev.Batch(newly.size, newly.sumOf { it.rarity.xp })
        else newly.forEach { out += Ev.Ach(it) }
        when {
            // первый показ: у того, кто уже накопил опыт, — праздник перехода на 1000 уровней; у новичка — обычная плашка
            lastLevel == 0 -> if (level >= 50) out += Ev.Rank(level, Progress.rankName(level), intro = true)
                else if (level > 1) out += Ev.Level(level)
            level > lastLevel -> out += if (Progress.rankIndex(level) > Progress.rankIndex(lastLevel))
                Ev.Rank(level, Progress.rankName(level)) else Ev.Level(level)
        }
        return out
    }
}
