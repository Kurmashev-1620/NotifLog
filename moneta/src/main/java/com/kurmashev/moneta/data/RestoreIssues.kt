package com.kurmashev.moneta.data

import org.json.JSONArray
import org.json.JSONObject

/*
 * 1.7: диагностика последнего восстановления из копии — записи, которые не восстановлены из-за недоступных связей
 * (нет счёта, категории, родительской категории, товара, продавца), и замечания проверки набора копий.
 * Ничего не исправляется автоматически; список виден в «Состоянии ZENI».
 */
object RestoreIssues {
    private const val KEY = "restoreIssues"
    private const val NOTES = "restoreNotes"

    data class Issue(val kind: String, val id: String, val title: String, val reason: String)

    private fun prefs() = com.kurmashev.moneta.MonetaApp.instance.getSharedPreferences("moneta", 0)

    fun set(list: List<Issue>) {
        prefs().edit().putString(KEY, JSONArray(list.map {
            JSONObject().put("kind", it.kind).put("id", it.id).put("title", it.title).put("reason", it.reason)
        }).toString()).apply()
    }

    fun all(): List<Issue> = try {
        val a = JSONArray(prefs().getString(KEY, "[]"))
        (0 until a.length()).map { a.getJSONObject(it) }.map { Issue(it.optString("kind"), it.optString("id"), it.optString("title"), it.optString("reason")) }
    } catch (_: Exception) { emptyList() }

    /** Замечания проверки копий (манифест, суммы, знания) — текстом */
    fun setNotes(lines: List<String>) = prefs().edit().putString(NOTES, JSONArray(lines).toString()).apply()
    fun notes(): List<String> = try { JSONArray(prefs().getString(NOTES, "[]")).let { a -> (0 until a.length()).map { a.getString(it) } } } catch (_: Exception) { emptyList() }

    fun clear() = prefs().edit().remove(KEY).remove(NOTES).apply()

    fun label(kind: String) = when (kind) {
        "operation" -> "операция"; "transfer" -> "перевод"; "category" -> "категория"; "budget" -> "бюджет"
        "recurring" -> "регулярный платёж"; else -> kind
    }
}
