package com.kurmashev.moneta.ui

import android.app.DatePickerDialog
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kurmashev.moneta.MonetaApp
import com.kurmashev.moneta.data.*
import kotlinx.coroutines.launch
import java.util.Calendar

/** Ключ, которым операция-комиссия привязана к своему переводу */
fun feeKey(transferId: String) = "fee:$transferId"

/**
 * Перевод между своими счетами. В доходы и расходы не входит — только меняет балансы.
 * Разные валюты: зачисленная сумма считается по курсу дня, её можно поправить.
 * Комиссия (необязательно) — отдельный расход в категорию «Комиссии» с того же счёта.
 */
@Composable
fun TransferScreen(editId: String?, onType: (String) -> Unit, presetFrom: String? = null,
                   onPushLog: (String) -> Unit = {}, onDone: () -> Unit) {
    val dao = MonetaApp.dao
    val prefs = MonetaApp.instance.prefs
    val base = prefs.baseCurrency
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val accounts by Store.accounts.collectAsState()
    val ops by Store.ops.collectAsState()
    val transfers by Store.transfers.collectAsState()
    val bal by Store.balances.collectAsState()

    var editing by remember { mutableStateOf<TransferEntity?>(null) }
    var askDelete by remember { mutableStateOf(false) }
    var convert by remember { mutableStateOf(false) }
    var feeOp by remember { mutableStateOf<OperationEntity?>(null) }
    var fromId by remember { mutableStateOf(presetFrom ?: prefs.lastTransferFrom.ifEmpty { prefs.lastAccountId }) }
    var toId by remember { mutableStateOf(prefs.lastTransferTo) }
    var expr by remember { mutableStateOf("") }
    var toText by remember { mutableStateOf("") }
    var toEdited by remember { mutableStateOf(false) }
    var feeText by remember { mutableStateOf("") }
    var showFee by remember { mutableStateOf(false) }
    var comment by remember { mutableStateOf("") }
    var date by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var rate by remember { mutableStateOf<Double?>(null) }

    LaunchedEffect(editId) {
        if (editId != null) {
            dao.transfersOnce().firstOrNull { it.id == editId }?.let { t ->
                editing = t; fromId = t.fromAccountId; toId = t.toAccountId; date = t.date; comment = t.comment
                expr = money(t.fromAmount).replace(" ", "")
                toText = money(t.toAmount).replace(" ", ""); toEdited = true
            }
            dao.operationsOnce().firstOrNull { it.importKey == feeKey(editId) }?.let {
                feeOp = it; feeText = money(it.amount).replace(" ", ""); showFee = true
            }
        }
    }

    // перевод закрытого счёта остаётся на нём, а не переезжает на первый счёт списка
    val closed by Store.deletedAccounts.collectAsState()
    val from = AccountPick.of(fromId, accounts, closed, isNew = editId == null)
    val to = AccountPick.of(toId, accounts, closed, isNew = editId == null, exclude = from?.id)
    // ID нового перевода и комиссии — один на экран: повторное «✓» не создаст второй перевод
    val draftId = remember { newId() }
    val draftFeeId = remember { newId() }
    var saving by remember { mutableStateOf(false) }
    var askRate by remember { mutableStateOf<RateAsk?>(null) }
    val fromCur = from?.currency ?: base
    val toCur = to?.currency ?: fromCur
    val cross = fromCur != toCur
    val amount = evalExpr(expr)

    // Курс дня между валютами счетов
    LaunchedEffect(fromCur, toCur, date) {
        rate = if (cross) Rates.rate(dao, date, fromCur, toCur) else 1.0
    }
    // Зачисленная сумма подставляется сама, пока её не поправили руками
    LaunchedEffect(amount, rate, cross) {
        if (cross && !toEdited) toText = if (amount != null && rate != null) money(amount * rate!!).replace(" ", "") else ""
    }

    fun save(manualRate: Double? = null) {
        if (saving) return
        val f = from ?: run { Toast.makeText(ctx, "Выберите счёт, с которого перевод", Toast.LENGTH_SHORT).show(); return }
        val t = to ?: run { Toast.makeText(ctx, "Нужен второй счёт — создайте его во вкладке «Счета»", Toast.LENGTH_LONG).show(); return }
        if (amount == null || amount <= 0) { Toast.makeText(ctx, "Введите сумму", Toast.LENGTH_SHORT).show(); return }
        val toAmount = if (cross) evalExpr(toText)?.takeIf { it > 0 }
            ?: run { Toast.makeText(ctx, "Сколько зачислено на «${t.name}»?", Toast.LENGTH_SHORT).show(); return }
        else amount
        val fee = if (showFee) evalExpr(feeText)?.takeIf { it > 0 } ?: 0.0 else 0.0
        saving = true
        scope.launch {
            val tr = (editing ?: TransferEntity(id = draftId, fromAccountId = f.id, toAccountId = t.id, fromAmount = 0.0, toAmount = 0.0, date = date))
                .copy(fromAccountId = f.id, toAccountId = t.id, fromAmount = amount, toAmount = toAmount, date = date,
                    comment = comment.trim(), updatedAt = System.currentTimeMillis())
            val old = feeOp
            // курс комиссии — до записи: без него ничего не сохраняем, а спрашиваем (1:1 не подставляем)
            val kept = old?.takeIf { it.currency == fromCur && it.date == date && it.rate > 0 }
            val r = if (fee <= 0 || fromCur == base) 1.0 else manualRate ?: kept?.rate ?: Rates.rate(dao, date, fromCur, base)
            if (r == null) { saving = false; askRate = RateAsk(fromCur, base) { save(it) }; return@launch }
            try {
                kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
                    TransferSave.save(dao, tr, fromCur, t.name, fee, r, draftFeeId, old,
                        rateManual = fromCur != base && (manualRate != null || kept?.rateManual == true))
                }
            } catch (x: Exception) {
                saving = false
                Toast.makeText(ctx, "Не удалось сохранить перевод", Toast.LENGTH_LONG).show()
                return@launch
            }
            if (!f.deleted) prefs.lastTransferFrom = f.id
            if (!t.deleted) prefs.lastTransferTo = t.id
            onDone()
        }
    }
    askRate?.let { a -> RateAskDialog(a) { askRate = null } }

    if (askDelete) editing?.let { t ->
        DeleteOperationDialog(DeletePreview.ofTransfer(t, feeOp, accounts), onDismiss = { askDelete = false }) {
            dao.upsertTransfer(t.copy(deleted = true, updatedAt = System.currentTimeMillis()))
            feeOp?.let { dao.deleteOperation(it.id) }
            onDone()
        }
    }
    // с открытой клавиатурой телефона цифровые клавиши прячутся: место — полям, вместо «✓» — кнопка «Сохранить»
    val ime = WindowInsets.ime
    val density = LocalDensity.current
    val typing by remember(ime, density) { derivedStateOf { ime.getBottom(density) > 0 } }
    Column(Modifier.fillMaxSize().background(C.Bg).systemBarsPadding().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onDone) { Icon(Icons.Filled.Close, "Закрыть", tint = C.Text) }
            Row(Modifier.clip(RoundedCornerShape(12.dp)).background(C.Card)) {
                if (editing == null) {
                    TypeChip("Расход", false) { onType(OpType.EXPENSE) }
                    TypeChip("Доход", false) { onType(OpType.INCOME) }
                }
                TypeChip("Перевод", true) {}
            }
            Spacer(Modifier.weight(1f))
            // FIN-001: корзина только открывает подтверждение
            if (editing != null) IconButton({ askDelete = true }) { Icon(Icons.Filled.DeleteOutline, "Удалить", tint = C.Expense) }
        }

        // Счета и поля прокручиваются, клавиши с «✓» закреплены внизу: с курсом, комиссией и крупным шрифтом
        // «✓» раньше уходила за край экрана. Если всё помещается — вид прежний (поля прижаты к клавишам)
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
        val viewH = maxHeight
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Column(Modifier.fillMaxWidth().heightIn(min = viewH), verticalArrangement = Arrangement.SpaceBetween) {
        // ---- Откуда → Куда: счета плитками, выбор одним нажатием ----
        Column(Modifier.padding(vertical = 6.dp)) {
            Text("Откуда" + if (from?.deleted == true) ": ${AccountPick.title(from)}" else "", color = C.Dim, fontSize = 13.sp, modifier = Modifier.padding(start = 16.dp, bottom = 6.dp))
            AccountTiles(accounts, bal, from?.id) { if (it.id == to?.id) toId = from?.id ?: ""; fromId = it.id; toEdited = false }
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Куда" + if (to?.deleted == true) ": ${AccountPick.title(to)}" else "", color = C.Dim, fontSize = 13.sp, modifier = Modifier.weight(1f))
                TextButton({
                    val x = from?.id; val y = to?.id
                    if (x != null && y != null) { fromId = y; toId = x; toEdited = false }
                }) {
                    Icon(Icons.Filled.SwapVert, null, tint = C.Gold, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp)); Text("поменять", color = C.Gold, fontSize = 13.sp)
                }
            }
            AccountTiles(accounts.filter { it.id != from?.id }, bal, to?.id) { toId = it.id; toEdited = false }
            if (accounts.size < 2) Text("Для перевода нужно хотя бы два счёта", color = C.Dim, fontSize = 13.sp,
                modifier = Modifier.padding(start = 16.dp, top = 8.dp))
        }

        // ---- Суммы, комиссия, комментарий, дата ----
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)).background(C.Card)
            .padding(start = 12.dp, end = 12.dp, top = 12.dp)) {
            Text(
                (if (expr.isEmpty()) "0" else expr) + " " + symbol(fromCur),
                color = C.Text, fontSize = 34.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End, maxLines = 1
            )
            if (cross) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Зачислится", color = C.Dim, fontSize = 14.sp)
                    Spacer(Modifier.width(8.dp))
                    BasicField(toText, { toText = it; toEdited = true }, "сумма", Modifier.weight(1f))
                    Text(" ${symbol(toCur)}", color = C.Text, fontSize = 16.sp)
                }
                val a = amount; val b = evalExpr(toText)
                val shown = if (a != null && b != null && a > 0) b / a else rate
                Text(
                    (if (shown != null) "1 ${symbol(fromCur)} = ${Rates.format(shown)} ${symbol(toCur)}" else "курс не найден — впишите сумму") +
                        if (toEdited) "  · ваша сумма" else "  · по курсу дня",
                    color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
                )
            }
            if (showFee) Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Комиссия", color = C.Dim, fontSize = 14.sp)
                Spacer(Modifier.width(8.dp))
                BasicField(feeText, { feeText = it }, "0", Modifier.weight(1f))
                Text(" ${symbol(fromCur)}", color = C.Text, fontSize = 16.sp)
                IconButton({ showFee = false; feeText = "" }) { Icon(Icons.Filled.Close, "Без комиссии", tint = C.Dim) }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicField(comment, { comment = it }, "Комментарий", Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                val cal = Calendar.getInstance().apply { timeInMillis = date }
                AssistChip(
                    onClick = {
                        DatePickerDialog(ctx, { _, y, m, d ->
                            date = Calendar.getInstance().apply { timeInMillis = date; set(y, m, d) }.timeInMillis
                        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
                    },
                    label = { Text(dayTitle(date).substringBefore(","), color = C.Text) },
                    leadingIcon = { Icon(Icons.Filled.CalendarMonth, null, tint = C.Mint) }
                )
            }
            // BANK-002: перевод записан по уведомлению банка
            editing?.let { e ->
                val pushLogs by remember(e.id) { dao.logsOfRef(e.id) }.collectAsState(emptyList())
                pushLogs.forEach { pl -> PushLogLink(pl) { onPushLog(pl.id) } }
                // BANK-003 ч.2: записали переводом по ошибке — сделать доходом или расходом (с предпросмотром)
                ConvertLink("Это не перевод? Сделать доходом или расходом") { convert = true }
                if (convert) ConvertTransferDialog(e, onDismiss = { convert = false }) { convert = false; onDone() }
            }
            if (!showFee) Text(
                "+ комиссия", color = C.Dim, fontSize = 13.sp,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { showFee = true }.padding(horizontal = 6.dp, vertical = 6.dp)
            )
            Spacer(Modifier.height(4.dp))
        }
        }
        }
        }
        Column(Modifier.fillMaxWidth().background(C.Card).padding(start = 12.dp, end = 12.dp, bottom = 12.dp)) {
            if (typing) ZeniButton("Сохранить", Modifier.fillMaxWidth()) { save() }
            else Keypad(
                onKey = { k ->
                    expr = when (k) {
                        "⌫" -> expr.dropLast(1)
                        "+", "−" -> if (expr.isEmpty() || expr.last() in "+−") expr else expr + k
                        "," -> if (expr.takeLastWhile { it !in "+−" }.contains(',')) expr else expr + if (expr.isEmpty() || expr.last() in "+−") "0," else ","
                        else -> if (expr.length < 18) expr + k else expr
                    }
                },
                onSave = { save() }
            )
        }
    }
}

/** Ряд плиток счетов с балансом; выбранная — с золотой рамкой */
@Composable
private fun AccountTiles(list: List<AccountEntity>, bal: Map<String, Double>, selected: String?, onPick: (AccountEntity) -> Unit) {
    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(list, key = { it.id }) { a ->
            val sel = a.id == selected
            Column(
                Modifier.width(132.dp).clip(RoundedCornerShape(16.dp))
                    .background(if (sel) C.CardHi else C.Card)
                    .border(2.dp, if (sel) C.Gold else Color.Transparent, RoundedCornerShape(16.dp))
                    .clickable { onPick(a) }.padding(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CatIcon(a.icon, a.color, 28)
                    Spacer(Modifier.width(6.dp))
                    Text(a.name, color = C.Text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.height(4.dp))
                Text(money(bal[a.id] ?: 0.0, a.currency), color = if (sel) C.Gold else C.Dim, fontSize = 13.sp, maxLines = 1)
            }
        }
    }
}

/** Строка перевода в ленте операций — нейтральная, без «+» и «−» */
@Composable
fun TransferRow(t: TransferEntity, accs: Map<String, AccountEntity>, onClick: () -> Unit) {
    val gone by Store.deletedAccounts.collectAsState()
    // FIN-001: перевод на закрытый (удалённый) счёт — показываем его имя с пометкой, а не «?»
    fun name(id: String) = accs[id]?.name ?: gone.firstOrNull { it.id == id }?.let { "${it.name} (удалён)" } ?: "счёт не найден"
    val f = accs[t.fromAccountId]; val to = accs[t.toAccountId]
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CatIcon("transfer", 0xFF56635D, 34)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("${name(t.fromAccountId)} → ${name(t.toAccountId)}", color = C.Text, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(listOf("Перевод", t.comment).filter { it.isNotBlank() }.joinToString(" · "),
                color = C.Dim, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Column(horizontalAlignment = Alignment.End) {
            val fc = (f ?: gone.firstOrNull { it.id == t.fromAccountId })?.currency ?: ""; val tc = (to ?: gone.firstOrNull { it.id == t.toAccountId })?.currency ?: fc
            Text(money(t.fromAmount, fc), color = C.Dim, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            if (fc != tc) Text("→ ${money(t.toAmount, tc)}", color = C.Dim, fontSize = 12.sp)
        }
    }
}
