package com.kurmashev.moneta.scan

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import androidx.camera.core.ImageProxy
import java.io.File
import kotlin.math.hypot

/** Кадры камеры → уменьшенные кадры для поиска, снимок → вырезанный чек. Всё на телефоне, в сеть ничего не уходит */
object ReceiptShot {
    private const val SHORT = 120
    private const val MAX_SIDE = 3300

    /** Кадр живой картинки (YUV), повёрнутый «как надо» */
    fun frame(im: ImageProxy): Frame {
        val rot = im.imageInfo.rotationDegrees; val turned = rot % 180 != 0
        val iw = im.width; val ih = im.height
        val (w, h) = sizeFor(if (turned) ih else iw, if (turned) iw else ih)
        val (py, pu, pv) = im.planes
        val by = py.buffer; val bu = pu.buffer; val bv = pv.buffer
        return Frame.of(w, h) { x, y ->
            val p = sensorPoint((x + 0.5f) / w, (y + 0.5f) / h, rot)
            val sx = (p.x * iw).toInt().coerceIn(1, iw - 2); val sy = (p.y * ih).toInt().coerceIn(1, ih - 2)
            var l = 0
            for (j in -1..1) for (i in -1..1) l += by.get((sy + j) * py.rowStride + (sx + i) * py.pixelStride).toInt() and 255
            l /= 9
            val u = (bu.get(sy / 2 * pu.rowStride + sx / 2 * pu.pixelStride).toInt() and 255) - 128
            val v = (bv.get(sy / 2 * pv.rowStride + sx / 2 * pv.pixelStride).toInt() and 255) - 128
            val r = (l + 1.402f * v).toInt().coerceIn(0, 255); val g = (l - 0.344f * u - 0.714f * v).toInt().coerceIn(0, 255)
            val b = (l + 1.772f * u).toInt().coerceIn(0, 255)
            (r shl 16) or (g shl 8) or b
        }
    }

    fun frame(b: Bitmap): Frame {
        val (w, h) = sizeFor(b.width, b.height)
        // в два шага: сразу в 20 раз уменьшать нельзя — строки текста дают шум
        val mid = Bitmap.createScaledBitmap(b, w * 4, h * 4, true); val s = Bitmap.createScaledBitmap(mid, w, h, true)
        val px = IntArray(w * h); s.getPixels(px, 0, w, 0, 0, w, h)
        return Frame.of(w, h) { x, y -> px[y * w + x] }
    }

    private fun sizeFor(w: Int, h: Int) = if (w <= h) SHORT to SHORT * h / w else SHORT * w / h to SHORT

    /** Снимок из памяти, повёрнутый «как надо» и не больше нужного для чтения чека */
    fun decode(im: ImageProxy): Bitmap {
        val buf = im.planes[0].buffer; val bytes = ByteArray(buf.remaining()).also { buf.get(it) }
        var sample = 1; while (maxOf(im.width, im.height) / sample > MAX_SIDE * 3 / 2) sample *= 2
        val b = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
            ?: throw IllegalStateException("Снимок не читается")
        val rot = im.imageInfo.rotationDegrees
        return if (rot == 0) b else Bitmap.createBitmap(b, 0, 0, b.width, b.height, Matrix().apply { postRotate(rot.toFloat()) }, true)
    }

    /** Чек из снимка: ровный — выравниваем, остальные — вырезаем с запасом. null — чек не найден, берём весь кадр */
    fun crop(b: Bitmap, q: Quad?): Bitmap? {
        if (q == null) return null
        if (!q.neat(b.width.toFloat() / b.height)) {
            val r = q.bounds(0.04f); val x = (r[0] * b.width).toInt(); val y = (r[1] * b.height).toInt()
            return Bitmap.createBitmap(b, x, y, ((r[2] * b.width).toInt() - x).coerceAtLeast(1), ((r[3] * b.height).toInt() - y).coerceAtLeast(1))
        }
        val p = q.grow(1.05f).p.map { floatArrayOf(it.x * b.width, it.y * b.height) }
        fun len(a: Int, c: Int) = hypot(p[a][0] - p[c][0], p[a][1] - p[c][1])
        val w = maxOf(len(0, 1), len(3, 2)); val h = maxOf(len(0, 3), len(1, 2))
        val m = Matrix()
        val ok = m.setPolyToPoly(floatArrayOf(p[0][0], p[0][1], p[1][0], p[1][1], p[2][0], p[2][1], p[3][0], p[3][1]), 0,
            floatArrayOf(0f, 0f, w, 0f, w, h, 0f, h), 0, 4)
        if (!ok) return null
        return Bitmap.createBitmap(w.toInt().coerceAtLeast(1), h.toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
            .also { Canvas(it).drawBitmap(b, m, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)) }
    }

    private fun dir(ctx: Context) = File(ctx.cacheDir, "scan").apply { mkdirs() }

    /** Во временный файл; в постоянную память чек кладёт ReceiptQueue.add */
    fun save(ctx: Context, b: Bitmap): Uri {
        val f = File(dir(ctx), "${System.currentTimeMillis()}.jpg")
        f.outputStream().use { b.compress(Bitmap.CompressFormat.JPEG, 92, it) }
        return Uri.fromFile(f)
    }

    /** Старые временные снимки: к этому времени они давно скопированы */
    fun clean(ctx: Context) { dir(ctx).listFiles()?.forEach { if (System.currentTimeMillis() - it.lastModified() > 3_600_000) it.delete() } }
}
