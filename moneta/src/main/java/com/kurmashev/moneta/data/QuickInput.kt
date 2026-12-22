package com.kurmashev.moneta.data

import java.util.Calendar

/**
 * UX-003, быстрый ввод. Только подсказки для формы: ничего не записывается без нажатия «Сохранить».
 * Источник — собственные операции владельца (без сети и без Gemini).
 */
object QuickInput {
    private const val DAY = 86_400_000L

    /** Повторяющаяся покупка: продавец/заметка + категория (+ счёт и сумма последнего раза) */
    data class Template(val comment: String, val categoryId: String, val accountId: String, val amount: Double,
                        val currency: String, val times: Int, val last: Long)

    private fun key(s: String) = s.trim().lowercase().replace(Regex("\\s+"), " ")

    /**
     * Шаблоны для формы: по одному на пару «заметка + категория» за 90 дней, сначала частые, затем недавние.
     * Удалённые, возвраты (отрицательные суммы) и операции без заметки не берутся.
     */
    fun templates(ops: List<OperationEntity>, type: String, now: Long = System.currentTimeMillis(), limit: Int = 6): List<Template> =
        ops.asSequence().filter { !it.deleted && it.type == type && it.amount > 0 && it.comment.isNotBlank() && it.date >= now - 90 * DAY && it.date <= now + DAY }
            .groupBy { key(it.comment) to it.categoryId }.values
            .map { g -> val l = g.maxBy { it.date }; Template(l.comment.trim(), l.categoryId, l.accountId, l.amount, l.currency, g.size, l.date) }
            .sortedWith(compareByDescending<Template> { it.times }.thenByDescending { it.last })
            .take(limit)

    /**
     * Подсказки по набранной заметке (продавцу): прежние записи с таким названием и их категории/подкатегории.
     * От 2 букв; совпадение — начало слова или вхождение. Сначала самые частые.
     */
    fun matches(ops: List<OperationEntity>, type: String, text: String, limit: Int = 3): List<Template> {
        val q = key(text)
        if (q.length < 2) return emptyList()
        return ops.asSequence().filter { !it.deleted && it.type == type && it.comment.isNotBlank() && key(it.comment).contains(q) }
            .groupBy { key(it.comment) to it.categoryId }.values
            .map { g -> val l = g.maxBy { it.date }; Template(l.comment.trim(), l.categoryId, l.accountId, l.amount, l.currency, g.size, l.date) }
            .sortedWith(compareByDescending<Template> { key(it.comment).startsWith(q) }.thenByDescending { it.times }.thenByDescending { it.last })
            .take(limit)
    }

    /** «Повторить»: чем заполнить форму новой операции. null в полях — владелец выбирает сам */
    data class Repeat(val type: String, val amount: Double?, val accountId: String?, val categoryId: String?, val comment: String,
                      val manualRate: Double?, val sameDay: Boolean, val tripId: String?)

    /** Повторить можно обычный расход или доход; возврат (отрицательная сумма) — это часть другой покупки */
    fun canRepeat(o: OperationEntity): Boolean = !o.deleted && o.amount > 0 && (o.type == OpType.EXPENSE || o.type == OpType.INCOME)

    /**
     * Копия для формы: сумма, счёт, категория и заметка — как в исходной; дата — сейчас.
     * Чек, уведомление банка, строка импорта и технические метки не переносятся: они принадлежат исходной операции.
     * Ручной курс и поездка — только в тот же день: на другой день у них своё значение (курс дня, даты поездки).
     * Счёт удалён или сменил валюту — сумму не подставляем, чтобы 64 ฿ не стали 64 ₸.
     */
    fun repeat(o: OperationEntity, accounts: List<AccountEntity>, cats: List<CategoryEntity>, now: Long = System.currentTimeMillis()): Repeat? {
        if (!canRepeat(o)) return null
        val acc = accounts.firstOrNull { it.id == o.accountId && !it.deleted && it.currency == o.currency }
        val same = startOfDay(o.date) == startOfDay(now)
        return Repeat(o.type, o.amount.takeIf { acc != null }, acc?.id,
            o.categoryId.takeIf { id -> cats.any { it.id == id && !it.deleted && it.type == o.type } }, o.comment,
            o.rate.takeIf { same && o.rateManual && acc != null }, same, o.tripId.takeIf { same })
    }
}

/**
 * UX-002: что показать после успешной записи. Считается по базе уже после сохранения (новая запись учтена),
 * в основной валюте. Бюджет — самый узкий подходящий: поездки, категории, затем общий месячный.
 */
object SaveSummary {
    data class Lines(
        val title: String, val amount: String, val category: String,
        val todayLabel: String?, val todayValue: String?,
        val budgetLabel: String?, val budgetValue: String?, val budgetOver: Boolean,
        val negative: Boolean,
        val xp: Int = 0              // «Мой прогресс»: опыт за новую запись (0 — не показывать)
    )

    fun build(
        op: OperationEntity, edited: Boolean, cats: List<CategoryEntity>, ops: List<OperationEntity>,
        budgets: List<BudgetEntity>, rates: List<RateEntity>, trips: List<TripEntity>, base: String,
        now: Calendar = Calendar.getInstance()
    ): Lines {
        val expense = op.type == OpType.EXPENSE
        val neg = expense && op.amount > 0
        val sign = if (op.amount < 0) "+" else if (expense) "−" else "+"
        val c = cats.firstOrNull { it.id == op.categoryId }
        val catLine = if (c == null) "Без категории" else c.parentId?.let { p -> cats.firstOrNull { it.id == p }?.let { "${it.name} · ${c.name}" } } ?: c.name
        val d0 = startOfDay(now.timeInMillis); val d1 = d0 + 86_400_000L
        val isToday = op.date >= d0 && op.date < d1
        val todaySum = ops.filter { !it.deleted && it.type == op.type && it.date >= d0 && it.date < d1 }.sumOf { it.amountBase }
        var bLabel: String? = null; var bValue: String? = null; var over = false
        if (expense) {
            val root = rootMap(cats)[op.categoryId] ?: op.categoryId
            val live = budgets.filter { !it.deleted }
            val b = op.tripId?.let { t -> live.firstOrNull { it.tripId == t && (it.categoryId == null || it.categoryId == root) } }
                ?: live.firstOrNull { it.tripId == null && it.categoryId == root }
                ?: live.firstOrNull { it.tripId == null && it.categoryId == null }
            if (b != null) {
                val left = b.amount - Budgets.spent(b, ops.filter { o -> !o.deleted }, cats, rates, base, now)
                val title = Budgets.title(b, cats, trips)
                over = left < 0
                bLabel = if (over) "Бюджет «$title» превышен на" else "Остаток бюджета «$title»"
                bValue = moneyRaw(kotlin.math.abs(left), b.currency)
            }
        }
        return Lines(if (edited) "Изменения сохранены" else "Операция записана",
            sign + moneyRaw(kotlin.math.abs(op.amount), op.currency), catLine,
            if (isToday) (if (expense) "Расходы сегодня" else "Доходы сегодня") else null,
            if (isToday) moneyRaw(todaySum, base) else null,
            bLabel, bValue, over, neg)
    }
}
