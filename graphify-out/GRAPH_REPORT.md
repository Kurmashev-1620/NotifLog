# Graph Report - notiflog  (2026-12-23)

## Corpus Check
- 199 files · ~273,074 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 31 file(s) not represented in the graph (top: .xml 22, (none) 2, .properties 2)

## Summary
- 3796 nodes · 12040 edges · 161 communities (109 shown, 52 thin omitted)
- Extraction: 93% EXTRACTED · 7% INFERRED · 0% AMBIGUOUS · INFERRED: 843 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `04de3118`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- SheetFormat
- AppRoot
- Backdrop.kt
- AppIcons.kt
- База Room и журнал пушей
- MonetaApp
- HomeScreen.kt
- ReceiptAi
- Import.kt
- QuickSaveTest
- Строки таблицы и счета
- Хранилище знаний
- DesignSystem.kt
- .process
- OnboardingTest
- TripEntity
- SmartClassifier.kt
- .afterOpen
- .cards
- ZeniScreens.kt
- .overview
- AddScreen.kt
- GoogleSync.kt
- InsightsTest
- Коллекция товаров
- GeminiCheck.kt
- Доски (Boards)
- .handle
- .norm
- AppIconTest.kt
- Формат Pro-листов
- Приёмка и сохранение чеков
- PeriodType
- BackupSafety
- Group
- ReceiptItem
- .afterSave
- Репозиторий знаний
- MonetaApp
- .classify
- TripScreen.kt
- OperationEntity
- ContextClassificationTest (модуль)
- WrappedScreen.kt
- Text
- Status
- CandlesScreen.kt
- CollectionScreenTest.kt
- OtherScreens.kt
- BackdropTest
- ManualPurchase
- ThailandBankTest (модуль)
- Boards (модуль)
- .itemsFromJson
- TravelReceiptTest (модуль)
- ProductSplitTest.kt
- SmartClassificationTest.kt
- ReceiptDupScreen
- CollectionScreen.kt
- SmartClassification171Test.kt
- PriceIntel
- DesignPolishTest (модуль)
- BankSafetyTest (модуль)
- AccountsV9Test.kt
- SecretStore
- KnJson
- RestoreIssues
- ThemesTest.kt
- workmanagertestinithelper
- applicationprovider
- CategoryEntity
- .rate
- Integrity (модуль)
- SheetFormat.kt
- Recurring
- MerchantTypes
- Purpose
- StatusEngine
- Setup
- ci.yml (модуль)
- release.yml (модуль)
- release.yml (модуль)
- Progress (модуль)
- LogicTest.kt
- GoogleAuth.kt
- Block5Test
- release-candidate.yml (модуль)
- TripRules
- ImportTest
- ci.yml (модуль)
- SyncStatusTest
- rollback.yml (модуль)
- rollback.yml (модуль)
- IconStudio.kt
- ProgressWrappedTest
- .decide
- XlsxReader
- NewTripDialog
- AppearanceScreen
- .lastChange
- IconStudio.kt
- ReceiptDup
- MerchantPicker
- TableVaultTest
- release-candidate.yml (модуль)
- rollback.yml (модуль)
- Group
- TravelStage3Test.kt
- assertfalse
- .load
- release-candidate.yml (модуль)
- PurposeDailyTest.kt
- PriceDiscountTest
- .add
- Analysis
- Status
- .restore
- ReceiptQueue.kt
- money
- .observations
- BankFxTest
- ScanScreen.kt
- ScanScreen (модуль)
- calendar
- ReceiptQueue
- .afterSave
- ZeniActivity.kt
- PushStep
- ManualPurchaseScreen.kt
- AppDb
- .of
- backdrop_slices.py
- OffsetMapping
- BudgetCard
- MerchantSelectorTest
- RepeatOperationTest
- ReceiptItem
- SubMode
- Backdrop
- jsonobject
- Basis
- DayPart
- Flow
- .start
- Lvl
- AnalyticsScreen
- .ordered
- Callback
- Daily
- StatusScreen.kt

## God Nodes (most connected - your core abstractions)
1. `MonetaDao` - 174 edges
2. `OperationEntity` - 138 edges
3. `CategoryEntity` - 128 edges
4. `AccountEntity` - 110 edges
5. `Text` - 91 edges
6. `ReceiptEntity` - 89 edges
7. `ReceiptItem` - 76 edges
8. `money()` - 74 edges
9. `MonetaApp` - 56 edges
10. `AppDb` - 55 edges

## Surprising Connections (you probably didn't know these)
- `AddScreen()` --calls--> `isExpression()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/AddScreen.kt → moneta/src/main/java/com/kurmashev/moneta/data/Logic.kt
- `RepeatOperationTest` --calls--> `AccountEntity`  [INFERRED]
  moneta/src/test/java/com/kurmashev/moneta/RepeatOperationTest.kt → moneta/src/main/java/com/kurmashev/moneta/data/Entities.kt
- `RepeatOperationTest` --calls--> `CategoryEntity`  [INFERRED]
  moneta/src/test/java/com/kurmashev/moneta/RepeatOperationTest.kt → moneta/src/main/java/com/kurmashev/moneta/data/Entities.kt
- `RepeatOperationTest` --calls--> `OperationEntity`  [INFERRED]
  moneta/src/test/java/com/kurmashev/moneta/RepeatOperationTest.kt → moneta/src/main/java/com/kurmashev/moneta/data/Entities.kt
- `RepeatOperationTest` --calls--> `startOfDay()`  [INFERRED]
  moneta/src/test/java/com/kurmashev/moneta/RepeatOperationTest.kt → moneta/src/main/java/com/kurmashev/moneta/data/Logic.kt

## Import Cycles
- None detected.

## Communities (161 total, 52 thin omitted)

### Community 0 - "SheetFormat"
Cohesion: 0.23
Nodes (3): SheetFormat, Pal, SheetDef

### Community 1 - "AppRoot"
Cohesion: 0.11
Nodes (18): PushStatus, ImportScreen(), InfoCard(), InsightsScreen(), Compare(), Field(), kindLabel(), LogRow() (+10 more)

### Community 2 - "Backdrop.kt"
Cohesion: 0.14
Nodes (7): backdrop(), BackdropAnchor, backdropList(), backdropRoot(), rememberSegs(), rootPage(), Segs

### Community 3 - "AppIcons.kt"
Cohesion: 0.18
Nodes (9): AppIconImage(), IconCard(), IconPreview(), PreviewMode, HOME, LIST, LOCK, SPLASH (+1 more)

### Community 4 - "База Room и журнал пушей"
Cohesion: 0.05
Nodes (3): MonetaDao, CatUsage, PushLogEntity

### Community 5 - "MonetaApp"
Cohesion: 0.15
Nodes (3): ProposalStyle, sectionIcon(), UpdateState

### Community 6 - "HomeScreen.kt"
Cohesion: 0.09
Nodes (19): moneyShort(), agoShort(), BarHint, CategoryRow(), CatSlice, Chip(), CurrencyChips(), DateBox() (+11 more)

### Community 7 - "ReceiptAi"
Cohesion: 0.13
Nodes (13): ReceiptAi, AiException, Fail, BAD_KEY, BAD_RESPONSE, MODEL, NETWORK, OVERLOADED (+5 more)

### Community 8 - "Import.kt"
Cohesion: 0.25
Nodes (5): ImpOp, ImportParser, ImportResult, ImpTransfer, ParsedImport

### Community 9 - "QuickSaveTest"
Cohesion: 0.12
Nodes (8): QuickInput, Template, SaveSummary, Lines, SaveFeedback, Event, SaveSound, QuickSaveTest

### Community 10 - "Строки таблицы и счета"
Cohesion: 0.12
Nodes (5): push(), SheetRows, CatStats, TripSheet, GoogleTest

### Community 11 - "Хранилище знаний"
Cohesion: 0.09
Nodes (3): KnLog, KnMerchantAlias, KnowledgeDao

### Community 12 - "DesignSystem.kt"
Cohesion: 0.09
Nodes (28): AppIconScreen(), fabVisible(), Haptic, Motion, pressable(), Z, ZC, ZeniAmount() (+20 more)

### Community 13 - ".process"
Cohesion: 0.08
Nodes (12): AccountMatch, Hit, Parsed, PushProcessor, Reparsed, Trace, PushRouting, Decision (+4 more)

### Community 14 - "OnboardingTest"
Cohesion: 0.15
Nodes (3): leftText(), integrityResult(), OnboardingTest

### Community 15 - "TripEntity"
Cohesion: 0.21
Nodes (4): TripStats, Summary, TripStatus, tripDays()

### Community 16 - "SmartClassifier.kt"
Cohesion: 0.11
Nodes (34): CategoryStatus, CONFIRM, KNOWN, PROPOSED, classify(), compatible(), contextCategory(), d() (+26 more)

### Community 17 - ".afterOpen"
Cohesion: 0.08
Nodes (7): ControlTotals, MigrationGuard, Gen, Report, KnowledgeTest, Callback, Callback

### Community 18 - ".cards"
Cohesion: 0.16
Nodes (10): Wrapped, Card, Period, Span, ALL, DAY, MONTH, QUARTER (+2 more)

### Community 20 - ".overview"
Cohesion: 0.12
Nodes (4): Boards, Pro, Calc, ProSheetsTest

### Community 21 - "AddScreen.kt"
Cohesion: 0.11
Nodes (25): fullName(), orderByUsage(), AddScreen(), BasicField(), CalculatorDialog(), CatCell(), CategoryPicker(), DateChip() (+17 more)

### Community 22 - "GoogleSync.kt"
Cohesion: 0.13
Nodes (15): create(), email(), ensureLayout(), ensureSpreadsheet(), info(), read(), Result, run() (+7 more)

### Community 23 - "InsightsTest"
Cohesion: 0.13
Nodes (11): ZeniInsights, Insight, Kind, AVG_PURCHASE, BUDGET, CATEGORY_CHANGE, CATEGORY_SHARE, PRICE_CHANGE (+3 more)

### Community 24 - "Коллекция товаров"
Cohesion: 0.15
Nodes (11): KnProduct, ZeniCollection, Price, ProductCard, ProductRow, Stats, StoreCard, StoreCmp (+3 more)

### Community 25 - "GeminiCheck.kt"
Cohesion: 0.09
Nodes (20): ApiError, call(), classify(), Outcome, API_DISABLED, BAD_KEY, BILLING, EMPTY (+12 more)

### Community 26 - "Доски (Boards)"
Cohesion: 0.18
Nodes (3): Board, Input, ChartSpec

### Community 28 - ".norm"
Cohesion: 0.17
Nodes (12): MerchantMatcher, Match, Ambiguous, Known, New, Query, ProductMatcher, Match (+4 more)

### Community 29 - "AppIconTest.kt"
Cohesion: 0.18
Nodes (3): AppIcons, Variant, AppIconTest

### Community 31 - "Приёмка и сохранение чеков"
Cohesion: 0.16
Nodes (5): Outcome, AlreadySaved, Error, Saved, AcceptanceTest

### Community 32 - "PeriodType"
Cohesion: 0.12
Nodes (18): Candle, Candles, PeriodType, DAY, MONTH, PERIOD, WEEK, YEAR (+10 more)

### Community 33 - "BackupSafety"
Cohesion: 0.15
Nodes (7): BackupSafety, Counts, Head, Preview, Slot, Found, BackupSafetyTest

### Community 34 - "Group"
Cohesion: 0.18
Nodes (11): Group, AI, APP, BACKUP, BANK, DATA, GOOGLE, KNOWLEDGE (+3 more)

### Community 36 - ".afterSave"
Cohesion: 0.10
Nodes (23): KnProductAlias, KnRule, KnTaxon, RuleScope, KnIntegrity, Counts, Issue, Level (+15 more)

### Community 37 - "Репозиторий знаний"
Cohesion: 0.11
Nodes (6): KnowledgeBackup, Check, Entry, Manifest, Report, KnowledgeRepo

### Community 38 - "MonetaApp"
Cohesion: 0.10
Nodes (8): SyncWorker, MonetaApp, Observer, Prefs, GoogleScreen(), Info(), PreviewBlock(), feeKey()

### Community 39 - ".classify"
Cohesion: 0.13
Nodes (3): Classifier, ClassifierTest, KindsTest

### Community 40 - "TripScreen.kt"
Cohesion: 0.19
Nodes (14): rootMap(), tripDates(), tripStateColor(), ActionRow(), AttachOps(), ExclusionsDialog(), flagOf(), MiniStat() (+6 more)

### Community 41 - "OperationEntity"
Cohesion: 0.14
Nodes (4): OpConvert, Preview, PushLinkEntity, OpConvertTest

### Community 43 - "WrappedScreen.kt"
Cohesion: 0.09
Nodes (3): UpdateDialog(), Release, Updater

### Community 44 - "Text"
Cohesion: 0.16
Nodes (25): Text, Seed, hasPushAccess(), applyBase(), Bullet(), CheckLine(), CurrencyStep(), fieldColors() (+17 more)

### Community 45 - "Status"
Cohesion: 0.19
Nodes (10): MerchantName, Status, AMBIGUOUS, CONFIRM, DAMAGED, KNOWN, MISSING, RECOGNIZED (+2 more)

### Community 46 - "CandlesScreen.kt"
Cohesion: 0.11
Nodes (5): SparkMode, Choice(), DeleteAccountFlow(), SwipeToConfirm(), Warn()

### Community 48 - "OtherScreens.kt"
Cohesion: 0.11
Nodes (24): AccountKind, AccountScreen(), MiniStat(), rememberBackdropAnchor(), isCustomIcon(), DeletedAccountsDialog(), restoreAccount(), CatIcon() (+16 more)

### Community 50 - "ManualPurchase"
Cohesion: 0.13
Nodes (9): newId(), ManualPurchase, Line, Match, Plan, Result, Error, Saved (+1 more)

### Community 52 - "Boards (модуль)"
Cohesion: 0.10
Nodes (20): Area, NumFmt, St, BOLD, CARD, CARD_LABEL, CARD_SUB, CARD_VALUE (+12 more)

### Community 53 - ".itemsFromJson"
Cohesion: 0.24
Nodes (6): ReceiptSaver, AddPlan, DeletePlan, Draft, RemovePlan, SavedReceipt()

### Community 55 - "ProductSplitTest.kt"
Cohesion: 0.14
Nodes (6): KnStatus, KnText, Measures, ProductSplit, Result, ProductSplitTest

### Community 58 - "CollectionScreen.kt"
Cohesion: 0.25
Nodes (16): ColChip(), CollectionError(), CollectionList(), CollectionScreen(), day(), deltaColor(), fmtQty(), Head() (+8 more)

### Community 59 - "SmartClassification171Test.kt"
Cohesion: 0.07
Nodes (14): Currency, ReceiptMath, Check, Doc, ItemMoney, Option, Status, AMBIGUOUS (+6 more)

### Community 60 - "PriceIntel"
Cohesion: 0.16
Nodes (14): PriceIntel, Assortment, Check, Delta, Dir, DOWN, SAME, UP (+6 more)

### Community 61 - "DesignPolishTest (модуль)"
Cohesion: 0.36
Nodes (3): balanceSteps(), BalStep, DesignPolishTest

### Community 64 - "SecretStore"
Cohesion: 0.15
Nodes (6): SecretStore, State, ENCRYPTED, NONE, PLAIN_FALLBACK, UNREADABLE

### Community 67 - "ThemesTest.kt"
Cohesion: 0.18
Nodes (3): Appearance, themeIdOf(), ThemesTest

### Community 69 - "applicationprovider"
Cohesion: 0.07
Nodes (5): Export, PrefsBackup, FullRestoreTest, GameBlockTest, AnalyticsTest

### Community 70 - "CategoryEntity"
Cohesion: 0.10
Nodes (28): Backup, Content, Budgets, BudgetState, AccountEntity, BudgetEntity, CategoryEntity, MerchantRuleEntity (+20 more)

### Community 71 - ".rate"
Cohesion: 0.20
Nodes (3): BaseCurrency, RateBook, Rates

### Community 72 - "Integrity (модуль)"
Cohesion: 0.16
Nodes (8): Integrity, Issue, Level, ERROR, INFO, OK, WARN, Money

### Community 74 - "Recurring"
Cohesion: 0.31
Nodes (5): Recurring, Suggestion, DueRecurringBanner(), RecurringDialog(), RecurringScreen()

### Community 75 - "MerchantTypes"
Cohesion: 0.14
Nodes (16): MerchantTypes, Ctx, CLOTHING, COSMETICS, ELECTRONICS, FOOD_SERVICE, GROCERY, OTHER (+8 more)

### Community 77 - "StatusEngine"
Cohesion: 0.06
Nodes (36): StatusEngine, Check, Inputs, State, CHECKING, ERROR, INFO, N_A (+28 more)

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

### Community 84 - "LogicTest.kt"
Cohesion: 0.16
Nodes (9): calc(), evalExpr(), BudgetTest, CalcTest, CandlesTest, LogicTest, RetentionTest, SubcategoryTest (+1 more)

### Community 88 - "release-candidate.yml (модуль)"
Cohesion: 0.13
Nodes (14): concurrency, cancel-in-progress, group, ref, jobs, name, on, workflow_dispatch (+6 more)

### Community 89 - "TripRules"
Cohesion: 0.19
Nodes (6): TripRules, Exclusions, Mode, AUTO, MANUAL, SMART

### Community 92 - "ci.yml (модуль)"
Cohesion: 0.14
Nodes (14): jobs, tests, if, name, run, uses, with, runs-on (+6 more)

### Community 94 - "rollback.yml (модуль)"
Cohesion: 0.15
Nodes (12): concurrency, cancel-in-progress, group, jobs, rollback, name, permissions, contents (+4 more)

### Community 95 - "rollback.yml (модуль)"
Cohesion: 0.15
Nodes (13): GH_TOKEN, TO, steps, env, if, name, run, uses (+5 more)

### Community 96 - "IconStudio.kt"
Cohesion: 0.06
Nodes (3): SliderRow(), SaveBanner(), SummaryRow()

### Community 98 - ".decide"
Cohesion: 0.17
Nodes (10): TxKind, CASHBACK, FEE, PLAIN, REFUND, WITHDRAWAL, TxType, EXPENSE (+2 more)

### Community 100 - "NewTripDialog"
Cohesion: 0.31
Nodes (4): Country, NewTripDialog(), pickDay(), TripDatesDialog()

### Community 101 - "AppearanceScreen"
Cohesion: 0.40
Nodes (8): AppearanceScreen(), BackdropSection(), Mini(), Preview(), Section(), Segmented(), ThemeCard(), Palette

### Community 103 - "IconStudio.kt"
Cohesion: 0.06
Nodes (28): Contrast, Hsl, Hsv, IconLook, IconLibrary, Group, Item, StudioPrefs (+20 more)

### Community 105 - "ReceiptDup"
Cohesion: 0.30
Nodes (6): ReceiptDup, Level, LIKELY, POSSIBLE, Match, Pair2

### Community 106 - "MerchantPicker"
Cohesion: 0.26
Nodes (9): MerchantDirectory, Entry, Source, BANK, HISTORY, KNOWN, MerchantPick, MerchantPicker() (+1 more)

### Community 108 - "release-candidate.yml (модуль)"
Cohesion: 0.20
Nodes (10): GH_TOKEN, rc, environment, runs-on, steps, timeout-minutes, env, name (+2 more)

### Community 109 - "rollback.yml (модуль)"
Cohesion: 0.20
Nodes (10): default, description, type, dry_run, to, on, workflow_dispatch, description (+2 more)

### Community 110 - "Group"
Cohesion: 0.25
Nodes (8): Group, AVAILABLE, CRYPTO, DEBT, INVEST, OTHER, SAVINGS, UNKNOWN

### Community 111 - "TravelStage3Test.kt"
Cohesion: 0.18
Nodes (3): isoOfFlag(), zonesOf(), TravelStage3Test

### Community 113 - ".load"
Cohesion: 0.15
Nodes (4): HeaderArtCard(), HeaderArt, Art, HeaderArtTest

### Community 114 - "release-candidate.yml (модуль)"
Cohesion: 0.22
Nodes (9): with, cache-read-only, distribution, fetch-depth, java-version, name, path, ref (+1 more)

### Community 117 - ".add"
Cohesion: 0.19
Nodes (4): Importer, OldLinks, RuleIssues, Issue

### Community 119 - "Status"
Cohesion: 0.25
Nodes (8): Status, DOWN, FIRST_IN_STORE, NEW_PRODUCT, NO_PRICE, SAME, UNKNOWN_PRODUCT, UP

### Community 120 - ".restore"
Cohesion: 0.07
Nodes (11): PushItemEntity, TransferRouteEntity, Special, TagsToSubs, baseAmount(), pull(), TripChoice, Auto (+3 more)

### Community 122 - "ReceiptQueue.kt"
Cohesion: 0.05
Nodes (5): RecurringWorker, KeepAliveService, PushListener, ReceiptSweepWorker, MonetaWidget

### Community 123 - "money"
Cohesion: 0.11
Nodes (24): clean(), Currency, CustomPeriod, dayTitle(), isExpression(), money(), moneyRaw(), Privacy (+16 more)

### Community 125 - "BankFxTest"
Cohesion: 0.18
Nodes (3): Fx, Info, BankFxTest

### Community 126 - "ScanScreen.kt"
Cohesion: 0.08
Nodes (11): Art, ArtIcon(), CustomIcon(), IconFiles, L, path(), WalletRedMint(), chooseMath() (+3 more)

### Community 127 - "ScanScreen (модуль)"
Cohesion: 0.33
Nodes (6): RFilter, ALL, ARCHIVE, ERR, REVIEW, WORK

### Community 129 - "ReceiptQueue"
Cohesion: 0.05
Nodes (18): ReceiptImage, ReceiptQueue, Added, Duplicate, Ok, Similar, NetworkCallback, ReceiptWorker (+10 more)

### Community 130 - ".afterSave"
Cohesion: 0.39
Nodes (4): Learning, Decision, ProductChoice, Report

### Community 134 - "ZeniActivity.kt"
Cohesion: 0.08
Nodes (5): MonetaTheme(), LockScreen(), Tab, ZeniActivity, AuthenticationCallback

### Community 138 - "ManualPurchaseScreen.kt"
Cohesion: 0.43
Nodes (7): BackHandlerCompat(), ItemRow(), ManualPurchaseScreen(), num(), Pick, plain(), valid()

### Community 139 - "AppDb"
Cohesion: 0.17
Nodes (8): AppDb, KnMerchant, Knowledge, MerchantIdentity, Candidate, Resolution, ReceiptMerchant, pickMerchant()

### Community 140 - ".of"
Cohesion: 0.35
Nodes (4): DeletePreview, Effect, Info, DeleteConfirmTest

### Community 143 - "BudgetCard"
Cohesion: 0.43
Nodes (5): BudgetBar(), BudgetCard(), budgetColor(), BudgetDialog(), BudgetsScreen()

### Community 146 - "ReceiptItem"
Cohesion: 0.14
Nodes (12): ReceiptItem, build(), Line, mixedTrips(), Mode, CATEGORIES, ITEMS, ONE (+4 more)

### Community 147 - "SubMode"
Cohesion: 0.25
Nodes (6): SubMode, ASK, MERCHANT, NONE, RULES, TYPE

### Community 148 - "Backdrop"
Cohesion: 0.31
Nodes (4): Backdrop, Bg, Cfg, Layout

### Community 150 - "Basis"
Cohesion: 0.20
Nodes (10): Basis, GEMINI, GROUP, HISTORY, MANUAL, MERCHANT, NONE, RULE (+2 more)

### Community 151 - "DayPart"
Cohesion: 0.40
Nodes (5): DayPart, DAY, EVENING, MORNING, NIGHT

### Community 152 - "Flow"
Cohesion: 0.40
Nodes (5): Flow, COMPLETED, IN_PROGRESS, NOT_STARTED, SKIPPED

### Community 155 - "Lvl"
Cohesion: 0.40
Nodes (5): Lvl, BAD, INFO, OK, WARN

### Community 156 - "AnalyticsScreen"
Cohesion: 0.17
Nodes (10): Analytics, Delta, Merchant, Summary, DateRange, AnalyticsScreen(), Card(), Stat() (+2 more)

### Community 157 - ".ordered"
Cohesion: 0.22
Nodes (8): State, ACTIVE, FINISHED, PLANNED, ReceiptTripCard(), TripRow(), TripSheet(), tripTitle()

### Community 159 - "Daily"
Cohesion: 0.07
Nodes (32): Daily, Cell, Day, Line, Mode, ACTIVITY, INCOME, OPS (+24 more)

### Community 166 - "StatusScreen.kt"
Cohesion: 0.27
Nodes (9): ActionRow(), ago(), dateTime(), Hint(), IssueList(), IssueRow, SectionCard(), sectionSummary() (+1 more)

## Knowledge Gaps
- **223 isolated node(s):** `Auto`, `Picked`, `None`, `New`, `AlreadySaved` (+218 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 596 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **52 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `CategoryEntity` connect `CategoryEntity` to `База Room и журнал пушей`, `MonetaApp`, `HomeScreen.kt`, `QuickSaveTest`, `Строки таблицы и счета`, `DesignSystem.kt`, `.process`, `SmartClassifier.kt`, `.cards`, `.overview`, `AddScreen.kt`, `InsightsTest`, `Коллекция товаров`, `Доски (Boards)`, `.handle`, `Приёмка и сохранение чеков`, `ReceiptItem`, `.afterSave`, `TripScreen.kt`, `OperationEntity`, `ContextClassificationTest (модуль)`, `CollectionScreenTest.kt`, `OtherScreens.kt`, `ManualPurchase`, `ThailandBankTest (модуль)`, `TravelReceiptTest (модуль)`, `SmartClassificationTest.kt`, `BankSafetyTest (модуль)`, `workmanagertestinithelper`, `applicationprovider`, `Purpose`, `LogicTest.kt`, `Block5Test`, `TripRules`, `ProgressWrappedTest`, `TravelStage3Test.kt`, `assertfalse`, `PurposeDailyTest.kt`, `.restore`, `money`, `AppDb`, `.of`, `MerchantSelectorTest`, `RepeatOperationTest`, `AnalyticsScreen`, `Daily`?**
  _High betweenness centrality (0.100) - this node is a cross-community bridge._
- **Are the 31 inferred relationships involving `OperationEntity` (e.g. with `.apply()` and `AddScreen()`) actually correct?**
  _`OperationEntity` has 31 INFERRED edges - model-reasoned connections that need verification._
- **What connects `Auto`, `Picked`, `None` to the rest of the system?**
  _223 weakly-connected nodes found - possible missing edges._
- **Should `AppRoot` be split into smaller, more focused modules?**
  _Cohesion score 0.10541310541310542 - nodes in this community are weakly interconnected._
- **Why does `AccountEntity` connect `CategoryEntity` to `AppRoot`, `База Room и журнал пушей`, `Строки таблицы и счета`, `.process`, `.overview`, `Доски (Boards)`, `.handle`, `Приёмка и сохранение чеков`, `ReceiptItem`, `OperationEntity`, `ContextClassificationTest (модуль)`, `CandlesScreen.kt`, `CollectionScreenTest.kt`, `OtherScreens.kt`, `ManualPurchase`, `ThailandBankTest (модуль)`, `.itemsFromJson`, `TravelReceiptTest (модуль)`, `SmartClassificationTest.kt`, `DesignPolishTest (модуль)`, `BankSafetyTest (модуль)`, `workmanagertestinithelper`, `applicationprovider`, `.rate`, `LogicTest.kt`, `Block5Test`, `ProgressWrappedTest`, `.decide`, `NewTripDialog`, `TravelStage3Test.kt`, `PriceDiscountTest`, `.add`, `.restore`, `money`, `BankFxTest`, `AppDb`, `.of`, `RepeatOperationTest`, `ReceiptItem`?**
  _High betweenness centrality (0.060) - this node is a cross-community bridge._
- **Are the 33 inferred relationships involving `CategoryEntity` (e.g. with `.run()` and `pull()`) actually correct?**
  _`CategoryEntity` has 33 INFERRED edges - model-reasoned connections that need verification._
- **Should `Backdrop.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.14333333333333334 - nodes in this community are weakly interconnected._