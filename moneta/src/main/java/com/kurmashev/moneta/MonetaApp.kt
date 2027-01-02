package com.kurmashev.moneta

import android.app.Application
import android.content.Context
import androidx.room.InvalidationTracker
import kotlinx.coroutines.launch
import com.kurmashev.moneta.data.AppDb
import com.kurmashev.moneta.google.GoogleSync
import com.kurmashev.moneta.google.SyncWorker

class MonetaApp : Application() {
    val db: AppDb by lazy { AppDb.build(this) }
    val prefs: Prefs by lazy { Prefs(this) }

    private val rechecking = java.util.concurrent.atomic.AtomicBoolean(false)

    override fun onCreate() {
        super.onCreate()
        instance = this
        // STAB-CUR-001: смена основной валюты прервалась (приложение закрылось) — довести или отменить сразу,
        // до экранов и уведомлений: они берут основную валюту из настроек
        try { com.kurmashev.moneta.data.BaseCurrency.recoverAtStart({ db.dao() }, prefs) } catch (_: Exception) {}
        com.kurmashev.moneta.ui.Appearance.load()
        com.kurmashev.moneta.data.Store.warmUp()
        // картинки фона и шапки — заранее и в фоне, к первому экрану они уже в памяти
        val art = com.kurmashev.moneta.ui.ArtCache.wanted()
        com.kurmashev.moneta.receipt.ReceiptQueue.scope.launch { com.kurmashev.moneta.ui.ArtCache.preload(this@MonetaApp, art) }
        // 1.6.8: выбранная иконка — единый источник состояния; ярлыки приводятся к настройке, если разошлись
        try { com.kurmashev.moneta.ui.AppIcons.init(this) } catch (_: Exception) {}
        // 1.6.7: ключ Gemini из старого открытого хранения — в зашифрованное (открытое стирается только после проверки)
        try { prefs.migrateSecrets() } catch (_: Exception) {}
        // ZENI-001: чеки, которые не успели распознаться до закрытия/выгрузки приложения, — снова в очередь
        com.kurmashev.moneta.receipt.ReceiptQueue.scope.launch {
            try { com.kurmashev.moneta.receipt.ReceiptQueue.reconcile(this@MonetaApp) } catch (_: Exception) {}
            // 15.12.2026: чеки не выпадают из очереди — страховка раз в час и запуск при появлении сети
            try { com.kurmashev.moneta.receipt.ReceiptQueue.schedulePeriodic(this@MonetaApp) } catch (_: Exception) {}
        }
        com.kurmashev.moneta.receipt.ReceiptQueue.watchNetwork(this)
        // 1.7: показатели после миграции v10 (сравнение с «до») и встроенное товарное дерево
        com.kurmashev.moneta.receipt.ReceiptQueue.scope.launch {
            try { com.kurmashev.moneta.data.MigrationGuard.afterOpen(this@MonetaApp, db) } catch (_: Exception) {}
            try { com.kurmashev.moneta.data.MigrationGuard.afterOpen(this@MonetaApp, db, gen = com.kurmashev.moneta.data.MigrationGuard.GEN11) } catch (_: Exception) {}
            try { com.kurmashev.moneta.knowledge.Knowledge.onStart(db) } catch (_: Exception) {}
        }
        // Любое изменение счетов, категорий, операций или переводов → синхронизация через 3 секунды
        db.invalidationTracker.addObserver(object : InvalidationTracker.Observer(
            arrayOf("operations", "accounts", "categories", "transfers")
        ) {
            override fun onInvalidated(tables: Set<String>) {
                if (System.currentTimeMillis() < GoogleSync.quietUntil) {
                    // обычно это пишет сама синхронизация, но в те же секунды трату мог внести владелец — проверим после неё
                    if (rechecking.compareAndSet(false, true)) com.kurmashev.moneta.receipt.ReceiptQueue.scope.launch {
                        try { GoogleSync.recheckAfterQuiet(this@MonetaApp) } catch (_: Exception) {} finally { rechecking.set(false) }
                    }
                    return
                }
                prefs.dirty = true
                SyncWorker.soon(this@MonetaApp, 3)
            }
        })
    }

    companion object {
        lateinit var instance: MonetaApp
            private set
        val dao get() = instance.db.dao()
    }
}

class Prefs(private val p: android.content.SharedPreferences) {
    constructor(ctx: Context) : this(ctx.getSharedPreferences("moneta", Context.MODE_PRIVATE))

    /** Основная валюта учёта; пусто — первый запуск ещё не пройден */
    var baseCurrency: String
        get() = p.getString("base", "") ?: ""
        set(v) = p.edit().putString("base", v).apply()

    /**
     * STAB-CUR-001: смена основной валюты начата, но не завершена — «старая>новая>метка» (см. BaseCurrency.recover).
     * Записи синхронные (commit) и возвращают, подтвердил ли их диск: при false значение в памяти уже новое,
     * а на диске — прежнее. В копию не попадает (нет в APP_KEYS)
     */
    val baseChange: String
        get() = p.getString("baseChange", "") ?: ""
    fun startBaseChange(journal: String): Boolean = p.edit().putString("baseChange", journal).commit()
    fun clearBaseChange(): Boolean = p.edit().remove("baseChange").commit()
    /**
     * STAB-CUR-001: новая основная валюта и снятие отметки — одной синхронной записью. Счётчик меняется при каждом
     * вызове, поэтому повтор после неудачи всегда пишет весь файл настроек заново (не пропускается как «без изменений»)
     */
    fun finishBaseChange(base: String): Boolean =
        p.edit().putString("base", base).remove("baseChange").putLong("baseChangeN", p.getLong("baseChangeN", 0) + 1).commit()

    /** Имя или псевдоним для приветствия (Onboarding 2.0). Хранится на телефоне и восстанавливается из копии */
    var userName: String
        get() = p.getString("userName", "") ?: ""
        set(v) = p.edit().putString("userName", com.kurmashev.moneta.data.Setup.cleanName(v)).apply()

    // ---- Google ----
    var googleOn: Boolean
        get() = p.getBoolean("googleOn", false)
        set(v) = p.edit().putBoolean("googleOn", v).apply()
    var googleEmail: String
        get() = p.getString("googleEmail", "") ?: ""
        set(v) = p.edit().putString("googleEmail", v).apply()
    var sheetId: String
        get() = p.getString("sheetId", "") ?: ""
        set(v) = p.edit().putString("sheetId", v).apply()
    var sheetUrl: String
        get() = p.getString("sheetUrl", "") ?: ""
        set(v) = p.edit().putString("sheetUrl", v).apply()
    var lastSync: Long
        get() = p.getLong("lastSync", 0)
        set(v) = p.edit().putLong("lastSync", v).apply()
    /** Последняя проверка, которая подтвердила: телефон и таблица совпадают, отправлять нечего */
    var lastCheck: Long
        get() = p.getLong("lastCheck", 0)
        set(v) = p.edit().putLong("lastCheck", v).apply()
    var sheetVersion: Long
        get() = p.getLong("sheetVersion", 0)
        set(v) = p.edit().putLong("sheetVersion", v).apply()
    /** «версия раскладки:id таблицы» — когда раскладка меняется, таблица перестраивается один раз */
    var sheetLayout: String
        get() = p.getString("sheetLayout", "") ?: ""
        set(v) = p.edit().putString("sheetLayout", v).apply()
    /** Professional Light (ТЗ «Google Sheets Professional Redesign»): светлое оформление основной таблицы — по решению владельца */
    var sheetsLight: Boolean
        get() = p.getBoolean("sheetsLight", false)
        set(v) = p.edit().putBoolean("sheetsLight", v).apply()
    /** «P<версия>:id» — для какой таблицы уже применена раскладка Professional Light */
    var sheetLayoutPro: String
        get() = p.getString("sheetLayoutPro", "") ?: ""
        set(v) = p.edit().putString("sheetLayoutPro", v).apply()
    /** Отдельная тестовая таблица с новым оформлением (только запись из приложения) */
    var testSheetId: String
        get() = p.getString("testSheetId", "") ?: ""
        set(v) = p.edit().putString("testSheetId", v).apply()
    var testSheetUrl: String
        get() = p.getString("testSheetUrl", "") ?: ""
        set(v) = p.edit().putString("testSheetUrl", v).apply()
    /** id таблиц, для которых перед светлым оформлением уже сделана копия на Диске */
    var lightBackupDone: String
        get() = p.getString("lightBackupDone", "") ?: ""
        set(v) = p.edit().putString("lightBackupDone", v).apply()

    /** Для экрана «Состояние»: последнее финансовое уведомление и последний результат синхронизации */
    var lastPushAt: Long
        get() = p.getLong("lastPushAt", 0)
        set(v) = p.edit().putLong("lastPushAt", v).apply()
    var lastSyncMessage: String
        get() = p.getString("lastSyncMessage", "") ?: ""
        set(v) = p.edit().putString("lastSyncMessage", v).apply()
    var lastSyncOk: Boolean
        get() = p.getBoolean("lastSyncOk", true)
        set(v) = p.edit().putBoolean("lastSyncOk", v).apply()

    var lastBackup: Long
        get() = p.getLong("lastBackup", 0)
        set(v) = p.edit().putLong("lastBackup", v).apply()
    /**
     * Новая установка ZENI (база была пустой): пока владелец не решил, восстанавливать ли копию с Google Диска,
     * синхронизация не меняет ни таблицу, ни копии на Диске
     */
    var restoreOffer: Boolean
        get() = p.getBoolean("restoreOffer", false)
        set(v) = p.edit().putBoolean("restoreOffer", v).apply()
    /** Копия не обновлена: данных на телефоне намного меньше, чем в последней исправной копии (текст причины) */
    var backupHeld: String
        get() = p.getString("backupHeld", "")!!
        set(v) = p.edit().putString("backupHeld", v).apply()
    /** Владелец подтвердил: уменьшение данных верное — один раз обновить копию несмотря на защиту */
    var allowShrinkOnce: Boolean
        get() = p.getBoolean("allowShrinkOnce", false)
        set(v) = p.edit().putBoolean("allowShrinkOnce", v).apply()
    /** Количества последней исправной копии (JSON) — для защиты от перезаписи пустыми данными */
    var lastCopyCounts: String
        get() = p.getString("lastCopyCounts", "")!!
        set(v) = p.edit().putString("lastCopyCounts", v).apply()
    /** Счета и категории стандартного набора новой установки, которые после полного восстановления не возвращаются из таблицы */
    var syncSkipIds: Set<String>
        get() = p.getStringSet("syncSkipIds", emptySet())!!.toSet()
        set(v) = p.edit().putStringSet("syncSkipIds", v).apply()
    // ---- Защита синхронизации (google/SheetGuard) ----
    /** Синхронизация остановлена: JSON { text, table, phone } — что не так и решения, которые можно выбрать; пусто — всё в порядке */
    var sheetBlock: String
        get() = p.getString("sheetBlock", "")!!
        set(v) = p.edit().putString("sheetBlock", v).apply()
    /** Решения владельца по этим проблемам: действуют до ближайшей успешной записи таблицы */
    var sheetDecisions: Set<String>
        get() = p.getStringSet("sheetDecisions", emptySet())!!.toSet()
        set(v) = p.edit().putStringSet("sheetDecisions", v).apply()
    /** id таблицы, запись которой началась и ещё не закончилась (лист мог остаться пустым). commit — пережить выгрузку приложения */
    var sheetWriting: String
        get() = p.getString("sheetWriting", "")!!
        set(v) { p.edit().putString("sheetWriting", v).commit() }
    /** ID, выданные новым строкам таблицы до её успешной записи (JSON { sheet, ids }) */
    var sheetNewIds: String
        get() = p.getString("sheetNewIds", "")!!
        set(v) { p.edit().putString("sheetNewIds", v).commit() }
    /** «id таблицы|часовой пояс», в котором она записана в последний раз */
    var sheetTz: String
        get() = p.getString("sheetTz", "")!!
        set(v) = p.edit().putString("sheetTz", v).apply()

    /** В приложении есть изменения, ещё не отправленные в таблицу */
    var dirty: Boolean
        get() = p.getBoolean("dirty", false)
        set(v) = p.edit().putBoolean("dirty", v).apply()
    var needSignIn: Boolean
        get() = p.getBoolean("needSignIn", false)
        set(v) = p.edit().putBoolean("needSignIn", v).apply()

    // ---- Сканер чеков ----
    /** Личный ключ Gemini API — только на этом телефоне, зашифрован ключом Android Keystore (1.6.7, [SecretStore]) */
    var geminiKey: String
        get() = com.kurmashev.moneta.data.SecretStore.read(p)
        set(v) { com.kurmashev.moneta.data.SecretStore.write(p, v) }
    /** Без старого открытого значения переносить нечего — и незачем расшифровывать ключ при каждом запуске */
    fun migrateSecrets() { if (com.kurmashev.moneta.data.SecretStore.needsMigration(p)) com.kurmashev.moneta.data.SecretStore.migrate(p) }
    fun secretState() = com.kurmashev.moneta.data.SecretStore.state(p)
    var geminiModel: String
        get() = p.getString("geminiModel", "") ?: ""
        set(v) = p.edit().putString("geminiModel", v.trim()).apply()
    /** Как записывать чек: ONE / CATEGORIES / ITEMS (по товарам — по умолчанию) */
    var receiptMode: String
        get() = p.getString("receiptMode", "ITEMS") ?: "ITEMS"
        set(v) = p.edit().putString("receiptMode", v).apply()
    /** Магазин из чека — подкатегорией в категории покупки */
    var merchantSub: Boolean
        get() = subMode == "MERCHANT"
        set(v) { subMode = if (v) "MERCHANT" else "NONE" }
    /**
     * 1.7.1 (требование C): режим подкатегорий — MERCHANT (продавец, по умолчанию и как было), TYPE (тип товара),
     * RULES (только правила), ASK (всегда спрашивать), NONE (не предлагать). Прежний выключатель merchantSub=false → NONE.
     */
    var subMode: String
        get() = p.getString("subMode", null) ?: if (p.getBoolean("merchantSub", true)) "MERCHANT" else "NONE"
        set(v) = p.edit().putString("subMode", v).putBoolean("merchantSub", v == "MERCHANT").apply()
    /** 1.7.x: подсказки базы знаний на экране проверки чека (правила, известные товары, предложения категорий) */
    var knowledgeOn: Boolean
        get() = p.getBoolean("knowledgeOn", true)
        set(v) = p.edit().putBoolean("knowledgeOn", v).apply()
    var receiptsFolderId: String
        get() = p.getString("receiptsFolder", "") ?: ""
        set(v) = p.edit().putString("receiptsFolder", v).apply()

    /** Последний выбранный счёт для новой операции */
    /** Последняя пара счетов перевода — открываем перевод сразу с ней */
    var lastTransferFrom: String
        get() = p.getString("lastTransferFrom", "") ?: ""
        set(v) = p.edit().putString("lastTransferFrom", v).apply()
    var lastTransferTo: String
        get() = p.getString("lastTransferTo", "") ?: ""
        set(v) = p.edit().putString("lastTransferTo", v).apply()

    /** Travel Engine 2.0: режимы привязки поездок (JSON { tripId: { mode } }) — TripRules */
    var tripRules: String
        get() = p.getString("tripRules", "") ?: ""
        set(v) = p.edit().putString("tripRules", v).apply()

    /** До Travel Engine 2.0: идущая поездка. Теперь этап поездки определяется по датам; поле оставлено для совместимости */
    var activeTripId: String
        get() = p.getString("activeTripId", "") ?: ""
        set(v) = p.edit().putString("activeTripId", v).apply()

    /** Счёт «по умолчанию» до поездки — вернём его, когда поездка закончится */
    var homeAccountId: String
        get() = p.getString("homeAccountId", "") ?: ""
        set(v) = p.edit().putString("homeAccountId", v).apply()

    var lastAccountId: String
        get() = p.getString("lastAccount", "") ?: ""
        set(v) = p.edit().putString("lastAccount", v).apply()
}
