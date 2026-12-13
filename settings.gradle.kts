pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "NotifLog"
// Единственный модуль — приложение ZENI (moneta). Код старых NotifLog (app) и «Учёт финансов» (finapp) удалён 14.12.2026;
// в app/ остался только ключ подписи app/notiflog.keystore
include(":moneta")
