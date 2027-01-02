package com.kurmashev.moneta.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/** Прицел камеры чеков: четыре стиля (выбор — «Внешний вид» и кнопка в самой камере) */
enum class ScanFrame(val id: String, val title: String) {
    AIM("aim", "Прицел ZENI"), GRID("grid", "Кибер-сетка"), PIXEL("pixel", "QR-пиксели"), MARKET("market", "Биржа");

    val next: ScanFrame get() = entries[(ordinal + 1) % entries.size]

    companion object { fun of(id: String?) = entries.firstOrNull { it.id == id } ?: AIM }
}

// поверх камеры цвета постоянные: фон здесь — комната, а не тема приложения
private val GOLD = Color(0xFFFFC107)
private val CYAN = Color(0xFF3DF5E0)
private val UP = Color(0xFF2ECC71)
private val DOWN = Color(0xFFF0455A)

private fun mix(a: Offset, b: Offset, k: Float) = Offset(a.x + (b.x - a.x) * k, a.y + (b.y - a.y) * k)

/** Точка внутри четырёхугольника: u — слева направо, v — сверху вниз */
private fun at(q: List<Offset>, u: Float, v: Float) = mix(mix(q[0], q[1], u), mix(q[3], q[2], u), v)

/**
 * Прицел. q — углы на экране (верх-лево, верх-право, низ-право, низ-лево), t — секунды, found — чек найден,
 * done — можно снимать (зелёный), k — масштаб (миниатюры в настройках мельче).
 */
fun DrawScope.drawScanFrame(style: ScanFrame, q: List<Offset>, t: Float, found: Boolean, done: Boolean, k: Float = 1f) {
    val px = density * k
    val main = if (done) UP else if (style == ScanFrame.GRID) CYAN else GOLD
    val sweep = 0.5f + 0.5f * sin(t * 2.6f)
    fun corners(part: Float, width: Float) {
        val path = Path()
        q.forEachIndexed { i, p ->
            val a = mix(p, q[(i + 3) % 4], part); val b = mix(p, q[(i + 1) % 4], part)
            path.moveTo(a.x, a.y); path.lineTo(p.x, p.y); path.lineTo(b.x, b.y)
        }
        drawPath(path, main, style = Stroke(width * px, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
    fun dot(p: Offset, side: Float, c: Color = main) = drawRect(c, Offset(p.x - side * px / 2, p.y - side * px / 2), Size(side * px, side * px))
    if (found) drawPath(Path().apply {
        fillType = PathFillType.EvenOdd
        addRect(androidx.compose.ui.geometry.Rect(Offset.Zero, size))
        moveTo(q[0].x, q[0].y); for (i in 1..3) lineTo(q[i].x, q[i].y); close()
    }, Color.Black.copy(alpha = 0.45f))
    when (style) {
        ScanFrame.AIM -> {
            corners(0.17f, 4.5f)
            if (found && !done) drawLine(main, at(q, 0.03f, sweep), at(q, 0.97f, sweep), 2.5f * px, StrokeCap.Round)
        }
        ScanFrame.GRID -> {
            val thin = main.copy(alpha = if (done) 0.55f else 0.38f)
            for (i in 1..5) drawLine(thin, at(q, i / 6f, 0f), at(q, i / 6f, 1f), px)
            for (i in 1..9) drawLine(thin, at(q, 0f, i / 10f), at(q, 1f, i / 10f), px)
            if (found && !done) for (j in 0..10) if (abs(j / 10f - sweep) < 0.09f) for (i in 0..6) dot(at(q, i / 6f, j / 10f), 5f)
            corners(0.10f, 3f)
            q.forEach { drawCircle(main, 5f * px, it) }
        }
        ScanFrame.PIXEL -> {
            val n = floor(t * 7).toInt()
            for (e in 0..3) for (i in 0 until 20) {
                val corner = i < 4 || i > 15
                if (corner || (i * 7 + e * 5 + n) % 5 < 2) dot(mix(q[e], q[(e + 1) % 4], i / 20f), if (corner) 8f else 5f)
            }
            if (found && !done) for (i in 0 until 22) if ((i * 13 + n) % 4 != 0) dot(at(q, i / 22f + 0.02f, sweep), 4f)
        }
        ScanFrame.MARKET -> {
            corners(0.12f, 3f)
            // свечи — только в нижней трети и полупрозрачные: строки чека должны оставаться видны
            if (found) for (i in 0 until 11) {
                val u = (i + 0.9f) / 12.5f
                val h = 0.05f + 0.045f * (1 + sin(i * 2.1f + t * 3)); val base = 0.95f - i * 0.014f - 0.03f * (1 + sin(i * 1.7f))
                val c = (if (i * 5 % 7 > 2) UP else DOWN).copy(alpha = 0.75f)
                drawLine(c, at(q, u, (base + 0.025f).coerceAtMost(1f)), at(q, u, base - h - 0.025f), 1.5f * px)
                drawLine(c, at(q, u, base), at(q, u, base - h), 7f * px)
            }
        }
    }
}

/** Идущее время в секундах; «Удалить анимации» — стоит на месте */
@Composable
internal fun rememberSeconds(still: Boolean): State<Float> = produceState(2.9f, still) {
    if (still) return@produceState
    val start = withFrameNanos { it }
    while (true) withFrameNanos { value = 2.9f + (it - start) / 1e9f }
}

/** Выбор прицела: живые миниатюры с «чеком», за которым он едет */
@Composable
fun ScanFramePicker(selected: ScanFrame, onPick: (ScanFrame) -> Unit) {
    val ctx = LocalContext.current
    val time = rememberSeconds(remember { SaveFeedback.motionOff(ctx) })
    ScanFrame.entries.chunked(2).forEach { row ->
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            row.forEach { f ->
                val sel = f == selected
                Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).clickable(role = Role.RadioButton) { onPick(f) }.semantics { this.selected = sel }) {
                    Canvas(Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFF2B2521))
                        .border(if (sel) 2.dp else 1.dp, if (sel) C.Gold else C.CardHi, RoundedCornerShape(16.dp))) { drawSample(f, time.value) }
                    Text(f.title, color = if (sel) C.Gold else C.Text, fontSize = 13.sp, textAlign = TextAlign.Center, maxLines = 1,
                        fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp))
                }
            }
        }
    }
}

private fun DrawScope.drawSample(f: ScanFrame, t: Float) {
    val cx = size.width / 2 + sin(t * 0.9f) * size.width * 0.13f; val cy = size.height / 2; val a = sin(t * 0.7f) * 0.1f
    val w = size.height * 0.24f; val h = size.height * 0.37f
    val q = listOf(-w to -h, w to -h, w to h, -w to h).map { (x, y) -> Offset(cx + x * cos(a) - y * sin(a), cy + x * sin(a) + y * cos(a)) }
    drawPath(Path().apply { moveTo(q[0].x, q[0].y); for (i in 1..3) lineTo(q[i].x, q[i].y); close() }, Color(0xFFECE9E2))
    for (i in 0 until 8) {
        val v = 0.14f + i * 0.09f
        drawLine(Color(0xFF8B877F), at(q, 0.12f, v), at(q, 0.45f + (i * 7 % 4) * 0.05f, v), density * 1.6f)
        drawLine(Color(0xFF8B877F), at(q, 0.76f, v), at(q, 0.88f, v), density * 1.6f)
    }
    val m = at(q, 0.5f, 0.5f)
    drawScanFrame(f, q.map { mix(m, it, 1.07f) }, t, found = true, done = false, k = 0.62f)
}
