package com.kurmashev.moneta.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kurmashev.moneta.data.*
import kotlinx.coroutines.launch

/**
 * FIN-001. Подтверждение удаления финансовой операции — единое для операций (расход, доход, в т. ч. из чека и уведомления)
 * и переводов. Нажатие на корзину только открывает окно; данные меняются после «Удалить». Логика превью — без UI, тестируется.
 */
object DeletePreview {
    /** Изменение остатка одного счёта после удаления (в валюте счёта) */
    data class Effect(val account: String, val delta: Double, val currency: String)

    data class Info(
        val kind: String,                 // «Расход», «Доход», «Перевод»
        val title: String,                // категория / «Перевод»
        val subtitle: String,             // подкатегория · счёт / откуда → куда
        val amount: Double, val currency: String, val sign: Int,   // знак суммы в карточке: −1 расход, +1 доход, 0 перевод
        val date: Long,
        val effects: List<Effect>,
        val note: String? = null,          // связь с чеком / уведомлением банка
        val icon: String = "", val color: Long = 0
    )

    fun of(op: OperationEntity, cats: List<CategoryEntity>, accounts: List<AccountEntity>): Info {
        val cat = cats.firstOrNull { it.id == op.categoryId }
        val parent = cat?.parentId?.let { p -> cats.firstOrNull { it.id == p } }
        val acc = accounts.firstOrNull { it.id == op.accountId }
        val income = op.type == OpType.INCOME
        val (title, sub) = if (parent != null) parent.name to cat.name else (cat?.name ?: "Без категории") to null
        val accName = acc?.name ?: "счёт"
        // остаток меняется в валюте счёта; операция в другой валюте — по её сумме в валюте операции (как в приложении)
        val delta = if (income) -op.amount else op.amount
        val note = when {
            op.receiptId != null -> "Операция из чека. Чек и другие его позиции останутся — удалить чек целиком можно на экране чека."
            op.source == Source.PUSH -> "Операция из уведомления банка. Повторно из этого же уведомления она не создастся."
            else -> null
        }
        return Info(if (income) "Доход" else "Расход", title, listOfNotNull(sub, accName).joinToString(" · "),
            op.amount, op.currency, if (income) 1 else -1, op.date, listOf(Effect(accName, delta, op.currency)), note,
            cat?.icon ?: "", cat?.color ?: 0)
    }

    fun ofTransfer(t: TransferEntity, fee: OperationEntity?, accounts: List<AccountEntity>): Info {
        val from = accounts.firstOrNull { it.id == t.fromAccountId }
        val to = accounts.firstOrNull { it.id == t.toAccountId }
        val fromCur = from?.currency ?: ""; val toCur = to?.currency ?: fromCur
        val effects = listOf(
            Effect(from?.name ?: "счёт", t.fromAmount + (fee?.amount ?: 0.0), fromCur),
            Effect(to?.name ?: "счёт", -t.toAmount, toCur))
        return Info("Перевод", "Перевод", "${from?.name ?: "—"} → ${to?.name ?: "—"}", t.fromAmount, fromCur, 0, t.date, effects,
            if (fee != null) "Комиссия ${moneyRaw(fee.amount, fee.currency)} удалится вместе с переводом." else null)
    }
}

/** Окно «Удалить операцию?»: «Отмена», «Назад» и нажатие мимо окна ничего не меняют; повторное нажатие «Удалить» не обрабатывается */
@Composable
fun DeleteOperationDialog(info: DeletePreview.Info, onDismiss: () -> Unit, onConfirm: suspend () -> Unit) {
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    var busy by remember { mutableStateOf(false) }
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, tween(Motion.RELEASE + 90, easing = Motion.Ease)) }
    val red = C.Expense
    Dialog(onDismissRequest = { if (!busy) onDismiss() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.padding(horizontal = 20.dp).fillMaxWidth().alpha(appear.value).scale(0.94f + 0.06f * appear.value)
                .clip(RoundedCornerShape(28.dp)).background(C.Bg).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(Modifier.size(64.dp).clip(CircleShape).background(red.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.DeleteOutline, null, tint = red, modifier = Modifier.size(32.dp))
            }
            Spacer(Modifier.height(14.dp))
            Text(if (info.sign == 0) "Удалить перевод?" else "Удалить операцию?", color = C.Text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(if (info.sign == 0) "Перевод будет удалён из истории, остатки обоих счетов пересчитаны."
                else "Операция будет удалена из финансовой истории, а остаток счёта пересчитан.",
                color = C.Dim, fontSize = 14.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(16.dp))
            // карточка операции
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(C.Card).padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (info.sign == 0) Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(C.CardHi), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.SwapHoriz, null, tint = C.Text)
                    } else CatIcon(info.icon, info.color, 44)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(info.title, color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${info.kind} · ${info.subtitle}", color = C.Dim, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(dayTitle(info.date), color = C.Dim, fontSize = 13.sp)
                    }
                    Spacer(Modifier.width(8.dp))
                    val amountColor = when (info.sign) { 1 -> C.Income; -1 -> C.Expense; else -> C.Text }
                    val prefix = when (info.sign) { 1 -> "+"; -1 -> "−"; else -> "" }
                    Text(prefix + money(info.amount, info.currency), color = amountColor, fontSize = 17.sp, fontWeight = FontWeight.Bold, style = Tnum)
                }
                HorizontalDivider(Modifier.padding(vertical = 12.dp), color = C.CardHi)
                info.effects.forEach { e ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(if (info.effects.size == 1) "Изменение остатка" else "Остаток · ${e.account}", color = C.Dim, fontSize = 14.sp,
                            modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text((if (e.delta >= 0) "+" else "−") + money(kotlin.math.abs(e.delta), e.currency),
                            color = if (e.delta >= 0) C.Income else C.Expense, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, style = Tnum)
                    }
                }
                info.note?.let { Text(it, color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp)) }
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = { if (!busy) onDismiss() }, enabled = !busy, modifier = Modifier.weight(1f).height(52.dp),
                    shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = C.Sheet, contentColor = C.Text)) {
                    Text("Отмена", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }
                Button(onClick = {
                    if (busy) return@Button
                    busy = true
                    Haptic.success(view)                       // системный отклик: выключен в настройках телефона — не сработает
                    scope.launch { try { onConfirm() } finally { onDismiss() } }
                }, enabled = !busy, modifier = Modifier.weight(1f).height(52.dp), shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = red, contentColor = Color.White,
                        disabledContainerColor = red.copy(alpha = 0.5f), disabledContentColor = Color.White)) {
                    Text("Удалить", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
