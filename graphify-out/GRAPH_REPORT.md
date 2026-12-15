# Graph Report - notiflog  (2026-12-15)

## Corpus Check
- 182 files · ~248,347 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 31 file(s) not represented in the graph (top: .xml 22, (none) 2, .properties 2)

## Summary
- 3376 nodes · 10745 edges · 140 communities (89 shown, 51 thin omitted)
- Extraction: 94% EXTRACTED · 6% INFERRED · 0% AMBIGUOUS · INFERRED: 693 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `442bd6ab`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- Синхронизация Google Sheets
- OperationEntity
- Иконки и IconStudio
- .afterOpen
- База Room и журнал пушей
- ScanScreen.kt
- Бэкап настроек
- ZeniScreens.kt
- Импорт и аналитика
- ReceiptQueue
- Строки таблицы и счета
- Хранилище знаний
- Дизайн-система и продавцы
- Обработка пушей
- money
- Поездки
- Умный классификатор
- .restore
- AccountScreen.kt
- Updater.kt
- Pro-листы таблицы
- Свои иконки и прогресс
- Таблицы чеков
- Коллекция товаров
- Сопоставление текста
- Доски (Boards)
- Тесты знаний
- ReceiptAi
- Чеки в поездках
- Формат Pro-листов
- Приёмка и сохранение чеков
- ZeniActivity.kt
- Безопасность копий
- Экраны бюджетов
- Иконки приложения
- KnRule
- Репозиторий знаний
- Выбор продавца
- Классификатор
- .clear
- OpConvert (модуль)
- ContextClassificationTest (модуль)
- StatusScreen (модуль)
- .add
- .resolve
- Candles (модуль)
- ReceiptDup
- OtherScreens.kt
- AppDb
- ManualPurchase (модуль)
- ThailandBankTest (модуль)
- Boards (модуль)
- PriceIntel (модуль)
- TravelReceiptTest (модуль)
- SmartClassificationTest (модуль)
- SecretStore
- AccountMatch (модуль)
- CollectionScreenTest (модуль)
- BankTransferTest.kt
- PriceDiscountTest (модуль)
- DesignPolishTest (модуль)
- BankSafetyTest (модуль)
- .handle
- ReceiptQueue.kt
- Purpose (модуль)
- BankFxTest (модуль)
- .apply
- PriceIntelTest (модуль)
- InsightsTest (модуль)
- Logic.kt
- Rates (модуль)
- Integrity (модуль)
- SyncWorker (модуль)
- MonetaWidget (модуль)
- MerchantIdentity (модуль)
- ReceiptSaver (модуль)
- ProgressWrappedTest (модуль)
- AccountsV9Test.kt
- ci.yml (модуль)
- release.yml (модуль)
- release.yml (модуль)
- Progress (модуль)
- .cards
- PushListener.kt
- KeepAliveService (модуль)
- Theme (модуль)
- release-candidate.yml (модуль)
- SmartReview.kt
- MerchantIdentity (модуль)
- ReceiptImage.kt
- ci.yml (модуль)
- QuickInput (модуль)
- rollback.yml (модуль)
- rollback.yml (модуль)
- DeleteConfirmTest (модуль)
- assertnull
- Classifier (модуль)
- FullRestoreTest.kt
- PushLogScreen (модуль)
- Recurring (модуль)
- KnowledgeBackup (модуль)
- CollectionScreen (модуль)
- ScanScreen
- ReceiptPlan (модуль)
- TravelStage3Test.kt
- release-candidate.yml (модуль)
- rollback.yml (модуль)
- Budgets (модуль)
- SaveFeedback (модуль)
- ReceiptDupScreen
- ReceiptDateTest (модуль)
- release-candidate.yml (модуль)
- StatusScreen
- SmartClassification171Test.kt
- RestoreIssues (модуль)
- Analysis (модуль)
- MerchantIdentity (модуль)
- PriceIntel (модуль)
- startOfDay
- PushTest (модуль)
- Group
- ManualPurchaseScreen
- Block5Test
- GoogleScreen
- ScanScreen (модуль)
- ClassifierTest (модуль)
- AcceptanceTest (модуль)
- tripStateColor
- IconStudioTest
- AccountKind

## God Nodes (most connected - your core abstractions)
1. `MonetaDao` - 174 edges
2. `OperationEntity` - 133 edges
3. `CategoryEntity` - 125 edges
4. `AccountEntity` - 107 edges
5. `ReceiptEntity` - 83 edges
6. `money()` - 73 edges
7. `ReceiptItem` - 71 edges
8. `AppDb` - 53 edges
9. `MonetaApp` - 52 edges
10. `KnowledgeDao` - 51 edges

## Surprising Connections (you probably didn't know these)
- `AddScreen()` --calls--> `isExpression()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/AddScreen.kt → moneta/src/main/java/com/kurmashev/moneta/data/Logic.kt
- `CatIcon()` --calls--> `isCustomIcon()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/HomeScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/CustomIcons.kt
- `pull()` --calls--> `AccountEntity`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/google/GoogleSync.kt → moneta/src/main/java/com/kurmashev/moneta/data/Entities.kt
- `NewTripDialog()` --calls--> `AccountEntity`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/TripScreen.kt → moneta/src/main/java/com/kurmashev/moneta/data/Entities.kt
- `Block5Test` --calls--> `AccountEntity`  [INFERRED]
  moneta/src/test/java/com/kurmashev/moneta/Block5Test.kt → moneta/src/main/java/com/kurmashev/moneta/data/Entities.kt

## Import Cycles
- None detected.

## Communities (140 total, 51 thin omitted)

### Community 0 - "Синхронизация Google Sheets"
Cohesion: 0.05
Nodes (22): await(), GoogleAuth, baseAmount(), create(), email(), ensureLayout(), ensureSpreadsheet(), info() (+14 more)

### Community 1 - "OperationEntity"
Cohesion: 0.14
Nodes (15): Budgets, RateBook, BudgetEntity, CategoryEntity, OperationEntity, OpType, RateEntity, ReceiptStatus (+7 more)

### Community 2 - "Иконки и IconStudio"
Cohesion: 0.05
Nodes (27): Contrast, Hsl, Hsv, IconLook, IconLibrary, Group, Item, StudioPrefs (+19 more)

### Community 3 - ".afterOpen"
Cohesion: 0.19
Nodes (4): ControlTotals, MigrationGuard, Gen, Report

### Community 4 - "База Room и журнал пушей"
Cohesion: 0.05
Nodes (3): MonetaDao, CatUsage, PushLogEntity

### Community 5 - "ScanScreen.kt"
Cohesion: 0.10
Nodes (4): MonetaApp, chooseMath(), rekey(), feeCategory()

### Community 6 - "Бэкап настроек"
Cohesion: 0.08
Nodes (5): PrefsBackup, Appearance, themeIdOf(), GameBlockTest, ThemesTest

### Community 7 - "ZeniScreens.kt"
Cohesion: 0.09
Nodes (17): AchievementCard(), achievementIcon(), CalChip(), cellBg(), DailyScreen(), dayWord(), FinCalendarScreen(), GameSettingsCard() (+9 more)

### Community 8 - "Импорт и аналитика"
Cohesion: 0.08
Nodes (8): Export, ImpOp, ImportParser, ImportResult, ImpTransfer, ParsedImport, XlsxReader, ImportTest

### Community 9 - "ReceiptQueue"
Cohesion: 0.19
Nodes (6): ReceiptQueue, Added, Duplicate, Ok, Similar, ReceiptScreen()

### Community 10 - "Строки таблицы и счета"
Cohesion: 0.10
Nodes (5): ReceiptTables, SheetRows, CatStats, GoogleTest, ReceiptsFromSheetTest

### Community 11 - "Хранилище знаний"
Cohesion: 0.08
Nodes (3): KnMerchantAlias, KnJson, KnowledgeDao

### Community 12 - "Дизайн-система и продавцы"
Cohesion: 0.13
Nodes (15): AccountScreen(), fabVisible(), Haptic, Motion, pressable(), Z, ZC, ZeniAmount() (+7 more)

### Community 13 - "Обработка пушей"
Cohesion: 0.12
Nodes (11): PushItemEntity, SourceRuleEntity, Parsed, PushProcessor, Reparsed, Trace, TripChoice, Auto (+3 more)

### Community 14 - "money"
Cohesion: 0.09
Nodes (32): clean(), money(), moneyRaw(), orderByUsage(), symbol(), AddScreen(), BasicField(), CalculatorDialog() (+24 more)

### Community 15 - "Поездки"
Cohesion: 0.10
Nodes (29): Country, TripEntity, dayTitle(), TripStatus, State, ACTIVE, FINISHED, PLANNED (+21 more)

### Community 16 - "Умный классификатор"
Cohesion: 0.06
Nodes (50): Basis, GEMINI, GROUP, HISTORY, MANUAL, MERCHANT, NONE, RULE (+42 more)

### Community 17 - ".restore"
Cohesion: 0.10
Nodes (7): Content, MerchantRuleEntity, TransferEntity, Importer, OldLinks, pull(), push()

### Community 18 - "AccountScreen.kt"
Cohesion: 0.11
Nodes (10): signedMoney(), BalanceSpark(), BalStep, dayLabel(), MiniStat(), SparkMode, AnalyticsScreen(), Card() (+2 more)

### Community 20 - "Pro-листы таблицы"
Cohesion: 0.13
Nodes (3): Pro, Calc, ProSheetsTest

### Community 21 - "Свои иконки и прогресс"
Cohesion: 0.05
Nodes (11): Cell(), Art, ArtIcon(), CustomIcon(), IconFiles, isCustomIcon(), L, path() (+3 more)

### Community 22 - "Таблицы чеков"
Cohesion: 0.15
Nodes (6): ReceiptItem, Draft, save(), tripOfItem(), itemKey(), ReceiptTest

### Community 24 - "Коллекция товаров"
Cohesion: 0.15
Nodes (13): ReceiptEntity, KnProduct, ZeniCollection, Price, ProductCard, ProductRow, Stats, StoreCard (+5 more)

### Community 25 - "Сопоставление текста"
Cohesion: 0.13
Nodes (14): KnText, Measures, MerchantMatcher, Match, Ambiguous, Known, New, Query (+6 more)

### Community 26 - "Доски (Boards)"
Cohesion: 0.19
Nodes (3): Board, Boards, Input

### Community 27 - "Тесты знаний"
Cohesion: 0.12
Nodes (3): KnowledgeTest, Callback, Callback

### Community 28 - "ReceiptAi"
Cohesion: 0.05
Nodes (26): ReceiptAi, AiException, Fail, BAD_KEY, BAD_RESPONSE, MODEL, NETWORK, OVERLOADED (+18 more)

### Community 29 - "Чеки в поездках"
Cohesion: 0.14
Nodes (9): TripRules, Exclusions, Mode, AUTO, MANUAL, SMART, Suggestion, TripStats (+1 more)

### Community 31 - "Приёмка и сохранение чеков"
Cohesion: 0.19
Nodes (6): Backup, Outcome, AlreadySaved, Error, Saved, AcceptanceTest

### Community 32 - "ZeniActivity.kt"
Cohesion: 0.05
Nodes (21): Seed, AppIconImage(), AppIconScreen(), IconCard(), IconPreview(), PreviewMode, HOME, LIST (+13 more)

### Community 33 - "Безопасность копий"
Cohesion: 0.17
Nodes (5): BackupSafety, Counts, Head, Slot, BackupSafetyTest

### Community 34 - "Экраны бюджетов"
Cohesion: 0.09
Nodes (33): moneyShort(), BudgetBar(), BudgetCard(), budgetColor(), BudgetDialog(), BudgetsScreen(), CategoryScreen(), SortToggle() (+25 more)

### Community 35 - "Иконки приложения"
Cohesion: 0.19
Nodes (3): AppIcons, Variant, AppIconTest

### Community 36 - "KnRule"
Cohesion: 0.09
Nodes (23): KnLog, KnProductAlias, KnRule, KnTaxon, RuleScope, KnIntegrity, Counts, Issue (+15 more)

### Community 37 - "Репозиторий знаний"
Cohesion: 0.13
Nodes (3): KnMerchant, KnStatus, KnowledgeRepo

### Community 40 - ".clear"
Cohesion: 0.14
Nodes (15): Daily, Cell, Day, Line, Mode, ACTIVITY, INCOME, OPS (+7 more)

### Community 41 - "OpConvert (модуль)"
Cohesion: 0.16
Nodes (5): OpConvert, Preview, PushLinkEntity, TransferRouteEntity, OpConvertTest

### Community 43 - "StatusScreen (модуль)"
Cohesion: 0.23
Nodes (5): checkUpdate(), UpdateDialog(), UpdateState, Release, Updater

### Community 45 - ".resolve"
Cohesion: 0.18
Nodes (7): MerchantIdentity, Candidate, Resolution, MerchantName, ReceiptMerchant, RememberSpellingCard(), pickMerchant()

### Community 46 - "Candles (модуль)"
Cohesion: 0.16
Nodes (14): Candle, Candles, PeriodType, DAY, MONTH, PERIOD, WEEK, YEAR (+6 more)

### Community 47 - "ReceiptDup"
Cohesion: 0.30
Nodes (6): ReceiptDup, Level, LIKELY, POSSIBLE, Match, Pair2

### Community 48 - "OtherScreens.kt"
Cohesion: 0.07
Nodes (26): CategoriesScreen(), CategoryDialog(), CatLine(), EditReq, plural(), toColor(), Choice(), DeleteAccountFlow() (+18 more)

### Community 49 - "AppDb"
Cohesion: 0.15
Nodes (7): AppDb, Knowledge, Learning, Decision, ProductChoice, Report, lastCategory()

### Community 50 - "ManualPurchase (модуль)"
Cohesion: 0.13
Nodes (9): newId(), ManualPurchase, Line, Match, Plan, Result, Error, Saved (+1 more)

### Community 52 - "Boards (модуль)"
Cohesion: 0.10
Nodes (21): Area, ChartSpec, NumFmt, St, BOLD, CARD, CARD_LABEL, CARD_SUB (+13 more)

### Community 53 - "PriceIntel (модуль)"
Cohesion: 0.17
Nodes (13): PriceIntel, Assortment, Check, Delta, Dir, DOWN, SAME, UP (+5 more)

### Community 56 - "SecretStore"
Cohesion: 0.13
Nodes (7): SecretStore, State, ENCRYPTED, NONE, PLAIN_FALLBACK, UNREADABLE, Prefs

### Community 57 - "AccountMatch (модуль)"
Cohesion: 0.17
Nodes (9): AccountEntity, AccountMatch, Hit, PushRouting, Decision, Op, Review, Transfer (+1 more)

### Community 61 - "DesignPolishTest (модуль)"
Cohesion: 0.18
Nodes (4): balanceSteps(), GroupDigits, OffsetMapping, DesignPolishTest

### Community 65 - "Purpose (модуль)"
Cohesion: 0.17
Nodes (3): Purpose, PurposeDialog(), PurposeDailyTest

### Community 66 - "BankFxTest (модуль)"
Cohesion: 0.18
Nodes (3): Fx, Info, BankFxTest

### Community 70 - "Logic.kt"
Cohesion: 0.07
Nodes (20): Analytics, Delta, Merchant, Summary, calc(), Currency, CustomPeriod, DateRange (+12 more)

### Community 72 - "Integrity (модуль)"
Cohesion: 0.17
Nodes (8): Integrity, Issue, Level, ERROR, INFO, OK, WARN, Money

### Community 75 - "MerchantIdentity (модуль)"
Cohesion: 0.13
Nodes (17): MerchantTypes, Ctx, CLOTHING, COSMETICS, ELECTRONICS, FOOD_SERVICE, GROCERY, OTHER (+9 more)

### Community 76 - "ReceiptSaver (модуль)"
Cohesion: 0.28
Nodes (5): ReceiptSaver, AddPlan, DeletePlan, RemovePlan, SavedReceipt()

### Community 80 - "ci.yml (модуль)"
Cohesion: 0.14
Nodes (11): concurrency, cancel-in-progress, group, name, on, push, workflow_dispatch, permissions (+3 more)

### Community 81 - "release.yml (модуль)"
Cohesion: 0.12
Nodes (14): concurrency, cancel-in-progress, group, description, required, confirm, jobs, name (+6 more)

### Community 82 - "release.yml (модуль)"
Cohesion: 0.12
Nodes (16): GH_TOKEN, release, environment, if, runs-on, steps, timeout-minutes, env (+8 more)

### Community 83 - "Progress (модуль)"
Cohesion: 0.18
Nodes (16): Achievement, historyOps(), HistoryReport, Level, level(), Log, Rarity, COMMON (+8 more)

### Community 84 - ".cards"
Cohesion: 0.13
Nodes (14): Wrapped, Card, Period, Span, ALL, DAY, MONTH, QUARTER (+6 more)

### Community 87 - "Theme (модуль)"
Cohesion: 0.09
Nodes (9): AppearanceScreen(), Mini(), Preview(), Section(), Segmented(), ThemeCard(), C, MonetaTheme() (+1 more)

### Community 88 - "release-candidate.yml (модуль)"
Cohesion: 0.13
Nodes (14): concurrency, cancel-in-progress, group, ref, jobs, name, on, workflow_dispatch (+6 more)

### Community 89 - "SmartReview.kt"
Cohesion: 0.26
Nodes (13): ZeniButton(), ZeniSheet(), BulkCard(), CheckNewSheet(), ItemDetails(), MathCard(), ProposalCard(), ProposalStyle (+5 more)

### Community 90 - "MerchantIdentity (модуль)"
Cohesion: 0.27
Nodes (8): MerchantDirectory, Entry, Source, BANK, HISTORY, KNOWN, MerchantPicker(), subtitle()

### Community 92 - "ci.yml (модуль)"
Cohesion: 0.14
Nodes (14): jobs, tests, if, name, run, uses, with, runs-on (+6 more)

### Community 93 - "QuickInput (модуль)"
Cohesion: 0.24
Nodes (3): QuickInput, Template, QuickSaveTest

### Community 94 - "rollback.yml (модуль)"
Cohesion: 0.15
Nodes (12): concurrency, cancel-in-progress, group, jobs, rollback, name, permissions, contents (+4 more)

### Community 95 - "rollback.yml (модуль)"
Cohesion: 0.15
Nodes (13): GH_TOKEN, TO, steps, env, if, name, run, uses (+5 more)

### Community 96 - "DeleteConfirmTest (модуль)"
Cohesion: 0.35
Nodes (4): DeletePreview, Effect, Info, DeleteConfirmTest

### Community 98 - "Classifier (модуль)"
Cohesion: 0.17
Nodes (10): TxKind, CASHBACK, FEE, PLAIN, REFUND, WITHDRAWAL, TxType, EXPENSE (+2 more)

### Community 100 - "PushLogScreen (модуль)"
Cohesion: 0.23
Nodes (10): PushStatus, Compare(), Field(), kindLabel(), LogRow(), PushLogCardScreen(), PushLogScreen(), shownStatus() (+2 more)

### Community 101 - "Recurring (модуль)"
Cohesion: 0.33
Nodes (6): RecurringEntity, Recurring, Suggestion, DueRecurringBanner(), RecurringDialog(), RecurringScreen()

### Community 102 - "KnowledgeBackup (модуль)"
Cohesion: 0.33
Nodes (5): KnowledgeBackup, Check, Entry, Manifest, Report

### Community 103 - "CollectionScreen (модуль)"
Cohesion: 0.35
Nodes (15): ColChip(), CollectionError(), CollectionList(), CollectionScreen(), day(), deltaColor(), deltaLine(), fmtQty() (+7 more)

### Community 105 - "ScanScreen"
Cohesion: 0.27
Nodes (7): Counter(), KeyDialog(), KeySetup(), Photo(), ReceiptRow(), receiptStatusText(), ScanScreen()

### Community 106 - "ReceiptPlan (модуль)"
Cohesion: 0.21
Nodes (8): build(), Line, mixedTrips(), Mode, CATEGORIES, ITEMS, ONE, plain()

### Community 108 - "release-candidate.yml (модуль)"
Cohesion: 0.20
Nodes (10): GH_TOKEN, rc, environment, runs-on, steps, timeout-minutes, env, name (+2 more)

### Community 109 - "rollback.yml (модуль)"
Cohesion: 0.20
Nodes (10): default, description, type, dry_run, to, on, workflow_dispatch, description (+2 more)

### Community 111 - "SaveFeedback (модуль)"
Cohesion: 0.20
Nodes (5): SaveSummary, Lines, SaveFeedback, Event, SaveSound

### Community 114 - "release-candidate.yml (модуль)"
Cohesion: 0.22
Nodes (9): with, cache-read-only, distribution, fetch-depth, java-version, name, path, ref (+1 more)

### Community 115 - "StatusScreen"
Cohesion: 0.31
Nodes (9): ago(), Group(), KnowledgeBlock(), Line(), Lvl, BAD, OK, WARN (+1 more)

### Community 119 - "MerchantIdentity (модуль)"
Cohesion: 0.25
Nodes (8): Status, AMBIGUOUS, CONFIRM, DAMAGED, KNOWN, MISSING, RECOGNIZED, UNREADABLE

### Community 120 - "PriceIntel (модуль)"
Cohesion: 0.25
Nodes (8): Status, DOWN, FIRST_IN_STORE, NEW_PRODUCT, NO_PRICE, SAME, UNKNOWN_PRODUCT, UP

### Community 121 - "startOfDay"
Cohesion: 0.16
Nodes (13): BudgetState, range(), startOfDay(), ZeniInsights, Insight, Kind, AVG_PURCHASE, BUDGET (+5 more)

### Community 123 - "Group"
Cohesion: 0.25
Nodes (8): Group, AVAILABLE, CRYPTO, DEBT, INVEST, OTHER, SAVINGS, UNKNOWN

### Community 124 - "ManualPurchaseScreen"
Cohesion: 0.43
Nodes (7): BackHandlerCompat(), ItemRow(), ManualPurchaseScreen(), num(), Pick, plain(), valid()

### Community 126 - "GoogleScreen"
Cohesion: 0.60
Nodes (3): GoogleScreen(), Info(), PreviewBlock()

### Community 127 - "ScanScreen (модуль)"
Cohesion: 0.33
Nodes (6): RFilter, ALL, ARCHIVE, ERR, REVIEW, WORK

### Community 130 - "tripStateColor"
Cohesion: 0.50
Nodes (3): ReceiptTripCard(), TripRow(), tripStateColor()

## Knowledge Gaps
- **162 isolated node(s):** `Auto`, `Picked`, `None`, `New`, `AlreadySaved` (+157 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 512 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **51 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `CategoryEntity` connect `OperationEntity` to `Иконки и IconStudio`, `База Room и журнал пушей`, `ScanScreen.kt`, `Бэкап настроек`, `Строки таблицы и счета`, `Обработка пушей`, `money`, `Поездки`, `Умный классификатор`, `.restore`, `Pro-листы таблицы`, `Таблицы чеков`, `Коллекция товаров`, `Доски (Boards)`, `Чеки в поездках`, `Приёмка и сохранение чеков`, `Экраны бюджетов`, `KnRule`, `Выбор продавца`, `.clear`, `OpConvert (модуль)`, `ContextClassificationTest (модуль)`, `.add`, `OtherScreens.kt`, `AppDb`, `ManualPurchase (модуль)`, `ThailandBankTest (модуль)`, `TravelReceiptTest (модуль)`, `SmartClassificationTest (модуль)`, `BankTransferTest.kt`, `BankSafetyTest (модуль)`, `.handle`, `Purpose (модуль)`, `.apply`, `InsightsTest (модуль)`, `Logic.kt`, `Integrity (модуль)`, `ProgressWrappedTest (модуль)`, `.cards`, `SmartReview.kt`, `QuickInput (модуль)`, `DeleteConfirmTest (модуль)`, `assertnull`, `FullRestoreTest.kt`, `TravelStage3Test.kt`, `startOfDay`, `PushTest (модуль)`, `Block5Test`?**
  _High betweenness centrality (0.107) - this node is a cross-community bridge._
- **Are the 28 inferred relationships involving `OperationEntity` (e.g. with `.apply()` and `.r167_addItem_toBankLinkedReceipt_doesNotIncreaseCharge()`) actually correct?**
  _`OperationEntity` has 28 INFERRED edges - model-reasoned connections that need verification._
- **What connects `Auto`, `Picked`, `None` to the rest of the system?**
  _162 weakly-connected nodes found - possible missing edges._
- **Should `Синхронизация Google Sheets` be split into smaller, more focused modules?**
  _Cohesion score 0.05111683848797251 - nodes in this community are weakly interconnected._
- **Why does `AccountEntity` connect `AccountMatch (модуль)` to `OperationEntity`, `База Room и журнал пушей`, `Бэкап настроек`, `Импорт и аналитика`, `Строки таблицы и счета`, `Обработка пушей`, `money`, `Поездки`, `.restore`, `Pro-листы таблицы`, `Таблицы чеков`, `Доски (Boards)`, `Чеки в поездках`, `Приёмка и сохранение чеков`, `OpConvert (модуль)`, `ContextClassificationTest (модуль)`, `.add`, `OtherScreens.kt`, `AppDb`, `ManualPurchase (модуль)`, `ThailandBankTest (модуль)`, `TravelReceiptTest (модуль)`, `SmartClassificationTest (модуль)`, `BankTransferTest.kt`, `PriceDiscountTest (модуль)`, `DesignPolishTest (модуль)`, `BankSafetyTest (модуль)`, `.handle`, `BankFxTest (модуль)`, `Logic.kt`, `Rates (модуль)`, `Integrity (модуль)`, `ProgressWrappedTest (модуль)`, `AccountsV9Test.kt`, `DeleteConfirmTest (модуль)`, `PushLogScreen (модуль)`, `TravelStage3Test.kt`, `Block5Test`?**
  _High betweenness centrality (0.079) - this node is a cross-community bridge._
- **Are the 31 inferred relationships involving `CategoryEntity` (e.g. with `.run()` and `pull()`) actually correct?**
  _`CategoryEntity` has 31 INFERRED edges - model-reasoned connections that need verification._
- **Should `OperationEntity` be split into smaller, more focused modules?**
  _Cohesion score 0.13963963963963963 - nodes in this community are weakly interconnected._