package com.kurmashev.moneta.google

import com.kurmashev.moneta.google.Boards.GRAY
import com.kurmashev.moneta.google.Boards.GREEN
import com.kurmashev.moneta.google.Boards.INK
import com.kurmashev.moneta.google.Boards.LINE
import com.kurmashev.moneta.google.Boards.MUTED
import com.kurmashev.moneta.google.Boards.RED
import com.kurmashev.moneta.google.Boards.SOFT
import org.json.JSONArray
import org.json.JSONObject

/*
 * Оформление Google Таблицы. Один стиль на всю таблицу — лаконичный:
 * сводки — белый фон без сетки, листы с данными — с тонкой сеткой; тёмный текст, серый для второстепенного, зелёный/красный только для доходов и минусов.
 *
 * Листы по порядку:
 *   Дашборд · Обзор — сводки (пересобираются целиком при каждой синхронизации)
 *   Операции · Переводы · Счета · Категории — данные, их можно править на компьютере
 *   Путешествия · Чеки · Бюджеты · Регулярные — подробности
 */
object SheetFormat {
    const val LAYOUT = 5            // версия раскладки: при изменении старые таблицы перестраиваются
    const val TITLE = "ZENI — мои финансы"
    private const val FONT = "Roboto"
    private const val WHITE = 0xFFFFFFL

    // Фирменные тёмные цвета ZENI для аналитических листов (Дашборд, Обзор, Бюджеты, Регулярные, Анализ).
    // Листы с данными остаются светлыми: их правят на компьютере, там важна читаемость сетки.
    const val D_BG = 0x000000L
    const val D_CARD = 0x121212L
    const val D_HI = 0x1C1C1CL
    const val D_TEXT = 0xFFFFFFL
    const val D_MUTED = 0x999999L
    const val D_LINE = 0x262626L
    const val D_GOLD = 0xFFC107L
    const val D_GREEN = 0x00D084L
    const val D_RED = 0xFF304FL
    const val D_WARN = 0xFFC857L
    /** Палитра аналитического листа: тёмная ZENI или Professional Light */
    class Pal(val bg: Long, val card: Long, val text: Long, val muted: Long, val line: Long, val accent: Long,
              val green: Long, val red: Long, val inputBg: Long, val inputText: Long, val light: Boolean)
    val DARK = Pal(D_BG, D_CARD, D_TEXT, D_MUTED, D_LINE, D_GOLD, D_GREEN, D_RED, D_GOLD, 0x000000L, false)
    val LIGHT = Pal(Pro.BG, Pro.BG2, Pro.TEXT, Pro.MUTED, Pro.LINE, Pro.BRAND, Pro.INCOME, Pro.EXPENSE, Pro.INPUT_BG, Pro.HEAD, true)

    /** Цвет графика на тёмном листе: светлые варианты вместо тёмных цветов светлой темы */
    private fun darkColor(c: Long) = when (c) { INK -> D_GOLD; GREEN -> D_GREEN; RED -> D_RED; Boards.AMBER -> D_WARN; GRAY -> D_MUTED; else -> c }

    /** Лист таблицы: id, название, сводка ли это, ширина в столбцах, закреплённых строк */
    data class SheetDef(val id: Int, val title: String, val board: Boolean, val cols: Int)

    val SHEETS = listOf(
        SheetDef(Boards.DASH_ID, SheetRows.DASH, true, 26),
        SheetDef(Boards.OVERVIEW_ID, Boards.OVERVIEW, true, 26),
        SheetDef(Analysis.ID, Analysis.TITLE, true, 28),
        SheetDef(1, SheetRows.OPS, false, 16),
        SheetDef(2, SheetRows.TRANSFERS, false, 11),
        SheetDef(3, SheetRows.ACCOUNTS, false, 12),
        SheetDef(4, SheetRows.CATEGORIES, false, 10),
        SheetDef(6, SheetRows.TRIPS, false, 14),
        SheetDef(5, SheetRows.RECEIPTS, false, 9),
        SheetDef(ReceiptTables.ITEMS_ID, ReceiptTables.ITEMS, false, 19),
        SheetDef(ReceiptTables.MERCHANTS_ID, ReceiptTables.MERCHANTS, false, 10),
        SheetDef(Boards.BUDGETS_ID, Boards.BUDGETS, true, 26),
        SheetDef(Boards.RECURRING_ID, Boards.RECURRING, true, 26)
    )

    /** Что уже есть в таблице: по каждому листу — оформление, которое надо снять перед перестройкой */
    data class SheetInfo(val id: Int, val title: String, val bandings: List<Int>, val condRules: Int, val charts: List<Int>, val columns: Int = 26)

    fun parseInfo(json: JSONObject?): List<SheetInfo> {
        val arr = json?.optJSONArray("sheets") ?: return emptyList()
        return (0 until arr.length()).map { k ->
            val s = arr.getJSONObject(k)
            val p = s.getJSONObject("properties")
            fun ids(name: String, key: String) = s.optJSONArray(name)?.let { a -> (0 until a.length()).map { a.getJSONObject(it).optInt(key) } } ?: emptyList()
            SheetInfo(p.optInt("sheetId"), p.optString("title"), ids("bandedRanges", "bandedRangeId"),
                s.optJSONArray("conditionalFormats")?.length() ?: 0, ids("charts", "chartId"),
                p.optJSONObject("gridProperties")?.optInt("columnCount", 26) ?: 26)
        }
    }

    // ======================= Кирпичики =======================

    private fun rgb(hex: Long) = JSONObject()
        .put("red", ((hex shr 16) and 0xFF) / 255.0)
        .put("green", ((hex shr 8) and 0xFF) / 255.0)
        .put("blue", (hex and 0xFF) / 255.0)

    private fun range(sheet: Int, r0: Int, r1: Int, c0: Int, c1: Int) = JSONObject()
        .put("sheetId", sheet).put("startRowIndex", r0).put("endRowIndex", r1)
        .put("startColumnIndex", c0).put("endColumnIndex", c1)

    private fun columns(sheet: Int, c0: Int, c1: Int) = JSONObject()
        .put("sheetId", sheet).put("startColumnIndex", c0).put("endColumnIndex", c1)

    private fun whole(sheet: Int) = JSONObject().put("sheetId", sheet)

    private fun repeat(r: JSONObject, format: JSONObject, fields: String) = JSONObject().put("repeatCell", JSONObject()
        .put("range", r).put("cell", JSONObject().put("userEnteredFormat", format)).put("fields", fields))

    private fun text(size: Int? = null, bold: Boolean? = null, color: Long? = null, italic: Boolean? = null) = JSONObject().apply {
        size?.let { put("fontSize", it) }; bold?.let { put("bold", it) }; italic?.let { put("italic", it) }
        color?.let { put("foregroundColor", rgb(it)) }
    }

    private fun textFields(size: Int? = null, bold: Boolean? = null, color: Long? = null, italic: Boolean? = null) =
        listOfNotNull(size?.let { "fontSize" }, bold?.let { "bold" }, color?.let { "foregroundColor" }, italic?.let { "italic" })
            .joinToString(",") { "userEnteredFormat.textFormat.$it" }

    private fun styleText(r: JSONObject, size: Int? = null, bold: Boolean? = null, color: Long? = null, italic: Boolean? = null) =
        repeat(r, JSONObject().put("textFormat", text(size, bold, color, italic)), textFields(size, bold, color, italic))

    private fun border(color: Long, style: String = "SOLID") = JSONObject().put("style", style).put("color", rgb(color))

    private fun borders(r: JSONObject, top: JSONObject? = null, bottom: JSONObject? = null, left: JSONObject? = null, right: JSONObject? = null) =
        JSONObject().put("updateBorders", JSONObject().put("range", r).apply {
            top?.let { put("top", it) }; bottom?.let { put("bottom", it) }
            left?.let { put("left", it) }; right?.let { put("right", it) }
        })

    private fun numFmt(r: JSONObject, type: String, pattern: String) = repeat(r,
        JSONObject().put("numberFormat", JSONObject().put("type", type).put("pattern", pattern)), "userEnteredFormat.numberFormat")

    private fun dims(sheet: Int, dim: String, i0: Int, i1: Int, props: JSONObject, fields: String) = JSONObject().put("updateDimensionProperties", JSONObject()
        .put("range", JSONObject().put("sheetId", sheet).put("dimension", dim).put("startIndex", i0).put("endIndex", i1))
        .put("properties", props).put("fields", fields))

    private fun width(sheet: Int, c0: Int, c1: Int, px: Int) = dims(sheet, "COLUMNS", c0, c1, JSONObject().put("pixelSize", px), "pixelSize")
    private fun height(sheet: Int, r0: Int, r1: Int, px: Int) = dims(sheet, "ROWS", r0, r1, JSONObject().put("pixelSize", px), "pixelSize")
    private fun hideCol(sheet: Int, c: Int) = dims(sheet, "COLUMNS", c, c + 1, JSONObject().put("hiddenByUser", true), "hiddenByUser")

    private fun paletteBase(sheet: Int, wrap: String, p: Pal) = repeat(whole(sheet), JSONObject()
        .put("textFormat", JSONObject().put("fontFamily", FONT).put("fontSize", if (p.light) 10 else 10).put("foregroundColor", rgb(p.text)))
        .put("verticalAlignment", "MIDDLE").put("wrapStrategy", wrap)
        .put("backgroundColor", rgb(p.bg)), "userEnteredFormat")

    /** Базовый вид тёмного аналитического листа: чёрный фон, белый текст */
    private fun darkBase(sheet: Int, wrap: String) = repeat(whole(sheet), JSONObject()
        .put("textFormat", JSONObject().put("fontFamily", FONT).put("fontSize", 10).put("foregroundColor", rgb(D_TEXT)))
        .put("verticalAlignment", "MIDDLE").put("wrapStrategy", wrap)
        .put("backgroundColor", rgb(D_BG)), "userEnteredFormat")

    /** Базовый вид всех ячеек листа (сбрасывает прежнее оформление) */
    private fun base(sheet: Int, wrap: String) = repeat(whole(sheet), JSONObject()
        .put("textFormat", JSONObject().put("fontFamily", FONT).put("fontSize", 10).put("foregroundColor", rgb(INK)))
        .put("verticalAlignment", "MIDDLE").put("wrapStrategy", wrap)
        .put("backgroundColor", rgb(WHITE)), "userEnteredFormat")

    // ======================= Перестройка таблицы (один раз на версию раскладки) =======================

    /**
     * Запросы, которые приводят таблицу к нынешней раскладке: имя, порядок листов, оформление листов с данными.
     * Данные не трогаются — до этого синхронизация уже забрала правки с компьютера.
     */
    fun layout(existing: List<SheetInfo>): JSONArray {
        val r = ArrayList<JSONObject>()
        r += JSONObject().put("updateSpreadsheetProperties", JSONObject()
            .put("properties", JSONObject().put("title", TITLE)).put("fields", "title"))
        val have = existing.associateBy { it.id }
        // снять старое: чередование строк, условное форматирование, графики
        existing.forEach { s ->
            s.bandings.forEach { r += JSONObject().put("deleteBanding", JSONObject().put("bandedRangeId", it)) }
            repeat(s.condRules) { r += JSONObject().put("deleteConditionalFormatRule", JSONObject().put("sheetId", s.id).put("index", 0)) }
            s.charts.forEach { r += JSONObject().put("deleteEmbeddedObject", JSONObject().put("objectId", it)) }
        }
        SHEETS.forEachIndexed { index, d ->
            // столбцы не закреплены: светлое оформление закрепляет их, а объединение ячеек поперёк границы закрепления
            // Google отклоняет («Нельзя объединять закреплённые и незакреплённые столбцы») при возврате к тёмному
            val grid = JSONObject().put("hideGridlines", d.board).put("frozenRowCount", if (d.board) 0 else 1).put("frozenColumnCount", 0)
            if (have[d.id] == null) {
                r += JSONObject().put("addSheet", JSONObject().put("properties", JSONObject()
                    .put("sheetId", d.id).put("title", d.title).put("index", index)
                    .put("gridProperties", JSONObject(grid.toString()).put("columnCount", d.cols).put("rowCount", 1000))))
            } else {
                r += JSONObject().put("updateSheetProperties", JSONObject()
                    .put("properties", JSONObject().put("sheetId", d.id).put("index", index).put("gridProperties", grid))
                    .put("fields", "index,tabColor,gridProperties.hideGridlines,gridProperties.frozenRowCount,gridProperties.frozenColumnCount"))
                if (have.getValue(d.id).columns < d.cols) r += JSONObject().put("updateSheetProperties", JSONObject()
                    .put("properties", JSONObject().put("sheetId", d.id).put("gridProperties", JSONObject().put("columnCount", d.cols)))
                    .put("fields", "gridProperties.columnCount"))
            }
        }
        // листы, которых в раскладке нет (например, добавленные пользователем), не трогаем
        r += dataSheets()
        return JSONArray(r)
    }

    /** Тема таблицы: шрифт и цвета графиков по умолчанию. Отдельным запросом — если Google её не примет, остальное не пострадает. */
    fun theme(): JSONArray {
        fun c(type: String, hex: Long) = JSONObject().put("colorType", type).put("color", JSONObject().put("rgbColor", rgb(hex)))
        return JSONArray(listOf(JSONObject().put("updateSpreadsheetProperties", JSONObject()
            .put("properties", JSONObject().put("spreadsheetTheme", JSONObject()
                .put("primaryFontFamily", FONT)
                .put("themeColors", JSONArray(listOf(
                    c("TEXT", INK), c("BACKGROUND", WHITE),
                    c("ACCENT1", INK), c("ACCENT2", GREEN), c("ACCENT3", RED),
                    c("ACCENT4", GRAY), c("ACCENT5", 0x2563EB), c("ACCENT6", 0xB45309),
                    c("LINK", 0x2563EB)
                )))))
            .put("fields", "spreadsheetTheme"))))
    }

    /** Заголовок листа с данными: серый фон, жирный, линия снизу */
    private fun dataHeader(sheet: Int, cols: Int): List<JSONObject> = listOf(
        repeat(range(sheet, 0, 1, 0, cols), JSONObject()
            .put("backgroundColor", rgb(SOFT))
            .put("textFormat", JSONObject().put("fontFamily", FONT).put("fontSize", 9).put("bold", true).put("foregroundColor", rgb(MUTED)))
            .put("verticalAlignment", "MIDDLE").put("wrapStrategy", "CLIP"),
            "userEnteredFormat.backgroundColor,userEnteredFormat.textFormat,userEnteredFormat.verticalAlignment,userEnteredFormat.wrapStrategy"),
        borders(range(sheet, 0, 1, 0, cols), bottom = border(LINE)),
        height(sheet, 0, 1, 30)
    )

    private const val MONEY = "#,##0.00;[Color9]-#,##0.00"
    private const val DATE_TIME = "dd.mm.yyyy hh:mm"

    private fun dataSheets(): List<JSONObject> {
        val r = ArrayList<JSONObject>()
        fun sheet(id: Int, cols: Int, widths: List<Pair<IntRange, Int>>) {
            r += base(id, "CLIP")
            r += dataHeader(id, cols)
            r += width(id, 0, cols, 110)
            widths.forEach { (c, px) -> r += width(id, c.first, c.last + 1, px) }
            r += hideCol(id, 0)
        }
        // Операции: ID Дата Тип Сумма Валюта Сумма_в_осн Курс Категория Счёт Комментарий Теги Источник Изменено Поездка
        sheet(1, 16, listOf(1..1 to 130, 2..2 to 80, 4..4 to 70, 6..6 to 90, 7..8 to 170, 9..9 to 260, 10..10 to 150, 12..12 to 130, 13..13 to 160, 14..15 to 120))
        r += styleText(columns(1, 14, 16), color = MUTED)
        r += numFmt(columns(1, 1, 2), "DATE_TIME", DATE_TIME)
        r += numFmt(columns(1, 12, 13), "DATE_TIME", DATE_TIME)
        r += numFmt(columns(1, 3, 4), "NUMBER", MONEY)
        r += numFmt(columns(1, 5, 6), "NUMBER", MONEY)
        r += numFmt(columns(1, 6, 7), "NUMBER", "0.######")
        r += styleText(columns(1, 11, 13), color = MUTED)
        // доходы — зелёным
        r += JSONObject().put("addConditionalFormatRule", JSONObject().put("index", 0).put("rule", JSONObject()
            .put("ranges", JSONArray(listOf(columns(1, 2, 4), columns(1, 5, 6))))
            .put("booleanRule", JSONObject()
                .put("condition", JSONObject().put("type", "CUSTOM_FORMULA")
                    .put("values", JSONArray(listOf(JSONObject().put("userEnteredValue", "=\$C1=\"Доход\"")))))
                .put("format", JSONObject().put("textFormat", JSONObject().put("foregroundColor", rgb(GREEN))))))
        )
        // Переводы
        sheet(2, 11, listOf(1..1 to 130, 2..3 to 170, 5..5 to 70, 7..7 to 70, 8..8 to 260, 9..10 to 120))
        r += styleText(columns(2, 9, 11), color = MUTED)
        r += numFmt(columns(2, 1, 2), "DATE_TIME", DATE_TIME)
        r += numFmt(columns(2, 4, 5), "NUMBER", MONEY)
        r += numFmt(columns(2, 6, 7), "NUMBER", MONEY)
        // Счета
        sheet(3, 12, listOf(1..1 to 200, 2..2 to 70, 3..5 to 140, 8..8 to 220, 9..9 to 80, 10..10 to 110, 11..11 to 90))
        r += numFmt(columns(3, 3, 6), "NUMBER", MONEY)
        r += styleText(columns(3, 7, 8), color = MUTED)
        // Категории
        sheet(4, 10, listOf(1..1 to 200, 2..2 to 80, 3..4 to 90, 5..5 to 170, 6..6 to 90, 7..8 to 130, 9..9 to 110))
        r += styleText(columns(4, 3, 5), color = MUTED)
        r += numFmt(columns(4, 6, 7), "NUMBER", "#,##0")
        r += numFmt(columns(4, 7, 9), "NUMBER", "#,##0")
        r += numFmt(columns(4, 9, 10), "DATE", "dd.mm.yyyy")
        // Чеки
        sheet(5, 9, listOf(1..1 to 130, 2..2 to 180, 4..4 to 70, 5..5 to 80, 6..6 to 150, 7..7 to 280, 8..8 to 420))
        // Позиции чеков и продавцы — только для просмотра, связи по ID
        sheet(ReceiptTables.ITEMS_ID, 19, listOf(0..1 to 110, 2..2 to 90, 3..3 to 160, 4..4 to 110, 5..5 to 240, 6..8 to 80, 9..9 to 60, 10..11 to 150, 12..12 to 110, 13..13 to 140, 14..14 to 110, 15..15 to 90, 16..16 to 120, 17..18 to 110))
        r += numFmt(columns(ReceiptTables.ITEMS_ID, 2, 3), "DATE", "dd.mm.yyyy")
        r += numFmt(columns(ReceiptTables.ITEMS_ID, 7, 9), "NUMBER", MONEY)
        r += numFmt(columns(ReceiptTables.ITEMS_ID, 17, 19), "NUMBER", MONEY)
        sheet(ReceiptTables.MERCHANTS_ID, 10, listOf(0..0 to 110, 1..1 to 200, 2..2 to 260, 3..3 to 260, 4..5 to 80, 6..6 to 120, 7..7 to 60, 8..9 to 100))
        r += numFmt(columns(ReceiptTables.MERCHANTS_ID, 6, 7), "NUMBER", "#,##0.00")
        r += numFmt(columns(ReceiptTables.MERCHANTS_ID, 8, 10), "DATE", "dd.mm.yyyy")
        r += numFmt(columns(5, 1, 2), "DATE_TIME", DATE_TIME)
        r += numFmt(columns(5, 3, 4), "NUMBER", MONEY)
        // Путешествия: оформление строк — при каждой записи (tripsFormat), здесь только ширины
        r += base(6, "CLIP")
        r += width(6, 0, 10, 110); r += width(6, 1, 2, 240)
        r += hideCol(6, 0)
        return r
    }

    /** Лист «Путешествия»: заголовки таблиц меняют место, поэтому оформляем при каждой записи */
    fun tripsFormat(t: TripSheet): JSONArray {
        val r = ArrayList<JSONObject>()
        r += base(6, "CLIP")
        r += numFmt(range(6, 1, 1 + (t.headRows.getOrNull(1) ?: 2000), 4, 6), "DATE", "dd.mm.yyyy")
        r += numFmt(range(6, 1, 2000, 7, 10), "NUMBER", "#,##0")
        t.headRows.forEach { row ->
            r += repeat(range(6, row, row + 1, 1, 10), JSONObject()
                .put("backgroundColor", rgb(SOFT))
                .put("textFormat", JSONObject().put("fontFamily", FONT).put("fontSize", 9).put("bold", true).put("foregroundColor", rgb(MUTED))),
                "userEnteredFormat.backgroundColor,userEnteredFormat.textFormat")
            r += borders(range(6, row, row + 1, 1, 10), bottom = border(LINE))
        }
        t.titleRows.forEach { row ->
            r += styleText(range(6, row, row + 1, 1, 2), size = 14, bold = true, color = INK)
            r += styleText(range(6, row, row + 1, 2, 3), size = 9, color = MUTED)
        }
        t.totalRows.forEach { row ->
            r += styleText(range(6, row, row + 1, 1, 6), bold = true)
            r += borders(range(6, row, row + 1, 1, 6), top = border(LINE))
        }
        return JSONArray(r)
    }

    // ======================= Листы-сводки =======================

    /** Оформление и графики листа-сводки. oldCharts — графики, которые сейчас на листе (их удаляем и рисуем заново). */
    fun board(b: Board, oldCharts: List<Int>): JSONArray {
        val s = b.sheetId
        val r = ArrayList<JSONObject>()
        oldCharts.forEach { r += JSONObject().put("deleteEmbeddedObject", JSONObject().put("objectId", it)) }
        r += JSONObject().put("unmergeCells", JSONObject().put("range", whole(s)))
        r += darkBase(s, "OVERFLOW_CELL")
        r += borders(range(s, 0, maxOf(b.rows, 1), 0, maxOf(b.cols, 1)),
            top = JSONObject().put("style", "NONE"), bottom = JSONObject().put("style", "NONE"),
            left = JSONObject().put("style", "NONE"), right = JSONObject().put("style", "NONE"))
        r += height(s, 0, maxOf(b.rows + 40, 200), 21)
        r += width(s, 0, 26, 100)
        r += dims(s, "COLUMNS", 0, 26, JSONObject().put("hiddenByUser", false), "hiddenByUser")
        b.hidden.forEach { c -> r += hideCol(s, c) }
        b.widths.forEach { (c, px) -> r += width(s, c, c + 1, px) }
        b.heights.forEach { (row, px) -> r += height(s, row, row + 1, px) }
        b.merges.forEach { a ->
            r += JSONObject().put("mergeCells", JSONObject().put("range", range(s, a.r0, a.r1, a.c0, a.c1)).put("mergeType", "MERGE_ALL"))
        }
        b.styles.forEach { st -> r += style(s, st) }
        b.formats.forEach { f -> r += numFmt(range(s, f.a.r0, f.a.r1, f.a.c0, f.a.c1), f.type, f.pattern) }
        b.charts.forEach { c -> r += chart(s, c) }
        return JSONArray(r)
    }

    private fun style(sheet: Int, x: Styled): List<JSONObject> {
        val g = range(sheet, x.a.r0, x.a.r1, x.a.c0, x.a.c1)
        return when (x.st) {
            St.TITLE -> listOf(styleText(g, size = 24, bold = true, color = D_TEXT))
            St.SUBTITLE -> listOf(styleText(g, size = 9, color = D_MUTED))
            // раздел: белый заголовок, тонкая жёлтая линия снизу
            St.SECTION -> listOf(styleText(g, size = 12, bold = true, color = D_TEXT), borders(g, bottom = border(D_GOLD)))
            St.HEAD -> listOf(styleText(g, size = 9, bold = true, color = D_MUTED), borders(g, bottom = border(D_LINE)))
            St.HEAD_R -> listOf(
                styleText(g, size = 9, bold = true, color = D_MUTED), borders(g, bottom = border(D_LINE)),
                repeat(g, JSONObject().put("horizontalAlignment", "RIGHT"), "userEnteredFormat.horizontalAlignment")
            )
            St.CARD -> listOf(
                repeat(g, JSONObject().put("backgroundColor", rgb(D_CARD)).put("padding", JSONObject().put("left", 12).put("right", 8))
                    .put("horizontalAlignment", "LEFT"),
                    "userEnteredFormat.backgroundColor,userEnteredFormat.padding,userEnteredFormat.horizontalAlignment"),
                borders(g, left = border(D_BG, "SOLID_THICK"), right = border(D_BG, "SOLID_THICK"))
            )
            St.CARD_LABEL -> listOf(styleText(g, size = 9, color = D_MUTED),
                repeat(g, JSONObject().put("verticalAlignment", "BOTTOM"), "userEnteredFormat.verticalAlignment"))
            St.CARD_VALUE -> listOf(styleText(g, size = 18, bold = true, color = D_TEXT))
            St.CARD_SUB -> listOf(styleText(g, size = 9, color = D_MUTED),
                repeat(g, JSONObject().put("verticalAlignment", "TOP"), "userEnteredFormat.verticalAlignment"))
            St.TOTAL -> listOf(styleText(g, bold = true, color = D_TEXT), borders(g, top = border(D_LINE)))
            St.POS -> listOf(styleText(g, color = D_GREEN))
            St.NEG -> listOf(styleText(g, color = D_RED))
            St.WARN -> listOf(styleText(g, color = D_WARN))
            St.MUTED -> listOf(styleText(g, color = D_MUTED))
            St.NOTE -> listOf(styleText(g, size = 9, color = D_MUTED, italic = true))
            St.BOLD -> listOf(styleText(g, bold = true))
        }
    }

    private fun src(sheet: Int, r0: Int, r1: Int, c: Int) = JSONObject().put("sourceRange",
        JSONObject().put("sources", JSONArray(listOf(range(sheet, r0, r1, c, c + 1)))))

    private fun chart(sheet: Int, c: ChartSpec): JSONObject = chart(sheet, DARK, c)

    private fun chart(sheet: Int, p: Pal, c: ChartSpec): JSONObject {
        if (p.light) return ProFormat.chart(sheet, c)
        val bar = c.kind == "BAR"
        val series = c.series.mapIndexed { k, col ->
            JSONObject().put("series", src(sheet, c.r0, c.r1, col))
                .put("targetAxis", if (bar) "BOTTOM_AXIS" else "LEFT_AXIS")
                .put("color", rgb(darkColor(c.colors.getOrElse(k) { INK })))
                .apply { if (c.kind == "LINE") put("lineStyle", JSONObject().put("width", 2)) }
        }
        val basic = JSONObject()
            .put("chartType", c.kind)
            // на тёмном фоне подпись легенды не перекрашивается — ряды называем в заголовке графика
            .put("legendPosition", "NO_LEGEND")
            .put("axis", JSONArray(listOf("BOTTOM_AXIS", "LEFT_AXIS").map { p ->
                JSONObject().put("position", p).put("format", JSONObject().put("foregroundColor", rgb(D_MUTED)).put("fontSize", 9))
            }))
            .put("headerCount", 1)
            .put("domains", JSONArray(listOf(JSONObject().put("domain", src(sheet, c.r0, c.r1, c.domain)))))
            .put("series", JSONArray(series))
        if (c.kind == "LINE") basic.put("lineSmoothing", true)
        val spec = JSONObject().put("basicChart", basic).put("fontName", FONT)
            .put("backgroundColor", rgb(D_CARD)).put("hiddenDimensionStrategy", "SHOW_ALL")
        if (c.title.isNotEmpty()) spec.put("title", c.title)
            .put("titleTextFormat", JSONObject().put("foregroundColor", rgb(D_TEXT)).put("fontSize", 11).put("bold", true))
        return JSONObject().put("addChart", JSONObject().put("chart", JSONObject()
            .put("spec", spec)
            .put("border", JSONObject().put("color", rgb(D_BG)))
            .put("position", JSONObject().put("overlayPosition", JSONObject()
                .put("anchorCell", JSONObject().put("sheetId", sheet).put("rowIndex", c.row).put("columnIndex", c.col))
                .put("widthPixels", c.width).put("heightPixels", c.height)))))
    }

    // ======================= Лист «Анализ» =======================

    /** Оформление, проверки ввода и графики листа «Анализ». Только при перестройке раскладки. */
    fun analysis(oldCharts: List<Int>, p: Pal = DARK): JSONArray {
        val s = Analysis.ID
        val r = ArrayList<JSONObject>()
        oldCharts.forEach { r += JSONObject().put("deleteEmbeddedObject", JSONObject().put("objectId", it)) }
        r += JSONObject().put("unmergeCells", JSONObject().put("range", whole(s)))
        r += paletteBase(s, "CLIP", p)
        r += height(s, 0, 600, 22)
        r += width(s, 0, 1, 24); r += width(s, 1, 2, 170); r += width(s, 2, 3, 150); r += width(s, 3, 4, 240)
        r += width(s, 4, 5, 110); r += width(s, 5, 6, 150); r += width(s, 6, 7, 130); r += width(s, 7, 8, 150); r += width(s, 8, 9, 110)
        r += width(s, 9, 12, 110); r += width(s, 12, 13, 24); r += width(s, 13, 26, 100)
        (24..27).forEach { r += hideCol(s, it) }                     // Y, Z, AA — служебные
        r += styleText(range(s, 1, 2, 1, 2), size = 24, bold = true, color = p.text); r += height(s, 1, 2, 44)
        r += styleText(range(s, 2, 3, 1, 4), size = 9, color = p.muted)
        // заголовки блоков — серые прописные, жёлтая линия
        listOf(range(s, 3, 4, 1, 4), range(s, 3, 4, 5, 7), range(s, 3, 4, 8, 12), range(s, 19, 20, 1, 3), range(s, 19, 20, 4, 6),
            range(s, 19, 20, 7, 9), range(s, 19, 20, 10, 12), range(s, 39, 40, 1, 8)).forEach { g ->
            r += styleText(g, size = 9, bold = true, color = p.muted); r += borders(g, bottom = border(p.accent))
        }
        // фильтры: подписи, жёлтые ячейки ввода с чёрным текстом, подсказки
        r += styleText(range(s, 4, 12, 1, 2), color = p.text)
        r += repeat(range(s, 4, 12, 2, 3), JSONObject().put("backgroundColor", rgb(p.inputBg))
            .put("textFormat", JSONObject().put("foregroundColor", rgb(p.inputText)).put("bold", true)),
            "userEnteredFormat.backgroundColor,userEnteredFormat.textFormat.foregroundColor,userEnteredFormat.textFormat.bold")
        r += borders(range(s, 4, 12, 2, 3), bottom = border(p.bg), top = border(p.bg))
        r += styleText(range(s, 4, 12, 3, 4), size = 9, color = p.muted)
        r += numFmt(range(s, 4, 5, 2, 3), "NUMBER", "0")
        r += numFmt(range(s, 6, 8, 2, 3), "DATE", "dd.mm.yyyy")
        fun rule(row: Int, cond: JSONObject) = JSONObject().put("setDataValidation", JSONObject()
            .put("range", range(s, row, row + 1, 2, 3)).put("rule", JSONObject().put("condition", cond).put("strict", false).put("showCustomUi", true)))
        fun list(vararg v: String) = JSONObject().put("type", "ONE_OF_LIST").put("values", JSONArray(v.map { JSONObject().put("userEnteredValue", it) }))
        fun ref(a1: String) = JSONObject().put("type", "ONE_OF_RANGE").put("values", JSONArray(listOf(JSONObject().put("userEnteredValue", a1))))
        r += rule(5, list(*(1..12).map { it.toString() }.toTypedArray()))
        r += rule(6, JSONObject().put("type", "DATE_IS_VALID"))
        r += rule(7, JSONObject().put("type", "DATE_IS_VALID"))
        r += rule(8, ref("=\$AA\$2:\$AA\$60"))
        r += rule(9, ref("='${SheetRows.ACCOUNTS}'!\$B\$2:\$B"))
        r += rule(10, ref("='${SheetRows.CATEGORIES}'!\$B\$2:\$B"))
        // показатели
        r += styleText(range(s, 4, 12, 5, 6), color = p.muted)
        r += styleText(range(s, 4, 10, 6, 7), size = 12, bold = true, color = p.text)
        r += numFmt(range(s, 4, 6, 6, 7), "NUMBER", "#,##0.00")
        r += numFmt(range(s, 6, 7, 6, 7), "NUMBER", "+#,##0.00;[Red]-#,##0.00;0")
        r += numFmt(range(s, 7, 8, 6, 7), "NUMBER", "0")
        r += numFmt(range(s, 8, 9, 6, 7), "NUMBER", "#,##0.00")
        r += numFmt(range(s, 9, 10, 6, 7), "PERCENT", "0%")
        r += styleText(range(s, 4, 5, 6, 7), size = 12, bold = true, color = p.green)
        r += styleText(range(s, 5, 6, 6, 7), size = 12, bold = true, color = p.red)
        // помесячно
        r += styleText(range(s, 4, 5, 8, 12), size = 9, bold = true, color = p.muted)
        r += numFmt(range(s, 5, 17, 9, 11), "NUMBER", "#,##0")
        r += numFmt(range(s, 5, 17, 11, 12), "NUMBER", "+#,##0;[Red]-#,##0;0")
        r += styleText(range(s, 5, 17, 9, 10), color = p.green)
        // группировки и список
        listOf(1, 4, 7, 10).forEach { c ->
            r += styleText(range(s, 20, 21, c, c + 2), size = 9, bold = true, color = p.muted)
            r += borders(range(s, 20, 21, c, c + 2), bottom = border(p.line))
            r += numFmt(range(s, 21, 37, c + 1, c + 2), "NUMBER", "#,##0")
        }
        r += styleText(range(s, 40, 41, 1, 8), size = 9, bold = true, color = p.muted)
        r += borders(range(s, 40, 41, 1, 8), bottom = border(p.line))
        r += numFmt(range(s, 41, 600, 1, 2), "DATE", "dd.mm.yyyy")
        r += numFmt(range(s, 41, 600, 5, 6), "NUMBER", "#,##0.00")
        // графики: помесячно и по категориям
        r += chart(s, p, ChartSpec("COLUMN", "Доходы (зелёный) и расходы (красный) по месяцам", 4, 17, 8, listOf(9, 10),
            listOf(GREEN, RED), 3, 13, 620, 300))
        r += chart(s, p, ChartSpec("BAR", "Расходы по категориям", 20, 36, 1, listOf(2), listOf(INK), 19, 13, 620, 380))
        return JSONArray(r)
    }
}
