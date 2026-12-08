package com.kurmashev.moneta.receipt

import android.content.Context
import org.json.JSONObject

/*
 * ZENI 1.7.1 (требование H): диагностика распознавания по чеку — сколько запросов к Gemini реально ушло,
 * сколько из них повторных (внутри попытки и повторные запуски задачи), токены — только если Gemini их вернул,
 * и итог классификации (известные / новые / по правилам / неоднозначные), когда чек открыт на проверке.
 * Хранится на телефоне (SharedPreferences «zeni_diag»), последние 100 чеков. В копию и таблицу не попадает; ключей тут нет.
 */
object RecognitionLog {
    private const val FILE = "zeni_diag"
    private const val KEEP = 100

    data class Entry(
        val requests: Int = 0, val retries: Int = 0, val tokensIn: Int? = null, val tokensOut: Int? = null,
        val runs: Int = 0, val model: String = "", val at: Long = 0,
        val known: Int? = null, val new: Int? = null, val byRule: Int? = null, val ambiguous: Int? = null,
        val trail: String = ""
    ) {
        fun toJson(): JSONObject = JSONObject().put("requests", requests).put("retries", retries).put("runs", runs).put("model", model).put("at", at).put("trail", trail).apply {
            tokensIn?.let { put("tokensIn", it) }; tokensOut?.let { put("tokensOut", it) }
            known?.let { put("known", it) }; new?.let { put("new", it) }; byRule?.let { put("byRule", it) }; ambiguous?.let { put("ambiguous", it) }
        }
        companion object {
            fun of(o: JSONObject?): Entry = if (o == null) Entry() else Entry(o.optInt("requests"), o.optInt("retries"),
                if (o.has("tokensIn")) o.optInt("tokensIn") else null, if (o.has("tokensOut")) o.optInt("tokensOut") else null,
                o.optInt("runs"), o.optString("model"), o.optLong("at"),
                if (o.has("known")) o.optInt("known") else null, if (o.has("new")) o.optInt("new") else null,
                if (o.has("byRule")) o.optInt("byRule") else null, if (o.has("ambiguous")) o.optInt("ambiguous") else null,
                o.optString("trail"))
        }
    }

    /** Сложить запуск распознавания с прежними: повторный запуск задачи — тоже повтор */
    fun addRun(old: Entry, s: ReceiptAi.Stats, model: String, at: Long): Entry = old.copy(
        requests = old.requests + s.requests,
        retries = old.retries + s.retries + (if (old.requests > 0 && s.requests > 0) 1 else 0),
        tokensIn = if (s.tokensIn == null) old.tokensIn else (old.tokensIn ?: 0) + s.tokensIn!!,
        tokensOut = if (s.tokensOut == null) old.tokensOut else (old.tokensOut ?: 0) + s.tokensOut!!,
        runs = old.runs + 1, model = model.ifEmpty { old.model }, at = at,
        trail = listOf(old.trail, s.trail.joinToString(" → ")).filter { it.isNotEmpty() }.joinToString(" | ").takeLast(400))

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun get(ctx: Context, receiptId: String): Entry? =
        prefs(ctx).getString(receiptId, null)?.let { try { Entry.of(JSONObject(it)) } catch (_: Exception) { null } }

    fun all(ctx: Context): List<Pair<String, Entry>> = prefs(ctx).all.mapNotNull { (k, v) ->
        (v as? String)?.let { try { k to Entry.of(JSONObject(it)) } catch (_: Exception) { null } }
    }.sortedByDescending { it.second.at }

    private fun put(ctx: Context, receiptId: String, e: Entry) {
        val p = prefs(ctx)
        val ed = p.edit().putString(receiptId, e.toJson().toString())
        val extra = all(ctx).filter { it.first != receiptId }.drop(KEEP - 1)
        extra.forEach { ed.remove(it.first) }
        ed.apply()
    }

    fun recordRun(ctx: Context, receiptId: String, s: ReceiptAi.Stats, model: String) {
        if (s.requests == 0) return
        put(ctx, receiptId, addRun(get(ctx, receiptId) ?: Entry(), s, model, System.currentTimeMillis()))
    }

    fun recordClassification(ctx: Context, receiptId: String, known: Int, new: Int, byRule: Int, ambiguous: Int) {
        val e = get(ctx, receiptId) ?: Entry(at = System.currentTimeMillis())
        put(ctx, receiptId, e.copy(known = known, new = new, byRule = byRule, ambiguous = ambiguous))
    }
}
