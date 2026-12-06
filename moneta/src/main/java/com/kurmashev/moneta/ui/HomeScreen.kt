package com.kurmashev.moneta.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.border
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.CandlestickChart
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kurmashev.moneta.MonetaApp
import com.kurmashev.moneta.data.*

data class CatSlice(val category: CategoryEntity, val sum: Double, val share: Double)

/** «Итого» по видимым счетам в основной валюте (по последним курсам) */
@Composable
fun rememberTotal(): Pair<Double, List<String>> {
    val dao = MonetaApp.dao
    val base = MonetaApp.instance.prefs.baseCurrency
    val accounts by Store.accounts.collectAsState()
    val rates by Store.rates.collectAsState()
    val bal by Store.balances.collectAsState()
    return remember(accounts, rates, bal, base) {
        var total = 0.0
        val missing = ArrayList<String>()
        accounts.filter { !it.hidden }.forEach { a ->
            val b = bal[a.id] ?: 0.0
            val v = Rates.convertLatest(rates, b, a.currency, base)
            // FIN-001: счёт без курса не считается нулём молча — называем, что именно не вошло в итог
            if (v != null) total += v else if (b != 0.0) missing.add("${a.name} ${moneyRaw(b, a.currency)}")
        }
        total to missing.distinct()
    }
}

@Composable
fun HomeScreen(onAdd: (String) -> Unit, onCategory: (String, PeriodType, Int, String?) -> Unit, onInbox: () -> Unit, onTrip: () -> Unit = {}, onCandles: () -> Unit = {}, onRecurring: () -> Unit = {}) {
    val dao = MonetaApp.dao
    val base = MonetaApp.instance.prefs.baseCurrency

    var expense by rememberSaveable { mutableStateOf(true) }
    var ptype by rememberSaveable { mutableStateOf(PeriodType.MONTH) }
    var offset by rememberSaveable { mutableIntStateOf(0) }
    var curFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var periodVer by remember { mutableIntStateOf(0) }   // меняется, когда выбрали свои даты
    val r = remember(ptype, offset, periodVer) { range(ptype, offset) }

    val allOpsInMem by Store.ops.collectAsState()
    val periodOps = remember(allOpsInMem, r) { allOpsInMem.filter { it.date >= r.from && it.date < r.to } }
    val cats by Store.categories.collectAsState()
    val (total, missing) = rememberTotal()
    val inbox by remember { dao.pushInbox() }.collectAsState(emptyList())

    val type = if (expense) OpType.EXPENSE else OpType.INCOME
    val typeOps = periodOps.filter { it.type == type }
    val present = typeOps.map { it.currency }.distinct().sortedBy { if (it == base) "" else it }
    val filter = curFilter?.takeIf { it in present }
    val shown = if (filter == null) typeOps else typeOps.filter { it.currency == filter }
    val shownCur = filter ?: base
    val root = rootMap(cats)
    val byCat = shown.groupBy { root[it.categoryId] ?: it.categoryId }
        .mapValues { e -> e.value.sumOf { if (filter == null) it.amountBase else it.amount } }
    val periodSum = byCat.values.sum()
    // Разбивка по подкатегориям: корень → [(подкатегория или null = «без подкатегории», сумма)]
    val subBreak = shown.groupBy { root[it.categoryId] ?: it.categoryId }.mapValues { (rid, list) ->
        list.groupBy { if (it.categoryId == rid) null else it.categoryId }
            .map { (cid, l) -> cid to l.sumOf { if (filter == null) it.amountBase else it.amount } }
            .sortedWith(compareBy<Pair<String?, Double>> { it.first == null }.thenByDescending { it.second })
    }
    val expanded = remember { mutableStateListOf<String>() }
    // Бюджеты показываем для текущего месяца без фильтра валюты
    val allBudgets by Store.budgets.collectAsState()
    val mb = if (expense && ptype == PeriodType.MONTH && offset == 0 && filter == null) allBudgets.filter { it.tripId == null } else emptyList()
    val totalBudget = mb.firstOrNull { it.categoryId == null }
    val catBudget = mb.filter { it.categoryId != null }.associateBy { it.categoryId!! }
    val activeTrip = MonetaApp.instance.prefs.activeTripId
    val tripOps by remember(activeTrip) { if (activeTrip.isEmpty()) kotlinx.coroutines.flow.flowOf(emptyList<OperationEntity>()) else dao.tripOps(activeTrip) }
        .collectAsState(emptyList())
    val trips by Store.trips.collectAsState()
    val trip = trips.firstOrNull { it.id == activeTrip && it.end == null }
    val slices = byCat.mapNotNull { (id, s) ->
        cats.firstOrNull { it.id == id }?.let { CatSlice(it, s, if (periodSum > 0) s / periodSum else 0.0) }
    }.sortedByDescending { it.sum }

    // суммы обоих типов за период — на карточках-переключателях
    val expSum = periodOps.filter { it.type == OpType.EXPENSE }.sumOf { it.amountBase }
    val incSum = periodOps.filter { it.type == OpType.INCOME }.sumOf { it.amountBase }
    val maxShare = slices.maxOfOrNull { it.share } ?: 1.0

    Box(Modifier.fillMaxSize().background(C.Bg)) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 110.dp)) {
            // ---- Баланс ----
            item {
                Column(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 20.dp, end = 12.dp, top = 14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Баланс", color = C.Dim, fontSize = 14.sp)
                        // 👁 скрыть / показать суммы
                        Icon(if (Appearance.hideAmounts) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            if (Appearance.hideAmounts) "Показать суммы" else "Скрыть суммы", tint = C.Dim,
                            modifier = Modifier.padding(start = 6.dp).size(30.dp).clip(CircleShape).clickable {
                                Appearance.hideAmounts = !Appearance.hideAmounts; Privacy.hide = Appearance.hideAmounts; Appearance.save()
                            }.padding(5.dp))
                        Spacer(Modifier.weight(1f))
                        if (inbox.isNotEmpty()) Box(
                            Modifier.clip(RoundedCornerShape(50)).background(C.Gold.copy(alpha = 0.16f)).clickable(onClick = onInbox)
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.NotificationsActive, null, tint = C.Gold, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("${inbox.size}", color = C.Gold, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    Row(Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onCandles), verticalAlignment = Alignment.CenterVertically) {
                        Text(money(total, base), color = C.Text, fontSize = 34.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        Spacer(Modifier.width(10.dp))
                        Icon(Icons.Filled.CandlestickChart, "График капитала", tint = C.Income, modifier = Modifier.size(26.dp))
                    }
                    if (missing.isNotEmpty()) Text("Не вошло в итог — нет курса: ${missing.joinToString()}", color = C.Gold, fontSize = 12.sp)
                }
            }
            // ---- Расходы / Доходы — карточки-переключатели с суммами периода ----
            item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TypeCard("Расходы", "−" + money(expSum, base), C.Expense, expense, Modifier.weight(1f)) { expense = true }
                    TypeCard("Доходы", "+" + money(incSum, base), C.Income, !expense, Modifier.weight(1f)) { expense = false }
                }
            }
            // ---- Период ----
            item {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    PeriodTabs(ptype) { ptype = it; offset = 0 }
                    if (ptype == PeriodType.PERIOD) PeriodRangeBar { periodVer++ }
                    else PeriodArrows(r.label, offset) { offset = it }
                    if (present.size > 1 || present.any { it != base }) {
                        CurrencyChips(present, filter, base, Modifier.padding(bottom = 6.dp)) { curFilter = it }
                    }
                }
            }
            // ---- Диаграмма и бюджет ----
            item {
                Column(
                    Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(C.Card)
                        .padding(vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (Appearance.chart == "bar") Column(Modifier.padding(horizontal = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(money(periodSum, shownCur), color = C.Text, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                        Text(if (slices.isEmpty()) "нет операций" else if (filter != null) "только ${symbol(filter)}" else if (expense) "расходы за период" else "доходы за период",
                            color = C.Dim, fontSize = 12.sp)
                        Spacer(Modifier.height(14.dp))
                        StackedBar(slices)
                    } else Donut(slices, Modifier.size(210.dp)) {
                        Text(if (expense) "расходы" else "доходы", color = C.Dim, fontSize = 12.sp)
                        FitText(money(periodSum, shownCur), C.Text, 24.sp, weight = FontWeight.Bold)
                        if (slices.isEmpty()) Text("нет операций", color = C.Dim, fontSize = 12.sp)
                        else if (filter != null) Text("только ${symbol(filter)}", color = C.Dim, fontSize = 12.sp)
                    }
                    if (totalBudget != null) {
                        val ratio = periodSum / totalBudget.amount
                        Column(Modifier.padding(horizontal = 18.dp).padding(top = 14.dp)) {
                            BudgetBar(ratio)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                (if (ratio <= 1) "бюджет ${moneyShort(totalBudget.amount, base)} · осталось ${money(totalBudget.amount - periodSum, base)}"
                                else "бюджет ${moneyShort(totalBudget.amount, base)} превышен на ${money(periodSum - totalBudget.amount, base)}"),
                                color = if (ratio > 1) C.Expense else C.Dim, fontSize = 12.sp
                            )
                        }
                    }
                }
            }
            // ---- Регулярные платежи, срок которых наступил ----
            item { DueRecurringBanner(onRecurring) }
            // ---- Поездка ----
            if (trip != null) item {
                Row(
                    Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp).fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp)).background(C.Card).clickable(onClick = onTrip).padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(flagOf(trip), fontSize = 22.sp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(trip.name, color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text("день ${tripDays(trip)} · потрачено ${money(tripOps.filter { it.type == OpType.EXPENSE }.sumOf { it.amountBase }, base)}",
                            color = C.Dim, fontSize = 13.sp)
                    }
                    Icon(Icons.Filled.ChevronRight, null, tint = C.Dim)
                }
            }
            // ---- Категории: одна карточка, строки через тонкий разделитель ----
            if (slices.isNotEmpty()) item {
                Text("Категории", color = C.Dim, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(start = 22.dp, top = 20.dp, bottom = 8.dp))
            }
            itemsIndexed(slices, key = { _, s -> s.category.id }) { i, s ->
                val parts = subBreak[s.category.id].orEmpty()
                val canExpand = parts.any { it.first != null }
                val open = s.category.id in expanded
                val shape = when {
                    slices.size == 1 -> RoundedCornerShape(20.dp)
                    i == 0 -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                    i == slices.lastIndex -> RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)
                    else -> RoundedCornerShape(0.dp)
                }
                Column(Modifier.padding(horizontal = 16.dp).clip(shape).background(C.Card)) {
                    if (i > 0) HorizontalDivider(Modifier.padding(start = 58.dp), color = C.CardHi, thickness = 1.dp)
                    CategoryRow(s, shownCur, maxShare, canExpand, open, catBudget[s.category.id]?.amount,
                        onToggle = { if (open) expanded.remove(s.category.id) else expanded.add(s.category.id) },
                        subs = if (open) parts.map { (cid, sum) -> (cid?.let { id -> cats.firstOrNull { it.id == id }?.name } ?: "Без подкатегории") to sum } else emptyList()
                    ) { onCategory(s.category.id, ptype, offset, filter) }
                }
            }
        }
        FloatingActionButton(
            onClick = { onAdd(type) },
            containerColor = C.Gold, contentColor = C.OnAccent, shape = RoundedCornerShape(22.dp),
            elevation = FloatingActionButtonDefaults.elevation(4.dp),
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp).size(62.dp)
        ) { Icon(Icons.Filled.Add, "Добавить", Modifier.size(30.dp)) }
    }
}

/** Карточка-переключатель «Расходы» / «Доходы» с суммой за период */
@Composable
private fun TypeCard(title: String, value: String, color: Color, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(18.dp)).background(if (selected) C.Card else Color.Transparent)
            .border(1.dp, if (selected) color.copy(alpha = 0.55f) else C.CardHi, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(color))
            Spacer(Modifier.width(6.dp))
            Text(title, color = if (selected) C.Text else C.Dim, fontSize = 13.sp)
        }
        Spacer(Modifier.height(4.dp))
        FitText(value, if (Appearance.coloredAmounts) color.copy(alpha = if (selected) 1f else 0.6f) else if (selected) C.Text else C.Dim,
            18.sp, weight = FontWeight.SemiBold)
    }
}

@Composable
fun PeriodTabs(selected: PeriodType, onSelect: (PeriodType) -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Card).padding(3.dp)) {
        PeriodType.values().forEach { p ->
            val sel = p == selected
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(11.dp)).background(if (sel) C.CardHi else Color.Transparent)
                    .clickable { onSelect(p) }.padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(p.label, color = if (sel) C.Text else C.Dim, fontSize = 13.sp,
                    fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
            }
        }
    }
}

/** Вкладка «Период»: даты «с — по» и переключатель «За всё время» */
@Composable
fun PeriodRangeBar(onChange: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var all by remember { mutableStateOf(CustomPeriod.allTime) }
    var from by remember { mutableLongStateOf(CustomPeriod.from) }
    var to by remember { mutableLongStateOf(CustomPeriod.to) }
    val f = java.text.SimpleDateFormat("d MMM yyyy", java.util.Locale("ru"))
    fun pick(init: Long, set: (Long) -> Unit) {
        val c = java.util.Calendar.getInstance().apply { timeInMillis = init }
        android.app.DatePickerDialog(ctx, { _, y, m, d ->
            set(java.util.Calendar.getInstance().apply { clear(); set(y, m, d) }.timeInMillis)
        }, c.get(java.util.Calendar.YEAR), c.get(java.util.Calendar.MONTH), c.get(java.util.Calendar.DAY_OF_MONTH)).show()
    }
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DateBox("с", f.format(java.util.Date(from)), !all, Modifier.weight(1f)) {
                pick(from) { from = it; CustomPeriod.from = it; all = false; CustomPeriod.allTime = false; onChange() }
            }
            DateBox("по", f.format(java.util.Date(to)), !all, Modifier.weight(1f)) {
                pick(to) { to = it; CustomPeriod.to = it; all = false; CustomPeriod.allTime = false; onChange() }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(12.dp))
            .clickable { all = !all; CustomPeriod.allTime = all; onChange() }.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text("За всё время", color = C.Text, fontSize = 15.sp, modifier = Modifier.weight(1f))
            Text(if (all) "все операции в приложении" else "", color = C.Dim, fontSize = 12.sp)
            Spacer(Modifier.width(8.dp))
            Switch(all, { all = it; CustomPeriod.allTime = it; onChange() },
                colors = SwitchDefaults.colors(checkedThumbColor = C.OnAccent, checkedTrackColor = C.Gold))
        }
    }
}

@Composable
private fun DateBox(label: String, value: String, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.clip(RoundedCornerShape(14.dp)).background(C.Card).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 8.dp)) {
        Text(label, color = C.Dim, fontSize = 11.sp)
        Text(value, color = if (active) C.Text else C.Dim, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun PeriodArrows(label: String, offset: Int, onOffset: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton({ onOffset(offset - 1) }) { Icon(Icons.Filled.ChevronLeft, "Назад", tint = C.Dim) }
        Text(label, color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
        IconButton({ if (offset < 0) onOffset(offset + 1) }, enabled = offset < 0) {
            Icon(Icons.Filled.ChevronRight, "Вперёд", tint = if (offset < 0) C.Dim else Color.Transparent)
        }
    }
}

/** Фильтр по валютам: «Все в ₸» или только одна валюта */
@Composable
fun CurrencyChips(present: List<String>, selected: String?, base: String, modifier: Modifier = Modifier, onSelect: (String?) -> Unit) {
    Row(modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Chip("Все в ${symbol(base)}", selected == null) { onSelect(null) }
        present.forEach { c -> Chip("${symbol(c)} $c", selected == c) { onSelect(c) } }
    }
}

@Composable
fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        text, color = if (selected) C.OnAccent else C.Text, fontSize = 13.sp,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(if (selected) C.Gold else C.CardHi)
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 6.dp)
    )
}

@Composable
private fun HeaderTab(text: String, selected: Boolean, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable(onClick = onClick).padding(8.dp)) {
        Text(text, color = if (selected) C.Text else C.Text.copy(alpha = 0.55f), fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Box(Modifier.width(110.dp).height(3.dp).clip(CircleShape).background(if (selected) C.Text else Color.Transparent))
    }
}

@Composable
fun Donut(slices: List<CatSlice>, modifier: Modifier, center: @Composable ColumnScope.() -> Unit) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = size.minDimension * 0.15f
            val d = size.minDimension - stroke
            val topLeft = Offset((size.width - d) / 2, (size.height - d) / 2)
            if (slices.isEmpty()) {
                drawArc(C.CardHi, 0f, 360f, false, topLeft, Size(d, d), style = Stroke(stroke))
            } else {
                val gap = if (slices.size > 1) 1.5f else 0f
                var start = -90f
                slices.forEach { s ->
                    val sweep = (360f * s.share).toFloat()
                    if (sweep > gap) drawArc(C.cat(s.category.color), start + gap / 2, sweep - gap, false,
                        topLeft, Size(d, d), style = Stroke(stroke, cap = StrokeCap.Butt))
                    start += sweep
                }
            }
        }
        // по ширине отверстия кольца — длинная сумма уменьшится, а не обрежется
        Column(Modifier.fillMaxWidth(0.66f), horizontalAlignment = Alignment.CenterHorizontally, content = center)
    }
}

/** Текст в одну строку, который уменьшает шрифт, пока не поместится (точные суммы вместо «1,21 млн») */
@Composable
fun FitText(text: String, color: Color, maxSize: TextUnit, minSize: TextUnit = 11.sp, weight: FontWeight? = null, modifier: Modifier = Modifier) {
    var size by remember(text, maxSize) { mutableStateOf(maxSize) }
    var ready by remember(text, maxSize) { mutableStateOf(false) }
    Text(text, color = color, fontSize = size, fontWeight = weight, maxLines = 1, softWrap = false,
        modifier = modifier.drawWithContent { if (ready) drawContent() },
        onTextLayout = { r -> if (r.didOverflowWidth && size.value > minSize.value) size = (size.value * 0.9f).sp else ready = true })
}

@Composable
fun CatIcon(key: String, color: Long, size: Int = 44) {
    if (isCustomIcon(key)) { CustomIcon(key, size); return }
    val col = C.cat(color)
    if (Appearance.softIcons) {
        // минимализм: мягкая подложка цвета категории и цветная иконка
        Box(Modifier.size(size.dp).clip(RoundedCornerShape((size * 0.32f).dp)).background(col.copy(alpha = if (C.isLight) 0.16f else 0.18f)),
            contentAlignment = Alignment.Center) {
            Icon(icon(key), null, tint = col, modifier = Modifier.size((size * 0.52f).dp))
        }
    } else Box(Modifier.size(size.dp).clip(CircleShape).background(col), contentAlignment = Alignment.Center) {
        Icon(icon(key), null, tint = Color.White, modifier = Modifier.size((size * 0.55f).dp))
    }
}

/** Горизонтальная полоса долей категорий — альтернатива кольцу */
@Composable
fun StackedBar(slices: List<CatSlice>, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(7.dp)).background(C.CardHi)) {
        slices.filter { it.share > 0.004 }.forEach { s ->
            Box(Modifier.weight(s.share.toFloat()).fillMaxHeight().padding(end = 1.5.dp).background(C.cat(s.category.color)))
        }
    }
}

@Composable
private fun CategoryRow(
    s: CatSlice, cur: String, maxShare: Double, canExpand: Boolean, open: Boolean, budget: Double?, onToggle: () -> Unit,
    subs: List<Pair<String, Double>>, onClick: () -> Unit
) {
    val col = C.cat(s.category.color)
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically) {
            CatIcon(s.category.icon, s.category.color, 34)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(s.category.name, color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(money(s.sum, cur), color = if (budget != null && s.sum > budget) C.Expense
                        else if (Appearance.coloredAmounts) (if (s.category.type == OpType.INCOME) C.Income else C.Expense) else C.Text,
                        fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
                Spacer(Modifier.height(5.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // полоска: доля категории (или заполнение бюджета)
                    // UI-001: полоса = доля от всех расходов периода (рядом подписаны те же %), а не от самой крупной категории
                    val frac = if (budget != null) (s.sum / budget).coerceIn(0.0, 1.0) else s.share.coerceIn(0.0, 1.0)
                    Box(Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(C.CardHi)) {
                        Box(Modifier.fillMaxWidth(frac.toFloat().coerceAtLeast(0.02f)).fillMaxHeight().clip(RoundedCornerShape(2.dp))
                            .background(if (budget != null) budgetColor(s.sum / budget) else col))
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(if (budget != null) "из ${moneyShort(budget, cur)}" else "${Math.round(s.share * 100)}%",
                        color = C.Dim, fontSize = 12.sp)
                }
            }
            if (canExpand) {
                Spacer(Modifier.width(6.dp))
                Icon(if (open) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, "Подкатегории", tint = C.Dim,
                    modifier = Modifier.size(28.dp).clip(CircleShape).clickable(onClick = onToggle).padding(2.dp))
            }
        }
        if (subs.isNotEmpty()) Column(Modifier.fillMaxWidth().padding(start = 58.dp, end = 12.dp, bottom = 6.dp)) {
            subs.forEach { (name, sum) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(if (name == "Без подкатегории") C.Dim else col))
                    Spacer(Modifier.width(10.dp))
                    Text(name, color = if (name == "Без подкатегории") C.Dim else C.Text, fontSize = 14.sp,
                        modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(money(sum, cur), color = C.Text, fontSize = 14.sp)
                    Spacer(Modifier.width(if (canExpand) 34.dp else 0.dp))
                }
            }
        }
    }
}

/** Строка операции: сумма в валюте покупки + «≈» в основной, если валюта другая */
@Composable
fun OpRow(o: OperationEntity, c: CategoryEntity?, subtitle: String, onClick: () -> Unit) {
    val base = MonetaApp.instance.prefs.baseCurrency
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CatIcon(c?.icon ?: "other", c?.color ?: 0xFF9AA5A0, 34)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(c?.name ?: "Без категории", color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle.isNotBlank())
                Text(subtitle, color = C.Dim, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Column(horizontalAlignment = Alignment.End) {
            // возврат — отрицательный расход: показываем «+… ↩»
            val inc = o.type == OpType.INCOME || o.amount < 0
            Text(
                (if (inc) "+" else "−") + money(kotlin.math.abs(o.amount), o.currency) + if (o.type == OpType.EXPENSE && o.amount < 0) " ↩" else "",
                color = if (inc) C.Income else if (Appearance.coloredAmounts) C.Expense else C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold
            )
            if (o.currency != base) Text("≈ ${money(o.amountBase, base)}", color = C.Dim, fontSize = 12.sp)
        }
    }
}
