package com.kurmashev.moneta.knowledge

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/*
 * ZENI 1.7 — Knowledge Engine Core. База знаний о продавцах и товарах (ZENI-INTELLIGENCE.md, разделы 1, 14).
 * Хранится отдельно от финансовых данных: таблицы kn_* ни на что в операциях, счетах и чеках не ссылаются внешними ключами
 * и ничего в них не меняют. Неизвестное — null (не пустая строка и не выдуманное значение).
 * Удаление мягкое (deleted), каждое изменение пишется в kn_log.
 * Статус сведения ([KnStatus]) — откуда оно: напечатано в чеке / подтверждено владельцем / найдено в интернете / предположение.
 */

object KnStatus {
    const val GUESS = "guess"                    // предположение нейросети
    const val WEB = "web"                        // найдено в интернете (источник — в sourcesJson)
    const val PRINTED = "printed"                // напечатано в документе
    const val USER = "user_confirmed"            // подтверждено владельцем
    const val AMBIGUOUS = "ambiguous"            // неоднозначное совпадение — ждёт решения

    /** Старшинство: подтверждение владельца не перезаписывается ни печатным, ни найденным, ни предположением */
    fun rank(s: String?): Int = when (s) { USER -> 4; PRINTED -> 3; WEB -> 2; GUESS -> 1; else -> 0 }
    fun label(s: String?): String = when (s) {
        USER -> "подтверждено вами"; PRINTED -> "напечатано в чеке"; WEB -> "найдено в интернете"
        GUESS -> "предположение"; AMBIGUOUS -> "требует подтверждения"; else -> "не указано"
    }
}

@Entity(tableName = "kn_merchant", indices = [Index("norm"), Index("chainId"), Index("parentId")])
data class KnMerchant(
    @PrimaryKey val id: String,              // m-… (совместим с листом «Продавцы»)
    val name: String,                        // как написано впервые
    val norm: String,                        // нормализованное (Merchants.norm)
    val legalName: String? = null,
    val businessType: String? = null,
    val country: String? = null,
    val city: String? = null,
    val address: String? = null,
    val website: String? = null,
    val chainId: String? = null,             // торговая сеть (id другого kn_merchant), если известна
    val parentId: String? = null,            // филиал: id основного профиля
    val assortmentJson: String = "[]",       // известные товарные группы (коды kn_taxon)
    val status: String = KnStatus.GUESS,
    val sourcesJson: String = "[]",          // [{src, ref, at}]
    val factsJson: String = "{}",            // поле → {status, src, at}
    val firstSeen: Long = 0,
    val updatedAt: Long = 0,
    val lastResearch: Long? = null,
    val deleted: Boolean = false
)

/** Написание продавца. Одно написание может принадлежать разным продавцам (одинаковое название — не основание объединять). */
@Entity(tableName = "kn_merchant_alias", primaryKeys = ["norm", "merchantId"], indices = [Index("merchantId")])
data class KnMerchantAlias(
    val norm: String,
    val merchantId: String,
    val alias: String,
    val source: String = KnStatus.PRINTED,
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
    val deleted: Boolean = false
)

@Entity(tableName = "kn_product", indices = [Index("norm"), Index("barcode"), Index("brand"), Index("taxonId")])
data class KnProduct(
    @PrimaryKey val id: String,              // p-… (UUID, не хэш имени)
    val rawName: String,                     // исходная строка чека (или название, если строки нет — у старых чеков)
    val norm: String,
    val nameUser: String? = null,            // название на языке владельца
    val brand: String? = null,
    val model: String? = null,
    val article: String? = null,
    val articleScope: String? = null,        // в пределах чего уникален артикул: бренд или id продавца
    val barcode: String? = null,
    val productType: String? = null,
    val purpose: String? = null,
    val taxonId: String? = null,
    val variant: String? = null,
    val massG: Double? = null,
    val volumeMl: Double? = null,
    val packCount: Int? = null,
    val packSize: String? = null,
    val unit: String? = null,
    val status: String = KnStatus.GUESS,
    val sourcesJson: String = "[]",
    val factsJson: String = "{}",
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
    val deleted: Boolean = false
)

/** Написание товара; merchantId = "" — без привязки к продавцу */
@Entity(tableName = "kn_product_alias", primaryKeys = ["norm", "merchantId", "productId"], indices = [Index("productId")])
data class KnProductAlias(
    val norm: String,
    val merchantId: String,
    val productId: String,
    val alias: String,
    val source: String = KnStatus.PRINTED,
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
    val deleted: Boolean = false
)

/** Узел товарного дерева. id — стабильный системный код («cosmetics.face»), не зависит от языка */
@Entity(tableName = "kn_taxon", indices = [Index("parentId")])
data class KnTaxon(
    @PrimaryKey val id: String,
    val parentId: String? = null,
    val nameRu: String,
    val nameEn: String? = null,
    val builtin: Boolean = false,
    val status: String = KnStatus.USER,      // встроенные и созданные владельцем; предложенные Gemini — guess до подтверждения
    val sort: Int = 0,
    val updatedAt: Long = 0,
    val deleted: Boolean = false
)

object RuleScope {
    const val PRODUCT = "PRODUCT"                // конкретный товар
    const val MERCHANT_TYPE = "MERCHANT_TYPE"    // продавец + тип товара
    const val PRODUCT_TYPE = "PRODUCT_TYPE"      // тип товара
    const val TAXON = "TAXON"                    // товарная группа (и все её подгруппы)
    const val MERCHANT_ALL = "MERCHANT_ALL"      // все покупки у продавца — только явным выбором
    val ALL = listOf(PRODUCT, MERCHANT_TYPE, PRODUCT_TYPE, TAXON, MERCHANT_ALL)
    fun basePriority(s: String) = when (s) { PRODUCT -> 100; MERCHANT_TYPE -> 80; PRODUCT_TYPE -> 60; TAXON -> 40; MERCHANT_ALL -> 20; else -> 0 }
    fun label(s: String) = when (s) {
        PRODUCT -> "этот товар"; MERCHANT_TYPE -> "этот тип товара у продавца"; PRODUCT_TYPE -> "тип товара"
        TAXON -> "товарная группа"; MERCHANT_ALL -> "все покупки у продавца"; else -> s
    }
}

/** Правило владельца: условие → финансовая категория (и подкатегория). Действует только на будущие покупки. */
@Entity(tableName = "kn_rule", indices = [Index("scope"), Index("productId"), Index("merchantId"), Index("taxonId")])
data class KnRule(
    @PrimaryKey val id: String,              // r-…
    val scope: String,
    val productId: String? = null,
    val productType: String? = null,
    val taxonId: String? = null,
    val merchantId: String? = null,
    val categoryId: String,
    val subcategoryId: String? = null,
    val priority: Int = 0,
    val active: Boolean = true,
    val confirmed: Boolean = false,          // неподтверждённые правила не применяются
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
    val note: String = "",
    val deleted: Boolean = false
)

/** Журнал изменений базы знаний */
@Entity(tableName = "kn_log", indices = [Index("entityId"), Index("at")])
data class KnLog(
    @PrimaryKey val id: String,
    val at: Long,
    val entity: String,                      // merchant | merchant_alias | product | product_alias | taxon | rule
    val entityId: String,
    val action: String,                      // create | update | confirm | disable | enable | delete | restore | merge_skip
    val beforeJson: String? = null,
    val afterJson: String? = null,
    val actor: String = "system"             // user | gemini | web | system | backup
)
