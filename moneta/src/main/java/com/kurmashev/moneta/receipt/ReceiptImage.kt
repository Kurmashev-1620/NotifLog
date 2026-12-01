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
