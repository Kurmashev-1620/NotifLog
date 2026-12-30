package com.kurmashev.moneta.data

import android.content.Context
import java.util.Calendar

/**
 * Геймификация ZENI («Мой прогресс»). Опыт — за качество учёта, а не за траты.
 * Большая часть опыта выводится из самих данных: удалить и записать снова, пересохранить или удалить — опыта не прибавит.
 * Отдельно (в настройках «game») хранится только то, чего нет в данных: проведённые обзоры, сверки остатков,
 * засчитанные задания недели. Никаких оценок «дисциплины».
 */
object Progress {
    const val XP_OP = 5          // записать реальную операцию
    const val XP_RECEIPT = 15    // распознать и сохранить чек
    const val XP_RULE = 15       // правило классификации продавца
    const val XP_RECONCILE = 20  // сверить остаток счёта (раз в день на счёт)
    const val XP_WEEK = 30       // финансовый обзор недели (раз в неделю)
    const val XP_MONTH = 50      // финансовый обзор месяца (раз в месяц)

    /**
     * Game 2.0 (ТЗ 28.12.2026, docs/ZENI-GAME-2.md, кривая А): 1000 уровней. Переход с уровня n на n+1 стоит
     * round(10 + 0.053·n^1.3) XP: первые уровни — каждый день, тысячный — годы учёта (~193 тыс. XP всего).
     */
    const val MAX_LEVEL = 1000
    fun levelCost(n: Int): Int = Math.round(10 + 0.053 * Math.pow(n.toDouble(), 1.3)).toInt()
    /** FROM[n] — сколько опыта нужно, чтобы быть на уровне n (FROM[1] = 0) */
    private val FROM: IntArray = IntArray(MAX_LEVEL + 1).also { a -> for (n in 2..MAX_LEVEL) a[n] = a[n - 1] + levelCost(n - 1) }
    fun xpFor(level: Int): Int = FROM[level.coerceIn(1, MAX_LEVEL)]

    /** Ранги — каждые 50 уровней; название уровня = ранг */
    val RANKS = listOf(1 to "Стажёр", 50 to "Копилка", 100 to "Кассир", 150 to "Бухгалтер", 200 to "Аудитор", 250 to "Брокер",
        300 to "Трейдер", 350 to "Аналитик Уолл-стрит", 400 to "Портфельный управляющий", 450 to "Инвестор квадранта I",
        500 to "Бык Уолл-стрит", 550 to "Голубая фишка", 600 to "Хедж-фонд", 650 to "Магнат", 700 to "Кит",
        750 to "Золотой запас", 800 to "Центробанк", 850 to "Скрудж", 900 to "Оракул из Омахи",
        950 to "Хозяин денежного потока", 1000 to "Легенда ZENI")
    fun rankIndex(level: Int): Int = RANKS.indexOfLast { level >= it.first }.coerceAtLeast(0)
    fun rankName(level: Int): String = RANKS[rankIndex(level)].second
    /** Следующий ранг: (уровень, название) или null на 1000-м */
    fun nextRank(level: Int): Pair<Int, String>? = RANKS.getOrNull(rankIndex(level) + 1)

    data class Level(val number: Int, val name: String, val from: Int, val to: Int?)

    fun level(xp: Int): Level {
        var lo = 1; var hi = MAX_LEVEL
        while (lo < hi) { val mid = (lo + hi + 1) / 2; if (FROM[mid] <= xp) lo = mid else hi = mid - 1 }
        return Level(lo, rankName(lo), FROM[lo], if (lo < MAX_LEVEL) FROM[lo + 1] else null)
    }

    /** То, что хранится вне данных; ключи периодов — «2026-W50», «2026-12», дни — начало дня */
    data class Log(
        val weekReviews: Set<String> = emptySet(),
        val monthReviews: Set<String> = emptySet(),
        val reconciles: Set<String> = emptySet(),     // "<день>|<счёт>|ok" или "|diff"
        val tasks: Map<String, Int> = emptyMap(),     // "<неделя>|<задание>" → начисленный опыт
        val history: Boolean = false,                 // владелец проанализировал историю из импорта и начислил опыт
        val noSpend: Set<Long> = emptySet(),          // GAME-004: «Сегодня расходов не было» — начало дня; операции не создаются
        val seen: Set<String> = emptySet(),           // достижения, анимация получения которых уже показана
        val settings: Settings = Settings()
    )

    /** GAME-006: тонкие настройки (полностью выключается в «Внешнем виде») */
    data class Settings(val showXp: Boolean = true, val tasks: Boolean = true, val anim: Boolean = true)

    /** GAME-003: редкость достижения */
    enum class Rarity(val title: String, val xp: Int) {
        COMMON("Обычное", 25), RARE("Редкое", 75), EPIC("Эпическое", 200), LEGENDARY("Легендарное", 500), MYTHIC("Мифическое", 1000)
    }

    data class Input(
        val ops: List<OperationEntity>,
        val receipts: List<ReceiptEntity>,
        val rules: Int,
        val products: Int,
        val accounts: List<AccountEntity>,
        val trips: List<TripEntity>,
        val categories: List<CategoryEntity>,
        val log: Log,
        val now: Long = System.currentTimeMillis(),
        /** Прошедших месяцев, когда все бюджеты месяца были соблюдены (budgetMonths) */
        val budgetMonths: Int = 0,
        /** Game 2.0: уведомлений во «Входящих» (-1 — неизвестно) и разобранных подозрений на дубликат чека */
        val inbox: Int = -1,
        val dupReviewed: Int = 0,
        /** Game 2.0 этап 3: переводы, остатки счетов в основной валюте, основная валюта, пассивные категории дохода,
         *  бюджеты на грани (95–100%) и «стоп-лосс» (80%+ без превышения) в прошлых месяцах */
        val transfers: List<TransferEntity> = emptyList(),
        val balancesBase: Map<String, Double> = emptyMap(),
        val base: String = "",
        val passive: Set<String> = emptySet(),
        val budgetEdge: Boolean = false,
        val budgetStop: Boolean = false
    )

    /**
     * «Мастер бюджета»: сколько из последних 12 завершённых месяцев прошли в рамках всех бюджетов месяца.
     * Месяц считается, только если бюджет уже был заведён (по дате последнего изменения — с запасом)
     * и в месяце есть хотя бы 5 расходов: пустой месяц не победа.
     */
    fun budgetMonths(
        budgets: List<BudgetEntity>, ops: List<OperationEntity>, cats: List<CategoryEntity>, rates: List<RateEntity>,
        base: String, now: Long = System.currentTimeMillis()
    ): Int {
        val monthly = budgets.filter { !it.deleted && it.tripId == null && it.amount > 0 }
        if (monthly.isEmpty()) return 0
        val live = ops.filter { !it.deleted }
        return (1..12).count { back ->
            val c = Calendar.getInstance().apply { timeInMillis = monthStart(now); add(Calendar.MONTH, -back) }
            val from = c.timeInMillis
            val to = (c.clone() as Calendar).apply { add(Calendar.MONTH, 1) }.timeInMillis
            val active = monthly.filter { it.updatedAt < from }
            active.isNotEmpty() && live.count { it.type == OpType.EXPENSE && it.date >= from && it.date < to } >= 5 &&
                active.all { b -> Budgets.spent(b, live, cats, rates, base, (c.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 14) }) <= b.amount }
        }
    }

    /**
     * Game 2.0: бюджеты прошлых 12 месяцев. first — был ли бюджет использован на 95–100% без превышения («Предел риска»),
     * second — месяц, где все бюджеты соблюдены и хотя бы один дошёл до 80% («Стоп-лосс»)
     */
    fun budgetStats(budgets: List<BudgetEntity>, ops: List<OperationEntity>, cats: List<CategoryEntity>, rates: List<RateEntity>,
                    base: String, now: Long = System.currentTimeMillis()): Pair<Boolean, Boolean> {
        val monthly = budgets.filter { !it.deleted && it.tripId == null && it.amount > 0 }
        if (monthly.isEmpty()) return false to false
        val live = ops.filter { !it.deleted }
        var edge = false; var stop = false
        for (back in 1..12) {
            val c = Calendar.getInstance().apply { timeInMillis = monthStart(now); add(Calendar.MONTH, -back) }
            val active = monthly.filter { it.updatedAt < c.timeInMillis }
            if (active.isEmpty()) continue
            val mid = (c.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 14) }
            val ratios = active.map { b -> Budgets.spent(b, live, cats, rates, base, mid) / b.amount }
            if (ratios.any { it in 0.95..1.0 }) edge = true
            if (ratios.all { it <= 1.0 } && ratios.any { it >= 0.8 }) stop = true
        }
        return edge to stop
    }

    /** Пассивные категории дохода: отмечены владельцем или (если он их не трогал) похожи по названию */
    private val PASSIVE_WORDS = listOf("процент", "кэшбэк", "кешбэк", "кэшбек", "cashback", "дивиден", "купон", "аренд", "вклад", "депозит", "interest")
    fun passiveByName(name: String) = PASSIVE_WORDS.any { name.contains(it, ignoreCase = true) }
    fun passiveCats(ctx: Context, cats: List<CategoryEntity>): Set<String> {
        val on = prefs(ctx).getStringSet("passiveOn", emptySet())!!
        val off = prefs(ctx).getStringSet("passiveOff", emptySet())!!
        return cats.filter { it.type == OpType.INCOME && !it.deleted && (it.id in on || (it.id !in off && passiveByName(it.name))) }.map { it.id }.toSet()
    }
    fun setPassive(ctx: Context, catId: String, on: Boolean) {
        val p = prefs(ctx)
        val a = p.getStringSet("passiveOn", emptySet())!!.toMutableSet(); val b = p.getStringSet("passiveOff", emptySet())!!.toMutableSet()
        if (on) { a += catId; b -= catId } else { a -= catId; b += catId }
        p.edit().putStringSet("passiveOn", a).putStringSet("passiveOff", b).apply()
    }

    data class Achievement(val id: String, val title: String, val hint: String, val done: Boolean, val progress: String? = null,
                           val rarity: Rarity = Rarity.COMMON, val icon: String = "star",
                           /** Game 2.0: секретное — до получения скрыто, вместо описания намёк */
                           val secret: Boolean = false, val clue: String = "",
                           /** лестница ("ladder:<имя>") или раздел ("secret", "travel", "order", "base") */
                           val group: String = "base", val have: Int = 0, val need: Int = 0) {
        val ratio: Float get() = if (need <= 0) 0f else (have.toFloat() / need).coerceIn(0f, 1f)
    }

    /** Лестница: 5 ступеней, редкость растёт от обычной до мифической */
    data class Tier(val id: String, val title: String, val need: Int)
    val TIER_RARITY = listOf(Rarity.COMMON, Rarity.RARE, Rarity.EPIC, Rarity.LEGENDARY, Rarity.MYTHIC)

    data class LadderDef(val key: String, val name: String, val icon: String, val unit: String, val tiers: List<Tier>)

    /** 8 лестниц Game 2.0 (docs/ZENI-GAME-2.md §5.1); id прежних достижений сохранены */
    val LADDERS = listOf(
        LadderDef("streak", "Серия учёта", "fire", "дней подряд", listOf(Tier("streak3", "Разминка", 3), Tier("streak7", "Неделя учёта", 7),
            Tier("streak30", "Точный учёт", 30), Tier("streak100", "Сотня Баффета", 100), Tier("streak365", "Оракул из Омахи", 365))),
        LadderDef("ops", "Операции", "list", "операций", listOf(Tier("ops100", "Первая сотня", 100), Tier("ops1000", "Тысячник", 1000),
            Tier("ops5000", "Биржевой маклер", 5000), Tier("ops10000", "Матрица", 10_000), Tier("ops25000", "Уолл-стрит никогда не спит", 25_000))),
        LadderDef("receipts", "Чеки", "receipt", "чеков", listOf(Tier("rec1", "Первый чек", 1), Tier("rec10", "Чековая книжка", 10),
            Tier("receipts", "Охотник за чеками", 100), Tier("rec500", "Налоговый инспектор", 500), Tier("rec1000", "Король чеков", 1000))),
        LadderDef("products", "Коллекция", "box", "товаров", listOf(Tier("prod10", "Витрина", 10), Tier("products", "Коллекционер", 50),
            Tier("prod200", "Индекс Доу-Джонса", 200), Tier("prod500", "S&P 500", 500), Tier("prod1000", "Весь рынок", 1000))),
        LadderDef("rules", "Правила продавцов", "store", "правил", listOf(Tier("rules3", "Постоянный клиент", 3), Tier("shops", "Знаток магазинов", 20),
            Tier("rules50", "Мерчендайзер", 50), Tier("rules100", "Ритейл-аналитик", 100), Tier("rules200", "Монополия", 200))),
        LadderDef("wreview", "Обзоры недели", "explore", "обзоров", listOf(Tier("wrev1", "Первый взгляд", 1), Tier("explorer", "Финансовый исследователь", 10),
            Tier("wrev26", "Полгода в фокусе", 26), Tier("wrev52", "Годовой отчёт", 52), Tier("wrev104", "Moneyball", 104))),
        LadderDef("mreview", "Обзоры месяца", "insights", "обзоров", listOf(Tier("mrev1", "Итоги месяца", 1), Tier("mrev6", "Полугодие", 6),
            Tier("analyst", "Аналитик", 12), Tier("mrev24", "Два годовых отчёта", 24), Tier("mrev60", "Пятилетка", 60))),
        LadderDef("days", "Дни с записями", "event", "дней", listOf(Tier("days30", "Месяц учёта", 30), Tier("days100", "Сто дней", 100),
            Tier("archive", "Архивариус", 365), Tier("days1000", "Тысяча и одна ночь", 1000), Tier("days3650", "Десятилетие", 3650)))
    )

    fun ladder(d: LadderDef, value: Int): List<Achievement> = d.tiers.mapIndexed { i, t ->
        Achievement(t.id, t.title, "${d.name}: ${t.need} ${d.unit}", value >= t.need, "${minOf(value, t.need)} из ${t.need}",
            TIER_RARITY[i], d.icon, group = "ladder:${d.key}", have = minOf(value, t.need), need = t.need)
    }

    private val KOPECK = 100.0
    private fun hourOf(ms: Long): Int? {
        val c = cal(ms)
        // дата без времени (полночь ровно) — время записи неизвестно
        if (c.get(Calendar.HOUR_OF_DAY) == 0 && c.get(Calendar.MINUTE) == 0 && c.get(Calendar.SECOND) == 0) return null
        return c.get(Calendar.HOUR_OF_DAY)
    }
    private fun has(text: String, vararg words: String) = words.any { text.contains(it, ignoreCase = true) }
    /** Задание: period — «2026-12-12» (день), «2026-W50» (неделя) или «2026-12» (месяц); засчитывается один раз за период */
    data class Task(val id: String, val title: String, val hint: String, val xp: Int, val have: Int, val need: Int,
                    val period: String = "", val scope: String = WEEK) {
        val done get() = have >= need
    }
    const val DAY = "day"; const val WEEK = "week"; const val MONTH = "month"

    /** GAME-004: серия дней учёта. Один пропущенный день серию не обрывает (пауза), опыт и лучший результат не теряются никогда */
    data class Streak(val current: Int, val best: Int, val days: Int, val today: Boolean)
    data class XpLine(val title: String, val count: Int, val each: Int) { val xp get() = count * each }

    data class State(
        val xp: Int, val level: Level, val days: Int, val receipts: Int,
        val achievements: List<Achievement>, val tasks: List<Task>, val lines: List<XpLine>, val week: String,
        val historyDays: Int = 0,                      // дней с записями из импорта
        val historyOps: Int = 0,                       // операций из импорта (опыт по тем же правилам, что и новые)
        val streak: Streak = Streak(0, 0, 0, false),
        val achXp: Int = 0                             // Game 2.0: опыт за полученные достижения (входит в xp)
    ) {
        /** Опыт за сами записи, сверки, обзоры и задания — без достижений */
        val dataXp get() = xp - achXp
    }

    /** Итог анализа истории — показывается до начисления */
    data class HistoryReport(val ops: Int, val days: Int, val from: Long?, val to: Long?, val xp: Int,
                             val before: Level, val after: Level, val xpAfter: Int)

    /** Записи, перенесённые из прежнего приложения: те же правила, что и для новых операций (+5 XP за операцию) */
    fun historyOps(ops: List<OperationEntity>) = ops.filter { !it.deleted && it.source == Source.IMPORT && it.amount != 0.0 && it.receiptId == null }

    fun analyzeHistory(ops: List<OperationEntity>, s: State): HistoryReport {
        val h = historyOps(ops)
        val xp = h.size * XP_OP
        val base = if (s.lines.any { it.title == HISTORY }) s.xp - s.historyOps * XP_OP else s.xp
        return HistoryReport(h.size, h.map { startOfDay(it.date) }.toSet().size, h.minOfOrNull { it.date }, h.maxOfOrNull { it.date },
            xp, level(base), level(base + xp), base + xp)
    }

    const val HISTORY = "История из прежнего приложения"
    const val ACH_LINE = "Достижения"

    fun realOps(ops: List<OperationEntity>) = ops.filter { !it.deleted && it.source != Source.IMPORT && it.amount != 0.0 }
    fun confirmed(r: List<ReceiptEntity>) = r.filter { !it.deleted && it.status == ReceiptStatus.CONFIRMED }

    fun weekKey(ms: Long): String {
        val c = Calendar.getInstance().apply { firstDayOfWeek = Calendar.MONDAY; minimalDaysInFirstWeek = 4; timeInMillis = ms }
        return "%d-W%02d".format(c.getWeekYear(), c.get(Calendar.WEEK_OF_YEAR))
    }
    fun dayKey(ms: Long): String {
        val c = cal(ms)
        return "${c.get(Calendar.YEAR)}-${two(c.get(Calendar.MONTH) + 1)}-${two(c.get(Calendar.DAY_OF_MONTH))}"
    }
    fun monthStart(ms: Long): Long = Calendar.getInstance().apply { timeInMillis = startOfDay(ms); set(Calendar.DAY_OF_MONTH, 1) }.timeInMillis

    /** Дни учёта: есть хоть одна запись или отмечено «расходов не было» */
    fun recordedDays(ops: List<OperationEntity>, noSpend: Set<Long>): Set<Long> =
        ops.filter { !it.deleted }.map { startOfDay(it.date) }.toSet() + noSpend.map { startOfDay(it) }

    /** Сколько календарных дней между началами дней (устойчиво к переходу на летнее время) */
    private fun gap(a: Long, b: Long) = Math.round((b - a) / Daily.DAY.toDouble()).toInt()

    fun streak(days: Set<Long>, now: Long): Streak {
        val today = startOfDay(now)
        val list = days.filter { it <= today }.sorted()
        if (list.isEmpty()) return Streak(0, 0, 0, false)
        var best = 1; var run = 1
        for (i in 1 until list.size) {
            run = if (gap(list[i - 1], list[i]) <= 2) run + 1 else 1
            best = maxOf(best, run)
        }
        // серия жива, если последний день учёта — сегодня, вчера или позавчера (сегодня ещё не закончился + один день паузы)
        val current = if (gap(list.last(), today) <= 2) run else 0
        return Streak(current, best, list.size, today in list)
    }

    /** Отметить день без расходов: только сегодня и 7 прошлых дней и только если расходов в этот день не записано */
    fun canMarkNoSpend(ops: List<OperationEntity>, day: Long, now: Long = System.currentTimeMillis()): Boolean {
        val d = startOfDay(day); val today = startOfDay(now)
        if (d > today || gap(d, today) > 7) return false
        return ops.none { !it.deleted && it.type == OpType.EXPENSE && it.amount > 0 && startOfDay(it.date) == d }
    }

    /** Календарь на поток: создавать новый на каждую из тысяч операций дорого (PERF-001). Пояс — текущий на каждый вызов */
    private val CAL = ThreadLocal.withInitial { Calendar.getInstance() }
    private fun cal(ms: Long): Calendar = CAL.get()!!.apply { timeZone = java.util.TimeZone.getDefault(); timeInMillis = ms }
    private fun two(n: Int) = if (n < 10) "0$n" else n.toString()

    fun monthKey(ms: Long): String {
        val c = cal(ms)
        return "${c.get(Calendar.YEAR)}-${two(c.get(Calendar.MONTH) + 1)}"
    }
    fun weekStart(ms: Long): Long {
        val c = Calendar.getInstance().apply { firstDayOfWeek = Calendar.MONDAY; timeInMillis = startOfDay(ms) }
        while (c.get(Calendar.DAY_OF_WEEK) != Calendar.MONDAY) c.add(Calendar.DAY_OF_MONTH, -1)
        return c.timeInMillis
    }

    /** Операции «без категории»: нет категории или корневая — «Другое» */
    fun uncategorized(ops: List<OperationEntity>, cats: List<CategoryEntity>): List<OperationEntity> {
        val byId = cats.associateBy { it.id }; val roots = rootMap(cats)
        return ops.filter { o ->
            if (o.deleted || o.type != OpType.EXPENSE) return@filter false
            val root = byId[roots[o.categoryId] ?: o.categoryId] ?: return@filter true
            root.name.trim().equals("Другое", true) || root.name.trim().equals("Прочее", true)
        }
    }

    fun compute(i: Input, sortSnapshot: Set<String> = emptySet()): State {
        val real = realOps(i.ops)
        val rec = confirmed(i.receipts)
        val log = i.log
        // записи, перенесённые из прежнего приложения: опыт — за дни ведения учёта, а не за число строк,
        // и только если владелец сам решил учесть историю
        val hist = historyOps(i.ops)
        val historyDays = hist.map { startOfDay(it.date) }.toSet().size
        val reconXp = log.reconciles.map { it.substringBeforeLast("|") }.distinct().size
        val lines = listOf(
            XpLine("Записать реальную операцию", real.count { it.receiptId == null }, XP_OP),
            XpLine("Распознать и сохранить чек", rec.size, XP_RECEIPT),
            XpLine("Правило классификации продавца", i.rules, XP_RULE),
            XpLine("Сверить остаток счёта", reconXp, XP_RECONCILE),
            XpLine("Финансовый обзор недели", log.weekReviews.size, XP_WEEK),
            XpLine("Финансовый обзор месяца", log.monthReviews.size, XP_MONTH),
            XpLine("Задания", log.tasks.values.sum(), 1)
        ) + (if (log.history && hist.isNotEmpty()) listOf(XpLine(HISTORY, hist.size, XP_OP)) else emptyList())
        val xp = lines.sumOf { it.xp }
        val all = i.ops.filter { !it.deleted }

        // ----- задания текущей недели -----
        val wk = weekKey(i.now); val ws = weekStart(i.now)
        val weekOps = all.filter { it.date >= ws && it.date < ws + 7 * Daily.DAY }
        val accWithRec = log.reconciles.mapNotNull { r -> r.split("|").takeIf { it.size == 3 && (it[0].toLongOrNull() ?: 0) >= ws }?.get(1) }.toSet()
        val visibleAcc = i.accounts.count { !it.hidden }
        val stillUnsorted = uncategorized(i.ops, i.categories).map { it.id }.toSet()
        val recorded = recordedDays(i.ops, log.noSpend)
        val today = startOfDay(i.now); val dk = dayKey(i.now)
        val mk = monthKey(i.now); val ms = monthStart(i.now)
        val monthDays = recorded.count { it >= ms && it <= today }
        val accMonth = log.reconciles.mapNotNull { r -> r.split("|").takeIf { it.size == 3 && (it[0].toLongOrNull() ?: 0) >= ms }?.get(1) }.toSet()
        // задания не требуют покупок: учитываются записи любого вида и отметка «расходов не было»
        val tasks = if (!log.settings.tasks) emptyList() else buildList {
            add(Task("day_log", "Учёт дня", "Запишите операцию или отметьте «Сегодня расходов не было»", 5,
                if (today in recorded) 1 else 0, 1, dk, DAY))
            add(Task("full", "Полный учёт", "Записи каждый день недели", 50,
                recorded.count { it >= ws && it < ws + 7 * Daily.DAY }, 7, wk))
            if (visibleAcc > 0) add(Task("balance", "Точный баланс", "Сверьте остатки счетов с банком", 30, accWithRec.size, minOf(3, visibleAcc), wk))
            if (sortSnapshot.isNotEmpty()) add(Task("sort", "Порядок в финансах", "Разберите операции без категории", 25,
                sortSnapshot.count { it !in stillUnsorted }, sortSnapshot.size, wk))
            add(Task("review", "Финансовый аналитик", "Проведите обзор недели", 40, if (wk in log.weekReviews) 1 else 0, 1, wk))
            add(Task("m_days", "Месяц под контролем", "Записи или отметки в 20 днях месяца", 60, monthDays, 20, mk, MONTH))
            if (visibleAcc > 0) add(Task("m_balance", "Сверка месяца", "Сверьте остаток каждого счёта в этом месяце", 40,
                accMonth.size, minOf(5, visibleAcc), mk, MONTH))
            add(Task("m_review", "Обзор месяца", "Проведите финансовый обзор месяца", 30, if (mk in log.monthReviews) 1 else 0, 1, mk, MONTH))
        }.map { it.copy(have = it.have.coerceAtMost(it.need)) }

        // ----- достижения -----
        val byMonth = all.groupBy { monthKey(it.date) }.mapValues { e -> e.value.map { startOfDay(it.date) }.toSet().size }
        val first = all.minOfOrNull { it.date }
        val tripOps = all.any { it.tripId != null }
        val fullRecDay = log.reconciles.filter { it.endsWith("|ok") }.groupBy { it.substringBefore("|") }
            .any { e -> e.value.map { it.split("|")[1] }.toSet().size >= visibleAcc && visibleAcc > 0 }
        val streak = streak(recorded, i.now)
        val catById = i.categories.associateBy { it.id }
        val recById = i.receipts.associateBy { it.id }
        fun text(o: OperationEntity) = o.comment + " " + (catById[o.categoryId]?.name ?: "") + " " + (o.receiptId?.let { recById[it]?.store } ?: "")
        val expenses = all.filter { it.type == OpType.EXPENSE && it.amount > 0 }
        val cal = Calendar.getInstance()
        fun md(ms: Long): Pair<Int, Int> { cal.timeInMillis = ms; return cal.get(Calendar.MONTH) to cal.get(Calendar.DAY_OF_MONTH) }
        val hours = all.mapNotNull { hourOf(it.date) }
        val firstMd = first?.let { md(it) }
        val coffee = expenses.count { has(text(it), "кофе", "coffee", "латте", "капучино", "starbucks") }
        val countries = i.trips.filter { !it.deleted }.map { it.country.trim().lowercase() }.filter { it.isNotEmpty() }.toSet().size
        val currencies = expenses.map { it.currency }.toSet().size
        // «Ноль неразобранных»: завершённый месяц с 10+ расходами, где у всех есть категория
        val curMonth = monthKey(i.now)
        val cleanMonth = expenses.groupBy { monthKey(it.date) }.any { (m, l) ->
            m != curMonth && l.size >= 10 && uncategorized(l, i.categories).isEmpty()
        }
        val ach = listOf(
            Achievement("first", "Первый шаг", "Первая операция", all.isNotEmpty(), icon = "flag"),
            Achievement("trip", "Путешественник", "Учёт первой поездки", i.trips.any { !it.deleted } && tripOps, icon = "flight", group = "travel"),
            Achievement("month", "Под контролем", "Записи в 20 днях одного месяца", (byMonth.values.maxOrNull() ?: 0) >= 20,
                "${minOf(byMonth.values.maxOrNull() ?: 0, 20)} из 20", Rarity.RARE, "calendar", have = minOf(byMonth.values.maxOrNull() ?: 0, 20), need = 20),
            Achievement("exact", "Без ошибок", "Все счета совпали с банком в один день", fullRecDay, rarity = Rarity.RARE, icon = "verified", group = "order"),
            Achievement("budget", "Правило №1: не теряй деньги", "Месяц в рамках всех бюджетов", i.budgetMonths >= 1,
                rarity = Rarity.RARE, icon = "savings"),
            // путешествия и порядок
            Achievement("currencies5", "Полиглот валют", "Траты в 5 валютах", currencies >= 5, "${minOf(currencies, 5)} из 5", Rarity.RARE,
                "currency", group = "travel", have = minOf(currencies, 5), need = 5),
            Achievement("countries5", "Кочевник", "Поездки в 5 стран", countries >= 5, "${minOf(countries, 5)} из 5", Rarity.EPIC,
                "public", group = "travel", have = minOf(countries, 5), need = 5),
            Achievement("inbox0", "Чистый лист", "Во «Входящих» ничего не ждёт — все уведомления разобраны", i.inbox == 0 && all.size >= 10,
                icon = "inbox", group = "order"),
            Achievement("nouncat", "Ноль неразобранных", "Целый месяц без операций без категории", cleanMonth, rarity = Rarity.RARE,
                icon = "rule", group = "order"),
            // секретные и календарные
            Achievement("pizza", "Bitcoin Pizza Day", "Пицца 22 мая — в этот день 2010 года за две пиццы отдали 10 000 биткоинов",
                expenses.any { md(it.date) == (4 to 22) && has(text(it), "пицц", "pizza") }, rarity = Rarity.RARE, icon = "pizza",
                secret = true, clue = "Есть день, когда пицца стоила миллионы", group = "secret"),
            Achievement("fri13", "Пятница, 13-е", "Запись в пятницу 13-го", all.any { cal.timeInMillis = it.date
                cal.get(Calendar.DAY_OF_MONTH) == 13 && cal.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY }, icon = "event",
                secret = true, clue = "Не все боятся этого дня", group = "secret"),
            Achievement("newyear", "Новогодний учёт", "Запись 31 декабря или 1 января", all.any { md(it.date).let { d -> d == (11 to 31) || d == (0 to 1) } },
                icon = "celebration", secret = true, clue = "На стыке годов", group = "secret"),
            Achievement("feb29", "29 февраля", "Запись в високосный день", all.any { md(it.date) == (1 to 29) }, rarity = Rarity.RARE,
                icon = "event", secret = true, clue = "Раз в четыре года", group = "secret"),
            Achievement("hours24", "Деньги никогда не спят", "Записи в каждый из 24 часов суток", hours.toSet().size >= 24, rarity = Rarity.EPIC,
                icon = "schedule", secret = true, clue = "Уолл-стрит не знает выходных", group = "secret"),
            Achievement("night", "Ночная смена", "10 записей между полуночью и 5 утра", hours.count { it < 5 } >= 10, icon = "night",
                secret = true, clue = "Когда все спят", group = "secret"),
            Achievement("early", "Ранняя пташка", "10 записей с 5 до 7 утра", hours.count { it in 5..6 } >= 10, icon = "sun",
                secret = true, clue = "Кто рано встаёт…", group = "secret"),
            Achievement("kopeck", "Копейка рубль бережёт", "Записана трата меньше 100", expenses.any { it.amountBase > 0 && it.amountBase < KOPECK },
                icon = "coin", secret = true, clue = "Мелочь, а приятно", group = "secret"),
            Achievement("latte", "Эффект латте", "30 записанных покупок кофе", coffee >= 30, rarity = Rarity.RARE, icon = "coffee",
                secret = true, clue = "Маленькие ежедневные траты", group = "secret", have = minOf(coffee, 30), need = 30),
            Achievement("zenibday", "С днём рождения, ZENI", "Запись в годовщину первой операции",
                first != null && firstMd != null && all.any { it.date - first >= 360 * Daily.DAY && md(it.date) == firstMd }, rarity = Rarity.RARE,
                icon = "cake", secret = true, clue = "Годовщина", group = "secret"),
            Achievement("sherlock", "Шерлок", "Разобрано подозрение на дубликат чека", i.dupReviewed > 0, icon = "search",
                secret = true, clue = "Элементарно", group = "secret")
        ) + references(i, all, expenses, catById, curMonth) + LADDERS.flatMap { d ->
            ladder(d, when (d.key) {
                "streak" -> streak.best
                "ops" -> all.count { it.amount != 0.0 }
                "receipts" -> rec.size
                "products" -> i.products
                "rules" -> i.rules
                "wreview" -> log.weekReviews.size
                "mreview" -> log.monthReviews.size
                else -> recorded.count { it <= startOfDay(i.now) }
            })
        }
        // Game 2.0: полученное достижение не пропадает, даже если данные потом изменились (seen — уже полученные);
        // каждое даёт опыт по редкости
        val achAll = ach.map { if (!it.done && it.id in log.seen) it.copy(done = true) else it }
        val achXp = achAll.filter { it.done }.sumOf { it.rarity.xp }
        val allLines = lines + XpLine(ACH_LINE, achXp, 1)
        val total = xp + achXp
        return State(total, level(total), streak.days, rec.size, achAll, tasks, allLines, wk, historyDays, hist.size, streak, achXp)
    }

    // ----- хранение (настройки «game») -----
    private fun prefs(ctx: Context) = ctx.getSharedPreferences("game", Context.MODE_PRIVATE)

    fun load(ctx: Context): Log {
        val p = prefs(ctx)
        val tasks = p.getStringSet("tasks", emptySet())!!.mapNotNull { s ->
            val i = s.lastIndexOf('='); if (i < 0) null else s.substring(0, i) to (s.substring(i + 1).toIntOrNull() ?: 0)
        }.toMap()
        return Log(p.getStringSet("week", emptySet())!!.toSet(), p.getStringSet("month", emptySet())!!.toSet(),
            p.getStringSet("rec", emptySet())!!.toSet(), tasks, p.getBoolean("historyOps", false),
            p.getStringSet("noSpend", emptySet())!!.mapNotNull { it.toLongOrNull() }.toSet(),
            p.getStringSet("seen", emptySet())!!.toSet(), settings(ctx))
    }

    fun settings(ctx: Context): Settings {
        val p = prefs(ctx)
        return Settings(p.getBoolean("s_showXp", true), p.getBoolean("s_tasks", true), p.getBoolean("s_anim", true))
    }
    fun setSettings(ctx: Context, s: Settings) = prefs(ctx).edit()
        .putBoolean("s_showXp", s.showXp).putBoolean("s_tasks", s.tasks).putBoolean("s_anim", s.anim).apply()

    /** «Сегодня расходов не было»: только отметка в игровых данных, финансовая операция не создаётся */
    fun markNoSpend(ctx: Context, ops: List<OperationEntity>, day: Long, now: Long = System.currentTimeMillis()): Boolean =
        canMarkNoSpend(ops, day, now) && add(ctx, "noSpend", startOfDay(day).toString())

    fun unmarkNoSpend(ctx: Context, day: Long) {
        val p = prefs(ctx); val set = p.getStringSet("noSpend", emptySet())!!.toMutableSet()
        if (set.remove(startOfDay(day).toString())) p.edit().putStringSet("noSpend", set).apply()
    }

    /**
     * Новые достижения для короткой анимации. При первом запуске уже полученные отмечаются без анимации,
     * чтобы не показывать пачку старых.
     */
    fun newlyUnlocked(ctx: Context, s: State): List<Achievement> {
        val p = prefs(ctx); val done = s.achievements.filter { it.done }
        if (!p.getBoolean("seenInit", false)) {
            p.edit().putBoolean("seenInit", true).putStringSet("seen", done.map { it.id }.toSet()).apply()
            return emptyList()
        }
        val seen = p.getStringSet("seen", emptySet())!!
        return done.filter { it.id !in seen }
    }
    fun markSeen(ctx: Context, id: String) = add(ctx, "seen", id)

    /** Game 2.0: витрина — до 3 выбранных полученных достижений, по порядку добавления */
    const val SHOWCASE_MAX = 3
    fun showcase(ctx: Context): List<String> = (prefs(ctx).getString("showcase", "") ?: "").split(',').filter { it.isNotBlank() }
    /** Добавить или убрать из витрины; при полной витрине самое старое уступает место */
    fun toggleShowcase(ctx: Context, id: String): List<String> {
        val cur = showcase(ctx).toMutableList()
        if (!cur.remove(id)) { cur.add(id); while (cur.size > SHOWCASE_MAX) cur.removeAt(0) }
        prefs(ctx).edit().putString("showcase", cur.joinToString(",")).apply()
        return cur
    }

    // ======================= Game 2.0 этап 3: отсылки (docs/ZENI-GAME-2.md §5.2–5.4) =======================

    private fun acc(i: Input, pred: (AccountEntity) -> Boolean) = i.accounts.filter { !it.deleted && pred(it) }.map { it.id }.toSet()
    private fun nameHas(a: AccountEntity, vararg w: String) = w.any { a.name.contains(it, ignoreCase = true) }

    /** Есть ли серия из n подряд идущих месяцев, где выполняется условие */
    private fun inRow(months: List<String>, n: Int, ok: (String) -> Boolean): Boolean {
        var r = 0
        for (m in months) { r = if (ok(m)) r + 1 else 0; if (r >= n) return true }
        return false
    }

    private fun references(i: Input, all: List<OperationEntity>, expenses: List<OperationEntity>,
                           catById: Map<String, CategoryEntity>, curMonth: String): List<Achievement> {
        val first = all.minOfOrNull { it.date }
        // завершённые месяцы от первой записи до прошлого — по порядку, без пропусков
        val months = ArrayList<String>()
        if (first != null) {
            val c = Calendar.getInstance().apply { timeInMillis = monthStart(first) }
            while (monthKey(c.timeInMillis) != curMonth && c.timeInMillis < i.now) { months += monthKey(c.timeInMillis); c.add(Calendar.MONTH, 1) }
        }
        val incomes = all.filter { it.type == OpType.INCOME && it.amount > 0 }
        // месяц каждой операции — один раз (раньше считался заново в каждом переборе по месяцам — PERF-001)
        val mk = HashMap<String, String>(all.size * 2)
        fun mOf(o: OperationEntity) = mk.getOrPut(o.id) { monthKey(o.date) }
        val expBy = expenses.groupBy(::mOf)
        val incBy = incomes.groupBy(::mOf)
        val inc = incBy.mapValues { e -> e.value.sumOf { it.amountBase } }
        val exp = expBy.mapValues { e -> e.value.sumOf { it.amountBase } }
        val pas = incomes.filter { it.categoryId in i.passive }.groupBy(::mOf).mapValues { e -> e.value.sumOf { it.amountBase } }
        fun I(m: String) = inc[m] ?: 0.0
        fun E(m: String) = exp[m] ?: 0.0
        fun P(m: String) = pas[m] ?: 0.0
        val savings = acc(i) { it.icon == "savings" || it.icon == "invest" }
        val crypto = acc(i) { it.icon == "crypto" || it.currency.equals("USDT", true) }
        val credit = acc(i) { it.icon == "credit" }
        val cards = acc(i) { it.icon == "card" || it.icon == "bank" }
        val cash = acc(i) { it.icon == "wallet" || it.kind == "cash" }
        val gold = i.accounts.any { !it.deleted && nameHas(it, "золот", "gold") }
        val silver = i.accounts.any { !it.deleted && nameHas(it, "серебр", "silver") }
        val tr = i.transfers.filter { !it.deleted }
        val catName = { o: OperationEntity -> catById[o.categoryId]?.name ?: "" }
        val kzt = i.base.equals("KZT", true)
        // капитал на конец месяца: нынешний капитал минус всё, что пришло и ушло позже (без пересчёта курсов)
        val capNow = i.accounts.filter { !it.deleted }.sumOf { i.balancesBase[it.id] ?: 0.0 }
        val netAfter = HashMap<String, Double>()
        run {
            var acc0 = 0.0
            (months + curMonth).reversed().forEach { m -> netAfter[m] = acc0; acc0 += I(m) - E(m) }
        }
        fun cap(m: String) = capNow - (netAfter[m] ?: 0.0)
        val moon = months.zipWithNext().any { (a, b) -> cap(a) > 0 && cap(b) >= cap(a) * 1.1 }
        // нет расходов и переводов со счёта за последние 90 дней, а сам счёт живёт дольше
        fun held(ids: Set<String>) = ids.any { id ->
            val since = i.now - 90 * Daily.DAY
            val firstSeen = (all.filter { it.accountId == id }.map { it.date } + tr.filter { it.toAccountId == id || it.fromAccountId == id }.map { it.date }).minOrNull()
            firstSeen != null && firstSeen <= since && (i.balancesBase[id] ?: 0.0) > 0 &&
                all.none { it.accountId == id && it.type == OpType.EXPENSE && it.date >= since } && tr.none { it.fromAccountId == id && it.date >= since }
        }
        // «Платите сначала себе»: в месяце после дохода в течение 3 дней — перевод на накопления
        fun paidSelf(m: String) = incBy[m].orEmpty().filter { it.categoryId !in i.passive }.any { o ->
            tr.any { it.toAccountId in savings && it.date >= o.date - Daily.DAY && it.date <= o.date + 3 * Daily.DAY }
        }
        val visible = i.accounts.filter { !it.deleted && !it.hidden }.map { it.id }.toSet()
        val recByMonth = i.log.reconciles.groupBy { it.substringBefore("|").take(7) }.mapValues { e -> e.value.map { it.split("|").getOrElse(1) { "" } }.toSet() }
        fun reconciledAll(m: String) = visible.isNotEmpty() && (recByMonth[m] ?: emptySet()).containsAll(visible)
        val cardsMoney = i.log.reconciles.filter { it.endsWith("|ok") }.groupBy { it.substringBefore("|") }.any { e ->
            val ids = e.value.map { it.split("|")[1] }.toSet()
            ids.any { it in cards } && ids.any { it in cash } && ids.any { it in savings }
        }
        // продажи и скидки в чеках
        val confirmed = i.receipts.filter { !it.deleted && it.status == ReceiptStatus.CONFIRMED }
        val items = confirmed.flatMap { r -> com.kurmashev.moneta.knowledge.PriceIntel.withDiscounts(r).first }
        val pen = items.any { Regex("(^|\\s)(ручк|pen\\b|pens\\b)", RegexOption.IGNORE_CASE).containsMatchIn(it.name) }
        val half = items.any { x -> com.kurmashev.moneta.knowledge.PriceIntel.price(x)?.let { p -> p.regular != null && p.regular > 0 && p.paid <= p.regular * 0.5 } == true }
        val fake = try {
            com.kurmashev.moneta.knowledge.PriceIntel.observations(i.receipts).values.any { h ->
                com.kurmashev.moneta.knowledge.PriceIntel.timeline(h).any { (_, d) -> d != null && d.dir == com.kurmashev.moneta.knowledge.PriceIntel.Dir.UP && (d.pct ?: 0.0) >= 20.0 }
            }
        } catch (_: Exception) { false }
        val tripDays = i.trips.filter { !it.deleted }.sumOf { t -> (((t.end ?: i.now).coerceAtMost(i.now) - t.start) / Daily.DAY + 1).coerceAtLeast(0) }.toInt()
        val recById = confirmed.associateBy { it.id }
        val merchants = all.filter { it.type == OpType.EXPENSE }.mapNotNull { o -> o.receiptId?.let { id -> recById[id]?.store } }
            .map { com.kurmashev.moneta.receipt.Merchants.norm(it) }.filter { it.isNotBlank() }
        val byMerchant = merchants.groupingBy { it }.eachCount()
        val clothes = { o: OperationEntity -> has(catName(o), "одежд", "обув", "шопинг", "clothes", "shopping") }
        val clothesMonths = expenses.filter(clothes).map(::mOf).toSet()
        val groundhog = expenses.groupBy { "${it.categoryId}|${Math.round(it.amount * 100)}" }.values.any { l ->
            val days = l.map { startOfDay(it.date) }.toSet().sorted()
            var r = 1; var best = 1
            for (k in 1 until days.size) { r = if (gap(days[k - 1], days[k]) == 1) r + 1 else 1; best = maxOf(best, r) }
            days.size >= 7 && best >= 7
        }
        val lastThree = months.takeLast(3)
        val avgExp = if (lastThree.isEmpty()) 0.0 else lastThree.sumOf { E(it) } / lastThree.size
        val savingsNow = savings.sumOf { i.balancesBase[it] ?: 0.0 }
        fun A(id: String, title: String, hint: String, done: Boolean, r: Rarity, icon: String, group: String, secret: Boolean = false, clue: String = "") =
            Achievement(id, title, hint, done, rarity = r, icon = icon, group = group, secret = secret, clue = clue)
        val K = "ref:kiyosaki"; val F = "ref:film"; val W = "ref:wallstreet"
        return listOf(
            // ---- Кийосаки: «Богатый папа, бедный папа» ----
            A("richdad", "Богатый папа", "Первый пассивный доход: проценты, кэшбэк, дивиденды, аренда", incomes.any { it.categoryId in i.passive }, Rarity.RARE, "savings", K),
            A("poordad", "Бедный папа", "Честно записан месяц, где расходы больше доходов. Первый шаг — увидеть", months.any { E(it) > I(it) && I(it) > 0 },
                Rarity.COMMON, "receipt", K, secret = true, clue = "Один из двух пап"),
            A("payself", "Платите сначала себе", "3 месяца подряд: после дохода в течение 3 дней — перевод на накопления", inRow(months, 3) { paidSelf(it) }, Rarity.EPIC, "savings", K),
            A("asset", "Актив, а не пассив", "Есть накопительный или инвестиционный счёт, и он пополнялся",
                savings.any { id -> tr.any { it.toAccountId == id } || all.any { it.accountId == id && it.type == OpType.INCOME } }, Rarity.RARE, "trending", K),
            A("finiq", "Финансовый IQ", "Месяц: у всех операций есть категория, все счета сверены, проведён обзор месяца", months.any { m ->
                val l = expBy[m].orEmpty()
                l.size >= 10 && uncategorized(l, i.categories).isEmpty() && reconciledAll(m) && m in i.log.monthReviews
            }, Rarity.EPIC, "insights", K),
            A("ratrace", "Крысиные бега", "3 месяца подряд доход и расход почти равны — пора что-то менять",
                inRow(months, 3) { I(it) > 0 && Math.abs(I(it) - E(it)) <= I(it) * 0.05 }, Rarity.COMMON, "sync", K, secret = true, clue = "Бег по кругу"),
            A("ratexit", "Выход из крысиных бегов", "Пассивный доход за месяц покрыл все расходы месяца", months.any { E(it) > 0 && P(it) >= E(it) }, Rarity.MYTHIC, "rocket", K),
            // ---- «Квадрант денежного потока» ----
            A("quadE", "Квадрант E", "Первый доход «Зарплата»", incomes.any { has(catName(it), "зарплат", "оклад", "salary", "аванс") }, Rarity.COMMON, "work", K),
            A("quadS", "Квадрант S", "Доход от подработки, фриланса или своего дела",
                incomes.any { has(catName(it), "подработ", "фриланс", "freelance", "бизнес", "заказ", "услуг") }, Rarity.RARE, "handyman", K),
            A("quadB", "Квадрант B", "Доходы из 3 разных категорий в одном месяце",
                months.any { m -> incBy[m].orEmpty().map { it.categoryId }.toSet().size >= 3 }, Rarity.EPIC, "domain", K),
            A("quadI", "Квадрант I", "Пассивный доход 3 месяца подряд", inRow(months, 3) { P(it) > 0 }, Rarity.LEGENDARY, "trending", K),
            A("cashflow", "Денежный поток", "6 месяцев подряд доход больше расхода", inRow(months, 6) { I(it) > E(it) && I(it) > 0 }, Rarity.EPIC, "waves", K),
            // ---- «Манифест капиталиста»: золото, серебро, биткоин ----
            A("manifesto", "Манифест капиталиста", "Есть счета в золоте, серебре и крипте", gold && silver && crypto.isNotEmpty(), Rarity.LEGENDARY, "gold", K),
            A("goldacc", "Золотой запас", "Заведён счёт «золото»", gold, Rarity.RARE, "gold", K),
            A("silveracc", "Серебряный век", "Заведён счёт «серебро»", silver, Rarity.RARE, "gold", K),
            A("digitalgold", "Цифровое золото", "Первый счёт в USDT или с крипто-значком", crypto.isNotEmpty(), Rarity.RARE, "crypto", K),
            A("fake", "Фальшивые деньги", "Коллекция заметила, что товар подорожал на 20% и больше", fake, Rarity.RARE, "trending", K,
                secret = true, clue = "Деньги дешевеют — цены растут"),
            // ---- Фильмы ----
            A("wolf", "Волк с Уолл-стрит", "Доход за месяц — от 1 000 000 ₸", kzt && months.any { I(it) >= 1_000_000 }, Rarity.LEGENDARY, "wolf", F),
            A("pen", "Продай мне эту ручку", "В чеке есть ручка", pen, Rarity.COMMON, "pen", F, secret = true, clue = "Знаменитая сцена с ручкой"),
            A("bigshort", "Игра на понижение", "Расходы месяца на 20% ниже прошлого", months.zipWithNext().any { (a, b) -> E(a) > 0 && E(b) > 0 && E(b) <= E(a) * 0.8 }, Rarity.RARE, "trendingdown", F),
            A("margincall", "Предел риска", "Бюджет использован на 95–100%, но не превышен", i.budgetEdge, Rarity.RARE, "speed", F),
            A("greed", "Жадность — это хорошо?", "Отложено 30% дохода за месяц", months.any { I(it) > 0 && I(it) - E(it) >= I(it) * 0.3 }, Rarity.EPIC, "savings", F),
            A("happiness", "В погоне за счастьем", "Доходы растут 3 месяца подряд", months.windowed(3).any { w -> I(w[0]) > 0 && I(w[1]) > I(w[0]) && I(w[2]) > I(w[1]) }, Rarity.EPIC, "trending", F),
            A("fightclub", "Бойцовский клуб", "Месяц без покупок одежды и шопинга (а раньше они были)", months.withIndex().any { (k, m) ->
                k >= 3 && m !in clothesMonths && months.subList(k - 3, k).any { it in clothesMonths } }, Rarity.RARE, "block", F),
            A("cardsmoney", "Карты, деньги…", "В один день сверены карта, наличные и накопления", cardsMoney, Rarity.RARE, "verified", F),
            A("slumdog", "Миллионер из трущоб", "Капитал (сумма счетов) — от 1 000 000 ₸", kzt && capNow >= 1_000_000, Rarity.LEGENDARY, "crown", F),
            A("godfather", "Предложение, от которого нельзя отказаться", "В чеке скидка 50% и больше", half, Rarity.RARE, "sell", F),
            A("backfuture", "Назад в будущее", "Дописана операция старше 30 дней", all.any { it.importKey == null && it.updatedAt - it.date >= 30 * Daily.DAY }, Rarity.COMMON, "history", F),
            A("lannister", "Ланнистеры всегда платят долги", "Перевод на кредитный счёт (значок «кредит»)", tr.any { it.toAccountId in credit }, Rarity.EPIC, "crown", F),
            A("around80", "Вокруг света за 80 дней", "80 дней в поездках", tripDays >= 80, Rarity.EPIC, "flight", F),
            A("terminal", "Терминал", "Операция в аэропорту", all.any { has(it.comment + " " + catName(it), "аэропорт", "airport", "duty free", "дьюти") } ||
                confirmed.any { has(it.store, "аэропорт", "airport", "duty free") }, Rarity.COMMON, "flight", F, secret = true, clue = "Застрял между рейсами"),
            A("groundhog", "День сурка", "Одна и та же трата 7 дней подряд", groundhog, Rarity.RARE, "replay", F, secret = true, clue = "Каждый день одно и то же"),
            A("dumbmoney", "Дамбо Мани", "Накопительный счёт 90 дней без снятий — держим!", held(savings), Rarity.EPIC, "diamond", F),
            // ---- Уолл-стрит и крипта ----
            A("bull", "Бычий рынок", "Капитал растёт 3 месяца подряд", inRow(months, 3) { I(it) > E(it) && I(it) > 0 }, Rarity.EPIC, "trending", W),
            A("bear", "Медвежья хватка", "Расходы снижаются 3 месяца подряд", months.windowed(3).any { w -> E(w[2]) > 0 && E(w[0]) > E(w[1]) && E(w[1]) > E(w[2]) }, Rarity.EPIC, "trendingdown", W),
            A("moon", "To the Moon 🚀", "Капитал вырос на 10% за месяц", moon, Rarity.RARE, "rocket", W),
            A("hodl", "HODL", "Крипто-счёт 90 дней без снятий", held(crypto), Rarity.RARE, "diamond", W),
            A("bluechips", "Голубые фишки", "5 магазинов, в каждом по 20+ покупок по чекам", byMerchant.count { it.value >= 20 } >= 5, Rarity.RARE, "store", W),
            A("dow30", "Dow Jones 30", "Покупки по чекам в 30 разных магазинах", byMerchant.size >= 30, Rarity.RARE, "store", W),
            A("diversify", "Диверсификация", "Расходы в 10 разных категориях за месяц",
                months.any { m -> expBy[m].orEmpty().map { it.categoryId }.toSet().size >= 10 }, Rarity.COMMON, "pie", W),
            A("rebalance", "Ребалансировка", "Все счета сверены 3 месяца подряд", inRow(months, 3) { reconciledAll(it) }, Rarity.EPIC, "verified", W),
            A("compound", "Сложный процент", "Капитал растёт 12 месяцев подряд", inRow(months, 12) { I(it) > E(it) && I(it) > 0 }, Rarity.LEGENDARY, "trending", W),
            A("stoploss", "Стоп-лосс", "Бюджет дошёл до 80%, но месяц закрыт без превышения", i.budgetStop, Rarity.RARE, "speed", W),
            A("scrooge", "Скрудж Макдак", "Накопления — не меньше трёх средних месячных расходов", avgExp > 0 && savingsNow >= avgExp * 3, Rarity.LEGENDARY, "savings", W),
            A("satoshi", "Сатоши", "Первая операция в USDT", all.any { it.currency.equals("USDT", true) }, Rarity.COMMON, "crypto", W,
                secret = true, clue = "Создатель первой криптовалюты")
        )
    }

    /** Ближайшее достижение: не полученное, не секретное, с наибольшей долей пройденного */
    fun nearest(list: List<Achievement>): Achievement? =
        list.filter { !it.done && !it.secret && it.need > 0 && it.have > 0 }.maxByOrNull { it.ratio }

    /** Последний показанный уровень (для плашки «новый уровень»); 0 — ещё не показывали (переход на Game 2.0) */
    fun lastLevel(ctx: Context): Int = prefs(ctx).getInt("lastLevel", 0)
    fun setLastLevel(ctx: Context, level: Int) = prefs(ctx).edit().putInt("lastLevel", level).apply()

    private fun add(ctx: Context, key: String, value: String): Boolean {
        val p = prefs(ctx); val set = p.getStringSet(key, emptySet())!!.toMutableSet()
        if (!set.add(value)) return false
        p.edit().putStringSet(key, set).apply(); return true
    }

    /** Обзор недели засчитывается один раз за неделю */
    fun markWeekReview(ctx: Context, now: Long = System.currentTimeMillis()) = add(ctx, "week", weekKey(now))
    fun markMonthReview(ctx: Context, now: Long = System.currentTimeMillis()) = add(ctx, "month", monthKey(now))

    /** Сверка остатка: один раз в день на счёт (повтор в тот же день не даёт опыта, но обновляет результат) */
    fun markReconcile(ctx: Context, accountId: String, matches: Boolean, now: Long = System.currentTimeMillis()): Boolean {
        val day = startOfDay(now)
        val p = prefs(ctx); val set = p.getStringSet("rec", emptySet())!!.toMutableSet()
        val had = set.any { it.startsWith("$day|$accountId|") }
        set.removeAll { it.startsWith("$day|$accountId|") }
        set.add("$day|$accountId|" + if (matches) "ok" else "diff")
        // держим только последние 120 дней
        set.removeAll { (it.substringBefore("|").toLongOrNull() ?: 0) < day - 120 * Daily.DAY }
        p.edit().putStringSet("rec", set).apply()
        return !had
    }

    /** Засчитать выполненные задания недели (один раз); возвращает начисленный сейчас опыт */
    fun claimTasks(ctx: Context, s: State): Int {
        var got = 0
        s.tasks.filter { it.done }.forEach { t ->
            val k = "${t.period.ifEmpty { s.week }}|${t.id}"
            if (load(ctx).tasks.containsKey(k)) return@forEach
            if (add(ctx, "tasks", "$k=${t.xp}")) got += t.xp
        }
        return got
    }

    /** «Порядок в финансах»: список операций без категории на начало недели — фиксируется один раз */
    fun sortSnapshot(ctx: Context, week: String, current: List<OperationEntity>): Set<String> {
        val p = prefs(ctx)
        if (p.getString("sortWeek", null) == week) return p.getStringSet("sortIds", emptySet())!!.toSet()
        val ids = current.sortedByDescending { it.date }.take(10).map { it.id }.toSet()
        p.edit().putString("sortWeek", week).putStringSet("sortIds", ids).apply()
        return ids
    }

    /** Начислить или убрать опыт за историю из прежнего приложения — только по выбору владельца (записи не меняются) */
    fun setHistory(ctx: Context, on: Boolean) = prefs(ctx).edit().putBoolean("historyOps", on).apply()

    fun clear(ctx: Context) = prefs(ctx).edit().clear().apply()
}
