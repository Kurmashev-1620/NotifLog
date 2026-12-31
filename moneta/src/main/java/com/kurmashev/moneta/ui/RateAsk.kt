package com.kurmashev.moneta.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kurmashev.moneta.data.symbol

/** Вопрос о курсе: сколько `to` за 1 `from`. use — продолжить запись с введённым курсом */
class RateAsk(val from: String, val to: String, val use: (Double) -> Unit)

/** Введённый курс или null, если это не положительное число */
internal fun parseRate(s: String): Double? =
    s.trim().replace(" ", "").replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() && it > 0 }

/**
 * Курс не нашёлся (нет интернета или валюта редкая): раньше сумма молча записывалась 1:1 — 45 SGD становились 45 ₸.
 * Теперь без курса ничего не записывается, пока владелец его не введёт.
 */
@Composable
fun RateAskDialog(ask: RateAsk, onClose: () -> Unit) {
    var text by remember(ask) { mutableStateOf("") }
    val rate = parseRate(text)
    AlertDialog(onDismissRequest = onClose, containerColor = C.Sheet,
        title = { Text("Нужен курс", color = C.Text) },
        text = {
            Column {
                Text("Курс ${ask.from} → ${ask.to} не найден. Введите его или подключитесь к интернету и повторите. Пока ничего не записано.",
                    color = C.Dim, fontSize = 13.sp)
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("1 ${symbol(ask.from)} =", color = C.Text)
                    Spacer(Modifier.width(8.dp))
                    BasicField(text, { text = it }, "курс", Modifier.weight(1f), keyboard = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    Text(" ${symbol(ask.to)}", color = C.Text)
                }
            }
        },
        confirmButton = { TextButton({ rate?.let { onClose(); ask.use(it) } }, enabled = rate != null) { Text("Записать", color = if (rate != null) C.Gold else C.Dim) } },
        dismissButton = { TextButton(onClose) { Text("Отмена", color = C.Dim) } })
}
