# Graph Report - notiflog  (2026-12-16)

## Corpus Check
- 189 files · ~254,846 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 31 file(s) not represented in the graph (top: .xml 22, (none) 2, .properties 2)

## Summary
- 3524 nodes · 11118 edges · 148 communities (92 shown, 56 thin omitted)
- Extraction: 94% EXTRACTED · 6% INFERRED · 0% AMBIGUOUS · INFERRED: 698 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `d3475349`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- GoogleSync.kt
- startOfDay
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
- PushProcessor
- SaveFeedback.kt
- TripEntity
- SmartClassifier.kt
- .apply
- .cards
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
- .afterOpen
- BackupSafety
- HomeScreen.kt
- SecretStore
- KnRule
- Репозиторий знаний
- CustomIcons.kt
- .classify
- TripEntity
- .toTransfer
- ContextClassificationTest (модуль)
- StatusScreen (модуль)
- CategoryEntity
- .add
- .afterSave
- .of
- CatIcon
- BackdropTest
- ManualPurchaseScreen
- ThailandBankTest (модуль)
- Boards (модуль)
- SavedReceipt
- TravelReceiptTest (модуль)
- SmartClassificationTest (модуль)
- ReceiptMath
- AccountMatch (модуль)
- CollectionScreenTest (модуль)
- ReceiptAi
- PriceIntel
- DesignPolishTest (модуль)
- BankSafetyTest (модуль)
- ProposalStyle
- AppIcons
- ZCard
- RestoreIssues
- ThemesTest.kt
- FullRestoreTest.kt
- LogicTest.kt
- Rates (модуль)
- Integrity (модуль)
- Logic.kt
- ReceiptQueue.kt
- MerchantTypes
- SavedReceipt
- RecognitionLog
- MerchantName
- AppIcons.kt
- ci.yml (модуль)
- release.yml (модуль)
- release.yml (модуль)
- Progress (модуль)
- AccountScreen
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
- ScanScreen.kt
- TxType
- ReceiptItem
- MerchantPicker
- assertnull
- assertnull
- PushListener.kt
- ReceiptDupScreen
- .itemsToJson
- PushLogCardScreen
- release-candidate.yml (модуль)
- rollback.yml (модуль)
- CollectionList
- TravelStage3Test.kt
- .restore
- .load
- release-candidate.yml (модуль)
- ReceiptDup
- PriceDiscountTest
- Analysis (модуль)
- Status
- .add
- Recurring
- MonetaWidget.kt
- .start
- assertequals
- BankFxTest
- ZeniActivity.kt
- ScanScreen (модуль)
- ReceiptDateTest.kt
- ManualPurchaseTest.kt
- OffsetMapping
- Outcome
- .build
- IconStudio.kt
- IconLook
- backdrop_slices.py
- AppearanceScreen
- .resolve
- SubMode
- AppDb
- Callback

## God Nodes (most connected - your core abstractions)
1. `MonetaDao` - 174 edges
2. `OperationEntity` - 133 edges
3. `CategoryEntity` - 125 edges
4. `AccountEntity` - 107 edges
5. `ReceiptEntity` - 87 edges
6. `money()` - 74 edges
7. `ReceiptItem` - 71 edges
8. `AppDb` - 53 edges
9. `MonetaApp` - 52 edges
10. `KnowledgeDao` - 51 edges

## Surprising Connections (you probably didn't know these)
- `AddScreen()` --calls--> `isExpression()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/AddScreen.kt → moneta/src/main/java/com/kurmashev/moneta/data/Logic.kt
- `AddScreen()` --calls--> `evalExpr()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/AddScreen.kt → moneta/src/main/java/com/kurmashev/moneta/data/Logic.kt
- `AddScreen()` --calls--> `money()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/AddScreen.kt → moneta/src/main/java/com/kurmashev/moneta/data/Logic.kt
- `AddScreen()` --calls--> `rootMap()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/AddScreen.kt → moneta/src/main/java/com/kurmashev/moneta/data/Logic.kt
- `AddScreen()` --calls--> `signedMoney()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/AddScreen.kt → moneta/src/main/java/com/kurmashev/moneta/data/Logic.kt

## Import Cycles
- None detected.

## Communities (148 total, 56 thin omitted)

### Community 0 - "GoogleSync.kt"
Cohesion: 0.06
Nodes (20): create(), email(), ensureLayout(), ensureSpreadsheet(), info(), read(), Result, run() (+12 more)

### Community 1 - "startOfDay"
Cohesion: 0.13
Nodes (14): BudgetState, range(), startOfDay(), ZeniInsights, Insight, Kind, AVG_PURCHASE, BUDGET (+6 more)

### Community 2 - "Backdrop.kt"
Cohesion: 0.15
Nodes (8): backdrop(), BackdropAnchor, backdropList(), backdropRoot(), rememberBackdropAnchor(), rememberSegs(), rootPage(), Segs

### Community 4 - "База Room и журнал пушей"
Cohesion: 0.05
Nodes (5): MonetaDao, CatUsage, PushLogEntity, pull(), push()

### Community 7 - "Daily"
Cohesion: 0.12
Nodes (16): Daily, Cell, Day, Line, Mode, ACTIVITY, INCOME, OPS (+8 more)

### Community 8 - "ImportTest.kt"
Cohesion: 0.08
Nodes (9): Export, ImpOp, ImportParser, ImportResult, ImpTransfer, ParsedImport, XlsxReader, ImportTest (+1 more)

### Community 9 - "QuickSaveTest"
Cohesion: 0.24
Nodes (3): QuickInput, Template, QuickSaveTest

### Community 10 - "Строки таблицы и счета"
Cohesion: 0.07
Nodes (6): SheetRows, CatStats, TripSheet, AccountsV9Test, Callback, GoogleTest

### Community 11 - "Хранилище знаний"
Cohesion: 0.08
Nodes (5): KnLog, KnMerchantAlias, KnProductAlias, KnStatus, KnowledgeDao

### Community 12 - "DesignSystem.kt"
Cohesion: 0.10
Nodes (25): fabVisible(), Motion, pressable(), Z, ZC, ZeniAmount(), ZeniButton(), ZeniCard() (+17 more)

### Community 13 - "PushProcessor"
Cohesion: 0.09
Nodes (13): OpType, PushItemEntity, SourceRuleEntity, Parsed, PushProcessor, Reparsed, Trace, TripChoice (+5 more)

### Community 14 - "SaveFeedback.kt"
Cohesion: 0.10
Nodes (7): SaveSummary, Lines, SaveBanner(), SaveFeedback, Event, SaveSound, SummaryRow()

### Community 15 - "TripEntity"
Cohesion: 0.13
Nodes (15): Country, TripEntity, TripStats, Summary, TripStatus, State, ACTIVE, FINISHED (+7 more)

### Community 16 - "SmartClassifier.kt"
Cohesion: 0.08
Nodes (44): Basis, GEMINI, GROUP, HISTORY, MANUAL, MERCHANT, NONE, RULE (+36 more)

### Community 17 - ".apply"
Cohesion: 0.19
Nodes (3): Special, TagsToSubs, feeCategory()

### Community 18 - ".cards"
Cohesion: 0.05
Nodes (18): Purpose, Wrapped, Card, Period, Span, ALL, DAY, MONTH (+10 more)

### Community 20 - "Pro-листы таблицы"
Cohesion: 0.10
Nodes (11): Pro, Calc, Group, AVAILABLE, CRYPTO, DEBT, INVEST, OTHER (+3 more)

### Community 21 - "AddScreen"
Cohesion: 0.09
Nodes (32): fullName(), orderByUsage(), AddScreen(), BasicField(), CalculatorDialog(), CatCell(), CategoryPicker(), DateChip() (+24 more)

### Community 22 - "KnowledgeTest"
Cohesion: 0.11
Nodes (3): KnowledgeTest, Callback, Callback

### Community 24 - "Коллекция товаров"
Cohesion: 0.14
Nodes (13): ReceiptEntity, KnProduct, Counts, ZeniCollection, Price, ProductCard, ProductRow, Stats (+5 more)

### Community 25 - "Сопоставление текста"
Cohesion: 0.11
Nodes (14): KnText, Measures, MerchantMatcher, Match, Ambiguous, Known, New, Query (+6 more)

### Community 26 - "Доски (Boards)"
Cohesion: 0.16
Nodes (4): Board, Boards, Input, ChartSpec

### Community 28 - "SmartClassification171Test"
Cohesion: 0.15
Nodes (3): Doc, ItemMoney, SmartClassification171Test

### Community 29 - "ReceiptQueue"
Cohesion: 0.15
Nodes (3): ReceiptQueue, NetworkCallback, ReceiptWorker

### Community 32 - ".afterOpen"
Cohesion: 0.19
Nodes (4): ControlTotals, MigrationGuard, Gen, Report

### Community 33 - "BackupSafety"
Cohesion: 0.16
Nodes (6): BackupSafety, Counts, Head, Preview, Slot, BackupSafetyTest

### Community 34 - "HomeScreen.kt"
Cohesion: 0.10
Nodes (34): clean(), money(), moneyRaw(), moneyShort(), symbol(), BudgetBar(), BudgetCard(), budgetColor() (+26 more)

### Community 35 - "SecretStore"
Cohesion: 0.16
Nodes (6): SecretStore, State, ENCRYPTED, NONE, PLAIN_FALLBACK, UNREADABLE

### Community 36 - "KnRule"
Cohesion: 0.13
Nodes (13): ReceiptStatus, KnTaxon, KnIntegrity, Issue, Level, ERROR, OK, WARN (+5 more)

### Community 38 - "CustomIcons.kt"
Cohesion: 0.13
Nodes (7): Art, ArtIcon(), CustomIcon(), IconFiles, L, path(), WalletRedMint()

### Community 39 - ".classify"
Cohesion: 0.13
Nodes (3): Classifier, ClassifierTest, KindsTest

### Community 40 - "TripEntity"
Cohesion: 0.14
Nodes (20): dayTitle(), rootMap(), OperationsScreen(), ReceiptTripCard(), tripDates(), TripRow(), TripSheet(), tripStateColor() (+12 more)

### Community 41 - ".toTransfer"
Cohesion: 0.11
Nodes (11): OpConvert, Preview, PushLinkEntity, TransferRouteEntity, CategoryChips(), ConvertOpDialog(), ConvertTransferDialog(), Frame() (+3 more)

### Community 43 - "StatusScreen (модуль)"
Cohesion: 0.14
Nodes (13): ago(), Group(), KnowledgeBlock(), Line(), Lvl, BAD, OK, WARN (+5 more)

### Community 44 - "CategoryEntity"
Cohesion: 0.11
Nodes (18): Backup, Content, Budgets, RateBook, BudgetEntity, CategoryEntity, MerchantRuleEntity, OperationEntity (+10 more)

### Community 45 - ".add"
Cohesion: 0.15
Nodes (5): ReceiptImage, Added, Duplicate, Ok, Similar

### Community 46 - ".afterSave"
Cohesion: 0.17
Nodes (12): KnRule, RuleScope, Learning, Decision, ProductChoice, Report, RuleEngine, Decision (+4 more)

### Community 47 - ".of"
Cohesion: 0.35
Nodes (4): DeletePreview, Effect, Info, DeleteConfirmTest

### Community 48 - "CatIcon"
Cohesion: 0.12
Nodes (18): AccountKind, Choice(), DeleteAccountFlow(), DeletedAccountsDialog(), restoreAccount(), SwipeToConfirm(), Warn(), AccountDialog() (+10 more)

### Community 49 - "BackdropTest"
Cohesion: 0.14
Nodes (5): Backdrop, Bg, Cfg, Layout, BackdropTest

### Community 50 - "ManualPurchaseScreen"
Cohesion: 0.16
Nodes (15): newId(), ManualPurchase, Line, Match, Plan, Result, Error, Saved (+7 more)

### Community 52 - "Boards (модуль)"
Cohesion: 0.10
Nodes (20): Area, NumFmt, St, BOLD, CARD, CARD_LABEL, CARD_SUB, CARD_VALUE (+12 more)

### Community 53 - "SavedReceipt"
Cohesion: 0.23
Nodes (6): ReceiptSaver, AddPlan, DeletePlan, Draft, RemovePlan, SavedReceipt()

### Community 56 - "ReceiptMath"
Cohesion: 0.13
Nodes (8): Currency, ReceiptMath, Check, Option, Status, AMBIGUOUS, MISMATCH, OK

### Community 57 - "AccountMatch (модуль)"
Cohesion: 0.19
Nodes (8): AccountEntity, AccountMatch, Hit, PushRouting, Decision, Op, Review, Transfer

### Community 59 - "ReceiptAi"
Cohesion: 0.14
Nodes (12): ReceiptAi, AiException, Fail, BAD_KEY, BAD_RESPONSE, MODEL, NETWORK, OVERLOADED (+4 more)

### Community 60 - "PriceIntel"
Cohesion: 0.17
Nodes (14): PriceIntel, Assortment, Check, Delta, Dir, DOWN, SAME, UP (+6 more)

### Community 61 - "DesignPolishTest (модуль)"
Cohesion: 0.25
Nodes (3): balanceSteps(), BalStep, DesignPolishTest

### Community 64 - "AppIcons"
Cohesion: 0.19
Nodes (3): AppIcons, Variant, AppIconTest

### Community 65 - "ZCard"
Cohesion: 0.19
Nodes (17): Progress, AchievementCard(), achievementIcon(), CalChip(), cellBg(), dayWord(), FinCalendarScreen(), GameSettingsCard() (+9 more)

### Community 69 - "FullRestoreTest.kt"
Cohesion: 0.09
Nodes (3): PrefsBackup, FullRestoreTest, GameBlockTest

### Community 70 - "LogicTest.kt"
Cohesion: 0.14
Nodes (10): Retention, calc(), evalExpr(), BudgetTest, CalcTest, CandlesTest, LogicTest, RetentionTest (+2 more)

### Community 72 - "Integrity (модуль)"
Cohesion: 0.17
Nodes (8): Integrity, Issue, Level, ERROR, INFO, OK, WARN, Money

### Community 73 - "Logic.kt"
Cohesion: 0.10
Nodes (13): Analytics, Delta, Merchant, Summary, Currency, CustomPeriod, DateRange, isExpression() (+5 more)

### Community 75 - "MerchantTypes"
Cohesion: 0.15
Nodes (14): MerchantTypes, Ctx, CLOTHING, COSMETICS, ELECTRONICS, FOOD_SERVICE, GROCERY, OTHER (+6 more)

### Community 76 - "SavedReceipt"
Cohesion: 0.27
Nodes (9): Counter(), KeyDialog(), KeySetup(), Photo(), progressLine(), ReceiptRow(), ReceiptScreen(), receiptStatusText() (+1 more)

### Community 78 - "MerchantName"
Cohesion: 0.17
Nodes (10): MerchantName, Status, AMBIGUOUS, CONFIRM, DAMAGED, KNOWN, MISSING, RECOGNIZED (+2 more)

### Community 79 - "AppIcons.kt"
Cohesion: 0.14
Nodes (17): AppIconImage(), AppIconScreen(), IconCard(), IconPreview(), PreviewMode, HOME, LIST, LOCK (+9 more)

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

### Community 84 - "AccountScreen"
Cohesion: 0.18
Nodes (8): signedMoney(), AccountScreen(), BalanceSpark(), dayLabel(), MiniStat(), SortToggle(), Haptic, ZeniFilterChip()

### Community 85 - "GoogleAuth.kt"
Cohesion: 0.07
Nodes (9): await(), GoogleAuth, Observer, GoogleScreen(), Info(), PreviewBlock(), Tab, ZeniActivity (+1 more)

### Community 88 - "release-candidate.yml (модуль)"
Cohesion: 0.13
Nodes (14): concurrency, cancel-in-progress, group, ref, jobs, name, on, workflow_dispatch (+6 more)

### Community 89 - "TripRules"
Cohesion: 0.15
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

### Community 97 - "ScanScreen.kt"
Cohesion: 0.09
Nodes (9): SyncWorker, MonetaApp, Prefs, chooseMath(), rekey(), save(), tripOfItem(), itemKey() (+1 more)

### Community 98 - "TxType"
Cohesion: 0.17
Nodes (10): TxKind, CASHBACK, FEE, PLAIN, REFUND, WITHDRAWAL, TxType, EXPENSE (+2 more)

### Community 99 - "ReceiptItem"
Cohesion: 0.14
Nodes (12): ReceiptData, ReceiptItem, build(), Line, mixedTrips(), Mode, CATEGORIES, ITEMS (+4 more)

### Community 100 - "MerchantPicker"
Cohesion: 0.26
Nodes (9): MerchantDirectory, Entry, Source, BANK, HISTORY, KNOWN, MerchantPick, MerchantPicker() (+1 more)

### Community 107 - "PushLogCardScreen"
Cohesion: 0.23
Nodes (10): PushStatus, Compare(), Field(), kindLabel(), LogRow(), PushLogCardScreen(), PushLogScreen(), shownStatus() (+2 more)

### Community 108 - "release-candidate.yml (модуль)"
Cohesion: 0.20
Nodes (10): GH_TOKEN, rc, environment, runs-on, steps, timeout-minutes, env, name (+2 more)

### Community 109 - "rollback.yml (модуль)"
Cohesion: 0.20
Nodes (10): default, description, type, dry_run, to, on, workflow_dispatch, description (+2 more)

### Community 110 - "CollectionList"
Cohesion: 0.34
Nodes (13): ColChip(), CollectionError(), CollectionList(), CollectionScreen(), day(), deltaColor(), fmtQty(), Head() (+5 more)

### Community 112 - ".restore"
Cohesion: 0.16
Nodes (6): KnJson, KnowledgeBackup, Check, Entry, Manifest, Report

### Community 113 - ".load"
Cohesion: 0.14
Nodes (5): HeaderArtCard(), Appearance, HeaderArt, Art, HeaderArtTest

### Community 114 - "release-candidate.yml (модуль)"
Cohesion: 0.22
Nodes (9): with, cache-read-only, distribution, fetch-depth, java-version, name, path, ref (+1 more)

### Community 115 - "ReceiptDup"
Cohesion: 0.31
Nodes (6): ReceiptDup, Level, LIKELY, POSSIBLE, Match, Pair2

### Community 119 - "Status"
Cohesion: 0.25
Nodes (8): Status, DOWN, FIRST_IN_STORE, NEW_PRODUCT, NO_PRICE, SAME, UNKNOWN_PRODUCT, UP

### Community 120 - ".add"
Cohesion: 0.13
Nodes (4): Importer, OldLinks, RuleIssues, Issue

### Community 121 - "Recurring"
Cohesion: 0.31
Nodes (5): Recurring, Suggestion, DueRecurringBanner(), RecurringDialog(), RecurringScreen()

### Community 125 - "BankFxTest"
Cohesion: 0.18
Nodes (3): Fx, Info, BankFxTest

### Community 127 - "ScanScreen (модуль)"
Cohesion: 0.33
Nodes (6): RFilter, ALL, ARCHIVE, ERR, REVIEW, WORK

### Community 134 - "Outcome"
Cohesion: 0.50
Nodes (4): Outcome, AlreadySaved, Error, Saved

### Community 140 - "IconLook"
Cohesion: 0.06
Nodes (27): Contrast, Hsl, Hsv, IconLook, IconLibrary, Group, Item, StudioPrefs (+19 more)

### Community 143 - "AppearanceScreen"
Cohesion: 0.40
Nodes (8): AppearanceScreen(), BackdropSection(), Mini(), Preview(), Section(), Segmented(), ThemeCard(), Palette

### Community 147 - "SubMode"
Cohesion: 0.25
Nodes (6): SubMode, ASK, MERCHANT, NONE, RULES, TYPE

### Community 153 - "AppDb"
Cohesion: 0.17
Nodes (7): AppDb, KnMerchant, Knowledge, MerchantIdentity, Candidate, Resolution, pickMerchant()

## Knowledge Gaps
- **162 isolated node(s):** `RECEIPT`, `MANUAL`, `SAME`, `UP`, `DOWN` (+157 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 522 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **56 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `CategoryEntity` connect `CategoryEntity` to `startOfDay`, `ManualPurchaseTest.kt`, `База Room и журнал пушей`, `AddScreen.kt`, `Daily`, `.build`, `Строки таблицы и счета`, `QuickSaveTest`, `DesignSystem.kt`, `PushProcessor`, `SmartClassifier.kt`, `.apply`, `.cards`, `applicationprovider`, `.resolve`, `AddScreen`, `Pro-листы таблицы`, `asserttrue`, `Коллекция товаров`, `AppDb`, `Доски (Boards)`, `.handle`, `SmartClassification171Test`, `Приёмка и сохранение чеков`, `HomeScreen.kt`, `KnRule`, `TripEntity`, `.toTransfer`, `ContextClassificationTest (модуль)`, `.of`, `ThailandBankTest (модуль)`, `TravelReceiptTest (модуль)`, `SmartClassificationTest (модуль)`, `BankSafetyTest (модуль)`, `FullRestoreTest.kt`, `LogicTest.kt`, `Integrity (модуль)`, `Logic.kt`, `Block5Test`, `TripRules`, `assertnull`, `.itemsToJson`, `TravelStage3Test.kt`, `.add`?**
  _High betweenness centrality (0.101) - this node is a cross-community bridge._
- **Are the 28 inferred relationships involving `OperationEntity` (e.g. with `.apply()` and `.r167_addItem_toBankLinkedReceipt_doesNotIncreaseCharge()`) actually correct?**
  _`OperationEntity` has 28 INFERRED edges - model-reasoned connections that need verification._
- **What connects `RECEIPT`, `MANUAL`, `SAME` to the rest of the system?**
  _162 weakly-connected nodes found - possible missing edges._
- **Should `GoogleSync.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.06317954745812518 - nodes in this community are weakly interconnected._
- **Why does `OperationEntity` connect `CategoryEntity` to `startOfDay`, `ManualPurchaseTest.kt`, `База Room и журнал пушей`, `Daily`, `QuickSaveTest`, `Строки таблицы и счета`, `.build`, `PushProcessor`, `TripEntity`, `.apply`, `.cards`, `Pro-листы таблицы`, `asserttrue`, `Коллекция товаров`, `AppDb`, `Доски (Boards)`, `SmartClassification171Test`, `Приёмка и сохранение чеков`, `HomeScreen.kt`, `TripEntity`, `.toTransfer`, `ContextClassificationTest (модуль)`, `.of`, `ThailandBankTest (модуль)`, `SavedReceipt`, `DesignPolishTest (модуль)`, `FullRestoreTest.kt`, `LogicTest.kt`, `Integrity (модуль)`, `Logic.kt`, `Progress (модуль)`, `AccountScreen`, `Block5Test`, `TripRules`, `PeriodType`, `assertnull`, `.itemsToJson`, `.add`, `Recurring`?**
  _High betweenness centrality (0.058) - this node is a cross-community bridge._
- **Are the 31 inferred relationships involving `CategoryEntity` (e.g. with `.run()` and `pull()`) actually correct?**
  _`CategoryEntity` has 31 INFERRED edges - model-reasoned connections that need verification._
- **Should `startOfDay` be split into smaller, more focused modules?**
  _Cohesion score 0.1341991341991342 - nodes in this community are weakly interconnected._