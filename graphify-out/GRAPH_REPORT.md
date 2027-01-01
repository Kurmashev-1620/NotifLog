# Graph Report - notiflog  (2027-01-01)

## Corpus Check
- 223 files · ~303,375 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 31 file(s) not represented in the graph (top: .xml 22, (none) 2, .properties 2)

## Summary
- 4306 nodes · 13900 edges · 176 communities (113 shown, 63 thin omitted)
- Extraction: 91% EXTRACTED · 9% INFERRED · 0% AMBIGUOUS · INFERRED: 1194 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `0cf8aabc`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- SheetFormat
- RecurringEntity
- Backdrop.kt
- AppRoot
- База Room и журнал пушей
- AddScreen.kt
- HomeScreen
- ReceiptAi
- ImportTest.kt
- QuickSaveTest
- SheetGuard
- Хранилище знаний
- .tween
- .process
- OnboardingTest
- Text
- SmartClassifier.kt
- SheetSyncTest
- AppDb
- GoogleSync.kt
- .overview
- .clear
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
- Group
- DesignSystem.kt
- HomeScreen.kt
- Репозиторий знаний
- CatMatchTest
- .classify
- ZeniScreens.kt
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
- assertequals
- money
- SmartClassification171Test.kt
- PriceIntel
- DesignPolishTest (модуль)
- BankSafetyTest (модуль)
- TripEntity
- GameLevelsTest
- PurposeDailyTest.kt
- jsonobject
- ThemesTest.kt
- KnRule
- GameBlockTest
- Updater
- TravelReceiptTest.kt
- Integrity (модуль)
- SmoothPerfTest
- .rate
- MerchantTypes
- IconStudio.kt
- ReceiptItem
- Setup
- PriceDiscountTest
- ci.yml (модуль)
- release.yml (модуль)
- release.yml (модуль)
- Progress (модуль)
- applicationprovider
- GoogleAuth.kt
- Block5Test
- Theme.kt
- release-candidate.yml (модуль)
- .add
- ZeniActivity.kt
- Status
- ci.yml (модуль)
- BudgetEntity
- rollback.yml (модуль)
- rollback.yml (модуль)
- IconLook
- Basis
- .norm
- MerchantPicker
- Backdrop
- AppearanceScreen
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
- Fx
- InboxCard
- .observations
- Analysis
- Http
- CategoryEntity
- PushLogCardScreen
- .of
- MoneyClassifierTest
- SetupWizard.kt
- State
- CustomIcons.kt
- BankFxTest
- ReceiptDateTest.kt
- ReceiptQueue
- RecognitionLog
- SyncWorker
- PushStep
- GoogleTest
- ReceiptStatus
- WrappedScreen.kt
- backdrop_slices.py
- runblocking
- RFilter
- .resolve
- RepeatOperationTest
- Test
- .restore
- TripIncomeTest
- MonetaApp
- Classifier
- PushTest.kt
- KnowledgeBackup
- UnifiedLookTest.kt
- .start
- StatusScreen
- SyncStatusTest
- Lvl
- Kind
- .get
- .k
- Fail
- .title
- Callback
- groupVote
- StatusEngine
- OffsetMapping
- TableVaultTest
- PreviewMode
- CategoryStatus
- ProductStatus
- Status

## God Nodes (most connected - your core abstractions)
1. `MonetaDao` - 184 edges
2. `Text` - 175 edges
3. `OperationEntity` - 166 edges
4. `CategoryEntity` - 150 edges
5. `AccountEntity` - 128 edges
6. `Row` - 124 edges
7. `ReceiptEntity` - 89 edges
8. `ReceiptItem` - 81 edges
9. `money()` - 72 edges
10. `MonetaApp` - 58 edges

## Surprising Connections (you probably didn't know these)
- `AddScreen()` --calls--> `isExpression()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/AddScreen.kt → moneta/src/main/java/com/kurmashev/moneta/data/Logic.kt
- `CatIcon()` --calls--> `isCustomIcon()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/HomeScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/CustomIcons.kt
- `AddScreen()` --calls--> `money()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/AddScreen.kt → moneta/src/main/java/com/kurmashev/moneta/data/Logic.kt
- `CalculatorDialog()` --calls--> `money()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/AddScreen.kt → moneta/src/main/java/com/kurmashev/moneta/data/Logic.kt
- `AnalyticsScreen()` --calls--> `money()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/AnalyticsScreen.kt → moneta/src/main/java/com/kurmashev/moneta/data/Logic.kt

## Import Cycles
- None detected.

## Communities (176 total, 63 thin omitted)

### Community 0 - "SheetFormat"
Cohesion: 0.19
Nodes (4): SheetFormat, Pal, SheetDef, SheetInfo

### Community 1 - "RecurringEntity"
Cohesion: 0.15
Nodes (9): RecurringEntity, Recurring, Recorded, ALREADY, NO_RATE, SAVED, Suggestion, ZeniInsights (+1 more)

### Community 2 - "Backdrop.kt"
Cohesion: 0.13
Nodes (9): backdrop(), BackdropAnchor, backdropList(), backdropRoot(), rememberBackdropAnchor(), rememberSegs(), rootPage(), SeenSizes (+1 more)

### Community 3 - "AppRoot"
Cohesion: 0.09
Nodes (17): AppIconImage(), AppIconScreen(), IconCard(), IconPreview(), ZeniLogo(), Haptic, balancesInBase(), Confetti() (+9 more)

### Community 4 - "База Room и журнал пушей"
Cohesion: 0.04
Nodes (13): MonetaDao, CatUsage, PushLinkEntity, PushLogEntity, TransferRouteEntity, Flow, COMPLETED, IN_PROGRESS (+5 more)

### Community 5 - "AddScreen.kt"
Cohesion: 0.14
Nodes (6): EditReq, plural(), toColor(), MerchantField(), dayShort(), UpdateState

### Community 6 - "HomeScreen"
Cohesion: 0.10
Nodes (27): moneyShort(), AnalyticsScreen(), Card(), Stat(), Title(), BudgetBar(), BudgetCard(), budgetColor() (+19 more)

### Community 7 - "ReceiptAi"
Cohesion: 0.15
Nodes (7): ReceiptAi, AiException, Result, Stats, Tree, ReceiptData, ReceiptWorker

### Community 8 - "ImportTest.kt"
Cohesion: 0.06
Nodes (15): Analytics, Delta, Merchant, Summary, Export, ImpOp, ImportParser, ImportResult (+7 more)

### Community 9 - "QuickSaveTest"
Cohesion: 0.24
Nodes (3): QuickInput, Template, QuickSaveTest

### Community 10 - "SheetGuard"
Cohesion: 0.05
Nodes (29): newId(), SheetGuard, Header, EMPTY, NONE, OK, SHIFTED, Kind (+21 more)

### Community 11 - "Хранилище знаний"
Cohesion: 0.08
Nodes (3): KnLog, KnProductAlias, KnowledgeDao

### Community 12 - ".tween"
Cohesion: 0.11
Nodes (27): DeleteOperationDialog(), listPadding(), pressable(), ZButtonRow(), ZeniAmount(), ZeniButton(), ZeniCard(), ZeniEmptyState() (+19 more)

### Community 13 - ".process"
Cohesion: 0.08
Nodes (21): OpType, PushItemEntity, Source, SourceRuleEntity, Parsed, PushProcessor, Confirm, ALREADY (+13 more)

### Community 14 - "OnboardingTest"
Cohesion: 0.10
Nodes (3): leftText(), integrityResult(), OnboardingTest

### Community 15 - "Text"
Cohesion: 0.10
Nodes (42): Text, fullName(), orderByUsage(), rootMap(), AddScreen(), BasicField(), CalculatorDialog(), CatCell() (+34 more)

### Community 16 - "SmartClassifier.kt"
Cohesion: 0.19
Nodes (21): classify(), compatible(), contextCategory(), d(), Hint, hintFor(), hints(), MerchantHint (+13 more)

### Community 17 - "SheetSyncTest"
Cohesion: 0.07
Nodes (4): GameRefsTest, ProgressPerfTest, SheetSyncTest, FakeGoogle

### Community 18 - "AppDb"
Cohesion: 0.07
Nodes (8): AppDb, Backup, Content, MerchantRuleEntity, RuleIssues, Issue, lastCategory(), FullRestoreTest

### Community 19 - "GoogleSync.kt"
Cohesion: 0.11
Nodes (25): copySheet(), create(), email(), ensureLayout(), ensureSpreadsheet(), healTitles(), info(), opsPrint() (+17 more)

### Community 20 - ".overview"
Cohesion: 0.11
Nodes (11): Pro, Calc, Group, AVAILABLE, CRYPTO, DEBT, INVEST, OTHER (+3 more)

### Community 21 - ".clear"
Cohesion: 0.11
Nodes (18): Daily, Cell, Day, Line, Mode, ACTIVITY, INCOME, OPS (+10 more)

### Community 22 - ".afterSave"
Cohesion: 0.33
Nodes (4): Learning, Decision, ProductChoice, Report

### Community 24 - "Коллекция товаров"
Cohesion: 0.18
Nodes (15): ReceiptEntity, KnMerchantAlias, KnProduct, Counts, ZeniCollection, Price, ProductCard, ProductRow (+7 more)

### Community 25 - "GeminiCheck.kt"
Cohesion: 0.09
Nodes (20): ApiError, call(), classify(), Outcome, API_DISABLED, BAD_KEY, BILLING, EMPTY (+12 more)

### Community 26 - "Доски (Boards)"
Cohesion: 0.18
Nodes (3): Board, Boards, Input

### Community 28 - "KnowledgeTest"
Cohesion: 0.10
Nodes (3): KnowledgeTest, Callback, Callback

### Community 29 - "AppIconTest.kt"
Cohesion: 0.18
Nodes (3): AppIcons, Variant, AppIconTest

### Community 30 - "Формат Pro-листов"
Cohesion: 0.19
Nodes (3): ProFormat, Tech, SubcategoryTest

### Community 31 - "Приёмка и сохранение чеков"
Cohesion: 0.12
Nodes (7): DupDecisions, Outcome, AlreadySaved, Error, NoRate, Saved, AcceptanceTest

### Community 32 - "CandlesScreen"
Cohesion: 0.13
Nodes (18): Candle, Candles, PeriodType, DAY, MONTH, PERIOD, WEEK, YEAR (+10 more)

### Community 33 - "BackupSafety"
Cohesion: 0.08
Nodes (10): ControlTotals, MigrationGuard, Gen, Report, BackupSafety, Counts, Head, Preview (+2 more)

### Community 34 - "Group"
Cohesion: 0.18
Nodes (11): Group, AI, APP, BACKUP, BANK, DATA, GOOGLE, KNOWLEDGE (+3 more)

### Community 35 - "DesignSystem.kt"
Cohesion: 0.04
Nodes (7): Privacy, fabVisible(), Motion, Z, Banner, GameQueue, parseRate()

### Community 36 - "HomeScreen.kt"
Cohesion: 0.04
Nodes (10): SaveSummary, Lines, dayLabel(), SparkMode, agoShort(), BarHint, plural(), SaveFeedback (+2 more)

### Community 37 - "Репозиторий знаний"
Cohesion: 0.15
Nodes (3): KnMerchant, KnowledgeRepo, StoreRow

### Community 41 - "OperationEntity"
Cohesion: 0.15
Nodes (6): OperationEntity, OpConvert, Preview, Repeat, TransferSave, OpConvertTest

### Community 44 - "SetupWizard"
Cohesion: 0.30
Nodes (17): applyBase(), Bullet(), CheckLine(), CurrencyStep(), fieldColors(), GeminiStep(), GoogleStep(), LookStep() (+9 more)

### Community 45 - ".kn"
Cohesion: 0.15
Nodes (3): Knowledge, MerchantName, RememberSpellingCard()

### Community 46 - "Row"
Cohesion: 0.11
Nodes (40): Row, Progress, CardRow(), ColChip(), CollectionError(), CollectionList(), CollectionScreen(), day() (+32 more)

### Community 48 - "AccountsScreen"
Cohesion: 0.13
Nodes (16): DeletedAccountsDialog(), restoreAccount(), ExportDialog(), rememberTotal(), AccountDialog(), AccountGroups, AccountRow(), AccountsScreen() (+8 more)

### Community 50 - "ManualPurchase"
Cohesion: 0.13
Nodes (9): ManualPurchase, Line, Match, Plan, Result, Error, NoRate, Saved (+1 more)

### Community 52 - "Boards (модуль)"
Cohesion: 0.09
Nodes (21): Area, ChartSpec, NumFmt, St, BOLD, CARD, CARD_LABEL, CARD_SUB (+13 more)

### Community 53 - "ReceiptSaver"
Cohesion: 0.20
Nodes (5): ReceiptSaver, AddPlan, DeletePlan, Draft, RemovePlan

### Community 55 - "ProductSplitTest.kt"
Cohesion: 0.22
Nodes (4): KnStatus, ProductSplit, Result, ProductSplitTest

### Community 58 - "money"
Cohesion: 0.12
Nodes (27): clean(), Currency, CustomPeriod, dayTitle(), isExpression(), money(), moneyRaw(), signedMoney() (+19 more)

### Community 59 - "SmartClassification171Test.kt"
Cohesion: 0.10
Nodes (7): Currency, ReceiptMath, Check, Doc, ItemMoney, Option, SmartClassification171Test

### Community 60 - "PriceIntel"
Cohesion: 0.10
Nodes (23): PriceIntel, Assortment, Check, Delta, Dir, DOWN, SAME, UP (+15 more)

### Community 61 - "DesignPolishTest (модуль)"
Cohesion: 0.36
Nodes (3): balanceSteps(), BalStep, DesignPolishTest

### Community 63 - "TripEntity"
Cohesion: 0.06
Nodes (38): Country, TripEntity, TripRules, Exclusions, Mode, AUTO, MANUAL, SMART (+30 more)

### Community 64 - "GameLevelsTest"
Cohesion: 0.13
Nodes (7): GameFx, Ev, Ach, Batch, Level, Rank, GameLevelsTest

### Community 65 - "PurposeDailyTest.kt"
Cohesion: 0.16
Nodes (3): Purpose, PurposeDialog(), PurposeDailyTest

### Community 66 - "jsonobject"
Cohesion: 0.19
Nodes (3): Retention, RestoreIssues, Issue

### Community 67 - "ThemesTest.kt"
Cohesion: 0.14
Nodes (4): ZC, themeIdOf(), dayTextColor(), ThemesTest

### Community 68 - "KnRule"
Cohesion: 0.13
Nodes (14): KnRule, KnTaxon, RuleScope, RuleEngine, Decision, Apply, Conflict, None (+6 more)

### Community 70 - "Updater"
Cohesion: 0.23
Nodes (4): UpdateDialog(), Release, Updater, UpdaterTest

### Community 72 - "Integrity (модуль)"
Cohesion: 0.17
Nodes (8): Integrity, Issue, Level, ERROR, INFO, OK, WARN, Money

### Community 73 - "SmoothPerfTest"
Cohesion: 0.05
Nodes (21): OpsFeed, Day, Input, Result, OpsQuery, SecretStore, State, ENCRYPTED (+13 more)

### Community 75 - "MerchantTypes"
Cohesion: 0.17
Nodes (12): MerchantTypes, Ctx, CLOTHING, COSMETICS, ELECTRONICS, FOOD_SERVICE, GROCERY, OTHER (+4 more)

### Community 77 - "ReceiptItem"
Cohesion: 0.14
Nodes (11): ReceiptTables, ReceiptItem, build(), Line, mixedTrips(), Mode, CATEGORIES, ITEMS (+3 more)

### Community 78 - "Setup"
Cohesion: 0.15
Nodes (6): Setup, DayPart, DAY, EVENING, MORNING, NIGHT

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

### Community 89 - ".add"
Cohesion: 0.16
Nodes (5): ReceiptImage, Added, Duplicate, Ok, Similar

### Community 91 - "Status"
Cohesion: 0.25
Nodes (8): Status, AMBIGUOUS, CONFIRM, DAMAGED, KNOWN, MISSING, RECOGNIZED, UNREADABLE

### Community 92 - "ci.yml (модуль)"
Cohesion: 0.14
Nodes (14): jobs, tests, if, name, run, uses, with, runs-on (+6 more)

### Community 93 - "BudgetEntity"
Cohesion: 0.11
Nodes (13): Budgets, BudgetState, RateBook, BudgetEntity, RateEntity, budgetMonths(), budgetStats(), TripTables (+5 more)

### Community 94 - "rollback.yml (модуль)"
Cohesion: 0.15
Nodes (12): concurrency, cancel-in-progress, group, jobs, rollback, name, permissions, contents (+4 more)

### Community 95 - "rollback.yml (модуль)"
Cohesion: 0.15
Nodes (13): GH_TOKEN, TO, steps, env, if, name, run, uses (+5 more)

### Community 96 - "IconLook"
Cohesion: 0.06
Nodes (25): Contrast, Hsl, Hsv, IconLook, IconLibrary, Group, Item, StudioPrefs (+17 more)

### Community 97 - "Basis"
Cohesion: 0.20
Nodes (10): Basis, GEMINI, GROUP, HISTORY, MANUAL, MERCHANT, NONE, RULE (+2 more)

### Community 98 - ".norm"
Cohesion: 0.11
Nodes (14): KnText, Measures, MerchantMatcher, Match, Ambiguous, Known, New, Query (+6 more)

### Community 99 - "MerchantPicker"
Cohesion: 0.26
Nodes (9): MerchantDirectory, Entry, Source, BANK, HISTORY, KNOWN, MerchantPick, MerchantPicker() (+1 more)

### Community 100 - "Backdrop"
Cohesion: 0.19
Nodes (5): BackdropSection(), Backdrop, Bg, Cfg, Layout

### Community 101 - "AppearanceScreen"
Cohesion: 0.44
Nodes (7): AppearanceScreen(), HeaderArtCard(), Mini(), Preview(), Segmented(), ThemeCard(), Palette

### Community 105 - "SmartReview.kt"
Cohesion: 0.24
Nodes (13): AnswerRow(), BulkCard(), CheckNewSheet(), ItemDetails(), itemKey(), MathCard(), ProposalCard(), ProposalStyle (+5 more)

### Community 106 - "SubMode"
Cohesion: 0.25
Nodes (6): SubMode, ASK, MERCHANT, NONE, RULES, TYPE

### Community 107 - "AccountEntity"
Cohesion: 0.10
Nodes (13): AccountEntity, TransferEntity, balances(), Input, Store, AccountMatch, Hit, PushRouting (+5 more)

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

### Community 116 - "InboxCard"
Cohesion: 0.24
Nodes (10): calc(), evalExpr(), BudgetDialog(), ConfirmDialog(), FieldError(), FormCheck, InboxCard(), PushScreen() (+2 more)

### Community 120 - "CategoryEntity"
Cohesion: 0.10
Nodes (10): CategoryEntity, Importer, NoRate, OldLinks, Special, TagsToSubs, CatMatch, Pick (+2 more)

### Community 121 - "PushLogCardScreen"
Cohesion: 0.24
Nodes (9): PushStatus, Compare(), Field(), kindLabel(), LogRow(), PushLogCardScreen(), PushLogScreen(), statusColor() (+1 more)

### Community 122 - ".of"
Cohesion: 0.35
Nodes (4): DeletePreview, Effect, Info, DeleteConfirmTest

### Community 124 - "SetupWizard.kt"
Cohesion: 0.12
Nodes (5): GoogleAuth, GroupDigits, DupCount, receiptStatusText(), Found

### Community 125 - "State"
Cohesion: 0.18
Nodes (11): State, CHECKING, ERROR, INFO, N_A, NOT_CHECKED, NOT_SET, OFF (+3 more)

### Community 126 - "CustomIcons.kt"
Cohesion: 0.09
Nodes (9): Art, ArtIcon(), CustomIcon(), IconFiles, isCustomIcon(), L, path(), WalletRedMint() (+1 more)

### Community 134 - "SyncWorker"
Cohesion: 0.11
Nodes (5): SyncWorker, Observer, Tab, ZeniActivity, AuthenticationCallback

### Community 137 - "PushStep"
Cohesion: 0.31
Nodes (3): hasPushAccess(), PushStep(), StatusCenter

### Community 139 - "ReceiptStatus"
Cohesion: 0.25
Nodes (7): ReceiptStatus, KnIntegrity, Issue, Level, ERROR, OK, WARN

### Community 140 - "WrappedScreen.kt"
Cohesion: 0.04
Nodes (5): RecurringWorker, KeepAliveService, PushListener, ReceiptSweepWorker, MonetaWidget

### Community 142 - "runblocking"
Cohesion: 0.10
Nodes (3): AccountKind, AccountsV9Test, Callback

### Community 143 - "RFilter"
Cohesion: 0.33
Nodes (6): RFilter, ALL, ARCHIVE, ERR, REVIEW, WORK

### Community 144 - ".resolve"
Cohesion: 0.16
Nodes (5): MerchantIdentity, Candidate, Resolution, ReceiptMerchant, MerchantSelectorTest

### Community 150 - "Classifier"
Cohesion: 0.11
Nodes (11): Classifier, TxKind, CASHBACK, FEE, PLAIN, REFUND, WITHDRAWAL, TxType (+3 more)

### Community 152 - "KnowledgeBackup"
Cohesion: 0.33
Nodes (5): KnowledgeBackup, Check, Entry, Manifest, Report

### Community 155 - "StatusScreen"
Cohesion: 0.17
Nodes (12): Section(), ActionRow(), ago(), dateTime(), Hint(), IssueList(), IssueRow, SectionCard() (+4 more)

### Community 157 - "Lvl"
Cohesion: 0.40
Nodes (5): Lvl, BAD, INFO, OK, WARN

### Community 158 - "Kind"
Cohesion: 0.25
Nodes (8): Kind, AVG_PURCHASE, BUDGET, CATEGORY_CHANGE, CATEGORY_SHARE, PRICE_CHANGE, RECURRING, WEEKDAY

### Community 161 - "Fail"
Cohesion: 0.29
Nodes (7): Fail, BAD_KEY, BAD_RESPONSE, MODEL, NETWORK, OVERLOADED, QUOTA

### Community 165 - "groupVote"
Cohesion: 0.60
Nodes (5): GroupVote, groupVote(), Agree, Conflict, None

### Community 166 - "StatusEngine"
Cohesion: 0.17
Nodes (11): StatusEngine, Check, Inputs, Summary, healthLines(), ReadinessRing(), ringColor(), ru() (+3 more)

### Community 169 - "PreviewMode"
Cohesion: 0.40
Nodes (5): PreviewMode, HOME, LIST, LOCK, SPLASH

### Community 172 - "CategoryStatus"
Cohesion: 0.50
Nodes (4): CategoryStatus, CONFIRM, KNOWN, PROPOSED

### Community 173 - "ProductStatus"
Cohesion: 0.50
Nodes (4): ProductStatus, AMBIGUOUS, KNOWN, NEW

### Community 174 - "Status"
Cohesion: 0.50
Nodes (4): Status, AMBIGUOUS, MISMATCH, OK

## Knowledge Gaps
- **249 isolated node(s):** `DAY`, `WEEK`, `MONTH`, `YEAR`, `PERIOD` (+244 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 648 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **63 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `CategoryEntity` connect `CategoryEntity` to `RecurringEntity`, `База Room и журнал пушей`, `AddScreen.kt`, `HomeScreen`, `ImportTest.kt`, `QuickSaveTest`, `SheetGuard`, `.process`, `Text`, `SmartClassifier.kt`, `SheetSyncTest`, `AppDb`, `.overview`, `.clear`, `InsightsTest`, `Коллекция товаров`, `Доски (Boards)`, `.handle`, `Формат Pro-листов`, `Приёмка и сохранение чеков`, `CatMatchTest`, `OperationEntity`, `ContextClassificationTest`, `MoneySafetyTest`, `Row`, `CollectionScreenTest.kt`, `ManualPurchase`, `ThailandBankTest (модуль)`, `BankTransferTest.kt`, `SmartClassificationTest.kt`, `assertequals`, `money`, `BankSafetyTest (модуль)`, `TripEntity`, `GameLevelsTest`, `PurposeDailyTest.kt`, `KnRule`, `GameBlockTest`, `TravelReceiptTest.kt`, `Integrity (модуль)`, `SmoothPerfTest`, `ReceiptItem`, `Progress (модуль)`, `applicationprovider`, `Block5Test`, `BudgetEntity`, `ProgressWrappedTest`, `SmartReview.kt`, `AccountEntity`, `DailyTest`, `.cards`, `InboxCard`, `.of`, `GoogleTest`, `ReceiptStatus`, `.resolve`, `RepeatOperationTest`, `PushTest.kt`, `groupVote`?**
  _High betweenness centrality (0.110) - this node is a cross-community bridge._
- **Are the 173 inferred relationships involving `Text` (e.g. with `AccountScreen()` and `BalanceSpark()`) actually correct?**
  _`Text` has 173 INFERRED edges - model-reasoned connections that need verification._
- **What connects `DAY`, `WEEK`, `MONTH` to the rest of the system?**
  _249 weakly-connected nodes found - possible missing edges._
- **Should `RecurringEntity` be split into smaller, more focused modules?**
  _Cohesion score 0.14855072463768115 - nodes in this community are weakly interconnected._
- **Why does `OperationEntity` connect `OperationEntity` to `RecurringEntity`, `База Room и журнал пушей`, `HomeScreen`, `ImportTest.kt`, `QuickSaveTest`, `SheetGuard`, `.process`, `Text`, `SheetSyncTest`, `AppDb`, `.overview`, `.clear`, `InsightsTest`, `Коллекция товаров`, `Доски (Boards)`, `Приёмка и сохранение чеков`, `CandlesScreen`, `ContextClassificationTest`, `MoneySafetyTest`, `Row`, `CollectionScreenTest.kt`, `ManualPurchase`, `ThailandBankTest (модуль)`, `ReceiptSaver`, `money`, `DesignPolishTest (модуль)`, `TripEntity`, `GameLevelsTest`, `PurposeDailyTest.kt`, `GameBlockTest`, `Integrity (модуль)`, `SmoothPerfTest`, `ReceiptItem`, `Progress (модуль)`, `applicationprovider`, `Block5Test`, `BudgetEntity`, `ProgressWrappedTest`, `AccountEntity`, `DailyTest`, `.cards`, `CategoryEntity`, `.of`, `MoneyClassifierTest`, `GoogleTest`, `RepeatOperationTest`, `TripIncomeTest`?**
  _High betweenness centrality (0.086) - this node is a cross-community bridge._
- **Are the 35 inferred relationships involving `OperationEntity` (e.g. with `.apply()` and `AddScreen()`) actually correct?**
  _`OperationEntity` has 35 INFERRED edges - model-reasoned connections that need verification._
- **Should `Backdrop.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.1330049261083744 - nodes in this community are weakly interconnected._