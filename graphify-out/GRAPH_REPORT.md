# Graph Report - notiflog  (2026-12-16)

## Corpus Check
- 187 files · ~253,667 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 31 file(s) not represented in the graph (top: .xml 22, (none) 2, .properties 2)

## Summary
- 3499 nodes · 11056 edges · 165 communities (103 shown, 62 thin omitted)
- Extraction: 94% EXTRACTED · 6% INFERRED · 0% AMBIGUOUS · INFERRED: 697 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `e0114bf3`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- SheetFormat
- startOfDay
- Backdrop.kt
- .afterOpen
- База Room и журнал пушей
- AddScreen.kt
- ReceiptStuckTest.kt
- Daily
- Import.kt
- QuickSaveTest
- Строки таблицы и счета
- Хранилище знаний
- DesignSystem.kt
- Обработка пушей
- AccountsV9Test.kt
- TripEntity
- SmartClassifier.kt
- .apply
- ProgressWrappedTest
- applicationprovider
- Pro-листы таблицы
- AddScreen
- KnowledgeTest
- asserttrue
- Коллекция товаров
- Сопоставление текста
- Доски (Boards)
- .handle
- SmartClassification171Test
- ReceiptQueue
- Формат Pro-листов
- Приёмка и сохранение чеков
- LookIcon
- BackupSafety
- HomeScreen.kt
- AppIconTest.kt
- KnRule
- Репозиторий знаний
- MerchantSelectorTest
- .classify
- .parse
- OpConvert (модуль)
- ContextClassificationTest (модуль)
- StatusScreen (модуль)
- .restore
- .add
- Logic.kt
- OperationEntity
- CatIcon
- IconStudio
- ManualPurchase (модуль)
- ThailandBankTest (модуль)
- Boards (модуль)
- TripDetail
- TravelReceiptTest (модуль)
- SmartClassificationTest (модуль)
- KnTaxon
- AccountMatch (модуль)
- CollectionScreenTest (модуль)
- ReceiptAi
- PriceIntel
- DesignPolishTest (модуль)
- BankSafetyTest (модуль)
- SmartReview.kt
- MerchantPicker
- CollectionList
- RestoreIssues
- ThemesTest.kt
- assertfalse
- GameBlockTest
- LogicTest.kt
- Rates (модуль)
- Integrity (модуль)
- .deltas
- ReceiptQueue.kt
- MerchantTypes
- ReceiptSaver (модуль)
- AppDb
- GoogleSync.kt
- AppIcons.kt
- ci.yml (модуль)
- release.yml (модуль)
- release.yml (модуль)
- Progress (модуль)
- Purpose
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
- MonetaApp
- TxType
- ReceiptPlan.kt
- PushLogScreen (модуль)
- assertnull
- KnowledgeBackup (модуль)
- PushListener.kt
- ReceiptDupScreen
- .itemsToJson
- money
- release-candidate.yml (модуль)
- rollback.yml (модуль)
- CandlesScreen.kt
- TravelStage3Test.kt
- IconLook
- .load
- release-candidate.yml (модуль)
- ImportTest
- PriceDiscountTest
- FinCalendarScreen
- Analysis (модуль)
- ReceiptMath
- XlsxReader
- Recurring
- MonetaWidget.kt
- Group
- assertequals
- BankFxTest
- ZeniActivity.kt
- ScanScreen (модуль)
- ReceiptDateTest.kt
- ColorEditor
- .cards
- Basis
- IconStudio.kt
- RecognitionLog
- IconStudioTest
- State
- TableVaultTest
- AppearanceScreen
- KnMerchant
- PurposeDailyTest.kt
- SubMode
- Export
- PushTest.kt
- ManualPurchaseScreen
- GoogleApiException
- Fail
- OffsetMapping
- BudgetState
- DeleteAccountFlow
- AnalyticsScreen
- BudgetCard
- groupVote
- CategoryStatus
- ProductStatus
- NetworkCallback

## God Nodes (most connected - your core abstractions)
1. `MonetaDao` - 174 edges
2. `OperationEntity` - 133 edges
3. `CategoryEntity` - 125 edges
4. `AccountEntity` - 107 edges
5. `ReceiptEntity` - 87 edges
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
- `CollectionList()` --calls--> `rememberBackdropAnchor()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/CollectionScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/Backdrop.kt
- `HomeScreen()` --calls--> `rememberBackdropAnchor()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/HomeScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/Backdrop.kt
- `ScanScreen()` --calls--> `rememberBackdropAnchor()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/ScanScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/Backdrop.kt

## Import Cycles
- None detected.

## Communities (165 total, 62 thin omitted)

### Community 0 - "SheetFormat"
Cohesion: 0.19
Nodes (4): SheetFormat, Pal, SheetDef, SheetInfo

### Community 1 - "startOfDay"
Cohesion: 0.18
Nodes (11): startOfDay(), ZeniInsights, Insight, Kind, AVG_PURCHASE, BUDGET, CATEGORY_CHANGE, CATEGORY_SHARE (+3 more)

### Community 2 - "Backdrop.kt"
Cohesion: 0.07
Nodes (13): Backdrop, backdrop(), Bg, Cfg, Layout, BackdropAnchor, backdropList(), backdropRoot() (+5 more)

### Community 3 - ".afterOpen"
Cohesion: 0.17
Nodes (4): ControlTotals, MigrationGuard, Gen, Report

### Community 4 - "База Room и журнал пушей"
Cohesion: 0.05
Nodes (3): MonetaDao, CatUsage, PushLogEntity

### Community 5 - "AddScreen.kt"
Cohesion: 0.14
Nodes (3): MerchantField(), chooseMath(), rekey()

### Community 7 - "Daily"
Cohesion: 0.14
Nodes (17): Daily, Cell, Day, Line, Mode, ACTIVITY, INCOME, OPS (+9 more)

### Community 8 - "Import.kt"
Cohesion: 0.22
Nodes (5): ImpOp, ImportParser, ImportResult, ImpTransfer, ParsedImport

### Community 9 - "QuickSaveTest"
Cohesion: 0.24
Nodes (3): QuickInput, Template, QuickSaveTest

### Community 10 - "Строки таблицы и счета"
Cohesion: 0.10
Nodes (8): baseAmount(), pull(), push(), SheetRows, CatStats, TripSheet, TripTables, GoogleTest

### Community 11 - "Хранилище знаний"
Cohesion: 0.08
Nodes (3): KnProductAlias, KnJson, KnowledgeDao

### Community 12 - "DesignSystem.kt"
Cohesion: 0.12
Nodes (20): AppIconScreen(), fabVisible(), Haptic, Motion, pressable(), Z, ZC, ZeniAmount() (+12 more)

### Community 13 - "Обработка пушей"
Cohesion: 0.11
Nodes (10): PushItemEntity, Parsed, PushProcessor, Reparsed, Trace, TripChoice, Auto, Picked (+2 more)

### Community 15 - "TripEntity"
Cohesion: 0.16
Nodes (8): TripStats, Summary, TripStatus, State, ACTIVE, FINISHED, PLANNED, tripDays()

### Community 16 - "SmartClassifier.kt"
Cohesion: 0.19
Nodes (21): classify(), compatible(), contextCategory(), d(), Hint, hintFor(), hints(), MerchantHint (+13 more)

### Community 17 - ".apply"
Cohesion: 0.19
Nodes (3): Special, TagsToSubs, feeCategory()

### Community 20 - "Pro-листы таблицы"
Cohesion: 0.12
Nodes (4): Boards, Pro, Calc, ProSheetsTest

### Community 21 - "AddScreen"
Cohesion: 0.12
Nodes (22): fullName(), orderByUsage(), AddScreen(), BasicField(), CalculatorDialog(), CatCell(), CategoryPicker(), DateChip() (+14 more)

### Community 22 - "KnowledgeTest"
Cohesion: 0.10
Nodes (3): KnowledgeTest, Callback, Callback

### Community 24 - "Коллекция товаров"
Cohesion: 0.14
Nodes (13): ReceiptEntity, ReceiptStatus, KnProduct, ZeniCollection, Price, ProductCard, ProductRow, Stats (+5 more)

### Community 25 - "Сопоставление текста"
Cohesion: 0.09
Nodes (18): KnText, Measures, Learning, Decision, ProductChoice, Report, MerchantMatcher, Match (+10 more)

### Community 26 - "Доски (Boards)"
Cohesion: 0.18
Nodes (3): Board, Input, ChartSpec

### Community 28 - "SmartClassification171Test"
Cohesion: 0.25
Nodes (3): Doc, ItemMoney, SmartClassification171Test

### Community 29 - "ReceiptQueue"
Cohesion: 0.18
Nodes (3): ReceiptQueue, Progress, ReceiptWorker

### Community 31 - "Приёмка и сохранение чеков"
Cohesion: 0.14
Nodes (6): Outcome, AlreadySaved, Error, Saved, AcceptanceTest, Callback

### Community 32 - "LookIcon"
Cohesion: 0.24
Nodes (9): Contrast, argb(), autoGlyph(), backdropOf(), effShape(), effStyle(), LookIcon(), readableColor() (+1 more)

### Community 33 - "BackupSafety"
Cohesion: 0.15
Nodes (5): BackupSafety, Counts, Head, Slot, BackupSafetyTest

### Community 34 - "HomeScreen.kt"
Cohesion: 0.09
Nodes (27): moneyShort(), CategoryScreen(), SortToggle(), agoShort(), BarHint, CategoryRow(), CatIcon(), CatSlice (+19 more)

### Community 35 - "AppIconTest.kt"
Cohesion: 0.09
Nodes (9): SecretStore, State, ENCRYPTED, NONE, PLAIN_FALLBACK, UNREADABLE, AppIcons, Variant (+1 more)

### Community 36 - "KnRule"
Cohesion: 0.14
Nodes (18): KnLog, KnMerchantAlias, KnRule, KnStatus, RuleScope, KnIntegrity, Counts, Issue (+10 more)

### Community 39 - ".classify"
Cohesion: 0.14
Nodes (3): Classifier, ClassifierTest, KindsTest

### Community 41 - "OpConvert (модуль)"
Cohesion: 0.12
Nodes (5): OpConvert, Preview, PushLinkEntity, TransferRouteEntity, OpConvertTest

### Community 43 - "StatusScreen (модуль)"
Cohesion: 0.14
Nodes (13): ago(), Group(), KnowledgeBlock(), Line(), Lvl, BAD, OK, WARN (+5 more)

### Community 44 - ".restore"
Cohesion: 0.13
Nodes (4): Importer, OldLinks, RuleIssues, Issue

### Community 45 - ".add"
Cohesion: 0.14
Nodes (5): ReceiptImage, Added, Duplicate, Ok, Similar

### Community 46 - "Logic.kt"
Cohesion: 0.15
Nodes (12): clean(), Currency, CustomPeriod, isExpression(), moneyRaw(), Privacy, signedMoney(), symbol() (+4 more)

### Community 47 - "OperationEntity"
Cohesion: 0.08
Nodes (25): AppDb, Backup, Content, Budgets, BudgetState, RateBook, AccountEntity, BudgetEntity (+17 more)

### Community 48 - "CatIcon"
Cohesion: 0.14
Nodes (17): AccountKind, rememberBackdropAnchor(), DeletedAccountsDialog(), restoreAccount(), AccountDialog(), AccountGroups, AccountRow(), AccountsScreen() (+9 more)

### Community 49 - "IconStudio"
Cohesion: 0.27
Nodes (3): StudioPrefs, IconStudio(), isCustom()

### Community 50 - "ManualPurchase (модуль)"
Cohesion: 0.12
Nodes (10): newId(), Preview, ManualPurchase, Line, Match, Plan, Result, Error (+2 more)

### Community 52 - "Boards (модуль)"
Cohesion: 0.10
Nodes (20): Area, NumFmt, St, BOLD, CARD, CARD_LABEL, CARD_SUB, CARD_VALUE (+12 more)

### Community 53 - "TripDetail"
Cohesion: 0.11
Nodes (23): Country, rootMap(), ReceiptTripCard(), tripDates(), TripRow(), TripSheet(), tripStateColor(), tripTitle() (+15 more)

### Community 56 - "KnTaxon"
Cohesion: 0.23
Nodes (6): KnTaxon, Taxonomy, AddResult, Added, Duplicate, Invalid

### Community 57 - "AccountMatch (модуль)"
Cohesion: 0.15
Nodes (8): AccountMatch, Hit, PushRouting, Decision, Op, Review, Transfer, AuditTest

### Community 59 - "ReceiptAi"
Cohesion: 0.22
Nodes (6): ReceiptAi, AiException, Result, Stats, Tree, ReceiptData

### Community 60 - "PriceIntel"
Cohesion: 0.11
Nodes (22): PriceIntel, Assortment, Check, Delta, Dir, DOWN, SAME, UP (+14 more)

### Community 61 - "DesignPolishTest (модуль)"
Cohesion: 0.28
Nodes (3): balanceSteps(), BalStep, DesignPolishTest

### Community 63 - "SmartReview.kt"
Cohesion: 0.24
Nodes (13): ZeniSheet(), BulkCard(), CheckNewSheet(), ItemDetails(), itemKey(), MathCard(), ProposalCard(), ProposalStyle (+5 more)

### Community 64 - "MerchantPicker"
Cohesion: 0.24
Nodes (9): MerchantDirectory, Entry, Source, BANK, HISTORY, KNOWN, MerchantPick, MerchantPicker() (+1 more)

### Community 65 - "CollectionList"
Cohesion: 0.33
Nodes (13): ColChip(), CollectionError(), CollectionList(), CollectionScreen(), day(), deltaColor(), fmtQty(), Head() (+5 more)

### Community 70 - "LogicTest.kt"
Cohesion: 0.14
Nodes (10): Retention, calc(), evalExpr(), BudgetTest, CalcTest, CandlesTest, LogicTest, RetentionTest (+2 more)

### Community 72 - "Integrity (модуль)"
Cohesion: 0.17
Nodes (8): Integrity, Issue, Level, ERROR, INFO, OK, WARN, Money

### Community 73 - ".deltas"
Cohesion: 0.21
Nodes (7): Analytics, Delta, Merchant, Summary, DateRange, range(), AnalyticsTest

### Community 75 - "MerchantTypes"
Cohesion: 0.17
Nodes (12): MerchantTypes, Ctx, CLOTHING, COSMETICS, ELECTRONICS, FOOD_SERVICE, GROCERY, OTHER (+4 more)

### Community 76 - "ReceiptSaver (модуль)"
Cohesion: 0.22
Nodes (6): ReceiptSaver, AddPlan, DeletePlan, Draft, RemovePlan, SavedReceipt()

### Community 78 - "GoogleSync.kt"
Cohesion: 0.19
Nodes (13): create(), email(), ensureLayout(), ensureSpreadsheet(), info(), read(), Result, run() (+5 more)

### Community 79 - "AppIcons.kt"
Cohesion: 0.13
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
Cohesion: 0.19
Nodes (15): Achievement, historyOps(), HistoryReport, Level, level(), Log, Rarity, COMMON (+7 more)

### Community 88 - "release-candidate.yml (модуль)"
Cohesion: 0.13
Nodes (14): concurrency, cancel-in-progress, group, ref, jobs, name, on, workflow_dispatch (+6 more)

### Community 89 - "TripRules"
Cohesion: 0.20
Nodes (8): TripEntity, TripRules, Exclusions, Mode, AUTO, MANUAL, SMART, Suggestion

### Community 91 - "PeriodType"
Cohesion: 0.13
Nodes (16): Candle, Candles, PeriodType, DAY, MONTH, PERIOD, WEEK, YEAR (+8 more)

### Community 92 - "ci.yml (модуль)"
Cohesion: 0.14
Nodes (14): jobs, tests, if, name, run, uses, with, runs-on (+6 more)

### Community 94 - "rollback.yml (модуль)"
Cohesion: 0.15
Nodes (12): concurrency, cancel-in-progress, group, jobs, rollback, name, permissions, contents (+4 more)

### Community 95 - "rollback.yml (модуль)"
Cohesion: 0.15
Nodes (13): GH_TOKEN, TO, steps, env, if, name, run, uses (+5 more)

### Community 97 - "MonetaApp"
Cohesion: 0.08
Nodes (9): SyncWorker, MonetaApp, Observer, Prefs, GoogleScreen(), Info(), PreviewBlock(), hasPushAccess() (+1 more)

### Community 98 - "TxType"
Cohesion: 0.17
Nodes (10): TxKind, CASHBACK, FEE, PLAIN, REFUND, WITHDRAWAL, TxType, EXPENSE (+2 more)

### Community 99 - "ReceiptPlan.kt"
Cohesion: 0.29
Nodes (8): build(), Line, mixedTrips(), Mode, CATEGORIES, ITEMS, ONE, plain()

### Community 100 - "PushLogScreen (модуль)"
Cohesion: 0.19
Nodes (12): PushStatus, Chip(), Compare(), Field(), kindLabel(), LogRow(), PushLogCardScreen(), PushLogLink() (+4 more)

### Community 102 - "KnowledgeBackup (модуль)"
Cohesion: 0.23
Nodes (5): KnowledgeBackup, Check, Entry, Manifest, Report

### Community 105 - "ReceiptDupScreen"
Cohesion: 0.16
Nodes (8): DupDecisions, ReceiptDup, Level, LIKELY, POSSIBLE, Match, Pair2, ReceiptDupScreen()

### Community 106 - ".itemsToJson"
Cohesion: 0.19
Nodes (5): ReceiptTables, ReceiptItem, save(), tripOfItem(), ReceiptsFromSheetTest

### Community 107 - "money"
Cohesion: 0.12
Nodes (25): dayTitle(), money(), Keypad(), CategoryChips(), ConvertLink(), ConvertOpDialog(), ConvertTransferDialog(), Frame() (+17 more)

### Community 108 - "release-candidate.yml (модуль)"
Cohesion: 0.20
Nodes (10): GH_TOKEN, rc, environment, runs-on, steps, timeout-minutes, env, name (+2 more)

### Community 109 - "rollback.yml (модуль)"
Cohesion: 0.20
Nodes (10): default, description, type, dry_run, to, on, workflow_dispatch, description (+2 more)

### Community 110 - "CandlesScreen.kt"
Cohesion: 0.05
Nodes (16): Settings, SaveSummary, Lines, Art, ArtIcon(), CustomIcon(), IconFiles, isCustomIcon() (+8 more)

### Community 113 - ".load"
Cohesion: 0.15
Nodes (5): HeaderArtCard(), Appearance, HeaderArt, Art, HeaderArtTest

### Community 114 - "release-candidate.yml (модуль)"
Cohesion: 0.22
Nodes (9): with, cache-read-only, distribution, fetch-depth, java-version, name, path, ref (+1 more)

### Community 117 - "FinCalendarScreen"
Cohesion: 0.24
Nodes (11): AchievementCard(), achievementIcon(), DailyScreen(), dayWord(), GameSettingsCard(), ProgressScreen(), rarityColor(), Stat() (+3 more)

### Community 119 - "ReceiptMath"
Cohesion: 0.15
Nodes (8): Currency, ReceiptMath, Check, Option, Status, AMBIGUOUS, MISMATCH, OK

### Community 121 - "Recurring"
Cohesion: 0.34
Nodes (6): RecurringEntity, Recurring, Suggestion, DueRecurringBanner(), RecurringDialog(), RecurringScreen()

### Community 123 - "Group"
Cohesion: 0.25
Nodes (8): Group, AVAILABLE, CRYPTO, DEBT, INVEST, OTHER, SAVINGS, UNKNOWN

### Community 125 - "BankFxTest"
Cohesion: 0.17
Nodes (3): Fx, Info, BankFxTest

### Community 126 - "ZeniActivity.kt"
Cohesion: 0.08
Nodes (8): Seed, isTab(), LockScreen(), OnboardingScreen(), SplashOverlay(), Tab, ZeniActivity, AuthenticationCallback

### Community 127 - "ScanScreen (модуль)"
Cohesion: 0.33
Nodes (6): RFilter, ALL, ARCHIVE, ERR, REVIEW, WORK

### Community 130 - "ColorEditor"
Cohesion: 0.20
Nodes (10): Hsl, Hsv, BasicHex(), color(), ColorEditor(), IconStyleSettings(), Seg(), SliderRow() (+2 more)

### Community 134 - ".cards"
Cohesion: 0.15
Nodes (12): Wrapped, Card, Period, Span, ALL, DAY, MONTH, QUARTER (+4 more)

### Community 137 - "Basis"
Cohesion: 0.20
Nodes (10): Basis, GEMINI, GROUP, HISTORY, MANUAL, MERCHANT, NONE, RULE (+2 more)

### Community 140 - "IconStudioTest"
Cohesion: 0.19
Nodes (4): IconLibrary, Group, Item, IconStudioTest

### Community 141 - "State"
Cohesion: 0.40
Nodes (5): State, EMPTY, FUTURE, NO_SPEND, RECORDED

### Community 143 - "AppearanceScreen"
Cohesion: 0.40
Nodes (8): AppearanceScreen(), BackdropSection(), Mini(), Preview(), Section(), Segmented(), ThemeCard(), Palette

### Community 144 - "KnMerchant"
Cohesion: 0.11
Nodes (17): KnMerchant, MerchantIdentity, Candidate, Resolution, MerchantName, Status, AMBIGUOUS, CONFIRM (+9 more)

### Community 147 - "SubMode"
Cohesion: 0.25
Nodes (6): SubMode, ASK, MERCHANT, NONE, RULES, TYPE

### Community 152 - "ManualPurchaseScreen"
Cohesion: 0.43
Nodes (7): BackHandlerCompat(), ItemRow(), ManualPurchaseScreen(), num(), Pick, plain(), valid()

### Community 154 - "Fail"
Cohesion: 0.29
Nodes (7): Fail, BAD_KEY, BAD_RESPONSE, MODEL, NETWORK, OVERLOADED, QUOTA

### Community 157 - "DeleteAccountFlow"
Cohesion: 0.53
Nodes (4): Choice(), DeleteAccountFlow(), SwipeToConfirm(), Warn()

### Community 158 - "AnalyticsScreen"
Cohesion: 0.43
Nodes (4): AnalyticsScreen(), Card(), Stat(), Title()

### Community 159 - "BudgetCard"
Cohesion: 0.43
Nodes (5): BudgetBar(), BudgetCard(), budgetColor(), BudgetDialog(), BudgetsScreen()

### Community 160 - "groupVote"
Cohesion: 0.60
Nodes (5): GroupVote, groupVote(), Agree, Conflict, None

### Community 161 - "CategoryStatus"
Cohesion: 0.50
Nodes (4): CategoryStatus, CONFIRM, KNOWN, PROPOSED

### Community 162 - "ProductStatus"
Cohesion: 0.50
Nodes (4): ProductStatus, AMBIGUOUS, KNOWN, NEW

## Knowledge Gaps
- **162 isolated node(s):** `Auto`, `Picked`, `None`, `AlreadySaved`, `Error` (+157 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 516 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **62 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `CategoryEntity` connect `OperationEntity` to `startOfDay`, `База Room и журнал пушей`, `.cards`, `Daily`, `QuickSaveTest`, `Строки таблицы и счета`, `Обработка пушей`, `SmartClassifier.kt`, `.apply`, `KnMerchant`, `applicationprovider`, `ProgressWrappedTest`, `AddScreen`, `Pro-листы таблицы`, `asserttrue`, `Коллекция товаров`, `PurposeDailyTest.kt`, `Доски (Boards)`, `.handle`, `PushTest.kt`, `Приёмка и сохранение чеков`, `groupVote`, `HomeScreen.kt`, `KnRule`, `MerchantSelectorTest`, `OpConvert (модуль)`, `ContextClassificationTest (модуль)`, `.restore`, `ManualPurchase (модуль)`, `ThailandBankTest (модуль)`, `TripDetail`, `TravelReceiptTest (модуль)`, `SmartClassificationTest (модуль)`, `BankSafetyTest (модуль)`, `SmartReview.kt`, `assertfalse`, `GameBlockTest`, `LogicTest.kt`, `Integrity (модуль)`, `.deltas`, `AppDb`, `Purpose`, `Block5Test`, `TripRules`, `assertnull`, `.itemsToJson`, `money`, `TravelStage3Test.kt`, `Recurring`?**
  _High betweenness centrality (0.122) - this node is a cross-community bridge._
- **Are the 28 inferred relationships involving `OperationEntity` (e.g. with `.apply()` and `.r167_addItem_toBankLinkedReceipt_doesNotIncreaseCharge()`) actually correct?**
  _`OperationEntity` has 28 INFERRED edges - model-reasoned connections that need verification._
- **What connects `Auto`, `Picked`, `None` to the rest of the system?**
  _162 weakly-connected nodes found - possible missing edges._
- **Should `Backdrop.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.06885245901639345 - nodes in this community are weakly interconnected._
- **Why does `AccountEntity` connect `OperationEntity` to `База Room и журнал пушей`, `Строки таблицы и счета`, `Обработка пушей`, `ProgressWrappedTest`, `applicationprovider`, `Pro-листы таблицы`, `Доски (Boards)`, `.handle`, `DeleteAccountFlow`, `Приёмка и сохранение чеков`, `OpConvert (модуль)`, `ContextClassificationTest (модуль)`, `.restore`, `CatIcon`, `ManualPurchase (модуль)`, `ThailandBankTest (модуль)`, `TripDetail`, `TravelReceiptTest (модуль)`, `SmartClassificationTest (модуль)`, `AccountMatch (модуль)`, `DesignPolishTest (модуль)`, `BankSafetyTest (модуль)`, `GameBlockTest`, `LogicTest.kt`, `Rates (модуль)`, `Integrity (модуль)`, `ReceiptSaver (модуль)`, `AppDb`, `Block5Test`, `TripRules`, `PushLogScreen (модуль)`, `.itemsToJson`, `money`, `TravelStage3Test.kt`, `PriceDiscountTest`, `BankFxTest`?**
  _High betweenness centrality (0.082) - this node is a cross-community bridge._
- **Are the 31 inferred relationships involving `CategoryEntity` (e.g. with `.run()` and `pull()`) actually correct?**
  _`CategoryEntity` has 31 INFERRED edges - model-reasoned connections that need verification._
- **Should `База Room и журнал пушей` be split into smaller, more focused modules?**
  _Cohesion score 0.050331731869137496 - nodes in this community are weakly interconnected._