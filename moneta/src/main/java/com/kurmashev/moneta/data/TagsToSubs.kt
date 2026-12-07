package com.kurmashev.moneta.data

/**
 * Тег → подкатегория.
 *
 * Тег — «#Название» в тексте операции (комментарий, продавец, строка чека, уведомление) или тег из импорта
 * другого приложения (поле tags у операций с источником «импорт»). Операция в корневой категории переходит
 * в её подкатегорию с этим названием (без «#»); подкатегория создаётся, если её нет.
 *
 * Не трогается:
 *  - операция, у которой уже выбрана подкатегория (выбор владельца главнее);
 *  - служебные метки приложения в поле tags («возврат», «регулярный» и т. п.) — они не теги владельца;
 *  - «#123» и «ORDER#A1» — номер, а не тег: тег начинается с буквы и стоит в начале строки или после пробела;
 *  - текст комментария и поле tags — остаются как были, ничего не теряется.
 *
 * Новые записи (ввод, импорт, чек, уведомление) раскладываются автоматически. Уже сохранённые — только по команде
 * владельца (кнопка в «Категориях» и на странице категории): исторические записи сами не меняются.
 */
object TagsToSubs {
    private val HASHTAG = Regex("""(?:^|\s)#(\p{L}[\p{L}\p{N}_\-]*)""")
    /** Служебные метки, которые ставит само приложение */
    private val SYSTEM = setOf("возврат", "регулярный", "кешбэк", "комиссия")

    fun firstTag(tags: String) = tags.split(',', ';', '#').map { it.trim() }.firstOrNull { it.isNotEmpty() }

    /** Тег операции: сначала «#Название» в тексте, затем — тег из импорта */
    fun tagOf(comment: String, tags: String, source: String): String? {
        HASHTAG.find(comment)?.groupValues?.get(1)?.let { return clean(it) }
        HASHTAG.find(tags)?.groupValues?.get(1)?.let { t -> if (t.lowercase() !in SYSTEM) return clean(t) }
        if (source == Source.IMPORT) firstTag(tags)?.let { t -> if (t.lowercase() !in SYSTEM) return clean(t) }
        return null
    }

    private fun clean(t: String) = t.trim().trimEnd('-', '_').replace('_', ' ').replaceFirstChar { it.uppercase() }

    fun tagOf(o: OperationEntity) = tagOf(o.comment, o.tags, o.source)

    /**
     * Куда положить операцию: ID подкатегории по тегу или прежняя категория. cats — изменяемый список категорий
     * (новая подкатегория добавляется в него, чтобы в одной пачке не создать её дважды).
     */
    suspend fun target(dao: MonetaDao, categoryId: String, tag: String?, cats: MutableList<CategoryEntity>): String {
        if (tag.isNullOrBlank()) return categoryId
        val parent = cats.firstOrNull { it.id == categoryId } ?: return categoryId
        if (parent.parentId != null || parent.deleted) return categoryId          // уже подкатегория — выбор владельца
        if (tag.equals(parent.name, true)) return categoryId
        val sub = cats.firstOrNull { it.parentId == parent.id && !it.deleted && it.name.equals(tag, true) }
            ?: CategoryEntity(name = tag, type = parent.type, icon = parent.icon, color = parent.color, parentId = parent.id)
                .also { dao.upsertCategory(it); cats.add(it) }
        return sub.id
    }

    /** Новая операция → с подкатегорией по тегу (если есть) */
    suspend fun place(dao: MonetaDao, op: OperationEntity, cats: MutableList<CategoryEntity>? = null): OperationEntity {
        val tag = tagOf(op) ?: return op
        val list = cats ?: dao.categoriesOnce().toMutableList()
        val id = target(dao, op.categoryId, tag, list)
        return if (id == op.categoryId) op else op.copy(categoryId = id)
    }

    /** Сколько уже сохранённых операций можно разложить (для кнопки) */
    suspend fun pending(dao: MonetaDao, categoryId: String? = null): Int {
        val cats = dao.categoriesOnce().associateBy { it.id }
        return dao.operationsOnce().count { o ->
            (categoryId == null || o.categoryId == categoryId) && cats[o.categoryId]?.parentId == null &&
                tagOf(o)?.let { !it.equals(cats[o.categoryId]?.name, true) } == true
        }
    }

    /** Разложить уже сохранённые операции — только по команде владельца */
    suspend fun run(dao: MonetaDao, categoryId: String? = null): Int {
        val cats = dao.categoriesOnce().toMutableList()
        var n = 0
        for (o in dao.operationsOnce()) {
            if (categoryId != null && o.categoryId != categoryId) continue
            val id = target(dao, o.categoryId, tagOf(o), cats)
            if (id == o.categoryId) continue
            dao.upsertOperation(o.copy(categoryId = id, updatedAt = System.currentTimeMillis()))
            n++
        }
        return n
    }
}
