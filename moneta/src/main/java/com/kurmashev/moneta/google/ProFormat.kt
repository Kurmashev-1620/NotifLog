package com.kurmashev.moneta.google

import com.kurmashev.moneta.google.Pro.ACCENT
import com.kurmashev.moneta.google.Pro.BG
import com.kurmashev.moneta.google.Pro.BG2
import com.kurmashev.moneta.google.Pro.BRAND
import com.kurmashev.moneta.google.Pro.EXPENSE
import com.kurmashev.moneta.google.Pro.HEAD
import com.kurmashev.moneta.google.Pro.HEAD_BG
import com.kurmashev.moneta.google.Pro.INCOME
import com.kurmashev.moneta.google.Pro.INPUT_BG
import com.kurmashev.moneta.google.Pro.LINE
import com.kurmashev.moneta.google.Pro.MUTED
import com.kurmashev.moneta.google.Pro.TEXT
import org.json.JSONArray
import org.json.JSONObject

/*
 * Запросы Google Sheets API для оформления ZENI Professional Light (ZENI-DESIGN.md §19).
 * Без сплошных чёрных и тёмных заливок; жёлтый — только акцент (линии разделов, ячейки фильтров); текст — тёмный.
 * Технические листы — строгие таблицы: белый фон, чередование строк, контрастный заголовок, закреплённая первая строка,
 * фильтр, денежные столбцы вправо с разделителями разрядов; без объединённых ячеек, карточек и графиков.
 * Применение повторяемо: перед перестройкой снимаются прежние чередования, условные форматы и графики; листы ищутся по id.
 */
object ProFormat {
    private const val FONT = "Roboto"
    private const val WARN = 0xB06000L
    const val MONEY = "#,##0.00;[Red]-#,##0.00"
    private const val DATE_TIME = "dd.mm.yyyy hh:mm"
    private const val DATE = "dd.mm.yyyy"

    private fun rgb(hex: Long) = JSONObject().put("red", ((hex shr 16) and 0xFF) / 255.0).put("green", ((hex shr 8) and 0xFF) / 255.0).put("blue", (hex and 0xFF) / 255.0)
    private fun range(s: Int, r0: Int, r1: Int?, c0: Int, c1: Int) = JSONObject().put("sheetId", s).put("startRowIndex", r0)
        .apply { r1?.let { put("endRowIndex", it) } }.put("startColumnIndex", c0).put("endColumnIndex", c1)
    private fun cols(s: Int, c0: Int, c1: Int) = JSONObject().put("sheetId", s).put("startColumnIndex", c0).put("endColumnIndex", c1)
    private fun body(s: Int, c0: Int, c1: Int) = JSONObject().put("sheetId", s).put("startRowIndex", 1).put("startColumnIndex", c0).put("endColumnIndex", c1)
    private fun whole(s: Int) = JSONObject().put("sheetId", s)
    private fun repeat(r: JSONObject, f: JSONObject, fields: String) = JSONObject().put("repeatCell", JSONObject().put("range", r)
        .put("cell", JSONObject().put("userEnteredFormat", f)).put("fields", fields))
    private fun text(r: JSONObject, size: Int? = null, bold: Boolean? = null, color: Long? = null, italic: Boolean? = null): JSONObject {
        val t = JSONObject(); val f = ArrayList<String>()
        size?.let { t.put("fontSize", it); f += "fontSize" }; bold?.let { t.put("bold", it); f += "bold" }
        italic?.let { t.put("italic", it); f += "italic" }; color?.let { t.put("foregroundColor", rgb(it)); f += "foregroundColor" }
        return repeat(r, JSONObject().put("textFormat", t), f.joinToString(",") { "userEnteredFormat.textFormat.$it" })
    }
    private fun bg(r: JSONObject, c: Long) = repeat(r, JSONObject().put("backgroundColor", rgb(c)), "userEnteredFormat.backgroundColor")
    private fun align(r: JSONObject, h: String) = repeat(r, JSONObject().put("horizontalAlignment", h), "userEnteredFormat.horizontalAlignment")
    private fun border(c: Long, style: String = "SOLID") = JSONObject().put("style", style).put("color", rgb(c))
    private fun borders(r: JSONObject, top: JSONObject? = null, bottom: JSONObject? = null, left: JSONObject? = null, right: JSONObject? = null) =
        JSONObject().put("updateBorders", JSONObject().put("range", r).apply {
            top?.let { put("top", it) }; bottom?.let { put("bottom", it) }; left?.let { put("left", it) }; right?.let { put("right", it) } })
    private fun numFmt(r: JSONObject, type: String, pattern: String) = repeat(r,
        JSONObject().put("numberFormat", JSONObject().put("type", type).put("pattern", pattern)), "userEnteredFormat.numberFormat")
    private fun dims(s: Int, dim: String, i0: Int, i1: Int, props: JSONObject, fields: String) = JSONObject().put("updateDimensionProperties", JSONObject()
        .put("range", JSONObject().put("sheetId", s).put("dimension", dim).put("startIndex", i0).put("endIndex", i1)).put("properties", props).put("fields", fields))
    private fun width(s: Int, c0: Int, c1: Int, px: Int) = dims(s, "COLUMNS", c0, c1, JSONObject().put("pixelSize", px), "pixelSize")
    private fun height(s: Int, r0: Int, r1: Int, px: Int) = dims(s, "ROWS", r0, r1, JSONObject().put("pixelSize", px), "pixelSize")
    private fun hideCol(s: Int, c: Int) = dims(s, "COLUMNS", c, c + 1, JSONObject().put("hiddenByUser", true), "hiddenByUser")
    private fun base(s: Int, wrap: String) = repeat(whole(s), JSONObject()
        .put("textFormat", JSONObject().put("fontFamily", FONT).put("fontSize", 10).put("foregroundColor", rgb(TEXT)).put("bold", false).put("italic", false))
        .put("verticalAlignment", "MIDDLE").put("wrapStrategy", wrap).put("backgroundColor", rgb(BG)), "userEnteredFormat")

    // ======================= Раскладка =======================

    /** Технический лист: столбцы, ширины, денежные/датовые столбцы, скрытые, закреплённые столбцы */
    data class Tech(val id: Int, val cols: Int, val widths: List<Pair<IntRange, Int>>, val money: List<IntRange> = emptyList(),
                    val dateTime: List<IntRange> = emptyList(), val date: List<IntRange> = emptyList(), val pct: List<IntRange> = emptyList(),
                    val int: List<IntRange> = emptyList(), val muted: List<IntRange> = emptyList(), val frozenCols: Int = 0,
                    val hidden: List<Int> = listOf(0), val banding: Boolean = true)

    val TECH = listOf(
        // Операции: ID Дата Тип Сумма Валюта Сумма_в_осн Курс Категория Счёт Комментарий Теги Источник Изменено Поездка ID_счёта ID_чека Категория_верх
        Tech(1, 18, listOf(1..1 to 140, 2..2 to 80, 3..3 to 110, 4..4 to 70, 5..5 to 120, 6..6 to 90, 7..8 to 170, 9..9 to 280, 10..10 to 150,
            11..11 to 110, 12..12 to 140, 13..13 to 150, 14..15 to 120, 16..16 to 190, 17..17 to 120),
            money = listOf(3..3, 5..5), dateTime = listOf(1..1, 12..12), muted = listOf(11..12, 14..17), frozenCols = 2),
        Tech(2, 11, listOf(1..1 to 140, 2..3 to 170, 4..4 to 110, 5..5 to 70, 6..6 to 110, 7..7 to 70, 8..8 to 260, 9..10 to 120),
            money = listOf(4..4, 6..6), dateTime = listOf(1..1), muted = listOf(9..10), frozenCols = 2),
        Tech(3, 12, listOf(1..1 to 200, 2..2 to 70, 3..5 to 140, 6..6 to 90, 7..7 to 90, 8..8 to 220, 9..9 to 80, 10..10 to 130, 11..11 to 90),
            money = listOf(3..5), muted = listOf(7..7), frozenCols = 2),
        Tech(4, 10, listOf(1..1 to 200, 2..2 to 80, 3..4 to 90, 5..5 to 170, 6..6 to 90, 7..8 to 130, 9..9 to 110),
            money = listOf(7..8), int = listOf(6..6), date = listOf(9..9), muted = listOf(3..4), frozenCols = 2),
        Tech(5, 9, listOf(1..1 to 140, 2..2 to 180, 3..3 to 110, 4..4 to 70, 5..5 to 80, 6..6 to 150, 7..7 to 280, 8..8 to 420),
            money = listOf(3..3), dateTime = listOf(1..1), frozenCols = 2),
        Tech(ReceiptTables.ITEMS_ID, 19, listOf(0..1 to 110, 2..2 to 90, 3..3 to 160, 4..4 to 110, 5..5 to 240, 6..6 to 80, 7..8 to 110, 9..9 to 60,
            10..11 to 150, 12..12 to 110, 13..13 to 140, 14..14 to 110, 15..15 to 90, 16..16 to 120, 17..18 to 110), money = listOf(7..8, 17..18), date = listOf(2..2), hidden = emptyList()),
        Tech(ReceiptTables.MERCHANTS_ID, 10, listOf(0..0 to 110, 1..1 to 200, 2..3 to 260, 4..5 to 80, 6..6 to 120, 7..7 to 60, 8..9 to 100),
            money = listOf(6..6), date = listOf(8..9), hidden = emptyList()),
        Tech(Boards.BUDGETS_ID, 12, listOf(1..1 to 220, 2..3 to 160, 4..4 to 90, 5..5 to 110, 6..6 to 70, 7..8 to 110, 9..9 to 100, 10..10 to 110, 11..11 to 140),
            money = listOf(5..5, 7..8, 10..10), pct = listOf(9..9), dateTime = listOf(11..11), frozenCols = 2),
        Tech(Boards.RECURRING_ID, 12, listOf(1..1 to 200, 2..2 to 80, 3..3 to 110, 4..4 to 70, 5..5 to 130, 6..6 to 140, 7..7 to 120, 8..9 to 160,
            10..10 to 100, 11..11 to 140), money = listOf(3..3, 6..6), date = listOf(7..7), dateTime = listOf(11..11), frozenCols = 2))

    /**
     * Привести таблицу к Professional Light: имя, порядок и видимость листов, переименование «Обзор» → «Финансовый обзор»,
     * оформление технических листов. Данные не трогаются; листы, которых нет в раскладке, остаются как есть.
     */
    fun layout(existing: List<SheetFormat.SheetInfo>, title: String): JSONArray {
        val r = ArrayList<JSONObject>()
        r += JSONObject().put("updateSpreadsheetProperties", JSONObject().put("properties", JSONObject().put("title", title)).put("fields", "title"))
        val have = existing.associateBy { it.id }
        existing.forEach { s ->
            s.bandings.forEach { r += JSONObject().put("deleteBanding", JSONObject().put("bandedRangeId", it)) }
            repeat(s.condRules) { r += JSONObject().put("deleteConditionalFormatRule", JSONObject().put("sheetId", s.id).put("index", 0)) }
            s.charts.forEach { r += JSONObject().put("deleteEmbeddedObject", JSONObject().put("objectId", it)) }
        }
        // объединения прежнего оформления снимаются ДО закрепления строк и столбцов: Google не закрепляет часть объединённой ячейки
        // (так падал перевод основной таблицы — на старом листе «Регулярные» были объединены B:C)
        existing.filter { e -> Pro.SHEETS.any { it.id == e.id } }.forEach { e -> r += JSONObject().put("unmergeCells", JSONObject().put("range", whole(e.id))) }
        Pro.SHEETS.forEachIndexed { index, d ->
            val tech = TECH.firstOrNull { it.id == d.id }
            val grid = JSONObject().put("hideGridlines", d.board).put("frozenRowCount", if (d.board || d.id == Pro.CALC_ID) 0 else 1)
                .put("frozenColumnCount", tech?.frozenCols ?: 0)
            val hidden = d.id == Pro.CALC_ID
            if (have[d.id] == null) {
                r += JSONObject().put("addSheet", JSONObject().put("properties", JSONObject().put("sheetId", d.id).put("title", d.title).put("index", index)
                    .put("hidden", hidden).put("gridProperties", JSONObject(grid.toString()).put("columnCount", d.cols).put("rowCount", 1000))))
            } else {
                r += JSONObject().put("updateSheetProperties", JSONObject()
                    .put("properties", JSONObject().put("sheetId", d.id).put("title", d.title).put("index", index).put("hidden", hidden).put("gridProperties", grid))
                    .put("fields", "title,index,hidden,gridProperties.hideGridlines,gridProperties.frozenRowCount,gridProperties.frozenColumnCount"))
                if (have.getValue(d.id).columns < d.cols) r += JSONObject().put("updateSheetProperties", JSONObject()
                    .put("properties", JSONObject().put("sheetId", d.id).put("gridProperties", JSONObject().put("columnCount", d.cols)))
                    .put("fields", "gridProperties.columnCount"))
            }
        }
        TECH.forEach { t -> r += technical(t) }
        r += base(Pro.CALC_ID, "CLIP")
        r += inputsValidation()
        return JSONArray(r)
    }

    /** Строгая таблица: заголовок, чередование строк, фильтр, форматы, ширины. Без объединений. */
    fun technical(t: Tech): List<JSONObject> {
        val s = t.id; val r = ArrayList<JSONObject>()
        r += JSONObject().put("unmergeCells", JSONObject().put("range", whole(s)))
        r += base(s, "CLIP")
        r += dims(s, "COLUMNS", 0, t.cols, JSONObject().put("hiddenByUser", false), "hiddenByUser")
        r += width(s, 0, t.cols, 110)
        t.widths.forEach { (c, px) -> r += width(s, c.first, c.last + 1, px) }
        t.hidden.forEach { r += hideCol(s, it) }
        val head = range(s, 0, 1, 0, t.cols)
        r += repeat(head, JSONObject().put("backgroundColor", rgb(HEAD_BG))
            .put("textFormat", JSONObject().put("fontFamily", FONT).put("fontSize", 11).put("bold", true).put("foregroundColor", rgb(HEAD)))
            .put("verticalAlignment", "MIDDLE").put("wrapStrategy", "WRAP"),
            "userEnteredFormat.backgroundColor,userEnteredFormat.textFormat,userEnteredFormat.verticalAlignment,userEnteredFormat.wrapStrategy")
        r += borders(head, bottom = border(LINE, "SOLID_MEDIUM"))
        r += height(s, 0, 1, 36)
        t.money.forEach { c -> r += numFmt(body(s, c.first, c.last + 1), "NUMBER", MONEY); r += align(body(s, c.first, c.last + 1), "RIGHT") }
        t.int.forEach { c -> r += numFmt(body(s, c.first, c.last + 1), "NUMBER", "#,##0"); r += align(body(s, c.first, c.last + 1), "RIGHT") }
        t.pct.forEach { c -> r += numFmt(body(s, c.first, c.last + 1), "PERCENT", "0%"); r += align(body(s, c.first, c.last + 1), "RIGHT") }
        t.dateTime.forEach { c -> r += numFmt(body(s, c.first, c.last + 1), "DATE_TIME", DATE_TIME) }
        t.date.forEach { c -> r += numFmt(body(s, c.first, c.last + 1), "DATE", DATE) }
        t.muted.forEach { c -> r += text(body(s, c.first, c.last + 1), color = MUTED) }
        if (t.banding) r += JSONObject().put("addBanding", JSONObject().put("bandedRange", JSONObject()
            .put("range", JSONObject().put("sheetId", s).put("startRowIndex", 0).put("startColumnIndex", 0).put("endColumnIndex", t.cols))
            .put("rowProperties", JSONObject().put("headerColor", rgb(HEAD_BG)).put("firstBandColor", rgb(BG)).put("secondBandColor", rgb(BG2)))))
        r += JSONObject().put("setBasicFilter", JSONObject().put("filter", JSONObject()
            .put("range", JSONObject().put("sheetId", s).put("startRowIndex", 0).put("startColumnIndex", 0).put("endColumnIndex", t.cols))))
        // доходы в «Операциях» — зелёным; минус расходов виден знаком в столбцах сумм
        if (s == 1) r += JSONObject().put("addConditionalFormatRule", JSONObject().put("index", 0).put("rule", JSONObject()
            .put("ranges", JSONArray(listOf(body(s, 2, 4), body(s, 5, 6))))
            .put("booleanRule", JSONObject()
                .put("condition", JSONObject().put("type", "CUSTOM_FORMULA").put("values", JSONArray(listOf(JSONObject().put("userEnteredValue", "=\$C2=\"Доход\"")))))
                .put("format", JSONObject().put("textFormat", JSONObject().put("foregroundColor", rgb(INCOME)))))))
        return r
    }

    /** Выпадающие списки фильтров дашборда (B6…H6) и обзора (B6…C6). Значения — с листа «Расчёты» и «Счета». */
    private fun inputsValidation(): List<JSONObject> {
        fun rule(s: Int, c: Int, cond: JSONObject) = JSONObject().put("setDataValidation", JSONObject()
            .put("range", range(s, Pro.DASH_INPUT_ROW, Pro.DASH_INPUT_ROW + 1, c, c + 1))
            .put("rule", JSONObject().put("condition", cond).put("strict", false).put("showCustomUi", true)))
        fun ref(a1: String) = JSONObject().put("type", "ONE_OF_RANGE").put("values", JSONArray(listOf(JSONObject().put("userEnteredValue", a1))))
        fun list(vararg v: String) = JSONObject().put("type", "ONE_OF_LIST").put("values", JSONArray(v.map { JSONObject().put("userEnteredValue", it) }))
        val k = "='${Pro.CALC}'!"
        val months = (listOf(Pro.ALL) + (1..12).map { it.toString() }).toTypedArray()
        val d = Boards.DASH_ID; val o = Boards.OVERVIEW_ID
        return listOf(
            rule(d, 1, ref("$k\$AN\$2:\$AN\$60")), rule(d, 2, list(*months)),
            rule(d, 3, JSONObject().put("type", "DATE_IS_VALID")), rule(d, 4, JSONObject().put("type", "DATE_IS_VALID")),
            rule(d, 5, ref("$k\$AM\$2:\$AM\$60")), rule(d, 6, ref("$k\$AO\$2:\$AO\$200")), rule(d, 7, ref("$k\$AL\$2:\$AL\$200")),
            rule(o, 1, ref("$k\$AN\$2:\$AN\$60")), rule(o, 2, list(*months)))
    }

    /** Тема: шрифт и цвета графиков по умолчанию */
    fun theme(): JSONArray {
        fun c(type: String, hex: Long) = JSONObject().put("colorType", type).put("color", JSONObject().put("rgbColor", rgb(hex)))
        return JSONArray(listOf(JSONObject().put("updateSpreadsheetProperties", JSONObject()
            .put("properties", JSONObject().put("spreadsheetTheme", JSONObject().put("primaryFontFamily", FONT)
                .put("themeColors", JSONArray(listOf(c("TEXT", TEXT), c("BACKGROUND", BG), c("ACCENT1", ACCENT), c("ACCENT2", INCOME),
                    c("ACCENT3", EXPENSE), c("ACCENT4", 0xF29900L), c("ACCENT5", 0x7B1FA2L), c("ACCENT6", 0x00838FL), c("LINK", ACCENT))))))
            .put("fields", "spreadsheetTheme"))))
    }

    // ======================= Пользовательские листы =======================

    /** Оформление и графики «Дашборда» или «Финансового обзора» — при каждой синхронизации. Строки фильтров не очищаются. */
    fun board(b: Board, oldCharts: List<Int>): JSONArray {
        val s = b.sheetId; val r = ArrayList<JSONObject>()
        oldCharts.forEach { r += JSONObject().put("deleteEmbeddedObject", JSONObject().put("objectId", it)) }
        r += JSONObject().put("unmergeCells", JSONObject().put("range", whole(s)))
        r += base(s, "OVERFLOW_CELL")
        r += borders(range(s, 0, maxOf(b.rows + 120, 200), 0, 26), top = JSONObject().put("style", "NONE"), bottom = JSONObject().put("style", "NONE"),
            left = JSONObject().put("style", "NONE"), right = JSONObject().put("style", "NONE"))
        r += height(s, 0, maxOf(b.rows + 120, 200), 22)
        r += width(s, 0, 26, 100)
        b.widths.forEach { (c, px) -> r += width(s, c, c + 1, px) }
        b.heights.forEach { (row, px) -> r += height(s, row, row + 1, px) }
        b.merges.forEach { a -> r += JSONObject().put("mergeCells", JSONObject().put("range", range(s, a.r0, a.r1, a.c0, a.c1)).put("mergeType", "MERGE_ALL")) }
        b.styles.forEach { st -> r += style(s, st) }
        b.formats.forEach { f -> r += numFmt(range(s, f.a.r0, f.a.r1, f.a.c0, f.a.c1), f.type, f.pattern) }
        // ячейки фильтров: светло-жёлтый фон, рамка фирменного цвета, тёмный жирный текст
        val inputCols = if (s == Boards.DASH_ID) 1 until 1 + Pro.DASH_INPUTS.size else 1 until 3
        b.inputRows.forEach { row ->
            val g = range(s, row, row + 1, inputCols.first, inputCols.last + 1)
            r += bg(g, INPUT_BG); r += text(g, size = 11, bold = true, color = HEAD)
            r += borders(g, top = border(BRAND), bottom = border(BRAND), left = border(BRAND), right = border(BRAND))
            r += height(s, row, row + 1, 30)
            if (s == Boards.DASH_ID) { r += numFmt(range(s, row, row + 1, 3, 5), "DATE", DATE); r += numFmt(range(s, row, row + 1, 1, 3), "NUMBER", "0") }
            else r += numFmt(range(s, row, row + 1, 1, 3), "NUMBER", "0")
        }
        b.charts.forEach { c -> r += chart(s, c) }
        return JSONArray(r)
    }

    /** Скрытый лист «Расчёты»: базовый вид и форматы чисел (для подписей графиков) */
    fun calc(b: Board): JSONArray {
        val r = ArrayList<JSONObject>()
        r += base(b.sheetId, "CLIP")
        r += text(range(b.sheetId, 0, 1, 0, 52), bold = true, color = HEAD)
        b.formats.forEach { f -> r += numFmt(range(b.sheetId, f.a.r0, f.a.r1, f.a.c0, f.a.c1), f.type, f.pattern) }
        return JSONArray(r)
    }

    private fun style(s: Int, x: Styled): List<JSONObject> {
        val g = range(s, x.a.r0, x.a.r1, x.a.c0, x.a.c1)
        return when (x.st) {
            St.TITLE -> listOf(text(g, size = 24, bold = true, color = HEAD))
            St.SUBTITLE -> listOf(text(g, size = 10, color = MUTED))
            // раздел: заголовок 14 pt и тонкая линия фирменного цвета
            St.SECTION -> listOf(text(g, size = 14, bold = true, color = HEAD), borders(g, bottom = border(BRAND, "SOLID_MEDIUM")))
            St.HEAD -> listOf(text(g, size = 11, bold = true, color = HEAD), bg(g, HEAD_BG), borders(g, bottom = border(LINE)))
            St.HEAD_R -> listOf(text(g, size = 11, bold = true, color = HEAD), bg(g, HEAD_BG), borders(g, bottom = border(LINE)), align(g, "RIGHT"))
            St.CARD -> listOf(
                repeat(g, JSONObject().put("backgroundColor", rgb(BG2)).put("padding", JSONObject().put("left", 12).put("right", 8)).put("horizontalAlignment", "LEFT"),
                    "userEnteredFormat.backgroundColor,userEnteredFormat.padding,userEnteredFormat.horizontalAlignment"),
                borders(g, top = border(LINE), bottom = border(LINE), left = border(LINE), right = border(LINE)))
            St.CARD_LABEL -> listOf(text(g, size = 10, color = MUTED), repeat(g, JSONObject().put("verticalAlignment", "BOTTOM"), "userEnteredFormat.verticalAlignment"))
            St.CARD_VALUE -> listOf(text(g, size = 20, bold = true, color = HEAD))
            St.CARD_SUB -> listOf(text(g, size = 10, color = MUTED), repeat(g, JSONObject().put("verticalAlignment", "TOP"), "userEnteredFormat.verticalAlignment"))
            St.TOTAL -> listOf(text(g, bold = true, color = HEAD), borders(g, top = border(LINE, "SOLID_MEDIUM")))
            St.POS -> listOf(text(g, color = INCOME))
            St.NEG -> listOf(text(g, color = EXPENSE))
            St.WARN -> listOf(text(g, color = WARN, bold = true))
            St.MUTED -> listOf(text(g, color = MUTED))
            St.NOTE -> listOf(text(g, size = 10, color = MUTED, italic = true))
            St.BOLD -> listOf(text(g, bold = true, color = HEAD))
        }
    }

    // ======================= Графики =======================

    private fun src(sheet: Int, r0: Int, r1: Int, c: Int) = JSONObject().put("sourceRange",
        JSONObject().put("sources", JSONArray(listOf(range(sheet, r0, r1, c, c + 1)))))

    /** Нативный график на светлом фоне: заголовок, подписи осей, легенда, без сглаживания (капитал не искажается) */
    fun chart(sheet: Int, c: ChartSpec): JSONObject {
        val from = c.sourceSheet ?: sheet
        val spec = JSONObject().put("fontName", FONT).put("backgroundColor", rgb(BG)).put("hiddenDimensionStrategy", "SKIP_HIDDEN_ROWS_AND_COLUMNS")
        if (c.title.isNotEmpty()) spec.put("title", c.title).put("titleTextFormat", JSONObject().put("foregroundColor", rgb(HEAD)).put("fontSize", 12).put("bold", true))
        if (c.kind == "PIE") {
            spec.put("pieChart", JSONObject().put("legendPosition", "RIGHT_LEGEND").put("pieHole", 0.5)
                .put("domain", src(from, c.r0, c.r1, c.domain)).put("series", src(from, c.r0, c.r1, c.series.first())))
        } else {
            val bar = c.kind == "BAR"
            val axisFmt = JSONObject().put("foregroundColor", rgb(MUTED)).put("fontSize", 10)
            val axes = listOf("BOTTOM_AXIS" to (if (bar) c.yTitle else c.xTitle), "LEFT_AXIS" to (if (bar) c.xTitle else c.yTitle)).map { (p, t) ->
                JSONObject().put("position", p).put("format", axisFmt).apply { if (t.isNotEmpty()) put("title", t) }
            }
            val series = c.series.mapIndexed { k, col ->
                JSONObject().put("series", src(from, c.r0, c.r1, col)).put("targetAxis", if (bar) "BOTTOM_AXIS" else "LEFT_AXIS")
                    .put("color", rgb(c.colors.getOrElse(k) { ACCENT }))
                    .apply {
                        if (c.kind == "LINE") put("lineStyle", JSONObject().put("width", 2))
                        if (c.dataLabels) put("dataLabel", JSONObject().put("type", "DATA").put("placement", "OUTSIDE_END")
                            .put("textFormat", JSONObject().put("fontSize", 9).put("foregroundColor", rgb(TEXT))))
                    }
            }
            val basic = JSONObject().put("chartType", c.kind)
                .put("legendPosition", if (c.legend && c.series.size > 1) "BOTTOM_LEGEND" else "NO_LEGEND")
                .put("axis", JSONArray(axes)).put("headerCount", 1)
                .put("domains", JSONArray(listOf(JSONObject().put("domain", src(from, c.r0, c.r1, c.domain)))))
                .put("series", JSONArray(series))
            if (c.stacked) basic.put("stackedType", "STACKED")
            if (c.kind == "LINE") basic.put("lineSmoothing", false)
            spec.put("basicChart", basic)
        }
        return JSONObject().put("addChart", JSONObject().put("chart", JSONObject().put("spec", spec)
            .put("border", JSONObject().put("color", rgb(LINE)))
            .put("position", JSONObject().put("overlayPosition", JSONObject()
                .put("anchorCell", JSONObject().put("sheetId", sheet).put("rowIndex", c.row).put("columnIndex", c.col))
                .put("widthPixels", c.width).put("heightPixels", c.height)))))
    }
}
