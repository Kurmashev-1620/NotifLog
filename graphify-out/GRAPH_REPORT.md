# Graph Report - notiflog  (2026-12-15)

## Corpus Check
- 184 files · ~250,263 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 31 file(s) not represented in the graph (top: .xml 22, (none) 2, .properties 2)

## Summary
- 3417 nodes · 10852 edges · 152 communities (101 shown, 51 thin omitted)
- Extraction: 94% EXTRACTED · 6% INFERRED · 0% AMBIGUOUS · INFERRED: 690 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `050b8dac`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- Синхронизация Google Sheets
- OperationEntity
- startOfDay
- PushJournalTest.kt
- База Room и журнал пушей
- ScanScreen.kt
- applicationprovider
- .clear
- Импорт и аналитика
- ReceiptQueue
- Строки таблицы и счета
- Хранилище знаний
- Дизайн-система и продавцы
- Обработка пушей
- ReceiptScreen
- TripEntity
- SmartClassifier.kt
- .apply
- CandlesScreen
- WrappedScreen.kt
- Pro-листы таблицы
- AddScreen
- KnowledgeTest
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
- SecretStore
- KnRule
- Репозиторий знаний
- MerchantSelectorTest
- Классификатор
- ReceiptPlan.kt
- OpConvert (модуль)
- ContextClassificationTest (модуль)
- StatusScreen (модуль)
- .add
- ReceiptQueue
- money
- .restore
- CatIcon
- AppDb
- ManualPurchase (модуль)
- ThailandBankTest (модуль)
- Boards (модуль)
- PriceIntel (модуль)
- TravelReceiptTest (модуль)
- SmartClassificationTest (модуль)
- .check
- AccountMatch (модуль)
- CollectionScreenTest (модуль)
- ReceiptAi
- PriceDiscountTest (модуль)
- DesignPolishTest (модуль)
- BankSafetyTest (модуль)
- TripRules
- ReceiptQueue.kt
- jsonobject
- .cards
- ReceiptMath
- PriceIntelTest (модуль)
- asserttrue
- LogicTest.kt
- Rates (модуль)
- Integrity (модуль)
- Seed
- MonetaWidget.kt
- MerchantTypes
- ReceiptSaver (модуль)
- FullRestoreTest.kt
- SyncWorker
- AppIcons
- ci.yml (модуль)
- release.yml (модуль)
- release.yml (модуль)
- Progress (модуль)
- PurposeDailyTest.kt
- AppRoot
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
- TxType
- KeepAliveService
- PushLogScreen (модуль)
- assertnull
- KnowledgeBackup (модуль)
- CollectionScreen (модуль)
- ReceiptEntity
- ReceiptItem
- TravelStage3Test.kt
- release-candidate.yml (модуль)
- rollback.yml (модуль)
- .afterSave
- AppIcons.kt
- IconStudio.kt
- assertnotnull
- release-candidate.yml (модуль)
- DeleteAccount.kt
- PushLogEntity
- Analysis (модуль)
- MerchantName
- PriceIntel (модуль)
- Recurring
- .onCreate
- .clear
- ManualPurchaseScreen
- Export
- .onCreate
- ScanScreen (модуль)
- ReceiptDateTest.kt
- dayTitle
- AppIconTest.kt
- SourceRuleEntity
- ZeniScreens.kt
- BudgetCard
- IconLook
- PeriodType
- .deltas
- Group
- Fail
- TripSheet
- SubMode
- State
- .keepsDaysWeeksMonths
- .build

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
10. `ReceiptAi` - 51 edges

## Surprising Connections (you probably didn't know these)
- `AddScreen()` --calls--> `isExpression()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/AddScreen.kt → moneta/src/main/java/com/kurmashev/moneta/data/Logic.kt
- `mixedTrips()` --references--> `ReceiptItem`  [EXTRACTED]
  moneta/src/main/java/com/kurmashev/moneta/receipt/ReceiptPlan.kt → moneta/src/main/java/com/kurmashev/moneta/receipt/ReceiptAi.kt
- `itemKey()` --references--> `ReceiptItem`  [EXTRACTED]
  moneta/src/main/java/com/kurmashev/moneta/ui/SmartReview.kt → moneta/src/main/java/com/kurmashev/moneta/receipt/ReceiptAi.kt
- `ScanScreen()` --calls--> `dayTitle()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/ScanScreen.kt → moneta/src/main/java/com/kurmashev/moneta/data/Logic.kt
- `ScanScreen()` --calls--> `money()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/ScanScreen.kt → moneta/src/main/java/com/kurmashev/moneta/data/Logic.kt

## Import Cycles
- None detected.

## Communities (152 total, 51 thin omitted)

### Community 0 - "Синхронизация Google Sheets"
Cohesion: 0.05
Nodes (22): await(), GoogleAuth, baseAmount(), create(), email(), ensureLayout(), ensureSpreadsheet(), info() (+14 more)

### Community 1 - "OperationEntity"
Cohesion: 0.15
Nodes (15): Content, Budgets, BudgetState, AccountEntity, BudgetEntity, CategoryEntity, MerchantRuleEntity, OperationEntity (+7 more)

### Community 2 - "startOfDay"
Cohesion: 0.11
Nodes (15): OpType, Source, range(), startOfDay(), ZeniInsights, Insight, Kind, AVG_PURCHASE (+7 more)

### Community 7 - ".clear"
Cohesion: 0.15
Nodes (14): Daily, Cell, Day, Line, Mode, ACTIVITY, INCOME, OPS (+6 more)

### Community 8 - "Импорт и аналитика"
Cohesion: 0.10
Nodes (7): ImpOp, ImportParser, ImportResult, ImpTransfer, ParsedImport, XlsxReader, ImportTest

### Community 9 - "ReceiptQueue"
Cohesion: 0.16
Nodes (5): ReceiptImage, Added, Duplicate, Ok, Similar

### Community 10 - "Строки таблицы и счета"
Cohesion: 0.14
Nodes (4): push(), SheetRows, CatStats, GoogleTest

### Community 12 - "Дизайн-система и продавцы"
Cohesion: 0.12
Nodes (18): AppIconScreen(), DeleteOperationDialog(), fabVisible(), Haptic, Motion, pressable(), Z, ZC (+10 more)

### Community 13 - "Обработка пушей"
Cohesion: 0.09
Nodes (11): PushItemEntity, Parsed, PushProcessor, Reparsed, Trace, TripChoice, Auto, Picked (+3 more)

### Community 14 - "ReceiptScreen"
Cohesion: 0.27
Nodes (9): Counter(), KeyDialog(), KeySetup(), Photo(), progressLine(), ReceiptRow(), ReceiptScreen(), receiptStatusText() (+1 more)

### Community 15 - "TripEntity"
Cohesion: 0.16
Nodes (8): TripStats, Summary, TripStatus, State, ACTIVE, FINISHED, PLANNED, tripDays()

### Community 16 - "SmartClassifier.kt"
Cohesion: 0.08
Nodes (44): Basis, GEMINI, GROUP, HISTORY, MANUAL, MERCHANT, NONE, RULE (+36 more)

### Community 18 - "CandlesScreen"
Cohesion: 0.19
Nodes (9): Candle, Candles, RateBook, CandleChart(), CandlesScreen(), Cell(), StatLine(), usd() (+1 more)

### Community 20 - "Pro-листы таблицы"
Cohesion: 0.13
Nodes (3): Pro, Calc, ProSheetsTest

### Community 21 - "AddScreen"
Cohesion: 0.12
Nodes (23): fullName(), AddScreen(), BasicField(), CalculatorDialog(), CatCell(), CategoryPicker(), DateChip(), HeadTab() (+15 more)

### Community 23 - "TripDetail"
Cohesion: 0.16
Nodes (20): Country, TripEntity, rootMap(), tripDates(), tripTitle(), ActionRow(), AttachOps(), ExclusionsDialog() (+12 more)

### Community 24 - "Коллекция товаров"
Cohesion: 0.14
Nodes (12): KnMerchantAlias, KnProduct, ZeniCollection, Price, ProductCard, ProductRow, Stats, StoreCard (+4 more)

### Community 25 - "Сопоставление текста"
Cohesion: 0.11
Nodes (14): KnText, Measures, MerchantMatcher, Match, Ambiguous, Known, New, Query (+6 more)

### Community 26 - "Доски (Boards)"
Cohesion: 0.18
Nodes (4): Board, Boards, Input, ChartSpec

### Community 27 - "Тесты знаний"
Cohesion: 0.11
Nodes (6): ControlTotals, MigrationGuard, Gen, Report, Callback, Callback

### Community 28 - "SmartClassification171Test.kt"
Cohesion: 0.24
Nodes (3): Doc, ItemMoney, SmartClassification171Test

### Community 31 - "Приёмка и сохранение чеков"
Cohesion: 0.14
Nodes (6): Outcome, AlreadySaved, Error, Saved, AcceptanceTest, Callback

### Community 33 - "Безопасность копий"
Cohesion: 0.18
Nodes (5): BackupSafety, Counts, Head, Slot, BackupSafetyTest

### Community 34 - "HomeScreen.kt"
Cohesion: 0.09
Nodes (27): moneyShort(), CategoryScreen(), SortToggle(), agoShort(), BarHint, CategoryRow(), CatSlice, Chip() (+19 more)

### Community 35 - "SecretStore"
Cohesion: 0.16
Nodes (6): SecretStore, State, ENCRYPTED, NONE, PLAIN_FALLBACK, UNREADABLE

### Community 36 - "KnRule"
Cohesion: 0.10
Nodes (16): KnLog, KnRule, KnStatus, KnTaxon, RuleScope, RuleEngine, Decision, Apply (+8 more)

### Community 38 - "MerchantSelectorTest"
Cohesion: 0.13
Nodes (10): MerchantDirectory, Entry, Source, BANK, HISTORY, KNOWN, MerchantPick, MerchantPicker() (+2 more)

### Community 39 - "Классификатор"
Cohesion: 0.13
Nodes (3): Classifier, ClassifierTest, KindsTest

### Community 40 - "ReceiptPlan.kt"
Cohesion: 0.29
Nodes (8): build(), Line, mixedTrips(), Mode, CATEGORIES, ITEMS, ONE, plain()

### Community 41 - "OpConvert (модуль)"
Cohesion: 0.16
Nodes (4): TransferEntity, OpConvert, Preview, OpConvertTest

### Community 43 - "StatusScreen (модуль)"
Cohesion: 0.13
Nodes (13): ago(), Group(), KnowledgeBlock(), Line(), Lvl, BAD, OK, WARN (+5 more)

### Community 46 - "money"
Cohesion: 0.09
Nodes (25): clean(), Currency, CustomPeriod, isExpression(), money(), moneyRaw(), orderByUsage(), Privacy (+17 more)

### Community 48 - "CatIcon"
Cohesion: 0.14
Nodes (13): AccountKind, DeletedAccountsDialog(), restoreAccount(), AccountGroups, AccountRow(), AccountsScreen(), dayShort(), Empty() (+5 more)

### Community 49 - "AppDb"
Cohesion: 0.22
Nodes (8): AppDb, KnMerchant, Knowledge, MerchantIdentity, Candidate, Resolution, MerchantProfileSheet(), pickMerchant()

### Community 50 - "ManualPurchase (модуль)"
Cohesion: 0.14
Nodes (9): newId(), ManualPurchase, Line, Match, Plan, Result, Error, Saved (+1 more)

### Community 51 - "ThailandBankTest (модуль)"
Cohesion: 0.18
Nodes (3): Info, ReceiptBankMatch, ThailandBankTest

### Community 52 - "Boards (модуль)"
Cohesion: 0.10
Nodes (20): Area, NumFmt, St, BOLD, CARD, CARD_LABEL, CARD_SUB, CARD_VALUE (+12 more)

### Community 53 - "PriceIntel (модуль)"
Cohesion: 0.18
Nodes (13): PriceIntel, Assortment, Check, Delta, Dir, DOWN, SAME, UP (+5 more)

### Community 56 - ".check"
Cohesion: 0.32
Nodes (7): KnIntegrity, Counts, Issue, Level, ERROR, OK, WARN

### Community 57 - "AccountMatch (модуль)"
Cohesion: 0.15
Nodes (8): AccountMatch, Hit, PushRouting, Decision, Op, Review, Transfer, AuditTest

### Community 58 - "CollectionScreenTest (модуль)"
Cohesion: 0.16
Nodes (4): ColChip(), CollectionData, CollectionList(), CollectionScreenTest

### Community 59 - "ReceiptAi"
Cohesion: 0.14
Nodes (7): ReceiptAi, AiException, Result, Stats, Tree, ReceiptData, ReceiptTest

### Community 61 - "DesignPolishTest (модуль)"
Cohesion: 0.17
Nodes (5): balanceSteps(), BalStep, GroupDigits, OffsetMapping, DesignPolishTest

### Community 63 - "TripRules"
Cohesion: 0.18
Nodes (7): TripRules, Exclusions, Mode, AUTO, MANUAL, SMART, Suggestion

### Community 66 - ".cards"
Cohesion: 0.14
Nodes (12): Wrapped, Card, Period, Span, ALL, DAY, MONTH, QUARTER (+4 more)

### Community 67 - "ReceiptMath"
Cohesion: 0.16
Nodes (8): Currency, ReceiptMath, Check, Option, Status, AMBIGUOUS, MISMATCH, OK

### Community 69 - "asserttrue"
Cohesion: 0.06
Nodes (6): AccountsV9Test, Callback, Block5Test, InsightsTest, ProgressWrappedTest, WrappedPeriodsTest

### Community 70 - "LogicTest.kt"
Cohesion: 0.18
Nodes (8): calc(), evalExpr(), BudgetTest, CalcTest, CandlesTest, LogicTest, SubcategoryTest, TripTablesTest

### Community 72 - "Integrity (модуль)"
Cohesion: 0.16
Nodes (8): Integrity, Issue, Level, ERROR, INFO, OK, WARN, Money

### Community 75 - "MerchantTypes"
Cohesion: 0.14
Nodes (14): MerchantTypes, Ctx, CLOTHING, COSMETICS, ELECTRONICS, FOOD_SERVICE, GROCERY, OTHER (+6 more)

### Community 76 - "ReceiptSaver (модуль)"
Cohesion: 0.23
Nodes (6): ReceiptSaver, AddPlan, DeletePlan, Draft, RemovePlan, SavedReceipt()

### Community 78 - "SyncWorker"
Cohesion: 0.16
Nodes (5): SyncWorker, GoogleScreen(), Info(), PreviewBlock(), hasPushAccess()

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

### Community 84 - "PurposeDailyTest.kt"
Cohesion: 0.17
Nodes (3): Purpose, PurposeDialog(), PurposeDailyTest

### Community 85 - "AppRoot"
Cohesion: 0.24
Nodes (11): WrappedScreen(), AppRoot(), CalChip(), DailyScreen(), FinCalendarScreen(), GameSettingsCard(), Legend(), ProgressScreen() (+3 more)

### Community 87 - "Theme (модуль)"
Cohesion: 0.10
Nodes (4): PreviewPlaces(), C, icon(), MonetaTheme()

### Community 88 - "release-candidate.yml (модуль)"
Cohesion: 0.13
Nodes (14): concurrency, cancel-in-progress, group, ref, jobs, name, on, workflow_dispatch (+6 more)

### Community 89 - "SmartReview.kt"
Cohesion: 0.24
Nodes (13): ZeniSheet(), BulkCard(), CheckNewSheet(), ItemDetails(), itemKey(), MathCard(), ProposalCard(), ProposalStyle (+5 more)

### Community 90 - "CustomIcons.kt"
Cohesion: 0.09
Nodes (11): Art, ArtIcon(), CustomIcon(), IconFiles, L, path(), WalletRedMint(), chooseMath() (+3 more)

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
Cohesion: 0.31
Nodes (4): DeletePreview, Effect, Info, DeleteConfirmTest

### Community 97 - "MonetaApp"
Cohesion: 0.21
Nodes (3): MonetaApp, Prefs, feeKey()

### Community 98 - "TxType"
Cohesion: 0.10
Nodes (12): TxKind, CASHBACK, FEE, PLAIN, REFUND, WITHDRAWAL, TxType, EXPENSE (+4 more)

### Community 100 - "PushLogScreen (модуль)"
Cohesion: 0.30
Nodes (10): PushStatus, Compare(), Field(), kindLabel(), LogRow(), PushLogCardScreen(), PushLogScreen(), shownStatus() (+2 more)

### Community 102 - "KnowledgeBackup (модуль)"
Cohesion: 0.32
Nodes (5): KnowledgeBackup, Check, Entry, Manifest, Report

### Community 103 - "CollectionScreen (модуль)"
Cohesion: 0.31
Nodes (11): CollectionError(), CollectionScreen(), day(), deltaColor(), deltaLine(), fmtQty(), Head(), KV() (+3 more)

### Community 105 - "ReceiptEntity"
Cohesion: 0.16
Nodes (9): DupDecisions, ReceiptEntity, ReceiptDup, Level, LIKELY, POSSIBLE, Match, Pair2 (+1 more)

### Community 106 - "ReceiptItem"
Cohesion: 0.14
Nodes (5): Preview, ReceiptTables, lastCategory(), ReceiptItem, ReceiptsFromSheetTest

### Community 108 - "release-candidate.yml (модуль)"
Cohesion: 0.20
Nodes (10): GH_TOKEN, rc, environment, runs-on, steps, timeout-minutes, env, name (+2 more)

### Community 109 - "rollback.yml (модуль)"
Cohesion: 0.20
Nodes (10): default, description, type, dry_run, to, on, workflow_dispatch, description (+2 more)

### Community 110 - ".afterSave"
Cohesion: 0.33
Nodes (4): Learning, Decision, ProductChoice, Report

### Community 111 - "AppIcons.kt"
Cohesion: 0.18
Nodes (9): AppIconImage(), IconCard(), IconPreview(), PreviewMode, HOME, LIST, LOCK, SPLASH (+1 more)

### Community 112 - "IconStudio.kt"
Cohesion: 0.05
Nodes (3): SparkMode, SaveBanner(), SummaryRow()

### Community 113 - "assertnotnull"
Cohesion: 0.09
Nodes (14): AppearanceScreen(), HeaderArtCard(), Mini(), Preview(), Section(), Segmented(), ThemeCard(), Appearance (+6 more)

### Community 114 - "release-candidate.yml (модуль)"
Cohesion: 0.22
Nodes (9): with, cache-read-only, distribution, fetch-depth, java-version, name, path, ref (+1 more)

### Community 116 - "DeleteAccount.kt"
Cohesion: 0.24
Nodes (4): Choice(), DeleteAccountFlow(), SwipeToConfirm(), Warn()

### Community 117 - "PushLogEntity"
Cohesion: 0.21
Nodes (3): PushLinkEntity, PushLogEntity, TransferRouteEntity

### Community 119 - "MerchantName"
Cohesion: 0.13
Nodes (11): MerchantName, Status, AMBIGUOUS, CONFIRM, DAMAGED, KNOWN, MISSING, RECOGNIZED (+3 more)

### Community 120 - "PriceIntel (модуль)"
Cohesion: 0.25
Nodes (8): Status, DOWN, FIRST_IN_STORE, NEW_PRODUCT, NO_PRICE, SAME, UNKNOWN_PRODUCT, UP

### Community 121 - "Recurring"
Cohesion: 0.42
Nodes (6): RecurringEntity, Recurring, Suggestion, DueRecurringBanner(), RecurringDialog(), RecurringScreen()

### Community 124 - "ManualPurchaseScreen"
Cohesion: 0.43
Nodes (7): BackHandlerCompat(), ItemRow(), ManualPurchaseScreen(), num(), Pick, plain(), valid()

### Community 126 - ".onCreate"
Cohesion: 0.09
Nodes (7): isTab(), LockScreen(), OnboardingScreen(), SplashOverlay(), Tab, ZeniActivity, AuthenticationCallback

### Community 127 - "ScanScreen (модуль)"
Cohesion: 0.33
Nodes (6): RFilter, ALL, ARCHIVE, ERR, REVIEW, WORK

### Community 129 - "dayTitle"
Cohesion: 0.47
Nodes (8): dayTitle(), CategoryChips(), ConvertOpDialog(), ConvertTransferDialog(), Frame(), PreviewBlock(), rateLine(), ZeniFilterChip()

### Community 137 - "SourceRuleEntity"
Cohesion: 0.39
Nodes (3): SourceRuleEntity, Importer, OldLinks

### Community 138 - "ZeniScreens.kt"
Cohesion: 0.10
Nodes (6): AchievementCard(), achievementIcon(), dayWord(), rarityColor(), Stat(), UnlockDialog()

### Community 139 - "BudgetCard"
Cohesion: 0.43
Nodes (5): BudgetBar(), BudgetCard(), budgetColor(), BudgetDialog(), BudgetsScreen()

### Community 140 - "IconLook"
Cohesion: 0.06
Nodes (28): Contrast, Hsl, Hsv, IconLook, IconLibrary, Group, Item, StudioPrefs (+20 more)

### Community 141 - "PeriodType"
Cohesion: 0.25
Nodes (7): PeriodType, DAY, MONTH, PERIOD, WEEK, YEAR, label()

### Community 142 - ".deltas"
Cohesion: 0.31
Nodes (5): Analytics, Delta, Merchant, Summary, DateRange

### Community 143 - "Group"
Cohesion: 0.25
Nodes (8): Group, AVAILABLE, CRYPTO, DEBT, INVEST, OTHER, SAVINGS, UNKNOWN

### Community 145 - "Fail"
Cohesion: 0.29
Nodes (7): Fail, BAD_KEY, BAD_RESPONSE, MODEL, NETWORK, OVERLOADED, QUOTA

### Community 146 - "TripSheet"
Cohesion: 0.47
Nodes (4): ReceiptTripCard(), TripRow(), TripSheet(), tripStateColor()

### Community 147 - "SubMode"
Cohesion: 0.25
Nodes (6): SubMode, ASK, MERCHANT, NONE, RULES, TYPE

### Community 148 - "State"
Cohesion: 0.40
Nodes (5): State, EMPTY, FUTURE, NO_SPEND, RECORDED

## Knowledge Gaps
- **162 isolated node(s):** `BAD_KEY`, `QUOTA`, `OVERLOADED`, `NETWORK`, `BAD_RESPONSE` (+157 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 513 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **51 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `CategoryEntity` connect `OperationEntity` to `dayTitle`, `startOfDay`, `PushJournalTest.kt`, `База Room и журнал пушей`, `applicationprovider`, `.clear`, `Строки таблицы и счета`, `IconLook`, `Обработка пушей`, `.deltas`, `SmartClassifier.kt`, `.apply`, `Pro-листы таблицы`, `AddScreen`, `.build`, `TripDetail`, `Коллекция товаров`, `Доски (Boards)`, `Приёмка и сохранение чеков`, `BankTransferTest.kt`, `HomeScreen.kt`, `MerchantSelectorTest`, `OpConvert (модуль)`, `ContextClassificationTest (модуль)`, `money`, `.restore`, `AppDb`, `ManualPurchase (модуль)`, `ThailandBankTest (модуль)`, `TravelReceiptTest (модуль)`, `SmartClassificationTest (модуль)`, `.check`, `BankSafetyTest (модуль)`, `TripRules`, `.cards`, `asserttrue`, `LogicTest.kt`, `FullRestoreTest.kt`, `PurposeDailyTest.kt`, `SmartReview.kt`, `QuickInput (модуль)`, `DeleteConfirmTest (модуль)`, `assertnull`, `ReceiptItem`, `TravelStage3Test.kt`, `MerchantName`?**
  _High betweenness centrality (0.107) - this node is a cross-community bridge._
- **Are the 28 inferred relationships involving `OperationEntity` (e.g. with `.apply()` and `.r167_addItem_toBankLinkedReceipt_doesNotIncreaseCharge()`) actually correct?**
  _`OperationEntity` has 28 INFERRED edges - model-reasoned connections that need verification._
- **What connects `BAD_KEY`, `QUOTA`, `OVERLOADED` to the rest of the system?**
  _162 weakly-connected nodes found - possible missing edges._
- **Should `Синхронизация Google Sheets` be split into smaller, more focused modules?**
  _Cohesion score 0.050284031138228484 - nodes in this community are weakly interconnected._
- **Why does `AppDb` connect `AppDb` to `OperationEntity`, `SourceRuleEntity`, `Хранилище знаний`, `Обработка пушей`, `AppDb.kt`, `SmartClassifier.kt`, `KnowledgeTest`, `TripDetail`, `Коллекция товаров`, `Тесты знаний`, `KnRule`, `MerchantSelectorTest`, `OpConvert (модуль)`, `FullRestoreTest.kt`, `MonetaApp`, `ReceiptEntity`, `ReceiptItem`, `.afterSave`, `PushLogEntity`, `MerchantName`, `Recurring`?**
  _High betweenness centrality (0.071) - this node is a cross-community bridge._
- **Are the 31 inferred relationships involving `CategoryEntity` (e.g. with `.run()` and `pull()`) actually correct?**
  _`CategoryEntity` has 31 INFERRED edges - model-reasoned connections that need verification._
- **Should `startOfDay` be split into smaller, more focused modules?**
  _Cohesion score 0.11333333333333333 - nodes in this community are weakly interconnected._