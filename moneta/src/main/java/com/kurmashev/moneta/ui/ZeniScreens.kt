package com.kurmashev.moneta.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kurmashev.moneta.MonetaApp
import com.kurmashev.moneta.data.*
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Шапка вспомогательных экранов ZENI: «назад», заголовок и необязательная кнопка справа */
@Composable
internal fun ZeniTop(title: String, sub: String? = null, onBack: () -> Unit, action: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().statusBarsPadding().padding(end = 8.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onBack) { Icon(Icons.Filled.ArrowBack, "Назад", tint = C.Text) }
        Column(Modifier.weight(1f)) {
            if (sub != null) Text(sub.uppercase(), color = C.Dim, fontSize = 11.sp, letterSpacing = 0.6.sp)
            Text(title, color = C.Text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        action?.invoke()
    }
}

@Composable
internal fun ZCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) =
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(Z.rCard)).background(C.Card).padding(16.dp), content = content)

@Composable
private fun Stat(value: String, label: String, modifier: Modifier) = Column(modifier) {
    Text(value, color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    Text(label, color = C.Dim, fontSize = 12.sp)
}

// ======================= ZENI Daily =======================

@Composable
fun DailyScreen(day: Long, onBack: () -> Unit, onCalendar: () -> Unit, onOpen: (String) -> Unit) {
    val ops by Store.ops.collectAsState()
    val cats by Store.categories.collectAsState()
    val base = MonetaApp.instance.prefs.baseCurrency
    var shown by remember(day) { mutableStateOf(startOfDay(day)) }
    val d = remember(ops, cats, shown) { Daily.of(shown, ops, cats) }
    val today = startOfDay(System.currentTimeMillis())
    Column(Modifier.fillMaxSize().background(C.Bg)) {
        ZeniTop(if (shown == today) "Твой день" else Daily.dayMonth(shown), Daily.fullDate(shown), onBack) {
            IconButton(onCalendar) { Icon(Icons.Filled.CalendarMonth, "Календарь", tint = C.Gold) }
        }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // листать дни
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton({ shown -= Daily.DAY }) { Icon(Icons.Filled.ChevronLeft, null, tint = C.Dim); Text("Раньше", color = C.Dim) }
                Spacer(Modifier.weight(1f))
                if (shown < today) TextButton({ shown += Daily.DAY }) { Text("Позже", color = C.Dim); Icon(Icons.Filled.ChevronRight, null, tint = C.Dim) }
            }
            ZCard {
                Text(if (shown == today) "Сегодня потрачено" else "Потрачено за день", color = C.Dim, fontSize = 13.sp)
                Text(money(d.spent, base), color = C.Text, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                d.vsAverage?.let { v ->
                    val txt = when {
                        v == 0 -> "Как обычно: на уровне среднего расхода за день"
                        v < 0 -> "На ${-v} % меньше среднего расхода за день"
                        else -> "На $v % больше среднего расхода за день"
                    }
                    Text(txt, color = if (v <= 0) C.Income else C.Dim, fontSize = 13.sp)
                }
                if (d.earned > 0) Text("Поступления: ${money(d.earned, base)}", color = C.Income, fontSize = 13.sp)
                Spacer(Modifier.height(12.dp))
                Row {
                    Stat("${d.purchases}", "Покупок", Modifier.weight(1f))
                    Stat("${d.receipts}", "Чеков", Modifier.weight(1f))
                    Stat("${d.categories}", "Категорий", Modifier.weight(1f))
                }
            }
            if (d.lines.isEmpty()) {
                ZCard { Text("В этот день операций нет.", color = C.Dim) }
            } else {
                Text("Как прошёл день", color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                ZCard {
                    val tf = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
                    d.lines.forEach { l ->
                        Row(Modifier.fillMaxWidth().clickable { onOpen(l.op.id) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(tf.format(Date(l.op.date)), color = C.Dim, fontSize = 12.sp, modifier = Modifier.width(44.dp))
                            CatIcon(l.icon, l.color, 34)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(l.title, color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (l.sub.isNotEmpty()) Text(l.sub, color = C.Dim, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                            val inc = l.op.type == OpType.INCOME
                            Text((if (inc) "+" else "−") + money(kotlin.math.abs(l.op.amount), l.op.currency),
                                color = if (inc) C.Income else C.Expense, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
            d.summary?.let { s ->
                ZCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.AutoAwesome, null, tint = C.Gold, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Итоги дня", color = C.Text, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(s, color = C.Dim, fontSize = 14.sp)
                }
            }
            Spacer(Modifier.navigationBarsPadding().height(16.dp))
        }
    }
}

// ======================= Финансовый календарь =======================

@Composable
fun FinCalendarScreen(onBack: () -> Unit, onDay: (Long) -> Unit) {
    val ops by Store.ops.collectAsState()
    val base = MonetaApp.instance.prefs.baseCurrency
    val now = remember { Calendar.getInstance() }
    var year by remember { mutableStateOf(now.get(Calendar.YEAR)) }
    var month by remember { mutableStateOf(now.get(Calendar.MONTH)) }
    var bySpend by remember { mutableStateOf(false) }
    var picked by remember(year, month) { mutableStateOf<Daily.Cell?>(null) }
    val cells = remember(ops, year, month, bySpend) { Daily.month(year, month, ops, bySpend) }
    val today = startOfDay(System.currentTimeMillis())
    val isCurrent = year == now.get(Calendar.YEAR) && month == now.get(Calendar.MONTH)
    Column(Modifier.fillMaxSize().background(C.Bg)) {
        ZeniTop("Финансовый календарь", null, onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(false to "Активность", true to "Расходы").forEach { (v, t) ->
                    val on = bySpend == v
                    Text(t, color = if (on) C.OnAccent else C.Text, fontSize = 13.sp,
                        modifier = Modifier.clip(RoundedCornerShape(50)).background(if (on) C.Gold else C.Card)
                            .clickable { bySpend = v }.padding(horizontal = 14.dp, vertical = 7.dp))
                }
            }
            ZCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton({ if (month == 0) { month = 11; year-- } else month-- }) { Icon(Icons.Filled.ChevronLeft, "Предыдущий месяц", tint = C.Dim) }
                    Text(Daily.monthTitle(year, month), color = C.Text, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                    IconButton({ if (!isCurrent) { if (month == 11) { month = 0; year++ } else month++ } }, enabled = !isCurrent) {
                        Icon(Icons.Filled.ChevronRight, "Следующий месяц", tint = if (isCurrent) Color.Transparent else C.Dim)
                    }
                }
                Row { listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс").forEach {
                    Text(it, color = C.Dim, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                } }
                Spacer(Modifier.height(6.dp))
                val blanks = Daily.leadingBlanks(year, month)
                val slots: List<Daily.Cell?> = List(blanks) { null } + cells
                slots.chunked(7).forEach { week ->
                    Row(Modifier.fillMaxWidth()) {
                        for (i in 0 until 7) {
                            val c = week.getOrNull(i)
                            Box(Modifier.weight(1f).aspectRatio(1f).padding(3.dp)) {
                                if (c != null) {
                                    val future = c.start > today
                                    val bg = if (c.level == 0) C.CardHi else heat(c.level, bySpend)
                                    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)).background(bg)
                                        .then(if (picked?.start == c.start) Modifier.border(2.dp, C.Text, RoundedCornerShape(8.dp)) else Modifier)
                                        .then(if (c.start == today) Modifier.border(1.dp, C.Gold, RoundedCornerShape(8.dp)) else Modifier)
                                        .clickable(enabled = !future) { picked = c },
                                        contentAlignment = Alignment.Center) {
                                        Text("${c.day}", fontSize = 12.sp,
                                            color = when { future -> C.Dim.copy(alpha = 0.5f); c.level >= 3 -> Color.White; else -> C.Text })
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("меньше", color = C.Dim, fontSize = 11.sp)
                    (0..4).forEach { l ->
                        Box(Modifier.padding(horizontal = 3.dp).size(12.dp).clip(RoundedCornerShape(3.dp))
                            .background(if (l == 0) C.CardHi else heat(l, bySpend)))
                    }
                    Text("больше", color = C.Dim, fontSize = 11.sp)
                }
            }
            val sel = picked
            if (sel != null) ZCard(Modifier.clickable { onDay(sel.start) }) {
                Text(Daily.dayMonth(sel.start), color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Row { Text("Записано операций", color = C.Dim, modifier = Modifier.weight(1f)); Text("${sel.ops}", color = C.Text) }
                Row { Text("Расходы", color = C.Dim, modifier = Modifier.weight(1f)); Text(money(sel.spent, base), color = C.Expense) }
                Spacer(Modifier.height(6.dp))
                Text("Открыть день", color = C.Gold, fontSize = 13.sp)
            } else {
                val total = cells.sumOf { it.ops }; val active = cells.count { it.ops > 0 }
                ZCard {
                    Text(Daily.monthTitle(year, month), color = C.Text, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Row { Text("Дней с записями", color = C.Dim, modifier = Modifier.weight(1f)); Text("$active", color = C.Text) }
                    Row { Text("Операций", color = C.Dim, modifier = Modifier.weight(1f)); Text("$total", color = C.Text) }
                    Row { Text("Расходы", color = C.Dim, modifier = Modifier.weight(1f)); Text(money(cells.sumOf { it.spent }, base), color = C.Expense) }
                    Spacer(Modifier.height(4.dp))
                    Text("Нажмите на день, чтобы увидеть подробности.", color = C.Dim, fontSize = 12.sp)
                }
            }
            Spacer(Modifier.navigationBarsPadding().height(16.dp))
        }
    }
}

/** Цвет ячейки: активность — оттенки акцента (зелёный по макету), расходы — оттенки цвета расходов */
private fun heat(level: Int, bySpend: Boolean): Color {
    val base = if (bySpend) C.Expense else C.Income
    return base.copy(alpha = listOf(0f, 0.28f, 0.48f, 0.72f, 0.95f)[level.coerceIn(0, 4)])
}
