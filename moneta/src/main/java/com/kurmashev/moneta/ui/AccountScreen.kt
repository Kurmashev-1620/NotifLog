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
    onAdd: (accountId: String) -> Unit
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

    // история: операции и переводы этого счёта, по дням
    val rows = remember(ops, transfers, accountId) {
        (ops.filter { it.accountId == accountId }.map { it.date to (it as Any) } +
            transfers.filter { it.fromAccountId == accountId || it.toAccountId == accountId }.map { it.date to (it as Any) })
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
                    if (acc != null && !acc.deleted) IconButton({ edit = true }) { Icon(Icons.Filled.Edit, "Изменить счёт", tint = C.Text) }
                }
                if (acc != null) {
                    val b = bal[acc.id] ?: 0.0
                    Text(money(b, acc.currency), color = if (b < 0) C.Expense else C.Text, fontSize = 30.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                    Text(if (acc.deleted) "Счёт закрыт — история сохранена" else "${rows.size} записей",
                        color = C.Dim, fontSize = 13.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                }
            }
            if (rows.isEmpty()) { Empty("Нет операций", "По этому счёту пока ничего нет"); return@Column }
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
        if (acc != null && !acc.deleted) FloatingActionButton(
            { onAdd(acc.id) }, containerColor = C.Gold, contentColor = C.OnAccent, shape = RoundedCornerShape(20.dp),
            modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(20.dp)
        ) { Icon(Icons.Filled.Add, "Операция по счёту «${acc.name}»") }
    }
    if (edit && acc != null) AccountDialog(acc, base) { edit = false }
}
