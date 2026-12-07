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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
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
import com.kurmashev.moneta.push.PushProcessor
import com.kurmashev.moneta.receipt.*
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
    ReceiptStatus.WAITING_NETWORK -> "ждёт интернет" to C.Dim
    ReceiptStatus.RETRY -> "повтор позже" to C.Dim
    ReceiptStatus.READY -> "на проверку" to C.Gold
    ReceiptStatus.FAILED -> "ошибка" to C.Expense
    ReceiptStatus.REJECTED -> "отклонён" to C.Dim
    else -> "сохранён" to C.Income
}

private enum class RFilter(val title: String) { ALL("Все"), WORK("Обработка"), REVIEW("Проверка"), ERR("Ошибки"), ARCHIVE("Архив") }

/** Вкладка «Чек»: съёмка → очередь → проверка. Распознавание идёт в фоне — экран можно закрыть. */
@Composable
fun ScanScreen(onOpen: (String) -> Unit) {
    val ctx = LocalContext.current
    val prefs = MonetaApp.instance.prefs
    val dao = MonetaApp.dao
    var key by remember { mutableStateOf(prefs.geminiKey) }
    var settings by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(0) }
    var filter by remember { mutableStateOf(RFilter.ALL) }
    val receipts by remember { dao.receipts() }.collectAsState(emptyList())

    fun add(uri: Uri) {
        saving++
        // сохранение — в общей области приложения: если экран закроют в эту секунду, фото всё равно запишется
        ReceiptQueue.scope.launch {
            val res = try { ReceiptQueue.add(ctx.applicationContext, uri) } catch (e: Exception) { e }
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                saving--
                when (res) {
                    is ReceiptQueue.Added.Ok -> Toast.makeText(ctx, "Чек сохранён — распознаётся в фоне. Можно снимать следующий.", Toast.LENGTH_LONG).show()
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
    val review = receipts.filter { it.status == ReceiptStatus.READY }
    val errors = receipts.filter { it.status == ReceiptStatus.FAILED }
    val archive = receipts.filter { it.status == ReceiptStatus.CONFIRMED || it.status == ReceiptStatus.REJECTED }
    val shown = when (filter) {
        RFilter.ALL -> review + errors + working + archive        // сначала то, что требует внимания
        RFilter.WORK -> working
        RFilter.REVIEW -> review
        RFilter.ERR -> errors
        RFilter.ARCHIVE -> archive
    }

    Column(Modifier.fillMaxSize()) {
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                .background(C.Header).statusBarsPadding().padding(vertical = 14.dp)
        ) {
            Text("Сканер чеков", color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.align(Alignment.Center))
            IconButton({ settings = true }, Modifier.align(Alignment.CenterEnd)) { Icon(Icons.Filled.Settings, "Настройки нейросети", tint = C.Text) }
        }
        LazyColumn(contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                if (shown.isEmpty()) item { Text("Пусто", color = C.Dim, fontSize = 14.sp) }
                items(shown, key = { it.id }) { r -> ReceiptRow(r) { onOpen(r.id) } }
            } else if (key.isNotEmpty()) item {
                Text("Отсканируйте чек — он сохранится сразу, а распознается в фоне. Можно закрыть приложение: " +
                    "когда чек будет готов, придёт уведомление, и вы проверите его перед сохранением.", color = C.Dim, fontSize = 13.sp)
            }
        }
    }

    if (settings) KeyDialog(onClose = { settings = false; key = prefs.geminiKey })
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
                Text("Модель менять не обязательно — если она устареет, приложение само попробует запасные.", color = C.Dim, fontSize = 12.sp)
            }
        },
        confirmButton = { TextButton({ prefs.geminiKey = k.trim(); prefs.geminiModel = m.trim(); onClose() }) { Text("Сохранить", color = C.Gold) } },
        dismissButton = { TextButton(onClose) { Text("Отмена", color = C.Dim) } }
    )
}

@Composable
private fun ReceiptRow(r: ReceiptEntity, onClick: () -> Unit) {
    val (st, col) = receiptStatusText(r.status)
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

// ======================= Проверка чека =======================

/** Экран одного чека: открывается из списка и из уведомления «Чек распознан» */
@Composable
fun ReceiptScreen(id: String, onEdit: (String) -> Unit = {}, onBack: () -> Unit) {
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
                if (rec.error.isNotBlank()) Text(rec.error, color = C.Dim, fontSize = 13.sp)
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
            rec.status == ReceiptStatus.CONFIRMED -> SavedReceipt(rec, onEdit) { confirmDelete = true }
            else -> ReviewReceipt(rec, onBack)    // READY, REJECTED (можно вернуть) или ручное заполнение
        }
    }
    if (confirmDelete && rec != null) AlertDialog(
        onDismissRequest = { confirmDelete = false }, containerColor = C.Card,
        title = { Text("Удалить чек?", color = C.Text) },
        text = {
            Text(if (rec.status == ReceiptStatus.CONFIRMED)
                "Чек и записанные по нему операции будут удалены. Если покупка пришла из уведомления банка, " +
                    "сама трата останется одной операцией на всю сумму."
            else "Фото и распознанные данные будут удалены. На баланс это не влияет.", color = C.Text)
        },
        confirmButton = {
            TextButton({ confirmDelete = false; ReceiptQueue.scope.launch { ReceiptSaver.delete(rec.id) }; onBack() }) { Text("Удалить", color = C.Expense) }
        },
        dismissButton = { TextButton({ confirmDelete = false }) { Text("Отмена", color = C.Dim) } }
    )
}

@Composable
private fun Photo(r: ReceiptEntity) {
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
    val bmp = remember(r.imagePath, ver) {
        try { BitmapFactory.decodeFile(r.imagePath)?.asImageBitmap() } catch (_: Exception) { null }
    }
    if (bmp != null) Image(bmp, "Фото чека", Modifier.fillMaxWidth().heightIn(max = 520.dp).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Fit)
}

/** Сохранённый чек: что записано и куда */
@Composable
private fun SavedReceipt(r: ReceiptEntity, onEdit: (String) -> Unit, onDelete: () -> Unit) {
    val ops by Store.ops.collectAsState()
    val cats by Store.categories.collectAsState()
    val accounts by Store.accounts.collectAsState()
    val mine = ops.filter { it.receiptId == r.id }
    var photo by remember { mutableStateOf(false) }
    var pickCat by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current
    LazyColumn(contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 32.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Card).padding(14.dp)) {
                Text(money(r.total, r.currency), color = C.Text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text("${dayTitle(r.date)} · ${accounts.firstOrNull { it.id == r.accountId }?.name ?: ""}", color = C.Dim, fontSize = 13.sp)
                val pushed = mine.any { it.source == Source.PUSH }
                Text(if (pushed) "Оплата подтверждена уведомлением банка — списана один раз" else "Записано из чека", color = C.Dim, fontSize = 12.sp)
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Записи (${mine.size}) — сумма ${money(mine.sumOf { it.amount }, mine.firstOrNull()?.currency ?: r.currency)}",
                    color = C.Dim, fontSize = 13.sp, style = Tnum, modifier = Modifier.weight(1f))
                // категория сразу для всех записей чека (суммы не меняются)
                if (mine.size > 1) Text("Категория для всех", color = C.Gold, fontSize = 13.sp,
                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable { pickCat = true }.padding(horizontal = 8.dp, vertical = 6.dp))
            }
            Text("Нажмите на запись, чтобы изменить категорию, сумму, дату или комментарий", color = ZC.Inactive, fontSize = 12.sp)
        }
        items(mine, key = { it.id }) { o ->
            val c = cats.firstOrNull { it.id == o.categoryId }
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(C.Card).clickable { onEdit(o.id) }.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically) {
                CatIcon(c?.icon ?: "other", c?.color ?: 0xFF9AA5A0, 30)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(o.comment.ifBlank { c?.name ?: "" }, color = C.Text, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(c?.let { fullName(it, cats) } ?: "", color = C.Dim, fontSize = 12.sp)
                }
                Text(money(o.amount, o.currency), color = C.Text, style = Tnum)
                Icon(Icons.Filled.ChevronRight, "Изменить", tint = ZC.Inactive, modifier = Modifier.padding(start = 4.dp).size(18.dp))
            }
        }
        item { TextButton({ photo = !photo }) { Text(if (photo) "Скрыть фото" else "Показать фото", color = C.Mint) } }
        if (photo) item { Photo(r) }
        // удаление — отдельно внизу, с подтверждением (то же, что корзина вверху)
        item {
            Spacer(Modifier.height(8.dp))
            ZeniSecondaryButton("Удалить чек и все записи (${mine.size})", Modifier.fillMaxWidth(), danger = true, onClick = onDelete)
        }
    }
    if (pickCat) ZeniSheet({ pickCat = false }) {
        Text("Категория для всех записей чека", color = C.Text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 8.dp))
        val list = cats.filter { it.type == OpType.EXPENSE && !it.deleted }.sortedBy { fullName(it, cats) }
        LazyColumn(Modifier.heightIn(max = 480.dp)) {
            items(list, key = { it.id }) { c ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                    pickCat = false
                    scope.launch {
                        val now = System.currentTimeMillis()
                        mine.forEach { MonetaApp.dao.upsertOperation(it.copy(categoryId = c.id, updatedAt = now)) }
                        android.widget.Toast.makeText(ctx, "Категория изменена: ${mine.size}", android.widget.Toast.LENGTH_SHORT).show()
                    }
                }.padding(vertical = 10.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    CatIcon(c.icon, c.color, 30)
                    Spacer(Modifier.width(10.dp))
                    Text(fullName(c, cats), color = C.Text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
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

    var store by remember(r.id) { mutableStateOf(r.store) }
    var currency by remember(r.id) { mutableStateOf(r.currency.ifEmpty { base }) }
    var totalText by remember(r.id) { mutableStateOf(if (r.total > 0) money(r.total).replace(" ", "") else "") }
    var date by remember(r.id) { mutableLongStateOf(r.date) }
    val items = remember(r.id, cats.size) {
        val parsed = ReceiptAi.itemsFromJson(r.itemsJson).map { i ->
            // категории, предложенные нейросетью, приводим к реальным категориям пользователя
            val c = expenseCats.firstOrNull { it.name.equals(i.category, true) } ?: PushProcessor.pickCategory(cats, OpType.EXPENSE, null)
            i.copy(category = c?.name ?: i.category)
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
    var merchantSub by remember { mutableStateOf(prefs.merchantSub) }
    var accMenu by remember { mutableStateOf(false) }
    var editIndex by remember { mutableStateOf<Int?>(null) }
    var showPhoto by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var acceptMismatch by remember { mutableStateOf(false) }

    val total = evalExpr(totalText) ?: 0.0
    val itemsSum = ReceiptPlan.round2(items.sumOf { it.sum })
    val diff = ReceiptPlan.round2(total - itemsSum)
    val lines = ReceiptPlan.build(items, total, mode, store)

    // Трата из уведомления банка на ту же сумму (±2 дня) — чек дополнит её, а не создаст дубль.
    // Выбирается сама, только если она одна; несколько похожих — выбирает пользователь.
    val allOps by Store.ops.collectAsState()
    val curNow = currency.trim().uppercase()
    val candidates = remember(allOps, total, curNow, date) {
        allOps.filter {
            it.type == OpType.EXPENSE && it.receiptId == null && it.currency == curNow && it.source == Source.PUSH &&
                kotlin.math.abs(it.amount - total) < 0.011 && kotlin.math.abs(it.date - date) <= 2 * 86_400_000L
        }.sortedBy { kotlin.math.abs(it.date - date) }
    }
    var linkId by remember(candidates.map { it.id }) { mutableStateOf(candidates.singleOrNull()?.id) }
    val linkTo = candidates.firstOrNull { it.id == linkId }

    fun save() {
        val acc = account ?: run { Toast.makeText(ctx, "Выберите счёт", Toast.LENGTH_SHORT).show(); return }
        if (total <= 0) { Toast.makeText(ctx, "Проверьте итог", Toast.LENGTH_SHORT).show(); return }
        if (kotlin.math.abs(diff) >= 0.01 && !acceptMismatch) {
            Toast.makeText(ctx, "Сумма позиций не сходится с итогом — исправьте или подтвердите разницу", Toast.LENGTH_LONG).show(); return
        }
        saving = true
        prefs.receiptMode = mode.name; prefs.merchantSub = merchantSub
        val draft = ReceiptSaver.Draft(r.id, store, date, currency, total, items.toList(), mode, merchantSub, acc, linkTo?.id)
        ReceiptQueue.scope.launch {
            val out = ReceiptSaver.confirm(draft)
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                saving = false
                when (out) {
                    is ReceiptSaver.Outcome.Saved -> {
                        Toast.makeText(ctx, if (out.linked) "Чек привязан к трате из уведомления — без второго списания"
                            else "Чек сохранён: ${out.ops} ${if (out.ops == 1) "запись" else "записи"}, одно списание", Toast.LENGTH_SHORT).show()
                        onDone()
                    }
                    ReceiptSaver.Outcome.AlreadySaved -> { Toast.makeText(ctx, "Этот чек уже сохранён", Toast.LENGTH_SHORT).show(); onDone() }
                    is ReceiptSaver.Outcome.Error -> Toast.makeText(ctx, out.message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (r.status == ReceiptStatus.REJECTED) item {
                Text("Чек отклонён и в балансе не участвует. Можно проверить и сохранить заново.", color = C.Gold, fontSize = 13.sp)
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Проверьте и сохраните", color = C.Dim, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    TextButton({ showPhoto = !showPhoto }) { Text(if (showPhoto) "Скрыть фото" else "Сверить с фото", color = C.Mint) }
                }
            }
            if (showPhoto) item { Photo(r) }
            item {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Card).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BasicField(store, { store = it }, "Магазин", Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        BasicField(totalText, { totalText = it }, "Итог чека", Modifier.weight(1f))
                        BasicField(currency, { currency = it.uppercase().take(4) }, "Валюта", Modifier.width(90.dp))
                    }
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
            // ---- Сверка сумм ----
            item {
                val ok = kotlin.math.abs(diff) < 0.01
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if (ok) C.Card else C.Expense.copy(alpha = 0.12f)).padding(12.dp)) {
                    Text("Позиции ${money(itemsSum, curNow)} · итог ${money(total, curNow)}" + if (!ok) " · разница ${money(diff, curNow)}" else " ✓",
                        color = if (ok) C.Dim else C.Text, fontSize = 13.sp)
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
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                        Switch(merchantSub, { merchantSub = it }, colors = SwitchDefaults.colors(checkedThumbColor = C.OnAccent, checkedTrackColor = C.Gold))
                        Spacer(Modifier.width(8.dp))
                        Text(if (store.isBlank()) "Магазин подкатегорией (укажите магазин)" else "«${Merchants.display(store)}» — подкатегорией", color = C.Text, fontSize = 13.sp)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("Запишется так (${lines.size} ${if (lines.size == 1) "запись" else "записи"}, одно списание ${money(total, curNow)}):", color = C.Dim, fontSize = 12.sp)
                    lines.forEach { l ->
                        val c = expenseCats.firstOrNull { it.name == l.category }
                        Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            CatIcon(c?.icon ?: "other", c?.color ?: 0xFF9AA5A0, 28)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(l.category + if (merchantSub && store.isNotBlank()) " › ${Merchants.display(store)}" else "", color = C.Text, fontSize = 13.sp)
                                if (l.comment.isNotBlank()) Text(l.comment, color = C.Dim, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text(money(l.amount, curNow), color = C.Text, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                    }
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Позиции (${items.size}) — нажмите, чтобы изменить", color = C.Dim, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    TextButton({
                        items.add(ReceiptItem("", 1.0, 0.0, 0.0, items.lastOrNull()?.category ?: expenseCats.firstOrNull()?.name ?: "Другое"))
                        editIndex = items.size - 1
                    }) { Text("+ позиция", color = C.Gold) }
                }
            }
            itemsIndexed(items) { i, it ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(C.Card).clickable { editIndex = i }.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(it.name.ifBlank { "без названия" }, color = C.Text, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(it.category + if (it.qty != 1.0 && it.qty > 0) " · ${ReceiptPlan.itemComment(it).substringAfter("×", "").let { q -> "×$q" }} по ${money(it.price)}" else "",
                            color = C.Mint, fontSize = 12.sp)
                    }
                    Text(money(it.sum), color = C.Text)
                    IconButton({ items.removeAt(i) }) { Icon(Icons.Filled.Close, "Убрать", tint = C.Dim, modifier = Modifier.size(18.dp)) }
                }
            }
        }
        // ---- Та же покупка уже записана из уведомления ----
        if (candidates.isNotEmpty()) Column(Modifier.fillMaxWidth().background(C.Card).padding(horizontal = 12.dp, vertical = 8.dp)) {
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
                Text(if (linkTo != null) "Привязать" else "Сохранить", fontWeight = FontWeight.SemiBold)
            }
        }
    }

    editIndex?.let { i ->
        if (i < items.size) ItemDialog(items[i], expenseCats.map { it.name }, onDelete = { items.removeAt(i); editIndex = null },
            onClose = { editIndex = null }) { items[i] = it; editIndex = null }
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
    AlertDialog(
        onDismissRequest = onClose, containerColor = C.Card,
        title = { Text("Позиция", color = C.Text) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BasicField(name, { name = it }, "Название", Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BasicField(qty, { qty = it; val q = evalExpr(it); val p = evalExpr(price); if (q != null && p != null) sum = money(q * p).replace(" ", "") }, "Кол-во", Modifier.weight(1f))
                    BasicField(price, { price = it; val q = evalExpr(qty); val p = evalExpr(it); if (q != null && p != null) sum = money(q * p).replace(" ", "") }, "Цена", Modifier.weight(1f))
                }
                BasicField(sum, { sum = it }, "Сумма позиции", Modifier.fillMaxWidth())
                Box {
                    OutlinedButton({ menu = true }, Modifier.fillMaxWidth()) { Text("Категория: $cat", color = C.Text) }
                    DropdownMenu(menu, { menu = false }) { categories.forEach { c -> DropdownMenuItem(text = { Text(c) }, onClick = { cat = c; menu = false }) } }
                }
            }
        },
        confirmButton = {
            TextButton({
                val s = evalExpr(sum) ?: return@TextButton
                val q = evalExpr(qty) ?: 1.0
                onSave(ReceiptItem(name.trim().ifEmpty { "Позиция" }, q, evalExpr(price) ?: (if (q > 0) s / q else s), s, cat))
            }) { Text("Готово", color = C.Gold) }
        },
        dismissButton = {
            Row {
                TextButton(onDelete) { Text("Удалить", color = C.Expense) }
                TextButton(onClose) { Text("Отмена", color = C.Dim) }
            }
        }
    )
}
