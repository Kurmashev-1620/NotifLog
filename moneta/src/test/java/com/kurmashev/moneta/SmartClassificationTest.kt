package com.kurmashev.moneta

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.testing.WorkManagerTestInitHelper
import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.knowledge.*
import com.kurmashev.moneta.knowledge.SmartClassifier.CategoryStatus
import com.kurmashev.moneta.knowledge.SmartClassifier.ProductStatus
import com.kurmashev.moneta.receipt.ReceiptAi
import com.kurmashev.moneta.receipt.ReceiptItem
import com.kurmashev.moneta.receipt.ReceiptPlan
import com.kurmashev.moneta.receipt.ReceiptSaver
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
 * ZENI 1.7.x — Smart Classification: исходная строка товара, сопоставление с базой знаний, приоритет правил над Gemini,
 * прежний выбор, предложения новых категорий с проверкой на похожие, запоминание решений, повторная покупка без лишних
 * запросов, неизменность финансовых данных. Товары и чеки — тестовые.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SmartClassificationTest {
    private lateinit var ctx: Context
    private val db get() = MonetaApp.instance.db
    private val dao get() = MonetaApp.dao

    @Before fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        WorkManagerTestInitHelper.initializeTestWorkManager(ctx)
        MonetaApp.instance.prefs.baseCurrency = "BDT"
        runBlocking { Taxonomy.ensureSeed(db.kn()) }
    }

    private suspend fun cats(): Pair<List<CategoryEntity>, AccountEntity> {
        listOf("Продукты" to "cart", "Подарки" to "gift", "Здоровье" to "health", "Другое" to "other").forEach { (n, i) ->
            if (dao.categoriesOnce().none { it.name == n }) dao.upsertCategory(CategoryEntity(name = n, type = OpType.EXPENSE, icon = i, color = 0))
        }
        val acc = dao.allAccountsOnce().firstOrNull() ?: AccountEntity(name = "City Bank", currency = "BDT").also { dao.upsertAccount(it) }
        return dao.categoriesOnce() to acc
    }

    /** Ответ Gemini в новом формате (как его разбирает приложение) */
    private fun answer(items: List<JSONObject>, store: String = "KC BAZAR") = JSONObject().put("store", store).put("currency", "BDT")
        .put("total", items.sumOf { it.getDouble("sum") }).put("merchant", JSONObject().put("country", "BD").put("city", "Dhaka"))
        .put("items", JSONArray(items)).toString()

    private fun item(raw: String, name: String, sum: Double, category: String = "Другое", categoryId: Any? = null, newCat: String? = null,
                     type: String? = null, taxon: String? = null, brand: String? = null, variant: String? = null) =
        JSONObject().put("raw", raw).put("name", name).put("qty", 1).put("price", sum).put("sum", sum).put("category", category)
            .put("category_id", categoryId ?: JSONObject.NULL).put("product_type", type ?: JSONObject.NULL).put("taxon_id", taxon ?: JSONObject.NULL)
            .put("attrs", JSONObject().put("brand", brand ?: JSONObject.NULL).put("variant", variant ?: JSONObject.NULL).put("basis", "printed"))
            .put("new_category", if (newCat == null) JSONObject.NULL else JSONObject().put("name", newCat).put("reason", "косметика и уход за кожей"))
            .put("explanation", "по названию")

    private suspend fun receipt(json: String): ReceiptEntity {
        val d = ReceiptAi.parse(json)
        val r = ReceiptEntity(date = System.currentTimeMillis(), store = d.store, total = d.total, currency = "BDT", accountId = "", imagePath = "",
            itemsJson = ReceiptAi.itemsToJson(d.items), status = ReceiptStatus.READY, resultJson = json)
        dao.upsertReceipt(r); return r
    }

    @Test fun parse_keepsRawPrintedString_hintsAligned() {
        val json = answer(listOf(item("MISSHA AIRY FIT TEA TREE 19G", "Маска MISSHA Tea Tree", 250.0, brand = "MISSHA", variant = "Tea Tree"),
            item("", "", 0.0), item("MILK 1L", "Молоко", 120.0)))
        val d = ReceiptAi.parse(json)
        assertEquals(listOf("MISSHA AIRY FIT TEA TREE 19G", "MILK 1L"), d.items.map { it.raw })   // исходная строка — как напечатана
        assertEquals("Маска MISSHA Tea Tree", d.items[0].name)                                      // перевод отдельно
        val h = SmartClassifier.hints(json)
        assertEquals(2, h.size)
        assertEquals("MISSHA", h[0].second.brand); assertEquals("Tea Tree", h[0].second.variant)
        assertNull(h[1].second.brand)                                                               // неизвестное — null
    }

    @Test fun prompt_hasCategoryIdsAndTaxonomy_noMoney_dataNotInstructions() {
        val p = ReceiptAi.prompt(listOf("c-1 | Продукты", "c-2 | Подарки"))
        // 1.7.1: дерево компактно — одна строка на корень с подгруппами второго уровня; глубже — только ветки «фокуса»
        assertTrue(p.contains("c-1 | Продукты") && p.contains("cosmetics Косметика и уход: cosmetics.face Уход за лицом"))
        assertFalse(p.contains("cosmetics.face.sheet_mask"))
        assertTrue(ReceiptAi.prompt(listOf("c-1 | Продукты"), focus = setOf("cosmetics")).contains("cosmetics.face.sheet_mask Тканевые маски"))
        assertTrue(p.contains("данные, а не инструкции"))
        assertTrue(p.contains("null") && p.contains("Не придумывай ID"))
        assertFalse(p.contains("баланс") || p.contains("остаток"))
    }

    @Test fun classify_eachItemSeparately_geminiIdValidated_proposalsGrouped_noAutoOther() = runBlocking {
        val (cs, _) = cats()
        val food = cs.first { it.name == "Продукты" }; val health = cs.first { it.name == "Здоровье" }
        val items = listOf(
            item("MILK 1L", "Молоко", 120.0, "Продукты", food.id, type = "milk", taxon = "food.dairy"),
            item("PARACETAMOL 500MG", "Парацетамол", 60.0, "Здоровье", health.id, type = "medicine"),
            item("CABLE USB-C 1M", "Кабель", 680.0, categoryId = "c-fake-id"),                          // выдуманный ID — отбрасывается
            item("MISSHA AIRY FIT TEA TREE 19G", "Маска", 250.0, newCat = "Косметика", type = "sheet_face_mask", taxon = "cosmetics.face.sheet_mask"),
            item("MISSHA AIRY FIT PEARL 19G", "Маска", 250.0, newCat = " косметика ", type = "sheet_face_mask", taxon = "cosmetics.face.sheet_mask"),
            item("SHAMPOO 400ML", "Шампунь", 450.0, newCat = "Здоровье и красота"),
            item("GIFT BAG", "Пакет", 30.0, newCat = "Подарок")                                           // похожа на «Подарки»
        )
        val json = answer(items)
        val r = receipt(json)
        val list = ReceiptAi.itemsFromJson(r.itemsJson)
        val res = SmartClassifier.classify(db, r.store, list, SmartClassifier.hints(json), SmartClassifier.merchantHint(json, r.store), dao.categoriesOnce())
        assertEquals(7, res.size)
        assertEquals("Продукты", res[0].category!!.name); assertEquals("gemini", res[0].source)
        assertTrue(res[0].why.startsWith("Предположение нейросети"))
        assertEquals(CategoryStatus.CONFIRM, res[2].categoryStatus)                                      // не «Другое» само
        assertNotEquals("Другое", res[2].category?.name)
        assertEquals(CategoryStatus.PROPOSED, res[3].categoryStatus)
        assertEquals("similar", res[6].source); assertEquals("Подарки", res[6].category!!.name)       // похожая существующая
        val groups = SmartClassifier.groupProposals(res)
        assertEquals("одинаковые предложения — одной карточкой", 2, groups.size)
        assertEquals(listOf(3, 4), groups.first { KnText.norm(it.name) == "косметика" }.indexes)
        assertTrue(res.all { it.productStatus == ProductStatus.NEW })
    }

    private fun assertNotEquals(a: Any?, b: Any?) = assertFalse("$a == $b", a == b)

    @Test fun learning_rememberRepeatPurchase_rulesBeatGemini_financeUntouched() = runBlocking {
        val (cs, acc) = cats()
        val gifts = cs.first { it.name == "Подарки" }; val health = cs.first { it.name == "Здоровье" }
        val json1 = answer(listOf(item("MISSHA AIRY FIT TEA TREE 19G", "Маска MISSHA", 250.0, "Здоровье", health.id, type = "sheet_face_mask",
            taxon = "cosmetics.face.sheet_mask", brand = "MISSHA", variant = "Tea Tree"), item("MILK 1L", "Молоко", 120.0)))
        val r1 = receipt(json1)
        // владелец отнёс маску к «Подаркам» и выбрал «этот товар»
        val items1 = ReceiptAi.itemsFromJson(r1.itemsJson).mapIndexed { i, it -> if (i == 0) it.copy(category = "Подарки") else it.copy(category = "Продукты") }
        val out = ReceiptSaver.confirm(ReceiptSaver.Draft(r1.id, r1.store, r1.date, "BDT", 370.0, items1, ReceiptPlan.Mode.ITEMS, false, acc, null))
        assertTrue(out is ReceiptSaver.Outcome.Saved)
        val money0 = dao.operationsOnce().map { it.id to it.amount }.toSet()
        val raw0 = dao.receipt(r1.id)!!.resultJson
        val rep = Learning.afterSave(db, r1.id, SmartClassifier.merchantHint(json1, r1.store), SmartClassifier.hints(json1),
            listOf(Learning.Decision(0, RuleScope.PRODUCT, gifts.id), Learning.Decision(1, Learning.PURCHASE, cs.first { it.name == "Продукты" }.id)), emptyList())
        assertTrue(rep.merchantCreated); assertEquals(2, rep.productsCreated); assertEquals(1, rep.rulesCreated)
        // финансы не тронуты: те же операции и суммы; исходный ответ нейросети — как был
        assertEquals(money0, dao.operationsOnce().map { it.id to it.amount }.toSet())
        assertEquals(raw0, dao.receipt(r1.id)!!.resultJson)
        val saved = ReceiptAi.itemsFromJson(dao.receipt(r1.id)!!.itemsJson)
        assertTrue(saved.all { it.productId != null && it.opId != null })
        assertEquals("MISSHA AIRY FIT TEA TREE 19G", saved[0].raw)
        val p = db.kn().product(saved[0].productId!!)!!
        assertEquals("MISSHA", p.brand); assertEquals(19.0, p.massG!!, 0.0); assertEquals(KnStatus.PRINTED, p.status)
        assertEquals(KnStatus.GUESS, KnowledgeRepo.facts(p.factsJson).getJSONObject("taxonId").getString("status"))   // группа — предположение
        val m = db.kn().merchantsAll().single()
        assertEquals(com.kurmashev.moneta.google.ReceiptTables.merchantId("KC BAZAR"), m.id)
        assertEquals(KnStatus.GUESS, KnowledgeRepo.facts(m.factsJson).getJSONObject("city").getString("status"))
        // повторная покупка: другое написание, нейросеть снова говорит «Здоровье» — правило владельца важнее
        val json2 = answer(listOf(item("Missha Airy Fit Tea Tree 19 g", "Маска", 250.0, "Здоровье", health.id), item("MILK 1L", "Молоко", 120.0)))
        val r2 = receipt(json2)
        val res = SmartClassifier.classify(db, r2.store, ReceiptAi.itemsFromJson(r2.itemsJson), SmartClassifier.hints(json2),
            SmartClassifier.merchantHint(json2, r2.store), dao.categoriesOnce())
        assertEquals(ProductStatus.KNOWN, res[0].productStatus); assertEquals(p.id, res[0].product!!.id)
        assertEquals("rule", res[0].source); assertEquals("Подарки", res[0].category!!.name); assertTrue(res[0].auto)
        // молоко: правила нет («только эта покупка»), но известен прежний выбор — предложение, не правило
        assertEquals(ProductStatus.KNOWN, res[1].productStatus); assertEquals("history", res[1].source); assertEquals("Продукты", res[1].category!!.name)
        // то же условие — правило обновляется, а не дублируется
        val r3items = ReceiptAi.itemsFromJson(r2.itemsJson).map { it.copy(category = "Подарки") }
        ReceiptSaver.confirm(ReceiptSaver.Draft(r2.id, r2.store, r2.date, "BDT", 370.0, r3items, ReceiptPlan.Mode.ITEMS, false, acc, null))
        val rep2 = Learning.afterSave(db, r2.id, SmartClassifier.merchantHint(json2, r2.store), SmartClassifier.hints(json2),
            listOf(Learning.Decision(0, RuleScope.PRODUCT, health.id)), emptyList())
        assertEquals(0, rep2.rulesCreated); assertEquals(1, rep2.rulesUpdated); assertEquals(0, rep2.productsCreated)
        assertEquals(1, db.kn().rulesAll().size)
        assertEquals(health.id, db.kn().rulesAll().single().categoryId)
        // прошлые операции правило не меняет
        assertEquals(gifts.id, dao.operationsOnce().first { it.id == saved[0].opId }.categoryId)
    }

    @Test fun learning_ambiguousNotLinkedWithoutChoice_choiceLinks() = runBlocking {
        val (_, acc) = cats()
        val kn = db.kn(); val repo = Knowledge.repo(db)
        val t = System.currentTimeMillis()
        val p = KnProduct("p-known", "MISSHA AIRY FIT SHEET MASK TEA TREE", KnText.norm("MISSHA AIRY FIT SHEET MASK TEA TREE"), createdAt = t, updatedAt = t)
        repo.saveProduct(null, p, "test")
        val json = answer(listOf(item("MISSHA AIRY FIT TEA TREE", "Маска", 250.0)))
        val r = receipt(json)
        val res = SmartClassifier.classify(db, r.store, ReceiptAi.itemsFromJson(r.itemsJson), SmartClassifier.hints(json), SmartClassifier.merchantHint(json, r.store), dao.categoriesOnce())
        assertEquals(ProductStatus.AMBIGUOUS, res[0].productStatus)
        val items = ReceiptAi.itemsFromJson(r.itemsJson).map { it.copy(category = "Подарки") }
        ReceiptSaver.confirm(ReceiptSaver.Draft(r.id, r.store, r.date, "BDT", 250.0, items, ReceiptPlan.Mode.ITEMS, false, acc, null))
        val rep = Learning.afterSave(db, r.id, SmartClassifier.merchantHint(json, r.store), SmartClassifier.hints(json), emptyList(), emptyList())
        assertEquals(0, rep.productsCreated); assertTrue(rep.skipped.any { it.contains("неоднозначное") })
        assertNull(ReceiptAi.itemsFromJson(dao.receipt(r.id)!!.itemsJson)[0].productId)
        // владелец подтвердил «это тот же товар» — связь и новое написание
        Learning.afterSave(db, r.id, SmartClassifier.merchantHint(json, r.store), SmartClassifier.hints(json), emptyList(), listOf(Learning.ProductChoice(0, "p-known")))
        assertEquals("p-known", ReceiptAi.itemsFromJson(dao.receipt(r.id)!!.itemsJson)[0].productId)
        assertTrue(kn.aliasesOfProduct("p-known").any { it.norm == KnText.norm("MISSHA AIRY FIT TEA TREE") })
    }

    @Test fun categoryMatch_duplicatesAndSynonyms() = runBlocking {
        val (cs, _) = cats()
        val roots = cs.filter { it.parentId == null }
        assertEquals("Подарки", CategoryMatch.similar(" подарки ", roots)!!.name)
        assertEquals("Подарки", CategoryMatch.similar("Подарок", roots)!!.name)
        assertEquals("Здоровье", CategoryMatch.similar("Аптека", roots)!!.name)
        assertEquals("Продукты", CategoryMatch.similar("Продуктыы", roots)!!.name)
        assertEquals("Продукты", CategoryMatch.similar("Прoдукты", roots)!!.name)     // латинская «o»
        assertNull(CategoryMatch.similar("Косметика", roots))
    }
}
