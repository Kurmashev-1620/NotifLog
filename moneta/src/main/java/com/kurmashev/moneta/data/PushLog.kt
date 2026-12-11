package com.kurmashev.moneta.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/*
 * BANK-002 (v11): журнал финансовых банковских уведомлений.
 * Пишется только то, что парсер признал финансовым: одноразовые коды, рекламу и прочие уведомления
 * Classifier отбрасывает раньше, они сюда не попадают. Старые уведомления (до v11) не восстанавливаются.
 * Текст уведомлений конфиденциален: в Google Таблицу не выгружается, в резервную копию — только по отдельной настройке.
 */
object PushStatus {
    const val AUTO = 1        // записано автоматически
    const val MANUAL = 2      // подтверждено вручную
    const val REVIEW = 3      // на проверке
    const val ERROR = 4       // ошибка распознавания
    const val DUPLICATE = 5   // дубликат
    const val REJECTED = 6    // отклонено
    /** Не хранится: показывается, когда все связанные операции удалены */
    const val OP_DELETED = 7

    fun label(s: Int) = when (s) {
        AUTO -> "Записано автоматически"
        MANUAL -> "Подтверждено вручную"
        REVIEW -> "На проверке"
        ERROR -> "Ошибка распознавания"
        DUPLICATE -> "Дубликат"
        REJECTED -> "Отклонено"
        OP_DELETED -> "Связанная операция удалена"
        else -> "—"
    }
}

/** Версия разбора уведомлений: растёт с изменениями парсера, нужна для «распознать заново» */
const val PUSH_PARSER_VERSION = 2

@Entity(tableName = "push_log", indices = [Index("postedAt"), Index("status"), Index("inboxId")])
data class PushLogEntity(
    @PrimaryKey val id: String = newId(),
    val notifKey: String = "",          // ключ уведомления Android (StatusBarNotification.key)
    val pkg: String,                    // Android package name (для SMS — пакет SMS-приложения)
    val app: String,                    // название приложения или «SMS: отправитель»
    val sourceKey: String,
    val title: String,
    val text: String,
    val postedAt: Long,                 // когда пришло
    val processedAt: Long = System.currentTimeMillis(),
    val status: Int,
    val reason: String = "",            // причина проверки / дубля / ошибки
    val type: String? = null,           // OpType
    val kind: String = "",              // TxKind
    val amount: Double? = null,         // списание / зачисление
    val currency: String = "",
    val origAmount: Double? = null,     // исходная сумма покупки в другой валюте
    val origCurrency: String = "",
    val rate: Double? = null,           // фактический курс банка
    val fee: Double? = null,
    val balance: Double? = null,        // доступный остаток
    val merchant: String = "",
    val accountId: String? = null,
    val toAccountId: String? = null,
    val categoryId: String? = null,
    val tripId: String? = null,
    val rules: String = "",             // использованные правила, через «; »
    val inboxId: String? = null,        // запись во «Входящих», пока на проверке
    val parser: Int = PUSH_PARSER_VERSION,
    val updatedAt: Long = System.currentTimeMillis()
)

/** Связь уведомления с операцией или переводом (много к многим: два уведомления — один перевод, один чек — много операций) */
@Entity(tableName = "push_link", primaryKeys = ["logId", "refId"], indices = [Index("refId")])
data class PushLinkEntity(
    val logId: String,
    val refId: String,
    val kind: String                    // "op" | "transfer"
) {
    companion object { const val OP = "op"; const val TRANSFER = "transfer" }
}

/** BANK-003: подтверждённые пользователем маршруты переводов между своими счетами (подсказки, не правило) */
@Entity(tableName = "transfer_routes", primaryKeys = ["fromAccountId", "toAccountId"])
data class TransferRouteEntity(
    val fromAccountId: String,
    val toAccountId: String,
    val uses: Int = 1,
    val lastUsed: Long = System.currentTimeMillis()
)

/** Схема v11 в точности как её ожидает Room (проверяется тестом миграции). Только новые таблицы. */
val PUSH_LOG_SCHEMA = listOf(
    "CREATE TABLE IF NOT EXISTS `push_log` (`id` TEXT NOT NULL, `notifKey` TEXT NOT NULL, `pkg` TEXT NOT NULL, `app` TEXT NOT NULL, " +
        "`sourceKey` TEXT NOT NULL, `title` TEXT NOT NULL, `text` TEXT NOT NULL, `postedAt` INTEGER NOT NULL, `processedAt` INTEGER NOT NULL, " +
        "`status` INTEGER NOT NULL, `reason` TEXT NOT NULL, `type` TEXT, `kind` TEXT NOT NULL, `amount` REAL, `currency` TEXT NOT NULL, " +
        "`origAmount` REAL, `origCurrency` TEXT NOT NULL, `rate` REAL, `fee` REAL, `balance` REAL, `merchant` TEXT NOT NULL, " +
        "`accountId` TEXT, `toAccountId` TEXT, `categoryId` TEXT, `tripId` TEXT, `rules` TEXT NOT NULL, `inboxId` TEXT, " +
        "`parser` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))",
    "CREATE INDEX IF NOT EXISTS `index_push_log_postedAt` ON `push_log` (`postedAt`)",
    "CREATE INDEX IF NOT EXISTS `index_push_log_status` ON `push_log` (`status`)",
    "CREATE INDEX IF NOT EXISTS `index_push_log_inboxId` ON `push_log` (`inboxId`)",
    "CREATE TABLE IF NOT EXISTS `push_link` (`logId` TEXT NOT NULL, `refId` TEXT NOT NULL, `kind` TEXT NOT NULL, PRIMARY KEY(`logId`, `refId`))",
    "CREATE INDEX IF NOT EXISTS `index_push_link_refId` ON `push_link` (`refId`)",
    "CREATE TABLE IF NOT EXISTS `transfer_routes` (`fromAccountId` TEXT NOT NULL, `toAccountId` TEXT NOT NULL, `uses` INTEGER NOT NULL, " +
        "`lastUsed` INTEGER NOT NULL, PRIMARY KEY(`fromAccountId`, `toAccountId`))"
)
