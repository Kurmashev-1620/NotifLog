package com.kurmashev.moneta.push

import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.MonetaApp
import kotlinx.coroutines.flow.first

/*
 * Что делаем с финансовым уведомлением:
 *   1. Источник (приложение банка или SMS-отправитель) → счёт. Новый источник — во «Входящие», один раз спросить.
 *   2. Категория: сначала то, что пользователь уже выбирал для этого магазина; иначе — по ключевым словам.
 *   3. Уверенно + счёт известен → сразу операция. Иначе → «Входящие».
 */
object PushProcessor {

    private val SMS_APPS = listOf("mms", "messaging", "sms")

    fun sourceKey(pkg: String, title: String): String =
        if (SMS_APPS.any { pkg.lowercase().contains(it) } && !Classifier.isMessenger(pkg))
            "sms:" + title.trim().lowercase()
        else pkg

    fun sourceName(pkg: String, app: String, title: String): String =
        if (sourceKey(pkg, title).startsWith("sms:")) "SMS: ${title.trim()}" else app

    fun opType(t: TxType): String? = when (t) {
        TxType.EXPENSE -> OpType.EXPENSE
        TxType.INCOME -> OpType.INCOME
        TxType.UNKNOWN -> null
    }

    // ---------- Категория по ключевым словам → ключ иконки ----------

    private val EXPENSE_KEYS = listOf(
        "cart" to listOf("magnum", "small", "galmart", "анвар", "супермаркет", "market", "маркет", "продукт",
            "shwapno", "agora", "meena", "unimart", "пятерочка", "pyaterochka", "магнит", "magnit", "перекресток", "ашан", "auchan", "spar"),
        "restaurant" to listOf("кафе", "cafe", "coffee", "кофе", "ресторан", "restaurant", "kfc", "burger", "pizza", "пицц",
            "foodpanda", "wolt", "glovo", "chocofood", "starbucks", "doner", "донер"),
        "taxi" to listOf("yandex go", "яндекс го", "яндекс.такси", "taxi", "такси", "uber", "pathao", "indrive", "onay", "автобус", "metro", "метро"),
        "fuel" to listOf("азс", "бензин", "fuel", "petrol", "helios", "sinooil", "qazaq oil", "kazmunaigas", "газпромнефть", "лукойл"),
        "wifi" to listOf("beeline", "билайн", "kcell", "activ", "tele2", "altel", "kazakhtelecom", "казахтелеком",
            "grameenphone", "robi", "banglalink", "мтс", "мегафон", "интернет", "мобильн"),
        "health" to listOf("аптек", "pharm", "clinic", "клиник", "медцентр", "hospital", "dental", "стомат"),
        "package" to listOf("daraz", "wildberries", "ozon", "aliexpress", "temu", "kaspi магазин", "kaspi shop", "lamoda", "amazon"),
        "home" to listOf("коммунал", "жкх", "электроэнерг", "водоканал", "kazakhstan energy", "desco", "titas", "аренд"),
        "electronics" to listOf("technodom", "технодом", "sulpak", "сулпак", "mechta", "мечта", "dns", "мвидео", "electronics"),
        "clothes" to listOf("zara", "lc waikiki", "h&m", "одежд", "обув", "adidas", "nike"),
        "game" to listOf("steam", "playstation", "кинотеатр", "cinema", "kinopark", "netflix", "spotify", "youtube premium")
    )

    private val INCOME_KEYS = listOf(
        "salary" to listOf("зарплат", "заработн", "salary", "аванс", "payroll"),
        "refund" to listOf("возврат", "refund", "кешбэк", "кэшбэк", "cashback"),
        "bank" to listOf("процент", "вознагражд", "interest", "депозит")
    )

    /** Ключ иконки категории по тексту уведомления (или null — не угадали) */
    fun guessKey(text: String, type: String): String? {
        val t = text.lowercase()
        val list = if (type == OpType.INCOME) INCOME_KEYS else EXPENSE_KEYS
        return list.firstOrNull { (_, words) -> words.any { t.contains(it) } }?.first
    }

    /** Подбор категории из категорий пользователя */
    fun pickCategory(cats: List<CategoryEntity>, type: String, key: String?): CategoryEntity? {
        val own = cats.filter { it.type == type && it.parentId == null }
        if (key != null) own.firstOrNull { it.icon == key }?.let { return it }
        return own.firstOrNull { it.name.equals("Другое", true) } ?: own.firstOrNull()
    }

    fun merchantKey(m: String) = m.substringBefore("\nПокупка в валюте: ").trim().lowercase()

    private fun purchaseComment(merchant: String, purchase: BankPurchase?) =
        if (purchase == null) merchant else listOf(merchant, purchase.description()).filter { it.isNotBlank() }.joinToString("\n")

    private val rrn = Regex("""(?i)\bRRN\s*[:#]?\s*(\d{12})\b""")

    private fun bankReference(text: String) = rrn.findAll(text).map { it.groupValues[1] }.distinct().singleOrNull()

    private fun r2(v: Double) = Math.round(v * 100) / 100.0

    /**
     * Главная функция: вызывается службой уведомлений.
     * @return true, если что-то записано (операция, перевод или «Входящие»)
     */
    suspend fun handle(dao: MonetaDao, base: String, pkg: String, app: String, title: String, text: String, time: Long): Boolean {
        val src = sourceKey(pkg, title)
        val rule = dao.sourceRule(src)
        if (rule?.trust == -1) return false

        val p0 = Classifier.classify(pkg, app, title, text, if (rule?.trust == 1) 1 else 0) ?: return false
        val type = opType(p0.type)
        val accounts = dao.accountsOnce()
        val p = p0.copy(merchant = PushRouting.cleanMerchant(p0.merchant, accounts))
        val full = Classifier.spaces("$title\n$text")
        val d = PushRouting.decide(full, p, accounts, rule?.accountId)
        // Travel Engine 2.0: поездка — по её датам и режиму привязки (уверенное предложение), а не «всё в активную поездку»
        suspend fun tripFor(acc: AccountEntity?, cat: String?): String? =
            TripRules.suggest(time, acc, cat, false, dao.tripsOnce(), dao.operationsOnce())?.takeIf { it.confident }?.trip?.id
        val name = sourceName(pkg, app, title)

        if (dao.hasPush(src, title, text, time)) return false

        // Вторая половина перевода между своими счетами: списание с одного и зачисление на другой пришли
        // отдельными уведомлениями — склеиваем в один перевод, а не расход + доход
        if (d is PushRouting.Decision.Review && d.pairable && type != null && d.account != null) {
            val cur = p.currency.ifEmpty { d.account.currency }
            val reference = bankReference(full)
            val other = if (reference == null || d.account.currency != cur) null else dao.pendingPush(time - 15 * 60_000L, time + 15 * 60_000L).singleOrNull {
                bankReference(it.title + "\n" + it.text) == reference &&
                    accounts.any { a -> a.id == it.accountId && a.currency == cur } &&
                    it.accountId != null && it.accountId != d.account.id && it.toAccountId == null &&
                    kotlin.math.abs(it.amount - p.amount) < 0.011 && it.currency == cur && it.type != null && it.type != type
            }
            if (other != null) {
                val fromId = if (type == OpType.EXPENSE) d.account.id else other.accountId!!
                val toId = if (type == OpType.EXPENSE) other.accountId!! else d.account.id
                val second = PushItemEntity(time = time, sourceKey = src, app = name, title = title, text = text,
                    amount = p.amount, currency = cur, type = type, merchant = p.merchant, score = p.score,
                    accountId = d.account.id, status = 1)
                return dao.confirmInboxTransfer(other.id, TransferEntity(fromAccountId = fromId, toAccountId = toId,
                    fromAmount = p.amount, toAmount = p.amount, date = minOf(time, other.time),
                    comment = "Перевод между своими счетами (по уведомлениям)"), second)

            }
        }

        // Одна и та же операция часто приходит дважды: пуш банка + SMS
        if (d !is PushRouting.Decision.Review && dao.similarPush(p.amount, p.currency, time - 180_000, time + 180_000) > 0) return false

        when (d) {
            is PushRouting.Decision.Review -> return inbox(dao, src, name, title, text, p, p.currency.ifEmpty { d.account?.currency ?: base },
                type, time, d.account?.id, d.to?.id, d.reason)
            is PushRouting.Decision.Transfer -> {
                if (dao.similarTransfers(d.from.id, d.to.id, p.amount, time - 15 * 60_000L, time + 15 * 60_000L) > 0) return false
                dao.upsertTransfer(TransferEntity(fromAccountId = d.from.id, toAccountId = d.to.id, fromAmount = p.amount,
                    toAmount = p.amount, date = time, comment = "Перевод между своими счетами"))
                return true
            }
            is PushRouting.Decision.Op -> {}
        }
        val account = (d as PushRouting.Decision.Op).account
        val cur = account.currency
        type!!
        if (dao.similarOpsAcc(p.amount, type, account.id, time - 180_000, time + 180_000) > 0) return false

        when (p.kind) {
            // Снятие наличных — не расход, а перевод с карты в «Наличные»
            TxKind.WITHDRAWAL -> {
                val cash = Special.cash(dao, cur)
                if (cash.id != account.id) {
                    dao.upsertTransfer(TransferEntity(fromAccountId = account.id, toAccountId = cash.id, fromAmount = p.amount,
                        toAmount = p.amount, date = time, comment = "Снятие наличных" + if (p.merchant.isNotBlank()) ": ${p.merchant}" else ""))
                    return true
                }
            }
            // Возврат — уменьшает расход в категории исходной покупки (отрицательный расход)
            TxKind.REFUND -> {
                val orig = dao.allOperations().first().firstOrNull {
                    it.type == OpType.EXPENSE && it.amount > 0 && it.currency == cur && it.accountId == account.id &&
                        time - it.date in 0..90L * 86_400_000L && (p.merchant.isBlank() || merchantKey(it.comment) == merchantKey(p.merchant)) &&
                        kotlin.math.abs(it.amount - p.amount) < 0.011
                }
                val cat = orig?.categoryId ?: (dao.merchantRule(merchantKey(p.merchant), OpType.EXPENSE)?.categoryId)
                if (cat != null) {
                    val rate = Rates.rate(dao, time, cur, base) ?: 1.0
                    dao.upsertOperation(OperationEntity(
                        type = OpType.EXPENSE, amount = -p.amount, currency = cur, amountBase = r2(-p.amount * rate), rate = rate,
                        accountId = account.id, categoryId = cat, date = time, comment = "Возврат: ${p.merchant.ifBlank { orig?.comment ?: "" }}".trimEnd(' ', ':'),
                        tags = "возврат", source = Source.PUSH, tripId = orig?.tripId ?: tripFor(account, cat)
                    ))
                    return true
                }
            }
            TxKind.CASHBACK, TxKind.FEE -> {
                val c = if (p.kind == TxKind.CASHBACK) Special.cashback(dao) else Special.fees(dao)
                val rate = Rates.rate(dao, time, cur, base) ?: 1.0
                dao.upsertOperation(OperationEntity(
                    type = c.type, amount = p.amount, currency = cur, amountBase = r2(p.amount * rate), rate = rate,
                    accountId = account.id, categoryId = c.id, date = time,
                    comment = (if (p.kind == TxKind.CASHBACK) "Кешбэк" else "Комиссия") + if (p.merchant.isNotBlank()) ": ${p.merchant}" else "",
                    source = Source.PUSH, tripId = if (p.kind == TxKind.CASHBACK) null else tripFor(account, c.id)
                ))
                return true
            }
            TxKind.PLAIN -> {}
        }

        // ZENI-012, обратный порядок: чек уже отсканирован и сохранён, а уведомление о той же оплате пришло позже —
        // покупка уже учтена, второй раз не списываем; операции чека помечаем как подтверждённые банком
        if (type == OpType.EXPENSE) {
            val sameReceipt = dao.receiptOps(time - 36 * 3_600_000L, time + 3_600_000L)
                .filter { it.accountId == account.id && it.currency == cur }
                .groupBy { it.receiptId }
                .entries.firstOrNull { (_, l) -> kotlin.math.abs(l.sumOf { it.amount } - p.amount) < 0.011 }
            if (sameReceipt != null) {
                val now = System.currentTimeMillis()
                sameReceipt.value.forEach { dao.upsertOperation(it.copy(source = Source.PUSH, updatedAt = now)) }
                return true
            }
        }

        val cats = dao.categoriesOnce()
        val cat = dao.merchantRule(merchantKey(p.merchant), type)?.let { r -> cats.firstOrNull { it.id == r.categoryId } }
            ?: pickCategory(cats, type, guessKey("$title $text ${p.merchant}", type))
            ?: return inbox(dao, src, name, title, text, p, cur, type, time, account.id, null, "Нет подходящей категории")
        val rate = Rates.rate(dao, time, cur, base) ?: 1.0
        dao.upsertOperation(TagsToSubs.place(dao,
            OperationEntity(
                type = type, amount = p.amount, currency = cur, amountBase = r2(p.amount * rate), rate = rate,
                accountId = account.id, categoryId = cat.id, date = time, comment = purchaseComment(p.merchant, p.bankPurchase),
                source = Source.PUSH, tripId = tripFor(account, cat.id)
            )
        ))
        // Комиссия отдельной строкой в том же уведомлении — отдельная операция (сумма покупки её не включает)
        if (p.fee > 0) {
            val f = Special.fees(dao)
            dao.upsertOperation(OperationEntity(
                type = f.type, amount = p.fee, currency = cur, amountBase = r2(p.fee * rate), rate = rate,
                accountId = account.id, categoryId = f.id, date = time + 1,
                comment = "Комиссия" + if (p.merchant.isNotBlank()) ": ${p.merchant}" else "", source = Source.PUSH, tripId = tripFor(account, f.id)
            ))
        }
        return true
    }

    private suspend fun inbox(
        dao: MonetaDao, src: String, name: String, title: String, text: String, p: Parsed, cur: String, type: String?, time: Long,
        accountId: String?, toAccountId: String?, reason: String
    ): Boolean {
        dao.upsertPush(
            PushItemEntity(
                time = time, sourceKey = src, app = name, title = title, text = text, amount = p.amount,
                currency = cur, type = type, merchant = p.merchant, score = p.score,
                accountId = accountId, toAccountId = toAccountId, reason = reason
            )
        )
        return true
    }

    /** Пользователь подтвердил уведомление во «Входящих» */
    suspend fun confirm(
        dao: MonetaDao, base: String, item: PushItemEntity, type: String, amount: Double,
        account: AccountEntity, category: CategoryEntity, rememberAccount: Boolean, tripId: String? = null
    ) {
        val fx = Classifier.classify(item.sourceKey, item.app, item.title, item.text)?.bankPurchase
            ?.takeIf { it.debit == amount && it.accountCurrency == account.currency }
        val cur = if (item.currency.isEmpty()) account.currency else item.currency
        val rate = Rates.rate(dao, item.time, cur, base) ?: 1.0
        if (!amount.isFinite() || amount <= 0 || account.currency != cur) return
        val op = OperationEntity(
                type = type, amount = amount, currency = cur, amountBase = r2(amount * rate), rate = rate,
                accountId = account.id, categoryId = category.id, date = item.time, comment = purchaseComment(item.merchant, fx),
                source = Source.PUSH, tripId = tripId
            )
        dao.confirmInboxOperation(item.id, op,
            if (rememberAccount) SourceRuleEntity(item.sourceKey, item.app, account.id, 1) else null,
            if (item.merchant.isNotBlank()) MerchantRuleEntity(merchantKey(item.merchant), type, category.id) else null)

    }

    /** Пользователь решил: это перевод между своими счетами */
    suspend fun confirmTransfer(dao: MonetaDao, item: PushItemEntity, from: AccountEntity, to: AccountEntity, fromAmount: Double, toAmount: Double) {
        if (from.id == to.id || !fromAmount.isFinite() || !toAmount.isFinite() || fromAmount <= 0 || toAmount <= 0) return
        dao.confirmInboxTransfer(item.id, TransferEntity(fromAccountId = from.id, toAccountId = to.id, fromAmount = fromAmount, toAmount = toAmount,
            date = item.time, comment = "Перевод между своими счетами"))
    }

    /** Не финансовое. ignoreSource — больше не читать этот источник */
    suspend fun dismiss(dao: MonetaDao, item: PushItemEntity, ignoreSource: Boolean) {
        dao.setPushStatus(item.id, 2)
        if (ignoreSource) dao.upsertSourceRule(SourceRuleEntity(item.sourceKey, item.app, null, -1))
    }
}
