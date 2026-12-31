package com.kurmashev.moneta.ui

import android.app.DatePickerDialog
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kurmashev.moneta.MonetaApp
import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.receipt.ReceiptSaver
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val DM = SimpleDateFormat("d MMM", Locale("ru"))

fun flagOf(t: TripEntity) = COUNTRIES.firstOrNull { it.name == t.country }?.flag ?: "✈"
fun tripDays(t: TripEntity) = TripStatus.days(t)

/** ISO-код страны по флагу-эмодзи («🇹🇭» → «TH»); для своей страны без флага — null */
internal fun isoOfFlag(flag: String): String? {
    val cps = flag.codePoints().toArray().filter { it in 0x1F1E6..0x1F1FF }
    return if (cps.size == 2) cps.joinToString("") { (it - 0x1F1E6 + 'A'.code).toChar().toString() } else null
}

/** Часовые пояса страны поездки (TRAVEL-002) */
internal fun zonesOf(t: TripEntity): List<String> {
    val iso = COUNTRIES.firstOrNull { it.name == t.country }?.flag?.let { isoOfFlag(it) } ?: return emptyList()
    return try { android.icu.util.TimeZone.getAvailableIDs(iso).toList() } catch (_: Exception) { emptyList() }
}

/** «Asia/Bangkok (UTC+7)» */
internal fun tzLabel(id: String?): String {
    val tz = id?.let { java.util.TimeZone.getTimeZone(it) } ?: java.util.TimeZone.getDefault()
    val m = tz.getOffset(System.currentTimeMillis()) / 60_000
    val off = "UTC" + (if (m >= 0) "+" else "−") + (kotlin.math.abs(m) / 60) + (if (m % 60 != 0) ":%02d".format(kotlin.math.abs(m) % 60) else "")
    return if (id == null) "как на телефоне ($off)" else "${id.substringAfterLast('/').replace('_', ' ')} ($off)"
}

/*
 * Travel Engine 2.0. Путешествие — одна финансовая сущность с одним ID: создаётся заранее, этап («Подготовка»,
 * «В путешествии», «Завершено») определяется по датам при открытии экрана. Полная стоимость — все привязанные
 * расходы до, во время и после поездки. Привязка новых операций — по режиму поездки (TripRules).
 */
@Composable
fun TripScreen(onBack: () -> Unit, onEdit: (String) -> Unit, onRepeat: ((String) -> Unit)? = null) {
    val prefs = MonetaApp.instance.prefs
    val trips by Store.trips.collectAsState()
    val ops by Store.ops.collectAsState()
    val cats by Store.categories.collectAsState()
    // запоминается при переходе в операцию: «Назад» оттуда возвращает в поездку, а не в список
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    var creating by remember { mutableStateOf(false) }
    val now = System.currentTimeMillis()
    val live = trips.filter { !it.deleted }
    val root = remember(cats) { rootMap(cats) }

    live.firstOrNull { it.id == openId }?.let { t ->
        // системная «Назад» — как стрелка в шапке: сначала к списку поездок, а не из раздела
        BackHandler { openId = null }
        TripDetail(t, onBack = { openId = null }, onEdit = onEdit, onRepeat = onRepeat)
        return
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)).background(C.Header)
            .statusBarsPadding().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onBack) { Icon(Icons.Filled.ArrowBack, "Назад", tint = C.Text) }
            Text("Путешествия", color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        }
        LazyColumn(contentPadding = listPadding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(C.Card).padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("✈", fontSize = 40.sp)
                    Text("Одно путешествие — одна полная стоимость", color = C.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(6.dp))
                    Text("Создайте поездку заранее: билеты и отели можно привязать сразу, а в её даты ZENI сам предложит новые траты.",
                        color = C.Dim, fontSize = 14.sp, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(12.dp))
                    ZeniButton("Новое путешествие", Modifier.fillMaxWidth()) { creating = true }
                }
            }
            val overlap = TripStatus.activeAt(live, now)
            if (overlap.size > 1) item {
                Text("Сейчас идут сразу ${overlap.size} поездки — новые траты не привязываются сами, выберите поездку в операции.",
                    color = ZC.Warn, fontSize = 13.sp)
            }
            TripStatus.State.values().forEach { st ->
                val list = TripStatus.ordered(live, now = now).filter { it.second == st }.map { it.first }
                if (list.isNotEmpty()) item(key = "h" + st.name) {
                    Text(when (st) { TripStatus.State.ACTIVE -> "Идут сейчас"; TripStatus.State.PLANNED -> "Подготовка"; TripStatus.State.FINISHED -> "Завершённые" },
                        color = C.Dim, fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp))
                }
                items(list, key = { it.id }) { t ->
                    val s = TripStats.of(t, ops, { root[it] ?: it }, now)
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Card).clickable { openId = t.id }.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Text(flagOf(t), fontSize = 28.sp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(t.name, color = C.Text, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${tripDates(t)} · ${s.days} дн.", color = C.Dim, fontSize = 12.sp)
                            Text(st.label, color = tripStateColor(st), fontSize = 12.sp)
                        }
                        Text(money(s.net, prefs.baseCurrency), color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium, style = Tnum)
                    }
                }
            }
        }
    }
    if (creating) NewTripDialog(onClose = { creating = false }) { id -> creating = false; openId = id }
}

@Composable
private fun TripDetail(t: TripEntity, onBack: () -> Unit, onEdit: (String) -> Unit, onRepeat: ((String) -> Unit)? = null) {
    val dao = MonetaApp.dao
    val prefs = MonetaApp.instance.prefs
    val base = prefs.baseCurrency
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current
    val allOps by Store.ops.collectAsState()
    val cats by Store.categories.collectAsState()
    val accounts by Store.accounts.collectAsState()
    val budgets by Store.budgets.collectAsState()
    val rates by Store.rates.collectAsState()
    val ops = allOps.filter { it.tripId == t.id }.sortedByDescending { it.date }
    val root = remember(cats) { rootMap(cats) }
    val catMap = cats.associateBy { it.id }
    val accMap = accounts.associateBy { it.id }
    val s = TripStats.of(t, allOps, { root[it] ?: it }, isFee = remember(cats) { TripStats.feeOf(cats) })
    val stage = TripStatus.of(t)
    val tb = budgets.firstOrNull { it.tripId == t.id && it.categoryId == null }
    val tbSpent = tb?.let { Budgets.spent(it, ops, cats, rates, base) }
    var budgetEdit by remember { mutableStateOf(false) }
    var datesEdit by remember { mutableStateOf(false) }
    var modeEdit by remember { mutableStateOf(false) }
    var attach by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var selecting by remember { mutableStateOf(false) }
    val sel = remember { mutableStateListOf<String>() }
    var moveSheet by remember { mutableStateOf(false) }
    var mode by remember(t.id) { mutableStateOf(TripRules.modeOf(t.id)) }
    var tz by remember(t.id) { mutableStateOf(TripRules.tzId(t.id)) }
    var tzEdit by remember { mutableStateOf(false) }
    var exclEdit by remember { mutableStateOf(false) }
    var excl by remember { mutableStateOf(TripRules.exclusions()) }

    BackHandler(enabled = selecting) { selecting = false; sel.clear() }
    if (attach) { AttachOps(t, onClose = { attach = false }); return }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)).background(C.Header)
            .statusBarsPadding().padding(bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onBack) { Icon(Icons.Filled.ArrowBack, "Назад", tint = C.Text) }
                Text("${flagOf(t)}  ${t.name}", color = C.Text, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f),
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text("${tripDates(t)} · ${s.days} дн.", color = C.Dim, fontSize = 13.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            Text(stage.label, color = tripStateColor(stage), fontSize = 13.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        }
        LazyColumn(contentPadding = listPadding(12.dp, 12.dp, 12.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // полная стоимость и бюджет
            item {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(C.Card).padding(16.dp)) {
                    Text("Полная стоимость путешествия", color = C.Dim, fontSize = 13.sp)
                    Text(money(s.net, base), color = C.Text, fontSize = 30.sp, fontWeight = FontWeight.Bold, style = Tnum)
                    if (s.refunds > 0) Text("расходы ${money(s.total, base)} − возвраты ${money(s.refunds, base)}", color = C.Dim, fontSize = 12.sp, style = Tnum)
                    if (s.fees > 0) Text("в том числе комиссии ${money(s.fees, base)}", color = C.Dim, fontSize = 12.sp, style = Tnum)
                    if (s.incomes > 0) Text("Доходы, привязанные к поездке (${s.incomes}), в стоимость не входят", color = C.Dim, fontSize = 12.sp)
                    if (stage == TripStatus.State.FINISHED) Text("Путешествие завершено", color = C.Income, fontSize = 13.sp)
                    HorizontalDivider(Modifier.padding(vertical = 10.dp), color = C.CardHi)
                    Row(Modifier.fillMaxWidth().clickable { budgetEdit = true }, verticalAlignment = Alignment.CenterVertically) {
                        if (tb == null) Text("+ Бюджет путешествия", color = C.Mint)
                        else Column(Modifier.fillMaxWidth()) {
                            Row { Text("Бюджет", color = C.Dim, modifier = Modifier.weight(1f)); Text(money(tb.amount, tb.currency), color = C.Text, style = Tnum) }
                            Spacer(Modifier.height(6.dp)); BudgetBar(tbSpent!! / tb.amount); Spacer(Modifier.height(6.dp))
                            val left = tb.amount - tbSpent
                            Row { Text("Остаток бюджета", color = C.Dim, modifier = Modifier.weight(1f))
                                Text(money(kotlin.math.abs(left), tb.currency), color = if (left >= 0) C.Income else C.Expense, style = Tnum) }
                        }
                    }
                }
            }
            // этапы — пока поездка не завершена; после — одна итоговая сумма (этапы мелко, для справки)
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniStat("До поездки", money(s.before, base), Modifier.weight(1f))
                    MiniStat("В поездке", money(s.during, base), Modifier.weight(1f))
                    MiniStat("После", money(s.after, base), Modifier.weight(1f))
                }
            }
            item {
                Text(listOfNotNull("операций: ${s.ops}", if (s.receipts > 0) "чеков: ${s.receipts}" else null,
                    s.perDay?.let { "в день поездки ≈ ${moneyShort(it, base)}" }).joinToString(" · "), color = C.Dim, fontSize = 12.sp)
            }
            // действия
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionRow(Icons.Filled.Link, "Добавить существующие операции", "поиск по категориям, счетам, датам") { attach = true }
                    ActionRow(Icons.Filled.CalendarMonth, "Даты путешествия", tripDates(t)) { datesEdit = true }
                    ActionRow(Icons.Filled.AutoAwesome, "Привязка новых операций", mode.title) { modeEdit = true }
                    ActionRow(Icons.Filled.Schedule, "Часовой пояс поездки", tzLabel(tz)) { tzEdit = true }
                    ActionRow(Icons.Filled.Block, "Не относить к поездкам",
                        if (excl.categories.isEmpty() && excl.merchants.isEmpty()) "категории и продавцы — для всех поездок"
                        else "категорий: ${excl.categories.size} · продавцов: ${excl.merchants.size}") { exclEdit = true }
                }
            }
            if (s.byCategory.isNotEmpty()) item { Text("Все расходы", color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp)) }
            items(s.byCategory, key = { "c" + it.first }) { (id, v) ->
                val c = catMap[id]
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Card).padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CatIcon(c?.icon ?: "other", c?.color ?: 0xFF9AA5A0, 32); Spacer(Modifier.width(10.dp))
                        Text(c?.name ?: "—", color = C.Text, modifier = Modifier.weight(1f))
                        Text(money(v, base), color = C.Text, style = Tnum)
                    }
                    Spacer(Modifier.height(6.dp)); BudgetBar(if (s.total > 0) v / s.total else 0.0, height = 4)
                }
            }
            if (s.byCurrency.size > 1) item {
                Text("По валютам: " + s.byCurrency.joinToString(" · ") { (cur, v) -> money(v, cur) }, color = C.Dim, fontSize = 12.sp)
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                    Text(if (ops.isEmpty()) "Операций пока нет" else "Все операции · ${ops.size}", color = C.Text, fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    if (ops.isNotEmpty()) Text(if (selecting) "Готово" else "Выбрать", color = C.Gold, fontSize = 13.sp,
                        modifier = Modifier.clip(RoundedCornerShape(50)).clickable { selecting = !selecting; sel.clear() }.padding(8.dp))
                }
            }
            if (selecting && sel.isNotEmpty()) item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ZeniSecondaryButton("Исключить (${sel.size})", Modifier.weight(1f)) {
                        val ids = sel.toList()
                        scope.launch { val n = ReceiptSaver.setTrip(ids, null); sel.clear(); selecting = false
                            Toast.makeText(ctx, "Исключено из поездки: $n. Суммы и остатки не изменились", Toast.LENGTH_SHORT).show() }
                    }
                    ZeniSecondaryButton("В другую поездку", Modifier.weight(1f)) { moveSheet = true }
                }
            }
            items(ops, key = { it.id }) { o ->
                val checked = o.id in sel
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (selecting) Checkbox(checked, { if (it) sel.add(o.id) else sel.remove(o.id) },
                        colors = CheckboxDefaults.colors(checkedColor = C.Gold, checkmarkColor = C.OnAccent, uncheckedColor = C.Dim))
                    Box(Modifier.weight(1f)) {
                        OpRow(o, catMap[o.categoryId], listOfNotNull(dayTitle(o.date).substringBefore(","), accMap[o.accountId]?.name,
                            o.comment.ifBlank { null }).joinToString(" · "), if (selecting) null else onRepeat) { if (selecting) { if (checked) sel.remove(o.id) else sel.add(o.id) } else onEdit(o.id) }
                    }
                }
            }
            item {
                TextButton({ confirmDelete = true }, Modifier.padding(top = 12.dp)) { Text("Удалить путешествие", color = C.Expense) }
            }
        }
    }

    if (budgetEdit) BudgetDialog("Бюджет: ${t.name}", tb, tb?.currency ?: base, s.total, onClose = { budgetEdit = false }) { v ->
        BudgetEntity(tripId = t.id, amount = v, currency = base) }
    if (datesEdit) TripDatesDialog(t, onClose = { datesEdit = false })
    if (modeEdit) ModeDialog(mode, onClose = { modeEdit = false }) { m -> TripRules.setMode(t.id, m); mode = m; modeEdit = false }
    if (tzEdit) TzDialog(t, tz, onClose = { tzEdit = false }) { id -> TripRules.setTz(t.id, id); tz = id; tzEdit = false }
    if (exclEdit) ExclusionsDialog(excl, cats, onClose = { exclEdit = false }) { e -> TripRules.setExclusions(e); excl = TripRules.exclusions() }
    if (moveSheet) TripSheet("Перенести ${sel.size} в поездку", null, onDismiss = { moveSheet = false }) { picked ->
        moveSheet = false
        val ids = sel.toList()
        scope.launch { ReceiptSaver.setTrip(ids, picked); sel.clear(); selecting = false }
    }
    if (confirmDelete) AlertDialog(onDismissRequest = { confirmDelete = false }, containerColor = C.Sheet,
        title = { Text("Удалить путешествие?", color = C.Text) },
        text = { Text("Сами операции останутся в учёте, пропадёт только их привязка к «${t.name}».", color = C.Dim) },
        confirmButton = { TextButton({ scope.launch { dao.detachTrip(t.id); dao.upsertTrip(t.copy(deleted = true, updatedAt = System.currentTimeMillis()))
            confirmDelete = false; onBack() } }) { Text("Удалить", color = C.Expense) } },
        dismissButton = { TextButton({ confirmDelete = false }) { Text("Отмена", color = C.Dim) } })
}

@Composable
private fun MiniStat(label: String, value: String, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(14.dp)).background(C.Card).padding(10.dp)) {
        Text(label, color = C.Dim, fontSize = 12.sp)
        Text(value, color = C.Text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, style = Tnum, maxLines = 1)
    }
}

@Composable
private fun ActionRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, sub: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Card).clickable(onClick = onClick).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = C.Gold); Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) { Text(title, color = C.Text, fontSize = 15.sp); Text(sub, color = C.Dim, fontSize = 12.sp) }
        Icon(Icons.Filled.ChevronRight, null, tint = ZC.Inactive)
    }
}

/** Выбор календарной даты; результат — начало выбранного дня */
private fun pickDay(ctx: android.content.Context, initial: Long, onPick: (Long) -> Unit) {
    val c = Calendar.getInstance().apply { timeInMillis = initial }
    DatePickerDialog(ctx, { _, y, m, d -> onPick(Calendar.getInstance().apply { clear(); set(y, m, d) }.timeInMillis) },
        c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
}

/** Изменение дат: перенос, «начать сегодня», «завершить сегодня». Привязка операций не меняется */
@Composable
private fun TripDatesDialog(t: TripEntity, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var start by remember { mutableStateOf(TripStatus.dayStart(t.start)) }
    var end by remember { mutableStateOf(t.end?.let { TripStatus.dayStart(it) }) }
    val today = TripStatus.dayStart(System.currentTimeMillis())
    AlertDialog(onDismissRequest = onClose, containerColor = C.Sheet,
        title = { Text("Даты путешествия", color = C.Text) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton({ pickDay(ctx, start) { start = it } }, Modifier.fillMaxWidth()) { Text("Начало: " + SimpleDateFormat("dd.MM.yyyy", Locale("ru")).format(Date(start)), color = C.Text) }
            OutlinedButton({ pickDay(ctx, end ?: maxOf(start, today)) { end = it } }, Modifier.fillMaxWidth()) {
                Text("Завершение: " + (end?.let { SimpleDateFormat("dd.MM.yyyy", Locale("ru")).format(Date(it)) } ?: "не указано"), color = C.Text) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (start > today) Text("Начать сегодня", color = C.Gold, fontSize = 13.sp, modifier = Modifier.clickable { start = today }.padding(6.dp))
                if (end == null || end!! > today) Text("Завершить сегодня", color = C.Gold, fontSize = 13.sp, modifier = Modifier.clickable { end = today }.padding(6.dp))
            }
            if (end != null && end!! < start) Text("Завершение раньше начала", color = C.Expense, fontSize = 12.sp)
            Text("Уже привязанные операции останутся в путешествии — меняется только этап.", color = C.Dim, fontSize = 12.sp)
        } },
        confirmButton = { TextButton({
            if (end != null && end!! < start) return@TextButton
            scope.launch { MonetaApp.dao.upsertTrip(t.copy(start = start, end = end?.let { TripStatus.dayEnd(it) }, updatedAt = System.currentTimeMillis())); onClose() }
        }) { Text("Сохранить", color = C.Gold) } },
        dismissButton = { TextButton(onClose) { Text("Отмена", color = C.Dim) } })
}

/** TRAVEL-002: часовой пояс, по которому считаются дни поездки. Привязка уже записанных операций не меняется */
@Composable
private fun TzDialog(t: TripEntity, current: String?, onClose: () -> Unit, onPick: (String?) -> Unit) {
    val zones = remember(t.id) { (zonesOf(t) + listOfNotNull(current)).distinct() }
    AlertDialog(onDismissRequest = onClose, containerColor = C.Sheet,
        title = { Text("Часовой пояс поездки", color = C.Text) },
        text = { Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
            (listOf<String?>(null) + zones).forEach { z ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onPick(z) }.padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(z == current, { onPick(z) }, colors = RadioButtonDefaults.colors(selectedColor = C.Gold))
                    Text(tzLabel(z), color = C.Text, fontSize = 15.sp)
                }
            }
            Text("Дни начала и завершения считаются по этому времени. Уже привязанные операции не меняются.",
                color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
        } },
        confirmButton = { TextButton(onClose) { Text("Готово", color = C.Gold) } })
}

/**
 * TRAVEL-005: исключения для всех поездок. Такие траты сами в поездку не попадают (в любом режиме);
 * привязать вручную можно всегда. Сохраняется сразу.
 */
@Composable
private fun ExclusionsDialog(e: TripRules.Exclusions, cats: List<CategoryEntity>, onClose: () -> Unit, onChange: (TripRules.Exclusions) -> Unit) {
    var catMenu by remember { mutableStateOf(false) }
    var merchant by remember { mutableStateOf("") }
    val byId = cats.associateBy { it.id }
    AlertDialog(onDismissRequest = onClose, containerColor = C.Sheet,
        title = { Text("Не относить к поездкам", color = C.Text) },
        text = { Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Например: рассрочки, коммунальные, подписки, AliExpress. Действует для всех поездок и в любом режиме привязки.",
                color = C.Dim, fontSize = 12.sp)
            Text("Категории", color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            e.categories.forEach { id ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(byId[id]?.name ?: "Удалённая категория", color = C.Text, modifier = Modifier.weight(1f))
                    IconButton({ onChange(e.copy(categories = e.categories - id)) }) { Icon(Icons.Filled.Close, "Убрать", tint = C.Dim) }
                }
            }
            Box {
                Text("+ Категория", color = C.Mint, modifier = Modifier.clip(RoundedCornerShape(50)).clickable { catMenu = true }.padding(6.dp))
                DropdownMenu(catMenu, { catMenu = false }) {
                    cats.filter { it.type == OpType.EXPENSE && it.id !in e.categories }.sortedBy { it.parentId != null }.forEach { c ->
                        DropdownMenuItem(text = { Text((c.parentId?.let { p -> (byId[p]?.name ?: "") + " → " } ?: "") + c.name) },
                            onClick = { catMenu = false; onChange(e.copy(categories = e.categories + c.id)) })
                    }
                }
            }
            Text("Продавцы", color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            e.merchants.forEach { m ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(m, color = C.Text, modifier = Modifier.weight(1f))
                    IconButton({ onChange(e.copy(merchants = e.merchants - m)) }) { Icon(Icons.Filled.Close, "Убрать", tint = C.Dim) }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicField(merchant, { merchant = it }, "название продавца (от 3 букв)", Modifier.weight(1f))
                TextButton({
                    val m = merchant.trim().lowercase()
                    if (m.length >= 3) { onChange(e.copy(merchants = e.merchants + m)); merchant = "" }
                }) { Text("Добавить", color = C.Gold) }
            }
            Text("Подкатегории исключённой категории тоже не попадают. Продавец сравнивается по вхождению названия.",
                color = C.Dim, fontSize = 12.sp)
        } },
        confirmButton = { TextButton(onClose) { Text("Готово", color = C.Gold) } })
}

@Composable
private fun ModeDialog(current: TripRules.Mode, onClose: () -> Unit, onPick: (TripRules.Mode) -> Unit) {
    AlertDialog(onDismissRequest = onClose, containerColor = C.Sheet,
        title = { Text("Привязка новых операций", color = C.Text) },
        text = { Column {
            TripRules.Mode.values().forEach { m ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onPick(m) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(m == current, { onPick(m) }, colors = RadioButtonDefaults.colors(selectedColor = C.Gold))
                    Column { Text(m.title, color = C.Text, fontSize = 15.sp); Text(m.hint, color = C.Dim, fontSize = 12.sp) }
                }
            }
            Text("Регулярные платежи (рассрочки, подписки, кредиты) сами в поездку не попадают. Вне дат поездки привязки нет. " +
                "Явный выбор «Без путешествия» в операции всегда главнее.", color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
        } },
        confirmButton = { TextButton(onClose) { Text("Готово", color = C.Gold) } })
}

/** «Добавить существующие операции»: фильтры, выбор, итог по валютам и в основной валюте, подтверждение. Меняется только привязка */
@Composable
private fun AttachOps(t: TripEntity, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val base = MonetaApp.instance.prefs.baseCurrency
    val ops by Store.ops.collectAsState()
    val cats by Store.categories.collectAsState()
    val accounts by Store.accounts.collectAsState()
    val trips by Store.trips.collectAsState()
    val catMap = cats.associateBy { it.id }
    val accMap = accounts.associateBy { it.id }
    val root = remember(cats) { rootMap(cats) }
    var query by remember { mutableStateOf("") }
    var fCat by remember { mutableStateOf<String?>(null) }
    var fAcc by remember { mutableStateOf<String?>(null) }
    var fFrom by remember { mutableStateOf<Long?>(null) }
    var fTo by remember { mutableStateOf<Long?>(null) }
    var fLink by remember { mutableStateOf("free") }          // free — без поездки, other — в другой, all — все
    val sel = remember { mutableStateListOf<String>() }
    var confirm by remember { mutableStateOf(false) }
    val q = query.trim().lowercase()
    val found = remember(ops, q, fCat, fAcc, fFrom, fTo, fLink) {
        ops.filter { o -> o.tripId != t.id && !o.deleted &&
            (fCat == null || o.categoryId == fCat || root[o.categoryId] == fCat) && (fAcc == null || o.accountId == fAcc) &&
            (fFrom == null || o.date >= fFrom!!) && (fTo == null || o.date <= TripStatus.dayEnd(fTo!!)) &&
            when (fLink) { "free" -> o.tripId == null; "other" -> o.tripId != null; else -> true } &&
            (q.isEmpty() || o.comment.lowercase().contains(q) || o.tags.lowercase().contains(q) || (catMap[o.categoryId]?.name?.lowercase()?.contains(q) == true))
        }.sortedByDescending { it.date }
    }
    val chosen = ops.filter { it.id in sel }

    BackHandler(onBack = onClose)
    Column(Modifier.fillMaxSize().imePadding()) {
        Row(Modifier.fillMaxWidth().background(C.Header).statusBarsPadding().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClose) { Icon(Icons.Filled.ArrowBack, "Назад", tint = C.Text) }
            Column(Modifier.weight(1f)) {
                Text("Добавить существующие операции", color = C.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Text("в «${t.name}»", color = C.Dim, fontSize = 12.sp)
            }
        }
        Column(Modifier.padding(horizontal = 12.dp)) {
            BasicField(query, { query = it }, "Комментарий, продавец, категория", Modifier.fillMaxWidth().padding(top = 8.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically) {
                FilterMenu("Категория", fCat?.let { catMap[it]?.name }, cats.filter { !it.deleted }.sortedBy { fullName(it, cats) }.map { it.id to fullName(it, cats) }) { fCat = it }
                FilterMenu("Счёт", fAcc?.let { accMap[it]?.name }, accounts.map { it.id to it.name }) { fAcc = it }
                Chip(fFrom?.let { "с " + DM.format(Date(it)) } ?: "с даты", fFrom != null) { if (fFrom != null) fFrom = null else pickDay(ctx, System.currentTimeMillis()) { fFrom = it } }
                Chip(fTo?.let { "по " + DM.format(Date(it)) } ?: "по дату", fTo != null) { if (fTo != null) fTo = null else pickDay(ctx, System.currentTimeMillis()) { fTo = it } }
                Chip("без поездки", fLink == "free") { fLink = "free" }
                Chip("в другой поездке", fLink == "other") { fLink = "other" }
                Chip("все", fLink == "all") { fLink = "all" }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Найдено: ${found.size}", color = C.Dim, fontSize = 13.sp, modifier = Modifier.weight(1f))
                if (found.isNotEmpty()) Text(if (found.all { it.id in sel }) "Снять все" else "Выбрать все найденные", color = C.Gold, fontSize = 13.sp,
                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable {
                        if (found.all { it.id in sel }) sel.removeAll(found.map { it.id }.toSet()) else sel.addAll(found.map { it.id }.filter { it !in sel })
                    }.padding(8.dp))
            }
        }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(12.dp)) {
            items(found, key = { it.id }) { o ->
                val checked = o.id in sel
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (checked) ZC.Elevated else Color.Transparent)
                    .clickable { if (checked) sel.remove(o.id) else sel.add(o.id) }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked, { if (it) sel.add(o.id) else sel.remove(o.id) },
                        colors = CheckboxDefaults.colors(checkedColor = C.Gold, checkmarkColor = C.OnAccent, uncheckedColor = C.Dim))
                    Column(Modifier.weight(1f)) {
                        Text(o.comment.ifBlank { catMap[o.categoryId]?.name ?: "" }, color = C.Text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(listOfNotNull(dayTitle(o.date).substringBefore(","), catMap[o.categoryId]?.let { fullName(it, cats) }, accMap[o.accountId]?.name,
                            o.tripId?.let { "в «${tripTitle(it, trips)}»" }).joinToString(" · "), color = if (o.tripId != null) ZC.Warn else C.Dim, fontSize = 12.sp,
                            maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    Text((if (o.type == OpType.INCOME) "+" else "−") + money(o.amount, o.currency), color = if (o.type == OpType.INCOME) C.Income else C.Text,
                        fontSize = 14.sp, style = Tnum, modifier = Modifier.padding(end = 6.dp))
                }
            }
        }
        if (chosen.isNotEmpty()) Column(Modifier.fillMaxWidth().background(C.Card).navigationBarsPadding().padding(12.dp)) {
            val exp = chosen.filter { it.type == OpType.EXPENSE }
            Text("Выбрано ${chosen.size} · " + exp.groupBy { it.currency }.map { (c, l) -> money(l.sumOf { it.amount }, c) }.joinToString(" + ") +
                " = ${money(exp.sumOf { it.amountBase }, base)}", color = C.Text, fontSize = 13.sp, style = Tnum)
            val inOther = chosen.count { it.tripId != null }
            if (inOther > 0) Text("$inOther ${plural(inOther, "операция", "операции", "операций")} сейчас в другой поездке — будут перенесены", color = ZC.Warn, fontSize = 12.sp)
            ZeniButton("Привязать выбранные", Modifier.fillMaxWidth().padding(top = 8.dp)) { confirm = true }
        }
    }
    if (confirm) AlertDialog(onDismissRequest = { confirm = false }, containerColor = C.Sheet,
        title = { Text("Привязать к «${t.name}»?", color = C.Text) },
        text = { Text("${chosen.size} ${plural(chosen.size, "операция", "операции", "операций")}. Меняется только привязка к путешествию: " +
            "суммы, даты, счета, категории и чеки остаются прежними, общий баланс не меняется, операции не дублируются. " +
            "Исходная категория не удаляется.", color = C.Dim) },
        confirmButton = { TextButton({
            val ids = sel.toList()
            confirm = false
            scope.launch { val n = ReceiptSaver.setTrip(ids, t.id); sel.clear()
                Toast.makeText(ctx, "Привязано: $n", Toast.LENGTH_SHORT).show(); onClose() }
        }) { Text("Привязать", color = C.Gold) } },
        dismissButton = { TextButton({ confirm = false }) { Text("Отмена", color = C.Dim) } })
}

/** Новое путешествие: страна → название, даты, бюджет, счёт в местной валюте (без дублей), категории, режим привязки */
@Composable
private fun NewTripDialog(onClose: () -> Unit, onCreated: (String) -> Unit) {
    val ctx = LocalContext.current
    val dao = MonetaApp.dao
    val base = MonetaApp.instance.prefs.baseCurrency
    val scope = rememberCoroutineScope()
    val accounts by Store.accounts.collectAsState()
    val cats by Store.categories.collectAsState()
    var country by remember { mutableStateOf<Country?>(null) }
    var other by remember { mutableStateOf(false) }
    var otherName by remember { mutableStateOf("") }
    var otherCur by remember { mutableStateOf("USD") }
    var curMenu by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    val today = TripStatus.dayStart(System.currentTimeMillis())
    var start by remember { mutableStateOf(today + 7 * 86_400_000L) }
    var end by remember { mutableStateOf(today + 14 * 86_400_000L) }
    var budget by remember { mutableStateOf("") }
    var wantCash by remember { mutableStateOf(true) }
    var wantCats by remember { mutableStateOf(true) }
    var mode by remember { mutableStateOf(TripRules.Mode.SMART) }
    val missingCats = TRAVEL_CATEGORIES.filter { tc -> val names = tc[3].split('|')
        cats.none { it.type == OpType.EXPENSE && !it.deleted && names.any { n -> it.name.trim().equals(n, true) } } }
    val fmt = SimpleDateFormat("dd.MM.yyyy", Locale("ru"))

    fun choose(c: Country) {
        country = c
        val y1 = Calendar.getInstance().apply { timeInMillis = start }.get(Calendar.YEAR)
        val y2 = Calendar.getInstance().apply { timeInMillis = end }.get(Calendar.YEAR)
        name = if (y1 == y2) "${c.name} $y1" else "${c.name} $y1–$y2"
        wantCash = accounts.none { it.currency == c.currency }
    }

    AlertDialog(onDismissRequest = onClose, containerColor = C.Sheet,
        title = { Text(if (country == null) "Куда едем?" else "${country!!.flag} ${country!!.name}", color = C.Text) },
        text = {
            val c = country
            if (c == null) {
                if (!other) LazyColumn(Modifier.heightIn(max = 440.dp)) {
                    items(COUNTRIES) { k ->
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { choose(k) }.padding(vertical = 10.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Text(k.flag, fontSize = 24.sp); Spacer(Modifier.width(12.dp))
                            Text(k.name, color = C.Text, modifier = Modifier.weight(1f))
                            Text("${symbol(k.currency)} ${k.currency}", color = C.Dim, fontSize = 13.sp)
                        }
                    }
                    item { Text("Другая страна…", color = C.Mint, modifier = Modifier.fillMaxWidth().clickable { other = true }.padding(12.dp)) }
                } else Column {
                    BasicField(otherName, { otherName = it }, "Страна", Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    Box {
                        OutlinedButton({ curMenu = true }) { Text("Валюта: $otherCur ${symbol(otherCur)}", color = C.Text) }
                        DropdownMenu(curMenu, { curMenu = false }) {
                            CURRENCIES.forEach { k -> DropdownMenuItem(text = { Text("${k.code} ${k.symbol} · ${k.name}") }, onClick = { otherCur = k.code; curMenu = false }) }
                        }
                    }
                }
            } else Column(Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                BasicField(name, { name = it }, "Название путешествия", Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton({ pickDay(ctx, start) { start = it; if (end < it) end = it } }, Modifier.weight(1f)) { Text(fmt.format(Date(start)), color = C.Text, maxLines = 1) }
                    OutlinedButton({ pickDay(ctx, end) { end = maxOf(it, start) } }, Modifier.weight(1f)) { Text(fmt.format(Date(end)), color = C.Text, maxLines = 1) }
                }
                Text("${((end - start) / 86_400_000L + 1)} календарных дней", color = C.Gold, fontSize = 13.sp)
                BasicField(budget, { budget = it }, "Бюджет, ${symbol(base)} (необязательно)", Modifier.fillMaxWidth())
                Text("Счёт в ${symbol(c.currency)} ${c.currency}", color = C.Dim, fontSize = 13.sp)
                accounts.filter { it.currency == c.currency }.forEach { a -> Text("✓ уже есть: ${a.name}", color = C.Mint, fontSize = 14.sp) }
                if (accounts.none { it.currency == c.currency }) Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(wantCash, { wantCash = it }, colors = CheckboxDefaults.colors(checkedColor = C.Mint))
                    Text("Создать «Наличные ${symbol(c.currency)}»", color = C.Text, fontSize = 14.sp)
                }
                if (missingCats.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(wantCats, { wantCats = it }, colors = CheckboxDefaults.colors(checkedColor = C.Mint))
                    Text("Добавить категории: ${missingCats.joinToString { it[0] }}", color = C.Text, fontSize = 13.sp)
                }
                Text("Привязка новых операций", color = C.Dim, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
                TripRules.Mode.values().forEach { m ->
                    Row(Modifier.fillMaxWidth().clickable { mode = m }, verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(m == mode, { mode = m }, colors = RadioButtonDefaults.colors(selectedColor = C.Gold))
                        Text(m.title, color = C.Text, fontSize = 14.sp)
                    }
                }
                Text("Билеты и отели, купленные заранее, можно привязать сразу — в операции или кнопкой «Добавить существующие операции».",
                    color = C.Dim, fontSize = 12.sp)
            }
        },
        confirmButton = {
            when {
                country == null && other -> TextButton({ if (otherName.isNotBlank()) choose(Country(otherName.trim(), "✈", otherCur)) }) { Text("Дальше", color = C.Gold) }
                country != null -> TextButton({
                    val c = country!!
                    scope.launch {
                        // счёт в местной валюте — только если такого ещё нет (повторное создание не плодит счета)
                        if (wantCash && accounts.none { it.currency == c.currency })
                            dao.upsertAccount(AccountEntity(name = "Наличные ${symbol(c.currency)}", currency = c.currency, icon = "wallet", kind = "cash"))
                        if (wantCats) missingCats.forEachIndexed { i, tc ->
                            dao.upsertCategory(CategoryEntity(name = tc[0], type = OpType.EXPENSE, icon = tc[1], color = 0xFF000000 or tc[2].toLong(16), sort = 900 + i))
                        }
                        val t = TripEntity(name = name.trim().ifEmpty { c.name }, country = c.name, currency = c.currency, start = start, end = TripStatus.dayEnd(end))
                        dao.upsertTrip(t)
                        TripRules.setMode(t.id, mode)
                        // часовой пояс — если у страны он один (Таиланд → Bangkok); иначе как на телефоне, можно выбрать позже
                        zonesOf(t).singleOrNull()?.let { TripRules.setTz(t.id, it) }
                        evalExpr(budget)?.takeIf { it > 0 }?.let { dao.upsertBudget(BudgetEntity(tripId = t.id, amount = it, currency = base)) }
                        try { Rates.refreshToday(dao) } catch (_: Exception) {}
                        Toast.makeText(ctx, "Путешествие создано ${COUNTRIES.firstOrNull { it.name == c.name }?.flag ?: "✈"}", Toast.LENGTH_SHORT).show()
                        onCreated(t.id)
                    }
                }) { Text("Создать", color = C.Gold) }
            }
        },
        dismissButton = { TextButton({ if (country != null) country = null else if (other) other = false else onClose() }) {
            Text(if (country != null || other) "Назад" else "Отмена", color = C.Dim) } })
}

@Composable
private fun Modifier.verticalScrollCompat(): Modifier = this.then(Modifier.verticalScroll(rememberScrollState()))
