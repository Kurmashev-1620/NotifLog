package com.kurmashev.moneta.ui

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kurmashev.moneta.MonetaApp
import com.kurmashev.moneta.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/*
 * App Icon Customization (с 1.6.8; набор заменён 14.12.2026 по рисунку владельца — 9 жёлтых иконок с чёрным знаком).
 * Смена — настоящая смена ярлыка на рабочем столе: у каждого варианта свой activity-alias с MAIN/LAUNCHER, включён ровно
 * один. Приложение одно (ZeniActivity), поэтому уведомления, фоновые службы, WorkManager, пуши банков и чеки не зависят
 * от выбранной иконки. Идентификаторы и псевдонимы прежних шести вариантов сохранены (выбор в настройках и копиях не
 * теряется) — им достались новые рисунки; три новых варианта — со своими псевдонимами.
 * Состояние выбора — единственный источник [current]: заставка, блокировка, «Внешний вид» и экран выбора читают его.
 * Хранится в настройках (ключ «appIcon»), без таблиц финансовой базы; переносится резервной копией (v7, settings.appIcon).
 */
object AppIcons {
    data class Variant(val id: String, val title: String, val concept: String, val alias: String, val fg: Int)

    const val CLASSIC = "classic"
    const val PREF = "appIcon"

    /** Порядок — как на рисунке владельца (3 × 3) и на экране выбора */
    val ALL = listOf(
        Variant(CLASSIC, "Кошелёк", "Фирменный знак ZENI", ".ui.MainActivity", R.drawable.ic_zeni_classic_fg),
        Variant("signature", "Дзени", "Иероглиф 銭 — «деньги»", ".ui.IconSignature", R.drawable.ic_zeni_signature_fg),
        Variant("titanium", "Карты", "Кошелёк и банковская карта", ".ui.IconTitanium", R.drawable.ic_zeni_titanium_fg),
        Variant("flow", "Рост", "График роста капитала", ".ui.IconFlow", R.drawable.ic_zeni_flow_fg),
        Variant("receipt", "Чек", "Покупки по чекам", ".ui.IconReceipt", R.drawable.ic_zeni_receipt_fg),
        Variant("bag", "Покупки", "Сумка покупок", ".ui.IconBag", R.drawable.ic_zeni_bag_fg),
        Variant("layers", "Слои", "Счета и накопления", ".ui.IconLayers", R.drawable.ic_zeni_layers_fg),
        Variant("orbit", "Монеты", "Стопки монет", ".ui.IconOrbit", R.drawable.ic_zeni_orbit_fg),
        Variant("vault", "Банк", "Банк и сбережения", ".ui.IconVault", R.drawable.ic_zeni_vault_fg)
    )
    const val RECOMMENDED = CLASSIC

    /** Неизвестный или недоступный идентификатор (из копии новой версии, повреждённой настройки) — классическая иконка */
    fun parse(id: String?): String = ALL.firstOrNull { it.id == id?.trim() }?.id ?: CLASSIC
    fun variant(id: String?): Variant = ALL.first { it.id == parse(id) }

    private val state = MutableStateFlow(CLASSIC)
    val current: StateFlow<String> = state

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("moneta", Context.MODE_PRIVATE)
    private fun component(ctx: Context, v: Variant) = ComponentName(ctx.packageName, "com.kurmashev.moneta" + v.alias)

    /** Включён ли ярлык варианта на самом деле (с учётом значения по умолчанию из манифеста) */
    fun isEnabled(ctx: Context, v: Variant): Boolean =
        when (ctx.packageManager.getComponentEnabledSetting(component(ctx, v))) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
            PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> v.id == CLASSIC   // в манифесте включён только классический
            else -> false
        }

    fun enabledIds(ctx: Context): List<String> = ALL.filter { isEnabled(ctx, it) }.map { it.id }

    /**
     * При запуске. Обновление с прежней версии: настройки нет — ничего не меняем (остаётся классическая).
     * Если ярлыки расходятся с настройкой (восстановление из копии, сбой посреди переключения) — приводим к настройке.
     */
    fun init(ctx: Context) {
        val p = prefs(ctx)
        val saved = p.getString(PREF, null)
        val id = parse(saved)
        state.value = id
        if (saved != null && saved != id) p.edit().putString(PREF, id).apply()
        if (saved != null && enabledIds(ctx) != listOf(id)) switchComponents(ctx, id)
    }

    /**
     * Сменить иконку: сначала включить новый ярлык, затем выключить остальные — в любой момент есть хотя бы один,
     * а после — ровно один. DONT_KILL_APP: приложение не перезапускается, вход в Google и настройки не сбрасываются.
     * Некоторые оболочки рабочего стола обновляют ярлык с задержкой — это не ошибка смены.
     */
    fun apply(ctx: Context, id: String): String {
        val target = parse(id)
        prefs(ctx).edit().putString(PREF, target).commit()
        switchComponents(ctx, target)
        state.value = target
        return target
    }

    private fun switchComponents(ctx: Context, id: String) {
        val pm = ctx.packageManager
        val target = variant(id)
        pm.setComponentEnabledSetting(component(ctx, target), PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP)
        ALL.filter { it.id != target.id }.forEach {
            pm.setComponentEnabledSetting(component(ctx, it), PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
        }
    }

    /** Для резервной копии */
    fun savedId(ctx: Context): String? = prefs(ctx).getString(PREF, null)
}

/**
 * Иконка варианта внутри приложения — так, как её покажет рабочий стол: видимая часть адаптивной иконки —
 * центральные 72 из 108 dp, поэтому слой переднего плана увеличивается в 1,5 раза и обрезается по форме.
 */
@Composable
fun AppIconImage(id: String, size: Dp, shape: Shape = RoundedCornerShape(size * 0.28f)) {
    val v = AppIcons.variant(id)
    Box(Modifier.size(size).clip(shape).background(Color(0xFFFCCE06)), contentAlignment = Alignment.Center) {   // = @color/zeni_icon_yellow
        Image(painterResource(v.fg), v.title, modifier = Modifier.requiredSize(size * 1.5f))
    }
}

/** Логотип ZENI на внутренних экранах — всегда выбранная иконка (единый источник [AppIcons.current]) */
@Composable
fun ZeniLogo(size: Dp, shape: Shape = RoundedCornerShape(size * 0.28f)) {
    val id by AppIcons.current.collectAsState()
    AppIconImage(id, size, shape)
}

private enum class PreviewMode(val title: String) { HOME("Рабочий стол"), LIST("Список"), LOCK("Блокировка"), SPLASH("Заставка") }

/** Экран «Внешний вид» → «Иконка приложения» */
@Composable
fun AppIconScreen(onBack: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val view = LocalView.current
    val installed by AppIcons.current.collectAsState()
    var picked by remember { mutableStateOf(installed) }
    var mode by remember { mutableStateOf(PreviewMode.HOME) }
    var done by remember { mutableStateOf<String?>(null) }
    val v = AppIcons.variant(picked)

    Column(Modifier.fillMaxSize().background(C.Bg)) {
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)).background(C.Header)
            .statusBarsPadding().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onBack) { Icon(Icons.Filled.ArrowBack, "Назад", tint = C.Text) }
            Text("Иконка приложения", color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Z.gutter, vertical = 12.dp)) {
            // предпросмотр выбранного (ещё не установленного) варианта
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(Z.rCard)).background(C.Card).padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Crossfade(picked to mode, animationSpec = Motion.tween(Motion.TAB), label = "iconPreview") { (id, m) -> IconPreview(id, m) }
                Spacer(Modifier.height(12.dp))
                Text(v.title, color = C.Text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                Text(v.concept, color = C.Dim, fontSize = 13.sp)
                Text(if (picked == installed) "Установленная иконка" else "Предпросмотр — иконка ещё не изменена",
                    color = if (picked == installed) C.Income else C.Gold, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                Spacer(Modifier.height(12.dp))
                ZeniSegmented(PreviewMode.values().toList(), mode, { it.title }) { mode = it }
            }
            Row(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Иконки ZENI", color = C.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text("${AppIcons.ALL.size} вариантов", color = C.Dim, fontSize = 13.sp)
            }
            // адаптивная сетка: 3 колонки на телефоне, больше — на широком экране
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val cols = if (maxWidth > 560.dp) 6 else 3
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppIcons.ALL.chunked(cols).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            row.forEach { it2 ->
                                IconCard(it2, selected = it2.id == picked, active = it2.id == installed, Modifier.weight(1f)) {
                                    if (picked != it2.id) { picked = it2.id; Haptic.tick(view) }
                                }
                            }
                            repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
            Text("Рабочий стол некоторых телефонов обновляет ярлык с задержкой в несколько секунд. Если иконка не сменилась сразу — подождите или перезапустите рабочий стол.",
                color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp))
        }
        Column(Modifier.fillMaxWidth().background(C.Bg).navigationBarsPadding().padding(horizontal = Z.gutter, vertical = 10.dp)) {
            ZeniButton(if (picked == installed) "Иконка установлена" else "Применить", Modifier.fillMaxWidth(), enabled = picked != installed) {
                val id = AppIcons.apply(ctx.applicationContext, picked)
                Haptic.success(view)
                done = AppIcons.variant(id).title
            }
            if (installed != AppIcons.CLASSIC)
                TextButton({ picked = AppIcons.CLASSIC }, Modifier.align(Alignment.CenterHorizontally)) {
                    Text("Вернуть основную иконку", color = C.Dim)
                }
        }
    }
    done?.let { t ->
        AlertDialog(onDismissRequest = { done = null }, containerColor = C.Sheet,
            icon = { Icon(Icons.Filled.CheckCircle, null, tint = C.Income) },
            title = { Text("Иконка изменена", color = C.Text) },
            text = { Text("Установлена «$t». Ярлык на рабочем столе обновится в течение нескольких секунд — это зависит от оболочки телефона. Настройки и вход в Google сохранены.", color = C.Text) },
            confirmButton = { TextButton({ done = null }) { Text("Готово", color = C.Gold) } })
    }
}

@Composable
private fun IconCard(v: AppIcons.Variant, selected: Boolean, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val border by animateColorAsState(if (selected) C.Gold else ZC.Divider, Motion.tween(Motion.TAB), label = "iconBorder")
    val bg by animateColorAsState(if (selected) ZC.Elevated else C.Card, Motion.tween(Motion.TAB), label = "iconBg")
    Column(modifier.clip(RoundedCornerShape(18.dp)).background(bg).border(if (selected) 1.5.dp else 1.dp, border, RoundedCornerShape(18.dp))
        .pressable(onClick = onClick).padding(vertical = 12.dp, horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        AppIconImage(v.id, 64.dp)
        Spacer(Modifier.height(8.dp))
        Text(v.title, color = C.Text, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1)
        Box(Modifier.height(18.dp), contentAlignment = Alignment.Center) {
            if (active) Icon(Icons.Filled.CheckCircle, "Установлена", tint = C.Gold, modifier = Modifier.size(16.dp))
        }
    }
}

/** Как иконка будет выглядеть: рабочий стол, список приложений, экран блокировки ZENI, заставка */
@Composable
private fun IconPreview(id: String, mode: PreviewMode) {
    val w = Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(16.dp))
    val ghost = Color(0x22FFFFFF)
    when (mode) {
        PreviewMode.HOME -> Box(w.background(Brush.verticalGradient(listOf(Color(0xFF1B1F2A), Color(0xFF0B0C10)))), contentAlignment = Alignment.Center) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                repeat(2) { r ->
                    Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        repeat(4) { c ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                if (r == 0 && c == 1) AppIconImage(id, 52.dp, CircleShape)
                                else Box(Modifier.size(52.dp).clip(CircleShape).background(ghost))
                                Text(if (r == 0 && c == 1) "ZENI" else "", color = Color.White, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp).height(14.dp))
                            }
                        }
                    }
                }
            }
        }
        PreviewMode.LIST -> Column(w.background(Color(0xFF0E0E10)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(false, true, false).forEach { me ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (me) AppIconImage(id, 40.dp) else Box(Modifier.size(40.dp).clip(RoundedCornerShape(11.dp)).background(ghost))
                    Spacer(Modifier.width(12.dp))
                    if (me) Text("ZENI", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    else Box(Modifier.width(110.dp).height(10.dp).clip(RoundedCornerShape(5.dp)).background(ghost))
                }
            }
        }
        PreviewMode.LOCK -> Column(w.background(C.Bg), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            AppIconImage(id, 64.dp)
            Text("ZENI", color = C.Text, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
            Text("Данные защищены", color = C.Dim, fontSize = 12.sp)
            Icon(Icons.Filled.Fingerprint, null, tint = C.Gold, modifier = Modifier.padding(top = 8.dp).size(22.dp))
        }
        PreviewMode.SPLASH -> Column(w.background(Color.Black), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            AppIconImage(id, 76.dp, RoundedCornerShape(21.dp))
            Text("ZENI", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 3.sp, modifier = Modifier.padding(top = 10.dp),
                textAlign = TextAlign.Center)
        }
    }
}
