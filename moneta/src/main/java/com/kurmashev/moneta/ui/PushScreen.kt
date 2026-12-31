package com.kurmashev.moneta.ui

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
import com.kurmashev.moneta.push.PushRouting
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
    val routes by remember { dao.routes() }.collectAsState(emptyList())
    val accounts by Store.accounts.collectAsState()
    val cats by Store.categories.collectAsState()
    var editRule by remember { mutableStateOf<SourceRuleEntity?>(null) }
    var showSources by remember { mutableStateOf(false) }
    val logCount by remember { dao.pushLogCount() }.collectAsState(0)
    var askRate by remember { mutableStateOf<RateAsk?>(null) }
    askRate?.let { a -> RateAskDialog(a) { askRate = null } }

    Column(Modifier.fillMaxSize().imePadding()) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                .background(C.Header).statusBarsPadding().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onBack) { Icon(Icons.Filled.ArrowBack, "Назад", tint = C.Text) }
            Text("Уведомления банков", color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        }

        LazyColumn(contentPadding = listPadding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                    // нет курса — спросить и повторить то же действие с введённым; пока не введён, ничего не записано.
                    // Все суммы из карточки уже в валюте счёта (amountCurrency), см. PushRouting.accountAmount
                    fun run(cur: String, act: suspend (Double?) -> PushProcessor.Confirm) { scope.launch {
                        if (act(null) == PushProcessor.Confirm.NO_RATE) askRate = RateAsk(cur, base) { r -> scope.launch { act(r) } }
                    } }
                    InboxCard(item, accounts, cats, rules.firstOrNull { it.sourceKey == item.sourceKey }, routes,
                        onSave = { type, amount, acc, cat, remember, trip, fee -> run(acc.currency) { r ->
                            PushProcessor.confirm(dao, base, item, type, amount, acc, cat, remember, trip, acc.currency, fee, r) } },
                        onTransfer = { from, to, fa, ta, fee -> run(from.currency) { r ->
                            PushProcessor.confirmTransfer(dao, item, from, to, fa, ta, fee, manualRate = r,
                                amountCurrency = (if (item.type == OpType.INCOME) to else from).currency) } },
                        onCash = { acc, a -> run(acc.currency) { PushProcessor.confirmCashDeposit(dao, item, acc, a, acc.currency) } },
                        onRefund = { a, acc, cat, trip -> run(acc.currency) { r ->
                            PushProcessor.confirmRefund(dao, base, item, a, acc, cat, trip, acc.currency, r) } },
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
            onDismissRequest = { editRule = null }, containerColor = C.Sheet,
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

/** Курс по фактическим суммам: «1 ₽ = 0,5 ₸» (без рыночного курса) */
internal fun rateText(fromAmt: Double, fromCur: String, toAmt: Double, toCur: String): String {
    fun f(v: Double) = String.format(Locale("ru"), "%.4f", v).trimEnd('0').trimEnd(',', '.')
    val r = toAmt / fromAmt
    return if (r >= 1) "1 ${symbol(fromCur)} = ${f(r)} ${symbol(toCur)}" else "1 ${symbol(toCur)} = ${f(1 / r)} ${symbol(fromCur)}"
}

@Composable
private fun InboxCard(
    item: PushItemEntity, accounts: List<AccountEntity>, cats: List<CategoryEntity>, rule: SourceRuleEntity?,
    routes: List<TransferRouteEntity>,
    onSave: (String, Double, AccountEntity, CategoryEntity, Boolean, PushProcessor.TripChoice, Double) -> Unit,
    onTransfer: (AccountEntity, AccountEntity, Double, Double, Double) -> Unit,
    onCash: (AccountEntity, Double) -> Unit,
    onRefund: (Double, AccountEntity, CategoryEntity, PushProcessor.TripChoice) -> Unit,
    onDismiss: (Boolean) -> Unit
) {
    val TRANSFER = "TRANSFER"; val CASH = "CASH"; val REFUND = "REFUND"
    val incoming = item.type == OpType.INCOME
    // BANK-003: пополнение без источника — назначение выбирает пользователь, по умолчанию ничего не выбрано
    val topUp = item.reason == PushRouting.TOPUP_REASON
    // комиссия и вид операции — из текста уведомления (во «Входящих» они отдельно не хранятся)
    val parsed = remember(item.id) { PushProcessor.reparse(item) }
    val refund = item.reason == PushRouting.REFUND_REASON || parsed?.kind == com.kurmashev.moneta.push.TxKind.REFUND
    // Перевод между своими: оба счёта нашлись в тексте — сразу предлагаем перевод
    var type by remember { mutableStateOf(if (item.toAccountId != null) TRANSFER else if (topUp) "" else if (refund) REFUND else item.type ?: OpType.EXPENSE) }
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
    // уведомление в другой валюте: сколько списано со счёта на самом деле. Если банк назвал обе суммы — уже подставлено
    var chargedText by remember(account?.currency) {
        mutableStateOf(PushRouting.chargedHint(parsed, item.currency, account?.currency)?.let { money(it).replace(" ", "") } ?: "")
    }
    // комиссия из уведомления подставляется, только если она в валюте счёта списания; в другой — подсказка, сумму вводит владелец
    val feeHint = parsed?.takeIf { it.fee > 0 && it.type == com.kurmashev.moneta.push.TxType.EXPENSE }
    fun feeFits(cur: String?) = feeHint != null && cur != null && (feeHint.feeCurrency.ifEmpty { cur }) == cur
    var feeText by remember(account?.currency) { mutableStateOf(if (feeFits(account?.currency)) money(feeHint!!.fee).replace(" ", "") else "") }
    var otherMenu by remember { mutableStateOf(false) }
    val catType = if (type == REFUND) OpType.EXPENSE else type
    val guess = remember(catType, cats) {
        PushProcessor.pickCategory(cats, catType, PushProcessor.guessKey("${item.title} ${item.text} ${item.merchant}", catType))
    }
    var category by remember(catType, cats) { mutableStateOf(guess) }
    var rememberAcc by remember { mutableStateOf(true) }
    var accMenu by remember { mutableStateOf(false) }
    var catMenu by remember { mutableStateOf(false) }
    var dismissMenu by remember { mutableStateOf(false) }

    // TRAVEL-003: путешествие прямо в карточке. По умолчанию — только уверенное предложение (как при автозаписи);
    // явный выбор владельца главнее и сохраняется ровно таким, как показан
    val trips by Store.trips.collectAsState()
    var tripPicked by remember { mutableStateOf(false) }
    var pickedTrip by remember { mutableStateOf<String?>(null) }
    var tripSheet by remember { mutableStateOf(false) }
    val sug = remember(trips, account?.id, category?.id, type) {
        if (trips.isEmpty()) null else TripRules.suggest(item.time, account, category?.id, false, trips, Store.ops.value, item.merchant, cats)
    }
    val shownTrip = if (tripPicked) pickedTrip else sug?.takeIf { it.confident }?.trip?.id
    val tripChoice = PushProcessor.TripChoice.Picked(shownTrip)
    if (tripSheet) TripSheet("Путешествие", shownTrip, onDismiss = { tripSheet = false }) { p ->
        pickedTrip = p; tripPicked = true; tripSheet = false
    }

    @Composable
    fun TripLine() {
        if (trips.isEmpty() && shownTrip == null) return
        Row(Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(12.dp)).clickable { tripSheet = true }.padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.FlightTakeoff, null, tint = if (shownTrip != null) C.Gold else C.Dim, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text("Путешествие: " + tripTitle(shownTrip, trips), color = C.Text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val s0 = sug
                if (!tripPicked && shownTrip == null && s0 != null) Text("Возможно, «${s0.trip.name}» (${s0.why}) — выберите, если это так",
                    color = C.Dim, fontSize = 12.sp)
            }
            Text("Изменить", color = C.Gold, fontSize = 13.sp)
        }
    }

    @Composable
    fun DismissButton() = Box {
        TextButton({ dismissMenu = true }) { Text("Не финансовое", color = C.Dim) }
        DropdownMenu(dismissMenu, { dismissMenu = false }) {
            DropdownMenuItem(text = { Text("Только это уведомление") }, onClick = { dismissMenu = false; onDismiss(false) })
            DropdownMenuItem(text = { Text("Больше не читать «${item.app}»") }, onClick = { dismissMenu = false; onDismiss(true) })
        }
    }

    @Composable
    fun AccountButton(label: String, modifier: Modifier) = Box(modifier) {
        OutlinedButton({ accMenu = true }, Modifier.fillMaxWidth()) {
            Text(label + (account?.name ?: "?"), color = if (account == null) C.Gold else C.Text, maxLines = 1)
        }
        DropdownMenu(accMenu, { accMenu = false }) {
            accounts.forEach { a -> DropdownMenuItem(text = { Text("${a.name} · ${symbol(a.currency)}") }, onClick = { account = a; accMenu = false }) }
        }
    }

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
        if (incoming) {
            // BANK-003: не каждое пополнение — доход
            Row(Modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Chip("Доход", type == OpType.INCOME) { type = OpType.INCOME }
                Chip("Перевод с моего счёта", type == TRANSFER) { type = TRANSFER }
            }
            Row(Modifier.padding(top = 6.dp).horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Chip("Свои наличные", type == CASH) { type = CASH }
                Chip("Возврат покупки", type == REFUND) { type = REFUND }
                Chip("Расход", type == OpType.EXPENSE) { type = OpType.EXPENSE }
            }
        } else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Chip("Расход", type == OpType.EXPENSE) { type = OpType.EXPENSE }
            Chip("Доход", type == OpType.INCOME) { type = OpType.INCOME }
            Chip("Перевод", type == TRANSFER) { type = TRANSFER }
        }
        if (type.isEmpty()) {
            Text("Выберите, что это за поступление. Пока не выберете, ничего не записывается.",
                color = C.Dim, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
            Row(Modifier.padding(top = 4.dp)) { DismissButton() }
            return@Column
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicField(amountText, { amountText = it }, if (type == TRANSFER && incoming) "сколько пришло" else "сумма", Modifier.weight(1f))
            Text(" " + symbol(item.currency.ifEmpty { account?.currency ?: "" }), color = C.Text)
        }
        FieldError(FormCheck.amountError(amountText, tried = true))
        // 23,20 $ с тенгового счёта — это не 23,20 ₸: нужна сумма в валюте счёта
        val accCur = account?.currency
        val mismatch = item.currency.isNotEmpty() && accCur != null && item.currency != accCur
        if (mismatch) Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicField(chargedText, { chargedText = it }, if (incoming) "сколько пришло на счёт" else "сколько списано со счёта", Modifier.weight(1f))
            Text(" " + symbol(accCur!!), color = C.Text)
        }
        if (mismatch) Text("Счёт в ${symbol(accCur!!)}, а сумма в ${symbol(item.currency)}. Впишите фактическую сумму по счёту (есть в выписке банка)",
            color = C.Gold, fontSize = 12.sp)
        /** Сумма в валюте счёта: из уведомления или введённая; null — записывать нельзя */
        fun accAmount() = PushRouting.accountAmount(item.currency, accCur ?: "", evalExpr(amountText), evalExpr(chargedText))
        Spacer(Modifier.height(8.dp))
        if (type == TRANSFER) {
            // Направление: расход по уведомлению — со счёта account на other; доход — с other на account
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                AccountButton(if (incoming) "На: " else "С: ", Modifier.weight(1f))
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
            // BANK-003: ранее подтверждённые маршруты — только подсказка, сами не выбираются
            val a0 = account; val o0 = other
            val suggested = if (a0 == null) emptyList() else routes
                .filter { if (incoming) it.toAccountId == a0.id else it.fromAccountId == a0.id }
                .mapNotNull { r -> accounts.firstOrNull { it.id == (if (incoming) r.fromAccountId else r.toAccountId) } }
                .filter { it.id != a0.id }.distinctBy { it.id }.take(3)
            if (suggested.isNotEmpty()) Row(Modifier.padding(top = 6.dp).horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Раньше:", color = C.Dim, fontSize = 12.sp)
                suggested.forEach { a -> Chip(a.name, o0?.id == a.id) { other = a } }
            }
            if (a0 != null && o0 != null && a0.currency != o0.currency) {
                Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    // сторона, о которой уведомления нет: входящее — сколько списано с other; исходящее — сколько пришло на other
                    BasicField(otherAmountText, { otherAmountText = it },
                        if (incoming) "сколько списано с «${o0.name}»" else "сколько пришло на «${o0.name}»", Modifier.weight(1f))
                    Text(" " + symbol(o0.currency), color = C.Text)
                }
                val amt = accAmount(); val second = evalExpr(otherAmountText)
                if (amt != null && amt > 0 && second != null && second > 0) {
                    val rt = if (incoming) rateText(second, o0.currency, amt, a0.currency) else rateText(amt, a0.currency, second, o0.currency)
                    Text("Курс по вашим суммам: $rt", color = C.Dim, fontSize = 12.sp)
                } else Text("Введите фактическую сумму — курс сам не подставляю", color = C.Dim, fontSize = 12.sp)
            }
            if (o0 != null && a0 != null) {
                val fromAcc = if (incoming) o0 else a0
                Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    BasicField(feeText, { feeText = it }, "комиссия, если была (с «${fromAcc.name}»)", Modifier.weight(1f))
                    Text(" " + symbol(fromAcc.currency), color = C.Text)
                }
                if (feeText.isNotBlank() && (evalExpr(feeText) ?: -1.0) < 0) FieldError("Проверьте комиссию")
            }
            Row(Modifier.padding(top = 8.dp)) {
                DismissButton()
                Spacer(Modifier.weight(1f))
                Button(onClick = {
                    val acc = account ?: return@Button; val oth = other ?: return@Button
                    val (from, to) = if (incoming) oth to acc else acc to oth
                    val amt = accAmount() ?: return@Button
                    val second = if (from.currency == to.currency) amt else evalExpr(otherAmountText) ?: return@Button
                    val fee = if (feeText.isBlank()) 0.0 else evalExpr(feeText) ?: return@Button
                    // сумма из уведомления — со стороны того счёта, о котором уведомление
                    val (fromAmt, toAmt) = if (incoming) second to amt else amt to second
                    if (fromAmt > 0 && toAmt > 0 && fee >= 0) onTransfer(from, to, fromAmt, toAmt, fee)
                }, enabled = account != null && other != null && accAmount() != null, shape = RoundedCornerShape(12.dp)) { Text("Записать перевод") }
            }
            return@Column
        }
        if (type == CASH) {
            AccountButton("На: ", Modifier.fillMaxWidth())
            Text("Запишется переводом из наличных в той же валюте — не доход", color = C.Dim, fontSize = 12.sp,
                modifier = Modifier.padding(top = 4.dp))
            Row(Modifier.padding(top = 8.dp)) {
                DismissButton()
                Spacer(Modifier.weight(1f))
                Button(onClick = {
                    val a = accAmount(); val acc = account
                    if (a != null && a > 0 && acc != null) onCash(acc, a)
                }, enabled = account != null && accAmount() != null, shape = RoundedCornerShape(12.dp)) { Text("Записать внесение") }
            }
            return@Column
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AccountButton("", Modifier.weight(1f))
            Box(Modifier.weight(1f)) {
                OutlinedButton({ catMenu = true }, Modifier.fillMaxWidth()) {
                    Text(category?.name ?: "Категория?", color = if (category == null) C.Gold else C.Text, maxLines = 1)
                }
                DropdownMenu(catMenu, { catMenu = false }) {
                    cats.filter { it.type == catType }.forEach { c ->
                        DropdownMenuItem(text = { Text(c.name) }, onClick = { category = c; catMenu = false })
                    }
                }
            }
        }
        TripLine()
        if (type == REFUND) {
            Text("Уменьшит расходы выбранной категории, доходом не считается", color = C.Dim, fontSize = 12.sp,
                modifier = Modifier.padding(top = 4.dp))
            Row(Modifier.padding(top = 8.dp)) {
                DismissButton()
                Spacer(Modifier.weight(1f))
                Button(onClick = {
                    val a = accAmount(); val acc = account; val cat = category
                    if (a != null && a > 0 && acc != null && cat != null) onRefund(a, acc, cat, tripChoice)
                }, enabled = account != null && category != null && accAmount() != null, shape = RoundedCornerShape(12.dp)) { Text("Записать возврат") }
            }
            return@Column
        }
        // комиссия из уведомления — отдельным расходом; раньше при ручном подтверждении она терялась
        val withFee = type == OpType.EXPENSE && feeHint != null
        if (withFee && accCur != null) {
            Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                BasicField(feeText, { feeText = it }, "комиссия, если была", Modifier.weight(1f))
                Text(" " + symbol(accCur), color = C.Text)
            }
            if (!feeFits(accCur)) Text("Комиссия в уведомлении: ${money(feeHint!!.fee, feeHint.feeCurrency)} — впишите, сколько списано в ${symbol(accCur)}",
                color = C.Gold, fontSize = 12.sp)
        }
        if (rule?.accountId == null) Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(rememberAcc, { rememberAcc = it })
            Text("Дальше записывать «${item.app}» на этот счёт сами", color = C.Dim, fontSize = 13.sp)
        }
        Row {
            DismissButton()
            Spacer(Modifier.weight(1f))
            Button(
                onClick = {
                    val a = accAmount()
                    val acc = account; val cat = category
                    val fee = if (!withFee || feeText.isBlank()) 0.0 else evalExpr(feeText)?.takeIf { it >= 0 } ?: return@Button
                    if (a != null && a > 0 && acc != null && cat != null) onSave(type, a, acc, cat, rememberAcc && rule?.accountId == null, tripChoice, fee)
                },
                enabled = account != null && category != null && accAmount() != null,
                shape = RoundedCornerShape(12.dp)
            ) { Text("Записать") }
        }
    }
}
