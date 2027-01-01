package com.kurmashev.moneta.ui

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kurmashev.moneta.data.Privacy
import com.kurmashev.moneta.data.money
import com.kurmashev.moneta.data.clean

/*
 * ZENI Design System (ТЗ «Design Modernization», раздел 2, 8).
 * Единые токены и базовые компоненты: экраны берут размеры, отступы, скругления, тайминги и цвета отсюда,
 * а не задают «на глаз». Цвета — из темы (C), здесь только семантика поверх неё.
 */

/** Геометрия: сетка 4 dp */
object Z {
    val s1 = 4.dp; val s2 = 8.dp; val s3 = 12.dp; val s4 = 16.dp; val s5 = 20.dp; val s6 = 24.dp

    val gutter = 16.dp            // основной боковой отступ
    val cardPad = 14.dp           // внутренние отступы карточек (12–16)
    val cardGap = 10.dp           // между карточками (8–12)

    val rCard = 18.dp             // карточки (16–20)
    val rField = 12.dp            // поля ввода (12–14)
    val rSheet = 26.dp            // нижние панели (24–28)
    val rChip = 50                // чипы — «таблетка», в процентах

    val button = 54.dp            // основные кнопки (52–56)
    val pick = 48.dp              // поля выбора
    val buttonCompact = 44.dp     // кнопки внутри карточек
    val header = 56.dp            // шапка экрана
    val fab = 56.dp
    val icon = 24.dp
    val catIcon = 40.dp           // иконки категорий в списках (40–48)
    val touch = 48.dp             // минимальная область нажатия
    /** Безопасная область под плавающими кнопками (UI-001): FAB 56 + отступы 16·2 + запас — последняя строка списка всегда выше кнопок */
    val fabSafe = 104.dp
    val divider = 1.dp
}

/** Движение: тайминги в мс (ТЗ 8.1) */
object Motion {
    const val PRESS = 90
    const val RELEASE = 130
    const val TAB = 180
    const val SCREEN_IN = 220
    const val SCREEN_BACK = 200
    const val SHEET_IN = 280
    const val SHEET_OUT = 220
    const val NUMBER = 350
    const val CHART = 300
    const val EXPAND = 200
    const val GROUP = 220
    const val CHECK = 220
    const val REMOVE = 200
    const val PRIVACY = 140
    const val TOAST = 200

    /** Стандартная кривая: быстрый старт, мягкая остановка */
    val Ease = FastOutSlowInEasing
    fun <T> tween(ms: Int) = androidx.compose.animation.core.tween<T>(ms, easing = Ease)

    /** Раскрытие подкатегорий / групп */
    val expandIn = expandVertically(tween(EXPAND)) + fadeIn(tween(EXPAND))
    val collapseOut = shrinkVertically(tween(EXPAND)) + fadeOut(tween(EXPAND))
}

/** Семантические цвета поверх темы */
object ZC {
    private val zeni get() = Appearance.palette.id == "zeni"
    /** Приподнятая поверхность (#222222 в теме ZENI) */
    val Elevated get() = if (zeni) Color(0xFF222222) else C.CardHi
    /** Разделители (#262626) */
    val Divider get() = if (zeni) Color(0xFF262626) else C.CardHi
    /** Неактивные элементы (#666666) */
    val Inactive get() = if (zeni) Color(0xFF666666) else C.Dim.copy(alpha = if (C.isLight) 0.85f else 0.7f)
    /** Информационные элементы (#438CFF) */
    val Info get() = if (C.isLight) Color(0xFF1F5FBF) else Color(0xFF438CFF)
    /** Предупреждения (#FFC857); на светлых темах — тёмный янтарный: жёлтый на белом не читается (контраст 1,5) */
    val Warn get() = if (C.isLight) Color(0xFF8A5A00) else Color(0xFFFFC857)
    /** Перевод между своими — нейтральный: не доход и не расход */
    val Transfer get() = C.Text
}

/**
 * Табличные цифры — суммы в столбик не «пляшут». Берётся стиль темы (шрифт Manrope и пр.) и добавляется только tnum:
 * прежний `TextStyle(fontFeatureSettings = "tnum")` заменял стиль целиком, и суммы теряли фирменный шрифт (ZENI-AUDIT 14.5).
 */
val Tnum: TextStyle
    @Composable get() = androidx.compose.material3.LocalTextStyle.current.merge(TextStyle(fontFeatureSettings = "tnum"))

// ======================= Отклик =======================

/** Виброотклик (ТЗ 5.3, легенда haptic): лёгкий — выбор, успех — один короткий, ошибка — двойной */
object Haptic {
    fun tick(v: View) { if (Appearance.haptics) v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
    fun success(v: View) {
        if (!Appearance.haptics) return
        if (Build.VERSION.SDK_INT >= 30) v.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
        else v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
    }
    fun error(v: View) {
        if (!Appearance.haptics) return
        if (Build.VERSION.SDK_INT >= 30) v.performHapticFeedback(HapticFeedbackConstants.REJECT)
        else v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }
}

/** Нажатие: масштаб 1.00 → 0.96 за 90 мс, возврат за 130 мс (ТЗ 8.1) */
fun Modifier.pressable(enabled: Boolean = true, haptic: Boolean = false, onClick: () -> Unit): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val view = LocalView.current
    val s by animateFloatAsState(if (pressed && enabled) 0.96f else 1f,
        tween(if (pressed) Motion.PRESS else Motion.RELEASE, easing = Motion.Ease), label = "press")
    this.scale(s).clickable(src, indication = androidx.compose.foundation.LocalIndication.current, enabled = enabled) {
        if (haptic) Haptic.tick(view); onClick()
    }
}

// ======================= Компоненты =======================

/** Основная кнопка: жёлтая, чёрный текст, 54 dp; состояния — обычная, нажатие, загрузка, отключена */
@Composable
fun ZeniButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, loading: Boolean = false,
               icon: ImageVector? = null, onClick: () -> Unit) {
    val bg by animateColorAsState(if (enabled) C.Gold else C.Gold.copy(alpha = 0.4f), tween(Motion.TAB), label = "btn")
    Row(
        modifier.height(Z.button).clip(RoundedCornerShape(Z.button / 2)).background(bg)
            .pressable(enabled && !loading, haptic = true, onClick = onClick).padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center
    ) {
        if (loading) CircularProgressIndicator(color = C.OnAccent, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
        else {
            if (icon != null) { Icon(icon, null, tint = C.OnAccent, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)) }
            Text(text, color = C.OnAccent, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

/** Вторичная кнопка: графитовая, белый текст */
@Composable
fun ZeniSecondaryButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, icon: ImageVector? = null,
                        iconTint: Color = C.Gold, danger: Boolean = false, onClick: () -> Unit) {
    Row(
        modifier.height(Z.button).clip(RoundedCornerShape(Z.button / 2)).background(ZC.Elevated)
            .then(if (danger) Modifier.border(1.dp, C.Expense.copy(alpha = 0.5f), RoundedCornerShape(Z.button / 2)) else Modifier)
            .pressable(enabled, onClick = onClick).padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) { Icon(icon, null, tint = iconTint, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)) }
        Text(text, color = if (danger) C.Expense else if (enabled) C.Text else ZC.Inactive, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

/*
 * Кнопки со своим содержимым (иконка, две строки, длинный текст) — того же вида, что ZeniButton и ZeniSecondaryButton.
 * Экраны не задают форму, высоту и цвет сами: «таблетка», высота не меньше 54 dp (в карточках 44), у пары рядом — одинаковая, растёт с крупным шрифтом.
 */

/** Главное действие экрана или карточки; container — другой цвет для необратимого (красный) */
@Composable
fun ZMainButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, compact: Boolean = false,
                container: Color = C.Gold, onContainer: Color = C.OnAccent, content: @Composable RowScope.() -> Unit) =
    androidx.compose.material3.Button(onClick, modifier.heightIn(min = if (compact) Z.buttonCompact else Z.button), enabled = enabled,
        shape = RoundedCornerShape(Z.button / 2), contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = container, contentColor = onContainer,
            disabledContainerColor = container.copy(alpha = 0.4f), disabledContentColor = onContainer), content = content)

/** Второстепенное действие: графитовая, без обводки */
@Composable
fun ZSoftButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, compact: Boolean = false,
                content: @Composable RowScope.() -> Unit) =
    androidx.compose.material3.Button(onClick, modifier.heightIn(min = if (compact) Z.buttonCompact else Z.button), enabled = enabled,
        shape = RoundedCornerShape(Z.button / 2), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = ZC.Elevated, contentColor = C.Text,
            disabledContainerColor = ZC.Elevated.copy(alpha = 0.5f), disabledContentColor = ZC.Inactive), content = content)

/**
 * Кнопки в ряд на всю ширину. Подписи не рвутся посреди слова: одинаковая ширина, если помещаются; иначе каждой — по её подписи;
 * а если и так тесно (узкий экран, крупный шрифт) — друг под другом. Детям не нужны weight и fillMaxWidth.
 */
@Composable
fun ZButtonRow(modifier: Modifier = Modifier, gap: Dp = 10.dp, content: @Composable () -> Unit) =
    androidx.compose.ui.layout.Layout(content, modifier.fillMaxWidth()) { items, c ->
        val g = gap.roundToPx()
        val widths = buttonWidths(items.map { it.maxIntrinsicWidth(androidx.compose.ui.unit.Constraints.Infinity) }, c.maxWidth, g)
        val p = items.mapIndexed { i, m -> m.measure(androidx.compose.ui.unit.Constraints.fixedWidth(widths?.get(i) ?: c.maxWidth)) }
        val h = if (widths != null) p.maxOfOrNull { it.height } ?: 0 else p.sumOf { it.height } + g * (p.size - 1).coerceAtLeast(0)
        layout(c.maxWidth, h) {
            var at = 0
            p.forEach { x -> if (widths != null) { x.placeRelative(at, (h - x.height) / 2); at += x.width + g } else { x.placeRelative(0, at); at += x.height + g } }
        }
    }

/** Ширина кнопок ряда; null — в ряд не помещаются */
internal fun buttonWidths(want: List<Int>, total: Int, gap: Int): List<Int>? {
    if (want.isEmpty()) return emptyList()
    val room = total - gap * (want.size - 1)
    val cell = room / want.size
    return when {
        want.all { it <= cell } -> want.map { cell }
        want.sum() <= room -> want.map { it + (room - want.sum()) / want.size }
        else -> null
    }
}

/** Поле выбора (счёт, категория, валюта, дата): форма поля ввода, а не кнопки; arrow — открывается список */
@Composable
fun ZPickButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, arrow: Boolean = true,
                content: @Composable RowScope.() -> Unit) =
    Row(modifier.heightIn(min = Z.pick).clip(RoundedCornerShape(Z.rField)).background(C.CardHi)
        .clickable(enabled = enabled, role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
        .padding(start = 14.dp, end = if (arrow) 8.dp else 14.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Row(Modifier.weight(1f, fill = false), verticalAlignment = Alignment.CenterVertically, content = content)
        if (arrow) Icon(Icons.Filled.ArrowDropDown, null, tint = if (enabled) C.Dim else ZC.Inactive)
    }

/** Карточка: поверхность #121212, скругление 18 dp */
@Composable
fun ZeniCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(Z.rCard)).background(C.Card)
            .then(if (onClick != null) Modifier.pressable(onClick = onClick) else Modifier).padding(Z.cardPad),
        content = content
    )
}

/** Чип фильтра: активный — жёлтый с чёрным текстом, остальные — графит */
@Composable
fun ZeniFilterChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val bg by animateColorAsState(if (selected) C.Gold else ZC.Elevated, tween(Motion.TAB), label = "chip")
    val fg by animateColorAsState(if (selected) C.OnAccent else C.Text, tween(Motion.TAB), label = "chipT")
    val view = LocalView.current
    Box(
        Modifier.heightIn(min = 34.dp).clip(RoundedCornerShape(50)).background(bg)
            .pressable { Haptic.tick(view); onClick() }.padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) { Text(text, color = fg, fontSize = 13.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1) }
}

/** Сегментированный переключатель с плавно переезжающим индикатором (ТЗ 3.4) */
@Composable
fun <T> ZeniSegmented(items: List<T>, selected: T, label: (T) -> String, modifier: Modifier = Modifier, onSelect: (T) -> Unit) {
    val density = LocalDensity.current
    var width by remember { mutableIntStateOf(0) }
    val idx = items.indexOf(selected).coerceAtLeast(0)
    val segW = if (items.isEmpty()) 0.dp else with(density) { (width / items.size).toDp() }
    val x by animateDpAsState(segW * idx, tween(Motion.TAB), label = "seg")
    val view = LocalView.current
    Box(modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Card).padding(3.dp).onSizeChanged { width = it.width }) {
        if (width > 0) Box(Modifier.offset(x = x).width(segW).height(34.dp).clip(RoundedCornerShape(11.dp)).background(ZC.Elevated))
        Row(Modifier.fillMaxWidth()) {
            items.forEach { it ->
                val sel = it == selected
                val col by animateColorAsState(if (sel) C.Text else C.Dim, tween(Motion.TAB), label = "segT")
                Box(Modifier.weight(1f).height(34.dp).clip(RoundedCornerShape(11.dp))
                    .clickable { if (!sel) { Haptic.tick(view); onSelect(it) } }, contentAlignment = Alignment.Center) {
                    Text(label(it), color = col, fontSize = 13.sp, fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
                }
            }
        }
    }
}

/**
 * Сумма с плавной сменой значения (300–400 мс, ТЗ 8.2) и табличными цифрами.
 * Анимируется только показ: само число берётся точным, промежуточные кадры — интерполяция между старым и новым.
 * В режиме конфиденциальности — «•••» с коротким затуханием.
 * roll = false — без «бегущих» цифр: новое число сразу верное и мягко проявляется (дешевле, когда сумм на экране несколько).
 */
@Composable
fun ZeniAmount(
    value: Double, currency: String, size: TextUnit, color: Color = C.Text, weight: FontWeight = FontWeight.SemiBold,
    prefix: String = "", modifier: Modifier = Modifier, fit: Boolean = true, align: TextAlign? = null, roll: Boolean = true
) {
    if (!roll) {
        Crossfade(Privacy.hide, animationSpec = tween(Motion.PRIVACY), label = "privacy", modifier = modifier.fadeOnChange(value to currency)) { hidden ->
            val txt = (if (clean(value) == 0.0 && !hidden) "" else prefix) + if (hidden) "•••" else money(value, currency)
            if (fit) FitText(txt, color, size, weight = weight, style = Tnum)
            else Text(txt, color = color, fontSize = size, fontWeight = weight, style = Tnum, maxLines = 1, textAlign = align)
        }
        return
    }
    var from by remember { mutableDoubleStateOf(value) }
    var to by remember { mutableDoubleStateOf(value) }
    val p = remember { Animatable(1f) }
    LaunchedEffect(value) {
        if (value != to) {
            from = from + (to - from) * p.value; to = value
            p.snapTo(0f); p.animateTo(1f, tween(Motion.NUMBER, easing = Motion.Ease))
        }
    }
    val shown = if (p.value >= 1f) to else from + (to - from) * p.value
    // размер шрифта подбирается по самой длинной из строк «было/стало» и не меняется на время анимации (ZENI-AUDIT 14.5)
    val widest = remember(from, to, currency, prefix) {
        listOf(money(from, currency), money(to, currency)).maxBy { it.length }.let { prefix + it }
    }
    Crossfade(Privacy.hide, animationSpec = tween(Motion.PRIVACY), label = "privacy", modifier = modifier) { hidden ->
        val v = if (p.value >= 1f) to else Math.round(shown * 100) / 100.0
        // знак у нуля не ставится: «0 ₸», а не «−0 ₸» (UI-009)
        val txt = (if (clean(v) == 0.0 && !hidden) "" else prefix) + if (hidden) "•••" else money(v, currency)
        if (fit) FitText(txt, color, size, weight = weight, style = Tnum, measure = widest)
        else Text(txt, color = color, fontSize = size, fontWeight = weight, style = Tnum, maxLines = 1, textAlign = align)
    }
}

/** Индикатор состояния: точка + подпись (синхронизация, статусы) */
@Composable
fun ZeniStatus(text: String, color: Color, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    Row(modifier.clip(RoundedCornerShape(50)).then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
        .padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        Text(text, color = C.Dim, fontSize = 12.sp, maxLines = 1)
    }
}

/** Полоса прогресса/доли с плавным изменением длины */
@Composable
fun ZeniProgress(fraction: Float, color: Color, modifier: Modifier = Modifier, height: Dp = 4.dp) {
    FillBar(fraction, color, ZC.Elevated, height, modifier, min = 0.015f)
}

/** Отступы списка плюс место под системную навигацию: последняя строка не уходит под кнопки Android */
@Composable
fun listPadding(start: Dp, top: Dp, end: Dp, bottom: Dp): PaddingValues =
    PaddingValues(start, top, end, bottom + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding())

@Composable
fun listPadding(all: Dp): PaddingValues = listPadding(all, all, all, all)

/** Пустое состояние */
@Composable
fun ZeniEmptyState(title: String, sub: String, icon: ImageVector? = null, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (icon != null) { Icon(icon, null, tint = ZC.Inactive, modifier = Modifier.size(40.dp)); Spacer(Modifier.height(10.dp)) }
        Text(title, color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(4.dp))
        Text(sub, color = C.Dim, fontSize = 13.sp, textAlign = TextAlign.Center)
    }
}

/**
 * Нижняя панель ZENI (ТЗ 2.4, этап 2): скругление 26 dp, графитовый фон, ручка сверху,
 * отступ под системную навигацию и клавиатуру. Открытие и закрытие — штатная анимация Material (≈250–300 мс).
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ZeniSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = Z.rSheet, topEnd = Z.rSheet),
        containerColor = C.Sheet, contentColor = C.Text, tonalElevation = 0.dp,
        dragHandle = { Box(Modifier.padding(top = 10.dp, bottom = 6.dp).size(width = 36.dp, height = 4.dp).clip(RoundedCornerShape(2.dp)).background(ZC.Inactive)) }
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = Z.gutter).navigationBarsPadding().imePadding().padding(bottom = 12.dp), content = content)
    }
}

/**
 * Плавающие кнопки прячутся, пока список листают вниз, и возвращаются при прокрутке вверх и в конце списка (UI-001):
 * кнопки не закрывают суммы, а у последних строк есть безопасный отступ [Z.fabSafe].
 */
@Composable
fun androidx.compose.foundation.lazy.LazyListState.fabVisible(): Boolean {
    var visible by remember { mutableStateOf(true) }
    LaunchedEffect(this) {
        var pi = firstVisibleItemIndex; var po = firstVisibleItemScrollOffset
        androidx.compose.runtime.snapshotFlow { Triple(firstVisibleItemIndex, firstVisibleItemScrollOffset, canScrollForward) }.collect { (i, o, more) ->
            val down = i > pi || (i == pi && o > po + 6)
            val up = i < pi || (i == pi && o < po - 6)
            if (!more || (i == 0 && o == 0)) visible = true else if (down) visible = false else if (up) visible = true
            pi = i; po = o
        }
    }
    return visible
}

/** Появление/исчезновение плавающих кнопок */
val FabIn = scaleIn(Motion.tween(Motion.TOAST), initialScale = 0.6f) + fadeIn(Motion.tween(Motion.TOAST))
val FabOut = scaleOut(Motion.tween(Motion.TOAST), targetScale = 0.6f) + fadeOut(Motion.tween(Motion.TOAST))
