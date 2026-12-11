package com.kurmashev.moneta.push

/*
 * Как отличить финансовое уведомление от обычного.
 *
 * 1. Обязательно должна быть СУММА (число рядом с валютой: Tk, ৳, BDT, ₽, руб, $ ...).
 *    Нет суммы — точно не финансовое, уведомление выбрасывается.
 * 2. Дальше набираются баллы «за» и «против»:
 *      +3  слово операции: списано / debited / paid / зачислено / received ...
 *      +2  источник — банк или платёжное приложение (bKash, Nagad, *bank*, *pay* ...)
 *      +1  источник — SMS
 *      +2  есть баланс / остаток
 *      +2  есть номер карты или счёта (*1234, A/C, карта)
 *      +1  валюта указана явно
 *      +3  приложение ты сам отметил как финансовое
 *      −4  реклама (скидка, offer, cashback, up to ...)
 *      −3  напоминание об оплате (due, к оплате, задолженность)
 *      −5  одноразовый код (OTP, код подтверждения)
 *      −4  мессенджер (WhatsApp, Telegram ...) — там люди просто пишут про деньги
 * 3. Итог:
 *      ≥ 5 и понятно расход это или доход → сразу в «Операции»
 *      1…4                                → во вкладку «Проверить» (решаешь ты)
 *      ≤ 0                                → выбрасывается
 */

enum class TxType { EXPENSE, INCOME, UNKNOWN }

/** Особый вид операции: снятие наличных, возврат, кешбэк, комиссия (обычная покупка/доход — PLAIN) */
enum class TxKind { PLAIN, WITHDRAWAL, REFUND, CASHBACK, FEE }

data class BankPurchase(val amount: Double, val currency: String, val debit: Double, val accountCurrency: String) {
    val bankRate get() = debit / amount

    fun description(): String = String.format(java.util.Locale.ROOT,
        "Покупка в валюте: %.2f %s; курс банка: %.4f %s/%s", amount, currency, bankRate, accountCurrency, currency)
}

data class Parsed(
    val amount: Double,
    val currency: String,
    val type: TxType,
    val balance: Double?,
    val merchant: String,
    val score: Int,
    val kind: TxKind = TxKind.PLAIN,
    /** Отдельно указанная комиссия («комиссия 150 ₸») — не входит в amount */
    val fee: Double = 0.0,
    /** Похоже на перевод (между счетами или другому человеку) */
    val transfer: Boolean = false,
    val bankPurchase: BankPurchase? = null
) {
    /** Уверенно финансовое — сразу в операции, иначе — на проверку */
    val confident: Boolean
        get() = score >= Classifier.CONFIRM_SCORE && type != TxType.UNKNOWN
}

object Classifier {

    const val CONFIRM_SCORE = 5

    // Число: 1,250.50 · 1 250,50 · 12.450,50 · 500 · 12.5 (неразрывные пробелы заменяются обычными заранее)
    private const val NUM = "(\\d{1,3}(?:[ ,.]\\d{3})+(?:[.,]\\d{1,2})?|\\d+(?:[.,]\\d{1,2})?)"

    // Валюта
    private const val CUR =
        "(рубл[а-я]*|руб\\.?|rub|₽|р\\.?|taka|tk\\.?|bdt|৳|usdt|usd|\\\$|eur|€|kzt|₸|тг|inr|₹|rs\\.?|vnd|₫|thb|฿|бат[а-я]*|cny|¥|gbp|£|₺)"

    private val CUR_NUM = Regex("(?<!\\p{L})$CUR\\s?:?\\s?$NUM")
    private val NUM_CUR = Regex("$NUM\\s?$CUR(?!\\p{L})")
    private val AMOUNT_WORD = Regex("(amount|amt|сумма|сумму)[^\\d]{0,10}$NUM")
    private val BALANCE =
        Regex("(avl\\.? ?bal|available balance|balance|bal\\.|bal:|баланс|остаток|доступно)[^\\d]{0,20}$NUM")

    // Подписи перед суммой (смотрим ~45 символов перед ней)
    private val TOTAL_LABEL = Regex(
        "(?<![a-z-])(grand total|order total|total amount|total payable|amount payable|amount paid|" +
            "total|итого|всего|к оплате|сумма заказа)(\\s*\\([^)]*\\))?\\s*:?\\s*$"
    )
    private val SUBTOTAL_LABEL = Regex("(subtotal|sub total|sub-total|подытог)\\s*:?\\s*$")
    private val FEE_LABEL = Regex(
        "(shipping fee|shipping|delivery fee|delivery charge|delivery|service fee|platform fee|vat|tax|" +
            "доставка|комиссия|сбор)\\s*:?\\s*$"
    )
    private val ORDER = Regex("\\b(order|ordered|subtotal|shipping fee|cash on delivery|checkout)\\b")

    private val MASK = Regex(
        "(\\*+\\d{2,4}|x{2,}\\d{2,4}|\\ba/c\\b|\\bacct\\b|\\baccount\\b|\\bcard\\b|сч[её]т|карт[аеыуо])"
    )

    // Слова операций
    private val EN_EXPENSE = Regex(
        "\\b(debited|debit of|spent|purchased?|paid|payment|withdrawn|withdrawal|cash ?out|sent|" +
            "send money|transferred to|transfer to|bill pay(ment)?)\\b"
    )
    private val EN_INCOME = Regex(
        "\\b(credited|credit of|received|deposited|deposit of|cash ?in|refund(ed)?|salary|" +
            "added to your|you have got)\\b"
    )
    private val RU_EXPENSE = listOf(
        "списан", "списание", "оплата", "оплачен", "покупка", "покупк", "снятие", "снят",
        "платёж", "платеж", "перевод на", "перевод клиенту", "отправлен"
    )
    private val RU_INCOME = listOf(
        "зачислен", "зачисление", "поступлен", "поступил", "пополнен", "получен", "перевод от",
        "вам перевод", "входящий перевод", "возврат", "зарплат", "начислен", "кешбэк", "кэшбэк"
    )

    // Против
    private val EN_PROMO = Regex(
        "(\\b(offer|discount|cashback|win|chance|bonus|promo|coupon|sale|free|up to|off|loan|" +
            "apply now|limited time|subscribe)\\b|%)"
    )
    private val RU_PROMO = listOf(
        "скидк", "акци", "выгод", "предлож", "кешбэк", "кэшбэк", "бонус", "розыгрыш",
        "выиграй", "бесплат", "кредит до", "одобрен", "промокод"
    )
    // Виды операций
    private val WITHDRAWAL = Regex("(снятие налич|снятие с карт|снятие денег|выдача налич|банкомат|\\batm\\b|cash withdrawal|withdrawn at|withdrawal at)")
    private val REFUND = Regex("(возврат|refund|отмена покупки|отмена операции|reversal)")
    private val CASHBACK = Regex("(к[еэ]шб[еэ]к|cashback|cash back)")
    private val CASHBACK_IN = Regex("(начислен|зачислен|поступил|получен|credited|received|earned)")
    private val FEE = Regex("(списан[а-я]* комисси|комиссия за|^комиссия|commission charged|fee charged|service charge|charged a fee)")
    private val EN_DUE = Regex("\\b(due|reminder|please pay|pay now|overdue|bill is ready|outstanding)\\b")
    private val RU_DUE = listOf("к оплате", "оплатите", "напомина", "задолжен", "просроч")

    private val CODE_WORDS = Regex(
        "(код|\\bcode\\b|\\botp\\b|парол|password|passcode|\\bpin\\b|verif|подтвер|одноразов|\\b2fa\\b)"
    )
    // 4–8 цифр отдельным числом (не часть суммы 1,250.00 и не телефон)
    private val CODE_DIGITS = Regex("(?<!\\d)(?<!\\d[.,])\\d{4,8}(?!\\d)(?![.,]\\d)")

    // Источники
    private val BANK_PKG = listOf(
        "bank", "bkash", "nagad", "dbbl", "rocket", "upay", "wallet", "paypal", "payoneer",
        "sber", "tinkoff", "tbank", "alfa", "vtb", "kaspi", "halyk", "finance", "money"
    )
    private val MESSENGERS = listOf(
        "whatsapp", "telegram", "viber", "orca", "instagram", "imo", "discord", "vkontakte",
        "com.vk", "skype", "snapchat", "wechat", "thoughtcrime", "messenger", "facebook"
    )

    fun isMessenger(pkg: String) = MESSENGERS.any { pkg.lowercase().contains(it) }

    fun isSms(pkg: String): Boolean {
        val p = pkg.lowercase()
        return !isMessenger(p) && (p.contains("mms") || p.contains("messaging") || p.contains("sms"))
    }

    fun isBank(pkg: String, app: String): Boolean {
        val tokens = pkg.lowercase().split('.', '_')
        val byPkg = tokens.any { t ->
            BANK_PKG.any { t.contains(it) } || t.startsWith("pay") || t.endsWith("pay")
        }
        val a = app.lowercase()
        return byPkg || a.contains("bank") || a.contains("банк")
    }

    /**
     * @param trust  1 — ты отметил приложение как финансовое, −1 — игнорировать, 0 — нет решения
     * @return null — не финансовое
     */
    /** Неразрывные и узкие пробелы (банки ставят их между разрядами) → обычный пробел */
    fun spaces(s: String) = s.replace('\u00A0', ' ').replace('\u202F', ' ').replace('\u2009', ' ').replace('\u2007', ' ')

    private val TRANSFER_OUT = Regex("(перевод|transfer)")
    private val TRANSFER = Regex("(перевод|переведен|transfer|пополнение (?:сч[её]та|депозита|карты)|между (?:своими )?сч[её]тами|→|->)")

    // Bare parenthesized amounts have settlement meaning only in the known Kaspi purchase layout.
    private val purchaseLine = Regex(
        "(?:покупка|purchase)\\h*:\\h*$NUM\\h*$CUR\\h*\\(\\h*(?:(списано|debited)\\h*:\\h*)?$NUM\\h*$CUR\\h*\\)\\h*$",
        setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE)
    )

    fun classify(pkg: String, app: String, title: String, text: String, trust: Int = 0): Parsed? {
        if (trust < 0) return null
        val orig = spaces("$title\n$text")
        val t = orig.lowercase()

        if (CODE_WORDS.containsMatchIn(t) && CODE_DIGITS.containsMatchIn(t)) return null

        // ---- Сумма ----
        val bal = BALANCE.find(t)
        val balance = bal?.groupValues?.last()?.let { parseNum(it) }
        val balRange = bal?.range

        data class Hit(val start: Int, val numRange: IntRange, val num: String, val cur: String)

        val hits = ArrayList<Hit>()
        CUR_NUM.findAll(t).forEach { m ->
            hits.add(Hit(m.range.first, m.groups[2]!!.range, m.groupValues[2], m.groupValues[1]))
        }
        NUM_CUR.findAll(t).forEach { m ->
            hits.add(Hit(m.range.first, m.groups[1]!!.range, m.groupValues[1], m.groupValues[2]))
        }
        hits.sortBy { it.start }
        val inBalance = { r: IntRange -> balRange != null && r.first >= balRange.first && r.last <= balRange.last }
        val label = { h: Hit -> t.substring(maxOf(0, h.start - 45), h.start) }
        // комиссия отдельной суммой («комиссия 150 ₸») — не путать с суммой покупки
        val feeLabel = Regex("(комисси[яи]|fee|charge)\\s*:?\\s*$")
        val feeHits = hits.filter { !inBalance(it.numRange) && feeLabel.containsMatchIn(t.substring(maxOf(0, it.start - 15), it.start)) }
        val clean = hits.filter { !inBalance(it.numRange) }

        // В чеке/заказе несколько сумм (товары, доставка, итог) — берём ИТОГ.
        // 1) есть «Total / Итого / К оплате» → берём его
        // 2) нет итога (текст уведомления обрезан), но есть «Subtotal» → подытог + доставка/сборы
        // 3) иначе — первая сумма
        val total = clean.lastOrNull {
            val l = label(it)
            TOTAL_LABEL.containsMatchIn(l) && !SUBTOTAL_LABEL.containsMatchIn(l)
        }
        val subtotal = if (total == null) clean.firstOrNull { SUBTOTAL_LABEL.containsMatchIn(label(it)) } else null
        // без итога — первая сумма, но не «комиссия 150 ₸» (её учтём отдельно)
        val hit = total ?: subtotal ?: clean.firstOrNull { it !in feeHits } ?: clean.firstOrNull()
        var estimated = false

        var amount: Double
        val currency: String
        if (hit != null) {
            amount = parseNum(hit.num) ?: return null
            currency = normCurrency(hit.cur)
            if (subtotal != null) {
                val fees = clean.filter { it.start > subtotal.start && FEE_LABEL.containsMatchIn(label(it)) }
                amount += fees.sumOf { parseNum(it.num) ?: 0.0 }
                estimated = true // итог посчитан, а не взят из текста — пусть пользователь проверит
            }
        } else {
            val aw = AMOUNT_WORD.find(t) ?: return null   // суммы нет — не финансовое
            amount = parseNum(aw.groupValues.last()) ?: return null
            currency = ""
        }
        if (amount <= 0.0) return null

        // ---- Тип операции: какое слово встретилось раньше ----
        val expAt = firstIndex(t, EN_EXPENSE, RU_EXPENSE)
        val incAt = firstIndex(t, EN_INCOME, RU_INCOME)
        val isOrder = ORDER.containsMatchIn(t) || t.contains("заказ")
        val isRefund = t.contains("refund") || t.contains("возврат")
        val type = when {
            // Заказ в магазине — это расход, даже если пишут «we received your order»
            isOrder && !isRefund -> TxType.EXPENSE
            // «Перевод 70 000 ₸ клиенту» без слов «списано/поступил» — исходящий перевод
            expAt < 0 && incAt < 0 && TRANSFER_OUT.containsMatchIn(t) -> TxType.EXPENSE
            expAt < 0 && incAt < 0 -> TxType.UNKNOWN
            incAt < 0 -> TxType.EXPENSE
            expAt < 0 -> TxType.INCOME
            expAt <= incAt -> TxType.EXPENSE
            else -> TxType.INCOME
        }

        // ---- Баллы ----
        var score = 0
        if (type != TxType.UNKNOWN) score += 3
        when {
            isMessenger(pkg) -> score -= 4
            isBank(pkg, app) -> score += 2
            isSms(pkg) -> score += 1
        }
        if (balance != null) score += 2
        if (MASK.containsMatchIn(t)) score += 2
        if (currency.isNotEmpty()) score += 1
        // ---- Вид операции ----
        val kind = when {
            type == TxType.EXPENSE && WITHDRAWAL.containsMatchIn(t) -> TxKind.WITHDRAWAL
            type == TxType.INCOME && REFUND.containsMatchIn(t) -> TxKind.REFUND
            type != TxType.EXPENSE && CASHBACK.containsMatchIn(t) && CASHBACK_IN.containsMatchIn(t) -> TxKind.CASHBACK
            type == TxType.EXPENSE && FEE.containsMatchIn(t) -> TxKind.FEE
            else -> TxKind.PLAIN
        }
        val finalType = if (kind == TxKind.CASHBACK) TxType.INCOME else type
        // «кешбэк» в рекламе — минус, а «начислен кешбэк 1 250 ₸» — настоящий доход
        val promoText = if (kind == TxKind.CASHBACK) CASHBACK.replace(t, "") else t
        if (EN_PROMO.containsMatchIn(promoText) || RU_PROMO.any { promoText.contains(it) }) score -= 4
        if (EN_DUE.containsMatchIn(t) || RU_DUE.any { t.contains(it) }) score -= 3
        if (trust > 0) score += 3
        if (estimated) score -= 3 // посчитанный итог — всегда на проверку
        if (score <= 0) return null

        val fee = if (kind == TxKind.PLAIN && finalType == TxType.EXPENSE && total == null && subtotal == null && hit !in feeHits)
            feeHits.firstOrNull()?.let { parseNum(it.num) } ?: 0.0 else 0.0
        val transfer = kind == TxKind.PLAIN && TRANSFER.containsMatchIn(t)
        val pair = if (kind == TxKind.PLAIN && finalType == TxType.EXPENSE && !transfer)
            purchaseLine.find(orig) else null
        val fx = pair?.let { m ->
            val knownFormat = pkg == "kz.kaspi.mobile" || m.groupValues[3].isNotEmpty()
            val original = parseNum(m.groupValues[1])
            val debit = parseNum(m.groupValues[4])
            val originalCurrency = normCurrency(m.groupValues[2])
            val debitCurrency = normCurrency(m.groupValues[5])
            if (knownFormat && original == amount && originalCurrency == currency && debit != null && debit > 0 &&
                originalCurrency.isNotEmpty() && debitCurrency.isNotEmpty() && debitCurrency != originalCurrency)
                BankPurchase(amount, currency, debit, debitCurrency) else null
        }
        val debitCurrency = fx?.accountCurrency ?: currency
        val mixedFee = feeHits.any { normCurrency(it.cur) != debitCurrency }
        if (mixedFee) score = minOf(score, CONFIRM_SCORE - 1)
        val nextLine = if (fx != null && pair != null) orig.substring(pair.range.last + 1)
            .lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() } else null
        val seller = nextLine?.takeIf { it.length in 2..80 && it.first().isLetter() &&
            !BALANCE.containsMatchIn(it.lowercase()) && !feeLabel.containsMatchIn(it.lowercase()) &&
            !CASHBACK.containsMatchIn(it.lowercase()) && !NUM_CUR.containsMatchIn(it.lowercase()) }
            ?: merchant(orig, finalType, title, app)
        return Parsed(fx?.debit ?: amount, fx?.accountCurrency ?: currency, finalType, balance, seller,
            score, kind, if (mixedFee) 0.0 else fee, transfer, fx)
    }

    private fun firstIndex(t: String, en: Regex, ru: List<String>): Int {
        val idx = ArrayList<Int>()
        en.find(t)?.let { idx.add(it.range.first) }
        ru.forEach { w -> t.indexOf(w).let { if (it >= 0) idx.add(it) } }
        return idx.minOrNull() ?: -1
    }

    private val MERCHANT_OUT = Regex(
        "(?:\\bat\\b|\\bto\\b|merchant:?|в магазине|получатель:?|\\bв\\b)\\s+([\\p{L}\\p{N}][\\p{L}\\p{N} .&'_*-]{1,40})",
        RegexOption.IGNORE_CASE
    )
    private val MERCHANT_IN = Regex(
        "(?:\\bfrom\\b|\\bот\\b|отправитель:?)\\s+([\\p{L}\\p{N}][\\p{L}\\p{N} .&'_*-]{1,40})",
        RegexOption.IGNORE_CASE
    )
    private val SKIP_MERCHANT = listOf("your", "you", "a/c", "acc", "account", "card", "счет", "счёт", "карт")

    private fun merchant(orig: String, type: TxType, title: String, app: String): String {
        val re = if (type == TxType.INCOME) MERCHANT_IN else MERCHANT_OUT
        for (m in re.findAll(orig)) {
            var s = m.groupValues[1]
            for (stop in listOf(". ", ",", " on ", " ref", "  ", " is ", " Fee", " fee", " bal", " Bal")) {
                val i = s.indexOf(stop)
                if (i > 0) s = s.substring(0, i)
            }
            s = s.trim().trimEnd('.')
            if (s.length >= 2 && SKIP_MERCHANT.none { s.lowercase().startsWith(it) }) return s.take(30)
        }
        // «Покупка: 12 450 ₸ SUPERMARKET» — название сразу после суммы
        AFTER_AMOUNT.find(orig)?.let { m ->
            val s = m.groupValues[1].trim().trimEnd('.', ',')
            if (s.length >= 2 && SKIP_MERCHANT.none { s.lowercase().startsWith(it) } &&
                !Regex("^(доступно|остаток|баланс|available|bal|комисси)", RegexOption.IGNORE_CASE).containsMatchIn(s)) return s.take(30)
        }
        // Раньше здесь подставлялся заголовок уведомления — а это часто название счёта («Kaspi Gold»),
        // которое попадало в комментарий. Не знаем продавца — оставляем пусто.
        return ""
    }

    private val AFTER_AMOUNT = Regex(
        "\\d\\s?(?:₸|тг|kzt|₽|руб\\.?|rub|৳|tk|bdt|\\$|usd|€|eur|฿|thb|₫|vnd)\\.?\\s*[,;:—-]?\\s+([\\p{L}][\\p{L}\\p{N} .&'_*-]{1,40}?)(?=[.,;\\n]|$)",
        RegexOption.IGNORE_CASE
    )

    /**
     * «12 450,50» · «12.450,50» · «12,450.50» · «12450.50» → 12450.5; «1,250» и «1.250» → 1250
     * (у денег не бывает трёх знаков после запятой, значит это разряды).
     */
    fun parseNum(raw: String): Double? {
        var s = spaces(raw).replace(" ", "")
        val dot = s.lastIndexOf('.')
        val comma = s.lastIndexOf(',')
        s = when {
            dot >= 0 && comma >= 0 ->
                if (dot > comma) s.replace(",", "") else s.replace(".", "").replace(',', '.')
            comma >= 0 ->
                if (s.length - comma - 1 == 3 || s.count { it == ',' } > 1) s.replace(",", "") else s.replace(',', '.')
            dot >= 0 ->
                if (s.length - dot - 1 == 3 || s.count { it == '.' } > 1) s.replace(".", "") else s
            else -> s
        }
        return s.toDoubleOrNull()
    }

    fun normCurrency(c: String): String {
        val s = c.lowercase().trimEnd('.')
        return when {
            s.startsWith("рубл") || s == "руб" || s == "rub" || s == "₽" || s == "р" -> "RUB"
            s == "taka" || s == "tk" || s == "bdt" || s == "৳" -> "BDT"
            s == "usd" || s == "$" -> "USD"
            s == "eur" || s == "€" -> "EUR"
            s == "kzt" || s == "₸" || s == "тг" -> "KZT"
            s == "inr" || s == "₹" || s == "rs" -> "INR"
            s == "vnd" || s == "₫" -> "VND"
            s == "thb" || s == "฿" || s.startsWith("бат") -> "THB"
            s == "gbp" || s == "£" -> "GBP"
            s == "₺" -> "TRY"
            s == "usdt" -> "USDT"
            s == "¥" -> ""     // юань или иена — валюту берём по счёту
            else -> s.uppercase()
        }
    }

    fun symbol(cur: String) = when (cur) {
        "BDT" -> "৳"; "RUB" -> "₽"; "USD" -> "$"; "EUR" -> "€"; "KZT" -> "₸"; "INR" -> "₹"
        else -> cur
    }
}
