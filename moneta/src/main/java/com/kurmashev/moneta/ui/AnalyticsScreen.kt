package com.kurmashev.moneta.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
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

/** Всё, что показывает «Аналитика», за один период — считается вместе, чтобы подпись и числа не расходились */
private class AnalyticsView(val ptype: PeriodType, ops: List<OperationEntity>, cats: List<CategoryEntity>, val r: DateRange, prev: DateRange) {
    val s = Analytics.summary(ops, r.from, r.to)
    val sPrev = Analytics.summary(ops, prev.from, prev.to)
    val deltas = Analytics.deltas(ops, cats, r, prev)
    val merchants = Analytics.merchants(ops, r.from, r.to)
    val biggest = ops.filter { it.type == OpType.EXPENSE && it.date >= r.from && it.date < r.to }.sortedByDescending { it.amountBase }.take(5)
}

/** Аналитика: сбережения, расход в день, что изменилось к прошлому периоду, где тратите больше всего */
@Composable
fun AnalyticsScreen(onBack: () -> Unit) {
    val base = MonetaApp.instance.prefs.baseCurrency
    val ops by Store.ops.collectAsState()
    val cats by Store.categories.collectAsState()
    var ptype by remember { mutableStateOf(PeriodType.MONTH) }
    var offset by remember { mutableIntStateOf(0) }
    // расчёт — в фоне (PERF-002): до готовности нового периода на экране прежний целиком, вместе со своей подписью
    val type0 = ptype; val offset0 = offset
    val view = rememberInBackground(ops, cats, type0, offset0) {
        AnalyticsView(type0, ops, cats, range(type0, offset0), range(type0, offset0 - 1))
    }
    val catMap = cats.associateBy { it.id }
    val prevName = if ((view?.ptype ?: ptype) == PeriodType.MONTH) "прошлым месяцем" else "прошлым годом"

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().background(C.Header).statusBarsPadding().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onBack) { Icon(Icons.Filled.ArrowBack, "Назад", tint = C.Text) }
            Text("Аналитика", color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        }
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 16.dp)) {
            Row(Modifier.clip(RoundedCornerShape(12.dp)).background(C.Card).padding(3.dp)) {
                TypeChip("Месяц", ptype == PeriodType.MONTH) { ptype = PeriodType.MONTH; offset = 0 }
                TypeChip("Год", ptype == PeriodType.YEAR) { ptype = PeriodType.YEAR; offset = 0 }
            }
            PeriodArrows(view?.r?.label ?: "", offset) { offset = it }
            if (view == null) { Text("Считаю…", color = C.Dim, fontSize = 14.sp, modifier = Modifier.padding(16.dp)); return@Column }
            val s = view.s; val sPrev = view.sPrev; val deltas = view.deltas; val merchants = view.merchants; val biggest = view.biggest

            // ---- Итог периода ----
            Card {
                Row {
                    Stat("Доходы", signedMoney("+", s.income, base), C.Income, Modifier.weight(1f))
                    Stat("Расходы", signedMoney("−", s.expense, base), C.Expense, Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
                Row {
                    Stat("Сбережения", s.savingsRate?.let { "${Math.round(it * 100)}%" } ?: "—",
                        if ((s.savingsRate ?: 0.0) >= 0) C.Income else C.Expense, Modifier.weight(1f))
                    Stat("Расход в день", money(s.perDay, base), C.Text, Modifier.weight(1f))
                }
                val d = s.expense - sPrev.expense
                if (sPrev.expense > 0) Text(
                    "Расходы ${if (d >= 0) "выше" else "ниже"}, чем за $prevName, на ${money(kotlin.math.abs(d), base)} " +
                        "(${if (d >= 0) "+" else "−"}${Math.round(kotlin.math.abs(d) / sPrev.expense * 1000) / 10.0}%)",
                    color = if (d > 0) C.Expense else C.Income, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp)
                )
                if (s.savingsRate != null) Text(
                    if (s.savingsRate >= 0) "Из каждых 100 ₸ дохода отложено ${Math.round(s.savingsRate * 100)}."
                    else "Расходы больше доходов на ${money(s.expense - s.income, base)}.",
                    color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp)
                )
            }

            // ---- Что изменилось ----
            if (deltas.isNotEmpty()) {
                Title("Что изменилось по сравнению с $prevName")
                Card {
                    deltas.take(6).forEach { dl ->
                        val c = catMap[dl.categoryId]
                        Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                            CatIcon(c?.icon ?: "other", c?.color ?: 0xFF9AA5A0, 28)
                            Spacer(Modifier.width(10.dp))
                            Text(c?.name ?: "—", color = C.Text, fontSize = 14.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Column(horizontalAlignment = Alignment.End) {
                                Text(signedMoney(if (dl.diff >= 0) "+" else "−", kotlin.math.abs(dl.diff), base),
                                    color = if (dl.diff > 0) C.Expense else C.Income, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Text(dl.pct?.let { "${if (it >= 0) "+" else ""}${Math.round(it)}%" } ?: "новое", color = C.Dim, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }

            // ---- Магазины ----
            if (merchants.isNotEmpty()) {
                Title("Где тратите больше всего")
                Card {
                    val max = merchants.first().sum
                    merchants.forEach { m ->
                        Column(Modifier.padding(vertical = 5.dp)) {
                            Row {
                                Text(m.name, color = C.Text, fontSize = 14.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${m.count}× · ${money(m.sum, base)}", color = C.Text, fontSize = 13.sp)
                            }
                            Spacer(Modifier.height(4.dp))
                            Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(C.CardHi)) {
                                Box(Modifier.fillMaxWidth((m.sum / max).toFloat()).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(C.Gold))
                            }
                        }
                    }
                }
            }

            // ---- Крупнейшие траты ----
            if (biggest.isNotEmpty()) {
                Title("Крупнейшие траты")
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(C.Card)) {
                    biggest.forEach { o -> OpRow(o, catMap[o.categoryId], o.comment) {} }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable private fun Title(t: String) {
    Text(t, color = C.Dim, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 18.dp, bottom = 8.dp))
}

@Composable private fun Card(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(C.Card).padding(14.dp), content = content)
}

@Composable private fun Stat(k: String, v: String, color: androidx.compose.ui.graphics.Color, m: Modifier) {
    Column(m) { Text(k, color = C.Dim, fontSize = 12.sp); Text(v, color = color, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) }
}
