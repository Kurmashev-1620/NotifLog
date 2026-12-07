package com.kurmashev.moneta.knowledge

import org.json.JSONArray
import org.json.JSONObject

/*
 * Репозиторий базы знаний: каждое изменение — вместе с записью в журнал kn_log (одна транзакция),
 * мягкое удаление, источники и статусы сведений по полям.
 * Главное правило слияния: сведение, подтверждённое владельцем, не перезаписывается более поздним
 * предположением Gemini, найденным в интернете или даже напечатанным — только другим подтверждением владельца.
 * Решается по статусу каждого поля, а не по одному updatedAt.
 */
class KnowledgeRepo(val kn: KnowledgeDao, private val tx: suspend (suspend () -> Unit) -> Unit) {

    companion object {
        fun newId(prefix: String) = prefix + java.util.UUID.randomUUID().toString()
        fun now() = System.currentTimeMillis()

        /** Факты по полям: {поле: {status, src, at}} */
        fun facts(json: String): JSONObject = try { JSONObject(json.ifBlank { "{}" }) } catch (_: Exception) { JSONObject() }

        /**
         * Можно ли записать значение поля со статусом incoming поверх существующего.
         * Пустое (null) поле заполняется всегда. Подтверждённое владельцем меняет только владелец.
         */
        fun canOverwrite(existingValue: Any?, existingStatus: String?, incomingStatus: String): Boolean {
            if (existingValue == null) return true
            if (existingStatus == KnStatus.USER) return incomingStatus == KnStatus.USER
            return KnStatus.rank(incomingStatus) >= KnStatus.rank(existingStatus)
        }

        fun addSource(json: String, src: String, ref: String?, at: Long): String {
            val a = try { JSONArray(json.ifBlank { "[]" }) } catch (_: Exception) { JSONArray() }
            for (i in 0 until a.length()) { val o = a.optJSONObject(i); if (o?.optString("src") == src && o.optString("ref") == (ref ?: "")) return a.toString() }
            a.put(JSONObject().put("src", src).put("ref", ref ?: "").put("at", at))
            return a.toString()
        }

        internal val PRODUCT_FIELDS = listOf("nameUser", "brand", "model", "article", "articleScope", "barcode", "productType", "purpose",
            "taxonId", "variant", "massG", "volumeMl", "packCount", "packSize", "unit")
        internal fun pGet(p: KnProduct, f: String): Any? = when (f) {
            "nameUser" -> p.nameUser; "brand" -> p.brand; "model" -> p.model; "article" -> p.article; "articleScope" -> p.articleScope
            "barcode" -> p.barcode; "productType" -> p.productType; "purpose" -> p.purpose; "taxonId" -> p.taxonId; "variant" -> p.variant
            "massG" -> p.massG; "volumeMl" -> p.volumeMl; "packCount" -> p.packCount; "packSize" -> p.packSize; "unit" -> p.unit; else -> null
        }
        internal fun pSet(p: KnProduct, f: String, v: Any?): KnProduct = when (f) {
            "nameUser" -> p.copy(nameUser = v as String?); "brand" -> p.copy(brand = v as String?); "model" -> p.copy(model = v as String?)
            "article" -> p.copy(article = v as String?); "articleScope" -> p.copy(articleScope = v as String?); "barcode" -> p.copy(barcode = v as String?)
            "productType" -> p.copy(productType = v as String?); "purpose" -> p.copy(purpose = v as String?); "taxonId" -> p.copy(taxonId = v as String?)
            "variant" -> p.copy(variant = v as String?); "massG" -> p.copy(massG = v as Double?); "volumeMl" -> p.copy(volumeMl = v as Double?)
            "packCount" -> p.copy(packCount = v as Int?); "packSize" -> p.copy(packSize = v as String?); "unit" -> p.copy(unit = v as String?)
            else -> p
        }

        /**
         * Слить сведения о товаре: incoming — новые сведения со статусом incomingStatus (по всем непустым полям).
         * Возвращает обновлённую карточку; поля, подтверждённые владельцем, остаются как были.
         */
        fun mergeProduct(existing: KnProduct, incoming: KnProduct, incomingStatus: String, src: String, at: Long): KnProduct {
            var out = existing
            val f = facts(existing.factsJson)
            for (field in PRODUCT_FIELDS) {
                val v = pGet(incoming, field) ?: continue
                val cur = pGet(existing, field)
                val st = f.optJSONObject(field)?.optString("status")?.ifEmpty { null } ?: if (cur != null) existing.status else null
                if (cur == v) continue
                if (canOverwrite(cur, st, incomingStatus)) {
                    out = pSet(out, field, v)
                    f.put(field, JSONObject().put("status", incomingStatus).put("src", src).put("at", at))
                }
            }
            val status = if (KnStatus.rank(incomingStatus) > KnStatus.rank(existing.status) && incomingStatus != KnStatus.AMBIGUOUS) incomingStatus else existing.status
            return out.copy(factsJson = f.toString(), status = status, sourcesJson = addSource(existing.sourcesJson, src, null, at), updatedAt = at)
        }

        /** То же для продавца (поля профиля) */
        internal val MERCHANT_FIELDS = listOf("legalName", "businessType", "country", "city", "address", "website", "chainId", "parentId")
        internal fun mGet(m: KnMerchant, f: String): String? = when (f) {
            "legalName" -> m.legalName; "businessType" -> m.businessType; "country" -> m.country; "city" -> m.city
            "address" -> m.address; "website" -> m.website; "chainId" -> m.chainId; "parentId" -> m.parentId; else -> null
        }
        internal fun mSet(m: KnMerchant, f: String, v: String?): KnMerchant = when (f) {
            "legalName" -> m.copy(legalName = v); "businessType" -> m.copy(businessType = v); "country" -> m.copy(country = v); "city" -> m.copy(city = v)
            "address" -> m.copy(address = v); "website" -> m.copy(website = v); "chainId" -> m.copy(chainId = v); "parentId" -> m.copy(parentId = v); else -> m
        }
        fun mergeMerchant(existing: KnMerchant, incoming: KnMerchant, incomingStatus: String, src: String, at: Long): KnMerchant {
            var out = existing
            val f = facts(existing.factsJson)
            for (field in MERCHANT_FIELDS) {
                val v = mGet(incoming, field) ?: continue
                val cur = mGet(existing, field)
                if (cur == v) continue
                val st = f.optJSONObject(field)?.optString("status")?.ifEmpty { null } ?: if (cur != null) existing.status else null
                if (canOverwrite(cur, st, incomingStatus)) {
                    out = mSet(out, field, v); f.put(field, JSONObject().put("status", incomingStatus).put("src", src).put("at", at))
                }
            }
            val status = if (KnStatus.rank(incomingStatus) > KnStatus.rank(existing.status)) incomingStatus else existing.status
            return out.copy(factsJson = f.toString(), status = status, sourcesJson = addSource(existing.sourcesJson, src, null, at), updatedAt = at)
        }

        fun js(any: Any?): String? = KnJson.any(any)
    }

    private suspend fun log(entity: String, id: String, action: String, before: Any?, after: Any?, actor: String) =
        kn.insertLog(KnLog(newId("l-"), now(), entity, id, action, js(before), js(after), actor))

    // ---------------- продавцы ----------------

    suspend fun saveMerchant(before: KnMerchant?, after: KnMerchant, actor: String, action: String? = null) = tx {
        kn.upsertMerchant(after)
        log("merchant", after.id, action ?: if (before == null) "create" else if (after.deleted && !before.deleted) "delete" else "update", before, after, actor)
    }

    suspend fun addMerchantAlias(a: KnMerchantAlias, actor: String) = tx {
        kn.upsertMerchantAlias(a); log("merchant_alias", a.merchantId, "create", null, a, actor)
    }

    /** Мягкое удаление продавца — вместе с его написаниями (они перестают находиться) */
    suspend fun deleteMerchant(id: String, actor: String = "user") = tx {
        val m = kn.merchant(id) ?: return@tx
        val t = now()
        kn.upsertMerchant(m.copy(deleted = true, updatedAt = t))
        kn.aliasesOfMerchant(id).forEach { kn.upsertMerchantAlias(it.copy(deleted = true, updatedAt = t)) }
        log("merchant", id, "delete", m, null, actor)
    }

    // ---------------- товары ----------------

    suspend fun saveProduct(before: KnProduct?, after: KnProduct, actor: String, action: String? = null) = tx {
        kn.upsertProduct(after)
        log("product", after.id, action ?: if (before == null) "create" else "update", before, after, actor)
    }

    suspend fun addProductAlias(a: KnProductAlias, actor: String) = tx {
        kn.upsertProductAlias(a); log("product_alias", a.productId, "create", null, a, actor)
    }

    /** Сведения о товаре от источника (чек / Gemini / интернет / владелец) — слиянием по статусам полей */
    suspend fun updateProductFacts(id: String, incoming: KnProduct, status: String, src: String, actor: String): KnProduct? {
        var out: KnProduct? = null
        tx {
            val cur = kn.product(id) ?: return@tx
            val merged = mergeProduct(cur, incoming, status, src, now())
            if (merged != cur) {
                kn.upsertProduct(merged)
                log("product", id, if (status == KnStatus.USER) "confirm" else "update", cur, merged, actor)
            }
            out = merged
        }
        return out
    }

    suspend fun deleteProduct(id: String, actor: String = "user") = tx {
        val p = kn.product(id) ?: return@tx
        val t = now()
        kn.upsertProduct(p.copy(deleted = true, updatedAt = t))
        kn.aliasesOfProduct(id).forEach { kn.upsertProductAlias(it.copy(deleted = true, updatedAt = t)) }
        log("product", id, "delete", p, null, actor)
    }

    // ---------------- группы ----------------

    suspend fun saveTaxon(before: KnTaxon?, after: KnTaxon, actor: String) = tx {
        kn.upsertTaxon(after); log("taxon", after.id, if (before == null) "create" else "update", before, after, actor)
    }

    // ---------------- правила ----------------

    suspend fun saveRule(before: KnRule?, after: KnRule, actor: String, action: String? = null) = tx {
        kn.upsertRule(after)
        log("rule", after.id, action ?: when {
            before == null -> "create"
            after.deleted && !before.deleted -> "delete"
            before.active && !after.active -> "disable"
            !before.active && after.active -> "enable"
            !before.confirmed && after.confirmed -> "confirm"
            else -> "update"
        }, before, after, actor)
    }

    suspend fun setRuleActive(id: String, active: Boolean) { val r = kn.rule(id) ?: return; saveRule(r, r.copy(active = active, updatedAt = now()), "user") }
    suspend fun deleteRule(id: String) { val r = kn.rule(id) ?: return; saveRule(r, r.copy(deleted = true, updatedAt = now()), "user") }
    suspend fun confirmRule(id: String) { val r = kn.rule(id) ?: return; saveRule(r, r.copy(confirmed = true, updatedAt = now()), "user") }
}
