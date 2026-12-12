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
import kotlinx.coroutines.launch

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

// ======================= Мой прогресс (геймификация) =======================

@Composable
fun ProgressScreen(onBack: () -> Unit, onAppearance: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val ops by Store.ops.collectAsState()
    val cats by Store.categories.collectAsState()
    val accounts by Store.accounts.collectAsState()
    val trips by Store.trips.collectAsState()
    val balances by Store.balances.collectAsState()
    val base = MonetaApp.instance.prefs.baseCurrency
    var receipts by remember { mutableStateOf<List<ReceiptEntity>>(emptyList()) }
    var rules by remember { mutableStateOf(0) }
    var products by remember { mutableStateOf(0) }
    var tick by remember { mutableStateOf(0) }          // перечитать журнал после действия
    var toast by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        receipts = MonetaApp.dao.receiptsOnce()
        rules = MonetaApp.dao.merchantRulesOnce().size
        products = try { MonetaApp.instance.db.kn().productCount() } catch (_: Exception) { 0 }
    }
    val now = System.currentTimeMillis()
    val week = Progress.weekKey(now)
    val snapshot = remember(week, cats.isNotEmpty(), ops.isNotEmpty()) {
        if (ops.isEmpty()) emptySet() else Progress.sortSnapshot(ctx, week, Progress.uncategorized(ops, cats))
    }
    val log = remember(tick) { Progress.load(ctx) }
    val st = remember(ops, cats, accounts, trips, receipts, rules, products, log, snapshot) {
        Progress.compute(Progress.Input(ops, receipts, rules, products, accounts, trips, cats, log, now), snapshot)
    }
    LaunchedEffect(st) {
        val got = Progress.claimTasks(ctx, st)
        if (got > 0) { toast = "Задание недели выполнено: +$got XP"; tick++ }
    }
    var reconcile by remember { mutableStateOf(false) }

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
            toast?.let { t -> ZCard { Text(t, color = C.Income, fontWeight = FontWeight.SemiBold) } }
            // уровень
            ZCard {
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
                    }
                }
                Spacer(Modifier.height(10.dp))
                val to = st.level.to
                val frac = if (to == null) 1f else ((st.xp - st.level.from).toFloat() / (to - st.level.from)).coerceIn(0f, 1f)
                Bar(frac)
                Spacer(Modifier.height(6.dp))
                Text(if (to == null) "Высший уровень" else "До следующего уровня — ${to - st.xp} XP", color = C.Dim, fontSize = 12.sp)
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
            if (st.historyOps > 0 && !log.history) HistoryCard(ops, st) { r ->
                Progress.setHistory(ctx, true); toast = "Опыт за историю начислен: +${r.xp} XP"; tick++
            }
            // задания недели
            Text("Задания недели", color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            st.tasks.forEach { t ->
                ZCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(t.title, color = C.Text, fontWeight = FontWeight.SemiBold)
                            Text(t.hint, color = C.Dim, fontSize = 12.sp)
                        }
                        Text(if (t.done) "✓ +${t.xp} XP" else "+${t.xp} XP", color = if (t.done) C.Income else C.Gold, fontSize = 13.sp)
                    }
                    Spacer(Modifier.height(8.dp))
                    Bar(if (t.need == 0) 1f else t.have.toFloat() / t.need)
                    Spacer(Modifier.height(4.dp))
                    Text("${t.have} из ${t.need}", color = C.Dim, fontSize = 12.sp)
                    when (t.id) {
                        "balance" -> if (!t.done) TextButton({ reconcile = true }) { Text("Сверить остатки", color = C.Gold) }
                        "review" -> if (!t.done) TextButton({
                            if (Progress.markWeekReview(ctx)) { toast = "Обзор недели проведён: +${Progress.XP_WEEK} XP"; tick++ }
                        }) { Text("Обзор посмотрел", color = C.Gold) }
                    }
                    if (t.id == "review" && !t.done) WeekReview(ops, cats, base)
                }
            }
            // обзор месяца
            MonthReview(ops, cats, base, done = Progress.monthKey(now) in log.monthReviews) {
                if (Progress.markMonthReview(ctx)) { toast = "Обзор месяца проведён: +${Progress.XP_MONTH} XP"; tick++ }
            }
            // достижения
            Text("Достижения", color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            st.achievements.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { a ->
                        ZCard(Modifier.weight(1f)) {
                            Text(if (a.done) "★" else "☆", color = if (a.done) C.Gold else C.Dim, fontSize = 24.sp)
                            Text(a.title, color = if (a.done) C.Text else C.Dim, fontWeight = FontWeight.SemiBold)
                            Text(a.hint, color = C.Dim, fontSize = 12.sp)
                            if (!a.done && a.progress != null) Text(a.progress, color = C.Dim, fontSize = 11.sp)
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            // как начисляется опыт
            Text("Как начисляется опыт", color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            ZCard {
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
private fun Bar(frac: Float) {
    Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(C.CardHi)) {
        Box(Modifier.fillMaxWidth(frac.coerceIn(0f, 1f)).fillMaxHeight().background(C.Gold))
    }
}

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
    AlertDialog(onDismissRequest = onClose, containerColor = C.Card,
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

// ======================= ZENI Wrapped =======================

@Composable
fun WrappedScreen(onBack: () -> Unit) {
    val ops by Store.ops.collectAsState()
    val cats by Store.categories.collectAsState()
    val trips by Store.trips.collectAsState()
    val base = MonetaApp.instance.prefs.baseCurrency
    var receipts by remember { mutableStateOf<List<ReceiptEntity>>(emptyList()) }
    LaunchedEffect(Unit) { receipts = MonetaApp.dao.receiptsOnce() }
    val years = remember(ops) { Wrapped.years(ops) }
    var year by remember(years) { mutableStateOf(years.firstOrNull() ?: Calendar.getInstance().get(Calendar.YEAR)) }
    val cards = remember(ops, cats, receipts, trips, year) { Wrapped.cards(year, ops, cats, receipts, trips) { money(it, base) } }
    Column(Modifier.fillMaxSize().background(C.Bg)) {
        ZeniTop("ZENI Wrapped", "итоги года", onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (years.size > 1) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                years.take(5).forEach { y ->
                    val on = y == year
                    Text("$y", color = if (on) C.OnAccent else C.Text, fontSize = 13.sp,
                        modifier = Modifier.clip(RoundedCornerShape(50)).background(if (on) C.Gold else C.Card)
                            .clickable { year = y }.padding(horizontal = 14.dp, vertical = 7.dp))
                }
            }
            if (cards.isEmpty()) ZCard { Text("За этот год пока нет записей.", color = C.Dim) }
            cards.forEachIndexed { i, c ->
                ZCard {
                    Text(c.label.uppercase(), color = C.Gold, fontSize = 11.sp, letterSpacing = 0.6.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(c.value, color = C.Text, fontSize = 34.sp, fontWeight = FontWeight.Bold)
                    Text(c.title, color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Text(c.note, color = C.Dim, fontSize = 13.sp)
                    Spacer(Modifier.height(10.dp))
                    Text("ZENI WRAPPED / %02d".format(i + 1), color = C.Dim, fontSize = 10.sp, letterSpacing = 0.6.sp)
                }
            }
            if (cards.isNotEmpty()) Text("Показаны только карточки, для которых хватает ваших данных за год.", color = C.Dim, fontSize = 12.sp)
            Spacer(Modifier.navigationBarsPadding().height(16.dp))
        }
    }
}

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
