package com.kurmashev.moneta.data

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

/*
 * ZENI 1.7. Безопасная точка восстановления перед миграцией v9 → v10 и контрольные показатели «до/после».
 * До открытия базы Room: копия файлов базы (moneta.db, -wal, -shm) в files/premigration/ — рабочая база не трогается,
 * показатели считаются по копии. После миграции — те же показатели по рабочей базе; результат сравнения виден
 * в «Состоянии ZENI». Ничего не исправляется и не удаляется автоматически.
 */
object ControlTotals {

    /** Показатели финансовых данных: количества, суммы в копейках, отпечатки ID и содержимого чеков */
    /**
     * liveOnly = true — только действующие записи (без мягко удалённых): так сравнивается восстановление из копии,
     * потому что удалённые операции, переводы и чеки в резервную копию не входят. Для миграции — все записи.
     */
    fun compute(liveOnly: Boolean = false, query: (String) -> Cursor): LinkedHashMap<String, String> {
        val live = if (liveOnly) " WHERE deleted = 0" else ""
        val out = LinkedHashMap<String, String>()
        fun one(key: String, sql: String) {
            query(sql).use { c -> out[key] = if (c.moveToFirst() && !c.isNull(0)) c.getString(0) else "0" }
        }
        fun hash(key: String, sql: String) {
            val md = MessageDigest.getInstance("SHA-256")
            var n = 0
            query(sql).use { c ->
                while (c.moveToNext()) {
                    for (i in 0 until c.columnCount) { md.update((c.getString(i) ?: "∅").toByteArray()); md.update(0) }
                    md.update(10); n++
                }
            }
            out[key] = n.toString() + ":" + md.digest().joinToString("") { "%02x".format(it) }.take(16)
        }
        one("accounts", "SELECT COUNT(*) FROM accounts")
        one("accounts.closed", "SELECT SUM(deleted) FROM accounts")
        one("accounts.initial", "SELECT CAST(ROUND(SUM(initialBalance) * 100) AS INTEGER) FROM accounts")
        hash("accounts.ids", "SELECT id, name, currency, initialBalance, deleted FROM accounts ORDER BY id")
        one("categories", "SELECT COUNT(*) FROM categories$live")
        hash("categories.ids", "SELECT id, name, type, parentId, deleted FROM categories$live ORDER BY id")
        one("operations", "SELECT COUNT(*) FROM operations$live")
        one("operations.deleted", "SELECT SUM(deleted) FROM operations$live")
        one("operations.amount", "SELECT CAST(ROUND(SUM(CASE WHEN deleted = 0 THEN amount END) * 100) AS INTEGER) FROM operations$live")
        one("operations.amountBase", "SELECT CAST(ROUND(SUM(CASE WHEN deleted = 0 THEN amountBase END) * 100) AS INTEGER) FROM operations$live")
        hash("operations.ids", "SELECT id, type, amount, currency, accountId, categoryId, date, receiptId, deleted FROM operations$live ORDER BY id")
        one("transfers", "SELECT COUNT(*) FROM transfers$live")
        one("transfers.amount", "SELECT CAST(ROUND(SUM(CASE WHEN deleted = 0 THEN fromAmount END) * 100) AS INTEGER) FROM transfers$live")
        hash("transfers.ids", "SELECT id, fromAccountId, toAccountId, fromAmount, toAmount, date, deleted FROM transfers$live ORDER BY id")
        one("receipts", "SELECT COUNT(*) FROM receipts$live")
        hash("receipts.content", "SELECT id, total, currency, itemsJson, resultJson, status, deleted FROM receipts$live ORDER BY id")
        one("merchant_rules", "SELECT COUNT(*) FROM merchant_rules")
        one("source_rules", "SELECT COUNT(*) FROM source_rules")
        one("budgets", "SELECT COUNT(*) FROM budgets")
        one("recurring", "SELECT COUNT(*) FROM recurring$live")
        one("trips", "SELECT COUNT(*) FROM trips$live")
        return out
    }

    /** Таблицы финансовой базы v9 и их первичные ключи — сверяются целиком, по всем столбцам */
    val TABLES = linkedMapOf(
        "accounts" to listOf("id"), "categories" to listOf("id"), "operations" to listOf("id"), "transfers" to listOf("id"),
        "rates" to listOf("date", "currency"), "push_inbox" to listOf("id"), "source_rules" to listOf("sourceKey"),
        "merchant_rules" to listOf("merchant", "type"), "receipts" to listOf("id"), "trips" to listOf("id"),
        "budgets" to listOf("id"), "recurring" to listOf("id")
    )

    fun columns(query: (String) -> Cursor, table: String): List<String> {
        val out = ArrayList<String>()
        query("PRAGMA table_info(`$table`)").use { c -> val i = c.getColumnIndex("name"); while (c.moveToNext()) out += c.getString(i) }
        return out.sorted()
    }

    /** Отпечаток каждой записи таблицы: ключ → SHA-256 всех столбцов (столбцы — общие для обеих сторон) */
    fun rows(query: (String) -> Cursor, table: String, cols: List<String>): Map<String, String> {
        val pk = TABLES[table] ?: return emptyMap()
        val out = HashMap<String, String>()
        query("SELECT ${cols.joinToString { "`$it`" }} FROM `$table`").use { c ->
            val pkIdx = pk.map { c.getColumnIndex(it) }
            while (c.moveToNext()) {
                val md = MessageDigest.getInstance("SHA-256")
                for (i in 0 until c.columnCount) { md.update((c.getString(i) ?: "∅").toByteArray()); md.update(0) }
                out[pkIdx.joinToString("|") { c.getString(it) ?: "" }] = md.digest().joinToString("") { "%02x".format(it) }.take(20)
            }
        }
        return out
    }

    /** Полные отпечатки таблиц (все столбцы, все записи, включая удалённые) — для сверки миграции */
    fun tableHashes(query: (String) -> Cursor): LinkedHashMap<String, String> {
        val out = LinkedHashMap<String, String>()
        for (t in TABLES.keys) {
            val r = rows(query, t, columns(query, t))
            val md = MessageDigest.getInstance("SHA-256")
            r.toSortedMap().forEach { (k, v) -> md.update(k.toByteArray()); md.update(0); md.update(v.toByteArray()); md.update(10) }
            out["table.$t"] = r.size.toString() + ":" + md.digest().joinToString("") { "%02x".format(it) }.take(16)
        }
        return out
    }

    /** Какие записи отличаются: «таблица: ключ — изменена / пропала / появилась» (не больше limit) */
    fun rowDiff(a: (String) -> Cursor, b: (String) -> Cursor, limit: Int = 30): List<String> {
        val out = ArrayList<String>()
        for (t in TABLES.keys) {
            val cols = columns(a, t).intersect(columns(b, t).toSet()).toList().sorted()
            val ra = rows(a, t, cols); val rb = rows(b, t, cols)
            for ((k, v) in ra) {
                if (out.size >= limit) return out
                val w = rb[k]
                if (w == null) out += "$t: $k — пропала" else if (w != v) out += "$t: $k — изменена"
            }
            for (k in rb.keys - ra.keys) { if (out.size >= limit) return out; out += "$t: $k — появилась" }
        }
        return out
    }

    fun toJson(m: Map<String, String>) = JSONObject(m as Map<*, *>).toString()
    fun fromJson(s: String?): Map<String, String> = try {
        val o = JSONObject(s ?: "{}"); o.keys().asSequence().associateWith { o.getString(it) }
    } catch (_: Exception) { emptyMap() }

    /** Какие показатели различаются */
    fun diff(a: Map<String, String>, b: Map<String, String>): List<String> = (a.keys + b.keys).filter { a[it] != b[it] }.distinct()
}

object MigrationGuard {
    const val DONE = "kn10.checked"
    const val BEFORE = "kn10.before"
    const val AFTER = "kn10.after"
    const val SNAPSHOT = "kn10.snapshot"
    const val SNAPSHOT_OK = "kn10.snapshotOk"
    const val ROWS = "kn10.rows"
    const val ALLOW = "kn10.allowSync"

    /** Поколение миграции: свои ключи настроек и версия «до». kn10 — v9 → v10 (1.7), mig11 — v10 → v11 (журнал уведомлений). */
    data class Gen(val tag: String, val from: Int)
    val GEN10 = Gen("kn10", 9)
    val GEN11 = Gen("mig11", 10)
    private val GENS = listOf(GEN11, GEN10)

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("moneta", Context.MODE_PRIVATE)
    /** Ключ настройки для поколения: kn10.* остаются как были, у v11 — mig11.* */
    private fun gk(base: String, gen: Gen, dbName: String) = key(base.replaceFirst("kn10", gen.tag), dbName)
    /** Ключи настроек — свои для каждой базы (рабочая moneta.db — без суффикса) */
    fun key(base: String, dbName: String) = if (dbName == "moneta.db") base else "$base.$dbName"

    /**
     * Целостная копия файла SQLite до открытия Room. Копируются основной файл, журнал WAL и журнал отката (-journal);
     * -shm не копируется (это индекс в памяти, SQLite строит его заново). При открытии копии SQLite сам применяет
     * подтверждённые транзакции из WAL и отбрасывает незавершённые (неподтверждённые кадры WAL, горячий журнал отката).
     * Затем копия сводится в один файл (checkpoint, journal_mode=DELETE) и проверяется PRAGMA integrity_check.
     * Возвращает результат проверки («ok» — копия целостна) или текст ошибки.
     */
    fun snapshot(src: File, dst: File): String {
        listOf("", "-wal", "-shm", "-journal").forEach { File(dst.path + it).delete() }
        dst.parentFile?.mkdirs()
        listOf("", "-wal", "-journal").forEach { suf -> val f = File(src.path + suf); if (f.exists()) f.copyTo(File(dst.path + suf), overwrite = true) }
        val db = SQLiteDatabase.openDatabase(dst.path, null, SQLiteDatabase.OPEN_READWRITE)
        try {
            db.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)", null).use { it.moveToFirst() }
            db.rawQuery("PRAGMA journal_mode=DELETE", null).use { it.moveToFirst() }
            db.rawQuery("PRAGMA integrity_check", null).use { c -> return if (c.moveToFirst()) c.getString(0) else "нет ответа" }
        } finally {
            db.close()
            listOf("-wal", "-shm").forEach { File(dst.path + it).delete() }
        }
    }

    /** До открытия Room. Только если на телефоне база v9 (будет миграция) и снимок ещё не сделан. Рабочий файл не меняется. */
    fun beforeOpen(ctx: Context, dbName: String = "moneta.db", gen: Gen = GEN10) {
        val p = prefs(ctx)
        val kDone = gk(DONE, gen, dbName); val kBefore = gk(BEFORE, gen, dbName)
        if (p.getBoolean(kDone, false) || p.contains(kBefore)) return
        val main = ctx.getDatabasePath(dbName)
        if (!main.exists()) { p.edit().putBoolean(kDone, true).apply(); return }   // новая установка — мигрировать нечего
        // версия — из заголовка файла (байты 60–63, user_version), без открытия рабочей базы
        val version = try { java.io.RandomAccessFile(main, "r").use { it.seek(60); it.readInt() } } catch (_: Exception) { -1 }
        // заголовок может отставать от WAL — точная версия проверяется по копии после применения журнала
        if (version >= gen.from + 1) { p.edit().putBoolean(kDone, true).apply(); return }
        val copy = File(File(ctx.filesDir, "premigration"), dbName.removeSuffix(".db") + "-v${gen.from}.db")
        val check = try { snapshot(main, copy) } catch (e: Exception) { "ошибка копии: ${e.javaClass.simpleName}" }
        val db = SQLiteDatabase.openDatabase(copy.path, null, SQLiteDatabase.OPEN_READONLY)
        try {
            if (db.version != gen.from) { db.close(); listOf("", "-journal").forEach { File(copy.path + it).delete() }; return }
            val q: (String) -> Cursor = { sql -> db.rawQuery(sql, null) }
            val totals = ControlTotals.compute(query = q).apply { putAll(ControlTotals.tableHashes(q)) }
            p.edit().putString(kBefore, ControlTotals.toJson(totals)).putString(gk(SNAPSHOT, gen, dbName), copy.path)
                .putString(gk(SNAPSHOT_OK, gen, dbName), check).commit()
        } finally { if (db.isOpen) db.close() }
    }

    /** После открытия Room (база уже v10): показатели «после», сравнение, при расхождении — какие именно записи */
    fun afterOpen(ctx: Context, db: AppDb, dbName: String = "moneta.db", gen: Gen = GEN10) = afterOpen(ctx, db.openHelper.readableDatabase, dbName, gen)

    fun afterOpen(ctx: Context, sdb: androidx.sqlite.db.SupportSQLiteDatabase, dbName: String, gen: Gen = GEN10) {
        val p = prefs(ctx)
        val kDone = gk(DONE, gen, dbName)
        if (p.getBoolean(kDone, false)) return
        val before = p.getString(gk(BEFORE, gen, dbName), null) ?: run { p.edit().putBoolean(kDone, true).apply(); return }
        val q: (String) -> Cursor = { sql -> sdb.query(sql) }
        val after = ControlTotals.compute(query = q).apply { putAll(ControlTotals.tableHashes(q)) }
        val e = p.edit().putString(gk(AFTER, gen, dbName), ControlTotals.toJson(after)).putBoolean(kDone, true)
        val diff = ControlTotals.diff(ControlTotals.fromJson(before), after)
        if (diff.isNotEmpty()) {
            val snap = p.getString(gk(SNAPSHOT, gen, dbName), null)?.let { File(it) }?.takeIf { it.exists() }
            val rows = if (snap == null) emptyList() else try {
                val s = SQLiteDatabase.openDatabase(snap.path, null, SQLiteDatabase.OPEN_READONLY)
                s.use { ControlTotals.rowDiff({ sql -> it.rawQuery(sql, null) }, q) }
            } catch (_: Exception) { emptyList() }
            e.putString(gk(ROWS, gen, dbName), org.json.JSONArray(rows).toString())
        }
        e.apply()
    }

    data class Report(val before: Map<String, String>, val after: Map<String, String>, val diff: List<String>, val snapshot: String?,
                      val snapshotCheck: String?, val rows: List<String>, val toVersion: Int = 10)

    fun report(ctx: Context, dbName: String = "moneta.db", gen: Gen = GEN10): Report? {
        val p = prefs(ctx)
        val b = p.getString(gk(BEFORE, gen, dbName), null) ?: return null
        val a = p.getString(gk(AFTER, gen, dbName), null) ?: return null
        val bm = ControlTotals.fromJson(b); val am = ControlTotals.fromJson(a)
        val rows = try { org.json.JSONArray(p.getString(gk(ROWS, gen, dbName), "[]")).let { j -> (0 until j.length()).map { j.getString(it) } } } catch (_: Exception) { emptyList() }
        return Report(bm, am, ControlTotals.diff(bm, am), p.getString(gk(SNAPSHOT, gen, dbName), null)?.takeIf { File(it).exists() },
            p.getString(gk(SNAPSHOT_OK, gen, dbName), null), rows, gen.from + 1)
    }

    /** Отчёт о последней миграции (сначала v11, затем v10) — для «Состояния ZENI» */
    fun latestReport(ctx: Context, dbName: String = "moneta.db"): Report? = GENS.firstNotNullOfOrNull { report(ctx, dbName, it) }
    }

    /**
     * Показатели разошлись — синхронизация с таблицей и облачная копия остановлены, чтобы не перезаписать облако
     * возможно повреждёнными данными. Снимает блокировку только владелец («Состояние ZENI»).
     */
    fun syncBlockReason(ctx: Context, dbName: String = "moneta.db"): String? {
        val r = GENS.mapNotNull { g -> report(ctx, dbName, g)?.takeIf { it.diff.isNotEmpty() && !prefs(ctx).getBoolean(gk(ALLOW, g, dbName), false) } }
            .firstOrNull() ?: return null
        return "Синхронизация остановлена: после обновления базы расходятся контрольные показатели (${r.diff.size}). Откройте «Состояние ZENI»."
    }

    fun allowSync(ctx: Context, dbName: String = "moneta.db") =
        prefs(ctx).edit().apply { GENS.forEach { putBoolean(gk(ALLOW, it, dbName), true) } }.commit()
}
