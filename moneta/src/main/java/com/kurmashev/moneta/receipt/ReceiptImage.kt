package com.kurmashev.moneta.receipt

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

object ReceiptImage {

    /** Уменьшаем скан до ~2000 px по длинной стороне — текст читается, а файл весит 200–500 КБ */
    suspend fun prepare(ctx: Context, uri: Uri, maxSide: Int = 1600): ByteArray = withContext(Dispatchers.IO) {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ctx.contentResolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
        val bmp = ctx.contentResolver.openInputStream(uri)!!.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: throw IllegalStateException("Не удалось открыть фото")
        val scale = maxSide.toFloat() / maxOf(bmp.width, bmp.height)
        val out = if (scale < 1f) Bitmap.createScaledBitmap(bmp, (bmp.width * scale).toInt(), (bmp.height * scale).toInt(), true) else bmp
        ByteArrayOutputStream().use { b -> out.compress(Bitmap.CompressFormat.JPEG, 80, b); b.toByteArray() }
    }

    // ---- RECEIPT-003: визуальное сходство (дополнительно к SHA-256 точной копии) ----

    /** dHash: яркость 9×8, бит = «левая точка ярче правой». Похожие снимки дают малое расстояние Хэмминга */
    fun dHash(gray: IntArray): Long {
        require(gray.size == 72)
        var h = 0L; var bit = 0
        for (y in 0 until 8) for (x in 0 until 8) { if (gray[y * 9 + x] > gray[y * 9 + x + 1]) h = h or (1L shl bit); bit++ }
        return h
    }

    fun distance(a: Long, b: Long) = java.lang.Long.bitCount(a xor b)

    /** Порог «почти тот же кадр»: не больше 6 из 64 бит. Только подсказка — сходство само ничего не блокирует */
    const val SIMILAR = 6

    fun hashOf(jpeg: ByteArray): Long? = try {
        val o = BitmapFactory.Options().apply { inSampleSize = 8 }
        val bmp = BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size, o) ?: null
        bmp?.let { b ->
            val s = Bitmap.createScaledBitmap(b, 9, 8, true)
            val g = IntArray(72) { i -> val c = s.getPixel(i % 9, i / 9); ((c shr 16 and 255) * 299 + (c shr 8 and 255) * 587 + (c and 255) * 114) / 1000 }
            dHash(g)
        }
    } catch (_: Throwable) { null }

    private val cache = HashMap<String, Long>()
    fun hashOfFile(path: String): Long? = synchronized(cache) { cache[path] } ?: try {
        val f = File(path); if (!f.exists()) null else hashOf(f.readBytes())?.also { synchronized(cache) { cache[path] = it } }
    } catch (_: Throwable) { null }

    /** Сохраняем фото чека в память приложения */
    fun save(ctx: Context, id: String, jpeg: ByteArray): String {
        val dir = File(ctx.filesDir, "receipts").apply { mkdirs() }
        val f = File(dir, "$id.jpg")
        f.writeBytes(jpeg)
        return f.absolutePath
    }

    /** Понятное имя файла на Диске: «2026-11-27 Магнит 618,06 ₸.jpg» */
    fun driveName(day: String, store: String, total: String): String =
        "$day ${store.replace(Regex("[\\\\/:*?\"<>|]"), " ").trim().take(40)} $total.jpg"
}
