package com.kurmashev.moneta.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Единая шапка экранов ZENI: «назад», заголовок, под ним пояснение и необязательное действие справа */
@Composable
internal fun ZeniTop(title: String, sub: String? = null, onBack: () -> Unit, action: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().background(C.Header).statusBarsPadding().heightIn(min = Z.header).padding(end = 8.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically) {
        IconButton(onBack) { Icon(Icons.Filled.ArrowBack, "Назад", tint = C.Text) }
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (sub != null) Text(sub, color = C.Dim, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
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
fun DailyScreen(day: Long, onBack: () -> Unit, onCalendar: () -> Unit, onOpen: (String) -> Unit, onReceipt: (String) -> Unit = {}) {
    val ops by Store.ops.collectAsState()
    val cats by Store.categories.collectAsState()
    val ctx = androidx.compose.ui.platform.LocalContext.current
    // DAILY-002: товары из подтверждённых чеков; DAILY-003: назначение покупки (хранится отдельно от операций)
    var receipts by remember { mutableStateOf<Map<String, ReceiptEntity>>(emptyMap()) }
    LaunchedEffect(Unit) {
        receipts = try { MonetaApp.dao.receiptsOnce().filter { !it.deleted && it.status == ReceiptStatus.CONFIRMED }.associateBy { it.id } }
            catch (_: Exception) { emptyMap() }
    }
    var labelsTick by remember { mutableStateOf(0) }
    val labels = remember(labelsTick) { Purpose.allOps(ctx) }
    var purposeFor by remember { mutableStateOf<OperationEntity?>(null) }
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
                // отметка «расходов не было» из «Моего прогресса» и календаря — тот же источник
                val marked = remember(shown, ops) { shown in Progress.load(ctx).noSpend }
                ZCard {
                    if (marked) Text("✓ Отмечено: расходов не было", color = C.Income, fontSize = 14.sp)
                    Text(if (marked) "Операций в этот день нет. Отметку можно снять в «Моём прогрессе» или календаре."
                        else "В этот день операций нет.", color = C.Dim)
                }
            } else {
                Text("Как прошёл день", color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                ZCard {
                    val tf = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
                    d.lines.forEach { l ->
                        Row(Modifier.fillMaxWidth().clickable { onOpen(l.op.id) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            // время неизвестно (ровно 00:00:00, обычно импорт) — не выдумываем его
                            Text(if (Daily.timeKnown(l.op.date)) tf.format(Date(l.op.date)) else "", color = C.Dim, fontSize = 12.sp, modifier = Modifier.width(44.dp))
                            CatIcon(l.icon, l.color, 34)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(l.title, color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (l.sub.isNotEmpty()) Text(l.sub, color = C.Dim, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                val r = l.op.receiptId?.let { receipts[it] }
                                if (r != null) {
                                    val items = remember(r) { Daily.receiptItems(r) }
                                    if (items.isNotEmpty()) Text(items, color = C.Dim, fontSize = 12.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                    Text("Чек", color = C.Gold, fontSize = 12.sp, modifier = Modifier.clickable { onReceipt(r.id) }.padding(vertical = 2.dp))
                                }
                                if (l.op.type == OpType.EXPENSE) {
                                    val mine = labels[l.op.id].orEmpty()
                                    Text(if (mine.isEmpty()) "+ назначение" else mine.sorted().joinToString(" · "),
                                        color = if (mine.isEmpty()) C.Dim else C.Gold, fontSize = 12.sp,
                                        modifier = Modifier.clickable { purposeFor = l.op }.padding(vertical = 2.dp))
                                }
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
    purposeFor?.let { o -> PurposeDialog(o, cats) { changed -> purposeFor = null; if (changed) labelsTick++ } }
}

// ======================= Финансовый календарь =======================

@Composable
fun FinCalendarScreen(onBack: () -> Unit, onDay: (Long) -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val ops by Store.ops.collectAsState()
    val base = MonetaApp.instance.prefs.baseCurrency
    val now = remember { Calendar.getInstance() }
    var year by remember { mutableStateOf(now.get(Calendar.YEAR)) }
    var month by remember { mutableStateOf(now.get(Calendar.MONTH)) }
    var mode by remember { mutableStateOf(Daily.Mode.ACTIVITY) }
    var yearView by remember { mutableStateOf(false) }
    var tick by remember { mutableStateOf(0) }
    val noSpend = remember(tick) { Progress.load(ctx).noSpend }
    var picked by remember(year, month, yearView) { mutableStateOf<Long?>(null) }
    val nowMs = System.currentTimeMillis()
    val cells = remember(ops, year, month, mode, yearView, noSpend) {
        if (yearView) Daily.year(year, ops, mode, noSpend, nowMs) else Daily.month(year, month, ops, mode, noSpend, nowMs)
    }
    val today = startOfDay(nowMs)
    val isCurrent = if (yearView) year == now.get(Calendar.YEAR) else year == now.get(Calendar.YEAR) && month == now.get(Calendar.MONTH)
    Column(Modifier.fillMaxSize().background(C.Bg)) {
        ZeniTop("Финансовый календарь", null, onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Daily.Mode.values().forEach { m -> CalChip(m.title, mode == m) { mode = m } }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CalChip("Месяц", !yearView) { yearView = false }
                CalChip("Год", yearView) { yearView = true }
            }
            ZCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton({ if (yearView) year-- else if (month == 0) { month = 11; year-- } else month-- }) {
                        Icon(Icons.Filled.ChevronLeft, if (yearView) "Предыдущий год" else "Предыдущий месяц", tint = C.Dim)
                    }
                    Text(if (yearView) "$year" else Daily.monthTitle(year, month), color = C.Text, fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                    IconButton({ if (!isCurrent) { if (yearView) year++ else if (month == 11) { month = 0; year++ } else month++ } }, enabled = !isCurrent) {
                        Icon(Icons.Filled.ChevronRight, if (yearView) "Следующий год" else "Следующий месяц",
                            tint = if (isCurrent) Color.Transparent else C.Dim)
                    }
                }
                if (yearView) YearGrid(year, cells, mode, picked, today) { picked = it.start }
                // новый месяц мягко проявляется; год — без анимации: в нём сотни ячеек
                else Column(Modifier.fadeOnChange(year * 12 + month)) { MonthGrid(year, month, cells, mode, picked, today) { picked = it.start } }
                Spacer(Modifier.height(8.dp))
                Legend(mode)
            }
            val sel = cells.firstOrNull { it.start == picked }
            if (sel != null) {
                ZCard {
                    Text(Daily.fullDate(sel.start), color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    when (sel.state) {
                        Daily.State.EMPTY -> Text("Записей нет. Это не значит, что трат не было.", color = C.Dim, fontSize = 13.sp)
                        Daily.State.NO_SPEND -> Text("✓ Отмечено: расходов не было", color = C.Income, fontSize = 13.sp)
                        else -> {}
                    }
                    if (sel.state == Daily.State.RECORDED) {
                        Row { Text("Операций", color = C.Dim, modifier = Modifier.weight(1f)); Text("${sel.ops}", color = C.Text) }
                        Row { Text("Расходы", color = C.Dim, modifier = Modifier.weight(1f)); Text(money(sel.spent, base), color = C.Text) }
                        if (sel.earned > 0) Row { Text("Доходы", color = C.Dim, modifier = Modifier.weight(1f)); Text(money(sel.earned, base), color = C.Income) }
                        if (sel.receipts > 0) Row { Text("Чеков", color = C.Dim, modifier = Modifier.weight(1f)); Text("${sel.receipts}", color = C.Text) }
                        if (sel.noSpend) Text("✓ Отмечено: расходов не было", color = C.Income, fontSize = 13.sp)
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton({ onDay(sel.start) }) { Text("Открыть день", color = C.Gold) }
                        Spacer(Modifier.weight(1f))
                        if (sel.noSpend || (sel.state == Daily.State.RECORDED && sel.start in noSpend)) TextButton({
                            Progress.unmarkNoSpend(ctx, sel.start); tick++
                        }) { Text("Снять отметку", color = C.Dim) }
                        else if (Progress.canMarkNoSpend(ops, sel.start, nowMs)) TextButton({
                            Progress.markNoSpend(ctx, ops, sel.start, nowMs); tick++
                        }) { Text("Расходов не было", color = C.Gold) }
                    }
                }
            } else {
                val past = cells.filter { it.state != Daily.State.FUTURE }
                ZCard {
                    Text(if (yearView) "$year год" else Daily.monthTitle(year, month), color = C.Text, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Row { Text("Дней с записями", color = C.Dim, modifier = Modifier.weight(1f)); Text("${past.count { it.state == Daily.State.RECORDED }}", color = C.Text) }
                    Row { Text("Отмечено без расходов", color = C.Dim, modifier = Modifier.weight(1f)); Text("${past.count { it.noSpend }}", color = C.Text) }
                    Row { Text("Дней без записей", color = C.Dim, modifier = Modifier.weight(1f)); Text("${past.count { it.state == Daily.State.EMPTY }}", color = C.Text) }
                    Row { Text("Операций", color = C.Dim, modifier = Modifier.weight(1f)); Text("${past.sumOf { it.ops }}", color = C.Text) }
                    Row { Text("Расходы", color = C.Dim, modifier = Modifier.weight(1f)); Text(money(past.sumOf { it.spent }, base), color = C.Text) }
                    Row { Text("Доходы", color = C.Dim, modifier = Modifier.weight(1f)); Text(money(past.sumOf { it.earned }, base), color = C.Text) }
                    Spacer(Modifier.height(4.dp))
                    Text("Нажмите на день, чтобы увидеть подробности.", color = C.Dim, fontSize = 12.sp)
                }
            }
            Spacer(Modifier.navigationBarsPadding().height(16.dp))
        }
    }
}

@Composable
private fun CalChip(text: String, on: Boolean, onClick: () -> Unit) =
    Text(text, color = if (on) C.OnAccent else C.Text, fontSize = 13.sp,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(if (on) C.Gold else C.Card)
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 7.dp))

/** Фон ячейки по состоянию: будущие и пустые дни — без цвета, отмеченный день без расходов — с галочкой */
private fun cellBg(c: Daily.Cell, mode: Daily.Mode): Color = when {
    c.state == Daily.State.FUTURE -> Color.Transparent
    c.level == 0 -> C.CardHi
    else -> heat(c.level, mode)
}

@Composable
private fun MonthGrid(year: Int, month: Int, cells: List<Daily.Cell>, mode: Daily.Mode, picked: Long?, today: Long, onPick: (Daily.Cell) -> Unit) {
    Row { listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс").forEach {
        Text(it, color = C.Dim, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
    } }
    Spacer(Modifier.height(6.dp))
    val slots: List<Daily.Cell?> = List(Daily.leadingBlanks(year, month)) { null } + cells
    slots.chunked(7).forEach { week ->
        Row(Modifier.fillMaxWidth()) {
            for (i in 0 until 7) {
                val c = week.getOrNull(i)
                Box(Modifier.weight(1f).aspectRatio(1f).padding(3.dp)) {
                    if (c != null) {
                        val future = c.state == Daily.State.FUTURE
                        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)).background(cellBg(c, mode))
                            .then(if (future) Modifier.border(1.dp, C.CardHi, RoundedCornerShape(8.dp)) else Modifier)
                            .then(if (picked == c.start) Modifier.border(2.dp, C.Text, RoundedCornerShape(8.dp)) else Modifier)
                            .then(if (c.start == today) Modifier.border(1.dp, C.Gold, RoundedCornerShape(8.dp)) else Modifier)
                            .clickable(enabled = !future) { onPick(c) },
                            contentAlignment = Alignment.Center) {
                            Text("${c.day}", fontSize = 12.sp,
                                color = when { future -> C.Dim.copy(alpha = 0.45f); c.level == 0 -> C.Text; else -> dayTextColor(heat(c.level, mode), C.Sheet, C.Text) })
                            if (c.noSpend) Text("✓", fontSize = 9.sp, color = C.Income,
                                modifier = Modifier.align(Alignment.TopEnd).padding(top = 1.dp, end = 3.dp))
                        }
                    }
                }
            }
        }
    }
}

private val MONTH_SHORT = listOf("янв", "фев", "мар", "апр", "май", "июн", "июл", "авг", "сен", "окт", "ноя", "дек")

/** Годовой вид: недели — столбцы, дни недели — строки (как календарь вкладов GitHub); листается вбок */
@Composable
private fun YearGrid(year: Int, cells: List<Daily.Cell>, mode: Daily.Mode, picked: Long?, today: Long, onPick: (Daily.Cell) -> Unit) {
    val slots: List<Daily.Cell?> = List(Daily.leadingBlanks(year, 0)) { null } + cells
    val weeks = slots.chunked(7)
    val scroll = rememberScrollState()
    LaunchedEffect(year, scroll.maxValue) {
        // текущий год — сразу к сегодняшней неделе
        if (year == Calendar.getInstance().get(Calendar.YEAR)) scroll.scrollTo(scroll.maxValue * Calendar.getInstance().get(Calendar.DAY_OF_YEAR) / 366)
    }
    Row(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(top = 16.dp, end = 4.dp)) {
            listOf("Пн", "", "Ср", "", "Пт", "", "Вс").forEach { Text(it, color = C.Dim, fontSize = 9.sp, modifier = Modifier.height(15.dp)) }
        }
        Row(Modifier.horizontalScroll(scroll)) {
            weeks.forEach { w ->
                Column(Modifier.padding(end = 3.dp)) {
                    val first = w.firstOrNull { it != null && it.day == 1 }
                    Text(first?.let { MONTH_SHORT[Calendar.getInstance().apply { timeInMillis = it.start }.get(Calendar.MONTH)] } ?: "",
                        color = C.Dim, fontSize = 9.sp, maxLines = 1, softWrap = false, modifier = Modifier.height(16.dp).width(12.dp))
                    for (i in 0 until 7) {
                        val c = w.getOrNull(i)
                        Box(Modifier.padding(bottom = 3.dp).size(12.dp).clip(RoundedCornerShape(3.dp))
                            .background(if (c == null) Color.Transparent else cellBg(c, mode))
                            .then(if (c != null && c.state == Daily.State.FUTURE) Modifier.border(1.dp, C.CardHi, RoundedCornerShape(3.dp)) else Modifier)
                            .then(if (c != null && c.noSpend) Modifier.border(1.5.dp, C.Income, RoundedCornerShape(3.dp)) else Modifier)
                            .then(if (c != null && (c.start == picked || c.start == today)) Modifier.border(1.5.dp, if (c.start == picked) C.Text else C.Gold, RoundedCornerShape(3.dp)) else Modifier)
                            .then(if (c != null && c.state != Daily.State.FUTURE) Modifier.clickable { onPick(c) } else Modifier))
                    }
                }
            }
        }
    }
}

@Composable
private fun Legend(mode: Daily.Mode) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("меньше", color = C.Dim, fontSize = 11.sp)
        (0..4).forEach { l ->
            Box(Modifier.padding(horizontal = 3.dp).size(12.dp).clip(RoundedCornerShape(3.dp))
                .background(if (l == 0) C.CardHi else heat(l, mode)))
        }
        Text("больше", color = C.Dim, fontSize = 11.sp)
    }
    Spacer(Modifier.height(4.dp))
    Text("✓ — вы отметили «расходов не было». Серый день — записей нет: это не значит, что трат не было. " +
        "Будущие дни — пустые рамки.", color = C.Dim, fontSize = 11.sp)
}

/**
 * Цвет интенсивности. Расходы — нейтральным акцентом, а не красным: больше трат — не «плохо», это просто больше записей.
 * Доходы и учёт — зелёным, как в макете.
 */
internal fun heat(level: Int, mode: Daily.Mode): Color {
    val base = when (mode) { Daily.Mode.SPENT -> C.Gold; Daily.Mode.RECEIPTS -> C.Mint; else -> C.Income }
    return base.copy(alpha = listOf(0f, 0.28f, 0.48f, 0.72f, 0.95f)[level.coerceIn(0, 4)])
}

/** Число дня на цветной клетке: цвет текста темы, а если он плохо читается (контраст ниже 4,5) — чёрный или белый */
internal fun dayTextColor(cell: Color, card: Color, text: Color): Color {
    val bg = cell.compositeOver(card).luminance()
    fun contrast(c: Color): Float { val l = c.luminance(); return (maxOf(l, bg) + 0.05f) / (minOf(l, bg) + 0.05f) }
    return if (contrast(text) >= 4.5f) text else listOf(Color.Black, Color.White).maxByOrNull { contrast(it) }!!
}

// ======================= Мой прогресс (геймификация) =======================

/** Результат фонового расчёта экрана «Мой прогресс» */
private data class ProgressCalc(val st: Progress.State, val canMark: Boolean)

@Composable
fun ProgressScreen(onBack: () -> Unit, onAppearance: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val ops by Store.ops.collectAsState()
    val cats by Store.categories.collectAsState()
    val accounts by Store.accounts.collectAsState()
    val trips by Store.trips.collectAsState()
    val balances by Store.balances.collectAsState()
    val base = MonetaApp.instance.prefs.baseCurrency
    var tick by remember { mutableStateOf(0) }          // перечитать журнал после действия
    var toast by remember { mutableStateOf<String?>(null) }
    val now = System.currentTimeMillis()
    val week = Progress.weekKey(now)
    val log = remember(tick) { Progress.load(ctx) }
    val budgets by Store.budgets.collectAsState()
    val rates by Store.rates.collectAsState()
    val inbox by remember { MonetaApp.dao.pushInbox() }.collectAsState(emptyList())
    val transfers by Store.transfers.collectAsState()
    // PERF-001: прогресс (100+ достижений по тысячам операций) считается в фоне, а не во время открытия экрана.
    // Пока считается — показываем последний результат (его держит GameWatcher), экран открывается сразу
    var calc by remember { mutableStateOf(GameQueue.lastState?.let { ProgressCalc(it, false) }) }
    LaunchedEffect(ops, cats, accounts, trips, budgets, rates, inbox.size, transfers, balances, tick) {
        val r = withContext(Dispatchers.Default) {
            val receipts = MonetaApp.dao.receiptsOnce()
            val rules = MonetaApp.dao.merchantRulesOnce().size
            val products = try { MonetaApp.instance.db.kn().productCount() } catch (_: Exception) { 0 }
            val snapshot = if (ops.isEmpty()) emptySet() else Progress.sortSnapshot(ctx, week, Progress.uncategorized(ops, cats))
            val bstats = Progress.budgetStats(budgets, ops, cats, rates, base, now)
            val st = Progress.compute(Progress.Input(ops, receipts, rules, products, accounts, trips, cats, Progress.load(ctx), now,
                Progress.budgetMonths(budgets, ops, cats, rates, base, now),
                inbox = inbox.size, dupReviewed = com.kurmashev.moneta.data.DupDecisions.all().size,
                transfers = transfers, balancesBase = balancesInBase(accounts, balances, rates, base),
                base = base, passive = Progress.passiveCats(ctx, cats),
                budgetEdge = bstats.first, budgetStop = bstats.second), snapshot)
            ProgressCalc(st, Progress.canMarkNoSpend(ops, now, now))
        }
        calc = r
        GameQueue.lastState = r.st
    }
    val view = androidx.compose.ui.platform.LocalView.current
    val set = log.settings
    LaunchedEffect(calc?.st) {
        val st = calc?.st ?: return@LaunchedEffect
        val got = Progress.claimTasks(ctx, st)
        if (got > 0) { toast = if (set.showXp) "Задание выполнено: +$got XP" else "Задание выполнено"; tick++ }
        // Game 2.0: новые достижения показывает общая плашка поверх экрана (GameWatcher/GameOverlay)
    }
    var reconcile by remember { mutableStateOf(false) }
    var showcase by remember { mutableStateOf(Progress.showcase(ctx)) }

    Column(Modifier.fillMaxSize().background(C.Bg)) {
        ZeniTop("Мой прогресс", null, onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (!Appearance.game) {
                ZCard {
                    Text("Мой прогресс выключен", color = C.Text, fontWeight = FontWeight.SemiBold)
                    Text("Включить можно в «Внешний вид» → «Мой прогресс».", color = C.Dim, fontSize = 13.sp)
                    TextButton(onAppearance) { Text("Открыть «Внешний вид»", color = C.Gold) }
                }
                return@Column
            }
            val c0 = calc
            if (c0 == null) {
                ZCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(color = C.Gold, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(12.dp))
                        Text("Считаю прогресс…", color = C.Dim)
                    }
                }
                return@Column
            }
            val st = c0.st
            val canMark = c0.canMark
            toast?.let { t -> ZCard { Text(t, color = C.Income, fontWeight = FontWeight.SemiBold) } }
            // уровень
            if (set.showXp) ZCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(56.dp).clip(RoundedCornerShape(14.dp)).border(2.dp, C.Gold, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center) {
                        Text("${st.level.number}", color = C.Gold, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text("УРОВЕНЬ ${st.level.number}", color = C.Dim, fontSize = 11.sp, letterSpacing = 0.6.sp)
                        Text(st.level.name, color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text(st.level.to?.let { "${st.xp} / $it XP" } ?: "${st.xp} XP", color = C.Gold, fontSize = 13.sp)
                        Progress.nextRank(st.level.number)?.let { (lv, name) ->
                            Text("Следующий ранг — «$name» на $lv-м уровне", color = C.Dim, fontSize = 12.sp)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                val to = st.level.to
                val frac = if (to == null) 1f else ((st.xp - st.level.from).toFloat() / (to - st.level.from)).coerceIn(0f, 1f)
                Bar(frac, grow = true)
                Spacer(Modifier.height(6.dp))
                Text(if (to == null) "Высший уровень — Легенда ZENI" else "До ${st.level.number + 1}-го уровня — ${to - st.xp} XP · всего уровней ${Progress.MAX_LEVEL}", color = C.Dim, fontSize = 12.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf("${st.days}" to "Дней учёта", "${st.receipts}" to "Чеков",
                    "${st.achievements.count { it.done }}/${st.achievements.size}" to "Достижения").forEach { (v, l) ->
                    ZCard(Modifier.weight(1f)) {
                        Text(v, color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.CenterHorizontally))
                        Text(l, color = C.Dim, fontSize = 12.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
                    }
                }
            }
            StreakCard(st.streak, canMark, startOfDay(now) in log.noSpend,
                onMark = { if (Progress.markNoSpend(ctx, ops, now, now)) { toast = "Отмечено: сегодня расходов не было"; tick++ } },
                onUnmark = { Progress.unmarkNoSpend(ctx, now); toast = null; tick++ })
            if (set.showXp && st.historyOps > 0 && !log.history) HistoryCard(ops, st) { r ->
                Progress.setHistory(ctx, true); toast = "Опыт за историю начислен: +${r.xp} XP"; tick++
            }
            // задания: дня, недели, месяца
            listOf(Progress.DAY to "Задание дня", Progress.WEEK to "Задания недели", Progress.MONTH to "Задания месяца").forEach { (scope, head) ->
            val list = st.tasks.filter { it.scope == scope }
            if (list.isNotEmpty()) Text(head, color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            list.forEach { t ->
                ZCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(t.title, color = C.Text, fontWeight = FontWeight.SemiBold)
                            Text(t.hint, color = C.Dim, fontSize = 12.sp)
                        }
                        if (set.showXp) Text(if (t.done) "✓ +${t.xp} XP" else "+${t.xp} XP", color = if (t.done) C.Income else C.Gold, fontSize = 13.sp)
                        else if (t.done) Text("✓", color = C.Income, fontSize = 15.sp)
                    }
                    Spacer(Modifier.height(8.dp))
                    Bar(if (t.need == 0) 1f else t.have.toFloat() / t.need, grow = true)
                    Spacer(Modifier.height(4.dp))
                    Text("${t.have} из ${t.need}", color = C.Dim, fontSize = 12.sp)
                    when (t.id) {
                        "balance" -> if (!t.done) TextButton({ reconcile = true }) { Text("Сверить остатки", color = C.Gold) }
                        "review" -> if (!t.done) TextButton({
                            if (Progress.markWeekReview(ctx)) { toast = "Обзор недели проведён: +${Progress.XP_WEEK} XP"; tick++ }
                        }) { Text("Обзор посмотрел", color = C.Gold) }
                    }
                    if (t.id == "review" && !t.done) WeekReview(ops, cats, base)
                    if (t.id == "day_log" && !t.done && canMark) TextButton({
                        if (Progress.markNoSpend(ctx, ops, now, now)) { toast = "Отмечено: сегодня расходов не было"; tick++ }
                    }) { Text("Сегодня расходов не было", color = C.Gold) }
                    if (t.id == "m_balance" && !t.done) TextButton({ reconcile = true }) { Text("Сверить остатки", color = C.Gold) }
                }
            }
            }
            // обзор месяца
            MonthReview(ops, cats, base, done = Progress.monthKey(now) in log.monthReviews) {
                if (Progress.markMonthReview(ctx)) { toast = "Обзор месяца проведён: +${Progress.XP_MONTH} XP"; tick++ }
            }
            // достижения (Game 2.0: витрина, ближайшее, фильтры, лестницы, секретные)
            AchievementsBlock(st.achievements, showcase, set.showXp,
                onPin = { id -> showcase = Progress.toggleShowcase(ctx, id) })
            GameSettingsCard(set) { Progress.setSettings(ctx, it); toast = null; tick++ }
            // как начисляется опыт
            if (set.showXp) Text("Как начисляется опыт", color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            if (set.showXp) ZCard {
                st.lines.forEach { l ->
                    Row(Modifier.padding(vertical = 3.dp)) {
                        Text(l.title, color = C.Text, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        Text(if (l.each == 1) "${l.xp} XP" else "+${l.each} XP × ${l.count}", color = C.Dim, fontSize = 13.sp)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("Повторное сохранение, удаление и повторная запись той же операции опыта не дают. " +
                    "Записи из прежнего приложения дают опыт после анализа истории, по тем же правилам.",
                    color = C.Dim, fontSize = 12.sp)
                if (log.history && st.historyOps > 0) TextButton({ Progress.setHistory(ctx, false); toast = null; tick++ }) {
                    Text("Убрать опыт за историю", color = C.Dim)
                }
            }
            Spacer(Modifier.navigationBarsPadding().height(16.dp))
        }
    }
    if (reconcile) ReconcileDialog(accounts.filter { !it.hidden }, balances, onDone = { msg -> toast = msg; tick++ }) { reconcile = false }
}

@Composable
private fun StreakCard(st: Progress.Streak, canMark: Boolean, marked: Boolean, onMark: () -> Unit, onUnmark: () -> Unit) {
    ZCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.LocalFireDepartment, null, tint = if (st.current > 0) C.Gold else C.Dim, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("Серия учёта", color = C.Dim, fontSize = 12.sp)
                Text(if (st.current > 0) "${st.current} ${dayWord(st.current)} подряд" else "Начните новую серию",
                    color = C.Text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("Лучшая: ${st.best}", color = C.Dim, fontSize = 12.sp)
                Text("Всего дней: ${st.days}", color = C.Dim, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(6.dp))
        when {
            marked -> Row(verticalAlignment = Alignment.CenterVertically) {
                Text("✓ Сегодня расходов не было", color = C.Income, fontSize = 13.sp, modifier = Modifier.weight(1f))
                TextButton(onUnmark) { Text("Снять", color = C.Dim) }
            }
            st.today -> Text("✓ Сегодня учёт уже есть", color = C.Income, fontSize = 13.sp)
            canMark -> TextButton(onMark, contentPadding = PaddingValues(0.dp)) { Text("Сегодня расходов не было", color = C.Gold) }
        }
        Text("Отметка не создаёт операцию. Один пропущенный день серию не прерывает, а опыт и достижения не пропадают никогда.",
            color = C.Dim, fontSize = 11.sp)
    }
}

private fun dayWord(n: Int): String {
    val m10 = n % 10; val m100 = n % 100
    return when { m10 == 1 && m100 != 11 -> "день"; m10 in 2..4 && m100 !in 12..14 -> "дня"; else -> "дней" }
}

internal fun rarityColor(r: Progress.Rarity): Color = when (r) {
    Progress.Rarity.COMMON -> Color(0xFF3FB68B)
    Progress.Rarity.RARE -> Color(0xFF4A90E2)
    Progress.Rarity.EPIC -> Color(0xFF9B6BDF)
    Progress.Rarity.LEGENDARY -> Color(0xFFE0A93B)
    Progress.Rarity.MYTHIC -> Color(0xFFFF5C8A)
}

internal fun achievementIcon(id: String): androidx.compose.ui.graphics.vector.ImageVector = when (id) {
    "flag" -> Icons.Filled.Flag
    "fire" -> Icons.Filled.LocalFireDepartment
    "flight" -> Icons.Filled.Flight
    "receipt" -> Icons.Filled.ReceiptLong
    "box" -> Icons.Filled.Inventory2
    "calendar" -> Icons.Filled.CalendarMonth
    "store" -> Icons.Filled.Storefront
    "verified" -> Icons.Filled.Verified
    "explore" -> Icons.Filled.Explore
    "bolt" -> Icons.Filled.Bolt
    "insights" -> Icons.Filled.Insights
    "archive" -> Icons.Filled.Archive
    "savings" -> Icons.Filled.Savings
    "list" -> Icons.Filled.FormatListNumbered
    "event" -> Icons.Filled.Event
    "currency" -> Icons.Filled.CurrencyExchange
    "public" -> Icons.Filled.Public
    "inbox" -> Icons.Filled.Inbox
    "rule" -> Icons.Filled.Rule
    "pizza" -> Icons.Filled.LocalPizza
    "celebration" -> Icons.Filled.Celebration
    "schedule" -> Icons.Filled.Schedule
    "night" -> Icons.Filled.Nightlight
    "sun" -> Icons.Filled.WbSunny
    "coin" -> Icons.Filled.Toll
    "coffee" -> Icons.Filled.LocalCafe
    "cake" -> Icons.Filled.Cake
    "search" -> Icons.Filled.ManageSearch
    "trending" -> Icons.Filled.TrendingUp
    "trendingdown" -> Icons.Filled.TrendingDown
    "rocket" -> Icons.Filled.RocketLaunch
    "work" -> Icons.Filled.Work
    "handyman" -> Icons.Filled.Handyman
    "domain" -> Icons.Filled.Domain
    "waves" -> Icons.Filled.Waves
    "gold" -> Icons.Filled.Diamond
    "crypto" -> Icons.Filled.CurrencyBitcoin
    "wolf" -> Icons.Filled.Pets
    "pen" -> Icons.Filled.Edit
    "speed" -> Icons.Filled.Speed
    "block" -> Icons.Filled.Block
    "crown" -> Icons.Filled.WorkspacePremium
    "sell" -> Icons.Filled.Sell
    "history" -> Icons.Filled.History
    "replay" -> Icons.Filled.Replay
    "diamond" -> Icons.Filled.Diamond
    "pie" -> Icons.Filled.PieChart
    "sync" -> Icons.Filled.Sync
    else -> Icons.Filled.Star
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun AchievementCard(a: Progress.Achievement, modifier: Modifier, pinned: Boolean = false, showXp: Boolean = true,
                            onPin: ((String) -> Unit)? = null) {
    val col = rarityColor(a.rarity)
    val tint = if (a.done) col else C.Dim.copy(alpha = 0.6f)
    val hidden = a.secret && !a.done
    Column(modifier.clip(RoundedCornerShape(Z.rCard)).background(C.Card)
        .then(if (a.done) Modifier.border(if (pinned) 2.dp else 1.dp, col.copy(alpha = if (pinned) 1f else 0.6f), RoundedCornerShape(Z.rCard)) else Modifier)
        .then(if (a.done && onPin != null) Modifier.combinedClickable(onClick = {}, onLongClick = { onPin(a.id) }) else Modifier)
        .padding(14.dp)) {
        Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(tint.copy(alpha = if (a.done) 0.18f else 0.10f)),
            contentAlignment = Alignment.Center) {
            Icon(if (hidden) Icons.Filled.Lock else achievementIcon(a.icon), null, tint = tint, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text(if (hidden) "???" else a.title, color = if (a.done) C.Text else C.Dim, fontWeight = FontWeight.SemiBold)
        Text(a.rarity.title + (if (a.secret) " · секретное" else "") + (if (showXp) " · +${a.rarity.xp} XP" else ""), color = tint, fontSize = 11.sp)
        Text(if (hidden) "Намёк: ${a.clue}" else a.hint, color = C.Dim, fontSize = 12.sp)
        if (!a.done && !hidden && a.progress != null) Text(a.progress, color = C.Dim, fontSize = 11.sp)
        if (pinned) Text("★ в витрине", color = col, fontSize = 11.sp)
    }
}

/** Game 2.0: витрина, ближайшее достижение, фильтры, лестницы и остальные достижения */
@Composable
private fun AchievementsBlock(list: List<Progress.Achievement>, showcase: List<String>, showXp: Boolean, onPin: (String) -> Unit) {
    var filter by rememberSaveable { mutableStateOf("all") }
    Text("Достижения", color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    // витрина
    val pinned = showcase.mapNotNull { id -> list.firstOrNull { it.id == id && it.done } }
    if (pinned.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        pinned.forEach { a ->
            val col = rarityColor(a.rarity)
            Column(Modifier.weight(1f).clip(RoundedCornerShape(Z.rCard)).background(C.Card).border(2.dp, col, RoundedCornerShape(Z.rCard)).padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(achievementIcon(a.icon), null, tint = col, modifier = Modifier.size(30.dp))
                Text(a.title, color = C.Text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, maxLines = 2)
            }
        }
        repeat(Progress.SHOWCASE_MAX - pinned.size) { Spacer(Modifier.weight(1f)) }
    }
    Text(if (pinned.isEmpty()) "Удерживайте полученное достижение — оно попадёт в витрину (до трёх)"
        else "Витрина: удерживайте достижение, чтобы добавить или убрать", color = C.Dim, fontSize = 11.sp)
    // ближайшее
    Progress.nearest(list)?.let { a ->
        ZCard {
            Text("Ближайшее достижение", color = C.Dim, fontSize = 12.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(achievementIcon(a.icon), null, tint = rarityColor(a.rarity), modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text(a.title, color = C.Text, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text("осталось ${a.need - a.have}", color = C.Gold, fontSize = 13.sp)
            }
            Spacer(Modifier.height(6.dp)); Bar(a.ratio)
            Text(a.hint, color = C.Dim, fontSize = 12.sp)
        }
    }
    // фильтры
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("all" to "Все", "done" to "Полученные", "ladders" to "Лестницы", "kiyosaki" to "Кийосаки", "film" to "Фильмы",
            "wallstreet" to "Уолл-стрит", "secret" to "Секретные").forEach { (k, t) ->
            val on = filter == k
            Text(t, color = if (on) C.OnAccent else C.Text, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                modifier = Modifier.clip(RoundedCornerShape(50)).background(if (on) C.Gold else C.Card).clickable { filter = k }
                    .padding(horizontal = 14.dp, vertical = 7.dp))
        }
    }
    val ladders = list.filter { it.group.startsWith("ladder:") }.groupBy { it.group.removePrefix("ladder:") }
    if (filter == "all" || filter == "ladders") Progress.LADDERS.forEach { d -> ladders[d.key]?.let { LadderCard(d, it) } }
    val rest = when (filter) {
        "done" -> list.filter { it.done }
        "secret" -> list.filter { it.secret }
        "kiyosaki", "film", "wallstreet" -> list.filter { it.group == "ref:$filter" }
        "ladders" -> emptyList()
        else -> list.filter { !it.group.startsWith("ladder:") }
    }
    // PERF-001: сотня карточек рисуется порциями по кадрам, а не вся сразу
    val rows = rest.chunked(2)
    var shown by remember(filter) { mutableIntStateOf(6) }
    LaunchedEffect(filter, rows.size) { while (shown < rows.size) { kotlinx.coroutines.delay(16); shown += 4 } }
    rows.take(shown).forEach { row ->
        Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            row.forEach { a -> AchievementCard(a, Modifier.weight(1f).fillMaxHeight(), a.id in showcase, showXp, onPin) }
            if (row.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

/** Лестница: нынешняя ступень, пять отметок цветом редкости и путь до следующей */
@Composable
private fun LadderCard(d: Progress.LadderDef, tiers: List<Progress.Achievement>) {
    val done = tiers.count { it.done }
    val cur = tiers.lastOrNull { it.done }
    val next = tiers.firstOrNull { !it.done }
    ZCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val col = cur?.let { rarityColor(it.rarity) } ?: C.Dim
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(col.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                Icon(achievementIcon(d.icon), null, tint = col, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(d.name, color = C.Dim, fontSize = 12.sp)
                Text(cur?.title ?: "Ещё не начато", color = if (cur != null) C.Text else C.Dim, fontWeight = FontWeight.SemiBold)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                tiers.forEach { t ->
                    Box(Modifier.size(10.dp).clip(RoundedCornerShape(5.dp)).background(if (t.done) rarityColor(t.rarity) else C.CardHi))
                }
            }
        }
        if (next != null) {
            Spacer(Modifier.height(8.dp)); Bar(next.ratio)
            Text("Следующая ступень ${done + 1} из 5: «${next.title}» · ${next.progress} · ${next.rarity.title.lowercase()}",
                color = C.Dim, fontSize = 12.sp)
        } else Text("Все пять ступеней пройдены", color = C.Income, fontSize = 12.sp)
    }
}

@Composable
private fun GameSettingsCard(s: Progress.Settings, onChange: (Progress.Settings) -> Unit) {
    var open by remember { mutableStateOf(false) }
    ZCard {
        Row(Modifier.fillMaxWidth().clickable { open = !open }, verticalAlignment = Alignment.CenterVertically) {
            Text("Настройки прогресса", color = C.Text, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Icon(if (open) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null, tint = C.Dim)
        }
        if (open) {
            listOf(
                Triple("Показывать уровень и XP", s.showXp) { v: Boolean -> s.copy(showXp = v) },
                Triple("Задания", s.tasks) { v: Boolean -> s.copy(tasks = v) },
                Triple("Анимация достижений", s.anim) { v: Boolean -> s.copy(anim = v) }
            ).forEach { (t, v, f) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(t, color = C.Text, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Switch(v, { onChange(f(it)) })
                }
            }
            Text("Виброотклик и звук — в «Внешний вид». Уведомлений «Мой прогресс» не присылает. " +
                "Опыт и достижения при выключении не пропадают.", color = C.Dim, fontSize = 11.sp)
        }
    }
}

@Composable
private fun Bar(frac: Float, grow: Boolean = false) =
    FillBar(frac, C.Gold, C.CardHi, 6.dp, Modifier.fillMaxWidth(), roundFill = false, grow = grow)

@Composable
private fun WeekReview(ops: List<OperationEntity>, cats: List<CategoryEntity>, base: String) {
    val now = System.currentTimeMillis()
    val ws = Progress.weekStart(now)
    val cur = remember(ops) { ops.filter { !it.deleted && it.date >= ws } }
    val prev = remember(ops) { ops.filter { !it.deleted && it.date >= ws - 7 * Daily.DAY && it.date < ws } }
    val spent = cur.filter { it.type == OpType.EXPENSE }.sumOf { it.amountBase }
    val prevSpent = prev.filter { it.type == OpType.EXPENSE }.sumOf { it.amountBase }
    val roots = remember(cats) { rootMap(cats) }
    val top = cur.filter { it.type == OpType.EXPENSE }.groupBy { roots[it.categoryId] ?: it.categoryId }
        .mapValues { e -> e.value.sumOf { it.amountBase } }.filter { it.value > 0 }.maxByOrNull { it.value }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(C.CardHi).padding(10.dp)) {
        Text("Эта неделя: расходы ${money(spent, base)}, операций ${cur.size}", color = C.Text, fontSize = 13.sp)
        if (prev.isNotEmpty()) Text("Прошлая неделя: ${money(prevSpent, base)}", color = C.Dim, fontSize = 13.sp)
        top?.let { t -> Text("Больше всего — «${cats.firstOrNull { it.id == t.key }?.name ?: "Без категории"}»: ${money(t.value, base)}", color = C.Dim, fontSize = 13.sp) }
    }
}

@Composable
private fun MonthReview(ops: List<OperationEntity>, cats: List<CategoryEntity>, base: String, done: Boolean, onDone: () -> Unit) {
    val c = Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, 1) }
    c.timeInMillis = startOfDay(c.timeInMillis)
    val to = c.timeInMillis
    c.add(Calendar.MONTH, -1)
    val from = c.timeInMillis
    val list = remember(ops) { ops.filter { !it.deleted && it.date >= from && it.date < to } }
    if (list.isEmpty()) return
    val spent = list.filter { it.type == OpType.EXPENSE }.sumOf { it.amountBase }
    val earned = list.filter { it.type == OpType.INCOME }.sumOf { it.amountBase }
    val roots = remember(cats) { rootMap(cats) }
    val top = list.filter { it.type == OpType.EXPENSE }.groupBy { roots[it.categoryId] ?: it.categoryId }
        .mapValues { e -> e.value.sumOf { it.amountBase } }.filter { it.value > 0 }.entries.sortedByDescending { it.value }.take(3)
    ZCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Обзор месяца: ${Daily.monthTitle(c.get(Calendar.YEAR), c.get(Calendar.MONTH))}", color = C.Text,
                fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text(if (done) "✓ +${Progress.XP_MONTH} XP" else "+${Progress.XP_MONTH} XP", color = if (done) C.Income else C.Gold, fontSize = 13.sp)
        }
        Spacer(Modifier.height(6.dp))
        Text("Расходы: ${money(spent, base)} · доходы: ${money(earned, base)}", color = C.Text, fontSize = 13.sp)
        top.forEach { e -> Text("«${cats.firstOrNull { it.id == e.key }?.name ?: "Без категории"}» — ${money(e.value, base)}", color = C.Dim, fontSize = 13.sp) }
        if (!done) TextButton(onDone) { Text("Обзор посмотрел", color = C.Gold) }
    }
}

/** Сверка остатков: ZENI показывает свой остаток, пользователь сравнивает с банком. Сам ZENI ничего не меняет. */
@Composable
private fun ReconcileDialog(accounts: List<AccountEntity>, balances: Map<String, Double>, onDone: (String) -> Unit, onClose: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var answered by remember { mutableStateOf(mapOf<String, Boolean>()) }
    AlertDialog(onDismissRequest = onClose, containerColor = C.Sheet,
        title = { Text("Сверка остатков", color = C.Text) },
        text = {
            Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
                Text("Сравните остаток в ZENI с приложением банка.", color = C.Dim, fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                accounts.forEach { a ->
                    Column(Modifier.padding(vertical = 6.dp)) {
                        Text(a.name, color = C.Text, fontWeight = FontWeight.Medium)
                        Text("В ZENI: ${money(balances[a.id] ?: 0.0, a.currency)}", color = C.Dim, fontSize = 13.sp)
                        when (answered[a.id]) {
                            true -> Text("✓ Совпадает", color = C.Income, fontSize = 13.sp)
                            false -> Text("Не совпадает. Проверьте последние операции этого счёта; ZENI сам ничего не исправляет.", color = C.Expense, fontSize = 12.sp)
                            null -> Row {
                                TextButton({
                                    val first = Progress.markReconcile(ctx, a.id, true)
                                    answered = answered + (a.id to true)
                                    onDone(if (first) "Остаток «${a.name}» сверен: +${Progress.XP_RECONCILE} XP" else "Остаток «${a.name}» сверен")
                                }) { Text("Совпадает", color = C.Gold) }
                                TextButton({
                                    val first = Progress.markReconcile(ctx, a.id, false)
                                    answered = answered + (a.id to false)
                                    onDone(if (first) "Сверка «${a.name}»: +${Progress.XP_RECONCILE} XP за проверку" else "Сверка «${a.name}» записана")
                                }) { Text("Не совпадает", color = C.Dim) }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClose) { Text("Готово", color = C.Gold) } })
}

// ZENI Wrapped — в WrappedScreen.kt

/** «Проанализировать»: проходит по всем записям из прежнего приложения и показывает опыт и уровень до начисления */
@Composable
private fun HistoryCard(ops: List<OperationEntity>, st: Progress.State, onApply: (Progress.HistoryReport) -> Unit) {
    var report by remember { mutableStateOf<Progress.HistoryReport?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    ZCard {
        Text("История из прежнего приложения", color = C.Text, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        val r = report
        if (r == null) {
            Text("Перенесённых записей: ${st.historyOps}. Анализ посчитает опыт за них по тем же правилам, что и за новые записи. " +
                "Сами записи не меняются.", color = C.Dim, fontSize = 13.sp)
            TextButton({
                busy = true
                scope.launch {
                    report = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { Progress.analyzeHistory(ops, st) }
                    busy = false
                }
            }, enabled = !busy) { Text(if (busy) "Анализирую…" else "Проанализировать", color = C.Gold) }
        } else {
            val df = remember { SimpleDateFormat("d MMM yyyy", Locale("ru")) }
            Text("Операций: ${r.ops}, дней с записями: ${r.days}" +
                (if (r.from != null && r.to != null) ", с ${df.format(Date(r.from))} по ${df.format(Date(r.to))}." else "."),
                color = C.Text, fontSize = 13.sp)
            Text("По правилам: +${Progress.XP_OP} XP × ${r.ops} = ${r.xp} XP.", color = C.Text, fontSize = 13.sp)
            Text("Уровень станет: ${r.after.number} «${r.after.name}» (сейчас ${r.before.number} «${r.before.name}»), всего ${r.xpAfter} XP.",
                color = C.Gold, fontSize = 13.sp)
            if (r.after.to == null) Text("Это высший уровень. Дальше растут достижения и задания недели.", color = C.Dim, fontSize = 12.sp)
            Row {
                TextButton({ onApply(r) }) { Text("Начислить", color = C.Gold) }
                TextButton({ report = null }) { Text("Отмена", color = C.Dim) }
            }
        }
    }
}
