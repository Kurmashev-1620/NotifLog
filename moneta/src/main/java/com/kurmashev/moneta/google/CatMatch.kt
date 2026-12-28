package com.kurmashev.moneta.google

import com.kurmashev.moneta.data.CategoryEntity

/**
 * Категория для строки листа «Операции» и дубли при импорте листа «Категории» (задача владельца 28.12.2026).
 *
 * Одинаковые подкатегории у разных родителей заведены намеренно (Здоровье › 7-Eleven и Продукты › 7-Eleven), поэтому
 * ищем по тройке: тип + название (столбец H) + основная категория (столбец Q «Категория (верхний уровень)»).
 * Чистая логика без Android — покрыта юнит-тестами (CatMatchTest). Существующие категории не объединяются и не меняются:
 * функция только выбирает или говорит, что создать.
 */
object CatMatch {

    /** cat — выбранная категория; created — что создать перед этим (родителя и/или подкатегорию), по порядку */
    data class Pick(val cat: CategoryEntity, val created: List<CategoryEntity>)

    private fun same(a: String, b: String) = a.trim().equals(b.trim(), ignoreCase = true)

    /** Основная категория: у подкатегории — название родителя, у верхней — своё */
    fun rootName(c: CategoryEntity, byId: Map<String, CategoryEntity>): String =
        c.parentId?.let { byId[it]?.name } ?: c.name

    /**
     * @param name столбец H; @param root столбец Q (пусто — старые таблицы и ручные строки: прежний поиск по названию);
     * @param current нынешняя категория операции (для правки уже существующей строки); null — новая строка;
     * @param newTop как создать недостающую верхнюю категорию (иконка и цвет по правилам синхронизации)
     */
    fun resolve(cats: List<CategoryEntity>, type: String, name: String, root: String, current: CategoryEntity?,
                newTop: (String) -> CategoryEntity): Pick {
        val n = name.trim().ifEmpty { "Другое" }
        val q = root.trim()
        val byId = cats.associateBy { it.id }
        // правка существующей операции: название то же, основная пуста или та же — категорию не трогаем (Проблема 2)
        if (current != null && current.type == type && same(current.name, n) && (q.isEmpty() || same(rootName(current, byId), q)))
            return Pick(current, emptyList())
        val typed = cats.filter { it.type == type }
        // старые таблицы без столбца Q — как раньше: первая с таким названием
        if (q.isEmpty()) return typed.firstOrNull { same(it.name, n) }?.let { Pick(it, emptyList()) }
            ?: newTop(n).let { Pick(it, listOf(it)) }
        // Q совпадает с H — это верхняя категория
        if (same(q, n)) return typed.firstOrNull { it.parentId == null && same(it.name, n) }?.let { Pick(it, emptyList()) }
            ?: newTop(n).let { Pick(it, listOf(it)) }
        // подкатегория у родителя Q; родителя нет — создаём его верхней категорией
        val parent = typed.firstOrNull { it.parentId == null && same(it.name, q) }
        val created = ArrayList<CategoryEntity>()
        val p = parent ?: newTop(q).also { created += it }
        typed.firstOrNull { it.parentId == p.id && same(it.name, n) }?.let { return Pick(it, created) }
        val child = CategoryEntity(name = n, type = type, icon = p.icon, color = p.color, parentId = p.id)
        created += child
        return Pick(child, created)
    }

    /**
     * Импорт листа «Категории»: дубль — тот же ID или тот же тип + название + родитель (столбец F).
     * parentNameOf — название родителя уже известной категории ("" — верхняя); для импортированных в этом же проходе
     * родитель ещё не проставлен, поэтому его название берётся из листа.
     */
    fun sheetDuplicate(cats: List<CategoryEntity>, parentNameOf: (CategoryEntity) -> String,
                       id: String, type: String, name: String, parentName: String): Boolean =
        cats.any { it.id == id || (it.type == type && same(it.name, name) && same(parentNameOf(it), parentName)) }
}
