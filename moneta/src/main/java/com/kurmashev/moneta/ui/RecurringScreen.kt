package com.kurmashev.moneta.ui

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kurmashev.moneta.MonetaApp
import com.kurmashev.moneta.data.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** «Записать»: блокировка повторного нажатия, вопрос о курсе. Возвращает действие для кнопки */
@Composable
private fun rememberRecord(): (RecurringEntity) -> Unit {
    val scope = rememberCoroutineScope()
    val busy = remember { mutableSetOf<String>() }
    var ask by remember { mutableStateOf<RateAsk?>(null) }
    ask?.let { a -> RateAskDialog(a) { ask = null } }
    fun go(r: RecurringEntity, rate: Double?) {
        if (!busy.add(r.id)) return
        scope.launch {
            try {
                if (Recurring.record(MonetaApp.dao, r, manualRate = rate) == Recurring.Recorded.NO_RATE)
                    ask = RateAsk(r.currency, MonetaApp.instance.prefs.baseCurrency) { go(r, it) }
            } finally { busy.remove(r.id) }
        }
    }
    return { r -> go(r, null) }
}

private val DF = SimpleDateFormat("d MMMM", Locale("ru"))

/** Регулярные платежи и доходы: аренда, связь, подписки, зарплата */
@Composable
fun RecurringScreen(onBack: () -> Unit) {
    val dao = MonetaApp.dao
    val base = MonetaApp.instance.prefs.baseCurrency
    val scope = rememberCoroutineScope()
    val list by Store.recurring.collectAsState()
    val ops by Store.ops.collectAsState()
    val cats by Store.categories.collectAsState()
    var edit by remember { mutableStateOf<RecurringEntity?>(null) }
    var creating by remember { mutableStateOf<Recurring.Suggestion?>(null) }
    var newOne by remember { mutableStateOf(false) }
    val record = rememberRecord()
    val rates by Store.rates.collectAsState()
    val suggestions = remember(ops, list) { Recurring.suggest(ops, list) }
    val monthly = list.filter { it.type == OpType.EXPENSE }.sumOf { r ->
        val k = if (r.currency == base) 1.0 else (ops.firstOrNull { it.currency == r.currency }?.takeIf { it.amount != 0.0 }?.let { o -> o.amountBase / o.amount }
            ?: Rates.convertLatest(rates, 1.0, r.currency, base) ?: 0.0)   // без курса в «≈» не входит: 100 $ — не 100 ₸
        Recurring.perMonth(r) * k
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().background(C.Header).statusBarsPadding().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onBack) { Icon(Icons.Filled.ArrowBack, "Назад", tint = C.Text) }
                Text("Регулярные платежи", color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            }
            LazyColumn(contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, Z.fabSafe), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (list.isNotEmpty()) item {
                    Text("Обязательные расходы ≈ ${money(monthly, base)} в месяц", color = C.Dim, fontSize = 13.sp)
                }
                items(list, key = { it.id }) { r ->
                    val c = cats.firstOrNull { it.id == r.categoryId }
                    val due = Recurring.due(r)
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Card).clickable { edit = r }.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CatIcon(c?.icon ?: "bills", c?.color ?: 0xFF9AA5A0, 34)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(r.name, color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${Recurring.periodName(r.period)} · ${if (due) "срок сегодня или прошёл" else "следующий ${DF.format(Date(r.nextDate))}"}",
                                    color = if (due) C.Gold else C.Dim, fontSize = 12.sp)
                            }
                            Text((if (r.type == OpType.INCOME) "+" else "−") + money(r.amount, r.currency),
                                color = if (r.type == OpType.INCOME) C.Income else C.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        }
                        if (due) Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button({ record(r) }, colors = ButtonDefaults.buttonColors(containerColor = C.Gold, contentColor = C.OnAccent),
                                shape = RoundedCornerShape(12.dp)) { Text(if (r.type == OpType.INCOME) "Получено — записать" else "Оплачено — записать") }
                            OutlinedButton({ scope.launch { Recurring.skip(dao, r) } }, shape = RoundedCornerShape(12.dp)) { Text("Пропустить", color = C.Text) }
                        }
                    }
                }
                if (suggestions.isNotEmpty()) {
                    item { Text("Похоже на регулярные — по вашей истории", color = C.Dim, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp)) }
                    items(suggestions, key = { "s" + it.name }) { s ->
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.CardHi).clickable { creating = s }.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(s.name, color = C.Text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("≈ ${money(s.amount, s.currency)} каждый месяц, около ${s.day} числа", color = C.Dim, fontSize = 12.sp)
                            }
                            Text("+ добавить", color = C.Gold, fontSize = 13.sp)
                        }
                    }
                }
                if (list.isEmpty() && suggestions.isEmpty()) item {
                    Text("Добавьте аренду, связь, подписки или зарплату. В день платежа придёт напоминание, а записать его можно одним нажатием. " +
                        "Платёж не считается совершённым, пока вы его не подтвердите.", color = C.Dim, fontSize = 13.sp)
                }
            }
        }
        FloatingActionButton({ newOne = true }, containerColor = C.Gold, contentColor = C.OnAccent, shape = RoundedCornerShape(18.dp),
            modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(Z.gutter).size(Z.fab)) { Icon(Icons.Filled.Add, "Добавить") }
    }

    if (newOne) RecurringDialog(null, null) { newOne = false }
    edit?.let { r -> RecurringDialog(r, null) { edit = null } }
    creating?.let { s -> RecurringDialog(null, s) { creating = null } }
}

@Composable
private fun RecurringDialog(r: RecurringEntity?, s: Recurring.Suggestion?, onClose: () -> Unit) {
    val dao = MonetaApp.dao
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val accounts by Store.accounts.collectAsState()
    val cats by Store.categories.collectAsState()
    var name by remember { mutableStateOf(r?.name ?: s?.name ?: "") }
    var type by remember { mutableStateOf(r?.type ?: s?.type ?: OpType.EXPENSE) }
    var amount by remember { mutableStateOf((r?.amount ?: s?.amount)?.let { money(it).replace(" ", "") } ?: "") }
    var accId by remember { mutableStateOf(r?.accountId ?: s?.accountId ?: MonetaApp.instance.prefs.lastAccountId) }
    var catId by remember { mutableStateOf(r?.categoryId ?: s?.categoryId) }
    var period by remember { mutableStateOf(r?.period ?: "month") }
    var next by remember {
        mutableLongStateOf(r?.nextDate ?: Calendar.getInstance().apply {
            if (s != null) { set(Calendar.DAY_OF_MONTH, minOf(s.day, getActualMaximum(Calendar.DAY_OF_MONTH))); if (timeInMillis < System.currentTimeMillis() - 86_400_000) add(Calendar.MONTH, 1) }
            set(Calendar.HOUR_OF_DAY, 12)
        }.timeInMillis)
    }
    var remind by remember { mutableStateOf(r?.remind ?: true) }
    var accMenu by remember { mutableStateOf(false) }
    var catMenu by remember { mutableStateOf(false) }
    var tried by remember { mutableStateOf(false) }      // нажали «Сохранить» — показываем, чего не хватает
    var askDelete by remember { mutableStateOf(false) }
    val acc = accounts.firstOrNull { it.id == accId } ?: accounts.firstOrNull()
    val typeCats = cats.filter { it.type == type && it.parentId == null }
    val cat = typeCats.firstOrNull { it.id == catId } ?: typeCats.firstOrNull { com.kurmashev.moneta.data.IconLook.roleOf(it.icon).let { r -> r == "bills" || r == "home" } } ?: typeCats.firstOrNull()

    AlertDialog(
        onDismissRequest = onClose, containerColor = C.Sheet,
        title = { Text(if (r == null) "Регулярный платёж" else r.name, color = C.Text) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.clip(RoundedCornerShape(12.dp)).background(C.CardHi)) {
                    TypeChip("Расход", type == OpType.EXPENSE) { type = OpType.EXPENSE; catId = null }
                    TypeChip("Доход", type == OpType.INCOME) { type = OpType.INCOME; catId = null }
                }
                BasicField(name, { name = it }, "Название: аренда, Билайн, Netflix…", Modifier.fillMaxWidth())
                if (tried && name.isBlank()) FieldError("Введите название")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BasicField(amount, { amount = it }, "Сумма", Modifier.weight(1f))
                    Text(" ${symbol(acc?.currency ?: "")}", color = C.Text)
                }
                FieldError(FormCheck.amountError(amount, tried))
                if (tried && acc == null) FieldError("Сначала создайте счёт")
                if (tried && cat == null) FieldError("Нет подходящей категории")
                Box {
                    OutlinedButton({ accMenu = true }, Modifier.fillMaxWidth()) { Text("Счёт: ${acc?.name ?: "—"}", color = C.Text); Icon(Icons.Filled.ArrowDropDown, null, tint = C.Dim) }
                    DropdownMenu(accMenu, { accMenu = false }) { accounts.forEach { a -> DropdownMenuItem(text = { Text(a.name) }, onClick = { accId = a.id; accMenu = false }) } }
                }
                Box {
                    OutlinedButton({ catMenu = true }, Modifier.fillMaxWidth()) { Text("Категория: ${cat?.name ?: "—"}", color = C.Text); Icon(Icons.Filled.ArrowDropDown, null, tint = C.Dim) }
                    DropdownMenu(catMenu, { catMenu = false }) { typeCats.forEach { c -> DropdownMenuItem(text = { Text(c.name) }, onClick = { catId = c.id; catMenu = false }) } }
                }
                Row(Modifier.clip(RoundedCornerShape(12.dp)).background(C.CardHi)) {
                    listOf("week" to "Неделя", "month" to "Месяц", "year" to "Год").forEach { (k, l) -> TypeChip(l, period == k) { period = k } }
                }
                OutlinedButton({
                    val c = Calendar.getInstance().apply { timeInMillis = next }
                    DatePickerDialog(ctx, { _, y, m, d -> next = Calendar.getInstance().apply { clear(); set(y, m, d, 12, 0) }.timeInMillis },
                        c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
                }, Modifier.fillMaxWidth()) { Text("Следующий платёж: ${DF.format(Date(next))}", color = C.Text) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Напомнить в этот день", color = C.Text, modifier = Modifier.weight(1f))
                    Switch(remind, { remind = it }, colors = SwitchDefaults.colors(checkedThumbColor = C.OnAccent, checkedTrackColor = C.Gold))
                }
            }
        },
        confirmButton = {
            TextButton({
                tried = true
                val v = evalExpr(amount) ?: return@TextButton
                if (name.isBlank() || v <= 0 || acc == null || cat == null) return@TextButton
                scope.launch {
                    dao.upsertRecurring((r ?: RecurringEntity(name = name.trim(), amount = v, currency = acc.currency, accountId = acc.id,
                        categoryId = cat.id, nextDate = next)).copy(name = name.trim(), type = type, amount = v, currency = acc.currency,
                        accountId = acc.id, categoryId = cat.id, period = period, nextDate = next, remind = remind, updatedAt = System.currentTimeMillis()))
                    onClose()
                }
            }) { Text("Сохранить", color = C.Gold) }
        },
        dismissButton = {
            Row {
                if (r != null) TextButton({ askDelete = true }) {
                    Text("Удалить", color = C.Expense, fontSize = 13.sp)
                }
                TextButton(onClose) { Text("Отмена", color = C.Dim) }
            }
        }
    )
    if (askDelete && r != null) ConfirmDialog("Удалить «${r.name}»?", "Напоминаний больше не будет. Уже записанные операции останутся.",
        "Удалить", onDismiss = { askDelete = false }) {
        scope.launch { dao.upsertRecurring(r.copy(deleted = true, updatedAt = System.currentTimeMillis())); onClose() }
    }
}

/** Плашка на главной: платежи, срок которых наступил */
@Composable
fun DueRecurringBanner(onOpen: () -> Unit) {
    val list by Store.recurring.collectAsState()
    val due = list.filter { Recurring.due(it) }
    if (due.isEmpty()) return
    val dao = MonetaApp.dao
    val scope = rememberCoroutineScope()
    val record = rememberRecord()
    Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp))
        .background(C.Gold.copy(alpha = 0.12f)).padding(12.dp)) {
        Text("Ожидают подтверждения", color = C.Gold, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.clickable(onClick = onOpen))
        due.take(3).forEach { r ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("${r.name} · ${money(r.amount, r.currency)}", color = C.Text, fontSize = 14.sp, modifier = Modifier.weight(1f),
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                // область нажатия — полные 48 dp и промежуток: «Записать» сразу создаёт операцию, промахнуться нельзя
                Text("Записать", color = C.Gold, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { record(r) }
                        .heightIn(min = Z.touch).wrapContentHeight().padding(horizontal = 8.dp))
                Spacer(Modifier.width(12.dp))
                Text("Пропустить", color = C.Dim, fontSize = 13.sp,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { scope.launch { Recurring.skip(dao, r) } }
                        .heightIn(min = Z.touch).wrapContentHeight().padding(horizontal = 8.dp))
            }
        }
        if (due.size > 3) Text("ещё ${due.size - 3}…", color = C.Dim, fontSize = 12.sp, modifier = Modifier.clickable(onClick = onOpen))
    }
}
