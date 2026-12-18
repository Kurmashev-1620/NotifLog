# Graph Report - notiflog  (2026-12-18)

## Corpus Check
- 198 files · ~274,366 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 31 file(s) not represented in the graph (top: .xml 22, (none) 2, .properties 2)

## Summary
- 3818 nodes · 12122 edges · 173 communities (108 shown, 65 thin omitted)
- Extraction: 93% EXTRACTED · 7% INFERRED · 0% AMBIGUOUS · INFERRED: 806 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `43d66049`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- SheetFormat
- .restore
- Backdrop.kt
- AppIcons.kt
- База Room и журнал пушей
- HomeScreen.kt
- ReceiptAi
- ImportTest.kt
- BudgetEntity
- Строки таблицы и счета
- Хранилище знаний
- DesignSystem.kt
- .process
- OnboardingTest
- TripEntity
- SmartClassifier.kt
- GoogleSync.kt
- .cards
- Pro-листы таблицы
- AddScreen
- KnowledgeTest
- RateEntity
- Коллекция товаров
- GeminiCheck.kt
- Доски (Boards)
- .handle
- .norm
- ReceiptQueue
- Формат Pro-листов
- Приёмка и сохранение чеков
- .restore
- BackupSafety
- StatusEngine
- .itemsFromJson
- KnTaxon
- Репозиторий знаний
- ScanScreen.kt
- .classify
- TripDetail
- OpConvertTest
- ContextClassificationTest
- UpdateUi.kt
- Text
- Status
- .afterSave
- CollectionScreenTest.kt
- CatIcon
- BackdropTest
- ManualPurchaseScreen
- ThailandBankTest (модуль)
- Boards (модуль)
- SavedReceipt
- TravelReceiptTest (модуль)
- ProductSplitTest.kt
- SmartClassification171Test.kt
- AccountMatch (модуль)
- CollectionList
- SmartClassification171Test
- PriceIntel
- DesignPolishTest (модуль)
- BankSafetyTest (модуль)
- applicationprovider
- SecretStore
- CustomIcons.kt
- .clear
- .load
- BankTransferTest.kt
- assertfalse
- OperationEntity
- .rate
- Integrity (модуль)
- StatusCenter.kt
- PushLogEntity
- MerchantPicker
- PurposeDailyTest.kt
- Target
- Setup
- DailyScreen
- ci.yml (модуль)
- release.yml (модуль)
- release.yml (модуль)
- Progress (модуль)
- LogicTest.kt
- GoogleAuth.kt
- Block5Test
- Theme (модуль)
- release-candidate.yml (модуль)
- TripRules
- SyncStatusTest
- PeriodType
- ci.yml (модуль)
- .add
- rollback.yml (модуль)
- rollback.yml (модуль)
- ProgressWrappedTest
- TxType
- MonetaWidget.kt
- KeepAliveService.kt
- assertequals
- assertnull
- IconLook
- ReceiptDup
- MerchantDirectory
- AppRoot
- release-candidate.yml (модуль)
- rollback.yml (модуль)
- PushListener.kt
- TravelStage3Test.kt
- AppIcons
- .update
- release-candidate.yml (модуль)
- Lvl
- PriceDiscountTest
- ProSheetsTest
- Analysis (модуль)
- Status
- .apply
- ReceiptQueue.kt
- startOfDay
- .observations
- BankFxTest
- ReceiptScreen
- ScanScreen (модуль)
- ReceiptDateTest.kt
- Logic.kt
- PushLogCardScreen
- StatusCenter
- IconStudio.kt
- MerchantName
- .of
- backdrop_slices.py
- ZeniActivity.kt
- AppearanceScreen
- .resolve
- ReceiptItem
- ReceiptPlan.kt
- SubMode
- Backdrop
- RecognitionLog
- Basis
- ManualPurchaseTest.kt
- .journal
- AcceptanceTest.kt
- OnboardingTest.kt
- TableVaultTest
- ReceiptDupScreen
- KnowledgeBackup
- Daily
- DeleteAccount.kt
- AppIconTest.kt
- asserttrue
- KnEntities.kt
- .soon
- AnalyticsScreen
- StatusScreen
- .build
- .start
- DayPart
- Flow
- Status
- Outcome

## God Nodes (most connected - your core abstractions)
1. `MonetaDao` - 177 edges
2. `OperationEntity` - 136 edges
3. `CategoryEntity` - 126 edges
4. `AccountEntity` - 109 edges
5. `ReceiptEntity` - 89 edges
6. `ReceiptItem` - 76 edges
7. `money()` - 74 edges
8. `Text` - 64 edges
9. `MonetaApp` - 56 edges
10. `AppDb` - 55 edges

## Surprising Connections (you probably didn't know these)
- `AddScreen()` --calls--> `isExpression()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/AddScreen.kt → moneta/src/main/java/com/kurmashev/moneta/data/Logic.kt
- `save()` --calls--> `run()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/ScanScreen.kt → moneta/src/main/java/com/kurmashev/moneta/google/GoogleSync.kt
- `pull()` --calls--> `AccountEntity`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/google/GoogleSync.kt → moneta/src/main/java/com/kurmashev/moneta/data/Entities.kt
- `pull()` --calls--> `CategoryEntity`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/google/GoogleSync.kt → moneta/src/main/java/com/kurmashev/moneta/data/Entities.kt
- `pull()` --calls--> `TransferEntity`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/google/GoogleSync.kt → moneta/src/main/java/com/kurmashev/moneta/data/Entities.kt

## Import Cycles
- None detected.

## Communities (173 total, 65 thin omitted)

### Community 0 - "SheetFormat"
Cohesion: 0.22
Nodes (4): sheet(), SheetFormat, Pal, SheetDef

### Community 1 - ".restore"
Cohesion: 0.10
Nodes (3): pull(), push(), DueRecurringBanner()

### Community 2 - "Backdrop.kt"
Cohesion: 0.14
Nodes (7): backdrop(), BackdropAnchor, backdropList(), backdropRoot(), rememberBackdropAnchor(), rememberSegs(), Segs

### Community 3 - "AppIcons.kt"
Cohesion: 0.14
Nodes (9): AppIconImage(), IconCard(), IconPreview(), PreviewMode, HOME, LIST, LOCK, SPLASH (+1 more)

### Community 6 - "HomeScreen.kt"
Cohesion: 0.07
Nodes (36): money(), moneyShort(), symbol(), BudgetBar(), BudgetCard(), budgetColor(), BudgetDialog(), BudgetsScreen() (+28 more)

### Community 7 - "ReceiptAi"
Cohesion: 0.13
Nodes (13): ReceiptAi, AiException, Fail, BAD_KEY, BAD_RESPONSE, MODEL, NETWORK, OVERLOADED (+5 more)

### Community 8 - "ImportTest.kt"
Cohesion: 0.08
Nodes (8): Export, ImpOp, ImportParser, ImportResult, ImpTransfer, ParsedImport, XlsxReader, ImportTest

### Community 9 - "BudgetEntity"
Cohesion: 0.17
Nodes (7): Budgets, BudgetEntity, moneyRaw(), budgetMonths(), QuickInput, Template, QuickSaveTest

### Community 10 - "Строки таблицы и счета"
Cohesion: 0.14
Nodes (3): SheetRows, CatStats, GoogleTest

### Community 11 - "Хранилище знаний"
Cohesion: 0.09
Nodes (3): KnMerchantAlias, KnowledgeDao, CollectionData

### Community 12 - "DesignSystem.kt"
Cohesion: 0.11
Nodes (22): clean(), signedMoney(), AccountScreen(), BalanceSpark(), dayLabel(), MiniStat(), AppIconScreen(), fabVisible() (+14 more)

### Community 13 - ".process"
Cohesion: 0.10
Nodes (11): PushItemEntity, SourceRuleEntity, Parsed, PushProcessor, Reparsed, Trace, TripChoice, Auto (+3 more)

### Community 15 - "TripEntity"
Cohesion: 0.13
Nodes (15): Country, TripEntity, TripStats, Summary, TripStatus, State, ACTIVE, FINISHED (+7 more)

### Community 16 - "SmartClassifier.kt"
Cohesion: 0.11
Nodes (32): CategoryStatus, CONFIRM, KNOWN, PROPOSED, classify(), compatible(), contextCategory(), d() (+24 more)

### Community 17 - "GoogleSync.kt"
Cohesion: 0.11
Nodes (16): baseAmount(), create(), email(), ensureLayout(), ensureSpreadsheet(), info(), read(), Result (+8 more)

### Community 18 - ".cards"
Cohesion: 0.12
Nodes (13): Wrapped, Card, Period, Span, ALL, DAY, MONTH, QUARTER (+5 more)

### Community 20 - "Pro-листы таблицы"
Cohesion: 0.14
Nodes (10): Pro, Calc, Group, AVAILABLE, CRYPTO, DEBT, INVEST, OTHER (+2 more)

### Community 21 - "AddScreen"
Cohesion: 0.09
Nodes (28): fullName(), orderByUsage(), AddScreen(), BasicField(), CalculatorDialog(), CatCell(), CategoryPicker(), DateChip() (+20 more)

### Community 22 - "KnowledgeTest"
Cohesion: 0.07
Nodes (7): ControlTotals, MigrationGuard, Gen, Report, KnowledgeTest, Callback, Callback

### Community 23 - "RateEntity"
Cohesion: 0.12
Nodes (8): BaseCurrency, DayRate, Outcome, Blocked, Done, RateEntity, Prefs, BaseCurrencyChangeTest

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
Cohesion: 0.11
Nodes (14): KnText, Measures, MerchantMatcher, Match, Ambiguous, Known, New, Query (+6 more)

### Community 29 - "ReceiptQueue"
Cohesion: 0.06
Nodes (9): ReceiptImage, ReceiptQueue, Added, Duplicate, Ok, Similar, NetworkCallback, ReceiptWorker (+1 more)

### Community 33 - "BackupSafety"
Cohesion: 0.15
Nodes (5): BackupSafety, Counts, Head, Slot, BackupSafetyTest

### Community 34 - "StatusEngine"
Cohesion: 0.09
Nodes (26): StatusEngine, Check, Group, AI, APP, BACKUP, BANK, DATA (+18 more)

### Community 35 - ".itemsFromJson"
Cohesion: 0.14
Nodes (4): Preview, ReceiptTables, ReceiptsFromSheetTest, SmartClassificationTest

### Community 36 - "KnTaxon"
Cohesion: 0.15
Nodes (13): KnTaxon, KnIntegrity, Counts, Issue, Level, ERROR, OK, WARN (+5 more)

### Community 38 - "ScanScreen.kt"
Cohesion: 0.08
Nodes (9): GoogleAuth, SyncWorker, MonetaApp, chooseMath(), rekey(), save(), tripOfItem(), Found (+1 more)

### Community 39 - ".classify"
Cohesion: 0.14
Nodes (3): Classifier, ClassifierTest, KindsTest

### Community 40 - "TripDetail"
Cohesion: 0.15
Nodes (19): rootMap(), OperationsScreen(), ReceiptTripCard(), tripDates(), TripRow(), TripSheet(), tripStateColor(), tripTitle() (+11 more)

### Community 41 - "OpConvertTest"
Cohesion: 0.27
Nodes (3): OpConvert, Preview, OpConvertTest

### Community 42 - "ContextClassificationTest"
Cohesion: 0.10
Nodes (5): Knowledge, MerchantIdentity, ReceiptMerchantChange, pickMerchant(), ContextClassificationTest

### Community 43 - "UpdateUi.kt"
Cohesion: 0.26
Nodes (4): UpdateDialog(), UpdateState, Release, Updater

### Community 44 - "Text"
Cohesion: 0.29
Nodes (20): Text, hasPushAccess(), applyBase(), Bullet(), CheckLine(), CurrencyStep(), fieldColors(), GeminiStep() (+12 more)

### Community 45 - "Status"
Cohesion: 0.25
Nodes (8): Status, AMBIGUOUS, CONFIRM, DAMAGED, KNOWN, MISSING, RECOGNIZED, UNREADABLE

### Community 46 - ".afterSave"
Cohesion: 0.17
Nodes (12): KnRule, RuleScope, Learning, Decision, ProductChoice, Report, RuleEngine, Decision (+4 more)

### Community 48 - "CatIcon"
Cohesion: 0.18
Nodes (14): AccountKind, isCustomIcon(), DeletedAccountsDialog(), restoreAccount(), CatIcon(), AccountDialog(), AccountGroups, AccountRow() (+6 more)

### Community 50 - "ManualPurchaseScreen"
Cohesion: 0.17
Nodes (14): ManualPurchase, Line, Match, Plan, Result, Error, Saved, BackHandlerCompat() (+6 more)

### Community 52 - "Boards (модуль)"
Cohesion: 0.09
Nodes (21): Area, ChartSpec, NumFmt, St, BOLD, CARD, CARD_LABEL, CARD_SUB (+13 more)

### Community 53 - "SavedReceipt"
Cohesion: 0.25
Nodes (6): ReceiptSaver, AddPlan, DeletePlan, Draft, RemovePlan, SavedReceipt()

### Community 55 - "ProductSplitTest.kt"
Cohesion: 0.18
Nodes (5): KnProductAlias, KnStatus, ProductSplit, Result, ProductSplitTest

### Community 57 - "AccountMatch (модуль)"
Cohesion: 0.16
Nodes (8): AccountMatch, Hit, PushRouting, Decision, Op, Review, Transfer, AuditTest

### Community 58 - "CollectionList"
Cohesion: 0.31
Nodes (13): ColChip(), CollectionError(), CollectionList(), CollectionScreen(), day(), deltaColor(), fmtQty(), Head() (+5 more)

### Community 59 - "SmartClassification171Test"
Cohesion: 0.15
Nodes (6): ReceiptMath, Check, Doc, ItemMoney, Option, SmartClassification171Test

### Community 60 - "PriceIntel"
Cohesion: 0.17
Nodes (14): PriceIntel, Assortment, Check, Delta, Dir, DOWN, SAME, UP (+6 more)

### Community 61 - "DesignPolishTest (модуль)"
Cohesion: 0.17
Nodes (5): balanceSteps(), BalStep, GroupDigits, OffsetMapping, DesignPolishTest

### Community 64 - "SecretStore"
Cohesion: 0.15
Nodes (6): SecretStore, State, ENCRYPTED, NONE, PLAIN_FALLBACK, UNREADABLE

### Community 65 - "CustomIcons.kt"
Cohesion: 0.13
Nodes (7): Art, ArtIcon(), CustomIcon(), IconFiles, L, path(), WalletRedMint()

### Community 67 - ".load"
Cohesion: 0.18
Nodes (3): Appearance, themeIdOf(), ThemesTest

### Community 69 - "assertfalse"
Cohesion: 0.07
Nodes (4): PrefsBackup, FullRestoreTest, GameBlockTest, InsightsTest

### Community 70 - "OperationEntity"
Cohesion: 0.12
Nodes (20): AppDb, Backup, Content, AccountEntity, CategoryEntity, MerchantRuleEntity, newId(), OperationEntity (+12 more)

### Community 72 - "Integrity (модуль)"
Cohesion: 0.17
Nodes (8): Integrity, Issue, Level, ERROR, INFO, OK, WARN, Money

### Community 73 - "StatusCenter.kt"
Cohesion: 0.09
Nodes (7): SaveSummary, Lines, SaveBanner(), SaveFeedback, Event, SaveSound, SummaryRow()

### Community 74 - "PushLogEntity"
Cohesion: 0.12
Nodes (3): PushLinkEntity, PushLogEntity, TransferRouteEntity

### Community 75 - "MerchantPicker"
Cohesion: 0.13
Nodes (19): MerchantTypes, Ctx, CLOTHING, COSMETICS, ELECTRONICS, FOOD_SERVICE, GROCERY, OTHER (+11 more)

### Community 76 - "PurposeDailyTest.kt"
Cohesion: 0.16
Nodes (3): Purpose, PurposeDialog(), PurposeDailyTest

### Community 77 - "Target"
Cohesion: 0.10
Nodes (20): Target, APPEARANCE, BANKS, BATTERY, CURRENCY, DEVICE_SECURITY, GEMINI, GEMINI_RECHECK (+12 more)

### Community 79 - "DailyScreen"
Cohesion: 0.16
Nodes (21): Progress, WrappedScreen(), AchievementCard(), achievementIcon(), CalChip(), cellBg(), DailyScreen(), dayWord() (+13 more)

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
Cohesion: 0.10
Nodes (13): Analytics, Delta, Merchant, Summary, Retention, DateRange, AnalyticsTest, BudgetTest (+5 more)

### Community 85 - "GoogleAuth.kt"
Cohesion: 0.14
Nodes (4): await(), GoogleScreen(), Info(), PreviewBlock()

### Community 88 - "release-candidate.yml (модуль)"
Cohesion: 0.13
Nodes (14): concurrency, cancel-in-progress, group, ref, jobs, name, on, workflow_dispatch (+6 more)

### Community 89 - "TripRules"
Cohesion: 0.18
Nodes (7): TripRules, Exclusions, Mode, AUTO, MANUAL, SMART, Suggestion

### Community 91 - "PeriodType"
Cohesion: 0.13
Nodes (16): Candle, Candles, RateBook, PeriodType, DAY, MONTH, PERIOD, WEEK (+8 more)

### Community 92 - "ci.yml (модуль)"
Cohesion: 0.14
Nodes (14): jobs, tests, if, name, run, uses, with, runs-on (+6 more)

### Community 93 - ".add"
Cohesion: 0.19
Nodes (4): Importer, OldLinks, RuleIssues, Issue

### Community 94 - "rollback.yml (модуль)"
Cohesion: 0.15
Nodes (12): concurrency, cancel-in-progress, group, jobs, rollback, name, permissions, contents (+4 more)

### Community 95 - "rollback.yml (модуль)"
Cohesion: 0.15
Nodes (13): GH_TOKEN, TO, steps, env, if, name, run, uses (+5 more)

### Community 98 - "TxType"
Cohesion: 0.17
Nodes (10): TxKind, CASHBACK, FEE, PLAIN, REFUND, WITHDRAWAL, TxType, EXPENSE (+2 more)

### Community 103 - "IconLook"
Cohesion: 0.06
Nodes (28): Contrast, Hsl, Hsv, IconLook, IconLibrary, Group, Item, StudioPrefs (+20 more)

### Community 105 - "ReceiptDup"
Cohesion: 0.30
Nodes (6): ReceiptDup, Level, LIKELY, POSSIBLE, Match, Pair2

### Community 106 - "MerchantDirectory"
Cohesion: 0.30
Nodes (6): MerchantDirectory, Entry, Source, BANK, HISTORY, KNOWN

### Community 107 - "AppRoot"
Cohesion: 0.11
Nodes (10): InsightsScreen(), checkUpdate(), AppRoot(), isTab(), LockScreen(), SplashOverlay(), Tab, ZeniActivity (+2 more)

### Community 108 - "release-candidate.yml (модуль)"
Cohesion: 0.20
Nodes (10): GH_TOKEN, rc, environment, runs-on, steps, timeout-minutes, env, name (+2 more)

### Community 109 - "rollback.yml (модуль)"
Cohesion: 0.20
Nodes (10): default, description, type, dry_run, to, on, workflow_dispatch, description (+2 more)

### Community 113 - ".update"
Cohesion: 0.15
Nodes (4): HeaderArtCard(), HeaderArt, Art, HeaderArtTest

### Community 114 - "release-candidate.yml (модуль)"
Cohesion: 0.22
Nodes (9): with, cache-read-only, distribution, fetch-depth, java-version, name, path, ref (+1 more)

### Community 115 - "Lvl"
Cohesion: 0.40
Nodes (5): Lvl, BAD, INFO, OK, WARN

### Community 119 - "Status"
Cohesion: 0.25
Nodes (8): Status, DOWN, FIRST_IN_STORE, NEW_PRODUCT, NO_PRICE, SAME, UNKNOWN_PRODUCT, UP

### Community 120 - ".apply"
Cohesion: 0.15
Nodes (3): Special, TagsToSubs, feeCategory()

### Community 123 - "startOfDay"
Cohesion: 0.12
Nodes (15): BudgetState, range(), startOfDay(), Recurring, Suggestion, ZeniInsights, Insight, Kind (+7 more)

### Community 125 - "BankFxTest"
Cohesion: 0.18
Nodes (3): Fx, Info, BankFxTest

### Community 126 - "ReceiptScreen"
Cohesion: 0.18
Nodes (16): dayTitle(), CategoryChips(), ConvertOpDialog(), ConvertTransferDialog(), Frame(), PreviewBlock(), rateLine(), Counter() (+8 more)

### Community 127 - "ScanScreen (модуль)"
Cohesion: 0.33
Nodes (6): RFilter, ALL, ARCHIVE, ERR, REVIEW, WORK

### Community 129 - "Logic.kt"
Cohesion: 0.15
Nodes (9): calc(), Currency, CustomPeriod, evalExpr(), isExpression(), Privacy, ImportScreen(), InfoCard() (+1 more)

### Community 134 - "PushLogCardScreen"
Cohesion: 0.21
Nodes (11): PushStatus, Compare(), Field(), kindLabel(), LogRow(), PushLogCardScreen(), PushLogLink(), PushLogScreen() (+3 more)

### Community 139 - "MerchantName"
Cohesion: 0.31
Nodes (4): Candidate, Resolution, MerchantName, RememberSpellingCard()

### Community 140 - ".of"
Cohesion: 0.35
Nodes (4): DeletePreview, Effect, Info, DeleteConfirmTest

### Community 143 - "AppearanceScreen"
Cohesion: 0.40
Nodes (8): AppearanceScreen(), BackdropSection(), Mini(), Preview(), Section(), Segmented(), ThemeCard(), Palette

### Community 145 - "ReceiptItem"
Cohesion: 0.15
Nodes (16): ReceiptItem, ZeniSheet(), AnswerRow(), BulkCard(), CheckNewSheet(), ItemDetails(), itemKey(), MathCard() (+8 more)

### Community 146 - "ReceiptPlan.kt"
Cohesion: 0.29
Nodes (8): build(), Line, mixedTrips(), Mode, CATEGORIES, ITEMS, ONE, plain()

### Community 147 - "SubMode"
Cohesion: 0.25
Nodes (6): SubMode, ASK, MERCHANT, NONE, RULES, TYPE

### Community 148 - "Backdrop"
Cohesion: 0.31
Nodes (4): Backdrop, Bg, Cfg, Layout

### Community 150 - "Basis"
Cohesion: 0.20
Nodes (10): Basis, GEMINI, GROUP, HISTORY, MANUAL, MERCHANT, NONE, RULE (+2 more)

### Community 158 - "KnowledgeBackup"
Cohesion: 0.33
Nodes (5): KnowledgeBackup, Check, Entry, Manifest, Report

### Community 159 - "Daily"
Cohesion: 0.11
Nodes (15): Daily, Cell, Day, Line, Mode, ACTIVITY, INCOME, OPS (+7 more)

### Community 160 - "DeleteAccount.kt"
Cohesion: 0.42
Nodes (4): Choice(), DeleteAccountFlow(), SwipeToConfirm(), Warn()

### Community 165 - "AnalyticsScreen"
Cohesion: 0.36
Nodes (5): AnalyticsScreen(), Card(), Stat(), Title(), PeriodArrows()

### Community 166 - "StatusScreen"
Cohesion: 0.13
Nodes (17): healthLines(), ReadinessRing(), ringColor(), ru(), shortName(), StatusCheckRow(), statusSubtitle(), ActionRow() (+9 more)

### Community 169 - "DayPart"
Cohesion: 0.40
Nodes (5): DayPart, DAY, EVENING, MORNING, NIGHT

### Community 170 - "Flow"
Cohesion: 0.40
Nodes (5): Flow, COMPLETED, IN_PROGRESS, NOT_STARTED, SKIPPED

### Community 171 - "Status"
Cohesion: 0.50
Nodes (4): Status, AMBIGUOUS, MISMATCH, OK

### Community 172 - "Outcome"
Cohesion: 0.50
Nodes (4): Outcome, AlreadySaved, Error, Saved

## Knowledge Gaps
- **223 isolated node(s):** `Auto`, `Picked`, `None`, `New`, `AlreadySaved` (+218 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 600 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **65 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `AccountEntity` connect `OperationEntity` to `.restore`, `База Room и журнал пушей`, `PushLogCardScreen`, `Строки таблицы и счета`, `.of`, `.process`, `TripEntity`, `Pro-листы таблицы`, `AddScreen`, `RateEntity`, `ManualPurchaseTest.kt`, `Доски (Boards)`, `.handle`, `Приёмка и сохранение чеков`, `DeleteAccount.kt`, `.itemsFromJson`, `OpConvertTest`, `ContextClassificationTest`, `CatIcon`, `ManualPurchaseScreen`, `ThailandBankTest (модуль)`, `SavedReceipt`, `TravelReceiptTest (модуль)`, `AccountMatch (модуль)`, `DesignPolishTest (модуль)`, `BankSafetyTest (модуль)`, `BankTransferTest.kt`, `assertfalse`, `.rate`, `Integrity (модуль)`, `PushLogEntity`, `LogicTest.kt`, `Block5Test`, `TripRules`, `.add`, `ProgressWrappedTest`, `TravelStage3Test.kt`, `PriceDiscountTest`, `ProSheetsTest`, `BankFxTest`, `ReceiptScreen`?**
  _High betweenness centrality (0.093) - this node is a cross-community bridge._
- **Are the 28 inferred relationships involving `OperationEntity` (e.g. with `.apply()` and `.r167_addItem_toBankLinkedReceipt_doesNotIncreaseCharge()`) actually correct?**
  _`OperationEntity` has 28 INFERRED edges - model-reasoned connections that need verification._
- **What connects `Auto`, `Picked`, `None` to the rest of the system?**
  _223 weakly-connected nodes found - possible missing edges._
- **Should `.restore` be split into smaller, more focused modules?**
  _Cohesion score 0.10114942528735632 - nodes in this community are weakly interconnected._
- **Why does `CategoryEntity` connect `OperationEntity` to `.restore`, `База Room и журнал пушей`, `HomeScreen.kt`, `BudgetEntity`, `Строки таблицы и счета`, `.of`, `.process`, `SmartClassifier.kt`, `ReceiptItem`, `.cards`, `.resolve`, `AddScreen`, `RateEntity`, `Коллекция товаров`, `ManualPurchaseTest.kt`, `Доски (Boards)`, `.handle`, `.journal`, `Daily`, `Приёмка и сохранение чеков`, `.itemsFromJson`, `KnTaxon`, `.build`, `TripDetail`, `OpConvertTest`, `ContextClassificationTest`, `ThailandBankTest (модуль)`, `TravelReceiptTest (модуль)`, `BankSafetyTest (модуль)`, `BankTransferTest.kt`, `assertfalse`, `Integrity (модуль)`, `PurposeDailyTest.kt`, `LogicTest.kt`, `Block5Test`, `TripRules`, `ProgressWrappedTest`, `assertequals`, `IconLook`, `TravelStage3Test.kt`, `ProSheetsTest`, `.apply`, `startOfDay`, `ReceiptScreen`?**
  _High betweenness centrality (0.089) - this node is a cross-community bridge._
- **Are the 31 inferred relationships involving `CategoryEntity` (e.g. with `.run()` and `pull()`) actually correct?**
  _`CategoryEntity` has 31 INFERRED edges - model-reasoned connections that need verification._
- **Should `Backdrop.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.13846153846153847 - nodes in this community are weakly interconnected._