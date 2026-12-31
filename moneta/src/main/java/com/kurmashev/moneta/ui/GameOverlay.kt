package com.kurmashev.moneta.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kurmashev.moneta.MonetaApp
import com.kurmashev.moneta.data.GameFx
import com.kurmashev.moneta.data.Progress
import com.kurmashev.moneta.data.Store
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Game 2.0: очередь всплывающих событий — общая для всего приложения */
object GameQueue {
    val items = mutableStateListOf<GameFx.Ev>()
    /** Последний рассчитанный прогресс — «Мой прогресс» показывает его сразу, пока считает свежий (PERF-001) */
    @Volatile var lastState: Progress.State? = null
}

/**
 * Следит за данными и после каждого изменения (с паузой 1,5 с, чтобы не считать на каждый символ)
 * пересчитывает прогресс в фоне: новые достижения и уровни попадают в очередь плашек.
 * Всё на телефоне, без сети; при выключенном «Мой прогресс» ничего не показывает.
 */
@Composable
fun GameWatcher() {
    val ctx = LocalContext.current
    val ops by Store.ops.collectAsState()
    val cats by Store.categories.collectAsState()
    val accounts by Store.accounts.collectAsState()
    val trips by Store.trips.collectAsState()
    val budgets by Store.budgets.collectAsState()
    val rates by Store.rates.collectAsState()
    val inbox by remember { MonetaApp.dao.pushInbox() }.collectAsState(emptyList())
    val transfers by Store.transfers.collectAsState()
    val balances by Store.balances.collectAsState()
    LaunchedEffect(ops, cats, accounts, trips, budgets, rates, inbox.size, transfers, balances) {
        if (!Appearance.game || ops.isEmpty()) return@LaunchedEffect
        delay(1500)
        val st = withContext(Dispatchers.Default) {
            val receipts = MonetaApp.dao.receiptsOnce()
            val rules = MonetaApp.dao.merchantRulesOnce().size
            val products = try { MonetaApp.instance.db.kn().productCount() } catch (_: Exception) { 0 }
            val now = System.currentTimeMillis()
            val base = MonetaApp.instance.prefs.baseCurrency
            val stats = Progress.budgetStats(budgets, ops, cats, rates, base, now)
            Progress.compute(Progress.Input(ops, receipts, rules, products, accounts, trips, cats, Progress.load(ctx), now,
                Progress.budgetMonths(budgets, ops, cats, rates, MonetaApp.instance.prefs.baseCurrency, now),
                inbox = inbox.size, dupReviewed = com.kurmashev.moneta.data.DupDecisions.all().size,
                transfers = transfers, balancesBase = balancesInBase(accounts, balances, rates, base), base = base,
                passive = Progress.passiveCats(ctx, cats),
                budgetEdge = stats.first, budgetStop = stats.second))
        }
        GameQueue.lastState = st
        val newly = Progress.newlyUnlocked(ctx, st)
        newly.forEach { Progress.markSeen(ctx, it.id) }
        val last = Progress.lastLevel(ctx)
        val ev = GameFx.plan(newly, last, st.level.number)
        Progress.setLastLevel(ctx, maxOf(last, st.level.number))
        GameQueue.items.addAll(ev)
    }
}

/** Плашка сверху (достижение, уровень, сводка) или праздник на весь экран (новый ранг) */
@Composable
fun GameOverlay(onOpen: () -> Unit) {
    val ev = GameQueue.items.firstOrNull() ?: return
    val ctx = LocalContext.current
    val view = LocalView.current
    val set = remember(ev) { Progress.settings(ctx) }
    var shown by remember(ev) { mutableStateOf(false) }
    fun next() { if (GameQueue.items.isNotEmpty()) GameQueue.items.removeAt(0) }
    val big = ev is GameFx.Ev.Rank && set.anim
    LaunchedEffect(ev) {
        shown = true
        if (set.anim) Haptic.success(view)
        delay(if (big) 6000 else 4000)
        shown = false
        delay(350)
        next()
    }
    if (big) {
        val r = ev as GameFx.Ev.Rank
        AnimatedVisibility(shown, enter = fadeIn(tween(250)), exit = fadeOut(tween(300))) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.82f))
                .clickable(remember { MutableInteractionSource() }, null) { shown = false },
                contentAlignment = Alignment.Center) {
                Confetti()
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
                    AnimatedVisibility(shown, enter = scaleIn(tween(450, easing = Motion.Ease)) + fadeIn()) {
                        Box(Modifier.size(112.dp).clip(RoundedCornerShape(30.dp)).border(3.dp, C.Gold, RoundedCornerShape(30.dp))
                            .background(C.Gold.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                            Text("${r.level}", color = C.Gold, fontSize = 40.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    Text(if (r.intro) "НОВАЯ СИСТЕМА: 1000 УРОВНЕЙ" else "НОВЫЙ РАНГ", color = C.Gold, fontSize = 13.sp,
                        letterSpacing = 1.5.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Text(r.title, color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(6.dp))
                    Text(if (r.intro) "Уровень ${r.level} из ${Progress.MAX_LEVEL}. Весь прежний опыт засчитан."
                        else "Уровень ${r.level}" + (Progress.nextRank(r.level)?.let { " · следующий ранг на ${it.first}-м" } ?: ""),
                        color = Color.White.copy(alpha = 0.7f), fontSize = 15.sp, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(28.dp))
                    Text("Нажмите, чтобы продолжить", color = Color.White.copy(alpha = 0.4f), fontSize = 12.sp)
                }
            }
        }
        return
    }
    Box(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp), contentAlignment = Alignment.TopCenter) {
        AnimatedVisibility(shown, enter = slideInVertically(tween(320, easing = Motion.Ease)) { -it * 2 } + fadeIn(),
            exit = slideOutVertically(tween(280)) { -it * 2 } + fadeOut()) {
            val (icon, col, top, title, xp) = banner(ev)
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(C.Sheet).border(1.dp, col.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
                .clickable { shown = false; onOpen() }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(col.copy(alpha = 0.22f))
                    .border(1.dp, col, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                    Icon(icon, null, tint = col, modifier = Modifier.size(26.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(top, color = col, fontSize = 11.sp, letterSpacing = 0.8.sp, fontWeight = FontWeight.SemiBold)
                    Text(title, color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 2)
                }
                if (set.showXp && xp > 0) Text("+$xp XP", color = C.Gold, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

private data class Banner(val icon: ImageVector, val color: Color, val top: String, val title: String, val xp: Int)

private fun banner(ev: GameFx.Ev): Banner = when (ev) {
    is GameFx.Ev.Ach -> Banner(achievementIcon(ev.a.icon), rarityColor(ev.a.rarity),
        "НОВОЕ ДОСТИЖЕНИЕ · ${ev.a.rarity.title.uppercase()}", ev.a.title, ev.a.rarity.xp)
    is GameFx.Ev.Batch -> Banner(Icons.Filled.EmojiEvents, Color(0xFFE0A93B), "НОВЫЕ ДОСТИЖЕНИЯ",
        "Получено достижений: ${ev.count}", ev.xp)
    is GameFx.Ev.Level -> Banner(Icons.Filled.TrendingUp, Color(0xFFFFC107), "НОВЫЙ УРОВЕНЬ",
        "Уровень ${ev.level} · ${Progress.rankName(ev.level)}", 0)
    is GameFx.Ev.Rank -> Banner(Icons.Filled.MilitaryTech, Color(0xFFFFC107), "НОВЫЙ РАНГ",
        "${ev.title} · уровень ${ev.level}", 0)
}

/** Простое конфетти: падающие цветные полоски, без библиотек */
@Composable
private fun Confetti() {
    // один проход: полоски пролетают и гаснут; без анимаций в системе — сразу конец, на экране только текст
    val run = remember { Animatable(0f) }
    LaunchedEffect(Unit) { run.animateTo(1f, tween(2600, easing = LinearEasing)) }
    val parts = remember {
        val rnd = java.util.Random(7)
        val colors = listOf(Color(0xFFFFC107), Color(0xFF3FB68B), Color(0xFF4A90E2), Color(0xFF9B6BDF), Color(0xFFFF5C8A), Color.White)
        List(70) { floatArrayOf(rnd.nextFloat(), rnd.nextFloat(), 0.6f + rnd.nextFloat() * 0.8f, rnd.nextFloat() * 360f, colors.size.let { n -> rnd.nextInt(n).toFloat() }) to colors }
    }
    Canvas(Modifier.fillMaxSize()) {
        val t = run.value
        if (t >= 1f) return@Canvas
        val fade = ((1f - t) / 0.2f).coerceAtMost(1f)
        parts.forEach { (p, colors) ->
            val y = ((p[1] + t * p[2]) % 1.1f) * size.height - 20f
            val x = p[0] * size.width + kotlin.math.sin((t * 6.28f + p[3])) * 18f
            drawRect(colors[p[4].toInt()], Offset(x, y), Size(10f, 18f), alpha = fade)
        }
    }
}

/** Game 2.0 этап 3: остатки счетов в основной валюте (без курса — счёт не учитывается) */
fun balancesInBase(accounts: List<com.kurmashev.moneta.data.AccountEntity>, balances: Map<String, Double>,
                   rates: List<com.kurmashev.moneta.data.RateEntity>, base: String): Map<String, Double> =
    accounts.filter { !it.deleted }.mapNotNull { a ->
        val v = balances[a.id] ?: return@mapNotNull null
        com.kurmashev.moneta.data.Rates.convertLatest(rates, v, a.currency, base)?.let { a.id to it }
    }.toMap()
