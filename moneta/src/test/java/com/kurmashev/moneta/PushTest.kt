package com.kurmashev.moneta

import com.kurmashev.moneta.data.CategoryEntity
import com.kurmashev.moneta.data.OpType
import com.kurmashev.moneta.push.Classifier
import com.kurmashev.moneta.push.PushProcessor
import com.kurmashev.moneta.push.TxType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PushTest {
    private val KASPI = "kz.kaspi.mobile"

    @Test fun kaspiPurchase() {
        val p = Classifier.classify(KASPI, "Kaspi.kz", "Kaspi Gold", "Покупка 5 000 ₸ MAGNUM CASH&CARRY. Доступно 42 600 ₸")!!
        assertEquals(TxType.EXPENSE, p.type)
        assertEquals(5000.0, p.amount, 0.001)
        assertEquals("KZT", p.currency)
        assertTrue(p.confident)
        assertEquals("cart", PushProcessor.guessKey("Kaspi Gold Покупка 5 000 ₸ MAGNUM CASH&CARRY", OpType.EXPENSE))
    }

    @Test fun salaryAndIncomingTransfer() {
        val s = Classifier.classify(KASPI, "Kaspi.kz", "Kaspi Gold", "Зачисление зарплаты 300 000 ₸")!!
        assertEquals(TxType.INCOME, s.type)
        assertTrue(s.confident)
        assertEquals("salary", PushProcessor.guessKey("Зачисление зарплаты 300 000 ₸", OpType.INCOME))

        val t = Classifier.classify(KASPI, "Kaspi.kz", "Перевод", "Вам поступил перевод 10 000 ₸ от Иван И.")!!
        assertEquals(TxType.INCOME, t.type)
        assertEquals(10000.0, t.amount, 0.001)
    }

    @Test fun categoryGuessAndPick() {
        assertEquals("taxi", PushProcessor.guessKey("Yandex Go 1 200 ₸", OpType.EXPENSE))
        assertEquals("wifi", PushProcessor.guessKey("Оплата Beeline 2 500 ₸", OpType.EXPENSE))
        assertEquals(null, PushProcessor.guessKey("Покупка 900 ₸ ИП Иванов", OpType.EXPENSE))
        val cats = listOf(
            CategoryEntity(id = "1", name = "Продукты", type = OpType.EXPENSE, icon = "cart", color = 0),
            CategoryEntity(id = "2", name = "Другое", type = OpType.EXPENSE, icon = "other", color = 0)
        )
        assertEquals("1", PushProcessor.pickCategory(cats, OpType.EXPENSE, "cart")!!.id)
        assertEquals("2", PushProcessor.pickCategory(cats, OpType.EXPENSE, null)!!.id)
    }

    @Test fun sourceKeys() {
        assertEquals("sms:dbbl", PushProcessor.sourceKey("com.google.android.apps.messaging", "DBBL"))
        assertEquals(KASPI, PushProcessor.sourceKey(KASPI, "Kaspi Gold"))
        assertEquals("SMS: 900", PushProcessor.sourceName("com.android.mms", "Сообщения", "900"))
    }
}
