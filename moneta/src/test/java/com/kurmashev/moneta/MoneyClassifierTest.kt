package com.kurmashev.moneta

import com.kurmashev.moneta.data.AccountEntity
import com.kurmashev.moneta.push.Classifier
import com.kurmashev.moneta.push.Parsed
import com.kurmashev.moneta.push.PushRouting
import com.kurmashev.moneta.push.TxKind
import com.kurmashev.moneta.push.TxType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Аудит 31.12.2026, разбор уведомлений: отказы, непроведённые платежи, отмены, номер карты рядом с суммой. Тексты вымышленные. */
class MoneyClassifierTest {
    private val gold = AccountEntity(id = "g", name = "Kaspi Gold", currency = "KZT")
    private fun k(text: String): Parsed = Classifier.classify("kz.kaspi.mobile", "Kaspi.kz", "Kaspi Gold", text, 1)!!
    private fun route(text: String) = PushRouting.decide("Kaspi Gold\n$text", k(text), listOf(gold), null)

    @Test fun declined_isNeverOperation() {
        listOf("Отказ: недостаточно средств. Покупка 5 000 ₸ MAGNUM", "Покупка 5 000 ₸ MAGNUM отклонена", "Операция отклонена. Оплата 5 000 ₸",
            "Payment 5 000 ₸ declined").forEach { s ->
            assertTrue(s, k(s).declined); assertFalse(s, k(s).confident)
            val d = route(s)
            assertTrue("$s → $d", d is PushRouting.Decision.Review && d.reason == PushRouting.DECLINED_REASON && d.account?.id == "g")
        }
    }

    @Test fun pendingOrFailed_goesToReview() {
        listOf("Покупка 5 000 ₸ MAGNUM в обработке", "Оплата 5 000 ₸ не прошла", "Payment 5 000 ₸ failed", "Платёж 5 000 ₸ ожидает подтверждения").forEach { s ->
            val d = route(s)
            assertTrue("$s → $d", d is PushRouting.Decision.Review && d.reason == PushRouting.PENDING_REASON)
        }
    }

    @Test fun cancelledPurchase_isRefund_withMerchantOfPurchase() {
        listOf("Отмена покупки 5 000 ₸ MAGNUM", "Покупка 5 000 ₸ MAGNUM отменена", "Отмена операции 5 000 ₸ MAGNUM").forEach { s ->
            val p = k(s)
            assertEquals(s, TxKind.REFUND, p.kind); assertEquals(s, TxType.INCOME, p.type); assertTrue(s, p.cancelled)
            assertEquals(s, "MAGNUM", p.merchant); assertEquals(s, 5000.0, p.amount, 0.001)
        }
    }

    @Test fun genuinePurchases_stayOperations() {
        listOf("Покупка 5 000 ₸ MAGNUM. Доступно 42 600 ₸", "Покупка 5 000 ₸ MAGNUM\nДля отмены позвоните в банк\nДоступно 42 600 ₸",
            "Покупка 5 000 ₸ OTKAZNIK CAFE. Доступно 42 600 ₸", "Оплата прошла успешно 5 000 ₸. Доступно 42 600 ₸").forEach { s ->
            val p = k(s)
            assertFalse(s, p.declined || p.pending || p.cancelled)
            assertTrue("$s → ${route(s)}", route(s) is PushRouting.Decision.Op)
            assertEquals(s, 5000.0, p.amount, 0.001)
        }
    }

    @Test fun cardNumberIsNotGluedToAmount() {
        assertEquals(500.0, k("Карта *1234 500 ₸ MAGNUM покупка").amount, 0.001)
        assertEquals(500.0, k("Покупка VISA1234 500р MAGNIT").amount, 0.001)
        assertEquals(500.0, k("Покупка **234 500 ₸ MAGNUM").amount, 0.001)
        // обычные суммы читаются как раньше
        assertEquals(12500.0, k("Покупка *1234 12 500 ₸ MAGNUM").amount, 0.001)
        assertEquals(234500.0, k("Покупка 234 500 ₸ TECHNODOM").amount, 0.001)
        assertEquals(1234567.89, k("Покупка 1 234 567,89 ₸ TECHNODOM").amount, 0.001)
        assertEquals(500.0, k("Покупка 2*500 ₸ MAGNUM").amount, 0.001)
    }

    @Test fun accountAmount_otherCurrencyNeedsRealCharge() {
        assertEquals(5000.0, PushRouting.accountAmount("KZT", "KZT", 5000.0, null)!!, 0.0)
        assertEquals(5000.0, PushRouting.accountAmount("", "KZT", 5000.0, null)!!, 0.0)
        assertNull("23,20 $ не становятся 23,20 ₸", PushRouting.accountAmount("USD", "KZT", 23.2, null))
        assertEquals(11001.0, PushRouting.accountAmount("USD", "KZT", 23.2, 11001.0)!!, 0.0)
        assertNull(PushRouting.accountAmount("KZT", "KZT", 0.0, null))
        assertNotNull(PushRouting.accountAmount("USD", "USD", 23.2, null))
    }
}
