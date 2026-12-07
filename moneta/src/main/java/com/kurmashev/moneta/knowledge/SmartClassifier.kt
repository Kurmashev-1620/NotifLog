package com.kurmashev.moneta.knowledge

import com.kurmashev.moneta.data.AppDb
import com.kurmashev.moneta.data.CategoryEntity
import com.kurmashev.moneta.data.OpType
import com.kurmashev.moneta.data.ReceiptStatus
import com.kurmashev.moneta.receipt.ReceiptAi
import com.kurmashev.moneta.receipt.ReceiptItem

/*
 * ZENI 1.7.x — Smart Classification (ZENI-INTELLIGENCE.md §5, §14.5, §14.8).
 * Каждая позиция чека классифицируется отдельно, после распознавания, локально и без сети:
 *   продавец → товар → подтверждённые правила → прежний выбор владельца для этого товара → категория от Gemini
 *   → предложение новой категории (после проверки на похожие) → «требуется подтверждение».
 * Ничего не записывает в финансовую базу: только подсказки для экрана проверки. «Другое» само не подставляется.
 */
object SmartClassifier {

    enum class ProductStatus(val label: String) { KNOWN("Известный товар"), NEW("Новый товар"), AMBIGUOUS("Неоднозначное совпадение") }
    enum class CategoryStatus(val label: String) { KNOWN("Известная категория"), PROPOSED("Предложена новая категория"), CONFIRM("Требуется подтверждение") }

    /** Подсказка Gemini по позиции (из исходного ответа распознавания) */
    data class Hint(
        val raw: String? = null, val brand: String? = null, val model: String? = null, val variant: String? = null,
        val massG: Double? = null, val volumeMl: Double? = null, val packCount: Int? = null, val barcode: String? = null, val article: String? = null,
        val basis: String? = null, val productType: String? = null, val taxonId: String? = null, val categoryId: String? = null,
        val newCategory: Proposal? = null, val explanation: String? = null
    )

    data class Proposal(val name: String, val parentId: String? = null, val icon: String? = null, val reason: String? = null)

    data class MerchantHint(val name: String, val country: String? = null, val city: String? = null, val address: String? = null,
                            val legalName: String? = null, val businessType: String? = null)

    data class Result(
        val productStatus: ProductStatus,
        val categoryStatus: CategoryStatus,
        val product: KnProduct? = null,
        val candidates: List<KnProduct> = emptyList(),
        /** Корневая категория расходов, которую предлагаем (существующая) */
        val category: CategoryEntity? = null,
        /** Откуда предложение: rule / history / gemini / similar / none */
        val source: String = "none",
        val why: String = "",
        val proposal: Proposal? = null,
        val rule: KnRule? = null,
        val conflict: String? = null,
        /** Подкатегория из правила (если правило её задаёт) */
        val sub: CategoryEntity? = null
    ) {
        val auto get() = categoryStatus == CategoryStatus.KNOWN && (source == "rule" || source == "history")
    }

    // ---------------- разбор подсказок из ответа Gemini ----------------

    private fun org.json.JSONObject.s(k: String): String? = if (!has(k) || isNull(k)) null else optString(k).trim().ifEmpty { null }
    private fun org.json.JSONObject.d(k: String): Double? = if (!has(k) || isNull(k)) null else optDouble(k).takeIf { !it.isNaN() && it > 0 }

    /** Подсказки по позициям — в том же порядке и с тем же отбором, что ReceiptAi.parse (пустые и нулевые отбрасываются) */
    fun hints(resultJson: String): List<Pair<ReceiptItem, Hint>> = try {
        val clean = resultJson.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        val o = org.json.JSONObject(clean)
        val items = ReceiptAi.parse(clean).items
        val arr = o.optJSONArray("items") ?: org.json.JSONArray()
        val raws = (0 until arr.length()).map { arr.getJSONObject(it) }.filter { i ->
            val sum = i.optDouble("sum", Double.NaN).let { if (it.isNaN()) i.optDouble("price", 0.0) * i.optDouble("qty", 1.0) else it }
            i.optString("name").trim().isNotEmpty() && sum > 0
        }
        items.zip(raws).map { (item, i) ->
            val a = i.optJSONObject("attrs") ?: org.json.JSONObject()
            val nc = i.optJSONObject("new_category")?.let { n -> n.s("name")?.let { Proposal(it, n.s("parent_id"), n.s("icon"), n.s("reason")) } }
            item to Hint(i.s("raw"), a.s("brand"), a.s("model"), a.s("variant"), a.d("mass_g"), a.d("volume_ml"),
                a.d("pack_count")?.toInt(), a.s("barcode"), a.s("article"), a.s("basis"), i.s("product_type"), i.s("taxon_id"),
                i.s("category_id"), nc, i.s("explanation"))
        }
    } catch (_: Exception) { emptyList() }

    fun merchantHint(resultJson: String, store: String): MerchantHint = try {
        val o = org.json.JSONObject(resultJson.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim())
        val m = o.optJSONObject("merchant")
        if (m == null) MerchantHint(store) else MerchantHint(store, m.s("country"), m.s("city"), m.s("address"), m.s("legal_name"), m.s("business_type"))
    } catch (_: Exception) { MerchantHint(store) }

    /** Подсказка для позиции экрана: по исходной строке, затем по названию и сумме */
    fun hintFor(item: ReceiptItem, hints: List<Pair<ReceiptItem, Hint>>): Hint? =
        hints.firstOrNull { item.raw != null && it.second.raw == item.raw }?.second
            ?: hints.firstOrNull { it.first.name == item.name && Math.abs(it.first.sum - item.sum) < 0.005 }?.second

    // ---------------- прежний выбор владельца ----------------

    /**
     * Какую корневую категорию владелец выбрал для этого товара в последний раз (по сохранённым чекам:
     * позиция → productId, её запись → категория). Это не правило — только предложение «Известный товар».
     */
    suspend fun lastCategory(db: AppDb, productId: String, cats: Map<String, CategoryEntity>): CategoryEntity? {
        val dao = db.dao()
        val ops = dao.operationsOnce().associateBy { it.id }
        val rs = dao.receiptsOnce().filter { it.status == ReceiptStatus.CONFIRMED }.sortedByDescending { it.date }
        for (r in rs) {
            val it = ReceiptAi.itemsFromJson(r.itemsJson).firstOrNull { i -> i.productId == productId && i.opId != null } ?: continue
            val c = ops[it.opId]?.let { cats[it.categoryId] } ?: continue
            return c.parentId?.let { cats[it] } ?: c
        }
        return null
    }

    // ---------------- классификация ----------------

    suspend fun classify(db: AppDb, store: String, items: List<ReceiptItem>, hints: List<Pair<ReceiptItem, Hint>>,
                         merchant: MerchantHint, cats: List<CategoryEntity>): List<Result> {
        val kn = db.kn()
        val live = cats.filter { !it.deleted }
        val byId = live.associateBy { it.id }
        val roots = live.filter { it.type == OpType.EXPENSE && it.parentId == null }
        val taxa = kn.taxaAll().filter { !it.deleted }.associateBy { it.id }
        val rules = kn.rulesApplicable()
        fun rootOf(id: String?): CategoryEntity? = id?.let { byId[it] }?.let { c -> c.parentId?.let { byId[it] } ?: c }?.takeIf { it.type == OpType.EXPENSE }

        val m = when (val r = MerchantMatcher.find(kn, MerchantMatcher.Query(merchant.name.ifBlank { store }, merchant.country, merchant.city, merchant.address, merchant.legalName))) {
            is MerchantMatcher.Match.Known -> r.merchant
            else -> null
        }
        return items.map { item ->
            val h = hintFor(item, hints)
            val raw = item.raw ?: h?.raw
            val q = ProductMatcher.Query(raw ?: item.name, m?.id, h?.barcode, h?.article, h?.brand, h?.model, h?.variant,
                KnText.measures(raw ?: item.name).let { ms -> KnText.Measures(ms.massG ?: h?.massG, ms.volumeMl ?: h?.volumeMl, ms.packCount ?: h?.packCount) })
            // позиция уже связана с товаром (владелец подтвердил) — берём его
            val match = item.productId?.let { id -> kn.product(id)?.takeIf { !it.deleted }?.let { ProductMatcher.Match.Known(it, "связь подтверждена") } }
                ?: ProductMatcher.find(kn, q)
            val product = (match as? ProductMatcher.Match.Known)?.product
            val pStatus = when (match) {
                is ProductMatcher.Match.Known -> ProductStatus.KNOWN
                is ProductMatcher.Match.Ambiguous -> ProductStatus.AMBIGUOUS
                else -> ProductStatus.NEW
            }
            val candidates = (match as? ProductMatcher.Match.Ambiguous)?.candidates ?: emptyList()
            val subject = RuleEngine.Subject(product?.id, product?.productType ?: h?.productType,
                (product?.taxonId ?: h?.taxonId)?.takeIf { it in taxa }, m?.id)
            // 1. правила владельца
            when (val d = RuleEngine.resolve(rules, subject, taxa) { id -> byId[id ?: ""]?.name ?: "?" }) {
                is RuleEngine.Decision.Apply -> {
                    val c = rootOf(d.rule.categoryId)
                    if (c != null) return@map Result(pStatus, CategoryStatus.KNOWN, product, candidates, c, "rule", d.why, rule = d.rule,
                        sub = d.rule.subcategoryId?.let { byId[it] }?.takeIf { it.parentId == c.id })
                }
                is RuleEngine.Decision.Conflict ->
                    return@map Result(pStatus, CategoryStatus.CONFIRM, product, candidates, null, "conflict", d.why, conflict = d.why)
                RuleEngine.Decision.None -> {}
            }
            // 2. прежний выбор для этого товара
            product?.let { p -> lastCategory(db, p.id, byId)?.let { c ->
                return@map Result(pStatus, CategoryStatus.KNOWN, product, candidates, c, "history", "Раньше вы относили этот товар к «${c.name}»")
            } }
            // 3. категория от Gemini — только существующая (выдуманный ID отбрасывается)
            val g = rootOf(h?.categoryId) ?: roots.firstOrNull { it.name.equals(item.category, true) && h?.categoryId == null && h?.newCategory == null }
            if (g != null) return@map Result(pStatus, CategoryStatus.KNOWN, product, candidates, g, "gemini",
                "Предположение нейросети" + (h?.explanation?.let { ": $it" } ?: ""))
            // 4. предложение новой категории — сначала поиск похожей существующей
            h?.newCategory?.let { p ->
                val similar = CategoryMatch.similar(p.name, roots)
                if (similar != null) return@map Result(pStatus, CategoryStatus.KNOWN, product, candidates, similar, "similar",
                    "Похожа на вашу категорию «${similar.name}» (предлагалась «${p.name}»)")
                return@map Result(pStatus, CategoryStatus.PROPOSED, product, candidates, null, "proposal",
                    p.reason ?: h?.explanation ?: "Подходящей категории нет", proposal = p.copy(parentId = p.parentId?.takeIf { rootOf(it) != null }))
            }
            // 5. уверенной категории нет — «Требуется подтверждение»; «Другое» само не подставляется
            Result(pStatus, CategoryStatus.CONFIRM, product, candidates,
                roots.firstOrNull { it.name.equals(item.category, true) && !it.name.equals("Другое", true) }, "none", "Категорию нужно выбрать")
        }
    }

    /** Одинаковые предложения новой категории (по нормализованному названию) — одной карточкой */
    data class ProposalGroup(val name: String, val proposal: Proposal, val indexes: List<Int>)

    fun groupProposals(results: List<Result>): List<ProposalGroup> =
        results.withIndex().filter { it.value.categoryStatus == CategoryStatus.PROPOSED && it.value.proposal != null }
            .groupBy { KnText.norm(it.value.proposal!!.name) }
            .map { (_, l) -> ProposalGroup(l.first().value.proposal!!.name, l.first().value.proposal!!, l.map { it.index }) }
}

/*
 * Проверка названия новой категории на дубли: регистр, пробелы, смешанные алфавиты, опечатки (Левенштейн ≤ 2
 * для названий от 5 букв), известные синонимы. Нашлась похожая — предлагаем её, а не создаём новую.
 */
object CategoryMatch {
    private val SYNONYMS = listOf(
        setOf("косметика", "красота", "уход", "косметика и уход", "beauty", "cosmetics"),
        setOf("продукты", "еда", "продукты питания", "groceries", "food"),
        setOf("кафе", "рестораны", "кафе и рестораны", "общепит", "restaurants"),
        setOf("транспорт", "такси", "transport"),
        setOf("здоровье", "аптека", "медицина", "health"),
        setOf("электроника", "техника", "electronics"),
        setOf("одежда", "одежда и обувь", "clothes", "clothing"),
        setOf("дом", "товары для дома", "дом и сад", "home"),
        setOf("бытовая химия", "химия", "household"),
        setOf("подарки", "подарок", "gifts")
    )

    fun similar(name: String, existing: List<CategoryEntity>): CategoryEntity? {
        val n = KnText.norm(name)
        if (n.isEmpty()) return null
        existing.firstOrNull { KnText.norm(it.name) == n }?.let { return it }
        SYNONYMS.firstOrNull { n in it }?.let { syn -> existing.firstOrNull { KnText.norm(it.name) in syn }?.let { return it } }
        if (n.length >= 5) existing.firstOrNull { val e = KnText.norm(it.name); e.length >= 5 && KnText.levenshtein(e, n) <= 2 }?.let { return it }
        return null
    }
}
