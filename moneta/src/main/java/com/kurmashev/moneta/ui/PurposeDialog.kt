package com.kurmashev.moneta.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kurmashev.moneta.data.*

/** DAILY-003: выбрать назначение покупки. Меняются только метки — сама операция не меняется. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PurposeDialog(op: OperationEntity, cats: List<CategoryEntity>, onClose: (changed: Boolean) -> Unit) {
    val ctx = LocalContext.current
    var all by remember { mutableStateOf(Purpose.all(ctx)) }
    var picked by remember { mutableStateOf(Purpose.of(ctx, op.id)) }
    var adding by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }
    AlertDialog(onDismissRequest = { onClose(false) }, containerColor = C.Sheet,
        title = { Text("Назначение покупки", color = C.Text) },
        text = {
            Column {
                Text("Необязательно. Можно выбрать несколько. Сумма, категория и счёт не меняются.", color = C.Dim, fontSize = 13.sp)
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    (all + picked.filter { p -> all.none { it.equals(p, true) } }).forEach { l ->
                        val on = l in picked
                        Text(l, color = if (on) C.OnAccent else C.Text, fontSize = 13.sp,
                            modifier = Modifier.clip(RoundedCornerShape(50)).background(if (on) C.Gold else C.CardHi)
                                .clickable { picked = if (on) picked - l else picked + l }.padding(horizontal = 12.dp, vertical = 7.dp))
                    }
                    if (!adding) Text("+ своя", color = C.Gold, fontSize = 13.sp,
                        modifier = Modifier.clip(RoundedCornerShape(50)).clickable { adding = true }.padding(horizontal = 12.dp, vertical = 7.dp))
                }
                if (adding) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(name, { name = it.take(Purpose.MAX_LEN); err = null }, singleLine = true,
                        label = { Text("Новая метка") }, isError = err != null,
                        supportingText = { err?.let { Text(it) } }, modifier = Modifier.fillMaxWidth())
                    TextButton({
                        val e = Purpose.addCustom(ctx, name, cats)
                        if (e != null) err = e else { picked = picked + name.trim(); all = Purpose.all(ctx); name = ""; adding = false }
                    }) { Text("Добавить", color = C.Gold) }
                }
            }
        },
        confirmButton = { TextButton({ Purpose.set(ctx, op.id, picked); onClose(true) }) { Text("Сохранить", color = C.Gold) } },
        dismissButton = { TextButton({ onClose(false) }) { Text("Отмена", color = C.Dim) } })
}
