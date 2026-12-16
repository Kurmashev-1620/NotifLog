package com.kurmashev.moneta.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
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
    "clothes" -> 0xFF7FC8B4; "package" -> 0xFFE0A96D; "fuel" -> 0xFFE07F7F; "cafe" -> 0xFFE0A96D; "cart" -> 0xFF8FD36B; else -> 0xFFC58BD8
}

@Composable
fun MerchantRow(name: String, subtitle: String?, type: String?, selected: Boolean, onEdit: (() -> Unit)? = null, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Card)
        .then(if (selected) Modifier.border(1.dp, C.Gold, RoundedCornerShape(14.dp)) else Modifier)
        .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        // UI-017: значок по типу; тип неизвестен — по названию («Столовая…», «KFC»), иначе универсальный магазин
        val t = type ?: MerchantTypes.guessFromName(name)
        CatIcon(MerchantTypes.icon(t), typeColor(t), 36)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(name, color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!subtitle.isNullOrBlank()) Text(subtitle, color = C.Dim, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (onEdit != null) Text("Профиль", color = C.Mint, fontSize = 12.sp, modifier = Modifier.clickable(onClick = onEdit).padding(horizontal = 8.dp, vertical = 6.dp))
        if (selected) Icon(Icons.Filled.CheckCircle, "Выбран", tint = C.Gold, modifier = Modifier.size(20.dp))
        else Icon(Icons.Filled.ChevronRight, null, tint = C.Dim, modifier = Modifier.size(20.dp))
    }
}

private fun subtitle(e: MerchantDirectory.Entry): String = listOfNotNull(
    e.typeLabel ?: MerchantTypes.guessFromName(e.name)?.let { MerchantTypes.label(it) },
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
    var profile by remember { mutableStateOf<String?>(null) }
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
                        recent.forEach { e -> item(key = "r-" + e.key) { MerchantRow(e.name, subtitle(e), e.type, isSel(e), e.merchantId?.let { id -> { profile = id } }) { pick(e) } } }
                    }
                    val rest = all.filter { e -> recent.none { it.key == e.key } }.sortedBy { it.name.lowercase() }
                    if (rest.isNotEmpty()) item { Text("ВСЕ ПРОДАВЦЫ", color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp)) }
                    rest.forEach { e -> item(key = "a-" + e.key) { MerchantRow(e.name, subtitle(e), e.type, isSel(e), e.merchantId?.let { id -> { profile = id } }) { pick(e) } } }
                    if (all.isEmpty()) item { Text("Справочник пуст — введите название, чтобы создать продавца.", color = C.Dim, fontSize = 13.sp) }
                } else {
                    found.forEach { e -> item(key = "f-" + e.key) { MerchantRow(e.name, subtitle(e), e.type, isSel(e), e.merchantId?.let { id -> { profile = id } }) { pick(e) } } }
                    if (found.isEmpty()) item { Text("Ничего не нашлось. Можно создать нового продавца.", color = C.Dim, fontSize = 13.sp) }
                }
                item { Spacer(Modifier.height(12.dp)) }
            }
        }
    }

    profile?.let { id -> MerchantProfileSheet(id, onClose = { profile = null }) { reload++ } }
    confirm?.let { (name, similar) ->
        AlertDialog(onDismissRequest = { confirm = null }, containerColor = C.Sheet,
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
fun MerchantField(name: String, status: String?, modifier: Modifier = Modifier, type: String? = null, onProfile: (() -> Unit)? = null, onClick: () -> Unit) {
    Row(modifier.clip(RoundedCornerShape(12.dp)).background(C.CardHi).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("Продавец", color = C.Dim, fontSize = 11.sp)
            Text(name.ifBlank { "Не выбран" }, color = if (name.isBlank()) ZC.Warn else C.Text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!status.isNullOrBlank()) Text(status, color = C.Dim, fontSize = 11.sp, maxLines = 1)
            if (onProfile != null) Text("Тип: ${MerchantTypes.label(type) ?: "не указан"} · профиль ›", color = C.Mint, fontSize = 12.sp,
                modifier = Modifier.padding(top = 2.dp).clickable(onClick = onProfile))
        }
        Icon(Icons.Filled.ChevronRight, null, tint = C.Dim)
    }
}

/** Продавец не определён: исходное написание, возможные продавцы, подтверждение одним нажатием */
@Composable
fun MerchantCard(res: MerchantIdentity.Resolution, raw: String?, selectedId: String?, onSelect: (KnMerchant) -> Unit, onConfirm: () -> Unit, onOther: () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Card)
        .border(1.dp, ZC.Warn.copy(alpha = 0.35f), RoundedCornerShape(14.dp)).padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("⚠ Продавец не определён · ${res.status.label}", color = ZC.Warn, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        if (res.candidates.isNotEmpty()) Text(res.why, color = C.Text, fontSize = 12.sp)
        if (!raw.isNullOrBlank()) Text("На чеке: «${raw.take(60)}» — исходное написание сохранено", color = C.Dim, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (res.candidates.isNotEmpty()) {
            Text("Возможный продавец", color = C.Dim, fontSize = 12.sp)
            res.candidates.take(3).forEach { c ->
                MerchantRow(c.merchant.name, c.reasons.joinToString(" · "), c.merchant.businessType, c.merchant.id == selectedId) { onSelect(c.merchant) }
            }
            if (selectedId != null) ZeniButton("Подтвердить продавца", Modifier.fillMaxWidth(), onClick = onConfirm)
        }
        // UI-018: если выбирать не из чего — «Выбрать продавца»
        ZeniSecondaryButton(if (res.candidates.isEmpty()) "Выбрать продавца" else "Выбрать другого продавца", Modifier.fillMaxWidth(), onClick = onOther)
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

/**
 * Профиль продавца (MERCHANT-011, 012): основное название, тип организации, написания, похожие профили (объединение —
 * только по подтверждению) и предложение правила «все покупки у продавца → категория» (тоже только по подтверждению).
 */
@Composable
fun MerchantProfileSheet(merchantId: String, onClose: () -> Unit, onChanged: (KnMerchant) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val cats by com.kurmashev.moneta.data.Store.categories.collectAsState()
    val roots = cats.filter { it.type == com.kurmashev.moneta.data.OpType.EXPENSE && it.parentId == null && !it.deleted }
    var reload by remember { mutableIntStateOf(0) }
    data class P(val m: KnMerchant, val aliases: List<com.kurmashev.moneta.knowledge.KnMerchantAlias>, val similar: List<KnMerchant>, val rules: List<com.kurmashev.moneta.knowledge.KnRule>)
    val p by produceState<P?>(null, merchantId, reload) {
        value = try { withContext(Dispatchers.IO) {
            val db = MonetaApp.instance.db; val kn = db.kn()
            kn.merchant(merchantId)?.let { m -> P(m, kn.merchantAliasesAll().filter { !it.deleted && it.merchantId == m.id },
                MerchantIdentity.similarProfiles(db, m), kn.rulesAll().filter { !it.deleted && it.merchantId == m.id }) }
        } } catch (_: Exception) { null }
    }
    var name by remember(p?.m?.id) { mutableStateOf(p?.m?.name ?: "") }
    var type by remember(p?.m?.id) { mutableStateOf(p?.m?.businessType) }
    var mergeAsk by remember { mutableStateOf<KnMerchant?>(null) }
    var ruleCat by remember { mutableStateOf<com.kurmashev.moneta.data.CategoryEntity?>(null) }
    var ruleAsk by remember { mutableStateOf(false) }
    var catMenu by remember { mutableStateOf(false) }
    ZeniSheet(onClose) {
        val pp = p
        Column(Modifier.padding(horizontal = 16.dp).heightIn(max = 560.dp).verticalScroll(androidx.compose.foundation.rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Профиль продавца", color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            if (pp == null) { Text("Загружаю…", color = C.Dim, fontSize = 13.sp); return@Column }
            Text("Основное название", color = C.Dim, fontSize = 12.sp)
            BasicField(name, { name = it }, "Название продавца", Modifier.fillMaxWidth())
            Text("Тип организации", color = C.Dim, fontSize = 12.sp)
            Row(Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MerchantTypes.ALL.forEach { t -> Chip(t.label, MerchantTypes.find(type)?.code == t.code) { type = t.code } }
            }
            val shown = pp.aliases.filter { !it.norm.startsWith("raw:") }.map { it.alias }.distinct().filter { it != name }
            val ctxAl = pp.aliases.count { it.source == MerchantName.CONTEXT }
            if (shown.isNotEmpty() || ctxAl > 0) Text("Написания: " + shown.joinToString(", ") { "«$it»" } +
                (if (ctxAl > 0) (if (shown.isEmpty()) "" else "; ") + "повреждённых написаний: $ctxAl (узнаются вместе с признаками точки)" else ""),
                color = C.Dim, fontSize = 12.sp)
            ZeniButton("Сохранить", Modifier.fillMaxWidth(), enabled = name.isNotBlank() && !MerchantName.isGeneric(name)) {
                scope.launch {
                    val upd = try { withContext(Dispatchers.IO) { MerchantIdentity.updateProfile(MonetaApp.instance.db, pp.m, name, type) } } catch (_: Exception) { null }
                    if (upd != null) { onChanged(upd); reload++; Toast.makeText(ctx, "Профиль сохранён", Toast.LENGTH_SHORT).show() }
                }
            }
            if (pp.similar.isNotEmpty()) {
                Text("Похожие профили — возможно, это тот же продавец", color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                pp.similar.forEach { o -> MerchantRow(o.name, "объединить с этим профилем", o.businessType, false) { mergeAsk = o } }
            }
            // правило — только по подтверждению; по умолчанию изменения действуют только на текущий чек
            Text("Правило для будущих покупок", color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
            pp.rules.forEach { r -> Text("• ${com.kurmashev.moneta.knowledge.RuleScope.label(r.scope)} → ${cats.firstOrNull { it.id == r.categoryId }?.name ?: "?"}" +
                if (r.active) "" else " (отключено)", color = C.Text, fontSize = 12.sp) }
            val suggested = ruleCat ?: if (MerchantTypes.ctx(type) == MerchantTypes.Ctx.FOOD_SERVICE)
                roots.firstOrNull { it.name.equals("Кафе", true) || it.name.contains("ресторан", true) || it.name.contains("общепит", true) } else null
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Все покупки у «${pp.m.name}» → ", color = C.Text, fontSize = 13.sp)
                Box {
                    Text((suggested?.name ?: "категория") + " ›", color = C.Gold, fontSize = 13.sp, modifier = Modifier.clickable { catMenu = true })
                    DropdownMenu(catMenu, { catMenu = false }) { roots.forEach { c -> DropdownMenuItem(text = { Text(c.name) }, onClick = { ruleCat = c; catMenu = false }) } }
                }
            }
            ZeniSecondaryButton("Создать правило…", Modifier.fillMaxWidth(), enabled = suggested != null) { ruleCat = suggested; ruleAsk = true }
            Spacer(Modifier.height(8.dp))
        }
    }
    mergeAsk?.let { o -> p?.let { pp ->
        AlertDialog(onDismissRequest = { mergeAsk = null }, containerColor = C.Sheet,
            title = { Text("Объединить продавцов?", color = C.Text) },
            text = { Text("«${o.name}» станет написанием «${pp.m.name}». Написания, признаки, товары и правила перейдут к «${pp.m.name}». " +
                "Чеки, операции и исходные строки не меняются.", color = C.Dim, fontSize = 13.sp) },
            confirmButton = { TextButton({
                mergeAsk = null
                scope.launch {
                    val upd = try { withContext(Dispatchers.IO) { MerchantIdentity.merge(MonetaApp.instance.db, o, pp.m) } } catch (_: Exception) { null }
                    if (upd != null) { onChanged(upd); reload++; Toast.makeText(ctx, "Объединено", Toast.LENGTH_SHORT).show() }
                }
            }) { Text("Объединить", color = C.Gold) } },
            dismissButton = { TextButton({ mergeAsk = null }) { Text("Отмена", color = C.Dim) } })
    } }
    if (ruleAsk) p?.let { pp -> ruleCat?.let { c ->
        AlertDialog(onDismissRequest = { ruleAsk = false }, containerColor = C.Sheet,
            title = { Text("Создать правило?", color = C.Text) },
            text = { Text("Все будущие покупки у «${pp.m.name}» будут относиться к «${c.name}». Прошлые операции не меняются. " +
                "Правило можно отключить.", color = C.Dim, fontSize = 13.sp) },
            confirmButton = { TextButton({
                ruleAsk = false
                scope.launch {
                    try { withContext(Dispatchers.IO) {
                        val db = MonetaApp.instance.db; val repo = com.kurmashev.moneta.knowledge.Knowledge.repo(db)
                        val rule = com.kurmashev.moneta.knowledge.RuleEngine.newRule(com.kurmashev.moneta.knowledge.RuleScope.MERCHANT_ALL,
                            com.kurmashev.moneta.knowledge.RuleEngine.Subject(merchantId = pp.m.id), c.id)
                        val same = db.kn().rulesAll().firstOrNull { !it.deleted && it.scope == rule.scope && it.merchantId == pp.m.id }
                        if (same != null) repo.saveRule(same, same.copy(categoryId = c.id, subcategoryId = null, active = true, confirmed = true, updatedAt = System.currentTimeMillis()), "user")
                        else repo.saveRule(null, rule, "user")
                    }
                    reload++; onChanged(pp.m); Toast.makeText(ctx, "Правило создано", Toast.LENGTH_SHORT).show() } catch (_: Exception) {}
                }
            }) { Text("Создать", color = C.Gold) } },
            dismissButton = { TextButton({ ruleAsk = false }) { Text("Отмена", color = C.Dim) } })
    } }
}
