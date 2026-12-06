package com.kurmashev.moneta

import com.kurmashev.moneta.data.AccountEntity
import com.kurmashev.moneta.push.AccountMatch
import com.kurmashev.moneta.push.Classifier
import com.kurmashev.moneta.push.PushRouting
import com.kurmashev.moneta.receipt.Merchants
import com.kurmashev.moneta.receipt.ReceiptItem
import com.kurmashev.moneta.receipt.ReceiptPlan
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Проверки по ТЗ от 06.12.2026: ZENI-003/004/005 (уведомления: счёт, переводы, суммы)
 * и ZENI-008…013 (чек: раскладка по товарам/категориям, продавцы). Сценарии взяты из ТЗ.
 */
class AuditTest {
    private fun ok(name: String, cond: Boolean, info: Any? = "") = assertTrue("$name: $info", cond)

    @Test fun scenarios() {
    val nb = " "
    // --- суммы ---
    for ((raw, exp) in listOf("12 450,50" to 12450.5, "12.450,50" to 12450.5, "12,450.50" to 12450.5, "12450.50" to 12450.5,
        "100 000" to 100000.0, "1,250.75" to 1250.75, "1,250.00" to 1250.0, "1 250 000" to 1250000.0, "1.250" to 1250.0, "12.5" to 12.5, "12${nb}450" to 12450.0))
        ok("parseNum $raw", Classifier.parseNum(raw) == exp, Classifier.parseNum(raw))

    val kaspi = AccountEntity(name = "Kaspi Gold", currency = "KZT")
    val dep = AccountEntity(name = "Депозит KZT", currency = "KZT")
    val sber = AccountEntity(name = "Сбербанк", currency = "RUB")
    val takka = AccountEntity(name = "Такка", currency = "BDT")
    val cash = AccountEntity(name = "Наличные", currency = "KZT")
    val accs = listOf(kaspi, dep, sber, takka, cash)

    // --- Kaspi: сумма с неразрывными пробелами, счёт из заголовка, продавец ---
    val p1 = Classifier.classify("kz.kaspi.mobile", "Kaspi.kz", "Kaspi Gold", "Покупка: 12${nb}450 ₸ SUPERMARKET. Доступно: 487${nb}400 ₸")!!
    ok("kaspi amount", p1.amount == 12450.0, p1)
    ok("kaspi currency", p1.currency == "KZT", p1.currency)
    ok("kaspi merchant", p1.merchant == "SUPERMARKET", p1.merchant)
    ok("kaspi balance", p1.balance == 487400.0, p1.balance)
    val d1 = PushRouting.decide("Kaspi Gold\nПокупка: 12 450 ₸ SUPERMARKET", p1, accs, null)
    ok("kaspi account by title", d1 is PushRouting.Decision.Op && d1.account.id == kaspi.id, d1)
    ok("merchant not account", PushRouting.cleanMerchant("Kaspi Gold", accs) == "")

    // --- комиссия отдельно ---
    val p2 = Classifier.classify("kz.kaspi.mobile", "Kaspi.kz", "Kaspi Gold", "Покупка 12 450 ₸, комиссия 150 ₸, доступно 487 400 ₸")!!
    ok("fee amount", p2.amount == 12450.0 && p2.fee == 150.0, p2)

    // --- перевод между своими ---
    val t = "Перевод с Kaspi Gold на Депозит KZT 70 000 ₸"
    val p3 = Classifier.classify("kz.kaspi.mobile", "Kaspi.kz", "Kaspi.kz", t)!!
    val d3 = PushRouting.decide(t, p3, accs, null)
    ok("internal transfer", d3 is PushRouting.Decision.Transfer && d3.from.id == kaspi.id && d3.to.id == dep.id, d3)
    val t2 = "Пополнение: Депозит KZT ← Kaspi Gold. Перевод 70 000 ₸"
    val d3b = PushRouting.decide(t2, Classifier.classify("kz.kaspi.mobile", "Kaspi.kz", "Kaspi.kz", t2)!!, accs, null)
    ok("transfer found both", d3b is PushRouting.Decision.Transfer, d3b)

    // --- перевод неизвестному ---
    val t4 = "Kaspi Gold: Перевод клиенту Иван И. 5 000 ₸"
    val d4 = PushRouting.decide(t4, Classifier.classify("kz.kaspi.mobile", "Kaspi.kz", "", t4)!!, accs, null)
    ok("unknown transfer → review", d4 is PushRouting.Decision.Review && d4.account?.id == kaspi.id && d4.pairable, d4)

    // --- несколько счетов одного банка без перевода → проверка ---
    val k2 = AccountEntity(name = "Kaspi Red", currency = "KZT")
    val t5 = "Kaspi Gold, Kaspi Red: оплата 2 000 ₸"
    val d5 = PushRouting.decide(t5, Classifier.classify("kz.kaspi.mobile", "Kaspi.kz", "", t5)!!, accs + k2, null)
    ok("ambiguous → review", d5 is PushRouting.Decision.Review, d5)

    // --- алиасы, кириллица/латиница ---
    ok("alias cyr", AccountMatch.find("Каспи Голд: покупка", accs).firstOrNull()?.account?.id == kaspi.id)
    ok("alias caspi", AccountMatch.find("Caspi Gold покупка", accs).firstOrNull()?.account?.id == kaspi.id)
    ok("joined", AccountMatch.find("KaspiGold покупка", accs).firstOrNull()?.account?.id == kaspi.id)
    ok("no substring", AccountMatch.find("Goldman 500", accs).isEmpty())
    ok("generic name ignored", AccountMatch.find("снятие наличные 500", accs).isEmpty())
    val card = AccountEntity(name = "Visa", currency = "KZT", aliases = "*1234")
    ok("masked digits", AccountMatch.find("Карта *1234: оплата 500 ₸", listOf(card)).firstOrNull()?.account?.id == card.id)
    ok("taka word not Такка", AccountMatch.find("Tk 500 debited from A/C", accs).isEmpty())

    // --- обычная покупка без имени счёта → счёт по правилу источника ---
    val p6 = Classifier.classify("com.dbbl", "DBBL", "DBBL", "Tk 650.00 debited from A/C **1234 at KC BAZAR. Avl Bal Tk 10,000.00")!!
    ok("dbbl amount", p6.amount == 650.0 && p6.currency == "BDT", p6)
    ok("dbbl merchant", p6.merchant == "KC BAZAR", p6.merchant)
    val d6 = PushRouting.decide("DBBL\nTk 650.00 debited", p6, accs, takka.id)
    ok("rule account", d6 is PushRouting.Decision.Op && d6.account.id == takka.id, d6)
    // нет счёта и правила → проверка
    ok("no account → review", PushRouting.decide("x", p6, accs, null) is PushRouting.Decision.Review)
    // мерчант-фолбэк больше не заголовок
    val p7 = Classifier.classify("kz.kaspi.mobile", "Kaspi.kz", "Kaspi Gold", "Списание 2 500 ₸")!!
    ok("no title as merchant", p7.merchant == "", p7.merchant)

    // --- чек: раскладка ---
    val items = listOf(ReceiptItem("Молоко", 2.0, 120.0, 240.0, "Продукты"), ReceiptItem("Яйца", 1.0, 150.0, 150.0, "Продукты"),
        ReceiptItem("Рис", 2.0, 80.0, 160.0, "Продукты"), ReceiptItem("Шампунь", 1.0, 450.0, 450.0, "Личная гигиена"),
        ReceiptItem("Моющее средство", 1.0, 250.0, 250.0, "Бытовая химия"))
    val one = ReceiptPlan.build(items, 1250.0, ReceiptPlan.Mode.ONE, "KC BAZAR")
    val byCat = ReceiptPlan.build(items, 1250.0, ReceiptPlan.Mode.CATEGORIES, "KC BAZAR")
    val byItem = ReceiptPlan.build(items, 1250.0, ReceiptPlan.Mode.ITEMS, "KC BAZAR")
    ok("one", one.size == 1 && one[0].amount == 1250.0, one)
    ok("cats 550/450/250", byCat.map { it.amount } == listOf(550.0, 450.0, 250.0), byCat)
    ok("items 5", byItem.size == 5 && byItem.sumOf { it.amount } == 1250.0 && byItem[0].comment == "Молоко ×2", byItem)
    // скидка: позиции 1250, итог 1199.99 — сумма строк точно = итог
    val disc = ReceiptPlan.build(items, 1199.99, ReceiptPlan.Mode.ITEMS, "")
    ok("discount exact", Math.round(disc.sumOf { it.amount } * 100) == 119999L, disc.sumOf { it.amount })
    ok("allocate thirds", ReceiptPlan.allocate(listOf(1.0, 1.0, 1.0), 100.0).let { it.sum() == 100.0 && it.sorted() == listOf(33.33, 33.33, 33.34) },
        ReceiptPlan.allocate(listOf(1.0, 1.0, 1.0), 100.0))
    ok("mismatch", ReceiptPlan.mismatch(items, 1199.99) == -50.01)

    // --- продавцы ---
    ok("Sopura Ltd same", Merchants.same("Sopura Silk Mills", "Sopura Silk Mills Ltd."))
    ok("diff merchants", !Merchants.same("KC BAZAR", "KFC"))
    ok("display", Merchants.display("Sopura Silk Mills Ltd.") == "Sopura Silk Mills", Merchants.display("Sopura Silk Mills Ltd."))
    ok("too", Merchants.same("ТОО \"Магнум\"", "Магнум"))

    }
}
