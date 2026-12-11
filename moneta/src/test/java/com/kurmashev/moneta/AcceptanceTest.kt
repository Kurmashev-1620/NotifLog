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
import com.kurmashev.moneta.receipt.ReceiptAi
import com.kurmashev.moneta.receipt.ReceiptDup
import com.kurmashev.moneta.receipt.ReceiptItem
import com.kurmashev.moneta.receipt.ReceiptPlan
import com.kurmashev.moneta.receipt.ReceiptSaver
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Приёмочные проверки на настоящей базе Room в эмулированном Android (Robolectric):
 * миграция v7 → v8 на данных, подтверждение чека (идемпотентность, одно списание, привязка к уведомлению, удаление),
 * обработка уведомлений через PushProcessor с базой (счёт из заголовка, перевод из двух уведомлений, чек → уведомление).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AcceptanceTest {

    private lateinit var ctx: Context
    private val dao get() = MonetaApp.dao

    @Before fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        WorkManagerTestInitHelper.initializeTestWorkManager(ctx)
        MonetaApp.instance.prefs.baseCurrency = "KZT"
    }

    // ---------------- Миграция v7 → v8 ----------------

    /** Схема v7 получается из нынешней (v8) удалением столбцов, добавленных миграцией 7→8 */
    private fun v7Schema(): List<String> {
        val tmp = Room.databaseBuilder(ctx, AppDb::class.java, "schema-v8.db").allowMainThreadQueries().build()
        val sql = ArrayList<String>()
        tmp.openHelper.writableDatabase.query("SELECT sql FROM sqlite_master WHERE sql IS NOT NULL AND name NOT IN ('room_master_table','android_metadata','sqlite_sequence')").use { c ->
            while (c.moveToNext()) sql += c.getString(0)
        }
        tmp.close()
        val added = listOf("aliases", "accountId`, `toAccountId", "reason", "status", "attempts", "error", "resultJson", "model", "createdAt", "checksum")
        return sql.map { s ->
            var t = s
            if (t.contains("TABLE `accounts`")) t = t.replace(Regex(",\\s*`aliases` TEXT NOT NULL"), "")
                .replace(Regex(",\\s*`kind` TEXT NOT NULL"), "").replace(Regex(",\\s*`favorite` INTEGER NOT NULL"), "")
            if (t.contains("TABLE `push_inbox`"))
                t = t.replace(Regex(",\\s*`accountId` TEXT"), "").replace(Regex(",\\s*`toAccountId` TEXT"), "").replace(Regex(",\\s*`reason` TEXT NOT NULL"), "")
            if (t.contains("TABLE `receipts`"))
                listOf("status" to "TEXT", "attempts" to "INTEGER", "error" to "TEXT", "resultJson" to "TEXT", "model" to "TEXT",
                    "createdAt" to "INTEGER", "checksum" to "TEXT").forEach { (c, ty) -> t = t.replace(Regex(",\\s*`$c` $ty NOT NULL"), "") }
            t
        }.also { list -> assertTrue("v7 без новых столбцов", list.none { s -> s.contains("`checksum`") || s.contains("`aliases`") || s.contains("`kind`") }); added.size }
    }

    @Test fun migration7to8_keepsData() = runBlocking {
        val schema = v7Schema()
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(ctx).name("mig.db").callback(object : SupportSQLiteOpenHelper.Callback(7) {
                override fun onCreate(db: SupportSQLiteDatabase) { schema.forEach { db.execSQL(it) } }
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            }).build())
        val w = helper.writableDatabase
        w.execSQL("INSERT INTO accounts (id,name,currency,initialBalance,icon,color,hidden,sort,updatedAt,deleted) VALUES ('a1','Kaspi Gold','KZT',100.0,'card',0,0,0,1,0)")
        w.execSQL("INSERT INTO receipts (id,date,store,total,currency,accountId,imagePath,itemsJson,driveFileId,updatedAt,deleted) VALUES ('r1',1,'KC BAZAR',650.0,'BDT','a1','/x.jpg','[]',NULL,1,0)")
        w.execSQL("INSERT INTO push_inbox (id,time,sourceKey,app,title,text,amount,currency,type,merchant,score,status) VALUES ('p1',1,'k','Kaspi','t','x',5.0,'KZT',NULL,'',3,0)")
        helper.close()

        // Room откроет базу v7, выполнит все миграции и сверит схему с сущностями — при расхождении будет исключение
        val db = Room.databaseBuilder(ctx, AppDb::class.java, "mig.db")
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10)
            .allowMainThreadQueries().build()
        val d = db.dao()
        val a = d.accountsOnce().single()
        assertEquals("Kaspi Gold", a.name); assertEquals(100.0, a.initialBalance, 0.0); assertEquals("", a.aliases)
        assertEquals("", a.kind); assertEquals(false, a.favorite)
        val r = d.receipt("r1")!!
        assertEquals(ReceiptStatus.CONFIRMED, r.status); assertEquals(650.0, r.total, 0.0); assertEquals(0, r.attempts)
        assertEquals("", d.pendingPush(0, 10).single().reason)
        db.close()
    }

    // ---------------- Чек ----------------

    private fun items() = listOf(
        ReceiptItem("Молоко", 2.0, 120.0, 240.0, "Продукты"), ReceiptItem("Яйца", 1.0, 150.0, 150.0, "Продукты"),
        ReceiptItem("Рис", 2.0, 80.0, 160.0, "Продукты"), ReceiptItem("Шампунь", 1.0, 450.0, 450.0, "Гигиена"),
        ReceiptItem("Моющее средство", 1.0, 250.0, 250.0, "Химия"))

    private suspend fun setupCats(): AccountEntity {
        listOf("Продукты" to "cart", "Гигиена" to "health", "Химия" to "home", "Другое" to "other").forEach { (n, i) ->
            dao.upsertCategory(CategoryEntity(name = n, type = OpType.EXPENSE, icon = i, color = 0))
        }
        val acc = AccountEntity(name = "Kaspi Gold", currency = "KZT")
        dao.upsertAccount(acc)
        return acc
    }

    private suspend fun newReceipt(): String {
        val id = newId()
        dao.upsertReceipt(ReceiptEntity(id = id, date = System.currentTimeMillis(), store = "KC BAZAR", total = 1250.0, currency = "KZT",
            accountId = "", imagePath = "", itemsJson = ReceiptAi.itemsToJson(items()), status = ReceiptStatus.READY))
        return id
    }

    // ---------------- Тег → подкатегория ----------------

    @Test fun hashtag_becomesSubcategory_newOnly_historyByCommand() = runBlocking {
        val trip = CategoryEntity(name = "Командировка 1", type = OpType.EXPENSE, icon = "other", color = 0)
        dao.upsertCategory(trip)
        val acc = AccountEntity(name = "Forte Bank (ЗП)", currency = "KZT"); dao.upsertAccount(acc)
        fun op(comment: String, tags: String = "", source: String = Source.MANUAL) = OperationEntity(type = OpType.EXPENSE, amount = 1920.0,
            currency = "KZT", amountBase = 1920.0, accountId = acc.id, categoryId = trip.id, date = 1_000L, comment = comment, tags = tags, source = source)
        // новая операция: «#Проезд» → подкатегория «Проезд» внутри «Командировка 1»
        val placed = TagsToSubs.place(dao, op("Такси до вокзала #Проезд"))
        val sub = dao.categoriesOnce().single { it.name == "Проезд" }
        assertEquals(trip.id, sub.parentId); assertEquals(sub.id, placed.categoryId)
        assertEquals("Такси до вокзала #Проезд", placed.comment)                       // текст не теряется
        // второй раз подкатегория не дублируется
        assertEquals(sub.id, TagsToSubs.place(dao, op("#проезд")).categoryId)
        assertEquals(1, dao.categoriesOnce().count { it.name.equals("Проезд", true) })
        // импорт: тег из другого приложения (поле tags)
        assertEquals(sub.id, TagsToSubs.place(dao, op("", "Проезд", Source.IMPORT)).categoryId)
        // служебные метки и номера тегами не считаются
        assertEquals(trip.id, TagsToSubs.place(dao, op("Возврат", "возврат", Source.PUSH)).categoryId)
        assertEquals(trip.id, TagsToSubs.place(dao, op("Заказ #12345 ORDER#AB")).categoryId)
        // уже выбранная подкатегория не меняется
        val other = CategoryEntity(name = "Жильё", type = OpType.EXPENSE, icon = "other", color = 0, parentId = trip.id); dao.upsertCategory(other)
        assertEquals(other.id, TagsToSubs.place(dao, op("#Проезд").copy(categoryId = other.id)).categoryId)
        // сохранённые раньше операции сами не меняются — только по команде
        val old = op("", "Обед", Source.IMPORT); dao.upsertOperation(old)
        assertEquals(trip.id, dao.operationById(old.id)!!.categoryId)
        assertEquals(1, TagsToSubs.pending(dao, trip.id))
        assertEquals(1, TagsToSubs.run(dao, trip.id))
        val moved = dao.operationById(old.id)!!
        assertEquals("Обед", dao.categoriesOnce().single { it.id == moved.categoryId }.name)
        assertEquals(1920.0, moved.amount, 0.0); assertEquals("Обед", moved.tags)    // сумма и тег прежние
        assertEquals(0, TagsToSubs.pending(dao, trip.id))
    }

    @Test fun receipt_fiveItems_onePayment_idempotent() = runBlocking {
        val acc = setupCats()
        val rid = newReceipt()
        val draft = ReceiptSaver.Draft(rid, "KC BAZAR", System.currentTimeMillis(), "KZT", 1250.0, items(), ReceiptPlan.Mode.ITEMS, true, acc, null)
        val out = ReceiptSaver.confirm(draft)
        assertTrue("$out", out is ReceiptSaver.Outcome.Saved)
        // повторное подтверждение (двойное нажатие) — ничего не добавляет
        assertTrue(ReceiptSaver.confirm(draft) is ReceiptSaver.Outcome.AlreadySaved)
        val ops = dao.opsOfReceipt(rid)
        assertEquals(5, ops.size)
        assertEquals(1250.0, ops.sumOf { it.amount }, 0.001)
        assertEquals(1250.0, balances(listOf(acc), dao.operationsOnce(), emptyList())[acc.id]!! * -1, 0.001)
        // магазин — подкатегория в каждой из трёх категорий, без дублей
        val cats = dao.categoriesOnce()
        val subs = cats.filter { it.parentId != null && it.name == "KC BAZAR" }
        assertEquals(3, subs.size)
        assertTrue(ops.all { o -> subs.any { it.id == o.categoryId } })
        // позиции знают свои операции
        val saved = ReceiptAi.itemsFromJson(dao.receipt(rid)!!.itemsJson)
        assertTrue(saved.all { it.opId != null && ops.any { o -> o.id == it.opId } })
        // второй чек того же магазина не создаёт новых подкатегорий (в т.ч. «KC BAZAR Ltd.»)
        val rid2 = newReceipt()
        ReceiptSaver.confirm(draft.copy(receiptId = rid2, store = "KC BAZAR Ltd."))
        assertEquals(3, dao.categoriesOnce().count { it.parentId != null })
    }

    @Test fun receipt_linkedToPush_noDoubleCharge_andDeleteRestores() = runBlocking {
        val acc = setupCats()
        val push = OperationEntity(type = OpType.EXPENSE, amount = 1250.0, currency = "KZT", amountBase = 1250.0, accountId = acc.id,
            categoryId = dao.categoriesOnce().first { it.name == "Другое" }.id, date = System.currentTimeMillis(), comment = "KC BAZAR", source = Source.PUSH)
        dao.upsertOperation(push)
        val rid = newReceipt()
        val out = ReceiptSaver.confirm(ReceiptSaver.Draft(rid, "KC BAZAR", push.date, "KZT", 1250.0, items(), ReceiptPlan.Mode.CATEGORIES, false, acc, push.id))
        assertTrue(out is ReceiptSaver.Outcome.Saved && out.linked)
        val all = dao.operationsOnce()
        assertEquals("одно списание", 1250.0, all.sumOf { it.amount }, 0.001)
        assertEquals(3, all.size)
        assertNotNull(all.firstOrNull { it.id == push.id && it.receiptId == rid })
        // удалить чек — трата из уведомления снова одна, на всю сумму
        ReceiptSaver.delete(rid)
        val after = dao.operationsOnce()
        assertEquals(1, after.size); assertEquals(push.id, after[0].id); assertEquals(1250.0, after[0].amount, 0.001)
    }

    // ---------------- Сохранённый чек: выбор, массовые действия, сверка (замечания к 1.6.4) ----------------

    @Test fun savedReceipt_bulkCategory_keepsLinks_removeSelected_receiptUnchanged() = runBlocking {
        val acc = setupCats()
        val rid = newReceipt()
        ReceiptSaver.confirm(ReceiptSaver.Draft(rid, "KC BAZAR", System.currentTimeMillis(), "KZT", 1250.0, items(), ReceiptPlan.Mode.ITEMS, false, acc, null))
        val ops = dao.opsOfReceipt(rid).sortedBy { it.amount }
        val rec0 = dao.receipt(rid)!!
        // массово сменить категорию двум записям — связи (receiptId, ID операций, opId позиций) не меняются
        val other = dao.categoriesOnce().first { it.name == "Другое" }
        ReceiptSaver.setCategory(ops.take(2).map { it.id }, other.id)
        val after = dao.opsOfReceipt(rid)
        assertEquals(5, after.size)
        assertEquals(2, after.count { it.categoryId == other.id })
        assertTrue(after.all { it.receiptId == rid })
        assertEquals(rec0.itemsJson, dao.receipt(rid)!!.itemsJson)
        // удалить выбранную запись (обычный чек): запись удалена, итог и позиции чека не менялись
        val victim = ops.first()
        val plan = ReceiptSaver.removeOps(rid, setOf(victim.id))
        assertFalse(plan.blocked); assertNull(plan.keep)
        assertEquals(4, dao.opsOfReceipt(rid).size)
        val rec1 = dao.receipt(rid)!!
        assertEquals(1250.0, rec1.total, 0.0); assertEquals(rec0.itemsJson, rec1.itemsJson)
        // сверка видит расхождение — и в проверке целостности
        val r = Integrity.check(dao.allAccountsOnce(), dao.operationsOnce(), dao.transfersOnce(), dao.categoriesOnce(), dao.receiptsOnce(), "KZT")
        assertEquals(1, r.first { it.code == "RECEIPT_SUM" }.count)
        assertEquals(1, r.first { it.code == "ITEM_NO_OP" }.count)
    }

    @Test fun savedReceipt_linkedToPush_removeParts_returnsMoneyToBankOp_deletePlanShown() = runBlocking {
        val acc = setupCats()
        val push = OperationEntity(type = OpType.EXPENSE, amount = 1250.0, currency = "KZT", amountBase = 1250.0, accountId = acc.id,
            categoryId = dao.categoriesOnce().first { it.name == "Другое" }.id, date = System.currentTimeMillis(), comment = "KC BAZAR", source = Source.PUSH)
        dao.upsertOperation(push)
        val rid = newReceipt()
        ReceiptSaver.confirm(ReceiptSaver.Draft(rid, "KC BAZAR", push.date, "KZT", 1250.0, items(), ReceiptPlan.Mode.CATEGORIES, false, acc, push.id))
        val ops = dao.opsOfReceipt(rid)
        // план удаления всего чека: остаётся операция списания на всю сумму
        val dp = ReceiptSaver.deletePlan(ops)
        assertEquals(push.id, dp.keep!!.id); assertEquals(1250.0, dp.keepAmount, 0.001); assertEquals(2, dp.removed)
        // основную операцию списания по частям удалить нельзя
        assertTrue(ReceiptSaver.removePlan(ops, setOf(push.id)).blocked)
        // удалить долю: деньги возвращаются в списание, баланс не меняется, позиции доли привязаны к списанию
        val part = ops.first { it.id != push.id }
        val p = ReceiptSaver.removeOps(rid, setOf(part.id))
        assertFalse(p.blocked)
        val left = dao.operationsOnce()
        assertEquals(1250.0, left.sumOf { it.amount }, 0.001)
        assertEquals(2, left.size)
        val items = ReceiptAi.itemsFromJson(dao.receipt(rid)!!.itemsJson)
        assertTrue(items.none { it.opId == part.id })
        assertTrue(items.all { it.opId == null || left.any { o -> o.id == it.opId } })
    }

    @Test fun receiptDuplicates_detectedNotMerged() = runBlocking {
        setupCats()
        val day = System.currentTimeMillis()
        fun rec(store: String, total: Double, items: List<ReceiptItem>, raw: String = "", checksum: String = "") = ReceiptEntity(date = day, store = store,
            total = total, currency = "BDT", accountId = "", imagePath = "", itemsJson = ReceiptAi.itemsToJson(items),
            status = ReceiptStatus.CONFIRMED, resultJson = raw, checksum = checksum)
        val scarf = listOf(ReceiptItem("Soft Long Scarf", 1.0, 4500.0, 4500.0, "Экипировка"))
        val a = rec("Sopura Silk Mills Ltd.", 4500.0, scarf)
        val b = rec("Sopura Silk Mills", 4500.0, scarf)                 // другое фото того же документа
        val c = rec("Sopura Silk Mills", 4500.0, listOf(ReceiptItem("Silk Saree", 1.0, 4500.0, 4500.0, "Экипировка")))
        val d = rec("KC BAZAR", 4500.0, scarf)                           // та же сумма и дата, другой продавец
        val e = rec("Sopura Silk Mills", 4500.0, scarf, raw = "{\"number\":\"A-17\"}")
        val f = rec("Sopura Silk Mills", 4500.0, scarf, raw = "{\"number\":\"A-18\"}")
        listOf(a, b, c, d, e, f).forEach { dao.upsertReceipt(it) }
        val all = dao.receiptsOnce()
        val mA = ReceiptDup.check(a, all).associateBy { it.other.id }
        assertEquals(ReceiptDup.Level.LIKELY, mA[b.id]!!.level)          // «Ltd.» не мешает, состав тот же
        assertEquals(ReceiptDup.Level.POSSIBLE, mA[c.id]!!.level)        // состав другой — только «возможно»
        assertNull(mA[d.id])                                              // совпадение суммы и даты недостаточно
        assertNull(ReceiptDup.check(e, all).firstOrNull { it.other.id == f.id })   // разные номера чеков — не дубль
        // ничего не удалено и не объединено
        assertEquals(6, dao.receiptsOnce().size)
        val r = Integrity.check(dao.allAccountsOnce(), dao.operationsOnce(), dao.transfersOnce(), dao.categoriesOnce(), dao.receiptsOnce(), "KZT")
        assertTrue(r.first { it.code == "RECEIPT_DUP" }.count > 0)
    }

    // ---------------- RECEIPT-002…004 ----------------

    @Test fun dupDecisions_persistById_reofferAfterChange_survivesBackup() = runBlocking {
        setupCats()
        val day = System.currentTimeMillis()
        val scarf = listOf(ReceiptItem("Soft Long Scarf", 1.0, 4500.0, 4500.0, "Экипировка"))
        fun rec(store: String) = ReceiptEntity(date = day, store = store, total = 4500.0, currency = "BDT", accountId = "", imagePath = "",
            itemsJson = ReceiptAi.itemsToJson(scarf), status = ReceiptStatus.CONFIRMED)
        val a = rec("Sopura Silk Mills Ltd."); val b = rec("Sopura Silk Mills")
        dao.upsertReceipt(a); dao.upsertReceipt(b)
        assertEquals(1, ReceiptDup.pairs(dao.receiptsOnce()) { x, y -> DupDecisions.isDifferent(x, y) }.size)
        DupDecisions.markDifferent(a, b)
        assertEquals(0, ReceiptDup.pairs(dao.receiptsOnce()) { x, y -> DupDecisions.isDifferent(x, y) }.size)   // больше не предлагается
        // через резервную копию (v5) решение переживает переустановку
        val json = Backup.toJson("KZT", emptyList(), emptyList(), emptyList(), emptyList(), dupDecisions = DupDecisions.all())
        val c = Backup.fromJson(json)
        assertEquals(DupDecisions.all(), c.dupDecisions)
        MonetaApp.instance.getSharedPreferences("appearance", 0).edit().remove("dupDecisions").commit()
        assertEquals(1, ReceiptDup.pairs(dao.receiptsOnce()) { x, y -> DupDecisions.isDifferent(x, y) }.size)
        Backup.restore(dao, c)
        assertEquals(0, ReceiptDup.pairs(dao.receiptsOnce()) { x, y -> DupDecisions.isDifferent(x, y) }.size)
        // существенная правка (состав) — пару предлагаем снова
        dao.upsertReceipt(b.copy(itemsJson = ReceiptAi.itemsToJson(listOf(ReceiptItem("Soft Long Scarf", 1.0, 4400.0, 4400.0, "Экипировка"),
            ReceiptItem("Пакет", 1.0, 100.0, 100.0, "Другое")))))
        assertEquals(1, ReceiptDup.pairs(dao.receiptsOnce()) { x, y -> DupDecisions.isDifferent(x, y) }.size)
    }

    @Test fun savedReceipt_addMergeSplit_keepsDocumentAndBalance() = runBlocking {
        val acc = setupCats()
        val rid = newReceipt()
        dao.upsertReceipt(dao.receipt(rid)!!.copy(resultJson = "{\"store\":\"KC BAZAR\"}"))
        ReceiptSaver.confirm(ReceiptSaver.Draft(rid, "KC BAZAR", System.currentTimeMillis(), "KZT", 1250.0, items(), ReceiptPlan.Mode.ITEMS, false, acc, null))
        val raw0 = dao.receipt(rid)!!.resultJson
        val cat = dao.categoriesOnce().first { it.name == "Продукты" }
        // добавить пропущенную позицию: +1 запись, +1 позиция со связью, итог документа прежний
        val added = ReceiptSaver.addItem(rid, ReceiptItem("Хлеб", 1.0, 90.0, 90.0, "Продукты"), cat.id)!!
        assertEquals(6, dao.opsOfReceipt(rid).size)
        val it1 = ReceiptAi.itemsFromJson(dao.receipt(rid)!!.itemsJson)
        assertEquals(6, it1.size); assertEquals(added.id, it1.last().opId)
        assertEquals(1250.0, dao.receipt(rid)!!.total, 0.0)
        val sum1 = dao.opsOfReceipt(rid).sumOf { it.amount }
        assertEquals(1340.0, sum1, 0.001)
        // объединить три записи: сумма та же, позиции переходят к общей записи
        val three = dao.opsOfReceipt(rid).take(3).map { it.id }.toSet()
        val merged = ReceiptSaver.mergeOps(rid, three)!!
        assertEquals(4, dao.opsOfReceipt(rid).size)
        assertEquals(sum1, dao.opsOfReceipt(rid).sumOf { it.amount }, 0.001)
        assertTrue(ReceiptAi.itemsFromJson(dao.receipt(rid)!!.itemsJson).all { it.opId == null || dao.opsOfReceipt(rid).any { o -> o.id == it.opId } })
        assertEquals(3, ReceiptAi.itemsFromJson(dao.receipt(rid)!!.itemsJson).count { it.opId == merged.id })
        // разделить запись: сумма та же, записей больше на одну
        ReceiptSaver.splitOp(rid, merged.id, 100.0, "часть")
        assertEquals(5, dao.opsOfReceipt(rid).size)
        assertEquals(sum1, dao.opsOfReceipt(rid).sumOf { it.amount }, 0.001)
        // нельзя отделить всю сумму или больше
        assertNull(ReceiptSaver.splitOp(rid, merged.id, 100000.0, ""))
        // исходный ответ распознавания не изменился
        assertEquals(raw0, dao.receipt(rid)!!.resultJson)
    }

    @Test fun receiptImage_dHash_similarity() {
        val g = IntArray(72) { (it * 37) % 255 }
        val h = com.kurmashev.moneta.receipt.ReceiptImage.dHash(g)
        assertEquals(0, com.kurmashev.moneta.receipt.ReceiptImage.distance(h, com.kurmashev.moneta.receipt.ReceiptImage.dHash(g.copyOf())))
        val noisy = g.copyOf().also { it[0] = it[0] + 1 }     // почти тот же кадр
        assertTrue(com.kurmashev.moneta.receipt.ReceiptImage.distance(h, com.kurmashev.moneta.receipt.ReceiptImage.dHash(noisy)) <= com.kurmashev.moneta.receipt.ReceiptImage.SIMILAR)
        val other = IntArray(72) { 255 - g[it] }               // совсем другой
        assertTrue(com.kurmashev.moneta.receipt.ReceiptImage.distance(h, com.kurmashev.moneta.receipt.ReceiptImage.dHash(other)) > com.kurmashev.moneta.receipt.ReceiptImage.SIMILAR)
    }

    // ---------------- Уведомления с базой ----------------

    @Test fun push_kaspiTitle_goesToAccount_notComment() = runBlocking {
        val acc = setupCats()
        val nb = " "
        val ok = PushProcessor.handle(dao, "KZT", "kz.kaspi.mobile", "Kaspi.kz", "Kaspi Gold", "Покупка: 12${nb}450 ₸ SUPERMARKET. Доступно: 487${nb}400 ₸",
            System.currentTimeMillis())
        assertTrue(ok)
        val op = dao.operationsOnce().single()
        assertEquals(acc.id, op.accountId); assertEquals(12450.0, op.amount, 0.0); assertEquals("SUPERMARKET", op.comment)
    }

    @Test fun unidentifiedTopUpAndUnrelatedDebitRemainInReview() = runBlocking {
        val kaspi = setupCats()
        dao.upsertAccount(AccountEntity(name = "Второй банк", currency = "KZT"))
        val t = System.currentTimeMillis()
        PushProcessor.handle(dao, "KZT", "other.bank", "Другой банк", "Второй банк", "Перевод 31 500 ₸ клиенту", t)
        PushProcessor.handle(dao, "KZT", "kz.kaspi.mobile", "Kaspi", kaspi.name, "Пополнение: 31 500 ₸", t + 1000)
        PushProcessor.handle(dao, "KZT", "kz.kaspi.mobile", "Kaspi", kaspi.name, "Пополнение: 31 500 ₸", t + 1000)
        assertEquals(0, dao.operationsOnce().size)
        assertEquals(0, dao.transfersOnce().size)
        assertEquals(2, dao.pendingPush(t, t + 1000).size)
    }

    @Test fun oneSidedFxTransferCanOnlyBeConfirmedOnce() = runBlocking {
        val kaspi = setupCats()
        dao.upsertCategory(CategoryEntity(name = "Доход", type = OpType.INCOME, icon = "other", color = 0))
        val sber = AccountEntity(name = "Сбербанк", currency = "RUB")
        dao.upsertAccount(sber)
        val t = System.currentTimeMillis()
        PushProcessor.handle(dao, "KZT", "kz.kaspi.mobile", "Kaspi", kaspi.name, "Пополнение: 31 500 ₸", t)
        val pending = dao.pendingPush(t, t).single()
        repeat(2) { PushProcessor.confirmTransfer(dao, pending, sber, kaspi, 6200.0, pending.amount) }
        val result = dao.transfersOnce().single()
        assertEquals(sber.id, result.fromAccountId)
        assertEquals(kaspi.id, result.toAccountId)
        assertEquals(6200.0, result.fromAmount, 0.001)
        assertEquals(31500.0, result.toAmount, 0.001)
        assertTrue(dao.operationsOnce().isEmpty())
    }

    @Test fun purchaseUsesActualDebitAndKeepsForeignAmount() = runBlocking {
        val kaspi = setupCats()
        val t = System.currentTimeMillis()
        repeat(2) {
            PushProcessor.handle(dao, "KZT", "kz.kaspi.mobile", "Kaspi", kaspi.name,
                "Покупка: 23,20 $ (11 001,44 ₸)\nOPENAI *CHATGPT SUBSCR\nДоступно: 25 127,40 ₸", t)
        }
        val op = dao.operationsOnce().single()
        assertEquals(kaspi.id, op.accountId)
        assertEquals(11001.44, op.amount, 0.001)
        assertEquals("KZT", op.currency)
        assertTrue(op.comment.contains("23.20 USD"))
        assertTrue(op.comment.contains("474.2000 KZT/USD"))
        assertEquals("openai *chatgpt subscr", PushProcessor.merchantKey(op.comment))
    }

    @Test fun push_twoSidesOfTransfer_becomeOneTransfer() = runBlocking {
        val kaspi = setupCats()
        val dep = AccountEntity(name = "Депозит Отбасы", currency = "KZT"); dao.upsertAccount(dep)
        val t = System.currentTimeMillis()
        PushProcessor.handle(dao, "KZT", "kz.kaspi.mobile", "Kaspi.kz", "Kaspi Gold", "Перевод 70 000 ₸ клиенту. RRN 123456789012", t)
        PushProcessor.handle(dao, "KZT", "kz.otbasy", "Отбасы", "Депозит Отбасы", "Поступил перевод 70 000 ₸. RRN 123456789012", t + 60_000)
        val tr = dao.transfersOnce()
        assertEquals(1, tr.size)
        assertEquals(kaspi.id, tr[0].fromAccountId); assertEquals(dep.id, tr[0].toAccountId)
        assertEquals(0, dao.operationsOnce().size)
    }

    @Test fun push_afterSavedReceipt_isNotDoubleCharged() = runBlocking {
        val acc = setupCats()
        val rid = newReceipt()
        ReceiptSaver.confirm(ReceiptSaver.Draft(rid, "KC BAZAR", System.currentTimeMillis(), "KZT", 1250.0, items(), ReceiptPlan.Mode.ITEMS, false, acc, null))
        PushProcessor.handle(dao, "KZT", "kz.kaspi.mobile", "Kaspi.kz", "Kaspi Gold", "Покупка 1 250 ₸ KC BAZAR", System.currentTimeMillis() + 120_000)
        val ops = dao.operationsOnce()
        assertEquals(5, ops.size)
        assertEquals(1250.0, ops.sumOf { it.amount }, 0.001)
        assertTrue(ops.all { it.source == Source.PUSH })
    }

    // ---------------- Целостность ----------------

    @Test fun integrity_reportsClosedAccountHistory_withoutChanging() = runBlocking {
        val acc = setupCats()
        val closed = AccountEntity(name = "KASPI DEPOSIT", currency = "KZT", deleted = true); dao.upsertAccount(closed)
        dao.upsertTransfer(TransferEntity(fromAccountId = closed.id, toAccountId = acc.id, fromAmount = 100.0, toAmount = 100.0, date = 1))
        dao.upsertTransfer(TransferEntity(fromAccountId = "missing", toAccountId = acc.id, fromAmount = 5.0, toAmount = 5.0, date = 2))
        val r = Integrity.check(dao.allAccountsOnce(), dao.operationsOnce(), dao.transfersOnce(), dao.categoriesOnce(), dao.receiptsOnce(), "KZT")
        assertEquals(1, r.first { it.code == "TR_CLOSED_ACC" }.count)
        assertEquals(1, r.first { it.code == "TR_NO_ACC" }.count)
        assertEquals(2, dao.transfersOnce().size) // ничего не исправлено автоматически
    }

    // ---------------- ZENI 1.6.7 ----------------

    @Test fun r167_addItem_toBankLinkedReceipt_doesNotIncreaseCharge() = runBlocking {
        val acc = setupCats()
        val push = OperationEntity(type = OpType.EXPENSE, amount = 1250.0, currency = "KZT", amountBase = 1250.0, accountId = acc.id,
            categoryId = dao.categoriesOnce().first { it.name == "Другое" }.id, date = System.currentTimeMillis(), comment = "KC BAZAR", source = Source.PUSH)
        dao.upsertOperation(push)
        val rid = newReceipt()
        dao.upsertReceipt(dao.receipt(rid)!!.copy(resultJson = "{\"store\":\"KC BAZAR\"}"))
        ReceiptSaver.confirm(ReceiptSaver.Draft(rid, "KC BAZAR", push.date, "KZT", 1250.0, items(), ReceiptPlan.Mode.CATEGORIES, false, acc, push.id))
        val bank0 = dao.operationById(push.id)!!.amount
        val cat = dao.categoriesOnce().first { it.name == "Продукты" }
        // план показывается до подтверждения: списание банка уменьшится на сумму позиции
        val plan = ReceiptSaver.addPlan(dao.opsOfReceipt(rid), 90.0)
        assertEquals(push.id, plan.bank!!.id); assertFalse(plan.blocked); assertEquals(bank0 - 90.0, plan.bankNewAmount, 0.001)
        val added = ReceiptSaver.addItem(rid, ReceiptItem("Хлеб", 1.0, 90.0, 90.0, "Продукты"), cat.id)!!
        assertTrue(added.id.startsWith(push.id + "-"))                          // доля списания — при удалении чека соберётся обратно
        assertEquals("фактически списано столько же", 1250.0, dao.operationsOnce().filter { !it.deleted }.sumOf { it.amount }, 0.001)
        assertEquals(bank0 - 90.0, dao.operationById(push.id)!!.amount, 0.001)
        assertEquals(added.id, ReceiptAi.itemsFromJson(dao.receipt(rid)!!.itemsJson).last().opId)
        // больше, чем осталось в списании, — нельзя, ничего не меняется
        assertTrue(ReceiptSaver.addPlan(dao.opsOfReceipt(rid), 5000.0).blocked)
        assertNull(ReceiptSaver.addItem(rid, ReceiptItem("Телевизор", 1.0, 5000.0, 5000.0, "Продукты"), cat.id))
        assertEquals(1250.0, dao.operationsOnce().filter { !it.deleted }.sumOf { it.amount }, 0.001)
        // удаление чека: остаётся одно списание на всю сумму
        ReceiptSaver.delete(rid)
        val left = dao.operationsOnce().filter { !it.deleted }
        assertEquals(1, left.size); assertEquals(1250.0, left[0].amount, 0.001)
        // ответ распознавания не менялся
        assertEquals("{\"store\":\"KC BAZAR\"}", dao.receipt(rid)!!.resultJson)
    }

    @Test fun r167_similarPhoto_holdIsNotSentToGeminiOnRestart() = runBlocking {
        val r = ReceiptEntity(date = System.currentTimeMillis(), store = "", total = 0.0, currency = "", accountId = "", imagePath = "",
            itemsJson = "[]", status = ReceiptStatus.HOLD, createdAt = System.currentTimeMillis())
        dao.upsertReceipt(r)
        com.kurmashev.moneta.receipt.ReceiptQueue.reconcile(ctx)                // как при следующем запуске
        assertEquals(ReceiptStatus.HOLD, dao.receipt(r.id)!!.status)
        val wm = androidx.work.WorkManager.getInstance(ctx)
        assertTrue(wm.getWorkInfosForUniqueWork("receipt-${r.id}").get().isEmpty())
        assertTrue(ReceiptStatus.HOLD in ReceiptStatus.ATTENTION && ReceiptStatus.HOLD !in ReceiptStatus.ACTIVE)
        // похожий снимок не участвует в поиске повторов
        assertTrue(ReceiptDup.pairs(dao.receiptsOnce()) { _, _ -> false }.none { it.a.id == r.id || it.b.id == r.id })
        // владелец выбрал «Распознать» — только теперь в очередь
        com.kurmashev.moneta.receipt.ReceiptQueue.release(ctx, r.id)
        assertEquals(ReceiptStatus.QUEUED, dao.receipt(r.id)!!.status)
        assertEquals(1, wm.getWorkInfosForUniqueWork("receipt-${r.id}").get().size)
        // «Не нужен» — чек убран
        val r2 = r.copy(id = newId()); dao.upsertReceipt(r2)
        com.kurmashev.moneta.receipt.ReceiptQueue.discard(ctx, r2.id)
        assertTrue(dao.receipt(r2.id)!!.deleted)
    }

    @Test fun r167_backupV6_keepsMerchantAndSourceRules_oldFormatsRead() = runBlocking {
        val acc = setupCats()
        val food = dao.categoriesOnce().first { it.name == "Продукты" }
        val other = dao.categoriesOnce().first { it.name == "Другое" }
        val m = listOf(MerchantRuleEntity("kc bazar", OpType.EXPENSE, food.id), MerchantRuleEntity("magnum", OpType.EXPENSE, other.id),
            MerchantRuleEntity("ghost", OpType.EXPENSE, "no-such-category"))
        val sr = listOf(SourceRuleEntity("kz.kaspi.mobile", "Kaspi.kz", acc.id, 1), SourceRuleEntity("sms:SPAM", "SPAM", null, -1),
            SourceRuleEntity("com.old.bank", "Old", "no-such-account", 1))
        val json = Backup.toJson("KZT", dao.allAccountsOnce(), dao.categoriesOnce(), emptyList(), emptyList(), merchantRules = m, sourceRules = sr)
        assertEquals(Backup.VERSION, org.json.JSONObject(json).getInt("version"))
        val c = Backup.fromJson(json)
        assertEquals(m, c.merchantRules); assertEquals(sr, c.sourceRules)
        // на телефоне уже есть своё решение по magnum — оно важнее копии
        dao.upsertMerchantRule(MerchantRuleEntity("magnum", OpType.EXPENSE, food.id))
        Backup.restore(dao, c)
        val rules = dao.merchantRulesOnce().associateBy { it.merchant }
        assertEquals(food.id, rules.getValue("kc bazar").categoryId)
        assertEquals("решение на телефоне не перезаписано", food.id, rules.getValue("magnum").categoryId)
        assertNull("категория не придумывается", rules["ghost"])
        val src = dao.sourceRulesOnce().associateBy { it.sourceKey }
        assertEquals(acc.id, src.getValue("kz.kaspi.mobile").accountId)
        assertEquals(-1, src.getValue("sms:SPAM").trust)
        assertNull("несуществующий счёт не подставляется", src.getValue("com.old.bank").accountId)
        // копии v1–v5 читаются, правил в них нет
        val v5 = Backup.fromJson("""{"app":"ZENI","version":5,"base":"KZT","accounts":[],"categories":[],"operations":[],"transfers":[],"dupDecisions":{}}""")
        assertTrue(v5.merchantRules.isEmpty() && v5.sourceRules.isEmpty())
        assertTrue(Backup.fromJson("""{"version":1,"accounts":[],"categories":[],"operations":[],"transfers":[]}""").merchantRules.isEmpty())
    }

    @Test fun r167_dupDecisions_restoreTogetherWithReceipts() = runBlocking {
        setupCats()
        val day = System.currentTimeMillis()
        val scarf = listOf(ReceiptItem("Soft Long Scarf", 1.0, 4500.0, 4500.0, "Экипировка"))
        fun rec(store: String) = ReceiptEntity(date = day, store = store, total = 4500.0, currency = "BDT", accountId = "", imagePath = "",
            itemsJson = ReceiptAi.itemsToJson(scarf), status = ReceiptStatus.CONFIRMED)
        val a = rec("Sopura Silk Mills Ltd."); val b = rec("Sopura Silk Mills")
        DupDecisions.markDifferent(a, b)
        val json = Backup.toJson("KZT", emptyList(), emptyList(), emptyList(), emptyList(), receipts = listOf(a, b), dupDecisions = DupDecisions.all())
        // «переустановка»: чеков и решений на телефоне нет
        MonetaApp.instance.getSharedPreferences("appearance", 0).edit().remove("dupDecisions").commit()
        assertTrue(dao.receiptsOnce().isEmpty())
        Backup.restore(dao, Backup.fromJson(json))
        assertEquals(2, dao.receiptsOnce().size)
        assertEquals("решение восстановлено вместе с чеками", 0, ReceiptDup.pairs(dao.receiptsOnce()) { x, y -> DupDecisions.isDifferent(x, y) }.size)
    }

    @Test fun r167_geminiKey_encrypted_migratedSafely_notInBackup() = runBlocking {
        val soft = javax.crypto.KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        val keep = SecretStore.keyProvider
        try {
            SecretStore.keyProvider = { soft }      // в Robolectric нет Android Keystore — тот же AES-GCM с программным ключом
            val p = MonetaApp.instance.getSharedPreferences("moneta", 0)
            val secret = "AIzaTEST-not-a-real-key-123"
            // ключ из старой версии — открытым текстом
            p.edit().clear().putString(SecretStore.PLAIN, secret).commit()
            assertEquals(SecretStore.State.ENCRYPTED, SecretStore.migrate(p))
            assertNull("открытое значение стёрто после проверки", p.getString(SecretStore.PLAIN, null))
            assertFalse(p.getString(SecretStore.ENC, "")!!.contains(secret))
            assertEquals(secret, MonetaApp.instance.prefs.geminiKey)
            // два шифрования одного значения различаются (случайный IV)
            assertFalse(SecretStore.encrypt(secret) == SecretStore.encrypt(secret))
            // подделанный шифротекст не расшифровывается (GCM)
            val enc = p.getString(SecretStore.ENC, "")!!
            assertNull(SecretStore.decrypt(enc.dropLast(4) + "AAAA"))
            // хранилище ключей неисправно: открытое значение НЕ удаляется, ключ не теряется
            p.edit().clear().putString(SecretStore.PLAIN, secret).commit()
            SecretStore.keyProvider = { throw java.security.KeyStoreException("broken") }
            assertEquals(SecretStore.State.PLAIN_FALLBACK, SecretStore.migrate(p))
            assertEquals(secret, p.getString(SecretStore.PLAIN, null))
            SecretStore.keyProvider = { soft }
            // ключ не попадает в резервную копию
            MonetaApp.instance.prefs.geminiKey = secret
            val acc = setupCats()
            val json = Backup.toJson("KZT", dao.allAccountsOnce(), dao.categoriesOnce(), dao.operationsOnce(), dao.transfersOnce(),
                receipts = dao.receiptsOnce(), dupDecisions = DupDecisions.all(), merchantRules = dao.merchantRulesOnce(), sourceRules = dao.sourceRulesOnce())
            assertFalse(json.contains(secret)); assertTrue(acc.id.isNotEmpty())
            // удаление ключа
            MonetaApp.instance.prefs.geminiKey = ""
            assertEquals(SecretStore.State.NONE, SecretStore.state(p))
        } finally { SecretStore.keyProvider = keep }
    }
}
