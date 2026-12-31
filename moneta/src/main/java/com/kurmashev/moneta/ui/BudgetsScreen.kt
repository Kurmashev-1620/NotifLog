package com.kurmashev.moneta.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kurmashev.moneta.MonetaApp
import com.kurmashev.moneta.data.*
import kotlinx.coroutines.launch

/** Цвет полоски: спокойно → осторожно → превышено */
fun budgetColor(ratio: Double) = when { ratio >= 1.0 -> C.Expense; ratio >= 0.8 -> C.Gold; else -> C.Mint }

@Composable
fun BudgetBar(ratio: Double, modifier: Modifier = Modifier, height: Int = 6) {
    Box(modifier.fillMaxWidth().height(height.dp).clip(RoundedCornerShape(height.dp)).background(C.CardHi)) {
        Box(Modifier.fillMaxWidth(ratio.coerceIn(0.0, 1.0).toFloat()).fillMaxHeight().clip(RoundedCornerShape(height.dp))
            .background(budgetColor(ratio)))
    }
}

/** Бюджеты на месяц: общий и по категориям */
@Composable
fun BudgetsScreen(onBack: () -> Unit) {
    val base = MonetaApp.instance.prefs.baseCurrency
    val budgets by Store.budgets.collectAsState()
    val ops by Store.ops.collectAsState()
    val cats by Store.categories.collectAsState()
    val trips by Store.trips.collectAsState()
    val rates by Store.rates.collectAsState()
    var edit by remember { mutableStateOf<Pair<String?, BudgetEntity?>?>(null) } // (categoryId, бюджет)

    val monthly = budgets.filter { it.tripId == null }
    val roots = cats.filter { it.type == OpType.EXPENSE && it.parentId == null }
    val states = remember(budgets, ops, cats, trips, rates) { Budgets.states(monthly, ops, cats, trips, rates, base).associateBy { it.budget.categoryId } }
    // траты категорий за месяц — чтобы подсказать, сколько обычно уходит
    val month = range(PeriodType.MONTH, 0)
    val root = rootMap(cats)
    val spentByCat = remember(ops, cats) {
        ops.filter { it.type == OpType.EXPENSE && it.date >= month.from && it.date < month.to }
            .groupBy { root[it.categoryId] ?: it.categoryId }.mapValues { e -> e.value.sumOf { it.amountBase } }
    }
    val withBudget = roots.filter { r -> monthly.any { it.categoryId == r.id } }
    val without = roots.filter { r -> monthly.none { it.categoryId == r.id } }.sortedByDescending { spentByCat[it.id] ?: 0.0 }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)).background(C.Header)
                .statusBarsPadding().padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onBack) { Icon(Icons.Filled.ArrowBack, "Назад", tint = C.Text) }
            Text("Бюджеты на месяц", color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        }
        LazyColumn(contentPadding = listPadding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                val s = states[null]
                BudgetCard("Все расходы", "other", 0xFF56635D, s, base, spentByCat.values.sum()) { edit = null to s?.budget }
            }
            if (withBudget.isNotEmpty()) item { Text("Категории с лимитом", color = C.Dim, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp)) }
            items(withBudget, key = { "b" + it.id }) { c ->
                BudgetCard(c.name, c.icon, c.color, states[c.id], base, spentByCat[c.id] ?: 0.0) { edit = c.id to states[c.id]?.budget }
            }
            item { Text("Добавить лимит", color = C.Dim, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp)) }
            items(without, key = { "n" + it.id }) { c ->
                BudgetCard(c.name, c.icon, c.color, null, base, spentByCat[c.id] ?: 0.0) { edit = c.id to null }
            }
            item {
                Text("Когда потрачено 80% лимита и когда он превышен, придёт уведомление. Бюджет на поездку задаётся в «Режиме путешествия».",
                    color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 12.dp))
            }
        }
    }
    edit?.let { (catId, b) ->
        BudgetDialog(
            title = catId?.let { id -> cats.firstOrNull { it.id == id }?.name } ?: "Все расходы за месяц",
            existing = b, currency = base, suggest = catId?.let { spentByCat[it] } ?: spentByCat.values.sum(),
            onClose = { edit = null }
        ) { amount -> BudgetEntity(categoryId = catId, amount = amount, currency = base) }
    }
}

@Composable
private fun BudgetCard(name: String, iconKey: String, color: Long, s: BudgetState?, base: String, spentNow: Double, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Card).clickable(onClick = onClick).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CatIcon(iconKey, color, 36)
            Spacer(Modifier.width(12.dp))
            Text(name, color = C.Text, fontSize = 16.sp, modifier = Modifier.weight(1f))
            if (s == null) Text("+ лимит", color = C.Mint, fontSize = 14.sp)
            else Text("${money(s.spent, s.budget.currency)} из ${moneyShort(s.budget.amount, s.budget.currency)}", color = C.Text, fontSize = 14.sp)
        }
        if (s != null) {
            Spacer(Modifier.height(10.dp))
            BudgetBar(s.ratio)
            Spacer(Modifier.height(6.dp))
            Text(if (s.left >= 0) "осталось ${money(s.left, s.budget.currency)}" else "превышен на ${money(-s.left, s.budget.currency)}",
                color = if (s.left >= 0) C.Dim else C.Expense, fontSize = 12.sp)
        } else if (spentNow > 0) Text("в этом месяце: ${money(spentNow, base)}", color = C.Dim, fontSize = 12.sp,
            modifier = Modifier.padding(start = 48.dp))
    }
}

/** Задать, изменить или убрать лимит */
@Composable
fun BudgetDialog(
    title: String, existing: BudgetEntity?, currency: String, suggest: Double, onClose: () -> Unit,
    create: (Double) -> BudgetEntity
) {
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf(existing?.amount?.let { money(it).replace(" ", "") } ?: "") }
    var tried by remember { mutableStateOf(false) }
    var askDelete by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onClose, containerColor = C.Sheet,
        title = { Text(title, color = C.Text) },
        text = {
            Column {
                Text("Лимит, ${symbol(currency)}", color = C.Dim, fontSize = 13.sp)
                BasicField(text, { text = it }, "например 50000", Modifier.fillMaxWidth())
                FieldError(FormCheck.amountError(text, tried))
                if (suggest > 0) Text("Сейчас потрачено: ${money(suggest, currency)}", color = C.Dim, fontSize = 12.sp,
                    modifier = Modifier.padding(top = 6.dp))
            }
        },
        confirmButton = {
            TextButton({
                tried = true
                val v = evalExpr(text) ?: return@TextButton
                if (v <= 0) return@TextButton
                scope.launch {
                    MonetaApp.dao.upsertBudget(existing?.copy(amount = v, updatedAt = System.currentTimeMillis()) ?: create(v))
                    onClose()
                }
            }) { Text("Сохранить", color = C.Gold) }
        },
        dismissButton = {
            Row {
                if (existing != null) TextButton({ askDelete = true }) { Text("Убрать", color = C.Expense) }
                TextButton(onClose) { Text("Отмена", color = C.Dim) }
            }
        }
    )
    if (askDelete && existing != null) ConfirmDialog("Убрать лимит?", "Операции и суммы не изменятся, лимит можно задать снова.",
        "Убрать", onDismiss = { askDelete = false }) {
        scope.launch { MonetaApp.dao.upsertBudget(existing.copy(deleted = true, updatedAt = System.currentTimeMillis())); onClose() }
    }
}
