package com.kurmashev.moneta.data

import androidx.room.withTransaction
import org.json.JSONArray
import org.json.JSONObject

/** Полная копия данных в JSON (скрытая папка на Google Диске) и восстановление слиянием */
object Backup {
    /** Версия формата, которую понимает это приложение */
    const val VERSION = 8


    fun toJson(
        base: String, accounts: List<AccountEntity>, categories: List<CategoryEntity>,
        ops: List<OperationEntity>, transfers: List<TransferEntity>,
        trips: List<TripEntity> = emptyList(), budgets: List<BudgetEntity> = emptyList(), recurring: List<RecurringEntity> = emptyList(),
        receipts: List<ReceiptEntity> = emptyList(),
        dupDecisions: Map<String, String> = emptyMap(),
        merchantRules: List<MerchantRuleEntity> = emptyList(),
        sourceRules: List<SourceRuleEntity> = emptyList(),
        settings: Map<String, String> = emptyMap(),
        generation: String = ""
    ): String {
        val o = JSONObject()
        // v8 (1.7): generation — поколение набора копий (финансы + знания + манифест, zeni-manifest)
        // v7 (1.6.8): пользовательские настройки (выбранная иконка приложения)
        // v6 (1.6.7): правила «продавец → категория» и «приложение банка → счёт» — раньше терялись при переустановке
        // v5: решения «разные покупки» (RECEIPT-002) и исходный ответ распознавания у чеков
        o.put("app", "ZENI"); o.put("version", 8); o.put("generation", generation); o.put("base", base); o.put("created", System.currentTimeMillis())
        o.put("accounts", JSONArray(accounts.map { a ->
            JSONObject().put("id", a.id).put("name", a.name).put("currency", a.currency)
                .put("initialBalance", a.initialBalance).put("icon", a.icon).put("color", a.color)
                .put("hidden", a.hidden).put("sort", a.sort).put("updatedAt", a.updatedAt).put("deleted", a.deleted)
                .put("aliases", a.aliases).put("kind", a.kind).put("favorite", a.favorite)
        }))
        o.put("categories", JSONArray(categories.map { c ->
            JSONObject().put("id", c.id).put("name", c.name).put("type", c.type).put("icon", c.icon)
                .put("color", c.color).put("parentId", c.parentId ?: JSONObject.NULL).put("sort", c.sort)
                .put("updatedAt", c.updatedAt).put("deleted", c.deleted)
        }))
        o.put("operations", JSONArray(ops.map { p ->
            JSONObject().put("id", p.id).put("type", p.type).put("amount", p.amount).put("currency", p.currency)
                .put("amountBase", p.amountBase).put("rate", p.rate).put("accountId", p.accountId)
                .put("categoryId", p.categoryId).put("date", p.date).put("comment", p.comment).put("tags", p.tags)
                .put("source", p.source).put("receiptId", p.receiptId ?: JSONObject.NULL)
                .put("updatedAt", p.updatedAt).put("deleted", p.deleted).put("rateManual", p.rateManual)
                .put("importKey", p.importKey ?: JSONObject.NULL).put("tripId", p.tripId ?: JSONObject.NULL)
        }))
        o.put("transfers", JSONArray(transfers.map { t ->
            JSONObject().put("id", t.id).put("fromAccountId", t.fromAccountId).put("toAccountId", t.toAccountId)
                .put("fromAmount", t.fromAmount).put("toAmount", t.toAmount).put("date", t.date)
                .put("comment", t.comment).put("updatedAt", t.updatedAt).put("deleted", t.deleted)
                .put("importKey", t.importKey ?: JSONObject.NULL)
        }))
        o.put("trips", JSONArray(trips.map { t ->
            JSONObject().put("id", t.id).put("name", t.name).put("country", t.country).put("currency", t.currency)
                .put("start", t.start).put("end", t.end ?: JSONObject.NULL).put("updatedAt", t.updatedAt).put("deleted", t.deleted)
        }))
        o.put("budgets", JSONArray(budgets.map { b ->
            JSONObject().put("id", b.id).put("categoryId", b.categoryId ?: JSONObject.NULL).put("tripId", b.tripId ?: JSONObject.NULL)
                .put("amount", b.amount).put("currency", b.currency).put("updatedAt", b.updatedAt).put("deleted", b.deleted)
        }))
        // v3: чеки (данные и позиции со связями на операции; само фото — на Google Диске по driveFileId)
        o.put("receipts", JSONArray(receipts.map { r ->
            JSONObject().put("id", r.id).put("date", r.date).put("store", r.store).put("total", r.total).put("currency", r.currency)
                .put("accountId", r.accountId).put("itemsJson", r.itemsJson).put("driveFileId", r.driveFileId ?: JSONObject.NULL)
                .put("status", r.status).put("checksum", r.checksum).put("createdAt", r.createdAt)
                .put("resultJson", r.resultJson).put("model", r.model)
                .put("updatedAt", r.updatedAt).put("deleted", r.deleted)
        }))
        o.put("recurring", JSONArray(recurring.map { r ->
            JSONObject().put("id", r.id).put("name", r.name).put("type", r.type).put("amount", r.amount).put("currency", r.currency)
                .put("accountId", r.accountId).put("categoryId", r.categoryId).put("period", r.period).put("nextDate", r.nextDate)
                .put("remind", r.remind).put("updatedAt", r.updatedAt).put("deleted", r.deleted)
        }))
        o.put("dupDecisions", JSONObject(dupDecisions))
        o.put("merchantRules", JSONArray(merchantRules.map { r ->
            JSONObject().put("merchant", r.merchant).put("type", r.type).put("categoryId", r.categoryId)
        }))
        o.put("sourceRules", JSONArray(sourceRules.map { r ->
            JSONObject().put("sourceKey", r.sourceKey).put("name", r.name).put("accountId", r.accountId ?: JSONObject.NULL).put("trust", r.trust)
        }))
        o.put("settings", JSONObject(settings))
        return o.toString()
    }

    data class Content(
        val base: String, val accounts: List<AccountEntity>, val categories: List<CategoryEntity>,
        val ops: List<OperationEntity>, val transfers: List<TransferEntity>,
        val trips: List<TripEntity> = emptyList(), val budgets: List<BudgetEntity> = emptyList(),
        val recurring: List<RecurringEntity> = emptyList(),
        val receipts: List<ReceiptEntity> = emptyList(),
        val dupDecisions: Map<String, String> = emptyMap(),
        val merchantRules: List<MerchantRuleEntity> = emptyList(),
        val sourceRules: List<SourceRuleEntity> = emptyList(),
        val version: Int = 0,
        val settings: Map<String, String> = emptyMap(),
        val generation: String = ""
    )

    private fun JSONObject.strOrNull(k: String): String? = if (isNull(k) || !has(k)) null else getString(k)
    private fun <T> JSONArray?.list(f: (JSONObject) -> T): List<T> =
        if (this == null) emptyList() else (0 until length()).map { f(getJSONObject(it)) }

    fun fromJson(s: String): Content {
        val o = JSONObject(s)
        return Content(
            o.optString("base", ""),
            o.optJSONArray("accounts").list { a ->
                AccountEntity(a.getString("id"), a.getString("name"), a.getString("currency"), a.optDouble("initialBalance", 0.0),
                    a.optString("icon", "wallet"), a.optLong("color", 0xFF5CC8A0), a.optBoolean("hidden"), a.optInt("sort"),
                    a.optLong("updatedAt"), a.optBoolean("deleted"), a.optString("aliases", ""),
                    // v4: тип и избранное; в копиях v1–v3 их нет — «Не указан» и не избранный
                    a.optString("kind", ""), a.optBoolean("favorite", false))
            },
            o.optJSONArray("categories").list { c ->
                CategoryEntity(c.getString("id"), c.getString("name"), c.getString("type"), c.optString("icon", "other"),
                    c.optLong("color", 0xFF9AA5A0), c.strOrNull("parentId"), c.optInt("sort"), c.optLong("updatedAt"), c.optBoolean("deleted"))
            },
            o.optJSONArray("operations").list { p ->
                OperationEntity(p.getString("id"), p.getString("type"), p.getDouble("amount"), p.getString("currency"),
                    p.getDouble("amountBase"), p.optDouble("rate", 1.0), p.getString("accountId"), p.getString("categoryId"),
                    p.getLong("date"), p.optString("comment", ""), p.optString("tags", ""), p.optString("source", Source.MANUAL),
                    p.strOrNull("receiptId"), p.optLong("updatedAt"), p.optBoolean("deleted"), p.optBoolean("rateManual"),
                    p.strOrNull("importKey"), p.strOrNull("tripId"))
            },
            o.optJSONArray("transfers").list { t ->
                TransferEntity(t.getString("id"), t.getString("fromAccountId"), t.getString("toAccountId"),
                    t.getDouble("fromAmount"), t.getDouble("toAmount"), t.getLong("date"), t.optString("comment", ""),
                    t.optLong("updatedAt"), t.optBoolean("deleted"), t.strOrNull("importKey"))
            },
            o.optJSONArray("trips").list { t ->
                TripEntity(t.getString("id"), t.getString("name"), t.optString("country"), t.getString("currency"), t.getLong("start"),
                    if (t.isNull("end")) null else t.optLong("end"), t.optLong("updatedAt"), t.optBoolean("deleted"))
            },
            o.optJSONArray("budgets").list { b ->
                BudgetEntity(b.getString("id"), b.strOrNull("categoryId"), b.strOrNull("tripId"), b.getDouble("amount"),
                    b.getString("currency"), b.optLong("updatedAt"), b.optBoolean("deleted"))
            },
            o.optJSONArray("recurring").list { r ->
                RecurringEntity(r.getString("id"), r.getString("name"), r.optString("type", OpType.EXPENSE), r.getDouble("amount"),
                    r.getString("currency"), r.getString("accountId"), r.getString("categoryId"), r.optString("period", "month"),
                    r.getLong("nextDate"), r.optBoolean("remind", true), r.optLong("updatedAt"), r.optBoolean("deleted"))
            },
            o.optJSONArray("receipts").list { r ->
                ReceiptEntity(id = r.getString("id"), date = r.getLong("date"), store = r.optString("store"), total = r.optDouble("total", 0.0),
                    currency = r.optString("currency"), accountId = r.optString("accountId"), imagePath = "",
                    itemsJson = r.optString("itemsJson", "[]"), driveFileId = r.strOrNull("driveFileId"),
                    updatedAt = r.optLong("updatedAt"), deleted = r.optBoolean("deleted"),
                    status = r.optString("status", ReceiptStatus.CONFIRMED), checksum = r.optString("checksum"), createdAt = r.optLong("createdAt"),
                    resultJson = r.optString("resultJson", ""), model = r.optString("model", ""))
            },
            o.optJSONObject("dupDecisions")?.let { d -> d.keys().asSequence().associateWith { d.getString(it) } } ?: emptyMap(),
            // v6; в копиях v1–v5 правил нет — пустые списки
            o.optJSONArray("merchantRules").list { r ->
                MerchantRuleEntity(r.getString("merchant"), r.getString("type"), r.getString("categoryId"))
            }.filter { it.merchant.isNotBlank() },
            o.optJSONArray("sourceRules").list { r ->
                SourceRuleEntity(r.getString("sourceKey"), r.optString("name"), r.strOrNull("accountId"), r.optInt("trust", 1))
            }.filter { it.sourceKey.isNotBlank() },
            o.optInt("version", 1),
            o.optJSONObject("settings")?.let { d -> d.keys().asSequence().associateWith { d.optString(it) } } ?: emptyMap(),
            o.optString("generation", "")
        )
    }

    /**
     * Настройки для раздела settings копии: иконка приложения, режимы поездок, «Мой прогресс», оформление (в т.ч. порядок
     * и свёрнутость счетов), метки назначения, настройки приложения (белый список), Icon Studio, свой период, свои фото-иконки.
     * Ключи и пароли сюда не попадают.
     */
    fun currentSettings(): Map<String, String> {
        val app = com.kurmashev.moneta.MonetaApp.instance
        return listOfNotNull(com.kurmashev.moneta.ui.AppIcons.savedId(app)?.let { "appIcon" to it },
            app.prefs.tripRules.takeIf { it.isNotBlank() }?.let { "tripRules" to it },
            PrefsBackup.GAME to PrefsBackup.export(app, PrefsBackup.GAME),
            PrefsBackup.APPEARANCE to PrefsBackup.export(app, PrefsBackup.APPEARANCE),
            Purpose.PREFS to Purpose.export(app),
            PrefsBackup.APP to PrefsBackup.export(app, PrefsBackup.APP, PrefsBackup.APP_KEYS),
            PrefsBackup.ICONSTUDIO to PrefsBackup.export(app, PrefsBackup.ICONSTUDIO),
            PrefsBackup.PERIOD to PrefsBackup.export(app, PrefsBackup.PERIOD),
            PrefsBackup.ICON_FILES to PrefsBackup.exportIconFiles(app)).toMap()
    }

    /**
     * Полное восстановление (замена данных телефона данными копии). Вызывать только после того, как текущее состояние
     * сохранено отдельной копией. В одной транзакции: счета, категории, операции, переводы, поездки, бюджеты, регулярные
     * платежи и правила стираются и берутся из копии (вместе с порядком счетов и категорий); база знаний о продавцах и
     * товарах — тоже из копии (группы и журнал остаются). Чеки телефона остаются, недостающие добавляются из копии.
     * Правила, которых нет в копии (заведены уже на этом телефоне), сохраняются: категория ищется по названию.
     * Возвращает число восстановленных записей и отчёт базы знаний (null — знаний нет или копия знаний не прошла проверку).
     */
    suspend fun replaceAll(db: AppDb, c: Content, knText: String?): Pair<Int, com.kurmashev.moneta.knowledge.KnowledgeBackup.Report?> {
        val dao = db.dao()
        var n = 0
        var rep: com.kurmashev.moneta.knowledge.KnowledgeBackup.Report? = null
        db.withTransaction {
            val curCats = dao.categoriesOnce().associateBy { it.id }
            val backupCats = c.categories.filter { !it.deleted }
            val haveM = c.merchantRules.map { it.merchant to it.type }.toHashSet()
            val extraM = dao.merchantRulesOnce().filter { (it.merchant to it.type) !in haveM }.map { r ->
                val name = curCats[r.categoryId]?.name
                val target = backupCats.firstOrNull { it.id == r.categoryId } ?: name?.let { nm ->
                    backupCats.filter { it.type == r.type && it.name.trim().equals(nm.trim(), true) }.singleOrNull()
                }
                if (target != null) r.copy(categoryId = target.id) else r
            }
            val haveS = c.sourceRules.map { it.sourceKey }.toHashSet()
            val extraS = dao.sourceRulesOnce().filter { it.sourceKey !in haveS }
            dao.eraseOperations(); dao.eraseTransfers(); dao.eraseRecurring(); dao.eraseBudgets()
            dao.eraseTrips(); dao.eraseCategories(); dao.eraseAccounts()
            dao.clearMerchantRules(); dao.eraseSourceRules()
            n = restore(dao, c.copy(merchantRules = c.merchantRules + extraM, sourceRules = c.sourceRules + extraS), full = true)
            if (knText != null) {
                val kn = db.kn()
                kn.eraseRules(); kn.eraseProductAliases(); kn.eraseProducts(); kn.eraseMerchantAliases(); kn.eraseMerchants()
                val live = dao.categoriesOnce().filter { !it.deleted }.map { it.id }.toHashSet()
                rep = com.kurmashev.moneta.knowledge.KnowledgeBackup.restore(kn, knText) { it in live }
            }
        }
        return n to rep
    }

    /** Слияние: из копии берём запись, если её нет на телефоне или в копии она новее. Ничего не удаляем. */
    suspend fun restore(dao: MonetaDao, c: Content, full: Boolean = false): Int {
        var n = 0
        val issues = ArrayList<RestoreIssues.Issue>()
        // 1.7: сравнение — со всеми записями телефона, включая удалённые и закрытые: удалённое на телефоне
        // (операция, перевод, категория) и закрытый счёт из копии не возвращаются — ни более старой, ни более новой версией
        val goneOps = dao.deletedOperationIds().toHashSet()
        val goneTr = dao.deletedTransferIds().toHashSet()
        val goneCat = dao.deletedCategoryIds().toHashSet()
        val allAcc = dao.allAccountsOnce().associateBy { it.id }
        val cats = dao.categoriesOnce().associateBy { it.id }
        val ops = dao.operationsOnce().associateBy { it.id }
        val trs = dao.transfersOnce().associateBy { it.id }
        val a = c.accounts.filter { x -> val cur = allAcc[x.id]; cur == null || (!cur.deleted && cur.updatedAt < x.updatedAt) }
        // связи после восстановления: счета и категории телефона (включая закрытые/удалённые — на них ссылается история) + копии
        val accIds = allAcc.keys + c.accounts.map { it.id }
        val catIds = cats.keys + goneCat + c.categories.map { it.id }
        val k = c.categories.filter { x -> x.id !in goneCat && (cats[x.id]?.updatedAt ?: -1) < x.updatedAt }.filter { x ->
            (x.parentId == null || x.parentId in catIds).also { ok -> if (!ok) issues += RestoreIssues.Issue("category", x.id, x.name, "нет родительской категории ${x.parentId}") }
        }
        val o = c.ops.filter { x -> x.id !in goneOps && (ops[x.id]?.updatedAt ?: -1) < x.updatedAt }.filter { x ->
            val why = when { x.accountId !in accIds -> "нет счёта ${x.accountId}"; x.categoryId !in catIds -> "нет категории ${x.categoryId}"; else -> null }
            if (why != null) issues += RestoreIssues.Issue("operation", x.id, "${x.amount} ${x.currency}, ${x.comment.take(40)}", why)
            why == null
        }
        val t = c.transfers.filter { x -> x.id !in goneTr && (trs[x.id]?.updatedAt ?: -1) < x.updatedAt }.filter { x ->
            val ok = x.fromAccountId in accIds && x.toAccountId in accIds
            if (!ok) issues += RestoreIssues.Issue("transfer", x.id, "${x.fromAmount}", "нет счёта перевода")
            ok
        }
        dao.upsertAccounts(a); dao.upsertCategories(k); dao.upsertOperations(o); dao.upsertTransfers(t)
        n += a.size + k.size + o.size + t.size
        val trips = dao.tripsOnce().associateBy { it.id }
        c.trips.filter { (trips[it.id]?.updatedAt ?: -1) < it.updatedAt }.forEach { dao.upsertTrip(it); n++ }
        val buds = dao.budgetsOnce().associateBy { it.id }
        c.budgets.filter { (buds[it.id]?.updatedAt ?: -1) < it.updatedAt }.forEach {
            if (it.categoryId != null && it.categoryId !in catIds) issues += RestoreIssues.Issue("budget", it.id, "${it.amount} ${it.currency}", "нет категории ${it.categoryId}")
            else { dao.upsertBudget(it); n++ }
        }
        val recs = dao.recurringOnce().associateBy { it.id }
        c.recurring.filter { (recs[it.id]?.updatedAt ?: -1) < it.updatedAt }.forEach {
            if (it.accountId !in accIds || it.categoryId !in catIds) issues += RestoreIssues.Issue("recurring", it.id, it.name, "нет счёта или категории")
            else { dao.upsertRecurring(it); n++ }
        }
        // чеки: фото на этом телефоне может не быть — путь к файлу оставляем свой, фото подтянется с Диска при открытии.
        // Незавершённое распознавание из копии не восстанавливаем как «в работе» — только как ошибку, чтобы не потерять.
        val have = dao.allReceiptIds().toHashSet()
        val dir = java.io.File(com.kurmashev.moneta.MonetaApp.instance.filesDir, "receipts")
        c.receipts.filter { it.id !in have }.forEach { r ->
            val st = if (r.status in ReceiptStatus.ACTIVE) ReceiptStatus.FAILED else r.status
            dao.upsertReceipt(r.copy(imagePath = java.io.File(dir, "${r.id}.jpg").absolutePath, status = st,
                error = if (st != r.status) "Восстановлен из копии до распознавания — повторите" else r.error))
            n++
        }
        DupDecisions.merge(c.dupDecisions)
        // v7: иконка приложения; неизвестный идентификатор — классическая (AppIcons.parse)
        c.settings["tripRules"]?.let { TripRules.merge(it) }          // режимы привязки поездок: свои не перезаписываются
        val app = com.kurmashev.moneta.MonetaApp.instance
        c.settings[PrefsBackup.GAME]?.let { PrefsBackup.mergeGame(app, it) }   // «Мой прогресс»: объединение, ничего не теряется
        c.settings[Purpose.PREFS]?.let { Purpose.merge(app, it) }             // метки назначения: свои на телефоне главнее
        c.settings[PrefsBackup.APPEARANCE]?.let {                                // оформление: только если на телефоне его не меняли
            // (полное восстановление — всегда: порядок и вид счетов, тема, стиль иконок)
            if (PrefsBackup.restoreAppearance(app, it, force = full)) try { com.kurmashev.moneta.ui.Appearance.load() } catch (_: Exception) {}
        }
        // 1.7.5: настройки приложения, Icon Studio, свой период, фото-иконки. Обычное восстановление — только недостающее
        c.settings[PrefsBackup.APP]?.let { PrefsBackup.restorePrefs(app, PrefsBackup.APP, it, overwrite = full, only = PrefsBackup.APP_KEYS) }
        c.settings[PrefsBackup.ICONSTUDIO]?.let { PrefsBackup.restorePrefs(app, PrefsBackup.ICONSTUDIO, it, overwrite = full) }
        c.settings[PrefsBackup.PERIOD]?.let { PrefsBackup.restorePrefs(app, PrefsBackup.PERIOD, it, overwrite = full) }
        c.settings[PrefsBackup.ICON_FILES]?.let {
            if (PrefsBackup.restoreIconFiles(app, it, overwrite = full) > 0) try { com.kurmashev.moneta.ui.IconFiles.clearCache() } catch (_: Exception) {}
        }
        // основная валюта: суммы операций копии посчитаны в её валюте — при полном восстановлении берём её
        if (full && c.base.isNotBlank() && c.base != app.prefs.baseCurrency) app.prefs.baseCurrency = c.base
        c.settings["appIcon"]?.let { id ->
            try { com.kurmashev.moneta.ui.AppIcons.apply(com.kurmashev.moneta.MonetaApp.instance, id) } catch (_: Exception) {}
        }
        n += restoreRules(dao, c)
        // записи с недоступными связями не восстанавливаются (не появляются «висячие» ссылки) — список для диагностики;
        // в файле копии они остаются, их можно восстановить, когда связь появится
        RestoreIssues.set(issues)
        return n
    }

    /**
     * Правила из копии (v6). Решение на телефоне важнее: существующее правило не перезаписывается.
     * Правило «продавец → категория» добавляется, только если категория есть (после восстановления) и не удалена —
     * категории не придумываются. У правила «источник → счёт» с несуществующим счётом счёт не подставляется (null).
     */
    suspend fun restoreRules(dao: MonetaDao, c: Content): Int {
        var n = 0
        val liveCats = dao.categoriesOnce().filter { !it.deleted }.map { it.id }.toHashSet()
        val haveM = dao.merchantRulesOnce().map { it.merchant to it.type }.toHashSet()
        val fresh = c.merchantRules.filter { (it.merchant to it.type) !in haveM }
        val m = fresh.filter { it.categoryId in liveCats }
        if (m.isNotEmpty()) { dao.upsertMerchantRules(m); n += m.size }
        val now = System.currentTimeMillis()
        // без категории правило не восстанавливается и не привязывается к другой — запоминаем проблему для ручной связи
        RuleIssues.add(fresh.filter { it.categoryId !in liveCats }.map { RuleIssues.Issue("merchant", it.merchant, it.type, it.merchant, it.categoryId, now) })
        val accIds = dao.allAccountsOnce().map { it.id }.toHashSet()
        val haveS = dao.sourceRulesOnce().map { it.sourceKey }.toHashSet()
        val s = c.sourceRules.filter { it.sourceKey !in haveS }.map { if (it.accountId != null && it.accountId !in accIds) it.copy(accountId = null) else it }
        if (s.isNotEmpty()) { dao.upsertSourceRules(s); n += s.size }
        RuleIssues.add(c.sourceRules.filter { it.sourceKey !in haveS && it.accountId != null && it.accountId !in accIds }
            .map { RuleIssues.Issue("source", it.sourceKey, "", it.name.ifBlank { it.sourceKey }, it.accountId!!, now) })
        return n
    }
}

/**
 * Какие резервные копии хранить (имена вида …-yyyy-MM-dd.json):
 * все за последние 30 дней, затем по одной (последней) на неделю — 12 недель, и по одной на месяц — 12 месяцев.
 */
object Retention {
    private val DATE = Regex("(\\d{4})-(\\d{2})-(\\d{2})")

    fun keep(names: List<String>, today: String): Set<String> {
        val dated = names.mapNotNull { n -> DATE.find(n)?.let { n to it.value } }.sortedByDescending { it.second }
        val t = java.time.LocalDate.parse(today)
        val keep = HashSet<String>()
        val weeks = HashSet<String>(); val months = HashSet<String>()
        for ((n, d) in dated) {
            val date = java.time.LocalDate.parse(d)
            val age = java.time.temporal.ChronoUnit.DAYS.between(date, t)
            when {
                age < 30 -> keep += n
                age < 7 * 12 -> {
                    val w = "${date.get(java.time.temporal.IsoFields.WEEK_BASED_YEAR)}-${date.get(java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR)}"
                    if (weeks.add(w)) keep += n
                }
                age < 366 -> { if (months.add(d.substring(0, 7))) keep += n }
            }
        }
        return keep
    }
}
