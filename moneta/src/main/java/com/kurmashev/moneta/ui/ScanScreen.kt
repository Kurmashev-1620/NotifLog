package com.kurmashev.moneta.ui

import android.app.Activity
import com.kurmashev.moneta.knowledge.PriceIntel
import android.app.DatePickerDialog
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.kurmashev.moneta.push.PushProcessor
import com.kurmashev.moneta.google.SyncWorker
import com.kurmashev.moneta.receipt.*
import com.kurmashev.moneta.knowledge.SmartClassifier
import com.kurmashev.moneta.knowledge.MerchantName
import com.kurmashev.moneta.knowledge.MerchantIdentity
import com.kurmashev.moneta.knowledge.ReceiptMerchant
import com.kurmashev.moneta.knowledge.KnMerchant
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Подпись и цвет статуса чека — реальные этапы, без выдуманных процентов */
fun receiptStatusText(s: String): Pair<String, Color> = when (s) {
    ReceiptStatus.QUEUED -> "в очереди" to C.Dim
    ReceiptStatus.PROCESSING -> "распознаётся…" to C.Gold
    ReceiptStatus.WAITING_NETWORK -> "в очереди · ждёт связи" to C.Dim
    ReceiptStatus.RETRY -> "в очереди · повторю сам" to C.Dim
    ReceiptStatus.READY -> "на проверку" to C.Gold
    ReceiptStatus.FAILED -> "ошибка" to C.Expense
    ReceiptStatus.REJECTED -> "отклонён" to C.Dim
    ReceiptStatus.HOLD -> "ждёт решения" to C.Gold
    else -> "сохранён" to C.Income
}

private enum class RFilter(val title: String) { ALL("Все"), WORK("Обработка"), REVIEW("Проверка"), ERR("Ошибки"), ARCHIVE("Архив") }

/** Последнее число пар возможных повторов — чтобы карточка на вкладке «Чек» не появлялась с задержкой */
private object DupCount { var last = 0 }

/** Вкладка «Чек»: съёмка → очередь → проверка. Распознавание идёт в фоне — экран можно закрыть. */
@Composable
fun ScanScreen(onOpen: (String) -> Unit, onDups: () -> Unit = {}) {
    val ctx = LocalContext.current
    val prefs = MonetaApp.instance.prefs
    val dao = MonetaApp.dao
    var key by remember { mutableStateOf(prefs.geminiKey) }
    var settings by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(0) }
    var filter by remember { mutableStateOf(RFilter.ALL) }
    val receipts by remember { dao.receipts() }.collectAsState(emptyList())
    // RECEIPT-001: сколько пар возможных повторов ждут решения
    // считается в фоне (PERF-002); пока считается — прежнее число. Пустой список = чеки ещё читаются
    var dupCount by remember { mutableIntStateOf(DupCount.last) }
    LaunchedEffect(receipts) {
        if (receipts.isEmpty()) return@LaunchedEffect
        dupCount = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            val d = DupDecisions.all(); ReceiptDup.pairs(receipts) { a, b -> DupDecisions.isDifferent(a, b, d) }.size
        }
        DupCount.last = dupCount
    }
    // RECEIPT-003: очень похожий снимок — спросить, отправлять ли в нейросеть
    var similar by remember { mutableStateOf<ReceiptQueue.Added.Similar?>(null) }
    // 15.12.2026: чек «распознаётся», а распознавание не идёт (задачу остановил Android) — перезапустить
    LaunchedEffect(Unit) { while (true) { try { ReceiptQueue.unstick(ctx.applicationContext) } catch (_: Exception) {}; kotlinx.coroutines.delay(30_000) } }

    fun add(uri: Uri) {
        saving++
        // сохранение — в общей области приложения: если экран закроют в эту секунду, фото всё равно запишется
        ReceiptQueue.scope.launch {
            val res = try { ReceiptQueue.add(ctx.applicationContext, uri) } catch (e: Exception) { e }
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                saving--
                when (res) {
                    is ReceiptQueue.Added.Ok -> Toast.makeText(ctx, "Чек сохранён — распознаётся в фоне. Можно снимать следующий.", Toast.LENGTH_LONG).show()
                    is ReceiptQueue.Added.Similar -> similar = res
                    is ReceiptQueue.Added.Duplicate -> Toast.makeText(ctx,
                        "Этот снимок уже загружен: ${res.existing.store.ifBlank { "чек" }}, ${dayTitle(res.existing.date)}", Toast.LENGTH_LONG).show()
                    is Exception -> Toast.makeText(ctx, "Не удалось сохранить фото: ${res.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val scanLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) {
            GmsDocumentScanningResult.fromActivityResultIntent(r.data)?.pages?.firstOrNull()?.imageUri?.let { add(it) }
        }
    }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        uris.forEach { add(it) }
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
                Toast.makeText(ctx, "Сканер недоступен, выберите фото чека", Toast.LENGTH_SHORT).show()
                galleryLauncher.launch("image/*")
            }
    }

    val working = receipts.filter { it.status in ReceiptStatus.ACTIVE }
    val review = receipts.filter { it.status == ReceiptStatus.READY || it.status == ReceiptStatus.HOLD }
    val errors = receipts.filter { it.status == ReceiptStatus.FAILED }
    val archive = receipts.filter { it.status == ReceiptStatus.CONFIRMED || it.status == ReceiptStatus.REJECTED }
    val shown = when (filter) {
        RFilter.ALL -> review + errors + working + archive        // сначала то, что требует внимания
        RFilter.WORK -> working
        RFilter.REVIEW -> review
        RFilter.ERR -> errors
        RFilter.ARCHIVE -> archive
    }

    val bgAnchor = rememberBackdropAnchor()
    Column(Modifier.fillMaxSize().backdropRoot(bgAnchor)) {
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                .background(C.Header).statusBarsPadding().padding(vertical = 14.dp)
        ) {
            Text("Сканер чеков", color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.align(Alignment.Center))
            IconButton({ settings = true }, Modifier.align(Alignment.CenterEnd)) { Icon(Icons.Filled.Settings, "Настройки нейросети", tint = C.Text) }
        }
        val scanList = androidx.compose.foundation.lazy.rememberLazyListState()
        LazyColumn(Modifier.fillMaxSize().imePadding().backdropList(bgAnchor, scanList), state = scanList,
            contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (key.isEmpty()) item { KeySetup { key = it } }
            else {
                item {
                    Button({ startScan() }, Modifier.fillMaxWidth().height(64.dp), shape = RoundedCornerShape(18.dp)) {
                        Icon(Icons.Filled.DocumentScanner, null); Spacer(Modifier.width(10.dp))
                        Text("Сканировать чек", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                item {
                    OutlinedButton({ galleryLauncher.launch("image/*") }, Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                        Icon(Icons.Filled.Image, null, tint = C.Mint); Spacer(Modifier.width(8.dp))
                        Text("Фото или скриншот из галереи", color = C.Text)
                    }
                }
                if (saving > 0) item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(color = C.Gold, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp)); Text("Сохраняю фото…", color = C.Dim, fontSize = 14.sp)
                    }
                }
            }
            if (receipts.isNotEmpty()) {
                item {
                    // UI-003: карточки-счётчики и есть фильтры. Повторное нажатие — снова все чеки
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        fun toggle(f: RFilter) { filter = if (filter == f) RFilter.ALL else f }
                        Counter("Обработка", working.size, C.Dim, filter == RFilter.WORK, Modifier.weight(1f)) { toggle(RFilter.WORK) }
                        Counter("Проверка", review.size, C.Gold, filter == RFilter.REVIEW, Modifier.weight(1f)) { toggle(RFilter.REVIEW) }
                        Counter("Ошибки", errors.size, C.Expense, filter == RFilter.ERR, Modifier.weight(1f)) { toggle(RFilter.ERR) }
                    }
                }
                item {
                    // заголовок списка: что показано; «Все чеки» — сброс фильтра; «Архив» — сохранённые и отклонённые
                    Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(when (filter) { RFilter.ALL -> "Все чеки"; RFilter.WORK -> "В обработке"; RFilter.REVIEW -> "На проверке"
                            RFilter.ERR -> "С ошибками"; RFilter.ARCHIVE -> "Архив" } + " · ${shown.size}",
                            color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        if (filter != RFilter.ARCHIVE && archive.isNotEmpty())
                            Text("Архив", color = C.Gold, fontSize = 13.sp, modifier = Modifier.clip(RoundedCornerShape(50))
                                .clickable { filter = RFilter.ARCHIVE }.padding(horizontal = 10.dp, vertical = 6.dp))
                        if (filter != RFilter.ALL)
                            Text("Все чеки", color = C.Gold, fontSize = 13.sp, modifier = Modifier.clip(RoundedCornerShape(50))
                                .clickable { filter = RFilter.ALL }.padding(horizontal = 10.dp, vertical = 6.dp))
                    }
                }
                if (dupCount > 0) item {
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Card)
                        .border(1.dp, ZC.Warn.copy(alpha = 0.5f), RoundedCornerShape(14.dp)).clickable(onClick = onDups).padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Text("⚠", color = ZC.Warn, fontSize = 16.sp)
                        Column(Modifier.weight(1f).padding(start = 10.dp)) {
                            Text("Возможные дубликаты · $dupCount", color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                            Text("Проверить и решить: разные покупки или повтор", color = C.Dim, fontSize = 12.sp)
                        }
                        Icon(Icons.Filled.ChevronRight, null, tint = C.Dim)
                    }
                }
                if (shown.isEmpty()) item { Text("Пусто", color = C.Dim, fontSize = 14.sp) }
                items(shown, key = { it.id }, contentType = { "receipt" }) { r -> ReceiptRow(r) { onOpen(r.id) } }
            } else if (key.isNotEmpty()) item {
                Text("Отсканируйте чек — он сохранится сразу, а распознается в фоне. Можно закрыть приложение: " +
                    "когда чек будет готов, придёт уведомление, и вы проверите его перед сохранением.", color = C.Dim, fontSize = 13.sp)
            }
        }
    }

    if (settings) KeyDialog(onClose = { settings = false; key = prefs.geminiKey })
    similar?.let { s ->
        AlertDialog(onDismissRequest = { }, containerColor = C.Sheet,
            title = { Text("Похоже на уже загруженный чек", color = C.Text) },
            text = {
                Text("Снимок почти совпадает с чеком «${s.existing.store.ifBlank { "чек" }}» от ${dayTitle(s.existing.date)}" +
                    (if (s.existing.total > 0) " на ${money(s.existing.total, s.existing.currency)}" else "") + ".\n" +
                    "Если это повторное фото того же чека — его можно не распознавать (запрос в Gemini не тратится). " +
                    "Если это другая покупка — распознайте как обычно.", color = C.Text)
            },
            confirmButton = { TextButton({
                similar = null; ReceiptQueue.scope.launch { ReceiptQueue.release(ctx.applicationContext, s.receipt.id) }
                Toast.makeText(ctx, "Распознаётся в фоне", Toast.LENGTH_SHORT).show()
            }) { Text("Распознать", color = C.Gold) } },
            dismissButton = { Row {
                // чек остаётся «ждёт решения» — в Gemini не уходит, пока владелец не выберет на его странице
                TextButton({ similar = null; onOpen(s.existing.id) }) { Text("Открыть тот", color = C.Dim) }
                TextButton({ similar = null; ReceiptQueue.scope.launch { ReceiptQueue.discard(ctx.applicationContext, s.receipt.id) } }) {
                    Text("Не нужен", color = C.Expense) }
            } })
    }
}

@Composable
private fun Counter(title: String, n: Int, color: Color, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val border by androidx.compose.animation.animateColorAsState(if (selected) color.copy(alpha = 0.9f) else ZC.Divider,
        Motion.tween(Motion.TAB), label = "cnt")
    Column(modifier.clip(RoundedCornerShape(14.dp)).background(if (selected) ZC.Elevated else C.Card)
        .border(if (selected) 1.5.dp else 1.dp, border, RoundedCornerShape(14.dp)).pressable(haptic = true, onClick = onClick).padding(10.dp)) {
        Text("$n", color = if (n > 0) color else C.Dim, fontSize = 20.sp, fontWeight = FontWeight.Bold, style = Tnum)
        Text(title, color = if (selected) C.Text else C.Dim, fontSize = 12.sp, maxLines = 1)
    }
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
        Button({ if (k.isNotBlank()) { MonetaApp.instance.prefs.geminiKey = k; onSaved(k.trim())
            ReceiptQueue.scope.launch { ReceiptQueue.kick(MonetaApp.instance) } } },
            Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) { Text("Сохранить ключ") }
        // Onboarding 2.0: пошаговый помощник с проверкой ключа (понятные причины, если ключ не подходит)
        TextButton({ ZeniActivity.pendingRoute.value = "setup/${com.kurmashev.moneta.data.Setup.GEMINI}" },
            Modifier.fillMaxWidth()) { Text("Пошаговая настройка с проверкой ключа", color = C.Gold) }
    }
}

@Composable
private fun KeyDialog(onClose: () -> Unit) {
    val prefs = MonetaApp.instance.prefs
    // 1.7.1: сохранённый ключ на экране не показывается (только последние 4 символа); пустое поле — ключ не меняется
    var k by remember { mutableStateOf("") }
    val saved = prefs.geminiKey
    var m by remember { mutableStateOf(prefs.geminiModel) }
    var kn by remember { mutableStateOf(prefs.knowledgeOn) }
    var sub by remember { mutableStateOf(SmartClassifier.SubMode.of(prefs.subMode) ?: SmartClassifier.SubMode.MERCHANT) }
    var subMenu by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onClose, containerColor = C.Sheet,
        title = { Text("Нейросеть для чеков", color = C.Text) },
        text = {
            Column {
                BasicField(k, { k = it }, if (saved.isBlank()) "Ключ Gemini API" else "Ключ сохранён ••••${saved.takeLast(4)} — вставьте новый, чтобы заменить",
                    Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                BasicField(m, { m = it }, "Модель (пусто = ${ReceiptAi.DEFAULT_MODELS.first()})", Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                Text("Модель менять не обязательно — если она устареет, приложение само попробует запасные.", color = C.Dim, fontSize = 12.sp)
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                    Switch(kn, { kn = it }, colors = SwitchDefaults.colors(checkedThumbColor = C.OnAccent, checkedTrackColor = C.Gold))
                    Spacer(Modifier.width(8.dp))
                    Text("Использовать базу знаний: правила, известные товары, предложения категорий", color = C.Text, fontSize = 13.sp)
                }
                // 1.7.1 (требование C): режим подкатегорий
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 10.dp)) {
                    Text("Подкатегория по умолчанию: ", color = C.Text, fontSize = 13.sp)
                    Box {
                        Text(sub.title + " ›", color = C.Gold, fontSize = 13.sp, modifier = Modifier.clickable { subMenu = true })
                        DropdownMenu(subMenu, { subMenu = false }) {
                            SmartClassifier.SubMode.values().forEach { m -> DropdownMenuItem(text = { Text(m.title) }, onClick = { sub = m; subMenu = false }) }
                        }
                    }
                }
                Text(when (sub) {
                    SmartClassifier.SubMode.MERCHANT -> "Магазин — подкатегорией в категории покупки (как раньше)"
                    SmartClassifier.SubMode.TYPE -> "По типу товара: «Косметика › Тканевые маски». Новая подкатегория — только после подтверждения"
                    SmartClassifier.SubMode.RULES -> "Только из ваших правил; без предложений"
                    SmartClassifier.SubMode.ASK -> "Предлагать, но не применять без вашего выбора"
                    SmartClassifier.SubMode.NONE -> "Без подкатегорий (кроме заданных в ваших правилах)"
                }, color = C.Dim, fontSize = 12.sp)
            }
        },
        confirmButton = { TextButton({ if (k.isNotBlank()) prefs.geminiKey = k.trim(); prefs.geminiModel = m.trim(); prefs.knowledgeOn = kn; prefs.subMode = sub.name
            // новый ключ или модель — ждущие чеки сразу в работу
            ReceiptQueue.scope.launch { ReceiptQueue.kick(MonetaApp.instance) }; onClose() }) { Text("Сохранить", color = C.Gold) } },
        dismissButton = { TextButton(onClose) { Text("Отмена", color = C.Dim) } }
    )
}

@Composable
private fun ReceiptRow(r: ReceiptEntity, onClick: () -> Unit) {
    val (st0, col) = receiptStatusText(r.status)
    // ход распознавания (15.12.2026): что делается и сколько идёт — вместо безликого «распознаётся…»
    val live = if (r.status == ReceiptStatus.PROCESSING) progressLine(r.id) else null
    val st = live ?: st0
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Card).clickable(onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (r.status == ReceiptStatus.PROCESSING) CircularProgressIndicator(color = C.Gold, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
        else Icon(if (r.status == ReceiptStatus.FAILED) Icons.Filled.ErrorOutline else Icons.Filled.Receipt, null,
            tint = if (r.status == ReceiptStatus.FAILED) C.Expense else C.Gold)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(r.store.ifBlank { "Чек №${r.id.take(4).uppercase()}" }, color = C.Text, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(dayTitle(r.date) + " · " + st, color = if (st == "сохранён") C.Dim else col, fontSize = 13.sp, maxLines = 1,
                    modifier = Modifier.weight(1f, fill = false))
                // UI-003: компактный знак облака — фото чека сохранено на Google Диске
                if (r.driveFileId != null) Icon(Icons.Filled.CloudDone, "Фото на Google Диске", tint = C.Dim,
                    modifier = Modifier.padding(start = 6.dp).size(14.dp))
            }
        }
        if (r.total > 0) Text(money(r.total, r.currency), color = if (r.status == ReceiptStatus.REJECTED) C.Dim else C.Text, fontWeight = FontWeight.Medium)
    }
}

/**
 * Строка хода распознавания: «Gemini читает чек (gemini-3.8-flash) · 1:20 · попытка 2».
 * null — распознавание в приложении сейчас не идёт (ждёт очереди или его остановил Android).
 */
@Composable
fun progressLine(id: String): String? {
    val all by ReceiptQueue.progress.collectAsState()
    val p = all[id] ?: return null
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(id) { while (true) { kotlinx.coroutines.delay(1000); now = System.currentTimeMillis() } }
    val sec = ((now - p.startedAt) / 1000).coerceAtLeast(0)
    return p.text + " · " + "%d:%02d".format(sec / 60, sec % 60) + if (p.attempt > 1) " · попытка ${p.attempt}" else ""
}

// ======================= Проверка чека =======================

/** Экран одного чека: открывается из списка и из уведомления «Чек распознан» */
@Composable
fun ReceiptScreen(id: String, onEdit: (String) -> Unit = {}, onOpenReceipt: (String) -> Unit = {}, onBack: () -> Unit) {
    val dao = MonetaApp.dao
    val ctx = LocalContext.current
    val r by remember(id) { dao.receiptFlow(id) }.collectAsState(null)
    val rec = r
    var manual by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                .background(C.Header).statusBarsPadding().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onBack) { Icon(Icons.Filled.ArrowBack, "Назад", tint = C.Text) }
            Text(rec?.store?.ifBlank { null } ?: "Чек", color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (rec != null) IconButton({ confirmDelete = true }) { Icon(Icons.Filled.DeleteOutline, "Удалить", tint = C.Expense) }
        }
        when {
            rec == null -> Text("Чек не найден", color = C.Dim, modifier = Modifier.padding(16.dp))
            rec.status in ReceiptStatus.ACTIVE && !manual -> Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(color = C.Gold, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(12.dp))
                    Text("Чек сохранён, " + receiptStatusText(rec.status).first, color = C.Text, fontSize = 16.sp)
                }
                if (rec.status == ReceiptStatus.PROCESSING) progressLine(rec.id)?.let { Text(it, color = C.Gold, fontSize = 13.sp) }
                // ошибка остаётся от прошлой попытки, пока идёт новая — подписываем, чтобы не путать с текущим состоянием
                if (rec.error.isNotBlank()) Text((if (rec.status == ReceiptStatus.PROCESSING) "Прошлая попытка: " else "") + rec.error, color = C.Dim, fontSize = 13.sp)
                // 15.12.2026: что именно ответил Gemini в последней попытке — видно, доходит ли запрос до Google
                val log = remember(rec.id, rec.updatedAt) { RecognitionLog.get(ctx, rec.id) }
                if (log != null && log.trail.isNotBlank()) Text(
                    "Запросов к Gemini: ${log.requests}, попыток: ${rec.attempts}\nПоследняя: " + log.trail.substringAfterLast(" | ").replace(" → ", ", "),
                    color = C.Dim, fontSize = 12.sp)
                Text("Можно закрыть этот экран и даже приложение — когда чек распознается, придёт уведомление.", color = C.Dim, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton({ ReceiptQueue.scope.launch { ReceiptQueue.cancel(ctx.applicationContext, rec.id) } }) { Text("Остановить", color = C.Text) }
                    OutlinedButton({ ReceiptQueue.scope.launch { ReceiptQueue.cancel(ctx.applicationContext, rec.id) }; manual = true }) {
                        Text("Заполнить вручную", color = C.Text)
                    }
                }
                Photo(rec)
            }
            rec.status == ReceiptStatus.FAILED && !manual -> Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Чек не распознан", color = C.Expense, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Text(rec.error.ifBlank { "Неизвестная ошибка" }, color = C.Text, fontSize = 15.sp)
                Text("Фото сохранено. Попыток: ${rec.attempts}${if (rec.model.isNotBlank()) " · модель ${rec.model}" else ""}", color = C.Dim, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button({ ReceiptQueue.scope.launch { ReceiptQueue.retry(ctx.applicationContext, rec.id) } }, Modifier.weight(1f)) { Text("Повторить") }
                    OutlinedButton({ manual = true }, Modifier.weight(1f)) { Text("Вручную", color = C.Text) }
                }
                Photo(rec)
            }
            rec.status == ReceiptStatus.HOLD && !manual -> Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                var other by remember(rec.id) { mutableStateOf<ReceiptEntity?>(null) }
                LaunchedEffect(rec.id) { other = ReceiptQueue.similarTo(rec) }
                Text("Ждёт решения", color = C.Gold, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Text(other?.let { "Снимок почти совпадает с чеком «${it.store.ifBlank { "чек" }}» от ${dayTitle(it.date)}" +
                    (if (it.total > 0) " на ${money(it.total, it.currency)}" else "") + "." } ?: rec.error, color = C.Text, fontSize = 15.sp)
                Text("Пока вы не решите, снимок не отправляется в Gemini — ни сейчас, ни при следующем запуске.", color = C.Dim, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button({ ReceiptQueue.scope.launch { ReceiptQueue.release(ctx.applicationContext, rec.id) } }, Modifier.weight(1f)) { Text("Распознать") }
                    OutlinedButton({ manual = true }, Modifier.weight(1f)) { Text("Вручную", color = C.Text) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    other?.let { o -> OutlinedButton({ onOpenReceipt(o.id) }, Modifier.weight(1f)) { Text("Открыть похожий", color = C.Text) } }
                    OutlinedButton({ ReceiptQueue.scope.launch { ReceiptQueue.discard(ctx.applicationContext, rec.id) }; onBack() }, Modifier.weight(1f)) {
                        Text("Не нужен", color = C.Expense) }
                }
                Photo(rec)
            }
            rec.status == ReceiptStatus.CONFIRMED -> SavedReceipt(rec, onEdit, onOpenReceipt) { confirmDelete = true }
            else -> ReviewReceipt(rec, onBack)    // READY, REJECTED (можно вернуть) или ручное заполнение
        }
    }
    if (confirmDelete && rec != null) AlertDialog(
        onDismissRequest = { confirmDelete = false }, containerColor = C.Sheet,
        title = { Text("Удалить чек?", color = C.Text) },
        text = {
            // п. 7: заранее показываем, что останется в учёте
            val recOps = Store.ops.collectAsState().value.filter { it.receiptId == rec.id }
            val plan = ReceiptSaver.deletePlan(recOps)
            val keep = plan.keep
            Text(when {
                rec.status != ReceiptStatus.CONFIRMED -> "Фото и распознанные данные будут удалены. На баланс это не влияет."
                keep != null -> "Покупка подтверждена уведомлением банка. В учёте останется одна операция списания:\n" +
                    "${dayTitle(keep.date)} · ${keep.comment.ifBlank { "покупка" }} · ${money(plan.keepAmount, keep.currency)}" +
                    " (${Store.accounts.value.firstOrNull { it.id == keep.accountId }?.name ?: "счёт"}).\n" +
                    "Удалятся чек и ещё ${plan.removed} ${plural(plan.removed, "запись", "записи", "записей")}; баланс счёта не изменится."
                else -> "Чек и ${plan.removed} ${plural(plan.removed, "запись", "записи", "записей")} в учёте будут удалены " +
                    "(${money(recOps.sumOf { it.amount }, recOps.firstOrNull()?.currency ?: rec.currency)}) — баланс счёта изменится на эту сумму."
            }, color = C.Text)
        },
        confirmButton = {
            TextButton({ confirmDelete = false; ReceiptQueue.scope.launch { ReceiptSaver.delete(rec.id) }; onBack() }) { Text("Удалить", color = C.Expense) }
        },
        dismissButton = { TextButton({ confirmDelete = false }) { Text("Отмена", color = C.Dim) } }
    )
}

/** Прочитанное фото: null в bmp — файла нет; loading — ещё читается */
private class PhotoState(val bmp: androidx.compose.ui.graphics.ImageBitmap?, val loading: Boolean)

/** Пропорции уже показанных фото — место под снимок сразу верное, список не прыгает */
private val photoRatio = HashMap<String, Float>()

/** columns — сколько снимков рядом (сравнение дубликатов): читается не крупнее, чем показывается */
@Composable
fun Photo(r: ReceiptEntity, maxHeight: androidx.compose.ui.unit.Dp = 520.dp, columns: Int = 1) {
    val ctx = LocalContext.current
    var ver by remember { mutableStateOf(0) }
    var note by remember { mutableStateOf("") }
    // после восстановления на новом телефоне файла нет — подтягиваем фото с Google Диска
    LaunchedEffect(r.id) {
        if (!File(r.imagePath).exists() && r.driveFileId != null) {
            note = "Загружаю фото с Google Диска…"
            note = try { if (com.kurmashev.moneta.google.GoogleSync.fetchReceiptPhoto(ctx.applicationContext, r)) "" else "Фото нет" }
                   catch (e: Exception) { "Не удалось загрузить фото: ${e.message}" }
            ver++
        }
    }
    if (note.isNotEmpty()) Text(note, color = C.Dim, fontSize = 12.sp)
    // чтение и распаковка — в фоне (PERF-002), снимок мягко проявляется
    val need = ctx.resources.displayMetrics.widthPixels / columns.coerceAtLeast(1)
    val st = remember(r.imagePath, ver) { mutableStateOf(PhotoState(null, true)) }
    LaunchedEffect(st) {
        val b = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { decodePhoto(r.imagePath, need) }
        if (b != null && b.height > 0) photoRatio[r.imagePath] = b.width.toFloat() / b.height
        st.value = PhotoState(b, false)
    }
    val bmp = st.value.bmp
    if (st.value.loading && r.imagePath.isNotBlank()) Box(Modifier.fillMaxWidth().heightIn(max = maxHeight), contentAlignment = Alignment.Center) {
        Box(Modifier.aspectRatio(photoRatio[r.imagePath] ?: 0.75f).clip(RoundedCornerShape(12.dp)).background(C.Card))
    }
    if (bmp != null) Image(bmp, "Фото чека", Modifier.fadeOnChange(bmp, first = true).fillMaxWidth().heightIn(max = maxHeight).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Fit)
}

/** Сохранённый чек: сверка сумм, возможные дубликаты, записи с выбором и массовыми действиями (замечания к 1.6.4) */
@Composable
private fun SavedReceipt(r: ReceiptEntity, onEdit: (String) -> Unit, onOpenReceipt: (String) -> Unit, onDelete: () -> Unit) {
    val ops by Store.ops.collectAsState()
    val cats by Store.categories.collectAsState()
    val accounts by Store.accounts.collectAsState()
    val mine = ops.filter { it.receiptId == r.id }.sortedBy { it.id }
    val items = remember(r.itemsJson) { ReceiptAi.itemsFromJson(r.itemsJson) }
    var photo by remember { mutableStateOf(false) }
    var pickCat by remember { mutableStateOf(false) }
    var selecting by remember { mutableStateOf(false) }
    val sel = remember { mutableStateListOf<String>() }
    var confirmRemove by remember { mutableStateOf(false) }
    var addItem by remember { mutableStateOf(false) }
    var split by remember { mutableStateOf<OperationEntity?>(null) }
    var askRerun by remember { mutableStateOf(false) }
    var tripIds by remember { mutableStateOf<List<String>?>(null) }     // TRAVEL-009: для каких записей выбирается путешествие
    val trips by Store.trips.collectAsState()
    var rerun by remember { mutableStateOf<ReceiptData?>(null) }
    var rerunBusy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current
    val opsCur = mine.firstOrNull()?.currency ?: r.currency
    val opsSum = Math.round(mine.sumOf { it.amount } * 100) / 100.0
    val comparable = mine.isNotEmpty() && mine.all { it.currency == r.currency }
    val diff = if (comparable) Math.round((opsSum - r.total) * 100) / 100.0 else 0.0
    val bank = ReceiptSaver.bankOp(mine)
    // возможные дубликаты — только подсказка, ничего не объединяется само
    val all by remember { MonetaApp.dao.receipts() }.collectAsState(emptyList())
    var decided by remember { mutableStateOf(DupDecisions.all()) }
    val dups = remember(all, r, decided) { ReceiptDup.check(r, all).filter { !DupDecisions.isDifferent(r, it.other, decided) } }

    // 1.7.1 (MERCHANT-007): продавец сохранённого чека — тот же выбор; записи в учёте не меняются
    var merchantOpen by remember { mutableStateOf(false) }
    var pendingPick by remember { mutableStateOf<MerchantPick?>(null) }
    val savedRm = remember(r.id) { ReceiptMerchant.of(r.resultJson, r.store) }
    // MERCHANT-013: записи, у которых подкатегория создана автоматически по прежнему продавцу (её название = магазин чека)
    val autoSubOps = ReceiptMerchantChange.autoSubOps(mine, cats, r.store)
    fun applyPick(p: MerchantPick, rememberRaw: Boolean, withSubs: Boolean) {
        scope.launch {
            try {
                val moved = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    ReceiptMerchantChange.apply(r.id, p.name, p.merchantId, p.type, rememberRaw, withSubs)
                }
                MonetaApp.instance.prefs.dirty = true
                SyncWorker.soon(ctx, 3)
                Toast.makeText(ctx, if (withSubs) "Продавец изменён, подкатегория обновлена у $moved ${plural(moved, "записи", "записей", "записей")}"
                    else "Продавец чека изменён. Записи в учёте не менялись", Toast.LENGTH_SHORT).show()
            } catch (_: Exception) { Toast.makeText(ctx, "Не удалось изменить продавца", Toast.LENGTH_SHORT).show() }
        }
    }
    if (merchantOpen) MerchantPicker(r.store, null, onPick = { p ->
        merchantOpen = false
        val rawDiffers = !savedRm.raw.isNullOrBlank() && !Merchants.same(savedRm.raw!!, p.name) && !MerchantName.isGeneric(savedRm.raw!!)
        if (Merchants.same(p.name, r.store) && !rawDiffers) return@MerchantPicker
        if (rawDiffers || autoSubOps.isNotEmpty()) pendingPick = p else applyPick(p, false, false)
    }, onClose = { merchantOpen = false })
    pendingPick?.let { p ->
        var keep by remember { mutableStateOf(true) }
        val rawDiffers = !savedRm.raw.isNullOrBlank() && !Merchants.same(savedRm.raw!!, p.name) && !MerchantName.isGeneric(savedRm.raw!!)
        AlertDialog(onDismissRequest = { pendingPick = null }, containerColor = C.Sheet,
            title = { Text("Продавец: ${p.name}", color = C.Text) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (rawDiffers) RememberSpellingCard(savedRm.raw!!, p.name, savedRm.ids, keep) { keep = it }
                if (autoSubOps.isNotEmpty()) Text("У ${autoSubOps.size} ${plural(autoSubOps.size, "записи", "записей", "записей")} подкатегория «${Merchants.display(r.store)}» " +
                    "создана автоматически по прежнему продавцу. Обновить её на «${Merchants.display(p.name)}»? Суммы, даты, счета и выбранные вручную категории не меняются.",
                    color = C.Dim, fontSize = 13.sp)
            } },
            confirmButton = { Column(horizontalAlignment = Alignment.End) {
                if (autoSubOps.isNotEmpty()) TextButton({ pendingPick = null; applyPick(p, keep && rawDiffers, true) }) { Text("Продавца и подкатегории", color = C.Gold) }
                TextButton({ pendingPick = null; applyPick(p, keep && rawDiffers, false) }) { Text("Только продавца", color = C.Gold) }
                TextButton({ pendingPick = null }) { Text("Отмена", color = C.Dim) }
            } })
    }

    LazyColumn(contentPadding = listPadding(16.dp, 16.dp, 16.dp, 32.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { MerchantField(r.store.takeIf { !MerchantName.isGeneric(it) } ?: "", null, Modifier.fillMaxWidth()) { merchantOpen = true } }
        item {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(Z.rCard)).background(C.Card).padding(14.dp)) {
                Text("Итог чека", color = C.Dim, fontSize = 12.sp)
                Text(money(r.total, r.currency), color = C.Text, fontSize = 26.sp, fontWeight = FontWeight.Bold, style = Tnum)
                Text("${dayTitle(r.date)} · ${accounts.firstOrNull { it.id == r.accountId }?.name ?: ""}", color = C.Dim, fontSize = 13.sp)
                Spacer(Modifier.height(10.dp))
                // сверка: позиции чека, итог, записи в учёте, расхождение
                @Composable fun line(k: String, v: String, col: androidx.compose.ui.graphics.Color = C.Text) = Row(Modifier.padding(vertical = 2.dp)) {
                    Text(k, color = C.Dim, fontSize = 13.sp, modifier = Modifier.weight(1f)); Text(v, color = col, fontSize = 13.sp, style = Tnum)
                }
                line("Позиций в чеке", "${items.size}")
                line("Записей в учёте", "${mine.size} · ${money(opsSum, opsCur)}")
                when {
                    mine.isEmpty() -> line("Сверка", "записей нет", ZC.Warn)
                    !comparable -> line("Сверка", "записи в другой валюте (${opsCur})", C.Dim)
                    kotlin.math.abs(diff) < 0.005 -> line("Сверка", "✓ суммы совпадают", C.Income)
                    else -> line("Расхождение", signedMoney(if (diff > 0) "+" else "−", kotlin.math.abs(diff), r.currency), ZC.Warn)
                }
                if (comparable && kotlin.math.abs(diff) >= 0.005) Text(
                    "Итог чека не меняется: это данные документа. Расхождение появилось после правки или удаления записей.",
                    color = C.Dim, fontSize = 11.sp, modifier = Modifier.padding(top = 2.dp))
                if (bank != null) Text("Оплата подтверждена уведомлением банка — списание учтено один раз", color = C.Dim, fontSize = 12.sp,
                    modifier = Modifier.padding(top = 4.dp))
                if (r.driveFileId != null) Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CloudDone, null, tint = C.Dim, modifier = Modifier.size(14.dp))
                    Text("Фото на Google Диске", color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(start = 6.dp))
                }
            }
        }
        // возможные дубликаты
        dups.forEach { m ->
            item(key = "dup" + m.other.id) {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Card)
                    .border(1.dp, ZC.Warn.copy(alpha = 0.6f), RoundedCornerShape(14.dp)).padding(12.dp)) {
                    Text(if (m.level == ReceiptDup.Level.LIKELY) "⚠ Похоже на повтор этого чека" else "⚠ Возможный повтор покупки",
                        color = ZC.Warn, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text("${m.other.store} · ${dayTitle(m.other.date)} · ${money(m.other.total, m.other.currency)}", color = C.Text, fontSize = 13.sp, style = Tnum)
                    Text(m.reasons.joinToString("; "), color = C.Dim, fontSize = 12.sp)
                    Text("Ничего не удаляется и не объединяется само.", color = C.Dim, fontSize = 11.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                        Text("Открыть второй", color = C.Gold, fontSize = 13.sp, modifier = Modifier.clip(RoundedCornerShape(50))
                            .clickable { onOpenReceipt(m.other.id) }.padding(horizontal = 10.dp, vertical = 6.dp))
                        Text("Это разные покупки", color = C.Dim, fontSize = 13.sp, modifier = Modifier.clip(RoundedCornerShape(50))
                            .clickable { DupDecisions.markDifferent(r, m.other); decided = DupDecisions.all() }
                            .padding(horizontal = 10.dp, vertical = 6.dp))
                    }
                }
            }
        }
        // TRAVEL-009: принадлежность чека к путешествию — весь чек или выбранные записи; остатки и суммы не меняются
        if (mine.isNotEmpty() && !selecting) item(key = "trip") {
            val byTrip = mine.groupBy { it.tripId }
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Card).padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.FlightTakeoff, null, tint = C.Gold, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Путешествие", color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                }
                byTrip.entries.sortedByDescending { e -> e.value.sumOf { it.amount } }.forEach { (t, list) ->
                    Row {
                        Text(tripTitle(t, trips) + " · ${list.size} ${plural(list.size, "запись", "записи", "записей")}", color = C.Text, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        Text(money(list.sumOf { it.amount }, list.first().currency), color = if (t != null) C.Gold else C.Dim, fontSize = 13.sp, style = Tnum)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ZeniSecondaryButton("Весь чек — в путешествие", Modifier.weight(1f)) { tripIds = mine.map { it.id } }
                    ZeniSecondaryButton("Весь чек — вне", Modifier.weight(1f), enabled = mine.any { it.tripId != null }) {
                        scope.launch { val n = ReceiptSaver.setTrip(mine.map { it.id }, null)
                            Toast.makeText(ctx, "Вне путешествия: $n ${plural(n, "запись", "записи", "записей")}. Остатки не изменились", Toast.LENGTH_SHORT).show() }
                    }
                }
                Text("Для отдельных записей — «Выбрать» ниже.", color = ZC.Inactive, fontSize = 11.sp)
            }
        }
        ReceiptDate.fix(r.date, ReceiptDate.shotAt(r.createdAt, r.updatedAt))?.let { fixed -> if (!selecting) item(key = "datefix") {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Card)
                .border(1.dp, ZC.Warn.copy(alpha = 0.6f), RoundedCornerShape(16.dp)).padding(12.dp)) {
                Text("⚠ Дата чека — ${dayTitle(r.date).substringBefore(",")}, а сфотографирован он ${dayTitle(ReceiptDate.shotAt(r.createdAt, r.updatedAt)).substringBefore(",")}",
                    color = ZC.Warn, fontSize = 13.sp)
                Text("Похоже, год распознан неверно. Записи этого чека сейчас стоят в том году и не видны в текущем месяце.", color = C.Dim, fontSize = 12.sp)
                ZeniSecondaryButton("Исправить на ${dayTitle(fixed).substringBefore(",")} (чек и ${mine.size} ${plural(mine.size, "запись", "записи", "записей")})",
                    Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    scope.launch { val n = ReceiptSaver.moveDate(r.id, fixed)
                        Toast.makeText(ctx, "Дата исправлена: чек и $n ${plural(n, "запись", "записи", "записей")}. Суммы не изменились", Toast.LENGTH_SHORT).show() }
                }
            }
        } }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (selecting) "Выбрано: ${sel.size} из ${mine.size}" else "Записи · ${mine.size}",
                    color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                if (selecting && mine.isNotEmpty()) Text(if (sel.size == mine.size) "Снять все" else "Все", color = C.Gold, fontSize = 13.sp,
                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable {
                        if (sel.size == mine.size) sel.clear() else { sel.clear(); sel.addAll(mine.map { it.id }) }
                    }.padding(horizontal = 10.dp, vertical = 6.dp))
                if (mine.isNotEmpty()) Text(if (selecting) "Готово" else "Выбрать", color = C.Gold, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable { selecting = !selecting; sel.clear() }.padding(horizontal = 10.dp, vertical = 6.dp))
            }
            Text(if (selecting) "Отметьте записи — внизу появятся действия" else "Нажмите на запись, чтобы изменить её; «Выбрать» — для нескольких сразу",
                color = ZC.Inactive, fontSize = 12.sp)
        }
        items(mine, key = { it.id }) { o ->
            val c = cats.firstOrNull { it.id == o.categoryId }
            val checked = o.id in sel
            val nItems = items.count { it.opId == o.id }
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (checked) ZC.Elevated else C.Card)
                .border(1.dp, if (checked) C.Gold.copy(alpha = 0.7f) else androidx.compose.ui.graphics.Color.Transparent, RoundedCornerShape(12.dp))
                .clickable { if (selecting) { if (checked) sel.remove(o.id) else sel.add(o.id) } else onEdit(o.id) }.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically) {
                if (selecting) Checkbox(checked, { if (it) sel.add(o.id) else sel.remove(o.id) },
                    colors = CheckboxDefaults.colors(checkedColor = C.Gold, checkmarkColor = C.OnAccent, uncheckedColor = C.Dim),
                    modifier = Modifier.size(32.dp))
                CatIcon(c?.icon ?: "other", c?.color ?: 0xFF9AA5A0, 30)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(o.comment.ifBlank { c?.name ?: "" }, color = C.Text, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(listOfNotNull(c?.let { fullName(it, cats) }, if (nItems > 1) "$nItems поз." else null,
                        if (o.id == bank?.id) "списание банка" else null).joinToString(" · "), color = C.Dim, fontSize = 12.sp)
                }
                Text(money(o.amount, o.currency), color = C.Text, style = Tnum)
                if (!selecting) Icon(Icons.Filled.ChevronRight, "Изменить", tint = ZC.Inactive, modifier = Modifier.padding(start = 4.dp).size(18.dp))
            }
        }
        // позиции, чьи записи удалены (связь осталась в чеке)
        val orphan = items.filter { it.opId != null && mine.none { o -> o.id == it.opId } }
        if (orphan.isNotEmpty()) item {
            Text("Позиции без записи в учёте: " + orphan.joinToString { it.name } + " — запись удалена", color = ZC.Warn, fontSize = 12.sp)
        }
        if (selecting && sel.isNotEmpty()) item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                ZeniSecondaryButton("Категория (${sel.size})", Modifier.weight(1f)) { pickCat = true }
                ZeniSecondaryButton("Удалить (${sel.size})", Modifier.weight(1f), danger = true) { confirmRemove = true }
            }
            // RECEIPT-004: объединить несколько записей в одну / разделить одну на две (сумма по счёту не меняется)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                if (sel.size >= 2) ZeniSecondaryButton("Объединить (${sel.size})", Modifier.weight(1f)) {
                    val ids = sel.toSet()
                    scope.launch { ReceiptSaver.mergeOps(r.id, ids); sel.clear(); selecting = false
                        Toast.makeText(ctx, "Объединено в одну запись", Toast.LENGTH_SHORT).show() }
                }
                if (sel.size == 1) ZeniSecondaryButton("Разделить", Modifier.weight(1f)) { split = mine.firstOrNull { it.id == sel.first() } }
            }
            ZeniSecondaryButton("Путешествие (${sel.size})", Modifier.fillMaxWidth().padding(top = 8.dp)) { tripIds = sel.toList() }
        }
        if (!selecting) item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                ZeniSecondaryButton("Добавить позицию", Modifier.weight(1f)) { addItem = true }
                ZeniSecondaryButton(if (rerunBusy) "Распознаю…" else "Распознать заново", Modifier.weight(1f), enabled = !rerunBusy) { askRerun = true }
            }
        }
        item { TextButton({ photo = !photo }) { Text(if (photo) "Скрыть фото" else "Показать фото", color = C.Mint) } }
        if (photo) item { Photo(r) }
        if (!selecting) item {
            Spacer(Modifier.height(8.dp))
            ZeniSecondaryButton("Удалить чек и все записи (${mine.size})", Modifier.fillMaxWidth(), danger = true, onClick = onDelete)
        }
    }
    tripIds?.let { ids ->
        val cur = mine.filter { it.id in ids }.map { it.tripId }.distinct().singleOrNull()
        TripSheet("Путешествие для ${ids.size} ${plural(ids.size, "записи", "записей", "записей")}", cur, onDismiss = { tripIds = null }) { picked ->
            tripIds = null
            scope.launch {
                val n = ReceiptSaver.setTrip(ids, picked)
                sel.clear(); selecting = false
                Toast.makeText(ctx, (if (picked == null) "Вне путешествия" else "«${tripTitle(picked, trips)}»") +
                    ": $n ${plural(n, "запись", "записи", "записей")}. Суммы и остатки не изменились", Toast.LENGTH_SHORT).show()
            }
        }
    }
    if (pickCat) ZeniSheet({ pickCat = false }) {
        val ids = if (selecting && sel.isNotEmpty()) sel.toList() else mine.map { it.id }
        Text("Категория для ${ids.size} ${plural(ids.size, "записи", "записей", "записей")}", color = C.Text, fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 8.dp))
        val list = cats.filter { it.type == OpType.EXPENSE && !it.deleted }.sortedBy { fullName(it, cats) }
        LazyColumn(Modifier.heightIn(max = 480.dp)) {
            items(list, key = { it.id }) { c ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                    pickCat = false
                    scope.launch {
                        ReceiptSaver.setCategory(ids, c.id)
                        selecting = false; sel.clear()
                        android.widget.Toast.makeText(ctx, "Категория изменена: ${ids.size}", android.widget.Toast.LENGTH_SHORT).show()
                    }
                }.padding(vertical = 10.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    CatIcon(c.icon, c.color, 30)
                    Spacer(Modifier.width(10.dp))
                    Text(fullName(c, cats), color = C.Text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
    // ---- RECEIPT-004: добавить пропущенную позицию ----
    if (addItem) {
        var name by remember { mutableStateOf("") }
        var qty by remember { mutableStateOf("1") }
        var sum by remember { mutableStateOf("") }
        var catId by remember { mutableStateOf(mine.firstOrNull()?.categoryId) }
        var catMenu by remember { mutableStateOf(false) }
        val expense = cats.filter { it.type == OpType.EXPENSE && !it.deleted }.sortedBy { fullName(it, cats) }
        val v = evalExpr(sum)
        ZeniSheet({ addItem = false }) {
            Text("Добавить позицию", color = C.Text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Text("Новая запись в учёте и позиция чека. Итог и фото чека не меняются.", color = C.Dim, fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            BasicField(name, { name = it }, "Название", Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                BasicField(qty, { qty = it }, "Кол-во", Modifier.weight(1f))
                BasicField(sum, { sum = it }, "Сумма, ${symbol(opsCur)}", Modifier.weight(2f))
            }
            Box(Modifier.padding(top = 8.dp)) {
                OutlinedButton({ catMenu = true }) { Text("Категория: " + (cats.firstOrNull { it.id == catId }?.let { fullName(it, cats) } ?: "выбрать"), color = C.Text) }
                DropdownMenu(catMenu, { catMenu = false }) {
                    expense.forEach { c -> DropdownMenuItem(text = { Text(fullName(c, cats)) }, onClick = { catId = c.id; catMenu = false }) }
                }
            }
            val plan = v?.let { ReceiptSaver.addPlan(mine, it) }
            when {
                v == null || plan == null -> {}
                plan.bank != null && plan.blocked -> Text("Покупка подтверждена банком на ${money(mine.sumOf { it.amount }, opsCur)}. " +
                    "В записи «${plan.bank.comment.ifBlank { "списание" }}» осталось ${money(plan.bank.amount, opsCur)} — меньше суммы позиции. " +
                    "Смените категорию у записи или разделите её.", color = C.Expense, fontSize = 12.sp, style = Tnum, modifier = Modifier.padding(top = 6.dp))
                plan.bank != null -> Text("Покупка подтверждена банком: сумма списания не меняется. ${money(v, opsCur)} " +
                    "переносятся из записи «${plan.bank.comment.ifBlank { "списание" }}» — она станет ${money(plan.bankNewAmount, opsCur)}.",
                    color = C.Dim, fontSize = 12.sp, style = Tnum, modifier = Modifier.padding(top = 6.dp))
                comparable -> Text("Записи чека станут ${money(opsSum + v, opsCur)} при итоге ${money(r.total, r.currency)}",
                    color = C.Dim, fontSize = 12.sp, style = Tnum, modifier = Modifier.padding(top = 6.dp))
            }
            ZeniButton("Добавить", Modifier.fillMaxWidth().padding(top = 12.dp), enabled = name.isNotBlank() && v != null && v > 0 && catId != null && plan?.blocked != true) {
                val q = qty.replace(',', '.').toDoubleOrNull() ?: 1.0
                val item = ReceiptItem(name.trim(), q, v!! / q, v, cats.firstOrNull { it.id == catId }?.name ?: "Другое")
                addItem = false
                scope.launch {
                    if (ReceiptSaver.addItem(r.id, item, catId!!) == null)
                        Toast.makeText(MonetaApp.instance, "Позиция не добавлена: нет курса или не хватает суммы списания", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
    // ---- RECEIPT-004: разделить запись ----
    split?.let { o ->
        var part by remember(o.id) { mutableStateOf("") }
        var note by remember(o.id) { mutableStateOf("") }
        val v = evalExpr(part)
        ZeniSheet({ split = null }) {
            Text("Разделить запись", color = C.Text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Text("${o.comment.ifBlank { "запись" }} · ${money(o.amount, o.currency)}. Часть суммы станет отдельной записью; сумма по счёту не меняется.",
                color = C.Dim, fontSize = 12.sp)
            BasicField(part, { part = it }, "Сумма новой записи", Modifier.fillMaxWidth().padding(top = 8.dp))
            BasicField(note, { note = it }, "Что это (комментарий)", Modifier.fillMaxWidth().padding(top = 8.dp))
            if (v != null && v > 0 && v < o.amount) Text("${money(o.amount - v, o.currency)} + ${money(v, o.currency)}", color = C.Dim, fontSize = 12.sp,
                style = Tnum, modifier = Modifier.padding(top = 6.dp))
            ZeniButton("Разделить", Modifier.fillMaxWidth().padding(top = 12.dp), enabled = v != null && v > 0 && v < o.amount) {
                split = null; sel.clear(); selecting = false
                scope.launch { ReceiptSaver.splitOp(r.id, o.id, v!!, note) }
            }
        }
    }
    // ---- RECEIPT-004: повторное распознавание — только сравнение, ничего не перезаписывается ----
    if (askRerun) AlertDialog(onDismissRequest = { askRerun = false }, containerColor = C.Sheet,
        title = { Text("Распознать чек заново?", color = C.Text) },
        text = { Text("Фото ещё раз отправится в Gemini. Сначала покажем сравнение со старым результатом; сохранённые записи и данные " +
            "чека не изменятся — можно будет только добавить найденные новые позиции.", color = C.Text) },
        confirmButton = { TextButton({
            askRerun = false; rerunBusy = true
            scope.launch {
                try {
                    val prefs = MonetaApp.instance.prefs
                    if (!java.io.File(r.imagePath).exists() && r.driveFileId != null) com.kurmashev.moneta.google.GoogleSync.fetchReceiptPhoto(ctx.applicationContext, r)
                    val bytes = java.io.File(r.imagePath).readBytes()
                    val names = cats.filter { it.type == OpType.EXPENSE && it.parentId == null }.map { "${it.id} | ${it.name}" }
                    val stats = ReceiptAi.Stats()
                    rerun = try {
                        ReceiptAi.recognizeFull(prefs.geminiKey, prefs.geminiModel, bytes, names, rounds = 1, stats = stats, tree = ReceiptQueue.promptTaxa())
                            .also { RecognitionLog.recordRun(ctx.applicationContext, r.id, stats, it.model) }.data
                    } catch (e: Exception) { RecognitionLog.recordRun(ctx.applicationContext, r.id, stats, ""); throw e }
                } catch (e: Exception) {
                    Toast.makeText(ctx, "Не удалось распознать: ${e.message}", Toast.LENGTH_LONG).show()
                } finally { rerunBusy = false }
            }
        }) { Text("Распознать", color = C.Gold) } },
        dismissButton = { TextButton({ askRerun = false }) { Text("Отмена", color = C.Dim) } })
    rerun?.let { d ->
        fun key(n: String) = n.lowercase().filter { it.isLetterOrDigit() }
        val oldKeys = items.map { key(it.name) }.toSet()
        val fresh = d.items.filter { key(it.name) !in oldKeys }
        val lost = items.filter { o -> d.items.none { key(it.name) == key(o.name) } }
        val pick = remember(d) { mutableStateListOf<Int>() }
        ZeniSheet({ rerun = null }) {
            Text("Сравнение распознаваний", color = C.Text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Column(Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState())) {
                @Composable fun row(k: String, a: String, b: String) = Row(Modifier.padding(vertical = 3.dp)) {
                    Text(k, color = C.Dim, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Text(a, color = C.Text, fontSize = 13.sp, modifier = Modifier.weight(1.2f), style = Tnum)
                    Text(b, color = if (a != b) ZC.Warn else C.Text, fontSize = 13.sp, modifier = Modifier.weight(1.2f), style = Tnum)
                }
                row("", "Было", "Сейчас")
                row("Магазин", r.store, d.store)
                row("Итог", money(r.total, r.currency), money(d.total, d.currency.ifEmpty { r.currency }))
                row("Позиций", "${items.size}", "${d.items.size}")
                if (fresh.isNotEmpty()) {
                    Text("Новые позиции (не было в чеке) — отметьте, чтобы добавить записями:", color = C.Text, fontSize = 13.sp,
                        modifier = Modifier.padding(top = 10.dp))
                    fresh.forEachIndexed { i, it ->
                        Row(Modifier.fillMaxWidth().clickable { if (i in pick) pick.remove(i) else pick.add(i) }, verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(i in pick, { c -> if (c) pick.add(i) else pick.remove(i) },
                                colors = CheckboxDefaults.colors(checkedColor = C.Gold, checkmarkColor = C.OnAccent, uncheckedColor = C.Dim))
                            Text(it.name, color = C.Text, fontSize = 13.sp, modifier = Modifier.weight(1f))
                            Text(money(it.sum, d.currency.ifEmpty { r.currency }), color = C.Text, fontSize = 13.sp, style = Tnum)
                        }
                    }
                } else Text("Новых позиций не найдено.", color = C.Dim, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp))
                if (lost.isNotEmpty()) Text("Нет в новом результате: " + lost.joinToString { it.name } + " — в учёте остаются как есть.",
                    color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
                Text("Сохранённые записи и данные чека не меняются автоматически.", color = C.Dim, fontSize = 11.sp, modifier = Modifier.padding(top = 8.dp))
            }
            ZeniButton(if (pick.isEmpty()) "Закрыть" else "Добавить выбранные (${pick.size})", Modifier.fillMaxWidth().padding(top = 12.dp)) {
                val chosen = pick.map { fresh[it] }
                rerun = null
                if (chosen.isNotEmpty()) scope.launch {
                    var added = 0
                    val expenseRoots = cats.filter { it.type == OpType.EXPENSE && it.parentId == null && !it.deleted }
                    chosen.forEach { it2 ->
                        val c = expenseRoots.firstOrNull { it.name.equals(it2.category, true) } ?: mine.firstOrNull()?.let { m -> cats.firstOrNull { it.id == m.categoryId } }
                            ?: expenseRoots.firstOrNull()
                        if (c != null && ReceiptSaver.addItem(r.id, it2, c.id) != null) added++
                    }
                    Toast.makeText(ctx, if (added == chosen.size) "Добавлено позиций: $added"
                        else "Добавлено: $added из ${chosen.size} — в списании банка не хватило суммы", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
    // удаление выбранных: заранее показать, как изменятся суммы
    if (confirmRemove) {
        val plan = ReceiptSaver.removePlan(mine, sel.toSet())
        val after = Math.round((if (plan.keep != null) opsSum else opsSum - plan.toDelete.sumOf { it.amount }) * 100) / 100.0
        AlertDialog(onDismissRequest = { confirmRemove = false }, containerColor = C.Sheet,
            title = { Text(if (plan.blocked) "Нельзя удалить списание банка" else "Удалить ${plan.toDelete.size} ${plural(plan.toDelete.size, "запись", "записи", "записей")}?", color = C.Text) },
            text = {
                Text(when {
                    plan.blocked -> "Среди выбранных — основная операция списания из уведомления банка. Реальное списание нельзя удалить по частям: " +
                        "снимите её с выбора или удалите весь чек."
                    plan.keep != null -> "Покупка подтверждена банком, поэтому деньги не пропадут: ${money(plan.toDelete.sumOf { it.amount }, opsCur)} " +
                        "вернутся в операцию списания «${plan.keep.comment.ifBlank { "покупка" }}» — она станет ${money(plan.keepNewAmount, opsCur)}. " +
                        "Итог чека не меняется."
                    else -> "Записи в учёте: ${money(opsSum, opsCur)} → ${money(after, opsCur)}. Итог чека ${money(r.total, r.currency)} не меняется" +
                        (if (comparable) ", расхождение станет ${signedMoney(if (after - r.total >= 0) "+" else "−", kotlin.math.abs(after - r.total), r.currency)}" else "") +
                        ". Баланс счёта изменится на эту сумму."
                }, color = C.Text)
            },
            confirmButton = {
                if (!plan.blocked) TextButton({
                    confirmRemove = false
                    scope.launch { ReceiptSaver.removeOps(r.id, sel.toSet()); sel.clear(); selecting = false }
                }) { Text("Удалить", color = C.Expense) }
            },
            dismissButton = { TextButton({ confirmRemove = false }) { Text(if (plan.blocked) "Понятно" else "Отмена", color = C.Dim) } })
    }
}


/** Проверка распознанного (или ручное заполнение) перед сохранением */
@Composable
private fun ReviewReceipt(r: ReceiptEntity, onDone: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = MonetaApp.instance.prefs
    val base = prefs.baseCurrency
    val accounts by Store.accounts.collectAsState()
    val cats by Store.categories.collectAsState()
    val expenseCats = cats.filter { it.type == OpType.EXPENSE && it.parentId == null }

    // 1.7.1 (MERCHANT-003): общее слово («Кафе», «Чек») или повреждённое написание — не название продавца
    var store by remember(r.id) { mutableStateOf(r.store.takeIf { !MerchantName.isGeneric(it) && !MerchantName.damaged(it) } ?: "") }
    val rm = remember(r.id) { ReceiptMerchant.of(r.resultJson, store) }
    var merchantId by remember(r.id) { mutableStateOf<String?>(null) }
    var merchantRes by remember(r.id) { mutableStateOf<MerchantIdentity.Resolution?>(null) }
    var merchantSel by remember(r.id) { mutableStateOf<KnMerchant?>(null) }     // кандидат, отмеченный в карточке
    var merchantPicked by remember(r.id) { mutableStateOf(false) }               // выбор владельца
    var pickerOpen by remember { mutableStateOf(false) }
    var rememberRaw by remember(r.id) { mutableStateOf(true) }
    var merchantType by remember(r.id) { mutableStateOf(rm.type) }                // MERCHANT-012: тип организации
    var profileOpen by remember { mutableStateOf(false) }
    // SC-004: массовый выбор позиций
    var selecting by remember(r.id) { mutableStateOf(false) }
    val selKeys = remember(r.id) { mutableStateListOf<String>() }
    var bulkCatMenu by remember { mutableStateOf(false) }
    var bulkSubMenu by remember { mutableStateOf(false) }
    var newSubFor by remember { mutableStateOf<CategoryEntity?>(null) }
    var ruleOffer by remember(r.id) { mutableStateOf<Pair<List<String>, CategoryEntity>?>(null) }
    var ruleAsk by remember { mutableStateOf(false) }
    var currency by remember(r.id) { mutableStateOf(r.currency.ifEmpty { base }) }
    var totalText by remember(r.id) { mutableStateOf(if (r.total > 0) money(r.total).replace(" ", "") else "") }
    // год, распознанный далеко от даты съёмки (2020 вместо 2026), исправляется сразу, с пометкой и возможностью вернуть
    val dateFix = remember(r.id) { ReceiptDate.fix(r.date, ReceiptDate.shotAt(r.createdAt, r.updatedAt)) }
    var date by remember(r.id) { mutableLongStateOf(dateFix ?: r.date) }

    // ---- 1.7.1 (требование A): скидки, налоги, сбор, округление — сверка ДО сохранения; проверка ответа Gemini ----
    val doc = remember(r.id) { if (r.status == ReceiptStatus.CONFIRMED) null else ReceiptMath.doc(r.resultJson)?.takeIf { it.hasExtras } }
    val check = remember(doc) { doc?.let { ReceiptMath.reconcile(it) } }
    var mathOpt by remember(r.id) { mutableStateOf(check?.takeIf { it.status == ReceiptMath.Status.OK }?.chosen) }
    val warnings = remember(r.id) { if (r.status == ReceiptStatus.CONFIRMED) emptyList() else ReceiptMath.validate(r.resultJson) }

    // список позиций создаётся один раз (когда категории загрузились) — правки владельца не сбрасываются при создании категории
    val items = remember(r.id, cats.isEmpty()) {
        val parsed = ReceiptAi.itemsFromJson(r.itemsJson).map { i ->
            // категории, предложенные нейросетью, приводим к реальным категориям пользователя
            val c = expenseCats.firstOrNull { it.name.equals(i.category, true) } ?: PushProcessor.pickCategory(cats, OpType.EXPENSE, null)
            i.copy(category = c?.name ?: i.category)
        }.let { list ->
            // однозначная раскладка: скидки позиций ещё не вычтены — суммы позиций уменьшаются (веса распределения), итог не меняется
            val o = mathOpt
            if (o != null && doc != null && list.size == o.nets.size && check?.changesItems(list.map { it.sum }) == true)
                list.mapIndexed { k, it -> it.copy(sum = o.nets[k], price = if (it.qty > 0) ReceiptPlan.round2(o.nets[k] / it.qty) else o.nets[k]) }
            else list
        }
        mutableStateListOf(*parsed.ifEmpty {
            listOf(ReceiptItem("Покупка", 1.0, 0.0, 0.0, PushProcessor.pickCategory(cats, OpType.EXPENSE, null)?.name ?: "Другое"))
        }.toTypedArray())
    }
    var account by remember(accounts, r.id) {
        mutableStateOf(
            accounts.firstOrNull { it.id == r.accountId }
                ?: accounts.firstOrNull { it.id == prefs.lastAccountId && it.currency == currency }
                ?: accounts.firstOrNull { it.currency == currency }
                ?: accounts.firstOrNull { it.id == prefs.lastAccountId } ?: accounts.firstOrNull()
        )
    }
    var mode by remember { mutableStateOf(ReceiptPlan.Mode.of(prefs.receiptMode)) }
    // 1.7.1 (требование C): режим подкатегорий; «Продавец» — прежнее поведение и по умолчанию
    var subMode by remember { mutableStateOf(SmartClassifier.SubMode.of(prefs.subMode) ?: SmartClassifier.SubMode.MERCHANT) }
    val merchantSub = subMode == SmartClassifier.SubMode.MERCHANT
    var subMenu by remember { mutableStateOf(false) }

    // ---- 1.7.x Smart Classification: подсказки базы знаний (локально, без запросов к нейросети) ----
    val smartOn = prefs.knowledgeOn
    val hints = remember(r.id) { SmartClassifier.hints(r.resultJson) }
    var results by remember(r.id) { mutableStateOf<Map<String, SmartClassifier.Result>>(emptyMap()) }
    val decisions = remember(r.id) { mutableStateMapOf<String, com.kurmashev.moneta.knowledge.Learning.Decision>() }
    val choices = remember(r.id) { mutableStateMapOf<String, String>() }      // ключ позиции → id товара ("" — новый)
    val subFor = remember(r.id) { mutableStateMapOf<String, String>() }       // ключ позиции → подкатегория
    val taxonFor = remember(r.id) { mutableStateMapOf<String, String>() }     // ключ позиции → созданная владельцем товарная группа
    val resolved = remember(r.id) { mutableStateListOf<String>() }
    val manual = remember(r.id) { mutableStateListOf<String>() }               // категория выбрана вручную
    val hiddenProposals = remember(r.id) { mutableStateListOf<String>() }
    val hiddenSubs = remember(r.id) { mutableStateListOf<String>() }
    var scopeFor by remember { mutableStateOf<Pair<String, String>?>(null) }  // ключ позиции → новая категория
    var checkOpen by remember { mutableStateOf(false) }
    var applied by remember(r.id) { mutableStateOf(false) }
    var reclass by remember(r.id) { mutableIntStateOf(0) }
    var filter by remember(r.id) { mutableStateOf(com.kurmashev.moneta.knowledge.ReviewLogic.Filter.ALL) }
    var expanded by remember(r.id) { mutableStateOf<String?>(null) }
    var ruleOpen by remember { mutableStateOf<com.kurmashev.moneta.knowledge.KnRule?>(null) }
    var merchantLine by remember(r.id) { mutableStateOf<String?>(null) }
    val taxaMap by produceState<Map<String, com.kurmashev.moneta.knowledge.KnTaxon>>(emptyMap(), reclass) {
        value = try { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            MonetaApp.instance.db.kn().taxaAll().filter { !it.deleted }.associateBy { it.id } } } catch (_: Exception) { emptyMap() }
    }
    // 1.7.1 (MERCHANT-003, 004): кто продавец — локально, без запросов к Gemini
    LaunchedEffect(r.id) {
        if (r.status == ReceiptStatus.CONFIRMED) return@LaunchedEffect
        val res = try { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            MerchantIdentity.resolve(MonetaApp.instance.db, rm.copy(name = store), items.mapNotNull { it.raw ?: it.name.takeIf { n -> n.isNotBlank() } })
        } } catch (_: Exception) { null } ?: return@LaunchedEffect
        merchantRes = res
        if (!merchantPicked) {
            res.merchant?.let { m -> merchantId = m.id; merchantType = m.businessType ?: rm.type
                if (store.isBlank() || res.status != MerchantName.Status.RECOGNIZED) store = m.name; reclass++ }
            if (res.merchant == null) merchantSel = res.candidates.firstOrNull()?.takeIf { it.strong || res.candidates.size == 1 }?.merchant
        }
    }
    fun pickMerchant(name: String, id: String?) {
        store = name; merchantId = id; merchantPicked = true
        // предложения категорий пересчитываются; ручной выбор владельца не трогается
        applied = false; reclass++
        ReceiptQueue.scope.launch {
            try {
                val db = MonetaApp.instance.db
                // MERCHANT-008: магазин из истории получает профиль по выбору владельца; тип — из профиля
                val m = id?.let { db.kn().merchant(it) }?.takeIf { !it.deleted } ?: MerchantIdentity.ensure(db, name, rm.type)
                // UI-015: заголовок экрана — выбранный продавец (поле магазина неподтверждённого чека)
                MonetaApp.dao.receipt(r.id)?.takeIf { it.status != ReceiptStatus.CONFIRMED && it.store != name }
                    ?.let { MonetaApp.dao.upsertReceipt(it.copy(store = name, updatedAt = System.currentTimeMillis())) }
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    if (m != null && store == name) { merchantId = m.id; merchantType = m.businessType ?: rm.type; reclass++ }
                }
            } catch (_: Exception) {}
        }
    }
    LaunchedEffect(r.id, cats.size, smartOn, reclass) {
        if (!smartOn || cats.isEmpty() || r.status == ReceiptStatus.CONFIRMED) return@LaunchedEffect
        val list = items.toList()
        val mh = SmartClassifier.merchantHint(r.resultJson, store).copy(name = store, id = merchantId)
        val res = try {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val db = MonetaApp.instance.db
                // «по информации о продавце» — прежнее правило «продавец → категория» из уведомлений банка
                val mCat = if (store.isBlank()) null else MonetaApp.dao.merchantRule(PushProcessor.merchantKey(store), OpType.EXPENSE)?.categoryId
                // предварительный профиль продавца: известный или будет создан после сохранения
                merchantLine = when (val f = com.kurmashev.moneta.knowledge.MerchantMatcher.find(db.kn(),
                    com.kurmashev.moneta.knowledge.MerchantMatcher.Query(mh.name.ifBlank { store }, mh.country, mh.city, mh.address, mh.legalName))) {
                    is com.kurmashev.moneta.knowledge.MerchantMatcher.Match.Known -> "Продавец «${f.merchant.name}» — известный" +
                        listOfNotNull(f.merchant.city, f.merchant.country).joinToString(", ").let { if (it.isEmpty()) "" else " · $it" }
                    is com.kurmashev.moneta.knowledge.MerchantMatcher.Match.Ambiguous -> "Продавец «${mh.name}» — похож на несколько профилей; при сохранении не будет выбран"
                    else -> if (store.isBlank()) null else "Продавец «${Merchants.display(store)}» — новый, профиль создастся после сохранения" +
                        listOfNotNull(mh.legalName, mh.address, mh.city, mh.country).joinToString(", ").let { if (it.isEmpty()) "" else ": $it" } +
                        (mh.businessType?.let { " · тип: $it (предположение)" } ?: "")
                }
                SmartClassifier.classify(db, store, list, hints, mh, cats, mCat)
            }
        } catch (_: Exception) { return@LaunchedEffect }
        results = list.zip(res).associate { itemKey(it.first) to it.second }
        com.kurmashev.moneta.knowledge.ReviewLogic.counts(res.map { it to false }).let { c ->
            RecognitionLog.recordClassification(ctx.applicationContext, r.id, c.known, c.new, c.byRule, c.ambiguous)
        }
        if (!applied) {
            applied = true
            // правила и прежние решения владельца важнее предположения нейросети; «Другое» само не ставится
            list.forEachIndexed { i, it ->
                val rr = res[i]
                val c = rr.category
                if (i < items.size && itemKey(items[i]) == itemKey(it) && com.kurmashev.moneta.knowledge.ReviewLogic.canAutoApply(itemKey(it), manual, resolved)) {
                    if (c != null && rr.categoryStatus == SmartClassifier.CategoryStatus.KNOWN)
                        items[i] = items[i].copy(category = c.name, productId = rr.product?.id ?: items[i].productId)
                    else if (rr.product != null) items[i] = items[i].copy(productId = rr.product.id)
                }
                // подкатегория из подтверждённого правила — в любом режиме; «Тип товара» — существующая подходящая
                if (rr.sub != null) subFor[itemKey(it)] = rr.sub.id
                else if (subMode == SmartClassifier.SubMode.TYPE) {
                    val h = SmartClassifier.hintFor(it, hints)
                    val tName = (rr.product?.taxonId ?: h?.taxonId)?.let { t -> taxaMap[t]?.nameRu }
                    SmartClassifier.subSuggestion(subMode, rr.category, h, tName, cats)?.existing?.let { e -> subFor[itemKey(it)] = e.id }
                }
            }
        }
    }
    fun rootNamed(n: String) = expenseCats.firstOrNull { it.name.equals(n, true) }
    /** ключ позиции поменялся (новая сумма) — переносим решения владельца */
    fun rekey(old: String, new: String) {
        if (old == new) return
        results[old]?.let { v -> results = results - old + (new to v) }
        decisions.remove(old)?.let { decisions[new] = it }
        choices.remove(old)?.let { choices[new] = it }
        subFor.remove(old)?.let { subFor[new] = it }
        taxonFor.remove(old)?.let { taxonFor[new] = it }
        if (resolved.remove(old)) resolved += new
        if (manual.remove(old)) manual += new
        if (expanded == old) expanded = new
    }
    fun chooseMath(o: ReceiptMath.Option) {
        val prev = mathOpt
        mathOpt = o
        // суммы позиций = раскладка выбранного варианта (если список позиций не менялся)
        val from = prev?.nets ?: doc?.items?.map { it.sum } ?: return
        if (items.size != o.nets.size || items.size != from.size) return
        items.indices.forEach { k ->
            if (kotlin.math.abs(items[k].sum - from[k]) < 0.005 && kotlin.math.abs(items[k].sum - o.nets[k]) >= 0.005) {
                val old = itemKey(items[k])
                val q = items[k].qty
                items[k] = items[k].copy(sum = o.nets[k], price = if (q > 0) ReceiptPlan.round2(o.nets[k] / q) else o.nets[k])
                rekey(old, itemKey(items[k]))
            }
        }
    }
    var accMenu by remember { mutableStateOf(false) }
    var editIndex by remember { mutableStateOf<Int?>(null) }
    var showPhoto by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var acceptMismatch by remember { mutableStateOf(false) }

    val total = evalExpr(totalText) ?: 0.0
    val itemsSum = ReceiptPlan.round2(items.sumOf { it.sum })
    val diff = ReceiptPlan.round2(total - itemsSum)
    // разница объяснена скидкой на чек, налогом сверху, сбором или округлением — подтверждать её отдельно не нужно
    val mathRest = mathOpt?.let { ReceiptMath.rest(total, items.map { it.sum }, it.adjust) }
    val explained = mathRest != null && kotlin.math.abs(mathRest) < 0.01
    // TRAVEL-001: путешествие всего чека (по умолчанию — активное, как раньше, но видно и меняется до сохранения)
    // и отдельные позиции (ключ позиции → id путешествия, "" — вне путешествия)
    val trips by Store.trips.collectAsState()
    // по умолчанию — только уверенное предложение (даты поездки + её режим + счёт); на сохранении заново не определяется
    var receiptTrip by remember(r.id) { mutableStateOf(TripRules.suggest(date, account, null, false, Store.trips.value, Store.ops.value, store)
        ?.takeIf { it.confident }?.trip?.id) }
    val tripFor = remember(r.id) { mutableStateMapOf<String, String>() }
    var tripSheet by remember { mutableStateOf<List<String>?>(null) }      // null — закрыто; пусто — весь чек; ключи — выбранные позиции
    fun tripOfItem(it: ReceiptItem): String? = tripFor[itemKey(it)]?.let { v -> v.ifEmpty { null } } ?: if (itemKey(it) in tripFor) null else receiptTrip
    val itemTrips = items.map { tripOfItem(it) }
    val lines = ReceiptPlan.build(items, total, mode, store, itemTrips)

    // Трата из уведомления банка на ту же сумму (±2 дня) — чек дополнит её, а не создаст дубль.
    // Выбирается сама, только если она одна; несколько похожих — выбирает пользователь.
    val allOps by Store.ops.collectAsState()
    val curNow = currency.trim().uppercase()
    val candidates = remember(allOps, total, curNow, date) {
        // в той же валюте или покупка за границей: чек в батах, банк списал в тенге и указал сумму в батах
        ReceiptBankMatch.candidates(allOps, total, curNow, date)
    }
    var linkId by remember(candidates.map { it.id }) { mutableStateOf(candidates.singleOrNull()?.id) }
    // COL-010: эта покупка уже записана вручную из коллекции — предложить связать (только по выбору владельца)
    val allReceipts by remember { MonetaApp.dao.receipts() }.collectAsState(emptyList())
    val manualMatches = remember(allReceipts, allOps, store, date, total) {
        runCatching { com.kurmashev.moneta.knowledge.ManualPurchase.matches(allReceipts, allOps, store, date, total, items.toList(), r.id) }.getOrDefault(emptyList())
    }
    var mergeId by remember(manualMatches.map { it.manual.id }) { mutableStateOf<String?>(null) }
    val linkTo = candidates.firstOrNull { it.id == linkId }?.takeIf { mergeId == null }

    var askRate by remember { mutableStateOf<RateAsk?>(null) }
    val rates = remember(r.id) { mutableStateMapOf<String, Double>() }   // курсы, введённые вручную, когда своих нет
    fun save() {
        val acc = account ?: run { Toast.makeText(ctx, "Выберите счёт", Toast.LENGTH_SHORT).show(); return }
        if (total <= 0) { Toast.makeText(ctx, "Проверьте итог", Toast.LENGTH_SHORT).show(); return }
        if (check?.status == ReceiptMath.Status.AMBIGUOUS && mathOpt == null) {
            Toast.makeText(ctx, "Выберите, как учесть скидки и налоги", Toast.LENGTH_LONG).show(); return
        }
        if (kotlin.math.abs(diff) >= 0.01 && !acceptMismatch && !explained) {
            Toast.makeText(ctx, "Сумма позиций не сходится с итогом — исправьте или подтвердите разницу", Toast.LENGTH_LONG).show(); return
        }
        // SC-003: каждая запись плана — в существующей категории; подмены «запасной» категорией при сохранении нет
        lines.map { it.category }.distinct().firstOrNull { n -> expenseCats.none { it.name.equals(n, true) } }?.let { n ->
            Toast.makeText(ctx, "Категория «$n» не найдена — выберите категорию позиции", Toast.LENGTH_LONG).show(); return
        }
        saving = true
        prefs.receiptMode = mode.name; prefs.subMode = subMode.name
        val draft = ReceiptSaver.Draft(r.id, store, date, currency, total, items.toList(), mode, merchantSub, acc, linkTo?.id, items.map { tripOfItem(it) }, rates.toMap())
        val merge = mergeId
        ReceiptQueue.scope.launch {
            val out = if (merge != null) com.kurmashev.moneta.knowledge.ManualPurchase.mergeIntoReceipt(merge, draft) else ReceiptSaver.confirm(draft)
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                saving = false
                when (out) {
                    is ReceiptSaver.Outcome.Saved -> {
                        if (smartOn) {
                            // созданные владельцем товарные группы — в подсказки позиций (для нового товара)
                            val hs = if (taxonFor.isEmpty()) hints else hints.map { (it0, h) ->
                                val k = draft.items.firstOrNull { d -> SmartClassifier.hintFor(d, listOf(it0 to h)) != null }?.let { itemKey(it) }
                                it0 to (k?.let { taxonFor[it] }?.let { t -> h.copy(taxonId = t) } ?: h)
                            }
                            val showRemember = merchantPicked && !rm.raw.isNullOrBlank() && store.isNotBlank() && !Merchants.same(rm.raw!!, store)
                            learnAfterSave(r, draft.items, store, hs, decisions.toMap(), choices.toMap(), subFor.toMap(),
                                SmartClassifier.merchantHint(r.resultJson, store).copy(name = store, id = merchantId, raw = rm.raw,
                                    ids = rm.ids, remember = showRemember && rememberRaw))
                        }
                        Toast.makeText(ctx, if (out.linked) "Чек привязан к трате из уведомления — без второго списания"
                            else "Чек сохранён: ${out.ops} ${if (out.ops == 1) "запись" else "записи"}, одно списание", Toast.LENGTH_SHORT).show()
                        onDone()
                    }
                    ReceiptSaver.Outcome.AlreadySaved -> { Toast.makeText(ctx, "Этот чек уже сохранён", Toast.LENGTH_SHORT).show(); onDone() }
                    is ReceiptSaver.Outcome.NoRate -> askRate = RateAsk(out.from, out.to) { rates[ReceiptSaver.rateKey(out.from, out.to)] = it; save() }
                    is ReceiptSaver.Outcome.Error -> Toast.makeText(ctx, out.message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }
    askRate?.let { a -> RateAskDialog(a) { askRate = null } }

    Column(Modifier.fillMaxSize().imePadding()) {
        val dupsAll by remember { MonetaApp.dao.receipts() }.collectAsState(emptyList())
        val dupList = remember(dupsAll, r) { ReceiptDup.check(r, dupsAll.filter { it.status == ReceiptStatus.CONFIRMED }) }
        // Collection 2.0 (PRICE-003): сравнение цен до сохранения — только подсказка, в каталог ничего не пишется
        val priceObs = remember(dupsAll) { com.kurmashev.moneta.knowledge.PriceIntel.observations(dupsAll) }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (r.status == ReceiptStatus.REJECTED) item {
                Text("Чек отклонён и в балансе не участвует. Можно проверить и сохранить заново.", color = C.Gold, fontSize = 13.sp)
            }
            // повтор уже сохранённого чека (другое фото того же документа и т. п.) — предупредить ДО сохранения
            if (dupList.isNotEmpty()) item {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Card)
                    .border(1.dp, ZC.Warn.copy(alpha = 0.6f), RoundedCornerShape(14.dp)).padding(12.dp)) {
                    Text("⚠ Такой чек, похоже, уже сохранён", color = ZC.Warn, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    dupList.forEach { m ->
                        Text("${m.other.store} · ${dayTitle(m.other.date)} · ${money(m.other.total, m.other.currency)} — ${m.reasons.joinToString("; ")}",
                            color = C.Text, fontSize = 12.sp)
                    }
                    Text("Проверьте, не сохраняете ли покупку второй раз. Решение за вами — ничего не объединяется само.", color = C.Dim, fontSize = 11.sp)
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Проверьте и сохраните", color = C.Dim, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    TextButton({ showPhoto = !showPhoto }) { Text(if (showPhoto) "Скрыть фото" else "Сверить с фото", color = C.Mint) }
                }
            }
            if (showPhoto) item { Photo(r) }
            // 1.7.1: продавец не определён — возможные продавцы и выбор
            val merchantCard = merchantRes?.takeIf { res -> !merchantPicked && merchantId == null && (res.status != MerchantName.Status.RECOGNIZED || res.candidates.isNotEmpty()) }
            merchantCard?.let { res -> item {
                MerchantCard(res, rm.raw, merchantSel?.id, onSelect = { merchantSel = it },
                    onConfirm = { merchantSel?.let { m -> pickMerchant(m.name, m.id) } }, onOther = { pickerOpen = true })
            } }
            if (merchantPicked && !rm.raw.isNullOrBlank() && store.isNotBlank() && !Merchants.same(rm.raw!!, store)) item {
                RememberSpellingCard(rm.raw!!, store, rm.ids, rememberRaw) { rememberRaw = it }
            }
            if (dateFix != null) item(key = "datefix") {
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Card).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (date == dateFix) "⚠ В чеке распознан ${dayTitle(r.date).substringBefore(",")} — похоже, ошибка года. Поставлено: ${dayTitle(dateFix).substringBefore(",")}"
                        else "Дата как в распознанном чеке: ${dayTitle(r.date).substringBefore(",")}", color = ZC.Warn, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Text(if (date == dateFix) "Вернуть" else "Исправить", color = C.Gold, fontSize = 13.sp,
                        modifier = Modifier.clip(RoundedCornerShape(50)).clickable { date = if (date == dateFix) r.date else dateFix }.padding(8.dp))
                }
            }
            // 1.7.1: проверка ответа нейросети — только предупреждения, ничего не исправляется само
            if (warnings.isNotEmpty()) item {
                var open by remember { mutableStateOf(false) }
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Card).clickable { open = !open }.padding(12.dp)) {
                    Text("⚠ Проверьте распознанное: ${warnings.size} ${plural(warnings.size, "замечание", "замечания", "замечаний")}" + if (open) "" else " ›",
                        color = ZC.Warn, fontSize = 13.sp)
                    if (open) warnings.forEach { Text("• $it", color = C.Text, fontSize = 12.sp) }
                }
            }
            item {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Card).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // UI-018: если сверху карточка «Продавец не определён» — статус здесь не повторяется
                    MerchantField(store, when {
                        merchantPicked -> "Выбрано вручную"
                        merchantId != null -> merchantRes?.why ?: MerchantName.Status.KNOWN.label
                        merchantCard != null -> null
                        else -> merchantRes?.status?.label
                    }, Modifier.fillMaxWidth(), merchantType, if (merchantId != null) ({ profileOpen = true }) else null) { pickerOpen = true }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        // UI-016: разряды «1 200» — только при показе; в поле остаются цифры как введены
                        BasicField(totalText, { totalText = it }, "Итог чека", Modifier.weight(1f), GroupDigits,
                            androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal))
                        BasicField(currency, { currency = it.uppercase().take(4) }, "Валюта", Modifier.width(90.dp))
                    }
                    if (curNow.isNotEmpty() && !com.kurmashev.moneta.receipt.Currency.isIso(curNow)) Text("«$curNow» — не код валюты ISO 4217", color = ZC.Warn, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val cal = Calendar.getInstance().apply { timeInMillis = date }
                        OutlinedButton({
                            DatePickerDialog(ctx, { _, y, mo, d -> date = Calendar.getInstance().apply { timeInMillis = date; set(y, mo, d) }.timeInMillis },
                                cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
                        }, Modifier.weight(1f)) {
                            Icon(Icons.Filled.CalendarMonth, null, tint = C.Mint); Spacer(Modifier.width(6.dp))
                            Text(dayTitle(date).substringBefore(","), color = C.Text, maxLines = 1)
                        }
                        Box(Modifier.weight(1f)) {
                            OutlinedButton({ accMenu = true }, Modifier.fillMaxWidth(), enabled = linkTo == null) {
                                Text(if (linkTo != null) "счёт из уведомления" else account?.let { "${it.name} · ${symbol(it.currency)}" } ?: "Счёт?", color = C.Text, maxLines = 1)
                            }
                            DropdownMenu(accMenu, { accMenu = false }) {
                                accounts.forEach { a -> DropdownMenuItem(text = { Text("${a.name} · ${symbol(a.currency)}") }, onClick = { account = a; accMenu = false }) }
                            }
                        }
                    }
                    if (linkTo == null && account != null && account!!.currency != currency.uppercase())
                        Text("Чек в ${currency.uppercase()}, счёт в ${account!!.currency} — суммы пересчитаются по курсу на дату чека", color = C.Gold, fontSize = 12.sp)
                }
            }
            // ---- 1.7.1: скидки, налоги, сбор, округление ----
            if (check != null) item {
                MathCard(check, mathOpt, mathRest ?: ReceiptMath.rest(total, items.map { it.sum }, check.chosen.adjust), curNow,
                    { money(it).replace(" ", "") }) { chooseMath(it) }
            }
            // ---- Сверка сумм ----
            item {
                val ok = kotlin.math.abs(diff) < 0.01 || explained
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if (ok) C.Card else C.Expense.copy(alpha = 0.12f)).padding(12.dp)) {
                    Text("Позиции ${money(itemsSum, curNow)} · итог ${money(total, curNow)}" + when {
                        kotlin.math.abs(diff) < 0.01 -> " ✓"
                        explained -> " · разница ${money(diff, curNow)} объяснена ✓"
                        else -> " · разница ${money(diff, curNow)}"
                    }, color = if (ok) C.Dim else C.Text, fontSize = 13.sp)
                    if (!ok) {
                        Text("Скидка, налог, сервисный сбор или неточное распознавание. Исправьте позиции или итог — " +
                            "или подтвердите: разница распределится по позициям пропорционально.", color = C.Dim, fontSize = 12.sp)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(acceptMismatch, { acceptMismatch = it }, colors = CheckboxDefaults.colors(checkedColor = C.Gold, checkmarkColor = C.OnAccent))
                            Text("Итог верный, разницу учесть", color = C.Text, fontSize = 13.sp)
                        }
                        TextButton({ totalText = money(itemsSum).replace(" ", ""); acceptMismatch = false }) { Text("Взять итог = сумме позиций", color = C.Mint) }
                    }
                }
            }
            // ---- Как записать ----
            item {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.CardHi).padding(12.dp)) {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ReceiptPlan.Mode.values().forEach { m -> Chip(m.title, mode == m) { mode = m } }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                        Text("Подкатегория: ", color = C.Dim, fontSize = 13.sp)
                        Box {
                            Text(subMode.title + " ›", color = C.Gold, fontSize = 13.sp, modifier = Modifier.clickable { subMenu = true })
                            DropdownMenu(subMenu, { subMenu = false }) {
                                SmartClassifier.SubMode.values().forEach { sm -> DropdownMenuItem(text = { Text(sm.title) }, onClick = {
                                    subMenu = false
                                    if (sm != subMode) {
                                        subMode = sm
                                        // подкатегории, предложенные прежним режимом, снимаются; выбор из правил и ручной — остаются
                                        val keep = items.mapNotNull { i -> results[itemKey(i)]?.sub?.let { itemKey(i) to it.id } }.toMap()
                                        subFor.keys.toList().forEach { k -> if (k !in keep && k !in manual) subFor.remove(k) }
                                        hiddenSubs.clear()
                                    }
                                }) }
                            }
                        }
                    }
                    if (subMode == SmartClassifier.SubMode.MERCHANT && store.isBlank()) Text("Укажите магазин — он станет подкатегорией", color = C.Dim, fontSize = 12.sp)
                    Spacer(Modifier.height(6.dp))
                    Text("Запишется так (${lines.size} ${if (lines.size == 1) "запись" else "записи"}, одно списание ${money(total, curNow)}):", color = C.Dim, fontSize = 12.sp)
                    lines.forEach { l ->
                        val c = expenseCats.firstOrNull { it.name == l.category }
                        val sub = l.items.map { k -> items.getOrNull(k)?.let { subFor[itemKey(it)] } }.distinct().singleOrNull()
                            ?.let { id -> cats.firstOrNull { it.id == id }?.name }
                        Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            CatIcon(c?.icon ?: "other", c?.color ?: 0xFF9AA5A0, 28)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(l.category + when {
                                    sub != null -> " › $sub"
                                    merchantSub && store.isNotBlank() -> " › ${Merchants.display(store)}"
                                    else -> ""
                                }, color = C.Text, fontSize = 13.sp)
                                if (l.comment.isNotBlank()) Text(l.comment, color = C.Dim, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text(money(l.amount, curNow), color = C.Text, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                    }
                }
            }
            val entries = items.mapNotNull { i -> results[itemKey(i)]?.let { itemKey(i) to it } }
            if (smartOn && results.isNotEmpty()) {
                val counts = com.kurmashev.moneta.knowledge.ReviewLogic.counts(entries.map { (k, v) -> v to (k in resolved) })
                val diag = RecognitionLog.get(ctx, r.id)
                val diagLine = diag?.let { d ->
                    "Gemini: ${d.requests} ${plural(d.requests, "запрос", "запроса", "запросов")}, повторных ${d.retries}" +
                        (if (d.tokensIn != null || d.tokensOut != null) " · токены ${d.tokensIn ?: "—"} / ${d.tokensOut ?: "—"}" else " · токены Gemini не вернул") +
                        (if (d.model.isNotEmpty()) " · ${d.model}" else "") +
                        (if (d.trail.isNotEmpty() && d.retries > 0) " · ход: ${d.trail}" else "") +
                        " · известных ${counts.known}, новых ${counts.new}, по правилам ${counts.byRule}, неоднозначных ${counts.ambiguous}"
                } ?: (if (r.model.isNotEmpty()) "Распознано до 1.7.1 — число запросов не записывалось" else null)
                item { SmartSummary(counts, items.size, filter, { filter = it }, merchantLine, diagLine) { checkOpen = true } }
                // групповое подтверждение одинаковых предложений
                com.kurmashev.moneta.knowledge.ReviewLogic.bulk(entries, (resolved + manual).toSet()).forEach { b ->
                    item(key = "bulk-" + b.categoryId) {
                        BulkCard(b) {
                            b.keys.forEach { k -> resolved += k }
                            Toast.makeText(ctx, "Подтверждено: «${b.categoryName}» — ${b.keys.size}", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
                // подкатегории по типу товара (режимы «Тип товара» и «Всегда спрашивать») — одной карточкой на одинаковые
                if (subMode == SmartClassifier.SubMode.TYPE || subMode == SmartClassifier.SubMode.ASK) {
                    val subs = items.mapNotNull { i ->
                        val k = itemKey(i)
                        if (k in subFor) return@mapNotNull null
                        val res = results[k]
                        val root = rootNamed(i.category)
                        val h = SmartClassifier.hintFor(i, hints)
                        val tName = (res?.product?.taxonId ?: taxonFor[k] ?: h?.taxonId)?.let { t -> taxaMap[t]?.nameRu }
                        SmartClassifier.subSuggestion(subMode, root, h, tName, cats)?.let { s -> Triple(k, root!!, s) }
                    }.groupBy { (_, root, s) -> root.id + "|" + com.kurmashev.moneta.knowledge.KnText.norm(s.name) }
                        .filter { it.key !in hiddenSubs }
                    subs.forEach { (gk, l) ->
                        val (_, root, s) = l.first()
                        item(key = "sub-$gk") {
                            SubProposalCard(root.name, s.name, s.existing != null, l.size, onApply = {
                                val target = s.existing ?: cats.firstOrNull { it.parentId == root.id && !it.deleted &&
                                    com.kurmashev.moneta.knowledge.KnText.norm(it.name) == com.kurmashev.moneta.knowledge.KnText.norm(s.name) }
                                    ?: CategoryEntity(name = s.name, type = OpType.EXPENSE, icon = root.icon, color = root.color, parentId = root.id)
                                        .also { c -> ReceiptQueue.scope.launch { MonetaApp.dao.upsertCategory(c) } }
                                l.forEach { (k, _, _) -> subFor[k] = target.id }
                            }, onSkip = { hiddenSubs += gk })
                        }
                    }
                }
                val groups = SmartClassifier.groupProposals(items.map { results[itemKey(it)] ?: SmartClassifier.Result(
                    SmartClassifier.ProductStatus.NEW, SmartClassifier.CategoryStatus.KNOWN) })
                    .filter { g -> g.name !in hiddenProposals && g.indexes.any { itemKey(items[it]) !in resolved } }
                groups.forEach { g -> item(key = "prop-" + g.name) {
                    val keys = g.indexes.map { itemKey(items[it]) }
                    fun setAll(catName: String, sub: String? = null) {
                        g.indexes.forEach { i -> items[i] = items[i].copy(category = catName) }
                        keys.forEach { k -> resolved += k; manual += k; if (sub != null) subFor[k] = sub else subFor.remove(k) }
                        hiddenProposals += g.name
                    }
                    ProposalCard(g, g.indexes.size, money(g.indexes.sumOf { items[it].sum }, curNow), expenseCats,
                        onRoot = { name ->
                            val dup = com.kurmashev.moneta.knowledge.CategoryMatch.similar(name, expenseCats)
                            if (dup != null) { setAll(dup.name); Toast.makeText(ctx, "Такая категория уже есть — «${dup.name}»", Toast.LENGTH_SHORT).show() }
                            else {
                                val (icon, color) = ProposalStyle.of(name, g.proposal.icon)
                                val c = CategoryEntity(name = name, type = OpType.EXPENSE, icon = icon, color = color)
                                ReceiptQueue.scope.launch { MonetaApp.dao.upsertCategory(c) }
                                setAll(name)
                            }
                        },
                        onSub = { parent, name ->
                            val siblings = cats.filter { it.parentId == parent.id && !it.deleted }
                            val dup = com.kurmashev.moneta.knowledge.CategoryMatch.similar(name, siblings)
                            val sub = dup ?: CategoryEntity(name = name, type = OpType.EXPENSE, icon = parent.icon, color = parent.color, parentId = parent.id)
                                .also { c -> ReceiptQueue.scope.launch { MonetaApp.dao.upsertCategory(c) } }
                            setAll(parent.name, sub.id)
                        },
                        onExisting = { c -> setAll(c.name) },
                        onManual = { hiddenProposals += g.name; checkOpen = true },
                        onLeave = { hiddenProposals += g.name
                            Toast.makeText(ctx, "Чек останется на проверке — нажмите «Позже»", Toast.LENGTH_LONG).show() })
                } }
            }
            item(key = "trip") {
                val inTrip = lines.filter { it.trip != null }.sumOf { it.amount }
                ReceiptTripCard(receiptTrip, tripFor.size, ReceiptPlan.round2(inTrip), ReceiptPlan.round2(total - inTrip), curNow,
                    mode == ReceiptPlan.Mode.ONE && ReceiptPlan.mixedTrips(items, itemTrips),
                    onPick = { tripSheet = emptyList() }, onReset = { tripFor.clear() }, onSplitMode = { mode = ReceiptPlan.Mode.CATEGORIES })
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (selecting) "Выберите позиции" else "Позиции (${items.size})", color = C.Dim, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    TextButton({ selecting = !selecting; if (!selecting) selKeys.clear() }) { Text(if (selecting) "Готово" else "Выбрать", color = C.Gold) }
                    if (!selecting) TextButton({
                        items.add(ReceiptItem("", 1.0, 0.0, 0.0, items.lastOrNull()?.category ?: expenseCats.firstOrNull()?.name ?: "Другое"))
                        editIndex = items.size - 1
                    }) { Text("+ позиция", color = C.Gold) }
                }
            }
            // ---- SC-004: массовые действия — только для этого чека; правило — отдельно, по подтверждению ----
            if (selecting) item(key = "bulk-bar") {
                val selItems = items.filter { itemKey(it) in selKeys }
                val oneRoot = selItems.map { it.category }.distinct().singleOrNull()?.let { rootNamed(it) }
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.CardHi).padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Выбрано ${selKeys.size} из ${items.size}", color = C.Text, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        TextButton({ if (selKeys.size == items.size) selKeys.clear() else { selKeys.clear(); selKeys.addAll(items.map { itemKey(it) }) } }) {
                            Text(if (selKeys.size == items.size) "Снять все" else "Все", color = C.Mint)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.weight(1f)) {
                            ZeniSecondaryButton("Категория", Modifier.fillMaxWidth(), enabled = selKeys.isNotEmpty()) { bulkCatMenu = true }
                            DropdownMenu(bulkCatMenu, { bulkCatMenu = false }) {
                                expenseCats.forEach { c -> DropdownMenuItem(text = { Text(c.name) }, onClick = {
                                    bulkCatMenu = false
                                    val keys = selKeys.toList()
                                    items.indices.forEach { i -> val k = itemKey(items[i]); if (k in keys) {
                                        if (items[i].category != c.name) subFor.remove(k)
                                        items[i] = items[i].copy(category = c.name)
                                    } }
                                    keys.forEach { k -> if (k !in manual) manual += k; if (k !in resolved) resolved += k; decisions.remove(k) }
                                    ruleOffer = keys to c
                                }) }
                            }
                        }
                        Box(Modifier.weight(1f)) {
                            ZeniSecondaryButton("Подкатегория", Modifier.fillMaxWidth(), enabled = selKeys.isNotEmpty() && oneRoot != null) { bulkSubMenu = true }
                            DropdownMenu(bulkSubMenu, { bulkSubMenu = false }) {
                                DropdownMenuItem(text = { Text("Без подкатегории") }, onClick = { bulkSubMenu = false; selKeys.forEach { subFor.remove(it) } })
                                cats.filter { it.parentId == oneRoot?.id && !it.deleted }.forEach { c -> DropdownMenuItem(text = { Text(c.name) }, onClick = {
                                    bulkSubMenu = false; selKeys.forEach { k -> subFor[k] = c.id; if (k !in manual) manual += k }
                                }) }
                                DropdownMenuItem(text = { Text("＋ Новая подкатегория…") }, onClick = { bulkSubMenu = false; newSubFor = oneRoot })
                            }
                        }
                    }
                    ZeniSecondaryButton("Путешествие для выбранных", Modifier.fillMaxWidth(), enabled = selKeys.isNotEmpty()) { tripSheet = selKeys.toList() }
                    Text("Меняется только этот чек.", color = C.Dim, fontSize = 11.sp)
                }
            }
            ruleOffer?.let { (keys, c) -> item(key = "rule-offer") {
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Card).padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("«${c.name}» — ${keys.size} ${plural(keys.size, "позиция", "позиции", "позиций")}, только в этом чеке", color = C.Text, fontSize = 13.sp)
                        Text("Можно запомнить как правило для будущих покупок", color = C.Dim, fontSize = 11.sp)
                    }
                    TextButton({ ruleOffer = null }) { Text("Нет", color = C.Dim) }
                    TextButton({ ruleAsk = true }) { Text("Правило…", color = C.Gold) }
                }
            } }
            items.withIndex().filter { (_, it) -> !smartOn || results.isEmpty() ||
                com.kurmashev.moneta.knowledge.ReviewLogic.matches(filter, results[itemKey(it)], itemKey(it) in resolved)
            }.forEach { (i, it) -> item(key = "row-$i") {
                val k = itemKey(it)
                val res = if (smartOn) results[k] else null
                val open = expanded == k
                val picked = k in selKeys
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (picked) C.Gold.copy(alpha = 0.12f) else C.Card)
                    .clickable { when {
                        selecting -> if (picked) selKeys.remove(k) else selKeys.add(k)
                        res == null && !smartOn -> editIndex = i
                        else -> expanded = if (open) null else k
                    } }.padding(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (selecting) Checkbox(picked, { c -> if (c) selKeys.add(k) else selKeys.remove(k) },
                            colors = CheckboxDefaults.colors(checkedColor = C.Gold, checkmarkColor = C.OnAccent))
                        Column(Modifier.weight(1f)) {
                            Text(it.name.ifBlank { "без названия" }, color = C.Text, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(it.category + (subFor[k]?.let { sid -> cats.firstOrNull { c -> c.id == sid }?.let { c -> " › ${c.name}" } } ?: "") +
                                if (it.qty != 1.0 && it.qty > 0) " · ${ReceiptPlan.itemComment(it).substringAfter("×", "").let { q -> "×$q" }} по ${money(it.price)}" else "",
                                color = C.Mint, fontSize = 12.sp)
                            res?.let { rr -> if (k !in resolved || k in manual) SmartChips(rr, if (k in manual) SmartClassifier.Basis.MANUAL.label else null) }
                            PriceLine(com.kurmashev.moneta.knowledge.PriceIntel.check(it.productId ?: res?.product?.id, store, currency,
                                it, date, priceObs, r.id), currency)
                        }
                        Text(money(it.sum), color = C.Text)
                        IconButton({ items.removeAt(i); if (expanded == k) expanded = null }) { Icon(Icons.Filled.Close, "Убрать", tint = C.Dim, modifier = Modifier.size(18.dp)) }
                    }
                    if (open) {
                        val h = SmartClassifier.hintFor(it, hints)
                        val tId = taxonFor[k] ?: res?.product?.taxonId ?: h?.taxonId
                        val tPath = tId?.takeIf { t -> t in taxaMap }?.let { t -> com.kurmashev.moneta.knowledge.Taxonomy.path(t, taxaMap) }
                        val root = rootNamed(it.category)
                        val sub = if (k in subFor) null else SmartClassifier.subSuggestion(subMode, root, h, tId?.let { t -> taxaMap[t]?.nameRu }, cats)
                        val nt = h?.newTaxon?.takeIf { tPath == null && k !in taxonFor }
                        ItemDetails(it, res, h, if (k in manual) SmartClassifier.Basis.MANUAL.label else null, tPath,
                            sub, k in subFor, nt, nt?.parentId?.let { p -> taxaMap[p]?.nameRu },
                            onEdit = { editIndex = i },
                            onRule = res?.rule?.let { rule -> { ruleOpen = rule } },
                            onSub = if (sub != null && root != null) ({
                                val target = sub.existing ?: CategoryEntity(name = sub.name, type = OpType.EXPENSE, icon = root.icon, color = root.color, parentId = root.id)
                                    .also { c -> ReceiptQueue.scope.launch { MonetaApp.dao.upsertCategory(c) } }
                                subFor[k] = target.id
                            }) else null,
                            onTaxon = if (nt != null) ({
                                // товарная группа, предложенная Gemini, создаётся только по нажатию владельца
                                val parent = nt.parentId?.takeIf { p -> p in taxaMap }
                                ReceiptQueue.scope.launch {
                                    val id = when (val a = com.kurmashev.moneta.knowledge.Taxonomy.add(com.kurmashev.moneta.knowledge.Knowledge.repo(MonetaApp.instance.db), parent, nt.name)) {
                                        is com.kurmashev.moneta.knowledge.Taxonomy.AddResult.Added -> a.node.id
                                        is com.kurmashev.moneta.knowledge.Taxonomy.AddResult.Duplicate -> a.existing.id
                                        is com.kurmashev.moneta.knowledge.Taxonomy.AddResult.Invalid -> null
                                    }
                                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) { if (id != null) taxonFor[k] = id; reclass++ }
                                }
                            }) else null)
                    }
                }
            } }
        }
        // ---- COL-010: та же покупка уже записана вручную из коллекции ----
        if (manualMatches.isNotEmpty()) Column(Modifier.fillMaxWidth().background(C.Card).padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text("Похоже, эта покупка уже записана вручную:", color = C.Text, fontSize = 13.sp)
            manualMatches.take(2).forEach { m ->
                val sel = m.manual.id == mergeId
                Row(Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(12.dp))
                    .background(if (sel) C.Gold.copy(alpha = 0.15f) else C.CardHi)
                    .clickable { mergeId = if (sel) null else m.manual.id }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(sel, { mergeId = if (sel) null else m.manual.id }, colors = RadioButtonDefaults.colors(selectedColor = C.Gold))
                    Column(Modifier.weight(1f)) {
                        Text("${m.manual.store} · ${money(m.manual.total, m.manual.currency)} · ${dayTitle(m.manual.date)}", color = C.Text, fontSize = 14.sp)
                        if (m.same.isNotEmpty()) Text("Совпадают: " + m.same.take(4).joinToString(", "), color = C.Dim, fontSize = 12.sp)
                        if (m.onlyReceipt.isNotEmpty()) Text("Только в чеке: " + m.onlyReceipt.take(4).joinToString(", "), color = C.Dim, fontSize = 12.sp)
                        if (m.onlyManual.isNotEmpty()) Text("Только в ручной записи: " + m.onlyManual.take(4).joinToString(", "), color = C.Dim, fontSize = 12.sp)
                        if (kotlin.math.abs(m.diff) >= 0.01) Text("Сумма чека отличается на ${money(m.diff, m.manual.currency)} — списание останется " +
                            "${money(m.manual.total, m.manual.currency)}; исправить его можно в операции", color = C.Gold, fontSize = 12.sp)
                    }
                }
            }
            Text(if (mergeId != null) "Чек заменит ручную запись состава — второго списания и двойных цен не будет." else "Если это другая покупка — оставьте без выбора.",
                color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
        }
        // ---- Та же покупка уже записана из уведомления ----
        if (candidates.isNotEmpty() && mergeId == null) Column(Modifier.fillMaxWidth().background(C.Card).padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(if (candidates.size == 1) "Эта покупка уже записана из уведомления банка:" else "Похожие траты из уведомлений — выберите свою:",
                color = C.Text, fontSize = 13.sp)
            candidates.take(3).forEach { o ->
                val sel = o.id == linkId
                Row(Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(12.dp))
                    .background(if (sel) C.Gold.copy(alpha = 0.15f) else C.CardHi)
                    .clickable { linkId = if (sel) null else o.id }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(sel, { linkId = if (sel) null else o.id }, colors = RadioButtonDefaults.colors(selectedColor = C.Gold))
                    Column(Modifier.weight(1f)) {
                        Text("−${money(o.amount, o.currency)} · ${o.comment.ifBlank { "без описания" }}", color = C.Text, fontSize = 14.sp)
                        com.kurmashev.moneta.push.Fx.parse(o.tags)?.takeIf { it.currency == curNow }?.let { f ->
                            Text("${money(f.amount, f.currency)} по курсу банка", color = C.Dim, fontSize = 12.sp)
                        }
                        Text(dayTitle(o.date) + " " + SimpleDateFormat("HH:mm", Locale.US).format(Date(o.date)), color = C.Dim, fontSize = 12.sp)
                    }
                }
            }
            Text(if (linkTo != null) "Чек разложит эту трату по товарам — второго списания не будет." else "Чек сохранится отдельной покупкой.",
                color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
        }
        Row(Modifier.fillMaxWidth().background(C.Card).navigationBarsPadding().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (r.status != ReceiptStatus.REJECTED) OutlinedButton({ ReceiptQueue.scope.launch { ReceiptSaver.reject(r.id) }; onDone() },
                Modifier.height(52.dp), shape = RoundedCornerShape(14.dp)) { Text("Отклонить", color = C.Dim) }
            OutlinedButton(onDone, Modifier.weight(1f).height(52.dp), shape = RoundedCornerShape(14.dp)) { Text("Позже", color = C.Text) }
            Button({ save() }, Modifier.weight(1f).height(52.dp), enabled = !saving && lines.isNotEmpty(), shape = RoundedCornerShape(14.dp)) {
                Text(if (linkTo != null || mergeId != null) "Привязать" else "Сохранить", fontWeight = FontWeight.SemiBold)
            }
        }
    }

    // ---- 1.7.x: область применения решения, «Проверить новые», правило ----
    scopeFor?.let { (key, catName) ->
        val it0 = items.firstOrNull { itemKey(it) == key }
        if (it0 == null) scopeFor = null
        else {
            val res = results[key]
            val taxon = (taxonFor[key] ?: res?.product?.taxonId ?: SmartClassifier.hintFor(it0, hints)?.taxonId)?.takeIf { it in taxaMap }
            ScopeSheet(it0, res, store, catName, taxon?.let { com.kurmashev.moneta.knowledge.Taxonomy.path(it, taxaMap) }, onPick = { scope ->
                val c = rootNamed(catName)
                if (c != null) decisions[key] = com.kurmashev.moneta.knowledge.Learning.Decision(-1, scope, c.id, subFor[key])
                resolved += key; scopeFor = null
            }, onClose = { resolved += key; scopeFor = null })
        }
    }
    tripSheet?.let { keys ->
        val whole = keys.isEmpty()
        TripSheet(if (whole) "Путешествие для всего чека" else "Путешествие для ${keys.size} ${plural(keys.size, "позиции", "позиций", "позиций")}",
            if (whole) receiptTrip else keys.firstOrNull()?.let { k -> tripFor[k]?.ifEmpty { null } ?: if (k in tripFor) null else receiptTrip },
            onDismiss = { tripSheet = null }) { picked ->
            if (whole) { receiptTrip = picked; tripFor.clear() }
            else { keys.forEach { k -> tripFor[k] = picked ?: "" }; selKeys.clear(); selecting = false }
            tripSheet = null
        }
    }
    if (pickerOpen) MerchantPicker(store, merchantId, onPick = { p -> pickerOpen = false; pickMerchant(p.name, p.merchantId) }, onClose = { pickerOpen = false })
    if (profileOpen) merchantId?.let { id -> MerchantProfileSheet(id, onClose = { profileOpen = false }) { upd ->
        // MERCHANT-011, 012: основное название и тип — пересчёт предложений, ручной выбор не трогается
        if (upd.id == merchantId) { merchantType = upd.businessType; if (upd.name != store) pickMerchant(upd.name, upd.id) else { applied = false; reclass++ } }
    } }
    newSubFor?.let { root ->
        var nm by remember { mutableStateOf("") }
        AlertDialog(onDismissRequest = { newSubFor = null }, containerColor = C.Sheet,
            title = { Text("Новая подкатегория в «${root.name}»", color = C.Text) },
            text = { BasicField(nm, { nm = it }, "Название", Modifier.fillMaxWidth()) },
            confirmButton = { TextButton({
                val name = nm.trim()
                if (name.isNotEmpty()) {
                    val ex = com.kurmashev.moneta.knowledge.CategoryMatch.similar(name, cats.filter { it.parentId == root.id && !it.deleted })
                    val sub = ex ?: CategoryEntity(name = name, type = OpType.EXPENSE, icon = root.icon, color = root.color, parentId = root.id)
                        .also { c -> ReceiptQueue.scope.launch { MonetaApp.dao.upsertCategory(c) } }
                    selKeys.forEach { k -> subFor[k] = sub.id; if (k !in manual) manual += k }
                    if (ex != null) Toast.makeText(ctx, "Такая подкатегория уже есть — «${ex.name}»", Toast.LENGTH_SHORT).show()
                }
                newSubFor = null
            }) { Text("Создать", color = C.Gold) } },
            dismissButton = { TextButton({ newSubFor = null }) { Text("Отмена", color = C.Dim) } })
    }
    if (ruleAsk) ruleOffer?.let { (keys, c) ->
        var scope by remember { mutableStateOf(com.kurmashev.moneta.knowledge.RuleScope.PRODUCT) }
        val canMerchant = store.isNotBlank() && !MerchantName.isGeneric(store)
        AlertDialog(onDismissRequest = { ruleAsk = false }, containerColor = C.Sheet,
            title = { Text("Запомнить «${c.name}»?", color = C.Text) },
            text = { Column {
                Row(Modifier.clickable { scope = com.kurmashev.moneta.knowledge.RuleScope.PRODUCT }, verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(scope == com.kurmashev.moneta.knowledge.RuleScope.PRODUCT, { scope = com.kurmashev.moneta.knowledge.RuleScope.PRODUCT })
                    Text("Эти товары (${keys.size}) — всегда «${c.name}»", color = C.Text, fontSize = 13.sp)
                }
                if (canMerchant) Row(Modifier.clickable { scope = com.kurmashev.moneta.knowledge.RuleScope.MERCHANT_ALL }, verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(scope == com.kurmashev.moneta.knowledge.RuleScope.MERCHANT_ALL, { scope = com.kurmashev.moneta.knowledge.RuleScope.MERCHANT_ALL })
                    Text("Все покупки у «$store» — «${c.name}»", color = C.Text, fontSize = 13.sp)
                }
                Text("Правило создастся при сохранении чека и будет действовать на будущие покупки. Прошлые операции не меняются.",
                    color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
            } },
            confirmButton = { TextButton({
                keys.forEach { k -> decisions[k] = com.kurmashev.moneta.knowledge.Learning.Decision(-1, scope, c.id, subFor[k]) }
                ruleAsk = false; ruleOffer = null
                Toast.makeText(ctx, "Правило создастся при сохранении", Toast.LENGTH_SHORT).show()
            }) { Text("Запомнить", color = C.Gold) } },
            dismissButton = { TextButton({ ruleAsk = false }) { Text("Отмена", color = C.Dim) } })
    }
    ruleOpen?.let { rule ->
        val condition by produceState("…", rule.id) {
            value = try { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val kn = MonetaApp.instance.db.kn()
                val mName = rule.merchantId?.let { kn.merchant(it)?.name } ?: "продавец"
                when (rule.scope) {
                    com.kurmashev.moneta.knowledge.RuleScope.PRODUCT -> "товар «${rule.productId?.let { kn.product(it) }?.let { it.nameUser ?: it.rawName } ?: "?"}»"
                    com.kurmashev.moneta.knowledge.RuleScope.PRODUCT_TYPE -> "тип товара ${rule.productType}"
                    com.kurmashev.moneta.knowledge.RuleScope.TAXON -> "товарная группа «${com.kurmashev.moneta.knowledge.Taxonomy.path(rule.taxonId, taxaMap).ifEmpty { rule.taxonId ?: "?" }}»"
                    com.kurmashev.moneta.knowledge.RuleScope.MERCHANT_TYPE -> "${rule.productType} у «$mName»"
                    com.kurmashev.moneta.knowledge.RuleScope.MERCHANT_ALL -> "любая покупка у «$mName»"
                    else -> rule.scope
                }
            } } catch (_: Exception) { rule.scope }
        }
        val target = (cats.firstOrNull { it.id == rule.categoryId }?.name ?: "?") +
            (rule.subcategoryId?.let { s -> cats.firstOrNull { it.id == s }?.name?.let { " › $it" } } ?: "")
        RuleSheet(rule, condition, target, onActive = { on ->
            ReceiptQueue.scope.launch {
                com.kurmashev.moneta.knowledge.Knowledge.repo(MonetaApp.instance.db).saveRule(rule, rule.copy(active = on, updatedAt = System.currentTimeMillis()), "user")
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) { reclass++ }
            }
        }, onClose = { ruleOpen = null })
    }
    if (checkOpen) {
        // Список на время проверки не меняется: ответы отмечаются в нём, а не выкидывают позицию из-под пальца
        val entries = remember { items.filter { itemKey(it) !in resolved }.mapNotNull { it0 -> results[itemKey(it0)]?.takeIf { r0 ->
            com.kurmashev.moneta.knowledge.ReviewLogic.needsDecision(r0) }?.let { it0 to it } } }
        CheckNewSheet(entries, expenseCats,
            onProduct = { it0, p ->
                val k = itemKey(it0); choices[k] = p?.id ?: ""
                val idx = items.indexOfFirst { x -> itemKey(x) == k }
                if (idx >= 0) items[idx] = items[idx].copy(productId = p?.id)
                // категория уже известна — ответ про товар был единственным решением, позиция решена
                if (results[k]?.categoryStatus == SmartClassifier.CategoryStatus.KNOWN && k !in resolved) resolved += k
            },
            chosen = { it0 -> choices[itemKey(it0)] },
            onCategory = { it0, c ->
                val k = itemKey(it0)
                val idx = items.indexOfFirst { x -> itemKey(x) == k }
                if (idx >= 0) items[idx] = items[idx].copy(category = c.name)
                if (results[k]?.rule == null) subFor.remove(k)
                resolved += k; manual += k
            },
            onClose = { checkOpen = false })
    }

    editIndex?.let { i ->
        if (i < items.size) ItemDialog(items[i], expenseCats.map { it.name }, onDelete = { items.removeAt(i); editIndex = null },
            onClose = { editIndex = null }) { n ->
            val old = items[i]
            items[i] = n; editIndex = null
            rekey(itemKey(old), itemKey(n))
            if (smartOn && n.category != old.category) { subFor.remove(itemKey(n)); manual += itemKey(n); scopeFor = itemKey(n) to n.category }
        }
        else editIndex = null
    }
}

/** Редактирование позиции: название, количество, цена, сумма, категория */
@Composable
private fun ItemDialog(item: ReceiptItem, categories: List<String>, onDelete: () -> Unit, onClose: () -> Unit, onSave: (ReceiptItem) -> Unit) {
    var name by remember { mutableStateOf(item.name) }
    var qty by remember { mutableStateOf(if (item.qty > 0) money(item.qty).replace(" ", "") else "1") }
    var price by remember { mutableStateOf(if (item.price > 0) money(item.price).replace(" ", "") else "") }
    var sum by remember { mutableStateOf(if (item.sum > 0) money(item.sum).replace(" ", "") else "") }
    var cat by remember { mutableStateOf(item.category) }
    var menu by remember { mutableStateOf(false) }
    var tried by remember { mutableStateOf(false) }
    var askDelete by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onClose, containerColor = C.Sheet,
        title = { Text("Позиция", color = C.Text) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BasicField(name, { name = it }, "Название", Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BasicField(qty, { qty = it; val q = evalExpr(it); val p = evalExpr(price); if (q != null && p != null) sum = money(q * p).replace(" ", "") }, "Кол-во", Modifier.weight(1f))
                    BasicField(price, { price = it; val q = evalExpr(qty); val p = evalExpr(it); if (q != null && p != null) sum = money(q * p).replace(" ", "") }, "Цена", Modifier.weight(1f))
                }
                BasicField(sum, { sum = it }, "Сумма позиции", Modifier.fillMaxWidth())
                if (evalExpr(sum) == null && (tried || sum.isNotBlank())) FieldError(if (sum.isBlank()) "Введите сумму" else "Проверьте сумму")
                Box {
                    OutlinedButton({ menu = true }, Modifier.fillMaxWidth()) { Text("Категория: $cat", color = C.Text) }
                    DropdownMenu(menu, { menu = false }) { categories.forEach { c -> DropdownMenuItem(text = { Text(c) }, onClick = { cat = c; menu = false }) } }
                }
            }
        },
        confirmButton = {
            TextButton({
                tried = true
                val s = evalExpr(sum) ?: return@TextButton
                val q = evalExpr(qty) ?: 1.0
                // copy: исходная строка чека, связь с товаром и записью сохраняются
                onSave(item.copy(name = name.trim().ifEmpty { "Позиция" }, qty = q, price = evalExpr(price) ?: (if (q > 0) s / q else s), sum = s, category = cat))
            }) { Text("Готово", color = C.Gold) }
        },
        dismissButton = {
            Row {
                TextButton({ askDelete = true }) { Text("Удалить", color = C.Expense) }
                TextButton(onClose) { Text("Отмена", color = C.Dim) }
            }
        }
    )
    if (askDelete) ConfirmDialog("Удалить позицию?", "«${item.name}» не попадёт в сохранённый чек. Остальные позиции не изменятся.",
        "Удалить", onDismiss = { askDelete = false }, onConfirm = onDelete)
}

/**
 * 1.7.x: после того как финансовое ядро сохранило чек — знания (продавец, товары, написания, правила по выбору владельца)
 * и подкатегории, выбранные для позиций. Отдельно от денег: ошибка здесь сохранение чека не отменяет.
 */
private fun learnAfterSave(r: ReceiptEntity, draftItems: List<ReceiptItem>, store: String,
                           hints: List<Pair<ReceiptItem, com.kurmashev.moneta.knowledge.SmartClassifier.Hint>>,
                           decisions: Map<String, com.kurmashev.moneta.knowledge.Learning.Decision>, choices: Map<String, String>, subFor: Map<String, String>,
                           mh: com.kurmashev.moneta.knowledge.SmartClassifier.MerchantHint? = null) {
    ReceiptQueue.scope.launch {
        try {
            val db = MonetaApp.instance.db
            val idx = draftItems.mapIndexed { i, it -> itemKey(it) to i }.toMap()
            com.kurmashev.moneta.knowledge.Learning.afterSave(db, r.id,
                mh ?: com.kurmashev.moneta.knowledge.SmartClassifier.merchantHint(r.resultJson, store).copy(name = store), hints,
                decisions.mapNotNull { (k, d) -> idx[k]?.let { d.copy(index = it) } },
                choices.mapNotNull { (k, p) -> idx[k]?.let { com.kurmashev.moneta.knowledge.Learning.ProductChoice(it, p.ifEmpty { null }) } })
            // выбранные подкатегории: запись чека переносится, только если все её позиции — в одной и той же подкатегории
            if (subFor.isNotEmpty()) {
                val saved = ReceiptAi.itemsFromJson(MonetaApp.dao.receipt(r.id)?.itemsJson ?: "[]")
                saved.withIndex().filter { it.value.opId != null }.groupBy { it.value.opId!! }.forEach { (opId, l) ->
                    val subs = l.map { draftItems.getOrNull(it.index)?.let { d -> subFor[itemKey(d)] } }.distinct()
                    if (subs.size == 1 && subs[0] != null) ReceiptSaver.setCategory(listOf(opId), subs[0]!!)
                }
            }
        } catch (e: Exception) { android.util.Log.w("ZENI", "База знаний: ${e.javaClass.simpleName}") }
    }
}



/** Collection 2.0: статус цены позиции — текст и знак направления, не только цвет */
@Composable
internal fun PriceLine(c: com.kurmashev.moneta.knowledge.PriceIntel.Check, currency: String) {
    val (text, color) = when (c.status) {
        PriceIntel.Status.UP -> "▲ ${PriceIntel.deltaText(c.delta!!) { money(it, currency) }} · было ${money(c.delta.prev.price, currency)}, ${dayTitle(c.delta.prev.date)}" to C.Expense
        PriceIntel.Status.DOWN -> "▼ ${PriceIntel.deltaText(c.delta!!) { money(it, currency) }} · было ${money(c.delta.prev.price, currency)}, ${dayTitle(c.delta.prev.date)}" to C.Mint
        PriceIntel.Status.SAME -> "= Цена не изменилась · ${dayTitle(c.delta!!.prev.date)}" to C.Dim
        PriceIntel.Status.NEW_PRODUCT -> "★ Новый товар" to C.Gold
        PriceIntel.Status.FIRST_IN_STORE -> "Впервые в этом магазине" to C.Gold
        PriceIntel.Status.NO_PRICE -> "Нет сопоставимой цены" to C.Dim
        PriceIntel.Status.UNKNOWN_PRODUCT -> null to C.Dim
    }
    if (text != null) Text(text, color = color, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
    // PRICE-002: сравнивается уплаченная цена; скидка и обычная цена — отдельной строкой
    PriceIntel.discountNote(c.now, c.delta) { money(it, currency) }?.let {
        Text("% $it", color = C.Dim, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}
