package com.kurmashev.moneta.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kurmashev.moneta.MonetaApp
import com.kurmashev.moneta.data.*
import kotlinx.coroutines.launch

/** Категория за период: итоги по каждой валюте + список операций с фильтром по валюте */
@Composable
fun CategoryScreen(
    categoryId: String, initialType: PeriodType, initialOffset: Int, initialCur: String?, directOnly: Boolean = false,
    onBack: () -> Unit, onEdit: (String) -> Unit,
    onAdd: (type: String, categoryId: String, from: Long, to: Long) -> Unit = { _, _, _, _ -> }
) {
    val dao = MonetaApp.dao
    val base = MonetaApp.instance.prefs.baseCurrency
    var ptype by rememberSaveable { mutableStateOf(initialType) }
    var offset by rememberSaveable { mutableIntStateOf(initialOffset) }
    var cur by rememberSaveable { mutableStateOf(initialCur) }
    var periodVer by remember { mutableIntStateOf(0) }
    val r = remember(ptype, offset, periodVer) { range(ptype, offset) }

    val allOpsInMem by Store.ops.collectAsState()
    var allTime by rememberSaveable { mutableStateOf(false) }
    val ops = remember(allOpsInMem, r, allTime) { if (allTime) allOpsInMem else allOpsInMem.filter { it.date >= r.from && it.date < r.to } }
    val cats by Store.categories.collectAsState()
    val accounts by Store.accounts.collectAsState()
    val cat = cats.firstOrNull { it.id == categoryId }
    val accMap = accounts.associateBy { it.id }
    val list2 = androidx.compose.foundation.lazy.rememberLazyListState()
    val scope = rememberCoroutineScope()
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var tagged by remember { mutableIntStateOf(0) }
    LaunchedEffect(categoryId, allOpsInMem.size) { tagged = TagsToSubs.pending(dao, categoryId) }

    val root = rootMap(cats)
    // корневая категория — со всеми подкатегориями; подкатегория — только свои операции
    val isSub = directOnly || cat?.parentId != null
    val catOps = ops.filter { it.type == cat?.type && (if (isSub) it.categoryId == categoryId else (root[it.categoryId] ?: it.categoryId) == categoryId) }
    val catMap = cats.associateBy { it.id }
    val children = cats.filter { it.parentId == categoryId }
    val perCur = catOps.groupBy { it.currency }.mapValues { e -> e.value.sumOf { it.amount } }
    val totalBase = catOps.sumOf { it.amountBase }
    val present = perCur.keys.sortedBy { if (it == base) "" else it }
    val filter = cur
    val list = if (filter == null) catOps else catOps.filter { it.currency == filter }
    var byAmount by rememberSaveable { mutableStateOf(false) }
    val days = list.groupBy { startOfDay(it.date) }.toSortedMap(compareByDescending { it })

    Box(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                .background(C.Header).statusBarsPadding().padding(bottom = 16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onBack) { Icon(Icons.Filled.ArrowBack, "Назад", tint = C.Text) }
                if (cat != null) CatIcon(cat.icon, cat.color, 34)
                Spacer(Modifier.width(10.dp))
                Text((cat?.let { fullName(it, cats) } ?: "") + if (directOnly) " · Без подкатегории" else "", color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            }
            Text(
                money(if (filter == null) totalBase else perCur[filter] ?: 0.0, filter ?: base),
                color = C.Text, fontSize = 30.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            // Сколько потрачено в каждой валюте
            if (present.size > 1 || present.any { it != base }) Text(
                present.joinToString("  ·  ") { money(perCur[it] ?: 0.0, it) },
                color = C.Text.copy(alpha = 0.8f), fontSize = 14.sp,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
        // Разбивка по подкатегориям
        if (!directOnly && children.isNotEmpty() && list.isNotEmpty()) {
            val byChild = list.groupBy { it.categoryId }.mapValues { e -> e.value.sumOf { if (filter == null) it.amountBase else it.amount } }
                .entries.sortedByDescending { it.value }
            Text(
                byChild.joinToString("  ·  ") { (id, s) -> "${if (id == categoryId) "без уточнения" else catMap[id]?.name ?: "?"} ${moneyShort(s, filter ?: base)}" },
                color = C.Dim, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
        Column(Modifier.padding(top = 8.dp)) {
            PeriodTabs(ptype) { allTime = false; ptype = it; offset = 0 }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton({ allTime = !allTime }) { Text(if (allTime) "Вернуться к периоду" else "За всё время") }
                TextButton({ byAmount = !byAmount }) { Text(if (byAmount) "По сумме ↓" else "По дате ↓") }
                Text("Записей: ${list.size}", color = C.Dim)
            }
            if (allTime) Text("За всё время", modifier = Modifier.padding(horizontal = 12.dp))
            else if (ptype == PeriodType.PERIOD) Column(Modifier.padding(horizontal = 12.dp)) { PeriodRangeBar { periodVer++ } }
            else PeriodArrows(r.label, offset) { offset = it }
            if (present.size > 1 || present.any { it != base })
                CurrencyChips(present, filter, base, Modifier.padding(horizontal = 12.dp)) { cur = it }
        }
        if (list.isEmpty()) {
            Empty("Нет операций", "За этот период в категории ничего нет")
            return@Column
        }
        // нижний отступ — чтобы «+» не закрывал суммы последних операций
        LazyColumn(state = list2, contentPadding = PaddingValues(12.dp, 12.dp, 12.dp, Z.fabSafe)) {
            // уже сохранённые операции с тегами (#Проезд) раскладываются по подкатегориям только по команде владельца
            if (tagged > 0 && cat != null && cat.parentId == null) item(key = "tags") {
                Row(Modifier.fillMaxWidth().padding(bottom = 6.dp).clip(RoundedCornerShape(14.dp)).background(C.Card).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text("$tagged ${plural(tagged, "операция", "операции", "операций")} с тегами (#…) — разложить по подкатегориям «${cat.name}»?",
                        color = C.Text, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    TextButton({ scope.launch {
                        val n = TagsToSubs.run(dao, cat.id); tagged = 0
                        android.widget.Toast.makeText(ctx, "Перенесено в подкатегории: $n", android.widget.Toast.LENGTH_LONG).show()
                    } }) { Text("Разложить", color = C.Gold) }
                }
            }
            val groups = if (byAmount) mapOf(0L to list.sortedByDescending { if (filter == null) it.amountBase else it.amount }) else days
            groups.forEach { (day, l) ->
                if (!byAmount) item(key = "d$day") {
                    Text(dayTitle(day), color = C.Dim, fontSize = 14.sp,
                        modifier = Modifier.padding(top = 10.dp, bottom = 4.dp, start = 4.dp))
                }
                items(l, key = { it.id }) { o ->
                    // тег не дублируется, если операция уже в подкатегории с тем же названием
                    val inSub = catMap[o.categoryId]?.takeIf { it.parentId != null }?.name
                    val sub = listOfNotNull(
                        if (byAmount) dayTitle(startOfDay(o.date)) else null, o.comment.ifBlank { null }, o.tags.ifBlank { null }?.takeIf { !it.trim('#', ' ').equals(inSub, true) }?.let { "#$it" },
                        accMap[o.accountId]?.name
                    ).joinToString(" · ")
                    OpRow(o, catMap[o.categoryId] ?: cat, sub) { onEdit(o.id) }
                }
            }
        }
    }
    // ZENI-006: «+» прямо в категории — новая операция сразу в ней (и в подкатегории, если открыта она)
    if (cat != null) androidx.compose.animation.AnimatedVisibility(list2.fabVisible(), enter = FabIn, exit = FabOut,
        modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(Z.gutter)) {
        FloatingActionButton(
            { onAdd(cat.type, cat.id, if (allTime) 0L else r.from, if (allTime) System.currentTimeMillis() + 1 else r.to) }, containerColor = C.Gold, contentColor = C.OnAccent, shape = RoundedCornerShape(18.dp),
            modifier = Modifier.size(Z.fab)
        ) { Icon(Icons.Filled.Add, "Добавить в «${cat.name}»") }
    }
    }
}
