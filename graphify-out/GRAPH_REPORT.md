# Graph Report - notiflog  (2026-12-28)

## Corpus Check
- 202 files · ~274,863 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 31 file(s) not represented in the graph (top: .xml 22, (none) 2, .properties 2)

## Summary
- 3850 nodes · 12173 edges · 169 communities (112 shown, 57 thin omitted)
- Extraction: 93% EXTRACTED · 7% INFERRED · 0% AMBIGUOUS · INFERRED: 863 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `fde8ff05`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- SheetFormat
- PushLogScreen.kt
- Backdrop.kt
- .restore
- База Room и журнал пушей
- ScanScreen.kt
- ReceiptStuckTest.kt
- .clear
- ImportTest.kt
- SaveFeedback.kt
- Строки таблицы и счета
- Хранилище знаний
- DesignSystem.kt
- .process
- AccountsV9Test.kt
- TripDetail
- CategoryEntity
- KnowledgeTest
- Span
- KnProductAlias
- .overview
- Text
- KnowledgeTest
- assertfalse
- Коллекция товаров
- ProductSplitTest.kt
- Доски (Boards)
- .handle
- .afterSave
- ReceiptQueue
- Формат Pro-листов
- Приёмка и сохранение чеков
- PeriodType
- BackupSafety
- StatusEngine
- GameOverlay.kt
- KnRule
- Репозиторий знаний
- MerchantSelectorTest
- .classify
- AppRoot
- PushLogEntity
- ContextClassificationTest (модуль)
- WrappedScreen.kt
- MerchantPicker
- .add
- ScanScreen.kt
- OperationEntity
- CatIcon
- MerchantName
- ManualPurchase
- ThailandBankTest (модуль)
- Boards (модуль)
- TripScreen.kt
- TravelReceiptTest (модуль)
- .norm
- KnTaxon
- .decide
- CollectionList
- SmartClassification171Test
- PriceIntel
- DesignPolishTest (модуль)
- BankSafetyTest (модуль)
- KnJson
- applicationprovider
- SmartReview.kt
- .clear
- ThemesTest.kt
- ReceiptMath
- GameBlockTest
- CategoryEntity
- .rate
- Integrity (модуль)
- ReceiptQueue.kt
- MerchantTypes
- ReceiptStuckTest.kt
- Target
- MerchantName
- ReceiptQueue
- ci.yml (модуль)
- release.yml (модуль)
- release.yml (модуль)
- Progress (модуль)
- PurposeDailyTest.kt
- GoogleAuth.kt
- Block5Test
- Theme.kt
- release-candidate.yml (модуль)
- ProSheetsTest
- ZeniActivity.kt
- ColorEditor
- ci.yml (модуль)
- KeepAliveService.kt
- rollback.yml (модуль)
- rollback.yml (модуль)
- WrappedScreen.kt
- ManualPurchaseScreen
- TxType
- RecognitionLog
- IconLibrary
- assertnull
- assertnull
- IconStudio
- ReceiptDupScreen
- IconLook
- MerchantPicker
- release-candidate.yml (модуль)
- rollback.yml (модуль)
- assertequals
- DailyTest
- .onCreate
- assertnotnull
- release-candidate.yml (модуль)
- ReceiptPlan.kt
- TripPicker.kt
- .restore
- Analysis
- Test
- .apply
- ManualPurchaseTest.kt
- .render
- Group
- ManualPurchaseScreen
- BankFxTest
- CustomIcons.kt
- ScanScreen (модуль)
- assertequals
- .add
- LookIcon
- .onCreate
- jsonobject
- ZeniScreens.kt
- KnowledgeBackup
- money
- State
- OffsetMapping
- .work
- KnMerchant
- RepeatOperationTest
- ReceiptItem
- SubMode
- Backdrop
- SmartClassification171Test.kt
- TransferEntity
- IconStudioTest
- Contrast
- .plan
- NewTripDialog
- Lvl
- TableVaultTest
- Kind
- Callback
- Daily
- Fail
- BackdropTest.kt
- DeleteAccountFlow
- .k
- groupVote
- CategoryStatus
- StatusScreen
- ProductStatus
- NetworkCallback

## God Nodes (most connected - your core abstractions)
1. `MonetaDao` - 174 edges
2. `OperationEntity` - 139 edges
3. `CategoryEntity` - 129 edges
4. `AccountEntity` - 111 edges
5. `Text` - 103 edges
6. `ReceiptEntity` - 89 edges
7. `ReceiptItem` - 76 edges
8. `money()` - 74 edges
9. `MonetaApp` - 57 edges
10. `AppDb` - 55 edges

## Surprising Connections (you probably didn't know these)
- `AddScreen()` --calls--> `isExpression()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/AddScreen.kt → moneta/src/main/java/com/kurmashev/moneta/data/Logic.kt
- `historyOps()` --references--> `OperationEntity`  [EXTRACTED]
  moneta/src/main/java/com/kurmashev/moneta/data/Progress.kt → moneta/src/main/java/com/kurmashev/moneta/data/Entities.kt
- `GameOverlay()` --calls--> `Text`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/GameOverlay.kt → moneta/src/main/java/com/kurmashev/moneta/data/GeminiCheck.kt
- `AppRoot()` --calls--> `AccountScreen()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/ZeniActivity.kt → moneta/src/main/java/com/kurmashev/moneta/ui/AccountScreen.kt
- `AppRoot()` --calls--> `AddScreen()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/ZeniActivity.kt → moneta/src/main/java/com/kurmashev/moneta/ui/AddScreen.kt

## Import Cycles
- None detected.

## Communities (169 total, 57 thin omitted)

### Community 0 - "SheetFormat"
Cohesion: 0.21
Nodes (4): SheetFormat, Pal, SheetDef, SheetInfo

### Community 1 - "PushLogScreen.kt"
Cohesion: 0.32
Nodes (8): PushStatus, Compare(), Field(), kindLabel(), LogRow(), PushLogCardScreen(), statusColor(), statusIcon()

### Community 2 - "Backdrop.kt"
Cohesion: 0.13
Nodes (7): backdrop(), BackdropAnchor, backdropList(), backdropRoot(), rememberBackdropAnchor(), rememberSegs(), Segs

### Community 3 - ".restore"
Cohesion: 0.17
Nodes (11): AppIconImage(), IconCard(), IconPreview(), PreviewMode, HOME, LIST, LOCK, SPLASH (+3 more)

### Community 4 - "База Room и журнал пушей"
Cohesion: 0.04
Nodes (6): MonetaDao, CatUsage, PushLinkEntity, PushLogEntity, TransferRouteEntity, shownStatus()

### Community 6 - "ReceiptStuckTest.kt"
Cohesion: 0.08
Nodes (27): moneyShort(), CategoryScreen(), SortToggle(), agoShort(), BarHint, CategoryRow(), CatSlice, Chip() (+19 more)

### Community 7 - ".clear"
Cohesion: 0.18
Nodes (6): ReceiptAi, AiException, Result, Stats, Tree, ReceiptData

### Community 8 - "ImportTest.kt"
Cohesion: 0.08
Nodes (9): Export, ImpOp, ImportParser, ImportResult, ImpTransfer, ParsedImport, XlsxReader, ImportTest (+1 more)

### Community 9 - "SaveFeedback.kt"
Cohesion: 0.12
Nodes (8): QuickInput, Template, SaveSummary, Lines, SaveFeedback, Event, SaveSound, QuickSaveTest

### Community 10 - "Строки таблицы и счета"
Cohesion: 0.08
Nodes (11): AccountEntity, Repeat, baseAmount(), pull(), push(), ReceiptTables, SheetRows, CatStats (+3 more)

### Community 11 - "Хранилище знаний"
Cohesion: 0.08
Nodes (3): KnMerchantAlias, KnJson, KnowledgeDao

### Community 12 - "DesignSystem.kt"
Cohesion: 0.09
Nodes (26): AccountScreen(), BalanceSpark(), dayLabel(), MiniStat(), AppIconScreen(), DeleteOperationDialog(), fabVisible(), Haptic (+18 more)

### Community 13 - ".process"
Cohesion: 0.10
Nodes (11): PushItemEntity, Parsed, PushProcessor, Reparsed, Trace, TripChoice, Auto, Picked (+3 more)

### Community 15 - "TripDetail"
Cohesion: 0.05
Nodes (35): Country, TripRules, Exclusions, Mode, AUTO, MANUAL, SMART, TripStats (+27 more)

### Community 16 - "CategoryEntity"
Cohesion: 0.19
Nodes (21): classify(), compatible(), contextCategory(), d(), Hint, hintFor(), hints(), MerchantHint (+13 more)

### Community 17 - "KnowledgeTest"
Cohesion: 0.10
Nodes (4): Knowledge, KnowledgeTest, Callback, Callback

### Community 18 - "Span"
Cohesion: 0.29
Nodes (7): Span, ALL, DAY, MONTH, QUARTER, WEEK, YEAR

### Community 20 - ".overview"
Cohesion: 0.15
Nodes (6): Area, Board, NumFmt, Styled, Pro, Calc

### Community 21 - "Text"
Cohesion: 0.09
Nodes (42): Text, dayTitle(), fullName(), orderByUsage(), rootMap(), AddScreen(), BasicField(), CalculatorDialog() (+34 more)

### Community 22 - "KnowledgeTest"
Cohesion: 0.14
Nodes (15): create(), email(), ensureLayout(), ensureSpreadsheet(), info(), read(), Result, run() (+7 more)

### Community 24 - "Коллекция товаров"
Cohesion: 0.15
Nodes (11): KnProduct, ZeniCollection, Price, ProductCard, ProductRow, Stats, StoreCard, StoreCmp (+3 more)

### Community 25 - "ProductSplitTest.kt"
Cohesion: 0.09
Nodes (20): ApiError, call(), classify(), Outcome, API_DISABLED, BAD_KEY, BILLING, EMPTY (+12 more)

### Community 26 - "Доски (Boards)"
Cohesion: 0.19
Nodes (3): Boards, Input, ChartSpec

### Community 27 - ".handle"
Cohesion: 0.06
Nodes (8): ControlTotals, MigrationGuard, Gen, Report, rateText(), BankTransferTest, PushJournalTest, Callback

### Community 28 - ".afterSave"
Cohesion: 0.08
Nodes (18): KnText, Measures, Learning, Decision, ProductChoice, Report, MerchantMatcher, Match (+10 more)

### Community 29 - "ReceiptQueue"
Cohesion: 0.09
Nodes (9): SecretStore, State, ENCRYPTED, NONE, PLAIN_FALLBACK, UNREADABLE, AppIcons, Variant (+1 more)

### Community 31 - "Приёмка и сохранение чеков"
Cohesion: 0.18
Nodes (5): Outcome, AlreadySaved, Error, Saved, AcceptanceTest

### Community 32 - "PeriodType"
Cohesion: 0.07
Nodes (20): Candle, Candles, PeriodType, DAY, MONTH, PERIOD, WEEK, YEAR (+12 more)

### Community 33 - "BackupSafety"
Cohesion: 0.15
Nodes (5): BackupSafety, Counts, Head, Slot, BackupSafetyTest

### Community 34 - "StatusEngine"
Cohesion: 0.08
Nodes (28): StatusEngine, Check, Group, AI, APP, BACKUP, BANK, DATA (+20 more)

### Community 35 - "GameOverlay.kt"
Cohesion: 0.06
Nodes (7): Banner, banner(), GameQueue, SaveBanner(), SummaryRow(), achievementIcon(), rarityColor()

### Community 36 - "KnRule"
Cohesion: 0.09
Nodes (24): KnLog, KnProductAlias, KnRule, KnTaxon, RuleScope, KnIntegrity, Counts, Issue (+16 more)

### Community 38 - "MerchantSelectorTest"
Cohesion: 0.11
Nodes (4): SyncWorker, MonetaApp, Prefs, feeKey()

### Community 40 - "AppRoot"
Cohesion: 0.12
Nodes (22): startOfDay(), Confetti(), GameOverlay(), GameWatcher(), InsightsScreen(), PushLogScreen(), checkUpdate(), WrappedScreen() (+14 more)

### Community 41 - "PushLogEntity"
Cohesion: 0.16
Nodes (6): OperationEntity, OpConvert, Preview, ZeniInsights, Insight, OpConvertTest

### Community 43 - "WrappedScreen.kt"
Cohesion: 0.09
Nodes (3): UpdateDialog(), Release, Updater

### Community 44 - "MerchantPicker"
Cohesion: 0.20
Nodes (19): Seed, applyBase(), Bullet(), CheckLine(), CurrencyStep(), fieldColors(), Found, GeminiStep() (+11 more)

### Community 45 - ".add"
Cohesion: 0.25
Nodes (8): Status, AMBIGUOUS, CONFIRM, DAMAGED, KNOWN, MISSING, RECOGNIZED, UNREADABLE

### Community 48 - "CatIcon"
Cohesion: 0.11
Nodes (18): AccountKind, CategoriesScreen(), CategoryDialog(), CatLine(), EditReq, plural(), toColor(), isCustomIcon() (+10 more)

### Community 50 - "ManualPurchase"
Cohesion: 0.24
Nodes (7): ManualPurchase, Line, Match, Plan, Result, Error, Saved

### Community 52 - "Boards (модуль)"
Cohesion: 0.12
Nodes (17): St, BOLD, CARD, CARD_LABEL, CARD_SUB, CARD_VALUE, HEAD, HEAD_R (+9 more)

### Community 53 - "TripScreen.kt"
Cohesion: 0.27
Nodes (4): ReceiptSaver, AddPlan, DeletePlan, RemovePlan

### Community 55 - ".norm"
Cohesion: 0.24
Nodes (3): ProductSplit, Result, ProductSplitTest

### Community 57 - ".decide"
Cohesion: 0.16
Nodes (8): AccountMatch, Hit, PushRouting, Decision, Op, Review, Transfer, AuditTest

### Community 58 - "CollectionList"
Cohesion: 0.30
Nodes (14): ColChip(), CollectionError(), CollectionList(), CollectionScreen(), day(), deltaColor(), fmtQty(), Head() (+6 more)

### Community 59 - "SmartClassification171Test"
Cohesion: 0.25
Nodes (3): Doc, ItemMoney, SmartClassification171Test

### Community 60 - "PriceIntel"
Cohesion: 0.22
Nodes (9): PriceIntel, Check, Delta, Dir, DOWN, SAME, UP, Price (+1 more)

### Community 61 - "DesignPolishTest (модуль)"
Cohesion: 0.28
Nodes (3): balanceSteps(), BalStep, DesignPolishTest

### Community 65 - "SmartReview.kt"
Cohesion: 0.23
Nodes (14): ZeniSheet(), AnswerRow(), BulkCard(), CheckNewSheet(), ItemDetails(), itemKey(), MathCard(), ProposalCard() (+6 more)

### Community 68 - "ReceiptMath"
Cohesion: 0.14
Nodes (8): Currency, ReceiptMath, Check, Option, Status, AMBIGUOUS, MISMATCH, OK

### Community 70 - "CategoryEntity"
Cohesion: 0.11
Nodes (20): AppDb, Budgets, BudgetState, BudgetEntity, CategoryEntity, newId(), OpType, RateEntity (+12 more)

### Community 71 - ".rate"
Cohesion: 0.20
Nodes (3): BaseCurrency, RateBook, Rates

### Community 72 - "Integrity (модуль)"
Cohesion: 0.17
Nodes (8): Integrity, Issue, Level, ERROR, INFO, OK, WARN, Money

### Community 74 - "ReceiptQueue.kt"
Cohesion: 0.23
Nodes (4): Recurring, Suggestion, DueRecurringBanner(), RecurringScreen()

### Community 75 - "MerchantTypes"
Cohesion: 0.17
Nodes (12): MerchantTypes, Ctx, CLOTHING, COSMETICS, ELECTRONICS, FOOD_SERVICE, GROCERY, OTHER (+4 more)

### Community 77 - "Target"
Cohesion: 0.10
Nodes (20): Target, APPEARANCE, BANKS, BATTERY, CURRENCY, DEVICE_SECURITY, GEMINI, GEMINI_RECHECK (+12 more)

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
Cohesion: 0.13
Nodes (20): Achievement, historyOps(), HistoryReport, Level, level(), Log, nextRank(), rankIndex() (+12 more)

### Community 84 - "PurposeDailyTest.kt"
Cohesion: 0.15
Nodes (7): TransferEntity, balances(), BudgetTest, CandlesTest, LogicTest, RetentionTest, TripTablesTest

### Community 85 - "GoogleAuth.kt"
Cohesion: 0.15
Nodes (5): await(), GoogleAuth, GoogleScreen(), Info(), PreviewBlock()

### Community 88 - "release-candidate.yml (модуль)"
Cohesion: 0.13
Nodes (14): concurrency, cancel-in-progress, group, ref, jobs, name, on, workflow_dispatch (+6 more)

### Community 91 - "ColorEditor"
Cohesion: 0.23
Nodes (9): Hsl, Hsv, BasicHex(), color(), ColorEditor(), Seg(), SliderRow(), Swatches() (+1 more)

### Community 92 - "ci.yml (модуль)"
Cohesion: 0.14
Nodes (14): jobs, tests, if, name, run, uses, with, runs-on (+6 more)

### Community 94 - "rollback.yml (модуль)"
Cohesion: 0.15
Nodes (12): concurrency, cancel-in-progress, group, jobs, rollback, name, permissions, contents (+4 more)

### Community 95 - "rollback.yml (модуль)"
Cohesion: 0.15
Nodes (13): GH_TOKEN, TO, steps, env, if, name, run, uses (+5 more)

### Community 98 - "TxType"
Cohesion: 0.17
Nodes (10): TxKind, CASHBACK, FEE, PLAIN, REFUND, WITHDRAWAL, TxType, EXPENSE (+2 more)

### Community 100 - "IconLibrary"
Cohesion: 0.29
Nodes (3): IconLibrary, Group, Item

### Community 101 - "assertnull"
Cohesion: 0.40
Nodes (8): AppearanceScreen(), BackdropSection(), Mini(), Preview(), Section(), Segmented(), ThemeCard(), Palette

### Community 102 - "assertnull"
Cohesion: 0.26
Nodes (6): Assortment, Obs, Source, MANUAL, RECEIPT, CollectionPriceChangeTest

### Community 103 - "IconStudio"
Cohesion: 0.25
Nodes (5): StudioPrefs, IconStudio(), isCustom(), PreviewPlaces(), readableColor()

### Community 105 - "ReceiptDupScreen"
Cohesion: 0.16
Nodes (8): DupDecisions, ReceiptDup, Level, LIKELY, POSSIBLE, Match, Pair2, ReceiptDupScreen()

### Community 108 - "release-candidate.yml (модуль)"
Cohesion: 0.20
Nodes (10): GH_TOKEN, rc, environment, runs-on, steps, timeout-minutes, env, name (+2 more)

### Community 109 - "rollback.yml (модуль)"
Cohesion: 0.20
Nodes (10): default, description, type, dry_run, to, on, workflow_dispatch, description (+2 more)

### Community 110 - "assertequals"
Cohesion: 0.25
Nodes (8): Group, AVAILABLE, CRYPTO, DEBT, INVEST, OTHER, SAVINGS, UNKNOWN

### Community 112 - ".onCreate"
Cohesion: 0.15
Nodes (5): Wrapped, Card, Period, WrappedImage, WrappedPeriodsTest

### Community 113 - "assertnotnull"
Cohesion: 0.15
Nodes (5): HeaderArtCard(), Appearance, HeaderArt, Art, HeaderArtTest

### Community 114 - "release-candidate.yml (модуль)"
Cohesion: 0.22
Nodes (9): with, cache-read-only, distribution, fetch-depth, java-version, name, path, ref (+1 more)

### Community 115 - "ReceiptPlan.kt"
Cohesion: 0.29
Nodes (8): build(), Line, mixedTrips(), Mode, CATEGORIES, ITEMS, ONE, plain()

### Community 117 - ".restore"
Cohesion: 0.08
Nodes (7): Backup, Content, MerchantRuleEntity, SourceRuleEntity, Importer, OldLinks, FullRestoreTest

### Community 119 - "Test"
Cohesion: 0.25
Nodes (8): Status, DOWN, FIRST_IN_STORE, NEW_PRODUCT, NO_PRICE, SAME, UNKNOWN_PRODUCT, UP

### Community 120 - ".apply"
Cohesion: 0.19
Nodes (3): Special, TagsToSubs, feeCategory()

### Community 122 - ".render"
Cohesion: 0.05
Nodes (4): RecurringWorker, KeepAliveService, PushListener, MonetaWidget

### Community 123 - "Group"
Cohesion: 0.10
Nodes (26): calc(), clean(), Currency, CustomPeriod, evalExpr(), isExpression(), money(), moneyRaw() (+18 more)

### Community 125 - "BankFxTest"
Cohesion: 0.17
Nodes (3): Fx, Info, BankFxTest

### Community 126 - "CustomIcons.kt"
Cohesion: 0.19
Nodes (7): Art, ArtIcon(), CustomIcon(), IconFiles, L, path(), WalletRedMint()

### Community 127 - "ScanScreen (модуль)"
Cohesion: 0.33
Nodes (6): RFilter, ALL, ARCHIVE, ERR, REVIEW, WORK

### Community 129 - ".add"
Cohesion: 0.15
Nodes (5): ReceiptImage, Added, Duplicate, Ok, Similar

### Community 130 - "LookIcon"
Cohesion: 0.42
Nodes (8): argb(), autoGlyph(), backdropOf(), effShape(), effStyle(), IconStyleSettings(), LookIcon(), shownGlyph()

### Community 134 - ".onCreate"
Cohesion: 0.10
Nodes (6): Observer, hasPushAccess(), MonetaTheme(), Tab, ZeniActivity, AuthenticationCallback

### Community 138 - "ZeniScreens.kt"
Cohesion: 0.36
Nodes (7): BackHandlerCompat(), ItemRow(), ManualPurchaseScreen(), num(), Pick, plain(), valid()

### Community 139 - "KnowledgeBackup"
Cohesion: 0.33
Nodes (5): KnowledgeBackup, Check, Entry, Manifest, Report

### Community 140 - "money"
Cohesion: 0.31
Nodes (4): DeletePreview, Effect, Info, DeleteConfirmTest

### Community 143 - ".work"
Cohesion: 0.33
Nodes (3): Progress, ReceiptSweepWorker, ReceiptWorker

### Community 144 - "KnMerchant"
Cohesion: 0.08
Nodes (18): KnMerchant, MerchantDirectory, Entry, Source, BANK, HISTORY, KNOWN, MerchantIdentity (+10 more)

### Community 146 - "ReceiptItem"
Cohesion: 0.16
Nodes (5): ReceiptItem, Draft, save(), tripOfItem(), ReceiptTest

### Community 147 - "SubMode"
Cohesion: 0.25
Nodes (6): SubMode, ASK, MERCHANT, NONE, RULES, TYPE

### Community 148 - "Backdrop"
Cohesion: 0.26
Nodes (3): Backdrop, Cfg, Layout

### Community 150 - "TransferEntity"
Cohesion: 0.20
Nodes (10): Basis, GEMINI, GROUP, HISTORY, MANUAL, MERCHANT, NONE, RULE (+2 more)

### Community 153 - ".plan"
Cohesion: 0.43
Nodes (6): GameFx, Ev, Ach, Batch, Level, Rank

### Community 155 - "Lvl"
Cohesion: 0.40
Nodes (5): Lvl, BAD, INFO, OK, WARN

### Community 156 - "TableVaultTest"
Cohesion: 0.17
Nodes (10): Analytics, Delta, Merchant, Summary, DateRange, range(), AnalyticsScreen(), Card() (+2 more)

### Community 157 - "Kind"
Cohesion: 0.25
Nodes (8): Kind, AVG_PURCHASE, BUDGET, CATEGORY_CHANGE, CATEGORY_SHARE, PRICE_CHANGE, RECURRING, WEEKDAY

### Community 159 - "Daily"
Cohesion: 0.13
Nodes (15): Daily, Cell, Day, Line, Mode, ACTIVITY, INCOME, OPS (+7 more)

### Community 160 - "Fail"
Cohesion: 0.29
Nodes (7): Fail, BAD_KEY, BAD_RESPONSE, MODEL, NETWORK, OVERLOADED, QUOTA

### Community 162 - "DeleteAccountFlow"
Cohesion: 0.53
Nodes (4): Choice(), DeleteAccountFlow(), SwipeToConfirm(), Warn()

### Community 164 - "groupVote"
Cohesion: 0.60
Nodes (5): GroupVote, groupVote(), Agree, Conflict, None

### Community 165 - "CategoryStatus"
Cohesion: 0.50
Nodes (4): CategoryStatus, CONFIRM, KNOWN, PROPOSED

### Community 166 - "StatusScreen"
Cohesion: 0.09
Nodes (17): healthLines(), leftText(), ReadinessRing(), ringColor(), ru(), shortName(), StatusCheckRow(), statusSubtitle() (+9 more)

### Community 167 - "ProductStatus"
Cohesion: 0.50
Nodes (4): ProductStatus, AMBIGUOUS, KNOWN, NEW

## Knowledge Gaps
- **224 isolated node(s):** `COMMON`, `RARE`, `EPIC`, `LEGENDARY`, `MYTHIC` (+219 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 611 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **57 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `CategoryEntity` connect `CategoryEntity` to `База Room и журнал пушей`, `ReceiptStuckTest.kt`, `SaveFeedback.kt`, `Строки таблицы и счета`, `money`, `.process`, `TripDetail`, `CategoryEntity`, `KnMerchant`, `RepeatOperationTest`, `ReceiptItem`, `Text`, `IconStudioTest`, `Коллекция товаров`, `assertfalse`, `Доски (Boards)`, `.handle`, `TableVaultTest`, `Daily`, `PeriodType`, `Приёмка и сохранение чеков`, `KnRule`, `groupVote`, `PushLogEntity`, `ContextClassificationTest (модуль)`, `OperationEntity`, `CatIcon`, `ThailandBankTest (модуль)`, `TravelReceiptTest (модуль)`, `KnTaxon`, `BankSafetyTest (модуль)`, `applicationprovider`, `SmartReview.kt`, `GameBlockTest`, `Integrity (модуль)`, `Block5Test`, `ProSheetsTest`, `ManualPurchaseScreen`, `DailyTest`, `.onCreate`, `.restore`, `.apply`, `ManualPurchaseTest.kt`, `Group`?**
  _High betweenness centrality (0.116) - this node is a cross-community bridge._
- **Are the 31 inferred relationships involving `OperationEntity` (e.g. with `.apply()` and `AddScreen()`) actually correct?**
  _`OperationEntity` has 31 INFERRED edges - model-reasoned connections that need verification._
- **What connects `COMMON`, `RARE`, `EPIC` to the rest of the system?**
  _224 weakly-connected nodes found - possible missing edges._
- **Should `Backdrop.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.13105413105413105 - nodes in this community are weakly interconnected._
- **Why does `AppDb` connect `CategoryEntity` to `База Room и журнал пушей`, `KnRule`, `MerchantSelectorTest`, `PushLogEntity`, `Строки таблицы и счета`, `Хранилище знаний`, `.process`, `KnMerchant`, `KnowledgeTest`, `CategoryEntity`, `PurposeDailyTest.kt`, `.restore`, `.norm`, `Коллекция товаров`, `.handle`, `.afterSave`?**
  _High betweenness centrality (0.070) - this node is a cross-community bridge._
- **Are the 34 inferred relationships involving `CategoryEntity` (e.g. with `.run()` and `pull()`) actually correct?**
  _`CategoryEntity` has 34 INFERRED edges - model-reasoned connections that need verification._
- **Should `База Room и журнал пушей` be split into smaller, more focused modules?**
  _Cohesion score 0.044260271557044616 - nodes in this community are weakly interconnected._