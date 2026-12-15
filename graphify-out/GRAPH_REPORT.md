# Graph Report - notiflog  (2026-12-15)

## Corpus Check
- 186 files · ~253,162 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 31 file(s) not represented in the graph (top: .xml 22, (none) 2, .properties 2)

## Summary
- 3483 nodes · 11033 edges · 149 communities (94 shown, 55 thin omitted)
- Extraction: 94% EXTRACTED · 6% INFERRED · 0% AMBIGUOUS · INFERRED: 699 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `75144d7f`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- SheetFormat
- startOfDay
- Backdrop.kt
- .restore
- База Room и журнал пушей
- ScanScreen.kt
- ReceiptStuckTest.kt
- .clear
- Импорт и аналитика
- QuickSaveTest
- Строки таблицы и счета
- Хранилище знаний
- DesignSystem.kt
- Обработка пушей
- AccountsV9Test.kt
- .of
- CategoryEntity
- .apply
- ProgressWrappedTest
- BankTransferTest.kt
- Pro-листы таблицы
- AddScreen.kt
- KnowledgeTest
- assertfalse
- Коллекция товаров
- Сопоставление текста
- Доски (Boards)
- .handle
- SmartClassification171Test.kt
- ReceiptQueue
- Формат Pro-листов
- Приёмка и сохранение чеков
- BackdropTest.kt
- Безопасность копий
- HomeScreen.kt
- AppIconTest.kt
- KnRule
- Репозиторий знаний
- MerchantSelectorTest
- .classify
- ReceiptPlan.kt
- OpConvert (модуль)
- ContextClassificationTest (модуль)
- StatusScreen (модуль)
- .restore
- .add
- money
- OperationEntity
- CatIcon
- MerchantName
- ManualPurchase (модуль)
- ThailandBankTest (модуль)
- Boards (модуль)
- TripScreen.kt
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
- ScanScreen.kt
- .clear
- ThemesTest.kt
- WrappedPeriodsTest
- GameBlockTest
- LogicTest.kt
- Rates (модуль)
- Integrity (модуль)
- ManualPurchaseTest.kt
- ReceiptQueue.kt
- MerchantTypes
- ReceiptSaver (модуль)
- FullRestoreTest.kt
- SyncWorker
- GoogleSync.kt
- ci.yml (модуль)
- release.yml (модуль)
- release.yml (модуль)
- Progress (модуль)
- PurposeDailyTest.kt
- GoogleAuth.kt
- Block5Test
- Theme (модуль)
- release-candidate.yml (модуль)
- TripRules
- IconStudio.kt
- SmartReview.kt
- ci.yml (модуль)
- KeepAliveService.kt
- rollback.yml (модуль)
- rollback.yml (модуль)
- DeleteConfirmTest (модуль)
- Budgets.kt
- TxType
- KnMerchant
- PushLogScreen (модуль)
- assertnull
- KnowledgeBackup (модуль)
- PushListener.kt
- ReceiptEntity
- .items
- MerchantPicker
- release-candidate.yml (модуль)
- rollback.yml (модуль)
- SheetFormat.kt
- TravelStage3Test.kt
- .onCreate
- assertnotnull
- release-candidate.yml (модуль)
- ReceiptDupScreen
- TripPicker.kt
- AppRoot
- Analysis (модуль)
- Test
- TableVaultTest
- Recurring
- .render
- Group
- ManualPurchaseScreen
- BankFxTest
- ZeniActivity.kt
- ScanScreen (модуль)
- calendar
- OffsetMapping
- IconFiles
- Basis
- ZeniScreens.kt
- AchievementCard
- IconLook
- State
- Callback
- AppearanceScreen
- .kn
- AuthenticationCallback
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
- `CatIcon()` --calls--> `isCustomIcon()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/HomeScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/CustomIcons.kt
- `AddScreen()` --calls--> `isExpression()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/AddScreen.kt → moneta/src/main/java/com/kurmashev/moneta/data/Logic.kt
- `CollectionList()` --calls--> `rememberBackdropAnchor()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/CollectionScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/Backdrop.kt
- `HomeScreen()` --calls--> `rememberBackdropAnchor()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/HomeScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/Backdrop.kt
- `ScanScreen()` --calls--> `rememberBackdropAnchor()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/ScanScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/Backdrop.kt

## Import Cycles
- None detected.

## Communities (149 total, 55 thin omitted)

### Community 0 - "SheetFormat"
Cohesion: 0.23
Nodes (3): SheetFormat, Pal, SheetDef

### Community 1 - "startOfDay"
Cohesion: 0.18
Nodes (11): startOfDay(), ZeniInsights, Insight, Kind, AVG_PURCHASE, BUDGET, CATEGORY_CHANGE, CATEGORY_SHARE (+3 more)

### Community 2 - "Backdrop.kt"
Cohesion: 0.13
Nodes (7): backdrop(), BackdropAnchor, backdropList(), backdropRoot(), rememberSegs(), rootPage(), Segs

### Community 4 - "База Room и журнал пушей"
Cohesion: 0.05
Nodes (3): MonetaDao, CatUsage, PushLogEntity

### Community 5 - "ScanScreen.kt"
Cohesion: 0.12
Nodes (5): MonetaApp, SparkMode, InsightsScreen(), MerchantPick, UpdateState

### Community 7 - ".clear"
Cohesion: 0.20
Nodes (10): Daily, Cell, Day, Line, Mode, ACTIVITY, INCOME, OPS (+2 more)

### Community 8 - "Импорт и аналитика"
Cohesion: 0.11
Nodes (7): ImpOp, ImportParser, ImportResult, ImpTransfer, ParsedImport, XlsxReader, ImportTest

### Community 9 - "QuickSaveTest"
Cohesion: 0.09
Nodes (10): QuickInput, Template, SaveSummary, Lines, SaveBanner(), SaveFeedback, Event, SaveSound (+2 more)

### Community 10 - "Строки таблицы и счета"
Cohesion: 0.10
Nodes (8): baseAmount(), pull(), push(), SheetRows, CatStats, TripSheet, TripTables, GoogleTest

### Community 12 - "DesignSystem.kt"
Cohesion: 0.11
Nodes (22): AccountScreen(), BalanceSpark(), dayLabel(), MiniStat(), AppIconScreen(), fabVisible(), Haptic, Motion (+14 more)

### Community 13 - "Обработка пушей"
Cohesion: 0.12
Nodes (9): PushItemEntity, Parsed, PushProcessor, Reparsed, Trace, TripChoice, Auto, Picked (+1 more)

### Community 15 - ".of"
Cohesion: 0.17
Nodes (7): TripStats, Summary, TripStatus, State, ACTIVE, FINISHED, PLANNED

### Community 16 - "CategoryEntity"
Cohesion: 0.11
Nodes (32): CategoryStatus, CONFIRM, KNOWN, PROPOSED, classify(), compatible(), contextCategory(), d() (+24 more)

### Community 17 - ".apply"
Cohesion: 0.19
Nodes (3): Special, TagsToSubs, feeCategory()

### Community 20 - "Pro-листы таблицы"
Cohesion: 0.13
Nodes (3): Pro, Calc, ProSheetsTest

### Community 21 - "AddScreen.kt"
Cohesion: 0.08
Nodes (34): fullName(), orderByUsage(), AddScreen(), BasicField(), CalculatorDialog(), CatCell(), CategoryPicker(), DateChip() (+26 more)

### Community 22 - "KnowledgeTest"
Cohesion: 0.12
Nodes (3): KnowledgeTest, Callback, Callback

### Community 24 - "Коллекция товаров"
Cohesion: 0.15
Nodes (12): KnProduct, ZeniCollection, Price, ProductCard, ProductRow, Stats, StoreCard, StoreCmp (+4 more)

### Community 25 - "Сопоставление текста"
Cohesion: 0.12
Nodes (14): KnText, Measures, MerchantMatcher, Match, Ambiguous, Known, New, Query (+6 more)

### Community 26 - "Доски (Boards)"
Cohesion: 0.16
Nodes (4): Board, Boards, Input, ChartSpec

### Community 28 - "SmartClassification171Test.kt"
Cohesion: 0.07
Nodes (13): Currency, ReceiptMath, Check, Doc, ItemMoney, Option, Status, AMBIGUOUS (+5 more)

### Community 29 - "ReceiptQueue"
Cohesion: 0.14
Nodes (6): ReceiptQueue, Added, Duplicate, Ok, Similar, NetworkCallback

### Community 31 - "Приёмка и сохранение чеков"
Cohesion: 0.18
Nodes (5): Outcome, AlreadySaved, Error, Saved, AcceptanceTest

### Community 33 - "Безопасность копий"
Cohesion: 0.08
Nodes (9): ControlTotals, MigrationGuard, Gen, Report, BackupSafety, Counts, Head, Slot (+1 more)

### Community 34 - "HomeScreen.kt"
Cohesion: 0.07
Nodes (39): moneyShort(), AnalyticsScreen(), Card(), Stat(), Title(), BudgetBar(), BudgetCard(), budgetColor() (+31 more)

### Community 35 - "AppIconTest.kt"
Cohesion: 0.09
Nodes (9): SecretStore, State, ENCRYPTED, NONE, PLAIN_FALLBACK, UNREADABLE, AppIcons, Variant (+1 more)

### Community 36 - "KnRule"
Cohesion: 0.17
Nodes (12): KnRule, RuleScope, Learning, Decision, ProductChoice, Report, RuleEngine, Decision (+4 more)

### Community 39 - ".classify"
Cohesion: 0.14
Nodes (3): Classifier, ClassifierTest, KindsTest

### Community 40 - "ReceiptPlan.kt"
Cohesion: 0.29
Nodes (8): build(), Line, mixedTrips(), Mode, CATEGORIES, ITEMS, ONE, plain()

### Community 41 - "OpConvert (модуль)"
Cohesion: 0.15
Nodes (6): OpConvert, Preview, PushLinkEntity, TransferRouteEntity, shownStatus(), OpConvertTest

### Community 43 - "StatusScreen (модуль)"
Cohesion: 0.08
Nodes (14): Log, Settings, ago(), Group(), KnowledgeBlock(), Line(), Lvl, BAD (+6 more)

### Community 44 - ".restore"
Cohesion: 0.13
Nodes (4): Importer, OldLinks, RuleIssues, Issue

### Community 46 - "money"
Cohesion: 0.22
Nodes (10): clean(), Currency, CustomPeriod, isExpression(), money(), moneyRaw(), Privacy, signedMoney() (+2 more)

### Community 47 - "OperationEntity"
Cohesion: 0.09
Nodes (26): AppDb, Backup, Content, Budgets, BudgetState, RateBook, AccountEntity, BudgetEntity (+18 more)

### Community 48 - "CatIcon"
Cohesion: 0.12
Nodes (16): AccountKind, rememberBackdropAnchor(), ExportDialog(), AccountDialog(), AccountGroups, AccountRow(), AccountsScreen(), dayShort() (+8 more)

### Community 49 - "MerchantName"
Cohesion: 0.16
Nodes (10): MerchantName, Status, AMBIGUOUS, CONFIRM, DAMAGED, KNOWN, MISSING, RECOGNIZED (+2 more)

### Community 50 - "ManualPurchase (модуль)"
Cohesion: 0.21
Nodes (8): newId(), ManualPurchase, Line, Match, Plan, Result, Error, Saved

### Community 52 - "Boards (модуль)"
Cohesion: 0.09
Nodes (20): Area, NumFmt, St, BOLD, CARD, CARD_LABEL, CARD_SUB, CARD_VALUE (+12 more)

### Community 53 - "TripScreen.kt"
Cohesion: 0.18
Nodes (18): Country, rootMap(), ActionRow(), AttachOps(), ExclusionsDialog(), flagOf(), isoOfFlag(), MiniStat() (+10 more)

### Community 56 - "KnTaxon"
Cohesion: 0.12
Nodes (14): KnProductAlias, KnTaxon, KnIntegrity, Counts, Issue, Level, ERROR, OK (+6 more)

### Community 57 - "AccountMatch (модуль)"
Cohesion: 0.25
Nodes (3): AccountMatch, Hit, AuditTest

### Community 59 - "ReceiptAi"
Cohesion: 0.11
Nodes (13): ReceiptAi, AiException, Fail, BAD_KEY, BAD_RESPONSE, MODEL, NETWORK, OVERLOADED (+5 more)

### Community 60 - "PriceIntel"
Cohesion: 0.06
Nodes (36): Preview, PriceIntel, Assortment, Check, Delta, Dir, DOWN, SAME (+28 more)

### Community 61 - "DesignPolishTest (модуль)"
Cohesion: 0.28
Nodes (3): balanceSteps(), BalStep, DesignPolishTest

### Community 63 - "Backdrop"
Cohesion: 0.21
Nodes (4): Backdrop, Bg, Cfg, Layout

### Community 65 - "ScanScreen.kt"
Cohesion: 0.17
Nodes (15): dayTitle(), chooseMath(), Counter(), KeyDialog(), KeySetup(), Photo(), progressLine(), ReceiptRow() (+7 more)

### Community 66 - ".clear"
Cohesion: 0.15
Nodes (10): RestoreIssues, Issue, Period, Span, ALL, DAY, MONTH, QUARTER (+2 more)

### Community 68 - "WrappedPeriodsTest"
Cohesion: 0.18
Nodes (4): Wrapped, Card, WrappedImage, WrappedPeriodsTest

### Community 70 - "LogicTest.kt"
Cohesion: 0.05
Nodes (32): Analytics, Delta, Merchant, Summary, Retention, Candle, Candles, Export (+24 more)

### Community 72 - "Integrity (модуль)"
Cohesion: 0.21
Nodes (8): Integrity, Issue, Level, ERROR, INFO, OK, WARN, Money

### Community 75 - "MerchantTypes"
Cohesion: 0.14
Nodes (14): MerchantTypes, Ctx, CLOTHING, COSMETICS, ELECTRONICS, FOOD_SERVICE, GROCERY, OTHER (+6 more)

### Community 76 - "ReceiptSaver (модуль)"
Cohesion: 0.24
Nodes (5): ReceiptSaver, AddPlan, DeletePlan, Draft, RemovePlan

### Community 79 - "GoogleSync.kt"
Cohesion: 0.17
Nodes (14): create(), email(), ensureLayout(), ensureSpreadsheet(), info(), read(), Result, run() (+6 more)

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
Cohesion: 0.21
Nodes (14): Achievement, historyOps(), HistoryReport, Level, level(), Rarity, COMMON, EPIC (+6 more)

### Community 84 - "PurposeDailyTest.kt"
Cohesion: 0.16
Nodes (3): Purpose, PurposeDialog(), PurposeDailyTest

### Community 85 - "GoogleAuth.kt"
Cohesion: 0.15
Nodes (5): await(), GoogleAuth, GoogleScreen(), Info(), PreviewBlock()

### Community 87 - "Theme (модуль)"
Cohesion: 0.10
Nodes (6): Choice(), DeleteAccountFlow(), DeletedAccountsDialog(), restoreAccount(), SwipeToConfirm(), Warn()

### Community 88 - "release-candidate.yml (модуль)"
Cohesion: 0.13
Nodes (14): concurrency, cancel-in-progress, group, ref, jobs, name, on, workflow_dispatch (+6 more)

### Community 89 - "TripRules"
Cohesion: 0.18
Nodes (7): TripRules, Exclusions, Mode, AUTO, MANUAL, SMART, Suggestion

### Community 90 - "IconStudio.kt"
Cohesion: 0.04
Nodes (9): Cell(), Art, ArtIcon(), CustomIcon(), isCustomIcon(), L, path(), WalletRedMint() (+1 more)

### Community 91 - "SmartReview.kt"
Cohesion: 0.24
Nodes (13): ZeniSheet(), BulkCard(), CheckNewSheet(), ItemDetails(), itemKey(), MathCard(), ProposalCard(), ProposalStyle (+5 more)

### Community 92 - "ci.yml (модуль)"
Cohesion: 0.14
Nodes (14): jobs, tests, if, name, run, uses, with, runs-on (+6 more)

### Community 94 - "rollback.yml (модуль)"
Cohesion: 0.15
Nodes (12): concurrency, cancel-in-progress, group, jobs, rollback, name, permissions, contents (+4 more)

### Community 95 - "rollback.yml (модуль)"
Cohesion: 0.15
Nodes (13): GH_TOKEN, TO, steps, env, if, name, run, uses (+5 more)

### Community 96 - "DeleteConfirmTest (модуль)"
Cohesion: 0.31
Nodes (4): DeletePreview, Effect, Info, DeleteConfirmTest

### Community 98 - "TxType"
Cohesion: 0.12
Nodes (15): TxKind, CASHBACK, FEE, PLAIN, REFUND, WITHDRAWAL, TxType, EXPENSE (+7 more)

### Community 99 - "KnMerchant"
Cohesion: 0.28
Nodes (6): KnLog, KnMerchant, MerchantIdentity, Candidate, Resolution, pickMerchant()

### Community 100 - "PushLogScreen (модуль)"
Cohesion: 0.24
Nodes (9): PushStatus, Compare(), Field(), kindLabel(), LogRow(), PushLogCardScreen(), PushLogScreen(), statusColor() (+1 more)

### Community 102 - "KnowledgeBackup (модуль)"
Cohesion: 0.33
Nodes (5): KnowledgeBackup, Check, Entry, Manifest, Report

### Community 105 - "ReceiptEntity"
Cohesion: 0.25
Nodes (8): ReceiptEntity, ReceiptStatus, ReceiptDup, Level, LIKELY, POSSIBLE, Match, Pair2

### Community 106 - ".items"
Cohesion: 0.21
Nodes (3): ReceiptTables, ReceiptItem, ReceiptsFromSheetTest

### Community 107 - "MerchantPicker"
Cohesion: 0.29
Nodes (8): MerchantDirectory, Entry, Source, BANK, HISTORY, KNOWN, MerchantPicker(), subtitle()

### Community 108 - "release-candidate.yml (модуль)"
Cohesion: 0.20
Nodes (10): GH_TOKEN, rc, environment, runs-on, steps, timeout-minutes, env, name (+2 more)

### Community 109 - "rollback.yml (модуль)"
Cohesion: 0.20
Nodes (10): default, description, type, dry_run, to, on, workflow_dispatch, description (+2 more)

### Community 113 - "assertnotnull"
Cohesion: 0.17
Nodes (4): Appearance, HeaderArt, Art, HeaderArtTest

### Community 114 - "release-candidate.yml (модуль)"
Cohesion: 0.22
Nodes (9): with, cache-read-only, distribution, fetch-depth, java-version, name, path, ref (+1 more)

### Community 116 - "TripPicker.kt"
Cohesion: 0.33
Nodes (6): ReceiptTripCard(), tripDates(), TripRow(), TripSheet(), tripStateColor(), tripTitle()

### Community 117 - "AppRoot"
Cohesion: 0.22
Nodes (13): WrappedScreen(), WrappedShareDialog(), AppRoot(), CalChip(), DailyScreen(), dayWord(), FinCalendarScreen(), GameSettingsCard() (+5 more)

### Community 121 - "Recurring"
Cohesion: 0.40
Nodes (5): Recurring, Suggestion, DueRecurringBanner(), RecurringDialog(), RecurringScreen()

### Community 123 - "Group"
Cohesion: 0.25
Nodes (8): Group, AVAILABLE, CRYPTO, DEBT, INVEST, OTHER, SAVINGS, UNKNOWN

### Community 124 - "ManualPurchaseScreen"
Cohesion: 0.43
Nodes (7): BackHandlerCompat(), ItemRow(), ManualPurchaseScreen(), num(), Pick, plain(), valid()

### Community 125 - "BankFxTest"
Cohesion: 0.17
Nodes (3): Fx, Info, BankFxTest

### Community 126 - "ZeniActivity.kt"
Cohesion: 0.07
Nodes (14): Seed, AppIconImage(), IconCard(), IconPreview(), PreviewMode, HOME, LIST, LOCK (+6 more)

### Community 127 - "ScanScreen (модуль)"
Cohesion: 0.33
Nodes (6): RFilter, ALL, ARCHIVE, ERR, REVIEW, WORK

### Community 137 - "Basis"
Cohesion: 0.20
Nodes (10): Basis, GEMINI, GROUP, HISTORY, MANUAL, MERCHANT, NONE, RULE (+2 more)

### Community 138 - "ZeniScreens.kt"
Cohesion: 0.11
Nodes (5): cellBg(), heat(), Legend(), MonthGrid(), YearGrid()

### Community 139 - "AchievementCard"
Cohesion: 0.53
Nodes (4): AchievementCard(), achievementIcon(), rarityColor(), UnlockDialog()

### Community 140 - "IconLook"
Cohesion: 0.06
Nodes (27): Contrast, Hsl, Hsv, IconLook, IconLibrary, Group, Item, StudioPrefs (+19 more)

### Community 141 - "State"
Cohesion: 0.40
Nodes (5): State, EMPTY, FUTURE, NO_SPEND, RECORDED

### Community 143 - "AppearanceScreen"
Cohesion: 0.45
Nodes (9): AppearanceScreen(), BackdropSection(), HeaderArtCard(), Mini(), Preview(), Section(), Segmented(), ThemeCard() (+1 more)

### Community 147 - "SubMode"
Cohesion: 0.20
Nodes (8): SubMode, ASK, MERCHANT, NONE, RULES, TYPE, SubSuggestion, subSuggestion()

## Knowledge Gaps
- **162 isolated node(s):** `ALL`, `WORK`, `REVIEW`, `ERR`, `ARCHIVE` (+157 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 514 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **55 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `CategoryEntity` connect `OperationEntity` to `startOfDay`, `База Room и журнал пушей`, `.clear`, `QuickSaveTest`, `Строки таблицы и счета`, `IconLook`, `Обработка пушей`, `CategoryEntity`, `.apply`, `ProgressWrappedTest`, `SubMode`, `BankTransferTest.kt`, `AddScreen.kt`, `Pro-листы таблицы`, `assertfalse`, `Коллекция товаров`, `Доски (Boards)`, `.handle`, `Приёмка и сохранение чеков`, `HomeScreen.kt`, `MerchantSelectorTest`, `OpConvert (модуль)`, `ContextClassificationTest (модуль)`, `.restore`, `ThailandBankTest (модуль)`, `TripScreen.kt`, `TravelReceiptTest (модуль)`, `SmartClassificationTest (модуль)`, `KnTaxon`, `BankSafetyTest (модуль)`, `WrappedPeriodsTest`, `GameBlockTest`, `LogicTest.kt`, `Integrity (модуль)`, `ManualPurchaseTest.kt`, `FullRestoreTest.kt`, `PurposeDailyTest.kt`, `Block5Test`, `TripRules`, `SmartReview.kt`, `DeleteConfirmTest (модуль)`, `assertnull`, `ReceiptEntity`, `.items`, `TravelStage3Test.kt`, `AppRoot`?**
  _High betweenness centrality (0.134) - this node is a cross-community bridge._
- **Are the 28 inferred relationships involving `OperationEntity` (e.g. with `.apply()` and `.r167_addItem_toBankLinkedReceipt_doesNotIncreaseCharge()`) actually correct?**
  _`OperationEntity` has 28 INFERRED edges - model-reasoned connections that need verification._
- **What connects `ALL`, `WORK`, `REVIEW` to the rest of the system?**
  _162 weakly-connected nodes found - possible missing edges._
- **Should `Backdrop.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.12535612535612536 - nodes in this community are weakly interconnected._
- **Why does `OperationEntity` connect `OperationEntity` to `startOfDay`, `База Room и журнал пушей`, `.clear`, `QuickSaveTest`, `Строки таблицы и счета`, `DesignSystem.kt`, `Обработка пушей`, `.of`, `.apply`, `ProgressWrappedTest`, `Pro-листы таблицы`, `AddScreen.kt`, `assertfalse`, `Коллекция товаров`, `Доски (Boards)`, `Приёмка и сохранение чеков`, `HomeScreen.kt`, `OpConvert (модуль)`, `ContextClassificationTest (модуль)`, `.restore`, `ThailandBankTest (модуль)`, `TripScreen.kt`, `DesignPolishTest (модуль)`, `.clear`, `WrappedPeriodsTest`, `GameBlockTest`, `LogicTest.kt`, `Integrity (модуль)`, `ManualPurchaseTest.kt`, `ReceiptSaver (модуль)`, `FullRestoreTest.kt`, `Progress (модуль)`, `PurposeDailyTest.kt`, `Block5Test`, `TripRules`, `DeleteConfirmTest (модуль)`, `assertnull`, `.items`, `AppRoot`, `Recurring`?**
  _High betweenness centrality (0.063) - this node is a cross-community bridge._
- **Are the 31 inferred relationships involving `CategoryEntity` (e.g. with `.run()` and `pull()`) actually correct?**
  _`CategoryEntity` has 31 INFERRED edges - model-reasoned connections that need verification._
- **Should `База Room и журнал пушей` be split into smaller, more focused modules?**
  _Cohesion score 0.0474129045557617 - nodes in this community are weakly interconnected._