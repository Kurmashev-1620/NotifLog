package com.kurmashev.moneta.ui

import android.app.DatePickerDialog
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items as listItems
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import com.kurmashev.moneta.receipt.Merchants
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kurmashev.moneta.MonetaApp
import com.kurmashev.moneta.data.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/*
 * Добавление и редактирование операции — одна прокручиваемая форма:
 * сумма (можно считать прямо в строке или в калькуляторе) → счёт → категория → подкатегория → дата → комментарий.
 */
@Composable
fun AddScreen(
    initialType: String, editId: String?, onTransfer: () -> Unit = {}, onCategories: () -> Unit = {},
    presetCategory: String? = null, presetAccount: String? = null, viewFrom: Long = 0L, viewTo: Long = 0L,
    onReceipt: (String) -> Unit = {},
    onPushLog: (String) -> Unit = {},
    onCollectionBuy: (() -> Unit)? = null,
    /** «Повторить»: новая операция, заполненная как эта */
    copyId: String? = null,
    onRepeat: ((String) -> Unit)? = null,
    onDone: () -> Unit
) {
    val dao = MonetaApp.dao
    val prefs = MonetaApp.instance.prefs
    val base = prefs.baseCurrency
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    val cats by Store.categories.collectAsState()
    val accounts by Store.accounts.collectAsState()
    val allOps by Store.ops.collectAsState()
    val transfers by Store.transfers.collectAsState()
    val bal by Store.balances.collectAsState()

    var type by remember { mutableStateOf(initialType) }
    // ZENI-006/007: открыли «+» из категории/подкатегории или счёта — они уже выбраны (но их можно поменять)
    var categoryId by rememberSaveable { mutableStateOf(presetCategory) }
    var accountId by rememberSaveable { mutableStateOf(presetAccount ?: prefs.lastAccountId) }
    var expr by remember { mutableStateOf("") }
    var date by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var comment by remember { mutableStateOf("") }
    var rateText by remember { mutableStateOf("") }
    var rateEdited by remember { mutableStateOf(false) }
    // FIN-001: точный курс (поле показывает его округлённым). Раньше при сохранении брался округлённый текст поля —
    // отсюда расхождения в копейках (16 489,35 vs 16 489,37), а у старой операции курс тихо менялся при любом изменении.
    var exactRate by remember { mutableStateOf<Double?>(null) }
    var saving by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<OperationEntity?>(null) }
    var askDelete by remember { mutableStateOf(false) }
    var convert by remember { mutableStateOf(false) }
    var accDialog by remember { mutableStateOf(false) }
    var calcOpen by remember { mutableStateOf(false) }
    var allCats by remember { mutableStateOf(false) }
    var subSearch by remember { mutableStateOf<String?>(null) }   // null — поиск закрыт
    val amountFocus = remember { FocusRequester() }
    // Travel Engine 2.0: путешествие операции. Новая — по датам и режиму поездки (уверенное предложение включено сразу,
    // неуверенное — показано выключенным); изменение — сохранённая принадлежность, а не нынешний режим. Явный выбор главнее.
    val trips by Store.trips.collectAsState()
    var tripId by remember { mutableStateOf<String?>(null) }
    var tripTouched by remember { mutableStateOf(false) }
    var tripOffer by remember { mutableStateOf<String?>(null) }       // поездка, которую показать в карточке, когда она выключена
    var tripSheet by remember { mutableStateOf(false) }
    val trip = trips.firstOrNull { it.id == (tripId ?: tripOffer) && !it.deleted }
    val tripOn = tripId != null

    LaunchedEffect(editId) {
        if (editId != null) {
            dao.allOperations().first().firstOrNull { it.id == editId }?.let { o ->
                editing = o; type = o.type; categoryId = o.categoryId; accountId = o.accountId
                expr = money(o.amount).replace(" ", ""); date = o.date; comment = o.comment
                if (o.currency != base) { rateText = Rates.format(o.rate); exactRate = o.rate }
                rateEdited = o.rateManual
                tripId = o.tripId; tripTouched = true
            }
        } else if (copyId != null) {
            // форма заполнена — клавиатуру не открываем, остаётся нажать «Добавить»
            val o = dao.operationsOnce().firstOrNull { it.id == copyId }
            val r = o?.let { QuickInput.repeat(it, dao.accountsOnce(), dao.categoriesOnce()) }
            if (r == null) Toast.makeText(ctx, "Эту операцию нельзя повторить", Toast.LENGTH_SHORT).show()
            else {
                type = r.type; categoryId = r.categoryId; comment = r.comment
                r.accountId?.let { accountId = it }
                r.amount?.let { expr = money(it).replace(" ", "") }
                r.manualRate?.let { rateText = Rates.format(it); exactRate = it; rateEdited = true }
                if (r.sameDay) { tripId = r.tripId; tripTouched = true }
            }
        } else try { amountFocus.requestFocus() } catch (_: Exception) {}
    }

    // Частота категорий за 2 месяца
    var usage by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    LaunchedEffect(Unit) { usage = dao.usage(System.currentTimeMillis() - 60L * 86_400_000).associate { it.id to it.n } }

    // операция закрытого счёта остаётся на нём, а не переезжает на первый счёт списка
    val closed by Store.deletedAccounts.collectAsState()
    val account = AccountPick.of(accountId, accounts, closed, isNew = editId == null)
    // предложение поездки для новой операции: пересчитывается при смене даты, счёта и категории, пока владелец не выбрал сам
    LaunchedEffect(date, account?.id, categoryId, trips, comment, type) {
        if (editId == null && !tripTouched) {
            val s = TripRules.suggest(date, account, categoryId, false, trips, Store.ops.value, comment, cats, type)
            tripId = s?.takeIf { it.confident }?.trip?.id; tripOffer = s?.trip?.id
        }
    }
    val accCur = account?.currency ?: base
    val needRate = accCur != base
    val amount = evalExpr(expr)
    val root = rootMap(cats)
    val selRoot = categoryId?.let { root[it] ?: it }
    val ordered = orderByUsage(cats.filter { it.type == type }, usage)
    // На форме — 7 частых; выбранная всегда видна (первой)
    val selCat = cats.firstOrNull { it.id == selRoot }
    val quick = (listOfNotNull(selCat) + ordered.filter { it.id != selRoot }).take(7)
    val subs = cats.filter { it.parentId != null && it.parentId == selRoot }
        .sortedWith(compareByDescending<CategoryEntity> { usage[it.id] ?: 0 }.thenBy { it.sort }.thenBy { it.name })

    LaunchedEffect(accCur, date, editing) {
        val e = editing
        // у существующей операции курс не трогаем, пока не поменялись дата или валюта счёта
        val keep = e != null && e.date == date && e.currency == accCur
        if (needRate && !rateEdited && (editId == null || e != null) && !keep) {
            Rates.rate(dao, date, accCur, base)?.let { if (!rateEdited) { rateText = Rates.format(it); exactRate = it } }
        }
    }

    // Последняя дата, на которую что-то записывали (если не сегодня и не вчера)
    val today = startOfDay(System.currentTimeMillis())
    val yesterday = today - 86_400_000L
    val lastDay = allOps.firstOrNull { startOfDay(it.date) < yesterday }?.let { startOfDay(it.date) }

    val hView = androidx.compose.ui.platform.LocalView.current
    // п. 3 замечаний к 1.6.4: правка суммы записи чека — только после явного подтверждения расхождения
    var receiptAsk by remember { mutableStateOf(false) }
    var receiptOk by remember { mutableStateOf(false) }
    fun save() {
        // отклик: ошибка — двойной короткий, успех — один (ТЗ, легенда виброотклика)
        val bad = amount == null || amount == 0.0 || (amount < 0 && (editing?.amount ?: 0.0) >= 0) || categoryId == null || account == null
        if (bad) Haptic.error(hView)
        when {
            // отрицательная сумма допустима только у возврата, который уже был отрицательным
            amount == null || amount == 0.0 || (amount < 0 && (editing?.amount ?: 0.0) >= 0) -> { Toast.makeText(ctx, "Введите сумму", Toast.LENGTH_SHORT).show(); return }
            categoryId == null -> { Toast.makeText(ctx, "Выберите категорию", Toast.LENGTH_SHORT).show(); return }
            account == null -> { Toast.makeText(ctx, if (editId == null) "Нет счёта" else "Выберите счёт", Toast.LENGTH_SHORT).show(); return }
        }
        if (saving) return          // повторное нажатие «Сохранить» не создаёт вторую операцию
        val rate = if (needRate) {
            (if (!rateEdited) exactRate else null) ?: rateText.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 }
                ?: run { Toast.makeText(ctx, "Нет курса — впишите его вручную", Toast.LENGTH_SHORT).show(); return }
        } else 1.0
        val op = (editing ?: OperationEntity(
            type = type, amount = 0.0, currency = accCur, amountBase = 0.0,
            accountId = account!!.id, categoryId = categoryId!!, date = date
        )).copy(
            type = type, amount = amount!!, currency = accCur, amountBase = Math.round(amount * rate * 100) / 100.0, rate = rate,
            accountId = account!!.id, categoryId = categoryId!!, date = date, comment = comment.trim(),
            rateManual = needRate && rateEdited, updatedAt = System.currentTimeMillis(),
            tripId = if (type == OpType.INCOME) null else tripId   // TRIP-INC-001: доход в поездку не входит
        )
        val ed = editing
        if (ed?.receiptId != null && !receiptOk && kotlin.math.abs(op.amount - ed.amount) >= 0.005) { receiptAsk = true; return }
        saving = true
        scope.launch {
            val e = editing
            val placed = try {
                if (e != null && e.source == Source.PUSH && e.categoryId != op.categoryId && op.comment.isNotBlank()) {
                    dao.upsertMerchantRule(MerchantRuleEntity(op.comment.trim().lowercase(), op.type, op.categoryId))
                }
                // «#Проезд» в комментарии (или тег из импорта) → подкатегория «Проезд» выбранной категории,
                // если подкатегория не выбрана вручную
                TagsToSubs.place(dao, op).also { dao.upsertOperation(it) }
            } catch (x: Exception) {
                // UX-002: при неуспешной записи подтверждения нет
                saving = false; Haptic.error(hView)
                Toast.makeText(ctx, "Не удалось сохранить операцию", Toast.LENGTH_LONG).show()
                return@launch
            }
            // UX-002: подтверждение — только после записи; экран закрывается сразу, плашка не задерживает
            val lines = try {
                SaveSummary.build(placed, e != null, dao.categoriesOnce(), dao.operationsOnce(), Store.budgets.value,
                    Store.rates.value, Store.trips.value, base)
                    .let { l -> if (e == null && Appearance.game && Progress.settings(com.kurmashev.moneta.MonetaApp.instance).showXp && placed.receiptId == null && placed.amount != 0.0) l.copy(xp = Progress.XP_OP) else l }
            } catch (_: Exception) { null }
            if (lines != null) SaveFeedback.post(hView, lines) else Haptic.success(hView)
            if (!account.deleted) prefs.lastAccountId = account.id
            // открыт старый период, а запись — на сегодня: подскажем, где её искать (дату тайно не меняем)
            if (viewTo > 0 && editing == null && (op.date < viewFrom || op.date >= viewTo))
                Toast.makeText(ctx, "Добавлено на ${dayTitle(op.date)} — в открытый период не входит", Toast.LENGTH_LONG).show()
            onDone()
        }
    }

    fun setDay(dayStart: Long) {
        // время оставляем текущее — чтобы порядок за день был естественным
        val now = Calendar.getInstance()
        date = Calendar.getInstance().apply {
            timeInMillis = dayStart
            set(Calendar.HOUR_OF_DAY, now.get(Calendar.HOUR_OF_DAY)); set(Calendar.MINUTE, now.get(Calendar.MINUTE))
        }.timeInMillis
    }

    if (allCats) {
        CategoryPicker(type, cats, usage, selRoot, onBack = { allCats = false }) { c -> categoryId = c.id; allCats = false }
        return
    }

    // Стиль суммы: фиксированная высота строки без обрезки — у пустой строки и у цифр одна и та же высота,
    // поэтому курсор не «прыгает» и не уменьшается при вводе первой цифры
    val amountStyle = Tnum.merge(TextStyle(fontSize = 34.sp, lineHeight = 42.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End,
        lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(
            androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center, androidx.compose.ui.text.style.LineHeightStyle.Trim.None),
        platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)))
    if (tripSheet) TripSheet("Путешествие операции", tripId, onDismiss = { tripSheet = false }) { picked ->
        tripTouched = true; tripId = picked; if (picked != null) tripOffer = picked; tripSheet = false
    }
    if (askDelete) editing?.let { e ->
        // Запись из чека удаляется только в чеке: там видно, как изменятся позиции и сверка с банковским списанием
        val rid = e.receiptId
        if (rid != null) AlertDialog(onDismissRequest = { askDelete = false }, containerColor = C.Sheet,
            title = { Text("Операция связана с чеком", color = C.Text) },
            text = { Text("Удаление позиций доступно в чеке — там можно проверить, как изменятся записи и сумма банковского списания.", color = C.Dim) },
            confirmButton = { TextButton({ askDelete = false; onReceipt(rid) }) { Text("Открыть чек", color = C.Gold) } },
            dismissButton = { TextButton({ askDelete = false }) { Text("Отмена", color = C.Dim) } })
        else DeleteOperationDialog(DeletePreview.of(e, cats, accounts), onDismiss = { askDelete = false }) {
            dao.deleteOperation(e.id); onDone()
        }
    }
    Box(Modifier.fillMaxSize().background(C.Bg)) {
        Column(Modifier.fillMaxSize()) {
            // ---- Шапка: назад, заголовок, вкладки ----
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                    .background(C.Header).statusBarsPadding()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onDone) { Icon(Icons.Filled.ArrowBack, "Назад", tint = C.Text) }
                    Text(if (editing != null) "Изменение операции" else if (copyId != null) "Повтор операции" else "Новая операция", color = C.Text,
                        fontSize = 19.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    editing?.let { e -> if (onRepeat != null && QuickInput.canRepeat(e)) IconButton({
                        // повторяется сохранённая операция — несохранённые правки молча не теряем
                        val dirty = type != e.type || categoryId != e.categoryId || accountId != e.accountId || date != e.date ||
                            comment != e.comment || tripId != e.tripId || amount == null || kotlin.math.abs(amount - e.amount) >= 0.005 ||
                            rateEdited != e.rateManual || (rateEdited && rateText != Rates.format(e.rate))
                        if (dirty) Toast.makeText(ctx, "Сначала сохраните изменения", Toast.LENGTH_SHORT).show() else onRepeat(e.id)
                    }) { Icon(Icons.Filled.ContentCopy, "Повторить операцию", tint = C.Gold) } }
                    // FIN-001: корзина только открывает подтверждение, удаление — после «Удалить»
                    if (editing != null) IconButton({ askDelete = true }) { Icon(Icons.Filled.DeleteOutline, "Удалить", tint = C.Expense) }
                }
                Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    HeadTab("РАСХОД", type == OpType.EXPENSE) { if (type != OpType.EXPENSE) { type = OpType.EXPENSE; categoryId = null } }
                    HeadTab("ДОХОД", type == OpType.INCOME) { if (type != OpType.INCOME) { type = OpType.INCOME; categoryId = null } }
                    if (editId == null) HeadTab("ПЕРЕВОД", false, onTransfer)
                }
            }

            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp).padding(bottom = 16.dp)
            ) {
                // ---- Сумма: можно писать «1500*3+200», ответ виден сразу ----
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val color = if (type == OpType.EXPENSE) C.Expense else C.Income
                    BasicTextField(
                        value = expr,
                        onValueChange = { v -> expr = v.filter { it.isDigit() || it in ".,+-−*/×÷() " }.take(40) },
                        singleLine = true,
                        // UI-006: разделители разрядов только при показе («12 500»); в самом поле — цифры как введены
                        visualTransformation = GroupDigits,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        textStyle = amountStyle.copy(color = color),
                        cursorBrush = SolidColor(C.Gold),
                        modifier = Modifier.weight(1f).focusRequester(amountFocus),
                        // Курсор одинаков в пустом и заполненном поле: подсказка «0» рисуется тем же стилем (та же высота строки
                        // и базовая линия) под полем, а курсор всегда у правого края — сразу после «0» или после цифр
                        decorationBox = { inner ->
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                                if (expr.isEmpty()) Text("0", style = amountStyle.copy(color = C.Dim), maxLines = 1,
                                    modifier = Modifier.padding(end = 3.dp))
                                inner()
                            }
                        }
                    )
                    Text(" ${symbol(accCur)}", color = C.Mint, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(6.dp))
                    IconButton({ calcOpen = true }) { Icon(Icons.Filled.Calculate, "Калькулятор", tint = C.Gold, modifier = Modifier.size(30.dp)) }
                }
                HorizontalDivider(color = if (expr.isNotEmpty() && amount == null) C.Expense else C.CardHi, thickness = 2.dp)
                // Collection 2.0: покупка из коллекции — состав и цены без чека; обычный быстрый ввод суммы остаётся как был
                if (editId == null && type == OpType.EXPENSE && onCollectionBuy != null && expr.isEmpty())
                    Text("🛒 Покупка из коллекции — с товарами и ценами", color = C.Gold, fontSize = 13.sp,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { onCollectionBuy() }.padding(vertical = 6.dp))
                when {
                    expr.isNotEmpty() && amount == null -> Text("Проверьте сумму", color = C.Expense, fontSize = 13.sp)
                    isExpression(expr) && amount != null -> Text("= ${money(amount, accCur)}", color = C.Gold, fontSize = 15.sp,
                        modifier = Modifier.fillMaxWidth().clickable { expr = money(amount).replace(" ", "") }, textAlign = TextAlign.End)
                }
                if (needRate) {
                    val rate = (if (!rateEdited) exactRate else null) ?: rateText.replace(',', '.').toDoubleOrNull()
                    // UI-006: курс — одна компактная строка «≈ сумма · курс ✎»; поле ввода — только по нажатию
                    var rateOpen by remember { mutableStateOf(false) }
                    if (!rateOpen) Row(Modifier.fillMaxWidth().padding(top = 4.dp).clip(RoundedCornerShape(10.dp)).clickable { rateOpen = true }
                        .padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End) {
                        Text((if (amount != null && rate != null) "≈ ${money(amount * rate, base)} · " else "") + "курс ${rateText.ifBlank { "—" }}",
                            color = C.Dim, fontSize = 13.sp, style = Tnum)
                        Icon(Icons.Filled.Edit, "Изменить курс", tint = C.Gold, modifier = Modifier.padding(start = 6.dp).size(16.dp))
                    } else Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                        Text("1 ${symbol(accCur)} =", color = C.Dim, fontSize = 13.sp)
                        BasicField(rateText, { rateText = it; rateEdited = true }, "курс", Modifier.width(110.dp))
                        Text(symbol(base) + if (amount != null && rate != null) "  ≈ ${money(amount * rate, base)}" else "",
                            color = C.Dim, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        IconButton({ rateOpen = false }) { Icon(Icons.Filled.Check, "Готово", tint = C.Gold) }
                    }
                }

                // ---- UX-003: быстрый ввод — частые покупки. Нажатие только заполняет форму, записывает «Сохранить» ----
                if (editId == null && copyId == null) {
                    val tpl = remember(allOps, type, cats) {
                        QuickInput.templates(allOps, type).filter { t -> cats.any { it.id == t.categoryId && !it.deleted } }
                    }
                    if (tpl.isNotEmpty()) {
                        Label("Быстро: частые покупки")
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            tpl.forEach { t ->
                                val name = if (t.comment.length > 18) t.comment.take(17) + "…" else t.comment
                                ZeniFilterChip("$name · ${money(t.amount, t.currency)}", t.comment == comment.trim() && t.categoryId == categoryId) {
                                    categoryId = t.categoryId; comment = t.comment; subSearch = null
                                    val acc = accounts.firstOrNull { it.id == t.accountId }
                                    if (acc != null && acc.id != account?.id) { accountId = acc.id; rateEdited = false }
                                    // сумму подставляем, только если её ещё не ввели и валюта та же
                                    if (expr.isBlank() && (acc ?: account)?.currency == t.currency) expr = money(t.amount).replace(" ", "")
                                }
                            }
                        }
                    }
                }

                // ---- Счёт ----
                Label("Счёт")
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Card).clickable { accDialog = true }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CatIcon(account?.icon ?: "wallet", account?.color ?: 0xFF2C4A3F, 32)
                    Spacer(Modifier.width(10.dp))
                    Text(AccountPick.title(account) ?: "—", color = C.Mint, fontSize = 17.sp, modifier = Modifier.weight(1f))
                    if (account != null) Text(money(bal[account.id] ?: 0.0, account.currency), color = C.Dim, fontSize = 14.sp)
                    Icon(Icons.Filled.ArrowDropDown, null, tint = C.Dim)
                }
                // избранные счета — выбор одним нажатием
                val favs = accounts.filter { it.favorite }
                if (favs.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(top = 8.dp).horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    favs.forEach { a -> ZeniFilterChip("★ ${a.name}", a.id == account?.id) { accountId = a.id; rateEdited = false } }
                }

                // ---- Категория: 7 частых + «Ещё» ----
                Label("Категория")
                quick.plus(listOf(null)).chunked(4).forEach { row ->
                    Row(Modifier.fillMaxWidth()) {
                        row.forEach { c ->
                            Box(Modifier.weight(1f)) {
                                if (c == null) CatCell("Ещё", "other", 0xFF56635D, false) { allCats = true }
                                else CatCell(c.name, c.icon, c.color, c.id == selRoot) {
                                    if (c.id != selRoot) { categoryId = c.id; subSearch = null }
                                }
                            }
                        }
                        repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }

                // ---- Подкатегория выбранной категории + поиск / добавление ----
                // UI-006: вместо длинной инструкции — понятное действие «Выбрать или создать»
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Label("Подкатегория", Modifier.weight(1f))
                    if (selRoot != null) Text(if (subSearch == null) "Выбрать или создать" else "Готово", color = C.Gold, fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(top = 6.dp).clip(RoundedCornerShape(50)).clickable { subSearch = if (subSearch == null) "" else null }
                            .padding(horizontal = 10.dp, vertical = 6.dp))
                }
                if (selRoot == null) Text("Сначала выберите категорию", color = C.Dim, fontSize = 13.sp)
                else {
                    val q = subSearch?.trim().orEmpty()
                    if (subSearch != null) BasicField(subSearch!!, { subSearch = it }, "Название подкатегории",
                        Modifier.fillMaxWidth())
                    val shown = if (q.isEmpty()) subs else subs.filter { it.name.contains(q, true) }
                    // совпадения в других категориях того же типа — можно выбрать сразу
                    val elsewhere = if (q.isEmpty()) emptyList() else cats.filter {
                        it.type == type && it.parentId != null && it.parentId != selRoot && it.name.contains(q, true)
                    }
                    val chips = shown.map { it to it.name } + elsewhere.map { it to fullName(it, cats) }
                    val exact = (subs + elsewhere).any { it.name.equals(q, true) }
                    if (chips.isEmpty() && q.isEmpty() && subSearch == null)
                        Text("Подкатегорий пока нет", color = C.Dim, fontSize = 13.sp)
                    // две строки, листаются вбок
                    val rows = listOf(chips.filterIndexed { i, _ -> i % 2 == 0 }, chips.filterIndexed { i, _ -> i % 2 == 1 })
                    Column(Modifier.horizontalScroll(rememberScrollState()).padding(top = 4.dp)) {
                        rows.forEach { r ->
                            if (r.isNotEmpty()) Row(Modifier.padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                r.forEach { (c, label) ->
                                    Pill(label, c.id == categoryId) {
                                        categoryId = if (c.id == categoryId) selRoot else c.id
                                        subSearch = null
                                    }
                                }
                            }
                        }
                    }
                    if (q.isNotEmpty() && !exact) Pill("+ Добавить «$q»", false, accent = true) {
                        val parent = cats.firstOrNull { it.id == selRoot } ?: return@Pill
                        scope.launch {
                            val sc = CategoryEntity(name = q.replaceFirstChar { it.uppercase() }, type = type, icon = parent.icon,
                                color = parent.color, parentId = parent.id)
                            dao.upsertCategory(sc)
                            categoryId = sc.id; subSearch = null
                        }
                    }
                }

                // ---- Дата: сегодня / вчера / последняя / календарь ----
                Label("Дата")
                val day = startOfDay(date)
                val f = SimpleDateFormat("dd.MM", Locale("ru"))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DateChip(f.format(Date(today)), "сегодня", day == today) { setDay(today) }
                    DateChip(f.format(Date(yesterday)), "вчера", day == yesterday) { setDay(yesterday) }
                    if (lastDay != null) DateChip(f.format(Date(lastDay)), "последняя", day == lastDay) { setDay(lastDay) }
                    val custom = day != today && day != yesterday && day != lastDay
                    if (custom) DateChip(f.format(Date(day)), "выбрано", true) {}
                    Spacer(Modifier.weight(1f))
                    IconButton({
                        val cal = Calendar.getInstance().apply { timeInMillis = date }
                        DatePickerDialog(ctx, { _, y, m, d ->
                            setDay(Calendar.getInstance().apply { clear(); set(y, m, d) }.timeInMillis)
                        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
                    }) { Icon(Icons.Filled.CalendarMonth, "Календарь", tint = C.Mint, modifier = Modifier.size(30.dp)) }
                }

                // ---- Путешествие: компактная карточка с переключателем; нажатие на название — все поездки ----
                // доход (зарплата и т. п.) к поездке не относится и её стоимость не уменьшает — карточку не показываем
                if (trips.any { !it.deleted } && type != OpType.INCOME) {
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Card)
                        .border(1.dp, if (tripOn) C.Gold.copy(alpha = 0.6f) else Color.Transparent, RoundedCornerShape(16.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable { tripSheet = true }.padding(4.dp)) {
                            Text(if (trip != null) "${flagOf(trip)}  ${trip.name}" else "Путешествие", color = if (tripOn) C.Gold else C.Text, fontSize = 15.sp,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(when {
                                trip == null -> "Без путешествия · выбрать"
                                tripOn -> "Расход учитывается в стоимости путешествия"
                                else -> "Не в поездке · ${tripDates(trip)}"
                            }, color = C.Dim, fontSize = 12.sp)
                        }
                        Switch(tripOn, { on -> tripTouched = true; if (on) { if (trip != null) tripId = trip.id else tripSheet = true } else { tripOffer = tripId ?: tripOffer; tripId = null } },
                            colors = SwitchDefaults.colors(checkedThumbColor = C.OnAccent, checkedTrackColor = C.Gold))
                    }
                }

                // ---- Комментарий ----
                Label("Комментарий")
                BasicField(comment, { comment = it }, "Магазин, заметка…", Modifier.fillMaxWidth())
                // UX-003: прежние записи с таким продавцом — категория и подкатегория одним нажатием
                if (comment.trim().length >= 2) {
                    val hints = remember(allOps, type, comment, categoryId) {
                        QuickInput.matches(allOps, type, comment).filter { t -> t.categoryId != categoryId && cats.any { it.id == t.categoryId && !it.deleted } }
                    }
                    if (hints.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(top = 6.dp).horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        hints.forEach { t ->
                            val c = cats.first { it.id == t.categoryId }
                            Pill("${t.comment} → ${fullName(c, cats)}", false) { categoryId = t.categoryId; comment = t.comment; subSearch = null }
                        }
                    }
                }

                // UI-006: продавец и связанный чек — если операция пришла из чека
                val rid = editing?.receiptId
                if (rid != null) {
                    val receipt by remember(rid) { dao.receiptFlow(rid) }.collectAsState(null)
                    receipt?.let { r ->
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Card).clickable { onReceipt(r.id) }
                            .padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.ReceiptLong, null, tint = C.Gold)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(Merchants.display(r.store).ifBlank { "Чек" }, color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                                Text("Чек · ${money(r.total, r.currency)}", color = C.Dim, fontSize = 12.sp, style = Tnum)
                            }
                            Icon(Icons.Filled.ChevronRight, "Открыть чек", tint = C.Dim)
                        }
                    }
                }
                // BANK-002: операция записана по уведомлению банка — переход к нему в журнале
                editing?.let { e ->
                    val pushLogs by remember(e.id) { dao.logsOfRef(e.id) }.collectAsState(emptyList())
                    pushLogs.forEach { pl -> PushLogLink(pl) { onPushLog(pl.id) } }
                    // BANK-003 ч.2: доход/расход, который на деле перевод или возврат — изменить с предпросмотром
                    if ((e.type == OpType.INCOME || e.type == OpType.EXPENSE) && OpConvert.blockReason(e) == null) {
                        ConvertLink(if (e.type == OpType.INCOME) "Это не доход? Перевод или возврат" else "Это не расход? Перевод на свой счёт") { convert = true }
                        if (convert) ConvertOpDialog(e, onDismiss = { convert = false }) { convert = false; onDone() }
                    }
                }
                // BANK-001: покупка в другой валюте — исходная стоимость и фактический курс банка из уведомления
                editing?.let { e -> com.kurmashev.moneta.push.Fx.parse(e.tags)?.let { fx ->
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Card)
                        .padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CurrencyExchange, null, tint = C.Gold)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Покупка: ${money(fx.amount, fx.currency)}", color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, style = Tnum)
                            Text("Списано ${money(e.amount, e.currency)} · курс банка ${String.format(java.util.Locale("ru"), "%.2f", fx.rate)} ${symbol(e.currency)} за 1 ${symbol(fx.currency)}",
                                color = C.Dim, fontSize = 12.sp, style = Tnum)
                        }
                    }
                } }
                Spacer(Modifier.height(8.dp))
            }

            // ---- Кнопка сохранения ----
            // UI-006: кнопка закреплена под прокручиваемой формой, а не поверх неё — дату и комментарий она больше не закрывает,
            // а с открытой клавиатурой поднимается над ней
            val ready = amount != null && amount != 0.0 && categoryId != null
            // закреплённая нижняя область: своя подложка и линия, системные отступы и клавиатура
            Column(Modifier.fillMaxWidth().background(C.Bg).navigationBarsPadding().imePadding()) {
                HorizontalDivider(color = ZC.Divider, thickness = 1.dp)
                Button(
                    onClick = { save() },
                    enabled = !saving,
                    colors = ButtonDefaults.buttonColors(containerColor = if (ready) C.Gold else C.Gold.copy(alpha = 0.45f), contentColor = C.OnAccent,
                        disabledContainerColor = C.Gold.copy(alpha = 0.45f), disabledContentColor = C.OnAccent),
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = Z.gutter, vertical = 10.dp).height(Z.button)
                ) { Text(if (editing != null) "Сохранить" else "Добавить", fontSize = 17.sp, fontWeight = FontWeight.SemiBold) }
            }
        }
    }

    if (receiptAsk) {
        val e = editing
        val rec by remember(e?.receiptId) { dao.receiptFlow(e?.receiptId ?: "") }.collectAsState(null)
        val recOps = Store.ops.collectAsState().value.filter { it.receiptId != null && it.receiptId == e?.receiptId }
        val before = Math.round(recOps.sumOf { it.amount } * 100) / 100.0
        val after = Math.round((before - (e?.amount ?: 0.0) + (amount ?: 0.0)) * 100) / 100.0
        val r = rec
        AlertDialog(onDismissRequest = { receiptAsk = false }, containerColor = C.Sheet,
            title = { Text("Изменить сумму записи чека?", color = C.Text) },
            text = {
                Text("Записи чека: ${money(before, accCur)} → ${money(after, accCur)}." +
                    (if (r != null && r.currency == accCur) " Итог чека ${money(r.total, r.currency)} не меняется — " +
                        (if (kotlin.math.abs(after - r.total) < 0.005) "суммы совпадут." else "расхождение будет ${signedMoney(if (after >= r.total) "+" else "−", kotlin.math.abs(after - r.total), r.currency)} и останется видно на странице чека.")
                    else "") + " Баланс счёта изменится на разницу.", color = C.Text)
            },
            confirmButton = { TextButton({ receiptAsk = false; receiptOk = true; save() }) { Text("Подтвердить", color = C.Gold) } },
            dismissButton = { TextButton({ receiptAsk = false }) { Text("Отмена", color = C.Dim) } })
    }
    // выбор счёта — нижняя панель; избранные сверху
    if (accDialog) ZeniSheet({ accDialog = false }) {
        Text("Выберите счёт", color = C.Text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 8.dp))
            LazyColumn(Modifier.heightIn(max = 480.dp)) {
                listItems(accounts.sortedByDescending { it.favorite }, key = { it.id }) { a ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .clickable { accountId = a.id; rateEdited = false; accDialog = false }.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(a.id == account?.id, { accountId = a.id; rateEdited = false; accDialog = false },
                            colors = RadioButtonDefaults.colors(selectedColor = C.Mint))
                        CatIcon(a.icon, a.color, 36)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text((if (a.favorite) "★ " else "") + a.name, color = C.Text, fontSize = 16.sp)
                            Text(money(bal[a.id] ?: 0.0, a.currency), color = C.Dim, fontSize = 13.sp)
                        }
                    }
                }
            }
    }

    if (calcOpen) CalculatorDialog(expr, onClose = { calcOpen = false }) { v ->
        expr = money(v).replace(" ", ""); calcOpen = false
    }
}

@Composable
private fun Label(text: String, modifier: Modifier = Modifier) {
    Text(text, color = C.Dim, fontSize = 13.sp, modifier = modifier.padding(top = 12.dp, bottom = 6.dp))
}

@Composable
private fun HeadTab(text: String, selected: Boolean, onClick: () -> Unit) {
    Column(Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text, color = if (selected) C.Text else C.Dim, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Box(Modifier.width(56.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(if (selected) C.Gold else Color.Transparent))
    }
}

/** Ячейка категории; выбранная — на подложке своего цвета */
@Composable
fun CatCell(name: String, iconKey: String, color: Long, selected: Boolean, onClick: () -> Unit) {
    Column(
        Modifier.padding(3.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(if (selected) C.cat(color).copy(alpha = if (Appearance.softIcons) 0.14f else 1f) else Color.Transparent)
            .border(1.5.dp, if (selected && Appearance.softIcons) C.cat(color) else Color.Transparent, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick).padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (selected && !Appearance.softIcons) Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) {
            Icon(icon(iconKey), null, tint = Color.White, modifier = Modifier.size(34.dp))
        } else CatIcon(iconKey, color, 52)
        Spacer(Modifier.height(4.dp))
        Text(name, color = C.Text, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
    }
}

@Composable
private fun Pill(text: String, selected: Boolean, accent: Boolean = false, onClick: () -> Unit) {
    Text(
        text, color = when { selected -> C.OnAccent; accent -> C.Gold; else -> C.Text }, fontSize = 15.sp, maxLines = 1,
        modifier = Modifier.clip(RoundedCornerShape(20.dp))
            .background(if (selected) C.Mint else Color.Transparent)
            .border(1.dp, if (accent) C.Gold else C.Mint.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp)
    )
}

@Composable
private fun DateChip(top: String, bottom: String, selected: Boolean, onClick: () -> Unit) {
    Column(
        Modifier.clip(RoundedCornerShape(12.dp)).background(if (selected) C.Mint else Color.Transparent)
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val c = if (selected) C.OnAccent else C.Text
        Text(top, color = c, fontSize = 16.sp, fontWeight = FontWeight.Medium)
        Text(bottom, color = c.copy(alpha = 0.8f), fontSize = 13.sp)
    }
}

/** Все категории: поиск, «+» — новая категория (сразу с подкатегориями) */
@Composable
private fun CategoryPicker(
    type: String, cats: List<CategoryEntity>, usage: Map<String, Int>, selected: String?,
    onBack: () -> Unit, onPick: (CategoryEntity) -> Unit
) {
    var query by remember { mutableStateOf<String?>(null) }
    var creating by remember { mutableStateOf(false) }
    val all = orderByUsage(cats.filter { it.type == type }, usage)
    val q = query?.trim().orEmpty()
    // поиск находит и подкатегории: «Такси» → выбирается «Транспорт › Такси»
    val found: List<CategoryEntity> = if (q.isEmpty()) all
        else cats.filter { it.type == type && it.name.contains(q, true) }
    androidx.activity.compose.BackHandler(onBack = onBack)
    Box(Modifier.fillMaxSize().background(C.Bg)) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                    .background(C.Header).statusBarsPadding().padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onBack) { Icon(Icons.Filled.ArrowBack, "Назад", tint = C.Text) }
                if (query == null) Text("Выбрать категорию", color = C.Text, fontSize = 19.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f))
                else BasicField(query!!, { query = it }, "Поиск", Modifier.weight(1f))
                IconButton({ query = if (query == null) "" else null }) {
                    Icon(if (query == null) Icons.Filled.Search else Icons.Filled.Close, "Поиск", tint = C.Text)
                }
            }
            LazyVerticalGrid(GridCells.Fixed(4), contentPadding = PaddingValues(8.dp, 8.dp, 8.dp, 100.dp)) {
                items(found, key = { it.id }) { c ->
                    CatCell(if (c.parentId != null) fullName(c, cats) else c.name, c.icon, c.color, c.id == selected) { onPick(c) }
                }
            }
        }
        FloatingActionButton(
            onClick = { creating = true }, containerColor = C.Gold, contentColor = C.OnAccent, shape = CircleShape,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(20.dp).size(60.dp)
        ) { Icon(Icons.Filled.Add, "Новая категория") }
    }
    if (creating) CategoryDialog(null, type, null, cats, emptyMap(), onSaved = { onPick(it) }) { creating = false }
}

/** Простой калькулятор со скобками. «=» — ответ уходит в сумму операции. */
@Composable
fun CalculatorDialog(initial: String, onClose: () -> Unit, onResult: (Double) -> Unit) {
    var e by remember { mutableStateOf(initial) }
    val preview = calc(e)
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(C.Bg).systemBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)).background(C.Header)
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClose) { Icon(Icons.Filled.ArrowBack, "Назад", tint = C.Text) }
                Text("Калькулятор", color = C.Text, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.weight(1f))
            Text(e.ifEmpty { "0" }, color = C.Dim, fontSize = 26.sp, textAlign = TextAlign.End, maxLines = 2,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp))
            Text(preview?.let { money(Math.round(it * 100) / 100.0) } ?: if (e.isEmpty()) "0" else "…", color = C.Text,
                fontSize = 52.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, maxLines = 1,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp))
            val keys = listOf(
                listOf("C", "(", ")", "÷"),
                listOf("7", "8", "9", "×"),
                listOf("4", "5", "6", "−"),
                listOf("1", "2", "3", "+"),
                listOf(",", "0", "⌫", "=")
            )
            Column(Modifier.padding(12.dp)) {
                keys.forEach { row ->
                    Row(Modifier.fillMaxWidth()) {
                        row.forEach { k ->
                            val op = k in listOf("÷", "×", "−", "+", "(", ")")
                            Box(
                                Modifier.weight(1f).padding(5.dp).height(70.dp).clip(RoundedCornerShape(20.dp))
                                    .background(if (k == "=") C.Gold else C.Card)
                                    .clickable {
                                        when (k) {
                                            "C" -> e = ""
                                            "⌫" -> e = e.dropLast(1)
                                            "=" -> preview?.let { onResult(Math.round(it * 100) / 100.0) }
                                            "," -> if (!e.takeLastWhile { it.isDigit() || it == ',' }.contains(',')) e += if (e.isEmpty() || !e.last().isDigit()) "0," else ","
                                            "÷", "×", "+" -> e = if (e.isNotEmpty() && e.last() in "÷×−+") e.dropLast(1) + k else if (e.isEmpty()) e else e + k
                                            "−" -> e = if (e.isNotEmpty() && e.last() in "÷×−+") e.dropLast(1) + k else e + k
                                            else -> if (e.length < 60) e += k
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (k == "⌫") Icon(Icons.Filled.Backspace, "Стереть", tint = C.Text)
                                else Text(k, fontSize = 28.sp, fontWeight = FontWeight.Medium,
                                    color = when { k == "=" -> C.OnAccent; op || k == "C" -> C.Mint; else -> C.Text })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SubChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        text, color = if (selected) C.OnAccent else C.Text, fontSize = 14.sp,
        modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(if (selected) C.Gold else C.CardHi)
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp)
    )
}

@Composable
fun TypeChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        text, color = if (selected) C.OnAccent else C.Dim, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(if (selected) C.Gold else Color.Transparent)
            .clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 8.dp)
    )
}

@Composable
fun BasicField(value: String, onChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier,
               visual: androidx.compose.ui.text.input.VisualTransformation = androidx.compose.ui.text.input.VisualTransformation.None,
               keyboard: androidx.compose.foundation.text.KeyboardOptions = androidx.compose.foundation.text.KeyboardOptions.Default) {
    OutlinedTextField(
        value = value, onValueChange = onChange, singleLine = true, modifier = modifier,
        visualTransformation = visual, keyboardOptions = keyboard,
        placeholder = { Text(hint, color = C.Dim) },
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = C.Mint, unfocusedBorderColor = C.CardHi,
            focusedTextColor = C.Text, unfocusedTextColor = C.Text, cursorColor = C.Mint
        ),
        shape = RoundedCornerShape(12.dp)
    )
}

@Composable
fun Keypad(onKey: (String) -> Unit, onSave: () -> Unit) {
    val rows = listOf(
        listOf("7", "8", "9", "⌫"),
        listOf("4", "5", "6", "+"),
        listOf("1", "2", "3", "−"),
        listOf(",", "0", "00", "✓")
    )
    rows.forEach { row ->
        Row(Modifier.fillMaxWidth()) {
            row.forEach { k ->
                val save = k == "✓"
                Box(
                    Modifier.weight(1f).padding(4.dp).height(56.dp).clip(RoundedCornerShape(16.dp))
                        .background(if (save) C.Gold else C.CardHi)
                        .clickable { if (save) onSave() else onKey(k) },
                    contentAlignment = Alignment.Center
                ) {
                    when (k) {
                        "⌫" -> Icon(Icons.Filled.Backspace, "Стереть", tint = C.Text)
                        "✓" -> Icon(Icons.Filled.Check, "Сохранить", tint = C.OnAccent, modifier = Modifier.size(30.dp))
                        else -> Text(k, color = C.Text, fontSize = 24.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

/**
 * Разделители разрядов в поле суммы (UI-006): «12500*3» показывается как «12 500*3».
 * Меняется только отображение — в выражении остаются цифры как введены; дробная часть после «,»/«.» не группируется.
 */
object GroupDigits : androidx.compose.ui.text.input.VisualTransformation {
    override fun filter(text: androidx.compose.ui.text.AnnotatedString): androidx.compose.ui.text.input.TransformedText {
        val src = text.text
        val out = StringBuilder()
        val o2t = IntArray(src.length + 1)
        var i = 0
        while (i < src.length) {
            if (src[i].isDigit() && (i == 0 || src[i - 1] !in ".,")) {
                var j = i; while (j < src.length && src[j].isDigit()) j++
                val n = j - i
                for (k in i until j) {
                    if (k > i && (j - k) % 3 == 0 && n > 3) out.append(' ')
                    o2t[k] = out.length; out.append(src[k])
                }
                i = j
            } else if (src[i].isDigit()) {
                // дробная часть: без группировки
                var j = i; while (j < src.length && src[j].isDigit()) { o2t[j] = out.length; out.append(src[j]); j++ }
                i = j
            } else { o2t[i] = out.length; out.append(src[i]); i++ }
        }
        o2t[src.length] = out.length
        val t2o = IntArray(out.length + 1)
        // курсор в показанном тексте → позиция в исходном: сколько исходных символов стоит левее
        var k = 0
        for (t in 0..out.length) { while (k < src.length && o2t[k] < t) k++; t2o[t] = k }
        return androidx.compose.ui.text.input.TransformedText(androidx.compose.ui.text.AnnotatedString(out.toString()),
            object : androidx.compose.ui.text.input.OffsetMapping {
                override fun originalToTransformed(offset: Int) = o2t[offset.coerceIn(0, src.length)]
                override fun transformedToOriginal(offset: Int) = t2o[offset.coerceIn(0, out.length)]
            })
    }
}
