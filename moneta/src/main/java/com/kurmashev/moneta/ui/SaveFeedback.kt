package com.kurmashev.moneta.ui

import android.provider.Settings
import android.view.View
import androidx.compose.animation.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kurmashev.moneta.data.SaveSummary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * UX-002: короткое подтверждение после успешной записи. Показывается поверх экранов и не мешает:
 * экран добавления закрывается сразу, следующую операцию можно начинать, плашку можно смахнуть нажатием.
 * Показывается только после того, как запись в базе прошла (вызывается после сохранения).
 */
object SaveFeedback {
    data class Event(val lines: SaveSummary.Lines, val id: Long = System.nanoTime())
    val event = MutableStateFlow<Event?>(null)

    /** Отклик сразу после успешной записи: вибрация и звук — по настройкам, плашка — всегда (без движения, если анимации выключены) */
    fun post(view: View, lines: SaveSummary.Lines) {
        Haptic.success(view)
        if (Appearance.sounds) SaveSound.play()
        event.value = Event(lines)
    }

    /** Системное «Удалить анимации» (масштаб анимаций 0) или выключено в ZENI — без движения */
    fun motionOff(ctx: android.content.Context): Boolean = !Appearance.saveAnim ||
        try { Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f } catch (_: Exception) { false }
}

/**
 * Карточка «Операция записана» по макету владельца: галочка в кольцах с искрами, сумма, «Категория · Подкатегория»,
 * расходы за сегодня и остаток бюджета (строка — только если бюджет задан). Опыт (+5 XP) — только за новую запись и если «Мой прогресс» включён.
 * Карточка в центре, касания мимо неё проходят к экрану; нажатие на неё закрывает сразу.
 */
@Composable
fun SaveBanner(modifier: Modifier = Modifier) {
    val ev by SaveFeedback.event.collectAsState()
    val ctx = LocalContext.current
    val still = remember(ev?.id) { SaveFeedback.motionOff(ctx) }
    var shown by remember { mutableStateOf<SaveFeedback.Event?>(null) }
    var visible by remember { mutableStateOf(false) }
    val draw = remember { Animatable(1f) }
    LaunchedEffect(ev?.id) {
        val e = ev ?: return@LaunchedEffect
        shown = e; visible = true
        // всего ~1 с на экране (просьба владельца), галочка дорисовывается за 350 мс внутри этой секунды
        if (still) draw.snapTo(1f) else { draw.snapTo(0f); launch { draw.animateTo(1f, tween(350, easing = Motion.Ease)) } }
        delay(1000)
        visible = false
        if (SaveFeedback.event.value?.id == e.id) SaveFeedback.event.value = null
    }
    val ms = 250
    AnimatedVisibility(visible, modifier,
        enter = if (still) EnterTransition.None else fadeIn(tween(ms)) + scaleIn(tween(ms, easing = Motion.Ease), initialScale = 0.9f),
        exit = if (still) ExitTransition.None else fadeOut(tween(180)) + scaleOut(tween(180), targetScale = 0.96f)) {
        val l0 = shown?.lines ?: return@AnimatedVisibility
        // 👁 скрытые суммы — и на карточке
        val hide = com.kurmashev.moneta.data.Privacy.hide
        val l = if (hide) l0.copy(amount = "•••", todayValue = null, budgetValue = null) else l0
        val green = C.Income; val gold = C.Gold
        Column(Modifier.padding(horizontal = 36.dp).widthIn(max = 380.dp).fillMaxWidth()
            .clip(RoundedCornerShape(28.dp)).background(ZC.Elevated).border(1.dp, ZC.Divider, RoundedCornerShape(28.dp))
            .clickable { visible = false }.padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            val p = draw.value
            Canvas(Modifier.size(132.dp)) {
                val c = center; val r = size.minDimension / 2
                // искры: расходятся наружу и гаснут к концу
                val sp = ((p - 0.25f) / 0.75f).coerceIn(0f, 1f)
                if (sp > 0f && sp < 1f || still) for (k in 0 until 12) {
                    val a = Math.toRadians(k * 30.0 - 90)
                    val rr = r * (0.80f + 0.18f * sp)
                    drawCircle(if (k % 2 == 0) gold.copy(alpha = if (still) 0.8f else 1f - sp * 0.6f) else green.copy(alpha = if (still) 0.8f else 1f - sp * 0.6f),
                        radius = 2.2.dp.toPx(), center = Offset(c.x + (rr * kotlin.math.cos(a)).toFloat(), c.y + (rr * kotlin.math.sin(a)).toFloat()))
                }
                val ring = (p / 0.5f).coerceIn(0f, 1f)
                drawCircle(green.copy(alpha = 0.18f * ring), r * 0.66f, c, style = Stroke(1.dp.toPx()))
                drawCircle(green.copy(alpha = 0.35f * ring), r * 0.56f, c, style = Stroke(1.dp.toPx()))
                drawCircle(green.copy(alpha = 0.16f), r * 0.48f * (0.85f + 0.15f * ring), c)
                // галочка рисуется штрихом
                val ck = ((p - 0.2f) / 0.6f).coerceIn(0f, 1f)
                if (ck > 0f) {
                    val path = Path().apply {
                        moveTo(c.x - r * 0.21f, c.y + r * 0.01f); lineTo(c.x - r * 0.05f, c.y + r * 0.16f); lineTo(c.x + r * 0.23f, c.y - r * 0.14f)
                    }
                    val m = PathMeasure().apply { setPath(path, false) }
                    val part = Path(); m.getSegment(0f, m.length * ck, part, true)
                    drawPath(part, green, style = Stroke(5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }
            Text(l.title, color = C.Text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(l.amount, color = if (l.negative) C.Expense else C.Income, fontSize = 30.sp, fontWeight = FontWeight.Bold, style = Tnum,
                modifier = Modifier.padding(top = 6.dp))
            Text(l.category, color = C.Dim, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
            if (l.xp > 0) Text("+${l.xp} XP", color = gold, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 6.dp))
            if (l.todayLabel != null || l.budgetLabel != null) {
                Box(Modifier.padding(top = 14.dp, bottom = 10.dp).fillMaxWidth().height(1.dp).background(ZC.Divider))
                l.todayLabel?.let { lab -> SummaryRow(lab, l.todayValue, C.Text) }
                l.budgetLabel?.let { lab -> SummaryRow(lab, l.budgetValue, if (l.budgetOver) C.Expense else C.Income) }
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String?, color: androidx.compose.ui.graphics.Color) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = C.Dim, fontSize = 13.sp, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (value != null) Text(value, color = color, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, style = Tnum, modifier = Modifier.padding(start = 10.dp))
    }
}

/**
 * Короткий сигнал «записано»: две мягкие ноты (до и соль), ~0,2 с, синтезируются в коде — без файлов.
 * Раньше был системный щелчок View.playSoundEffect: он молчит, если в телефоне выключены «Звуки нажатия»,
 * и идёт по системной громкости. Теперь — громкость мультимедиа, как у видео и музыки.
 */
object SaveSound {
    const val RATE = 44100

    val samples: ShortArray by lazy {
        val n = RATE * 220 / 1000
        val out = ShortArray(n)
        fun note(f: Double, startMs: Int, lenMs: Int, amp: Double, buf: DoubleArray) {
            val s0 = RATE * startMs / 1000; val len = RATE * lenMs / 1000
            for (i in 0 until len) {
                val k = s0 + i; if (k >= buf.size) break
                val t = i.toDouble() / RATE
                val env = minOf(1.0, t / 0.004) * kotlin.math.exp(-t * 18.0)      // мягкая атака и затухание
                buf[k] += amp * env * kotlin.math.sin(2 * Math.PI * f * t)
            }
        }
        val buf = DoubleArray(n)
        note(1046.5, 0, 150, 0.32, buf)     // до
        note(1568.0, 70, 150, 0.28, buf)    // соль
        for (i in 0 until n) out[i] = (buf[i].coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        out
    }

    fun play() {
        Thread {
            try {
                val pcm = samples
                val t = android.media.AudioTrack.Builder()
                    .setAudioAttributes(android.media.AudioAttributes.Builder()
                        .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                        .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                    .setAudioFormat(android.media.AudioFormat.Builder()
                        .setEncoding(android.media.AudioFormat.ENCODING_PCM_16BIT).setSampleRate(RATE)
                        .setChannelMask(android.media.AudioFormat.CHANNEL_OUT_MONO).build())
                    .setTransferMode(android.media.AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(pcm.size * 2).build()
                t.write(pcm, 0, pcm.size)
                t.play()
                Thread.sleep(pcm.size * 1000L / RATE + 150)
                t.release()
            } catch (_: Throwable) { }
        }.start()
    }
}
