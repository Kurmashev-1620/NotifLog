package com.kurmashev.moneta

/**
 * Основная ZENI или тестовая ZENI DEV (сборка `dev`: свой Application ID `.dev`, отладочная подпись, своя база и настройки).
 *
 * DEV и основное приложение могут оказаться в одном проекте Google Cloud — тогда им видны одни и те же файлы Диска
 * (drive.file, appDataFolder). Чтобы DEV никогда не нашла основную таблицу и не удалила настоящие резервные копии
 * при чистке старых, у DEV свои метки файлов и свои префиксы имён копий. Основная сборка не меняется: все значения
 * для неё прежние.
 */
object Env {
    val DEV: Boolean = BuildConfig.DEV

    /** Значение метки `appProperties.moneta` для файлов на Диске: main, receipts, test, backup → dev-… в DEV */
    fun driveTag(tag: String) = if (DEV) "dev-$tag" else tag

    /** Префикс имени файла копии: в DEV «zeni-dev-…», чтобы ни поиск, ни чистка копий не задевали файлы основной ZENI */
    fun backupPrefix(p: String) = if (!DEV) p else when {
        p.startsWith("zeni-") -> "zeni-dev-" + p.removePrefix("zeni-")
        p.startsWith("moneta-") -> "zeni-dev-" + p.removePrefix("moneta-")
        else -> "zeni-dev-$p"
    }

    val FINANCE_PREFIX = backupPrefix("moneta-backup-")

    /** Сведения о сборке для экрана «Состояние данных» */
    val buildInfo: String
        get() = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · ветка ${BuildConfig.GIT_BRANCH} · коммит ${BuildConfig.GIT_SHA}"
}
