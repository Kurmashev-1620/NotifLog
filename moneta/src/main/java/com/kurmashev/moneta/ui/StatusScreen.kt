package com.kurmashev.moneta.ui

import android.content.Intent
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import com.kurmashev.moneta.MonetaApp
import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.google.SyncWorker
import com.kurmashev.moneta.update.Updater
import kotlinx.coroutines.launch

private enum class Lvl { OK, WARN, BAD }

private fun ago(ms: Long): String {
    if (ms <= 0) return "ещё не было"
    val m = (System.currentTimeMillis() - ms) / 60_000
    return when {
        m < 1 -> "только что"; m < 60 -> "$m мин назад"; m < 24 * 60 -> "${m / 60} ч назад"
        else -> "${m / (24 * 60)} дн назад"
    }
}

/**
 * «Ещё» → «ZENI Status» (Onboarding 2.0): сверху — готовность по единому реестру проверок [StatusEngine] с кнопками
 * исправления, ниже — прежние подробности (уведомления, синхронизация, курсы, проверки данных).
 * onFix — переходы к экранам ZENI (профиль, Google, ключ Gemini…); настройки Android открываются здесь же.
 */
@Composable
fun StatusScreen(onBack: () -> Unit, onFix: (StatusEngine.Target) -> Unit = {}) {
    val ctx = LocalContext.current
    val prefs = MonetaApp.instance.prefs
    val ops by Store.ops.collectAsState()
    val accounts by Store.accounts.collectAsState()
    val rates by Store.rates.collectAsState()
    var tick by remember { mutableIntStateOf(0) }   // обновить после возврата из настроек
    val life = androidx.compose.ui.platform.LocalLifecycleOwner.current
    DisposableEffect(life) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, e -> if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) tick++ }
        life.lifecycle.addObserver(obs); onDispose { life.lifecycle.removeObserver(obs) }
    }
    val inbox by remember { MonetaApp.dao.pushInbox() }.collectAsState(emptyList())

    key(tick) {
        val listener = NotificationManagerCompat.getEnabledListenerPackages(ctx).contains(ctx.packageName)
        val battery = ctx.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(ctx.packageName)
        val rateDay = rates.maxOfOrNull { it.date } ?: ""
        val rateFresh = rateDay.isNotEmpty() && rateDay >= Rates.day(System.currentTimeMillis() - 2 * 86_400_000L)

        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().background(C.Header).statusBarsPadding().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onBack) { Icon(Icons.Filled.ArrowBack, "Назад", tint = C.Text) }
                Text("ZENI Status", color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            }
            Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ReadinessBlock(tick, onFix)
                Group("Подробности")
                // замечание к 1.6.7: явное предупреждение, если ключ Gemini не удалось зашифровать
                if (prefs.secretState() == com.kurmashev.moneta.data.SecretStore.State.PLAIN_FALLBACK)
                    Text("⚠ Ключ Gemini хранится без шифрования: хранилище ключей Android на этом телефоне недоступно. " +
                        "Ключ не попадает в копии и таблицу, но защищён только песочницей приложения. Попробуйте ввести ключ заново после перезагрузки телефона.",
                        color = ZC.Warn, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                            .background(ZC.Warn.copy(alpha = 0.12f)).padding(12.dp))
                Group("Уведомления банков")
                Line(if (listener) Lvl.OK else Lvl.BAD, "Чтение уведомлений", if (listener) "включено" else "выключено — траты не записываются",
                    if (!listener) "Включить" else null) { ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
                Line(if (battery) Lvl.OK else Lvl.WARN, "Работа в фоне", if (battery) "без ограничений" else "телефон может усыплять ZENI",
                    if (!battery) "Разрешить" else null) {
                    ctx.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                }
                Line(Lvl.OK, "Последнее записанное уведомление", ago(prefs.lastPushAt))
                Line(if (inbox.isEmpty()) Lvl.OK else Lvl.WARN, "Ждут проверки", if (inbox.isEmpty()) "нет" else "${inbox.size} — на главной значок 🔔")

                Group("Google Таблица и резервные копии")
                if (!prefs.googleOn) Line(Lvl.WARN, "Синхронизация", "не подключена — данные только на телефоне")
                else {
                    Line(if (prefs.needSignIn) Lvl.BAD else Lvl.OK, "Аккаунт", if (prefs.needSignIn) "нужно заново войти" else prefs.googleEmail)
                    Line(if (prefs.lastSyncOk) Lvl.OK else Lvl.BAD, "Последняя синхронизация", "${ago(prefs.lastSync)} · ${prefs.lastSyncMessage.ifEmpty { "—" }}",
                        "Сейчас") { SyncWorker.soon(ctx, 0) }
                    Line(if (prefs.dirty) Lvl.WARN else Lvl.OK, "Изменения на телефоне", if (prefs.dirty) "ждут отправки" else "всё отправлено")
                    Line(if (System.currentTimeMillis() - prefs.lastBackup < 2 * 86_400_000L) Lvl.OK else Lvl.WARN,
                        "Резервная копия", "${ago(prefs.lastBackup)} · хранятся: 30 дней + 12 недель + 12 месяцев")
                }

                Group("Курсы и нейросеть")
                Line(if (rateFresh) Lvl.OK else Lvl.WARN, "Курсы валют", if (rateDay.isEmpty()) "не загружены" else "на $rateDay")
                when (prefs.secretState()) {
                    com.kurmashev.moneta.data.SecretStore.State.ENCRYPTED -> Line(Lvl.OK, "Ключ для чеков", "задан, зашифрован (Android Keystore)")
                    com.kurmashev.moneta.data.SecretStore.State.PLAIN_FALLBACK -> Line(Lvl.WARN, "Ключ для чеков", "задан, но хранилище ключей телефона недоступно — хранится без шифрования")
                    com.kurmashev.moneta.data.SecretStore.State.UNREADABLE -> Line(Lvl.WARN, "Ключ для чеков", "не читается (сброс хранилища ключей) — введите заново, вкладка «Чек» → ⚙")
                    com.kurmashev.moneta.data.SecretStore.State.NONE -> Line(Lvl.WARN, "Ключ для чеков", "не задан — вкладка «Чек»")
                }

                Group("Данные")
                Line(Lvl.OK, "Операций / счетов", "${ops.size} / ${accounts.size}")
                MigrationBlock()
                RestoreIssuesBlock()
                IntegrityBlock()
                RuleIssuesBlock()
                KnowledgeBlock()
                Line(Lvl.OK, "Версия", "ZENI ${Updater.currentName(ctx)} · сборка ${Updater.currentCode(ctx)}")
                Text("Красный — нужно исправить, жёлтый — желательно. Чаще всего записи пропадают, когда выключено чтение уведомлений или телефон усыпляет приложение.",
                    color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
            }
        }
    }
}

@Composable private fun Group(t: String) {
    Text(t, color = C.Dim, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 10.dp))
}

@Composable
private fun Line(l: Lvl, title: String, value: String, action: String? = null, onAction: () -> Unit = {}) {
    val col = when (l) { Lvl.OK -> C.Income; Lvl.WARN -> C.Gold; Lvl.BAD -> C.Expense }
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Card).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(col))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = C.Text, fontSize = 14.sp)
            Text(value, color = C.Dim, fontSize = 12.sp)
        }
        if (action != null) Text(action, color = C.Gold, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onAction).padding(8.dp))
    }
}

/**
 * 1.7.1 (ТЗ §30): база знаний — счётчики, проверка целостности (только отчёт) и диагностика последних распознаваний.
 * Пустая база — не ошибка: она наполняется после сохранения чеков.
 */
@Composable
private fun KnowledgeBlock() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var counts by remember { mutableStateOf<com.kurmashev.moneta.knowledge.KnIntegrity.Counts?>(null) }
    var issues by remember { mutableStateOf<List<com.kurmashev.moneta.knowledge.KnIntegrity.Issue>?>(null) }
    var open by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        counts = try { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val db = MonetaApp.instance.db; val kn = db.kn()
            com.kurmashev.moneta.knowledge.KnIntegrity.counts(kn.productsAll(), kn.merchantsAll(), kn.rulesAll(), kn.taxaAll(),
                kn.productAliasesAll(), kn.merchantAliasesAll(), db.dao().receiptsOnce())
        } } catch (_: Exception) { null }
    }
    Group("База знаний")
    val c = counts
    if (c == null) Line(Lvl.OK, "База знаний", "считаю…")
    else if (c.empty) Line(Lvl.OK, "База знаний", "пока пустая — товары, продавцы и правила появятся после сохранения чеков")
    else Line(Lvl.OK, "База знаний", "товаров ${c.products}, продавцов ${c.merchants}, правил ${c.rulesActive}" +
        (if (c.rulesOff > 0) " (+${c.rulesOff} отключено)" else "") + ", групп ${c.taxa}" + (if (c.taxaUser > 0) " (ваших ${c.taxaUser})" else "") +
        ", написаний ${c.productAliases + c.merchantAliases}; позиций чеков связано с товарами ${c.itemsLinked} из ${c.itemsTotal}")
    if (issues == null) Line(Lvl.OK, "Целостность базы знаний", "правила, написания, группы, связи позиций с товарами", if (busy) null else "Проверить") {
        busy = true
        scope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val r = try {
                val db = MonetaApp.instance.db; val kn = db.kn()
                com.kurmashev.moneta.knowledge.KnIntegrity.check(kn.productsAll(), kn.merchantsAll(), kn.rulesAll(), kn.taxaAll(),
                    kn.productAliasesAll(), kn.merchantAliasesAll(), db.dao().categoriesOnce(), db.dao().receiptsOnce())
            } catch (_: Exception) { emptyList() }
            issues = r; busy = false
        }
    }
    issues?.forEach { i ->
        val lvl = when (i.level) { com.kurmashev.moneta.knowledge.KnIntegrity.Level.ERROR -> Lvl.BAD; com.kurmashev.moneta.knowledge.KnIntegrity.Level.WARN -> Lvl.WARN; else -> Lvl.OK }
        Line(lvl, i.title, if (i.count == 0) "нет" else "${i.count}", if (i.count > 0) (if (open == i.code) "Скрыть" else "Показать") else null) {
            open = if (open == i.code) null else i.code
        }
        if (open == i.code) Column(Modifier.padding(start = 22.dp)) {
            i.examples.forEach { Text(it, color = C.Dim, fontSize = 12.sp) }
            if (i.count > i.examples.size) Text("…и ещё ${i.count - i.examples.size}", color = C.Dim, fontSize = 12.sp)
            if (i.hint.isNotEmpty()) Text(i.hint, color = C.Text, fontSize = 12.sp)
        }
    }
    // диагностика распознавания — фактические числа; токены — только если Gemini их вернул
    val log = remember { com.kurmashev.moneta.receipt.RecognitionLog.all(ctx).take(20) }
    if (log.isNotEmpty()) {
        val req = log.sumOf { it.second.requests }; val rt = log.sumOf { it.second.retries }
        val tin = log.mapNotNull { it.second.tokensIn }; val tout = log.mapNotNull { it.second.tokensOut }
        Line(Lvl.OK, if (log.size == 1) "Распознавание: последний чек" else "Распознавание: последние ${log.size} ${plural(log.size, "чек", "чека", "чеков")}", "запросов к Gemini $req, повторных $rt" +
            (if (tin.isEmpty() && tout.isEmpty()) " · токены Gemini не вернул" else " · токены ${tin.sum()} / ${tout.sum()} (у ${maxOf(tin.size, tout.size)} из ${log.size})") +
            log.first().second.let { d -> " · последний: ${d.requests} запр." + (d.known?.let { k -> ", известных $k, новых ${d.new}, по правилам ${d.byRule}, неоднозначных ${d.ambiguous}" } ?: "") +
                (if (d.trail.isNotEmpty()) " · ход: ${d.trail}" else "") })
    }
}

/** Проверка целостности: только отчёт, ничего не исправляет (решения — за владельцем) */
@Composable
private fun IntegrityBlock() {
    val base = MonetaApp.instance.prefs.baseCurrency
    var result by remember { mutableStateOf<List<com.kurmashev.moneta.data.Integrity.Issue>?>(null) }
    var busy by remember { mutableStateOf(false) }
    var open by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    Group("Проверка целостности")
    if (result == null) Line(Lvl.OK, "Проверить связи и суммы", "счета, переводы, категории, чеки ↔ операции ↔ позиции",
        if (busy) null else "Проверить") {
        busy = true
        scope.launch(kotlinx.coroutines.Dispatchers.Default) {
            val dao = MonetaApp.dao
            val r = com.kurmashev.moneta.data.Integrity.check(dao.allAccountsOnce(), dao.operationsOnce(), dao.transfersOnce(),
                dao.categoriesOnce(), dao.receiptsOnce(), base)
            result = r; busy = false
        }
    }
    result?.forEach { i ->
        val lvl = when (i.level) {
            com.kurmashev.moneta.data.Integrity.Level.ERROR -> Lvl.BAD
            com.kurmashev.moneta.data.Integrity.Level.WARN -> Lvl.WARN
            else -> Lvl.OK
        }
        Line(lvl, i.title, if (i.count == 0) "нет" else "${i.count}" + if (open == i.code) "" else " — подробнее",
            if (i.count > 0) (if (open == i.code) "Скрыть" else "Показать") else null) { open = if (open == i.code) null else i.code }
        if (open == i.code) Column(Modifier.padding(start = 22.dp)) {
            i.examples.forEach { Text(it, color = C.Dim, fontSize = 12.sp) }
            if (i.count > i.examples.size) Text("…и ещё ${i.count - i.examples.size}", color = C.Dim, fontSize = 12.sp)
            if (i.hint.isNotEmpty()) Text(i.hint, color = C.Text, fontSize = 12.sp)
        }
    }
    if (result != null) Text("Проверка ничего не меняет. Исторические записи исправляются только вручную, после проверки.",
        color = C.Dim, fontSize = 12.sp)
}

/**
 * Замечание к 1.6.7: правила из резервной копии без категории или счёта. Ничего не подставляется само —
 * владелец выбирает категорию / счёт или убирает правило из списка.
 */
@Composable
private fun RuleIssuesBlock() {
    var issues by remember { mutableStateOf(com.kurmashev.moneta.data.RuleIssues.all()) }
    if (issues.isEmpty()) return
    var open by remember { mutableStateOf(false) }
    Line(Lvl.WARN, "Правила из копии", "${issues.size} без категории или счёта — связать вручную", "Связать") { open = true }
    if (!open) return
    val cats by Store.categories.collectAsState()
    val accs by Store.accounts.collectAsState()
    val scope = rememberCoroutineScope()
    ZeniSheet({ open = false }) {
        Text("Правила из копии", color = C.Text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Text("Категория или счёт из копии не найдены. Выберите, к чему привязать правило, — сами они не подставляются.", color = C.Dim, fontSize = 12.sp)
        issues.forEach { i ->
            var menu by remember(i.id) { mutableStateOf(false) }
            Column(Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(14.dp)).background(C.Card).padding(12.dp)) {
                Text(i.text, color = C.Text, fontSize = 14.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                    Box {
                        Text(if (i.kind == "merchant") "Выбрать категорию" else "Выбрать счёт", color = C.Gold, fontSize = 13.sp,
                            modifier = Modifier.clickable { menu = true }.padding(6.dp))
                        DropdownMenu(menu, { menu = false }) {
                            if (i.kind == "merchant") cats.filter { !it.deleted && it.type == i.type }.sortedBy { fullName(it, cats) }.forEach { c ->
                                DropdownMenuItem(text = { Text(fullName(c, cats)) }, onClick = {
                                    menu = false
                                    scope.launch { com.kurmashev.moneta.data.RuleIssues.resolveMerchant(MonetaApp.dao, i, c.id); issues = com.kurmashev.moneta.data.RuleIssues.all() }
                                })
                            } else accs.filter { !it.deleted }.forEach { a ->
                                DropdownMenuItem(text = { Text(a.name) }, onClick = {
                                    menu = false
                                    scope.launch { com.kurmashev.moneta.data.RuleIssues.resolveSource(MonetaApp.dao, i, a.id); issues = com.kurmashev.moneta.data.RuleIssues.all() }
                                })
                            }
                        }
                    }
                    Text("Не нужно", color = C.Dim, fontSize = 13.sp, modifier = Modifier.clickable {
                        com.kurmashev.moneta.data.RuleIssues.remove(i.id); issues = com.kurmashev.moneta.data.RuleIssues.all()
                    }.padding(6.dp))
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

/** 1.7: итог обновления базы до v10 — показатели, целостность снимка v9, расхождения по записям, блокировка синхронизации */
@Composable
private fun MigrationBlock() {
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    val r = remember(tick) { com.kurmashev.moneta.data.MigrationGuard.latestReport(ctx) } ?: return
    val blocked = remember(tick) { com.kurmashev.moneta.data.MigrationGuard.syncBlockReason(ctx) }
    var ask by remember { mutableStateOf(false) }
    var details by remember { mutableStateOf(false) }
    val snap = when {
        r.snapshot == null -> ""
        r.snapshotCheck == "ok" -> " · копия базы v${r.toVersion - 1} сохранена на телефоне и проверена"
        else -> " · копия базы v${r.toVersion - 1} сохранена, проверка: ${r.snapshotCheck}"
    }
    if (r.diff.isEmpty()) Line(Lvl.OK, "Обновление базы до v${r.toVersion}", "все записи и показатели совпали. Проверено всего в базе, включая удалённые и закрытые: операций ${r.after["operations"]}, счетов ${r.after["accounts"]}, чеков ${r.after["receipts"]}$snap")
    else {
        Line(Lvl.BAD, "Обновление базы до v${r.toVersion}", "расходятся показатели: ${r.diff.size}$snap", "Подробнее") { details = true }
        if (blocked != null) Line(Lvl.BAD, "Синхронизация и облачная копия", "остановлены, чтобы не перезаписать облако", "Разрешить") { ask = true }
    }
    if (details) ZeniSheet({ details = false }) {
        Text("Расхождения после обновления", color = C.Text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        r.diff.forEach { k -> Text("$k: было ${r.before[k] ?: "—"}, стало ${r.after[k] ?: "—"}", color = C.Text, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp)) }
        if (r.rows.isNotEmpty()) {
            Text("Записи:", color = C.Dim, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp))
            r.rows.forEach { Text(it, color = C.Text, fontSize = 12.sp) }
        }
        Text("Данные не исправлялись. Копия базы v${r.toVersion - 1} на телефоне: ${r.snapshot ?: "нет"}.", color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(vertical = 10.dp))
    }
    if (ask) AlertDialog(onDismissRequest = { ask = false }, containerColor = C.Sheet,
        title = { Text("Разрешить синхронизацию?", color = C.Text) },
        text = { Text("Таблица и облачная копия будут обновлены текущими данными телефона. Последняя копия v${r.toVersion - 1} на Диске и копия базы v${r.toVersion - 1} на телефоне сохраняются отдельно и не перезаписываются. Разрешайте, только если проверили расхождения.", color = C.Text) },
        confirmButton = { TextButton({ com.kurmashev.moneta.data.MigrationGuard.allowSync(ctx); ask = false; tick++ }) { Text("Разрешить", color = C.Expense) } },
        dismissButton = { TextButton({ ask = false }) { Text("Отмена", color = C.Dim) } })
}

/** 1.7: что не восстановлено из копии из-за недоступных связей, и замечания проверки набора копий */
@Composable
private fun RestoreIssuesBlock() {
    val issues = remember { com.kurmashev.moneta.data.RestoreIssues.all() }
    val notes = remember { com.kurmashev.moneta.data.RestoreIssues.notes() }
    if (issues.isEmpty() && notes.isEmpty()) return
    var open by remember { mutableStateOf(false) }
    Line(if (issues.isEmpty()) Lvl.OK else Lvl.WARN, "Последнее восстановление из копии",
        if (issues.isEmpty()) "замечаний: ${notes.size}" else "не восстановлено из-за связей: ${issues.size}", "Список") { open = true }
    if (open) ZeniSheet({ open = false }) {
        Text("Последнее восстановление", color = C.Text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        notes.forEach { Text("• $it", color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp)) }
        if (issues.isNotEmpty()) Text("Не восстановлено (недоступные связи). В файле копии записи остаются:", color = C.Text, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp))
        issues.forEach { i -> Text("${com.kurmashev.moneta.data.RestoreIssues.label(i.kind)} ${i.title} — ${i.reason}", color = C.Text, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp)) }
        Spacer(Modifier.height(12.dp))
    }
}



/** Готовность ZENI: кольцо, что осталось настроить, проверки по группам и отдельно — что вы отключили сами */
@Composable
private fun ReadinessBlock(tick: Int, onFix: (StatusEngine.Target) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var checks by remember { mutableStateOf<List<StatusEngine.Check>?>(null) }
    LaunchedEffect(tick) { checks = StatusCenter.checks(ctx) }
    val list = checks
    if (list == null) {
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.Center) {
            CircularProgressIndicator(color = C.Gold, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
        }
        return
    }
    val sum = StatusEngine.summarize(list)
    fun fix(c: StatusEngine.Check) {
        if (StatusCenter.handleSystem(ctx, c.target)) return
        if (c.target == StatusEngine.Target.UPDATE) {
            scope.launch { checkUpdate(ctx, manual = true); checks = StatusCenter.checks(ctx) }
            return
        }
        onFix(c.target)
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        ReadinessRing(sum.percent)
        Spacer(Modifier.height(6.dp))
        Text(leftText(sum.left.size), color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.Medium)
        if (sum.errors > 0) Text("Требуют внимания: ${sum.errors}", color = C.Expense, fontSize = 13.sp)
        if (sum.skipped.isNotEmpty()) Text("Отключено вами: ${sum.skipped.size} — в процент не входит", color = C.Dim, fontSize = 12.sp)
    }
    StatusEngine.Group.values().forEach { g ->
        val items = list.filter { it.group == g && it.state != StatusEngine.State.OFF }
        if (items.isEmpty()) return@forEach
        Group(g.title)
        items.forEach { c -> StatusCheckRow(c, onFix = ::fix) }
    }
    if (sum.skipped.isNotEmpty()) {
        Group("Отключено вами")
        sum.skipped.forEach { c -> StatusCheckRow(c, expanded = true, onFix = ::fix) }
    }
}
