package com.kurmashev.moneta.google

import com.kurmashev.moneta.knowledge.PriceIntel
import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.receipt.Merchants
import com.kurmashev.moneta.receipt.ReceiptAi
import com.kurmashev.moneta.receipt.ReceiptItem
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
        "Валюта", "Категория", "Подкатегория", "ID операции", "Счёт",
        // Collection 2.0: товар коллекции, источник цены и изменение к прошлой цене того же товара в этом магазине
        "ID товара", "Источник", "Изменение цены, %",
        // PRICE-002: цена за единицу до скидки и скидка строки — только если напечатаны в чеке (иначе пусто)
        "Цена до скидки", "Скидка")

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
        // изменение цены каждой позиции — по журналу цен (тот же товар, магазин и валюта, по дате покупки)
        val change = HashMap<String, Double>()
        runCatching {
            PriceIntel.observations(receipts).values.forEach { h ->
                PriceIntel.timeline(h, tz).forEach { (o, d) -> d?.pct?.let { change["${o.receiptId}#${o.index + 1}"] = Math.round(it * 100) / 100.0 } }
            }
        }
        for (r in receipts.sortedByDescending { it.date }) {
            val list = runCatching { PriceIntel.withDiscounts(r).first }.getOrElse { ReceiptAi.itemsFromJson(r.itemsJson) }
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
                    it.opId ?: "", accs[op?.accountId ?: r.accountId]?.name ?: "",
                    it.productId ?: "", if (PriceIntel.isManual(r)) "Вручную" else "Чек", change["${r.id}#${i + 1}"] ?: "",
                    it.priceOriginal?.let { v -> Math.round(v * 100) / 100.0 } ?: "", it.discount?.let { v -> Math.round(v * 100) / 100.0 } ?: ""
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

    /**
     * Чеки из таблицы (листы «Чеки» и «Позиции») — для тех, которых нет на телефоне (после переустановки, если копия
     * старее таблицы или её нет). Позиции и их связь с операциями — из «Позиций», фото — по ссылке на Диск (скачивается
     * при открытии чека). Чеки, удалённые на телефоне, не возвращаются (их ID есть в базе).
     */
    fun fromSheet(
        receiptRows: List<List<Any?>>, itemRows: List<List<Any?>>, known: Set<String>,
        accountsByName: Map<String, AccountEntity>, ops: Map<String, OperationEntity>, dir: String, tz: TimeZone
    ): List<ReceiptEntity> {
        val itemsBy = itemRows.groupBy { SheetRows.str(it.getOrNull(1)) }
        val photo = Regex("/file/d/([A-Za-z0-9_-]+)")
        return receiptRows.mapNotNull { r ->
            val id = SheetRows.str(r.getOrNull(0))
            if (id.isEmpty() || id in known) return@mapNotNull null
            val date = SheetRows.num(r.getOrNull(1))?.let { SheetRows.serialToMs(it, tz) } ?: return@mapNotNull null
            val items = (itemsBy[id] ?: emptyList())
                .sortedBy { SheetRows.str(it.getOrNull(0)).substringAfterLast('#').toIntOrNull() ?: 0 }
                .map { it ->
                    val root = SheetRows.str(it.getOrNull(10)).takeIf { c -> c != "запись удалена" }.orEmpty()
                    ReceiptItem(SheetRows.str(it.getOrNull(5)), SheetRows.num(it.getOrNull(6)) ?: 1.0,
                        SheetRows.num(it.getOrNull(7)) ?: 0.0, SheetRows.num(it.getOrNull(8)) ?: 0.0,
                        SheetRows.str(it.getOrNull(11)).ifEmpty { root }, opId = SheetRows.str(it.getOrNull(12)).ifEmpty { null },
                        productId = SheetRows.str(it.getOrNull(14)).ifEmpty { null },
                        priceOriginal = SheetRows.num(it.getOrNull(17))?.takeIf { v -> v >= 0.005 },
                        discount = SheetRows.num(it.getOrNull(18))?.takeIf { v -> v >= 0.005 })
                }
            val accName = SheetRows.str(r.getOrNull(6))
            val acc = accountsByName[accName]?.id
                ?: items.firstNotNullOfOrNull { it.opId?.let { o -> ops[o]?.accountId } }
                ?: ops.values.firstOrNull { it.receiptId == id }?.accountId ?: ""
            ReceiptEntity(id = id, date = date, store = SheetRows.str(r.getOrNull(2)), total = SheetRows.num(r.getOrNull(3)) ?: 0.0,
                currency = SheetRows.str(r.getOrNull(4)), accountId = acc, imagePath = java.io.File(dir, "$id.jpg").absolutePath,
                itemsJson = ReceiptAi.itemsToJson(items), driveFileId = photo.find(SheetRows.str(r.getOrNull(7)))?.groupValues?.get(1),
                status = ReceiptStatus.CONFIRMED, createdAt = date,
                model = if ((itemsBy[id] ?: emptyList()).any { SheetRows.str(it.getOrNull(15)) == "Вручную" }) PriceIntel.MANUAL_MODEL else "")
        }
    }
}
