package com.kurmashev.moneta.data

import androidx.room.withTransaction
import com.kurmashev.moneta.MonetaApp

/**
 * BANK-003, часть 2: преобразование уже записанных операций.
 * Доход → Перевод, Расход → Перевод, Перевод → Доход, Перевод → Расход, Доход → Возврат.
 *
 * - Только по действию владельца, после предпросмотра изменений остатков и статистики ([Preview]).
 * - Атомарно: одна транзакция Room — старая запись помечается удалённой, новая добавляется, связи с уведомлениями
 *   переносятся на новую. Двойного зачисления или списания нет: старая запись больше не участвует в остатках.
 * - Прослеживаемость: у новой записи importKey = «conv:<ID старой>» (ID операции и перевода живут в разных таблицах).
 *   «Доход → Возврат» меняет ту же запись, ID и связи сохраняются.
 * - Операцию из чека не преобразуем (её связь с чеком перевод не хранит) — владелец увидит причину.
 * - Комиссия перевода (отдельная операция «fee:<ID>») не трогается — учитывается один раз.
 */
object OpConvert {
    const val PREFIX = "conv:"

    /** Что изменится: остатки по счетам (в валюте счёта) и доходы/расходы в основной валюте */
    data class Preview(
        val balances: List<Pair<String, Double>>,
        val incomeBase: Double,
        val expenseBase: Double,
        val blocked: String? = null
    )

    private fun r2(v: Double) = Math.round(v * 100) / 100.0

    /** Почему операцию нельзя преобразовать (null — можно) */
    fun blockReason(op: OperationEntity): String? = when {
        op.deleted -> "Операция удалена"
        op.receiptId != null -> "Операция из чека: её связь с чеком перевод не сохранит. Измените чек."
        op.importKey?.startsWith("fee:") == true -> "Это комиссия перевода — она учитывается отдельно"
        op.amount < 0 -> "Это возврат, а не доход или расход"
        else -> null
    }

    // ---------------- Доход / Расход → Перевод ----------------

    /**
     * Доход на счёт A → перевод «другой счёт → A»; расход со счёта A → перевод «A → другой счёт».
     * otherAmount — фактическая сумма на другой стороне в валюте другого счёта (ничего не выдумываем).
     */
    fun previewToTransfer(op: OperationEntity, other: AccountEntity, otherAmount: Double): Preview {
        val reason = blockReason(op) ?: when {
            op.type != OpType.INCOME && op.type != OpType.EXPENSE -> "Можно преобразовать только доход или расход"
            other.id == op.accountId -> "Выберите другой счёт"
            otherAmount <= 0 -> "Введите сумму на другом счёте"
            else -> null
        }
        return if (op.type == OpType.INCOME)
            Preview(listOf(op.accountId to 0.0, other.id to -r2(otherAmount)), -op.amountBase, 0.0, reason)
        else
            Preview(listOf(op.accountId to 0.0, other.id to r2(otherAmount)), 0.0, -op.amountBase, reason)
    }

    suspend fun toTransfer(dao: MonetaDao, op: OperationEntity, other: AccountEntity, otherAmount: Double): TransferEntity {
        previewToTransfer(op, other, otherAmount).blocked?.let { throw IllegalStateException(it) }
        val income = op.type == OpType.INCOME
        val tr = TransferEntity(
            fromAccountId = if (income) other.id else op.accountId,
            toAccountId = if (income) op.accountId else other.id,
            fromAmount = if (income) r2(otherAmount) else op.amount,
            toAmount = if (income) op.amount else r2(otherAmount),
            date = op.date,
            comment = op.comment.ifBlank { "Перевод между своими счетами" },
            importKey = PREFIX + op.id
        )
        MonetaApp.instance.db.withTransaction {
            val fresh = dao.operationById(op.id)
            check(fresh != null && !fresh.deleted) { "Операция уже изменена" }
            dao.upsertTransfer(tr)
            dao.deleteOperation(op.id)
            moveLinks(dao, op.id, tr.id, PushLinkEntity.TRANSFER)
            val old = dao.route(tr.fromAccountId, tr.toAccountId)
            dao.upsertRoute(TransferRouteEntity(tr.fromAccountId, tr.toAccountId, (old?.uses ?: 0) + 1, System.currentTimeMillis()))
        }
        return tr
    }

    // ---------------- Перевод → Доход / Расход ----------------

    /**
     * Перевод → Доход: деньги пришли на счёт получения как доход, списания с другого счёта не было.
     * Перевод → Расход: деньги ушли со счёта отправления как расход, на другой счёт они не пришли.
     */
    fun previewFromTransfer(tr: TransferEntity, toType: String, amountBase: Double): Preview {
        val reason = when {
            tr.deleted -> "Перевод удалён"
            toType != OpType.INCOME && toType != OpType.EXPENSE -> "Можно сделать только доходом или расходом"
            else -> null
        }
        return if (toType == OpType.INCOME)
            Preview(listOf(tr.toAccountId to 0.0, tr.fromAccountId to tr.fromAmount), amountBase, 0.0, reason)
        else
            Preview(listOf(tr.fromAccountId to 0.0, tr.toAccountId to -tr.toAmount), 0.0, amountBase, reason)
    }

    suspend fun fromTransfer(dao: MonetaDao, tr: TransferEntity, toType: String, category: CategoryEntity,
                             account: AccountEntity, rate: Double): OperationEntity {
        previewFromTransfer(tr, toType, 0.0).blocked?.let { throw IllegalStateException(it) }
        val income = toType == OpType.INCOME
        require(account.id == (if (income) tr.toAccountId else tr.fromAccountId)) { "Счёт не из этого перевода" }
        val amount = if (income) tr.toAmount else tr.fromAmount
        val op = OperationEntity(
            type = toType, amount = amount, currency = account.currency, amountBase = r2(amount * rate), rate = rate,
            accountId = account.id, categoryId = category.id, date = tr.date,
            comment = tr.comment.takeIf { it != "Перевод между своими счетами" }.orEmpty(),
            source = Source.MANUAL, importKey = PREFIX + tr.id
        )
        MonetaApp.instance.db.withTransaction {
            dao.deleteTransfer(tr.id)
            dao.upsertOperation(op)
            moveLinks(dao, tr.id, op.id, PushLinkEntity.OP)
        }
        return op
    }

    // ---------------- Доход → Возврат ----------------

    /** Доход → Возврат покупки: доходом не считается, уменьшает расход выбранной категории; остаток не меняется */
    fun previewRefund(op: OperationEntity): Preview =
        Preview(listOf(op.accountId to 0.0), -op.amountBase, -op.amountBase,
            blockReason(op) ?: if (op.type != OpType.INCOME) "Возвратом можно сделать только доход" else null)

    suspend fun toRefund(dao: MonetaDao, op: OperationEntity, expenseCategory: CategoryEntity): OperationEntity {
        previewRefund(op).blocked?.let { throw IllegalStateException(it) }
        require(expenseCategory.type == OpType.EXPENSE) { "Нужна категория расходов" }
        val n = op.copy(type = OpType.EXPENSE, amount = -op.amount, amountBase = -op.amountBase, categoryId = expenseCategory.id,
            tags = (op.tags.split(',').map { it.trim() }.filter { it.isNotEmpty() && it != "возврат" } + "возврат").joinToString(", "),
            updatedAt = System.currentTimeMillis())
        MonetaApp.instance.db.withTransaction {
            val fresh = dao.operationById(op.id)
            check(fresh != null && !fresh.deleted && fresh.type == OpType.INCOME) { "Операция уже изменена" }
            dao.upsertOperation(n)
        }
        return n
    }

    /** Связи «уведомление ↔ запись» переходят на новую запись (одна транзакция с самим преобразованием) */
    private suspend fun moveLinks(dao: MonetaDao, fromRef: String, toRef: String, kind: String) {
        val links = dao.linksOfRef(fromRef)
        if (links.isEmpty()) return
        dao.upsertLinks(links.map { PushLinkEntity(it.logId, toRef, kind) })
        dao.deleteLinksOfRef(fromRef)
    }

    /** Откуда запись: ID исходной операции или перевода, если её получили преобразованием */
    fun originOf(importKey: String?): String? = importKey?.takeIf { it.startsWith(PREFIX) }?.removePrefix(PREFIX)
}
