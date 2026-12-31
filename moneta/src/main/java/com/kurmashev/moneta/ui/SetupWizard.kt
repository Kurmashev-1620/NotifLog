package com.kurmashev.moneta.ui

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kurmashev.moneta.MonetaApp
import com.kurmashev.moneta.data.CURRENCIES
import com.kurmashev.moneta.data.GeminiCheck
import com.kurmashev.moneta.data.Seed
import com.kurmashev.moneta.data.Setup
import com.kurmashev.moneta.data.StatusEngine
import com.kurmashev.moneta.data.StatusEngine.State as S
import com.kurmashev.moneta.google.BackupSafety
import com.kurmashev.moneta.google.GoogleAuth
import com.kurmashev.moneta.google.GoogleSync
import com.kurmashev.moneta.google.SyncWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * ZENI Onboarding 2.0 (ТЗ 17.12.2026): мастер настройки из 8 шагов.
 *
 * firstRun = true — новая установка или незаконченный мастер: открывается при запуске вместо приложения.
 * Из «Ещё → Продолжить настройку ZENI» (firstRun = false) мастер можно закрыть в любой момент.
 * Мастер не удаляет и не сбрасывает данные: каждый шаг показывает текущее состояние и меняет только то,
 * что владелец выбрал сам. Прогресс (шаг и пропущенные шаги) сохраняется сразу — после закрытия ZENI мастер
 * продолжится с того же места.
 */
@Composable
fun SetupWizard(firstRun: Boolean, startStep: Int = Setup.step, onFinish: () -> Unit) {
    var step by remember { mutableIntStateOf(startStep.coerceIn(1, Setup.STEPS)) }
    var overlay by remember { mutableStateOf<String?>(null) }   // экран ZENI поверх мастера: google, push, app-icon, appearance
    var refresh by remember { mutableIntStateOf(0) }
    var skipAll by remember { mutableStateOf(false) }
    val prefs = MonetaApp.instance.prefs
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    // после возврата из настроек Android — перепроверить состояние шага
    val life = androidx.compose.ui.platform.LocalLifecycleOwner.current
    DisposableEffect(life) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, e -> if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) refresh++ }
        life.lifecycle.addObserver(obs); onDispose { life.lifecycle.removeObserver(obs) }
    }

    fun go(n: Int) { step = n.coerceIn(1, Setup.STEPS); Setup.step = step }
    // «Продолжить» — шаг пройден; «Настроить позже» — пропущен. Незаконченный мастер продолжится с первого
    // шага, который ни пройден, ни пропущен (Setup.resumeStep), а не с начала
    fun next() { Setup.markDone(step); go(step + 1) }
    fun skipStep() { Setup.skip(step); go(step + 1) }
    /** Постоянная отметка завершения: мастер больше не открывается сам и пропадает из «Ещё» (ONB-001) */
    fun finish(skippedAll: Boolean = false) {
        Setup.complete(skippedAll)
        onFinish()
    }

    BackHandler(enabled = overlay != null || step > 1 || !firstRun) {
        when {
            overlay != null -> { overlay = null; refresh++ }
            step > 1 -> go(step - 1)
            else -> onFinish()
        }
    }

    when (overlay) {
        "google" -> { GoogleScreen(onBack = { overlay = null; refresh++ }); return }
        "push" -> { PushScreen(onBack = { overlay = null; refresh++ }); return }
        "app-icon" -> { AppIconScreen { overlay = null; refresh++ }; return }
        "appearance" -> { AppearanceScreen(onAppIcon = { overlay = "app-icon" }) { overlay = null; refresh++ }; return }
    }

    Column(Modifier.fillMaxSize().background(C.Bg).systemBarsPadding().imePadding()) {
        // шапка: назад, «Шаг N из 8», пропустить всё
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            if (step > 1 || !firstRun) IconButton({ if (step > 1) go(step - 1) else onFinish() }) {
                Icon(if (step > 1) Icons.Filled.ArrowBack else Icons.Filled.Close, "Назад", tint = C.Text)
            } else Spacer(Modifier.width(16.dp))
            Text("Шаг $step из ${Setup.STEPS}", color = C.Dim, fontSize = 14.sp, modifier = Modifier.weight(1f))
            if (step < Setup.STATUS) TextButton({ skipAll = true }) { Text("Пропустить всё", color = C.Dim, fontSize = 14.sp) }
        }
        ZeniProgress(step / Setup.STEPS.toFloat(), C.Gold, Modifier.fillMaxWidth().padding(horizontal = 16.dp))
        Spacer(Modifier.height(8.dp))
        key(step) {
            when (step) {
                Setup.PROFILE -> ProfileStep(onNext = { next() }, onSkip = { skipStep() })
                Setup.GOOGLE -> GoogleStep(refresh, onNext = { next() }, onSkip = { skipStep() }, onOther = { overlay = "google" })
                Setup.CURRENCY -> CurrencyStep(onNext = { next() })
                Setup.GEMINI -> GeminiStep(onNext = { next() }, onSkip = { skipStep() })
                Setup.PUSH -> PushStep(refresh, onNext = { next() }, onSkip = { skipStep() }, onBanks = { overlay = "push" })
                Setup.LOOK -> LookStep(onNext = { next() }, onSkip = { skipStep() }, onIcon = { overlay = "app-icon" },
                    onMore = { overlay = "appearance" })
                Setup.SECURITY -> SecurityStep(refresh, onNext = { next() }, onSkip = { skipStep() })
                else -> StatusStep(refresh, onFix = { t ->
                    when (t) {
                        StatusEngine.Target.PROFILE -> go(Setup.PROFILE)
                        StatusEngine.Target.CURRENCY -> go(Setup.CURRENCY)
                        StatusEngine.Target.GOOGLE -> if (prefs.googleOn) overlay = "google" else go(Setup.GOOGLE)
                        StatusEngine.Target.GEMINI, StatusEngine.Target.GEMINI_RECHECK -> go(Setup.GEMINI)
                        StatusEngine.Target.BANKS -> overlay = "push"
                        StatusEngine.Target.APPEARANCE -> go(Setup.LOOK)
                        StatusEngine.Target.SECURITY -> go(Setup.SECURITY)
                        StatusEngine.Target.UPDATE -> scope.launch { checkUpdate(ctx, manual = true); refresh++ }
                        StatusEngine.Target.PUSH -> go(Setup.PUSH)
                        else -> StatusCenter.handleSystem(ctx, t)
                    }
                }, onFinish = { finish() })
            }
        }
    }

    if (skipAll) {
        val needBase = prefs.baseCurrency.isEmpty()
        AlertDialog(
            onDismissRequest = { skipAll = false }, containerColor = C.Sheet,
            title = { Text("Пропустить настройку?", color = C.Text) },
            text = {
                Text((if (needBase) "Основной валютой будет казахстанский тенге (KZT). Её можно поменять: Ещё → Основная валюта.\n\n" else "") +
                    "Настройка будет считаться завершённой, и мастер больше не откроется сам. Пропущенное можно " +
                    "настроить позже в ZENI Status (Ещё → ZENI Status) — он покажет, что не настроено.",
                    color = C.Dim)
            },
            confirmButton = {
                TextButton({
                    skipAll = false
                    scope.launch {
                        if (needBase) applyBase("KZT")
                        // пропущенными считаются только шаги, которые ещё не настроены
                        val notSet = buildList {
                            if (prefs.userName.isBlank()) add(Setup.PROFILE)
                            if (!prefs.googleOn) add(Setup.GOOGLE)
                            if (prefs.secretState() == com.kurmashev.moneta.data.SecretStore.State.NONE) add(Setup.GEMINI)
                            if (!hasPushAccess(ctx)) add(Setup.PUSH)
                            if (!ctx.getSharedPreferences("appearance", 0).getBoolean("touched", false)) add(Setup.LOOK)
                            if (!Appearance.lockEnabled) add(Setup.SECURITY)
                        }
                        Setup.skipped = Setup.skipped + notSet.filter { it >= step }
                        finish(skippedAll = true)
                    }
                }) { Text("Пропустить", color = C.Gold) }
            },
            dismissButton = { TextButton({ skipAll = false }) { Text("Продолжить настройку", color = C.Dim) } }
        )
    }
}

/** Основная валюта выбрана: сохранить, создать стандартный набор для пустой базы и начать синхронизацию */
private suspend fun applyBase(code: String) {
    val prefs = MonetaApp.instance.prefs
    prefs.baseCurrency = code
    withContext(Dispatchers.IO) { Seed.run(MonetaApp.dao, code) }
    // владелец уже решил в мастере начать без копии — повторно не спрашиваем
    if (Setup.freshStart) prefs.restoreOffer = false
    if (prefs.googleOn) SyncWorker.soon(MonetaApp.instance, 2)
}

// ======================= Общие элементы шага =======================

@Composable
private fun ColumnScope.StepBody(title: String, sub: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp)) {
        Text(title, color = C.Text, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        if (sub != null) { Spacer(Modifier.height(8.dp)); Text(sub, color = C.Dim, fontSize = 15.sp) }
        Spacer(Modifier.height(16.dp))
        content()
    }
}

@Composable
private fun StepButtons(primary: String, enabled: Boolean = true, loading: Boolean = false, onPrimary: () -> Unit,
                        secondary: String? = null, onSecondary: () -> Unit = {}) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        ZeniButton(primary, Modifier.fillMaxWidth(), enabled = enabled, loading = loading, onClick = onPrimary)
        if (secondary != null) TextButton(onSecondary, Modifier.padding(top = 4.dp)) { Text(secondary, color = C.Dim, fontSize = 15.sp) }
    }
}

@Composable
private fun Bullet(text: String, ok: Boolean = true) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Icon(if (ok) Icons.Filled.CheckCircle else Icons.Filled.Info, null, tint = if (ok) C.Gold else C.Dim, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(text, color = C.Text, fontSize = 15.sp)
    }
}

@Composable
private fun Note(text: String, color: Color = ZC.Warn) {
    Text(text, color = color, fontSize = 14.sp, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
        .clip(RoundedCornerShape(14.dp)).background(color.copy(alpha = 0.12f)).padding(12.dp))
}

@Composable
private fun NumberedStep(n: Int, text: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.Top) {
        Box(Modifier.size(26.dp).clip(CircleShape).background(C.Gold), contentAlignment = Alignment.Center) {
            Text("$n", color = C.OnAccent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(12.dp))
        Text(text, color = C.Text, fontSize = 15.sp, modifier = Modifier.padding(top = 2.dp))
    }
}

/** Строка проверки шага: точка состояния, название, пояснение и кнопка */
@Composable
private fun CheckLine(title: String, state: StatusEngine.State, sub: String, action: String? = null, onAction: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(14.dp)).background(C.Card).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(StatusCenter.color(state)))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text(sub, color = C.Dim, fontSize = 13.sp)
        }
        if (action != null) TextButton(onAction) { Text(action, color = C.Gold) }
    }
}

// ======================= 1. Знакомство =======================

@Composable
private fun ColumnScope.ProfileStep(onNext: () -> Unit, onSkip: () -> Unit) {
    val prefs = MonetaApp.instance.prefs
    var name by remember { mutableStateOf(prefs.userName) }
    StepBody("Давайте познакомимся") {
        ZeniLogo(72.dp)
        Spacer(Modifier.height(16.dp))
        Text("Как к вам обращаться? Имя или псевдоним нужны только для приветствия. Оно хранится на телефоне и в вашей " +
            "резервной копии, поменять его можно в Ещё → Профиль.", color = C.Dim, fontSize = 15.sp)
        Spacer(Modifier.height(16.dp))
        NameField(name) { name = it }
        Spacer(Modifier.height(10.dp))
        Text(Setup.greeting(Setup.currentHour(), name), color = C.Gold, fontSize = 16.sp)
    }
    StepButtons("Продолжить", onPrimary = {
        prefs.userName = name
        if (name.isNotBlank()) Setup.unskip(Setup.PROFILE)
        onNext()
    }, secondary = "Пропустить", onSecondary = {
        if (prefs.userName.isBlank()) onSkip() else onNext()
    })
}

@Composable
fun NameField(value: String, onChange: (String) -> Unit) {
    OutlinedTextField(value, { onChange(it.take(40)) }, Modifier.fillMaxWidth(), singleLine = true,
        label = { Text("Имя или псевдоним") },
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(capitalization = KeyboardCapitalization.Words),
        colors = fieldColors(), shape = RoundedCornerShape(Z.rField))
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = C.Text, unfocusedTextColor = C.Text, focusedBorderColor = C.Gold, unfocusedBorderColor = ZC.Divider,
    focusedLabelColor = C.Gold, unfocusedLabelColor = C.Dim, cursorColor = C.Gold,
    focusedContainerColor = C.Card, unfocusedContainerColor = C.Card)

// ======================= 2. Google и восстановление =======================

private data class Found(val label: String, val preview: BackupSafety.Preview?, val problem: String?,
                         val drive: GoogleSync.BackupFile?, val table: Boolean)

@Composable
private fun ColumnScope.GoogleStep(refresh: Int, onNext: () -> Unit, onSkip: () -> Unit, onOther: () -> Unit) {
    val prefs = MonetaApp.instance.prefs
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var on by remember { mutableStateOf(prefs.googleOn && !prefs.needSignIn) }
    var busy by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var found by remember { mutableStateOf<Found?>(null) }
    var searched by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<String?>(null) }
    var verify by remember { mutableStateOf<String?>(null) }
    var verifyOk by remember { mutableStateOf(true) }
    var askRestore by remember { mutableStateOf(false) }
    var askFresh by remember { mutableStateOf(false) }
    // нужен ли выбор копии: новая установка (данных нет) — ищем копии; у кого данные уже есть — только показываем подключение
    val empty by produceState<Boolean?>(null, refresh) {
        value = try { withContext(Dispatchers.IO) { MonetaApp.dao.allAccountsOnce().isEmpty() && MonetaApp.dao.operationsOnce().isEmpty() } } catch (_: Exception) { false }
    }
    LaunchedEffect(refresh) { on = prefs.googleOn && !prefs.needSignIn }

    fun search() {
        busy = "Ищу ваши копии на Google Диске…"; error = null
        scope.launch {
            try {
                val t = GoogleAuth.silentToken(ctx) ?: run { error = "Нужно войти в Google заново"; return@launch }
                val list = try { GoogleSync.listBackups(t).filter { !it.name.startsWith(GoogleSync.SAFETY_PREFIX) } } catch (_: Exception) { emptyList() }
                val drive = list.firstOrNull { it.name.startsWith("moneta-backup-") } ?: list.firstOrNull()
                val dp = drive?.let { try { GoogleSync.previewDrive(t, it) } catch (e: Exception) { null to (e.message ?: "ошибка") } }
                val tp = try { GoogleSync.previewTable(t) } catch (_: Exception) { null to null }
                val driveDay = drive?.let { GoogleSync.backupLabel(it.name).take(10) } ?: ""
                val tableDay = tp.first?.label?.let { Regex("\\d{4}-\\d{2}-\\d{2}").find(it)?.value } ?: ""
                // самая свежая исправная копия: Диск, если таблица не новее
                found = when {
                    tp.first != null && (dp?.first == null || tableDay > driveDay) ->
                        Found(tp.first!!.label, tp.first, null, null, table = true)
                    drive != null -> Found("копия на Диске от ${GoogleSync.backupLabel(drive.name)}", dp?.first, dp?.second, drive, table = false)
                    else -> null
                }
                searched = true
            } catch (e: Exception) {
                error = "Не удалось найти копии: ${e.message?.take(120)}"
            } finally { busy = null }
        }
    }

    fun signedIn(token: String) {
        prefs.googleOn = true; prefs.needSignIn = false; on = true
        Setup.unskip(Setup.GOOGLE)
        scope.launch {
            if (prefs.googleEmail.isEmpty()) prefs.googleEmail = try { GoogleSync.email(token) ?: "" } catch (_: Exception) { "" }
            // новая установка: до решения о копии синхронизация ничего не пишет в облако
            if (empty == true) { prefs.restoreOffer = true; search() } else { busy = null; SyncWorker.soon(ctx, 1) }
        }
    }

    val consent = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { res ->
        val token = if (res.resultCode == Activity.RESULT_OK) GoogleAuth.tokenFromIntent(ctx, res.data) else null
        if (token == null) { busy = null; error = "Вход отменён" } else signedIn(token)
    }

    fun signIn() {
        busy = "Вход в Google…"; error = null
        scope.launch {
            try {
                val r = GoogleAuth.authorize(ctx)
                if (r.hasResolution()) consent.launch(IntentSenderRequest.Builder(r.pendingIntent!!.intentSender).build())
                else signedIn(r.accessToken ?: "")
            } catch (e: Exception) {
                busy = null; error = "Не удалось войти: ${e.message?.take(160)}"
            }
        }
    }

    LaunchedEffect(on, empty) { if (on && empty == true && !searched && busy == null && result == null) search() }

    StepBody("Сохраним ваши финансы") {
        if (!on) {
            Bullet("Резервная копия на вашем Google Диске и таблица в Google Таблицах — данные не пропадут вместе с телефоном")
            Bullet("Копия лежит в скрытой папке ZENI на вашем Диске и в вашей таблице, у нас серверов нет")
            Bullet("Потеряли телефон — войдите в Google на новом, ZENI найдёт копию и предложит восстановить")
            Bullet("Таблицу можно открыть на компьютере")
            Bullet("Каждая копия проверяется, и ZENI не перезапишет исправную копию пустыми данными")
            Spacer(Modifier.height(8.dp))
            Note("Ваши данные сохраняются на телефоне. Облачное резервное копирование отключено. При удалении приложения, " +
                "поломке или потере телефона данные могут быть потеряны.")
        } else {
            CheckLine("Google подключён", StatusEngine.State.OK, prefs.googleEmail.ifBlank { "аккаунт Google" })
            when {
                result != null -> {
                    Spacer(Modifier.height(8.dp))
                    Text(result!!, color = C.Text, fontSize = 14.sp)
                    verify?.let { Note(it, if (verifyOk) C.Income else C.Expense) }
                }
                empty == false -> {
                    Spacer(Modifier.height(8.dp))
                    Text(if (prefs.restoreOffer) "На Диске есть копии ZENI, и вы ещё не решили, восстанавливать ли их. " +
                        "До решения ZENI не пишет ни в таблицу, ни в копии." else
                        "Ваши данные уже на телефоне, синхронизация работает. Копии и таблица — в настройках Google.",
                        color = C.Dim, fontSize = 14.sp)
                    Spacer(Modifier.height(8.dp))
                    ZeniSecondaryButton("Настройки Google и копии", Modifier.fillMaxWidth(), icon = Icons.Filled.CloudSync, onClick = onOther)
                }
                searched && found == null -> {
                    Spacer(Modifier.height(8.dp))
                    Text("Копий ZENI на этом аккаунте не найдено. Начнём с чистого листа: таблица и первая копия появятся " +
                        "после выбора основной валюты.", color = C.Dim, fontSize = 14.sp)
                }
                found != null -> {
                    val f = found!!
                    Spacer(Modifier.height(8.dp))
                    Text("Нашлась ваша копия", color = C.Text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Column(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(16.dp)).background(C.Card).padding(14.dp)) {
                        Text(f.label.replaceFirstChar { it.uppercase() }, color = C.Gold, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Spacer(Modifier.height(6.dp))
                        if (f.preview != null) f.preview.lines().forEach { Text(it, color = C.Text, fontSize = 14.sp) }
                        else Text("Не удалось прочитать содержимое: ${f.problem ?: "неизвестно"}", color = C.Expense, fontSize = 14.sp)
                        f.preview?.problems?.takeIf { it.isNotEmpty() }?.let { Text("Замечания: " + it.joinToString("; "), color = ZC.Warn, fontSize = 13.sp) }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Будут восстановлены счета, операции, переводы, категории, чеки, база знаний о магазинах и товарах, " +
                        "настройки и оформление. Ключ Gemini в копии не хранится — его нужно будет вставить заново. " +
                        "Журнал уведомлений банков в копию не входит.", color = C.Dim, fontSize = 13.sp)
                    Spacer(Modifier.height(10.dp))
                    if (f.preview != null) ZeniButton("Восстановить эту копию", Modifier.fillMaxWidth(), loading = busy != null) { askRestore = true }
                    Spacer(Modifier.height(8.dp))
                    ZeniSecondaryButton("Другие копии", Modifier.fillMaxWidth(), icon = Icons.Filled.History, onClick = onOther)
                    TextButton({ askFresh = true }, Modifier.align(Alignment.CenterHorizontally)) { Text("Начать без копии", color = C.Dim) }
                }
            }
        }
        busy?.let {
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(color = C.Gold, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp)); Text(it, color = C.Dim, fontSize = 14.sp)
            }
        }
        error?.let { Note(it, C.Expense) }
    }

    when {
        !on -> Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            // белая кнопка входа — как на концепте
            Row(Modifier.fillMaxWidth().height(Z.button).clip(RoundedCornerShape(Z.button / 2)).background(Color.White)
                .clickable(enabled = busy == null) { signIn() }, verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center) {
                Text("G", color = Color(0xFF4285F4), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(10.dp))
                Text("Войти через Google", color = Color.Black, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
            TextButton(onSkip, Modifier.padding(top = 4.dp)) { Text("Настроить позже", color = C.Dim, fontSize = 15.sp) }
        }
        found != null && result == null -> Spacer(Modifier.height(8.dp))   // решение — кнопками выше
        else -> StepButtons("Продолжить", enabled = busy == null, onPrimary = {
            if (searched && found == null && empty == true) Setup.freshStart = true
            onNext()
        })
    }

    if (askRestore) {
        val f = found!!
        AlertDialog(
            onDismissRequest = { askRestore = false }, containerColor = C.Sheet,
            title = { Text("Восстановить копию?", color = C.Text) },
            text = {
                Text("Данные из ${f.label} заменят данные на этом телефоне. Перед заменой ZENI сохранит текущее состояние " +
                    "отдельной копией на Диск. Копия в облаке не меняется.", color = C.Dim)
            },
            confirmButton = {
                TextButton({
                    askRestore = false
                    busy = "Восстанавливаю…"
                    scope.launch {
                        try {
                            val t = GoogleAuth.silentToken(ctx) ?: run { error = "Нужно войти в Google заново"; return@launch }
                            val msg = if (f.table) GoogleSync.restoreFromTable(ctx, t) else GoogleSync.restoreFull(ctx, t, f.drive!!)
                            result = msg
                            if (!msg.startsWith("Не восстановлено")) {
                                // проверка результата: сколько счетов и операций теперь на телефоне
                                val (acc, ops) = withContext(Dispatchers.IO) {
                                    MonetaApp.dao.allAccountsOnce().count { !it.deleted } to MonetaApp.dao.operationsOnce().count { !it.deleted }
                                }
                                val p = f.preview
                                verifyOk = p == null || (acc >= p.accounts && ops >= p.ops)
                                verify = if (p == null) "На телефоне: счетов $acc, операций $ops."
                                else if (verifyOk) "Проверено: на телефоне счетов $acc из ${p.accounts}, операций $ops из ${p.ops} — всё на месте."
                                else "Внимание: в копии счетов ${p.accounts} и операций ${p.ops}, а на телефоне $acc и $ops. Откройте ZENI Status → Данные."
                                Setup.freshStart = false
                                Appearance.load()
                            }
                        } catch (e: Exception) {
                            result = "Не восстановлено: ${e.message?.take(160)}. Данные телефона не изменены."
                        } finally { busy = null }
                    }
                }) { Text("Восстановить", color = C.Gold) }
            },
            dismissButton = { TextButton({ askRestore = false }) { Text("Отмена", color = C.Dim) } }
        )
    }
    if (askFresh) AlertDialog(
        onDismissRequest = { askFresh = false }, containerColor = C.Sheet,
        title = { Text("Начать без копии?", color = C.Text) },
        text = {
            Text("ZENI начнёт без копии. Если таблица ZENI уже есть на Диске, операции из неё загрузятся при первой синхронизации — выберите " +
                "ту же основную валюту. Найденная копия останется на Диске — её можно восстановить позже: " +
                "Ещё → Google Таблица и резервная копия. Новая копия дня будет записана отдельным файлом.", color = C.Dim)
        },
        confirmButton = {
            TextButton({
                askFresh = false
                Setup.freshStart = true
                prefs.restoreOffer = false
                onNext()
            }) { Text("Начать без копии", color = C.Gold) }
        },
        dismissButton = { TextButton({ askFresh = false }) { Text("Отмена", color = C.Dim) } }
    )
}

// ======================= 3. Основная валюта =======================

@Composable
private fun ColumnScope.CurrencyStep(onNext: () -> Unit) {
    val prefs = MonetaApp.instance.prefs
    val scope = rememberCoroutineScope()
    val current = prefs.baseCurrency
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<String?>(null) }
    var askDefault by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    if (current.isNotEmpty()) {
        val cur = CURRENCIES.firstOrNull { it.code == current }
        StepBody("Основная валюта", "В ней считаются итоги, бюджеты и диаграммы.") {
            CheckLine(cur?.name ?: current, StatusEngine.State.OK, "$current ${cur?.symbol ?: ""}")
            Spacer(Modifier.height(8.dp))
            Text("Валюта уже выбрана${if (Setup.freshStart) "" else " или взята из восстановленной копии"}. Поменять её можно в " +
                "Ещё → Основная валюта: ZENI пересчитает итоги по курсам.", color = C.Dim, fontSize = 14.sp)
        }
        StepButtons("Продолжить", onPrimary = onNext)
        return
    }
    StepBody("Основная валюта", "В ней считаются итоги и диаграммы. Счета могут быть в любых валютах — суммы пересчитаются по курсу.") {
        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
            leadingIcon = { Icon(Icons.Filled.Search, null, tint = C.Dim) },
            label = { Text("Название, код или символ") }, colors = fieldColors(), shape = RoundedCornerShape(Z.rField))
        Spacer(Modifier.height(8.dp))
        val q = query.trim()
        val list = CURRENCIES.filter { q.isEmpty() || it.name.contains(q, true) || it.code.contains(q, true) || it.symbol.contains(q) }
        if (list.isEmpty()) Text("Ничего не найдено", color = C.Dim, fontSize = 14.sp, modifier = Modifier.padding(8.dp))
        list.forEach { cur ->
            val sel = cur.code == selected
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(14.dp))
                .background(if (sel) C.CardHi else C.Card).clickable { selected = cur.code }.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text(cur.symbol, fontSize = 20.sp, color = C.Gold, modifier = Modifier.width(48.dp))
                Column(Modifier.weight(1f)) {
                    Text(cur.name, color = C.Text, fontSize = 15.sp)
                    Text(cur.code, color = C.Dim, fontSize = 12.sp)
                }
                if (sel) Icon(Icons.Filled.CheckCircle, null, tint = C.Gold)
            }
        }
    }
    StepButtons("Продолжить", enabled = selected != null && !busy, loading = busy, onPrimary = {
        val code = selected ?: return@StepButtons
        busy = true
        scope.launch { applyBase(code); busy = false; onNext() }
    }, secondary = "Пропустить", onSecondary = { askDefault = true })
    if (askDefault) AlertDialog(
        onDismissRequest = { askDefault = false }, containerColor = C.Sheet,
        title = { Text("Валюта по умолчанию", color = C.Text) },
        text = { Text("Без выбора основной валютой станет казахстанский тенге (KZT). Поменять можно в Ещё → Основная валюта.", color = C.Dim) },
        confirmButton = { TextButton({ askDefault = false; busy = true; scope.launch { applyBase("KZT"); busy = false; onNext() } }) {
            Text("Взять KZT", color = C.Gold) } },
        dismissButton = { TextButton({ askDefault = false }) { Text("Выбрать", color = C.Dim) } }
    )
}

// ======================= 4. Gemini =======================

@Composable
private fun ColumnScope.GeminiStep(onNext: () -> Unit, onSkip: () -> Unit) {
    val prefs = MonetaApp.instance.prefs
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val clip = LocalClipboardManager.current
    var saved by remember { mutableStateOf(prefs.geminiKey) }
    var key by remember { mutableStateOf("") }
    var show by remember { mutableStateOf(false) }
    var checking by remember { mutableStateOf(false) }
    var res by remember { mutableStateOf<GeminiCheck.Result?>(null) }
    var replace by remember { mutableStateOf(saved.isEmpty()) }
    val unreadable = prefs.secretState() == com.kurmashev.moneta.data.SecretStore.State.UNREADABLE

    fun save(k: String, outcome: GeminiCheck.Outcome?, model: String, detail: String = "") {
        prefs.geminiKey = k.trim()
        saved = prefs.geminiKey
        if (outcome != null) Setup.recordGemini(outcome.name, model, saved, detail)
        Setup.unskip(Setup.GEMINI)
        replace = false; key = ""
        com.kurmashev.moneta.receipt.ReceiptQueue.scope.launch { try { com.kurmashev.moneta.receipt.ReceiptQueue.kick(MonetaApp.instance) } catch (_: Exception) {} }
    }

    fun check() {
        val k = if (replace) key.trim() else saved
        checking = true; res = null
        scope.launch {
            val r = GeminiCheck.check(k, prefs.geminiModel)
            res = r; checking = false
            if (!replace) Setup.recordGemini(r.outcome.name, r.model, saved, r.detail)
            // новый ключ сохраняем, если Google его принял (лимит, регион, модель — проблемы не ключа)
            else if (r.outcome !in listOf(GeminiCheck.Outcome.BAD_KEY, GeminiCheck.Outcome.EMPTY, GeminiCheck.Outcome.NO_INTERNET,
                    GeminiCheck.Outcome.TEMPORARY, GeminiCheck.Outcome.OVERLOADED, GeminiCheck.Outcome.TIMEOUT,
                    GeminiCheck.Outcome.UNKNOWN)) save(k, r.outcome, r.model, r.detail)
        }
    }

    StepBody("Умный сканер чеков",
        "Сфотографируйте чек — нейросеть Google Gemini разберёт магазин, товары и цены. Нужен ваш личный ключ Gemini API.") {
        NumberedStep(1, "Откройте Google AI Studio и войдите своим аккаунтом Google.")
        NumberedStep(2, "Если открываете впервые — примите условия. Новым пользователям Google обычно сам создаёт ключ; " +
            "если его нет, нажмите «Create API key» (Создать ключ API).")
        NumberedStep(3, "Скопируйте ключ, вернитесь в ZENI и вставьте его ниже.")
        Spacer(Modifier.height(8.dp))
        ZeniSecondaryButton("Открыть Google AI Studio ↗", Modifier.fillMaxWidth(), icon = Icons.Filled.OpenInNew) {
            try { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/apikey"))) } catch (_: Exception) {}
        }
        Spacer(Modifier.height(14.dp))
        if (unreadable) Note("Сохранённый ключ не удаётся прочитать (так бывает после переноса на другой телефон). Вставьте ключ заново.", C.Expense)
        if (!replace && saved.isNotEmpty()) {
            CheckLine("Сохранённый ключ", StatusEngine.State.OK, GeminiCheck.mask(saved), "Заменить") { replace = true; res = null }
        } else {
            OutlinedTextField(key, { key = it.trim() }, Modifier.fillMaxWidth(), singleLine = true,
                label = { Text("Ключ Gemini API") },
                visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    Row {
                        IconButton({ show = !show }) { Icon(if (show) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, "Показать", tint = C.Dim) }
                        IconButton({ clip.getText()?.text?.trim()?.let { key = it } }) { Icon(Icons.Filled.ContentPaste, "Вставить из буфера", tint = C.Gold) }
                    }
                },
                colors = fieldColors(), shape = RoundedCornerShape(Z.rField))
            TextButton({ clip.getText()?.text?.trim()?.let { key = it } }) { Text("Вставить из буфера", color = C.Gold) }
            if (key.isNotEmpty() && !GeminiCheck.looksLikeKey(key)) Text("Похоже, скопировано не всё или лишнее: в ключе нет пробелов, обычно он начинается с «AIza».",
                color = ZC.Warn, fontSize = 13.sp)
        }
        Spacer(Modifier.height(8.dp))
        ZeniButton("Проверить подключение", Modifier.fillMaxWidth(), enabled = (replace && key.isNotBlank()) || (!replace && saved.isNotEmpty()),
            loading = checking, onClick = { check() })
        res?.let { r ->
            val t = GeminiCheck.text(r.outcome)
            val col = when (r.outcome) {
                GeminiCheck.Outcome.OK -> C.Income
                GeminiCheck.Outcome.QUOTA, GeminiCheck.Outcome.NO_INTERNET, GeminiCheck.Outcome.TEMPORARY -> ZC.Warn
                else -> C.Expense
            }
            Note(t.title + (if (r.ok && r.model.isNotEmpty()) " · модель ${r.model}" else "") + "\n" + t.why +
                (if (t.action.isNotEmpty()) "\n" + t.action else ""), col)
            // сеть или сбой — ключ ещё не проверен; сохранить можно по желанию
            if (replace && key.isNotBlank() && r.outcome in listOf(GeminiCheck.Outcome.NO_INTERNET, GeminiCheck.Outcome.TEMPORARY, GeminiCheck.Outcome.UNKNOWN))
                TextButton({ save(key, null, "") }) { Text("Сохранить ключ без проверки", color = C.Gold) }
        }
        Spacer(Modifier.height(10.dp))
        Text("Ключ хранится только на этом телефоне, в зашифрованном хранилище Android, и не попадает ни в таблицу, ни в копии. " +
            "В Google уходят только фото чеков. ZENI не создаёт ключ за вас, а у бесплатного уровня Google есть дневные лимиты.",
            color = C.Dim, fontSize = 13.sp)
    }
    StepButtons("Продолжить", enabled = !checking, onPrimary = onNext,
        secondary = if (saved.isEmpty()) "Настроить позже" else null, onSecondary = onSkip)
}

// ======================= 5. Уведомления банков =======================

@Composable
private fun ColumnScope.PushStep(refresh: Int, onNext: () -> Unit, onSkip: () -> Unit, onBanks: () -> Unit) {
    val ctx = LocalContext.current
    val access = remember(refresh) { hasPushAccess(ctx) }
    val connected = remember(refresh) { com.kurmashev.moneta.push.PushListener.connected }
    val battery = remember(refresh) { StatusCenter.batteryUnrestricted(ctx) }
    var post by remember(refresh) { mutableStateOf(StatusCenter.postNotificationsGranted(ctx)) }
    val linked by produceState(0, refresh) {
        value = try { withContext(Dispatchers.IO) { MonetaApp.dao.sourceRulesOnce().count { it.accountId != null && it.trust >= 0 } } } catch (_: Exception) { 0 }
    }
    val askPost = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        post = ok
        if (!ok) StatusCenter.openAppNotifications(ctx)
    }
    LaunchedEffect(access) { if (access) { Setup.unskip(Setup.PUSH); try { com.kurmashev.moneta.push.KeepAliveService.start(ctx) } catch (_: Exception) {} } }

    StepBody("Автоматический учёт расходов",
        "ZENI читает только уведомления банковских приложений и записывает из них операции. Остальные уведомления сразу " +
            "забываются. Доступ к SMS и специальным возможностям ZENI не нужен.") {
        CheckLine("Доступ к уведомлениям", if (access) S.OK else S.NOT_SET,
            if (access) "разрешён" else "включите ZENI в списке приложений", if (access) null else "Разрешить") { StatusCenter.openListenerSettings(ctx) }
        if (!access && Build.VERSION.SDK_INT >= 33) {
            CheckLine("Специальные настройки Android", S.WARN,
                "Если переключатель ZENI серый и Android пишет «Настройка ограничена»: откройте «О приложении» → ⋮ вверху справа → " +
                    "«Разрешить ограниченные настройки», затем вернитесь и включите доступ.", "О приложении") { StatusCenter.openAppInfo(ctx) }
        }
        if (access) {
            CheckLine("Служба ZENI", when (connected) { true -> S.OK; false -> S.WARN; null -> S.CHECKING },
                when (connected) { true -> "подключена, уведомления записываются"; false -> "Android отключил службу"; null -> "проверяется" },
                if (connected == true) null else "Перезапустить") { StatusCenter.rebind(ctx) }
            CheckLine("Фоновая работа", if (battery == true) S.OK else S.WARN,
                if (battery == true) "без ограничений" else "телефон может усыплять ZENI и терять уведомления",
                if (battery == true) null else "Разрешить") { StatusCenter.openBattery(ctx) }
            CheckLine("Банки и счета", if (linked > 0) S.OK else S.NOT_SET,
                if (linked > 0) "привязано: $linked" else "после первого уведомления банка привяжите его к счёту", "Открыть", onBanks)
        }
        if (post != null) {
            CheckLine("Уведомления ZENI", if (post == true) S.OK else S.WARN,
                "Свои уведомления ZENI (о новых операциях). Это отдельное разрешение, оно не связано с чтением уведомлений банков.",
                if (post == true) null else "Разрешить") {
                if (Build.VERSION.SDK_INT >= 33) askPost.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("Без доступа ZENI работает в ручном режиме: операции вводите сами, всё остальное работает как обычно.",
            color = C.Dim, fontSize = 13.sp)
    }
    StepButtons("Продолжить", onPrimary = onNext, secondary = if (access) null else "Настроить позже", onSecondary = onSkip)
}

// ======================= 6. Персонализация =======================

@Composable
private fun ColumnScope.LookStep(onNext: () -> Unit, onSkip: () -> Unit, onIcon: () -> Unit, onMore: () -> Unit) {
    StepBody("Персонализация", "Тему, фон и иконки можно поменять в любой момент: Ещё → Внешний вид.") {
        Text("Тема", color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        THEMES.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { p ->
                    val sel = Appearance.themeId == p.id
                    Row(Modifier.weight(1f).padding(vertical = 4.dp).clip(RoundedCornerShape(14.dp)).background(Color(p.card))
                        .border(if (sel) 2.dp else 1.dp, if (sel) Color(p.accent) else ZC.Divider, RoundedCornerShape(14.dp))
                        .clickable { Appearance.themeId = p.id; Appearance.save(); Setup.unskip(Setup.LOOK) }.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(18.dp).clip(CircleShape).background(Color(p.accent)))
                        Spacer(Modifier.width(8.dp))
                        Text(p.name, color = Color(p.text), fontSize = 14.sp, maxLines = 1)
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(12.dp))
        ZeniSecondaryButton("Иконка приложения", Modifier.fillMaxWidth(), icon = Icons.Filled.Apps, onClick = onIcon)
        Spacer(Modifier.height(8.dp))
        ZeniSecondaryButton("Фон, иконки категорий и другое", Modifier.fillMaxWidth(), icon = Icons.Filled.Palette, onClick = onMore)
    }
    StepButtons("Продолжить", onPrimary = onNext, secondary = "Оставить как есть", onSecondary = {
        if (MonetaApp.instance.getSharedPreferences("appearance", 0).getBoolean("touched", false)) onNext() else onSkip()
    })
}

// ======================= 7. Безопасность =======================

@Composable
private fun ColumnScope.SecurityStep(refresh: Int, onNext: () -> Unit, onSkip: () -> Unit) {
    val ctx = LocalContext.current
    val can = remember(refresh) { StatusCenter.canAuthenticate(ctx) }
    var on by remember { mutableStateOf(Appearance.lockEnabled) }
    var error by remember { mutableStateOf<String?>(null) }

    fun enable() {
        val act = ctx as? androidx.fragment.app.FragmentActivity ?: run { error = "Не удалось открыть проверку"; return }
        val prompt = androidx.biometric.BiometricPrompt(act, androidx.core.content.ContextCompat.getMainExecutor(act),
            object : androidx.biometric.BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: androidx.biometric.BiometricPrompt.AuthenticationResult) {
                    Appearance.lockEnabled = true; Appearance.save(); on = true; error = null
                    Setup.unskip(Setup.SECURITY)
                }
                override fun onAuthenticationError(code: Int, msg: CharSequence) { error = "Не включено: $msg" }
            })
        val info = androidx.biometric.BiometricPrompt.PromptInfo.Builder()
            .setTitle("ZENI").setSubtitle("Проверим, что вход работает")
            .setAllowedAuthenticators(androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK or
                androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL).build()
        try { prompt.authenticate(info) } catch (e: Exception) { error = "Не удалось открыть проверку: ${e.message}" }
    }

    StepBody("Защита входа", "ZENI будет открываться только после отпечатка, лица или PIN-кода телефона. Это по желанию.") {
        if (!can) {
            CheckLine("Блокировка экрана", StatusEngine.State.N_A, "На телефоне не настроены отпечаток, лицо или PIN-код.",
                "Настроить") { StatusCenter.openDeviceSecurity(ctx) }
        } else {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Card).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Fingerprint, null, tint = C.Gold)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Вход по отпечатку", color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Text("или лицу, PIN-коду телефона", color = C.Dim, fontSize = 13.sp)
                }
                Switch(on, { v -> if (v) enable() else { Appearance.lockEnabled = false; Appearance.save(); on = false } },
                    colors = SwitchDefaults.colors(checkedThumbColor = C.OnAccent, checkedTrackColor = C.Gold))
            }
            Spacer(Modifier.height(8.dp))
            Text("Если отойти от телефона больше чем на минуту, ZENI снова попросит подтверждение. Скриншоты в списке " +
                "недавних приложений скрываются.", color = C.Dim, fontSize = 13.sp)
        }
        error?.let { Note(it, C.Expense) }
    }
    StepButtons("Продолжить", onPrimary = onNext, secondary = if (on) null else "Не сейчас", onSecondary = onSkip)
}

// ======================= 8. ZENI Status =======================

@Composable
private fun ColumnScope.StatusStep(refresh: Int, onFix: (StatusEngine.Target) -> Unit, onFinish: () -> Unit) {
    val ctx = LocalContext.current
    val checks by produceState<List<StatusEngine.Check>?>(null, refresh) { value = StatusCenter.checks(ctx) }
    val list = checks
    StepBody("ZENI Status") {
        if (list == null) {
            CircularProgressIndicator(color = C.Gold, modifier = Modifier.align(Alignment.CenterHorizontally))
            return@StepBody
        }
        val sum = StatusEngine.summarize(list)
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            ReadinessRing(sum.percent, 150.dp, label = "Настройка", color = ringColor(sum))
            Spacer(Modifier.height(8.dp))
            Text(leftText(sum.left.size), color = C.Text, fontSize = 17.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
            HealthLines(sum)
        }
        Spacer(Modifier.height(12.dp))
        list.filter { it.state != StatusEngine.State.N_A && it.state != StatusEngine.State.INFO && it.id != "wizard" }.forEach { c ->
            StatusCheckRow(c, expanded = false, onFix = { onFix(it.target) })
            Spacer(Modifier.height(6.dp))
        }
    }
    val done = list != null && StatusEngine.summarize(list).left.isEmpty()
    StepButtons("Завершить настройку", onPrimary = onFinish,
        secondary = if (done || list == null) null else "Продолжить без полной настройки", onSecondary = onFinish)
}
