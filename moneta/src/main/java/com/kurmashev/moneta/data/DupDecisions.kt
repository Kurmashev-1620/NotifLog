package com.kurmashev.moneta.data

import com.kurmashev.moneta.MonetaApp
import com.kurmashev.moneta.receipt.Merchants
import com.kurmashev.moneta.receipt.ReceiptAi
import org.json.JSONObject
import java.security.MessageDigest

/*
 * RECEIPT-002. Решения владельца «Это разные покупки».
 *
 * Ключ — постоянные ID двух чеков (одинаковые на всех устройствах и после восстановления).
 * Значение — «отпечаток» содержимого обоих чеков (продавец, итог, валюта, день, позиции). Пока содержимое не
 * изменилось существенно, пара больше не предлагается; если чек поправили (итог, позиции, продавец) — пара снова
 * проверяется. Хранится на телефоне и в резервной копии на Google Диске (версия 5), при восстановлении сливается.
 * База данных не расширяется (миграция не нужна).
 */
object DupDecisions {
    private val p get() = MonetaApp.instance.getSharedPreferences("appearance", 0)
    private const val KEY = "dupDecisions"

    fun pairKey(a: String, b: String) = if (a < b) "$a|$b" else "$b|$a"

    /** Отпечаток содержимого чека: меняется только при существенной правке документа */
    fun fingerprint(r: ReceiptEntity): String {
        val items = ReceiptAi.itemsFromJson(r.itemsJson).map { it.name.lowercase().filter { c -> c.isLetterOrDigit() } + ":" + Math.round(it.sum * 100) }.sorted()
        val s = listOf(Merchants.norm(r.store), Math.round(r.total * 100).toString(), r.currency, Rates.day(r.date), items.joinToString(",")).joinToString("|")
        return MessageDigest.getInstance("SHA-1").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }.take(16)
    }

    private fun pairFp(a: ReceiptEntity, b: ReceiptEntity) =
        if (a.id < b.id) fingerprint(a) + "/" + fingerprint(b) else fingerprint(b) + "/" + fingerprint(a)

    fun all(): Map<String, String> = try {
        val o = JSONObject(p.getString(KEY, "{}") ?: "{}")
        o.keys().asSequence().associateWith { o.getString(it) }
    } catch (_: Exception) { emptyMap() }

    private fun save(m: Map<String, String>) { p.edit().putString(KEY, JSONObject(m).toString()).apply() }

    /** Владелец подтвердил: это разные покупки */
    fun markDifferent(a: ReceiptEntity, b: ReceiptEntity) { save(all() + (pairKey(a.id, b.id) to pairFp(a, b))) }

    /** Пара уже проверена и с тех пор не менялась */
    fun isDifferent(a: ReceiptEntity, b: ReceiptEntity, m: Map<String, String> = all()): Boolean =
        m[pairKey(a.id, b.id)] == pairFp(a, b)

    /** Слияние из резервной копии: решения с телефона не теряются */
    fun merge(from: Map<String, String>) { if (from.isNotEmpty()) save(all() + from.filterKeys { it !in all() }) }
}
