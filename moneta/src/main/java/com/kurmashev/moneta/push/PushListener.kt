package com.kurmashev.moneta.push

import android.app.Notification
import android.content.pm.PackageManager
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.kurmashev.moneta.MonetaApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Читает уведомления. Финансовые — записывает (или кладёт во «Входящие»),
 * все остальные сразу забываются и никуда не сохраняются и не отправляются.
 */
class PushListener : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val labels = HashMap<String, String>()

    companion object {
        /**
         * ZENI Status: подключил ли Android службу чтения уведомлений в этом процессе. null — ещё не было ни
         * подключения, ни отключения (неизвестно), true/false — последнее событие от системы
         */
        @Volatile var connected: Boolean? = null
            private set
    }

    override fun onListenerConnected() {
        connected = true
        KeepAliveService.start(this)
    }

    override fun onListenerDisconnected() {
        connected = false
        KeepAliveService.rebindListener(this)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName) return
        val n = sbn.notification ?: return
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        if (n.flags and Notification.FLAG_ONGOING_EVENT != 0) return
        val ex = n.extras ?: return
        fun cs(k: String) = ex.getCharSequence(k)?.toString()?.trim().orEmpty()
        val title = cs(Notification.EXTRA_TITLE).ifEmpty { cs(Notification.EXTRA_TITLE_BIG) }
        var text = cs(Notification.EXTRA_BIG_TEXT).ifEmpty { cs(Notification.EXTRA_TEXT) }
        if (text.isEmpty()) {
            val lines = ex.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
            if (!lines.isNullOrEmpty()) text = lines.joinToString("\n") { it.toString() }
        }
        if (title.isEmpty() && text.isEmpty()) return
        if (MonetaApp.instance.prefs.baseCurrency.isEmpty()) return // приложение ещё не настроено

        val pkg = sbn.packageName
        val app = labels.getOrPut(pkg) {
            try {
                packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
            } catch (_: PackageManager.NameNotFoundException) { pkg }
        }
        scope.launch {
            try {
                if (PushProcessor.handle(MonetaApp.dao, { MonetaApp.instance.prefs.baseCurrency }, pkg, app, title, text, sbn.postTime, sbn.key ?: ""))
                    MonetaApp.instance.prefs.lastPushAt = System.currentTimeMillis()
            } catch (_: Exception) {}
        }
    }
}
