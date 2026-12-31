package com.kurmashev.moneta

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.work.testing.WorkManagerTestInitHelper
import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.push.PushProcessor
import com.kurmashev.moneta.ui.shownStatus
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * BANK-002 (v11): миграция v10 → v11 на настоящих данных (только новые таблицы, финансовые данные не меняются)
 * и журнал банковских уведомлений: что записано, со связями; проверка → подтверждение; дубли; одноразовые коды не сохраняются;
 * «распознать заново» ничего не создаёт.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PushJournalTest {
    private lateinit var ctx: Context
    private val dao get() = MonetaApp.dao
    private val NEW_TABLES = listOf("push_log", "push_link", "transfer_routes")

    @Before fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        WorkManagerTestInitHelper.initializeTestWorkManager(ctx)
        MonetaApp.instance.prefs.baseCurrency = "KZT"
    }

    // ---------------- Миграция v10 → v11 ----------------

    /** Схема v10 = нынешняя (v11) без новых таблиц журнала */
    private fun v10Schema(): List<String> {
        val tmp = Room.databaseBuilder(ctx, AppDb::class.java, "schema-v11.db").allowMainThreadQueries().build()
        val sql = ArrayList<String>()
        tmp.openHelper.writableDatabase.query("SELECT sql FROM sqlite_master WHERE sql IS NOT NULL AND name NOT IN ('room_master_table','android_metadata','sqlite_sequence')").use { c ->
            while (c.moveToNext()) sql += c.getString(0)
        }
        tmp.close()
        return sql.filter { s -> NEW_TABLES.none { s.contains("`$it`") } }
            .also { l -> assertTrue(l.none { s -> s.contains("push_log") || s.contains("push_link") || s.contains("transfer_routes") }) }
    }

    private fun fillV10(w: SupportSQLiteDatabase) {
        w.execSQL("INSERT INTO accounts (id,name,currency,initialBalance,icon,color,hidden,sort,updatedAt,deleted,aliases,kind,favorite) VALUES ('a1','Kaspi Gold','KZT',1234.56,'card',0,0,0,1,0,'','card',1)")
        w.execSQL("INSERT INTO accounts (id,name,currency,initialBalance,icon,color,hidden,sort,updatedAt,deleted,aliases,kind,favorite) VALUES ('a2','Старый','USD',10.0,'bank',0,0,1,2,1,'','',0)")
        w.execSQL("INSERT INTO categories (id,name,type,icon,color,parentId,sort,updatedAt,deleted) VALUES ('c1','Продукты','EXPENSE','cart',0,NULL,0,1,0)")
        w.execSQL("INSERT INTO categories (id,name,type,icon,color,parentId,sort,updatedAt,deleted) VALUES ('c2','KC BAZAR','EXPENSE','cart',0,'c1',0,1,0)")
        w.execSQL("INSERT INTO operations (id,type,amount,currency,amountBase,rate,accountId,categoryId,date,comment,tags,source,receiptId,updatedAt,deleted,rateManual,importKey,tripId) " +
            "VALUES ('o1','EXPENSE',650.25,'KZT',650.25,1.0,'a1','c2',100,'KC BAZAR','fx:23.20 USD@474.2','push',NULL,1,0,0,NULL,NULL)")
        w.execSQL("INSERT INTO operations (id,type,amount,currency,amountBase,rate,accountId,categoryId,date,comment,tags,source,receiptId,updatedAt,deleted,rateManual,importKey,tripId) " +
            "VALUES ('o2','EXPENSE',5.0,'USD',2500.0,500.0,'a2','c1',90,'','','manual',NULL,1,1,0,NULL,NULL)")
        w.execSQL("INSERT INTO transfers (id,fromAccountId,toAccountId,fromAmount,toAmount,date,comment,updatedAt,deleted,importKey) VALUES ('t1','a1','a2',100.1,0.2,50,'',1,0,NULL)")
        w.execSQL("INSERT INTO merchant_rules (merchant,type,categoryId) VALUES ('kc bazar','EXPENSE','c2')")
        w.execSQL("INSERT INTO rates (date,currency,perUsd) VALUES ('2026-12-05','KZT',503.1)")
        w.execSQL("INSERT INTO source_rules (sourceKey,name,accountId,trust) VALUES ('kz.kaspi','Kaspi','a1',1)")
        w.execSQL("INSERT INTO push_inbox (id,time,sourceKey,app,title,text,amount,currency,type,merchant,score,status,accountId,toAccountId,reason) " +
            "VALUES ('p1',1,'kz.kaspi','Kaspi','Kaspi Gold','Покупка 900 ₸',900.0,'KZT','EXPENSE','',3,0,'a1',NULL,'Нет категории')")
    }

    @Test fun migration10to11_onlyAddsTables_financialDataUnchanged_controlTotalsEqual() = runBlocking {
        val schema = v10Schema()
        val name = "mig11.db"
        val helper = FrameworkSQLiteOpenHelperFactory().create(SupportSQLiteOpenHelper.Configuration.builder(ctx).name(name)
            .callback(object : SupportSQLiteOpenHelper.Callback(10) {
                override fun onCreate(db: SupportSQLiteDatabase) { schema.forEach { db.execSQL(it) } }
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            }).build())
        fillV10(helper.writableDatabase)
        // полные отпечатки всех таблиц, кроме новых, — до миграции
        val before = HashMap<String, List<String>>()
        helper.readableDatabase.query("SELECT name FROM sqlite_master WHERE type='table' AND name NOT IN ('android_metadata','sqlite_sequence')").use { c ->
            while (c.moveToNext()) before[c.getString(0)] = emptyList()
        }
        before.keys.toList().forEach { t -> before[t] = dump(helper.readableDatabase, t) }
        helper.close()

        val p = ctx.getSharedPreferences("moneta", 0)
        val g = MigrationGuard.GEN11
        MigrationGuard.beforeOpen(ctx, name, gen = g)
        val r0 = p.all.keys.filter { it.contains("mig11") }
        assertTrue("снимок и показатели «до» сохранены под своим поколением: $r0", r0.isNotEmpty())

        // Room выполнит миграцию и сверит схему с сущностями целиком — при расхождении будет исключение
        val m = Room.databaseBuilder(ctx, AppDb::class.java, name)
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11)
            .allowMainThreadQueries().build()
        MigrationGuard.afterOpen(ctx, m, name, gen = g)
        val r = MigrationGuard.report(ctx, name, gen = g)!!
        assertTrue("контрольные показатели до и после совпадают: ${r.diff}", r.diff.isEmpty())
        assertTrue("построчных расхождений нет: ${r.rows}", r.rows.isEmpty())
        assertEquals(11, r.toVersion)
        assertNull("синхронизация не остановлена", MigrationGuard.syncBlockReason(ctx, name))
        assertNotNull(r.snapshot)

        // все прежние таблицы — байт в байт те же строки
        val sdb = m.openHelper.readableDatabase
        before.forEach { (t, rows) -> if (t != "room_master_table") assertEquals("таблица $t не изменилась", rows, dump(sdb, t)) }
        // новые таблицы созданы и пусты (старые уведомления не восстанавливаются)
        NEW_TABLES.forEach { t -> sdb.query("SELECT COUNT(*) FROM $t").use { c -> c.moveToFirst(); assertEquals(0, c.getInt(0)) } }
        assertEquals(11, sdb.version)
        // данные на месте и читаются
        val d = m.dao()
        assertEquals(650.25, d.operationsOnce().first { it.id == "o1" }.amount, 0.0)
        assertEquals(1, d.pendingPush(0, 10).size)
        assertTrue(d.pushLogOnce().isEmpty())
        // повторный запуск ничего не делает
        MigrationGuard.beforeOpen(ctx, name, gen = g)
        assertNull(MigrationGuard.syncBlockReason(ctx, name))
        m.close()
    }

    private fun dump(db: SupportSQLiteDatabase, table: String): List<String> {
        val rows = ArrayList<String>()
        db.query("SELECT * FROM `$table`").use { c ->
            while (c.moveToNext()) rows += (0 until c.columnCount).joinToString("|") { i ->
                when (c.getType(i)) {
                    android.database.Cursor.FIELD_TYPE_NULL -> "∅"
                    android.database.Cursor.FIELD_TYPE_BLOB -> c.getBlob(i).contentToString()
                    else -> c.getString(i)
                }
            }
        }
        return rows.sorted()
    }

    // ---------------- Журнал ----------------

    private suspend fun setup(): AccountEntity {
        listOf("Продукты" to "cart", "Другое" to "other").forEach { (n, i) ->
            dao.upsertCategory(CategoryEntity(name = n, type = OpType.EXPENSE, icon = i, color = 0))
        }
        val acc = AccountEntity(name = "Kaspi Gold", currency = "KZT")
        dao.upsertAccount(acc)
        return acc
    }

    @Test fun autoOperation_isLogged_withLink_andCardFields() = runBlocking {
        val acc = setup()
        val t = System.currentTimeMillis()
        assertTrue(PushProcessor.handle(dao, "KZT", "kz.kaspi.mobile", "Kaspi.kz", "Kaspi Gold",
            "Покупка 12 450 ₸ SUPERMARKET. Доступно 487 400 ₸", t, "k1"))
        val op = dao.operationsOnce().single()
        val l = dao.pushLogOnce().single()
        assertEquals(PushStatus.AUTO, l.status)
        assertEquals(12450.0, l.amount!!, 0.0); assertEquals("KZT", l.currency)
        assertEquals(487400.0, l.balance!!, 0.0)
        assertEquals(acc.id, l.accountId); assertEquals(op.categoryId, l.categoryId)
        assertEquals("k1", l.notifKey); assertEquals("kz.kaspi.mobile", l.pkg); assertEquals(t, l.postedAt)
        assertEquals("Покупка 12 450 ₸ SUPERMARKET. Доступно 487 400 ₸", l.text)
        assertEquals(PUSH_PARSER_VERSION, l.parser)
        val link = dao.linksOfLog(l.id).single()
        assertEquals(op.id, link.refId); assertEquals(PushLinkEntity.OP, link.kind)
        // операция → уведомление
        assertEquals(l.id, dao.logsOfRefOnce(op.id).single().id)
        // Android повторил то же уведомление — вторая строка журнала и вторая операция не появляются
        PushProcessor.handle(dao, "KZT", "kz.kaspi.mobile", "Kaspi.kz", "Kaspi Gold",
            "Покупка 12 450 ₸ SUPERMARKET. Доступно 487 400 ₸", t + 1000, "k1")
        assertEquals(1, dao.pushLogOnce().size); assertEquals(1, dao.operationsOnce().size)
    }

    @Test fun duplicate_fromSecondChannel_isLoggedAsDuplicate_noSecondOperation() = runBlocking {
        setup()
        val t = System.currentTimeMillis()
        PushProcessor.handle(dao, "KZT", "kz.kaspi.mobile", "Kaspi.kz", "Kaspi Gold", "Покупка 2 000 ₸ MAGNUM", t, "push")
        // второй канал — SMS банка (раньше тест слал второе уведомление тем же приложением: это могла быть вторая покупка)
        PushProcessor.handle(dao, "KZT", "com.google.android.apps.messaging", "Сообщения", "KASPI", "Kaspi Gold: Покупка 2 000 ₸ MAGNUM", t + 30_000, "sms")
        assertEquals(1, dao.operationsOnce().size)
        val logs = dao.pushLogOnce()
        assertEquals(2, logs.size)
        val dup = logs.single { it.notifKey == "sms" }
        assertEquals(PushStatus.DUPLICATE, dup.status)
        assertTrue(dup.reason.isNotBlank())
        assertTrue(dao.linksOfLog(dup.id).isEmpty())
    }

    @Test fun otpAndNonFinancial_areNotStored() = runBlocking {
        setup()
        val t = System.currentTimeMillis()
        PushProcessor.handle(dao, "KZT", "kz.kaspi.mobile", "Kaspi.kz", "Kaspi.kz", "Код подтверждения: 4821. Никому не сообщайте код", t, "otp")
        PushProcessor.handle(dao, "KZT", "com.whatsapp", "WhatsApp", "Мама", "Купи хлеба", t, "chat")
        assertTrue(dao.pushLogOnce().isEmpty())
        assertTrue(dao.operationsOnce().isEmpty())
    }

    @Test fun review_thenConfirm_becomesManual_withLink_dismiss_becomesRejected() = runBlocking {
        setup()
        dao.upsertAccount(AccountEntity(name = "Halyk Bank", currency = "KZT"))
        val t = System.currentTimeMillis()
        // счёт не понятен — на проверку
        PushProcessor.handle(dao, "KZT", "com.some.wallet", "Wallet", "Wallet", "Покупка 3 300 ₸ ANYSHOP", t, "r1")
        val l = dao.pushLogOnce().single()
        assertEquals(PushStatus.REVIEW, l.status)
        val item = dao.pendingPush(0, Long.MAX_VALUE).single()
        assertEquals(item.id, l.inboxId)
        assertTrue(dao.operationsOnce().isEmpty())

        val acc = dao.accountsOnce().first { it.name == "Kaspi Gold" }
        val cat = dao.categoriesOnce().first { it.name == "Продукты" }
        PushProcessor.confirm(dao, "KZT", item, OpType.EXPENSE, 3300.0, acc, cat, false)
        val op = dao.operationsOnce().single()
        val l2 = dao.logById(l.id)!!
        assertEquals(PushStatus.MANUAL, l2.status)
        assertEquals(acc.id, l2.accountId)
        assertEquals(op.id, dao.linksOfLog(l.id).single().refId)

        // второе — отклонено
        PushProcessor.handle(dao, "KZT", "com.some.wallet", "Wallet", "Wallet", "Покупка 7 777 ₸ OTHER", t + 3_600_000, "r2")
        val item2 = dao.pendingPush(0, Long.MAX_VALUE).single()
        PushProcessor.dismiss(dao, item2, false)
        assertEquals(PushStatus.REJECTED, dao.logByInbox(item2.id)!!.status)
        assertEquals(1, dao.operationsOnce().size)
    }

    @Test fun twoSidesOfTransfer_bothLoggedAndLinkedToOneTransfer() = runBlocking {
        val kaspi = setup()
        val dep = AccountEntity(name = "Депозит Отбасы", currency = "KZT"); dao.upsertAccount(dep)
        val t = System.currentTimeMillis()
        PushProcessor.handle(dao, "KZT", "kz.kaspi.mobile", "Kaspi.kz", "Kaspi Gold", "Перевод 70 000 ₸ клиенту", t, "a")
        PushProcessor.handle(dao, "KZT", "kz.otbasy", "Отбасы", "Депозит Отбасы", "Поступил перевод 70 000 ₸", t + 60_000, "b")
        val tr = dao.transfersOnce().single()
        assertEquals(kaspi.id, tr.fromAccountId)
        val logs = dao.pushLogOnce()
        assertEquals(2, logs.size)
        assertTrue(logs.all { it.status == PushStatus.AUTO })
        assertEquals(2, dao.pushLinksOnce().count { it.refId == tr.id && it.kind == PushLinkEntity.TRANSFER })
    }

    @Test fun reparse_createsNothing_deletedOperation_showsAsDeleted() = runBlocking {
        setup()
        PushProcessor.handle(dao, "KZT", "kz.kaspi.mobile", "Kaspi.kz", "Kaspi Gold", "Покупка 5 000 ₸ MAGNUM", System.currentTimeMillis(), "x")
        val l = dao.pushLogOnce().single()
        val opsBefore = dao.operationsOnce()
        val r = PushProcessor.reparseLog(dao, l)!!
        assertEquals(5000.0, r.parsed.amount, 0.0)
        assertEquals(l.accountId, r.accountId)
        assertEquals("переразбор ничего не записал", opsBefore, dao.operationsOnce())
        assertEquals(1, dao.pushLogOnce().size); assertEquals(0, dao.transfersOnce().size)

        val links = dao.linksOfLog(l.id)
        assertEquals(PushStatus.AUTO, shownStatus(l, links, dao.operationsOnce().map { it.id }.toSet()))
        dao.upsertOperation(opsBefore.single().copy(deleted = true))
        assertEquals(PushStatus.OP_DELETED, shownStatus(l, links, dao.operationsOnce().map { it.id }.toSet()))
    }
}
