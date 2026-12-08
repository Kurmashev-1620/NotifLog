package com.kurmashev.moneta.receipt

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs

/*
 * ZENI 1.7.1 (требование A, ZENI-INTELLIGENCE.md §19): скидки, налоги, сервисный сбор, округление.
 * Только объяснение и сверка суммы ДО сохранения — без базы и Android, поэтому проверяется тестами.
 *
 * - сумма позиции (sum) по договорённости с Gemini — уже после скидки на позицию; но нейросеть может ошибиться,
 *   поэтому проверяются гипотезы: «скидка уже в сумме» / «скидку нужно вычесть»; «скидка на чек — отдельная» /
 *   «скидка на чек = сумма скидок позиций» (не вычитать дважды); «налог сверху» / «налог уже в цене».
 * - подходит ровно одна раскладка → OK (с пояснением); несколько с разными суммами позиций → AMBIGUOUS (спросить);
 *   ни одной → MISMATCH (показать разницу).
 * - распределение скидки на чек, налога, сбора и округления — тем же ReceiptPlan.allocate (копейки, наибольшие остатки),
 *   при сохранении; фактическое списание банка не меняется никогда.
 * - финансовое ядро и формулы не меняются: здесь только веса позиций и пояснение.
 */
object ReceiptMath {

    /** Деньги позиции из ответа Gemini */
    data class ItemMoney(val sum: Double, val qty: Double, val price: Double, val priceOriginal: Double? = null, val discount: Double? = null)

    /** Деньги документа из ответа Gemini (null — не напечатано) */
    data class Doc(
        val total: Double,
        val items: List<ItemMoney>,
        val subtotal: Double? = null,
        val discountTotal: Double? = null,
        val taxIncluded: Double? = null,
        val taxAdded: Double? = null,
        val serviceCharge: Double? = null,
        val rounding: Double? = null
    ) {
        val hasExtras get() = listOfNotNull(discountTotal, taxIncluded, taxAdded, serviceCharge, rounding).any { abs(it) >= 0.005 } ||
            items.any { (it.discount ?: 0.0) >= 0.005 }
    }

    enum class Status { OK, AMBIGUOUS, MISMATCH }

    /** Одна раскладка: суммы позиций (веса) и поправка уровня документа (−скидка на чек + налог сверху + сбор + округление) */
    data class Option(val title: String, val nets: List<Double>, val adjust: Double, val lines: List<String>)

    data class Check(val status: Status, val chosen: Option, val options: List<Option>, val diff: Double) {
        /** Сумма позиций изменится (скидки по позициям нужно вычесть) */
        fun changesItems(items: List<Double>) = chosen.nets.size == items.size && chosen.nets.zip(items).any { (a, b) -> abs(a - b) >= 0.005 }
    }

    private const val EPS = 0.011

    private fun r2(v: Double) = Math.round(v * 100) / 100.0

    /**
     * Сверка. eps — точность валюты: копейка; для валют без дробной части в чеке бывает округление — оно отдельное поле.
     */
    fun reconcile(d: Doc): Check {
        val sums = d.items.map { it.sum }
        val itemDisc = d.items.map { (it.discount ?: 0.0).coerceAtLeast(0.0) }
        val sumDisc = r2(itemDisc.sum())
        val dt = (d.discountTotal ?: 0.0).let { abs(it) }      // знак у скидки бывает любой — по смыслу это вычет
        val tax = (d.taxAdded ?: 0.0).coerceAtLeast(0.0)
        val svc = (d.serviceCharge ?: 0.0).coerceAtLeast(0.0)
        val rnd = d.rounding ?: 0.0

        // что говорят цены до скидки: сумма = цена×кол-во − скидка (скидка уже учтена) или = цена×кол-во (не учтена)
        var netVotes = 0; var grossVotes = 0
        d.items.forEach { i ->
            val po = i.priceOriginal ?: return@forEach
            val disc = i.discount ?: return@forEach
            if (disc < 0.005 || i.qty <= 0) return@forEach
            val gross = r2(po * i.qty)
            if (abs(i.sum - (gross - disc)) < EPS) netVotes++ else if (abs(i.sum - gross) < EPS) grossVotes++
        }

        val opts = ArrayList<Pair<Option, Double>>()   // раскладка → ожидаемый итог
        val itemModes = if (sumDisc >= 0.005) listOf(false, true) else listOf(false)   // true — вычесть скидки позиций
        val docModes = if (dt >= 0.005) (if (sumDisc >= 0.005 && abs(dt - sumDisc) < EPS) listOf(true, false) else listOf(true)) else listOf(true)
        val taxModes = if (tax >= 0.005) listOf(true, false) else listOf(true)
        for (sub in itemModes) {
            if (sub && netVotes > 0 && grossVotes == 0) continue      // цены показывают: скидка уже в сумме позиции
            if (!sub && grossVotes > 0 && netVotes == 0) continue     // цены показывают: скидка не вычтена
            val nets = if (sub) sums.mapIndexed { k, s -> r2(s - itemDisc[k]) } else sums
            for (docSeparate in docModes) for (taxOn in taxModes) {
                val lines = ArrayList<String>()
                if (sumDisc >= 0.005) lines += if (sub) "скидки по позициям −${f(sumDisc)} вычтены из сумм позиций" else "скидки по позициям −${f(sumDisc)} уже в суммах позиций"
                val docPart = if (dt >= 0.005 && docSeparate) dt else 0.0
                if (dt >= 0.005) lines += if (docSeparate) "скидка на чек −${f(dt)}" else "скидка на чек ${f(dt)} — это те же скидки позиций, второй раз не вычитается"
                if ((d.taxIncluded ?: 0.0) >= 0.005) lines += "налог ${f(d.taxIncluded!!)} уже включён в цены — не добавляется"
                if (tax >= 0.005) lines += if (taxOn) "налог сверху +${f(tax)}" else "налог ${f(tax)} уже в ценах — не добавляется"
                if (svc >= 0.005) lines += "сервисный сбор +${f(svc)}"
                if (abs(rnd) >= 0.005) lines += "округление ${if (rnd > 0) "+" else "−"}${f(abs(rnd))}"
                val adjust = r2(-docPart + (if (taxOn) tax else 0.0) + svc + rnd)
                val title = when {
                    sub -> "Скидки позиций ещё не вычтены"
                    dt >= 0.005 && !docSeparate -> "Скидка на чек — это скидки позиций"
                    tax >= 0.005 && !taxOn -> "Налог уже в ценах"
                    else -> "Как напечатано"
                }
                opts += Option(title, nets, adjust, lines) to r2(nets.sum() + adjust)
            }
        }
        val base = opts.first().first
        val match = opts.filter { abs(it.second - d.total) < EPS }.map { it.first }
        if (match.isEmpty()) return Check(Status.MISMATCH, base, listOf(base), r2(d.total - (base.nets.sum() + base.adjust)))
        // разные суммы позиций у подходящих раскладок — распределение зависит от выбора: спросить владельца
        val distinct = match.distinctBy { o -> o.nets.map { Math.round(it * 100) } }
        return if (distinct.size == 1) Check(Status.OK, match.first(), match, 0.0)
        else Check(Status.AMBIGUOUS, distinct.first(), distinct, 0.0)
    }

    /** Остаток после поправки документа: total − (Σ текущих сумм позиций + поправка). 0 — сходится. */
    fun rest(total: Double, itemSums: List<Double>, adjust: Double) = r2(total - (itemSums.sum() + adjust))

    private fun f(v: Double) = if (v == Math.floor(v)) v.toLong().toString() else String.format(java.util.Locale.US, "%.2f", v)

    // ---------------- разбор ответа Gemini ----------------

    private fun JSONObject.num(k: String): Double? = if (!has(k) || isNull(k)) null else optDouble(k).takeIf { !it.isNaN() && !it.isInfinite() }

    private fun clean(json: String) = json.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()

    /** Позиции в том же порядке и с тем же отбором, что ReceiptAi.parse (без названия или с нулевой суммой отбрасываются) */
    fun liveItems(o: JSONObject): List<JSONObject> {
        val arr = o.optJSONArray("items") ?: JSONArray()
        return (0 until arr.length()).map { arr.getJSONObject(it) }.filter { i ->
            val sum = i.optDouble("sum", Double.NaN).let { if (it.isNaN()) i.optDouble("price", 0.0) * i.optDouble("qty", 1.0) else it }
            i.optString("name").trim().isNotEmpty() && sum > 0
        }
    }

    fun doc(resultJson: String): Doc? = try {
        val o = JSONObject(clean(resultJson))
        val data = ReceiptAi.parse(clean(resultJson))
        val raws = liveItems(o)
        Doc(data.total, data.items.zip(raws).map { (it, j) -> ItemMoney(it.sum, it.qty, it.price, j.num("price_original"), j.num("discount")) },
            o.num("subtotal"), o.num("discount_total"), o.num("tax_included"), o.num("tax_added"), o.num("service_charge"), o.num("rounding"))
    } catch (_: Exception) { null }

    // ---------------- проверка ответа Gemini ----------------

    /**
     * Предупреждения по ответу: валюта не ISO 4217, странные числа, характеристики «напечатаны», но их нет в строке.
     * Ничего не исправляет само — только показывает владельцу.
     */
    fun validate(resultJson: String): List<String> = try {
        val o = JSONObject(clean(resultJson))
        val out = ArrayList<String>()
        val cur = o.optString("currency").trim()
        if (cur.isNotEmpty() && Currency.normalize(cur) == null) out += "Валюта «$cur» не похожа на код ISO 4217 — проверьте валюту"
        if (cur.isEmpty()) out += "Валюта на чеке не распознана — проверьте валюту"
        val total = o.num("total")
        if (total == null || total <= 0) out += "Итог чека не распознан или не положительный"
        val items = liveItems(o)
        val dropped = (o.optJSONArray("items")?.length() ?: 0) - items.size
        if (dropped > 0) out += "$dropped ${if (dropped == 1) "строка отброшена" else "строки отброшены"}: нет названия или сумма не положительная"
        items.forEach { i ->
            val name = i.optString("name").trim().take(30)
            val qty = i.num("qty"); val price = i.num("price"); val sum = i.num("sum")
            if (qty != null && qty <= 0) out += "«$name»: количество $qty"
            if (qty != null && price != null && sum != null && qty > 0 && price > 0) {
                val disc = i.num("discount") ?: 0.0
                val gross = qty * price
                if (abs(gross - sum) > maxOf(0.011, sum * 0.01) && abs(gross - disc - sum) > maxOf(0.011, sum * 0.01) &&
                    abs((i.num("price_original") ?: price) * qty - disc - sum) > maxOf(0.011, sum * 0.01))
                    out += "«$name»: цена × количество ≠ сумме позиции"
            }
            val d = i.num("discount")
            if (d != null && sum != null && d > sum + (i.num("price_original") ?: 0.0) * (qty ?: 1.0)) out += "«$name»: скидка больше стоимости"
            val missing = attrsNotInRaw(i)
            if (missing.isNotEmpty()) out += "«$name»: ${missing.joinToString(", ")} не найдены в строке чека — считаются предположением"
        }
        if (total != null && total > 0 && items.isNotEmpty()) {
            val s = items.sumOf { it.num("sum") ?: 0.0 }
            if (s > 0 && (total / s > 10 || s / total > 10)) out += "Итог и сумма позиций отличаются более чем в 10 раз — проверьте числа"
        }
        listOf("discount_total", "tax_added", "service_charge").forEach { k -> o.num(k)?.let { if (total != null && total > 0 && abs(it) > total * 2) out += "Поле $k = $it больше итога — проверьте" } }
        out
    } catch (_: Exception) { emptyList() }

    /** Числовые характеристики с основанием «printed», которых нет в исходной строке (там должны быть те же цифры) */
    fun attrsNotInRaw(item: JSONObject): List<String> {
        val a = item.optJSONObject("attrs") ?: return emptyList()
        if (a.optString("basis") != "printed") return emptyList()
        val raw = item.optString("raw").takeIf { !item.isNull("raw") } ?: return emptyList()
        val digits = Regex("\\d+(?:[.,]\\d+)?").findAll(raw).map { it.value.replace(',', '.').toDoubleOrNull() }.filterNotNull().toSet()
        return listOf("mass_g" to "масса", "volume_ml" to "объём", "units_per_pack" to "штук в упаковке", "pack_count" to "штук в упаковке")
            .mapNotNull { (k, label) ->
                val v = a.num(k) ?: return@mapNotNull null
                // 0,5 л = 500 мл, 1 кг = 1000 г — допускаем ×1000
                if (digits.any { abs(it - v) < 1e-6 || abs(it * 1000 - v) < 1e-6 }) null else label
            }.distinct()
    }
}

/** Валюта: код ISO 4217 или известный символ → код; иначе null */
object Currency {
    private val ISO = ("AED AFN ALL AMD ANG AOA ARS AUD AWG AZN BAM BBD BDT BGN BHD BIF BMD BND BOB BRL BSD BTN BWP BYN BZD CAD CDF CHF CLP " +
        "CNY COP CRC CUP CVE CZK DJF DKK DOP DZD EGP ERN ETB EUR FJD FKP GBP GEL GHS GIP GMD GNF GTQ GYD HKD HNL HTG HUF IDR ILS INR IQD " +
        "IRR ISK JMD JOD JPY KES KGS KHR KMF KPW KRW KWD KYD KZT LAK LBP LKR LRD LSL LYD MAD MDL MGA MKD MMK MNT MOP MRU MUR MVR MWK MXN " +
        "MYR MZN NAD NGN NIO NOK NPR NZD OMR PAB PEN PGK PHP PKR PLN PYG QAR RON RSD RUB RWF SAR SBD SCR SDG SEK SGD SHP SLE SOS SRD SSP " +
        "STN SVC SYP SZL THB TJS TMT TND TOP TRY TTD TWD TZS UAH UGX USD UYU UZS VES VND VUV WST XAF XCD XOF XPF YER ZAR ZMW ZWG").split(" ").toSet()
    private val SYMBOLS = mapOf("₸" to "KZT", "₽" to "RUB", "€" to "EUR", "$" to "USD", "US$" to "USD", "৳" to "BDT", "฿" to "THB",
        "₫" to "VND", "₴" to "UAH", "₺" to "TRY", "£" to "GBP", "₹" to "INR", "₩" to "KRW", "₾" to "GEL", "֏" to "AMD", "₼" to "AZN",
        "тг" to "KZT", "тенге" to "KZT", "руб" to "RUB", "р" to "RUB", "сом" to "KGS", "сум" to "UZS", "tk" to "BDT", "taka" to "BDT", "baht" to "THB")

    fun isIso(code: String) = code.trim().uppercase() in ISO

    fun normalize(s: String): String? {
        val t = s.trim()
        if (t.isEmpty()) return null
        if (t.uppercase() in ISO) return t.uppercase()
        return SYMBOLS[t] ?: SYMBOLS[t.lowercase().trimEnd('.')]
    }
}
