package com.kurmashev.moneta.receipt

import com.kurmashev.moneta.MonetaApp
import com.kurmashev.moneta.data.CategoryEntity
import com.kurmashev.moneta.data.OperationEntity
import com.kurmashev.moneta.knowledge.MerchantIdentity
import com.kurmashev.moneta.knowledge.ReceiptMerchant

/*
 * ZENI 1.7.1 (MERCHANT-013): смена продавца у сохранённого чека.
 * Меняется продавец в чеке (и профиль/написания в базе знаний — по выбору владельца). Записи в учёте меняются только по
 * отдельному выбору и только в одном: автоматическая подкатегория прежнего продавца → подкатегория нового.
 * Суммы, остатки, даты, счета и выбранные вручную категории не меняются. Листы «Продавцы» и «Позиции» строятся из чеков
 * при следующей синхронизации.
 */
object ReceiptMerchantChange {

    /** Записи чека, у которых подкатегория создана автоматически по продавцу (её название = магазин чека) */
    fun autoSubOps(ops: List<OperationEntity>, cats: List<CategoryEntity>, store: String): List<OperationEntity> =
        ops.filter { o -> !o.deleted && cats.firstOrNull { it.id == o.categoryId }?.let { c -> c.parentId != null && Merchants.same(c.name, store) } == true }

    /** Возвращает число записей, у которых обновлена подкатегория */
    suspend fun apply(receiptId: String, name: String, merchantId: String?, type: String?, rememberRaw: Boolean, withSubs: Boolean): Int {
        val db = MonetaApp.instance.db; val dao = MonetaApp.dao
        val r = dao.receipt(receiptId) ?: return 0
        val rm = ReceiptMerchant.of(r.resultJson, r.store)
        val ops = dao.opsOfReceipt(receiptId)
        val all = dao.categoriesOnce().toMutableList()
        val auto = autoSubOps(ops, all, r.store)
        dao.upsertReceipt(r.copy(store = name, updatedAt = System.currentTimeMillis()))
        val m = merchantId?.let { db.kn().merchant(it) }?.takeIf { !it.deleted } ?: MerchantIdentity.ensure(db, name, type)
        if (m != null) MerchantIdentity.rememberSpelling(db, m, rm.raw?.takeIf { rememberRaw }, rm.ids, r.id)
        if (!withSubs) return 0
        var n = 0
        auto.forEach { o ->
            val old = all.firstOrNull { it.id == o.categoryId } ?: return@forEach
            val root = all.firstOrNull { it.id == old.parentId } ?: return@forEach
            val target = all.firstOrNull { it.parentId == root.id && !it.deleted && Merchants.same(it.name, name) }
                ?: CategoryEntity(name = Merchants.display(name), type = root.type, icon = root.icon, color = root.color, parentId = root.id)
                    .also { dao.upsertCategory(it); all += it }
            ReceiptSaver.setCategory(listOf(o.id), target.id); n++
        }
        return n
    }
}
