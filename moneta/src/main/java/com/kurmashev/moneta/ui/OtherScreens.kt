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
import androidx.compose.foundation.lazy.itemsIndexed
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
            .background(C.Header).statusBarsPadding().padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 12.dp)
    ) { Text(text, color = C.Text, fontSize = 26.sp, fontWeight = FontWeight.Bold) }
}

// ======================= Операции (лента по дням) =======================

@Composable
fun OperationsScreen(onEdit: (String) -> Unit, onTransfer: (String) -> Unit = {}, onRepeat: ((String) -> Unit)? = null) {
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
    var fTrip by rememberSaveable { mutableStateOf<String?>(null) }   // Travel Engine 2.0: "none" — без поездки, иначе ID поездки
    val trips by Store.trips.collectAsState()
    var tripBulk by remember { mutableStateOf(false) }
    var tripBulkTo by remember { mutableStateOf<String?>(null) }
    var tripBulkAsk by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val ctx = androidx.compose.ui.platform.LocalContext.current
    // Отбор и разбивка по дням — в фоне (PERF-002). Пока считается новый запрос, на экране прежний список;
    // при возврате на вкладку без изменений лента и место прокрутки — сразу
    val q = OpsQuery(query.trim().lowercase(), fType, fAcc, fCat, fSrc, fReceipt, fTrip)
    val input = remember(ops, transfers, cats, accounts) { OpsFeed.Input(ops, transfers, cats, accounts) }
    var feed by remember { mutableStateOf(OpsFeed.cached(q, input)) }
    LaunchedEffect(q, input) {
        val was = feed
        if (was != null && OpsFeed.isFor(was, q, input)) return@LaunchedEffect
        if (was != null && was.query.text != q.text) kotlinx.coroutines.delay(150)       // не считать на каждую букву
        feed = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { OpsFeed.build(q, input) }
    }
    val opsShown = feed?.ops.orEmpty()
    // действия «для найденных» — только когда список уже отвечает выбранным фильтрам, а не прежним
    val fresh = feed?.let { OpsFeed.isFor(it, q, input) } == true
    val filtered = q.filtered

    val bgAnchor = rememberBackdropAnchor()
    Column(Modifier.fillMaxSize().backdropRoot(bgAnchor)) {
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
            // UI-010: в фильтре и подкатегории (по ID — одноимённые подкатегории разных категорий не смешиваются)
            FilterMenu("Категория", fCat?.let { id -> catMap[id]?.let { fullName(it, cats) } },
                cats.filter { it.parentId == null }.sortedBy { it.name }.flatMap { c ->
                    listOf(c.id to c.name) + cats.filter { it.parentId == c.id }.sortedBy { it.name }.map { it.id to "    ${c.name} › ${it.name}" }
                }) { fCat = it }
            FilterMenu("Источник", fSrc?.let { SOURCES[it] }, SOURCES.toList()) { fSrc = it }
            Chip("📷 с чеком", fReceipt) { fReceipt = !fReceipt }
            if (trips.any { !it.deleted }) FilterMenu("Путешествие", fTrip?.let { if (it == "none") "Без поездки" else tripTitle(it, trips) },
                listOf("none" to "Без поездки") + TripStatus.ordered(trips).map { it.first.id to it.first.name }) { fTrip = it }
            if (filtered) Text("Сбросить", color = C.Gold, fontSize = 13.sp, modifier = Modifier.clip(RoundedCornerShape(10.dp))
                .clickable { query = ""; fType = "all"; fAcc = null; fCat = null; fSrc = null; fReceipt = false; fTrip = null }.padding(8.dp))
        }
        feed?.takeIf { it.query.filtered }?.let { f ->
            val exp = f.expense
            val inc = f.income
            val base = MonetaApp.instance.prefs.baseCurrency
            Text("Найдено: ${f.ops.size + f.transferCount}" + (if (exp > 0) " · −${money(exp, base)}" else "") + (if (inc > 0) " · +${money(inc, base)}" else ""),
                color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 22.dp))
            // массовое изменение принадлежности к путешествию — для всех найденных операций (переводы не затрагиваются)
            if (opsShown.isNotEmpty() && trips.any { !it.deleted }) Text("Путешествие для найденных (${opsShown.size}) ›", color = C.Gold, fontSize = 13.sp,
                modifier = Modifier.padding(horizontal = 14.dp).clip(RoundedCornerShape(10.dp)).clickable(enabled = fresh) { tripBulk = true }.padding(8.dp))
        }
        if (tripBulk) TripSheet("Путешествие для ${opsShown.size} операций", null, onDismiss = { tripBulk = false }) { picked ->
            tripBulk = false; tripBulkTo = picked; tripBulkAsk = true }
        if (tripBulkAsk) AlertDialog(onDismissRequest = { tripBulkAsk = false }, containerColor = C.Sheet,
            title = { Text(if (tripBulkTo == null) "Исключить из путешествий?" else "Привязать к «${tripTitle(tripBulkTo, trips)}»?", color = C.Text) },
            text = { Text("${opsShown.size} операций. Меняется только принадлежность к путешествию — суммы, даты, счета, категории, " +
                "чеки и баланс прежние.", color = C.Dim) },
            confirmButton = { TextButton(enabled = fresh, onClick = {
                val ids = opsShown.map { it.id }; val to = tripBulkTo; tripBulkAsk = false
                scope.launch { val n = com.kurmashev.moneta.receipt.ReceiptSaver.setTrip(ids, to)
                    android.widget.Toast.makeText(ctx, "Изменено: $n", android.widget.Toast.LENGTH_SHORT).show() }
            }) { Text("Применить", color = C.Gold) } },
            dismissButton = { TextButton({ tripBulkAsk = false }) { Text("Отмена", color = C.Dim) } })
        val days = feed?.days ?: return@Column          // первый расчёт ещё идёт — «Ничего не найдено» не показываем
        if (days.isEmpty()) { Empty("Ничего не найдено", "Измените запрос или сбросьте фильтры"); return@Column }
        val opsList = androidx.compose.foundation.lazy.rememberLazyListState()
        LazyColumn(Modifier.fillMaxSize().backdropList(bgAnchor, opsList), state = opsList, contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp)) {
            days.forEach { d ->
                val day = d.start; val all = d.rows
                item(key = "d$day", contentType = "day") {
                    val exp = d.expense
                    val inc = d.income
                    val base = MonetaApp.instance.prefs.baseCurrency
                    Row(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp, start = 8.dp, end = 8.dp)) {
                        Text(dayTitle(day), color = C.Text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        if (inc > 0) Text("+${money(inc, base)}  ", color = C.Income, fontSize = 13.sp)
                        if (exp > 0) Text("−${money(exp, base)}", color = C.Expense, fontSize = 13.sp)
                    }
                }
                // день — одна карточка с тонкими разделителями; каждая строка — свой элемент списка, день не строится целиком
                itemsIndexed(all, key = { _, x -> if (x is OperationEntity) "o${x.id}" else "t${(x as TransferEntity).id}" },
                    contentType = { _, x -> if (x is OperationEntity) "op" else "transfer" }) { i, x ->
                    Column(Modifier.fillMaxWidth().clip(cardPart(i, all.size, 20.dp)).background(C.Card)
                        .padding(top = if (i == 0) 2.dp else 0.dp, bottom = if (i == all.lastIndex) 2.dp else 0.dp)) {
                        if (i > 0) HorizontalDivider(Modifier.padding(start = 56.dp), color = ZC.Divider, thickness = 1.dp)
                        if (x is OperationEntity) {
                            val sub = listOfNotNull(accMap[x.accountId]?.name, x.comment.ifBlank { null }).joinToString(" · ")
                            OpRow(x, catMap[x.categoryId], sub, onRepeat) { onEdit(x.id) }
                        } else if (x is TransferEntity) TransferRow(x, accMap) { onTransfer(x.id) }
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
    // ТЗ 6: режимы просмотра — Все / По типу / По валютам / Избранное / Архив (выбор запоминается)
    var mode by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(AccountGroups.mode()) }
    val archive = mode == "arch"
    fun setMode(m: String) { mode = m; AccountGroups.setMode(m) }
    val collapsed = remember { mutableStateListOf<String>().apply { addAll(AccountGroups.load()) } }
    val rates by Store.rates.collectAsState()
    val scope = rememberCoroutineScope()
    // режим «изменить порядок» — перетаскивание
    var reorder by remember { mutableStateOf(false) }
    val order = remember { mutableStateListOf<AccountEntity>() }
    var dragId by remember { mutableStateOf<String?>(null) }
    var dragDy by remember { mutableFloatStateOf(0f) }
    val rowPx = with(androidx.compose.ui.platform.LocalDensity.current) { ROW_H.dp.toPx() }

    val bgAnchor = rememberBackdropAnchor()
    Box(Modifier.fillMaxSize().backdropRoot(bgAnchor)) {
        val list = androidx.compose.foundation.lazy.rememberLazyListState()
        LazyColumn(Modifier.fillMaxSize().backdropList(bgAnchor, list), state = list, contentPadding = PaddingValues(bottom = Z.fabSafe)) {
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
                            IconButton({ order.clear(); order.addAll(accounts); setMode("all"); reorder = true }) {
                                Icon(Icons.Filled.SwapVert, "Изменить порядок", tint = C.Text)
                            }
                        }
                    }
                    Text("Общий баланс, в ${symbol(base)} по сегодняшнему курсу", color = C.Dim, fontSize = 12.sp)
                    ZeniAmount(total.first, base, 30.sp)
                    if (!reorder) {
                        Spacer(Modifier.height(12.dp))
                        val favN = accounts.count { it.favorite }
                        Row(Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("all" to "Все", "kind" to "По типу", "cur" to "По валютам",
                                "fav" to "Избранное" + if (favN > 0) " · $favN" else "",
                                "arch" to "Архив" + if (deletedAccs.isNotEmpty()) " · ${deletedAccs.size}" else ""
                            ).forEach { (k, l) -> ZeniFilterChip(l, mode == k) { setMode(k) } }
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
                                val slide = rememberRowSlide(i, rowPx, dragging)
                                fun onDrag(dy: Float) {
                                    dragDy += dy
                                    val idx = order.indexOfFirst { it.id == dragId }
                                    if (idx < 0) return
                                    if (dragDy > rowPx / 2 && idx < order.lastIndex) { order.add(idx + 1, order.removeAt(idx)); dragDy -= rowPx }
                                    else if (dragDy < -rowPx / 2 && idx > 0) { order.add(idx - 1, order.removeAt(idx)); dragDy += rowPx }
                                }
                                Row(
                                    Modifier.fillMaxWidth().height(ROW_H.dp).zIndex(if (dragging) 1f else 0f)
                                        .graphicsLayer { translationY = if (dragging) dragDy else slide.value }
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
                // Группы. Закрытые счета сюда не попадают (они в «Архиве») и в суммы не входят.
                val groups: List<Triple<String, String, List<AccountEntity>>> = when (mode) {
                    "cur" -> accounts.groupBy { it.currency }.toList().sortedBy { if (it.first == base) "" else it.first }
                        .map { (c, l) -> Triple("cur:$c", "${symbol(c)}  $c", l) }
                    "kind" -> {
                        val order = AccountKind.ALL.keys.toList()
                        accounts.groupBy { if (AccountKind.known(it.kind)) it.kind else AccountKind.NONE }.toList()
                            .sortedBy { (k, _) -> if (k == AccountKind.NONE) Int.MAX_VALUE else order.indexOf(k) }
                            .map { (k, l) -> Triple("kind:$k", AccountKind.label(k), l) }
                    }
                    "fav" -> listOf(Triple("", "", accounts.filter { it.favorite }))
                    else -> listOf(Triple("", "", accounts))
                }
                if (mode == "fav" && groups.single().third.isEmpty()) item(key = "favEmpty") {
                    ZeniEmptyState("Нет избранных счетов", "Откройте счёт и нажмите ☆ — он появится здесь и в быстром выборе при вводе операции.",
                        Icons.Filled.StarBorder)
                }
                if (mode == "kind" && accounts.all { it.kind.isEmpty() }) item(key = "kindHint") {
                    Text("Типы ещё не назначены. Откройте счёт → карандаш → «Тип счёта». Сам по названию тип не определяется.",
                        color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(start = 22.dp, end = 22.dp, top = 10.dp))
                }
                groups.forEach { (key, title, list) ->
                    if (list.isEmpty()) return@forEach
                    val open = key.isEmpty() || key !in collapsed
                    if (key.isNotEmpty()) item(key = "h$key") {
                        // заголовок группы: название, число счетов, сумма в основной валюте; нажатие сворачивает (запоминается)
                        val counted = list.filter { !it.hidden }
                        var sumBase = 0.0
                        var noRate = 0
                        counted.forEach { a ->
                            val b = bal[a.id] ?: 0.0
                            val v = Rates.convertLatest(rates, b, a.currency, base)
                            if (v != null) sumBase += v else if (b != 0.0) noRate++
                        }
                        val rot by androidx.compose.animation.core.animateFloatAsState(if (open) 0f else -90f, Motion.tween(Motion.GROUP), label = "g")
                        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp).padding(top = 10.dp).clip(RoundedCornerShape(12.dp))
                            .clickable { if (open) collapsed.add(key) else collapsed.remove(key); AccountGroups.save(collapsed) }
                            .padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.ExpandMore, if (open) "Свернуть" else "Развернуть", tint = C.Dim,
                                modifier = Modifier.size(18.dp).graphicsLayer { rotationZ = rot })
                            Spacer(Modifier.width(6.dp))
                            Text("$title · ${list.size}", color = C.Dim, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Column(horizontalAlignment = Alignment.End) {
                                Text(money(sumBase, base), color = C.Text, fontSize = 13.sp, fontWeight = FontWeight.Medium, style = Tnum)
                                if (noRate > 0) Text("неполно: без курса $noRate", color = ZC.Warn, fontSize = 11.sp)
                            }
                        }
                    } else item(key = "sp$mode") { Spacer(Modifier.height(12.dp)) }
                    item(key = "g$key$mode") {
                        AnimatedVisibility(open, enter = Motion.expandIn, exit = Motion.collapseOut) {
                        Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(Z.rCard)).background(C.Card)) {
                            list.forEachIndexed { i, a ->
                                if (i > 0) HorizontalDivider(Modifier.padding(start = 56.dp), color = ZC.Divider, thickness = 1.dp)
                                AccountRow(a, bal[a.id] ?: 0.0, base, rates, showCurrency = mode != "cur",
                                    showKind = mode != "kind" && a.kind.isNotEmpty()) { onOpen(a.id) }
                            }
                        }
                        }
                    }
                }
            }
        }
        FabSlot(list, Modifier.align(Alignment.BottomEnd).padding(Z.gutter), enabled = !reorder && !archive) { Row(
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
        } }
    }

    if (newAcc) AccountDialog(null, base) { newAcc = false }
    if (showDeleted) DeletedAccountsDialog { showDeleted = false }
    dialog?.let { a -> AccountDialog(a, base) { dialog = null } }
}

private class RowSlide(var index: Int, var anim: androidx.compose.animation.core.Animatable<Float, androidx.compose.animation.core.AnimationVector1D>?)

/** Перестановка счетов: сосед не перескакивает, а съезжает с прежнего места на новое (двигается только слой строки) */
@Composable
private fun rememberRowSlide(i: Int, rowPx: Float, dragging: Boolean): androidx.compose.animation.core.Animatable<Float, androidx.compose.animation.core.AnimationVector1D> {
    val prev = remember { RowSlide(i, null) }
    val a = remember(i) {
        val from = if (dragging) 0f else (prev.anim?.value ?: 0f) + (prev.index - i) * rowPx
        androidx.compose.animation.core.Animatable(from).also { prev.index = i; prev.anim = it }
    }
    LaunchedEffect(a) { if (a.value != 0f) a.animateTo(0f, Motion.tween(Motion.TAB)) }
    return a
}

/** Строка счёта (ТЗ 6.3): ноль — нейтрально, минус — красным, плюс — обычным цветом (не зелёным); эквивалент в основной валюте */
@Composable
fun AccountRow(a: AccountEntity, b: Double, base: String, rates: List<RateEntity>, showCurrency: Boolean, showKind: Boolean = false, onClick: () -> Unit) {
    // UI-004: компактнее (было 10 dp сверху и снизу, значок 34)
    Row(Modifier.fillMaxWidth().heightIn(min = Z.touch + 4.dp).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically) {
        CatIcon(a.icon, a.color, 32)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(a.name, color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false))
                if (a.favorite) Icon(Icons.Filled.Star, "Избранный", tint = C.Gold, modifier = Modifier.padding(start = 4.dp).size(14.dp))
            }
            // UI-004: вторая строка — тип счёта, если назначен. Код валюты не дублируется: символ уже стоит у суммы
            // (символы валют в ZENI уникальны; у валют без символа сумма показывается с кодом)
            val sub = listOfNotNull(if (showKind) AccountKind.label(a.kind) else null,
                if (a.hidden) "не в общем балансе" else null).joinToString(" · ")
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
    /** Режим списка: all | kind | cur | fav | arch. По умолчанию — как было («По валютам» или «Все») */
    fun mode(): String = p.getString("accMode", null) ?: if (Appearance.accountsGrouped) "cur" else "all"
    fun setMode(m: String) {
        p.edit().putString("accMode", m).apply()
        if (m == "cur" || m == "all") { Appearance.accountsGrouped = m == "cur"; Appearance.save() }
    }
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
    var kind by remember { mutableStateOf(acc?.kind ?: AccountKind.NONE) }
    var favorite by remember { mutableStateOf(acc?.favorite ?: false) }
    var kindMenu by remember { mutableStateOf(false) }
    var iconKey by remember { mutableStateOf(acc?.icon ?: "card") }
    var color by remember { mutableStateOf(acc?.color ?: 0xFF5CC8A0) }
    var studio by remember { mutableStateOf(false) }
    var curMenu by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    if (deleting && acc != null) { DeleteAccountFlow(acc, onCancel = { deleting = false }, onDeleted = { deleting = false; onClose() }); return }
    if (studio) IconStudio(name.trim().ifEmpty { "Счёт" }, iconKey, color, onDismiss = { studio = false }) { k, c -> iconKey = k; color = c; studio = false }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val photoPicker = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) scope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try { val k = IconFiles.save(ctx, uri); iconKey = k } catch (_: Exception) {}
        }
    }

    // ТЗ этап 2: нижняя панель вместо окна. «Сохранить» — вверху, закрытие счёта — в самом низу, далеко от него
    fun save() {
        if (name.isBlank()) return
        // нераспознанный остаток не превращаем в 0 — это молча изменило бы баланс; причина видна под полем
        val v = FormCheck.initialBalance(start) ?: return
        scope.launch {
            MonetaApp.dao.upsertAccount(
                (acc ?: AccountEntity(name = name, currency = cur)).copy(
                    name = name.trim(), currency = cur, initialBalance = v, hidden = hidden,
                    icon = iconKey, color = color, aliases = aliases.trim(), kind = kind, favorite = favorite, updatedAt = System.currentTimeMillis()
                )
            )
            onClose()
        }
    }
    ZeniSheet(onClose) {
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClose) { Text("Отмена", color = C.Dim) }
            Text(if (acc == null) "Новый счёт" else "Счёт", color = C.Text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            val ready = name.isNotBlank() && FormCheck.initialBalance(start) != null
            TextButton({ save() }, enabled = ready) { Text("Сохранить", color = if (ready) C.Gold else ZC.Inactive, fontWeight = FontWeight.SemiBold) }
        }
            Column(Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState())) {
                BasicField(name, { name = it }, "Название (Kaspi Gold, Наличные…)")
                Spacer(Modifier.height(8.dp))
                Box {
                    ZPickButton({ curMenu = true }) { Text("Валюта: ${cur} ${symbol(cur)}", color = C.Text) }
                    DropdownMenu(curMenu, { curMenu = false }) {
                        CURRENCIES.forEach { c ->
                            DropdownMenuItem(text = { Text("${c.code} ${c.symbol} · ${c.name}") }, onClick = { cur = c.code; curMenu = false })
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                // Тип счёта — выбирает владелец; на суммы и знак баланса не влияет
                Box {
                    ZPickButton({ kindMenu = true }) { Text("Тип счёта: ${AccountKind.label(kind)}", color = if (kind.isEmpty()) C.Dim else C.Text) }
                    DropdownMenu(kindMenu, { kindMenu = false }) {
                        DropdownMenuItem(text = { Text("Не указан", color = C.Dim) }, onClick = { kind = AccountKind.NONE; kindMenu = false })
                        AccountKind.ALL.forEach { (k, l) -> DropdownMenuItem(text = { Text(l) }, onClick = { kind = k; kindMenu = false }) }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                    .clickable { favorite = !favorite }.padding(vertical = 4.dp)) {
                    Icon(if (favorite) Icons.Filled.Star else Icons.Filled.StarBorder, null, tint = if (favorite) C.Gold else C.Dim)
                    Spacer(Modifier.width(8.dp))
                    Text("Избранный счёт", color = C.Text, modifier = Modifier.weight(1f))
                    Switch(favorite, { favorite = it }, colors = SwitchDefaults.colors(checkedThumbColor = C.OnAccent, checkedTrackColor = C.Gold))
                }
                Spacer(Modifier.height(8.dp))
                BasicField(start, { start = it }, "Начальный остаток")
                if (FormCheck.initialBalance(start) == null) FieldError("Проверьте остаток: нужно число, например 15000. Пусто — ноль")
                Spacer(Modifier.height(8.dp))
                Text("Иконка", color = C.Dim, fontSize = 12.sp)
                Spacer(Modifier.height(4.dp))
                val keys = listOf("wallet", "card", "bank", "savings", "invest", "crypto") + ART_ICONS.keys +
                    listOfNotNull(iconKey.takeIf { it.startsWith("img:") })
                Row(Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    keys.forEach { k ->
                        Box(Modifier.clip(RoundedCornerShape(12.dp)).clickable { iconKey = com.kurmashev.moneta.data.IconLook.pick(iconKey, k) }
                            .background(if (k == com.kurmashev.moneta.data.IconLook.glyphOf(iconKey)) C.Gold else Color.Transparent).padding(3.dp)) {
                            CatIcon(if (k == com.kurmashev.moneta.data.IconLook.glyphOf(iconKey)) iconKey else k, color, 38)
                        }
                    }
                    // своё фото из галереи
                    Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(C.CardHi).clickable { photoPicker.launch("image/*") },
                        contentAlignment = Alignment.Center) { Icon(Icons.Filled.AddAPhoto, "Своё фото", tint = C.Text, modifier = Modifier.size(20.dp)) }
                }
                Spacer(Modifier.height(8.dp))
                ZeniSecondaryButton("Icon Studio: иконки, стили и цвета", Modifier.fillMaxWidth(), icon = Icons.Filled.Palette) { studio = true }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(hidden, { hidden = it }, colors = CheckboxDefaults.colors(checkedColor = C.Gold, checkmarkColor = C.OnAccent))
                    Text("Не учитывать в общем балансе", color = C.Text)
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
                Spacer(Modifier.height(12.dp))
            }
    }
}

// ======================= Ещё / настройки =======================

@Composable
fun MoreScreen(onImport: () -> Unit, onGoogle: () -> Unit, onPush: () -> Unit, onCategories: () -> Unit = {}, onTrip: () -> Unit = {}, onAppearance: () -> Unit = {}, onBudgets: () -> Unit = {}, onCandles: () -> Unit = {}, onRecurring: () -> Unit = {},
               onAnalytics: () -> Unit = {}, onStatus: () -> Unit = {}, onDaily: () -> Unit = {}, onCalendar: () -> Unit = {}, onProgress: () -> Unit = {}, onWrapped: () -> Unit = {}, onCollection: () -> Unit = {}, onInsights: () -> Unit = {},
               onSetup: () -> Unit = {}) {
    var exporting by remember { mutableStateOf(false) }
    var editName by remember { mutableStateOf(false) }
    var userName by remember { mutableStateOf(MonetaApp.instance.prefs.userName) }
    // подпись ZENI Status: процент настройки и, отдельно, ошибки и предупреждения — только локальные проверки, без сети
    val readiness by produceState<com.kurmashev.moneta.data.StatusEngine.Summary?>(null) {
        value = try { com.kurmashev.moneta.data.StatusEngine.summarize(StatusCenter.checks(MonetaApp.instance)) } catch (_: Exception) { null }
    }
    // ONB-001: пункт «Продолжить настройку ZENI» — только пока мастер первой настройки не завершён
    val setupUnfinished = remember { !com.kurmashev.moneta.data.Setup.finished }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var base by remember { mutableStateOf(MonetaApp.instance.prefs.baseCurrency) }
    var pick by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf<String?>(null) }
    var progress by remember { mutableStateOf<String?>(null) }
    var baseNote by remember { mutableStateOf<String?>(null) }   // STAB-CUR-001: итог смены основной валюты
    val scope = rememberCoroutineScope()
    val bgAnchor = rememberBackdropAnchor()
    Column(Modifier.fillMaxSize().backdropRoot(bgAnchor)) {
        ScreenTitle("Ещё")
        val moreScroll = androidx.compose.foundation.rememberScrollState()
        Column(Modifier.fillMaxSize().backdropList(bgAnchor, moreScroll).verticalScroll(moreScroll).padding(12.dp)) {
            // ТЗ этап 2: «Ещё» по функциональным группам — те же пункты, ничего не убрано
            val p = MonetaApp.instance.prefs
            // Onboarding 2.0: профиль, готовность и мастер настройки — первым блоком
            MoreGroup("Профиль") {
                MoreRow(Icons.Filled.Person, userName.ifBlank { "Профиль" },
                    if (userName.isBlank()) "как к вам обращаться" else "личный профиль", first = true) { editName = true }
                MoreRow(Icons.Filled.HealthAndSafety, "ZENI Status", readiness?.let { statusSubtitle(it) } ?: "проверка работы приложения",
                    onClick = onStatus)
                if (setupUnfinished)
                    MoreRow(Icons.Filled.Checklist, "Продолжить настройку ZENI", "мастер не завершён, данные не меняются", onClick = onSetup)
            }
            MoreGroup("Учёт") {
                MoreRow(Icons.Filled.Category, "Категории", "список и подкатегории", first = true, onClick = onCategories)
                MoreRow(Icons.Filled.Savings, "Бюджеты", "лимиты на месяц и категории", onClick = onBudgets)
                MoreRow(Icons.Filled.EventRepeat, "Регулярные платежи", "подписки, аренда, зарплата", onClick = onRecurring)
                MoreRow(Icons.Filled.Flight, "Режим путешествия",
                    if (TripStatus.singleAt(Store.trips.value, System.currentTimeMillis()) != null) "идёт поездка" else "поездки и их полная стоимость",
                    onClick = onTrip)
            }
            MoreGroup("ZENI") {
                MoreRow(Icons.Filled.Today, "ZENI Daily", "как прошёл день", first = true, onClick = onDaily)
                MoreRow(Icons.Filled.CalendarMonth, "Финансовый календарь", "активность и расходы по дням", onClick = onCalendar)
                MoreRow(Icons.Filled.AutoAwesome, "ZENI Wrapped", "итоги за день, месяц, год и всё время", onClick = onWrapped)
                MoreRow(Icons.Filled.Inventory2, "Коллекция", "товары, история цен и магазины", onClick = onCollection)
                MoreRow(Icons.Filled.Insights, "Наблюдения", "что изменилось в тратах, с расчётом", onClick = onInsights)
                if (Appearance.game) MoreRow(Icons.Filled.EmojiEvents, "Мой прогресс", "уровень, задания недели, достижения", onClick = onProgress)
            }
            MoreGroup("Аналитика") {
                MoreRow(Icons.Filled.BarChart, "Аналитика", "сбережения и изменения", first = true, onClick = onAnalytics)
                MoreRow(Icons.Filled.CandlestickChart, "График капитала", "динамика капитала по периодам", onClick = onCandles)
            }
            MoreGroup("Данные и синхронизация") {
                MoreRow(Icons.Filled.CloudSync, "Google Таблица и резервная копия",
                    when { p.restoreOffer -> "можно восстановить копию с Диска"; !p.googleOn -> "не подключено"; p.needSignIn -> "нужно войти заново"; else -> p.googleEmail.ifEmpty { "подключено" } },
                    first = true, onClick = onGoogle)
                MoreRow(Icons.Filled.NotificationsActive, "Уведомления банков",
                    if (hasPushAccess(ctx)) "включено" else "выключено", onClick = onPush)
                MoreRow(Icons.Filled.FileUpload, "Импорт из другого приложения", "из файла xlsx", onClick = onImport)
                MoreRow(Icons.Filled.FileDownload, "Экспорт", "Excel или CSV") { exporting = true }
                MoreRow(Icons.Filled.CurrencyExchange, "Основная валюта", "$base ${symbol(base)}") { pick = true }
            }
            if (exporting) ExportDialog { exporting = false }
            MoreGroup("Приложение") {
                MoreRow(Icons.Filled.Palette, "Внешний вид", "тема: ${Appearance.palette.name}", first = true, onClick = onAppearance)
                // Защита: вход по отпечатку / лицу / PIN-коду телефона
                val ctx2 = androidx.compose.ui.platform.LocalContext.current
                HorizontalDivider(Modifier.padding(start = 52.dp), color = ZC.Divider, thickness = 1.dp)
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Fingerprint, null, tint = C.Gold)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Вход по отпечатку", color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text("или PIN-код телефона", color = C.Dim, fontSize = 12.sp)
                    }
                    Switch(Appearance.lockEnabled, { on ->
                        val ok = androidx.biometric.BiometricManager.from(ctx2).canAuthenticate(
                            androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK or
                                androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL) == androidx.biometric.BiometricManager.BIOMETRIC_SUCCESS
                        if (on && !ok) android.widget.Toast.makeText(ctx2, "Сначала включите блокировку экрана в настройках телефона", android.widget.Toast.LENGTH_LONG).show()
                        else { Appearance.lockEnabled = on; Appearance.save() }
                    }, colors = SwitchDefaults.colors(checkedThumbColor = C.OnAccent, checkedTrackColor = C.Gold))
                }
                val ver = remember { com.kurmashev.moneta.update.Updater.let { "ZENI ${it.currentName(ctx)} · сборка ${it.currentCode(ctx)}" } }
                MoreRow(Icons.Filled.SystemUpdate, "Проверить обновления", ver) { scope.launch { checkUpdate(ctx, manual = true) } }
            }
        }
    }
    if (editName) {
        var v by remember { mutableStateOf(userName) }
        AlertDialog(
            onDismissRequest = { editName = false }, containerColor = C.Sheet,
            title = { Text("Профиль", color = C.Text) },
            text = {
                Column {
                    Text("Имя или псевдоним для приветствия. Хранится на телефоне и в вашей резервной копии.", color = C.Dim, fontSize = 14.sp)
                    Spacer(Modifier.height(10.dp))
                    NameField(v) { v = it }
                }
            },
            confirmButton = {
                TextButton({
                    MonetaApp.instance.prefs.userName = v; userName = MonetaApp.instance.prefs.userName
                    if (userName.isNotBlank()) com.kurmashev.moneta.data.Setup.unskip(com.kurmashev.moneta.data.Setup.PROFILE)
                    editName = false
                }) { Text("Сохранить", color = C.Gold) }
            },
            dismissButton = { TextButton({ editName = false }) { Text("Отмена", color = C.Dim) } }
        )
    }
    if (pick) AlertDialog(
        onDismissRequest = { pick = false }, containerColor = C.Sheet,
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
            onDismissRequest = { confirm = null }, containerColor = C.Sheet,
            title = { Text("Сменить на $nw ${symbol(nw)}?", color = C.Text) },
            text = {
                Text("Итоги и диаграммы будут считаться в новой валюте. Все операции пересчитаются по курсу " +
                    "на день каждой операции (нужен интернет). Суммы в валюте покупки не изменятся. Если курса нет хотя бы " +
                    "на один день, смена отменится и ничего не изменится.", color = C.Dim)
            },
            confirmButton = {
                TextButton({
                    val old = base
                    confirm = null
                    progress = "Пересчёт…"
                    scope.launch {
                        // STAB-CUR-001: валюту меняет сам пересчёт — только если он прошёл целиком
                        val r = BaseCurrency.change(MonetaApp.dao, old, nw) { i, n -> progress = "Пересчёт: $i из $n" }
                        base = MonetaApp.instance.prefs.baseCurrency
                        progress = null
                        baseNote = BaseCurrency.message(r, nw)
                    }
                }) { Text("Пересчитать", color = C.Gold) }
            },
            dismissButton = { TextButton({ confirm = null }) { Text("Отмена", color = C.Dim) } }
        )
    }
    baseNote?.let { t ->
        AlertDialog(onDismissRequest = { baseNote = null }, containerColor = C.Sheet,
            title = { Text("Основная валюта", color = C.Text) },
            text = { Text(t, color = C.Dim) },
            confirmButton = { TextButton({ baseNote = null }) { Text("Понятно", color = C.Gold) } })
    }
    progress?.let { p ->
        AlertDialog(onDismissRequest = {}, containerColor = C.Sheet, confirmButton = {},
            title = { Text("Подождите", color = C.Text) },
            text = { Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(color = C.Gold, modifier = Modifier.size(28.dp)); Spacer(Modifier.width(14.dp)); Text(p, color = C.Text)
            } })
    }
}

/** Группа пунктов «Ещё»: подпись и одна карточка */
@Composable
private fun MoreGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    Text(title.uppercase(), color = C.Dim, fontSize = 12.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.6.sp,
        modifier = Modifier.padding(start = 10.dp, top = 14.dp, bottom = 6.dp))
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(Z.rCard)).background(C.Card), content = content)
}

@Composable
private fun MoreRow(ic: ImageVector, title: String, sub: String, first: Boolean = false, onClick: () -> Unit) {
    if (!first) HorizontalDivider(Modifier.padding(start = 52.dp), color = ZC.Divider, thickness = 1.dp)
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(ic, null, tint = C.Gold)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text(sub, color = C.Dim, fontSize = 12.sp)
        }
        Icon(Icons.Filled.ChevronRight, null, tint = ZC.Inactive, modifier = Modifier.size(20.dp))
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
internal fun FilterMenu(label: String, value: String?, options: List<Pair<String, String>>, onPick: (String?) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        Chip(value ?: "$label ▾", value != null) { open = true }
        DropdownMenu(open, { open = false }) {
            DropdownMenuItem(text = { Text("Все") }, onClick = { onPick(null); open = false })
            options.forEach { (id, name) -> DropdownMenuItem(text = { Text(name) }, onClick = { onPick(id); open = false }) }
        }
    }
}
