# Graph Report - notiflog  (2026-12-15)

## Corpus Check
- 271 files · ~292,445 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 32 file(s) not represented in the graph (top: .xml 22, .bundle 2, .properties 2)

## Summary
- 3382 nodes · 10753 edges · 137 communities (90 shown, 47 thin omitted)
- Extraction: 94% EXTRACTED · 6% INFERRED · 0% AMBIGUOUS · INFERRED: 693 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Community Hubs (Navigation)
- Синхронизация Google Sheets
- Сущности и резервная копия
- Иконки и IconStudio
- Миграции и банк-переводы
- База Room и журнал пушей
- Экраны пушей и добавления
- Бэкап настроек
- Ежедневная сводка
- Импорт и аналитика
- Очередь чеков и секреты
- Строки таблицы и счета
- Хранилище знаний
- Дизайн-система и продавцы
- Обработка пушей
- Сканер и конвертация
- Поездки
- Умный классификатор
- Теги и подкатегории
- Главный экран и счета
- Бюджеты и курсы
- Pro-листы таблицы
- Свои иконки и прогресс
- Таблицы чеков
- Категории и добавление
- Коллекция товаров
- Сопоставление текста
- Доски (Boards)
- Тесты знаний
- Математика чеков
- Чеки в поездках
- Формат Pro-листов
- Приёмка и сохранение чеков
- Подтверждение удаления
- Безопасность копий
- Экраны бюджетов
- Иконки приложения
- Таксономия
- Репозиторий знаний
- Выбор продавца
- Классификатор
- DeleteAccount (модуль)
- OpConvert (модуль)
- ContextClassificationTest (модуль)
- StatusScreen (модуль)
- RuleIssues (модуль)
- MerchantIdentity (модуль)
- Candles (модуль)
- ReceiptDup (модуль)
- OtherScreens (модуль)
- Matching (модуль)
- ManualPurchase (модуль)
- ThailandBankTest (модуль)
- Boards (модуль)
- PriceIntel (модуль)
- TravelReceiptTest (модуль)
- SmartClassificationTest (модуль)
- ReceiptMath (модуль)
- AccountMatch (модуль)
- CollectionScreenTest (модуль)
- LogicTest (модуль)
- PriceDiscountTest (модуль)
- DesignPolishTest (модуль)
- BankSafetyTest (модуль)
- ReceiptAi (модуль)
- Recurring (модуль)
- Purpose (модуль)
- BankFxTest (модуль)
- ZeniActivity (модуль)
- PriceIntelTest (модуль)
- InsightsTest (модуль)
- Logic (модуль)
- Rates (модуль)
- Integrity (модуль)
- SyncWorker (модуль)
- MonetaWidget (модуль)
- MerchantIdentity (модуль)
- ReceiptSaver (модуль)
- WrappedPeriodsTest (модуль)
- ProgressWrappedTest (модуль)
- ZeniActivity (модуль)
- ci.yml (модуль)
- release.yml (модуль)
- release.yml (модуль)
- Progress (модуль)
- Wrapped (модуль)
- PushListener (модуль)
- KeepAliveService (модуль)
- Theme (модуль)
- release-candidate.yml (модуль)
- ThemesTest (модуль)
- MerchantIdentity (модуль)
- RecognitionLog (модуль)
- ci.yml (модуль)
- QuickInput (модуль)
- rollback.yml (модуль)
- rollback.yml (модуль)
- DeleteConfirmTest (модуль)
- KnIntegrity (модуль)
- Classifier (модуль)
- PurposeDailyTest (модуль)
- PushLogScreen (модуль)
- Recurring (модуль)
- KnowledgeBackup (модуль)
- CollectionScreen (модуль)
- MonetaApp (модуль)
- ReceiptPlan (модуль)
- ManualPurchaseTest (модуль)
- release-candidate.yml (модуль)
- rollback.yml (модуль)
- Budgets (модуль)
- SaveFeedback (модуль)
- MerchantIdentity (модуль)
- ReceiptDateTest (модуль)
- release-candidate.yml (модуль)
- AppearanceScreen (модуль)
- RestoreIssues (модуль)
- Analysis (модуль)
- MerchantIdentity (модуль)
- PriceIntel (модуль)
- ZeniInsights (модуль)
- PushTest (модуль)
- ReceiptAi (модуль)
- AnalyticsScreen (модуль)
- SaveFeedback (модуль)
- make_icons.py (модуль)
- ScanScreen (модуль)
- ClassifierTest (модуль)
- AcceptanceTest (модуль)
- Theme (модуль)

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
- `NewTripDialog()` --calls--> `Country`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/TripScreen.kt → moneta/src/main/java/com/kurmashev/moneta/data/Countries.kt
- `pull()` --calls--> `AccountEntity`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/google/GoogleSync.kt → moneta/src/main/java/com/kurmashev/moneta/data/Entities.kt
- `NewTripDialog()` --calls--> `AccountEntity`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/TripScreen.kt → moneta/src/main/java/com/kurmashev/moneta/data/Entities.kt
- `Block5Test` --calls--> `AccountEntity`  [INFERRED]
  moneta/src/test/java/com/kurmashev/moneta/Block5Test.kt → moneta/src/main/java/com/kurmashev/moneta/data/Entities.kt

## Import Cycles
- None detected.

## Communities (137 total, 47 thin omitted)

### Community 0 - "Синхронизация Google Sheets"
Cohesion: 0.05
Nodes (22): await(), GoogleAuth, baseAmount(), create(), email(), ensureLayout(), ensureSpreadsheet(), info() (+14 more)

### Community 1 - "Сущности и резервная копия"
Cohesion: 0.06
Nodes (25): AppDb, Backup, Content, Retention, Budgets, BudgetState, RateBook, AccountEntity (+17 more)

### Community 2 - "Иконки и IconStudio"
Cohesion: 0.06
Nodes (27): Contrast, Hsl, Hsv, IconLook, IconLibrary, Group, Item, StudioPrefs (+19 more)

### Community 3 - "Миграции и банк-переводы"
Cohesion: 0.06
Nodes (8): ControlTotals, MigrationGuard, Gen, Report, rateText(), BankTransferTest, PushJournalTest, Callback

### Community 4 - "База Room и журнал пушей"
Cohesion: 0.07
Nodes (6): MonetaDao, CatUsage, PushLinkEntity, PushLogEntity, PushStatus, shownStatus()

### Community 6 - "Бэкап настроек"
Cohesion: 0.07
Nodes (4): PrefsBackup, Block5Test, FullRestoreTest, GameBlockTest

### Community 7 - "Ежедневная сводка"
Cohesion: 0.07
Nodes (33): Daily, Cell, Day, Line, Mode, ACTIVITY, INCOME, OPS (+25 more)

### Community 8 - "Импорт и аналитика"
Cohesion: 0.06
Nodes (14): Analytics, Delta, Merchant, Summary, Export, ImpOp, ImportParser, ImportResult (+6 more)

### Community 9 - "Очередь чеков и секреты"
Cohesion: 0.06
Nodes (14): SecretStore, State, ENCRYPTED, NONE, PLAIN_FALLBACK, UNREADABLE, Prefs, ReceiptImage (+6 more)

### Community 10 - "Строки таблицы и счета"
Cohesion: 0.07
Nodes (7): SheetRows, CatStats, TripSheet, TripTables, AccountsV9Test, Callback, GoogleTest

### Community 12 - "Дизайн-система и продавцы"
Cohesion: 0.08
Nodes (30): AppIconScreen(), fabVisible(), Haptic, Motion, pressable(), Z, ZC, ZeniAmount() (+22 more)

### Community 13 - "Обработка пушей"
Cohesion: 0.10
Nodes (9): PushItemEntity, Parsed, PushProcessor, Reparsed, Trace, TripChoice, Auto, Picked (+1 more)

### Community 14 - "Сканер и конвертация"
Cohesion: 0.08
Nodes (41): dayTitle(), money(), signedMoney(), startOfDay(), AccountScreen(), BalanceSpark(), dayLabel(), Keypad() (+33 more)

### Community 15 - "Поездки"
Cohesion: 0.10
Nodes (26): Country, TripEntity, TripStats, Summary, TripStatus, State, ACTIVE, FINISHED (+18 more)

### Community 16 - "Умный классификатор"
Cohesion: 0.06
Nodes (48): Basis, GEMINI, GROUP, HISTORY, MANUAL, MERCHANT, NONE, RULE (+40 more)

### Community 17 - "Теги и подкатегории"
Cohesion: 0.07
Nodes (5): Special, TagsToSubs, pull(), push(), feeCategory()

### Community 18 - "Главный экран и счета"
Cohesion: 0.05
Nodes (9): MiniStat(), SparkMode, agoShort(), BarHint, FitText(), HeaderTab(), plural(), sourceIcon() (+1 more)

### Community 20 - "Pro-листы таблицы"
Cohesion: 0.09
Nodes (11): Pro, Calc, Group, AVAILABLE, CRYPTO, DEBT, INVEST, OTHER (+3 more)

### Community 21 - "Свои иконки и прогресс"
Cohesion: 0.08
Nodes (8): Settings, Art, ArtIcon(), CustomIcon(), IconFiles, L, path(), WalletRedMint()

### Community 22 - "Таблицы чеков"
Cohesion: 0.12
Nodes (7): ReceiptTables, ReceiptItem, save(), tripOfItem(), itemKey(), ReceiptsFromSheetTest, ReceiptTest

### Community 23 - "Категории и добавление"
Cohesion: 0.10
Nodes (30): fullName(), orderByUsage(), rootMap(), AddScreen(), BasicField(), CalculatorDialog(), CatCell(), CategoryPicker() (+22 more)

### Community 24 - "Коллекция товаров"
Cohesion: 0.15
Nodes (12): KnMerchantAlias, KnProduct, ZeniCollection, Price, ProductCard, ProductRow, Stats, StoreCard (+4 more)

### Community 25 - "Сопоставление текста"
Cohesion: 0.11
Nodes (15): KnMerchant, KnText, Measures, MerchantMatcher, Match, Ambiguous, Known, New (+7 more)

### Community 26 - "Доски (Boards)"
Cohesion: 0.19
Nodes (3): Board, Boards, Input

### Community 27 - "Тесты знаний"
Cohesion: 0.11
Nodes (3): KnowledgeTest, Callback, Callback

### Community 28 - "Математика чеков"
Cohesion: 0.14
Nodes (3): Doc, ItemMoney, SmartClassification171Test

### Community 29 - "Чеки в поездках"
Cohesion: 0.11
Nodes (8): TripRules, Exclusions, Mode, AUTO, MANUAL, SMART, Suggestion, TravelStage3Test

### Community 30 - "Формат Pro-листов"
Cohesion: 0.20
Nodes (3): ChartSpec, ProFormat, Tech

### Community 31 - "Приёмка и сохранение чеков"
Cohesion: 0.17
Nodes (5): Outcome, AlreadySaved, Error, Saved, AcceptanceTest

### Community 32 - "Подтверждение удаления"
Cohesion: 0.09
Nodes (9): AppIconImage(), IconCard(), IconPreview(), PreviewMode, HOME, LIST, LOCK, SPLASH (+1 more)

### Community 33 - "Безопасность копий"
Cohesion: 0.17
Nodes (5): BackupSafety, Counts, Head, Slot, BackupSafetyTest

### Community 34 - "Экраны бюджетов"
Cohesion: 0.15
Nodes (23): moneyShort(), BudgetBar(), BudgetCard(), budgetColor(), BudgetDialog(), BudgetsScreen(), CategoryScreen(), SortToggle() (+15 more)

### Community 35 - "Иконки приложения"
Cohesion: 0.19
Nodes (3): AppIcons, Variant, AppIconTest

### Community 36 - "Таксономия"
Cohesion: 0.15
Nodes (8): KnLog, KnStatus, KnTaxon, Taxonomy, AddResult, Added, Duplicate, Invalid

### Community 40 - "DeleteAccount (модуль)"
Cohesion: 0.10
Nodes (4): Choice(), DeleteAccountFlow(), SwipeToConfirm(), Warn()

### Community 41 - "OpConvert (модуль)"
Cohesion: 0.18
Nodes (4): OpConvert, Preview, TransferRouteEntity, OpConvertTest

### Community 43 - "StatusScreen (модуль)"
Cohesion: 0.14
Nodes (13): ago(), Group(), KnowledgeBlock(), Line(), Lvl, BAD, OK, WARN (+5 more)

### Community 44 - "RuleIssues (модуль)"
Cohesion: 0.16
Nodes (6): MerchantRuleEntity, SourceRuleEntity, Importer, OldLinks, RuleIssues, Issue

### Community 45 - "MerchantIdentity (модуль)"
Cohesion: 0.14
Nodes (5): Knowledge, MerchantIdentity, Candidate, Resolution, pickMerchant()

### Community 46 - "Candles (модуль)"
Cohesion: 0.13
Nodes (16): Candle, Candles, PeriodType, DAY, MONTH, PERIOD, WEEK, YEAR (+8 more)

### Community 47 - "ReceiptDup (модуль)"
Cohesion: 0.16
Nodes (8): DupDecisions, ReceiptDup, Level, LIKELY, POSSIBLE, Match, Pair2, ReceiptDupScreen()

### Community 48 - "OtherScreens (модуль)"
Cohesion: 0.14
Nodes (14): AccountKind, DeletedAccountsDialog(), restoreAccount(), rememberTotal(), AccountDialog(), AccountGroups, AccountRow(), AccountsScreen() (+6 more)

### Community 49 - "Matching (модуль)"
Cohesion: 0.16
Nodes (13): KnRule, RuleScope, Learning, Decision, ProductChoice, Report, RuleEngine, Decision (+5 more)

### Community 50 - "ManualPurchase (модуль)"
Cohesion: 0.17
Nodes (14): ManualPurchase, Line, Match, Plan, Result, Error, Saved, BackHandlerCompat() (+6 more)

### Community 52 - "Boards (модуль)"
Cohesion: 0.10
Nodes (20): Area, NumFmt, St, BOLD, CARD, CARD_LABEL, CARD_SUB, CARD_VALUE (+12 more)

### Community 53 - "PriceIntel (модуль)"
Cohesion: 0.17
Nodes (14): PriceIntel, Assortment, Check, Delta, Dir, DOWN, SAME, UP (+6 more)

### Community 56 - "ReceiptMath (модуль)"
Cohesion: 0.14
Nodes (10): d(), hints(), Currency, ReceiptMath, Check, Option, Status, AMBIGUOUS (+2 more)

### Community 57 - "AccountMatch (модуль)"
Cohesion: 0.16
Nodes (8): AccountMatch, Hit, PushRouting, Decision, Op, Review, Transfer, AuditTest

### Community 58 - "CollectionScreenTest (модуль)"
Cohesion: 0.15
Nodes (4): ColChip(), CollectionData, CollectionList(), CollectionScreenTest

### Community 59 - "LogicTest (модуль)"
Cohesion: 0.15
Nodes (8): TransferEntity, balances(), range(), BudgetTest, CandlesTest, LogicTest, RetentionTest, TripTablesTest

### Community 61 - "DesignPolishTest (модуль)"
Cohesion: 0.17
Nodes (5): balanceSteps(), BalStep, GroupDigits, OffsetMapping, DesignPolishTest

### Community 63 - "ReceiptAi (модуль)"
Cohesion: 0.20
Nodes (6): ReceiptAi, AiException, Result, Stats, Tree, ReceiptData

### Community 66 - "BankFxTest (модуль)"
Cohesion: 0.17
Nodes (3): Fx, Info, BankFxTest

### Community 67 - "ZeniActivity (модуль)"
Cohesion: 0.12
Nodes (4): Seed, isTab(), LockScreen(), SplashOverlay()

### Community 70 - "Logic (модуль)"
Cohesion: 0.15
Nodes (11): calc(), clean(), Currency, CustomPeriod, evalExpr(), isExpression(), moneyRaw(), Privacy (+3 more)

### Community 72 - "Integrity (модуль)"
Cohesion: 0.16
Nodes (8): Integrity, Issue, Level, ERROR, INFO, OK, WARN, Money

### Community 73 - "SyncWorker (модуль)"
Cohesion: 0.16
Nodes (4): SyncWorker, GoogleScreen(), Info(), PreviewBlock()

### Community 75 - "MerchantIdentity (модуль)"
Cohesion: 0.17
Nodes (13): MerchantTypes, Ctx, CLOTHING, COSMETICS, ELECTRONICS, FOOD_SERVICE, GROCERY, OTHER (+5 more)

### Community 76 - "ReceiptSaver (модуль)"
Cohesion: 0.24
Nodes (5): ReceiptSaver, AddPlan, DeletePlan, Draft, RemovePlan

### Community 79 - "ZeniActivity (модуль)"
Cohesion: 0.14
Nodes (5): MonetaTheme(), OnboardingScreen(), Tab, ZeniActivity, AuthenticationCallback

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
Cohesion: 0.19
Nodes (15): Achievement, historyOps(), HistoryReport, Level, level(), Log, Rarity, COMMON (+7 more)

### Community 84 - "Wrapped (модуль)"
Cohesion: 0.18
Nodes (10): Wrapped, Card, Period, Span, ALL, DAY, MONTH, QUARTER (+2 more)

### Community 88 - "release-candidate.yml (модуль)"
Cohesion: 0.13
Nodes (14): concurrency, cancel-in-progress, group, ref, jobs, name, on, workflow_dispatch (+6 more)

### Community 90 - "MerchantIdentity (модуль)"
Cohesion: 0.26
Nodes (9): MerchantDirectory, Entry, Source, BANK, HISTORY, KNOWN, MerchantPick, MerchantPicker() (+1 more)

### Community 92 - "ci.yml (модуль)"
Cohesion: 0.14
Nodes (14): jobs, tests, if, name, run, uses, with, runs-on (+6 more)

### Community 93 - "QuickInput (модуль)"
Cohesion: 0.26
Nodes (3): QuickInput, Template, QuickSaveTest

### Community 94 - "rollback.yml (модуль)"
Cohesion: 0.15
Nodes (12): concurrency, cancel-in-progress, group, jobs, rollback, name, permissions, contents (+4 more)

### Community 95 - "rollback.yml (модуль)"
Cohesion: 0.15
Nodes (13): GH_TOKEN, TO, steps, env, if, name, run, uses (+5 more)

### Community 96 - "DeleteConfirmTest (модуль)"
Cohesion: 0.31
Nodes (4): DeletePreview, Effect, Info, DeleteConfirmTest

### Community 97 - "KnIntegrity (модуль)"
Cohesion: 0.22
Nodes (8): KnProductAlias, KnIntegrity, Counts, Issue, Level, ERROR, OK, WARN

### Community 98 - "Classifier (модуль)"
Cohesion: 0.15
Nodes (10): TxKind, CASHBACK, FEE, PLAIN, REFUND, WITHDRAWAL, TxType, EXPENSE (+2 more)

### Community 100 - "PushLogScreen (модуль)"
Cohesion: 0.36
Nodes (7): Compare(), Field(), kindLabel(), LogRow(), PushLogCardScreen(), statusColor(), statusIcon()

### Community 101 - "Recurring (модуль)"
Cohesion: 0.35
Nodes (4): Recurring, Suggestion, DueRecurringBanner(), RecurringScreen()

### Community 102 - "KnowledgeBackup (модуль)"
Cohesion: 0.27
Nodes (5): KnowledgeBackup, Check, Entry, Manifest, Report

### Community 103 - "CollectionScreen (модуль)"
Cohesion: 0.36
Nodes (11): CollectionError(), CollectionScreen(), day(), deltaColor(), fmtQty(), Head(), KV(), PriceChart() (+3 more)

### Community 106 - "ReceiptPlan (модуль)"
Cohesion: 0.29
Nodes (8): build(), Line, mixedTrips(), Mode, CATEGORIES, ITEMS, ONE, plain()

### Community 108 - "release-candidate.yml (модуль)"
Cohesion: 0.20
Nodes (10): GH_TOKEN, rc, environment, runs-on, steps, timeout-minutes, env, name (+2 more)

### Community 109 - "rollback.yml (модуль)"
Cohesion: 0.20
Nodes (10): default, description, type, dry_run, to, on, workflow_dispatch, description (+2 more)

### Community 111 - "SaveFeedback (модуль)"
Cohesion: 0.24
Nodes (5): SaveSummary, Lines, SaveFeedback, Event, SaveSound

### Community 114 - "release-candidate.yml (модуль)"
Cohesion: 0.22
Nodes (9): with, cache-read-only, distribution, fetch-depth, java-version, name, path, ref (+1 more)

### Community 115 - "AppearanceScreen (модуль)"
Cohesion: 0.42
Nodes (7): AppearanceScreen(), Mini(), Preview(), Section(), Segmented(), ThemeCard(), Palette

### Community 119 - "MerchantIdentity (модуль)"
Cohesion: 0.25
Nodes (8): Status, AMBIGUOUS, CONFIRM, DAMAGED, KNOWN, MISSING, RECOGNIZED, UNREADABLE

### Community 120 - "PriceIntel (модуль)"
Cohesion: 0.25
Nodes (8): Status, DOWN, FIRST_IN_STORE, NEW_PRODUCT, NO_PRICE, SAME, UNKNOWN_PRODUCT, UP

### Community 121 - "ZeniInsights (модуль)"
Cohesion: 0.25
Nodes (8): Kind, AVG_PURCHASE, BUDGET, CATEGORY_CHANGE, CATEGORY_SHARE, PRICE_CHANGE, RECURRING, WEEKDAY

### Community 123 - "ReceiptAi (модуль)"
Cohesion: 0.29
Nodes (7): Fail, BAD_KEY, BAD_RESPONSE, MODEL, NETWORK, OVERLOADED, QUOTA

### Community 124 - "AnalyticsScreen (модуль)"
Cohesion: 0.43
Nodes (4): AnalyticsScreen(), Card(), Stat(), Title()

### Community 127 - "ScanScreen (модуль)"
Cohesion: 0.33
Nodes (6): RFilter, ALL, ARCHIVE, ERR, REVIEW, WORK

## Knowledge Gaps
- **162 isolated node(s):** `ACTIVITY`, `SPENT`, `INCOME`, `OPS`, `RECEIPTS` (+157 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 514 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **47 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `CategoryEntity` connect `Сущности и резервная копия` to `Иконки и IconStudio`, `Миграции и банк-переводы`, `База Room и журнал пушей`, `Экраны пушей и добавления`, `Бэкап настроек`, `Ежедневная сводка`, `Импорт и аналитика`, `Строки таблицы и счета`, `Дизайн-система и продавцы`, `Обработка пушей`, `Сканер и конвертация`, `Поездки`, `Умный классификатор`, `Теги и подкатегории`, `Pro-листы таблицы`, `Таблицы чеков`, `Категории и добавление`, `Коллекция товаров`, `Доски (Boards)`, `Чеки в поездках`, `Приёмка и сохранение чеков`, `Экраны бюджетов`, `Выбор продавца`, `OpConvert (модуль)`, `ContextClassificationTest (модуль)`, `RuleIssues (модуль)`, `ThailandBankTest (модуль)`, `TravelReceiptTest (модуль)`, `SmartClassificationTest (модуль)`, `LogicTest (модуль)`, `BankSafetyTest (модуль)`, `Purpose (модуль)`, `PriceIntelTest (модуль)`, `InsightsTest (модуль)`, `Logic (модуль)`, `WrappedPeriodsTest (модуль)`, `ProgressWrappedTest (модуль)`, `Wrapped (модуль)`, `QuickInput (модуль)`, `DeleteConfirmTest (модуль)`, `KnIntegrity (модуль)`, `PurposeDailyTest (модуль)`, `ManualPurchaseTest (модуль)`, `PushTest (модуль)`?**
  _High betweenness centrality (0.106) - this node is a cross-community bridge._
- **Are the 28 inferred relationships involving `OperationEntity` (e.g. with `.apply()` and `.r167_addItem_toBankLinkedReceipt_doesNotIncreaseCharge()`) actually correct?**
  _`OperationEntity` has 28 INFERRED edges - model-reasoned connections that need verification._
- **What connects `ACTIVITY`, `SPENT`, `INCOME` to the rest of the system?**
  _162 weakly-connected nodes found - possible missing edges._
- **Should `Синхронизация Google Sheets` be split into smaller, more focused modules?**
  _Cohesion score 0.050284031138228484 - nodes in this community are weakly interconnected._
- **Why does `AccountEntity` connect `Сущности и резервная копия` to `Миграции и банк-переводы`, `База Room и журнал пушей`, `Бэкап настроек`, `Строки таблицы и счета`, `Обработка пушей`, `Сканер и конвертация`, `Поездки`, `Теги и подкатегории`, `Pro-листы таблицы`, `Таблицы чеков`, `Доски (Boards)`, `Чеки в поездках`, `Приёмка и сохранение чеков`, `DeleteAccount (модуль)`, `OpConvert (модуль)`, `ContextClassificationTest (модуль)`, `RuleIssues (модуль)`, `OtherScreens (модуль)`, `ManualPurchase (модуль)`, `ThailandBankTest (модуль)`, `TravelReceiptTest (модуль)`, `SmartClassificationTest (модуль)`, `AccountMatch (модуль)`, `LogicTest (модуль)`, `PriceDiscountTest (модуль)`, `DesignPolishTest (модуль)`, `BankSafetyTest (модуль)`, `BankFxTest (модуль)`, `PriceIntelTest (модуль)`, `Logic (модуль)`, `ReceiptSaver (модуль)`, `ProgressWrappedTest (модуль)`, `DeleteConfirmTest (модуль)`, `PushLogScreen (модуль)`, `ManualPurchaseTest (модуль)`?**
  _High betweenness centrality (0.076) - this node is a cross-community bridge._
- **Are the 31 inferred relationships involving `CategoryEntity` (e.g. with `.run()` and `pull()`) actually correct?**
  _`CategoryEntity` has 31 INFERRED edges - model-reasoned connections that need verification._
- **Should `Сущности и резервная копия` be split into smaller, more focused modules?**
  _Cohesion score 0.06077630234933606 - nodes in this community are weakly interconnected._