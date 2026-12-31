package com.kurmashev.moneta.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
    categoryId: String, initialType: PeriodType, initialOffset: Int, initialCur: String?,
    onBack: () -> Unit, onEdit: (String) -> Unit,
    onAdd: (type: String, categoryId: String, from: Long, to: Long) -> Unit = { _, _, _, _ -> },
    /** UI-010: только операции, записанные прямо в категорию («Без подкатегории») */
    direct: Boolean = false,
    onRepeat: ((String) -> Unit)? = null
) {
    val dao = MonetaApp.dao
    val base = MonetaApp.instance.prefs.baseCurrency
    var ptype by rememberSaveable { mutableStateOf(initialType) }
    var offset by rememberSaveable { mutableIntStateOf(initialOffset) }
    var cur by rememberSaveable { mutableStateOf(initialCur) }
    var periodVer by remember { mutableIntStateOf(0) }
    var byAmount by rememberSaveable { mutableStateOf(false) }   // UI-010: сортировка по сумме вместо даты
    val r = remember(ptype, offset, periodVer) { range(ptype, offset) }

    val allOpsInMem by Store.ops.collectAsState()
    val ops = remember(allOpsInMem, r) { allOpsInMem.filter { it.date >= r.from && it.date < r.to } }
    val cats by Store.categories.collectAsState()
    val accounts by Store.accounts.collectAsState()
    val cat = cats.firstOrNull { it.id == categoryId }
    val accMap = accounts.associateBy { it.id }
    val list2 = androidx.compose.foundation.lazy.rememberLazyListState()
    val scope = rememberCoroutineScope()
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var tagged by remember { mutableIntStateOf(0) }
    LaunchedEffect(categoryId, allOpsInMem.size) { tagged = TagsToSubs.pending(dao, categoryId) }

    val root = remember(cats) { rootMap(cats) }
    // корневая категория — со всеми подкатегориями; подкатегория — только свои операции
    val isSub = cat?.parentId != null
    val catOps = remember(ops, root, isSub, direct, categoryId) {
        ops.filter { if (isSub || direct) it.categoryId == categoryId else (root[it.categoryId] ?: it.categoryId) == categoryId }
    }
    val catMap = remember(cats) { cats.associateBy { it.id } }
    val children = cats.filter { it.parentId == categoryId }
    val perCur = remember(catOps) { catOps.groupBy { it.currency }.mapValues { e -> e.value.sumOf { it.amount } } }
    val totalBase = remember(catOps) { catOps.sumOf { it.amountBase } }
    val present = perCur.keys.sortedBy { if (it == base) "" else it }
    val filter = cur?.takeIf { it in present }
    val list = remember(catOps, filter) { if (filter == null) catOps else catOps.filter { it.currency == filter } }
    val days = remember(list) { list.groupBy { startOfDay(it.date) }.toSortedMap(compareByDescending { it }) }
    val bySum = remember(list, filter, byAmount) {
        if (byAmount) list.sortedByDescending { kotlin.math.abs(if (filter == null) it.amountBase else it.amount) } else emptyList()
    }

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
                Text((cat?.let { fullName(it, cats) } ?: "") + if (direct) " · без подкатегории" else "", color = C.Text, fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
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
        if (!direct && children.isNotEmpty() && catOps.isNotEmpty()) {
            val byChild = catOps.groupBy { it.categoryId }.mapValues { e -> e.value.sumOf { it.amountBase } }
                .entries.sortedByDescending { it.value }
            Text(
                byChild.joinToString("  ·  ") { (id, s) -> "${if (id == categoryId) "без уточнения" else catMap[id]?.name ?: "?"} ${moneyShort(s, base)}" },
                color = C.Dim, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
        Column(Modifier.padding(top = 8.dp)) {
            PeriodTabs(ptype) { ptype = it; offset = 0 }
            if (ptype == PeriodType.PERIOD) Column(Modifier.padding(horizontal = 12.dp)) { PeriodRangeBar { periodVer++ } }
            else PeriodArrows(r.label, offset) { offset = it }
            if (present.size > 1 || present.any { it != base })
                CurrencyChips(present, filter, base, Modifier.padding(horizontal = 12.dp)) { cur = it }
            // UI-010: количество операций и сортировка
            if (list.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${list.size} ${plural(list.size, "операция", "операции", "операций")}", color = C.Dim, fontSize = 13.sp, modifier = Modifier.weight(1f))
                // один источник — byAmount: выбор меняется сразу, без перетекания цвета, пульсации и «отскока» нажатия;
                // список сразу встаёт в начало (у режимов разные ключи, поэтому LazyColumn не прыгает к старой строке)
                SortToggle(byAmount) { v -> if (byAmount != v) { byAmount = v; scope.launch { list2.scrollToItem(0) } } }
            }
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
            fun subtitle(o: OperationEntity): String {
                // тег не дублируется, если операция уже в подкатегории с тем же названием
                val inSub = catMap[o.categoryId]?.takeIf { it.parentId != null }?.name
                return listOfNotNull(
                    o.comment.ifBlank { null }, com.kurmashev.moneta.push.Fx.strip(o.tags).ifBlank { null }?.takeIf { !it.trim('#', ' ').equals(inSub, true) }?.let { "#$it" },
                    com.kurmashev.moneta.push.Fx.parse(o.tags)?.let { money(it.amount, it.currency) },
                    accMap[o.accountId]?.name
                ).joinToString(" · ")
            }
            if (byAmount) {
                // по сумме: от крупной к мелкой (без фильтра валюты — в основной валюте), с датой в подписи
                items(bySum, key = { "a${it.id}" }, contentType = { "op" }) { o ->   // свои ключи: режимы не «узнают» друг в друге первую строку
                    OpRow(o, catMap[o.categoryId] ?: cat, dayTitle(startOfDay(o.date)) + " · " + subtitle(o), onRepeat) { onEdit(o.id) }
                }
            } else days.forEach { (day, l) ->
                item(key = "d$day", contentType = "day") {
                    Text(dayTitle(day), color = C.Dim, fontSize = 14.sp,
                        modifier = Modifier.padding(top = 10.dp, bottom = 4.dp, start = 4.dp))
                }
                items(l, key = { it.id }, contentType = { "op" }) { o ->
                    OpRow(o, catMap[o.categoryId] ?: cat, subtitle(o), onRepeat) { onEdit(o.id) }
                }
            }
        }
    }
    // ZENI-006: «+» прямо в категории — новая операция сразу в ней (и в подкатегории, если открыта она)
    if (cat != null) FabSlot(list2, Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(Z.gutter)) {
        FloatingActionButton(
            { onAdd(cat.type, cat.id, r.from, r.to) }, containerColor = C.Gold, contentColor = C.OnAccent, shape = RoundedCornerShape(18.dp),
            modifier = Modifier.size(Z.fab)
        ) { Icon(Icons.Filled.Add, "Добавить в «${cat.name}»") }
    }
    }
}

/** UI-010: «По дате / По сумме». Подсветка, цвет и жирность текста берутся из одного значения и меняются в одном кадре —
 *  без анимации цвета, ripple и масштаба нажатия, чтобы выбор не «мигал» между кнопками. */
@Composable
private fun SortToggle(byAmount: Boolean, onSelect: (Boolean) -> Unit) {
    val view = androidx.compose.ui.platform.LocalView.current
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(false to "По дате", true to "По сумме").forEach { (v, label) ->
            val sel = v == byAmount
            Box(
                Modifier.heightIn(min = 34.dp).clip(RoundedCornerShape(50)).background(if (sel) C.Gold else ZC.Elevated)
                    .clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) {
                        if (!sel) { Haptic.tick(view); onSelect(v) }
                    }
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) { Text(label, color = if (sel) C.OnAccent else C.Text, fontSize = 13.sp,
                fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1) }
        }
    }
}
