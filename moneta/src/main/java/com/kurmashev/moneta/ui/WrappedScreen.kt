package com.kurmashev.moneta.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.kurmashev.moneta.MonetaApp
import com.kurmashev.moneta.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** ZENI Wrapped (WRAPPED-001): итоги за день, неделю, месяц, квартал, год и всё время. Только чтение. */
@Composable
fun WrappedScreen(onBack: () -> Unit) {
    val ops by Store.ops.collectAsState()
    val cats by Store.categories.collectAsState()
    val trips by Store.trips.collectAsState()
    val base = MonetaApp.instance.prefs.baseCurrency
    var receipts by remember { mutableStateOf<List<ReceiptEntity>?>(null) }
    LaunchedEffect(Unit) { receipts = try { MonetaApp.dao.receiptsOnce() } catch (_: Exception) { emptyList() } }
    var span by rememberSaveable { mutableStateOf(Wrapped.Span.YEAR) }
    var offset by rememberSaveable(span) { mutableStateOf(0) }
    val ctx = LocalContext.current
    val labels = remember { Purpose.allOps(ctx) }
    // Расчёт — в фоне и один раз, когда чеки прочитаны (PERF-002). Название периода берётся из результата:
    // подпись и карточки меняются вместе, под новым периодом не бывает прежних чисел
    val rs0 = receipts; val span0 = span; val offset0 = offset
    val view = rememberInBackground(ops, cats, rs0, trips, span0, offset0) {
        rs0?.let { rs ->
            val p = Wrapped.period(span0, offset0, ops)
            p to Wrapped.cards(p, ops, cats, rs, trips, labels) { money(it, base) }
        }
    }
    val period = view?.first
    val cards = view?.second.orEmpty()
    var share by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(C.Bg)) {
        ZeniTop("ZENI Wrapped", "итоги по вашим записям", onBack) {
            if (cards.isNotEmpty()) IconButton({ share = true }) { Icon(Icons.Filled.Share, "Сохранить картинкой", tint = C.Text) }
        }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Wrapped.Span.values().forEach { s ->
                    val on = s == span
                    Text(s.title, color = if (on) C.OnAccent else C.Text, fontSize = 13.sp,
                        modifier = Modifier.clip(RoundedCornerShape(50)).background(if (on) C.Gold else C.Card)
                            .clickable { span = s }.padding(horizontal = 14.dp, vertical = 7.dp))
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (span != Wrapped.Span.ALL) IconButton({ offset -= 1 }) { Icon(Icons.Filled.ChevronLeft, "Раньше", tint = C.Text) }
                Text(period?.label ?: "", color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f).padding(start = 4.dp))
                if (span != Wrapped.Span.ALL && offset < 0) IconButton({ offset += 1 }) { Icon(Icons.Filled.ChevronRight, "Позже", tint = C.Text) }
            }
            if (view == null) Text("Считаю…", color = C.Dim, fontSize = 14.sp, modifier = Modifier.padding(16.dp))
            else if (cards.isEmpty()) ZCard { Text("За этот период пока нет записей.", color = C.Dim) }
            cards.forEachIndexed { i, c ->
                ZCard {
                    Text(c.label.uppercase(), color = C.Gold, fontSize = 11.sp, letterSpacing = 0.6.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(c.value, color = C.Text, fontSize = 34.sp, fontWeight = FontWeight.Bold)
                    Text(c.title, color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Text(c.note, color = C.Dim, fontSize = 13.sp)
                    Spacer(Modifier.height(10.dp))
                    Text("ZENI WRAPPED / %02d".format(i + 1), color = C.Dim, fontSize = 10.sp, letterSpacing = 0.6.sp)
                }
            }
            if (cards.size in 1..2) Text("Истории за этот период мало, поэтому карточек немного. Карточки без данных не показываются.",
                color = C.Dim, fontSize = 12.sp)
            else if (cards.isNotEmpty()) Text("Показаны только карточки, для которых хватает ваших данных за период.", color = C.Dim, fontSize = 12.sp)
            Spacer(Modifier.navigationBarsPadding().height(16.dp))
        }
    }
    if (share && period != null) WrappedShareDialog(period, ops, cats, receipts.orEmpty(), trips, base, labels) { share = false }
}

/** Экспорт картинкой: по умолчанию все суммы скрыты, показать их — отдельной галочкой */
@Composable
private fun WrappedShareDialog(
    period: Wrapped.Period, ops: List<OperationEntity>, cats: List<CategoryEntity>, receipts: List<ReceiptEntity>,
    trips: List<TripEntity>, base: String, labels: Map<String, Set<String>>, onClose: () -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var amounts by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    AlertDialog(onDismissRequest = onClose, containerColor = C.Sheet,
        title = { Text("Сохранить картинкой", color = C.Text) },
        text = {
            Column {
                Text("Картинка остаётся у вас: приложение её никуда не отправляет, вы сами выбираете, куда сохранить или кому показать.",
                    color = C.Dim, fontSize = 13.sp)
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 10.dp).clickable { amounts = !amounts }) {
                    Checkbox(amounts, { amounts = it })
                    Text("Показывать суммы", color = C.Text)
                }
                Text(if (amounts) "Суммы будут видны на картинке." else "Суммы будут заменены на «скрыто».", color = C.Dim, fontSize = 12.sp)
            }
        },
        confirmButton = {
            TextButton({
                busy = true
                scope.launch {
                    try {
                        val file = withContext(Dispatchers.Default) {
                            val fmt: (Double) -> String = if (amounts) { v -> moneyRaw(v, base) } else { _ -> WrappedImage.HIDDEN }
                            val cards = WrappedImage.forExport(Wrapped.cards(period, ops, cats, receipts, trips, labels, fmt), amounts)
                            WrappedImage.save(ctx, period, cards)
                        }
                        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", file)
                        ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("image/png")
                            .putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), "Сохранить или отправить"))
                        onClose()
                    } catch (e: Exception) {
                        Toast.makeText(ctx, "Не получилось: ${e.message}", Toast.LENGTH_LONG).show()
                    } finally { busy = false }
                }
            }, enabled = !busy) { Text(if (busy) "Готовлю…" else "Сохранить", color = C.Gold) }
        },
        dismissButton = { TextButton(onClose) { Text("Отмена", color = C.Dim) } })
}

/** Рисует карточки Wrapped в одну PNG-картинку (1080 px шириной) */
object WrappedImage {
    const val HIDDEN = "скрыто"
    private const val W = 1080
    private const val PAD = 64f

    /** Без сумм карточки «финансовый результат» и «средняя покупка» теряют смысл и выдают знак разницы — их не кладём */
    fun forExport(cards: List<Wrapped.Card>, amounts: Boolean): List<Wrapped.Card> =
        if (amounts) cards else cards.filter { it.id != "result" && it.id != "avg" }

    fun render(period: Wrapped.Period, cards: List<Wrapped.Card>): Bitmap {
        val bg = C.Bg.toArgb(); val card = C.Card.toArgb(); val gold = C.Gold.toArgb(); val text = C.Text.toArgb(); val dim = C.Dim.toArgb()
        fun tp(size: Float, color: Int, bold: Boolean = false) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size; this.color = color; typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        }
        val inner = (W - PAD * 4).toInt()
        fun layout(s: String, p: TextPaint) = StaticLayout.Builder.obtain(s, 0, s.length, p, inner).setAlignment(Layout.Alignment.ALIGN_NORMAL).build()
        val label = tp(30f, gold, true); val value = tp(96f, text, true); val title = tp(42f, text, true); val note = tp(36f, dim)
        val blocks = cards.map { c -> listOf(layout(c.label.uppercase(), label), layout(c.value, value), layout(c.title, title), layout(c.note, note)) }
        val heights = blocks.map { b -> b.sumOf { it.height } + 3 * 16 + PAD.toInt() * 2 }
        val head = 220
        val h = head + heights.sum() + heights.size * 32 + 140
        val bmp = Bitmap.createBitmap(W, h, Bitmap.Config.ARGB_8888)
        val cv = Canvas(bmp)
        cv.drawColor(bg)
        cv.drawText("ZENI WRAPPED", PAD, 110f, tp(40f, gold, true))
        cv.drawText(period.label, PAD, 175f, tp(52f, text, true))
        var y = head.toFloat()
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = card }
        blocks.forEachIndexed { i, b ->
            cv.drawRoundRect(RectF(PAD, y, W - PAD, y + heights[i]), 40f, 40f, fill)
            var ty = y + PAD
            b.forEach { l -> cv.save(); cv.translate(PAD * 2, ty); l.draw(cv); cv.restore(); ty += l.height + 16 }
            y += heights[i] + 32
        }
        cv.drawText("Сделано в ZENI по моим записям", PAD, y + 60f, tp(30f, dim))
        return bmp
    }

    fun save(ctx: Context, period: Wrapped.Period, cards: List<Wrapped.Card>): File {
        val dir = File(ctx.cacheDir, "exports").apply { mkdirs() }
        dir.listFiles()?.filter { it.name.startsWith("ZENI Wrapped") }?.forEach { it.delete() }
        val f = File(dir, "ZENI Wrapped ${period.label.replace('/', '-')}.png")
        val bmp = render(period, cards)
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bmp.recycle()
        return f
    }
}
