package com.kurmashev.moneta.knowledge

import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

/*
 * Резервная копия базы знаний zeni-knowledge.json и манифест zeni-manifest.json (ZENI-INTELLIGENCE.md §9, §14.9).
 * Один «поколение» копии (generation) — финансовая копия, копия знаний и манифест с контрольными суммами SHA-256.
 * Порядок загрузки: финансы → знания → манифест (последним): незаконченная загрузка видна по манифесту.
 * Восстановление проверяет целостность (сумма), совместимость версий, ссылки (товар, продавец, группа, категория)
 * и ничего не придумывает: битые связи снимаются или запись пропускается — с отчётом.
 * Подтверждённое владельцем не перезаписывается более поздним предположением — по статусам полей, не по updatedAt.
 */
object KnowledgeBackup {
    const val VERSION = 1
    const val SCHEMA = 10
    const val LOG_LIMIT = 2000

    fun sha256(s: String): String = MessageDigest.getInstance("SHA-256").digest(s.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }

    suspend fun toJson(kn: KnowledgeDao, generation: String, now: Long = System.currentTimeMillis()): String {
        val o = JSONObject().put("app", "ZENI").put("kind", "knowledge").put("version", VERSION).put("schema", SCHEMA)
            .put("generation", generation).put("created", now)
        o.put("merchants", JSONArray(kn.merchantsAll().map { KnJson.merchant(it) }))
        o.put("merchantAliases", JSONArray(kn.merchantAliasesAll().map { KnJson.merchantAlias(it) }))
        o.put("products", JSONArray(kn.productsAll().map { KnJson.product(it) }))
        o.put("productAliases", JSONArray(kn.productAliasesAll().map { KnJson.productAlias(it) }))
        o.put("taxa", JSONArray(kn.taxaAll().map { KnJson.taxon(it) }))
        o.put("rules", JSONArray(kn.rulesAll().map { KnJson.rule(it) }))
        o.put("log", JSONArray(kn.logRecent(LOG_LIMIT).map { KnJson.log(it) }))
        return o.toString()
    }

    // ---------------- манифест ----------------

    data class Entry(val name: String, val kind: String, val version: Int, val sha256: String, val size: Int)
    data class Manifest(val generation: String, val created: Long, val files: List<Entry>)

    fun manifest(generation: String, files: List<Entry>, now: Long = System.currentTimeMillis()): String =
        JSONObject().put("app", "ZENI").put("kind", "manifest").put("version", 1).put("generation", generation).put("created", now)
            .put("files", JSONArray(files.map { JSONObject().put("name", it.name).put("kind", it.kind).put("version", it.version).put("sha256", it.sha256).put("size", it.size) }))
            .toString()

    fun entry(name: String, kind: String, version: Int, text: String) = Entry(name, kind, version, sha256(text), text.toByteArray(Charsets.UTF_8).size)

    fun parseManifest(s: String?): Manifest? = if (s == null) null else try {
        val o = JSONObject(s)
        if (o.optString("kind") != "manifest") null
        else Manifest(o.getString("generation"), o.optLong("created"), (0 until o.getJSONArray("files").length()).map { o.getJSONArray("files").getJSONObject(it) }.map {
            Entry(it.getString("name"), it.getString("kind"), it.optInt("version"), it.getString("sha256"), it.optInt("size"))
        })
    } catch (_: Exception) { null }

    /** Итог проверки набора копий перед восстановлением */
    data class Check(val financeOk: Boolean, val knowledgeOk: Boolean, val consistent: Boolean, val problems: List<String>)

    /**
     * Проверка: финансовая копия обязательна (без неё — стоп), копия знаний — по возможности.
     * consistent — все файлы одного поколения и суммы совпали с манифестом.
     * Частичная загрузка (манифест от прошлой загрузки, файл новее) — не ошибка целостности: файл годен, если это
     * разбираемый JSON своего поколения; восстановление идёт по нему, но с пометкой о несогласованности.
     */
    fun check(manifestText: String?, financeText: String?, knowledgeText: String?, maxFinanceVersion: Int, financeName: String, knowledgeName: String): Check {
        val problems = ArrayList<String>()
        val m = parseManifest(manifestText)
        if (manifestText != null && m == null) problems += "манифест повреждён — проверка по содержимому файлов"
        if (manifestText == null) problems += "манифеста нет (копия до 1.7) — восстанавливаются только финансы, если знаний нет"
        fun json(t: String?) = try { if (t == null) null else JSONObject(t) } catch (_: Exception) { null }
        val fin = json(financeText)
        val know = json(knowledgeText)
        var financeOk = fin != null
        if (fin == null) problems += if (financeText == null) "финансовая копия не загружена" else "финансовая копия повреждена (не JSON)"
        if (fin != null && fin.optInt("version", 1) > maxFinanceVersion) { financeOk = false; problems += "финансовая копия новее приложения (v${fin.optInt("version")}) — обновите ZENI" }
        var knowledgeOk = know != null && know.optString("kind") == "knowledge"
        if (knowledgeText != null && !knowledgeOk) problems += "копия знаний повреждена — не восстанавливается"
        if (know != null && know.optInt("version", 1) > VERSION) { knowledgeOk = false; problems += "копия знаний новее приложения — не восстанавливается" }
        var consistent = m != null
        if (m != null) {
            fun verify(name: String, text: String?, kind: String): Boolean? {
                val e = m.files.firstOrNull { it.name == name } ?: m.files.firstOrNull { it.kind == kind } ?: return null
                return text != null && sha256(text) == e.sha256
            }
            val fv = verify(financeName, financeText, "finance")
            val kv = verify(knowledgeName, knowledgeText, "knowledge")
            val finGen = fin?.optString("generation").orEmpty()
            val kGen = know?.optString("generation").orEmpty()
            if (fv == false) {
                consistent = false
                if (finGen.isNotEmpty() && finGen == m.generation) { financeOk = false; problems += "финансовая копия повреждена: контрольная сумма не совпала" }
                else problems += "финансовая копия загружена позже манифеста (незавершённая загрузка) — используется как есть"
            }
            if (kv == false) {
                consistent = false
                if (kGen.isNotEmpty() && kGen == m.generation) { knowledgeOk = false; problems += "копия знаний повреждена: контрольная сумма не совпала" }
                else problems += "копия знаний от другой загрузки — восстанавливается с проверкой связей"
            }
            if (kv == null && knowledgeText == null) { consistent = false; problems += "копия знаний не загружена — восстанавливаются только финансы" }
            if (finGen.isNotEmpty() && kGen.isNotEmpty() && finGen != kGen) { consistent = false; problems += "финансы и знания из разных загрузок" }
        }
        return Check(financeOk, knowledgeOk, consistent, problems)
    }

    // ---------------- восстановление ----------------

    data class Report(var added: Int = 0, var updated: Int = 0, var kept: Int = 0, var skipped: Int = 0, val problems: MutableList<String> = ArrayList())

    private fun <T> arr(o: JSONObject, k: String, f: (JSONObject) -> T): List<T> {
        val a = o.optJSONArray(k) ?: return emptyList()
        return (0 until a.length()).mapNotNull { try { f(a.getJSONObject(it)) } catch (_: Exception) { null } }
    }

    private fun factStatus(factsJson: String, field: String, value: Any?, recordStatus: String): String? =
        KnowledgeRepo.facts(factsJson).optJSONObject(field)?.optString("status")?.ifEmpty { null } ?: if (value != null) recordStatus else null

    /** Слияние двух версий товара: новее по времени, но поля, подтверждённые владельцем в другой версии, сохраняются */
    fun mergeProduct(local: KnProduct, remote: KnProduct): KnProduct {
        val newer = if (remote.updatedAt > local.updatedAt) remote else local
        val older = if (newer === remote) local else remote
        var out = newer
        val f = KnowledgeRepo.facts(newer.factsJson); val of = KnowledgeRepo.facts(older.factsJson)
        for (field in KnowledgeRepo.PRODUCT_FIELDS) {
            val ov = KnowledgeRepo.pGet(older, field); val nv = KnowledgeRepo.pGet(newer, field)
            if (ov == null || ov == nv) continue
            if (factStatus(older.factsJson, field, ov, older.status) == KnStatus.USER && factStatus(newer.factsJson, field, nv, newer.status) != KnStatus.USER) {
                out = KnowledgeRepo.pSet(out, field, ov); of.optJSONObject(field)?.let { f.put(field, it) }
            }
        }
        // 1.7.1: признаки торговой точки и подтверждённые написания — объединяются, а не теряются
        MerchantIdentity.unionIdFacts(f, of)
        val status = if (older.status == KnStatus.USER && newer.status != KnStatus.USER) KnStatus.USER else newer.status
        return out.copy(factsJson = f.toString(), status = status)
    }

    fun mergeMerchant(local: KnMerchant, remote: KnMerchant): KnMerchant {
        val newer = if (remote.updatedAt > local.updatedAt) remote else local
        val older = if (newer === remote) local else remote
        var out = newer
        val f = KnowledgeRepo.facts(newer.factsJson); val of = KnowledgeRepo.facts(older.factsJson)
        for (field in KnowledgeRepo.MERCHANT_FIELDS) {
            val ov = KnowledgeRepo.mGet(older, field); val nv = KnowledgeRepo.mGet(newer, field)
            if (ov == null || ov == nv) continue
            if (factStatus(older.factsJson, field, ov, older.status) == KnStatus.USER && factStatus(newer.factsJson, field, nv, newer.status) != KnStatus.USER) {
                out = KnowledgeRepo.mSet(out, field, ov); of.optJSONObject(field)?.let { f.put(field, it) }
            }
        }
        // 1.7.1: признаки торговой точки и подтверждённые написания — объединяются, а не теряются
        MerchantIdentity.unionIdFacts(f, of)
        val status = if (older.status == KnStatus.USER && newer.status != KnStatus.USER) KnStatus.USER else newer.status
        return out.copy(factsJson = f.toString(), status = status, firstSeen = minOf(local.firstSeen.takeIf { it > 0 } ?: Long.MAX_VALUE, remote.firstSeen.takeIf { it > 0 } ?: Long.MAX_VALUE).let { if (it == Long.MAX_VALUE) 0 else it })
    }

    /**
     * Восстановить знания слиянием. categoryExists — по финансовой базе (после её восстановления).
     * Ничего не удаляется; ссылки проверяются; правило без категории (или без своего товара/продавца/группы)
     * восстанавливается выключенным — категория не подставляется, владелец свяжет вручную.
     */
    suspend fun restore(kn: KnowledgeDao, text: String, categoryExists: (String) -> Boolean): Report {
        val o = JSONObject(text)
        val rep = Report()
        // группы: сначала все узлы, затем проверка дерева (обрыв ссылок и циклы)
        val localTaxa = kn.taxaAll().associateBy { it.id }.toMutableMap()
        for (t in arr(o, "taxa") { KnJson.taxon(it) }) {
            val cur = localTaxa[t.id]
            if (cur == null) { localTaxa[t.id] = t; rep.added++ }
            else if (t.updatedAt > cur.updatedAt && !(cur.status == KnStatus.USER && t.status != KnStatus.USER && !cur.builtin)) { localTaxa[t.id] = t; rep.updated++ }
            else rep.kept++
        }
        val fixedTaxa = localTaxa.values.map { t ->
            when {
                t.parentId != null && t.parentId !in localTaxa -> { rep.problems += "группа «${t.nameRu}»: нет родительской ${t.parentId} — оставлена верхним уровнем"; t.copy(parentId = null) }
                Taxonomy.wouldCycle(t.id, t.parentId, localTaxa) -> { rep.problems += "группа «${t.nameRu}»: цикл в дереве — связь с родителем снята"; t.copy(parentId = null) }
                else -> t
            }
        }
        kn.upsertTaxa(fixedTaxa)
        val taxaIds = fixedTaxa.map { it.id }.toHashSet()

        // продавцы
        val localM = kn.merchantsAll().associateBy { it.id }
        val merchants = arr(o, "merchants") { KnJson.merchant(it) }.map { r ->
            val cur = localM[r.id]
            when {
                cur == null -> { rep.added++; r }
                cur == r -> { rep.kept++; cur }
                else -> { rep.updated++; mergeMerchant(cur, r) }
            }
        }
        kn.upsertMerchants(merchants)
        val mIds = (localM.keys + merchants.map { it.id }).toHashSet()
        kn.upsertMerchants(merchants.filter { (it.chainId != null && it.chainId !in mIds) || (it.parentId != null && it.parentId !in mIds) }.map {
            rep.problems += "продавец «${it.name}»: сеть или основной профиль не найдены — связь снята"
            it.copy(chainId = it.chainId?.takeIf { c -> c in mIds }, parentId = it.parentId?.takeIf { c -> c in mIds })
        })
        val mAliases = arr(o, "merchantAliases") { KnJson.merchantAlias(it) }
        val goodMA = mAliases.filter { it.merchantId in mIds }
        if (goodMA.size < mAliases.size) { rep.skipped += mAliases.size - goodMA.size; rep.problems += "написаний продавцов без профиля: ${mAliases.size - goodMA.size} — пропущены" }
        val localMA = kn.merchantAliasesAll().associateBy { it.norm to it.merchantId }
        kn.upsertMerchantAliases(goodMA.filter { a -> localMA[a.norm to a.merchantId]?.let { it.updatedAt < a.updatedAt } ?: true })

        // товары
        val localP = kn.productsAll().associateBy { it.id }
        val products = arr(o, "products") { KnJson.product(it) }.map { r ->
            val cur = localP[r.id]
            val merged = when {
                cur == null -> { rep.added++; r }
                cur == r -> { rep.kept++; cur }
                else -> { rep.updated++; mergeProduct(cur, r) }
            }
            if (merged.taxonId != null && merged.taxonId !in taxaIds) {
                rep.problems += "товар «${merged.rawName}»: группа ${merged.taxonId} не найдена — связь снята"
                merged.copy(taxonId = null)
            } else merged
        }
        kn.upsertProducts(products)
        val pIds = (localP.keys + products.map { it.id }).toHashSet()
        val pAliases = arr(o, "productAliases") { KnJson.productAlias(it) }
        val goodPA = pAliases.filter { it.productId in pIds && (it.merchantId.isEmpty() || it.merchantId in mIds) }
        if (goodPA.size < pAliases.size) { rep.skipped += pAliases.size - goodPA.size; rep.problems += "написаний товаров без товара или продавца: ${pAliases.size - goodPA.size} — пропущены" }
        val localPA = kn.productAliasesAll().associateBy { Triple(it.norm, it.merchantId, it.productId) }
        kn.upsertProductAliases(goodPA.filter { a -> localPA[Triple(a.norm, a.merchantId, a.productId)]?.let { it.updatedAt < a.updatedAt } ?: true })

        // правила
        val localR = kn.rulesAll().associateBy { it.id }
        val rules = arr(o, "rules") { KnJson.rule(it) }.mapNotNull { r ->
            val cur = localR[r.id]
            val pick = if (cur == null) r else if (r.updatedAt > cur.updatedAt) r else { rep.kept++; return@mapNotNull null }
            val broken = when {
                !categoryExists(pick.categoryId) -> "нет категории"
                pick.subcategoryId != null && !categoryExists(pick.subcategoryId) -> "нет подкатегории"
                pick.productId != null && pick.productId !in pIds -> "нет товара"
                pick.merchantId != null && pick.merchantId !in mIds -> "нет продавца"
                pick.taxonId != null && pick.taxonId !in taxaIds -> "нет товарной группы"
                RuleEngine.validate(pick) { true } != null -> RuleEngine.validate(pick) { true }
                else -> null
            }
            if (cur == null) rep.added++ else rep.updated++
            if (broken != null && pick.active && !pick.deleted) {
                rep.problems += "правило ${pick.id}: $broken — восстановлено выключенным, свяжите вручную"
                pick.copy(active = false, note = (pick.note + " [копия: $broken]").trim())
            } else pick
        }
        kn.upsertRules(rules)
        // журнал — без дублей по id
        kn.insertLogs(arr(o, "log") { KnJson.log(it) })
        return rep
    }
}
