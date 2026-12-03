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
// Старые NotifLog (app) и «Учёт финансов» (finapp) больше не собираются — их заменило приложение ZENI (moneta)
include(":moneta")
