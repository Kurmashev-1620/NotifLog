package com.kurmashev.moneta.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kurmashev.moneta.data.Contrast
import com.kurmashev.moneta.data.Hsl
import com.kurmashev.moneta.data.Hsv
import com.kurmashev.moneta.data.IconLook
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private fun Color.argb(): Long = toArgb().toLong() and 0xFFFFFFFFL
private fun Long.color() = Color(this.toInt())

/** Стиль и форма, которые реально применяются (с учётом «как раньше») */
private fun effStyle(l: IconLook) = l.style ?: if (Appearance.softIcons) IconLook.SOFT else IconLook.SOLID
private fun effShape(l: IconLook) = l.shape ?: when (effStyle(l)) {
    IconLook.SOLID, IconLook.OUTLINE -> IconLook.CIRCLE
    else -> IconLook.ROUNDED
}

/** Цвет, на котором стоит символ — для проверки читаемости */
private fun backdropOf(l: IconLook, base: Long, c2: Long?, c3: Long?, card: Long): Long {
    if (effShape(l) == IconLook.NONE) return card
    return when (effStyle(l)) {
        IconLook.SOLID -> base
        IconLook.GRADIENT -> Contrast.average(listOfNotNull(base, c2 ?: base, c3))
        IconLook.SOFT -> Contrast.blend(base, 0.18, card)
        IconLook.DUO -> Contrast.blend(c2 ?: base, 0.26, card)
        else -> card
    }
}

private fun autoGlyph(l: IconLook, base: Long, back: Long): Long =
    if (effShape(l) != IconLook.NONE && effStyle(l) in listOf(IconLook.SOLID, IconLook.GRADIENT)) Contrast.onColor(back)
    else Contrast.readable(base, back)

/** ICON-002: иконка с оформлением. Без оформления (старые записи) CatIcon рисует как раньше */
@Composable
fun LookIcon(look: IconLook, color: Long, sizeDp: Int) {
    val base = C.cat(color).argb()
    val c2 = look.color2?.let { C.cat(it).argb() }
    val c3 = look.color3?.let { C.cat(it).argb() }
    val card = C.Card.argb()
    val style = effStyle(look); val shapeId = effShape(look)
    val shape: Shape = when (shapeId) {
        IconLook.CIRCLE -> CircleShape
        IconLook.ROUNDED -> RoundedCornerShape((sizeDp * 0.30f).dp)
        IconLook.SQUARE -> RoundedCornerShape((sizeDp * 0.08f).dp)
        else -> RectangleShape
    }
    val none = shapeId == IconLook.NONE
    val back = backdropOf(look, base, c2, c3, card)
    val glyph = (look.glyphColor ?: autoGlyph(look, base, back)).color()
    val bgMod = when {
        none -> Modifier
        style == IconLook.SOLID -> Modifier.background(base.color())
        style == IconLook.SOFT -> Modifier.background(base.color().copy(alpha = if (C.isLight) 0.16f else 0.18f))
        style == IconLook.DUO -> Modifier.background((c2 ?: base).color().copy(alpha = 0.26f)).border(1.dp, (c2 ?: base).color().copy(alpha = 0.55f), shape)
        style == IconLook.OUTLINE -> Modifier.border(1.5.dp, base.color(), shape)
        else -> {
            val cols = listOfNotNull(base, c2 ?: base, c3).map { it.color() }
            val a = Math.toRadians(look.angle.toDouble())
            Modifier.drawBehind {
                val dx = (cos(a) * this.size.width / 2).toFloat(); val dy = (sin(a) * this.size.height / 2).toFloat()
                drawRect(Brush.linearGradient(cols, start = center - Offset(dx, dy), end = center + Offset(dx, dy)))
            }
        }
    }
    Box(Modifier.size(sizeDp.dp).clip(shape).then(bgMod), contentAlignment = Alignment.Center) {
        val v = IconLibrary.vector(look.glyph, look.outlined) ?: icon(look.glyph)
        Icon(v, null, tint = glyph, modifier = Modifier.size((sizeDp * if (none) 0.72f else 0.54f).dp))
    }
}

private fun isCustom(g: String) = g.startsWith("art:") || g.startsWith("img:")

/**
 * ZENI Icon Studio (ICON-001/002, COLOR-001/002) — по макету владельца: предпросмотр, библиотека иконок,
 * оформление, палитра (оттенок, насыщенность, светлота), HEX. Возвращает ключ иконки и основной цвет.
 */
@Composable
fun IconStudio(title: String, initialKey: String, initialColor: Long, onDismiss: () -> Unit, onDone: (String, Long) -> Unit) {
    val ctx = LocalContext.current
    var look by remember { mutableStateOf(IconLook.parse(initialKey)) }
    var color by remember { mutableStateOf(initialColor or 0xFF000000L) }
    var query by remember { mutableStateOf("") }
    var favs by remember { mutableStateOf(StudioPrefs.favIcons(ctx)) }
    val recents = remember { StudioPrefs.recentIcons(ctx) }
    val groups = IconLibrary.GROUPS
    var group by remember {
        mutableStateOf(groups.firstOrNull { g -> g.items.any { it.key == look.glyph } }?.id ?: if (recents.isNotEmpty()) "recent" else groups.first().id)
    }
    var target by remember { mutableStateOf("main") }
    val key = look.encode()
    val custom = isCustom(look.glyph)

    Dialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Surface(Modifier.fillMaxSize(), color = C.Bg) {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onDismiss) { Icon(Icons.Filled.ArrowBack, "Назад", tint = C.Text) }
                    Text("ZENI Icon Studio", color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    TextButton({ StudioPrefs.used(ctx, look, color); onDone(key, color) }) { Text("Готово", color = C.Gold, fontWeight = FontWeight.SemiBold) }
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                    // Предпросмотр
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(C.Card).padding(vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        CatIcon(key, color, 84)
                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (!custom) Icon(IconLibrary.vector(look.glyph, look.outlined) ?: icon(look.glyph), null, tint = C.cat(color), modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(title.ifBlank { "Без названия" }, color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text("#" + IconLook.hex(color).substring(2), color = C.Dim, fontSize = 13.sp)
                    }
                    if (custom) Text("Это свой рисунок или фото — стили к нему не применяются. Выберите иконку ниже, чтобы настроить оформление.",
                        color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))

                    // Библиотека
                    Row(Modifier.padding(top = 18.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Выбрать иконку", color = C.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Text("${IconLibrary.ALL.size}", color = C.Dim, fontSize = 12.sp)
                        if (!custom) IconButton({ StudioPrefs.toggleFavIcon(ctx, look.glyph); favs = StudioPrefs.favIcons(ctx) }) {
                            Icon(if (look.glyph in favs) Icons.Filled.Star else Icons.Filled.StarBorder, "В избранное", tint = if (look.glyph in favs) C.Gold else C.Dim)
                        }
                    }
                    OutlinedTextField(query, { query = it }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Поиск: кофе, такси, pizza…", color = C.Dim) },
                        leadingIcon = { Icon(Icons.Filled.Search, null, tint = C.Dim) },
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = C.Gold, unfocusedBorderColor = C.CardHi,
                            focusedTextColor = C.Text, unfocusedTextColor = C.Text, cursorColor = C.Gold),
                        shape = RoundedCornerShape(14.dp))
                    if (query.isBlank()) Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (recents.isNotEmpty()) ZeniFilterChip("Недавние", group == "recent") { group = "recent" }
                        if (favs.isNotEmpty()) ZeniFilterChip("Избранное", group == "fav") { group = "fav" }
                        groups.forEach { g -> ZeniFilterChip(g.title, group == g.id) { group = g.id } }
                    }
                    val shown: List<String> = when {
                        query.isNotBlank() -> IconLibrary.search(query).take(90).map { it.key }
                        group == "recent" -> recents
                        group == "fav" -> favs
                        else -> groups.firstOrNull { it.id == group }?.items?.map { it.key } ?: emptyList()
                    }.filter { IconLibrary.vector(it) != null }
                    if (shown.isEmpty()) Text(if (query.isNotBlank()) "Ничего не нашлось. Попробуйте другое слово, по-русски или по-английски." else "Пока пусто.",
                        color = C.Dim, fontSize = 13.sp, modifier = Modifier.padding(vertical = 10.dp))
                    shown.chunked(6).forEach { row ->
                        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { k ->
                                val sel = k == look.glyph
                                Box(Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(14.dp)).background(ZC.Elevated)
                                    .border(if (sel) 2.dp else 0.dp, if (sel) C.Gold else Color.Transparent, RoundedCornerShape(14.dp))
                                    .clickable { look = look.withGlyph(k) }, contentAlignment = Alignment.Center) {
                                    Icon(IconLibrary.vector(k, look.outlined) ?: icon(k), null, tint = if (sel) C.Gold else C.Text, modifier = Modifier.size(24.dp))
                                }
                            }
                            repeat(6 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }

                    if (!custom) {
                        // Оформление
                        Text("Оформление", color = C.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 22.dp, bottom = 8.dp))
                        Seg(listOf(IconLook.SOFT to "Мягкий", IconLook.SOLID to "Сплошной", IconLook.GRADIENT to "Градиент",
                            IconLook.OUTLINE to "Контур", IconLook.DUO to "Двухцв."), effStyle(look)) { st ->
                            look = look.copy(style = st, color2 = look.color2 ?: if (st == IconLook.GRADIENT) Hsl.of(color).let { it.copy(h = (it.h + 40) % 360) }.toArgb()
                                else if (st == IconLook.DUO) color else null)
                            if (target in listOf("c2", "c3") && st != IconLook.GRADIENT && st != IconLook.DUO) target = "main"
                        }
                        Text("Форма", color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 14.dp, bottom = 6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            listOf(IconLook.CIRCLE to "Круг", IconLook.ROUNDED to "Скруглённый", IconLook.SQUARE to "Квадрат", IconLook.NONE to "Без подложки").forEach { (sh, label) ->
                                val sel = effShape(look) == sh
                                Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(ZC.Elevated)
                                    .border(if (sel) 2.dp else 0.dp, if (sel) C.Gold else Color.Transparent, RoundedCornerShape(14.dp))
                                    .clickable { look = look.copy(shape = sh, style = look.style ?: effStyle(look)) }.padding(vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally) {
                                    LookIcon(look.copy(shape = sh, style = look.style ?: effStyle(look)), color, 36)
                                    Text(label, color = if (sel) C.Gold else C.Dim, fontSize = 10.sp, maxLines = 1, modifier = Modifier.padding(top = 4.dp))
                                }
                            }
                        }
                        Text("Символ", color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 14.dp, bottom = 6.dp))
                        Seg(listOf(false to "Заполненный", true to "Контурный"), look.outlined) { look = look.copy(outlined = it, style = look.style ?: effStyle(look)) }
                        if (effStyle(look) == IconLook.GRADIENT) {
                            Text("Направление градиента", color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 14.dp, bottom = 6.dp))
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(0 to "→", 45 to "↘", 90 to "↓", 135 to "↘↓", 180 to "←", 225 to "↖", 270 to "↑", 315 to "↗").forEach { (a, t) ->
                                    ZeniFilterChip(if (a == 135) "↘ диаг." else t, look.angle == a) { look = look.copy(angle = a) }
                                }
                            }
                        }

                        // Цвета
                        Text("Цвет", color = C.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 22.dp, bottom = 8.dp))
                        val targets = buildList {
                            add("main" to (if (effStyle(look) == IconLook.GRADIENT) "Цвет 1" else "Основной"))
                            if (effStyle(look) == IconLook.GRADIENT) { add("c2" to "Цвет 2"); add("c3" to "Цвет 3") }
                            if (effStyle(look) == IconLook.DUO) add("c2" to "Подложка")
                            add("glyph" to "Символ")
                        }
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            targets.forEach { (t, l) -> ZeniFilterChip(l, target == t) { target = t } }
                        }
                        val base = C.cat(color).argb()
                        val back = backdropOf(look, base, look.color2?.let { C.cat(it).argb() }, look.color3?.let { C.cat(it).argb() }, C.Card.argb())
                        val auto = autoGlyph(look, base, back)
                        when (target) {
                            "glyph" -> {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                                    Text("Подбирать автоматически, чтобы читался", color = C.Text, fontSize = 14.sp, modifier = Modifier.weight(1f))
                                    Switch(look.glyphColor == null, { on -> look = look.copy(glyphColor = if (on) null else auto, style = look.style ?: effStyle(look)) },
                                        colors = SwitchDefaults.colors(checkedThumbColor = C.OnAccent, checkedTrackColor = C.Gold))
                                }
                                if (look.glyphColor != null) ColorEditor(look.glyphColor!!, allowAlpha = true, ctx = ctx) { look = look.copy(glyphColor = it) }
                            }
                            "c2" -> ColorEditor(look.color2 ?: color, allowAlpha = false, ctx = ctx) { look = look.copy(color2 = it) }
                            "c3" -> {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                                    Text("Третий цвет", color = C.Text, fontSize = 14.sp, modifier = Modifier.weight(1f))
                                    Switch(look.color3 != null, { on -> look = look.copy(color3 = if (on) Hsl.of(look.color2 ?: color).let { it.copy(h = (it.h + 40) % 360) }.toArgb() else null) },
                                        colors = SwitchDefaults.colors(checkedThumbColor = C.OnAccent, checkedTrackColor = C.Gold))
                                }
                                if (look.color3 != null) ColorEditor(look.color3!!, allowAlpha = false, ctx = ctx) { look = look.copy(color3 = it) }
                            }
                            else -> {
                                ColorEditor(color, allowAlpha = false, ctx = ctx) { color = it or 0xFF000000L }
                                Text("Основной цвет используют и графики с диаграммами.", color = C.Dim, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
                            }
                        }
                        // COLOR-002: нечитаемое сочетание
                        val g = look.glyphColor ?: auto
                        if (Contrast.ratio(g or 0xFF000000L, back) < 3.0) Row(Modifier.padding(top = 10.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .background(C.Expense.copy(alpha = 0.12f)).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Warning, null, tint = C.Expense, modifier = Modifier.size(18.dp))
                            Text("Символ плохо читается на подложке", color = C.Text, fontSize = 13.sp, modifier = Modifier.weight(1f).padding(horizontal = 8.dp))
                            TextButton({ look = look.copy(glyphColor = null) }) { Text("Подобрать", color = C.Gold) }
                        }
                        if (!look.plain) TextButton({ look = IconLook(look.glyph, role = look.role) }, Modifier.padding(top = 6.dp)) {
                            Text("Сбросить оформление (как раньше)", color = C.Dim)
                        }
                    }

                    // COLOR-002: предпросмотр там, где иконка встречается
                    Text("Как будет выглядеть", color = C.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 22.dp, bottom = 8.dp))
                    PreviewPlaces(title.ifBlank { "Категория" }, key, color)
                    Spacer(Modifier.height(16.dp))
                    ZeniButton("Готово", Modifier.fillMaxWidth()) { StudioPrefs.used(ctx, look, color); onDone(key, color) }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun <T> Seg(options: List<Pair<T, String>>, selected: T, onPick: (T) -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(ZC.Elevated).padding(3.dp)) {
        options.forEach { (v, l) ->
            val sel = v == selected
            Box(Modifier.weight(1f).clip(RoundedCornerShape(11.dp)).background(if (sel) C.Gold else Color.Transparent)
                .clickable { onPick(v) }.padding(vertical = 9.dp), contentAlignment = Alignment.Center) {
                Text(l, color = if (sel) C.OnAccent else C.Text, fontSize = 12.sp, fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
            }
        }
    }
}

/** Где встречается иконка: главная, операции, категории, добавление, счета, диаграммы */
@Composable
private fun PreviewPlaces(name: String, key: String, color: Long) {
    val col = C.cat(color)
    @Composable fun PlaceCard(label: String, content: @Composable ColumnScope.() -> Unit) {
        Column(Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(16.dp)).background(C.Card).padding(12.dp)) {
            Text(label, color = C.Dim, fontSize = 11.sp, modifier = Modifier.padding(bottom = 8.dp)); content()
        }
    }
    PlaceCard("Главный экран") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CatIcon(key, color, 40); Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(name, color = C.Text, fontSize = 15.sp, maxLines = 1)
                Box(Modifier.padding(top = 6.dp).fillMaxWidth(0.7f).height(5.dp).clip(RoundedCornerShape(3.dp)).background(col))
            }
            Text("•••", color = C.Text, fontSize = 15.sp)
        }
    }
    PlaceCard("Операции и счета") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CatIcon(key, color, 38); Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) { Text(name, color = C.Text, fontSize = 15.sp, maxLines = 1); Text("Сегодня", color = C.Dim, fontSize = 12.sp) }
            Text("−•••", color = C.Expense, fontSize = 15.sp)
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(C.Card).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Добавление", color = C.Dim, fontSize = 11.sp, modifier = Modifier.padding(bottom = 8.dp))
            Box(Modifier.clip(RoundedCornerShape(14.dp)).border(2.dp, C.Gold, RoundedCornerShape(14.dp)).padding(6.dp)) { CatIcon(key, color, 44) }
            Text(name, color = C.Text, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
        }
        Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(C.Card).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Список категорий", color = C.Dim, fontSize = 11.sp, modifier = Modifier.padding(bottom = 8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                CatIcon(key, color, 30); Spacer(Modifier.width(6.dp))
                Icon(Icons.Filled.ChevronRight, null, tint = C.Dim, modifier = Modifier.size(18.dp))
            }
            Text(name, color = C.Text, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
        }
        Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(C.Card).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Диаграммы", color = C.Dim, fontSize = 11.sp, modifier = Modifier.padding(bottom = 8.dp))
            val rest = C.CardHi
            Canvas(Modifier.size(48.dp)) {
                val st = Stroke(9.dp.toPx())
                drawArc(rest, 0f, 360f, false, style = st)
                drawArc(col, -90f, 130f, false, style = st)
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(col)); Spacer(Modifier.width(4.dp))
                Text(name, color = C.Text, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

private val EXTRA_PALETTE = listOf(
    0xFFFFBA1A, 0xFFFFD54F, 0xFFFF8A65, 0xFFFF5252, 0xFFF06292, 0xFFBA68C8, 0xFF7E57C2,
    0xFF42A5F5, 0xFF26C6DA, 0xFF26A69A, 0xFF66BB6A, 0xFF9CCC65, 0xFF8D6E63, 0xFF78909C,
    0xFFFFFFFF, 0xFFBDBDBD, 0xFF616161, 0xFF2A2A2A
)

/**
 * COLOR-001: редактор цвета — ползунки (оттенок, насыщенность, светлота) как на макете, цветовой круг (HSV),
 * RGB с точным вводом, HEX, прозрачность (где допустимо), готовые палитры, недавние и избранные цвета.
 */
@Composable
fun ColorEditor(value: Long, allowAlpha: Boolean, ctx: Context, onChange: (Long) -> Unit) {
    var mode by remember { mutableStateOf(0) }
    // Оттенок и насыщенность помним отдельно: у серого и чёрного их не вычислить обратно из цвета
    var hue by remember { mutableStateOf(Hsl.of(value).h) }
    var favs by remember { mutableStateOf(StudioPrefs.favColors(ctx)) }
    val recent = remember { StudioPrefs.recentColors(ctx) }
    val alpha = ((value shr 24) and 0xFF).toInt()
    fun emit(c: Long) { val hs = Hsl.of(c); if (hs.s > 0.02f && hs.l in 0.02f..0.98f) hue = hs.h; onChange(c) }
    val hsl = Hsl.of(value).let { if (it.s <= 0.02f || it.l !in 0.02f..0.98f) it.copy(h = hue) else it }

    Column(Modifier.padding(top = 10.dp)) {
        Seg(listOf(0 to "Ползунки", 1 to "Круг", 2 to "RGB"), mode) { mode = it }
        Spacer(Modifier.height(12.dp))
        when (mode) {
            0 -> {
                SliderRow("Цветовая палитра", null, Brush.horizontalGradient((0..6).map { Hsl(it * 60f, 1f, 0.5f).toArgb().color() }), hsl.h / 360f) {
                    hue = it * 360f; emit(hsl.copy(h = it * 359.9f).toArgb(alpha))
                }
                SliderRow("Насыщенность", "${(hsl.s * 100).toInt()}%", Brush.horizontalGradient(listOf(hsl.copy(s = 0f).toArgb().color(), hsl.copy(s = 1f).toArgb().color())), hsl.s) {
                    emit(hsl.copy(s = it).toArgb(alpha))
                }
                SliderRow("Светлота", "${(hsl.l * 100).toInt()}%", Brush.horizontalGradient(listOf(Color.Black, hsl.copy(l = 0.5f).toArgb().color(), Color.White)), hsl.l) {
                    emit(hsl.copy(l = it).toArgb(alpha))
                }
            }
            1 -> {
                val hsv = Hsv.of(value).let { if (it.s <= 0.02f || it.v <= 0.02f) it.copy(h = hue) else it }
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Wheel(hsv) { h, s -> hue = h; emit(Hsv(h, s, hsv.v.coerceAtLeast(0.05f)).toArgb(alpha)) }
                }
                SliderRow("Яркость", "${(hsv.v * 100).toInt()}%", Brush.horizontalGradient(listOf(Color.Black, hsv.copy(v = 1f).toArgb().color())), hsv.v) {
                    emit(Hsv(hsv.h, hsv.s, it).toArgb(alpha))
                }
            }
            else -> {
                listOf(Triple("R", 16, Color(0xFFE5534B)), Triple("G", 8, Color(0xFF4CC38A)), Triple("B", 0, Color(0xFF5B8DEF))).forEach { (n, sh, tint) ->
                    val ch = ((value shr sh) and 0xFF).toInt()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) {
                            SliderRow(n, null, Brush.horizontalGradient(listOf(Color.Black, tint)), ch / 255f) {
                                val v = (it * 255).toLong().coerceIn(0, 255)
                                emit((value and (0xFFL shl sh).inv()) or (v shl sh))
                            }
                        }
                        var txt by remember(ch) { mutableStateOf(ch.toString()) }
                        OutlinedTextField(txt, { t -> txt = t.filter { it.isDigit() }.take(3)
                            txt.toIntOrNull()?.takeIf { it in 0..255 }?.let { v -> emit((value and (0xFFL shl sh).inv()) or (v.toLong() shl sh)) } },
                            singleLine = true, modifier = Modifier.width(76.dp).padding(start = 8.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = C.Gold, unfocusedBorderColor = C.CardHi,
                                focusedTextColor = C.Text, unfocusedTextColor = C.Text, cursorColor = C.Gold),
                            shape = RoundedCornerShape(10.dp))
                    }
                }
            }
        }
        if (allowAlpha) SliderRow("Прозрачность", "${alpha * 100 / 255}%", Brush.horizontalGradient(listOf(Color.Transparent, (value or 0xFF000000L).color())), alpha / 255f) {
            emit((value and 0xFFFFFFL) or ((it * 255).toLong().coerceIn(0, 255) shl 24))
        }
        // HEX
        var hex by remember(value) { mutableStateOf(IconLook.hex(value).let { if (allowAlpha && alpha != 255) it else it.substring(2) }) }
        Row(Modifier.padding(top = 10.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(ZC.Elevated).padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(22.dp).clip(RoundedCornerShape(6.dp)).background(value.color()))
            Text("HEX: #", color = C.Text, fontSize = 14.sp, modifier = Modifier.padding(start = 10.dp))
            BasicHex(hex, Modifier.weight(1f)) { t -> hex = t.uppercase().filter { it.isDigit() || it in 'A'..'F' }.take(8)
                IconLook.unhex(hex)?.let { c -> emit(if (allowAlpha) c else c or 0xFF000000L) } }
            IconButton({
                val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("HEX", "#$hex")); Toast.makeText(ctx, "Скопировано #$hex", Toast.LENGTH_SHORT).show()
            }) { Icon(Icons.Filled.ContentCopy, "Копировать", tint = C.Dim, modifier = Modifier.size(18.dp)) }
            IconButton({ StudioPrefs.toggleFavColor(ctx, value); favs = StudioPrefs.favColors(ctx) }) {
                val f = favs.any { it == value }
                Icon(if (f) Icons.Filled.Star else Icons.Filled.StarBorder, "В избранные цвета", tint = if (f) C.Gold else C.Dim, modifier = Modifier.size(20.dp))
            }
        }
        Swatches("Готовые палитры", (PALETTE + EXTRA_PALETTE).distinct(), value) { emit(if (allowAlpha) (it and 0xFFFFFFL) or (value and 0xFF000000L) else it) }
        if (recent.isNotEmpty()) Swatches("Недавние", recent, value) { emit(it) }
        if (favs.isNotEmpty()) Swatches("Избранные", favs, value) { emit(it) }
    }
}

@Composable
private fun BasicHex(value: String, modifier: Modifier, onChange: (String) -> Unit) {
    androidx.compose.foundation.text.BasicTextField(value, onChange, singleLine = true,
        textStyle = androidx.compose.ui.text.TextStyle(color = C.Text, fontSize = 14.sp),
        cursorBrush = androidx.compose.ui.graphics.SolidColor(C.Gold),
        modifier = modifier.padding(vertical = 12.dp))
}

@Composable
private fun Swatches(title: String, colors: List<Long>, value: Long, onPick: (Long) -> Unit) {
    Text(title, color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 12.dp, bottom = 6.dp))
    colors.chunked(9).forEach { row ->
        Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            row.forEach { c ->
                val sel = (c and 0xFFFFFFL) == (value and 0xFFFFFFL)
                Box(Modifier.weight(1f).aspectRatio(1f).clip(CircleShape).background(c.color())
                    .border(2.dp, if (sel) C.Text else C.CardHi, CircleShape).clickable { onPick(c) })
            }
            repeat(9 - row.size) { androidx.compose.foundation.layout.Spacer(Modifier.weight(1f)) }
        }
    }
}

/** Ползунок с цветной дорожкой (как на макете: радуга, насыщенность, светлота) */
@Composable
private fun SliderRow(label: String, valueText: String?, track: Brush, fraction: Float, onChange: (Float) -> Unit) {
    val cb by rememberUpdatedState(onChange)
    Column(Modifier.padding(bottom = 10.dp)) {
        Row { Text(label, color = C.Dim, fontSize = 12.sp, modifier = Modifier.weight(1f)); if (valueText != null) Text(valueText, color = C.Dim, fontSize = 12.sp) }
        Box(Modifier.padding(top = 6.dp).fillMaxWidth().height(28.dp).pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown()
                cb((down.position.x / size.width).coerceIn(0f, 1f))
                drag(down.id) { ch -> ch.consume(); cb((ch.position.x / size.width).coerceIn(0f, 1f)) }
            }
        }, contentAlignment = Alignment.CenterStart) {
            Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)).background(track))
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val x = (maxWidth - 24.dp) * fraction.coerceIn(0f, 1f)
                Box(Modifier.padding(start = x).size(24.dp).clip(CircleShape).background(Color.White).border(2.dp, Color(0x33000000), CircleShape))
            }
        }
    }
}

/** Цветовой круг: оттенок — угол, насыщенность — расстояние от центра */
@Composable
private fun Wheel(hsv: Hsv, onPick: (Float, Float) -> Unit) {
    val cb by rememberUpdatedState(onPick)
    val hues = (0..6).map { Hsv(it * 60f, 1f, 1f).toArgb().color() }
    Canvas(Modifier.size(220.dp).pointerInput(Unit) {
        fun pick(p: Offset) {
            val c = Offset(size.width / 2f, size.height / 2f); val r = size.width / 2f
            val d = p - c
            val h = ((Math.toDegrees(atan2(d.y, d.x).toDouble()) + 360) % 360).toFloat()
            cb(h, (hypot(d.x, d.y) / r).coerceIn(0f, 1f))
        }
        awaitEachGesture {
            val down = awaitFirstDown(); pick(down.position)
            drag(down.id) { ch -> ch.consume(); pick(ch.position) }
        }
    }) {
        val r = size.minDimension / 2
        drawCircle(Brush.sweepGradient(hues, center), r)
        drawCircle(Brush.radialGradient(listOf(Color.White, Color.Transparent), center, r), r)
        if (hsv.v < 1f) drawCircle(Color.Black.copy(alpha = 1f - hsv.v), r)
        val a = Math.toRadians(hsv.h.toDouble())
        val p = center + Offset((cos(a) * r * hsv.s).toFloat(), (sin(a) * r * hsv.s).toFloat())
        drawCircle(Color.White, 11.dp.toPx(), p, style = Stroke(3.dp.toPx()))
        drawCircle(Color.Black.copy(alpha = 0.35f), 13.dp.toPx(), p, style = Stroke(1.dp.toPx()))
    }
}
