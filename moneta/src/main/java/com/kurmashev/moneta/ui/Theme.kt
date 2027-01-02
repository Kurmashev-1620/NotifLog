package com.kurmashev.moneta.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.vector.ImageVector

// ======================= Темы и внешний вид =======================

/** Палитра темы. Accent — главный акцент (кнопка «+», выбор), Accent2 — второй (вкладки, ссылки). */
data class Palette(
    val id: String, val name: String, val light: Boolean,
    val bg: Long, val header: Long, val card: Long, val cardHi: Long,
    val accent: Long, val onAccent: Long, val accent2: Long,
    val text: Long, val dim: Long, val expense: Long, val income: Long
)

val THEMES = listOf(
    // Фирменная тема ZENI Classic — основная, цвета не меняются (решение владельца 14.12.2026): чистый чёрный (AMOLED),
    // графитовые карточки, золотисто-жёлтый акцент, яркие зелёные доходы и красные расходы (ТЗ «Design Modernization», 2.1)
    Palette("zeni", "ZENI Classic", false, 0xFF000000, 0xFF000000, 0xFF121212, 0xFF1C1C1C,
        0xFFFFC107, 0xFF000000, 0xFFFFC857, 0xFFFFFFFF, 0xFF999999, 0xFFFF304F, 0xFF00D084),
    // Остальные восемь — по концепции владельца 14.12.2026 (порядок — как на его картинке 3 × 3)
    Palette("zen", "Japanese Zen", true, 0xFFF4EFE6, 0xFFEAE2D4, 0xFFFFFFFF, 0xFFEFE8DC,
        0xFFB23A2E, 0xFFFFFFFF, 0xFF5F7352, 0xFF2B2622, 0xFF746B62, 0xFFB8382A, 0xFF35704A),
    Palette("obsidian", "Obsidian", false, 0xFF0B0B0E, 0xFF0B0B0E, 0xFF17171B, 0xFF222228,
        0xFFDADADF, 0xFF111114, 0xFFA0A0AA, 0xFFF2F2F5, 0xFF8A8A93, 0xFFFF5A6A, 0xFF3DDC97),
    Palette("emerald", "Emerald", false, 0xFF0A1410, 0xFF0F1F18, 0xFF13221C, 0xFF1B2E26,
        0xFF5FD49A, 0xFF06130D, 0xFF9BE3C0, 0xFFEAF4EF, 0xFF8BA398, 0xFFFF6B6B, 0xFF5FD49A),
    Palette("sakura", "Sakura", true, 0xFFFCEFF2, 0xFFF8E3E8, 0xFFFFFFFF, 0xFFF6E6EA,
        0xFFB04A74, 0xFFFFFFFF, 0xFF8E5A76, 0xFF3A2A30, 0xFF7A6670, 0xFFC0392F, 0xFF23774A),
    Palette("midnight", "Midnight", false, 0xFF0B0D24, 0xFF0E1130, 0xFF151937, 0xFF1D2246,
        0xFF8C7CFF, 0xFF0B0D24, 0xFFB3A9FF, 0xFFECEBFF, 0xFF8E8FB5, 0xFFFF6B81, 0xFF4FD8A0),
    Palette("arctic", "Arctic", true, 0xFFEEF3F8, 0xFFE2EBF4, 0xFFFFFFFF, 0xFFE6EDF5,
        0xFF2C68CC, 0xFFFFFFFF, 0xFF3F75C4, 0xFF1C2633, 0xFF667385, 0xFFC4382F, 0xFF16804C),
    Palette("mono", "Monochrome", false, 0xFF000000, 0xFF000000, 0xFF141414, 0xFF1F1F1F,
        0xFFFFFFFF, 0xFF000000, 0xFFBDBDBD, 0xFFFFFFFF, 0xFF8C8C8C, 0xFFFF6B6B, 0xFF4CD787),
    Palette("cyber", "Cyber", false, 0xFF07080A, 0xFF07080A, 0xFF121418, 0xFF1B1E24,
        0xFFC6F432, 0xFF0A0C05, 0xFF7CF2E0, 0xFFF1F5EA, 0xFF8B9285, 0xFFFF4F6D, 0xFFC6F432)
)

/** Светлая тема для «Как в системе» */
const val LIGHT_THEME = "arctic"

/**
 * Темы до 14.12.2026 → новые (выбор из настроек и старых копий не сбрасывается на ZENI Classic).
 * emerald и midnight сохранили ID — у них новые цвета по концепции.
 */
fun themeIdOf(id: String?): String = when (id) {
    "graphite" -> "obsidian"; "exchange" -> "cyber"; "ocean" -> "midnight"; "light" -> "arctic"; "sand" -> "zen"
    null, "" -> "zeni"
    else -> if (id == "system" || THEMES.any { it.id == id }) id else "zeni"
}

/**
 * Картинка в шапке главного экрана (картинки владельца 15.12.2026): во всю ширину шапки, за балансом; низ картинки
 * прозрачный — плавно уходит в фон. У тёмных и светлых тем — свои наборы картинок и свой выбор.
 */
object HeaderArt {
    data class Art(val id: String, val title: String, val res: Int?)
    const val NONE = "none"
    const val DEFAULT = "bars"
    val ALL = listOf(
        Art("bars", "Слитки", com.kurmashev.moneta.R.drawable.header_art_bars),
        Art("dunes", "Монеты", com.kurmashev.moneta.R.drawable.header_art_dunes),
        Art("bank", "Банк", com.kurmashev.moneta.R.drawable.header_art_bank),
        Art("rise", "Рост", com.kurmashev.moneta.R.drawable.header_art_rise),
        Art(NONE, "Без картинки", null)
    )
    /** Первые картинки 1.7.8 (вырезанные со скриншотов) → ближайшие новые */
    private val OLD = mapOf("vault" to "bars", "chart" to "rise", "columns" to "bank")
    /** Неизвестное значение (например, из копии будущей версии) — картинка по умолчанию */
    fun idOf(id: String?): String = OLD[id] ?: if (id != null && ALL.any { it.id == id }) id else DEFAULT

    /**
     * Светлые темы — свой набор (картинки владельца 15.12.2026), свой выбор (`Appearance.headerArtLight`).
     * «Под тему»: Japanese Zen — клён, Arctic — небо, Sakura — золото.
     */
    const val AUTO = "auto"
    val LIGHT = listOf(
        Art(AUTO, "Под тему", null),
        Art("gold", "Золото", com.kurmashev.moneta.R.drawable.header_light_gold),
        Art("mint", "Мята", com.kurmashev.moneta.R.drawable.header_light_mint),
        Art("sky", "Небо", com.kurmashev.moneta.R.drawable.header_light_sky),
        Art("maple", "Клён", com.kurmashev.moneta.R.drawable.header_light_maple),
        Art(NONE, "Без картинки", null)
    )
    fun lightIdOf(id: String?): String = if (id != null && LIGHT.any { it.id == id }) id else AUTO
    /** Картинка «под тему» для светлой палитры */
    fun forTheme(themeId: String): String = when (themeId) { "zen" -> "maple"; "arctic" -> "sky"; else -> "gold" }
    /** Что показывает вариант выбора (для «Под тему» — картинка текущей темы) */
    fun preview(a: Art): Int? = if (a.id == AUTO) LIGHT.first { it.id == forTheme(Appearance.palette.id) }.res else a.res

    /** Ресурс для текущей темы; null — ничего не рисовать */
    fun current(): Int? =
        if (Backdrop.active) null          // декоративный фон приложения уже рисует верх страницы
        else if (C.isLight) LIGHT.firstOrNull { it.id == Appearance.headerArtLight }?.let { preview(it) }
        else ALL.firstOrNull { it.id == Appearance.headerArt }?.res
}

/** Настройки внешнего вида (раздел «Ещё» → «Внешний вид»). Меняются на лету — весь интерфейс перерисовывается. */
object Appearance {
    var themeId by mutableStateOf("zeni")
    var systemDark by mutableStateOf(true)         // для темы «Как в системе»
    var flatHeader by mutableStateOf(false)        // без цветной шапки — минимализм
    var softIcons by mutableStateOf(true)          // иконки на мягкой подложке вместо ярких кругов (выводится из iconStyle)
    // Icon Studio: оформление ВСЕХ иконок сразу (у категории и счёта — только символ и цвет)
    var iconStyle by mutableStateOf("soft")        // soft | solid | gradient | outline | duo
    var iconShape by mutableStateOf("")            // "" — как раньше (мягкие скруглённые, яркие круглые) | circle | rounded | square | none
    var iconOutlined by mutableStateOf(false)      // символ контурный
    var calmColors by mutableStateOf(true)         // приглушённые цвета категорий
    var chart by mutableStateOf("bar")             // bar | donut
    var navLabels by mutableStateOf(true)          // подписи у вкладок внизу
    var fontScale by mutableStateOf(1f)
    var brandFont by mutableStateOf(false)         // Manrope или системный; по умолчанию системный (решение владельца 14.12.2026)
    var accountsGrouped by mutableStateOf(true)
    var coloredAmounts by mutableStateOf(false)    // расходы красным, доходы зелёным
    var hideAmounts by mutableStateOf(false)       // 👁 скрыть суммы
    var saveAnim by mutableStateOf(true)           // UX-002: плашка «Операция записана» с анимацией
    var haptics by mutableStateOf(true)            // виброотклик
    var sounds by mutableStateOf(false)            // звук при записи (системный щелчок)
    var game by mutableStateOf(true)               // «Мой прогресс»: уровни, опыт, достижения, задания недели
    var headerArt by mutableStateOf(HeaderArt.DEFAULT)   // картинка в шапке главного экрана, тёмные темы (15.12.2026)
    var headerArtLight by mutableStateOf(HeaderArt.AUTO) // то же для светлых тем
    var scanFrame by mutableStateOf(ScanFrame.AIM)       // прицел камеры чеков (02.01.2027)
    var scanAuto by mutableStateOf(true)           // снимать чек самому, когда он найден и не двигается
    var scanOwn by mutableStateOf(true)            // камера ZENI; выключено — сканер Google
    var lockEnabled by mutableStateOf(false)       // вход по отпечатку / PIN телефона    // счета по валютам или своим порядком

    val palette: Palette get() = when (themeId) {
        "system" -> if (systemDark) THEMES[0] else THEMES.first { it.id == LIGHT_THEME }
        else -> THEMES.firstOrNull { it.id == themeIdOf(themeId) } ?: THEMES[0]
    }

    private val p get() = com.kurmashev.moneta.MonetaApp.instance.getSharedPreferences("appearance", 0)

    fun load() {
        val s = p
        themeId = themeIdOf(s.getString("theme", "zeni"))
        Backdrop.load()
        flatHeader = s.getBoolean("flat", false); softIcons = s.getBoolean("soft", true)
        calmColors = s.getBoolean("calm", true); chart = s.getString("chart", "donut") ?: "donut"
        navLabels = s.getBoolean("labels", true); fontScale = s.getFloat("scale", 1f); brandFont = s.getBoolean("font", false)
        accountsGrouped = s.getBoolean("accGrouped", true); coloredAmounts = s.getBoolean("colored", false)
        hideAmounts = s.getBoolean("hide", false); com.kurmashev.moneta.data.Privacy.hide = hideAmounts; lockEnabled = s.getBoolean("lock", false)
        saveAnim = s.getBoolean("saveAnim", true); haptics = s.getBoolean("haptics", true); sounds = s.getBoolean("sounds", false)
        game = s.getBoolean("game", true)
        headerArt = HeaderArt.idOf(s.getString("headerArt", null))
        headerArtLight = HeaderArt.lightIdOf(s.getString("headerArtLight", null))
        scanFrame = ScanFrame.of(s.getString("scanFrame", null)); scanAuto = s.getBoolean("scanAuto", true); scanOwn = s.getBoolean("scanOwn", true)
        // Переход на бренд ZENI: один раз включаем фирменный вид (потом можно поменять в «Внешнем виде»)
        if (!s.getBoolean("zeniBrand", false)) {
            themeId = "zeni"; coloredAmounts = true; flatHeader = true; softIcons = true
            s.edit().putBoolean("zeniBrand", true).apply(); save(false)
        }
        // Стиль иконок: раньше был только выбор «Мягкие / Яркие круги» — берём его, пока нового выбора нет
        iconStyle = s.getString("iconStyle", null)?.takeIf { it in com.kurmashev.moneta.data.IconLook.STYLES }
            ?: if (softIcons) com.kurmashev.moneta.data.IconLook.SOFT else com.kurmashev.moneta.data.IconLook.SOLID
        iconShape = s.getString("iconShape", "")?.takeIf { it in com.kurmashev.moneta.data.IconLook.SHAPES } ?: ""
        iconOutlined = s.getBoolean("iconOutlined", false)
        softIcons = iconStyle !in listOf(com.kurmashev.moneta.data.IconLook.SOLID, com.kurmashev.moneta.data.IconLook.GRADIENT)
        // Дизайн 1.5 (ТЗ 3.7): распределение по категориям по умолчанию — горизонтальная полоса, не кольцо.
        // Один раз; дальше выбор пользователя в «Внешнем виде» сохраняется.
        if (!s.getBoolean("design15", false)) {
            chart = "bar"; s.edit().putBoolean("design15", true).apply(); save(false)
        }
    }

    /** user = false — служебное сохранение при запуске; true — владелец поменял оформление (тогда копия его не перезапишет) */
    fun save(user: Boolean = true) {
        if (user) p.edit().putBoolean("touched", true).apply()
        softIcons = iconStyle !in listOf(com.kurmashev.moneta.data.IconLook.SOLID, com.kurmashev.moneta.data.IconLook.GRADIENT)
        p.edit().putString("iconStyle", iconStyle).putString("iconShape", iconShape).putBoolean("iconOutlined", iconOutlined).putString("theme", themeId).putBoolean("flat", flatHeader).putBoolean("soft", softIcons)
            .putBoolean("calm", calmColors).putString("chart", chart).putBoolean("labels", navLabels)
            .putFloat("scale", fontScale).putBoolean("font", brandFont).putBoolean("accGrouped", accountsGrouped).putBoolean("colored", coloredAmounts).putBoolean("hide", hideAmounts).putBoolean("lock", lockEnabled)
            .putBoolean("saveAnim", saveAnim).putBoolean("haptics", haptics).putBoolean("sounds", sounds).putBoolean("game", game).putString("headerArt", headerArt).putString("headerArtLight", headerArtLight)
            .putString("scanFrame", scanFrame.id).putBoolean("scanAuto", scanAuto).putBoolean("scanOwn", scanOwn).apply()
    }
}

/** Цвета текущей темы — читаются из Appearance, поэтому смена темы сразу видна везде */
object C {
    private val t get() = Appearance.palette
    val Bg get() = Color(t.bg)
    // при фоне приложения шапки прозрачны: заголовок и фильтры лежат поверх фона, а не на чёрной плашке (BG-001)
    val Header get() = if (Backdrop.active) Color.Transparent else if (Appearance.flatHeader) Color(t.bg) else Color(t.header)
    // при декоративном фоне карточки слегка прозрачны (ТЗ Adaptive Background 4): фон виден, текст читается
    val Card get() = if (Backdrop.active) Color(t.card).copy(alpha = 0.84f) else Color(t.card)
    /** Окна поверх экрана (листы, диалоги) — всегда непрозрачные: иначе сквозь них виден экран и текст наслаивается */
    val Sheet get() = Color(t.card)
    val CardHi get() = Color(t.cardHi)
    val Gold get() = Color(t.accent)
    val OnAccent get() = Color(t.onAccent)
    val Mint get() = Color(t.accent2)
    val Text get() = Color(t.text)
    val Dim get() = Color(t.dim)
    val Expense get() = Color(t.expense)
    val Income get() = Color(t.income)
    val isLight get() = t.light

    /** Цвет категории с учётом темы: приглушённый и читаемый на фоне */
    fun cat(raw: Long): Color {
        if (!Appearance.calmColors) return Color(raw)
        val hsl = FloatArray(3)
        androidx.core.graphics.ColorUtils.colorToHSL(raw.toInt(), hsl)
        hsl[1] = (hsl[1] * 0.72f).coerceAtMost(0.62f)
        hsl[2] = if (t.light) hsl[2].coerceIn(0.38f, 0.50f) else hsl[2].coerceIn(0.58f, 0.70f)
        return Color(androidx.core.graphics.ColorUtils.HSLToColor(hsl))
    }
}

@OptIn(ExperimentalTextApi::class)
val Manrope = FontFamily(
    listOf(400, 500, 600, 700).map { w ->
        Font(com.kurmashev.moneta.R.font.manrope, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))
    }
)

@OptIn(ExperimentalTextApi::class)
@Composable
fun MonetaTheme(content: @Composable () -> Unit) {
    Appearance.systemDark = isSystemInDarkTheme()
    val base = if (C.isLight) lightColorScheme() else darkColorScheme()
    val scheme = base.copy(
        primary = C.Gold, onPrimary = C.OnAccent, secondary = C.Mint,
        background = C.Bg, surface = C.Sheet, surfaceVariant = C.CardHi,
        onBackground = C.Text, onSurface = C.Text, onSurfaceVariant = C.Dim, outline = C.Dim.copy(alpha = 0.5f),
        // UI-005: диалоги и меню Material подмешивали к фону фиолетовый оттенок стандартной темы (surfaceTint),
        // отсюда серо-фиолетовое окно счёта. Подмес отключён, «контейнеры» — цвета карточек темы ZENI.
        surfaceTint = Color.Transparent,
        // выпадающие меню берут цвет отсюда: C.Card при фоне приложения полупрозрачен, поэтому — непрозрачный C.Sheet
        surfaceContainerLowest = C.Bg, surfaceContainerLow = C.Sheet, surfaceContainer = C.Sheet,
        surfaceContainerHigh = C.Sheet, surfaceContainerHighest = C.CardHi,
        secondaryContainer = C.CardHi, onSecondaryContainer = C.Text, primaryContainer = C.Gold, onPrimaryContainer = C.OnAccent
    )
    val fam = if (Appearance.brandFont) Manrope else FontFamily.Default
    // Табличные цифры во всём приложении: суммы в столбцах выравниваются, числа при анимации не «прыгают»
    val ty = Typography().let { t0 ->
        fun TextStyle.n() = copy(fontFeatureSettings = "tnum")
        Typography(t0.displayLarge.n(), t0.displayMedium.n(), t0.displaySmall.n(), t0.headlineLarge.n(), t0.headlineMedium.n(),
            t0.headlineSmall.n(), t0.titleLarge.n(), t0.titleMedium.n(), t0.titleSmall.n(), t0.bodyLarge.n(), t0.bodyMedium.n(),
            t0.bodySmall.n(), t0.labelLarge.n(), t0.labelMedium.n(), t0.labelSmall.n())
    }
    val typography = Typography(
        displayLarge = ty.displayLarge.copy(fontFamily = fam), displayMedium = ty.displayMedium.copy(fontFamily = fam),
        displaySmall = ty.displaySmall.copy(fontFamily = fam), headlineLarge = ty.headlineLarge.copy(fontFamily = fam),
        headlineMedium = ty.headlineMedium.copy(fontFamily = fam), headlineSmall = ty.headlineSmall.copy(fontFamily = fam),
        titleLarge = ty.titleLarge.copy(fontFamily = fam), titleMedium = ty.titleMedium.copy(fontFamily = fam),
        titleSmall = ty.titleSmall.copy(fontFamily = fam), bodyLarge = ty.bodyLarge.copy(fontFamily = fam, letterSpacing = 0.1.sp),
        bodyMedium = ty.bodyMedium.copy(fontFamily = fam), bodySmall = ty.bodySmall.copy(fontFamily = fam),
        labelLarge = ty.labelLarge.copy(fontFamily = fam), labelMedium = ty.labelMedium.copy(fontFamily = fam),
        labelSmall = ty.labelSmall.copy(fontFamily = fam)
    )
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale * Appearance.fontScale)) {
        MaterialTheme(colorScheme = scheme, typography = typography, content = content)
    }
}

/** Иконки категорий и счетов по ключу (ключ хранится в базе и в Google Таблице) */
val ICONS: Map<String, ImageVector> = linkedMapOf(
    "cart" to Icons.Filled.ShoppingCart,
    "store" to Icons.Filled.Storefront,
    "restaurant" to Icons.Filled.Restaurant,
    "cafe" to Icons.Filled.LocalCafe,
    "taxi" to Icons.Filled.LocalTaxi,
    "car" to Icons.Filled.DirectionsCar,
    "fuel" to Icons.Filled.LocalGasStation,
    "home" to Icons.Filled.Home,
    "hotel" to Icons.Filled.Hotel,
    "ticket" to Icons.Filled.ConfirmationNumber,
    "tour" to Icons.Filled.Tour,
    "bike" to Icons.Filled.TwoWheeler,
    "fun" to Icons.Filled.Attractions,
    "beach" to Icons.Filled.BeachAccess,
    "wifi" to Icons.Filled.Wifi,
    "phone" to Icons.Filled.PhoneAndroid,
    "health" to Icons.Filled.LocalHospital,
    "clothes" to Icons.Filled.Checkroom,
    "package" to Icons.Filled.LocalShipping,
    "game" to Icons.Filled.SportsEsports,
    "gift" to Icons.Filled.CardGiftcard,
    "flower" to Icons.Filled.LocalFlorist,
    "beauty" to Icons.Filled.Spa,
    "school" to Icons.Filled.School,
    "sport" to Icons.Filled.FitnessCenter,
    "pet" to Icons.Filled.Pets,
    "hobby" to Icons.Filled.Palette,
    "drone" to Icons.Filled.FlightTakeoff,
    "travel" to Icons.Filled.Flight,
    "tools" to Icons.Filled.Build,
    "electronics" to Icons.Filled.Devices,
    "chemistry" to Icons.Filled.CleaningServices,
    "kids" to Icons.Filled.ChildCare,
    "credit" to Icons.Filled.CreditScore,
    "bills" to Icons.Filled.Receipt,
    "salary" to Icons.Filled.Work,
    "work" to Icons.Filled.Handyman,
    "bank" to Icons.Filled.AccountBalance,
    "refund" to Icons.Filled.Replay,
    "help" to Icons.Filled.VolunteerActivism,
    "savings" to Icons.Filled.Savings,
    "wallet" to Icons.Filled.AccountBalanceWallet,
    "card" to Icons.Filled.CreditCard,
    "invest" to Icons.Filled.Insights,
    "crypto" to Icons.Filled.Paid,
    "transfer" to Icons.Filled.SwapHoriz,
    "fee" to Icons.Filled.Percent,
    "other" to Icons.Filled.MoreHoriz
)

fun icon(key: String): ImageVector {
    val g = com.kurmashev.moneta.data.IconLook.glyphOf(key)
    return ICONS[g] ?: IconLibrary.vector(g) ?: Icons.Filled.MoreHoriz
}

val PALETTE = listOf(
    0xFFF2B655, 0xFFE8774A, 0xFFE5534B, 0xFFE96A8D, 0xFFD96BB5, 0xFFC59BE8, 0xFF8C7AE6,
    0xFF5B8DEF, 0xFF4E9BE8, 0xFF3FC1C9, 0xFF4CC38A, 0xFF7BC86C, 0xFF8FD36B, 0xFFE0C04C, 0xFF9AA5A0
)
