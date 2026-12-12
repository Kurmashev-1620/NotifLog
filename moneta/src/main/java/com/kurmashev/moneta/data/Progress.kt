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

    val LEVELS = listOf(0 to "Новичок", 100 to "Наблюдатель", 300 to "Исследователь", 700 to "Аналитик",
        1500 to "Финансовый стратег", 3000 to "Мастер финансов", 6000 to "Архитектор капитала")

    data class Level(val number: Int, val name: String, val from: Int, val to: Int?)

    fun level(xp: Int): Level {
        val i = LEVELS.indexOfLast { xp >= it.first }.coerceAtLeast(0)
        return Level(i + 1, LEVELS[i].second, LEVELS[i].first, LEVELS.getOrNull(i + 1)?.first)
    }

    /** То, что хранится вне данных; ключи периодов — «2026-W50», «2026-12», дни — начало дня */
    data class Log(
        val weekReviews: Set<String> = emptySet(),
        val monthReviews: Set<String> = emptySet(),
        val reconciles: Set<String> = emptySet(),     // "<день>|<счёт>|ok" или "|diff"
        val tasks: Map<String, Int> = emptyMap(),     // "<неделя>|<задание>" → начисленный опыт
        val history: Boolean = false                  // владелец проанализировал историю из импорта и начислил опыт
    )

    data class Input(
        val ops: List<OperationEntity>,
        val receipts: List<ReceiptEntity>,
        val rules: Int,
        val products: Int,
        val accounts: List<AccountEntity>,
        val trips: List<TripEntity>,
        val categories: List<CategoryEntity>,
        val log: Log,
        val now: Long = System.currentTimeMillis()
    )

    data class Achievement(val id: String, val title: String, val hint: String, val done: Boolean, val progress: String? = null)
    data class Task(val id: String, val title: String, val hint: String, val xp: Int, val have: Int, val need: Int) {
        val done get() = have >= need
    }
    data class XpLine(val title: String, val count: Int, val each: Int) { val xp get() = count * each }

    data class State(
        val xp: Int, val level: Level, val days: Int, val receipts: Int,
        val achievements: List<Achievement>, val tasks: List<Task>, val lines: List<XpLine>, val week: String,
        val historyDays: Int = 0,                      // дней с записями из импорта
        val historyOps: Int = 0                        // операций из импорта (опыт по тем же правилам, что и новые)
    )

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

    fun realOps(ops: List<OperationEntity>) = ops.filter { !it.deleted && it.source != Source.IMPORT && it.amount != 0.0 }
    fun confirmed(r: List<ReceiptEntity>) = r.filter { !it.deleted && it.status == ReceiptStatus.CONFIRMED }

    fun weekKey(ms: Long): String {
        val c = Calendar.getInstance().apply { firstDayOfWeek = Calendar.MONDAY; minimalDaysInFirstWeek = 4; timeInMillis = ms }
        return "%d-W%02d".format(c.getWeekYear(), c.get(Calendar.WEEK_OF_YEAR))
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
            XpLine("Задания недели", log.tasks.values.sum(), 1)
        ) + (if (log.history && hist.isNotEmpty()) listOf(XpLine(HISTORY, hist.size, XP_OP)) else emptyList())
        val xp = lines.sumOf { it.xp }
        val all = i.ops.filter { !it.deleted }
        val dayset = all.map { startOfDay(it.date) }.toSet()

        // ----- задания текущей недели -----
        val wk = weekKey(i.now); val ws = weekStart(i.now)
        val weekOps = all.filter { it.date >= ws && it.date < ws + 7 * Daily.DAY }
        val accWithRec = log.reconciles.mapNotNull { r -> r.split("|").takeIf { it.size == 3 && (it[0].toLongOrNull() ?: 0) >= ws }?.get(1) }.toSet()
        val visibleAcc = i.accounts.count { !it.hidden }
        val stillUnsorted = uncategorized(i.ops, i.categories).map { it.id }.toSet()
        val tasks = buildList {
            add(Task("full", "Полный учёт", "Записи каждый день недели", 50, weekOps.map { startOfDay(it.date) }.toSet().size, 7))
            if (visibleAcc > 0) add(Task("balance", "Точный баланс", "Сверьте остатки счетов с банком", 30, accWithRec.size, minOf(3, visibleAcc)))
            if (sortSnapshot.isNotEmpty()) add(Task("sort", "Порядок в финансах", "Разберите операции без категории", 25,
                sortSnapshot.count { it !in stillUnsorted }, sortSnapshot.size))
            add(Task("review", "Финансовый аналитик", "Проведите обзор недели", 40, if (wk in log.weekReviews) 1 else 0, 1))
        }.map { it.copy(have = it.have.coerceAtMost(it.need)) }

        // ----- достижения -----
        val byMonth = all.groupBy { monthKey(it.date) }.mapValues { e -> e.value.map { startOfDay(it.date) }.toSet().size }
        val first = all.minOfOrNull { it.date }
        val tripOps = all.any { it.tripId != null }
        val fullRecDay = log.reconciles.filter { it.endsWith("|ok") }.groupBy { it.substringBefore("|") }
            .any { e -> e.value.map { it.split("|")[1] }.toSet().size >= visibleAcc && visibleAcc > 0 }
        val ach = listOf(
            Achievement("first", "Первый шаг", "Первая операция", all.isNotEmpty()),
            Achievement("receipts", "Охотник за чеками", "100 чеков", rec.size >= 100, "${minOf(rec.size, 100)} из 100"),
            Achievement("products", "Коллекционер", "50 известных товаров", i.products >= 50, "${minOf(i.products, 50)} из 50"),
            Achievement("month", "Под контролем", "Записи в 20 днях одного месяца", (byMonth.values.maxOrNull() ?: 0) >= 20,
                "${minOf(byMonth.values.maxOrNull() ?: 0, 20)} из 20"),
            Achievement("trip", "Путешественник", "Учёт первой поездки", i.trips.any { !it.deleted } && tripOps),
            Achievement("analyst", "Аналитик", "12 месячных обзоров", log.monthReviews.size >= 12, "${minOf(log.monthReviews.size, 12)} из 12"),
            Achievement("exact", "Без ошибок", "Все счета совпали с банком в один день", fullRecDay),
            Achievement("archive", "Архивариус", "Год финансовой истории", first != null && i.now - first >= 365 * Daily.DAY)
        )
        return State(xp, level(xp), dayset.size, rec.size, ach, tasks, lines, wk, historyDays, hist.size)
    }

    // ----- хранение (настройки «game») -----
    private fun prefs(ctx: Context) = ctx.getSharedPreferences("game", Context.MODE_PRIVATE)

    fun load(ctx: Context): Log {
        val p = prefs(ctx)
        val tasks = p.getStringSet("tasks", emptySet())!!.mapNotNull { s ->
            val i = s.lastIndexOf('='); if (i < 0) null else s.substring(0, i) to (s.substring(i + 1).toIntOrNull() ?: 0)
        }.toMap()
        return Log(p.getStringSet("week", emptySet())!!.toSet(), p.getStringSet("month", emptySet())!!.toSet(),
            p.getStringSet("rec", emptySet())!!.toSet(), tasks, p.getBoolean("historyOps", false))
    }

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
            val k = "${s.week}|${t.id}"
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
