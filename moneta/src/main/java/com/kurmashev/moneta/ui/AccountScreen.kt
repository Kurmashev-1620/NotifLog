package com.kurmashev.moneta.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.drawText
import androidx.compose.foundation.clickable
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kurmashev.moneta.MonetaApp
import com.kurmashev.moneta.data.*

/**
 * Счёт: баланс, история операций и переводов по нему и кнопка «+» — новая операция сразу на этот счёт
 * (ZENI-007: подставляются счёт и его валюта, их можно поменять). Оформление — как у экрана категории.
 */
@Composable
fun AccountScreen(
    accountId: String, onBack: () -> Unit, onEdit: (String) -> Unit, onTransfer: (String) -> Unit,
    onAdd: (accountId: String) -> Unit, onNewTransfer: () -> Unit = {},
    onRepeat: ((String) -> Unit)? = null
) {
    val base = MonetaApp.instance.prefs.baseCurrency
    val accounts by Store.accounts.collectAsState()
    val gone by Store.deletedAccounts.collectAsState()
    val ops by Store.ops.collectAsState()
    val transfers by Store.transfers.collectAsState()
    val cats by Store.categories.collectAsState()
    val bal by Store.balances.collectAsState()
    val acc = accounts.firstOrNull { it.id == accountId } ?: gone.firstOrNull { it.id == accountId }
    var edit by remember { mutableStateOf(false) }
    val accMap = (accounts + gone).associateBy { it.id }
    val catMap = cats.associateBy { it.id }

    // ТЗ 6.4: период и фильтр по виду записи
    var span by androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(1) }      // месяцев: 1, 3, 6, 12; 0 — всё время
    var kind by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("all") }    // all | exp | inc | tr
    val since = remember(span) {
        if (span == 0) 0L else java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.DAY_OF_MONTH, 1); set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0); add(java.util.Calendar.MONTH, -(span - 1))
        }.timeInMillis
    }
    val accOps = remember(ops, accountId, since) { ops.filter { it.accountId == accountId && it.date >= since } }
    val accTr = remember(transfers, accountId, since) { transfers.filter { (it.fromAccountId == accountId || it.toAccountId == accountId) && it.date >= since } }
    // итоги периода — в валюте счёта; возврат (отрицательный расход) уменьшает расходы
    val inc = accOps.filter { it.type == OpType.INCOME }.sumOf { it.amount }
    val exp = accOps.filter { it.type == OpType.EXPENSE }.sumOf { it.amount }
    val trIn = accTr.filter { it.toAccountId == accountId && it.fromAccountId != accountId }.sumOf { it.toAmount }
    val trOut = accTr.filter { it.fromAccountId == accountId && it.toAccountId != accountId }.sumOf { it.fromAmount }
    // история: операции и переводы этого счёта, по дням
    val rows = remember(accOps, accTr, kind) {
        ((if (kind == "tr") emptyList() else accOps.filter { kind == "all" || (kind == "exp") == (it.type == OpType.EXPENSE) }.map { it.date to (it as Any) }) +
            (if (kind == "all" || kind == "tr") accTr.map { it.date to (it as Any) } else emptyList()))
            .sortedByDescending { it.first }
    }
    val days = remember(rows) { rows.groupBy { startOfDay(it.first) }.toSortedMap(compareByDescending { it }) }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                    .background(C.Header).statusBarsPadding().padding(bottom = 16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onBack) { Icon(Icons.Filled.ArrowBack, "Назад", tint = C.Text) }
                    if (acc != null) CatIcon(acc.icon, acc.color, 34)
                    Spacer(Modifier.width(10.dp))
                    Text(acc?.name ?: "Счёт", color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1)
                    if (acc != null && !acc.deleted) {
                        val scope = rememberCoroutineScope()
                        val view = androidx.compose.ui.platform.LocalView.current
                        val pop = remember { androidx.compose.animation.core.Animatable(1f) }   // звезда коротко «подпрыгивает»
                        // избранное — одним нажатием (меняется только отметка, updatedAt — для синхронизации)
                        IconButton({
                            Haptic.tick(view)
                            scope.launch { pop.animateTo(1.25f, Motion.tween(70)); pop.animateTo(1f, Motion.tween(100)) }
                            scope.launch { MonetaApp.dao.upsertAccount(acc.copy(favorite = !acc.favorite, updatedAt = System.currentTimeMillis())) }
                        }) {
                            Icon(if (acc.favorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                                if (acc.favorite) "Убрать из избранного" else "В избранное", tint = if (acc.favorite) C.Gold else C.Text,
                                modifier = Modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value })
                        }
                        IconButton({ edit = true }) { Icon(Icons.Filled.Edit, "Изменить счёт", tint = C.Text) }
                    }
                }
                if (acc != null) {
                    val b = bal[acc.id] ?: 0.0
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        ZeniAmount(b, acc.currency, 32.sp, color = if (b < -0.004) C.Expense else C.Text)
                    }
                    Text(listOfNotNull(acc.currency, AccountKind.label(acc.kind).takeIf { acc.kind.isNotEmpty() },
                            if (acc.deleted) "Закрыт — история сохранена" else null, if (acc.hidden && !acc.deleted) "не в общем балансе" else null).joinToString(" · "),
                        color = C.Dim, fontSize = 13.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                }
            }
            if (acc != null) Column(Modifier.padding(horizontal = Z.gutter).padding(top = 12.dp)) {
                // итоги периода
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniStat("Доходы", signedMoney("+", inc, acc.currency), C.Income, Modifier.weight(1f))
                    MiniStat("Расходы", signedMoney("−", exp, acc.currency), C.Expense, Modifier.weight(1f))
                }
                // мини-график остатка: только по реальным операциям и переводам этого счёта
                BalanceSpark(accountId, bal[acc.id] ?: 0.0, since, ops, transfers, acc.currency)
                if (trIn != 0.0 || trOut != 0.0) Text("Переводы: пришло ${money(trIn, acc.currency)} · ушло ${money(trOut, acc.currency)}",
                    color = C.Dim, fontSize = 12.sp, style = Tnum, modifier = Modifier.padding(top = 6.dp, start = 4.dp))
                Spacer(Modifier.height(10.dp))
                Row(Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1 to "Месяц", 3 to "3 мес", 6 to "6 мес", 12 to "Год", 0 to "Всё").forEach { (m, l) -> ZeniFilterChip(l, span == m) { span = m } }
                }
                Spacer(Modifier.height(6.dp))
                Row(Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("all" to "Все", "exp" to "Расходы", "inc" to "Доходы", "tr" to "Переводы").forEach { (k, l) -> ZeniFilterChip(l, kind == k) { kind = k } }
                }
                if (!acc.deleted) Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ZeniButton("Операция", Modifier.weight(1f), icon = Icons.Filled.Add) { onAdd(acc.id) }
                    ZeniSecondaryButton("Перевести", Modifier.weight(1f).height(Z.button), icon = Icons.Filled.SwapHoriz, onClick = onNewTransfer)
                }
            }
            if (rows.isEmpty()) { Empty("Нет записей", "За выбранный период по этому счёту ничего нет"); return@Column }
            LazyColumn(contentPadding = PaddingValues(12.dp, 12.dp, 12.dp, Z.fabSafe)) {
                days.forEach { (day, l) ->
                    item(key = "d$day") {
                        Text(dayTitle(day), color = C.Dim, fontSize = 14.sp, modifier = Modifier.padding(top = 10.dp, bottom = 4.dp, start = 4.dp))
                    }
                    items(l, key = { (it.second as? OperationEntity)?.id ?: (it.second as TransferEntity).id }) { (_, x) ->
                        when (x) {
                            is OperationEntity -> {
                                val c = catMap[x.categoryId]
                                OpRow(x, c, listOfNotNull(c?.let { fullName(it, cats) }, x.comment.ifBlank { null }).joinToString(" · "), onRepeat) { onEdit(x.id) }
                            }
                            is TransferEntity -> TransferRow(x, accMap) { onTransfer(x.id) }
                        }
                    }
                }
            }
        }
    }
    if (edit && acc != null) AccountDialog(acc, base) { edit = false }
}

@Composable
private fun MiniStat(title: String, value: String, color: androidx.compose.ui.graphics.Color, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(14.dp)).background(C.Card).padding(horizontal = 12.dp, vertical = 10.dp)) {
        Text(title, color = C.Dim, fontSize = 12.sp)
        FitText(value, if (Appearance.coloredAmounts) color else C.Text, 16.sp, weight = FontWeight.SemiBold)
    }
}

/** Точка графика остатка: момент и остаток после всех изменений этого дня */
data class BalStep(val t: Long, val v: Double, val delta: Double)

/**
 * Ступени остатка (UI-005, ZENI-AUDIT 14.4). Только визуализация: финансовая модель не меняется.
 * Остаток на начало периода = текущий баланс (начальный остаток + вся история) − все изменения начиная с начала периода.
 * Изменения одного дня сливаются в одну ступень. Без изменений за период — две точки с одинаковым остатком (ровная линия).
 * Переводы счёта самому себе учитываются так же, как в balances(): −fromAmount + toAmount.
 */
fun balanceSteps(accountId: String, balance: Double, since: Long, now: Long, ops: List<OperationEntity>, transfers: List<TransferEntity>): List<BalStep> {
    val ch = ArrayList<Pair<Long, Double>>()
    ops.filter { it.accountId == accountId }.forEach { ch += it.date to (if (it.type == OpType.INCOME) it.amount else -it.amount) }
    transfers.forEach { t ->
        if (t.fromAccountId == accountId) ch += t.date to -t.fromAmount
        if (t.toAccountId == accountId) ch += t.date to t.toAmount
    }
    val start = if (since > 0) since else (ch.minOfOrNull { it.first }?.let { startOfDay(it) } ?: startOfDay(now))
    val inside = ch.filter { it.first >= start }.sortedBy { it.first }
    var v = balance - inside.sumOf { it.second }
    val out = arrayListOf(BalStep(start, Math.round(v * 100) / 100.0, 0.0))
    inside.groupBy { startOfDay(it.first) }.toSortedMap().forEach { (_, l) ->
        val d = l.sumOf { it.second }
        if (kotlin.math.abs(d) < 0.005) return@forEach
        v += d
        out += BalStep(l.first().first, Math.round(v * 100) / 100.0, Math.round(d * 100) / 100.0)
    }
    val end = maxOf(now, out.last().t)
    out += BalStep(end, out.last().v, 0.0)
    return out
}

@Composable
private fun BalanceSpark(accountId: String, balance: Double, since: Long, ops: List<OperationEntity>, transfers: List<TransferEntity>, cur: String) {
    val steps = remember(accountId, balance, since, ops, transfers) { balanceSteps(accountId, balance, since, System.currentTimeMillis(), ops, transfers) }
    val changes = steps.filter { it.delta != 0.0 }
    var stepMode by remember { mutableStateOf(SparkMode.step) }
    var sel by remember(steps) { mutableStateOf<BalStep?>(null) }
    val gold = C.Gold; val dim = C.Dim; val bg = C.Card
    val grow = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(steps) { grow.snapTo(0f); grow.animateTo(1f, Motion.tween(Motion.CHART * 2)) }
    val lo = steps.minOf { it.v }; val hi = steps.maxOf { it.v }
    val t0 = steps.first().t; val t1 = steps.last().t
    val tm = androidx.compose.ui.text.rememberTextMeasurer()
    val labelStyle = Tnum.merge(androidx.compose.ui.text.TextStyle(color = dim, fontSize = 10.sp))
    val view = androidx.compose.ui.platform.LocalView.current
    Column(Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Card).padding(horizontal = 12.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Остаток", color = C.Dim, fontSize = 12.sp, modifier = Modifier.weight(1f))
            // режим: ступени (деньги меняются в момент операции) или сглаженная линия
            listOf(true to "Ступени", false to "Линия").forEach { (m, l) ->
                Text(l, color = if (stepMode == m) C.Text else ZC.Inactive, fontSize = 11.sp,
                    fontWeight = if (stepMode == m) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { stepMode = m; SparkMode.step = m }.padding(horizontal = 6.dp, vertical = 2.dp))
            }
        }
        Spacer(Modifier.height(4.dp))
        androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(if (changes.size in 1..6) 86.dp else 72.dp)
            .pointerInput(steps) {
                detectTapGestures { p ->
                    if (changes.isEmpty()) return@detectTapGestures
                    val span = (t1 - t0).coerceAtLeast(1)
                    val hit = changes.minByOrNull { kotlin.math.abs(size.width * (it.t - t0).toFloat() / span - p.x) }
                    Haptic.tick(view); sel = if (sel == hit) null else hit
                }
            }) {
            if (Privacy.hide) return@Canvas
            val labelH = if (changes.size in 1..6) 14.dp.toPx() else 0f
            val top = 14.dp.toPx(); val h = size.height - top - labelH - 4.dp.toPx()
            val span = (t1 - t0).coerceAtLeast(1).toFloat()
            val vr = (hi - lo)
            fun x(t: Long) = size.width * (t - t0) / span
            fun y(v: Double) = if (vr < 0.005) top + h / 2 else top + h - (h * ((v - lo) / vr)).toFloat()
            val path = androidx.compose.ui.graphics.Path()
            steps.forEachIndexed { k, s ->
                if (k == 0) path.moveTo(x(s.t), y(s.v))
                else if (stepMode) { path.lineTo(x(s.t), y(steps[k - 1].v)); path.lineTo(x(s.t), y(s.v)) }
                else path.lineTo(x(s.t), y(s.v))
            }
            clipRect(right = size.width * grow.value) {
                val fill = androidx.compose.ui.graphics.Path().apply { addPath(path); lineTo(size.width, top + h); lineTo(0f, top + h); close() }
                drawPath(fill, androidx.compose.ui.graphics.Brush.verticalGradient(listOf(gold.copy(alpha = 0.22f), gold.copy(alpha = 0f)), top, top + h))
                drawPath(path, gold, style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round))
                // точки изменений; выбранная — крупнее
                if (changes.size <= 40) changes.forEach { c ->
                    val r = if (c == sel) 5.dp.toPx() else 3.dp.toPx()
                    drawCircle(bg, r + 1.5.dp.toPx(), androidx.compose.ui.geometry.Offset(x(c.t), y(c.v)))
                    drawCircle(gold, r, androidx.compose.ui.geometry.Offset(x(c.t), y(c.v)))
                }
            }
            // подписи: остаток в начале и сейчас; даты изменений (если их немного)
            val first = tm.measure(money(steps.first().v, cur), labelStyle)
            drawText(first, topLeft = androidx.compose.ui.geometry.Offset(0f, 0f))
            val last = tm.measure(money(steps.last().v, cur), labelStyle)
            drawText(last, topLeft = androidx.compose.ui.geometry.Offset(size.width - last.size.width, 0f))
            if (labelH > 0) {
                var prevRight = -1f
                changes.forEach { c ->
                    val d = tm.measure(dayLabel(c.t), labelStyle)
                    val lx = (x(c.t) - d.size.width / 2).coerceIn(0f, size.width - d.size.width)
                    if (lx > prevRight + 4) { drawText(d, topLeft = androidx.compose.ui.geometry.Offset(lx, size.height - labelH)); prevRight = lx + d.size.width }
                }
            }
        }
        val s = sel
        Text(
            when {
                Privacy.hide -> ""
                s != null -> "${dayLabel(s.t)}: ${signedMoney(if (s.delta >= 0) "+" else "−", kotlin.math.abs(s.delta), cur)} → ${money(s.v, cur)}"
                changes.isEmpty() -> "Без изменений за период · ${money(steps.last().v, cur)}"
                else -> "${changes.size} ${plural(changes.size, "изменение", "изменения", "изменений")} · нажмите на точку"
            },
            color = if (s != null) C.Text else C.Dim, fontSize = 12.sp, style = Tnum, modifier = Modifier.padding(top = 2.dp)
        )
    }
}

private fun dayLabel(ms: Long) = java.text.SimpleDateFormat("d MMM", java.util.Locale("ru")).format(java.util.Date(ms)).replace(".", "")

/** Выбранный вид мини-графика запоминается */
object SparkMode {
    private val p get() = MonetaApp.instance.getSharedPreferences("appearance", 0)
    var step: Boolean
        get() = p.getBoolean("sparkStep", true)
        set(v) { p.edit().putBoolean("sparkStep", v).apply() }
}
