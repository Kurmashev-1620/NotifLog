# ZENI — личные финансы (Android)

ZENI — приложение учёта личных финансов для Android: счета в разных валютах, операции и переводы, автоматическая запись трат
из push-уведомлений банков, сканирование чеков с распознаванием через Google Gemini (ключ владельца), база знаний о продавцах
и товарах, путешествия, бюджеты, регулярные платежи, двусторонняя синхронизация с Google Таблицей и резервные копии на Google Диске.

Владелец и единственный пользователь — Адиль Курмашев. Приложение не опубликовано в Google Play; обновления ставятся из
GitHub Releases этого репозитория (встроенный механизм обновления).

## Состояние

- Версия **1.7.5** в ветке `main` (база Room v11); последний выпуск — сборка 209 (1.7.1).
- Подробно: [PROJECT_STATE.md](PROJECT_STATE.md). Продолжение разработки: [CLAUDE.md](CLAUDE.md) → [HANDOFF.md](HANDOFF.md).

## Структура репозитория

| Путь | Что это |
|---|---|
| `moneta/` | **Приложение ZENI** — единственный собираемый модуль (`:moneta`, пакет `com.kurmashev.moneta`) |
| `app/notiflog.keystore` | Ключ подписи ZENI (скомпрометирован, план — `docs/SECURITY-001.md`). Код старых модулей NotifLog и «Учёт финансов» удалён 14.12.2026 — он в истории git |
| `archive/` | git bundle незавершённых веток Codex и INFRA-001 (только для справки, в сборку не входит) |
| `tools/release-checks.sh` | Проверки перед выпуском: подпись совпадает с выпуском, версия базы не ниже выпущенной |
| `design/icons/` | Исходники иконок |
| `docs/` | Подробные журналы разработки по темам (аудиты, дизайн, Knowledge Engine, путешествия) |
| `moneta/src/dev/`, `moneta/dev.keystore` | ZENI DEV — тестовое приложение (иконка, открытый отладочный ключ) |
| `moneta/schemas/` | Схемы базы Room по версиям |
| `.github/workflows/` | `ci.yml` (тесты, ZENI DEV), `release-candidate.yml`, `release.yml` (выпуск вручную) |
| `tools/release-checks.sh` | Проверки перед выпуском: подпись и версия базы |

## Сборка

Требуется JDK 17 и Android SDK (compileSdk 34).

```bash
./gradlew :moneta:testDebugUnitTest      # юнит-тесты (JUnit + Robolectric)
./gradlew :moneta:assembleDev            # ZENI DEV: moneta/build/outputs/apk/dev/
./gradlew :moneta:assembleRelease        # APK: moneta/build/outputs/apk/release/moneta-release.apk
```

Обычный путь — GitHub Actions: каждый push запускает `CI` (тесты, проверку миграций и схемы Room, сборку ZENI DEV — artifact).
Push ничего не публикует. Выпуск «ZENI x (сборка N)», который приложение находит и предлагает установить, — только вручную
workflow `Release` из `main`.

## Документация

| Файл | Содержание |
|---|---|
| [CLAUDE.md](CLAUDE.md) | Правила и порядок работы — начинать с него |
| [PROJECT_STATE.md](PROJECT_STATE.md) | Текущее состояние: версия, база, что проверено |
| [HANDOFF.md](HANDOFF.md) | Точка продолжения и журнал сессий |
| [ARCHITECTURE.md](ARCHITECTURE.md) | Архитектура, база данных, синхронизация, выпуск, ZENI DEV |
| [FEATURES.md](FEATURES.md) | Функции и где они в коде |
| [DESIGN.md](DESIGN.md) | Дизайн-система приложения и Google Таблицы |
| [ROADMAP.md](ROADMAP.md) | План и реестр требований ТЗ |
| [BUGS.md](BUGS.md) | Известные ошибки и ограничения |
| [CHANGELOG.md](CHANGELOG.md) | История версий |
| [docs/SECURITY-001.md](docs/SECURITY-001.md) | План безопасной инфраструктуры выпуска |
| [docs/decisions/DB-SCHEMAS.md](docs/decisions/DB-SCHEMAS.md) | Реестр версий базы Room |
| `docs/ZENI-*.md` | Подробные журналы решений и требований (аудит, дизайн, Knowledge Engine, путешествия, банки, ТЗ) |
