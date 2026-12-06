package com.kurmashev.moneta.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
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
import com.kurmashev.moneta.google.SyncWorker
import com.kurmashev.moneta.google.GoogleSync
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : androidx.fragment.app.FragmentActivity() {
    companion object {
        /** Приложение заблокировано — нужен отпечаток / PIN телефона */
        val locked = mutableStateOf(false)
        private var lastStop = 0L
        /** Куда перейти по нажатию на виджет или уведомление (add/EXPENSE, scan, budgets…) */
        val pendingRoute = mutableStateOf<String?>(null)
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
                        if (GoogleSync.sheetChanged(this@MainActivity)) GoogleSync.run(this@MainActivity)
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
                var base by remember { mutableStateOf(MonetaApp.instance.prefs.baseCurrency) }
                Surface(Modifier.fillMaxSize(), color = C.Bg) {
                    if (locked.value) LockScreen { authenticate() }
                    else if (base.isEmpty()) OnboardingScreen { base = it } else AppRoot()
                }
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
const val ADD_ROUTE = "add/{type}?cat={cat}&acc={acc}&from={from}&to={to}"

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
    val pr = MainActivity.pendingRoute.value
    LaunchedEffect(pr) {
        if (pr != null) {
            MainActivity.pendingRoute.value = null
            if (pr == "home") nav.popBackStack("home", false)
            else nav.navigate(pr) { launchSingleTop = true }
        }
    }

    val receiptsAll by remember { MonetaApp.dao.receipts() }.collectAsState(emptyList())
    val attention = receiptsAll.count { it.status in com.kurmashev.moneta.data.ReceiptStatus.ATTENTION }

    Scaffold(
        containerColor = C.Bg,
        // Отступ под статус-бар каждый экран делает сам — иначе он удваивается
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBar) Column {
              HorizontalDivider(color = C.CardHi, thickness = 1.dp)
              NavigationBar(containerColor = C.Bg, tonalElevation = 0.dp) {
                TABS.forEach { t ->
                    val center = t.route == "scan"
                    NavigationBarItem(
                        selected = route == t.route,
                        onClick = {
                            nav.navigate(t.route) {
                                popUpTo("home") { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            if (center) BadgedBox(badge = {
                                // чеки, которые ждут проверки или упали с ошибкой
                                if (attention > 0) Badge(containerColor = C.Expense) { Text("$attention") }
                            }) {
                                Box(
                                    Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(C.Gold),
                                    contentAlignment = Alignment.Center
                                ) { Icon(t.icon, t.label, tint = C.OnAccent) }
                            }
                            else Icon(t.icon, t.label)
                        },
                        label = if (Appearance.navLabels) ({ Text(t.label, fontSize = 11.sp) }) else null,
                        alwaysShowLabel = Appearance.navLabels,
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = C.Text, selectedTextColor = C.Text,
                            unselectedIconColor = C.Dim, unselectedTextColor = C.Dim,
                            indicatorColor = if (center) Color.Transparent else C.CardHi
                        )
                    )
                }
              }
            }
        }
    ) { pad ->
        NavHost(
            nav, startDestination = "home", modifier = Modifier.padding(pad).background(C.Bg),
            // Без затухания — чтобы предыдущий экран не просвечивал
            enterTransition = { EnterTransition.None }, exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None }, popExitTransition = { ExitTransition.None }
        ) {
            composable("home") {
                HomeScreen(
                    onAdd = { type -> nav.navigate("add/$type") },
                    onCategory = { id, p, off, cur -> nav.navigate("cat/$id/${p.name}/$off/${cur ?: "ALL"}") },
                    onInbox = { nav.navigate("push") },
                    onTrip = { nav.navigate("trip") },
                    onCandles = { nav.navigate("candles") },
                    onRecurring = { nav.navigate("recurring") }
                )
            }
            composable("recurring") { RecurringScreen { nav.popBackStack() }
            }
            composable("candles") { CandlesScreen { nav.popBackStack() }
            }
            composable("trip") {
                TripScreen(onBack = { nav.popBackStack() }, onEdit = { id -> nav.navigate("edit/$id") })
            }
            composable(
                "cat/{id}/{p}/{off}/{cur}",
                arguments = listOf(
                    navArgument("id") { type = NavType.StringType }, navArgument("p") { type = NavType.StringType },
                    navArgument("off") { type = NavType.IntType }, navArgument("cur") { type = NavType.StringType }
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
                    onAdd = { type, cat, from, to -> nav.navigate("add/$type?cat=$cat&from=$from&to=$to") }
                )
            }
            composable("import") { ImportScreen(onBack = { nav.popBackStack() }) }
            composable("google") { GoogleScreen(onBack = { nav.popBackStack() }) }
            composable("push") { PushScreen(onBack = { nav.popBackStack() }) }
            composable("ops") {
                OperationsScreen(onEdit = { id -> nav.navigate("edit/$id") }, onTransfer = { id -> nav.navigate("transfer/$id") })
            }
            composable("scan") { ScanScreen(onOpen = { id -> nav.navigate("receipt/$id") }) }
            composable("receipt/{id}", arguments = listOf(navArgument("id") { type = NavType.StringType })) {
                ReceiptScreen(it.arguments?.getString("id") ?: "") { nav.popBackStack() }
            }
            composable("accounts") { AccountsScreen(onTransfer = { nav.navigate("transfer/new") }, onOpen = { id -> nav.navigate("account/$id") }) }
            composable("account/{id}", arguments = listOf(navArgument("id") { type = NavType.StringType })) {
                AccountScreen(it.arguments?.getString("id") ?: "", onBack = { nav.popBackStack() },
                    onEdit = { id -> nav.navigate("edit/$id") }, onTransfer = { id -> nav.navigate("transfer/$id") },
                    onAdd = { acc -> nav.navigate("add/EXPENSE?acc=$acc") })
            }
            composable("more") {
                MoreScreen(onImport = { nav.navigate("import") }, onGoogle = { nav.navigate("google") }, onPush = { nav.navigate("push") },
                    onCategories = { nav.navigate("categories/EXPENSE") }, onTrip = { nav.navigate("trip") },
                    onAppearance = { nav.navigate("appearance") }, onBudgets = { nav.navigate("budgets") }, onCandles = { nav.navigate("candles") },
                    onRecurring = { nav.navigate("recurring") },
                    onAnalytics = { nav.navigate("analytics") }, onStatus = { nav.navigate("status") })
            }
            composable("analytics") { AnalyticsScreen { nav.popBackStack() } }
            composable("status") { StatusScreen { nav.popBackStack() }
            }
            composable("budgets") { BudgetsScreen { nav.popBackStack() }
            }
            composable("appearance") { AppearanceScreen { nav.popBackStack() }
            }
            composable("categories/{type}", arguments = listOf(navArgument("type") { type = NavType.StringType })) {
                CategoriesScreen(it.arguments?.getString("type") ?: "EXPENSE") { nav.popBackStack() }
            }
            composable(ADD_ROUTE, arguments = listOf(
                navArgument("type") { type = NavType.StringType },
                navArgument("cat") { type = NavType.StringType; defaultValue = "" },
                navArgument("acc") { type = NavType.StringType; defaultValue = "" },
                navArgument("from") { type = NavType.LongType; defaultValue = 0L },
                navArgument("to") { type = NavType.LongType; defaultValue = 0L }
            )) {
                val a = it.arguments
                val t = a?.getString("type") ?: "EXPENSE"
                if (t == "TRANSFER") TransferScreen(null, onType = { ty -> nav.navigate("add/$ty") { popUpTo(ADD_ROUTE) { inclusive = true } } }) { nav.popBackStack() }
                else AddScreen(initialType = t, editId = null,
                    presetCategory = a?.getString("cat")?.ifEmpty { null }, presetAccount = a?.getString("acc")?.ifEmpty { null },
                    viewFrom = a?.getLong("from") ?: 0L, viewTo = a?.getLong("to") ?: 0L,
                    onCategories = { nav.navigate("categories/$t") },
                    onTransfer = { nav.navigate("transfer/new") { popUpTo(ADD_ROUTE) { inclusive = true } } },
                    onDone = { nav.popBackStack() })
            }
            composable("transfer/{id}", arguments = listOf(navArgument("id") { type = NavType.StringType })) {
                val id = it.arguments?.getString("id")?.takeIf { x -> x != "new" }
                TransferScreen(id, onType = { ty -> nav.navigate("add/$ty") { popUpTo("transfer/{id}") { inclusive = true } } }) { nav.popBackStack() }
            }
            composable("edit/{id}", arguments = listOf(navArgument("id") { type = NavType.StringType })) {
                AddScreen(initialType = "EXPENSE", editId = it.arguments?.getString("id"),
                    onCategories = { nav.navigate("categories/EXPENSE") }, onDone = { nav.popBackStack() })
            }
        }
    }
}

// ---------------- Первый запуск: выбор основной валюты ----------------

@Composable
fun OnboardingScreen(onDone: (String) -> Unit) {
    var selected by remember { mutableStateOf("KZT") }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize().systemBarsPadding().padding(20.dp)) {
        Spacer(Modifier.height(24.dp))
        Box(
            Modifier.size(64.dp).clip(RoundedCornerShape(20.dp)).background(C.Gold),
            contentAlignment = Alignment.Center
        ) { Text("M", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = C.Header) }
        Spacer(Modifier.height(20.dp))
        Text("Добро пожаловать в ZENI", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = C.Text)
        Spacer(Modifier.height(8.dp))
        Text(
            "Выберите основную валюту. В ней будут считаться итоги и диаграммы. " +
                "Счета могут быть в любых валютах — суммы пересчитаются по курсу.",
            color = C.Dim, fontSize = 15.sp
        )
        Spacer(Modifier.height(16.dp))
        LazyColumn(Modifier.weight(1f)) {
            items(CURRENCIES) { cur ->
                val sel = cur.code == selected
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(14.dp))
                        .background(if (sel) C.CardHi else C.Card)
                        .clickable { selected = cur.code }.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(cur.symbol, fontSize = 22.sp, color = C.Gold, modifier = Modifier.width(52.dp))
                    Column(Modifier.weight(1f)) {
                        Text(cur.name, color = C.Text, fontSize = 16.sp)
                        Text(cur.code, color = C.Dim, fontSize = 13.sp)
                    }
                    if (sel) Icon(Icons.Filled.CheckCircle, null, tint = C.Mint)
                }
            }
        }
        Button(
            onClick = {
                scope.launch {
                    MonetaApp.instance.prefs.baseCurrency = selected
                    Seed.run(MonetaApp.dao, selected)
                    onDone(selected)
                }
            },
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(16.dp)
        ) { Text("Начать", fontSize = 17.sp, fontWeight = FontWeight.SemiBold) }
    }
}

/** Экран блокировки: знак ZENI и кнопка «Разблокировать» (окно отпечатка открывается само) */
@Composable
private fun LockScreen(onUnlock: () -> Unit) {
    LaunchedEffect(Unit) { onUnlock() }
    Column(Modifier.fillMaxSize().background(C.Bg), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center) {
        Box(Modifier.size(96.dp).clip(RoundedCornerShape(28.dp)).background(Color(0xFFFFC21A)), contentAlignment = Alignment.Center) {
            Icon(androidx.compose.ui.res.painterResource(com.kurmashev.moneta.R.drawable.ic_zeni_fg), null, tint = Color.Unspecified,
                modifier = Modifier.size(140.dp))
        }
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
