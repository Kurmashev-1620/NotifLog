# Graph Report - notiflog  (2026-12-22)

## Corpus Check
- 198 files · ~272,876 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 31 file(s) not represented in the graph (top: .xml 22, (none) 2, .properties 2)

## Summary
- 3792 nodes · 12031 edges · 166 communities (103 shown, 63 thin omitted)
- Extraction: 93% EXTRACTED · 7% INFERRED · 0% AMBIGUOUS · INFERRED: 838 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `4d973186`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- SheetFormat
- money
- Backdrop.kt
- AppIcons.kt
- База Room и журнал пушей
- MonetaApp
- HomeScreen.kt
- ReceiptAi
- ImportTest.kt
- QuickSaveTest
- Строки таблицы и счета
- Хранилище знаний
- DesignSystem.kt
- .process
- OnboardingTest
- TripEntity
- SmartClassifier.kt
- .afterOpen
- .cards
- ZeniScreens.kt
- Pro-листы таблицы
- AddScreen.kt
- KnowledgeTest
- InsightsTest
- Коллекция товаров
- GeminiCheck.kt
- Доски (Boards)
- .handle
- .norm
- ReceiptQueue
- Формат Pro-листов
- Приёмка и сохранение чеков
- KnowledgeBackup
- BackupSafety
- Group
- ReceiptItem
- .afterSave
- Репозиторий знаний
- MonetaApp.kt
- .classify
- TripScreen.kt
- OperationEntity
- ContextClassificationTest (модуль)
- UpdateUi.kt
- Text
- Status
- KnTaxon
- CollectionScreenTest.kt
- OtherScreens.kt
- BackdropTest
- ManualPurchase
- ThailandBankTest (модуль)
- Boards (модуль)
- .itemsFromJson
- TravelReceiptTest (модуль)
- ProductSplitTest.kt
- SmartClassificationTest.kt
- AccountMatch (модуль)
- CollectionScreen.kt
- Test
- PriceIntel
- DesignPolishTest (модуль)
- BankSafetyTest (модуль)
- AccountsV9Test.kt
- .onCreate
- IconFiles
- RestoreIssues
- ThemesTest.kt
- workmanagertestinithelper
- applicationprovider
- CategoryEntity
- .rate
- Integrity (модуль)
- SmartReview.kt
- ReceiptStuckTest.kt
- MerchantTypes
- Purpose
- Target
- Setup
- assertequals
- ci.yml (модуль)
- release.yml (модуль)
- release.yml (модуль)
- Progress (модуль)
- LogicTest.kt
- GoogleAuth.kt
- Block5Test
- Theme.kt
- release-candidate.yml (модуль)
- TripRules
- SmartClassification171Test.kt
- ci.yml (модуль)
- RecognitionLog
- rollback.yml (модуль)
- rollback.yml (модуль)
- CandlesScreen.kt
- ProgressWrappedTest
- .decide
- MonetaWidget.kt
- KeepAliveService.kt
- DailyTest
- .lastChange
- IconStudio.kt
- ReceiptEntity
- MerchantPicker
- OnboardingTest.kt
- release-candidate.yml (модуль)
- rollback.yml (модуль)
- launch
- TravelStage3Test.kt
- assertfalse
- .load
- release-candidate.yml (модуль)
- PurposeDailyTest.kt
- PriceDiscountTest
- .add
- ProSheetsTest
- Status
- .restore
- ReceiptQueue.kt
- startOfDay
- .observations
- BankFxTest
- ScanScreen.kt
- ScanScreen (модуль)
- calendar
- .add
- State
- ZeniActivity.kt
- PushStep
- ManualPurchaseScreen.kt
- .resolve
- .of
- backdrop_slices.py
- StatusCenter.kt
- MerchantSelectorTest
- Test
- ReceiptPlan.kt
- SubMode
- Backdrop
- jsonobject
- Basis
- .work
- .build
- .start
- Fail
- AnalyticsScreen
- tripStateColor
- Callback
- Daily
- IconStudioTest
- Status
- groupVote
- .apply
- Result
- StatusScreen.kt

## God Nodes (most connected - your core abstractions)
1. `MonetaDao` - 174 edges
2. `OperationEntity` - 137 edges
3. `CategoryEntity` - 127 edges
4. `AccountEntity` - 109 edges
5. `Text` - 91 edges
6. `ReceiptEntity` - 89 edges
7. `ReceiptItem` - 76 edges
8. `money()` - 74 edges
9. `MonetaApp` - 55 edges
10. `AppDb` - 55 edges

## Surprising Connections (you probably didn't know these)
- `CatIcon()` --calls--> `isCustomIcon()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/HomeScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/CustomIcons.kt
- `Repeat` --calls--> `startOfDay()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/data/QuickInput.kt → moneta/src/main/java/com/kurmashev/moneta/data/Logic.kt
- `AccountScreen()` --calls--> `Text`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/AccountScreen.kt → moneta/src/main/java/com/kurmashev/moneta/data/GeminiCheck.kt
- `AccountScreen()` --calls--> `dayTitle()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/AccountScreen.kt → moneta/src/main/java/com/kurmashev/moneta/data/Logic.kt
- `AccountScreen()` --calls--> `fullName()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/AccountScreen.kt → moneta/src/main/java/com/kurmashev/moneta/data/Logic.kt

## Import Cycles
- None detected.

## Communities (166 total, 63 thin omitted)

### Community 0 - "SheetFormat"
Cohesion: 0.05
Nodes (21): create(), email(), ensureLayout(), ensureSpreadsheet(), info(), read(), Result, run() (+13 more)

### Community 1 - "money"
Cohesion: 0.08
Nodes (30): money(), moneyRaw(), symbol(), PushStatus, Recurring, Suggestion, CategoryChips(), ConvertLink() (+22 more)

### Community 2 - "Backdrop.kt"
Cohesion: 0.14
Nodes (7): backdrop(), BackdropAnchor, backdropList(), backdropRoot(), rememberSegs(), rootPage(), Segs

### Community 3 - "AppIcons.kt"
Cohesion: 0.16
Nodes (9): AppIconImage(), IconCard(), IconPreview(), PreviewMode, HOME, LIST, LOCK, SPLASH (+1 more)

### Community 4 - "База Room и журнал пушей"
Cohesion: 0.05
Nodes (3): MonetaDao, CatUsage, PushLogEntity

### Community 5 - "MonetaApp"
Cohesion: 0.10
Nodes (4): MonetaApp, SparkMode, MerchantField(), MerchantPick

### Community 6 - "HomeScreen.kt"
Cohesion: 0.09
Nodes (32): moneyShort(), BudgetBar(), BudgetCard(), budgetColor(), BudgetDialog(), BudgetsScreen(), CategoryScreen(), SortToggle() (+24 more)

### Community 7 - "ReceiptAi"
Cohesion: 0.17
Nodes (6): ReceiptAi, AiException, Result, Stats, Tree, ReceiptData

### Community 8 - "ImportTest.kt"
Cohesion: 0.10
Nodes (7): ImpOp, ImportParser, ImportResult, ImpTransfer, ParsedImport, XlsxReader, ImportTest

### Community 9 - "QuickSaveTest"
Cohesion: 0.12
Nodes (8): QuickInput, Template, SaveSummary, Lines, SaveFeedback, Event, SaveSound, QuickSaveTest

### Community 10 - "Строки таблицы и счета"
Cohesion: 0.15
Nodes (4): push(), SheetRows, CatStats, GoogleTest

### Community 12 - "DesignSystem.kt"
Cohesion: 0.09
Nodes (27): clean(), signedMoney(), AccountScreen(), BalanceSpark(), dayLabel(), MiniStat(), AppIconScreen(), fabVisible() (+19 more)

### Community 13 - ".process"
Cohesion: 0.12
Nodes (9): PushItemEntity, PushProcessor, Reparsed, Trace, TripChoice, Auto, Picked, InboxCard() (+1 more)

### Community 14 - "OnboardingTest"
Cohesion: 0.16
Nodes (5): StatusEngine, Check, Inputs, Summary, OnboardingTest

### Community 15 - "TripEntity"
Cohesion: 0.18
Nodes (9): TripEntity, TripStats, Summary, TripStatus, State, ACTIVE, FINISHED, PLANNED (+1 more)

### Community 16 - "SmartClassifier.kt"
Cohesion: 0.24
Nodes (16): classify(), compatible(), contextCategory(), d(), Hint, hintFor(), hints(), MerchantHint (+8 more)

### Community 17 - ".afterOpen"
Cohesion: 0.11
Nodes (6): ControlTotals, MigrationGuard, Gen, Report, Callback, Callback

### Community 18 - ".cards"
Cohesion: 0.13
Nodes (13): Wrapped, Card, Period, Span, ALL, DAY, MONTH, QUARTER (+5 more)

### Community 19 - "ZeniScreens.kt"
Cohesion: 0.10
Nodes (18): Progress, AchievementCard(), achievementIcon(), CalChip(), cellBg(), dayWord(), FinCalendarScreen(), GameSettingsCard() (+10 more)

### Community 20 - "Pro-листы таблицы"
Cohesion: 0.13
Nodes (10): Pro, Calc, Group, AVAILABLE, CRYPTO, DEBT, INVEST, OTHER (+2 more)

### Community 21 - "AddScreen.kt"
Cohesion: 0.08
Nodes (26): Currency, CustomPeriod, fullName(), isExpression(), orderByUsage(), Privacy, AddScreen(), BasicField() (+18 more)

### Community 24 - "Коллекция товаров"
Cohesion: 0.15
Nodes (11): KnProduct, ZeniCollection, Price, ProductCard, ProductRow, Stats, StoreCard, StoreCmp (+3 more)

### Community 25 - "GeminiCheck.kt"
Cohesion: 0.09
Nodes (20): ApiError, call(), classify(), Outcome, API_DISABLED, BAD_KEY, BILLING, EMPTY (+12 more)

### Community 26 - "Доски (Boards)"
Cohesion: 0.19
Nodes (3): Board, Boards, Input

### Community 28 - ".norm"
Cohesion: 0.12
Nodes (14): KnText, Measures, MerchantMatcher, Match, Ambiguous, Known, New, Query (+6 more)

### Community 31 - "Приёмка и сохранение чеков"
Cohesion: 0.14
Nodes (5): Outcome, AlreadySaved, Error, Saved, AcceptanceTest

### Community 32 - "KnowledgeBackup"
Cohesion: 0.33
Nodes (5): KnowledgeBackup, Check, Entry, Manifest, Report

### Community 33 - "BackupSafety"
Cohesion: 0.16
Nodes (5): BackupSafety, Counts, Head, Slot, BackupSafetyTest

### Community 34 - "Group"
Cohesion: 0.18
Nodes (11): Group, AI, APP, BACKUP, BANK, DATA, GOOGLE, KNOWLEDGE (+3 more)

### Community 35 - "ReceiptItem"
Cohesion: 0.20
Nodes (4): ReceiptTables, ReceiptItem, itemKey(), ReceiptsFromSheetTest

### Community 36 - ".afterSave"
Cohesion: 0.10
Nodes (23): KnLog, KnMerchantAlias, KnProductAlias, KnRule, RuleScope, KnIntegrity, Counts, Issue (+15 more)

### Community 39 - ".classify"
Cohesion: 0.14
Nodes (3): Classifier, ClassifierTest, KindsTest

### Community 40 - "TripScreen.kt"
Cohesion: 0.16
Nodes (19): Country, rootMap(), tripDates(), ActionRow(), AttachOps(), ExclusionsDialog(), flagOf(), isoOfFlag() (+11 more)

### Community 41 - "OperationEntity"
Cohesion: 0.10
Nodes (9): RateBook, OperationEntity, balances(), OpConvert, Preview, PushLinkEntity, TransferRouteEntity, Repeat (+1 more)

### Community 43 - "UpdateUi.kt"
Cohesion: 0.23
Nodes (5): checkUpdate(), UpdateDialog(), UpdateState, Release, Updater

### Community 44 - "Text"
Cohesion: 0.17
Nodes (23): Text, GoogleAuth, GoogleScreen(), Info(), PreviewBlock(), applyBase(), Bullet(), CheckLine() (+15 more)

### Community 45 - "Status"
Cohesion: 0.25
Nodes (8): Status, AMBIGUOUS, CONFIRM, DAMAGED, KNOWN, MISSING, RECOGNIZED, UNREADABLE

### Community 46 - "KnTaxon"
Cohesion: 0.23
Nodes (6): KnTaxon, Taxonomy, AddResult, Added, Duplicate, Invalid

### Community 48 - "OtherScreens.kt"
Cohesion: 0.11
Nodes (20): rememberBackdropAnchor(), Choice(), DeleteAccountFlow(), DeletedAccountsDialog(), restoreAccount(), SwipeToConfirm(), Warn(), CatIcon() (+12 more)

### Community 49 - "BackdropTest"
Cohesion: 0.20
Nodes (3): Bg, C, BackdropTest

### Community 50 - "ManualPurchase"
Cohesion: 0.12
Nodes (10): newId(), Preview, ManualPurchase, Line, Match, Plan, Result, Error (+2 more)

### Community 52 - "Boards (модуль)"
Cohesion: 0.09
Nodes (21): Area, ChartSpec, NumFmt, St, BOLD, CARD, CARD_LABEL, CARD_SUB (+13 more)

### Community 53 - ".itemsFromJson"
Cohesion: 0.24
Nodes (6): ReceiptSaver, AddPlan, DeletePlan, Draft, RemovePlan, SavedReceipt()

### Community 55 - "ProductSplitTest.kt"
Cohesion: 0.22
Nodes (4): KnStatus, ProductSplit, Result, ProductSplitTest

### Community 57 - "AccountMatch (модуль)"
Cohesion: 0.25
Nodes (3): AccountMatch, Hit, AuditTest

### Community 58 - "CollectionScreen.kt"
Cohesion: 0.38
Nodes (14): ColChip(), CollectionError(), CollectionList(), CollectionScreen(), day(), deltaColor(), fmtQty(), Head() (+6 more)

### Community 59 - "Test"
Cohesion: 0.15
Nodes (6): Currency, ReceiptMath, Check, Doc, ItemMoney, Option

### Community 60 - "PriceIntel"
Cohesion: 0.17
Nodes (14): PriceIntel, Assortment, Check, Delta, Dir, DOWN, SAME, UP (+6 more)

### Community 61 - "DesignPolishTest (модуль)"
Cohesion: 0.17
Nodes (5): balanceSteps(), BalStep, GroupDigits, OffsetMapping, DesignPolishTest

### Community 63 - "AccountsV9Test.kt"
Cohesion: 0.15
Nodes (3): AccountKind, AccountsV9Test, Callback

### Community 64 - ".onCreate"
Cohesion: 0.06
Nodes (12): SecretStore, State, ENCRYPTED, NONE, PLAIN_FALLBACK, UNREADABLE, SyncWorker, Observer (+4 more)

### Community 69 - "applicationprovider"
Cohesion: 0.06
Nodes (6): PrefsBackup, AppIcons, Variant, AppIconTest, FullRestoreTest, GameBlockTest

### Community 70 - "CategoryEntity"
Cohesion: 0.10
Nodes (20): AppDb, Backup, Content, Budgets, BudgetState, AccountEntity, BudgetEntity, CategoryEntity (+12 more)

### Community 72 - "Integrity (модуль)"
Cohesion: 0.16
Nodes (8): Integrity, Issue, Level, ERROR, INFO, OK, WARN, Money

### Community 73 - "SmartReview.kt"
Cohesion: 0.25
Nodes (13): ZeniSheet(), AnswerRow(), BulkCard(), CheckNewSheet(), ItemDetails(), MathCard(), ProposalCard(), ProposalStyle (+5 more)

### Community 75 - "MerchantTypes"
Cohesion: 0.19
Nodes (11): MerchantTypes, Ctx, CLOTHING, COSMETICS, ELECTRONICS, FOOD_SERVICE, GROCERY, OTHER (+3 more)

### Community 77 - "Target"
Cohesion: 0.10
Nodes (20): Target, APPEARANCE, BANKS, BATTERY, CURRENCY, DEVICE_SECURITY, GEMINI, GEMINI_RECHECK (+12 more)

### Community 78 - "Setup"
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
Cohesion: 0.18
Nodes (16): Achievement, historyOps(), HistoryReport, Level, level(), Log, Rarity, COMMON (+8 more)

### Community 84 - "LogicTest.kt"
Cohesion: 0.05
Nodes (28): Analytics, Delta, Merchant, Summary, Candle, Candles, Export, calc() (+20 more)

### Community 87 - "Theme.kt"
Cohesion: 0.12
Nodes (9): AppearanceScreen(), BackdropSection(), HeaderArtCard(), Mini(), Preview(), Section(), Segmented(), ThemeCard() (+1 more)

### Community 88 - "release-candidate.yml (модуль)"
Cohesion: 0.13
Nodes (14): concurrency, cancel-in-progress, group, ref, jobs, name, on, workflow_dispatch (+6 more)

### Community 89 - "TripRules"
Cohesion: 0.18
Nodes (7): TripRules, Exclusions, Mode, AUTO, MANUAL, SMART, Suggestion

### Community 92 - "ci.yml (модуль)"
Cohesion: 0.14
Nodes (14): jobs, tests, if, name, run, uses, with, runs-on (+6 more)

### Community 94 - "rollback.yml (модуль)"
Cohesion: 0.15
Nodes (12): concurrency, cancel-in-progress, group, jobs, rollback, name, permissions, contents (+4 more)

### Community 95 - "rollback.yml (модуль)"
Cohesion: 0.15
Nodes (13): GH_TOKEN, TO, steps, env, if, name, run, uses (+5 more)

### Community 96 - "CandlesScreen.kt"
Cohesion: 0.06
Nodes (13): CandlesScreen(), Cell(), StatLine(), usd(), Art, ArtIcon(), CustomIcon(), isCustomIcon() (+5 more)

### Community 98 - ".decide"
Cohesion: 0.14
Nodes (16): Parsed, TxKind, CASHBACK, FEE, PLAIN, REFUND, WITHDRAWAL, TxType (+8 more)

### Community 103 - "IconStudio.kt"
Cohesion: 0.05
Nodes (28): Contrast, Hsl, Hsv, IconLook, IconLibrary, Group, Item, StudioPrefs (+20 more)

### Community 105 - "ReceiptEntity"
Cohesion: 0.16
Nodes (10): DupDecisions, ReceiptEntity, ReceiptStatus, ReceiptDup, Level, LIKELY, POSSIBLE, Match (+2 more)

### Community 106 - "MerchantPicker"
Cohesion: 0.27
Nodes (8): MerchantDirectory, Entry, Source, BANK, HISTORY, KNOWN, MerchantPicker(), subtitle()

### Community 108 - "release-candidate.yml (модуль)"
Cohesion: 0.20
Nodes (10): GH_TOKEN, rc, environment, runs-on, steps, timeout-minutes, env, name (+2 more)

### Community 109 - "rollback.yml (модуль)"
Cohesion: 0.20
Nodes (10): default, description, type, dry_run, to, on, workflow_dispatch, description (+2 more)

### Community 113 - ".load"
Cohesion: 0.15
Nodes (4): Appearance, HeaderArt, Art, HeaderArtTest

### Community 114 - "release-candidate.yml (модуль)"
Cohesion: 0.22
Nodes (9): with, cache-read-only, distribution, fetch-depth, java-version, name, path, ref (+1 more)

### Community 119 - "Status"
Cohesion: 0.25
Nodes (8): Status, DOWN, FIRST_IN_STORE, NEW_PRODUCT, NO_PRICE, SAME, UNKNOWN_PRODUCT, UP

### Community 120 - ".restore"
Cohesion: 0.09
Nodes (7): Importer, OldLinks, Special, TagsToSubs, baseAmount(), pull(), feeCategory()

### Community 123 - "startOfDay"
Cohesion: 0.17
Nodes (11): startOfDay(), ZeniInsights, Insight, Kind, AVG_PURCHASE, BUDGET, CATEGORY_CHANGE, CATEGORY_SHARE (+3 more)

### Community 125 - "BankFxTest"
Cohesion: 0.19
Nodes (3): Fx, Info, BankFxTest

### Community 126 - "ScanScreen.kt"
Cohesion: 0.13
Nodes (14): dayTitle(), chooseMath(), Counter(), KeyDialog(), KeySetup(), Photo(), progressLine(), ReceiptRow() (+6 more)

### Community 127 - "ScanScreen (модуль)"
Cohesion: 0.33
Nodes (6): RFilter, ALL, ARCHIVE, ERR, REVIEW, WORK

### Community 129 - ".add"
Cohesion: 0.14
Nodes (5): ReceiptImage, Added, Duplicate, Ok, Similar

### Community 130 - "State"
Cohesion: 0.18
Nodes (11): State, CHECKING, ERROR, INFO, N_A, NOT_CHECKED, NOT_SET, OFF (+3 more)

### Community 134 - "ZeniActivity.kt"
Cohesion: 0.09
Nodes (9): Seed, ImportScreen(), InfoCard(), InsightsScreen(), AppRoot(), isTab(), LockScreen(), SplashOverlay() (+1 more)

### Community 138 - "ManualPurchaseScreen.kt"
Cohesion: 0.44
Nodes (7): BackHandlerCompat(), ItemRow(), ManualPurchaseScreen(), num(), Pick, plain(), valid()

### Community 139 - ".resolve"
Cohesion: 0.21
Nodes (6): MerchantIdentity, Candidate, Resolution, MerchantName, RememberSpellingCard(), pickMerchant()

### Community 140 - ".of"
Cohesion: 0.31
Nodes (4): DeletePreview, Effect, Info, DeleteConfirmTest

### Community 142 - "StatusCenter.kt"
Cohesion: 0.27
Nodes (7): healthLines(), ReadinessRing(), ringColor(), ru(), shortName(), StatusCheckRow(), statusSubtitle()

### Community 146 - "ReceiptPlan.kt"
Cohesion: 0.29
Nodes (8): build(), Line, mixedTrips(), Mode, CATEGORIES, ITEMS, ONE, plain()

### Community 147 - "SubMode"
Cohesion: 0.20
Nodes (8): SubMode, ASK, MERCHANT, NONE, RULES, TYPE, SubSuggestion, subSuggestion()

### Community 148 - "Backdrop"
Cohesion: 0.26
Nodes (3): Backdrop, Cfg, Layout

### Community 150 - "Basis"
Cohesion: 0.20
Nodes (10): Basis, GEMINI, GROUP, HISTORY, MANUAL, MERCHANT, NONE, RULE (+2 more)

### Community 155 - "Fail"
Cohesion: 0.29
Nodes (7): Fail, BAD_KEY, BAD_RESPONSE, MODEL, NETWORK, OVERLOADED, QUOTA

### Community 156 - "AnalyticsScreen"
Cohesion: 0.43
Nodes (4): AnalyticsScreen(), Card(), Stat(), Title()

### Community 157 - "tripStateColor"
Cohesion: 0.38
Nodes (5): ReceiptTripCard(), TripRow(), TripSheet(), tripStateColor(), tripTitle()

### Community 159 - "Daily"
Cohesion: 0.13
Nodes (16): Daily, Cell, Day, Line, Mode, ACTIVITY, INCOME, OPS (+8 more)

### Community 161 - "Status"
Cohesion: 0.50
Nodes (4): Status, AMBIGUOUS, MISMATCH, OK

### Community 163 - "groupVote"
Cohesion: 0.60
Nodes (5): GroupVote, groupVote(), Agree, Conflict, None

### Community 165 - "Result"
Cohesion: 0.18
Nodes (11): CategoryStatus, CONFIRM, KNOWN, PROPOSED, ProductStatus, AMBIGUOUS, KNOWN, NEW (+3 more)

### Community 166 - "StatusScreen.kt"
Cohesion: 0.18
Nodes (15): ActionRow(), ago(), dateTime(), Hint(), IssueList(), IssueRow, Lvl, BAD (+7 more)

## Knowledge Gaps
- **223 isolated node(s):** `Auto`, `Picked`, `None`, `New`, `AlreadySaved` (+218 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 596 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **63 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `CategoryEntity` connect `CategoryEntity` to `money`, `База Room и журнал пушей`, `HomeScreen.kt`, `QuickSaveTest`, `Строки таблицы и счета`, `DesignSystem.kt`, `.process`, `SmartClassifier.kt`, `.cards`, `AddScreen.kt`, `InsightsTest`, `Коллекция товаров`, `Доски (Boards)`, `.handle`, `Приёмка и сохранение чеков`, `ReceiptItem`, `.afterSave`, `TripScreen.kt`, `OperationEntity`, `ContextClassificationTest (модуль)`, `CollectionScreenTest.kt`, `ManualPurchase`, `ThailandBankTest (модуль)`, `TravelReceiptTest (модуль)`, `SmartClassificationTest.kt`, `BankSafetyTest (модуль)`, `workmanagertestinithelper`, `applicationprovider`, `Integrity (модуль)`, `SmartReview.kt`, `Purpose`, `assertequals`, `LogicTest.kt`, `Block5Test`, `TripRules`, `ProgressWrappedTest`, `DailyTest`, `IconStudio.kt`, `ReceiptEntity`, `TravelStage3Test.kt`, `assertfalse`, `PurposeDailyTest.kt`, `ProSheetsTest`, `.restore`, `startOfDay`, `.of`, `MerchantSelectorTest`, `SubMode`, `.build`, `Daily`, `groupVote`, `.apply`, `Result`?**
  _High betweenness centrality (0.084) - this node is a cross-community bridge._
- **Are the 30 inferred relationships involving `OperationEntity` (e.g. with `.apply()` and `AddScreen()`) actually correct?**
  _`OperationEntity` has 30 INFERRED edges - model-reasoned connections that need verification._
- **What connects `Auto`, `Picked`, `None` to the rest of the system?**
  _223 weakly-connected nodes found - possible missing edges._
- **Should `SheetFormat` be split into smaller, more focused modules?**
  _Cohesion score 0.05263157894736842 - nodes in this community are weakly interconnected._
- **Why does `AppDb` connect `CategoryEntity` to `База Room и журнал пушей`, `MonetaApp`, `.process`, `TripEntity`, `SmartClassifier.kt`, `.afterOpen`, `KnowledgeTest`, `Коллекция товаров`, `.afterSave`, `Репозиторий знаний`, `MonetaApp.kt`, `OperationEntity`, `KnTaxon`, `ProductSplitTest.kt`, `applicationprovider`, `ReceiptEntity`, `MerchantPicker`, `.resolve`, `jsonobject`, `AppDb.kt`?**
  _High betweenness centrality (0.059) - this node is a cross-community bridge._
- **Are the 32 inferred relationships involving `CategoryEntity` (e.g. with `.run()` and `pull()`) actually correct?**
  _`CategoryEntity` has 32 INFERRED edges - model-reasoned connections that need verification._
- **Should `money` be split into smaller, more focused modules?**
  _Cohesion score 0.0841813135985199 - nodes in this community are weakly interconnected._