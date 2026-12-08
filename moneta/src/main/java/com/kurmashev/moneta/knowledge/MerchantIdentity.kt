package com.kurmashev.moneta.knowledge

import com.kurmashev.moneta.data.AppDb
import com.kurmashev.moneta.data.ReceiptStatus
import com.kurmashev.moneta.receipt.Merchants
import org.json.JSONArray
import org.json.JSONObject

/*
 * ZENI 1.7.1 — Smart Merchant Selector (MERCHANT-001…010, ZENI-INTELLIGENCE.md §20).
 * Всё локально: ни поиск, ни сопоставление не обращаются к Gemini и работают без интернета.
 * Хранение — существующие kn_merchant и kn_merchant_alias (Room v10, без миграции):
 * - признаки торговой точки (телефон, налоговый и регистрационный номера, касса, точка) — в factsJson продавца, поле "ids";
 * - повреждённое написание — псевдоним с source = "context" и ключом "raw:…": сам по себе продавца не выбирает,
 *   только вместе с совпавшим признаком; без признака — лишь предложение. Сведения о подтверждении — factsJson "contextAliases".
 * - общие слова («Кафе», «Магазин»…) не становятся названием и не запоминаются как написание продавца.
 */
object MerchantName {
    const val CONTEXT = "context"

    private val GENERIC = setOf(
        "кафе", "ресторан", "столовая", "магазин", "супермаркет", "минимаркет", "маркет", "аптека", "бар", "кофейня", "пекарня", "буфет",
        "закусочная", "фастфуд", "общепит", "продукты", "кулинария", "чек", "касса", "кассовый", "товарный", "фискальный", "покупка",
        "shop", "store", "cafe", "café", "restaurant", "canteen", "market", "supermarket", "minimarket", "mart", "pharmacy", "bakery", "bar",
        "food", "foods", "kitchen", "fastfood", "fast", "retail", "receipt", "cash", "memo", "invoice", "bill", "sale", "sales", "the", "and"
    )

    /** Только общие слова — это тип заведения, а не название конкретного продавца */
    fun isGeneric(name: String): Boolean {
        val w = name.lowercase().replace('ё', 'е').split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotEmpty() }
        return w.isNotEmpty() && w.all { it in GENERIC }
    }

    private fun suspicious(c: Char): Boolean = c in '─'..'▟' || c == '�' || c in ''..'' ||
        Character.isISOControl(c) || c in '■'..'◿' || c == '?' || c == '¤' || c == '¦'

    private val MOJIBAKE = Regex("[ÐÑ][\\u0080-\\u00BF]|Ã[\\u0080-\\u00BF]|Â[\\u0080-\\u00BF]|â€")

    /** Повреждённое написание: символы рамок, «кракозябры» (ошибка кодировки), смесь алфавитов внутри слова */
    fun damaged(raw: String?): Boolean {
        val t = raw?.trim() ?: return false
        val vis = t.filter { !it.isWhitespace() }
        if (vis.isEmpty()) return false
        if (vis.count { suspicious(it) } * 5 >= vis.length) return true
        if (MOJIBAKE.findAll(t).count() >= 2) return true
        val mixed = t.split(Regex("\\s+")).count { w ->
            w.any { it in 'a'..'z' || it in 'A'..'Z' } && w.any { Character.UnicodeBlock.of(it) == Character.UnicodeBlock.CYRILLIC }
        }
        return mixed >= 2
    }

    /** Название без общих слов: «Столовая Роин Ворлд» → «роин ворлд» */
    fun core(name: String): String = name.lowercase().replace('ё', 'е').split(Regex("[^\\p{L}\\p{N}]+"))
        .filter { it.isNotEmpty() && it !in GENERIC }.joinToString(" ")

    /**
     * Насколько похожи два читаемых названия с учётом ошибок распознавания («Роум Ворид» ≈ «Роин Ворлд»):
     * 1 − расстояние Левенштейна / длина, по названию без общих слов и по русско-английскому «скелету».
     */
    fun closeness(a: String, b: String): Double {
        val x = core(a).replace(" ", ""); val y = core(b).replace(" ", "")
        if (x.length < 5 || y.length < 5) return 0.0
        fun r(p: String, q: String) = if (p.isEmpty() || q.isEmpty()) 0.0 else 1.0 - KnText.levenshtein(p, q).toDouble() / maxOf(p.length, q.length)
        return maxOf(r(x, y), r(MerchantDirectory.skeleton(x), MerchantDirectory.skeleton(y)))
    }

    /** Ключ повреждённого написания: как напечатано, без пробелов, без учёта регистра */
    fun rawKey(raw: String): String = "raw:" + raw.lowercase().filter { !it.isWhitespace() }.take(80)

    /** Достаточно ли написание уникально, чтобы само по себе указывать на продавца */
    fun distinctive(raw: String): Boolean {
        if (damaged(raw) || isGeneric(raw)) return false
        val n = Merchants.norm(raw)
        return n.count { it.isLetter() } >= 4
    }

    enum class Status(val label: String) {
        RECOGNIZED("Распознан"), KNOWN("Известный продавец"), AMBIGUOUS("Неоднозначное совпадение"), UNREADABLE("Нечитаемое название"),
        DAMAGED("Повреждённое написание"), MISSING("Название отсутствует"), CONFIRM("Требуется подтверждение")
    }
}

/** Сведения о продавце из ответа Gemini (всё — как напечатано; тип — предположение) */
data class ReceiptMerchant(
    val raw: String? = null, val name: String = "", val geminiStatus: String? = null, val type: String? = null,
    val legalName: String? = null, val address: String? = null, val city: String? = null, val country: String? = null,
    val ids: Map<String, String> = emptyMap()
) {
    companion object {
        /** Признаки торговой точки: сильные — налоговый/регистрационный номер, телефон; дополнительные — касса, точка */
        val STRONG = listOf("tax_id", "reg_no", "phone")
        val EXTRA = listOf("terminal_id", "outlet_id")
        val LABEL = mapOf("tax_id" to "налоговый номер", "reg_no" to "рег. номер", "phone" to "телефон", "terminal_id" to "касса", "outlet_id" to "точка")

        fun normId(kind: String, v: String): String = when (kind) {
            "phone" -> v.filter { it.isDigit() }.takeLast(9)
            else -> v.uppercase().filter { it.isLetterOrDigit() }
        }

        fun of(resultJson: String, store: String): ReceiptMerchant = try {
            val o = JSONObject(resultJson.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim())
            val m = o.optJSONObject("merchant") ?: JSONObject()
            fun JSONObject.s(k: String) = if (!has(k) || isNull(k)) null else optString(k).trim().takeIf { it.isNotEmpty() && it != "null" }
            val ids = LinkedHashMap<String, String>()
            (STRONG + EXTRA).forEach { k -> m.s(k)?.let { v -> normId(k, v).takeIf { it.length >= 4 }?.let { ids[k] = it } } }
            ReceiptMerchant(o.s("merchant_raw"), store, o.s("merchant_status"), o.s("merchant_type") ?: m.s("business_type"),
                m.s("legal_name"), m.s("address"), m.s("city"), m.s("country"), ids)
        } catch (_: Exception) { ReceiptMerchant(name = store) }
    }

    /** Итоговый статус распознавания названия — без сопоставления со справочником */
    fun nameStatus(): MerchantName.Status = when {
        geminiStatus == "damaged" || MerchantName.damaged(raw) || MerchantName.damaged(name) -> MerchantName.Status.DAMAGED
        geminiStatus == "unreadable" -> MerchantName.Status.UNREADABLE
        name.isBlank() && (geminiStatus == "generic" || (raw != null && MerchantName.isGeneric(raw))) -> MerchantName.Status.CONFIRM
        name.isBlank() || geminiStatus == "missing" -> MerchantName.Status.MISSING
        MerchantName.isGeneric(name) -> MerchantName.Status.CONFIRM
        else -> MerchantName.Status.RECOGNIZED
    }
}

object MerchantIdentity {

    data class Candidate(val merchant: KnMerchant, val reasons: List<String>, val strong: Boolean)

    data class Resolution(val status: MerchantName.Status, val merchant: KnMerchant?, val candidates: List<Candidate>, val why: String)

    /** Признаки, сохранённые у продавца: вид → множество значений */
    fun idsOf(m: KnMerchant): Map<String, Set<String>> {
        val ids = KnowledgeRepo.facts(m.factsJson).optJSONObject("ids") ?: return emptyMap()
        return ids.keys().asSequence().associateWith { k -> ids.optJSONArray(k)?.let { a -> (0 until a.length()).map { a.optString(it) }.toSet() } ?: emptySet() }
    }

    /** Совпавшие признаки: вид → значение */
    fun matchedIds(m: KnMerchant, ids: Map<String, String>): List<String> {
        val have = idsOf(m)
        return ids.filter { (k, v) -> have[k]?.contains(v) == true }.keys.toList()
    }

    /** Противоречащие признаки (известны с обеих сторон и различаются): налоговый и регистрационный номера */
    fun conflictingIds(m: KnMerchant, ids: Map<String, String>): List<String> {
        val have = idsOf(m)
        return listOf("tax_id", "reg_no").filter { k -> ids[k] != null && !have[k].isNullOrEmpty() && ids[k] !in have[k]!! }
    }

    /** Добавить признаки и сведения о подтверждённом написании в factsJson продавца */
    fun withIds(m: KnMerchant, ids: Map<String, String>, contextRaw: String?, receiptId: String?, at: Long): KnMerchant {
        val f = KnowledgeRepo.facts(m.factsJson)
        val o = f.optJSONObject("ids") ?: JSONObject()
        ids.forEach { (k, v) ->
            val a = o.optJSONArray(k) ?: JSONArray()
            if ((0 until a.length()).none { a.optString(it) == v }) a.put(v)
            o.put(k, a)
        }
        if (ids.isNotEmpty()) f.put("ids", o)
        if (contextRaw != null) {
            val c = f.optJSONObject("contextAliases") ?: JSONObject()
            c.put(MerchantName.rawKey(contextRaw), JSONObject().put("raw", contextRaw).put("src", "user").put("at", at)
                .put("receipt", receiptId ?: "").put("ids", JSONArray(ids.keys.toList())))
            f.put("contextAliases", c)
        }
        return if (ids.isEmpty() && contextRaw == null) m else m.copy(factsJson = f.toString(), updatedAt = at)
    }

    /** Объединить "ids" и "contextAliases" двух версий фактов (резервная копия, слияние) — в target */
    fun unionIdFacts(target: JSONObject, other: JSONObject) {
        val oi = other.optJSONObject("ids")
        if (oi != null) {
            val ti = target.optJSONObject("ids") ?: JSONObject()
            oi.keys().forEach { k ->
                val ta = ti.optJSONArray(k) ?: JSONArray(); val oa = oi.optJSONArray(k) ?: JSONArray()
                for (i in 0 until oa.length()) { val v = oa.optString(i); if ((0 until ta.length()).none { ta.optString(it) == v }) ta.put(v) }
                ti.put(k, ta)
            }
            target.put("ids", ti)
        }
        val oc = other.optJSONObject("contextAliases")
        if (oc != null) {
            val tc = target.optJSONObject("contextAliases") ?: JSONObject()
            oc.keys().forEach { k -> if (!tc.has(k)) tc.put(k, oc.get(k)) }
            target.put("contextAliases", tc)
        }
    }

    /**
     * Запомнить написание raw для продавца m (только по согласию владельца; raw = null — не запоминать) и добавить признаки точки.
     * Уникальное написание — обычный псевдоним; повреждённое или короткое — только вместе с признаками (source = context).
     * Общие слова не запоминаются. Возвращает обновлённый профиль и число добавленных написаний.
     */
    suspend fun rememberSpelling(db: AppDb, m: KnMerchant, raw0: String?, ids: Map<String, String>, receiptId: String?): Pair<KnMerchant, Int> {
        val kn = db.kn(); val repo = Knowledge.repo(db); val now = System.currentTimeMillis()
        var added = 0
        val raw = raw0?.trim()?.takeIf { it.isNotEmpty() && !MerchantName.isGeneric(it) && !Merchants.same(it, m.name) }
        var ctxRaw: String? = null
        if (raw != null) {
            if (MerchantName.distinctive(raw)) {
                val rn = Merchants.norm(raw)
                if (kn.merchantAliases(rn).none { it.merchantId == m.id }) { repo.addMerchantAlias(KnMerchantAlias(rn, m.id, raw, KnStatus.USER, now, now), "user"); added++ }
            } else {
                val key = MerchantName.rawKey(raw)
                if (kn.merchantAliases(key).none { it.merchantId == m.id }) { repo.addMerchantAlias(KnMerchantAlias(key, m.id, raw, MerchantName.CONTEXT, now, now), "user"); added++ }
                ctxRaw = raw
            }
        }
        val upd = withIds(m, ids, ctxRaw, receiptId, now)
        if (upd !== m) repo.saveMerchant(m, upd, "user")
        return upd to added
    }

    /**
     * MERCHANT-011, 012: основное название и тип, подтверждённые владельцем. Прежнее название остаётся написанием продавца —
     * чеки с ним продолжают узнаваться. Исходные строки чеков не меняются.
     */
    suspend fun updateProfile(db: AppDb, m: KnMerchant, name: String, type: String?): KnMerchant {
        val kn = db.kn(); val repo = Knowledge.repo(db); val now = System.currentTimeMillis()
        val nn = name.trim().ifEmpty { m.name }
        val f = KnowledgeRepo.facts(m.factsJson)
        if (type != m.businessType) f.put("businessType", JSONObject().put("status", KnStatus.USER).put("src", "user").put("at", now))
        if (nn != m.name) f.put("name", JSONObject().put("status", KnStatus.USER).put("src", "user").put("at", now))
        val upd = m.copy(name = nn, norm = Merchants.norm(nn).ifEmpty { m.norm }, businessType = type, status = KnStatus.USER, factsJson = f.toString(), updatedAt = now)
        repo.saveMerchant(m, upd, "user")
        listOf(m.name, nn).forEach { n ->
            val k = Merchants.norm(n)
            if (k.isNotEmpty() && kn.merchantAliases(k).none { it.merchantId == m.id }) repo.addMerchantAlias(KnMerchantAlias(k, m.id, n, KnStatus.USER, now, now), "user")
        }
        return upd
    }

    /** Похожие профили (вероятно, одна организация под разными написаниями) — для объединения по подтверждению */
    suspend fun similarProfiles(db: AppDb, m: KnMerchant): List<KnMerchant> = db.kn().merchantsAll().filter {
        !it.deleted && it.id != m.id && (MerchantName.closeness(it.name, m.name) >= 0.6 || (MerchantName.core(it.name).isNotEmpty() && MerchantName.core(it.name) == MerchantName.core(m.name)))
    }

    /**
     * Объединить профиль from в into — только по подтверждению владельца. Написания, признаки, товары продавца и правила
     * переходят к into; from помечается удалённым со ссылкой parentId = into (видно в журнале, отменяется в Knowledge Center).
     * Чеки, операции и исходные строки не меняются.
     */
    suspend fun merge(db: AppDb, from: KnMerchant, into: KnMerchant): KnMerchant {
        val kn = db.kn(); val repo = Knowledge.repo(db); val now = System.currentTimeMillis()
        kn.merchantAliasesAll().filter { !it.deleted && it.merchantId == from.id }.forEach { a ->
            if (kn.merchantAliases(a.norm).none { it.merchantId == into.id }) repo.addMerchantAlias(a.copy(merchantId = into.id, updatedAt = now), "user")
            kn.upsertMerchantAlias(a.copy(deleted = true, updatedAt = now))
        }
        Merchants.norm(from.name).takeIf { it.isNotEmpty() }?.let { k ->
            if (kn.merchantAliases(k).none { it.merchantId == into.id }) repo.addMerchantAlias(KnMerchantAlias(k, into.id, from.name, KnStatus.USER, now, now), "user")
        }
        kn.productAliasesAll().filter { !it.deleted && it.merchantId == from.id }.forEach { a ->
            repo.addProductAlias(a.copy(merchantId = into.id, updatedAt = now), "user")
            kn.upsertProductAlias(a.copy(deleted = true, updatedAt = now))
        }
        kn.rulesAll().filter { !it.deleted && it.merchantId == from.id }.forEach { r -> repo.saveRule(r, r.copy(merchantId = into.id, updatedAt = now), "user") }
        val f = KnowledgeRepo.facts(into.factsJson); unionIdFacts(f, KnowledgeRepo.facts(from.factsJson))
        val upd = into.copy(factsJson = f.toString(), businessType = into.businessType ?: from.businessType, updatedAt = now)
        repo.saveMerchant(into, upd, "user", "merge")
        repo.saveMerchant(from, from.copy(deleted = true, parentId = into.id, updatedAt = now), "user", "merge")
        return upd
    }

    /** Профиль для выбранного владельцем названия: найденный или новый (MERCHANT-008 — после подтверждения) */
    suspend fun ensure(db: AppDb, name: String, type: String? = null): KnMerchant? {
        if (Merchants.norm(name).isEmpty() || MerchantName.isGeneric(name) || MerchantName.damaged(name)) return null
        return when (val f = MerchantMatcher.find(db.kn(), MerchantMatcher.Query(name))) {
            is MerchantMatcher.Match.Known -> f.merchant
            is MerchantMatcher.Match.Ambiguous -> null
            is MerchantMatcher.Match.New -> MerchantDirectory.create(db, name, type)
        }
    }

    /**
     * Кто продавец этого чека. Автоматически — только по читаемому названию (как раньше) или по написанию,
     * которое владелец подтвердил, вместе с совпавшим признаком точки. Остальное — кандидаты для выбора.
     * Оформление чека, валюта и похожий ассортимент продавцов не объединяют.
     */
    suspend fun resolve(db: AppDb, rm: ReceiptMerchant, itemRaws: List<String>): Resolution {
        val kn = db.kn()
        val live = kn.merchantsAll().filter { !it.deleted }
        val byId = live.associateBy { it.id }
        val ns = rm.nameStatus()
        val cand = LinkedHashMap<String, Pair<MutableList<String>, Boolean>>()
        fun add(m: KnMerchant, reason: String, strong: Boolean) {
            val (l, s) = cand.getOrPut(m.id) { ArrayList<String>() to false }
            if (reason !in l) l += reason
            cand[m.id] = l to (s || strong)
        }
        // 1. читаемое название — как в 1.7
        if (ns == MerchantName.Status.RECOGNIZED) {
            when (val f = MerchantMatcher.find(kn, MerchantMatcher.Query(rm.name, rm.country, rm.city, rm.address, rm.legalName))) {
                is MerchantMatcher.Match.Known -> if (conflictingIds(f.merchant, rm.ids).isEmpty())
                    return Resolution(MerchantName.Status.KNOWN, f.merchant, emptyList(), "Название совпало с известным продавцом")
                    else add(f.merchant, "то же название, но другой налоговый номер", false)
                is MerchantMatcher.Match.Ambiguous -> f.candidates.forEach { add(it, "то же название", false) }
                is MerchantMatcher.Match.New -> f.sameName.forEach { add(it, "то же название в другом месте", false) }
            }
            // похожее название — частая ошибка распознавания («Роум Ворид» вместо «Роин Ворлд»): только предложение
            live.forEach { m -> if (MerchantName.closeness(rm.name, m.name) >= 0.6) add(m, "похожее название", false) }
        }
        // 2. написание, которое владелец уже относил к продавцу
        rm.raw?.takeIf { it.isNotBlank() }?.let { raw ->
            val keys = listOfNotNull(MerchantName.rawKey(raw), Merchants.norm(raw).takeIf { MerchantName.distinctive(raw) })
            keys.flatMap { kn.merchantAliases(it) }.forEach { a ->
                val m = byId[a.merchantId] ?: return@forEach
                if (a.source == MerchantName.CONTEXT) {
                    val hit = matchedIds(m, rm.ids)
                    if (hit.isNotEmpty() && conflictingIds(m, rm.ids).isEmpty())
                        return Resolution(MerchantName.Status.KNOWN, m, emptyList(),
                            "Это написание вы подтвердили для «${m.name}»; совпал ${hit.joinToString(", ") { ReceiptMerchant.LABEL[it] ?: it }}")
                    add(m, "это написание вы раньше относили к нему", false)
                } else if (ns != MerchantName.Status.RECOGNIZED && conflictingIds(m, rm.ids).isEmpty()) {
                    return Resolution(MerchantName.Status.KNOWN, m, emptyList(), "Это написание вы подтвердили для «${m.name}»")
                }
            }
        }
        // 3. признаки точки
        if (rm.ids.isNotEmpty()) live.forEach { m ->
            val hit = matchedIds(m, rm.ids)
            if (hit.isNotEmpty() && conflictingIds(m, rm.ids).isEmpty()) {
                val strong = hit.any { it in ReceiptMerchant.STRONG }
                add(m, "совпал ${hit.joinToString(", ") { ReceiptMerchant.LABEL[it] ?: it }}", strong)
            }
        }
        // адрес — если напечатан и совпал целиком
        rm.address?.let { addr -> live.filter { it.address != null && KnText.norm(it.address) == KnText.norm(addr) }.forEach { add(it, "совпал адрес", true) } }
        // 4. позиции, которые уже покупались у продавца (только подсказка): написание → товар → продавцы этого товара
        val merchantsOfProduct = HashMap<String, MutableSet<String>>()
        kn.productAliasesAll().filter { !it.deleted && it.merchantId.isNotEmpty() }.forEach { merchantsOfProduct.getOrPut(it.productId) { HashSet() } += it.merchantId }
        val counts = HashMap<String, Int>()
        itemRaws.map { KnText.norm(it) }.filter { it.isNotEmpty() }.distinct().forEach { n ->
            kn.productAliases(n).flatMap { a -> (merchantsOfProduct[a.productId] ?: emptySet<String>()) + listOfNotNull(a.merchantId.takeIf { it.isNotEmpty() }) }
                .distinct().forEach { counts[it] = (counts[it] ?: 0) + 1 }
        }
        counts.filter { it.value >= 2 }.forEach { (id, c) -> byId[id]?.let { add(it, "$c ${if (c in 2..4) "позиции" else "позиций"} уже покупались здесь", false) } }

        val list = cand.mapNotNull { (id, v) -> byId[id]?.let { Candidate(it, v.first, v.second) } }
            .sortedWith(compareByDescending<Candidate> { it.strong }.thenByDescending { it.reasons.size })
        val status = when {
            ns == MerchantName.Status.RECOGNIZED && list.isEmpty() -> MerchantName.Status.RECOGNIZED
            ns == MerchantName.Status.RECOGNIZED -> MerchantName.Status.AMBIGUOUS
            else -> ns
        }
        return Resolution(status, null, list, when {
            list.isEmpty() && ns == MerchantName.Status.RECOGNIZED -> "Новый продавец — профиль создастся после сохранения"
            list.isEmpty() -> "Похожих продавцов нет — выберите из справочника или введите название"
            else -> "Возможный продавец — подтвердите или выберите другого"
        })
    }
}

/*
 * Справочник продавцов для MerchantPicker: профили базы знаний с написаниями, магазины из сохранённых чеков
 * и продавцы из уведомлений банка. Поиск — по названию, написаниям, части слова, без учёта регистра,
 * русскому и английскому написанию и типу. Не зависит от категории.
 */
object MerchantDirectory {
    enum class Source { KNOWN, HISTORY, BANK }

    data class Entry(
        val key: String, val name: String, val merchantId: String?, val type: String?, val city: String?,
        val source: Source, val count: Int, val lastUsed: Long, val aliases: List<String>
    ) {
        val typeLabel get() = MerchantTypes.label(type)
    }

    suspend fun load(db: AppDb): List<Entry> {
        val kn = db.kn()
        val merchants = kn.merchantsAll().filter { !it.deleted }
        val aliases = kn.merchantAliasesAll().filter { !it.deleted && it.source != MerchantName.CONTEXT && !it.norm.startsWith("raw:") }
        val receipts = db.dao().receiptsOnce().filter { !it.deleted && it.store.isNotBlank() && it.status != ReceiptStatus.REJECTED }
        val rules = try { db.dao().merchantRulesOnce() } catch (_: Exception) { emptyList() }
        return build(merchants, aliases, receipts.map { Triple(it.store, it.date, it.status == ReceiptStatus.CONFIRMED) }, rules.map { it.merchant })
    }

    /** stores: (название, дата, сохранён) */
    fun build(merchants: List<KnMerchant>, aliases: List<KnMerchantAlias>, stores: List<Triple<String, Long, Boolean>>, bank: List<String>): List<Entry> {
        val byNorm = HashMap<String, String>()                 // нормализованное написание → id продавца
        merchants.forEach { byNorm[it.norm] = it.id }
        aliases.forEach { byNorm.putIfAbsent(it.norm, it.merchantId) }
        val counts = HashMap<String, Int>(); val last = HashMap<String, Long>(); val histName = HashMap<String, String>()
        stores.forEach { (s, d, _) ->
            val n = Merchants.norm(s); if (n.isEmpty() || MerchantName.isGeneric(s)) return@forEach
            val key = byNorm[n] ?: "h:$n"
            counts[key] = (counts[key] ?: 0) + 1
            if (d >= (last[key] ?: 0)) { last[key] = d; if (key.startsWith("h:")) histName[key] = Merchants.display(s) }
        }
        val out = ArrayList<Entry>()
        merchants.forEach { m ->
            out += Entry(m.id, m.name, m.id, m.businessType, m.city, Source.KNOWN, counts[m.id] ?: 0, maxOf(last[m.id] ?: 0, m.updatedAt),
                aliases.filter { it.merchantId == m.id }.map { it.alias }.filter { !Merchants.same(it, m.name) }.distinct())
        }
        histName.forEach { (k, name) -> out += Entry(k, name, null, null, null, Source.HISTORY, counts[k] ?: 0, last[k] ?: 0, emptyList()) }
        val have = out.map { Merchants.norm(it.name) }.toHashSet() + byNorm.keys
        bank.map { it.trim() }.filter { it.isNotEmpty() && !MerchantName.isGeneric(it) }.distinctBy { Merchants.norm(it) }.forEach { b ->
            val n = Merchants.norm(b); if (n.isEmpty() || n in have) return@forEach
            out += Entry("b:$n", b.split(' ').joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }, null, null, null, Source.BANK, 0, 0, emptyList())
        }
        return out
    }

    fun recent(entries: List<Entry>, n: Int = 5) = entries.filter { it.lastUsed > 0 && it.source != Source.BANK }.sortedByDescending { it.lastUsed }.take(n)

    // русское ↔ английское написание: «Ровен Ворлд» ≈ «Rowen World»
    private val TR = mapOf('а' to "a", 'б' to "b", 'в' to "v", 'г' to "g", 'д' to "d", 'е' to "e", 'ё' to "e", 'ж' to "zh", 'з' to "z", 'и' to "i",
        'й' to "i", 'к' to "k", 'л' to "l", 'м' to "m", 'н' to "n", 'о' to "o", 'п' to "p", 'р' to "r", 'с' to "s", 'т' to "t", 'у' to "u", 'ф' to "f",
        'х' to "h", 'ц' to "ts", 'ч' to "ch", 'ш' to "sh", 'щ' to "sch", 'ъ' to "", 'ы' to "i", 'ь' to "", 'э' to "e", 'ю' to "yu", 'я' to "ya",
        'қ' to "k", 'ғ' to "g", 'ү' to "u", 'ұ' to "u", 'ә' to "a", 'ө' to "o", 'һ' to "h", 'і' to "i", 'ң' to "n")

    fun skeleton(s: String): String {
        val t = s.lowercase().map { TR[it] ?: it.toString() }.joinToString("")
        var r = t.replace("ph", "f").replace("ck", "k").replace("qu", "kv").replace("x", "ks").replace("w", "v").replace("y", "i")
            .replace("j", "i").replace("c", "k").replace("q", "k").replace("h", "").replace("ou", "u").replace("ee", "i").replace("oo", "u")
        r = r.filter { it.isLetterOrDigit() }
        return r.fold(StringBuilder()) { b, c -> if (b.isEmpty() || b.last() != c) b.append(c) else b }.toString()
    }

    /** Поиск: точное начало > вхождение > написание > русское/английское > тип; без запросов в сеть */
    fun search(entries: List<Entry>, q: String): List<Entry> {
        val qn = Merchants.norm(q).ifEmpty { q.lowercase().trim() }
        if (qn.isEmpty()) return entries.sortedByDescending { it.lastUsed }
        val qs = skeleton(q)
        fun score(e: Entry): Int {
            val n = Merchants.norm(e.name)
            return when {
                n.startsWith(qn) || n.split(' ').any { it.startsWith(qn) } -> 5
                n.contains(qn) -> 4
                e.aliases.any { Merchants.norm(it).contains(qn) } -> 3
                qs.length >= 3 && (skeleton(e.name).contains(qs) || e.aliases.any { skeleton(it).contains(qs) }) -> 2
                MerchantTypes.matches(e.type, qn) -> 1
                else -> 0
            }
        }
        return entries.map { it to score(it) }.filter { it.second > 0 }
            .sortedWith(compareByDescending<Pair<Entry, Int>> { it.second }.thenByDescending { it.first.source == Source.KNOWN }.thenByDescending { it.first.lastUsed })
            .map { it.first }
    }

    /** Возможные дубликаты перед созданием нового продавца */
    fun similar(entries: List<Entry>, name: String): List<Entry> {
        val n = Merchants.norm(name); val s = skeleton(name)
        if (n.isEmpty()) return emptyList()
        return entries.filter { e ->
            val en = Merchants.norm(e.name)
            en == n || (s.length >= 4 && skeleton(e.name) == s) || KnText.similarity(e.name, name) >= 0.6 ||
                (n.length >= 4 && (en.contains(n) || n.contains(en) && en.length >= 4)) || e.aliases.any { Merchants.norm(it) == n }
        }
    }

    /** Новый продавец — только по подтверждению владельца: профиль и написание в существующих таблицах */
    suspend fun create(db: AppDb, name: String, type: String? = null): KnMerchant {
        val kn = db.kn(); val repo = Knowledge.repo(db); val now = System.currentTimeMillis()
        val m = KnMerchant(MerchantMatcher.newId(kn, name), Merchants.display(name), Merchants.norm(name), businessType = type, status = KnStatus.USER,
            sourcesJson = KnowledgeRepo.addSource("[]", "user", null, now), firstSeen = now, updatedAt = now)
        repo.saveMerchant(null, m, "user")
        repo.addMerchantAlias(KnMerchantAlias(m.norm, m.id, name.trim(), KnStatus.USER, now, now), "user")
        return m
    }
}

/**
 * Типы организаций (MERCHANT-012, UI-017): подпись, значок и контекст покупки для классификации (SC-001).
 * Тип — не название продавца и не финансовая категория.
 */
object MerchantTypes {
    enum class Ctx(val label: String) {
        FOOD_SERVICE("общепит"), GROCERY("продуктовый магазин"), PHARMACY("аптека"), COSMETICS("косметика"),
        CLOTHING("одежда"), ELECTRONICS("электроника"), OTHER("магазин"), UNKNOWN("неизвестно")
    }

    data class Type(val code: String, val label: String, val icon: String, val ctx: Ctx, val keys: List<String>, val syn: List<String>)

    /** Порядок важен: более узкие ключи раньше общих («fast_food» раньше «food», «cosmetics_retail» раньше «retail») */
    val ALL = listOf(
        Type("canteen", "Столовая", "restaurant", Ctx.FOOD_SERVICE, listOf("canteen", "cafeteria", "dining"), listOf("столовая", "общепит")),
        Type("cafe", "Кафе", "restaurant", Ctx.FOOD_SERVICE, listOf("cafe", "café"), listOf("кафе", "общепит")),
        Type("coffee", "Кофейня", "cafe", Ctx.FOOD_SERVICE, listOf("coffee"), listOf("кофейня", "кофе")),
        Type("fast_food", "Фастфуд", "restaurant", Ctx.FOOD_SERVICE, listOf("fast_food", "fastfood", "fast food", "bakery"), listOf("фастфуд", "общепит")),
        Type("restaurant", "Ресторан", "restaurant", Ctx.FOOD_SERVICE, listOf("restaurant", "food_service", "bar", "food"), listOf("ресторан", "общепит")),
        Type("supermarket", "Супермаркет", "cart", Ctx.GROCERY, listOf("supermarket", "hypermarket"), listOf("супермаркет", "продукты")),
        Type("grocery", "Продуктовый магазин", "cart", Ctx.GROCERY, listOf("grocery", "convenience", "minimarket", "market"), listOf("продукты", "продуктовый")),
        Type("pharmacy", "Аптека", "health", Ctx.PHARMACY, listOf("pharmacy", "drugstore", "clinic", "medical", "health"), listOf("аптека")),
        Type("cosmetics_retail", "Магазин косметики", "beauty", Ctx.COSMETICS, listOf("cosmetic", "beauty"), listOf("косметика")),
        Type("clothing", "Магазин одежды", "clothes", Ctx.CLOTHING, listOf("clothing", "textile", "fashion", "apparel", "shoes"), listOf("одежда", "ткани")),
        Type("electronics", "Электроника", "electronics", Ctx.ELECTRONICS, listOf("electronic", "mobile", "computer"), listOf("электроника")),
        Type("online", "Интернет-магазин", "package", Ctx.OTHER, listOf("online", "marketplace", "ecommerce", "delivery"), listOf("интернет", "доставка")),
        Type("fuel", "АЗС", "fuel", Ctx.OTHER, listOf("fuel", "gas_station", "petrol"), listOf("заправка", "азс")),
        Type("retail", "Магазин", "store", Ctx.OTHER, listOf("retail", "store", "shop", "household", "hardware"), listOf("магазин")))

    fun find(type: String?): Type? {
        val t = type?.lowercase()?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return ALL.firstOrNull { it.code == t } ?: ALL.firstOrNull { ty -> ty.keys.any { t.contains(it) } }
    }

    fun label(type: String?): String? = find(type)?.label ?: type?.replace('_', ' ')
    /** Неизвестный тип — универсальный значок магазина */
    fun icon(type: String?): String = find(type)?.icon ?: "store"
    fun ctx(type: String?): Ctx = find(type)?.ctx ?: Ctx.UNKNOWN
    fun matches(type: String?, q: String): Boolean {
        val f = find(type) ?: return false
        return q.length >= 3 && (f.label.lowercase().contains(q) || f.code.contains(q) || f.syn.any { it.startsWith(q) || q.startsWith(it) })
    }

    /** Тип по названию — только для показа и контекста, не сохраняется как факт */
    fun guessFromName(name: String): String? {
        val n = name.lowercase()
        return when {
            listOf("столов", "canteen", "cafeteria").any { n.contains(it) } -> "canteen"
            listOf("кофейн", "coffee").any { n.contains(it) } -> "coffee"
            listOf("кафе", "cafe", "café").any { n.contains(it) } -> "cafe"
            listOf("ресторан", "restaurant", "бистро", "bistro").any { n.contains(it) } -> "restaurant"
            listOf("kfc", "mcdonald", "burger", "pizza", "пицц", "шаурм").any { n.contains(it) } -> "fast_food"
            listOf("аптек", "pharmacy").any { n.contains(it) } -> "pharmacy"
            listOf("супермаркет", "supermarket", "hypermarket").any { n.contains(it) } -> "supermarket"
            else -> null
        }
    }
}
