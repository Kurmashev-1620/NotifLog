package com.kurmashev.moneta

import com.kurmashev.moneta.data.CategoryEntity
import com.kurmashev.moneta.data.OpType
import com.kurmashev.moneta.google.CatMatch
import org.junit.Assert.*
import org.junit.Test

/** Одинаковые подкатегории у разных родителей при чтении из таблицы (задача владельца 28.12.2026) */
class CatMatchTest {
    private val E = OpType.EXPENSE
    private val health = CategoryEntity("h", "Здоровье", E, "health", 0xFFE57373)
    private val food = CategoryEntity("f", "Продукты", E, "cart", 0xFF81C784)
    private val transport = CategoryEntity("t", "Транспорт", E, "car", 0xFF64B5F6)
    private val sevenHealth = CategoryEntity("h7", "7-Eleven", E, "health", 0xFFE57373, parentId = "h")
    private val sevenFood = CategoryEntity("f7", "7-Eleven", E, "cart", 0xFF81C784, parentId = "f")
    private val taxiTop = CategoryEntity("taxi", "Такси", E, "taxi", 0xFFFFD54F)
    private val taxiSub = CategoryEntity("ttaxi", "Такси", E, "car", 0xFF64B5F6, parentId = "t")
    private val all = listOf(health, food, transport, sevenHealth, sevenFood, taxiTop, taxiSub)
    private var made = 0
    private val newTop: (String) -> CategoryEntity = { n -> made++; CategoryEntity("new$made", n, E, "other", 0xFF9AA5A0) }

    private fun pick(cats: List<CategoryEntity>, h: String, q: String, current: CategoryEntity? = null) =
        CatMatch.resolve(cats, E, h, q, current, newTop)

    @Test fun sameName_differentParents_pickedByRootColumn_anyOrder() {
        listOf(all, all.reversed(), all.shuffled(java.util.Random(3))).forEach { cats ->
            assertEquals("h7", pick(cats, "7-Eleven", "Здоровье").cat.id)
            assertEquals("f7", pick(cats, "7-Eleven", "Продукты").cat.id)
            assertTrue(pick(cats, "7-Eleven", "здоровье ").created.isEmpty())        // регистр и пробелы не мешают
        }
    }

    @Test fun topLevel_vs_subcategory() {
        assertEquals("taxi", pick(all.reversed(), "Такси", "Такси").cat.id)
        assertEquals("ttaxi", pick(all, "Такси", "Транспорт").cat.id)
    }

    @Test fun editingAmount_keepsCategory() {
        // строку Здоровье › 7-Eleven поправили в таблице (сумма/комментарий): Q тот же или пуст — категория прежняя,
        // даже если Продукты › 7-Eleven стоит в списке раньше
        val cats = listOf(food, sevenFood, health, sevenHealth)
        assertEquals("h7", pick(cats, "7-Eleven", "Здоровье", current = sevenHealth).cat.id)
        assertEquals("h7", pick(cats, "7-Eleven", "", current = sevenHealth).cat.id)
        // в таблице сменили основную категорию — операция переезжает (это правка владельца)
        assertEquals("f7", pick(cats, "7-Eleven", "Продукты", current = sevenHealth).cat.id)
    }

    @Test fun emptyRoot_oldBehaviour() {
        assertEquals("h7", pick(listOf(health, sevenHealth, food, sevenFood), "7-Eleven", "").cat.id)
        val p = pick(all, "Кино", "")
        assertEquals("Кино", p.cat.name); assertNull(p.cat.parentId); assertEquals(listOf(p.cat), p.created)
        assertEquals("Другое", pick(all, "", "").cat.name)
    }

    @Test fun missingSub_createdUnderParent_noDuplicateNextTime() {
        val p = pick(all, "Mother Supermarket", "Продукты")
        assertEquals(1, p.created.size)
        assertEquals("f", p.cat.parentId); assertEquals(food.icon, p.cat.icon); assertEquals(food.color, p.cat.color)
        val again = pick(all + p.created, "Mother Supermarket", "Продукты")
        assertEquals(p.cat.id, again.cat.id); assertTrue(again.created.isEmpty())
    }

    @Test fun missingParent_createdThenSub() {
        val p = pick(all, "Smiling Buffalo Krabi", "Кафе")
        assertEquals(2, p.created.size)
        val parent = p.created[0]
        assertEquals("Кафе", parent.name); assertNull(parent.parentId)
        assertEquals(parent.id, p.cat.parentId); assertEquals("Smiling Buffalo Krabi", p.cat.name)
        val again = pick(all + p.created, "Smiling Buffalo Krabi", "Кафе")
        assertEquals(p.cat.id, again.cat.id); assertTrue(again.created.isEmpty())
    }

    @Test fun otherType_notMixed() {
        val salary = CategoryEntity("s", "7-Eleven", OpType.INCOME, "work", 0xFF000000)
        assertEquals("h7", pick(listOf(salary) + all, "7-Eleven", "Здоровье").cat.id)
    }

    @Test fun categoriesSheet_sameNameUnderDifferentParents_allImported() {
        // эмуляция импорта листа «Категории»: стандартный набор новой установки + строки листа
        val seed = listOf(CategoryEntity("seed-f", "Продукты", E, "cart", 0), CategoryEntity("seed-h", "Здоровье", E, "health", 0))
        val cats = seed.toMutableList()
        val sheetParent = HashMap<String, String>()
        fun parentOf(c: CategoryEntity) = sheetParent[c.id] ?: c.parentId?.let { pid -> cats.firstOrNull { it.id == pid }?.name } ?: ""
        val rows = listOf(
            listOf("f", "Продукты", ""), listOf("h", "Здоровье", ""),
            listOf("h7", "7-Eleven", "Здоровье"), listOf("f7", "7-Eleven", "Продукты"), listOf("x7", "7-Eleven", "Продукты"))
        val imported = ArrayList<String>()
        for ((id, name, parent) in rows) {
            if (CatMatch.sheetDuplicate(cats, ::parentOf, id, E, name, parent)) continue
            val c = CategoryEntity(id, name, E, "other", 0); cats += c; sheetParent[id] = parent; imported += id
        }
        // стандартный набор не задвоился; оба 7-Eleven с разными родителями — импортированы; третий (дубль Продуктов) — нет
        assertEquals(listOf("h7", "f7"), imported)
        assertTrue(CatMatch.sheetDuplicate(cats, ::parentOf, "f7", E, "что угодно", ""))     // тот же ID
    }

    @Test fun rootName() {
        val byId = all.associateBy { it.id }
        assertEquals("Здоровье", CatMatch.rootName(sevenHealth, byId))
        assertEquals("Такси", CatMatch.rootName(taxiTop, byId))
    }
}
