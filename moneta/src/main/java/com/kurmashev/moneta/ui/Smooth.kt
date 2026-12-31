package com.kurmashev.moneta.ui

import android.content.Context
import android.content.res.Resources
import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/*
 * PERF-002: плавность. Тяжёлые расчёты — в фоне, анимации — только в фазе рисования (без пересборки и переразметки экрана).
 * Системный масштаб анимаций Compose учитывает сам: при «Удалить анимации» всё сразу в конечном положении.
 */

/**
 * Расчёт экрана в фоне. Пока считается новый, остаётся прежний результат; null — ещё ни разу не посчитано.
 * При быстрой смене фильтров прежний расчёт отменяется, его результат на экран не попадает.
 * В [calc] передавать значения, снятые в val: сами состояния к моменту расчёта могли уже измениться.
 */
@Composable
fun <T : Any> rememberInBackground(vararg keys: Any?, calc: () -> T?): T? {
    var done by remember { mutableStateOf<T?>(null) }
    LaunchedEffect(*keys) { withContext(Dispatchers.Default) { calc() }?.let { done = it } }
    return done
}

/** Плавная смена содержимого: новое проявляется за [ms]. first — проявить и при самом первом показе */
@Composable
fun Modifier.fadeOnChange(key: Any?, ms: Int = Motion.TAB, first: Boolean = false): Modifier {
    val was = remember { BooleanArray(1) { first } }
    val a = remember(key) { Animatable(if (was[0]) 0f else 1f).also { was[0] = true } }
    LaunchedEffect(a) { if (a.value < 1f) a.animateTo(1f, Motion.tween(ms)) }
    return this.graphicsLayer { alpha = a.value }
}

/**
 * Плавающая кнопка, которая прячется при прокрутке вниз. Отдельная функция: направление прокрутки читается здесь,
 * и его смена не пересобирает весь экран со списком.
 */
@Composable
fun FabSlot(list: LazyListState, modifier: Modifier = Modifier, enabled: Boolean = true, content: @Composable () -> Unit) {
    AnimatedVisibility(enabled && list.fabVisible(), modifier, enter = FabIn, exit = FabOut) { content() }
}

/** Полоса заполнения: длина меняется плавно и только при рисовании. grow — вырасти от нуля при открытии экрана */
@Composable
fun FillBar(fraction: Float, color: Color, track: Color, height: Dp, modifier: Modifier = Modifier,
            min: Float = 0f, roundFill: Boolean = true, grow: Boolean = false) {
    val goal = if (fraction.isNaN()) 0f else fraction.coerceIn(0f, 1f)
    var target by remember { mutableFloatStateOf(if (grow) 0f else goal) }
    if (grow) LaunchedEffect(goal) { target = goal }
    val f = animateFloatAsState(if (grow) target else goal, Motion.tween(Motion.CHART), label = "bar")
    Box(modifier.height(height).clip(RoundedCornerShape(height / 2)).background(track).drawBehind {
        val v = f.value
        if (v > 0f) drawRoundRect(color, size = Size(size.width * v.coerceAtLeast(min), size.height),
            cornerRadius = if (roundFill) CornerRadius(size.height / 2) else CornerRadius.Zero)
    })
}

/** Часть карточки, разбитой на строки ленивого списка: скругления только у первой и последней строки */
fun cardPart(i: Int, count: Int, r: Dp): RoundedCornerShape {
    val top = if (i == 0) r else 0.dp
    val bottom = if (i == count - 1) r else 0.dp
    return RoundedCornerShape(topStart = top, topEnd = top, bottomEnd = bottom, bottomStart = bottom)
}

/**
 * Картинки фона и шапки, которые сейчас на экране: держатся в памяти, чтобы не декодироваться заново при каждом входе.
 * Не больше четырёх (три части фона и шапка) — прежние вытесняются. Первая загрузка — заранее, в фоне ([preload]).
 */
object ArtCache {
    private const val MAX = 4
    private val map = LinkedHashMap<Int, ImageBitmap>(8, 0.75f, true)

    @Synchronized fun get(res: Resources, id: Int): ImageBitmap = map[id] ?: ImageBitmap.imageResource(res, id).also {
        map[id] = it
        while (map.size > MAX) map.remove(map.keys.first())
    }

    /** Что понадобится первому экрану */
    fun wanted(): List<Int> = Backdrop.current()?.let { listOf(it.top, it.center, it.bottom) } ?: listOfNotNull(HeaderArt.current())
    fun preload(ctx: Context, ids: List<Int>) = ids.forEach { try { get(ctx.resources, it) } catch (_: Throwable) {} }
}

@Composable
fun rememberArt(id: Int): ImageBitmap {
    val res = LocalContext.current.resources
    return remember(id) { ArtCache.get(res, id) }
}

/** Во сколько раз уменьшить снимок при чтении (степень двойки), чтобы ширина осталась не меньше нужной */
fun photoSample(width: Int, need: Int): Int {
    var s = 1
    while (need > 0 && width / (s * 2) >= need) s *= 2
    return s
}

/** Фото чека для показа шириной need px; null — файла нет или он не читается. Вызывать не из главного потока */
fun decodePhoto(path: String, need: Int): ImageBitmap? = try {
    val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, o)
    BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = photoSample(o.outWidth, need) })?.asImageBitmap()
} catch (_: Throwable) { null }
