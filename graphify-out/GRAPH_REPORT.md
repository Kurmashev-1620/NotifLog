# Graph Report - notiflog  (2026-12-16)

## Corpus Check
- 191 files · ~255,912 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 31 file(s) not represented in the graph (top: .xml 22, (none) 2, .properties 2)

## Summary
- 3544 nodes · 11207 edges · 153 communities (100 shown, 53 thin omitted)
- Extraction: 94% EXTRACTED · 6% INFERRED · 0% AMBIGUOUS · INFERRED: 700 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `80056005`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- SheetFormat
- startOfDay
- Backdrop.kt
- BankTransferTest.kt
- База Room и журнал пушей
- AddScreen.kt
- ReceiptStuckTest.kt
- Daily
- ImportTest.kt
- QuickSaveTest
- Строки таблицы и счета
- Хранилище знаний
- DesignSystem.kt
- .process
- SaveFeedback.kt
- TripEntity
- SmartClassifier.kt
- GoogleSync.kt
- .cards
- .norm
- Pro-листы таблицы
- AddScreen
- KnowledgeTest
- asserttrue
- Коллекция товаров
- KnMerchant
- Доски (Boards)
- PushJournalTest.kt
- IconLook
- ReceiptQueue
- Формат Pro-листов
- Приёмка и сохранение чеков
- MonetaApp
- BackupSafety
- HomeScreen.kt
- applicationprovider
- KnRule
- Репозиторий знаний
- CustomIcons.kt
- .classify
- TripEntity
- OperationEntity
- ContextClassificationTest (модуль)
- StatusScreen (модуль)
- OperationEntity
- .add
- .afterSave
- .of
- AppRoot
- BackdropTest
- ManualPurchaseScreen
- ThailandBankTest (модуль)
- Boards (модуль)
- SavedReceipt
- TravelReceiptTest (модуль)
- SmartClassificationTest (модуль)
- SmartClassification171Test.kt
- AccountMatch (модуль)
- CollectionScreenTest (модуль)
- ReceiptAi
- PriceIntel
- DesignPolishTest (модуль)
- BankSafetyTest (модуль)
- AccountsV9Test.kt
- AppIcons
- ZCard
- RestoreIssues
- ThemesTest.kt
- ProgressWrappedTest
- FullRestoreTest.kt
- Logic.kt
- BudgetEntity
- Integrity (модуль)
- Logic.kt
- ReceiptQueue.kt
- MerchantTypes
- .restore
- IconStudio
- .resolve
- AppIcons.kt
- ci.yml (модуль)
- release.yml (модуль)
- release.yml (модуль)
- Progress (модуль)
- money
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
- ReceiptPlan.kt
- SmartReview.kt
- assertnull
- assertnull
- Purpose
- ReceiptDupScreen
- .itemsToJson
- PrefsBackup
- release-candidate.yml (модуль)
- rollback.yml (модуль)
- CollectionList
- TravelStage3Test.kt
- KnowledgeBackup
- .load
- release-candidate.yml (модуль)
- ReceiptDup
- PriceDiscountTest
- IconLibrary
- Analysis (модуль)
- Status
- .restore
- Recurring
- MonetaWidget.kt
- .start
- assertequals
- BankFxTest
- ZeniActivity.kt
- ScanScreen (модуль)
- ReceiptDateTest.kt
- ManualPurchaseTest.kt
- Test
- IconStudio.kt
- BudgetCard
- ColorEditor
- backdrop_slices.py
- tripStateColor
- AppearanceScreen
- .resolve
- .build
- SubMode
- MerchantRuleEntity
- Basis
- AppDb
- TableVaultTest
- Callback

## God Nodes (most connected - your core abstractions)
1. `MonetaDao` - 174 edges
2. `OperationEntity` - 133 edges
3. `CategoryEntity` - 125 edges
4. `AccountEntity` - 107 edges
5. `ReceiptEntity` - 89 edges
6. `ReceiptItem` - 76 edges
7. `money()` - 74 edges
8. `AppDb` - 55 edges
9. `ReceiptAi` - 53 edges
10. `MonetaApp` - 52 edges

## Surprising Connections (you probably didn't know these)
- `AddScreen()` --calls--> `isExpression()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/AddScreen.kt → moneta/src/main/java/com/kurmashev/moneta/data/Logic.kt
- `CollectionList()` --calls--> `rememberBackdropAnchor()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/CollectionScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/Backdrop.kt
- `HomeScreen()` --calls--> `rememberBackdropAnchor()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/HomeScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/Backdrop.kt
- `ScanScreen()` --calls--> `rememberBackdropAnchor()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/ScanScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/Backdrop.kt
- `GoogleTest` --calls--> `AccountEntity`  [INFERRED]
  moneta/src/test/java/com/kurmashev/moneta/GoogleTest.kt → moneta/src/main/java/com/kurmashev/moneta/data/Entities.kt

## Import Cycles
- None detected.

## Communities (153 total, 53 thin omitted)

### Community 0 - "SheetFormat"
Cohesion: 0.19
Nodes (4): SheetFormat, Pal, SheetDef, SheetInfo

### Community 1 - "startOfDay"
Cohesion: 0.13
Nodes (14): BudgetState, range(), startOfDay(), ZeniInsights, Insight, Kind, AVG_PURCHASE, BUDGET (+6 more)

### Community 2 - "Backdrop.kt"
Cohesion: 0.14
Nodes (7): backdrop(), BackdropAnchor, backdropList(), backdropRoot(), rememberSegs(), rootPage(), Segs

### Community 3 - "BankTransferTest.kt"
Cohesion: 0.19
Nodes (3): rateText(), feeKey(), BankTransferTest

### Community 4 - "База Room и журнал пушей"
Cohesion: 0.06
Nodes (4): MonetaDao, CatUsage, PushLinkEntity, PushLogEntity

### Community 7 - "Daily"
Cohesion: 0.12
Nodes (16): Daily, Cell, Day, Line, Mode, ACTIVITY, INCOME, OPS (+8 more)

### Community 8 - "ImportTest.kt"
Cohesion: 0.08
Nodes (9): Export, ImpOp, ImportParser, ImportResult, ImpTransfer, ParsedImport, XlsxReader, ImportTest (+1 more)

### Community 9 - "QuickSaveTest"
Cohesion: 0.19
Nodes (4): moneyRaw(), QuickInput, Template, QuickSaveTest

### Community 10 - "Строки таблицы и счета"
Cohesion: 0.12
Nodes (5): push(), SheetRows, CatStats, TripSheet, GoogleTest

### Community 12 - "DesignSystem.kt"
Cohesion: 0.13
Nodes (18): clean(), AppIconScreen(), fabVisible(), Haptic, Motion, pressable(), Z, ZC (+10 more)

### Community 13 - ".process"
Cohesion: 0.09
Nodes (10): PushItemEntity, PushProcessor, Reparsed, Trace, TripChoice, Auto, Picked, InboxCard() (+2 more)

### Community 14 - "SaveFeedback.kt"
Cohesion: 0.12
Nodes (7): SaveSummary, Lines, SaveBanner(), SaveFeedback, Event, SaveSound, SummaryRow()

### Community 15 - "TripEntity"
Cohesion: 0.16
Nodes (8): TripStats, Summary, TripStatus, State, ACTIVE, FINISHED, PLANNED, tripDays()

### Community 16 - "SmartClassifier.kt"
Cohesion: 0.11
Nodes (32): CategoryStatus, CONFIRM, KNOWN, PROPOSED, classify(), d(), GroupVote, groupVote() (+24 more)

### Community 17 - "GoogleSync.kt"
Cohesion: 0.14
Nodes (15): create(), email(), ensureLayout(), ensureSpreadsheet(), info(), read(), Result, run() (+7 more)

### Community 18 - ".cards"
Cohesion: 0.11
Nodes (14): Wrapped, Card, Period, Span, ALL, DAY, MONTH, QUARTER (+6 more)

### Community 19 - ".norm"
Cohesion: 0.14
Nodes (6): KnStatus, KnText, Measures, ProductSplit, Result, ProductSplitTest

### Community 20 - "Pro-листы таблицы"
Cohesion: 0.09
Nodes (13): Budgets, Boards, Pro, Calc, Group, AVAILABLE, CRYPTO, DEBT (+5 more)

### Community 21 - "AddScreen"
Cohesion: 0.12
Nodes (21): fullName(), orderByUsage(), AddScreen(), BasicField(), CalculatorDialog(), CatCell(), CategoryPicker(), DateChip() (+13 more)

### Community 22 - "KnowledgeTest"
Cohesion: 0.08
Nodes (7): ControlTotals, MigrationGuard, Gen, Report, KnowledgeTest, Callback, Callback

### Community 24 - "Коллекция товаров"
Cohesion: 0.15
Nodes (11): KnProduct, ZeniCollection, Price, ProductCard, ProductRow, Stats, StoreCard, StoreCmp (+3 more)

### Community 25 - "KnMerchant"
Cohesion: 0.17
Nodes (12): MerchantMatcher, Match, Ambiguous, Known, New, Query, ProductMatcher, Match (+4 more)

### Community 26 - "Доски (Boards)"
Cohesion: 0.15
Nodes (6): Area, Board, Input, ChartSpec, NumFmt, Styled

### Community 29 - "ReceiptQueue"
Cohesion: 0.15
Nodes (5): ReceiptQueue, NetworkCallback, ReceiptWorker, KeyDialog(), KeySetup()

### Community 31 - "Приёмка и сохранение чеков"
Cohesion: 0.17
Nodes (5): Outcome, AlreadySaved, Error, Saved, AcceptanceTest

### Community 32 - "MonetaApp"
Cohesion: 0.10
Nodes (4): MonetaApp, Observer, Prefs, PushListener

### Community 33 - "BackupSafety"
Cohesion: 0.18
Nodes (5): BackupSafety, Counts, Head, Slot, BackupSafetyTest

### Community 34 - "HomeScreen.kt"
Cohesion: 0.09
Nodes (26): moneyShort(), CategoryScreen(), SortToggle(), agoShort(), BarHint, CategoryRow(), CatSlice, Chip() (+18 more)

### Community 36 - "KnRule"
Cohesion: 0.23
Nodes (6): KnTaxon, Taxonomy, AddResult, Added, Duplicate, Invalid

### Community 38 - "CustomIcons.kt"
Cohesion: 0.07
Nodes (8): SparkMode, Art, ArtIcon(), CustomIcon(), IconFiles, L, path(), WalletRedMint()

### Community 39 - ".classify"
Cohesion: 0.13
Nodes (3): Classifier, ClassifierTest, KindsTest

### Community 40 - "TripEntity"
Cohesion: 0.16
Nodes (20): Country, TripEntity, rootMap(), tripDates(), tripTitle(), ActionRow(), AttachOps(), ExclusionsDialog() (+12 more)

### Community 41 - "OperationEntity"
Cohesion: 0.16
Nodes (4): OpConvert, Preview, TransferRouteEntity, OpConvertTest

### Community 43 - "StatusScreen (модуль)"
Cohesion: 0.15
Nodes (12): ago(), Group(), KnowledgeBlock(), Line(), Lvl, BAD, OK, WARN (+4 more)

### Community 44 - "OperationEntity"
Cohesion: 0.10
Nodes (20): Backup, Content, RateBook, AccountEntity, BudgetEntity, CategoryEntity, OperationEntity, OpType (+12 more)

### Community 45 - ".add"
Cohesion: 0.15
Nodes (5): ReceiptImage, Added, Duplicate, Ok, Similar

### Community 46 - ".afterSave"
Cohesion: 0.11
Nodes (21): KnLog, KnProductAlias, KnRule, RuleScope, KnIntegrity, Counts, Issue, Level (+13 more)

### Community 47 - ".of"
Cohesion: 0.31
Nodes (4): DeletePreview, Effect, Info, DeleteConfirmTest

### Community 48 - "AppRoot"
Cohesion: 0.09
Nodes (27): AccountKind, signedMoney(), AccountScreen(), BalanceSpark(), dayLabel(), MiniStat(), rememberBackdropAnchor(), isCustomIcon() (+19 more)

### Community 49 - "BackdropTest"
Cohesion: 0.14
Nodes (6): Backdrop, Bg, Cfg, Layout, C, BackdropTest

### Community 50 - "ManualPurchaseScreen"
Cohesion: 0.16
Nodes (15): newId(), ManualPurchase, Line, Match, Plan, Result, Error, Saved (+7 more)

### Community 52 - "Boards (модуль)"
Cohesion: 0.12
Nodes (17): St, BOLD, CARD, CARD_LABEL, CARD_SUB, CARD_VALUE, HEAD, HEAD_R (+9 more)

### Community 53 - "SavedReceipt"
Cohesion: 0.21
Nodes (6): ReceiptSaver, AddPlan, DeletePlan, Draft, RemovePlan, SavedReceipt()

### Community 56 - "SmartClassification171Test.kt"
Cohesion: 0.06
Nodes (15): Retention, Currency, ReceiptMath, Check, Doc, ItemMoney, Option, Status (+7 more)

### Community 57 - "AccountMatch (модуль)"
Cohesion: 0.25
Nodes (3): AccountMatch, Hit, AuditTest

### Community 58 - "CollectionScreenTest (модуль)"
Cohesion: 0.16
Nodes (3): CollectionData, loadCollection(), CollectionScreenTest

### Community 59 - "ReceiptAi"
Cohesion: 0.09
Nodes (13): ReceiptAi, AiException, Fail, BAD_KEY, BAD_RESPONSE, MODEL, NETWORK, OVERLOADED (+5 more)

### Community 60 - "PriceIntel"
Cohesion: 0.17
Nodes (14): PriceIntel, Assortment, Check, Delta, Dir, DOWN, SAME, UP (+6 more)

### Community 61 - "DesignPolishTest (модуль)"
Cohesion: 0.17
Nodes (5): balanceSteps(), BalStep, GroupDigits, OffsetMapping, DesignPolishTest

### Community 64 - "AppIcons"
Cohesion: 0.09
Nodes (9): SecretStore, State, ENCRYPTED, NONE, PLAIN_FALLBACK, UNREADABLE, AppIcons, Variant (+1 more)

### Community 65 - "ZCard"
Cohesion: 0.10
Nodes (18): Progress, AchievementCard(), achievementIcon(), CalChip(), cellBg(), dayWord(), FinCalendarScreen(), GameSettingsCard() (+10 more)

### Community 70 - "Logic.kt"
Cohesion: 0.14
Nodes (9): calc(), Currency, CustomPeriod, evalExpr(), isExpression(), Privacy, symbol(), CalcTest (+1 more)

### Community 72 - "Integrity (модуль)"
Cohesion: 0.17
Nodes (8): Integrity, Issue, Level, ERROR, INFO, OK, WARN, Money

### Community 73 - "Logic.kt"
Cohesion: 0.18
Nodes (9): Analytics, Delta, Merchant, Summary, DateRange, AnalyticsScreen(), Card(), Stat() (+1 more)

### Community 75 - "MerchantTypes"
Cohesion: 0.11
Nodes (22): MerchantTypes, Ctx, CLOTHING, COSMETICS, ELECTRONICS, FOOD_SERVICE, GROCERY, OTHER (+14 more)

### Community 77 - "IconStudio"
Cohesion: 0.26
Nodes (4): StudioPrefs, IconStudio(), isCustom(), readableColor()

### Community 78 - ".resolve"
Cohesion: 0.13
Nodes (14): MerchantIdentity, Candidate, Resolution, MerchantName, Status, AMBIGUOUS, CONFIRM, DAMAGED (+6 more)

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
Cohesion: 0.18
Nodes (16): Achievement, historyOps(), HistoryReport, Level, level(), Log, Rarity, COMMON (+8 more)

### Community 84 - "money"
Cohesion: 0.13
Nodes (24): dayTitle(), money(), PushStatus, Keypad(), CategoryChips(), ConvertLink(), ConvertOpDialog(), ConvertTransferDialog() (+16 more)

### Community 88 - "release-candidate.yml (модуль)"
Cohesion: 0.13
Nodes (14): concurrency, cancel-in-progress, group, ref, jobs, name, on, workflow_dispatch (+6 more)

### Community 89 - "TripRules"
Cohesion: 0.18
Nodes (7): TripRules, Exclusions, Mode, AUTO, MANUAL, SMART, Suggestion

### Community 91 - "PeriodType"
Cohesion: 0.12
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
Cohesion: 0.11
Nodes (7): SyncWorker, GoogleScreen(), Info(), PreviewBlock(), hasPushAccess(), chooseMath(), rekey()

### Community 98 - "TxType"
Cohesion: 0.15
Nodes (16): Parsed, TxKind, CASHBACK, FEE, PLAIN, REFUND, WITHDRAWAL, TxType (+8 more)

### Community 99 - "ReceiptPlan.kt"
Cohesion: 0.29
Nodes (8): build(), Line, mixedTrips(), Mode, CATEGORIES, ITEMS, ONE, plain()

### Community 100 - "SmartReview.kt"
Cohesion: 0.25
Nodes (13): ZeniSheet(), AnswerRow(), BulkCard(), CheckNewSheet(), ItemDetails(), MathCard(), ProposalCard(), ProposalStyle (+5 more)

### Community 103 - "Purpose"
Cohesion: 0.16
Nodes (3): Purpose, PurposeDialog(), PurposeDailyTest

### Community 105 - "ReceiptDupScreen"
Cohesion: 0.16
Nodes (9): DupDecisions, ReceiptDupScreen(), Counter(), Photo(), progressLine(), ReceiptRow(), ReceiptScreen(), receiptStatusText() (+1 more)

### Community 106 - ".itemsToJson"
Cohesion: 0.21
Nodes (6): ReceiptTables, ReceiptItem, save(), tripOfItem(), itemKey(), ReceiptsFromSheetTest

### Community 108 - "release-candidate.yml (модуль)"
Cohesion: 0.20
Nodes (10): GH_TOKEN, rc, environment, runs-on, steps, timeout-minutes, env, name (+2 more)

### Community 109 - "rollback.yml (модуль)"
Cohesion: 0.20
Nodes (10): default, description, type, dry_run, to, on, workflow_dispatch, description (+2 more)

### Community 110 - "CollectionList"
Cohesion: 0.34
Nodes (13): ColChip(), CollectionError(), CollectionList(), CollectionScreen(), day(), deltaColor(), fmtQty(), Head() (+5 more)

### Community 112 - "KnowledgeBackup"
Cohesion: 0.33
Nodes (5): KnowledgeBackup, Check, Entry, Manifest, Report

### Community 113 - ".load"
Cohesion: 0.14
Nodes (5): HeaderArtCard(), Appearance, HeaderArt, Art, HeaderArtTest

### Community 114 - "release-candidate.yml (модуль)"
Cohesion: 0.22
Nodes (9): with, cache-read-only, distribution, fetch-depth, java-version, name, path, ref (+1 more)

### Community 115 - "ReceiptDup"
Cohesion: 0.31
Nodes (6): ReceiptDup, Level, LIKELY, POSSIBLE, Match, Pair2

### Community 117 - "IconLibrary"
Cohesion: 0.29
Nodes (3): IconLibrary, Group, Item

### Community 119 - "Status"
Cohesion: 0.25
Nodes (8): Status, DOWN, FIRST_IN_STORE, NEW_PRODUCT, NO_PRICE, SAME, UNKNOWN_PRODUCT, UP

### Community 120 - ".restore"
Cohesion: 0.08
Nodes (5): Special, TagsToSubs, baseAmount(), pull(), feeCategory()

### Community 121 - "Recurring"
Cohesion: 0.33
Nodes (5): Recurring, Suggestion, DueRecurringBanner(), RecurringDialog(), RecurringScreen()

### Community 125 - "BankFxTest"
Cohesion: 0.18
Nodes (3): Fx, Info, BankFxTest

### Community 126 - "ZeniActivity.kt"
Cohesion: 0.07
Nodes (9): Seed, MonetaTheme(), isTab(), LockScreen(), OnboardingScreen(), SplashOverlay(), Tab, ZeniActivity (+1 more)

### Community 127 - "ScanScreen (модуль)"
Cohesion: 0.33
Nodes (6): RFilter, ALL, ARCHIVE, ERR, REVIEW, WORK

### Community 138 - "IconStudio.kt"
Cohesion: 0.10
Nodes (7): Choice(), DeleteAccountFlow(), DeletedAccountsDialog(), restoreAccount(), SwipeToConfirm(), Warn(), SliderRow()

### Community 139 - "BudgetCard"
Cohesion: 0.43
Nodes (5): BudgetBar(), BudgetCard(), budgetColor(), BudgetDialog(), BudgetsScreen()

### Community 140 - "ColorEditor"
Cohesion: 0.13
Nodes (17): Contrast, Hsl, Hsv, argb(), autoGlyph(), backdropOf(), BasicHex(), color() (+9 more)

### Community 142 - "tripStateColor"
Cohesion: 0.47
Nodes (4): ReceiptTripCard(), TripRow(), TripSheet(), tripStateColor()

### Community 143 - "AppearanceScreen"
Cohesion: 0.40
Nodes (8): AppearanceScreen(), BackdropSection(), Mini(), Preview(), Section(), Segmented(), ThemeCard(), Palette

### Community 144 - ".resolve"
Cohesion: 0.13
Nodes (7): MerchantDirectory, Entry, Source, BANK, HISTORY, KNOWN, MerchantSelectorTest

### Community 147 - "SubMode"
Cohesion: 0.25
Nodes (6): SubMode, ASK, MERCHANT, NONE, RULES, TYPE

### Community 150 - "MerchantRuleEntity"
Cohesion: 0.15
Nodes (6): MerchantRuleEntity, SourceRuleEntity, Importer, OldLinks, RuleIssues, Issue

### Community 151 - "Basis"
Cohesion: 0.20
Nodes (10): Basis, GEMINI, GROUP, HISTORY, MANUAL, MERCHANT, NONE, RULE (+2 more)

### Community 153 - "AppDb"
Cohesion: 0.14
Nodes (4): AppDb, Knowledge, ReceiptMerchantChange, pickMerchant()

## Knowledge Gaps
- **162 isolated node(s):** `AlreadySaved`, `Error`, `New`, `None`, `Auto` (+157 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 522 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **53 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `CategoryEntity` connect `OperationEntity` to `startOfDay`, `ManualPurchaseTest.kt`, `BankTransferTest.kt`, `База Room и журнал пушей`, `Daily`, `QuickSaveTest`, `Строки таблицы и счета`, `.process`, `SmartClassifier.kt`, `.build`, `.cards`, `.resolve`, `Pro-листы таблицы`, `AddScreen`, `MerchantRuleEntity`, `asserttrue`, `Коллекция товаров`, `AppDb`, `Доски (Boards)`, `PushJournalTest.kt`, `IconLook`, `Приёмка и сохранение чеков`, `HomeScreen.kt`, `applicationprovider`, `TripEntity`, `OperationEntity`, `ContextClassificationTest (модуль)`, `.afterSave`, `.of`, `AppRoot`, `ThailandBankTest (модуль)`, `TravelReceiptTest (модуль)`, `SmartClassificationTest (модуль)`, `BankSafetyTest (модуль)`, `ProgressWrappedTest`, `FullRestoreTest.kt`, `Integrity (модуль)`, `Logic.kt`, `MerchantTypes`, `money`, `Block5Test`, `TripRules`, `SmartReview.kt`, `assertnull`, `Purpose`, `.itemsToJson`, `TravelStage3Test.kt`, `.restore`?**
  _High betweenness centrality (0.105) - this node is a cross-community bridge._
- **Are the 28 inferred relationships involving `OperationEntity` (e.g. with `.apply()` and `.r167_addItem_toBankLinkedReceipt_doesNotIncreaseCharge()`) actually correct?**
  _`OperationEntity` has 28 INFERRED edges - model-reasoned connections that need verification._
- **What connects `AlreadySaved`, `Error`, `New` to the rest of the system?**
  _162 weakly-connected nodes found - possible missing edges._
- **Should `startOfDay` be split into smaller, more focused modules?**
  _Cohesion score 0.1341991341991342 - nodes in this community are weakly interconnected._
- **Why does `AccountEntity` connect `OperationEntity` to `ManualPurchaseTest.kt`, `BankTransferTest.kt`, `База Room и журнал пушей`, `Строки таблицы и счета`, `IconStudio.kt`, `.process`, `Pro-листы таблицы`, `MerchantRuleEntity`, `AppDb`, `Доски (Boards)`, `PushJournalTest.kt`, `Приёмка и сохранение чеков`, `TripEntity`, `OperationEntity`, `ContextClassificationTest (модуль)`, `.of`, `AppRoot`, `ManualPurchaseScreen`, `ThailandBankTest (модуль)`, `SavedReceipt`, `TravelReceiptTest (модуль)`, `SmartClassificationTest (модуль)`, `AccountMatch (модуль)`, `DesignPolishTest (модуль)`, `BankSafetyTest (модуль)`, `ProgressWrappedTest`, `FullRestoreTest.kt`, `BudgetEntity`, `Integrity (модуль)`, `money`, `Block5Test`, `TripRules`, `TxType`, `.itemsToJson`, `TravelStage3Test.kt`, `PriceDiscountTest`, `.restore`, `BankFxTest`?**
  _High betweenness centrality (0.068) - this node is a cross-community bridge._
- **Are the 31 inferred relationships involving `CategoryEntity` (e.g. with `.run()` and `pull()`) actually correct?**
  _`CategoryEntity` has 31 INFERRED edges - model-reasoned connections that need verification._
- **Should `Backdrop.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.13538461538461538 - nodes in this community are weakly interconnected._