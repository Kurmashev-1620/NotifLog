package com.kurmashev.moneta.google

import com.kurmashev.moneta.data.*
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/*
 * ZENI — Google Sheets Professional Light (ТЗ «Google Sheets Professional Redesign», ZENI-DESIGN.md §19).
 *
 * Два пользовательских листа — «Дашборд» (показатели и графики) и «Финансовый обзор» (компактные таблицы),
 * дальше — технические листы-хранилища (строгие таблицы) и скрытый лист «Расчёты» — единый вычислительный слой для графиков.
 *
 * Источники чисел, без независимых копий данных:
 *  - приложение пишет то, что формулами не посчитать точно: капитал по месяцам, остатки и доли счетов, бюджеты,
 *    итоги по месяцам и годам (из той же базы, что и технические листы, в одной синхронизации);
 *  - формулы считают по листу «Операции» всё, что зависит от фильтров владельца (период, валюта, счёт, категория).
 * Ячейки фильтров приложение не очищает и не перезаписывает — выбор сохраняется между синхронизациями.
 *
 * Здесь — чистые функции без сети и Android (проверяются тестами); JSON запросов строит ProFormat.
 */
object Pro {
    // ---------------- палитра ZENI Professional Light ----------------
    const val BG = 0xFFFFFFL
    const val BG2 = 0xF4F6F9L
    const val TEXT = 0x263238L
    const val HEAD = 0x17212BL
    const val MUTED = 0x64748BL
    const val LINE = 0xDDE3EAL
    const val BRAND = 0xFFC107L
    const val INCOME = 0x137333L
    const val EXPENSE = 0xC5221FL
    const val ACCENT = 0x1967D2L
    const val HEAD_BG = 0xE8EDF3L
    const val INPUT_BG = 0xFFF8E1L          // ячейки фильтров: светлый фирменный жёлтый, текст — тёмный
    val CHART = listOf(ACCENT, INCOME, EXPENSE, 0xF29900L, 0x7B1FA2L, 0x00838FL, 0x5F6368L, 0xAD1457L, 0x2E7D32L, 0x6D4C41L)

    // ---------------- листы ----------------
    const val OVERVIEW = "Финансовый обзор"
    const val CALC_ID = 13
    const val CALC = "Расчёты"

    /** Порядок листов: два пользовательских, затем хранилище; «Анализ» — в конце до согласования архивации; «Расчёты» скрыт */
    val SHEETS = listOf(
        SheetFormat.SheetDef(Boards.DASH_ID, SheetRows.DASH, true, 14),
        SheetFormat.SheetDef(Boards.OVERVIEW_ID, OVERVIEW, true, 12),
        SheetFormat.SheetDef(1, SheetRows.OPS, false, 18),
        SheetFormat.SheetDef(2, SheetRows.TRANSFERS, false, 11),
        SheetFormat.SheetDef(3, SheetRows.ACCOUNTS, false, 12),
        SheetFormat.SheetDef(4, SheetRows.CATEGORIES, false, 10),
        SheetFormat.SheetDef(6, SheetRows.TRIPS, false, 14),
        SheetFormat.SheetDef(5, SheetRows.RECEIPTS, false, 9),
        SheetFormat.SheetDef(ReceiptTables.ITEMS_ID, ReceiptTables.ITEMS, false, 14),
        SheetFormat.SheetDef(ReceiptTables.MERCHANTS_ID, ReceiptTables.MERCHANTS, false, 10),
        SheetFormat.SheetDef(Boards.BUDGETS_ID, Boards.BUDGETS, false, 12),
        SheetFormat.SheetDef(Boards.RECURRING_ID, Boards.RECURRING, false, 12),
        SheetFormat.SheetDef(Analysis.ID, Analysis.TITLE, true, 28),
        SheetFormat.SheetDef(CALC_ID, CALC, false, 52)
    )

    // ---------------- группы счетов (взаимоисключающие, по назначенному владельцем типу) ----------------
    enum class Group(val label: String) { AVAILABLE("Доступные средства"), SAVINGS("Накопления"), INVEST("Инвестиции"),
        CRYPTO("Криптоактивы"), DEBT("Долги и обязательства"), OTHER("Другое"), UNKNOWN("Тип не указан") }

    /** Тип не назначен — «Тип не указан»: счёт не относится ни к одной группе произвольно */
    fun group(kind: String): Group = when (kind) {
        "cash", "card", "bank", "ewallet" -> Group.AVAILABLE
        "deposit", "savings" -> Group.SAVINGS
        "invest" -> Group.INVEST
        "crypto" -> Group.CRYPTO
        "debt" -> Group.DEBT
        "other" -> Group.OTHER
        else -> Group.UNKNOWN
    }

    /** Тип счёта не назначен — группа определяется автоматически и помечается «(авто)»: значок или название накоплений/инвестиций,
     *  криптовалюта или биржа — криптоактивы, остальные — доступные средства (как «На повседневных» в приложении).
     *  Назначенный владельцем тип всегда важнее. Счёт попадает ровно в одну группу. */
    fun autoGroup(a: AccountEntity): Group? = when {
        a.kind.isNotEmpty() -> null
        com.kurmashev.moneta.data.IconLook.roleOf(a.icon) == "invest" -> Group.INVEST
        com.kurmashev.moneta.data.IconLook.roleOf(a.icon) == "crypto" -> Group.CRYPTO
        com.kurmashev.moneta.data.IconLook.roleOf(a.icon) == "savings" || a.name.lowercase().let { n -> listOf("депозит", "вклад", "накоп", "сбереж", "deposit").any { n.contains(it) } } -> Group.SAVINGS
        a.name.lowercase().contains("invest") || a.name.lowercase().contains("инвест") -> Group.INVEST
        a.currency.uppercase() in setOf("USDT", "USDC", "BTC", "ETH", "TON", "BNB", "SOL") ||
            a.name.lowercase().let { n -> listOf("binance", "bybit", "okx", "binx", "kucoin", "htx", "trust wallet", "metamask", "крипт", "crypto").any { n.contains(it) } } -> Group.CRYPTO
        // остальные счета без типа — как «На повседневных» в приложении: карты, наличные, кошельки
        else -> Group.AVAILABLE
    }
    fun groupOf(a: AccountEntity): Group = autoGroup(a) ?: group(a.kind)
    /** Подпись типа в таблице счетов: назначенный тип или группа, определённая автоматически */
    fun typeLabel(a: AccountEntity): String = autoGroup(a)?.let { "${it.label} (авто)" } ?: AccountKind.label(a.kind)

    // ---------------- адреса ----------------
    private const val O = "'${SheetRows.OPS}'!"
    private val OB = "${O}\$B\$2:\$B"; private val OC = "${O}\$C\$2:\$C"; private val OD = "${O}\$D\$2:\$D"; private val OE = "${O}\$E\$2:\$E"
    private val OF = "${O}\$F\$2:\$F"; private val OH = "${O}\$H\$2:\$H"; private val OI = "${O}\$I\$2:\$I"; private val OQ = "${O}\$Q\$2:\$Q"
    private const val D = "'${SheetRows.DASH}'!"
    private const val V = "'$OVERVIEW'!"
    private const val K = "'$CALC'!"

    /** Ячейки фильтров дашборда: строка 6 (индекс 5), столбцы B…H */
    const val DASH_INPUT_ROW = 5
    val DASH_INPUTS = listOf("Год", "Месяц", "С даты", "По дату", "Валюта", "Счёт", "Категория")
    /** Пункт «Все» в выпадающих списках — то же, что пустая ячейка */
    const val ALL = "Все"
    // формулы читают не сами ячейки фильтров, а их проверенные значения на «Расчётах» (AQ14…AQ20, AT7…AT8):
    // «Все», пусто и мусор (не год, не месяц, не дата) — «без фильтра»
    private val fYear = "${K}\$AQ\$14"; private val fMonth = "${K}\$AQ\$15"; private val fFrom = "${K}\$AQ\$16"; private val fTo = "${K}\$AQ\$17"
    private val fCur = "${K}\$AQ\$18"; private val fAcc = "${K}\$AQ\$19"; private val fCat = "${K}\$AQ\$20"
    /** Фильтры обзора: строка 6 (индекс 5), столбцы B…C */
    const val OVER_INPUT_ROW = 5
    private val vYear = "${K}\$AT\$7"; private val vMonth = "${K}\$AT\$8"

    // фильтры, кроме периода (валюта, счёт, категория верхнего уровня или подкатегория)
    private val REST = "((($fCur=\"\")+($OE=$fCur))>0)*((($fAcc=\"\")+($OI=$fAcc))>0)*((($fCat=\"\")+($OQ=$fCat)+($OH=$fCat))>0)"
    /** Сумма: в основной валюте; при выбранной валюте — в ней */
    private val AMT = "IF($fCur=\"\",$OF,$OD)"
    private val PERIOD = "($OB>=${K}\$AQ\$2)*($OB<${K}\$AQ\$3)"
    private val VPERIOD = "($OB>=${K}\$AT\$2)*($OB<${K}\$AT\$3)"
    private val VPREV = "($OB>=${K}\$AT\$4)*($OB<${K}\$AT\$5)"

    private fun sumOps(cond: String, type: String, amt: String = AMT) = "=ARRAYFORMULA(SUMPRODUCT($cond*($OC=\"$type\")*$amt))"

    // ---------------- вспомогательное ----------------
    class Calc(val i: Boards.Input) {
        val monthKeys: List<Int> = (i.firstKey..i.nowKey).toList()
        fun monthStart(key: Int): Long = Calendar.getInstance(i.tz).apply { clear(); set(key / 12, key % 12, 1) }.timeInMillis
        fun monthSerial(key: Int) = SheetRows.msToSerial(monthStart(key), i.tz)
        val years: List<Int> = (i.firstKey / 12..i.nowKey / 12).toList()
        fun inBase(a: AccountEntity) = i.inBase(a)
        val active = i.accounts.filter { !it.deleted }
        val inTotal = active.filter { !it.hidden }
        fun groupSum(g: Group) = inTotal.filter { groupOf(it) == g }.sumOf { inBase(it) ?: 0.0 }
        fun opsInYear(y: Int) = i.ops.filter { i.mkey(it.date) / 12 == y }
        fun opsInMonth(k: Int) = i.ops.filter { i.mkey(it.date) == k }
        /** Норма сбережений: (доходы − расходы) / доходы за весь период; доходов нет — неприменимо (не среднее месячных норм) */
        fun rate(inc: Double, exp: Double): Any = if (inc > 0) (inc - exp) / inc else "н/п"
        /** Прогноз расходов текущего месяца: расход в день × дней в месяце */
        val forecast: Double by lazy {
            val day = i.now.get(Calendar.DAY_OF_MONTH); val days = i.now.getActualMaximum(Calendar.DAY_OF_MONTH)
            i.expOf(i.nowKey) / day * days
        }
    }

    private fun stamp(i: Boards.Input): String {
        val f = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.US).apply { timeZone = i.tz }
        return "Обновлено ${f.format(Date(i.now.timeInMillis))} · основная валюта ${i.base} · текущая оценка — по последнему курсу"
    }

    private const val NUM = "#,##0"
    private const val NUM2 = "#,##0.00;[Red]-#,##0.00"
    private const val SIGNED = "+#,##0;[Red]-#,##0;0"
    private const val PCT = "0.0%"
    private const val DATE = "dd.mm.yyyy"
    private const val MONTH = "mmm yyyy"

    // ======================= Лист «Расчёты» (скрытый вычислительный слой) =======================

    /**
     * Столбцы: A–B капитал по месяцам (всё время), D–E капитал за 12 месяцев, G–H капитал по счетам, J–K по валютам,
     * M–N по типам счетов, P–R бюджеты, T–W годы, Y–AD месяцы (формулы), AF–AG и AI–AJ категории (формулы),
     * AL–AN списки для фильтров, AP–AQ период и показатели дашборда, AS–AT период обзора, AV–AY категории обзора.
     */
    fun calc(i: Boards.Input): Board {
        val b = Board(CALC_ID, CALC)
        val c = Calc(i)
        // капитал по месяцам — текущая оценка по последнему курсу минус потоки позже (по курсу операций): приближение, подписано
        b.put(0, 0, "Месяц"); b.put(0, 1, "Капитал")
        c.monthKeys.forEachIndexed { k, key -> b.put(k + 1, 0, c.monthSerial(key)); b.put(k + 1, 1, i.r0(i.capitalAt(key))) }
        b.fmt(1, c.monthKeys.size + 1, 0, 1, MONTH, "DATE"); b.fmt(1, c.monthKeys.size + 1, 1, 2, NUM)
        val last = c.monthKeys.takeLast(13)
        b.put(0, 3, "Месяц"); b.put(0, 4, "Капитал")
        last.forEachIndexed { k, key -> b.put(k + 1, 3, c.monthSerial(key)); b.put(k + 1, 4, i.r0(i.capitalAt(key))) }
        b.fmt(1, last.size + 1, 3, 4, MONTH, "DATE"); b.fmt(1, last.size + 1, 4, 5, NUM)
        // по счетам (только с курсом и ненулевые), по валютам, по типам
        val accRows = c.inTotal.mapNotNull { a -> c.inBase(a)?.takeIf { abs(it) >= 0.5 }?.let { a.name to it } }.sortedByDescending { it.second }
        b.put(0, 6, "Счёт"); b.put(0, 7, "Капитал")
        accRows.forEachIndexed { k, (n, v) -> b.put(k + 1, 6, n); b.put(k + 1, 7, i.r0(v)) }
        val byCur = c.inTotal.groupBy { it.currency }.mapValues { e -> e.value.sumOf { c.inBase(it) ?: 0.0 } }.filter { it.value > 0.5 }
            .toList().sortedByDescending { it.second }
        b.put(0, 9, "Валюта"); b.put(0, 10, "Капитал")
        byCur.forEachIndexed { k, (n, v) -> b.put(k + 1, 9, n); b.put(k + 1, 10, i.r0(v)) }
        val byGroup = Group.values().map { it.label to c.groupSum(it) }.filter { it.second > 0.5 }
        b.put(0, 12, "Тип счёта"); b.put(0, 13, "Капитал")
        byGroup.forEachIndexed { k, (n, v) -> b.put(k + 1, 12, n); b.put(k + 1, 13, i.r0(v)) }
        // бюджеты текущего периода (в основной валюте)
        val states = Budgets.states(i.budgets, i.ops, i.cats, i.trips, i.rates, i.base)
        b.put(0, 15, "Бюджет"); b.put(0, 16, "Лимит"); b.put(0, 17, "Потрачено")
        states.forEachIndexed { k, s ->
            fun base(v: Double) = Rates.convertLatest(i.rates, v, s.budget.currency, i.base) ?: v
            b.put(k + 1, 15, s.title); b.put(k + 1, 16, i.r0(base(s.budget.amount))); b.put(k + 1, 17, i.r0(base(s.spent)))
        }
        // годы: доходы и расходы — формулы с фильтрами дашборда (кроме периода); капитал на конец года — приложение
        b.put(0, 19, "Год"); b.put(0, 20, "Доходы"); b.put(0, 21, "Расходы"); b.put(0, 22, "Капитал на конец года")
        c.years.forEachIndexed { k, y ->
            val r = k + 1
            b.put(r, 19, y.toString())
            b.formula(r, 20, round(sumOps("(YEAR($OB)=$y)*($OB<>\"\")*$REST", "Доход")))
            b.formula(r, 21, round(sumOps("(YEAR($OB)=$y)*($OB<>\"\")*$REST", "Расход")))
            b.put(r, 22, i.r0(i.capitalAt(minOf(y * 12 + 11, i.nowKey))))
        }
        // месяцы: выбранного года или последние 12 — формулы
        b.put(0, 24, "Месяц"); b.put(0, 25, "Доходы"); b.put(0, 26, "Расходы"); b.put(0, 27, "Сбережения +"); b.put(0, 28, "Сбережения −"); b.put(0, 29, "Норма, %")
        for (k in 1..12) {
            val r = k; val row = r + 1
            b.formula(r, 24, "=IF($fYear=\"\",EDATE(DATE(YEAR(TODAY()),MONTH(TODAY()),1),${k - 12}),DATE($fYear,$k,1))")
            val m = "($OB>=\$Y$row)*($OB<EDATE(\$Y$row,1))*$REST"
            b.formula(r, 25, round(sumOps(m, "Доход"))); b.formula(r, 26, round(sumOps(m, "Расход")))
            b.formula(r, 27, "=MAX(0,Z$row-AA$row)"); b.formula(r, 28, "=MIN(0,Z$row-AA$row)")
            b.formula(r, 29, "=IF(Z$row>0,ROUND((Z$row-AA$row)/Z$row*100,1),\"\")")
        }
        b.fmt(1, 13, 24, 25, MONTH, "DATE"); b.fmt(1, 13, 25, 29, NUM); b.fmt(1, 13, 29, 30, "0.0")
        // категории за период с фильтрами
        b.put(0, 31, "Категория"); b.put(0, 32, "Расходы"); b.formula(1, 31, group("Расход", "$PERIOD*$REST", AMT, 12))
        b.put(0, 34, "Категория"); b.put(0, 35, "Доходы"); b.formula(1, 34, group("Доход", "$PERIOD*$REST", AMT, 12))
        // списки для выпадающих фильтров: категории верхнего уровня, валюты, годы
        val roots = i.cats.filter { it.parentId == null && !it.deleted }.map { it.name }.distinct().sorted()
        b.put(0, 37, "Категории"); (listOf(ALL) + roots).forEachIndexed { k, n -> b.put(k + 1, 37, n) }
        b.put(0, 38, "Валюты"); (listOf(ALL) + (i.ops.map { it.currency } + i.accounts.map { it.currency }).distinct().sorted()).forEachIndexed { k, n -> b.put(k + 1, 38, n) }
        b.put(0, 39, "Годы"); (listOf<Any>(ALL) + c.years.reversed()).forEachIndexed { k, y -> b.put(k + 1, 39, y) }
        b.put(0, 40, "Счета"); (listOf(ALL) + c.active.map { it.name }.distinct()).forEachIndexed { k, n -> b.put(k + 1, 40, n) }
        // проверенные значения фильтров (их читают все формулы): «Все», пусто и неверные значения — без фильтра
        val dIn = "'${SheetRows.DASH}'!"; val oIn = "'$OVERVIEW'!"
        fun num(cell: String, lo: Int, hi: Int) = "=IF(ISNUMBER($cell),IF(AND($cell>=$lo,$cell<=$hi),$cell,\"\"),\"\")"
        fun txt(cell: String) = "=IF(OR($cell=\"\",$cell=\"$ALL\"),\"\",$cell)"
        listOf("Фильтр: год", "Фильтр: месяц", "Фильтр: с даты", "Фильтр: по дату", "Фильтр: валюта", "Фильтр: счёт", "Фильтр: категория")
            .forEachIndexed { k, l -> b.put(13 + k, 41, l) }
        b.formula(13, 42, num("${dIn}\$B\$6", 1990, 2100)); b.formula(14, 42, num("${dIn}\$C\$6", 1, 12))
        b.formula(15, 42, num("${dIn}\$D\$6", 36526, 73051)); b.formula(16, 42, num("${dIn}\$E\$6", 36526, 73051))
        b.formula(17, 42, txt("${dIn}\$F\$6")); b.formula(18, 42, txt("${dIn}\$G\$6")); b.formula(19, 42, txt("${dIn}\$H\$6"))
        b.put(6, 44, "Фильтр: год"); b.put(7, 44, "Фильтр: месяц")
        b.formula(6, 45, num("${oIn}\$B\$6", 1990, 2100)); b.formula(7, 45, num("${oIn}\$C\$6", 1, 12))
        // период дашборда [AQ2, AQ3) и показатели AQ4…
        b.put(0, 41, "Дашборд"); b.put(1, 41, "С"); b.put(2, 41, "До (не включая)")
        b.formula(1, 42, "=IF($fFrom<>\"\",$fFrom,IF($fYear=\"\",DATE(1900,1,1),DATE($fYear,IF($fMonth=\"\",1,$fMonth),1)))")
        b.formula(2, 42, "=IF($fTo<>\"\",$fTo+1,IF($fYear=\"\",TODAY()+1,IF($fMonth=\"\",DATE($fYear+1,1,1),EDATE(DATE($fYear,$fMonth,1),1))))")
        val labels = listOf("Доходы", "Расходы", "Сбережения", "Норма сбережений", "Расход в день", "Операций", "Капитал на конец периода", "Период", "Валюта сумм")
        labels.forEachIndexed { k, l -> b.put(3 + k, 41, l) }
        b.formula(3, 42, sumOps("$PERIOD*$REST", "Доход"))
        b.formula(4, 42, sumOps("$PERIOD*$REST", "Расход"))
        b.formula(5, 42, "=AQ4-AQ5")
        b.formula(6, 42, "=IF(AQ4>0,AQ6/AQ4,\"н/п\")")
        b.formula(7, 42, "=IFERROR(AQ5/MAX(1,MIN(AQ3,TODAY()+1)-MAX(AQ2,MIN($OB))),0)")
        b.formula(8, 42, "=ARRAYFORMULA(SUMPRODUCT($PERIOD*$REST*($OB<>\"\")))")
        b.formula(9, 42, "=IFERROR(LOOKUP(MIN(AQ3,TODAY()+1)-1,\$A\$2:\$A,\$B\$2:\$B),\"\")")
        b.formula(10, 42, "=IF(AQ2<DATE(1901,1,1),\"всё время\",TEXT(AQ2,\"dd.mm.yyyy\"))&\" — \"&TEXT(MIN(AQ3,TODAY()+1)-1,\"dd.mm.yyyy\")")
        b.formula(11, 42, "=IF($fCur=\"\",\"${i.base}\",$fCur)")
        // период обзора [AS2, AS3), предыдущий сопоставимый [AS4, AS5)
        b.put(0, 44, "Обзор"); b.put(1, 44, "С"); b.put(2, 44, "До"); b.put(3, 44, "Пред. с"); b.put(4, 44, "Пред. до")
        b.formula(1, 45, "=IF($vYear=\"\",DATE(1900,1,1),DATE($vYear,IF($vMonth=\"\",1,$vMonth),1))")
        b.formula(2, 45, "=IF($vYear=\"\",TODAY()+1,IF($vMonth=\"\",DATE($vYear+1,1,1),EDATE(DATE($vYear,$vMonth,1),1)))")
        b.formula(3, 45, "=IF($vYear=\"\",DATE(1900,1,1),IF($vMonth=\"\",DATE($vYear-1,1,1),EDATE(AT2,-1)))")
        b.formula(4, 45, "=IF($vYear=\"\",DATE(1900,1,1),AT2)")
        // категории обзора: сумма за период (основная валюта, без других фильтров)
        b.put(0, 47, "Категория"); b.put(0, 48, "Расходы"); b.formula(1, 47, group("Расход", VPERIOD, OF, 12))
        b.put(0, 50, "Категория"); b.put(0, 51, "Доходы"); b.formula(1, 50, group("Доход", VPERIOD, OF, 12))
        // денежные столбцы — целые с разделителями: так же выглядят оси и подписи значений графиков
        listOf(1, 4, 7, 10, 13, 16, 17, 20, 21, 22, 32, 35, 48, 51).forEach { col -> b.fmt(1, 300, col, col + 1, NUM) }
        return b
    }

    private fun round(f: String) = "=ROUND(${f.removePrefix("=")},0)"

    private fun group(type: String, cond: String, amt: String, limit: Int) =
        "=IFERROR(ARRAYFORMULA(QUERY({FILTER($OQ,(($cond)*($OC=\"$type\"))>0),FILTER($amt,(($cond)*($OC=\"$type\"))>0)}," +
            "\"select Col1, sum(Col2) where Col1 <> '' group by Col1 order by sum(Col2) desc limit $limit label sum(Col2) ''\",0)),\"\")"

    // ======================= Дашборд =======================

    fun dashboard(i: Boards.Input): Board {
        val b = Board(Boards.DASH_ID, SheetRows.DASH)
        val c = Calc(i)
        b.widths[0] = 16; (1..12).forEach { b.widths[it] = 100 }; b.widths[13] = 16
        b.heights[0] = 8
        b.put(1, 1, "ZENI · Дашборд"); b.style(1, 2, 1, 2, St.TITLE); b.heights[1] = 44
        b.put(2, 1, stamp(i)); b.style(2, 3, 1, 2, St.SUBTITLE)
        // фильтры: подписи и ячейки ввода (строка 6) — сохраняются владельцем
        DASH_INPUTS.forEachIndexed { k, l -> b.put(4, 1 + k, l) }
        b.style(4, 5, 1, 8, St.HEAD)
        b.inputRows += DASH_INPUT_ROW
        b.put(4, 8, "«Все» или пусто — без фильтра. Капитал — всегда по всем счетам.")
        b.style(4, 5, 8, 13, St.NOTE)
        b.formula(6, 1, "=\"Период: \"&${K}AQ11&\" · суммы в \"&${K}AQ12"); b.style(6, 7, 1, 2, St.MUTED)
        // капитал сейчас (не зависит от фильтров) — по назначенным типам счетов
        fun card(r: Int, col: Int, label: String, value: Any?, sub: String, fmt: String, formula: String? = null) {
            b.card(r, col, label, value ?: "", sub, fmt)
            if (formula != null) b.formula(r + 1, col, formula)
        }
        val m = i.money
        card(8, 1, "Общий капитал", i.r0(i.total), "сейчас, по последнему курсу", m)
        card(8, 3, Group.AVAILABLE.label, i.r0(c.groupSum(Group.AVAILABLE)), "карты, наличные, кошельки", m)
        card(8, 5, Group.SAVINGS.label, i.r0(c.groupSum(Group.SAVINGS)), "депозиты и накопления", m)
        card(8, 7, Group.INVEST.label, i.r0(c.groupSum(Group.INVEST)), "инвестиционные счета", m)
        card(8, 9, Group.CRYPTO.label, i.r0(c.groupSum(Group.CRYPTO)), "криптовалютные счета", m)
        card(8, 11, "Капитал на конец периода", null, "по фильтру периода", m, "=${K}AQ10")
        // показатели выбранного периода (формулы)
        card(12, 1, "Доходы", null, "за выбранный период", m, "=${K}AQ4")
        card(12, 3, "Расходы", null, "за выбранный период", m, "=${K}AQ5")
        card(12, 5, "Сбережения", null, "доходы − расходы", i.moneySigned, "=${K}AQ6")
        card(12, 7, "Норма сбережений", null, "сбережения / доходы", PCT, "=${K}AQ7")
        card(12, 9, "Средний расход в день", null, "за прошедшие дни периода", m, "=${K}AQ8")
        card(12, 11, "Операций", null, "доходов и расходов", "0", "=${K}AQ9")
        val auto = c.inTotal.count { autoGroup(it) != null }
        card(16, 1, "Прогноз расходов", i.r0(c.forecast), "за текущий месяц", m)
        card(16, 3, "Счета без типа", auto, if (auto > 0) "группа определена авто" else "у всех счетов есть тип", "0")
        b.style(13, 14, 1, 3, St.POS); b.style(13, 14, 3, 5, St.NEG)

        // графики — по два в ряд, источник — скрытый лист «Расчёты»
        val n = c.monthKeys.size + 1
        val sym = i.sym
        var r = 20
        fun two(a: ChartSpec?, bb: ChartSpec?) { a?.let { b.charts += it.copy(row = r, col = 1) }; bb?.let { b.charts += it.copy(row = r, col = 7) }; r += 17 }
        fun ch(kind: String, title: String, r0: Int, r1: Int, dom: Int, ser: List<Int>, colors: List<Long>, x: String = "", y: String = "",
               labels: Boolean = false, stacked: Boolean = false, percent: Boolean = false, legend: Boolean = true) =
            ChartSpec(kind, title, r0, r1, dom, ser, colors, 0, 0, 596, 320, legend, CALC_ID, x, y, labels, stacked, percent)
        two(ch("LINE", "Капитал за всё время, $sym (на конец месяца)", 0, n, 0, listOf(1), listOf(ACCENT), "Месяц", legend = false),
            ch("LINE", "Капитал за последние 12 месяцев, $sym", 0, minOf(14, n), 3, listOf(4), listOf(ACCENT), "Месяц", legend = false))
        two(ch("COLUMN", "Доходы и расходы по месяцам, $sym", 0, 13, 24, listOf(25, 26), listOf(INCOME, EXPENSE), "Месяц"),
            ch("COLUMN", "Доходы и расходы по годам, $sym", 0, c.years.size + 1, 19, listOf(20, 21), listOf(INCOME, EXPENSE), "Год"))
        two(ch("COLUMN", "Сбережения по месяцам, $sym (+ сбережено, − перерасход)", 0, 13, 24, listOf(27, 28), listOf(INCOME, EXPENSE), "Месяц", stacked = true),
            ch("LINE", "Норма сбережений по месяцам, %", 0, 13, 24, listOf(29), listOf(ACCENT), "Месяц", percent = true, legend = false))
        val accN = c.inTotal.count { a -> (c.inBase(a)?.let { abs(it) >= 0.5 }) == true }
        two(ch("BAR", "Капитал по счетам, $sym", 0, accN + 1, 6, listOf(7), listOf(ACCENT), y = "", labels = true, legend = false),
            ch("PIE", "Капитал по валютам (в $sym)", 0, 1 + i.accounts.filter { !it.hidden && !it.deleted }.map { it.currency }.distinct().size, 9, listOf(10), CHART))
        two(ch("PIE", "Капитал по типам счетов (в $sym)", 0, 1 + Group.values().size, 12, listOf(13), CHART),
            ch("BAR", "Расходы по категориям за период", 0, 13, 31, listOf(32), listOf(EXPENSE), y = "", labels = true, legend = false))
        val budgets = Budgets.states(i.budgets, i.ops, i.cats, i.trips, i.rates, i.base).size
        two(ch("BAR", "Доходы по категориям за период", 0, 13, 34, listOf(35), listOf(INCOME), y = "", labels = true, legend = false),
            if (budgets > 0) ch("BAR", "Исполнение бюджета, $sym: лимит и потрачено", 0, budgets + 1, 15, listOf(16, 17), listOf(ACCENT, EXPENSE), y = "", labels = true) else null)
        if (budgets == 0) { b.put(r - 16, 7, "Исполнение бюджета: бюджеты не настроены — «Ещё → Бюджеты» в приложении"); b.style(r - 16, r - 15, 7, 8, St.NOTE) }
        b.put(r, 1, "Капитал по месяцам — текущая оценка по последнему курсу минус движения позже (по курсу операций); " +
            "доходы и расходы — по курсу операций. Переводы между своими счетами — не доходы и не расходы.")
        b.style(r, r + 1, 1, 2, St.NOTE)
        return b
    }

    // ======================= Финансовый обзор =======================

    fun overview(i: Boards.Input): Board {
        val b = Board(Boards.OVERVIEW_ID, OVERVIEW)
        val c = Calc(i)
        val m = i.money
        b.widths[0] = 16; b.widths[1] = 240; b.widths[2] = 170; (3..10).forEach { b.widths[it] = 140 }; b.widths[11] = 16
        b.heights[0] = 8
        b.put(1, 1, "Финансовый обзор"); b.style(1, 2, 1, 2, St.TITLE); b.heights[1] = 44
        b.put(2, 1, stamp(i)); b.style(2, 3, 1, 2, St.SUBTITLE)
        b.put(4, 1, "Год"); b.put(4, 2, "Месяц"); b.style(4, 5, 1, 3, St.HEAD)
        b.put(4, 3, "Период для показателей и категорий. «Все» в поле «Год» — всё время."); b.style(4, 5, 3, 4, St.NOTE)
        b.inputRows += OVER_INPUT_ROW

        // 5.1 общие показатели
        var r = 7
        b.section(r, 1, 10, "Общие показатели")
        val vInc = sumOps(VPERIOD, "Доход", OF); val vExp = sumOps(VPERIOD, "Расход", OF)
        val days = "MAX(1,MIN(${K}\$AT\$3,TODAY()+1)-MAX(${K}\$AT\$2,MIN($OB)))"
        val rows = listOf<Triple<String, Any?, String?>>(
            Triple("Текущий капитал", i.r0(i.total), null),
            Triple("Капитал на начало периода", null, "=IFERROR(LOOKUP(MAX(${K}\$AT\$2,MIN($OB))-1,${K}\$A\$2:\$A,${K}\$B\$2:\$B),\"—\")"),
            Triple("Капитал на конец периода", null, "=IFERROR(LOOKUP(MIN(${K}\$AT\$3,TODAY()+1)-1,${K}\$A\$2:\$A,${K}\$B\$2:\$B),\"—\")"),
            Triple("Доходы", null, vInc), Triple("Расходы", null, vExp),
            Triple("Сбережения", null, "=C12-C13"),
            Triple("Норма сбережений", null, "=IF(C12>0,C14/C12,\"н/п\")"),
            Triple("Средний доход в месяц", null, "=C12/MAX(1,$days*16/487)"),
            Triple("Средний расход в месяц", null, "=C13/MAX(1,$days*16/487)"),
            Triple("Средний расход в день", null, "=C13/$days"),
            Triple("Прогноз расходов текущего месяца", i.r0(c.forecast), null))
        rows.forEachIndexed { k, (label, v, f) ->
            val rr = r + 1 + k
            b.put(rr, 1, label); v?.let { b.put(rr, 2, it) }; f?.let { b.formula(rr, 2, it) }
        }
        b.fmt(r + 1, r + 1 + rows.size, 2, 3, NUM)
        b.fmt(r + 6, r + 7, 2, 3, SIGNED); b.fmt(r + 7, r + 8, 2, 3, PCT, "PERCENT")
        b.style(r + 1, r + 1 + rows.size, 2, 3, St.BOLD)
        b.put(r + 2, 3, "на конец месяца перед началом периода"); b.put(r + 3, 3, "на конец последнего месяца периода")
        b.put(r + 8, 3, "в среднем за 30,4 дня"); b.style(r + 2, r + 9, 3, 4, St.MUTED)
        b.style(r + 4, r + 5, 2, 3, St.POS); b.style(r + 5, r + 6, 2, 3, St.NEG)
        r += rows.size + 3

        // 5.2 счета
        b.section(r, 1, 10, "Счета")
        val withRate = c.active.filter { c.inBase(it) != null }.sortedByDescending { c.inBase(it) ?: 0.0 }
        val noRate = c.active.filter { c.inBase(it) == null && (i.balances[it.id] ?: 0.0) != 0.0 }
        r = b.table(r + 1, 1, listOf("Счёт", "Тип", "Валюта", "Остаток", "Остаток, ${i.sym}", "Доля капитала", "В общем балансе"),
            withRate.map { a ->
                val v = c.inBase(a) ?: 0.0
                listOf<Any?>(a.name, typeLabel(a), a.currency, i.balances[a.id] ?: 0.0, i.r0(v),
                    if (!a.hidden && i.total > 0) v / i.total else "", if (a.hidden) "нет" else "да")
            }, mapOf(3 to NUM2, 4 to NUM, 5 to PCT),
            listOf("Итого в общем балансе", "", "", "", i.r0(i.total), if (i.total > 0) 1.0 else "", ""))
        if (noRate.isNotEmpty()) {
            b.put(r, 1, "⚠ Без курса к ${i.base} — не входят в общий капитал:"); b.style(r, r + 1, 1, 2, St.WARN); r++
            r = b.table(r, 1, listOf("Счёт", "Тип", "Валюта", "Остаток"),
                noRate.map { a -> listOf<Any?>(a.name, typeLabel(a), a.currency, i.balances[a.id] ?: 0.0) }, mapOf(3 to NUM2))
        }
        b.put(r, 1, "Закрытые счета — на листе «${SheetRows.ACCOUNTS}» (столбец «Закрыт»)."); b.style(r, r + 1, 1, 2, St.NOTE)
        r += 2

        // 5.3 по месяцам (последние 12)
        b.section(r, 1, 10, "Финансовые результаты по месяцам")
        val months = c.monthKeys.takeLast(12).reversed()
        r = b.table(r + 1, 1, listOf("Месяц", "Доходы", "Расходы", "Сбережения", "Норма", "Капитал на конец", "Операций"),
            months.map { k ->
                val inc = i.incOf(k); val exp = i.expOf(k)
                listOf<Any?>(i.fullLabel(k) + if (k == i.nowKey) " (текущий)" else "", i.r0(inc), i.r0(exp), i.r0(inc - exp), c.rate(inc, exp),
                    i.r0(i.capitalAt(k)), c.opsInMonth(k).size)
            }, mapOf(1 to NUM, 2 to NUM, 3 to SIGNED, 4 to PCT, 5 to NUM, 6 to "0")) + 1

        // 5.4 по годам
        b.section(r, 1, 10, "Финансовые результаты по годам")
        val nowYear = i.nowKey / 12
        r = b.table(r + 1, 1, listOf("Год", "Доходы", "Расходы", "Сбережения", "Норма", "Расход в месяц", "Капитал на конец", "Операций"),
            c.years.reversed().map { y ->
                val ops = c.opsInYear(y)
                val inc = ops.filter { it.type == OpType.INCOME }.sumOf { it.amountBase }
                val exp = ops.filter { it.type == OpType.EXPENSE }.sumOf { it.amountBase }
                val monthsIn = if (y == nowYear) (i.nowKey % 12 + 1) else if (y == i.firstKey / 12) 12 - i.firstKey % 12 else 12
                listOf<Any?>(if (y == nowYear) "$y (не завершён)" else y.toString(), i.r0(inc), i.r0(exp), i.r0(inc - exp), c.rate(inc, exp),
                    i.r0(exp / monthsIn), i.r0(i.capitalAt(minOf(y * 12 + 11, i.nowKey))), ops.size)
            }, mapOf(1 to NUM, 2 to NUM, 3 to SIGNED, 4 to PCT, 5 to NUM, 6 to NUM, 7 to "0"))
        b.put(r, 1, "Норма за год — сбережения года / доходы года (не среднее месячных норм). Нет доходов — «н/п»."); b.style(r, r + 1, 1, 2, St.NOTE)
        r += 2

        // 5.5 категории за выбранный период (формулы): сумма, доля, изменение к предыдущему сопоставимому периоду, операций
        fun catTable(r0: Int, title: String, type: String, src: Int): Int {
            b.section(r0, 1, 10, title)
            val head = listOf("Категория", "Сумма, ${i.sym}", "Доля", "Изменение", "Операций")
            head.forEachIndexed { k, h -> b.put(r0 + 1, 1 + k, h) }
            b.style(r0 + 1, r0 + 2, 1, 2, St.HEAD); b.style(r0 + 1, r0 + 2, 2, 6, St.HEAD_R)
            val col = colA1(src); val colS = colA1(src + 1)
            for (k in 0 until 12) {
                val rr = r0 + 2 + k; val row = rr + 1
                b.formula(rr, 1, "=IFERROR(INDEX(${K}\$$col\$2:\$$col\$13,${k + 1}),\"\")")
                b.formula(rr, 2, "=IF(B$row=\"\",\"\",INDEX(${K}\$$colS\$2:\$$colS\$13,${k + 1}))")
                b.formula(rr, 3, "=IF(B$row=\"\",\"\",C$row/SUM(${K}\$$colS\$2:\$$colS\$13))")
                b.formula(rr, 4, "=IF(B$row=\"\",\"\",IF(${K}\$AT\$4=${K}\$AT\$5,\"—\",IFERROR(C$row/ARRAYFORMULA(SUMPRODUCT($VPREV*($OC=\"$type\")*($OQ=B$row)*$OF))-1,\"новая\")))")
                b.formula(rr, 5, "=IF(B$row=\"\",\"\",ARRAYFORMULA(SUMPRODUCT($VPERIOD*($OC=\"$type\")*($OQ=B$row))))")
            }
            b.fmt(r0 + 2, r0 + 14, 2, 3, NUM); b.fmt(r0 + 2, r0 + 14, 3, 4, PCT, "PERCENT")
            b.fmt(r0 + 2, r0 + 14, 4, 5, "+0%;[Red]-0%;0%", "PERCENT"); b.fmt(r0 + 2, r0 + 14, 5, 6, "0")
            return r0 + 15
        }
        r = catTable(r, "Расходы по категориям за период", "Расход", 47)
        r = catTable(r, "Доходы по категориям за период", "Доход", 50)
        b.put(r, 1, "Изменение — к предыдущему месяцу (если выбран месяц) или году; «—» — за всё время сравнивать не с чем.")
        b.style(r, r + 1, 1, 2, St.NOTE); r += 2

        // 5.6 бюджеты и регулярные — только если настроены
        b.section(r, 1, 10, "Бюджеты и обязательства")
        val states = Budgets.states(i.budgets, i.ops, i.cats, i.trips, i.rates, i.base).sortedByDescending { it.ratio }
        r = if (states.isEmpty()) { b.put(r + 1, 1, "Бюджеты не настроены."); b.style(r + 1, r + 2, 1, 2, St.MUTED); r + 2 }
        else b.table(r + 1, 1, listOf("Бюджет", "Валюта", "Лимит", "Потрачено", "Осталось", "Превышение", "Использовано"),
            states.map { s -> listOf<Any?>(s.title, s.budget.currency, s.budget.amount, i.r0(s.spent), i.r0(maxOf(0.0, s.left)),
                if (s.left < 0) i.r0(-s.left) else 0.0, s.ratio) },
            mapOf(2 to NUM, 3 to NUM, 4 to NUM, 5 to NUM, 6 to PCT))
        val upcoming = i.recurring.filter { it.type == OpType.EXPENSE }.sortedBy { it.nextDate }.take(8)
        if (upcoming.isNotEmpty()) {
            r++
            r = b.table(r, 1, listOf("Предстоящий платёж", "Дата", "Сумма", "Валюта", "Периодичность"),
                upcoming.map { x -> listOf<Any?>(x.name, i.serial(x.nextDate), x.amount, x.currency, Recurring.periodName(x.period)) },
                mapOf(1 to DATE, 2 to NUM2))
        } else { b.put(r, 1, "Регулярные платежи не настроены."); b.style(r, r + 1, 1, 2, St.MUTED); r++ }
        r++

        // Travel Engine 2.0: путешествия — полная стоимость каждой поездки из связанных операций
        val tripsLive = i.trips.filter { !it.deleted }
        if (tripsLive.isNotEmpty()) {
            b.section(r, 1, 10, "Путешествия")
            val rootMap = rootMap(i.cats)
            r = b.table(r + 1, 1, listOf("Путешествие", "Начало", "Конец", "Этап", "Расходы", "Возвраты", "Полная стоимость", "Бюджет"),
                TripStatus.ordered(tripsLive, now = i.now.timeInMillis).map { (t, st) ->
                    val s = TripStats.of(t, i.ops, { rootMap[it] ?: it }, i.now.timeInMillis)
                    val bu = i.budgets.firstOrNull { it.tripId == t.id && it.categoryId == null && !it.deleted }
                    listOf<Any?>(t.name, i.serial(t.start), t.end?.let { i.serial(it) } ?: "", st.label, i.r0(s.total), i.r0(s.refunds), i.r0(s.net),
                        bu?.let { Rates.convertLatest(i.rates, it.amount, it.currency, i.base)?.let { v -> i.r0(v) } } ?: "")
                }, mapOf(1 to DATE, 2 to DATE, 4 to NUM, 5 to NUM, 6 to NUM, 7 to NUM))
            b.put(r, 1, "Полная стоимость — все привязанные расходы до, во время и после поездки минус возвраты; переводы между своими счетами не входят.")
            b.style(r, r + 1, 1, 2, St.NOTE); r += 2
        }

        // 5.7 последние операции
        b.section(r, 1, 10, "Последние операции")
        val accs = (i.accounts).associateBy { it.id }
        val last = i.ops.sortedByDescending { it.date }.take(20)
        r = b.table(r + 1, 1, listOf("Дата", "Категория", "Подкатегория", "Счёт", "Продавец / комментарий", "Сумма", "Валюта"),
            last.map { o ->
                val cat = i.byId[o.categoryId]; val root = cat?.parentId?.let { i.byId[it] }
                listOf<Any?>(i.serial(o.date), (root ?: cat)?.name ?: "", if (root != null) cat?.name ?: "" else "", accs[o.accountId]?.name ?: "",
                    o.comment.take(60), if (o.type == OpType.INCOME) o.amount else -o.amount, o.currency)
            }, mapOf(0 to DATE, 5 to "+#,##0.00;[Red]-#,##0.00"))
        return b
    }

    // ======================= Технические таблицы «Бюджеты» и «Регулярные» =======================

    val BUDGETS_HEADER = listOf("ID", "Бюджет", "Категория", "Поездка", "Период", "Лимит", "Валюта", "Потрачено", "Осталось", "Использовано", "Превышение", "Изменено")
    val RECURRING_HEADER = listOf("ID", "Название", "Тип", "Сумма", "Валюта", "Периодичность", "В месяц, осн. валюта", "Следующий платёж",
        "Счёт", "Категория", "Напоминание", "Изменено")

    fun budgetRows(i: Boards.Input): List<List<Any>> {
        val states = Budgets.states(i.budgets, i.ops, i.cats, i.trips, i.rates, i.base).associateBy { it.budget.id }
        return i.budgets.filter { !it.deleted }.map { bu ->
            val s = states[bu.id]
            listOf(bu.id, Budgets.title(bu, i.cats, i.trips), bu.categoryId?.let { i.byId[it]?.name } ?: "все расходы",
                bu.tripId?.let { t -> i.trips.firstOrNull { it.id == t }?.name } ?: "", if (bu.tripId != null) "поездка" else "месяц",
                bu.amount, bu.currency, Math.round((s?.spent ?: 0.0) * 100) / 100.0, Math.round(((s?.left) ?: bu.amount) * 100) / 100.0,
                s?.ratio ?: 0.0, if ((s?.left ?: 0.0) < 0) Math.round(-(s!!.left) * 100) / 100.0 else 0.0,
                SheetRows.msToSerial(bu.updatedAt, i.tz))
        }
    }

    fun recurringRows(i: Boards.Input): List<List<Any>> {
        val acc = i.accounts.associate { it.id to it.name }
        return i.recurring.filter { !it.deleted }.sortedBy { it.nextDate }.map { x ->
            listOf(x.id, x.name, SheetRows.typeName(x.type), x.amount, x.currency, Recurring.periodName(x.period),
                Math.round((Rates.convertLatest(i.rates, Recurring.perMonth(x), x.currency, i.base) ?: 0.0) * 100) / 100.0,
                SheetRows.msToSerial(x.nextDate, i.tz), acc[x.accountId] ?: "", i.byId[x.categoryId]?.name ?: "", if (x.remind) "да" else "",
                SheetRows.msToSerial(x.updatedAt, i.tz))
        }
    }

    /** Столбец Q листа «Операции» (добавлен в конец, приложение пересчитывает): категория верхнего уровня — для фильтра по категории */
    const val OPS_ROOT_HEADER = "Категория (верхний уровень)"
    /** Travel Engine 2.0: стабильная связь операции с путешествием (столбец R) */
    const val OPS_TRIP_HEADER = "ID поездки"
    fun rootOf(o: OperationEntity, i: Boards.Input): String = i.rootName(o.categoryId)

    /** Номер столбца → буквы A1 */
    fun colA1(c: Int): String { var n = c + 1; val sb = StringBuilder(); while (n > 0) { val m = (n - 1) % 26; sb.insert(0, ('A' + m)); n = (n - 1) / 26 }; return sb.toString() }

    /** Значения фильтров по умолчанию (только при первой раскладке; потом — выбор владельца) */
    fun defaultInputs(year: Int) = mapOf("dash" to listOf<Any>(year), "over" to listOf<Any>(year))
}
