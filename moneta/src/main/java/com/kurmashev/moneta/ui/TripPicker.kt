package com.kurmashev.moneta.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kurmashev.moneta.MonetaApp
import com.kurmashev.moneta.data.*

/** TRAVEL-004 (этап 1): цвет состояния поездки */
@Composable
fun tripStateColor(s: TripStatus.State): Color = when (s) {
    TripStatus.State.ACTIVE -> C.Income
    TripStatus.State.PLANNED -> C.Gold
    TripStatus.State.FINISHED -> ZC.Inactive
}

private val DMY = java.text.SimpleDateFormat("dd.MM.yyyy", java.util.Locale("ru"))
fun tripDates(t: TripEntity): String = DMY.format(java.util.Date(t.start)) + " — " + (t.end?.let { DMY.format(java.util.Date(it)) } ?: "без даты завершения")

fun tripTitle(id: String?, trips: List<TripEntity>): String =
    if (id == null) "Без путешествия" else trips.firstOrNull { it.id == id }?.name ?: "Путешествие удалено"

/**
 * Единый выбор путешествия: явный «Без путешествия», затем активное, запланированные, остальные и завершённые.
 * Работает и без активного путешествия.
 */
@Composable
fun TripSheet(title: String, selected: String?, onDismiss: () -> Unit, onPick: (String?) -> Unit) {
    val trips by Store.trips.collectAsState()
    val list = remember(trips) { TripStatus.ordered(trips) }
    ZeniSheet(onDismiss) {
        Text(title, color = C.Text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 8.dp))
        LazyColumn(Modifier.heightIn(max = 460.dp)) {
            item { TripRow("Без путешествия", "обычная операция", null, selected == null) { onPick(null) } }
            items(list, key = { it.first.id }) { (t, s) ->
                TripRow(t.name, tripDates(t), s, selected == t.id) { onPick(t.id) }
            }
            if (list.isEmpty()) item {
                Text("Путешествий пока нет — создайте его в разделе «Путешествия».", color = C.Dim, fontSize = 13.sp, modifier = Modifier.padding(8.dp))
            }
        }
    }
}

@Composable
private fun TripRow(name: String, sub: String, state: TripStatus.State?, selected: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (selected) ZC.Elevated else Color.Transparent)
        .clickable(onClick = onClick).padding(vertical = 10.dp, horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(name, color = C.Text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (sub.isNotBlank()) Text(sub, color = C.Dim, fontSize = 12.sp)
        }
        state?.let { Text(it.label, color = tripStateColor(it), fontSize = 12.sp, modifier = Modifier.padding(horizontal = 8.dp)) }
        if (selected) Icon(Icons.Filled.Check, null, tint = C.Gold, modifier = Modifier.size(18.dp))
    }
}

/**
 * TRAVEL-001: карточка «Путешествие» на экране проверки чека — над списком позиций, до сохранения.
 * Выбор действует на весь чек; отдельные позиции переопределяются массовым выбором. Суммы — в валюте чека.
 */
@Composable
fun ReceiptTripCard(
    receiptTrip: String?, overrides: Int, inTrip: Double, outTrip: Double, currency: String,
    mixedInOne: Boolean, onPick: () -> Unit, onReset: () -> Unit, onSplitMode: () -> Unit
) {
    val trips by Store.trips.collectAsState()
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Card)
        .border(1.dp, if (receiptTrip != null || overrides > 0) C.Gold.copy(alpha = 0.45f) else Color.Transparent, RoundedCornerShape(16.dp))
        .padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.FlightTakeoff, null, tint = C.Gold, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("Путешествие", color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text("Изменить", color = C.Gold, fontSize = 13.sp, modifier = Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onPick)
                .padding(horizontal = 10.dp, vertical = 6.dp))
        }
        Text("Весь чек: " + tripTitle(receiptTrip, trips), color = C.Text, fontSize = 14.sp)
        if (overrides > 0) Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Отдельно выбрано у $overrides ${plural(overrides, "позиции", "позиций", "позиций")}", color = C.Dim, fontSize = 12.sp, modifier = Modifier.weight(1f))
            Text("Сбросить", color = C.Mint, fontSize = 12.sp, modifier = Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onReset)
                .padding(horizontal = 8.dp, vertical = 4.dp))
        }
        if (inTrip > 0.004 && outTrip > 0.004 || overrides > 0) {
            Row { Text("В путешествии", color = C.Dim, fontSize = 13.sp, modifier = Modifier.weight(1f)); Text(money(inTrip, currency), color = C.Gold, fontSize = 13.sp, style = Tnum) }
            Row { Text("Вне путешествия", color = C.Dim, fontSize = 13.sp, modifier = Modifier.weight(1f)); Text(money(outTrip, currency), color = C.Text, fontSize = 13.sp, style = Tnum) }
        }
        if (mixedInOne) Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(ZC.Elevated).padding(10.dp)) {
            Text("«Одной операцией» не смешивает путешествия: при сохранении будет отдельная запись на каждое путешествие " +
                "(и на часть вне путешествия). Сумма чека и списание со счёта не меняются.", color = ZC.Warn, fontSize = 12.sp)
            Text("Сохранить по категориям", color = C.Gold, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp)
                .clip(RoundedCornerShape(50)).clickable(onClick = onSplitMode).padding(horizontal = 8.dp, vertical = 4.dp))
        }
        Text("Выбор путешествия не меняет сумму, счёт и общий расход — только принадлежность записей к поездке.", color = ZC.Inactive, fontSize = 11.sp)
    }
}
