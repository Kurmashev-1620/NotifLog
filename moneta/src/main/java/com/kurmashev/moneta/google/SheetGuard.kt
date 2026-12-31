package com.kurmashev.moneta.google

import com.kurmashev.moneta.data.OpType
import com.kurmashev.moneta.data.OperationEntity
import com.kurmashev.moneta.data.newId
import java.security.MessageDigest
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.TimeZone

/*
 * Что можно принять из Google Таблицы, а когда остановиться и спросить владельца (аудит синхронизации 31.12.2026).
 *
 * Правило: если таблица выглядит неправильно или неоднозначно, синхронизация останавливается ДО любых изменений —
 * и на телефоне, и в таблице. Владелец видит, что не так, и либо исправляет таблицу, либо выбирает сторону
 * (GoogleScreen). Решение действует только для той же самой проблемы (отпечаток sig) и один раз.
 * Обычная работа не меняется: удалили несколько строк — удалятся и операции, новые и исправленные строки принимаются.
 * Чистая логика без Android и сети — тесты SheetGuardTest.
 */
object SheetGuard {

    enum class Kind { HEADER, BASE, ROWS, TRANSFERS, DUPLICATE, CONFLICT, MISSING, MASS_EDIT }
    enum class Side { TABLE, PHONE }

    /** canTable — можно ли «Взять из таблицы»; иначе только исправить таблицу или оставить как на телефоне */
    data class Problem(val kind: Kind, val message: String, val sig: String, val canTable: Boolean) {
        fun decision(side: Side) = "$kind:$sig:$side"
        /** Решение владельца для этой самой проблемы; null — ещё не решал */
        fun decided(decisions: Set<String>): Side? =
            Side.values().firstOrNull { (it == Side.PHONE || canTable) && decision(it) in decisions }
    }

    private fun sig(parts: Iterable<String>): String = MessageDigest.getInstance("SHA-1")
        .digest(parts.joinToString("\u001E").toByteArray()).joinToString("") { "%02x".format(it) }.take(16)

    private fun cell(r: List<Any?>, i: Int) = SheetRows.str(r.getOrNull(i))
    private fun blank(r: List<Any?>) = r.all { SheetRows.str(it).isEmpty() }

    // ======================= Заголовки и названия листов =======================

    enum class Header { OK, EMPTY, SHIFTED, NONE }

    /**
     * Строка заголовков на месте? keys — столбцы, по которым читаются данные. SHIFTED — нужный заголовок стоит в другом
     * столбце (столбец вставили, удалили или передвинули), NONE — в первой строке не заголовки.
     * Переименованный владельцем отдельный заголовок не мешает.
     */
    fun header(row: List<Any?>?, expected: List<String>, keys: List<Int>): Header {
        if (row == null || blank(row)) return Header.EMPTY
        val have = row.map { SheetRows.str(it) }
        val wrong = keys.filter { have.getOrNull(it) != expected[it] }
        return when {
            wrong.any { expected[it] in have } -> Header.SHIFTED
            (keys.size - wrong.size) * 2 >= keys.size -> Header.OK
            else -> Header.NONE
        }
    }

    val OPS_KEYS = listOf(0, 1, 2, 3, 4, 7, 8)
    val TRANSFER_KEYS = listOf(0, 1, 2, 3, 4)
    val ACCOUNT_KEYS = listOf(0, 1, 2, 3)
    val CATEGORY_KEYS = listOf(0, 1, 2, 5)

    fun headerProblem(sheet: String, row: List<Any?>?) = Problem(Kind.HEADER,
        "В листе «$sheet» сдвинуты столбцы или нет строки заголовков. ZENI ничего не изменил ни на телефоне, ни в таблице. " +
            "Верните столбцы как были (в таблице: Файл → История версий) и синхронизируйте ещё раз. " +
            "Или запишите таблицу заново с телефона — перед этим на Диске сохранится её копия.",
        sig(listOf(sheet) + row.orEmpty().map { SheetRows.str(it) }), canTable = false)

    /** Валюта, в которой таблица ведёт «Сумма в …» (столбец F «Операций»); null — не понять */
    fun headerBase(header: List<Any?>?): String? =
        Regex("Сумма в ([A-Z]{3})").matchEntire(cell(header.orEmpty(), 5))?.groupValues?.get(1)

    /**
     * Технические листы, которые переименовали: чтение и формулы сводок идут по названию, поэтому название возвращается.
     * second — ошибка, если нужное название занял другой лист (сам ZENI не решает, какой из них настоящий).
     */
    fun renames(sheets: List<SheetFormat.SheetInfo>): Pair<List<Pair<Int, String>>, String?> {
        val out = ArrayList<Pair<Int, String>>()
        for (d in TECH_SHEETS) {
            val s = sheets.firstOrNull { it.id == d.first } ?: continue
            if (s.title == d.second) continue
            if (sheets.any { it.title.equals(d.second, true) && it.id != s.id }) return emptyList<Pair<Int, String>>() to
                "Лист «${d.second}» переименован в «${s.title}», а его название занял другой лист. Переименуйте или удалите " +
                "лишний лист «${d.second}» и синхронизируйте ещё раз. ZENI ничего не изменил."
            out += d
        }
        return out to null
    }

    private val TECH_SHEETS = listOf(1 to SheetRows.OPS, 2 to SheetRows.TRANSFERS, 3 to SheetRows.ACCOUNTS, 4 to SheetRows.CATEGORIES,
        5 to SheetRows.RECEIPTS, 6 to SheetRows.TRIPS, ReceiptTables.ITEMS_ID to ReceiptTables.ITEMS)

    // ======================= Даты =======================

    private val RU = Regex("(\\d{1,2})\\.(\\d{1,2})\\.(\\d{4})(?:[ ,]+(\\d{1,2}):(\\d{2})(?::(\\d{2}))?)?")
    private val ISO = Regex("(\\d{4})-(\\d{1,2})-(\\d{1,2})(?:[T ](\\d{1,2}):(\\d{2})(?::(\\d{2})(?:\\.\\d+)?)?)?\\s*(Z|[+-]\\d{2}:?\\d{2})?")

    /** Дата ячейки: число таблицы или текст «30.12.2026», «30.12.2026 14:30», «2026-12-30T14:30:00Z»; null — не понять */
    fun date(v: Any?, tz: TimeZone): Long? {
        SheetRows.num(v)?.let { n -> return if (n >= 20_000 && n < 80_000) SheetRows.serialToMs(n, tz) else null }   // 1954–2119
        val s = SheetRows.str(v)
        fun make(y: String, m: String, d: String, h: String, min: String, sec: String, zone: String): Long? = try {
            val t = LocalDateTime.of(y.toInt(), m.toInt(), d.toInt(), h.toIntOrNull() ?: 0, min.toIntOrNull() ?: 0, sec.toIntOrNull() ?: 0)
            if (t.year !in 1955..2118) null
            else if (zone.isEmpty()) t.atZone(tz.toZoneId()).toInstant().toEpochMilli()
            else t.toInstant(ZoneOffset.of(zone)).toEpochMilli()
        } catch (_: java.time.DateTimeException) { null }
        RU.matchEntire(s)?.groupValues?.let { g -> return make(g[3], g[2], g[1], g[4], g[5], g[6], "") }
        ISO.matchEntire(s)?.groupValues?.let { g -> return make(g[1], g[2], g[3], g[4], g[5], g[6], g[7]) }
        return null
    }

    /**
     * В каком часовом поясе таблица записана: даты одних и тех же операций в таблице (местное время) и на телефоне
     * (момент времени). null — не определить. Сначала проверяется нынешний пояс телефона.
     */
    fun zoneOf(pairs: List<Pair<Double, Long>>, current: TimeZone): TimeZone? {
        if (pairs.isEmpty()) return null
        val sample = if (pairs.size <= 200) pairs else pairs.indices.step(pairs.size / 200).map { pairs[it] }
        val want = sample.map { (serial, ms) -> Math.round((serial - 25569.0) * 86_400_000L) - ms to ms }
        fun score(tz: TimeZone) = want.count { (off, ms) -> Math.abs(tz.getOffset(ms) - off) < 1000 }
        if (score(current) * 5 >= want.size * 4) return current
        val best = TimeZone.getAvailableIDs().map { TimeZone.getTimeZone(it) }.maxByOrNull { score(it) } ?: return null
        return best.takeIf { score(it) * 5 >= want.size * 4 }
    }

    // ======================= Операции =======================

    /** Строка листа, которую принимаем: новая (existing = null) или правка существующей операции */
    data class Take(val row: Int, val cells: List<Any?>, val id: String, val existing: OperationEntity?, val date: Long,
                    val amount: Double, val type: String, val copy: Boolean)

    /**
     * problem — остановиться и показать владельцу, остальное тогда не применять.
     * newIds — ID, выданные строкам без ID: сохраняются до успешной записи таблицы, чтобы повторная попытка
     * после обрыва узнала те же строки, а не записала трату второй раз.
     */
    data class OpsPlan(val problem: Problem?, val take: List<Take> = emptyList(), val delete: List<String> = emptyList(),
                       val newIds: Map<String, String> = emptyMap(), val baseDiffers: Boolean = false,
                       val used: List<Pair<Problem, Side>> = emptyList())

    data class OpsInput(
        /** весь лист A1:R вместе с заголовком */
        val rows: List<List<Any?>>,
        val hashes: Map<String, String>, val local: Map<String, OperationEntity>, val gone: Set<String>,
        /** операция телефона строкой листа — в поясе, в котором записана таблица */
        val localRow: (OperationEntity) -> List<Any?>,
        val base: String, val sheetTz: TimeZone, val now: TimeZone,
        val decisions: Set<String> = emptySet(), val newIds: Map<String, String> = emptyMap(),
        /** прошлая запись таблицы оборвалась: отсутствие строк тогда ничего не значит */
        val interrupted: Boolean = false,
        val lastSync: Long = Long.MAX_VALUE, val width: Int = 12)

    /** Сколько строк можно удалить в таблице без вопроса: 5 или 5 %, но не больше 50; пропажа всех операций — всегда вопрос */
    fun tooManyMissing(missing: Int, known: Int): Boolean =
        missing > (known / 20).coerceIn(5, 50) || (known >= 3 && missing >= known)

    /** Правки сразу многих строк (например, отсортировали один столбец, и строки перемешались) — тоже вопрос */
    fun tooManyEdits(edits: Int, known: Int): Boolean = edits > maxOf(50, known / 5)

    private class Row(val n: Int, val cells: List<Any?>, val id: String, val hash: String)

    fun planOps(x: OpsInput): OpsPlan {
        val used = ArrayList<Pair<Problem, Side>>()
        val known = x.hashes.keys.filter { it in x.local }
        val head = x.rows.firstOrNull()
        val headState = header(head, SheetRows.opsHeader(x.base), OPS_KEYS)
        val first = if (headState == Header.NONE && x.interrupted) 0 else 1   // лист был очищен, строку дописали в самый верх
        val rows = x.rows.withIndex().drop(first).filter { !blank(it.value) }
            .map { (i, r) -> Row(i + 1, r, cell(r, 0), SheetRows.hash(r, x.width)) }
        if (headState == Header.SHIFTED || (headState == Header.NONE && !x.interrupted) ||
            (headState == Header.EMPTY && rows.isNotEmpty() && !x.interrupted)) {
            val p = headerProblem(SheetRows.OPS, head)
            if (p.decided(x.decisions) == null) return OpsPlan(p)
            return OpsPlan(null, used = listOf(p to Side.PHONE))       // лист не читаем — телефон перезапишет его целиком
        }

        // повтор ID: строку скопировали вместе с ID. Прежняя строка — та, что не менялась; копии — новые операции
        val ambiguous = ArrayList<Row>(); val copies = HashSet<Row>(); val single = ArrayList<Row>()
        rows.groupBy { it.id }.forEach { (id, g) ->
            if (id.isEmpty() || g.size == 1 || id in x.gone) { single += g; return@forEach }
            val last = x.hashes[id]
            val same = g.filter { it.hash == last }
            if (same.size == 1 && id in x.local) { single += same; copies += g - same[0]; single += g - same[0] }
            else if (last != null && id !in x.local) Unit              // операция удалена на телефоне
            else ambiguous += g
        }
        if (ambiguous.isNotEmpty()) {
            val g = ambiguous.groupBy { it.id }.values.first()
            val p = Problem(Kind.DUPLICATE, "В «Операциях» повторяется один и тот же ID: строки ${g.joinToString(", ") { it.n.toString() }}. " +
                "Непонятно, где копия. У новой траты сотрите ID в столбце A (и поменяйте сумму или дату), лишнюю строку удалите. " +
                "ZENI пока ничего не изменил. «Как на телефоне» — оставить одну операцию, как она записана в приложении.",
                sig(ambiguous.map { it.hash }), false)
            when (p.decided(x.decisions)) { null -> return OpsPlan(p); else -> used += p to Side.PHONE }
        }

        val take = ArrayList<Take>(); val bad = ArrayList<Pair<Row, String>>()
        val newIds = LinkedHashMap<String, String>(); val times = HashMap<String, Int>()
        for (r in single.sortedBy { it.n }) {
            val copy = r in copies
            val existing = if (copy) null else x.local[r.id]
            if (!copy && SheetRows.skipOpRow(r.id, x.gone, x.hashes[r.id], r.hash, existing != null)) continue
            if ((1 until maxOf(x.width, r.cells.size)).all { it == 12 || cell(r.cells, it).isEmpty() } && existing == null) continue   // пустая строка с остатком ID
            if (existing != null && r.hash == SheetRows.hash(x.localRow(existing), x.width)) continue    // правка уже принята
            var id = r.id
            if (id.isEmpty() || copy) {
                val n = times.merge(r.hash, 1, Int::plus)
                val key = "${r.hash}#$n"
                id = x.newIds[key] ?: newId()
                newIds[key] = id
                if (id in x.local || id in x.gone) continue            // записана прошлой, оборвавшейся попыткой
            }
            // строку писал сам ZENI (есть ID счёта) — время в поясе таблицы; дописанная вручную — по часам телефона
            val fromZeni = existing != null || (r.id.isNotEmpty() && cell(r.cells, 14).isNotEmpty())
            val tz = if (fromZeni) x.sheetTz else x.now
            val date = if (existing != null && SheetRows.norm(r.cells.getOrNull(1)) == SheetRows.norm(SheetRows.msToSerial(existing.date, x.sheetTz))) existing.date
                else date(r.cells.getOrNull(1), tz)
            val amount = SheetRows.num(r.cells.getOrNull(3))
            val type = SheetRows.typeFrom(cell(r.cells, 2))
            val refund = fromZeni || (type == OpType.EXPENSE && cell(r.cells, 10).contains("возврат", true))
            val why = when {
                date == null -> "дата «${cell(r.cells, 1)}»"
                amount == null || (amount == 0.0 && !(fromZeni && existing == null)) -> "сумма «${cell(r.cells, 3)}»"
                amount < 0 && !refund -> "сумма со знаком минус: у траты уберите минус, у возврата покупки добавьте тег «возврат»"
                else -> null
            }
            if (why != null) { bad += r to why; continue }
            take += Take(r.n, r.cells, id, existing, date!!, amount!!, type, copy)
        }
        if (bad.isNotEmpty()) {
            val p = rowsProblem(Kind.ROWS, SheetRows.OPS, bad.map { it.first.n to it.second }, bad.map { it.first.hash })
            when (p.decided(x.decisions)) { null -> return OpsPlan(p); else -> used += p to Side.PHONE }
        }

        // суммы таблицы посчитаны в другой основной валюте — новые операции без пересчёта принимать нельзя
        val hb = headerBase(head)
        val differs = hb != null && hb != x.base
        if (differs && take.any { it.existing == null }) {
            val fresh = take.filter { it.existing == null }
            val p = Problem(Kind.BASE, "Таблица ведётся в $hb, а основная валюта на телефоне — ${x.base}. В таблице есть операции, которых нет " +
                "на телефоне (${fresh.size}): без пересчёта их суммы были бы неверными. Выберите основной валютой $hb и синхронизируйте, " +
                "потом валюту можно сменить обратно — ZENI пересчитает суммы. «Как на телефоне» — не брать эти операции: таблица " +
                "запишется заново, её копия сохранится на Диске.", sig(listOf(hb!!, x.base) + fresh.map { SheetRows.hash(it.cells, x.width) }), false)
            when (p.decided(x.decisions)) { null -> return OpsPlan(p); else -> { used += p to Side.PHONE; take.removeAll { it.existing == null } } }
        }

        val seen = rows.mapTo(HashSet()) { it.id }
        var delete = if (rows.isEmpty() || x.interrupted) emptyList() else known.filter { it !in seen }

        // одно и то же изменили с двух сторон: на телефоне — после прошлой записи (столбец «Изменено» другой), и в таблице
        val clash = take.filter { t ->
            val e = t.existing ?: return@filter false
            val m = SheetRows.norm(t.cells.getOrNull(12))
            SheetRows.hash(x.localRow(e), x.width) != x.hashes[e.id] && (m.isEmpty() || m != SheetRows.norm(SheetRows.msToSerial(e.updatedAt, x.sheetTz)))
        }
        val clashDel = delete.filter { x.local.getValue(it).updatedAt > x.lastSync }
        if (clash.isNotEmpty() || clashDel.isNotEmpty()) {
            fun show(d: String, a: Any?, c: String, note: String) = "$d, $a $c" + if (note.isEmpty()) "" else " ($note)"
            val lines = clash.take(3).map { t ->
                val l = x.localRow(t.existing!!)
                "строка ${t.row}: на телефоне ${show(day(l.getOrNull(1)), SheetRows.str(l.getOrNull(3)), cell(l, 4), cell(l, 9))}, " +
                    "в таблице ${show(day(t.cells.getOrNull(1)), cell(t.cells, 3), cell(t.cells, 4), cell(t.cells, 9))}"
            } + clashDel.take(3).map { id -> val l = x.localRow(x.local.getValue(id))
                "изменена на телефоне, но удалена в таблице: ${show(day(l.getOrNull(1)), cell(l, 3), cell(l, 4), cell(l, 9))}" }
            val n = clash.size + clashDel.size
            val p = Problem(Kind.CONFLICT, "Одни и те же операции изменены и на телефоне, и в таблице ($n). ${lines.joinToString("; ")}. " +
                "Выберите, какой вариант оставить. До выбора ZENI ничего не меняет.",
                sig(clash.map { it.id + SheetRows.hash(it.cells, x.width) + it.existing!!.updatedAt } + clashDel), true)
            when (p.decided(x.decisions)) {
                null -> return OpsPlan(p)
                Side.TABLE -> used += p to Side.TABLE
                Side.PHONE -> { used += p to Side.PHONE; take.removeAll(clash.toSet()); delete = delete - clashDel.toSet() }
            }
        }

        val edits = take.filter { it.existing != null }
        if (tooManyEdits(edits.size, known.size)) {
            val p = Problem(Kind.MASS_EDIT, "В таблице изменено сразу много строк: ${edits.size} из ${known.size}. Так бывает, если отсортировать " +
                "один столбец отдельно от остальных. Если это вы и так задумано — «Взять из таблицы». Если нет — отмените изменение в таблице " +
                "или выберите «Как на телефоне» (копия таблицы сохранится на Диске).", sig(edits.map { it.id + SheetRows.hash(it.cells, x.width) }), true)
            when (p.decided(x.decisions)) {
                null -> return OpsPlan(p)
                Side.TABLE -> used += p to Side.TABLE
                Side.PHONE -> { used += p to Side.PHONE; take.removeAll(edits.toSet()) }
            }
        }
        if (delete.isNotEmpty() && tooManyMissing(delete.size, known.size)) {
            val p = Problem(Kind.MISSING, "В таблице не хватает ${delete.size} операций из ${known.size}, которые там были. Если вы удалили их сами — " +
                "«Взять из таблицы»: они удалятся и на телефоне (перед этим на Диске сохранится копия). Если нет — «Как на телефоне»: " +
                "строки вернутся в таблицу. До выбора ZENI ничего не меняет.", sig(delete.sorted()), true)
            when (p.decided(x.decisions)) {
                null -> return OpsPlan(p)
                Side.TABLE -> used += p to Side.TABLE
                Side.PHONE -> { used += p to Side.PHONE; delete = emptyList() }
            }
        }
        return OpsPlan(null, take, delete, newIds, differs, used)
    }

    private fun day(v: Any?): String = date(v, TimeZone.getTimeZone("UTC"))
        ?.let { java.time.Instant.ofEpochMilli(it).atOffset(ZoneOffset.UTC).toLocalDate().let { d -> "%02d.%02d.%d".format(d.dayOfMonth, d.monthValue, d.year) } }
        ?: SheetRows.str(v)

    private fun rowsProblem(kind: Kind, sheet: String, bad: List<Pair<Int, String>>, key: List<String>) = Problem(kind,
        "В листе «$sheet» не удалось прочитать строк: ${bad.size}. " + bad.take(3).joinToString("; ") { "строка ${it.first} — ${it.second}" } +
            (if (bad.size > 3) " и другие" else "") + ". Исправьте их и синхронизируйте ещё раз. ZENI пока ничего не изменил. " +
            "«Как на телефоне» — продолжить без этих строк: из листа они исчезнут, копия таблицы сохранится на Диске.", sig(key), false)

    // ======================= Переводы =======================

    /** Новый перевод из таблицы. from/to — ID счёта; если его нет на телефоне и в «Счетах», ниже остаётся название */
    data class TakeTransfer(val cells: List<Any?>, val id: String, val date: Long, val from: Double, val to: Double)
    data class TransfersPlan(val problem: Problem?, val take: List<TakeTransfer> = emptyList(),
                             val newIds: Map<String, String> = emptyMap(), val used: Pair<Problem, Side>? = null)

    /**
     * Переводы, которых нет на телефоне: восстановление (с ID) и дописанные вручную (без ID). Существующие не меняются.
     * hasAccount(id, название) — такой счёт есть; для строки без ID счёт не придумываем.
     */
    fun planTransfers(rows: List<List<Any?>>, exists: Set<String>, gone: Set<String>, hasAccount: (String, String) -> Boolean,
                      sheetTz: TimeZone, now: TimeZone, decisions: Set<String>, known: Map<String, String> = emptyMap(),
                      interrupted: Boolean = false): TransfersPlan {
        val head = rows.firstOrNull()
        val st = header(head, SheetRows.TRANSFERS_HEADER, TRANSFER_KEYS)
        val body = rows.withIndex().drop(if (st == Header.NONE && interrupted) 0 else 1).filter { !blank(it.value) }
        if (st == Header.SHIFTED || (!interrupted && (st == Header.NONE || (st == Header.EMPTY && body.isNotEmpty())))) {
            val p = headerProblem(SheetRows.TRANSFERS, head)
            return if (p.decided(decisions) == null) TransfersPlan(p) else TransfersPlan(null, used = p to Side.PHONE)
        }
        val take = ArrayList<TakeTransfer>(); val bad = ArrayList<Triple<Int, String, String>>()
        val newIds = LinkedHashMap<String, String>(); val times = HashMap<String, Int>(); val taken = HashSet<String>()
        for ((i, r) in body) {
            var id = cell(r, 0)
            val h = SheetRows.hash(r, 11)
            if (id.isNotEmpty() && (id in gone || id in exists)) {
                // та же строка дважды: перевод скопировали вместе с ID — копию не теряем молча
                if (id in exists && !taken.add(id)) bad += Triple(i + 1, "повтор ID: у нового перевода сотрите столбец A, лишний удалите", h)
                continue
            }
            val manual = id.isEmpty()
            if (manual) {
                if ((1..10).all { cell(r, it).isEmpty() }) continue
                val key = "T$h#${times.merge(h, 1, Int::plus)}"
                id = known[key] ?: newId(); newIds[key] = id
                if (id in exists || id in gone) continue
            } else if (!taken.add(id)) { bad += Triple(i + 1, "повтор ID", h); continue }
            val date = date(r.getOrNull(1), if (manual) now else sheetTz)
            val from = SheetRows.num(r.getOrNull(4))?.takeIf { !manual || it > 0 }
            val toCell = cell(r, 6)
            val to = if (toCell.isEmpty()) from.takeIf { !manual || cell(r, 5).equals(cell(r, 7), true) } else SheetRows.num(r.getOrNull(6))?.takeIf { !manual || it > 0 }
            fun side(name: Int, idCol: Int): Boolean = hasAccount(cell(r, idCol), cell(r, name)) || (!manual && cell(r, name).isNotEmpty())
            val why = when {
                date == null -> "дата «${cell(r, 1)}»"
                from == null -> "списано «${cell(r, 4)}»"
                to == null -> "зачислено «$toCell»"
                !side(2, 9) -> "нет счёта «${cell(r, 2)}»"
                !side(3, 10) -> "нет счёта «${cell(r, 3)}»"
                else -> null
            }
            if (why != null) bad += Triple(i + 1, why, h) else take += TakeTransfer(r, id, date!!, from!!, to!!)
        }
        if (bad.isNotEmpty()) {
            val p = rowsProblem(Kind.TRANSFERS, SheetRows.TRANSFERS, bad.map { it.first to it.second }, bad.map { it.third })
            return if (p.decided(decisions) == null) TransfersPlan(p) else TransfersPlan(null, take, newIds, p to Side.PHONE)
        }
        return TransfersPlan(null, take, newIds)
    }

    /** Содержимое листов одним числом: перед очисткой проверяем, что с момента чтения таблицу не правили */
    fun print(vararg sheets: List<List<Any?>>): String = sig(sheets.flatMap { s -> s.map { r -> SheetRows.hash(r, 18) } + "—" })
}
