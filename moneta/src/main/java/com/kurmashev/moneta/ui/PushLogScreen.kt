package com.kurmashev.moneta.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kurmashev.moneta.MonetaApp
import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.push.PushProcessor
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/*
 * BANK-002: журнал банковских уведомлений.
 * Список по дням, поиск и фильтры; карточка уведомления со всеми полями, связанными записями и повторным распознаванием.
 * Сохраняются только финансовые уведомления, признанные парсером, начиная с версии с журналом — старые не восстанавливаются.
 */

/** Статус для показа: «связанная операция удалена», если все связанные записи удалены */
internal fun shownStatus(l: PushLogEntity, links: List<PushLinkEntity>, liveIds: Set<String>): Int =
    if ((l.status == PushStatus.AUTO || l.status == PushStatus.MANUAL) && links.isNotEmpty() && links.none { it.refId in liveIds })
        PushStatus.OP_DELETED else l.status

private fun statusColor(s: Int): Color = when (s) {
    PushStatus.AUTO, PushStatus.MANUAL -> C.Mint
    PushStatus.REVIEW -> C.Gold
    PushStatus.ERROR -> C.Expense
    else -> C.Dim
}

private fun statusIcon(s: Int): ImageVector = when (s) {
    PushStatus.AUTO -> Icons.Filled.CheckCircle
    PushStatus.MANUAL -> Icons.Filled.Done
    PushStatus.REVIEW -> Icons.Filled.Schedule
    PushStatus.ERROR -> Icons.Filled.ErrorOutline
    PushStatus.DUPLICATE -> Icons.Filled.ContentCopy
    PushStatus.REJECTED -> Icons.Filled.Block
    else -> Icons.Filled.DeleteOutline
}

private val PERIODS = listOf("7" to "7 дней", "30" to "30 дней", "90" to "3 месяца")

@Composable
fun PushLogScreen(onBack: () -> Unit, onOpen: (String) -> Unit) {
    val dao = MonetaApp.dao
    val logs by remember { dao.pushLog() }.collectAsState(emptyList())
    val links by remember { dao.pushLinks() }.collectAsState(emptyList())
    val ops by Store.ops.collectAsState()
    val transfers by Store.transfers.collectAsState()
    val accounts by Store.accounts.collectAsState()

    var query by rememberSaveable { mutableStateOf("") }
    var status by rememberSaveable { mutableStateOf<Int?>(null) }
    var period by rememberSaveable { mutableStateOf<String?>(null) }
    var account by rememberSaveable { mutableStateOf<String?>(null) }
    var bank by rememberSaveable { mutableStateOf<String?>(null) }

    val liveIds = remember(ops, transfers) { (ops.map { it.id } + transfers.map { it.id }).toSet() }
    val byLog = remember(links) { links.groupBy { it.logId } }
    val shown = remember(logs, byLog, liveIds) { logs.associate { it.id to shownStatus(it, byLog[it.id].orEmpty(), liveIds) } }
    val banks = remember(logs) { logs.map { it.app }.distinct().sorted() }

    val list = remember(logs, shown, query, status, period, account, bank) {
        val q = query.trim().lowercase()
        val from = period?.toIntOrNull()?.let { System.currentTimeMillis() - it * 86_400_000L } ?: 0L
        logs.filter { l ->
            (status == null || shown[l.id] == status) && l.postedAt >= from &&
                (account == null || l.accountId == account || l.toAccountId == account) &&
                (bank == null || l.app == bank) &&
                (q.isEmpty() || "${l.title} ${l.text} ${l.merchant} ${l.app}".lowercase().contains(q) ||
                    l.amount?.let { a -> money(a).replace(" ", "").contains(q.replace(" ", "")) } == true)
        }
    }

    Column(Modifier.fillMaxSize().background(C.Bg)) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                .background(C.Header).statusBarsPadding().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onBack) { Icon(Icons.Filled.ArrowBack, "Назад", tint = C.Text) }
            Text("Журнал уведомлений", color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        }
        Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BasicField(query, { query = it }, "Поиск: банк, магазин, сумма, текст", Modifier.fillMaxWidth())
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("Все", status == null) { status = null }
                listOf(PushStatus.AUTO, PushStatus.MANUAL, PushStatus.REVIEW, PushStatus.ERROR, PushStatus.DUPLICATE,
                    PushStatus.REJECTED, PushStatus.OP_DELETED).forEach { s ->
                    Chip(PushStatus.label(s), status == s) { status = if (status == s) null else s }
                }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterMenu("Период", PERIODS.firstOrNull { it.first == period }?.second, PERIODS) { period = it }
                FilterMenu("Счёт", accounts.firstOrNull { it.id == account }?.name, accounts.map { it.id to it.name }) { account = it }
                if (banks.size > 1) FilterMenu("Банк", bank, banks.map { it to it }) { bank = it }
            }
        }

        val days = remember(list) { list.groupBy { startOfDay(it.postedAt) }.toList() }
        if (logs.isEmpty()) {
            Text(
                "Пока пусто. Сюда попадают финансовые уведомления банков, которые придут после этого обновления: " +
                    "что пришло, как распознано и что записано. Одноразовые коды и прочие уведомления не сохраняются.",
                color = C.Dim, fontSize = 14.sp, modifier = Modifier.padding(16.dp)
            )
        } else if (list.isEmpty()) {
            Text("Ничего не найдено", color = C.Dim, modifier = Modifier.padding(16.dp))
        } else LazyColumn(contentPadding = listPadding(16.dp, 0.dp, 16.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            days.forEach { (day, dayLogs) ->
                item(key = "d$day") {
                    Text(dayTitle(day), color = C.Dim, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp))
                }
                items(dayLogs, key = { it.id }) { l -> LogRow(l, shown[l.id] ?: l.status, accounts) { onOpen(l.id) } }
            }
        }
    }
}

@Composable
private fun LogRow(l: PushLogEntity, st: Int, accounts: List<AccountEntity>, onClick: () -> Unit) {
    val time = remember(l.postedAt) { SimpleDateFormat("HH:mm", Locale("ru")).format(Date(l.postedAt)) }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Card).clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(statusIcon(st), PushStatus.label(st), tint = statusColor(st), modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(l.merchant.ifBlank { l.title.ifBlank { l.app } }, color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            val acc = accounts.firstOrNull { it.id == l.accountId }?.name
            Text(listOfNotNull(time, l.app, acc, PushStatus.label(st)).joinToString(" · "), color = C.Dim, fontSize = 12.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        l.amount?.let { a ->
            Spacer(Modifier.width(8.dp))
            Text(money(a, l.currency), color = if (l.type == OpType.INCOME) C.Income else C.Text, fontSize = 15.sp, style = Tnum)
        }
    }
}

/** Карточка уведомления */
@Composable
fun PushLogCardScreen(id: String, onBack: () -> Unit, onOp: (String) -> Unit, onTransfer: (String) -> Unit) {
    val ctx = LocalContext.current
    val dao = MonetaApp.dao
    val scope = rememberCoroutineScope()
    val log by remember(id) { dao.logFlow(id) }.collectAsState(null)
    val allLinks by remember { dao.pushLinks() }.collectAsState(emptyList())
    val links = remember(allLinks, id) { allLinks.filter { it.logId == id } }
    val ops by Store.ops.collectAsState()
    val transfers by Store.transfers.collectAsState()
    val accounts by Store.accounts.collectAsState()
    val cats by Store.categories.collectAsState()
    val trips by Store.trips.collectAsState()
    var reparsed by remember { mutableStateOf<PushProcessor.Reparsed?>(null) }
    var reparseDone by remember { mutableStateOf(false) }
    var askFix by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(C.Bg)) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                .background(C.Header).statusBarsPadding().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onBack) { Icon(Icons.Filled.ArrowBack, "Назад", tint = C.Text) }
            Text("Уведомление", color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        }
        val l = log
        if (l == null) {
            Text("Запись не найдена", color = C.Dim, modifier = Modifier.padding(16.dp))
        } else {
        val liveIds = remember(ops, transfers) { (ops.map { it.id } + transfers.map { it.id }).toSet() }
        val st = shownStatus(l, links, liveIds)
        val accName = { aid: String? -> aid?.let { a -> accounts.firstOrNull { it.id == a }?.name ?: "счёт удалён" } }
        val fmt = remember { SimpleDateFormat("d MMMM yyyy, HH:mm:ss", Locale("ru")) }

        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // ---- Статус ----
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Card).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Icon(statusIcon(st), null, tint = statusColor(st))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(PushStatus.label(st), color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    if (l.reason.isNotBlank()) Text(l.reason, color = C.Dim, fontSize = 13.sp)
                }
            }

            // ---- Оригинальный текст ----
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Card).padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(l.app, color = C.Dim, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    IconButton({
                        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("Уведомление", listOf(l.title, l.text).filter { it.isNotBlank() }.joinToString("\n")))
                        Toast.makeText(ctx, "Текст скопирован", Toast.LENGTH_SHORT).show()
                    }) { Icon(Icons.Filled.ContentCopy, "Копировать текст", tint = C.Dim) }
                }
                if (l.title.isNotBlank()) Text(l.title, color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                Text(l.text, color = C.Text, fontSize = 15.sp)
            }

            // ---- Распознанные поля ----
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Card).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Field("Пришло", fmt.format(Date(l.postedAt)))
                Field("Обработано", fmt.format(Date(l.processedAt)))
                Field("Приложение", "${l.app} (${l.pkg})")
                Field("Тип", when (l.type) { OpType.EXPENSE -> "Расход"; OpType.INCOME -> "Доход"; else -> "—" } +
                    kindLabel(l.kind)?.let { " · $it" }.orEmpty())
                l.amount?.let { Field("Сумма", money(it, l.currency)) }
                l.origAmount?.let { Field("Исходная сумма", money(it, l.origCurrency)) }
                l.rate?.let { Field("Курс банка", String.format(Locale("ru"), "%.4f", it)) }
                l.fee?.let { Field("Комиссия", money(it, l.currency)) }
                l.balance?.let { Field("Остаток", money(it, "")) }
                if (l.merchant.isNotBlank()) Field("Магазин / отправитель", l.merchant)
                accName(l.accountId)?.let { Field(if (l.toAccountId != null) "Со счёта" else "Счёт", it) }
                accName(l.toAccountId)?.let { Field("На счёт", it) }
                l.categoryId?.let { c -> Field("Категория", cats.firstOrNull { it.id == c }?.name ?: "—") }
                l.tripId?.let { t -> Field("Поездка", trips.firstOrNull { it.id == t }?.name ?: "—") }
                if (l.rules.isNotBlank()) Field("Правила", l.rules)
                Field("Версия парсера", l.parser.toString())
            }

            // ---- Связанные записи ----
            if (links.isNotEmpty()) {
                Text("Записано", color = C.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                links.forEach { k ->
                    val op = ops.firstOrNull { it.id == k.refId }
                    val tr = transfers.firstOrNull { it.id == k.refId }
                    val title = when {
                        op != null -> (cats.firstOrNull { it.id == op.categoryId }?.name ?: "Операция") +
                            (if (op.comment.isNotBlank()) " · ${op.comment}" else "")
                        tr != null -> "Перевод: ${accName(tr.fromAccountId)} → ${accName(tr.toAccountId)}"
                        else -> if (k.kind == PushLinkEntity.TRANSFER) "Перевод удалён" else "Операция удалена"
                    }
                    val sum = op?.let { money(it.amount, it.currency) } ?: tr?.let { money(it.fromAmount, accounts.firstOrNull { a -> a.id == it.fromAccountId }?.currency ?: "") }
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Card)
                            .then(if (op != null || tr != null) Modifier.clickable { if (op != null) onOp(op.id) else onTransfer(tr!!.id) } else Modifier)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(if (k.kind == PushLinkEntity.TRANSFER) Icons.Filled.SwapHoriz else Icons.Filled.Receipt, null,
                            tint = if (op != null || tr != null) C.Gold else C.Dim)
                        Spacer(Modifier.width(10.dp))
                        Text(title, color = if (op != null || tr != null) C.Text else C.Dim, fontSize = 15.sp, modifier = Modifier.weight(1f),
                            maxLines = 2, overflow = TextOverflow.Ellipsis)
                        sum?.let { Text(it, color = C.Text, fontSize = 14.sp, style = Tnum) }
                        if (op != null || tr != null) Icon(Icons.Filled.ChevronRight, "Открыть", tint = C.Dim)
                    }
                }
            }

            // ---- Принято за дубликат или отказ, а это отдельная операция: отправить во «Входящие» ----
            if (l.inboxId == null && (l.status == PushStatus.DUPLICATE || l.status == PushStatus.REJECTED)) OutlinedButton({
                scope.launch {
                    val ok = PushProcessor.reviewAgain(dao, l)
                    Toast.makeText(ctx, if (ok) "Отправлено на проверку: «Уведомления банков» → «Проверить»" else "Не удалось распознать уведомление", Toast.LENGTH_LONG).show()
                }
            }, Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) { Text("Это отдельная операция — на проверку") }

            // ---- Распознать заново ----
            OutlinedButton({
                scope.launch { reparsed = PushProcessor.reparseLog(dao, l); reparseDone = true }
            }, Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                Icon(Icons.Filled.Refresh, null); Spacer(Modifier.width(8.dp)); Text("Распознать заново")
            }
            if (reparseDone) {
                val r = reparsed
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Card).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (r == null) {
                        Text("Текущий парсер не считает это уведомление финансовым", color = C.Dim, fontSize = 14.sp)
                    } else {
                        Text("Было → стало", color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Compare("Сумма", l.amount?.let { money(it, l.currency) }, money(r.parsed.amount, r.parsed.currency))
                        Compare("Исходная сумма", l.origAmount?.let { money(it, l.origCurrency) }, r.parsed.origAmount?.let { money(it, r.parsed.origCurrency) })
                        Compare("Магазин", l.merchant.ifBlank { null }, r.parsed.merchant.ifBlank { null })
                        Compare("Счёт", accName(l.accountId), accName(r.accountId))
                        Compare("На счёт", accName(l.toAccountId), accName(r.toAccountId))
                        Text("Решение сейчас: ${r.decision}", color = C.Dim, fontSize = 13.sp)
                        Text("Ничего не записано и не изменено.", color = C.Dim, fontSize = 13.sp)
                        // «Исправить операцию» — только одна живая связанная операция в той же валюте и другая сумма
                        val op = links.filter { it.kind == PushLinkEntity.OP }.mapNotNull { k -> ops.firstOrNull { it.id == k.refId } }.singleOrNull()
                        if (op != null && op.currency == r.parsed.currency && kotlin.math.abs(op.amount - PushProcessor.reparsedAmount(op, r.parsed)) > 0.009) {
                            Spacer(Modifier.height(6.dp))
                            Button({ askFix = true }, Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) { Text("Исправить операцию") }
                            if (askFix) AlertDialog(
                                onDismissRequest = { askFix = false },
                                title = { Text("Исправить сумму операции?") },
                                text = { Text("Сумма операции изменится с ${money(op.amount, op.currency)} на ${money(PushProcessor.reparsedAmount(op, r.parsed), r.parsed.currency)}. " +
                                    "Новая операция не создаётся.") },
                                confirmButton = { TextButton({
                                    askFix = false
                                    scope.launch { PushProcessor.applyReparse(dao, l, op, r); reparsed = null; reparseDone = false }
                                }) { Text("Исправить") } },
                                dismissButton = { TextButton({ askFix = false }) { Text("Отмена") } }
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

private fun kindLabel(k: String): String? = when (k) {
    "WITHDRAWAL" -> "снятие наличных"
    "REFUND" -> "возврат"
    "CASHBACK" -> "кешбэк"
    "FEE" -> "комиссия"
    else -> null
}

@Composable
private fun Field(label: String, value: String) {
    Row {
        Text(label, color = C.Dim, fontSize = 13.sp, modifier = Modifier.width(130.dp))
        Text(value, color = C.Text, fontSize = 14.sp, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun Compare(label: String, old: String?, new: String?) {
    if (old == null && new == null) return
    val same = old == new
    Row {
        Text(label, color = C.Dim, fontSize = 13.sp, modifier = Modifier.width(110.dp))
        Text(if (same) (new ?: "—") else "${old ?: "—"} → ${new ?: "—"}",
            color = if (same) C.Text else C.Gold, fontSize = 14.sp, fontWeight = if (same) FontWeight.Normal else FontWeight.SemiBold,
            modifier = Modifier.weight(1f))
    }
}

/** Строка «Из уведомления банка» на экране операции и перевода */
@Composable
fun PushLogLink(l: PushLogEntity, onClick: () -> Unit) {
    Spacer(Modifier.height(8.dp))
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Card).clickable(onClick = onClick)
        .padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.NotificationsActive, null, tint = C.Gold)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text("Из уведомления банка", color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1)
            Text(l.app + (l.amount?.let { " · " + money(it, l.currency) } ?: ""), color = C.Dim, fontSize = 12.sp, maxLines = 1,
                overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.Filled.ChevronRight, "Открыть уведомление", tint = C.Dim)
    }
}
