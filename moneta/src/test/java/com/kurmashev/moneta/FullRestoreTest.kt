package com.kurmashev.moneta

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.work.testing.WorkManagerTestInitHelper
import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.google.GoogleSync
import com.kurmashev.moneta.knowledge.KnMerchant
import com.kurmashev.moneta.knowledge.KnowledgeBackup
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Полное восстановление после переустановки: данные телефона (стандартный набор новой установки) заменяются копией —
 * счета с порядком, категории, правила магазинов, база знаний, оформление и настройки; чеки телефона остаются;
 * в копию попадают настройки приложения (без входа в Google и таблицы) и свои фото-иконки.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FullRestoreTest {
    private lateinit var ctx: Context
    private lateinit var src: AppDb      // «старый телефон», с которого сделана копия
    private lateinit var db: AppDb       // «новая установка»

    @Before fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        WorkManagerTestInitHelper.initializeTestWorkManager(ctx)
        MonetaApp.instance.prefs.baseCurrency = "KZT"
        listOf("appearance", "moneta", "iconstudio", "period").forEach { ctx.getSharedPreferences(it, 0).edit().clear().commit() }
        MonetaApp.instance.prefs.baseCurrency = "KZT"
        src = Room.inMemoryDatabaseBuilder(ctx, AppDb::class.java).allowMainThreadQueries().build()
        db = Room.inMemoryDatabaseBuilder(ctx, AppDb::class.java).allowMainThreadQueries().build()
    }

    @After fun tearDown() { src.close(); db.close() }

    private val cafe = CategoryEntity("cat-cafe", "Кафе и рестораны", OpType.EXPENSE, "restaurant", 0xFFE8774A, sort = 3)
    private val canteen = CategoryEntity("cat-canteen", "Столовая", OpType.EXPENSE, "restaurant", 0xFF123456, parentId = "cat-cafe", sort = 0)

    /** Старый телефон: два счёта в своём порядке, категория с подкатегорией, операция, правило магазина, продавец в базе знаний */
    private suspend fun oldPhoneBackup(): Pair<String, String> {
        val d = src.dao()
        d.upsertAccount(AccountEntity(id = "acc-kaspi", name = "Kaspi Gold", currency = "KZT", sort = 0))
        d.upsertAccount(AccountEntity(id = "acc-cash", name = "Наличные", currency = "KZT", sort = 1))
        d.upsertCategories(listOf(cafe, canteen))
        d.upsertOperation(OperationEntity(id = "op-1", type = OpType.EXPENSE, amount = 2500.0, currency = "KZT", amountBase = 2500.0,
            accountId = "acc-kaspi", categoryId = "cat-canteen", date = 1_765_500_000_000, source = Source.MANUAL))
        d.upsertMerchantRules(listOf(MerchantRuleEntity("royal world", OpType.EXPENSE, "cat-canteen")))
        src.kn().upsertMerchants(listOf(KnMerchant("m-royal", "Royal World", "royal world")))
        val fin = Backup.toJson("KZT", d.allAccountsOnce(), d.categoriesOnce(), d.operationsOnce(), d.transfersOnce(),
            merchantRules = d.merchantRulesOnce(), settings = mapOf(
                PrefsBackup.APPEARANCE to JSONObject().put("accMode", JSONObject().put("s", "manual")).toString(),
                PrefsBackup.APP to JSONObject().put("receiptMode", JSONObject().put("s", "items")).toString()))
        return fin to KnowledgeBackup.toJson(src.kn(), "gen-1")
    }

    @Test fun fullRestore_replacesFreshInstallSet_keepsOrderRulesKnowledge_andPhoneReceipts() = runBlocking {
        val (fin, kn) = oldPhoneBackup()
        // новая установка: стандартный набор, чек и правило, заведённые уже на новом телефоне, продавец «Royal World» заново
        val d = db.dao()
        Seed.run(d, "KZT")
        val seededCafe = d.categoriesOnce().first { it.name == "Кафе и рестораны" }
        d.upsertReceipt(ReceiptEntity(id = "r-today", date = 1L, store = "Magnum", total = 100.0, currency = "KZT", accountId = "x",
            imagePath = "", itemsJson = "[]"))
        d.upsertMerchantRules(listOf(MerchantRuleEntity("magnum", OpType.EXPENSE, seededCafe.id)))
        db.kn().upsertMerchants(listOf(KnMerchant("m-new", "Royal World", "royal world")))
        ctx.getSharedPreferences("appearance", 0).edit().putBoolean("touched", true).putString("accMode", "alpha").commit()

        val (n, rep) = Backup.replaceAll(db, Backup.fromJson(fin), kn)
        assertTrue(n > 0)
        // счета и категории — только из копии, с порядком; стандартного набора больше нет
        assertEquals(listOf("acc-kaspi" to 0, "acc-cash" to 1), d.allAccountsOnce().sortedBy { it.sort }.map { it.id to it.sort })
        assertEquals(setOf("cat-cafe", "cat-canteen"), d.categoriesOnce().map { it.id }.toSet())
        assertEquals("cat-canteen", d.operationsOnce().single().categoryId)
        // правило копии и правило нового телефона (категория найдена по названию «Кафе и рестораны»)
        val rules = d.merchantRulesOnce().associate { it.merchant to it.categoryId }
        assertEquals("cat-canteen", rules["royal world"]); assertEquals("cat-cafe", rules["magnum"])
        // чек нового телефона остался
        assertTrue(d.receipt("r-today") != null)
        // база знаний — из копии (двойника «Royal World» нет)
        assertEquals(listOf("m-royal"), db.kn().merchantsAll().map { it.id })
        assertTrue(rep != null)
        // оформление и настройки — из копии, даже если на телефоне их уже меняли
        assertEquals("manual", ctx.getSharedPreferences("appearance", 0).getString("accMode", null))
        assertEquals("items", ctx.getSharedPreferences("moneta", 0).getString("receiptMode", null))
    }

    @Test fun fullRestore_failureInsideTransaction_leavesPhoneDataAsItWas() = runBlocking {
        val (fin, _) = oldPhoneBackup()
        val d = db.dao()
        Seed.run(d, "KZT")
        val before = d.categoriesOnce().map { it.id }.toSet()
        // копия знаний не читается → ошибка внутри транзакции → всё откатывается
        val r = runCatching { Backup.replaceAll(db, Backup.fromJson(fin), "{не json") }
        assertTrue(r.isFailure)
        assertEquals(before, d.categoriesOnce().map { it.id }.toSet())
        assertEquals(2, d.allAccountsOnce().size)
    }

    @Test fun seed_onEmptyDatabase_offersRestore_butNotWhenDataExists() = runBlocking {
        val p = MonetaApp.instance.prefs
        p.restoreOffer = false
        Seed.run(db.dao(), "KZT")
        assertTrue(p.restoreOffer)
        p.restoreOffer = false
        Seed.run(db.dao(), "KZT")         // база уже не пустая — не новая установка
        assertFalse(p.restoreOffer)
    }

    @Test fun appSettings_inBackup_onlyWhitelisted_mergeKeepsOwn_fullOverwrites() {
        ctx.getSharedPreferences("moneta", 0).edit().putString("receiptMode", "items").putString("subMode", "on")
            .putString("sheetId", "SECRET-SHEET").putString("googleEmail", "me@example.com").putLong("lastSync", 5).commit()
        val json = Backup.currentSettings()[PrefsBackup.APP]!!
        assertTrue(json.contains("receiptMode")); assertTrue(json.contains("subMode"))
        assertFalse(json.contains("sheetId")); assertFalse(json.contains("SECRET")); assertFalse(json.contains("googleEmail")); assertFalse(json.contains("lastSync"))
        val p = ctx.getSharedPreferences("moneta", 0)
        p.edit().clear().putString("receiptMode", "total").commit()
        // обычное восстановление: своё главнее, недостающее добавляется
        PrefsBackup.restorePrefs(ctx, PrefsBackup.APP, json, overwrite = false, only = PrefsBackup.APP_KEYS)
        assertEquals("total", p.getString("receiptMode", null)); assertEquals("on", p.getString("subMode", null))
        // полное: из копии
        PrefsBackup.restorePrefs(ctx, PrefsBackup.APP, json, overwrite = true, only = PrefsBackup.APP_KEYS)
        assertEquals("items", p.getString("receiptMode", null))
        // ключ вне белого списка из копии не пишется
        PrefsBackup.restorePrefs(ctx, PrefsBackup.APP, JSONObject().put("sheetId", JSONObject().put("s", "evil")).toString(), true, PrefsBackup.APP_KEYS)
        assertNull(p.getString("sheetId", null))
    }

    @Test fun iconFiles_roundTrip_rejectsUnsafeNames() {
        val dir = File(ctx.filesDir, "icons").apply { mkdirs() }
        File(dir, "abc123.webp").writeBytes(byteArrayOf(1, 2, 3))
        val json = PrefsBackup.exportIconFiles(ctx)
        File(dir, "abc123.webp").delete()
        assertEquals(1, PrefsBackup.restoreIconFiles(ctx, json, overwrite = false))
        assertEquals(3, File(dir, "abc123.webp").length())
        val bad = JSONObject().put("../evil.webp", "AQID").put("x.txt", "AQID").toString()
        assertEquals(0, PrefsBackup.restoreIconFiles(ctx, bad, overwrite = true))
        assertFalse(File(ctx.filesDir, "evil.webp").exists())
    }

    @Test fun backupLabels_forDayCopies_andSafetyCopies() {
        assertEquals("2026-12-12", GoogleSync.backupLabel("moneta-backup-2026-12-12.json"))
        assertEquals("2026-12-13 15:30", GoogleSync.backupLabel("zeni-safety-2026-12-13-1530.json"))
    }
}
