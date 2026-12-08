package com.kurmashev.moneta.knowledge

import com.kurmashev.moneta.data.AppDb
import com.kurmashev.moneta.receipt.Merchants
import com.kurmashev.moneta.receipt.ReceiptAi
import org.json.JSONObject

/*
 * ZENI 1.7.x — накопление знаний после сохранения чека (ZENI-INTELLIGENCE.md §6, §7, §14.7).
 * Вызывается ПОСЛЕ того, как финансовое ядро сохранило операции, отдельной транзакцией: ошибка здесь не влияет на деньги.
 * - продавец: найденный профиль или новый (название — напечатано, тип/место — предположение);
 * - товар каждой позиции: найденный, выбранный владельцем при неоднозначности или новый — с исходной строкой чека;
 * - новые написания товара и продавца;
 * - в позициях чека (itemsJson) — productId; исходный ответ Gemini (resultJson) не трогается;
 * - правила — только по явному выбору владельца области («только эта покупка» правил не создаёт);
 *   правило с тем же условием обновляется, а не дублируется. На прошлые операции правила не влияют.
 */
object Learning {
    const val PURCHASE = "PURCHASE"

    /** Выбор владельца по позиции: область применения новой категории */
    data class Decision(val index: Int, val scope: String, val categoryId: String, val subcategoryId: String? = null)

    /** При неоднозначном совпадении: какой это товар (null — новый товар) */
    data class ProductChoice(val index: Int, val productId: String?)

    data class Report(var merchantCreated: Boolean = false, var productsCreated: Int = 0, var productsLinked: Int = 0,
                      var aliasesAdded: Int = 0, var rulesCreated: Int = 0, var rulesUpdated: Int = 0, val skipped: MutableList<String> = ArrayList())

    private fun factsFor(fields: List<String>, status: String, src: String, at: Long): String {
        val f = JSONObject(); fields.forEach { f.put(it, JSONObject().put("status", status).put("src", src).put("at", at)) }; return f.toString()
    }

    suspend fun afterSave(
        db: AppDb, receiptId: String, merchant: SmartClassifier.MerchantHint,
        hints: List<Pair<com.kurmashev.moneta.receipt.ReceiptItem, SmartClassifier.Hint>>,
        decisions: List<Decision>, choices: List<ProductChoice>
    ): Report {
        val rep = Report()
        val kn = db.kn()
        val repo = Knowledge.repo(db)
        val dao = db.dao()
        val r = dao.receipt(receiptId) ?: return rep
        val now = System.currentTimeMillis()
        val name = merchant.name.ifBlank { r.store }

        // ---- продавец ----
        var m: KnMerchant? = merchant.id?.let { kn.merchant(it) }?.takeIf { !it.deleted }   // 1.7.1: выбран владельцем
        // общее слово («Кафе», «Чек») или повреждённое написание — не продавец: профиль не создаётся
        if (m == null && Merchants.norm(name).isNotEmpty() && !MerchantName.isGeneric(name) && !MerchantName.damaged(name)) {
            when (val found = MerchantMatcher.find(kn, MerchantMatcher.Query(name, merchant.country, merchant.city, merchant.address, merchant.legalName))) {
                is MerchantMatcher.Match.Known -> m = found.merchant
                is MerchantMatcher.Match.Ambiguous -> rep.skipped += "продавец «$name»: несколько профилей — не выбран"
                is MerchantMatcher.Match.New -> if (kn.merchantsAll().any { !it.deleted && MerchantName.closeness(name, it.name) >= 0.6 }) {
                    // MERCHANT-011: похоже на известного продавца (ошибка распознавания) — второй профиль не создаётся без выбора владельца
                    rep.skipped += "продавец «$name»: похож на известного — профиль не создан, выберите продавца в чеке"
                } else {
                    val guessed = listOfNotNull(merchant.country?.let { "country" }, merchant.city?.let { "city" }, merchant.address?.let { "address" },
                        merchant.legalName?.let { "legalName" }, merchant.businessType?.let { "businessType" })
                    val nm = KnMerchant(MerchantMatcher.newId(kn, name), Merchants.display(name), Merchants.norm(name), merchant.legalName, merchant.businessType,
                        merchant.country, merchant.city, merchant.address, status = KnStatus.PRINTED,
                        sourcesJson = KnowledgeRepo.addSource("[]", "receipt", receiptId, now), factsJson = factsFor(guessed, KnStatus.GUESS, "gemini", now),
                        firstSeen = r.date, updatedAt = now)
                    repo.saveMerchant(null, nm, "system"); m = nm; rep.merchantCreated = true
                }
            }
        }
        m?.let { mm ->
            val norm = Merchants.norm(name)
            if (norm.isNotEmpty() && !MerchantName.isGeneric(name) && kn.merchantAliases(norm).none { it.merchantId == mm.id }) {
                repo.addMerchantAlias(KnMerchantAlias(norm, mm.id, name, if (merchant.id != null) KnStatus.USER else KnStatus.PRINTED, now, now), "system"); rep.aliasesAdded++
            }
            // 1.7.1 (MERCHANT-005): исправленное написание и признаки точки
            val res = MerchantIdentity.rememberSpelling(db, mm, merchant.raw?.takeIf { merchant.remember }, merchant.ids, receiptId)
            rep.aliasesAdded += res.second; m = res.first
        }

        // ---- товары позиций ----
        val items = ReceiptAi.itemsFromJson(r.itemsJson).toMutableList()
        val productOf = HashMap<Int, KnProduct>()
        items.forEachIndexed { i, item ->
            val h = SmartClassifier.hintFor(item, hints)
            val raw = item.raw ?: h?.raw
            val spelling = raw ?: item.name
            if (spelling.isBlank()) return@forEachIndexed
            val choice = choices.firstOrNull { it.index == i }
            var p: KnProduct? = item.productId?.let { kn.product(it) }?.takeIf { !it.deleted }
            if (p == null && choice != null && choice.productId != null) p = kn.product(choice.productId)?.takeIf { !it.deleted }
            if (p == null && choice == null) {
                val ms = KnText.measures(spelling)
                when (val f = ProductMatcher.find(kn, ProductMatcher.Query(spelling, m?.id, h?.barcode, h?.article, h?.brand, h?.model, h?.variant,
                    KnText.Measures(ms.massG ?: h?.massG, ms.volumeMl ?: h?.volumeMl, ms.packCount ?: h?.packCount)))) {
                    is ProductMatcher.Match.Known -> p = f.product
                    is ProductMatcher.Match.Ambiguous -> { rep.skipped += "«$spelling»: неоднозначное совпадение — не связано"; return@forEachIndexed }
                    ProductMatcher.Match.New -> {}
                }
            }
            if (p == null) {
                // новый товар: исходная строка — напечатано в чеке; характеристики — по основанию Gemini; тип и группа — предположение
                val ms = KnText.measures(spelling)
                val printed = raw != null && h?.basis != "inferred"
                val attrStatus = if (printed) KnStatus.PRINTED else KnStatus.GUESS
                val attrs = listOfNotNull(h?.brand?.let { "brand" }, h?.model?.let { "model" }, h?.variant?.let { "variant" },
                    (ms.massG ?: h?.massG)?.let { "massG" }, (ms.volumeMl ?: h?.volumeMl)?.let { "volumeMl" }, (ms.packCount ?: h?.packCount)?.let { "packCount" },
                    h?.barcode?.let { "barcode" }, h?.article?.let { "article" }, h?.packSize?.let { "packSize" }, h?.unit?.let { "unit" })
                val facts = JSONObject(factsFor(attrs, attrStatus, "receipt", now))
                // назначение, тип и группа — всегда предположение Gemini, не подтверждённый факт
                listOfNotNull(h?.productType?.let { "productType" }, h?.taxonId?.let { "taxonId" }, h?.purpose?.let { "purpose" }).forEach {
                    facts.put(it, JSONObject().put("status", KnStatus.GUESS).put("src", "gemini").put("at", now))
                }
                // 1.7.1 (требование B): производитель — без отдельного столбца (без миграции Room), значением в фактах
                h?.manufacturer?.let { facts.put("manufacturer", JSONObject().put("value", it).put("status", attrStatus).put("src", "receipt").put("at", now)) }
                val taxon = h?.taxonId?.takeIf { kn.taxon(it)?.deleted == false }
                p = KnProduct(KnowledgeRepo.newId("p-"), spelling, KnText.norm(spelling), nameUser = item.name.takeIf { it != spelling },
                    brand = h?.brand, model = h?.model, article = h?.article, articleScope = if (h?.article != null) (h.brand ?: m?.id) else null,
                    barcode = h?.barcode, productType = h?.productType, purpose = h?.purpose, taxonId = taxon, variant = h?.variant,
                    massG = ms.massG ?: h?.massG, volumeMl = ms.volumeMl ?: h?.volumeMl, packCount = ms.packCount ?: h?.packCount,
                    packSize = h?.packSize, unit = h?.unit,
                    status = if (raw == null) KnStatus.USER else attrStatus,
                    sourcesJson = KnowledgeRepo.addSource("[]", if (raw == null) "user" else "receipt", receiptId, now),
                    factsJson = facts.toString(), createdAt = now, updatedAt = now)
                repo.saveProduct(null, p, "system"); rep.productsCreated++
            } else rep.productsLinked++
            val prod: KnProduct = p
            val norm = KnText.norm(spelling)
            val mid = m?.id ?: ""
            if (kn.productAliases(norm).none { it.productId == prod.id && it.merchantId == mid }) {
                repo.addProductAlias(KnProductAlias(norm, mid, prod.id, spelling, if (raw != null) KnStatus.PRINTED else KnStatus.USER, now, now), "system")
                rep.aliasesAdded++
            }
            productOf[i] = prod
            items[i] = item.copy(raw = raw, productId = prod.id)
        }
        // связь позиций с товарами — в рабочем списке позиций; resultJson не меняется
        db.dao().upsertReceipt(r.copy(itemsJson = ReceiptAi.itemsToJson(items), updatedAt = System.currentTimeMillis()))

        // ---- правила по явному выбору владельца ----
        val live = dao.categoriesOnce().map { it.id }.toHashSet()
        for (d in decisions) {
            if (d.scope == PURCHASE) continue
            val p = productOf[d.index]
            val subject = RuleEngine.Subject(p?.id, p?.productType, p?.taxonId, m?.id)
            val rule = RuleEngine.newRule(d.scope, subject, d.categoryId, d.subcategoryId)
            val invalid = RuleEngine.validate(rule) { it in live }
            if (invalid != null) { rep.skipped += "правило «${RuleScope.label(d.scope)}»: $invalid"; continue }
            val same = kn.rulesAll().firstOrNull { x -> !x.deleted && x.scope == rule.scope && x.productId == rule.productId &&
                x.productType == rule.productType && x.taxonId == rule.taxonId && x.merchantId == rule.merchantId }
            if (same != null) {
                if (same.categoryId != rule.categoryId || same.subcategoryId != rule.subcategoryId || !same.active || !same.confirmed) {
                    repo.saveRule(same, same.copy(categoryId = rule.categoryId, subcategoryId = rule.subcategoryId, active = true, confirmed = true, updatedAt = now), "user")
                    rep.rulesUpdated++
                }
            } else { repo.saveRule(null, rule, "user"); rep.rulesCreated++ }
        }
        return rep
    }
}
