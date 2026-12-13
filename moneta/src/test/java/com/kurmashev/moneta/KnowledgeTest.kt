package com.kurmashev.moneta

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.work.testing.WorkManagerTestInitHelper
import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.knowledge.*
import com.kurmashev.moneta.receipt.ReceiptAi
import com.kurmashev.moneta.receipt.ReceiptItem
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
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
 * ZENI 1.7 — Knowledge Engine Core: миграция v9 → v10 и контрольные показатели, восстановление копии v6 на отдельной базе,
 * нормализация и единицы, поиск товаров и продавцов, дерево групп, правила, журнал, копия знаний и манифест.
 * Товары и продавцы в тестах — тестовые (в рабочую базу ничего не добавляется).
 */

/** Таблицы журнала уведомлений появились в v11 — в схемах более ранних версий их нет */
private val V11_TABLES = listOf("push_log", "push_link", "transfer_routes")
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class KnowledgeTest {
    private lateinit var ctx: Context
    private lateinit var db: AppDb
    private lateinit var repo: KnowledgeRepo
    private val kn get() = db.kn()

    @Before fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        WorkManagerTestInitHelper.initializeTestWorkManager(ctx)
        MonetaApp.instance.prefs.baseCurrency = "KZT"
        db = Room.inMemoryDatabaseBuilder(ctx, AppDb::class.java).allowMainThreadQueries().build()
        repo = Knowledge.repo(db)
    }

    @After fun tearDown() { db.close() }

    // ---------------- миграция ----------------

    /** Схема v9 = нынешняя без таблиц kn_* */
    private fun v9Schema(): List<String> {
        val tmp = Room.databaseBuilder(ctx, AppDb::class.java, "schema-v10.db").allowMainThreadQueries().build()
        val sql = ArrayList<String>()
        tmp.openHelper.writableDatabase.query("SELECT sql FROM sqlite_master WHERE sql IS NOT NULL AND name NOT IN ('room_master_table','android_metadata','sqlite_sequence')").use { c ->
            while (c.moveToNext()) sql += c.getString(0)
        }
        tmp.close()
        return sql.filter { s -> V11_TABLES.none { s.contains("`$it`") } }.filter { !it.contains("`kn_") && !it.contains(" kn_") }.also { l -> assertTrue(l.none { it.contains("kn_") }) }
    }

    private fun fillV9(w: SupportSQLiteDatabase) {
        w.execSQL("INSERT INTO accounts (id,name,currency,initialBalance,icon,color,hidden,sort,updatedAt,deleted,aliases,kind,favorite) VALUES ('a1','Kaspi Gold','KZT',1234.56,'card',0,0,0,1,0,'','card',1)")
        w.execSQL("INSERT INTO accounts (id,name,currency,initialBalance,icon,color,hidden,sort,updatedAt,deleted,aliases,kind,favorite) VALUES ('a2','Старый','USD',10.0,'bank',0,0,1,2,1,'','',0)")
        w.execSQL("INSERT INTO categories (id,name,type,icon,color,parentId,sort,updatedAt,deleted) VALUES ('c1','Продукты','EXPENSE','cart',0,NULL,0,1,0)")
        w.execSQL("INSERT INTO categories (id,name,type,icon,color,parentId,sort,updatedAt,deleted) VALUES ('c2','KC BAZAR','EXPENSE','cart',0,'c1',0,1,0)")
        w.execSQL("INSERT INTO operations (id,type,amount,currency,amountBase,rate,accountId,categoryId,date,comment,tags,source,receiptId,updatedAt,deleted,rateManual,importKey,tripId) " +
            "VALUES ('o1','EXPENSE',650.25,'KZT',650.25,1.0,'a1','c2',100,'','','receipt','r1',1,0,0,NULL,NULL)")
        w.execSQL("INSERT INTO operations (id,type,amount,currency,amountBase,rate,accountId,categoryId,date,comment,tags,source,receiptId,updatedAt,deleted,rateManual,importKey,tripId) " +
            "VALUES ('o2','EXPENSE',5.0,'USD',2500.0,500.0,'a2','c1',90,'','','manual',NULL,1,1,0,NULL,NULL)")
        w.execSQL("INSERT INTO transfers (id,fromAccountId,toAccountId,fromAmount,toAmount,date,comment,updatedAt,deleted,importKey) VALUES ('t1','a1','a2',100.1,0.2,50,'',1,0,NULL)")
        w.execSQL("INSERT INTO receipts (id,date,store,total,currency,accountId,imagePath,itemsJson,driveFileId,updatedAt,deleted,status,attempts,error,resultJson,model,createdAt,checksum) " +
            "VALUES ('r1',100,'KC BAZAR',650.25,'KZT','a1','/x.jpg','[{\"name\":\"Маска\",\"qty\":1,\"price\":650.25,\"sum\":650.25,\"category\":\"Продукты\",\"opId\":\"o1\"}]',NULL,1,0,'CONFIRMED',1,'','{\"store\":\"KC BAZAR\"}','m',100,'abc')")
        w.execSQL("INSERT INTO merchant_rules (merchant,type,categoryId) VALUES ('kc bazar','EXPENSE','c2')")
        w.execSQL("INSERT INTO rates (date,currency,perUsd) VALUES ('2026-12-05','BDT',122.35)")
        w.execSQL("INSERT INTO rates (date,currency,perUsd) VALUES ('2026-12-05','KZT',503.1)")
        w.execSQL("INSERT INTO source_rules (sourceKey,name,accountId,trust) VALUES ('kz.kaspi','Kaspi','a1',1)")
    }

    @Test fun migration9to10_keepsFinancialData_controlTotalsEqual_knTablesCreated() = runBlocking {
        val schema = v9Schema()
        val name = "mig10.db"
        val helper = FrameworkSQLiteOpenHelperFactory().create(SupportSQLiteOpenHelper.Configuration.builder(ctx).name(name)
            .callback(object : SupportSQLiteOpenHelper.Callback(9) {
                override fun onCreate(db: SupportSQLiteDatabase) { schema.forEach { db.execSQL(it) } }
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            }).build())
        val w = helper.writableDatabase
        fillV9(w)
        helper.close()
        // снимок и показатели «до» — по копии файла, рабочий файл не трогается
        val p = ctx.getSharedPreferences("moneta", 0)
        fun k(b: String) = MigrationGuard.key(b, name)
        p.edit().remove(k(MigrationGuard.DONE)).remove(k(MigrationGuard.BEFORE)).remove(k(MigrationGuard.AFTER)).commit()
        val sizeBefore = ctx.getDatabasePath(name).length()
        MigrationGuard.beforeOpen(ctx, name)
        assertNotNull(p.getString(k(MigrationGuard.BEFORE), null))
        assertTrue(java.io.File(p.getString(k(MigrationGuard.SNAPSHOT), null)!!).exists())
        assertEquals(sizeBefore, ctx.getDatabasePath(name).length())
        // миграция Room (проверяет схему kn_* целиком)
        val m = Room.databaseBuilder(ctx, AppDb::class.java, name)
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11)
            .allowMainThreadQueries().build()
        MigrationGuard.afterOpen(ctx, m, name)
        val r = MigrationGuard.report(ctx, name)!!
        assertTrue("показатели до и после совпадают: ${r.diff}", r.diff.isEmpty())
        assertEquals("2", r.after["accounts"]); assertEquals("1", r.after["accounts.closed"]); assertEquals("124456", r.after["accounts.initial"])
        assertEquals("65025", r.after["operations.amount"])          // удалённая операция не входит в сумму
        assertEquals("1", r.after["merchant_rules"]); assertEquals("1", r.after["source_rules"])
        // данные на месте, ID те же
        val d = m.dao()
        assertEquals(650.25, d.operationsOnce().first { it.id == "o1" }.amount, 0.0)
        assertTrue(d.allAccountsOnce().first { it.id == "a2" }.deleted)
        assertEquals("{\"store\":\"KC BAZAR\"}", d.receipt("r1")!!.resultJson)
        assertEquals("o1", ReceiptAi.itemsFromJson(d.receipt("r1")!!.itemsJson).single().opId)
        // база знаний пуста до запуска; дерево — 65 узлов, 10 групп; повторный запуск ничего не дублирует
        assertEquals(0, m.kn().productCount()); assertEquals(0, m.kn().merchantCount()); assertEquals(0, m.kn().taxaAll().size)
        Knowledge.onStart(m); Knowledge.onStart(m)
        assertEquals(65, m.kn().taxaAll().size)
        assertEquals(10, m.kn().taxaAll().count { it.parentId == null })
        m.close()
    }

    @Test fun backupV6_restoresOnSeparateTestDatabase_controlTotalsEqual() = runBlocking {
        val src = Room.inMemoryDatabaseBuilder(ctx, AppDb::class.java).allowMainThreadQueries().build()
        fillV9(src.openHelper.writableDatabase)
        val d = src.dao()
        val json = JSONObject(Backup.toJson("KZT", d.allAccountsOnce(), d.categoriesOnce(), d.operationsOnce(), d.transfersOnce(),
            d.tripsOnce(), d.budgetsOnce(), d.recurringOnce(), d.receiptsOnce(), emptyMap(), d.merchantRulesOnce(), d.sourceRulesOnce()))
        // формат v6 — как в 1.6.7: без настроек и поколения
        json.put("version", 6); json.remove("settings"); json.remove("generation")
        Backup.restore(db.dao(), Backup.fromJson(json.toString()))
        // копия хранит только действующие записи (удалённые операции в неё не входят) — сравниваем их
        val a = ControlTotals.compute(liveOnly = true) { src.openHelper.readableDatabase.query(it) }
        val b = ControlTotals.compute(liveOnly = true) { db.openHelper.readableDatabase.query(it) }
        println("v6: ${ControlTotals.diff(a, b).map { it + ": " + a[it] + " / " + b[it] }}")
        assertEquals("копия v6 восстановлена без расхождений", emptyList<String>(), ControlTotals.diff(a, b))
        src.close()
    }

    // ---------------- нормализация и единицы ----------------

    @Test fun normalization_andUnits() {
        assertEquals(KnText.norm("MISSHA AIRY FIT TEA TREE 19G"), KnText.norm("Missha Airy-Fit  Tea Tree 19 g"))
        assertEquals(KnText.norm("Маска 19 г"), KnText.norm("маска 19г"))
        assertEquals(19.0, KnText.measures("MISSHA MASK TT 19G").massG!!, 0.0)
        assertEquals(19.0, KnText.measures("маска 0,019 кг").massG!!, 0.0001)
        assertEquals(1000.0, KnText.measures("Milk 1L").volumeMl!!, 0.0)
        assertEquals(1000.0, KnText.measures("молоко 1000 мл").volumeMl!!, 0.0)
        assertEquals(1500.0, KnText.measures("Water 1.5 ltr").volumeMl!!, 0.0)
        assertEquals(6, KnText.measures("Eggs x6").packCount)
        assertEquals(10, KnText.measures("Салфетки 10 шт").packCount)
        // неизвестное — null, не выдумывается
        val none = KnText.measures("USB-C cable")
        assertNull(none.massG); assertNull(none.volumeMl); assertNull(none.packCount)
        // смешанные алфавиты: латинская K в «Kосметика»
        assertEquals(KnText.norm("Косметика"), KnText.norm("Kосметика"))
    }

    // ---------------- товары ----------------

    private suspend fun product(raw: String, merchantId: String = "", brand: String? = null, variant: String? = null,
                                barcode: String? = null, article: String? = null, articleScope: String? = null, status: String = KnStatus.PRINTED): KnProduct {
        val ms = KnText.measures(raw); val t = System.currentTimeMillis()
        val p = KnProduct(KnowledgeRepo.newId("p-"), raw, KnText.norm(raw), brand = brand, variant = variant, barcode = barcode, article = article,
            articleScope = articleScope, massG = ms.massG, volumeMl = ms.volumeMl, packCount = ms.packCount, status = status, createdAt = t, updatedAt = t)
        repo.saveProduct(null, p, "test")
        repo.addProductAlias(KnProductAlias(p.norm, merchantId, p.id, raw, KnStatus.PRINTED, t, t), "test")
        return p
    }

    @Test fun productMatching_aliasesUnitsEssentialAttributes_noMergeOnSimilarity() = runBlocking {
        val tea = product("MISSHA AIRY FIT TEA TREE 19G", "m-kc", brand = "MISSHA", variant = "Tea Tree")
        val pearl = product("MISSHA AIRY FIT PEARL 19G", "m-kc", brand = "MISSHA", variant = "Pearl")
        // другое написание того же товара у того же продавца
        val k1 = ProductMatcher.find(kn, ProductMatcher.Query("Missha Airy Fit Tea Tree 19 g", "m-kc"))
        assertEquals(tea.id, (k1 as ProductMatcher.Match.Known).product.id)
        // то же написание в другом магазине — товар узнан (характеристики не противоречат)
        assertEquals(tea.id, (ProductMatcher.find(kn, ProductMatcher.Query("MISSHA AIRY FIT TEA TREE 19G", "m-other")) as ProductMatcher.Match.Known).product.id)
        // другая масса — другой товар, хоть название почти то же
        val r23 = ProductMatcher.find(kn, ProductMatcher.Query("MISSHA AIRY FIT TEA TREE 23G", "m-kc"))
        assertTrue(r23 !is ProductMatcher.Match.Known)
        if (r23 is ProductMatcher.Match.Ambiguous) assertTrue(r23.candidates.none { it.id == tea.id })
        // другая разновидность (известна с обеих сторон) — не совпадение
        assertTrue(ProductMatcher.conflict(ProductMatcher.Query("MISSHA AIRY FIT 19G", variant = "Honey"), pearl) != null)
        // похожее название без подтверждения — только «неоднозначно», не «тот же»
        val sim = ProductMatcher.find(kn, ProductMatcher.Query("MISSHA AIRY FIT SHEET MASK TEA TREE", "m-kc"))
        assertTrue(sim is ProductMatcher.Match.Ambiguous)
        // совсем новое
        assertTrue(ProductMatcher.find(kn, ProductMatcher.Query("USB-C cable 1m", "m-kc")) is ProductMatcher.Match.New)
    }

    @Test fun productMatching_barcodeAndScopedArticle() = runBlocking {
        val a = product("Shampoo 400ml", barcode = "4600000000017", article = "SH-1", articleScope = "Clear", brand = "Clear")
        product("Shampoo 400ml другой", article = "SH-1", articleScope = "Head&Shoulders", brand = "Head&Shoulders")
        assertEquals(a.id, (ProductMatcher.find(kn, ProductMatcher.Query("что угодно", barcode = "4600000000017")) as ProductMatcher.Match.Known).product.id)
        // артикул уникален только в пределах бренда
        assertEquals(a.id, (ProductMatcher.find(kn, ProductMatcher.Query("x", article = "SH-1", brand = "Clear")) as ProductMatcher.Match.Known).product.id)
        assertTrue(ProductMatcher.find(kn, ProductMatcher.Query("x", article = "SH-1")) is ProductMatcher.Match.Ambiguous)
    }

    // ---------------- продавцы ----------------

    private suspend fun merchant(name: String, city: String? = null, country: String? = null): KnMerchant {
        val t = System.currentTimeMillis()
        val m = KnMerchant(MerchantMatcher.newId(kn, name), name, com.kurmashev.moneta.receipt.Merchants.norm(name), city = city, country = country,
            status = KnStatus.PRINTED, firstSeen = t, updatedAt = t)
        repo.saveMerchant(null, m, "test")
        repo.addMerchantAlias(KnMerchantAlias(m.norm, m.id, name, KnStatus.PRINTED, t, t), "test")
        return m
    }

    @Test fun merchantMatching_sameNameIsNotEnough_idsCompatible() = runBlocking {
        val dhaka = merchant("KC BAZAR", city = "Dhaka", country = "BD")
        assertEquals(com.kurmashev.moneta.google.ReceiptTables.merchantId("KC BAZAR"), dhaka.id)   // ID как на листе «Продавцы»
        val ctg = merchant("KC Bazar Ltd.", city = "Chittagong", country = "BD")
        assertTrue(ctg.id != dhaka.id)
        assertEquals(dhaka.id, (MerchantMatcher.find(kn, MerchantMatcher.Query("kc bazar", city = "Dhaka")) as MerchantMatcher.Match.Known).merchant.id)
        // название то же, город другой — новый продавец (с подсказкой о тёзках), не объединение
        val other = MerchantMatcher.find(kn, MerchantMatcher.Query("KC BAZAR", city = "Sylhet"))
        assertTrue(other is MerchantMatcher.Match.New && other.sameName.size == 2)
        // без города — неоднозначно
        assertTrue(MerchantMatcher.find(kn, MerchantMatcher.Query("KC BAZAR")) is MerchantMatcher.Match.Ambiguous)
    }

    // ---------------- товарное дерево ----------------

    @Test fun taxonomy_seed_extend_noDuplicates_noCycles() = runBlocking {
        Taxonomy.ensureSeed(kn)
        val n0 = kn.taxaAll().size
        assertEquals(65, n0)
        assertEquals("Косметика и уход → Уход за лицом → Тканевые маски", Taxonomy.path("cosmetics.face.sheet_mask", kn.taxaAll().associateBy { it.id }))
        // переименование владельцем не перезаписывается при следующем запуске
        repo.saveTaxon(kn.taxon("food")!!, kn.taxon("food")!!.copy(nameRu = "Еда"), "user")
        Taxonomy.ensureSeed(kn)
        assertEquals("Еда", kn.taxon("food")!!.nameRu); assertEquals(n0, kn.taxaAll().size)
        // дубль (регистр, пробелы, смешанные алфавиты) не создаётся
        assertTrue(Taxonomy.add(repo, "cosmetics", " уход за ЛИЦОМ ") is Taxonomy.AddResult.Duplicate)
        // глубина не ограничена
        var parent = "cosmetics.face.sheet_mask"
        repeat(5) { i -> parent = (Taxonomy.add(repo, parent, "Уровень $i") as Taxonomy.AddResult.Added).node.id }
        assertEquals(8, Taxonomy.depth(parent, kn.taxaAll().associateBy { it.id }))
        // предложение Gemini — статус «предположение» до подтверждения
        val g = Taxonomy.add(repo, "electronics", "Умные часы", KnStatus.GUESS, "gemini") as Taxonomy.AddResult.Added
        assertEquals(KnStatus.GUESS, g.node.status)
        // цикл запрещён
        assertNotNull(Taxonomy.move(repo, "cosmetics", "cosmetics.face"))
        assertNotNull(Taxonomy.move(repo, "cosmetics", "cosmetics"))
        assertNull(Taxonomy.move(repo, g.node.id, "electronics.phones"))
        // финансовые категории из дерева не создаются
        assertTrue(db.dao().categoriesOnce().isEmpty())
    }

    // ---------------- правила ----------------

    @Test fun rules_fiveScopes_priorities_conflicts_onlyConfirmed() = runBlocking {
        Taxonomy.ensureSeed(kn)
        val taxa = kn.taxaAll().associateBy { it.id }
        val s = RuleEngine.Subject(productId = "p-1", productType = "sheet_face_mask", taxonId = "cosmetics.face.sheet_mask", merchantId = "m-kc")
        fun r(scope: String, cat: String, confirmed: Boolean = true, active: Boolean = true, taxon: String? = null) =
            RuleEngine.newRule(scope, s.copy(taxonId = taxon ?: s.taxonId), cat, confirmed = confirmed).copy(active = active)
        val all = mutableListOf(r(RuleScope.MERCHANT_ALL, "gifts"), r(RuleScope.TAXON, "beauty", taxon = "cosmetics"))
        // группа: ближайшая к товару сильнее общей
        all += r(RuleScope.TAXON, "face", taxon = "cosmetics.face")
        assertEquals("face", (RuleEngine.resolve(all, s, taxa) as RuleEngine.Decision.Apply).rule.categoryId)
        all += r(RuleScope.PRODUCT_TYPE, "masks")
        assertEquals("masks", (RuleEngine.resolve(all, s, taxa) as RuleEngine.Decision.Apply).rule.categoryId)
        all += r(RuleScope.MERCHANT_TYPE, "kc-masks")
        assertEquals("kc-masks", (RuleEngine.resolve(all, s, taxa) as RuleEngine.Decision.Apply).rule.categoryId)
        all += r(RuleScope.PRODUCT, "gift-for-anna")
        assertEquals("gift-for-anna", (RuleEngine.resolve(all, s, taxa) as RuleEngine.Decision.Apply).rule.categoryId)
        // неподтверждённое и выключенное не применяются
        val pending = listOf(r(RuleScope.PRODUCT, "x", confirmed = false), r(RuleScope.PRODUCT, "y", active = false))
        assertTrue(RuleEngine.resolve(pending, s, taxa) is RuleEngine.Decision.None)
        // два правила одного уровня с разными категориями — конфликт с объяснением, ничего не применяется
        val c = RuleEngine.resolve(listOf(r(RuleScope.PRODUCT, "a"), r(RuleScope.PRODUCT, "b")), s, taxa) { it ?: "" }
        assertTrue(c is RuleEngine.Decision.Conflict)
        assertTrue((c as RuleEngine.Decision.Conflict).why.contains("разные категории") && c.rules.size == 2)
        // одинаковая категория — не конфликт
        assertTrue(RuleEngine.resolve(listOf(r(RuleScope.PRODUCT, "a"), r(RuleScope.PRODUCT, "a")), s, taxa) is RuleEngine.Decision.Apply)
        // проверка условий
        assertNotNull(RuleEngine.validate(KnRule("r", RuleScope.MERCHANT_TYPE, merchantId = "m", categoryId = "c")) { true })
        assertNotNull(RuleEngine.validate(r(RuleScope.PRODUCT, "missing")) { it != "missing" })
        assertNull(RuleEngine.validate(r(RuleScope.PRODUCT, "ok")) { true })
    }

    @Test fun rules_history_disableDeleteAreLogged_softDelete() = runBlocking {
        val rule = RuleEngine.newRule(RuleScope.MERCHANT_ALL, RuleEngine.Subject(merchantId = "m-kc"), "gifts")
        repo.saveRule(null, rule, "user")
        repo.setRuleActive(rule.id, false); repo.setRuleActive(rule.id, true); repo.deleteRule(rule.id)
        assertEquals(listOf("create", "disable", "enable", "delete"), kn.logOf(rule.id).map { it.action })
        assertTrue(kn.rule(rule.id)!!.deleted)                         // мягкое удаление: запись есть
        assertTrue(kn.rulesApplicable().isEmpty())
        // в журнале — JSON до/после
        assertEquals(rule.id, JSONObject(kn.logOf(rule.id).first().afterJson!!).getString("id"))
    }

    // ---------------- источники и статусы ----------------

    @Test fun userConfirmed_notOverwrittenByLaterGuess_sourcesKept() = runBlocking {
        val p = product("MISSHA AIRY FIT TEA TREE 19G", brand = "MISSHA")
        // владелец подтвердил тип и группу
        repo.updateProductFacts(p.id, p.copy(productType = "sheet_face_mask", taxonId = "cosmetics.face.sheet_mask"), KnStatus.USER, "user", "user")
        // позже Gemini предположил другое — подтверждённое не меняется, пустое заполняется
        val after = repo.updateProductFacts(p.id, p.copy(productType = "cream", purpose = "уход за кожей лица", taxonId = "cosmetics.body"), KnStatus.GUESS, "gemini", "gemini")!!
        assertEquals("sheet_face_mask", after.productType)
        assertEquals("cosmetics.face.sheet_mask", after.taxonId)
        assertEquals("уход за кожей лица", after.purpose)
        val f = KnowledgeRepo.facts(after.factsJson)
        assertEquals(KnStatus.USER, f.getJSONObject("productType").getString("status"))
        assertEquals(KnStatus.GUESS, f.getJSONObject("purpose").getString("status"))
        assertEquals(KnStatus.USER, after.status)
        assertTrue(after.sourcesJson.contains("gemini") && after.sourcesJson.contains("user"))
        // неизвестное остаётся null
        assertNull(after.barcode); assertNull(after.volumeMl)
    }

    // ---------------- копия знаний и манифест ----------------

    @Test fun knowledgeBackup_roundtrip_linksChecked_userWins() = runBlocking {
        Taxonomy.ensureSeed(kn)
        val m = merchant("KC BAZAR", city = "Dhaka")
        val p = product("MISSHA AIRY FIT TEA TREE 19G", m.id, brand = "MISSHA")
        repo.updateProductFacts(p.id, p.copy(taxonId = "cosmetics.face.sheet_mask"), KnStatus.USER, "user", "user")
        val ruleOk = RuleEngine.newRule(RuleScope.PRODUCT, RuleEngine.Subject(productId = p.id), "cat-gifts")
        val ruleBroken = RuleEngine.newRule(RuleScope.MERCHANT_ALL, RuleEngine.Subject(merchantId = m.id), "cat-deleted")
        repo.saveRule(null, ruleOk, "user"); repo.saveRule(null, ruleBroken, "user")
        val json = KnowledgeBackup.toJson(kn, "gen-1")
        // «переустановка»: отдельная пустая база
        val fresh = Room.inMemoryDatabaseBuilder(ctx, AppDb::class.java).allowMainThreadQueries().build()
        val rep = KnowledgeBackup.restore(fresh.kn(), json) { it == "cat-gifts" }
        val k2 = fresh.kn()
        assertEquals(p.id, k2.product(p.id)!!.id)                                        // ID сохранились
        assertEquals("cosmetics.face.sheet_mask", k2.product(p.id)!!.taxonId)
        assertEquals(m.id, k2.merchant(m.id)!!.id)
        assertEquals(1, k2.productAliasesAll().size); assertEquals(1, k2.merchantAliasesAll().size)
        assertTrue(k2.rule(ruleOk.id)!!.active)
        assertFalse("правило без категории — выключено, категория не подставлена", k2.rule(ruleBroken.id)!!.active)
        assertEquals("cat-deleted", k2.rule(ruleBroken.id)!!.categoryId)
        assertTrue(rep.problems.any { it.contains(ruleBroken.id) })
        assertTrue(k2.logRecent(100).isNotEmpty())                                       // история перенесена
        assertEquals(65, k2.taxaAll().size)
        // подтверждённое на телефоне важнее более нового предположения из копии
        val local = k2.product(p.id)!!
        val remote = JSONObject(json).let { o ->
            val arr = o.getJSONArray("products")
            val pj = arr.getJSONObject(0)
            pj.put("taxonId", "cosmetics.body").put("updatedAt", local.updatedAt + 60_000).put("status", KnStatus.GUESS)
                .put("factsJson", JSONObject().put("taxonId", JSONObject().put("status", KnStatus.GUESS)).toString())
            o.toString()
        }
        KnowledgeBackup.restore(k2, remote) { true }
        assertEquals("cosmetics.face.sheet_mask", k2.product(p.id)!!.taxonId)
        // повреждённые ссылки: написание без товара пропускается, группа-цикл разрывается
        val bad = JSONObject(json)
        bad.getJSONArray("productAliases").put(KnJson.productAlias(KnProductAlias("ghost", "", "p-ghost", "ghost")))
        bad.getJSONArray("taxa").put(KnJson.taxon(KnTaxon("loop.a", "loop.b", "A"))).put(KnJson.taxon(KnTaxon("loop.b", "loop.a", "B")))
        val rep2 = KnowledgeBackup.restore(k2, bad.toString()) { true }
        assertNull(k2.productAliases("ghost").firstOrNull())
        assertTrue(rep2.problems.any { it.contains("цикл") })
        assertFalse(Taxonomy.wouldCycle("loop.a", k2.taxon("loop.a")!!.parentId, k2.taxaAll().associateBy { it.id }))
        assertNull(k2.product("p-ghost"))                                                 // товар не придуман
        fresh.close()
    }

    @Test fun manifest_integrity_versions_partialUpload() {
        val fin = """{"version":8,"generation":"g1","accounts":[]}"""
        val know = """{"kind":"knowledge","version":1,"generation":"g1"}"""
        val man = KnowledgeBackup.manifest("g1", listOf(KnowledgeBackup.entry("moneta-backup-d.json", "finance", 8, fin),
            KnowledgeBackup.entry("zeni-knowledge-d.json", "knowledge", 1, know)))
        fun check(m: String?, f: String?, k: String?) = KnowledgeBackup.check(m, f, k, Backup.VERSION, "moneta-backup-d.json", "zeni-knowledge-d.json")
        val ok = check(man, fin, know)
        assertTrue(ok.financeOk && ok.knowledgeOk && ok.consistent && ok.problems.isEmpty())
        // повреждение файла того же поколения — по контрольной сумме
        val broken = check(man, fin, know.replace("}", ",\"x\":1}"))
        assertTrue(broken.financeOk); assertFalse(broken.knowledgeOk); assertFalse(broken.consistent)
        // незавершённая загрузка: финансы уже новые (g2), манифест ещё старый — финансы годны, отмечено расхождение
        val partial = check(man, fin.replace("g1", "g2"), know)
        assertTrue(partial.financeOk); assertFalse(partial.consistent)
        // копия знаний не загрузилась — финансы восстанавливаются
        val noKn = check(man, fin, null)
        assertTrue(noKn.financeOk); assertFalse(noKn.knowledgeOk)
        // старая копия без манифеста
        val old = check(null, """{"version":6}""", null)
        assertTrue(old.financeOk); assertFalse(old.consistent)
        // копия новее приложения — не восстанавливается
        assertFalse(check(null, """{"version":99}""", null).financeOk)
        // повреждённый JSON финансов — стоп
        assertFalse(check(man, "{oops", know).financeOk)
    }

    @Test fun receiptItems_rawAndProductId_optional_oldJsonReads() {
        val items = listOf(ReceiptItem("Маска", 1.0, 250.0, 250.0, "Косметика", "o1", raw = "MISSHA AIRY FIT TEA TREE 19G", productId = "p-1"),
            ReceiptItem("Хлеб", 1.0, 90.0, 90.0, "Продукты"))
        val back = ReceiptAi.itemsFromJson(ReceiptAi.itemsToJson(items))
        assertEquals(items, back)
        val old = ReceiptAi.itemsFromJson("""[{"name":"Маска","qty":1,"price":250,"sum":250,"category":"Косметика","opId":"o1"}]""").single()
        assertNull(old.raw); assertNull(old.productId); assertEquals("o1", old.opId)
        assertFalse(ReceiptAi.itemsToJson(listOf(items[1])).contains("raw"))
    }

    // ---------------- проверки перед выпуском (замечания к 1.7) ----------------

    private fun v9File(name: String) {
        val schema = v9Schema()
        val helper = FrameworkSQLiteOpenHelperFactory().create(SupportSQLiteOpenHelper.Configuration.builder(ctx).name(name)
            .callback(object : SupportSQLiteOpenHelper.Callback(9) {
                override fun onCreate(db: SupportSQLiteDatabase) { schema.forEach { db.execSQL(it) } }
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            }).build())
        fillV9(helper.writableDatabase); helper.close()
    }

    @Test fun snapshot_walCommittedIncluded_uncommittedExcluded_integrityOk() {
        v9File("walsrc.db")
        val src = ctx.getDatabasePath("walsrc.db")
        val live = android.database.sqlite.SQLiteDatabase.openDatabase(src.path, null, android.database.sqlite.SQLiteDatabase.OPEN_READWRITE)
        live.enableWriteAheadLogging()
        live.rawQuery("PRAGMA wal_autocheckpoint=0", null).use { it.moveToFirst() }
        // подтверждённая запись — пока только в журнале WAL
        live.execSQL("INSERT INTO operations (id,type,amount,currency,amountBase,rate,accountId,categoryId,date,comment,tags,source,receiptId,updatedAt,deleted,rateManual,importKey,tripId) " +
            "VALUES ('o-wal','EXPENSE',1.5,'KZT',1.5,1.0,'a1','c1',200,'','','manual',NULL,1,0,0,NULL,NULL)")
        // незавершённая транзакция
        live.beginTransaction()
        live.execSQL("INSERT INTO operations (id,type,amount,currency,amountBase,rate,accountId,categoryId,date,comment,tags,source,receiptId,updatedAt,deleted,rateManual,importKey,tripId) " +
            "VALUES ('o-uncommitted','EXPENSE',9.0,'KZT',9.0,1.0,'a1','c1',300,'','','manual',NULL,1,0,0,NULL,NULL)")
        val dst = java.io.File(ctx.filesDir, "premigration/walsrc-v9.db")
        val check = MigrationGuard.snapshot(src, dst)
        live.endTransaction(); live.close()
        assertEquals("ok", check)
        assertFalse("копия — один самостоятельный файл", java.io.File(dst.path + "-wal").exists())
        val copy = android.database.sqlite.SQLiteDatabase.openDatabase(dst.path, null, android.database.sqlite.SQLiteDatabase.OPEN_READONLY)
        val ids = ArrayList<String>(); copy.rawQuery("SELECT id FROM operations ORDER BY id", null).use { c -> while (c.moveToNext()) ids += c.getString(0) }
        assertEquals(9, copy.version)
        copy.close()
        assertTrue("подтверждённое из WAL — в копии", "o-wal" in ids)
        assertFalse("незавершённое — нет", "o-uncommitted" in ids)
        // копия пригодна для восстановления: открывается Room и проходит миграцию с теми же данными
        val m = Room.databaseBuilder(ctx, AppDb::class.java, dst.path)
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11)
            .allowMainThreadQueries().build()
        runBlocking { assertTrue(m.dao().operationsOnce().any { it.id == "o-wal" }) }
        m.close()
    }

    @Test fun migration_rowLevelDiff_blocksSync_untilOwnerAllows() = runBlocking {
        val name = "rowdiff.db"
        v9File(name)
        val p = ctx.getSharedPreferences("moneta", 0)
        listOf(MigrationGuard.DONE, MigrationGuard.BEFORE, MigrationGuard.AFTER, MigrationGuard.ROWS, MigrationGuard.ALLOW)
            .forEach { p.edit().remove(MigrationGuard.key(it, name)).commit() }
        MigrationGuard.beforeOpen(ctx, name)
        assertEquals("ok", MigrationGuard.report(ctx, name)?.snapshotCheck ?: p.getString(MigrationGuard.key(MigrationGuard.SNAPSHOT_OK, name), null))
        val m = Room.databaseBuilder(ctx, AppDb::class.java, name)
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11)
            .allowMainThreadQueries().build()
        // имитация порчи при обновлении: изменились сумма одной операции и курс
        m.openHelper.writableDatabase.execSQL("UPDATE operations SET amount = 650.26 WHERE id = 'o1'")
        m.openHelper.writableDatabase.execSQL("UPDATE rates SET perUsd = 122.36 WHERE currency = 'BDT'")
        MigrationGuard.afterOpen(ctx, m, name)
        val r = MigrationGuard.report(ctx, name)!!
        assertTrue(r.diff.contains("table.operations")); assertTrue(r.diff.contains("table.rates"))
        assertTrue(r.rows.contains("operations: o1 — изменена"))
        assertTrue(r.rows.contains("rates: 2026-12-05|BDT — изменена"))
        assertNotNull("синхронизация остановлена", MigrationGuard.syncBlockReason(ctx, name))
        MigrationGuard.allowSync(ctx, name)
        assertNull(MigrationGuard.syncBlockReason(ctx, name))
        m.close()
    }

    @Test fun migration_fullTableHashes_coverEveryFinancialTable() {
        val q: (String) -> android.database.Cursor = { db.openHelper.readableDatabase.query(it) }
        val h = ControlTotals.tableHashes(q)
        assertEquals(ControlTotals.TABLES.keys.map { "table.$it" }, h.keys.toList())
    }

    @Test fun restore_neverResurrectsDeleted_skipsBrokenLinks_reportsThem() = runBlocking {
        val d = db.dao()
        val acc = AccountEntity(id = "a1", name = "Kaspi", currency = "KZT", updatedAt = 10)
        val closed = AccountEntity(id = "a2", name = "Старый", currency = "KZT", deleted = true, updatedAt = 50)
        val cat = CategoryEntity(id = "c1", name = "Продукты", type = OpType.EXPENSE, icon = "cart", color = 0, updatedAt = 10)
        val goneCat = CategoryEntity(id = "c9", name = "Удалённая", type = OpType.EXPENSE, icon = "x", color = 0, updatedAt = 50, deleted = true)
        d.upsertAccount(acc); d.upsertAccount(closed); d.upsertCategory(cat); d.upsertCategory(goneCat)
        val op = OperationEntity(id = "o1", type = OpType.EXPENSE, amount = 100.0, currency = "KZT", amountBase = 100.0, accountId = "a1", categoryId = "c1", date = 1, updatedAt = 10)
        d.upsertOperation(op.copy(deleted = true, updatedAt = 60))                 // удалена на телефоне
        val tr = TransferEntity(id = "t1", fromAccountId = "a1", toAccountId = "a2", fromAmount = 5.0, toAmount = 5.0, date = 1, updatedAt = 10)
        d.upsertTransfer(tr.copy(deleted = true, updatedAt = 60))
        // копия: старая версия удалённой операции, ещё и «более новая» правка, открытый счёт, живая удалённая категория,
        // операция без счёта и операция без категории
        val backup = Backup.toJson("KZT", listOf(acc, closed.copy(deleted = false, updatedAt = 99)),
            listOf(cat, goneCat.copy(deleted = false, updatedAt = 99)),
            listOf(op.copy(updatedAt = 99),
                op.copy(id = "o-noacc", accountId = "a-missing", updatedAt = 5),
                op.copy(id = "o-nocat", categoryId = "c-missing", updatedAt = 5),
                op.copy(id = "o-ok", updatedAt = 5)),
            listOf(tr.copy(updatedAt = 99)))
        Backup.restore(d, Backup.fromJson(backup))
        assertTrue("удалённая операция не вернулась", d.deletedOperationIds().contains("o1"))
        assertTrue(d.operationsOnce().none { it.id == "o1" })
        assertTrue("удалённый перевод не вернулся", d.transfersOnce().none { it.id == "t1" })
        assertTrue("закрытый счёт не открылся", d.allAccountsOnce().first { it.id == "a2" }.deleted)
        assertTrue("удалённая категория не вернулась", d.categoriesOnce().none { it.id == "c9" })
        val live = d.operationsOnce().map { it.id }
        assertTrue("o-ok" in live); assertFalse("o-noacc" in live); assertFalse("o-nocat" in live)
        val issues = RestoreIssues.all()
        assertEquals(setOf("o-noacc", "o-nocat"), issues.map { it.id }.toSet())
        assertTrue(issues.all { it.reason.startsWith("нет ") })
    }

    @Test fun sheetsPull_deletedOperationIsNotReturned() {
        val gone = setOf("o1")
        assertTrue(com.kurmashev.moneta.google.SheetRows.skipOpRow("o1", gone, null, "h", false))          // удалена — строка в таблице не возвращает
        assertTrue(com.kurmashev.moneta.google.SheetRows.skipOpRow("o1", gone, "old", "new", false))      // даже если строку правили в таблице
        assertTrue(com.kurmashev.moneta.google.SheetRows.skipOpRow("o2", emptySet(), "h", "h", true))     // не менялась
        assertTrue(com.kurmashev.moneta.google.SheetRows.skipOpRow("o3", emptySet(), "h", "h2", false))   // была и пропала в приложении
        assertFalse(com.kurmashev.moneta.google.SheetRows.skipOpRow("o4", emptySet(), "h", "h2", true))   // правка в таблице — берём
        assertFalse(com.kurmashev.moneta.google.SheetRows.skipOpRow("", emptySet(), null, "h", false))    // новая строка без ID — берём
    }
}
