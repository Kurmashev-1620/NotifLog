package com.kurmashev.moneta.receipt


import com.kurmashev.moneta.google.GoogleApiException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.math.RoundingMode
import java.net.HttpURLConnection
import java.net.URL

data class ReceiptItem(
    val name: String,
    val qty: Double,
    val price: Double,
    val sum: Double,
    val category: String
)

data class ReceiptData(
    val store: String,
    val date: String,        // yyyy-MM-dd или пусто
    val currency: String,
    val total: Double,
    val payment: String,
    val items: List<ReceiptItem>
)

/*
 * Распознавание чека нейросетью Gemini.
 * В Google уходит только фото чека и список названий категорий — больше ничего.
 */
object ReceiptAi {

    /** Модели по очереди: если первой нет (устарела) — пробуем следующую */
    val DEFAULT_MODELS = listOf("gemini-3.8-flash", "gemini-flash-latest", "gemini-3.5-flash-lite")

    fun prompt(categories: List<String>) = """
Ты читаешь фото кассового чека (или скриншот заказа/квитанции). Верни только JSON по схеме.
- store: название магазина коротко, как его знают покупатели (бренд, а не «ИП …»/«ТОО …», если бренд есть на чеке).
- date: дата покупки в формате YYYY-MM-DD; если не видно — пустая строка.
- currency: код валюты ISO 4217 (KZT, RUB, BDT, THB, USD, EUR, VND, …) — по символам, стране, языку чека.
- total: итоговая сумма к оплате (ИТОГ / TOTAL / К ОПЛАТЕ). Не сумма НДС, не «получено», не сдача.
- payment: способ оплаты («карта», «наличные» или пусто).
- items: ВСЕ товары и услуги. name — понятное название по-русски (можно сократить), qty — количество,
  price — цена за единицу, sum — итоговая стоимость позиции с учётом скидки.
  category — РОВНО одно название из списка: ${categories.joinToString(" | ")}. Если ничего не подходит — «Другое».
- Не добавляй в items строки НДС, скидок отдельной строкой (учти их в sum), сдачу, способ оплаты, округление.
""".trim()

    private fun schema(): JSONObject {
        fun t(type: String) = JSONObject().put("type", type)
        val item = t("OBJECT").put("properties", JSONObject()
            .put("name", t("STRING")).put("qty", t("NUMBER")).put("price", t("NUMBER"))
            .put("sum", t("NUMBER")).put("category", t("STRING")))
            .put("required", JSONArray(listOf("name", "sum", "category")))
        return t("OBJECT").put("properties", JSONObject()
            .put("store", t("STRING")).put("date", t("STRING")).put("currency", t("STRING"))
            .put("total", t("NUMBER")).put("payment", t("STRING"))
            .put("items", t("ARRAY").put("items", item)))
            .put("required", JSONArray(listOf("store", "total", "items")))
    }

    suspend fun recognize(apiKey: String, model: String, jpeg: ByteArray, categories: List<String>): ReceiptData =
        withContext(Dispatchers.IO) {
            val body = JSONObject()
                .put("contents", JSONArray(listOf(JSONObject().put("parts", JSONArray(listOf(
                    JSONObject().put("text", prompt(categories)),
                    JSONObject().put("inline_data", JSONObject().put("mime_type", "image/jpeg")
                        .put("data", java.util.Base64.getEncoder().encodeToString(jpeg)))
                ))))))
                .put("generationConfig", JSONObject()
                    .put("responseMimeType", "application/json")
                    .put("responseSchema", schema()))
                .toString().toByteArray()

            val models = (listOf(model).filter { it.isNotBlank() } + DEFAULT_MODELS).distinct()
            var last: Exception? = null
            for (m in models) {
                try {
                    return@withContext parse(extractText(post(m, apiKey, body)))
                } catch (e: GoogleApiException) {
                    last = e
                    if (e.code != 404 && e.code != 400) throw e // ключ неверный / лимит — дальше не пробуем
                }
            }
            throw last ?: RuntimeException("Нейросеть не ответила")
        }

    private fun post(model: String, key: String, body: ByteArray): String {
        val c = URL("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent")
            .openConnection() as HttpURLConnection
        try {
            c.requestMethod = "POST"
            c.connectTimeout = 20_000
            c.readTimeout = 90_000
            c.doOutput = true
            c.setRequestProperty("Content-Type", "application/json")
            c.setRequestProperty("x-goog-api-key", key)
            c.outputStream.use { it.write(body) }
            val code = c.responseCode
            val text = (if (code < 400) c.inputStream else c.errorStream)?.bufferedReader()?.readText() ?: ""
            if (code >= 400) {
                val msg = try { JSONObject(text).getJSONObject("error").getString("message") } catch (_: Exception) { text.take(200) }
                throw GoogleApiException(code, msg)
            }
            return text
        } finally {
            c.disconnect()
        }
    }

    /** Текст ответа модели: candidates[0].content.parts[*].text */
    fun extractText(response: String): String {
        val parts = JSONObject(response).getJSONArray("candidates").getJSONObject(0)
            .getJSONObject("content").getJSONArray("parts")
        return (0 until parts.length()).joinToString("") { parts.getJSONObject(it).optString("text") }
    }

    fun parse(json: String): ReceiptData {
        val clean = json.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        val o = JSONObject(clean)
        val arr = o.optJSONArray("items") ?: JSONArray()
        val items = (0 until arr.length()).map { arr.getJSONObject(it) }.map { i ->
            val sum = i.optDouble("sum", Double.NaN).let { if (it.isNaN()) i.optDouble("price", 0.0) * i.optDouble("qty", 1.0) else it }
            ReceiptItem(
                i.optString("name").trim(), i.optDouble("qty", 1.0).let { if (it.isNaN()) 1.0 else it },
                i.optDouble("price", sum).let { if (it.isNaN()) sum else it }, sum, i.optString("category", "Другое").trim()
            )
        }.filter { it.name.isNotEmpty() && it.sum > 0 }
        val total = o.optDouble("total", Double.NaN).let { if (it.isNaN() || it <= 0) items.sumOf { x -> x.sum } else it }
        return ReceiptData(
            o.optString("store").trim().ifEmpty { "Чек" }, o.optString("date").trim(),
            o.optString("currency").trim().uppercase(), round2(total), o.optString("payment").trim(), items
        )
    }

    private fun round2(v: Double) = BigDecimal(v).setScale(2, RoundingMode.HALF_UP).toDouble()

    /**
     * Сколько записать в каждую категорию, чтобы в сумме вышел ровно итог чека
     * (скидки и округления распределяются пропорционально).
     */
    fun split(items: List<ReceiptItem>, total: Double): LinkedHashMap<String, Double> {
        val raw = items.groupBy { it.category }.mapValues { e -> e.value.sumOf { it.sum } }
            .entries.sortedByDescending { it.value }
        val out = LinkedHashMap<String, Double>()
        val sum = raw.sumOf { it.value }
        if (sum <= 0) return out
        raw.forEach { (k, v) -> out[k] = round2(v * total / sum) }
        val diff = round2(total - out.values.sum())
        if (diff != 0.0) out[raw.first().key] = round2(out.getValue(raw.first().key) + diff)
        return out
    }

    fun itemsToJson(items: List<ReceiptItem>): String = JSONArray(items.map {
        JSONObject().put("name", it.name).put("qty", it.qty).put("price", it.price).put("sum", it.sum).put("category", it.category)
    }).toString()
}
