package com.kurmashev.moneta.push

import java.util.Locale

/**
 * BANK-001. Покупка в другой валюте: исходная стоимость и фактический курс банка хранятся у операции
 * в поле tags как служебная пометка «покупка 23,20 USD · курс 474,20» (без «#» — это не тег владельца,
 * подкатегорию не создаёт). Сумма операции — фактическое списание в валюте счёта.
 * Курс — только из двух сумм банка, рыночный курс сюда не подставляется.
 */
object Fx {
    private const val PREFIX = "покупка "
    private val RU = Locale("ru")
    private val RE = Regex("""покупка (\d+(?:,\d+)?) ([A-Z]{3,4}) · курс (\d+(?:,\d+)?)""")

    data class Info(val amount: Double, val currency: String, val rate: Double)

    /** Пометка для операции или "" — если покупка была в валюте счёта */
    fun tag(p: Parsed): String {
        val orig = p.origAmount ?: return ""
        val rate = p.bankRate ?: return ""
        if (p.origCurrency.isEmpty() || p.origCurrency == p.currency) return ""
        return PREFIX + num(orig) + " " + p.origCurrency + " · курс " + num(rate)
    }

    /** Пометка, когда списание в валюте счёта ввёл владелец: исходная сумма из уведомления + фактически списано */
    fun tagOf(orig: Double, origCurrency: String, charged: Double, currency: String): String =
        if (origCurrency.isEmpty() || origCurrency == currency || orig <= 0 || charged <= 0) ""
        else PREFIX + num(orig) + " " + origCurrency + " · курс " + num(charged / orig)

    /** Добавить пометку к уже существующим меткам («возврат», «регулярный» …) */
    fun join(tags: String, fx: String): String = listOf(tags, fx).filter { it.isNotBlank() }.joinToString(" · ")

    fun parse(tags: String): Info? {
        val m = RE.find(tags) ?: return null
        val a = m.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return null
        val r = m.groupValues[3].replace(',', '.').toDoubleOrNull() ?: return null
        return Info(a, m.groupValues[2], r)
    }

    /** Метки без служебной пометки о валюте (для показа как «#тег») */
    fun strip(tags: String): String = tags.replace(RE, "").split("·").map { it.trim() }.filter { it.isNotEmpty() }.joinToString(" · ")

    private fun num(v: Double) = String.format(RU, "%.2f", v).replace(' ', ' ')
}
