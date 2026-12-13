plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.devtools.ksp")
}

// Сведения о сборке для ZENI DEV: ветка и коммит (CI задаёт GITHUB_HEAD_REF/GITHUB_REF_NAME и GITHUB_SHA)
val gitBranch = listOf("ZENI_BRANCH", "GITHUB_HEAD_REF", "GITHUB_REF_NAME").firstNotNullOfOrNull { System.getenv(it)?.takeIf(String::isNotBlank) } ?: "local"
// в проверке PR — последний коммит ветки, а не служебный merge-коммит GitHub
val gitSha = (listOf("ZENI_SHA", "GITHUB_SHA").firstNotNullOfOrNull { System.getenv(it)?.takeIf(String::isNotBlank) } ?: "local").take(7)

android {
    namespace = "com.kurmashev.moneta"
    testOptions { unitTests { isIncludeAndroidResources = true; isReturnDefaultValues = true } }
    compileSdk = 34

    defaultConfig {
        applicationId = "com.kurmashev.moneta"
        minSdk = 26
        targetSdk = 34
        // Номер сборки GitHub Actions — каждая новая сборка «новее» предыдущей, обновление ставится поверх
        // ZENI_VERSION_CODE задаёт workflow выпуска (последний выпуск + 1) и DEV (минуты с 2026 года) — у каждого workflow
        // свой счётчик запусков, поэтому номер запуска для выпуска не годится (новый workflow начал бы с 101 < 209)
        versionCode = System.getenv("ZENI_VERSION_CODE")?.toIntOrNull()
            ?: System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull()?.plus(100) ?: 9
        versionName = "1.7.5"
        manifestPlaceholders["appLabel"] = "ZENI"
        buildConfigField("boolean", "DEV", "false")
        buildConfigField("String", "GIT_BRANCH", "\"$gitBranch\"")
        buildConfigField("String", "GIT_SHA", "\"$gitSha\"")
    }


    signingConfigs {
        create("fixed") {
            storeFile = file("../app/notiflog.keystore")
            storePassword = "notiflog"
            keyAlias = "notiflog"
            keyPassword = "notiflog"
        }
        // ZENI DEV: открытый отладочный ключ (не секрет, только для тестовой сборки с Application ID .dev)
        create("dev") {
            storeFile = file("dev.keystore")
            storePassword = "zenidev"
            keyAlias = "zenidev"
            keyPassword = "zenidev"
        }
    }

    buildTypes {
        debug { signingConfig = signingConfigs.getByName("fixed") }
        // Рабочая сборка: без отладочного режима и с оптимизацией R8 — интерфейс заметно быстрее
        release {
            signingConfig = signingConfigs.getByName("fixed")
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        // ZENI DEV — отдельное тестовое приложение рядом с основной ZENI: своя база, настройки, иконка, подпись
        create("dev") {
            initWith(getByName("debug"))
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev"
            signingConfig = signingConfigs.getByName("dev")
            matchingFallbacks += listOf("debug")
            manifestPlaceholders["appLabel"] = "ZENI DEV"
            buildConfigField("boolean", "DEV", "true")
        }
    }

    buildFeatures { compose = true; buildConfig = true }
    composeOptions { kotlinCompilerExtensionVersion = "1.5.14" }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }

    packaging { resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" } }
}

// Экспорт схем Room в moneta/schemas — CI сверяет их (docs/decisions/DB-SCHEMAS.md)
ksp { arg("room.schemaLocation", "$projectDir/schemas") }

dependencies {
    val bom = platform("androidx.compose:compose-bom:2024.06.00")
    implementation(bom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.navigation:navigation-compose:2.7.7")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.biometric:biometric:1.1.0")

    implementation("com.google.android.gms:play-services-auth:21.2.0")
    implementation("androidx.work:work-runtime-ktx:2.9.0")
    implementation("com.google.android.gms:play-services-mlkit-document-scanner:16.0.0-beta1")

    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20231013")
    // Приёмочные тесты на «виртуальном Android» (Robolectric): миграция базы, чеки, уведомления
    testImplementation("org.robolectric:robolectric:4.12.2")
    testImplementation("androidx.test:core:1.5.0")
    testImplementation("androidx.work:work-testing:2.9.0")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.7.3")
    // Экран открывается в тесте (Compose на Robolectric): ловит вылеты при отрисовке, которые не видны в расчётах
    testImplementation(bom)
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}

// Полный текст ошибки теста в логе сборки (чтобы видеть, что именно не так)
tasks.withType<Test>().configureEach {
    testLogging { exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL }
}
