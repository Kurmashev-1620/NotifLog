package com.kurmashev.moneta.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kurmashev.moneta.MonetaApp
import com.kurmashev.moneta.data.*
import kotlinx.coroutines.launch

@Composable
fun ScreenTitle(text: String) {
    // Крупный заголовок слева — спокойнее и читается сразу
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .background(C.Header).statusBarsPadding().padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 14.dp)
    ) { Text(text, color = C.Text, fontSize = 28.sp, fontWeight = FontWeight.Bold) }
}

// ======================= Операции (лента по дням) =======================

@Composable
fun OperationsScreen(onEdit: (String) -> Unit, onTransfer: (String) -> Unit = {}) {
    val dao = MonetaApp.dao
    val ops by Store.ops.collectAsState()
    val cats by Store.categories.collectAsState()
    val accounts by Store.accounts.collectAsState()
    val catMap = cats.associateBy { it.id }
    val accMap = accounts.associateBy { it.id }
    val transfers by Store.transfers.collectAsState()
    // ---- Поиск и фильтры ----
    var query by rememberSaveable { mutableStateOf("") }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var fType by rememberSaveable { mutableStateOf("all") }        // all | EXPENSE | INCOME | transfer
    var fAcc by rememberSaveable { mutableStateOf<String?>(null) }
    var fCat by rememberSaveable { mutableStateOf<String?>(null) }
    var fSrc by rememberSaveable { mutableStateOf<String?>(null) }  // источник: PUSH | RECEIPT | MANUAL | IMPORT
    var fReceipt by rememberSaveable { mutableStateOf(false) }
    val root = remember(cats) { rootMap(cats) }
    val q = query.trim().lowercase()
    val qNum = q.replace(" ", "").replace(',', '.').toDoubleOrNull()
    val fOps = remember(ops, q, fType, fAcc, fCat, fSrc, fReceipt, cats, accounts) {
        ops.filter { o ->
            (fType == "all" || fType == o.type) &&
                (fAcc == null || o.accountId == fAcc) &&
                (fCat == null || o.categoryId == fCat || root[o.categoryId] == fCat) &&
                (fSrc == null || o.source == fSrc) &&
                (!fReceipt || o.receiptId != null) &&
                (q.isEmpty() || o.comment.lowercase().contains(q) || o.tags.lowercase().contains(q) ||
                    (catMap[o.categoryId]?.name?.lowercase()?.contains(q) == true) ||
                    (catMap[root[o.categoryId]]?.name?.lowercase()?.contains(q) == true) ||
                    (accMap[o.accountId]?.name?.lowercase()?.contains(q) == true) ||
                    (qNum != null && (kotlin.math.abs(o.amount - qNum) < 0.01 || money(o.amount).replace(" ", "").startsWith(q.replace(" ", "")))))
        }
    }
    val fTr = remember(transfers, q, fType, fAcc, fCat, fSrc, fReceipt, accounts) {
        if ((fType != "all" && fType != "transfer") || fCat != null || fSrc != null || fReceipt) emptyList()
        else transfers.filter { t ->
            (fAcc == null || t.fromAccountId == fAcc || t.toAccountId == fAcc) &&
                (q.isEmpty() || t.comment.lowercase().contains(q) ||
                    (accMap[t.fromAccountId]?.name?.lowercase()?.contains(q) == true) ||
                    (accMap[t.toAccountId]?.name?.lowercase()?.contains(q) == true) ||
                    (qNum != null && kotlin.math.abs(t.fromAmount - qNum) < 0.01))
        }
    }
    val opsShown = if (fType == "transfer") emptyList() else fOps
    val filtered = q.isNotEmpty() || fType != "all" || fAcc != null || fCat != null || fSrc != null || fReceipt
    // Переводы идут в общей ленте нейтральной строкой; в итоги дня не входят
    val days = remember(opsShown, fTr) {
        (opsShown.map { startOfDay(it.date) to (it as Any) } + fTr.map { startOfDay(it.date) to (it as Any) })
            .groupBy({ it.first }, { it.second }).toSortedMap(compareByDescending { it })
            .mapValues { (_, v) -> v.sortedByDescending { if (it is OperationEntity) it.date else (it as TransferEntity).date } }
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().background(C.Header).statusBarsPadding().padding(start = 20.dp, end = 8.dp, top = 10.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text("Операции", color = C.Text, fontSize = 26.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            IconButton({ searchOpen = !searchOpen; if (!searchOpen) query = "" }) {
                Icon(if (searchOpen) Icons.Filled.Close else Icons.Filled.Search, "Поиск", tint = C.Text)
            }
        }
        if (ops.isEmpty() && transfers.isEmpty()) {
            Empty("Операций пока нет", "Нажмите «+» на главной, чтобы добавить первую")
            return@Column
        }
        if (searchOpen) Column(Modifier.padding(horizontal = 16.dp)) {
            BasicField(query, { query = it }, "Магазин, категория, счёт или сумма", Modifier.fillMaxWidth())
        }
        // чипы фильтров
        Row(Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf("all" to "Все", OpType.EXPENSE to "Расходы", OpType.INCOME to "Доходы", "transfer" to "Переводы").forEach { (k, l) ->
                Chip(l, fType == k) { fType = k }
            }
            FilterMenu("Счёт", fAcc?.let { accMap[it]?.name }, accounts.map { it.id to it.name }) { fAcc = it }
            FilterMenu("Категория", fCat?.let { catMap[it]?.name }, cats.filter { it.parentId == null }.sortedBy { it.name }.map { it.id to it.name }) { fCat = it }
            FilterMenu("Источник", fSrc?.let { SOURCES[it] }, SOURCES.toList()) { fSrc = it }
            Chip("📷 с чеком", fReceipt) { fReceipt = !fReceipt }
            if (filtered) Text("Сбросить", color = C.Gold, fontSize = 13.sp, modifier = Modifier.clip(RoundedCornerShape(10.dp))
                .clickable { query = ""; fType = "all"; fAcc = null; fCat = null; fSrc = null; fReceipt = false }.padding(8.dp))
        }
        if (filtered) {
            val exp = fOps.filter { it.type == OpType.EXPENSE }.sumOf { it.amountBase }
            val inc = fOps.filter { it.type == OpType.INCOME }.sumOf { it.amountBase }
            val base = MonetaApp.instance.prefs.baseCurrency
            Text("Найдено: ${opsShown.size + fTr.size}" + (if (exp > 0) " · −${money(exp, base)}" else "") + (if (inc > 0) " · +${money(inc, base)}" else ""),
                color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 22.dp))
        }
        if (days.isEmpty()) { Empty("Ничего не найдено", "Измените запрос или сбросьте фильтры"); return@Column }
        LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp)) {
            days.forEach { (day, all) ->
                val list = all.filterIsInstance<OperationEntity>()
                item(key = "d$day") {
                    val exp = list.filter { it.type == OpType.EXPENSE }.sumOf { it.amountBase }
                    val inc = list.filter { it.type == OpType.INCOME }.sumOf { it.amountBase }
                    val base = MonetaApp.instance.prefs.baseCurrency
                    Row(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp, start = 8.dp, end = 8.dp)) {
                        Text(dayTitle(day), color = C.Text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        if (inc > 0) Text("+${money(inc, base)}  ", color = C.Income, fontSize = 13.sp)
                        if (exp > 0) Text("−${money(exp, base)}", color = C.Expense, fontSize = 13.sp)
                    }
                }
                // день — одна карточка, операции внутри через тонкий разделитель
                item(key = "g$day") {
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(C.Card).padding(vertical = 2.dp)) {
                        all.forEachIndexed { i, x ->
                            if (i > 0) HorizontalDivider(Modifier.padding(start = 56.dp), color = C.CardHi, thickness = 1.dp)
                            if (x is OperationEntity) {
                                val sub = listOfNotNull(accMap[x.accountId]?.name, x.comment.ifBlank { null }).joinToString(" · ")
                                OpRow(x, catMap[x.categoryId], sub) { onEdit(x.id) }
                            } else if (x is TransferEntity) TransferRow(x, accMap) { onTransfer(x.id) }
                        }
                    }
                }
            }
        }
    }
}

// ======================= Счета =======================

private const val ROW_H = 52

@Composable
fun AccountsScreen(onTransfer: () -> Unit = {}, onOpen: (String) -> Unit = {}) {
    val dao = MonetaApp.dao
    val base = MonetaApp.instance.prefs.baseCurrency
    val accounts by Store.accounts.collectAsState()
    val ops by Store.ops.collectAsState()
    val transfers by Store.transfers.collectAsState()
    val bal by Store.balances.collectAsState()
    val total = rememberTotal()
    var dialog by remember { mutableStateOf<AccountEntity?>(null) }
    var newAcc by remember { mutableStateOf(false) }
    var showDeleted by remember { mutableStateOf(false) }
    val deletedAccs by remember { MonetaApp.dao.deletedAccounts() }.collectAsState(emptyList())
    // ТЗ 6: режимы просмотра. «Тип» и «Избранное» требуют новых полей счёта — ждут согласования (docs/ZENI-AUDIT.md, раздел 12)
    var archive by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    val collapsed = remember { mutableStateListOf<String>().apply { addAll(AccountGroups.load()) } }
    val rates by Store.rates.collectAsState()
    val scope = rememberCoroutineScope()
    // режим «изменить порядок» — перетаскивание
    var reorder by remember { mutableStateOf(false) }
    val order = remember { mutableStateListOf<AccountEntity>() }
    var dragId by remember { mutableStateOf<String?>(null) }
    var dragDy by remember { mutableFloatStateOf(0f) }
    val rowPx = with(androidx.compose.ui.platform.LocalDensity.current) { ROW_H.dp.toPx() }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(contentPadding = PaddingValues(bottom = 96.dp)) {
            item {
                Column(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 20.dp, end = 12.dp, top = 10.dp, bottom = 4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Счета", color = C.Text, fontSize = 26.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        if (reorder) TextButton({
                            scope.launch {
                                order.forEachIndexed { i, a -> if (a.sort != i) MonetaApp.dao.upsertAccount(a.copy(sort = i, updatedAt = System.currentTimeMillis())) }
                                reorder = false
                            }
                        }) { Text("Готово", color = C.Gold, fontWeight = FontWeight.SemiBold) }
                        else if (!archive) {
                            IconButton({ order.clear(); order.addAll(accounts); Appearance.accountsGrouped = false; Appearance.save(); reorder = true }) {
                                Icon(Icons.Filled.SwapVert, "Изменить порядок", tint = C.Text)
                            }
                        }
                    }
                    Text("Всего, в ${symbol(base)} по сегодняшнему курсу", color = C.Dim, fontSize = 12.sp)
                    ZeniAmount(total.first, base, 30.sp)
                    if (!reorder) {
                        Spacer(Modifier.height(12.dp))
                        val modes = listOf("all", "cur", "arch")
                        val mode = if (archive) "arch" else if (Appearance.accountsGrouped) "cur" else "all"
                        ZeniSegmented(modes, mode, { when (it) { "all" -> "Все"; "cur" -> "По валютам"; else -> "Архив" + if (deletedAccs.isNotEmpty()) " · ${deletedAccs.size}" else "" } },
                            modifier = Modifier.padding(end = 8.dp)) {
                            when (it) {
                                "arch" -> archive = true
                                else -> { archive = false; Appearance.accountsGrouped = it == "cur"; Appearance.save() }
                            }
                        }
                    }
                }
            }
            if (reorder) {
                item(key = "hint") {
                    Text("Перетащите счёт за ⠿ (или долгим нажатием), затем «Готово»", color = C.Dim, fontSize = 12.sp,
                        modifier = Modifier.padding(start = 22.dp, top = 10.dp, bottom = 6.dp))
                }
                item(key = "reorder") {
                    Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(C.Card)) {
                        order.forEachIndexed { i, a ->
                            key(a.id) {
                                val dragging = a.id == dragId
                                fun onDrag(dy: Float) {
                                    dragDy += dy
                                    val idx = order.indexOfFirst { it.id == dragId }
                                    if (idx < 0) return
                                    if (dragDy > rowPx / 2 && idx < order.lastIndex) { order.add(idx + 1, order.removeAt(idx)); dragDy -= rowPx }
                                    else if (dragDy < -rowPx / 2 && idx > 0) { order.add(idx - 1, order.removeAt(idx)); dragDy += rowPx }
                                }
                                Row(
                                    Modifier.fillMaxWidth().height(ROW_H.dp).zIndex(if (dragging) 1f else 0f)
                                        .graphicsLayer { translationY = if (dragging) dragDy else 0f }
                                        .background(if (dragging) C.CardHi else C.Card)
                                        .pointerInput(a.id) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = { dragId = a.id; dragDy = 0f },
                                                onDragEnd = { dragId = null; dragDy = 0f }, onDragCancel = { dragId = null; dragDy = 0f }
                                            ) { ch, amt -> ch.consume(); onDrag(amt.y) }
                                        }
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CatIcon(a.icon, a.color, 32)
                                    Spacer(Modifier.width(12.dp))
                                    Text(a.name, color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f), maxLines = 1)
                                    Text(money(bal[a.id] ?: 0.0, a.currency), color = C.Dim, fontSize = 13.sp)
                                    Icon(Icons.Filled.DragHandle, "Перетащить", tint = C.Dim,
                                        modifier = Modifier.padding(start = 8.dp).size(36.dp).pointerInput(a.id) {
                                            detectDragGestures(
                                                onDragStart = { dragId = a.id; dragDy = 0f },
                                                onDragEnd = { dragId = null; dragDy = 0f }, onDragCancel = { dragId = null; dragDy = 0f }
                                            ) { ch, amt -> ch.consume(); onDrag(amt.y) }
                                        }.padding(6.dp))
                                }
                            }
                        }
                    }
                }
            } else if (archive) {
                // ---- Архив: закрытые счета. История и связи сохранены, счёт можно вернуть ----
                if (deletedAccs.isEmpty()) item(key = "archEmpty") {
                    ZeniEmptyState("Архив пуст", "Закрытые счета будут здесь — с полной историей и возможностью вернуть.",
                        Icons.Filled.Inventory2)
                } else item(key = "arch") {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp).fillMaxWidth().clip(RoundedCornerShape(Z.rCard)).background(C.Card)) {
                        deletedAccs.forEachIndexed { i, a ->
                            if (i > 0) HorizontalDivider(Modifier.padding(start = 56.dp), color = ZC.Divider, thickness = 1.dp)
                            // последняя запись по счёту — реальная дата из истории, а не догадка о дате закрытия
                            val last = maxOf(ops.filter { it.accountId == a.id }.maxOfOrNull { it.date } ?: 0L,
                                transfers.filter { it.fromAccountId == a.id || it.toAccountId == a.id }.maxOfOrNull { it.date } ?: 0L)
                            Row(Modifier.fillMaxWidth().clickable { onOpen(a.id) }.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.graphicsLayer { alpha = 0.6f }) { CatIcon(a.icon, a.color, 32) }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(a.name, color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                                    Text("${a.currency} · Закрыт" + if (last > 0) " · последняя запись ${dayShort(last)}" else "",
                                        color = C.Dim, fontSize = 12.sp, maxLines = 1)
                                }
                                Text("Вернуть", color = C.Mint, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                                    modifier = Modifier.clip(RoundedCornerShape(50)).background(ZC.Elevated)
                                        .clickable { scope.launch { restoreAccount(a) } }.padding(horizontal = 12.dp, vertical = 7.dp))
                            }
                        }
                    }
                    Text("Нажмите на счёт — откроется его история. Операции закрытых счетов остаются в статистике.",
                        color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 22.dp))
                }
            } else {
                val groups = if (Appearance.accountsGrouped)
                    accounts.groupBy { it.currency }.toList().sortedBy { if (it.first == base) "" else it.first }
                else listOf("" to accounts)
                groups.forEach { (cur, list) ->
                    val open = cur.isEmpty() || cur !in collapsed
                    if (cur.isNotEmpty()) item(key = "h$cur") {
                        // заголовок группы: валюта, число счетов, сумма; нажатие сворачивает (состояние запоминается)
                        val sum = list.filter { !it.hidden }.sumOf { bal[it.id] ?: 0.0 }
                        val inBase = if (cur == base) null else Rates.convertLatest(rates, sum, cur, base)
                        val rot by androidx.compose.animation.core.animateFloatAsState(if (open) 0f else -90f, Motion.tween(Motion.GROUP), label = "g")
                        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp).padding(top = 10.dp).clip(RoundedCornerShape(12.dp))
                            .clickable { if (open) collapsed.add(cur) else collapsed.remove(cur); AccountGroups.save(collapsed) }
                            .padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.ExpandMore, if (open) "Свернуть" else "Развернуть", tint = C.Dim,
                                modifier = Modifier.size(18.dp).graphicsLayer { rotationZ = rot })
                            Spacer(Modifier.width(6.dp))
                            Text("${symbol(cur)}  $cur · ${list.size}", color = C.Dim, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(money(sum, cur), color = C.Text, fontSize = 13.sp, fontWeight = FontWeight.Medium, style = Tnum)
                                if (inBase != null) Text("≈ ${money(inBase, base)}", color = C.Dim, fontSize = 11.sp, style = Tnum)
                            }
                        }
                    } else item(key = "sp") { Spacer(Modifier.height(12.dp)) }
                    item(key = "g$cur") {
                        AnimatedVisibility(open, enter = Motion.expandIn, exit = Motion.collapseOut) {
                        Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(Z.rCard)).background(C.Card)) {
                            list.forEachIndexed { i, a ->
                                if (i > 0) HorizontalDivider(Modifier.padding(start = 56.dp), color = ZC.Divider, thickness = 1.dp)
                                AccountRow(a, bal[a.id] ?: 0.0, base, rates, showCurrency = !Appearance.accountsGrouped) { onOpen(a.id) }
                            }
                        }
                        }
                    }
                }
            }
        }
        if (!reorder && !archive) Row(
            Modifier.align(Alignment.BottomEnd).padding(Z.gutter),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (accounts.size >= 2) ExtendedFloatingActionButton(
                onClick = onTransfer, containerColor = C.CardHi, contentColor = C.Text, shape = RoundedCornerShape(30.dp),
                icon = { Icon(Icons.Filled.SwapHoriz, null, tint = C.Gold) }, text = { Text("Перевести") }
            )
            FloatingActionButton(
                onClick = { newAcc = true }, containerColor = C.Gold, contentColor = C.OnAccent, shape = RoundedCornerShape(18.dp),
                modifier = Modifier.size(Z.fab)
            ) { Icon(Icons.Filled.Add, "Новый счёт") }
        }
    }

    if (newAcc) AccountDialog(null, base) { newAcc = false }
    if (showDeleted) DeletedAccountsDialog { showDeleted = false }
    dialog?.let { a -> AccountDialog(a, base) { dialog = null } }
}

/** Строка счёта (ТЗ 6.3): ноль — нейтрально, минус — красным, плюс — обычным цветом (не зелёным); эквивалент в основной валюте */
@Composable
fun AccountRow(a: AccountEntity, b: Double, base: String, rates: List<RateEntity>, showCurrency: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically) {
        CatIcon(a.icon, a.color, 34)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(a.name, color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val sub = listOfNotNull(if (showCurrency) a.currency else null, if (a.hidden) "не в «Всего»" else null).joinToString(" · ")
            if (sub.isNotEmpty()) Text(sub, color = C.Dim, fontSize = 12.sp, maxLines = 1)
        }
        Column(horizontalAlignment = Alignment.End) {
            val zero = kotlin.math.abs(b) < 0.005
            Text(money(b, a.currency), color = if (zero) C.Dim else if (b < 0) C.Expense else C.Text, fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold, style = Tnum, maxLines = 1)
            if (a.currency != base && !zero) Rates.convertLatest(rates, b, a.currency, base)?.let {
                Text("≈ ${money(it, base)}", color = C.Dim, fontSize = 12.sp, style = Tnum, maxLines = 1)
            }
        }
    }
}

/** Свёрнутые группы на экране «Счета» — запоминаются между запусками */
object AccountGroups {
    private val p get() = MonetaApp.instance.getSharedPreferences("appearance", 0)
    fun load(): Set<String> = p.getStringSet("accCollapsed", emptySet()) ?: emptySet()
    fun save(v: Collection<String>) { p.edit().putStringSet("accCollapsed", v.toSet()).apply() }
}

private fun dayShort(ms: Long) = java.text.SimpleDateFormat("d MMM yyyy", java.util.Locale("ru")).format(java.util.Date(ms))

@Composable
fun AccountDialog(acc: AccountEntity?, base: String, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(acc?.name ?: "") }
    var cur by remember { mutableStateOf(acc?.currency ?: base) }
    var start by remember { mutableStateOf(acc?.initialBalance?.let { if (it == 0.0) "" else money(it).replace(" ", "") } ?: "") }
    var hidden by remember { mutableStateOf(acc?.hidden ?: false) }
    var aliases by remember { mutableStateOf(acc?.aliases ?: "") }
    var iconKey by remember { mutableStateOf(acc?.icon ?: "card") }
    var curMenu by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    if (deleting && acc != null) { DeleteAccountFlow(acc, onCancel = { deleting = false }, onDeleted = { deleting = false; onClose() }); return }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val photoPicker = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) scope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try { val k = IconFiles.save(ctx, uri); iconKey = k } catch (_: Exception) {}
        }
    }

    AlertDialog(
        onDismissRequest = onClose,
        containerColor = C.Card,
        title = { Text(if (acc == null) "Новый счёт" else "Счёт", color = C.Text) },
        text = {
            Column(Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState())) {
                BasicField(name, { name = it }, "Название (Kaspi Gold, Наличные…)")
                Spacer(Modifier.height(8.dp))
                Box {
                    OutlinedButton({ curMenu = true }) { Text("Валюта: ${cur} ${symbol(cur)}", color = C.Text) }
                    DropdownMenu(curMenu, { curMenu = false }) {
                        CURRENCIES.forEach { c ->
                            DropdownMenuItem(text = { Text("${c.code} ${c.symbol} · ${c.name}") }, onClick = { cur = c.code; curMenu = false })
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                BasicField(start, { start = it }, "Начальный остаток")
                Spacer(Modifier.height(8.dp))
                Text("Иконка", color = C.Dim, fontSize = 12.sp)
                Spacer(Modifier.height(4.dp))
                val keys = listOf("wallet", "card", "bank", "savings", "invest", "crypto") + ART_ICONS.keys +
                    listOfNotNull(iconKey.takeIf { it.startsWith("img:") })
                Row(Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    keys.forEach { k ->
                        Box(Modifier.clip(RoundedCornerShape(12.dp)).clickable { iconKey = k }
                            .background(if (k == iconKey) C.Gold else Color.Transparent).padding(3.dp)) {
                            CatIcon(k, acc?.color ?: 0xFF2C4A3F, 38)
                        }
                    }
                    // своё фото из галереи
                    Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(C.CardHi).clickable { photoPicker.launch("image/*") },
                        contentAlignment = Alignment.Center) { Icon(Icons.Filled.AddAPhoto, "Своё фото", tint = C.Text, modifier = Modifier.size(20.dp)) }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(hidden, { hidden = it }, colors = CheckboxDefaults.colors(checkedColor = C.Gold, checkmarkColor = C.OnAccent))
                    Text("Не учитывать в «Итого»", color = C.Text)
                }
                Spacer(Modifier.height(4.dp))
                BasicField(aliases, { aliases = it }, "Как называется в уведомлениях")
                Text("Через запятую: «Kaspi Gold, Каспи Голд, *1234». По этим словам и цифрам карты уведомление банка " +
                    "попадёт на этот счёт, даже если у банка несколько счетов.", color = C.Dim, fontSize = 11.sp)
                // ТЗ 6.6: закрытие — отдельное действие с подтверждением, не рядом с «Сохранить»
                if (acc != null) {
                    Spacer(Modifier.height(18.dp))
                    HorizontalDivider(color = ZC.Divider, thickness = 1.dp)
                    Spacer(Modifier.height(12.dp))
                    ZeniSecondaryButton("Закрыть или удалить счёт…", Modifier.fillMaxWidth(), danger = true) { deleting = true }
                    Text("Закрытый счёт уходит в архив вместе с историей; его можно вернуть.", color = C.Dim, fontSize = 11.sp,
                        modifier = Modifier.padding(top = 4.dp))
                }
            }
        },
        confirmButton = {
            TextButton({
                if (name.isBlank()) return@TextButton
                val v = evalExpr(start) ?: 0.0
                scope.launch {
                    MonetaApp.dao.upsertAccount(
                        (acc ?: AccountEntity(name = name, currency = cur)).copy(
                            name = name.trim(), currency = cur, initialBalance = v, hidden = hidden,
                            icon = iconKey, aliases = aliases.trim(), updatedAt = System.currentTimeMillis()
                        )
                    )
                    onClose()
                }
            }) { Text("Сохранить", color = C.Gold) }
        },
        dismissButton = { TextButton(onClose) { Text("Отмена", color = C.Dim) } }
    )
}

// ======================= Ещё / настройки =======================

@Composable
fun MoreScreen(onImport: () -> Unit, onGoogle: () -> Unit, onPush: () -> Unit, onCategories: () -> Unit = {}, onTrip: () -> Unit = {}, onAppearance: () -> Unit = {}, onBudgets: () -> Unit = {}, onCandles: () -> Unit = {}, onRecurring: () -> Unit = {},
               onAnalytics: () -> Unit = {}, onStatus: () -> Unit = {}) {
    var exporting by remember { mutableStateOf(false) }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var base by remember { mutableStateOf(MonetaApp.instance.prefs.baseCurrency) }
    var pick by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf<String?>(null) }
    var progress by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize()) {
        ScreenTitle("Ещё")
        Column(Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(12.dp)) {
            MoreRow(Icons.Filled.CurrencyExchange, "Основная валюта", "$base ${symbol(base)} — нажмите, чтобы сменить") { pick = true }
            MoreRow(Icons.Filled.FileUpload, "Импорт из другого приложения", "xlsx: расходы, доходы, переводы", onImport)
            // Защита: вход по отпечатку / лицу / PIN-коду телефона
            run {
                val ctx2 = androidx.compose.ui.platform.LocalContext.current
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(18.dp)).background(C.Card).padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Fingerprint, null, tint = C.Text)
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Вход по отпечатку", color = C.Text, fontSize = 16.sp)
                        Text("или PIN-код телефона; спрашивает при открытии", color = C.Dim, fontSize = 12.sp)
                    }
                    Switch(Appearance.lockEnabled, { on ->
                        val ok = androidx.biometric.BiometricManager.from(ctx2).canAuthenticate(
                            androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK or
                                androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL) == androidx.biometric.BiometricManager.BIOMETRIC_SUCCESS
                        if (on && !ok) android.widget.Toast.makeText(ctx2, "Сначала включите блокировку экрана в настройках телефона", android.widget.Toast.LENGTH_LONG).show()
                        else { Appearance.lockEnabled = on; Appearance.save() }
                    }, colors = SwitchDefaults.colors(checkedThumbColor = C.OnAccent, checkedTrackColor = C.Gold))
                }
            }
            MoreRow(Icons.Filled.Palette, "Внешний вид", "тема: ${Appearance.palette.name}, шрифт, иконки, размер текста", onAppearance)
            MoreRow(Icons.Filled.CandlestickChart, "График капитала", "свечи как на бирже: доходы и расходы в долларах", onCandles)
            MoreRow(Icons.Filled.EventRepeat, "Регулярные платежи", "аренда, связь, подписки, зарплата — напоминания", onRecurring)
            MoreRow(Icons.Filled.Savings, "Бюджеты", "лимиты на месяц и категории, уведомления при превышении", onBudgets)
            MoreRow(Icons.Filled.Flight, "Режим путешествия",
                if (MonetaApp.instance.prefs.activeTripId.isNotEmpty()) "идёт поездка — нажмите, чтобы посмотреть итог" else "страна, счета в местной валюте, итог поездки",
                onTrip)
            MoreRow(Icons.Filled.Category, "Категории", "добавить, изменить, подкатегории, удалить", onCategories)
            MoreRow(Icons.Filled.FileDownload, "Экспорт", "операции в Excel или CSV за месяц, год или всё время") { exporting = true }
            if (exporting) ExportDialog { exporting = false }
            MoreRow(Icons.Filled.Insights, "Аналитика", "сбережения, расход в день, что изменилось, где тратите больше", onAnalytics)
            MoreRow(Icons.Filled.HealthAndSafety, "Состояние ZENI", "работают ли уведомления, синхронизация, резервные копии", onStatus)
            val p = MonetaApp.instance.prefs
            MoreRow(Icons.Filled.CloudSync, "Google Таблица и резервная копия",
                when { !p.googleOn -> "не подключено"; p.needSignIn -> "нужно войти заново"; else -> p.googleEmail.ifEmpty { "подключено" } },
                onGoogle)
            MoreRow(Icons.Filled.NotificationsActive, "Уведомления банков",
                if (hasPushAccess(ctx)) "включено — траты и доходы записываются сами" else "выключено — нажмите, чтобы включить", onPush)
            val ver = remember { com.kurmashev.moneta.update.Updater.let { "ZENI ${it.currentName(ctx)} · сборка ${it.currentCode(ctx)}" } }
            MoreRow(Icons.Filled.SystemUpdate, "Проверить обновления", ver) { scope.launch { checkUpdate(ctx, manual = true) } }
        }
    }
    if (pick) AlertDialog(
        onDismissRequest = { pick = false }, containerColor = C.Card,
        title = { Text("Основная валюта", color = C.Text) },
        text = {
            LazyColumn(Modifier.heightIn(max = 420.dp)) {
                items(CURRENCIES) { c ->
                    Text("${c.symbol}  ${c.code} · ${c.name}", color = if (c.code == base) C.Gold else C.Text,
                        modifier = Modifier.fillMaxWidth().clickable { pick = false; if (c.code != base) confirm = c.code }.padding(12.dp))
                }
            }
        },
        confirmButton = { TextButton({ pick = false }) { Text("Закрыть", color = C.Dim) } }
    )
    confirm?.let { nw ->
        AlertDialog(
            onDismissRequest = { confirm = null }, containerColor = C.Card,
            title = { Text("Сменить на $nw ${symbol(nw)}?", color = C.Text) },
            text = {
                Text("Итоги и диаграммы будут считаться в новой валюте. Все операции пересчитаются по курсу " +
                    "на день каждой операции (нужен интернет). Суммы в валюте покупки не изменятся.", color = C.Dim)
            },
            confirmButton = {
                TextButton({
                    val old = base
                    confirm = null
                    progress = "Пересчёт…"
                    scope.launch {
                        BaseCurrency.change(MonetaApp.dao, old, nw) { i, n -> progress = "Пересчёт: $i из $n" }
                        MonetaApp.instance.prefs.baseCurrency = nw
                        base = nw
                        progress = null
                    }
                }) { Text("Пересчитать", color = C.Gold) }
            },
            dismissButton = { TextButton({ confirm = null }) { Text("Отмена", color = C.Dim) } }
        )
    }
    progress?.let { p ->
        AlertDialog(onDismissRequest = {}, containerColor = C.Card, confirmButton = {},
            title = { Text("Подождите", color = C.Text) },
            text = { Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(color = C.Gold, modifier = Modifier.size(28.dp)); Spacer(Modifier.width(14.dp)); Text(p, color = C.Text)
            } })
    }
}

@Composable
private fun MoreRow(ic: ImageVector, title: String, sub: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(16.dp)).background(C.Card)
            .clickable(onClick = onClick).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(ic, null, tint = C.Mint)
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, color = C.Text, fontSize = 16.sp)
            Text(sub, color = C.Dim, fontSize = 13.sp)
        }
    }
}

@Composable
fun Empty(title: String, sub: String) {
    Column(Modifier.fillMaxSize().padding(32.dp), verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, color = C.Text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text(sub, color = C.Dim, fontSize = 14.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

private val SOURCES = linkedMapOf(Source.PUSH to "Уведомление", Source.RECEIPT to "Чек", Source.MANUAL to "Вручную", Source.IMPORT to "Импорт")

/** Чип-фильтр со списком вариантов */
@Composable
private fun FilterMenu(label: String, value: String?, options: List<Pair<String, String>>, onPick: (String?) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        Chip(value ?: "$label ▾", value != null) { open = true }
        DropdownMenu(open, { open = false }) {
            DropdownMenuItem(text = { Text("Все") }, onClick = { onPick(null); open = false })
            options.forEach { (id, name) -> DropdownMenuItem(text = { Text(name) }, onClick = { onPick(id); open = false }) }
        }
    }
}
