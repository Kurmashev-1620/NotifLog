package com.kurmashev.moneta.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Edit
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

/** Сводка периода для главной: считается только при смене данных, периода или фильтра — не при каждой пересборке экрана */
class HomeSummary(
    val present: List<String>, val filter: String?, val periodSum: Double,
    /** Разбивка по подкатегориям: корень → [(подкатегория или null = «без подкатегории», сумма)] */
    val subBreak: Map<String, List<Pair<String?, Double>>>,
    val slices: List<CatSlice>
) {
    companion object {
        fun of(periodOps: List<OperationEntity>, cats: List<CategoryEntity>, type: String, curFilter: String?, base: String): HomeSummary {
            val typeOps = periodOps.filter { it.type == type }
            val present = typeOps.map { it.currency }.distinct().sortedBy { if (it == base) "" else it }
            val filter = curFilter?.takeIf { it in present }
            val shown = if (filter == null) typeOps else typeOps.filter { it.currency == filter }
            val root = rootMap(cats)
            val groups = shown.groupBy { root[it.categoryId] ?: it.categoryId }
            val byCat = groups.mapValues { e -> e.value.sumOf { if (filter == null) it.amountBase else it.amount } }
            val periodSum = byCat.values.sum()
            val subBreak = groups.mapValues { (rid, list) ->
                list.groupBy { if (it.categoryId == rid) null else it.categoryId }
                    .map { (cid, l) -> cid to l.sumOf { if (filter == null) it.amountBase else it.amount } }
                    .sortedWith(compareBy<Pair<String?, Double>> { it.first == null }.thenByDescending { it.second })
            }
            val slices = byCat.mapNotNull { (id, s) ->
                cats.firstOrNull { it.id == id }?.let { CatSlice(it, s, if (periodSum > 0) s / periodSum else 0.0) }
            }.sortedByDescending { it.sum }
            return HomeSummary(present, filter, periodSum, subBreak, slices)
        }
    }
}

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
fun HomeScreen(onAdd: (String) -> Unit, onCategory: (String, PeriodType, Int, String?) -> Unit, onInbox: () -> Unit, onTrip: () -> Unit = {}, onCandles: () -> Unit = {}, onRecurring: () -> Unit = {},
               onSync: () -> Unit = {},
               /** UI-010: «Без подкатегории» — только операции, записанные прямо в категорию */
               onCategoryDirect: (String, PeriodType, Int, String?) -> Unit = onCategory) {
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
    val sum = remember(periodOps, cats, type, curFilter, base) { HomeSummary.of(periodOps, cats, type, curFilter, base) }
    val present = sum.present; val filter = sum.filter; val periodSum = sum.periodSum
    val subBreak = sum.subBreak; val slices = sum.slices
    val shownCur = filter ?: base
    // UI-010: раскрытые категории переживают переход на экран категории и обратно
    var expandedCsv by rememberSaveable { mutableStateOf("") }
    val expanded = expandedCsv.split(',').filter { it.isNotEmpty() }.toSet()
    // Бюджеты показываем для текущего месяца без фильтра валюты
    val allBudgets by Store.budgets.collectAsState()
    val mb = if (expense && ptype == PeriodType.MONTH && offset == 0 && filter == null) allBudgets.filter { it.tripId == null } else emptyList()
    val totalBudget = mb.firstOrNull { it.categoryId == null }
    val catBudget = mb.filter { it.categoryId != null }.associateBy { it.categoryId!! }
    val tripsAll by Store.trips.collectAsState()
    val activeTrip = TripStatus.singleAt(tripsAll, System.currentTimeMillis())?.id ?: ""     // поездка по датам
    val tripOps by remember(activeTrip) { if (activeTrip.isEmpty()) kotlinx.coroutines.flow.flowOf(emptyList<OperationEntity>()) else dao.tripOps(activeTrip) }
        .collectAsState(emptyList())
    val trips by Store.trips.collectAsState()
    val trip = trips.firstOrNull { it.id == activeTrip }

    // суммы обоих типов за период — на карточках-переключателях
    val expSum = remember(periodOps) { periodOps.filter { it.type == OpType.EXPENSE }.sumOf { it.amountBase } }
    val incSum = remember(periodOps) { periodOps.filter { it.type == OpType.INCOME }.sumOf { it.amountBase } }
    val maxShare = slices.maxOfOrNull { it.share } ?: 1.0

    val bgAnchor = rememberBackdropAnchor()
    Box(Modifier.fillMaxSize().background(C.Bg).backdropRoot(bgAnchor)) {
        val list = androidx.compose.foundation.lazy.rememberLazyListState()
        LazyColumn(Modifier.fillMaxSize().backdropList(bgAnchor, list), state = list, contentPadding = PaddingValues(bottom = Z.fabSafe)) {
            // ---- Баланс ----
            item {
              // Картинка в шапке — под содержимым, во всю ширину и высоту шапки (вместе со строкой состояния);
              // по ширине экрана, лишний низ обрезается — он всё равно прозрачный
              Box(Modifier.fillMaxWidth()) {
                HeaderArt.current()?.let { res ->
                    androidx.compose.foundation.Image(rememberArt(res), null,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop, alignment = Alignment.TopCenter,
                        modifier = Modifier.matchParentSize())
                }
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
                    // Баланс: число плавно меняется (ТЗ 3.2, 8.2); нажатие — график капитала
                    Row(Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onCandles), verticalAlignment = Alignment.CenterVertically) {
                        ZeniAmount(total, base, 36.sp, weight = FontWeight.SemiBold, modifier = Modifier.weight(1f, fill = false))
                        Spacer(Modifier.width(10.dp))
                        Icon(Icons.Filled.CandlestickChart, "График капитала", tint = C.Income, modifier = Modifier.size(24.dp))
                    }
                    // FIN-001 + ТЗ 3.2: компактное предупреждение, по нажатию — какие счета не вошли
                    if (missing.isNotEmpty()) {
                        var showMissing by remember { mutableStateOf(false) }
                        Row(Modifier.padding(top = 4.dp).clip(RoundedCornerShape(8.dp)).clickable { showMissing = !showMissing }.padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(6.dp).clip(CircleShape).background(ZC.Warn))
                            Spacer(Modifier.width(6.dp))
                            Text("Без курса, не в итоге: ${missing.size} ${plural(missing.size, "счёт", "счёта", "счетов")}", color = ZC.Warn, fontSize = 12.sp)
                            Icon(if (showMissing) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null, tint = ZC.Warn, modifier = Modifier.size(16.dp))
                        }
                        AnimatedVisibility(showMissing, enter = Motion.expandIn, exit = Motion.collapseOut) {
                            Text(missing.joinToString("\n"), color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(start = 12.dp, top = 2.dp))
                        }
                    }
                    SyncLine(onSync)
                }
              }
            }
            // ---- Расходы / Доходы — карточки-переключатели с суммами периода ----
            item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TypeCard("Расходы", expSum, "−", base, C.Expense, expense, Modifier.weight(1f)) { expense = true }
                    TypeCard("Доходы", incSum, "+", base, C.Income, !expense, Modifier.weight(1f)) { expense = false }
                }
            }
            // ---- Период ----
            item {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    PeriodTabs(ptype) { ptype = it; offset = 0 }
                    if (ptype == PeriodType.PERIOD) PeriodRangeBar { periodVer++ }
                    else PeriodArrows(r.label, offset, onPick = { ms -> offset = offsetFor(ptype, ms) }) { offset = it }
                    if (present.size > 1 || present.any { it != base }) {
                        CurrencyChips(present, filter, base, Modifier.padding(bottom = 6.dp)) { curFilter = it }
                    }
                }
            }
            // ---- Диаграмма и бюджет ----
            item {
                // UI-002: компактная карточка — меньше отступов, подсказка только при первом использовании или по «ⓘ»
                val bar = Appearance.chart != "donut"
                Column(
                    Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(Z.rCard)).background(C.Card)
                        .padding(vertical = if (bar) 12.dp else 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (bar) Column(Modifier.padding(horizontal = 14.dp)) {
                        var hintSeen by remember { mutableStateOf(BarHint.seen) }
                        var hintShown by remember { mutableStateOf(false) }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(if (filter != null) "${if (expense) "Расходы" else "Доходы"} · только ${symbol(filter)}"
                                else if (expense) "Расходы за период" else "Доходы за период",
                                color = C.Dim, fontSize = 12.sp, modifier = Modifier.weight(1f))
                            Icon(Icons.Filled.Info, "Как пользоваться диаграммой", tint = ZC.Inactive,
                                modifier = Modifier.size(32.dp).clip(CircleShape).clickable { hintShown = !hintShown }.padding(8.dp))
                        }
                        ZeniAmount(periodSum, shownCur, 28.sp, weight = FontWeight.SemiBold, roll = false)
                        Spacer(Modifier.height(10.dp))
                        DistributionBar(slices, shownCur, key = "$expense|${r.from}|${r.to}|$filter", hint = !hintSeen || hintShown,
                            onTapped = { if (!hintSeen) { hintSeen = true; BarHint.seen = true }; hintShown = false }) { onCategory(it.category.id, ptype, offset, filter) }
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
            // есть ли хоть одна категория с подкатегориями — тогда место под стрелку есть во всех строках
            val anySubs = slices.any { sl -> subBreak[sl.category.id].orEmpty().any { it.first != null } }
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
                    if (i > 0) HorizontalDivider(Modifier.padding(start = 58.dp), color = ZC.Divider, thickness = 1.dp)
                    CategoryRow(s, shownCur, maxShare, canExpand, open, catBudget[s.category.id]?.amount,
                        onToggle = { expandedCsv = (if (open) expanded - s.category.id else expanded + s.category.id).joinToString(",") },
                        subs = parts.filter { canExpand }.map { (cid, sum) -> SubRow(cid, cid?.let { id -> cats.firstOrNull { it.id == id }?.name } ?: "Без подкатегории", sum) },
                        slot = anySubs,
                        // UI-010: строка подкатегории открывает только её операции (по ID, одноимённые в других категориях не смешиваются)
                        onSub = { sid -> if (sid != null) onCategory(sid, ptype, offset, filter) else onCategoryDirect(s.category.id, ptype, offset, filter) }
                    ) { onCategory(s.category.id, ptype, offset, filter) }
                }
            }
        }
        FabSlot(list, Modifier.align(Alignment.BottomEnd).padding(Z.gutter)) {
            FloatingActionButton(
                onClick = { onAdd(type) },
                containerColor = C.Gold, contentColor = C.OnAccent, shape = RoundedCornerShape(18.dp),
                elevation = FloatingActionButtonDefaults.elevation(4.dp),
                modifier = Modifier.size(Z.fab)
            ) { Icon(Icons.Filled.Add, "Добавить", Modifier.size(28.dp)) }
        }
    }
}

/** Карточка-переключатель «Расходы» / «Доходы» (ТЗ 3.3): обе одинаково яркие, выбранная — с тонкой цветной рамкой */
@Composable
private fun TypeCard(title: String, value: Double, sign: String, cur: String, color: Color, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val border by animateColorAsState(if (selected) color.copy(alpha = 0.8f) else ZC.Divider, Motion.tween(Motion.TAB), label = "tc")
    Column(
        modifier.clip(RoundedCornerShape(Z.rCard)).background(C.Card)
            .border(if (selected) 1.5.dp else 1.dp, border, RoundedCornerShape(Z.rCard))
            .pressable(haptic = true, onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(color))
            Spacer(Modifier.width(6.dp))
            Text(title, color = C.Text, fontSize = 13.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
        }
        Spacer(Modifier.height(4.dp))
        ZeniAmount(value, cur, 18.sp, color = if (Appearance.coloredAmounts) color else C.Text, prefix = sign, roll = false)
    }
}

/** Строка синхронизации с Google (ТЗ 3.2): только подтверждённые факты — когда была последняя успешная, есть ли несохранённое */
@Composable
private fun SyncLine(onClick: () -> Unit) {
    val prefs = MonetaApp.instance.prefs
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { while (true) { kotlinx.coroutines.delay(2_000); tick++ } }
    val on = remember(tick) { prefs.googleOn }
    // Onboarding 2.0: без Google — спокойная постоянная строка вместо окон-предупреждений; нажатие ведёт к подключению
    if (!on) { ZeniStatus("Данные только на телефоне · резервная копия выключена", ZC.Warn, Modifier.padding(top = 6.dp), onClick = onClick); return }
    val last = remember(tick) { com.kurmashev.moneta.google.GoogleSync.shownSyncTime(prefs.lastSync, prefs.lastCheck) }
    val running = remember(tick) { com.kurmashev.moneta.google.GoogleSync.running }
    val ok = remember(tick) { prefs.lastSyncOk }
    val dirty = remember(tick) { prefs.dirty }
    val (text, col) = when {
        running -> "Синхронизация…" to ZC.Warn
        !ok -> "Ошибка синхронизации — подробнее" to C.Expense
        dirty -> "Есть изменения, ждут отправки в Google" to ZC.Warn
        last > 0 -> "Синхронизировано · ${agoShort(last)}" to C.Income
        else -> "Синхронизация ещё не выполнялась" to ZC.Inactive
    }
    ZeniStatus(text, col, Modifier.padding(top = 6.dp), onClick = onClick)
}

private fun agoShort(ms: Long): String {
    val m = (System.currentTimeMillis() - ms) / 60_000
    return when {
        m < 1 -> "только что"
        m < 60 -> "$m мин назад"
        m < 24 * 60 -> "${m / 60} ч назад"
        else -> java.text.SimpleDateFormat("d MMM, HH:mm", java.util.Locale("ru")).format(java.util.Date(ms))
    }
}

fun plural(n: Int, one: String, few: String, many: String): String {
    val m10 = n % 10; val m100 = n % 100
    return if (m10 == 1 && m100 != 11) one else if (m10 in 2..4 && m100 !in 12..14) few else many
}

/** Смещение периода (0 — текущий, −1 — прошлый…), в который попадает дата — для выбора по календарю */
fun offsetFor(type: PeriodType, ms: Long): Int {
    if (type == PeriodType.PERIOD) return 0
    var o = 0
    while (o > -20000) {
        val r = range(type, o)
        if (ms >= r.from) return o
        o--
    }
    return 0
}

@Composable
fun PeriodTabs(selected: PeriodType, onSelect: (PeriodType) -> Unit) {
    // ТЗ 3.4: сегментированный переключатель с плавно переезжающим индикатором
    ZeniSegmented(PeriodType.values().toList(), selected, { it.label }, onSelect = onSelect)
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
fun PeriodArrows(label: String, offset: Int, onPick: ((Long) -> Unit)? = null, onOffset: (Int) -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton({ onOffset(offset - 1) }) { Icon(Icons.Filled.ChevronLeft, "Назад", tint = C.Dim) }
        // нажатие на дату — календарь (ТЗ 3.4)
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            AnimatedContent(label, transitionSpec = {
                (fadeIn(Motion.tween(Motion.TAB)) togetherWith fadeOut(Motion.tween(Motion.TAB / 2)))
            }, label = "period") { l ->
                Text(l, color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center,
                    modifier = Modifier.clip(RoundedCornerShape(10.dp))
                        .then(if (onPick != null) Modifier.clickable {
                            val c = java.util.Calendar.getInstance()
                            android.app.DatePickerDialog(ctx, { _, y, m, d ->
                                onPick(java.util.Calendar.getInstance().apply { clear(); set(y, m, d) }.timeInMillis)
                            }, c.get(java.util.Calendar.YEAR), c.get(java.util.Calendar.MONTH), c.get(java.util.Calendar.DAY_OF_MONTH))
                                .apply { datePicker.maxDate = System.currentTimeMillis() }.show()
                        } else Modifier).padding(horizontal = 10.dp, vertical = 6.dp))
            }
        }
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
fun Chip(text: String, selected: Boolean, onClick: () -> Unit) = ZeniFilterChip(text, selected, onClick)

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
/**
 * Сумма в одну строку с подбором размера (UI-009, ZENI-AUDIT 14.5).
 * Размер вычисляется сразу измерением текста — без «невидимых» кадров и мерцания при анимации чисел.
 * measure — строка, по которой подбирается размер (для анимированных сумм — самая длинная из «было/стало»).
 * Если не помещается даже на минимальном размере — переносится на вторую строку; цифры никогда не обрезаются.
 */
@Composable
fun FitText(text: String, color: Color, maxSize: TextUnit, minSize: TextUnit = 11.sp, weight: FontWeight? = null, modifier: Modifier = Modifier,
            style: androidx.compose.ui.text.TextStyle = Tnum, measure: String = text) {
    val tm = androidx.compose.ui.text.rememberTextMeasurer()
    androidx.compose.foundation.layout.BoxWithConstraints(modifier) {
        val maxW = constraints.maxWidth
        val base = if (weight != null) style.copy(fontWeight = weight) else style
        val (size, fits) = remember(measure, maxSize, minSize, maxW, base) {
            if (maxW == androidx.compose.ui.unit.Constraints.Infinity) return@remember maxSize to true
            fun width(sz: TextUnit) = tm.measure(measure, base.copy(fontSize = sz), maxLines = 1, softWrap = false).size.width
            val w = width(maxSize)
            if (w <= maxW) return@remember maxSize to true
            val k = (maxSize.value * maxW / w * 0.97f).coerceAtLeast(minSize.value).sp
            k to (width(k) <= maxW)
        }
        Text(text, color = color, fontSize = size, fontWeight = weight, style = style, maxLines = if (fits) 1 else 2, softWrap = !fits)
    }
}

@Composable
fun CatIcon(key: String, color: Long, size: Int = 44) {
    // Icon Studio: у иконки свои только символ и цвет; оформление общее — «Внешний вид» (по умолчанию ровно как раньше)
    val look = remember(key) { IconLook.parse(key) }
    if (isCustomIcon(look.glyph)) { CustomIcon(look.glyph, size); return }
    val st = Appearance.iconStyle
    if (Appearance.iconShape.isNotEmpty() || Appearance.iconOutlined || st !in listOf(IconLook.SOFT, IconLook.SOLID)) {
        LookIcon(IconLook(look.glyph, style = st, shape = Appearance.iconShape.ifEmpty { null }, outlined = Appearance.iconOutlined), color, size)
        return
    }
    val col = C.cat(color)
    if (st == IconLook.SOFT) {
        // минимализм: мягкая подложка цвета категории и цветная иконка
        Box(Modifier.size(size.dp).clip(RoundedCornerShape((size * 0.32f).dp)).background(col.copy(alpha = if (C.isLight) 0.16f else 0.18f)),
            contentAlignment = Alignment.Center) {
            Icon(icon(look.glyph), null, tint = col, modifier = Modifier.size((size * 0.52f).dp))
        }
    } else Box(Modifier.size(size.dp).clip(CircleShape).background(col), contentAlignment = Alignment.Center) {
        Icon(icon(look.glyph), null, tint = Color.White, modifier = Modifier.size((size * 0.55f).dp))
    }
}

/** Горизонтальная полоса долей категорий (простая, без взаимодействия) */
@Composable
fun StackedBar(slices: List<CatSlice>, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(7.dp)).background(ZC.Elevated)) {
        slices.filter { it.share > 0.004 }.forEach { s ->
            Box(Modifier.weight(s.share.toFloat()).fillMaxHeight().padding(end = 1.5.dp).background(C.cat(s.category.color)))
        }
    }
}

/**
 * Распределение по категориям (ТЗ 3.7): многоцветная полоса.
 * Сегменты вырастают при смене периода/типа; нажатие на сегмент — название, сумма и доля;
 * повторное нажатие (или «Открыть») — экран категории. В режиме конфиденциальности доли скрыты.
 */
@Composable
fun DistributionBar(slices: List<CatSlice>, cur: String, key: String, hint: Boolean = true, onTapped: () -> Unit = {}, onOpen: (CatSlice) -> Unit) {
    val grow = remember { Animatable(0f) }
    LaunchedEffect(key) { grow.snapTo(0f); grow.animateTo(1f, Motion.tween(Motion.CHART)) }
    var sel by remember(key) { mutableStateOf<String?>(null) }
    val view = androidx.compose.ui.platform.LocalView.current
    val visible = slices.filter { it.share > 0.003 }
    val hidden = Privacy.hide
    val bg = ZC.Elevated
    val colors = visible.map { C.cat(it.category.color) }
    Canvas(
        Modifier.fillMaxWidth().height(16.dp).clip(RoundedCornerShape(8.dp))
            .pointerInput(visible, hidden) {
                detectTapGestures { pos ->
                    if (hidden || visible.isEmpty()) return@detectTapGestures
                    var x = 0f
                    val hit = visible.firstOrNull { s -> x += size.width * s.share.toFloat(); pos.x <= x } ?: visible.last()
                    Haptic.tick(view); onTapped()
                    if (sel == hit.category.id) onOpen(hit) else sel = hit.category.id
                }
            }
    ) {
        drawRect(bg)
        if (hidden) return@Canvas
        var x = 0f
        val total = size.width * grow.value
        visible.forEachIndexed { i, s ->
            val w = size.width * s.share.toFloat() * grow.value
            if (x >= total) return@forEachIndexed
            val dim = sel != null && sel != s.category.id
            drawRect(colors[i].copy(alpha = if (dim) 0.35f else 1f), Offset(x, 0f), Size((w - 2f).coerceAtLeast(1f), size.height))
            x += w
        }
    }
    val s = visible.firstOrNull { it.category.id == sel }
    AnimatedContent(when { slices.isEmpty() -> "empty"; s != null -> s.category.id; else -> "" }, transitionSpec = {
        fadeIn(Motion.tween(Motion.TOAST)) togetherWith fadeOut(Motion.tween(Motion.TOAST / 2))
    }, label = "seg") { st ->
        when {
            st == "empty" -> Text("Нет операций за этот период", color = C.Dim, fontSize = 13.sp,
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp), textAlign = TextAlign.Center)
            s != null && st == s.category.id -> Row(Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(12.dp))
                .background(ZC.Elevated).clickable { onOpen(s) }.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(C.cat(s.category.color)))
                Spacer(Modifier.width(8.dp))
                Text(s.category.name, color = C.Text, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1,
                    overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Text("${money(s.sum, cur)} · ${pct(s.share)}", color = C.Text, fontSize = 14.sp, style = Tnum, maxLines = 1)
                Icon(Icons.Filled.ChevronRight, "Открыть", tint = C.Dim, modifier = Modifier.size(18.dp))
            }
            else -> if (slices.isNotEmpty() && !hidden && hint) Text("Нажмите на цвет — увидите категорию, ещё раз — откроете её", color = ZC.Inactive, fontSize = 12.sp,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp), textAlign = TextAlign.Center)
        }
    }
}

/** Доля в процентах: меньше 1% — «<1%», чтобы не было «0%» у ненулевой категории */
fun pct(share: Double): String = if (Privacy.hide) "•••" else if (share > 0 && share < 0.01) "<1%" else "${Math.round(share * 100)}%"

/** Строка подкатегории в раскрытой категории: id = null — «Без подкатегории» */
private data class SubRow(val id: String?, val name: String, val sum: Double)

@Composable
private fun CategoryRow(
    s: CatSlice, cur: String, maxShare: Double, canExpand: Boolean, open: Boolean, budget: Double?, onToggle: () -> Unit,
    subs: List<SubRow>, slot: Boolean = canExpand, onSub: (String?) -> Unit = {}, onClick: () -> Unit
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
                    Text(money(s.sum, cur), style = Tnum, color = if (budget != null && s.sum > budget) C.Expense
                        else if (Appearance.coloredAmounts) (if (s.category.type == OpType.INCOME) C.Income else C.Expense) else C.Text,
                        fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
                Spacer(Modifier.height(5.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // полоска: доля категории (или заполнение бюджета)
                    // UI-001: полоса = доля от всех расходов периода (рядом подписаны те же %), а не от самой крупной категории
                    val frac = if (Privacy.hide) 0.0 else if (budget != null) (s.sum / budget).coerceIn(0.0, 1.0) else s.share.coerceIn(0.0, 1.0)
                    ZeniProgress(frac.toFloat(), if (budget != null) budgetColor(s.sum / budget) else col, Modifier.weight(1f))
                    Spacer(Modifier.width(10.dp))
                    Text(if (budget != null) "из ${moneyShort(budget, cur)}" else pct(s.share),
                        color = C.Dim, fontSize = 12.sp, style = Tnum)
                    // Стрелка подкатегорий — после процентов, во второй строке: сумма у всех категорий стоит
                    // на одном месте у правого края. Место под стрелку есть в каждой строке списка (slot),
                    // чтобы полосы тоже заканчивались одинаково. Область нажатия 36 dp, высота строки не растёт.
                    if (slot) {
                        Spacer(Modifier.width(4.dp))
                        Box(Modifier.size(width = 20.dp, height = 16.dp), contentAlignment = Alignment.Center) {
                            if (canExpand) {
                                val rot by animateFloatAsState(if (open) 180f else 0f, Motion.tween(Motion.EXPAND), label = "chev")
                                Icon(Icons.Filled.ExpandMore, if (open) "Свернуть подкатегории" else "Подкатегории", tint = C.Dim,
                                    modifier = Modifier.requiredSize(36.dp).clip(CircleShape).clickable(onClick = onToggle).padding(8.dp)
                                        .graphicsLayer { rotationZ = rot })
                            }
                        }
                    }
                }
            }
        }
        AnimatedVisibility(open && subs.isNotEmpty(), enter = Motion.expandIn, exit = Motion.collapseOut) {
        Column(Modifier.fillMaxWidth().padding(start = 58.dp, end = 12.dp, bottom = 6.dp)) {
            subs.forEach { sub ->
                val none = sub.id == null
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { onSub(sub.id) }.padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(if (none) C.Dim else col))
                    Spacer(Modifier.width(10.dp))
                    Text(sub.name, color = if (none) C.Dim else C.Text, fontSize = 14.sp,
                        modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(money(sub.sum, cur), color = C.Text, fontSize = 14.sp, style = Tnum)
                    Icon(Icons.Filled.ChevronRight, "Операции: ${sub.name}", tint = C.Dim.copy(alpha = 0.6f), modifier = Modifier.padding(start = 2.dp).size(16.dp))
                }
            }
        }
        }
    }
}

/** Строка операции: сумма в валюте покупки + «≈» в основной, если валюта другая */
@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
fun OpRow(o: OperationEntity, c: CategoryEntity?, subtitle: String, onRepeat: ((String) -> Unit)? = null, onClick: () -> Unit) {
    // долгое нажатие — «Повторить»: открывает заполненную новую операцию, сама ничего не записывает
    val repeat = onRepeat?.takeIf { QuickInput.canRepeat(o) }
    val hView = androidx.compose.ui.platform.LocalView.current
    val base = MonetaApp.instance.prefs.baseCurrency
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .combinedClickable(onLongClickLabel = if (repeat != null) "Повторить операцию" else null,
                onLongClick = repeat?.let { r -> { Haptic.tick(hView); r(o.id) } }, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // значок источника в углу иконки: уведомление банка, чек, импорт, регулярный платёж, ручной ввод
        Box {
            CatIcon(c?.icon ?: "other", c?.color ?: 0xFF9AA5A0, 34)
            val (src, label) = sourceIcon(o)
            Box(Modifier.align(Alignment.BottomEnd).offset(x = 4.dp, y = 4.dp).size(16.dp).clip(CircleShape).background(C.Bg),
                contentAlignment = Alignment.Center) {
                Icon(src, label, tint = C.Dim, modifier = Modifier.size(11.dp))
            }
        }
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

/** Источник операции — компактный значок (ТЗ этап 2). Регулярный платёж узнаём по метке, которую ставит сам планировщик. */
fun sourceIcon(o: OperationEntity): Pair<androidx.compose.ui.graphics.vector.ImageVector, String> = when {
    o.source == Source.PUSH -> Icons.Filled.Notifications to "Из уведомления банка"
    o.source == Source.RECEIPT || o.receiptId != null -> Icons.Filled.ReceiptLong to "Из чека"
    o.source == Source.IMPORT -> Icons.Filled.FileDownload to "Импорт"
    o.tags.contains("регулярный") -> Icons.Filled.Repeat to "Регулярный платёж"
    else -> Icons.Filled.Edit to "Вручную"
}

/** Подсказка к полосе распределения: показывается, пока владелец ни разу не нажал на полосу (UI-002) */
object BarHint {
    private val p get() = com.kurmashev.moneta.MonetaApp.instance.getSharedPreferences("appearance", 0)
    var seen: Boolean
        get() = p.getBoolean("barHintSeen", false)
        set(v) { p.edit().putBoolean("barHintSeen", v).apply() }
}
