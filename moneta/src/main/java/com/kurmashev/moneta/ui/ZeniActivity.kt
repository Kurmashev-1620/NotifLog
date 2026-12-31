package com.kurmashev.moneta.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.kurmashev.moneta.MonetaApp
import com.kurmashev.moneta.data.CURRENCIES
import com.kurmashev.moneta.data.PeriodType
import com.kurmashev.moneta.data.Rates
import com.kurmashev.moneta.data.Seed
import com.kurmashev.moneta.data.Setup
import com.kurmashev.moneta.google.SyncWorker
import com.kurmashev.moneta.google.GoogleSync
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class ZeniActivity : androidx.fragment.app.FragmentActivity() {
    companion object {
        /** Приложение заблокировано — нужен отпечаток / PIN телефона */
        val locked = mutableStateOf(false)
        private var lastStop = 0L
        /** Куда перейти по нажатию на виджет или уведомление (add/EXPENSE, scan, budgets…) */
        val pendingRoute = mutableStateOf<String?>(null)
        /** Заставка уже показана в этом процессе — при тёплом запуске её нет */
        var splashDone = false
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        intent.getStringExtra("route")?.let { pendingRoute.value = it }
    }

    // Синхронизация с Google при открытии и при сворачивании приложения
    override fun onStart() {
        super.onStart()
        // вернулись больше чем через минуту — снова спросить отпечаток
        if (Appearance.lockEnabled && lastStop > 0 && System.currentTimeMillis() - lastStop > 60_000) locked.value = true
        if (android.os.Build.VERSION.SDK_INT >= 33) setRecentsScreenshotEnabled(!Appearance.lockEnabled)
        // Уведомления банков: держим службу живой и просим разрешение на свой значок (Android 13+)
        if (hasPushAccess(this)) {
            com.kurmashev.moneta.push.KeepAliveService.start(this)
            com.kurmashev.moneta.push.KeepAliveService.rebindListener(this)
            if (android.os.Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
            ) requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 7)
        }
        SyncWorker.soon(this, 2)
        SyncWorker.periodic(this)
        com.kurmashev.moneta.data.Recurring.schedule(this)
    }

    override fun onStop() {
        super.onStop()
        lastStop = System.currentTimeMillis()
        if (MonetaApp.instance.prefs.dirty) SyncWorker.soon(this, 3)
    }

    /** Пока приложение на экране — каждые 20 секунд проверяем, не поменяли ли таблицу на компьютере */
    private fun watchSheet() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) {
                    delay(20_000)
                    try {
                        when (GoogleSync.sheetState(this@ZeniActivity)) {
                            true -> GoogleSync.run(this@ZeniActivity)
                            false -> GoogleSync.markChecked()
                            null -> Unit
                        }
                    } catch (_: Exception) {}
                }
            }
        }
    }

    /** Отпечаток / лицо или PIN-код телефона */
    fun authenticate() {
        val prompt = androidx.biometric.BiometricPrompt(this, androidx.core.content.ContextCompat.getMainExecutor(this),
            object : androidx.biometric.BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: androidx.biometric.BiometricPrompt.AuthenticationResult) {
                    locked.value = false
                }
            })
        val info = androidx.biometric.BiometricPrompt.PromptInfo.Builder()
            .setTitle("ZENI").setSubtitle("Подтвердите, что это вы")
            .setAllowedAuthenticators(androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK or
                androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL)
            .build()
        try { prompt.authenticate(info) } catch (_: Exception) { locked.value = false }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Appearance.lockEnabled) locked.value = true
        intent?.getStringExtra("route")?.let { pendingRoute.value = it }
        watchSheet()
        setContent {
            MonetaTheme {
                // значки статус-бара: тёмные на светлой теме, светлые на тёмной
                val view = androidx.compose.ui.platform.LocalView.current
                val light = C.isLight
                SideEffect {
                    androidx.core.view.WindowCompat.getInsetsController(window, view).apply {
                        isAppearanceLightStatusBars = light; isAppearanceLightNavigationBars = light
                    }
                }
                // Onboarding 2.1: новая установка (валюта не выбрана) или незаконченный мастер — сначала мастер настройки,
                // с первого незавершённого шага. Завершённый мастер сам не открывается — ни после перезапуска, ни после обновления
                var wizard by remember { mutableStateOf(Setup.opensAtLaunch(MonetaApp.instance.prefs.baseCurrency)) }
                val wizardStart = remember { Setup.resumeStep(MonetaApp.instance.prefs.baseCurrency) }
                Surface(Modifier.fillMaxSize(), color = C.Bg) {
                    if (locked.value) LockScreen { authenticate() }
                    else if (wizard) SetupWizard(firstRun = true, startStep = wizardStart) {
                        // закрыть мастер можно только с выбранной валютой; отметку завершения ставит сам мастер
                        if (MonetaApp.instance.prefs.baseCurrency.isNotEmpty()) wizard = false
                    }
                    else AppRoot()
                }
                // Заставка ZENI (ТЗ 4): только при холодном запуске, ждёт лишь локальную базу — не синхронизацию,
                // не курсы, не Gemini и не Drive; искусственной задержки нет
                if (!splashDone && savedInstanceState == null) SplashOverlay { splashDone = true }
            }
        }
    }
}

private data class Tab(val route: String, val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

private val TABS = listOf(
    Tab("home", "Главная", Icons.Filled.DonutLarge),
    Tab("ops", "Операции", Icons.Filled.FormatListBulleted),
    Tab("scan", "Чек", Icons.Filled.DocumentScanner),
    Tab("accounts", "Счета", Icons.Filled.AccountBalanceWallet),
    Tab("more", "Ещё", Icons.Filled.Menu)
)

/** Добавление операции; cat/acc — подставить категорию и счёт, from/to — какой период сейчас открыт */
const val ADD_ROUTE = "add/{type}?cat={cat}&acc={acc}&from={from}&to={to}&copy={copy}"

@Composable
fun AppRoot() {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route ?: "home"
    val showBar = TABS.any { it.route == route }

    // Раз в день подтягиваем свежие курсы валют
    LaunchedEffect(Unit) { try { Rates.refreshToday(MonetaApp.dao) } catch (_: Exception) {} }
    val appCtx = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(Unit) { checkUpdate(appCtx, manual = false) }
    UpdateDialog()
    // Переход с виджета или из уведомления
    val pr = ZeniActivity.pendingRoute.value
    LaunchedEffect(pr) {
        if (pr != null) {
            ZeniActivity.pendingRoute.value = null
            if (pr == "home") nav.popBackStack("home", false)
            else nav.navigate(pr) { launchSingleTop = true }
        }
    }

    val attention by remember { MonetaApp.dao.receiptCount(com.kurmashev.moneta.data.ReceiptStatus.ATTENTION.toList()) }.collectAsState(0)

    Box(Modifier.fillMaxSize()) {
    Scaffold(
        containerColor = C.Bg,
        // Отступ под статус-бар каждый экран делает сам — иначе он удваивается
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBar) ZeniBottomBar(route, attention) { r ->
                nav.navigate(r) {
                    popUpTo("home") { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        }
    ) { pad ->
        NavHost(
            nav, startDestination = "home", modifier = Modifier.padding(pad).background(C.Bg),
            // ТЗ 8.1: открытие — затухание + короткий сдвиг (220 мс), назад — 200 мс, вкладки — 180 мс.
            // Старый экран гаснет быстро и раньше, чем проявляется новый, — экраны не просвечивают друг через друга.
            enterTransition = {
                if (isTab(initialState.destination.route) && isTab(targetState.destination.route))
                    fadeIn(tween(Motion.TAB, delayMillis = 50))
                else fadeIn(tween(Motion.SCREEN_IN, delayMillis = 40)) + slideInHorizontally(tween(Motion.SCREEN_IN, easing = Motion.Ease)) { it / 10 }
            },
            exitTransition = { fadeOut(tween(70)) },
            popEnterTransition = { fadeIn(tween(Motion.SCREEN_BACK, delayMillis = 40)) + slideInHorizontally(tween(Motion.SCREEN_BACK, easing = Motion.Ease)) { -it / 12 } },
            popExitTransition = { fadeOut(tween(70)) + slideOutHorizontally(tween(Motion.SCREEN_BACK)) { it / 10 } }
        ) {
            composable("home") {
                HomeScreen(
                    onAdd = { type -> nav.navigate("add/$type") },
                    onCategory = { id, p, off, cur -> nav.navigate("cat/$id/${p.name}/$off/${cur ?: "ALL"}") },
                    onCategoryDirect = { id, p, off, cur -> nav.navigate("cat/$id/${p.name}/$off/${cur ?: "ALL"}?direct=true") },
                    onInbox = { nav.navigate("push") },
                    onTrip = { nav.navigate("trip") },
                    onCandles = { nav.navigate("candles") },
                    onRecurring = { nav.navigate("recurring") },
                    onSync = { nav.navigate("google") }
                )
            }
            composable("recurring") { RecurringScreen { nav.popBackStack() }
            }
            composable("candles") { CandlesScreen { nav.popBackStack() }
            }
            composable("trip") {
                TripScreen(onBack = { nav.popBackStack() }, onEdit = { id -> nav.navigate("edit/$id") }, onRepeat = { id -> nav.navigate("add/EXPENSE?copy=$id") })
            }
            composable(
                "cat/{id}/{p}/{off}/{cur}?direct={direct}",
                arguments = listOf(
                    navArgument("id") { type = NavType.StringType }, navArgument("p") { type = NavType.StringType },
                    navArgument("off") { type = NavType.IntType }, navArgument("cur") { type = NavType.StringType },
                    navArgument("direct") { type = NavType.BoolType; defaultValue = false }
                )
            ) {
                val a = it.arguments!!
                CategoryScreen(
                    categoryId = a.getString("id")!!,
                    initialType = PeriodType.valueOf(a.getString("p")!!),
                    initialOffset = a.getInt("off"),
                    initialCur = a.getString("cur")!!.takeIf { c -> c != "ALL" },
                    onBack = { nav.popBackStack() },
                    onEdit = { id -> nav.navigate("edit/$id") },
                    onAdd = { type, cat, from, to -> nav.navigate("add/$type?cat=$cat&from=$from&to=$to") },
                    direct = a.getBoolean("direct"),
                    onRepeat = { id -> nav.navigate("add/EXPENSE?copy=$id") }
                )
            }
            composable("import") { ImportScreen(onBack = { nav.popBackStack() }) }
            composable("google") { GoogleScreen(onBack = { nav.popBackStack() }) }
            composable("push") { PushScreen(onBack = { nav.popBackStack() }, onJournal = { nav.navigate("push-log") }) }
            composable("push-log") { PushLogScreen(onBack = { nav.popBackStack() }, onOpen = { id -> nav.navigate("push-log/$id") }) }
            composable("push-log/{id}", arguments = listOf(navArgument("id") { type = NavType.StringType })) {
                PushLogCardScreen(it.arguments?.getString("id") ?: "", onBack = { nav.popBackStack() },
                    onOp = { id -> nav.navigate("edit/$id") }, onTransfer = { id -> nav.navigate("transfer/$id") })
            }
            composable("ops") {
                OperationsScreen(onEdit = { id -> nav.navigate("edit/$id") }, onTransfer = { id -> nav.navigate("transfer/$id") },
                    onRepeat = { id -> nav.navigate("add/EXPENSE?copy=$id") })
            }
            composable("scan") { ScanScreen(onOpen = { id -> nav.navigate("receipt/$id") }, onDups = { nav.navigate("receipt-dups") }) }
            composable("receipt-dups") { ReceiptDupScreen(onBack = { nav.popBackStack() }, onOpen = { id -> nav.navigate("receipt/$id") }) }
            composable("receipt/{id}", arguments = listOf(navArgument("id") { type = NavType.StringType })) {
                ReceiptScreen(it.arguments?.getString("id") ?: "", onEdit = { id -> nav.navigate("edit/$id") },
                    onOpenReceipt = { id -> nav.navigate("receipt/$id") }) { nav.popBackStack() }
            }
            composable("accounts") { AccountsScreen(onTransfer = { nav.navigate("transfer/new") }, onOpen = { id -> nav.navigate("account/$id") }) }
            composable("account/{id}", arguments = listOf(navArgument("id") { type = NavType.StringType })) {
                AccountScreen(it.arguments?.getString("id") ?: "", onBack = { nav.popBackStack() },
                    onEdit = { id -> nav.navigate("edit/$id") }, onTransfer = { id -> nav.navigate("transfer/$id") },
                    onAdd = { acc -> nav.navigate("add/EXPENSE?acc=$acc") },
                    onRepeat = { id -> nav.navigate("add/EXPENSE?copy=$id") },
                    onNewTransfer = { nav.navigate("transfer/new:${it.arguments?.getString("id") ?: ""}") })
            }
            composable("more") {
                MoreScreen(onImport = { nav.navigate("import") }, onGoogle = { nav.navigate("google") }, onPush = { nav.navigate("push") },
                    onCategories = { nav.navigate("categories/EXPENSE") }, onTrip = { nav.navigate("trip") },
                    onAppearance = { nav.navigate("appearance") }, onBudgets = { nav.navigate("budgets") }, onCandles = { nav.navigate("candles") },
                    onRecurring = { nav.navigate("recurring") },
                    onAnalytics = { nav.navigate("analytics") }, onStatus = { nav.navigate("status") },
                    onDaily = { nav.navigate("daily/0") }, onCalendar = { nav.navigate("calendar") },
                    onProgress = { nav.navigate("progress") }, onWrapped = { nav.navigate("wrapped") },
                    onCollection = { nav.navigate("collection") }, onInsights = { nav.navigate("insights") },
                    onSetup = { nav.navigate("setup/${Setup.resumeStep(MonetaApp.instance.prefs.baseCurrency)}") })
            }
            composable("daily/{day}", arguments = listOf(navArgument("day") { type = NavType.LongType })) {
                val d = it.arguments?.getLong("day") ?: 0L
                DailyScreen(if (d == 0L) System.currentTimeMillis() else d, onBack = { nav.popBackStack() },
                    onCalendar = { nav.navigate("calendar") }, onOpen = { id -> nav.navigate("edit/$id") },
                    onReceipt = { id -> nav.navigate("receipt/$id") })
            }
            composable("wrapped") { WrappedScreen(onBack = { nav.popBackStack() }) }
            composable("collection") {
                CollectionScreen(onBack = { nav.popBackStack() }, onReceipt = { id -> nav.navigate("receipt/$id") }, onOp = { id -> nav.navigate("edit/$id") })
            }
            composable("collection-buy") {
                CollectionScreen(onBack = { nav.popBackStack() }, onReceipt = { id -> nav.navigate("receipt/$id") }, onOp = { id -> nav.navigate("edit/$id") }, startBuy = true)
            }
            composable("insights") { InsightsScreen(onBack = { nav.popBackStack() }, onOp = { id -> nav.navigate("edit/$id") }) }
            composable("progress") { ProgressScreen(onBack = { nav.popBackStack() }, onAppearance = { nav.navigate("appearance") }) }
            composable("calendar") { FinCalendarScreen(onBack = { nav.popBackStack() }, onDay = { d -> nav.navigate("daily/$d") }) }
            composable("analytics") { AnalyticsScreen { nav.popBackStack() } }
            composable("status") {
                StatusScreen(onBack = { nav.popBackStack() }, onWizard = { step -> nav.navigate("setup/$step") }, onFix = { t ->
                    when (t) {
                        com.kurmashev.moneta.data.StatusEngine.Target.PROFILE -> nav.navigate("setup/${Setup.PROFILE}")
                        com.kurmashev.moneta.data.StatusEngine.Target.CURRENCY -> nav.navigate("more")
                        com.kurmashev.moneta.data.StatusEngine.Target.GOOGLE -> nav.navigate("google")
                        com.kurmashev.moneta.data.StatusEngine.Target.GEMINI -> nav.navigate("setup/${Setup.GEMINI}")
                        com.kurmashev.moneta.data.StatusEngine.Target.BANKS, com.kurmashev.moneta.data.StatusEngine.Target.PUSH -> nav.navigate("push")
                        com.kurmashev.moneta.data.StatusEngine.Target.APPEARANCE -> nav.navigate("appearance")
                        com.kurmashev.moneta.data.StatusEngine.Target.SECURITY -> nav.navigate("setup/${Setup.SECURITY}")
                        com.kurmashev.moneta.data.StatusEngine.Target.WIZARD_CONTINUE ->
                            nav.navigate("setup/${Setup.resumeStep(MonetaApp.instance.prefs.baseCurrency)}")
                        else -> Unit
                    }
                })
            }
            // «Ещё → Продолжить настройку ZENI» (только пока мастер не завершён) и «ZENI Status → Пройти мастер заново»:
            // тот же мастер; данные и отметка завершения не сбрасываются, закрыть можно в любой момент
            composable("setup/{step}", arguments = listOf(navArgument("step") { type = NavType.IntType })) {
                SetupWizard(firstRun = false, startStep = it.arguments?.getInt("step") ?: Setup.PROFILE) { nav.popBackStack() }
            }
            composable("budgets") { BudgetsScreen { nav.popBackStack() }
            }
            composable("app-icon") { AppIconScreen { nav.popBackStack() } }
            composable("appearance") { AppearanceScreen(onAppIcon = { nav.navigate("app-icon") }) { nav.popBackStack() }
            }
            composable("categories/{type}", arguments = listOf(navArgument("type") { type = NavType.StringType })) {
                CategoriesScreen(it.arguments?.getString("type") ?: "EXPENSE") { nav.popBackStack() }
            }
            composable(ADD_ROUTE, arguments = listOf(
                navArgument("type") { type = NavType.StringType },
                navArgument("cat") { type = NavType.StringType; defaultValue = "" },
                navArgument("acc") { type = NavType.StringType; defaultValue = "" },
                navArgument("from") { type = NavType.LongType; defaultValue = 0L },
                navArgument("to") { type = NavType.LongType; defaultValue = 0L },
                navArgument("copy") { type = NavType.StringType; defaultValue = "" }
            )) {
                val a = it.arguments
                val t = a?.getString("type") ?: "EXPENSE"
                if (t == "TRANSFER") TransferScreen(null, onType = { ty -> nav.navigate("add/$ty") { popUpTo(ADD_ROUTE) { inclusive = true } } }) { nav.popBackStack() }
                else AddScreen(initialType = t, editId = null, copyId = a?.getString("copy")?.ifEmpty { null },
                    presetCategory = a?.getString("cat")?.ifEmpty { null }, presetAccount = a?.getString("acc")?.ifEmpty { null },
                    viewFrom = a?.getLong("from") ?: 0L, viewTo = a?.getLong("to") ?: 0L,
                    onCategories = { nav.navigate("categories/$t") },
                    onCollectionBuy = { nav.navigate("collection-buy") { popUpTo(ADD_ROUTE) { inclusive = true } } },
                    onTransfer = { nav.navigate("transfer/new") { popUpTo(ADD_ROUTE) { inclusive = true } } },
                    onDone = { nav.popBackStack() })
            }
            composable("transfer/{id}", arguments = listOf(navArgument("id") { type = NavType.StringType })) {
                // "new" — новый перевод; "new:<счёт>" — новый перевод с этого счёта (из экрана счёта)
                val raw = it.arguments?.getString("id")
                val id = raw?.takeIf { x -> !x.startsWith("new") }
                TransferScreen(id, onType = { ty -> nav.navigate("add/$ty") { popUpTo("transfer/{id}") { inclusive = true } } },
                    presetFrom = raw?.takeIf { x -> x.startsWith("new:") }?.removePrefix("new:"),
                    onPushLog = { l -> nav.navigate("push-log/$l") }) { nav.popBackStack() }
            }
            composable("edit/{id}", arguments = listOf(navArgument("id") { type = NavType.StringType })) {
                AddScreen(initialType = "EXPENSE", editId = it.arguments?.getString("id"),
                    onCategories = { nav.navigate("categories/EXPENSE") }, onReceipt = { r -> nav.navigate("receipt/$r") },
                    onPushLog = { l -> nav.navigate("push-log/$l") },
                    // после «Добавить» — сразу к списку, а не к исходной операции
                    onRepeat = { id -> nav.navigate("add/EXPENSE?copy=$id") { popUpTo("edit/{id}") { inclusive = true } } },
                    onDone = { nav.popBackStack() })
            }
        }
    }
    SaveBanner(Modifier.align(Alignment.Center))
    // Game 2.0: достижения, уровни и ранги всплывают поверх любого экрана
    GameWatcher()
    GameOverlay { nav.navigate("progress") { launchSingleTop = true } }
    }
}

/** Экран блокировки: знак ZENI и кнопка «Разблокировать» (окно отпечатка открывается само) */
@Composable
private fun LockScreen(onUnlock: () -> Unit) {
    LaunchedEffect(Unit) { onUnlock() }
    Column(Modifier.fillMaxSize().background(C.Bg), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center) {
        ZeniLogo(96.dp)   // выбранная иконка приложения (AppIcons)
        Spacer(Modifier.height(20.dp))
        Text("ZENI", color = C.Text, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text("Данные защищены", color = C.Dim, fontSize = 14.sp)
        Spacer(Modifier.height(28.dp))
        Button(onUnlock, colors = ButtonDefaults.buttonColors(containerColor = C.Gold, contentColor = C.OnAccent),
            shape = RoundedCornerShape(24.dp), modifier = Modifier.height(52.dp)) {
            Icon(Icons.Filled.Fingerprint, null); Spacer(Modifier.width(8.dp)); Text("Разблокировать", fontSize = 16.sp)
        }
    }
}

private fun isTab(r: String?) = TABS.any { it.route == r }

/**
 * Нижняя навигация ZENI (ТЗ 5): пять разделов в прежнем порядке.
 * Неактивные — серые, без подложки; активный — белый значок на компактной графитовой «таблетке», которая плавно появляется.
 * «Чек» в центре всегда жёлтый с чёрным значком; при активном — точка под ним; число — чеки, которые ждут проверки.
 */
@Composable
private fun ZeniBottomBar(route: String, attention: Int, onTab: (String) -> Unit) {
    val view = androidx.compose.ui.platform.LocalView.current
    Column(Modifier.fillMaxWidth().background(C.Bg)) {
        HorizontalDivider(color = ZC.Divider, thickness = 1.dp)
        Row(Modifier.fillMaxWidth().navigationBarsPadding().height(if (Appearance.navLabels) 66.dp else 56.dp).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically) {
            TABS.forEach { t ->
                val sel = route == t.route
                val center = t.route == "scan"
                Column(
                    Modifier.weight(1f).fillMaxHeight()
                        .clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) {
                            Haptic.tick(view); if (!sel) onTab(t.route)
                        },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
                ) {
                    val tint by animateColorAsState(if (sel) C.Text else C.Dim, tween(Motion.TAB), label = "navT")
                    if (center) {
                        Box {
                            Box(Modifier.size(width = 52.dp, height = 36.dp).clip(RoundedCornerShape(12.dp)).background(C.Gold),
                                contentAlignment = Alignment.Center) { Icon(t.icon, t.label, tint = C.OnAccent, modifier = Modifier.size(22.dp)) }
                            if (attention > 0) Badge(containerColor = C.Expense, contentColor = Color.White,
                                modifier = Modifier.align(Alignment.TopEnd).offset(x = 6.dp, y = (-5).dp)) { Text("$attention") }
                        }
                    } else {
                        // «таблетка» растёт только при рисовании: место под значок постоянное, панель не переразмечается
                        val pill = animateColorAsState(if (sel) ZC.Elevated else Color.Transparent, tween(Motion.TAB), label = "navP")
                        val w = animateDpAsState(if (sel) 56.dp else 36.dp, tween(Motion.TAB), label = "navW")
                        Box(Modifier.width(56.dp).height(32.dp).drawBehind {
                            val pw = w.value.toPx()
                            drawRoundRect(pill.value, androidx.compose.ui.geometry.Offset((size.width - pw) / 2, 0f),
                                androidx.compose.ui.geometry.Size(pw, size.height), androidx.compose.ui.geometry.CornerRadius(16.dp.toPx()))
                        }, contentAlignment = Alignment.Center) {
                            Icon(t.icon, t.label, tint = tint, modifier = Modifier.size(Z.icon))
                        }
                    }
                    if (Appearance.navLabels) {
                        Spacer(Modifier.height(3.dp))
                        Text(t.label, color = tint, fontSize = 11.sp, fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
                    } else if (center) {
                        Spacer(Modifier.height(4.dp))
                        Box(Modifier.size(4.dp).clip(RoundedCornerShape(2.dp)).background(if (sel) C.Gold else Color.Transparent))
                    }
                }
            }
        }
    }
}

/** Заставка: выбранная иконка ZENI, надпись, тонкая дуга-индикатор; исчезает, как только прочитана база */
@Composable
private fun SplashOverlay(onDone: () -> Unit) {
    var ready by remember { mutableStateOf(false) }
    var gone by remember { mutableStateOf(false) }
    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) { enter.animateTo(1f, tween(200, easing = Motion.Ease)) }
    LaunchedEffect(Unit) {
        try { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { MonetaApp.dao.allAccountsOnce() } } catch (_: Exception) {}
        ready = true
    }
    val fade by animateFloatAsState(if (ready && enter.value >= 1f) 0f else 1f, tween(180), label = "splash",
        finishedListener = { if (it == 0f) { gone = true; onDone() } })
    if (gone) return
    val spin = rememberInfiniteTransition(label = "arc")
    val angle by spin.animateFloat(0f, 360f, infiniteRepeatable(tween(1400, easing = LinearEasing)), label = "arcA")
    val gold = C.Gold
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = fade }.background(Color.Black)
        .clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) {},
        contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.graphicsLayer { val k = 0.94f + 0.06f * enter.value; scaleX = k; scaleY = k; this.alpha = enter.value }) {
            Box(Modifier.size(132.dp), contentAlignment = Alignment.Center) {
                // тонкая жёлтая дуга вокруг знака — неопределённый индикатор загрузки
                androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                    drawArc(gold.copy(alpha = 0.55f), angle, 70f, false, style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx(),
                        cap = androidx.compose.ui.graphics.StrokeCap.Round))
                }
                // выбранная иконка: классическая — жёлтый круг, как раньше; остальные — скруглённый квадрат
                val iconId by AppIcons.current.collectAsState()
                AppIconImage(iconId, 104.dp, RoundedCornerShape(29.dp))
            }
            Spacer(Modifier.height(20.dp))
            Text("ZENI", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 4.sp)
            // Onboarding 2.0: приветствие по местному времени; без имени — нейтральное
            val hello = remember { Setup.greeting(Setup.currentHour(), MonetaApp.instance.prefs.userName) }
            Spacer(Modifier.height(14.dp))
            Text(hello, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(4.dp))
            Text("Ваши финансы под контролем", color = Color.White.copy(alpha = 0.6f), fontSize = 14.sp)
            Spacer(Modifier.height(18.dp))
            Text("Проверка состояния приложения", color = Color.White.copy(alpha = 0.4f), fontSize = 12.sp)
        }
    }
}
