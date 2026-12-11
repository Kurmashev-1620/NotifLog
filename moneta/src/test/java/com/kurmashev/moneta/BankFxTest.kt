package com.kurmashev.moneta

import com.kurmashev.moneta.data.AccountEntity
import com.kurmashev.moneta.push.Classifier
import com.kurmashev.moneta.push.Fx
import com.kurmashev.moneta.push.PushRouting
import com.kurmashev.moneta.push.TxKind
import com.kurmashev.moneta.push.TxType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** BANK-001: покупка в другой валюте, списание в валюте счёта указано банком в скобках */
class BankFxTest {
    private val KASPI = "kz.kaspi.mobile"
    private val gold = AccountEntity(id = "g", name = "Kaspi Gold", currency = "KZT")

    // реальное уведомление (неразрывные пробелы — как в Kaspi)
    private val text = "Покупка: 23,20 \$ (11 001,44 ₸)\nOPENAI *CHATGPT SUBSCR\nДоступно: 25 127,40 ₸"

    @Test fun kaspiUsdPurchaseCharge() {
        val p0 = Classifier.classify(KASPI, "Kaspi.kz", "Kaspi Gold", text)!!
        assertEquals(TxType.EXPENSE, p0.type)
        assertEquals(TxKind.PLAIN, p0.kind)
        assertEquals(23.20, p0.amount, 0.001)
        assertEquals("USD", p0.currency)
        assertEquals(11001.44, p0.alt!!.first, 0.001)
        assertEquals("KZT", p0.alt!!.second)
        assertEquals(25127.40, p0.balance!!, 0.001)       // остаток — не списание
        assertEquals("KZT", p0.balanceCurrency)
        assertEquals("OPENAI *CHATGPT SUBSCR", p0.merchant)

        val p = p0.resolve("KZT")
        assertEquals(11001.44, p.amount, 0.001)
        assertEquals("KZT", p.currency)
        assertEquals(23.20, p.origAmount!!, 0.001)
        assertEquals("USD", p.origCurrency)
        assertEquals(474.20, p.bankRate!!, 0.005)          // 11 001,44 / 23,20
        assertNull(p.alt)
        assertEquals(0.0, p.fee, 0.0)
    }

    @Test fun routedAsOperationNotReview() {
        val p0 = Classifier.classify(KASPI, "Kaspi.kz", "Kaspi Gold", text)!!
        val full = Classifier.spaces("Kaspi Gold\n$text")
        val hint = PushRouting.accountHint(full, listOf(gold), null)
        assertEquals("g", hint?.id)
        val d = PushRouting.decide(full, p0.resolve(hint?.currency), listOf(gold), null)
        assertTrue(d.toString(), d is PushRouting.Decision.Op)
        // и даже без предварительного выбора суммы решение по счёту не отправляет на проверку
        assertTrue(PushRouting.decide(full, p0, listOf(gold), null) is PushRouting.Decision.Op)
    }

    @Test fun unknownAccountUsesBalanceCurrency() {
        val p = Classifier.classify(KASPI, "Kaspi.kz", "Kaspi Gold", text)!!.resolve(null)
        assertEquals(11001.44, p.amount, 0.001)
        assertEquals("KZT", p.currency)
    }

    @Test fun usdAccountKeepsUsdCharge() {
        val p = Classifier.classify(KASPI, "Kaspi.kz", "Kaspi Gold", text)!!.resolve("USD")
        assertEquals(23.20, p.amount, 0.001)
        assertEquals("USD", p.currency)
        assertEquals(11001.44, p.origAmount!!, 0.001)
    }

    @Test fun otherAccountCurrencyLeftForReview() {
        val p0 = Classifier.classify(KASPI, "Kaspi.kz", "Kaspi Gold", text)!!
        val p = p0.resolve("RUB")
        assertEquals(p0, p)                                  // ничего не выдумываем
    }

    @Test fun chargeFirstOriginalInBrackets() {
        val p = Classifier.classify(KASPI, "Kaspi.kz", "Kaspi Gold", "Списание 14 230,00 ₸ (1 000,00 ฿) BIG C PATTAYA")!!.resolve("KZT")
        assertEquals(14230.0, p.amount, 0.001)
        assertEquals("KZT", p.currency)
        assertEquals(1000.0, p.origAmount!!, 0.001)
        assertEquals("THB", p.origCurrency)
        assertEquals(14.23, p.bankRate!!, 0.001)
    }

    @Test fun sameCurrencyInBracketsIsNotPair() {
        val p = Classifier.classify(KASPI, "Kaspi.kz", "Kaspi Gold", "Покупка 5 000 ₸ (500 ₸ бонусами) MAGNUM")!!
        assertNull(p.alt)
        assertEquals(5000.0, p.amount, 0.001)
    }

    @Test fun feeAndBalanceNotTakenAsCharge() {
        val p = Classifier.classify(KASPI, "Kaspi.kz", "Kaspi Gold",
            "Покупка 10,00 \$ (4 742,00 ₸) AMAZON, комиссия 150 ₸. Доступно: 20 000 ₸")!!.resolve("KZT")
        assertEquals(4742.0, p.amount, 0.001)
        assertEquals(150.0, p.fee, 0.001)
        assertEquals(20000.0, p.balance!!, 0.001)
        assertEquals(10.0, p.origAmount!!, 0.001)
    }

    @Test fun plainPurchaseUnchanged() {
        val p = Classifier.classify(KASPI, "Kaspi.kz", "Kaspi Gold", "Покупка 5 000 ₸ MAGNUM CASH&CARRY. Доступно 42 600 ₸")!!
        assertNull(p.alt)
        assertEquals(p, p.resolve("KZT"))
        assertEquals("", Fx.tag(p.resolve("KZT")))
    }

    @Test fun fxTagRoundTrip() {
        val p = Classifier.classify(KASPI, "Kaspi.kz", "Kaspi Gold", text)!!.resolve("KZT")
        val tag = Fx.tag(p)
        assertEquals("покупка 23,20 USD · курс 474,20", tag)
        val info = Fx.parse(Fx.join("возврат", tag))!!
        assertEquals(23.20, info.amount, 0.001)
        assertEquals("USD", info.currency)
        assertEquals(474.20, info.rate, 0.001)
        assertEquals("возврат", Fx.strip(Fx.join("возврат", tag)))
        assertEquals("", Fx.strip(tag))
        // служебная пометка не становится тегом-подкатегорией
        assertNull(com.kurmashev.moneta.data.TagsToSubs.tagOf("OPENAI", tag, com.kurmashev.moneta.data.Source.PUSH))
    }
}
