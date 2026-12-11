package com.kurmashev.moneta.ui

import android.provider.Settings
import android.view.SoundEffectConstants
import android.view.View
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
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
        if (Appearance.sounds) view.playSoundEffect(SoundEffectConstants.CLICK)     // учитывает системные «звуки нажатия»
        event.value = Event(lines)
    }

    /** Системное «Удалить анимации» (масштаб анимаций 0) или выключено в ZENI — без движения */
    fun motionOff(ctx: android.content.Context): Boolean = !Appearance.saveAnim ||
        try { Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f } catch (_: Exception) { false }
}

@Composable
fun SaveBanner(modifier: Modifier = Modifier) {
    val ev by SaveFeedback.event.collectAsState()
    val ctx = LocalContext.current
    val still = remember(ev?.id) { SaveFeedback.motionOff(ctx) }
    var shown by remember { mutableStateOf<SaveFeedback.Event?>(null) }
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(ev?.id) {
        val e = ev ?: return@LaunchedEffect
        shown = e; visible = true
        delay(2600)
        visible = false
        if (SaveFeedback.event.value?.id == e.id) SaveFeedback.event.value = null
    }
    val ms = 350                      // 300–500 мс по ТЗ
    AnimatedVisibility(visible, modifier,
        enter = if (still) EnterTransition.None else slideInVertically(tween(ms, easing = Motion.Ease)) { -it / 2 } + fadeIn(tween(ms)) + scaleIn(tween(ms), initialScale = 0.94f),
        exit = if (still) ExitTransition.None else fadeOut(tween(220)) + slideOutVertically(tween(220)) { -it / 3 }) {
        val l0 = shown?.lines ?: return@AnimatedVisibility
        // 👁 скрытые суммы — и на плашке
        val l = if (com.kurmashev.moneta.data.Privacy.hide) l0.copy(amount = "•••", today = null, budget = null) else l0
        Row(Modifier.statusBarsPadding().padding(horizontal = 14.dp, vertical = 8.dp).fillMaxWidth()
            .clip(RoundedCornerShape(20.dp)).background(ZC.Elevated).border(1.dp, C.Gold.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
            .clickable { visible = false }.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(34.dp).clip(CircleShape).background(C.Gold), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Check, null, tint = C.OnAccent, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(l.title, color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Text(l.amount, color = if (l.negative) C.Expense else C.Income, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, style = Tnum)
                }
                Text(l.category, color = C.Dim, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                l.today?.let { Text(it, color = C.Dim, fontSize = 12.sp, style = Tnum) }
                l.budget?.let { Text(it, color = if (it.contains("превышен")) C.Expense else C.Mint, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
        }
    }
}
