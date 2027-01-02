package com.kurmashev.moneta.push

import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.MonetaApp
import androidx.room.withTransaction
import com.kurmashev.moneta.ui.feeKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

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
        if (key != null) own.firstOrNull { com.kurmashev.moneta.data.IconLook.roleOf(it.icon) == key }?.let { return it }
        return own.firstOrNull { it.name.equals("Другое", true) } ?: own.firstOrNull()
    }

    fun merchantKey(m: String) = m.trim().lowercase()

    private fun r2(v: Double) = Math.round(v * 100) / 100.0

    /** BANK-002: что произошло с уведомлением — для журнала. status = 0 — не финансовое, в журнал не пишется. */
    class Trace {
        var status = 0
        var reason = ""
        var parsed: Parsed? = null
        var type: String? = null
        var accountId: String? = null
        var toAccountId: String? = null
        var categoryId: String? = null
        var tripId: String? = null
        var inboxId: String? = null
        val rules = ArrayList<String>()
        val refs = ArrayList<PushLinkEntity>()
        fun op(o: OperationEntity) { refs += PushLinkEntity("", o.id, PushLinkEntity.OP); categoryId = categoryId ?: o.categoryId; tripId = tripId ?: o.tripId }
        fun transfer(t: TransferEntity) { refs += PushLinkEntity("", t.id, PushLinkEntity.TRANSFER) }
        fun done(st: Int, why: String = "") { status = st; if (why.isNotEmpty()) reason = why }
    }

    /**
     * Уведомления обрабатываются строго по одному: пуш банка и SMS о той же покупке приходят одновременно, и без очереди
     * оба успевали проверить «такой операции ещё нет» до записи — покупка списывалась дважды.
     */
    private val queue = Mutex()

    /**
     * Главная функция: вызывается службой уведомлений.
     * Финансовое уведомление попадает в журнал (BANK-002) с итогом обработки и связями с созданными записями.
     * @return true, если что-то записано (операция, перевод или «Входящие»)
     */
    suspend fun handle(dao: MonetaDao, base: () -> String, pkg: String, app: String, title: String, text: String, time: Long,
                       notifKey: String = ""): Boolean = queue.withLock {
        // основная валюта — в момент обработки, а не прихода: пока уведомление ждало, её могли сменить (STAB-CUR-001)
        handleOne(dao, base(), pkg, app, title, text, time, notifKey)
    }

    /** Пока идёт block, уведомления ждут в очереди и ничего не записывают (смена основной валюты) */
    suspend fun <T> paused(block: suspend () -> T): T = queue.withLock { block() }

    suspend fun handle(dao: MonetaDao, base: String, pkg: String, app: String, title: String, text: String, time: Long,
                       notifKey: String = ""): Boolean = queue.withLock {
        handleOne(dao, base, pkg, app, title, text, time, notifKey)
    }

    private suspend fun handleOne(dao: MonetaDao, base: String, pkg: String, app: String, title: String, text: String, time: Long,
                                  notifKey: String): Boolean {
        val t = Trace()
        val r = try { process(dao, base, pkg, app, title, text, time, t, notifKey) } catch (e: Exception) {
            // ошибку пишем в журнал только для уже признанного финансовым уведомления
            if (t.parsed != null) t.done(PushStatus.ERROR, "Ошибка обработки: ${e.javaClass.simpleName}")
            try { journal(dao, t, pkg, app, title, text, time, notifKey) } catch (_: Exception) {}
            throw e
        }
        try { journal(dao, t, pkg, app, title, text, time, notifKey) } catch (_: Exception) {}
        return r
    }

    /** Запись в журнал; ничего не пишет для нефинансового (одноразовые коды, реклама и т. п. сюда не доходят) */
    private suspend fun journal(dao: MonetaDao, t: Trace, pkg: String, app: String, title: String, text: String, time: Long, notifKey: String) {
        val p = t.parsed ?: return
        if (t.status == 0) return
        // Android присылает обновление того же уведомления повторно — второй строки в журнале не нужно
        if (notifKey.isNotEmpty() && dao.logByKey(notifKey, text) != null) return
        val log = PushLogEntity(
            notifKey = notifKey, pkg = pkg, app = sourceName(pkg, app, title), sourceKey = sourceKey(pkg, title), title = title, text = text,
            postedAt = time, status = t.status, reason = t.reason, type = t.type, kind = p.kind.name,
            amount = p.amount, currency = p.currency, origAmount = p.origAmount, origCurrency = p.origCurrency, rate = p.bankRate,
            fee = p.fee.takeIf { it > 0 }, balance = p.balance, merchant = p.merchant,
            accountId = t.accountId, toAccountId = t.toAccountId, categoryId = t.categoryId, tripId = t.tripId,
            rules = t.rules.distinct().joinToString("; "), inboxId = t.inboxId
        )
        dao.upsertLog(log)
        if (t.refs.isNotEmpty()) dao.upsertLinks(t.refs.map { it.copy(logId = log.id) })
    }

    /** Связать уже существующую запись журнала (по записи во «Входящих») с итогом */
    private suspend fun journalUpdate(dao: MonetaDao, inboxId: String, status: Int, refs: List<PushLinkEntity> = emptyList(),
                                      accountId: String? = null, categoryId: String? = null, rule: String = "") {
        val l = dao.logByInbox(inboxId) ?: return
        dao.upsertLog(l.copy(status = status, accountId = accountId ?: l.accountId, categoryId = categoryId ?: l.categoryId,
            rules = listOf(l.rules, rule).filter { it.isNotBlank() }.joinToString("; "), updatedAt = System.currentTimeMillis()))
        if (refs.isNotEmpty()) dao.upsertLinks(refs.map { it.copy(logId = l.id) })
    }

    private enum class Repeat { NEW, SURE, MAYBE }

    /**
     * В учёте уже есть recorded записей с той же суммой на том же счёте за последние минуты. Это та же операция или вторая такая же?
     * Каждый канал присылает по одному уведомлению на операцию: пока уведомлений этого источника меньше, чем записей, —
     * это второй канал (SMS к пушу) или запись, сделанная вручную. Если все записи источник уже «назвал», операция новая:
     * другой остаток или другой продавец — точно (NEW), иначе решает владелец (MAYBE) — молча вторую покупку не теряем.
     */
    private suspend fun repeatOf(dao: MonetaDao, recorded: Int, src: String, title: String, text: String, time: Long, window: Long,
                                 notifKey: String, p: Parsed, match: (PushLogEntity) -> Boolean): Repeat {
        if (recorded == 0) return Repeat.NEW
        val prior = dao.logsOfSource(src, time - window, time + window).filter { l ->
            l.status != PushStatus.ERROR && l.amount?.let { kotlin.math.abs(it - p.amount) < 0.011 } == true && match(l) }
        // Android повторил то же уведомление, или текст совпал вместе с остатком — после второй покупки остаток был бы другим
        if (prior.any { it.title == title && it.text == text &&
                (it.postedAt == time || p.balance != null || (notifKey.isNotEmpty() && it.notifKey == notifKey)) }) return Repeat.SURE
        if (prior.size < recorded) return Repeat.SURE
        val other = prior.all { l ->
            if (l.balance != null && p.balance != null) kotlin.math.abs(l.balance - p.balance) >= 0.011
            else l.merchant.isNotBlank() && p.merchant.isNotBlank() && merchantKey(l.merchant) != merchantKey(p.merchant)
        }
        return if (other) Repeat.NEW else Repeat.MAYBE
    }

    private suspend fun process(dao: MonetaDao, base: String, pkg: String, app: String, title: String, text: String, time: Long, t: Trace,
                                notifKey: String): Boolean {
        val src = sourceKey(pkg, title)
        val rule = dao.sourceRule(src)
        if (rule?.trust == -1) return false

        val p0 = Classifier.classify(pkg, app, title, text, if (rule?.trust == 1) 1 else 0) ?: return false
        val type = opType(p0.type)
        val accounts = dao.accountsOnce()
        val full = Classifier.spaces("$title\n$text")
        // BANK-001: из двух сумм «23,20 $ (11 001,44 ₸)» списанием считается сумма в валюте счёта
        val p1 = p0.resolve(PushRouting.accountHint(full, accounts, rule?.accountId)?.currency)
        val p = p1.copy(merchant = PushRouting.cleanMerchant(p1.merchant, accounts))
        val fx = Fx.tag(p)
        val d = PushRouting.decide(full, p, accounts, rule?.accountId, incomeKnown(dao, type, p.merchant))
        t.parsed = p; t.type = type
        if (rule?.accountId != null) t.rules += "Источник → счёт"
        // Банк отказал: денег не списано. Остаётся только в журнале (оттуда можно отправить на проверку), расхода нет
        if (p.declined) {
            t.accountId = (d as? PushRouting.Decision.Review)?.account?.id
            t.done(PushStatus.REJECTED, PushRouting.DECLINED_REASON); return false
        }
        if (p.origAmount != null) t.rules += "Две суммы: списание в валюте счёта"
        // Travel Engine 2.0: поездка — по её датам и режиму привязки (уверенное предложение), а не «всё в активную поездку»
        suspend fun tripFor(acc: AccountEntity?, cat: String?): String? =
            TripRules.suggest(time, acc, cat, false, dao.tripsOnce(), dao.operationsOnce(), p.merchant, dao.categoriesOnce())?.takeIf { it.confident }?.trip?.id
        val name = sourceName(pkg, app, title)

        // Вторая половина перевода между своими счетами: списание с одного и зачисление на другой пришли
        // отдельными уведомлениями — склеиваем в один перевод, а не расход + доход
        if (d is PushRouting.Decision.Review && d.pairable && type != null && d.account != null) {
            val cur = p.currency.ifEmpty { d.account.currency }
            // Склеиваем, только если подходящая вторая половина ОДНА; номер операции банка (RRN), если он есть в обоих
            // уведомлениях, должен совпасть. Иначе — обе на проверку: неверная склейка хуже ручного подтверждения
            val ref = bankReference(full)
            val other = dao.pendingPush(time - 15 * 60_000L, time + 15 * 60_000L).filter {
                it.accountId != null && it.accountId != d.account.id && it.toAccountId == null &&
                    kotlin.math.abs(it.amount - p.amount) < 0.011 && it.currency == cur && it.type != null && it.type != type &&
                    (ref == null || bankReference(it.title + "\n" + it.text).let { r -> r == null || r == ref })
            }.singleOrNull()
            // обе половины — в валюте своих счетов: 100 $ на двух тенговых счетах переводом на 100 ₸ не станут
            val ownCurrency = cur == d.account.currency && other != null && accounts.firstOrNull { it.id == other.accountId }?.currency == cur
            if (other != null && ownCurrency && dao.claimPush(other.id, 1) == 1) {
                val fromId = if (type == OpType.EXPENSE) d.account.id else other.accountId!!
                val toId = if (type == OpType.EXPENSE) other.accountId!! else d.account.id
                val tr = TransferEntity(fromAccountId = fromId, toAccountId = toId, fromAmount = p.amount, toAmount = p.amount,
                    date = minOf(time, other.time), comment = "Перевод между своими счетами (по уведомлениям)")
                dao.upsertTransfer(tr)
                // оба уведомления — один перевод
                val link = PushLinkEntity("", tr.id, PushLinkEntity.TRANSFER)
                journalUpdate(dao, other.id, PushStatus.AUTO, listOf(link), rule = "Склеено со вторым уведомлением в перевод")
                t.accountId = fromId; t.toAccountId = toId; t.transfer(tr)
                t.rules += "Склеено со вторым уведомлением в перевод"; t.done(PushStatus.AUTO)
                return true
            }
        }

        // BANK-003: позже пришла вторая половина перевода, который уже записан (вручную или по первому уведомлению):
        // тот же свой счёт, то же направление, точная сумма в валюте счёта, слова перевода/пополнения и ровно один
        // такой перевод, у которого эта сторона ещё без уведомления — связываем, второй перевод не создаём
        if (d is PushRouting.Decision.Review && type != null && d.account != null && d.to == null &&
            (d.pairable || d.reason == PushRouting.TOPUP_REASON) && p.currency.ifEmpty { d.account.currency } == d.account.currency) {
            val tr = laterHalf(dao, d.account.id, type, p.amount, time)
            if (tr != null) {
                t.accountId = d.account.id
                t.toAccountId = if (type == OpType.EXPENSE) tr.toAccountId else tr.fromAccountId
                t.transfer(tr); t.rules += "Вторая половина уже записанного перевода"; t.done(PushStatus.AUTO)
                return true
            }
        }

        // Одна и та же операция часто приходит дважды: пуш банка + SMS (разные каналы) или точный повтор уведомления.
        // Две покупки на одну сумму из одного канала подряд — разные покупки, не дубль
        val src0 = sourceKey(pkg, title)
        if (dao.samePush(src0, title, text, time) > 0 ||
            dao.similarPushOtherSource(p.amount, p.currency, time - 180_000, time + 180_000, src0, type,
                when (d) { is PushRouting.Decision.Review -> d.account?.id; is PushRouting.Decision.Op -> d.account.id; else -> null }) > 0) {
            t.done(PushStatus.DUPLICATE, "Такое же уведомление уже ждёт проверки (пуш банка и SMS)"); return false
        }

        when (d) {
            is PushRouting.Decision.Review -> {
                t.accountId = d.account?.id; t.toAccountId = d.to?.id
                return inbox(dao, src, name, title, text, p, p.currency.ifEmpty { d.account?.currency ?: base },
                    type, time, d.account?.id, d.to?.id, d.reason, t)
            }
            is PushRouting.Decision.Transfer -> {
                t.accountId = d.from.id; t.toAccountId = d.to.id
                val cur = d.from.currency
                val q = p.resolve(cur)
                t.parsed = q
                suspend fun ask(reason: String) = inbox(dao, src, name, title, text, q, q.currency.ifEmpty { cur }, OpType.EXPENSE, time, d.from.id, d.to.id, reason, t)
                if (q.currency.isNotEmpty() && q.currency != cur) return ask(PushRouting.mismatchReason(q.currency, d.from))
                val window = 15 * 60_000L
                when (repeatOf(dao, dao.similarTransfers(d.from.id, d.to.id, q.amount, time - window, time + window), src, title, text, time,
                    window, notifKey, q) { it.accountId == d.from.id && it.toAccountId == d.to.id }) {
                    Repeat.SURE -> { t.done(PushStatus.DUPLICATE, "Такой перевод уже записан"); return false }
                    Repeat.MAYBE -> return ask(PushRouting.REPEAT_REASON)
                    Repeat.NEW -> {}
                }
                if (q.fee > 0 && q.feeCurrency.isNotEmpty() && q.feeCurrency != cur)
                    return ask("Комиссия указана в ${q.feeCurrency}, а счёт в $cur: проверьте суммы")
                val rate = if (q.fee > 0) Rates.rate(dao, time, cur, base) ?: return ask(PushRouting.noRateReason(cur, base)) else 1.0
                val tr = TransferEntity(fromAccountId = d.from.id, toAccountId = d.to.id, fromAmount = q.amount,
                    toAmount = q.amount, date = time, comment = "Перевод между своими счетами")
                dao.upsertTransfer(tr)
                t.transfer(tr); t.rules += "Перевод между своими счетами"
                if (q.fee > 0) {
                    val fo = transferFee(dao, tr, d.from, d.to, q.fee, rate, time)
                    dao.upsertOperation(fo); t.op(fo); t.rules += "Комиссия отдельной операцией"
                }
                t.done(PushStatus.AUTO)
                return true
            }
            is PushRouting.Decision.Op -> {}
        }
        val account = (d as PushRouting.Decision.Op).account
        val cur = account.currency
        type!!
        // Комиссия в другой валюте, чем счёт («комиссия 220 ฿» при карте в тенге): сколько списано в тенге — неизвестно,
        // не выдумываем — на проверку
        if (p.fee > 0 && p.feeCurrency.isNotEmpty() && p.feeCurrency != cur) {
            t.accountId = account.id
            return inbox(dao, src, name, title, text, p, cur, type, time, account.id, null,
                "Комиссия указана в ${p.feeCurrency}, а счёт в $cur: проверьте суммы", t)
        }
        suspend fun feeOp(rate: Double) {
            if (p.fee <= 0) return
            val f = Special.fees(dao)
            val fo = OperationEntity(
                type = f.type, amount = p.fee, currency = cur, amountBase = r2(p.fee * rate), rate = rate,
                accountId = account.id, categoryId = f.id, date = time + 1,
                comment = "Комиссия" + if (p.merchant.isNotBlank()) ": ${p.merchant}" else "", source = Source.PUSH, tripId = tripFor(account, f.id)
            )
            dao.upsertOperation(fo)
            t.op(fo); t.rules += "Комиссия отдельной операцией"
        }
        t.accountId = account.id
        // возврат хранится отрицательным расходом — и повтор ищем среди таких же
        val refund = p.kind == TxKind.REFUND
        val recorded = dao.similarOpsAcc(if (refund) -p.amount else p.amount, if (refund) OpType.EXPENSE else type, account.id, time - 180_000, time + 180_000)
        when (repeatOf(dao, recorded, src, title, text, time, 180_000, notifKey, p) { it.accountId == account.id && it.type == type && it.kind == p.kind.name }) {
            Repeat.SURE -> { t.done(PushStatus.DUPLICATE, "Такая операция уже записана на этот счёт (пуш банка и SMS)"); return false }
            Repeat.MAYBE -> return inbox(dao, src, name, title, text, p, cur, type, time, account.id, null, PushRouting.REPEAT_REASON, t)
            Repeat.NEW -> {}
        }
        // Без курса к основной валюте не записываем 1:1 — на проверку, курс спросим при сохранении
        val baseRate = Rates.rate(dao, time, cur, base)
        suspend fun noRate(reason: String = PushRouting.noRateReason(cur, base)) =
            inbox(dao, src, name, title, text, p, cur, type, time, account.id, null, reason, t)

        when (p.kind) {
            // Снятие наличных — не расход, а перевод с карты в «Наличные»
            TxKind.WITHDRAWAL -> {
                // Снятие за границей «1 000 ฿ (14 000 ₸)»: есть кошелёк в валюте снятия — перевод с фактическими суммами;
                // нет — как раньше, на наличные в валюте счёта (новые счета сами не создаём)
                val origCur = p.origCurrency
                val foreignCash = if (p.origAmount != null && origCur.isNotEmpty()) dao.accountsOnce().firstOrNull {
                    it.currency == origCur && !it.deleted && (com.kurmashev.moneta.data.IconLook.roleOf(it.icon) == "wallet" || it.name.lowercase().let { n -> "налич" in n || "кошел" in n || "cash" in n })
                } else null
                val cash = foreignCash ?: Special.cash(dao, cur)
                if (cash.id != account.id) {
                    // то же снятие вторым каналом (пуш + SMS) или повтором Android — второго перевода не делаем
                    when (repeatOf(dao, dao.similarTransfers(account.id, cash.id, p.amount, time - 180_000, time + 180_000), src, title, text, time,
                        180_000, notifKey, p) { it.accountId == account.id && it.kind == TxKind.WITHDRAWAL.name }) {
                        Repeat.SURE -> {
                            t.accountId = account.id; t.toAccountId = cash.id
                            t.done(PushStatus.DUPLICATE, "Такое снятие наличных уже записано (пуш банка и SMS)"); return false
                        }
                        Repeat.MAYBE -> return inbox(dao, src, name, title, text, p, cur, type, time, account.id, cash.id, PushRouting.REPEAT_REASON, t)
                        Repeat.NEW -> {}
                    }
                    if (p.fee > 0 && baseRate == null) return noRate()
                    val tr = TransferEntity(fromAccountId = account.id, toAccountId = cash.id, fromAmount = p.amount,
                        toAmount = if (foreignCash != null) p.origAmount!! else p.amount, date = time,
                        comment = "Снятие наличных" + (if (p.merchant.isNotBlank()) ": ${p.merchant}" else "") +
                            (if (foreignCash == null && fx.isNotEmpty()) " ($fx)" else ""))
                    dao.upsertTransfer(tr)
                    t.toAccountId = cash.id; t.transfer(tr); t.rules += "Снятие наличных → перевод"
                    if (baseRate != null) feeOp(baseRate)
                    t.done(PushStatus.AUTO)
                    return true
                }
            }
            // Возврат — уменьшает расход в категории исходной покупки (отрицательный расход)
            TxKind.REFUND -> {
                // Возврат в другой валюте («350 ฿ (5 110 ₸)»): списание в тенге могло быть по другому курсу —
                // исходную покупку узнаём по сумме в валюте покупки из её пометки, а не только по тенге
                val origFx = p.origAmount?.takeIf { p.origCurrency.isNotEmpty() && p.origCurrency != cur }
                val orig = dao.allOperations().first().firstOrNull {
                    it.type == OpType.EXPENSE && it.amount > 0 && it.currency == cur && it.accountId == account.id &&
                        time - it.date in 0..90L * 86_400_000L && (p.merchant.isBlank() || merchantKey(it.comment) == merchantKey(p.merchant)) &&
                        (kotlin.math.abs(it.amount - p.amount) < 0.011 || (origFx != null && Fx.parse(it.tags)?.let { f ->
                            f.currency == p.origCurrency && kotlin.math.abs(f.amount - origFx) < 0.011 } == true))
                }
                // отмена без записанной покупки: списания могло и не быть — по одному правилу магазина возврат не пишем
                val cat = orig?.categoryId ?: if (p.cancelled) null else dao.merchantRule(merchantKey(p.merchant), OpType.EXPENSE)?.categoryId
                if (cat != null) {
                    val rate = baseRate ?: return noRate(PushRouting.REFUND_REASON)
                    val o = OperationEntity(
                        type = OpType.EXPENSE, amount = -p.amount, currency = cur, amountBase = r2(-p.amount * rate), rate = rate,
                        accountId = account.id, categoryId = cat, date = time, comment = "Возврат: ${p.merchant.ifBlank { orig?.comment ?: "" }}".trimEnd(' ', ':'),
                        tags = Fx.join("возврат", fx), source = Source.PUSH, tripId = orig?.tripId ?: tripFor(account, cat)
                    )
                    dao.upsertOperation(o)
                    t.op(o); t.rules += if (orig != null) "Возврат к исходной покупке" else "Возврат по правилу магазина"; t.done(PushStatus.AUTO)
                    return true
                }
                // Исходная покупка не найдена и правила магазина нет — это не доход: спрашиваем (по умолчанию «Возврат покупки»)
                return inbox(dao, src, name, title, text, p, cur, type, time, account.id, null, PushRouting.REFUND_REASON, t)
            }
            TxKind.CASHBACK, TxKind.FEE -> {
                val rate = baseRate ?: return noRate()
                val c = if (p.kind == TxKind.CASHBACK) Special.cashback(dao) else Special.fees(dao)
                val o = OperationEntity(
                    type = c.type, amount = p.amount, currency = cur, amountBase = r2(p.amount * rate), rate = rate,
                    accountId = account.id, categoryId = c.id, date = time,
                    comment = (if (p.kind == TxKind.CASHBACK) "Кешбэк" else "Комиссия") + if (p.merchant.isNotBlank()) ": ${p.merchant}" else "",
                    tags = fx, source = Source.PUSH, tripId = if (p.kind == TxKind.CASHBACK) null else tripFor(account, c.id)
                )
                dao.upsertOperation(o)
                t.op(o); t.rules += if (p.kind == TxKind.CASHBACK) "Кешбэк" else "Комиссия"; t.done(PushStatus.AUTO)
                return true
            }
            TxKind.PLAIN -> {}
        }

        // ZENI-012, обратный порядок: чек уже отсканирован и сохранён, а уведомление о той же оплате пришло позже —
        // покупка уже учтена, второй раз не списываем; операции чека помечаем как подтверждённые банком
        if (type == OpType.EXPENSE) {
            // покупка за границей: чек в валюте покупки (по рыночному курсу), банк списал в валюте карты — та же оплата
            // узнаётся по итогу чека и исходной сумме из уведомления; суммы чека не меняются (ТЗ XV.1)
            val sameReceipt = dao.receiptOps(time - 36 * 3_600_000L, time + 3_600_000L)
                .filter { it.accountId == account.id && it.currency == cur }
                .groupBy { it.receiptId }
                .entries.firstOrNull { (rid, l) ->
                    val r = rid?.let { dao.receipt(it) }
                    com.kurmashev.moneta.receipt.ReceiptBankMatch.paidBy(l.sumOf { it.amount }, cur, r?.total ?: 0.0, r?.currency ?: "",
                        p.amount, cur, p.origAmount, p.origCurrency)
                }
            if (sameReceipt != null) {
                val now = System.currentTimeMillis()
                sameReceipt.value.forEach { dao.upsertOperation(it.copy(source = Source.PUSH, updatedAt = now)); t.op(it) }
                t.rules += "Совпало с сохранённым чеком — второй раз не списано"
                val inReceipt = sameReceipt.value.sumOf { it.amount }
                if (kotlin.math.abs(inReceipt - p.amount) >= 0.011)
                    t.rules += "Чек в ${p.origCurrency} записан по курсу на дату (${moneyRaw(inReceipt, cur)}), банк списал ${moneyRaw(p.amount, cur)} — суммы не менялись"
                t.done(PushStatus.AUTO)
                return true
            }
        }

        val cats = dao.categoriesOnce()
        val byRule = dao.merchantRule(merchantKey(p.merchant), type)?.let { r -> cats.firstOrNull { it.id == r.categoryId } }
        val cat = byRule
            ?: pickCategory(cats, type, guessKey("$title $text ${p.merchant}", type))
            ?: return inbox(dao, src, name, title, text, p, cur, type, time, account.id, null, "Нет подходящей категории", t)
        t.rules += if (byRule != null) "Правило магазина → категория" else "Категория по ключевым словам"
        val rate = baseRate ?: return noRate()
        val main = TagsToSubs.place(dao,
            OperationEntity(
                type = type, amount = p.amount, currency = cur, amountBase = r2(p.amount * rate), rate = rate,
                accountId = account.id, categoryId = cat.id, date = time, comment = p.merchant, tags = fx,
                source = Source.PUSH, tripId = if (type == OpType.INCOME) null else tripFor(account, cat.id)   // доход — не в поездку
            )
        )
        dao.upsertOperation(main)
        t.op(main)
        // Комиссия отдельной строкой в том же уведомлении — отдельная операция (сумма покупки её не включает)
        feeOp(rate)
        t.done(PushStatus.AUTO)
        return true
    }

    private suspend fun inbox(
        dao: MonetaDao, src: String, name: String, title: String, text: String, p: Parsed, cur: String, type: String?, time: Long,
        accountId: String?, toAccountId: String?, reason: String, t: Trace? = null
    ): Boolean {
        val item = PushItemEntity(
            time = time, sourceKey = src, app = name, title = title, text = text, amount = p.amount,
            currency = cur, type = type, merchant = p.merchant, score = p.score,
            accountId = accountId, toAccountId = toAccountId, reason = reason
        )
        dao.upsertPush(item)
        t?.apply { inboxId = item.id; this.accountId = accountId; this.toAccountId = toAccountId; done(PushStatus.REVIEW, reason) }
        return true
    }

    /** Комиссия перевода — отдельный расход со счёта списания, привязанный к переводу (как в форме перевода) */
    private suspend fun transferFee(dao: MonetaDao, tr: TransferEntity, from: AccountEntity, to: AccountEntity, fee: Double, rate: Double, time: Long): OperationEntity =
        OperationEntity(type = OpType.EXPENSE, amount = fee, currency = from.currency, amountBase = r2(fee * rate), rate = rate,
            accountId = from.id, categoryId = Special.fees(dao).id, date = time, comment = "Комиссия за перевод → ${to.name}",
            source = Source.PUSH, importKey = feeKey(tr.id))

    /**
     * Журнал → «Это другая операция»: уведомление, принятое за дубликат или отказ, отправляется во «Входящие».
     * Сама операция не создаётся — её записывает владелец. Повторное нажатие ничего не дублирует.
     */
    suspend fun reviewAgain(dao: MonetaDao, log: PushLogEntity): Boolean {
        val r = reparseLog(dao, log) ?: return false
        return MonetaApp.instance.db.withTransaction {
            val l = dao.logById(log.id) ?: return@withTransaction false
            if (l.inboxId != null || (l.status != PushStatus.DUPLICATE && l.status != PushStatus.REJECTED)) return@withTransaction false
            val p = r.parsed
            val acc = (r.accountId ?: l.accountId)?.let { id -> dao.accountsOnce().firstOrNull { it.id == id } }
            val item = PushItemEntity(time = l.postedAt, sourceKey = l.sourceKey, app = l.app, title = l.title, text = l.text, amount = p.amount,
                currency = p.currency.ifEmpty { acc?.currency ?: "" }, type = opType(p.type), merchant = p.merchant, score = p.score,
                accountId = acc?.id, toAccountId = r.toAccountId, reason = "Отправлено на проверку из журнала")
            dao.upsertPush(item)
            dao.upsertLog(l.copy(status = PushStatus.REVIEW, reason = item.reason, inboxId = item.id, updatedAt = System.currentTimeMillis()))
            true
        }
    }

    /** Заново разобрать текст сохранённого уведомления текущим парсером (ничего не записывает) */
    fun reparse(item: PushItemEntity): Parsed? {
        val pkg = if (item.sourceKey.startsWith("sms:")) "sms" else item.sourceKey
        return Classifier.classify(pkg, item.app, item.title, item.text, 1)
    }

    /**
     * BANK-001: уведомления, которые уже ждут проверки из-за «валюта не совпадает со счётом», разбираются заново.
     * Если банк указал списание в валюте счёта, у записи во «Входящих» меняются сумма и валюта на списание —
     * операция не создаётся (её по-прежнему создаёт только подтверждение пользователя), поэтому дублей нет.
     * @return сколько записей обновлено
     */
    suspend fun reparsePending(dao: MonetaDao): Int {
        val accounts = dao.accountsOnce().associateBy { it.id }
        var n = 0
        for (item in dao.pendingPush(0L, Long.MAX_VALUE)) {
            val acc = item.accountId?.let { accounts[it] } ?: continue
            if (item.currency.isEmpty() || item.currency == acc.currency) continue
            val p = reparse(item)?.resolve(acc.currency) ?: continue
            if (p.origAmount == null || p.currency != acc.currency) continue
            val orig = String.format(java.util.Locale("ru"), "%.2f", p.origAmount) + " " + p.origCurrency
            dao.upsertPush(item.copy(amount = p.amount, currency = p.currency, merchant = item.merchant.ifBlank { p.merchant },
                reason = "Покупка $orig, списано в валюте счёта — распознано заново, проверьте и подтвердите"))
            n++
        }
        return n
    }

    /** BANK-002: результат повторного распознавания записи журнала (ничего не записывает) */
    data class Reparsed(val parsed: Parsed, val accountId: String?, val toAccountId: String?, val decision: String)

    /** BANK-002: «Распознать заново» — текущим парсером и текущими правилами. Операций не создаёт и не меняет. */
    suspend fun reparseLog(dao: MonetaDao, log: PushLogEntity): Reparsed? {
        val rule = dao.sourceRule(log.sourceKey)
        val p0 = Classifier.classify(log.pkg, log.app, log.title, log.text, 1) ?: return null
        val accounts = dao.accountsOnce()
        val full = Classifier.spaces("${log.title}\n${log.text}")
        val p1 = p0.resolve(PushRouting.accountHint(full, accounts, rule?.accountId)?.currency)
        val p = p1.copy(merchant = PushRouting.cleanMerchant(p1.merchant, accounts))
        return when (val d = PushRouting.decide(full, p, accounts, rule?.accountId, incomeKnown(dao, opType(p.type), p.merchant))) {
            is PushRouting.Decision.Op -> Reparsed(p, d.account.id, null, "Операция")
            is PushRouting.Decision.Transfer -> Reparsed(p, d.from.id, d.to.id, "Перевод между своими счетами")
            is PushRouting.Decision.Review -> Reparsed(p, d.account?.id, d.to?.id, "На проверку: ${d.reason}")
        }
    }

    /** Новая сумма со знаком операции: возврат хранится отрицательным расходом и тратой становиться не должен */
    fun reparsedAmount(op: OperationEntity, p: Parsed): Double = if (op.amount < 0) -p.amount else p.amount

    /**
     * BANK-002: «Исправить операцию» — только после подтверждения пользователя в диалоге.
     * Меняет сумму одной связанной операции на сумму из повторного распознавания; новую операцию не создаёт.
     */
    suspend fun applyReparse(dao: MonetaDao, log: PushLogEntity, op: OperationEntity, r: Reparsed) {
        val now = System.currentTimeMillis()
        val amount = r.parsed.amount
        val signed = reparsedAmount(op, r.parsed)
        dao.upsertOperation(op.copy(amount = signed, amountBase = r2(signed * op.rate), updatedAt = now))
        dao.upsertLog(log.copy(amount = amount, currency = r.parsed.currency.ifEmpty { log.currency }, origAmount = r.parsed.origAmount,
            origCurrency = r.parsed.origCurrency, rate = r.parsed.bankRate, merchant = r.parsed.merchant.ifBlank { log.merchant },
            parser = PUSH_PARSER_VERSION, rules = listOf(log.rules, "Сумма операции исправлена после повторного распознавания")
                .filter { it.isNotBlank() }.joinToString("; "), updatedAt = now))
    }

    /** TRAVEL-003: путешествие при подтверждении. Явный выбор пользователя — главный; Auto — только уверенное предложение */
    sealed class TripChoice {
        object Auto : TripChoice()
        data class Picked(val tripId: String?) : TripChoice()      // null — «Без путешествия»
    }

    private suspend fun tripOf(dao: MonetaDao, c: TripChoice, item: PushItemEntity, account: AccountEntity, categoryId: String): String? = when (c) {
        is TripChoice.Picked -> c.tripId
        TripChoice.Auto -> TripRules.suggest(item.time, account, categoryId, false, dao.tripsOnce(), dao.operationsOnce(), item.merchant,
            dao.categoriesOnce())?.takeIf { it.confident }?.trip?.id
    }

    /**
     * Итог подтверждения. NO_RATE — нет курса к основной валюте: спросить и повторить с manualRate.
     * WRONG_CURRENCY — сумма не в валюте счёта: спросить, сколько списано. В обоих случаях ничего не записано.
     */
    enum class Confirm { SAVED, ALREADY, NO_RATE, WRONG_CURRENCY, INVALID }

    /**
     * Пользователь подтвердил уведомление во «Входящих». amount — в валюте amountCurrency, она должна совпасть с валютой счёта
     * (остаток счёта складывает суммы как есть). fee — комиссия из уведомления, в валюте счёта, отдельной операцией.
     */
    suspend fun confirm(
        dao: MonetaDao, base: String, item: PushItemEntity, type: String, amount: Double,
        account: AccountEntity, category: CategoryEntity, rememberAccount: Boolean,
        trip: TripChoice = TripChoice.Auto,
        amountCurrency: String = item.currency.ifEmpty { account.currency }, fee: Double = 0.0, manualRate: Double? = null
    ): Confirm {
        val cur = account.currency
        if (amountCurrency != cur) return Confirm.WRONG_CURRENCY
        if (!amount.isFinite() || amount <= 0 || !fee.isFinite() || fee < 0) return Confirm.INVALID
        val rate = manualRate?.takeIf { it > 0 } ?: Rates.rate(dao, item.time, cur, base) ?: return Confirm.NO_RATE
        // BANK-001: исходная сумма покупки в другой валюте — пометкой, если подтверждённая сумма = списание из уведомления
        val fx = reparse(item)?.resolve(account.currency)
            ?.takeIf { it.currency == cur && kotlin.math.abs(it.amount - amount) < 0.011 }?.let { Fx.tag(it) }
            ?: Fx.tagOf(item.amount, item.currency, amount, cur)
        val feeCat = if (fee > 0) Special.fees(dao) else null
        val tripId = if (type == OpType.INCOME) null else tripOf(dao, trip, item, account, category.id)   // доход — не в поездку (TRIP-INC-001)
        // Атомарно: запись занимается первой; повторное подтверждение (двойное нажатие, второй экран) ничего не пишет
        return MonetaApp.instance.db.withTransaction {
            if (dao.claimPush(item.id, 1) == 0) return@withTransaction Confirm.ALREADY
            val o = TagsToSubs.place(dao,
                OperationEntity(
                    type = type, amount = amount, currency = cur, amountBase = r2(amount * rate), rate = rate, tags = fx,
                    accountId = account.id, categoryId = category.id, date = item.time, comment = item.merchant,
                    source = Source.PUSH, tripId = tripId, rateManual = manualRate != null && cur != base
                )
            )
            dao.upsertOperation(o)
            val refs = mutableListOf(PushLinkEntity("", o.id, PushLinkEntity.OP))
            if (feeCat != null) {
                val fo = OperationEntity(type = OpType.EXPENSE, amount = fee, currency = cur, amountBase = r2(fee * rate), rate = rate,
                    accountId = account.id, categoryId = feeCat.id, date = item.time + 1, source = Source.PUSH, tripId = tripId,
                    comment = "Комиссия" + if (item.merchant.isNotBlank()) ": ${item.merchant}" else "", rateManual = o.rateManual)
                dao.upsertOperation(fo)
                refs += PushLinkEntity("", fo.id, PushLinkEntity.OP)
            }
            journalUpdate(dao, item.id, PushStatus.MANUAL, refs, account.id, o.categoryId)
            if (rememberAccount) dao.upsertSourceRule(SourceRuleEntity(item.sourceKey, item.app, account.id, 1))
            if (item.merchant.isNotBlank()) dao.upsertMerchantRule(MerchantRuleEntity(merchantKey(item.merchant), type, category.id))
            Confirm.SAVED
        }
    }

    private const val DAY = 86_400_000L

    private val RRN = Regex("""(?i)\bRRN\s*[:#№]?\s*(\d{12})\b""")

    /** Номер операции банка (RRN) из текста уведомления, если он указан один */
    fun bankReference(text: String): String? = RRN.findAll(text).map { it.groupValues[1] }.distinct().singleOrNull()

    /** Поступление от продавца, которое пользователь уже подтверждал как доход, — доход (правило магазина) */
    private suspend fun incomeKnown(dao: MonetaDao, type: String?, merchant: String): Boolean =
        type == OpType.INCOME && merchant.isNotBlank() && dao.merchantRule(merchantKey(merchant), OpType.INCOME) != null

    /** Сторона перевода уже связана с уведомлением этого счёта (или у перевода обе стороны уже с уведомлениями) */
    private suspend fun sideLinked(dao: MonetaDao, tr: TransferEntity, accountId: String): Boolean {
        val logs = dao.logsOfRefOnce(tr.id)
        return logs.size >= 2 || logs.any { it.accountId == accountId }
    }

    /**
     * BANK-003: записанный перевод, второй половиной которого может быть уведомление. Только при надёжном совпадении:
     * свой счёт и направление, точная сумма этой стороны, не дальше 2 дней и ровно один кандидат. Иначе — null.
     */
    internal suspend fun laterHalf(dao: MonetaDao, accountId: String, type: String, amount: Double, time: Long): TransferEntity? =
        dao.transfersOnce().filter { tr ->
            !tr.deleted && kotlin.math.abs(tr.date - time) <= 2 * DAY &&
                (if (type == OpType.EXPENSE) tr.fromAccountId == accountId && kotlin.math.abs(tr.fromAmount - amount) < 0.011
                 else tr.toAccountId == accountId && kotlin.math.abs(tr.toAmount - amount) < 0.011)
        }.filter { !sideLinked(dao, it, accountId) }.singleOrNull()

    /**
     * Пользователь решил: это перевод между своими счетами (BANK-003: в т. ч. односторонний — вторая сумма введена им).
     * Всё атомарно: перевод, отдельная комиссия (один раз, расход со счёта списания), маршрут, связь с уведомлением.
     * Если вторая половина уже ждёт проверки (тот же счёт, точная сумма, ровно одна) — она закрывается этим же переводом.
     */
    suspend fun confirmTransfer(dao: MonetaDao, item: PushItemEntity, from: AccountEntity, to: AccountEntity,
                                fromAmount: Double, toAmount: Double, fee: Double = 0.0, comment: String = "Перевод между своими счетами",
                                /** В какой валюте сумма со стороны счёта из уведомления: должна совпасть с валютой этого счёта */
                                amountCurrency: String = item.currency.ifEmpty { (if (item.type == OpType.INCOME) to else from).currency },
                                manualRate: Double? = null): Confirm {
        if (amountCurrency != (if (item.type == OpType.INCOME) to else from).currency) return Confirm.WRONG_CURRENCY
        if (from.id == to.id || !fromAmount.isFinite() || !toAmount.isFinite() || fromAmount <= 0 || toAmount <= 0) return Confirm.INVALID
        // курс для комиссии — до транзакции (может понадобиться загрузка курсов)
        val base = MonetaApp.instance.prefs.baseCurrency
        val feeRate = if (fee <= 0 || from.currency == base) 1.0
            else manualRate?.takeIf { it > 0 } ?: Rates.rate(dao, item.time, from.currency, base) ?: return Confirm.NO_RATE
        return MonetaApp.instance.db.withTransaction {
            if (dao.claimPush(item.id, 1) == 0) return@withTransaction Confirm.ALREADY   // уже обработано — второго перевода не будет
            val tr = TransferEntity(fromAccountId = from.id, toAccountId = to.id, fromAmount = fromAmount, toAmount = toAmount,
                date = item.time, comment = comment)
            dao.upsertTransfer(tr)
            val refs = mutableListOf(PushLinkEntity("", tr.id, PushLinkEntity.TRANSFER))
            if (fee > 0) {
                val fo = transferFee(dao, tr, from, to, fee, feeRate, item.time).copy(rateManual = manualRate != null && from.currency != base)
                dao.upsertOperation(fo)
                refs += PushLinkEntity("", fo.id, PushLinkEntity.OP)
            }
            journalUpdate(dao, item.id, PushStatus.MANUAL, refs, rule = "Перевод подтверждён вручную")
            // маршрут — только подсказка в следующий раз, не правило
            val old = dao.route(from.id, to.id)
            dao.upsertRoute(TransferRouteEntity(from.id, to.id, (old?.uses ?: 0) + 1, System.currentTimeMillis()))
            // вторая половина, уже ждущая проверки
            val itemIsFrom = item.type != OpType.INCOME
            val otherId = if (itemIsFrom) to.id else from.id
            val otherAmt = if (itemIsFrom) toAmount else fromAmount
            val otherType = if (itemIsFrom) OpType.INCOME else OpType.EXPENSE
            val otherCur = if (itemIsFrom) to.currency else from.currency
            val half = dao.pendingPush(item.time - 2 * DAY, item.time + 2 * DAY).filter {
                it.id != item.id && it.accountId == otherId && it.toAccountId == null && it.type == otherType &&
                    it.currency.ifEmpty { otherCur } == otherCur && kotlin.math.abs(it.amount - otherAmt) < 0.011
            }.singleOrNull()
            if (half != null && dao.claimPush(half.id, 1) == 1) {
                journalUpdate(dao, half.id, PushStatus.AUTO, listOf(PushLinkEntity("", tr.id, PushLinkEntity.TRANSFER)),
                    rule = "Вторая половина подтверждённого перевода")
            }
            Confirm.SAVED
        }
    }

    /** BANK-003: «Внесение собственных наличных» — перевод из кошелька наличных в валюте счёта (не доход) */
    suspend fun confirmCashDeposit(dao: MonetaDao, item: PushItemEntity, account: AccountEntity, amount: Double,
                                   amountCurrency: String = item.currency.ifEmpty { account.currency }): Confirm {
        if (amountCurrency != account.currency) return Confirm.WRONG_CURRENCY   // до создания кошелька наличных
        val cash = Special.cash(dao, account.currency, exclude = account.id)
        return confirmTransfer(dao, item, cash, account, amount, amount, comment = "Внесение наличных", amountCurrency = amountCurrency)
    }

    /** BANK-003: «Возврат покупки» — уменьшает расход категории (отрицательный расход), доходом не считается */
    suspend fun confirmRefund(dao: MonetaDao, base: String, item: PushItemEntity, amount: Double, account: AccountEntity, category: CategoryEntity,
                              trip: TripChoice = TripChoice.Auto,
                              amountCurrency: String = item.currency.ifEmpty { account.currency }, manualRate: Double? = null): Confirm {
        val cur = account.currency
        if (amountCurrency != cur) return Confirm.WRONG_CURRENCY
        if (!amount.isFinite() || amount <= 0) return Confirm.INVALID
        val rate = manualRate?.takeIf { it > 0 } ?: Rates.rate(dao, item.time, cur, base) ?: return Confirm.NO_RATE
        val tripId = tripOf(dao, trip, item, account, category.id)
        return MonetaApp.instance.db.withTransaction {
            if (dao.claimPush(item.id, 1) == 0) return@withTransaction Confirm.ALREADY
            val o = OperationEntity(
                type = OpType.EXPENSE, amount = -amount, currency = cur, amountBase = r2(-amount * rate), rate = rate,
                accountId = account.id, categoryId = category.id, date = item.time,
                comment = "Возврат" + if (item.merchant.isNotBlank()) ": ${item.merchant}" else "", tags = Fx.join("возврат", Fx.tagOf(item.amount, item.currency, amount, cur)), source = Source.PUSH,
                tripId = tripId, rateManual = manualRate != null && cur != base
            )
            dao.upsertOperation(o)
            journalUpdate(dao, item.id, PushStatus.MANUAL, listOf(PushLinkEntity("", o.id, PushLinkEntity.OP)), account.id, category.id,
                rule = "Возврат покупки, подтверждён вручную")
            Confirm.SAVED
        }
    }

    /** Не финансовое. ignoreSource — больше не читать этот источник */
    suspend fun dismiss(dao: MonetaDao, item: PushItemEntity, ignoreSource: Boolean) {
        if (dao.claimPush(item.id, 2) == 0) return   // уже подтверждено — не отклонять задним числом
        journalUpdate(dao, item.id, PushStatus.REJECTED, rule = if (ignoreSource) "Источник больше не читается" else "")
        if (ignoreSource) dao.upsertSourceRule(SourceRuleEntity(item.sourceKey, item.app, null, -1))
    }
}
