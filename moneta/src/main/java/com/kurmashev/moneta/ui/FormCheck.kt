package com.kurmashev.moneta.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.sp
import com.kurmashev.moneta.data.evalExpr

/** Проверка сумм в формах: понятная причина под полем вместо молчаливого отказа */
object FormCheck {
    /** Начальный остаток: пусто — 0, минус допустим (кредитка); null — текст не число, сохранять нельзя */
    fun initialBalance(text: String): Double? = if (text.isBlank()) 0.0 else evalExpr(text)

    /** Почему сумма не подходит; null — всё в порядке. Пустое поле — ошибка только после попытки сохранить */
    fun amountError(text: String, tried: Boolean): String? {
        if (text.isBlank()) return if (tried) "Введите сумму" else null
        val v = evalExpr(text) ?: return "Проверьте сумму"
        return if (v > 0) null else "Сумма должна быть больше нуля"
    }
}

/** Причина под полем; null — ничего не занимает */
@Composable
fun FieldError(text: String?) {
    if (text != null) Text(text, color = C.Expense, fontSize = 12.sp)
}

/** Короткое подтверждение необратимого действия — одно на все формы */
@Composable
fun ConfirmDialog(title: String, text: String, action: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(onDismissRequest = onDismiss, containerColor = C.Sheet,
        title = { Text(title, color = C.Text) },
        text = { Text(text, color = C.Dim) },
        confirmButton = { TextButton({ onDismiss(); onConfirm() }) { Text(action, color = C.Expense) } },
        dismissButton = { TextButton(onDismiss) { Text("Отмена", color = C.Dim) } })
}
