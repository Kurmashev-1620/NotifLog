package com.kurmashev.moneta.ui

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalLifecycleOwner
import com.kurmashev.moneta.MonetaApp
import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.push.PushProcessor
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun hasPushAccess(ctx: Context): Boolean =
    Settings.Secure.getString(ctx.contentResolver, "enabled_notification_listeners")?.contains(ctx.packageName) == true

/** Ещё → Пуш-уведомления банков: доступ, «Входящие» на проверку, источники */
@Composable
fun PushScreen(onBack: () -> Unit, onJournal: () -> Unit = {}) {
    val ctx = LocalContext.current
    val dao = MonetaApp.dao
    val base = MonetaApp.instance.prefs.baseCurrency
    val scope = rememberCoroutineScope()

    // Обновляем статус доступа, когда пользователь возвращается из настроек
    var access by remember { mutableStateOf(hasPushAccess(ctx)) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, e ->
            if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) access = hasPushAccess(ctx)
        }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs) }
    }

    // BANK-001: ждущие проверки уведомления в другой валюте — разобрать заново новым парсером (операций не создаёт)
    LaunchedEffect(Unit) { com.kurmashev.moneta.push.PushProcessor.reparsePending(dao) }
    val inbox by remember { dao.pushInbox() }.collectAsState(emptyList())
    val rules by remember { dao.sourceRules() }.collectAsState(emptyList())
    val accounts by Store.accounts.collectAsState()
    val cats by Store.categories.collectAsState()
    var editRule by remember { mutableStateOf<SourceRuleEntity?>(null) }
    var showSources by remember { mutableStateOf(false) }
    val logCount by remember { dao.pushLogCount() }.collectAsState(0)

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                .background(C.Header).statusBarsPadding().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onBack) { Icon(Icons.Filled.ArrowBack, "Назад", tint = C.Text) }
            Text("Уведомления банков", color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        }

        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Card).padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (access) Icons.Filled.CheckCircle else Icons.Filled.NotificationsOff, null,
                            tint = if (access) C.Mint else C.Expense)
                        Spacer(Modifier.width(10.dp))
                        Text(if (access) "Записываю траты и доходы из уведомлений" else "Нет доступа к уведомлениям",
                            color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Приложение читает уведомления банков и SMS, находит в них сумму и записывает операцию. " +
                            "Все остальные уведомления сразу забываются — никуда не сохраняются и не отправляются.",
                        color = C.Dim, fontSize = 14.sp
                    )
                    if (!access) {
                        Spacer(Modifier.height(10.dp))
                        Button({ ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) },
                            Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) { Text("Дать доступ") }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Если переключатель серый («ограниченные настройки»): Настройки → Приложения → ZENI → ⋮ → " +
                                "«Разрешить ограниченные настройки», затем снова «Дать доступ». " +
                                "Также включите «Батарея → Без ограничений», чтобы запись не останавливалась.",
                            color = C.Dim, fontSize = 13.sp
                        )
                    }
                }
            }

            // BANK-002: журнал — что пришло, как распознано и что записано
            item {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Card).clickable(onClick = onJournal).padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.History, null, tint = C.Gold)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Журнал уведомлений", color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text(if (logCount > 0) "Записей: $logCount" else "Банковские уведомления и что из них записано",
                            color = C.Dim, fontSize = 13.sp)
                    }
                    Icon(Icons.Filled.ChevronRight, "Открыть журнал", tint = C.Dim)
                }
            }

            if (inbox.isNotEmpty()) {
                item { Text("Проверить (${inbox.size})", color = C.Text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold) }
                items(inbox, key = { it.id }) { item ->
                    InboxCard(item, accounts, cats, rules.firstOrNull { it.sourceKey == item.sourceKey },
                        onSave = { type, amount, acc, cat, remember ->
                            scope.launch { PushProcessor.confirm(dao, base, item, type, amount, acc, cat, remember) }
                        },
                        onTransfer = { from, to, fa, ta -> scope.launch { PushProcessor.confirmTransfer(dao, item, from, to, fa, ta) } },
                        onDismiss = { ignore -> scope.launch { PushProcessor.dismiss(dao, item, ignore) } })
                }
            } else if (access) {
                item { Text("Новых уведомлений на проверку нет ✓", color = C.Dim) }
            }

            if (rules.isNotEmpty()) {
                item {
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { showSources = !showSources }.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Text("Источники (${rules.size})", color = C.Text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Icon(if (showSources) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, if (showSources) "Свернуть" else "Показать", tint = C.Dim)
                    }
                }
                if (showSources) items(rules, key = { it.sourceKey }) { r ->
                    val acc = accounts.firstOrNull { it.id == r.accountId }
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Card)
                            .clickable { editRule = r }.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(if (r.trust < 0) Icons.Filled.Block else Icons.Filled.NotificationsActive, null,
                            tint = if (r.trust < 0) C.Dim else C.Mint)
                        Spacer(Modifier.width(10.dp))
                        Text(r.name, color = C.Text, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(if (r.trust < 0) "игнорируется" else "→ ${acc?.name ?: "счёт не выбран"}", color = C.Dim, fontSize = 13.sp)
                    }
                }
            }
        }
    }

    editRule?.let { r ->
        AlertDialog(
            onDismissRequest = { editRule = null }, containerColor = C.Card,
            title = { Text(r.name, color = C.Text) },
            text = {
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    item { Text("Записывать на счёт:", color = C.Dim) }
                    items(accounts) { a ->
                        Text("${a.name} · ${symbol(a.currency)}", color = if (a.id == r.accountId) C.Gold else C.Text,
                            modifier = Modifier.fillMaxWidth().clickable {
                                scope.launch { dao.upsertSourceRule(r.copy(accountId = a.id, trust = 1)) }; editRule = null
                            }.padding(10.dp))
                    }
                }
            },
            confirmButton = {
                TextButton({ scope.launch { dao.deleteSourceRule(r.sourceKey) }; editRule = null }) {
                    Text(if (r.trust < 0) "Снова читать" else "Забыть", color = C.Expense)
                }
            },
            dismissButton = { TextButton({ editRule = null }) { Text("Закрыть", color = C.Dim) } }
        )
    }
}

@Composable
private fun InboxCard(
    item: PushItemEntity, accounts: List<AccountEntity>, cats: List<CategoryEntity>, rule: SourceRuleEntity?,
    onSave: (String, Double, AccountEntity, CategoryEntity, Boolean) -> Unit,
    onTransfer: (AccountEntity, AccountEntity, Double, Double) -> Unit,
    onDismiss: (Boolean) -> Unit
) {
    val TRANSFER = "TRANSFER"
    // Перевод между своими: оба счёта нашлись в тексте — сразу предлагаем перевод
    var type by remember { mutableStateOf(if (item.toAccountId != null) TRANSFER else item.type ?: OpType.EXPENSE) }
    var amountText by remember { mutableStateOf(money(item.amount).replace(" ", "")) }
    var account by remember(accounts) {
        mutableStateOf(
            accounts.firstOrNull { it.id == item.accountId }        // счёт, найденный по тексту уведомления
                ?: accounts.firstOrNull { it.id == rule?.accountId }
                ?: accounts.filter { it.currency == item.currency }.singleOrNull()
        )
    }
    var other by remember(accounts) { mutableStateOf(accounts.firstOrNull { it.id == item.toAccountId }) }
    var otherAmountText by remember { mutableStateOf("") }
    var otherMenu by remember { mutableStateOf(false) }
    val guess = remember(type, cats) {
        PushProcessor.pickCategory(cats, type, PushProcessor.guessKey("${item.title} ${item.text} ${item.merchant}", type))
    }
    var category by remember(type, cats) { mutableStateOf(guess) }
    var rememberAcc by remember { mutableStateOf(true) }
    var accMenu by remember { mutableStateOf(false) }
    var catMenu by remember { mutableStateOf(false) }
    var dismissMenu by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Card).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(item.app, color = C.Mint, fontSize = 13.sp, modifier = Modifier.weight(1f))
            Text(SimpleDateFormat("dd.MM HH:mm", Locale.getDefault()).format(Date(item.time)), color = C.Dim, fontSize = 12.sp)
        }
        Text(listOf(item.title, item.text).filter { it.isNotBlank() }.joinToString(" — "),
            color = C.Text, fontSize = 14.sp, maxLines = 4, overflow = TextOverflow.Ellipsis)
        if (item.reason.isNotBlank()) Text(item.reason, color = C.Gold, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
        Text("В баланс не входит, пока вы не подтвердите", color = C.Dim, fontSize = 12.sp)
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Chip("Расход", type == OpType.EXPENSE) { type = OpType.EXPENSE }
            Chip("Доход", type == OpType.INCOME) { type = OpType.INCOME }
            Chip("Перевод", type == TRANSFER) { type = TRANSFER }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicField(amountText, { amountText = it }, "сумма", Modifier.weight(1f))
            Text(" " + symbol(item.currency.ifEmpty { account?.currency ?: "" }), color = C.Text)
        }
        Spacer(Modifier.height(8.dp))
        if (type == TRANSFER) {
            // Направление: расход по уведомлению — со счёта account на other; доход — с other на account
            val incoming = item.type == OpType.INCOME
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    OutlinedButton({ accMenu = true }, Modifier.fillMaxWidth()) {
                        Text((if (incoming) "На: " else "С: ") + (account?.name ?: "?"), color = if (account == null) C.Gold else C.Text, maxLines = 1)
                    }
                    DropdownMenu(accMenu, { accMenu = false }) {
                        accounts.forEach { a -> DropdownMenuItem(text = { Text("${a.name} · ${symbol(a.currency)}") }, onClick = { account = a; accMenu = false }) }
                    }
                }
                Box(Modifier.weight(1f)) {
                    OutlinedButton({ otherMenu = true }, Modifier.fillMaxWidth()) {
                        Text((if (incoming) "С: " else "На: ") + (other?.name ?: "?"), color = if (other == null) C.Gold else C.Text, maxLines = 1)
                    }
                    DropdownMenu(otherMenu, { otherMenu = false }) {
                        accounts.filter { it.id != account?.id }.forEach { a ->
                            DropdownMenuItem(text = { Text("${a.name} · ${symbol(a.currency)}") }, onClick = { other = a; otherMenu = false })
                        }
                    }
                }
            }
            val a0 = account; val o0 = other
            if (a0 != null && o0 != null && a0.currency != o0.currency) Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                BasicField(otherAmountText, { otherAmountText = it }, "сколько пришло на «${(if (incoming) a0 else o0).name}»", Modifier.weight(1f))
                Text(" " + symbol((if (incoming) a0 else o0).currency), color = C.Text)
            }
            Row(Modifier.padding(top = 8.dp)) {
                Box {
                    TextButton({ dismissMenu = true }) { Text("Не финансовое", color = C.Dim) }
                    DropdownMenu(dismissMenu, { dismissMenu = false }) {
                        DropdownMenuItem(text = { Text("Только это уведомление") }, onClick = { dismissMenu = false; onDismiss(false) })
                        DropdownMenuItem(text = { Text("Больше не читать «${item.app}»") }, onClick = { dismissMenu = false; onDismiss(true) })
                    }
                }
                Spacer(Modifier.weight(1f))
                Button(onClick = {
                    val acc = account ?: return@Button; val oth = other ?: return@Button
                    val (from, to) = if (incoming) oth to acc else acc to oth
                    val amt = evalExpr(amountText) ?: return@Button
                    val second = if (from.currency == to.currency) amt else evalExpr(otherAmountText) ?: return@Button
                    // сумма из уведомления — со стороны того счёта, о котором уведомление
                    val (fromAmt, toAmt) = if (incoming) second to amt else amt to second
                    if (fromAmt > 0 && toAmt > 0) onTransfer(from, to, fromAmt, toAmt)
                }, enabled = account != null && other != null, shape = RoundedCornerShape(12.dp)) { Text("Записать перевод") }
            }
            return@Column
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) {
                OutlinedButton({ accMenu = true }, Modifier.fillMaxWidth()) {
                    Text(account?.name ?: "Счёт?", color = if (account == null) C.Gold else C.Text, maxLines = 1)
                }
                DropdownMenu(accMenu, { accMenu = false }) {
                    accounts.forEach { a ->
                        DropdownMenuItem(text = { Text("${a.name} · ${symbol(a.currency)}") }, onClick = { account = a; accMenu = false })
                    }
                }
            }
            Box(Modifier.weight(1f)) {
                OutlinedButton({ catMenu = true }, Modifier.fillMaxWidth()) {
                    Text(category?.name ?: "Категория?", color = if (category == null) C.Gold else C.Text, maxLines = 1)
                }
                DropdownMenu(catMenu, { catMenu = false }) {
                    cats.filter { it.type == type }.forEach { c ->
                        DropdownMenuItem(text = { Text(c.name) }, onClick = { category = c; catMenu = false })
                    }
                }
            }
        }
        if (rule?.accountId == null) Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(rememberAcc, { rememberAcc = it })
            Text("Дальше записывать «${item.app}» на этот счёт сами", color = C.Dim, fontSize = 13.sp)
        }
        Row {
            Box {
                TextButton({ dismissMenu = true }) { Text("Не финансовое", color = C.Dim) }
                DropdownMenu(dismissMenu, { dismissMenu = false }) {
                    DropdownMenuItem(text = { Text("Только это уведомление") }, onClick = { dismissMenu = false; onDismiss(false) })
                    DropdownMenuItem(text = { Text("Больше не читать «${item.app}»") }, onClick = { dismissMenu = false; onDismiss(true) })
                }
            }
            Spacer(Modifier.weight(1f))
            Button(
                onClick = {
                    val a = evalExpr(amountText)
                    val acc = account; val cat = category
                    if (a != null && a > 0 && acc != null && cat != null) onSave(type, a, acc, cat, rememberAcc && rule?.accountId == null)
                },
                enabled = account != null && category != null,
                shape = RoundedCornerShape(12.dp)
            ) { Text("Записать") }
        }
    }
}
