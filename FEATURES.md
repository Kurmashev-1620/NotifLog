# FEATURES.md — что умеет ZENI 1.7.5

Состояние по коду ветки `main` (1.7.5). Статус требований ТЗ 11.12 — ROADMAP.md. «Телефон» — проверено владельцем на устройстве; «тесты» — только автотестами.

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
| Мастер первой настройки (8 шагов, имя, Google и восстановление, валюта, Gemini с проверкой ключа, уведомления, вид, вход по отпечатку) — `docs/ZENI-ONBOARDING-2.md` | `ui/SetupWizard.kt`, `data/Setup.kt`, `data/GeminiCheck.kt` | **только тесты** (1.7.26) |
| ZENI Status: готовность в %, проблемы с причиной и кнопкой исправления; приветствие по времени суток | `data/StatusEngine.kt`, `ui/StatusCenter.kt`, `ui/StatusScreen.kt` | **только тесты** (1.7.26) |
| Защита ключа Gemini (Android Keystore) | `data/SecretStore.kt` | тесты |
| Самообновление из GitHub Releases | `update/Updater.kt` | телефон |
| Покупка в другой валюте: списание в валюте счёта, курс банка (BANK-001) | `push/Classifier.kt`, `push/Fx.kt` | тесты |
| Журнал банковских уведомлений, «распознать заново», связи с операциями (BANK-002) | `data/PushLog.kt`, `ui/PushLogScreen.kt` | тесты |
| Пополнения без источника, односторонние переводы, маршруты, вторая половина перевода (BANK-003) | `push/PushProcessor.kt`, `push/PushRouting.kt` | тесты |
| Преобразование операция ↔ перевод с предпросмотром | `data/OpConvert.kt`, `ui/ConvertDialog.kt` | тесты |
| Защиты: кешбэк, одноразовые пароли, двойное подтверждение, дубли, однозначная склейка переводов | `push/*`, `data/AppDb.kt` | тесты (`BankSafetyTest`) |
| Подкатегории с главной по ID, «Без подкатегории» (UI-010) | `ui/HomeScreen.kt`, `ui/CategoryScreen.kt` | телефон |
| Icon Studio: библиотека иконок, формы, цвета, свои фото | `ui/IconStudio.kt`, `ui/IconLibrary.kt`, `data/IconLook.kt` | тесты, телефон частично |
| Повтор операции: кнопка в операции и долгое нажатие в списке → заполненная форма на сегодня | `data/QuickInput.kt` (`repeat`), `ui/AddScreen.kt`, `ui/HomeScreen.kt` (`OpRow`) | тесты (`RepeatOperationTest`) |
| Быстрый ввод и анимация сохранения | `data/QuickInput.kt`, `ui/SaveFeedback.kt` | тесты |
| Уровни (1000, кривая А), ранги каждые 50 уровней, XP, достижения с опытом по редкости (8 лестниц по 5 ступеней, секретные, отсылки Кийосаки/фильмы/Уолл-стрит, витрина), серии, задания; плашки поверх экрана и праздник ранга — `docs/ZENI-GAME-2.md` | `data/Progress.kt`, `data/GameFx.kt`, `ui/GameOverlay.kt`, `ui/ZeniScreens.kt` | тесты (`GameLevelsTest`, `GameLaddersTest`, `GameRefsTest`); вид плашек — телефон |
| Дневник, метки назначения, календарь расходов | `data/Daily.kt`, `data/Purpose.kt`, `ui/ZeniScreens.kt` | тесты |
| Итоги периода (Wrapped) с экспортом картинки | `data/Wrapped.kt`, `ui/WrappedScreen.kt` | тесты |
| Коллекция товаров и магазинов, история цен | `knowledge/ZeniCollection.kt`, `ui/CollectionScreen.kt` | тесты |
| Наблюдения по расходам (без Gemini) | `knowledge/ZeniInsights.kt`, `ui/InsightsScreen.kt` | тесты |
| Полное восстановление из копии, предложение после переустановки, настройки в копии | `google/GoogleSync.kt`, `data/PrefsBackup.kt` | тесты |
| Чеки возвращаются из таблицы при синхронизации, если их нет на телефоне | `google/GoogleSync.kt` (`pullReceipts`), `google/ReceiptTables.kt` | тесты (`ReceiptsFromSheetTest`) |
| Резерв в Google Таблице и восстановление из него (после удаления приложения) | `google/GoogleSync.kt` (`writeVault`, `restoreFromTable`), `ui/GoogleScreen.kt` | тесты (`TableVaultTest`) |
| Виджет рабочего стола | `widget/MonetaWidget.kt` | не проверялось в этой сессии |

Подробные описания: чеки и Knowledge Engine — `docs/ZENI-INTELLIGENCE.md`; путешествия — `docs/ZENI-TRAVEL.md`;
история исправлений — `docs/ZENI-AUDIT.md`.
