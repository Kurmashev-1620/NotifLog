package com.kurmashev.moneta.ui

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kurmashev.moneta.MonetaApp
import com.kurmashev.moneta.data.Setup
import com.kurmashev.moneta.data.StatusEngine
import com.kurmashev.moneta.data.StatusEngine.State
import com.kurmashev.moneta.data.StatusEngine.Target
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.first

/**
 * ZENI Status: сбор снимка состояния для [StatusEngine] и общие элементы — кольцо готовности, строка проверки,
 * переходы к исправлению. Только локальные данные и разрешения Android: ни одного сетевого запроса.
 */
object StatusCenter {

    fun listenerComponent(ctx: Context) = ComponentName(ctx, com.kurmashev.moneta.push.PushListener::class.java)

    fun postNotificationsGranted(ctx: Context): Boolean? =
        if (Build.VERSION.SDK_INT < 33) null
        else ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED

    fun batteryUnrestricted(ctx: Context): Boolean? = try {
        ctx.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(ctx.packageName)
    } catch (_: Exception) { null }

    fun canAuthenticate(ctx: Context): Boolean = try {
        androidx.biometric.BiometricManager.from(ctx).canAuthenticate(
            androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK or
                androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL) == androidx.biometric.BiometricManager.BIOMETRIC_SUCCESS
    } catch (_: Exception) { false }

    suspend fun inputs(ctx: Context): StatusEngine.Inputs {
        val prefs = MonetaApp.instance.prefs
        val access = hasPushAccess(ctx)
        val rules = try { withContext(Dispatchers.IO) { MonetaApp.dao.sourceRulesOnce() } } catch (_: Exception) { emptyList() }
        val inbox = try { withContext(Dispatchers.IO) { MonetaApp.dao.pushInbox().first().size } } catch (_: Exception) { 0 }
        val migration = try { withContext(Dispatchers.IO) { com.kurmashev.moneta.data.MigrationGuard.syncBlockReason(ctx) } } catch (_: Exception) { null }
        val key = prefs.geminiKey
        val rateDay = try { withContext(Dispatchers.IO) { MonetaApp.dao.latestRates().first().maxOfOrNull { it.date } } ?: "" } catch (_: Exception) { "" }
        return StatusEngine.Inputs(
            now = System.currentTimeMillis(),
            name = prefs.userName, base = prefs.baseCurrency, skipped = Setup.skipped, wizardFinished = Setup.finished,
            googleOn = prefs.googleOn, googleEmail = prefs.googleEmail, needSignIn = prefs.needSignIn, sheetId = prefs.sheetId,
            lastSync = prefs.lastSync, lastSyncOk = prefs.lastSyncOk, lastSyncMessage = prefs.lastSyncMessage,
            dirty = prefs.dirty,
            lastBackup = prefs.lastBackup, backupHeld = prefs.backupHeld, restoreOffer = prefs.restoreOffer,
            migrationBlock = migration,
            integrityAt = Setup.integrityAt("fin"), integrityLevel = Setup.integrityLevel("fin"), integritySummary = Setup.integritySummary("fin"),
            knIntegrityAt = Setup.integrityAt("kn"), knIntegrityLevel = Setup.integrityLevel("kn"), knIntegritySummary = Setup.integritySummary("kn"),
            rateDay = rateDay, rateFresh = rateDay.isNotEmpty() && rateDay >= com.kurmashev.moneta.data.Rates.day(System.currentTimeMillis() - 2 * 86_400_000L),
            geminiKey = prefs.secretState().name, geminiCheck = Setup.geminiCheckFor(key), geminiModel = Setup.geminiCheckModel,
            geminiCheckAt = Setup.geminiCheckAt, geminiOkAt = Setup.geminiOkAtFor(key),
            geminiDetail = if (Setup.geminiCheckFor(key).isNotEmpty()) Setup.geminiCheckDetail else "",
            pushAccess = access, listenerConnected = com.kurmashev.moneta.push.PushListener.connected,
            linkedBanks = rules.count { it.accountId != null && it.trust >= 0 },
            knownBanks = if (prefs.lastPushAt > 0 || inbox > 0 || rules.isNotEmpty()) 1 else 0,
            batteryUnrestricted = batteryUnrestricted(ctx), postNotifications = postNotificationsGranted(ctx),
            lastPushAt = prefs.lastPushAt, inbox = inbox,
            appearanceTouched = ctx.getSharedPreferences("appearance", 0).getBoolean("touched", false),
            themeName = try { "тема " + Appearance.palette.name } catch (_: Exception) { "" },
            canAuthenticate = canAuthenticate(ctx), lockOn = Appearance.lockEnabled,
            updateCheckAt = Setup.updateCheckAt, updateCheckOk = Setup.updateCheckOk,
            version = try { "ZENI ${com.kurmashev.moneta.update.Updater.currentName(ctx)} · сборка ${com.kurmashev.moneta.update.Updater.currentCode(ctx)}" } catch (_: Exception) { "" }
        )
    }

    suspend fun checks(ctx: Context) = StatusEngine.build(inputs(ctx))

    /** Системные экраны Android; переходы внутри ZENI делает вызывающий экран */
    fun openListenerSettings(ctx: Context) {
        val i = if (Build.VERSION.SDK_INT >= 30)
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, listenerComponent(ctx).flattenToString())
        else Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        try { ctx.startActivity(i) } catch (_: Exception) {
            try { ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) } catch (_: Exception) {}
        }
    }

    /** «О приложении» — здесь на Android 13+ разрешают «ограниченные настройки» для установленных не из магазина */
    fun openAppInfo(ctx: Context) {
        try { ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + ctx.packageName))) } catch (_: Exception) {}
    }

    fun openBattery(ctx: Context) {
        try { ctx.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) } catch (_: Exception) { openAppInfo(ctx) }
    }

    fun openAppNotifications(ctx: Context) {
        try {
            ctx.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName))
        } catch (_: Exception) { openAppInfo(ctx) }
    }

    fun openDeviceSecurity(ctx: Context) {
        try { ctx.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS)) } catch (_: Exception) {
            try { ctx.startActivity(Intent(Settings.ACTION_SETTINGS)) } catch (_: Exception) {}
        }
    }

    fun rebind(ctx: Context) {
        try { com.kurmashev.moneta.push.KeepAliveService.rebindListener(ctx) } catch (_: Exception) {}
    }

    /** Исправления, которые ведут в настройки Android. true — обработано здесь; остальное открывает сам экран ZENI */
    fun handleSystem(ctx: Context, t: Target): Boolean {
        when (t) {
            Target.LISTENER_SETTINGS -> openListenerSettings(ctx)
            Target.LISTENER_REBIND -> rebind(ctx)
            Target.BATTERY -> openBattery(ctx)
            Target.POST_NOTIFICATIONS -> openAppNotifications(ctx)
            Target.DEVICE_SECURITY -> openDeviceSecurity(ctx)
            else -> return false
        }
        return true
    }

    /** Цвет состояния: зелёный — готово, жёлтый — внимание, красный — ошибка, серый — не применимо/отключено */
    @Composable
    fun color(s: State): Color = when (s) {
        State.OK -> C.Income
        State.ERROR -> C.Expense
        State.WARN, State.NOT_SET, State.UNAVAILABLE -> ZC.Warn
        State.CHECKING -> ZC.Info
        State.OFF, State.N_A, State.NOT_CHECKED, State.INFO -> ZC.Inactive
    }
}

/** Кольцо настройки: «100%» и подпись. Цвет — по работоспособности: красный при ошибках, жёлтый при предупреждениях */
@Composable
fun ReadinessRing(percent: Int, size: Dp = 132.dp, label: String = "Настройка", color: Color = C.Gold) {
    val track = ZC.Elevated
    val f by androidx.compose.animation.core.animateFloatAsState(percent.coerceIn(0, 100) / 100f,
        androidx.compose.animation.core.tween(Motion.CHART), label = "ring")
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize().padding(6.dp)) {
            val st = Stroke(10.dp.toPx(), cap = StrokeCap.Round)
            drawArc(track, 0f, 360f, false, style = st)
            if (f > 0f) drawArc(color, -90f, 360f * f, false, style = st)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$percent%", color = C.Text, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            Text(label, color = C.Dim, fontSize = 12.sp)
        }
    }
}

/** Ошибка не прячется за высоким процентом (STATUS-001): цвет кольца говорит о работоспособности, процент — о настройке */
@Composable
fun ringColor(s: StatusEngine.Summary): Color = when {
    s.errors.isNotEmpty() -> C.Expense
    s.warnings.isNotEmpty() || !s.complete -> ZC.Warn
    else -> C.Income
}

/** «Настройка завершена» или «Осталось настроить 2 функции» — с правильным окончанием */
fun leftText(n: Int): String = when {
    n == 0 -> "Настройка завершена"
    else -> "Осталось настроить $n " + when {
        n % 100 in 11..14 -> "функций"
        n % 10 == 1 -> "функцию"
        n % 10 in 2..4 -> "функции"
        else -> "функций"
    }
}

private fun ru(n: Int, one: String, few: String, many: String) = when {
    n % 100 in 11..14 -> many
    n % 10 == 1 -> one
    n % 10 in 2..4 -> few
    else -> many
}

/** Короткое имя проблемы для сводки: «Gemini недоступен», «Google Таблица» */
private fun shortName(c: StatusEngine.Check): String = when (c.id) {
    "gemini" -> if (c.state == State.UNAVAILABLE) "Gemini недоступен" else "Gemini"
    "update" -> if (c.state == State.UNAVAILABLE) "проверка обновлений не удалась" else "обновления"
    else -> c.title
}

/**
 * Работоспособность отдельно от настройки (STATUS-001): «1 ошибка: …», «1 временное предупреждение: Gemini недоступен».
 * Временные сбои не называются ненастроенными, отключённое вами — не неисправность.
 */
fun healthLines(s: StatusEngine.Summary): List<Pair<State, String>> {
    val out = ArrayList<Pair<State, String>>()
    if (s.errors.isNotEmpty()) out += State.ERROR to "${s.errors.size} ${ru(s.errors.size, "ошибка", "ошибки", "ошибок")}: " +
        s.errors.joinToString(", ") { shortName(it) }
    val tmp = s.temporary
    val other = s.warnings - tmp.toSet()
    if (tmp.isNotEmpty()) out += State.UNAVAILABLE to "${tmp.size} ${ru(tmp.size, "временное предупреждение", "временных предупреждения", "временных предупреждений")}: " +
        tmp.joinToString(", ") { shortName(it) }
    if (other.isNotEmpty()) out += State.WARN to "${other.size} ${ru(other.size, "предупреждение", "предупреждения", "предупреждений")}: " +
        other.joinToString(", ") { shortName(it) }
    if (s.errors.isEmpty() && s.warnings.isEmpty()) out += State.OK to "Ошибок и предупреждений нет"
    if (s.notChecked.isNotEmpty()) out += State.NOT_CHECKED to "Не проверено: ${s.notChecked.size}"
    if (s.skipped.isNotEmpty()) out += State.OFF to "Отключено вами: ${s.skipped.size} — в процент не входит"
    return out
}

@Composable
fun HealthLines(s: StatusEngine.Summary) {
    healthLines(s).forEach { (st, t) ->
        Text(t, color = if (st == State.OK || st == State.NOT_CHECKED || st == State.OFF) C.Dim else StatusCenter.color(st),
            fontSize = 13.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

/** Подпись пункта «ZENI Status» в «Ещё»: процент настройки и, отдельно, ошибки и предупреждения */
fun statusSubtitle(s: StatusEngine.Summary): String = "настройка ${s.percent}%" + when {
    s.errors.isNotEmpty() -> " · ${s.errors.size} ${ru(s.errors.size, "ошибка", "ошибки", "ошибок")}"
    s.warnings.isNotEmpty() -> " · ${s.warnings.size} ${ru(s.warnings.size, "предупреждение", "предупреждения", "предупреждений")}"
    else -> " · всё работает"
}

/** Строка проверки: точка состояния, название, значение; у проблемы — причина, последствие и кнопка исправления */
@Composable
fun StatusCheckRow(c: StatusEngine.Check, expanded: Boolean = c.problem, onFix: ((StatusEngine.Check) -> Unit)?) {
    val col = StatusCenter.color(c.state)
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Card).padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(9.dp).clip(CircleShape).background(col))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(c.title, color = C.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                val v = listOf(c.state.label.takeIf { c.state != State.OK && c.state != State.INFO }, c.value.takeIf { it.isNotBlank() })
                    .filterNotNull().joinToString(" · ")
                if (v.isNotEmpty()) Text(v, color = C.Dim, fontSize = 13.sp)
            }
            if (onFix != null && c.fix.isNotBlank() && c.target != Target.NONE && c.state != State.OK && c.state != State.INFO) {
                Spacer(Modifier.width(8.dp))
                TextButton(onClick = { onFix(c) }) { Text(c.fix, color = C.Gold, fontSize = 14.sp) }
            }
        }
        if (expanded && (c.cause.isNotBlank() || c.consequence.isNotBlank())) {
            Spacer(Modifier.height(6.dp))
            if (c.cause.isNotBlank()) Text(c.cause, color = C.Dim, fontSize = 13.sp)
            if (c.consequence.isNotBlank()) Text(c.consequence, color = C.Dim.copy(alpha = 0.85f), fontSize = 12.sp)
        }
    }
}
