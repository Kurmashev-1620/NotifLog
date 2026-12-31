package com.kurmashev.moneta.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.kurmashev.moneta.R
import org.json.JSONObject

/*
 * ZENI — Adaptive Background Engine 1.0 (ТЗ владельца 15.12.2026).
 *
 * Декоративный фон приложения из трёх сегментов (Vertical 3-Slice):
 *   TOP    — верх картинки с украшениями (монеты, сейф, графики), низ сегмента плавно прозрачен;
 *   CENTER — нейтральная середина: одна сглаженная по ширине полоса, тянется на любую высоту без полос и повторов;
 *   BOTTOM — низ картинки с украшениями, верх сегмента плавно прозрачен.
 * Верх и низ рисуются в исходных пропорциях (масштаб только по ширине экрана), поэтому украшения не деформируются;
 * прозрачные края сегментов накладываются на середину — стыков нет при любой высоте страницы.
 *
 * Фон — нижний слой корневого контейнера экрана (Modifier.backdropRoot, BG-001), считает полную высоту страницы:
 * верх — в начале страницы, низ — в самом конце, середина растёт и сжимается при раскрытии категорий.
 * Положение читается в фазе рисования — при прокрутке нет перекомпоновки, большой картинки на всю страницу нет,
 * три небольших изображения декодируются один раз и держатся в памяти ([ArtCache]).
 *
 * Наборы фонов — у каждой темы свои: ZENI Classic (чёрно-золотые), Japanese Zen (светлые), Obsidian (чёрно-серебряные), Emerald (изумрудные), Sakura (светло-розовые). Фоны одной темы к другим не применяются.
 * Выбор, включение и интенсивность хранятся отдельно для каждой темы в настройках «appearance»
 * (ключ «backdrop», JSON) — переносятся резервной копией вместе с оформлением.
 */
object Backdrop {
    data class Bg(val id: String, val title: String, val top: Int, val center: Int, val bottom: Int, val thumb: Int)
    /** Настройка фона одной темы: выбранный фон, показывать ли его, интенсивность 0–100 % */
    data class Cfg(val id: String, val on: Boolean = true, val intensity: Int = 100)

    const val NONE = "none"
    private const val KEY = "backdrop"

    private fun bg(id: String, title: String, top: Int, center: Int, bottom: Int, thumb: Int) = Bg(id, title, top, center, bottom, thumb)

    /** Фоны по темам; порядок — как прислал владелец */
    val SETS: Map<String, List<Bg>> = mapOf(
        "zeni" to listOf(
            bg("vault", "Сейф", R.drawable.bg_zeni_vault_top, R.drawable.bg_zeni_vault_center, R.drawable.bg_zeni_vault_bottom, R.drawable.bg_zeni_vault_thumb),
            bg("candles", "Свечи", R.drawable.bg_zeni_candles_top, R.drawable.bg_zeni_candles_center, R.drawable.bg_zeni_candles_bottom, R.drawable.bg_zeni_candles_thumb),
            bg("temple", "Банк", R.drawable.bg_zeni_temple_top, R.drawable.bg_zeni_temple_center, R.drawable.bg_zeni_temple_bottom, R.drawable.bg_zeni_temple_thumb),
            bg("coins", "Монеты", R.drawable.bg_zeni_coins_top, R.drawable.bg_zeni_coins_center, R.drawable.bg_zeni_coins_bottom, R.drawable.bg_zeni_coins_thumb),
            bg("silver", "Серебро", R.drawable.bg_zeni_silver_top, R.drawable.bg_zeni_silver_center, R.drawable.bg_zeni_silver_bottom, R.drawable.bg_zeni_silver_thumb),
            bg("dollar", "Доллар", R.drawable.bg_zeni_dollar_top, R.drawable.bg_zeni_dollar_center, R.drawable.bg_zeni_dollar_bottom, R.drawable.bg_zeni_dollar_thumb)
        ),
        // Japanese Zen (16.12.2026) — светлые рисованные фоны владельца: Фудзи, сакура, клён, монеты
        "zen" to listOf(
            bg("pagoda", "Пагода", R.drawable.bg_zen_pagoda_top, R.drawable.bg_zen_pagoda_center, R.drawable.bg_zen_pagoda_bottom, R.drawable.bg_zen_pagoda_thumb),
            bg("charms", "Подвески", R.drawable.bg_zen_charms_top, R.drawable.bg_zen_charms_center, R.drawable.bg_zen_charms_bottom, R.drawable.bg_zen_charms_thumb),
            bg("enso", "Энсо", R.drawable.bg_zen_enso_top, R.drawable.bg_zen_enso_center, R.drawable.bg_zen_enso_bottom, R.drawable.bg_zen_enso_thumb),
            bg("torii", "Тории", R.drawable.bg_zen_torii_top, R.drawable.bg_zen_torii_center, R.drawable.bg_zen_torii_bottom, R.drawable.bg_zen_torii_thumb),
            bg("bridge", "Мостик", R.drawable.bg_zen_bridge_top, R.drawable.bg_zen_bridge_center, R.drawable.bg_zen_bridge_bottom, R.drawable.bg_zen_bridge_thumb),
            bg("garden", "Сад камней", R.drawable.bg_zen_garden_top, R.drawable.bg_zen_garden_center, R.drawable.bg_zen_garden_bottom, R.drawable.bg_zen_garden_thumb)
        ),
        // Obsidian (16.12.2026) — чёрно-серебряные фоны владельца: сейф, банк, слитки, графики
        "obsidian" to listOf(
            bg("vault", "Хранилище", R.drawable.bg_obsidian_vault_top, R.drawable.bg_obsidian_vault_center, R.drawable.bg_obsidian_vault_bottom, R.drawable.bg_obsidian_vault_thumb),
            bg("bank", "Банк", R.drawable.bg_obsidian_bank_top, R.drawable.bg_obsidian_bank_center, R.drawable.bg_obsidian_bank_bottom, R.drawable.bg_obsidian_bank_thumb),
            bg("reserve", "Резерв", R.drawable.bg_obsidian_reserve_top, R.drawable.bg_obsidian_reserve_center, R.drawable.bg_obsidian_reserve_bottom, R.drawable.bg_obsidian_reserve_thumb),
            bg("door", "Сейф", R.drawable.bg_obsidian_door_top, R.drawable.bg_obsidian_door_center, R.drawable.bg_obsidian_door_bottom, R.drawable.bg_obsidian_door_thumb),
            bg("charts", "Графики", R.drawable.bg_obsidian_charts_top, R.drawable.bg_obsidian_charts_center, R.drawable.bg_obsidian_charts_bottom, R.drawable.bg_obsidian_charts_thumb),
            bg("waves", "Волны", R.drawable.bg_obsidian_waves_top, R.drawable.bg_obsidian_waves_center, R.drawable.bg_obsidian_waves_bottom, R.drawable.bg_obsidian_waves_thumb)
        ),
        // Emerald (16.12.2026) — изумрудно-золотые фоны владельца: кристаллы, банк, сейф, графики
        "emerald" to listOf(
            bg("crystals", "Кристаллы", R.drawable.bg_emerald_crystals_top, R.drawable.bg_emerald_crystals_center, R.drawable.bg_emerald_crystals_bottom, R.drawable.bg_emerald_crystals_thumb),
            bg("temple", "Храм", R.drawable.bg_emerald_temple_top, R.drawable.bg_emerald_temple_center, R.drawable.bg_emerald_temple_bottom, R.drawable.bg_emerald_temple_thumb),
            bg("gems", "Самоцветы", R.drawable.bg_emerald_gems_top, R.drawable.bg_emerald_gems_center, R.drawable.bg_emerald_gems_bottom, R.drawable.bg_emerald_gems_thumb),
            bg("bank", "Банк", R.drawable.bg_emerald_bank_top, R.drawable.bg_emerald_bank_center, R.drawable.bg_emerald_bank_bottom, R.drawable.bg_emerald_bank_thumb),
            bg("vault", "Сейф", R.drawable.bg_emerald_vault_top, R.drawable.bg_emerald_vault_center, R.drawable.bg_emerald_vault_bottom, R.drawable.bg_emerald_vault_thumb),
            bg("charts", "Графики", R.drawable.bg_emerald_charts_top, R.drawable.bg_emerald_charts_center, R.drawable.bg_emerald_charts_bottom, R.drawable.bg_emerald_charts_thumb)
        ),
        // Sakura (16.12.2026) — светло-розовые фоны владельца: сакура и монеты из розового золота
        "sakura" to listOf(
            bg("coins", "Монеты", R.drawable.bg_sakura_coins_top, R.drawable.bg_sakura_coins_center, R.drawable.bg_sakura_coins_bottom, R.drawable.bg_sakura_coins_thumb),
            bg("arrow", "Рост", R.drawable.bg_sakura_arrow_top, R.drawable.bg_sakura_arrow_center, R.drawable.bg_sakura_arrow_bottom, R.drawable.bg_sakura_arrow_thumb),
            bg("candles", "Свечи", R.drawable.bg_sakura_candles_top, R.drawable.bg_sakura_candles_center, R.drawable.bg_sakura_candles_bottom, R.drawable.bg_sakura_candles_thumb),
            bg("petals", "Лепестки", R.drawable.bg_sakura_petals_top, R.drawable.bg_sakura_petals_center, R.drawable.bg_sakura_petals_bottom, R.drawable.bg_sakura_petals_thumb),
            bg("ribbon", "Лента", R.drawable.bg_sakura_ribbon_top, R.drawable.bg_sakura_ribbon_center, R.drawable.bg_sakura_ribbon_bottom, R.drawable.bg_sakura_ribbon_thumb),
            bg("branch", "Ветка", R.drawable.bg_sakura_branch_top, R.drawable.bg_sakura_branch_center, R.drawable.bg_sakura_branch_bottom, R.drawable.bg_sakura_branch_thumb)
        ),
        // Midnight (16.12.2026) — тёмно-синие фоны владельца: сейф, слитки, графики, ночной город
        "midnight" to listOf(
            bg("bars", "Слитки", R.drawable.bg_midnight_bars_top, R.drawable.bg_midnight_bars_center, R.drawable.bg_midnight_bars_bottom, R.drawable.bg_midnight_bars_thumb),
            bg("coin", "Монета", R.drawable.bg_midnight_coin_top, R.drawable.bg_midnight_coin_center, R.drawable.bg_midnight_coin_bottom, R.drawable.bg_midnight_coin_thumb),
            bg("reserve", "Резерв", R.drawable.bg_midnight_reserve_top, R.drawable.bg_midnight_reserve_center, R.drawable.bg_midnight_reserve_bottom, R.drawable.bg_midnight_reserve_thumb),
            bg("network", "Сеть", R.drawable.bg_midnight_network_top, R.drawable.bg_midnight_network_center, R.drawable.bg_midnight_network_bottom, R.drawable.bg_midnight_network_thumb),
            bg("wallet", "Кошелёк", R.drawable.bg_midnight_wallet_top, R.drawable.bg_midnight_wallet_center, R.drawable.bg_midnight_wallet_bottom, R.drawable.bg_midnight_wallet_thumb),
            bg("city", "Город", R.drawable.bg_midnight_city_top, R.drawable.bg_midnight_city_center, R.drawable.bg_midnight_city_bottom, R.drawable.bg_midnight_city_thumb)
        ),
        // Arctic (16.12.2026) — светлые ледяные фоны владельца: горы, сейф, серебро (тема светлая)
        "arctic" to listOf(
            bg("vault", "Сейф", R.drawable.bg_arctic_vault_top, R.drawable.bg_arctic_vault_center, R.drawable.bg_arctic_vault_bottom, R.drawable.bg_arctic_vault_thumb),
            bg("icons", "Значки", R.drawable.bg_arctic_icons_top, R.drawable.bg_arctic_icons_center, R.drawable.bg_arctic_icons_bottom, R.drawable.bg_arctic_icons_thumb),
            bg("crystal", "Кристаллы", R.drawable.bg_arctic_crystal_top, R.drawable.bg_arctic_crystal_center, R.drawable.bg_arctic_crystal_bottom, R.drawable.bg_arctic_crystal_thumb),
            bg("candles", "Свечи", R.drawable.bg_arctic_candles_top, R.drawable.bg_arctic_candles_center, R.drawable.bg_arctic_candles_bottom, R.drawable.bg_arctic_candles_thumb),
            bg("aurora", "Сияние", R.drawable.bg_arctic_aurora_top, R.drawable.bg_arctic_aurora_center, R.drawable.bg_arctic_aurora_bottom, R.drawable.bg_arctic_aurora_thumb),
            bg("waves", "Волны", R.drawable.bg_arctic_waves_top, R.drawable.bg_arctic_waves_center, R.drawable.bg_arctic_waves_bottom, R.drawable.bg_arctic_waves_thumb)
        ),
        // Monochrome — картинки владельца 16.12.2026 (чёрно-серебряные)
        "mono" to listOf(
            bg("briefcase", "Портфель", R.drawable.bg_mono_briefcase_top, R.drawable.bg_mono_briefcase_center, R.drawable.bg_mono_briefcase_bottom, R.drawable.bg_mono_briefcase_thumb),
            bg("bull", "Бык", R.drawable.bg_mono_bull_top, R.drawable.bg_mono_bull_center, R.drawable.bg_mono_bull_bottom, R.drawable.bg_mono_bull_thumb),
            bg("exchange", "Обмен", R.drawable.bg_mono_exchange_top, R.drawable.bg_mono_exchange_center, R.drawable.bg_mono_exchange_bottom, R.drawable.bg_mono_exchange_thumb),
            bg("bars", "Слитки", R.drawable.bg_mono_bars_top, R.drawable.bg_mono_bars_center, R.drawable.bg_mono_bars_bottom, R.drawable.bg_mono_bars_thumb),
            bg("globe", "Карты", R.drawable.bg_mono_globe_top, R.drawable.bg_mono_globe_center, R.drawable.bg_mono_globe_bottom, R.drawable.bg_mono_globe_thumb),
            bg("vault", "Сейф", R.drawable.bg_mono_vault_top, R.drawable.bg_mono_vault_center, R.drawable.bg_mono_vault_bottom, R.drawable.bg_mono_vault_thumb)
        ),
        // Cyber — картинки владельца 17.12.2026 (чёрные с неоново-зелёным); верх и низ сжаты сильнее (BG_QUALITY=75)
        "cyber" to listOf(
            bg("market", "Рынок", R.drawable.bg_cyber_market_top, R.drawable.bg_cyber_market_center, R.drawable.bg_cyber_market_bottom, R.drawable.bg_cyber_market_thumb),
            bg("vault", "Сейф", R.drawable.bg_cyber_vault_top, R.drawable.bg_cyber_vault_center, R.drawable.bg_cyber_vault_bottom, R.drawable.bg_cyber_vault_thumb),
            bg("crypto", "Крипто", R.drawable.bg_cyber_crypto_top, R.drawable.bg_cyber_crypto_center, R.drawable.bg_cyber_crypto_bottom, R.drawable.bg_cyber_crypto_thumb),
            bg("bank", "Банк", R.drawable.bg_cyber_bank_top, R.drawable.bg_cyber_bank_center, R.drawable.bg_cyber_bank_bottom, R.drawable.bg_cyber_bank_thumb),
            bg("coin", "Монета", R.drawable.bg_cyber_coin_top, R.drawable.bg_cyber_coin_center, R.drawable.bg_cyber_coin_bottom, R.drawable.bg_cyber_coin_thumb),
            bg("city", "Город", R.drawable.bg_cyber_city_top, R.drawable.bg_cyber_city_center, R.drawable.bg_cyber_city_bottom, R.drawable.bg_cyber_city_thumb)
        )
    )

    /** Настройки по темам; изменение сразу перерисовывает экраны */
    var byTheme by mutableStateOf<Map<String, Cfg>>(emptyMap())
        private set

    /** Тема, к которой относится текущая палитра (для «Как в системе» — фактическая палитра) */
    private fun theme() = Appearance.palette.id

    /** Настройка темы; по умолчанию — первый фон набора, включён, 100 %. Тема без набора — без фона. */
    fun cfg(themeId: String = theme()): Cfg =
        byTheme[themeId] ?: SETS[themeId]?.firstOrNull()?.let { Cfg(it.id) } ?: Cfg(NONE, on = false)

    fun setsFor(themeId: String = theme()): List<Bg> = SETS[themeId].orEmpty()

    /** Фон, который сейчас рисуется; null — оригинальное оформление */
    fun current(): Bg? {
        val c = cfg()
        if (!c.on || c.id == NONE || c.intensity <= 0) return null
        return setsFor().firstOrNull { it.id == c.id }
    }

    val active get() = current() != null
    fun alpha(): Float = (cfg().intensity.coerceIn(0, 100)) / 100f

    fun update(themeId: String = theme(), f: (Cfg) -> Cfg) {
        byTheme = byTheme + (themeId to f(cfg(themeId)))
        save()
    }

    fun load() {
        byTheme = try { parse(prefs().getString(KEY, null)) } catch (_: Exception) { emptyMap() }
    }

    private fun save() { prefs().edit().putString(KEY, toJson(byTheme)).apply() }
    private fun prefs() = com.kurmashev.moneta.MonetaApp.instance.getSharedPreferences("appearance", 0)

    fun toJson(m: Map<String, Cfg>): String = JSONObject().apply {
        m.forEach { (t, c) -> put(t, JSONObject().put("id", c.id).put("on", c.on).put("intensity", c.intensity)) }
    }.toString()

    /** Неизвестный фон (из копии будущей версии) — первый фон набора темы */
    fun parse(s: String?): Map<String, Cfg> {
        if (s.isNullOrBlank()) return emptyMap()
        val o = JSONObject(s)
        return o.keys().asSequence().associateWith { t ->
            val c = o.getJSONObject(t)
            val id = c.optString("id", NONE).let { id -> if (id == NONE || SETS[t].orEmpty().any { it.id == id }) id else SETS[t]?.firstOrNull()?.id ?: NONE }
            Cfg(id, c.optBoolean("on", true), c.optInt("intensity", 100).coerceIn(0, 100))
        }
    }

    // ---------------- Геометрия: где рисовать сегменты ----------------

    /** Положение сегментов в координатах видимой области: верх, низ и полоса середины */
    data class Layout(val topY: Float, val bottomY: Float, val topH: Float, val bottomH: Float)

    /**
     * contentTop / contentBottom — начало и конец всей страницы относительно видимой области (могут быть за экраном).
     * Короткая страница — фон не короче экрана: низ украшений у нижнего края.
     */
    fun layout(contentTop: Float, contentBottom: Float, viewH: Float, width: Float, topW: Int, topHpx: Int, botW: Int, botHpx: Int): Layout {
        val bottom = maxOf(contentBottom, contentTop + viewH)
        return Layout(contentTop, bottom, topHpx * width / topW, botHpx * width / botW)
    }

    internal fun DrawScope.paint(top: ImageBitmap, center: ImageBitmap, bottom: ImageBitmap, contentTop: Float, contentBottom: Float, a: Float) {
        val w = size.width
        val l = layout(contentTop, contentBottom, size.height, w, top.width, top.height, bottom.width, bottom.height)
        // середина: только видимая часть страницы — рисуем полосу на высоту экрана, а не на всю страницу
        val y0 = maxOf(l.topY, 0f); val y1 = minOf(l.bottomY, size.height)
        if (y1 > y0) drawImage(center, IntOffset.Zero, IntSize(center.width, center.height),
            IntOffset(0, y0.toInt()), IntSize(w.toInt() + 1, (y1 - y0).toInt() + 1), alpha = a)
        if (l.topY + l.topH > 0 && l.topY < size.height)
            drawImage(top, IntOffset.Zero, IntSize(top.width, top.height), IntOffset(0, l.topY.toInt()), IntSize(w.toInt() + 1, l.topH.toInt()), alpha = a)
        val by = l.bottomY - l.bottomH
        if (by < size.height && l.bottomY > 0)
            drawImage(bottom, IntOffset.Zero, IntSize(bottom.width, bottom.height), IntOffset(0, by.toInt()), IntSize(w.toInt() + 1, l.bottomH.toInt() + 1), alpha = a)
    }

    /** Начало и конец страницы списка: размеры элементов вне экрана берутся из уже увиденных (или средний) */
    fun lazyExtent(s: LazyListState, seen: SeenSizes, viewH: Float): Pair<Float, Float> {
        val info = s.layoutInfo
        val items = info.visibleItemsInfo
        if (items.isEmpty()) return 0f to viewH
        items.forEach { seen.put(it.index, it.size) }
        val gap = info.mainAxisItemSpacing
        val first = items.first(); val last = items.last()
        val shift = -info.viewportStartOffset                     // смещение координат элементов к видимой области
        val before = seen.extent(0, first.index, gap)
        val after = seen.extent(last.index + 1, info.totalItemsCount, gap)
        val top = first.offset + shift - before - info.beforeContentPadding
        val bottom = last.offset + shift + last.size + after + info.afterContentPadding
        return top to bottom
    }
}

/** Высоты уже увиденных элементов списка; среднее поддерживается на ходу, без перебора в каждом кадре */
class SeenSizes {
    private val sizes = HashMap<Int, Int>()
    private var sum = 0L
    fun put(index: Int, size: Int) { val old = sizes.put(index, size); if (old != size) sum += size - (old ?: 0) }
    fun average(): Double = if (sizes.isEmpty()) 0.0 else sum.toDouble() / sizes.size

    /**
     * Высота элементов [from, to). Рядом с экраном — точно, как раньше; если их больше [NEAR], край страницы далеко за
     * экраном и украшения не видны — хватает среднего. Иначе в длинных «Операциях» каждый кадр перебирались все строки.
     */
    fun extent(from: Int, to: Int, gap: Int): Float {
        val n = to - from
        if (n <= 0) return 0f
        val avg = average()
        if (n > NEAR) return (n * (avg + gap)).toFloat()
        var h = 0.0
        for (i in from until to) h += (sizes[i]?.toDouble() ?: avg) + gap
        return h.toFloat()
    }
    companion object { const val NEAR = 60 }
}

/**
 * BG-001 (15.12.2026): фон рисовался `drawBehind` на самом списке — этот слой не обрезается границами списка, поэтому при
 * прокрутке верхний сегмент (отрицательная координата) ложился ПОВЕРХ заголовка и фильтров, нарисованных раньше, и фон
 * начинался под заголовком. Теперь фон — отдельный нижний слой корневого контейнера экрана (`backdropRoot`), обрезанный
 * его границами; список лишь сообщает положение страницы (`backdropList`). Слои: цвет темы → фон → содержимое →
 * заголовки и фильтры → нижняя панель (Scaffold). Фон не принимает нажатий — это только рисование.
 */
class BackdropAnchor {
    internal var lazy: LazyListState? = null
    internal var scroll: ScrollState? = null
    internal val seen = SeenSizes()
    internal var rootY by mutableStateOf(0f)
    internal var listY by mutableStateOf(0f)
    internal var listH by mutableStateOf(0f)
}

@Composable
fun rememberBackdropAnchor(): BackdropAnchor = remember { BackdropAnchor() }

/** Начало и конец страницы в координатах корня экрана: верх фона — у верха экрана, низ — в конце содержимого */
fun Backdrop.rootPage(extentTop: Float, extentBottom: Float, listTopInRoot: Float): Pair<Float, Float> =
    extentTop to (listTopInRoot + extentBottom)

/** Нижний слой корневого контейнера экрана: фон во весь экран, обрезан его границами, под всеми дочерними элементами */
fun Modifier.backdropRoot(a: BackdropAnchor): Modifier = composed {
    val bg = Backdrop.current() ?: return@composed this
    val segs = rememberSegs(bg)
    val alpha = Backdrop.alpha()
    this.onGloballyPositioned { a.rootY = it.positionInRoot().y }.drawBehind {
        val listTop = a.listY - a.rootY
        val (top, bottom) = when {
            a.lazy != null -> Backdrop.lazyExtent(a.lazy!!, a.seen, a.listH).let { (t, b) -> Backdrop.rootPage(t, b, listTop) }
            a.scroll != null -> a.scroll!!.let { sc -> Backdrop.rootPage(-sc.value.toFloat(), a.listH + sc.maxValue - sc.value, listTop) }
            else -> 0f to size.height
        }
        clipRect { with(Backdrop) { paint(segs.top, segs.center, segs.bottom, top, bottom, alpha) } }
    }
}

/** Прокручиваемый список экрана сообщает фону своё положение (сам ничего не рисует) */
fun Modifier.backdropList(a: BackdropAnchor, state: LazyListState): Modifier =
    this.onGloballyPositioned { a.lazy = state; a.scroll = null; a.listY = it.positionInRoot().y; a.listH = it.size.height.toFloat() }

fun Modifier.backdropList(a: BackdropAnchor, state: ScrollState): Modifier =
    this.onGloballyPositioned { a.scroll = state; a.lazy = null; a.listY = it.positionInRoot().y; a.listH = it.size.height.toFloat() }

/** Изображения выбранного фона: декодируются один раз и живут, пока фон не сменят */
private class Segs(val top: ImageBitmap, val center: ImageBitmap, val bottom: ImageBitmap)

@Composable
private fun rememberSegs(bg: Backdrop.Bg): Segs {
    val t = rememberArt(bg.top); val c = rememberArt(bg.center); val b = rememberArt(bg.bottom)
    return remember(t, c, b) { Segs(t, c, b) }
}

/** Фон неподвижного экрана */
fun Modifier.backdrop(): Modifier = composed {
    val bg = Backdrop.current() ?: return@composed this
    val segs = rememberSegs(bg)
    val a = Backdrop.alpha()
    drawBehind { clipRect { with(Backdrop) { paint(segs.top, segs.center, segs.bottom, 0f, size.height, a) } } }
}
