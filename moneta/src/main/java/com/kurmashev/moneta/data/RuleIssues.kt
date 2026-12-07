package com.kurmashev.moneta.data

import org.json.JSONArray
import org.json.JSONObject

/*
 * Замечание к 1.6.7: правило из резервной копии, которое нельзя восстановить как есть (нет категории или счёта),
 * не теряется и не привязывается к произвольной категории или счёту. Запоминается здесь с описанием проблемы;
 * владелец связывает его вручную («Состояние ZENI» → «Правила из копии») или отказывается от него.
 * Хранится в настройках (не в финансовой базе), переживает перезапуск.
 */
object RuleIssues {
    private const val KEY = "ruleIssues"

    /**
     * kind: merchant — «продавец → категория» (категории missingId нет); source — «приложение банка → счёт» (счёта missingId нет,
     * правило восстановлено без счёта — уведомления этого банка будут спрашивать счёт).
     */
    data class Issue(val kind: String, val key: String, val type: String, val name: String, val missingId: String, val at: Long) {
        val id get() = "$kind|$key|$type"
        val text get() = when (kind) {
            "merchant" -> "«$name» → категория из копии не найдена"
            else -> "«$name» → счёт из копии не найден"
        }
    }

    private fun prefs() = com.kurmashev.moneta.MonetaApp.instance.getSharedPreferences("moneta", 0)

    fun all(): List<Issue> = try {
        val a = JSONArray(prefs().getString(KEY, "[]"))
        (0 until a.length()).map { a.getJSONObject(it) }.map {
            Issue(it.getString("kind"), it.getString("key"), it.optString("type"), it.optString("name"), it.optString("missingId"), it.optLong("at"))
        }
    } catch (_: Exception) { emptyList() }

    private fun save(list: List<Issue>) {
        prefs().edit().putString(KEY, JSONArray(list.map {
            JSONObject().put("kind", it.kind).put("key", it.key).put("type", it.type).put("name", it.name).put("missingId", it.missingId).put("at", it.at)
        }).toString()).apply()
    }

    fun add(list: List<Issue>) {
        if (list.isEmpty()) return
        val m = LinkedHashMap<String, Issue>(); all().forEach { m[it.id] = it }; list.forEach { m[it.id] = it }
        save(m.values.toList())
    }

    fun remove(id: String) = save(all().filter { it.id != id })

    /** Связать вручную: правило «продавец → категория» с выбранной владельцем категорией */
    suspend fun resolveMerchant(dao: MonetaDao, i: Issue, categoryId: String) {
        dao.upsertMerchantRule(MerchantRuleEntity(i.key, i.type, categoryId)); remove(i.id)
    }

    /** Связать вручную: источник уведомлений с выбранным владельцем счётом */
    suspend fun resolveSource(dao: MonetaDao, i: Issue, accountId: String) {
        val r = dao.sourceRule(i.key) ?: SourceRuleEntity(i.key, i.name, null, 1)
        dao.upsertSourceRules(listOf(r.copy(accountId = accountId))); remove(i.id)
    }
}
