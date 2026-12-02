package com.kurmashev.moneta.data

/**
 * Теги из импорта другого приложения → подкатегории.
 * Операция с тегом «Такси» в категории «Транспорт» переезжает в подкатегорию «Транспорт › Такси»
 * (создаётся, если её нет). Тег в операции остаётся — ничего не теряется.
 */
object TagsToSubs {
    fun firstTag(tags: String) = tags.split(',', ';', '#').map { it.trim() }.firstOrNull { it.isNotEmpty() }

    suspend fun pending(dao: MonetaDao): Int {
        val cats = dao.categoriesOnce().associateBy { it.id }
        return dao.operationsOnce().count { o -> firstTag(o.tags) != null && cats[o.categoryId]?.parentId == null }
    }

    suspend fun run(dao: MonetaDao): Int {
        val cats = dao.categoriesOnce().toMutableList()
        var n = 0
        for (o in dao.operationsOnce()) {
            val tag = firstTag(o.tags) ?: continue
            val parent = cats.firstOrNull { it.id == o.categoryId } ?: continue
            if (parent.parentId != null) continue // уже в подкатегории
            if (tag.equals(parent.name, true)) continue
            val sub = cats.firstOrNull { it.parentId == parent.id && it.name.equals(tag, true) }
                ?: CategoryEntity(name = tag.replaceFirstChar { it.uppercase() }, type = parent.type, icon = parent.icon,
                    color = parent.color, parentId = parent.id).also { dao.upsertCategory(it); cats.add(it) }
            dao.upsertOperation(o.copy(categoryId = sub.id, updatedAt = System.currentTimeMillis()))
            n++
        }
        return n
    }
}
