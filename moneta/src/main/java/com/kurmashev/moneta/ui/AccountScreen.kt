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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
    onAdd: (accountId: String) -> Unit, onNewTransfer: () -> Unit = {}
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
    val days = rows.groupBy { startOfDay(it.first) }.toSortedMap(compareByDescending { it })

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
                        // избранное — одним нажатием (меняется только отметка, updatedAt — для синхронизации)
                        IconButton({
                            Haptic.tick(view)
                            scope.launch { MonetaApp.dao.upsertAccount(acc.copy(favorite = !acc.favorite, updatedAt = System.currentTimeMillis())) }
                        }) {
                            Icon(if (acc.favorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                                if (acc.favorite) "Убрать из избранного" else "В избранное", tint = if (acc.favorite) C.Gold else C.Text)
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
                            if (acc.deleted) "Закрыт — история сохранена" else null, if (acc.hidden && !acc.deleted) "не в «Всего»" else null).joinToString(" · "),
                        color = C.Dim, fontSize = 13.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                }
            }
            if (acc != null) Column(Modifier.padding(horizontal = Z.gutter).padding(top = 12.dp)) {
                // итоги периода
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniStat("Доходы", "+" + money(inc, acc.currency), C.Income, Modifier.weight(1f))
                    MiniStat("Расходы", "−" + money(exp, acc.currency), C.Expense, Modifier.weight(1f))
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
            LazyColumn(contentPadding = PaddingValues(12.dp, 12.dp, 12.dp, 96.dp)) {
                days.forEach { (day, l) ->
                    item(key = "d$day") {
                        Text(dayTitle(day), color = C.Dim, fontSize = 14.sp, modifier = Modifier.padding(top = 10.dp, bottom = 4.dp, start = 4.dp))
                    }
                    items(l, key = { (it.second as? OperationEntity)?.id ?: (it.second as TransferEntity).id }) { (_, x) ->
                        when (x) {
                            is OperationEntity -> {
                                val c = catMap[x.categoryId]
                                OpRow(x, c, listOfNotNull(c?.let { fullName(it, cats) }, x.comment.ifBlank { null }).joinToString(" · ")) { onEdit(x.id) }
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

/**
 * Остаток счёта на конец каждого дня периода: сегодняшний баланс минус всё, что изменило его позже.
 * Если за период нет ни одной записи, графика нет — рисовать «ровную линию» без данных не нужно.
 */
@Composable
private fun BalanceSpark(accountId: String, balance: Double, since: Long, ops: List<OperationEntity>, transfers: List<TransferEntity>, cur: String) {
    val pts = remember(accountId, balance, since, ops, transfers) {
        val changes = ArrayList<Pair<Long, Double>>()
        ops.filter { it.accountId == accountId }.forEach { changes += it.date to (if (it.type == OpType.INCOME) it.amount else -it.amount) }
        transfers.forEach { t ->
            if (t.fromAccountId == accountId && t.toAccountId != accountId) changes += t.date to -t.fromAmount
            if (t.toAccountId == accountId && t.fromAccountId != accountId) changes += t.date to t.toAmount
        }
        val start = if (since > 0) since else (changes.minOfOrNull { it.first } ?: return@remember emptyList())
        if (changes.none { it.first >= start }) return@remember emptyList()
        val day = 86_400_000L
        val today = startOfDay(System.currentTimeMillis()) + day
        val days = ((today - startOfDay(start)) / day).toInt().coerceAtLeast(1)
        val step = maxOf(1, days / 120)                         // не больше ~120 точек
        val sorted = changes.sortedBy { it.first }
        (0..days step step).map { k ->
            val end = startOfDay(start) + (k + 1) * day
            balance - sorted.filter { it.first >= end }.sumOf { it.second }
        }.let { if (it.last() != balance) it + balance else it }
    }
    if (pts.size < 2) return
    val gold = C.Gold
    val grow = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(pts) { grow.snapTo(0f); grow.animateTo(1f, Motion.tween(Motion.CHART * 2)) }
    val lo = pts.min(); val hi = pts.max()
    Column(Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Card).padding(12.dp)) {
        Row {
            Text("Остаток", color = C.Dim, fontSize = 12.sp, modifier = Modifier.weight(1f))
            if (!Privacy.hide) Text("${money(lo, cur)} … ${money(hi, cur)}", color = C.Dim, fontSize = 11.sp, style = Tnum)
        }
        Spacer(Modifier.height(6.dp))
        androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(56.dp)) {
            if (Privacy.hide) return@Canvas
            val span = (hi - lo).takeIf { it > 0 } ?: 1.0
            val n = pts.size - 1
            val path = androidx.compose.ui.graphics.Path()
            pts.forEachIndexed { k, v ->
                val x = size.width * k / n
                val y = size.height - (size.height * ((v - lo) / span)).toFloat()
                if (k == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            clipRect(right = size.width * grow.value) {
                val fill = androidx.compose.ui.graphics.Path().apply { addPath(path); lineTo(size.width, size.height); lineTo(0f, size.height); close() }
                drawPath(fill, androidx.compose.ui.graphics.Brush.verticalGradient(listOf(gold.copy(alpha = 0.25f), gold.copy(alpha = 0f))))
                drawPath(path, gold, style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round))
            }
        }
    }
}
