package com.kurmashev.moneta.data

import androidx.room.withTransaction
import com.kurmashev.moneta.MonetaApp

/**
 * Запись перевода из формы вместе с комиссией — одной транзакцией: перевода без комиссии (закрыли экран на полпути) не бывает.
 * ID нового перевода и комиссии форма создаёт один раз при открытии, поэтому повторное нажатие «✓» перезаписывает ту же
 * запись, а не создаёт вторую.
 */
object TransferSave {
    private fun r2(v: Double) = Math.round(v * 100) / 100.0

    /** fee — новая сумма комиссии (0 — комиссии нет), oldFee — уже записанная комиссия этого перевода, rate — курс валюты счёта списания */
    suspend fun save(dao: MonetaDao, tr: TransferEntity, fromCurrency: String, toName: String, fee: Double, rate: Double,
                     feeId: String, oldFee: OperationEntity? = null, rateManual: Boolean = false) {
        val cat = if (fee > 0) Special.fees(dao) else null
        MonetaApp.instance.db.withTransaction {
            dao.upsertTransfer(tr)
            if (cat != null) dao.upsertOperation(
                (oldFee ?: OperationEntity(id = feeId, type = OpType.EXPENSE, amount = 0.0, currency = fromCurrency, amountBase = 0.0,
                    accountId = tr.fromAccountId, categoryId = cat.id, date = tr.date, importKey = "fee:${tr.id}"))
                    .copy(amount = fee, currency = fromCurrency, amountBase = r2(fee * rate), rate = rate, accountId = tr.fromAccountId,
                        date = tr.date, comment = "Комиссия за перевод → $toName", rateManual = rateManual, updatedAt = System.currentTimeMillis()))
            else if (oldFee != null) dao.deleteOperation(oldFee.id)
        }
    }
}
