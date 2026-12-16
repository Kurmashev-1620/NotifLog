# Graph Report - notiflog  (2026-12-16)

## Corpus Check
- 188 files · ~254,246 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 31 file(s) not represented in the graph (top: .xml 22, (none) 2, .properties 2)

## Summary
- 3511 nodes · 11083 edges · 158 communities (95 shown, 63 thin omitted)
- Extraction: 94% EXTRACTED · 6% INFERRED · 0% AMBIGUOUS · INFERRED: 697 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `b4a47928`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- SheetFormat
- startOfDay
- Backdrop.kt
- HomeScreen.kt
- База Room и журнал пушей
- AddScreen.kt
- ReceiptStuckTest.kt
- Daily
- ImportTest.kt
- QuickSaveTest
- Строки таблицы и счета
- Хранилище знаний
- DesignSystem.kt
- PushProcessor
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
- .afterOpen
- BackupSafety
- HomeScreen.kt
- SecretStore
- KnRule
- Репозиторий знаний
- CustomIcons.kt
- .classify
- TripEntity
- OpConvert (модуль)
- ContextClassificationTest (модуль)
- StatusScreen (модуль)
- CategoryEntity
- .add
- .restore
- .of
- CatIcon
- BackdropTest
- ManualPurchaseScreen
- ThailandBankTest (модуль)
- Boards (модуль)
- AttachOps
- TravelReceiptTest (модуль)
- SmartClassificationTest (модуль)
- ReceiptMath
- AccountMatch (модуль)
- CollectionScreenTest (модуль)
- ReceiptAi
- PriceIntel
- DesignPolishTest (модуль)
- BankSafetyTest (модуль)
- SmartReview.kt
- AppIcons
- ZCard
- RestoreIssues
- ThemesTest.kt
- assertfalse
- FullRestoreTest.kt
- LogicTest.kt
- Rates (модуль)
- Integrity (модуль)
- Logic.kt
- ReceiptQueue.kt
- MerchantTypes
- SavedReceipt
- RecognitionLog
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
- Logic.kt
- assertnull
- KnowledgeBackup (модуль)
- PushListener.kt
- ReceiptDupScreen
- .itemsToJson
- money
- release-candidate.yml (модуль)
- rollback.yml (модуль)
- Mode
- TravelStage3Test.kt
- KnJson
- .load
- release-candidate.yml (модуль)
- BankFxTest.kt
- PriceDiscountTest
- ZeniScreens.kt
- Analysis (модуль)
- .add
- Recurring
- MonetaWidget.kt
- Group
- assertequals
- BankFxTest
- ZeniActivity.kt
- ScanScreen (модуль)
- ReceiptDateTest.kt
- ManualPurchaseTest.kt
- Test
- .cards
- Basis
- IconStudio.kt
- IconLook
- backdrop_slices.py
- TableVaultTest
- AppearanceScreen
- AppDb
- PurposeDailyTest.kt
- SubMode
- SheetFormat.kt
- AppIconTest.kt
- GoogleApiException
- Fail
- AppDb
- .work
- .k
- groupVote
- Result
- Callback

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
- `CollectionList()` --calls--> `rememberBackdropAnchor()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/CollectionScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/Backdrop.kt
- `HomeScreen()` --calls--> `rememberBackdropAnchor()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/HomeScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/Backdrop.kt
- `AccountsScreen()` --calls--> `rememberBackdropAnchor()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/OtherScreens.kt → moneta/src/main/java/com/kurmashev/moneta/ui/Backdrop.kt
- `MoreScreen()` --calls--> `rememberBackdropAnchor()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/OtherScreens.kt → moneta/src/main/java/com/kurmashev/moneta/ui/Backdrop.kt

## Import Cycles
- None detected.

## Communities (158 total, 63 thin omitted)

### Community 0 - "SheetFormat"
Cohesion: 0.23
Nodes (3): SheetFormat, Pal, SheetDef

### Community 1 - "startOfDay"
Cohesion: 0.10
Nodes (15): BudgetState, BudgetWatcher, range(), startOfDay(), ZeniInsights, Insight, Kind, AVG_PURCHASE (+7 more)

### Community 2 - "Backdrop.kt"
Cohesion: 0.15
Nodes (8): backdrop(), BackdropAnchor, backdropList(), backdropRoot(), rememberBackdropAnchor(), rememberSegs(), rootPage(), Segs

### Community 3 - "HomeScreen.kt"
Cohesion: 0.06
Nodes (5): Settings, SparkMode, BarHint, SaveBanner(), SummaryRow()

### Community 4 - "База Room и журнал пушей"
Cohesion: 0.05
Nodes (7): MonetaDao, CatUsage, PushLinkEntity, PushLogEntity, TransferRouteEntity, Special, shownStatus()

### Community 7 - "Daily"
Cohesion: 0.26
Nodes (4): Daily, Day, Line, DailyScreen()

### Community 8 - "ImportTest.kt"
Cohesion: 0.08
Nodes (9): Export, ImpOp, ImportParser, ImportResult, ImpTransfer, ParsedImport, XlsxReader, ImportTest (+1 more)

### Community 9 - "QuickSaveTest"
Cohesion: 0.12
Nodes (8): QuickInput, Template, SaveSummary, Lines, SaveFeedback, Event, SaveSound, QuickSaveTest

### Community 10 - "Строки таблицы и счета"
Cohesion: 0.12
Nodes (5): push(), SheetRows, CatStats, TripSheet, GoogleTest

### Community 12 - "DesignSystem.kt"
Cohesion: 0.10
Nodes (24): clean(), signedMoney(), AccountScreen(), BalanceSpark(), dayLabel(), MiniStat(), AppIconScreen(), fabVisible() (+16 more)

### Community 13 - "PushProcessor"
Cohesion: 0.09
Nodes (10): OpType, Source, Parsed, PushProcessor, Reparsed, Trace, TripChoice, Auto (+2 more)

### Community 15 - "TripEntity"
Cohesion: 0.16
Nodes (10): TripEntity, TripStats, Summary, TripStatus, State, ACTIVE, FINISHED, PLANNED (+2 more)

### Community 16 - "SmartClassifier.kt"
Cohesion: 0.21
Nodes (20): classify(), compatible(), contextCategory(), d(), Hint, hintFor(), hints(), MerchantHint (+12 more)

### Community 20 - "Pro-листы таблицы"
Cohesion: 0.12
Nodes (4): Budgets, Pro, Calc, ProSheetsTest

### Community 21 - "AddScreen"
Cohesion: 0.14
Nodes (20): fullName(), orderByUsage(), AddScreen(), BasicField(), CalculatorDialog(), CatCell(), CategoryPicker(), DateChip() (+12 more)

### Community 22 - "KnowledgeTest"
Cohesion: 0.11
Nodes (3): KnowledgeTest, Callback, Callback

### Community 24 - "Коллекция товаров"
Cohesion: 0.14
Nodes (11): ZeniCollection, Price, ProductCard, ProductRow, Stats, StoreCard, StoreCmp, StoreRow (+3 more)

### Community 25 - "Сопоставление текста"
Cohesion: 0.11
Nodes (14): KnText, Measures, MerchantMatcher, Match, Ambiguous, Known, New, Query (+6 more)

### Community 26 - "Доски (Boards)"
Cohesion: 0.16
Nodes (3): Board, Boards, Input

### Community 28 - "SmartClassification171Test"
Cohesion: 0.26
Nodes (3): Doc, ItemMoney, SmartClassification171Test

### Community 31 - "Приёмка и сохранение чеков"
Cohesion: 0.11
Nodes (10): ReceiptSaver, AddPlan, DeletePlan, Draft, Outcome, AlreadySaved, Error, Saved (+2 more)

### Community 32 - ".afterOpen"
Cohesion: 0.20
Nodes (4): ControlTotals, MigrationGuard, Gen, Report

### Community 33 - "BackupSafety"
Cohesion: 0.16
Nodes (5): BackupSafety, Counts, Head, Slot, BackupSafetyTest

### Community 34 - "HomeScreen.kt"
Cohesion: 0.10
Nodes (33): moneyShort(), BudgetBar(), BudgetCard(), budgetColor(), BudgetDialog(), BudgetsScreen(), CategoryScreen(), SortToggle() (+25 more)

### Community 35 - "SecretStore"
Cohesion: 0.16
Nodes (6): SecretStore, State, ENCRYPTED, NONE, PLAIN_FALLBACK, UNREADABLE

### Community 36 - "KnRule"
Cohesion: 0.10
Nodes (23): KnProductAlias, KnRule, KnTaxon, RuleScope, KnIntegrity, Counts, Issue, Level (+15 more)

### Community 37 - "Репозиторий знаний"
Cohesion: 0.13
Nodes (4): KnLog, KnProduct, KnStatus, KnowledgeRepo

### Community 38 - "CustomIcons.kt"
Cohesion: 0.16
Nodes (7): Art, ArtIcon(), CustomIcon(), IconFiles, L, path(), WalletRedMint()

### Community 40 - "TripEntity"
Cohesion: 0.15
Nodes (18): rootMap(), ReceiptTripCard(), tripDates(), TripRow(), TripSheet(), tripStateColor(), tripTitle(), ActionRow() (+10 more)

### Community 41 - "OpConvert (модуль)"
Cohesion: 0.14
Nodes (6): RateBook, OperationEntity, balances(), OpConvert, Preview, OpConvertTest

### Community 43 - "StatusScreen (модуль)"
Cohesion: 0.14
Nodes (13): ago(), Group(), KnowledgeBlock(), Line(), Lvl, BAD, OK, WARN (+5 more)

### Community 44 - "CategoryEntity"
Cohesion: 0.10
Nodes (18): Backup, Content, AccountEntity, BudgetEntity, CategoryEntity, MerchantRuleEntity, PushItemEntity, RateEntity (+10 more)

### Community 45 - ".add"
Cohesion: 0.15
Nodes (5): ReceiptImage, Added, Duplicate, Ok, Similar

### Community 47 - ".of"
Cohesion: 0.31
Nodes (4): DeletePreview, Effect, Info, DeleteConfirmTest

### Community 48 - "CatIcon"
Cohesion: 0.14
Nodes (15): AccountKind, DeletedAccountsDialog(), restoreAccount(), AccountDialog(), AccountGroups, AccountRow(), AccountsScreen(), dayShort() (+7 more)

### Community 49 - "BackdropTest"
Cohesion: 0.14
Nodes (6): Backdrop, Bg, Cfg, Layout, C, BackdropTest

### Community 50 - "ManualPurchaseScreen"
Cohesion: 0.19
Nodes (14): newId(), ManualPurchase, Line, Plan, Result, Error, Saved, BackHandlerCompat() (+6 more)

### Community 52 - "Boards (модуль)"
Cohesion: 0.09
Nodes (21): Area, ChartSpec, NumFmt, St, BOLD, CARD, CARD_LABEL, CARD_SUB (+13 more)

### Community 53 - "AttachOps"
Cohesion: 0.24
Nodes (6): Country, isoOfFlag(), NewTripDialog(), pickDay(), TripDatesDialog(), zonesOf()

### Community 56 - "ReceiptMath"
Cohesion: 0.15
Nodes (8): Currency, ReceiptMath, Check, Option, Status, AMBIGUOUS, MISMATCH, OK

### Community 57 - "AccountMatch (модуль)"
Cohesion: 0.16
Nodes (8): AccountMatch, Hit, PushRouting, Decision, Op, Review, Transfer, AuditTest

### Community 59 - "ReceiptAi"
Cohesion: 0.20
Nodes (6): ReceiptAi, AiException, Result, Stats, Tree, ReceiptData

### Community 60 - "PriceIntel"
Cohesion: 0.09
Nodes (32): PriceIntel, Assortment, Check, Delta, Dir, DOWN, SAME, UP (+24 more)

### Community 61 - "DesignPolishTest (модуль)"
Cohesion: 0.17
Nodes (5): balanceSteps(), BalStep, GroupDigits, OffsetMapping, DesignPolishTest

### Community 63 - "SmartReview.kt"
Cohesion: 0.24
Nodes (13): ZeniSheet(), BulkCard(), CheckNewSheet(), ItemDetails(), itemKey(), MathCard(), ProposalCard(), ProposalStyle (+5 more)

### Community 65 - "ZCard"
Cohesion: 0.27
Nodes (12): CollectionError(), AchievementCard(), achievementIcon(), dayWord(), GameSettingsCard(), ProgressScreen(), rarityColor(), Stat() (+4 more)

### Community 67 - "ThemesTest.kt"
Cohesion: 0.18
Nodes (3): Appearance, themeIdOf(), ThemesTest

### Community 69 - "FullRestoreTest.kt"
Cohesion: 0.09
Nodes (3): PrefsBackup, FullRestoreTest, GameBlockTest

### Community 70 - "LogicTest.kt"
Cohesion: 0.13
Nodes (12): Retention, calc(), evalExpr(), ImportScreen(), InfoCard(), BudgetTest, CalcTest, CandlesTest (+4 more)

### Community 72 - "Integrity (модуль)"
Cohesion: 0.17
Nodes (8): Integrity, Issue, Level, ERROR, INFO, OK, WARN, Money

### Community 73 - "Logic.kt"
Cohesion: 0.18
Nodes (9): Analytics, Delta, Merchant, Summary, DateRange, AnalyticsScreen(), Card(), Stat() (+1 more)

### Community 75 - "MerchantTypes"
Cohesion: 0.13
Nodes (15): MerchantTypes, Ctx, CLOTHING, COSMETICS, ELECTRONICS, FOOD_SERVICE, GROCERY, OTHER (+7 more)

### Community 76 - "SavedReceipt"
Cohesion: 0.25
Nodes (12): dayTitle(), plural(), Counter(), KeyDialog(), KeySetup(), Photo(), progressLine(), ReceiptRow() (+4 more)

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
Cohesion: 0.16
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

### Community 97 - "MonetaApp"
Cohesion: 0.08
Nodes (9): SyncWorker, MonetaApp, Observer, Prefs, GoogleScreen(), Info(), PreviewBlock(), hasPushAccess() (+1 more)

### Community 98 - "TxType"
Cohesion: 0.15
Nodes (10): TxKind, CASHBACK, FEE, PLAIN, REFUND, WITHDRAWAL, TxType, EXPENSE (+2 more)

### Community 99 - "ReceiptPlan.kt"
Cohesion: 0.29
Nodes (8): build(), Line, mixedTrips(), Mode, CATEGORIES, ITEMS, ONE, plain()

### Community 100 - "Logic.kt"
Cohesion: 0.17
Nodes (6): Currency, CustomPeriod, isExpression(), moneyRaw(), Privacy, symbol()

### Community 102 - "KnowledgeBackup (модуль)"
Cohesion: 0.33
Nodes (5): KnowledgeBackup, Check, Entry, Manifest, Report

### Community 105 - "ReceiptDupScreen"
Cohesion: 0.16
Nodes (10): DupDecisions, ReceiptEntity, ReceiptStatus, ReceiptDup, Level, LIKELY, POSSIBLE, Match (+2 more)

### Community 106 - ".itemsToJson"
Cohesion: 0.15
Nodes (6): ReceiptTables, Match, ReceiptItem, save(), tripOfItem(), ReceiptsFromSheetTest

### Community 107 - "money"
Cohesion: 0.12
Nodes (24): money(), PushStatus, Keypad(), CategoryChips(), ConvertLink(), ConvertOpDialog(), ConvertTransferDialog(), Frame() (+16 more)

### Community 108 - "release-candidate.yml (модуль)"
Cohesion: 0.20
Nodes (10): GH_TOKEN, rc, environment, runs-on, steps, timeout-minutes, env, name (+2 more)

### Community 109 - "rollback.yml (модуль)"
Cohesion: 0.20
Nodes (10): default, description, type, dry_run, to, on, workflow_dispatch, description (+2 more)

### Community 110 - "Mode"
Cohesion: 0.15
Nodes (12): Cell, Mode, ACTIVITY, INCOME, OPS, RECEIPTS, SPENT, State (+4 more)

### Community 113 - ".load"
Cohesion: 0.15
Nodes (4): HeaderArtCard(), HeaderArt, Art, HeaderArtTest

### Community 114 - "release-candidate.yml (модуль)"
Cohesion: 0.22
Nodes (9): with, cache-read-only, distribution, fetch-depth, java-version, name, path, ref (+1 more)

### Community 117 - "ZeniScreens.kt"
Cohesion: 0.11
Nodes (7): CalChip(), cellBg(), FinCalendarScreen(), heat(), Legend(), MonthGrid(), YearGrid()

### Community 120 - ".add"
Cohesion: 0.17
Nodes (4): Importer, OldLinks, RuleIssues, Issue

### Community 121 - "Recurring"
Cohesion: 0.40
Nodes (5): Recurring, Suggestion, DueRecurringBanner(), RecurringDialog(), RecurringScreen()

### Community 123 - "Group"
Cohesion: 0.25
Nodes (8): Group, AVAILABLE, CRYPTO, DEBT, INVEST, OTHER, SAVINGS, UNKNOWN

### Community 126 - "ZeniActivity.kt"
Cohesion: 0.07
Nodes (9): Seed, MonetaTheme(), isTab(), LockScreen(), OnboardingScreen(), SplashOverlay(), Tab, ZeniActivity (+1 more)

### Community 127 - "ScanScreen (модуль)"
Cohesion: 0.33
Nodes (6): RFilter, ALL, ARCHIVE, ERR, REVIEW, WORK

### Community 134 - ".cards"
Cohesion: 0.18
Nodes (12): Wrapped, Card, Period, Span, ALL, DAY, MONTH, QUARTER (+4 more)

### Community 137 - "Basis"
Cohesion: 0.20
Nodes (10): Basis, GEMINI, GROUP, HISTORY, MANUAL, MERCHANT, NONE, RULE (+2 more)

### Community 138 - "IconStudio.kt"
Cohesion: 0.08
Nodes (5): Choice(), DeleteAccountFlow(), SwipeToConfirm(), Warn(), SliderRow()

### Community 140 - "IconLook"
Cohesion: 0.06
Nodes (26): Contrast, Hsl, Hsv, IconLook, IconLibrary, Group, Item, StudioPrefs (+18 more)

### Community 143 - "AppearanceScreen"
Cohesion: 0.40
Nodes (8): AppearanceScreen(), BackdropSection(), Mini(), Preview(), Section(), Segmented(), ThemeCard(), Palette

### Community 144 - "AppDb"
Cohesion: 0.08
Nodes (20): MerchantDirectory, Entry, Source, BANK, HISTORY, KNOWN, MerchantName, Status (+12 more)

### Community 147 - "SubMode"
Cohesion: 0.25
Nodes (6): SubMode, ASK, MERCHANT, NONE, RULES, TYPE

### Community 151 - "Fail"
Cohesion: 0.29
Nodes (7): Fail, BAD_KEY, BAD_RESPONSE, MODEL, NETWORK, OVERLOADED, QUOTA

### Community 153 - "AppDb"
Cohesion: 0.11
Nodes (12): AppDb, KnMerchant, Knowledge, Learning, Decision, ProductChoice, Report, MerchantIdentity (+4 more)

### Community 160 - "groupVote"
Cohesion: 0.60
Nodes (5): GroupVote, groupVote(), Agree, Conflict, None

### Community 161 - "Result"
Cohesion: 0.22
Nodes (9): CategoryStatus, CONFIRM, KNOWN, PROPOSED, ProductStatus, AMBIGUOUS, KNOWN, NEW (+1 more)

## Knowledge Gaps
- **162 isolated node(s):** `Auto`, `Picked`, `None`, `New`, `AlreadySaved` (+157 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 521 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **63 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `CategoryEntity` connect `CategoryEntity` to `startOfDay`, `ManualPurchaseTest.kt`, `База Room и журнал пушей`, `.cards`, `Daily`, `QuickSaveTest`, `Строки таблицы и счета`, `PushProcessor`, `TripEntity`, `SmartClassifier.kt`, `.apply`, `AppDb`, `applicationprovider`, `Pro-листы таблицы`, `AddScreen`, `ProgressWrappedTest`, `asserttrue`, `Коллекция товаров`, `AppDb`, `Доски (Boards)`, `PurposeDailyTest.kt`, `.handle`, `Приёмка и сохранение чеков`, `groupVote`, `Result`, `HomeScreen.kt`, `KnRule`, `TripEntity`, `OpConvert (модуль)`, `ContextClassificationTest (модуль)`, `.restore`, `.of`, `ThailandBankTest (модуль)`, `TravelReceiptTest (модуль)`, `SmartClassificationTest (модуль)`, `BankSafetyTest (модуль)`, `SmartReview.kt`, `assertfalse`, `FullRestoreTest.kt`, `LogicTest.kt`, `Integrity (модуль)`, `Logic.kt`, `Purpose`, `Block5Test`, `TripRules`, `assertnull`, `ReceiptDupScreen`, `.itemsToJson`, `money`, `TravelStage3Test.kt`, `.add`?**
  _High betweenness centrality (0.098) - this node is a cross-community bridge._
- **Are the 28 inferred relationships involving `OperationEntity` (e.g. with `.apply()` and `.r167_addItem_toBankLinkedReceipt_doesNotIncreaseCharge()`) actually correct?**
  _`OperationEntity` has 28 INFERRED edges - model-reasoned connections that need verification._
- **What connects `Auto`, `Picked`, `None` to the rest of the system?**
  _162 weakly-connected nodes found - possible missing edges._
- **Should `startOfDay` be split into smaller, more focused modules?**
  _Cohesion score 0.10317460317460317 - nodes in this community are weakly interconnected._
- **Why does `AppDb` connect `AppDb` to `.afterOpen`, `MonetaApp`, `База Room и журнал пушей`, `Репозиторий знаний`, `KnRule`, `FullRestoreTest.kt`, `OpConvert (модуль)`, `ReceiptDupScreen`, `Хранилище знаний`, `CategoryEntity`, `TripEntity`, `AppDb`, `SmartClassifier.kt`, `KnowledgeTest`?**
  _High betweenness centrality (0.077) - this node is a cross-community bridge._
- **Are the 31 inferred relationships involving `CategoryEntity` (e.g. with `.run()` and `pull()`) actually correct?**
  _`CategoryEntity` has 31 INFERRED edges - model-reasoned connections that need verification._
- **Should `Backdrop.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.14666666666666667 - nodes in this community are weakly interconnected._