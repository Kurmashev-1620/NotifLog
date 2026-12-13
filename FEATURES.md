# FEATURES.md — что умеет ZENI 1.7.1

Состояние по коду ветки `main` (сборка 209). «Телефон» — проверено владельцем на устройстве; «тесты» — только автотестами.

| Функция | Где в коде | Проверка |
|---|---|---|
| Операции: расход, доход, редактирование, мягкое удаление с подтверждением (FIN-001) | `ui/AddScreen.kt`, `ui/OtherScreens.kt`, `ui/DeleteConfirm.kt` | тесты; телефон — частично |
| Счета: типы, избранное, закрытие, история счёта, «+» с подставленным счётом | `ui/AccountScreen.kt`, `ui/OtherScreens.kt` | телефон |
| Переводы между счетами, комиссия отдельной операцией | `ui/TransferScreen.kt`, `data/Logic.kt` | телефон |
| Мультивалютность, основная валюта, курсы | `data/Rates.kt`, `data/BaseCurrency.kt` | тесты, телефон |
| Категории и подкатегории, экран категории с «+» | `ui/CategoryScreen.kt` | телефон |
| Главная: итоги периода, кольцевая диаграмма, категории | `ui/HomeScreen.kt` | телефон |
| Аналитика, «свечи» остатка | `ui/AnalyticsScreen.kt`, `data/Analytics.kt`, `data/Candles.kt` | телефон |
| Бюджеты | `data/Budgets.kt`, `ui/BudgetsScreen.kt` | тесты |
| Регулярные платежи (кандидаты, подтверждение) | `data/Recurring.kt`, `ui/RecurringScreen.kt` | тесты |
| Уведомления банков → операции (слушатель, разбор, привязка к счёту, входящие) | пакет `push` | телефон |
| Сканер чеков: ML Kit, Gemini, очередь, проверка сумм, 3 режима сохранения, дубликаты | пакет `receipt`, `ui/ScanScreen.kt` | телефон; **чеки со скидками не проверены** |
| Исправление года в дате чека (2020 → 2026) | `receipt/ReceiptDate.kt` | тесты, телефон |
| Knowledge Engine: продавцы, товары, таксономия, обучение, Smart Classification | пакет `knowledge` | тесты, телефон |
| Выбор продавца (поиск, объединение только с подтверждением) | `ui/MerchantPicker.kt`, `ui/SmartReview.kt`, `knowledge/MerchantIdentity.kt` | тесты, телефон |
| Путешествия 2.0: этапы по датам, бюджет, режимы привязки, добавление существующих операций, фильтр, массовая привязка | `data/Trips.kt`, `ui/TripScreen.kt`, `ui/TripPicker.kt` | **только тесты** |
| Google Таблица: двусторонняя синхронизация, тёмное и светлое (Professional Light) оформление, дашборд, графики | пакет `google` | тесты, реальная таблица, телефон |
| Копии на Google Диске, восстановление без дублей | `data/Backup.kt`, `google/GoogleSync.kt` | тесты, телефон |
| Импорт xlsx, экспорт | `data/Import.kt`, `data/Export.kt`, `ui/ImportScreen.kt` | телефон (ранние версии) |
| Проверка целостности данных | `data/Integrity.kt`, `knowledge/KnIntegrity.kt`, `ui/StatusScreen.kt` | тесты |
| Оформление: 8 палитр, 6 иконок приложения | `ui/Theme.kt`, `ui/AppearanceScreen.kt` | телефон |
| Защита ключа Gemini (Android Keystore) | `data/SecretStore.kt` | тесты |
| Самообновление из GitHub Releases | `update/Updater.kt` | телефон |
| Виджет рабочего стола | `widget/MonetaWidget.kt` | не проверялось в этой сессии |

Подробные описания: чеки и Knowledge Engine — `docs/ZENI-INTELLIGENCE.md`; путешествия — `docs/ZENI-TRAVEL.md`;
история исправлений — `docs/ZENI-AUDIT.md`.
