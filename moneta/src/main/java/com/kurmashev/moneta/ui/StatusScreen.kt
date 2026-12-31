package com.kurmashev.moneta.ui

import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kurmashev.moneta.MonetaApp
import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.data.StatusEngine.Group as Section
import com.kurmashev.moneta.data.StatusEngine.State
import com.kurmashev.moneta.data.StatusEngine.Target
import com.kurmashev.moneta.google.SyncWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class Lvl { OK, WARN, BAD, INFO }

private fun ago(ms: Long): String {
    if (ms <= 0) return "ещё не было"
    val m = (System.currentTimeMillis() - ms) / 60_000
    return when {
        m < 1 -> "только что"; m < 60 -> "$m мин назад"; m < 24 * 60 -> "${m / 60} ч назад"
        else -> "${m / (24 * 60)} дн назад"
    }
}

private fun dateTime(ms: Long): String =
    if (ms <= 0) "—" else java.text.SimpleDateFormat("dd.MM.yyyy HH:mm", java.util.Locale("ru")).format(java.util.Date(ms))

private fun sectionIcon(g: Section): ImageVector = when (g) {
    Section.PROFILE -> Icons.Filled.Person
    Section.GOOGLE -> Icons.Filled.Cloud
    Section.BACKUP -> Icons.Filled.Backup
    Section.AI -> Icons.Filled.DocumentScanner
    Section.BANK -> Icons.Filled.NotificationsActive
    Section.DATA -> Icons.Filled.Storage
    Section.KNOWLEDGE -> Icons.Filled.Inventory2
    Section.SECURITY -> Icons.Filled.Shield
    Section.LOOK -> Icons.Filled.Palette
    Section.APP -> Icons.Filled.SystemUpdate
}

/** Уровень результата проверки целостности для ZENI Status: худший из найденного (INFO и пустые пункты — не замечания) */
internal fun integrityResult(issues: List<Pair<String, Int>>): Pair<String, String> {
    val errors = issues.filter { it.first == "ERROR" && it.second > 0 }.sumOf { it.second }
    val warns = issues.filter { it.first == "WARN" && it.second > 0 }.sumOf { it.second }
    val level = when { errors > 0 -> "ERROR"; warns > 0 -> "WARN"; else -> "OK" }
    val summary = when {
        errors == 0 && warns == 0 -> "нарушений нет"
        else -> listOfNotNull(if (errors > 0) "ошибок $errors" else null, if (warns > 0) "замечаний $warns" else null).joinToString(", ")
    }
    return level to summary
}

/**
 * «Ещё» → «ZENI Status» (Status 2.0, ТЗ 17.12.2026, STATUS-001…005): компактный диагностический центр.
 *
 * Сверху — процент настройки и отдельно работоспособность (ошибки, предупреждения, не проверено), затем то, что требует
 * внимания. Ниже — 10 раскрываемых разделов: внутри каждого все проверки этого раздела из единого реестра [StatusEngine],
 * подробные сведения и действия. Старый список «Подробности» не дублируется: его строки перенесены в разделы.
 * Сеть — только по кнопкам (проверка Gemini, обновления, синхронизация). onFix — переходы к экранам ZENI;
 * onWizard — повторный запуск мастера с указанного шага (не главный пункт меню, а действие в разделе «Профиль»).
 */
@Composable
fun StatusScreen(onBack: () -> Unit, onFix: (Target) -> Unit = {}, onWizard: (Int) -> Unit = {}) {
    val ctx = LocalContext.current
    val prefs = MonetaApp.instance.prefs
    val scope = rememberCoroutineScope()
    val ops by Store.ops.collectAsState()
    val accounts by Store.accounts.collectAsState()
    var tick by remember { mutableIntStateOf(0) }   // обновить после возврата из настроек и после проверок
    val life = androidx.compose.ui.platform.LocalLifecycleOwner.current
    DisposableEffect(life) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, e -> if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) tick++ }
        life.lifecycle.addObserver(obs); onDispose { life.lifecycle.removeObserver(obs) }
    }
    var checks by remember { mutableStateOf<List<StatusEngine.Check>?>(null) }
    LaunchedEffect(tick) { checks = StatusCenter.checks(ctx) }
    var knCounts by remember { mutableStateOf<com.kurmashev.moneta.knowledge.KnIntegrity.Counts?>(null) }
    LaunchedEffect(Unit) {
        knCounts = try { withContext(Dispatchers.IO) {
            val db = MonetaApp.instance.db; val kn = db.kn()
            com.kurmashev.moneta.knowledge.KnIntegrity.counts(kn.productsAll(), kn.merchantsAll(), kn.rulesAll(), kn.taxaAll(),
                kn.productAliasesAll(), kn.merchantAliasesAll(), db.dao().receiptsOnce())
        } } catch (_: Exception) { null }
    }
    val open = remember { mutableStateListOf<Section>() }
    var geminiBusy by remember { mutableStateOf(false) }
    var finBusy by remember { mutableStateOf(false) }
    var knBusy by remember { mutableStateOf(false) }
    var finIssues by remember { mutableStateOf<List<Integrity.Issue>?>(null) }
    var knIssues by remember { mutableStateOf<List<com.kurmashev.moneta.knowledge.KnIntegrity.Issue>?>(null) }
    var tech by remember { mutableStateOf(false) }

    // STATUS-003: повторная проверка Gemini тем же ключом — без повторного ввода и без нового ключа
    fun runGemini() {
        val key = prefs.geminiKey
        if (key.isBlank() || geminiBusy) return
        geminiBusy = true
        scope.launch {
            val r = GeminiCheck.check(key, prefs.geminiModel)
            Setup.recordGemini(r.outcome.name, r.model, key, r.detail)
            geminiBusy = false; tick++
        }
    }
    // STATUS-004: результат проверки сохраняется с датой; без проверки карточка серая «Не проверено»
    fun runFin() {
        if (finBusy) return
        finBusy = true
        scope.launch(Dispatchers.Default) {
            val r = try {
                val dao = MonetaApp.dao
                Integrity.check(dao.allAccountsOnce(), dao.operationsOnce(), dao.transfersOnce(), dao.categoriesOnce(),
                    dao.receiptsOnce(), prefs.baseCurrency)
            } catch (_: Exception) { null }
            if (r != null) {
                val (lvl, sum) = integrityResult(r.map { it.level.name to it.count })
                Setup.recordIntegrity("fin", lvl, sum)
            }
            finIssues = r; finBusy = false; tick++
        }
    }
    fun runKn() {
        if (knBusy) return
        knBusy = true
        scope.launch(Dispatchers.IO) {
            val r = try {
                val db = MonetaApp.instance.db; val kn = db.kn()
                com.kurmashev.moneta.knowledge.KnIntegrity.check(kn.productsAll(), kn.merchantsAll(), kn.rulesAll(), kn.taxaAll(),
                    kn.productAliasesAll(), kn.merchantAliasesAll(), db.dao().categoriesOnce(), db.dao().receiptsOnce())
            } catch (_: Exception) { null }
            if (r != null) {
                val (lvl, sum) = integrityResult(r.map { it.level.name to it.count })
                Setup.recordIntegrity("kn", lvl, sum)
            }
            knIssues = r; knBusy = false; tick++
        }
    }
    fun fix(c: StatusEngine.Check) {
        when (c.target) {
            Target.GEMINI_RECHECK -> { if (Section.AI !in open) open += Section.AI; runGemini() }
            Target.INTEGRITY -> { if (Section.DATA !in open) open += Section.DATA; runFin() }
            Target.KN_INTEGRITY -> { if (Section.KNOWLEDGE !in open) open += Section.KNOWLEDGE; runKn() }
            Target.UPDATE -> scope.launch { checkUpdate(ctx, manual = true); tick++ }
            else -> if (!StatusCenter.handleSystem(ctx, c.target)) onFix(c.target)
        }
    }

    val bgAnchor = rememberBackdropAnchor()
    Column(Modifier.fillMaxSize().backdropRoot(bgAnchor)) {
        Row(Modifier.fillMaxWidth().background(C.Header).statusBarsPadding().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onBack) { Icon(Icons.Filled.ArrowBack, "Назад", tint = C.Text) }
            Text("ZENI Status", color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        }
        val scroll = rememberScrollState()
        Column(Modifier.fillMaxSize().backdropList(bgAnchor, scroll).verticalScroll(scroll).navigationBarsPadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val list = checks
            if (list == null) {
                Row(Modifier.fillMaxWidth().padding(24.dp), horizontalArrangement = Arrangement.Center) {
                    CircularProgressIndicator(color = C.Gold, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
                }
                return@Column
            }
            val sum = StatusEngine.summarize(list)

            // ---- сводка: настройка отдельно, работоспособность отдельно (STATUS-001) ----
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                ReadinessRing(sum.percent, label = "Настройка", color = ringColor(sum))
                Spacer(Modifier.height(6.dp))
                Text(leftText(sum.left.size),
                    color = if (sum.complete) C.Income else C.Text, fontSize = 16.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
                if (!Setup.finished) Text("Мастер первой настройки не завершён", color = ZC.Warn, fontSize = 13.sp)
                Spacer(Modifier.height(2.dp))
                HealthLines(sum)
            }

            // ---- в первую очередь — то, что требует внимания ----
            if (sum.attention.isNotEmpty()) {
                Group("Требует внимания")
                sum.attention.forEach { c -> StatusCheckRow(c, onFix = ::fix) }
            }

            // ---- разделы (STATUS-002): одна карточка на раздел, подробности внутри ----
            Group("Разделы")
            Section.values().forEach { g ->
                val items = list.filter { it.group == g }
                SectionCard(g, items, sectionSummary(g, items, prefs.userName, prefs.baseCurrency, ops.size, accounts.size, knCounts),
                    expanded = g in open, onToggle = { if (g in open) open.remove(g) else open.add(g) }) {
                    items.filter { it.state != State.N_A || it.value.isNotBlank() }.forEach { c ->
                        StatusCheckRow(c, expanded = c.problem, onFix = ::fix)
                    }
                    when (g) {
                        Section.PROFILE -> {
                            if (!Setup.finished) ActionRow("Продолжить настройку") { onFix(Target.WIZARD_CONTINUE) }
                            ActionRow("Пройти мастер настройки заново") { onWizard(Setup.PROFILE) }
                            Hint("Повторный проход ничего не удаляет и не сбрасывает: шаги показывают текущие настройки.")
                        }
                        Section.GOOGLE -> {
                            if (prefs.googleOn) {
                                Line(if (prefs.lastSyncOk) Lvl.INFO else Lvl.BAD, "Последняя синхронизация",
                                    "${ago(prefs.lastSync)} · ${prefs.lastSyncMessage.ifEmpty { "—" }}", "Сейчас") { SyncWorker.soon(ctx, 0) }
                            }
                            ActionRow(if (prefs.googleOn) "Настройки Google" else "Подключить Google") { onFix(Target.GOOGLE) }
                        }
                        Section.BACKUP -> {
                            if (prefs.googleOn) Line(Lvl.INFO, "Хранение копий", "30 дней + 12 недель + 12 месяцев; последняя: ${dateTime(prefs.lastBackup)}")
                            RestoreIssuesBlock()
                        }
                        Section.AI -> {
                            if (prefs.geminiKey.isNotBlank()) {
                                val res = Setup.geminiCheckFor(prefs.geminiKey)
                                Line(Lvl.INFO, "Последняя проверка", if (res.isEmpty()) "не выполнялась" else
                                    "${ago(Setup.geminiCheckAt)} · " + GeminiCheck.text(runCatching { GeminiCheck.Outcome.valueOf(res) }
                                        .getOrDefault(GeminiCheck.Outcome.UNKNOWN)).title.lowercase())
                                Line(Lvl.INFO, "Последний успешный ответ Gemini", ago(Setup.geminiOkAtFor(prefs.geminiKey)))
                                if (res.isNotEmpty() && res != GeminiCheck.Outcome.OK.name && Setup.geminiCheckDetail.isNotBlank())
                                    Line(Lvl.INFO, "Ответ Google", Setup.geminiCheckDetail)
                                ActionRow(if (geminiBusy) "Проверяю…" else "Проверить подключение", enabled = !geminiBusy) { runGemini() }
                                ActionRow("Заменить ключ") { onFix(Target.GEMINI) }
                            } else ActionRow("Подключить Gemini") { onFix(Target.GEMINI) }
                            RecognitionLogBlock()
                        }
                        Section.BANK -> ActionRow("Банки и счета") { onFix(Target.BANKS) }
                        Section.DATA -> {
                            Line(Lvl.INFO, "Записей в базе", "операций ${ops.size}, счетов ${accounts.size} — количество не подтверждает целостность")
                            ActionRow(if (finBusy) "Проверяю…" else "Проверить целостность", enabled = !finBusy) { runFin() }
                            finIssues?.let { IssueList(it.map { i -> IssueRow(i.code, i.level.name, i.title, i.count, i.examples, i.hint) }) }
                            MigrationBlock()
                            RuleIssuesBlock()
                        }
                        Section.KNOWLEDGE -> {
                            KnCountsLine(knCounts)
                            ActionRow(if (knBusy) "Проверяю…" else "Проверить базу знаний", enabled = !knBusy) { runKn() }
                            knIssues?.let { IssueList(it.map { i -> IssueRow(i.code, i.level.name, i.title, i.count, i.examples, i.hint) }) }
                        }
                        Section.SECURITY -> if (!Appearance.lockEnabled) ActionRow("Включить вход по отпечатку") { onFix(Target.SECURITY) }
                        Section.LOOK -> ActionRow("Открыть оформление") { onFix(Target.APPEARANCE) }
                        Section.APP -> ActionRow("Проверить обновления") { scope.launch { checkUpdate(ctx, manual = true); tick++ } }
                    }
                }
            }

            // ---- подробные технические сведения (по желанию) ----
            Text(if (tech) "Скрыть технические сведения" else "Технические сведения", color = C.Gold, fontSize = 14.sp,
                modifier = Modifier.padding(top = 8.dp).clip(RoundedCornerShape(8.dp)).clickable { tech = !tech }.padding(8.dp))
            if (tech) TechDetails()
            Text("Зелёный — работает, жёлтый — внимание или временный сбой, красный — требуется исправление, " +
                "серый — не проверено, отключено вами или справка. Процент показывает только настройку: временный сбой его не снижает.",
                color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

/** Свёрнутая строка раздела: первая проблема, иначе — коротко, как обстоят дела */
private fun sectionSummary(g: Section, items: List<StatusEngine.Check>, name: String, base: String, ops: Int, accounts: Int,
                           kn: com.kurmashev.moneta.knowledge.KnIntegrity.Counts?): String {
    val order = listOf(State.ERROR, State.WARN, State.UNAVAILABLE, State.NOT_SET)
    val probs = items.filter { it.problem }.sortedBy { order.indexOf(it.state) }
    if (probs.isNotEmpty()) return "${probs.first().title}: ${probs.first().state.label.lowercase()}" +
        if (probs.size > 1) " и ещё ${probs.size - 1}" else ""
    fun v(id: String) = items.firstOrNull { it.id == id }
    fun notChecked(id: String) = v(id)?.state == State.NOT_CHECKED
    return when (g) {
        Section.PROFILE -> listOf(name.ifBlank { "без имени" }, base.ifBlank { "валюта не выбрана" }).joinToString(" · ")
        Section.DATA -> "операций $ops · счетов $accounts" + if (notChecked("integrity")) " · целостность не проверена" else ""
        Section.KNOWLEDGE -> (kn?.let { "товаров ${it.products} · продавцов ${it.merchants}" } ?: "база знаний") +
            if (notChecked("kn_integrity")) " · не проверена" else ""
        Section.APP -> v("version")?.value?.ifBlank { null } ?: v("update")?.value ?: ""
        else -> {
            val main = items.firstOrNull { it.state == State.OK } ?: items.firstOrNull { it.state == State.NOT_CHECKED }
                ?: items.firstOrNull { it.state == State.OFF }
            when {
                main == null -> items.firstOrNull()?.value ?: ""
                main.state == State.OK -> main.value.ifBlank { "работает" }
                else -> "${main.title}: ${main.state.label.lowercase()}"
            }
        }
    }
}

/** Карточка раздела: иконка, название, строка состояния; по нажатию раскрывается */
@Composable
private fun SectionCard(g: Section, items: List<StatusEngine.Check>, summary: String, expanded: Boolean, onToggle: () -> Unit,
                        content: @Composable ColumnScope.() -> Unit) {
    val worst = StatusEngine.worst(items)
    val col = if (worst == null) ZC.Inactive else StatusCenter.color(worst)
    val problem = worst == State.ERROR || worst == State.WARN || worst == State.UNAVAILABLE || worst == State.NOT_SET
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Card)) {
        Row(Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(sectionIcon(g), null, tint = col, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(g.title, color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                if (summary.isNotBlank()) Text(summary, color = if (problem) col else C.Dim, fontSize = 13.sp, maxLines = 2)
            }
            Icon(if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, if (expanded) "Свернуть" else "Подробнее", tint = C.Dim)
        }
        if (expanded) Column(Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp), content = content)
    }
}

@Composable
private fun ActionRow(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    Text(text, color = if (enabled) C.Gold else C.Dim, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(enabled = enabled, onClick = onClick).padding(horizontal = 8.dp, vertical = 6.dp))
}

@Composable private fun Hint(t: String) { Text(t, color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 8.dp)) }

private data class IssueRow(val code: String, val level: String, val title: String, val count: Int, val examples: List<String>, val hint: String)

/** Список найденного проверкой целостности: только отчёт, ничего не исправляет (решения — за владельцем) */
@Composable
private fun IssueList(issues: List<IssueRow>) {
    var open by remember { mutableStateOf<String?>(null) }
    issues.forEach { i ->
        val lvl = when { i.count == 0 -> Lvl.OK; i.level == "ERROR" -> Lvl.BAD; i.level == "WARN" -> Lvl.WARN; else -> Lvl.INFO }
        Line(lvl, i.title, if (i.count == 0) "нет" else "${i.count}", if (i.count > 0) (if (open == i.code) "Скрыть" else "Показать") else null) {
            open = if (open == i.code) null else i.code
        }
        if (open == i.code) Column(Modifier.padding(start = 22.dp)) {
            i.examples.forEach { Text(it, color = C.Dim, fontSize = 12.sp) }
            if (i.count > i.examples.size) Text("…и ещё ${i.count - i.examples.size}", color = C.Dim, fontSize = 12.sp)
            if (i.hint.isNotEmpty()) Text(i.hint, color = C.Text, fontSize = 12.sp)
        }
    }
    Hint("Проверка ничего не меняет. Исторические записи исправляются только вручную, после проверки.")
}

/** Счётчики базы знаний — справка, не оценка: пустая база не ошибка, она наполняется после сохранения чеков */
@Composable
private fun KnCountsLine(c: com.kurmashev.moneta.knowledge.KnIntegrity.Counts?) {
    if (c == null) Line(Lvl.INFO, "База знаний", "считаю…")
    else if (c.empty) Line(Lvl.INFO, "База знаний", "пока пустая — товары, продавцы и правила появятся после сохранения чеков")
    else Line(Lvl.INFO, "База знаний", "товаров ${c.products}, продавцов ${c.merchants}, правил ${c.rulesActive}" +
        (if (c.rulesOff > 0) " (+${c.rulesOff} отключено)" else "") + ", групп ${c.taxa}" + (if (c.taxaUser > 0) " (ваших ${c.taxaUser})" else "") +
        ", написаний ${c.productAliases + c.merchantAliases}; позиций чеков связано с товарами ${c.itemsLinked} из ${c.itemsTotal}")
}

/** Диагностика последних распознаваний — фактические числа; токены — только если Gemini их вернул */
@Composable
private fun RecognitionLogBlock() {
    val ctx = LocalContext.current
    val log = remember { com.kurmashev.moneta.receipt.RecognitionLog.all(ctx).take(20) }
    if (log.isEmpty()) return
    val req = log.sumOf { it.second.requests }; val rt = log.sumOf { it.second.retries }
    val tin = log.mapNotNull { it.second.tokensIn }; val tout = log.mapNotNull { it.second.tokensOut }
    Line(Lvl.INFO, if (log.size == 1) "Распознавание: последний чек" else "Распознавание: последние ${log.size} ${plural(log.size, "чек", "чека", "чеков")}", "запросов к Gemini $req, повторных $rt" +
        (if (tin.isEmpty() && tout.isEmpty()) " · токены Gemini не вернул" else " · токены ${tin.sum()} / ${tout.sum()} (у ${maxOf(tin.size, tout.size)} из ${log.size})") +
        log.first().second.let { d -> " · последний: ${d.requests} запр." + (d.known?.let { k -> ", известных $k, новых ${d.new}, по правилам ${d.byRule}, неоднозначных ${d.ambiguous}" } ?: "") +
            (if (d.trail.isNotEmpty()) " · ход: ${d.trail}" else "") })
}

/** Подробные технические сведения: сырые значения для разбора проблем, без ключей и адресов таблицы */
@Composable
private fun TechDetails() {
    val ctx = LocalContext.current
    val prefs = MonetaApp.instance.prefs
    val rows = listOf(
        "Версия" to "${com.kurmashev.moneta.update.Updater.currentName(ctx)} (сборка ${com.kurmashev.moneta.update.Updater.currentCode(ctx)})",
        "База данных" to "Room v11",
        "Android" to "${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT})",
        "Мастер настройки" to Setup.flow.name + (if (Setup.skipped.isNotEmpty()) " · пропущены шаги ${Setup.skipped.sorted().joinToString(", ")}" else ""),
        "Синхронизация" to "${dateTime(prefs.lastSync)} · ${if (prefs.lastSyncOk) "успешно" else "ошибка"} · ${prefs.lastSyncMessage.ifBlank { "—" }}",
        "Резервная копия" to dateTime(prefs.lastBackup),
        "Ключ Gemini" to prefs.secretState().name,
        "Проверка Gemini" to (Setup.geminiCheckFor(prefs.geminiKey).ifBlank { "—" } + " · " + dateTime(Setup.geminiCheckAt) +
            (Setup.geminiCheckModel.takeIf { it.isNotBlank() }?.let { " · $it" } ?: "")),
        "Последнее уведомление банка" to dateTime(prefs.lastPushAt),
        "Проверка обновлений" to "${dateTime(Setup.updateCheckAt)} · ${if (Setup.updateCheckOk) "удалась" else "не удалась"}"
    )
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Card).padding(12.dp)) {
        rows.forEach { (k, v) ->
            Text(k, color = C.Dim, fontSize = 12.sp)
            Text(v, color = C.Text, fontSize = 13.sp, modifier = Modifier.padding(bottom = 6.dp))
        }
    }
}

@Composable private fun Group(t: String) {
    Text(t, color = C.Dim, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 10.dp))
}

@Composable
private fun Line(l: Lvl, title: String, value: String, action: String? = null, onAction: () -> Unit = {}) {
    val col = when (l) { Lvl.OK -> C.Income; Lvl.WARN -> C.Gold; Lvl.BAD -> C.Expense; Lvl.INFO -> ZC.Inactive }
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



