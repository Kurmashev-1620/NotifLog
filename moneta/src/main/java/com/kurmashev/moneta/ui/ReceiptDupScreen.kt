package com.kurmashev.moneta.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kurmashev.moneta.MonetaApp
import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.receipt.ReceiptDup
import com.kurmashev.moneta.receipt.ReceiptQueue
import com.kurmashev.moneta.receipt.ReceiptSaver
import kotlinx.coroutines.launch

/**
 * RECEIPT-001 / RECEIPT-005. Центр «Возможные дубликаты».
 * Пары похожих чеков: причина, итог, продавец, дата, сколько операций в учёте, есть ли фото; сравнение фото;
 * выбор нескольких; «Это разные покупки» (решение запоминается, RECEIPT-002); удаление выбранных повторов —
 * только после показа влияния на баланс. Автоматически ничего не удаляется и не объединяется.
 */
@Composable
fun ReceiptDupScreen(onBack: () -> Unit, onOpen: (String) -> Unit) {
    val dao = MonetaApp.dao
    val loaded by remember { dao.receipts() }.collectAsState(null)
    val all = loaded.orEmpty()
    val ops by Store.ops.collectAsState()
    var decisions by remember { mutableStateOf(DupDecisions.all()) }
    // поиск — в фоне (PERF-002); null — чеки ещё читаются или идёт первый поиск
    val src = loaded; val dec = decisions
    val found = rememberInBackground(src, dec) { src?.let { l -> ReceiptDup.pairs(l) { a, b -> DupDecisions.isDifferent(a, b, dec) } } }
    // пара, которую только что решили или чек которой удалили, исчезает сразу, не дожидаясь нового поиска
    val pairs = remember(found, all, decisions) {
        val ids = all.mapTo(HashSet()) { it.id }
        found.orEmpty().filter { it.a.id in ids && it.b.id in ids &&
            (it.key !in decisions || !DupDecisions.isDifferent(it.a, it.b, decisions)) }
    }
    val opsOf = remember(ops) { ops.filter { it.receiptId != null }.groupBy { it.receiptId!! } }
    val sel = remember { mutableStateListOf<String>() }
    var compare by remember { mutableStateOf<ReceiptDup.Pair2?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val ctx = androidx.compose.ui.platform.LocalContext.current

    Column(Modifier.fillMaxSize().background(C.Bg)) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onBack) { Icon(Icons.Filled.ArrowBack, "Назад", tint = C.Text) }
            Text("Возможные дубликаты", color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        }
        if (found == null) { Text("Ищу повторы…", color = C.Dim, fontSize = 14.sp, modifier = Modifier.padding(16.dp)); return@Column }
        if (pairs.isEmpty()) {
            ZeniEmptyState("Повторов не найдено", "Похожие чеки появятся здесь. Пары, отмеченные «разные покупки», больше не показываются, пока чеки не изменятся.")
            return@Column
        }
        // RECEIPT-005: быстро отметить копии, у которых нет операций в учёте (их удаление баланс не меняет)
        val emptyCopies = pairs.flatMap { p ->
            val na = opsOf[p.a.id].orEmpty().size; val nb = opsOf[p.b.id].orEmpty().size
            when { na == 0 && nb > 0 -> listOf(p.a.id); nb == 0 && na > 0 -> listOf(p.b.id); else -> emptyList() }
        }.distinct()
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Text("Пар: ${pairs.size}. Ничего не удаляется само: выберите копии и подтвердите — перед удалением будет видно, как изменится баланс.",
                    color = C.Dim, fontSize = 12.sp)
                if (emptyCopies.isNotEmpty()) Text("Выбрать копии без операций (${emptyCopies.size})", color = C.Gold, fontSize = 13.sp,
                    fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 6.dp).clip(RoundedCornerShape(50))
                        .clickable { sel.clear(); sel.addAll(emptyCopies) }.padding(horizontal = 10.dp, vertical = 6.dp))
            }
            items(pairs, key = { it.key }) { p ->
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(Z.rCard)).background(C.Card)
                    .border(1.dp, if (p.level == ReceiptDup.Level.LIKELY) ZC.Warn.copy(alpha = 0.6f) else ZC.Divider, RoundedCornerShape(Z.rCard))
                    .padding(12.dp)) {
                    Text(if (p.level == ReceiptDup.Level.LIKELY) "Вероятный повтор" else "Возможный повтор",
                        color = if (p.level == ReceiptDup.Level.LIKELY) ZC.Warn else C.Dim, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text(p.reasons.joinToString("; "), color = C.Dim, fontSize = 12.sp)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(p.a, p.b).forEach { r ->
                            val rOps = opsOf[r.id].orEmpty()
                            val checked = r.id in sel
                            Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(if (checked) ZC.Elevated else C.Bg)
                                .border(1.dp, if (checked) C.Gold else ZC.Divider, RoundedCornerShape(12.dp))
                                .clickable { if (checked) sel.remove(r.id) else sel.add(r.id) }.padding(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(checked, { if (it) sel.add(r.id) else sel.remove(r.id) }, Modifier.size(28.dp),
                                        colors = CheckboxDefaults.colors(checkedColor = C.Gold, checkmarkColor = C.OnAccent, uncheckedColor = C.Dim))
                                    Text(r.store.ifBlank { "Чек" }, color = C.Text, fontSize = 14.sp, fontWeight = FontWeight.Medium,
                                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 4.dp))
                                }
                                Text(money(r.total, r.currency), color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, style = Tnum)
                                Text(java.text.SimpleDateFormat("d MMM yyyy, HH:mm", java.util.Locale("ru")).format(java.util.Date(r.date)), color = C.Dim, fontSize = 12.sp)
                                Text(if (rOps.isEmpty()) "операций нет" else "операций: ${rOps.size} · ${money(rOps.sumOf { it.amount }, rOps.first().currency)}",
                                    color = if (rOps.isEmpty()) C.Dim else C.Text, fontSize = 12.sp, style = Tnum)
                                val hasPhoto = java.io.File(r.imagePath).exists() || r.driveFileId != null
                                Text(if (hasPhoto) "фото есть" else "фото нет", color = C.Dim, fontSize = 12.sp)
                                Text("Открыть", color = C.Gold, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp).clickable { onOpen(r.id) })
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                        Text("Сравнить фото", color = C.Gold, fontSize = 13.sp, modifier = Modifier.clip(RoundedCornerShape(50))
                            .clickable { compare = p }.padding(horizontal = 10.dp, vertical = 6.dp))
                        Text("Это разные покупки", color = C.Dim, fontSize = 13.sp, modifier = Modifier.clip(RoundedCornerShape(50))
                            .clickable { DupDecisions.markDifferent(p.a, p.b); decisions = DupDecisions.all() }.padding(horizontal = 10.dp, vertical = 6.dp))
                    }
                }
            }
        }
        if (sel.isNotEmpty()) Column(Modifier.fillMaxWidth().background(C.Bg).navigationBarsPadding()) {
            HorizontalDivider(color = ZC.Divider, thickness = 1.dp)
            Row(Modifier.padding(horizontal = Z.gutter, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ZeniSecondaryButton("Разные покупки", Modifier.weight(1f)) {
                    // все пары, где отмечены оба чека (или хотя бы один) — «разные покупки»
                    pairs.filter { it.a.id in sel || it.b.id in sel }.forEach { DupDecisions.markDifferent(it.a, it.b) }
                    decisions = DupDecisions.all(); sel.clear()
                }
                ZeniSecondaryButton("Удалить (${sel.size})", Modifier.weight(1f), danger = true) { confirmDelete = true }
            }
        }
    }

    compare?.let { p ->
        ZeniSheet({ compare = null }) {
            Text("Сравнение фото", color = C.Text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 8.dp))
            Row(Modifier.heightIn(max = 560.dp).verticalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(p.a, p.b).forEach { r ->
                    Column(Modifier.weight(1f)) {
                        Text("${r.store} · ${money(r.total, r.currency)}", color = C.Dim, fontSize = 12.sp, maxLines = 2)
                        Photo(r, maxHeight = 520.dp, columns = 2)
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        val chosen = all.filter { it.id in sel }
        // влияние на баланс: копии без операций — 0; с операциями — по плану удаления чека
        var noOps = 0; var keepBank = 0
        val change = HashMap<String, Double>()
        chosen.forEach { r ->
            val o = opsOf[r.id].orEmpty()
            val plan = ReceiptSaver.deletePlan(o)
            when {
                o.isEmpty() -> noOps++
                plan.keep != null -> keepBank++
                else -> o.groupBy { it.currency }.forEach { (c, l) -> change[c] = (change[c] ?: 0.0) + l.sumOf { it.amount } }
            }
        }
        val bothOfPair = pairs.count { it.a.id in sel && it.b.id in sel }
        AlertDialog(onDismissRequest = { confirmDelete = false }, containerColor = C.Sheet,
            title = { Text("Удалить ${chosen.size} ${plural(chosen.size, "чек", "чека", "чеков")}?", color = C.Text) },
            text = {
                Text(buildString {
                    if (noOps > 0) append("Без операций: $noOps — баланс не изменится.\n")
                    if (keepBank > 0) append("Подтверждены банком: $keepBank — списание останется одной операцией, баланс не изменится.\n")
                    if (change.isNotEmpty()) append("С операциями: ${chosen.size - noOps - keepBank} — расходы уменьшатся, баланс вырастет на " +
                        change.entries.joinToString { (c, v) -> money(v, c) } + ".\n")
                    if (bothOfPair > 0) append("Внимание: в $bothOfPair ${plural(bothOfPair, "паре", "парах", "парах")} выбраны оба чека — удалятся оба.\n")
                    append("Фото и данные выбранных чеков удаляются; итог и позиции остальных чеков не меняются.")
                }, color = C.Text)
            },
            confirmButton = {
                TextButton({
                    confirmDelete = false
                    val ids = sel.toList(); sel.clear()
                    scope.launch {
                        ids.forEach { ReceiptSaver.delete(it) }
                        android.widget.Toast.makeText(ctx, "Удалено: ${ids.size}", android.widget.Toast.LENGTH_SHORT).show()
                    }
                }) { Text("Удалить", color = C.Expense) }
            },
            dismissButton = { TextButton({ confirmDelete = false }) { Text("Отмена", color = C.Dim) } })
    }
}
