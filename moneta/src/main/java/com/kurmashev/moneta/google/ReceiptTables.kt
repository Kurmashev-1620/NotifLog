package com.kurmashev.moneta.google

import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.receipt.Merchants
import com.kurmashev.moneta.receipt.ReceiptAi
import java.security.MessageDigest
import java.util.TimeZone

/*
 * Листы «Позиции» и «Продавцы» (ZENI-010/012, по замечанию к 1.4: товары были перечислением в одной ячейке).
 * Каждая строка связана ID: позиция → чек → операция (платёж или её доля) → счёт; продавец → его чеки.
 * Листы только для просмотра: источник данных — приложение, при синхронизации они пересобираются.
 */
object ReceiptTables {
    const val ITEMS = "Позиции"
    const val MERCHANTS = "Продавцы"
    const val ITEMS_ID = 10
    const val MERCHANTS_ID = 11

    val ITEMS_HEADER = listOf("ID позиции", "ID чека", "Дата", "Магазин", "ID продавца", "Товар", "Кол-во", "Цена", "Сумма",
        "Валюта", "Категория", "Подкатегория", "ID операции", "Счёт")

    val MERCHANTS_HEADER = listOf("ID продавца", "Продавец", "Варианты названий", "Категории › подкатегории", "Чеков", "Позиций",
        "Сумма", "Валюта", "Первый чек", "Последний чек")

    /** Постоянный ID продавца — от нормализованного имени (одинаков на всех устройствах и после восстановления) */
    fun merchantId(store: String): String {
        val n = Merchants.norm(store)
        if (n.isEmpty()) return ""
        val h = MessageDigest.getInstance("SHA-1").digest(n.toByteArray()).joinToString("") { "%02x".format(it) }
        return "m-" + h.take(10)
    }

    fun items(
        receipts: List<ReceiptEntity>, ops: Map<String, OperationEntity>, cats: Map<String, CategoryEntity>,
        accs: Map<String, AccountEntity>, tz: TimeZone
    ): List<List<Any>> {
        val out = ArrayList<List<Any>>()
        for (r in receipts.sortedByDescending { it.date }) {
            val list = ReceiptAi.itemsFromJson(r.itemsJson)
            list.forEachIndexed { i, it ->
                val op = it.opId?.let { id -> ops[id] }?.takeIf { o -> !o.deleted }
                // запись по позиции удалена владельцем — позиция чека остаётся (это данные документа), помечаем
                val gone = it.opId != null && op == null
                val cat = op?.let { cats[it.categoryId] }
                val root = cat?.parentId?.let { cats[it] } ?: cat
                out += listOf(
                    "${r.id}#${i + 1}", r.id, SheetRows.msToSerial(startOfDay(r.date), tz), r.store, merchantId(r.store),
                    it.name, it.qty, Math.round(it.price * 100) / 100.0, Math.round(it.sum * 100) / 100.0, r.currency,
                    if (gone) "запись удалена" else root?.name ?: it.category, if (cat?.parentId != null) cat.name else "",
                    it.opId ?: "", accs[op?.accountId ?: r.accountId]?.name ?: ""
                )
            }
        }
        return out
    }

    /** Сумма по продавцу — в основной валюте, по фактически записанным операциям чеков */
    fun merchants(
        receipts: List<ReceiptEntity>, opsByReceipt: Map<String, List<OperationEntity>>, cats: Map<String, CategoryEntity>,
        base: String, tz: TimeZone
    ): List<List<Any>> =
        receipts.filter { Merchants.norm(it.store).isNotEmpty() }
            .groupBy { Merchants.norm(it.store) }
            .map { (_, rs) ->
                val ops = rs.flatMap { opsByReceipt[it.id] ?: emptyList() }
                val names = rs.map { it.store.trim() }.distinct()
                val catNames = ops.mapNotNull { cats[it.categoryId]?.let { c -> fullName(c, cats.values.toList()) } }.distinct()
                val items = rs.sumOf { ReceiptAi.itemsFromJson(it.itemsJson).size }
                listOf<Any>(
                    merchantId(rs.first().store), Merchants.display(names.first()), names.joinToString("; "), catNames.joinToString("; "),
                    rs.size, items, Math.round(ops.sumOf { it.amountBase } * 100) / 100.0, base,
                    SheetRows.msToSerial(startOfDay(rs.minOf { it.date }), tz), SheetRows.msToSerial(startOfDay(rs.maxOf { it.date }), tz)
                )
            }
            .sortedByDescending { (it[6] as Double) }
}
