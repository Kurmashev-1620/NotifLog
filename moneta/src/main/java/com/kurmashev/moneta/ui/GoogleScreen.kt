package com.kurmashev.moneta.ui

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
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
    // новая установка: пока владелец не решил про копию, синхронизация не пишет на Диск
    var offer by remember { mutableStateOf(prefs.restoreOffer) }
    // Professional Light: тестовая таблица и решение для основной
    var testUrl by remember { mutableStateOf(prefs.testSheetUrl) }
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

        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                    Info(Icons.Filled.Info, "Как работает",
                        "Синхронизация идёт сама:\n" +
                            "• изменили что-то в приложении — через 3 секунды это в таблице;\n" +
                            "• изменили таблицу на компьютере — пока приложение открыто, правки придут в течение 20 секунд, " +
                            "когда закрыто — в течение 15 минут.\n" +
                            "Правки в таблице на компьютере (сумма, категория, дата, комментарий), новые строки и удалённые строки " +
                            "попадают в приложение при следующей синхронизации. Новую строку можно добавить внизу листа «Операции» — " +
                            "колонку ID оставьте пустой.")
                }
                // ---- Оформление таблицы: Professional Light (светлое) ----
                item {
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Card).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Оформление таблицы", color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text("Светлое Professional Light: «Дашборд» с графиками и фильтрами, «Финансовый обзор», строгие технические листы. " +
                            "Данные, ID и синхронизация не меняются. Приложение остаётся тёмным.", color = C.Dim, fontSize = 12.sp)
                        OutlinedButton({
                            busy = "Готовлю тестовую таблицу…"; message = null
                            scope.launch {
                                val r = GoogleSync.runTest(ctx)
                                busy = null; message = r.message; testUrl = prefs.testSheetUrl
                                if (r.needSignIn) signIn()
                            }
                        }, Modifier.fillMaxWidth(), enabled = busy == null && on, shape = RoundedCornerShape(14.dp)) {
                            Text(if (testUrl.isEmpty()) "Создать тестовую таблицу" else "Обновить тестовую таблицу", color = C.Text)
                        }
                        if (testUrl.isNotEmpty()) TextButton({ ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(testUrl))) }) {
                            Text("Открыть тестовую таблицу", color = C.Gold)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(light, { v -> if (v) lightAsk = true else { light = false; prefs.sheetsLight = false; prefs.sheetLayout = ""
                                scope.launch { GoogleAuth.silentToken(ctx)?.let { sync(it) } } } },
                                colors = SwitchDefaults.colors(checkedThumbColor = C.OnAccent, checkedTrackColor = C.Gold), enabled = busy == null && on)
                            Spacer(Modifier.width(8.dp))
                            Text(if (light) "Основная таблица — светлое оформление" else "Основная таблица — прежнее тёмное оформление", color = C.Text, fontSize = 13.sp)
                        }
                    }
                }
                item {
                    OutlinedButton({ loadBackups() }, Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                        Icon(Icons.Filled.Restore, null, tint = C.Mint); Spacer(Modifier.width(6.dp))
                        Text("Резервные копии", color = C.Text)
                    }
                }
                item {
                    OutlinedButton({ tableAsk = true }, Modifier.fillMaxWidth(), enabled = busy == null, shape = RoundedCornerShape(14.dp)) {
                        Icon(Icons.Filled.Restore, null, tint = C.Mint); Spacer(Modifier.width(6.dp))
                        Text("Восстановить из резерва в таблице", color = C.Text)
                    }
                }
                item {
                    OutlinedButton({
                        scope.launch { val t = GoogleAuth.silentToken(ctx); if (t == null) signIn() else sync(t, backupNow = true) }
                    }, Modifier.fillMaxWidth(), enabled = busy == null, shape = RoundedCornerShape(14.dp)) {
                        Icon(Icons.Filled.Backup, null, tint = C.Mint); Spacer(Modifier.width(6.dp))
                        Text("Сделать копию сейчас", color = C.Text)
                    }
                }
                backups?.let { list ->
                    if (list.isEmpty()) item { Text("Копий пока нет — появится после синхронизации", color = C.Dim) }
                    items(list) { b ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Card).padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(GoogleSync.backupLabel(b.name), color = C.Text)
                                if (b.name.startsWith(GoogleSync.V9_FINAL_PREFIX))
                                    Text("последняя копия версии с базой v9 — хранится отдельно", color = C.Dim, fontSize = 12.sp)
                                if (b.name.startsWith(GoogleSync.SAFETY_PREFIX))
                                    Text("состояние телефона перед полным восстановлением", color = C.Dim, fontSize = 12.sp)
                            }
                            TextButton({ restoreAsk = b }) { Text("Восстановить", color = C.Gold) }
                        }
                    }
                }
                item {
                    TextButton({
                        prefs.googleOn = false; on = false
                        SyncWorker.cancelAll(ctx)
                        message = "Синхронизация выключена. Таблица и копии остались на вашем Диске."
                    }) { Text("Отключить Google", color = C.Expense) }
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

    if (lightAsk) AlertDialog(onDismissRequest = { lightAsk = false }, containerColor = C.Card,
        title = { Text("Светлое оформление основной таблицы?", color = C.Text) },
        text = { Text("Сначала на Диске будет сделана копия таблицы. Затем: «Дашборд» и «Финансовый обзор» в начале, остальные листы — " +
            "строгие таблицы, «Обзор» станет «Финансовым обзором», в «Операциях» появится столбец «Категория (верхний уровень)». " +
            "Данные, ID, столбцы и синхронизация не меняются. Лист «Анализ» сохранится в конце. Вернуть тёмное — выключателем.",
            color = C.Dim, fontSize = 13.sp) },
        confirmButton = { TextButton({
            lightAsk = false; light = true; prefs.sheetsLight = true
            prefs.sheetLayoutPro = prefs.sheetLayoutPro.split(';').filter { it.isNotEmpty() && !it.endsWith(":" + prefs.sheetId) }.joinToString(";")
            scope.launch { val t = GoogleAuth.silentToken(ctx); if (t == null) signIn() else sync(t) }
        }) { Text("Применить", color = C.Gold) } },
        dismissButton = { TextButton({ lightAsk = false }) { Text("Отмена", color = C.Dim) } })
    restoreAsk?.let { b ->
        AlertDialog(
            onDismissRequest = { restoreAsk = null }, containerColor = C.Card,
            title = { Text("Копия от ${GoogleSync.backupLabel(b.name)}", color = C.Text) },
            text = {
                Text("Полностью — данные телефона заменятся данными копии: счета и их порядок, категории, магазины и правила, " +
                    "база знаний, оформление и настройки. Перед этим текущее состояние сохранится на Диске отдельной копией. " +
                    "Операции, записанные в таблицу после этой копии, вернутся при синхронизации.\n\n" +
                    "Добавить недостающее — ничего не удаляется: добавятся записи, которых нет на телефоне. " +
                    "После переустановки так могут появиться двойные категории.", color = C.Dim, fontSize = 13.sp)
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
    if (driveList) AlertDialog(onDismissRequest = { driveList = false }, containerColor = C.Card,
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
        onDismissRequest = { tableAsk = false }, containerColor = C.Card,
        title = { Text("Восстановить из резерва в Google Таблице?", color = C.Text) },
        text = {
            Text("В таблице на скрытом листе «${GoogleSync.VAULT}» хранится полная копия: счета и их порядок, категории, операции, " +
                "переводы, чеки, товары и магазины, правила, оформление и настройки. Данные телефона заменятся ею; текущее " +
                "состояние перед этим сохранится на Диске отдельной копией. Если сохранить не получится, телефон не изменится.",
                color = C.Dim, fontSize = 13.sp)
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
            onDismissRequest = { fullAsk = null }, containerColor = C.Card,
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
