package com.kurmashev.moneta.ui

import android.app.Activity
import android.app.DatePickerDialog
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import com.kurmashev.moneta.MonetaApp
import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.google.GoogleApiException
import com.kurmashev.moneta.push.PushProcessor
import com.kurmashev.moneta.receipt.ReceiptAi
import com.kurmashev.moneta.receipt.ReceiptData
import com.kurmashev.moneta.receipt.ReceiptImage
import com.kurmashev.moneta.receipt.ReceiptItem
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private sealed class ScanState {
    object Idle : ScanState()
    data class Working(val text: String) : ScanState()
    data class Review(val jpeg: ByteArray, val data: ReceiptData) : ScanState()
    data class Failed(val jpeg: ByteArray, val message: String, val badKey: Boolean) : ScanState()
}

/** Вкладка «Чек»: сканирование → распознавание → проверка → сохранение */
@Composable
fun ScanScreen() {
    val ctx = LocalContext.current
    val prefs = MonetaApp.instance.prefs
    val dao = MonetaApp.dao
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf<ScanState>(ScanState.Idle) }
    var key by remember { mutableStateOf(prefs.geminiKey) }
    var settings by remember { mutableStateOf(false) }
    val cats by Store.categories.collectAsState()
    val receipts by remember { dao.receipts() }.collectAsState(emptyList())

    fun runAi(jpeg: ByteArray) {
        state = ScanState.Working("Нейросеть читает чек…")
        scope.launch {
            try {
                val names = cats.filter { it.type == OpType.EXPENSE && it.parentId == null }.map { it.name }
                val data = ReceiptAi.recognize(prefs.geminiKey, prefs.geminiModel, jpeg, names) { st ->
                    scope.launch { state = ScanState.Working(st) }
                }
                state = if (data.items.isEmpty() && data.total <= 0)
                    ScanState.Failed(jpeg, "Нейросеть не нашла на фото чек. Переснимите ровнее и при хорошем свете — или заполните вручную.", false)
                else ScanState.Review(jpeg, data)
            } catch (e: ReceiptAi.AiException) {
                state = ScanState.Failed(jpeg, e.message ?: "", e.badKey)
            } catch (e: Exception) {
                state = ScanState.Failed(jpeg, "Не получилось: ${e.message}", false)
            }
        }
    }

    fun recognize(uri: Uri) {
        state = ScanState.Working("Готовлю фото…")
        scope.launch {
            try { runAi(ReceiptImage.prepare(ctx, uri)) }
            catch (e: Exception) {
                state = ScanState.Idle
                Toast.makeText(ctx, "Не удалось открыть фото: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    fun manual(jpeg: ByteArray) {
        val first = PushProcessor.pickCategory(cats, OpType.EXPENSE, null)?.name ?: "Другое"
        state = ScanState.Review(jpeg, ReceiptData("", "", "", 0.0, "", listOf(ReceiptItem("Покупка", 1.0, 0.0, 0.0, first))))
    }

    val scanLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) {
            GmsDocumentScanningResult.fromActivityResultIntent(r.data)?.pages?.firstOrNull()?.imageUri?.let { recognize(it) }
        }
    }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) recognize(uri)
    }

    fun startScan() {
        val activity = ctx as? Activity ?: return
        val options = GmsDocumentScannerOptions.Builder()
            .setGalleryImportAllowed(true)
            .setPageLimit(1)
            .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG)
            .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
            .build()
        GmsDocumentScanning.getClient(options).getStartScanIntent(activity)
            .addOnSuccessListener { scanLauncher.launch(IntentSenderRequest.Builder(it).build()) }
            .addOnFailureListener {
                // Нет сканера Google Play — берём фото из галереи
                Toast.makeText(ctx, "Сканер недоступен, выберите фото чека", Toast.LENGTH_SHORT).show()
                galleryLauncher.launch("image/*")
            }
    }

    when (val s = state) {
        is ScanState.Review -> ReviewReceipt(s.jpeg, s.data, cats, onCancel = { state = ScanState.Idle }) { state = ScanState.Idle }
        else -> Column(Modifier.fillMaxSize()) {
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                    .background(C.Header).statusBarsPadding().padding(vertical = 14.dp)
            ) {
                Text("Сканер чеков", color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.align(Alignment.Center))
                IconButton({ settings = true }, Modifier.align(Alignment.CenterEnd)) {
                    Icon(Icons.Filled.Settings, "Настройки нейросети", tint = C.Text)
                }
            }
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (key.isEmpty()) item { KeySetup { key = it } }
                else {
                    item {
                        Button(
                            onClick = { startScan() }, enabled = s !is ScanState.Working,
                            modifier = Modifier.fillMaxWidth().height(64.dp), shape = RoundedCornerShape(18.dp)
                        ) {
                            Icon(Icons.Filled.DocumentScanner, null); Spacer(Modifier.width(10.dp))
                            Text("Сканировать чек", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    item {
                        OutlinedButton({ galleryLauncher.launch("image/*") }, Modifier.fillMaxWidth(),
                            enabled = s !is ScanState.Working, shape = RoundedCornerShape(14.dp)) {
                            Icon(Icons.Filled.Image, null, tint = C.Mint); Spacer(Modifier.width(8.dp))
                            Text("Фото или скриншот из галереи", color = C.Text)
                        }
                    }
                    if (s is ScanState.Failed) item {
                        Column(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Card).padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("Чек не распознан", color = C.Gold, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                            Text(s.message, color = C.Text, fontSize = 15.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (s.badKey) Button({ settings = true }, Modifier.weight(1f)) { Text("Изменить ключ") }
                                else Button({ runAi(s.jpeg) }, Modifier.weight(1f)) { Text("Повторить") }
                                OutlinedButton({ manual(s.jpeg) }, Modifier.weight(1f)) { Text("Вручную", color = C.Text) }
                            }
                            TextButton({ state = ScanState.Idle }) { Text("Отмена", color = C.Dim) }
                        }
                    }
                    if (s is ScanState.Working) item {
                        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(color = C.Gold, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.width(14.dp)); Text(s.text, color = C.Text, fontSize = 16.sp)
                        }
                    }
                }
                if (receipts.isNotEmpty()) {
                    item { Text("Сохранённые чеки", color = C.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold) }
                    items(receipts, key = { it.id }) { r -> ReceiptRow(r) }
                }
            }
        }
    }

    if (settings) KeyDialog(onClose = { settings = false; key = prefs.geminiKey })
}

@Composable
private fun KeySetup(onSaved: (String) -> Unit) {
    val ctx = LocalContext.current
    var k by remember { mutableStateOf("") }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Card).padding(14.dp)) {
        Text("Подключите нейросеть", color = C.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        Text(
            "Чеки читает нейросеть Google Gemini. Нужен ваш личный ключ (у Google есть бесплатный уровень):\n" +
                "1. Откройте aistudio.google.com/apikey и войдите своим Google-аккаунтом.\n" +
                "2. Нажмите «Create API key» и скопируйте ключ.\n" +
                "3. Вставьте его сюда.\n\n" +
                "Ключ хранится только на этом телефоне. В Google уходит только фото чека.",
            color = C.Dim, fontSize = 14.sp
        )
        Spacer(Modifier.height(8.dp))
        OutlinedButton({ ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/apikey"))) }) {
            Text("Открыть aistudio.google.com", color = C.Mint)
        }
        Spacer(Modifier.height(8.dp))
        BasicField(k, { k = it }, "Ключ Gemini API (AIza…)", Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Button({ if (k.isNotBlank()) { MonetaApp.instance.prefs.geminiKey = k; onSaved(k.trim()) } },
            Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) { Text("Сохранить ключ") }
    }
}

@Composable
private fun KeyDialog(onClose: () -> Unit) {
    val prefs = MonetaApp.instance.prefs
    var k by remember { mutableStateOf(prefs.geminiKey) }
    var m by remember { mutableStateOf(prefs.geminiModel) }
    AlertDialog(
        onDismissRequest = onClose, containerColor = C.Card,
        title = { Text("Нейросеть для чеков", color = C.Text) },
        text = {
            Column {
                BasicField(k, { k = it }, "Ключ Gemini API", Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                BasicField(m, { m = it }, "Модель (пусто = ${ReceiptAi.DEFAULT_MODELS.first()})", Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                Text("Модель менять не обязательно — если она устареет, приложение само попробует запасные.",
                    color = C.Dim, fontSize = 12.sp)
            }
        },
        confirmButton = { TextButton({ prefs.geminiKey = k.trim(); prefs.geminiModel = m.trim(); onClose() }) { Text("Сохранить", color = C.Gold) } },
        dismissButton = { TextButton(onClose) { Text("Отмена", color = C.Dim) } }
    )
}

@Composable
private fun ReceiptRow(r: ReceiptEntity) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Card).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Receipt, null, tint = C.Gold)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(r.store, color = C.Text, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(dayTitle(r.date) + if (r.driveFileId != null) " · на Диске ✓" else "", color = C.Dim, fontSize = 13.sp)
        }
        Text(money(r.total, r.currency), color = C.Text, fontWeight = FontWeight.Medium)
    }
}

// ======================= Проверка распознанного чека =======================

@Composable
private fun ReviewReceipt(
    jpeg: ByteArray, data: ReceiptData, cats: List<CategoryEntity>,
    onCancel: () -> Unit, onSaved: () -> Unit
) {
    val ctx = LocalContext.current
    val dao = MonetaApp.dao
    val prefs = MonetaApp.instance.prefs
    val base = prefs.baseCurrency
    val scope = rememberCoroutineScope()
    val accounts by Store.accounts.collectAsState()
    val expenseCats = cats.filter { it.type == OpType.EXPENSE && it.parentId == null }

    var store by remember { mutableStateOf(data.store) }
    var currency by remember { mutableStateOf(data.currency.ifEmpty { base }) }
    var totalText by remember { mutableStateOf(money(data.total).replace(" ", "")) }
    var date by remember {
        mutableLongStateOf(
            try {
                val d = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(data.date)!!
                if (Rates.day(d.time) == Rates.day(System.currentTimeMillis())) System.currentTimeMillis()
                else Calendar.getInstance().apply { time = d; set(Calendar.HOUR_OF_DAY, 12) }.timeInMillis
            } catch (_: Exception) { System.currentTimeMillis() }
        )
    }
    // Категории позиций: то, что предложила нейросеть, приводим к реальным категориям пользователя
    val items = remember {
        mutableStateListOf(*data.items.map { i ->
            val c = expenseCats.firstOrNull { it.name.equals(i.category, true) }
                ?: PushProcessor.pickCategory(cats, OpType.EXPENSE, null)
            i.copy(category = c?.name ?: i.category)
        }.toTypedArray())
    }
    var account by remember(accounts) {
        mutableStateOf(
            accounts.firstOrNull { it.id == prefs.lastAccountId && it.currency == currency }
                ?: accounts.firstOrNull { it.currency == currency }
                ?: accounts.firstOrNull { it.id == prefs.lastAccountId } ?: accounts.firstOrNull()
        )
    }
    var accMenu by remember { mutableStateOf(false) }
    var catMenuFor by remember { mutableStateOf(-1) }
    var showPhoto by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }

    val total = evalExpr(totalText) ?: 0.0
    val split = ReceiptAi.split(items, total)

    // Трата из уведомления банка на ту же сумму (±2 дня) — чек привяжется к ней, а не создаст дубль
    val allOps by Store.ops.collectAsState()
    val curNow = currency.trim().uppercase()
    val candidates = remember(allOps, total, curNow, date) {
        allOps.filter {
            it.type == OpType.EXPENSE && it.receiptId == null && it.currency == curNow &&
                kotlin.math.abs(it.amount - total) < 0.011 && kotlin.math.abs(it.date - date) <= 2 * 86_400_000L
        }.sortedBy { kotlin.math.abs(it.date - date) }
    }
    var linkId by remember(candidates) { mutableStateOf(candidates.firstOrNull()?.id) }
    val linkTo = candidates.firstOrNull { it.id == linkId }

    fun save() {
        val acc = account ?: run { Toast.makeText(ctx, "Выберите счёт", Toast.LENGTH_SHORT).show(); return }
        if (total <= 0) { Toast.makeText(ctx, "Проверьте итог", Toast.LENGTH_SHORT).show(); return }
        saving = true
        scope.launch {
            val id = newId()
            val path = ReceiptImage.save(ctx, id, jpeg)
            val t = linkTo
            if (t != null) {
                // ---- Привязка к существующей трате: товары и категории добавляются к ней ----
                val byCat = LinkedHashMap<String, Double>()
                split.forEach { (name, amt) ->
                    val c = expenseCats.firstOrNull { it.name == name } ?: PushProcessor.pickCategory(cats, OpType.EXPENSE, null) ?: return@forEach
                    byCat[c.id] = (byCat[c.id] ?: 0.0) + amt
                }
                val k = if (total > 0) t.amount / total else 1.0     // на случай копеечной разницы
                val parts = byCat.entries.toList()
                val others = parts.drop(1).map { (catId, amt) -> catId to Math.round(amt * k * 100) / 100.0 }
                val mainAmount = Math.round((t.amount - others.sumOf { it.second }) * 100) / 100.0
                val now = System.currentTimeMillis()
                dao.upsertOperation(t.copy(categoryId = parts.firstOrNull()?.key ?: t.categoryId, amount = mainAmount,
                    amountBase = mainAmount * t.rate, receiptId = id, comment = store.ifBlank { t.comment }, updatedAt = now))
                others.forEach { (catId, amt) ->
                    dao.upsertOperation(OperationEntity(
                        type = OpType.EXPENSE, amount = amt, currency = t.currency, amountBase = amt * t.rate, rate = t.rate,
                        accountId = t.accountId, categoryId = catId, date = t.date, comment = store.ifBlank { t.comment },
                        source = Source.RECEIPT, receiptId = id, tripId = t.tripId
                    ))
                }
                dao.upsertReceipt(
                    ReceiptEntity(id = id, date = t.date, store = store.trim(), total = total, currency = t.currency, accountId = t.accountId,
                        imagePath = path, itemsJson = ReceiptAi.itemsToJson(items))
                )
                Toast.makeText(ctx, "Чек привязан к трате из уведомления — без дубля", Toast.LENGTH_SHORT).show()
                onSaved()
                return@launch
            }
            val cur = currency.trim().uppercase().ifEmpty { acc.currency }
            // Чек в одной валюте, счёт в другой (например, баты с тенговой карты) → пересчёт в валюту счёта
            val toAcc = if (cur == acc.currency) 1.0 else Rates.rate(dao, date, cur, acc.currency) ?: 1.0
            val accToBase = if (acc.currency == base) 1.0 else Rates.rate(dao, date, acc.currency, base) ?: 1.0
            val byCat = LinkedHashMap<String, Double>()
            split.forEach { (name, amt) ->
                val c = expenseCats.firstOrNull { it.name == name } ?: PushProcessor.pickCategory(cats, OpType.EXPENSE, null) ?: return@forEach
                byCat[c.id] = (byCat[c.id] ?: 0.0) + amt
            }
            byCat.forEach { (catId, amt) ->
                val inAcc = Math.round(amt * toAcc * 100) / 100.0
                dao.upsertOperation(
                    OperationEntity(
                        type = OpType.EXPENSE, amount = inAcc, currency = acc.currency, amountBase = inAcc * accToBase,
                        rate = accToBase, accountId = acc.id, categoryId = catId, date = date,
                        comment = if (cur == acc.currency) store else "$store (${moneyRaw(amt, cur)})",
                        source = Source.RECEIPT, receiptId = id, tripId = prefs.activeTripId.ifEmpty { null }
                    )
                )
            }
            dao.upsertReceipt(
                ReceiptEntity(id = id, date = date, store = store.trim(), total = total, currency = cur, accountId = acc.id,
                    imagePath = path, itemsJson = ReceiptAi.itemsToJson(items))
            )
            prefs.lastAccountId = acc.id
            Toast.makeText(ctx, "Чек сохранён: ${byCat.size} ${if (byCat.size == 1) "операция" else "операции"}", Toast.LENGTH_SHORT).show()
            onSaved()
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                .background(C.Header).statusBarsPadding().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onCancel) { Icon(Icons.Filled.Close, "Отмена", tint = C.Text) }
            Text("Проверьте чек", color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            IconButton({ showPhoto = !showPhoto }) { Icon(Icons.Filled.Image, "Фото", tint = C.Text) }
        }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (showPhoto) item {
                val bmp = remember(jpeg) { BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size)?.asImageBitmap() }
                if (bmp != null) Image(bmp, "Чек", Modifier.fillMaxWidth().heightIn(max = 520.dp).clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Fit)
            }
            item {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Card).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BasicField(store, { store = it }, "Магазин", Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        BasicField(totalText, { totalText = it }, "Итог", Modifier.weight(1f))
                        BasicField(currency, { currency = it.uppercase().take(3) }, "Валюта", Modifier.width(90.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val cal = Calendar.getInstance().apply { timeInMillis = date }
                        OutlinedButton({
                            DatePickerDialog(ctx, { _, y, mo, d ->
                                date = Calendar.getInstance().apply { timeInMillis = date; set(y, mo, d) }.timeInMillis
                            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
                        }, Modifier.weight(1f)) {
                            Icon(Icons.Filled.CalendarMonth, null, tint = C.Mint); Spacer(Modifier.width(6.dp))
                            Text(dayTitle(date).substringBefore(","), color = C.Text, maxLines = 1)
                        }
                        Box(Modifier.weight(1f)) {
                            OutlinedButton({ accMenu = true }, Modifier.fillMaxWidth()) {
                                Text(account?.let { "${it.name} · ${symbol(it.currency)}" } ?: "Счёт?", color = C.Text, maxLines = 1)
                            }
                            DropdownMenu(accMenu, { accMenu = false }) {
                                accounts.forEach { a ->
                                    DropdownMenuItem(text = { Text("${a.name} · ${symbol(a.currency)}") }, onClick = { account = a; accMenu = false })
                                }
                            }
                        }
                    }
                    if (account != null && account!!.currency != currency.uppercase())
                        Text("Чек в ${currency.uppercase()}, счёт в ${account!!.currency} — суммы пересчитаются по курсу на дату чека",
                            color = C.Gold, fontSize = 12.sp)
                }
            }
            // Итог по категориям — так чек и запишется
            item {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.CardHi).padding(12.dp)) {
                    Text("Запишется как", color = C.Dim, fontSize = 13.sp)
                    split.forEach { (name, amt) ->
                        val c = expenseCats.firstOrNull { it.name == name }
                        Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            CatIcon(c?.icon ?: "other", c?.color ?: 0xFF9AA5A0, 30)
                            Spacer(Modifier.width(10.dp))
                            Text(name, color = C.Text, modifier = Modifier.weight(1f))
                            Text(money(amt, currency.uppercase()), color = C.Text, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
            item { Text("Позиции (${items.size}) — нажмите на категорию, чтобы сменить", color = C.Dim, fontSize = 13.sp) }
            itemsIndexed(items) { i, it ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(C.Card).padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(it.name, color = C.Text, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Box {
                            Text(it.category + " ▾", color = C.Mint, fontSize = 13.sp,
                                modifier = Modifier.clickable { catMenuFor = i }.padding(vertical = 2.dp))
                            DropdownMenu(catMenuFor == i, { catMenuFor = -1 }) {
                                expenseCats.forEach { c ->
                                    DropdownMenuItem(text = { Text(c.name) }, onClick = { items[i] = it.copy(category = c.name); catMenuFor = -1 })
                                }
                            }
                        }
                    }
                    Text(money(it.sum), color = C.Text)
                    IconButton({ items.removeAt(i) }) { Icon(Icons.Filled.Close, "Убрать", tint = C.Dim, modifier = Modifier.size(18.dp)) }
                }
            }
        }
        // ---- Найдена такая же трата из уведомления ----
        if (candidates.isNotEmpty()) Column(Modifier.fillMaxWidth().background(C.Card).padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text("Эта покупка уже записана из уведомления банка:", color = C.Text, fontSize = 13.sp)
            candidates.take(3).forEach { o ->
                val sel = o.id == linkId
                Row(Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(12.dp))
                    .background(if (sel) C.Gold.copy(alpha = 0.15f) else C.CardHi)
                    .clickable { linkId = if (sel) null else o.id }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(sel, { linkId = if (sel) null else o.id }, colors = RadioButtonDefaults.colors(selectedColor = C.Gold))
                    Column(Modifier.weight(1f)) {
                        Text("−${money(o.amount, o.currency)} · ${o.comment.ifBlank { "без описания" }}", color = C.Text, fontSize = 14.sp)
                        Text(dayTitle(o.date) + " " + SimpleDateFormat("HH:mm", Locale.US).format(java.util.Date(o.date)), color = C.Dim, fontSize = 12.sp)
                    }
                }
            }
            Text(if (linkTo != null) "Чек добавит к ней товары и категории — второй траты не будет." else "Чек сохранится отдельной тратой.",
                color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
        }
        Row(Modifier.fillMaxWidth().background(C.Card).padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onCancel, Modifier.weight(1f).height(52.dp), shape = RoundedCornerShape(14.dp)) {
                Text("Пропустить", color = C.Text)
            }
            Button({ save() }, Modifier.weight(1f).height(52.dp), enabled = !saving && split.isNotEmpty(), shape = RoundedCornerShape(14.dp)) {
                Text(if (linkTo != null) "Привязать чек" else "Сохранить", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
