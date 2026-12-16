# Graph Report - notiflog  (2026-12-16)

## Corpus Check
- 191 files · ~256,169 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 31 file(s) not represented in the graph (top: .xml 22, (none) 2, .properties 2)

## Summary
- 3547 nodes · 11222 edges · 154 communities (94 shown, 60 thin omitted)
- Extraction: 94% EXTRACTED · 6% INFERRED · 0% AMBIGUOUS · INFERRED: 700 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `d7e22d38`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- SheetFormat
- startOfDay
- Backdrop.kt
- .restore
- База Room и журнал пушей
- ScanScreen.kt
- ReceiptStuckTest.kt
- .clear
- ImportTest.kt
- SaveFeedback.kt
- Строки таблицы и счета
- Хранилище знаний
- DesignSystem.kt
- .process
- AccountsV9Test.kt
- .of
- CategoryEntity
- .apply
- ProgressWrappedTest
- KnProductAlias
- Pro-листы таблицы
- AddScreen.kt
- KnowledgeTest
- assertfalse
- Коллекция товаров
- ProductSplitTest.kt
- Доски (Boards)
- .handle
- SmartClassification171Test.kt
- ReceiptQueue
- Формат Pro-листов
- Приёмка и сохранение чеков
- BackdropTest.kt
- BackupSafety
- HomeScreen.kt
- AppIconTest.kt
- KnRule
- Репозиторий знаний
- MerchantSelectorTest
- .classify
- ReceiptPlan.kt
- PushLogEntity
- ContextClassificationTest (модуль)
- StatusScreen (модуль)
- MerchantPicker
- .add
- money
- OperationEntity
- CatIcon
- MerchantName
- ManualPurchase
- ThailandBankTest (модуль)
- Boards (модуль)
- TripScreen.kt
- TravelReceiptTest (модуль)
- .norm
- KnTaxon
- AccountMatch (модуль)
- CollectionScreenTest (модуль)
- ReceiptAi
- PriceIntel
- DesignPolishTest (модуль)
- BankSafetyTest (модуль)
- KnJson
- .work
- ScanScreen.kt
- .clear
- ThemesTest.kt
- WrappedPeriodsTest
- GameBlockTest
- LogicTest.kt
- .rate
- Integrity (модуль)
- ManualPurchaseTest.kt
- ReceiptQueue.kt
- MerchantTypes
- BudgetEntity
- FullRestoreTest.kt
- MerchantName
- GoogleSync.kt
- ci.yml (модуль)
- release.yml (модуль)
- release.yml (модуль)
- Progress (модуль)
- PurposeDailyTest.kt
- GoogleAuth.kt
- Block5Test
- Theme (модуль)
- release-candidate.yml (модуль)
- TripRules
- IconStudio.kt
- SmartReview.kt
- ci.yml (модуль)
- KeepAliveService.kt
- rollback.yml (модуль)
- rollback.yml (модуль)
- ManualPurchaseScreen
- TxType
- KnMerchant
- SmartReview.kt
- assertnull
- assertnull
- BackdropTest.kt
- ReceiptEntity
- .items
- MerchantPicker
- release-candidate.yml (модуль)
- rollback.yml (модуль)
- TravelStage3Test.kt
- .onCreate
- assertnotnull
- release-candidate.yml (модуль)
- .matches
- TripPicker.kt
- MonetaApp.kt
- Analysis (модуль)
- Test
- .restore
- .authenticate
- .render
- Group
- ManualPurchaseScreen
- BankFxTest
- ZeniActivity.kt
- ScanScreen (модуль)
- ReceiptDateTest.kt
- jsonobject
- IconFiles
- jsonobject
- ZeniScreens.kt
- money
- State
- AppearanceScreen
- .kn
- IconStudioTest.kt
- SubMode
- TransferEntity
- AppDb
- NewTripDialog
- TableVaultTest
- Daily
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

## Communities (154 total, 60 thin omitted)

### Community 0 - "SheetFormat"
Cohesion: 0.19
Nodes (4): SheetFormat, Pal, SheetDef, SheetInfo

### Community 1 - "startOfDay"
Cohesion: 0.12
Nodes (19): BudgetState, RecurringEntity, range(), startOfDay(), Recurring, Suggestion, ZeniInsights, Insight (+11 more)

### Community 2 - "Backdrop.kt"
Cohesion: 0.12
Nodes (9): Backdrop, backdrop(), Cfg, Layout, BackdropAnchor, backdropList(), backdropRoot(), rememberSegs() (+1 more)

### Community 3 - ".restore"
Cohesion: 0.22
Nodes (10): AppIconImage(), AppIconScreen(), IconCard(), IconPreview(), PreviewMode, HOME, LIST, LOCK (+2 more)

### Community 7 - ".clear"
Cohesion: 0.17
Nodes (19): AchievementCard(), achievementIcon(), CalChip(), cellBg(), DailyScreen(), dayWord(), FinCalendarScreen(), GameSettingsCard() (+11 more)

### Community 8 - "ImportTest.kt"
Cohesion: 0.07
Nodes (9): Export, ImpOp, ImportParser, ImportResult, ImpTransfer, ParsedImport, XlsxReader, ImportTest (+1 more)

### Community 9 - "SaveFeedback.kt"
Cohesion: 0.11
Nodes (6): SaveSummary, Lines, SaveBanner(), SaveFeedback, Event, SummaryRow()

### Community 10 - "Строки таблицы и счета"
Cohesion: 0.06
Nodes (7): Preview, SheetRows, CatStats, TripSheet, AccountsV9Test, Callback, GoogleTest

### Community 12 - "DesignSystem.kt"
Cohesion: 0.13
Nodes (14): clean(), fabVisible(), Haptic, Motion, pressable(), Z, ZC, ZeniAmount() (+6 more)

### Community 13 - ".process"
Cohesion: 0.09
Nodes (13): OpType, PushItemEntity, Source, Parsed, PushProcessor, Reparsed, Trace, TripChoice (+5 more)

### Community 15 - ".of"
Cohesion: 0.17
Nodes (10): TripEntity, TripStats, Summary, TripStatus, State, ACTIVE, FINISHED, PLANNED (+2 more)

### Community 16 - "CategoryEntity"
Cohesion: 0.08
Nodes (46): CategoryEntity, Basis, GEMINI, GROUP, HISTORY, MANUAL, MERCHANT, NONE (+38 more)

### Community 17 - ".apply"
Cohesion: 0.14
Nodes (16): baseAmount(), create(), email(), ensureLayout(), ensureSpreadsheet(), info(), read(), Result (+8 more)

### Community 18 - "ProgressWrappedTest"
Cohesion: 0.05
Nodes (18): Purpose, Wrapped, Card, Period, Span, ALL, DAY, MONTH (+10 more)

### Community 19 - "KnProductAlias"
Cohesion: 0.16
Nodes (10): KnMerchantAlias, KnProductAlias, KnStatus, KnIntegrity, Counts, Issue, Level, ERROR (+2 more)

### Community 20 - "Pro-листы таблицы"
Cohesion: 0.09
Nodes (11): Pro, Calc, Group, AVAILABLE, CRYPTO, DEBT, INVEST, OTHER (+3 more)

### Community 21 - "AddScreen.kt"
Cohesion: 0.14
Nodes (20): fullName(), orderByUsage(), AddScreen(), BasicField(), CalculatorDialog(), CatCell(), CategoryPicker(), DateChip() (+12 more)

### Community 22 - "KnowledgeTest"
Cohesion: 0.08
Nodes (7): ControlTotals, MigrationGuard, Gen, Report, KnowledgeTest, Callback, Callback

### Community 24 - "Коллекция товаров"
Cohesion: 0.18
Nodes (11): KnProduct, ZeniCollection, Price, ProductCard, ProductRow, Stats, StoreCard, StoreCmp (+3 more)

### Community 25 - "ProductSplitTest.kt"
Cohesion: 0.24
Nodes (3): ProductSplit, Result, ProductSplitTest

### Community 26 - "Доски (Boards)"
Cohesion: 0.15
Nodes (7): Area, Board, Boards, Input, ChartSpec, NumFmt, Styled

### Community 28 - "SmartClassification171Test.kt"
Cohesion: 0.25
Nodes (3): Doc, ItemMoney, SmartClassification171Test

### Community 31 - "Приёмка и сохранение чеков"
Cohesion: 0.17
Nodes (5): Outcome, AlreadySaved, Error, Saved, AcceptanceTest

### Community 33 - "BackupSafety"
Cohesion: 0.18
Nodes (5): BackupSafety, Counts, Head, Slot, BackupSafetyTest

### Community 34 - "HomeScreen.kt"
Cohesion: 0.12
Nodes (26): CategoryScreen(), SortToggle(), agoShort(), CategoryRow(), CatSlice, Chip(), CurrencyChips(), DateBox() (+18 more)

### Community 36 - "KnRule"
Cohesion: 0.21
Nodes (6): KnTaxon, Taxonomy, AddResult, Added, Duplicate, Invalid

### Community 38 - "MerchantSelectorTest"
Cohesion: 0.08
Nodes (9): Art, ArtIcon(), CustomIcon(), IconFiles, L, path(), WalletRedMint(), chooseMath() (+1 more)

### Community 39 - ".classify"
Cohesion: 0.14
Nodes (3): Classifier, ClassifierTest, KindsTest

### Community 40 - "ReceiptPlan.kt"
Cohesion: 0.15
Nodes (18): rootMap(), ReceiptTripCard(), tripDates(), TripRow(), TripSheet(), tripStateColor(), tripTitle(), ActionRow() (+10 more)

### Community 41 - "PushLogEntity"
Cohesion: 0.10
Nodes (7): OpConvert, Preview, PushLinkEntity, PushLogEntity, TransferRouteEntity, shownStatus(), OpConvertTest

### Community 43 - "StatusScreen (модуль)"
Cohesion: 0.14
Nodes (13): ago(), Group(), KnowledgeBlock(), Line(), Lvl, BAD, OK, WARN (+5 more)

### Community 44 - "MerchantPicker"
Cohesion: 0.26
Nodes (9): MerchantDirectory, Entry, Source, BANK, HISTORY, KNOWN, MerchantPick, MerchantPicker() (+1 more)

### Community 45 - ".add"
Cohesion: 0.15
Nodes (5): ReceiptImage, Added, Duplicate, Ok, Similar

### Community 46 - "money"
Cohesion: 0.17
Nodes (12): KnRule, RuleScope, Learning, Decision, ProductChoice, Report, RuleEngine, Decision (+4 more)

### Community 47 - "OperationEntity"
Cohesion: 0.31
Nodes (4): DeletePreview, Effect, Info, DeleteConfirmTest

### Community 48 - "CatIcon"
Cohesion: 0.15
Nodes (17): AccountKind, rememberBackdropAnchor(), isCustomIcon(), DeletedAccountsDialog(), restoreAccount(), CatIcon(), AccountDialog(), AccountGroups (+9 more)

### Community 50 - "ManualPurchase"
Cohesion: 0.13
Nodes (9): newId(), ManualPurchase, Line, Match, Plan, Result, Error, Saved (+1 more)

### Community 52 - "Boards (модуль)"
Cohesion: 0.12
Nodes (17): St, BOLD, CARD, CARD_LABEL, CARD_SUB, CARD_VALUE, HEAD, HEAD_R (+9 more)

### Community 53 - "TripScreen.kt"
Cohesion: 0.27
Nodes (6): OperationEntity, ReceiptSaver, AddPlan, DeletePlan, Draft, RemovePlan

### Community 55 - ".norm"
Cohesion: 0.11
Nodes (14): KnText, Measures, MerchantMatcher, Match, Ambiguous, Known, New, Query (+6 more)

### Community 57 - "AccountMatch (модуль)"
Cohesion: 0.16
Nodes (9): AccountEntity, AccountMatch, Hit, PushRouting, Decision, Op, Review, Transfer (+1 more)

### Community 58 - "CollectionScreenTest (модуль)"
Cohesion: 0.12
Nodes (10): ColChip(), CollectionData, CollectionError(), CollectionList(), CollectionScreen(), Head(), KV(), loadCollection() (+2 more)

### Community 59 - "ReceiptAi"
Cohesion: 0.14
Nodes (13): ReceiptAi, AiException, Fail, BAD_KEY, BAD_RESPONSE, MODEL, NETWORK, OVERLOADED (+5 more)

### Community 60 - "PriceIntel"
Cohesion: 0.14
Nodes (19): PriceIntel, Assortment, Check, Delta, Dir, DOWN, SAME, UP (+11 more)

### Community 61 - "DesignPolishTest (модуль)"
Cohesion: 0.31
Nodes (3): balanceSteps(), BalStep, DesignPolishTest

### Community 64 - ".work"
Cohesion: 0.09
Nodes (9): SecretStore, State, ENCRYPTED, NONE, PLAIN_FALLBACK, UNREADABLE, AppIcons, Variant (+1 more)

### Community 67 - "ThemesTest.kt"
Cohesion: 0.18
Nodes (3): Appearance, themeIdOf(), ThemesTest

### Community 68 - "WrappedPeriodsTest"
Cohesion: 0.17
Nodes (3): rateText(), feeKey(), BankTransferTest

### Community 70 - "LogicTest.kt"
Cohesion: 0.12
Nodes (12): balances(), calc(), evalExpr(), ImportScreen(), InfoCard(), BudgetTest, CalcTest, CandlesTest (+4 more)

### Community 72 - "Integrity (модуль)"
Cohesion: 0.17
Nodes (8): Integrity, Issue, Level, ERROR, INFO, OK, WARN, Money

### Community 73 - "ManualPurchaseTest.kt"
Cohesion: 0.18
Nodes (9): Analytics, Delta, Merchant, Summary, DateRange, AnalyticsScreen(), Card(), Stat() (+1 more)

### Community 75 - "MerchantTypes"
Cohesion: 0.14
Nodes (15): MerchantTypes, Ctx, CLOTHING, COSMETICS, ELECTRONICS, FOOD_SERVICE, GROCERY, OTHER (+7 more)

### Community 76 - "BudgetEntity"
Cohesion: 0.20
Nodes (6): Budgets, BudgetEntity, RateEntity, moneyRaw(), budgetMonths(), QuickSaveTest

### Community 77 - "FullRestoreTest.kt"
Cohesion: 0.06
Nodes (28): Contrast, Hsl, Hsv, IconLook, IconLibrary, Group, Item, StudioPrefs (+20 more)

### Community 78 - "MerchantName"
Cohesion: 0.12
Nodes (12): MerchantName, Status, AMBIGUOUS, CONFIRM, DAMAGED, KNOWN, MISSING, RECOGNIZED (+4 more)

### Community 79 - "GoogleSync.kt"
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

### Community 84 - "PurposeDailyTest.kt"
Cohesion: 0.14
Nodes (11): Currency, CustomPeriod, isExpression(), moneyShort(), Privacy, symbol(), BudgetBar(), BudgetCard() (+3 more)

### Community 88 - "release-candidate.yml (модуль)"
Cohesion: 0.13
Nodes (14): concurrency, cancel-in-progress, group, ref, jobs, name, on, workflow_dispatch (+6 more)

### Community 89 - "TripRules"
Cohesion: 0.15
Nodes (7): TripRules, Exclusions, Mode, AUTO, MANUAL, SMART, Suggestion

### Community 91 - "SmartReview.kt"
Cohesion: 0.12
Nodes (17): Candle, Candles, RateBook, PeriodType, DAY, MONTH, PERIOD, WEEK (+9 more)

### Community 92 - "ci.yml (модуль)"
Cohesion: 0.14
Nodes (14): jobs, tests, if, name, run, uses, with, runs-on (+6 more)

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

### Community 99 - "KnMerchant"
Cohesion: 0.29
Nodes (8): build(), Line, mixedTrips(), Mode, CATEGORIES, ITEMS, ONE, plain()

### Community 100 - "SmartReview.kt"
Cohesion: 0.25
Nodes (14): ZeniButton(), ZeniSheet(), AnswerRow(), BulkCard(), CheckNewSheet(), ItemDetails(), MathCard(), ProposalCard() (+6 more)

### Community 105 - "ReceiptEntity"
Cohesion: 0.15
Nodes (10): DupDecisions, ReceiptEntity, ReceiptStatus, ReceiptDup, Level, LIKELY, POSSIBLE, Match (+2 more)

### Community 106 - ".items"
Cohesion: 0.17
Nodes (6): ReceiptTables, ReceiptItem, save(), tripOfItem(), itemKey(), ReceiptsFromSheetTest

### Community 107 - "MerchantPicker"
Cohesion: 0.12
Nodes (6): SyncWorker, Observer, GoogleScreen(), Info(), PreviewBlock(), ZeniActivity

### Community 108 - "release-candidate.yml (модуль)"
Cohesion: 0.20
Nodes (10): GH_TOKEN, rc, environment, runs-on, steps, timeout-minutes, env, name (+2 more)

### Community 109 - "rollback.yml (модуль)"
Cohesion: 0.20
Nodes (10): default, description, type, dry_run, to, on, workflow_dispatch, description (+2 more)

### Community 111 - "TravelStage3Test.kt"
Cohesion: 0.23
Nodes (3): isoOfFlag(), zonesOf(), TravelStage3Test

### Community 112 - ".onCreate"
Cohesion: 0.33
Nodes (5): KnowledgeBackup, Check, Entry, Manifest, Report

### Community 113 - "assertnotnull"
Cohesion: 0.15
Nodes (4): HeaderArtCard(), HeaderArt, Art, HeaderArtTest

### Community 114 - "release-candidate.yml (модуль)"
Cohesion: 0.22
Nodes (9): with, cache-read-only, distribution, fetch-depth, java-version, name, path, ref (+1 more)

### Community 119 - "Test"
Cohesion: 0.25
Nodes (8): Status, DOWN, FIRST_IN_STORE, NEW_PRODUCT, NO_PRICE, SAME, UNKNOWN_PRODUCT, UP

### Community 120 - ".restore"
Cohesion: 0.09
Nodes (7): Backup, Content, Special, TagsToSubs, pull(), push(), feeCategory()

### Community 125 - "BankFxTest"
Cohesion: 0.18
Nodes (3): Fx, Info, BankFxTest

### Community 126 - "ZeniActivity.kt"
Cohesion: 0.10
Nodes (9): Seed, InsightsScreen(), checkUpdate(), AppRoot(), isTab(), LockScreen(), OnboardingScreen(), SplashOverlay() (+1 more)

### Community 127 - "ScanScreen (модуль)"
Cohesion: 0.33
Nodes (6): RFilter, ALL, ARCHIVE, ERR, REVIEW, WORK

### Community 134 - "IconFiles"
Cohesion: 0.22
Nodes (10): PushStatus, Compare(), Field(), kindLabel(), LogRow(), PushLogCardScreen(), PushLogLink(), PushLogScreen() (+2 more)

### Community 138 - "ZeniScreens.kt"
Cohesion: 0.07
Nodes (5): Choice(), DeleteAccountFlow(), SwipeToConfirm(), Warn(), SliderRow()

### Community 140 - "money"
Cohesion: 0.11
Nodes (29): dayTitle(), money(), signedMoney(), AccountScreen(), BalanceSpark(), dayLabel(), MiniStat(), Keypad() (+21 more)

### Community 143 - "AppearanceScreen"
Cohesion: 0.27
Nodes (9): AppearanceScreen(), BackdropSection(), Mini(), Preview(), Section(), Segmented(), ThemeCard(), SaveSound (+1 more)

### Community 144 - ".kn"
Cohesion: 0.15
Nodes (5): MerchantIdentity, Candidate, Resolution, ReceiptMerchant, MerchantSelectorTest

### Community 147 - "SubMode"
Cohesion: 0.25
Nodes (6): SubMode, ASK, MERCHANT, NONE, RULES, TYPE

### Community 150 - "TransferEntity"
Cohesion: 0.16
Nodes (7): MerchantRuleEntity, SourceRuleEntity, TransferEntity, Importer, OldLinks, RuleIssues, Issue

### Community 154 - "NewTripDialog"
Cohesion: 0.33
Nodes (4): Country, NewTripDialog(), pickDay(), TripDatesDialog()

### Community 159 - "Daily"
Cohesion: 0.13
Nodes (15): Daily, Cell, Day, Line, Mode, ACTIVITY, INCOME, OPS (+7 more)

## Knowledge Gaps
- **162 isolated node(s):** `Auto`, `Picked`, `None`, `AlreadySaved`, `Error` (+157 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 522 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **60 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `AppDb` connect `AppDb` to `startOfDay`, `ScanScreen.kt`, `jsonobject`, `Хранилище знаний`, `.process`, `.of`, `CategoryEntity`, `.kn`, `KnProductAlias`, `TransferEntity`, `KnowledgeTest`, `Коллекция товаров`, `ProductSplitTest.kt`, `AppIconTest.kt`, `KnRule`, `Репозиторий знаний`, `PushLogEntity`, `ContextClassificationTest (модуль)`, `MerchantPicker`, `money`, `TripScreen.kt`, `AccountMatch (модуль)`, `BudgetEntity`, `MerchantName`, `ReceiptEntity`, `MonetaApp.kt`?**
  _High betweenness centrality (0.108) - this node is a cross-community bridge._
- **Are the 28 inferred relationships involving `OperationEntity` (e.g. with `.apply()` and `.r167_addItem_toBankLinkedReceipt_doesNotIncreaseCharge()`) actually correct?**
  _`OperationEntity` has 28 INFERRED edges - model-reasoned connections that need verification._
- **What connects `Auto`, `Picked`, `None` to the rest of the system?**
  _162 weakly-connected nodes found - possible missing edges._
- **Should `startOfDay` be split into smaller, more focused modules?**
  _Cohesion score 0.125 - nodes in this community are weakly interconnected._
- **Why does `CategoryEntity` connect `CategoryEntity` to `startOfDay`, `База Room и журнал пушей`, `ImportTest.kt`, `jsonobject`, `Строки таблицы и счета`, `money`, `.process`, `.of`, `.kn`, `ProgressWrappedTest`, `KnProductAlias`, `Pro-листы таблицы`, `AddScreen.kt`, `TransferEntity`, `assertfalse`, `Коллекция товаров`, `AppDb`, `Доски (Boards)`, `.handle`, `Daily`, `BackdropTest.kt`, `Приёмка и сохранение чеков`, `HomeScreen.kt`, `AppIconTest.kt`, `ReceiptPlan.kt`, `PushLogEntity`, `ContextClassificationTest (модуль)`, `OperationEntity`, `ManualPurchase`, `ThailandBankTest (модуль)`, `TravelReceiptTest (модуль)`, `KnTaxon`, `BankSafetyTest (модуль)`, `WrappedPeriodsTest`, `GameBlockTest`, `LogicTest.kt`, `Integrity (модуль)`, `ManualPurchaseTest.kt`, `BudgetEntity`, `FullRestoreTest.kt`, `MerchantName`, `Progress (модуль)`, `Block5Test`, `TripRules`, `SmartReview.kt`, `assertnull`, `ReceiptEntity`, `.items`, `TravelStage3Test.kt`, `.restore`?**
  _High betweenness centrality (0.087) - this node is a cross-community bridge._
- **Are the 31 inferred relationships involving `CategoryEntity` (e.g. with `.run()` and `pull()`) actually correct?**
  _`CategoryEntity` has 31 INFERRED edges - model-reasoned connections that need verification._
- **Should `Backdrop.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.11827956989247312 - nodes in this community are weakly interconnected._