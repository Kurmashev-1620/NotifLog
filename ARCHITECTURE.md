# ARCHITECTURE.md — устройство ZENI

Модуль `:moneta`, пакет `com.kurmashev.moneta` (ZENI 1.7.5). Один процесс, одна Activity на Jetpack Compose.

## 1. Слои и пакеты

| Пакет | Назначение | Ключевые файлы |
|---|---|---|
| (корень) | `MonetaApp` — Application: база, DAO, настройки `Prefs` (SharedPreferences) | `MonetaApp.kt` |
| `data` | Room-сущности и DAO, финансовая логика, копии (`Backup`, `PrefsBackup`), импорт/экспорт, курсы, бюджеты, регулярные платежи, поездки, журнал уведомлений (`PushLog`), преобразование операция ↔ перевод (`OpConvert`), прогресс и достижения (`Progress`), дневник (`Daily`, `Purpose`), итоги периода (`Wrapped`), иконки (`IconLook`), быстрый ввод (`QuickInput`) | `Entities.kt`, `AppDb.kt`, `Logic.kt`, `Store.kt`, `Backup.kt`, `Rates.kt`, `Trips.kt`, `SecretStore.kt` |
| `push` | Слушатель уведомлений банков, разбор текста (в т.ч. покупка в другой валюте — `Fx`), привязка к счёту, запись операций и переводов, журнал | `PushListener.kt`, `Classifier.kt`, `PushProcessor.kt`, `AccountMatch.kt` |
| `receipt` | Очередь распознавания чеков (Gemini), сохранение чека в операции, дубликаты, проверка сумм и даты | `ReceiptQueue.kt`, `ReceiptAi.kt`, `ReceiptSaver.kt`, `ReceiptPlan.kt`, `ReceiptMath.kt`, `ReceiptDate.kt`, `ReceiptDup.kt` |
| `knowledge` | База знаний (Knowledge Engine): продавцы, товары, таксономия, правила, умная классификация; «Коллекция» (`ZeniCollection`) и «Наблюдения» (`ZeniInsights`) | `SmartClassifier.kt`, `MerchantIdentity.kt`, `Learning.kt`, `Taxonomy.kt`, `KnowledgeDao.kt` |
| `google` | Вход Google, синхронизация с Таблицей, раскладка и оформление листов, копии на Диске, фоновая синхронизация | `GoogleAuth.kt`, `GoogleSync.kt`, `SheetRows.kt`, `SheetFormat.kt`, `Pro.kt`, `ProFormat.kt`, `Boards.kt`, `SyncWorker.kt` |
| `ui` | Экраны Compose, дизайн-система, навигация | `ZeniActivity.kt`, `Theme.kt`, `DesignSystem.kt`, экраны `*Screen.kt` |
| `update` | Самообновление из GitHub Releases | `Updater.kt` |
| `widget` | Виджет рабочего стола | `MonetaWidget.kt` |

`data/Store.kt` — общие `StateFlow` (операции, счета, категории, поездки, бюджеты, курсы) поверх Room; экраны подписываются на них.

## 2. Навигация

`ui/ZeniActivity.kt`, Navigation Compose. Маршруты: `home`, `ops`, `scan`, `accounts`, `more` (нижняя панель),
`add/{type}?cat=&acc=&from=&to=` (новая операция с подстановкой категории/счёта), `edit/{id}`, `transfer/{id}`, `receipt/{id}`, `account/{id}`, `categories/{type}`, `analytics`, `candles`, `budgets`,
`recurring`, `trip`, `import`, `google`, `push`, `push-log`, `push-log/{id}`, `receipt-dups`, `daily/{day}`, `wrapped`,
`collection`, `insights`, `progress`, `calendar`, `app-icon`, `status`, `appearance`.

## 3. Деньги

- Суммы — `Double`, округление до минимальных единиц валюты (`data/Logic.kt`). `amount` — в валюте операции,
  `amountBase` — в основной валюте по курсу операции (`rate`).
- Балансы считаются из операций и переводов (`balances(...)`), отдельно не хранятся.
- Разбивка суммы чека по записям — `ReceiptPlan.allocate` (наибольшие остатки, в копейках): сумма записей всегда равна итогу.
- Переход на целые копейки (Long) — план, не начат (`docs/ZENI-AUDIT.md` §10).

## 4. База данных (Room v11)

Таблицы: `accounts`, `categories`, `operations`, `transfers`, `rates`, `push_inbox`, `source_rules`, `merchant_rules`,
`receipts`, `trips`, `budgets`, `recurring`, `kn_merchant`, `kn_merchant_alias`, `kn_product`, `kn_product_alias`,
`kn_taxon`, `kn_rule`, `kn_log`, `push_log`, `push_link`, `transfer_routes`. Миграции 1→11 в `data/AppDb.kt` (`MIGRATION_x_y`):
v10 добавила `kn_*`, v11 — журнал уведомлений (только новые таблицы; копия базы до миграции и сверка `MigrationGuard`).
Схемы — `moneta/schemas/…/<N>.json`, реестр — `docs/decisions/DB-SCHEMAS.md`.

Удаление — мягкое (`deleted = 1`, `updatedAt`), чтобы синхронизация и копии знали об удалении.

Связи: операция → счёт (`accountId`), категория (`categoryId`, подкатегория — категория с `parentId`), чек (`receiptId`),
поездка (`tripId`). Позиции чека — JSON `itemsJson` в `receipts` (у позиции — `opId` её записи; `priceOriginal`/`discount` — цена до скидки и скидка строки, если напечатаны, PRICE-002).
Перевод — отдельная сущность `transfers` (не доход и не расход); комиссия — отдельная операция-расход.

## 5. Конвейеры

**Уведомление банка** → `PushListener` → `push_inbox` → `PushProcessor`: разбор (`Classifier`), поиск счёта (`AccountMatch`,
«названия в уведомлениях» у счёта), категория (правила продавцов/источников), поездка (`TripRules.suggest`, только уверенное
предложение), запись операции или перевода. Двойное списание с последующим чеком предотвращается привязкой чека к операции.

**Чек** → фото (камера ZENI `ui/ReceiptCamera.kt` + `scan/ReceiptFinder.kt`, сканер Google или галерея) → `ReceiptQueue` (WorkManager) → `ReceiptAi` (Gemini, JSON-схема,
модели из `ReceiptAi.DEFAULT_MODELS` с повтором на следующей) → статус «Проверка» → экран проверки (`ui/ScanScreen.kt`
`ReviewReceipt`): сверка сумм (`ReceiptMath`), категории (`SmartClassifier`), продавец (`MerchantPicker`), путешествие,
режим сохранения (одной операцией / по категориям / по товарам) → `ReceiptSaver.confirm` в одной транзакции.

**Knowledge Engine**: после сохранения чека `Learning` запоминает продавцов, товары, написания; `SmartClassifier` при следующих
чеках предлагает категории по правилам → истории товара у продавца → группе → продавцу → типу продавца → ответу Gemini.
Подробно — `docs/ZENI-INTELLIGENCE.md`.

**Путешествие**: `data/Trips.kt` — `TripStatus` (этап по датам), `TripRules` (режим привязки, хранится в `Prefs.tripRules`),
`TripStats` (полная стоимость из привязанных операций). Подробно — `docs/ZENI-TRAVEL.md`.

## 6. Google Таблица и копии

> Чтение «Операций» (1.7.33): категория строки — по типу + названию (H) + основной категории (Q), `google/CatMatch.kt`;
> у существующей операции категория сохраняется, если H и Q не поменялись. Лист «Категории»: дубль — тот же ID или
> тип + название + родитель (F). Q в хеш строки не входит (`OPS_W = 12`).

`google/GoogleSync.run`: `ensureSpreadsheet` → раскладка → **pull** (чтение правок с компьютера) → **push** (запись всех данных)
→ копия на Диск. Фоново — `SyncWorker` (WorkManager), при изменениях — через несколько секунд.

Pull читает по **названиям листов и столбцам** (менять нельзя): «Операции» A2:R, «Счета» A2:L, «Категории» A2:F,
«Переводы» A2:K, «Путешествия» A2:N. Связь строк — по ID в столбце A. Изменённые строки определяются по хешу содержимого.

Два оформления (переключатель в приложении, `Prefs.sheetsLight`):
- тёмное — `SheetFormat` (раскладка `LAYOUT = 5`), листы «Дашборд», «Обзор», «Анализ» (формулы);
- светлое Professional Light — `Pro` / `ProFormat` (раскладка `PRO_LAYOUT = 3`): «Дашборд» (фильтры + 12 графиков),
  «Финансовый обзор», строгие технические листы, скрытый лист «Расчёты». Формулы пишутся с учётом локали таблицы
  (`Analysis.localize`: для ru — `;` вместо `,`). Дробные числа в формулах не использовать (ru: ошибка разбора).

Листы имеют постоянные числовые `sheetId` (например, «Операции» = 1, «Переводы» = 2, «Категории» = 4, «Чеки» = 5;
остальные — в `SheetFormat.kt`, `ProFormat.kt`, `Boards.kt`). Не менять — на них опираются форматирование и графики.

Копии на Диске (`data/Backup.kt`, `GoogleSync`): JSON со всеми таблицами, правилами и настройками (`settings`: иконка,
`tripRules`). Хранение (`data/Retention.keep`): все копии за 30 дней, затем по одной на неделю 12 недель и по одной на месяц
12 месяцев. Фото чеков — в папке Диска «ZENI — чеки». Восстановление не дублирует записи по ID.
Чеки: синхронизация возвращает из листов «Чеки» и «Позиции» чеки, которых нет на телефоне (`pullReceipts`); фото — с Диска.
**Резерв в таблице** (14.12.2026): при каждой копии на Диск та же копия (финансы с настройками, порядком счетов и списком
чеков, база знаний — товары и магазины, манифест с суммами) пишется в один из двух скрытых листов-слотов: «ZENI · резерв» (A, sheetId 90) и «ZENI · резерв B» (sheetId 91).
Запись идёт в слот, который не является последним исправным; шапка слота (A1:C1) — [заголовок, дата, мета JSON]:
сначала `state=writing`, после записи и сверки SHA-256 — `state=ok, rev, sha, at, counts` (`google/BackupSafety.kt`).
Восстановление берёт новейший исправный слот. Копия не обновляется, если данных стало вдвое меньше последней исправной
(`BackupSafety.shrinkReason`). Строки данных — [вид, часть, всего частей, текст], части по 40 000 символов (`GoogleSync.vaultRows/vaultParse`). Удалено приложение —
восстановление из копии на Диске или из резерва в таблице; удалена таблица — копии на Диске остаются, новая таблица
создаётся и сразу получает резерв; удалено и то и другое — копии на Диске (папка приложения на Диске при удалении
приложения не удаляется). Фото чеков — в папке «ZENI — чеки» на Диске.
Полное восстановление из копии (1.7.5): перед заменой данных текущее состояние сохраняется на Диск копией `zeni-safety-*`;
после переустановки приложение предлагает восстановить последнюю копию. Настройки приложения — `data/PrefsBackup.kt`.

## 7. Безопасность

- Ключ Gemini — `data/SecretStore.kt`: AES-GCM ключом из Android Keystore; не попадает в таблицу, копию, логи.
- Доступ Google — только `drive.file` (файлы, созданные приложением) и `drive.appdata`.
- Подпись APK — `app/notiflog.keystore` (пароль в `moneta/build.gradle.kts`, см. BUGS.md SEC-001, docs/SECURITY-001.md).

## 8. Сборка и выпуск

Три workflow (`.github/workflows`):
- `ci.yml` — каждый push (кроме только документации): проверка миграций (нет пропусков, нет destructive, версия утверждена),
  все тесты, сверка схемы Room с `moneta/schemas`. Ничего не публикует.
- `release-candidate.yml` — при изменении кода в `main` и вручную: тесты и релизная сборка с подписью выпуска, номер сборки не ниже 265,
  `tools/release-checks.sh` (подпись совпадает с выпуском, версия базы не ниже выпущенной) → artifact `ZENI-RC-…`.
- `release.yml` — вручную, только `main`, окружение `release`, подтверждение versionName: то же + публикация `moneta-<N>`
  в Releases (в заметках `db: vN`), хранятся 5 последних. `Updater` в приложении находит последний выпуск.

Номер сборки (`versionCode`): `ZENI_VERSION_CODE` из workflow; для выпуска — последний выпуск + 1, не ниже 265 (выше всех
сборок, распространявшихся до 13.12.2026, максимум 264).

