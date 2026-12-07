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

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("moneta", Context.MODE_PRIVATE)
    /** Ключи настроек — свои для каждой базы (рабочая moneta.db — без суффикса) */
    fun key(base: String, dbName: String) = if (dbName == "moneta.db") base else "$base.$dbName"

    /** До открытия Room. Только если на телефоне база v9 (будет миграция) и снимок ещё не сделан. */
    fun beforeOpen(ctx: Context, dbName: String = "moneta.db") {
        val p = prefs(ctx)
        val kDone = key(DONE, dbName); val kBefore = key(BEFORE, dbName); val kSnap = key(SNAPSHOT, dbName)
        if (p.getBoolean(kDone, false) || p.contains(kBefore)) return
        val main = ctx.getDatabasePath(dbName)
        if (!main.exists()) { p.edit().putBoolean(kDone, true).apply(); return }   // новая установка — мигрировать нечего
        val dir = File(ctx.filesDir, "premigration").apply { mkdirs() }
        val copy = File(dir, dbName.removeSuffix(".db") + "-v9.db")
        listOf("", "-wal", "-shm").forEach { suf ->
            val f = File(main.path + suf)
            val t = File(copy.path + suf)
            if (f.exists()) f.copyTo(t, overwrite = true) else t.delete()
        }
        val db = SQLiteDatabase.openDatabase(copy.path, null, SQLiteDatabase.OPEN_READWRITE)
        try {
            val version = db.version
            if (version != 9) {   // не та версия — снимок не нужен
                db.close(); listOf("", "-wal", "-shm").forEach { File(copy.path + it).delete() }
                if (version >= 10) p.edit().putBoolean(kDone, true).apply()
                return
            }
            val totals = ControlTotals.compute { sql -> db.rawQuery(sql, null) }
            p.edit().putString(kBefore, ControlTotals.toJson(totals)).putString(kSnap, copy.path).commit()
        } finally { if (db.isOpen) db.close() }
    }

    /** После открытия Room (база уже v10): показатели «после» и сравнение */
    fun afterOpen(ctx: Context, db: AppDb, dbName: String = "moneta.db") = afterOpen(ctx, db.openHelper.readableDatabase, dbName)

    fun afterOpen(ctx: Context, sdb: androidx.sqlite.db.SupportSQLiteDatabase, dbName: String) {
        val p = prefs(ctx)
        val kDone = key(DONE, dbName); val kBefore = key(BEFORE, dbName); val kAfter = key(AFTER, dbName)
        if (p.getBoolean(kDone, false)) return
        val before = p.getString(kBefore, null) ?: run { p.edit().putBoolean(kDone, true).apply(); return }
        val after = ControlTotals.compute { sql -> sdb.query(sql) }
        p.edit().putString(kAfter, ControlTotals.toJson(after)).putBoolean(kDone, true).apply()
        if (before.isNotEmpty()) android.util.Log.i("ZENI", "Миграция v10: расхождений ${ControlTotals.diff(ControlTotals.fromJson(before), after).size}")
    }

    data class Report(val before: Map<String, String>, val after: Map<String, String>, val diff: List<String>, val snapshot: String?)

    fun report(ctx: Context, dbName: String = "moneta.db"): Report? {
        val p = prefs(ctx)
        val b = p.getString(key(BEFORE, dbName), null) ?: return null
        val a = p.getString(key(AFTER, dbName), null) ?: return null
        val bm = ControlTotals.fromJson(b); val am = ControlTotals.fromJson(a)
        return Report(bm, am, ControlTotals.diff(bm, am), p.getString(key(SNAPSHOT, dbName), null)?.takeIf { File(it).exists() })
    }
}
