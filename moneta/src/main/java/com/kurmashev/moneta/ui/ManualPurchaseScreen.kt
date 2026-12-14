package com.kurmashev.moneta.ui

import android.app.DatePickerDialog
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kurmashev.moneta.MonetaApp
import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.knowledge.ManualPurchase
import com.kurmashev.moneta.knowledge.PriceIntel
import com.kurmashev.moneta.knowledge.ZeniCollection
import com.kurmashev.moneta.receipt.Merchants
import com.kurmashev.moneta.receipt.ReceiptAi
import com.kurmashev.moneta.receipt.ReceiptBankMatch
import com.kurmashev.moneta.receipt.ReceiptQueue
import kotlinx.coroutines.launch
import java.util.Calendar

/*
 * Collection 2.0, COL-006–012: «Покупка из коллекции» — расход без чека с составом покупки (docs/ZENI-COLLECTION-2.md §04).
 * Магазин → его известные товары → количество и фактическая цена (последняя — только подсказка) → счёт, категория, дата →
 * сохранение тем же путём, что и чек (ManualPurchase). Обычный быстрый расход в «Новой операции» остаётся как был.
 */

/** Позиция в работе: ключ — productId или «new:N» для нового товара */
private class Pick(val productId: String?, val name: String, qty: Double, price: String, val hint: PriceIntel.Obs?) {
    var qty by mutableStateOf(qty)
    var price by mutableStateOf(price)
}

private fun num(s: String): Double? = s.replace(',', '.').replace(" ", "").toDoubleOrNull()
private fun plain(v: Double) = if (v == Math.floor(v)) v.toLong().toString() else "%.2f".format(java.util.Locale.US, v).trimEnd('0').trimEnd('.')

@Composable
internal fun ManualPurchaseScreen(d: CollectionData, onBack: () -> Unit, onSaved: () -> Unit) {
    val ctx = LocalContext.current
    val accounts by Store.accounts.collectAsState()
    val cats by Store.categories.collectAsState()
    val ops by Store.ops.collectAsState()
    val prefs = MonetaApp.instance.prefs

    var store by remember { mutableStateOf<String?>(null) }
    var storeQuery by remember { mutableStateOf("") }
    val stores = remember(d) { runCatching { ZeniCollection.storeRows(d.receipts, d.merchants, d.mAliases) }.getOrDefault(emptyList()) }
    val obs = remember(d) { runCatching { PriceIntel.observations(d.receipts) }.getOrDefault(emptyMap()) }
    val productsById = remember(d) { d.products.filter { !it.deleted }.associateBy { it.id } }

    BackHandlerCompat { if (store != null) store = null else onBack() }

    Column(Modifier.fillMaxSize().background(C.Bg)) {
        ZeniTop(store ?: "Покупка из коллекции", if (store != null) "покупка из коллекции" else "без чека",
            onBack = { if (store != null) store = null else onBack() })

        // ---------- Шаг 1: магазин ----------
        if (store == null) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Выберите магазин — покажутся товары, которые вы в нём уже покупали, с последними ценами.", color = C.Dim, fontSize = 13.sp)
                OutlinedTextField(storeQuery, { storeQuery = it.take(60) }, Modifier.fillMaxWidth(), singleLine = true,
                    leadingIcon = { Icon(Icons.Filled.Search, null, tint = C.Dim) },
                    placeholder = { Text("Найти или ввести новый магазин", color = C.Dim) })
                val q = storeQuery.trim()
                val shown = stores.filter { q.isEmpty() || it.name.contains(q, true) || it.key.contains(Merchants.norm(q)) }
                if (q.isNotEmpty() && stores.none { Merchants.same(it.name, q) }) {
                    Button({ store = q }, Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(14.dp)) {
                        Text("Новый магазин «$q»", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (stores.isEmpty()) ZCard { Text("Магазинов пока нет. Введите название — магазин появится после сохранения покупки.", color = C.Dim) }
                ZCard {
                    shown.take(200).forEach { s ->
                        val known = PriceIntel.assortment(obs, s.name).size
                        Row(Modifier.fillMaxWidth().clickable { store = s.name }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(s.name, color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("$known ${plural(known, "известный товар", "известных товара", "известных товаров")}", color = C.Dim, fontSize = 12.sp)
                                Text("Последняя покупка: ${dayTitle(s.last)}", color = C.Dim, fontSize = 12.sp)
                            }
                            Text("›", color = C.Dim, fontSize = 20.sp)
                        }
                    }
                }
                Spacer(Modifier.navigationBarsPadding().height(16.dp))
            }
            return@Column
        }

        // ---------- Шаг 2: товары, сумма, счёт, категория ----------
        val st = store!!
        val key = Merchants.norm(st)
        val storeReceipts = remember(st, d) { ZeniCollection.confirmed(d.receipts).filter { Merchants.norm(it.store) == key }.sortedByDescending { it.date } }
        val assortment = remember(st, obs) { PriceIntel.assortment(obs, st) }
        val picks = remember(st) { mutableStateListOf<Pick>() }
        fun pickOf(pid: String) = picks.firstOrNull { it.productId == pid }

        var account by remember(accounts) { mutableStateOf(accounts.firstOrNull { it.id == storeReceipts.firstOrNull()?.accountId && !it.deleted }
            ?: accounts.firstOrNull { it.id == prefs.lastAccountId && !it.deleted } ?: accounts.firstOrNull { !it.deleted }) }
        val currency = (storeReceipts.firstOrNull()?.currency?.ifBlank { null } ?: account?.currency ?: prefs.baseCurrency).uppercase()
        val roots = cats.filter { it.type == OpType.EXPENSE && it.parentId == null && !it.deleted }
        val lastCat = storeReceipts.firstOrNull()?.let { r -> ReceiptAi.itemsFromJson(r.itemsJson).firstOrNull()?.category }
        var category by remember(st, roots.size) { mutableStateOf(roots.firstOrNull { it.name.equals(lastCat, true) }?.name
            ?: roots.firstOrNull { it.name.equals("Продукты", true) }?.name ?: roots.firstOrNull()?.name ?: "") }
        var date by remember { mutableStateOf(System.currentTimeMillis()) }
        var showAll by remember { mutableStateOf(false) }
        var allQuery by remember { mutableStateOf("") }
        var newItem by remember { mutableStateOf(false) }
        var saving by remember { mutableStateOf(false) }

        val lines = picks.map { ManualPurchase.Line(it.productId, it.name, it.qty, num(it.price) ?: 0.0) }
        val total = ManualPurchase.total(lines)
        val candidates = remember(ops, total, currency, date) { if (total > 0) ReceiptBankMatch.candidates(ops, total, currency, date) else emptyList() }
        var linkId by remember(candidates.map { it.id }) { mutableStateOf(candidates.singleOrNull()?.id) }

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ZCard {
                Text("Сумма покупки", color = C.Dim, fontSize = 12.sp)
                Text(money(total, currency), color = if (total > 0) C.Expense else C.Dim, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                Text("${valid(lines)} ${plural(valid(lines), "позиция", "позиции", "позиций")} · $currency", color = C.Dim, fontSize = 12.sp)
            }

            Text("Товары магазина", color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            if (assortment.isEmpty()) ZCard { Text("В этом магазине покупок с товарами ещё не было. Добавьте товар вручную или найдите среди всех.", color = C.Dim, fontSize = 13.sp) }
            assortment.forEach { a ->
                val p = productsById[a.productId] ?: return@forEach
                val title = ZeniCollection.title(p) + (ZeniCollection.size(p)?.let { " $it" } ?: "")
                ItemRow(title, pickOf(p.id), a.last, currency, st, p.id, obs, date,
                    onQty = { q -> val e = pickOf(p.id); if (e == null) { if (q > 0) picks += Pick(p.id, title, q, plain(a.last.price), a.last) } else if (q <= 0) picks.remove(e) else e.qty = q })
            }
            // позиции из общего поиска и новые товары
            picks.filter { pk -> pk.productId == null || assortment.none { it.productId == pk.productId } }.forEach { pk ->
                ItemRow(pk.name, pk, pk.hint, currency, st, pk.productId, obs, date, onQty = { q -> if (q <= 0) picks.remove(pk) else pk.qty = q })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton({ newItem = true }) { Text("+ Добавить новый товар", color = C.Gold) }
                TextButton({ showAll = !showAll }) { Text(if (showAll) "Скрыть поиск" else "Все товары", color = C.Gold) }
            }
            if (showAll) ZCard {
                OutlinedTextField(allQuery, { allQuery = it.take(60) }, Modifier.fillMaxWidth(), singleLine = true,
                    placeholder = { Text("Найти товар во всей коллекции", color = C.Dim) })
                val q = allQuery.trim()
                if (q.length >= 2) d.products.filter { !it.deleted && (ZeniCollection.title(it).contains(q, true) || it.rawName.contains(q, true)) }
                    .take(30).forEach { p ->
                        val last = PriceIntel.lastPrice(obs[p.id].orEmpty(), st, currency) ?: obs[p.id]?.lastOrNull { it.currency == currency }
                        Row(Modifier.fillMaxWidth().clickable {
                            if (pickOf(p.id) == null) picks += Pick(p.id, ZeniCollection.title(p), 1.0, last?.let { plain(it.price) } ?: "", last)
                            showAll = false; allQuery = ""
                        }.padding(vertical = 8.dp)) {
                            Text(ZeniCollection.title(p), color = C.Text, fontSize = 14.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(last?.let { money(it.price, it.currency) } ?: "нет цены", color = C.Dim, fontSize = 13.sp)
                        }
                    }
                else Text("Введите хотя бы 2 буквы", color = C.Dim, fontSize = 12.sp)
            }

            // ---- куда записать ----
            Text("Счёт", color = C.Dim, fontSize = 12.sp)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                accounts.filter { !it.deleted }.forEach { a -> Chip("${a.name} · ${a.currency}", a.id == account?.id) { account = a } }
            }
            Text("Категория", color = C.Dim, fontSize = 12.sp)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                roots.forEach { c -> Chip(c.name, c.name == category) { category = c.name } }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Дата: ${dayTitle(date)}", color = C.Text, fontSize = 14.sp, modifier = Modifier.weight(1f))
                TextButton({
                    val c = Calendar.getInstance().apply { timeInMillis = date }
                    DatePickerDialog(ctx, { _, y, m, dd ->
                        val n = Calendar.getInstance().apply { timeInMillis = date; set(y, m, dd) }
                        date = n.timeInMillis
                    }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
                }) { Text("Изменить", color = C.Gold) }
            }
            if (candidates.isNotEmpty()) ZCard {
                Text(if (candidates.size == 1) "Эта покупка уже записана из уведомления банка?" else "Похожие траты из уведомлений — выберите свою:",
                    color = C.Text, fontSize = 13.sp)
                candidates.take(3).forEach { o ->
                    val sel = o.id == linkId
                    Row(Modifier.fillMaxWidth().clickable { linkId = if (sel) null else o.id }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(sel, { linkId = if (sel) null else o.id }, colors = RadioButtonDefaults.colors(selectedColor = C.Gold))
                        Text("−${money(o.amount, o.currency)} · ${o.comment.ifBlank { "без описания" }} · ${dayTitle(o.date)}", color = C.Text, fontSize = 13.sp)
                    }
                }
                Text(if (linkId != null) "Покупка дополнит эту трату составом — второго списания не будет." else "Покупка запишется отдельным расходом.",
                    color = C.Dim, fontSize = 12.sp)
            }
            Spacer(Modifier.height(8.dp))
        }
        Row(Modifier.fillMaxWidth().background(C.Card).navigationBarsPadding().padding(12.dp)) {
            Button({
                val acc = account ?: run { Toast.makeText(ctx, "Выберите счёт", Toast.LENGTH_SHORT).show(); return@Button }
                val plan = ManualPurchase.Plan(st, null, date, currency, acc, category, lines, linkId)
                ManualPurchase.problem(plan)?.let { Toast.makeText(ctx, it, Toast.LENGTH_SHORT).show(); return@Button }
                saving = true
                ReceiptQueue.scope.launch {
                    val out = ManualPurchase.save(plan)
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                        saving = false
                        when (out) {
                            is ManualPurchase.Result.Saved -> {
                                Toast.makeText(ctx, if (out.linked) "Состав добавлен к трате из уведомления" else "Покупка сохранена", Toast.LENGTH_SHORT).show()
                                onSaved()
                            }
                            is ManualPurchase.Result.Error -> Toast.makeText(ctx, out.message, Toast.LENGTH_LONG).show()
                        }
                    }
                }
            }, Modifier.fillMaxWidth().height(54.dp), enabled = !saving && total > 0, shape = RoundedCornerShape(14.dp)) {
                Text(if (linkId != null) "Добавить состав к трате" else "Сохранить покупку", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            }
        }

        if (newItem) {
            var name by remember { mutableStateOf("") }
            var price by remember { mutableStateOf("") }
            AlertDialog(onDismissRequest = { newItem = false }, containerColor = C.Card,
                title = { Text("Новый товар", color = C.Text) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(name, { name = it.take(80) }, singleLine = true, label = { Text("Название, например «Хлеб белый 500 г»") })
                        OutlinedTextField(price, { price = it.take(12) }, singleLine = true, label = { Text("Цена за штуку, $currency") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                        val similar = if (name.trim().length >= 3) d.products.filter { !it.deleted && ZeniCollection.title(it).contains(name.trim(), true) }.take(3) else emptyList()
                        if (similar.isNotEmpty()) Text("Уже есть похожие: " + similar.joinToString(", ") { ZeniCollection.title(it) } +
                            ". Если это они — выберите их в «Все товары».", color = C.Gold, fontSize = 12.sp)
                    }
                },
                confirmButton = { TextButton({
                    if (name.isNotBlank()) picks += Pick(null, name.trim(), 1.0, price, null)
                    newItem = false
                }) { Text("Добавить", color = C.Gold) } },
                dismissButton = { TextButton({ newItem = false }) { Text("Отмена", color = C.Dim) } })
        }
    }
}

private fun valid(lines: List<ManualPurchase.Line>) = ManualPurchase.valid(lines).size

@Composable
private fun ItemRow(title: String, pick: Pick?, last: PriceIntel.Obs?, currency: String, store: String, productId: String?,
                    obs: Map<String, List<PriceIntel.Obs>>, date: Long, onQty: (Double) -> Unit) {
    val qty = pick?.qty ?: 0.0
    ZCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (last != null) Text("Последняя цена ${money(last.price, last.currency)} · ${dayTitle(last.date)}", color = C.Dim, fontSize = 12.sp)
                else if (productId == null) Text("новый товар", color = C.Gold, fontSize = 12.sp)
            }
            TextButton({ onQty(qty - 1) }, enabled = qty > 0) { Text("−", color = C.Text, fontSize = 20.sp) }
            Text(plain(qty), color = C.Text, fontSize = 16.sp)
            TextButton({ onQty(qty + 1) }) { Text("+", color = C.Text, fontSize = 20.sp) }
        }
        if (pick != null) {
            OutlinedTextField(pick.price, { pick.price = it.take(12) }, Modifier.fillMaxWidth(), singleLine = true,
                label = { Text("Цена за штуку, $currency — фактически уплаченная") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            val p = num(pick.price)
            if (p == null || p <= 0) Text("Цена не указана — позиция не войдёт в покупку", color = C.Dim, fontSize = 12.sp)
            else PriceLine(PriceIntel.check(productId, store, currency, p, date, obs), currency)
        }
    }
}

@Composable
private fun Chip(text: String, on: Boolean, onClick: () -> Unit) =
    Text(text, color = if (on) C.OnAccent else C.Text, fontSize = 13.sp, maxLines = 1,
        modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(if (on) C.Gold else C.Card).clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp))

private fun plural(n: Int, one: String, few: String, many: String): String {
    val a = n % 100; val b = n % 10
    return when { a in 11..14 -> many; b == 1 -> one; b in 2..4 -> few; else -> many }
}

@Composable
private fun BackHandlerCompat(onBack: () -> Unit) = androidx.activity.compose.BackHandler(onBack = onBack)
