package com.kurmashev.moneta.knowledge

import com.kurmashev.moneta.MonetaApp
import com.kurmashev.moneta.data.AccountEntity
import com.kurmashev.moneta.data.ReceiptEntity
import com.kurmashev.moneta.data.ReceiptStatus
import com.kurmashev.moneta.data.newId
import com.kurmashev.moneta.receipt.ReceiptAi
import com.kurmashev.moneta.receipt.ReceiptItem
import com.kurmashev.moneta.receipt.ReceiptPlan
import com.kurmashev.moneta.receipt.ReceiptSaver

/*
 * Collection 2.0, COL-006–012: покупка из коллекции без чека (docs/ZENI-COLLECTION-2.md §04).
 *
 * Ручная покупка сохраняется тем же путём, что и чек: строка чека без фото (model = «manual») → ReceiptSaver.confirm
 * (одно списание, привязка к трате из уведомления — без второго списания) → Learning.afterSave (магазин, товары, написания).
 * Поэтому история цен, ассортимент магазина, копии на Диске, резерв и листы «Чеки»/«Позиции» работают без новой таблицы
 * и без миграции Room. Последняя цена — только подсказка: в историю попадает цена, которую владелец подтвердил при сохранении.
 * Позиция без цены в покупку не входит (цену не выдумываем).
 */
object ManualPurchase {

    /** Позиция: известный товар (productId) или новый (productId = null, name — как назвал владелец) */
    data class Line(val productId: String?, val name: String, val qty: Double, val price: Double)

    data class Plan(
        val store: String, val merchantId: String?, val date: Long, val currency: String, val account: AccountEntity,
        val category: String, val lines: List<Line>, val linkOpId: String? = null, val comment: String = "",
        val mode: ReceiptPlan.Mode = ReceiptPlan.Mode.ONE,
        /** Курсы, введённые владельцем (ReceiptSaver.rateKey) */
        val rates: Map<String, Double> = emptyMap()
    )

    sealed class Result {
        data class Saved(val receiptId: String, val linked: Boolean, val productsCreated: Int) : Result()
        data class Error(val message: String) : Result()
        /** Нет курса — покупка не записана, нужно спросить курс */
        data class NoRate(val from: String, val to: String) : Result()
    }

    private fun r2(v: Double) = Math.round(v * 100) / 100.0

    /** Позиции, которые войдут в покупку: количество и цена больше нуля */
    fun valid(lines: List<Line>) = lines.filter { it.qty > 0 && it.price > 0 && it.name.isNotBlank() }

    fun total(lines: List<Line>) = r2(valid(lines).sumOf { r2(it.qty * it.price) })

    fun items(p: Plan): List<ReceiptItem> = valid(p.lines).map {
        ReceiptItem(it.name.trim(), it.qty, it.price, r2(it.qty * it.price), p.category, productId = it.productId)
    }

    /** Что не так — или null, если сохранять можно */
    fun problem(p: Plan): String? = when {
        p.store.isBlank() -> "Выберите магазин"
        valid(p.lines).isEmpty() -> "Добавьте хотя бы один товар с ценой"
        p.category.isBlank() -> "Выберите категорию"
        else -> null
    }

    suspend fun save(p: Plan): Result {
        problem(p)?.let { return Result.Error(it) }
        val dao = MonetaApp.dao
        val items = items(p)
        val total = r2(items.sumOf { it.sum })
        val id = newId()
        val now = System.currentTimeMillis()
        dao.upsertReceipt(ReceiptEntity(id = id, date = p.date, store = p.store.trim(), total = total, currency = p.currency.uppercase(),
            accountId = p.account.id, imagePath = "", itemsJson = ReceiptAi.itemsToJson(items), status = ReceiptStatus.READY,
            model = PriceIntel.MANUAL_MODEL, createdAt = now, error = ""))
        val out = ReceiptSaver.confirm(ReceiptSaver.Draft(id, p.store.trim(), p.date, p.currency, total, items, p.mode, false, p.account, p.linkOpId, rates = p.rates))
        if (out !is ReceiptSaver.Outcome.Saved) {
            // черновик без финансовой записи не оставляем
            dao.receipt(id)?.takeIf { it.status != ReceiptStatus.CONFIRMED }?.let { dao.upsertReceipt(it.copy(deleted = true, updatedAt = System.currentTimeMillis())) }
            if (out is ReceiptSaver.Outcome.NoRate) return Result.NoRate(out.from, out.to)
            return Result.Error((out as? ReceiptSaver.Outcome.Error)?.message ?: "Не удалось сохранить")
        }
        // знания — отдельно от денег: ошибка здесь покупку не отменяет
        var created = 0
        try {
            val rep = Learning.afterSave(MonetaApp.instance.db, id, SmartClassifier.MerchantHint(name = p.store.trim(), id = p.merchantId),
                emptyList(), emptyList(),
                // новый товар, добавленный владельцем, — новый: не связывать сам с похожим по названию
                items.mapIndexedNotNull { i, it -> if (it.productId == null) Learning.ProductChoice(i, null) else null })
            created = rep.productsCreated
        } catch (e: Exception) { android.util.Log.w("ZENI", "Ручная покупка, база знаний: ${e.javaClass.simpleName}") }
        return Result.Saved(id, out.linked, created)
    }

    // ---------- COL-010: позже найден чек ручной покупки ----------

    /** Ручная покупка, похожая на сканируемый чек: тот же магазин, ±3 дня; совпадающие и разные позиции, разница суммы */
    data class Match(val manual: ReceiptEntity, val opId: String, val same: List<String>, val onlyManual: List<String>,
                     val onlyReceipt: List<String>, val diff: Double)

    private const val DAY = 86_400_000L

    private fun key(x: ReceiptItem) = x.productId ?: com.kurmashev.moneta.receipt.Merchants.norm(x.name)

    /**
     * Кандидаты для связывания. Совпадение суммы и времени не считается доказательством — владелец выбирает сам;
     * предлагаются только ручные покупки с одним списанием (его и дополнит чек).
     */
    fun matches(receipts: List<ReceiptEntity>, ops: List<com.kurmashev.moneta.data.OperationEntity>, store: String, date: Long,
                total: Double, items: List<ReceiptItem>, exclude: String): List<Match> {
        val byReceipt = ops.filter { !it.deleted && it.receiptId != null }.groupBy { it.receiptId }
        return receipts.filter { r -> r.id != exclude && !r.deleted && r.status == ReceiptStatus.CONFIRMED && PriceIntel.isManual(r) &&
                com.kurmashev.moneta.receipt.Merchants.same(r.store, store) && Math.abs(r.date - date) <= 3 * DAY }
            .mapNotNull { r ->
                val op = byReceipt[r.id]?.singleOrNull() ?: return@mapNotNull null
                val mine = ReceiptAi.itemsFromJson(r.itemsJson)
                val mk = mine.associateBy { key(it) }; val rk = items.associateBy { key(it) }
                Match(r, op.id, mine.filter { key(it) in rk }.map { it.name }, mine.filter { key(it) !in rk }.map { it.name },
                    items.filter { key(it) !in mk }.map { it.name }, r2(total - r.total))
            }.sortedBy { Math.abs(it.manual.date - date) }
    }

    /**
     * Связать найденный чек с ручной покупкой: списание ручной покупки дополняется составом чека (как трата из уведомления —
     * второго списания нет, сумма списания прежняя), ручная запись покупки уходит в архив, чтобы цены не удвоились.
     */
    suspend fun mergeIntoReceipt(manualId: String, draft: ReceiptSaver.Draft): ReceiptSaver.Outcome {
        val dao = MonetaApp.dao
        val manual = dao.receipt(manualId)?.takeIf { !it.deleted && PriceIntel.isManual(it) } ?: return ReceiptSaver.Outcome.Error("Ручная покупка не найдена")
        val op = dao.opsOfReceipt(manualId).singleOrNull() ?: return ReceiptSaver.Outcome.Error("У ручной покупки несколько записей — свяжите вручную")
        val now = System.currentTimeMillis()
        dao.upsertOperation(op.copy(receiptId = null, updatedAt = now))
        val out = ReceiptSaver.confirm(draft.copy(linkOpId = op.id))
        if (out !is ReceiptSaver.Outcome.Saved) {
            dao.operationById(op.id)?.takeIf { it.receiptId == null }?.let { dao.upsertOperation(it.copy(receiptId = manualId, updatedAt = System.currentTimeMillis())) }
            return out
        }
        dao.upsertReceipt(manual.copy(deleted = true, error = "объединена с чеком ${draft.receiptId}", updatedAt = System.currentTimeMillis()))
        return out
    }
}
