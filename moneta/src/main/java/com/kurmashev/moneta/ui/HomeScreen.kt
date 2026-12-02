package com.kurmashev.moneta.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
            if (v != null) total += v else if (b != 0.0) missing.add(a.currency)
        }
        total to missing.distinct()
    }
}

@Composable
fun HomeScreen(onAdd: (String) -> Unit, onCategory: (String, PeriodType, Int, String?) -> Unit, onInbox: () -> Unit, onTrip: () -> Unit = {}) {
    val dao = MonetaApp.dao
    val base = MonetaApp.instance.prefs.baseCurrency

    var expense by rememberSaveable { mutableStateOf(true) }
    var ptype by rememberSaveable { mutableStateOf(PeriodType.MONTH) }
    var offset by rememberSaveable { mutableIntStateOf(0) }
    var curFilter by rememberSaveable { mutableStateOf<String?>(null) }
    val r = remember(ptype, offset) { range(ptype, offset) }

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

    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 96.dp)) {
            item {
                Column(
                    Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                        .background(C.Header)
                        .statusBarsPadding()
                        .padding(top = 12.dp, bottom = 52.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Итого", color = C.Text.copy(alpha = 0.85f), fontSize = 16.sp)
                    Text(money(total, base), color = C.Text, fontSize = 34.sp, fontWeight = FontWeight.Bold)
                    if (missing.isNotEmpty()) Text("нет курса: ${missing.joinToString()}", color = C.Dim, fontSize = 12.sp)
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        HeaderTab("РАСХОДЫ", expense) { expense = true }
                        HeaderTab("ДОХОДЫ", !expense) { expense = false }
                    }
                }
            }
            item {
                Column(
                    Modifier.padding(horizontal = 14.dp).offset(y = (-36).dp)
                        .clip(RoundedCornerShape(24.dp)).background(C.Card).padding(vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    PeriodTabs(ptype) { ptype = it; offset = 0 }
                    PeriodArrows(r.label, offset) { offset = it }
                    if (present.size > 1 || present.any { it != base }) {
                        CurrencyChips(present, filter, base, Modifier.padding(horizontal = 12.dp)) { curFilter = it }
                    }
                    Spacer(Modifier.height(6.dp))
                    if (Appearance.chart == "bar") Column(Modifier.padding(horizontal = 18.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(money(periodSum, shownCur), color = C.Text, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                        Text(if (slices.isEmpty()) "нет операций" else if (filter != null) "только ${symbol(filter)}" else "за период",
                            color = C.Dim, fontSize = 12.sp)
                        Spacer(Modifier.height(12.dp))
                        StackedBar(slices)
                    } else Donut(slices, Modifier.size(220.dp)) {
                        Text(moneyShort(periodSum, shownCur), color = C.Text, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                        if (slices.isEmpty()) Text("нет операций", color = C.Dim, fontSize = 12.sp)
                        else if (filter != null) Text("только ${symbol(filter)}", color = C.Dim, fontSize = 12.sp)
                    }
                    if (totalBudget != null) {
                        val ratio = periodSum / totalBudget.amount
                        Column(Modifier.padding(horizontal = 18.dp).padding(top = 12.dp)) {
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
            if (trip != null) item {
                Row(
                    Modifier.padding(horizontal = 14.dp).offset(y = (-30).dp).fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp)).background(C.Mint.copy(alpha = 0.15f))
                        .clickable(onClick = onTrip).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(flagOf(trip), fontSize = 22.sp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(trip.name, color = C.Text, fontSize = 15.sp)
                        Text("день ${tripDays(trip)} · потрачено ${money(tripOps.filter { it.type == OpType.EXPENSE }.sumOf { it.amountBase }, base)}",
                            color = C.Dim, fontSize = 13.sp)
                    }
                    Icon(Icons.Filled.ChevronRight, null, tint = C.Mint)
                }
            }
            if (inbox.isNotEmpty()) item {
                Row(
                    Modifier.padding(horizontal = 14.dp).offset(y = (-28).dp).fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp)).background(C.Gold.copy(alpha = 0.15f))
                        .clickable(onClick = onInbox).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(androidx.compose.material.icons.Icons.Filled.NotificationsActive, null, tint = C.Gold)
                    Spacer(Modifier.width(10.dp))
                    Text("Уведомления банков на проверку: ${inbox.size}", color = C.Text, modifier = Modifier.weight(1f))
                    Icon(Icons.Filled.ChevronRight, null, tint = C.Gold)
                }
            }
            items(slices, key = { it.category.id }) { s ->
                val parts = subBreak[s.category.id].orEmpty()
                val canExpand = parts.any { it.first != null }
                val open = s.category.id in expanded
                CategoryRow(s, shownCur, Modifier.offset(y = (-24).dp), canExpand, open, catBudget[s.category.id]?.amount,
                    onToggle = { if (open) expanded.remove(s.category.id) else expanded.add(s.category.id) },
                    subs = if (open) parts.map { (cid, sum) -> (cid?.let { id -> cats.firstOrNull { it.id == id }?.name } ?: "Без подкатегории") to sum } else emptyList()
                ) {
                    onCategory(s.category.id, ptype, offset, filter)
                }
            }
        }
        FloatingActionButton(
            onClick = { onAdd(type) },
            containerColor = C.Gold, contentColor = C.OnAccent, shape = CircleShape,
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp).size(64.dp)
        ) { Icon(Icons.Filled.Add, "Добавить", Modifier.size(32.dp)) }
    }
}

@Composable
fun PeriodTabs(selected: PeriodType, onSelect: (PeriodType) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        PeriodType.values().forEach { p ->
            val sel = p == selected
            Column(horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clickable { onSelect(p) }.padding(6.dp)) {
                Text(p.label, color = if (sel) C.Mint else C.Dim, fontSize = 15.sp,
                    fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal)
                Spacer(Modifier.height(4.dp))
                Box(Modifier.width(40.dp).height(3.dp).clip(CircleShape)
                    .background(if (sel) C.Mint else Color.Transparent))
            }
        }
    }
}

@Composable
fun PeriodArrows(label: String, offset: Int, onOffset: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton({ onOffset(offset - 1) }) { Icon(Icons.Filled.ChevronLeft, "Назад", tint = C.Dim) }
        Text(label, color = C.Text, fontSize = 16.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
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
        Column(horizontalAlignment = Alignment.CenterHorizontally, content = center)
    }
}

@Composable
fun CatIcon(key: String, color: Long, size: Int = 44) {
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
    s: CatSlice, cur: String, modifier: Modifier, canExpand: Boolean, open: Boolean, budget: Double?, onToggle: () -> Unit,
    subs: List<Pair<String, Double>>, onClick: () -> Unit
) {
    Column(modifier.padding(horizontal = 14.dp, vertical = 4.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(C.Card)) {
        Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            CatIcon(s.category.icon, s.category.color)
            Spacer(Modifier.width(12.dp))
            Text(s.category.name, color = C.Text, fontSize = 17.sp, modifier = Modifier.weight(1f),
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${Math.round(s.share * 100)}%", color = C.Dim, fontSize = 15.sp)
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(money(s.sum, cur), color = if (budget != null && s.sum > budget) C.Expense else C.Text, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                if (budget != null) Text("из ${moneyShort(budget, cur)}", color = C.Dim, fontSize = 12.sp)
            }
            if (canExpand) {
                Spacer(Modifier.width(6.dp))
                Box(Modifier.size(30.dp).clip(CircleShape).background(C.Header).clickable(onClick = onToggle), contentAlignment = Alignment.Center) {
                    Icon(if (open) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, "Подкатегории", tint = C.Mint, modifier = Modifier.size(20.dp))
                }
            } else Spacer(Modifier.width(36.dp))
        }
        if (budget != null) BudgetBar(s.sum / budget, Modifier.padding(start = 68.dp, end = 14.dp, bottom = 10.dp), height = 4)
        if (subs.isNotEmpty()) Column(Modifier.fillMaxWidth().background(C.CardHi).padding(vertical = 4.dp)) {
            subs.forEach { (name, sum) ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (name == "Без подкатегории") "∅" else "#", color = C.Dim, fontSize = 16.sp, modifier = Modifier.width(26.dp))
                    Text(name, color = C.Text, fontSize = 15.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(money(sum, cur), color = C.Text, fontSize = 14.sp)
                    Spacer(Modifier.width(36.dp))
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
        Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(16.dp))
            .background(C.Card).clickable(onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CatIcon(c?.icon ?: "other", c?.color ?: 0xFF9AA5A0, 40)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(c?.name ?: "Без категории", color = C.Text, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle.isNotBlank())
                Text(subtitle, color = C.Dim, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Column(horizontalAlignment = Alignment.End) {
            val inc = o.type == OpType.INCOME
            Text(
                (if (inc) "+" else "−") + money(o.amount, o.currency),
                color = if (inc) C.Income else C.Text, fontSize = 16.sp, fontWeight = FontWeight.Medium
            )
            if (o.currency != base) Text("≈ ${money(o.amountBase, base)}", color = C.Dim, fontSize = 12.sp)
        }
    }
}
