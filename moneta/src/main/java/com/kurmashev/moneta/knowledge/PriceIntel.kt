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
 *
 * Обычная цена и скидка (PRICE-002): сравнивается всегда фактически уплаченная цена; обычная — отдельно и только если
 * она известна (напечатана цена до скидки или скидка строки). Неизвестная скидка не придумывается. Для позиции со скидкой
 * уплаченная цена = сумма строки / количество (сумма — уже после скидки). Скидка на весь чек, отдельная от скидок
 * позиций, в цены позиций не распределяется — наблюдение помечается «цена неполная».
 */
object PriceIntel {

    /** Источник наблюдения */
    enum class Source(val label: String) { RECEIPT("Чек"), MANUAL("Вручную") }

    data class Obs(
        val receiptId: String, val index: Int, val date: Long, val store: String, val storeKey: String, val currency: String,
        val qty: Double, val price: Double, val sum: Double, val source: Source, val opId: String?,
        /** Обычная цена за единицу (до скидки); null — неизвестна */
        val regular: Double? = null,
        /** Скидка на строку; null — скидки нет или она неизвестна */
        val discount: Double? = null,
        /** В чеке есть отдельная скидка на весь чек — уплаченная цена позиции без её доли */
        val partial: Boolean = false
    ) {
        val discounted get() = (discount ?: 0.0) >= 0.005
    }

    /** Цена позиции: уплаченная за единицу, обычная (если известна), скидка строки */
    data class Price(val paid: Double, val regular: Double?, val discount: Double?)

    enum class Dir { SAME, UP, DOWN }

    /**
     * Разница с предыдущей ценой: pct = null, если предыдущая цена нулевая (процент не определён).
     * regular — разница обычных цен, только если обычная цена известна у обеих покупок.
     */
    data class Delta(val prev: Obs, val abs: Double, val pct: Double?, val dir: Dir, val regular: Delta? = null)

    /** Статус позиции на экране проверки чека и в ручной покупке */
    enum class Status(val label: String) {
        NEW_PRODUCT("Новый товар"), FIRST_IN_STORE("Впервые в этом магазине"), SAME("Цена не изменилась"),
        UP("Подорожал"), DOWN("Подешевел"), UNKNOWN_PRODUCT("Уточнить товар"), NO_PRICE("Нет сопоставимой цены")
    }

    /** now — цена текущей позиции (для пометки скидки на экране) */
    data class Check(val status: Status, val delta: Delta?, val now: Price? = null)

    /** Ручная покупка из коллекции — чек без фото; модель «manual» отличает её от распознанного чека */
    const val MANUAL_MODEL = "manual"

    fun isManual(r: ReceiptEntity) = r.model == MANUAL_MODEL

    private fun unitPrice(x: com.kurmashev.moneta.receipt.ReceiptItem): Double? = when {
        x.price > 0 -> x.price
        x.qty > 0 && x.sum > 0 -> x.sum / x.qty
        else -> null
    }

    /**
     * Уплаченная и обычная цена позиции. Скидка известна → уплачено = сумма / количество, обычная = цена до скидки
     * (если она больше уплаченной) или уплачено + скидка / количество. Скидки нет → обычная неизвестна (null).
     */
    fun price(x: com.kurmashev.moneta.receipt.ReceiptItem): Price? {
        val disc = x.discount?.takeIf { it >= 0.005 }
        val orig = x.priceOriginal?.takeIf { it >= 0.005 }
        if (x.qty > 0 && x.sum > 0 && (disc != null || orig != null)) {
            val paid = x.sum / x.qty
            val regular = orig?.takeIf { it > paid + 0.004 } ?: disc?.let { paid + it / x.qty }
            if (regular != null && regular > paid + 0.004) return Price(paid, regular, disc ?: (regular - paid) * x.qty)
        }
        return unitPrice(x)?.let { Price(it, null, null) }
    }

    /**
     * Позиции чека со скидками: из сохранённых позиций, а у чеков, сохранённых до PRICE-002, — из ответа нейросети,
     * если позиция совпадает с распознанной (тот же порядок и та же строка чека или название). Ничего не записывается.
     */
    fun withDiscounts(r: ReceiptEntity): Pair<List<com.kurmashev.moneta.receipt.ReceiptItem>, Boolean> {
        val items = ReceiptAi.itemsFromJson(r.itemsJson)
        if (isManual(r) || r.resultJson.isBlank()) return items to false
        val doc = runCatching { com.kurmashev.moneta.receipt.ReceiptMath.doc(r.resultJson) }.getOrNull()
        val docDisc = doc?.discountTotal?.let { Math.abs(it) } ?: 0.0
        val itemDisc = doc?.items?.sumOf { (it.discount ?: 0.0).coerceAtLeast(0.0) } ?: 0.0
        // скидка на весь чек — та же сумма, что скидки позиций, — это не отдельная скидка
        val partial = docDisc >= 0.005 && Math.abs(docDisc - itemDisc) >= 0.011
        if (items.any { it.priceOriginal != null || it.discount != null }) return items to partial
        val parsed = runCatching { ReceiptAi.parse(r.resultJson).items }.getOrNull() ?: return items to partial
        if (parsed.size != items.size) return items to partial
        return items.mapIndexed { i, x ->
            val p = parsed[i]
            val same = if (x.raw != null && p.raw != null) x.raw == p.raw else x.name.trim().equals(p.name.trim(), ignoreCase = true)
            if (same) x.copy(priceOriginal = p.priceOriginal, discount = p.discount) else x
        } to partial
    }

    /** Все наблюдения цен по товарам: productId → наблюдения (по дате, старые первыми) */
    fun observations(receipts: List<ReceiptEntity>): Map<String, List<Obs>> {
        val out = HashMap<String, MutableList<Obs>>()
        ZeniCollection.confirmed(receipts).forEach { r ->
            val src = if (isManual(r)) Source.MANUAL else Source.RECEIPT
            val (items, partial) = withDiscounts(r)
            items.forEachIndexed { i, x ->
                val pid = x.productId ?: return@forEachIndexed
                val p = price(x) ?: return@forEachIndexed       // цена неизвестна — в статистику не входит
                out.getOrPut(pid) { ArrayList() } += Obs(r.id, i, r.date, r.store, Merchants.norm(r.store), r.currency.uppercase(),
                    x.qty, p.paid, x.sum, src, x.opId, p.regular, p.discount, partial)
            }
        }
        out.values.forEach { l -> l.sortWith(compareBy<Obs> { it.date }.thenBy { it.receiptId }.thenBy { it.index }) }
        return out
    }

    /** regular — обычная цена текущей покупки, если известна: тогда считается и разница обычных цен */
    fun delta(prev: Obs, price: Double, regular: Double? = null): Delta {
        val abs = price - prev.price
        val dir = when { Math.abs(abs) < 0.005 -> Dir.SAME; abs > 0 -> Dir.UP; else -> Dir.DOWN }
        val reg = if (regular != null && prev.regular != null) delta(prev.copy(price = prev.regular), regular) else null
        return Delta(prev, if (dir == Dir.SAME) 0.0 else abs, if (prev.price > 0) (if (dir == Dir.SAME) 0.0 else abs / prev.price * 100.0) else null, dir, reg)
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
              obs: Map<String, List<Obs>>, receiptId: String? = null, tz: TimeZone = TimeZone.getDefault(),
              regular: Double? = null, discount: Double? = null): Check {
        val now = price?.takeIf { it > 0 }?.let { Price(it, regular?.takeIf { r -> r > it + 0.004 }, discount?.takeIf { d -> d >= 0.005 }) }
        if (productId == null) return Check(Status.UNKNOWN_PRODUCT, null, now)
        val h = obs[productId].orEmpty().filter { it.receiptId != receiptId }
        if (h.isEmpty()) return Check(Status.NEW_PRODUCT, null, now)
        val key = Merchants.norm(store)
        if (h.none { it.storeKey == key && it.currency == currency.uppercase() }) return Check(Status.FIRST_IN_STORE, null, now)
        if (now == null) return Check(Status.NO_PRICE, null)
        val prev = previous(h, key, currency, date, receiptId, tz) ?: return Check(Status.NO_PRICE, null, now)
        val d = delta(prev, now.paid, now.regular)
        return Check(when (d.dir) { Dir.SAME -> Status.SAME; Dir.UP -> Status.UP; Dir.DOWN -> Status.DOWN }, d, now)
    }

    /** Статус позиции чека до сохранения — с её обычной ценой и скидкой, если они напечатаны */
    fun check(productId: String?, store: String, currency: String, item: com.kurmashev.moneta.receipt.ReceiptItem, date: Long,
              obs: Map<String, List<Obs>>, receiptId: String? = null, tz: TimeZone = TimeZone.getDefault()): Check {
        val p = price(item)
        return check(productId, store, currency, p?.paid, date, obs, receiptId, tz, p?.regular, p?.discount)
    }

    /** История товара с изменением каждой цены относительно предыдущей в том же магазине и валюте (новые первыми) */
    fun timeline(history: List<Obs>, tz: TimeZone = TimeZone.getDefault()): List<Pair<Obs, Delta?>> =
        history.map { o -> o to previous(history, o.storeKey, o.currency, o.date, o.receiptId, tz)?.let { delta(it, o.price, o.regular) } }
            .sortedByDescending { it.first.date }

    /**
     * Изменение последней цены товара к предыдущей в том же магазине и валюте — для списка «Коллекции»
     * (подорожал / подешевел / без изменений). null — сравнить не с чем (одна покупка или порядок покупок не определён).
     */
    fun lastChange(history: List<Obs>, tz: TimeZone = TimeZone.getDefault()): Delta? =
        timeline(history, tz).firstOrNull()?.second

    /** Короткая подпись изменения для списка: «▲ +10 ৳ · +12,5%», «▼ −5 ৳ · −4%», «= без изменений» */
    fun shortChange(d: Delta, money: (Double) -> String): String {
        if (d.dir == Dir.SAME) return "= без изменений"
        val sign = if (d.abs > 0) "+" else "−"
        val pct = d.pct?.let { " · $sign" + "%.1f".format(Math.abs(it)).trimEnd('0').trimEnd(',', '.') + "%" } ?: ""
        return (if (d.dir == Dir.UP) "▲ " else "▼ ") + sign + money(Math.abs(d.abs)) + pct
    }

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

    /**
     * Пояснение к сравнению, когда в нём участвует скидка (PRICE-002): «сейчас скидка −20 ₸, обычная 100 ₸»,
     * «в прошлый раз была скидка, обычная 100 ₸», «обычная цена не изменилась» / «обычная +10 ₸ / +10%».
     * null — скидок нет, пояснять нечего.
     */
    fun discountNote(now: Price?, d: Delta?, money: (Double) -> String): String? {
        val parts = ArrayList<String>()
        if (now?.regular != null) parts += "сейчас скидка" + (now.discount?.let { " −" + money(it) } ?: "") + ", обычная " + money(now.regular)
        val prev = d?.prev
        if (prev != null && prev.discounted && prev.regular != null) parts += "в прошлый раз была скидка, обычная " + money(prev.regular)
        d?.regular?.let { r -> parts += if (r.dir == Dir.SAME) "обычная цена не изменилась" else "обычная " + deltaText(r, money) }
        if (prev?.partial == true) parts += "прошлая цена без скидки на весь чек"
        return parts.takeIf { it.isNotEmpty() }?.joinToString(" · ")
    }

    /** Пояснение к наблюдению в истории: «скидка −20 ₸, обычная 100 ₸», «скидка на весь чек не учтена» */
    fun obsNote(o: Obs, money: (Double) -> String): String? = listOfNotNull(
        if (o.discounted && o.regular != null) "скидка −" + money(o.discount!!) + ", обычная " + money(o.regular) else null,
        if (o.partial) "скидка на весь чек не учтена в цене" else null
    ).takeIf { it.isNotEmpty() }?.joinToString(" · ")
}
