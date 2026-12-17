package com.kurmashev.moneta.ui

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kurmashev.moneta.update.Release
import com.kurmashev.moneta.update.Updater
import kotlinx.coroutines.launch

/** Найденное обновление (показывается диалогом поверх любого экрана) */
object UpdateState {
    var release by mutableStateOf<Release?>(null)
}

/** Проверка при запуске и по кнопке «Проверить обновления» */
suspend fun checkUpdate(ctx: android.content.Context, manual: Boolean) {
    try {
        val r = Updater.check(ctx)
        // ZENI Status: когда последний раз удалось проверить обновления
        com.kurmashev.moneta.data.Setup.updateCheckAt = System.currentTimeMillis()
        com.kurmashev.moneta.data.Setup.updateCheckOk = true
        if (r != null) UpdateState.release = r
        else if (manual) Toast.makeText(ctx, "У вас последняя версия", Toast.LENGTH_SHORT).show()
    } catch (e: Exception) {
        try { com.kurmashev.moneta.data.Setup.updateCheckOk = false } catch (_: Exception) {}
        if (manual) Toast.makeText(ctx, "Не удалось проверить: ${e.message ?: "нет связи"}", Toast.LENGTH_LONG).show()
    }
}

@Composable
fun UpdateDialog() {
    val r = UpdateState.release ?: return
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var progress by remember { mutableStateOf<Float?>(null) }
    var needPermission by remember { mutableStateOf(false) }

    fun start() {
        if (!Updater.canInstall(ctx)) { needPermission = true; Updater.openInstallPermission(ctx); return }
        needPermission = false
        progress = 0f
        scope.launch {
            try {
                val f = Updater.download(ctx, r) { p -> scope.launch { progress = p } }
                progress = null
                Updater.install(ctx, f)
            } catch (e: Exception) {
                progress = null
                Toast.makeText(ctx, "Не удалось скачать: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (progress == null) UpdateState.release = null },
        containerColor = C.Sheet,
        title = { Text("Доступно обновление", color = C.Text) },
        text = {
            Column {
                Text(r.title, color = C.Gold, fontSize = 16.sp)
                Text("сейчас: ${Updater.currentName(ctx)} (сборка ${Updater.currentCode(ctx)})", color = C.Dim, fontSize = 12.sp)
                Spacer(Modifier.height(10.dp))
                if (r.notes.isNotBlank()) Column(Modifier.heightIn(max = 220.dp).verticalScroll(rememberScrollState())) {
                    Text(r.notes, color = C.Text, fontSize = 14.sp)
                }
                if (needPermission) {
                    Spacer(Modifier.height(10.dp))
                    Text("Разрешите ZENI устанавливать обновления (переключатель «Разрешить из этого источника»), " +
                        "вернитесь сюда и нажмите «Обновить» ещё раз. Это нужно один раз.", color = C.Dim, fontSize = 13.sp)
                }
                progress?.let {
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(progress = { it }, color = C.Gold, modifier = Modifier.fillMaxWidth())
                    Text("Скачивание… ${(it * 100).toInt()}%", color = C.Dim, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            TextButton({ start() }, enabled = progress == null) { Text("Обновить", color = C.Gold) }
        },
        dismissButton = {
            TextButton({ UpdateState.release = null }, enabled = progress == null) { Text("Позже", color = C.Dim) }
        }
    )
}
