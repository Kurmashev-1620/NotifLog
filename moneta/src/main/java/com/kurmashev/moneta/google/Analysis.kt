package com.kurmashev.moneta.google

/*
 * Лист «Анализ» (ТЗ «Design Modernization», раздел 7): фильтры формулами.
 * Владелец выбирает год, месяц или даты, валюту, счёт, категорию, продавца — показатели, таблицы и графики
 * пересчитываются самой Google Таблицей по листу «Операции». Приложение пишет этот лист только при перестройке
 * раскладки (и сохраняет выбранные фильтры), при обычной синхронизации его не трогает и ничего из него не читает:
 * формулы не превращаются в операции, технические листы не меняются.
 */
object Analysis {
    const val ID = 12
    const val TITLE = "Анализ"

    /** Ячейки фильтров (столбец C, строки 5…12) */
    val INPUTS = listOf(
        "Год" to "текущий год, например 2026",
        "Месяц" to "1–12; пусто — весь год",
        "С даты" to "если заданы даты — год и месяц не учитываются",
        "По дату" to "включительно",
        "Валюта" to "пусто — все, в основной валюте",
        "Счёт" to "название, как на листе «Счета»",
        "Категория" to "категория или подкатегория",
        "Продавец / комментарий" to "часть текста, например «magnum»"
    )
    const val IN_ROW = 4            // строка «Год» (0-based); значения — в столбце C (индекс 2)
    const val RANGE_INPUTS = "C5:C12"

    private const val O = "'${SheetRows.OPS}'!"
    private val B = "${O}B2:B"; private val C = "${O}C2:C"; private val D = "${O}D2:D"; private val E = "${O}E2:E"
    private val F = "${O}F2:F"; private val H = "${O}H2:H"; private val I = "${O}I2:I"; private val J = "${O}J2:J"

    // фильтры (кроме периода)
    private val REST = "(((\$C\$9=\"\")+($E=\$C\$9))>0)*(((\$C\$10=\"\")+($I=\$C\$10))>0)*" +
        "(((\$C\$11=\"\")+($H=\$C\$11))>0)*(((\$C\$12=\"\")+ISNUMBER(SEARCH(\$C\$12,$J)))>0)"
    /** Все условия: период [Z2, Z3) и остальные фильтры */
    val COND = "($B>=\$Z\$2)*($B<\$Z\$3)*$REST"
    /** Условия на выбранный год (для помесячного сравнения) */
    private val COND_YEAR = "($B<>\"\")*(YEAR($B)=\$C\$5)*$REST"
    /** Сумма: в основной валюте, а при выбранной валюте — в ней */
    private val AMT = "IF(\$C\$9=\"\",$F,$D)"

    private fun sum(cond: String, type: String) = "=ARRAYFORMULA(SUMPRODUCT($cond*($C=\"$type\")*$AMT))"

    private fun group(col: String, type: String, empty: String) =
        "=IFERROR(ARRAYFORMULA(QUERY({FILTER($col,($COND*($C=\"$type\"))>0),FILTER($AMT,($COND*($C=\"$type\"))>0)}," +
            "\"select Col1, sum(Col2) where Col1 <> '' group by Col1 order by sum(Col2) desc limit 15 label sum(Col2) ''\",0)),\"$empty\")"

    /**
     * Значения листа: подписи, формулы, вспомогательные ячейки. Пары (адрес A1 → значение); пишется с USER_ENTERED.
     * keep — значения фильтров, которые владелец уже выбрал (сохраняются при перестройке).
     */
    fun cells(base: String, year: Int, keep: List<Any?>): List<Pair<String, List<List<Any>>>> {
        val out = ArrayList<Pair<String, List<List<Any>>>>()
        out += "B2" to listOf(listOf<Any>("Анализ"), listOf<Any>("Выберите фильтры в жёлтых ячейках — всё пересчитается само. Лист не влияет на данные приложения."))
        out += "B4" to listOf(listOf<Any>("ФИЛЬТРЫ"))
        out += "B5" to INPUTS.mapIndexed { k, (label, hint) ->
            val v = keep.getOrNull(k)?.takeIf { it.toString().isNotBlank() } ?: if (k == 0) year else ""
            listOf(label, v, hint)
        }
        // период: начало и конец (не включая) — скрытые ячейки
        out += "Y2" to listOf(
            listOf<Any>("с", "=IF(C7<>\"\",C7,DATE(C5,IF(C6=\"\",1,C6),1))"),
            listOf<Any>("до", "=IF(C8<>\"\",C8+1,IF(C6=\"\",DATE(C5+1,1,1),EDATE(DATE(C5,C6,1),1)))")
        )
        // список валют для выпадающего списка фильтра
        out += "AA1" to listOf(listOf<Any>("валюты"), listOf<Any>("=IFERROR(SORT(UNIQUE(FILTER($E,$E<>\"\"))),\"\")"))
        // показатели
        out += "F4" to listOf(listOf<Any>("ПОКАЗАТЕЛИ"))
        out += "F5" to listOf(
            listOf<Any>("Доходы", sum(COND, "Доход")),
            listOf<Any>("Расходы", sum(COND, "Расход")),
            listOf<Any>("Чистый поток", "=G5-G6"),
            listOf<Any>("Операций", "=ARRAYFORMULA(SUMPRODUCT($COND*($B<>\"\")))"),
            listOf<Any>("Расход в день", "=IFERROR(G6/MAX(1,MIN(Z3,TODAY()+1)-Z2),0)"),
            listOf<Any>("Норма сбережений", "=IF(G5>0,G7/G5,\"—\")"),
            listOf<Any>("Валюта сумм", "=IF(C9=\"\",\"$base\",C9)"),
            listOf<Any>("Период", "=TEXT(Z2,\"dd.mm.yyyy\")&\" — \"&TEXT(Z3-1,\"dd.mm.yyyy\")")
        )
        // помесячно за выбранный год
        out += "I4" to listOf(listOf<Any>("ПО МЕСЯЦАМ"))
        out += "I5" to listOf(listOf<Any>("Месяц", "Доходы", "Расходы", "Поток")) + MONTHS.mapIndexed { k, m ->
            val row = 6 + k
            listOf<Any>(m,
                "=ARRAYFORMULA(SUMPRODUCT($COND_YEAR*(MONTH($B)=${k + 1})*($C=\"Доход\")*$AMT))",
                "=ARRAYFORMULA(SUMPRODUCT($COND_YEAR*(MONTH($B)=${k + 1})*($C=\"Расход\")*$AMT))",
                "=J$row-K$row")
        }
        // группировки
        out += "B20" to listOf(listOf<Any>("РАСХОДЫ ПО КАТЕГОРИЯМ"))
        out += "B21" to listOf(listOf<Any>("Категория", "Сумма"), listOf<Any>(group(H, "Расход", "Нет расходов")))
        out += "E20" to listOf(listOf<Any>("ДОХОДЫ ПО ИСТОЧНИКАМ"))
        out += "E21" to listOf(listOf<Any>("Источник", "Сумма"), listOf<Any>(group(H, "Доход", "Нет доходов")))
        out += "H20" to listOf(listOf<Any>("РАСХОДЫ ПО СЧЕТАМ"))
        out += "H21" to listOf(listOf<Any>("Счёт", "Сумма"), listOf<Any>(group(I, "Расход", "Нет расходов")))
        out += "K20" to listOf(listOf<Any>("ПРОДАВЦЫ И КОММЕНТАРИИ"))
        out += "K21" to listOf(listOf<Any>("Продавец", "Сумма"), listOf<Any>(group(J, "Расход", "Нет расходов")))
        // операции по фильтру
        out += "B40" to listOf(listOf<Any>("ОПЕРАЦИИ ПО ФИЛЬТРУ"))
        out += "B41" to listOf(
            listOf<Any>("Дата", "Тип", "Категория", "Счёт", "Сумма", "Валюта", "Комментарий"),
            listOf<Any>("=IFERROR(ARRAY_CONSTRAIN(SORT(FILTER({$B,$C,$H,$I,$D,$E,$J},$COND>0),1,FALSE),500,7),\"Нет операций\")")
        )
        return out
    }

    /**
     * Формулы пишутся с USER_ENTERED, а Google разбирает их по языку таблицы: в ru_RU и других локалях с десятичной
     * запятой разделитель аргументов — «;», столбцов в массиве {…} — «\\». Проверено на таблице с ru_RU:
     * формулы с запятыми дают #ERROR!. Строки в кавычках не трогаются.
     */
    fun localize(f: String, commaDecimal: Boolean): String {
        if (!commaDecimal || !f.startsWith("=")) return f
        val out = StringBuilder(); val stack = ArrayList<Char>(); var quoted = false
        for (ch in f) {
            if (ch == '"') { quoted = !quoted; out.append(ch); continue }
            if (quoted) { out.append(ch); continue }
            when (ch) {
                '(', '{' -> stack.add(ch)
                ')', '}' -> if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex)
            }
            if (ch == ',') out.append(if (stack.lastOrNull() == '{') '\\' else ';') else out.append(ch)
        }
        return out.toString()
    }

    /** Десятичная запятая в локали таблицы (ru_RU, de_DE…) */
    fun commaDecimal(locale: String): Boolean =
        java.text.DecimalFormatSymbols(java.util.Locale.forLanguageTag(locale.replace('_', '-'))).decimalSeparator == ','

    fun cellsFor(base: String, year: Int, keep: List<Any?>, locale: String): List<Pair<String, List<List<Any>>>> {
        val comma = commaDecimal(locale)
        return cells(base, year, keep).map { (a, rows) -> a to rows.map { r -> r.map { v -> if (v is String) localize(v, comma) else v } } }
    }

    val MONTHS = listOf("Январь", "Февраль", "Март", "Апрель", "Май", "Июнь", "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь")
}
