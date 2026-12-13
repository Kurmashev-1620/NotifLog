package com.kurmashev.moneta.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kurmashev.moneta.Env
import com.kurmashev.moneta.MonetaApp
import com.kurmashev.moneta.data.DevSeed
import kotlinx.coroutines.launch

/**
 * Панель ZENI DEV на экране «Состояние ZENI»: что это за сборка, переключатель обработки уведомлений банков и
 * тестовый набор данных (DEV-002). В основной ZENI не показывается и не работает.
 */
@Composable
fun DevPanel() {
    if (!Env.DEV) return
    val app = MonetaApp.instance
    val prefs = app.prefs
    val scope = rememberCoroutineScope()
    var push by remember { mutableStateOf(prefs.devPushOn) }
    var ask by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf("") }
    val dbv = remember { runCatching { app.db.openHelper.readableDatabase.version }.getOrDefault(0) }

    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Card).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("ZENI DEV — тестовая сборка", color = C.Gold, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Text("Версия ${com.kurmashev.moneta.BuildConfig.VERSION_NAME}, сборка ${com.kurmashev.moneta.BuildConfig.VERSION_CODE}", color = C.Text, fontSize = 13.sp)
        Text("Ветка ${com.kurmashev.moneta.BuildConfig.GIT_BRANCH} · коммит ${com.kurmashev.moneta.BuildConfig.GIT_SHA} · база Room v$dbv", color = C.Dim, fontSize = 12.sp)
        Text("Отдельное приложение: своя база, свои настройки, свои файлы на Google Диске. Обновления из GitHub выключены.",
            color = C.Dim, fontSize = 12.sp)
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text("Обрабатывать уведомления банков", color = C.Text, fontSize = 13.sp, modifier = Modifier.weight(1f))
            Switch(push, { push = it; prefs.devPushOn = it })
        }
        Spacer(Modifier.height(4.dp))
        Button({ ask = true }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
            Text(if (busy) "Создаю…" else "Очистить и создать тестовый набор")
        }
        if (result.isNotEmpty()) Text(result, color = C.Dim, fontSize = 12.sp)
    }

    if (ask) AlertDialog(
        onDismissRequest = { ask = false },
        title = { Text("Тестовый набор") },
        text = { Text("Все данные ZENI DEV будут удалены и заменены вымышленными: счета в нескольких валютах, операции, переводы, " +
            "чеки, уведомления, продавцы, товары, путешествие, бюджеты, регулярные платежи. Основная ZENI не затрагивается.") },
        confirmButton = { TextButton({
            ask = false; busy = true
            scope.launch {
                result = try {
                    val base = prefs.baseCurrency.ifEmpty { "KZT" }.also { prefs.baseCurrency = it }
                    val s = DevSeed.recreate(app.db, base)
                    "Создано: счетов ${s.accounts}, операций ${s.operations}, переводов ${s.transfers}, чеков ${s.receipts}, " +
                        "уведомлений ${s.notifications}, продавцов ${s.merchants}, товаров ${s.products}, поездок ${s.trips}, " +
                        "бюджетов ${s.budgets}, регулярных ${s.recurring}, категорий ${s.categories}"
                } catch (e: Exception) { "Ошибка: ${e.message}" }
                busy = false
            }
        }) { Text("Очистить и создать") } },
        dismissButton = { TextButton({ ask = false }) { Text("Отмена") } }
    )
}
