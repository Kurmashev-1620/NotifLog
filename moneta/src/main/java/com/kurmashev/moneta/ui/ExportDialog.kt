package com.kurmashev.moneta.ui

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.kurmashev.moneta.MonetaApp
import com.kurmashev.moneta.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** «Ещё» → «Экспорт»: период и формат → файл, который можно отправить или сохранить */
@Composable
fun ExportDialog(onClose: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var period by remember { mutableStateOf("month") }
    var busy by remember { mutableStateOf(false) }

    fun export(xlsx: Boolean) {
        busy = true
        scope.launch {
            try {
                val r = when (period) {
                    "month" -> range(PeriodType.MONTH, 0); "prev" -> range(PeriodType.MONTH, -1)
                    "year" -> range(PeriodType.YEAR, 0); else -> DateRange(0, Long.MAX_VALUE, "всё время")
                }
                val file = withContext(Dispatchers.IO) {
                    val base = MonetaApp.instance.prefs.baseCurrency
                    val ops = Store.ops.value.filter { it.date >= r.from && it.date < r.to }
                    val trs = Store.transfers.value.filter { it.date >= r.from && it.date < r.to }
                    val opsT = Export.opsTable(ops, Store.categories.value, Store.accounts.value, Store.trips.value, base)
                    val dir = File(ctx.cacheDir, "exports").apply { mkdirs(); listFiles()?.forEach { it.delete() } }
                    val name = "ZENI ${r.label.replace('/', '-')}"
                    if (xlsx) File(dir, "$name.xlsx").apply {
                        writeBytes(Export.xlsx(listOf("Операции" to opsT, "Переводы" to Export.transfersTable(trs, Store.accounts.value))))
                    } else File(dir, "$name.csv").apply { writeBytes(Export.csv(opsT)) }
                }
                val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", file)
                ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType(
                    if (xlsx) "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" else "text/csv")
                    .putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), "Отправить или сохранить"))
                onClose()
            } catch (e: Exception) {
                Toast.makeText(ctx, "Не получилось: ${e.message}", Toast.LENGTH_LONG).show()
            } finally { busy = false }
        }
    }

    AlertDialog(
        onDismissRequest = onClose, containerColor = C.Sheet,
        title = { Text("Экспорт", color = C.Text) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Период", color = C.Dim, fontSize = 13.sp)
                Row(Modifier.clip(RoundedCornerShape(12.dp))) {
                    listOf("month" to "Месяц", "prev" to "Прошлый", "year" to "Год", "all" to "Всё").forEach { (k, l) -> TypeChip(l, period == k) { period = k } }
                }
                Text("Excel — листы «Операции» и «Переводы». CSV — операции, открывается в Excel и Google Таблицах. " +
                    "Файл можно сохранить, отправить в Telegram или на почту.", color = C.Dim, fontSize = 12.sp)
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth(), color = C.Gold)
            }
        },
        confirmButton = { TextButton({ export(true) }, enabled = !busy) { Text("Excel (.xlsx)", color = C.Gold) } },
        dismissButton = { TextButton({ export(false) }, enabled = !busy) { Text("CSV", color = C.Text) } }
    )
}
