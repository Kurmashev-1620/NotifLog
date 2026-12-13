package com.kurmashev.moneta.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * DAILY-003: назначение покупки — необязательные метки владельца («для дома», «подарок» и свои).
 * Хранятся отдельно от операций (настройки "purpose"): сумма, дата, счёт, категория и поле tags операции не меняются,
 * миграции нет. Метку ставит только владелец, приложение само намерение не угадывает.
 * Одна операция может иметь несколько меток. Метка не может повторять название категории.
 */
object Purpose {
    const val PREFS = "purpose"
    private const val CUSTOM = "custom"
    private const val OP = "op_"
    const val MAX_LEN = 24
    val DEFAULTS = listOf("для себя", "для дома", "для семьи", "подарок", "для работы", "для путешествия")

    private fun p(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun custom(ctx: Context): List<String> = p(ctx).getStringSet(CUSTOM, emptySet())!!.sortedBy { it.lowercase() }
    fun all(ctx: Context): List<String> = DEFAULTS + custom(ctx).filter { c -> DEFAULTS.none { it.equals(c, true) } }

    fun of(ctx: Context, opId: String): Set<String> = p(ctx).getStringSet(OP + opId, emptySet())!!.toSet()
    fun allOps(ctx: Context): Map<String, Set<String>> = p(ctx).all.filterKeys { it.startsWith(OP) }
        .mapNotNull { (k, v) -> (v as? Set<*>)?.let { s -> k.removePrefix(OP) to s.map { it.toString() }.toSet() } }.toMap()

    /** Метки операции; пустой набор убирает запись. Финансовые данные операции не трогаются. */
    fun set(ctx: Context, opId: String, labels: Set<String>) {
        val clean = labels.map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        p(ctx).edit().apply { if (clean.isEmpty()) remove(OP + opId) else putStringSet(OP + opId, clean) }.apply()
    }

    /** Проверка новой метки; null — можно добавить, иначе понятная причина */
    fun problem(name: String, existing: List<String>, cats: List<CategoryEntity>): String? {
        val n = name.trim()
        return when {
            n.isEmpty() -> "Введите название"
            n.length > MAX_LEN -> "Не длиннее $MAX_LEN символов"
            existing.any { it.equals(n, true) } -> "Такая метка уже есть"
            cats.any { !it.deleted && it.name.trim().equals(n, true) } -> "Так называется категория — метка не должна её повторять"
            else -> null
        }
    }

    fun addCustom(ctx: Context, name: String, cats: List<CategoryEntity>): String? {
        problem(name, all(ctx), cats)?.let { return it }
        val s = p(ctx).getStringSet(CUSTOM, emptySet())!!.toMutableSet().apply { add(name.trim()) }
        p(ctx).edit().putStringSet(CUSTOM, s).apply()
        return null
    }

    /** Убирает свою метку из списка; у уже отмеченных операций она остаётся, пока её не снимут */
    fun removeCustom(ctx: Context, name: String) {
        val s = p(ctx).getStringSet(CUSTOM, emptySet())!!.filterNot { it.equals(name, true) }.toSet()
        p(ctx).edit().putStringSet(CUSTOM, s).apply()
    }

    /** Сумма и число расходов по меткам (в основной валюте), удалённые операции не считаются */
    fun totals(labels: Map<String, Set<String>>, ops: List<OperationEntity>): Map<String, Pair<Int, Double>> {
        val byId = ops.filter { !it.deleted && it.type == OpType.EXPENSE }.associateBy { it.id }
        val out = linkedMapOf<String, Pair<Int, Double>>()
        labels.forEach { (id, set) ->
            val o = byId[id] ?: return@forEach
            set.forEach { l -> val (n, s) = out[l] ?: (0 to 0.0); out[l] = (n + 1) to (s + o.amountBase) }
        }
        return out
    }

    fun export(ctx: Context): String = PrefsBackup.export(ctx, PREFS)

    /** Восстановление: свои метки объединяются; метки операции из копии берутся, только если на телефоне у неё меток нет */
    fun merge(ctx: Context, json: String): Boolean {
        val o = try { JSONObject(json) } catch (_: Exception) { return false }
        val pr = p(ctx); val ed = pr.edit()
        o.keys().forEach { k ->
            val a: JSONArray = o.optJSONObject(k)?.optJSONArray("set") ?: return@forEach
            val s = (0 until a.length()).map { a.getString(it) }.toSet()
            when {
                k == CUSTOM -> ed.putStringSet(CUSTOM, pr.getStringSet(CUSTOM, emptySet())!! + s)
                k.startsWith(OP) && !pr.contains(k) -> ed.putStringSet(k, s)
            }
        }
        ed.apply()
        return true
    }
}
