package com.kurmashev.moneta.knowledge

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert

/** Доступ к таблицам kn_* (ZENI 1.7). Финансовых таблиц не касается. */
@Dao
interface KnowledgeDao {
    // ---- продавцы ----
    @Query("SELECT * FROM kn_merchant WHERE id = :id") suspend fun merchant(id: String): KnMerchant?
    @Query("SELECT * FROM kn_merchant") suspend fun merchantsAll(): List<KnMerchant>
    @Upsert suspend fun upsertMerchant(m: KnMerchant)
    @Upsert suspend fun upsertMerchants(l: List<KnMerchant>)
    @Query("SELECT * FROM kn_merchant_alias WHERE norm = :norm AND deleted = 0") suspend fun merchantAliases(norm: String): List<KnMerchantAlias>
    @Query("SELECT * FROM kn_merchant_alias WHERE merchantId = :id") suspend fun aliasesOfMerchant(id: String): List<KnMerchantAlias>
    @Query("SELECT * FROM kn_merchant_alias") suspend fun merchantAliasesAll(): List<KnMerchantAlias>
    @Upsert suspend fun upsertMerchantAlias(a: KnMerchantAlias)
    @Upsert suspend fun upsertMerchantAliases(l: List<KnMerchantAlias>)

    // ---- товары ----
    @Query("SELECT * FROM kn_product WHERE id = :id") suspend fun product(id: String): KnProduct?
    @Query("SELECT * FROM kn_product") suspend fun productsAll(): List<KnProduct>
    @Query("SELECT * FROM kn_product WHERE barcode = :code AND deleted = 0") suspend fun productsByBarcode(code: String): List<KnProduct>
    @Query("SELECT * FROM kn_product WHERE article = :article AND deleted = 0") suspend fun productsByArticle(article: String): List<KnProduct>
    @Upsert suspend fun upsertProduct(p: KnProduct)
    @Upsert suspend fun upsertProducts(l: List<KnProduct>)
    @Query("SELECT * FROM kn_product_alias WHERE norm = :norm AND deleted = 0") suspend fun productAliases(norm: String): List<KnProductAlias>
    @Query("SELECT * FROM kn_product_alias WHERE productId = :id") suspend fun aliasesOfProduct(id: String): List<KnProductAlias>
    @Query("SELECT * FROM kn_product_alias") suspend fun productAliasesAll(): List<KnProductAlias>
    @Upsert suspend fun upsertProductAlias(a: KnProductAlias)
    @Upsert suspend fun upsertProductAliases(l: List<KnProductAlias>)

    // ---- товарные группы ----
    @Query("SELECT * FROM kn_taxon WHERE id = :id") suspend fun taxon(id: String): KnTaxon?
    @Query("SELECT * FROM kn_taxon") suspend fun taxaAll(): List<KnTaxon>
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertTaxaIfMissing(l: List<KnTaxon>)
    @Upsert suspend fun upsertTaxon(t: KnTaxon)
    @Upsert suspend fun upsertTaxa(l: List<KnTaxon>)

    // ---- правила ----
    @Query("SELECT * FROM kn_rule WHERE id = :id") suspend fun rule(id: String): KnRule?
    @Query("SELECT * FROM kn_rule") suspend fun rulesAll(): List<KnRule>
    // полное восстановление из копии: выученное о продавцах и товарах заменяется копией (группы и журнал остаются)
    @Query("DELETE FROM kn_merchant") suspend fun eraseMerchants()
    @Query("DELETE FROM kn_merchant_alias") suspend fun eraseMerchantAliases()
    @Query("DELETE FROM kn_product") suspend fun eraseProducts()
    @Query("DELETE FROM kn_product_alias") suspend fun eraseProductAliases()
    @Query("DELETE FROM kn_rule") suspend fun eraseRules()
    @Query("SELECT * FROM kn_rule WHERE deleted = 0 AND active = 1 AND confirmed = 1") suspend fun rulesApplicable(): List<KnRule>
    @Upsert suspend fun upsertRule(r: KnRule)
    @Upsert suspend fun upsertRules(l: List<KnRule>)

    // ---- журнал ----
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertLog(l: KnLog)
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertLogs(l: List<KnLog>)
    @Query("SELECT * FROM kn_log ORDER BY at DESC, rowid DESC LIMIT :limit") suspend fun logRecent(limit: Int): List<KnLog>
    @Query("SELECT * FROM kn_log WHERE entityId = :id ORDER BY at, rowid") suspend fun logOf(id: String): List<KnLog>

    // ---- счётчики (для центра знаний 1.8 и проверок) ----
    @Query("SELECT COUNT(*) FROM kn_product WHERE deleted = 0") suspend fun productCount(): Int
    @Query("SELECT COUNT(*) FROM kn_merchant WHERE deleted = 0") suspend fun merchantCount(): Int
    @Query("SELECT COUNT(*) FROM kn_rule WHERE deleted = 0") suspend fun ruleCount(): Int
}
