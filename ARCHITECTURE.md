# ARCHITECTURE.md — устройство ZENI

Модуль `:moneta`, пакет `com.kurmashev.moneta`, 118 файлов Kotlin. Один процесс, одна Activity на Jetpack Compose.

## 1. Слои и пакеты

| Пакет | Назначение | Ключевые файлы |
|---|---|---|
| (корень) | `MonetaApp` — Application: база, DAO, настройки `Prefs` (SharedPreferences) | `MonetaApp.kt` |
| `data` | Room-сущности и DAO, финансовая логика, копии, импорт/экспорт, курсы, бюджеты, регулярные платежи, поездки | `Entities.kt`, `AppDb.kt`, `Logic.kt`, `Store.kt`, `Backup.kt`, `Rates.kt`, `Trips.kt`, `SecretStore.kt` |
| `push` | Слушатель уведомлений банков, разбор текста, привязка к счёту, запись операций | `PushListener.kt`, `Classifier.kt`, `PushProcessor.kt`, `AccountMatch.kt` |
| `receipt` | Очередь распознавания чеков (Gemini), сохранение чека в операции, дубликаты, проверка сумм и даты | `ReceiptQueue.kt`, `ReceiptAi.kt`, `ReceiptSaver.kt`, `ReceiptPlan.kt`, `ReceiptMath.kt`, `ReceiptDate.kt`, `ReceiptDup.kt` |
| `knowledge` | База знаний (Knowledge Engine): продавцы, товары, таксономия, правила, умная классификация | `SmartClassifier.kt`, `MerchantIdentity.kt`, `Learning.kt`, `Taxonomy.kt`, `KnowledgeDao.kt` |
| `google` | Вход Google, синхронизация с Таблицей, раскладка и оформление листов, копии на Диске, фоновая синхронизация | `GoogleAuth.kt`, `GoogleSync.kt`, `SheetRows.kt`, `SheetFormat.kt`, `Pro.kt`, `ProFormat.kt`, `Boards.kt`, `SyncWorker.kt` |
| `ui` | Экраны Compose, дизайн-система, навигация | `ZeniActivity.kt`, `Theme.kt`, `DesignSystem.kt`, экраны `*Screen.kt` |
| `update` | Самообновление из GitHub Releases | `Updater.kt` |
| `widget` | Виджет рабочего стола | `MonetaWidget.kt` |

`data/Store.kt` — общие `StateFlow` (операции, счета, категории, поездки, бюджеты, курсы) поверх Room; экраны подписываются на них.

## 2. Навигация

`ui/ZeniActivity.kt`, Navigation Compose. Маршруты: `home`, `ops`, `scan`, `accounts`, `more` (нижняя панель),
`add/{type}?cat=&acc=&from=&to=` (новая операция с подстановкой категории/счёта), `edit/{id}`, `transfer/{id}`, `receipt/{id}`, `account/{id}`, `categories/{type}`, `analytics`, `candles`, `budgets`,
`recurring`, `trip`, `import`, `google`, `push`, `status`, `appearance`.

## 3. Деньги

- Суммы — `Double`, округление до минимальных единиц валюты (`data/Logic.kt`). `amount` — в валюте операции,
  `amountBase` — в основной валюте по курсу операции (`rate`).
- Балансы считаются из операций и переводов (`balances(...)`), отдельно не хранятся.
- Разбивка суммы чека по записям — `ReceiptPlan.allocate` (наибольшие остатки, в копейках): сумма записей всегда равна итогу.
- Переход на целые копейки (Long) — план, не начат (`docs/ZENI-AUDIT.md` §10).

## 4. База данных (Room v10)

Таблицы: `accounts`, `categories`, `operations`, `transfers`, `rates`, `push_inbox`, `source_rules`, `merchant_rules`,
`receipts`, `trips`, `budgets`, `recurring`, `kn_merchant`, `kn_merchant_alias`, `kn_product`, `kn_product_alias`,
`kn_taxon`, `kn_rule`, `kn_log`. Миграции 1→10 в `data/AppDb.kt` (`MIGRATION_x_y`), v10 добавила только таблицы `kn_*`.

Удаление — мягкое (`deleted = 1`, `updatedAt`), чтобы синхронизация и копии знали об удалении.

Связи: операция → счёт (`accountId`), категория (`categoryId`, подкатегория — категория с `parentId`), чек (`receiptId`),
поездка (`tripId`). Позиции чека — JSON `itemsJson` в `receipts` (у позиции — `opId` её записи).
Перевод — отдельная сущность `transfers` (не доход и не расход); комиссия — отдельная операция-расход.

## 5. Конвейеры

**Уведомление банка** → `PushListener` → `push_inbox` → `PushProcessor`: разбор (`Classifier`), поиск счёта (`AccountMatch`,
«названия в уведомлениях» у счёта), категория (правила продавцов/источников), поездка (`TripRules.suggest`, только уверенное
предложение), запись операции или перевода. Двойное списание с последующим чеком предотвращается привязкой чека к операции.

**Чек** → фото (ML Kit Document Scanner или галерея) → `ReceiptQueue` (WorkManager) → `ReceiptAi` (Gemini, JSON-схема,
модели из `ReceiptAi.DEFAULT_MODELS` с повтором на следующей) → статус «Проверка» → экран проверки (`ui/ScanScreen.kt`
`ReviewReceipt`): сверка сумм (`ReceiptMath`), категории (`SmartClassifier`), продавец (`MerchantPicker`), путешествие,
режим сохранения (одной операцией / по категориям / по товарам) → `ReceiptSaver.confirm` в одной транзакции.

**Knowledge Engine**: после сохранения чека `Learning` запоминает продавцов, товары, написания; `SmartClassifier` при следующих
чеках предлагает категории по правилам → истории товара у продавца → группе → продавцу → типу продавца → ответу Gemini.
Подробно — `docs/ZENI-INTELLIGENCE.md`.

**Путешествие**: `data/Trips.kt` — `TripStatus` (этап по датам), `TripRules` (режим привязки, хранится в `Prefs.tripRules`),
`TripStats` (полная стоимость из привязанных операций). Подробно — `docs/ZENI-TRAVEL.md`.

## 6. Google Таблица и копии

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

## 7. Безопасность

- Ключ Gemini — `data/SecretStore.kt`: AES-GCM ключом из Android Keystore; не попадает в таблицу, копию, логи.
- Доступ Google — только `drive.file` (файлы, созданные приложением) и `drive.appdata`.
- Подпись APK — `app/notiflog.keystore` (общая для всех трёх модулей; пароль в `build.gradle.kts`, см. BUGS.md SEC-001).

## 8. Сборка и выпуск

`.github/workflows/build.yml`: на каждый push — `:moneta:testDebugUnitTest :moneta:assembleRelease`, проверка, что
сертификат подписи совпадает с последним выпуском, artifact `ZENI-apk`. На `main` — выпуск `moneta-<N>` в Releases
(хранятся 5 последних). `Updater` в приложении находит последний выпуск и предлагает установить APK.
