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
    suspend fun delete(id: String) {
        val dao = MonetaApp.dao
        val r = dao.receipt(id) ?: return
        val now = System.currentTimeMillis()
        MonetaApp.instance.db.withTransaction {
            val ops = dao.opsOfReceipt(id)
            if (ops.any { it.source == Source.PUSH }) {
                // покупка подтверждена банком — реальное списание остаётся одной операцией на всю сумму, без чека
                val keep = ops.firstOrNull { o -> ops.any { it.id.startsWith(o.id + "-") } } ?: ops.minByOrNull { it.date }!!
                val sum = r2(ops.sumOf { it.amount })
                dao.upsertOperation(keep.copy(amount = sum, amountBase = r2(sum * keep.rate), receiptId = null, updatedAt = now))
                ops.filter { it.id != keep.id }.forEach { dao.upsertOperation(it.copy(deleted = true, updatedAt = now)) }
            } else ops.forEach { dao.upsertOperation(it.copy(deleted = true, updatedAt = now)) }
            dao.upsertReceipt(r.copy(deleted = true, updatedAt = now))
        }
    }
}
