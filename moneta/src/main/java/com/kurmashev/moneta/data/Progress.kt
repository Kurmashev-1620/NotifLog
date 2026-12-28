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
        val budgetMonths: Int = 0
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

    data class Achievement(val id: String, val title: String, val hint: String, val done: Boolean, val progress: String? = null,
                           val rarity: Rarity = Rarity.COMMON, val icon: String = "star")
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
        val c = Calendar.getInstance().apply { timeInMillis = ms }
        return "%d-%02d-%02d".format(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))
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

    fun monthKey(ms: Long): String {
        val c = Calendar.getInstance().apply { timeInMillis = ms }
        return "%d-%02d".format(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1)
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
        val ach = listOf(
            Achievement("first", "Первый шаг", "Первая операция", all.isNotEmpty(), icon = "flag"),
            Achievement("streak7", "Неделя учёта", "7 дней учёта подряд", streak.best >= 7, "${minOf(streak.best, 7)} из 7", icon = "fire"),
            Achievement("trip", "Путешественник", "Учёт первой поездки", i.trips.any { !it.deleted } && tripOps, icon = "flight"),
            Achievement("receipts", "Охотник за чеками", "100 чеков", rec.size >= 100, "${minOf(rec.size, 100)} из 100", Rarity.RARE, "receipt"),
            Achievement("products", "Коллекционер", "50 известных товаров", i.products >= 50, "${minOf(i.products, 50)} из 50", Rarity.RARE, "box"),
            Achievement("month", "Под контролем", "Записи в 20 днях одного месяца", (byMonth.values.maxOrNull() ?: 0) >= 20,
                "${minOf(byMonth.values.maxOrNull() ?: 0, 20)} из 20", Rarity.RARE, "calendar"),
            Achievement("shops", "Знаток магазинов", "20 правил для продавцов", i.rules >= 20, "${minOf(i.rules, 20)} из 20", Rarity.RARE, "store"),
            Achievement("exact", "Без ошибок", "Все счета совпали с банком в один день", fullRecDay, rarity = Rarity.RARE, icon = "verified"),
            Achievement("explorer", "Финансовый исследователь", "10 обзоров недели", log.weekReviews.size >= 10,
                "${minOf(log.weekReviews.size, 10)} из 10", Rarity.EPIC, "explore"),
            Achievement("budget", "Мастер бюджета", "Месяц в рамках всех бюджетов", i.budgetMonths >= 1,
                rarity = Rarity.RARE, icon = "savings"),
            Achievement("streak30", "Точный учёт", "30 дней учёта подряд", streak.best >= 30, "${minOf(streak.best, 30)} из 30", Rarity.EPIC, "bolt"),
            Achievement("analyst", "Аналитик", "12 месячных обзоров", log.monthReviews.size >= 12, "${minOf(log.monthReviews.size, 12)} из 12",
                Rarity.EPIC, "insights"),
            Achievement("archive", "Архивариус", "Год финансовой истории", first != null && i.now - first >= 365 * Daily.DAY,
                rarity = Rarity.LEGENDARY, icon = "archive")
        )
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
