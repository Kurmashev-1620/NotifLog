package com.kurmashev.moneta.knowledge

import androidx.room.withTransaction
import com.kurmashev.moneta.data.AppDb
import com.kurmashev.moneta.receipt.ReceiptAi
import com.kurmashev.moneta.receipt.ReceiptItem

/*
 * «Это другой товар» — отделить написание от товара (16.12.2026).
 * Владелец по ошибке ответил «Да, это MINI PIZZA "PEPPERONI"» на MINI-PIZZA "MARGARITA": два разных товара
 * склеились в один, и история цен смешалась. Отделение:
 *   - написание у старого товара мягко удаляется (как удаление товара — запись остаётся в журнале);
 *   - создаётся новый товар с этим написанием (название — как владелец видел позицию в чеке);
 *   - позиции чеков с этим написанием, привязанные к старому товару, переходят к новому.
 * Суммы, операции, категории и даты не меняются — только связь позиции с товаром. Только по явному действию владельца.
 */
object ProductSplit {
    data class Result(val product: KnProduct, val moved: Int)

    /** Совпадает ли позиция с написанием (по исходной строке чека, а у старых чеков без неё — по названию) */
    fun sameSpelling(x: ReceiptItem, aliasNorm: String) = KnText.norm(x.raw ?: x.name) == aliasNorm

    /** Позиции, которые переходят к новому товару; число перенесённых */
    fun relink(items: List<ReceiptItem>, oldId: String, aliasNorm: String, newId: String): Pair<List<ReceiptItem>, Int> {
        var n = 0
        val out = items.map { x -> if (x.productId == oldId && sameSpelling(x, aliasNorm)) { n++; x.copy(productId = newId) } else x }
        return out to n
    }

    suspend fun split(db: AppDb, oldId: String, alias: String, actor: String = "user"): Result? {
        val kn = db.kn(); val dao = db.dao(); val repo = Knowledge.repo(db)
        val old = kn.product(oldId)?.takeIf { !it.deleted } ?: return null
        val norm = KnText.norm(alias)
        if (norm.isEmpty() || norm == old.norm) return null          // основное написание товара не отделяется
        val now = KnowledgeRepo.now()
        val receipts = dao.receiptsOnce()
        // как владелец называл эту позицию в чеках — название нового товара
        val userName = receipts.asSequence().flatMap { ReceiptAi.itemsFromJson(it.itemsJson).asSequence() }
            .firstOrNull { it.productId == oldId && sameSpelling(it, norm) && it.name != alias }?.name
        val p = KnProduct(KnowledgeRepo.newId("p-"), alias, norm, nameUser = userName, status = KnStatus.USER,
            sourcesJson = KnowledgeRepo.addSource("[]", "user", oldId, now), createdAt = now, updatedAt = now)
        var moved = 0
        db.withTransaction {
            repo.saveProduct(null, p, actor, "split")
            kn.aliasesOfProduct(oldId).filter { it.norm == norm && !it.deleted }.forEach { a ->
                kn.upsertProductAlias(a.copy(deleted = true, updatedAt = now))
                repo.addProductAlias(a.copy(productId = p.id, createdAt = now, updatedAt = now), actor)
            }
            if (kn.aliasesOfProduct(p.id).none { !it.deleted }) repo.addProductAlias(KnProductAlias(norm, "", p.id, alias, KnStatus.USER, now, now), actor)
            receipts.forEach { r ->
                val (items, n) = relink(ReceiptAi.itemsFromJson(r.itemsJson), oldId, norm, p.id)
                if (n > 0) { moved += n; dao.upsertReceipt(r.copy(itemsJson = ReceiptAi.itemsToJson(items), updatedAt = System.currentTimeMillis())) }
            }
        }
        return Result(p, moved)
    }

}
