# Graph Report - notiflog  (2026-12-15)

## Corpus Check
- 184 files · ~250,094 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 31 file(s) not represented in the graph (top: .xml 22, (none) 2, .properties 2)

## Summary
- 3415 nodes · 10849 edges · 147 communities (100 shown, 47 thin omitted)
- Extraction: 94% EXTRACTED · 6% INFERRED · 0% AMBIGUOUS · INFERRED: 693 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `baf64b7f`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- Синхронизация Google Sheets
- CategoryEntity
- Contrast
- PushJournalTest.kt
- База Room и журнал пушей
- ScanScreen.kt
- applicationprovider
- assertnull
- Импорт и аналитика
- ReceiptQueue
- Строки таблицы и счета
- Хранилище знаний
- Дизайн-система и продавцы
- Обработка пушей
- money
- TripEntity
- SmartClassifier.kt
- .restore
- CandlesScreen.kt
- Pro-листы таблицы
- AddScreen
- MerchantPicker
- TripDetail
- Коллекция товаров
- Сопоставление текста
- Доски (Boards)
- Тесты знаний
- SmartClassification171Test.kt
- .restore
- Формат Pro-листов
- Приёмка и сохранение чеков
- BankTransferTest.kt
- Безопасность копий
- HomeScreen.kt
- Иконки приложения
- KnRule
- Репозиторий знаний
- .resolve
- Классификатор
- ReceiptPlan.kt
- OpConvert (модуль)
- ContextClassificationTest (модуль)
- StatusScreen (модуль)
- .add
- ReceiptQueue
- Logic.kt
- ReceiptDup
- CatIcon
- AppDb
- ManualPurchase (модуль)
- ThailandBankTest (модуль)
- Boards (модуль)
- PriceIntel (модуль)
- TravelReceiptTest (модуль)
- SmartClassificationTest (модуль)
- KnMerchant
- AccountMatch (модуль)
- CollectionScreenTest (модуль)
- ReceiptAi
- PriceDiscountTest (модуль)
- DesignPolishTest (модуль)
- BankSafetyTest (модуль)
- TripRules
- ReceiptQueue.kt
- BankFxTest (модуль)
- ReceiptMath
- PriceIntelTest (модуль)
- .build
- LogicTest.kt
- Rates (модуль)
- Integrity (модуль)
- ZeniActivity.kt
- MonetaWidget.kt
- MerchantTypes
- ReceiptSaver (модуль)
- applicationprovider
- SyncWorker
- ProSheetsTest
- ci.yml (модуль)
- release.yml (модуль)
- release.yml (модуль)
- Progress (модуль)
- asserttrue
- PushListener.kt
- ReceiptStuckTest.kt
- Theme (модуль)
- release-candidate.yml (модуль)
- SmartReview.kt
- CustomIcons.kt
- RecognitionLog
- ci.yml (модуль)
- QuickInput (модуль)
- rollback.yml (модуль)
- rollback.yml (модуль)
- DeleteConfirmTest (модуль)
- MonetaApp
- Classifier (модуль)
- KeepAliveService
- PushLogScreen (модуль)
- NewTripDialog
- KnowledgeBackup (модуль)
- CollectionScreen (модуль)
- ScanScreen
- ReceiptItem
- TravelStage3Test.kt
- release-candidate.yml (модуль)
- rollback.yml (модуль)
- .afterSave
- AppIcons.kt
- IconStudio.kt
- assertnotnull
- release-candidate.yml (модуль)
- IconStudio
- Basis
- Test
- Analysis (модуль)
- MerchantName
- PriceIntel (модуль)
- Recurring
- PushTest (модуль)
- .clear
- ManualPurchaseScreen
- ColorEditor
- .onCreate
- ScanScreen (модуль)
- ManualPurchaseTest.kt
- AcceptanceTest (модуль)
- ThemesTest.kt
- IconLook
- ScanScreen.kt
- BudgetCard
- IconLibrary
- groupVote
- .deltas
- CategoryStatus
- ProductStatus
- AppearanceScreen
- SubMode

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
- `CatIcon()` --calls--> `isCustomIcon()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/HomeScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/CustomIcons.kt
- `mixedTrips()` --references--> `ReceiptItem`  [EXTRACTED]
  moneta/src/main/java/com/kurmashev/moneta/receipt/ReceiptPlan.kt → moneta/src/main/java/com/kurmashev/moneta/receipt/ReceiptAi.kt
- `itemKey()` --references--> `ReceiptItem`  [EXTRACTED]
  moneta/src/main/java/com/kurmashev/moneta/ui/SmartReview.kt → moneta/src/main/java/com/kurmashev/moneta/receipt/ReceiptAi.kt
- `AppRoot()` --calls--> `ScanScreen()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/ZeniActivity.kt → moneta/src/main/java/com/kurmashev/moneta/ui/ScanScreen.kt

## Import Cycles
- None detected.

## Communities (147 total, 47 thin omitted)

### Community 0 - "Синхронизация Google Sheets"
Cohesion: 0.05
Nodes (21): await(), GoogleAuth, create(), email(), ensureLayout(), ensureSpreadsheet(), info(), read() (+13 more)

### Community 1 - "CategoryEntity"
Cohesion: 0.10
Nodes (20): AppDb, Backup, Content, AccountEntity, BudgetEntity, CategoryEntity, MerchantRuleEntity, RateEntity (+12 more)

### Community 4 - "База Room и журнал пушей"
Cohesion: 0.05
Nodes (6): MonetaDao, CatUsage, PushLinkEntity, PushLogEntity, TransferRouteEntity, shownStatus()

### Community 6 - "applicationprovider"
Cohesion: 0.09
Nodes (3): PrefsBackup, FullRestoreTest, GameBlockTest

### Community 7 - "assertnull"
Cohesion: 0.06
Nodes (35): Daily, Cell, Day, Line, Mode, ACTIVITY, INCOME, OPS (+27 more)

### Community 8 - "Импорт и аналитика"
Cohesion: 0.08
Nodes (8): Export, ImpOp, ImportParser, ImportResult, ImpTransfer, ParsedImport, XlsxReader, ImportTest

### Community 9 - "ReceiptQueue"
Cohesion: 0.16
Nodes (5): ReceiptImage, Added, Duplicate, Ok, Similar

### Community 10 - "Строки таблицы и счета"
Cohesion: 0.11
Nodes (5): push(), SheetRows, CatStats, TripSheet, GoogleTest

### Community 12 - "Дизайн-система и продавцы"
Cohesion: 0.09
Nodes (25): clean(), signedMoney(), AccountScreen(), BalanceSpark(), dayLabel(), MiniStat(), fabVisible(), Haptic (+17 more)

### Community 13 - "Обработка пушей"
Cohesion: 0.11
Nodes (9): PushItemEntity, Parsed, PushProcessor, Reparsed, Trace, TripChoice, Auto, Picked (+1 more)

### Community 14 - "money"
Cohesion: 0.13
Nodes (25): dayTitle(), money(), BasicField(), CategoryChips(), ConvertLink(), ConvertOpDialog(), ConvertTransferDialog(), Frame() (+17 more)

### Community 15 - "TripEntity"
Cohesion: 0.16
Nodes (10): TripEntity, TripStats, Summary, TripStatus, State, ACTIVE, FINISHED, PLANNED (+2 more)

### Community 16 - "SmartClassifier.kt"
Cohesion: 0.19
Nodes (21): classify(), compatible(), contextCategory(), d(), Hint, hintFor(), hints(), MerchantHint (+13 more)

### Community 17 - ".restore"
Cohesion: 0.09
Nodes (6): Importer, Special, TagsToSubs, baseAmount(), pull(), feeCategory()

### Community 18 - "CandlesScreen.kt"
Cohesion: 0.09
Nodes (10): Settings, CandleChart(), CandlesScreen(), Cell(), label(), StatLine(), usd(), usdShort() (+2 more)

### Community 20 - "Pro-листы таблицы"
Cohesion: 0.12
Nodes (12): Budgets, Boards, Pro, Calc, Group, AVAILABLE, CRYPTO, DEBT (+4 more)

### Community 21 - "AddScreen"
Cohesion: 0.13
Nodes (20): fullName(), orderByUsage(), AddScreen(), CalculatorDialog(), CatCell(), CategoryPicker(), DateChip(), HeadTab() (+12 more)

### Community 22 - "MerchantPicker"
Cohesion: 0.26
Nodes (9): MerchantDirectory, Entry, Source, BANK, HISTORY, KNOWN, MerchantPick, MerchantPicker() (+1 more)

### Community 23 - "TripDetail"
Cohesion: 0.16
Nodes (18): rootMap(), ReceiptTripCard(), tripDates(), TripRow(), TripSheet(), tripStateColor(), tripTitle(), ActionRow() (+10 more)

### Community 24 - "Коллекция товаров"
Cohesion: 0.16
Nodes (10): KnProduct, ZeniCollection, Price, ProductCard, ProductRow, Stats, StoreCard, StoreCmp (+2 more)

### Community 25 - "Сопоставление текста"
Cohesion: 0.11
Nodes (14): KnText, Measures, MerchantMatcher, Match, Ambiguous, Known, New, Query (+6 more)

### Community 26 - "Доски (Boards)"
Cohesion: 0.16
Nodes (3): Board, Input, ChartSpec

### Community 27 - "Тесты знаний"
Cohesion: 0.07
Nodes (7): ControlTotals, MigrationGuard, Gen, Report, KnowledgeTest, Callback, Callback

### Community 28 - "SmartClassification171Test.kt"
Cohesion: 0.15
Nodes (3): Doc, ItemMoney, SmartClassification171Test

### Community 31 - "Приёмка и сохранение чеков"
Cohesion: 0.18
Nodes (5): Outcome, AlreadySaved, Error, Saved, AcceptanceTest

### Community 33 - "Безопасность копий"
Cohesion: 0.15
Nodes (5): BackupSafety, Counts, Head, Slot, BackupSafetyTest

### Community 34 - "HomeScreen.kt"
Cohesion: 0.09
Nodes (29): moneyShort(), CategoryScreen(), SortToggle(), agoShort(), BarHint, CategoryRow(), CatIcon(), CatSlice (+21 more)

### Community 35 - "Иконки приложения"
Cohesion: 0.08
Nodes (10): SecretStore, State, ENCRYPTED, NONE, PLAIN_FALLBACK, UNREADABLE, Observer, AppIcons (+2 more)

### Community 36 - "KnRule"
Cohesion: 0.25
Nodes (6): KnTaxon, Taxonomy, AddResult, Added, Duplicate, Invalid

### Community 39 - "Классификатор"
Cohesion: 0.14
Nodes (3): Classifier, ClassifierTest, KindsTest

### Community 40 - "ReceiptPlan.kt"
Cohesion: 0.29
Nodes (8): build(), Line, mixedTrips(), Mode, CATEGORIES, ITEMS, ONE, plain()

### Community 41 - "OpConvert (модуль)"
Cohesion: 0.18
Nodes (5): RateBook, OperationEntity, OpConvert, Preview, OpConvertTest

### Community 43 - "StatusScreen (модуль)"
Cohesion: 0.14
Nodes (13): ago(), Group(), KnowledgeBlock(), Line(), Lvl, BAD, OK, WARN (+5 more)

### Community 45 - "ReceiptQueue"
Cohesion: 0.22
Nodes (4): ReceiptQueue, Progress, ReceiptWorker, ReceiptScreen()

### Community 46 - "Logic.kt"
Cohesion: 0.09
Nodes (18): Candle, Candles, Currency, CustomPeriod, isExpression(), moneyRaw(), PeriodType, DAY (+10 more)

### Community 47 - "ReceiptDup"
Cohesion: 0.31
Nodes (6): ReceiptDup, Level, LIKELY, POSSIBLE, Match, Pair2

### Community 48 - "CatIcon"
Cohesion: 0.12
Nodes (17): AccountKind, Choice(), DeleteAccountFlow(), DeletedAccountsDialog(), restoreAccount(), SwipeToConfirm(), Warn(), AccountDialog() (+9 more)

### Community 49 - "AppDb"
Cohesion: 0.17
Nodes (5): Knowledge, MerchantIdentity, Candidate, Resolution, pickMerchant()

### Community 50 - "ManualPurchase (модуль)"
Cohesion: 0.20
Nodes (8): newId(), ManualPurchase, Line, Match, Plan, Result, Error, Saved

### Community 51 - "ThailandBankTest (модуль)"
Cohesion: 0.13
Nodes (5): Source, Fx, Info, ReceiptBankMatch, ThailandBankTest

### Community 52 - "Boards (модуль)"
Cohesion: 0.10
Nodes (20): Area, NumFmt, St, BOLD, CARD, CARD_LABEL, CARD_SUB, CARD_VALUE (+12 more)

### Community 53 - "PriceIntel (модуль)"
Cohesion: 0.17
Nodes (14): PriceIntel, Assortment, Check, Delta, Dir, DOWN, SAME, UP (+6 more)

### Community 56 - "KnMerchant"
Cohesion: 0.15
Nodes (14): KnLog, KnMerchant, KnMerchantAlias, KnProductAlias, KnStatus, KnIntegrity, Counts, Issue (+6 more)

### Community 57 - "AccountMatch (модуль)"
Cohesion: 0.15
Nodes (8): AccountMatch, Hit, PushRouting, Decision, Op, Review, Transfer, AuditTest

### Community 59 - "ReceiptAi"
Cohesion: 0.12
Nodes (13): ReceiptAi, AiException, Fail, BAD_KEY, BAD_RESPONSE, MODEL, NETWORK, OVERLOADED (+5 more)

### Community 61 - "DesignPolishTest (модуль)"
Cohesion: 0.17
Nodes (5): balanceSteps(), BalStep, GroupDigits, OffsetMapping, DesignPolishTest

### Community 63 - "TripRules"
Cohesion: 0.18
Nodes (7): TripRules, Exclusions, Mode, AUTO, MANUAL, SMART, Suggestion

### Community 67 - "ReceiptMath"
Cohesion: 0.15
Nodes (8): Currency, ReceiptMath, Check, Option, Status, AMBIGUOUS, MISMATCH, OK

### Community 69 - ".build"
Cohesion: 0.06
Nodes (15): BudgetState, BudgetWatcher, ZeniInsights, Insight, Kind, AVG_PURCHASE, BUDGET, CATEGORY_CHANGE (+7 more)

### Community 70 - "LogicTest.kt"
Cohesion: 0.13
Nodes (12): Retention, OpType, calc(), evalExpr(), AnalyticsTest, BudgetTest, CalcTest, CandlesTest (+4 more)

### Community 72 - "Integrity (модуль)"
Cohesion: 0.16
Nodes (8): Integrity, Issue, Level, ERROR, INFO, OK, WARN, Money

### Community 75 - "MerchantTypes"
Cohesion: 0.17
Nodes (12): MerchantTypes, Ctx, CLOTHING, COSMETICS, ELECTRONICS, FOOD_SERVICE, GROCERY, OTHER (+4 more)

### Community 76 - "ReceiptSaver (модуль)"
Cohesion: 0.23
Nodes (6): ReceiptSaver, AddPlan, DeletePlan, Draft, RemovePlan, SavedReceipt()

### Community 78 - "SyncWorker"
Cohesion: 0.16
Nodes (4): SyncWorker, GoogleScreen(), Info(), PreviewBlock()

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

### Community 84 - "asserttrue"
Cohesion: 0.05
Nodes (18): Purpose, Wrapped, Card, Period, Span, ALL, DAY, MONTH (+10 more)

### Community 88 - "release-candidate.yml (модуль)"
Cohesion: 0.13
Nodes (14): concurrency, cancel-in-progress, group, ref, jobs, name, on, workflow_dispatch (+6 more)

### Community 89 - "SmartReview.kt"
Cohesion: 0.24
Nodes (13): ZeniSheet(), BulkCard(), CheckNewSheet(), ItemDetails(), itemKey(), MathCard(), ProposalCard(), ProposalStyle (+5 more)

### Community 90 - "CustomIcons.kt"
Cohesion: 0.12
Nodes (8): Art, ArtIcon(), CustomIcon(), IconFiles, isCustomIcon(), L, path(), WalletRedMint()

### Community 92 - "ci.yml (модуль)"
Cohesion: 0.14
Nodes (14): jobs, tests, if, name, run, uses, with, runs-on (+6 more)

### Community 93 - "QuickInput (модуль)"
Cohesion: 0.12
Nodes (8): QuickInput, Template, SaveSummary, Lines, SaveFeedback, Event, SaveSound, QuickSaveTest

### Community 94 - "rollback.yml (модуль)"
Cohesion: 0.15
Nodes (12): concurrency, cancel-in-progress, group, jobs, rollback, name, permissions, contents (+4 more)

### Community 95 - "rollback.yml (модуль)"
Cohesion: 0.15
Nodes (13): GH_TOKEN, TO, steps, env, if, name, run, uses (+5 more)

### Community 96 - "DeleteConfirmTest (модуль)"
Cohesion: 0.35
Nodes (4): DeletePreview, Effect, Info, DeleteConfirmTest

### Community 97 - "MonetaApp"
Cohesion: 0.21
Nodes (3): MonetaApp, Prefs, feeKey()

### Community 98 - "Classifier (модуль)"
Cohesion: 0.17
Nodes (10): TxKind, CASHBACK, FEE, PLAIN, REFUND, WITHDRAWAL, TxType, EXPENSE (+2 more)

### Community 100 - "PushLogScreen (модуль)"
Cohesion: 0.16
Nodes (12): PushStatus, InsightsScreen(), Compare(), Field(), kindLabel(), LogRow(), PushLogCardScreen(), PushLogScreen() (+4 more)

### Community 101 - "NewTripDialog"
Cohesion: 0.31
Nodes (4): Country, NewTripDialog(), pickDay(), TripDatesDialog()

### Community 102 - "KnowledgeBackup (модуль)"
Cohesion: 0.23
Nodes (5): KnowledgeBackup, Check, Entry, Manifest, Report

### Community 103 - "CollectionScreen (модуль)"
Cohesion: 0.33
Nodes (13): ColChip(), CollectionError(), CollectionList(), CollectionScreen(), day(), deltaColor(), fmtQty(), Head() (+5 more)

### Community 105 - "ScanScreen"
Cohesion: 0.26
Nodes (3): DupDecisions, ReceiptDupScreen(), Photo()

### Community 106 - "ReceiptItem"
Cohesion: 0.20
Nodes (5): ReceiptTables, ReceiptItem, save(), tripOfItem(), ReceiptsFromSheetTest

### Community 107 - "TravelStage3Test.kt"
Cohesion: 0.20
Nodes (3): isoOfFlag(), zonesOf(), TravelStage3Test

### Community 108 - "release-candidate.yml (модуль)"
Cohesion: 0.20
Nodes (10): GH_TOKEN, rc, environment, runs-on, steps, timeout-minutes, env, name (+2 more)

### Community 109 - "rollback.yml (модуль)"
Cohesion: 0.20
Nodes (10): default, description, type, dry_run, to, on, workflow_dispatch, description (+2 more)

### Community 110 - ".afterSave"
Cohesion: 0.17
Nodes (12): KnRule, RuleScope, Learning, Decision, ProductChoice, Report, RuleEngine, Decision (+4 more)

### Community 111 - "AppIcons.kt"
Cohesion: 0.17
Nodes (10): AppIconImage(), AppIconScreen(), IconCard(), IconPreview(), PreviewMode, HOME, LIST, LOCK (+2 more)

### Community 113 - "assertnotnull"
Cohesion: 0.18
Nodes (4): Appearance, HeaderArt, Art, HeaderArtTest

### Community 114 - "release-candidate.yml (модуль)"
Cohesion: 0.22
Nodes (9): with, cache-read-only, distribution, fetch-depth, java-version, name, path, ref (+1 more)

### Community 115 - "IconStudio"
Cohesion: 0.29
Nodes (3): StudioPrefs, IconStudio(), isCustom()

### Community 116 - "Basis"
Cohesion: 0.20
Nodes (10): Basis, GEMINI, GROUP, HISTORY, MANUAL, MERCHANT, NONE, RULE (+2 more)

### Community 119 - "MerchantName"
Cohesion: 0.16
Nodes (11): MerchantName, Status, AMBIGUOUS, CONFIRM, DAMAGED, KNOWN, MISSING, RECOGNIZED (+3 more)

### Community 120 - "PriceIntel (модуль)"
Cohesion: 0.25
Nodes (8): Status, DOWN, FIRST_IN_STORE, NEW_PRODUCT, NO_PRICE, SAME, UNKNOWN_PRODUCT, UP

### Community 121 - "Recurring"
Cohesion: 0.33
Nodes (5): Recurring, Suggestion, DueRecurringBanner(), RecurringDialog(), RecurringScreen()

### Community 124 - "ManualPurchaseScreen"
Cohesion: 0.43
Nodes (7): BackHandlerCompat(), ItemRow(), ManualPurchaseScreen(), num(), Pick, plain(), valid()

### Community 125 - "ColorEditor"
Cohesion: 0.21
Nodes (9): Hsl, Hsv, BasicHex(), color(), ColorEditor(), Seg(), SliderRow(), Swatches() (+1 more)

### Community 126 - ".onCreate"
Cohesion: 0.13
Nodes (7): MonetaTheme(), LockScreen(), OnboardingScreen(), SplashOverlay(), Tab, ZeniActivity, AuthenticationCallback

### Community 127 - "ScanScreen (модуль)"
Cohesion: 0.33
Nodes (6): RFilter, ALL, ARCHIVE, ERR, REVIEW, WORK

### Community 137 - "IconLook"
Cohesion: 0.25
Nodes (9): IconLook, argb(), autoGlyph(), backdropOf(), effShape(), effStyle(), IconStyleSettings(), LookIcon() (+1 more)

### Community 139 - "BudgetCard"
Cohesion: 0.43
Nodes (5): BudgetBar(), BudgetCard(), budgetColor(), BudgetDialog(), BudgetsScreen()

### Community 140 - "IconLibrary"
Cohesion: 0.18
Nodes (4): IconLibrary, Group, Item, IconStudioTest

### Community 141 - "groupVote"
Cohesion: 0.60
Nodes (5): GroupVote, groupVote(), Agree, Conflict, None

### Community 142 - ".deltas"
Cohesion: 0.18
Nodes (9): Analytics, Delta, Merchant, Summary, DateRange, AnalyticsScreen(), Card(), Stat() (+1 more)

### Community 143 - "CategoryStatus"
Cohesion: 0.50
Nodes (4): CategoryStatus, CONFIRM, KNOWN, PROPOSED

### Community 144 - "ProductStatus"
Cohesion: 0.50
Nodes (4): ProductStatus, AMBIGUOUS, KNOWN, NEW

### Community 145 - "AppearanceScreen"
Cohesion: 0.40
Nodes (8): AppearanceScreen(), HeaderArtCard(), Mini(), Preview(), Section(), Segmented(), ThemeCard(), Palette

### Community 147 - "SubMode"
Cohesion: 0.25
Nodes (6): SubMode, ASK, MERCHANT, NONE, RULES, TYPE

## Knowledge Gaps
- **162 isolated node(s):** `BAD_KEY`, `QUOTA`, `OVERLOADED`, `NETWORK`, `BAD_RESPONSE` (+157 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 513 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **47 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `CategoryEntity` connect `CategoryEntity` to `PushJournalTest.kt`, `База Room и журнал пушей`, `applicationprovider`, `assertnull`, `Строки таблицы и счета`, `groupVote`, `.deltas`, `TripEntity`, `SmartClassifier.kt`, `.restore`, `Обработка пушей`, `money`, `Pro-листы таблицы`, `AddScreen`, `TripDetail`, `Коллекция товаров`, `Доски (Boards)`, `Приёмка и сохранение чеков`, `BankTransferTest.kt`, `HomeScreen.kt`, `.resolve`, `OpConvert (модуль)`, `ContextClassificationTest (модуль)`, `Logic.kt`, `ThailandBankTest (модуль)`, `TravelReceiptTest (модуль)`, `SmartClassificationTest (модуль)`, `KnMerchant`, `BankSafetyTest (модуль)`, `TripRules`, `.build`, `LogicTest.kt`, `Integrity (модуль)`, `applicationprovider`, `ProSheetsTest`, `asserttrue`, `SmartReview.kt`, `QuickInput (модуль)`, `DeleteConfirmTest (модуль)`, `ReceiptItem`, `TravelStage3Test.kt`, `PushTest (модуль)`?**
  _High betweenness centrality (0.101) - this node is a cross-community bridge._
- **Are the 28 inferred relationships involving `OperationEntity` (e.g. with `.apply()` and `.r167_addItem_toBankLinkedReceipt_doesNotIncreaseCharge()`) actually correct?**
  _`OperationEntity` has 28 INFERRED edges - model-reasoned connections that need verification._
- **What connects `BAD_KEY`, `QUOTA`, `OVERLOADED` to the rest of the system?**
  _162 weakly-connected nodes found - possible missing edges._
- **Should `Синхронизация Google Sheets` be split into smaller, more focused modules?**
  _Cohesion score 0.05197368421052632 - nodes in this community are weakly interconnected._
- **Why does `OperationEntity` connect `OpConvert (модуль)` to `CategoryEntity`, `База Room и журнал пушей`, `applicationprovider`, `assertnull`, `Строки таблицы и счета`, `Дизайн-система и продавцы`, `Обработка пушей`, `.deltas`, `TripEntity`, `money`, `.restore`, `Pro-листы таблицы`, `TripDetail`, `Коллекция товаров`, `Доски (Boards)`, `Приёмка и сохранение чеков`, `HomeScreen.kt`, `ContextClassificationTest (модуль)`, `Logic.kt`, `ThailandBankTest (модуль)`, `DesignPolishTest (модуль)`, `TripRules`, `.build`, `LogicTest.kt`, `Integrity (модуль)`, `ReceiptSaver (модуль)`, `applicationprovider`, `ProSheetsTest`, `Progress (модуль)`, `asserttrue`, `QuickInput (модуль)`, `DeleteConfirmTest (модуль)`, `NewTripDialog`, `ReceiptItem`, `Recurring`?**
  _High betweenness centrality (0.088) - this node is a cross-community bridge._
- **Are the 31 inferred relationships involving `CategoryEntity` (e.g. with `.run()` and `pull()`) actually correct?**
  _`CategoryEntity` has 31 INFERRED edges - model-reasoned connections that need verification._
- **Should `CategoryEntity` be split into smaller, more focused modules?**
  _Cohesion score 0.09781420765027322 - nodes in this community are weakly interconnected._