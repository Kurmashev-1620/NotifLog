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

    /** Настройки приложения (файл "moneta"): переносятся только эти — режимы и выборы владельца */
    const val APP = "moneta"
    /**
     * Режим чеков, подкатегории, продавец как подкатегория, база знаний, модель распознавания, основной счёт,
     * последние счета, активная поездка. Не переносятся: вход в Google, адрес таблицы, отметки синхронизации и миграций;
     * ключ распознавания хранится отдельно в зашифрованном виде и в копию не попадает никогда.
     */
    val APP_KEYS = setOf("receiptMode", "subMode", "merchantSub", "knowledgeOn", "geminiModel", "homeAccountId",
        "lastAccount", "lastTransferFrom", "lastTransferTo", "activeTripId",
        // вид Google Таблицы (светлая или тёмная) — выбор владельца, тоже восстанавливается
        "sheetsLight",
        // 17.12.2026, Onboarding 2.0: имя для приветствия
        "userName")
    /** Icon Studio: избранные и недавние иконки и цвета */
    const val ICONSTUDIO = "iconstudio"
    /** Свой период на вкладке «Период» */
    const val PERIOD = "period"
    /** Свои фото-иконки (маленькие файлы webp) */
    const val ICON_FILES = "iconFiles"

    fun export(ctx: Context, name: String, only: Set<String>? = null): String {
        val skip = SKIP[name] ?: emptySet()
        val o = JSONObject()
        ctx.getSharedPreferences(name, Context.MODE_PRIVATE).all.forEach { (k, v) ->
            if (k in skip || v == null || (only != null && k !in only)) return@forEach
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

    /**
     * Настройки из копии. overwrite = false (обычное восстановление): берутся только ключи, которых на телефоне нет —
     * свои настройки главнее. overwrite = true (полное восстановление): значения копии заменяют свои.
     * only — какие ключи разрешено переносить. Возвращает число применённых значений.
     */
    fun restorePrefs(ctx: Context, name: String, json: String, overwrite: Boolean, only: Set<String>? = null): Int {
        val o = try { JSONObject(json) } catch (_: Exception) { return 0 }
        val p = ctx.getSharedPreferences(name, Context.MODE_PRIVATE)
        val have = p.all
        val skip = SKIP[name] ?: emptySet()
        val ed = p.edit()
        var n = 0
        o.keys().forEach { k ->
            if (k in skip || (only != null && k !in only)) return@forEach
            if (!overwrite && k in have) return@forEach
            val e = o.optJSONObject(k) ?: return@forEach
            val s = set(e)
            if (s != null) ed.putStringSet(k, s) else put(ed, k, e)
            n++
        }
        ed.apply()
        return n
    }

    private val ICON_NAME = Regex("[A-Za-z0-9_-]{1,40}\\.webp")

    /** Свои фото-иконки → {имя файла: base64}; не больше 300 файлов по 64 КБ */
    fun exportIconFiles(ctx: Context): String {
        val o = JSONObject()
        val files = java.io.File(ctx.filesDir, "icons").listFiles()?.filter { it.isFile && ICON_NAME.matches(it.name) && it.length() in 1..65_536 }
            ?.sortedBy { it.name }?.take(300) ?: emptyList()
        files.forEach { f -> o.put(f.name, android.util.Base64.encodeToString(f.readBytes(), android.util.Base64.NO_WRAP)) }
        return o.toString()
    }

    /** Фото-иконки из копии: файл пишется, если его нет (или overwrite). Имена проверяются — только папка icons. */
    fun restoreIconFiles(ctx: Context, json: String, overwrite: Boolean): Int {
        val o = try { JSONObject(json) } catch (_: Exception) { return 0 }
        val dir = java.io.File(ctx.filesDir, "icons").apply { mkdirs() }
        var n = 0
        o.keys().forEach { name ->
            if (!ICON_NAME.matches(name)) return@forEach
            val f = java.io.File(dir, name)
            if (f.exists() && !overwrite) return@forEach
            val bytes = try { android.util.Base64.decode(o.getString(name), android.util.Base64.NO_WRAP) } catch (_: Exception) { return@forEach }
            if (bytes.isEmpty() || bytes.size > 65_536) return@forEach
            f.writeBytes(bytes); n++
        }
        return n
    }

    /**
     * Оформление: только если на телефоне его ещё не меняли («touched»); возвращает true, если применено.
     * force — полное восстановление из копии: оформление копии применяется всегда (кроме входа по отпечатку и скрытия сумм).
     */
    fun restoreAppearance(ctx: Context, json: String, force: Boolean = false): Boolean {
        val p = ctx.getSharedPreferences(APPEARANCE, Context.MODE_PRIVATE)
        if (!force && p.getBoolean("touched", false)) return false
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
