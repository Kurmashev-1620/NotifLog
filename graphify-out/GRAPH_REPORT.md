# Graph Report - notiflog  (2026-12-30)

## Corpus Check
- 207 files · ~282,755 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 31 file(s) not represented in the graph (top: .xml 22, (none) 2, .properties 2)

## Summary
- 3945 nodes · 12448 edges · 177 communities (103 shown, 74 thin omitted)
- Extraction: 93% EXTRACTED · 7% INFERRED · 0% AMBIGUOUS · INFERRED: 871 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `b13f078f`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- SheetFormat
- PushLogScreen.kt
- Backdrop.kt
- AppIcons.kt
- База Room и журнал пушей
- MonetaApp
- money
- .clear
- ImportTest.kt
- PurposeDailyTest.kt
- Строки таблицы и счета
- Хранилище знаний
- DesignSystem.kt
- .process
- AccountsV9Test.kt
- Text
- CategoryEntity
- GameRefsTest
- CategoryEntity
- GoogleSync.kt
- .overview
- .clear
- .afterSave
- assertfalse
- Коллекция товаров
- ProductSplitTest.kt
- Доски (Boards)
- .handle
- .afterSave
- ReceiptQueue
- Формат Pro-листов
- Приёмка и сохранение чеков
- PeriodType
- BackupSafety
- StatusEngine
- GameOverlay.kt
- SaveSummary
- Репозиторий знаний
- CatMatchTest
- .classify
- AppRoot
- PushLogEntity
- ContextClassificationTest
- .build
- MerchantPicker
- AppDb
- Budgets.kt
- OperationEntity
- CatIcon
- MerchantName
- ManualPurchase
- ThailandBankTest (модуль)
- Boards (модуль)
- TripScreen.kt
- BankTransferTest.kt
- .norm
- KnTaxon
- runblocking
- CollectionList
- ReceiptMath
- PriceIntel
- DesignPolishTest (модуль)
- BankSafetyTest (модуль)
- TripEntity
- GameLevelsTest
- SmartReview.kt
- .clear
- ThemesTest.kt
- KnTaxon
- FullRestoreTest.kt
- .itemsFromJson
- TravelReceiptTest.kt
- Integrity (модуль)
- .add
- .rate
- MerchantTypes
- SmartClassification171Test.kt
- ReceiptPlan.kt
- MerchantName
- XlsxReader
- ci.yml (модуль)
- release.yml (модуль)
- release.yml (модуль)
- Progress (модуль)
- GameLaddersTest
- GoogleAuth.kt
- Block5Test
- Theme.kt
- release-candidate.yml (модуль)
- TripScreen.kt
- AppRoot
- MerchantName
- ci.yml (модуль)
- LogicTest.kt
- rollback.yml (модуль)
- rollback.yml (модуль)
- IconStudio.kt
- .work
- KnMerchant
- MerchantPicker
- Backdrop
- assertnull
- assertnull
- ReceiptStuckTest.kt
- ReceiptDup
- BackdropTest.kt
- .decide
- release-candidate.yml (модуль)
- rollback.yml (модуль)
- Target
- DailyTest
- startOfDay
- assertnotnull
- release-candidate.yml (модуль)
- BankFxTest
- TripPicker.kt
- .restore
- Analysis
- Test
- .restore
- TripRules
- KeepAliveService.kt
- Logic.kt
- ManualPurchaseScreen
- ProSheetsTest
- ImageBitmap
- ProgressWrappedTest
- ReceiptDateTest.kt
- ScanScreen.kt
- RecognitionLog
- .onCreate
- jsonobject
- MonetaWidget.kt
- KnowledgeTest
- ReceiptQueue.kt
- State
- AccountsV9Test.kt
- MerchantSelectorTest
- RepeatOperationTest
- Test
- KnJson
- TripIncomeTest
- TxType
- KnProductAlias
- KnowledgeBackup
- ManualPurchaseTest.kt
- NewTripDialog
- StatusScreen.kt
- SyncStatusTest
- Status
- Kind
- .dupDecisions_persistById_reofferAfterChange_survivesBackup
- Fail
- .plan
- Callback
- .items
- ImportTest
- OnboardingTest.kt
- Export
- TableVaultTest
- PushListener.kt
- .k
- .apply
- IconStudioTest
- Outcome

## God Nodes (most connected - your core abstractions)
1. `MonetaDao` - 174 edges
2. `CategoryEntity` - 143 edges
3. `OperationEntity` - 143 edges
4. `AccountEntity` - 114 edges
5. `Text` - 108 edges
6. `ReceiptEntity` - 90 edges
7. `ReceiptItem` - 78 edges
8. `money()` - 74 edges
9. `MonetaApp` - 57 edges
10. `AppDb` - 55 edges

## Surprising Connections (you probably didn't know these)
- `AddScreen()` --calls--> `isExpression()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/AddScreen.kt → moneta/src/main/java/com/kurmashev/moneta/data/Logic.kt
- `CatIcon()` --calls--> `isCustomIcon()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/HomeScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/CustomIcons.kt
- `AddScreen()` --calls--> `Text`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/AddScreen.kt → moneta/src/main/java/com/kurmashev/moneta/data/GeminiCheck.kt
- `AddScreen()` --calls--> `evalExpr()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/AddScreen.kt → moneta/src/main/java/com/kurmashev/moneta/data/Logic.kt
- `AddScreen()` --calls--> `rootMap()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/AddScreen.kt → moneta/src/main/java/com/kurmashev/moneta/data/Logic.kt

## Import Cycles
- None detected.

## Communities (177 total, 74 thin omitted)

### Community 0 - "SheetFormat"
Cohesion: 0.19
Nodes (4): SheetFormat, Pal, SheetDef, SheetInfo

### Community 1 - "PushLogScreen.kt"
Cohesion: 0.23
Nodes (10): PushStatus, Compare(), Field(), kindLabel(), LogRow(), PushLogCardScreen(), PushLogScreen(), shownStatus() (+2 more)

### Community 2 - "Backdrop.kt"
Cohesion: 0.13
Nodes (6): backdrop(), BackdropAnchor, backdropList(), backdropRoot(), rememberSegs(), Segs

### Community 3 - "AppIcons.kt"
Cohesion: 0.13
Nodes (10): AppIconImage(), IconCard(), IconPreview(), PreviewMode, HOME, LIST, LOCK, SPLASH (+2 more)

### Community 4 - "База Room и журнал пушей"
Cohesion: 0.05
Nodes (3): MonetaDao, CatUsage, PushLogEntity

### Community 5 - "MonetaApp"
Cohesion: 0.08
Nodes (4): MonetaApp, Prefs, SparkMode, UpdateState

### Community 6 - "money"
Cohesion: 0.09
Nodes (33): moneyShort(), BudgetBar(), BudgetCard(), budgetColor(), BudgetDialog(), BudgetsScreen(), CategoryScreen(), SortToggle() (+25 more)

### Community 7 - ".clear"
Cohesion: 0.19
Nodes (6): ReceiptAi, AiException, Result, Stats, Tree, ReceiptData

### Community 8 - "ImportTest.kt"
Cohesion: 0.21
Nodes (5): ImpOp, ImportParser, ImportResult, ImpTransfer, ParsedImport

### Community 9 - "PurposeDailyTest.kt"
Cohesion: 0.15
Nodes (3): Purpose, PurposeDialog(), PurposeDailyTest

### Community 10 - "Строки таблицы и счета"
Cohesion: 0.14
Nodes (4): push(), SheetRows, CatStats, GoogleTest

### Community 12 - "DesignSystem.kt"
Cohesion: 0.09
Nodes (28): clean(), signedMoney(), AccountScreen(), BalanceSpark(), dayLabel(), MiniStat(), AppIconScreen(), fabVisible() (+20 more)

### Community 13 - ".process"
Cohesion: 0.08
Nodes (12): PushItemEntity, symbol(), Parsed, PushProcessor, Reparsed, Trace, TripChoice, Auto (+4 more)

### Community 15 - "Text"
Cohesion: 0.07
Nodes (45): dayTitle(), fullName(), money(), orderByUsage(), AddScreen(), BasicField(), CalculatorDialog(), CatCell() (+37 more)

### Community 16 - "CategoryEntity"
Cohesion: 0.06
Nodes (50): Basis, GEMINI, GROUP, HISTORY, MANUAL, MERCHANT, NONE, RULE (+42 more)

### Community 18 - "CategoryEntity"
Cohesion: 0.08
Nodes (26): Content, RateBook, AccountEntity, BudgetEntity, CategoryEntity, OperationEntity, OpType, RateEntity (+18 more)

### Community 19 - "GoogleSync.kt"
Cohesion: 0.14
Nodes (15): create(), email(), ensureLayout(), ensureSpreadsheet(), info(), read(), Result, run() (+7 more)

### Community 20 - ".overview"
Cohesion: 0.14
Nodes (11): Budgets, Pro, Calc, Group, AVAILABLE, CRYPTO, DEBT, INVEST (+3 more)

### Community 21 - ".clear"
Cohesion: 0.13
Nodes (16): Daily, Cell, Day, Line, Mode, ACTIVITY, INCOME, OPS (+8 more)

### Community 22 - ".afterSave"
Cohesion: 0.16
Nodes (12): KnRule, RuleScope, Learning, Decision, ProductChoice, Report, RuleEngine, Decision (+4 more)

### Community 24 - "Коллекция товаров"
Cohesion: 0.21
Nodes (12): ReceiptEntity, ReceiptStatus, KnProduct, ZeniCollection, Price, ProductCard, ProductRow, Stats (+4 more)

### Community 25 - "ProductSplitTest.kt"
Cohesion: 0.09
Nodes (20): ApiError, call(), classify(), Outcome, API_DISABLED, BAD_KEY, BILLING, EMPTY (+12 more)

### Community 26 - "Доски (Boards)"
Cohesion: 0.14
Nodes (7): Area, Board, Boards, Input, ChartSpec, NumFmt, Styled

### Community 28 - ".afterSave"
Cohesion: 0.15
Nodes (12): MerchantMatcher, Match, Ambiguous, Known, New, Query, ProductMatcher, Match (+4 more)

### Community 29 - "ReceiptQueue"
Cohesion: 0.18
Nodes (3): AppIcons, Variant, AppIconTest

### Community 32 - "PeriodType"
Cohesion: 0.14
Nodes (15): Candle, Candles, PeriodType, DAY, MONTH, PERIOD, WEEK, YEAR (+7 more)

### Community 33 - "BackupSafety"
Cohesion: 0.18
Nodes (5): BackupSafety, Counts, Head, Slot, BackupSafetyTest

### Community 34 - "StatusEngine"
Cohesion: 0.09
Nodes (26): StatusEngine, Check, Group, AI, APP, BACKUP, BANK, DATA (+18 more)

### Community 35 - "GameOverlay.kt"
Cohesion: 0.04
Nodes (19): Art, ArtIcon(), CustomIcon(), isCustomIcon(), L, path(), WalletRedMint(), Banner (+11 more)

### Community 36 - "SaveSummary"
Cohesion: 0.20
Nodes (5): SaveSummary, Lines, SaveFeedback, Event, SaveSound

### Community 38 - "CatMatchTest"
Cohesion: 0.22
Nodes (3): CatMatch, Pick, CatMatchTest

### Community 40 - "AppRoot"
Cohesion: 0.09
Nodes (21): Progress, banner(), AchievementCard(), achievementIcon(), AchievementsBlock(), CalChip(), cellBg(), dayWord() (+13 more)

### Community 41 - "PushLogEntity"
Cohesion: 0.15
Nodes (5): OpConvert, Preview, PushLinkEntity, TransferRouteEntity, OpConvertTest

### Community 44 - "MerchantPicker"
Cohesion: 0.23
Nodes (21): Text, hasPushAccess(), applyBase(), Bullet(), CheckLine(), CurrencyStep(), fieldColors(), Found (+13 more)

### Community 45 - "AppDb"
Cohesion: 0.12
Nodes (4): AppDb, Backup, Knowledge, lastCategory()

### Community 48 - "CatIcon"
Cohesion: 0.15
Nodes (14): AccountKind, rememberBackdropAnchor(), ExportDialog(), AccountDialog(), AccountGroups, AccountRow(), AccountsScreen(), dayShort() (+6 more)

### Community 50 - "ManualPurchase"
Cohesion: 0.23
Nodes (8): newId(), ManualPurchase, Line, Match, Plan, Result, Error, Saved

### Community 52 - "Boards (модуль)"
Cohesion: 0.12
Nodes (17): St, BOLD, CARD, CARD_LABEL, CARD_SUB, CARD_VALUE, HEAD, HEAD_R (+9 more)

### Community 53 - "TripScreen.kt"
Cohesion: 0.24
Nodes (5): ReceiptSaver, AddPlan, DeletePlan, Draft, RemovePlan

### Community 55 - ".norm"
Cohesion: 0.14
Nodes (6): KnStatus, KnText, Measures, ProductSplit, Result, ProductSplitTest

### Community 58 - "CollectionList"
Cohesion: 0.33
Nodes (14): ColChip(), CollectionError(), CollectionList(), CollectionScreen(), day(), deltaColor(), deltaLine(), fmtQty() (+6 more)

### Community 59 - "ReceiptMath"
Cohesion: 0.14
Nodes (8): Currency, ReceiptMath, Check, Option, Status, AMBIGUOUS, MISMATCH, OK

### Community 60 - "PriceIntel"
Cohesion: 0.18
Nodes (13): PriceIntel, Assortment, Check, Delta, Dir, DOWN, SAME, UP (+5 more)

### Community 61 - "DesignPolishTest (модуль)"
Cohesion: 0.17
Nodes (5): balanceSteps(), BalStep, GroupDigits, OffsetMapping, DesignPolishTest

### Community 63 - "TripEntity"
Cohesion: 0.17
Nodes (8): TripEntity, Suggestion, TripStatus, State, ACTIVE, FINISHED, PLANNED, tripDays()

### Community 65 - "SmartReview.kt"
Cohesion: 0.14
Nodes (20): ZeniSheet(), AnswerRow(), BulkCard(), CheckNewSheet(), ItemDetails(), itemKey(), MathCard(), ProposalCard() (+12 more)

### Community 67 - "ThemesTest.kt"
Cohesion: 0.18
Nodes (3): Appearance, themeIdOf(), ThemesTest

### Community 68 - "KnTaxon"
Cohesion: 0.20
Nodes (6): KnTaxon, Taxonomy, AddResult, Added, Duplicate, Invalid

### Community 69 - "FullRestoreTest.kt"
Cohesion: 0.09
Nodes (3): PrefsBackup, FullRestoreTest, GameBlockTest

### Community 70 - ".itemsFromJson"
Cohesion: 0.24
Nodes (4): ReceiptItem, save(), tripOfItem(), ReceiptsFromSheetTest

### Community 72 - "Integrity (модуль)"
Cohesion: 0.16
Nodes (8): Integrity, Issue, Level, ERROR, INFO, OK, WARN, Money

### Community 73 - ".add"
Cohesion: 0.06
Nodes (18): SecretStore, State, ENCRYPTED, NONE, PLAIN_FALLBACK, UNREADABLE, Observer, ReceiptImage (+10 more)

### Community 74 - ".rate"
Cohesion: 0.12
Nodes (5): BaseCurrency, Rates, Recurring, Suggestion, DueRecurringBanner()

### Community 75 - "MerchantTypes"
Cohesion: 0.16
Nodes (11): MerchantTypes, Ctx, CLOTHING, COSMETICS, ELECTRONICS, FOOD_SERVICE, GROCERY, OTHER (+3 more)

### Community 76 - "SmartClassification171Test.kt"
Cohesion: 0.25
Nodes (3): Doc, ItemMoney, SmartClassification171Test

### Community 77 - "ReceiptPlan.kt"
Cohesion: 0.29
Nodes (8): build(), Line, mixedTrips(), Mode, CATEGORIES, ITEMS, ONE, plain()

### Community 78 - "MerchantName"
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
Cohesion: 0.10
Nodes (26): Achievement, historyOps(), HistoryReport, ladder(), LadderDef, Level, level(), Log (+18 more)

### Community 87 - "Theme.kt"
Cohesion: 0.10
Nodes (7): Choice(), DeleteAccountFlow(), DeletedAccountsDialog(), restoreAccount(), SwipeToConfirm(), Warn(), icon()

### Community 88 - "release-candidate.yml (модуль)"
Cohesion: 0.13
Nodes (14): concurrency, cancel-in-progress, group, ref, jobs, name, on, workflow_dispatch (+6 more)

### Community 89 - "TripScreen.kt"
Cohesion: 0.18
Nodes (18): Country, rootMap(), ActionRow(), AttachOps(), ExclusionsDialog(), flagOf(), isoOfFlag(), MiniStat() (+10 more)

### Community 90 - "AppRoot"
Cohesion: 0.07
Nodes (13): Seed, AnalyticsScreen(), Card(), Stat(), Title(), GoogleScreen(), Info(), PreviewBlock() (+5 more)

### Community 91 - "MerchantName"
Cohesion: 0.28
Nodes (3): MerchantName, RememberSpellingCard(), pickMerchant()

### Community 92 - "ci.yml (модуль)"
Cohesion: 0.14
Nodes (14): jobs, tests, if, name, run, uses, with, runs-on (+6 more)

### Community 93 - "LogicTest.kt"
Cohesion: 0.14
Nodes (10): Retention, calc(), evalExpr(), BudgetTest, CalcTest, CandlesTest, LogicTest, RetentionTest (+2 more)

### Community 94 - "rollback.yml (модуль)"
Cohesion: 0.15
Nodes (12): concurrency, cancel-in-progress, group, jobs, rollback, name, permissions, contents (+4 more)

### Community 95 - "rollback.yml (модуль)"
Cohesion: 0.15
Nodes (13): GH_TOKEN, TO, steps, env, if, name, run, uses (+5 more)

### Community 96 - "IconStudio.kt"
Cohesion: 0.06
Nodes (28): Contrast, Hsl, Hsv, IconLook, CatIcon(), IconLibrary, Group, Item (+20 more)

### Community 98 - "KnMerchant"
Cohesion: 0.18
Nodes (5): KnLog, KnMerchant, KnMerchantAlias, StoreRow, CollectionTest

### Community 99 - "MerchantPicker"
Cohesion: 0.20
Nodes (11): MerchantDirectory, Entry, Source, BANK, HISTORY, KNOWN, MerchantField(), MerchantPick (+3 more)

### Community 100 - "Backdrop"
Cohesion: 0.31
Nodes (4): Backdrop, Bg, Cfg, Layout

### Community 101 - "assertnull"
Cohesion: 0.38
Nodes (9): AppearanceScreen(), BackdropSection(), HeaderArtCard(), Mini(), Preview(), Section(), Segmented(), ThemeCard() (+1 more)

### Community 105 - "ReceiptDup"
Cohesion: 0.30
Nodes (6): ReceiptDup, Level, LIKELY, POSSIBLE, Match, Pair2

### Community 107 - ".decide"
Cohesion: 0.16
Nodes (8): AccountMatch, Hit, PushRouting, Decision, Op, Review, Transfer, AuditTest

### Community 108 - "release-candidate.yml (модуль)"
Cohesion: 0.20
Nodes (10): GH_TOKEN, rc, environment, runs-on, steps, timeout-minutes, env, name (+2 more)

### Community 109 - "rollback.yml (модуль)"
Cohesion: 0.20
Nodes (10): default, description, type, dry_run, to, on, workflow_dispatch, description (+2 more)

### Community 110 - "Target"
Cohesion: 0.10
Nodes (20): Target, APPEARANCE, BANKS, BATTERY, CURRENCY, DEVICE_SECURITY, GEMINI, GEMINI_RECHECK (+12 more)

### Community 112 - "startOfDay"
Cohesion: 0.12
Nodes (15): startOfDay(), Wrapped, Card, Period, Span, ALL, DAY, MONTH (+7 more)

### Community 113 - "assertnotnull"
Cohesion: 0.16
Nodes (3): HeaderArt, Art, HeaderArtTest

### Community 114 - "release-candidate.yml (модуль)"
Cohesion: 0.22
Nodes (9): with, cache-read-only, distribution, fetch-depth, java-version, name, path, ref (+1 more)

### Community 115 - "BankFxTest"
Cohesion: 0.19
Nodes (3): Fx, Info, BankFxTest

### Community 117 - ".restore"
Cohesion: 0.13
Nodes (6): MerchantRuleEntity, SourceRuleEntity, Importer, OldLinks, RuleIssues, Issue

### Community 119 - "Test"
Cohesion: 0.25
Nodes (8): Status, DOWN, FIRST_IN_STORE, NEW_PRODUCT, NO_PRICE, SAME, UNKNOWN_PRODUCT, UP

### Community 120 - ".restore"
Cohesion: 0.17
Nodes (5): Special, TagsToSubs, baseAmount(), pull(), feeCategory()

### Community 121 - "TripRules"
Cohesion: 0.16
Nodes (8): TripRules, Exclusions, Mode, AUTO, MANUAL, SMART, TripStats, Summary

### Community 123 - "Logic.kt"
Cohesion: 0.12
Nodes (10): Analytics, Delta, Merchant, Summary, Currency, CustomPeriod, DateRange, isExpression() (+2 more)

### Community 129 - "ScanScreen.kt"
Cohesion: 0.09
Nodes (14): ReceiptQueue, NetworkCallback, chooseMath(), Counter(), KeyDialog(), KeySetup(), Photo(), progressLine() (+6 more)

### Community 134 - ".onCreate"
Cohesion: 0.10
Nodes (5): SyncWorker, MonetaTheme(), Tab, ZeniActivity, AuthenticationCallback

### Community 139 - "KnowledgeTest"
Cohesion: 0.07
Nodes (7): ControlTotals, MigrationGuard, Gen, Report, KnowledgeTest, Callback, Callback

### Community 144 - "MerchantSelectorTest"
Cohesion: 0.22
Nodes (5): MerchantIdentity, Candidate, Resolution, ReceiptMerchant, MerchantSelectorTest

### Community 150 - "TxType"
Cohesion: 0.15
Nodes (10): TxKind, CASHBACK, FEE, PLAIN, REFUND, WITHDRAWAL, TxType, EXPENSE (+2 more)

### Community 151 - "KnProductAlias"
Cohesion: 0.24
Nodes (8): KnProductAlias, KnIntegrity, Counts, Issue, Level, ERROR, OK, WARN

### Community 152 - "KnowledgeBackup"
Cohesion: 0.33
Nodes (5): KnowledgeBackup, Check, Entry, Manifest, Report

### Community 155 - "StatusScreen.kt"
Cohesion: 0.18
Nodes (15): ActionRow(), ago(), dateTime(), Hint(), IssueList(), IssueRow, Lvl, BAD (+7 more)

### Community 157 - "Status"
Cohesion: 0.25
Nodes (8): Status, AMBIGUOUS, CONFIRM, DAMAGED, KNOWN, MISSING, RECOGNIZED, UNREADABLE

### Community 158 - "Kind"
Cohesion: 0.19
Nodes (10): ZeniInsights, Insight, Kind, AVG_PURCHASE, BUDGET, CATEGORY_CHANGE, CATEGORY_SHARE, PRICE_CHANGE (+2 more)

### Community 161 - "Fail"
Cohesion: 0.29
Nodes (7): Fail, BAD_KEY, BAD_RESPONSE, MODEL, NETWORK, OVERLOADED, QUOTA

### Community 162 - ".plan"
Cohesion: 0.27
Nodes (8): GameFx, Ev, Ach, Batch, Level, Rank, balancesInBase(), GameWatcher()

### Community 166 - "OnboardingTest.kt"
Cohesion: 0.16
Nodes (4): healthLines(), shortName(), StatusCheckRow(), integrityResult()

### Community 176 - "Outcome"
Cohesion: 0.50
Nodes (4): Outcome, AlreadySaved, Error, Saved

## Knowledge Gaps
- **224 isolated node(s):** `PLANNED`, `ACTIVE`, `FINISHED`, `MANUAL`, `SMART` (+219 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 615 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **74 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `CategoryEntity` connect `CategoryEntity` to `База Room и журнал пушей`, `money`, `PurposeDailyTest.kt`, `Строки таблицы и счета`, `.process`, `Text`, `CategoryEntity`, `GameRefsTest`, `MerchantSelectorTest`, `RepeatOperationTest`, `.overview`, `.clear`, `KnProductAlias`, `Коллекция товаров`, `assertfalse`, `Доски (Boards)`, `ManualPurchaseTest.kt`, `.handle`, `Kind`, `Приёмка и сохранение чеков`, `.items`, `CatMatchTest`, `PushLogEntity`, `ContextClassificationTest`, `.build`, `AppDb`, `.apply`, `OperationEntity`, `ThailandBankTest (модуль)`, `BankTransferTest.kt`, `KnTaxon`, `runblocking`, `BankSafetyTest (модуль)`, `TripEntity`, `GameLevelsTest`, `SmartReview.kt`, `FullRestoreTest.kt`, `.itemsFromJson`, `TravelReceiptTest.kt`, `Integrity (модуль)`, `Progress (модуль)`, `GameLaddersTest`, `Block5Test`, `TripScreen.kt`, `LogicTest.kt`, `KnMerchant`, `DailyTest`, `startOfDay`, `.restore`, `.restore`, `TripRules`, `Logic.kt`, `ProSheetsTest`, `ProgressWrappedTest`?**
  _High betweenness centrality (0.137) - this node is a cross-community bridge._
- **Are the 36 inferred relationships involving `CategoryEntity` (e.g. with `.run()` and `pull()`) actually correct?**
  _`CategoryEntity` has 36 INFERRED edges - model-reasoned connections that need verification._
- **What connects `PLANNED`, `ACTIVE`, `FINISHED` to the rest of the system?**
  _224 weakly-connected nodes found - possible missing edges._
- **Should `Backdrop.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.13333333333333333 - nodes in this community are weakly interconnected._
- **Why does `AccountEntity` connect `CategoryEntity` to `PushLogScreen.kt`, `База Room и журнал пушей`, `Строки таблицы и счета`, `.process`, `Text`, `GameRefsTest`, `RepeatOperationTest`, `.overview`, `TripIncomeTest`, `ManualPurchaseTest.kt`, `Доски (Boards)`, `.handle`, `Приёмка и сохранение чеков`, `.items`, `PushLogEntity`, `ContextClassificationTest`, `AppDb`, `OperationEntity`, `CatIcon`, `ManualPurchase`, `ThailandBankTest (модуль)`, `TripScreen.kt`, `BankTransferTest.kt`, `KnTaxon`, `runblocking`, `DesignPolishTest (модуль)`, `BankSafetyTest (модуль)`, `TripEntity`, `GameLevelsTest`, `FullRestoreTest.kt`, `.itemsFromJson`, `TravelReceiptTest.kt`, `Integrity (модуль)`, `.rate`, `GameLaddersTest`, `Block5Test`, `Theme.kt`, `TripScreen.kt`, `LogicTest.kt`, `.decide`, `BankFxTest`, `TripPicker.kt`, `.restore`, `.restore`, `ProSheetsTest`, `ProgressWrappedTest`?**
  _High betweenness centrality (0.075) - this node is a cross-community bridge._
- **Are the 31 inferred relationships involving `OperationEntity` (e.g. with `.apply()` and `.r167_addItem_toBankLinkedReceipt_doesNotIncreaseCharge()`) actually correct?**
  _`OperationEntity` has 31 INFERRED edges - model-reasoned connections that need verification._
- **Should `AppIcons.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.12681159420289856 - nodes in this community are weakly interconnected._