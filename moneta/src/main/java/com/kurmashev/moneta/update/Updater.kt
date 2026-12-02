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

data class Release(val code: Int, val title: String, val notes: String, val url: String, val size: Long)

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

    /** Свежая сборка на GitHub, если она новее установленной; иначе null */
    suspend fun check(ctx: Context): Release? = withContext(Dispatchers.IO) {
        val c = URL(API).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 10_000; c.readTimeout = 15_000
            c.setRequestProperty("Accept", "application/vnd.github+json")
            if (c.responseCode != 200) return@withContext null
            val o = JSONObject(c.inputStream.bufferedReader().readText())
            val code = o.optString("tag_name").removePrefix("moneta-").toIntOrNull() ?: return@withContext null
            val assets = o.optJSONArray("assets") ?: return@withContext null
            val apk = (0 until assets.length()).map { assets.getJSONObject(it) }
                .firstOrNull { it.optString("name").endsWith(".apk") } ?: return@withContext null
            val r = Release(code, o.optString("name"), o.optString("body").trim(), apk.getString("browser_download_url"), apk.optLong("size"))
            if (r.code > currentCode(ctx)) r else null
        } finally { c.disconnect() }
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
        try {
            val total = conn.contentLengthLong.takeIf { it > 0 } ?: r.size
            conn.inputStream.use { input ->
                f.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    var done = 0L
                    while (true) {
                        val n = input.read(buf); if (n < 0) break
                        out.write(buf, 0, n); done += n
                        if (total > 0) progress(done.toFloat() / total)
                    }
                }
            }
        } finally { conn.disconnect() }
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
