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
        val linkOpId: String?,         // трата из уведомления, к которой привязать
        /** TRAVEL-001: путешествие каждой позиции (параллельно items). null — как раньше: всё в активное путешествие */
        val trips: List<String?>? = null,
        /** Курсы, которые ввёл владелец, когда своих нет: ключ «ИЗ>В» ([rateKey]), значение — сколько «В» за 1 «ИЗ» */
        val rates: Map<String, Double> = emptyMap()
    )

    fun rateKey(from: String, to: String) = "$from>$to"

    sealed class Outcome {
        data class Saved(val ops: Int, val linked: Boolean) : Outcome()
        object AlreadySaved : Outcome()
        data class Error(val message: String) : Outcome()
        /** Нет курса from → to: ничего не записано, нужно спросить курс и повторить с Draft.rates */
        data class NoRate(val from: String, val to: String) : Outcome()
    }

    private fun r2(v: Double) = Math.round(v * 100) / 100.0

    suspend fun confirm(d: Draft): Outcome {
        val app = MonetaApp.instance
        val dao = MonetaApp.dao
        val base = app.prefs.baseCurrency
        if (d.total <= 0) return Outcome.Error("Проверьте итог чека")
        // без выбора на экране (старые вызовы): уверенное предложение по датам и режиму поездки
        val active = if (d.trips != null) null else TripRules.suggest(d.date, d.account, null, false, dao.tripsOnce(), emptyList(), d.store)?.takeIf { it.confident }?.trip?.id
        val lines = ReceiptPlan.build(d.items, d.total, d.mode, d.store.trim(), d.trips ?: d.items.map { active })
        if (lines.isEmpty()) return Outcome.Error("Нет позиций")
        val link = d.linkOpId?.let { dao.operationById(it) }?.takeIf { !it.deleted && it.receiptId == null }
        // курсы — до транзакции (могут потребовать сеть)
        val cur = d.currency.trim().uppercase().ifEmpty { d.account.currency }
        suspend fun rate(from: String, to: String): Double? =
            if (from == to) 1.0 else d.rates[rateKey(from, to)]?.takeIf { it > 0 } ?: Rates.rate(dao, d.date, from, to)
        // без курса 1:1 не записываем (45 SGD — не 45 ₸); у привязанного чека сумма и курс — из списания банка
        val toAcc = if (link != null) 1.0 else rate(cur, d.account.currency) ?: return Outcome.NoRate(cur, d.account.currency)
        val accToBase = if (link != null) 1.0 else rate(d.account.currency, base) ?: return Outcome.NoRate(d.account.currency, base)
        val rateManual = rateKey(d.account.currency, base) in d.rates && d.account.currency != base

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
                        receiptId = r.id, comment = l.comment.ifBlank { link.comment }, tripId = if (d.trips != null) l.trip else link.tripId, updatedAt = now))
                    else dao.upsertOperation(TagsToSubs.place(dao, OperationEntity(id = opId,
                        type = OpType.EXPENSE, amount = amounts[i], currency = link.currency, amountBase = r2(amounts[i] * link.rate), rate = link.rate,
                        accountId = link.accountId, categoryId = cat.id, date = link.date, comment = l.comment,
                        source = Source.PUSH, receiptId = r.id, tripId = if (d.trips != null) l.trip else link.tripId)))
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
                    source = Source.RECEIPT, receiptId = r.id, tripId = l.trip, rateManual = rateManual)))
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

    // ---------------- RECEIPT-004: позиции сохранённого чека ----------------
    // Исходные данные документа — фото и ответ распознавания (resultJson) — не меняются никогда.
    // Меняются только записи в учёте и рабочий список позиций (itemsJson) со связями позиция → запись.

    /** ID новой записи: в чеке, привязанном к уведомлению, — «<id списания>-…», чтобы при удалении чека собраться в списание */
    private fun childId(ops: List<OperationEntity>): String = bankOp(ops)?.let { "${it.id}-${newId().take(8)}" } ?: newId()

    /**
     * План добавления позиции (для показа ДО подтверждения).
     * Обычный чек: новая запись — сумма записей чека растёт на sum.
     * Чек, привязанный к уведомлению банка: фактически списанная сумма известна и не меняется — сумма новой позиции
     * берётся из основной операции списания (как обратное к удалению доли). Если в ней не хватает — добавить нельзя (blocked):
     * тогда нужно сменить категорию у записи или разделить её.
     */
    data class AddPlan(val bank: OperationEntity?, val bankNewAmount: Double, val blocked: Boolean)
    fun addPlan(ops: List<OperationEntity>, sum: Double): AddPlan {
        val bank = bankOp(ops) ?: return AddPlan(null, 0.0, false)
        val rest = r2(bank.amount - sum)
        return AddPlan(bank, rest, rest < 0.01)
    }

    /** Добавить пропущенную позицию: новая запись в учёте (сумма — в валюте записей чека) и позиция со связью на неё */
    suspend fun addItem(receiptId: String, item: ReceiptItem, categoryId: String): OperationEntity? {
        val dao = MonetaApp.dao
        var made: OperationEntity? = null
        // у чека не осталось записей — курс брать не у чего; ищем до транзакции (может понадобиться сеть), 1:1 не пишем
        val r0 = dao.receipt(receiptId) ?: return null
        val ownRate = if (dao.opsOfReceipt(receiptId).isNotEmpty()) null
            else dao.allAccountsOnce().firstOrNull { it.id == r0.accountId }?.let { Rates.rate(dao, r0.date, it.currency, MonetaApp.instance.prefs.baseCurrency) }
        MonetaApp.instance.db.withTransaction {
            val r = dao.receipt(receiptId) ?: return@withTransaction
            val ops = dao.opsOfReceipt(receiptId)
            val plan = addPlan(ops, item.sum)
            if (plan.blocked) return@withTransaction
            val ref = plan.bank ?: ops.firstOrNull()
            val accountId = ref?.accountId ?: r.accountId
            val acc = dao.allAccountsOnce().firstOrNull { it.id == accountId } ?: return@withTransaction
            val cur = ref?.currency ?: acc.currency
            val rate = ref?.rate ?: ownRate ?: return@withTransaction
            val now = System.currentTimeMillis()
            val op = OperationEntity(id = childId(ops), type = OpType.EXPENSE, amount = r2(item.sum), currency = cur,
                amountBase = r2(item.sum * rate), rate = rate, accountId = acc.id, categoryId = categoryId,
                date = ref?.date ?: r.date, comment = item.name + if (item.qty > 1) " ×${fmtQty(item.qty)}" else "",
                source = ref?.source ?: Source.RECEIPT, receiptId = r.id, tripId = ref?.tripId, updatedAt = now)
            dao.upsertOperation(op)
            // списание банка уменьшается ровно на сумму новой доли — итог по счёту прежний
            plan.bank?.let { b -> dao.upsertOperation(b.copy(amount = plan.bankNewAmount, amountBase = r2(plan.bankNewAmount * b.rate), updatedAt = now)) }
            val items = ReceiptAi.itemsFromJson(r.itemsJson) + item.copy(opId = op.id)
            dao.upsertReceipt(r.copy(itemsJson = ReceiptAi.itemsToJson(items), updatedAt = now))
            made = op
        }
        return made
    }

    private fun fmtQty(q: Double) = if (q % 1.0 == 0.0) q.toLong().toString() else q.toString()

    /**
     * Объединить выбранные записи в одну: сумма — общая, категория и дата — первой (или списания банка, если оно выбрано),
     * комментарии — через «+». Позиции переходят к общей записи. Сумма по счёту не меняется.
     */
    suspend fun mergeOps(receiptId: String, ids: Set<String>): OperationEntity? {
        if (ids.size < 2) return null
        val dao = MonetaApp.dao
        var res: OperationEntity? = null
        MonetaApp.instance.db.withTransaction {
            val ops = dao.opsOfReceipt(receiptId)
            val sel = ops.filter { it.id in ids }
            if (sel.size < 2) return@withTransaction
            val bank = bankOp(ops)
            val target = sel.firstOrNull { it.id == bank?.id } ?: sel.first()
            val sum = r2(sel.sumOf { it.amount })
            val now = System.currentTimeMillis()
            val merged = target.copy(amount = sum, amountBase = r2(sum * target.rate),
                comment = sel.map { it.comment }.filter { it.isNotBlank() }.distinct().joinToString(" + ").take(200), updatedAt = now)
            dao.upsertOperation(merged)
            val gone = sel.filter { it.id != target.id }
            gone.forEach { dao.upsertOperation(it.copy(deleted = true, updatedAt = now)) }
            val r = dao.receipt(receiptId)
            if (r != null) {
                val goneIds = gone.map { it.id }.toSet()
                val items = ReceiptAi.itemsFromJson(r.itemsJson).map { if (it.opId in goneIds) it.copy(opId = target.id) else it }
                dao.upsertReceipt(r.copy(itemsJson = ReceiptAi.itemsToJson(items), updatedAt = now))
            }
            res = merged
        }
        return res
    }

    /** Разделить запись: часть суммы — в новую запись (той же категории, или указанной); сумма по счёту не меняется */
    suspend fun splitOp(receiptId: String, opId: String, part: Double, comment: String, categoryId: String? = null): OperationEntity? {
        val dao = MonetaApp.dao
        var made: OperationEntity? = null
        MonetaApp.instance.db.withTransaction {
            val ops = dao.opsOfReceipt(receiptId)
            val o = ops.firstOrNull { it.id == opId } ?: return@withTransaction
            val p = r2(part)
            if (p <= 0 || p >= o.amount) return@withTransaction
            val now = System.currentTimeMillis()
            val rest = r2(o.amount - p)
            dao.upsertOperation(o.copy(amount = rest, amountBase = r2(rest * o.rate), updatedAt = now))
            val n = o.copy(id = childId(ops), amount = p, amountBase = r2(p * o.rate), comment = comment.ifBlank { o.comment },
                categoryId = categoryId ?: o.categoryId, updatedAt = now)
            dao.upsertOperation(n)
            made = n
        }
        return made
    }

    /** Одна категория выбранным записям; связи с чеком и платежом не трогаются (receiptId, id операции, opId позиций) */
    /**
     * TRAVEL-009: принадлежность записей к путешествию. Меняется только tripId (и время изменения — для синхронизации):
     * сумма, счёт, курс, дата, категория, связь с чеком и уведомлением не трогаются — остатки и общий расход прежние.
     */
    suspend fun setTrip(ids: Collection<String>, tripId: String?): Int {
        val dao = MonetaApp.dao
        val now = System.currentTimeMillis()
        var n = 0
        MonetaApp.instance.db.withTransaction {
            ids.forEach { id -> dao.operationById(id)?.takeIf { !it.deleted && it.tripId != tripId }?.let {
                dao.upsertOperation(it.copy(tripId = tripId, updatedAt = now)); n++ } }
        }
        return n
    }

    /**
     * Исправление даты сохранённого чека (ошибка года при распознавании): дата чека и его записей сдвигается на одну и ту же
     * величину (время внутри дня сохраняется). Суммы, счета, категории и курсы не меняются. Только по нажатию владельца.
     */
    suspend fun moveDate(receiptId: String, newDate: Long): Int {
        val dao = MonetaApp.dao
        val now = System.currentTimeMillis()
        var n = 0
        MonetaApp.instance.db.withTransaction {
            val r = dao.receipt(receiptId) ?: return@withTransaction
            val shift = newDate - r.date
            dao.opsOfReceipt(receiptId).filter { !it.deleted }.forEach { o -> dao.upsertOperation(o.copy(date = o.date + shift, updatedAt = now)); n++ }
            dao.upsertReceipt(r.copy(date = newDate, updatedAt = now))
        }
        return n
    }

    suspend fun setCategory(ids: Collection<String>, categoryId: String) {
        val dao = MonetaApp.dao
        val now = System.currentTimeMillis()
        MonetaApp.instance.db.withTransaction {
            ids.forEach { id -> dao.operationById(id)?.let { dao.upsertOperation(it.copy(categoryId = categoryId, updatedAt = now)) } }
        }
    }
}
