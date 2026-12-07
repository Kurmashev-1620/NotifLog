package com.kurmashev.moneta.knowledge

import com.kurmashev.moneta.receipt.Merchants

/*
 * Поиск известных товаров и продавцов (ZENI-INTELLIGENCE.md, разделы 4, 14.4).
 * Совпадение засчитывается только по устойчивым признакам: штрихкод, артикул в своей области, точное написание.
 * Похожее название — только кандидат: решает владелец («неоднозначное совпадение»).
 * Разные существенные характеристики (бренд, модель, разновидность, масса, объём, количество в упаковке),
 * известные с обеих сторон, — это разные товары, сколько бы ни совпадало в названии.
 */
object ProductMatcher {

    data class Query(
        val raw: String,
        val merchantId: String? = null,
        val barcode: String? = null,
        val article: String? = null,
        val brand: String? = null,
        val model: String? = null,
        val variant: String? = null,
        val measures: KnText.Measures = KnText.measures(raw)
    )

    sealed class Match {
        data class Known(val product: KnProduct, val via: String) : Match()
        data class Ambiguous(val candidates: List<KnProduct>, val reason: String) : Match()
        object New : Match()
    }

    private fun same(a: String?, b: String?) = KnText.norm(a ?: "") == KnText.norm(b ?: "")
    private fun known(s: String?) = !s.isNullOrBlank()

    /** Почему это разные товары (известное с обеих сторон и различается), или null — противоречий нет */
    fun conflict(q: Query, p: KnProduct): String? {
        if (known(q.barcode) && known(p.barcode) && q.barcode!!.trim() != p.barcode!!.trim()) return "разные штрихкоды"
        if (known(q.brand) && known(p.brand) && !same(q.brand, p.brand)) return "разные бренды"
        if (known(q.model) && known(p.model) && !same(q.model, p.model)) return "разные модели"
        if (known(q.variant) && known(p.variant) && !same(q.variant, p.variant)) return "разные разновидности"
        val m = q.measures
        if (m.massG != null && p.massG != null && Math.abs(m.massG - p.massG) > 0.001) return "разная масса"
        if (m.volumeMl != null && p.volumeMl != null && Math.abs(m.volumeMl - p.volumeMl) > 0.001) return "разный объём"
        if (m.packCount != null && p.packCount != null && m.packCount != p.packCount) return "разное количество в упаковке"
        return null
    }

    suspend fun find(kn: KnowledgeDao, q: Query): Match {
        // 1. штрихкод
        q.barcode?.trim()?.takeIf { it.isNotEmpty() }?.let { code ->
            val c = kn.productsByBarcode(code).filter { conflict(q, it) == null }
            if (c.size == 1) return Match.Known(c[0], "штрихкод")
            if (c.size > 1) return Match.Ambiguous(c, "несколько товаров с одним штрихкодом")
        }
        // 2. артикул — уникален только в пределах производителя (бренда) или продавца
        q.article?.trim()?.takeIf { it.isNotEmpty() }?.let { art ->
            val all = kn.productsByArticle(art).filter { conflict(q, it) == null }
            val scoped = all.filter { p ->
                val sc = p.articleScope ?: return@filter false
                (q.merchantId != null && sc == q.merchantId) || (known(q.brand) && same(sc, q.brand))
            }
            if (scoped.size == 1) return Match.Known(scoped[0], "артикул")
            if (scoped.size > 1) return Match.Ambiguous(scoped, "несколько товаров с одним артикулом")
            if (all.isNotEmpty()) return Match.Ambiguous(all, "артикул совпал, но его область (бренд или продавец) не подтверждена")
        }
        // 3. точное написание: сначала у этого продавца, затем без привязки к продавцу
        val norm = KnText.norm(q.raw)
        if (norm.isEmpty()) return Match.New
        val aliases = kn.productAliases(norm)
        suspend fun load(ids: Collection<String>) = ids.distinct().mapNotNull { kn.product(it) }.filter { !it.deleted && conflict(q, it) == null }
        if (q.merchantId != null) {
            val local = load(aliases.filter { it.merchantId == q.merchantId }.map { it.productId })
            if (local.size == 1) return Match.Known(local[0], "написание у этого продавца")
            if (local.size > 1) return Match.Ambiguous(local, "одинаковое написание у разных товаров этого продавца")
        }
        val global = load(aliases.filter { it.merchantId.isEmpty() || it.merchantId != q.merchantId }.map { it.productId })
        if (global.size == 1) return Match.Known(global[0], "написание")
        if (global.size > 1) return Match.Ambiguous(global, "одинаковое написание у разных товаров")
        // 4. похожие названия — только кандидаты
        val similar = kn.productsAll().asSequence().filter { !it.deleted && conflict(q, it) == null }
            .map { it to KnText.similarity(q.raw, it.rawName) }.filter { it.second >= 0.5 }
            .sortedByDescending { it.second }.take(5).map { it.first }.toList()
        if (similar.isNotEmpty()) return Match.Ambiguous(similar, "похожее название — нужно подтверждение")
        return Match.New
    }
}

object MerchantMatcher {
    data class Query(val name: String, val country: String? = null, val city: String? = null, val address: String? = null, val legalName: String? = null)

    sealed class Match {
        data class Known(val merchant: KnMerchant, val via: String) : Match()
        data class Ambiguous(val candidates: List<KnMerchant>, val reason: String) : Match()
        /** Новый продавец; sameName — профили с тем же названием, но другим местом (возможно, другой филиал или сеть) */
        data class New(val sameName: List<KnMerchant>) : Match()
    }

    private fun differs(a: String?, b: String?) = !a.isNullOrBlank() && !b.isNullOrBlank() && KnText.norm(a) != KnText.norm(b)
    private fun equalKnown(a: String?, b: String?) = !a.isNullOrBlank() && !b.isNullOrBlank() && KnText.norm(a) == KnText.norm(b)

    /** Одинаковое название — не основание считать продавцов одним: страна, город, адрес, юр. наименование должны не противоречить */
    fun conflict(q: Query, m: KnMerchant): String? = when {
        differs(q.country, m.country) -> "другая страна"
        differs(q.city, m.city) -> "другой город"
        differs(q.legalName, m.legalName) -> "другое юридическое наименование"
        differs(q.address, m.address) -> "другой адрес"
        else -> null
    }

    suspend fun find(kn: KnowledgeDao, q: Query): Match {
        val norm = Merchants.norm(q.name)
        if (norm.isEmpty()) return Match.New(emptyList())
        val all = kn.merchantAliases(norm).map { it.merchantId }.distinct().mapNotNull { kn.merchant(it) }.filter { !it.deleted }
        val ok = all.filter { conflict(q, it) == null }
        val others = all - ok.toSet()
        return when {
            ok.size == 1 -> Match.Known(ok[0], "название")
            ok.size > 1 -> {
                // точнее: совпадение адреса, затем города
                val byAddr = ok.filter { equalKnown(q.address, it.address) }
                val byCity = ok.filter { equalKnown(q.city, it.city) }
                when {
                    byAddr.size == 1 -> Match.Known(byAddr[0], "название и адрес")
                    byCity.size == 1 -> Match.Known(byCity[0], "название и город")
                    else -> Match.Ambiguous(ok, "несколько продавцов с таким названием")
                }
            }
            else -> Match.New(others)
        }
    }

    /** Постоянный ID нового продавца: тот же, что на листе «Продавцы» (m- + хэш названия); если занят — с суффиксом */
    suspend fun newId(kn: KnowledgeDao, name: String): String {
        val base = com.kurmashev.moneta.google.ReceiptTables.merchantId(name).ifEmpty { "m-" + java.util.UUID.randomUUID().toString().take(10) }
        if (kn.merchant(base) == null) return base
        var id: String
        do { id = base + "-" + java.util.UUID.randomUUID().toString().take(4) } while (kn.merchant(id) != null)
        return id
    }
}

/*
 * Правила владельца (ZENI-INTELLIGENCE.md §6, §14.7). Применяются только подтверждённые, активные, не удалённые.
 * От частного к общему: товар (100) → продавец + тип (80) → тип товара (60) → товарная группа (40 + глубина: ближайшая
 * к товару группа важнее) → всё у продавца (20). Несколько правил одного уровня с разными категориями — конфликт:
 * ничего не применяется, владелец видит, какие правила спорят и что сделать.
 */
object RuleEngine {
    data class Subject(val productId: String? = null, val productType: String? = null, val taxonId: String? = null, val merchantId: String? = null)

    sealed class Decision {
        data class Apply(val rule: KnRule, val why: String) : Decision()
        data class Conflict(val rules: List<KnRule>, val why: String) : Decision()
        object None : Decision()
    }

    fun matches(r: KnRule, s: Subject, taxa: Map<String, KnTaxon>): Boolean = when (r.scope) {
        RuleScope.PRODUCT -> r.productId != null && r.productId == s.productId
        RuleScope.MERCHANT_TYPE -> r.merchantId != null && r.productType != null && r.merchantId == s.merchantId && r.productType == s.productType
        RuleScope.PRODUCT_TYPE -> r.productType != null && r.productType == s.productType
        RuleScope.TAXON -> r.taxonId != null && Taxonomy.ancestors(s.taxonId, taxa).any { it.id == r.taxonId }
        RuleScope.MERCHANT_ALL -> r.merchantId != null && r.merchantId == s.merchantId
        else -> false
    }

    fun effective(r: KnRule, taxa: Map<String, KnTaxon>): Int =
        (if (r.priority > 0) r.priority else RuleScope.basePriority(r.scope)) + if (r.scope == RuleScope.TAXON) Taxonomy.depth(r.taxonId!!, taxa) else 0

    fun resolve(rules: List<KnRule>, s: Subject, taxa: Map<String, KnTaxon>, catName: (String?) -> String = { it ?: "" }): Decision {
        val hit = rules.filter { it.active && it.confirmed && !it.deleted && matches(it, s, taxa) }
        if (hit.isEmpty()) return Decision.None
        val top = hit.maxOf { effective(it, taxa) }
        val best = hit.filter { effective(it, taxa) == top }
        val targets = best.map { it.categoryId to it.subcategoryId }.distinct()
        if (targets.size == 1) {
            val r = best.first()
            return Decision.Apply(r, "Правило «${RuleScope.label(r.scope)}» → ${catName(r.subcategoryId ?: r.categoryId)}")
        }
        return Decision.Conflict(best,
            "Правила одного уровня («${RuleScope.label(best.first().scope)}») ведут в разные категории: " +
                best.joinToString("; ") { catName(it.subcategoryId ?: it.categoryId) } +
                ". Выберите категорию для этой покупки и отключите лишнее правило.")
    }

    /** Проверка правила перед сохранением: условия области заполнены, категория существует; null — всё в порядке */
    fun validate(r: KnRule, categoryExists: (String) -> Boolean): String? = when {
        r.scope !in RuleScope.ALL -> "неизвестная область «${r.scope}»"
        r.scope == RuleScope.PRODUCT && r.productId == null -> "не указан товар"
        r.scope == RuleScope.MERCHANT_TYPE && (r.merchantId == null || r.productType == null) -> "нужны продавец и тип товара"
        r.scope == RuleScope.PRODUCT_TYPE && r.productType == null -> "не указан тип товара"
        r.scope == RuleScope.TAXON && r.taxonId == null -> "не указана товарная группа"
        r.scope == RuleScope.MERCHANT_ALL && r.merchantId == null -> "не указан продавец"
        !categoryExists(r.categoryId) -> "категория не найдена"
        r.subcategoryId != null && !categoryExists(r.subcategoryId) -> "подкатегория не найдена"
        else -> null
    }

    /** Новое правило по выбору владельца. Область «только эта покупка» правил не создаёт — её здесь нет. */
    fun newRule(scope: String, s: Subject, categoryId: String, subcategoryId: String? = null, confirmed: Boolean = true): KnRule {
        val t = System.currentTimeMillis()
        return KnRule(KnowledgeRepo.newId("r-"), scope,
            productId = if (scope == RuleScope.PRODUCT) s.productId else null,
            productType = if (scope == RuleScope.MERCHANT_TYPE || scope == RuleScope.PRODUCT_TYPE) s.productType else null,
            taxonId = if (scope == RuleScope.TAXON) s.taxonId else null,
            merchantId = if (scope == RuleScope.MERCHANT_TYPE || scope == RuleScope.MERCHANT_ALL) s.merchantId else null,
            categoryId = categoryId, subcategoryId = subcategoryId, priority = RuleScope.basePriority(scope),
            active = true, confirmed = confirmed, createdAt = t, updatedAt = t)
    }
}
