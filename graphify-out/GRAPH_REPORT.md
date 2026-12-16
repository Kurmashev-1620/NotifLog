# Graph Report - notiflog  (2026-12-16)

## Corpus Check
- 188 files · ~254,154 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 31 file(s) not represented in the graph (top: .xml 22, (none) 2, .properties 2)

## Summary
- 3510 nodes · 11078 edges · 165 communities (97 shown, 68 thin omitted)
- Extraction: 94% EXTRACTED · 6% INFERRED · 0% AMBIGUOUS · INFERRED: 697 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `f7e85a91`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- SheetFormat
- Kind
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
- Обработка пушей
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
- SmartClassification171Test.kt
- ReceiptQueue
- Формат Pro-листов
- Приёмка и сохранение чеков
- ScanScreen.kt
- BackupSafety
- HomeScreen.kt
- AppIconTest.kt
- KnRule
- Репозиторий знаний
- CustomIcons.kt
- .classify
- TripEntity
- OpConvert (модуль)
- ContextClassificationTest (модуль)
- StatusScreen (модуль)
- AccountEntity
- .add
- AccountScreen
- OperationEntity
- CatIcon
- BackdropTest
- ManualPurchase (модуль)
- ThailandBankTest (модуль)
- Boards (модуль)
- AttachOps
- TravelReceiptTest (модуль)
- SmartClassificationTest (модуль)
- AccountMatch (модуль)
- CollectionScreenTest (модуль)
- ReceiptAi
- PriceIntel
- DesignPolishTest (модуль)
- BankSafetyTest (модуль)
- ProposalStyle
- MerchantPicker
- CollectionList
- RestoreIssues
- ThemesTest.kt
- assertfalse
- GameBlockTest
- LogicTest.kt
- Rates (модуль)
- Integrity (модуль)
- Logic.kt
- ReceiptQueue.kt
- MerchantTypes
- ReceiptSaver (модуль)
- FullRestoreTest.kt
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
- WrappedScreen.kt
- MonetaApp
- TxType
- ReceiptItem
- PushLogScreen (модуль)
- assertnull
- KnowledgeBackup (модуль)
- PushListener.kt
- ReceiptDupScreen
- .itemsToJson
- money
- release-candidate.yml (модуль)
- rollback.yml (модуль)
- SaveFeedback.kt
- TravelStage3Test.kt
- PrefsBackup
- .load
- release-candidate.yml (модуль)
- BankFxTest.kt
- PriceDiscountTest
- ZeniScreens.kt
- Analysis (модуль)
- Classifier
- .add
- Recurring
- MonetaWidget.kt
- Group
- assertequals
- BankFxTest
- ZeniActivity.kt
- ScanScreen (модуль)
- ReceiptDateTest.kt
- CollectionTest
- GoogleTest
- .cards
- Basis
- IconStudio.kt
- Backdrop
- IconLook
- backdrop_slices.py
- TableVaultTest
- AppearanceScreen
- AppDb
- PurposeDailyTest.kt
- SubMode
- Status
- Status
- ManualPurchaseScreen
- .work
- OffsetMapping
- BudgetState
- KnIntegrity
- .k
- BudgetCard
- groupVote
- CategoryStatus
- ProductStatus
- Callback
- Trips.kt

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

## Communities (165 total, 68 thin omitted)

### Community 0 - "SheetFormat"
Cohesion: 0.19
Nodes (4): SheetFormat, Pal, SheetDef, SheetInfo

### Community 1 - "Kind"
Cohesion: 0.25
Nodes (8): Kind, AVG_PURCHASE, BUDGET, CATEGORY_CHANGE, CATEGORY_SHARE, PRICE_CHANGE, RECURRING, WEEKDAY

### Community 2 - "Backdrop.kt"
Cohesion: 0.12
Nodes (8): backdrop(), BackdropAnchor, backdropList(), backdropRoot(), rememberBackdropAnchor(), rememberSegs(), rootPage(), Segs

### Community 4 - "База Room и журнал пушей"
Cohesion: 0.05
Nodes (4): MonetaDao, CatUsage, PushLogEntity, pull()

### Community 7 - "Daily"
Cohesion: 0.12
Nodes (17): Daily, Cell, Day, Line, Mode, ACTIVITY, INCOME, OPS (+9 more)

### Community 8 - "ImportTest.kt"
Cohesion: 0.08
Nodes (9): Export, ImpOp, ImportParser, ImportResult, ImpTransfer, ParsedImport, XlsxReader, ImportTest (+1 more)

### Community 9 - "QuickSaveTest"
Cohesion: 0.23
Nodes (4): moneyRaw(), QuickInput, Template, QuickSaveTest

### Community 10 - "Строки таблицы и счета"
Cohesion: 0.14
Nodes (5): push(), SheetRows, CatStats, TripSheet, TripTables

### Community 11 - "Хранилище знаний"
Cohesion: 0.08
Nodes (3): KnMerchantAlias, KnJson, KnowledgeDao

### Community 12 - "DesignSystem.kt"
Cohesion: 0.11
Nodes (25): clean(), fabVisible(), Motion, pressable(), Z, ZC, ZeniAmount(), ZeniButton() (+17 more)

### Community 13 - "Обработка пушей"
Cohesion: 0.10
Nodes (11): PushItemEntity, SourceRuleEntity, PushProcessor, Reparsed, Trace, TripChoice, Auto, Picked (+3 more)

### Community 15 - "TripEntity"
Cohesion: 0.22
Nodes (6): TripStatus, State, ACTIVE, FINISHED, PLANNED, isoOfFlag()

### Community 16 - "SmartClassifier.kt"
Cohesion: 0.19
Nodes (21): classify(), compatible(), contextCategory(), d(), Hint, hintFor(), hints(), MerchantHint (+13 more)

### Community 17 - ".apply"
Cohesion: 0.19
Nodes (3): Special, TagsToSubs, feeCategory()

### Community 20 - "Pro-листы таблицы"
Cohesion: 0.12
Nodes (4): Boards, Pro, Calc, ProSheetsTest

### Community 21 - "AddScreen"
Cohesion: 0.12
Nodes (23): fullName(), orderByUsage(), rootMap(), AddScreen(), BasicField(), CalculatorDialog(), CatCell(), CategoryPicker() (+15 more)

### Community 22 - "KnowledgeTest"
Cohesion: 0.11
Nodes (3): KnowledgeTest, Callback, Callback

### Community 24 - "Коллекция товаров"
Cohesion: 0.21
Nodes (9): ZeniCollection, Price, ProductCard, ProductRow, Stats, StoreCard, StoreCmp, StoreRow (+1 more)

### Community 25 - "Сопоставление текста"
Cohesion: 0.09
Nodes (18): KnText, Measures, Learning, Decision, ProductChoice, Report, MerchantMatcher, Match (+10 more)

### Community 26 - "Доски (Boards)"
Cohesion: 0.18
Nodes (3): Board, Input, ChartSpec

### Community 28 - "SmartClassification171Test.kt"
Cohesion: 0.06
Nodes (14): Currency, ReceiptMath, Check, Doc, ItemMoney, Option, Status, AMBIGUOUS (+6 more)

### Community 31 - "Приёмка и сохранение чеков"
Cohesion: 0.17
Nodes (5): Outcome, AlreadySaved, Error, Saved, AcceptanceTest

### Community 32 - "ScanScreen.kt"
Cohesion: 0.13
Nodes (5): GoogleScreen(), Info(), PreviewBlock(), chooseMath(), rekey()

### Community 33 - "BackupSafety"
Cohesion: 0.08
Nodes (10): ControlTotals, MigrationGuard, Gen, Report, BackupSafety, Counts, Head, Preview (+2 more)

### Community 34 - "HomeScreen.kt"
Cohesion: 0.12
Nodes (25): CategoryScreen(), SortToggle(), agoShort(), CategoryRow(), CatSlice, Chip(), CurrencyChips(), DateBox() (+17 more)

### Community 35 - "AppIconTest.kt"
Cohesion: 0.09
Nodes (9): SecretStore, State, ENCRYPTED, NONE, PLAIN_FALLBACK, UNREADABLE, AppIcons, Variant (+1 more)

### Community 36 - "KnRule"
Cohesion: 0.11
Nodes (19): KnLog, KnProductAlias, KnRule, KnStatus, KnTaxon, RuleScope, Counts, RuleEngine (+11 more)

### Community 38 - "CustomIcons.kt"
Cohesion: 0.14
Nodes (7): Art, ArtIcon(), CustomIcon(), IconFiles, L, path(), WalletRedMint()

### Community 40 - "TripEntity"
Cohesion: 0.19
Nodes (14): TripEntity, ReceiptTripCard(), tripDates(), TripRow(), TripSheet(), tripStateColor(), tripTitle(), flagOf() (+6 more)

### Community 41 - "OpConvert (модуль)"
Cohesion: 0.15
Nodes (6): OpConvert, Preview, PushLinkEntity, TransferRouteEntity, shownStatus(), OpConvertTest

### Community 43 - "StatusScreen (модуль)"
Cohesion: 0.14
Nodes (13): ago(), Group(), KnowledgeBlock(), Line(), Lvl, BAD, OK, WARN (+5 more)

### Community 44 - "AccountEntity"
Cohesion: 0.12
Nodes (6): Backup, Content, AccountEntity, MerchantRuleEntity, Importer, OldLinks

### Community 45 - ".add"
Cohesion: 0.15
Nodes (5): ReceiptImage, Added, Duplicate, Ok, Similar

### Community 46 - "AccountScreen"
Cohesion: 0.23
Nodes (6): signedMoney(), AccountScreen(), BalanceSpark(), dayLabel(), MiniStat(), Haptic

### Community 47 - "OperationEntity"
Cohesion: 0.08
Nodes (23): Budgets, BudgetState, RateBook, BudgetEntity, CategoryEntity, OperationEntity, OpType, RateEntity (+15 more)

### Community 48 - "CatIcon"
Cohesion: 0.13
Nodes (19): AccountKind, isCustomIcon(), Choice(), DeleteAccountFlow(), DeletedAccountsDialog(), restoreAccount(), SwipeToConfirm(), Warn() (+11 more)

### Community 49 - "BackdropTest"
Cohesion: 0.20
Nodes (3): Bg, C, BackdropTest

### Community 50 - "ManualPurchase (модуль)"
Cohesion: 0.13
Nodes (9): newId(), ManualPurchase, Line, Match, Plan, Result, Error, Saved (+1 more)

### Community 52 - "Boards (модуль)"
Cohesion: 0.10
Nodes (20): Area, NumFmt, St, BOLD, CARD, CARD_LABEL, CARD_SUB, CARD_VALUE (+12 more)

### Community 53 - "AttachOps"
Cohesion: 0.16
Nodes (10): Country, ActionRow(), AttachOps(), ExclusionsDialog(), MiniStat(), ModeDialog(), NewTripDialog(), pickDay() (+2 more)

### Community 57 - "AccountMatch (модуль)"
Cohesion: 0.14
Nodes (9): AccountMatch, Hit, Parsed, PushRouting, Decision, Op, Review, Transfer (+1 more)

### Community 59 - "ReceiptAi"
Cohesion: 0.13
Nodes (13): ReceiptAi, AiException, Fail, BAD_KEY, BAD_RESPONSE, MODEL, NETWORK, OVERLOADED (+5 more)

### Community 60 - "PriceIntel"
Cohesion: 0.16
Nodes (14): PriceIntel, Assortment, Check, Delta, Dir, DOWN, SAME, UP (+6 more)

### Community 61 - "DesignPolishTest (модуль)"
Cohesion: 0.28
Nodes (3): balanceSteps(), BalStep, DesignPolishTest

### Community 64 - "MerchantPicker"
Cohesion: 0.20
Nodes (12): MerchantDirectory, Entry, Source, BANK, HISTORY, KNOWN, MerchantCard(), MerchantPick (+4 more)

### Community 65 - "CollectionList"
Cohesion: 0.33
Nodes (12): ColChip(), CollectionError(), CollectionList(), CollectionScreen(), day(), deltaColor(), fmtQty(), Head() (+4 more)

### Community 67 - "ThemesTest.kt"
Cohesion: 0.18
Nodes (3): Appearance, themeIdOf(), ThemesTest

### Community 70 - "LogicTest.kt"
Cohesion: 0.14
Nodes (11): Retention, calc(), evalExpr(), ImportScreen(), InfoCard(), BudgetTest, CalcTest, CandlesTest (+3 more)

### Community 72 - "Integrity (модуль)"
Cohesion: 0.17
Nodes (8): Integrity, Issue, Level, ERROR, INFO, OK, WARN, Money

### Community 73 - "Logic.kt"
Cohesion: 0.10
Nodes (16): Analytics, Delta, Merchant, Summary, Currency, CustomPeriod, DateRange, isExpression() (+8 more)

### Community 75 - "MerchantTypes"
Cohesion: 0.17
Nodes (12): MerchantTypes, Ctx, CLOTHING, COSMETICS, ELECTRONICS, FOOD_SERVICE, GROCERY, OTHER (+4 more)

### Community 76 - "ReceiptSaver (модуль)"
Cohesion: 0.23
Nodes (6): ReceiptSaver, AddPlan, DeletePlan, Draft, RemovePlan, SavedReceipt()

### Community 78 - "GoogleSync.kt"
Cohesion: 0.13
Nodes (15): create(), email(), ensureLayout(), ensureSpreadsheet(), info(), read(), Result, run() (+7 more)

### Community 79 - "AppIcons.kt"
Cohesion: 0.22
Nodes (10): AppIconImage(), AppIconScreen(), IconCard(), IconPreview(), PreviewMode, HOME, LIST, LOCK (+2 more)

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
Cohesion: 0.10
Nodes (6): SyncWorker, MonetaApp, Observer, Prefs, hasPushAccess(), feeKey()

### Community 98 - "TxType"
Cohesion: 0.15
Nodes (10): TxKind, CASHBACK, FEE, PLAIN, REFUND, WITHDRAWAL, TxType, EXPENSE (+2 more)

### Community 99 - "ReceiptItem"
Cohesion: 0.12
Nodes (13): ReceiptItem, build(), Line, mixedTrips(), Mode, CATEGORIES, ITEMS, ONE (+5 more)

### Community 100 - "PushLogScreen (модуль)"
Cohesion: 0.24
Nodes (9): PushStatus, Compare(), Field(), kindLabel(), LogRow(), PushLogCardScreen(), PushLogScreen(), statusColor() (+1 more)

### Community 102 - "KnowledgeBackup (модуль)"
Cohesion: 0.33
Nodes (5): KnowledgeBackup, Check, Entry, Manifest, Report

### Community 105 - "ReceiptDupScreen"
Cohesion: 0.16
Nodes (10): DupDecisions, ReceiptEntity, ReceiptStatus, ReceiptDup, Level, LIKELY, POSSIBLE, Match (+2 more)

### Community 107 - "money"
Cohesion: 0.13
Nodes (24): dayTitle(), money(), Keypad(), CategoryChips(), ConvertLink(), ConvertOpDialog(), ConvertTransferDialog(), Frame() (+16 more)

### Community 108 - "release-candidate.yml (модуль)"
Cohesion: 0.20
Nodes (10): GH_TOKEN, rc, environment, runs-on, steps, timeout-minutes, env, name (+2 more)

### Community 109 - "rollback.yml (модуль)"
Cohesion: 0.20
Nodes (10): default, description, type, dry_run, to, on, workflow_dispatch, description (+2 more)

### Community 110 - "SaveFeedback.kt"
Cohesion: 0.12
Nodes (7): SaveSummary, Lines, SaveBanner(), SaveFeedback, Event, SaveSound, SummaryRow()

### Community 113 - ".load"
Cohesion: 0.15
Nodes (4): HeaderArtCard(), HeaderArt, Art, HeaderArtTest

### Community 114 - "release-candidate.yml (модуль)"
Cohesion: 0.22
Nodes (9): with, cache-read-only, distribution, fetch-depth, java-version, name, path, ref (+1 more)

### Community 115 - "BankFxTest.kt"
Cohesion: 0.21
Nodes (3): Fx, Info, ReceiptBankMatch

### Community 117 - "ZeniScreens.kt"
Cohesion: 0.10
Nodes (18): AchievementCard(), achievementIcon(), CalChip(), cellBg(), dayWord(), FinCalendarScreen(), GameSettingsCard(), heat() (+10 more)

### Community 121 - "Recurring"
Cohesion: 0.30
Nodes (6): RecurringEntity, Recurring, Suggestion, DueRecurringBanner(), RecurringDialog(), RecurringScreen()

### Community 123 - "Group"
Cohesion: 0.25
Nodes (8): Group, AVAILABLE, CRYPTO, DEBT, INVEST, OTHER, SAVINGS, UNKNOWN

### Community 126 - "ZeniActivity.kt"
Cohesion: 0.07
Nodes (12): Seed, InsightsScreen(), checkUpdate(), AppRoot(), isTab(), LockScreen(), OnboardingScreen(), SplashOverlay() (+4 more)

### Community 127 - "ScanScreen (модуль)"
Cohesion: 0.33
Nodes (6): RFilter, ALL, ARCHIVE, ERR, REVIEW, WORK

### Community 134 - ".cards"
Cohesion: 0.14
Nodes (13): Wrapped, Card, Period, Span, ALL, DAY, MONTH, QUARTER (+5 more)

### Community 137 - "Basis"
Cohesion: 0.20
Nodes (10): Basis, GEMINI, GROUP, HISTORY, MANUAL, MERCHANT, NONE, RULE (+2 more)

### Community 139 - "Backdrop"
Cohesion: 0.36
Nodes (3): Backdrop, Cfg, Layout

### Community 140 - "IconLook"
Cohesion: 0.07
Nodes (25): Contrast, Hsl, Hsv, IconLook, IconLibrary, Group, Item, StudioPrefs (+17 more)

### Community 143 - "AppearanceScreen"
Cohesion: 0.40
Nodes (8): AppearanceScreen(), BackdropSection(), Mini(), Preview(), Section(), Segmented(), ThemeCard(), Palette

### Community 144 - "AppDb"
Cohesion: 0.09
Nodes (12): AppDb, KnMerchant, Knowledge, MerchantIdentity, Candidate, Resolution, MerchantName, ReceiptMerchant (+4 more)

### Community 147 - "SubMode"
Cohesion: 0.25
Nodes (6): SubMode, ASK, MERCHANT, NONE, RULES, TYPE

### Community 149 - "Status"
Cohesion: 0.25
Nodes (8): Status, AMBIGUOUS, CONFIRM, DAMAGED, KNOWN, MISSING, RECOGNIZED, UNREADABLE

### Community 150 - "Status"
Cohesion: 0.25
Nodes (8): Status, DOWN, FIRST_IN_STORE, NEW_PRODUCT, NO_PRICE, SAME, UNKNOWN_PRODUCT, UP

### Community 152 - "ManualPurchaseScreen"
Cohesion: 0.43
Nodes (7): BackHandlerCompat(), ItemRow(), ManualPurchaseScreen(), num(), Pick, plain(), valid()

### Community 157 - "KnIntegrity"
Cohesion: 0.40
Nodes (6): KnIntegrity, Issue, Level, ERROR, OK, WARN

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

## Knowledge Gaps
- **162 isolated node(s):** `Auto`, `Picked`, `None`, `New`, `AlreadySaved` (+157 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 521 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **68 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `CategoryEntity` connect `OperationEntity` to `CollectionTest`, `GoogleTest`, `База Room и журнал пушей`, `AddScreen.kt`, `.cards`, `Daily`, `QuickSaveTest`, `Строки таблицы и счета`, `DesignSystem.kt`, `Обработка пушей`, `AppDb`, `.apply`, `SmartClassifier.kt`, `applicationprovider`, `ProgressWrappedTest`, `AddScreen`, `Pro-листы таблицы`, `asserttrue`, `Коллекция товаров`, `PurposeDailyTest.kt`, `Доски (Boards)`, `.handle`, `Приёмка и сохранение чеков`, `groupVote`, `HomeScreen.kt`, `KnRule`, `OpConvert (модуль)`, `ContextClassificationTest (модуль)`, `AccountEntity`, `ManualPurchase (модуль)`, `ThailandBankTest (модуль)`, `AttachOps`, `TravelReceiptTest (модуль)`, `SmartClassificationTest (модуль)`, `BankSafetyTest (модуль)`, `assertfalse`, `GameBlockTest`, `LogicTest.kt`, `Integrity (модуль)`, `Logic.kt`, `FullRestoreTest.kt`, `Purpose`, `Block5Test`, `TripRules`, `ReceiptItem`, `assertnull`, `ReceiptDupScreen`, `.itemsToJson`, `money`, `TravelStage3Test.kt`?**
  _High betweenness centrality (0.097) - this node is a cross-community bridge._
- **Are the 28 inferred relationships involving `OperationEntity` (e.g. with `.apply()` and `.r167_addItem_toBankLinkedReceipt_doesNotIncreaseCharge()`) actually correct?**
  _`OperationEntity` has 28 INFERRED edges - model-reasoned connections that need verification._
- **What connects `Auto`, `Picked`, `None` to the rest of the system?**
  _162 weakly-connected nodes found - possible missing edges._
- **Should `Backdrop.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.1206896551724138 - nodes in this community are weakly interconnected._
- **Why does `AccountEntity` connect `AccountEntity` to `GoogleTest`, `База Room и журнал пушей`, `Строки таблицы и счета`, `Обработка пушей`, `AppDb`, `ProgressWrappedTest`, `applicationprovider`, `Pro-листы таблицы`, `Доски (Boards)`, `.handle`, `Приёмка и сохранение чеков`, `OpConvert (модуль)`, `ContextClassificationTest (модуль)`, `OperationEntity`, `CatIcon`, `ManualPurchase (модуль)`, `ThailandBankTest (модуль)`, `AttachOps`, `TravelReceiptTest (модуль)`, `SmartClassificationTest (модуль)`, `AccountMatch (модуль)`, `DesignPolishTest (модуль)`, `BankSafetyTest (модуль)`, `GameBlockTest`, `LogicTest.kt`, `Rates (модуль)`, `Integrity (модуль)`, `ReceiptSaver (модуль)`, `Block5Test`, `TripRules`, `ReceiptItem`, `PushLogScreen (модуль)`, `.itemsToJson`, `money`, `TravelStage3Test.kt`, `BankFxTest.kt`, `PriceDiscountTest`, `BankFxTest`?**
  _High betweenness centrality (0.077) - this node is a cross-community bridge._
- **Are the 31 inferred relationships involving `CategoryEntity` (e.g. with `.run()` and `pull()`) actually correct?**
  _`CategoryEntity` has 31 INFERRED edges - model-reasoned connections that need verification._
- **Should `HomeScreen.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.07057057057057058 - nodes in this community are weakly interconnected._