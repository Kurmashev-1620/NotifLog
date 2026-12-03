package com.kurmashev.moneta.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.kurmashev.moneta.MonetaApp
import java.io.File
import java.util.UUID

/*
 * Иконки «на заказ»:
 *  - art:… — нарисованные кодом цветные иконки (весят 0 байт: это не картинки, а рисунок);
 *  - img:… — своё фото из галереи, ужатое до 128×128 (несколько килобайт).
 */

/** Нарисованные иконки: ключ → название */
val ART_ICONS = linkedMapOf(
    "art:wallet_rm" to "Кошелёк красно-мятный"
)

fun isCustomIcon(key: String) = key.startsWith("art:") || key.startsWith("img:")

@Composable
fun CustomIcon(key: String, size: Int) {
    val shape = RoundedCornerShape((size * 0.32f).dp)
    when {
        key == "art:wallet_rm" -> WalletRedMint(size)
        key.startsWith("img:") -> {
            val bmp = remember(key) { IconFiles.load(key) }
            if (bmp != null) Image(bmp, null, Modifier.size(size.dp).clip(shape), contentScale = ContentScale.Crop)
            else Box(Modifier.size(size.dp).clip(shape).background(C.CardHi))
        }
    }
}

/** Кошелёк: левая половина красная, правая мятная, белая строчка по краю, хлястик с кнопкой */
@Composable
private fun WalletRedMint(size: Int) {
    val red = Color(0xFFB8372F); val redDark = Color(0xFF8E2620)
    val mint = Color(0xFFB9DDD2); val mintDark = Color(0xFF8FBDAF)
    val stitch = Color(0xFFF4ECE4)
    Canvas(Modifier.size(size.dp)) {
        val w = this.size.width; val h = this.size.height
        val l = w * 0.10f; val t = h * 0.20f; val bw = w * 0.80f; val bh = h * 0.62f
        val r = CornerRadius(w * 0.11f, w * 0.11f)
        val mid = l + bw * 0.5f
        // тень
        drawRoundRect(Color.Black.copy(alpha = 0.25f), Offset(l + w * 0.02f, t + h * 0.03f), Size(bw, bh), r)
        // две половины
        clipRect(left = 0f, top = 0f, right = mid, bottom = h) { drawRoundRect(red, Offset(l, t), Size(bw, bh), r) }
        clipRect(left = mid, top = 0f, right = w, bottom = h) { drawRoundRect(mint, Offset(l, t), Size(bw, bh), r) }
        // сгиб посередине
        drawLine(redDark.copy(alpha = 0.6f), Offset(mid, t + 2f), Offset(mid, t + bh - 2f), strokeWidth = w * 0.018f)
        // строчка
        val inset = w * 0.055f
        drawRoundRect(stitch.copy(alpha = 0.85f), Offset(l + inset, t + inset), Size(bw - inset * 2, bh - inset * 2),
            CornerRadius(w * 0.07f, w * 0.07f),
            style = Stroke(width = w * 0.022f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(w * 0.05f, w * 0.035f))))
        // хлястик с кнопкой справа
        val tabT = t + bh * 0.36f; val tabH = bh * 0.30f
        drawRoundRect(mintDark, Offset(l + bw * 0.70f, tabT), Size(bw * 0.34f, tabH), CornerRadius(tabH / 2, tabH / 2))
        drawCircle(stitch, radius = tabH * 0.20f, center = Offset(l + bw * 0.86f, tabT + tabH / 2))
        // мазок краски на красной половине — как на рисунке
        drawLine(redDark, Offset(l + bw * 0.12f, t + bh * 0.30f), Offset(l + bw * 0.38f, t + bh * 0.24f), strokeWidth = w * 0.03f)
        drawLine(redDark.copy(alpha = 0.7f), Offset(l + bw * 0.10f, t + bh * 0.70f), Offset(l + bw * 0.30f, t + bh * 0.76f), strokeWidth = w * 0.025f)
    }
}

/** Свои фото-иконки: хранятся в памяти телефона маленькими файлами */
object IconFiles {
    private val cache = HashMap<String, ImageBitmap?>()
    private fun dir(ctx: Context) = File(ctx.filesDir, "icons").apply { mkdirs() }

    fun load(key: String): ImageBitmap? = cache.getOrPut(key) {
        val f = File(dir(MonetaApp.instance), key.removePrefix("img:") + ".webp")
        if (f.exists()) BitmapFactory.decodeFile(f.path)?.asImageBitmap() else null
    }

    /** Фото из галереи → квадрат по центру 128×128, webp ≈ 5–10 КБ. Возвращает ключ img:… */
    fun save(ctx: Context, uri: Uri): String {
        val src = ctx.contentResolver.openInputStream(uri).use { BitmapFactory.decodeStream(it) }
            ?: throw IllegalArgumentException("Не удалось открыть картинку")
        val side = minOf(src.width, src.height)
        val square = Bitmap.createBitmap(src, (src.width - side) / 2, (src.height - side) / 2, side, side)
        val small = Bitmap.createScaledBitmap(square, 128, 128, true)
        val id = UUID.randomUUID().toString().take(12)
        File(dir(ctx), "$id.webp").outputStream().use {
            @Suppress("DEPRECATION")
            small.compress(if (android.os.Build.VERSION.SDK_INT >= 30) Bitmap.CompressFormat.WEBP_LOSSY else Bitmap.CompressFormat.WEBP, 82, it)
        }
        return "img:$id"
    }
}
