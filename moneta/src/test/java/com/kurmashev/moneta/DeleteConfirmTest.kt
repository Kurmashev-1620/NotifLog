package com.kurmashev.moneta

import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.google.SheetRows
import com.kurmashev.moneta.ui.DeletePreview
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** FIN-001: что показывает окно «Удалить операцию?» и что удалённая операция не возвращается из таблицы. Данные — тестовые. */
class DeleteConfirmTest {
    private val salary = CategoryEntity(id = "c1", name = "Зарплата", type = OpType.INCOME, icon = "salary", color = 0)
    private val cafe = CategoryEntity(id = "c2", name = "Кафе", type = OpType.EXPENSE, icon = "restaurant", color = 0)
    private val canteen = CategoryEntity(id = "c3", name = "Столовая", type = OpType.EXPENSE, icon = "restaurant", color = 0, parentId = "c2")
    private val kaspi = AccountEntity(id = "a1", name = "Kaspi Gold", currency = "KZT")
    private val dep = AccountEntity(id = "a2", name = "Депозит KZT", currency = "KZT")
    private val cats = listOf(salary, cafe, canteen); private val accs = listOf(kaspi, dep)

    @Test fun income_removalLowersBalance() {
        val op = OperationEntity(id = "o1", type = OpType.INCOME, amount = 45000.0, currency = "KZT", amountBase = 45000.0, accountId = "a1", categoryId = "c1", date = 0)
        val i = DeletePreview.of(op, cats, accs)
        assertEquals("Доход", i.kind); assertEquals("Зарплата", i.title); assertEquals(1, i.sign)
        assertEquals(-45000.0, i.effects.single().delta, 0.0); assertEquals("Kaspi Gold", i.effects.single().account)
        assertNull(i.note)
    }

    @Test fun expense_subcategory_fromReceipt_raisesBalance_withNote() {
        val op = OperationEntity(id = "o2", type = OpType.EXPENSE, amount = 260.0, currency = "BDT", amountBase = 957.0, accountId = "a1",
            categoryId = "c3", date = 0, receiptId = "r1", source = Source.RECEIPT)
        val i = DeletePreview.of(op, cats, accs)
        assertEquals("Кафе", i.title); assertTrue(i.subtitle.startsWith("Столовая"))
        assertEquals(260.0, i.effects.single().delta, 0.0); assertEquals("BDT", i.effects.single().currency)
        assertNotNull(i.note)
        val push = DeletePreview.of(op.copy(receiptId = null, source = Source.PUSH), cats, accs)
        assertTrue(push.note!!.contains("уведомлен"))
    }

    @Test fun transfer_bothAccounts_andFee() {
        val t = TransferEntity(id = "t1", fromAccountId = "a1", toAccountId = "a2", fromAmount = 30000.0, toAmount = 30000.0, date = 0)
        val fee = OperationEntity(id = "f", type = OpType.EXPENSE, amount = 100.0, currency = "KZT", amountBase = 100.0, accountId = "a1", categoryId = "c2", date = 0)
        val i = DeletePreview.ofTransfer(t, fee, accs)
        assertEquals(0, i.sign); assertEquals("Kaspi Gold → Депозит KZT", i.subtitle)
        assertEquals(listOf(30100.0, -30000.0), i.effects.map { it.delta })
        assertNotNull(i.note)
    }

    @Test fun deletedOperation_notRestoredFromStaleSheetRow() {
        // строка ещё в таблице (облако не успело обновиться), а операция удалена в приложении — строку не берём
        assertTrue(SheetRows.skipOpRow("o1", setOf("o1"), "h", "h2", false))
        assertTrue(SheetRows.skipOpRow("o1", setOf("o1"), null, "h", false))
    }
}
