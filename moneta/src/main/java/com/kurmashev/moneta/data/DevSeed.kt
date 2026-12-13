package com.kurmashev.moneta.data

import com.kurmashev.moneta.Env
import com.kurmashev.moneta.knowledge.KnMerchant
import com.kurmashev.moneta.knowledge.KnProduct
import com.kurmashev.moneta.receipt.ReceiptAi
import com.kurmashev.moneta.receipt.ReceiptItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.random.Random

/**
 * DEV-002: синтетический тестовый набор для ZENI DEV. Все данные вымышленные (названия начинаются с «Тест»),
 * реальные финансовые данные не используются. Генератор детерминирован (одно и то же зерно — один и тот же набор).
 *
 * ОПАСНО для основной ZENI: перед созданием набора база ПОЛНОСТЬЮ очищается. Поэтому [recreate] работает только
 * в сборке DEV (Env.DEV) — в основной ZENI вызов завершается ошибкой ещё до очистки.
 */
object DevSeed {

    data class Summary(val accounts: Int, val operations: Int, val transfers: Int, val receipts: Int, val notifications: Int,
                       val merchants: Int, val products: Int, val trips: Int, val budgets: Int, val recurring: Int, val categories: Int)

    private const val DAY = 86_400_000L

    /** Курсы к доллару — фиксированные, чтобы набор не зависел от сети */
    private val PER_USD = mapOf("USD" to 1.0, "KZT" to 500.0, "EUR" to 0.92, "THB" to 34.0, "RUB" to 92.0)

    suspend fun recreate(db: AppDb, base: String = "KZT", now: Long = System.currentTimeMillis(), seed: Int = 2026,
                         allow: Boolean = Env.DEV): Summary {
        check(allow) { "Тестовый набор доступен только в ZENI DEV" }
        withContext(Dispatchers.IO) { db.clearAllTables() }
        val dao = db.dao()
        val rnd = Random(seed)
        val start = now - 90 * DAY

        // Курсы на начало периода (Rates берёт ближайший курс не позже даты)
        dao.upsertRates(PER_USD.filterKeys { it != "USD" }.map { (c, v) -> RateEntity(Rates.day(start), c, v) })
        fun toBase(amount: Double, cur: String) = Math.round(amount / PER_USD.getValue(cur) * PER_USD.getValue(base) * 100) / 100.0
        fun rate(cur: String) = PER_USD.getValue(base) / PER_USD.getValue(cur)

        // Счета в нескольких валютах — до Seed, чтобы он не создавал свои «Наличные» и «Карта»
        val card = AccountEntity(name = "Тест Карта $base", currency = base, initialBalance = 250_000.0, icon = "card", sort = 0, aliases = "Тест Банк")
        val usd = AccountEntity(name = "Тест Наличные USD", currency = "USD", initialBalance = 300.0, icon = "wallet", sort = 1)
        val eur = AccountEntity(name = "Тест Сбережения EUR", currency = "EUR", initialBalance = 1_000.0, icon = "bank", sort = 2)
        val thb = AccountEntity(name = "Тест Карта THB", currency = "THB", initialBalance = 0.0, icon = "card", sort = 3)
        listOf(card, usd, eur, thb).forEach { dao.upsertAccount(it) }

        // Категории: стандартный набор + подкатегории
        Seed.run(dao, base)
        val cats = dao.categoriesOnce()
        fun cat(name: String, type: String = OpType.EXPENSE) = cats.first { it.name == name && it.type == type && it.parentId == null }
        val groceries = cat("Продукты"); val cafe = cat("Кафе и рестораны"); val transport = cat("Транспорт")
        val home = cat("Дом и ЖКХ"); val fun_ = cat("Развлечения"); val other = cat("Другое")
        val salary = cat("Зарплата", OpType.INCOME); val side = cat("Подработка", OpType.INCOME)
        val subs = listOf(
            CategoryEntity(name = "Тест: овощи и фрукты", type = OpType.EXPENSE, icon = "cart", color = groceries.color, parentId = groceries.id),
            CategoryEntity(name = "Тест: молочные", type = OpType.EXPENSE, icon = "cart", color = groceries.color, parentId = groceries.id, sort = 1),
            CategoryEntity(name = "Тест: такси", type = OpType.EXPENSE, icon = "taxi", color = transport.color, parentId = transport.id),
            CategoryEntity(name = "Тест: топливо", type = OpType.EXPENSE, icon = "taxi", color = transport.color, parentId = transport.id, sort = 1)
        )
        dao.upsertCategories(subs)


        // Путешествие: 20…10 дней назад, Таиланд
        val trip = TripEntity(name = "Тест: Таиланд", country = "Таиланд", currency = "THB", start = now - 20 * DAY, end = now - 10 * DAY)
        dao.upsertTrip(trip)

        val ops = ArrayList<OperationEntity>()
        fun op(type: String, amount: Double, acc: AccountEntity, c: CategoryEntity, date: Long, comment: String, tripId: String? = null,
               source: String = Source.MANUAL, receiptId: String? = null) =
            OperationEntity(type = type, amount = amount, currency = acc.currency, amountBase = toBase(amount, acc.currency),
                rate = rate(acc.currency), rateManual = true, accountId = acc.id, categoryId = c.id, date = date, comment = comment,
                tripId = tripId, source = source, receiptId = receiptId).also { ops += it }

        // Доходы: зарплата раз в месяц, подработка
        for (m in 0..2) op(OpType.INCOME, 450_000.0, card, salary, start + (m * 30 + 5) * DAY, "Тест: зарплата")
        op(OpType.INCOME, 60.0, usd, side, start + 40 * DAY, "Тест: подработка")

        // Расходы: каждый день 1–3 покупки в основной валюте (кроме дней поездки)
        val shops = listOf("Тест Маркет" to groceries, "Тест Кофейня" to cafe, "Тест Такси" to subs[2], "Тест Кино" to fun_,
            "Тест Фермер" to subs[0], "Тест АЗС" to subs[3])
        for (d in 0 until 90) {
            val date = start + d * DAY + 9 * 3_600_000L
            if (date in trip.start..(trip.end ?: 0)) continue
            repeat(1 + rnd.nextInt(3)) { i ->
                val (shop, c) = shops[rnd.nextInt(shops.size)]
                op(OpType.EXPENSE, (500 + rnd.nextInt(15_000)).toDouble(), card, c, date + i * 3_600_000L, shop)
            }
        }
        for (m in 0..2) op(OpType.EXPENSE, 35_000.0, card, home, start + (m * 30 + 10) * DAY, "Тест: коммунальные услуги")
        // Расходы в поездке — с THB-карты, привязаны к поездке
        for (d in 0 until 10) op(OpType.EXPENSE, (200 + rnd.nextInt(1_500)).toDouble(), thb, if (d % 2 == 0) cafe else fun_,
            trip.start + d * DAY + 12 * 3_600_000L, "Тест: Бангкок", tripId = trip.id)

        // Переводы между своими счетами (в т.ч. разные валюты)
        val transfers = listOf(
            TransferEntity(fromAccountId = card.id, toAccountId = thb.id, fromAmount = 150_000.0, toAmount = 10_200.0, date = trip.start - DAY, comment = "Тест: обмен на поездку"),
            TransferEntity(fromAccountId = card.id, toAccountId = eur.id, fromAmount = 100_000.0, toAmount = 184.0, date = start + 35 * DAY, comment = "Тест: в сбережения"),
            TransferEntity(fromAccountId = usd.id, toAccountId = card.id, fromAmount = 100.0, toAmount = 50_000.0, date = start + 60 * DAY, comment = "Тест: обмен наличных")
        )
        dao.upsertTransfers(transfers)

        // Чеки: позиции связаны с операцией чека, сумма позиций = итог
        val receipts = ArrayList<ReceiptEntity>()
        listOf(
            Triple("Тест Маркет", 5L, listOf(Triple("Тест молоко 1 л", 2.0, 650.0), Triple("Тест хлеб", 1.0, 320.0), Triple("Тест яблоки 1 кг", 1.5, 900.0))),
            Triple("Тест Фермер", 12L, listOf(Triple("Тест томаты", 1.0, 1_400.0), Triple("Тест сыр", 0.4, 6_500.0))),
            Triple("Тест Кофейня", 30L, listOf(Triple("Тест капучино", 2.0, 1_200.0), Triple("Тест круассан", 1.0, 900.0)))
        ).forEach { (store, ago, lines) ->
            val date = now - ago * DAY
            val total = lines.sumOf { (_, q, p) -> Math.round(q * p * 100) / 100.0 }
            val rid = newId()
            val o = op(OpType.EXPENSE, total, card, if (store == "Тест Кофейня") cafe else groceries, date, store, source = Source.RECEIPT, receiptId = rid)
            val items = lines.map { (n, q, p) -> ReceiptItem(n, q, p, Math.round(q * p * 100) / 100.0, if (store == "Тест Кофейня") cafe.name else groceries.name, opId = o.id, raw = n) }
            receipts += ReceiptEntity(id = rid, date = date, store = store, total = total, currency = base, accountId = card.id,
                imagePath = "", itemsJson = ReceiptAi.itemsToJson(items), status = ReceiptStatus.CONFIRMED, createdAt = date)
        }
        dao.upsertOperations(ops)
        receipts.forEach { dao.upsertReceipt(it) }

        // Банковские уведомления, ждущие проверки во «Входящих» (синтетический банк)
        val pushes = listOf(
            PushItemEntity(time = now - 2 * 3_600_000L, sourceKey = "dev.test.bank", app = "Тест Банк", title = "Тест Карта",
                text = "Покупка 4 250 ₸ Тест Маркет. Доступно 180 000 ₸", amount = 4_250.0, currency = base, type = OpType.EXPENSE,
                merchant = "Тест Маркет", score = 3, accountId = card.id, reason = "Тестовое уведомление"),
            PushItemEntity(time = now - 5 * 3_600_000L, sourceKey = "dev.test.bank", app = "Тест Банк", title = "Тест Карта",
                text = "Пополнение 31 500 ₸", amount = 31_500.0, currency = base, type = OpType.INCOME, merchant = "",
                score = 2, accountId = card.id, reason = "Пополнение без источника (тест)"),
            PushItemEntity(time = now - 26 * 3_600_000L, sourceKey = "dev.test.bank", app = "Тест Банк", title = "Тест Карта",
                text = "Покупка: 23,20 $ (11 001,44 ₸) TEST SUBSCRIPTION", amount = 11_001.44, currency = base, type = OpType.EXPENSE,
                merchant = "TEST SUBSCRIPTION", score = 2, accountId = card.id, reason = "Покупка в другой валюте (тест)")
        )
        pushes.forEach { dao.upsertPush(it) }

        // Продавцы и товары базы знаний
        val kn = db.kn()
        val merchants = listOf("Тест Маркет" to "supermarket", "Тест Фермер" to "market", "Тест Кофейня" to "cafe").mapIndexed { i, (n, t) ->
            KnMerchant(id = "m-dev-${i + 1}", name = n, norm = n.lowercase(), businessType = t, country = "Тест", firstSeen = now, updatedAt = now)
        }
        kn.upsertMerchants(merchants)
        val products = listOf("Тест молоко 1 л" to 1000.0, "Тест хлеб" to null, "Тест томаты" to null, "Тест капучино" to null).mapIndexed { i, (n, ml) ->
            KnProduct(id = "p-dev-${i + 1}", rawName = n, norm = n.lowercase(), nameUser = n, volumeMl = ml, createdAt = now, updatedAt = now)
        }
        kn.upsertProducts(products)

        // Бюджеты и регулярные платежи
        val budgets = listOf(
            BudgetEntity(categoryId = groceries.id, amount = 120_000.0, currency = base),
            BudgetEntity(tripId = trip.id, amount = 12_000.0, currency = "THB")
        )
        budgets.forEach { dao.upsertBudget(it) }
        val recurring = listOf(
            RecurringEntity(name = "Тест: подписка", amount = 2_990.0, currency = base, accountId = card.id, categoryId = other.id, nextDate = now + 5 * DAY),
            RecurringEntity(name = "Тест: интернет", amount = 6_500.0, currency = base, accountId = card.id, categoryId = home.id, nextDate = now + 12 * DAY)
        )
        recurring.forEach { dao.upsertRecurring(it) }

        return Summary(4, ops.size, transfers.size, receipts.size, pushes.size, merchants.size, products.size, 1, budgets.size,
            recurring.size, dao.categoriesOnce().count { !it.deleted })
    }
}
