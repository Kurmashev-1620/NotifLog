package com.kurmashev.moneta

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.kurmashev.moneta.data.ReceiptEntity
import com.kurmashev.moneta.data.ReceiptStatus
import com.kurmashev.moneta.knowledge.*
import com.kurmashev.moneta.receipt.ReceiptAi
import com.kurmashev.moneta.receipt.ReceiptItem
import com.kurmashev.moneta.ui.CollectionData
import com.kurmashev.moneta.ui.CollectionList
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Вылет «Коллекции» на телефоне: товары без цены и товары с ценой сортировались вместе, и сравнение Long с Integer
 * роняло приложение. Тест открывает сам экран на таких данных и на неудобных чеках.
 */
@RunWith(RobolectricTestRunner::class)
// Простое приложение без фоновой работы MonetaApp (синхронизация, очередь чеков): иначе Compose в тесте не «успокаивается»
// Экран размером с телефон: список ленивый, строки за краем не строятся
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w411dp-h891dp")
class CollectionScreenTest {
    @get:Rule val compose = createComposeRule()

    private val now = System.currentTimeMillis()
    private val withPrice = KnProduct("p-1", "МОЛОКО 1Л", "молоко 1l", volumeMl = 1000.0, status = KnStatus.USER, createdAt = now)
    private val noPrice = KnProduct("p-2", "ХЛЕБ", "хлеб")                       // в базе знаний есть, в чеках не связан
    private val deleted = KnProduct("p-3", "СТАРОЕ", "старое", deleted = true)
    private fun receipt(id: String, store: String, json: String, status: String = ReceiptStatus.CONFIRMED) =
        ReceiptEntity(id = id, date = now - 86_400_000L, store = store, total = 600.0, currency = "KZT", accountId = "a",
            imagePath = "", itemsJson = json, status = status)
    private val receipts = listOf(
        receipt("r1", "Small", ReceiptAi.itemsToJson(listOf(ReceiptItem("МОЛОКО", 1.0, 600.0, 600.0, "Еда", productId = "p-1")))),
        receipt("r2", "Magnum", "{не json"),                                          // повреждённые позиции
        receipt("r3", "", "[]"),                                                       // чек без магазина
        receipt("r4", "Magnum", ReceiptAi.itemsToJson(listOf(ReceiptItem("X", 0.0, 0.0, 0.0, "Еда", productId = "p-404"))))
    )
    private val data = CollectionData(listOf(withPrice, noPrice, deleted), emptyList(), emptyList(), emptyList(), emptyList(),
        emptyList(), receipts, emptyList())

    @Test fun productRows_mixedWithAndWithoutPrice_noCrash_pricedFirst() {
        val rows = ZeniCollection.productRows(data.products, data.receipts, now)
        assertEquals(listOf("p-1", "p-2"), rows.map { it.product.id })
        assertNull(rows[1].last)
    }

    @Test fun screen_opens_showsProducts_thenStores() {
        compose.setContent { CollectionList(data, onBack = {}, onProduct = {}, onStore = {}) }
        compose.onNodeWithText("Товаров: 2").assertExists()
        compose.onNodeWithText("ХЛЕБ").assertExists()
        compose.onNodeWithText("Магазины").performClick()
        compose.onNodeWithText("Магазинов с чеками: 2").assertExists()
        assertEquals(1, compose.onAllNodesWithText("Small").fetchSemanticsNodes().size)
    }

    @Test fun screen_loading_thenEmpty_noCrash() {
        val state = mutableStateOf<CollectionData?>(null)
        compose.setContent { CollectionList(state.value, onBack = {}, onProduct = {}, onStore = {}) }
        compose.onNodeWithText("Загружаю…").assertExists()
        state.value = CollectionData(emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList())
        compose.waitForIdle()
        compose.onNodeWithText("Товары появятся после сохранения чеков с позициями.").assertExists()
    }

    @Test fun cards_onOddData_noCrash() {
        ZeniCollection.productCard(noPrice, data.products, receipts, emptyList(), emptyList(), emptyList(), emptyList())
        ZeniCollection.storeCard("magnum", receipts, emptyList(), emptyList(), data.products, emptyList(), emptyList(), emptyList(), emptyList())
        ZeniCollection.storeCard("нет такого", receipts, emptyList(), emptyList(), data.products, emptyList(), emptyList(), emptyList(), emptyList())
    }
}
