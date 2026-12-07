package com.kurmashev.moneta.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kurmashev.moneta.data.CategoryEntity
import com.kurmashev.moneta.knowledge.KnProduct
import com.kurmashev.moneta.knowledge.Learning
import com.kurmashev.moneta.knowledge.RuleScope
import com.kurmashev.moneta.knowledge.SmartClassifier
import com.kurmashev.moneta.knowledge.SmartClassifier.CategoryStatus
import com.kurmashev.moneta.knowledge.SmartClassifier.ProductStatus
import com.kurmashev.moneta.receipt.ReceiptItem

/*
 * ZENI 1.7.x — элементы экрана проверки чека для Smart Classification. Дизайн-система ZENI без новых цветов:
 * статусы — Income (зелёный), Gold (жёлтый), Warn. Подтверждение знаний и сохранение операций — разные действия:
 * здесь только выбор; запись знаний — после сохранения чека (Learning).
 */

/** Ключ позиции на экране (индексы меняются при правке списка) */
fun itemKey(i: ReceiptItem) = (i.raw ?: i.name) + "|" + Math.round(i.sum * 100)

@Composable
fun SmartChips(res: SmartClassifier.Result) {
    @Composable fun chip(text: String, color: Color) {
        Text(text, color = color, fontSize = 11.sp, fontWeight = FontWeight.Medium,
            modifier = Modifier.clip(RoundedCornerShape(50)).background(color.copy(alpha = 0.12f)).padding(horizontal = 8.dp, vertical = 2.dp))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
        chip(res.productStatus.label, when (res.productStatus) { ProductStatus.KNOWN -> C.Income; ProductStatus.NEW -> C.Gold; ProductStatus.AMBIGUOUS -> ZC.Warn })
        chip(res.categoryStatus.label, when (res.categoryStatus) { CategoryStatus.KNOWN -> C.Income; CategoryStatus.PROPOSED -> C.Gold; CategoryStatus.CONFIRM -> ZC.Warn })
    }
    if (res.why.isNotBlank()) Text(res.why, color = C.Dim, fontSize = 11.sp, maxLines = 2)
}

@Composable
fun SmartSummary(total: Int, auto: Int, attention: Int, onCheck: () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(Z.rCard)).background(C.Card).padding(12.dp)) {
        Row { Text("Классифицировано автоматически", color = C.Dim, fontSize = 13.sp, modifier = Modifier.weight(1f)); Text("$auto из $total", color = C.Income, fontSize = 14.sp, style = Tnum) }
        Row { Text("Требуют подтверждения", color = C.Dim, fontSize = 13.sp, modifier = Modifier.weight(1f)); Text("$attention из $total", color = if (attention > 0) C.Gold else C.Dim, fontSize = 14.sp, style = Tnum) }
        if (attention > 0) ZeniButton("Проверить новые ($attention)", Modifier.fillMaxWidth().padding(top = 8.dp), onClick = onCheck)
        Text("Автоматически — по вашим правилам и прежним решениям. Предположения нейросети показаны с пояснением.", color = C.Dim, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
    }
}

/** Предложение новой категории для группы одинаковых предложений (одна карточка на несколько позиций) */
@Composable
fun ProposalCard(group: SmartClassifier.ProposalGroup, count: Int, sum: String, roots: List<CategoryEntity>,
                 onRoot: (String) -> Unit, onSub: (CategoryEntity, String) -> Unit, onExisting: (CategoryEntity) -> Unit, onManual: () -> Unit, onLeave: () -> Unit) {
    var choice by remember(group.name) { mutableIntStateOf(if (group.proposal.parentId != null) 1 else 0) }
    var parent by remember(group.name) { mutableStateOf(roots.firstOrNull { it.id == group.proposal.parentId } ?: roots.firstOrNull()) }
    var existing by remember(group.name) { mutableStateOf(roots.firstOrNull()) }
    var name by remember(group.name) { mutableStateOf(group.name) }
    var pMenu by remember { mutableStateOf(false) }
    var eMenu by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(Z.rCard)).background(C.Card).border(1.dp, C.Gold.copy(alpha = 0.5f), RoundedCornerShape(Z.rCard)).padding(12.dp)) {
        Text("Предложена категория «${group.name}»", color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Text("$count ${plural(count, "позиция", "позиции", "позиций")} · $sum", color = C.Dim, fontSize = 12.sp, style = Tnum)
        group.proposal.reason?.let { Text(it, color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp)) }
        @Composable fun opt(i: Int, title: String, extra: @Composable () -> Unit = {}) {
            Row(Modifier.fillMaxWidth().clickable { choice = i }.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                RadioButton(choice == i, { choice = i }, colors = RadioButtonDefaults.colors(selectedColor = C.Gold))
                Column { Text(title, color = C.Text, fontSize = 13.sp); if (choice == i) extra() }
            }
        }
        opt(0, "Создать категорию") { BasicField(name, { name = it }, "Название", Modifier.fillMaxWidth()) }
        opt(1, "Подкатегория в существующей") {
            Box { Text("в «${parent?.name ?: "—"}» ›", color = C.Gold, fontSize = 13.sp, modifier = Modifier.clickable { pMenu = true })
                DropdownMenu(pMenu, { pMenu = false }) { roots.forEach { c -> DropdownMenuItem(text = { Text(c.name) }, onClick = { parent = c; pMenu = false }) } } }
            BasicField(name, { name = it }, "Название подкатегории", Modifier.fillMaxWidth())
        }
        opt(2, "Использовать существующую") {
            Box { Text(existing?.name ?: "выбрать", color = C.Gold, fontSize = 13.sp, modifier = Modifier.clickable { eMenu = true })
                DropdownMenu(eMenu, { eMenu = false }) { roots.forEach { c -> DropdownMenuItem(text = { Text(c.name) }, onClick = { existing = c; eMenu = false }) } } }
        }
        opt(3, "Выбрать вручную у каждой позиции")
        opt(4, "Оставить на проверке")
        ZeniButton("Применить", Modifier.fillMaxWidth().padding(top = 6.dp), enabled = when (choice) { 0, 1 -> name.isNotBlank(); 2 -> existing != null; else -> true }) {
            when (choice) {
                0 -> onRoot(name.trim())
                1 -> parent?.let { onSub(it, name.trim()) }
                2 -> existing?.let(onExisting)
                3 -> onManual()
                else -> onLeave()
            }
        }
        Text("Категория создаётся только после «Применить»; ничего не создаётся само.", color = C.Dim, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
    }
}

/** Область применения решения при смене категории. По умолчанию — только эта покупка. */
@Composable
fun ScopeSheet(item: ReceiptItem, res: SmartClassifier.Result?, merchantName: String, catName: String, taxonPath: String?,
               onPick: (String) -> Unit, onClose: () -> Unit) {
    var pick by remember { mutableStateOf(Learning.PURCHASE) }
    val type = res?.product?.productType
    val opts = buildList {
        add(Learning.PURCHASE to "Только эта покупка")
        add(RuleScope.PRODUCT to "Этот товар — «${res?.product?.rawName ?: item.raw ?: item.name}»")
        if (type != null) add(RuleScope.PRODUCT_TYPE to "Тип товара — $type")
        if (taxonPath != null) add(RuleScope.TAXON to "Товарная группа — $taxonPath")
        if (type != null && merchantName.isNotBlank()) add(RuleScope.MERCHANT_TYPE to "$type у «$merchantName»")
        if (merchantName.isNotBlank()) add(RuleScope.MERCHANT_ALL to "Все покупки у «$merchantName»")
    }
    ZeniSheet(onClose) {
        Text("Запомнить «$catName»?", color = C.Text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Text("Правило подействует только на будущие покупки. Прошлые операции не меняются.", color = C.Dim, fontSize = 12.sp)
        Column(Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState())) {
            opts.forEach { (s, t) ->
                Row(Modifier.fillMaxWidth().clickable { pick = s }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(pick == s, { pick = s }, colors = RadioButtonDefaults.colors(selectedColor = C.Gold))
                    Text(t, color = C.Text, fontSize = 14.sp)
                }
            }
        }
        if (pick == RuleScope.MERCHANT_ALL) Text("Все будущие покупки у этого продавца попадут в «$catName», если нет более точного правила.", color = C.Gold, fontSize = 12.sp)
        ZeniButton("Готово", Modifier.fillMaxWidth().padding(top = 8.dp)) { onPick(pick) }
        Spacer(Modifier.height(8.dp))
    }
}

/** «Проверить новые»: неоднозначные товары и позиции без уверенной категории — по одной */
@Composable
fun CheckNewSheet(entries: List<Pair<ReceiptItem, SmartClassifier.Result>>, roots: List<CategoryEntity>,
                  onProduct: (ReceiptItem, KnProduct?) -> Unit, onCategory: (ReceiptItem, CategoryEntity) -> Unit, onClose: () -> Unit) {
    var pos by remember { mutableIntStateOf(0) }
    if (entries.isEmpty()) { LaunchedEffect(Unit) { onClose() }; return }
    val (item, res) = entries[pos.coerceIn(0, entries.lastIndex)]
    var menu by remember(pos) { mutableStateOf(false) }
    ZeniSheet(onClose) {
        Text("Проверка ${pos + 1} из ${entries.size}", color = C.Dim, fontSize = 12.sp)
        Text(item.name, color = C.Text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        item.raw?.let { Text("в чеке: $it", color = C.Dim, fontSize = 12.sp) }
        SmartChips(res)
        if (res.productStatus == ProductStatus.AMBIGUOUS) {
            Text("Это один из известных товаров?", color = C.Text, fontSize = 14.sp, modifier = Modifier.padding(top = 10.dp))
            res.candidates.take(4).forEach { p ->
                Text("Да, это «${p.rawName}»", color = C.Gold, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().clickable { onProduct(item, p) }.padding(vertical = 6.dp))
            }
            Text("Нет, это новый товар", color = C.Text, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().clickable { onProduct(item, null) }.padding(vertical = 6.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 10.dp)) {
            Text("Категория: ", color = C.Dim, fontSize = 14.sp)
            Box {
                Text(item.category.ifBlank { "выбрать" }, color = C.Gold, fontSize = 14.sp, modifier = Modifier.clickable { menu = true })
                DropdownMenu(menu, { menu = false }) { roots.forEach { c -> DropdownMenuItem(text = { Text(c.name) }, onClick = { menu = false; onCategory(item, c) }) } }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ZeniSecondaryButton("Назад", Modifier.weight(1f), enabled = pos > 0) { pos-- }
            if (pos < entries.lastIndex) ZeniButton("Далее", Modifier.weight(1f)) { pos++ } else ZeniButton("Готово", Modifier.weight(1f), onClick = onClose)
        }
        Spacer(Modifier.height(8.dp))
    }
}

/** Иконка и цвет предлагаемой категории — из набора ZENI (те же, что у встроенных категорий) */
object ProposalStyle {
    private val MAP = listOf(
        listOf("космет", "beauty", "уход", "spa", "makeup") to ("beauty" to 0xFFC59BE8),
        listOf("продукт", "еда", "food", "grocer") to ("cart" to 0xFFF2B655),
        listOf("кафе", "ресторан", "cafe", "restaurant") to ("restaurant" to 0xFFE8774A),
        listOf("здоров", "аптек", "лекарств", "health", "pharm") to ("health" to 0xFFE5534B),
        listOf("одежд", "обув", "cloth", "shoe") to ("clothes" to 0xFFD96BB5),
        listOf("подар", "gift") to ("gift" to 0xFFE96A8D),
        listOf("спорт", "sport") to ("sport" to 0xFF4CC38A),
        listOf("дом", "home", "хими", "househ") to ("home" to 0xFF8C7AE6),
        listOf("связ", "интернет", "telecom") to ("wifi" to 0xFF3FC1C9),
        listOf("транспорт", "такси", "taxi") to ("taxi" to 0xFF4E9BE8),
        listOf("электрон", "техник", "electr", "cable", "gadget") to ("package" to 0xFFF29A4E),
        listOf("игр", "развлеч", "game") to ("game" to 0xFF7BC86C),
        listOf("учеб", "школ", "книг", "school", "book") to ("school" to 0xFF5B8DEF)
    )
    fun of(name: String, hint: String?): Pair<String, Long> {
        val t = (name + " " + (hint ?: "")).lowercase()
        return MAP.firstOrNull { (keys, _) -> keys.any { it in t } }?.second ?: ("hobby" to 0xFFE0C04C)
    }
}

