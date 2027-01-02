package com.kurmashev.moneta.google

import android.content.Context
import com.kurmashev.moneta.MonetaApp
import androidx.room.withTransaction
import com.kurmashev.moneta.data.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.TimeZone

/*
 * Синхронизация с Google Таблицей пользователя + скрытая резервная копия.
 *
 * Порядок:
 *   1. найти таблицу (или создать, если её нет / её удалили);
 *   2. ЗАБРАТЬ из таблицы то, что пользователь поменял на компьютере (правки, новые строки, удаления);
 *   3. ЗАПИСАТЬ в таблицу всё из приложения + обновить дашборд;
 *   4. положить резервную копию в скрытую папку приложения на Диске (хранится 30 последних).
 */
object GoogleSync {
    private const val SHEETS = "https://sheets.googleapis.com/v4/spreadsheets"
    private const val DRIVE = "https://www.googleapis.com/drive/v3"
    private const val UPLOAD = "https://www.googleapis.com/upload/drive/v3"
    private const val OPS_W = 12 // колонки операций без «Изменено» — по ним ищем правки
    private const val KEEP_BACKUPS = 30

    private val mutex = Mutex()

    /** blocked — таблица выглядит неправильно или неоднозначно: ждём решения владельца, повторять самим незачем */
    data class Result(val ok: Boolean, val message: String, val needSignIn: Boolean = false, val blocked: Boolean = false)

    /** Остановка до любых изменений: проблема показывается владельцу на экране Google (Prefs.sheetBlock) */
    class SheetBlocked(val problem: SheetGuard.Problem) : Exception(problem.message)
    /** Таблицу поправили, пока готовилась запись: прочитать ещё раз, прежде чем очищать */
    private class SheetMoved : Exception()

    /** Состояние базы на момент последней успешной записи в таблицу (MonetaDao.syncStamp); null — записи ещё не было */
    @Volatile private var sentStamp: String? = null

    /** STAB-CUR-001: работа с базой, во время которой синхронизация, копии и восстановление ждут (смена основной валюты) */
    suspend fun <T> exclusive(block: suspend () -> T): T = mutex.withLock { block() }

    /**
     * Пока идёт синхронизация (и пару секунд после), изменения в базе делает она сама —
     * их не нужно считать «пользователь что-то поменял».
     */
    @Volatile var quietUntil = 0L
        private set

    /** forceBackup — копия сразу, не дожидаясь часа с прошлой (кнопка «Сделать копию сейчас») */
    suspend fun run(ctx: Context, token0: String? = null, forceBackup: Boolean = false): Result = mutex.withLock {
        val prefs = MonetaApp.instance.prefs
        // 1.7: показатели миграции v10 разошлись — ни таблица, ни облачная копия не перезаписываются, пока владелец не проверит
        com.kurmashev.moneta.data.MigrationGuard.syncBlockReason(ctx)?.let { return@withLock Result(false, it) }
        // STAB-CUR-001: смена основной валюты прервалась — сначала довести или отменить, иначе в таблицу и копию не пишем
        try { com.kurmashev.moneta.data.BaseCurrency.recover(MonetaApp.dao, prefs) } catch (_: Exception) {}
        com.kurmashev.moneta.data.BaseCurrency.syncBlockReason(prefs)?.let { return@withLock Result(false, it) }
        // Onboarding 2.0: первая настройка не закончена (валюта не выбрана) — ни таблицу, ни копии не создаём и не пишем,
        // чтобы пустая новая установка не легла поверх облачных данных до того, как владелец выбрал копию
        if (prefs.baseCurrency.isEmpty()) return@withLock Result(false, NO_BASE_MESSAGE)
        quietUntil = Long.MAX_VALUE
        prefs.dirty = false
        var backupNote = ""
        try {
            val token = token0 ?: GoogleAuth.silentToken(ctx)
                ?: return@withLock Result(false, "Нужно заново войти в Google", true).also { prefs.needSignIn = true }
            prefs.needSignIn = false
            if (prefs.googleEmail.isEmpty()) prefs.googleEmail = email(token) ?: ""
            // Новая установка: на Диске есть копии — ничего не пишем ни в таблицу, ни в копии, пока владелец не решит
            if (prefs.restoreOffer) {
                if (listBackups(token).any { !it.name.startsWith(SAFETY_PREFIX) } || vaultInfo(token) != null)
                    return@withLock Result(false, RESTORE_OFFER_MESSAGE)
                prefs.restoreOffer = false
            }

            val dao = MonetaApp.dao
            val base = prefs.baseCurrency
            val tz = TimeZone.getDefault()

            val backupDue = forceBackup || System.currentTimeMillis() - prefs.lastBackup > 3_600_000L
            val done = try { syncSheet(ctx, dao, token, base, tz) } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) {
                // таблица подвела — копия на Диск от неё не зависит (без сети и входа копию всё равно не сделать)
                if (backupDue && e !is java.io.IOException && (e as? GoogleApiException)?.code != 401) try {
                    backup(dao, token, base)
                    prefs.lastBackup = System.currentTimeMillis()
                    if (prefs.backupHeld.isEmpty()) backupNote = " Резервная копия на Диск сделана."
                } catch (x: kotlinx.coroutines.CancellationException) { throw x } catch (_: Exception) { /* важнее исходная ошибка */ }
                // таблица ждёт владельца: эту её версию второй раз не перечитываем, пока он её не поправит
                if (e is SheetBlocked) try { prefs.sheetVersion = version(token, prefs.sheetId) } catch (x: kotlinx.coroutines.CancellationException) { throw x } catch (_: Exception) {}
                throw e
            }
            val created = done.created; val pulled = done.pulled; val receiptsBack = done.receiptsBack
            val uploaded = done.uploaded; val styleError = done.styleError
            // Резервная копия — не чаще раза в час (синхронизация бывает часто)
            if (backupDue || created) {
                backup(dao, token, base, done.id)
                prefs.lastBackup = System.currentTimeMillis()
            }

            prefs.lastSync = System.currentTimeMillis()
            Result(true, when {
                created -> "Таблица создана и заполнена"
                pulled > 0 || receiptsBack > 0 -> "Готово. Из таблицы принято изменений: $pulled" +
                    (if (receiptsBack > 0) ", чеков восстановлено: $receiptsBack" else "")
                uploaded > 0 -> "Синхронизировано. Фото чеков на Диске: +$uploaded"
                else -> "Синхронизировано"
            } + (styleError?.let { " (оформление таблицы не применилось: $it)" } ?: "") +
                (if (lastUnresolved > 0) ". Переводов без счёта в таблице: $lastUnresolved — не восстановлены, проверьте" else ""))
        } catch (e: SheetBlocked) {
            prefs.sheetBlock = JSONObject().put("table", if (e.problem.canTable) e.problem.decision(SheetGuard.Side.TABLE) else "")
                .put("phone", e.problem.decision(SheetGuard.Side.PHONE)).put("text", e.problem.message).toString()
            Result(false, e.problem.message + backupNote, blocked = true)
        } catch (e: GoogleApiException) {
            when {
                e.code == 401 -> { prefs.needSignIn = true; Result(false, "Нужно заново войти в Google", true) }
                e.code == 403 && (e.message ?: "").contains("disabled", true) ->
                    Result(false, "В Google Cloud не включены Google Sheets API или Google Drive API")
                else -> Result(false, "Ошибка Google: ${e.message?.take(160)}$backupNote")
            }
        } catch (e: java.io.IOException) {
            Result(false, "Нет интернета — синхронизирую позже")
        } catch (e: kotlinx.coroutines.CancellationException) {
            // синхронизацию заменила новая (данные изменились во время синхронизации) — это не ошибка:
            // изменения не теряются, следующая синхронизация уже запланирована
            prefs.dirty = true
            throw e
        } catch (e: Exception) {
            Result(false, "Ошибка: ${e.message?.take(240)}$backupNote")
        } finally {
            quietUntil = System.currentTimeMillis() + 4000
        }
    }.also {
        val prefs = MonetaApp.instance.prefs
        if (!it.ok) prefs.dirty = true
        prefs.lastSyncOk = it.ok; prefs.lastSyncMessage = it.message
    }

    private data class SheetDone(val id: String, val created: Boolean, val pulled: Int, val receiptsBack: Int, val uploaded: Int, val styleError: String?)

    /** Таблица целиком: раскладка → чтение правок → запись. Очищается, только если её не правили после чтения */
    private suspend fun syncSheet(ctx: Context, dao: MonetaDao, token: String, base: String, tz: TimeZone): SheetDone {
        val prefs = MonetaApp.instance.prefs
        val (id, created) = ensureSpreadsheet(token, tz)
        val light = prefs.sheetsLight
        // владелец решил записать таблицу заново: раскладка проверяется целиком (мог пропасть столбец); фильтры не сбрасываются
        if (prefs.sheetDecisions.any { it.startsWith("${SheetGuard.Kind.HEADER}:") }) {
            prefs.sheetLayout = ""
            prefs.sheetLayoutPro = prefs.sheetLayoutPro.split(';').joinToString(";") { if (it.endsWith(":$id")) "P0:$id" else it }
        }
        val layoutError = try { if (light) ensureLayoutPro(token, id, SheetFormat.TITLE, main = true) else ensureLayout(token, id); null } catch (e: GoogleApiException) {
            if (e.code == 401) throw e
            Http.short(e)
        }
        healTitles(token, id)
        val hashes = if (created) HashMap() else loadHashes(ctx, id)
        // пояс, в котором таблица записана в прошлый раз: телефон мог переехать
        val sheetTz = (prefs.sheetTz.takeIf { it.startsWith("$id|") }?.substringAfter('|') ?: if (created) null else remoteTz(token, id))
            ?.let { TimeZone.getTimeZone(it) } ?: tz
        var pulled = 0; var receiptsBack = 0; var uploaded = 0
        repeat(3) {
            val before = if (created) 0L else version(token, id)
            var print = ""
            if (!created) {
                val p = pull(dao, token, id, base, sheetTz, tz, hashes)
                pulled += p.changes; print = p.print
                receiptsBack += try { pullReceipts(ctx, dao, token, id, sheetTz) } catch (e: GoogleApiException) {
                    if (e.code == 401) throw e; 0 }
            }
            uploaded += uploadReceipts(dao, token)
            val next = HashMap<String, String>()
            val stamp = dao.syncStamp()
            val beforeClear: suspend () -> Unit = {
                // номер версии меняется и без правок данных — поэтому при расхождении сверяем сами строки
                if (!created && version(token, id) != before && opsPrint(token, id) != print) throw SheetMoved()
                prefs.sheetWriting = id
            }
            val afterWrite: suspend () -> Unit = {
                saveHashes(ctx, id, next)
                prefs.sheetWriting = ""; prefs.sheetNewIds = ""
                prefs.sheetDecisions = emptySet(); prefs.sheetBlock = ""
                if (prefs.sheetTz != "$id|${tz.id}") {
                    prefs.sheetTz = "$id|${tz.id}"
                    try { Http.json("PATCH", "$DRIVE/files/$id", token, JSONObject().put("appProperties", JSONObject().put("tz", tz.id))) }
                    catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Exception) { /* пояс останется в настройках телефона */ }
                }
            }
            try {
                val styleError = if (light) pushPro(dao, token, id, base, tz, next, beforeClear, afterWrite)
                    else push(dao, token, id, base, tz, next, beforeClear, afterWrite)
                // Запоминаем версию таблицы после нашей записи — так поймём, что её потом поменяли на компьютере
                prefs.sheetVersion = version(token, id)
                sentStamp = stamp
                return SheetDone(id, created, pulled, receiptsBack, uploaded, styleError ?: layoutError)
            } catch (_: SheetMoved) { /* читаем ещё раз: новые правки не теряются */ }
        }
        throw Exception("таблицу сейчас правят — синхронизирую позже")
    }

    /** Переименованным техническим листам возвращается название: по нему работают чтение и формулы сводок */
    private suspend fun healTitles(token: String, id: String) {
        val (names, conflict) = SheetGuard.renames(info(token, id))
        if (conflict != null) throw SheetBlocked(SheetGuard.Problem(SheetGuard.Kind.HEADER, conflict, "titles", canTable = false))
        if (names.isEmpty()) return
        Http.json("POST", "$SHEETS/$id:batchUpdate", token, JSONObject().put("requests", JSONArray(names.map { (sid, title) ->
            JSONObject().put("updateSheetProperties", JSONObject().put("properties", JSONObject().put("sheetId", sid).put("title", title)).put("fields", "title"))
        })))
    }

    private suspend fun remoteTz(token: String, id: String): String? =
        Http.json("GET", "$DRIVE/files/$id?fields=appProperties", token)?.optJSONObject("appProperties")?.optString("tz")?.ifEmpty { null }

    private suspend fun opsPrint(token: String, id: String): String =
        SheetGuard.print(read(token, id, "'${SheetRows.OPS}'!A1:R"), read(token, id, "'${SheetRows.TRANSFERS}'!A1:K"))

    /**
     * База изменилась во время синхронизации или сразу после неё. Свои изменения сама синхронизация уже записала;
     * если состояние отличается от записанного — это внёс владелец, отправляем ещё раз.
     */
    suspend fun recheckAfterQuiet(ctx: Context) {
        while (System.currentTimeMillis() < quietUntil) kotlinx.coroutines.delay(1000)
        val sent = sentStamp ?: return
        if (MonetaApp.dao.syncStamp() == sent) return
        MonetaApp.instance.prefs.dirty = true
        SyncWorker.soon(ctx, 3)
    }

    private suspend fun version(token: String, id: String): Long =
        Http.json("GET", "$DRIVE/files/$id?fields=version", token)?.optString("version")?.toLongOrNull() ?: 0L

    /** Быстрая проверка (один маленький запрос): меняли ли таблицу после нашей последней записи */
    suspend fun sheetChanged(ctx: Context): Boolean = sheetState(ctx) == true

    /** true — таблицу поменяли; false — проверено, не меняли; null — проверить не удалось (нет сети/входа) */
    suspend fun sheetState(ctx: Context): Boolean? {
        val prefs = MonetaApp.instance.prefs
        if (!prefs.googleOn || prefs.sheetId.isEmpty()) return null
        val token = GoogleAuth.silentToken(ctx) ?: return null
        return try {
            version(token, prefs.sheetId) != prefs.sheetVersion
        } catch (e: GoogleApiException) {
            if (e.code == 404) true else null // таблицу удалили — синхронизация создаст новую
        } catch (_: Exception) {
            null
        }
    }

    /** Идёт синхронизация прямо сейчас — для строки статуса на Главной */
    val running: Boolean get() = mutex.isLocked

    /**
     * Проверка показала, что таблица не менялась. Если и на телефоне нет неотправленного — данные совпадают,
     * значит «синхронизировано» верно на этот момент. Без этого строка показывала время последней
     * реальной отправки («50 мин назад»), хотя всё было в порядке.
     */
    fun markChecked(now: Long = System.currentTimeMillis()) {
        val prefs = MonetaApp.instance.prefs
        if (!prefs.dirty && prefs.lastSyncOk) prefs.lastCheck = now
    }

    /** Время, которое показывать в «Синхронизировано · …»: последняя отправка или последняя успешная проверка */
    fun shownSyncTime(lastSync: Long, lastCheck: Long): Long = maxOf(lastSync, lastCheck)

    // ======================= Таблица =======================

    suspend fun email(token: String): String? = try {
        Http.json("GET", "$DRIVE/about?fields=user(emailAddress)", token)
            ?.optJSONObject("user")?.optString("emailAddress")
    } catch (_: Exception) { null }

    /** id таблицы и признак «только что создана» */
    private suspend fun ensureSpreadsheet(token: String, tz: TimeZone): Pair<String, Boolean> {
        val prefs = MonetaApp.instance.prefs
        val known = prefs.sheetId
        if (known.isNotEmpty()) {
            try {
                val f = Http.json("GET", "$DRIVE/files/$known?fields=id,trashed", token)
                if (f != null && !f.optBoolean("trashed")) return known to false
            } catch (e: GoogleApiException) {
                if (e.code != 404) throw e
            }
        }
        // После переустановки приложения таблица уже может существовать — находим её
        val q = Http.enc("appProperties has { key='moneta' and value='main' } and trashed=false")
        val found = Http.json("GET", "$DRIVE/files?q=$q&spaces=drive&fields=files(id)&pageSize=5", token)
            ?.optJSONArray("files")?.optJSONObject(0)?.optString("id")
        if (!found.isNullOrEmpty()) {
            prefs.sheetId = found
            prefs.sheetUrl = "https://docs.google.com/spreadsheets/d/$found"
            return found to false
        }
        return create(token, tz) to true
    }

    private fun sheet(id: Int, title: String, cols: Int, frozen: Int) = JSONObject().put(
        "properties", JSONObject().put("sheetId", id).put("title", title)
            .put("gridProperties", JSONObject().put("columnCount", cols).put("frozenRowCount", frozen))
    )

    private suspend fun create(token: String, tz: TimeZone): String {
        val prefs = MonetaApp.instance.prefs
        // остальные листы и оформление добавит ensureLayout
        val body = JSONObject()
            .put("properties", JSONObject().put("title", SheetFormat.TITLE).put("locale", "ru_RU").put("timeZone", tz.id))
            .put("sheets", JSONArray(listOf(sheet(0, SheetRows.DASH, 26, 0))))
        val r = Http.json("POST", SHEETS, token, body)!!
        val id = r.getString("spreadsheetId")
        Http.json("PATCH", "$DRIVE/files/$id", token, JSONObject().put("appProperties", JSONObject().put("moneta", "main")))
        prefs.sheetId = id
        prefs.sheetUrl = r.optString("spreadsheetUrl", "https://docs.google.com/spreadsheets/d/$id")
        return id
    }

    private suspend fun read(token: String, id: String, range: String): List<List<Any?>> {
        val v = Http.json(
            "GET",
            "$SHEETS/$id/values/${Http.enc(range)}?valueRenderOption=UNFORMATTED_VALUE&dateTimeRenderOption=SERIAL_NUMBER",
            token
        )
        val arr = v?.optJSONArray("values") ?: return emptyList()
        return (0 until arr.length()).map { i ->
            val row = arr.getJSONArray(i)
            (0 until row.length()).map { j -> row.opt(j) }
        }
    }

    // ======================= Забрать изменения с компьютера =======================

    /** Сколько строк переводов при последней синхронизации не удалось связать со счетами (их не выдумываем) */
    @Volatile var lastUnresolved = 0

    private data class Pulled(val changes: Int, val print: String)

    /**
     * Сначала всё читается и проверяется (SheetGuard), затем применяется одной транзакцией. Таблица неоднозначна —
     * SheetBlocked до любых изменений. sheetTz — пояс, в котором таблица записана; tz — нынешний пояс телефона.
     */
    private suspend fun pull(
        dao: MonetaDao, token: String, id: String, base: String, sheetTz: TimeZone, tz: TimeZone, hashes: Map<String, String>
    ): Pulled {
        val prefs = MonetaApp.instance.prefs
        val decisions = prefs.sheetDecisions
        val interrupted = prefs.sheetWriting == id
        val opsSheet = read(token, id, "'${SheetRows.OPS}'!A1:R")
        val trSheet = read(token, id, "'${SheetRows.TRANSFERS}'!A1:K")
        val used = ArrayList<Pair<SheetGuard.Problem, SheetGuard.Side>>()
        /** Строки листа без заголовка; сдвинутый лист не читается — телефон запишет его заново, если так решил владелец */
        suspend fun body(sheet: String, range: String, expected: List<String>, keys: List<Int>): List<List<Any?>> {
            val all = read(token, id, "'$sheet'!$range")
            if (all.isEmpty()) return all
            val h = SheetGuard.header(all[0], expected, keys)
            if (h == SheetGuard.Header.OK || (interrupted && h != SheetGuard.Header.SHIFTED)) return all.drop(1)
            val p = SheetGuard.headerProblem(sheet, all[0])
            if (p.decided(decisions) == null) throw SheetBlocked(p)
            used += p to SheetGuard.Side.PHONE
            return emptyList()
        }
        val accSheet = body(SheetRows.ACCOUNTS, "A1:M", SheetRows.ACCOUNTS_HEADER, SheetGuard.ACCOUNT_KEYS)
        val catRows = body(SheetRows.CATEGORIES, "A1:K", SheetRows.categoriesHeader(base), SheetGuard.CATEGORY_KEYS)
        val tripRows = try { read(token, id, "'${SheetRows.TRIPS}'!A2:N200") } catch (_: GoogleApiException) { emptyList() /* листа ещё нет */ }

        // операции: что принять, что удалить — или остановиться
        val local = dao.operationsOnce().associateBy { it.id }
        val nowCats = dao.categoriesOnce().associateBy { it.id }
        val nowAccs = dao.allAccountsOnce().associateBy { it.id }
        val nowTrips = dao.tripsOnce().associateBy { it.id }
        val oldIds = parseIds(prefs.sheetNewIds, id)
        val plan = SheetGuard.planOps(SheetGuard.OpsInput(opsSheet, hashes, local, dao.deletedOperationIds().toHashSet(),
            { SheetRows.opRow(it, nowCats, nowAccs, sheetTz, nowTrips) }, base, sheetTz, tz, decisions, oldIds, interrupted,
            prefs.lastSync.takeIf { it > 0 } ?: Long.MAX_VALUE))
        plan.problem?.let { throw SheetBlocked(it) }
        val accNames = nowAccs.values.filter { !it.deleted }.map { it.name.trim().lowercase() }.toHashSet() +
            accSheet.filter { SheetRows.str(it.getOrNull(0)) !in nowAccs && SheetRows.str(it.getOrNull(9)).isEmpty() }.map { SheetRows.str(it.getOrNull(1)).lowercase() }
        val accIds = nowAccs.keys + accSheet.map { SheetRows.str(it.getOrNull(0)) }
        val trPlan = SheetGuard.planTransfers(trSheet, dao.transfersOnce().map { it.id }.toHashSet(), dao.deletedTransferIds().toHashSet(),
            { aid, name -> (aid.isNotEmpty() && aid in accIds) || (name.isNotEmpty() && name.lowercase() in accNames) },
            sheetTz, tz, decisions, oldIds, interrupted)
        trPlan.problem?.let { throw SheetBlocked(it) }
        used += plan.used; trPlan.used?.let { used += it }

        // владелец выбрал сторону: то, что будет стёрто, сначала сохраняется
        if (used.any { (p, side) -> side == SheetGuard.Side.PHONE && p.kind != SheetGuard.Kind.MISSING && p.kind != SheetGuard.Kind.CONFLICT }) copySheet(token, id)
        if (used.any { (p, side) -> side == SheetGuard.Side.TABLE && p.kind != SheetGuard.Kind.CONFLICT }) saveSafety(token, listAppData(token))

        // новая строка в чужой валюте без курса и пересчёта: берём курс дня, нет и его — останавливаемся (1:1 не записываем)
        val dayRates = HashMap<String, Double>()
        for (t in plan.take) if (t.existing == null) {
            val r = t.cells; val name = SheetRows.str(r.getOrNull(8))
            val cur = SheetRows.str(r.getOrNull(4)).uppercase().ifEmpty {
                (nowAccs[SheetRows.str(r.getOrNull(14))] ?: nowAccs.values.firstOrNull { !it.deleted && it.name.equals(name, true) })?.currency
                    ?: accSheet.firstOrNull { SheetRows.str(it.getOrNull(1)).equals(name, true) }?.let { SheetRows.str(it.getOrNull(2)).uppercase() }.orEmpty()
            }.ifEmpty { base }
            val hasRate = (SheetRows.num(r.getOrNull(6)) ?: 0.0) > 0 || (SheetRows.num(r.getOrNull(5)) ?: 0.0) * t.amount > 0
            if (cur == base || hasRate) continue
            dayRates[t.id] = Rates.rate(dao, t.date, cur, base)
                ?: throw Exception("строка ${t.row} «Операций»: нет курса $cur → $base. Впишите курс в столбец G и синхронизируйте ещё раз. ZENI ничего не изменил")
        }

        // ID новых строк — до записи операций: оборвётся дальше — повтор узнает те же строки и не запишет трату ещё раз
        prefs.sheetNewIds = JSONObject().put("sheet", id).put("ids", JSONObject((plan.newIds + trPlan.newIds) as Map<*, *>)).toString()
        val n = MonetaApp.instance.db.withTransaction { applyPull(dao, base, sheetTz, accSheet, catRows, tripRows, plan, trPlan, dayRates) }
        return Pulled(n, SheetGuard.print(opsSheet, trSheet))
    }

    private fun parseIds(json: String, sheet: String): Map<String, String> = try {
        val o = JSONObject(json)
        if (o.optString("sheet") != sheet) emptyMap()
        else o.getJSONObject("ids").let { m -> m.keys().asSequence().associateWith { m.getString(it) } }
    } catch (_: Exception) { emptyMap() }

    /** Копия файла таблицы на Диске перед тем, как стереть из неё то, что ZENI не принял */
    private suspend fun copySheet(token: String, id: String) {
        val day = java.text.SimpleDateFormat("dd.MM.yyyy HH:mm", java.util.Locale.US).format(java.util.Date())
        val copy = Http.json("POST", "$DRIVE/files/$id/copy?fields=id", token, JSONObject()
            .put("name", "${SheetFormat.TITLE} (копия перед записью с телефона $day)").put("appProperties", JSONObject().put("moneta", "backup")))
        if (copy?.optString("id").isNullOrEmpty()) throw java.io.IOException("не удалось сделать копию таблицы")
    }

    private suspend fun applyPull(
        dao: MonetaDao, base: String, tz: TimeZone, accSheet: List<List<Any?>>, catRows: List<List<Any?>>, tripRows: List<List<Any?>>,
        plan: SheetGuard.OpsPlan, trPlan: SheetGuard.TransfersPlan, dayRates: Map<String, Double>
    ): Int {
        var changes = 0
        var unresolvedTransfers = trPlan.used?.takeIf { it.first.kind == SheetGuard.Kind.TRANSFERS }?.let { 1 } ?: 0
        val accs = dao.accountsOnce().toMutableList()
        // все счета, включая закрытые: связи в истории ищем по ID
        val allAcc = dao.allAccountsOnce().associateBy { it.id }.toMutableMap()
        val cats = dao.categoriesOnce().toMutableList()
        // удалённое в приложении (в т.ч. «Импорт → Заменить все данные») из таблицы не возвращаем
        // + стандартный набор новой установки, заменённый полным восстановлением из копии (не возвращаем его из таблицы)
        val skip = MonetaApp.instance.prefs.syncSkipIds
        val goneAcc = dao.deletedAccountIds().toHashSet() + skip
        val goneCat = dao.deletedCategoryIds().toHashSet() + skip
        val goneTrips = dao.deletedTripIds().toHashSet()

        // Счета и категории: только добавляем отсутствующие (нужно при восстановлении на новом телефоне)
        // A…L: в старых таблицах столбцов «Тип» и «Избранное» нет — тогда «Не указан» и не избранный
        for (r in accSheet) {
            val aid = SheetRows.str(r.getOrNull(0)); val name = SheetRows.str(r.getOrNull(1))
            val closed = SheetRows.str(r.getOrNull(9)).isNotEmpty()
            if (name.isEmpty() || aid in goneAcc || allAcc.containsKey(aid)) continue
            // закрытый счёт восстанавливаем закрытым — чтобы история переводов не потеряла его, а баланс не изменился
            if (!closed && accs.any { it.name.equals(name, true) }) continue
            val a = AccountEntity(
                id = aid.ifEmpty { newId() }, name = name, currency = SheetRows.str(r.getOrNull(2)).uppercase().ifEmpty { base },
                initialBalance = SheetRows.num(r.getOrNull(3)) ?: 0.0, hidden = SheetRows.str(r.getOrNull(6)).isNotEmpty(),
                icon = SheetRows.str(r.getOrNull(7)).ifEmpty { Importer.guessIcon(name, true) },
                aliases = SheetRows.str(r.getOrNull(8)), deleted = closed,
                kind = AccountKind.parse(SheetRows.str(r.getOrNull(10))), favorite = SheetRows.str(r.getOrNull(11)).isNotEmpty(),
                sort = SheetRows.num(r.getOrNull(12))?.toInt() ?: 0
            )
            dao.upsertAccount(a); allAcc[a.id] = a; if (!closed) accs.add(a); changes++
        }
        // дубль — тот же ID или тот же тип + название + родитель: одинаковые подкатегории у разных родителей
        // (Здоровье › 7-Eleven и Продукты › 7-Eleven) импортируются обе. Родитель проставляется вторым проходом,
        // поэтому для только что добавленных берём его название из листа
        val sheetParent = HashMap<String, String>()
        fun parentNameOf(c: CategoryEntity): String =
            sheetParent[c.id] ?: c.parentId?.let { pid -> cats.firstOrNull { it.id == pid }?.name } ?: ""
        for (r in catRows) {
            val cid = SheetRows.str(r.getOrNull(0)); val name = SheetRows.str(r.getOrNull(1))
            val type = SheetRows.typeFrom(SheetRows.str(r.getOrNull(2)))
            val pName = SheetRows.str(r.getOrNull(5))
            if (name.isEmpty() || cid in goneCat || CatMatch.sheetDuplicate(cats, ::parentNameOf, cid, type, name, pName)) continue
            val color = SheetRows.str(r.getOrNull(4)).removePrefix("#").toLongOrNull(16)?.let { it or 0xFF000000 } ?: 0xFF9AA5A0
            val c = CategoryEntity(
                id = cid.ifEmpty { newId() }, name = name, type = type,
                icon = SheetRows.str(r.getOrNull(3)).ifEmpty { Importer.guessIcon(name) }, color = color,
                sort = SheetRows.num(r.getOrNull(10))?.toInt() ?: 0
            )
            dao.upsertCategory(c); cats.add(c); sheetParent[c.id] = pName; changes++
        }
        // Родитель (подкатегории) — по названию из колонки «Родитель», только если у категории его ещё нет
        for (r in catRows) {
            val pName = SheetRows.str(r.getOrNull(5)); if (pName.isEmpty()) continue
            val type = SheetRows.typeFrom(SheetRows.str(r.getOrNull(2)))
            val c = cats.firstOrNull { it.id == SheetRows.str(r.getOrNull(0)) } ?: continue
            val p = cats.firstOrNull { it.type == type && it.parentId == null && it.name.equals(pName, true) && it.id != c.id } ?: continue
            if (c.parentId == null && cats.none { it.parentId == c.id }) {
                val nc = c.copy(parentId = p.id, updatedAt = System.currentTimeMillis())
                dao.upsertCategory(nc); cats[cats.indexOf(c)] = nc; changes++
            }
        }

        suspend fun account(name: String, cur: String): AccountEntity {
            accs.firstOrNull { it.name.equals(name.trim(), true) }?.let { return it }
            val a = AccountEntity(name = name.trim().ifEmpty { "Без счёта" }, currency = cur.ifEmpty { base },
                icon = Importer.guessIcon(name, true))
            dao.upsertAccount(a); accs.add(a)
            return a
        }

        /** Категория строки: H — название, Q — основная категория (CatMatch); недостающее создаётся, ничего не объединяется */
        suspend fun category(name: String, root: String, type: String, current: CategoryEntity?): CategoryEntity {
            val pick = CatMatch.resolve(cats, type, name, root, current) { n ->
                CategoryEntity(name = n, type = type, icon = Importer.guessIcon(n), color = PALETTE_FALLBACK[cats.size % PALETTE_FALLBACK.size])
            }
            pick.created.forEach { dao.upsertCategory(it); cats.add(it) }
            return pick.cat
        }

        // Поездки: добавляем отсутствующие из списка вверху листа «Путешествия»
        val trips = dao.tripsOnce().toMutableList()
        for (r in tripRows) {
            val tid = SheetRows.str(r.getOrNull(0))
            if (tid.isEmpty()) break // список закончился — дальше таблицы по поездкам
            if (tid in goneTrips || trips.any { it.id == tid }) continue
            val start = SheetRows.num(r.getOrNull(4))?.let { SheetRows.serialToMs(it, tz) } ?: continue
            val t = TripEntity(id = tid, name = SheetRows.str(r.getOrNull(1)), country = SheetRows.str(r.getOrNull(2)),
                currency = SheetRows.str(r.getOrNull(3)).uppercase().ifEmpty { base }, start = start,
                end = SheetRows.num(r.getOrNull(5))?.let { SheetRows.serialToMs(it, tz) })
            dao.upsertTrip(t); trips.add(t); changes++
            // режим привязки — из столбца N, если его нет на телефоне
            SheetRows.str(r.getOrNull(13)).let { m -> TripRules.Mode.values().firstOrNull { it.name == m } }
                ?.let { m -> TripRules.merge(org.json.JSONObject().put(tid, org.json.JSONObject().put("mode", m.name)).toString()) }
        }

        // Операции
        for (t in plan.take) {
            val r = t.cells; val existing = t.existing
            val date = t.date; val amount = t.amount; val type = t.type
            val accName = SheetRows.str(r.getOrNull(8))
            val curCell = SheetRows.str(r.getOrNull(4)).uppercase()
            // счёт: по ID из таблицы; если в таблице сменили название счёта на другой свой счёт — по названию
            val byId = allAcc[SheetRows.str(r.getOrNull(14))]
            val acc = when {
                byId != null && (accName.isEmpty() || accName.equals(byId.name, true)) -> byId
                accName.isNotEmpty() -> account(accName, curCell)
                byId != null -> byId
                else -> account(accName, curCell)
            }
            val cur = curCell.ifEmpty { acc.currency }
            // столбец Q (светлое оформление) — основная категория; Q в хеш строки не входит (OPS_W = 12)
            val cat = category(SheetRows.str(r.getOrNull(7)), SheetRows.str(r.getOrNull(16)), type,
                existing?.categoryId?.let { cid -> cats.firstOrNull { it.id == cid } })
            val (amountBase, rate) = baseAmount(amount, cur, base,
                // таблица посчитана в другой основной валюте: её курс и сумма не подходят, берётся курс самой операции
                if (plan.baseDiffers) null else dayRates[t.id] ?: SheetRows.num(r.getOrNull(6)), if (plan.baseDiffers) null else SheetRows.num(r.getOrNull(5)), existing)
            val op = (existing ?: OperationEntity(
                id = t.id, type = type, amount = amount, currency = cur, amountBase = amountBase,
                accountId = acc.id, categoryId = cat.id, date = date
            )).copy(
                type = type, amount = amount, currency = cur, amountBase = amountBase, rate = rate,
                accountId = acc.id, categoryId = cat.id, date = date,
                comment = SheetRows.str(r.getOrNull(9)), tags = SheetRows.str(r.getOrNull(10)),
                rateManual = cur != base, updatedAt = System.currentTimeMillis(), deleted = false,
                // поездка: по стабильному ID (столбец R, светлое оформление), иначе по названию (столбец N); пусто — без поездки
                tripId = SheetRows.str(r.getOrNull(17)).takeIf { tid -> tid.isNotEmpty() && trips.any { it.id == tid } }
                    ?: SheetRows.str(r.getOrNull(13)).takeIf { it.isNotEmpty() }
                    ?.let { n -> trips.firstOrNull { it.name.equals(n, true) }?.id } ?: existing?.tripId,
                // копия строки чеку не принадлежит
                receiptId = if (t.copy) null else SheetRows.str(r.getOrNull(15)).ifEmpty { null } ?: existing?.receiptId
            )
            dao.upsertOperation(op)
            changes++
        }
        // Строку удалили в таблице → удаляем и в приложении (массовую пропажу SheetGuard без решения владельца не пропустит)
        for (oid in plan.delete) { dao.deleteOperation(oid); changes++ }

        // Переводы: добавляем отсутствующие (восстановление и дописанные в таблице)
        for (t in trPlan.take) {
            val r = t.cells
            // Сначала по ID (в т.ч. закрытые счета), потом по названию. Пустое название и неизвестный ID —
            // не выдумываем счёт «Без счёта», а пропускаем строку (раньше так создавался фиктивный счёт)
            suspend fun side(nameCol: Int, curCol: Int, idCol: Int): AccountEntity? {
                allAcc[SheetRows.str(r.getOrNull(idCol))]?.let { return it }
                val n = SheetRows.str(r.getOrNull(nameCol))
                return if (n.isEmpty()) null else account(n, SheetRows.str(r.getOrNull(curCol)).uppercase())
            }
            val from = side(2, 5, 9); val to = side(3, 7, 10)
            if (from == null || to == null) { unresolvedTransfers++; continue }
            dao.upsertTransfer(TransferEntity(t.id, from.id, to.id, t.from, t.to, t.date,
                SheetRows.str(r.getOrNull(8))))
            changes++
        }
        if (unresolvedTransfers > 0) android.util.Log.w("ZENI", "Переводы без счёта в таблице, не восстановлены: $unresolvedTransfers")
        lastUnresolved = unresolvedTransfers
        return changes
    }

    private val PALETTE_FALLBACK = listOf(0xFFF2B655, 0xFFE8774A, 0xFF4E9BE8, 0xFF4CC38A, 0xFFC59BE8, 0xFF3FC1C9)

    /** Сумма в основной валюте после правки в таблице: смотрим, что именно поменяли — курс или сумму */
    fun baseAmount(amount: Double, cur: String, base: String, rateCell: Double?, baseCell: Double?, existing: OperationEntity?): Pair<Double, Double> {
        if (cur == base) return amount to 1.0
        val r = rateCell?.takeIf { it > 0 }
        val b = baseCell?.takeIf { it * amount > 0 }   // у возврата покупки и сумма, и пересчёт отрицательные
        if (existing == null) return when {   // новая строка с компьютера
            r != null -> amount * r to r
            b != null -> b to b / amount
            else -> amount to 1.0
        }
        val rateChanged = r != null && Math.abs(r - existing.rate) > 1e-9
        val baseChanged = b != null && Math.abs(b - existing.amountBase) > 0.005
        val amountChanged = Math.abs(amount - existing.amount) > 0.001
        return when {
            rateChanged -> amount * r!! to r
            baseChanged -> b!! to b / amount
            amountChanged -> amount * existing.rate to existing.rate
            else -> existing.amountBase to existing.rate
        }
    }

    // ======================= Записать всё в таблицу =======================

    /** Записывает всё в таблицу. Возвращает ошибку оформления сводок (данные при этом уже записаны) или null. */
    private suspend fun push(
        dao: MonetaDao, token: String, id: String, base: String, tz: TimeZone, hashes: MutableMap<String, String>,
        beforeClear: suspend () -> Unit, afterWrite: suspend () -> Unit
    ): String? {
        val accs = dao.accountsOnce()
        val cats = dao.categoriesOnce()
        val ops = dao.operationsOnce().sortedByDescending { it.date }
        val trs = dao.transfersOnce().sortedByDescending { it.date }
        val rates = dao.latestRates().first()
        val bal = balances(accs, ops, trs)
        val catMap = cats.associateBy { it.id }
        val accMap = accs.associateBy { it.id }

        val trips = dao.tripsOnce()
        val tripMap = trips.associateBy { it.id }
        // имена закрытых счетов тоже нужны: иначе в истории пустые ячейки «Со счёта / На счёт»
        val closedAcc = dao.allAccountsOnce().filter { it.deleted }
        val allAccMap = accMap + closedAcc.associateBy { it.id }
        val opRows = ops.map { SheetRows.opRow(it, catMap, allAccMap, tz, tripMap) }
        hashes.clear()
        ops.forEachIndexed { i, o -> hashes[o.id] = SheetRows.hash(opRows[i], OPS_W) }

        val accRows = accs.map { a ->
            SheetRows.accountRow(a, bal[a.id] ?: 0.0, Rates.convertLatest(rates, bal[a.id] ?: 0.0, a.currency, base))
        }
        // закрытые счета — в конце списка с пометкой «Закрыт» (остаток по ним уже переведён или списан)
        val closedBal = balances(closedAcc, ops, trs)
        val closedRows = closedAcc.map { a -> SheetRows.accountRow(a, closedBal[a.id] ?: 0.0, null) }
        // в таблицу — только сохранённые чеки; распознаваемые и отклонённые остаются на телефоне
        val receipts = dao.receiptsOnce().filter { it.status == ReceiptStatus.CONFIRMED }
        val tripSheet = TripTables.build(trips, ops, cats, rates, base, tz, budgets = dao.budgetsOnce())
        // сводки пишем только на листы, которые есть в таблице (по id — даже если лист переименовали)
        val sheets = info(token, id).associateBy { it.id }
        val boards = Boards.all(Boards.Input(ops, trs, cats, accs, bal, rates, dao.budgetsOnce(), dao.recurringOnce(),
            trips, receipts.size, base, tz = tz)).filter { sheets.containsKey(it.sheetId) }
        fun title(b: Board) = sheets[b.sheetId]?.title?.replace("'", "''") ?: b.title
        val stats = SheetRows.catStats(ops, range(PeriodType.MONTH, -11).from)

        val data = JSONArray()
        fun put(range: String, rows: List<List<Any>>) {
            data.put(JSONObject().put("range", range).put("values", JSONArray(rows.map { JSONArray(it) })))
        }
        put("'${SheetRows.OPS}'!A1", listOf(SheetRows.opsHeader(base)) + opRows)
        put("'${SheetRows.TRANSFERS}'!A1", listOf(SheetRows.TRANSFERS_HEADER) + trs.map { SheetRows.transferRow(it, allAccMap, tz) })
        put("'${SheetRows.ACCOUNTS}'!A1", listOf(SheetRows.ACCOUNTS_HEADER) + accRows + closedRows)
        put("'${SheetRows.CATEGORIES}'!A1", listOf(SheetRows.categoriesHeader(base)) + cats.map { c ->
            SheetRows.categoryRow(c, c.parentId?.let { p -> cats.firstOrNull { it.id == p }?.name } ?: "", stats[c.id], tz) })
        put("'${SheetRows.RECEIPTS}'!A1", listOf(SheetRows.RECEIPTS_HEADER) + receipts.map { SheetRows.receiptRow(it, accMap, tz) })
        put("'${SheetRows.TRIPS}'!A1", tripSheet.rows)
        boards.forEach { b -> put("'${title(b)}'!A1", b.values()) }
        // позиции чеков и продавцы — отдельными листами, связи по ID
        val opById = ops.associateBy { it.id }
        sheets[ReceiptTables.ITEMS_ID]?.let { sh ->
            put("'${sh.title}'!A1", listOf(ReceiptTables.ITEMS_HEADER) + ReceiptTables.items(receipts, opById, catMap, allAccMap, tz))
        }
        sheets[ReceiptTables.MERCHANTS_ID]?.let { sh ->
            put("'${sh.title}'!A1", listOf(ReceiptTables.MERCHANTS_HEADER) +
                ReceiptTables.merchants(receipts, ops.filter { it.receiptId != null }.groupBy { it.receiptId!! }, catMap, base, tz))
        }

        val clear = JSONObject().put("ranges", JSONArray(listOf(
            "'${SheetRows.RECEIPTS}'!A1:I", "'${SheetRows.TRIPS}'!A1:N2000",
            "'${SheetRows.OPS}'!A1:R", "'${SheetRows.TRANSFERS}'!A1:K", "'${SheetRows.ACCOUNTS}'!A1:L",
            "'${SheetRows.CATEGORIES}'!A1:J"
        ) + listOfNotNull(
            sheets[ReceiptTables.ITEMS_ID]?.let { "'${it.title}'!A1:S" }, sheets[ReceiptTables.MERCHANTS_ID]?.let { "'${it.title}'!A1:J" }
        ) + boards.map { "'${title(it)}'!A1:Z3000" }))
        beforeClear()
        rewrite(token, id, clear, data, afterWrite)

        // Оформление сводок и графики — заново. Если Google что-то не примет, данные всё равно уже записаны.
        val req = JSONArray()
        fun add(a: JSONArray) { for (k in 0 until a.length()) req.put(a.get(k)) }
        add(SheetFormat.tripsFormat(tripSheet))
        boards.forEach { b -> add(SheetFormat.board(b, sheets[b.sheetId]?.charts ?: emptyList())) }
        return try {
            Http.json("POST", "$SHEETS/$id:batchUpdate", token, JSONObject().put("requests", req)); null
        } catch (e: GoogleApiException) {
            if (e.code == 401) throw e
            android.util.Log.w("ZENI", "Оформление сводок: ${e.message}")
            Http.short(e)
        }
    }

    /** Очистка и запись — не прерываются новой синхронизацией: иначе таблица осталась бы пустой до следующей */
    private suspend fun rewrite(token: String, id: String, clear: JSONObject, data: JSONArray, afterWrite: suspend () -> Unit) =
        kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
            Http.json("POST", "$SHEETS/$id/values:batchClear", token, clear)
            Http.json("POST", "$SHEETS/$id/values:batchUpdate", token, JSONObject().put("valueInputOption", "RAW").put("data", data))
            afterWrite()
        }

    // ======================= Раскладка таблицы =======================

    private suspend fun info(token: String, id: String): List<SheetFormat.SheetInfo> = SheetFormat.parseInfo(Http.json("GET",
        "$SHEETS/$id?fields=" + Http.enc("sheets(properties(sheetId,title,gridProperties(columnCount)),bandedRanges(bandedRangeId),conditionalFormats(booleanRule(condition(type))),charts(chartId))"),
        token))

    /**
     * Приводит таблицу к нынешней раскладке: имя «ZENI — мои финансы», порядок и оформление листов.
     * Один раз для каждой таблицы и версии раскладки, а также если пользователь удалил какой-то лист.
     */
    private suspend fun ensureLayout(token: String, id: String) {
        val prefs = MonetaApp.instance.prefs
        val sheets = info(token, id)
        val missing = SheetFormat.SHEETS.any { d -> sheets.none { it.id == d.id } }
        val mark = "${SheetFormat.LAYOUT}:$id"
        if (!missing && prefs.sheetLayout == mark) return
        Http.json("POST", "$SHEETS/$id:batchUpdate", token, JSONObject().put("requests", SheetFormat.layout(sheets)))
        try {
            Http.json("POST", "$SHEETS/$id:batchUpdate", token, JSONObject().put("requests", SheetFormat.theme()))
        } catch (e: GoogleApiException) { if (e.code == 401) throw e }
        // лист «Анализ»: формулы и фильтры. Ошибка здесь не мешает синхронизации данных
        try { writeAnalysis(token, id) } catch (e: GoogleApiException) {
            if (e.code == 401) throw e
            android.util.Log.w("ZENI", "Лист «Анализ»: ${e.message}")
        }
        // имя файла на Диске — то же
        try { Http.json("PATCH", "$DRIVE/files/$id", token, JSONObject().put("name", SheetFormat.TITLE)) } catch (_: Exception) {}
        prefs.sheetLayout = mark
    }

    /** Лист «Анализ»: выбранные владельцем фильтры сохраняются, остальное пишется заново (формулы — USER_ENTERED) */
    private suspend fun writeAnalysis(token: String, id: String, p: SheetFormat.Pal = SheetFormat.DARK) {
        val t = "'${Analysis.TITLE}'"
        val keep = try { read(token, id, "$t!${Analysis.RANGE_INPUTS}").map { it.getOrNull(0) } } catch (_: Exception) { emptyList() }
        Http.json("POST", "$SHEETS/$id/values:batchClear", token, JSONObject().put("ranges", JSONArray(listOf("$t!A1:AB600"))))
        val base = MonetaApp.instance.prefs.baseCurrency
        val year = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
        val locale = try {
            Http.json("GET", "$SHEETS/$id?fields=properties.locale", token)?.optJSONObject("properties")?.optString("locale") ?: ""
        } catch (_: Exception) { "" }.ifEmpty { "ru_RU" }
        val data = JSONArray(Analysis.cellsFor(base, year, keep, locale).map { (a1, rows) ->
            JSONObject().put("range", "$t!$a1").put("values", JSONArray(rows.map { JSONArray(it) }))
        })
        Http.json("POST", "$SHEETS/$id/values:batchUpdate", token,
            JSONObject().put("valueInputOption", "USER_ENTERED").put("data", data))
        Http.json("POST", "$SHEETS/$id:batchUpdate", token, JSONObject().put("requests", SheetFormat.analysis(emptyList(), p)))
    }

    // ======================= Professional Light =======================

    /** 2 — пункт «Все» в фильтрах; при переходе строки фильтров приводятся к значениям по умолчанию */
    const val PRO_LAYOUT = 3     // 3 — Travel Engine 2.0: «ID поездки» в «Операциях», итоги на листе «Путешествия»
    const val TEST_TITLE = "ZENI — тест светлого оформления"

    /**
     * Тестовая таблица с оформлением Professional Light (ТЗ, раздел 11): отдельный файл на Диске, только запись из приложения —
     * из неё ничего не читается, основная таблица и её синхронизация не меняются. Повторный запуск обновляет тот же файл.
     */
    suspend fun runTest(ctx: Context): Result = mutex.withLock {
        val prefs = MonetaApp.instance.prefs
        try {
            val token = GoogleAuth.silentToken(ctx) ?: return@withLock Result(false, "Нужно заново войти в Google", true)
            val tz = TimeZone.getDefault()
            var id = prefs.testSheetId
            if (id.isNotEmpty()) {
                val f = try { Http.json("GET", "$DRIVE/files/$id?fields=id,trashed", token) } catch (e: GoogleApiException) { if (e.code == 404) null else throw e }
                if (f == null || f.optBoolean("trashed")) id = ""
            }
            if (id.isEmpty()) {
                val body = JSONObject().put("properties", JSONObject().put("title", TEST_TITLE).put("locale", "ru_RU").put("timeZone", tz.id))
                    .put("sheets", JSONArray(listOf(sheet(0, SheetRows.DASH, 26, 0))))
                val r = Http.json("POST", SHEETS, token, body)!!
                id = r.getString("spreadsheetId")
                Http.json("PATCH", "$DRIVE/files/$id", token, JSONObject().put("appProperties", JSONObject().put("moneta", "test")))
                prefs.testSheetId = id
                prefs.testSheetUrl = r.optString("spreadsheetUrl", "https://docs.google.com/spreadsheets/d/$id")
            }
            ensureLayoutPro(token, id, TEST_TITLE, main = false)
            val err = pushPro(MonetaApp.dao, token, id, prefs.baseCurrency, tz, HashMap())
            Result(true, "Тестовая таблица обновлена" + (err?.let { " (оформление не применилось: $it)" } ?: ""))
        } catch (e: GoogleApiException) {
            if (e.code == 401) Result(false, "Нужно заново войти в Google", true) else Result(false, "Ошибка Google: ${e.message?.take(160)}")
        } catch (e: java.io.IOException) { Result(false, "Нет интернета") }
        catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (e: Exception) { Result(false, "Ошибка: ${e.message?.take(160)}") }
    }

    /**
     * Раскладка Professional Light: один раз на версию для каждой таблицы (и если пропал лист).
     * Для основной таблицы перед первым применением делается копия файла на Диске (ТЗ, раздел 11).
     * Фильтры владельца сохраняются; при первом применении год по умолчанию — текущий.
     */
    private suspend fun ensureLayoutPro(token: String, id: String, title: String, main: Boolean) {
        val prefs = MonetaApp.instance.prefs
        val sheets = info(token, id)
        val missing = Pro.SHEETS.any { d -> sheets.none { it.id == d.id } }
        val mark = "P$PRO_LAYOUT:$id"
        if (!missing && prefs.sheetLayoutPro.split(';').contains(mark)) return
        if (main && !prefs.lightBackupDone.split(';').contains(id)) {
            val day = java.text.SimpleDateFormat("dd.MM.yyyy", java.util.Locale.US).format(java.util.Date())
            val copy = Http.json("POST", "$DRIVE/files/$id/copy?fields=id", token,
                JSONObject().put("name", "${SheetFormat.TITLE} (копия до светлого оформления $day)")
                    .put("appProperties", JSONObject().put("moneta", "backup")))
            if (copy?.optString("id").isNullOrEmpty()) throw java.io.IOException("не удалось сделать копию таблицы перед новым оформлением")
            prefs.lightBackupDone = (prefs.lightBackupDone.split(';').filter { it.isNotEmpty() } + id).joinToString(";")
        }
        Http.json("POST", "$SHEETS/$id:batchUpdate", token, JSONObject().put("requests", ProFormat.layout(sheets, title)))
        try { Http.json("POST", "$SHEETS/$id:batchUpdate", token, JSONObject().put("requests", ProFormat.theme())) }
        catch (e: GoogleApiException) { if (e.code == 401) throw e }
        // Фильтры. Сохраняются между синхронизациями; при первом применении и при смене версии раскладки строка фильтров
        // очищается целиком: на месте строки 6 у прежнего (тёмного) оформления стояли карточки с числами, и они попадали
        // в фильтры (год «6675307», дата «30.12.1899»). Значения по умолчанию: текущий год, остальное — «Все».
        val year = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
        val prev = prefs.sheetLayoutPro.split(';').firstOrNull { it.endsWith(":$id") }
        if (prev == null || prev.startsWith("P1:")) {                // только при переходе с тёмного оформления — фильтры владельца не сбрасываются
            Http.json("POST", "$SHEETS/$id/values:batchClear", token, JSONObject().put("ranges", JSONArray(listOf(
                "'${SheetRows.DASH}'!A6:Z6", "'${Pro.OVERVIEW}'!A6:Z6"))))
            val all = Pro.ALL
            val data = JSONArray()
                .put(JSONObject().put("range", "'${SheetRows.DASH}'!B6:H6").put("values", JSONArray(listOf(JSONArray(listOf(year, all, "", "", all, all, all))))))
                .put(JSONObject().put("range", "'${Pro.OVERVIEW}'!B6:C6").put("values", JSONArray(listOf(JSONArray(listOf(year, all))))))
            Http.json("POST", "$SHEETS/$id/values:batchUpdate", token, JSONObject().put("valueInputOption", "RAW").put("data", data))
        }
        try { writeAnalysis(token, id, SheetFormat.LIGHT) } catch (e: GoogleApiException) { if (e.code == 401) throw e }
        try { Http.json("PATCH", "$DRIVE/files/$id", token, JSONObject().put("name", title)) } catch (_: Exception) {}
        prefs.sheetLayoutPro = (prefs.sheetLayoutPro.split(';').filter { it.isNotEmpty() && !it.endsWith(":$id") } + mark).joinToString(";")
    }

    /**
     * Запись в оформлении Professional Light: технические листы (те же столбцы, что и раньше, + в «Операциях» столбец Q —
     * категория верхнего уровня), «Бюджеты» и «Регулярные» — строгими таблицами, «Дашборд» и «Финансовый обзор»,
     * скрытый «Расчёты». Строки фильтров не очищаются. Формулы — USER_ENTERED, с разделителями по языку таблицы.
     */
    private suspend fun pushPro(
        dao: MonetaDao, token: String, id: String, base: String, tz: TimeZone, hashes: MutableMap<String, String>,
        beforeClear: suspend () -> Unit = {}, afterWrite: suspend () -> Unit = {}
    ): String? {
        val accs = dao.accountsOnce()
        val cats = dao.categoriesOnce()
        val ops = dao.operationsOnce().sortedByDescending { it.date }
        val trs = dao.transfersOnce().sortedByDescending { it.date }
        val rates = dao.latestRates().first()
        val bal = balances(accs, ops, trs)
        val catMap = cats.associateBy { it.id }
        val accMap = accs.associateBy { it.id }
        val trips = dao.tripsOnce()
        val tripMap = trips.associateBy { it.id }
        val closedAcc = dao.allAccountsOnce().filter { it.deleted }
        val allAccMap = accMap + closedAcc.associateBy { it.id }
        val receipts = dao.receiptsOnce().filter { it.status == ReceiptStatus.CONFIRMED }
        val input = Boards.Input(ops, trs, cats, accs, bal, rates, dao.budgetsOnce(), dao.recurringOnce(), trips, receipts.size, base, tz = tz)
        val opRows = ops.map { SheetRows.opRow(it, catMap, allAccMap, tz, tripMap) + Pro.rootOf(it, input) + (it.tripId ?: "") }
        hashes.clear()
        ops.forEachIndexed { i, o -> hashes[o.id] = SheetRows.hash(opRows[i], OPS_W) }
        val accRows = accs.map { a -> SheetRows.accountRow(a, bal[a.id] ?: 0.0, Rates.convertLatest(rates, bal[a.id] ?: 0.0, a.currency, base)) }
        val closedBal = balances(closedAcc, ops, trs)
        val closedRows = closedAcc.map { a -> SheetRows.accountRow(a, closedBal[a.id] ?: 0.0, null) }
        val tripSheet = TripTables.build(trips, ops, cats, rates, base, tz, budgets = dao.budgetsOnce())
        val sheets = info(token, id).associateBy { it.id }
        fun t(sid: Int, def: String) = (sheets[sid]?.title ?: def).replace("'", "''")
        val stats = SheetRows.catStats(ops, range(PeriodType.MONTH, -11).from)
        val dash = Pro.dashboard(input); val over = Pro.overview(input); val calc = Pro.calc(input)
        val boards = listOf(dash, over).filter { sheets.containsKey(it.sheetId) }

        val clear = arrayListOf("'${SheetRows.RECEIPTS}'!A1:I", "'${SheetRows.TRIPS}'!A1:N2000", "'${SheetRows.OPS}'!A1:R",
            "'${SheetRows.TRANSFERS}'!A1:K", "'${SheetRows.ACCOUNTS}'!A1:L", "'${SheetRows.CATEGORIES}'!A1:J",
            "'${t(Boards.BUDGETS_ID, Boards.BUDGETS)}'!A1:Z3000", "'${t(Boards.RECURRING_ID, Boards.RECURRING)}'!A1:Z3000",
            "'${t(Pro.CALC_ID, Pro.CALC)}'!A1:AZ3000")
        sheets[ReceiptTables.ITEMS_ID]?.let { clear += "'${it.title}'!A1:S" }
        sheets[ReceiptTables.MERCHANTS_ID]?.let { clear += "'${it.title}'!A1:J" }
        boards.forEach { b -> b.writableRowBlocks(3000).forEach { rr -> clear += "'${t(b.sheetId, b.title)}'!A${rr.first + 1}:Z${rr.last + 1}" } }
        val data = JSONArray()
        fun put(range: String, rows: List<List<Any>>) { data.put(JSONObject().put("range", range).put("values", JSONArray(rows.map { JSONArray(it) }))) }
        put("'${SheetRows.OPS}'!A1", listOf(SheetRows.opsHeader(base) + Pro.OPS_ROOT_HEADER + Pro.OPS_TRIP_HEADER) + opRows)
        put("'${SheetRows.TRANSFERS}'!A1", listOf(SheetRows.TRANSFERS_HEADER) + trs.map { SheetRows.transferRow(it, allAccMap, tz) })
        put("'${SheetRows.ACCOUNTS}'!A1", listOf(SheetRows.ACCOUNTS_HEADER) + accRows + closedRows)
        put("'${SheetRows.CATEGORIES}'!A1", listOf(SheetRows.categoriesHeader(base)) + cats.map { c ->
            SheetRows.categoryRow(c, c.parentId?.let { p -> cats.firstOrNull { it.id == p }?.name } ?: "", stats[c.id], tz) })
        put("'${SheetRows.RECEIPTS}'!A1", listOf(SheetRows.RECEIPTS_HEADER) + receipts.map { SheetRows.receiptRow(it, accMap, tz) })
        put("'${SheetRows.TRIPS}'!A1", tripSheet.rows)
        put("'${t(Boards.BUDGETS_ID, Boards.BUDGETS)}'!A1", listOf(Pro.BUDGETS_HEADER) + Pro.budgetRows(input))
        put("'${t(Boards.RECURRING_ID, Boards.RECURRING)}'!A1", listOf(Pro.RECURRING_HEADER) + Pro.recurringRows(input))
        val opById = ops.associateBy { it.id }
        sheets[ReceiptTables.ITEMS_ID]?.let { sh -> put("'${sh.title}'!A1", listOf(ReceiptTables.ITEMS_HEADER) + ReceiptTables.items(receipts, opById, catMap, allAccMap, tz)) }
        sheets[ReceiptTables.MERCHANTS_ID]?.let { sh -> put("'${sh.title}'!A1", listOf(ReceiptTables.MERCHANTS_HEADER) +
            ReceiptTables.merchants(receipts, ops.filter { it.receiptId != null }.groupBy { it.receiptId!! }, catMap, base, tz)) }
        // пользовательские листы — блоками строк без строк фильтров
        (boards + calc).forEach { b ->
            // «Расчёты»: пустые ячейки не записываются (null — пропуск), иначе пустая строка мешает формулам QUERY раскрыться (#REF!)
            val grid = if (b === calc) b.values().map { row -> row.map { v -> if (v == "") JSONObject.NULL else v } } else b.values()
            b.writableRowBlocks(b.rows).forEach { rr -> put("'${t(b.sheetId, b.title)}'!A${rr.first + 1}", grid.subList(rr.first, rr.last + 1)) }
        }
        beforeClear()
        rewrite(token, id, JSONObject().put("ranges", JSONArray(clear)), data, afterWrite)

        // формулы — после значений, с разделителями по языку таблицы
        val locale = try { Http.json("GET", "$SHEETS/$id?fields=properties.locale", token)?.optJSONObject("properties")?.optString("locale") ?: "" }
            catch (_: Exception) { "" }.ifEmpty { "ru_RU" }
        val comma = Analysis.commaDecimal(locale)
        val fdata = JSONArray()
        (boards + calc).forEach { b -> b.formulaCells().forEach { (r, c, f) ->
            fdata.put(JSONObject().put("range", "'${t(b.sheetId, b.title)}'!${Pro.colA1(c)}${r + 1}")
                .put("values", JSONArray(listOf(JSONArray(listOf(Analysis.localize(f, comma)))))))
        } }
        if (fdata.length() > 0) Http.json("POST", "$SHEETS/$id/values:batchUpdate", token, JSONObject().put("valueInputOption", "USER_ENTERED").put("data", fdata))

        val req = JSONArray()
        fun add(a: JSONArray) { for (k in 0 until a.length()) req.put(a.get(k)) }
        add(SheetFormat.tripsFormat(tripSheet))
        add(ProFormat.calc(calc))
        boards.forEach { b -> add(ProFormat.board(b, sheets[b.sheetId]?.charts ?: emptyList())) }
        return try {
            Http.json("POST", "$SHEETS/$id:batchUpdate", token, JSONObject().put("requests", req)); null
        } catch (e: GoogleApiException) {
            if (e.code == 401) throw e
            android.util.Log.w("ZENI", "Оформление Professional Light: ${e.message}")
            Http.short(e)
        }
    }

    // ======================= Чеки: фото на Диск и лист «Чеки» =======================

    private suspend fun receiptsFolder(token: String): String {
        val prefs = MonetaApp.instance.prefs
        val known = prefs.receiptsFolderId
        if (known.isNotEmpty()) {
            try {
                val f = Http.json("GET", "$DRIVE/files/$known?fields=id,trashed", token)
                if (f != null && !f.optBoolean("trashed")) return known
            } catch (e: GoogleApiException) { if (e.code != 404) throw e }
        }
        val q = Http.enc("appProperties has { key='moneta' and value='receipts' } and trashed=false")
        val found = Http.json("GET", "$DRIVE/files?q=$q&spaces=drive&fields=files(id)&pageSize=5", token)
            ?.optJSONArray("files")?.optJSONObject(0)?.optString("id")
        val id = if (!found.isNullOrEmpty()) found else Http.json("POST", "$DRIVE/files?fields=id", token, JSONObject()
            .put("name", "ZENI — чеки").put("mimeType", "application/vnd.google-apps.folder")
            .put("appProperties", JSONObject().put("moneta", "receipts")))!!.getString("id")
        prefs.receiptsFolderId = id
        return id
    }

    /** Загружает на Диск фото чеков, которых там ещё нет. Возвращает количество. */
    private suspend fun uploadReceipts(dao: MonetaDao, token: String): Int {
        val pending = dao.receiptsOnce().filter { it.status == ReceiptStatus.CONFIRMED && it.driveFileId == null && File(it.imagePath).exists() }
        if (pending.isEmpty()) return 0
        val folder = receiptsFolder(token)
        var n = 0
        for (r in pending) {
            val name = com.kurmashev.moneta.receipt.ReceiptImage.driveName(Rates.day(r.date), r.store, moneyRaw(r.total, r.currency))
            val b = "moneta${System.nanoTime()}"
            val meta = JSONObject().put("name", name).put("parents", JSONArray(listOf(folder)))
                .put("description", "Чек: ${r.store}, ${moneyRaw(r.total, r.currency)}").toString()
            val head = "--$b\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n$meta\r\n--$b\r\nContent-Type: image/jpeg\r\n\r\n"
            val body = head.toByteArray() + File(r.imagePath).readBytes() + "\r\n--$b--".toByteArray()
            val res = Http.request("POST", "$UPLOAD/files?uploadType=multipart&fields=id", token, body, "multipart/related; boundary=$b")
            val fileId = JSONObject(res).getString("id")
            dao.upsertReceipt(r.copy(driveFileId = fileId, updatedAt = System.currentTimeMillis()))
            n++
        }
        return n
    }

    // ======================= Резервные копии (скрытая папка приложения) =======================

    data class BackupFile(val id: String, val name: String)

    suspend fun listBackups(token: String): List<BackupFile> {
        val r = Http.json("GET", "$DRIVE/files?spaces=appDataFolder&fields=files(id,name)&pageSize=200&orderBy=name%20desc", token)
        val arr = r?.optJSONArray("files") ?: return emptyList()
        return (0 until arr.length()).map { arr.getJSONObject(it) }.map { BackupFile(it.getString("id"), it.getString("name")) }
            .filter { it.name.startsWith("moneta-backup-") || it.name.startsWith(V9_FINAL_PREFIX) ||
                (it.name.startsWith(SAFETY_PREFIX) && !it.name.startsWith(SAFETY_KN_PREFIX)) }
    }

    const val NO_BASE_MESSAGE = "Первая настройка ZENI не закончена: выберите основную валюту. До этого ZENI ничего не пишет " +
        "ни в таблицу, ни в копии на Диске."

    const val RESTORE_OFFER_MESSAGE = "На Google Диске есть резервные копии ZENI. Откройте «Резервные копии» и восстановите нужную " +
        "или нажмите «Начать без копии». До вашего решения ZENI не меняет ни таблицу, ни копии на Диске."

    /** Состояние телефона перед полным восстановлением: отдельные файлы, их не перезаписывает копия дня и не удаляет хранение */
    const val SAFETY_PREFIX = "zeni-safety-"
    const val SAFETY_KN_PREFIX = "zeni-safety-kn-"

    /** Дата или время копии для экрана */
    fun backupLabel(name: String): String = when {
        name.startsWith(SAFETY_PREFIX) -> name.removePrefix(SAFETY_PREFIX).removeSuffix(".json").let { t ->
            // 2026-12-13-1530 → 2026-12-13 15:30
            if (t.length == 15) t.substring(0, 10) + " " + t.substring(11, 13) + ":" + t.substring(13) else t
        }
        else -> name.removePrefix("moneta-backup-").removePrefix(V9_FINAL_PREFIX).removeSuffix(".json")
    }

    /** Фото чека после восстановления на новом телефоне: берём с Google Диска по driveFileId */
    suspend fun fetchReceiptPhoto(ctx: Context, r: ReceiptEntity): Boolean {
        val fid = r.driveFileId ?: return false
        val token = GoogleAuth.silentToken(ctx) ?: return false
        val b = Http.bytes("$DRIVE/files/$fid?alt=media", token)
        val f = File(r.imagePath.ifEmpty { File(File(ctx.filesDir, "receipts").apply { mkdirs() }, "${r.id}.jpg").absolutePath })
        f.parentFile?.mkdirs(); f.writeBytes(b)
        if (r.imagePath.isEmpty()) MonetaApp.dao.upsertReceipt(r.copy(imagePath = f.absolutePath))
        return true
    }

    suspend fun downloadBackup(token: String, fileId: String): String =
        Http.request("GET", "$DRIVE/files/$fileId?alt=media", token, null, null)

    /** Все файлы копий в скрытой папке приложения (финансы, знания, манифесты) */
    private suspend fun listAppData(token: String): List<BackupFile> {
        val r = Http.json("GET", "$DRIVE/files?spaces=appDataFolder&fields=files(id,name)&pageSize=500&orderBy=name%20desc", token)
        val arr = r?.optJSONArray("files") ?: return emptyList()
        return (0 until arr.length()).map { arr.getJSONObject(it) }.map { BackupFile(it.getString("id"), it.getString("name")) }
    }

    /** Записать файл в скрытую папку: тот же день — перезаписать, иначе создать */
    private suspend fun putAppData(token: String, existing: List<BackupFile>, name: String, json: String) {
        val same = existing.firstOrNull { it.name == name }
        if (same != null) {
            Http.request("PATCH", "$UPLOAD/files/${same.id}?uploadType=media", token, json.toByteArray(), "application/json")
        } else {
            val b = "moneta${System.nanoTime()}"
            val meta = JSONObject().put("name", name).put("parents", JSONArray(listOf("appDataFolder"))).toString()
            val body = "--$b\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n$meta\r\n" +
                "--$b\r\nContent-Type: application/json\r\n\r\n$json\r\n--$b--"
            Http.request("POST", "$UPLOAD/files?uploadType=multipart", token, body.toByteArray(), "multipart/related; boundary=$b")
        }
    }

    const val KNOWLEDGE_PREFIX = "zeni-knowledge-"
    /** Последняя проверенная копия, сделанная версией с базой v9: хранится отдельно, не перезаписывается и не удаляется */
    const val V9_FINAL_PREFIX = "zeni-v9-final-"

    /**
     * Перед первой копией из базы v10: последняя копия v9 на Диске (формат ≤ 7) сохраняется отдельным файлом
     * zeni-v9-final-ДАТА.json — иначе её перезаписала бы копия того же дня. Копия проверяется (разбирается целиком).
     * Если сохранить не удалось — копия этого раза не делается (облако не перезаписывается), повтор при следующей синхронизации.
     */
    private suspend fun preserveV9(token: String, files: List<BackupFile>): Boolean {
        val p = MonetaApp.instance.getSharedPreferences("moneta", 0)
        if (p.getBoolean("v9final.done", false)) return true
        if (files.any { it.name.startsWith(V9_FINAL_PREFIX) }) { p.edit().putBoolean("v9final.done", true).apply(); return true }
        val last = files.filter { it.name.startsWith("moneta-backup-") }.maxByOrNull { it.name }
            ?: run { p.edit().putBoolean("v9final.done", true).apply(); return true }
        val text = try { downloadBackup(token, last.id) } catch (_: Exception) { return false }
        val o = try { JSONObject(text) } catch (_: Exception) { null }
        val ver = o?.optInt("version", 1) ?: return false
        if (ver >= 8) { p.edit().putBoolean("v9final.done", true).apply(); return true }   // уже копия из v10
        try { Backup.fromJson(text) } catch (_: Exception) { return false }                // проверка: копия читается целиком
        val name = V9_FINAL_PREFIX + last.name.removePrefix("moneta-backup-")
        putAppData(token, files, name, text)
        p.edit().putBoolean("v9final.done", true).putString("v9final.name", name)
            .putString("v9final.sha", com.kurmashev.moneta.knowledge.KnowledgeBackup.sha256(text)).apply()
        return true
    }
    const val MANIFEST_PREFIX = "zeni-manifest-"

    /**
     * Резервная копия (1.7): одно поколение — финансы (moneta-backup-ДАТА.json), знания (zeni-knowledge-ДАТА.json)
     * и манифест (zeni-manifest-ДАТА.json) с контрольными суммами. Манифест пишется последним: если загрузка
     * оборвалась, это видно при восстановлении.
     */
    private suspend fun backup(dao: MonetaDao, token: String, base: String, sheetId: String? = null) {
        val prefs = MonetaApp.instance.prefs
        val generation = java.util.UUID.randomUUID().toString()
        val day = Rates.day(System.currentTimeMillis())
        // счета — вместе с закрытыми: на них ссылается история переводов
        val json = financeJson(dao, base, generation)
        val counts = BackupSafety.counts(Backup.fromJson(json))
        // защита: последнюю исправную копию не перезаписываем внезапно опустевшими данными (решение владельца 14.12.2026)
        val prev = BackupSafety.Counts.parse(prefs.lastCopyCounts)
            ?: sheetId?.let { id -> try { BackupSafety.readOrder(vaultHeads(token, id)).firstOrNull()?.counts } catch (e: GoogleApiException) { if (e.code == 401) throw e; null } }
        val shrink = BackupSafety.shrinkReason(prev, counts)
        if (shrink != null && !prefs.allowShrinkOnce) {
            prefs.backupHeld = "Копия не обновлена: $shrink. Последняя исправная копия сохранена."
            android.util.Log.w("ZENI", prefs.backupHeld)
            return
        }
        prefs.allowShrinkOnce = false
        prefs.backupHeld = ""
        val knowledge = com.kurmashev.moneta.knowledge.KnowledgeBackup.toJson(MonetaApp.instance.db.kn(), generation)
        val finName = "moneta-backup-$day.json"
        val knName = "$KNOWLEDGE_PREFIX$day.json"
        val manName = "$MANIFEST_PREFIX$day.json"
        val files = listAppData(token)
        if (!preserveV9(token, files)) return
        putAppData(token, files, finName, json)
        putAppData(token, files, knName, knowledge)
        val kb = com.kurmashev.moneta.knowledge.KnowledgeBackup
        val manifest = JSONObject(kb.manifest(generation, listOf(
            kb.entry(finName, "finance", Backup.VERSION, json), kb.entry(knName, "knowledge", kb.VERSION, knowledge))))
            .put("counts", counts.json()).toString()
        putAppData(token, files, manName, manifest)
        prefs.lastCopyCounts = counts.json().toString()
        // та же копия — в скрытый лист таблицы (слоты A/B): восстановить можно и без копий на Диске (и наоборот — без таблицы)
        if (sheetId != null) try { writeVault(token, sheetId, json, knowledge, manifest, finName, knName, counts) } catch (e: GoogleApiException) {
            if (e.code == 401) throw e
            android.util.Log.w("ZENI", "Резерв в таблице: ${e.message}")
        }
        // Храним: все за 30 дней, по одной на неделю 12 недель, по одной на месяц 12 месяцев — для каждого вида файлов отдельно
        val all = listAppData(token)
        val today = Rates.day(System.currentTimeMillis())
        listOf("moneta-backup-", KNOWLEDGE_PREFIX, MANIFEST_PREFIX).forEach { prefix ->
            val group = all.filter { it.name.startsWith(prefix) }
            val keep = com.kurmashev.moneta.data.Retention.keep(group.map { it.name }, today)
            group.filter { it.name !in keep }.forEach {
                try { Http.request("DELETE", "$DRIVE/files/${it.id}", token, null, null) } catch (_: Exception) {}
            }
        }
    }

    /**
     * Восстановить набор копий за день выбранной финансовой копии: проверка манифеста и сумм, затем финансы, затем знания.
     * Без манифеста (копии до 1.7) — только финансы. Возвращает отчёт для экрана.
     */
    suspend fun restoreSet(token: String, finance: BackupFile): String {
        if (finance.name.startsWith(V9_FINAL_PREFIX)) {
            // копия v9: только финансы (знаний в v9 не было; файлы знаний того же дня — другого поколения)
            val t = try { downloadBackup(token, finance.id) } catch (e: Exception) { return "Не восстановлено: ${e.message}" }
            val c = Backup.fromJson(t)
            BackupSafety.baseMismatch(c, MonetaApp.instance.prefs.baseCurrency)?.let { return it }
            val n = Backup.restore(MonetaApp.dao, c)
            com.kurmashev.moneta.data.RestoreIssues.setNotes(listOf("копия версии с базой v9 — только финансы"))
            return "Восстановлено записей: $n" + restoreIssuesLine()
        }
        val day = finance.name.removePrefix("moneta-backup-").removeSuffix(".json")
        val all = listAppData(token)
        suspend fun text(name: String) = all.firstOrNull { it.name == name }?.let { try { downloadBackup(token, it.id) } catch (_: Exception) { null } }
        val finText = try { downloadBackup(token, finance.id) } catch (_: Exception) { null }
        val knName = "$KNOWLEDGE_PREFIX$day.json"
        val knText = text(knName)
        val manText = text("$MANIFEST_PREFIX$day.json")
        val kb = com.kurmashev.moneta.knowledge.KnowledgeBackup
        val chk = kb.check(manText, finText, knText, Backup.VERSION, finance.name, knName)
        if (!chk.financeOk) { com.kurmashev.moneta.data.RestoreIssues.setNotes(chk.problems); return "Не восстановлено: " + chk.problems.joinToString("; ") }
        val dao = MonetaApp.dao
        val content = Backup.fromJson(finText!!)
        BackupSafety.baseMismatch(content, MonetaApp.instance.prefs.baseCurrency)?.let { return it }
        val n = Backup.restore(dao, content)
        val out = StringBuilder("Восстановлено записей: $n")
        var knProblems: List<String>? = null
        if (chk.knowledgeOk && knText != null) {
            val live = dao.categoriesOnce().filter { !it.deleted }.map { it.id }.toHashSet()
            val db = MonetaApp.instance.db
            var rep: com.kurmashev.moneta.knowledge.KnowledgeBackup.Report? = null
            db.withTransaction { rep = kb.restore(db.kn(), knText) { it in live } }
            knProblems = rep!!.problems
            out.append("\nБаза знаний: добавлено ${rep!!.added}, обновлено ${rep!!.updated}, без изменений ${rep!!.kept}")
            if (rep!!.problems.isNotEmpty()) out.append("\n").append(rep!!.problems.take(8).joinToString("\n"))
        }
        if (chk.problems.isNotEmpty()) out.append("\n").append(chk.problems.joinToString("\n"))
        com.kurmashev.moneta.data.RestoreIssues.setNotes(chk.problems + (knProblems ?: emptyList()))
        MonetaApp.instance.prefs.restoreOffer = false
        return out.toString() + restoreIssuesLine()
    }

    /** Финансовая копия телефона: счета вместе с закрытыми (на них ссылается история переводов), правила, настройки */
    private suspend fun financeJson(dao: MonetaDao, base: String, generation: String): String =
        Backup.toJson(base, dao.allAccountsOnce(), dao.categoriesOnce(), dao.operationsOnce(), dao.transfersOnce(),
            dao.tripsOnce(), dao.budgetsOnce(), dao.recurringOnce(), dao.receiptsOnce(), DupDecisions.all(),
            dao.merchantRulesOnce(), dao.sourceRulesOnce(), Backup.currentSettings(), generation)

    /**
     * Полное восстановление из выбранной копии (после переустановки, когда данные телефона заменил стандартный набор).
     *  1. Копия дня скачивается и проверяется (манифест, суммы) — до любых изменений.
     *  2. Текущее состояние телефона сохраняется на Диск отдельной копией zeni-safety-ДАТА-ВРЕМЯ (её не перезаписывает
     *     копия дня и не удаляет хранение); не сохранилось — восстановление не начинается, телефон не меняется.
     *  3. Данные телефона заменяются данными копии (Backup.replaceAll, одна транзакция), настройки и оформление — из копии.
     *  4. Отметки синхронизации выставляются так, будто восстановленное состояние только что записано в таблицу:
     *     операции, добавленные в таблицу после копии (в т.ч. на этом телефоне), вернутся при синхронизации, правки
     *     строк после копии примутся. Операции копии, которых нет в таблице, не удаляются — только считаются для отчёта.
     */
    suspend fun restoreFull(ctx: Context, token: String, finance: BackupFile): String = mutex.withLock {
        com.kurmashev.moneta.data.MigrationGuard.syncBlockReason(ctx)?.let { return@withLock "Не восстановлено: $it" }
        val prefs = MonetaApp.instance.prefs
        quietUntil = Long.MAX_VALUE
        try {
            val kb = com.kurmashev.moneta.knowledge.KnowledgeBackup
            val all = listAppData(token)
            suspend fun text(name: String) = all.firstOrNull { it.name == name }?.let { try { downloadBackup(token, it.id) } catch (_: Exception) { null } }
            val finText = try { downloadBackup(token, finance.id) } catch (_: Exception) { null }
                ?: return@withLock "Не восстановлено: копию не удалось скачать. Данные телефона не изменены."
            var knText: String? = null
            val notes = ArrayList<String>()
            when {
                finance.name.startsWith(V9_FINAL_PREFIX) -> notes += "копия версии с базой v9 — только финансы"
                finance.name.startsWith(SAFETY_PREFIX) -> {
                    knText = text(SAFETY_KN_PREFIX + finance.name.removePrefix(SAFETY_PREFIX))?.takeIf { t -> try { JSONObject(t).optString("kind") == "knowledge" } catch (_: Exception) { false } }
                }
                else -> {
                    val day = finance.name.removePrefix("moneta-backup-").removeSuffix(".json")
                    val knName = "$KNOWLEDGE_PREFIX$day.json"
                    val kt = text(knName)
                    val chk = kb.check(text("$MANIFEST_PREFIX$day.json"), finText, kt, Backup.VERSION, finance.name, knName)
                    if (!chk.financeOk) return@withLock "Не восстановлено: " + chk.problems.joinToString("; ") + ". Данные телефона не изменены."
                    if (chk.knowledgeOk) knText = kt
                    notes += chk.problems
                }
            }
            return@withLock restoreFullTexts(ctx, token, finText, knText, notes, "копии ${backupLabel(finance.name)}",
                v9 = finance.name.startsWith(V9_FINAL_PREFIX), all = all)
        } finally {
            quietUntil = System.currentTimeMillis() + 4000
        }
    }

    /** Чеки, которые есть в таблице, но нет на телефоне (после переустановки) — вернуть в архив; фото — с Диска при открытии */
    private suspend fun pullReceipts(ctx: Context, dao: MonetaDao, token: String, id: String, tz: TimeZone): Int {
        val rows = read(token, id, "'${SheetRows.RECEIPTS}'!A2:I")
        if (rows.isEmpty()) return 0
        val known = dao.allReceiptIds().toHashSet()
        if (rows.none { SheetRows.str(it.getOrNull(0)).let { r -> r.isNotEmpty() && r !in known } }) return 0
        val items = try { read(token, id, "'${ReceiptTables.ITEMS}'!A2:Q") } catch (e: GoogleApiException) { if (e.code == 401) throw e; emptyList() }
        val accs = dao.allAccountsOnce().sortedBy { it.deleted }.associateBy { it.name }
        val ops = dao.operationsOnce().associateBy { it.id }
        val dir = File(ctx.filesDir, "receipts").apply { mkdirs() }.absolutePath
        val back = ReceiptTables.fromSheet(rows, items, known, accs, ops, dir, tz)
        back.forEach { dao.upsertReceipt(it) }
        return back.size
    }

    // ======================= Предпросмотр и проверка копий =======================

    /** Что вернётся из копии на Диске — до восстановления; null — копию не прочитать (причина в problems) */
    suspend fun previewDrive(token: String, finance: BackupFile): Pair<BackupSafety.Preview?, String?> {
        val all = listAppData(token)
        suspend fun text(name: String) = all.firstOrNull { it.name == name }?.let { try { downloadBackup(token, it.id) } catch (_: Exception) { null } }
        val fin = try { downloadBackup(token, finance.id) } catch (e: Exception) { return null to "копию не удалось скачать" }
        var kn: String? = null
        val problems = ArrayList<String>()
        if (finance.name.startsWith("moneta-backup-")) {
            val day = finance.name.removePrefix("moneta-backup-").removeSuffix(".json")
            val knName = "$KNOWLEDGE_PREFIX$day.json"
            val kt = text(knName)
            val chk = com.kurmashev.moneta.knowledge.KnowledgeBackup.check(text("$MANIFEST_PREFIX$day.json"), fin, kt, Backup.VERSION, finance.name, knName)
            if (!chk.financeOk) return null to chk.problems.joinToString("; ")
            if (chk.knowledgeOk) kn = kt
            problems += chk.problems
        } else if (finance.name.startsWith(SAFETY_PREFIX)) kn = text(SAFETY_KN_PREFIX + finance.name.removePrefix(SAFETY_PREFIX))
        val p = BackupSafety.preview("копия ${backupLabel(finance.name)}", fin, kn, problems) ?: return null to "копия не читается"
        return p to null
    }

    /** Что вернётся из резерва в таблице (последний исправный слот A/B) */
    suspend fun previewTable(token: String): Pair<BackupSafety.Preview?, String?> {
        val id = findSpreadsheet(token) ?: return null to "таблица ZENI на Диске не найдена"
        val vr = readVault(token, id) ?: return null to "в таблице нет исправного резерва"
        val fin = vr.texts["finance"] ?: return null to "резерв неполный"
        val names = try { JSONObject(vr.texts["names"] ?: "{}") } catch (_: Exception) { JSONObject() }
        val chk = com.kurmashev.moneta.knowledge.KnowledgeBackup.check(vr.texts["manifest"], fin, vr.texts["knowledge"], Backup.VERSION,
            names.optString("finance", "finance"), names.optString("knowledge", "knowledge"))
        if (!chk.financeOk) return null to chk.problems.joinToString("; ")
        val slot = if (vr.head.slot == BackupSafety.SLOT_A) "A" else "B"
        val p = BackupSafety.preview("резерв в таблице от ${vr.head.stamp} (слот $slot${if (vr.head.rev > 0) ", ревизия ${vr.head.rev}" else ""})",
            fin, if (chk.knowledgeOk) vr.texts["knowledge"] else null, chk.problems + listOfNotNull(vr.note))
            ?: return null to "резерв не читается"
        return p to null
    }

    /**
     * «Проверить копию»: последняя копия на Диске и последний исправный резерв в таблице скачиваются, проверяются
     * (манифест, суммы, чтение) и сравниваются с телефоном. Ничего не меняет.
     */
    suspend fun verifyCopies(ctx: Context): String {
        val token = GoogleAuth.silentToken(ctx) ?: return "Нужно заново войти в Google"
        val dao = MonetaApp.dao
        val phone = BackupSafety.counts(Backup.fromJson(financeJson(dao, MonetaApp.instance.prefs.baseCurrency, "check")))
        val out = StringBuilder("На телефоне: счета ${phone.accounts}, операции ${phone.ops}, чеки ${phone.receipts}")
        fun block(title: String, r: Pair<BackupSafety.Preview?, String?>) {
            out.append("\n\n").append(title).append(": ")
            val p = r.first
            if (p == null) { out.append("НЕ ПРОЙДЕНА — ").append(r.second ?: "нет копии"); return }
            out.append("исправна — ").append(p.label)
            p.lines().forEach { out.append("\n• ").append(it) }
            if (p.ops != phone.ops || p.accounts != phone.accounts) out.append("\n• отличается от телефона — сделайте копию сейчас, если это неожиданно")
            p.problems.take(3).forEach { out.append("\n• ").append(it) }
        }
        val latest = listBackups(token).firstOrNull { it.name.startsWith("moneta-backup-") }
        block("Копия на Google Диске", if (latest == null) null to "копий нет" else previewDrive(token, latest))
        block("Резерв в Google Таблице", previewTable(token))
        return out.toString()
    }

    // ======================= Резерв в таблице (скрытый лист) =======================

    /** Скрытый лист с полной копией: финансы, база знаний (товары, магазины), настройки, порядок счетов, список чеков */
    const val VAULT_ID = 90
    const val VAULT = "ZENI · резерв"
    /** В ячейке Google Таблицы не больше 50 000 символов — режем с запасом */
    private const val VAULT_CHUNK = 40_000

    /** Строки листа: служебная шапка, затем [вид, номер части, всего частей, текст] */
    fun vaultRows(parts: List<Pair<String, String>>, stamp: String): List<List<Any>> {
        val rows = ArrayList<List<Any>>()
        rows += listOf("ZENI — резервная копия. Не редактировать: лист читает восстановление.", stamp, "", "")
        parts.forEach { (kind, text) ->
            val chunks = text.chunked(VAULT_CHUNK).ifEmpty { listOf("") }
            chunks.forEachIndexed { i, c -> rows += listOf(kind, i + 1, chunks.size, c) }
        }
        return rows
    }

    /** Собрать тексты обратно; часть потеряна или повреждена — вида нет в ответе (восстановление его не возьмёт) */
    fun vaultParse(rows: List<List<Any?>>): Pair<String?, Map<String, String>> {
        val stamp = rows.firstOrNull()?.getOrNull(1)?.toString()
        val by = HashMap<String, MutableList<Triple<Int, Int, String>>>()
        rows.drop(1).forEach { r ->
            val kind = r.getOrNull(0)?.toString().orEmpty()
            val i = (r.getOrNull(1) as? Number)?.toInt() ?: r.getOrNull(1)?.toString()?.toDoubleOrNull()?.toInt()
            val n = (r.getOrNull(2) as? Number)?.toInt() ?: r.getOrNull(2)?.toString()?.toDoubleOrNull()?.toInt()
            if (kind.isNotEmpty() && i != null && n != null) by.getOrPut(kind) { ArrayList() } += Triple(i, n, r.getOrNull(3)?.toString().orEmpty())
        }
        val out = HashMap<String, String>()
        by.forEach { (kind, list) ->
            val n = list.first().second
            val sorted = list.sortedBy { it.first }
            if (sorted.size == n && sorted.map { it.first } == (1..n).toList()) out[kind] = sorted.joinToString("") { it.third }
        }
        return stamp to out
    }

    /** Шапки слотов A/B (null — слота нет или он пуст) */
    private suspend fun vaultHeads(token: String, id: String): List<BackupSafety.Head?> = BackupSafety.SLOTS.map { slot ->
        try { BackupSafety.parseHead(slot, read(token, id, "'${slot.title}'!A1:C1").firstOrNull()) }
        catch (e: GoogleApiException) { if (e.code == 401) throw e; null }
    }

    /**
     * Запись резерва в слот, который сейчас НЕ последний исправный: шапка «запись…» → данные → чтение обратно и сверка
     * SHA-256 → шапка с ревизией и суммой. Оборвалось на любом шаге — прежний слот остаётся исправным.
     */
    private suspend fun writeVault(token: String, id: String, finance: String, knowledge: String, manifest: String,
                                   finName: String, knName: String, counts: BackupSafety.Counts? = null) {
        val heads = vaultHeads(token, id)
        val slot = BackupSafety.target(heads)
        val rev = BackupSafety.nextRev(heads)
        val stamp = java.text.SimpleDateFormat("dd.MM.yyyy HH:mm", java.util.Locale.US).format(java.util.Date())
        val texts = linkedMapOf("finance" to finance, "knowledge" to knowledge, "manifest" to manifest,
            "names" to JSONObject().put("finance", finName).put("knowledge", knName).toString())
        val rows = vaultRows(texts.toList(), stamp).toMutableList()
        rows[0] = BackupSafety.headRow(stamp, BackupSafety.writingMeta())
        val need = rows.size + 10
        if (info(token, id).none { it.id == slot.sheetId }) {
            Http.json("POST", "$SHEETS/$id:batchUpdate", token, JSONObject().put("requests", JSONArray().put(JSONObject().put("addSheet",
                JSONObject().put("properties", JSONObject().put("sheetId", slot.sheetId).put("title", slot.title).put("hidden", true)
                    .put("gridProperties", JSONObject().put("rowCount", maxOf(200, need)).put("columnCount", 4)))))))
        }
        Http.json("POST", "$SHEETS/$id:batchUpdate", token, JSONObject().put("requests", JSONArray().put(JSONObject().put("updateSheetProperties",
            JSONObject().put("properties", JSONObject().put("sheetId", slot.sheetId).put("gridProperties", JSONObject().put("rowCount", maxOf(200, need)).put("columnCount", 4)))
                .put("fields", "gridProperties(rowCount,columnCount)")))))
        val range = "'${slot.title}'"
        // сначала шапка «запись…»: если дальше оборвётся, слот не будет считаться исправным
        Http.json("PUT", "$SHEETS/$id/values/${Http.enc("$range!A1")}?valueInputOption=RAW", token,
            JSONObject().put("values", JSONArray().put(JSONArray(rows[0]))))
        Http.json("POST", "$SHEETS/$id/values/${Http.enc("$range!A2:D")}:clear", token, JSONObject())
        Http.json("PUT", "$SHEETS/$id/values/${Http.enc("$range!A1")}?valueInputOption=RAW", token,
            JSONObject().put("values", JSONArray(rows.map { JSONArray(it) })))
        // чтение обратно и сверка: в таблице ровно то, что мы записали
        val sha = BackupSafety.sha(texts)
        val back = vaultParse(read(token, id, "$range!A1:D")).second
        if (BackupSafety.sha(back) != sha) {
            android.util.Log.w("ZENI", "Резерв ${slot.title}: проверка после записи не прошла — слот не отмечен исправным")
            return
        }
        Http.json("PUT", "$SHEETS/$id/values/${Http.enc("$range!A1")}?valueInputOption=RAW", token, JSONObject().put("values",
            JSONArray().put(JSONArray(BackupSafety.headRow(stamp, BackupSafety.commitMeta(rev, sha, System.currentTimeMillis(), counts))))))
    }

    /** Результат чтения резерва: тексты последнего исправного слота; note — если более новый слот оказался повреждён */
    data class VaultRead(val head: BackupSafety.Head, val texts: Map<String, String>, val note: String?)

    private suspend fun readVault(token: String, id: String): VaultRead? {
        val heads = vaultHeads(token, id)
        var note: String? = null
        if (heads.any { it?.writing == true }) note = "одна из записей резерва не завершилась — она пропущена"
        for (h in BackupSafety.readOrder(heads)) {
            val texts = try { vaultParse(read(token, id, "'${h.slot.title}'!A1:D")).second } catch (e: GoogleApiException) { if (e.code == 401) throw e; continue }
            if (BackupSafety.verify(h, texts)) return VaultRead(h, texts, note)
            note = "резерв от ${h.stamp} повреждён — взят предыдущий исправный"
        }
        return null
    }

    /** Таблица ZENI на Диске, если есть (не создаёт) */
    private suspend fun findSpreadsheet(token: String): String? {
        val known = MonetaApp.instance.prefs.sheetId
        if (known.isNotEmpty()) try {
            val f = Http.json("GET", "$DRIVE/files/$known?fields=id,trashed", token)
            if (f != null && !f.optBoolean("trashed")) return known
        } catch (e: GoogleApiException) { if (e.code != 404) throw e }
        val q = Http.enc("appProperties has { key='moneta' and value='main' } and trashed=false")
        val arr = Http.json("GET", "$DRIVE/files?q=$q&spaces=drive&fields=files(id,modifiedTime)&orderBy=modifiedTime%20desc&pageSize=10", token)
            ?.optJSONArray("files") ?: return null
        val ids = (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.optString("id")?.takeIf { s -> s.isNotEmpty() } }
        if (ids.size <= 1) return ids.firstOrNull()
        // после переустановки таблиц ZENI может быть несколько (например, копия) — берём ту, где новее исправный резерв
        return ids.maxByOrNull { id ->
            try { BackupSafety.readOrder(vaultHeads(token, id)).firstOrNull()?.let { h -> if (h.at > 0) h.at else 1L } ?: 0L }
            catch (e: GoogleApiException) { if (e.code == 401) throw e; 0L }
        } ?: ids.first()
    }

    /** Резерв в таблице: (id таблицы, дата резерва) или null — таблицы или резерва нет */
    suspend fun vaultInfo(token: String): Pair<String, String>? {
        val id = findSpreadsheet(token) ?: return null
        val h = BackupSafety.readOrder(vaultHeads(token, id)).firstOrNull() ?: return null
        return id to h.stamp
    }

    /**
     * Полное восстановление из резерва в таблице (когда удалено приложение, а копий на Диске нет или они старее).
     * Проверка — как у копии на Диске (манифест и суммы), затем общий путь полного восстановления.
     */
    suspend fun restoreFromTable(ctx: Context, token: String): String = mutex.withLock {
        com.kurmashev.moneta.data.MigrationGuard.syncBlockReason(ctx)?.let { return@withLock "Не восстановлено: $it" }
        quietUntil = Long.MAX_VALUE
        try { restoreFromTableLocked(ctx, token) } finally { quietUntil = System.currentTimeMillis() + 4000 }
    }

    private suspend fun restoreFromTableLocked(ctx: Context, token: String): String {
        val id = findSpreadsheet(token) ?: return "Не восстановлено: таблица ZENI на Диске не найдена. Данные телефона не изменены."
        val vr = readVault(token, id)
            ?: return "Не восстановлено: в таблице нет исправного резерва. Данные телефона не изменены."
        val stamp = vr.head.stamp
        val texts = vr.texts
        val fin = texts["finance"] ?: return "Не восстановлено: резерв в таблице неполный. Данные телефона не изменены."
        val names = try { JSONObject(texts["names"] ?: "{}") } catch (_: Exception) { JSONObject() }
        val kb = com.kurmashev.moneta.knowledge.KnowledgeBackup
        val finName = names.optString("finance", "finance"); val knName = names.optString("knowledge", "knowledge")
        val chk = kb.check(texts["manifest"], fin, texts["knowledge"], Backup.VERSION, finName, knName)
        if (!chk.financeOk) return "Не восстановлено: " + chk.problems.joinToString("; ") + ". Данные телефона не изменены."
        MonetaApp.instance.prefs.sheetId = id
        MonetaApp.instance.prefs.sheetUrl = "https://docs.google.com/spreadsheets/d/$id"
        return restoreFullTexts(ctx, token, fin, if (chk.knowledgeOk) texts["knowledge"] else null, chk.problems + listOfNotNull(vr.note),
            "резерва в Google Таблице от $stamp")
    }

    /** Текущее состояние телефона — отдельной копией zeni-safety-* на Диск; возвращает имя файла, при неудаче — исключение */
    private suspend fun saveSafety(token: String, all: List<BackupFile>): String {
        val stamp = java.text.SimpleDateFormat("yyyy-MM-dd-HHmm", java.util.Locale.US).format(java.util.Date())
        val gen = java.util.UUID.randomUUID().toString()
        val name = "$SAFETY_PREFIX$stamp.json"
        putAppData(token, all, name, financeJson(MonetaApp.dao, MonetaApp.instance.prefs.baseCurrency, gen))
        putAppData(token, all, "$SAFETY_KN_PREFIX$stamp.json", com.kurmashev.moneta.knowledge.KnowledgeBackup.toJson(MonetaApp.instance.db.kn(), gen))
        if (listAppData(token).none { it.name == name }) throw java.io.IOException("копия текущего состояния не появилась на Диске")
        return name
    }

    /** Общая часть полного восстановления: копия текущего состояния на Диск, замена данных, отметки синхронизации */
    private suspend fun restoreFullTexts(ctx: Context, token: String, finText: String, knText: String?, notes0: List<String>,
                                         label: String, v9: Boolean = false, all: List<BackupFile>? = null): String {
        val prefs = MonetaApp.instance.prefs
        val kb = com.kurmashev.moneta.knowledge.KnowledgeBackup
        val notes = ArrayList(notes0)
        val all = all ?: listAppData(token)
        val content = try { Backup.fromJson(finText) } catch (_: Exception) { null }
            ?: return "Не восстановлено: копия не читается. Данные телефона не изменены."
        if (content.accounts.isEmpty() && content.ops.isEmpty()) return "Не восстановлено: в копии нет ни счетов, ни операций. Данные телефона не изменены."

        // текущее состояние — отдельной копией на Диск; без неё ничего не меняем
        val dao = MonetaApp.dao
        val db = MonetaApp.instance.db
        // таблица и строки в ней — до замены данных: после переустановки её адрес ещё не известен, а без отметок
        // синхронизации правки, сделанные после копии, были бы затёрты старыми значениями из копии
        val sheetRows = try {
            if (prefs.sheetId.isEmpty()) findSpreadsheet(token)?.let {
                prefs.sheetId = it; prefs.sheetUrl = "https://docs.google.com/spreadsheets/d/$it"
            }
            if (prefs.sheetId.isEmpty()) null else { healTitles(token, prefs.sheetId); read(token, prefs.sheetId, "'${SheetRows.OPS}'!A2:B") }
        } catch (e: java.io.IOException) {
            return "Не восстановлено: не удалось прочитать таблицу, проверьте интернет. Данные телефона не изменены."
        } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) {
            notes += "таблица не прочитана (${e.message?.take(120)}): правки, сделанные в ней после копии, могут не вернуться"
            null
        }
        val safeName = try { saveSafety(token, all) } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) {
            return "Не восстановлено: не удалось сохранить текущее состояние на Диск (${e.message?.take(80)}). Данные телефона не изменены."
        }

        // стандартный набор новой установки, которого нет в копии, — не возвращать из таблицы при синхронизации
        val accIds = content.accounts.map { it.id }.toHashSet()
        val catIds = content.categories.map { it.id }.toHashSet()
        val seedIds = dao.allAccountsOnce().filter { it.id !in accIds && it.name in Seed.ACCOUNT_NAMES }.map { it.id } +
            dao.categoriesOnce().filter { c -> c.id !in catIds && c.name in (if (c.type == OpType.INCOME) Seed.INCOME_NAMES else Seed.EXPENSE_NAMES) }.map { it.id }

        val (n, rep) = try { Backup.replaceAll(db, content, knText) } catch (e: Exception) {
            // транзакция отменена целиком: записи телефона прежние
            return "Не восстановлено: ошибка при замене данных (${e.message?.take(120)}). Изменения отменены, записи телефона прежние."
        }
        prefs.syncSkipIds = prefs.syncSkipIds + seedIds

        // отметки синхронизации: как будто восстановленное только что записано в таблицу
        var absent = 0
        val sheetId = prefs.sheetId
        if (sheetId.isNotEmpty()) {
            val ids = sheetRows?.map { SheetRows.str(it.getOrNull(0)) }?.filter { it.isNotEmpty() }?.toHashSet()
            if (ids != null && ids.isNotEmpty()) {
                // отметки — в том поясе, в котором таблица записана: иначе все строки показались бы изменёнными
                val byId = content.ops.associateBy { it.id }
                val tz = SheetGuard.zoneOf(sheetRows.mapNotNull { r -> SheetRows.num(r.getOrNull(1))?.let { d -> byId[SheetRows.str(r.getOrNull(0))]?.let { o -> d to o.date } } },
                    TimeZone.getDefault()) ?: TimeZone.getDefault()
                prefs.sheetTz = "$sheetId|${tz.id}"
                val cats = dao.categoriesOnce().associateBy { it.id }
                val accs = dao.allAccountsOnce().associateBy { it.id }
                val h = HashMap<String, String>()
                dao.operationsOnce().forEach { o ->
                    if (o.id in ids) h[o.id] = SheetRows.hash(SheetRows.opRow(o, cats, accs, tz), OPS_W) else absent++
                }
                saveHashes(ctx, sheetId, h)
            } else hashFile(ctx, sheetId).delete()
        }
        prefs.restoreOffer = false
        prefs.sheetNewIds = ""; prefs.sheetDecisions = emptySet(); prefs.sheetBlock = ""
        prefs.lastBackup = 0L          // следующая синхронизация сразу запишет восстановленное в копию дня
        // владелец сам выбрал эту копию: её количества — новая точка отсчёта защиты от пустых данных
        prefs.lastCopyCounts = BackupSafety.counts(content).json().toString(); prefs.backupHeld = ""
        prefs.dirty = true
        if (absent > 0) notes += "операций из копии нет в таблице: $absent — оставлены (возможно, их удалили позже)"
        com.kurmashev.moneta.data.RestoreIssues.setNotes(notes + (rep?.problems ?: emptyList()))
        val out = StringBuilder("Восстановлено полностью из $label: записей $n.")
        out.append("\nСостояние до восстановления сохранено на Диске: копия ${backupLabel(safeName)}.")
        if (rep != null) out.append("\nБаза знаний: ${rep.added} записей")
        else if (!v9) out.append("\nБаза знаний в этой копии не найдена или не прошла проверку — не менялась")
        if (absent > 0) out.append("\nОпераций из копии нет в таблице: $absent — оставлены, проверьте (возможно, вы их удаляли позже)")
        out.append("\nСейчас синхронизация добавит операции, записанные в таблицу после этой копии.")
        return out.toString() + restoreIssuesLine()
    }

    private fun restoreIssuesLine(): String {
        val n = com.kurmashev.moneta.data.RestoreIssues.all().size
        return if (n == 0) "" else "\nНе восстановлено из-за недоступных связей: $n — список в «Состоянии ZENI»"
    }

    // ======================= Хеши строк (что мы записали в прошлый раз) =======================

    private fun hashFile(ctx: Context, id: String) = File(ctx.filesDir, "sync_$id.json")

    private fun loadHashes(ctx: Context, id: String): MutableMap<String, String> {
        val f = hashFile(ctx, id)
        if (!f.exists()) return HashMap()
        return try {
            val o = JSONObject(f.readText())
            val m = HashMap<String, String>()
            o.keys().forEach { m[it] = o.getString(it) }
            m
        } catch (_: Exception) { HashMap() }
    }

    private fun saveHashes(ctx: Context, id: String, m: Map<String, String>) {
        hashFile(ctx, id).writeText(JSONObject(m as Map<*, *>).toString())
    }
}
