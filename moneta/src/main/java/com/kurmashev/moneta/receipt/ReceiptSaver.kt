package com.kurmashev.moneta.receipt

import androidx.room.withTransaction
import com.kurmashev.moneta.MonetaApp
import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.push.PushProcessor

/*
 * Подтверждение проверенного чека (ZENI-010…013).
 * Всё — в одной транзакции базы: либо записаны все строки чека и статус «сохранён», либо ничего.
 * Повторное нажатие «Сохранить» (или два подтверждения подряд) ничего не дублирует: чек уже CONFIRMED.
 * Если покупка уже записана из уведомления банка, строки чека раскладывают ту же сумму — без второго списания.
 */
object ReceiptSaver {

    data class Draft(
        val receiptId: String,
        val store: String,
        val date: Long,
        val currency: String,          // валюта чека
        val total: Double,             // итог чека
        val items: List<ReceiptItem>,
        val mode: ReceiptPlan.Mode,
        val merchantAsSub: Boolean,    // магазин — подкатегорией в категории покупки
        val account: AccountEntity,
        val linkOpId: String?          // трата из уведомления, к которой привязать
    )

    sealed class Outcome {
        data class Saved(val ops: Int, val linked: Boolean) : Outcome()
        object AlreadySaved : Outcome()
        data class Error(val message: String) : Outcome()
    }

    private fun r2(v: Double) = Math.round(v * 100) / 100.0

    suspend fun confirm(d: Draft): Outcome {
        val app = MonetaApp.instance
        val dao = MonetaApp.dao
        val base = app.prefs.baseCurrency
        if (d.total <= 0) return Outcome.Error("Проверьте итог чека")
        val lines = ReceiptPlan.build(d.items, d.total, d.mode, d.store.trim())
        if (lines.isEmpty()) return Outcome.Error("Нет позиций")
        val link = d.linkOpId?.let { dao.operationById(it) }?.takeIf { !it.deleted && it.receiptId == null }
        // курсы — до транзакции (могут потребовать сеть)
        val cur = d.currency.trim().uppercase().ifEmpty { d.account.currency }
        val toAcc = if (link != null || cur == d.account.currency) 1.0 else Rates.rate(dao, d.date, cur, d.account.currency) ?: 1.0
        val accToBase = if (d.account.currency == base) 1.0 else Rates.rate(dao, d.date, d.account.currency, base) ?: 1.0
        val trip = app.prefs.activeTripId.ifEmpty { null }

        return app.db.withTransaction {
            val r = dao.receipt(d.receiptId) ?: return@withTransaction Outcome.Error("Чек не найден")
            if (r.status == ReceiptStatus.CONFIRMED) return@withTransaction Outcome.AlreadySaved

            val cats = dao.categoriesOnce().toMutableList()
            val roots = cats.filter { it.type == OpType.EXPENSE && it.parentId == null }
            val fallback = PushProcessor.pickCategory(cats, OpType.EXPENSE, null)
                ?: return@withTransaction Outcome.Error("Нет категорий расходов")

            /** Категория строки: корень по названию, внутри — подкатегория-магазин (найти или создать) */
            suspend fun categoryFor(name: String): CategoryEntity {
                val root = roots.firstOrNull { it.name.equals(name, true) } ?: fallback
                if (!d.merchantAsSub || d.store.isBlank()) return root
                cats.firstOrNull { it.parentId == root.id && !it.deleted && Merchants.same(it.name, d.store) }?.let { return it }
                val sub = CategoryEntity(name = Merchants.display(d.store), type = OpType.EXPENSE, icon = root.icon, color = root.color, parentId = root.id)
                dao.upsertCategory(sub); cats += sub
                return sub
            }

            val now = System.currentTimeMillis()
            // позиция чека → операция, которая её учитывает (сохраняется в позициях чека)
            val opOf = HashMap<Int, String>()
            fun linked() = d.items.mapIndexed { k, it -> it.copy(opId = opOf[k]) }
            if (link != null) {
                // ---- Привязка к уже записанной трате: те же деньги, разложенные по строкам чека ----
                val amounts = ReceiptPlan.allocate(lines.map { it.amount }, link.amount)
                lines.forEachIndexed { i, l ->
                    val cat = categoryFor(l.category)
                    // доли той же оплаты получают ID «<id траты>-<n>» — при удалении чека их можно собрать обратно в одну трату
                    val opId = if (i == 0) link.id else "${link.id}-$i"
                    l.items.forEach { k -> opOf[k] = opId }
                    if (i == 0) dao.upsertOperation(link.copy(categoryId = cat.id, amount = amounts[0], amountBase = r2(amounts[0] * link.rate),
                        receiptId = r.id, comment = l.comment.ifBlank { link.comment }, updatedAt = now))
                    else dao.upsertOperation(TagsToSubs.place(dao, OperationEntity(id = opId,
                        type = OpType.EXPENSE, amount = amounts[i], currency = link.currency, amountBase = r2(amounts[i] * link.rate), rate = link.rate,
                        accountId = link.accountId, categoryId = cat.id, date = link.date, comment = l.comment,
                        source = Source.PUSH, receiptId = r.id, tripId = link.tripId)))
                }
                dao.upsertReceipt(r.copy(status = ReceiptStatus.CONFIRMED, store = d.store.trim(), total = d.total, currency = cur,
                    date = link.date, accountId = link.accountId, itemsJson = ReceiptAi.itemsToJson(linked()), updatedAt = now))
                return@withTransaction Outcome.Saved(lines.size, true)
            }

            // ---- Новая покупка: одно списание со счёта, разложенное по строкам ----
            val inAccTotal = r2(d.total * toAcc)
            val amounts = ReceiptPlan.allocate(lines.map { it.amount }, inAccTotal)
            lines.forEachIndexed { i, l ->
                val cat = categoryFor(l.category)
                val opId = newId()
                l.items.forEach { k -> opOf[k] = opId }
                dao.upsertOperation(TagsToSubs.place(dao, OperationEntity(id = opId,
                    type = OpType.EXPENSE, amount = amounts[i], currency = d.account.currency, amountBase = r2(amounts[i] * accToBase),
                    rate = accToBase, accountId = d.account.id, categoryId = cat.id, date = d.date,
                    comment = if (cur == d.account.currency) l.comment else "${l.comment} (${moneyRaw(l.amount, cur)})",
                    source = Source.RECEIPT, receiptId = r.id, tripId = trip)))
            }
            dao.upsertReceipt(r.copy(status = ReceiptStatus.CONFIRMED, store = d.store.trim(), total = d.total, currency = cur,
                date = d.date, accountId = d.account.id, itemsJson = ReceiptAi.itemsToJson(linked()), updatedAt = now))
            app.prefs.lastAccountId = d.account.id
            Outcome.Saved(lines.size, false)
        }
    }

    /** Отклонить: чек остаётся в архиве, в балансе не участвует */
    suspend fun reject(id: String) {
        val dao = MonetaApp.dao
        val r = dao.receipt(id) ?: return
        if (r.status == ReceiptStatus.CONFIRMED) return
        dao.upsertReceipt(r.copy(status = ReceiptStatus.REJECTED, updatedAt = System.currentTimeMillis()))
    }

    /** Удалить чек совсем. У сохранённого — вместе с его операциями (баланс пересчитается). */
    /** Операция банковского списания, к которой привязан чек (доли получают ID «<её id>-<n>»), или null */
    fun bankOp(ops: List<OperationEntity>): OperationEntity? {
        if (ops.none { it.source == Source.PUSH }) return null
        return ops.firstOrNull { o -> ops.any { it.id.startsWith(o.id + "-") } } ?: ops.minByOrNull { it.date }
    }

    /** Что останется в учёте после удаления чека (для показа ДО подтверждения): операция и её сумма, или null — ничего */
    data class DeletePlan(val keep: OperationEntity?, val keepAmount: Double, val removed: Int)
    fun deletePlan(ops: List<OperationEntity>): DeletePlan {
        val keep = bankOp(ops) ?: return DeletePlan(null, 0.0, ops.size)
        return DeletePlan(keep, r2(ops.sumOf { it.amount }), ops.size - 1)
    }

    suspend fun delete(id: String) {
        val dao = MonetaApp.dao
        val r = dao.receipt(id) ?: return
        val now = System.currentTimeMillis()
        MonetaApp.instance.db.withTransaction {
            val ops = dao.opsOfReceipt(id)
            val plan = deletePlan(ops)
            val keep = plan.keep
            if (keep != null) {
                // покупка подтверждена банком — реальное списание остаётся одной операцией на всю сумму, без чека
                dao.upsertOperation(keep.copy(amount = plan.keepAmount, amountBase = r2(plan.keepAmount * keep.rate), receiptId = null, updatedAt = now))
                ops.filter { it.id != keep.id }.forEach { dao.upsertOperation(it.copy(deleted = true, updatedAt = now)) }
            } else ops.forEach { dao.upsertOperation(it.copy(deleted = true, updatedAt = now)) }
            dao.upsertReceipt(r.copy(deleted = true, updatedAt = now))
        }
    }

    /** Результат удаления выбранных записей чека */
    data class RemovePlan(val toDelete: List<OperationEntity>, val keep: OperationEntity?, val keepNewAmount: Double, val blocked: Boolean)

    /**
     * Удаление выбранных записей сохранённого чека.
     * Обычный чек: выбранные операции удаляются (сумма записей уменьшается — расхождение с итогом видно на странице чека).
     * Чек, привязанный к уведомлению банка: банковское списание не может «уменьшиться» — суммы выбранных долей
     * возвращаются в основную операцию списания; саму основную операцию так удалить нельзя (blocked) — только весь чек.
     * Оригинальные данные чека (итог, позиции) не меняются.
     */
    fun removePlan(ops: List<OperationEntity>, ids: Set<String>): RemovePlan {
        val sel = ops.filter { it.id in ids }
        val bank = bankOp(ops) ?: return RemovePlan(sel, null, 0.0, false)
        if (bank.id in ids) return RemovePlan(emptyList(), bank, bank.amount, true)
        return RemovePlan(sel, bank, r2(bank.amount + sel.sumOf { it.amount }), false)
    }

    suspend fun removeOps(receiptId: String, ids: Set<String>): RemovePlan {
        val dao = MonetaApp.dao
        val now = System.currentTimeMillis()
        var plan: RemovePlan? = null
        MonetaApp.instance.db.withTransaction {
            val ops = dao.opsOfReceipt(receiptId)
            val p = removePlan(ops, ids); plan = p
            if (p.blocked) return@withTransaction
            p.toDelete.forEach { dao.upsertOperation(it.copy(deleted = true, updatedAt = now)) }
            p.keep?.let { k ->
                dao.upsertOperation(k.copy(amount = p.keepNewAmount, amountBase = r2(p.keepNewAmount * k.rate), updatedAt = now))
                // позиции удалённых долей теперь относятся к основной операции списания — связь позиция → платёж сохраняется
                val r = dao.receipt(receiptId)
                if (r != null && p.toDelete.isNotEmpty()) {
                    val gone = p.toDelete.map { it.id }.toSet()
                    val items = ReceiptAi.itemsFromJson(r.itemsJson).map { if (it.opId in gone) it.copy(opId = k.id) else it }
                    dao.upsertReceipt(r.copy(itemsJson = ReceiptAi.itemsToJson(items), updatedAt = now))
                }
            }
        }
        return plan!!
    }

    /** Одна категория выбранным записям; связи с чеком и платежом не трогаются (receiptId, id операции, opId позиций) */
    suspend fun setCategory(ids: Collection<String>, categoryId: String) {
        val dao = MonetaApp.dao
        val now = System.currentTimeMillis()
        MonetaApp.instance.db.withTransaction {
            ids.forEach { id -> dao.operationById(id)?.let { dao.upsertOperation(it.copy(categoryId = categoryId, updatedAt = now)) } }
        }
    }
}
