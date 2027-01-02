# Graph Report - notiflog  (2027-01-02)

## Corpus Check
- 228 files · ~309,895 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 31 file(s) not represented in the graph (top: .xml 22, (none) 2, .properties 2)

## Summary
- 4415 nodes · 14212 edges · 186 communities (115 shown, 71 thin omitted)
- Extraction: 91% EXTRACTED · 9% INFERRED · 0% AMBIGUOUS · INFERRED: 1218 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `83a7e80a`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- SheetFormat
- CategoryEntity
- Backdrop.kt
- AppRoot
- База Room и журнал пушей
- AddScreen.kt
- HomeScreen
- ReceiptAi
- Import.kt
- QuickSaveTest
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
- ZeniScreens.kt
- .afterSave
- InsightsTest
- Коллекция товаров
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
- HomeScreen.kt
- Репозиторий знаний
- CatMatchTest
- .classify
- ReceiptCamera.kt
- OperationEntity
- ContextClassificationTest
- MoneySafetyTest
- SetupWizard
- .kn
- Row
- CollectionScreenTest.kt
- AccountsScreen
- BackdropTest
- ManualPurchase
- ThailandBankTest (модуль)
- Boards (модуль)
- ReceiptSaver
- BankTransferTest.kt
- ProductSplitTest.kt
- SmartClassificationTest.kt
- TravelStage3Test.kt
- money
- SmartClassification171Test.kt
- PriceIntel
- DesignPolishTest (модуль)
- BankSafetyTest (модуль)
- TripEntity
- GameLevelsTest
- .clear
- RestoreIssues
- ThemesTest.kt
- KnTaxon
- GameBlockTest
- Updater
- TravelReceiptTest.kt
- Integrity (модуль)
- SmoothPerfTest
- .rate
- MerchantTypes
- Quad
- ReceiptItem
- Setup
- .restore
- ci.yml (модуль)
- release.yml (модуль)
- release.yml (модуль)
- Progress (модуль)
- applicationprovider
- GoogleAuth.kt
- Block5Test
- release-candidate.yml (модуль)
- .add
- ZeniActivity.kt
- Status
- ci.yml (модуль)
- LogicTest.kt
- rollback.yml (модуль)
- rollback.yml (модуль)
- IconLook
- Basis
- .norm
- MerchantPicker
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
- SecretStore
- Analysis
- Http
- CategoryEntity
- GameRefsTest
- .of
- applicationprovider
- WrappedScreen.kt
- TripRules
- CustomIcons.kt
- BankFxTest
- ReceiptDateTest.kt
- ReceiptQueue
- RecognitionLog
- SyncWorker
- PushStep
- GoogleTest
- .resolve
- WrappedScreen.kt
- backdrop_slices.py
- runblocking
- RFilter
- MerchantSelectorTest
- RepeatOperationTest
- Test
- .restore
- TripIncomeTest
- ImportScreen
- Classifier
- PushTest.kt
- ImportTest.kt
- UnifiedLookTest.kt
- .start
- StatusScreen
- SyncStatusTest
- Lvl
- Kind
- KnMerchant
- .k
- CollectionScreenTest.kt
- .title
- Callback
- .find
- groupVote
- Live
- Recurring
- TableVaultTest
- PreviewMode
- CollectionTest
- .dupDecisions_persistById_reofferAfterChange_survivesBackup
- CategoryStatus
- ProductStatus
- ReceiptPlan.kt
- .deltas
- Classifier
- Export
- XlsxReader
- Kind
- QuickInput
- Header
- tripStateColor
- FormCheckTest.kt

## God Nodes (most connected - your core abstractions)
1. `MonetaDao` - 184 edges
2. `Text` - 179 edges
3. `OperationEntity` - 166 edges
4. `CategoryEntity` - 150 edges
5. `AccountEntity` - 128 edges
6. `Row` - 125 edges
7. `ReceiptEntity` - 89 edges
8. `ReceiptItem` - 81 edges
9. `money()` - 72 edges
10. `MonetaApp` - 58 edges

## Surprising Connections (you probably didn't know these)
- `CatIcon()` --calls--> `isCustomIcon()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/HomeScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/CustomIcons.kt
- `AddScreen()` --calls--> `isExpression()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/AddScreen.kt → moneta/src/main/java/com/kurmashev/moneta/data/Logic.kt
- `AppearanceScreen()` --calls--> `Text`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/AppearanceScreen.kt → moneta/src/main/java/com/kurmashev/moneta/data/GeminiCheck.kt
- `AppearanceScreen()` --calls--> `AppIconImage()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/AppearanceScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/AppIcons.kt
- `AppearanceScreen()` --calls--> `IconStyleSettings()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/AppearanceScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/IconStudio.kt

## Import Cycles
- None detected.

## Communities (186 total, 71 thin omitted)

### Community 0 - "SheetFormat"
Cohesion: 0.18
Nodes (4): SheetFormat, Pal, SheetDef, SheetInfo

### Community 1 - "CategoryEntity"
Cohesion: 0.09
Nodes (17): BudgetState, BudgetEntity, CategoryEntity, PushItemEntity, RateEntity, ReceiptEntity, ReceiptStatus, RecurringEntity (+9 more)

### Community 2 - "Backdrop.kt"
Cohesion: 0.12
Nodes (8): backdrop(), BackdropAnchor, backdropList(), backdropRoot(), rememberSegs(), rootPage(), SeenSizes, Segs

### Community 3 - "AppRoot"
Cohesion: 0.10
Nodes (17): calc(), AnalyticsScreen(), Card(), Stat(), Title(), CandlesScreen(), Cell(), StatLine() (+9 more)

### Community 4 - "База Room и журнал пушей"
Cohesion: 0.04
Nodes (10): MonetaDao, CatUsage, PushLogEntity, Flow, COMPLETED, IN_PROGRESS, NOT_STARTED, SKIPPED (+2 more)

### Community 5 - "AddScreen.kt"
Cohesion: 0.11
Nodes (8): EditReq, plural(), toColor(), fmtQty(), MerchantField(), DupCount, receiptStatusText(), UpdateState

### Community 6 - "HomeScreen"
Cohesion: 0.15
Nodes (25): CategoryScreen(), CategoryRow(), CatIcon(), CatSlice, Chip(), CurrencyChips(), DateBox(), DistributionBar() (+17 more)

### Community 7 - "ReceiptAi"
Cohesion: 0.11
Nodes (15): ReceiptAi, AiException, Fail, BAD_KEY, BAD_RESPONSE, MODEL, NETWORK, OVERLOADED (+7 more)

### Community 8 - "Import.kt"
Cohesion: 0.19
Nodes (5): ImpOp, ImportParser, ImportResult, ImpTransfer, ParsedImport

### Community 10 - "SheetGuard"
Cohesion: 0.15
Nodes (12): newId(), pull(), SheetGuard, OpsInput, OpsPlan, Problem, Side, PHONE (+4 more)

### Community 12 - "DesignSystem.kt"
Cohesion: 0.08
Nodes (39): AppIconImage(), AppIconScreen(), IconCard(), IconPreview(), ZeniLogo(), SortToggle(), DeleteOperationDialog(), fabVisible() (+31 more)

### Community 13 - ".process"
Cohesion: 0.07
Nodes (18): Source, Fx, PushProcessor, Confirm, ALREADY, INVALID, NO_RATE, SAVED (+10 more)

### Community 15 - "Text"
Cohesion: 0.09
Nodes (45): Country, Text, fullName(), orderByUsage(), rootMap(), AddScreen(), BasicField(), CalculatorDialog() (+37 more)

### Community 16 - "SmartClassifier.kt"
Cohesion: 0.19
Nodes (21): classify(), compatible(), contextCategory(), d(), Hint, hintFor(), hints(), MerchantHint (+13 more)

### Community 18 - "AppDb"
Cohesion: 0.09
Nodes (3): AppDb, lastCategory(), FullRestoreTest

### Community 19 - "GoogleSync.kt"
Cohesion: 0.11
Nodes (25): copySheet(), create(), email(), ensureLayout(), ensureSpreadsheet(), healTitles(), info(), opsPrint() (+17 more)

### Community 20 - ".overview"
Cohesion: 0.10
Nodes (12): Budgets, Pro, Calc, Group, AVAILABLE, CRYPTO, DEBT, INVEST (+4 more)

### Community 21 - "ZeniScreens.kt"
Cohesion: 0.06
Nodes (38): Daily, Cell, Day, Line, Mode, ACTIVITY, INCOME, OPS (+30 more)

### Community 22 - ".afterSave"
Cohesion: 0.16
Nodes (12): KnRule, RuleScope, Learning, Decision, ProductChoice, Report, RuleEngine, Decision (+4 more)

### Community 24 - "Коллекция товаров"
Cohesion: 0.27
Nodes (10): KnProduct, ZeniCollection, Price, ProductCard, ProductRow, Stats, StoreCard, StoreCmp (+2 more)

### Community 25 - "GeminiCheck.kt"
Cohesion: 0.09
Nodes (20): ApiError, call(), classify(), Outcome, API_DISABLED, BAD_KEY, BILLING, EMPTY (+12 more)

### Community 26 - "Доски (Boards)"
Cohesion: 0.14
Nodes (7): Area, Board, Boards, Input, ChartSpec, NumFmt, Styled

### Community 28 - "KnowledgeTest"
Cohesion: 0.08
Nodes (7): ControlTotals, MigrationGuard, Gen, Report, KnowledgeTest, Callback, Callback

### Community 29 - "AppIconTest.kt"
Cohesion: 0.18
Nodes (3): AppIcons, Variant, AppIconTest

### Community 32 - "CandlesScreen"
Cohesion: 0.14
Nodes (13): Candle, Candles, PeriodType, DAY, MONTH, PERIOD, WEEK, YEAR (+5 more)

### Community 33 - "BackupSafety"
Cohesion: 0.13
Nodes (6): BackupSafety, Counts, Head, Preview, Slot, BackupSafetyTest

### Community 34 - "StatusEngine"
Cohesion: 0.09
Nodes (26): StatusEngine, Check, Group, AI, APP, BACKUP, BANK, DATA (+18 more)

### Community 35 - "GameOverlay.kt"
Cohesion: 0.08
Nodes (3): Banner, GameQueue, parseRate()

### Community 36 - "HomeScreen.kt"
Cohesion: 0.05
Nodes (6): dayLabel(), SparkMode, agoShort(), BarHint, plural(), dayShort()

### Community 38 - "CatMatchTest"
Cohesion: 0.22
Nodes (3): CatMatch, Pick, CatMatchTest

### Community 40 - "ReceiptCamera.kt"
Cohesion: 0.04
Nodes (11): SaveSummary, Lines, ratio(), Shot, SaveFeedback, Event, SaveSound, at() (+3 more)

### Community 41 - "OperationEntity"
Cohesion: 0.09
Nodes (11): RateBook, OperationEntity, OpConvert, Preview, PushLinkEntity, TransferRouteEntity, Repeat, TransferSave (+3 more)

### Community 44 - "SetupWizard"
Cohesion: 0.21
Nodes (19): Seed, applyBase(), Bullet(), CheckLine(), CurrencyStep(), fieldColors(), Found, GeminiStep() (+11 more)

### Community 45 - ".kn"
Cohesion: 0.20
Nodes (3): MerchantName, ReceiptMerchant, RememberSpellingCard()

### Community 46 - "Row"
Cohesion: 0.12
Nodes (31): PushStatus, Row, AppearanceScreen(), HeaderArtCard(), Mini(), Preview(), Segmented(), ThemeCard() (+23 more)

### Community 48 - "AccountsScreen"
Cohesion: 0.16
Nodes (14): rememberBackdropAnchor(), DeletedAccountsDialog(), restoreAccount(), ExportDialog(), AccountDialog(), AccountGroups, AccountRow(), AccountsScreen() (+6 more)

### Community 50 - "ManualPurchase"
Cohesion: 0.22
Nodes (8): ManualPurchase, Line, Match, Plan, Result, Error, NoRate, Saved

### Community 51 - "ThailandBankTest (модуль)"
Cohesion: 0.18
Nodes (3): Info, ReceiptBankMatch, ThailandBankTest

### Community 52 - "Boards (модуль)"
Cohesion: 0.12
Nodes (17): St, BOLD, CARD, CARD_LABEL, CARD_SUB, CARD_VALUE, HEAD, HEAD_R (+9 more)

### Community 53 - "ReceiptSaver"
Cohesion: 0.15
Nodes (10): ReceiptSaver, AddPlan, DeletePlan, Draft, Outcome, AlreadySaved, Error, NoRate (+2 more)

### Community 55 - "ProductSplitTest.kt"
Cohesion: 0.17
Nodes (4): KnProductAlias, ProductSplit, Result, ProductSplitTest

### Community 58 - "money"
Cohesion: 0.11
Nodes (29): clean(), Currency, CustomPeriod, dayTitle(), isExpression(), money(), moneyRaw(), moneyShort() (+21 more)

### Community 59 - "SmartClassification171Test.kt"
Cohesion: 0.09
Nodes (11): Currency, ReceiptMath, Check, Doc, ItemMoney, Option, Status, AMBIGUOUS (+3 more)

### Community 60 - "PriceIntel"
Cohesion: 0.07
Nodes (24): PriceIntel, Assortment, Check, Delta, Dir, DOWN, SAME, UP (+16 more)

### Community 61 - "DesignPolishTest (модуль)"
Cohesion: 0.17
Nodes (5): balanceSteps(), BalStep, GroupDigits, OffsetMapping, DesignPolishTest

### Community 63 - "TripEntity"
Cohesion: 0.19
Nodes (9): TripEntity, TripStats, Summary, TripStatus, State, ACTIVE, FINISHED, PLANNED (+1 more)

### Community 64 - "GameLevelsTest"
Cohesion: 0.13
Nodes (7): GameFx, Ev, Ach, Batch, Level, Rank, GameLevelsTest

### Community 65 - ".clear"
Cohesion: 0.16
Nodes (12): Wrapped, Card, Period, Span, ALL, DAY, MONTH, QUARTER (+4 more)

### Community 67 - "ThemesTest.kt"
Cohesion: 0.14
Nodes (3): ZC, themeIdOf(), ThemesTest

### Community 68 - "KnTaxon"
Cohesion: 0.16
Nodes (12): KnTaxon, KnIntegrity, Issue, Level, ERROR, OK, WARN, Taxonomy (+4 more)

### Community 69 - "GameBlockTest"
Cohesion: 0.07
Nodes (5): PrefsBackup, Purpose, PurposeDialog(), GameBlockTest, PurposeDailyTest

### Community 70 - "Updater"
Cohesion: 0.23
Nodes (4): UpdateDialog(), Release, Updater, UpdaterTest

### Community 72 - "Integrity (модуль)"
Cohesion: 0.17
Nodes (8): Integrity, Issue, Level, ERROR, INFO, OK, WARN, Money

### Community 73 - "SmoothPerfTest"
Cohesion: 0.06
Nodes (13): OpsFeed, Day, Input, Result, OpsQuery, ReceiptDup, Level, LIKELY (+5 more)

### Community 75 - "MerchantTypes"
Cohesion: 0.17
Nodes (12): MerchantTypes, Ctx, CLOTHING, COSMETICS, ELECTRONICS, FOOD_SERVICE, GROCERY, OTHER (+4 more)

### Community 76 - "Quad"
Cohesion: 0.06
Nodes (15): Frame, Pt, Quad, ReceiptFinder, ReceiptTracker, reset(), sensorPoint(), update() (+7 more)

### Community 78 - "Setup"
Cohesion: 0.16
Nodes (6): Setup, DayPart, DAY, EVENING, MORNING, NIGHT

### Community 79 - ".restore"
Cohesion: 0.13
Nodes (7): Backup, Content, MerchantRuleEntity, SourceRuleEntity, OldLinks, RuleIssues, Issue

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

### Community 93 - "LogicTest.kt"
Cohesion: 0.14
Nodes (8): Retention, BudgetTest, CalcTest, CandlesTest, LogicTest, RetentionTest, SubcategoryTest, TripTablesTest

### Community 94 - "rollback.yml (модуль)"
Cohesion: 0.15
Nodes (12): concurrency, cancel-in-progress, group, jobs, rollback, name, permissions, contents (+4 more)

### Community 95 - "rollback.yml (модуль)"
Cohesion: 0.15
Nodes (13): GH_TOKEN, TO, steps, env, if, name, run, uses (+5 more)

### Community 96 - "IconLook"
Cohesion: 0.05
Nodes (28): Contrast, Hsl, Hsv, IconLook, IconLibrary, Group, Item, StudioPrefs (+20 more)

### Community 97 - "Basis"
Cohesion: 0.20
Nodes (10): Basis, GEMINI, GROUP, HISTORY, MANUAL, MERCHANT, NONE, RULE (+2 more)

### Community 98 - ".norm"
Cohesion: 0.11
Nodes (14): KnText, Measures, MerchantMatcher, Match, Ambiguous, Known, New, Query (+6 more)

### Community 99 - "MerchantPicker"
Cohesion: 0.24
Nodes (9): MerchantDirectory, Entry, Source, BANK, HISTORY, KNOWN, MerchantPick, MerchantPicker() (+1 more)

### Community 100 - "Backdrop"
Cohesion: 0.19
Nodes (5): BackdropSection(), Backdrop, Bg, Cfg, Layout

### Community 105 - "SmartReview.kt"
Cohesion: 0.24
Nodes (13): AnswerRow(), BulkCard(), CheckNewSheet(), ItemDetails(), itemKey(), MathCard(), ProposalCard(), ProposalStyle (+5 more)

### Community 106 - "SubMode"
Cohesion: 0.25
Nodes (6): SubMode, ASK, MERCHANT, NONE, RULES, TYPE

### Community 107 - "AccountEntity"
Cohesion: 0.11
Nodes (9): AccountEntity, OpType, Parsed, PushRouting, Decision, Op, Review, Transfer (+1 more)

### Community 108 - "release-candidate.yml (модуль)"
Cohesion: 0.20
Nodes (10): GH_TOKEN, rc, environment, runs-on, steps, timeout-minutes, env, name (+2 more)

### Community 109 - "rollback.yml (модуль)"
Cohesion: 0.20
Nodes (10): default, description, type, dry_run, to, on, workflow_dispatch, description (+2 more)

### Community 110 - "Target"
Cohesion: 0.10
Nodes (20): Target, APPEARANCE, BANKS, BATTERY, CURRENCY, DEVICE_SECURITY, GEMINI, GEMINI_RECHECK (+12 more)

### Community 113 - ".load"
Cohesion: 0.16
Nodes (4): Appearance, HeaderArt, Art, HeaderArtTest

### Community 114 - "release-candidate.yml (модуль)"
Cohesion: 0.22
Nodes (9): with, cache-read-only, distribution, fetch-depth, java-version, name, path, ref (+1 more)

### Community 115 - "SheetRows"
Cohesion: 0.14
Nodes (4): SheetRows, CatStats, TripSheet, TripTables

### Community 116 - "InboxCard"
Cohesion: 0.22
Nodes (12): evalExpr(), BudgetBar(), BudgetCard(), budgetColor(), BudgetDialog(), BudgetsScreen(), ConfirmDialog(), FieldError() (+4 more)

### Community 117 - "SecretStore"
Cohesion: 0.14
Nodes (7): SecretStore, State, ENCRYPTED, NONE, PLAIN_FALLBACK, UNREADABLE, Prefs

### Community 120 - "CategoryEntity"
Cohesion: 0.16
Nodes (4): Importer, NoRate, Special, TagsToSubs

### Community 122 - ".of"
Cohesion: 0.35
Nodes (4): DeletePreview, Effect, Info, DeleteConfirmTest

### Community 125 - "TripRules"
Cohesion: 0.16
Nodes (7): TripRules, Exclusions, Mode, AUTO, MANUAL, SMART, Suggestion

### Community 126 - "CustomIcons.kt"
Cohesion: 0.08
Nodes (16): Art, ArtIcon(), CustomIcon(), IconFiles, isCustomIcon(), L, path(), WalletRedMint() (+8 more)

### Community 129 - "ReceiptQueue"
Cohesion: 0.13
Nodes (7): Observer, ReceiptQueue, Added, Duplicate, Ok, Similar, NetworkCallback

### Community 134 - "SyncWorker"
Cohesion: 0.10
Nodes (5): SyncWorker, MonetaTheme(), Tab, ZeniActivity, AuthenticationCallback

### Community 137 - "PushStep"
Cohesion: 0.31
Nodes (3): hasPushAccess(), PushStep(), StatusCenter

### Community 139 - ".resolve"
Cohesion: 0.21
Nodes (4): Knowledge, MerchantIdentity, Candidate, Resolution

### Community 140 - "WrappedScreen.kt"
Cohesion: 0.05
Nodes (4): MonetaApp, KeepAliveService, PushListener, MonetaWidget

### Community 142 - "runblocking"
Cohesion: 0.15
Nodes (3): AccountKind, AccountsV9Test, Callback

### Community 143 - "RFilter"
Cohesion: 0.33
Nodes (6): RFilter, ALL, ARCHIVE, ERR, REVIEW, WORK

### Community 147 - ".restore"
Cohesion: 0.16
Nodes (6): KnJson, KnowledgeBackup, Check, Entry, Manifest, Report

### Community 149 - "ImportScreen"
Cohesion: 0.18
Nodes (11): Choice(), DeleteAccountFlow(), SwipeToConfirm(), Warn(), ImportScreen(), InfoCard(), RateAsk, RateAskDialog() (+3 more)

### Community 150 - "Classifier"
Cohesion: 0.15
Nodes (10): TxKind, CASHBACK, FEE, PLAIN, REFUND, WITHDRAWAL, TxType, EXPENSE (+2 more)

### Community 155 - "StatusScreen"
Cohesion: 0.08
Nodes (20): Section(), healthLines(), leftText(), ReadinessRing(), ringColor(), ru(), shortName(), StatusCheckRow() (+12 more)

### Community 157 - "Lvl"
Cohesion: 0.40
Nodes (5): Lvl, BAD, INFO, OK, WARN

### Community 158 - "Kind"
Cohesion: 0.25
Nodes (8): Kind, AVG_PURCHASE, BUDGET, CATEGORY_CHANGE, CATEGORY_SHARE, PRICE_CHANGE, RECURRING, WEEKDAY

### Community 159 - "KnMerchant"
Cohesion: 0.28
Nodes (5): KnLog, KnMerchant, KnMerchantAlias, Counts, StoreRow

### Community 161 - "CollectionScreenTest.kt"
Cohesion: 0.23
Nodes (3): CollectionData, loadCollection(), CollectionScreenTest

### Community 164 - ".find"
Cohesion: 0.25
Nodes (3): AccountMatch, Hit, AuditTest

### Community 165 - "groupVote"
Cohesion: 0.60
Nodes (5): GroupVote, groupVote(), Agree, Conflict, None

### Community 166 - "Live"
Cohesion: 0.19
Nodes (5): Hud(), Live(), Side(), SaveBanner(), SummaryRow()

### Community 167 - "Recurring"
Cohesion: 0.21
Nodes (6): Recurring, Recorded, ALREADY, NO_RATE, SAVED, Suggestion

### Community 169 - "PreviewMode"
Cohesion: 0.40
Nodes (5): PreviewMode, HOME, LIST, LOCK, SPLASH

### Community 172 - "CategoryStatus"
Cohesion: 0.50
Nodes (4): CategoryStatus, CONFIRM, KNOWN, PROPOSED

### Community 173 - "ProductStatus"
Cohesion: 0.50
Nodes (4): ProductStatus, AMBIGUOUS, KNOWN, NEW

### Community 174 - "ReceiptPlan.kt"
Cohesion: 0.31
Nodes (8): build(), Line, mixedTrips(), Mode, CATEGORIES, ITEMS, ONE, plain()

### Community 176 - ".deltas"
Cohesion: 0.31
Nodes (6): Analytics, Delta, Merchant, Summary, DateRange, AnalyticsView

### Community 181 - "Kind"
Cohesion: 0.22
Nodes (9): Kind, BASE, CONFLICT, DUPLICATE, HEADER, MASS_EDIT, MISSING, ROWS (+1 more)

### Community 183 - "Header"
Cohesion: 0.40
Nodes (5): Header, EMPTY, NONE, OK, SHIFTED

### Community 184 - "tripStateColor"
Cohesion: 0.60
Nodes (3): TripRow(), TripSheet(), tripStateColor()

## Knowledge Gaps
- **253 isolated node(s):** `AIM`, `GRID`, `PIXEL`, `MARKET`, `ALL` (+248 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 670 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **71 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `CategoryEntity` connect `CategoryEntity` to `База Room и журнал пушей`, `AddScreen.kt`, `HomeScreen`, `QuickSaveTest`, `.process`, `Text`, `SmartClassifier.kt`, `SheetSyncTest`, `AppDb`, `.overview`, `ZeniScreens.kt`, `InsightsTest`, `Коллекция товаров`, `Доски (Boards)`, `.handle`, `Приёмка и сохранение чеков`, `CatMatchTest`, `OperationEntity`, `ContextClassificationTest`, `MoneySafetyTest`, `CollectionScreenTest.kt`, `ThailandBankTest (модуль)`, `BankTransferTest.kt`, `SmartClassificationTest.kt`, `TravelStage3Test.kt`, `money`, `BankSafetyTest (модуль)`, `GameLevelsTest`, `.clear`, `KnTaxon`, `GameBlockTest`, `TravelReceiptTest.kt`, `Integrity (модуль)`, `SmoothPerfTest`, `ReceiptItem`, `.restore`, `Progress (модуль)`, `applicationprovider`, `Block5Test`, `LogicTest.kt`, `IconLook`, `SheetGuardTest`, `ProgressWrappedTest`, `SmartReview.kt`, `AccountEntity`, `DailyTest`, `.cards`, `SheetRows`, `InboxCard`, `CategoryEntity`, `GameRefsTest`, `.of`, `TripRules`, `GoogleTest`, `MerchantSelectorTest`, `RepeatOperationTest`, `PushTest.kt`, `groupVote`, `CollectionTest`, `.deltas`?**
  _High betweenness centrality (0.108) - this node is a cross-community bridge._
- **Are the 177 inferred relationships involving `Text` (e.g. with `AccountScreen()` and `BalanceSpark()`) actually correct?**
  _`Text` has 177 INFERRED edges - model-reasoned connections that need verification._
- **What connects `AIM`, `GRID`, `PIXEL` to the rest of the system?**
  _253 weakly-connected nodes found - possible missing edges._
- **Should `CategoryEntity` be split into smaller, more focused modules?**
  _Cohesion score 0.09411764705882353 - nodes in this community are weakly interconnected._
- **Why does `AccountEntity` connect `AccountEntity` to `CategoryEntity`, `База Room и журнал пушей`, `.process`, `Text`, `SheetSyncTest`, `AppDb`, `.overview`, `Доски (Boards)`, `.handle`, `Приёмка и сохранение чеков`, `OperationEntity`, `ContextClassificationTest`, `MoneySafetyTest`, `Row`, `CollectionScreenTest.kt`, `AccountsScreen`, `ManualPurchase`, `ThailandBankTest (модуль)`, `ReceiptSaver`, `BankTransferTest.kt`, `SmartClassificationTest.kt`, `TravelStage3Test.kt`, `money`, `PriceIntel`, `DesignPolishTest (модуль)`, `BankSafetyTest (модуль)`, `GameLevelsTest`, `GameBlockTest`, `TravelReceiptTest.kt`, `Integrity (модуль)`, `SmoothPerfTest`, `ReceiptItem`, `.restore`, `applicationprovider`, `Block5Test`, `LogicTest.kt`, `SheetGuardTest`, `ProgressWrappedTest`, `SheetRows`, `InboxCard`, `CategoryEntity`, `GameRefsTest`, `.of`, `TripRules`, `BankFxTest`, `GoogleTest`, `RepeatOperationTest`, `TripIncomeTest`, `ImportScreen`, `.title`, `.find`?**
  _High betweenness centrality (0.085) - this node is a cross-community bridge._
- **Are the 35 inferred relationships involving `OperationEntity` (e.g. with `.apply()` and `AddScreen()`) actually correct?**
  _`OperationEntity` has 35 INFERRED edges - model-reasoned connections that need verification._
- **Should `Backdrop.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.12183908045977011 - nodes in this community are weakly interconnected._