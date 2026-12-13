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
import androidx.compose.ui.graphics.drawscope.scale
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

/** Слой рисунка: путь в координатах 100×100, цвет, толщина линии (0 — заливка) */
class L(val d: String, val color: Long, val stroke: Float = 0f)
/** Иконка: название, градиент фона (две точки), слои */
class Art(val name: String, val bg1: Long, val bg2: Long, val layers: List<L>)

/** Набор нарисованных иконок (без логотипов — своя графика в цветах ваших счетов) */
val ARTS: Map<String, Art> = linkedMapOf(
    "art:bank_burgundy" to Art("Банк бордовый", 0xFFA3123F, 0xFFD8466A, listOf(L("M50 18 L84 38 L16 38 Z", 0xFFFFFFFF), L("M24 44h9v26h-9zM45.5 44h9v26h-9zM67 44h9v26h-9z", 0xFFFFFFFF), L("M18 74h64v8H18z", 0xFFFFFFFF), L("M47 28h6v5h-6z", 0xFFD8466A))),
    "art:bank_green_gold" to Art("Банк зелёно-золотой", 0xFF188A4D, 0xFF2BB673, listOf(L("M50 18 L84 38 L16 38 Z", 0xFFE2B266), L("M24 44h9v26h-9zM45.5 44h9v26h-9zM67 44h9v26h-9z", 0xFFFFFFFF), L("M18 74h64v8H18z", 0xFFE2B266))),
    "art:house_red" to Art("Дом (жильё, ипотека)", 0xFFE2412F, 0xFFF4704F, listOf(L("M50 20 L84 48 H75 V80 H25 V48 H16 Z", 0xFFFFFFFF), L("M43 56h14v24H43z", 0xFFEA5640), L("M30 54h8v8h-8zM62 54h8v8h-8z", 0xFFEA5640))),
    "art:trophy_silver" to Art("Кубок (депозит)", 0xFF26292E, 0xFF3A3E46, listOf(L("M32 22h36v16c0 14-8 22-18 22s-18-8-18-22z", 0xFFDADEE3), L("M32 28c-10 0-12 4-12 8 0 7 6 11 13 12", 0xFFDADEE3, 5f), L("M68 28c10 0 12 4 12 8 0 7-6 11-13 12", 0xFFDADEE3, 5f), L("M38 27h5v11c0 7 2 12 6 15-7-2-11-8-11-16z", 0xFFA9B0B9), L("M46 60h8v10h-8z", 0xFFC4CAD1), L("M34 70h32v9H34z", 0xFFDADEE3))),
    "art:chart_green_gold" to Art("Инвестиции", 0xFF188A4D, 0xFF2BB673, listOf(L("M22 64h11v14H22zM39 54h11v24H39zM56 44h11v34H56z", 0xFFFFFFFF), L("M20 52 L40 38 L54 46 L76 26", 0xFFE2B266, 6f), L("M66 24h12v12", 0xFFE2B266, 6f))),
    "art:coin_dark_yellow" to Art("Монета на тёмном (крипта)", 0xFF1C1E23, 0xFF2C3038, listOf(L("M50 20a30 30 0 1 0 .01 0z", 0xFFF0B90B), L("M50 29a21 21 0 1 0 .01 0z", 0xFF23262C), L("M50 36a14 14 0 1 0 .01 0z", 0xFFF0B90B), L("M50 43a7 7 0 1 0 .01 0z", 0xFF23262C))),
    "art:candles_navy" to Art("Свечи", 0xFF141A2C, 0xFF222944, listOf(L("M32 34v44", 0xFFFFFFFF, 3f), L("M27 44h10v22H27z", 0xFFFFFFFF), L("M50 20v46", 0xFFF2A93B, 3f), L("M45 28h10v28H45z", 0xFFF2A93B), L("M68 32v32", 0xFFFFFFFF, 3f), L("M63 38h10v18H63z", 0xFFFFFFFF))),
    "art:card_gradient" to Art("Карта зелёно-синяя", 0xFF9BE15D, 0xFF1C9CE0, listOf(L("M20 30h60a7 7 0 0 1 7 7v28a7 7 0 0 1-7 7H20a7 7 0 0 1-7-7V37a7 7 0 0 1 7-7z", 0xFFFFFFFF), L("M13 40h74v9H13z", 0xFF1C8FD0), L("M22 56h13v9H22z", 0xFFE8C15A), L("M58 60h20v4H58z", 0xFFB9C6CF))),
    "art:percent_mint" to Art("Процент (вклад)", 0xFF2A2E34, 0xFF3B4048, listOf(L("M71 24 L29 76", 0xFFD6DADF, 9f), L("M34 26a10 10 0 1 0 .01 0z", 0xFF4FE3A3), L("M34 33a3.5 3.5 0 1 0 .01 0z", 0xFF2F3339), L("M66 54a10 10 0 1 0 .01 0z", 0xFF4FE3A3), L("M66 61a3.5 3.5 0 1 0 .01 0z", 0xFF353A41))),
    "art:bag_purple" to Art("Покупки (маркетплейс)", 0xFFC51DB4, 0xFF5A1A8C, listOf(L("M26 38h48l-4 42H30z", 0xFFFFFFFF), L("M40 40v-6a10 10 0 0 1 20 0v6", 0xFFFFFFFF, 5f), L("M38 48a3 3 0 1 0 .01 0zM62 48a3 3 0 1 0 .01 0z", 0xFF8E1BA0))),
    "art:safe_teal" to Art("Сейф (накопления)", 0xFF0F6E73, 0xFF1BA3A0, listOf(L("M22 24h56a6 6 0 0 1 6 6v40a6 6 0 0 1-6 6H22a6 6 0 0 1-6-6V30a6 6 0 0 1 6-6z", 0xFFFFFFFF), L("M50 36a14 14 0 1 0 .01 0z", 0xFF157F80), L("M50 43a7 7 0 1 0 .01 0z", 0xFFFFFFFF), L("M22 76h10v6H22zM68 76h10v6H68z", 0xFFFFFFFF)))
)

/** Нарисованные иконки: ключ → название */
val ART_ICONS: Map<String, String> = linkedMapOf("art:wallet_rm" to "Кошелёк красно-мятный") + ARTS.mapValues { it.value.name }

private val pathCache = HashMap<String, androidx.compose.ui.graphics.Path>()
private fun path(d: String) = pathCache.getOrPut(d) { androidx.compose.ui.graphics.vector.PathParser().parsePathString(d).toPath() }

fun isCustomIcon(key: String) = key.startsWith("art:") || key.startsWith("img:")

@Composable
fun CustomIcon(key: String, size: Int) {
    val shape = RoundedCornerShape((size * 0.32f).dp)
    when {
        key == "art:wallet_rm" -> WalletRedMint(size)
        ARTS.containsKey(key) -> ArtIcon(ARTS.getValue(key), size)
        key.startsWith("img:") -> {
            val bmp = remember(key) { IconFiles.load(key) }
            if (bmp != null) Image(bmp, null, Modifier.size(size.dp).clip(shape), contentScale = ContentScale.Crop)
            else Box(Modifier.size(size.dp).clip(shape).background(C.CardHi))
        }
    }
}

@Composable
private fun ArtIcon(a: Art, size: Int) {
    Canvas(Modifier.size(size.dp)) {
        val k = this.size.width / 100f
        drawRoundRect(androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(a.bg1), Color(a.bg2)), Offset.Zero, Offset(this.size.width, this.size.height)),
            cornerRadius = CornerRadius(30 * k, 30 * k))
        scale(k, k, pivot = Offset.Zero) {
            a.layers.forEach { l ->
                if (l.stroke > 0) drawPath(path(l.d), Color(l.color), style = Stroke(l.stroke,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
                else drawPath(path(l.d), Color(l.color))
            }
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

    /** После восстановления иконок из копии — перечитать файлы */
    fun clearCache() = cache.clear()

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
