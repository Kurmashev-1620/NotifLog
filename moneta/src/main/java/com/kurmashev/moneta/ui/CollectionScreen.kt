package com.kurmashev.moneta.ui

import com.kurmashev.moneta.knowledge.PriceIntel
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kurmashev.moneta.MonetaApp
import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.knowledge.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Всё, что нужно каталогу: читается один раз при открытии, ничего не записывается */
internal class CollectionData(
    val products: List<KnProduct>, val merchants: List<KnMerchant>, val mAliases: List<KnMerchantAlias>,
    val pAliases: List<KnProductAlias>, val taxa: List<KnTaxon>, val knRules: List<KnRule>,
    val receipts: List<ReceiptEntity>, val merchantRules: List<MerchantRuleEntity>
) {
    /** Готовые списки и история цен: считаются один раз, при загрузке — в фоне ([loadCollection]) */
    val view: CollectionView by lazy { CollectionView(this) }
}

/** null — список не получилось построить на необычных данных (экран покажет сообщение) */
internal class CollectionView(d: CollectionData) {
    val observations: Map<String, List<PriceIntel.Obs>>? = runCatching { PriceIntel.observations(d.receipts) }.getOrNull()
    /** магазинов, товаров, цен в истории */
    val counts: Triple<Int, Int, Int>? = observations?.let { o -> runCatching {
        Triple(ZeniCollection.confirmed(d.receipts).map { com.kurmashev.moneta.receipt.Merchants.norm(it.store) }.filter { it.isNotEmpty() }.distinct().size,
            d.products.count { !it.deleted }, o.values.sumOf { it.size })
    }.getOrNull() }
    val products = runCatching { ZeniCollection.productRows(d.products, d.receipts, System.currentTimeMillis()) }.getOrNull()
    val changes: Map<String, PriceIntel.Delta?> = runCatching { observations.orEmpty().mapValues { PriceIntel.lastChange(it.value) } }.getOrDefault(emptyMap())
    val stores = runCatching { ZeniCollection.storeRows(d.receipts, d.merchants, d.mAliases) }.getOrNull()
}

/**
 * ZENI Collection (COLLECTION-001) и Price Tracker (PRICE-001): каталог товаров и магазинов по сохранённым чекам.
 * Только просмотр; переход к чеку и к операции.
 */
@Composable
fun CollectionScreen(onBack: () -> Unit, onReceipt: (String) -> Unit, onOp: (String) -> Unit, startBuy: Boolean = false) {
    val ops by Store.ops.collectAsState()
    val cats by Store.categories.collectAsState()
    var data by remember { mutableStateOf<CollectionData?>(null) }
    var reload by remember { mutableStateOf(0) }
    var buying by remember { mutableStateOf(startBuy) }
    LaunchedEffect(reload) { data = loadCollection() }
    var product by remember { mutableStateOf<String?>(null) }
    var store by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val d = data
    when {
        buying -> {
            if (d == null) CollectionList(null, onBack, onProduct = {}, onStore = {}, onBuy = {})
            else ManualPurchaseScreen(d, onBack = { if (startBuy) onBack() else buying = false },
                onSaved = { if (startBuy) onBack() else { buying = false; reload++ } })
        }
        d != null && product != null -> {
            androidx.activity.compose.BackHandler { product = null }
            val p = d.products.firstOrNull { it.id == product }
            if (p == null) product = null
            else {
                val card = remember(p, d, ops, cats) {
                    runCatching { ZeniCollection.productCard(p, d.products, d.receipts, ops, cats, d.pAliases, d.taxa) }.getOrNull()
                }
                val tl = remember(p, d) { runCatching { PriceIntel.timeline(d.view.observations.orEmpty()[p.id].orEmpty()) }.getOrDefault(emptyList()) }
                if (card == null) CollectionError("Не получилось показать товар", onBack = { product = null })
                else ProductCardView(card, tl, onBack = { product = null }, onReceipt = onReceipt, onOp = onOp,
                    onStore = { product = null; store = it }, onProduct = { product = it },
                    onSplit = { alias ->
                        scope.launch {
                            val r = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                runCatching { com.kurmashev.moneta.knowledge.ProductSplit.split(MonetaApp.instance.db, p.id, alias) }.getOrNull()
                            }
                            // сначала новые данные, потом открыть новый товар — иначе его ещё нет в списке
                            if (r != null) { data = loadCollection(); product = r.product.id }
                        }
                    })
            }
        }
        d != null && store != null -> {
            androidx.activity.compose.BackHandler { store = null }
            val key = store!!
            val card = remember(key, d, ops, cats) {
                runCatching { ZeniCollection.storeCard(key, d.receipts, d.merchants, d.mAliases, d.products, ops, cats, d.merchantRules, d.knRules) }.getOrNull()
            }
            if (card == null) CollectionError("Не получилось показать магазин", onBack = { store = null })
            else StoreCardView(card, onBack = { store = null }, onReceipt = onReceipt)
        }
        else -> CollectionList(d, onBack, onProduct = { product = it }, onStore = { store = it }, onBuy = { buying = true })
    }
}

private suspend fun loadCollection(): CollectionData = try {
    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val db = MonetaApp.instance.db; val kn = db.kn(); val dao = db.dao()
        CollectionData(kn.productsAll(), kn.merchantsAll(), kn.merchantAliasesAll(), kn.productAliasesAll(), kn.taxaAll(),
            kn.rulesAll(), dao.receiptsOnce(), dao.merchantRulesOnce()).also { it.view }
    }
} catch (_: Exception) { CollectionData(emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList()) }

/** Если расчёт каталога упал на необычных данных — показываем сообщение, а не закрываем приложение */
@Composable
private fun CollectionError(text: String, onBack: () -> Unit) = Column(Modifier.fillMaxSize().background(C.Bg)) {
    ZeniTop("Коллекция", "товары и магазины", onBack)
    Column(Modifier.padding(14.dp)) {
        ZCard { Text("$text. Ваши данные не изменены.", color = C.Dim) }
    }
}

private val DF = SimpleDateFormat("d MMM yyyy", Locale("ru"))
private fun day(ms: Long) = DF.format(Date(ms))

@Composable
internal fun CollectionList(d: CollectionData?, onBack: () -> Unit, onProduct: (String) -> Unit, onStore: (String) -> Unit, onBuy: () -> Unit = {}) {
    var tab by rememberSaveable { mutableStateOf(0) }
    var filter by rememberSaveable { mutableStateOf(0) }        // 0 все, 1 новые, 2 подтверждённые, 3 с покупками
    var query by rememberSaveable { mutableStateOf("") }
    val bgAnchor = rememberBackdropAnchor()
    val q = query.trim().lowercase()
    val v = d?.view
    val rows = v?.products.orEmpty()
    val shown = remember(rows, q, filter) { rows.filter { r ->
        (q.isEmpty() || r.title.lowercase().contains(q) || r.product.rawName.lowercase().contains(q) ||
            (r.product.brand?.lowercase()?.contains(q) == true)) &&
            when (filter) { 1 -> r.isNew; 2 -> r.confirmed; 3 -> r.purchases > 0; else -> true }
    } }
    val stores = v?.stores.orEmpty()
    val storesShown = remember(stores, q) { stores.filter { q.isEmpty() || it.name.lowercase().contains(q) || it.key.contains(q) } }
    Column(Modifier.fillMaxSize().background(C.Bg).backdropRoot(bgAnchor)) {
        ZeniTop("Коллекция", "моя база покупок", onBack)
        val list = rememberLazyListState()
        // PERF-002: ленивый список — строятся только видимые строки. Отступы между блоками — у самих блоков,
        // чтобы строки одной карточки шли без просветов
        LazyColumn(Modifier.weight(1f).fillMaxWidth().backdropList(bgAnchor, list), state = list,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)) {
            // магазины, товары и наблюдения цен — одной строкой сверху (макет A1)
            v?.counts?.let { counts -> item(key = "counts") {
                Row(Modifier.padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(counts.first to "магазинов", counts.second to "товаров", counts.third to "цен в истории").forEach { (n, t) ->
                        Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(C.Card).padding(12.dp)) {
                            Text("$n", color = C.Gold, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            Text(t, color = C.Dim, fontSize = 12.sp)
                        }
                    }
                }
            } }
            item(key = "tabs") {
                Row(Modifier.padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ColChip("Товары", tab == 0) { tab = 0 }
                    ColChip("Магазины", tab == 1) { tab = 1 }
                }
            }
            item(key = "search") {
                OutlinedTextField(query, { query = it.take(60) }, Modifier.fillMaxWidth().padding(bottom = 10.dp), singleLine = true,
                    leadingIcon = { Icon(Icons.Filled.Search, null, tint = C.Dim) },
                    placeholder = { Text(if (tab == 0) "Найти товар" else "Найти магазин", color = C.Dim) })
            }
            if (v == null) item(key = "loading") { ZCard { Text("Загружаю…", color = C.Dim) } }
            else if (tab == 0) {
                item(key = "filters") {
                    Row(Modifier.padding(bottom = 10.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Все", "Новые", "Подтверждённые", "С покупками").forEachIndexed { i, t -> ColChip(t, filter == i) { filter = i } }
                    }
                }
                if (v.products == null) item(key = "error") { ZCard(Modifier.padding(bottom = 10.dp)) { Text("Не получилось построить список товаров. Ваши данные не изменены.", color = C.Dim) } }
                item(key = "count") {
                    Text("Товаров: ${shown.size}" + if (shown.size != rows.size) " из ${rows.size}" else "", color = C.Dim, fontSize = 12.sp,
                        modifier = Modifier.padding(bottom = 10.dp))
                }
                if (v.products != null && rows.isEmpty()) item(key = "empty") {
                    ZCard(Modifier.padding(bottom = 10.dp)) { Text("Товары появятся после сохранения чеков с позициями.", color = C.Dim) } }
                val part = shown.take(300)
                itemsIndexed(part, key = { _, r -> "p" + r.product.id }, contentType = { _, _ -> "product" }) { i, r ->
                    CardRow(i, part.size, onClick = { onProduct(r.product.id) }) {
                        Column(Modifier.weight(1f)) {
                            Text(r.title, color = C.Text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(listOfNotNull(ZeniCollection.size(r.product), r.product.brand,
                                if (r.purchases > 0) "покупок ${r.purchases}" else "покупок пока нет",
                                if (r.isNew) "новый" else null, if (r.confirmed) "подтверждён" else null).joinToString(" · "),
                                color = C.Dim, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            r.last?.let { Text(money(it.price, it.currency), color = C.Text, fontSize = 14.sp) }
                            // изменение последней цены — сразу видно, что подорожало (красным)
                            v.changes[r.product.id]?.let { dl ->
                                Text(PriceIntel.shortChange(dl) { money(it, dl.prev.currency) }, color = deltaColor(dl), fontSize = 12.sp,
                                    fontWeight = if (dl.dir == PriceIntel.Dir.SAME) FontWeight.Normal else FontWeight.SemiBold)
                            }
                        }
                    }
                }
                if (shown.size > 300) item(key = "more") { Text("Показаны первые 300 — уточните поиск.", color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp)) }
            } else {
                if (v.stores == null) item(key = "error") { ZCard(Modifier.padding(bottom = 10.dp)) { Text("Не получилось построить список магазинов. Ваши данные не изменены.", color = C.Dim) } }
                item(key = "count") { Text("Магазинов с чеками: ${stores.size}", color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(bottom = 10.dp)) }
                if (v.stores != null && stores.isEmpty()) item(key = "empty") {
                    ZCard(Modifier.padding(bottom = 10.dp)) { Text("Магазины появятся после сохранения чеков.", color = C.Dim) } }
                itemsIndexed(storesShown, key = { _, r -> "s" + r.key }, contentType = { _, _ -> "store" }) { i, r ->
                    CardRow(i, storesShown.size, onClick = { onStore(r.key) }) {
                        Column(Modifier.weight(1f)) {
                            Text(r.name, color = C.Text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("чеков ${r.receipts} · последний ${day(r.last)}", color = C.Dim, fontSize = 12.sp)
                        }
                        Text(r.totals.entries.joinToString("\n") { money(it.value, it.key) }, color = C.Text, fontSize = 13.sp)
                    }
                }
            }
            item(key = "end") { Spacer(Modifier.height(26.dp)) }
        }
        Button(onBuy, Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 14.dp, vertical = 10.dp).height(54.dp),
            shape = RoundedCornerShape(14.dp)) { Text("+  Покупка из коллекции", fontWeight = FontWeight.SemiBold, fontSize = 16.sp) }
    }
}

/** Строка карточки в ленивом списке: вместе строки выглядят одной карточкой с прежними отступами 16 dp */
@Composable
private fun CardRow(i: Int, count: Int, onClick: () -> Unit, content: @Composable RowScope.() -> Unit) =
    Column(Modifier.fillMaxWidth().clip(cardPart(i, count, Z.rCard)).background(C.Card)
        .padding(start = 16.dp, end = 16.dp, top = if (i == 0) 16.dp else 0.dp, bottom = if (i == count - 1) 16.dp else 0.dp)) {
        Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, content = content)
    }

@Composable
private fun ColChip(text: String, on: Boolean, onClick: () -> Unit) =
    Text(text, color = if (on) C.OnAccent else C.Text, fontSize = 13.sp,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(if (on) C.Gold else C.Card)
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 7.dp))

@Composable
private fun KV(k: String, v: String) = Row(Modifier.padding(vertical = 2.dp)) {
    Text(k, color = C.Dim, fontSize = 13.sp, modifier = Modifier.weight(1f))
    Text(v, color = C.Text, fontSize = 13.sp)
}

@Composable
private fun Head(t: String) = Text(t, color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)

@Composable
private fun ProductCardView(c: ZeniCollection.ProductCard, tl: List<Pair<PriceIntel.Obs, PriceIntel.Delta?>>, onBack: () -> Unit, onReceipt: (String) -> Unit, onOp: (String) -> Unit,
                            onStore: (String) -> Unit, onProduct: (String) -> Unit, onSplit: (String) -> Unit = {}) {
    var splitAsk by remember { mutableStateOf<String?>(null) }
    splitAsk?.let { a ->
        AlertDialog(onDismissRequest = { splitAsk = null }, containerColor = C.Sheet,
            title = { Text("Это другой товар?", color = C.Text) },
            text = { Text("«$a» станет отдельным товаром, и его покупки уйдут из истории цен «${c.title}». " +
                "Суммы, операции и категории не меняются.", color = C.Dim) },
            confirmButton = { TextButton({ splitAsk = null; onSplit(a) }) { Text("Отделить", color = C.Gold) } },
            dismissButton = { TextButton({ splitAsk = null }) { Text("Отмена", color = C.Dim) } })
    }
    val p = c.product
    Column(Modifier.fillMaxSize().background(C.Bg)) {
        ZeniTop(c.title, "товар", onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ZCard {
                if (p.rawName != c.title) KV("На чеке", p.rawName)
                p.brand?.let { KV("Бренд", it) }
                p.productType?.let { KV("Тип", it) }
                c.group?.let { KV("Группа", it) }
                c.size?.let { KV("Масса, объём", it) }
                p.barcode?.let { KV("Штрихкод", it) }
                KV("Покупок", "${c.purchases}")
                KV("Сведения", c.sources.joinToString(", "))
            }
            if (c.stats.isEmpty()) ZCard { Text("Цен пока нет: товар не связан ни с одной позицией сохранённого чека.", color = C.Dim, fontSize = 13.sp) }
            c.stats.forEach { s ->
                ZCard {
                    Text("Цены в ${s.currency}", color = C.Dim, fontSize = 12.sp)
                    Text(money(s.last, s.currency), color = C.Text, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    Text("последняя, ${day(s.lastDate)}", color = C.Dim, fontSize = 12.sp)
                    // изменение последней цены относительно предыдущей в том же магазине (PRICE-003)
                    tl.firstOrNull { it.first.currency == s.currency }?.second?.let { dl ->
                        Text(deltaLine(dl, s.currency), color = deltaColor(dl), fontSize = 13.sp)
                    }
                    val pts = tl.filter { it.first.currency == s.currency }.map { it.first }.sortedBy { it.date }
                    if (pts.size >= 2) { Spacer(Modifier.height(8.dp)); PriceChart(pts) }
                    Spacer(Modifier.height(6.dp))
                    KV("Минимальная", money(s.min, s.currency))
                    KV("Максимальная", money(s.max, s.currency))
                    KV("Средняя", money(s.avg, s.currency))
                    KV("Покупок в ${s.currency}", "${s.count}")
                }
            }
            if (c.stats.size > 1) Text("Цены в разных валютах не пересчитываются по сегодняшнему курсу: это фактически уплаченные суммы.",
                color = C.Dim, fontSize = 12.sp)
            if (c.stores.size > 1) {
                Head("Сравнение магазинов")
                ZCard {
                    c.stores.forEach { s ->
                        Row(Modifier.fillMaxWidth().clickable { onStore(s.storeKey) }.padding(vertical = 6.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text(s.store, color = C.Text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("покупок ${s.count} · мин. ${money(s.min, s.currency)}", color = C.Dim, fontSize = 12.sp)
                            }
                            Text("в среднем ${money(s.avg, s.currency)}", color = C.Text, fontSize = 13.sp)
                        }
                    }
                }
            }
            if (tl.isNotEmpty()) {
                Head("История цен")
                ZCard {
                    tl.take(60).forEach { (o, dl) ->
                        Row(Modifier.fillMaxWidth().clickable { onReceipt(o.receiptId) }.padding(vertical = 6.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text("${day(o.date)} · ${o.store}", color = C.Text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(listOfNotNull(o.source.label,
                                    if (o.qty != 1.0) "кол-во ${fmtQty(o.qty)}, сумма ${money(o.sum, o.currency)}" else null,
                                    ZeniCollection.perUnit(p, o.price)?.let { (v, u) -> "${money(v, o.currency)} за $u" }).joinToString(" · "),
                                    color = C.Dim, fontSize = 12.sp)
                                if (dl != null) Text(deltaLine(dl, o.currency), color = deltaColor(dl), fontSize = 12.sp)
                                // PRICE-002: скидка и обычная цена этой покупки; разница обычных цен — если известна у обеих
                                listOfNotNull(PriceIntel.obsNote(o) { money(it, o.currency) },
                                    dl?.regular?.let { r -> if (r.dir == PriceIntel.Dir.SAME) "обычная цена не изменилась" else "обычная " + PriceIntel.deltaText(r) { money(it, o.currency) } })
                                    .takeIf { it.isNotEmpty() }?.let { Text("% " + it.joinToString(" · "), color = C.Dim, fontSize = 12.sp) }
                            }
                            Text(money(o.price, o.currency), color = C.Text, fontSize = 14.sp)
                        }
                        if (o.opId != null) Text("Операция", color = C.Gold, fontSize = 12.sp,
                            modifier = Modifier.clickable { onOp(o.opId) }.padding(bottom = 4.dp))
                    }
                }
            }
            if (c.variants.isNotEmpty()) {
                Head("Другие фасовки")
                ZCard {
                    Text("Похожие по названию — это разные товары. Сравнивать удобнее по цене за килограмм или литр.", color = C.Dim, fontSize = 12.sp)
                    c.variants.forEach { v ->
                        Row(Modifier.fillMaxWidth().clickable { onProduct(v.product.id) }.padding(vertical = 6.dp)) {
                            Text("${v.title} ${v.size}".trim(), color = C.Text, fontSize = 14.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(if (v.perUnit != null && v.currency != null) "${money(v.perUnit, v.currency)} за ${v.unit}" else "нет цены",
                                color = C.Dim, fontSize = 13.sp)
                        }
                    }
                    c.prices.firstOrNull()?.perUnit?.let { pu ->
                        Text("Этот товар: ${money(pu, c.prices.first().currency)} за ${c.prices.first().unit}", color = C.Text, fontSize = 13.sp)
                    }
                }
            }
            if (c.categories.isNotEmpty()) ZCard { Text("Категории в учёте", color = C.Dim, fontSize = 12.sp); Text(c.categories.joinToString(", "), color = C.Text, fontSize = 14.sp) }
            if (c.aliases.isNotEmpty()) ZCard {
                Text("Другие написания", color = C.Dim, fontSize = 12.sp)
                c.aliases.take(20).forEach { a ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(a, color = C.Text, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        // ошибочно склеенный товар (например, «Маргарита» под «Пепперони») — отделить обратно
                        Text("Другой товар", color = C.Gold, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clip(RoundedCornerShape(50)).clickable { splitAsk = a }.padding(horizontal = 10.dp, vertical = 6.dp))
                    }
                }
            }
            Spacer(Modifier.navigationBarsPadding().height(16.dp))
        }
    }
}

private fun fmtQty(v: Double) = if (v == Math.floor(v)) v.toLong().toString() else "%.3f".format(v).trimEnd('0').trimEnd('.', ',')

@Composable
private fun StoreCardView(c: ZeniCollection.StoreCard, onBack: () -> Unit, onReceipt: (String) -> Unit) {
    Column(Modifier.fillMaxSize().background(C.Bg)) {
        ZeniTop(c.name, "магазин", onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ZCard {
                c.type?.let { KV("Тип", it) }
                KV("Чеков", "${c.receipts}")
                c.totals.forEach { (cur, v) -> KV("Всего по чекам, $cur", money(v, cur)) }
                c.average.forEach { (cur, v) -> KV("Средний чек, $cur", money(v, cur)) }
                if (c.first > 0) KV("Первая покупка", day(c.first))
                if (c.last > 0) KV("Последняя покупка", day(c.last))
                if (c.merchant == null) Text("Профиля продавца в базе знаний нет или написание относится к нескольким профилям — показаны чеки с этим названием.",
                    color = C.Dim, fontSize = 12.sp)
            }
            if (c.topProducts.isNotEmpty()) {
                Head("Часто покупаемое")
                ZCard { c.topProducts.forEach { (n, k) -> KV(n, "× $k") } }
            }
            if (c.categories.isNotEmpty()) ZCard { Text("Категории в учёте", color = C.Dim, fontSize = 12.sp); Text(c.categories.joinToString(", "), color = C.Text, fontSize = 14.sp) }
            if (c.rules.isNotEmpty()) ZCard { Text("Ваши правила", color = C.Dim, fontSize = 12.sp); c.rules.forEach { Text(it, color = C.Text, fontSize = 13.sp) } }
            if (c.aliases.isNotEmpty()) ZCard { Text("Варианты написания", color = C.Dim, fontSize = 12.sp); c.aliases.take(20).forEach { Text(it, color = C.Text, fontSize = 13.sp) } }
            if (c.list.isNotEmpty()) {
                Head("Чеки")
                ZCard {
                    c.list.take(40).forEach { r ->
                        Row(Modifier.fillMaxWidth().clickable { onReceipt(r.id) }.padding(vertical = 6.dp)) {
                            Text(day(r.date), color = C.Text, fontSize = 14.sp, modifier = Modifier.weight(1f))
                            Text(money(r.total, r.currency), color = C.Text, fontSize = 14.sp)
                        }
                    }
                    if (c.list.size > 40) Text("…и ещё ${c.list.size - 40}", color = C.Dim, fontSize = 12.sp)
                }
            }
            Spacer(Modifier.navigationBarsPadding().height(16.dp))
        }
    }
}

/** «▲ +10 ₸ / +12,5% · было 80 ₸» — направление словом-символом, не только цветом */
internal fun deltaLine(d: PriceIntel.Delta, cur: String): String = when (d.dir) {
    PriceIntel.Dir.SAME -> "= без изменений · было ${money(d.prev.price, cur)}"
    PriceIntel.Dir.UP -> "▲ ${PriceIntel.deltaText(d) { money(it, cur) }} · было ${money(d.prev.price, cur)}"
    PriceIntel.Dir.DOWN -> "▼ ${PriceIntel.deltaText(d) { money(it, cur) }} · было ${money(d.prev.price, cur)}"
}

@Composable
internal fun deltaColor(d: PriceIntel.Delta) = when (d.dir) { PriceIntel.Dir.UP -> C.Expense; PriceIntel.Dir.DOWN -> C.Mint; else -> C.Dim }

/** График цены по реальным датам (одна валюта): ось X — время, не порядковый номер покупки */
@Composable
private fun PriceChart(pts: List<PriceIntel.Obs>) {
    val gold = C.Gold; val grid = C.Dim.copy(alpha = 0.3f)
    val minP = pts.minOf { it.price }; val maxP = pts.maxOf { it.price }
    val t0 = pts.first().date; val t1 = pts.last().date
    Column {
        androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(120.dp)) {
            val span = (maxP - minP).takeIf { it > 0 } ?: 1.0
            val tspan = (t1 - t0).takeIf { it > 0 } ?: 1L
            fun x(t: Long) = if (t1 == t0) size.width / 2 else ((t - t0).toFloat() / tspan) * (size.width - 16f) + 8f
            fun y(v: Double) = (size.height - 8f) - ((v - minP) / span).toFloat() * (size.height - 16f)
            listOf(minP, maxP).forEach { v -> drawLine(grid, androidx.compose.ui.geometry.Offset(0f, y(v)), androidx.compose.ui.geometry.Offset(size.width, y(v)), 1f) }
            for (i in 1 until pts.size) drawLine(gold, androidx.compose.ui.geometry.Offset(x(pts[i - 1].date), y(pts[i - 1].price)),
                androidx.compose.ui.geometry.Offset(x(pts[i].date), y(pts[i].price)), 4f)
            pts.forEach { drawCircle(gold, 6f, androidx.compose.ui.geometry.Offset(x(it.date), y(it.price))) }
        }
        Row(Modifier.fillMaxWidth()) {
            Text(day(t0), color = C.Dim, fontSize = 11.sp, modifier = Modifier.weight(1f))
            Text(day(t1), color = C.Dim, fontSize = 11.sp)
        }
    }
}
