package com.kurmashev.moneta

import androidx.test.core.app.ApplicationProvider
import androidx.work.testing.WorkManagerTestInitHelper
import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.google.GoogleSync
import com.kurmashev.moneta.google.Http
import com.kurmashev.moneta.google.SheetFormat
import com.kurmashev.moneta.google.SheetRows
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.URLDecoder

/** Синхронизация целиком на поддельной таблице и поддельном Диске (сети нет, данные вымышленные) */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SheetSyncTest {
    private val app get() = MonetaApp.instance
    private val prefs get() = app.prefs
    private val dao get() = MonetaApp.dao
    private val g = FakeGoogle()

    /** Таблица и Диск в памяти: только запросы, которые делает GoogleSync */
    private class FakeGoogle {
        val grid = HashMap<String, ArrayList<List<Any?>>>()
        val titles = LinkedHashMap<Int, String>().apply { SheetFormat.SHEETS.forEach { put(it.id, it.title) } }
        val files = LinkedHashMap<String, String>()     // скрытая папка: имя → содержимое
        var version = 1L; var copies = 0; var props = JSONObject().put("moneta", "main")
        /** вызывается перед каждым запросом: можно оборвать связь или «поправить таблицу» */
        var before: (String, String) -> Unit = { _, _ -> }

        private fun norm(v: Any?): Any? = if (v == null || v === JSONObject.NULL) "" else v
        private fun range(r: String): Triple<String, Int, Int> {
            val t = r.substringBeforeLast("!").trim('\'').replace("''", "'"); val a = r.substringAfterLast("!").split(":")
            return Triple(t, a[0].dropWhile { it.isLetter() }.toInt(), a.getOrNull(1)?.dropWhile { it.isLetter() }?.toIntOrNull() ?: 100_000)
        }
        fun rows(t: String) = grid.getOrPut(t) { ArrayList() }

        fun answer(method: String, url: String, body: String?): String {
            before(method, url)
            fun json() = JSONObject(body!!)
            return when {
                "/upload/drive/" in url -> {
                    if (method == "PATCH") files[url.substringAfter("/files/").substringBefore("?")] = body!!
                    else { val parts = body!!.split("\r\n\r\n"); files[JSONObject(parts[1].substringBefore("\r\n--")).getString("name")] = parts[2].substringBefore("\r\n--") }
                    "{\"id\":\"x\"}"
                }
                "spaces=appDataFolder" in url -> JSONObject().put("files", JSONArray(files.keys.map { JSONObject().put("id", it).put("name", it) })).toString()
                "/drive/v3/files?q=" in url -> JSONObject().put("files", JSONArray(listOf(JSONObject().put("id", "S1")))).toString()
                "alt=media" in url -> files.getValue(url.substringAfter("/files/").substringBefore("?"))
                url.endsWith("/copy?fields=id") -> { copies++; "{\"id\":\"copy\"}" }
                "/drive/v3/files/S1" in url -> {
                    if (method == "PATCH") json().optJSONObject("appProperties")?.let { p -> p.keys().forEach { props.put(it, p.get(it)) } }
                    JSONObject().put("id", "S1").put("trashed", false).put("version", version.toString()).put("appProperties", props).toString()
                }
                method == "GET" && "?fields=" in url -> JSONObject().put("sheets", JSONArray(titles.map { (id, t) ->
                    JSONObject().put("properties", JSONObject().put("sheetId", id).put("title", t)) })).toString()
                url.endsWith("/values:batchClear") -> {
                    val a = json().getJSONArray("ranges"); for (i in 0 until a.length()) rows(range(a.getString(i)).first).clear(); version++; "{}"
                }
                url.endsWith("/values:batchUpdate") -> {
                    val a = json().getJSONArray("data")
                    for (i in 0 until a.length()) { val v = a.getJSONObject(i).getJSONArray("values"); val (t, from, _) = range(a.getJSONObject(i).getString("range"))
                        val g = rows(t); while (g.size < from - 1 + v.length()) g.add(emptyList())
                        for (k in 0 until v.length()) g[from - 1 + k] = v.getJSONArray(k).let { r -> (0 until r.length()).map { norm(r.opt(it)) } } }
                    version++; "{}"
                }
                url.endsWith(":batchUpdate") -> {
                    val a = json().getJSONArray("requests")
                    for (i in 0 until a.length()) a.getJSONObject(i).optJSONObject("updateSheetProperties")?.takeIf { it.optString("fields") == "title" }
                        ?.getJSONObject("properties")?.let { p -> grid[p.getString("title")] = grid.remove(titles[p.getInt("sheetId")]) ?: ArrayList(); titles[p.getInt("sheetId")] = p.getString("title") }
                    "{}"
                }
                "/values/" in url && method == "GET" -> {
                    val (t, from, to) = range(URLDecoder.decode(url.substringAfter("/values/").substringBefore("?"), "UTF-8"))
                    if (t !in titles.values) throw com.kurmashev.moneta.google.GoogleApiException(400, "нет листа $t")
                    JSONObject().put("values", JSONArray(rows(t).drop(from - 1).take(to - from + 1).map { r -> JSONArray(r) })).toString()
                }
                else -> throw com.kurmashev.moneta.google.GoogleApiException(400, "$method $url")
            }
        }
    }

    private val acc = AccountEntity("sync-acc", "Карта тест", "KZT", updatedAt = 1)
    private val cat = CategoryEntity("sync-cat", "Кафе тест", OpType.EXPENSE, "food", 0xFF000000, updatedAt = 1)
    private fun op(n: Int, amount: Double = 100.0 + n) = OperationEntity("op-$n", OpType.EXPENSE, amount, "KZT", amount, 1.0, "sync-acc", "sync-cat",
        1_798_000_000_000L + n * 60_000L, comment = "трата $n", updatedAt = 1_798_000_000_000L)
    private fun hand(amount: Int, date: Any = 46386.5): List<Any?> = listOf("", date, "Расход", amount, "KZT", "", "", "Кафе тест", "Карта тест", "вручную")
    private val ops get() = g.rows(SheetRows.OPS)
    private fun sync(backup: Boolean = false) = runBlocking { GoogleSync.run(app, "t", forceBackup = backup) }
    private fun live() = runBlocking { dao.operationsOnce() }
    private fun put(n: Int) = runBlocking { dao.upsertOperations((1..n).map { op(it) }) }
    private fun decide(side: String) { prefs.sheetDecisions = prefs.sheetDecisions + JSONObject(prefs.sheetBlock).getString(side) }

    private fun wipe() = runBlocking {
        dao.eraseOperations(); dao.eraseTransfers(); dao.eraseTrips(); dao.eraseBudgets(); dao.eraseRecurring(); dao.eraseCategories(); dao.eraseAccounts()
    }

    @Before fun setUp() {
        try { WorkManagerTestInitHelper.initializeTestWorkManager(ApplicationProvider.getApplicationContext()) } catch (_: Exception) {}
        app.getSharedPreferences("moneta", 0).edit().clear().commit()
        java.io.File(app.filesDir, "sync_S1.json").delete()
        wipe()
        runBlocking { dao.upsertAccount(acc); dao.upsertCategories(listOf(cat)) }
        prefs.baseCurrency = "KZT"; prefs.sheetId = "S1"; prefs.googleEmail = "test@example.com"
        prefs.sheetLayout = "${SheetFormat.LAYOUT}:S1"; prefs.lastBackup = System.currentTimeMillis()
        Http.fake = g::answer
    }

    @After fun tearDown() { Http.fake = null; wipe(); app.getSharedPreferences("moneta", 0).edit().clear().commit() }

    @Test fun ordinaryWork_editDeleteAppend() {
        put(10); assertTrue(sync().message, sync().ok)
        assertEquals(11, ops.size)
        val i = ops.indexOfFirst { it[0] == "op-3" }
        ops[i] = ops[i].toMutableList().also { it[3] = 555 }
        ops.removeAt(ops.indexOfFirst { it[0] == "op-4" })
        ops.add(hand(700)); ops.add(hand(800, "30.12.2026 10:00"))
        assertTrue(sync().ok)
        assertEquals(555.0, live().first { it.id == "op-3" }.amount, 0.0)
        assertTrue(live().none { it.id == "op-4" })
        assertEquals(11, live().size); assertEquals(12, ops.size); assertTrue(ops.none { it[0] == "" })
    }

    @Test fun foreignRowWithoutRate_isNeverOneToOne() {
        val real = Rates.http; Rates.http = { throw java.io.IOException("нет сети") }
        try {
            put(3); sync()
            ops.add(hand(45).toMutableList().also { it[4] = "XTS" })
            assertFalse(sync().ok)                                   // курса нет: ничего не записано и не стёрто
            assertEquals(3, live().size); assertEquals(5, ops.size)
            runBlocking { dao.upsertRates(listOf(RateEntity("2026-01-01", "KZT", 500.0), RateEntity("2026-01-01", "XTS", 2.0))) }
            assertTrue(sync().message, sync().ok)
            val o = live().first { it.currency == "XTS" }
            assertEquals(250.0, o.rate, 1e-6); assertEquals(11_250.0, o.amountBase, 0.01)
        } finally { Rates.http = real }
    }

    @Test fun rowWithoutId_notDuplicated_whenSyncBreaksBeforeWrite() {
        put(5); sync(); ops.add(hand(700))
        g.before = { _, u -> if (u.endsWith("batchClear")) throw java.io.IOException("обрыв") }
        repeat(3) { assertFalse(sync().ok) }
        g.before = { _, _ -> }
        assertTrue(sync().ok)
        assertEquals(1, live().count { it.amount == 700.0 }); assertEquals(6, live().size)
    }

    @Test fun writeBrokenAfterClear_thenRowAppended_nothingIsDeleted() {
        put(30); sync()
        runBlocking { dao.upsertOperation(op(31)) }
        g.before = { _, u -> if (u.endsWith("values:batchUpdate")) throw java.io.IOException("обрыв") }
        assertFalse(sync().ok); assertTrue(ops.isEmpty())
        g.before = { _, _ -> }
        ops.add(emptyList()); ops.add(hand(700))
        assertTrue(sync().ok)
        assertEquals(32, live().size); assertEquals(33, ops.size); assertEquals("", prefs.sheetWriting)
    }

    @Test fun shiftedColumn_stopsBeforeChanges_backupIsStillMade_phoneChoiceRestoresSheet() {
        put(8); sync()
        val bad = ops.map { listOf<Any?>("") + it }; ops.clear(); ops.addAll(bad)
        val r = sync(backup = true)
        assertTrue(r.blocked); assertEquals(8, live().size); assertEquals(bad, ops.toList())
        assertTrue("копия на Диск не зависит от таблицы", g.files.keys.any { it.startsWith("moneta-backup-") })
        decide("phone")
        assertTrue(sync().ok)
        assertEquals(1, g.copies); assertEquals("ID", ops[0][0]); assertEquals(9, ops.size); assertEquals("", prefs.sheetBlock)
    }

    @Test fun massDeletion_waitsForOwner_safetyCopyFirst() {
        put(30); sync()
        val keep = ops.take(3); ops.clear(); ops.addAll(keep)
        assertTrue(sync().blocked); assertEquals(30, live().size); assertEquals(3, ops.size)
        decide("table")
        assertTrue(sync().ok)
        assertEquals(2, live().size); assertTrue(g.files.keys.any { it.startsWith(GoogleSync.SAFETY_PREFIX) })
    }

    @Test fun unreadableRow_staysInSheet() {
        put(5); sync(); ops.add(hand(700, "завтра"))
        assertTrue(sync().blocked); assertEquals(7, ops.size); assertEquals(5, live().size)
        ops[6] = hand(700)
        assertTrue(sync().ok); assertEquals(6, live().size)
    }

    @Test fun rowAddedWhileSyncing_isNotErased() {
        put(5); sync()
        runBlocking { dao.upsertOperation(op(6)) }
        var done = false
        g.before = { _, u -> if (!done && u.contains("/values/") && u.contains("A2%3AI")) { done = true; ops.add(hand(700)); g.version++ } }  // после чтения «Операций»
        assertTrue(sync().ok); assertTrue(done)
        assertEquals(1, live().count { it.amount == 700.0 }); assertEquals(8, ops.size)
    }

    @Test fun renamedSheet_getsItsNameBack() {
        put(5); sync()
        g.titles[1] = "Мои траты"; g.grid["Мои траты"] = g.grid.remove(SheetRows.OPS)!!
        assertTrue(sync().ok); assertEquals(SheetRows.OPS, g.titles[1]); assertEquals(6, ops.size); assertEquals(5, live().size)
    }

    @Test fun reinstall_restoreFromDrive_keepsLaterSheetEdits_andMoments() {
        val home = java.util.TimeZone.getDefault()
        try {
            java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("Asia/Dhaka"))
            put(10); assertTrue(sync(backup = true).ok)
            runBlocking { dao.upsertOperation(op(3, 999.0)) }                                    // поправили после копии
            assertTrue(sync().ok)
            val refund = op(11, -40.0); runBlocking { dao.upsertOperation(refund) }; sync()
            // новый телефон в другом поясе: база пустая, адрес таблицы неизвестен
            wipe(); app.getSharedPreferences("moneta", 0).edit().clear().commit(); java.io.File(app.filesDir, "sync_S1.json").delete()
            prefs.baseCurrency = "KZT"; prefs.googleEmail = "test@example.com"; prefs.sheetLayout = "${SheetFormat.LAYOUT}:S1"
            java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("Asia/Bangkok"))
            val f = g.files.keys.first { it.startsWith("moneta-backup-") }
            val text = runBlocking { GoogleSync.restoreFull(app, "t", GoogleSync.BackupFile(f, f)) }
            assertFalse(text, text.startsWith("Не восстановлено"))
            assertEquals("S1", prefs.sheetId); assertEquals(103.0, live().first { it.id == "op-3" }.amount, 0.0)
            val r = sync(); assertTrue(r.message, r.ok)
            assertEquals(999.0, live().first { it.id == "op-3" }.amount, 0.0)
            assertEquals(-40.0, live().first { it.id == "op-11" }.amount, 0.0)
            assertTrue(live().all { Math.abs(it.date - op(it.id.removePrefix("op-").toInt()).date) < 1000 })
        } finally { java.util.TimeZone.setDefault(home) }
    }

    @Test fun syncStamp_noticesEveryChange() = runBlocking {
        put(2); val a = dao.syncStamp()
        assertEquals(a, dao.syncStamp())
        dao.upsertOperation(op(3)); val b = dao.syncStamp(); assertNotEquals(a, b)
        dao.deleteOperation("op-3"); assertNotEquals(b, dao.syncStamp())
    }
}
