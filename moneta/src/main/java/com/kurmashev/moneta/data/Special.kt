package com.kurmashev.moneta.data

/** Служебные категории и счета, которые создаются по необходимости */
object Special {
    /** Найти категорию по одному из названий или создать */
    suspend fun category(dao: MonetaDao, type: String, name: String, icon: String, color: Long, aliases: List<String> = emptyList()): CategoryEntity {
        val cats = dao.categoriesOnce()
        val names = (aliases + name).map { it.lowercase() }
        cats.firstOrNull { it.type == type && it.name.trim().lowercase() in names }?.let { return it }
        val c = CategoryEntity(name = name, type = type, icon = icon, color = color, sort = (cats.maxOfOrNull { it.sort } ?: 0) + 1)
        dao.upsertCategory(c)
        return c
    }

    suspend fun fees(dao: MonetaDao) = category(dao, OpType.EXPENSE, "Комиссии", "fee", 0xFF9AA5A0, listOf("комиссия", "комиссии банка"))
    suspend fun cashback(dao: MonetaDao) = category(dao, OpType.INCOME, "Кешбэк", "refund", 0xFF4FBF8A, listOf("кэшбэк", "cashback", "бонусы"))

    /** Счёт наличных в нужной валюте (кошелёк) — или создаём «Наличные ₸» */
    suspend fun cash(dao: MonetaDao, currency: String): AccountEntity {
        val accs = dao.accountsOnce().filter { it.currency == currency }
        accs.firstOrNull { IconLook.roleOf(it.icon) == "wallet" || it.name.lowercase().let { n -> "налич" in n || "кошел" in n || "cash" in n } }?.let { return it }
        val a = AccountEntity(name = "Наличные ${symbol(currency)}", currency = currency, icon = "wallet")
        dao.upsertAccount(a)
        return a
    }
}
