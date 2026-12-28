# Graph Report - notiflog  (2026-12-28)

## Corpus Check
- 206 files · ~282,277 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 31 file(s) not represented in the graph (top: .xml 22, (none) 2, .properties 2)

## Summary
- 3931 nodes · 12430 edges · 156 communities (100 shown, 56 thin omitted)
- Extraction: 93% EXTRACTED · 7% INFERRED · 0% AMBIGUOUS · INFERRED: 874 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `81bb9999`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- SheetFormat
- PushLogScreen.kt
- Backdrop.kt
- AppIcons.kt
- База Room и журнал пушей
- ScanScreen.kt
- money
- .clear
- ImportTest.kt
- QuickSaveTest
- Строки таблицы и счета
- Хранилище знаний
- DesignSystem.kt
- .process
- AccountsV9Test.kt
- Text
- CategoryEntity
- GameRefsTest
- CategoryEntity
- .overview
- .afterOpen
- KnMerchant
- assertfalse
- Коллекция товаров
- ProductSplitTest.kt
- Доски (Boards)
- .handle
- .afterSave
- ReceiptQueue
- Формат Pro-листов
- Приёмка и сохранение чеков
- LogicTest.kt
- BackupSafety
- StatusEngine
- HomeScreen.kt
- .build
- Репозиторий знаний
- CatMatchTest
- .classify
- AppRoot
- PushLogEntity
- ContextClassificationTest (модуль)
- UpdateUi.kt
- MerchantPicker
- AppDb
- ScanScreen.kt
- OperationEntity
- CatIcon
- MerchantName
- ManualPurchase
- ThailandBankTest (модуль)
- Boards (модуль)
- TripScreen.kt
- BankTransferTest.kt
- .norm
- KnTaxon
- runblocking
- CollectionList
- ReceiptMath
- PriceIntel
- DesignPolishTest (модуль)
- BankSafetyTest (модуль)
- TripEntity
- GameLevelsTest
- SmartReview.kt
- .clear
- ThemesTest.kt
- KnTaxon
- GameBlockTest
- .itemsFromJson
- TravelReceiptTest.kt
- Integrity (модуль)
- .add
- PrefsBackup
- MerchantTypes
- SmartClassification171Test.kt
- ReceiptPlan.kt
- MerchantName
- XlsxReader
- ci.yml (модуль)
- release.yml (модуль)
- release.yml (модуль)
- Progress (модуль)
- GameLaddersTest
- GoogleAuth.kt
- Block5Test
- Theme.kt
- release-candidate.yml (модуль)
- FullRestoreTest.kt
- MonetaApp
- MerchantName
- ci.yml (модуль)
- SecretStore
- rollback.yml (модуль)
- rollback.yml (модуль)
- IconStudio.kt
- .work
- Group
- MerchantPicker
- Backdrop
- assertnull
- assertnull
- ReceiptStuckTest.kt
- ReceiptEntity
- BackdropTest.kt
- release-candidate.yml (модуль)
- rollback.yml (модуль)
- DailyTest
- .cards
- assertnotnull
- release-candidate.yml (модуль)
- TripPicker.kt
- AccountEntity
- Analysis
- Test
- .restore
- ReceiptQueue.kt
- Logic.kt
- ManualPurchaseScreen
- CustomIcons.kt
- ScanScreen (модуль)
- ReceiptDateTest.kt
- ReceiptQueue
- RecognitionLog
- .onCreate
- jsonobject
- ZeniScreens.kt
- KnowledgeTest
- money
- State
- AccountsV9Test.kt
- MerchantSelectorTest
- RepeatOperationTest
- ReceiptItem
- SubMode
- TransferEntity
- KnowledgeBackup
- NewTripDialog
- Lvl
- Status
- Kind
- Fail
- DeleteAccountFlow
- Callback
- groupVote
- StatusScreen
- NetworkCallback

## God Nodes (most connected - your core abstractions)
1. `MonetaDao` - 174 edges
2. `CategoryEntity` - 143 edges
3. `OperationEntity` - 143 edges
4. `AccountEntity` - 113 edges
5. `Text` - 108 edges
6. `ReceiptEntity` - 90 edges
7. `ReceiptItem` - 78 edges
8. `money()` - 74 edges
9. `MonetaApp` - 57 edges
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

## Communities (156 total, 56 thin omitted)

### Community 0 - "SheetFormat"
Cohesion: 0.05
Nodes (21): create(), email(), ensureLayout(), ensureSpreadsheet(), info(), read(), Result, run() (+13 more)

### Community 1 - "PushLogScreen.kt"
Cohesion: 0.24
Nodes (9): PushStatus, Compare(), Field(), kindLabel(), LogRow(), PushLogCardScreen(), PushLogScreen(), statusColor() (+1 more)

### Community 2 - "Backdrop.kt"
Cohesion: 0.13
Nodes (7): backdrop(), BackdropAnchor, backdropList(), backdropRoot(), rememberBackdropAnchor(), rememberSegs(), Segs

### Community 3 - "AppIcons.kt"
Cohesion: 0.13
Nodes (9): AppIconImage(), IconCard(), IconPreview(), PreviewMode, HOME, LIST, LOCK, SPLASH (+1 more)

### Community 4 - "База Room и журнал пушей"
Cohesion: 0.05
Nodes (9): MonetaDao, BaseCurrency, CatUsage, Importer, OldLinks, PushLinkEntity, PushLogEntity, Rates (+1 more)

### Community 6 - "money"
Cohesion: 0.08
Nodes (40): money(), moneyRaw(), moneyShort(), symbol(), BudgetBar(), BudgetCard(), budgetColor(), BudgetDialog() (+32 more)

### Community 7 - ".clear"
Cohesion: 0.17
Nodes (6): ReceiptAi, AiException, Result, Stats, Tree, ReceiptData

### Community 8 - "ImportTest.kt"
Cohesion: 0.14
Nodes (6): ImpOp, ImportParser, ImportResult, ImpTransfer, ParsedImport, ImportTest

### Community 10 - "Строки таблицы и счета"
Cohesion: 0.11
Nodes (4): push(), SheetRows, CatStats, GoogleTest

### Community 12 - "DesignSystem.kt"
Cohesion: 0.08
Nodes (32): clean(), signedMoney(), AccountScreen(), BalanceSpark(), dayLabel(), MiniStat(), AppIconScreen(), fabVisible() (+24 more)

### Community 13 - ".process"
Cohesion: 0.08
Nodes (10): PushItemEntity, PushProcessor, Reparsed, Trace, TripChoice, Auto, Picked, InboxCard() (+2 more)

### Community 15 - "Text"
Cohesion: 0.09
Nodes (41): Text, dayTitle(), evalExpr(), fullName(), orderByUsage(), AddScreen(), BasicField(), CalculatorDialog() (+33 more)

### Community 16 - "CategoryEntity"
Cohesion: 0.13
Nodes (29): CategoryStatus, CONFIRM, KNOWN, PROPOSED, classify(), compatible(), contextCategory(), d() (+21 more)

### Community 18 - "CategoryEntity"
Cohesion: 0.11
Nodes (18): Budgets, BudgetState, RateBook, BudgetEntity, CategoryEntity, OperationEntity, OpType, RateEntity (+10 more)

### Community 20 - ".overview"
Cohesion: 0.13
Nodes (3): Pro, Calc, ProSheetsTest

### Community 21 - ".afterOpen"
Cohesion: 0.20
Nodes (4): ControlTotals, MigrationGuard, Gen, Report

### Community 22 - "KnMerchant"
Cohesion: 0.12
Nodes (19): KnLog, KnMerchantAlias, KnProductAlias, KnRule, RuleScope, KnIntegrity, Counts, Issue (+11 more)

### Community 24 - "Коллекция товаров"
Cohesion: 0.15
Nodes (11): KnProduct, ZeniCollection, Price, ProductCard, ProductRow, Stats, StoreCard, StoreCmp (+3 more)

### Community 25 - "ProductSplitTest.kt"
Cohesion: 0.09
Nodes (20): ApiError, call(), classify(), Outcome, API_DISABLED, BAD_KEY, BILLING, EMPTY (+12 more)

### Community 26 - "Доски (Boards)"
Cohesion: 0.15
Nodes (7): Area, Board, Boards, Input, ChartSpec, NumFmt, Styled

### Community 28 - ".afterSave"
Cohesion: 0.12
Nodes (14): KnText, Measures, MerchantMatcher, Match, Ambiguous, Known, New, Query (+6 more)

### Community 29 - "ReceiptQueue"
Cohesion: 0.18
Nodes (3): AppIcons, Variant, AppIconTest

### Community 31 - "Приёмка и сохранение чеков"
Cohesion: 0.17
Nodes (5): Outcome, AlreadySaved, Error, Saved, AcceptanceTest

### Community 32 - "LogicTest.kt"
Cohesion: 0.06
Nodes (26): Retention, Candle, Candles, Export, calc(), PeriodType, DAY, MONTH (+18 more)

### Community 33 - "BackupSafety"
Cohesion: 0.15
Nodes (6): BackupSafety, Counts, Head, Slot, Found, BackupSafetyTest

### Community 34 - "StatusEngine"
Cohesion: 0.05
Nodes (46): StatusEngine, Check, Group, AI, APP, BACKUP, BANK, DATA (+38 more)

### Community 35 - "HomeScreen.kt"
Cohesion: 0.04
Nodes (4): SparkMode, Banner, GameQueue, BarHint

### Community 36 - ".build"
Cohesion: 0.14
Nodes (8): QuickInput, Template, SaveSummary, Lines, SaveBanner(), SaveFeedback, Event, SummaryRow()

### Community 38 - "CatMatchTest"
Cohesion: 0.22
Nodes (3): CatMatch, Pick, CatMatchTest

### Community 39 - ".classify"
Cohesion: 0.05
Nodes (24): AccountMatch, Hit, Classifier, Parsed, TxKind, CASHBACK, FEE, PLAIN (+16 more)

### Community 40 - "AppRoot"
Cohesion: 0.08
Nodes (37): Daily, Cell, Day, Line, Mode, ACTIVITY, INCOME, OPS (+29 more)

### Community 41 - "PushLogEntity"
Cohesion: 0.14
Nodes (10): OpConvert, Preview, TransferRouteEntity, CategoryChips(), ConvertOpDialog(), ConvertTransferDialog(), Frame(), PreviewBlock() (+2 more)

### Community 43 - "UpdateUi.kt"
Cohesion: 0.14
Nodes (5): TripSheet, UpdateDialog(), UpdateState, Release, Updater

### Community 44 - "MerchantPicker"
Cohesion: 0.21
Nodes (18): Seed, applyBase(), Bullet(), CheckLine(), CurrencyStep(), fieldColors(), GeminiStep(), GoogleStep() (+10 more)

### Community 45 - "AppDb"
Cohesion: 0.10
Nodes (11): AppDb, KnMerchant, Knowledge, Learning, Decision, ProductChoice, Report, MerchantIdentity (+3 more)

### Community 48 - "CatIcon"
Cohesion: 0.13
Nodes (16): AccountKind, DeletedAccountsDialog(), restoreAccount(), ExportDialog(), AccountDialog(), AccountGroups, AccountRow(), AccountsScreen() (+8 more)

### Community 50 - "ManualPurchase"
Cohesion: 0.14
Nodes (9): newId(), ManualPurchase, Line, Match, Plan, Result, Error, Saved (+1 more)

### Community 51 - "ThailandBankTest (модуль)"
Cohesion: 0.18
Nodes (3): Info, ReceiptBankMatch, ThailandBankTest

### Community 52 - "Boards (модуль)"
Cohesion: 0.12
Nodes (17): St, BOLD, CARD, CARD_LABEL, CARD_SUB, CARD_VALUE, HEAD, HEAD_R (+9 more)

### Community 53 - "TripScreen.kt"
Cohesion: 0.24
Nodes (5): ReceiptSaver, AddPlan, DeletePlan, Draft, RemovePlan

### Community 55 - ".norm"
Cohesion: 0.24
Nodes (3): ProductSplit, Result, ProductSplitTest

### Community 58 - "CollectionList"
Cohesion: 0.30
Nodes (14): ColChip(), CollectionError(), CollectionList(), CollectionScreen(), day(), deltaColor(), fmtQty(), Head() (+6 more)

### Community 59 - "ReceiptMath"
Cohesion: 0.13
Nodes (8): Currency, ReceiptMath, Check, Option, Status, AMBIGUOUS, MISMATCH, OK

### Community 60 - "PriceIntel"
Cohesion: 0.17
Nodes (14): PriceIntel, Assortment, Check, Delta, Dir, DOWN, SAME, UP (+6 more)

### Community 61 - "DesignPolishTest (модуль)"
Cohesion: 0.17
Nodes (5): balanceSteps(), BalStep, GroupDigits, OffsetMapping, DesignPolishTest

### Community 63 - "TripEntity"
Cohesion: 0.06
Nodes (41): Country, TripEntity, rootMap(), TripRules, Exclusions, Mode, AUTO, MANUAL (+33 more)

### Community 64 - "GameLevelsTest"
Cohesion: 0.13
Nodes (7): GameFx, Ev, Ach, Batch, Level, Rank, GameLevelsTest

### Community 65 - "SmartReview.kt"
Cohesion: 0.23
Nodes (12): ZeniSheet(), AnswerRow(), BulkCard(), CheckNewSheet(), ItemDetails(), MathCard(), ProposalCard(), RuleSheet() (+4 more)

### Community 67 - "ThemesTest.kt"
Cohesion: 0.18
Nodes (3): Appearance, themeIdOf(), ThemesTest

### Community 68 - "KnTaxon"
Cohesion: 0.23
Nodes (6): KnTaxon, Taxonomy, AddResult, Added, Duplicate, Invalid

### Community 72 - "Integrity (модуль)"
Cohesion: 0.17
Nodes (8): Integrity, Issue, Level, ERROR, INFO, OK, WARN, Money

### Community 73 - ".add"
Cohesion: 0.15
Nodes (5): ReceiptImage, Added, Duplicate, Ok, Similar

### Community 75 - "MerchantTypes"
Cohesion: 0.14
Nodes (15): MerchantTypes, Ctx, CLOTHING, COSMETICS, ELECTRONICS, FOOD_SERVICE, GROCERY, OTHER (+7 more)

### Community 76 - "SmartClassification171Test.kt"
Cohesion: 0.17
Nodes (3): Doc, ItemMoney, SmartClassification171Test

### Community 77 - "ReceiptPlan.kt"
Cohesion: 0.29
Nodes (8): build(), Line, mixedTrips(), Mode, CATEGORIES, ITEMS, ONE, plain()

### Community 78 - "MerchantName"
Cohesion: 0.11
Nodes (11): Setup, DayPart, DAY, EVENING, MORNING, NIGHT, Flow, COMPLETED (+3 more)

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
Cohesion: 0.10
Nodes (26): Achievement, historyOps(), HistoryReport, ladder(), LadderDef, Level, level(), Log (+18 more)

### Community 85 - "GoogleAuth.kt"
Cohesion: 0.15
Nodes (5): await(), GoogleAuth, GoogleScreen(), Info(), PreviewBlock()

### Community 88 - "release-candidate.yml (модуль)"
Cohesion: 0.13
Nodes (14): concurrency, cancel-in-progress, group, ref, jobs, name, on, workflow_dispatch (+6 more)

### Community 90 - "MonetaApp"
Cohesion: 0.07
Nodes (4): SyncWorker, MonetaApp, Prefs, feeKey()

### Community 92 - "ci.yml (модуль)"
Cohesion: 0.14
Nodes (14): jobs, tests, if, name, run, uses, with, runs-on (+6 more)

### Community 93 - "SecretStore"
Cohesion: 0.16
Nodes (6): SecretStore, State, ENCRYPTED, NONE, PLAIN_FALLBACK, UNREADABLE

### Community 94 - "rollback.yml (модуль)"
Cohesion: 0.15
Nodes (12): concurrency, cancel-in-progress, group, jobs, rollback, name, permissions, contents (+4 more)

### Community 95 - "rollback.yml (модуль)"
Cohesion: 0.15
Nodes (13): GH_TOKEN, TO, steps, env, if, name, run, uses (+5 more)

### Community 96 - "IconStudio.kt"
Cohesion: 0.05
Nodes (28): Contrast, Hsl, Hsv, IconLook, IconLibrary, Group, Item, StudioPrefs (+20 more)

### Community 98 - "Group"
Cohesion: 0.25
Nodes (8): Group, AVAILABLE, CRYPTO, DEBT, INVEST, OTHER, SAVINGS, UNKNOWN

### Community 99 - "MerchantPicker"
Cohesion: 0.26
Nodes (9): MerchantDirectory, Entry, Source, BANK, HISTORY, KNOWN, MerchantPick, MerchantPicker() (+1 more)

### Community 100 - "Backdrop"
Cohesion: 0.36
Nodes (4): Backdrop, Bg, Cfg, Layout

### Community 101 - "assertnull"
Cohesion: 0.27
Nodes (9): AppearanceScreen(), BackdropSection(), Mini(), Preview(), Section(), Segmented(), ThemeCard(), SaveSound (+1 more)

### Community 105 - "ReceiptEntity"
Cohesion: 0.14
Nodes (11): DupDecisions, ReceiptEntity, ReceiptStatus, ReceiptDup, Level, LIKELY, POSSIBLE, Match (+3 more)

### Community 108 - "release-candidate.yml (модуль)"
Cohesion: 0.20
Nodes (10): GH_TOKEN, rc, environment, runs-on, steps, timeout-minutes, env, name (+2 more)

### Community 109 - "rollback.yml (модуль)"
Cohesion: 0.20
Nodes (10): default, description, type, dry_run, to, on, workflow_dispatch, description (+2 more)

### Community 112 - ".cards"
Cohesion: 0.05
Nodes (18): Purpose, Wrapped, Card, Period, Span, ALL, DAY, MONTH (+10 more)

### Community 113 - "assertnotnull"
Cohesion: 0.15
Nodes (4): HeaderArtCard(), HeaderArt, Art, HeaderArtTest

### Community 114 - "release-candidate.yml (модуль)"
Cohesion: 0.22
Nodes (9): with, cache-read-only, distribution, fetch-depth, java-version, name, path, ref (+1 more)

### Community 117 - "AccountEntity"
Cohesion: 0.12
Nodes (8): Backup, Content, AccountEntity, MerchantRuleEntity, SourceRuleEntity, RuleIssues, Issue, lastCategory()

### Community 119 - "Test"
Cohesion: 0.25
Nodes (8): Status, DOWN, FIRST_IN_STORE, NEW_PRODUCT, NO_PRICE, SAME, UNKNOWN_PRODUCT, UP

### Community 120 - ".restore"
Cohesion: 0.09
Nodes (5): Special, TagsToSubs, baseAmount(), pull(), feeCategory()

### Community 122 - "ReceiptQueue.kt"
Cohesion: 0.05
Nodes (4): RecurringWorker, KeepAliveService, PushListener, MonetaWidget

### Community 123 - "Logic.kt"
Cohesion: 0.11
Nodes (14): Analytics, Delta, Merchant, Summary, Currency, CustomPeriod, DateRange, isExpression() (+6 more)

### Community 126 - "CustomIcons.kt"
Cohesion: 0.13
Nodes (7): Art, ArtIcon(), CustomIcon(), IconFiles, L, path(), WalletRedMint()

### Community 127 - "ScanScreen (модуль)"
Cohesion: 0.33
Nodes (6): RFilter, ALL, ARCHIVE, ERR, REVIEW, WORK

### Community 134 - ".onCreate"
Cohesion: 0.11
Nodes (5): Observer, hasPushAccess(), Tab, ZeniActivity, AuthenticationCallback

### Community 138 - "ZeniScreens.kt"
Cohesion: 0.43
Nodes (7): BackHandlerCompat(), ItemRow(), ManualPurchaseScreen(), num(), Pick, plain(), valid()

### Community 139 - "KnowledgeTest"
Cohesion: 0.11
Nodes (3): KnowledgeTest, Callback, Callback

### Community 140 - "money"
Cohesion: 0.14
Nodes (7): TransferEntity, balances(), Input, DeletePreview, Effect, Info, DeleteConfirmTest

### Community 146 - "ReceiptItem"
Cohesion: 0.16
Nodes (5): ReceiptItem, save(), tripOfItem(), itemKey(), ReceiptTest

### Community 147 - "SubMode"
Cohesion: 0.25
Nodes (6): SubMode, ASK, MERCHANT, NONE, RULES, TYPE

### Community 150 - "TransferEntity"
Cohesion: 0.20
Nodes (10): Basis, GEMINI, GROUP, HISTORY, MANUAL, MERCHANT, NONE, RULE (+2 more)

### Community 152 - "KnowledgeBackup"
Cohesion: 0.33
Nodes (5): KnowledgeBackup, Check, Entry, Manifest, Report

### Community 155 - "Lvl"
Cohesion: 0.40
Nodes (5): Lvl, BAD, INFO, OK, WARN

### Community 157 - "Status"
Cohesion: 0.25
Nodes (8): Status, AMBIGUOUS, CONFIRM, DAMAGED, KNOWN, MISSING, RECOGNIZED, UNREADABLE

### Community 158 - "Kind"
Cohesion: 0.25
Nodes (8): Kind, AVG_PURCHASE, BUDGET, CATEGORY_CHANGE, CATEGORY_SHARE, PRICE_CHANGE, RECURRING, WEEKDAY

### Community 161 - "Fail"
Cohesion: 0.29
Nodes (7): Fail, BAD_KEY, BAD_RESPONSE, MODEL, NETWORK, OVERLOADED, QUOTA

### Community 162 - "DeleteAccountFlow"
Cohesion: 0.53
Nodes (4): Choice(), DeleteAccountFlow(), SwipeToConfirm(), Warn()

### Community 164 - "groupVote"
Cohesion: 0.60
Nodes (5): GroupVote, groupVote(), Agree, Conflict, None

### Community 166 - "StatusScreen"
Cohesion: 0.09
Nodes (18): healthLines(), leftText(), ReadinessRing(), ringColor(), ru(), shortName(), StatusCheckRow(), statusSubtitle() (+10 more)

## Knowledge Gaps
- **224 isolated node(s):** `Auto`, `Picked`, `None`, `New`, `None` (+219 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 615 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **56 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `CategoryEntity` connect `CategoryEntity` to `База Room и журнал пушей`, `ScanScreen.kt`, `money`, `QuickSaveTest`, `Строки таблицы и счета`, `money`, `.process`, `Text`, `CategoryEntity`, `GameRefsTest`, `MerchantSelectorTest`, `RepeatOperationTest`, `.overview`, `ReceiptItem`, `KnMerchant`, `assertfalse`, `Коллекция товаров`, `Доски (Boards)`, `.handle`, `Приёмка и сохранение чеков`, `LogicTest.kt`, `.build`, `groupVote`, `CatMatchTest`, `AppRoot`, `PushLogEntity`, `ContextClassificationTest (модуль)`, `AppDb`, `OperationEntity`, `ManualPurchase`, `ThailandBankTest (модуль)`, `BankTransferTest.kt`, `KnTaxon`, `runblocking`, `BankSafetyTest (модуль)`, `TripEntity`, `GameLevelsTest`, `SmartReview.kt`, `GameBlockTest`, `.itemsFromJson`, `TravelReceiptTest.kt`, `Integrity (модуль)`, `Progress (модуль)`, `GameLaddersTest`, `Block5Test`, `FullRestoreTest.kt`, `IconStudio.kt`, `ReceiptEntity`, `DailyTest`, `.cards`, `AccountEntity`, `.restore`, `Logic.kt`?**
  _High betweenness centrality (0.120) - this node is a cross-community bridge._
- **Are the 36 inferred relationships involving `CategoryEntity` (e.g. with `.run()` and `pull()`) actually correct?**
  _`CategoryEntity` has 36 INFERRED edges - model-reasoned connections that need verification._
- **What connects `Auto`, `Picked`, `None` to the rest of the system?**
  _224 weakly-connected nodes found - possible missing edges._
- **Should `SheetFormat` be split into smaller, more focused modules?**
  _Cohesion score 0.05175438596491228 - nodes in this community are weakly interconnected._
- **Why does `OperationEntity` connect `CategoryEntity` to `База Room и журнал пушей`, `money`, `QuickSaveTest`, `Строки таблицы и счета`, `money`, `.process`, `DesignSystem.kt`, `Text`, `GameRefsTest`, `RepeatOperationTest`, `ReceiptItem`, `.overview`, `assertfalse`, `Коллекция товаров`, `Доски (Boards)`, `Приёмка и сохранение чеков`, `LogicTest.kt`, `.build`, `AppRoot`, `PushLogEntity`, `ContextClassificationTest (модуль)`, `AppDb`, `OperationEntity`, `ManualPurchase`, `ThailandBankTest (модуль)`, `TripScreen.kt`, `DesignPolishTest (модуль)`, `TripEntity`, `GameLevelsTest`, `GameBlockTest`, `.itemsFromJson`, `Integrity (модуль)`, `Progress (модуль)`, `GameLaddersTest`, `Block5Test`, `DailyTest`, `.cards`, `AccountEntity`, `.restore`, `Logic.kt`?**
  _High betweenness centrality (0.078) - this node is a cross-community bridge._
- **Are the 31 inferred relationships involving `OperationEntity` (e.g. with `.apply()` and `AddScreen()`) actually correct?**
  _`OperationEntity` has 31 INFERRED edges - model-reasoned connections that need verification._
- **Should `Backdrop.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.13105413105413105 - nodes in this community are weakly interconnected._