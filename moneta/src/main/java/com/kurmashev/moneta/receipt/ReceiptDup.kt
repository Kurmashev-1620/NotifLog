package com.kurmashev.moneta.receipt

import com.kurmashev.moneta.data.ReceiptEntity
import com.kurmashev.moneta.data.ReceiptStatus
import com.kurmashev.moneta.data.Rates
import org.json.JSONObject
import kotlin.math.abs

/*
 * Поиск возможных дубликатов чеков (замечание к 1.6.4, п. 4–5).
 *
 * Сравнивается: нормализованное название продавца, день, время (если распознано), валюта, итог, номер чека
 * (если распознан), состав позиций и само фото (SHA-256). Совпадения только суммы и даты недостаточно:
 * продавец тоже должен совпасть, а разный номер чека или явно разный состав снимают подозрение.
 * Учитывается повторная фотография того же документа: фото другое (хеш разный), а содержимое то же.
 *
 * Только подсказка владельцу. Ничего не удаляется и не объединяется автоматически.
 */
object ReceiptDup {
    enum class Level { LIKELY, POSSIBLE }
    data class Match(val other: ReceiptEntity, val level: Level, val reasons: List<String>)

    /** Номер чека и время — из ответа нейросети, если она их распознала (поля «number», «time») */
    fun meta(raw: String): Pair<String, String> = try {
        val o = JSONObject(raw.substring(raw.indexOf('{').coerceAtLeast(0), raw.lastIndexOf('}') + 1))
        o.optString("number").trim().filter { it.isLetterOrDigit() } to o.optString("time").trim()
    } catch (_: Exception) { "" to "" }

    private fun minutes(t: String): Int? = Regex("""(\d{1,2})[:.](\d{2})""").find(t)?.let { m ->
        m.groupValues[1].toInt() * 60 + m.groupValues[2].toInt()
    }

    private fun itemKey(n: String) = n.lowercase().replace('ё', 'е').filter { it.isLetterOrDigit() }

    /** Сходство составов 0…1 (по названиям позиций с учётом повторов); null — у кого-то позиций нет */
    fun itemsSimilarity(a: ReceiptEntity, b: ReceiptEntity): Double? {
        val x = ReceiptAi.itemsFromJson(a.itemsJson).map { itemKey(it.name) + "|" + Math.round(it.sum * 100) }
        val y = ReceiptAi.itemsFromJson(b.itemsJson).map { itemKey(it.name) + "|" + Math.round(it.sum * 100) }
        if (x.isEmpty() || y.isEmpty()) return null
        val cx = x.groupingBy { it }.eachCount(); val cy = y.groupingBy { it }.eachCount()
        val inter = (cx.keys intersect cy.keys).sumOf { minOf(cx.getValue(it), cy.getValue(it)) }
        return inter.toDouble() / maxOf(x.size, y.size)
    }

    fun check(r: ReceiptEntity, all: List<ReceiptEntity>): List<Match> {
        val (num, time) = meta(r.resultJson)
        return all.asSequence()
            .filter { it.id != r.id && !it.deleted && it.status != ReceiptStatus.REJECTED }
            .mapNotNull { o ->
                // то же фото — дубликат независимо от остального
                if (r.checksum.isNotEmpty() && r.checksum == o.checksum) return@mapNotNull Match(o, Level.LIKELY, listOf("то же фото"))
                if (!Merchants.same(r.store, o.store)) return@mapNotNull null
                if (r.currency != o.currency || abs(r.total - o.total) > 0.005) return@mapNotNull null
                if (Rates.day(r.date) != Rates.day(o.date)) return@mapNotNull null
                val why = arrayListOf("продавец, дата, валюта и итог совпадают")
                var level = Level.POSSIBLE
                val (on, ot) = meta(o.resultJson)
                if (num.isNotEmpty() && on.isNotEmpty()) {
                    if (num != on) return@mapNotNull null            // разные номера чеков — разные покупки
                    why += "тот же номер чека"; level = Level.LIKELY
                }
                val tm = minutes(time); val otm = minutes(ot)
                if (tm != null && otm != null) {
                    if (abs(tm - otm) > 5) { why += "время разное ($time и $ot)"; return@mapNotNull Match(o, Level.POSSIBLE, why) }
                    why += "то же время"
                }
                val sim = itemsSimilarity(r, o)
                if (sim != null) {
                    if (sim >= 0.8) { why += "тот же состав позиций"; level = Level.LIKELY }
                    else if (sim <= 0.3) { why += "состав позиций разный"; level = Level.POSSIBLE }
                    else why += "состав совпадает частично"
                }
                Match(o, level, why)
            }.toList()
    }

    /** Пара возможных повторов для центра дубликатов (RECEIPT-001) */
    data class Pair2(val a: ReceiptEntity, val b: ReceiptEntity, val level: Level, val reasons: List<String>) {
        val key get() = if (a.id < b.id) "${a.id}|${b.id}" else "${b.id}|${a.id}"
    }

    /**
     * Все пары возможных повторов среди чеков (кроме отклонённых и удалённых), без тех, что владелец уже отметил
     * «разные покупки» (если с тех пор чеки не менялись). Сначала вероятные.
     *
     * Полная проверка ([check]) идёт только внутри групп, где совпадение вообще возможно: то же фото (в любой день) или
     * тот же продавец, день и валюта. Раньше каждый чек сравнивался с каждым, и вкладка «Чек» открывалась с задержкой.
     */
    fun pairs(all: List<ReceiptEntity>, isDifferent: (ReceiptEntity, ReceiptEntity) -> Boolean): List<Pair2> {
        val live = all.filter { !it.deleted && it.status != ReceiptStatus.REJECTED && it.status != ReceiptStatus.HOLD && it.status !in ReceiptStatus.ACTIVE }
        val seen = HashSet<String>()
        val out = ArrayList<Pair2>()
        val norm = HashMap<String, String>()
        val keys = live.map { r ->
            val store = norm.getOrPut(r.store) { Merchants.norm(r.store) }
            if (store.isEmpty()) null else Triple(store, r.currency, Rates.day(r.date))
        }
        val byKey = live.indices.filter { keys[it] != null }.groupBy { keys[it] }
        val byPhoto = live.indices.filter { live[it].checksum.isNotEmpty() }.groupBy { live[it].checksum }
        for ((i, r) in live.withIndex()) {
            // порядок кандидатов — как в исходном списке: от него зависит, какой чек пары показан первым
            val near = (byKey[keys[i]].orEmpty() + byPhoto[r.checksum].orEmpty()).toSortedSet()
            if (near.size < 2) continue
            for (m in check(r, near.map { live[it] })) {
                val p = Pair2(r, m.other, m.level, m.reasons)
                if (!seen.add(p.key)) continue
                if (isDifferent(r, m.other)) continue
                out += p
            }
        }
        return out.sortedWith(compareBy<Pair2> { it.level.ordinal }.thenByDescending { maxOf(it.a.date, it.b.date) })
    }
}
