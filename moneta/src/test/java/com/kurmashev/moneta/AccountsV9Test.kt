package com.kurmashev.moneta

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.work.testing.WorkManagerTestInitHelper
import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.google.SheetRows
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * База v9: тип счёта и избранное (согласовано владельцем 06.12.2026).
 * Проверяется: миграция 8 → 9 на данных с закрытым счётом, суммы, ID и история не меняются;
 * старая резервная копия (v3) восстанавливается; новая (v4) сохраняет тип и избранное;
 * строка листа «Счета» — два новых столбца строго в конце; разбор типа из таблицы.
 */

/** Таблицы журнала уведомлений появились в v11 — в схемах более ранних версий их нет */
private val V11_TABLES = listOf("push_log", "push_link", "transfer_routes")
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AccountsV9Test {

    private lateinit var ctx: Context

    @Before fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        WorkManagerTestInitHelper.initializeTestWorkManager(ctx)
        MonetaApp.instance.prefs.baseCurrency = "KZT"
    }

    /** Схема v8 = нынешняя без двух столбцов счёта */
    private fun v8Schema(): List<String> {
        val tmp = Room.databaseBuilder(ctx, AppDb::class.java, "schema-v9.db").allowMainThreadQueries().build()
        val sql = ArrayList<String>()
        tmp.openHelper.writableDatabase.query("SELECT sql FROM sqlite_master WHERE sql IS NOT NULL AND name NOT IN ('room_master_table','android_metadata','sqlite_sequence')").use { c ->
            while (c.moveToNext()) sql += c.getString(0)
        }
        tmp.close()
        return sql.filter { s -> V11_TABLES.none { s.contains("`$it`") } }.map { s ->
            if (s.contains("TABLE `accounts`")) s.replace(Regex(",\\s*`kind` TEXT NOT NULL"), "").replace(Regex(",\\s*`favorite` INTEGER NOT NULL"), "")
            else s
        }.also { l -> assertTrue(l.none { it.contains("`kind`") || it.contains("`favorite`") }) }
    }

    @Test fun migration8to9_keepsMoneyIdsHistoryAndClosedAccounts() = runBlocking {
        val schema = v8Schema()
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(ctx).name("mig9.db").callback(object : SupportSQLiteOpenHelper.Callback(8) {
                override fun onCreate(db: SupportSQLiteDatabase) { schema.forEach { db.execSQL(it) } }
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            }).build())
        val w = helper.writableDatabase
        w.execSQL("INSERT INTO accounts (id,name,currency,initialBalance,icon,color,hidden,sort,updatedAt,deleted,aliases) VALUES ('a1','Kaspi Gold','KZT',1234.56,'card',0,0,0,1,0,'Kaspi Gold, *1234')")
        w.execSQL("INSERT INTO accounts (id,name,currency,initialBalance,icon,color,hidden,sort,updatedAt,deleted,aliases) VALUES ('a2','KASPI DEPOSIT','KZT',0.0,'bank',0,0,1,2,1,'')")
        w.execSQL("INSERT INTO operations (id,type,amount,currency,amountBase,rate,accountId,categoryId,date,comment,tags,source,receiptId,updatedAt,deleted,rateManual,importKey,tripId) " +
            "VALUES ('o1','EXPENSE',650.25,'KZT',650.25,1.0,'a2','c1',100,'','','manual',NULL,1,0,0,NULL,NULL)")
        w.execSQL("INSERT INTO transfers (id,fromAccountId,toAccountId,fromAmount,toAmount,date,comment,updatedAt,deleted,importKey) VALUES ('t1','a1','a2',100.1,100.1,50,'',1,0,NULL)")
        helper.close()

        val db = Room.databaseBuilder(ctx, AppDb::class.java, "mig9.db")
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11)
            .allowMainThreadQueries().build()
        val d = db.dao()
        val all = d.allAccountsOnce().associateBy { it.id }
        assertEquals(setOf("a1", "a2"), all.keys)                       // ID не изменились, счета не объединены
        assertEquals(1234.56, all.getValue("a1").initialBalance, 0.0)   // суммы не изменились
        assertEquals("Kaspi Gold, *1234", all.getValue("a1").aliases)
        assertTrue(all.getValue("a2").deleted)                           // закрытый счёт остался закрытым
        all.values.forEach { assertEquals("", it.kind); assertFalse(it.favorite) }   // «Не указан», не избранный
        assertEquals("Тип не угадывается по названию", "", all.getValue("a2").kind)
        val o = d.operationsOnce().single()
        assertEquals(650.25, o.amount, 0.0); assertEquals("a2", o.accountId)
        val t = d.transfersOnce().single()
        assertEquals(100.1, t.fromAmount, 0.0); assertEquals("a1", t.fromAccountId); assertEquals("a2", t.toAccountId)
        db.close()
    }

    @Test fun oldBackupV3_restoresWithDefaults() {
        val v3 = """{"app":"ZENI","version":3,"base":"KZT","accounts":[
            {"id":"a1","name":"Наличные","currency":"KZT","initialBalance":10.5,"icon":"wallet","color":0,"hidden":false,"sort":0,"updatedAt":5,"deleted":false,"aliases":""},
            {"id":"a2","name":"Старый","currency":"USD","initialBalance":0,"icon":"card","color":0,"hidden":false,"sort":1,"updatedAt":6,"deleted":true}
        ],"categories":[],"operations":[],"transfers":[]}"""
        val c = Backup.fromJson(v3)
        assertEquals(2, c.accounts.size)
        c.accounts.forEach { assertEquals("", it.kind); assertFalse(it.favorite) }
        assertTrue(c.accounts.single { it.id == "a2" }.deleted)
        assertEquals(10.5, c.accounts.single { it.id == "a1" }.initialBalance, 0.0)
    }

    @Test fun backupV4_keepsKindAndFavorite() {
        val acc = AccountEntity(id = "a1", name = "Kaspi Gold", currency = "KZT", kind = "card", favorite = true)
        val c = Backup.fromJson(Backup.toJson("KZT", listOf(acc), emptyList(), emptyList(), emptyList()))
        assertEquals("card", c.accounts.single().kind)
        assertTrue(c.accounts.single().favorite)
    }

    @Test fun accountsSheet_newColumnsAtTheEnd() {
        assertEquals(13, SheetRows.ACCOUNTS_HEADER.size)
        assertEquals(listOf("ID", "Счёт", "Валюта", "Начальный остаток", "Баланс", "Баланс в основной", "Не в итого", "Иконка",
            "Названия в уведомлениях", "Закрыт"), SheetRows.ACCOUNTS_HEADER.take(10))   // старые столбцы на своих местах
        assertEquals(listOf("Тип", "Избранное", "Порядок"), SheetRows.ACCOUNTS_HEADER.drop(10))
        val row = SheetRows.accountRow(AccountEntity(id = "a", name = "x", currency = "KZT", kind = "deposit", favorite = true, sort = 7), 1.0, 1.0)
        assertEquals(13, row.size); assertEquals("deposit", row[10]); assertEquals("да", row[11]); assertEquals(7, row[12])
        val none = SheetRows.accountRow(AccountEntity(id = "b", name = "y", currency = "KZT"), 0.0, 0.0)
        assertEquals("", none[10]); assertEquals("", none[11])
        // категории: «Порядок» — последним столбцом, прежние на своих местах
        val h = SheetRows.categoriesHeader("KZT")
        assertEquals(listOf("ID", "Название", "Тип", "Иконка", "Цвет", "Родитель"), h.take(6)); assertEquals("Порядок", h.last())
        val cr = SheetRows.categoryRow(CategoryEntity(id = "c", name = "Хлеб", type = OpType.EXPENSE, icon = "cart", color = 0, sort = 4))
        assertEquals(h.size, cr.size); assertEquals(4, cr.last())
    }

    @Test fun kindParse_acceptsIdOrRussianName_unknownIsNone() {
        assertEquals("card", AccountKind.parse("card"))
        assertEquals("debt", AccountKind.parse("Долги и обязательства"))
        assertEquals("ewallet", AccountKind.parse(" электронные кошельки "))
        assertEquals("", AccountKind.parse("Kaspi"))
        assertEquals("", AccountKind.parse(""))
        assertEquals("Не указан", AccountKind.label(""))
        assertEquals(10, AccountKind.ALL.size)
    }
}
