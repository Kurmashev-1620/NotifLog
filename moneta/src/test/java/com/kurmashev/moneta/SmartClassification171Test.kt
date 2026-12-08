package com.kurmashev.moneta

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.testing.WorkManagerTestInitHelper
import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.knowledge.*
import com.kurmashev.moneta.knowledge.SmartClassifier.Basis
import com.kurmashev.moneta.knowledge.SmartClassifier.CategoryStatus
import com.kurmashev.moneta.knowledge.SmartClassifier.ProductStatus
import com.kurmashev.moneta.knowledge.SmartClassifier.SubMode
import com.kurmashev.moneta.receipt.Currency
import com.kurmashev.moneta.receipt.ReceiptAi
import com.kurmashev.moneta.receipt.ReceiptItem
import com.kurmashev.moneta.receipt.ReceiptMath
import com.kurmashev.moneta.receipt.ReceiptMath.Doc
import com.kurmashev.moneta.receipt.ReceiptMath.ItemMoney
import com.kurmashev.moneta.receipt.ReceiptMath.Status
import com.kurmashev.moneta.receipt.ReceiptPlan
import com.kurmashev.moneta.receipt.RecognitionLog
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * ZENI 1.7.1 — скидки, налоги, сервисный сбор и округление; проверка ответа Gemini (валюта, числа, характеристики);
 * характеристики товара; режимы подкатегорий; классификация по товарам той же группы; основания выбора;
 * счётчики, фильтры и групповое подтверждение экрана проверки; фактическая диагностика запросов; целостность базы знаний.
 * Все товары, чеки и суммы — тестовые.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SmartClassification171Test {
    private lateinit var ctx: Context
    private val db get() = MonetaApp.instance.db
    private val dao get() = MonetaApp.dao

    @Before fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        WorkManagerTestInitHelper.initializeTestWorkManager(ctx)
        MonetaApp.instance.prefs.baseCurrency = "BDT"
        runBlocking { Taxonomy.ensureSeed(db.kn()) }
    }

    private fun im(sum: Double, po: Double? = null, disc: Double? = null, qty: Double = 1.0) = ItemMoney(sum, qty, sum / qty, po, disc)

    // ---------------- A. скидки, налоги, итог ----------------

    @Test fun discountInItemSum_andCheckDiscountEqualsItemDiscounts_notSubtractedTwice() {
        // суммы позиций уже после скидок 10 и 5; «скидка на чек 15» — это те же скидки; к оплате 135
        val c = ReceiptMath.reconcile(Doc(135.0, listOf(im(90.0, disc = 10.0), im(45.0, disc = 5.0)), discountTotal = 15.0))
        assertEquals(Status.OK, c.status)
        assertEquals(listOf(90.0, 45.0), c.chosen.nets)          // суммы позиций не уменьшаются второй раз
        assertEquals(0.0, c.chosen.adjust, 1e-9)                 // скидка на чек второй раз не вычитается
        assertTrue(c.chosen.lines.any { it.contains("второй раз не вычитается") })
    }

    @Test fun itemDiscountNotInSum_byOriginalPrice_isSubtracted() {
        // цена до скидки 100, скидка 10, сумма 100 → сумма напечатана до скидки; итог 135
        val c = ReceiptMath.reconcile(Doc(135.0, listOf(im(100.0, po = 100.0, disc = 10.0), im(50.0, po = 50.0, disc = 5.0)), discountTotal = 15.0))
        assertEquals(Status.OK, c.status)
        assertEquals(listOf(90.0, 45.0), c.chosen.nets)
        assertTrue(c.changesItems(listOf(100.0, 50.0)))
    }

    @Test fun ambiguousDiscountStructure_asksOwner() {
        // без цен до скидки: «скидки уже в суммах + отдельная скидка на чек» и «скидки не вычтены, скидка на чек = они же» дают один итог
        val c = ReceiptMath.reconcile(Doc(135.0, listOf(im(100.0, disc = 10.0), im(50.0, disc = 5.0)), discountTotal = 15.0))
        assertEquals(Status.AMBIGUOUS, c.status)
        assertEquals(2, c.options.size)
        assertTrue(c.options.any { it.nets == listOf(100.0, 50.0) } && c.options.any { it.nets == listOf(90.0, 45.0) })
    }

    @Test fun taxIncluded_notAdded_taxAdded_andServiceCharge_added() {
        val inc = ReceiptMath.reconcile(Doc(118.0, listOf(im(118.0)), taxIncluded = 18.0))
        assertEquals(Status.OK, inc.status); assertEquals(0.0, inc.chosen.adjust, 1e-9)
        val add = ReceiptMath.reconcile(Doc(122.0, listOf(im(60.0), im(40.0)), taxAdded = 12.0, serviceCharge = 10.0))
        assertEquals(Status.OK, add.status); assertEquals(22.0, add.chosen.adjust, 1e-9)
        // распределение: копейка в копейку, детерминированно
        val a1 = ReceiptPlan.allocate(add.chosen.nets, 122.0); val a2 = ReceiptPlan.allocate(add.chosen.nets, 122.0)
        assertEquals(a1, a2); assertEquals(12200L, Math.round(a1.sum() * 100)); assertEquals(listOf(73.2, 48.8), a1)
    }

    @Test fun taxMarkedAddedButAlreadyInPrices_notAddedTwice() {
        val c = ReceiptMath.reconcile(Doc(112.0, listOf(im(112.0)), taxAdded = 12.0))
        assertEquals(Status.OK, c.status); assertEquals(0.0, c.chosen.adjust, 1e-9)
        assertTrue(c.chosen.lines.any { it.contains("уже в ценах") })
    }

    @Test fun rounding_explainsDifference() {
        val c = ReceiptMath.reconcile(Doc(100.0, listOf(im(60.0), im(39.97)), rounding = 0.03))
        assertEquals(Status.OK, c.status)
        assertEquals(0.0, ReceiptMath.rest(100.0, listOf(60.0, 39.97), c.chosen.adjust), 1e-9)
    }

    @Test fun mismatch_showsDifference_nothingChanged() {
        val c = ReceiptMath.reconcile(Doc(95.0, listOf(im(100.0)), discountTotal = 10.0))
        assertEquals(Status.MISMATCH, c.status); assertEquals(5.0, c.diff, 1e-9)
        assertEquals(listOf(100.0), c.chosen.nets)
    }

    @Test fun checkDiscount_distributedToCents_sumEqualsPaid() {
        val nets = listOf(33.33, 33.33, 33.34)
        val c = ReceiptMath.reconcile(Doc(90.0, nets.map { im(it) }, discountTotal = 10.0))
        assertEquals(Status.OK, c.status)
        val a = ReceiptPlan.allocate(c.chosen.nets, 90.0)
        assertEquals(9000L, a.sumOf { Math.round(it * 100) })
        assertEquals(a, ReceiptPlan.allocate(c.chosen.nets, 90.0))
    }

    @Test fun docFromGeminiAnswer_readsDocumentAndItemFields() {
        val json = JSONObject().put("store", "S").put("currency", "THB").put("total", 107.0).put("discount_total", 10.0).put("tax_added", 7.0)
            .put("items", JSONArray(listOf(JSONObject().put("name", "A").put("qty", 1).put("price", 110).put("sum", 110).put("category", "X")
                .put("price_original", 110).put("discount", JSONObject.NULL)))).toString()
        val d = ReceiptMath.doc(json)!!
        assertEquals(10.0, d.discountTotal!!, 1e-9); assertEquals(7.0, d.taxAdded!!, 1e-9); assertNull(d.items[0].discount)
        assertTrue(d.hasExtras)
        assertEquals(Status.OK, ReceiptMath.reconcile(d).status)
    }

    // ---------------- проверка ответа Gemini ----------------

    @Test fun currency_isoOnly_symbolsMapped_unknownEmpty() {
        assertEquals("KZT", Currency.normalize("₸")); assertEquals("KZT", Currency.normalize("kzt")); assertEquals("BDT", Currency.normalize("Tk"))
        assertNull(Currency.normalize("XYZ")); assertNull(Currency.normalize(""))
        fun cur(c: String) = ReceiptAi.parse(JSONObject().put("store", "S").put("currency", c).put("total", 10).put("items", JSONArray()).toString()).currency
        assertEquals("EUR", cur("€")); assertEquals("", cur("TL$"))
        assertTrue(ReceiptMath.validate(JSONObject().put("currency", "TL$").put("total", 10).put("items", JSONArray()).toString())
            .any { it.contains("ISO 4217") })
    }

    @Test fun badNumbers_warned_notFixed() {
        val json = JSONObject().put("currency", "BDT").put("total", 100).put("items", JSONArray(listOf(
            JSONObject().put("name", "A").put("qty", 2).put("price", 30).put("sum", 100).put("category", "X"),
            JSONObject().put("name", "B").put("qty", 1).put("price", 10).put("sum", -5).put("category", "X"),
            JSONObject().put("name", "C").put("qty", "abc").put("price", "y").put("sum", "x").put("category", "X")))).toString()
        val w = ReceiptMath.validate(json)
        assertTrue(w.any { it.contains("«A»") && it.contains("цена × количество") })
        assertTrue(w.any { it.contains("отброшен") })
        val d = ReceiptAi.parse(json)
        assertEquals(listOf("A"), d.items.map { it.name })           // отрицательная и нечисловая — не позиции
        assertEquals(100.0, d.items[0].sum, 1e-9)                   // сумма как напечатана — не исправляется
    }

    @Test fun attributes_printedButNotInRaw_becomeGuess_unitsPerPackNotQty() {
        val i = JSONObject().put("raw", "TEA TREE MASK 19G").put("name", "Маска").put("qty", 3).put("price", 100).put("sum", 300).put("category", "X")
            .put("attrs", JSONObject().put("mass_g", 25).put("units_per_pack", 3).put("manufacturer", "Able C&C").put("purpose", "увлажнение")
                .put("unit", "g").put("pack_size", "19 g").put("basis", "printed"))
        assertEquals(listOf("масса", "штук в упаковке"), ReceiptMath.attrsNotInRaw(i))
        val json = JSONObject().put("store", "S").put("currency", "BDT").put("total", 300).put("items", JSONArray(listOf(i))).toString()
        val h = SmartClassifier.hints(json).single().second
        assertEquals("inferred", h.basis)                            // не найдено в строке — предположение
        assertEquals("Able C&C", h.manufacturer); assertEquals("увлажнение", h.purpose); assertEquals("19 g", h.packSize); assertEquals("g", h.unit)
        assertEquals(3, h.packCount)                                 // штук в упаковке — отдельно от количества покупки
        assertEquals(3.0, ReceiptAi.parse(json).items[0].qty, 1e-9)
        val one = JSONObject(i.toString()).put("attrs", JSONObject().put("units_per_pack", 1).put("basis", "inferred"))
        assertNull(SmartClassifier.hints(JSONObject(json).put("items", JSONArray(listOf(one))).toString()).single().second.packCount)
    }

    // ---------------- D. дерево в запросе ----------------

    @Test fun compactTree_twoLevels_focusDeeper_newTaxonInSchemaPrompt() {
        val t = ReceiptAi.compactTree(Taxonomy.SEED)
        assertEquals(10, t.lines().size)
        assertFalse(t.contains("sheet_mask"))
        assertTrue(ReceiptAi.compactTree(Taxonomy.SEED, setOf("cosmetics")).contains("cosmetics.face.sheet_mask Тканевые маски"))
        // узел перенесли: дерево строится по родителям, а не по коду
        val moved = ReceiptAi.compactTree(Taxonomy.SEED, emptySet(), mapOf("cosmetics.face.sheet_mask" to "home"))
        assertTrue(moved.lines().first { it.startsWith("home ") }.contains("cosmetics.face.sheet_mask"))
        val p = ReceiptAi.prompt(listOf("c-1 | Продукты"))
        assertTrue(p.contains("new_taxon") && p.contains("discount_total") && p.contains("tax_included") && p.contains("units_per_pack"))
        assertTrue(p.length < 9000)
    }

    // ---------------- H. диагностика ----------------

    @Test fun stats_tokensOnlyIfReturned_retriesCounted() {
        val s = ReceiptAi.Stats()
        s.addTokens("""{"candidates":[]}""")
        assertNull(s.tokensIn); assertNull(s.tokensOut)
        s.addTokens("""{"usageMetadata":{"promptTokenCount":1200,"candidatesTokenCount":300}}""")
        assertEquals(1200, s.tokensIn); assertEquals(300, s.tokensOut)
        s.requests = 2; s.retries = 1
        val e1 = RecognitionLog.addRun(RecognitionLog.Entry(), s, "m", 1)
        assertEquals(2, e1.requests); assertEquals(1, e1.retries)
        s.trail += "m: 503"; s.trail += "m: ok"
        assertEquals("m: 503 → m: ok", RecognitionLog.addRun(RecognitionLog.Entry(), s, "m", 1).trail)
        val s2 = ReceiptAi.Stats().apply { requests = 1 }
        val e2 = RecognitionLog.addRun(e1, s2, "m", 2)
        assertEquals(3, e2.requests); assertEquals(2, e2.retries); assertEquals(1200, e2.tokensIn)   // повторный запуск — тоже повтор
        RecognitionLog.recordRun(ctx, "r-test", s2, "m"); RecognitionLog.recordClassification(ctx, "r-test", 2, 1, 1, 0)
        val g = RecognitionLog.get(ctx, "r-test")!!
        assertEquals(1, g.requests); assertEquals(2, g.known); assertNull(g.tokensIn)
    }

    // ---------------- C. подкатегории ----------------

    @Test fun subMode_default_migration_andSuggestions() = runBlocking {
        val p = MonetaApp.instance.prefs
        p.merchantSub = false
        assertEquals("NONE", p.subMode)
        p.subMode = "MERCHANT"; assertTrue(p.merchantSub)
        val root = CategoryEntity(name = "Косметика", type = OpType.EXPENSE, icon = "beauty", color = 0)
        val masks = CategoryEntity(name = "Тканевые маски", type = OpType.EXPENSE, icon = "beauty", color = 0, parentId = root.id)
        val h = SmartClassifier.Hint(subcategory = "тканевые  маски")
        assertEquals(masks.id, SmartClassifier.subSuggestion(SubMode.TYPE, root, h, null, listOf(root, masks))!!.existing!!.id)
        val nw = SmartClassifier.subSuggestion(SubMode.ASK, root, SmartClassifier.Hint(), "Уход за лицом", listOf(root))!!
        assertNull(nw.existing); assertEquals("Уход за лицом", nw.name)     // новая — только предложение
        listOf(SubMode.MERCHANT, SubMode.RULES, SubMode.NONE).forEach { assertNull(SmartClassifier.subSuggestion(it, root, h, "x", listOf(root, masks))) }
    }

    // ---------------- E, F. товары той же группы, основания ----------------

    private suspend fun linked(store: String, cat: CategoryEntity, products: List<KnProduct>) {
        val acc = dao.allAccountsOnce().firstOrNull() ?: AccountEntity(name = "City Bank", currency = "BDT").also { dao.upsertAccount(it) }
        val items = products.map { p ->
            val op = OperationEntity(type = OpType.EXPENSE, amount = 10.0, currency = "BDT", amountBase = 10.0, accountId = acc.id, categoryId = cat.id,
                date = System.currentTimeMillis(), source = Source.RECEIPT)
            dao.upsertOperation(op)
            ReceiptItem(p.rawName, 1.0, 10.0, 10.0, cat.name, op.id, p.rawName, p.id)
        }
        dao.upsertReceipt(ReceiptEntity(date = System.currentTimeMillis(), store = store, total = 10.0 * items.size, currency = "BDT", accountId = acc.id,
            imagePath = "", itemsJson = ReceiptAi.itemsToJson(items), status = ReceiptStatus.CONFIRMED))
    }

    private fun prod(raw: String, taxon: String) = KnProduct("p-" + raw.hashCode(), raw, KnText.norm(raw), taxonId = taxon, status = KnStatus.PRINTED)

    @Test fun similarProducts_suggestion_needsTwo_conflictIsAmbiguous_basisLabels() = runBlocking {
        listOf("Косметика" to "beauty", "Подарки" to "gift").forEach { (n, i) ->
            if (dao.categoriesOnce().none { it.name == n }) dao.upsertCategory(CategoryEntity(name = n, type = OpType.EXPENSE, icon = i, color = 0))
        }
        val cats = dao.categoriesOnce()
        val beauty = cats.first { it.name == "Косметика" }; val gifts = cats.first { it.name == "Подарки" }
        val repo = Knowledge.repo(db)
        val a = prod("MASK A 20G", "cosmetics.face.sheet_mask"); val b = prod("MASK B 20G", "cosmetics.face.sheet_mask")
        val h1 = prod("HAIR OIL 50ML", "cosmetics.hair")
        listOf(a, b, h1).forEach { repo.saveProduct(null, it, "system") }
        linked("SHOP", beauty, listOf(a, b, h1))
        val pc = SmartClassifier.productCategories(db, cats.associateBy { it.id })
        val all = db.kn().productsAll()
        // два товара группы в «Косметике» → предложение; один товар группы — недостаточно
        assertTrue(SmartClassifier.groupVote("cosmetics.face.sheet_mask", null, all, pc) is SmartClassifier.GroupVote.Agree)
        assertTrue(SmartClassifier.groupVote("cosmetics.hair", null, all, pc) is SmartClassifier.GroupVote.None)
        // товар этой же группы уже в «Подарках» → неоднозначно, без автоматического выбора
        val c = prod("MASK C 20G", "cosmetics.face.sheet_mask"); repo.saveProduct(null, c, "system"); linked("SHOP2", gifts, listOf(c))
        val pc2 = SmartClassifier.productCategories(db, dao.categoriesOnce().associateBy { it.id })
        val v = SmartClassifier.groupVote("cosmetics.face.sheet_mask", "none", db.kn().productsAll(), pc2)
        assertTrue(v is SmartClassifier.GroupVote.Conflict)

        // классификация новой маски: группа в разных категориях → нужно решение; основания — понятные подписи
        val json = JSONObject().put("store", "NEW SHOP").put("currency", "BDT").put("total", 50).put("items", JSONArray(listOf(
            JSONObject().put("raw", "MASK D 20G").put("name", "Маска D").put("qty", 1).put("price", 50).put("sum", 50).put("category", "Другое")
                .put("category_id", JSONObject.NULL).put("taxon_id", "cosmetics.face.sheet_mask")))).toString()
        val d = ReceiptAi.parse(json)
        val res = SmartClassifier.classify(db, "NEW SHOP", d.items, SmartClassifier.hints(json), SmartClassifier.MerchantHint("NEW SHOP"), dao.categoriesOnce())
        assertEquals("group-conflict", res[0].source); assertEquals(CategoryStatus.CONFIRM, res[0].categoryStatus)
        assertTrue(res[0].group.size == 2 && res[0].why.contains("разных категориях"))
        assertFalse(res[0].auto)

        // правило владельца сильнее группы; подпись — «По вашему правилу от <дата>»
        val rule = RuleEngine.newRule(RuleScope.TAXON, RuleEngine.Subject(taxonId = "cosmetics.face.sheet_mask"), beauty.id)
        repo.saveRule(null, rule, "user")
        val res2 = SmartClassifier.classify(db, "NEW SHOP", d.items, SmartClassifier.hints(json), SmartClassifier.MerchantHint("NEW SHOP"), dao.categoriesOnce())
        assertEquals(Basis.RULE, res2[0].basis); assertTrue(res2[0].basisText.startsWith("По вашему правилу от "))
        assertEquals("Ранее выбранная категория этого товара", Basis.HISTORY.label)
        assertEquals("Как другие товары этой группы", Basis.GROUP.label)
        assertEquals("По информации о продавце", Basis.MERCHANT.label)
        assertEquals("Предложение Gemini", Basis.GEMINI.label)
        assertEquals("Выбрано вручную", Basis.MANUAL.label)
    }

    @Test fun merchantInfo_usedOnlyWhenNothingElse() = runBlocking {
        if (dao.categoriesOnce().none { it.name == "Продукты" }) dao.upsertCategory(CategoryEntity(name = "Продукты", type = OpType.EXPENSE, icon = "cart", color = 0))
        val food = dao.categoriesOnce().first { it.name == "Продукты" }
        val json = JSONObject().put("store", "KC BAZAR").put("currency", "BDT").put("total", 30).put("items", JSONArray(listOf(
            JSONObject().put("raw", "ITEM X").put("name", "X").put("qty", 1).put("price", 30).put("sum", 30).put("category", "—").put("category_id", JSONObject.NULL)))).toString()
        val d = ReceiptAi.parse(json)
        val res = SmartClassifier.classify(db, "KC BAZAR", d.items, SmartClassifier.hints(json), SmartClassifier.MerchantHint("KC BAZAR"), dao.categoriesOnce(), food.id)
        assertEquals(Basis.MERCHANT, res[0].basis); assertEquals("Продукты", res[0].category!!.name); assertFalse(res[0].auto)
    }

    // ---------------- G. экран проверки ----------------

    @Test fun reviewCounters_filters_bulkConfirm() {
        val cat = CategoryEntity(name = "Косметика", type = OpType.EXPENSE, icon = "beauty", color = 0)
        fun r(ps: ProductStatus, cs: CategoryStatus, src: String, c: CategoryEntity? = cat, b: Basis = Basis.GEMINI) =
            SmartClassifier.Result(ps, cs, category = c, source = src, basis = b)
        val e = listOf(
            "a" to r(ProductStatus.KNOWN, CategoryStatus.KNOWN, "rule", b = Basis.RULE),
            "b" to r(ProductStatus.NEW, CategoryStatus.KNOWN, "gemini"),
            "c" to r(ProductStatus.NEW, CategoryStatus.KNOWN, "gemini"),
            "d" to r(ProductStatus.AMBIGUOUS, CategoryStatus.CONFIRM, "none", null, Basis.NONE),
            "e" to r(ProductStatus.NEW, CategoryStatus.PROPOSED, "proposal", null))
        val c = ReviewLogic.counts(e.map { it.second to (it.first == "e") })
        assertEquals(1, c.known); assertEquals(3, c.new); assertEquals(1, c.ambiguous); assertEquals(1, c.decide); assertEquals(1, c.byRule)
        assertEquals(listOf("a"), e.filter { ReviewLogic.matches(ReviewLogic.Filter.KNOWN, it.second, false) }.map { it.first })
        assertEquals(listOf("d"), e.filter { ReviewLogic.matches(ReviewLogic.Filter.CHECK, it.second, it.first == "e") }.map { it.first })
        val bulk = ReviewLogic.bulk(e, emptySet())
        assertEquals(1, bulk.size); assertEquals(listOf("b", "c"), bulk[0].keys)         // правило не требует подтверждения
        assertTrue(ReviewLogic.bulk(e, setOf("b")).isEmpty())                           // одно предложение — без группы
    }

    // ---------------- §30. целостность базы знаний ----------------

    @Test fun knowledgeIntegrity_emptyIsNotError_brokenLinksReported_nothingChanged() = runBlocking {
        val empty = KnIntegrity.counts(emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList())
        assertTrue(empty.empty)
        assertTrue(KnIntegrity.check(emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList())
            .all { it.level == KnIntegrity.Level.OK })
        val p = KnProduct("p1", "MILK", "milk", taxonId = "nope")
        val alias = KnProductAlias("ghost", "", "p-missing", "GHOST")
        val t1 = KnTaxon("x", "y", "X"); val t2 = KnTaxon("y", "x", "Y")
        val rule = KnRule("r1", RuleScope.PRODUCT, productId = "p-missing", categoryId = "c-missing", active = true, confirmed = true)
        val issues = KnIntegrity.check(listOf(p), emptyList(), listOf(rule), listOf(t1, t2), listOf(alias), emptyList(), emptyList(), emptyList())
            .associateBy { it.code }
        assertEquals(1, issues["ptaxon"]!!.count); assertEquals(1, issues["palias"]!!.count)
        assertEquals(KnIntegrity.Level.ERROR, issues["taxon-tree"]!!.level)
        assertEquals(1, issues["rule-cat"]!!.count); assertEquals(1, issues["rule-subject"]!!.count)
    }
}
