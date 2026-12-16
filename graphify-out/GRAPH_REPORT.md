# Graph Report - notiflog  (2026-12-16)

## Corpus Check
- 191 files · ~255,824 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 31 file(s) not represented in the graph (top: .xml 22, (none) 2, .properties 2)

## Summary
- 3543 nodes · 11202 edges · 163 communities (98 shown, 65 thin omitted)
- Extraction: 94% EXTRACTED · 6% INFERRED · 0% AMBIGUOUS · INFERRED: 700 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `57e53f2d`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- SheetFormat
- startOfDay
- Backdrop.kt
- База Room и журнал пушей
- AddScreen.kt
- ReceiptStuckTest.kt
- Daily
- Import.kt
- QuickSaveTest
- Строки таблицы и счета
- Хранилище знаний
- DesignSystem.kt
- .process
- SaveFeedback.kt
- TripEntity
- SmartClassifier.kt
- GoogleSync.kt
- .cards
- .norm
- Pro-листы таблицы
- AddScreen
- KnowledgeTest
- asserttrue
- Коллекция товаров
- KnMerchant
- Доски (Boards)
- .handle
- SmartClassification171Test
- ReceiptQueue
- Формат Pro-листов
- Приёмка и сохранение чеков
- SyncWorker
- BackupSafety
- HomeScreen.kt
- applicationprovider
- KnRule
- Репозиторий знаний
- CustomIcons.kt
- .classify
- TripEntity
- OperationEntity
- ContextClassificationTest (модуль)
- StatusScreen (модуль)
- CategoryEntity
- .add
- .afterSave
- .of
- CatIcon
- BackdropTest
- ManualPurchaseScreen
- ThailandBankTest (модуль)
- Boards (модуль)
- SavedReceipt
- TravelReceiptTest (модуль)
- SmartClassificationTest (модуль)
- ReceiptMath
- AccountMatch (модуль)
- CollectionScreenTest (модуль)
- ReceiptAi
- PriceIntel
- DesignPolishTest (модуль)
- BankSafetyTest (модуль)
- AccountsV9Test.kt
- AppIcons
- ZCard
- RestoreIssues
- ThemesTest.kt
- ProgressWrappedTest
- FullRestoreTest.kt
- LogicTest.kt
- BudgetEntity
- Integrity (модуль)
- Logic.kt
- ReceiptQueue.kt
- MerchantTypes
- SavedReceipt
- RecognitionLog
- .resolve
- AppIcons.kt
- ci.yml (модуль)
- release.yml (модуль)
- release.yml (модуль)
- Progress (модуль)
- money
- GoogleAuth.kt
- Block5Test
- Theme (модуль)
- release-candidate.yml (модуль)
- TripRules
- SyncStatusTest
- PeriodType
- ci.yml (модуль)
- KeepAliveService.kt
- rollback.yml (модуль)
- rollback.yml (модуль)
- ScanScreen.kt
- TxType
- ReceiptItem
- MerchantPicker
- assertnull
- assertnull
- Purpose
- ReceiptDupScreen
- .itemsToJson
- PushLogCardScreen
- release-candidate.yml (модуль)
- rollback.yml (модуль)
- CollectionList
- TravelStage3Test.kt
- KnowledgeBackup
- .load
- release-candidate.yml (модуль)
- ReceiptDup
- PriceDiscountTest
- Test
- Analysis (модуль)
- Status
- .restore
- Recurring
- MonetaWidget.kt
- .start
- assertequals
- BankFxTest
- ZeniActivity.kt
- ScanScreen (модуль)
- ReceiptDateTest.kt
- ManualPurchaseTest.kt
- SheetFormat.kt
- Outcome
- PurposeDailyTest.kt
- IconStudio.kt
- IconLook
- backdrop_slices.py
- AppRoot
- AppearanceScreen
- .resolve
- .find
- SubMode
- Result
- ImportTest
- .add
- Basis
- Export
- .kn
- XlsxReader
- Backdrop
- TableVaultTest
- Status
- Fail
- .k
- groupVote
- NetworkCallback
- Callback

## God Nodes (most connected - your core abstractions)
1. `MonetaDao` - 174 edges
2. `OperationEntity` - 133 edges
3. `CategoryEntity` - 125 edges
4. `AccountEntity` - 107 edges
5. `ReceiptEntity` - 89 edges
6. `ReceiptItem` - 76 edges
7. `money()` - 74 edges
8. `AppDb` - 55 edges
9. `ReceiptAi` - 53 edges
10. `MonetaApp` - 52 edges

## Surprising Connections (you probably didn't know these)
- `AddScreen()` --calls--> `isExpression()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/AddScreen.kt → moneta/src/main/java/com/kurmashev/moneta/data/Logic.kt
- `CatIcon()` --calls--> `isCustomIcon()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/HomeScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/CustomIcons.kt
- `CollectionScreen()` --calls--> `ManualPurchaseScreen()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/CollectionScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/ManualPurchaseScreen.kt
- `AppRoot()` --calls--> `CollectionScreen()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/ZeniActivity.kt → moneta/src/main/java/com/kurmashev/moneta/ui/CollectionScreen.kt
- `CollectionError()` --calls--> `ZCard()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/CollectionScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/ZeniScreens.kt

## Import Cycles
- None detected.

## Communities (163 total, 65 thin omitted)

### Community 0 - "SheetFormat"
Cohesion: 0.22
Nodes (4): sheet(), SheetFormat, Pal, SheetDef

### Community 1 - "startOfDay"
Cohesion: 0.13
Nodes (14): BudgetState, range(), startOfDay(), ZeniInsights, Insight, Kind, AVG_PURCHASE, BUDGET (+6 more)

### Community 2 - "Backdrop.kt"
Cohesion: 0.13
Nodes (8): backdrop(), BackdropAnchor, backdropList(), backdropRoot(), rememberBackdropAnchor(), rememberSegs(), rootPage(), Segs

### Community 4 - "База Room и журнал пушей"
Cohesion: 0.05
Nodes (5): MonetaDao, CatUsage, PushLinkEntity, PushLogEntity, TransferRouteEntity

### Community 7 - "Daily"
Cohesion: 0.12
Nodes (16): Daily, Cell, Day, Line, Mode, ACTIVITY, INCOME, OPS (+8 more)

### Community 8 - "Import.kt"
Cohesion: 0.23
Nodes (5): ImpOp, ImportParser, ImportResult, ImpTransfer, ParsedImport

### Community 9 - "QuickSaveTest"
Cohesion: 0.24
Nodes (3): QuickInput, Template, QuickSaveTest

### Community 10 - "Строки таблицы и счета"
Cohesion: 0.08
Nodes (9): baseAmount(), pull(), push(), SheetRows, CatStats, TripSheet, TripTables, tripDays() (+1 more)

### Community 11 - "Хранилище знаний"
Cohesion: 0.08
Nodes (3): KnMerchantAlias, KnJson, KnowledgeDao

### Community 12 - "DesignSystem.kt"
Cohesion: 0.10
Nodes (28): clean(), fabVisible(), pressable(), Z, ZC, ZeniAmount(), ZeniButton(), ZeniCard() (+20 more)

### Community 13 - ".process"
Cohesion: 0.09
Nodes (6): Special, Parsed, Reparsed, Trace, feeCategory(), PushTest

### Community 14 - "SaveFeedback.kt"
Cohesion: 0.11
Nodes (7): SaveSummary, Lines, SaveBanner(), SaveFeedback, Event, SaveSound, SummaryRow()

### Community 15 - "TripEntity"
Cohesion: 0.16
Nodes (7): TripStats, Summary, TripStatus, State, ACTIVE, FINISHED, PLANNED

### Community 16 - "SmartClassifier.kt"
Cohesion: 0.24
Nodes (16): classify(), compatible(), contextCategory(), d(), Hint, hintFor(), hints(), MerchantHint (+8 more)

### Community 17 - "GoogleSync.kt"
Cohesion: 0.15
Nodes (14): create(), email(), ensureLayout(), ensureSpreadsheet(), info(), read(), Result, run() (+6 more)

### Community 18 - ".cards"
Cohesion: 0.11
Nodes (13): Wrapped, Card, Span, ALL, DAY, MONTH, QUARTER, WEEK (+5 more)

### Community 19 - ".norm"
Cohesion: 0.14
Nodes (6): KnStatus, KnText, Measures, ProductSplit, Result, ProductSplitTest

### Community 20 - "Pro-листы таблицы"
Cohesion: 0.11
Nodes (11): Pro, Calc, Group, AVAILABLE, CRYPTO, DEBT, INVEST, OTHER (+3 more)

### Community 21 - "AddScreen"
Cohesion: 0.13
Nodes (20): fullName(), orderByUsage(), AddScreen(), BasicField(), CalculatorDialog(), CategoryPicker(), DateChip(), HeadTab() (+12 more)

### Community 22 - "KnowledgeTest"
Cohesion: 0.11
Nodes (3): KnowledgeTest, Callback, Callback

### Community 24 - "Коллекция товаров"
Cohesion: 0.13
Nodes (13): ReceiptEntity, ReceiptStatus, KnProduct, ZeniCollection, Price, ProductCard, ProductRow, Stats (+5 more)

### Community 25 - "KnMerchant"
Cohesion: 0.24
Nodes (8): KnLog, KnMerchant, MerchantMatcher, Match, Ambiguous, Known, New, Query

### Community 26 - "Доски (Boards)"
Cohesion: 0.18
Nodes (3): Board, Boards, Input

### Community 27 - ".handle"
Cohesion: 0.06
Nodes (9): ControlTotals, MigrationGuard, Gen, Report, rateText(), feeKey(), BankTransferTest, PushJournalTest (+1 more)

### Community 32 - "SyncWorker"
Cohesion: 0.11
Nodes (4): SyncWorker, Observer, Prefs, hasPushAccess()

### Community 33 - "BackupSafety"
Cohesion: 0.15
Nodes (6): BackupSafety, Counts, Head, Preview, Slot, BackupSafetyTest

### Community 34 - "HomeScreen.kt"
Cohesion: 0.08
Nodes (29): moneyShort(), CatCell(), CategoryScreen(), SortToggle(), agoShort(), BarHint, CategoryRow(), CatIcon() (+21 more)

### Community 36 - "KnRule"
Cohesion: 0.15
Nodes (13): KnTaxon, KnIntegrity, Counts, Issue, Level, ERROR, OK, WARN (+5 more)

### Community 38 - "CustomIcons.kt"
Cohesion: 0.07
Nodes (10): SparkMode, Cell(), Art, ArtIcon(), CustomIcon(), IconFiles, isCustomIcon(), L (+2 more)

### Community 40 - "TripEntity"
Cohesion: 0.09
Nodes (28): Country, rootMap(), BudgetBar(), BudgetCard(), budgetColor(), BudgetDialog(), BudgetsScreen(), ReceiptTripCard() (+20 more)

### Community 41 - "OperationEntity"
Cohesion: 0.19
Nodes (5): OperationEntity, OpConvert, Preview, ReceiptMerchantChange, OpConvertTest

### Community 43 - "StatusScreen (модуль)"
Cohesion: 0.14
Nodes (13): ago(), Group(), KnowledgeBlock(), Line(), Lvl, BAD, OK, WARN (+5 more)

### Community 44 - "CategoryEntity"
Cohesion: 0.09
Nodes (23): AppDb, Backup, Content, AccountEntity, CategoryEntity, MerchantRuleEntity, OpType, PushItemEntity (+15 more)

### Community 45 - ".add"
Cohesion: 0.15
Nodes (5): ReceiptImage, Added, Duplicate, Ok, Similar

### Community 46 - ".afterSave"
Cohesion: 0.14
Nodes (12): KnRule, RuleScope, Learning, Decision, ProductChoice, Report, RuleEngine, Decision (+4 more)

### Community 47 - ".of"
Cohesion: 0.35
Nodes (4): DeletePreview, Effect, Info, DeleteConfirmTest

### Community 48 - "CatIcon"
Cohesion: 0.12
Nodes (18): AccountKind, Choice(), DeleteAccountFlow(), DeletedAccountsDialog(), restoreAccount(), SwipeToConfirm(), Warn(), AccountDialog() (+10 more)

### Community 50 - "ManualPurchaseScreen"
Cohesion: 0.16
Nodes (15): newId(), ManualPurchase, Line, Match, Plan, Result, Error, Saved (+7 more)

### Community 52 - "Boards (модуль)"
Cohesion: 0.09
Nodes (21): Area, ChartSpec, NumFmt, St, BOLD, CARD, CARD_LABEL, CARD_SUB (+13 more)

### Community 53 - "SavedReceipt"
Cohesion: 0.27
Nodes (5): ReceiptSaver, AddPlan, DeletePlan, RemovePlan, SavedReceipt()

### Community 56 - "ReceiptMath"
Cohesion: 0.14
Nodes (8): Currency, ReceiptMath, Check, Option, Status, AMBIGUOUS, MISMATCH, OK

### Community 57 - "AccountMatch (модуль)"
Cohesion: 0.16
Nodes (8): AccountMatch, Hit, PushRouting, Decision, Op, Review, Transfer, AuditTest

### Community 59 - "ReceiptAi"
Cohesion: 0.18
Nodes (6): ReceiptAi, AiException, Result, Stats, Tree, ReceiptData

### Community 60 - "PriceIntel"
Cohesion: 0.17
Nodes (14): PriceIntel, Assortment, Check, Delta, Dir, DOWN, SAME, UP (+6 more)

### Community 61 - "DesignPolishTest (модуль)"
Cohesion: 0.17
Nodes (5): balanceSteps(), BalStep, GroupDigits, OffsetMapping, DesignPolishTest

### Community 64 - "AppIcons"
Cohesion: 0.09
Nodes (9): SecretStore, State, ENCRYPTED, NONE, PLAIN_FALLBACK, UNREADABLE, AppIcons, Variant (+1 more)

### Community 65 - "ZCard"
Cohesion: 0.17
Nodes (18): Progress, AchievementCard(), achievementIcon(), CalChip(), cellBg(), dayWord(), FinCalendarScreen(), GameSettingsCard() (+10 more)

### Community 66 - "RestoreIssues"
Cohesion: 0.29
Nodes (3): RestoreIssues, Issue, Period

### Community 67 - "ThemesTest.kt"
Cohesion: 0.18
Nodes (3): Appearance, themeIdOf(), ThemesTest

### Community 70 - "LogicTest.kt"
Cohesion: 0.14
Nodes (11): Retention, calc(), evalExpr(), ImportScreen(), InfoCard(), BudgetTest, CalcTest, CandlesTest (+3 more)

### Community 71 - "BudgetEntity"
Cohesion: 0.13
Nodes (7): BaseCurrency, Budgets, RateBook, BudgetEntity, RateEntity, budgetMonths(), Rates

### Community 72 - "Integrity (модуль)"
Cohesion: 0.17
Nodes (8): Integrity, Issue, Level, ERROR, INFO, OK, WARN, Money

### Community 73 - "Logic.kt"
Cohesion: 0.18
Nodes (9): Analytics, Delta, Merchant, Summary, DateRange, AnalyticsScreen(), Card(), Stat() (+1 more)

### Community 75 - "MerchantTypes"
Cohesion: 0.17
Nodes (13): MerchantTypes, Ctx, CLOTHING, COSMETICS, ELECTRONICS, FOOD_SERVICE, GROCERY, OTHER (+5 more)

### Community 76 - "SavedReceipt"
Cohesion: 0.27
Nodes (9): Counter(), KeyDialog(), KeySetup(), Photo(), progressLine(), ReceiptRow(), ReceiptScreen(), receiptStatusText() (+1 more)

### Community 78 - ".resolve"
Cohesion: 0.19
Nodes (6): MerchantIdentity, Candidate, Resolution, MerchantName, ReceiptMerchant, RememberSpellingCard()

### Community 79 - "AppIcons.kt"
Cohesion: 0.15
Nodes (9): AppIconImage(), IconCard(), IconPreview(), PreviewMode, HOME, LIST, LOCK, SPLASH (+1 more)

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

### Community 84 - "money"
Cohesion: 0.10
Nodes (26): Currency, CustomPeriod, dayTitle(), isExpression(), money(), moneyRaw(), Privacy, signedMoney() (+18 more)

### Community 88 - "release-candidate.yml (модуль)"
Cohesion: 0.13
Nodes (14): concurrency, cancel-in-progress, group, ref, jobs, name, on, workflow_dispatch (+6 more)

### Community 89 - "TripRules"
Cohesion: 0.16
Nodes (7): TripRules, Exclusions, Mode, AUTO, MANUAL, SMART, Suggestion

### Community 91 - "PeriodType"
Cohesion: 0.15
Nodes (15): Candle, Candles, PeriodType, DAY, MONTH, PERIOD, WEEK, YEAR (+7 more)

### Community 92 - "ci.yml (модуль)"
Cohesion: 0.14
Nodes (14): jobs, tests, if, name, run, uses, with, runs-on (+6 more)

### Community 94 - "rollback.yml (модуль)"
Cohesion: 0.15
Nodes (12): concurrency, cancel-in-progress, group, jobs, rollback, name, permissions, contents (+4 more)

### Community 95 - "rollback.yml (модуль)"
Cohesion: 0.15
Nodes (13): GH_TOKEN, TO, steps, env, if, name, run, uses (+5 more)

### Community 97 - "ScanScreen.kt"
Cohesion: 0.15
Nodes (5): GoogleScreen(), Info(), PreviewBlock(), chooseMath(), rekey()

### Community 98 - "TxType"
Cohesion: 0.17
Nodes (10): TxKind, CASHBACK, FEE, PLAIN, REFUND, WITHDRAWAL, TxType, EXPENSE (+2 more)

### Community 99 - "ReceiptItem"
Cohesion: 0.14
Nodes (14): ReceiptItem, build(), Line, mixedTrips(), Mode, CATEGORIES, ITEMS, ONE (+6 more)

### Community 100 - "MerchantPicker"
Cohesion: 0.26
Nodes (9): MerchantDirectory, Entry, Source, BANK, HISTORY, KNOWN, MerchantPick, MerchantPicker() (+1 more)

### Community 107 - "PushLogCardScreen"
Cohesion: 0.21
Nodes (11): PushStatus, Compare(), Field(), kindLabel(), LogRow(), PushLogCardScreen(), PushLogLink(), PushLogScreen() (+3 more)

### Community 108 - "release-candidate.yml (модуль)"
Cohesion: 0.20
Nodes (10): GH_TOKEN, rc, environment, runs-on, steps, timeout-minutes, env, name (+2 more)

### Community 109 - "rollback.yml (модуль)"
Cohesion: 0.20
Nodes (10): default, description, type, dry_run, to, on, workflow_dispatch, description (+2 more)

### Community 110 - "CollectionList"
Cohesion: 0.30
Nodes (14): ColChip(), CollectionError(), CollectionList(), CollectionScreen(), day(), deltaColor(), fmtQty(), Head() (+6 more)

### Community 112 - "KnowledgeBackup"
Cohesion: 0.33
Nodes (5): KnowledgeBackup, Check, Entry, Manifest, Report

### Community 113 - ".load"
Cohesion: 0.14
Nodes (4): HeaderArtCard(), HeaderArt, Art, HeaderArtTest

### Community 114 - "release-candidate.yml (модуль)"
Cohesion: 0.22
Nodes (9): with, cache-read-only, distribution, fetch-depth, java-version, name, path, ref (+1 more)

### Community 115 - "ReceiptDup"
Cohesion: 0.31
Nodes (6): ReceiptDup, Level, LIKELY, POSSIBLE, Match, Pair2

### Community 119 - "Status"
Cohesion: 0.25
Nodes (8): Status, DOWN, FIRST_IN_STORE, NEW_PRODUCT, NO_PRICE, SAME, UNKNOWN_PRODUCT, UP

### Community 120 - ".restore"
Cohesion: 0.10
Nodes (3): Importer, OldLinks, TagsToSubs

### Community 121 - "Recurring"
Cohesion: 0.33
Nodes (5): Recurring, Suggestion, DueRecurringBanner(), RecurringDialog(), RecurringScreen()

### Community 125 - "BankFxTest"
Cohesion: 0.17
Nodes (3): Fx, Info, BankFxTest

### Community 126 - "ZeniActivity.kt"
Cohesion: 0.07
Nodes (9): Seed, MonetaTheme(), isTab(), LockScreen(), OnboardingScreen(), SplashOverlay(), Tab, ZeniActivity (+1 more)

### Community 127 - "ScanScreen (модуль)"
Cohesion: 0.33
Nodes (6): RFilter, ALL, ARCHIVE, ERR, REVIEW, WORK

### Community 134 - "Outcome"
Cohesion: 0.50
Nodes (4): Outcome, AlreadySaved, Error, Saved

### Community 140 - "IconLook"
Cohesion: 0.06
Nodes (26): Contrast, Hsl, Hsv, IconLook, IconLibrary, Group, Item, StudioPrefs (+18 more)

### Community 142 - "AppRoot"
Cohesion: 0.26
Nodes (7): AppIconScreen(), Haptic, Motion, ZeniSegmented(), checkUpdate(), AppRoot(), ZeniBottomBar()

### Community 143 - "AppearanceScreen"
Cohesion: 0.40
Nodes (8): AppearanceScreen(), BackdropSection(), Mini(), Preview(), Section(), Segmented(), ThemeCard(), Palette

### Community 146 - ".find"
Cohesion: 0.33
Nodes (6): ProductMatcher, Match, Ambiguous, Known, New, Query

### Community 147 - "SubMode"
Cohesion: 0.20
Nodes (8): SubMode, ASK, MERCHANT, NONE, RULES, TYPE, SubSuggestion, subSuggestion()

### Community 148 - "Result"
Cohesion: 0.18
Nodes (11): CategoryStatus, CONFIRM, KNOWN, PROPOSED, ProductStatus, AMBIGUOUS, KNOWN, NEW (+3 more)

### Community 151 - "Basis"
Cohesion: 0.20
Nodes (10): Basis, GEMINI, GROUP, HISTORY, MANUAL, MERCHANT, NONE, RULE (+2 more)

### Community 155 - "Backdrop"
Cohesion: 0.36
Nodes (3): Backdrop, Cfg, Layout

### Community 157 - "Status"
Cohesion: 0.25
Nodes (8): Status, AMBIGUOUS, CONFIRM, DAMAGED, KNOWN, MISSING, RECOGNIZED, UNREADABLE

### Community 158 - "Fail"
Cohesion: 0.29
Nodes (7): Fail, BAD_KEY, BAD_RESPONSE, MODEL, NETWORK, OVERLOADED, QUOTA

### Community 160 - "groupVote"
Cohesion: 0.60
Nodes (5): GroupVote, groupVote(), Agree, Conflict, None

## Knowledge Gaps
- **162 isolated node(s):** `Auto`, `Picked`, `AlreadySaved`, `Error`, `None` (+157 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 522 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **65 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `AccountEntity` connect `CategoryEntity` to `ManualPurchaseTest.kt`, `База Room и журнал пушей`, `Строки таблицы и счета`, `.process`, `Pro-листы таблицы`, `Доски (Boards)`, `.handle`, `SmartClassification171Test`, `Приёмка и сохранение чеков`, `TripEntity`, `OperationEntity`, `ContextClassificationTest (модуль)`, `.of`, `CatIcon`, `ManualPurchaseScreen`, `ThailandBankTest (модуль)`, `TravelReceiptTest (модуль)`, `SmartClassificationTest (модуль)`, `AccountMatch (модуль)`, `DesignPolishTest (модуль)`, `BankSafetyTest (модуль)`, `ProgressWrappedTest`, `FullRestoreTest.kt`, `LogicTest.kt`, `BudgetEntity`, `Integrity (модуль)`, `money`, `Block5Test`, `TripRules`, `ReceiptItem`, `.itemsToJson`, `PushLogCardScreen`, `TravelStage3Test.kt`, `PriceDiscountTest`, `.restore`, `BankFxTest`?**
  _High betweenness centrality (0.094) - this node is a cross-community bridge._
- **Are the 28 inferred relationships involving `OperationEntity` (e.g. with `.apply()` and `.r167_addItem_toBankLinkedReceipt_doesNotIncreaseCharge()`) actually correct?**
  _`OperationEntity` has 28 INFERRED edges - model-reasoned connections that need verification._
- **What connects `Auto`, `Picked`, `AlreadySaved` to the rest of the system?**
  _162 weakly-connected nodes found - possible missing edges._
- **Should `startOfDay` be split into smaller, more focused modules?**
  _Cohesion score 0.1341991341991342 - nodes in this community are weakly interconnected._
- **Why does `CategoryEntity` connect `CategoryEntity` to `startOfDay`, `ManualPurchaseTest.kt`, `База Room и журнал пушей`, `Daily`, `PurposeDailyTest.kt`, `Строки таблицы и счета`, `QuickSaveTest`, `DesignSystem.kt`, `.process`, `SmartClassifier.kt`, `.resolve`, `.cards`, `SubMode`, `Result`, `AddScreen`, `Pro-листы таблицы`, `asserttrue`, `Коллекция товаров`, `.kn`, `Доски (Boards)`, `.handle`, `SmartClassification171Test`, `Приёмка и сохранение чеков`, `groupVote`, `HomeScreen.kt`, `applicationprovider`, `KnRule`, `TripEntity`, `OperationEntity`, `ContextClassificationTest (модуль)`, `.of`, `ThailandBankTest (модуль)`, `TravelReceiptTest (модуль)`, `SmartClassificationTest (модуль)`, `BankSafetyTest (модуль)`, `ProgressWrappedTest`, `FullRestoreTest.kt`, `BudgetEntity`, `Integrity (модуль)`, `Logic.kt`, `money`, `Block5Test`, `TripRules`, `assertnull`, `Purpose`, `.itemsToJson`, `TravelStage3Test.kt`, `.restore`?**
  _High betweenness centrality (0.086) - this node is a cross-community bridge._
- **Are the 31 inferred relationships involving `CategoryEntity` (e.g. with `.run()` and `pull()`) actually correct?**
  _`CategoryEntity` has 31 INFERRED edges - model-reasoned connections that need verification._
- **Should `Backdrop.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.1339031339031339 - nodes in this community are weakly interconnected._