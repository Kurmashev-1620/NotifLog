package com.kurmashev.moneta.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import com.kurmashev.moneta.receipt.ReceiptMath

/*
 * ZENI 1.7.x — элементы экрана проверки чека для Smart Classification. Дизайн-система ZENI без новых цветов:
 * статусы — Income (зелёный), Gold (жёлтый), Warn. Подтверждение знаний и сохранение операций — разные действия:
 * здесь только выбор; запись знаний — после сохранения чека (Learning).
 */

/** Ключ позиции на экране (индексы меняются при правке списка) */
fun itemKey(i: ReceiptItem) = (i.raw ?: i.name) + "|" + Math.round(i.sum * 100)

@Composable
fun SmartChips(res: SmartClassifier.Result, basisOverride: String? = null) {
    @Composable fun chip(text: String, color: Color) {
        Text(text, color = color, fontSize = 11.sp, fontWeight = FontWeight.Medium,
            modifier = Modifier.clip(RoundedCornerShape(50)).background(color.copy(alpha = 0.12f)).padding(horizontal = 8.dp, vertical = 2.dp))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
        chip(res.productStatus.label, when (res.productStatus) { ProductStatus.KNOWN -> C.Income; ProductStatus.NEW -> C.Gold; ProductStatus.AMBIGUOUS -> ZC.Warn })
        chip(res.categoryStatus.label, when (res.categoryStatus) { CategoryStatus.KNOWN -> C.Income; CategoryStatus.PROPOSED -> C.Gold; CategoryStatus.CONFIRM -> ZC.Warn })
    }
    // 1.7.1 (требование F): основание выбора — коротко; подробности — в раскрытой позиции
    Text(basisOverride ?: res.basisText, color = C.Dim, fontSize = 11.sp, maxLines = 1)
}

/**
 * 1.7.1 (требования G, H): сводка проверки — известные / новые / неоднозначные / требуют решения, фильтры,
 * продавец (предварительный профиль) и фактическая диагностика распознавания. Компактно; подробности — по нажатию.
 */
@Composable
fun SmartSummary(counts: com.kurmashev.moneta.knowledge.ReviewLogic.Counts, total: Int, filter: com.kurmashev.moneta.knowledge.ReviewLogic.Filter,
                 onFilter: (com.kurmashev.moneta.knowledge.ReviewLogic.Filter) -> Unit, merchantLine: String?, diagLine: String?, onCheck: () -> Unit) {
    var more by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(Z.rCard)).background(C.Card).padding(12.dp)) {
        Row(Modifier.fillMaxWidth()) {
            @Composable fun cell(n: Int, label: String, color: Color, m: Modifier) {
                Column(m) { Text("$n", color = color, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, style = Tnum); Text(label, color = C.Dim, fontSize = 11.sp, maxLines = 1) }
            }
            cell(counts.known, "известные", C.Income, Modifier.weight(1f))
            cell(counts.new, "новые", C.Gold, Modifier.weight(1f))
            cell(counts.ambiguous, "неоднозначные", if (counts.ambiguous > 0) ZC.Warn else C.Dim, Modifier.weight(1.3f))
            cell(counts.decide, "нужно решить", if (counts.decide > 0) ZC.Warn else C.Dim, Modifier.weight(1.2f))
        }
        Row(Modifier.padding(top = 8.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            com.kurmashev.moneta.knowledge.ReviewLogic.Filter.values().forEach { f -> Chip(f.title, filter == f) { onFilter(f) } }
        }
        if (counts.decide > 0) ZeniButton("Проверить по одной (${counts.decide})", Modifier.fillMaxWidth().padding(top = 8.dp), onClick = onCheck)
        if (merchantLine != null || diagLine != null) {
            Text(if (more) "Скрыть подробности" else "Продавец и диагностика ›", color = C.Mint, fontSize = 12.sp,
                modifier = Modifier.padding(top = 6.dp).clickable { more = !more })
            if (more) {
                merchantLine?.let { Text(it, color = C.Text, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp)) }
                diagLine?.let { Text(it, color = C.Dim, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp), style = Tnum) }
            }
        }
        Text("Из $total: автоматически — только по вашим правилам и прежним решениям; остальное — предложения с основанием.",
            color = C.Dim, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
    }
}

/** Групповое подтверждение одинаковых предложений: «Косметика» для 4 позиций */
@Composable
fun BulkCard(b: com.kurmashev.moneta.knowledge.ReviewLogic.Bulk, onConfirm: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(Z.rCard)).background(C.Card).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("«${b.categoryName}» — ${b.keys.size} ${plural(b.keys.size, "позиция", "позиции", "позиций")}", color = C.Text, fontSize = 13.sp)
            Text(b.basis, color = C.Dim, fontSize = 11.sp, maxLines = 1)
        }
        TextButton(onConfirm) { Text("Подтвердить все", color = C.Gold) }
    }
}

/** Предложение подкатегории (режимы «Тип товара» и «Всегда спрашивать») для нескольких позиций сразу */
@Composable
fun SubProposalCard(root: String, name: String, exists: Boolean, count: Int, onApply: () -> Unit, onSkip: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(Z.rCard)).background(C.Card).border(1.dp, C.Gold.copy(alpha = 0.35f), RoundedCornerShape(Z.rCard))
        .padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("$root › $name", color = C.Text, fontSize = 13.sp)
            Text((if (exists) "Подкатегория есть" else "Новая подкатегория — создастся после подтверждения") +
                " · $count ${plural(count, "позиция", "позиции", "позиций")}", color = C.Dim, fontSize = 11.sp)
        }
        TextButton(onSkip) { Text("Нет", color = C.Dim) }
        TextButton(onApply) { Text(if (exists) "Применить" else "Создать", color = C.Gold) }
    }
}

/**
 * Раскрытая позиция: исходная строка, характеристики (с основанием), источники и основание категории,
 * предложения подкатегории и товарной группы. Правило открывается отдельно.
 */
@Composable
fun ItemDetails(item: ReceiptItem, res: SmartClassifier.Result?, hint: SmartClassifier.Hint?, basisText: String?, taxonPath: String?,
                sub: SmartClassifier.SubSuggestion?, subApplied: Boolean, newTaxon: SmartClassifier.Proposal?, newTaxonParent: String?,
                onEdit: () -> Unit, onRule: (() -> Unit)?, onSub: (() -> Unit)?, onTaxon: (() -> Unit)?) {
    Column(Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(10.dp)).background(C.CardHi).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)) {
        @Composable fun row(k: String, v: String?) { if (!v.isNullOrBlank()) Row { Text("$k: ", color = C.Dim, fontSize = 12.sp); Text(v, color = C.Text, fontSize = 12.sp) } }
        row("В чеке", item.raw ?: hint?.raw ?: "строка не сохранена (старый чек)")
        if (hint != null) {
            fun n(d: Double?) = d?.let { if (it == Math.floor(it)) it.toLong().toString() else it.toString() }
            row("Бренд", hint.brand); row("Производитель", hint.manufacturer); row("Модель", hint.model); row("Вариант", hint.variant)
            row("Назначение", hint.purpose); row("Масса", n(hint.massG)?.let { "$it г" }); row("Объём", n(hint.volumeMl)?.let { "$it мл" })
            row("Штук в упаковке", hint.packCount?.toString()); row("Упаковка", hint.packSize); row("Единица", hint.unit)
            row("Штрихкод", hint.barcode); row("Артикул", hint.article)
            if (hint.priceOriginal != null || hint.discount != null) row("Цена до скидки / скидка", "${n(hint.priceOriginal) ?: "—"} / ${n(hint.discount) ?: "—"}")
            val any = listOf(hint.brand, hint.manufacturer, hint.model, hint.variant, hint.purpose, hint.packSize, hint.unit, hint.barcode, hint.article).any { it != null } ||
                hint.massG != null || hint.volumeMl != null || hint.packCount != null
            if (any) Text(if (hint.basis == "printed") "Характеристики напечатаны в чеке" else "Характеристики — предположение Gemini, не подтверждённый факт",
                color = C.Dim, fontSize = 11.sp)
            if (hint.notInRaw.isNotEmpty()) Text("Не найдено в строке чека: ${hint.notInRaw.joinToString(", ")}", color = ZC.Warn, fontSize = 11.sp)
        }
        row("Товарная группа", taxonPath ?: hint?.productType)
        res?.let { r ->
            row("Товар", r.productStatus.label + (r.product?.let { " — «${it.nameUser ?: it.rawName}»" } ?: ""))
            row("Основание", basisText ?: r.basisText)
            if (r.why.isNotBlank()) Text(r.why, color = C.Dim, fontSize = 11.sp)
            if (r.group.size > 1) Text("Группа в категориях: " + r.group.joinToString(", ") { "${it.first} — ${it.second}" }, color = ZC.Warn, fontSize = 11.sp)
        }
        sub?.let { s ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Подкатегория: ${s.name}" + if (s.existing == null) " (новая)" else "", color = C.Text, fontSize = 12.sp, modifier = Modifier.weight(1f))
                if (!subApplied && onSub != null) Text(if (s.existing != null) "Применить" else "Создать", color = C.Gold, fontSize = 12.sp, modifier = Modifier.clickable { onSub() })
                else if (subApplied) Text("✓", color = C.Income, fontSize = 12.sp)
            }
            Text(s.why, color = C.Dim, fontSize = 11.sp)
        }
        newTaxon?.let { t ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Предложена товарная группа «${t.name}»" + (newTaxonParent?.let { " в «$it»" } ?: ""), color = C.Text, fontSize = 12.sp, modifier = Modifier.weight(1f))
                if (onTaxon != null) Text("Создать", color = C.Gold, fontSize = 12.sp, modifier = Modifier.clickable { onTaxon() })
            }
            t.reason?.let { Text(it, color = C.Dim, fontSize = 11.sp) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(top = 4.dp)) {
            Text("Изменить позицию", color = C.Gold, fontSize = 13.sp, modifier = Modifier.clickable { onEdit() })
            if (onRule != null) Text("Открыть правило", color = C.Mint, fontSize = 13.sp, modifier = Modifier.clickable { onRule() })
        }
    }
}

/** Правило владельца: условие, куда ведёт, когда создано; можно отключить (на прошлые операции не влияет) */
@Composable
fun RuleSheet(rule: com.kurmashev.moneta.knowledge.KnRule, condition: String, target: String, onActive: (Boolean) -> Unit, onClose: () -> Unit) {
    val df = remember { java.text.SimpleDateFormat("dd.MM.yyyy HH:mm", java.util.Locale.US) }
    var active by remember(rule.id) { mutableStateOf(rule.active) }
    ZeniSheet(onClose) {
        Text("Правило", color = C.Text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Text("Если: $condition", color = C.Text, fontSize = 14.sp, modifier = Modifier.padding(top = 6.dp))
        Text("То: $target", color = C.Text, fontSize = 14.sp)
        Text("Область: ${RuleScope.label(rule.scope)}", color = C.Dim, fontSize = 12.sp)
        Text("Создано ${df.format(java.util.Date(rule.createdAt))}" + if (rule.updatedAt != rule.createdAt) " · изменено ${df.format(java.util.Date(rule.updatedAt))}" else "",
            color = C.Dim, fontSize = 12.sp)
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
            Switch(active, { active = it; onActive(it) }, colors = SwitchDefaults.colors(checkedThumbColor = C.OnAccent, checkedTrackColor = C.Gold))
            Spacer(Modifier.width(8.dp))
            Text(if (active) "Правило действует" else "Правило отключено", color = C.Text, fontSize = 13.sp)
        }
        Text("Действует только на будущие покупки. Прошлые операции не меняются.", color = C.Dim, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
        ZeniButton("Готово", Modifier.fillMaxWidth().padding(top = 8.dp), onClick = onClose)
        Spacer(Modifier.height(8.dp))
    }
}

/**
 * 1.7.1 (требование A): скидки, налоги, сбор и округление. Только объяснение и выбор раскладки — списание банка не меняется.
 */
@Composable
fun MathCard(check: ReceiptMath.Check, chosen: ReceiptMath.Option?, rest: Double,
             cur: String, fmt: (Double) -> String, onChoose: (ReceiptMath.Option) -> Unit) {
    val ok = chosen != null && kotlin.math.abs(rest) < 0.01
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Card)
        .border(1.dp, (if (ok) C.Income else ZC.Warn).copy(alpha = 0.35f), RoundedCornerShape(14.dp)).padding(12.dp)) {
        Text(when {
            check.status == ReceiptMath.Status.AMBIGUOUS && chosen == null -> "Скидки и налоги: нужен ваш выбор"
            ok -> "Скидки и налоги учтены ✓"
            else -> "Скидки и налоги: не сходится на ${fmt(rest)} $cur"
        }, color = if (ok) C.Income else ZC.Warn, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        (chosen ?: check.chosen).lines.forEach { Text("• $it", color = C.Text, fontSize = 12.sp) }
        if (check.status == ReceiptMath.Status.AMBIGUOUS) {
            Text("Чек можно прочитать по-разному — от этого зависит, как сумма разложится по позициям:", color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
            check.options.forEach { o ->
                Row(Modifier.fillMaxWidth().clickable { onChoose(o) }.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(chosen == o, { onChoose(o) }, colors = RadioButtonDefaults.colors(selectedColor = C.Gold))
                    Text(o.title, color = C.Text, fontSize = 13.sp)
                }
            }
        }
        if (check.status == ReceiptMath.Status.MISMATCH) Text("Проверьте позиции и итог или подтвердите разницу ниже.", color = C.Dim, fontSize = 12.sp)
        Text("Скидка на чек, налог сверху, сбор и округление распределяются по позициям пропорционально, до копейки. Списание банка не меняется.",
            color = C.Dim, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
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

/** Вариант ответа: крупная строка-кнопка; выбранный — с галочкой и подсветкой */
@Composable
private fun AnswerRow(text: String, selected: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(12.dp))
        .background(if (selected) C.Gold.copy(alpha = 0.18f) else C.CardHi)
        .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, color = if (selected) C.Gold else C.Text, fontSize = 14.sp, modifier = Modifier.weight(1f))
        if (selected) Text("✓", color = C.Gold, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** «Проверить новые»: неоднозначные товары и позиции без уверенной категории — по одной */
@Composable
fun CheckNewSheet(entries: List<Pair<ReceiptItem, SmartClassifier.Result>>, roots: List<CategoryEntity>,
                  onProduct: (ReceiptItem, KnProduct?) -> Unit, onCategory: (ReceiptItem, CategoryEntity) -> Unit, onClose: () -> Unit,
                  chosen: (ReceiptItem) -> String? = { null }) {
    var pos by remember { mutableIntStateOf(0) }
    if (entries.isEmpty()) { LaunchedEffect(Unit) { onClose() }; return }
    val (item, res) = entries[pos.coerceIn(0, entries.lastIndex)]
    var menu by remember(pos) { mutableStateOf(false) }
    // Выбранный ответ: id товара, "" — «новый товар», null — ещё не отвечали. Видно сразу (галочка и подсветка),
    // и, если есть следующая позиция, лист сам переходит к ней — раньше нажатие ничего не меняло на экране.
    var picked by remember(pos) { mutableStateOf(chosen(item)) }
    val pick: (KnProduct?) -> Unit = { p ->
        picked = p?.id ?: ""; onProduct(item, p)
        if (pos < entries.lastIndex) pos++
    }
    ZeniSheet(onClose) {
        Text("Проверка ${pos + 1} из ${entries.size}", color = C.Dim, fontSize = 12.sp)
        Text(item.name, color = C.Text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        item.raw?.let { Text("в чеке: $it", color = C.Dim, fontSize = 12.sp) }
        SmartChips(res)
        if (res.productStatus == ProductStatus.AMBIGUOUS) {
            Text("Это один из известных товаров?", color = C.Text, fontSize = 14.sp, modifier = Modifier.padding(top = 10.dp))
            res.candidates.take(4).forEach { p ->
                AnswerRow("Да, это «${p.nameUser ?: p.rawName}»", picked == p.id) { pick(p) }
            }
            AnswerRow("Нет, это новый товар", picked == "") { pick(null) }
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

