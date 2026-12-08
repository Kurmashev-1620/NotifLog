package com.kurmashev.moneta

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.testing.WorkManagerTestInitHelper
import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.knowledge.*
import com.kurmashev.moneta.receipt.*
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * ZENI 1.7.1 — замечания к сборке 191: контекстная классификация (SC-001, SC-002), согласованность экрана, плана и
 * сохранения (SC-003), массовое изменение (SC-004), альтернативные названия (MERCHANT-011), тип продавца (MERCHANT-012),
 * смена продавца сохранённого чека (MERCHANT-013). Все данные — тестовые.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ContextClassificationTest {
    private lateinit var ctx: Context
    private val db get() = MonetaApp.instance.db
    private val dao get() = MonetaApp.dao
    private val kn get() = db.kn()
    private lateinit var cafe: CategoryEntity
    private lateinit var food: CategoryEntity
    private lateinit var acc: AccountEntity

    @Before fun setUp() = runBlocking {
        ctx = ApplicationProvider.getApplicationContext()
        WorkManagerTestInitHelper.initializeTestWorkManager(ctx)
        MonetaApp.instance.prefs.baseCurrency = "BDT"
        Taxonomy.ensureSeed(kn)
        listOf("Кафе" to "restaurant", "Продукты" to "cart", "Другое" to "other").forEach { (n, i) ->
            if (dao.categoriesOnce().none { it.name == n }) dao.upsertCategory(CategoryEntity(name = n, type = OpType.EXPENSE, icon = i, color = 0))
        }
        cafe = dao.categoriesOnce().first { it.name == "Кафе" }; food = dao.categoriesOnce().first { it.name == "Продукты" }
        acc = AccountEntity(name = "City Bank", currency = "BDT").also { dao.upsertAccount(it) }
    }

    private fun json(store: String, type: String?, items: List<Pair<String, String?>>) = JSONObject().put("store", store)
        .put("merchant_type", type ?: JSONObject.NULL).put("currency", "BDT").put("total", 100.0 * items.size)
        .put("items", JSONArray(items.map { (n, catId) -> JSONObject().put("raw", n).put("name", n).put("qty", 1).put("price", 100).put("sum", 100)
            .put("category", "Продукты").put("category_id", catId ?: JSONObject.NULL) })).toString()

    private suspend fun classify(store: String, type: String?, items: List<Pair<String, String?>>, merchantId: String? = null): List<SmartClassifier.Result> {
        val j = json(store, type, items)
        val d = ReceiptAi.parse(j)
        return SmartClassifier.classify(db, store, d.items, SmartClassifier.hints(j), SmartClassifier.merchantHint(j, store).copy(id = merchantId), dao.categoriesOnce())
    }

    /** Сохранить чек как экран проверки: ReceiptSaver (деньги) + Learning (знания) */
    private suspend fun save(store: String, type: String?, items: List<ReceiptItem>, mh: SmartClassifier.MerchantHint? = null,
                             mode: ReceiptPlan.Mode = ReceiptPlan.Mode.ITEMS, merchantSub: Boolean = true, link: String? = null): String {
        val j = json(store, type, items.map { it.name to null })
        val r = ReceiptEntity(date = System.currentTimeMillis(), store = store, total = items.sumOf { it.sum }, currency = "BDT", accountId = acc.id,
            imagePath = "", itemsJson = ReceiptAi.itemsToJson(items), status = ReceiptStatus.READY, resultJson = j)
        dao.upsertReceipt(r)
        val out = ReceiptSaver.confirm(ReceiptSaver.Draft(r.id, store, r.date, "BDT", r.total, items, mode, merchantSub, acc, link))
        assertTrue("$out", out is ReceiptSaver.Outcome.Saved)
        Learning.afterSave(db, r.id, mh ?: SmartClassifier.merchantHint(j, store), SmartClassifier.hints(j), emptyList(), emptyList())
        return r.id
    }

    private fun ri(name: String, cat: String, sum: Double = 100.0) = ReceiptItem(name, 1.0, sum, sum, cat, raw = name)

    @Test fun t1_cookedFoodAtCanteen_usesMerchantType_notHardRule() = runBlocking {
        val res = classify("Столовая Ровен Ворлд", "canteen", listOf("ЖАРЕНОЕ ЯЙЦО" to food.id, "ГРЕЧКА С МОРКОВЬЮ" to null))
        res.forEach { r ->
            assertEquals("Кафе", r.category!!.name); assertEquals(SmartClassifier.Basis.TYPE, r.basis); assertFalse(r.auto)
        }
        assertTrue(res[0].why.contains("Gemini предлагал «Продукты»"))
        // не жёсткое правило: категория, отличная от «продуктовой», от Gemini не заменяется
        val other = CategoryEntity(name = "Подарки", type = OpType.EXPENSE, icon = "gift", color = 0).also { dao.upsertCategory(it) }
        assertEquals("Подарки", classify("Столовая Ровен Ворлд", "canteen", listOf("СУВЕНИР" to other.id))[0].category!!.name)
    }

    @Test fun t2_sameProductAtSupermarket_keepsGroceries_historyNotCarriedAcrossContext() = runBlocking {
        // яйцо куплено в супермаркете → «Продукты»
        save("Super Mart", "supermarket", listOf(ri("EGG 10 PCS", "Продукты"), ri("MILK 1L", "Продукты"), ri("RICE 5KG", "Продукты")))
        val p = kn.productsAll().first { it.rawName == "EGG 10 PCS" }
        // в супермаркете — прежний выбор применяется
        val atShop = classify("Super Mart", "supermarket", listOf("EGG 10 PCS" to food.id))
        assertEquals("history", atShop[0].source); assertEquals("Продукты", atShop[0].category!!.name)
        // тот же товар в столовой — история из супермаркета сюда не переносится
        val j = json("Столовая Ровен Ворлд", "canteen", listOf("EGG 10 PCS" to food.id))
        val items = ReceiptAi.parse(j).items.map { i -> i.copy(productId = p.id) }
        val atCanteen = SmartClassifier.classify(db, "Столовая Ровен Ворлд", items, SmartClassifier.hints(j), SmartClassifier.merchantHint(j, "Столовая Ровен Ворлд"), dao.categoriesOnce())
        assertNotEquals("history", atCanteen[0].source)
        assertEquals("Кафе", atCanteen[0].category!!.name)
        assertTrue(atCanteen[0].why.contains("сюда не переносится"))
    }

    @Test fun t3_userRule_beatsMerchantContext() = runBlocking {
        val rule = RuleEngine.newRule(RuleScope.PRODUCT_TYPE, RuleEngine.Subject(productType = "boiled_egg"), food.id)
        Knowledge.repo(db).saveRule(null, rule, "user")
        val j = JSONObject(json("Столовая Ровен Ворлд", "canteen", listOf("ЯЙЦО ВАРЁНОЕ" to food.id))).apply {
            getJSONArray("items").getJSONObject(0).put("product_type", "boiled_egg") }.toString()
        val d = ReceiptAi.parse(j)
        val res = SmartClassifier.classify(db, "Столовая Ровен Ворлд", d.items, SmartClassifier.hints(j), SmartClassifier.merchantHint(j, "Столовая Ровен Ворлд"), dao.categoriesOnce())
        assertEquals(SmartClassifier.Basis.RULE, res[0].basis); assertEquals("Продукты", res[0].category!!.name)
    }

    @Test fun t4_changingMerchant_updatesSuggestions_t5_manualKept() = runBlocking {
        val asCanteen = classify("Новое место", "canteen", listOf("ПЛОВ" to food.id))[0]
        val asShop = classify("Новое место", "grocery", listOf("ПЛОВ" to food.id))[0]
        assertEquals("Кафе", asCanteen.category!!.name); assertEquals("Продукты", asShop.category!!.name)
        // ручной выбор и подтверждённое не перезаписываются пересчётом
        assertFalse(ReviewLogic.canAutoApply("k1", listOf("k1"), emptyList()))
        assertFalse(ReviewLogic.canAutoApply("k2", emptyList(), listOf("k2")))
        assertTrue(ReviewLogic.canAutoApply("k3", listOf("k1"), listOf("k2")))
        // тип продавца, подтверждённый владельцем, сильнее предположения из ответа Gemini
        val m = MerchantDirectory.create(db, "Новое место")
        MerchantIdentity.updateProfile(db, m, "Новое место", "canteen")
        assertEquals("Кафе", classify("Новое место", "grocery", listOf("ПЛОВ" to food.id), m.id)[0].category!!.name)
    }

    @Test fun t6_t7_t8_t11_screen_plan_saved_consistent_massChange_totalUnchanged() = runBlocking {
        val items = listOf(ri("Пицца", "Продукты", 260.0), ri("Гуляш", "Продукты", 180.0), ri("Каша", "Продукты", 110.0), ri("Напиток", "Кафе", 70.0))
        // SC-004: массовое изменение — все позиции в «Кафе» одним действием (так делает экран: копия позиций с новой категорией)
        val mass = items.map { i -> i.copy(category = "Кафе") }
        val plan = ReceiptPlan.build(mass, 620.0, ReceiptPlan.Mode.ITEMS, "Столовая Ровен Ворлд")
        assertEquals(mass.map { it.category }, plan.map { it.category })                         // экран = план
        assertEquals(620.0, plan.sumOf { it.amount }, 1e-9)                                       // итог не меняется
        val rid = save("Столовая Ровен Ворлд", "canteen", mass)
        val ops = dao.opsOfReceipt(rid).sortedBy { it.id }
        val cats = dao.categoriesOnce().associateBy { it.id }
        val saved = ReceiptAi.itemsFromJson(dao.receipt(rid)!!.itemsJson).map { i -> ops.first { it.id == i.opId } }
        saved.zip(plan).forEach { (o, l) ->
            val c = cats[o.categoryId]!!
            assertEquals(l.category, (c.parentId?.let { cats[it] } ?: c).name)                     // план = сохранённое
            assertEquals("Столовая Ровен Ворлд", c.name)                                          // подкатегория-продавец
            assertEquals(l.amount, o.amount, 1e-9)
        }
        assertEquals(620.0, ops.sumOf { it.amount }, 1e-9)
    }

    @Test fun t9_alternativeName_noDuplicateProfile() = runBlocking {
        save("Столовая Роин Ворлд", "canteen", listOf(ri("Плов", "Кафе")))
        assertEquals(1, kn.merchantsAll().count { !it.deleted })
        // ошибка распознавания без подтверждения — второй профиль не создаётся
        save("Столовая Роум Ворид", "canteen", listOf(ri("Салат", "Кафе")))
        assertEquals(1, kn.merchantsAll().count { !it.deleted })
        // владелец подтвердил основное название — варианты становятся написаниями того же профиля
        val m = kn.merchantsAll().single { !it.deleted }
        val upd = MerchantIdentity.updateProfile(db, m, "Столовая Ровен Ворлд", "canteen")
        assertEquals(m.id, upd.id); assertEquals("canteen", upd.businessType)
        save("Столовая Роум Ворид", "canteen", listOf(ri("Компот", "Кафе")),
            SmartClassifier.MerchantHint("Столовая Ровен Ворлд", id = m.id, raw = "Столовая Роум Ворид", remember = true))
        assertEquals(1, kn.merchantsAll().count { !it.deleted })
        val res = MerchantIdentity.resolve(db, ReceiptMerchant(raw = "Столовая Роум Ворид", name = "Столовая Роум Ворид"), emptyList())
        assertEquals(m.id, res.merchant?.id)
        // уже созданный дубль — объединяется только по подтверждению, ничего финансового не трогается
        val dup = MerchantDirectory.create(db, "Столовая Роин Ворлд 2")
        assertTrue(MerchantIdentity.similarProfiles(db, upd).any { it.id == dup.id })
        val opsBefore = dao.operationsOnce().map { it.id to it.amount }
        MerchantIdentity.merge(db, dup, kn.merchant(m.id)!!)
        assertTrue(kn.merchant(dup.id)!!.deleted); assertEquals(m.id, kn.merchant(dup.id)!!.parentId)
        assertEquals(opsBefore, dao.operationsOnce().map { it.id to it.amount })
    }

    @Test fun t10_changeMerchantOfSavedReceipt_keepsMoney_updatesOnlyAutoSubs() = runBlocking {
        val rid = save("Столовая Роум Ворид", "canteen", listOf(ri("Плов", "Кафе", 300.0), ri("Чай", "Кафе", 50.0)))
        val before = dao.opsOfReceipt(rid)
        // владелец вручную перенёс одну запись в другую подкатегорию — её не трогаем
        val manualSub = CategoryEntity(name = "Обеды на работе", type = OpType.EXPENSE, icon = "restaurant", color = 0, parentId = cafe.id).also { dao.upsertCategory(it) }
        ReceiptSaver.setCategory(listOf(before[1].id), manualSub.id)
        val auto = ReceiptMerchantChange.autoSubOps(dao.opsOfReceipt(rid), dao.categoriesOnce(), "Столовая Роум Ворид")
        assertEquals(listOf(before[0].id), auto.map { it.id })
        // только продавец
        assertEquals(0, ReceiptMerchantChange.apply(rid, "Столовая Ровен Ворлд", null, "canteen", false, false))
        assertEquals("Столовая Ровен Ворлд", dao.receipt(rid)!!.store)
        assertEquals(before.map { it.categoryId }[0], dao.opsOfReceipt(rid).first { it.id == before[0].id }.categoryId)
        // продавец и автоматические подкатегории
        dao.upsertReceipt(dao.receipt(rid)!!.copy(store = "Столовая Роум Ворид"))
        assertEquals(1, ReceiptMerchantChange.apply(rid, "Столовая Ровен Ворлд", null, "canteen", false, true))
        val after = dao.opsOfReceipt(rid).associateBy { it.id }
        val cats = dao.categoriesOnce().associateBy { it.id }
        assertEquals("Столовая Ровен Ворлд", cats[after[before[0].id]!!.categoryId]!!.name)
        assertEquals(cafe.id, cats[after[before[0].id]!!.categoryId]!!.parentId)
        assertEquals(manualSub.id, after[before[1].id]!!.categoryId)                              // ручная — без изменений
        before.forEach { b -> val a = after[b.id]!!
            assertEquals(b.amount, a.amount, 0.0); assertEquals(b.date, a.date); assertEquals(b.accountId, a.accountId) }
        assertEquals(350.0, dao.receipt(rid)!!.total, 0.0)
    }

    @Test fun t12_bankChargeNotDuplicated_withContextClassification() = runBlocking {
        val push = OperationEntity(type = OpType.EXPENSE, amount = 620.0, currency = "BDT", amountBase = 620.0, accountId = acc.id,
            categoryId = dao.categoriesOnce().first { it.name == "Другое" }.id, date = System.currentTimeMillis(), comment = "ROWEN WORLD", source = Source.PUSH)
        dao.upsertOperation(push)
        val items = listOf(ri("Пицца", "Кафе", 260.0), ri("Гуляш", "Кафе", 180.0), ri("Каша", "Кафе", 110.0), ri("Напиток", "Кафе", 70.0))
        save("Столовая Ровен Ворлд", "canteen", items, link = push.id)
        assertEquals("одно списание", 620.0, dao.operationsOnce().filter { !it.deleted }.sumOf { it.amount }, 1e-9)
    }
}
