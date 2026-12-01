package com.kurmashev.moneta

import com.kurmashev.moneta.receipt.ReceiptAi
import com.kurmashev.moneta.receipt.ReceiptItem
import org.junit.Assert.assertEquals
import org.junit.Test

class ReceiptTest {

    @Test fun parsesFencedJson() {
        val r = ReceiptAi.parse("""```json
{"store":"Magnum","date":"2026-11-30","currency":"kzt","total":1500,"payment":"карта",
 "items":[{"name":"Молоко","qty":2,"price":500,"sum":1000,"category":"Продукты"},
          {"name":"Мыло","qty":1,"price":500,"sum":500,"category":"Дом"},
          {"name":"","sum":10,"category":"Другое"}]}
```""")
        assertEquals("Magnum", r.store)
        assertEquals("KZT", r.currency)
        assertEquals(1500.0, r.total, 0.001)
        assertEquals(2, r.items.size)
    }

    @Test fun totalFallsBackToItems() {
        val r = ReceiptAi.parse("""{"store":"","items":[{"name":"A","sum":120.5,"category":"X"},{"name":"B","price":10,"qty":3,"category":"Y"}]}""")
        assertEquals("Чек", r.store)
        assertEquals(150.5, r.total, 0.001)
    }

    @Test fun extractsText() {
        val resp = """{"candidates":[{"content":{"parts":[{"text":"{\"store\":"},{"text":"\"S\",\"total\":5,\"items\":[]}"}]}}]}"""
        assertEquals("S", ReceiptAi.parse(ReceiptAi.extractText(resp)).store)
    }

    @Test fun splitScalesToTotalWithDiscount() {
        val items = listOf(
            ReceiptItem("a", 1.0, 600.0, 600.0, "Продукты"),
            ReceiptItem("b", 1.0, 300.0, 300.0, "Дом"),
            ReceiptItem("c", 1.0, 100.0, 100.0, "Продукты")
        )
        val s = ReceiptAi.split(items, 900.0)
        assertEquals(listOf("Продукты", "Дом"), s.keys.toList())
        assertEquals(630.0, s["Продукты"]!!, 0.001)
        assertEquals(270.0, s["Дом"]!!, 0.001)
    }

    @Test fun splitResidualGoesToLargest() {
        val items = listOf(
            ReceiptItem("a", 1.0, 1.0, 1.0, "A"),
            ReceiptItem("b", 1.0, 1.0, 1.0, "B"),
            ReceiptItem("c", 1.0, 1.0, 1.0, "C")
        )
        val s = ReceiptAi.split(items, 100.0)
        assertEquals(100.0, s.values.sum(), 0.0001)
    }

    @Test fun splitManualReceipt() {
        val s = ReceiptAi.split(listOf(ReceiptItem("Покупка", 1.0, 0.0, 0.0, "Кафе")), 500.0)
        assertEquals(500.0, s["Кафе"]!!, 0.001)
    }
}
