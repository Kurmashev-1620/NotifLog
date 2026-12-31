package com.kurmashev.moneta.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class Release(val code: Int, val title: String, val notes: String, val url: String, val size: Long, val sha256: String = "")

/*
 * Обновление тестовых сборок: GitHub Actions выкладывает moneta.apk в «Releases»,
 * приложение сравнивает номер сборки со своим и само скачивает и открывает установщик.
 * В Google Play обновлять будет сам магазин — этот модуль там отключим.
 */
object Updater {
    private const val API = "https://api.github.com/repos/Kurmashev-1620/NotifLog/releases/latest"

    fun currentCode(ctx: Context): Long {
        val p = ctx.packageManager.getPackageInfo(ctx.packageName, 0)
        return if (Build.VERSION.SDK_INT >= 28) p.longVersionCode else @Suppress("DEPRECATION") p.versionCode.toLong()
    }

    fun currentName(ctx: Context): String =
        ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: ""

    private const val LATEST = "https://github.com/Kurmashev-1620/NotifLog/releases/latest"
    private const val DOWNLOAD = "https://github.com/Kurmashev-1620/NotifLog/releases/download"

    /**
     * Свежая сборка на GitHub, если она новее установленной; иначе null.
     * Номер берём из переадресации страницы «latest» — у неё нет лимита запросов
     * (у API GitHub лимит 60 запросов в час на IP, а у мобильных операторов один IP на тысячи людей).
     * Ошибка сети — исключение, чтобы не писать «у вас последняя версия», когда проверить не удалось.
     */
    suspend fun check(ctx: Context): Release? = null   // тестовая версия не обновляется из выпусков

    @Suppress("unused") private suspend fun checkReal(ctx: Context): Release? = withContext(Dispatchers.IO) {
        val c = URL(LATEST).openConnection() as HttpURLConnection
        val tag: String
        try {
            c.instanceFollowRedirects = false
            c.connectTimeout = 10_000; c.readTimeout = 15_000
            val code = c.responseCode
            val loc = c.getHeaderField("Location") ?: throw RuntimeException("GitHub ответил $code")
            tag = loc.substringAfterLast("/tag/", "").substringBefore("?")
        } finally { c.disconnect() }
        val num = tag.removePrefix("moneta-").toIntOrNull() ?: throw RuntimeException("Не понял номер сборки: $tag")
        if (num <= currentCode(ctx)) return@withContext null
        // Название и «что нового» — из API, если он доступен; без них тоже обновимся
        var title = "ZENI, сборка $num"; var notes = ""; var size = 0L; var sha = ""
        try {
            val a = URL("https://api.github.com/repos/Kurmashev-1620/NotifLog/releases/tags/$tag").openConnection() as HttpURLConnection
            a.connectTimeout = 8_000; a.readTimeout = 10_000
            a.setRequestProperty("Accept", "application/vnd.github+json")
            if (a.responseCode == 200) {
                val o = JSONObject(a.inputStream.bufferedReader().readText())
                title = o.optString("name", title); notes = o.optString("body").trim()
                val list = o.optJSONArray("assets")
                val apk = (0 until (list?.length() ?: 0)).mapNotNull { list?.optJSONObject(it) }.firstOrNull { it.optString("name") == "moneta.apk" }
                size = apk?.optLong("size") ?: 0L
                // контрольную сумму считает сам GitHub; у старых выпусков её нет (null)
                sha = apk?.optString("digest").orEmpty().let { if (it.startsWith("sha256:")) it.removePrefix("sha256:") else "" }
            }
            a.disconnect()
        } catch (_: Exception) {}
        Release(num, title, notes, "$DOWNLOAD/$tag/moneta.apk", size, sha)
    }

    /**
     * Скачанный файл — тот, что выложен? Возвращает причину отказа или null. Ожидаемое может быть неизвестно (0 и "" —
     * GitHub не ответил на запрос описания): тогда остаётся проверка Android при установке.
     */
    fun problem(size: Long, sha256: String, sentSize: Long, r: Release): String? = when {
        size == 0L || (sentSize > 0 && size != sentSize) || (r.size > 0 && size != r.size) -> "файл скачан не полностью, попробуйте ещё раз"
        r.sha256.isNotEmpty() && !sha256.equals(r.sha256, true) -> "файл не совпадает с выложенным на GitHub, установка отменена"
        else -> null
    }

    /** Скачивает .apk в кэш, сообщая прогресс 0..1 */
    suspend fun download(ctx: Context, r: Release, progress: (Float) -> Unit): File = withContext(Dispatchers.IO) {
        val dir = File(ctx.cacheDir, "updates").apply { mkdirs(); listFiles()?.forEach { it.delete() } }
        val f = File(dir, "moneta-${r.code}.apk")
        var url = r.url
        var conn: HttpURLConnection
        var hops = 0
        while (true) { // GitHub отдаёт файл через переадресацию
            conn = URL(url).openConnection() as HttpURLConnection
            conn.instanceFollowRedirects = false
            conn.connectTimeout = 15_000; conn.readTimeout = 30_000
            val code = conn.responseCode
            if (code in 300..399 && hops++ < 5) { url = conn.getHeaderField("Location"); conn.disconnect(); continue }
            if (code != 200) throw RuntimeException("Сервер ответил $code")
            break
        }
        val md = java.security.MessageDigest.getInstance("SHA-256")
        var got = 0L; val sent = conn.contentLengthLong
        try {
            val total = conn.contentLengthLong.takeIf { it > 0 } ?: r.size
            conn.inputStream.use { input ->
                f.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    var done = 0L
                    while (true) {
                        val n = input.read(buf); if (n < 0) break
                        out.write(buf, 0, n); md.update(buf, 0, n); done += n; got = done
                        if (total > 0) progress(done.toFloat() / total)
                    }
                }
            }
        } finally { conn.disconnect() }
        problem(got, md.digest().joinToString("") { "%02x".format(it) }, sent, r)?.let { f.delete(); throw RuntimeException(it) }
        f
    }

    /** Разрешено ли Moneta ставить приложения (Android спрашивает один раз) */
    fun canInstall(ctx: Context) = ctx.packageManager.canRequestPackageInstalls()

    fun openInstallPermission(ctx: Context) {
        ctx.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${ctx.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun install(ctx: Context, apk: File) {
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", apk)
        ctx.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
