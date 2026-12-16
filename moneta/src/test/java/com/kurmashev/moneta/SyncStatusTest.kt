package com.kurmashev.moneta

import com.kurmashev.moneta.google.GoogleSync
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * SYNC-STATUS: строка «Синхронизировано · …» на Главной.
 * Раньше пустая проверка (таблица и телефон совпадают) не обновляла время — показывалось «50 мин назад»,
 * хотя всё совпадало. Теперь успешная проверка обновляет время, но только если отправлять нечего и прошлый раз без ошибки.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SyncStatusTest {
    private val prefs get() = MonetaApp.instance.prefs

    @Before fun reset() {
        prefs.dirty = false; prefs.lastSyncOk = true; prefs.lastSync = 0; prefs.lastCheck = 0
    }

    @Test fun cleanCheck_updatesShownTime() {
        prefs.lastSync = 1_000_000
        GoogleSync.markChecked(now = 4_000_000)
        assertEquals(4_000_000L, GoogleSync.shownSyncTime(prefs.lastSync, prefs.lastCheck))
        assertEquals("время реальной отправки не трогаем — от него зависит полная синхронизация раз в 6 ч",
            1_000_000L, prefs.lastSync)
    }

    @Test fun unsentChanges_doNotLookSynced() {
        prefs.lastSync = 1_000_000; prefs.dirty = true
        GoogleSync.markChecked(now = 4_000_000)
        assertEquals(1_000_000L, GoogleSync.shownSyncTime(prefs.lastSync, prefs.lastCheck))
    }

    @Test fun afterError_checkDoesNotHideIt() {
        prefs.lastSync = 1_000_000; prefs.lastSyncOk = false
        GoogleSync.markChecked(now = 4_000_000)
        assertEquals(0L, prefs.lastCheck)
    }

    @Test fun realSyncNewerThanCheck_wins() {
        assertEquals(9L, GoogleSync.shownSyncTime(lastSync = 9, lastCheck = 5))
    }
}
