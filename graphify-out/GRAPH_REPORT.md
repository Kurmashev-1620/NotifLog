# Graph Report - notiflog  (2027-01-02)

## Corpus Check
- 229 files · ~314,443 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 31 file(s) not represented in the graph (top: .xml 22, (none) 2, .properties 2)

## Summary
- 4486 nodes · 14498 edges · 174 communities (111 shown, 63 thin omitted)
- Extraction: 92% EXTRACTED · 8% INFERRED · 0% AMBIGUOUS · INFERRED: 1231 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `a84ac0c1`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- SheetFormat
- startOfDay
- Backdrop.kt
- .afterOpen
- База Room и журнал пушей
- AddScreen.kt
- HomeScreen.kt
- ReceiptAi
- ImportTest.kt
- BudgetEntity
- SheetGuard
- Хранилище знаний
- DesignSystem.kt
- .process
- OnboardingTest
- Text
- SmartClassifier.kt
- SheetSyncTest
- AppDb
- GoogleSync.kt
- .overview
- Daily
- GameBlockTest
- InsightsTest
- ReceiptEntity
- GeminiCheck.kt
- Доски (Boards)
- .handle
- KnowledgeTest
- AppIconTest.kt
- Формат Pro-листов
- Приёмка и сохранение чеков
- CandlesScreen
- BackupSafety
- StatusEngine
- GameOverlay.kt
- ZeniScreens.kt
- Репозиторий знаний
- CatMatchTest
- .classify
- ReceiptCamera.kt
- OperationEntity
- ContextClassificationTest
- MoneySafetyTest
- SetupWizard
- AppearanceScreen
- Row
- CollectionScreenTest.kt
- AccountsScreen
- BackdropTest
- ManualPurchase
- ThailandBankTest (модуль)
- Boards (модуль)
- ReceiptSaver
- BankTransferTest.kt
- PriceDiscountTest
- SmartClassificationTest.kt
- TravelStage3Test.kt
- money
- SmartClassification171Test.kt
- PriceIntel
- LogicTest.kt
- BankSafetyTest (модуль)
- TripStatus
- GameLevelsTest
- TripEntity
- RestoreIssues
- ThemesTest.kt
- .afterSave
- PurposeDailyTest.kt
- Updater
- TravelReceiptTest.kt
- Integrity (модуль)
- SmoothPerfTest
- .rate
- MerchantTypes
- Quad
- ReceiptItem
- Setup
- Entities.kt
- ci.yml (модуль)
- release.yml (модуль)
- release.yml (модуль)
- Progress (модуль)
- PrefsBackup
- GoogleAuth.kt
- Block5Test
- release-candidate.yml (модуль)
- .add
- ZeniActivity.kt
- Status
- ci.yml (модуль)
- .observations
- rollback.yml (модуль)
- rollback.yml (модуль)
- IconLook
- Basis
- .norm
- ProgressPerfTest.kt
- Backdrop
- SheetGuardTest
- ProgressWrappedTest
- ReceiptStuckTest.kt
- SmartReview.kt
- SubMode
- AccountEntity
- release-candidate.yml (модуль)
- rollback.yml (модуль)
- Target
- DailyTest
- .cards
- .load
- release-candidate.yml (модуль)
- SheetRows
- InboxCard
- RateEntity
- Analysis
- Http
- CategoryEntity
- GameRefsTest
- .of
- MoneySafetyTest.kt
- WrappedScreen.kt
- TripRules
- CustomIcons.kt
- PushLogCardScreen
- ReceiptDateTest.kt
- ReceiptQueue
- RecognitionLog
- SyncWorker
- PushStep
- GoogleTest
- AppDb
- WrappedScreen.kt
- backdrop_slices.py
- runblocking
- RFilter
- runblocking
- RepeatOperationTest
- .lastChange
- jsonobject
- TripIncomeTest
- NewTripDialog
- .post
- Status
- UnifiedLookTest.kt
- StatusScreen
- SyncStatusTest
- Lvl
- Fail
- .get
- Dir
- Callback
- CategoryEntity
- SaveBanner
- TableVaultTest
- PreviewMode
- .dupDecisions_persistById_reofferAfterChange_survivesBackup
- CategoryStatus
- ReceiptPlan.kt
- Kind
- Header
- TripDetail

## God Nodes (most connected - your core abstractions)
1. `MonetaDao` - 188 edges
2. `Text` - 179 edges
3. `OperationEntity` - 169 edges
4. `CategoryEntity` - 151 edges
5. `AccountEntity` - 130 edges
6. `Row` - 125 edges
7. `ReceiptEntity` - 89 edges
8. `ReceiptItem` - 81 edges
9. `money()` - 72 edges
10. `MonetaApp` - 59 edges

## Surprising Connections (you probably didn't know these)
- `AddScreen()` --calls--> `isExpression()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/AddScreen.kt → moneta/src/main/java/com/kurmashev/moneta/data/Logic.kt
- `AddScreen()` --calls--> `run()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/AddScreen.kt → moneta/src/main/java/com/kurmashev/moneta/google/GoogleSync.kt
- `GoogleScreen()` --calls--> `run()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/GoogleScreen.kt → moneta/src/main/java/com/kurmashev/moneta/google/GoogleSync.kt
- `ImportScreen()` --calls--> `run()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/ImportScreen.kt → moneta/src/main/java/com/kurmashev/moneta/google/GoogleSync.kt
- `ManualPurchaseScreen()` --calls--> `run()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/ManualPurchaseScreen.kt → moneta/src/main/java/com/kurmashev/moneta/google/GoogleSync.kt

## Import Cycles
- None detected.

## Communities (174 total, 63 thin omitted)

### Community 0 - "SheetFormat"
Cohesion: 0.19
Nodes (4): SheetFormat, Pal, SheetDef, SheetInfo

### Community 1 - "startOfDay"
Cohesion: 0.07
Nodes (26): BudgetState, RecurringEntity, orderByUsage(), range(), rootMap(), startOfDay(), Recurring, Recorded (+18 more)

### Community 2 - "Backdrop.kt"
Cohesion: 0.13
Nodes (8): backdrop(), BackdropAnchor, backdropList(), backdropRoot(), rememberSegs(), rootPage(), SeenSizes, Segs

### Community 3 - ".afterOpen"
Cohesion: 0.17
Nodes (4): ControlTotals, MigrationGuard, Gen, Report

### Community 4 - "База Room и журнал пушей"
Cohesion: 0.04
Nodes (11): MonetaDao, CatUsage, PushLogEntity, Flow, COMPLETED, IN_PROGRESS, NOT_STARTED, SKIPPED (+3 more)

### Community 6 - "HomeScreen.kt"
Cohesion: 0.07
Nodes (30): AnalyticsScreen(), Card(), Stat(), Title(), budgetColor(), agoShort(), BarHint, CategoryRow() (+22 more)

### Community 7 - "ReceiptAi"
Cohesion: 0.12
Nodes (8): ReceiptAi, AiException, Result, Stats, Tree, ReceiptData, ReceiptWorker, ReceiptTest

### Community 8 - "ImportTest.kt"
Cohesion: 0.09
Nodes (7): ImpOp, ImportParser, ImportResult, ImpTransfer, ParsedImport, XlsxReader, ImportTest

### Community 9 - "BudgetEntity"
Cohesion: 0.16
Nodes (7): Budgets, BudgetEntity, budgetMonths(), budgetStats(), SaveSummary, Lines, QuickSaveTest

### Community 10 - "SheetGuard"
Cohesion: 0.13
Nodes (11): newId(), SheetGuard, OpsInput, OpsPlan, Problem, Side, PHONE, TABLE (+3 more)

### Community 11 - "Хранилище знаний"
Cohesion: 0.08
Nodes (3): KnProductAlias, KnJson, KnowledgeDao

### Community 12 - "DesignSystem.kt"
Cohesion: 0.09
Nodes (30): AccountScreen(), BalanceSpark(), dayLabel(), MiniStat(), AppIconScreen(), DeleteOperationDialog(), fabVisible(), Haptic (+22 more)

### Community 13 - ".process"
Cohesion: 0.07
Nodes (21): PushItemEntity, Fx, Info, PushProcessor, Confirm, ALREADY, INVALID, NO_RATE (+13 more)

### Community 14 - "OnboardingTest"
Cohesion: 0.10
Nodes (3): leftText(), integrityResult(), OnboardingTest

### Community 15 - "Text"
Cohesion: 0.08
Nodes (49): AccountPick, Text, fullName(), AddScreen(), BasicField(), CalculatorDialog(), CatCell(), CategoryPicker() (+41 more)

### Community 16 - "SmartClassifier.kt"
Cohesion: 0.23
Nodes (18): classify(), contextCategory(), d(), Hint, hintFor(), hints(), MerchantHint, merchantHint() (+10 more)

### Community 19 - "GoogleSync.kt"
Cohesion: 0.11
Nodes (26): baseAmount(), copySheet(), create(), email(), ensureLayout(), ensureSpreadsheet(), healTitles(), info() (+18 more)

### Community 20 - ".overview"
Cohesion: 0.11
Nodes (11): Pro, Calc, Group, AVAILABLE, CRYPTO, DEBT, INVEST, OTHER (+3 more)

### Community 21 - "Daily"
Cohesion: 0.11
Nodes (15): Daily, Cell, Day, Line, Mode, ACTIVITY, INCOME, OPS (+7 more)

### Community 24 - "ReceiptEntity"
Cohesion: 0.12
Nodes (18): ReceiptEntity, ReceiptStatus, KnMerchantAlias, KnProduct, Counts, ZeniCollection, Price, ProductCard (+10 more)

### Community 25 - "GeminiCheck.kt"
Cohesion: 0.09
Nodes (20): ApiError, call(), classify(), Outcome, API_DISABLED, BAD_KEY, BILLING, EMPTY (+12 more)

### Community 26 - "Доски (Boards)"
Cohesion: 0.13
Nodes (7): Area, Board, Boards, Input, ChartSpec, NumFmt, Styled

### Community 28 - "KnowledgeTest"
Cohesion: 0.11
Nodes (3): KnowledgeTest, Callback, Callback

### Community 29 - "AppIconTest.kt"
Cohesion: 0.18
Nodes (3): AppIcons, Variant, AppIconTest

### Community 31 - "Приёмка и сохранение чеков"
Cohesion: 0.14
Nodes (6): Outcome, AlreadySaved, Error, NoRate, Saved, AcceptanceTest

### Community 32 - "CandlesScreen"
Cohesion: 0.10
Nodes (21): Candle, Candles, RateBook, PeriodType, DAY, MONTH, PERIOD, WEEK (+13 more)

### Community 33 - "BackupSafety"
Cohesion: 0.12
Nodes (7): Backup, BackupSafety, Counts, Head, Preview, Slot, BackupSafetyTest

### Community 34 - "StatusEngine"
Cohesion: 0.08
Nodes (28): StatusEngine, Check, Group, AI, APP, BACKUP, BANK, DATA (+20 more)

### Community 35 - "GameOverlay.kt"
Cohesion: 0.09
Nodes (3): Banner, GameQueue, parseRate()

### Community 39 - ".classify"
Cohesion: 0.08
Nodes (9): Classifier, TxType, EXPENSE, INCOME, UNKNOWN, BankFxTest, ClassifierTest, KindsTest (+1 more)

### Community 40 - "ReceiptCamera.kt"
Cohesion: 0.04
Nodes (3): Shot, DupCount, receiptStatusText()

### Community 41 - "OperationEntity"
Cohesion: 0.09
Nodes (9): TransferEntity, OpConvert, Preview, Input, PushLinkEntity, TransferRouteEntity, TransferSave, shownStatus() (+1 more)

### Community 44 - "SetupWizard"
Cohesion: 0.21
Nodes (19): Seed, applyBase(), Bullet(), CheckLine(), CurrencyStep(), fieldColors(), Found, GeminiStep() (+11 more)

### Community 45 - "AppearanceScreen"
Cohesion: 0.17
Nodes (13): AppearanceScreen(), HeaderArtCard(), Mini(), Preview(), Segmented(), ThemeCard(), AppIconImage(), IconCard() (+5 more)

### Community 46 - "Row"
Cohesion: 0.09
Nodes (46): Row, Progress, CardRow(), ColChip(), CollectionError(), CollectionList(), CollectionScreen(), day() (+38 more)

### Community 48 - "AccountsScreen"
Cohesion: 0.10
Nodes (21): rememberBackdropAnchor(), DeletedAccountsDialog(), restoreAccount(), ExportDialog(), rememberTotal(), AccountDialog(), AccountGroups, AccountRow() (+13 more)

### Community 50 - "ManualPurchase"
Cohesion: 0.13
Nodes (9): ManualPurchase, Line, Match, Plan, Result, Error, NoRate, Saved (+1 more)

### Community 52 - "Boards (модуль)"
Cohesion: 0.12
Nodes (17): St, BOLD, CARD, CARD_LABEL, CARD_SUB, CARD_VALUE, HEAD, HEAD_R (+9 more)

### Community 53 - "ReceiptSaver"
Cohesion: 0.23
Nodes (6): OperationEntity, ReceiptSaver, AddPlan, DeletePlan, Draft, RemovePlan

### Community 58 - "money"
Cohesion: 0.13
Nodes (25): calc(), clean(), Currency, CustomPeriod, dayTitle(), isExpression(), money(), moneyRaw() (+17 more)

### Community 59 - "SmartClassification171Test.kt"
Cohesion: 0.09
Nodes (11): Currency, ReceiptMath, Check, Doc, ItemMoney, Option, Status, AMBIGUOUS (+3 more)

### Community 60 - "PriceIntel"
Cohesion: 0.20
Nodes (10): PriceIntel, Assortment, Check, Delta, Obs, Price, Source, MANUAL (+2 more)

### Community 61 - "LogicTest.kt"
Cohesion: 0.05
Nodes (21): Analytics, Delta, Merchant, Summary, Retention, Export, balances(), DateRange (+13 more)

### Community 63 - "TripStatus"
Cohesion: 0.26
Nodes (5): TripStatus, State, ACTIVE, FINISHED, PLANNED

### Community 64 - "GameLevelsTest"
Cohesion: 0.09
Nodes (8): GameFx, Ev, Ach, Batch, Level, Rank, GameLaddersTest, GameLevelsTest

### Community 65 - "TripEntity"
Cohesion: 0.21
Nodes (6): TripEntity, Suggestion, TripStats, Summary, TripTables, tripDays()

### Community 67 - "ThemesTest.kt"
Cohesion: 0.13
Nodes (6): ZC, themeIdOf(), cellBg(), dayTextColor(), heat(), ThemesTest

### Community 68 - ".afterSave"
Cohesion: 0.08
Nodes (25): KnLog, KnRule, KnTaxon, RuleScope, KnIntegrity, Issue, Level, ERROR (+17 more)

### Community 69 - "PurposeDailyTest.kt"
Cohesion: 0.16
Nodes (3): Purpose, PurposeDialog(), PurposeDailyTest

### Community 70 - "Updater"
Cohesion: 0.23
Nodes (4): UpdateDialog(), Release, Updater, UpdaterTest

### Community 72 - "Integrity (модуль)"
Cohesion: 0.17
Nodes (8): Integrity, Issue, Level, ERROR, INFO, OK, WARN, Money

### Community 73 - "SmoothPerfTest"
Cohesion: 0.05
Nodes (20): OpsFeed, Day, Input, Result, OpsQuery, SecretStore, State, ENCRYPTED (+12 more)

### Community 75 - "MerchantTypes"
Cohesion: 0.18
Nodes (12): MerchantTypes, Ctx, CLOTHING, COSMETICS, ELECTRONICS, FOOD_SERVICE, GROCERY, OTHER (+4 more)

### Community 76 - "Quad"
Cohesion: 0.06
Nodes (19): Frame, Pt, Quad, ReceiptFinder, ReceiptTracker, reset(), sensorPoint(), update() (+11 more)

### Community 77 - "ReceiptItem"
Cohesion: 0.23
Nodes (3): ReceiptTables, ReceiptItem, ReceiptsFromSheetTest

### Community 78 - "Setup"
Cohesion: 0.15
Nodes (6): Setup, DayPart, DAY, EVENING, MORNING, NIGHT

### Community 79 - "Entities.kt"
Cohesion: 0.13
Nodes (9): Content, AccountKind, MerchantRuleEntity, Source, SourceRuleEntity, Importer, OldLinks, RuleIssues (+1 more)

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
Nodes (27): Achievement, has(), historyOps(), HistoryReport, ladder(), LadderDef, Level, level() (+19 more)

### Community 88 - "release-candidate.yml (модуль)"
Cohesion: 0.13
Nodes (14): concurrency, cancel-in-progress, group, ref, jobs, name, on, workflow_dispatch (+6 more)

### Community 91 - "Status"
Cohesion: 0.25
Nodes (8): Status, AMBIGUOUS, CONFIRM, DAMAGED, KNOWN, MISSING, RECOGNIZED, UNREADABLE

### Community 92 - "ci.yml (модуль)"
Cohesion: 0.14
Nodes (14): jobs, tests, if, name, run, uses, with, runs-on (+6 more)

### Community 94 - "rollback.yml (модуль)"
Cohesion: 0.15
Nodes (12): concurrency, cancel-in-progress, group, jobs, rollback, name, permissions, contents (+4 more)

### Community 95 - "rollback.yml (модуль)"
Cohesion: 0.15
Nodes (13): GH_TOKEN, TO, steps, env, if, name, run, uses (+5 more)

### Community 96 - "IconLook"
Cohesion: 0.07
Nodes (17): Contrast, Hsl, Hsv, IconLook, IconLibrary, Group, Item, StudioPrefs (+9 more)

### Community 97 - "Basis"
Cohesion: 0.20
Nodes (10): Basis, GEMINI, GROUP, HISTORY, MANUAL, MERCHANT, NONE, RULE (+2 more)

### Community 98 - ".norm"
Cohesion: 0.08
Nodes (18): KnStatus, KnText, Measures, MerchantMatcher, Match, Ambiguous, Known, New (+10 more)

### Community 100 - "Backdrop"
Cohesion: 0.19
Nodes (5): BackdropSection(), Backdrop, Bg, Cfg, Layout

### Community 105 - "SmartReview.kt"
Cohesion: 0.23
Nodes (14): ZeniSheet(), AnswerRow(), BulkCard(), CheckNewSheet(), ItemDetails(), itemKey(), MathCard(), ProposalCard() (+6 more)

### Community 106 - "SubMode"
Cohesion: 0.25
Nodes (8): SubMode, ASK, MERCHANT, NONE, RULES, TYPE, SubSuggestion, subSuggestion()

### Community 107 - "AccountEntity"
Cohesion: 0.09
Nodes (18): AccountEntity, OpType, AccountMatch, Hit, Parsed, TxKind, CASHBACK, FEE (+10 more)

### Community 108 - "release-candidate.yml (модуль)"
Cohesion: 0.20
Nodes (10): GH_TOKEN, rc, environment, runs-on, steps, timeout-minutes, env, name (+2 more)

### Community 109 - "rollback.yml (модуль)"
Cohesion: 0.20
Nodes (10): default, description, type, dry_run, to, on, workflow_dispatch, description (+2 more)

### Community 110 - "Target"
Cohesion: 0.10
Nodes (20): Target, APPEARANCE, BANKS, BATTERY, CURRENCY, DEVICE_SECURITY, GEMINI, GEMINI_RECHECK (+12 more)

### Community 112 - ".cards"
Cohesion: 0.12
Nodes (12): Wrapped, Card, Period, Span, ALL, DAY, MONTH, QUARTER (+4 more)

### Community 113 - ".load"
Cohesion: 0.16
Nodes (4): Appearance, HeaderArt, Art, HeaderArtTest

### Community 114 - "release-candidate.yml (модуль)"
Cohesion: 0.22
Nodes (9): with, cache-read-only, distribution, fetch-depth, java-version, name, path, ref (+1 more)

### Community 115 - "SheetRows"
Cohesion: 0.18
Nodes (3): SheetRows, CatStats, TripSheet

### Community 116 - "InboxCard"
Cohesion: 0.19
Nodes (10): evalExpr(), BudgetBar(), BudgetCard(), BudgetDialog(), BudgetsScreen(), ConfirmDialog(), FieldError(), FormCheck (+2 more)

### Community 117 - "RateEntity"
Cohesion: 0.09
Nodes (10): BaseCurrency, DayRate, JournalNotSaved, Outcome, Blocked, Done, Unconfirmed, RateEntity (+2 more)

### Community 120 - "CategoryEntity"
Cohesion: 0.19
Nodes (3): NoRate, Special, TagsToSubs

### Community 122 - ".of"
Cohesion: 0.31
Nodes (4): DeletePreview, Effect, Info, DeleteConfirmTest

### Community 124 - "WrappedScreen.kt"
Cohesion: 0.06
Nodes (4): at(), corners(), dot(), mix()

### Community 125 - "TripRules"
Cohesion: 0.19
Nodes (6): TripRules, Exclusions, Mode, AUTO, MANUAL, SMART

### Community 126 - "CustomIcons.kt"
Cohesion: 0.10
Nodes (10): Art, ArtIcon(), CustomIcon(), IconFiles, L, path(), WalletRedMint(), cardPart() (+2 more)

### Community 127 - "PushLogCardScreen"
Cohesion: 0.24
Nodes (9): PushStatus, Compare(), Field(), kindLabel(), LogRow(), PushLogCardScreen(), PushLogScreen(), statusColor() (+1 more)

### Community 129 - "ReceiptQueue"
Cohesion: 0.13
Nodes (7): ReceiptQueue, Added, Duplicate, Ok, Similar, NetworkCallback, ReceiptSweepWorker

### Community 134 - "SyncWorker"
Cohesion: 0.09
Nodes (6): SyncWorker, Observer, MonetaTheme(), Tab, ZeniActivity, AuthenticationCallback

### Community 137 - "PushStep"
Cohesion: 0.31
Nodes (3): hasPushAccess(), PushStep(), StatusCenter

### Community 139 - "AppDb"
Cohesion: 0.12
Nodes (14): AppDb, KnMerchant, Knowledge, MerchantIdentity, Candidate, Resolution, MerchantName, ReceiptMerchant (+6 more)

### Community 140 - "WrappedScreen.kt"
Cohesion: 0.05
Nodes (6): BudgetWatcher, RecurringWorker, Store, KeepAliveService, PushListener, MonetaWidget

### Community 143 - "RFilter"
Cohesion: 0.33
Nodes (6): RFilter, ALL, ARCHIVE, ERR, REVIEW, WORK

### Community 144 - "runblocking"
Cohesion: 0.12
Nodes (10): MerchantDirectory, Entry, Source, BANK, HISTORY, KNOWN, MerchantPick, MerchantPicker() (+2 more)

### Community 145 - "RepeatOperationTest"
Cohesion: 0.24
Nodes (4): QuickInput, Repeat, Template, RepeatOperationTest

### Community 147 - "jsonobject"
Cohesion: 0.12
Nodes (5): KnowledgeBackup, Check, Entry, Manifest, Report

### Community 149 - "NewTripDialog"
Cohesion: 0.25
Nodes (6): Country, isoOfFlag(), NewTripDialog(), pickDay(), TripDatesDialog(), zonesOf()

### Community 150 - ".post"
Cohesion: 0.25
Nodes (3): SaveFeedback, Event, SaveSound

### Community 152 - "Status"
Cohesion: 0.25
Nodes (8): Status, DOWN, FIRST_IN_STORE, NEW_PRODUCT, NO_PRICE, SAME, UNKNOWN_PRODUCT, UP

### Community 155 - "StatusScreen"
Cohesion: 0.13
Nodes (16): Section(), healthLines(), ReadinessRing(), ringColor(), shortName(), StatusCheckRow(), ActionRow(), ago() (+8 more)

### Community 157 - "Lvl"
Cohesion: 0.40
Nodes (5): Lvl, BAD, INFO, OK, WARN

### Community 158 - "Fail"
Cohesion: 0.29
Nodes (7): Fail, BAD_KEY, BAD_RESPONSE, MODEL, NETWORK, OVERLOADED, QUOTA

### Community 161 - "Dir"
Cohesion: 0.50
Nodes (4): Dir, DOWN, SAME, UP

### Community 165 - "CategoryEntity"
Cohesion: 0.25
Nodes (10): CategoryEntity, CatMatch, Pick, GroupVote, groupVote(), Agree, Conflict, None (+2 more)

### Community 169 - "PreviewMode"
Cohesion: 0.40
Nodes (5): PreviewMode, HOME, LIST, LOCK, SPLASH

### Community 172 - "CategoryStatus"
Cohesion: 0.21
Nodes (8): CategoryStatus, CONFIRM, KNOWN, PROPOSED, ProductStatus, AMBIGUOUS, KNOWN, NEW

### Community 174 - "ReceiptPlan.kt"
Cohesion: 0.31
Nodes (8): build(), Line, mixedTrips(), Mode, CATEGORIES, ITEMS, ONE, plain()

### Community 181 - "Kind"
Cohesion: 0.22
Nodes (9): Kind, BASE, CONFLICT, DUPLICATE, HEADER, MASS_EDIT, MISSING, ROWS (+1 more)

### Community 183 - "Header"
Cohesion: 0.40
Nodes (5): Header, EMPTY, NONE, OK, SHIFTED

### Community 184 - "TripDetail"
Cohesion: 0.18
Nodes (13): tripDates(), TripRow(), TripSheet(), tripStateColor(), ActionRow(), flagOf(), MiniStat(), ModeDialog() (+5 more)

## Knowledge Gaps
- **253 isolated node(s):** `NEW`, `SURE`, `MAYBE`, `Auto`, `Picked` (+248 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 677 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **63 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `CategoryEntity` connect `CategoryEntity` to `startOfDay`, `База Room и журнал пушей`, `HomeScreen.kt`, `BudgetEntity`, `.process`, `Text`, `SmartClassifier.kt`, `SheetSyncTest`, `AppDb`, `.overview`, `Daily`, `GameBlockTest`, `InsightsTest`, `ReceiptEntity`, `Доски (Boards)`, `.handle`, `Приёмка и сохранение чеков`, `CatMatchTest`, `.classify`, `OperationEntity`, `ContextClassificationTest`, `MoneySafetyTest`, `Row`, `CollectionScreenTest.kt`, `ManualPurchase`, `ThailandBankTest (модуль)`, `BankTransferTest.kt`, `SmartClassificationTest.kt`, `TravelStage3Test.kt`, `money`, `LogicTest.kt`, `BankSafetyTest (модуль)`, `GameLevelsTest`, `TripEntity`, `.afterSave`, `PurposeDailyTest.kt`, `TravelReceiptTest.kt`, `Integrity (модуль)`, `SmoothPerfTest`, `ReceiptItem`, `Entities.kt`, `Progress (модуль)`, `Block5Test`, `IconLook`, `ProgressPerfTest.kt`, `SheetGuardTest`, `ProgressWrappedTest`, `SmartReview.kt`, `SubMode`, `DailyTest`, `.cards`, `SheetRows`, `RateEntity`, `CategoryEntity`, `GameRefsTest`, `.of`, `TripRules`, `GoogleTest`, `AppDb`, `WrappedScreen.kt`, `runblocking`, `RepeatOperationTest`?**
  _High betweenness centrality (0.136) - this node is a cross-community bridge._
- **Are the 177 inferred relationships involving `Text` (e.g. with `AccountScreen()` and `BalanceSpark()`) actually correct?**
  _`Text` has 177 INFERRED edges - model-reasoned connections that need verification._
- **What connects `NEW`, `SURE`, `MAYBE` to the rest of the system?**
  _253 weakly-connected nodes found - possible missing edges._
- **Should `startOfDay` be split into smaller, more focused modules?**
  _Cohesion score 0.0693815987933635 - nodes in this community are weakly interconnected._
- **Why does `AccountEntity` connect `AccountEntity` to `База Room и журнал пушей`, `.process`, `Text`, `SheetSyncTest`, `AppDb`, `.overview`, `GameBlockTest`, `Доски (Boards)`, `.handle`, `Приёмка и сохранение чеков`, `.classify`, `OperationEntity`, `ContextClassificationTest`, `MoneySafetyTest`, `CollectionScreenTest.kt`, `AccountsScreen`, `ManualPurchase`, `ThailandBankTest (модуль)`, `ReceiptSaver`, `BankTransferTest.kt`, `PriceDiscountTest`, `SmartClassificationTest.kt`, `TravelStage3Test.kt`, `money`, `LogicTest.kt`, `BankSafetyTest (модуль)`, `GameLevelsTest`, `TripEntity`, `TravelReceiptTest.kt`, `Integrity (модуль)`, `SmoothPerfTest`, `ReceiptItem`, `Entities.kt`, `Block5Test`, `ProgressPerfTest.kt`, `SheetGuardTest`, `ProgressWrappedTest`, `SheetRows`, `RateEntity`, `CategoryEntity`, `GameRefsTest`, `.of`, `PushLogCardScreen`, `GoogleTest`, `AppDb`, `WrappedScreen.kt`, `runblocking`, `RepeatOperationTest`, `TripIncomeTest`, `NewTripDialog`?**
  _High betweenness centrality (0.081) - this node is a cross-community bridge._
- **Are the 35 inferred relationships involving `OperationEntity` (e.g. with `.apply()` and `AddScreen()`) actually correct?**
  _`OperationEntity` has 35 INFERRED edges - model-reasoned connections that need verification._
- **Should `Backdrop.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.12807881773399016 - nodes in this community are weakly interconnected._