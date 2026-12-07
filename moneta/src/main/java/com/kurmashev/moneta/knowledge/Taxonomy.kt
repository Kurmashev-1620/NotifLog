package com.kurmashev.moneta.knowledge

/*
 * Объективная товарная классификация (ZENI-INTELLIGENCE.md §14.6). Начальное дерево — 10 групп, 65 узлов,
 * стабильные системные коды и русские названия. Глубина и число узлов не ограничены; новые узлы добавляет владелец
 * или предлагает Gemini (статус guess до подтверждения). Защита от циклов и дублей.
 * Финансовые категории из дерева не создаются.
 */
object Taxonomy {
    /** (код, название). Родитель — код без последней части */
    val SEED: List<Pair<String, String>> = listOf(
        "food" to "Продукты питания",
        "food.dairy" to "Молочные продукты и яйца", "food.meat" to "Мясо и птица", "food.fish" to "Рыба и морепродукты",
        "food.produce" to "Овощи и фрукты", "food.bakery" to "Хлеб и выпечка", "food.grocery" to "Бакалея", "food.sweets" to "Сладости и снеки",
        "drinks" to "Напитки",
        "drinks.water" to "Вода", "drinks.juice" to "Соки", "drinks.soft" to "Газированные напитки", "drinks.coffee_tea" to "Чай и кофе",
        "drinks.alcohol" to "Алкоголь",
        "cosmetics" to "Косметика и уход",
        "cosmetics.face" to "Уход за лицом", "cosmetics.face.sheet_mask" to "Тканевые маски", "cosmetics.body" to "Уход за телом",
        "cosmetics.hair" to "Уход за волосами", "cosmetics.makeup" to "Декоративная косметика", "cosmetics.perfume" to "Парфюмерия",
        "cosmetics.hygiene" to "Личная гигиена",
        "health" to "Здоровье",
        "health.medicine" to "Лекарства", "health.vitamins" to "Витамины и БАД", "health.medical" to "Медицинские изделия", "health.optics" to "Оптика",
        "electronics" to "Электроника",
        "electronics.phones" to "Телефоны и аксессуары", "electronics.computers" to "Компьютеры и периферия", "electronics.audio" to "Аудиотехника",
        "electronics.cables" to "Кабели и зарядные устройства", "electronics.components" to "Электронные компоненты",
        "electronics.appliances" to "Бытовая техника", "electronics.photo" to "Фото и видео",
        "clothing" to "Одежда и обувь",
        "clothing.clothes" to "Одежда", "clothing.shoes" to "Обувь", "clothing.accessories" to "Аксессуары", "clothing.fabric" to "Ткани",
        "clothing.sport" to "Спортивная одежда",
        "home" to "Дом и сад",
        "home.furniture" to "Мебель", "home.kitchen" to "Посуда и кухня", "home.decor" to "Декор", "home.textile" to "Домашний текстиль",
        "home.tools" to "Инструменты", "home.garden" to "Сад и огород",
        "household" to "Бытовая химия",
        "household.laundry" to "Стирка", "household.cleaning" to "Уборка", "household.dishes" to "Средства для посуды", "household.paper" to "Бумажные изделия",
        "kids" to "Детские товары",
        "kids.toys" to "Игрушки", "kids.food" to "Детское питание", "kids.diapers" to "Подгузники", "kids.clothes" to "Детская одежда",
        "services" to "Услуги",
        "services.transport" to "Транспорт", "services.food" to "Общепит", "services.telecom" to "Связь и интернет",
        "services.utilities" to "Коммунальные услуги", "services.travel" to "Путешествия и проживание", "services.beauty" to "Салоны красоты"
    )

    fun parentOf(code: String): String? = code.substringBeforeLast('.', "").ifEmpty { null }

    fun seedNodes(now: Long): List<KnTaxon> = SEED.mapIndexed { i, (code, name) ->
        KnTaxon(code, parentOf(code), name, null, builtin = true, status = KnStatus.USER, sort = i, updatedAt = now)
    }

    /** Встроенное дерево: добавляет только отсутствующие узлы (переименования и удаления владельца не трогаются) */
    suspend fun ensureSeed(kn: KnowledgeDao, now: Long = System.currentTimeMillis()) = kn.insertTaxaIfMissing(seedNodes(now))

    /** Цепочка предков, начиная с самого узла. Обрыв на цикле (повреждённые данные из копии) */
    fun ancestors(id: String?, byId: Map<String, KnTaxon>): List<KnTaxon> {
        val out = ArrayList<KnTaxon>(); val seen = HashSet<String>()
        var cur = id
        while (cur != null && seen.add(cur)) { val t = byId[cur] ?: break; out += t; cur = t.parentId }
        return out
    }

    fun depth(id: String, byId: Map<String, KnTaxon>) = ancestors(id, byId).size
    fun path(id: String?, byId: Map<String, KnTaxon>) = ancestors(id, byId).reversed().joinToString(" → ") { it.nameRu }

    /** Будет ли цикл, если узел id повесить под newParent */
    fun wouldCycle(id: String, newParent: String?, byId: Map<String, KnTaxon>): Boolean =
        newParent != null && (newParent == id || ancestors(newParent, byId).any { it.id == id })

    sealed class AddResult {
        data class Added(val node: KnTaxon) : AddResult()
        data class Duplicate(val existing: KnTaxon) : AddResult()
        data class Invalid(val reason: String) : AddResult()
    }

    /**
     * Новый узел. Дубль — такое же название (после нормализации) среди живых детей того же родителя.
     * status: user — создан владельцем; guess — предложен Gemini, ждёт подтверждения.
     */
    suspend fun add(repo: KnowledgeRepo, parentId: String?, nameRu: String, status: String = KnStatus.USER, actor: String = "user"): AddResult {
        val name = nameRu.trim()
        if (name.isEmpty()) return AddResult.Invalid("пустое название")
        val all = repo.kn.taxaAll().filter { !it.deleted }
        val byId = all.associateBy { it.id }
        if (parentId != null && parentId !in byId) return AddResult.Invalid("нет родительской группы $parentId")
        val n = KnText.norm(name)
        all.firstOrNull { it.parentId == parentId && KnText.norm(it.nameRu) == n }?.let { return AddResult.Duplicate(it) }
        var code = (parentId?.let { "$it." } ?: "") + "u" + java.util.UUID.randomUUID().toString().take(8)
        while (code in byId) code = (parentId?.let { "$it." } ?: "") + "u" + java.util.UUID.randomUUID().toString().take(8)
        val t = KnTaxon(code, parentId, name, null, builtin = false, status = status, sort = all.size, updatedAt = System.currentTimeMillis())
        repo.saveTaxon(null, t, actor)
        return AddResult.Added(t)
    }

    /** Перенести узел. Отказ, если получится цикл или под новым родителем уже есть такое же название */
    suspend fun move(repo: KnowledgeRepo, id: String, newParent: String?): String? {
        val all = repo.kn.taxaAll().filter { !it.deleted }; val byId = all.associateBy { it.id }
        val t = byId[id] ?: return "нет узла $id"
        if (newParent != null && newParent !in byId) return "нет группы $newParent"
        if (wouldCycle(id, newParent, byId)) return "получится цикл: группа не может стать частью самой себя"
        if (all.any { it.id != id && it.parentId == newParent && KnText.norm(it.nameRu) == KnText.norm(t.nameRu) }) return "в этой группе уже есть «${t.nameRu}»"
        repo.saveTaxon(t, t.copy(parentId = newParent, updatedAt = System.currentTimeMillis()), "user")
        return null
    }
}
