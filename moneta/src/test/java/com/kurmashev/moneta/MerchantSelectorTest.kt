package com.kurmashev.moneta

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.testing.WorkManagerTestInitHelper
import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.knowledge.*
import com.kurmashev.moneta.receipt.ReceiptAi
import com.kurmashev.moneta.receipt.ReceiptItem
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
 * ZENI 1.7.1 — Smart Merchant Selector, сценарии MERCHANT-010 (1–15). Названия, телефоны и суммы — тестовые.
 * Повреждённая строка — условная (символы рамок), как печатает касса с неверной кодировкой.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MerchantSelectorTest {
    private lateinit var ctx: Context
    private val db get() = MonetaApp.instance.db
    private val dao get() = MonetaApp.dao
    private val kn get() = db.kn()

    private val GOOD = "Столовая Ровен Ворлд"
    private val BROKEN = "╨б╤В╨╛╨╗╨╛╨▓╨░╤П ╨а╨╛╨▓╨╡╨╜"

    @Before fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        WorkManagerTestInitHelper.initializeTestWorkManager(ctx)
        MonetaApp.instance.prefs.baseCurrency = "BDT"
    }

    private fun json(store: String, raw: String?, status: String, phone: String? = null, items: List<String> = listOf("КОМПЛЕКСНЫЙ ОБЕД", "ГУЛЯШ ИЗ КУРИЦЫ")) =
        JSONObject().put("store", store).put("merchant_raw", raw ?: JSONObject.NULL).put("merchant_status", status).put("merchant_type", "canteen")
            .put("merchant", JSONObject().put("phone", phone ?: JSONObject.NULL))
            .put("currency", "BDT").put("total", 100.0 * items.size)
            .put("items", JSONArray(items.map { JSONObject().put("raw", it).put("name", it).put("qty", 1).put("price", 100).put("sum", 100).put("category", "Кафе") }))
            .toString()

    /** Сохранить чек и обучить базу, как экран проверки (операции создаёт ReceiptSaver — здесь только знания) */
    private suspend fun learned(j: String, mh: SmartClassifier.MerchantHint): String {
        val d = ReceiptAi.parse(j)
        val r = ReceiptEntity(date = System.currentTimeMillis(), store = mh.name, total = d.total, currency = "BDT", accountId = "a",
            imagePath = "", itemsJson = ReceiptAi.itemsToJson(d.items), status = ReceiptStatus.CONFIRMED, resultJson = j)
        dao.upsertReceipt(r)
        Learning.afterSave(db, r.id, mh, SmartClassifier.hints(j), emptyList(), emptyList())
        return r.id
    }

    @Test fun s1_correctName_createsKnownMerchant_thenRecognized() = runBlocking {
        val j = json(GOOD, GOOD, "recognized")
        assertEquals(GOOD, ReceiptAi.parse(j).store)
        learned(j, SmartClassifier.MerchantHint(GOOD))
        val res = MerchantIdentity.resolve(db, ReceiptMerchant.of(j, GOOD), emptyList())
        assertEquals(MerchantName.Status.KNOWN, res.status); assertEquals(GOOD, res.merchant!!.name)
    }

    @Test fun s2_damagedName_notInvented_rawKept_candidateByItems() = runBlocking {
        learned(json(GOOD, GOOD, "recognized"), SmartClassifier.MerchantHint(GOOD))
        val j = json("Кафе", BROKEN, "damaged")
        assertEquals("Чек", ReceiptAi.parse(j).store)                  // ни «Кафе», ни выдуманное название
        assertTrue(MerchantName.isGeneric("Кафе") && MerchantName.isGeneric("Столовая") && !MerchantName.isGeneric(GOOD))
        assertTrue(MerchantName.damaged(BROKEN)); assertFalse(MerchantName.damaged(GOOD)); assertFalse(MerchantName.damaged("KC BAZAR"))
        val rm = ReceiptMerchant.of(j, "")
        assertEquals(BROKEN, rm.raw)                                  // исходная строка без изменений
        val res = MerchantIdentity.resolve(db, rm, listOf("КОМПЛЕКСНЫЙ ОБЕД", "ГУЛЯШ ИЗ КУРИЦЫ"))
        assertEquals(MerchantName.Status.DAMAGED, res.status)
        assertNull(res.merchant)                                      // сам не выбирается
        assertEquals(GOOD, res.candidates.single().merchant.name)     // но предлагается: позиции уже покупались там
        assertFalse(res.candidates.single().strong)
    }

    @Test fun s3_s4_s10_directory_history_search() = runBlocking {
        val j = json(GOOD, GOOD, "recognized")
        learned(j, SmartClassifier.merchantHint(j, GOOD))               // тип «canteen» — из merchant_type
        // магазин только из прежних чеков (профиля ещё нет) и продавец из уведомлений банка
        dao.upsertReceipt(ReceiptEntity(date = 5, store = "KC BAZAR", total = 10.0, currency = "BDT", accountId = "a", imagePath = "", itemsJson = "[]", status = ReceiptStatus.CONFIRMED))
        dao.upsertReceipt(ReceiptEntity(date = 6, store = "Кафе", total = 10.0, currency = "BDT", accountId = "a", imagePath = "", itemsJson = "[]", status = ReceiptStatus.CONFIRMED))
        dao.upsertMerchantRule(MerchantRuleEntity("daraz", OpType.EXPENSE, "c-x"))
        val all = MerchantDirectory.load(db)
        assertTrue(all.any { it.name == GOOD && it.source == MerchantDirectory.Source.KNOWN && it.merchantId != null })
        assertTrue(all.any { it.name == "KC BAZAR" && it.source == MerchantDirectory.Source.HISTORY })
        assertTrue(all.any { it.name == "Daraz" && it.source == MerchantDirectory.Source.BANK })
        assertFalse(all.any { it.name == "Кафе" })                    // общее слово — не продавец
        fun first(q: String) = MerchantDirectory.search(all, q).firstOrNull()?.name
        assertEquals(GOOD, first("ровен"))                            // часть слова
        assertEquals(GOOD, first("СТОЛОВАЯ"))                          // без учёта регистра
        assertEquals(GOOD, first("Rowen World"))                       // английское написание
        assertEquals("KC BAZAR", first("baz"))
        assertEquals(GOOD, first("общепит"))                           // тип продавца
        assertTrue(MerchantDirectory.search(all, "qwerty").isEmpty())
    }

    @Test fun s5_createNewMerchant_checksDuplicates() = runBlocking {
        learned(json(GOOD, GOOD, "recognized"), SmartClassifier.MerchantHint(GOOD))
        val all = MerchantDirectory.load(db)
        assertTrue(MerchantDirectory.similar(all, "столовая ровен ворлд").isNotEmpty())
        assertTrue(MerchantDirectory.similar(all, "Rowen World Canteen").isNotEmpty() || MerchantDirectory.similar(all, "Ровен Ворлд").isNotEmpty())
        assertTrue(MerchantDirectory.similar(all, "Sopura Silk Mills").isEmpty())
        val before = kn.merchantsAll().size
        val m = MerchantDirectory.create(db, "Sopura Silk Mills")
        assertEquals(before + 1, kn.merchantsAll().size)
        assertEquals(KnStatus.USER, m.status)
        assertEquals(m.id, kn.merchantAliases(m.norm).single().merchantId)
    }

    @Test fun s6_s7_rememberDamagedSpelling_reusedWithPhone_onlySuggestedWithout() = runBlocking {
        val first = learned(json(GOOD, GOOD, "recognized", phone = "+880 1711-000111"), SmartClassifier.MerchantHint(GOOD,
            ids = ReceiptMerchant.of(json(GOOD, GOOD, "recognized", phone = "+880 1711-000111"), GOOD).ids))
        val m = kn.merchantsAll().single()
        assertEquals(setOf("711000111"), MerchantIdentity.idsOf(m)["phone"])
        // владелец исправил повреждённое написание и согласился запомнить
        val j = json("", BROKEN, "damaged", phone = "+880 1711-000111")
        val rm = ReceiptMerchant.of(j, "")
        learned(j, SmartClassifier.MerchantHint(GOOD, id = m.id, raw = rm.raw, ids = rm.ids, remember = true))
        val alias = kn.merchantAliases(MerchantName.rawKey(BROKEN)).single()
        assertEquals(MerchantName.CONTEXT, alias.source); assertEquals(m.id, alias.merchantId); assertEquals(BROKEN, alias.alias)
        val facts = KnowledgeRepo.facts(kn.merchant(m.id)!!.factsJson).getJSONObject("contextAliases").getJSONObject(MerchantName.rawKey(BROKEN))
        assertEquals("user", facts.getString("src")); assertTrue(facts.getLong("at") > 0)
        // тот же чек с тем же телефоном — продавец определяется сам
        val again = MerchantIdentity.resolve(db, rm, emptyList())
        assertEquals(MerchantName.Status.KNOWN, again.status); assertEquals(m.id, again.merchant!!.id)
        // без признаков точки — только предложение
        val noPhone = MerchantIdentity.resolve(db, ReceiptMerchant.of(json("", BROKEN, "damaged"), ""), emptyList())
        assertNull(noPhone.merchant); assertEquals(m.id, noPhone.candidates.first().merchant.id)
        assertNotNull(first)
    }

    @Test fun s8_noFalseMerge_genericAndDifferentTaxId() = runBlocking {
        learned(json(GOOD, GOOD, "recognized"), SmartClassifier.MerchantHint(GOOD))
        // «Кафе» не становится ни названием, ни написанием продавца
        val m = kn.merchantsAll().single()
        learned(json("", "Кафе", "generic"), SmartClassifier.MerchantHint("", id = m.id, raw = "Кафе", remember = true))
        assertTrue(kn.merchantAliases("кафе").isEmpty())
        assertEquals(1, kn.merchantsAll().size)                       // «Чек»/«Кафе» не создают профилей
        // то же название, но другой налоговый номер — не тот же продавец
        val withTax = MerchantIdentity.withIds(m, mapOf("tax_id" to "111222333"), null, null, 1)
        Knowledge.repo(db).saveMerchant(m, withTax, "user")
        val other = JSONObject(json(GOOD, GOOD, "recognized")).apply { getJSONObject("merchant").put("tax_id", "999888777") }.toString()
        val res = MerchantIdentity.resolve(db, ReceiptMerchant.of(other, GOOD), emptyList())
        assertNull(res.merchant); assertEquals(MerchantName.Status.AMBIGUOUS, res.status)
        // похожий ассортимент без других признаков — только подсказка, не объединение
        val shop2 = json("Другая Столовая Север", "Другая Столовая Север", "recognized")
        val r2 = MerchantIdentity.resolve(db, ReceiptMerchant.of(shop2, "Другая Столовая Север"), listOf("КОМПЛЕКСНЫЙ ОБЕД", "ГУЛЯШ ИЗ КУРИЦЫ"))
        assertNull(r2.merchant)
    }

    @Test fun s9_manualCategoryKept_s14_noExtraOperations() = runBlocking {
        val opsBefore = dao.operationsOnce().size
        learned(json(GOOD, GOOD, "recognized"), SmartClassifier.MerchantHint(GOOD))
        val m = kn.merchantsAll().single()
        learned(json("", BROKEN, "damaged"), SmartClassifier.MerchantHint(GOOD, id = m.id, raw = BROKEN, remember = true))
        assertEquals(opsBefore, dao.operationsOnce().size)            // выбор продавца не создаёт и не меняет записей
        // ручная категория не перезаписывается при смене продавца: экран пропускает позиции из «вручную»
        val res = SmartClassifier.Result(SmartClassifier.ProductStatus.NEW, SmartClassifier.CategoryStatus.KNOWN, source = "gemini")
        assertTrue(ReviewLogic.counts(listOf(res to true)).decide == 0)
    }

    @Test fun s11_s12_offlineLocal_noGeminiRequests() = runBlocking {
        learned(json(GOOD, GOOD, "recognized"), SmartClassifier.MerchantHint(GOOD))
        val before = com.kurmashev.moneta.receipt.RecognitionLog.all(ctx).size
        // справочник, поиск и сопоставление — только база на телефоне (ключа Gemini нет вовсе)
        val all = MerchantDirectory.load(db)
        assertTrue(MerchantDirectory.search(all, "ровен").isNotEmpty())
        MerchantIdentity.resolve(db, ReceiptMerchant.of(json("", BROKEN, "damaged"), ""), listOf("КОМПЛЕКСНЫЙ ОБЕД"))
        assertEquals(before, com.kurmashev.moneta.receipt.RecognitionLog.all(ctx).size)
    }

    @Test fun s13_backup_keepsMerchantsSpellingsAndIds() = runBlocking {
        learned(json(GOOD, GOOD, "recognized", phone = "01711000111"), SmartClassifier.MerchantHint(GOOD, ids = mapOf("phone" to "711000111")))
        val m = kn.merchantsAll().single()
        learned(json("", BROKEN, "damaged", phone = "01711000111"), SmartClassifier.MerchantHint(GOOD, id = m.id, raw = BROKEN, ids = mapOf("phone" to "711000111"), remember = true))
        val text = KnowledgeBackup.toJson(kn, "g-test")
        // на «другом телефоне»: профиль без признаков — после восстановления признаки и написание на месте
        kn.merchantAliasesAll().forEach { kn.upsertMerchantAlias(it.copy(deleted = true, updatedAt = 0)) }
        kn.upsertMerchant(m.copy(factsJson = "{}", updatedAt = m.updatedAt + 10_000))
        KnowledgeBackup.restore(kn, text) { true }
        val back = kn.merchant(m.id)!!
        assertEquals(setOf("711000111"), MerchantIdentity.idsOf(back)["phone"])
        assertTrue(KnowledgeRepo.facts(back.factsJson).getJSONObject("contextAliases").has(MerchantName.rawKey(BROKEN)))
        assertEquals(MerchantName.Status.KNOWN, MerchantIdentity.resolve(db, ReceiptMerchant.of(json("", BROKEN, "damaged", phone = "01711000111"), ""), emptyList()).status)
    }

    @Test fun misreadName_suggestsKnownMerchant_notMerged() = runBlocking {
        learned(json(GOOD, GOOD, "recognized"), SmartClassifier.MerchantHint(GOOD))
        assertTrue(MerchantName.closeness("Столовая Роум Ворид", GOOD) >= 0.6)        // ошибка распознавания
        assertTrue(MerchantName.closeness("Столовая Роин Ворлд", GOOD) >= 0.6)
        assertTrue(MerchantName.closeness("KC BAZAR", GOOD) < 0.6)
        assertTrue(MerchantName.closeness("Столовая", GOOD) == 0.0)                  // одно общее слово — не сходство
        val misread = "Столовая Роум Ворид"
        val res = MerchantIdentity.resolve(db, ReceiptMerchant.of(json(misread, misread, "recognized", items = listOf("ЖАРЕНОЕ ЯЙЦО")), misread), listOf("ЖАРЕНОЕ ЯЙЦО"))
        assertEquals(MerchantName.Status.AMBIGUOUS, res.status)
        assertNull(res.merchant)                                                      // сам не выбирается
        assertEquals(GOOD, res.candidates.single().merchant.name)
        // владелец подтвердил и запомнил — в следующий раз определяется сам
        val m = kn.merchantsAll().single()
        learned(json(misread, misread, "recognized"), SmartClassifier.MerchantHint(GOOD, id = m.id, raw = misread, remember = true))
        assertEquals(m.id, MerchantIdentity.resolve(db, ReceiptMerchant.of(json(misread, misread, "recognized"), misread), emptyList()).merchant?.id)
        assertEquals(1, kn.merchantsAll().size)
    }

    @Test fun merchantHistory_canteenFoodGoesToCafe_mixedShopDoesNot() {
        val cafe = CategoryEntity(name = "Кафе", type = OpType.EXPENSE, icon = "restaurant", color = 0)
        val food = CategoryEntity(name = "Продукты", type = OpType.EXPENSE, icon = "cart", color = 0)
        val canteen = (1..7).associate { "p$it" to cafe }
        val h = SmartClassifier.merchantHistory(canteen.keys, canteen)!!
        assertEquals("Кафе", h.first.name); assertEquals(7, h.second)
        val mixed = mapOf("a" to food, "b" to food, "c" to cafe, "d" to cafe)
        assertNull(SmartClassifier.merchantHistory(mixed.keys, mixed))                 // супермаркет — по товарам
        assertNull(SmartClassifier.merchantHistory(setOf("p1", "p2"), canteen))       // мало истории
        assertTrue(ReceiptAi.prompt(listOf("c-1 | Кафе")).contains("а не «Продукты»"))
    }

    @Test fun s15_promptAndSchema_haveMerchantFields_noRegression() {
        val p = ReceiptAi.prompt(listOf("c-1 | Кафе"))
        listOf("merchant_raw", "merchant_status", "merchant_type", "tax_id", "terminal_id", "НЕ придумывай название").forEach { assertTrue(it, p.contains(it)) }
        assertEquals("Magnum", ReceiptAi.parse("""{"store":"Magnum","total":5,"items":[]}""").store)
        assertEquals("Чек", ReceiptAi.parse("""{"store":"","total":5,"items":[]}""").store)
        assertEquals("Чек", ReceiptAi.parse("""{"store":"Ресторан","merchant_status":"generic","total":5,"items":[]}""").store)
        assertEquals("ROOP CAFE", ReceiptAi.parse("""{"store":"ROOP CAFE","total":5,"items":[]}""").store)
        assertEquals(MerchantName.Status.MISSING, ReceiptMerchant.of("""{"store":"","merchant_status":"missing"}""", "").nameStatus())
        assertEquals("711000111", ReceiptMerchant.normId("phone", "+880 1711-000111"))
    }
}
