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

    fun merchantKey(m: String) = m.trim().lowercase()

    /**
     * Главная функция: вызывается службой уведомлений.
     * @return true, если что-то записано (операция или «Входящие»)
     */
    suspend fun handle(dao: MonetaDao, base: String, pkg: String, app: String, title: String, text: String, time: Long): Boolean {
        val src = sourceKey(pkg, title)
        val rule = dao.sourceRule(src)
        if (rule?.trust == -1) return false

        val p = Classifier.classify(pkg, app, title, text, if (rule?.trust == 1) 1 else 0) ?: return false
        val type = opType(p.type)

        // Одна и та же операция часто приходит дважды: пуш банка + SMS
        if (dao.similarPush(p.amount, p.currency, time - 180_000, time + 180_000) > 0) return false
        if (type != null && dao.similarOps(p.amount, type, time - 180_000, time + 180_000) > 0) return false

        val accounts = dao.accountsOnce()
        val account = rule?.accountId?.let { id -> accounts.firstOrNull { it.id == id } }
        val cur = p.currency.ifEmpty { account?.currency ?: base }

        if (p.confident && type != null && account != null && cur == account.currency) {
            val trip = MonetaApp.instance.prefs.activeTripId.ifEmpty { null }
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
                            type = OpType.EXPENSE, amount = -p.amount, currency = cur, amountBase = -p.amount * rate, rate = rate,
                            accountId = account.id, categoryId = cat, date = time, comment = "Возврат: ${p.merchant.ifBlank { orig?.comment ?: "" }}".trimEnd(' ', ':'),
                            tags = "возврат", source = Source.PUSH, tripId = orig?.tripId ?: trip
                        ))
                        return true
                    }
                }
                TxKind.CASHBACK, TxKind.FEE -> {
                    val c = if (p.kind == TxKind.CASHBACK) Special.cashback(dao) else Special.fees(dao)
                    val rate = Rates.rate(dao, time, cur, base) ?: 1.0
                    dao.upsertOperation(OperationEntity(
                        type = c.type, amount = p.amount, currency = cur, amountBase = p.amount * rate, rate = rate,
                        accountId = account.id, categoryId = c.id, date = time,
                        comment = (if (p.kind == TxKind.CASHBACK) "Кешбэк" else "Комиссия") + if (p.merchant.isNotBlank()) ": ${p.merchant}" else "",
                        source = Source.PUSH, tripId = trip
                    ))
                    return true
                }
                TxKind.PLAIN -> {}
            }
            val cats = dao.categoriesOnce()
            val cat = dao.merchantRule(merchantKey(p.merchant), type)?.let { r -> cats.firstOrNull { it.id == r.categoryId } }
                ?: pickCategory(cats, type, guessKey("$title $text ${p.merchant}", type))
                ?: return inbox(dao, src, sourceName(pkg, app, title), title, text, p, cur, type, time)
            val rate = Rates.rate(dao, time, cur, base) ?: 1.0
            dao.upsertOperation(
                OperationEntity(
                    type = type, amount = p.amount, currency = cur, amountBase = p.amount * rate, rate = rate,
                    accountId = account.id, categoryId = cat.id, date = time, comment = p.merchant,
                    source = Source.PUSH, tripId = MonetaApp.instance.prefs.activeTripId.ifEmpty { null }
                )
            )
            return true
        }
        return inbox(dao, src, sourceName(pkg, app, title), title, text, p, cur, type, time)
    }

    private suspend fun inbox(
        dao: MonetaDao, src: String, name: String, title: String, text: String, p: Parsed, cur: String, type: String?, time: Long
    ): Boolean {
        dao.upsertPush(
            PushItemEntity(
                time = time, sourceKey = src, app = name, title = title, text = text, amount = p.amount,
                currency = cur, type = type, merchant = p.merchant, score = p.score
            )
        )
        return true
    }

    /** Пользователь подтвердил уведомление во «Входящих» */
    suspend fun confirm(
        dao: MonetaDao, base: String, item: PushItemEntity, type: String, amount: Double,
        account: AccountEntity, category: CategoryEntity, rememberAccount: Boolean
    ) {
        val cur = if (item.currency.isEmpty()) account.currency else item.currency
        val rate = Rates.rate(dao, item.time, cur, base) ?: 1.0
        dao.upsertOperation(
            OperationEntity(
                type = type, amount = amount, currency = cur, amountBase = amount * rate, rate = rate,
                accountId = account.id, categoryId = category.id, date = item.time, comment = item.merchant,
                source = Source.PUSH, tripId = MonetaApp.instance.prefs.activeTripId.ifEmpty { null }
            )
        )
        if (rememberAccount) dao.upsertSourceRule(SourceRuleEntity(item.sourceKey, item.app, account.id, 1))
        if (item.merchant.isNotBlank()) dao.upsertMerchantRule(MerchantRuleEntity(merchantKey(item.merchant), type, category.id))
        dao.setPushStatus(item.id, 1)
    }

    /** Не финансовое. ignoreSource — больше не читать этот источник */
    suspend fun dismiss(dao: MonetaDao, item: PushItemEntity, ignoreSource: Boolean) {
        dao.setPushStatus(item.id, 2)
        if (ignoreSource) dao.upsertSourceRule(SourceRuleEntity(item.sourceKey, item.app, null, -1))
    }
}
