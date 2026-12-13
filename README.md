# ZENI — личные финансы (Android)

ZENI — приложение учёта личных финансов для Android: счета в разных валютах, операции и переводы, автоматическая запись трат
из push-уведомлений банков, сканирование чеков с распознаванием через Google Gemini (ключ владельца), база знаний о продавцах
и товарах, путешествия, бюджеты, регулярные платежи, двусторонняя синхронизация с Google Таблицей и резервные копии на Google Диске.

Владелец и единственный пользователь — Адиль Курмашев. Приложение не опубликовано в Google Play; обновления ставятся из
GitHub Releases этого репозитория (встроенный механизм обновления).

## Состояние

- Версия: **1.7.1**, последняя выпущенная сборка — **209** (09.12.2026), ветка `main`.
- Подробно: [PROJECT_STATE.md](PROJECT_STATE.md). Для продолжения работы ИИ-агентом: [AGENTS.md](AGENTS.md) → [HANDOFF.md](HANDOFF.md).

## Структура репозитория

| Путь | Что это |
|---|---|
| `moneta/` | **Приложение ZENI** — единственный собираемый модуль (`:moneta`, пакет `com.kurmashev.moneta`) |
| `app/` | Старое приложение «Журнал уведомлений» (NotifLog). Не собирается; в нём лежит ключ подписи, которым подписан и ZENI |
| `finapp/` | Старое приложение «Учёт финансов». Не собирается |
| `design/icons/` | Исходники иконок |
| `docs/` | Подробные журналы разработки по темам (аудиты, дизайн, Knowledge Engine, путешествия) |
| `.github/workflows/build.yml` | CI: тесты, сборка APK, выпуск в Releases с `main` |

## Сборка

Требуется JDK 17 и Android SDK (compileSdk 34).

```bash
./gradlew :moneta:testDebugUnitTest      # юнит-тесты (JUnit + Robolectric)
./gradlew :moneta:assembleRelease        # APK: moneta/build/outputs/apk/release/moneta-release.apk
```

Обычный путь — GitHub Actions: Pull Request проверяется workflow `PR check` (блокировки, область изменений, схема БД, тесты,
сборка ZENI DEV). Тестовое приложение ZENI DEV (`.dev`, ставится рядом с ZENI) — workflow `DEV APK`. Стабильный выпуск —
только вручную workflow `Release` из `main` с подтверждением владельца; push в `main` ничего не публикует. Подробно — docs/agents/CI.md.

## Документация

| Файл | Содержание |
|---|---|
| [AGENTS.md](AGENTS.md) | Единые правила для всех ИИ-агентов (обязательно к прочтению) |
| [CLAUDE.md](CLAUDE.md) | Дополнительно для Claude |
| [PROJECT_STATE.md](PROJECT_STATE.md) | Текущее состояние: версия, ветки, что проверено |
| [ARCHITECTURE.md](ARCHITECTURE.md) | Архитектура, модули, база данных, синхронизация |
| [FEATURES.md](FEATURES.md) | Функции и где они в коде |
| [DESIGN.md](DESIGN.md) | Дизайн-система приложения и Google Таблицы |
| [ROADMAP.md](ROADMAP.md) | Что дальше |
| [BUGS.md](BUGS.md) | Известные ошибки и ограничения |
| [CHANGELOG.md](CHANGELOG.md) | История версий |
| [TASKS.md](TASKS.md) | Где реестр задач: GitHub Issues + сводка в ветке `zeni-state` |
| [docs/agents/LOCKS.md](docs/agents/LOCKS.md) | Задачи, блокировки, передача работы между агентами |
| [docs/GITHUB-SETUP.md](docs/GITHUB-SETUP.md) | Настройки GitHub для владельца |
| [docs/decisions/](docs/decisions/) | Архитектурные решения (ADR), реестр схем БД |
| [docs/ZENI-BRANCHES.md](docs/ZENI-BRANCHES.md) | Сравнение веток Claude и Codex, совместимость сборок |
| [docs/SECURITY-001.md](docs/SECURITY-001.md) | План безопасной инфраструктуры |
| [HANDOFF.md](HANDOFF.md) | Передача между сессиями: что сделано, что дальше |
| `docs/ZENI-*.md` | Подробные журналы решений и требований по этапам |
