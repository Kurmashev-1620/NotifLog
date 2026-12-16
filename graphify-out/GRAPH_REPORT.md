# Graph Report - notiflog  (2026-12-16)

## Corpus Check
- 191 files · ~256,083 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 31 file(s) not represented in the graph (top: .xml 22, (none) 2, .properties 2)

## Summary
- 3546 nodes · 11217 edges · 162 communities (106 shown, 56 thin omitted)
- Extraction: 94% EXTRACTED · 6% INFERRED · 0% AMBIGUOUS · INFERRED: 700 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `af9ab73d`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- SheetFormat
- startOfDay
- Backdrop.kt
- AppRoot
- База Room и журнал пушей
- AddScreen.kt
- ReceiptStuckTest.kt
- Daily
- ImportTest.kt
- QuickSaveTest
- Строки таблицы и счета
- Хранилище знаний
- DesignSystem.kt
- .process
- .work
- TripEntity
- SmartClassifier.kt
- GoogleSync.kt
- .cards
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
- PushListener.kt
- BackupSafety
- HomeScreen.kt
- AppDb
- KnRule
- Репозиторий знаний
- CustomIcons.kt
- .classify
- TripEntity
- OperationEntity
- ContextClassificationTest (модуль)
- StatusScreen (модуль)
- Export
- .add
- .afterSave
- .of
- AppRoot
- BackdropTest
- ManualPurchaseScreen
- ThailandBankTest (модуль)
- Boards (модуль)
- SavedReceipt
- TravelReceiptTest (модуль)
- .norm
- SmartClassificationTest.kt
- AccountMatch (модуль)
- CollectionScreenTest (модуль)
- ReceiptAi
- PriceIntel
- DesignPolishTest (модуль)
- BankSafetyTest (модуль)
- AccountsV9Test.kt
- AppIcons
- HomeScreen.kt
- RestoreIssues
- ThemesTest.kt
- BankTransferTest.kt
- FullRestoreTest.kt
- LogicTest.kt
- BudgetEntity
- Integrity (модуль)
- Logic.kt
- ReceiptQueue.kt
- MerchantTypes
- BudgetEntity
- IconLook
- .resolve
- ReceiptMath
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
- ReceiptPlan.kt
- SmartReview.kt
- assertnull
- assertnull
- SecretStore
- ReceiptDupScreen
- .itemsToJson
- SyncWorker
- release-candidate.yml (модуль)
- rollback.yml (модуль)
- CollectionList
- TravelStage3Test.kt
- KnowledgeBackup
- .load
- release-candidate.yml (модуль)
- PushLogEntity
- PriceDiscountTest
- MonetaApp
- Analysis (модуль)
- Status
- CategoryEntity
- Recurring
- MonetaWidget.kt
- .start
- assertequals
- BankFxTest
- ZeniActivity.kt
- ScanScreen (модуль)
- assertequals
- RecognitionLog
- PushLogCardScreen
- IconStudio.kt
- AnalyticsScreen
- dayTitle
- backdrop_slices.py
- Backdrop
- AppearanceScreen
- MerchantSelectorTest
- ManualPurchaseTest.kt
- .parse
- SubMode
- AccountScreen
- MerchantRuleEntity
- Basis
- ReceiptDup
- AppDb
- NewTripDialog
- Status
- TableVaultTest
- Kind
- ConvertOpDialog
- State
- Callback
- OffsetMapping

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
- `CollectionList()` --calls--> `rememberBackdropAnchor()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/CollectionScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/Backdrop.kt
- `HomeScreen()` --calls--> `rememberBackdropAnchor()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/HomeScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/Backdrop.kt
- `ScanScreen()` --calls--> `rememberBackdropAnchor()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/ScanScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/Backdrop.kt
- `GoogleTest` --calls--> `AccountEntity`  [INFERRED]
  moneta/src/test/java/com/kurmashev/moneta/GoogleTest.kt → moneta/src/main/java/com/kurmashev/moneta/data/Entities.kt

## Import Cycles
- None detected.

## Communities (162 total, 56 thin omitted)

### Community 0 - "SheetFormat"
Cohesion: 0.19
Nodes (4): SheetFormat, Pal, SheetDef, SheetInfo

### Community 1 - "startOfDay"
Cohesion: 0.30
Nodes (5): BudgetState, range(), startOfDay(), ZeniInsights, Insight

### Community 2 - "Backdrop.kt"
Cohesion: 0.14
Nodes (7): backdrop(), BackdropAnchor, backdropList(), backdropRoot(), rememberSegs(), rootPage(), Segs

### Community 3 - "AppRoot"
Cohesion: 0.22
Nodes (10): AppIconImage(), AppIconScreen(), IconCard(), IconPreview(), PreviewMode, HOME, LIST, LOCK (+2 more)

### Community 4 - "База Room и журнал пушей"
Cohesion: 0.06
Nodes (5): MonetaDao, CatUsage, baseAmount(), pull(), push()

### Community 7 - "Daily"
Cohesion: 0.09
Nodes (28): Daily, Cell, Day, Line, Mode, ACTIVITY, INCOME, OPS (+20 more)

### Community 8 - "ImportTest.kt"
Cohesion: 0.09
Nodes (7): ImpOp, ImportParser, ImportResult, ImpTransfer, ParsedImport, XlsxReader, ImportTest

### Community 9 - "QuickSaveTest"
Cohesion: 0.16
Nodes (7): QuickInput, Template, SaveSummary, Lines, SaveFeedback, Event, SaveSound

### Community 10 - "Строки таблицы и счета"
Cohesion: 0.11
Nodes (4): SheetRows, CatStats, TripSheet, GoogleTest

### Community 11 - "Хранилище знаний"
Cohesion: 0.08
Nodes (3): KnMerchantAlias, KnJson, KnowledgeDao

### Community 12 - "DesignSystem.kt"
Cohesion: 0.15
Nodes (13): Privacy, fabVisible(), Motion, pressable(), Z, ZC, ZeniAmount(), ZeniCard() (+5 more)

### Community 13 - ".process"
Cohesion: 0.10
Nodes (9): PushItemEntity, PushProcessor, Reparsed, Trace, TripChoice, Auto, Picked, InboxCard() (+1 more)

### Community 15 - "TripEntity"
Cohesion: 0.17
Nodes (10): TripEntity, TripStats, Summary, TripStatus, State, ACTIVE, FINISHED, PLANNED (+2 more)

### Community 16 - "SmartClassifier.kt"
Cohesion: 0.12
Nodes (36): CategoryEntity, CategoryStatus, CONFIRM, KNOWN, PROPOSED, classify(), compatible(), contextCategory() (+28 more)

### Community 17 - "GoogleSync.kt"
Cohesion: 0.14
Nodes (15): create(), email(), ensureLayout(), ensureSpreadsheet(), info(), read(), Result, run() (+7 more)

### Community 18 - ".cards"
Cohesion: 0.05
Nodes (18): Purpose, Wrapped, Card, Period, Span, ALL, DAY, MONTH (+10 more)

### Community 20 - "Pro-листы таблицы"
Cohesion: 0.10
Nodes (11): Pro, Calc, Group, AVAILABLE, CRYPTO, DEBT, INVEST, OTHER (+3 more)

### Community 21 - "AddScreen"
Cohesion: 0.15
Nodes (20): fullName(), orderByUsage(), AddScreen(), BasicField(), CalculatorDialog(), CatCell(), CategoryPicker(), DateChip() (+12 more)

### Community 22 - "KnowledgeTest"
Cohesion: 0.08
Nodes (7): ControlTotals, MigrationGuard, Gen, Report, KnowledgeTest, Callback, Callback

### Community 24 - "Коллекция товаров"
Cohesion: 0.15
Nodes (12): ReceiptEntity, ReceiptStatus, ZeniCollection, Price, ProductCard, ProductRow, Stats, StoreCard (+4 more)

### Community 25 - "KnMerchant"
Cohesion: 0.14
Nodes (11): KnMerchant, Learning, Decision, ProductChoice, Report, MerchantMatcher, Match, Ambiguous (+3 more)

### Community 26 - "Доски (Boards)"
Cohesion: 0.15
Nodes (4): Board, Boards, Input, ChartSpec

### Community 28 - "SmartClassification171Test"
Cohesion: 0.25
Nodes (3): Doc, ItemMoney, SmartClassification171Test

### Community 31 - "Приёмка и сохранение чеков"
Cohesion: 0.17
Nodes (5): Outcome, AlreadySaved, Error, Saved, AcceptanceTest

### Community 33 - "BackupSafety"
Cohesion: 0.16
Nodes (6): BackupSafety, Counts, Head, Preview, Slot, BackupSafetyTest

### Community 34 - "HomeScreen.kt"
Cohesion: 0.12
Nodes (25): CategoryScreen(), SortToggle(), agoShort(), CategoryRow(), CatSlice, Chip(), CurrencyChips(), DateBox() (+17 more)

### Community 36 - "KnRule"
Cohesion: 0.25
Nodes (6): KnTaxon, Taxonomy, AddResult, Added, Duplicate, Invalid

### Community 37 - "Репозиторий знаний"
Cohesion: 0.12
Nodes (3): KnProduct, KnStatus, KnowledgeRepo

### Community 38 - "CustomIcons.kt"
Cohesion: 0.08
Nodes (9): Art, ArtIcon(), CustomIcon(), IconFiles, L, path(), WalletRedMint(), SaveBanner() (+1 more)

### Community 39 - ".classify"
Cohesion: 0.14
Nodes (3): Classifier, ClassifierTest, KindsTest

### Community 40 - "TripEntity"
Cohesion: 0.15
Nodes (18): rootMap(), ReceiptTripCard(), tripDates(), TripRow(), TripSheet(), tripStateColor(), tripTitle(), ActionRow() (+10 more)

### Community 41 - "OperationEntity"
Cohesion: 0.13
Nodes (13): Content, AccountEntity, OperationEntity, OpType, Source, SourceRuleEntity, TransferEntity, balances() (+5 more)

### Community 43 - "StatusScreen (модуль)"
Cohesion: 0.15
Nodes (12): ago(), Group(), KnowledgeBlock(), Line(), Lvl, BAD, OK, WARN (+4 more)

### Community 45 - ".add"
Cohesion: 0.15
Nodes (5): ReceiptImage, Added, Duplicate, Ok, Similar

### Community 46 - ".afterSave"
Cohesion: 0.14
Nodes (17): KnLog, KnProductAlias, KnRule, RuleScope, KnIntegrity, Counts, Issue, Level (+9 more)

### Community 47 - ".of"
Cohesion: 0.35
Nodes (4): DeletePreview, Effect, Info, DeleteConfirmTest

### Community 48 - "AppRoot"
Cohesion: 0.11
Nodes (22): AccountKind, rememberBackdropAnchor(), isCustomIcon(), Choice(), DeleteAccountFlow(), DeletedAccountsDialog(), restoreAccount(), SwipeToConfirm() (+14 more)

### Community 50 - "ManualPurchaseScreen"
Cohesion: 0.16
Nodes (15): newId(), ManualPurchase, Line, Match, Plan, Result, Error, Saved (+7 more)

### Community 52 - "Boards (модуль)"
Cohesion: 0.10
Nodes (20): Area, NumFmt, St, BOLD, CARD, CARD_LABEL, CARD_SUB, CARD_VALUE (+12 more)

### Community 53 - "SavedReceipt"
Cohesion: 0.24
Nodes (6): ReceiptSaver, AddPlan, DeletePlan, Draft, RemovePlan, SavedReceipt()

### Community 55 - ".norm"
Cohesion: 0.11
Nodes (11): KnText, Measures, ProductMatcher, Match, Ambiguous, Known, New, Query (+3 more)

### Community 57 - "AccountMatch (модуль)"
Cohesion: 0.14
Nodes (9): AccountMatch, Hit, Parsed, PushRouting, Decision, Op, Review, Transfer (+1 more)

### Community 59 - "ReceiptAi"
Cohesion: 0.14
Nodes (13): ReceiptAi, AiException, Fail, BAD_KEY, BAD_RESPONSE, MODEL, NETWORK, OVERLOADED (+5 more)

### Community 60 - "PriceIntel"
Cohesion: 0.17
Nodes (14): PriceIntel, Assortment, Check, Delta, Dir, DOWN, SAME, UP (+6 more)

### Community 61 - "DesignPolishTest (модуль)"
Cohesion: 0.28
Nodes (3): balanceSteps(), BalStep, DesignPolishTest

### Community 64 - "AppIcons"
Cohesion: 0.19
Nodes (3): AppIcons, Variant, AppIconTest

### Community 70 - "LogicTest.kt"
Cohesion: 0.16
Nodes (7): Retention, BudgetTest, CandlesTest, LogicTest, RetentionTest, SubcategoryTest, TripTablesTest

### Community 71 - "BudgetEntity"
Cohesion: 0.15
Nodes (4): BaseCurrency, RateBook, RateEntity, Rates

### Community 72 - "Integrity (модуль)"
Cohesion: 0.17
Nodes (8): Integrity, Issue, Level, ERROR, INFO, OK, WARN, Money

### Community 73 - "Logic.kt"
Cohesion: 0.31
Nodes (5): Analytics, Delta, Merchant, Summary, DateRange

### Community 75 - "MerchantTypes"
Cohesion: 0.13
Nodes (19): MerchantTypes, Ctx, CLOTHING, COSMETICS, ELECTRONICS, FOOD_SERVICE, GROCERY, OTHER (+11 more)

### Community 76 - "BudgetEntity"
Cohesion: 0.21
Nodes (5): Budgets, BudgetEntity, moneyRaw(), budgetMonths(), QuickSaveTest

### Community 77 - "IconLook"
Cohesion: 0.06
Nodes (28): Contrast, Hsl, Hsv, IconLook, IconLibrary, Group, Item, StudioPrefs (+20 more)

### Community 78 - ".resolve"
Cohesion: 0.19
Nodes (6): MerchantIdentity, Candidate, Resolution, MerchantName, ReceiptMerchant, RememberSpellingCard()

### Community 79 - "ReceiptMath"
Cohesion: 0.15
Nodes (8): Currency, ReceiptMath, Check, Option, Status, AMBIGUOUS, MISMATCH, OK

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
Nodes (17): Achievement, historyOps(), HistoryReport, Input, Level, level(), Log, Rarity (+9 more)

### Community 84 - "money"
Cohesion: 0.12
Nodes (18): calc(), clean(), Currency, CustomPeriod, evalExpr(), isExpression(), money(), moneyShort() (+10 more)

### Community 85 - "GoogleAuth.kt"
Cohesion: 0.15
Nodes (5): await(), GoogleAuth, GoogleScreen(), Info(), PreviewBlock()

### Community 88 - "release-candidate.yml (модуль)"
Cohesion: 0.13
Nodes (14): concurrency, cancel-in-progress, group, ref, jobs, name, on, workflow_dispatch (+6 more)

### Community 89 - "TripRules"
Cohesion: 0.15
Nodes (7): TripRules, Exclusions, Mode, AUTO, MANUAL, SMART, Suggestion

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

### Community 98 - "TxType"
Cohesion: 0.13
Nodes (11): TxKind, CASHBACK, FEE, PLAIN, REFUND, WITHDRAWAL, TxType, EXPENSE (+3 more)

### Community 99 - "ReceiptPlan.kt"
Cohesion: 0.29
Nodes (8): build(), Line, mixedTrips(), Mode, CATEGORIES, ITEMS, ONE, plain()

### Community 100 - "SmartReview.kt"
Cohesion: 0.25
Nodes (14): ZeniButton(), ZeniSheet(), AnswerRow(), BulkCard(), CheckNewSheet(), ItemDetails(), MathCard(), ProposalCard() (+6 more)

### Community 103 - "SecretStore"
Cohesion: 0.16
Nodes (6): SecretStore, State, ENCRYPTED, NONE, PLAIN_FALLBACK, UNREADABLE

### Community 105 - "ReceiptDupScreen"
Cohesion: 0.20
Nodes (3): Backup, DupDecisions, ReceiptDupScreen()

### Community 106 - ".itemsToJson"
Cohesion: 0.18
Nodes (6): ReceiptTables, ReceiptItem, save(), tripOfItem(), itemKey(), ReceiptsFromSheetTest

### Community 107 - "SyncWorker"
Cohesion: 0.15
Nodes (3): SyncWorker, Observer, ZeniActivity

### Community 108 - "release-candidate.yml (модуль)"
Cohesion: 0.20
Nodes (10): GH_TOKEN, rc, environment, runs-on, steps, timeout-minutes, env, name (+2 more)

### Community 109 - "rollback.yml (модуль)"
Cohesion: 0.20
Nodes (10): default, description, type, dry_run, to, on, workflow_dispatch, description (+2 more)

### Community 110 - "CollectionList"
Cohesion: 0.30
Nodes (14): ColChip(), CollectionError(), CollectionList(), CollectionScreen(), day(), deltaColor(), fmtQty(), Head() (+6 more)

### Community 111 - "TravelStage3Test.kt"
Cohesion: 0.23
Nodes (3): isoOfFlag(), zonesOf(), TravelStage3Test

### Community 112 - "KnowledgeBackup"
Cohesion: 0.33
Nodes (5): KnowledgeBackup, Check, Entry, Manifest, Report

### Community 113 - ".load"
Cohesion: 0.16
Nodes (5): HeaderArtCard(), Appearance, HeaderArt, Art, HeaderArtTest

### Community 114 - "release-candidate.yml (модуль)"
Cohesion: 0.22
Nodes (9): with, cache-read-only, distribution, fetch-depth, java-version, name, path, ref (+1 more)

### Community 115 - "PushLogEntity"
Cohesion: 0.17
Nodes (3): PushLinkEntity, PushLogEntity, shownStatus()

### Community 117 - "MonetaApp"
Cohesion: 0.17
Nodes (3): MonetaApp, Prefs, feeKey()

### Community 119 - "Status"
Cohesion: 0.25
Nodes (8): Status, DOWN, FIRST_IN_STORE, NEW_PRODUCT, NO_PRICE, SAME, UNKNOWN_PRODUCT, UP

### Community 120 - "CategoryEntity"
Cohesion: 0.17
Nodes (3): Special, TagsToSubs, feeCategory()

### Community 121 - "Recurring"
Cohesion: 0.42
Nodes (6): RecurringEntity, Recurring, Suggestion, DueRecurringBanner(), RecurringDialog(), RecurringScreen()

### Community 125 - "BankFxTest"
Cohesion: 0.17
Nodes (3): Fx, Info, BankFxTest

### Community 126 - "ZeniActivity.kt"
Cohesion: 0.08
Nodes (11): Seed, InsightsScreen(), checkUpdate(), AppRoot(), isTab(), LockScreen(), OnboardingScreen(), SplashOverlay() (+3 more)

### Community 127 - "ScanScreen (модуль)"
Cohesion: 0.33
Nodes (6): RFilter, ALL, ARCHIVE, ERR, REVIEW, WORK

### Community 134 - "PushLogCardScreen"
Cohesion: 0.22
Nodes (10): PushStatus, Compare(), Field(), kindLabel(), LogRow(), PushLogCardScreen(), PushLogLink(), PushLogScreen() (+2 more)

### Community 139 - "AnalyticsScreen"
Cohesion: 0.17
Nodes (9): TypeChip(), AnalyticsScreen(), Card(), Stat(), Title(), CategoriesScreen(), CatLine(), EditReq (+1 more)

### Community 140 - "dayTitle"
Cohesion: 0.26
Nodes (10): dayTitle(), Counter(), KeyDialog(), KeySetup(), Photo(), progressLine(), ReceiptRow(), ReceiptScreen() (+2 more)

### Community 142 - "Backdrop"
Cohesion: 0.21
Nodes (3): Backdrop, Cfg, Layout

### Community 143 - "AppearanceScreen"
Cohesion: 0.40
Nodes (8): AppearanceScreen(), BackdropSection(), Mini(), Preview(), Section(), Segmented(), ThemeCard(), Palette

### Community 144 - "MerchantSelectorTest"
Cohesion: 0.14
Nodes (7): MerchantDirectory, Entry, Source, BANK, HISTORY, KNOWN, MerchantSelectorTest

### Community 147 - "SubMode"
Cohesion: 0.25
Nodes (6): SubMode, ASK, MERCHANT, NONE, RULES, TYPE

### Community 148 - "AccountScreen"
Cohesion: 0.24
Nodes (5): AccountScreen(), BalanceSpark(), dayLabel(), MiniStat(), Haptic

### Community 150 - "MerchantRuleEntity"
Cohesion: 0.12
Nodes (5): MerchantRuleEntity, Importer, OldLinks, RuleIssues, Issue

### Community 151 - "Basis"
Cohesion: 0.20
Nodes (10): Basis, GEMINI, GROUP, HISTORY, MANUAL, MERCHANT, NONE, RULE (+2 more)

### Community 152 - "ReceiptDup"
Cohesion: 0.31
Nodes (6): ReceiptDup, Level, LIKELY, POSSIBLE, Match, Pair2

### Community 153 - "AppDb"
Cohesion: 0.17
Nodes (3): AppDb, Knowledge, pickMerchant()

### Community 154 - "NewTripDialog"
Cohesion: 0.33
Nodes (4): Country, NewTripDialog(), pickDay(), TripDatesDialog()

### Community 155 - "Status"
Cohesion: 0.25
Nodes (8): Status, AMBIGUOUS, CONFIRM, DAMAGED, KNOWN, MISSING, RECOGNIZED, UNREADABLE

### Community 157 - "Kind"
Cohesion: 0.25
Nodes (8): Kind, AVG_PURCHASE, BUDGET, CATEGORY_CHANGE, CATEGORY_SHARE, PRICE_CHANGE, RECURRING, WEEKDAY

### Community 158 - "ConvertOpDialog"
Cohesion: 0.54
Nodes (7): CategoryChips(), ConvertOpDialog(), ConvertTransferDialog(), Frame(), PreviewBlock(), rateLine(), ZeniFilterChip()

### Community 159 - "State"
Cohesion: 0.40
Nodes (5): State, EMPTY, FUTURE, NO_SPEND, RECORDED

## Knowledge Gaps
- **162 isolated node(s):** `Auto`, `Picked`, `None`, `AlreadySaved`, `Error` (+157 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 522 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **56 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `CategoryEntity` connect `SmartClassifier.kt` to `startOfDay`, `База Room и журнал пушей`, `Daily`, `Строки таблицы и счета`, `AnalyticsScreen`, `.process`, `TripEntity`, `MerchantSelectorTest`, `ManualPurchaseTest.kt`, `.cards`, `Pro-листы таблицы`, `AddScreen`, `MerchantRuleEntity`, `asserttrue`, `Коллекция товаров`, `AppDb`, `Доски (Boards)`, `.handle`, `ConvertOpDialog`, `Приёмка и сохранение чеков`, `HomeScreen.kt`, `AppDb`, `TripEntity`, `OperationEntity`, `ContextClassificationTest (модуль)`, `Export`, `.afterSave`, `.of`, `ThailandBankTest (модуль)`, `TravelReceiptTest (модуль)`, `SmartClassificationTest.kt`, `BankSafetyTest (модуль)`, `BankTransferTest.kt`, `FullRestoreTest.kt`, `LogicTest.kt`, `Integrity (модуль)`, `Logic.kt`, `BudgetEntity`, `IconLook`, `.resolve`, `Progress (модуль)`, `Block5Test`, `TripRules`, `TxType`, `SmartReview.kt`, `assertnull`, `ReceiptDupScreen`, `.itemsToJson`, `TravelStage3Test.kt`, `CategoryEntity`?**
  _High betweenness centrality (0.109) - this node is a cross-community bridge._
- **Are the 28 inferred relationships involving `OperationEntity` (e.g. with `.apply()` and `.r167_addItem_toBankLinkedReceipt_doesNotIncreaseCharge()`) actually correct?**
  _`OperationEntity` has 28 INFERRED edges - model-reasoned connections that need verification._
- **What connects `Auto`, `Picked`, `None` to the rest of the system?**
  _162 weakly-connected nodes found - possible missing edges._
- **Should `Backdrop.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.14333333333333334 - nodes in this community are weakly interconnected._
- **Why does `AccountEntity` connect `OperationEntity` to `База Room и журнал пушей`, `PushLogCardScreen`, `Строки таблицы и счета`, `.process`, `ManualPurchaseTest.kt`, `.cards`, `Pro-листы таблицы`, `AddScreen`, `MerchantRuleEntity`, `AppDb`, `Доски (Boards)`, `NewTripDialog`, `.handle`, `ConvertOpDialog`, `Приёмка и сохранение чеков`, `AppDb`, `ContextClassificationTest (модуль)`, `Export`, `.of`, `AppRoot`, `ManualPurchaseScreen`, `ThailandBankTest (модуль)`, `SavedReceipt`, `TravelReceiptTest (модуль)`, `SmartClassificationTest.kt`, `AccountMatch (модуль)`, `DesignPolishTest (модуль)`, `BankSafetyTest (модуль)`, `AccountsV9Test.kt`, `BankTransferTest.kt`, `FullRestoreTest.kt`, `LogicTest.kt`, `BudgetEntity`, `Integrity (модуль)`, `Progress (модуль)`, `Block5Test`, `TripRules`, `ReceiptDupScreen`, `.itemsToJson`, `TravelStage3Test.kt`, `PriceDiscountTest`, `BankFxTest`?**
  _High betweenness centrality (0.066) - this node is a cross-community bridge._
- **Are the 31 inferred relationships involving `CategoryEntity` (e.g. with `.run()` and `pull()`) actually correct?**
  _`CategoryEntity` has 31 INFERRED edges - model-reasoned connections that need verification._
- **Should `База Room и журнал пушей` be split into smaller, more focused modules?**
  _Cohesion score 0.05965324713488099 - nodes in this community are weakly interconnected._