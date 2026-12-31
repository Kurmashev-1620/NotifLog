package com.kurmashev.moneta.google

import com.kurmashev.moneta.data.Backup
import com.kurmashev.moneta.knowledge.PriceIntel
import org.json.JSONObject
import java.security.MessageDigest

/*
 * Три уровня хранения (решение владельца 14.12.2026, docs/ZENI-COLLECTION-2.md §12):
 * Room → Google Таблица (резерв в двух слотах A/B) → полные копии на Google Drive.
 *
 * Резерв A/B: два скрытых листа. Новая копия пишется в слот, который сейчас НЕ последний исправный; шапка слота сначала
 * помечается «запись…», после записи слот читается обратно и сверяется SHA-256, и только тогда в шапку ставится номер
 * ревизии и сумма (commit marker). Оборвалась запись — у слота нет отметки, восстановление берёт другой, целый.
 *
 * Защита от пустых данных: копия не обновляется, если на телефоне вдруг стало намного меньше записей, чем в последней
 * исправной копии (например, после переустановки без восстановления). Обновить её можно только явным подтверждением.
 */
object BackupSafety {

    /** Слоты резерва: A — прежний лист «ZENI · резерв» (копии до A/B читаются как ревизия 0), B — новый */
    data class Slot(val sheetId: Int, val title: String)
    val SLOT_A = Slot(GoogleSync.VAULT_ID, GoogleSync.VAULT)
    val SLOT_B = Slot(91, "ZENI · резерв B")
    val SLOTS = listOf(SLOT_A, SLOT_B)

    const val TITLE = "ZENI — резервная копия. Не редактировать: лист читает восстановление."

    // ---------- Количества (для защиты и предпросмотра) ----------

    data class Counts(val accounts: Int, val ops: Int, val receipts: Int) {
        fun json(): JSONObject = JSONObject().put("accounts", accounts).put("ops", ops).put("receipts", receipts)
        companion object {
            fun parse(o: JSONObject?): Counts? = o?.let {
                if (!it.has("ops")) null else Counts(it.optInt("accounts"), it.optInt("ops"), it.optInt("receipts"))
            }
            fun parse(s: String?): Counts? = try { if (s.isNullOrBlank()) null else parse(JSONObject(s)) } catch (_: Exception) { null }
        }
    }

    fun counts(c: Backup.Content) = Counts(c.accounts.count { !it.deleted }, c.ops.count { !it.deleted },
        c.receipts.count { !it.deleted && it.status == com.kurmashev.moneta.data.ReceiptStatus.CONFIRMED })

    /**
     * Причина не обновлять копию: данных стало намного меньше, чем в последней исправной копии.
     * Порог — половина операций (при 20+ операциях в копии) или ни одного счёта при счетах в копии.
     */
    fun shrinkReason(prev: Counts?, cur: Counts): String? {
        if (prev == null) return null
        return when {
            prev.accounts > 0 && cur.accounts == 0 -> "на телефоне нет ни одного счёта, а в последней копии их ${prev.accounts}"
            prev.ops >= 20 && cur.ops * 2 < prev.ops -> "на телефоне ${cur.ops} операций, а в последней копии ${prev.ops}"
            prev.receipts >= 10 && cur.receipts * 2 < prev.receipts -> "на телефоне ${cur.receipts} чеков, а в последней копии ${prev.receipts}"
            else -> null
        }
    }

    /**
     * «Добавить недостающее» из копии в другой основной валюте: суммы в пересчёте оказались бы неверными.
     * Текст для экрана или null — можно восстанавливать.
     */
    fun baseMismatch(c: Backup.Content, phoneBase: String): String? =
        if (c.base.isBlank() || phoneBase.isBlank() || c.base == phoneBase || c.ops.isEmpty()) null
        else "Не восстановлено: копия ведётся в ${c.base}, а основная валюта на телефоне — $phoneBase. Выберите восстановление " +
            "«Полностью» (валюта вернётся из копии) или сначала сделайте основной валютой ${c.base}. Данные телефона не изменены."

    // ---------- Слоты A/B ----------

    /** Шапка слота: [заголовок, дата, мета JSON, ""]; мета: rev, sha, at (мс), counts; state=writing — запись не завершена */
    data class Head(val slot: Slot, val stamp: String, val rev: Long, val sha: String, val at: Long, val counts: Counts?, val writing: Boolean) {
        /** Исправна по шапке: завершённая запись (или прежний резерв без меты — ревизия 0) */
        val committed get() = !writing
    }

    fun headRow(stamp: String, meta: JSONObject): List<Any> = listOf(TITLE, stamp, meta.toString(), "")

    fun writingMeta(): JSONObject = JSONObject().put("state", "writing")

    fun commitMeta(rev: Long, sha: String, at: Long, counts: Counts?): JSONObject =
        JSONObject().put("state", "ok").put("rev", rev).put("sha", sha).put("at", at).apply { counts?.let { put("counts", it.json()) } }

    fun parseHead(slot: Slot, row: List<Any?>?): Head? {
        if (row == null || row.isEmpty()) return null
        val stamp = row.getOrNull(1)?.toString().orEmpty()
        val metaText = row.getOrNull(2)?.toString().orEmpty()
        if (metaText.isBlank()) return if (stamp.isEmpty()) null else Head(slot, stamp, 0, "", 0, null, false)   // резерв до A/B
        val m = try { JSONObject(metaText) } catch (_: Exception) { return Head(slot, stamp, -1, "", 0, null, true) }
        val writing = m.optString("state") != "ok"
        return Head(slot, stamp, m.optLong("rev", -1), m.optString("sha"), m.optLong("at"), Counts.parse(m.optJSONObject("counts")), writing)
    }

    /** Порядок чтения: завершённые, новые первыми */
    fun readOrder(heads: List<Head?>): List<Head> = heads.filterNotNull().filter { it.committed }.sortedByDescending { it.rev }

    /** Куда писать: не в последний исправный слот */
    fun target(heads: List<Head?>): Slot {
        val best = readOrder(heads).firstOrNull() ?: return SLOT_A
        return if (best.slot == SLOT_A) SLOT_B else SLOT_A
    }

    fun nextRev(heads: List<Head?>): Long = (heads.filterNotNull().maxOfOrNull { it.rev } ?: 0L).coerceAtLeast(0L) + 1

    /** Контрольная сумма набора текстов резерва (виды по алфавиту) */
    fun sha(texts: Map<String, String>): String {
        val md = MessageDigest.getInstance("SHA-256")
        texts.keys.sorted().forEach { k -> md.update(k.toByteArray()); md.update(0); md.update(texts[k]!!.toByteArray(Charsets.UTF_8)); md.update(0) }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    /** Слот прочитан целиком: тексты совпадают с суммой в шапке? (резерв до A/B — достаточно читаемых финансов) */
    fun verify(head: Head, texts: Map<String, String>): Boolean =
        if (head.sha.isEmpty()) texts["finance"] != null && head.rev == 0L else sha(texts) == head.sha

    // ---------- Предпросмотр копии ----------

    data class Preview(
        val label: String, val accounts: Int, val ops: Int, val transfers: Int, val receipts: Int, val manual: Int,
        val merchants: Int, val products: Int, val prices: Int, val categories: Int, val settings: Int, val knowledge: Boolean,
        val problems: List<String>
    ) {
        fun lines(): List<String> = listOf(
            "Счета: $accounts · категории: $categories",
            "Операции: $ops · переводы: $transfers",
            "Чеки: $receipts" + (if (manual > 0) " (из них покупок без чека: $manual)" else ""),
            if (knowledge) "Магазины: $merchants · товары: $products · цен в истории: $prices" else "База знаний: нет в копии",
            if (settings > 0) "Настройки и оформление: есть" else "Настройки и оформление: нет в копии"
        )
    }

    fun preview(label: String, finText: String, knText: String?, problems: List<String>): Preview? {
        val c = try { Backup.fromJson(finText) } catch (_: Exception) { return null }
        val kn = try { knText?.let { JSONObject(it) } } catch (_: Exception) { null }
        val confirmed = c.receipts.filter { !it.deleted && it.status == com.kurmashev.moneta.data.ReceiptStatus.CONFIRMED }
        return Preview(label, c.accounts.count { !it.deleted }, c.ops.count { !it.deleted }, c.transfers.count { !it.deleted },
            confirmed.size, confirmed.count { PriceIntel.isManual(it) },
            kn?.optJSONArray("merchants")?.length() ?: 0, kn?.optJSONArray("products")?.length() ?: 0,
            PriceIntel.observations(c.receipts).values.sumOf { it.size }, c.categories.count { !it.deleted },
            c.settings.size, kn != null, problems)
    }
}
