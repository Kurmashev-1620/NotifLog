package com.kurmashev.moneta.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kurmashev.moneta.MonetaApp
import com.kurmashev.moneta.data.*
import kotlinx.coroutines.launch

/** Ссылка «Изменить тип» на экране операции / перевода (BANK-003, часть 2) */
@Composable
fun ConvertLink(text: String, onClick: () -> Unit) {
    TextButton(onClick, Modifier.fillMaxWidth().padding(top = 6.dp)) { Text(text, color = C.Gold, fontSize = 14.sp) }
}

@Composable
private fun PreviewBlock(p: OpConvert.Preview, accounts: List<AccountEntity>, base: String) {
    Column(Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(16.dp)).background(C.Card).padding(14.dp)) {
        Text("Что изменится", color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(bottom = 6.dp))
        p.balances.forEach { (id, d) ->
            val a = accounts.firstOrNull { it.id == id }
            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                Text("Остаток · ${a?.name ?: "счёт"}", color = C.Text, fontSize = 14.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(if (kotlin.math.abs(d) < 0.005) "без изменений" else (if (d > 0) "+" else "−") + money(kotlin.math.abs(d), a?.currency ?: base),
                    color = when { kotlin.math.abs(d) < 0.005 -> C.Dim; d > 0 -> C.Income; else -> C.Expense }, fontSize = 14.sp, style = Tnum)
            }
        }
        @Composable fun stat(label: String, d: Double) {
            if (kotlin.math.abs(d) < 0.005) return
            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                Text(label, color = C.Text, fontSize = 14.sp, modifier = Modifier.weight(1f))
                Text((if (d > 0) "+" else "−") + money(kotlin.math.abs(d), base), color = C.Dim, fontSize = 14.sp, style = Tnum)
            }
        }
        stat("Доходы за месяц", p.incomeBase)
        stat("Расходы за месяц", p.expenseBase)
        p.blocked?.let { Text(it, color = C.Expense, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp)) }
    }
}

@Composable
private fun Frame(title: String, sub: String, busy: Boolean, canDo: Boolean, onDismiss: () -> Unit, onDo: () -> Unit,
                  content: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = { if (!busy) onDismiss() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 24.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(C.Bg)
            .verticalScroll(rememberScrollState()).padding(20.dp)) {
            Text(title, color = C.Text, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            Text(sub, color = C.Dim, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp, bottom = 10.dp))
            content()
            Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button({ if (!busy) onDismiss() }, Modifier.weight(1f).height(50.dp), enabled = !busy, shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = C.Sheet, contentColor = C.Text)) { Text("Отмена") }
                Button(onDo, Modifier.weight(1f).height(50.dp), enabled = canDo && !busy, shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = C.Gold, contentColor = C.OnAccent)) { Text("Изменить", fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}

@Composable
private fun CategoryChips(cats: List<CategoryEntity>, type: String, selected: String?, onPick: (CategoryEntity) -> Unit) {
    val list = cats.filter { !it.deleted && it.type == type }.sortedWith(compareBy({ it.parentId != null }, { it.name }))
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        list.forEach { c -> ZeniFilterChip(c.name, c.id == selected) { onPick(c) } }
    }
}

/** Доход → Перевод / Возврат, Расход → Перевод. Ничего не меняется до «Изменить»; всё одной транзакцией */
@Composable
fun ConvertOpDialog(op: OperationEntity, onDismiss: () -> Unit, onDone: () -> Unit) {
    val dao = MonetaApp.dao
    val base = MonetaApp.instance.prefs.baseCurrency
    val accounts by Store.accounts.collectAsState()
    val cats by Store.categories.collectAsState()
    val scope = rememberCoroutineScope()
    val income = op.type == OpType.INCOME
    var mode by remember { mutableStateOf("transfer") }
    var otherId by remember { mutableStateOf<String?>(null) }
    var amountText by remember { mutableStateOf("") }
    var refundCat by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val other = accounts.firstOrNull { it.id == otherId }
    val otherAmount = amountText.replace(',', '.').replace(" ", "").toDoubleOrNull() ?: 0.0
    val preview = if (mode == "refund") OpConvert.previewRefund(op).let { if (refundCat == null && it.blocked == null) it.copy(blocked = "Выберите категорию покупки") else it }
        else other?.let { OpConvert.previewToTransfer(op, it, otherAmount) }
    Frame(if (income) "Это не доход?" else "Это не расход?",
        "Операция ${money(op.amount, op.currency)} · ${dayTitle(op.date)}. Изменится только тип записи, сумма и дата остаются.",
        busy, preview != null && preview.blocked == null, onDismiss, onDo = {
            busy = true
            scope.launch {
                try {
                    if (mode == "refund") OpConvert.toRefund(dao, op, cats.first { it.id == refundCat })
                    else OpConvert.toTransfer(dao, op, other!!, otherAmount)
                    onDone()
                } catch (e: Exception) { error = e.message ?: "Не получилось"; busy = false }
            }
        }) {
        if (income) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ZeniFilterChip("Перевод с моего счёта", mode == "transfer") { mode = "transfer" }
            ZeniFilterChip("Возврат покупки", mode == "refund") { mode = "refund" }
        }
        OpConvert.blockReason(op)?.let { Text(it, color = C.Expense, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp)) }
        if (mode == "transfer") {
            Text(if (income) "С какого счёта пришли деньги" else "На какой счёт ушли деньги", color = C.Dim, fontSize = 12.sp,
                modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                accounts.filter { !it.deleted && it.id != op.accountId }.forEach { a ->
                    ZeniFilterChip("${a.name} · ${a.currency}", a.id == otherId) {
                        otherId = a.id
                        // та же валюта — сумма та же; другая — владелец вводит фактическую сумму сам (не выдумываем)
                        amountText = if (a.currency == op.currency) clean(op.amount).toString() else ""
                    }
                }
            }
            if (other != null) {
                OutlinedTextField(amountText, { amountText = it }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    label = { Text(if (income) "Списано с «${other.name}», ${other.currency}" else "Пришло на «${other.name}», ${other.currency}") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = C.Gold, unfocusedBorderColor = C.CardHi,
                        focusedTextColor = C.Text, unfocusedTextColor = C.Text, cursorColor = C.Gold, focusedLabelColor = C.Gold, unfocusedLabelColor = C.Dim))
                if (other.currency != op.currency && otherAmount > 0)
                    Text("Курс: ${rateLine(op.amount, op.currency, otherAmount, other.currency)}", color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
            }
        } else {
            Text("К какой покупке относится возврат", color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))
            CategoryChips(cats, OpType.EXPENSE, refundCat) { refundCat = it.id }
            Text("Возврат уменьшит расходы этой категории и не будет считаться доходом.", color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
        }
        preview?.let { PreviewBlock(it, accounts, base) }
        error?.let { Text(it, color = C.Expense, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp)) }
    }
}

/** Перевод → Доход / Расход */
@Composable
fun ConvertTransferDialog(tr: TransferEntity, onDismiss: () -> Unit, onDone: () -> Unit) {
    val dao = MonetaApp.dao
    val base = MonetaApp.instance.prefs.baseCurrency
    val accounts by Store.accounts.collectAsState()
    val cats by Store.categories.collectAsState()
    val scope = rememberCoroutineScope()
    val from = accounts.firstOrNull { it.id == tr.fromAccountId }
    val to = accounts.firstOrNull { it.id == tr.toAccountId }
    var type by remember { mutableStateOf(OpType.INCOME) }
    var catId by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val acc = if (type == OpType.INCOME) to else from
    val amount = if (type == OpType.INCOME) tr.toAmount else tr.fromAmount
    var rate by remember(acc?.currency) { mutableStateOf<Double?>(null) }
    LaunchedEffect(acc?.currency) {
        rate = acc?.let { if (it.currency == base) 1.0 else Rates.rate(dao, tr.date, it.currency, base) }
    }
    val preview = OpConvert.previewFromTransfer(tr, type, Math.round(amount * (rate ?: 1.0) * 100) / 100.0).let {
        when {
            it.blocked != null -> it
            acc == null -> it.copy(blocked = "Счёт перевода не найден")
            catId == null -> it.copy(blocked = "Выберите категорию")
            rate == null -> it.copy(blocked = "Нет курса ${acc.currency} → $base на эту дату")
            else -> it
        }
    }
    Frame("Это не перевод?", "Перевод ${money(tr.fromAmount, from?.currency ?: base)} · ${from?.name ?: "—"} → ${to?.name ?: "—"} · ${dayTitle(tr.date)}",
        busy, preview.blocked == null, onDismiss, onDo = {
            busy = true
            scope.launch {
                try { OpConvert.fromTransfer(dao, tr, type, cats.first { it.id == catId }, acc!!, rate!!); onDone() }
                catch (e: Exception) { error = e.message ?: "Не получилось"; busy = false }
            }
        }) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ZeniFilterChip("Доход на «${to?.name ?: "—"}»", type == OpType.INCOME) { type = OpType.INCOME; catId = null }
            ZeniFilterChip("Расход с «${from?.name ?: "—"}»", type == OpType.EXPENSE) { type = OpType.EXPENSE; catId = null }
        }
        Text(if (type == OpType.INCOME) "Списания с «${from?.name ?: "—"}» не было — его остаток вернётся."
            else "На «${to?.name ?: "—"}» деньги не приходили — его остаток уменьшится.", color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
        Text("Категория", color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))
        CategoryChips(cats, type, catId) { catId = it.id }
        PreviewBlock(preview, accounts, base)
        error?.let { Text(it, color = C.Expense, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp)) }
    }
}

/** «1 USD = 474,20 KZT» по фактическим суммам двух сторон */
private fun rateLine(a: Double, ca: String, b: Double, cb: String): String =
    if (a >= b) "1 $cb = ${money(a / b)} $ca" else "1 $ca = ${money(b / a)} $cb"
