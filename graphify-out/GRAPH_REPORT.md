# Graph Report - notiflog  (2026-12-30)

## Corpus Check
- 208 files · ~283,308 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 31 file(s) not represented in the graph (top: .xml 22, (none) 2, .properties 2)

## Summary
- 3962 nodes · 12488 edges · 171 communities (105 shown, 66 thin omitted)
- Extraction: 93% EXTRACTED · 7% INFERRED · 0% AMBIGUOUS · INFERRED: 876 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `c17412da`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- SheetFormat
- startOfDay
- Backdrop.kt
- AppIcons.kt
- База Room и журнал пушей
- MonetaApp
- money
- .clear
- ImportTest.kt
- .build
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
- KnowledgeTest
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
- ZeniScreens.kt
- PushLogEntity
- ContextClassificationTest
- jsonobject
- MerchantPicker
- AppDb
- Progress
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
- AccountScreen.kt
- ReceiptMath
- PriceIntel
- DesignPolishTest (модуль)
- BankSafetyTest (модуль)
- TripEntity
- GameLevelsTest
- ProgressPerfTest.kt
- .clear
- ThemesTest.kt
- KnTaxon
- FullRestoreTest.kt
- Updater
- TravelReceiptTest.kt
- Integrity (модуль)
- SecretStore
- RateEntity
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
- release-candidate.yml (модуль)
- TripScreen.kt
- AppRoot
- MerchantName
- ci.yml (модуль)
- LogicTest.kt
- rollback.yml (модуль)
- rollback.yml (модуль)
- IconStudio.kt
- Basis
- KnMerchant
- MerchantPicker
- Backdrop
- assertnull
- NewTripDialog
- AppIconTest.kt
- ReceiptDup
- SubMode
- .decide
- release-candidate.yml (модуль)
- rollback.yml (модуль)
- Target
- DailyTest
- .cards
- assertnotnull
- release-candidate.yml (модуль)
- Fx
- .add
- Analysis
- GoogleApiException
- .restore
- TripRules
- KeepAliveService.kt
- .deltas
- GoogleScreen
- ImageBitmap
- .onCreate
- assertequals
- ReceiptQueue
- RecognitionLog
- .onCreate
- jsonobject
- MonetaWidget.kt
- KnowledgeTest
- ReceiptQueue.kt
- State
- AccountsV9Test.kt
- RFilter
- MerchantSelectorTest
- RepeatOperationTest
- Test
- KnJson
- TripIncomeTest
- Classifier
- State
- KnowledgeBackup
- ManualPurchaseTest.kt
- NewTripDialog
- StatusScreen.kt
- SyncStatusTest
- Lvl
- Kind
- SmartClassification171Test.kt
- AuthenticationCallback
- Fail
- .plan
- Callback
- ImportTest
- OnboardingTest.kt
- Export
- TableVaultTest
- PushListener.kt

## God Nodes (most connected - your core abstractions)
1. `MonetaDao` - 174 edges
2. `CategoryEntity` - 144 edges
3. `OperationEntity` - 144 edges
4. `AccountEntity` - 115 edges
5. `Text` - 108 edges
6. `ReceiptEntity` - 90 edges
7. `ReceiptItem` - 78 edges
8. `money()` - 74 edges
9. `MonetaApp` - 57 edges
10. `AppDb` - 55 edges

## Surprising Connections (you probably didn't know these)
- `CatIcon()` --calls--> `isCustomIcon()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/HomeScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/CustomIcons.kt
- `historyOps()` --references--> `OperationEntity`  [EXTRACTED]
  moneta/src/main/java/com/kurmashev/moneta/data/Progress.kt → moneta/src/main/java/com/kurmashev/moneta/data/Entities.kt
- `AppRoot()` --calls--> `GameWatcher()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/ZeniActivity.kt → moneta/src/main/java/com/kurmashev/moneta/ui/GameOverlay.kt
- `GameOverlay()` --calls--> `Text`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/GameOverlay.kt → moneta/src/main/java/com/kurmashev/moneta/data/GeminiCheck.kt
- `AppRoot()` --calls--> `GameOverlay()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/ZeniActivity.kt → moneta/src/main/java/com/kurmashev/moneta/ui/GameOverlay.kt

## Import Cycles
- None detected.

## Communities (171 total, 66 thin omitted)

### Community 0 - "SheetFormat"
Cohesion: 0.19
Nodes (4): SheetFormat, Pal, SheetDef, SheetInfo

### Community 1 - "startOfDay"
Cohesion: 0.17
Nodes (10): BudgetState, RecurringEntity, range(), startOfDay(), Recurring, Suggestion, ZeniInsights, Insight (+2 more)

### Community 2 - "Backdrop.kt"
Cohesion: 0.13
Nodes (7): backdrop(), BackdropAnchor, backdropList(), backdropRoot(), rememberSegs(), rootPage(), Segs

### Community 3 - "AppIcons.kt"
Cohesion: 0.15
Nodes (10): AppIconImage(), AppIconScreen(), IconCard(), IconPreview(), PreviewMode, HOME, LIST, LOCK (+2 more)

### Community 4 - "База Room и журнал пушей"
Cohesion: 0.05
Nodes (4): MonetaDao, CatUsage, PushLinkEntity, PushLogEntity

### Community 5 - "MonetaApp"
Cohesion: 0.09
Nodes (5): SyncWorker, MonetaApp, chooseMath(), rekey(), UpdateState

### Community 6 - "money"
Cohesion: 0.07
Nodes (39): moneyShort(), AnalyticsScreen(), Card(), Stat(), Title(), BudgetBar(), BudgetCard(), budgetColor() (+31 more)

### Community 7 - ".clear"
Cohesion: 0.17
Nodes (6): ReceiptAi, AiException, Result, Stats, Tree, ReceiptData

### Community 8 - "ImportTest.kt"
Cohesion: 0.25
Nodes (5): ImpOp, ImportParser, ImportResult, ImpTransfer, ParsedImport

### Community 9 - ".build"
Cohesion: 0.19
Nodes (4): moneyRaw(), QuickInput, Template, QuickSaveTest

### Community 10 - "Строки таблицы и счета"
Cohesion: 0.09
Nodes (8): baseAmount(), pull(), push(), ReceiptTables, SheetRows, CatStats, GoogleTest, ReceiptsFromSheetTest

### Community 12 - "DesignSystem.kt"
Cohesion: 0.08
Nodes (35): RuleScope, fabVisible(), Haptic, Motion, pressable(), Z, ZC, ZeniAmount() (+27 more)

### Community 13 - ".process"
Cohesion: 0.09
Nodes (11): PushItemEntity, TransferRouteEntity, Parsed, PushProcessor, Reparsed, Trace, TripChoice, Auto (+3 more)

### Community 15 - "Text"
Cohesion: 0.06
Nodes (60): Text, clean(), Currency, CustomPeriod, dayTitle(), evalExpr(), fullName(), isExpression() (+52 more)

### Community 16 - "CategoryEntity"
Cohesion: 0.11
Nodes (34): CategoryStatus, CONFIRM, KNOWN, PROPOSED, classify(), compatible(), contextCategory(), d() (+26 more)

### Community 18 - "CategoryEntity"
Cohesion: 0.11
Nodes (19): Backup, Content, AccountEntity, BudgetEntity, CategoryEntity, MerchantRuleEntity, OperationEntity, OpType (+11 more)

### Community 19 - "GoogleSync.kt"
Cohesion: 0.19
Nodes (13): create(), email(), ensureLayout(), ensureSpreadsheet(), info(), read(), Result, run() (+5 more)

### Community 20 - ".overview"
Cohesion: 0.10
Nodes (11): Pro, Calc, Group, AVAILABLE, CRYPTO, DEBT, INVEST, OTHER (+3 more)

### Community 21 - ".clear"
Cohesion: 0.14
Nodes (16): Daily, Cell, Day, Line, Mode, ACTIVITY, INCOME, OPS (+8 more)

### Community 22 - ".afterSave"
Cohesion: 0.16
Nodes (11): KnRule, Learning, Decision, ProductChoice, Report, RuleEngine, Decision, Apply (+3 more)

### Community 24 - "Коллекция товаров"
Cohesion: 0.14
Nodes (14): ReceiptEntity, ReceiptStatus, KnProduct, ZeniCollection, Price, ProductCard, ProductRow, Stats (+6 more)

### Community 25 - "ProductSplitTest.kt"
Cohesion: 0.09
Nodes (20): ApiError, call(), classify(), Outcome, API_DISABLED, BAD_KEY, BILLING, EMPTY (+12 more)

### Community 26 - "Доски (Boards)"
Cohesion: 0.19
Nodes (4): Board, Boards, Input, ChartSpec

### Community 28 - "KnowledgeTest"
Cohesion: 0.11
Nodes (8): KnProductAlias, ProductMatcher, Match, Ambiguous, Known, New, Query, KnowledgeTest

### Community 32 - "PeriodType"
Cohesion: 0.20
Nodes (8): Candle, Candles, PeriodType, DAY, MONTH, PERIOD, WEEK, YEAR

### Community 33 - "BackupSafety"
Cohesion: 0.14
Nodes (6): BackupSafety, Counts, Head, Preview, Slot, BackupSafetyTest

### Community 34 - "StatusEngine"
Cohesion: 0.09
Nodes (26): StatusEngine, Check, Group, AI, APP, BACKUP, BANK, DATA (+18 more)

### Community 35 - "GameOverlay.kt"
Cohesion: 0.04
Nodes (19): CandleChart(), CandlesScreen(), Cell(), label(), StatLine(), usd(), usdShort(), Art (+11 more)

### Community 36 - "SaveSummary"
Cohesion: 0.20
Nodes (5): SaveSummary, Lines, SaveFeedback, Event, SaveSound

### Community 38 - "CatMatchTest"
Cohesion: 0.22
Nodes (3): CatMatch, Pick, CatMatchTest

### Community 39 - ".classify"
Cohesion: 0.14
Nodes (3): BankFxTest, ClassifierTest, KindsTest

### Community 40 - "ZeniScreens.kt"
Cohesion: 0.10
Nodes (3): CalChip(), DailyScreen(), Stat()

### Community 41 - "PushLogEntity"
Cohesion: 0.24
Nodes (3): OpConvert, Preview, OpConvertTest

### Community 44 - "MerchantPicker"
Cohesion: 0.20
Nodes (19): Seed, applyBase(), Bullet(), CheckLine(), CurrencyStep(), fieldColors(), Found, GeminiStep() (+11 more)

### Community 45 - "AppDb"
Cohesion: 0.12
Nodes (4): AppDb, Knowledge, lastCategory(), pickMerchant()

### Community 46 - "Progress"
Cohesion: 0.25
Nodes (14): Progress, banner(), GameQueue, AchievementCard(), achievementIcon(), AchievementsBlock(), dayWord(), GameSettingsCard() (+6 more)

### Community 48 - "CatIcon"
Cohesion: 0.10
Nodes (19): rememberBackdropAnchor(), Choice(), DeleteAccountFlow(), DeletedAccountsDialog(), restoreAccount(), SwipeToConfirm(), Warn(), ExportDialog() (+11 more)

### Community 50 - "ManualPurchase"
Cohesion: 0.23
Nodes (8): newId(), ManualPurchase, Line, Match, Plan, Result, Error, Saved

### Community 52 - "Boards (модуль)"
Cohesion: 0.10
Nodes (20): Area, NumFmt, St, BOLD, CARD, CARD_LABEL, CARD_SUB, CARD_VALUE (+12 more)

### Community 53 - "TripScreen.kt"
Cohesion: 0.20
Nodes (8): ReceiptSaver, AddPlan, DeletePlan, Outcome, AlreadySaved, Error, Saved, RemovePlan

### Community 55 - ".norm"
Cohesion: 0.13
Nodes (6): KnStatus, KnText, Measures, ProductSplit, Result, ProductSplitTest

### Community 57 - "runblocking"
Cohesion: 0.20
Nodes (3): isoOfFlag(), zonesOf(), TravelStage3Test

### Community 58 - "AccountScreen.kt"
Cohesion: 0.21
Nodes (5): AccountScreen(), BalanceSpark(), dayLabel(), MiniStat(), SparkMode

### Community 59 - "ReceiptMath"
Cohesion: 0.13
Nodes (9): Currency, ReceiptMath, Check, Option, Status, AMBIGUOUS, MISMATCH, OK (+1 more)

### Community 60 - "PriceIntel"
Cohesion: 0.05
Nodes (46): PriceIntel, Assortment, Check, Delta, Dir, DOWN, SAME, UP (+38 more)

### Community 61 - "DesignPolishTest (модуль)"
Cohesion: 0.17
Nodes (5): balanceSteps(), BalStep, GroupDigits, OffsetMapping, DesignPolishTest

### Community 63 - "TripEntity"
Cohesion: 0.16
Nodes (10): TripEntity, TripStats, Summary, TripStatus, State, ACTIVE, FINISHED, PLANNED (+2 more)

### Community 67 - "ThemesTest.kt"
Cohesion: 0.18
Nodes (3): Appearance, themeIdOf(), ThemesTest

### Community 68 - "KnTaxon"
Cohesion: 0.15
Nodes (13): KnTaxon, KnIntegrity, Counts, Issue, Level, ERROR, OK, WARN (+5 more)

### Community 69 - "FullRestoreTest.kt"
Cohesion: 0.09
Nodes (3): PrefsBackup, FullRestoreTest, GameBlockTest

### Community 70 - "Updater"
Cohesion: 0.30
Nodes (3): UpdateDialog(), Release, Updater

### Community 72 - "Integrity (модуль)"
Cohesion: 0.16
Nodes (8): Integrity, Issue, Level, ERROR, INFO, OK, WARN, Money

### Community 73 - "SecretStore"
Cohesion: 0.28
Nodes (6): SecretStore, State, ENCRYPTED, NONE, PLAIN_FALLBACK, UNREADABLE

### Community 74 - "RateEntity"
Cohesion: 0.13
Nodes (6): BaseCurrency, RateBook, RateEntity, budgetMonths(), budgetStats(), Rates

### Community 75 - "MerchantTypes"
Cohesion: 0.15
Nodes (12): MerchantTypes, Ctx, CLOTHING, COSMETICS, ELECTRONICS, FOOD_SERVICE, GROCERY, OTHER (+4 more)

### Community 77 - "ReceiptPlan.kt"
Cohesion: 0.29
Nodes (8): build(), Line, mixedTrips(), Mode, CATEGORIES, ITEMS, ONE, plain()

### Community 78 - "MerchantName"
Cohesion: 0.09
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

### Community 88 - "release-candidate.yml (модуль)"
Cohesion: 0.13
Nodes (14): concurrency, cancel-in-progress, group, ref, jobs, name, on, workflow_dispatch (+6 more)

### Community 89 - "TripScreen.kt"
Cohesion: 0.16
Nodes (16): rootMap(), tripDates(), TripRow(), TripSheet(), tripStateColor(), ActionRow(), AttachOps(), ExclusionsDialog() (+8 more)

### Community 90 - "AppRoot"
Cohesion: 0.08
Nodes (16): PushStatus, InsightsScreen(), Compare(), Field(), kindLabel(), LogRow(), PushLogCardScreen(), PushLogScreen() (+8 more)

### Community 91 - "MerchantName"
Cohesion: 0.17
Nodes (10): MerchantName, Status, AMBIGUOUS, CONFIRM, DAMAGED, KNOWN, MISSING, RECOGNIZED (+2 more)

### Community 92 - "ci.yml (модуль)"
Cohesion: 0.14
Nodes (14): jobs, tests, if, name, run, uses, with, runs-on (+6 more)

### Community 93 - "LogicTest.kt"
Cohesion: 0.14
Nodes (9): Retention, calc(), BudgetTest, CalcTest, CandlesTest, LogicTest, RetentionTest, SubcategoryTest (+1 more)

### Community 94 - "rollback.yml (модуль)"
Cohesion: 0.15
Nodes (12): concurrency, cancel-in-progress, group, jobs, rollback, name, permissions, contents (+4 more)

### Community 95 - "rollback.yml (модуль)"
Cohesion: 0.15
Nodes (13): GH_TOKEN, TO, steps, env, if, name, run, uses (+5 more)

### Community 96 - "IconStudio.kt"
Cohesion: 0.06
Nodes (28): Contrast, Hsl, Hsv, IconLook, IconLibrary, Group, Item, StudioPrefs (+20 more)

### Community 97 - "Basis"
Cohesion: 0.20
Nodes (10): Basis, GEMINI, GROUP, HISTORY, MANUAL, MERCHANT, NONE, RULE (+2 more)

### Community 98 - "KnMerchant"
Cohesion: 0.16
Nodes (9): KnLog, KnMerchant, KnMerchantAlias, MerchantMatcher, Match, Ambiguous, Known, New (+1 more)

### Community 99 - "MerchantPicker"
Cohesion: 0.26
Nodes (9): MerchantDirectory, Entry, Source, BANK, HISTORY, KNOWN, MerchantPick, MerchantPicker() (+1 more)

### Community 100 - "Backdrop"
Cohesion: 0.31
Nodes (4): Backdrop, Bg, Cfg, Layout

### Community 101 - "assertnull"
Cohesion: 0.40
Nodes (8): AppearanceScreen(), BackdropSection(), Mini(), Preview(), Section(), Segmented(), ThemeCard(), Palette

### Community 102 - "NewTripDialog"
Cohesion: 0.33
Nodes (4): Country, NewTripDialog(), pickDay(), TripDatesDialog()

### Community 105 - "ReceiptDup"
Cohesion: 0.17
Nodes (7): DupDecisions, ReceiptDup, Level, LIKELY, POSSIBLE, Match, Pair2

### Community 106 - "SubMode"
Cohesion: 0.25
Nodes (6): SubMode, ASK, MERCHANT, NONE, RULES, TYPE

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

### Community 112 - ".cards"
Cohesion: 0.05
Nodes (18): Purpose, Wrapped, Card, Period, Span, ALL, DAY, MONTH (+10 more)

### Community 113 - "assertnotnull"
Cohesion: 0.15
Nodes (4): HeaderArtCard(), HeaderArt, Art, HeaderArtTest

### Community 114 - "release-candidate.yml (модуль)"
Cohesion: 0.22
Nodes (9): with, cache-read-only, distribution, fetch-depth, java-version, name, path, ref (+1 more)

### Community 120 - ".restore"
Cohesion: 0.10
Nodes (5): Importer, OldLinks, Special, TagsToSubs, feeCategory()

### Community 121 - "TripRules"
Cohesion: 0.16
Nodes (7): TripRules, Exclusions, Mode, AUTO, MANUAL, SMART, Suggestion

### Community 123 - ".deltas"
Cohesion: 0.31
Nodes (5): Analytics, Delta, Merchant, Summary, DateRange

### Community 124 - "GoogleScreen"
Cohesion: 0.53
Nodes (3): GoogleScreen(), Info(), PreviewBlock()

### Community 129 - "ReceiptQueue"
Cohesion: 0.06
Nodes (9): ReceiptImage, ReceiptQueue, Added, Duplicate, Ok, Similar, NetworkCallback, ReceiptWorker (+1 more)

### Community 137 - "jsonobject"
Cohesion: 0.31
Nodes (3): hasPushAccess(), PushStep(), StatusCenter

### Community 139 - "KnowledgeTest"
Cohesion: 0.11
Nodes (6): ControlTotals, MigrationGuard, Gen, Report, Callback, Callback

### Community 142 - "AccountsV9Test.kt"
Cohesion: 0.15
Nodes (3): AccountKind, AccountsV9Test, Callback

### Community 143 - "RFilter"
Cohesion: 0.33
Nodes (6): RFilter, ALL, ARCHIVE, ERR, REVIEW, WORK

### Community 144 - "MerchantSelectorTest"
Cohesion: 0.15
Nodes (5): MerchantIdentity, Candidate, Resolution, ReceiptMerchant, MerchantSelectorTest

### Community 146 - "Test"
Cohesion: 0.19
Nodes (6): ReceiptItem, Draft, save(), tripOfItem(), itemKey(), ReceiptTest

### Community 150 - "Classifier"
Cohesion: 0.10
Nodes (12): Classifier, TxKind, CASHBACK, FEE, PLAIN, REFUND, WITHDRAWAL, TxType (+4 more)

### Community 151 - "State"
Cohesion: 0.40
Nodes (5): State, EMPTY, FUTURE, NO_SPEND, RECORDED

### Community 152 - "KnowledgeBackup"
Cohesion: 0.33
Nodes (5): KnowledgeBackup, Check, Entry, Manifest, Report

### Community 155 - "StatusScreen.kt"
Cohesion: 0.22
Nodes (10): ActionRow(), ago(), dateTime(), Hint(), IssueList(), IssueRow, SectionCard(), sectionIcon() (+2 more)

### Community 157 - "Lvl"
Cohesion: 0.40
Nodes (5): Lvl, BAD, INFO, OK, WARN

### Community 158 - "Kind"
Cohesion: 0.25
Nodes (8): Kind, AVG_PURCHASE, BUDGET, CATEGORY_CHANGE, CATEGORY_SHARE, PRICE_CHANGE, RECURRING, WEEKDAY

### Community 161 - "Fail"
Cohesion: 0.29
Nodes (7): Fail, BAD_KEY, BAD_RESPONSE, MODEL, NETWORK, OVERLOADED, QUOTA

### Community 162 - ".plan"
Cohesion: 0.43
Nodes (6): GameFx, Ev, Ach, Batch, Level, Rank

### Community 166 - "OnboardingTest.kt"
Cohesion: 0.14
Nodes (9): healthLines(), leftText(), ReadinessRing(), ringColor(), ru(), shortName(), StatusCheckRow(), statusSubtitle() (+1 more)

## Knowledge Gaps
- **224 isolated node(s):** `COMMON`, `RARE`, `EPIC`, `LEGENDARY`, `MYTHIC` (+219 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 615 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **66 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `CategoryEntity` connect `CategoryEntity` to `startOfDay`, `База Room и журнал пушей`, `money`, `.build`, `Строки таблицы и счета`, `DesignSystem.kt`, `.process`, `Text`, `CategoryEntity`, `GameRefsTest`, `MerchantSelectorTest`, `RepeatOperationTest`, `.overview`, `.clear`, `Classifier`, `assertfalse`, `Коллекция товаров`, `ManualPurchaseTest.kt`, `Доски (Boards)`, `NewTripDialog`, `.handle`, `Приёмка и сохранение чеков`, `CatMatchTest`, `PushLogEntity`, `ContextClassificationTest`, `AppDb`, `OperationEntity`, `ThailandBankTest (модуль)`, `BankTransferTest.kt`, `KnTaxon`, `runblocking`, `BankSafetyTest (модуль)`, `TripEntity`, `GameLevelsTest`, `KnTaxon`, `FullRestoreTest.kt`, `TravelReceiptTest.kt`, `Integrity (модуль)`, `RateEntity`, `Progress (модуль)`, `GameLaddersTest`, `Block5Test`, `TripScreen.kt`, `LogicTest.kt`, `Test`, `DailyTest`, `.cards`, `.restore`, `TripRules`, `.deltas`?**
  _High betweenness centrality (0.098) - this node is a cross-community bridge._
- **Are the 37 inferred relationships involving `CategoryEntity` (e.g. with `.run()` and `pull()`) actually correct?**
  _`CategoryEntity` has 37 INFERRED edges - model-reasoned connections that need verification._
- **What connects `COMMON`, `RARE`, `EPIC` to the rest of the system?**
  _224 weakly-connected nodes found - possible missing edges._
- **Should `Backdrop.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.1282051282051282 - nodes in this community are weakly interconnected._
- **Why does `AccountEntity` connect `CategoryEntity` to `assertequals`, `База Room и журнал пушей`, `Строки таблицы и счета`, `.process`, `Text`, `GameRefsTest`, `Test`, `RepeatOperationTest`, `.overview`, `TripIncomeTest`, `ManualPurchaseTest.kt`, `Доски (Boards)`, `.handle`, `Приёмка и сохранение чеков`, `.classify`, `PushLogEntity`, `ContextClassificationTest`, `AppDb`, `OperationEntity`, `CatIcon`, `ManualPurchase`, `ThailandBankTest (модуль)`, `BankTransferTest.kt`, `KnTaxon`, `runblocking`, `PriceIntel`, `DesignPolishTest (модуль)`, `BankSafetyTest (модуль)`, `GameLevelsTest`, `FullRestoreTest.kt`, `TravelReceiptTest.kt`, `Integrity (модуль)`, `RateEntity`, `GameLaddersTest`, `Block5Test`, `AppRoot`, `LogicTest.kt`, `NewTripDialog`, `.decide`, `.cards`, `.restore`, `TripRules`?**
  _High betweenness centrality (0.070) - this node is a cross-community bridge._
- **Are the 32 inferred relationships involving `OperationEntity` (e.g. with `.apply()` and `.r167_addItem_toBankLinkedReceipt_doesNotIncreaseCharge()`) actually correct?**
  _`OperationEntity` has 32 INFERRED edges - model-reasoned connections that need verification._
- **Should `AppIcons.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.14624505928853754 - nodes in this community are weakly interconnected._