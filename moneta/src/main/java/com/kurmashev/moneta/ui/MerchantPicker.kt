package com.kurmashev.moneta.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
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
import com.kurmashev.moneta.knowledge.KnMerchant
import com.kurmashev.moneta.knowledge.MerchantDirectory
import com.kurmashev.moneta.knowledge.MerchantIdentity
import com.kurmashev.moneta.knowledge.MerchantName
import com.kurmashev.moneta.knowledge.MerchantTypes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/*
 * ZENI 1.7.1 — MerchantPicker (MERCHANT-001, 002, 007, 008, 009): единый выбор продавца.
 * Справочник — локальный (база знаний, сохранённые чеки, уведомления банка); поиск без запросов к Gemini и без интернета.
 * Новый продавец создаётся только после подтверждения и после проверки похожих.
 */

/** Выбор владельца: название и профиль (null — продавец из истории или новый, профиль свяжется при сохранении) */
data class MerchantPick(val name: String, val merchantId: String?, val type: String?)

private fun typeColor(type: String?): Long = when (MerchantTypes.icon(type)) {
    "restaurant" -> 0xFFE0A96D; "beauty" -> 0xFFD889C0; "health" -> 0xFF7FC8A9; "electronics" -> 0xFF7FA7E0
    "clothes" -> 0xFF7FC8B4; "package" -> 0xFFE0A96D; "fuel" -> 0xFFE07F7F; else -> 0xFFC58BD8
}

@Composable
fun MerchantRow(name: String, subtitle: String?, type: String?, selected: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Card)
        .then(if (selected) Modifier.border(1.dp, C.Gold, RoundedCornerShape(14.dp)) else Modifier)
        .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        CatIcon(MerchantTypes.icon(type), typeColor(type), 36)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(name, color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!subtitle.isNullOrBlank()) Text(subtitle, color = C.Dim, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (selected) Icon(Icons.Filled.CheckCircle, "Выбран", tint = C.Gold, modifier = Modifier.size(20.dp))
        else Icon(Icons.Filled.ChevronRight, null, tint = C.Dim, modifier = Modifier.size(20.dp))
    }
}

private fun subtitle(e: MerchantDirectory.Entry): String = listOfNotNull(
    e.typeLabel,
    e.city,
    when (e.source) {
        MerchantDirectory.Source.KNOWN -> if (e.count > 0) "${e.count} ${plural(e.count, "чек", "чека", "чеков")}" else "в базе знаний"
        MerchantDirectory.Source.HISTORY -> "из чеков · ${e.count}"
        MerchantDirectory.Source.BANK -> "из уведомлений банка"
    },
    e.aliases.firstOrNull()?.let { "также «$it»" }
).joinToString(" · ")

@Composable
fun MerchantPicker(current: String, currentId: String?, onPick: (MerchantPick) -> Unit, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var reload by remember { mutableIntStateOf(0) }
    val entries by produceState<List<MerchantDirectory.Entry>?>(null, reload) {
        value = try { withContext(Dispatchers.IO) { MerchantDirectory.load(MonetaApp.instance.db) } } catch (_: Exception) { emptyList() }
    }
    var q by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf<Pair<String, List<MerchantDirectory.Entry>>?>(null) }
    val all = entries ?: emptyList()
    val found = remember(all, q) { MerchantDirectory.search(all, q).take(40) }
    val recent = remember(all) { MerchantDirectory.recent(all) }
    fun isSel(e: MerchantDirectory.Entry) = (currentId != null && e.merchantId == currentId) ||
        (currentId == null && current.isNotBlank() && com.kurmashev.moneta.receipt.Merchants.same(e.name, current))
    fun pick(e: MerchantDirectory.Entry) = onPick(MerchantPick(e.name, e.merchantId, e.type))

    ZeniSheet(onClose) {
        Column(Modifier.padding(horizontal = 16.dp)) {
            Text("Продавец", color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            BasicField(q, { q = it }, "Поиск или название магазина…", Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            LazyColumn(Modifier.heightIn(max = 460.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val exact = q.isNotBlank() && all.any { com.kurmashev.moneta.receipt.Merchants.same(it.name, q) }
                if (q.isNotBlank() && !exact) item(key = "create") {
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.CardHi)
                        .clickable {
                            val name = q.trim()
                            when {
                                MerchantName.isGeneric(name) -> Toast.makeText(ctx, "«$name» — тип заведения, а не название. Уточните название", Toast.LENGTH_LONG).show()
                                MerchantName.damaged(name) -> Toast.makeText(ctx, "Похоже на повреждённое написание — введите название", Toast.LENGTH_LONG).show()
                                else -> confirm = name to MerchantDirectory.similar(all, name)
                            }
                        }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Add, null, tint = C.Gold)
                        Spacer(Modifier.width(10.dp))
                        Text("Создать продавца «${q.trim()}»", color = C.Gold, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                if (entries == null) item { Text("Загружаю справочник…", color = C.Dim, fontSize = 13.sp) }
                else if (q.isBlank()) {
                    if (recent.isNotEmpty()) {
                        item { Text("НЕДАВНИЕ", color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp)) }
                        recent.forEach { e -> item(key = "r-" + e.key) { MerchantRow(e.name, subtitle(e), e.type, isSel(e)) { pick(e) } } }
                    }
                    val rest = all.filter { e -> recent.none { it.key == e.key } }.sortedBy { it.name.lowercase() }
                    if (rest.isNotEmpty()) item { Text("ВСЕ ПРОДАВЦЫ", color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp)) }
                    rest.forEach { e -> item(key = "a-" + e.key) { MerchantRow(e.name, subtitle(e), e.type, isSel(e)) { pick(e) } } }
                    if (all.isEmpty()) item { Text("Справочник пуст — введите название, чтобы создать продавца.", color = C.Dim, fontSize = 13.sp) }
                } else {
                    found.forEach { e -> item(key = "f-" + e.key) { MerchantRow(e.name, subtitle(e), e.type, isSel(e)) { pick(e) } } }
                    if (found.isEmpty()) item { Text("Ничего не нашлось. Можно создать нового продавца.", color = C.Dim, fontSize = 13.sp) }
                }
                item { Spacer(Modifier.height(12.dp)) }
            }
        }
    }

    confirm?.let { (name, similar) ->
        AlertDialog(onDismissRequest = { confirm = null }, containerColor = C.Card,
            title = { Text(if (similar.isEmpty()) "Создать продавца «$name»?" else "Похожие продавцы уже есть", color = C.Text) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (similar.isEmpty()) Text("Появится в справочнике. Его можно будет выбрать на любом экране.", color = C.Dim, fontSize = 13.sp)
                    else {
                        Text("Возможно, это один из них — выберите, чтобы не создавать дубль:", color = C.Dim, fontSize = 13.sp)
                        similar.take(4).forEach { e -> MerchantRow(e.name, subtitle(e), e.type, false) { confirm = null; pick(e) } }
                    }
                }
            },
            confirmButton = {
                TextButton({
                    confirm = null
                    scope.launch {
                        val m: KnMerchant? = try { withContext(Dispatchers.IO) { MerchantDirectory.create(MonetaApp.instance.db, name) } } catch (_: Exception) { null }
                        if (m != null) { onPick(MerchantPick(m.name, m.id, null)); reload++ }
                        else Toast.makeText(ctx, "Не удалось создать продавца", Toast.LENGTH_SHORT).show()
                    }
                }) { Text(if (similar.isEmpty()) "Создать" else "Создать «$name»", color = C.Gold) }
            },
            dismissButton = { TextButton({ confirm = null }) { Text("Отмена", color = C.Dim) } })
    }
}

/** Поле «Продавец» на экранах: название, статус распознавания, нажатие — выбор */
@Composable
fun MerchantField(name: String, status: String?, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(modifier.clip(RoundedCornerShape(12.dp)).background(C.CardHi).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("Продавец", color = C.Dim, fontSize = 11.sp)
            Text(name.ifBlank { "Не выбран" }, color = if (name.isBlank()) ZC.Warn else C.Text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!status.isNullOrBlank()) Text(status, color = C.Dim, fontSize = 11.sp, maxLines = 1)
        }
        Icon(Icons.Filled.ChevronRight, null, tint = C.Dim)
    }
}

/** Продавец не определён: исходное написание, возможные продавцы, подтверждение одним нажатием */
@Composable
fun MerchantCard(res: MerchantIdentity.Resolution, raw: String?, selectedId: String?, onSelect: (KnMerchant) -> Unit, onConfirm: () -> Unit, onOther: () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Card)
        .border(1.dp, ZC.Warn.copy(alpha = 0.35f), RoundedCornerShape(16.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("⚠ Продавец не определён · ${res.status.label}", color = ZC.Warn, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Text(res.why, color = C.Text, fontSize = 12.sp)
        if (!raw.isNullOrBlank()) Text("На чеке: «${raw.take(60)}» — исходное написание сохранено", color = C.Dim, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (res.candidates.isNotEmpty()) {
            Text("Возможный продавец", color = C.Dim, fontSize = 12.sp)
            res.candidates.take(3).forEach { c ->
                MerchantRow(c.merchant.name, c.reasons.joinToString(" · "), c.merchant.businessType, c.merchant.id == selectedId) { onSelect(c.merchant) }
            }
            if (selectedId != null) ZeniButton("Подтвердить продавца", Modifier.fillMaxWidth(), onClick = onConfirm)
        }
        ZeniSecondaryButton("Выбрать другого продавца", Modifier.fillMaxWidth(), onClick = onOther)
    }
}

/** Запомнить исправленное написание (MERCHANT-005) */
@Composable
fun RememberSpellingCard(raw: String, name: String, ids: Map<String, String>, checked: Boolean, onChecked: (Boolean) -> Unit) {
    val generic = MerchantName.isGeneric(raw)
    val distinctive = MerchantName.distinctive(raw)
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Card).padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Запомнить продавца?", color = C.Text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Text("На чеке: «${raw.take(60)}»", color = if (distinctive) C.Text else ZC.Warn, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text("↓ $name", color = C.Gold, fontSize = 13.sp)
        if (generic) Text("«${raw.trim()}» — общее слово, его нельзя запомнить как написание продавца.", color = C.Dim, fontSize = 12.sp)
        else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked, onChecked, colors = CheckboxDefaults.colors(checkedColor = C.Gold, checkmarkColor = C.OnAccent))
                Text("Запомнить это написание для будущих чеков", color = C.Text, fontSize = 13.sp)
            }
            Text(when {
                distinctive -> "В следующий раз продавец определится сам."
                ids.isNotEmpty() -> "Написание неуникально — будет использоваться только вместе с признаками этой точки: " +
                    ids.keys.joinToString(", ") { com.kurmashev.moneta.knowledge.ReceiptMerchant.LABEL[it] ?: it } + "."
                else -> "Написание неуникально, а других признаков точки на чеке нет — в следующий раз продавец будет предложен, но не выбран сам."
            }, color = C.Dim, fontSize = 11.sp)
        }
    }
}
