package com.kurmashev.moneta.knowledge

import com.kurmashev.moneta.data.CategoryEntity
import com.kurmashev.moneta.data.MerchantRuleEntity
import com.kurmashev.moneta.data.OperationEntity
import com.kurmashev.moneta.data.ReceiptEntity
import com.kurmashev.moneta.data.ReceiptStatus
import com.kurmashev.moneta.receipt.Merchants
import com.kurmashev.moneta.receipt.ReceiptAi
import org.json.JSONArray

/*
 * ZENI Collection и Price Tracker (ТЗ PRICE-001, COLLECTION-001). Только чтение: каталог товаров и магазинов строится
 * из базы знаний и сохранённых чеков, отдельной копии финансовой истории нет и ничего не записывается.
 *  - История цен — фактически уплаченные цены из чеков, в валюте чека. Текущим курсом ничего не пересчитывается:
 *    статистика ведётся отдельно по каждой валюте.
 *  - Разные товары не объединяются по похожему названию: 0,5 л и 1 л — разные товары, сравниваются по цене за литр.
 */
object ZeniCollection {
    data class Price(
        val date: Long, val receiptId: String, val store: String, val storeKey: String,
        val qty: Double, val price: Double, val sum: Double, val currency: String,
        val perUnit: Double?, val unit: String?,       // цена за кг или литр, если масса или объём товара известны
        val opId: String?, val raw: String?
    )
    data class Stats(val currency: String, val count: Int, val last: Double, val min: Double, val max: Double, val avg: Double, val lastDate: Long)
    data class StoreCmp(val store: String, val storeKey: String, val currency: String, val count: Int, val last: Double, val min: Double, val avg: Double)
    data class Variant(val product: KnProduct, val title: String, val size: String, val perUnit: Double?, val unit: String?, val currency: String?)

    data class ProductRow(val product: KnProduct, val title: String, val purchases: Int, val last: Price?, val isNew: Boolean, val confirmed: Boolean)
    data class ProductCard(
        val product: KnProduct, val title: String, val size: String?, val group: String?, val purchases: Int,
        val prices: List<Price>, val stats: List<Stats>, val stores: List<StoreCmp>, val categories: List<String>,
        val aliases: List<String>, val sources: List<String>, val variants: List<Variant>
    )

    data class StoreRow(val key: String, val name: String, val merchant: KnMerchant?, val receipts: Int, val totals: Map<String, Double>, val last: Long)
    data class StoreCard(
        val key: String, val name: String, val merchant: KnMerchant?, val aliases: List<String>, val type: String?,
        val receipts: Int, val totals: Map<String, Double>, val average: Map<String, Double>, val first: Long, val last: Long,
        val topProducts: List<Pair<String, Int>>, val categories: List<String>, val rules: List<String>, val list: List<ReceiptEntity>
    )

    const val NEW_DAYS = 30

    fun confirmed(receipts: List<ReceiptEntity>) = receipts.filter { !it.deleted && it.status == ReceiptStatus.CONFIRMED }

    fun title(p: KnProduct) = p.nameUser?.takeIf { it.isNotBlank() } ?: p.rawName

    /** «0,5 л», «200 г», «×6» — только известные значения */
    fun size(p: KnProduct): String? = listOfNotNull(
        p.volumeMl?.let { if (it >= 1000) "${num(it / 1000)} л" else "${num(it)} мл" },
        p.massG?.let { if (it >= 1000) "${num(it / 1000)} кг" else "${num(it)} г" },
        p.packCount?.takeIf { it > 1 }?.let { "×$it" }
    ).joinToString(" ").ifEmpty { null }

    private fun num(v: Double): String = if (v == Math.floor(v)) v.toLong().toString() else "%.2f".format(v).trimEnd('0').trimEnd('.', ',')

    /** Цена за кг или литр по известной массе или объёму одной штуки */
    fun perUnit(p: KnProduct, price: Double): Pair<Double, String>? = when {
        price <= 0 -> null
        p.volumeMl != null && p.volumeMl > 0 -> r2(price / (p.volumeMl / 1000.0)) to "л"
        p.massG != null && p.massG > 0 -> r2(price / (p.massG / 1000.0)) to "кг"
        else -> null
    }

    /** История цен товара: позиции чеков, которые связаны с этим товаром (связь подтверждена при сохранении чека) */
    fun prices(p: KnProduct, receipts: List<ReceiptEntity>): List<Price> =
        confirmed(receipts).flatMap { r ->
            ReceiptAi.itemsFromJson(r.itemsJson).filter { it.productId == p.id }.mapNotNull { x ->
                val price = when { x.price > 0 -> x.price; x.qty > 0 && x.sum > 0 -> r2(x.sum / x.qty); else -> return@mapNotNull null }
                val pu = perUnit(p, price)
                Price(r.date, r.id, r.store, Merchants.norm(r.store), x.qty, price, x.sum, r.currency, pu?.first, pu?.second, x.opId, x.raw)
            }
        }.sortedByDescending { it.date }

    /** Сводка по каждой валюте отдельно; первая — валюта, в которой покупок больше */
    fun stats(prices: List<Price>): List<Stats> = prices.groupBy { it.currency }.map { (cur, l) ->
        val byDate = l.sortedByDescending { it.date }
        Stats(cur, l.size, byDate.first().price, l.minOf { it.price }, l.maxOf { it.price }, r2(l.sumOf { it.price } / l.size), byDate.first().date)
    }.sortedByDescending { it.count }

    fun storeCompare(prices: List<Price>): List<StoreCmp> = prices.groupBy { it.storeKey to it.currency }.map { (k, l) ->
        val byDate = l.sortedByDescending { it.date }
        StoreCmp(byDate.first().store, k.first, k.second, l.size, byDate.first().price, l.minOf { it.price }, r2(l.sumOf { it.price } / l.size))
    }.sortedWith(compareBy<StoreCmp> { it.currency }.thenBy { it.avg })

    fun productRows(products: List<KnProduct>, receipts: List<ReceiptEntity>, now: Long): List<ProductRow> {
        val byProduct = HashMap<String, MutableList<Pair<ReceiptEntity, Double>>>()
        confirmed(receipts).forEach { r ->
            ReceiptAi.itemsFromJson(r.itemsJson).forEach { x ->
                val id = x.productId ?: return@forEach
                val price = if (x.price > 0) x.price else if (x.qty > 0) r2(x.sum / x.qty) else 0.0
                byProduct.getOrPut(id) { mutableListOf() }.add(r to price)
            }
        }
        return products.filter { !it.deleted }.map { p ->
            val l = byProduct[p.id].orEmpty()
            val lastR = l.maxByOrNull { it.first.date }
            val last = lastR?.let { (r, price) ->
                Price(r.date, r.id, r.store, Merchants.norm(r.store), 1.0, price, price, r.currency, null, null, null, null)
            }
            ProductRow(p, title(p), l.map { it.first.id }.distinct().size, last,
                p.createdAt > 0 && now - p.createdAt <= NEW_DAYS * 86_400_000L, p.status == KnStatus.USER)
        }.sortedWith(compareByDescending<ProductRow> { it.last?.date ?: 0L }.thenBy { it.title.lowercase() })
        // 0L, а не 0: иначе товары без цены дают Integer, а с ценой — Long, и сортировка падает (ClassCastException)
    }

    /** Название без чисел с единицами: «cola 0.5l» и «cola 1l» → «cola» — только для поиска фасовок, не для объединения */
    fun baseName(s: String): String = KnText.norm(s).split(' ')
        .filter { it.isNotEmpty() && !Regex("^\\d+(\\.\\d+)?(g|kg|mg|ml|l|cl|oz|pcs)$").matches(it) && !Regex("^x?\\d+x?$").matches(it) }
        .joinToString(" ")

    /** Другие фасовки: то же название без объёма, тот же бренд (если известен), другой объём или масса */
    fun variants(p: KnProduct, all: List<KnProduct>, receipts: List<ReceiptEntity>): List<Variant> {
        val base = baseName(p.rawName); if (base.isEmpty()) return emptyList()
        return all.filter { o ->
            o.id != p.id && !o.deleted && baseName(o.rawName) == base &&
                (p.brand == null || o.brand == null || KnText.norm(p.brand) == KnText.norm(o.brand)) &&
                (o.volumeMl != p.volumeMl || o.massG != p.massG) && (o.volumeMl != null || o.massG != null)
        }.map { o ->
            val last = prices(o, receipts).firstOrNull()
            Variant(o, title(o), size(o) ?: "", last?.perUnit, last?.unit, last?.currency)
        }
    }

    fun productCard(
        p: KnProduct, all: List<KnProduct>, receipts: List<ReceiptEntity>, ops: List<OperationEntity>, cats: List<CategoryEntity>,
        aliases: List<KnProductAlias>, taxa: List<KnTaxon>
    ): ProductCard {
        val prices = prices(p, receipts)
        val opById = ops.associateBy { it.id }; val catById = cats.associateBy { it.id }
        val categories = prices.mapNotNull { pr ->
            pr.opId?.let { opById[it] }?.takeIf { !it.deleted }?.let { o ->
                val c = catById[o.categoryId] ?: return@let null
                val parent = c.parentId?.let { catById[it] }
                if (parent != null) "${parent.name} › ${c.name}" else c.name
            }
        }.distinct()
        val sources = buildList {
            add(KnStatus.label(p.status))
            try {
                val a = JSONArray(p.sourcesJson)
                for (i in 0 until a.length()) a.optJSONObject(i)?.optString("src")?.takeIf { it.isNotBlank() }?.let { add(sourceLabel(it)) }
            } catch (_: Exception) {}
        }.distinct()
        return ProductCard(p, title(p), size(p), p.taxonId?.let { id -> taxa.firstOrNull { it.id == id }?.nameRu },
            prices.map { it.receiptId }.distinct().size, prices, stats(prices), storeCompare(prices), categories,
            aliases.filter { it.productId == p.id && !it.deleted }.map { it.alias }.filter { it != p.rawName }.distinct(),
            sources, variants(p, all, receipts))
    }

    private fun sourceLabel(s: String) = when (s) {
        "receipt" -> "чек"; "user" -> "вы"; "gemini" -> "нейросеть"; "web" -> "интернет"; "backup" -> "резервная копия"
        else -> KnStatus.label(s).takeIf { it != "не указано" } ?: s
    }

    /** Продавец для написания на чеке: только если написание однозначно принадлежит одному профилю */
    fun merchantFor(key: String, merchants: List<KnMerchant>, aliases: List<KnMerchantAlias>): KnMerchant? {
        val ids = aliases.filter { it.norm == key && !it.deleted }.map { it.merchantId }.distinct()
        val live = ids.mapNotNull { id -> merchants.firstOrNull { it.id == id && !it.deleted } }
        if (ids.isNotEmpty()) return live.singleOrNull()                 // написание принадлежит нескольким профилям — не выбираем
        return merchants.filter { !it.deleted && it.norm == key }.singleOrNull()
    }

    fun storeRows(receipts: List<ReceiptEntity>, merchants: List<KnMerchant>, aliases: List<KnMerchantAlias>): List<StoreRow> =
        confirmed(receipts).filter { Merchants.norm(it.store).isNotEmpty() }.groupBy { Merchants.norm(it.store) }.map { (key, l) ->
            val m = merchantFor(key, merchants, aliases)
            StoreRow(key, m?.name ?: l.maxBy { it.date }.store, m, l.size,
                l.groupBy { it.currency }.mapValues { e -> r2(e.value.sumOf { it.total }) }, l.maxOf { it.date })
        }.sortedByDescending { it.last }

    fun storeCard(
        key: String, receipts: List<ReceiptEntity>, merchants: List<KnMerchant>, aliases: List<KnMerchantAlias>,
        products: List<KnProduct>, ops: List<OperationEntity>, cats: List<CategoryEntity>,
        merchantRules: List<MerchantRuleEntity>, knRules: List<KnRule>
    ): StoreCard {
        val l = confirmed(receipts).filter { Merchants.norm(it.store) == key }.sortedByDescending { it.date }
        val m = merchantFor(key, merchants, aliases)
        val catById = cats.associateBy { it.id }; val prodById = products.associateBy { it.id }
        val items = l.flatMap { ReceiptAi.itemsFromJson(it.itemsJson) }
        val top = items.groupBy { it.productId?.let { id -> prodById[id]?.let(::title) } ?: it.name }
            .map { (n, v) -> n to v.size }.sortedByDescending { it.second }.take(8)
        val opIds = items.mapNotNull { it.opId }.toSet() + ops.filter { o -> o.receiptId != null && l.any { it.id == o.receiptId } }.map { it.id }
        val categories = ops.filter { it.id in opIds && !it.deleted }.mapNotNull { o ->
            val c = catById[o.categoryId] ?: return@mapNotNull null
            c.parentId?.let { catById[it] }?.let { "${it.name} › ${c.name}" } ?: c.name
        }.distinct()
        val rules = merchantRules.filter { Merchants.norm(it.merchant) == key }.map { r ->
            "${r.type.ifBlank { "все покупки" }} → ${catById[r.categoryId]?.name ?: "категория удалена"}"
        } + (m?.let { mm ->
            knRules.filter { it.merchantId == mm.id && !it.deleted }.map { r ->
                "${RuleScope.label(r.scope)} → ${catById[r.categoryId]?.name ?: "категория удалена"}" + if (!r.active) " (выключено)" else ""
            }
        } ?: emptyList())
        val al = m?.let { mm -> aliases.filter { it.merchantId == mm.id && !it.deleted }.map { it.alias } }.orEmpty() + l.map { it.store }
        return StoreCard(key, m?.name ?: l.firstOrNull()?.store ?: key, m, al.distinct().filter { it != (m?.name ?: l.firstOrNull()?.store) },
            m?.businessType, l.size,
            l.groupBy { it.currency }.mapValues { e -> r2(e.value.sumOf { it.total }) },
            l.groupBy { it.currency }.mapValues { e -> r2(e.value.sumOf { it.total } / e.value.size) },
            l.minOfOrNull { it.date } ?: 0, l.maxOfOrNull { it.date } ?: 0, top, categories, rules.distinct(), l)
    }

    private fun r2(v: Double) = Math.round(v * 100) / 100.0
}
