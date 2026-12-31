package com.kurmashev.moneta.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.room.withTransaction
import com.kurmashev.moneta.MonetaApp
import com.kurmashev.moneta.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Импорт выгрузки xlsx (листы «Расходы», «Доходы», «Переводы»).
 * После импорта — ввод текущих остатков: начальный остаток счёта рассчитывается сам.
 */
@Composable
fun ImportScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val dao = MonetaApp.dao
    val base = MonetaApp.instance.prefs.baseCurrency
    val scope = rememberCoroutineScope()

    var status by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<ImportResult?>(null) }
    var saved by remember { mutableStateOf(false) }

    val accounts by Store.accounts.collectAsState()
    val ops by Store.ops.collectAsState()
    val transfers by Store.transfers.collectAsState()
    val bal by Store.balances.collectAsState()
    val inputs = remember { mutableStateMapOf<String, String>() }
    var replace by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }

    var askRate by remember { mutableStateOf<RateAsk?>(null) }
    val manualRates = remember { mutableStateMapOf<String, Double>() }

    fun run(uri: Uri) {
        val wipe = replace
        error = null; result = null; saved = false
        status = "Читаю файл…"
        scope.launch {
            try {
                val parsed = withContext(Dispatchers.IO) {
                    val sheets = ctx.contentResolver.openInputStream(uri)!!.use { XlsxReader.read(it) }
                    ImportParser.parse(sheets)
                }
                if (parsed.ops.isEmpty() && parsed.transfers.isEmpty()) {
                    error = "В файле не найдено листов «Расходы», «Доходы» или «Переводы» с колонкой «Дата»"
                } else if (!wipe) {
                    result = Importer.apply(dao, parsed, base, manualRates.toMap()) { status = it }
                } else {
                    // курсы для чужой валюты учёта качаем заранее — внутри транзакции сеть не нужна
                    if (parsed.fileBase != base) {
                        status = "Курсы валют…"
                        parsed.ops.filter { it.currency.isNotEmpty() && it.currency != base }
                            .distinctBy { Rates.day(it.date) to it.currency }
                            .forEach { Rates.rate(dao, it.date, it.currency, base) }
                    }
                    status = "Удаляю старые данные…"
                    val (r, accMap) = MonetaApp.instance.db.withTransaction {
                        val old = Importer.wipeAll(dao)
                        val r = Importer.apply(dao, parsed, base, manualRates.toMap()) { status = it }
                        r to Importer.relink(dao, old)
                    }
                    val pr = MonetaApp.instance.prefs
                    pr.activeTripId = ""
                    pr.homeAccountId = accMap[pr.homeAccountId] ?: ""
                    pr.lastAccountId = accMap[pr.lastAccountId] ?: ""
                    result = r
                }
            } catch (e: Importer.NoRate) {
                // ничего не записано; после ввода курса тот же файл импортируется заново
                error = "Импорт не выполнен: ${e.message}"
                askRate = RateAsk(e.from, e.to) { r -> manualRates[e.from] = r; replace = wipe; run(uri) }
            } catch (e: Exception) {
                error = "Не удалось прочитать файл: ${e.message}"
            }
            status = null
        }
    }

    askRate?.let { a -> RateAskDialog(a) { askRate = null } }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) run(uri)
    }

    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false }, containerColor = C.Sheet,
        title = { Text("Заменить все данные?", color = C.Text) },
        text = {
            Text("Будут удалены все операции, переводы, счета, категории, бюджеты, поездки и чеки — " +
                "в приложении и в Google Таблице. Вместо них загрузится выбранный файл.\n\n" +
                "Правила пушей и магазинов сохранятся и привяжутся к счетам и категориям с теми же названиями. " +
                "Резервные копии на Google Диске остаются.", color = C.Dim)
        },
        confirmButton = {
            TextButton({ confirm = false; picker.launch(XLSX_TYPES) }) { Text("Выбрать файл и заменить", color = C.Expense) }
        },
        dismissButton = { TextButton({ confirm = false }) { Text("Отмена", color = C.Mint) } }
    )

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                .background(C.Header).statusBarsPadding().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onBack) { Icon(Icons.Filled.ArrowBack, "Назад", tint = C.Text) }
            Text("Импорт", color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        }

        LazyColumn(Modifier.imePadding(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                InfoCard("Из другого приложения учёта финансов",
                    "Выберите файл Excel (.xlsx) с листами «Расходы», «Доходы» и «Переводы». " +
                        "Категории и счета, которых ещё нет, создадутся сами. Повторный импорт того же файла " +
                        "не создаст дубликатов — можно докачивать новые выгрузки.")
            }
            item {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Card).padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Заменить все данные", color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            if (replace) "Всё, что сейчас есть в приложении, удалится и заменится данными из файла"
                            else "Выключено — файл добавится к текущим данным",
                            color = if (replace) C.Expense else C.Dim, fontSize = 13.sp
                        )
                    }
                    Switch(replace, { replace = it }, enabled = status == null)
                }
            }
            item {
                Button(
                    onClick = {
                        if (replace) confirm = true
                        else picker.launch(XLSX_TYPES)
                    },
                    enabled = status == null,
                    modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.FileOpen, null); Spacer(Modifier.width(8.dp)); Text("Выбрать файл .xlsx")
                }
            }
            status?.let { s ->
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(color = C.Gold, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(12.dp)); Text(s, color = C.Text)
                    }
                }
            }
            error?.let { e -> item { Text(e, color = C.Expense) } }

            result?.let { r ->
                item {
                    InfoCard("Готово ✓",
                        "Расходов: ${r.expenses}\nДоходов: ${r.incomes}\nПереводов: ${r.transfers}\n" +
                            "Пропущено (уже были): ${r.skipped}\n" +
                            "Новых категорий: ${r.newCategories}, новых счетов: ${r.newAccounts}")
                }
                if (r.accountIds.isNotEmpty() && !saved) {
                    item {
                        InfoCard("Текущие остатки",
                            "В выгрузке нет начальных остатков. Впишите, сколько СЕЙЧАС на каждом счёте — " +
                                "приложение само рассчитает начальный остаток. Пустое поле — оставить как есть.")
                    }
                    val list = accounts.filter { it.id in r.accountIds }
                    items(list, key = { it.id }) { a ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Card).padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CatIcon(a.icon, a.color, 36)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(a.name, color = C.Text, fontSize = 15.sp)
                                Text("по операциям: ${money(bal[a.id] ?: 0.0, a.currency)}", color = C.Dim, fontSize = 12.sp)
                            }
                            BasicField(inputs[a.id] ?: "", { inputs[a.id] = it }, symbol(a.currency), Modifier.width(130.dp))
                        }
                    }
                    item {
                        Button(
                            onClick = {
                                scope.launch {
                                    val upd = list.mapNotNull { a ->
                                        val want = evalExpr(inputs[a.id] ?: "") ?: return@mapNotNull null
                                        val now = bal[a.id] ?: 0.0
                                        a.copy(initialBalance = a.initialBalance + (want - now), updatedAt = System.currentTimeMillis())
                                    }
                                    dao.upsertAccounts(upd)
                                    saved = true
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(14.dp)
                        ) { Text("Сохранить остатки") }
                    }
                }
                if (saved) item { InfoCard("Остатки сохранены ✓", "Балансы счетов теперь совпадают с реальными.") }
            }
        }
    }
}

private val XLSX_TYPES = arrayOf(
    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
    "application/octet-stream", "application/zip"
)

@Composable
private fun InfoCard(title: String, text: String) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Card).padding(14.dp)) {
        Text(title, color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(text, color = C.Dim, fontSize = 14.sp)
    }
}
