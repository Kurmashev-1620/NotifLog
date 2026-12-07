package com.kurmashev.moneta.data

import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToLong

/*
 * Точная денежная арифметика — этап A (см. docs/ZENI-AUDIT.md, раздел «Переход на точную арифметику»).
 *
 * Суммы пока хранятся в Double. Переход делается поэтапно и обратимо:
 *   A. (сейчас) Единые правила округления до минимальной единицы валюты + проверка целостности.
 *      Все новые записи округляются через Money; проверка показывает, что в базе не так, НИЧЕГО не исправляя.
 *   B. Новые столбцы amountMinor/amountBaseMinor (Long) рядом со старыми, запись в оба, сверка.
 *   C. Чтение и расчёты — из Long; Double остаётся только для показа и Google Таблицы.
 *   D. Удаление старых столбцов — только после того, как C проработал без расхождений.
 */
object Money {
    /** Сколько знаков после запятой у валюты (ISO 4217); у криптовалюты — 8 */
    fun digits(currency: String): Int = when (currency.uppercase()) {
        "JPY", "KRW", "VND", "CLP", "ISK", "UGX", "XAF", "XOF", "IDR", "UZS" -> 0
        "BHD", "KWD", "OMR", "JOD", "TND" -> 3
        "USDT", "BTC", "ETH" -> 8
        else -> 2
    }

    fun factor(currency: String) = 10.0.pow(digits(currency))

    /** В минимальных единицах (тиыны, копейки, центы) */
    fun toMinor(v: Double, currency: String): Long = (v * factor(currency)).roundToLong()
    fun fromMinor(m: Long, currency: String): Double = m / factor(currency)

    /** Округлить до минимальной единицы валюты */
    fun round(v: Double, currency: String): Double = fromMinor(toMinor(v, currency), currency)

    /** Сумма в основной валюте: сумма × курс, округлённая до минимальной единицы основной валюты */
    fun base(amount: Double, rate: Double, base: String): Double = round(amount * rate, base)

    /** Есть ли у суммы «хвост» мельче минимальной единицы (признак накопленной ошибки Double) */
    fun hasDust(v: Double, currency: String): Boolean = abs(v * factor(currency) - (v * factor(currency)).roundToLong()) > 1e-6
}

/**
 * Проверка целостности данных. Только отчёт: что не так и где. Автоматически ничего не исправляет —
 * решения по историческим записям принимает владелец (требование ТЗ).
 */
object Integrity {

    enum class Level { OK, INFO, WARN, ERROR }

    data class Issue(val code: String, val level: Level, val title: String, val count: Int, val examples: List<String>, val hint: String = "")

    fun check(
        accounts: List<AccountEntity>,         // все, включая закрытые
        ops: List<OperationEntity>,            // не удалённые
        transfers: List<TransferEntity>,       // не удалённые
        categories: List<CategoryEntity>,
        receipts: List<ReceiptEntity>,         // не удалённые
        base: String
    ): List<Issue> {
        val acc = accounts.associateBy { it.id }
        val cat = categories.associateBy { it.id }
        val rec = receipts.associateBy { it.id }
        val out = ArrayList<Issue>()
        fun add(code: String, level: Level, title: String, list: List<String>, hint: String = "") {
            out += Issue(code, if (list.isEmpty()) Level.OK else level, title, list.size, list.take(5), hint)
        }
        fun d(ms: Long) = Rates.day(ms)

        // ---- Суммы ----
        add("OPS_DUST", Level.INFO, "Суммы с дробью мельче копейки",
            ops.filter { Money.hasDust(it.amount, it.currency) }.map { "${d(it.date)} ${it.amount} ${it.currency}" },
            "Накопленная ошибка дробных чисел. Будет устранена при переходе на точную арифметику (этап B).")
        add("OPS_BASE", Level.WARN, "Сумма в основной валюте ≠ сумма × курс",
            ops.filter { it.currency != base && abs(it.amountBase - it.amount * it.rate) > 0.011 }
                .map { "${d(it.date)} ${it.amount} ${it.currency} × ${it.rate} ≠ ${it.amountBase} $base" },
            "Курс или сумму меняли отдельно (например, в таблице). Баланс счёта от этого не зависит — только итоги в основной валюте.")

        // ---- Связи со счетами ----
        add("OPS_NO_ACC", Level.ERROR, "Операции со ссылкой на несуществующий счёт",
            ops.filter { acc[it.accountId] == null }.map { "${d(it.date)} ${it.amount} ${it.currency} · ${it.comment}" },
            "Такие операции не попадают ни в один баланс.")
        add("OPS_CLOSED_ACC", Level.INFO, "Операции закрытых счетов (история сохранена)",
            ops.filter { acc[it.accountId]?.deleted == true }.map { "${acc[it.accountId]?.name}: ${d(it.date)} ${it.amount} ${it.currency}" })
        add("TR_NO_ACC", Level.ERROR, "Переводы со ссылкой на несуществующий счёт",
            transfers.filter { acc[it.fromAccountId] == null || acc[it.toAccountId] == null }
                .map { "${d(it.date)} ${it.fromAmount} · ${acc[it.fromAccountId]?.name ?: "?"} → ${acc[it.toAccountId]?.name ?: "?"}" })
        add("TR_CLOSED_ACC", Level.INFO, "Переводы с участием закрытых счетов (история сохранена)",
            transfers.filter { acc[it.fromAccountId]?.deleted == true || acc[it.toAccountId]?.deleted == true }
                .map { "${d(it.date)} ${acc[it.fromAccountId]?.name} → ${acc[it.toAccountId]?.name} ${it.fromAmount}" })
        add("TR_SAME", Level.WARN, "Переводы со счёта на тот же счёт",
            transfers.filter { it.fromAccountId == it.toAccountId }.map { "${d(it.date)} ${acc[it.fromAccountId]?.name} ${it.fromAmount}" })

        // ---- Категории ----
        add("OPS_NO_CAT", Level.WARN, "Операции без существующей категории",
            ops.filter { cat[it.categoryId] == null || cat[it.categoryId]!!.deleted }.map { "${d(it.date)} ${it.amount} ${it.currency} · ${it.comment}" })

        // ---- Чеки ↔ операции ↔ позиции ----
        val byReceipt = ops.filter { it.receiptId != null }.groupBy { it.receiptId!! }
        add("OPS_NO_RECEIPT", Level.WARN, "Операции ссылаются на несуществующий чек",
            ops.filter { it.receiptId != null && rec[it.receiptId] == null }.map { "${d(it.date)} ${it.amount} ${it.currency} · ${it.comment}" })
        val confirmed = receipts.filter { it.status == ReceiptStatus.CONFIRMED }
        add("RECEIPT_NO_OPS", Level.WARN, "Сохранённые чеки без операций",
            confirmed.filter { byReceipt[it.id].isNullOrEmpty() }.map { "${d(it.date)} ${it.store} ${it.total} ${it.currency}" })
        add("RECEIPT_SUM", Level.WARN, "Сумма операций чека ≠ итог чека",
            confirmed.mapNotNull { r ->
                val l = byReceipt[r.id] ?: return@mapNotNull null
                // сравниваем только когда операции в той же валюте, что и чек (иначе был пересчёт по курсу)
                if (l.any { it.currency != r.currency }) return@mapNotNull null
                val s = l.sumOf { Money.toMinor(it.amount, r.currency) }
                // привязанный к уведомлению чек раскладывает сумму списания — она главнее итога на бумаге
                if (l.any { it.source == Source.PUSH }) return@mapNotNull null
                if (s != Money.toMinor(r.total, r.currency)) "${d(r.date)} ${r.store}: ${Money.fromMinor(s, r.currency)} ≠ ${r.total} ${r.currency}" else null
            })
        val opIds = ops.map { it.id }.toHashSet()
        add("ITEM_NO_OP", Level.WARN, "Позиции чека ссылаются на удалённую операцию",
            confirmed.flatMap { r ->
                com.kurmashev.moneta.receipt.ReceiptAi.itemsFromJson(r.itemsJson)
                    .filter { it.opId != null && it.opId !in opIds }.map { "${r.store}: ${it.name}" }
            })
        // ---- Возможные повторы чеков (продавец, день, валюта, итог, номер, время, состав, фото) ----
        val pairs = HashSet<String>()
        add("RECEIPT_DUP", Level.WARN, "Возможные повторы чеков",
            confirmed.flatMap { r ->
                com.kurmashev.moneta.receipt.ReceiptDup.check(r, confirmed).mapNotNull { m ->
                    val k = listOf(r.id, m.other.id).sorted().joinToString("|")
                    if (!pairs.add(k)) null
                    else "${d(r.date)} ${r.store} ↔ ${m.other.store}: ${r.total} ${r.currency} — " +
                        (if (m.level == com.kurmashev.moneta.receipt.ReceiptDup.Level.LIKELY) "вероятный повтор" else "возможный повтор")
                }
            },
            "Ничего не удаляется и не объединяется автоматически: откройте чек — там видно, что совпало, и можно отметить «разные покупки».")
        return out
    }
}
