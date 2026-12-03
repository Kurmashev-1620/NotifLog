package com.kurmashev.moneta.data

import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Выгрузка операций и переводов в CSV (для Excel, разделитель «;») и в настоящий .xlsx — без сторонних библиотек */
object Export {
    private val DF = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.US)

    fun opsTable(ops: List<OperationEntity>, cats: List<CategoryEntity>, accs: List<AccountEntity>, trips: List<TripEntity>, base: String): List<List<Any>> {
        val c = cats.associateBy { it.id }; val a = accs.associateBy { it.id }; val t = trips.associateBy { it.id }
        val head = listOf("Дата", "Тип", "Сумма", "Валюта", "Сумма в $base", "Категория", "Подкатегория", "Счёт", "Комментарий", "Источник", "Поездка")
        return listOf(head) + ops.sortedBy { it.date }.map { o ->
            val cat = c[o.categoryId]; val parent = cat?.parentId?.let { c[it] }
            listOf(DF.format(Date(o.date)), if (o.type == OpType.INCOME) "Доход" else "Расход", round2(o.amount), o.currency, round2(o.amountBase),
                parent?.name ?: cat?.name ?: "", if (parent != null) cat?.name ?: "" else "", a[o.accountId]?.name ?: "", o.comment,
                when (o.source) { Source.PUSH -> "Уведомление"; Source.RECEIPT -> "Чек"; Source.IMPORT -> "Импорт"; else -> "Вручную" },
                o.tripId?.let { t[it]?.name } ?: "")
        }
    }

    fun transfersTable(trs: List<TransferEntity>, accs: List<AccountEntity>): List<List<Any>> {
        val a = accs.associateBy { it.id }
        return listOf(listOf<Any>("Дата", "Со счёта", "Списано", "Валюта", "На счёт", "Зачислено", "Валюта", "Комментарий")) +
            trs.sortedBy { it.date }.map { x ->
                listOf(DF.format(Date(x.date)), a[x.fromAccountId]?.name ?: "", round2(x.fromAmount), a[x.fromAccountId]?.currency ?: "",
                    a[x.toAccountId]?.name ?: "", round2(x.toAmount), a[x.toAccountId]?.currency ?: "", x.comment)
            }
    }

    private fun round2(v: Double) = Math.round(v * 100) / 100.0

    fun csv(rows: List<List<Any>>): ByteArray {
        val sb = StringBuilder("﻿")   // BOM — Excel сразу видит кириллицу
        rows.forEach { r ->
            sb.append(r.joinToString(";") { v ->
                val s = if (v is Double) v.toString().replace('.', ',') else v.toString()
                if (s.any { it == ';' || it == '"' || it == '\n' }) "\"" + s.replace("\"", "\"\"") + "\"" else s
            }).append("\r\n")
        }
        return sb.toString().toByteArray(Charsets.UTF_8)
    }

    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
        .filter { it == '\t' || it == '\n' || it >= ' ' }

    private fun col(i: Int): String { var n = i + 1; val sb = StringBuilder(); while (n > 0) { val m = (n - 1) % 26; sb.insert(0, ('A' + m)); n = (n - 1) / 26 }; return sb.toString() }

    private fun sheetXml(rows: List<List<Any>>): String {
        val sb = StringBuilder("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?><worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetViews><sheetView workbookViewId="0"><pane ySplit="1" topLeftCell="A2" activePane="bottomLeft" state="frozen"/></sheetView></sheetViews><sheetData>""")
        rows.forEachIndexed { ri, r ->
            sb.append("<row r=\"${ri + 1}\">")
            r.forEachIndexed { ci, v ->
                val ref = "${col(ci)}${ri + 1}"
                val style = if (ri == 0) " s=\"1\"" else ""
                if (v is Number) sb.append("<c r=\"$ref\"$style><v>$v</v></c>")
                else sb.append("<c r=\"$ref\" t=\"inlineStr\"$style><is><t xml:space=\"preserve\">${esc(v.toString())}</t></is></c>")
            }
            sb.append("</row>")
        }
        return sb.append("</sheetData></worksheet>").toString()
    }

    /** Минимальная книга Excel: листы «Операции» и «Переводы», жирная шапка */
    fun xlsx(sheets: List<Pair<String, List<List<Any>>>>): ByteArray {
        val bo = ByteArrayOutputStream()
        ZipOutputStream(bo).use { z ->
            fun put(name: String, s: String) { z.putNextEntry(ZipEntry(name)); z.write(s.toByteArray(Charsets.UTF_8)); z.closeEntry() }
            put("[Content_Types].xml", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/><Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>""" +
                sheets.indices.joinToString("") { """<Override PartName="/xl/worksheets/sheet${it + 1}.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""" } + "</Types>")
            put("_rels/.rels", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>""")
            put("xl/workbook.xml", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets>""" +
                sheets.mapIndexed { i, s -> """<sheet name="${esc(s.first)}" sheetId="${i + 1}" r:id="rId${i + 1}"/>""" }.joinToString("") + "</sheets></workbook>")
            put("xl/_rels/workbook.xml.rels", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""" +
                sheets.indices.joinToString("") { """<Relationship Id="rId${it + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet${it + 1}.xml"/>""" } +
                """<Relationship Id="rId${sheets.size + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/></Relationships>""")
            put("xl/styles.xml", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><fonts count="2"><font><sz val="11"/><name val="Calibri"/></font><font><b/><sz val="11"/><name val="Calibri"/></font></fonts><fills count="2"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill></fills><borders count="1"><border/></borders><cellStyleXfs count="1"><xf/></cellStyleXfs><cellXfs count="2"><xf fontId="0"/><xf fontId="1" applyFont="1"/></cellXfs></styleSheet>""")
            sheets.forEachIndexed { i, s -> put("xl/worksheets/sheet${i + 1}.xml", sheetXml(s.second)) }
        }
        return bo.toByteArray()
    }
}
