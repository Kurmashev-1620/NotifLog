package com.kurmashev.moneta.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kurmashev.moneta.MonetaApp
import com.kurmashev.moneta.data.*
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/*
 * Удаление счёта — защищено от случайного нажатия:
 *  1) предупреждение, 2) подтверждение ползунком, 3) выбор: удалить с историей или сохранить историю,
 *  4) при сохранении истории — куда перевести остаток.
 * Удалённый счёт можно восстановить («Счета» → «Удалённые счета»).
 */
@Composable
fun DeleteAccountFlow(acc: AccountEntity, onCancel: () -> Unit, onDeleted: () -> Unit) {
    val dao = MonetaApp.dao
    val scope = rememberCoroutineScope()
    val ops by Store.ops.collectAsState()
    val transfers by Store.transfers.collectAsState()
    val accounts by Store.accounts.collectAsState()
    val bal by Store.balances.collectAsState()
    val balance = bal[acc.id] ?: 0.0
    val nOps = ops.count { it.accountId == acc.id }
    val nTr = transfers.count { it.fromAccountId == acc.id || it.toAccountId == acc.id }
    var step by remember { mutableIntStateOf(1) }
    var busy by remember { mutableStateOf(false) }

    fun finish(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        scope.launch {
            block()
            dao.upsertAccount(acc.copy(deleted = true, updatedAt = System.currentTimeMillis()))
            onDeleted()
        }
    }

    var askRate by remember { mutableStateOf<RateAsk?>(null) }
    // остаток → выбранный счёт. Без курса не переводим 1:1, а спрашиваем
    fun closeInto(t: AccountEntity, manualRate: Double?) {
        if (busy) return
        scope.launch {
            val rate = manualRate ?: Rates.rate(dao, System.currentTimeMillis(), acc.currency, t.currency)
            if (rate == null) { askRate = RateAsk(acc.currency, t.currency) { closeInto(t, it) }; return@launch }
            finish {
                val amount = kotlin.math.abs(balance)
                val other = Math.round(amount * rate * 100) / 100.0
                val now = System.currentTimeMillis()
                dao.upsertTransfer(
                    if (balance > 0) TransferEntity(fromAccountId = acc.id, toAccountId = t.id, fromAmount = amount,
                        toAmount = other, date = now, comment = "Закрытие счёта «${acc.name}»")
                    else TransferEntity(fromAccountId = t.id, toAccountId = acc.id, fromAmount = other,
                        toAmount = amount, date = now, comment = "Закрытие счёта «${acc.name}»")
                )
            }
        }
    }
    askRate?.let { a -> RateAskDialog(a) { askRate = null } }

    when (step) {
        // ---- 1. Предупреждение ----
        1 -> AlertDialog(
            onDismissRequest = onCancel, containerColor = C.Sheet,
            icon = { Icon(Icons.Filled.Warning, null, tint = C.Expense) },
            title = { Text("Удалить счёт «${acc.name}»?", color = C.Text) },
            text = {
                Column {
                    Warn("Это важное действие. На счёте ${money(balance, acc.currency)}, по нему $nOps операций и $nTr переводов.")
                    Spacer(Modifier.height(8.dp))
                    Text("Дальше нужно будет подтвердить удаление и выбрать, что делать с историей и остатком.",
                        color = C.Dim, fontSize = 13.sp)
                }
            },
            confirmButton = { TextButton({ step = 2 }) { Text("Продолжить", color = C.Expense) } },
            dismissButton = { Button(onCancel, colors = ButtonDefaults.buttonColors(containerColor = C.CardHi, contentColor = C.Text)) { Text("Не удалять") } }
        )
        // ---- 2. Ползунок ----
        2 -> AlertDialog(
            onDismissRequest = onCancel, containerColor = C.Sheet,
            title = { Text("Подтвердите удаление", color = C.Text) },
            text = {
                Column {
                    Text("Проведите ползунок слева направо до конца — так случайно удалить не получится.", color = C.Dim, fontSize = 13.sp)
                    Spacer(Modifier.height(14.dp))
                    SwipeToConfirm("удалить «${acc.name}»") { step = 3 }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onCancel) { Text("Отмена", color = C.Text) } }
        )
        // ---- 3. Что делать с историей ----
        3 -> AlertDialog(
            onDismissRequest = onCancel, containerColor = C.Sheet,
            title = { Text("Что сделать с историей?", color = C.Text) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Choice(
                        "Удалить счёт, историю сохранить",
                        "Все $nOps операций останутся в истории и статистике — они не пропадут из расходов и доходов. " +
                            if (balance != 0.0) "Остаток ${money(balance, acc.currency)} нужно будет перевести на другой счёт — выберете на следующем шаге."
                            else "Остатка на счёте нет.",
                        C.Mint
                    ) { if (balance != 0.0) step = 4 else finish {} }
                    Choice(
                        "Удалить счёт вместе со всей историей",
                        "Удалятся счёт, $nOps операций и $nTr переводов. Они исчезнут из статистики, графиков и Google Таблицы. " +
                            "Подходит, если счёт создавали для пробы.",
                        C.Expense
                    ) {
                        finish {
                            val now = System.currentTimeMillis()
                            dao.deleteOpsOfAccount(acc.id, now); dao.deleteTransfersOfAccount(acc.id, now)
                        }
                    }
                    Text("Ошиблись? Закрытый счёт можно вернуть: «Счета» → «Архив».",
                        color = C.Dim, fontSize = 12.sp)
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onCancel) { Text("Отмена", color = C.Text) } }
        )
        // ---- 4. Куда перевести остаток ----
        else -> {
            val targets = accounts.filter { it.id != acc.id }
            AlertDialog(
                onDismissRequest = onCancel, containerColor = C.Sheet,
                title = { Text("Куда перевести остаток?", color = C.Text) },
                text = {
                    Column {
                        Warn(
                            if (balance > 0) "На счёте ${money(balance, acc.currency)}. Эти деньги будут переведены на выбранный счёт (запишется перевод), затем счёт удалится."
                            else "Счёт в минусе на ${money(-balance, acc.currency)}. Долг будет закрыт переводом с выбранного счёта, затем счёт удалится."
                        )
                        Spacer(Modifier.height(10.dp))
                        if (targets.isEmpty()) Text("Нет других счетов — сначала создайте счёт, куда перевести деньги.", color = C.Expense, fontSize = 13.sp)
                        LazyColumn(Modifier.heightIn(max = 320.dp)) {
                            items(targets, key = { it.id }) { t ->
                                Row(
                                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                                        closeInto(t, null)
                                    }.padding(vertical = 8.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CatIcon(t.icon, t.color, 32)
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(t.name, color = C.Text, fontSize = 15.sp)
                                        Text(money(bal[t.id] ?: 0.0, t.currency), color = C.Dim, fontSize = 12.sp)
                                    }
                                    Icon(Icons.Filled.ChevronRight, null, tint = C.Dim)
                                }
                            }
                        }
                    }
                },
                confirmButton = {},
                dismissButton = { TextButton({ step = 3 }) { Text("Назад", color = C.Text) } }
            )
        }
    }
}

@Composable
private fun Warn(text: String) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(C.Expense.copy(alpha = 0.12f)).padding(10.dp)) {
        Text("⚠", color = C.Expense, fontSize = 15.sp); Spacer(Modifier.width(8.dp))
        Text(text, color = C.Text, fontSize = 13.sp)
    }
}

@Composable
private fun Choice(title: String, desc: String, color: Color, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).border(1.dp, color.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick).padding(12.dp)
    ) {
        Text(title, color = color, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(desc, color = C.Dim, fontSize = 12.sp)
    }
}

/** Ползунок «проведите вправо» */
@Composable
fun SwipeToConfirm(label: String, onDone: () -> Unit) {
    val density = LocalDensity.current
    var width by remember { mutableIntStateOf(0) }
    var x by remember { mutableFloatStateOf(0f) }
    val knob = with(density) { 52.dp.toPx() }
    val max = (width - knob).coerceAtLeast(1f)
    Box(
        Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(28.dp)).background(C.CardHi).onSizeChanged { width = it.width },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(Modifier.fillMaxHeight().width(with(density) { (x + knob).toDp() }).clip(RoundedCornerShape(28.dp))
            .background(C.Expense.copy(alpha = 0.35f)))
        Text("→  $label", color = C.Dim, fontSize = 13.sp, modifier = Modifier.align(Alignment.Center).padding(start = 40.dp))
        Box(
            Modifier.offset { IntOffset(x.roundToInt(), 0) }.padding(2.dp).size(52.dp).clip(CircleShape).background(C.Expense)
                .pointerInput(width) {
                    detectHorizontalDragGestures(
                        onDragEnd = { if (x >= max * 0.95f) onDone() else x = 0f },
                        onDragCancel = { x = 0f }
                    ) { ch, d -> ch.consume(); x = (x + d).coerceIn(0f, max) }
                },
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Filled.ChevronRight, null, tint = Color.White) }
    }
}

/** Удалённые счета: восстановить (вместе с историей, удалённой вместе со счётом) */
@Composable
fun DeletedAccountsDialog(onClose: () -> Unit) {
    val dao = MonetaApp.dao
    val scope = rememberCoroutineScope()
    val list by remember { dao.deletedAccounts() }.collectAsState(emptyList())
    AlertDialog(
        onDismissRequest = onClose, containerColor = C.Sheet,
        title = { Text("Удалённые счета", color = C.Text) },
        text = {
            LazyColumn(Modifier.heightIn(max = 400.dp)) {
                items(list, key = { it.id }) { a ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        CatIcon(a.icon, a.color, 32); Spacer(Modifier.width(10.dp))
                        Text(a.name, color = C.Text, modifier = Modifier.weight(1f))
                        TextButton({ scope.launch { restoreAccount(a) } }) { Text("Восстановить", color = C.Mint) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClose) { Text("Готово", color = C.Gold) } }
    )
}

/** Вернуть закрытый счёт из архива — вместе с историей, удалённой вместе с ним (в пределах минуты до закрытия) */
suspend fun restoreAccount(a: AccountEntity) {
    val dao = MonetaApp.dao
    val now = System.currentTimeMillis()
    dao.restoreOpsOfAccount(a.id, a.updatedAt - 60_000, now)
    dao.restoreTransfersOfAccount(a.id, a.updatedAt - 60_000, now)
    dao.upsertAccount(a.copy(deleted = false, updatedAt = now))
}
