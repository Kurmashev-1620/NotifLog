package com.kurmashev.moneta.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Onboarding 2.0, шаг 4: проверка ключа Gemini по кнопке «Проверить подключение».
 *
 * Два запроса и только по нажатию (не при каждом открытии ZENI, ТЗ п.12):
 *  1) список моделей — проверяет сам ключ, не тратит лимит генерации;
 *  2) самый короткий запрос к модели сканера — проверяет регион, лимиты, оплату и доступность модели.
 * Ключ уходит только в Google (заголовок x-goog-api-key), в результат и журнал не попадает.
 */
object GeminiCheck {
    enum class Outcome { OK, EMPTY, BAD_KEY, NO_INTERNET, REGION, QUOTA, MODEL_UNAVAILABLE, BILLING, API_DISABLED, TEMPORARY,
        /** Google сам написал, что модель перегружена (STATUS-003: «перегружены» — только когда это подтверждено) */
        OVERLOADED,
        /** Сервер не ответил за отведённое время */
        TIMEOUT, UNKNOWN }

    /** Сбой, который проходит сам: ключ при этом не нужно ни вводить заново, ни создавать новый */
    fun temporary(o: Outcome) = o == Outcome.NO_INTERNET || o == Outcome.QUOTA || o == Outcome.TEMPORARY ||
        o == Outcome.OVERLOADED || o == Outcome.TIMEOUT

    data class Result(val outcome: Outcome, val model: String = "", val detail: String = "") {
        val ok get() = outcome == Outcome.OK
    }

    /** Заголовок, объяснение и что сделать — простыми словами для экрана мастера и ZENI Status */
    data class Text(val title: String, val why: String, val action: String)

    fun text(o: Outcome): Text = when (o) {
        Outcome.OK -> Text("Подключено", "Ключ принят, модель для распознавания чеков отвечает.", "")
        Outcome.EMPTY -> Text("Ключ не вставлен", "Поле ключа пустое.", "Скопируйте ключ в Google AI Studio и вставьте сюда.")
        Outcome.BAD_KEY -> Text("Ключ не принят",
            "Google отклонил ключ: он введён с ошибкой, удалён или отозван в AI Studio.",
            "Скопируйте ключ заново целиком или создайте новый в Google AI Studio.")
        Outcome.NO_INTERNET -> Text("Нет связи с Google",
            "Телефон не смог связаться с серверами Gemini: нет интернета или сеть их блокирует.",
            "Проверьте интернет, отключите VPN или смените сеть и проверьте ещё раз.")
        Outcome.REGION -> Text("Недоступно в вашей стране",
            "Google не обслуживает Gemini API в регионе, из которого идёт запрос.",
            "Сканер заработает из страны, где Gemini доступен. Пока чеки можно вводить вручную.")
        Outcome.QUOTA -> Text("Лимит запросов исчерпан",
            "Бесплатный лимит запросов на сегодня или на минуту закончился. Ключ при этом рабочий.",
            "Подождите и проверьте позже. Чеки встанут в очередь и распознаются, когда лимит восстановится.")
        Outcome.MODEL_UNAVAILABLE -> Text("Модель недоступна",
            "Ключ работает, но модели, которыми ZENI распознаёт чеки, сейчас недоступны для этого ключа.",
            "Проверьте позже. Если не поможет — выберите другую модель в настройках сканера.")
        Outcome.BILLING -> Text("Нужна настройка оплаты в Google",
            "Проект ключа требует подключить оплату в Google Cloud, иначе запросы не выполняются.",
            "Создайте ключ в новом проекте AI Studio с бесплатным уровнем или настройте оплату в Google Cloud.")
        Outcome.API_DISABLED -> Text("Gemini API выключен в проекте",
            "В проекте Google Cloud, к которому относится ключ, не включён Gemini API.",
            "Создайте ключ прямо в Google AI Studio — там API включается сам.")
        Outcome.TEMPORARY -> Text("Временная ошибка сервера Google",
            "Сервер Gemini ответил внутренней ошибкой. Ключ при этом не отклонён.",
            "Ключ вводить заново не нужно. Проверьте ещё раз через пару минут.")
        Outcome.OVERLOADED -> Text("Модель Gemini перегружена",
            "Google ответил, что модель сейчас перегружена. Ключ при этом не отклонён.",
            "Ключ вводить заново не нужно. Проверьте ещё раз через пару минут.")
        Outcome.TIMEOUT -> Text("Google не ответил вовремя",
            "Сервер Gemini не ответил за 30 секунд: медленная сеть или долгий ответ сервера.",
            "Ключ вводить заново не нужно. Проверьте связь и повторите проверку.")
        Outcome.UNKNOWN -> Text("Не удалось проверить",
            "Google ответил непривычной ошибкой.",
            "Проверьте ещё раз позже. Если повторится — пришлите текст ошибки.")
    }

    /** Ключ для показа: первые 4 и последние 4 символа, середина скрыта */
    fun mask(key: String): String {
        val k = key.trim()
        if (k.isEmpty()) return ""
        if (k.length <= 8) return "•".repeat(k.length)
        return k.take(4) + "•".repeat(6) + k.takeLast(4)
    }

    /** Похоже ли на ключ Gemini: без пробелов, разумной длины. Окончательно решает только Google */
    fun looksLikeKey(key: String): Boolean {
        val k = key.trim()
        return k.length in 20..200 && k.none { it.isWhitespace() }
    }

    /**
     * Ошибка HTTP от Gemini API → понятная причина. code — код ответа, status — поле error.status (RESOURCE_EXHAUSTED…),
     * message — текст ошибки Google. Чистая функция — проверяется тестами.
     */
    fun classify(code: Int, status: String, message: String): Outcome {
        val m = message.lowercase()
        val st = status.uppercase()
        return when {
            m.contains("location is not supported") || m.contains("not available in your country") ||
                m.contains("unsupported location") -> Outcome.REGION
            code == 429 || st == "RESOURCE_EXHAUSTED" -> Outcome.QUOTA
            m.contains("api key not valid") || m.contains("api_key_invalid") || m.contains("api key expired") ||
                m.contains("api key was reported as leaked") || m.contains("key has been revoked") ||
                st == "UNAUTHENTICATED" || code == 401 -> Outcome.BAD_KEY
            m.contains("billing") -> Outcome.BILLING
            m.contains("has not been used in project") || m.contains("is disabled") || m.contains("service_disabled") ||
                m.contains("api has not been used") -> Outcome.API_DISABLED
            code == 404 || st == "NOT_FOUND" || m.contains("is not found") || m.contains("not supported for generatecontent") -> Outcome.MODEL_UNAVAILABLE
            code == 403 || st == "PERMISSION_DENIED" -> Outcome.BAD_KEY
            m.contains("overloaded") -> Outcome.OVERLOADED
            st == "DEADLINE_EXCEEDED" || code == 504 -> Outcome.TIMEOUT
            code >= 500 || st == "UNAVAILABLE" || st == "INTERNAL" -> Outcome.TEMPORARY
            else -> Outcome.UNKNOWN
        }
    }

    /** Сетевая ошибка → нет связи или временный сбой */
    fun classify(e: java.io.IOException): Outcome = when (e) {
        is java.net.SocketTimeoutException -> Outcome.TIMEOUT
        else -> Outcome.NO_INTERNET
    }

    private class ApiError(val code: Int, val status: String, msg: String) : Exception(msg) {
        /** Для ZENI Status: что именно ответил Google — код, статус, текст (ключа в ответе нет) */
        val detail get() = "HTTP $code" + (if (status.isNotBlank()) " $status" else "") + ": " + (message ?: "").take(200)
    }

    private const val API = "https://generativelanguage.googleapis.com/v1beta"

    private fun call(method: String, url: String, key: String, body: String?): String {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.requestMethod = method
            c.connectTimeout = 15_000
            c.readTimeout = 30_000
            c.setRequestProperty("x-goog-api-key", key)
            if (body != null) {
                c.doOutput = true
                c.setRequestProperty("Content-Type", "application/json")
                c.outputStream.use { it.write(body.toByteArray()) }
            }
            val code = c.responseCode
            val text = (if (code < 400) c.inputStream else c.errorStream)?.bufferedReader()?.readText() ?: ""
            if (code >= 400) {
                val err = try { JSONObject(text).getJSONObject("error") } catch (_: Exception) { null }
                throw ApiError(code, err?.optString("status").orEmpty(), err?.optString("message")?.takeIf { it.isNotBlank() } ?: text.take(200))
            }
            return text
        } finally { c.disconnect() }
    }

    /** Модели, которые предлагаем проверить: выбранная владельцем, затем стандартные сканера */
    fun candidates(chosen: String, available: Set<String>): List<String> {
        val all = (listOf(chosen.trim()).filter { it.isNotBlank() } + com.kurmashev.moneta.receipt.ReceiptAi.DEFAULT_MODELS).distinct()
        if (available.isEmpty()) return all
        // сначала те, что есть в списке моделей ключа; псевдонимы (…-latest) в списке бывают не всегда — их в конец
        return all.filter { it in available } + all.filter { it !in available }
    }

    suspend fun check(key0: String, chosenModel: String): Result = withContext(Dispatchers.IO) {
        val key = key0.trim()
        if (key.isEmpty()) return@withContext Result(Outcome.EMPTY)
        // 1) ключ: список моделей
        val available = try {
            val arr = JSONObject(call("GET", "$API/models?pageSize=200", key, null)).optJSONArray("models")
            (0 until (arr?.length() ?: 0)).mapNotNull { arr!!.getJSONObject(it).optString("name").removePrefix("models/").takeIf { n -> n.isNotBlank() } }.toSet()
        } catch (e: ApiError) { return@withContext Result(classify(e.code, e.status, e.message ?: ""), detail = e.detail) }
        catch (e: java.io.IOException) { return@withContext Result(classify(e), detail = e.javaClass.simpleName) }
        catch (e: Exception) { return@withContext Result(Outcome.UNKNOWN, detail = e.message ?: "") }

        // 2) короткий запрос к модели сканера
        val body = JSONObject()
            .put("contents", org.json.JSONArray().put(JSONObject().put("parts", org.json.JSONArray().put(JSONObject().put("text", "Ответь: ok")))))
            .put("generationConfig", JSONObject().put("maxOutputTokens", 8))
            .toString()
        var last = Result(Outcome.MODEL_UNAVAILABLE)
        for (model in candidates(chosenModel, available)) {
            try {
                call("POST", "$API/models/$model:generateContent", key, body)
                return@withContext Result(Outcome.OK, model)
            } catch (e: ApiError) {
                val o = classify(e.code, e.status, e.message ?: "")
                last = Result(o, model, e.detail)
                // модель недоступна или перегружена — пробуем следующую; остальное (ключ, регион, оплата) от модели не зависит
                if (o != Outcome.MODEL_UNAVAILABLE && o != Outcome.TEMPORARY && o != Outcome.OVERLOADED && o != Outcome.QUOTA) return@withContext last
            } catch (e: java.io.IOException) {
                return@withContext Result(classify(e), model, e.javaClass.simpleName)
            }
        }
        last
    }
}
