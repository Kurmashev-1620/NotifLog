package com.kurmashev.moneta.knowledge

import org.json.JSONObject

/** JSON записей базы знаний — для журнала и резервной копии zeni-knowledge.json. null хранится как null. */
object KnJson {
    private fun JSONObject.s(k: String): String? = if (!has(k) || isNull(k)) null else getString(k)
    private fun JSONObject.d(k: String): Double? = if (!has(k) || isNull(k)) null else optDouble(k).takeIf { !it.isNaN() }
    private fun JSONObject.i(k: String): Int? = if (!has(k) || isNull(k)) null else optInt(k)
    private fun JSONObject.l(k: String): Long? = if (!has(k) || isNull(k)) null else optLong(k)
    private fun n(v: Any?): Any = v ?: JSONObject.NULL

    fun merchant(m: KnMerchant) = JSONObject().put("id", m.id).put("name", m.name).put("norm", m.norm).put("legalName", n(m.legalName))
        .put("businessType", n(m.businessType)).put("country", n(m.country)).put("city", n(m.city)).put("address", n(m.address))
        .put("website", n(m.website)).put("chainId", n(m.chainId)).put("parentId", n(m.parentId)).put("assortmentJson", m.assortmentJson)
        .put("status", m.status).put("sourcesJson", m.sourcesJson).put("factsJson", m.factsJson).put("firstSeen", m.firstSeen)
        .put("updatedAt", m.updatedAt).put("lastResearch", n(m.lastResearch)).put("deleted", m.deleted)
    fun merchant(o: JSONObject) = KnMerchant(o.getString("id"), o.getString("name"), o.optString("norm"), o.s("legalName"), o.s("businessType"),
        o.s("country"), o.s("city"), o.s("address"), o.s("website"), o.s("chainId"), o.s("parentId"), o.optString("assortmentJson", "[]"),
        o.optString("status", KnStatus.GUESS), o.optString("sourcesJson", "[]"), o.optString("factsJson", "{}"), o.optLong("firstSeen"),
        o.optLong("updatedAt"), o.l("lastResearch"), o.optBoolean("deleted"))

    fun merchantAlias(a: KnMerchantAlias) = JSONObject().put("norm", a.norm).put("merchantId", a.merchantId).put("alias", a.alias)
        .put("source", a.source).put("createdAt", a.createdAt).put("updatedAt", a.updatedAt).put("deleted", a.deleted)
    fun merchantAlias(o: JSONObject) = KnMerchantAlias(o.getString("norm"), o.getString("merchantId"), o.optString("alias"),
        o.optString("source", KnStatus.PRINTED), o.optLong("createdAt"), o.optLong("updatedAt"), o.optBoolean("deleted"))

    fun product(p: KnProduct) = JSONObject().put("id", p.id).put("rawName", p.rawName).put("norm", p.norm).put("nameUser", n(p.nameUser))
        .put("brand", n(p.brand)).put("model", n(p.model)).put("article", n(p.article)).put("articleScope", n(p.articleScope))
        .put("barcode", n(p.barcode)).put("productType", n(p.productType)).put("purpose", n(p.purpose)).put("taxonId", n(p.taxonId))
        .put("variant", n(p.variant)).put("massG", n(p.massG)).put("volumeMl", n(p.volumeMl)).put("packCount", n(p.packCount))
        .put("packSize", n(p.packSize)).put("unit", n(p.unit)).put("status", p.status).put("sourcesJson", p.sourcesJson)
        .put("factsJson", p.factsJson).put("createdAt", p.createdAt).put("updatedAt", p.updatedAt).put("deleted", p.deleted)
    fun product(o: JSONObject) = KnProduct(o.getString("id"), o.optString("rawName"), o.optString("norm"), o.s("nameUser"), o.s("brand"),
        o.s("model"), o.s("article"), o.s("articleScope"), o.s("barcode"), o.s("productType"), o.s("purpose"), o.s("taxonId"), o.s("variant"),
        o.d("massG"), o.d("volumeMl"), o.i("packCount"), o.s("packSize"), o.s("unit"), o.optString("status", KnStatus.GUESS),
        o.optString("sourcesJson", "[]"), o.optString("factsJson", "{}"), o.optLong("createdAt"), o.optLong("updatedAt"), o.optBoolean("deleted"))

    fun productAlias(a: KnProductAlias) = JSONObject().put("norm", a.norm).put("merchantId", a.merchantId).put("productId", a.productId)
        .put("alias", a.alias).put("source", a.source).put("createdAt", a.createdAt).put("updatedAt", a.updatedAt).put("deleted", a.deleted)
    fun productAlias(o: JSONObject) = KnProductAlias(o.getString("norm"), o.optString("merchantId"), o.getString("productId"), o.optString("alias"),
        o.optString("source", KnStatus.PRINTED), o.optLong("createdAt"), o.optLong("updatedAt"), o.optBoolean("deleted"))

    fun taxon(t: KnTaxon) = JSONObject().put("id", t.id).put("parentId", n(t.parentId)).put("nameRu", t.nameRu).put("nameEn", n(t.nameEn))
        .put("builtin", t.builtin).put("status", t.status).put("sort", t.sort).put("updatedAt", t.updatedAt).put("deleted", t.deleted)
    fun taxon(o: JSONObject) = KnTaxon(o.getString("id"), o.s("parentId"), o.getString("nameRu"), o.s("nameEn"), o.optBoolean("builtin"),
        o.optString("status", KnStatus.USER), o.optInt("sort"), o.optLong("updatedAt"), o.optBoolean("deleted"))

    fun rule(r: KnRule) = JSONObject().put("id", r.id).put("scope", r.scope).put("productId", n(r.productId)).put("productType", n(r.productType))
        .put("taxonId", n(r.taxonId)).put("merchantId", n(r.merchantId)).put("categoryId", r.categoryId).put("subcategoryId", n(r.subcategoryId))
        .put("priority", r.priority).put("active", r.active).put("confirmed", r.confirmed).put("createdAt", r.createdAt)
        .put("updatedAt", r.updatedAt).put("note", r.note).put("deleted", r.deleted)
    fun rule(o: JSONObject) = KnRule(o.getString("id"), o.getString("scope"), o.s("productId"), o.s("productType"), o.s("taxonId"), o.s("merchantId"),
        o.getString("categoryId"), o.s("subcategoryId"), o.optInt("priority"), o.optBoolean("active", true), o.optBoolean("confirmed"),
        o.optLong("createdAt"), o.optLong("updatedAt"), o.optString("note"), o.optBoolean("deleted"))

    fun log(l: KnLog) = JSONObject().put("id", l.id).put("at", l.at).put("entity", l.entity).put("entityId", l.entityId).put("action", l.action)
        .put("beforeJson", n(l.beforeJson)).put("afterJson", n(l.afterJson)).put("actor", l.actor)
    fun log(o: JSONObject) = KnLog(o.getString("id"), o.optLong("at"), o.optString("entity"), o.optString("entityId"), o.optString("action"),
        o.s("beforeJson"), o.s("afterJson"), o.optString("actor", "backup"))

    /** Любая запись базы знаний → JSON-строка для журнала */
    fun any(v: Any?): String? = when (v) {
        null -> null
        is KnMerchant -> merchant(v).toString(); is KnMerchantAlias -> merchantAlias(v).toString()
        is KnProduct -> product(v).toString(); is KnProductAlias -> productAlias(v).toString()
        is KnTaxon -> taxon(v).toString(); is KnRule -> rule(v).toString()
        else -> v.toString()
    }
}
