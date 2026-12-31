package com.kurmashev.moneta

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import androidx.work.testing.WorkManagerTestInitHelper
import com.kurmashev.moneta.data.*
import com.kurmashev.moneta.ui.AppIcons
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * App Icon Customization (1.6.8; с 14.12.2026 — девять иконок владельца): ровно один ярлык, сохранение выбора, неизвестный ID, обновление
 * с прежней версии, резервная копия; правила из копии без связи (замечание к 1.6.7).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AppIconTest {
    private lateinit var ctx: Context
    private val prefs get() = ctx.getSharedPreferences("moneta", 0)

    @Before fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        WorkManagerTestInitHelper.initializeTestWorkManager(ctx)
        MonetaApp.instance.prefs.baseCurrency = "KZT"
    }

    @Test fun ids_areStable_nineVariants_fromOwnerSet() {
        // прежние шесть ID сохранены (выбор в настройках и копиях не теряется), три новых — в конце набора владельца
        assertEquals(listOf("classic", "signature", "titanium", "flow", "receipt", "bag", "layers", "orbit", "vault"), AppIcons.ALL.map { it.id })
        assertEquals(AppIcons.CLASSIC, AppIcons.RECOMMENDED)
        // каждому варианту — свой ресурс иконки и свой псевдоним
        assertEquals(9, AppIcons.ALL.map { it.alias }.toSet().size)
        assertEquals(9, AppIcons.ALL.map { it.fg }.toSet().size)
        assertEquals(".ui.MainActivity", AppIcons.variant("classic").alias)   // имя прежнего ярлыка сохранено
        // каждый псевдоним объявлен в манифесте (иначе смена иконки упадёт на телефоне)
        AppIcons.ALL.forEach { v -> assertNotNull(ctx.packageManager.getActivityInfo(ComponentName(ctx.packageName, "com.kurmashev.moneta" + v.alias), PackageManager.MATCH_DISABLED_COMPONENTS)) }
    }

    @Test fun updateFromOldVersion_keepsClassic_untilUserChooses() {
        prefs.edit().remove(AppIcons.PREF).commit()
        AppIcons.init(ctx)
        assertEquals("classic", AppIcons.current.value)
        assertEquals(listOf("classic"), AppIcons.enabledIds(ctx))
        assertNull("настройка не создаётся сама", prefs.getString(AppIcons.PREF, null))
    }

    @Test fun eachVariant_exactlyOneLauncherAlias_persistsAfterRestart_classicRestorable() {
        for (v in AppIcons.ALL.reversed() + AppIcons.ALL) {
            assertEquals(v.id, AppIcons.apply(ctx, v.id))
            assertEquals("ровно один ярлык ZENI", listOf(v.id), AppIcons.enabledIds(ctx))
            assertEquals(v.id, prefs.getString(AppIcons.PREF, null))
            assertEquals(v.id, AppIcons.current.value)   // единый источник для логотипа на внутренних экранах
            // «перезапуск»: состояние читается из настройки, ярлыки не трогаются
            AppIcons.init(ctx)
            assertEquals(v.id, AppIcons.current.value)
            assertEquals(listOf(v.id), AppIcons.enabledIds(ctx))
        }
        AppIcons.apply(ctx, "orbit")
        AppIcons.apply(ctx, AppIcons.CLASSIC)
        assertEquals(listOf("classic"), AppIcons.enabledIds(ctx))
    }

    @Test fun unknownId_fallsBackToClassic() {
        assertEquals("classic", AppIcons.parse("neon"))
        assertEquals("classic", AppIcons.parse(null))
        assertEquals("classic", AppIcons.apply(ctx, "gold-3000"))
        prefs.edit().putString(AppIcons.PREF, "from-newer-version").commit()
        AppIcons.init(ctx)
        assertEquals("classic", AppIcons.current.value)
        assertEquals("classic", prefs.getString(AppIcons.PREF, null))
        assertEquals(listOf("classic"), AppIcons.enabledIds(ctx))
    }

    @Test fun mismatchAfterInterruptedSwitch_isRepairedOnStart() {
        AppIcons.apply(ctx, "vault")
        // сбой посреди переключения: включены два ярлыка
        ctx.packageManager.setComponentEnabledSetting(ComponentName(ctx.packageName, "com.kurmashev.moneta" + ".ui.IconFlow"),
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP)
        assertEquals(2, AppIcons.enabledIds(ctx).size)
        AppIcons.init(ctx)
        assertEquals(listOf("vault"), AppIcons.enabledIds(ctx))
    }

    @Test fun appActivity_independentOfIcon_notificationsStillOpenApp() {
        AppIcons.apply(ctx, "titanium")
        // уведомления, виджет и службы открывают ZeniActivity напрямую — она всегда включена
        val target = ComponentName(ctx, com.kurmashev.moneta.ui.ZeniActivity::class.java)
        val st = ctx.packageManager.getComponentEnabledSetting(target)
        assertTrue(st == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT || st == PackageManager.COMPONENT_ENABLED_STATE_ENABLED)
        assertNotNull(ctx.packageManager.resolveActivity(Intent(ctx, com.kurmashev.moneta.ui.ZeniActivity::class.java), 0))
        AppIcons.apply(ctx, "classic")
    }

    @Test fun backupV7_restoresIcon_unknownIsClassic() = runBlocking {
        val json = Backup.toJson("KZT", emptyList(), emptyList(), emptyList(), emptyList(), settings = mapOf("appIcon" to "flow"))
        assertEquals(Backup.VERSION, org.json.JSONObject(json).getInt("version"))
        AppIcons.apply(ctx, "classic")
        Backup.restore(MonetaApp.dao, Backup.fromJson(json))
        assertEquals("flow", AppIcons.current.value); assertEquals(listOf("flow"), AppIcons.enabledIds(ctx))
        Backup.restore(MonetaApp.dao, Backup.fromJson(Backup.toJson("KZT", emptyList(), emptyList(), emptyList(), emptyList(), settings = mapOf("appIcon" to "???"))))
        assertEquals(listOf("classic"), AppIcons.enabledIds(ctx))
        // в копии без настроек (v6 и раньше) иконка не меняется
        AppIcons.apply(ctx, "vault")
        Backup.restore(MonetaApp.dao, Backup.fromJson("""{"version":6,"accounts":[],"categories":[],"operations":[],"transfers":[]}"""))
        assertEquals(listOf("vault"), AppIcons.enabledIds(ctx))
    }

    @Test fun rulesWithoutLinks_rememberedAndRelinkedManually_noSubstitution() = runBlocking {
        val dao = MonetaApp.dao
        prefs.edit().remove("ruleIssues").commit()
        val cat = CategoryEntity(name = "Продукты", type = OpType.EXPENSE, icon = "cart", color = 0); dao.upsertCategory(cat)
        val acc = AccountEntity(name = "Kaspi Gold", currency = "KZT"); dao.upsertAccount(acc)
        val json = Backup.toJson("KZT", emptyList(), emptyList(), emptyList(), emptyList(),
            merchantRules = listOf(MerchantRuleEntity("kc bazar", OpType.EXPENSE, "lost-cat")),
            sourceRules = listOf(SourceRuleEntity("com.bank", "Банк", "lost-acc", 1)))
        Backup.restore(dao, Backup.fromJson(json))
        assertNull("категория не подставлена", dao.merchantRule("kc bazar", OpType.EXPENSE))
        assertNull("счёт не подставлен", dao.sourceRule("com.bank")!!.accountId)
        val issues = RuleIssues.all()
        assertEquals(2, issues.size)
        assertEquals(setOf("lost-cat", "lost-acc"), issues.map { it.missingId }.toSet())
        // повторное восстановление той же копии не дублирует записи о проблеме
        Backup.restore(dao, Backup.fromJson(json))
        assertEquals(2, RuleIssues.all().size)
        // владелец связывает вручную
        RuleIssues.resolveMerchant(dao, issues.first { it.kind == "merchant" }, cat.id)
        RuleIssues.resolveSource(dao, issues.first { it.kind == "source" }, acc.id)
        assertEquals(cat.id, dao.merchantRule("kc bazar", OpType.EXPENSE)!!.categoryId)
        assertEquals(acc.id, dao.sourceRule("com.bank")!!.accountId)
        assertTrue(RuleIssues.all().isEmpty())
    }
}
