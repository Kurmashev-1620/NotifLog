package com.kurmashev.moneta

import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.google.ReceiptTables
import com.kurmashev.moneta.google.SheetRows
import com.kurmashev.moneta.receipt.ReceiptAi
import com.kurmashev.moneta.receipt.ReceiptItem
import org.junit.Assert.*
import org.junit.Test
import java.util.TimeZone

/** Чеки возвращаются из листов «Чеки» и «Позиции» таблицы так же, как были записаны */
class ReceiptsFromSheetTest {
    private val tz = TimeZone.getTimeZone("Asia/Almaty")
    private val acc = AccountEntity(name = "Kaspi Gold", currency = "KZT")
    private val food = CategoryEntity(name = "Продукты", type = OpType.EXPENSE, icon = "cart", color = 0)
    private val milk = CategoryEntity(name = "Молочные", type = OpType.EXPENSE, icon = "cart", color = 0, parentId = food.id)

    private fun setup(): Triple<ReceiptEntity, OperationEntity, List<List<Any?>>> {
        val rid = newId()
        val op = OperationEntity(type = OpType.EXPENSE, amount = 2170.0, currency = "KZT", amountBase = 2170.0, rate = 1.0,
            accountId = acc.id, categoryId = milk.id, date = 1765600000000, source = Source.RECEIPT, receiptId = rid)
        val items = listOf(ReceiptItem("Молоко 1 л", 2.0, 650.0, 1300.0, "Молочные", opId = op.id),
            ReceiptItem("Сыр", 0.3, 2900.0, 870.0, "Молочные", opId = op.id))
        val r = ReceiptEntity(id = rid, date = 1765600000000, store = "MAGNUM", total = 2170.0, currency = "KZT", accountId = acc.id,
            imagePath = "/x/$rid.jpg", itemsJson = ReceiptAi.itemsToJson(items), driveFileId = "1AbC-d_9")
        val rows = listOf<List<Any?>>(SheetRows.receiptRow(r, mapOf(acc.id to acc), tz))
        return Triple(r, op, rows)
    }

    @Test fun receiptAndItemsComeBack() {
        val (r, op, rows) = setup()
        val itemRows: List<List<Any?>> = ReceiptTables.items(listOf(r), mapOf(op.id to op), mapOf(food.id to food, milk.id to milk), mapOf(acc.id to acc), tz)
        val back = ReceiptTables.fromSheet(rows, itemRows, emptySet(), mapOf(acc.name to acc), mapOf(op.id to op), "/files/receipts", tz).single()
        assertEquals(r.id, back.id)
        assertEquals("MAGNUM", back.store)
        assertEquals(2170.0, back.total, 0.001)
        assertEquals(acc.id, back.accountId)
        assertEquals("1AbC-d_9", back.driveFileId)
        assertEquals("/files/receipts/${r.id}.jpg", back.imagePath)
        assertEquals(ReceiptStatus.CONFIRMED, back.status)
        assertTrue(Math.abs(back.date - r.date) < 86_400_000)   // дата — по суткам таблицы
        val items = ReceiptAi.itemsFromJson(back.itemsJson)
        assertEquals(listOf("Молоко 1 л", "Сыр"), items.map { it.name })
        assertEquals(2170.0, items.sumOf { it.sum }, 0.001)
        assertTrue(items.all { it.opId == op.id })
        assertEquals("Молочные", items[0].category)
    }

    @Test fun knownOrDeletedOnPhone_notReturned() {
        val (r, op, rows) = setup()
        assertTrue(ReceiptTables.fromSheet(rows, emptyList(), setOf(r.id), mapOf(acc.name to acc), mapOf(op.id to op), "/f", tz).isEmpty())
    }

    @Test fun unknownAccountName_takesAccountFromOperation() {
        val (r, op, rows) = setup()
        val back = ReceiptTables.fromSheet(rows, emptyList(), emptySet(), emptyMap(), mapOf(op.id to op), "/f", tz).single()
        assertEquals(acc.id, back.accountId)
    }

    @Test fun productIdAndManualSource_comeBack_priceChangeColumn() {
        val (r0, op, rows0) = setup()
        val items = listOf(ReceiptItem("Хлеб", 1.0, 90.0, 90.0, "Молочные", opId = op.id, productId = "p-bread"))
        val r = r0.copy(itemsJson = ReceiptAi.itemsToJson(items), model = "manual", status = ReceiptStatus.CONFIRMED)
        val older = r0.copy(id = "older", date = r0.date - 2 * 86_400_000L, status = ReceiptStatus.CONFIRMED,
            itemsJson = ReceiptAi.itemsToJson(listOf(ReceiptItem("Хлеб", 1.0, 80.0, 80.0, "Молочные", productId = "p-bread"))))
        val itemRows: List<List<Any?>> = ReceiptTables.items(listOf(r, older), mapOf(op.id to op), mapOf(food.id to food, milk.id to milk), mapOf(acc.id to acc), tz)
        assertEquals(ReceiptTables.ITEMS_HEADER.size, itemRows[0].size)
        val mine = itemRows.first { it[1] == r.id }
        assertEquals("p-bread", mine[14]); assertEquals("Вручную", mine[15]); assertEquals(12.5, mine[16])
        val back = ReceiptTables.fromSheet(listOf(SheetRows.receiptRow(r, mapOf(acc.id to acc), tz)), itemRows, emptySet(),
            mapOf(acc.name to acc), mapOf(op.id to op), "/f", tz).single()
        assertEquals("p-bread", ReceiptAi.itemsFromJson(back.itemsJson).single().productId)
        assertEquals("manual", back.model)
    }
}
