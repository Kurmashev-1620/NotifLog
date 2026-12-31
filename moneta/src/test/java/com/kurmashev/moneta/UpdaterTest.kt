package com.kurmashev.moneta

import com.kurmashev.moneta.update.Release
import com.kurmashev.moneta.update.Updater
import org.junit.Assert.*
import org.junit.Test

/** Скачанное обновление: размер и контрольная сумма сверяются с выложенными */
class UpdaterTest {
    @Test fun update_wrongSizeOrHash_isRefused() {
        val r = Release(300, "ZENI", "", "", 1000, "ab12")
        assertNull(Updater.problem(1000, "AB12", 1000, r))
        assertNotNull(Updater.problem(900, "ab12", 1000, r))
        assertNotNull(Updater.problem(1000, "ffff", 1000, r))
        assertNull(Updater.problem(1000, "ffff", -1, r.copy(size = 0, sha256 = "")))       // GitHub не сообщил сумму — решает Android
    }
}
