package com.kurmashev.moneta.knowledge

import com.kurmashev.moneta.data.ReceiptEntity
import com.kurmashev.moneta.receipt.Merchants
import com.kurmashev.moneta.receipt.ReceiptAi
import java.util.Calendar
import java.util.TimeZone

/*
 * Collection 2.0, PRICE-002 / PRICE-003 (docs/ZENI-COLLECTION-2.md §06–07). Только расчёты, ничего не записывается.
 *
 * Наблюдение цены — позиция подтверждённой покупки (чек или ручная покупка из коллекции), связанная с товаром (productId).
 * Отдельной таблицы наблюдений нет: журнал строится из позиций подтверждённых чеков, поэтому
 *  - повторно отсканированный и отклонённый чек наблюдения не добавляет (он не CONFIRMED);
 *  - удалённая покупка исчезает из истории вместе с чеком;
 *  - две разные покупки по одной цене — два наблюдения.
 * Сравнение — с предыдущим наблюдением того же товара в том же магазине и той же валюте, по дате покупки.
 * Цена — за единицу (price позиции; если её нет — сумма / количество). Округление — только при показе.
 */
object PriceIntel {

    /** Источник наблюдения */
    enum class Source(val label: String) { RECEIPT("Чек"), MANUAL("Вручную") }

    data class Obs(
        val receiptId: String, val index: Int, val date: Long, val store: String, val storeKey: String, val currency: String,
        val qty: Double, val price: Double, val sum: Double, val source: Source, val opId: String?
    )

    enum class Dir { SAME, UP, DOWN }

    /** Разница с предыдущей ценой: pct = null, если предыдущая цена нулевая (процент не определён) */
    data class Delta(val prev: Obs, val abs: Double, val pct: Double?, val dir: Dir)

    /** Статус позиции на экране проверки чека и в ручной покупке */
    enum class Status(val label: String) {
        NEW_PRODUCT("Новый товар"), FIRST_IN_STORE("Впервые в этом магазине"), SAME("Цена не изменилась"),
        UP("Подорожал"), DOWN("Подешевел"), UNKNOWN_PRODUCT("Уточнить товар"), NO_PRICE("Нет сопоставимой цены")
    }

    data class Check(val status: Status, val delta: Delta?)

    /** Ручная покупка из коллекции — чек без фото; модель «manual» отличает её от распознанного чека */
    const val MANUAL_MODEL = "manual"

    fun isManual(r: ReceiptEntity) = r.model == MANUAL_MODEL

    private fun unitPrice(x: com.kurmashev.moneta.receipt.ReceiptItem): Double? = when {
        x.price > 0 -> x.price
        x.qty > 0 && x.sum > 0 -> x.sum / x.qty
        else -> null
    }

    /** Все наблюдения цен по товарам: productId → наблюдения (по дате, старые первыми) */
    fun observations(receipts: List<ReceiptEntity>): Map<String, List<Obs>> {
        val out = HashMap<String, MutableList<Obs>>()
        ZeniCollection.confirmed(receipts).forEach { r ->
            val src = if (isManual(r)) Source.MANUAL else Source.RECEIPT
            ReceiptAi.itemsFromJson(r.itemsJson).forEachIndexed { i, x ->
                val pid = x.productId ?: return@forEachIndexed
                val p = unitPrice(x) ?: return@forEachIndexed       // цена неизвестна — в статистику не входит
                out.getOrPut(pid) { ArrayList() } += Obs(r.id, i, r.date, r.store, Merchants.norm(r.store), r.currency.uppercase(),
                    x.qty, p, x.sum, src, x.opId)
            }
        }
        out.values.forEach { l -> l.sortWith(compareBy<Obs> { it.date }.thenBy { it.receiptId }.thenBy { it.index }) }
        return out
    }

    fun delta(prev: Obs, price: Double): Delta {
        val abs = price - prev.price
        val dir = when { Math.abs(abs) < 0.005 -> Dir.SAME; abs > 0 -> Dir.UP; else -> Dir.DOWN }
        return Delta(prev, if (dir == Dir.SAME) 0.0 else abs, if (prev.price > 0) (if (dir == Dir.SAME) 0.0 else abs / prev.price * 100.0) else null, dir)
    }

    /**
     * Предыдущее сопоставимое наблюдение: тот же магазин и валюта, дата строго раньше.
     * Если рядом есть другая покупка в тот же день без надёжного порядка — последовательность не утверждаем (null).
     */
    fun previous(history: List<Obs>, storeKey: String, currency: String, date: Long, exclude: String? = null,
                 tz: TimeZone = TimeZone.getDefault()): Obs? {
        val same = history.filter { it.storeKey == storeKey && it.currency == currency.uppercase() && it.receiptId != exclude }
        val before = same.filter { it.date < date }
        val last = before.maxByOrNull { it.date } ?: return null
        // точное время неизвестно (полночь) и в тот же день есть другие покупки — порядок не определён
        if (sameDay(last.date, date, tz) && (midnight(date, tz) || midnight(last.date, tz))) return null
        if (same.any { it.date == last.date && it.receiptId != last.receiptId }) return null
        return last
    }

    private fun midnight(ms: Long, tz: TimeZone): Boolean {
        val c = Calendar.getInstance(tz).apply { timeInMillis = ms }
        return c.get(Calendar.HOUR_OF_DAY) == 0 && c.get(Calendar.MINUTE) == 0 && c.get(Calendar.SECOND) == 0
    }

    private fun sameDay(a: Long, b: Long, tz: TimeZone): Boolean {
        val x = Calendar.getInstance(tz).apply { timeInMillis = a }; val y = Calendar.getInstance(tz).apply { timeInMillis = b }
        return x.get(Calendar.YEAR) == y.get(Calendar.YEAR) && x.get(Calendar.DAY_OF_YEAR) == y.get(Calendar.DAY_OF_YEAR)
    }

    /**
     * Статус позиции до сохранения (чек или ручная покупка): товар известен? покупался в этом магазине? цена изменилась?
     * receiptId — текущий чек: его собственные (уже сохранённые) наблюдения не сравниваются сами с собой.
     */
    fun check(productId: String?, store: String, currency: String, price: Double?, date: Long,
              obs: Map<String, List<Obs>>, receiptId: String? = null, tz: TimeZone = TimeZone.getDefault()): Check {
        if (productId == null) return Check(Status.UNKNOWN_PRODUCT, null)
        val h = obs[productId].orEmpty().filter { it.receiptId != receiptId }
        if (h.isEmpty()) return Check(Status.NEW_PRODUCT, null)
        val key = Merchants.norm(store)
        if (h.none { it.storeKey == key && it.currency == currency.uppercase() }) return Check(Status.FIRST_IN_STORE, null)
        if (price == null || price <= 0) return Check(Status.NO_PRICE, null)
        val prev = previous(h, key, currency, date, receiptId, tz) ?: return Check(Status.NO_PRICE, null)
        val d = delta(prev, price)
        return Check(when (d.dir) { Dir.SAME -> Status.SAME; Dir.UP -> Status.UP; Dir.DOWN -> Status.DOWN }, d)
    }

    /** История товара с изменением каждой цены относительно предыдущей в том же магазине и валюте (новые первыми) */
    fun timeline(history: List<Obs>, tz: TimeZone = TimeZone.getDefault()): List<Pair<Obs, Delta?>> =
        history.map { o -> o to previous(history, o.storeKey, o.currency, o.date, o.receiptId, tz)?.let { delta(it, o.price) } }
            .sortedByDescending { it.first.date }

    /** Последняя известная цена товара в магазине (подсказка для ручной покупки — не наблюдение) */
    fun lastPrice(history: List<Obs>, store: String, currency: String? = null): Obs? {
        val key = Merchants.norm(store)
        return history.filter { it.storeKey == key && (currency == null || it.currency == currency.uppercase()) }.maxByOrNull { it.date }
    }

    /** Товары, когда-либо купленные в магазине (известный ассортимент): productId → число покупок, последняя покупка */
    data class Assortment(val productId: String, val purchases: Int, val last: Obs)

    fun assortment(obs: Map<String, List<Obs>>, store: String): List<Assortment> {
        val key = Merchants.norm(store)
        return obs.mapNotNull { (pid, l) ->
            val here = l.filter { it.storeKey == key }
            if (here.isEmpty()) null else Assortment(pid, here.map { it.receiptId }.distinct().size, here.maxBy { it.date })
        }.sortedWith(compareByDescending<Assortment> { it.purchases }.thenByDescending { it.last.date })
    }

    /** «+10 ₸ / +12,5%» — для показа; округление только здесь */
    fun deltaText(d: Delta, money: (Double) -> String): String {
        if (d.dir == Dir.SAME) return "Цена не изменилась"
        val sign = if (d.abs > 0) "+" else "−"
        val pct = d.pct?.let { " / $sign" + "%.2f".format(Math.abs(it)).trimEnd('0').trimEnd(',', '.') + "%" } ?: ""
        return sign + money(Math.abs(d.abs)) + pct
    }
}
