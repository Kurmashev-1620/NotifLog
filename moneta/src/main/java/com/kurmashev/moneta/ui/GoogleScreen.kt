package com.kurmashev.moneta.ui

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kurmashev.moneta.MonetaApp
import com.kurmashev.moneta.data.Backup
import com.kurmashev.moneta.google.GoogleAuth
import com.kurmashev.moneta.google.GoogleSync
import com.kurmashev.moneta.google.SyncWorker
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Ещё → Google: вход, таблица, синхронизация, резервные копии */
@Composable
fun GoogleScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = MonetaApp.instance.prefs
    val scope = rememberCoroutineScope()

    var on by remember { mutableStateOf(prefs.googleOn) }
    var email by remember { mutableStateOf(prefs.googleEmail) }
    var busy by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var lastSync by remember { mutableLongStateOf(prefs.lastSync) }
    var backups by remember { mutableStateOf<List<GoogleSync.BackupFile>?>(null) }
    var restoreAsk by remember { mutableStateOf<GoogleSync.BackupFile?>(null) }
    var fullAsk by remember { mutableStateOf<GoogleSync.BackupFile?>(null) }
    var tableAsk by remember { mutableStateOf(false) }
    // список копий на Диске — отдельным окном: раньше он появлялся далеко внизу экрана и казалось, что кнопка не работает
    var driveList by remember { mutableStateOf(false) }
    var restoreChoice by remember { mutableStateOf(false) }
    var checkResult by remember { mutableStateOf<String?>(null) }
    var held by remember { mutableStateOf(prefs.backupHeld) }
    // синхронизация остановлена до решения владельца (SheetGuard): что не так и какие варианты есть
    var block by remember { mutableStateOf(prefs.sheetBlock) }
    LaunchedEffect(busy) { if (busy == null) { held = prefs.backupHeld; block = prefs.sheetBlock } }
    // новая установка: пока владелец не решил про копию, синхронизация не пишет на Диск
    var offer by remember { mutableStateOf(prefs.restoreOffer) }
    // светлое оформление основной таблицы (тестовая таблица из экрана убрана 14.12.2026 — путала)
    var light by remember { mutableStateOf(prefs.sheetsLight) }
    var lightAsk by remember { mutableStateOf(false) }

    fun sync(token: String?, backupNow: Boolean = false) {
        busy = if (backupNow) "Синхронизация и резервная копия…" else "Синхронизация с Google Таблицей…"
        message = null
        scope.launch {
            val r = GoogleSync.run(ctx, token, forceBackup = backupNow)
            if (backupNow && r.ok) backups = try { GoogleAuth.silentToken(ctx)?.let { GoogleSync.listBackups(it) } } catch (_: Exception) { backups }
            busy = null
            message = r.message
            email = prefs.googleEmail
            lastSync = prefs.lastSync
            offer = prefs.restoreOffer
            if (offer && r.message == GoogleSync.RESTORE_OFFER_MESSAGE) {
                backups = try { GoogleAuth.silentToken(ctx)?.let { GoogleSync.listBackups(it) } } catch (_: Exception) { backups }
            }
            if (r.ok) SyncWorker.periodic(ctx)
        }
    }

    val consent = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { res ->
        val token = if (res.resultCode == Activity.RESULT_OK) GoogleAuth.tokenFromIntent(ctx, res.data) else null
        if (token == null) {
            busy = null
            message = "Вход отменён"
        } else {
            prefs.googleOn = true; on = true
            sync(token)
        }
    }

    fun signIn() {
        busy = "Вход в Google…"
        message = null
        scope.launch {
            try {
                val r = GoogleAuth.authorize(ctx)
                if (r.hasResolution()) {
                    consent.launch(IntentSenderRequest.Builder(r.pendingIntent!!.intentSender).build())
                } else {
                    prefs.googleOn = true; on = true
                    sync(r.accessToken)
                }
            } catch (e: Exception) {
                busy = null
                message = "Не удалось войти: ${e.message}\n\nПроверьте настройку в Google Cloud: Android-ключ " +
                    "с пакетом com.kurmashev.moneta и SHA-1, ваша почта в Test users."
            }
        }
    }

    fun loadBackups() {
        if (busy != null) return
        scope.launch {
            busy = "Ищу копии на Диске…"
            try {
                val t = GoogleAuth.silentToken(ctx) ?: run { message = "Нужно войти в Google заново"; return@launch }
                backups = try { GoogleSync.listBackups(t) } catch (e: Exception) {
                    message = "Не удалось получить список копий: ${e.message?.take(120)}"; null
                }
                if (backups != null) driveList = true
            } finally { busy = null }
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                .background(C.Header).statusBarsPadding().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onBack) { Icon(Icons.Filled.ArrowBack, "Назад", tint = C.Text) }
            Text("Google Таблица и копии", color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        }

        LazyColumn(contentPadding = listPadding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (!on) {
                item {
                    Info(Icons.Filled.Security, "Ваши данные — только в вашем аккаунте",
                        "Приложение получает доступ ТОЛЬКО к файлам, которые создаст само, и к своей скрытой папке. " +
                            "Остальные файлы на вашем Диске ему недоступны. У автора приложения доступа к вашим данным нет.")
                }
                item {
                    Info(Icons.Filled.Layers, "Три места хранения",
                        "1. Телефон — работает без интернета.\n" +
                            "2. Google Таблица «ZENI — мои финансы»: дашборд, обзор по месяцам и годам, графики и подробные листы. Смотреть и править можно с компьютера.\n" +
                            "3. Скрытая резервная копия на Google Диске — каждый день, 30 последних.\n\n" +
                            "Переустановили приложение — после входа ZENI предложит полностью восстановить копию с Диска: " +
                            "счета и их порядок, категории, магазины и правила, чеки, оформление и настройки. Удалили таблицу — она создастся заново.")
                }
                item {
                    Button(
                        onClick = { signIn() }, enabled = busy == null,
                        modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(14.dp)
                    ) { Icon(Icons.Filled.Login, null); Spacer(Modifier.width(8.dp)); Text("Войти через Google", fontSize = 16.sp) }
                }
            } else {
                if (offer) item {
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Card).padding(14.dp)) {
                        Text("Восстановить копию с Диска?", color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(4.dp))
                        Text("Это новая установка ZENI. Восстановить можно полностью — из копии на Диске или из резерва в Google " +
                            "Таблице: счета и их порядок, категории, товары и магазины, правила, чеки, оформление и настройки. " +
                            "Пока вы не решите, ZENI не меняет ни таблицу, ни копии на Диске.", color = C.Dim, fontSize = 13.sp)
                        Spacer(Modifier.height(8.dp))
                        Row {
                            TextButton({ loadBackups() }, enabled = busy == null) { Text("Копии на Диске", color = C.Gold) }
                            TextButton({ tableAsk = true }, enabled = busy == null) { Text("Из таблицы", color = C.Gold) }
                        }
                        Row {
                            Spacer(Modifier.weight(1f))
                            TextButton({
                                prefs.restoreOffer = false; offer = false
                                scope.launch { val t = GoogleAuth.silentToken(ctx); if (t == null) signIn() else sync(t) }
                            }, enabled = busy == null) { Text("Начать без копии", color = C.Dim) }
                        }
                    }
                }
                if (block.isNotEmpty()) item {
                    val o = remember(block) { try { org.json.JSONObject(block) } catch (_: Exception) { org.json.JSONObject() } }
                    fun decide(d: String) {
                        prefs.sheetDecisions = prefs.sheetDecisions + d
                        scope.launch { val t = GoogleAuth.silentToken(ctx); if (t == null) signIn() else sync(t) }
                    }
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Card).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Синхронизация ждёт вас", color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text(o.optString("text"), color = C.Expense, fontSize = 13.sp)
                        if (o.optString("table").isNotEmpty()) TextButton({ decide(o.optString("table")) }, enabled = busy == null) {
                            Text("Взять из таблицы", color = C.Gold) }
                        if (o.optString("phone").isNotEmpty()) TextButton({ decide(o.optString("phone")) }, enabled = busy == null) {
                            Text("Как на телефоне", color = C.Gold) }
                        Text("Если исправили таблицу — нажмите «Синхронизировать».", color = C.Dim, fontSize = 12.sp)
                    }
                }
                item {
                    Info(Icons.Filled.AccountCircle, email.ifEmpty { "Google-аккаунт подключён" },
                        if (lastSync > 0) "Последняя синхронизация: " +
                            SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(lastSync))
                        else "Ещё не синхронизировано")
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                scope.launch {
                                    val t = GoogleAuth.silentToken(ctx)
                                    if (t == null) signIn() else sync(t)
                                }
                            },
                            enabled = busy == null, modifier = Modifier.weight(1f).height(52.dp), shape = RoundedCornerShape(14.dp)
                        ) { Icon(Icons.Filled.Sync, null); Spacer(Modifier.width(6.dp)); Text("Синхронизировать") }
                        OutlinedButton(
                            onClick = {
                                val url = prefs.sheetUrl
                                if (url.isNotEmpty()) ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                else message = "Таблица появится после первой синхронизации"
                            },
                            modifier = Modifier.weight(1f).height(52.dp), shape = RoundedCornerShape(14.dp)
                        ) { Icon(Icons.Filled.TableChart, null, tint = C.Mint); Spacer(Modifier.width(6.dp)); Text("Открыть", color = C.Text) }
                    }
                }
                item {
                    Text("Всё синхронизируется само: записи из приложения появляются в таблице через несколько секунд, " +
                        "правки в таблице на компьютере приходят в приложение. Кнопка нужна, только если хочется сразу.",
                        color = C.Dim, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 4.dp))
                }
                // ---- Резервные копии: сделать и восстановить ----
                item {
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Card).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Backup, null, tint = C.Mint); Spacer(Modifier.width(10.dp))
                            Text("Резервные копии", color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Text("Делаются сами — на Google Диск и в скрытый лист таблицы. Нужны, если удалить приложение или сменить " +
                            "телефон: вернутся счета и их порядок, категории, чеки, товары и магазины, оформление и настройки.",
                            color = C.Dim, fontSize = 13.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton({
                                scope.launch { val t = GoogleAuth.silentToken(ctx); if (t == null) signIn() else sync(t, backupNow = true) }
                            }, Modifier.weight(1f), enabled = busy == null, shape = RoundedCornerShape(14.dp)) {
                                Text("Сделать сейчас", color = C.Text)
                            }
                            OutlinedButton({ restoreChoice = true }, Modifier.weight(1f), enabled = busy == null, shape = RoundedCornerShape(14.dp)) {
                                Text("Восстановить", color = C.Text)
                            }
                        }
                        TextButton({
                            busy = "Проверяю копии…"
                            scope.launch {
                                checkResult = try { GoogleSync.verifyCopies(ctx) } catch (e: Exception) { "Не удалось проверить: ${e.message?.take(120)}" }
                                busy = null
                            }
                        }, Modifier.fillMaxWidth(), enabled = busy == null) { Text("Проверить копию", color = C.Gold) }
                        Text("Перед большим обновлением: «Сделать сейчас», затем «Проверить копию».", color = C.Dim, fontSize = 12.sp)
                        if (held.isNotEmpty()) {
                            Text(held, color = C.Expense, fontSize = 13.sp)
                            TextButton({
                                prefs.allowShrinkOnce = true
                                scope.launch { val t = GoogleAuth.silentToken(ctx); if (t == null) signIn() else sync(t, backupNow = true) }
                            }, enabled = busy == null) { Text("Всё верно — обновить копию", color = C.Text) }
                        }
                    }
                }
                // ---- Вид таблицы ----
                item {
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Card).padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Светлая таблица", color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                            Text("Меняет только вид Google Таблицы. Данные и приложение не меняются.", color = C.Dim, fontSize = 13.sp)
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(light, { v -> if (v) lightAsk = true else { light = false; prefs.sheetsLight = false; prefs.sheetLayout = ""
                            scope.launch { GoogleAuth.silentToken(ctx)?.let { sync(it) } } } },
                            colors = SwitchDefaults.colors(checkedThumbColor = C.OnAccent, checkedTrackColor = C.Gold), enabled = busy == null && on)
                    }
                }
                item {
                    var askOff by remember { mutableStateOf(false) }
                    TextButton({ askOff = true }) { Text("Отключить Google", color = C.Expense) }
                    if (askOff) ConfirmDialog("Отключить Google?", "Новые записи перестанут сохраняться в таблицу и копии. " +
                        "Таблица и копии на Диске останутся, подключить можно снова.", "Отключить", onDismiss = { askOff = false }) {
                        prefs.googleOn = false; on = false
                        SyncWorker.cancelAll(ctx)
                        message = "Синхронизация выключена. Таблица и копии остались на вашем Диске."
                    }
                }
            }
            busy?.let { b ->
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(color = C.Gold, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(12.dp)); Text(b, color = C.Text)
                    }
                }
            }
            message?.let { m -> item { Text(m, color = C.Text, fontSize = 14.sp) } }
        }
    }

    if (lightAsk) AlertDialog(onDismissRequest = { lightAsk = false }, containerColor = C.Sheet,
        title = { Text("Сделать таблицу светлой?", color = C.Text) },
        text = { Text("Сначала на Диске сохранится копия таблицы. Затем таблица станет светлой, в начале появятся «Дашборд» " +
            "с графиками и «Финансовый обзор». Ваши записи не меняются. Вернуть тёмную — тем же переключателем.",
            color = C.Dim, fontSize = 13.sp) },
        confirmButton = { TextButton({
            lightAsk = false; light = true; prefs.sheetsLight = true
            prefs.sheetLayoutPro = prefs.sheetLayoutPro.split(';').filter { it.isNotEmpty() && !it.endsWith(":" + prefs.sheetId) }.joinToString(";")
            scope.launch { val t = GoogleAuth.silentToken(ctx); if (t == null) signIn() else sync(t) }
        }) { Text("Применить", color = C.Gold) } },
        dismissButton = { TextButton({ lightAsk = false }) { Text("Отмена", color = C.Dim) } })
    restoreAsk?.let { b ->
        AlertDialog(
            onDismissRequest = { restoreAsk = null }, containerColor = C.Sheet,
            title = { Text("Копия от ${GoogleSync.backupLabel(b.name)}", color = C.Text) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PreviewBlock(b.name) { t -> GoogleSync.previewDrive(t, b) }
                Text("Полностью — данные телефона заменятся данными копии: счета и их порядок, категории, магазины и правила, " +
                    "база знаний, оформление и настройки. Перед этим текущее состояние сохранится на Диске отдельной копией. " +
                    "Операции, записанные в таблицу после этой копии, вернутся при синхронизации.\n\n" +
                    "Добавить недостающее — ничего не удаляется: добавятся записи, которых нет на телефоне. " +
                    "После переустановки так могут появиться двойные категории.", color = C.Dim, fontSize = 13.sp)
                }
            },
            confirmButton = {
                TextButton({ fullAsk = b; restoreAsk = null }, enabled = busy == null) { Text("Полностью", color = C.Gold) }
            },
            dismissButton = {
                Row {
                    TextButton({
                        restoreAsk = null
                        busy = "Восстановление…"
                        scope.launch {
                            try {
                                val t = GoogleAuth.silentToken(ctx) ?: throw Exception("нужно войти заново")
                                // 1.7: набор копий дня — финансы, знания, манифест (проверка сумм и связей)
                                message = GoogleSync.restoreSet(t, b)
                            } catch (e: Exception) {
                                message = "Не удалось: ${e.message}"
                            }
                            offer = prefs.restoreOffer
                            busy = null
                        }
                    }, enabled = busy == null) { Text("Добавить недостающее", color = C.Text) }
                    TextButton({ restoreAsk = null }) { Text("Отмена", color = C.Dim) }
                }
            }
        )
    }
    checkResult?.let { r ->
        AlertDialog(onDismissRequest = { checkResult = null }, containerColor = C.Sheet,
            title = { Text("Проверка копий", color = C.Text) },
            text = { Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) { Text(r, color = C.Text, fontSize = 13.sp) } },
            confirmButton = { TextButton({ checkResult = null }) { Text("Понятно", color = C.Gold) } })
    }
    if (restoreChoice) AlertDialog(onDismissRequest = { restoreChoice = false }, containerColor = C.Sheet,
        title = { Text("Откуда восстановить?", color = C.Text) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Перед восстановлением текущие данные телефона сохранятся на Диске отдельной копией.", color = C.Dim, fontSize = 13.sp)
                OutlinedButton({ restoreChoice = false; loadBackups() }, Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Column(Modifier.fillMaxWidth()) {
                        Text("С Google Диска", color = C.Text)
                        Text("выбрать дату копии", color = C.Dim, fontSize = 12.sp)
                    }
                }
                OutlinedButton({ restoreChoice = false; tableAsk = true }, Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Column(Modifier.fillMaxWidth()) {
                        Text("Из Google Таблицы", color = C.Text)
                        Text("последняя копия из скрытого листа", color = C.Dim, fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = { TextButton({ restoreChoice = false }) { Text("Отмена", color = C.Dim) } })
    if (driveList) AlertDialog(onDismissRequest = { driveList = false }, containerColor = C.Sheet,
        title = { Text("Копии на Диске", color = C.Text) },
        text = {
            val list = backups.orEmpty()
            if (list.isEmpty()) Text("Копий на Диске нет. Можно восстановить из резерва в Google Таблице.", color = C.Dim, fontSize = 13.sp)
            else LazyColumn(Modifier.heightIn(max = 420.dp)) {
                items(list) { b ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(GoogleSync.backupLabel(b.name), color = C.Text, fontSize = 14.sp)
                            if (b.name.startsWith(GoogleSync.V9_FINAL_PREFIX))
                                Text("последняя копия версии с базой v9", color = C.Dim, fontSize = 12.sp)
                            if (b.name.startsWith(GoogleSync.SAFETY_PREFIX))
                                Text("состояние телефона перед полным восстановлением", color = C.Dim, fontSize = 12.sp)
                        }
                        TextButton({ driveList = false; restoreAsk = b }) { Text("Выбрать", color = C.Gold) }
                    }
                }
            }
        },
        confirmButton = { TextButton({ driveList = false }) { Text("Закрыть", color = C.Dim) } })

    if (tableAsk) AlertDialog(
        onDismissRequest = { tableAsk = false }, containerColor = C.Sheet,
        title = { Text("Восстановить из резерва в Google Таблице?", color = C.Text) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PreviewBlock("table") { t -> GoogleSync.previewTable(t) }
                Text("Данные телефона заменятся этой копией; текущее состояние перед этим сохранится на Диске отдельной копией. " +
                    "Если сохранить не получится, телефон не изменится.", color = C.Dim, fontSize = 13.sp)
            }
        },
        confirmButton = {
            TextButton({
                tableAsk = false
                busy = "Восстановление из таблицы… не закрывайте ZENI"
                message = null
                scope.launch {
                    try {
                        val t = GoogleAuth.silentToken(ctx) ?: throw Exception("нужно войти заново")
                        message = GoogleSync.restoreFromTable(ctx, t)
                        SyncWorker.soon(ctx, 3)
                    } catch (e: Exception) {
                        message = "Не удалось: ${e.message}"
                    }
                    offer = prefs.restoreOffer
                    busy = null
                }
            }) { Text("Восстановить", color = C.Gold) }
        },
        dismissButton = { TextButton({ tableAsk = false }) { Text("Отмена", color = C.Dim) } }
    )
    fullAsk?.let { b ->
        AlertDialog(
            onDismissRequest = { fullAsk = null }, containerColor = C.Sheet,
            title = { Text("Заменить данные телефона копией от ${GoogleSync.backupLabel(b.name)}?", color = C.Text) },
            text = {
                Text("Сейчас на телефоне: то, что есть после установки. Оно сохранится на Диске отдельной копией, и к нему можно " +
                    "вернуться из этого же списка. Если сохранить не получится, телефон не изменится.", color = C.Dim, fontSize = 13.sp)
            },
            confirmButton = {
                TextButton({
                    fullAsk = null
                    busy = "Полное восстановление… не закрывайте ZENI"
                    message = null
                    scope.launch {
                        try {
                            val t = GoogleAuth.silentToken(ctx) ?: throw Exception("нужно войти заново")
                            message = GoogleSync.restoreFull(ctx, t, b)
                            backups = try { GoogleSync.listBackups(t) } catch (_: Exception) { backups }
                            SyncWorker.soon(ctx, 3)
                        } catch (e: Exception) {
                            message = "Не удалось: ${e.message}"
                        }
                        offer = prefs.restoreOffer
                        busy = null
                    }
                }) { Text("Восстановить полностью", color = C.Gold) }
            },
            dismissButton = { TextButton({ fullAsk = null }) { Text("Отмена", color = C.Dim) } }
        )
    }
}

@Composable
private fun Info(icon: ImageVector, title: String, text: String) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Card).padding(14.dp)) {
        Icon(icon, null, tint = C.Mint, modifier = Modifier.padding(top = 2.dp))
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(text, color = C.Dim, fontSize = 14.sp)
        }
    }
}


/** Предпросмотр копии до восстановления: что именно вернётся (CLOUD-006) */
@Composable
private fun PreviewBlock(key: String, load: suspend (String) -> Pair<com.kurmashev.moneta.google.BackupSafety.Preview?, String?>) {
    val ctx = LocalContext.current
    var state by remember(key) { mutableStateOf<Pair<com.kurmashev.moneta.google.BackupSafety.Preview?, String?>?>(null) }
    LaunchedEffect(key) {
        state = try {
            val t = GoogleAuth.silentToken(ctx) ?: throw Exception("нужно войти заново")
            load(t)
        } catch (e: Exception) { null to (e.message ?: "ошибка") }
    }
    val st = state
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(C.Bg).padding(10.dp)) {
        when {
            st == null -> Text("Проверяю копию…", color = C.Dim, fontSize = 13.sp)
            st.first == null -> Text("Копия не прошла проверку: ${st.second}", color = C.Expense, fontSize = 13.sp)
            else -> {
                val p = st.first!!
                Text("Что вернётся — ${p.label}", color = C.Gold, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                p.lines().forEach { Text("• $it", color = C.Text, fontSize = 13.sp) }
                p.problems.take(3).forEach { Text("• $it", color = C.Dim, fontSize = 12.sp) }
            }
        }
    }
}
