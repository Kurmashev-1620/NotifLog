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

    /**
     * Основание категории (требование F 1.7.1) — что видит владелец под позицией.
     * Порядок приоритета: правило → прежний выбор для товара → товары той же группы → Gemini → продавец → выбор вручную.
     */
    enum class Basis(val label: String) {
        RULE("По вашему правилу"), HISTORY("Ранее выбранная категория этого товара"), GROUP("Как другие товары этой группы"),
        MERCHANT("По информации о продавце"), TYPE("По типу продавца"), GEMINI("Предложение Gemini"), MANUAL("Выбрано вручную"), NONE("Нужно выбрать категорию")
    }

    fun basisLabel(b: Basis, rule: KnRule?): String =
        if (b == Basis.RULE && rule != null) "По вашему правилу от ${java.text.SimpleDateFormat("dd.MM.yyyy", java.util.Locale.US).format(java.util.Date(rule.createdAt))}"
        else b.label

    /** Подсказка Gemini по позиции (из исходного ответа распознавания). Всё это — предположения, не подтверждённые факты. */
    data class Hint(
        val raw: String? = null, val brand: String? = null, val model: String? = null, val variant: String? = null,
        val massG: Double? = null, val volumeMl: Double? = null, val packCount: Int? = null, val barcode: String? = null, val article: String? = null,
        val basis: String? = null, val productType: String? = null, val taxonId: String? = null, val categoryId: String? = null,
        val newCategory: Proposal? = null, val explanation: String? = null,
        // 1.7.1 (требование B): производитель, назначение, размер упаковки, единица, подкатегория по типу товара
        val manufacturer: String? = null, val purpose: String? = null, val packSize: String? = null, val unit: String? = null,
        val subcategory: String? = null, val newTaxon: Proposal? = null,
        // 1.7.1 (требование A): цена до скидки и скидка на позицию
        val priceOriginal: Double? = null, val discount: Double? = null,
        /** характеристики «напечатаны», но цифр нет в строке — считаются предположением */
        val notInRaw: List<String> = emptyList()
    )

    data class Proposal(val name: String, val parentId: String? = null, val icon: String? = null, val reason: String? = null)

    data class MerchantHint(val name: String, val country: String? = null, val city: String? = null, val address: String? = null,
                            val legalName: String? = null, val businessType: String? = null,
                            /** 1.7.1: продавец, выбранный или подтверждённый владельцем (MerchantPicker) */
                            val id: String? = null,
                            /** исходное написание с чека и признаки точки (телефон, налоговый номер, касса…) */
                            val raw: String? = null, val ids: Map<String, String> = emptyMap(),
                            /** владелец согласился запомнить написание raw для этого продавца */
                            val remember: Boolean = false)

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
        val sub: CategoryEntity? = null,
        val basis: Basis = Basis.NONE,
        /** Категории других товаров той же группы: название → сколько товаров (для пояснения и неоднозначности) */
        val group: List<Pair<String, Int>> = emptyList()
    ) {
        val basisText get() = basisLabel(basis, rule)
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
        val raws = com.kurmashev.moneta.receipt.ReceiptMath.liveItems(o)
        items.zip(raws).map { (item, i) ->
            val a = i.optJSONObject("attrs") ?: org.json.JSONObject()
            val nc = i.optJSONObject("new_category")?.let { n -> n.s("name")?.let { Proposal(it, n.s("parent_id"), n.s("icon"), n.s("reason")) } }
            val nt = i.optJSONObject("new_taxon")?.let { n -> n.s("name")?.let { Proposal(it, n.s("parent_id"), null, n.s("reason")) } }
            val notInRaw = com.kurmashev.moneta.receipt.ReceiptMath.attrsNotInRaw(i)
            // «штук в упаковке» не путать с количеством покупки: целое ≥ 2, иначе null
            val units = (a.d("units_per_pack") ?: a.d("pack_count"))?.takeIf { it >= 2 && it == Math.floor(it) }?.toInt()
            item to Hint(i.s("raw"), a.s("brand"), a.s("model"), a.s("variant"), a.d("mass_g"), a.d("volume_ml"),
                units, a.s("barcode"), a.s("article"), if (notInRaw.isNotEmpty()) "inferred" else a.s("basis"), i.s("product_type"), i.s("taxon_id"),
                i.s("category_id"), nc, i.s("explanation"),
                a.s("manufacturer"), a.s("purpose"), a.s("pack_size"), a.s("unit"), i.s("subcategory"), nt,
                i.d("price_original"), i.d("discount"), notInRaw)
        }
    } catch (_: Exception) { emptyList() }

    fun merchantHint(resultJson: String, store: String): MerchantHint = try {
        val o = org.json.JSONObject(resultJson.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim())
        val m = o.optJSONObject("merchant")
        // 1.7.1: тип организации — из merchant_type (предположение), если в merchant{} его нет
        if (m == null) MerchantHint(store, businessType = o.s("merchant_type"))
        else MerchantHint(store, m.s("country"), m.s("city"), m.s("address"), m.s("legal_name"), m.s("business_type") ?: o.s("merchant_type"))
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

    /** Последняя выбранная корневая категория каждого товара — один проход по сохранённым чекам (новые первыми) */
    suspend fun productCategories(db: AppDb, cats: Map<String, CategoryEntity>): Map<String, CategoryEntity> =
        productUses(db, cats).mapValues { it.value.first().category }

    /**
     * 1.7.1 (SC-002): покупка товара с контекстом — категория, продавец, тип продавца, дата. Новые первыми.
     * Продавец чека — по написанию магазина в базе знаний; тип — из профиля, ответа Gemini или названия (только для контекста).
     */
    data class Use(val category: CategoryEntity, val merchantId: String?, val ctx: MerchantTypes.Ctx, val date: Long)

    suspend fun productUses(db: AppDb, cats: Map<String, CategoryEntity>): Map<String, List<Use>> {
        val dao = db.dao(); val kn = db.kn()
        val ops = dao.operationsOnce().associateBy { it.id }
        val merchants = kn.merchantsAll().filter { !it.deleted }.associateBy { it.id }
        val aliasM = kn.merchantAliasesAll().filter { !it.deleted && !it.norm.startsWith("raw:") }.groupBy { it.norm }
            .mapValues { e -> e.value.map { it.merchantId }.filter { it in merchants }.distinct() }
        val out = HashMap<String, MutableList<Use>>()
        dao.receiptsOnce().filter { it.status == ReceiptStatus.CONFIRMED && !it.deleted }.sortedByDescending { it.date }.forEach { r ->
            val n = com.kurmashev.moneta.receipt.Merchants.norm(r.store)
            val mid = aliasM[n]?.singleOrNull() ?: merchants.values.firstOrNull { it.norm == n && n.isNotEmpty() }?.id
            val type = mid?.let { merchants[it]?.businessType } ?: typeFromResult(r.resultJson) ?: MerchantTypes.guessFromName(r.store)
            val ctx = MerchantTypes.ctx(type)
            ReceiptAi.itemsFromJson(r.itemsJson).forEach { i ->
                val pid = i.productId ?: return@forEach
                val c = i.opId?.let { ops[it] }?.takeIf { !it.deleted }?.let { cats[it.categoryId] } ?: return@forEach
                out.getOrPut(pid) { ArrayList() } += Use(c.parentId?.let { cats[it] } ?: c, mid, ctx, r.date)
            }
        }
        return out
    }

    private fun typeFromResult(json: String): String? = try {
        val o = org.json.JSONObject(json.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim().ifEmpty { "{}" })
        o.s("merchant_type") ?: o.optJSONObject("merchant")?.s("business_type")
    } catch (_: Exception) { null }

    /** Контексты совместимы: одинаковые или хотя бы один неизвестен (старые данные) */
    fun compatible(a: MerchantTypes.Ctx, b: MerchantTypes.Ctx) = a == b || a == MerchantTypes.Ctx.UNKNOWN || b == MerchantTypes.Ctx.UNKNOWN

    /**
     * Категория, которую владелец обычно выбирает в контексте (столовые → «Кафе», магазины → «Продукты»):
     * по истории (минимум 2 покупки и 60 %), иначе — корневая категория с привычным названием. Только предложение.
     */
    fun contextCategory(uses: Map<String, List<Use>>, ctx: MerchantTypes.Ctx, roots: List<CategoryEntity>, names: List<String>): CategoryEntity? {
        val l = uses.values.mapNotNull { u -> u.firstOrNull { it.ctx == ctx }?.category }
        val top = l.groupBy { it.id }.maxByOrNull { it.value.size }
        if (top != null && top.value.size >= 2 && top.value.size * 5 >= l.size * 3) return top.value.first()
        return names.firstNotNullOfOrNull { n -> roots.firstOrNull { it.name.trim().equals(n, true) } }
    }

    private val FOOD_NAMES = listOf("Кафе", "Кафе и рестораны", "Рестораны", "Общепит", "Еда вне дома", "Кафе/рестораны", "Cafe", "Restaurants")
    private val GROCERY_NAMES = listOf("Продукты", "Продукты питания", "Супермаркет", "Groceries")

    /**
     * Требование E: категории других известных товаров той же товарной группы. Одно решение на всю группу не распространяется:
     * предложение — только если минимум два товара группы в одной категории и нет других категорий.
     */
    sealed class GroupVote {
        object None : GroupVote()
        data class Agree(val category: CategoryEntity, val count: Int) : GroupVote()
        data class Conflict(val counts: List<Pair<CategoryEntity, Int>>) : GroupVote()
    }

    fun groupVote(taxonId: String?, selfId: String?, products: List<KnProduct>, pc: Map<String, CategoryEntity>): GroupVote {
        if (taxonId == null) return GroupVote.None
        val cats = products.filter { !it.deleted && it.taxonId == taxonId && it.id != selfId }.mapNotNull { pc[it.id] }
        if (cats.isEmpty()) return GroupVote.None
        val counts = cats.groupBy { it.id }.map { (_, l) -> l.first() to l.size }.sortedByDescending { it.second }
        return when {
            counts.size >= 2 -> GroupVote.Conflict(counts)
            counts[0].second >= 2 -> GroupVote.Agree(counts[0].first, counts[0].second)
            else -> GroupVote.None
        }
    }

    // ---------------- классификация ----------------

    /**
     * merchantCategory — категория по сведениям о продавце (прежние правила «продавец → категория» из уведомлений банка),
     * используется, только если ни правила, ни история, ни группа, ни Gemini категорию не дали.
     */
    suspend fun classify(db: AppDb, store: String, items: List<ReceiptItem>, hints: List<Pair<ReceiptItem, Hint>>,
                         merchant: MerchantHint, cats: List<CategoryEntity>, merchantCategory: String? = null): List<Result> {
        val kn = db.kn()
        val live = cats.filter { !it.deleted }
        val byId = live.associateBy { it.id }
        val roots = live.filter { it.type == OpType.EXPENSE && it.parentId == null }
        val taxa = kn.taxaAll().filter { !it.deleted }.associateBy { it.id }
        val rules = kn.rulesApplicable()
        val products = kn.productsAll()
        val uses = productUses(db, byId)
        val pc = uses.mapValues { it.value.first().category }
        fun rootOf(id: String?): CategoryEntity? = id?.let { byId[it] }?.let { c -> c.parentId?.let { byId[it] } ?: c }?.takeIf { it.type == OpType.EXPENSE }

        val m = merchant.id?.let { kn.merchant(it) }?.takeIf { !it.deleted } ?: when (val r = MerchantMatcher.find(kn, MerchantMatcher.Query(merchant.name.ifBlank { store }, merchant.country, merchant.city, merchant.address, merchant.legalName))) {
            is MerchantMatcher.Match.Known -> r.merchant
            else -> null
        }
        val mCat = rootOf(merchantCategory)
        // 1.7.1 (SC-001, SC-002): контекст покупки — тип продавца (профиль → ответ Gemini → название)
        val ctxType = m?.businessType ?: merchant.businessType ?: MerchantTypes.guessFromName(merchant.name.ifBlank { store })
        val ctx = MerchantTypes.ctx(ctxType)
        val ctxLabel = MerchantTypes.label(ctxType)?.lowercase() ?: ctx.label
        // прежний выбор товара — только в совместимом контексте (яйцо из супермаркета ≠ яйцо в столовой)
        val pcCtx = uses.mapNotNull { (p, l) -> l.firstOrNull { compatible(it.ctx, ctx) }?.let { p to it.category } }.toMap()
        // товары, купленные у этого продавца, и их категории там
        val atMerchant = m?.let { mm -> uses.mapNotNull { (p, l) -> l.firstOrNull { it.merchantId == mm.id }?.let { p to it.category } }.toMap() } ?: emptyMap()
        val productsById = products.associateBy { it.id }
        val mHist = merchantHistory(atMerchant.keys, atMerchant)
        val foodCat = contextCategory(uses, MerchantTypes.Ctx.FOOD_SERVICE, roots, FOOD_NAMES)
        val groceryCat = contextCategory(uses, MerchantTypes.Ctx.GROCERY, roots, GROCERY_NAMES)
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
            val taxonId = (product?.taxonId ?: h?.taxonId)?.takeIf { it in taxa }
            val subject = RuleEngine.Subject(product?.id, product?.productType ?: h?.productType, taxonId, m?.id)
            // 1. правила владельца
            when (val d = RuleEngine.resolve(rules, subject, taxa) { id -> byId[id ?: ""]?.name ?: "?" }) {
                is RuleEngine.Decision.Apply -> {
                    val c = rootOf(d.rule.categoryId)
                    if (c != null) return@map Result(pStatus, CategoryStatus.KNOWN, product, candidates, c, "rule", d.why, rule = d.rule,
                        sub = d.rule.subcategoryId?.let { byId[it] }?.takeIf { it.parentId == c.id }, basis = Basis.RULE)
                }
                is RuleEngine.Decision.Conflict ->
                    return@map Result(pStatus, CategoryStatus.CONFIRM, product, candidates, null, "conflict", d.why, conflict = d.why)
                RuleEngine.Decision.None -> {}
            }
            // 2a. прежний выбор для этого товара у этого же продавца
            product?.let { p -> atMerchant[p.id]?.let { c ->
                return@map Result(pStatus, CategoryStatus.KNOWN, product, candidates, c, "history",
                    "Раньше у «${m!!.name}» вы относили этот товар к «${c.name}»", basis = Basis.HISTORY)
            } }
            // 2b. прежний выбор для этого товара в похожем месте (тот же тип продавца)
            product?.let { p -> pcCtx[p.id]?.let { c ->
                return@map Result(pStatus, CategoryStatus.KNOWN, product, candidates, c, "history", "Раньше вы относили этот товар к «${c.name}»", basis = Basis.HISTORY)
            } }
            // выбор был в другом контексте — не переносится сам, только упоминается
            val otherCtx = product?.let { p -> uses[p.id]?.firstOrNull() }?.let { u -> " Раньше в другом месте (${u.ctx.label}) — «${u.category.name}», сюда не переносится." } ?: ""
            val g = rootOf(h?.categoryId) ?: roots.firstOrNull { it.name.equals(item.category, true) && h?.categoryId == null && h?.newCategory == null }
            // 2c. товары этого типа или группы у этого продавца (минимум два, без разногласий)
            if (m != null) {
                val sameKind = atMerchant.filter { (pid, _) -> pid != product?.id && productsById[pid]?.let { pp ->
                    (subject.productType != null && pp.productType == subject.productType) || (taxonId != null && pp.taxonId == taxonId) } == true }.values
                val kinds = sameKind.groupBy { it.id }
                if (sameKind.size >= 2 && kinds.size == 1) {
                    val c = sameKind.first()
                    return@map Result(pStatus, CategoryStatus.KNOWN, product, candidates, c, "merchant-kind",
                        "Такие товары у «${m.name}» вы относили к «${c.name}» (${sameKind.size})$otherCtx", basis = Basis.MERCHANT)
                }
            }
            // 3. другие товары той же группы (минимум два согласных, без разногласий) — в похожем месте
            when (val v = groupVote(taxonId, product?.id, products, pcCtx)) {
                is GroupVote.Agree -> return@map Result(pStatus, CategoryStatus.KNOWN, product, candidates, v.category, "group",
                    "${v.count} ${plural(v.count)} группы «${taxa[taxonId]?.nameRu ?: taxonId}» у вас в «${v.category.name}»", basis = Basis.GROUP,
                    group = listOf(v.category.name to v.count))
                is GroupVote.Conflict -> return@map Result(pStatus, CategoryStatus.CONFIRM, product, candidates,
                    g?.takeIf { gg -> v.counts.any { it.first.id == gg.id } }, "group-conflict",
                    "Товары группы «${taxa[taxonId]?.nameRu ?: taxonId}» у вас в разных категориях: " +
                        v.counts.joinToString(", ") { "${it.first.name} — ${it.second}" } + ". Выберите для этой покупки.",
                    group = v.counts.map { it.first.name to it.second })
                GroupVote.None -> {}
            }
            // 3a. продавец: почти всё, что вы у него покупали, — в одной категории (столовая → «Кафе»), Gemini предлагает другое
            if (mHist != null && (g == null || g.id != mHist.first.id)) return@map Result(pStatus, CategoryStatus.KNOWN, product, candidates, mHist.first,
                "merchant", "У «${m!!.name}» вы относили к «${mHist.first.name}» ${mHist.second} из ${mHist.third} товаров" +
                    (g?.let { " (Gemini предлагал «${it.name}»)" } ?: ""), basis = Basis.MERCHANT)
            // 3b. тип продавца (SC-001): готовая еда в столовой/кафе — категория общепита, в магазине — продукты.
            // Не жёсткое правило: заменяется только «продуктовое» предложение Gemini (или пустое); другие категории не трогаются.
            if (ctx == MerchantTypes.Ctx.FOOD_SERVICE && foodCat != null && g?.id != foodCat.id && (g == null || g.id == groceryCat?.id))
                return@map Result(pStatus, CategoryStatus.KNOWN, product, candidates, foodCat, "type",
                    "Продавец — $ctxLabel: готовые блюда и напитки обычно «${foodCat.name}»" + (g?.let { " (Gemini предлагал «${it.name}»)" } ?: "") + otherCtx,
                    basis = Basis.TYPE)
            if (ctx == MerchantTypes.Ctx.GROCERY && groceryCat != null && foodCat != null && g?.id == foodCat.id)
                return@map Result(pStatus, CategoryStatus.KNOWN, product, candidates, groceryCat, "type",
                    "Продавец — $ctxLabel: покупки для дома обычно «${groceryCat.name}» (Gemini предлагал «${g!!.name}»)$otherCtx", basis = Basis.TYPE)
            // 4. категория от Gemini — только существующая (выдуманный ID отбрасывается)
            if (g != null) return@map Result(pStatus, CategoryStatus.KNOWN, product, candidates, g, "gemini",
                "Предположение нейросети" + (h?.explanation?.let { ": $it" } ?: "") + otherCtx, basis = Basis.GEMINI)
            // 5. сведения о продавце
            if (mCat != null) return@map Result(pStatus, CategoryStatus.KNOWN, product, candidates, mCat, "merchant",
                "Покупки у «${merchant.name.ifBlank { store }}» вы раньше относили к «${mCat.name}»", basis = Basis.MERCHANT)
            // 6. предложение новой категории — сначала поиск похожей существующей
            h?.newCategory?.let { p ->
                val similar = CategoryMatch.similar(p.name, roots)
                if (similar != null) return@map Result(pStatus, CategoryStatus.KNOWN, product, candidates, similar, "similar",
                    "Похожа на вашу категорию «${similar.name}» (предлагалась «${p.name}»)", basis = Basis.GEMINI)
                return@map Result(pStatus, CategoryStatus.PROPOSED, product, candidates, null, "proposal",
                    p.reason ?: h?.explanation ?: "Подходящей категории нет", proposal = p.copy(parentId = p.parentId?.takeIf { rootOf(it) != null }),
                    basis = Basis.GEMINI)
            }
            // 7. уверенной категории нет — «Требуется подтверждение»; «Другое» само не подставляется
            Result(pStatus, CategoryStatus.CONFIRM, product, candidates,
                roots.firstOrNull { it.name.equals(item.category, true) && !it.name.equals("Другое", true) }, "none", "Категорию нужно выбрать")
        }
    }

    /**
     * Преобладающая категория покупок у продавца: минимум 3 товара и не меньше 75 % в одной корневой категории.
     * Возвращает (категория, сколько в ней, всего) или null — у продавца разные категории (супермаркет) или мало истории.
     */
    fun merchantHistory(productIds: Set<String>, pc: Map<String, CategoryEntity>): Triple<CategoryEntity, Int, Int>? {
        val cats = productIds.mapNotNull { pc[it] }
        if (cats.size < 3) return null
        val top = cats.groupBy { it.id }.maxByOrNull { it.value.size } ?: return null
        return if (top.value.size * 4 >= cats.size * 3) Triple(top.value.first(), top.value.size, cats.size) else null
    }

    private fun plural(n: Int) = if (n % 10 == 1 && n % 100 != 11) "товар" else if (n % 10 in 2..4 && n % 100 !in 12..14) "товара" else "товаров"

    // ---------------- подкатегории (требование C) ----------------

    /** Режим подкатегорий. MERCHANT — магазин подкатегорией (как было), по умолчанию. */
    enum class SubMode(val title: String) {
        MERCHANT("Продавец"), TYPE("Тип товара"), RULES("Только по правилам"), ASK("Всегда спрашивать"), NONE("Не предлагать");
        companion object { fun of(s: String?) = values().firstOrNull { it.name == s } }
    }

    /** Предложение подкатегории: существующая (exists) или новое название (создаётся только после подтверждения) */
    data class SubSuggestion(val name: String, val existing: CategoryEntity?, val why: String)

    /**
     * TYPE и ASK: подкатегория по типу товара — название от Gemini или имя товарной группы; сначала ищется похожая
     * среди подкатегорий корня. RULES, MERCHANT, NONE — без предложений по типу (подкатегория из правила применяется в любом режиме).
     */
    fun subSuggestion(mode: SubMode, root: CategoryEntity?, h: Hint?, taxonName: String?, cats: List<CategoryEntity>): SubSuggestion? {
        if (root == null || (mode != SubMode.TYPE && mode != SubMode.ASK)) return null
        val name = (h?.subcategory ?: taxonName)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val kids = cats.filter { it.parentId == root.id && !it.deleted }
        val ex = CategoryMatch.similar(name, kids)
        return SubSuggestion(ex?.name ?: name, ex, if (h?.subcategory != null) "Тип товара по чеку (предложение Gemini)" else "По товарной группе")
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

/*
 * ZENI 1.7.1 (требование G): счётчики, фильтры и групповое подтверждение экрана проверки — чистые функции для тестов.
 */
object ReviewLogic {
    enum class Filter(val title: String) { ALL("Все"), KNOWN("Известные"), NEW("Новые"), CHECK("Требуют проверки") }

    data class Counts(val known: Int, val new: Int, val ambiguous: Int, val decide: Int, val byRule: Int)

    /** Предложение классификации ставится в позицию, только если владелец её не трогал (ручной выбор, подтверждение) */
    fun canAutoApply(key: String, manual: Collection<String>, resolved: Collection<String>) = key !in manual && key !in resolved

    fun needsDecision(r: SmartClassifier.Result) =
        r.productStatus == SmartClassifier.ProductStatus.AMBIGUOUS || r.categoryStatus != SmartClassifier.CategoryStatus.KNOWN

    /** entries: результат позиции и решена ли она владельцем */
    fun counts(entries: List<Pair<SmartClassifier.Result, Boolean>>) = Counts(
        entries.count { it.first.productStatus == SmartClassifier.ProductStatus.KNOWN },
        entries.count { it.first.productStatus == SmartClassifier.ProductStatus.NEW },
        entries.count { it.first.productStatus == SmartClassifier.ProductStatus.AMBIGUOUS || it.first.source == "conflict" || it.first.source == "group-conflict" },
        entries.count { !it.second && needsDecision(it.first) },
        entries.count { it.first.source == "rule" })

    fun matches(f: Filter, r: SmartClassifier.Result?, resolved: Boolean): Boolean = when (f) {
        Filter.ALL -> true
        Filter.KNOWN -> r?.productStatus == SmartClassifier.ProductStatus.KNOWN
        Filter.NEW -> r?.productStatus == SmartClassifier.ProductStatus.NEW
        Filter.CHECK -> r != null && !resolved && needsDecision(r)
    }

    /** Одинаковые предложения существующей категории (Gemini, группа, продавец), ещё не подтверждённые — одной кнопкой */
    data class Bulk(val categoryId: String, val categoryName: String, val keys: List<String>, val basis: String)

    fun bulk(entries: List<Pair<String, SmartClassifier.Result>>, confirmed: Set<String>): List<Bulk> =
        entries.filter { (k, r) -> k !in confirmed && r.categoryStatus == SmartClassifier.CategoryStatus.KNOWN && !r.auto && r.category != null }
            .groupBy { it.second.category!!.id }
            .filter { it.value.size >= 2 }
            .map { (id, l) -> Bulk(id, l.first().second.category!!.name, l.map { it.first },
                l.map { it.second.basis.label }.distinct().joinToString(", ")) }
}
