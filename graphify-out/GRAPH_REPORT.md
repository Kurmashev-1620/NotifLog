# Graph Report - notiflog  (2026-12-17)

## Corpus Check
- 197 files · ~271,807 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 31 file(s) not represented in the graph (top: .xml 22, (none) 2, .properties 2)

## Summary
- 3773 nodes · 11938 edges · 169 communities (111 shown, 58 thin omitted)
- Extraction: 93% EXTRACTED · 7% INFERRED · 0% AMBIGUOUS · INFERRED: 797 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `e450c7ba`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- SheetFormat
- Recurring
- Backdrop.kt
- AppIcons.kt
- База Room и журнал пушей
- ScanScreen.kt
- HomeScreen.kt
- ReceiptAi
- Import.kt
- moneyRaw
- Строки таблицы и счета
- Хранилище знаний
- DesignSystem.kt
- .process
- OnboardingTest
- TripEntity
- SmartClassifier.kt
- GoogleSync.kt
- .clear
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
- .restore
- BackupSafety
- StatusEngine
- ReceiptItem
- KnRule
- Репозиторий знаний
- SyncWorker
- .classify
- TripDetail
- .toTransfer
- ContextClassificationTest (модуль)
- Updater
- Text
- Status
- KnMerchant
- CollectionList
- AccountsScreen
- BackdropTest
- ManualPurchase
- ThailandBankTest (модуль)
- Boards (модуль)
- .itemsFromJson
- TravelReceiptTest (модуль)
- ProductSplitTest.kt
- SmartClassificationTest.kt
- AccountMatch (модуль)
- ManualPurchaseScreen
- SmartClassification171Test.kt
- PriceIntel
- DesignPolishTest (модуль)
- BankSafetyTest (модуль)
- applicationprovider
- AppIconTest.kt
- IconFiles
- RestoreIssues
- .load
- BankTransferTest.kt
- FullRestoreTest.kt
- OperationEntity
- .rate
- Integrity (модуль)
- .deltas
- ReceiptStuckTest.kt
- MerchantTypes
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
- CandlesScreen.kt
- ci.yml (модуль)
- Group
- rollback.yml (модуль)
- rollback.yml (модуль)
- WrappedScreen.kt
- ProgressWrappedTest
- TxType
- MonetaWidget.kt
- KeepAliveService.kt
- assertnull
- assertequals
- IconLook
- ReceiptEntity
- MerchantPicker
- .onCreate
- release-candidate.yml (модуль)
- rollback.yml (модуль)
- PushListener.kt
- TravelStage3Test.kt
- assertfalse
- .update
- release-candidate.yml (модуль)
- Lvl
- PriceDiscountTest
- Trips.kt
- Analysis (модуль)
- Status
- .restore
- ReceiptQueue.kt
- startOfDay
- .observations
- BankFxTest
- ReceiptScreen
- ScanScreen (модуль)
- ReceiptDateTest.kt
- ReceiptImage
- ZeniActivity.kt
- PushStep
- IconStudio.kt
- MerchantName
- .of
- backdrop_slices.py
- MoreScreen
- AppearanceScreen
- .resolve
- Test
- ReceiptPlan.kt
- SubMode
- Backdrop
- Basis
- .work
- ImportTest
- NewTripDialog
- Export
- TableVaultTest
- XlsxReader
- Test
- Daily
- withtransaction
- productUses
- groupVote
- .apply
- CategoryStatus
- StatusScreen
- ProductStatus
- NetworkCallback

## God Nodes (most connected - your core abstractions)
1. `MonetaDao` - 174 edges
2. `OperationEntity` - 133 edges
3. `CategoryEntity` - 125 edges
4. `AccountEntity` - 107 edges
5. `ReceiptEntity` - 89 edges
6. `ReceiptItem` - 76 edges
7. `money()` - 74 edges
8. `Text` - 64 edges
9. `MonetaApp` - 55 edges
10. `AppDb` - 55 edges

## Surprising Connections (you probably didn't know these)
- `AddScreen()` --calls--> `isExpression()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/AddScreen.kt → moneta/src/main/java/com/kurmashev/moneta/data/Logic.kt
- `CatIcon()` --calls--> `isCustomIcon()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/HomeScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/CustomIcons.kt
- `CollectionList()` --calls--> `rememberBackdropAnchor()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/CollectionScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/Backdrop.kt
- `HomeScreen()` --calls--> `rememberBackdropAnchor()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/HomeScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/Backdrop.kt
- `AccountsScreen()` --calls--> `rememberBackdropAnchor()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/OtherScreens.kt → moneta/src/main/java/com/kurmashev/moneta/ui/Backdrop.kt

## Import Cycles
- None detected.

## Communities (169 total, 58 thin omitted)

### Community 0 - "SheetFormat"
Cohesion: 0.21
Nodes (4): SheetFormat, Pal, SheetDef, SheetInfo

### Community 1 - "Recurring"
Cohesion: 0.33
Nodes (5): Recurring, Suggestion, DueRecurringBanner(), RecurringDialog(), RecurringScreen()

### Community 2 - "Backdrop.kt"
Cohesion: 0.14
Nodes (8): backdrop(), BackdropAnchor, backdropList(), backdropRoot(), rememberBackdropAnchor(), rememberSegs(), rootPage(), Segs

### Community 3 - "AppIcons.kt"
Cohesion: 0.14
Nodes (10): AppIconImage(), AppIconScreen(), IconCard(), IconPreview(), PreviewMode, HOME, LIST, LOCK (+2 more)

### Community 4 - "База Room и журнал пушей"
Cohesion: 0.05
Nodes (3): MonetaDao, CatUsage, PushLogEntity

### Community 5 - "ScanScreen.kt"
Cohesion: 0.15
Nodes (4): MonetaApp, chooseMath(), rekey(), UpdateState

### Community 6 - "HomeScreen.kt"
Cohesion: 0.06
Nodes (51): clean(), Currency, CustomPeriod, isExpression(), money(), moneyShort(), signedMoney(), symbol() (+43 more)

### Community 7 - "ReceiptAi"
Cohesion: 0.10
Nodes (14): TripSheet, ReceiptAi, AiException, Fail, BAD_KEY, BAD_RESPONSE, MODEL, NETWORK (+6 more)

### Community 8 - "Import.kt"
Cohesion: 0.20
Nodes (5): ImpOp, ImportParser, ImportResult, ImpTransfer, ParsedImport

### Community 9 - "moneyRaw"
Cohesion: 0.11
Nodes (9): moneyRaw(), QuickInput, Template, SaveSummary, Lines, SaveFeedback, Event, SaveSound (+1 more)

### Community 10 - "Строки таблицы и счета"
Cohesion: 0.12
Nodes (4): push(), SheetRows, CatStats, GoogleTest

### Community 12 - "DesignSystem.kt"
Cohesion: 0.08
Nodes (32): Privacy, fabVisible(), Motion, pressable(), Z, ZC, ZeniAmount(), ZeniButton() (+24 more)

### Community 13 - ".process"
Cohesion: 0.09
Nodes (11): PushItemEntity, Parsed, PushProcessor, Reparsed, Trace, TripChoice, Auto, Picked (+3 more)

### Community 14 - "OnboardingTest"
Cohesion: 0.10
Nodes (3): leftText(), integrityResult(), OnboardingTest

### Community 15 - "TripEntity"
Cohesion: 0.18
Nodes (8): TripEntity, TripStatus, State, ACTIVE, FINISHED, PLANNED, TripTables, tripDays()

### Community 16 - "SmartClassifier.kt"
Cohesion: 0.26
Nodes (16): classify(), compatible(), d(), Hint, hintFor(), hints(), MerchantHint, merchantHint() (+8 more)

### Community 17 - "GoogleSync.kt"
Cohesion: 0.14
Nodes (15): create(), email(), ensureLayout(), ensureSpreadsheet(), info(), read(), Result, run() (+7 more)

### Community 18 - ".clear"
Cohesion: 0.13
Nodes (13): Wrapped, Card, Period, Span, ALL, DAY, MONTH, QUARTER (+5 more)

### Community 20 - "Pro-листы таблицы"
Cohesion: 0.13
Nodes (3): Pro, Calc, ProSheetsTest

### Community 21 - "AddScreen.kt"
Cohesion: 0.09
Nodes (26): fullName(), orderByUsage(), AddScreen(), BasicField(), CalculatorDialog(), CatCell(), CategoryPicker(), DateChip() (+18 more)

### Community 22 - "KnowledgeTest"
Cohesion: 0.12
Nodes (3): KnowledgeTest, Callback, Callback

### Community 24 - "Коллекция товаров"
Cohesion: 0.15
Nodes (11): KnProduct, ZeniCollection, Price, ProductCard, ProductRow, Stats, StoreCard, StoreCmp (+3 more)

### Community 25 - "GeminiCheck.kt"
Cohesion: 0.09
Nodes (20): ApiError, call(), classify(), Outcome, API_DISABLED, BAD_KEY, BILLING, EMPTY (+12 more)

### Community 26 - "Доски (Boards)"
Cohesion: 0.16
Nodes (7): Area, Board, Boards, Input, ChartSpec, NumFmt, Styled

### Community 28 - ".norm"
Cohesion: 0.11
Nodes (14): KnText, Measures, MerchantMatcher, Match, Ambiguous, Known, New, Query (+6 more)

### Community 29 - "ReceiptQueue"
Cohesion: 0.20
Nodes (5): ReceiptQueue, Added, Duplicate, Ok, Similar

### Community 31 - "Приёмка и сохранение чеков"
Cohesion: 0.14
Nodes (6): Outcome, AlreadySaved, Error, Saved, AcceptanceTest, Callback

### Community 32 - ".restore"
Cohesion: 0.16
Nodes (6): KnJson, KnowledgeBackup, Check, Entry, Manifest, Report

### Community 33 - "BackupSafety"
Cohesion: 0.08
Nodes (9): ControlTotals, MigrationGuard, Gen, Report, BackupSafety, Counts, Head, Slot (+1 more)

### Community 34 - "StatusEngine"
Cohesion: 0.08
Nodes (27): StatusEngine, Check, Group, AI, APP, BACKUP, BANK, DATA (+19 more)

### Community 35 - "ReceiptItem"
Cohesion: 0.20
Nodes (6): ReceiptTables, ReceiptItem, save(), tripOfItem(), itemKey(), ReceiptsFromSheetTest

### Community 36 - "KnRule"
Cohesion: 0.10
Nodes (23): KnLog, KnProductAlias, KnRule, KnTaxon, RuleScope, KnIntegrity, Counts, Issue (+15 more)

### Community 38 - "SyncWorker"
Cohesion: 0.11
Nodes (4): SyncWorker, Observer, Prefs, Found

### Community 39 - ".classify"
Cohesion: 0.13
Nodes (3): Classifier, ClassifierTest, KindsTest

### Community 40 - "TripDetail"
Cohesion: 0.17
Nodes (16): rootMap(), tripDates(), TripRow(), TripSheet(), tripStateColor(), ActionRow(), AttachOps(), ExclusionsDialog() (+8 more)

### Community 41 - ".toTransfer"
Cohesion: 0.15
Nodes (5): OpConvert, Preview, PushLinkEntity, TransferRouteEntity, OpConvertTest

### Community 43 - "Updater"
Cohesion: 0.30
Nodes (3): UpdateDialog(), Release, Updater

### Community 44 - "Text"
Cohesion: 0.26
Nodes (19): Text, Seed, applyBase(), Bullet(), CheckLine(), CurrencyStep(), fieldColors(), GeminiStep() (+11 more)

### Community 45 - "Status"
Cohesion: 0.25
Nodes (8): Status, AMBIGUOUS, CONFIRM, DAMAGED, KNOWN, MISSING, RECOGNIZED, UNREADABLE

### Community 46 - "KnMerchant"
Cohesion: 0.13
Nodes (8): KnMerchant, Learning, Decision, ProductChoice, Report, MerchantIdentity, Candidate, Resolution

### Community 47 - "CollectionList"
Cohesion: 0.15
Nodes (5): ColChip(), CollectionData, CollectionList(), loadCollection(), CollectionScreenTest

### Community 48 - "AccountsScreen"
Cohesion: 0.20
Nodes (11): Choice(), DeleteAccountFlow(), DeletedAccountsDialog(), restoreAccount(), SwipeToConfirm(), Warn(), AccountDialog(), AccountGroups (+3 more)

### Community 49 - "BackdropTest"
Cohesion: 0.20
Nodes (3): Bg, C, BackdropTest

### Community 50 - "ManualPurchase"
Cohesion: 0.13
Nodes (10): newId(), ManualPurchase, Line, Match, Plan, Result, Error, Saved (+2 more)

### Community 52 - "Boards (модуль)"
Cohesion: 0.12
Nodes (17): St, BOLD, CARD, CARD_LABEL, CARD_SUB, CARD_VALUE, HEAD, HEAD_R (+9 more)

### Community 53 - ".itemsFromJson"
Cohesion: 0.24
Nodes (6): ReceiptSaver, AddPlan, DeletePlan, Draft, RemovePlan, SavedReceipt()

### Community 55 - "ProductSplitTest.kt"
Cohesion: 0.22
Nodes (4): KnStatus, ProductSplit, Result, ProductSplitTest

### Community 57 - "AccountMatch (модуль)"
Cohesion: 0.16
Nodes (8): AccountMatch, Hit, PushRouting, Decision, Op, Review, Transfer, AuditTest

### Community 58 - "ManualPurchaseScreen"
Cohesion: 0.26
Nodes (12): CollectionError(), CollectionScreen(), Head(), KV(), StoreCardView(), BackHandlerCompat(), ItemRow(), ManualPurchaseScreen() (+4 more)

### Community 59 - "SmartClassification171Test.kt"
Cohesion: 0.07
Nodes (13): Currency, ReceiptMath, Check, Doc, ItemMoney, Option, Status, AMBIGUOUS (+5 more)

### Community 60 - "PriceIntel"
Cohesion: 0.14
Nodes (19): PriceIntel, Assortment, Check, Delta, Dir, DOWN, SAME, UP (+11 more)

### Community 61 - "DesignPolishTest (модуль)"
Cohesion: 0.17
Nodes (5): balanceSteps(), BalStep, GroupDigits, OffsetMapping, DesignPolishTest

### Community 64 - "AppIconTest.kt"
Cohesion: 0.09
Nodes (9): SecretStore, State, ENCRYPTED, NONE, PLAIN_FALLBACK, UNREADABLE, AppIcons, Variant (+1 more)

### Community 67 - ".load"
Cohesion: 0.18
Nodes (3): Appearance, themeIdOf(), ThemesTest

### Community 69 - "FullRestoreTest.kt"
Cohesion: 0.09
Nodes (3): PrefsBackup, FullRestoreTest, GameBlockTest

### Community 70 - "OperationEntity"
Cohesion: 0.10
Nodes (21): AppDb, Backup, Content, Budgets, RateBook, AccountEntity, BudgetEntity, CategoryEntity (+13 more)

### Community 72 - "Integrity (модуль)"
Cohesion: 0.16
Nodes (8): Integrity, Issue, Level, ERROR, INFO, OK, WARN, Money

### Community 73 - ".deltas"
Cohesion: 0.31
Nodes (5): Analytics, Delta, Merchant, Summary, DateRange

### Community 75 - "MerchantTypes"
Cohesion: 0.17
Nodes (13): MerchantTypes, Ctx, CLOTHING, COSMETICS, ELECTRONICS, FOOD_SERVICE, GROCERY, OTHER (+5 more)

### Community 76 - "PurposeDailyTest.kt"
Cohesion: 0.16
Nodes (3): Purpose, PurposeDialog(), PurposeDailyTest

### Community 77 - "Target"
Cohesion: 0.10
Nodes (20): Target, APPEARANCE, BANKS, BATTERY, CURRENCY, DEVICE_SECURITY, GEMINI, GEMINI_RECHECK (+12 more)

### Community 78 - "Setup"
Cohesion: 0.11
Nodes (11): Setup, DayPart, DAY, EVENING, MORNING, NIGHT, Flow, COMPLETED (+3 more)

### Community 79 - "DailyScreen"
Cohesion: 0.21
Nodes (12): Progress, AchievementCard(), achievementIcon(), DailyScreen(), dayWord(), GameSettingsCard(), ProgressScreen(), rarityColor() (+4 more)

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
Cohesion: 0.15
Nodes (10): Retention, calc(), evalExpr(), BudgetTest, CalcTest, CandlesTest, LogicTest, RetentionTest (+2 more)

### Community 85 - "GoogleAuth.kt"
Cohesion: 0.15
Nodes (5): await(), GoogleAuth, GoogleScreen(), Info(), PreviewBlock()

### Community 88 - "release-candidate.yml (модуль)"
Cohesion: 0.13
Nodes (14): concurrency, cancel-in-progress, group, ref, jobs, name, on, workflow_dispatch (+6 more)

### Community 89 - "TripRules"
Cohesion: 0.19
Nodes (7): TripRules, Exclusions, Mode, AUTO, MANUAL, SMART, Suggestion

### Community 91 - "CandlesScreen.kt"
Cohesion: 0.11
Nodes (15): Candle, Candles, PeriodType, DAY, MONTH, PERIOD, WEEK, YEAR (+7 more)

### Community 92 - "ci.yml (модуль)"
Cohesion: 0.14
Nodes (14): jobs, tests, if, name, run, uses, with, runs-on (+6 more)

### Community 93 - "Group"
Cohesion: 0.25
Nodes (8): Group, AVAILABLE, CRYPTO, DEBT, INVEST, OTHER, SAVINGS, UNKNOWN

### Community 94 - "rollback.yml (модуль)"
Cohesion: 0.15
Nodes (12): concurrency, cancel-in-progress, group, jobs, rollback, name, permissions, contents (+4 more)

### Community 95 - "rollback.yml (модуль)"
Cohesion: 0.15
Nodes (13): GH_TOKEN, TO, steps, env, if, name, run, uses (+5 more)

### Community 96 - "WrappedScreen.kt"
Cohesion: 0.05
Nodes (9): Art, ArtIcon(), CustomIcon(), isCustomIcon(), L, path(), WalletRedMint(), SaveBanner() (+1 more)

### Community 98 - "TxType"
Cohesion: 0.17
Nodes (10): TxKind, CASHBACK, FEE, PLAIN, REFUND, WITHDRAWAL, TxType, EXPENSE (+2 more)

### Community 103 - "IconLook"
Cohesion: 0.06
Nodes (27): Contrast, Hsl, Hsv, IconLook, IconLibrary, Group, Item, StudioPrefs (+19 more)

### Community 105 - "ReceiptEntity"
Cohesion: 0.14
Nodes (11): DupDecisions, ReceiptEntity, ReceiptStatus, ReceiptDup, Level, LIKELY, POSSIBLE, Match (+3 more)

### Community 106 - "MerchantPicker"
Cohesion: 0.25
Nodes (8): MerchantDirectory, Entry, Source, BANK, HISTORY, KNOWN, MerchantPick, MerchantPicker()

### Community 107 - ".onCreate"
Cohesion: 0.15
Nodes (4): MonetaTheme(), Tab, ZeniActivity, AuthenticationCallback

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

### Community 120 - ".restore"
Cohesion: 0.08
Nodes (9): Importer, OldLinks, RuleIssues, Issue, Special, TagsToSubs, baseAmount(), pull() (+1 more)

### Community 123 - "startOfDay"
Cohesion: 0.11
Nodes (14): BudgetState, BudgetWatcher, range(), startOfDay(), ZeniInsights, Insight, Kind, AVG_PURCHASE (+6 more)

### Community 125 - "BankFxTest"
Cohesion: 0.18
Nodes (3): Fx, Info, BankFxTest

### Community 126 - "ReceiptScreen"
Cohesion: 0.29
Nodes (9): dayTitle(), Counter(), KeyDialog(), KeySetup(), progressLine(), ReceiptRow(), ReceiptScreen(), receiptStatusText() (+1 more)

### Community 127 - "ScanScreen (модуль)"
Cohesion: 0.33
Nodes (6): RFilter, ALL, ARCHIVE, ERR, REVIEW, WORK

### Community 134 - "ZeniActivity.kt"
Cohesion: 0.07
Nodes (18): PushStatus, ImportScreen(), InfoCard(), InsightsScreen(), Compare(), Field(), kindLabel(), LogRow() (+10 more)

### Community 137 - "PushStep"
Cohesion: 0.31
Nodes (3): hasPushAccess(), PushStep(), StatusCenter

### Community 138 - "IconStudio.kt"
Cohesion: 0.06
Nodes (14): AccountScreen(), BalanceSpark(), dayLabel(), MiniStat(), SparkMode, CategoryChips(), ConvertLink(), ConvertOpDialog() (+6 more)

### Community 139 - "MerchantName"
Cohesion: 0.30
Nodes (3): MerchantName, RememberSpellingCard(), pickMerchant()

### Community 140 - ".of"
Cohesion: 0.35
Nodes (4): DeletePreview, Effect, Info, DeleteConfirmTest

### Community 142 - "MoreScreen"
Cohesion: 0.24
Nodes (7): MoreGroup(), MoreRow(), MoreScreen(), ScreenTitle(), ru(), statusSubtitle(), checkUpdate()

### Community 143 - "AppearanceScreen"
Cohesion: 0.40
Nodes (8): AppearanceScreen(), BackdropSection(), Mini(), Preview(), Section(), Segmented(), ThemeCard(), Palette

### Community 146 - "ReceiptPlan.kt"
Cohesion: 0.29
Nodes (8): build(), Line, mixedTrips(), Mode, CATEGORIES, ITEMS, ONE, plain()

### Community 147 - "SubMode"
Cohesion: 0.25
Nodes (6): SubMode, ASK, MERCHANT, NONE, RULES, TYPE

### Community 148 - "Backdrop"
Cohesion: 0.36
Nodes (3): Backdrop, Cfg, Layout

### Community 150 - "Basis"
Cohesion: 0.20
Nodes (10): Basis, GEMINI, GROUP, HISTORY, MANUAL, MERCHANT, NONE, RULE (+2 more)

### Community 154 - "NewTripDialog"
Cohesion: 0.25
Nodes (6): Country, isoOfFlag(), NewTripDialog(), pickDay(), TripDatesDialog(), zonesOf()

### Community 159 - "Daily"
Cohesion: 0.11
Nodes (22): Daily, Cell, Day, Line, Mode, ACTIVITY, INCOME, OPS (+14 more)

### Community 162 - "productUses"
Cohesion: 0.40
Nodes (4): productCategories(), productUses(), typeFromResult(), subtitle()

### Community 163 - "groupVote"
Cohesion: 0.60
Nodes (5): GroupVote, groupVote(), Agree, Conflict, None

### Community 165 - "CategoryStatus"
Cohesion: 0.50
Nodes (4): CategoryStatus, CONFIRM, KNOWN, PROPOSED

### Community 166 - "StatusScreen"
Cohesion: 0.16
Nodes (14): healthLines(), ReadinessRing(), ringColor(), shortName(), StatusCheckRow(), ActionRow(), ago(), dateTime() (+6 more)

### Community 167 - "ProductStatus"
Cohesion: 0.50
Nodes (4): ProductStatus, AMBIGUOUS, KNOWN, NEW

## Knowledge Gaps
- **223 isolated node(s):** `Auto`, `Picked`, `None`, `New`, `AlreadySaved` (+218 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 596 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **58 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `CategoryEntity` connect `OperationEntity` to `База Room и журнал пушей`, `HomeScreen.kt`, `moneyRaw`, `Строки таблицы и счета`, `IconStudio.kt`, `.of`, `.process`, `DesignSystem.kt`, `TripEntity`, `SmartClassifier.kt`, `.resolve`, `.clear`, `Pro-листы таблицы`, `AddScreen.kt`, `InsightsTest`, `Коллекция товаров`, `Доски (Boards)`, `.handle`, `Daily`, `Приёмка и сохранение чеков`, `productUses`, `ReceiptItem`, `KnRule`, `groupVote`, `.apply`, `TripDetail`, `.toTransfer`, `ContextClassificationTest (модуль)`, `ManualPurchase`, `ThailandBankTest (модуль)`, `TravelReceiptTest (модуль)`, `SmartClassificationTest.kt`, `BankSafetyTest (модуль)`, `BankTransferTest.kt`, `FullRestoreTest.kt`, `Integrity (модуль)`, `.deltas`, `MerchantTypes`, `PurposeDailyTest.kt`, `LogicTest.kt`, `Block5Test`, `TripRules`, `ProgressWrappedTest`, `assertnull`, `IconLook`, `ReceiptEntity`, `TravelStage3Test.kt`, `assertfalse`, `.restore`, `startOfDay`?**
  _High betweenness centrality (0.090) - this node is a cross-community bridge._
- **Are the 28 inferred relationships involving `OperationEntity` (e.g. with `.apply()` and `.r167_addItem_toBankLinkedReceipt_doesNotIncreaseCharge()`) actually correct?**
  _`OperationEntity` has 28 INFERRED edges - model-reasoned connections that need verification._
- **What connects `Auto`, `Picked`, `None` to the rest of the system?**
  _223 weakly-connected nodes found - possible missing edges._
- **Should `Backdrop.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.14153846153846153 - nodes in this community are weakly interconnected._
- **Why does `AppDb` connect `OperationEntity` to `База Room и журнал пушей`, `ScanScreen.kt`, `Хранилище знаний`, `MerchantName`, `.process`, `TripEntity`, `.resolve`, `SmartClassifier.kt`, `jsonobject`, `KnowledgeTest`, `Коллекция товаров`, `AppDb.kt`, `withtransaction`, `BackupSafety`, `productUses`, `KnRule`, `SyncWorker`, `.toTransfer`, `KnMerchant`, `ProductSplitTest.kt`, `FullRestoreTest.kt`, `ReceiptEntity`, `MerchantPicker`?**
  _High betweenness centrality (0.084) - this node is a cross-community bridge._
- **Are the 31 inferred relationships involving `CategoryEntity` (e.g. with `.run()` and `pull()`) actually correct?**
  _`CategoryEntity` has 31 INFERRED edges - model-reasoned connections that need verification._
- **Should `AppIcons.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.13768115942028986 - nodes in this community are weakly interconnected._