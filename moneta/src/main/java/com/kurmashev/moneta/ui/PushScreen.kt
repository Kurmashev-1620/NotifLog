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
fun PushScreen(onBack: () -> Unit) {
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

    val inbox by remember { dao.pushInbox() }.collectAsState(emptyList())
    val rules by remember { dao.sourceRules() }.collectAsState(emptyList())
    val accounts by remember { dao.accounts() }.collectAsState(emptyList())
    val cats by remember { dao.categories() }.collectAsState(emptyList())
    var editRule by remember { mutableStateOf<SourceRuleEntity?>(null) }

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
                            "Если переключатель серый («ограниченные настройки»): Настройки → Приложения → Moneta → ⋮ → " +
                                "«Разрешить ограниченные настройки», затем снова «Дать доступ». " +
                                "Также включите «Батарея → Без ограничений», чтобы запись не останавливалась.",
                            color = C.Dim, fontSize = 13.sp
                        )
                    }
                }
            }

            if (inbox.isNotEmpty()) {
                item { Text("Проверить (${inbox.size})", color = C.Text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold) }
                items(inbox, key = { it.id }) { item ->
                    InboxCard(item, accounts, cats, rules.firstOrNull { it.sourceKey == item.sourceKey },
                        onSave = { type, amount, acc, cat, remember ->
                            scope.launch { PushProcessor.confirm(dao, base, item, type, amount, acc, cat, remember) }
                        },
                        onDismiss = { ignore -> scope.launch { PushProcessor.dismiss(dao, item, ignore) } })
                }
            } else if (access) {
                item { Text("Новых уведомлений на проверку нет ✓", color = C.Dim) }
            }

            if (rules.isNotEmpty()) {
                item { Text("Источники", color = C.Text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold) }
                items(rules, key = { it.sourceKey }) { r ->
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
    onDismiss: (Boolean) -> Unit
) {
    var type by remember { mutableStateOf(item.type ?: OpType.EXPENSE) }
    var amountText by remember { mutableStateOf(money(item.amount).replace(" ", "")) }
    var account by remember(accounts) {
        mutableStateOf(
            accounts.firstOrNull { it.id == rule?.accountId }
                ?: accounts.filter { it.currency == item.currency }.singleOrNull()
        )
    }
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
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("Расход", type == OpType.EXPENSE) { type = OpType.EXPENSE }
            Chip("Доход", type == OpType.INCOME) { type = OpType.INCOME }
            Spacer(Modifier.weight(1f))
            BasicField(amountText, { amountText = it }, "сумма", Modifier.width(120.dp))
            Text(symbol(item.currency.ifEmpty { account?.currency ?: "" }), color = C.Text)
        }
        Spacer(Modifier.height(8.dp))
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
