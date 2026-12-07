package com.kurmashev.moneta.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

/*
 * У каждой записи:
 *  - id (UUID) — одинаковый на телефоне, в Google Таблице и в резервной копии;
 *  - updatedAt — когда менялась (по нему решаем, какая версия новее при синхронизации);
 *  - deleted — удаление «мягкое», чтобы удаление тоже синхронизировалось.
 */

fun newId(): String = UUID.randomUUID().toString()

object OpType {
    const val EXPENSE = "EXPENSE"
    const val INCOME = "INCOME"
}

object Source {
    const val MANUAL = "manual"
    const val PUSH = "push"
    const val RECEIPT = "receipt"
    const val IMPORT = "import"
}

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey val id: String = newId(),
    val name: String,
    val currency: String,
    val initialBalance: Double = 0.0,
    val icon: String = "wallet",
    val color: Long = 0xFF5CC8A0,
    val hidden: Boolean = false,      // не учитывать в «Итого»
    val sort: Int = 0,
    val updatedAt: Long = System.currentTimeMillis(),
    val deleted: Boolean = false,
    /** Как счёт называется в уведомлениях банка: «Kaspi Gold, Каспи Голд, *1234» — через запятую */
    val aliases: String = "",
    /** Тип счёта (v9): системный идентификатор из [AccountKind], пусто — «Не указан». Только для группировки и аналитики */
    val kind: String = "",
    /** Избранный счёт (v9): отдельный фильтр и быстрый выбор при вводе операции */
    val favorite: Boolean = false
)

/**
 * Типы счетов. Идентификаторы стабильны и не зависят от языка: хранятся в базе, резервной копии и Google Таблице.
 * Тип не влияет на расчёты, остатки и знак баланса — только на группировку, фильтры и аналитику.
 * Автоматически по названию тип не определяется: его назначает владелец.
 */
object AccountKind {
    const val NONE = ""
    val ALL = linkedMapOf(
        "cash" to "Наличные",
        "card" to "Банковские карты",
        "bank" to "Банковские счета",
        "deposit" to "Депозиты",
        "savings" to "Накопления",
        "invest" to "Инвестиции",
        "crypto" to "Криптовалюта",
        "debt" to "Долги и обязательства",
        "ewallet" to "Электронные кошельки",
        "other" to "Другое"
    )
    fun label(id: String): String = ALL[id] ?: "Не указан"
    /** Неизвестное значение (например, из более новой версии) не теряется при чтении, но показывается как «Не указан» */
    fun known(id: String) = id in ALL
    /** Из таблицы: принимает и идентификатор, и русское название; пустое и непонятное — «Не указан» */
    fun parse(v: String): String {
        val t = v.trim()
        if (t.isEmpty()) return NONE
        if (t in ALL) return t
        return ALL.entries.firstOrNull { it.value.equals(t, ignoreCase = true) }?.key ?: NONE
    }
}

@Entity(tableName = "categories", indices = [Index("type")])
data class CategoryEntity(
    @PrimaryKey val id: String = newId(),
    val name: String,
    val type: String,                 // OpType
    val icon: String,
    val color: Long,
    val parentId: String? = null,     // подкатегория
    val sort: Int = 0,
    val updatedAt: Long = System.currentTimeMillis(),
    val deleted: Boolean = false
)

@Entity(tableName = "operations", indices = [Index("date"), Index("categoryId"), Index("accountId")])
data class OperationEntity(
    @PrimaryKey val id: String = newId(),
    val type: String,                 // OpType
    val amount: Double,               // в валюте счёта
    val currency: String,             // валюта счёта
    val amountBase: Double,           // в основной валюте (для итогов и диаграмм)
    val rate: Double = 1.0,           // курс валюты счёта к основной
    val accountId: String,
    val categoryId: String,
    val date: Long,
    val comment: String = "",
    val tags: String = "",
    val source: String = Source.MANUAL,
    val receiptId: String? = null,
    val updatedAt: Long = System.currentTimeMillis(),
    val deleted: Boolean = false,
    @ColumnInfo(defaultValue = "0")
    val rateManual: Boolean = false,  // курс введён вручную или взят из импорта — не перезаписывать
    val importKey: String? = null,    // ключ строки из импорта — чтобы не добавить её второй раз
    val tripId: String? = null        // поездка (режим путешествия)
)

/** Сколько операций в категории */
data class CatUsage(val id: String, val n: Int)

@Entity(tableName = "transfers", indices = [Index("date")])
data class TransferEntity(
    @PrimaryKey val id: String = newId(),
    val fromAccountId: String,
    val toAccountId: String,
    val fromAmount: Double,
    val toAmount: Double,
    val date: Long,
    val comment: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val deleted: Boolean = false,
    val importKey: String? = null
)

/** Курс валюты на день: сколько единиц валюты за 1 USD */
@Entity(tableName = "rates", primaryKeys = ["date", "currency"])
data class RateEntity(
    val date: String,     // yyyy-MM-dd
    val currency: String,
    val perUsd: Double
)

// ======================= Пуш-уведомления банков =======================

/** Уведомление, которое нужно проверить (сомнительное или от нового источника) */
@Entity(tableName = "push_inbox", indices = [Index("status")])
data class PushItemEntity(
    @PrimaryKey val id: String = newId(),
    val time: Long,
    val sourceKey: String,       // пакет приложения или «sms:отправитель»
    val app: String,             // название для показа (Kaspi.kz, DBBL…)
    val title: String,
    val text: String,
    val amount: Double,
    val currency: String,
    val type: String?,           // OpType или null — непонятно
    val merchant: String,
    val score: Int,
    val status: Int = 0,         // 0 — ждёт, 1 — записано, 2 — не финансовое
    val accountId: String? = null,   // счёт, который удалось узнать по тексту
    val toAccountId: String? = null, // второй свой счёт (перевод)
    val reason: String = ""          // почему на проверке — показываем пользователю
)

/** Источник уведомлений → счёт. trust: 1 — финансовый, −1 — игнорировать */
@Entity(tableName = "source_rules")
data class SourceRuleEntity(
    @PrimaryKey val sourceKey: String,
    val name: String,
    val accountId: String?,
    val trust: Int = 1
)

/** Магазин/отправитель → категория (запоминается, когда пользователь исправляет) */
@Entity(tableName = "merchant_rules", primaryKeys = ["merchant", "type"])
data class MerchantRuleEntity(
    val merchant: String,        // в нижнем регистре
    val type: String,
    val categoryId: String
)

// ======================= Чеки =======================

/** Этапы обработки чека. Сохранённый на телефоне чек не пропадает ни на одном из них. */
object ReceiptStatus {
    const val QUEUED = "QUEUED"                 // фото сохранено, ждёт распознавания
    const val PROCESSING = "PROCESSING"         // нейросеть читает
    const val WAITING_NETWORK = "WAITING_NETWORK"
    const val RETRY = "RETRY"                   // ошибка сервера — повтор запланирован
    const val READY = "READY"                   // распознан, ждёт проверки пользователем
    const val FAILED = "FAILED"                 // не вышло — повторить или заполнить вручную
    const val CONFIRMED = "CONFIRMED"           // сохранён в операциях
    const val REJECTED = "REJECTED"             // отклонён, в балансе не участвует
    /** 1.6.7: снимок похож на уже загруженный чек — в Gemini не отправляется, пока владелец не решит */
    const val HOLD = "HOLD"

    val ACTIVE = setOf(QUEUED, PROCESSING, WAITING_NETWORK, RETRY)
    val ATTENTION = setOf(READY, FAILED, HOLD)
}

/** Отсканированный чек: фото на телефоне (и на Google Диске) + распознанные позиции в JSON */
@Entity(tableName = "receipts", indices = [Index("date")])
data class ReceiptEntity(
    @PrimaryKey val id: String = newId(),
    val date: Long,
    val store: String,
    val total: Double,
    val currency: String,
    val accountId: String,
    val imagePath: String,        // файл в памяти приложения
    val itemsJson: String,        // [{name, qty, price, sum, category}]
    val driveFileId: String? = null,
    val updatedAt: Long = System.currentTimeMillis(),
    val deleted: Boolean = false,
    val status: String = ReceiptStatus.CONFIRMED,
    val attempts: Int = 0,
    val error: String = "",          // понятная причина последней ошибки (без ключей)
    val resultJson: String = "",     // ответ нейросети как есть — для проверки и повторного разбора
    val model: String = "",          // какая модель распознала
    val createdAt: Long = 0,
    val checksum: String = ""        // SHA-256 фото — чтобы заметить повторную загрузку того же снимка
)

// ======================= Путешествия =======================

@Entity(tableName = "trips")
data class TripEntity(
    @PrimaryKey val id: String = newId(),
    val name: String,                 // «Таиланд, дек 2026»
    val country: String,              // «Таиланд»
    val currency: String,             // THB
    val start: Long,
    val end: Long? = null,            // null — поездка идёт
    val updatedAt: Long = System.currentTimeMillis(),
    val deleted: Boolean = false
)

// ======================= Бюджеты =======================

/**
 * Лимит трат. tripId = null — на месяц (categoryId = null — на все расходы месяца);
 * tripId задан — на всю поездку, в валюте поездки.
 */
@Entity(tableName = "budgets")
data class BudgetEntity(
    @PrimaryKey val id: String = newId(),
    val categoryId: String? = null,
    val tripId: String? = null,
    val amount: Double,
    val currency: String,
    val updatedAt: Long = System.currentTimeMillis(),
    val deleted: Boolean = false
)

// ======================= Регулярные платежи =======================

/**
 * Регулярный платёж или доход: аренда, связь, подписка, зарплата.
 * period: month | week | year. nextDate — когда ждём следующий раз.
 * Платёж не считается совершённым, пока вы его не подтвердите («Записать»).
 */
@Entity(tableName = "recurring")
data class RecurringEntity(
    @PrimaryKey val id: String = newId(),
    val name: String,
    val type: String = OpType.EXPENSE,
    val amount: Double,
    val currency: String,
    val accountId: String,
    val categoryId: String,
    val period: String = "month",
    val nextDate: Long,
    val remind: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis(),
    val deleted: Boolean = false
)
