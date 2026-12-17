# Graph Report - notiflog  (2026-12-17)

## Corpus Check
- 197 files · ~271,661 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 31 file(s) not represented in the graph (top: .xml 22, (none) 2, .properties 2)

## Summary
- 3772 nodes · 11931 edges · 158 communities (102 shown, 56 thin omitted)
- Extraction: 93% EXTRACTED · 7% INFERRED · 0% AMBIGUOUS · INFERRED: 797 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `8f8fbeb3`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- SheetFormat
- RecurringEntity
- Backdrop.kt
- .onCreate
- База Room и журнал пушей
- AddScreen.kt
- HomeScreen.kt
- StatusCenter.kt
- ImportTest.kt
- QuickSaveTest
- Строки таблицы и счета
- Хранилище знаний
- DesignSystem.kt
- .process
- OnboardingTest
- TripEntity
- SmartClassifier.kt
- GoogleSync.kt
- .cards
- ZeniScreens.kt
- Pro-листы таблицы
- AddScreen
- KnowledgeTest
- assertequals
- Коллекция товаров
- GeminiCheck.kt
- Доски (Boards)
- .handle
- .find
- ReceiptQueue
- Формат Pro-листов
- Приёмка и сохранение чеков
- .restore
- BackupSafety
- StatusEngine
- FullRestoreTest.kt
- KnRule
- Репозиторий знаний
- MonetaApp
- .classify
- TripDetail
- .toTransfer
- ContextClassificationTest (модуль)
- Updater
- Text
- .of
- AppDb
- CollectionScreenTest.kt
- AccountsScreen
- BackdropTest
- ManualPurchase
- ThailandBankTest (модуль)
- Boards (модуль)
- .itemsFromJson
- TravelReceiptTest (модуль)
- .norm
- SmartClassificationTest.kt
- AccountMatch (модуль)
- CollectionList
- ReceiptAi
- PriceIntel
- DesignPolishTest (модуль)
- BankSafetyTest (модуль)
- applicationprovider
- AppIconTest.kt
- CandlesScreen.kt
- .clear
- ThemesTest.kt
- runblocking
- GameBlockTest
- OperationEntity
- .rate
- Integrity (модуль)
- AnalyticsScreen
- ScanScreen.kt
- MerchantTypes
- Purpose
- IconLook
- Setup
- IconStudioTest
- ci.yml (модуль)
- release.yml (модуль)
- release.yml (модуль)
- Progress (модуль)
- evalExpr
- GoogleAuth.kt
- Block5Test
- Theme (модуль)
- release-candidate.yml (модуль)
- TripRules
- SyncStatusTest
- PeriodType
- ci.yml (модуль)
- Group
- rollback.yml (модуль)
- rollback.yml (модуль)
- WrappedScreen.kt
- ManualPurchaseScreen
- TxType
- BudgetCard
- SmartReview.kt
- DailyTest
- assertnull
- IconStudio
- ReceiptDupScreen
- assertnotnull
- tripStateColor
- release-candidate.yml (модуль)
- rollback.yml (модуль)
- .k
- TravelStage3Test.kt
- KnowledgeBackup
- .load
- release-candidate.yml (модуль)
- Lvl
- PriceDiscountTest
- Trips.kt
- Analysis (модуль)
- Status
- .apply
- calendar
- .start
- .observations
- Fx
- ZeniActivity.kt
- ScanScreen (модуль)
- ReceiptDateTest.kt
- AppRoot
- PushStep
- ColorEditor
- money
- backdrop_slices.py
- AppearanceScreen
- MerchantSelectorTest
- IconLibrary
- ReceiptItem
- SubMode
- Backdrop
- .afterSave
- LookIcon
- NewTripDialog
- ReceiptDup
- TableVaultTest
- DeleteAccount.kt
- Contrast
- Daily
- Callback
- StatusScreen

## God Nodes (most connected - your core abstractions)
1. `MonetaDao` - 174 edges
2. `OperationEntity` - 133 edges
3. `CategoryEntity` - 125 edges
4. `AccountEntity` - 107 edges
5. `ReceiptEntity` - 89 edges
6. `ReceiptItem` - 76 edges
7. `money()` - 74 edges
8. `Text` - 64 edges
9. `MonetaApp` - 55 edges
10. `AppDb` - 55 edges

## Surprising Connections (you probably didn't know these)
- `AddScreen()` --calls--> `isExpression()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/AddScreen.kt → moneta/src/main/java/com/kurmashev/moneta/data/Logic.kt
- `ZeniAmount()` --calls--> `Text`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/DesignSystem.kt → moneta/src/main/java/com/kurmashev/moneta/data/GeminiCheck.kt
- `ZeniButton()` --calls--> `Text`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/DesignSystem.kt → moneta/src/main/java/com/kurmashev/moneta/data/GeminiCheck.kt
- `ZeniEmptyState()` --calls--> `Text`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/DesignSystem.kt → moneta/src/main/java/com/kurmashev/moneta/data/GeminiCheck.kt
- `ZeniFilterChip()` --calls--> `Text`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/DesignSystem.kt → moneta/src/main/java/com/kurmashev/moneta/data/GeminiCheck.kt

## Import Cycles
- None detected.

## Communities (158 total, 56 thin omitted)

### Community 0 - "SheetFormat"
Cohesion: 0.19
Nodes (4): SheetFormat, Pal, SheetDef, SheetInfo

### Community 1 - "RecurringEntity"
Cohesion: 0.28
Nodes (6): RecurringEntity, Recurring, Suggestion, DueRecurringBanner(), RecurringDialog(), RecurringScreen()

### Community 2 - "Backdrop.kt"
Cohesion: 0.14
Nodes (7): backdrop(), BackdropAnchor, backdropList(), backdropRoot(), rememberSegs(), rootPage(), Segs

### Community 3 - ".onCreate"
Cohesion: 0.08
Nodes (15): AppIconImage(), IconCard(), IconPreview(), PreviewMode, HOME, LIST, LOCK, SPLASH (+7 more)

### Community 4 - "База Room и журнал пушей"
Cohesion: 0.05
Nodes (4): MonetaDao, CatUsage, PushLogEntity, pull()

### Community 6 - "HomeScreen.kt"
Cohesion: 0.10
Nodes (27): moneyShort(), CategoryScreen(), SortToggle(), agoShort(), BarHint, CategoryRow(), CatSlice, Chip() (+19 more)

### Community 7 - "StatusCenter.kt"
Cohesion: 0.10
Nodes (7): SaveSummary, Lines, SaveBanner(), SaveFeedback, Event, SaveSound, SummaryRow()

### Community 8 - "ImportTest.kt"
Cohesion: 0.08
Nodes (9): Export, ImpOp, ImportParser, ImportResult, ImpTransfer, ParsedImport, XlsxReader, ImportTest (+1 more)

### Community 9 - "QuickSaveTest"
Cohesion: 0.09
Nodes (15): QuickInput, Template, Kind, AVG_PURCHASE, BUDGET, CATEGORY_CHANGE, CATEGORY_SHARE, PRICE_CHANGE (+7 more)

### Community 10 - "Строки таблицы и счета"
Cohesion: 0.13
Nodes (5): push(), SheetRows, CatStats, TripTables, GoogleTest

### Community 11 - "Хранилище знаний"
Cohesion: 0.09
Nodes (3): KnLog, KnMerchantAlias, KnowledgeDao

### Community 12 - "DesignSystem.kt"
Cohesion: 0.13
Nodes (16): AppIconScreen(), fabVisible(), Haptic, Motion, pressable(), Z, ZC, ZeniButton() (+8 more)

### Community 13 - ".process"
Cohesion: 0.10
Nodes (9): PushItemEntity, PushProcessor, Reparsed, Trace, TripChoice, Auto, Picked, PushScreen() (+1 more)

### Community 14 - "OnboardingTest"
Cohesion: 0.10
Nodes (3): leftText(), integrityResult(), OnboardingTest

### Community 15 - "TripEntity"
Cohesion: 0.21
Nodes (7): TripEntity, TripStatus, State, ACTIVE, FINISHED, PLANNED, tripDays()

### Community 16 - "SmartClassifier.kt"
Cohesion: 0.08
Nodes (44): Basis, GEMINI, GROUP, HISTORY, MANUAL, MERCHANT, NONE, RULE (+36 more)

### Community 17 - "GoogleSync.kt"
Cohesion: 0.13
Nodes (16): baseAmount(), create(), email(), ensureLayout(), ensureSpreadsheet(), info(), read(), Result (+8 more)

### Community 18 - ".cards"
Cohesion: 0.08
Nodes (13): Wrapped, Card, Period, Span, ALL, DAY, MONTH, QUARTER (+5 more)

### Community 19 - "ZeniScreens.kt"
Cohesion: 0.10
Nodes (18): Progress, AchievementCard(), achievementIcon(), CalChip(), cellBg(), dayWord(), FinCalendarScreen(), GameSettingsCard() (+10 more)

### Community 20 - "Pro-листы таблицы"
Cohesion: 0.13
Nodes (3): Pro, Calc, ProSheetsTest

### Community 21 - "AddScreen"
Cohesion: 0.09
Nodes (34): dayTitle(), fullName(), orderByUsage(), AddScreen(), BasicField(), CalculatorDialog(), CatCell(), CategoryPicker() (+26 more)

### Community 22 - "KnowledgeTest"
Cohesion: 0.11
Nodes (3): KnowledgeTest, Callback, Callback

### Community 24 - "Коллекция товаров"
Cohesion: 0.15
Nodes (11): KnProduct, ZeniCollection, Price, ProductCard, ProductRow, Stats, StoreCard, StoreCmp (+3 more)

### Community 25 - "GeminiCheck.kt"
Cohesion: 0.09
Nodes (20): ApiError, call(), classify(), Outcome, API_DISABLED, BAD_KEY, BILLING, EMPTY (+12 more)

### Community 26 - "Доски (Boards)"
Cohesion: 0.17
Nodes (3): Board, Boards, Input

### Community 28 - ".find"
Cohesion: 0.16
Nodes (12): MerchantMatcher, Match, Ambiguous, Known, New, Query, ProductMatcher, Match (+4 more)

### Community 29 - "ReceiptQueue"
Cohesion: 0.05
Nodes (18): ReceiptImage, ReceiptQueue, Added, Duplicate, Ok, Similar, NetworkCallback, ReceiptWorker (+10 more)

### Community 31 - "Приёмка и сохранение чеков"
Cohesion: 0.17
Nodes (5): Outcome, AlreadySaved, Error, Saved, AcceptanceTest

### Community 33 - "BackupSafety"
Cohesion: 0.08
Nodes (9): ControlTotals, MigrationGuard, Gen, Report, BackupSafety, Counts, Head, Slot (+1 more)

### Community 34 - "StatusEngine"
Cohesion: 0.05
Nodes (46): StatusEngine, Check, Group, AI, APP, BACKUP, BANK, DATA (+38 more)

### Community 36 - "KnRule"
Cohesion: 0.11
Nodes (23): KnProductAlias, KnRule, KnTaxon, RuleScope, KnIntegrity, Counts, Issue, Level (+15 more)

### Community 38 - "MonetaApp"
Cohesion: 0.10
Nodes (5): SyncWorker, MonetaApp, Observer, Prefs, feeKey()

### Community 39 - ".classify"
Cohesion: 0.13
Nodes (3): Classifier, BankFxTest, ClassifierTest

### Community 40 - "TripDetail"
Cohesion: 0.22
Nodes (13): rootMap(), tripDates(), ActionRow(), AttachOps(), ExclusionsDialog(), flagOf(), MiniStat(), ModeDialog() (+5 more)

### Community 41 - ".toTransfer"
Cohesion: 0.13
Nodes (11): OpConvert, Preview, PushLinkEntity, PushStatus, TransferRouteEntity, CategoryChips(), ConvertOpDialog(), ConvertTransferDialog() (+3 more)

### Community 43 - "Updater"
Cohesion: 0.24
Nodes (4): checkUpdate(), UpdateDialog(), Release, Updater

### Community 44 - "Text"
Cohesion: 0.21
Nodes (21): Text, Seed, applyBase(), Bullet(), CheckLine(), CurrencyStep(), fieldColors(), Found (+13 more)

### Community 45 - ".of"
Cohesion: 0.16
Nodes (11): MerchantName, Status, AMBIGUOUS, CONFIRM, DAMAGED, KNOWN, MISSING, RECOGNIZED (+3 more)

### Community 46 - "AppDb"
Cohesion: 0.14
Nodes (8): AppDb, KnMerchant, Knowledge, MerchantIdentity, Candidate, Resolution, MerchantProfileSheet(), pickMerchant()

### Community 48 - "AccountsScreen"
Cohesion: 0.17
Nodes (10): AccountKind, AccountDialog(), AccountGroups, AccountRow(), AccountsScreen(), dayShort(), MoreGroup(), MoreRow() (+2 more)

### Community 49 - "BackdropTest"
Cohesion: 0.21
Nodes (3): Bg, C, BackdropTest

### Community 50 - "ManualPurchase"
Cohesion: 0.12
Nodes (9): Preview, ManualPurchase, Line, Match, Plan, Result, Error, Saved (+1 more)

### Community 52 - "Boards (модуль)"
Cohesion: 0.09
Nodes (21): Area, ChartSpec, NumFmt, St, BOLD, CARD, CARD_LABEL, CARD_SUB (+13 more)

### Community 53 - ".itemsFromJson"
Cohesion: 0.27
Nodes (5): ReceiptSaver, AddPlan, DeletePlan, RemovePlan, SavedReceipt()

### Community 55 - ".norm"
Cohesion: 0.14
Nodes (6): KnStatus, KnText, Measures, ProductSplit, Result, ProductSplitTest

### Community 57 - "AccountMatch (модуль)"
Cohesion: 0.16
Nodes (9): AccountMatch, Hit, Parsed, PushRouting, Decision, Op, Review, Transfer (+1 more)

### Community 58 - "CollectionList"
Cohesion: 0.30
Nodes (14): ColChip(), CollectionError(), CollectionList(), CollectionScreen(), day(), deltaColor(), fmtQty(), Head() (+6 more)

### Community 59 - "ReceiptAi"
Cohesion: 0.05
Nodes (26): ReceiptAi, AiException, Fail, BAD_KEY, BAD_RESPONSE, MODEL, NETWORK, OVERLOADED (+18 more)

### Community 60 - "PriceIntel"
Cohesion: 0.17
Nodes (14): PriceIntel, Assortment, Check, Delta, Dir, DOWN, SAME, UP (+6 more)

### Community 61 - "DesignPolishTest (модуль)"
Cohesion: 0.17
Nodes (5): balanceSteps(), BalStep, GroupDigits, OffsetMapping, DesignPolishTest

### Community 64 - "AppIconTest.kt"
Cohesion: 0.09
Nodes (9): SecretStore, State, ENCRYPTED, NONE, PLAIN_FALLBACK, UNREADABLE, AppIcons, Variant (+1 more)

### Community 65 - "CandlesScreen.kt"
Cohesion: 0.07
Nodes (8): SparkMode, Art, ArtIcon(), CustomIcon(), IconFiles, L, path(), WalletRedMint()

### Community 70 - "OperationEntity"
Cohesion: 0.06
Nodes (32): Backup, Content, Budgets, BudgetState, AccountEntity, BudgetEntity, CategoryEntity, MerchantRuleEntity (+24 more)

### Community 72 - "Integrity (модуль)"
Cohesion: 0.16
Nodes (8): Integrity, Issue, Level, ERROR, INFO, OK, WARN, Money

### Community 73 - "AnalyticsScreen"
Cohesion: 0.18
Nodes (9): Analytics, Delta, Merchant, Summary, DateRange, AnalyticsScreen(), Card(), Stat() (+1 more)

### Community 75 - "MerchantTypes"
Cohesion: 0.14
Nodes (15): MerchantTypes, Ctx, CLOTHING, COSMETICS, ELECTRONICS, FOOD_SERVICE, GROCERY, OTHER (+7 more)

### Community 78 - "Setup"
Cohesion: 0.11
Nodes (11): Setup, DayPart, DAY, EVENING, MORNING, NIGHT, Flow, COMPLETED (+3 more)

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

### Community 84 - "evalExpr"
Cohesion: 0.14
Nodes (9): Retention, calc(), evalExpr(), ImportScreen(), InfoCard(), CalcTest, CandlesTest, LogicTest (+1 more)

### Community 85 - "GoogleAuth.kt"
Cohesion: 0.15
Nodes (5): await(), GoogleAuth, GoogleScreen(), Info(), PreviewBlock()

### Community 88 - "release-candidate.yml (модуль)"
Cohesion: 0.13
Nodes (14): concurrency, cancel-in-progress, group, ref, jobs, name, on, workflow_dispatch (+6 more)

### Community 89 - "TripRules"
Cohesion: 0.19
Nodes (7): TripRules, Exclusions, Mode, AUTO, MANUAL, SMART, Suggestion

### Community 91 - "PeriodType"
Cohesion: 0.12
Nodes (17): Candle, Candles, RateBook, PeriodType, DAY, MONTH, PERIOD, WEEK (+9 more)

### Community 92 - "ci.yml (модуль)"
Cohesion: 0.14
Nodes (14): jobs, tests, if, name, run, uses, with, runs-on (+6 more)

### Community 93 - "Group"
Cohesion: 0.25
Nodes (8): Group, AVAILABLE, CRYPTO, DEBT, INVEST, OTHER, SAVINGS, UNKNOWN

### Community 94 - "rollback.yml (модуль)"
Cohesion: 0.15
Nodes (12): concurrency, cancel-in-progress, group, jobs, rollback, name, permissions, contents (+4 more)

### Community 95 - "rollback.yml (модуль)"
Cohesion: 0.15
Nodes (13): GH_TOKEN, TO, steps, env, if, name, run, uses (+5 more)

### Community 97 - "ManualPurchaseScreen"
Cohesion: 0.43
Nodes (7): BackHandlerCompat(), ItemRow(), ManualPurchaseScreen(), num(), Pick, plain(), valid()

### Community 98 - "TxType"
Cohesion: 0.17
Nodes (10): TxKind, CASHBACK, FEE, PLAIN, REFUND, WITHDRAWAL, TxType, EXPENSE (+2 more)

### Community 99 - "BudgetCard"
Cohesion: 0.43
Nodes (5): BudgetBar(), BudgetCard(), budgetColor(), BudgetDialog(), BudgetsScreen()

### Community 100 - "SmartReview.kt"
Cohesion: 0.25
Nodes (13): ZeniSheet(), AnswerRow(), BulkCard(), CheckNewSheet(), ItemDetails(), MathCard(), ProposalCard(), ProposalStyle (+5 more)

### Community 103 - "IconStudio"
Cohesion: 0.31
Nodes (3): StudioPrefs, IconStudio(), isCustom()

### Community 107 - "tripStateColor"
Cohesion: 0.38
Nodes (5): ReceiptTripCard(), TripRow(), TripSheet(), tripStateColor(), tripTitle()

### Community 108 - "release-candidate.yml (модуль)"
Cohesion: 0.20
Nodes (10): GH_TOKEN, rc, environment, runs-on, steps, timeout-minutes, env, name (+2 more)

### Community 109 - "rollback.yml (модуль)"
Cohesion: 0.20
Nodes (10): default, description, type, dry_run, to, on, workflow_dispatch, description (+2 more)

### Community 112 - "KnowledgeBackup"
Cohesion: 0.33
Nodes (5): KnowledgeBackup, Check, Entry, Manifest, Report

### Community 113 - ".load"
Cohesion: 0.13
Nodes (5): HeaderArtCard(), Appearance, HeaderArt, Art, HeaderArtTest

### Community 114 - "release-candidate.yml (модуль)"
Cohesion: 0.22
Nodes (9): with, cache-read-only, distribution, fetch-depth, java-version, name, path, ref (+1 more)

### Community 115 - "Lvl"
Cohesion: 0.40
Nodes (5): Lvl, BAD, INFO, OK, WARN

### Community 119 - "Status"
Cohesion: 0.25
Nodes (8): Status, DOWN, FIRST_IN_STORE, NEW_PRODUCT, NO_PRICE, SAME, UNKNOWN_PRODUCT, UP

### Community 120 - ".apply"
Cohesion: 0.13
Nodes (5): Importer, OldLinks, Special, TagsToSubs, feeCategory()

### Community 122 - "calendar"
Cohesion: 0.05
Nodes (5): RecurringWorker, KeepAliveService, PushListener, ReceiptSweepWorker, MonetaWidget

### Community 127 - "ScanScreen (модуль)"
Cohesion: 0.33
Nodes (6): RFilter, ALL, ARCHIVE, ERR, REVIEW, WORK

### Community 134 - "AppRoot"
Cohesion: 0.18
Nodes (12): InsightsScreen(), Compare(), Field(), kindLabel(), LogRow(), PushLogCardScreen(), PushLogLink(), PushLogScreen() (+4 more)

### Community 139 - "ColorEditor"
Cohesion: 0.23
Nodes (9): Hsl, Hsv, BasicHex(), color(), ColorEditor(), Seg(), SliderRow(), Swatches() (+1 more)

### Community 140 - "money"
Cohesion: 0.13
Nodes (17): clean(), Currency, CustomPeriod, isExpression(), money(), moneyRaw(), Privacy, signedMoney() (+9 more)

### Community 143 - "AppearanceScreen"
Cohesion: 0.40
Nodes (8): AppearanceScreen(), BackdropSection(), Mini(), Preview(), Section(), Segmented(), ThemeCard(), Palette

### Community 144 - "MerchantSelectorTest"
Cohesion: 0.12
Nodes (10): MerchantDirectory, Entry, Source, BANK, HISTORY, KNOWN, MerchantPick, MerchantPicker() (+2 more)

### Community 145 - "IconLibrary"
Cohesion: 0.29
Nodes (3): IconLibrary, Group, Item

### Community 146 - "ReceiptItem"
Cohesion: 0.13
Nodes (14): ReceiptItem, build(), Line, mixedTrips(), Mode, CATEGORIES, ITEMS, ONE (+6 more)

### Community 147 - "SubMode"
Cohesion: 0.25
Nodes (6): SubMode, ASK, MERCHANT, NONE, RULES, TYPE

### Community 148 - "Backdrop"
Cohesion: 0.36
Nodes (3): Backdrop, Cfg, Layout

### Community 149 - ".afterSave"
Cohesion: 0.16
Nodes (4): Learning, Decision, ProductChoice, Report

### Community 151 - "LookIcon"
Cohesion: 0.42
Nodes (8): argb(), autoGlyph(), backdropOf(), effShape(), effStyle(), IconStyleSettings(), LookIcon(), shownGlyph()

### Community 154 - "NewTripDialog"
Cohesion: 0.25
Nodes (6): Country, isoOfFlag(), NewTripDialog(), pickDay(), TripDatesDialog(), zonesOf()

### Community 155 - "ReceiptDup"
Cohesion: 0.31
Nodes (6): ReceiptDup, Level, LIKELY, POSSIBLE, Match, Pair2

### Community 157 - "DeleteAccount.kt"
Cohesion: 0.35
Nodes (6): Choice(), DeleteAccountFlow(), DeletedAccountsDialog(), restoreAccount(), SwipeToConfirm(), Warn()

### Community 159 - "Daily"
Cohesion: 0.12
Nodes (16): Daily, Cell, Day, Line, Mode, ACTIVITY, INCOME, OPS (+8 more)

### Community 166 - "StatusScreen"
Cohesion: 0.13
Nodes (16): healthLines(), ringColor(), ru(), shortName(), StatusCheckRow(), statusSubtitle(), ActionRow(), ago() (+8 more)

## Knowledge Gaps
- **223 isolated node(s):** `OK`, `EMPTY`, `BAD_KEY`, `NO_INTERNET`, `REGION` (+218 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 596 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **56 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `CategoryEntity` connect `OperationEntity` to `База Room и журнал пушей`, `HomeScreen.kt`, `QuickSaveTest`, `Строки таблицы и счета`, `money`, `.process`, `SmartClassifier.kt`, `MerchantSelectorTest`, `.cards`, `Pro-листы таблицы`, `AddScreen`, `assertequals`, `Коллекция товаров`, `Доски (Boards)`, `.handle`, `Daily`, `Приёмка и сохранение чеков`, `FullRestoreTest.kt`, `KnRule`, `TripDetail`, `.toTransfer`, `ContextClassificationTest (модуль)`, `AppDb`, `ManualPurchase`, `ThailandBankTest (модуль)`, `TravelReceiptTest (модуль)`, `SmartClassificationTest.kt`, `BankSafetyTest (модуль)`, `runblocking`, `GameBlockTest`, `AnalyticsScreen`, `Purpose`, `Block5Test`, `TripRules`, `SmartReview.kt`, `DailyTest`, `assertnotnull`, `TravelStage3Test.kt`, `.apply`?**
  _High betweenness centrality (0.090) - this node is a cross-community bridge._
- **Are the 28 inferred relationships involving `OperationEntity` (e.g. with `.apply()` and `.r167_addItem_toBankLinkedReceipt_doesNotIncreaseCharge()`) actually correct?**
  _`OperationEntity` has 28 INFERRED edges - model-reasoned connections that need verification._
- **What connects `OK`, `EMPTY`, `BAD_KEY` to the rest of the system?**
  _223 weakly-connected nodes found - possible missing edges._
- **Should `Backdrop.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.13538461538461538 - nodes in this community are weakly interconnected._
- **Why does `AccountEntity` connect `OperationEntity` to `База Room и журнал пушей`, `AppRoot`, `QuickSaveTest`, `Строки таблицы и счета`, `.process`, `ReceiptItem`, `.cards`, `Pro-листы таблицы`, `AddScreen`, `assertequals`, `NewTripDialog`, `Доски (Boards)`, `.handle`, `DeleteAccount.kt`, `Приёмка и сохранение чеков`, `.classify`, `.toTransfer`, `ContextClassificationTest (модуль)`, `AppDb`, `AccountsScreen`, `ManualPurchase`, `ThailandBankTest (модуль)`, `TravelReceiptTest (модуль)`, `SmartClassificationTest.kt`, `AccountMatch (модуль)`, `DesignPolishTest (модуль)`, `BankSafetyTest (модуль)`, `runblocking`, `GameBlockTest`, `.rate`, `Block5Test`, `TripRules`, `TravelStage3Test.kt`, `PriceDiscountTest`, `.apply`?**
  _High betweenness centrality (0.069) - this node is a cross-community bridge._
- **Are the 31 inferred relationships involving `CategoryEntity` (e.g. with `.run()` and `pull()`) actually correct?**
  _`CategoryEntity` has 31 INFERRED edges - model-reasoned connections that need verification._
- **Should `.onCreate` be split into smaller, more focused modules?**
  _Cohesion score 0.0766488413547237 - nodes in this community are weakly interconnected._