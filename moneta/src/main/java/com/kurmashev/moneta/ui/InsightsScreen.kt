package com.kurmashev.moneta.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kurmashev.moneta.MonetaApp
import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.knowledge.KnProduct
import com.kurmashev.moneta.knowledge.ZeniInsights
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * ZENI Insights (INSIGHT-001): наблюдения по записям, посчитанные на телефоне.
 * Только просмотр: экран ничего не меняет в данных и никуда их не отправляет.
 */
@Composable
fun InsightsScreen(onBack: () -> Unit, onOp: (String) -> Unit) {
    val ops by Store.ops.collectAsState()
    val cats by Store.categories.collectAsState()
    val budgets by Store.budgets.collectAsState()
    val trips by Store.trips.collectAsState()
    val rates by Store.rates.collectAsState()
    val recurring by Store.recurring.collectAsState()
    val base = MonetaApp.instance.prefs.baseCurrency
    var extra by remember { mutableStateOf<Pair<List<ReceiptEntity>, List<KnProduct>>?>(null) }
    LaunchedEffect(Unit) {
        extra = try {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val db = MonetaApp.instance.db
                db.dao().receiptsOnce() to db.kn().productsAll()
            }
        } catch (_: Exception) { emptyList<ReceiptEntity>() to emptyList() }
    }
    val now = remember { System.currentTimeMillis() }
    // расчёт — в фоне (PERF-002); при изменении данных до готовности нового остаётся прежний список
    val list = rememberInBackground(ops, cats, budgets, trips, rates, recurring, extra) {
        val e = extra
        if (e == null) null else try {
            ZeniInsights.build(ops, cats, base, now, e.first, e.second,
                Budgets.states(budgets, ops, cats, trips, rates, base), recurring, ::money)
        } catch (_: Exception) { emptyList() }
    }
    var open by remember { mutableStateOf<ZeniInsights.Insight?>(null) }
    val sel = open
    if (sel != null) {
        androidx.activity.compose.BackHandler { open = null }
        InsightOps(sel, ops, cats, onBack = { open = null }, onOp = onOp)
        return
    }
    Column(Modifier.fillMaxSize().background(C.Bg)) {
        ZeniTop("Наблюдения", "по вашим записям", onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when {
                list == null -> Text("Считаю…", color = C.Dim, fontSize = 14.sp, modifier = Modifier.padding(16.dp))
                list.isEmpty() -> ZCard {
                    Text("Пока нечего показать", color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Text("Наблюдение появляется, только когда данных достаточно: например, не меньше 10 расходов за 30 дней " +
                        "и столько же за 30 дней до этого. Так случайные покупки не превращаются в «тренды».",
                        color = C.Dim, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                }
                else -> list.forEach { i -> InsightCard(i) { open = i } }
            }
            Text("Всё считается на телефоне по вашим операциям и чекам. Данные никуда не отправляются, Gemini здесь не используется.",
                color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(4.dp))
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun InsightCard(i: ZeniInsights.Insight, onOps: () -> Unit) = ZCard {
    Text(i.title, color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    Text(i.text, color = C.Text, fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp))
    Spacer(Modifier.height(8.dp))
    Meta("Период", i.period)
    Meta("Данные", i.source)
    Meta("Как считали", i.method)
    if (i.opIds.isNotEmpty()) Text("Показать операции (${i.opIds.size})", color = C.Gold, fontSize = 13.sp,
        modifier = Modifier.clickable(onClick = onOps).padding(top = 8.dp))
}

@Composable
private fun Meta(k: String, v: String) =
    Text("$k: $v", color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))

private val DF = SimpleDateFormat("d MMM yyyy", Locale("ru"))

@Composable
private fun InsightOps(i: ZeniInsights.Insight, ops: List<OperationEntity>, cats: List<CategoryEntity>, onBack: () -> Unit, onOp: (String) -> Unit) {
    val byId = remember(ops) { ops.associateBy { it.id } }
    val names = remember(cats) { cats.associate { it.id to fullName(it, cats) } }
    val list = remember(i, byId) { i.opIds.mapNotNull { byId[it] } }
    Column(Modifier.fillMaxSize().background(C.Bg)) {
        ZeniTop("Операции", i.title, onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (list.isEmpty()) Text("Операции не найдены", color = C.Dim, fontSize = 14.sp, modifier = Modifier.padding(16.dp))
            list.take(300).forEach { o ->
                ZCard(Modifier.clickable { onOp(o.id) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(o.comment.ifBlank { names[o.categoryId] ?: "Без категории" }, color = C.Text, fontSize = 14.sp,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(listOfNotNull(DF.format(Date(o.date)), names[o.categoryId].takeIf { o.comment.isNotBlank() }).joinToString(" · "),
                                color = C.Dim, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text(money(o.amount, o.currency), color = if (o.type == OpType.INCOME) C.Income else C.Text, fontSize = 14.sp)
                    }
                }
            }
            if (list.size > 300) Text("Показаны последние 300", color = C.Dim, fontSize = 12.sp)
            Spacer(Modifier.height(24.dp))
        }
    }
}
