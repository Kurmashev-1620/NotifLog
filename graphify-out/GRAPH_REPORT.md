# Graph Report - notiflog  (2026-12-15)

## Corpus Check
- 183 files · ~248,832 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 31 file(s) not represented in the graph (top: .xml 22, (none) 2, .properties 2)

## Summary
- 3390 nodes · 10777 edges · 155 communities (97 shown, 58 thin omitted)
- Extraction: 94% EXTRACTED · 6% INFERRED · 0% AMBIGUOUS · INFERRED: 692 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `c84eb940`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- Синхронизация Google Sheets
- OperationEntity
- LookIcon
- .handle
- База Room и журнал пушей
- ScanScreen.kt
- PrefsBackup
- assertnull
- Импорт и аналитика
- ReceiptQueue
- Строки таблицы и счета
- Хранилище знаний
- Дизайн-система и продавцы
- Обработка пушей
- money
- TripDetail
- SmartClassifier.kt
- .restore
- CandlesScreen.kt
- Pro-листы таблицы
- SaveFeedback.kt
- ReceiptItem
- Коллекция товаров
- Сопоставление текста
- Доски (Boards)
- Тесты знаний
- ReceiptAi
- Чеки в поездках
- Формат Pro-листов
- Приёмка и сохранение чеков
- ZeniActivity.kt
- Безопасность копий
- Экраны бюджетов
- Иконки приложения
- KnRule
- Репозиторий знаний
- .resolve
- Классификатор
- TripEntity
- OpConvert (модуль)
- ContextClassificationTest (модуль)
- StatusScreen (модуль)
- MerchantRuleEntity
- AddScreen
- Candles (модуль)
- ReceiptDup
- CatIcon
- AppDb
- ManualPurchase (модуль)
- ThailandBankTest (модуль)
- Boards (модуль)
- PriceIntel (модуль)
- TravelReceiptTest (модуль)
- SmartClassificationTest (модуль)
- SecretStore
- AccountMatch (модуль)
- CollectionScreenTest (модуль)
- ReceiptAi
- PriceDiscountTest (модуль)
- DesignPolishTest (модуль)
- BankSafetyTest (модуль)
- ScanScreen.kt
- ReceiptQueue.kt
- Purpose (модуль)
- BankFxTest (модуль)
- .apply
- PriceIntelTest (модуль)
- InsightsTest (модуль)
- LogicTest.kt
- Rates (модуль)
- Integrity (модуль)
- SyncWorker (модуль)
- MonetaWidget (модуль)
- MerchantIdentity (модуль)
- ReceiptSaver (модуль)
- applicationprovider
- ProgressWrappedTest (модуль)
- AccountsV9Test.kt
- ci.yml (модуль)
- release.yml (модуль)
- release.yml (модуль)
- Progress (модуль)
- .cards
- PushListener.kt
- KeepAliveService (модуль)
- Theme (модуль)
- release-candidate.yml (модуль)
- SmartReview.kt
- CustomIcons.kt
- ReceiptImage.kt
- ci.yml (модуль)
- QuickInput (модуль)
- rollback.yml (модуль)
- rollback.yml (модуль)
- DeleteConfirmTest (модуль)
- runblocking
- Classifier (модуль)
- FullRestoreTest.kt
- PushLogScreen (модуль)
- Recurring (модуль)
- KnowledgeBackup (модуль)
- CollectionScreen (модуль)
- ScanScreen
- ReceiptPlan (модуль)
- TravelStage3Test.kt
- release-candidate.yml (модуль)
- rollback.yml (модуль)
- Budgets (модуль)
- AppIcons.kt
- IconStudio.kt
- assertnotnull
- release-candidate.yml (модуль)
- IconStudio
- jsonobject
- RestoreIssues (модуль)
- Analysis (модуль)
- MerchantIdentity (модуль)
- PriceIntel (модуль)
- startOfDay
- PushTest (модуль)
- GameBlockTest
- ManualPurchaseScreen
- ColorEditor
- .onCreate
- ScanScreen (модуль)
- ClassifierTest (модуль)
- AcceptanceTest (модуль)
- ThemesTest.kt
- IconLook
- IconLibrary
- PurposeDailyTest.kt
- .deltas
- Basis
- Classifier
- AppearanceScreen
- Fx
- SubMode
- OffsetMapping
- AnalyticsScreen
- BudgetCard
- withtransaction
- groupVote
- CategoryStatus
- ProductStatus

## God Nodes (most connected - your core abstractions)
1. `MonetaDao` - 174 edges
2. `OperationEntity` - 133 edges
3. `CategoryEntity` - 125 edges
4. `AccountEntity` - 107 edges
5. `ReceiptEntity` - 83 edges
6. `money()` - 73 edges
7. `ReceiptItem` - 71 edges
8. `AppDb` - 53 edges
9. `MonetaApp` - 52 edges
10. `KnowledgeDao` - 51 edges

## Surprising Connections (you probably didn't know these)
- `CatIcon()` --calls--> `isCustomIcon()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/HomeScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/CustomIcons.kt
- `AppearanceScreen()` --calls--> `AppIconImage()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/AppearanceScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/AppIcons.kt
- `AppearanceScreen()` --calls--> `IconStyleSettings()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/AppearanceScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/IconStudio.kt
- `AppRoot()` --calls--> `AppearanceScreen()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/ZeniActivity.kt → moneta/src/main/java/com/kurmashev/moneta/ui/AppearanceScreen.kt
- `Preview()` --calls--> `CatIcon()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/AppearanceScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/HomeScreen.kt

## Import Cycles
- None detected.

## Communities (155 total, 58 thin omitted)

### Community 0 - "Синхронизация Google Sheets"
Cohesion: 0.05
Nodes (22): await(), GoogleAuth, baseAmount(), create(), email(), ensureLayout(), ensureSpreadsheet(), info() (+14 more)

### Community 1 - "OperationEntity"
Cohesion: 0.16
Nodes (14): Budgets, BudgetState, BudgetEntity, CategoryEntity, OperationEntity, OpType, RateEntity, ReceiptStatus (+6 more)

### Community 2 - "LookIcon"
Cohesion: 0.24
Nodes (10): Contrast, argb(), autoGlyph(), backdropOf(), effShape(), effStyle(), IconStyleSettings(), LookIcon() (+2 more)

### Community 3 - ".handle"
Cohesion: 0.06
Nodes (8): ControlTotals, MigrationGuard, Gen, Report, rateText(), BankTransferTest, PushJournalTest, Callback

### Community 5 - "ScanScreen.kt"
Cohesion: 0.17
Nodes (4): MonetaApp, Prefs, MerchantField(), hasPushAccess()

### Community 7 - "assertnull"
Cohesion: 0.06
Nodes (35): Daily, Cell, Day, Line, Mode, ACTIVITY, INCOME, OPS (+27 more)

### Community 8 - "Импорт и аналитика"
Cohesion: 0.07
Nodes (9): Export, ImpOp, ImportParser, ImportResult, ImpTransfer, ParsedImport, XlsxReader, ImportTest (+1 more)

### Community 9 - "ReceiptQueue"
Cohesion: 0.20
Nodes (6): ReceiptQueue, Added, Duplicate, Ok, Similar, ReceiptScreen()

### Community 10 - "Строки таблицы и счета"
Cohesion: 0.12
Nodes (4): SheetRows, CatStats, TripSheet, GoogleTest

### Community 12 - "Дизайн-система и продавцы"
Cohesion: 0.11
Nodes (16): clean(), AppIconScreen(), DeleteOperationDialog(), fabVisible(), Haptic, Motion, pressable(), Z (+8 more)

### Community 13 - "Обработка пушей"
Cohesion: 0.12
Nodes (9): PushItemEntity, PushProcessor, Reparsed, Trace, TripChoice, Auto, Picked, InboxCard() (+1 more)

### Community 14 - "money"
Cohesion: 0.12
Nodes (24): money(), signedMoney(), startOfDay(), AccountScreen(), BalanceSpark(), dayLabel(), MiniStat(), Keypad() (+16 more)

### Community 15 - "TripDetail"
Cohesion: 0.13
Nodes (19): Country, ReceiptTripCard(), tripDates(), TripRow(), TripSheet(), tripStateColor(), tripTitle(), ActionRow() (+11 more)

### Community 16 - "SmartClassifier.kt"
Cohesion: 0.19
Nodes (21): classify(), compatible(), contextCategory(), d(), Hint, hintFor(), hints(), MerchantHint (+13 more)

### Community 17 - ".restore"
Cohesion: 0.11
Nodes (4): TransferEntity, balances(), pull(), push()

### Community 18 - "CandlesScreen.kt"
Cohesion: 0.10
Nodes (8): SparkMode, CandleChart(), CandlesScreen(), Cell(), label(), StatLine(), usd(), usdShort()

### Community 20 - "Pro-листы таблицы"
Cohesion: 0.09
Nodes (11): Pro, Calc, Group, AVAILABLE, CRYPTO, DEBT, INVEST, OTHER (+3 more)

### Community 21 - "SaveFeedback.kt"
Cohesion: 0.07
Nodes (8): Settings, SaveSummary, Lines, SaveBanner(), SaveFeedback, Event, SaveSound, SummaryRow()

### Community 22 - "ReceiptItem"
Cohesion: 0.14
Nodes (7): Preview, ReceiptTables, ReceiptItem, save(), tripOfItem(), itemKey(), ReceiptsFromSheetTest

### Community 24 - "Коллекция товаров"
Cohesion: 0.15
Nodes (11): KnProduct, ZeniCollection, Price, ProductCard, ProductRow, Stats, StoreCard, StoreCmp (+3 more)

### Community 25 - "Сопоставление текста"
Cohesion: 0.12
Nodes (14): KnText, Measures, MerchantMatcher, Match, Ambiguous, Known, New, Query (+6 more)

### Community 26 - "Доски (Boards)"
Cohesion: 0.16
Nodes (7): Area, Board, Boards, Input, ChartSpec, NumFmt, Styled

### Community 27 - "Тесты знаний"
Cohesion: 0.11
Nodes (3): KnowledgeTest, Callback, Callback

### Community 28 - "ReceiptAi"
Cohesion: 0.07
Nodes (13): Currency, ReceiptMath, Check, Doc, ItemMoney, Option, Status, AMBIGUOUS (+5 more)

### Community 29 - "Чеки в поездках"
Cohesion: 0.16
Nodes (9): TripRules, Exclusions, Mode, AUTO, MANUAL, SMART, Suggestion, ExclusionsDialog() (+1 more)

### Community 31 - "Приёмка и сохранение чеков"
Cohesion: 0.14
Nodes (6): Backup, Outcome, AlreadySaved, Error, Saved, AcceptanceTest

### Community 32 - "ZeniActivity.kt"
Cohesion: 0.12
Nodes (4): isTab(), LockScreen(), OnboardingScreen(), SplashOverlay()

### Community 33 - "Безопасность копий"
Cohesion: 0.18
Nodes (5): BackupSafety, Counts, Head, Slot, BackupSafetyTest

### Community 34 - "Экраны бюджетов"
Cohesion: 0.09
Nodes (28): moneyShort(), CategoryScreen(), SortToggle(), agoShort(), BarHint, CategoryRow(), CatSlice, Chip() (+20 more)

### Community 35 - "Иконки приложения"
Cohesion: 0.19
Nodes (3): AppIcons, Variant, AppIconTest

### Community 36 - "KnRule"
Cohesion: 0.08
Nodes (26): KnLog, KnMerchantAlias, KnProductAlias, KnRule, KnStatus, KnTaxon, RuleScope, KnIntegrity (+18 more)

### Community 38 - ".resolve"
Cohesion: 0.10
Nodes (13): MerchantDirectory, Entry, Source, BANK, HISTORY, KNOWN, MerchantName, ReceiptMerchant (+5 more)

### Community 40 - "TripEntity"
Cohesion: 0.18
Nodes (9): TripEntity, TripStats, Summary, TripStatus, State, ACTIVE, FINISHED, PLANNED (+1 more)

### Community 41 - "OpConvert (модуль)"
Cohesion: 0.13
Nodes (7): OpConvert, Preview, PushLinkEntity, PushLogEntity, TransferRouteEntity, shownStatus(), OpConvertTest

### Community 43 - "StatusScreen (модуль)"
Cohesion: 0.14
Nodes (13): ago(), Group(), KnowledgeBlock(), Line(), Lvl, BAD, OK, WARN (+5 more)

### Community 44 - "MerchantRuleEntity"
Cohesion: 0.17
Nodes (7): Content, MerchantRuleEntity, SourceRuleEntity, Importer, OldLinks, RuleIssues, Issue

### Community 45 - "AddScreen"
Cohesion: 0.09
Nodes (24): Currency, CustomPeriod, fullName(), isExpression(), orderByUsage(), Privacy, symbol(), AddScreen() (+16 more)

### Community 46 - "Candles (модуль)"
Cohesion: 0.17
Nodes (9): Candle, Candles, RateBook, PeriodType, DAY, MONTH, PERIOD, WEEK (+1 more)

### Community 47 - "ReceiptDup"
Cohesion: 0.19
Nodes (8): DupDecisions, ReceiptEntity, ReceiptDup, Level, LIKELY, POSSIBLE, Match, Pair2

### Community 48 - "CatIcon"
Cohesion: 0.13
Nodes (18): AccountKind, Choice(), DeleteAccountFlow(), DeletedAccountsDialog(), restoreAccount(), SwipeToConfirm(), Warn(), CatIcon() (+10 more)

### Community 49 - "AppDb"
Cohesion: 0.13
Nodes (12): AppDb, KnMerchant, Knowledge, Learning, Decision, ProductChoice, Report, MerchantIdentity (+4 more)

### Community 50 - "ManualPurchase (модуль)"
Cohesion: 0.23
Nodes (8): newId(), ManualPurchase, Line, Match, Plan, Result, Error, Saved

### Community 52 - "Boards (модуль)"
Cohesion: 0.12
Nodes (17): St, BOLD, CARD, CARD_LABEL, CARD_SUB, CARD_VALUE, HEAD, HEAD_R (+9 more)

### Community 53 - "PriceIntel (модуль)"
Cohesion: 0.17
Nodes (14): PriceIntel, Assortment, Check, Delta, Dir, DOWN, SAME, UP (+6 more)

### Community 56 - "SecretStore"
Cohesion: 0.16
Nodes (6): SecretStore, State, ENCRYPTED, NONE, PLAIN_FALLBACK, UNREADABLE

### Community 57 - "AccountMatch (модуль)"
Cohesion: 0.14
Nodes (10): AccountEntity, Seed, AccountMatch, Hit, PushRouting, Decision, Op, Review (+2 more)

### Community 59 - "ReceiptAi"
Cohesion: 0.10
Nodes (13): ReceiptAi, AiException, Fail, BAD_KEY, BAD_RESPONSE, MODEL, NETWORK, OVERLOADED (+5 more)

### Community 61 - "DesignPolishTest (модуль)"
Cohesion: 0.24
Nodes (3): balanceSteps(), BalStep, DesignPolishTest

### Community 70 - "LogicTest.kt"
Cohesion: 0.16
Nodes (9): calc(), evalExpr(), BudgetTest, CalcTest, CandlesTest, LogicTest, RetentionTest, SubcategoryTest (+1 more)

### Community 72 - "Integrity (модуль)"
Cohesion: 0.16
Nodes (8): Integrity, Issue, Level, ERROR, INFO, OK, WARN, Money

### Community 73 - "SyncWorker (модуль)"
Cohesion: 0.15
Nodes (5): SyncWorker, Observer, GoogleScreen(), Info(), PreviewBlock()

### Community 75 - "MerchantIdentity (модуль)"
Cohesion: 0.17
Nodes (12): MerchantTypes, Ctx, CLOTHING, COSMETICS, ELECTRONICS, FOOD_SERVICE, GROCERY, OTHER (+4 more)

### Community 76 - "ReceiptSaver (модуль)"
Cohesion: 0.20
Nodes (7): ReceiptSaver, AddPlan, DeletePlan, Draft, RemovePlan, Photo(), SavedReceipt()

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
Nodes (16): Achievement, historyOps(), HistoryReport, Input, Level, level(), Log, Rarity (+8 more)

### Community 84 - ".cards"
Cohesion: 0.11
Nodes (13): Wrapped, Card, Period, Span, ALL, DAY, MONTH, QUARTER (+5 more)

### Community 88 - "release-candidate.yml (модуль)"
Cohesion: 0.13
Nodes (14): concurrency, cancel-in-progress, group, ref, jobs, name, on, workflow_dispatch (+6 more)

### Community 89 - "SmartReview.kt"
Cohesion: 0.16
Nodes (19): ZeniButton(), ZeniEmptyState(), ZeniSecondaryButton(), ZeniSheet(), MerchantCard(), MerchantProfileSheet(), MerchantRow(), ReceiptDupScreen() (+11 more)

### Community 90 - "CustomIcons.kt"
Cohesion: 0.16
Nodes (8): Art, ArtIcon(), CustomIcon(), IconFiles, isCustomIcon(), L, path(), WalletRedMint()

### Community 92 - "ci.yml (модуль)"
Cohesion: 0.14
Nodes (14): jobs, tests, if, name, run, uses, with, runs-on (+6 more)

### Community 93 - "QuickInput (модуль)"
Cohesion: 0.23
Nodes (4): moneyRaw(), QuickInput, Template, QuickSaveTest

### Community 94 - "rollback.yml (модуль)"
Cohesion: 0.15
Nodes (12): concurrency, cancel-in-progress, group, jobs, rollback, name, permissions, contents (+4 more)

### Community 95 - "rollback.yml (модуль)"
Cohesion: 0.15
Nodes (13): GH_TOKEN, TO, steps, env, if, name, run, uses (+5 more)

### Community 96 - "DeleteConfirmTest (модуль)"
Cohesion: 0.31
Nodes (4): DeletePreview, Effect, Info, DeleteConfirmTest

### Community 98 - "Classifier (модуль)"
Cohesion: 0.15
Nodes (11): Parsed, TxKind, CASHBACK, FEE, PLAIN, REFUND, WITHDRAWAL, TxType (+3 more)

### Community 100 - "PushLogScreen (модуль)"
Cohesion: 0.22
Nodes (10): PushStatus, Compare(), Field(), kindLabel(), LogRow(), PushLogCardScreen(), PushLogLink(), PushLogScreen() (+2 more)

### Community 101 - "Recurring (модуль)"
Cohesion: 0.33
Nodes (6): RecurringEntity, Recurring, Suggestion, DueRecurringBanner(), RecurringDialog(), RecurringScreen()

### Community 102 - "KnowledgeBackup (модуль)"
Cohesion: 0.33
Nodes (5): KnowledgeBackup, Check, Entry, Manifest, Report

### Community 103 - "CollectionScreen (модуль)"
Cohesion: 0.33
Nodes (13): ColChip(), CollectionError(), CollectionList(), CollectionScreen(), day(), deltaColor(), fmtQty(), Head() (+5 more)

### Community 105 - "ScanScreen"
Cohesion: 0.21
Nodes (10): dayTitle(), BasicField(), ImportScreen(), InfoCard(), Counter(), KeyDialog(), KeySetup(), ReceiptRow() (+2 more)

### Community 106 - "ReceiptPlan (модуль)"
Cohesion: 0.16
Nodes (9): build(), Line, mixedTrips(), Mode, CATEGORIES, ITEMS, ONE, plain() (+1 more)

### Community 107 - "TravelStage3Test.kt"
Cohesion: 0.20
Nodes (3): isoOfFlag(), zonesOf(), TravelStage3Test

### Community 108 - "release-candidate.yml (модуль)"
Cohesion: 0.20
Nodes (10): GH_TOKEN, rc, environment, runs-on, steps, timeout-minutes, env, name (+2 more)

### Community 109 - "rollback.yml (модуль)"
Cohesion: 0.20
Nodes (10): default, description, type, dry_run, to, on, workflow_dispatch, description (+2 more)

### Community 111 - "AppIcons.kt"
Cohesion: 0.18
Nodes (9): AppIconImage(), IconCard(), IconPreview(), PreviewMode, HOME, LIST, LOCK, SPLASH (+1 more)

### Community 113 - "assertnotnull"
Cohesion: 0.20
Nodes (4): Appearance, HeaderArt, Art, HeaderArtTest

### Community 114 - "release-candidate.yml (модуль)"
Cohesion: 0.22
Nodes (9): with, cache-read-only, distribution, fetch-depth, java-version, name, path, ref (+1 more)

### Community 115 - "IconStudio"
Cohesion: 0.26
Nodes (4): StudioPrefs, IconStudio(), isCustom(), PreviewPlaces()

### Community 119 - "MerchantIdentity (модуль)"
Cohesion: 0.25
Nodes (8): Status, AMBIGUOUS, CONFIRM, DAMAGED, KNOWN, MISSING, RECOGNIZED, UNREADABLE

### Community 120 - "PriceIntel (модуль)"
Cohesion: 0.25
Nodes (8): Status, DOWN, FIRST_IN_STORE, NEW_PRODUCT, NO_PRICE, SAME, UNKNOWN_PRODUCT, UP

### Community 121 - "startOfDay"
Cohesion: 0.19
Nodes (10): ZeniInsights, Insight, Kind, AVG_PURCHASE, BUDGET, CATEGORY_CHANGE, CATEGORY_SHARE, PRICE_CHANGE (+2 more)

### Community 124 - "ManualPurchaseScreen"
Cohesion: 0.43
Nodes (7): BackHandlerCompat(), ItemRow(), ManualPurchaseScreen(), num(), Pick, plain(), valid()

### Community 125 - "ColorEditor"
Cohesion: 0.20
Nodes (8): Hsl, Hsv, BasicHex(), color(), ColorEditor(), Seg(), Swatches(), Wheel()

### Community 126 - ".onCreate"
Cohesion: 0.15
Nodes (4): MonetaTheme(), Tab, ZeniActivity, AuthenticationCallback

### Community 127 - "ScanScreen (модуль)"
Cohesion: 0.33
Nodes (6): RFilter, ALL, ARCHIVE, ERR, REVIEW, WORK

### Community 140 - "IconLibrary"
Cohesion: 0.29
Nodes (3): IconLibrary, Group, Item

### Community 142 - ".deltas"
Cohesion: 0.24
Nodes (6): Analytics, Delta, Merchant, Summary, DateRange, range()

### Community 143 - "Basis"
Cohesion: 0.20
Nodes (10): Basis, GEMINI, GROUP, HISTORY, MANUAL, MERCHANT, NONE, RULE (+2 more)

### Community 145 - "AppearanceScreen"
Cohesion: 0.40
Nodes (8): AppearanceScreen(), HeaderArtCard(), Mini(), Preview(), Section(), Segmented(), ThemeCard(), Palette

### Community 147 - "SubMode"
Cohesion: 0.25
Nodes (6): SubMode, ASK, MERCHANT, NONE, RULES, TYPE

### Community 149 - "AnalyticsScreen"
Cohesion: 0.43
Nodes (4): AnalyticsScreen(), Card(), Stat(), Title()

### Community 150 - "BudgetCard"
Cohesion: 0.43
Nodes (5): BudgetBar(), BudgetCard(), budgetColor(), BudgetDialog(), BudgetsScreen()

### Community 152 - "groupVote"
Cohesion: 0.60
Nodes (5): GroupVote, groupVote(), Agree, Conflict, None

### Community 153 - "CategoryStatus"
Cohesion: 0.50
Nodes (4): CategoryStatus, CONFIRM, KNOWN, PROPOSED

### Community 154 - "ProductStatus"
Cohesion: 0.50
Nodes (4): ProductStatus, AMBIGUOUS, KNOWN, NEW

## Knowledge Gaps
- **162 isolated node(s):** `Auto`, `Picked`, `None`, `New`, `AlreadySaved` (+157 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 513 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **58 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `CategoryEntity` connect `OperationEntity` to `.handle`, `База Room и журнал пушей`, `assertnull`, `Импорт и аналитика`, `IconLook`, `Строки таблицы и счета`, `Обработка пушей`, `.deltas`, `money`, `SmartClassifier.kt`, `.restore`, `PurposeDailyTest.kt`, `Pro-листы таблицы`, `ReceiptItem`, `groupVote`, `Коллекция товаров`, `Доски (Boards)`, `Чеки в поездках`, `Приёмка и сохранение чеков`, `Экраны бюджетов`, `KnRule`, `.resolve`, `OpConvert (модуль)`, `ContextClassificationTest (модуль)`, `MerchantRuleEntity`, `AddScreen`, `AppDb`, `ThailandBankTest (модуль)`, `TravelReceiptTest (модуль)`, `SmartClassificationTest (модуль)`, `AccountMatch (модуль)`, `BankSafetyTest (модуль)`, `Purpose (модуль)`, `.apply`, `InsightsTest (модуль)`, `LogicTest.kt`, `Integrity (модуль)`, `applicationprovider`, `ProgressWrappedTest (модуль)`, `Progress (модуль)`, `.cards`, `SmartReview.kt`, `QuickInput (модуль)`, `DeleteConfirmTest (модуль)`, `runblocking`, `FullRestoreTest.kt`, `TravelStage3Test.kt`, `startOfDay`, `PushTest (модуль)`, `GameBlockTest`?**
  _High betweenness centrality (0.089) - this node is a cross-community bridge._
- **Are the 28 inferred relationships involving `OperationEntity` (e.g. with `.apply()` and `.r167_addItem_toBankLinkedReceipt_doesNotIncreaseCharge()`) actually correct?**
  _`OperationEntity` has 28 INFERRED edges - model-reasoned connections that need verification._
- **What connects `Auto`, `Picked`, `None` to the rest of the system?**
  _162 weakly-connected nodes found - possible missing edges._
- **Should `Синхронизация Google Sheets` be split into smaller, more focused modules?**
  _Cohesion score 0.05111683848797251 - nodes in this community are weakly interconnected._
- **Why does `AppDb` connect `AppDb` to `OperationEntity`, `.handle`, `ScanScreen.kt`, `Обработка пушей`, `SmartClassifier.kt`, `.restore`, `AppDb.kt`, `Коллекция товаров`, `Тесты знаний`, `KnRule`, `.resolve`, `TripEntity`, `OpConvert (модуль)`, `MerchantRuleEntity`, `ReceiptDup`, `AccountMatch (модуль)`, `ReceiptAi`, `FullRestoreTest.kt`, `Recurring (модуль)`?**
  _High betweenness centrality (0.069) - this node is a cross-community bridge._
- **Are the 31 inferred relationships involving `CategoryEntity` (e.g. with `.run()` and `pull()`) actually correct?**
  _`CategoryEntity` has 31 INFERRED edges - model-reasoned connections that need verification._
- **Should `.handle` be split into smaller, more focused modules?**
  _Cohesion score 0.06227106227106227 - nodes in this community are weakly interconnected._