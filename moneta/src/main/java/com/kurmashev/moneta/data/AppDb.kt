package com.kurmashev.moneta.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Upsert
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface MonetaDao {
    // ---- Счета ----
    @Query("SELECT * FROM accounts WHERE deleted = 0 ORDER BY sort, name")
    fun accounts(): Flow<List<AccountEntity>>

    @Query("SELECT COUNT(*) FROM accounts")
    suspend fun accountCount(): Int

    @Upsert
    suspend fun upsertAccount(a: AccountEntity)

    // ---- Категории ----
    @Query("SELECT * FROM categories WHERE deleted = 0 ORDER BY sort, name")
    fun categories(): Flow<List<CategoryEntity>>

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun categoryCount(): Int

    @Upsert
    suspend fun upsertCategories(c: List<CategoryEntity>)

    @Upsert
    suspend fun upsertCategory(c: CategoryEntity)

    // ---- Операции ----
    @Query("SELECT * FROM operations WHERE deleted = 0 AND date >= :from AND date < :to ORDER BY date DESC")
    fun operations(from: Long, to: Long): Flow<List<OperationEntity>>

    @Query("SELECT * FROM operations WHERE deleted = 0 ORDER BY date DESC, updatedAt DESC")
    fun allOperations(): Flow<List<OperationEntity>>

    @Upsert
    suspend fun upsertOperation(o: OperationEntity)

    @Query("UPDATE operations SET deleted = 1, updatedAt = :now WHERE id = :id")
    suspend fun deleteOperation(id: String, now: Long = System.currentTimeMillis())

    // ---- Переводы ----
    @Query("SELECT * FROM transfers WHERE deleted = 0 ORDER BY date DESC")
    fun transfers(): Flow<List<TransferEntity>>

    @Upsert
    suspend fun upsertTransfer(t: TransferEntity)

    // ---- Разовое чтение (импорт, пересчёт) ----
    @Query("SELECT * FROM accounts WHERE deleted = 1 ORDER BY updatedAt DESC")
    fun deletedAccounts(): Flow<List<AccountEntity>>

    // ---- Удаление счёта со всей историей и восстановление ----
    @Query("UPDATE operations SET deleted = 1, updatedAt = :now WHERE accountId = :id AND deleted = 0")
    suspend fun deleteOpsOfAccount(id: String, now: Long)

    @Query("UPDATE transfers SET deleted = 1, updatedAt = :now WHERE (fromAccountId = :id OR toAccountId = :id) AND deleted = 0")
    suspend fun deleteTransfersOfAccount(id: String, now: Long)

    @Query("UPDATE operations SET deleted = 0, updatedAt = :now WHERE accountId = :id AND deleted = 1 AND updatedAt >= :since")
    suspend fun restoreOpsOfAccount(id: String, since: Long, now: Long)

    @Query("UPDATE transfers SET deleted = 0, updatedAt = :now WHERE (fromAccountId = :id OR toAccountId = :id) AND deleted = 1 AND updatedAt >= :since")
    suspend fun restoreTransfersOfAccount(id: String, since: Long, now: Long)

    @Query("SELECT * FROM accounts WHERE deleted = 0")
    suspend fun accountsOnce(): List<AccountEntity>

    /** Все счета, включая закрытые (удалённые) — для связей в истории */
    @Query("SELECT * FROM accounts")
    suspend fun allAccountsOnce(): List<AccountEntity>

    @Query("SELECT * FROM categories WHERE deleted = 0")
    suspend fun categoriesOnce(): List<CategoryEntity>

    // ---- Редактор категорий ----
    @Query("UPDATE operations SET categoryId = :to, updatedAt = :now WHERE categoryId = :from")
    suspend fun moveOps(from: String, to: String, now: Long = System.currentTimeMillis())

    @Query("UPDATE merchant_rules SET categoryId = :to WHERE categoryId = :from")
    suspend fun moveMerchantRules(from: String, to: String)

    @Query("UPDATE categories SET parentId = NULL, updatedAt = :now WHERE parentId = :id")
    suspend fun detachChildren(id: String, now: Long = System.currentTimeMillis())

    /** Сколько раз каждая категория встречалась с даты since — для порядка «частые первыми» */
    @Query("SELECT categoryId AS id, COUNT(*) AS n FROM operations WHERE deleted = 0 AND date >= :since GROUP BY categoryId")
    suspend fun usage(since: Long): List<CatUsage>

    @Query("SELECT categoryId AS id, COUNT(*) AS n FROM operations WHERE deleted = 0 GROUP BY categoryId")
    fun usageAll(): Flow<List<CatUsage>>

    @Query("SELECT * FROM operations WHERE deleted = 0")
    suspend fun operationsOnce(): List<OperationEntity>

    @Query("SELECT * FROM transfers WHERE deleted = 0")
    suspend fun transfersOnce(): List<TransferEntity>

    @Query("SELECT importKey FROM operations WHERE importKey IS NOT NULL")
    suspend fun operationImportKeys(): List<String>

    @Query("SELECT importKey FROM transfers WHERE importKey IS NOT NULL")
    suspend fun transferImportKeys(): List<String>

    @Upsert
    suspend fun upsertOperations(list: List<OperationEntity>)

    @Upsert
    suspend fun upsertTransfers(list: List<TransferEntity>)

    @Upsert
    suspend fun upsertAccounts(list: List<AccountEntity>)

    // ---- Курсы ----
    @Upsert
    suspend fun upsertRates(list: List<RateEntity>)

    @Query("SELECT COUNT(*) FROM rates WHERE date = :d")
    suspend fun rateCountOn(d: String): Int

    @Query("SELECT * FROM rates WHERE currency = :c AND date <= :d ORDER BY date DESC LIMIT 1")
    suspend fun rateOnOrBefore(d: String, c: String): RateEntity?

    @Query("SELECT * FROM rates WHERE currency = :c ORDER BY date DESC LIMIT 1")
    suspend fun latestRate(c: String): RateEntity?

    @Query("SELECT * FROM rates")
    suspend fun allRates(): List<RateEntity>

    @Query("SELECT * FROM rates WHERE date = (SELECT MAX(date) FROM rates)")
    fun latestRates(): Flow<List<RateEntity>>

    // ---- Пуш-уведомления ----
    @Query("SELECT * FROM push_inbox WHERE status = 0 ORDER BY time DESC")
    fun pushInbox(): Flow<List<PushItemEntity>>

    @Upsert
    suspend fun upsertPush(p: PushItemEntity)

    @Query("UPDATE push_inbox SET status = :s WHERE id = :id")
    suspend fun setPushStatus(id: String, s: Int)

    /** Занять запись «Входящих», которая ещё ждёт (status = 0). 0 строк — её уже обработали (двойное нажатие, второй экран) */
    @Query("UPDATE push_inbox SET status = :s WHERE id = :id AND status = 0")
    suspend fun claimPush(id: String, s: Int): Int

    /** Та же сумма, тот же тип и тот же счёт из ДРУГОГО канала (пуш банка и SMS) в окне времени — это дубль.
     *  Из того же канала — две разные покупки; с другим счётом или типом — разные операции (например, две половины перевода) */
    @Query("SELECT COUNT(*) FROM push_inbox WHERE amount = :a AND currency = :c AND time BETWEEN :from AND :to AND sourceKey != :src " +
        "AND type IS :type AND accountId IS :acc")
    suspend fun similarPushOtherSource(a: Double, c: String, from: Long, to: Long, src: String, type: String?, acc: String?): Int

    /** Точный повтор того же уведомления (тот же источник, заголовок, текст и время) */
    @Query("SELECT COUNT(*) FROM push_inbox WHERE sourceKey = :src AND title = :title AND text = :text AND time = :time")
    suspend fun samePush(src: String, title: String, text: String, time: Long): Int

    @Query("SELECT COUNT(*) FROM push_inbox WHERE amount = :a AND currency = :c AND time BETWEEN :from AND :to")
    suspend fun similarPush(a: Double, c: String, from: Long, to: Long): Int

    @Query("SELECT COUNT(*) FROM operations WHERE deleted = 0 AND amount = :a AND type = :t AND date BETWEEN :from AND :to")
    suspend fun similarOps(a: Double, t: String, from: Long, to: Long): Int

    /** Дубль операции на том же счёте (пуш банка + SMS). Разные счета — разные покупки, даже на одну сумму. */
    @Query("SELECT COUNT(*) FROM operations WHERE deleted = 0 AND amount = :a AND type = :t AND accountId = :acc AND date BETWEEN :from AND :to")
    suspend fun similarOpsAcc(a: Double, t: String, acc: String, from: Long, to: Long): Int

    @Query("SELECT COUNT(*) FROM transfers WHERE deleted = 0 AND fromAccountId = :from AND toAccountId = :to AND fromAmount = :a AND date BETWEEN :t0 AND :t1")
    suspend fun similarTransfers(from: String, to: String, a: Double, t0: Long, t1: Long): Int

    @Query("SELECT * FROM push_inbox WHERE status = 0 AND time BETWEEN :from AND :to ORDER BY time")
    suspend fun pendingPush(from: Long, to: Long): List<PushItemEntity>

    /** Операции сохранённых чеков (ещё не подтверждённые уведомлением банка) за период */
    @Query("SELECT * FROM operations WHERE deleted = 0 AND source = 'receipt' AND receiptId IS NOT NULL AND date BETWEEN :from AND :to")
    suspend fun receiptOps(from: Long, to: Long): List<OperationEntity>

    @Query("SELECT * FROM source_rules WHERE sourceKey = :k")
    suspend fun sourceRule(k: String): SourceRuleEntity?

    @Query("SELECT * FROM source_rules ORDER BY name")
    fun sourceRules(): Flow<List<SourceRuleEntity>>

    @Upsert
    suspend fun upsertSourceRule(r: SourceRuleEntity)

    @Query("DELETE FROM source_rules WHERE sourceKey = :k")
    suspend fun deleteSourceRule(k: String)

    @Query("SELECT * FROM merchant_rules WHERE merchant = :m AND type = :t")
    suspend fun merchantRule(m: String, t: String): MerchantRuleEntity?

    @Upsert
    suspend fun upsertMerchantRule(r: MerchantRuleEntity)

    // ---- Чеки ----
    @Upsert
    suspend fun upsertReceipt(r: ReceiptEntity)

    @Query("SELECT * FROM receipts WHERE deleted = 0 ORDER BY date DESC")
    fun receipts(): Flow<List<ReceiptEntity>>

    /** Сколько чеков в этих состояниях — для значка на вкладке, без чтения самих чеков */
    @Query("SELECT COUNT(*) FROM receipts WHERE deleted = 0 AND status IN (:statuses)")
    fun receiptCount(statuses: List<String>): Flow<Int>

    @Query("SELECT * FROM receipts WHERE deleted = 0 ORDER BY date DESC")
    suspend fun receiptsOnce(): List<ReceiptEntity>

    @Query("SELECT * FROM receipts WHERE id = :id")
    suspend fun receipt(id: String): ReceiptEntity?

    @Query("SELECT id FROM receipts")
    suspend fun allReceiptIds(): List<String>

    @Query("SELECT * FROM receipts WHERE id = :id")
    fun receiptFlow(id: String): Flow<ReceiptEntity?>

    @Query("SELECT * FROM receipts WHERE deleted = 0 AND checksum = :sum LIMIT 1")
    suspend fun receiptByChecksum(sum: String): ReceiptEntity?

    @Query("SELECT * FROM operations WHERE id = :id")
    suspend fun operationById(id: String): OperationEntity?

    @Query("SELECT * FROM operations WHERE deleted = 0 AND receiptId = :rid")
    suspend fun opsOfReceipt(rid: String): List<OperationEntity>

    // ---- Путешествия ----
    @Query("SELECT * FROM trips WHERE deleted = 0 ORDER BY start DESC")
    fun trips(): Flow<List<TripEntity>>

    @Query("SELECT * FROM trips WHERE deleted = 0")
    suspend fun tripsOnce(): List<TripEntity>

    @Upsert
    suspend fun upsertTrip(t: TripEntity)

    @Query("SELECT * FROM operations WHERE deleted = 0 AND tripId = :tripId ORDER BY date DESC")
    fun tripOps(tripId: String): Flow<List<OperationEntity>>

    @Query("UPDATE operations SET tripId = NULL, updatedAt = :now WHERE tripId = :tripId")
    suspend fun detachTrip(tripId: String, now: Long = System.currentTimeMillis())

    // ---- Бюджеты ----
    @Query("SELECT * FROM budgets WHERE deleted = 0")
    fun budgets(): Flow<List<BudgetEntity>>

    @Upsert
    suspend fun upsertBudget(b: BudgetEntity)

    @Query("SELECT * FROM budgets")
    suspend fun budgetsOnce(): List<BudgetEntity>

    // ---- Регулярные платежи ----
    @Query("SELECT * FROM recurring WHERE deleted = 0 ORDER BY nextDate")
    fun recurring(): Flow<List<RecurringEntity>>

    @Query("SELECT * FROM recurring WHERE deleted = 0")
    suspend fun recurringOnce(): List<RecurringEntity>

    @Upsert
    suspend fun upsertRecurring(r: RecurringEntity)

    // ---- Импорт «Заменить все данные»: всё старое помечается удалённым (удаление уйдёт и в таблицу) ----
    @Query("UPDATE operations SET deleted = 1, importKey = NULL, updatedAt = :now")
    suspend fun wipeOperations(now: Long)

    @Query("UPDATE transfers SET deleted = 1, importKey = NULL, updatedAt = :now")
    suspend fun wipeTransfers(now: Long)

    @Query("UPDATE accounts SET deleted = 1, updatedAt = :now")
    suspend fun wipeAccounts(now: Long)

    @Query("UPDATE categories SET deleted = 1, updatedAt = :now")
    suspend fun wipeCategories(now: Long)

    @Query("UPDATE receipts SET deleted = 1, updatedAt = :now")
    suspend fun wipeReceipts(now: Long)

    @Query("UPDATE trips SET deleted = 1, updatedAt = :now")
    suspend fun wipeTrips(now: Long)

    @Query("UPDATE budgets SET deleted = 1, updatedAt = :now")
    suspend fun wipeBudgets(now: Long)

    @Query("SELECT * FROM merchant_rules")
    suspend fun merchantRulesOnce(): List<MerchantRuleEntity>

    @Query("DELETE FROM merchant_rules")
    suspend fun clearMerchantRules()

    // ---- полное восстановление из копии (GoogleSync.restoreFull): строки стираются по-настоящему, а не помечаются,
    // иначе восстановление из копии пропустило бы их как «удалённые». Только внутри транзакции восстановления,
    // после того как текущее состояние сохранено отдельной копией на Диске. Схема базы не меняется.
    @Query("DELETE FROM accounts") suspend fun eraseAccounts()
    @Query("DELETE FROM categories") suspend fun eraseCategories()
    @Query("DELETE FROM operations") suspend fun eraseOperations()
    @Query("DELETE FROM transfers") suspend fun eraseTransfers()
    @Query("DELETE FROM trips") suspend fun eraseTrips()
    @Query("DELETE FROM budgets") suspend fun eraseBudgets()
    @Query("DELETE FROM recurring") suspend fun eraseRecurring()
    @Query("DELETE FROM source_rules") suspend fun eraseSourceRules()

    @Upsert
    suspend fun upsertMerchantRules(list: List<MerchantRuleEntity>)

    @Query("SELECT * FROM source_rules")
    suspend fun sourceRulesOnce(): List<SourceRuleEntity>

    @Upsert
    suspend fun upsertSourceRules(list: List<SourceRuleEntity>)

    // ---- Удалённые в приложении — синхронизация не должна возвращать их из таблицы ----
    @Query("SELECT id FROM accounts WHERE deleted = 1")
    suspend fun deletedAccountIds(): List<String>

    @Query("SELECT id FROM categories WHERE deleted = 1")
    suspend fun deletedCategoryIds(): List<String>

    @Query("SELECT id FROM operations WHERE deleted = 1")
    suspend fun deletedOperationIds(): List<String>

    @Query("SELECT id FROM transfers WHERE deleted = 1")
    suspend fun deletedTransferIds(): List<String>

    @Query("SELECT id FROM trips WHERE deleted = 1")
    suspend fun deletedTripIds(): List<String>

    /** Состояние данных таблицы одной строкой: меняется при любой записи, правке и удалении (схема базы не меняется) */
    @Query("SELECT (SELECT COUNT(*) || ':' || IFNULL(SUM(updatedAt), 0) FROM operations) || '|' || " +
        "(SELECT COUNT(*) || ':' || IFNULL(SUM(updatedAt), 0) FROM transfers) || '|' || " +
        "(SELECT COUNT(*) || ':' || IFNULL(SUM(updatedAt), 0) FROM accounts) || '|' || " +
        "(SELECT COUNT(*) || ':' || IFNULL(SUM(updatedAt), 0) FROM categories)")
    suspend fun syncStamp(): String

    // ---- BANK-002: журнал банковских уведомлений (v11) ----
    @Upsert
    suspend fun upsertLog(l: PushLogEntity)

    @Upsert
    suspend fun upsertLogs(list: List<PushLogEntity>)

    @Upsert
    suspend fun upsertLinks(list: List<PushLinkEntity>)

    @Query("SELECT * FROM push_log ORDER BY postedAt DESC")
    fun pushLog(): Flow<List<PushLogEntity>>

    @Query("SELECT * FROM push_log ORDER BY postedAt DESC")
    suspend fun pushLogOnce(): List<PushLogEntity>

    @Query("SELECT * FROM push_link")
    fun pushLinks(): Flow<List<PushLinkEntity>>

    @Query("SELECT COUNT(*) FROM push_log")
    fun pushLogCount(): Flow<Int>

    @Query("SELECT * FROM push_link")
    suspend fun pushLinksOnce(): List<PushLinkEntity>

    @Query("SELECT * FROM push_log WHERE id = :id")
    fun logFlow(id: String): Flow<PushLogEntity?>

    @Query("SELECT * FROM push_log WHERE id = :id")
    suspend fun logById(id: String): PushLogEntity?

    @Query("SELECT * FROM push_log WHERE inboxId = :inboxId LIMIT 1")
    suspend fun logByInbox(inboxId: String): PushLogEntity?

    @Query("SELECT * FROM push_log WHERE notifKey = :key AND text = :text LIMIT 1")
    suspend fun logByKey(key: String, text: String): PushLogEntity?

    /** Уведомления одного источника за период — чтобы отличить вторую такую же покупку от повтора и второго канала */
    @Query("SELECT * FROM push_log WHERE sourceKey = :src AND postedAt BETWEEN :from AND :to")
    suspend fun logsOfSource(src: String, from: Long, to: Long): List<PushLogEntity>

    @Query("SELECT * FROM push_link WHERE logId = :logId")
    suspend fun linksOfLog(logId: String): List<PushLinkEntity>

    @Query("SELECT * FROM push_link WHERE refId = :refId")
    suspend fun linksOfRef(refId: String): List<PushLinkEntity>

    @Query("DELETE FROM push_link WHERE refId = :refId")
    suspend fun deleteLinksOfRef(refId: String)

    // ---- BANK-003 ч.2: преобразование записанных ----
    @Query("SELECT * FROM transfers WHERE id = :id")
    suspend fun transferById(id: String): TransferEntity?

    @Query("UPDATE transfers SET deleted = 1, updatedAt = :now WHERE id = :id")
    suspend fun deleteTransfer(id: String, now: Long = System.currentTimeMillis())

    /** Уведомления, связанные с операцией или переводом */
    @Query("SELECT l.* FROM push_log l JOIN push_link k ON k.logId = l.id WHERE k.refId = :refId ORDER BY l.postedAt")
    fun logsOfRef(refId: String): Flow<List<PushLogEntity>>

    @Query("SELECT l.* FROM push_log l JOIN push_link k ON k.logId = l.id WHERE k.refId = :refId ORDER BY l.postedAt")
    suspend fun logsOfRefOnce(refId: String): List<PushLogEntity>

    // ---- BANK-003: маршруты переводов (v11) ----
    @Upsert
    suspend fun upsertRoute(r: TransferRouteEntity)

    @Query("SELECT * FROM transfer_routes ORDER BY uses DESC, lastUsed DESC")
    suspend fun routesOnce(): List<TransferRouteEntity>

    @Query("SELECT * FROM transfer_routes ORDER BY uses DESC, lastUsed DESC")
    fun routes(): Flow<List<TransferRouteEntity>>

    @Query("SELECT * FROM transfer_routes WHERE fromAccountId = :from AND toAccountId = :to")
    suspend fun route(from: String, to: String): TransferRouteEntity?
}

/** v5 → v6: бюджеты */
val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `budgets` (`id` TEXT NOT NULL, `categoryId` TEXT, `tripId` TEXT, `amount` REAL NOT NULL, " +
                "`currency` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, `deleted` INTEGER NOT NULL, PRIMARY KEY(`id`))"
        )
    }
}

/** v4 → v5: путешествия */
val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE operations ADD COLUMN tripId TEXT")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `trips` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `country` TEXT NOT NULL, " +
                "`currency` TEXT NOT NULL, `start` INTEGER NOT NULL, `end` INTEGER, `updatedAt` INTEGER NOT NULL, " +
                "`deleted` INTEGER NOT NULL, PRIMARY KEY(`id`))"
        )
    }
}

/** v3 → v4: чеки */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `receipts` (`id` TEXT NOT NULL, `date` INTEGER NOT NULL, `store` TEXT NOT NULL, " +
                "`total` REAL NOT NULL, `currency` TEXT NOT NULL, `accountId` TEXT NOT NULL, `imagePath` TEXT NOT NULL, " +
                "`itemsJson` TEXT NOT NULL, `driveFileId` TEXT, `updatedAt` INTEGER NOT NULL, `deleted` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`))"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_receipts_date` ON `receipts` (`date`)")
    }
}

/** v2 → v3: входящие уведомления, правила источников и магазинов */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `push_inbox` (`id` TEXT NOT NULL, `time` INTEGER NOT NULL, " +
                "`sourceKey` TEXT NOT NULL, `app` TEXT NOT NULL, `title` TEXT NOT NULL, `text` TEXT NOT NULL, " +
                "`amount` REAL NOT NULL, `currency` TEXT NOT NULL, `type` TEXT, `merchant` TEXT NOT NULL, " +
                "`score` INTEGER NOT NULL, `status` INTEGER NOT NULL, PRIMARY KEY(`id`))"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_push_inbox_status` ON `push_inbox` (`status`)")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `source_rules` (`sourceKey` TEXT NOT NULL, `name` TEXT NOT NULL, " +
                "`accountId` TEXT, `trust` INTEGER NOT NULL, PRIMARY KEY(`sourceKey`))"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `merchant_rules` (`merchant` TEXT NOT NULL, `type` TEXT NOT NULL, " +
                "`categoryId` TEXT NOT NULL, PRIMARY KEY(`merchant`, `type`))"
        )
    }
}

/** v1 → v2: курсы валют, импорт, ручной курс */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE operations ADD COLUMN rateManual INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE operations ADD COLUMN importKey TEXT")
        db.execSQL("ALTER TABLE transfers ADD COLUMN importKey TEXT")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `rates` (`date` TEXT NOT NULL, `currency` TEXT NOT NULL, " +
                "`perUsd` REAL NOT NULL, PRIMARY KEY(`date`, `currency`))"
        )
    }
}

@Database(
    entities = [AccountEntity::class, CategoryEntity::class, OperationEntity::class, TransferEntity::class, RateEntity::class,
        PushItemEntity::class, SourceRuleEntity::class, MerchantRuleEntity::class, ReceiptEntity::class, TripEntity::class, BudgetEntity::class, RecurringEntity::class,
        // v10 (1.7): база знаний — только новые таблицы
        com.kurmashev.moneta.knowledge.KnMerchant::class, com.kurmashev.moneta.knowledge.KnMerchantAlias::class,
        com.kurmashev.moneta.knowledge.KnProduct::class, com.kurmashev.moneta.knowledge.KnProductAlias::class,
        com.kurmashev.moneta.knowledge.KnTaxon::class, com.kurmashev.moneta.knowledge.KnRule::class, com.kurmashev.moneta.knowledge.KnLog::class,
        // v11 (ТЗ 11.12): журнал уведомлений, связи с операциями, маршруты переводов — только новые таблицы
        PushLogEntity::class, PushLinkEntity::class, TransferRouteEntity::class],
    version = 11,
    exportSchema = true
)
abstract class AppDb : RoomDatabase() {
    abstract fun dao(): MonetaDao
    abstract fun kn(): com.kurmashev.moneta.knowledge.KnowledgeDao

    companion object {
        fun build(ctx: Context): AppDb {
            // 1.7: перед миграцией v9 → v10 — снимок файла базы и контрольные показатели (рабочая база не трогается)
            try { MigrationGuard.beforeOpen(ctx) } catch (_: Exception) {}
            // v10 → v11: такая же точка восстановления и сверка показателей
            try { MigrationGuard.beforeOpen(ctx, gen = MigrationGuard.GEN11) } catch (_: Exception) {}
            return Room.databaseBuilder(ctx, AppDb::class.java, "moneta.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11)
                .build()
        }
    }
}

/**
 * v9 → v10 (1.7, согласовано владельцем 07.12.2026): семь таблиц базы знаний kn_*. Существующие таблицы
 * не затрагиваются — ни ALTER, ни UPDATE, ни DELETE. Начальное товарное дерево заполняется при запуске (Taxonomy.ensureSeed),
 * одинаково для новой установки и обновления. С переходом Double → Long не совмещается.
 */
val MIGRATION_9_10 = object : Migration(9, 10) {
    override fun migrate(db: SupportSQLiteDatabase) {
        KN_SCHEMA.forEach { db.execSQL(it) }
    }
}

/**
 * v10 → v11 (ТЗ 11.12, согласовано владельцем 11.12.2026): журнал банковских уведомлений, связи уведомление ↔ операция,
 * маршруты переводов. Только CREATE TABLE / CREATE INDEX — существующие таблицы и данные не затрагиваются.
 */
val MIGRATION_10_11 = object : Migration(10, 11) {
    override fun migrate(db: SupportSQLiteDatabase) {
        PUSH_LOG_SCHEMA.forEach { db.execSQL(it) }
    }
}

/** Схема kn_* в точности как её ожидает Room (проверяется тестом миграции) */
val KN_SCHEMA = listOf(
    "CREATE TABLE IF NOT EXISTS `kn_merchant` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `norm` TEXT NOT NULL, `legalName` TEXT, " +
        "`businessType` TEXT, `country` TEXT, `city` TEXT, `address` TEXT, `website` TEXT, `chainId` TEXT, `parentId` TEXT, " +
        "`assortmentJson` TEXT NOT NULL, `status` TEXT NOT NULL, `sourcesJson` TEXT NOT NULL, `factsJson` TEXT NOT NULL, " +
        "`firstSeen` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `lastResearch` INTEGER, `deleted` INTEGER NOT NULL, PRIMARY KEY(`id`))",
    "CREATE INDEX IF NOT EXISTS `index_kn_merchant_norm` ON `kn_merchant` (`norm`)",
    "CREATE INDEX IF NOT EXISTS `index_kn_merchant_chainId` ON `kn_merchant` (`chainId`)",
    "CREATE INDEX IF NOT EXISTS `index_kn_merchant_parentId` ON `kn_merchant` (`parentId`)",
    "CREATE TABLE IF NOT EXISTS `kn_merchant_alias` (`norm` TEXT NOT NULL, `merchantId` TEXT NOT NULL, `alias` TEXT NOT NULL, " +
        "`source` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `deleted` INTEGER NOT NULL, PRIMARY KEY(`norm`, `merchantId`))",
    "CREATE INDEX IF NOT EXISTS `index_kn_merchant_alias_merchantId` ON `kn_merchant_alias` (`merchantId`)",
    "CREATE TABLE IF NOT EXISTS `kn_product` (`id` TEXT NOT NULL, `rawName` TEXT NOT NULL, `norm` TEXT NOT NULL, `nameUser` TEXT, " +
        "`brand` TEXT, `model` TEXT, `article` TEXT, `articleScope` TEXT, `barcode` TEXT, `productType` TEXT, `purpose` TEXT, `taxonId` TEXT, " +
        "`variant` TEXT, `massG` REAL, `volumeMl` REAL, `packCount` INTEGER, `packSize` TEXT, `unit` TEXT, `status` TEXT NOT NULL, " +
        "`sourcesJson` TEXT NOT NULL, `factsJson` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, " +
        "`deleted` INTEGER NOT NULL, PRIMARY KEY(`id`))",
    "CREATE INDEX IF NOT EXISTS `index_kn_product_norm` ON `kn_product` (`norm`)",
    "CREATE INDEX IF NOT EXISTS `index_kn_product_barcode` ON `kn_product` (`barcode`)",
    "CREATE INDEX IF NOT EXISTS `index_kn_product_brand` ON `kn_product` (`brand`)",
    "CREATE INDEX IF NOT EXISTS `index_kn_product_taxonId` ON `kn_product` (`taxonId`)",
    "CREATE TABLE IF NOT EXISTS `kn_product_alias` (`norm` TEXT NOT NULL, `merchantId` TEXT NOT NULL, `productId` TEXT NOT NULL, " +
        "`alias` TEXT NOT NULL, `source` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `deleted` INTEGER NOT NULL, " +
        "PRIMARY KEY(`norm`, `merchantId`, `productId`))",
    "CREATE INDEX IF NOT EXISTS `index_kn_product_alias_productId` ON `kn_product_alias` (`productId`)",
    "CREATE TABLE IF NOT EXISTS `kn_taxon` (`id` TEXT NOT NULL, `parentId` TEXT, `nameRu` TEXT NOT NULL, `nameEn` TEXT, " +
        "`builtin` INTEGER NOT NULL, `status` TEXT NOT NULL, `sort` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `deleted` INTEGER NOT NULL, PRIMARY KEY(`id`))",
    "CREATE INDEX IF NOT EXISTS `index_kn_taxon_parentId` ON `kn_taxon` (`parentId`)",
    "CREATE TABLE IF NOT EXISTS `kn_rule` (`id` TEXT NOT NULL, `scope` TEXT NOT NULL, `productId` TEXT, `productType` TEXT, `taxonId` TEXT, " +
        "`merchantId` TEXT, `categoryId` TEXT NOT NULL, `subcategoryId` TEXT, `priority` INTEGER NOT NULL, `active` INTEGER NOT NULL, " +
        "`confirmed` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `note` TEXT NOT NULL, `deleted` INTEGER NOT NULL, PRIMARY KEY(`id`))",
    "CREATE INDEX IF NOT EXISTS `index_kn_rule_scope` ON `kn_rule` (`scope`)",
    "CREATE INDEX IF NOT EXISTS `index_kn_rule_productId` ON `kn_rule` (`productId`)",
    "CREATE INDEX IF NOT EXISTS `index_kn_rule_merchantId` ON `kn_rule` (`merchantId`)",
    "CREATE INDEX IF NOT EXISTS `index_kn_rule_taxonId` ON `kn_rule` (`taxonId`)",
    "CREATE TABLE IF NOT EXISTS `kn_log` (`id` TEXT NOT NULL, `at` INTEGER NOT NULL, `entity` TEXT NOT NULL, `entityId` TEXT NOT NULL, " +
        "`action` TEXT NOT NULL, `beforeJson` TEXT, `afterJson` TEXT, `actor` TEXT NOT NULL, PRIMARY KEY(`id`))",
    "CREATE INDEX IF NOT EXISTS `index_kn_log_entityId` ON `kn_log` (`entityId`)",
    "CREATE INDEX IF NOT EXISTS `index_kn_log_at` ON `kn_log` (`at`)"
)

/**
 * v8 → v9: только тип счёта и избранное (согласовано владельцем). Суммы, идентификаторы и история не затрагиваются;
 * у всех существующих счетов тип «Не указан», избранного нет. С переходом на Long эта миграция не совмещается.
 */
val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE accounts ADD COLUMN kind TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE accounts ADD COLUMN favorite INTEGER NOT NULL DEFAULT 0")
    }
}

/**
 * v7 → v8: очередь чеков (статусы, ответ нейросети), псевдонимы счетов для уведомлений,
 * у «Входящих» — найденные счета и причина проверки. Старые чеки становятся «сохранёнными».
 */
val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE accounts ADD COLUMN aliases TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE push_inbox ADD COLUMN accountId TEXT")
        db.execSQL("ALTER TABLE push_inbox ADD COLUMN toAccountId TEXT")
        db.execSQL("ALTER TABLE push_inbox ADD COLUMN reason TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE receipts ADD COLUMN status TEXT NOT NULL DEFAULT 'CONFIRMED'")
        db.execSQL("ALTER TABLE receipts ADD COLUMN attempts INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE receipts ADD COLUMN error TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE receipts ADD COLUMN resultJson TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE receipts ADD COLUMN model TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE receipts ADD COLUMN createdAt INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE receipts ADD COLUMN checksum TEXT NOT NULL DEFAULT ''")
    }
}

/** v6 → v7: регулярные платежи */
val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `recurring` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `type` TEXT NOT NULL, " +
                "`amount` REAL NOT NULL, `currency` TEXT NOT NULL, `accountId` TEXT NOT NULL, `categoryId` TEXT NOT NULL, " +
                "`period` TEXT NOT NULL, `nextDate` INTEGER NOT NULL, `remind` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, " +
                "`deleted` INTEGER NOT NULL, PRIMARY KEY(`id`))"
        )
    }
}
