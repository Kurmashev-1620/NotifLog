package com.kurmashev.moneta.receipt

import com.kurmashev.moneta.data.OpType
import com.kurmashev.moneta.data.OperationEntity
import com.kurmashev.moneta.data.Source
import com.kurmashev.moneta.push.Fx
import kotlin.math.abs

/**
 * Чек и уведомление банка об одной и той же оплате — не два расхода.
 * Покупка за границей: чек в валюте покупки (350 ฿), банк списал в валюте карты (5 180 ₸) и указал исходную сумму —
 * она хранится у траты пометкой Fx. Совпадение по исходной сумме и валюте тоже считается той же оплатой.
 */
object ReceiptBankMatch {
    private const val DAY = 86_400_000L

    /** Трата из уведомления, которую этот чек может разложить по товарам */
    fun matches(op: OperationEntity, total: Double, currency: String): Boolean {
        if (op.type != OpType.EXPENSE || op.receiptId != null || op.source != Source.PUSH || op.deleted) return false
        val cur = currency.trim().uppercase()
        if (op.currency == cur && abs(op.amount - total) < 0.011) return true
        val fx = Fx.parse(op.tags) ?: return false
        return fx.currency == cur && abs(fx.amount - total) < 0.011
    }

    fun candidates(ops: List<OperationEntity>, total: Double, currency: String, date: Long): List<OperationEntity> =
        ops.filter { matches(it, total, currency) && abs(it.date - date) <= 2 * DAY }.sortedBy { abs(it.date - date) }

    /**
     * Уведомление пришло после сохранённого чека: оплачено ли им это чек.
     * Та же валюта — по сумме операций чека; чек в валюте покупки — по итогу чека и исходной сумме из уведомления.
     */
    fun paidBy(opsSum: Double, opsCurrency: String, receiptTotal: Double, receiptCurrency: String,
               amount: Double, currency: String, origAmount: Double?, origCurrency: String): Boolean {
        if (opsCurrency != currency) return false
        if (abs(opsSum - amount) < 0.011) return true
        return origAmount != null && origCurrency.isNotEmpty() && origCurrency != currency &&
            receiptCurrency.uppercase() == origCurrency && abs(receiptTotal - origAmount) < 0.011
    }
}
