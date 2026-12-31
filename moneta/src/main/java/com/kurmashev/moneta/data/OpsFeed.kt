package com.kurmashev.moneta.data

import java.util.TimeZone

/** Поиск и фильтры ленты «Операции» */
data class OpsQuery(
    val text: String = "",            // уже без пробелов по краям и в нижнем регистре
    val type: String = "all",         // all | EXPENSE | INCOME | transfer
    val account: String? = null,
    val category: String? = null,
    val source: String? = null,
    val receipt: Boolean = false,
    val trip: String? = null          // "none" — без поездки, иначе ID поездки
) {
    val filtered get() = this != OpsQuery()
}

/**
 * Лента «Операции»: отбор, итоги и разбивка по дням одной функцией, чтобы считать в фоне (PERF-002).
 * Правила отбора и порядок строк — прежние; переводы идут в общей ленте, но в итоги не входят.
 */
object OpsFeed {
    /** Один день: строки (OperationEntity или TransferEntity) от новых к старым и итоги по операциям */
    class Day(val start: Long, val rows: List<Any>, val income: Double, val expense: Double)

    class Result(
        val query: OpsQuery, val ops: List<OperationEntity>, val transferCount: Int, val days: List<Day>,
        val income: Double, val expense: Double, internal val input: Input
    )

    /** На каких данных посчитано: списки сравниваются по ссылке — Room отдаёт новый список при каждом изменении */
    class Input(val ops: List<OperationEntity>, val transfers: List<TransferEntity>, val cats: List<CategoryEntity>,
                val accounts: List<AccountEntity>, val zone: String = TimeZone.getDefault().id) {
        fun same(o: Input) = ops === o.ops && transfers === o.transfers && cats === o.cats && accounts === o.accounts && zone == o.zone
    }

    /** Последняя лента — чтобы при возврате на вкладку список (и место прокрутки) был сразу */
    @Volatile private var last: Result? = null

    fun cached(q: OpsQuery, i: Input): Result? = last?.takeIf { isFor(it, q, i) }
    fun isFor(r: Result, q: OpsQuery, i: Input) = r.query == q && r.input.same(i)

    fun build(query: OpsQuery, i: Input): Result {
        val catMap = i.cats.associateBy { it.id }
        val accMap = i.accounts.associateBy { it.id }
        val root = rootMap(i.cats)
        val q = query.text
        val qFlat = q.replace(" ", "")
        val qNum = qFlat.replace(',', '.').toDoubleOrNull()
        val ops = i.ops.filter { o ->
            (query.type == "all" || query.type == o.type) &&
                (query.trip == null || (if (query.trip == "none") o.tripId == null else o.tripId == query.trip)) &&
                (query.account == null || o.accountId == query.account) &&
                (query.category == null || o.categoryId == query.category || root[o.categoryId] == query.category) &&
                (query.source == null || o.source == query.source) &&
                (!query.receipt || o.receiptId != null) &&
                (q.isEmpty() || o.comment.lowercase().contains(q) || o.tags.lowercase().contains(q) ||
                    (catMap[o.categoryId]?.name?.lowercase()?.contains(q) == true) ||
                    (catMap[root[o.categoryId]]?.name?.lowercase()?.contains(q) == true) ||
                    (accMap[o.accountId]?.name?.lowercase()?.contains(q) == true) ||
                    (qNum != null && (kotlin.math.abs(o.amount - qNum) < 0.01 || money(o.amount).replace(" ", "").startsWith(qFlat))))
        }
        val transfers = if ((query.type != "all" && query.type != "transfer") || query.category != null || query.source != null ||
            query.receipt || query.trip != null) emptyList()
        else i.transfers.filter { t ->
            (query.account == null || t.fromAccountId == query.account || t.toAccountId == query.account) &&
                (q.isEmpty() || t.comment.lowercase().contains(q) ||
                    (accMap[t.fromAccountId]?.name?.lowercase()?.contains(q) == true) ||
                    (accMap[t.toAccountId]?.name?.lowercase()?.contains(q) == true) ||
                    (qNum != null && kotlin.math.abs(t.fromAmount - qNum) < 0.01))
        }
        val days = (ops.map { startOfDay(it.date) to (it as Any) } + transfers.map { startOfDay(it.date) to (it as Any) })
            .groupBy({ it.first }, { it.second }).toSortedMap(compareByDescending { it })
            .map { (day, v) ->
                val rows = v.sortedByDescending { if (it is OperationEntity) it.date else (it as TransferEntity).date }
                val list = rows.filterIsInstance<OperationEntity>()
                Day(day, rows, sum(list, OpType.INCOME), sum(list, OpType.EXPENSE))
            }
        return Result(query, ops, transfers.size, days, sum(ops, OpType.INCOME), sum(ops, OpType.EXPENSE), i).also { last = it }
    }

    private fun sum(l: List<OperationEntity>, type: String) = l.filter { it.type == type }.sumOf { it.amountBase }
}
