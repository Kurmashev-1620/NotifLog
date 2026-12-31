package com.kurmashev.moneta.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kurmashev.moneta.MonetaApp
import com.kurmashev.moneta.data.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Валюта графика: основная (тенге) или доллары */
private var chartCur = "KZT"

private fun usd(v: Double) = if (chartCur == "USD") "$" + String.format(Locale.US, "%,.2f", v) else money(v, chartCur)
private fun usdShort(v: Double): String {
    val a = abs(v)
    if (chartCur == "USD") return when {
        a >= 1_000_000 -> String.format(Locale.US, "%.2fM", v / 1_000_000)
        a >= 10_000 -> String.format(Locale.US, "%.1fK", v / 1000)
        else -> String.format(Locale.US, "%,.0f", v)
    }
    return when {
        a >= 1_000_000 -> String.format(Locale("ru"), "%.2f млн", v / 1_000_000)
        a >= 10_000 -> String.format(Locale("ru"), "%.0f тыс", v / 1000)
        else -> String.format(Locale("ru"), "%,.0f", v)
    }
}

/** Посчитанный график вместе с валютой и интервалом: пока считается новый, прежние числа не подписываются чужой валютой */
private class CandlesView(val candles: List<Candle>, val cur: String, val interval: PeriodType)

/** Свечной график «капитала» в долларах — как курс на бирже */
@Composable
fun CandlesScreen(onBack: () -> Unit) {
    val base = MonetaApp.instance.prefs.baseCurrency
    val allOps by Store.ops.collectAsState()
    val accounts by Store.accounts.collectAsState()
    val latest by Store.rates.collectAsState()
    // те же счета, что и в балансе: скрытые («не в итого») не участвуют
    val visible = remember(accounts) { accounts.filter { !it.hidden }.map { it.id }.toHashSet() }
    val ops = remember(allOps, visible) { allOps.filter { it.accountId in visible } }
    val start = remember(accounts, latest) {
        accounts.filter { !it.hidden }.sumOf { Rates.convertLatest(latest, it.initialBalance, it.currency, base) ?: 0.0 }
    }
    var rates by remember { mutableStateOf<List<RateEntity>?>(null) }
    LaunchedEffect(Unit) { rates = MonetaApp.dao.allRates() }
    var pickInterval by remember { mutableStateOf(PeriodType.WEEK) }
    var pickCur by remember { mutableStateOf(base) }
    // расчёт — в фоне (PERF-002)
    val r = rates; val cur0 = pickCur; val int0 = pickInterval
    val view = rememberInBackground(ops, r, int0, cur0, start, latest) {
        CandlesView(when {
            cur0 == base -> Candles.build(Candles.pointsBase(ops), int0, startLevel = start)
            r == null -> emptyList()
            else -> Candles.build(Candles.points(ops, r, base), int0, startLevel = Rates.convertLatest(latest, start, base, "USD") ?: 0.0)
        }, cur0, int0)
    }
    // на экране — валюта и интервал готового графика; подсветка кнопок меняется сразу
    val interval = view?.interval ?: pickInterval
    val cur = view?.cur ?: pickCur
    val candles = view?.candles.orEmpty()
    chartCur = cur
    var selected by remember(interval, cur) { mutableStateOf<Int?>(null) }

    val green = C.Income; val red = C.Expense
    val last = candles.lastOrNull()
    val prev = candles.getOrNull(candles.size - 2)
    val change = if (last != null && prev != null && prev.close != 0.0) (last.close - prev.close) / abs(prev.close) * 100 else 0.0
    val upNow = last?.up ?: true

    Column(Modifier.fillMaxSize().background(C.Bg)) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(end = 16.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onBack) { Icon(Icons.Filled.ArrowBack, "Назад", tint = C.Text) }
            // заголовок занимает остаток ширины и сокращается сам — переключатель валют всегда в одну строку
            Column(Modifier.weight(1f).padding(end = 8.dp)) {
                Text("CAPITAL/$cur", color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                Text("остатки + доходы − расходы, по курсу дня", color = C.Dim, fontSize = 12.sp, maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            }
            // валюта графика
            Row(Modifier.clip(RoundedCornerShape(10.dp)).background(C.Card).padding(3.dp)) {
                listOf(base, "USD").distinct().forEach { c ->
                    val sel = c == pickCur
                    Text("${symbol(c)} $c", color = if (sel) C.Text else C.Dim, fontSize = 13.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1, softWrap = false,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(if (sel) C.CardHi else Color.Transparent)
                            .clickable { pickCur = c; selected = null }.padding(horizontal = 10.dp, vertical = 6.dp))
                }
            }
        }
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding()) {
            // ---- Текущее значение и сводка ----
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    // сумма в одну строку: шрифт уменьшается, а не переносит знак валюты на новую строку
                    FitText(if (last != null) usd(last.close) else "—", if (upNow) green else red, 32.sp, minSize = 18.sp, weight = FontWeight.Bold)
                    Text((if (change >= 0) "+" else "") + String.format(Locale.US, "%.2f%%", change) + "  за свечу",
                        color = if (change >= 0) green else red, fontSize = 13.sp)
                }
                if (candles.isNotEmpty()) Column(horizontalAlignment = Alignment.End) {
                    val hi = candles.maxOf { it.high }; val lo = candles.minOf { it.low }
                    StatLine("Максимум", usd(hi)); StatLine("Минимум", usd(lo))
                    StatLine("Оборот", usdShort(candles.sumOf { it.income + it.expense }))
                }
            }
            // ---- Сверка с балансом (FIN-001): одна и та же метрика должна совпадать, различие — объяснено ----
            if (cur == base && last != null) {
                val (balance, missing) = rememberTotal()
                val diff = balance - last.close
                // UI-007: коротко — две суммы и разница; методика — в раскрываемом блоке
                var how by remember { mutableStateOf(false) }
                Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Card)
                    .padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Row { Text("Текущий баланс", color = C.Dim, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        Text(money(balance, base), color = C.Text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, style = Tnum) }
                    Row(Modifier.padding(top = 4.dp)) { Text("Разница с графиком", color = C.Dim, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        Text(if (kotlin.math.abs(diff) >= 1) money(diff, base) else "нет", color = if (kotlin.math.abs(diff) >= 1) ZC.Warn else C.Income,
                            fontSize = 14.sp, fontWeight = FontWeight.SemiBold, style = Tnum) }
                    Row(Modifier.padding(top = 6.dp).clip(RoundedCornerShape(8.dp)).clickable { how = !how }, verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Info, null, tint = C.Dim, modifier = Modifier.size(16.dp))
                        Text("Методика расчёта и переоценка", color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(start = 6.dp).weight(1f))
                        Text(if (how) "Скрыть" else "Подробнее", color = C.Gold, fontSize = 12.sp)
                    }
                    AnimatedVisibility(how, enter = Motion.expandIn, exit = Motion.collapseOut) {
                        Text("График складывает остатки, доходы и расходы по курсу дня каждой операции; баланс — по сегодняшнему курсу. " +
                            "Разница — переоценка счетов в других валютах, переводы со счетами «не в итого»" +
                            (if (missing.isNotEmpty()) " и счета без курса" else "") + ". " +
                            "Свечу можно выбрать нажатием; график листается пальцем и масштабируется щипком.",
                            color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                    }
                }
            }
            // ---- Интервал свечи ----
            Row(Modifier.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(PeriodType.DAY to "1D", PeriodType.WEEK to "1W", PeriodType.MONTH to "1M", PeriodType.YEAR to "1Y").forEach { (p, l) ->
                    val sel = p == pickInterval
                    Text(l, color = if (sel) C.Text else C.Dim, fontSize = 15.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(if (sel) C.CardHi else Color.Transparent)
                            .clickable { pickInterval = p }.padding(horizontal = 12.dp, vertical = 6.dp))
                }
            }
            Row(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                Text("MA7", color = Color(0xFFE8B54B), fontSize = 12.sp); Spacer(Modifier.width(10.dp))
                Text("MA25", color = Color(0xFFB57BE0), fontSize = 12.sp)
            }

            when {
                view == null || (rates == null && cur != base) -> Box(Modifier.fillMaxWidth().height(360.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = C.Mint) }
                candles.isEmpty() -> Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                    Text("Нет операций или курсов валют", color = C.Dim)
                }
                else -> CandleChart(candles, interval, selected, green, red) { selected = it }
            }

            // ---- Детали выбранной (или последней) свечи ----
            val c = candles.getOrNull(selected ?: candles.lastIndex)
            if (c != null) Column(
                Modifier.padding(16.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Card).padding(14.dp)
            ) {
                Text(label(c.start, interval), color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Row { Cell("Открытие", usd(c.open), C.Text, Modifier.weight(1f)); Cell("Закрытие", usd(c.close), if (c.up) green else red, Modifier.weight(1f)) }
                Row { Cell("Максимум", usd(c.high), C.Text, Modifier.weight(1f)); Cell("Минимум", usd(c.low), C.Text, Modifier.weight(1f)) }
                Row { Cell("Доходы", "+" + usd(c.income), green, Modifier.weight(1f)); Cell("Расходы", "−" + usd(c.expense), red, Modifier.weight(1f)) }
                Text("операций: ${c.count}", color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable private fun StatLine(k: String, v: String) {
    Row { Text(k, color = C.Dim, fontSize = 12.sp); Spacer(Modifier.width(10.dp)); Text(v, color = C.Text, fontSize = 12.sp) }
}

@Composable private fun Cell(k: String, v: String, color: Color, m: Modifier) {
    Column(m.padding(vertical = 4.dp)) { Text(k, color = C.Dim, fontSize = 11.sp); Text(v, color = color, fontSize = 14.sp, fontWeight = FontWeight.Medium) }
}

private fun label(start: Long, t: PeriodType): String {
    val f = when (t) {
        PeriodType.DAY -> "d MMMM yyyy"; PeriodType.WEEK -> "'неделя с' d MMMM yyyy"
        PeriodType.MONTH -> "LLLL yyyy"; else -> "yyyy 'год'"
    }
    return SimpleDateFormat(f, Locale("ru")).format(Date(start))
}

@Composable
private fun CandleChart(candles: List<Candle>, interval: PeriodType, selected: Int?, green: Color, red: Color, onSelect: (Int?) -> Unit) {
    val tm = rememberTextMeasurer()
    var candleW by remember(interval) { mutableFloatStateOf(26f) }      // ширина шага свечи, px
    var scroll by remember(interval) { mutableFloatStateOf(0f) }        // сдвиг от правого края, в свечах
    val ma7 = remember(candles) { Candles.ma(candles, 7) }
    val ma25 = remember(candles) { Candles.ma(candles, 25) }
    val grid = C.CardHi; val dim = C.Dim; val text = C.Text; val bg = C.Bg
    val dateFmt = SimpleDateFormat(when (interval) { PeriodType.YEAR -> "yyyy"; PeriodType.MONTH -> "MM/yy"; else -> "dd/MM/yy" }, Locale.US)

    Canvas(
        Modifier.fillMaxWidth().height(420.dp)
            .pointerInput(interval) {
                detectTransformGestures { _, pan, zoom, _ ->
                    candleW = (candleW * zoom).coerceIn(6f, 80f)
                    scroll = (scroll + pan.x / candleW).coerceIn(0f, max(0f, candles.size - 3f))
                }
            }
            .pointerInput(interval, candles.size) {
                detectTapGestures { pos ->
                    val axisW = 64.dp.toPx()
                    val right = size.width - axisW
                    val idxFromRight = ((right - pos.x) / candleW + scroll).toInt()
                    val idx = candles.lastIndex - idxFromRight
                    onSelect(if (idx in candles.indices) idx else null)
                }
            }
    ) {
        val axisW = 64.dp.toPx()
        val volH = 70.dp.toPx(); val dateH = 22.dp.toPx(); val topPad = 18.dp.toPx()
        val chartH = size.height - volH - dateH - topPad - 8.dp.toPx()
        val right = size.width - axisW
        val visible = (right / candleW).toInt() + 1
        val endIdx = (candles.lastIndex - scroll.toInt()).coerceIn(0, candles.lastIndex)
        val startIdx = max(0, endIdx - visible + 1)
        val shiftPx = (scroll - scroll.toInt()) * candleW
        val vis = (startIdx..endIdx)
        var hi = vis.maxOf { candles[it].high }; var lo = vis.minOf { candles[it].low }
        if (hi == lo) { hi += 1; lo -= 1 }
        val padV = (hi - lo) * 0.08; val top = hi + padV; val bot = lo - padV
        fun y(v: Double) = (topPad + (top - v) / (top - bot) * chartH).toFloat()
        fun x(i: Int) = right - (endIdx - i + 0.5f) * candleW + shiftPx
        val small = TextStyle(color = dim, fontSize = 10.sp, fontFeatureSettings = "tnum")

        // сетка и шкала справа
        for (k in 0..4) {
            val v = bot + (top - bot) * k / 4
            val yy = y(v)
            drawLine(grid, Offset(0f, yy), Offset(right, yy), strokeWidth = 1f)
            drawText(tm, usdShort(v), Offset(right + 6f, yy - 7.dp.toPx()), small)
        }
        // всё, что рисуется в поле графика, обрезаем у шкалы справа
        clipRect(left = 0f, top = 0f, right = right, bottom = size.height) {
        // объёмы
        val vMax = vis.maxOf { candles[it].income + candles[it].expense }.takeIf { it > 0 } ?: 1.0
        val volTop = size.height - dateH - volH
        val bodyW = max(2f, candleW * 0.7f)
        for (i in vis) {
            val c = candles[i]; val xx = x(i)
            val h = ((c.income + c.expense) / vMax * (volH - 6.dp.toPx())).toFloat()
            if (h > 0) drawRect((if (c.up) green else red).copy(alpha = 0.55f), Offset(xx - bodyW / 2, volTop + volH - h), Size(bodyW, h))
        }
        // свечи
        for (i in vis) {
            val c = candles[i]; val xx = x(i); val col = if (c.up) green else red
            drawLine(col, Offset(xx, y(c.high)), Offset(xx, y(c.low)), strokeWidth = max(1.5f, candleW * 0.08f))
            val yo = y(c.open); val yc = y(c.close)
            drawRect(col, Offset(xx - bodyW / 2, min(yo, yc)), Size(bodyW, max(2f, abs(yc - yo))))
        }
        // скользящие средние
        fun line(vals: List<Double?>, color: Color) {
            val p = Path(); var started = false
            for (i in vis) { val v = vals[i] ?: continue; if (!started) { p.moveTo(x(i), y(v)); started = true } else p.lineTo(x(i), y(v)) }
            if (started) drawPath(p, color, style = Stroke(1.6f))
        }
        line(ma7, Color(0xFFE8B54B)); line(ma25, Color(0xFFB57BE0))

        // отметки максимума и минимума, как на бирже
        fun mark(idx: Int, v: Double, above: Boolean) {
            val xx = x(idx); val yy = y(v)
            val toLeft = xx > right / 2
            val endX = if (toLeft) xx - 40.dp.toPx() else xx + 40.dp.toPx()
            drawLine(text, Offset(xx, yy), Offset(endX, yy), strokeWidth = 1.2f)
            val t = tm.measure(usd(v), TextStyle(color = text, fontSize = 11.sp, fontFeatureSettings = "tnum"))
            drawText(t, topLeft = Offset(if (toLeft) endX - t.size.width - 4f else endX + 4f, yy - t.size.height / 2f))
        }
        val iHi = vis.maxBy { candles[it].high }; val iLo = vis.minBy { candles[it].low }
        mark(iHi, candles[iHi].high, true); mark(iLo, candles[iLo].low, false)

        }
        // текущее значение — пунктир и плашка справа
        val lastC = candles.last(); val ly = y(lastC.close)
        if (ly in topPad..(topPad + chartH)) {
            val col = if (lastC.up) green else red
            drawLine(col, Offset(0f, ly), Offset(right, ly), strokeWidth = 1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)))
            val t = tm.measure(usdShort(lastC.close), TextStyle(color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"))
            drawRect(col, Offset(right + 2f, ly - t.size.height / 2f - 3f), Size(axisW - 4f, t.size.height + 6f))
            drawText(t, topLeft = Offset(right + 6f, ly - t.size.height / 2f))
        }

        // выбранная свеча — перекрестие
        selected?.takeIf { it in vis }?.let { i ->
            val xx = x(i)
            drawLine(text.copy(alpha = 0.5f), Offset(xx, 0f), Offset(xx, size.height - dateH), strokeWidth = 1f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))
        }

        // даты снизу
        val step = max(1, (110.dp.toPx() / candleW).roundToInt())
        for (i in vis) if ((candles.lastIndex - i) % step == 0) {
            val t = tm.measure(dateFmt.format(Date(candles[i].start)), small)
            drawText(t, topLeft = Offset(x(i) - t.size.width / 2f, size.height - dateH + 4f))
        }
    }
}
