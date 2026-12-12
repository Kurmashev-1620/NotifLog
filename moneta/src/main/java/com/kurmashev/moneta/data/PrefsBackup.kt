package com.kurmashev.moneta.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/**
 * GAME-006, COLOR-003: игровой прогресс и оформление в резервной копии (раздел settings).
 * Финансовые данные здесь не участвуют. Восстановление ничего не теряет на телефоне:
 *  - «Мой прогресс» объединяется: отметки, обзоры, сверки и засчитанные задания из копии добавляются к своим;
 *    настройки телефона важнее настроек из копии;
 *  - оформление восстанавливается, только если на этом телефоне его ещё не меняли вручную;
 *    вход по отпечатку и скрытие сумм из копии не переносятся.
 */
object PrefsBackup {
    const val GAME = "game"
    const val APPEARANCE = "appearance"
    /** Служебные ключи, которые не переносятся */
    private val SKIP = mapOf(GAME to setOf("sortWeek", "sortIds", "seenInit"), APPEARANCE to setOf("lock", "hide", "touched"))

    fun export(ctx: Context, name: String): String {
        val skip = SKIP[name] ?: emptySet()
        val o = JSONObject()
        ctx.getSharedPreferences(name, Context.MODE_PRIVATE).all.forEach { (k, v) ->
            if (k in skip || v == null) return@forEach
            val e = JSONObject()
            when (v) {
                is Boolean -> e.put("b", v)
                is Int -> e.put("i", v)
                is Long -> e.put("l", v)
                is Float -> e.put("f", v.toDouble())
                is String -> e.put("s", v)
                is Set<*> -> e.put("set", JSONArray(v.map { it.toString() }.sorted()))
                else -> return@forEach
            }
            o.put(k, e)
        }
        return o.toString()
    }

    private fun put(ed: SharedPreferences.Editor, k: String, e: JSONObject) {
        when {
            e.has("b") -> ed.putBoolean(k, e.getBoolean("b"))
            e.has("i") -> ed.putInt(k, e.getInt("i"))
            e.has("l") -> ed.putLong(k, e.getLong("l"))
            e.has("f") -> ed.putFloat(k, e.getDouble("f").toFloat())
            e.has("s") -> ed.putString(k, e.getString("s"))
        }
    }

    private fun set(e: JSONObject): Set<String>? = e.optJSONArray("set")?.let { a -> (0 until a.length()).map { a.getString(it) }.toSet() }

    /** Игровой прогресс: наборы объединяются, остальные значения берутся из копии только если на телефоне их нет */
    fun mergeGame(ctx: Context, json: String): Boolean {
        val o = try { JSONObject(json) } catch (_: Exception) { return false }
        val p = ctx.getSharedPreferences(GAME, Context.MODE_PRIVATE)
        val have = p.all
        val ed = p.edit()
        val skip = SKIP[GAME]!!
        o.keys().forEach { k ->
            if (k in skip) return@forEach
            val e = o.optJSONObject(k) ?: return@forEach
            val s = set(e)
            if (s != null) {
                val mine = p.getStringSet(k, emptySet())!!
                ed.putStringSet(k, mine + s)
            } else if (k !in have) put(ed, k, e)
        }
        ed.apply()
        return true
    }

    /** Оформление: только если на телефоне его ещё не меняли («touched»); возвращает true, если применено */
    fun restoreAppearance(ctx: Context, json: String): Boolean {
        val p = ctx.getSharedPreferences(APPEARANCE, Context.MODE_PRIVATE)
        if (p.getBoolean("touched", false)) return false
        val o = try { JSONObject(json) } catch (_: Exception) { return false }
        val ed = p.edit()
        val skip = SKIP[APPEARANCE]!!
        o.keys().forEach { k ->
            if (k in skip) return@forEach
            val e = o.optJSONObject(k) ?: return@forEach
            val s = set(e)
            if (s != null) ed.putStringSet(k, s) else put(ed, k, e)
        }
        ed.apply()
        return true
    }
}
