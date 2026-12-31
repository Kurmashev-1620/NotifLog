package com.kurmashev.moneta.push

import com.kurmashev.moneta.data.AccountEntity
import com.kurmashev.moneta.data.OpType

/** Куда направить разобранное уведомление: операция, перевод между своими счетами или проверка (без Android — для тестов) */
object PushRouting {

    fun opType(t: TxType): String? = when (t) {
        TxType.EXPENSE -> OpType.EXPENSE
        TxType.INCOME -> OpType.INCOME
        TxType.UNKNOWN -> null
    }

    /** Что делать с уведомлением — решается по тексту и списку счетов (чистая функция, проверяется тестами) */
    sealed class Decision {
        data class Op(val account: AccountEntity) : Decision()
        data class Transfer(val from: AccountEntity, val to: AccountEntity) : Decision()
        /** На проверку пользователю: причина + что удалось узнать */
        data class Review(val reason: String, val account: AccountEntity? = null, val to: AccountEntity? = null,
                          val pairable: Boolean = false) : Decision()
    }

    /** BANK-003: причина проверки для поступления без источника — по ней карточка предлагает выбрать назначение */
    const val REFUND_REASON = "Возврат: исходная покупка не найдена. Выберите категорию покупки, это не доход"
    const val TOPUP_REASON = "Пополнение без источника: это доход, перевод с вашего счёта, внесение наличных или возврат?"

    const val DECLINED_REASON = "Банк отказал в операции — деньги не списаны, расход не записан"
    const val PENDING_REASON = "Операция ещё не проведена или не прошла. Запишите, только если деньги действительно списаны"
    const val REPEAT_REASON = "Похоже на повтор уже записанной операции. Если это вторая такая же покупка — запишите её, если повтор — «Не финансовое»"
    fun noRateReason(cur: String, base: String) = "Нет курса $cur → $base: проверьте запись, курс спрошу при сохранении"
    fun mismatchReason(cur: String, account: AccountEntity) = "Валюта $cur не совпадает со счётом «${account.name}» (${account.currency})"

    /**
     * Сумма в валюте счёта для записи из «Входящих». Уведомление в валюте счёта — его сумма; в другой валюте — только
     * фактическое списание, которое ввёл владелец (charged). null — записывать нельзя: 23,20 $ не должны стать 23,20 ₸.
     */
    fun accountAmount(itemCurrency: String, accountCurrency: String, amount: Double?, charged: Double?): Double? =
        (if (itemCurrency.isEmpty() || itemCurrency == accountCurrency) amount else charged)?.takeIf { it.isFinite() && it > 0 }

    /**
     * Сколько списано в валюте счёта, если банк сам назвал вторую сумму: «23,20 $ (11 001,44 ₸)» и тенговый счёт → 11 001,44.
     * Подставляется в карточку «Входящих»; null — в тексте такой суммы нет, её вводит владелец. Рыночный курс не используется.
     */
    fun chargedHint(p: Parsed?, itemCurrency: String, accountCurrency: String?): Double? {
        if (p == null || accountCurrency == null || itemCurrency.isEmpty() || itemCurrency == accountCurrency) return null
        return p.resolve(accountCurrency).takeIf { it.origAmount != null && it.currency == accountCurrency }?.amount
    }

    /** Слова, по которым поступление — точно доход (зарплата, проценты, дивиденды…) */
    private val CLEAR_INCOME = Regex(
        "(зарплат|заработн|аванс|оклад|salary|payroll|стипенд|пенси|пособи|дивиденд|процент|вознагражд|преми|interest|dividend|кэшбэк|кешбэк|cashback)",
        RegexOption.IGNORE_CASE)

    /**
     * BANK-003: «Пополнение 31 500 ₸» без источника — не обязательно доход (может быть перевод со своего счёта,
     * внесение своих наличных, возврат покупки). Доход по умолчанию не записываем, а спрашиваем назначение.
     */
    fun ambiguousTopUp(text: String, p: Parsed, incomeKnown: Boolean): Boolean =
        p.type == TxType.INCOME && p.kind == TxKind.PLAIN && !p.transfer && !incomeKnown && !CLEAR_INCOME.containsMatchIn(text)

    /**
     * ZENI-003/004. Сначала ищем свои счета в самом тексте (название, псевдонимы, цифры карты),
     * и только если не нашли — берём счёт, закреплённый за приложением банка.
     * Перевод между двумя найденными своими счетами — перевод, а не расход и доход.
     * Перевод, где второй счёт не свой или не найден, — на решение пользователя.
     */
    fun decide(text: String, p: Parsed, accounts: List<AccountEntity>, ruleAccountId: String?, incomeKnown: Boolean = false): Decision {
        val found = AccountMatch.find(text, accounts).distinctBy { it.account.id }
        val ruleAcc = ruleAccountId?.let { id -> accounts.firstOrNull { it.id == id } }
        // отказ и непроведённый платёж — никогда не запись сама по себе
        if (p.declined || p.pending) return Decision.Review(if (p.declined) DECLINED_REASON else PENDING_REASON,
            if (found.size >= 2) found.first().account else found.singleOrNull()?.account ?: ruleAcc)
        if (found.size >= 2) {
            if (p.transfer) {
                val (from, to) = AccountMatch.direction(text, found[0], found[1])
                return if (from.account.currency == to.account.currency) Decision.Transfer(from.account, to.account)
                else Decision.Review("Перевод между вашими счетами в разных валютах — проверьте сумму зачисления", from.account, to.account)
            }
            return Decision.Review("В уведомлении несколько ваших счетов (${found.joinToString { it.account.name }}) — выберите нужный",
                found.first().account)
        }
        val account = found.singleOrNull()?.account ?: ruleAcc
        if (p.transfer) return Decision.Review(
            if (account == null) "Перевод: не удалось определить ваш счёт"
            else "Перевод: второй счёт не найден среди ваших — это расход, доход, перевод между своими или долг?",
            account, pairable = account != null)
        if (account == null) return Decision.Review("Новый источник уведомлений — выберите счёт (запомню)")
        if (!p.confident || PushRouting.opType(p.type) == null) return Decision.Review("Не уверен, что это операция — проверьте", account)
        // BANK-001: «23,20 $ (11 001,44 ₸)» — списание в валюте счёта уже указано банком, на проверку не отправляем
        val r = p.resolve(account.currency)
        val cur = r.currency.ifEmpty { account.currency }
        if (cur != account.currency) return Decision.Review(mismatchReason(cur, account), account)
        // Не считать любое пополнение доходом: без источника — на выбор назначения (сумма и счёт уже заполнены)
        if (ambiguousTopUp(text, p, incomeKnown)) return Decision.Review(TOPUP_REASON, account)
        return Decision.Op(account)
    }

    /**
     * Счёт, на который, скорее всего, пришло уведомление: единственный свой счёт в тексте или закреплённый за источником.
     * Нужен до решения, чтобы выбрать сумму в валюте счёта (BANK-001). Несколько своих счетов — null.
     */
    fun accountHint(text: String, accounts: List<AccountEntity>, ruleAccountId: String?): AccountEntity? {
        val found = AccountMatch.find(text, accounts).distinctBy { it.account.id }
        if (found.size >= 2) return null
        return found.singleOrNull()?.account ?: ruleAccountId?.let { id -> accounts.firstOrNull { it.id == id } }
    }

    /** Название продавца не должно быть названием своего счёта («Kaspi Gold» — счёт, а не магазин) */
    fun cleanMerchant(merchant: String, accounts: List<AccountEntity>): String =
        if (merchant.isNotBlank() && AccountMatch.find(merchant, accounts).isNotEmpty()) "" else merchant

}
