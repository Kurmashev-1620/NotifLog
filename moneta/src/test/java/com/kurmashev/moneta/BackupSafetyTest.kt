package com.kurmashev.moneta

import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.google.BackupSafety
import com.kurmashev.moneta.google.BackupSafety.Counts
import com.kurmashev.moneta.google.GoogleSync
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Резерв A/B в таблице и защита последней исправной копии (решение владельца 14.12.2026). Данные вымышленные. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BackupSafetyTest {
    private val texts = mapOf("finance" to "{\"a\":1}", "knowledge" to "{}", "manifest" to "{}", "names" to "{}")

    private fun head(slot: BackupSafety.Slot, rev: Long, sha: String = "x", writing: Boolean = false) =
        BackupSafety.parseHead(slot, BackupSafety.headRow("14.12.2026 10:00",
            if (writing) BackupSafety.writingMeta() else BackupSafety.commitMeta(rev, sha, 1000L * rev, Counts(3, 100, 5))))

    @Test fun target_isNeverTheLastGoodSlot() {
        assertEquals("пусто — пишем в A", BackupSafety.SLOT_A, BackupSafety.target(listOf(null, null)))
        val legacyA = BackupSafety.parseHead(BackupSafety.SLOT_A, listOf("ZENI", "13.12.2026 09:10", "", ""))!!
        assertEquals("резерв до A/B — ревизия 0 в A, новая запись идёт в B", BackupSafety.SLOT_B, BackupSafety.target(listOf(legacyA, null)))
        assertEquals(BackupSafety.SLOT_A, BackupSafety.target(listOf(head(BackupSafety.SLOT_A, 1), head(BackupSafety.SLOT_B, 2))))
        assertEquals(BackupSafety.SLOT_B, BackupSafety.target(listOf(head(BackupSafety.SLOT_A, 3), head(BackupSafety.SLOT_B, 2))))
        assertEquals(4L, BackupSafety.nextRev(listOf(head(BackupSafety.SLOT_A, 3), head(BackupSafety.SLOT_B, 2))))
    }

    @Test fun interruptedWrite_isSkipped_previousSlotStays() {
        val a = head(BackupSafety.SLOT_A, 5)!!
        val b = head(BackupSafety.SLOT_B, 0, writing = true)!!
        assertTrue(b.writing)
        assertEquals("обрыв записи B — читаем A", listOf(a), BackupSafety.readOrder(listOf(a, b)))
        assertEquals("следующая запись — снова в B, не поверх исправного A", BackupSafety.SLOT_B, BackupSafety.target(listOf(a, b)))
    }

    @Test fun verify_shaMustMatch_legacyNeedsFinance() {
        val sha = BackupSafety.sha(texts)
        val h = head(BackupSafety.SLOT_B, 2, sha)!!
        assertTrue(BackupSafety.verify(h, texts))
        assertFalse("порча любой части — слот не исправен", BackupSafety.verify(h, texts + ("finance" to "{\"a\":2}")))
        assertFalse("не хватает части", BackupSafety.verify(h, texts - "knowledge"))
        val legacy = BackupSafety.parseHead(BackupSafety.SLOT_A, listOf("ZENI", "13.12", "", ""))!!
        assertTrue(BackupSafety.verify(legacy, texts)); assertFalse(BackupSafety.verify(legacy, texts - "finance"))
        assertEquals("порядок видов не важен", sha, BackupSafety.sha(texts.entries.reversed().associate { it.key to it.value }))
        assertEquals(3, head(BackupSafety.SLOT_A, 1)!!.counts!!.accounts)
        assertNull("мусор в шапке — не исправен", BackupSafety.readOrder(listOf(BackupSafety.parseHead(BackupSafety.SLOT_A, listOf("x", "y", "{не json", "")))).firstOrNull())
    }

    @Test fun shrink_blocksEmptyOrHalved_allowsNormalChange() {
        val prev = Counts(25, 4000, 120)
        assertNotNull("переустановка без восстановления", BackupSafety.shrinkReason(prev, Counts(9, 0, 0)))
        assertNotNull(BackupSafety.shrinkReason(prev, Counts(0, 4000, 120)))
        assertNotNull(BackupSafety.shrinkReason(prev, Counts(25, 1500, 120)))
        assertNotNull(BackupSafety.shrinkReason(prev, Counts(25, 4000, 40)))
        assertNull("обычное удаление нескольких записей", BackupSafety.shrinkReason(prev, Counts(24, 3950, 118)))
        assertNull("рост", BackupSafety.shrinkReason(prev, Counts(26, 4100, 130)))
        assertNull("нет прошлой копии", BackupSafety.shrinkReason(null, Counts(0, 0, 0)))
        assertNull("маленькая копия — без порога", BackupSafety.shrinkReason(Counts(2, 10, 1), Counts(2, 3, 1)))
    }

    @Test fun preview_countsWhatWillReturn() {
        val acc = AccountEntity(name = "Карта", currency = "KZT")
        val cat = CategoryEntity(name = "Продукты", type = OpType.EXPENSE, icon = "cart", color = 0)
        val op = OperationEntity(type = OpType.EXPENSE, amount = 80.0, currency = "KZT", amountBase = 80.0, accountId = acc.id, categoryId = cat.id, date = 1L)
        val r = ReceiptEntity(id = "r", date = 1L, store = "Semargo", total = 80.0, currency = "KZT", accountId = acc.id, imagePath = "",
            itemsJson = com.kurmashev.moneta.receipt.ReceiptAi.itemsToJson(listOf(com.kurmashev.moneta.receipt.ReceiptItem("Хлеб", 1.0, 80.0, 80.0, "Продукты", productId = "p"))),
            status = ReceiptStatus.CONFIRMED, model = "manual")
        val fin = Backup.toJson("KZT", listOf(acc), listOf(cat), listOf(op), emptyList(), receipts = listOf(r), settings = mapOf("appearance" to "{}"))
        val kn = "{\"kind\":\"knowledge\",\"merchants\":[{},{}],\"products\":[{}]}"
        val p = BackupSafety.preview("копия", fin, kn, emptyList())!!
        assertEquals(1, p.accounts); assertEquals(1, p.ops); assertEquals(1, p.receipts); assertEquals(1, p.manual)
        assertEquals(2, p.merchants); assertEquals(1, p.products); assertEquals(1, p.prices); assertTrue(p.settings > 0)
        assertNull(BackupSafety.preview("x", "не json", null, emptyList()))
        assertEquals(Counts(1, 1, 1), BackupSafety.counts(Backup.fromJson(fin)))
        // строки резерва по-прежнему собираются и разбираются (лист A прежнего формата читается)
        val rows = GoogleSync.vaultRows(texts.toList(), "s")
        assertEquals(texts, GoogleSync.vaultParse(rows).second)
    }
}
