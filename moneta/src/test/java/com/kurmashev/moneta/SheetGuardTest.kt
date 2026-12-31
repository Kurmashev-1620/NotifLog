package com.kurmashev.moneta

import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.google.BackupSafety
import com.kurmashev.moneta.google.GoogleSync
import com.kurmashev.moneta.google.ReceiptTables
import com.kurmashev.moneta.google.SheetFormat
import com.kurmashev.moneta.google.SheetGuard
import com.kurmashev.moneta.google.SheetGuard.Kind
import com.kurmashev.moneta.google.SheetGuard.Side
import com.kurmashev.moneta.google.SheetRows
import org.junit.Assert.*
import org.junit.Test
import java.util.TimeZone

/** Аудит синхронизации 31.12.2026: когда правки таблицы принимаются, а когда ZENI останавливается и спрашивает. Данные вымышленные */
class SheetGuardTest {
    private val dhaka = TimeZone.getTimeZone("Asia/Dhaka")       // UTC+6
    private val bangkok = TimeZone.getTimeZone("Asia/Bangkok")   // UTC+7
    private val acc = AccountEntity("a1", "Карта", "KZT")
    private val cat = CategoryEntity("c1", "Кафе", OpType.EXPENSE, "food", 0xFF000000)
    private val t0 = 1_798_000_000_000L

    private fun op(n: Int, amount: Double = 100.0 + n) = OperationEntity("op-$n", OpType.EXPENSE, amount, "KZT", amount, 1.0, "a1", "c1",
        t0 + n * 60_000L, comment = "трата $n", updatedAt = t0)
    private fun row(o: OperationEntity, tz: TimeZone = dhaka) = SheetRows.opRow(o, mapOf("c1" to cat), mapOf("a1" to acc), tz)
    private fun hashes(ops: List<OperationEntity>, tz: TimeZone = dhaka) = ops.associate { it.id to SheetRows.hash(row(it, tz), 12) }
    private val head = SheetRows.opsHeader("KZT")
    private fun hand(date: Any, amount: Any, tags: String = "", id: String = ""): List<Any?> =
        listOf(id, date, "Расход", amount, "KZT", "", "", "Кафе", "Карта", "вручную", tags)
    private fun List<Any?>.with(i: Int, v: Any?) = toMutableList().also { it[i] = v }

    private fun plan(rows: List<List<Any?>>, ops: List<OperationEntity>, base: String = "KZT", decisions: Set<String> = emptySet(),
                     newIds: Map<String, String> = emptyMap(), interrupted: Boolean = false, hashes: Map<String, String> = hashes(ops),
                     now: TimeZone = dhaka, lastSync: Long = t0 + 1) =
        SheetGuard.planOps(SheetGuard.OpsInput(rows, hashes, ops.associateBy { it.id }, emptySet(), { row(it) }, base, dhaka, now,
            decisions, newIds, interrupted, lastSync))

    // ---------- 1. Массовое удаление ----------

    @Test fun fewDeletedRows_deleteOperations_asBefore() {
        val ops = (1..40).map { op(it) }
        val p = plan(listOf(head) + ops.drop(3).map { row(it) }, ops)
        assertNull(p.problem); assertEquals(listOf("op-1", "op-2", "op-3"), p.delete.sorted()); assertTrue(p.take.isEmpty())
    }

    @Test fun manyMissingRows_stopAndAsk_eachChoiceWorks() {
        val ops = (1..40).map { op(it) }
        val rows = listOf(head) + ops.take(1).map { row(it) }
        val p = plan(rows, ops).problem!!
        assertEquals(Kind.MISSING, p.kind); assertTrue(p.canTable)
        assertEquals(39, plan(rows, ops, decisions = setOf(p.decision(Side.TABLE))).delete.size)
        assertTrue(plan(rows, ops, decisions = setOf(p.decision(Side.PHONE))).let { it.problem == null && it.delete.isEmpty() })
        // решение не действует на другую пропажу
        assertNotNull(plan(listOf(head) + ops.drop(39).map { row(it) }, ops, decisions = setOf(p.decision(Side.TABLE))).problem)
    }

    @Test fun shiftedColumns_stop_andNothingIsDeleted() {
        val ops = (1..3).map { op(it) }
        val good = listOf(head) + ops.map { row(it) }
        listOf(good.map { listOf<Any?>("") + it }, good.map { it.drop(1) }, good.map { it.take(3) + listOf<Any?>("") + it.drop(3) }).forEach { rows ->
            val p = plan(rows, ops)
            assertEquals(Kind.HEADER, p.problem?.kind); assertTrue(p.delete.isEmpty()); assertFalse(p.problem!!.canTable)
        }
        assertEquals(Kind.HEADER, plan(good.drop(1), ops).problem?.kind)                       // строку заголовков удалили
        assertNull(plan(listOf(head.with(3, "Сколько")) + good.drop(1), ops).problem)       // один заголовок переименован — не мешает
    }

    @Test fun afterInterruptedWrite_missingRowsAreNotDeletions_andAppendedRowIsTaken() {
        val ops = (1..30).map { op(it) }
        val p = plan(listOf(emptyList(), hand(46386.5, 700)), ops, interrupted = true)
        assertNull(p.problem); assertTrue(p.delete.isEmpty()); assertEquals(700.0, p.take.single().amount, 0.0)
        assertEquals(1, plan(listOf(hand(46386.5, 700)), ops, interrupted = true).take.size)   // дописали в самую первую строку
    }

    // ---------- 2. Новые строки без ID ----------

    @Test fun rowWithoutId_sameIdOnRetry_andSkippedWhenAlreadySaved() {
        val rows = listOf(head, hand(46386.5, 700), hand(46386.5, 700))
        val a = plan(rows, emptyList())
        assertEquals(2, a.take.map { it.id }.toSet().size)                                       // две одинаковые траты — это две траты
        assertEquals(a.take.map { it.id }, plan(rows, emptyList(), newIds = a.newIds).take.map { it.id })
        val saved = a.take.map { op(1).copy(id = it.id) }
        assertTrue(plan(rows, saved, newIds = a.newIds, hashes = emptyMap()).take.isEmpty())
    }

    @Test fun rowFromAnotherTool_withUuidAndSerialDate_isAccepted() {
        val t = plan(listOf(head, hand(46386.5, 950, id = "7d0f5c1e-0000-4000-8000-000000000001")), listOf(op(1)), hashes = emptyMap(), now = bangkok).take.single()
        assertEquals("7d0f5c1e-0000-4000-8000-000000000001", t.id)
        assertEquals(SheetRows.serialToMs(46386.5, bangkok), t.date)
    }

    // ---------- 3. Непонятые строки и возвраты ----------

    @Test fun textDates_areRead_wrongOnesAreNot() {
        val d = { s: Any -> SheetGuard.date(s, dhaka) }
        assertEquals(SheetRows.serialToMs(46386.0, dhaka), d("30.12.2026"))
        assertEquals(d("30.12.2026 14:30"), d("2026-12-30T14:30:00+06:00"))
        assertEquals(d("30.12.2026 14:30"), d("2026-12-30T08:30:00Z"))
        listOf("завтра", "31.02.2026", "30.12", 30.12, "30.12.26", "").forEach { assertNull("$it", d(it)) }
    }

    @Test fun unreadableRow_stops_withRowNumber_andCanBeSkipped() {
        val rows = listOf(head, row(op(1)), hand("завтра", 500))
        val p = plan(rows, listOf(op(1))).problem!!
        assertEquals(Kind.ROWS, p.kind); assertTrue(p.message.contains("строка 3")); assertTrue(p.message.contains("завтра"))
        assertTrue(plan(rows, listOf(op(1)), decisions = setOf(p.decision(Side.PHONE))).let { it.problem == null && it.take.isEmpty() })
        assertEquals(Kind.ROWS, plan(listOf(head, hand(46386.5, -500)), emptyList()).problem?.kind)      // минус: трата или возврат — неясно
    }

    @Test fun refund_roundTrips() {
        val r = op(1, -300.0)
        assertEquals(-300.0, plan(listOf(head, row(r)), emptyList(), hashes = emptyMap()).take.single().amount, 0.0)   // восстановление из листов
        assertEquals(-250.0, plan(listOf(head, row(r).with(3, -250.0)), listOf(r)).take.single().amount, 0.0)          // правка возврата
        assertEquals(-80.0, plan(listOf(head, hand(46386.5, -80, tags = "Возврат")), emptyList()).take.single().amount, 0.0)
        assertEquals(-1300.0 to 5.0, GoogleSync.baseAmount(-260.0, "RUB", "KZT", null, -1300.0, null))
    }

    // ---------- 4. Повтор ID ----------

    @Test fun copiedRow_becomesNewOperation_originalStays() {
        val o = op(1).copy(receiptId = "r1")
        val p = plan(listOf(head, row(o).with(3, 999.0), row(o)), listOf(o))
        assertNull(p.problem); assertTrue(p.delete.isEmpty())
        val t = p.take.single()
        assertTrue(t.copy); assertNull(t.existing); assertNotEquals("op-1", t.id); assertEquals(999.0, t.amount, 0.0)
    }

    @Test fun ambiguousCopies_stop() {
        val o = op(1)
        assertEquals(Kind.DUPLICATE, plan(listOf(head, row(o), row(o)), listOf(o)).problem?.kind)
        assertEquals(Kind.DUPLICATE, plan(listOf(head, row(o).with(3, 5.0), row(o).with(3, 6.0)), listOf(o)).problem?.kind)
    }

    // ---------- 6. Другая основная валюта ----------

    @Test fun otherBaseCurrency_newRowsStop_editsUseOwnRate() {
        val fresh = plan(listOf(head, row(op(1))), emptyList(), base = "RUB", hashes = emptyMap())
        assertEquals(Kind.BASE, fresh.problem?.kind); assertTrue(fresh.problem!!.message.contains("KZT"))
        val edit = plan(listOf(head, row(op(1)).with(3, 7.0)), listOf(op(1)), base = "RUB")
        assertNull(edit.problem); assertTrue(edit.baseDiffers)
        assertNull(plan(listOf(head, row(op(1))), listOf(op(1)), base = "RUB").problem)      // только сменили валюту — правок нет
        val c = Backup.Content("KZT", emptyList(), emptyList(), listOf(op(1)), emptyList())
        assertNotNull(BackupSafety.baseMismatch(c, "RUB")); assertNull(BackupSafety.baseMismatch(c, "KZT"))
    }

    // ---------- 7. Правки с двух сторон ----------

    @Test fun editedOnBothSides_asks_andEachChoiceWorks() {
        val old = op(1); val phone = old.copy(amount = 50.0, amountBase = 50.0, updatedAt = t0 + 500_000)
        val rows = listOf(head, row(old).with(3, 77.0))
        val p = plan(rows, listOf(phone), hashes = hashes(listOf(old))).problem!!
        assertEquals(Kind.CONFLICT, p.kind); assertTrue(p.message.contains("50") && p.message.contains("77"))
        assertEquals(77.0, plan(rows, listOf(phone), hashes = hashes(listOf(old)), decisions = setOf(p.decision(Side.TABLE))).take.single().amount, 0.0)
        assertTrue(plan(rows, listOf(phone), hashes = hashes(listOf(old)), decisions = setOf(p.decision(Side.PHONE))).take.isEmpty())
        // изменено только с одной стороны — как раньше, без вопросов
        assertEquals(77.0, plan(rows, listOf(old)).take.single().amount, 0.0)
        assertTrue(plan(listOf(head, row(old)), listOf(phone), hashes = hashes(listOf(old))).let { it.problem == null && it.take.isEmpty() })
    }

    @Test fun editedOnPhone_deletedInSheet_asks() {
        val ops = (1..10).map { op(it) }
        val now = ops.drop(1) + ops[0].copy(amount = 1.0, updatedAt = t0 + 900_000)
        assertEquals(Kind.CONFLICT, plan(listOf(head) + ops.drop(1).map { row(it) }, now, hashes = hashes(ops)).problem?.kind)
    }

    @Test fun oneColumnSorted_asks() {
        val ops = (1..300).map { op(it) }
        val rows = ops.mapIndexed { i, o -> row(o).with(3, ops[299 - i].amount) }
        assertEquals(Kind.MASS_EDIT, plan(listOf(head) + rows, ops).problem?.kind)
    }

    // ---------- 8. Переименованный лист ----------

    @Test fun renamedSheet_isRenamedBack_unlessNameIsTaken() {
        fun s(id: Int, t: String) = SheetFormat.SheetInfo(id, t, emptyList(), 0, emptyList())
        assertEquals(listOf(1 to "Операции"), SheetGuard.renames(listOf(s(1, "Траты"), s(2, "Переводы"), s(50, "Мой лист"))).first)
        assertNotNull(SheetGuard.renames(listOf(s(1, "Траты"), s(50, "Операции"))).second)
        assertTrue(SheetGuard.renames(listOf(s(1, "Операции"), s(ReceiptTables.ITEMS_ID, ReceiptTables.ITEMS))).let { it.first.isEmpty() && it.second == null })
    }

    // ---------- 11. Часовой пояс ----------

    @Test fun sheetZone_isFoundFromData_evenWithSomeEdits() {
        val ops = (1..50).map { op(it * 1000) }
        val pairs = ops.mapIndexed { i, o -> (if (i < 5) 46000.0 else SheetRows.msToSerial(o.date, dhaka)) to o.date }
        val z = SheetGuard.zoneOf(pairs, bangkok)!!
        assertEquals(dhaka.getOffset(t0), z.getOffset(t0))
        assertSame(bangkok, SheetGuard.zoneOf(ops.map { SheetRows.msToSerial(it.date, bangkok) to it.date }, bangkok))
        assertNull(SheetGuard.zoneOf(emptyList(), bangkok))
    }

    @Test fun phoneMoved_editInSheet_keepsMomentOfOperation() {
        val o = op(1)
        val t = plan(listOf(head, row(o).with(3, 5.0)), listOf(o), now = bangkok).take.single()
        assertEquals(o.date, t.date)
    }

    // ---------- Переводы ----------

    @Test fun transfers_handWritten_areTaken_unclearStop() {
        val h = SheetRows.TRANSFERS_HEADER
        fun go(vararg r: List<Any?>) = SheetGuard.planTransfers(listOf(h) + r, setOf("t1"), emptySet(), { id, n -> id == "a1" || n in setOf("Карта", "Наличные") },
            dhaka, bangkok, emptySet())
        val ok = listOf<Any?>("", 46386.5, "Карта", "Наличные", 100, "KZT", "", "KZT", "снял")
        go(ok).let { assertNull(it.problem); assertEquals(100.0, it.take.single().to, 0.0); assertEquals(1, it.newIds.size) }
        assertEquals(Kind.TRANSFERS, go(ok.with(2, "Нет такого")).problem?.kind)
        assertEquals(Kind.TRANSFERS, go(ok.with(1, "вчера")).problem?.kind)
        assertTrue(go(ok.with(0, "t1")).let { it.problem == null && it.take.isEmpty() })
        assertEquals(Kind.TRANSFERS, go(ok.with(0, "t1"), ok.with(0, "t1").with(4, 5)).problem?.kind)
    }
}
