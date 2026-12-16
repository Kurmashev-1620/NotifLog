# Graph Report - notiflog  (2026-12-16)

## Corpus Check
- 191 files · ~255,985 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 31 file(s) not represented in the graph (top: .xml 22, (none) 2, .properties 2)

## Summary
- 3545 nodes · 11212 edges · 163 communities (106 shown, 57 thin omitted)
- Extraction: 94% EXTRACTED · 6% INFERRED · 0% AMBIGUOUS · INFERRED: 700 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `7ce4b8d5`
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
- DailyScreen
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
- IconLook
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
- AccountEntity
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
- SmartClassification171Test.kt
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
- ProgressWrappedTest
- FullRestoreTest.kt
- LogicTest.kt
- BudgetEntity
- Integrity (модуль)
- Logic.kt
- ReceiptQueue.kt
- MerchantTypes
- .restore
- IconStudio
- .resolve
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
- SmartReview.kt
- assertnull
- assertnull
- Purpose
- ReceiptDupScreen
- .itemsToJson
- PrefsBackup
- release-candidate.yml (модуль)
- rollback.yml (модуль)
- CollectionList
- TravelStage3Test.kt
- KnowledgeBackup
- .load
- release-candidate.yml (модуль)
- MerchantPicker
- PriceDiscountTest
- IconLibrary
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
- ReceiptDateTest.kt
- PushTest.kt
- SheetFormat.kt
- PushLogCardScreen
- IconStudio.kt
- BudgetCard
- ColorEditor
- backdrop_slices.py
- Backdrop
- AppearanceScreen
- MerchantSelectorTest
- WrappedPeriodsTest
- SubMode
- PurposeDailyTest.kt
- Result
- MerchantRuleEntity
- Basis
- IconStudioTest
- .resolve
- NewTripDialog
- Contrast
- TableVaultTest
- LookIcon
- ManualPurchaseScreen
- GoogleApiException
- MerchantIdentity.kt
- OffsetMapping
- groupVote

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
- `CollectionList()` --calls--> `rememberBackdropAnchor()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/CollectionScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/Backdrop.kt
- `HomeScreen()` --calls--> `rememberBackdropAnchor()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/HomeScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/Backdrop.kt
- `AccountsScreen()` --calls--> `rememberBackdropAnchor()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/OtherScreens.kt → moneta/src/main/java/com/kurmashev/moneta/ui/Backdrop.kt
- `MoreScreen()` --calls--> `rememberBackdropAnchor()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/OtherScreens.kt → moneta/src/main/java/com/kurmashev/moneta/ui/Backdrop.kt
- `OperationsScreen()` --calls--> `rememberBackdropAnchor()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/OtherScreens.kt → moneta/src/main/java/com/kurmashev/moneta/ui/Backdrop.kt

## Import Cycles
- None detected.

## Communities (163 total, 57 thin omitted)

### Community 0 - "SheetFormat"
Cohesion: 0.23
Nodes (3): SheetFormat, Pal, SheetDef

### Community 1 - "startOfDay"
Cohesion: 0.15
Nodes (13): BudgetState, range(), startOfDay(), ZeniInsights, Insight, Kind, AVG_PURCHASE, BUDGET (+5 more)

### Community 2 - "Backdrop.kt"
Cohesion: 0.14
Nodes (8): backdrop(), BackdropAnchor, backdropList(), backdropRoot(), rememberBackdropAnchor(), rememberSegs(), rootPage(), Segs

### Community 3 - "AppRoot"
Cohesion: 0.12
Nodes (16): AppIconImage(), IconCard(), IconPreview(), PreviewMode, HOME, LIST, LOCK, SPLASH (+8 more)

### Community 4 - "База Room и журнал пушей"
Cohesion: 0.05
Nodes (6): MonetaDao, CatUsage, PushLinkEntity, PushLogEntity, TransferRouteEntity, shownStatus()

### Community 7 - "Daily"
Cohesion: 0.11
Nodes (20): Daily, Cell, Mode, ACTIVITY, INCOME, OPS, RECEIPTS, SPENT (+12 more)

### Community 8 - "ImportTest.kt"
Cohesion: 0.08
Nodes (9): Export, ImpOp, ImportParser, ImportResult, ImpTransfer, ParsedImport, XlsxReader, ImportTest (+1 more)

### Community 9 - "QuickSaveTest"
Cohesion: 0.12
Nodes (8): QuickInput, Template, SaveSummary, Lines, SaveFeedback, Event, SaveSound, QuickSaveTest

### Community 10 - "Строки таблицы и счета"
Cohesion: 0.09
Nodes (8): baseAmount(), pull(), push(), SheetRows, CatStats, TripSheet, TripTables, GoogleTest

### Community 12 - "DesignSystem.kt"
Cohesion: 0.13
Nodes (17): Privacy, AppIconScreen(), fabVisible(), Haptic, Motion, pressable(), Z, ZC (+9 more)

### Community 13 - ".process"
Cohesion: 0.11
Nodes (10): PushItemEntity, SourceRuleEntity, PushProcessor, Reparsed, Trace, TripChoice, Auto, Picked (+2 more)

### Community 14 - "DailyScreen"
Cohesion: 0.19
Nodes (12): Progress, AchievementCard(), achievementIcon(), DailyScreen(), dayWord(), GameSettingsCard(), ProgressScreen(), rarityColor() (+4 more)

### Community 15 - "TripEntity"
Cohesion: 0.18
Nodes (9): TripEntity, TripStats, Summary, TripStatus, State, ACTIVE, FINISHED, PLANNED (+1 more)

### Community 16 - "SmartClassifier.kt"
Cohesion: 0.23
Nodes (18): classify(), compatible(), contextCategory(), d(), Hint, hintFor(), hints(), MerchantHint (+10 more)

### Community 17 - "GoogleSync.kt"
Cohesion: 0.19
Nodes (13): create(), email(), ensureLayout(), ensureSpreadsheet(), info(), read(), Result, run() (+5 more)

### Community 18 - ".cards"
Cohesion: 0.13
Nodes (13): Wrapped, Card, Period, Span, ALL, DAY, MONTH, QUARTER (+5 more)

### Community 19 - ".norm"
Cohesion: 0.19
Nodes (5): KnProductAlias, KnStatus, ProductSplit, Result, ProductSplitTest

### Community 20 - "Pro-листы таблицы"
Cohesion: 0.10
Nodes (12): Budgets, Pro, Calc, Group, AVAILABLE, CRYPTO, DEBT, INVEST (+4 more)

### Community 21 - "AddScreen"
Cohesion: 0.13
Nodes (21): fullName(), isExpression(), orderByUsage(), AddScreen(), BasicField(), CalculatorDialog(), CatCell(), CategoryPicker() (+13 more)

### Community 22 - "KnowledgeTest"
Cohesion: 0.11
Nodes (3): KnowledgeTest, Callback, Callback

### Community 24 - "Коллекция товаров"
Cohesion: 0.15
Nodes (11): KnProduct, ZeniCollection, Price, ProductCard, ProductRow, Stats, StoreCard, StoreCmp (+3 more)

### Community 25 - "KnMerchant"
Cohesion: 0.17
Nodes (9): KnLog, KnMerchant, KnMerchantAlias, MerchantMatcher, Match, Ambiguous, Known, New (+1 more)

### Community 26 - "Доски (Boards)"
Cohesion: 0.20
Nodes (3): Board, Boards, Input

### Community 27 - ".handle"
Cohesion: 0.06
Nodes (9): ControlTotals, MigrationGuard, Gen, Report, rateText(), feeKey(), BankTransferTest, PushJournalTest (+1 more)

### Community 29 - "ReceiptQueue"
Cohesion: 0.10
Nodes (13): ReceiptQueue, NetworkCallback, ReceiptSweepWorker, ReceiptWorker, Counter(), KeyDialog(), KeySetup(), Photo() (+5 more)

### Community 31 - "Приёмка и сохранение чеков"
Cohesion: 0.14
Nodes (6): Outcome, AlreadySaved, Error, Saved, AcceptanceTest, Callback

### Community 33 - "BackupSafety"
Cohesion: 0.18
Nodes (5): BackupSafety, Counts, Head, Slot, BackupSafetyTest

### Community 34 - "HomeScreen.kt"
Cohesion: 0.12
Nodes (25): CategoryScreen(), SortToggle(), agoShort(), CategoryRow(), CatSlice, Chip(), CurrencyChips(), DateBox() (+17 more)

### Community 35 - "AppDb"
Cohesion: 0.14
Nodes (3): AppDb, lastCategory(), FullRestoreTest

### Community 36 - "KnRule"
Cohesion: 0.14
Nodes (13): KnTaxon, KnIntegrity, Counts, Issue, Level, ERROR, OK, WARN (+5 more)

### Community 38 - "CustomIcons.kt"
Cohesion: 0.13
Nodes (7): Art, ArtIcon(), CustomIcon(), IconFiles, L, path(), WalletRedMint()

### Community 39 - ".classify"
Cohesion: 0.14
Nodes (3): Classifier, ClassifierTest, KindsTest

### Community 40 - "TripEntity"
Cohesion: 0.14
Nodes (20): dayTitle(), rootMap(), OperationsScreen(), ReceiptTripCard(), tripDates(), TripRow(), TripSheet(), tripStateColor() (+12 more)

### Community 41 - "OperationEntity"
Cohesion: 0.23
Nodes (4): OperationEntity, OpConvert, Preview, OpConvertTest

### Community 43 - "StatusScreen (модуль)"
Cohesion: 0.15
Nodes (12): ago(), Group(), KnowledgeBlock(), Line(), Lvl, BAD, OK, WARN (+4 more)

### Community 44 - "AccountEntity"
Cohesion: 0.14
Nodes (9): AccountEntity, ReceiptEntity, ReceiptStatus, RecurringEntity, TransferEntity, balances(), Input, Store (+1 more)

### Community 45 - ".add"
Cohesion: 0.16
Nodes (5): ReceiptImage, Added, Duplicate, Ok, Similar

### Community 46 - ".afterSave"
Cohesion: 0.16
Nodes (13): KnRule, RuleScope, Learning, Decision, ProductChoice, Report, RuleEngine, Decision (+5 more)

### Community 47 - ".of"
Cohesion: 0.35
Nodes (4): DeletePreview, Effect, Info, DeleteConfirmTest

### Community 48 - "AppRoot"
Cohesion: 0.10
Nodes (21): AccountKind, AccountScreen(), MiniStat(), isCustomIcon(), Choice(), DeleteAccountFlow(), DeletedAccountsDialog(), restoreAccount() (+13 more)

### Community 49 - "BackdropTest"
Cohesion: 0.21
Nodes (3): Bg, C, BackdropTest

### Community 50 - "ManualPurchaseScreen"
Cohesion: 0.14
Nodes (9): newId(), ManualPurchase, Line, Match, Plan, Result, Error, Saved (+1 more)

### Community 52 - "Boards (модуль)"
Cohesion: 0.09
Nodes (21): Area, ChartSpec, NumFmt, St, BOLD, CARD, CARD_LABEL, CARD_SUB (+13 more)

### Community 53 - "SavedReceipt"
Cohesion: 0.21
Nodes (5): ReceiptSaver, AddPlan, DeletePlan, RemovePlan, SavedReceipt()

### Community 55 - ".norm"
Cohesion: 0.18
Nodes (8): KnText, Measures, ProductMatcher, Match, Ambiguous, Known, New, Query

### Community 56 - "SmartClassification171Test.kt"
Cohesion: 0.05
Nodes (14): Currency, ReceiptMath, Check, Doc, ItemMoney, Option, Status, AMBIGUOUS (+6 more)

### Community 57 - "AccountMatch (модуль)"
Cohesion: 0.25
Nodes (3): AccountMatch, Hit, AuditTest

### Community 58 - "CollectionScreenTest (модуль)"
Cohesion: 0.15
Nodes (3): CollectionData, loadCollection(), CollectionScreenTest

### Community 59 - "ReceiptAi"
Cohesion: 0.10
Nodes (13): ReceiptAi, AiException, Fail, BAD_KEY, BAD_RESPONSE, MODEL, NETWORK, OVERLOADED (+5 more)

### Community 60 - "PriceIntel"
Cohesion: 0.17
Nodes (14): PriceIntel, Assortment, Check, Delta, Dir, DOWN, SAME, UP (+6 more)

### Community 61 - "DesignPolishTest (модуль)"
Cohesion: 0.28
Nodes (3): balanceSteps(), BalStep, DesignPolishTest

### Community 64 - "AppIcons"
Cohesion: 0.09
Nodes (9): SecretStore, State, ENCRYPTED, NONE, PLAIN_FALLBACK, UNREADABLE, AppIcons, Variant (+1 more)

### Community 65 - "HomeScreen.kt"
Cohesion: 0.06
Nodes (3): BarHint, SaveBanner(), SummaryRow()

### Community 70 - "LogicTest.kt"
Cohesion: 0.13
Nodes (12): Retention, calc(), evalExpr(), ImportScreen(), InfoCard(), BudgetTest, CalcTest, CandlesTest (+4 more)

### Community 71 - "BudgetEntity"
Cohesion: 0.12
Nodes (6): BaseCurrency, RateBook, BudgetEntity, RateEntity, budgetMonths(), Rates

### Community 72 - "Integrity (модуль)"
Cohesion: 0.17
Nodes (8): Integrity, Issue, Level, ERROR, INFO, OK, WARN, Money

### Community 73 - "Logic.kt"
Cohesion: 0.18
Nodes (9): Analytics, Delta, Merchant, Summary, DateRange, AnalyticsScreen(), Card(), Stat() (+1 more)

### Community 75 - "MerchantTypes"
Cohesion: 0.16
Nodes (13): MerchantTypes, Ctx, CLOTHING, COSMETICS, ELECTRONICS, FOOD_SERVICE, GROCERY, OTHER (+5 more)

### Community 77 - "IconStudio"
Cohesion: 0.24
Nodes (5): StudioPrefs, IconStudio(), isCustom(), PreviewPlaces(), readableColor()

### Community 78 - ".resolve"
Cohesion: 0.15
Nodes (11): MerchantName, Status, AMBIGUOUS, CONFIRM, DAMAGED, KNOWN, MISSING, RECOGNIZED (+3 more)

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
Cohesion: 0.13
Nodes (21): clean(), Currency, CustomPeriod, money(), moneyRaw(), moneyShort(), signedMoney(), symbol() (+13 more)

### Community 88 - "release-candidate.yml (модуль)"
Cohesion: 0.13
Nodes (14): concurrency, cancel-in-progress, group, ref, jobs, name, on, workflow_dispatch (+6 more)

### Community 89 - "TripRules"
Cohesion: 0.18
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

### Community 97 - "ScanScreen.kt"
Cohesion: 0.15
Nodes (8): GoogleScreen(), Info(), PreviewBlock(), chooseMath(), rekey(), save(), tripOfItem(), itemKey()

### Community 98 - "TxType"
Cohesion: 0.14
Nodes (16): Parsed, TxKind, CASHBACK, FEE, PLAIN, REFUND, WITHDRAWAL, TxType (+8 more)

### Community 99 - "ReceiptItem"
Cohesion: 0.13
Nodes (11): ReceiptItem, build(), Line, mixedTrips(), Mode, CATEGORIES, ITEMS, ONE (+3 more)

### Community 100 - "SmartReview.kt"
Cohesion: 0.27
Nodes (11): AnswerRow(), BulkCard(), CheckNewSheet(), ItemDetails(), MathCard(), ProposalCard(), ProposalStyle, ScopeSheet() (+3 more)

### Community 101 - "assertnull"
Cohesion: 0.30
Nodes (3): Day, Line, DailyTest

### Community 105 - "ReceiptDupScreen"
Cohesion: 0.16
Nodes (8): DupDecisions, ReceiptDup, Level, LIKELY, POSSIBLE, Match, Pair2, ReceiptDupScreen()

### Community 108 - "release-candidate.yml (модуль)"
Cohesion: 0.20
Nodes (10): GH_TOKEN, rc, environment, runs-on, steps, timeout-minutes, env, name (+2 more)

### Community 109 - "rollback.yml (модуль)"
Cohesion: 0.20
Nodes (10): default, description, type, dry_run, to, on, workflow_dispatch, description (+2 more)

### Community 110 - "CollectionList"
Cohesion: 0.34
Nodes (13): ColChip(), CollectionError(), CollectionList(), CollectionScreen(), day(), deltaColor(), fmtQty(), Head() (+5 more)

### Community 111 - "TravelStage3Test.kt"
Cohesion: 0.20
Nodes (3): isoOfFlag(), zonesOf(), TravelStage3Test

### Community 112 - "KnowledgeBackup"
Cohesion: 0.27
Nodes (5): KnowledgeBackup, Check, Entry, Manifest, Report

### Community 114 - "release-candidate.yml (модуль)"
Cohesion: 0.22
Nodes (9): with, cache-read-only, distribution, fetch-depth, java-version, name, path, ref (+1 more)

### Community 115 - "MerchantPicker"
Cohesion: 0.19
Nodes (12): MerchantDirectory, Entry, Source, BANK, HISTORY, KNOWN, ZeniSheet(), MerchantCard() (+4 more)

### Community 117 - "IconLibrary"
Cohesion: 0.29
Nodes (3): IconLibrary, Group, Item

### Community 119 - "Status"
Cohesion: 0.25
Nodes (8): Status, DOWN, FIRST_IN_STORE, NEW_PRODUCT, NO_PRICE, SAME, UNKNOWN_PRODUCT, UP

### Community 120 - "CategoryEntity"
Cohesion: 0.21
Nodes (4): CategoryEntity, Special, TagsToSubs, feeCategory()

### Community 121 - "Recurring"
Cohesion: 0.29
Nodes (5): Recurring, Suggestion, DueRecurringBanner(), RecurringDialog(), RecurringScreen()

### Community 125 - "BankFxTest"
Cohesion: 0.18
Nodes (3): Fx, Info, BankFxTest

### Community 126 - "ZeniActivity.kt"
Cohesion: 0.05
Nodes (10): Seed, SyncWorker, MonetaApp, Observer, Prefs, hasPushAccess(), isTab(), Tab (+2 more)

### Community 127 - "ScanScreen (модуль)"
Cohesion: 0.33
Nodes (6): RFilter, ALL, ARCHIVE, ERR, REVIEW, WORK

### Community 129 - "PushTest.kt"
Cohesion: 0.19
Nodes (4): OpType, Source, ReceiptBankMatch, PushTest

### Community 134 - "PushLogCardScreen"
Cohesion: 0.22
Nodes (10): PushStatus, Compare(), Field(), kindLabel(), LogRow(), PushLogCardScreen(), PushLogLink(), PushLogScreen() (+2 more)

### Community 139 - "BudgetCard"
Cohesion: 0.43
Nodes (5): BudgetBar(), BudgetCard(), budgetColor(), BudgetDialog(), BudgetsScreen()

### Community 140 - "ColorEditor"
Cohesion: 0.23
Nodes (9): Hsl, Hsv, BasicHex(), color(), ColorEditor(), IconStyleSettings(), Seg(), Swatches() (+1 more)

### Community 142 - "Backdrop"
Cohesion: 0.23
Nodes (3): Backdrop, Cfg, Layout

### Community 143 - "AppearanceScreen"
Cohesion: 0.27
Nodes (11): AppearanceScreen(), BackdropSection(), HeaderArtCard(), Mini(), Preview(), Section(), Segmented(), ThemeCard() (+3 more)

### Community 147 - "SubMode"
Cohesion: 0.25
Nodes (6): SubMode, ASK, MERCHANT, NONE, RULES, TYPE

### Community 149 - "Result"
Cohesion: 0.18
Nodes (11): CategoryStatus, CONFIRM, KNOWN, PROPOSED, ProductStatus, AMBIGUOUS, KNOWN, NEW (+3 more)

### Community 150 - "MerchantRuleEntity"
Cohesion: 0.10
Nodes (7): Backup, Content, MerchantRuleEntity, Importer, OldLinks, RuleIssues, Issue

### Community 151 - "Basis"
Cohesion: 0.20
Nodes (10): Basis, GEMINI, GROUP, HISTORY, MANUAL, MERCHANT, NONE, RULE (+2 more)

### Community 153 - ".resolve"
Cohesion: 0.21
Nodes (4): Knowledge, MerchantIdentity, Candidate, Resolution

### Community 154 - "NewTripDialog"
Cohesion: 0.33
Nodes (4): Country, NewTripDialog(), pickDay(), TripDatesDialog()

### Community 157 - "LookIcon"
Cohesion: 0.47
Nodes (7): argb(), autoGlyph(), backdropOf(), effShape(), effStyle(), LookIcon(), shownGlyph()

### Community 158 - "ManualPurchaseScreen"
Cohesion: 0.43
Nodes (7): BackHandlerCompat(), ItemRow(), ManualPurchaseScreen(), num(), Pick, plain(), valid()

### Community 162 - "groupVote"
Cohesion: 0.60
Nodes (5): GroupVote, groupVote(), Agree, Conflict, None

## Knowledge Gaps
- **162 isolated node(s):** `Auto`, `Picked`, `None`, `New`, `AlreadySaved` (+157 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 522 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **57 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `CategoryEntity` connect `CategoryEntity` to `startOfDay`, `PushTest.kt`, `База Room и журнал пушей`, `QuickSaveTest`, `Строки таблицы и счета`, `.process`, `SmartClassifier.kt`, `MerchantSelectorTest`, `.cards`, `WrappedPeriodsTest`, `Pro-листы таблицы`, `AddScreen`, `MerchantRuleEntity`, `Result`, `Коллекция товаров`, `IconStudioTest`, `Доски (Boards)`, `.handle`, `asserttrue`, `PurposeDailyTest.kt`, `Приёмка и сохранение чеков`, `MerchantIdentity.kt`, `groupVote`, `AppDb`, `KnRule`, `HomeScreen.kt`, `TripEntity`, `OperationEntity`, `ContextClassificationTest (модуль)`, `AccountEntity`, `.of`, `AppRoot`, `ManualPurchaseScreen`, `ThailandBankTest (модуль)`, `TravelReceiptTest (модуль)`, `SmartClassification171Test.kt`, `BankSafetyTest (модуль)`, `ProgressWrappedTest`, `FullRestoreTest.kt`, `LogicTest.kt`, `BudgetEntity`, `Integrity (модуль)`, `Logic.kt`, `money`, `Block5Test`, `TripRules`, `SmartReview.kt`, `assertnull`, `Purpose`, `.itemsToJson`, `TravelStage3Test.kt`?**
  _High betweenness centrality (0.098) - this node is a cross-community bridge._
- **Are the 28 inferred relationships involving `OperationEntity` (e.g. with `.apply()` and `.r167_addItem_toBankLinkedReceipt_doesNotIncreaseCharge()`) actually correct?**
  _`OperationEntity` has 28 INFERRED edges - model-reasoned connections that need verification._
- **What connects `Auto`, `Picked`, `None` to the rest of the system?**
  _162 weakly-connected nodes found - possible missing edges._
- **Should `Backdrop.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.14153846153846153 - nodes in this community are weakly interconnected._
- **Why does `AppDb` connect `AppDb` to `База Room и журнал пушей`, `.process`, `TripEntity`, `SmartClassifier.kt`, `.norm`, `MerchantRuleEntity`, `KnowledgeTest`, `Коллекция товаров`, `.resolve`, `KnMerchant`, `.handle`, `MerchantIdentity.kt`, `KnRule`, `OperationEntity`, `AccountEntity`, `.afterSave`, `ReceiptAi`, `BudgetEntity`, `.resolve`, `ReceiptItem`, `MerchantPicker`, `CategoryEntity`, `ZeniActivity.kt`?**
  _High betweenness centrality (0.085) - this node is a cross-community bridge._
- **Are the 31 inferred relationships involving `CategoryEntity` (e.g. with `.run()` and `pull()`) actually correct?**
  _`CategoryEntity` has 31 INFERRED edges - model-reasoned connections that need verification._
- **Should `AppRoot` be split into smaller, more focused modules?**
  _Cohesion score 0.11956521739130435 - nodes in this community are weakly interconnected._