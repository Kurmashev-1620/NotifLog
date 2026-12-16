# Graph Report - notiflog  (2026-12-16)

## Corpus Check
- 187 files · ~253,578 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 31 file(s) not represented in the graph (top: .xml 22, (none) 2, .properties 2)

## Summary
- 3498 nodes · 11051 edges · 164 communities (107 shown, 57 thin omitted)
- Extraction: 94% EXTRACTED · 6% INFERRED · 0% AMBIGUOUS · INFERRED: 697 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `17497ddc`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- GoogleSync.kt
- startOfDay
- Backdrop.kt
- .restore
- База Room и журнал пушей
- AddScreen.kt
- ReceiptStuckTest.kt
- Daily
- Импорт и аналитика
- QuickSaveTest
- Строки таблицы и счета
- Хранилище знаний
- DesignSystem.kt
- Обработка пушей
- AccountsV9Test.kt
- TripEntity
- SmartClassifier.kt
- .restore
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
- BackdropTest.kt
- BackupSafety
- HomeScreen.kt
- AppIconTest.kt
- KnRule
- Репозиторий знаний
- MerchantSelectorTest
- .classify
- ReceiptItem
- OpConvert (модуль)
- ContextClassificationTest (модуль)
- StatusScreen (модуль)
- SourceRuleEntity
- .add
- Logic.kt
- OperationEntity
- CatIcon
- Status
- ManualPurchase (модуль)
- ThailandBankTest (модуль)
- Boards (модуль)
- TripDetail
- TravelReceiptTest (модуль)
- SmartClassificationTest (модуль)
- KnTaxon
- AccountMatch (модуль)
- CollectionScreenTest (модуль)
- ReceiptAi
- PriceIntel
- DesignPolishTest (модуль)
- BankSafetyTest (модуль)
- Backdrop
- .work
- dayTitle
- RestoreIssues
- ThemesTest.kt
- assertfalse
- GameBlockTest
- LogicTest.kt
- Rates (модуль)
- Integrity (модуль)
- ManualPurchaseTest.kt
- ReceiptQueue.kt
- MerchantTypes
- ReceiptSaver (модуль)
- AppDb
- ScanScreen.kt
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
- CustomIcons.kt
- CandlesScreen.kt
- ci.yml (модуль)
- KeepAliveService.kt
- rollback.yml (модуль)
- rollback.yml (модуль)
- MonetaApp
- TxType
- KnMerchant
- PushLogScreen (модуль)
- assertnull
- KnowledgeBackup (модуль)
- PushListener.kt
- ReceiptDup
- .itemsToJson
- money
- release-candidate.yml (модуль)
- rollback.yml (модуль)
- SaveFeedback.kt
- TravelStage3Test.kt
- SecretStore
- .load
- release-candidate.yml (модуль)
- .dupDecisions_persistById_reofferAfterChange_survivesBackup
- PriceDiscountTest
- FinCalendarScreen
- Analysis (модуль)
- ReceiptMath
- AppRoot
- Recurring
- MonetaWidget.kt
- Group
- assertequals
- BankFxTest
- ZeniActivity.kt
- ScanScreen (модуль)
- ReceiptDateTest.kt
- IconStudio.kt
- .cards
- Basis
- RecognitionLog
- IconLook
- .month
- Callback
- AppearanceScreen
- .of
- PurposeDailyTest.kt
- SubMode
- NewTripDialog
- .check
- .build
- .afterSave
- Status
- Kind
- BudgetState
- Span
- AnalyticsScreen
- BudgetCard
- groupVote
- CategoryStatus
- ProductStatus
- Outcome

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
- `pull()` --calls--> `AccountEntity`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/google/GoogleSync.kt → moneta/src/main/java/com/kurmashev/moneta/data/Entities.kt
- `pull()` --calls--> `CategoryEntity`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/google/GoogleSync.kt → moneta/src/main/java/com/kurmashev/moneta/data/Entities.kt
- `pull()` --calls--> `TransferEntity`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/google/GoogleSync.kt → moneta/src/main/java/com/kurmashev/moneta/data/Entities.kt
- `pull()` --calls--> `TripEntity`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/google/GoogleSync.kt → moneta/src/main/java/com/kurmashev/moneta/data/Entities.kt

## Import Cycles
- None detected.

## Communities (164 total, 57 thin omitted)

### Community 0 - "GoogleSync.kt"
Cohesion: 0.05
Nodes (21): create(), email(), ensureLayout(), ensureSpreadsheet(), info(), read(), Result, run() (+13 more)

### Community 1 - "startOfDay"
Cohesion: 0.33
Nodes (4): range(), startOfDay(), ZeniInsights, Insight

### Community 2 - "Backdrop.kt"
Cohesion: 0.15
Nodes (7): backdrop(), BackdropAnchor, backdropList(), backdropRoot(), rememberBackdropAnchor(), rememberSegs(), Segs

### Community 4 - "База Room и журнал пушей"
Cohesion: 0.06
Nodes (5): MonetaDao, CatUsage, Importer, OldLinks, PushLogEntity

### Community 7 - "Daily"
Cohesion: 0.26
Nodes (4): Daily, Day, Line, DailyScreen()

### Community 8 - "Импорт и аналитика"
Cohesion: 0.10
Nodes (7): ImpOp, ImportParser, ImportResult, ImpTransfer, ParsedImport, XlsxReader, ImportTest

### Community 9 - "QuickSaveTest"
Cohesion: 0.24
Nodes (3): QuickInput, Template, QuickSaveTest

### Community 10 - "Строки таблицы и счета"
Cohesion: 0.14
Nodes (4): push(), SheetRows, CatStats, GoogleTest

### Community 12 - "DesignSystem.kt"
Cohesion: 0.09
Nodes (29): fabVisible(), Motion, pressable(), Z, ZC, ZeniAmount(), ZeniButton(), ZeniCard() (+21 more)

### Community 13 - "Обработка пушей"
Cohesion: 0.06
Nodes (20): AccountEntity, OpType, PushItemEntity, Special, Parsed, PushProcessor, Reparsed, Trace (+12 more)

### Community 15 - "TripEntity"
Cohesion: 0.18
Nodes (9): TripEntity, TripStats, Summary, TripStatus, State, ACTIVE, FINISHED, PLANNED (+1 more)

### Community 16 - "SmartClassifier.kt"
Cohesion: 0.19
Nodes (21): classify(), compatible(), contextCategory(), d(), Hint, hintFor(), hints(), MerchantHint (+13 more)

### Community 17 - ".restore"
Cohesion: 0.09
Nodes (3): TagsToSubs, baseAmount(), pull()

### Community 20 - "Pro-листы таблицы"
Cohesion: 0.12
Nodes (4): Budgets, Pro, Calc, ProSheetsTest

### Community 21 - "AddScreen"
Cohesion: 0.14
Nodes (20): fullName(), orderByUsage(), AddScreen(), BasicField(), CalculatorDialog(), CatCell(), CategoryPicker(), DateChip() (+12 more)

### Community 22 - "KnowledgeTest"
Cohesion: 0.08
Nodes (7): ControlTotals, MigrationGuard, Gen, Report, KnowledgeTest, Callback, Callback

### Community 24 - "Коллекция товаров"
Cohesion: 0.13
Nodes (13): ReceiptEntity, KnProduct, Counts, ZeniCollection, Price, ProductCard, ProductRow, Stats (+5 more)

### Community 25 - "Сопоставление текста"
Cohesion: 0.11
Nodes (14): KnText, Measures, MerchantMatcher, Match, Ambiguous, Known, New, Query (+6 more)

### Community 26 - "Доски (Boards)"
Cohesion: 0.18
Nodes (3): Board, Boards, Input

### Community 28 - "SmartClassification171Test"
Cohesion: 0.24
Nodes (3): Doc, ItemMoney, SmartClassification171Test

### Community 32 - "BackdropTest.kt"
Cohesion: 0.20
Nodes (3): rootPage(), C, BackdropTest

### Community 33 - "BackupSafety"
Cohesion: 0.17
Nodes (5): BackupSafety, Counts, Head, Slot, BackupSafetyTest

### Community 34 - "HomeScreen.kt"
Cohesion: 0.09
Nodes (27): moneyShort(), CategoryScreen(), SortToggle(), agoShort(), BarHint, CategoryRow(), CatSlice, Chip() (+19 more)

### Community 35 - "AppIconTest.kt"
Cohesion: 0.19
Nodes (3): AppIcons, Variant, AppIconTest

### Community 36 - "KnRule"
Cohesion: 0.21
Nodes (10): KnLog, KnMerchantAlias, KnRule, RuleScope, RuleEngine, Decision, Apply, Conflict (+2 more)

### Community 38 - "MerchantSelectorTest"
Cohesion: 0.13
Nodes (10): MerchantDirectory, Entry, Source, BANK, HISTORY, KNOWN, MerchantPick, MerchantPicker() (+2 more)

### Community 39 - ".classify"
Cohesion: 0.14
Nodes (3): Classifier, ClassifierTest, KindsTest

### Community 40 - "ReceiptItem"
Cohesion: 0.17
Nodes (10): ReceiptItem, build(), Line, mixedTrips(), Mode, CATEGORIES, ITEMS, ONE (+2 more)

### Community 41 - "OpConvert (модуль)"
Cohesion: 0.11
Nodes (6): OpConvert, Preview, PushLinkEntity, TransferRouteEntity, shownStatus(), OpConvertTest

### Community 43 - "StatusScreen (модуль)"
Cohesion: 0.14
Nodes (13): ago(), Group(), KnowledgeBlock(), Line(), Lvl, BAD, OK, WARN (+5 more)

### Community 44 - "SourceRuleEntity"
Cohesion: 0.29
Nodes (3): SourceRuleEntity, RuleIssues, Issue

### Community 45 - ".add"
Cohesion: 0.15
Nodes (5): ReceiptImage, Added, Duplicate, Ok, Similar

### Community 46 - "Logic.kt"
Cohesion: 0.16
Nodes (7): clean(), Currency, CustomPeriod, isExpression(), moneyRaw(), Privacy, symbol()

### Community 47 - "OperationEntity"
Cohesion: 0.10
Nodes (19): Backup, Content, RateBook, BudgetEntity, CategoryEntity, MerchantRuleEntity, OperationEntity, RateEntity (+11 more)

### Community 48 - "CatIcon"
Cohesion: 0.13
Nodes (19): AccountKind, isCustomIcon(), Choice(), DeleteAccountFlow(), DeletedAccountsDialog(), restoreAccount(), SwipeToConfirm(), Warn() (+11 more)

### Community 49 - "Status"
Cohesion: 0.25
Nodes (8): Status, AMBIGUOUS, CONFIRM, DAMAGED, KNOWN, MISSING, RECOGNIZED, UNREADABLE

### Community 50 - "ManualPurchase (модуль)"
Cohesion: 0.16
Nodes (15): newId(), ManualPurchase, Line, Match, Plan, Result, Error, Saved (+7 more)

### Community 52 - "Boards (модуль)"
Cohesion: 0.10
Nodes (21): Area, ChartSpec, NumFmt, St, BOLD, CARD, CARD_LABEL, CARD_SUB (+13 more)

### Community 53 - "TripDetail"
Cohesion: 0.16
Nodes (18): rootMap(), ReceiptTripCard(), tripDates(), TripRow(), TripSheet(), tripStateColor(), tripTitle(), ActionRow() (+10 more)

### Community 56 - "KnTaxon"
Cohesion: 0.25
Nodes (6): KnTaxon, Taxonomy, AddResult, Added, Duplicate, Invalid

### Community 57 - "AccountMatch (модуль)"
Cohesion: 0.25
Nodes (3): AccountMatch, Hit, AuditTest

### Community 58 - "CollectionScreenTest (модуль)"
Cohesion: 0.12
Nodes (15): ColChip(), CollectionData, CollectionError(), CollectionList(), CollectionScreen(), day(), deltaColor(), fmtQty() (+7 more)

### Community 59 - "ReceiptAi"
Cohesion: 0.14
Nodes (13): ReceiptAi, AiException, Fail, BAD_KEY, BAD_RESPONSE, MODEL, NETWORK, OVERLOADED (+5 more)

### Community 60 - "PriceIntel"
Cohesion: 0.16
Nodes (14): PriceIntel, Assortment, Check, Delta, Dir, DOWN, SAME, UP (+6 more)

### Community 61 - "DesignPolishTest (модуль)"
Cohesion: 0.17
Nodes (5): balanceSteps(), BalStep, GroupDigits, OffsetMapping, DesignPolishTest

### Community 63 - "Backdrop"
Cohesion: 0.19
Nodes (4): Backdrop, Bg, Cfg, Layout

### Community 65 - "dayTitle"
Cohesion: 0.24
Nodes (11): dayTitle(), plural(), Counter(), KeyDialog(), KeySetup(), Photo(), progressLine(), ReceiptRow() (+3 more)

### Community 70 - "LogicTest.kt"
Cohesion: 0.06
Nodes (25): Analytics, Delta, Merchant, Summary, Retention, Candle, Candles, Export (+17 more)

### Community 72 - "Integrity (модуль)"
Cohesion: 0.16
Nodes (8): Integrity, Issue, Level, ERROR, INFO, OK, WARN, Money

### Community 75 - "MerchantTypes"
Cohesion: 0.17
Nodes (12): MerchantTypes, Ctx, CLOTHING, COSMETICS, ELECTRONICS, FOOD_SERVICE, GROCERY, OTHER (+4 more)

### Community 76 - "ReceiptSaver (модуль)"
Cohesion: 0.24
Nodes (6): ReceiptSaver, AddPlan, DeletePlan, Draft, RemovePlan, SavedReceipt()

### Community 77 - "AppDb"
Cohesion: 0.10
Nodes (4): AppDb, Knowledge, lastCategory(), FullRestoreTest

### Community 78 - "ScanScreen.kt"
Cohesion: 0.15
Nodes (5): SyncWorker, chooseMath(), rekey(), save(), tripOfItem()

### Community 79 - "AppIcons.kt"
Cohesion: 0.10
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

### Community 85 - "GoogleAuth.kt"
Cohesion: 0.06
Nodes (11): await(), GoogleAuth, Observer, GoogleScreen(), Info(), PreviewBlock(), MonetaTheme(), OnboardingScreen() (+3 more)

### Community 88 - "release-candidate.yml (модуль)"
Cohesion: 0.13
Nodes (14): concurrency, cancel-in-progress, group, ref, jobs, name, on, workflow_dispatch (+6 more)

### Community 89 - "TripRules"
Cohesion: 0.18
Nodes (7): TripRules, Exclusions, Mode, AUTO, MANUAL, SMART, Suggestion

### Community 90 - "CustomIcons.kt"
Cohesion: 0.12
Nodes (7): Art, ArtIcon(), CustomIcon(), IconFiles, L, path(), WalletRedMint()

### Community 91 - "CandlesScreen.kt"
Cohesion: 0.12
Nodes (8): SparkMode, CandleChart(), CandlesScreen(), Cell(), label(), StatLine(), usd(), usdShort()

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
Cohesion: 0.18
Nodes (3): MonetaApp, Prefs, feeKey()

### Community 98 - "TxType"
Cohesion: 0.17
Nodes (10): TxKind, CASHBACK, FEE, PLAIN, REFUND, WITHDRAWAL, TxType, EXPENSE (+2 more)

### Community 99 - "KnMerchant"
Cohesion: 0.17
Nodes (5): KnMerchant, KnStatus, MerchantIdentity, Candidate, Resolution

### Community 100 - "PushLogScreen (модуль)"
Cohesion: 0.22
Nodes (10): PushStatus, Compare(), Field(), kindLabel(), LogRow(), PushLogCardScreen(), PushLogLink(), PushLogScreen() (+2 more)

### Community 102 - "KnowledgeBackup (модуль)"
Cohesion: 0.33
Nodes (5): KnowledgeBackup, Check, Entry, Manifest, Report

### Community 105 - "ReceiptDup"
Cohesion: 0.30
Nodes (6): ReceiptDup, Level, LIKELY, POSSIBLE, Match, Pair2

### Community 107 - "money"
Cohesion: 0.15
Nodes (21): money(), signedMoney(), AccountScreen(), BalanceSpark(), dayLabel(), MiniStat(), Keypad(), CategoryChips() (+13 more)

### Community 108 - "release-candidate.yml (модуль)"
Cohesion: 0.20
Nodes (10): GH_TOKEN, rc, environment, runs-on, steps, timeout-minutes, env, name (+2 more)

### Community 109 - "rollback.yml (модуль)"
Cohesion: 0.20
Nodes (10): default, description, type, dry_run, to, on, workflow_dispatch, description (+2 more)

### Community 110 - "SaveFeedback.kt"
Cohesion: 0.11
Nodes (8): Settings, SaveSummary, Lines, SaveBanner(), SaveFeedback, Event, SaveSound, SummaryRow()

### Community 111 - "TravelStage3Test.kt"
Cohesion: 0.20
Nodes (3): isoOfFlag(), zonesOf(), TravelStage3Test

### Community 112 - "SecretStore"
Cohesion: 0.16
Nodes (6): SecretStore, State, ENCRYPTED, NONE, PLAIN_FALLBACK, UNREADABLE

### Community 113 - ".load"
Cohesion: 0.18
Nodes (5): HeaderArtCard(), Appearance, HeaderArt, Art, HeaderArtTest

### Community 114 - "release-candidate.yml (модуль)"
Cohesion: 0.22
Nodes (9): with, cache-read-only, distribution, fetch-depth, java-version, name, path, ref (+1 more)

### Community 117 - "FinCalendarScreen"
Cohesion: 0.19
Nodes (17): AchievementCard(), achievementIcon(), CalChip(), cellBg(), dayWord(), FinCalendarScreen(), GameSettingsCard(), heat() (+9 more)

### Community 119 - "ReceiptMath"
Cohesion: 0.15
Nodes (8): Currency, ReceiptMath, Check, Option, Status, AMBIGUOUS, MISMATCH, OK

### Community 120 - "AppRoot"
Cohesion: 0.18
Nodes (9): AppIconScreen(), Haptic, ZeniSegmented(), ImportScreen(), InfoCard(), InsightsScreen(), checkUpdate(), AppRoot() (+1 more)

### Community 121 - "Recurring"
Cohesion: 0.40
Nodes (5): Recurring, Suggestion, DueRecurringBanner(), RecurringDialog(), RecurringScreen()

### Community 123 - "Group"
Cohesion: 0.25
Nodes (8): Group, AVAILABLE, CRYPTO, DEBT, INVEST, OTHER, SAVINGS, UNKNOWN

### Community 125 - "BankFxTest"
Cohesion: 0.17
Nodes (3): Fx, Info, BankFxTest

### Community 126 - "ZeniActivity.kt"
Cohesion: 0.11
Nodes (4): Seed, isTab(), LockScreen(), SplashOverlay()

### Community 127 - "ScanScreen (модуль)"
Cohesion: 0.33
Nodes (6): RFilter, ALL, ARCHIVE, ERR, REVIEW, WORK

### Community 134 - ".cards"
Cohesion: 0.23
Nodes (6): Wrapped, Card, Period, WrappedImage, WrappedScreen(), WrappedShareDialog()

### Community 137 - "Basis"
Cohesion: 0.20
Nodes (10): Basis, GEMINI, GROUP, HISTORY, MANUAL, MERCHANT, NONE, RULE (+2 more)

### Community 140 - "IconLook"
Cohesion: 0.06
Nodes (26): Contrast, Hsl, Hsv, IconLook, IconLibrary, Group, Item, StudioPrefs (+18 more)

### Community 141 - ".month"
Cohesion: 0.15
Nodes (12): Cell, Mode, ACTIVITY, INCOME, OPS, RECEIPTS, SPENT, State (+4 more)

### Community 143 - "AppearanceScreen"
Cohesion: 0.40
Nodes (8): AppearanceScreen(), BackdropSection(), Mini(), Preview(), Section(), Segmented(), ThemeCard(), Palette

### Community 144 - ".of"
Cohesion: 0.22
Nodes (4): MerchantName, ReceiptMerchant, RememberSpellingCard(), pickMerchant()

### Community 147 - "SubMode"
Cohesion: 0.25
Nodes (6): SubMode, ASK, MERCHANT, NONE, RULES, TYPE

### Community 148 - "NewTripDialog"
Cohesion: 0.31
Nodes (4): Country, NewTripDialog(), pickDay(), TripDatesDialog()

### Community 149 - ".check"
Cohesion: 0.24
Nodes (7): ReceiptStatus, KnIntegrity, Issue, Level, ERROR, OK, WARN

### Community 153 - ".afterSave"
Cohesion: 0.39
Nodes (4): Learning, Decision, ProductChoice, Report

### Community 154 - "Status"
Cohesion: 0.25
Nodes (8): Status, DOWN, FIRST_IN_STORE, NEW_PRODUCT, NO_PRICE, SAME, UNKNOWN_PRODUCT, UP

### Community 155 - "Kind"
Cohesion: 0.25
Nodes (8): Kind, AVG_PURCHASE, BUDGET, CATEGORY_CHANGE, CATEGORY_SHARE, PRICE_CHANGE, RECURRING, WEEKDAY

### Community 157 - "Span"
Cohesion: 0.29
Nodes (7): Span, ALL, DAY, MONTH, QUARTER, WEEK, YEAR

### Community 158 - "AnalyticsScreen"
Cohesion: 0.43
Nodes (4): AnalyticsScreen(), Card(), Stat(), Title()

### Community 159 - "BudgetCard"
Cohesion: 0.43
Nodes (5): BudgetBar(), BudgetCard(), budgetColor(), BudgetDialog(), BudgetsScreen()

### Community 160 - "groupVote"
Cohesion: 0.60
Nodes (5): GroupVote, groupVote(), Agree, Conflict, None

### Community 161 - "CategoryStatus"
Cohesion: 0.50
Nodes (4): CategoryStatus, CONFIRM, KNOWN, PROPOSED

### Community 162 - "ProductStatus"
Cohesion: 0.50
Nodes (4): ProductStatus, AMBIGUOUS, KNOWN, NEW

### Community 163 - "Outcome"
Cohesion: 0.50
Nodes (4): Outcome, AlreadySaved, Error, Saved

## Knowledge Gaps
- **162 isolated node(s):** `Auto`, `Picked`, `None`, `New`, `AlreadySaved` (+157 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 516 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **57 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `CategoryEntity` connect `OperationEntity` to `startOfDay`, `База Room и журнал пушей`, `.cards`, `Daily`, `QuickSaveTest`, `Строки таблицы и счета`, `DesignSystem.kt`, `Обработка пушей`, `SmartClassifier.kt`, `.restore`, `ProgressWrappedTest`, `applicationprovider`, `Pro-листы таблицы`, `AddScreen`, `.check`, `asserttrue`, `.build`, `Коллекция товаров`, `Доски (Boards)`, `PurposeDailyTest.kt`, `.handle`, `SmartClassification171Test`, `Приёмка и сохранение чеков`, `groupVote`, `HomeScreen.kt`, `MerchantSelectorTest`, `OpConvert (модуль)`, `ContextClassificationTest (модуль)`, `SourceRuleEntity`, `ThailandBankTest (модуль)`, `TripDetail`, `TravelReceiptTest (модуль)`, `SmartClassificationTest (модуль)`, `BankSafetyTest (модуль)`, `assertfalse`, `GameBlockTest`, `LogicTest.kt`, `Integrity (модуль)`, `ManualPurchaseTest.kt`, `AppDb`, `Purpose`, `Block5Test`, `TripRules`, `assertnull`, `.itemsToJson`, `money`, `TravelStage3Test.kt`?**
  _High betweenness centrality (0.107) - this node is a cross-community bridge._
- **Are the 28 inferred relationships involving `OperationEntity` (e.g. with `.apply()` and `.r167_addItem_toBankLinkedReceipt_doesNotIncreaseCharge()`) actually correct?**
  _`OperationEntity` has 28 INFERRED edges - model-reasoned connections that need verification._
- **What connects `Auto`, `Picked`, `None` to the rest of the system?**
  _162 weakly-connected nodes found - possible missing edges._
- **Should `GoogleSync.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.053534660260809885 - nodes in this community are weakly interconnected._
- **Why does `AccountEntity` connect `Обработка пушей` to `База Room и журнал пушей`, `Строки таблицы и счета`, `.restore`, `ProgressWrappedTest`, `applicationprovider`, `Pro-листы таблицы`, `NewTripDialog`, `Доски (Boards)`, `.handle`, `SmartClassification171Test`, `Приёмка и сохранение чеков`, `OpConvert (модуль)`, `ContextClassificationTest (модуль)`, `SourceRuleEntity`, `OperationEntity`, `CatIcon`, `ManualPurchase (модуль)`, `ThailandBankTest (модуль)`, `TravelReceiptTest (модуль)`, `SmartClassificationTest (модуль)`, `AccountMatch (модуль)`, `DesignPolishTest (модуль)`, `BankSafetyTest (модуль)`, `GameBlockTest`, `LogicTest.kt`, `Integrity (модуль)`, `ManualPurchaseTest.kt`, `ReceiptSaver (модуль)`, `AppDb`, `Block5Test`, `TripRules`, `PushLogScreen (модуль)`, `.itemsToJson`, `money`, `TravelStage3Test.kt`, `PriceDiscountTest`, `BankFxTest`?**
  _High betweenness centrality (0.077) - this node is a cross-community bridge._
- **Are the 31 inferred relationships involving `CategoryEntity` (e.g. with `.run()` and `pull()`) actually correct?**
  _`CategoryEntity` has 31 INFERRED edges - model-reasoned connections that need verification._
- **Should `Backdrop.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.14666666666666667 - nodes in this community are weakly interconnected._