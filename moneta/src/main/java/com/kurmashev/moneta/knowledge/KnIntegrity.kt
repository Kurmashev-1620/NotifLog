package com.kurmashev.moneta.knowledge

import com.kurmashev.moneta.data.CategoryEntity
import com.kurmashev.moneta.data.ReceiptEntity
import com.kurmashev.moneta.data.ReceiptStatus
import com.kurmashev.moneta.receipt.ReceiptAi

/*
 * ZENI 1.7.1 (ТЗ §30): счётчики и проверка целостности базы знаний для «Состояния ZENI».
 * Только отчёт — ничего не исправляет, не удаляет и не объединяет. Пустая база знаний — не ошибка.
 */
object KnIntegrity {
    enum class Level { OK, WARN, ERROR }

    data class Issue(val code: String, val title: String, val level: Level, val count: Int, val examples: List<String>, val hint: String = "")

    data class Counts(
        val products: Int, val merchants: Int, val rulesActive: Int, val rulesOff: Int, val taxa: Int, val taxaUser: Int,
        val productAliases: Int, val merchantAliases: Int, val itemsLinked: Int, val itemsTotal: Int
    ) {
        val empty get() = products == 0 && merchants == 0 && rulesActive + rulesOff == 0
    }

    fun counts(products: List<KnProduct>, merchants: List<KnMerchant>, rules: List<KnRule>, taxa: List<KnTaxon>,
               pAliases: List<KnProductAlias>, mAliases: List<KnMerchantAlias>, receipts: List<ReceiptEntity>): Counts {
        val items = receipts.filter { !it.deleted && it.status == ReceiptStatus.CONFIRMED }.flatMap { ReceiptAi.itemsFromJson(it.itemsJson) }
        return Counts(products.count { !it.deleted }, merchants.count { !it.deleted },
            rules.count { !it.deleted && it.active && it.confirmed }, rules.count { !it.deleted && !(it.active && it.confirmed) },
            taxa.count { !it.deleted }, taxa.count { !it.deleted && !it.builtin },
            pAliases.count { !it.deleted }, mAliases.count { !it.deleted },
            items.count { it.productId != null }, items.size)
    }

    fun check(products: List<KnProduct>, merchants: List<KnMerchant>, rules: List<KnRule>, taxa: List<KnTaxon>,
              pAliases: List<KnProductAlias>, mAliases: List<KnMerchantAlias>, cats: List<CategoryEntity>, receipts: List<ReceiptEntity>): List<Issue> {
        val liveP = products.filter { !it.deleted }.associateBy { it.id }
        val liveM = merchants.filter { !it.deleted }.associateBy { it.id }
        val liveT = taxa.filter { !it.deleted }.associateBy { it.id }
        val liveC = cats.filter { !it.deleted }.associateBy { it.id }
        val out = ArrayList<Issue>()
        fun add(code: String, title: String, level: Level, bad: List<String>, hint: String = "") =
            run { out += Issue(code, title, if (bad.isEmpty()) Level.OK else level, bad.size, bad.take(5), if (bad.isEmpty()) "" else hint) }

        val liveRules = rules.filter { !it.deleted }
        add("rule-cat", "Правила с удалённой категорией", Level.WARN,
            liveRules.filter { it.categoryId !in liveC || (it.subcategoryId != null && it.subcategoryId !in liveC) }.map { "${RuleScope.label(it.scope)} → ${it.categoryId}" },
            "Такое правило не применяется. Откройте правило и выберите категорию или отключите его.")
        add("rule-subject", "Правила без товара, группы или продавца", Level.WARN, liveRules.filter { r ->
            when (r.scope) {
                RuleScope.PRODUCT -> r.productId == null || r.productId !in liveP
                RuleScope.TAXON -> r.taxonId == null || r.taxonId !in liveT
                RuleScope.MERCHANT_ALL -> r.merchantId == null || r.merchantId !in liveM
                RuleScope.MERCHANT_TYPE -> r.merchantId == null || r.merchantId !in liveM || r.productType == null
                RuleScope.PRODUCT_TYPE -> r.productType == null
                else -> true
            }
        }.map { "${RuleScope.label(it.scope)} (${it.id})" }, "Условие правила больше не находится — правило не сработает.")
        add("palias", "Написания товара без товара", Level.WARN,
            pAliases.filter { !it.deleted && it.productId !in liveP }.map { "«${it.alias}» → ${it.productId}" })
        add("malias", "Написания продавца без продавца", Level.WARN,
            mAliases.filter { !it.deleted && it.merchantId !in liveM }.map { "«${it.alias}» → ${it.merchantId}" })
        add("ptaxon", "Товары с несуществующей группой", Level.WARN,
            liveP.values.filter { it.taxonId != null && it.taxonId !in liveT }.map { "«${it.rawName}» → ${it.taxonId}" })
        add("taxon-tree", "Разрывы и циклы в дереве групп", Level.ERROR, liveT.values.filter { t ->
            (t.parentId != null && t.parentId !in liveT) || Taxonomy.ancestors(t.parentId, liveT).any { it.id == t.id }
        }.map { "${it.nameRu} (${it.id})" }, "Перенесите группу в другое место дерева.")
        val itemLinks = receipts.filter { !it.deleted }.flatMap { r -> ReceiptAi.itemsFromJson(r.itemsJson).mapNotNull { i -> i.productId?.let { r to i } } }
        add("item-product", "Позиции чеков со ссылкой на отсутствующий товар", Level.WARN,
            itemLinks.filter { (_, i) -> i.productId !in liveP }.map { (r, i) -> "${r.store}: «${i.name}»" })
        // возможные дубли — только для сведения: ничего не объединяется само
        val dups = liveP.values.filter { it.barcode == null }.groupBy { it.norm }.filter { it.key.isNotEmpty() && it.value.size > 1 }
        out += Issue("pdup", "Товары с одинаковым написанием", Level.OK, dups.size, dups.values.take(5).map { "«${it.first().rawName}» × ${it.size}" },
            if (dups.isEmpty()) "" else "Это может быть один товар или разные (вкус, объём). Ничего не объединяется автоматически.")
        return out
    }
}
