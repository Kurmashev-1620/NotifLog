package com.kurmashev.moneta.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kurmashev.moneta.MonetaApp
import com.kurmashev.moneta.data.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val DM = SimpleDateFormat("d MMM", Locale("ru"))
private val MY = SimpleDateFormat("LLL yyyy", Locale("ru"))

fun flagOf(t: TripEntity) = COUNTRIES.firstOrNull { it.name == t.country }?.flag ?: "✈"
fun tripDays(t: TripEntity) = (((t.end ?: System.currentTimeMillis()) - startOfDay(t.start)) / 86_400_000L).toInt() + 1

/*
 * Режим путешествия. Включили → выбрали страну → создаются счета в местной валюте (наличные, карта) →
 * все траты, пока поездка идёт, помечаются ею. В конце — сколько стоила поездка.
 */
@Composable
fun TripScreen(onBack: () -> Unit, onEdit: (String) -> Unit) {
    val dao = MonetaApp.dao
    val prefs = MonetaApp.instance.prefs
    val trips by Store.trips.collectAsState()
    val ops by Store.ops.collectAsState()
    var activeId by remember { mutableStateOf(prefs.activeTripId) }
    var openId by remember { mutableStateOf<String?>(null) }
    var starting by remember { mutableStateOf(false) }
    val active = trips.firstOrNull { it.id == activeId && it.end == null }
    val shown = trips.firstOrNull { it.id == (openId ?: active?.id) }

    if (shown != null) {
        TripDetail(shown, ops.filter { it.tripId == shown.id }, isActive = shown.id == active?.id,
            onBack = { if (openId != null) openId = null else onBack() }, onEdit = onEdit,
            onEnded = { activeId = ""; openId = null }, showBackToList = openId != null)
        return
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)).background(C.Header)
                .statusBarsPadding().padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onBack) { Icon(Icons.Filled.ArrowBack, "Назад", tint = C.Text) }
            Text("Путешествия", color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        }
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(C.Card).padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("✈", fontSize = 44.sp)
                    Text("Режим путешествия", color = C.Text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Text("Выберите страну — Moneta создаст счета в местной валюте, траты будут сразу в ней, " +
                        "а в конце покажет, сколько стоила поездка.", color = C.Dim, fontSize = 14.sp, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(12.dp))
                    Button({ starting = true }, colors = ButtonDefaults.buttonColors(containerColor = C.Gold, contentColor = C.OnAccent),
                        shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth().height(52.dp)) {
                        Text("Начать путешествие", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            val past = trips.filter { it.end != null }
            if (past.isNotEmpty()) item { Text("Прошлые поездки", color = C.Dim, fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp)) }
            items(past, key = { it.id }) { t ->
                val spent = ops.filter { it.tripId == t.id && it.type == OpType.EXPENSE }.sumOf { it.amountBase }
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Card).clickable { openId = t.id }.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(flagOf(t), fontSize = 28.sp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(t.name, color = C.Text, fontSize = 16.sp)
                        Text("${DM.format(Date(t.start))} – ${DM.format(Date(t.end!!))} · ${tripDays(t)} дн.", color = C.Dim, fontSize = 12.sp)
                    }
                    Text(money(spent, prefs.baseCurrency), color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
    if (starting) StartTripDialog(onClose = { starting = false }) { id -> activeId = id; starting = false }
}

@Composable
private fun TripDetail(
    t: TripEntity, ops: List<OperationEntity>, isActive: Boolean, showBackToList: Boolean,
    onBack: () -> Unit, onEdit: (String) -> Unit, onEnded: () -> Unit
) {
    val dao = MonetaApp.dao
    val prefs = MonetaApp.instance.prefs
    val base = prefs.baseCurrency
    val scope = rememberCoroutineScope()
    val cats by Store.categories.collectAsState()
    val accounts by Store.accounts.collectAsState()
    var confirmEnd by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var budgetEdit by remember { mutableStateOf(false) }
    val budgets by Store.budgets.collectAsState()
    val rates by Store.rates.collectAsState()
    val tb = budgets.firstOrNull { it.tripId == t.id && it.categoryId == null }
    val tbSpent = tb?.let { Budgets.spent(it, ops, cats, rates, base) }
    val exp = ops.filter { it.type == OpType.EXPENSE }
    val total = exp.sumOf { it.amountBase }
    val local = exp.filter { it.currency == t.currency }.sumOf { it.amount }
    val days = tripDays(t)
    val root = rootMap(cats)
    val catMap = cats.associateBy { it.id }
    val byCat = exp.groupBy { root[it.categoryId] ?: it.categoryId }.mapValues { e -> e.value.sumOf { it.amountBase } }
        .entries.sortedByDescending { it.value }
    val accMap = accounts.associateBy { it.id }

    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)).background(C.Header)
                .statusBarsPadding().padding(bottom = 16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onBack) { Icon(Icons.Filled.ArrowBack, "Назад", tint = C.Text) }
                Text("${flagOf(t)}  ${t.name}", color = C.Text, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            }
            Text(money(total, base), color = C.Text, fontSize = 32.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            Text(
                listOfNotNull(
                    if (local > 0 && t.currency != base) money(local, t.currency) else null,
                    "${if (isActive) "день" else "дней:"} $days",
                    if (days > 0 && total > 0) "в день ≈ ${moneyShort(total / days, base)}" else null
                ).joinToString("  ·  "),
                color = C.Text.copy(alpha = 0.8f), fontSize = 14.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center
            )
        }
        LazyColumn(contentPadding = PaddingValues(12.dp, 12.dp, 12.dp, 24.dp)) {
            if (isActive) item {
                OutlinedButton({ confirmEnd = true }, Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                    Icon(Icons.Filled.FlightLand, null, tint = C.Gold); Spacer(Modifier.width(8.dp))
                    Text("Завершить поездку", color = C.Text)
                }
            }
            item {
                Column(Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(16.dp)).background(C.Card)
                    .clickable { budgetEdit = true }.padding(14.dp)) {
                    if (tb == null) Text("+ Бюджет поездки (в ${symbol(t.currency)})", color = C.Mint)
                    else {
                        Row {
                            Text("Бюджет поездки", color = C.Text, modifier = Modifier.weight(1f))
                            Text("${money(tbSpent!!, tb.currency)} из ${moneyShort(tb.amount, tb.currency)}", color = C.Text, fontSize = 14.sp)
                        }
                        Spacer(Modifier.height(8.dp))
                        BudgetBar(tbSpent!! / tb.amount)
                        Spacer(Modifier.height(4.dp))
                        val left = tb.amount - tbSpent
                        Text(if (left >= 0) "осталось ${money(left, tb.currency)}" else "превышен на ${money(-left, tb.currency)}",
                            color = if (left >= 0) C.Dim else C.Expense, fontSize = 12.sp)
                    }
                }
            }
            if (byCat.isNotEmpty()) item { Text("По категориям", color = C.Dim, fontSize = 14.sp, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)) }
            items(byCat, key = { "c" + it.key }) { (id, s) ->
                val c = catMap[id]
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    CatIcon(c?.icon ?: "other", c?.color ?: 0xFF9AA5A0, 32)
                    Spacer(Modifier.width(10.dp))
                    Text(c?.name ?: "—", color = C.Text, modifier = Modifier.weight(1f))
                    Text("${if (total > 0) Math.round(s / total * 100) else 0}%", color = C.Dim, fontSize = 13.sp)
                    Spacer(Modifier.width(10.dp))
                    Text(money(s, base), color = C.Text)
                }
            }
            item { Text(if (ops.isEmpty()) "Трат пока нет — нажмите «+» на главной" else "Операции", color = C.Dim, fontSize = 14.sp,
                modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)) }
            items(ops, key = { it.id }) { o ->
                OpRow(o, catMap[o.categoryId], listOfNotNull(accMap[o.accountId]?.name, o.comment.ifBlank { null }).joinToString(" · ")) { onEdit(o.id) }
            }
            if (!isActive) item {
                TextButton({ confirmDelete = true }, Modifier.padding(top = 12.dp)) { Text("Удалить поездку", color = C.Expense) }
            }
        }
    }

    if (budgetEdit) BudgetDialog("Бюджет: ${t.name}", tb, t.currency, ops.filter { it.type == OpType.EXPENSE && it.currency == t.currency }.sumOf { it.amount },
        onClose = { budgetEdit = false }) { v -> BudgetEntity(tripId = t.id, amount = v, currency = t.currency) }
    if (confirmEnd) AlertDialog(
        onDismissRequest = { confirmEnd = false }, containerColor = C.Card,
        title = { Text("Завершить «${t.name}»?", color = C.Text) },
        text = { Text("Новые траты больше не будут относиться к поездке. Итог сохранится в «Прошлых поездках».", color = C.Dim) },
        confirmButton = {
            TextButton({
                scope.launch {
                    dao.upsertTrip(t.copy(end = System.currentTimeMillis(), updatedAt = System.currentTimeMillis()))
                    prefs.activeTripId = ""
                    if (prefs.homeAccountId.isNotEmpty()) prefs.lastAccountId = prefs.homeAccountId
                    confirmEnd = false; onEnded()
                }
            }) { Text("Завершить", color = C.Gold) }
        },
        dismissButton = { TextButton({ confirmEnd = false }) { Text("Отмена", color = C.Dim) } }
    )
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false }, containerColor = C.Card,
        title = { Text("Удалить поездку?", color = C.Text) },
        text = { Text("Сами траты останутся в истории, пропадёт только пометка поездки.", color = C.Dim) },
        confirmButton = {
            TextButton({
                scope.launch {
                    dao.detachTrip(t.id)
                    dao.upsertTrip(t.copy(deleted = true, updatedAt = System.currentTimeMillis()))
                    confirmDelete = false; onEnded()
                }
            }) { Text("Удалить", color = C.Expense) }
        },
        dismissButton = { TextButton({ confirmDelete = false }) { Text("Отмена", color = C.Dim) } }
    )
}

/** Начало поездки: страна → название и счета в местной валюте */
@Composable
private fun StartTripDialog(onClose: () -> Unit, onStarted: (String) -> Unit) {
    val ctx = LocalContext.current
    val dao = MonetaApp.dao
    val prefs = MonetaApp.instance.prefs
    val scope = rememberCoroutineScope()
    val accounts by Store.accounts.collectAsState()
    var country by remember { mutableStateOf<Country?>(null) }
    var other by remember { mutableStateOf(false) }
    var otherName by remember { mutableStateOf("") }
    var otherCur by remember { mutableStateOf("USD") }
    var curMenu by remember { mutableStateOf(false) }

    var name by remember { mutableStateOf("") }
    var wantCash by remember { mutableStateOf(true) }
    var cashName by remember { mutableStateOf("") }
    var wantCard by remember { mutableStateOf(false) }
    var cardName by remember { mutableStateOf("") }
    var wantCats by remember { mutableStateOf(true) }
    val cats by Store.categories.collectAsState()
    val missingCats = TRAVEL_CATEGORIES.filter { tc ->
        val names = tc[3].split('|')
        cats.none { it.type == OpType.EXPENSE && names.any { n -> it.name.trim().equals(n, true) } }
    }

    fun choose(c: Country) {
        country = c
        val month = MY.format(Date())
        name = "${c.name}, $month"
        val sym = symbol(c.currency)
        cashName = "Наличные $sym"; cardName = "Карта ${c.currency}"
        wantCash = accounts.none { it.currency == c.currency && it.icon == "wallet" }
    }

    AlertDialog(
        onDismissRequest = onClose, containerColor = C.Card,
        title = { Text(if (country == null) "Куда едем?" else "${country!!.flag} ${country!!.name}", color = C.Text) },
        text = {
            val c = country
            if (c == null) {
                if (!other) LazyColumn(Modifier.heightIn(max = 440.dp)) {
                    items(COUNTRIES) { k ->
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { choose(k) }.padding(vertical = 10.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Text(k.flag, fontSize = 24.sp); Spacer(Modifier.width(12.dp))
                            Text(k.name, color = C.Text, modifier = Modifier.weight(1f))
                            Text("${symbol(k.currency)} ${k.currency}", color = C.Dim, fontSize = 13.sp)
                        }
                    }
                    item {
                        Text("Другая страна…", color = C.Mint, modifier = Modifier.fillMaxWidth().clickable { other = true }.padding(12.dp))
                    }
                } else Column {
                    BasicField(otherName, { otherName = it }, "Страна", Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    Box {
                        OutlinedButton({ curMenu = true }) { Text("Валюта: $otherCur ${symbol(otherCur)}", color = C.Text) }
                        DropdownMenu(curMenu, { curMenu = false }) {
                            CURRENCIES.forEach { k -> DropdownMenuItem(text = { Text("${k.code} ${k.symbol} · ${k.name}") },
                                onClick = { otherCur = k.code; curMenu = false }) }
                        }
                    }
                }
            } else Column {
                BasicField(name, { name = it }, "Название поездки", Modifier.fillMaxWidth())
                Spacer(Modifier.height(12.dp))
                Text("Счета в ${symbol(c.currency)} ${c.currency}", color = C.Dim, fontSize = 13.sp)
                accounts.filter { it.currency == c.currency }.forEach { a ->
                    Text("✓ уже есть: ${a.name}", color = C.Mint, fontSize = 14.sp, modifier = Modifier.padding(vertical = 4.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(wantCash, { wantCash = it }, colors = CheckboxDefaults.colors(checkedColor = C.Mint))
                    BasicField(cashName, { cashName = it }, "Наличные", Modifier.weight(1f))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(wantCard, { wantCard = it }, colors = CheckboxDefaults.colors(checkedColor = C.Mint))
                    BasicField(cardName, { cardName = it }, "Карта (дебетовая / кредитная)", Modifier.weight(1f))
                }
                if (missingCats.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                    Checkbox(wantCats, { wantCats = it }, colors = CheckboxDefaults.colors(checkedColor = C.Mint))
                    Text("Добавить категории для поездки: ${missingCats.joinToString { it[0] }}", color = C.Text, fontSize = 13.sp)
                }
                Text("Названия можно поменять. Траты, записанные в поездке, попадут в её итог; " +
                    "по умолчанию будет выбран счёт в местной валюте.", color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
            }
        },
        confirmButton = {
            when {
                country == null && other -> TextButton({
                    if (otherName.isBlank()) return@TextButton
                    choose(Country(otherName.trim(), "✈", otherCur))
                }) { Text("Дальше", color = C.Gold) }
                country != null -> TextButton({
                    val c = country!!
                    scope.launch {
                        var main: AccountEntity? = null
                        if (wantCash && cashName.isNotBlank()) {
                            val a = AccountEntity(name = cashName.trim(), currency = c.currency, icon = "wallet")
                            dao.upsertAccount(a); main = a
                        }
                        if (wantCard && cardName.isNotBlank()) {
                            val a = AccountEntity(name = cardName.trim(), currency = c.currency, icon = "card")
                            dao.upsertAccount(a); if (main == null) main = a
                        }
                        main = main ?: accounts.firstOrNull { it.currency == c.currency }
                        if (wantCats) missingCats.forEachIndexed { i, tc ->
                            dao.upsertCategory(CategoryEntity(name = tc[0], type = OpType.EXPENSE, icon = tc[1],
                                color = 0xFF000000 or tc[2].toLong(16), sort = 900 + i))
                        }
                        val t = TripEntity(name = name.trim().ifEmpty { c.name }, country = c.name, currency = c.currency,
                            start = System.currentTimeMillis())
                        dao.upsertTrip(t)
                        prefs.homeAccountId = prefs.lastAccountId
                        if (main != null) prefs.lastAccountId = main.id
                        prefs.activeTripId = t.id
                        try { Rates.refreshToday(dao) } catch (_: Exception) {}
                        Toast.makeText(ctx, "Хорошей поездки! ${COUNTRIES.firstOrNull { it.name == c.name }?.flag ?: "✈"}", Toast.LENGTH_SHORT).show()
                        onStarted(t.id)
                    }
                }) { Text("Поехали!", color = C.Gold) }
            }
        },
        dismissButton = {
            TextButton({ if (country != null) country = null else if (other) other = false else onClose() }) {
                Text(if (country != null || other) "Назад" else "Отмена", color = C.Dim)
            }
        }
    )
}
