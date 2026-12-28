# Graph Report - notiflog  (2026-12-28)

## Corpus Check
- 204 files · ~281,091 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 31 file(s) not represented in the graph (top: .xml 22, (none) 2, .properties 2)

## Summary
- 3911 nodes · 12378 edges · 169 communities (110 shown, 59 thin omitted)
- Extraction: 93% EXTRACTED · 7% INFERRED · 0% AMBIGUOUS · INFERRED: 876 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `74035939`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- SheetFormat
- PushLogScreen.kt
- Backdrop.kt
- IconStudio.kt
- База Room и журнал пушей
- ReceiptStuckTest.kt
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
- HomeScreen.kt
- .overview
- SavedReceipt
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
- PeriodType
- KnowledgeTest
- StatusEngine
- GameOverlay.kt
- KnRule
- Репозиторий знаний
- AppRoot
- .classify
- AppRoot
- PushLogEntity
- ContextClassificationTest (модуль)
- UpdateUi.kt
- MerchantPicker
- .resolve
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
- .find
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
- CandlesScreen.kt
- .rate
- Integrity (модуль)
- .add
- ReceiptQueue.kt
- MerchantTypes
- SmartClassification171Test.kt
- Target
- MerchantName
- Purpose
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
- ZeniActivity.kt
- ColorEditor
- ci.yml (модуль)
- SecretStore
- rollback.yml (модуль)
- rollback.yml (модуль)
- LookIcon
- ManualPurchaseScreen
- TxType
- MerchantPicker
- IconLibrary
- assertnull
- assertnull
- ReceiptStuckTest.kt
- ReceiptEntity
- IconLook
- MonetaWidget.kt
- release-candidate.yml (модуль)
- rollback.yml (модуль)
- PushListener.kt
- DailyTest
- .cards
- assertnotnull
- release-candidate.yml (модуль)
- KeepAliveService.kt
- TripPicker.kt
- AccountEntity
- Analysis
- Test
- .restore
- CategoryScreen
- ReceiptQueue.kt
- rootMap
- ManualPurchaseScreen
- BankFxTest
- CustomIcons.kt
- ScanScreen (модуль)
- ReceiptDateTest.kt
- ReceiptQueue
- RecognitionLog
- .onCreate
- jsonobject
- ZeniScreens.kt
- .restore
- money
- State
- AccountsV9Test.kt
- Test
- MerchantSelectorTest
- RepeatOperationTest
- ReceiptItem
- SubMode
- MonetaApp
- TransferEntity
- CollectionTest
- KnowledgeBackup
- DupDecisions
- NewTripDialog
- Lvl
- money
- Status
- Kind
- Daily
- CatIcon
- Fail
- DeleteAccountFlow
- Callback
- groupVote
- CategoryStatus
- StatusScreen
- ProductStatus
- NetworkCallback

## God Nodes (most connected - your core abstractions)
1. `MonetaDao` - 174 edges
2. `OperationEntity` - 143 edges
3. `CategoryEntity` - 133 edges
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
- `historyOps()` --references--> `OperationEntity`  [EXTRACTED]
  moneta/src/main/java/com/kurmashev/moneta/data/Progress.kt → moneta/src/main/java/com/kurmashev/moneta/data/Entities.kt
- `CategoriesScreen()` --calls--> `Text`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/CategoriesScreen.kt → moneta/src/main/java/com/kurmashev/moneta/data/GeminiCheck.kt
- `CategoriesScreen()` --calls--> `TypeChip()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/CategoriesScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/AddScreen.kt
- `AppRoot()` --calls--> `CategoriesScreen()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/ZeniActivity.kt → moneta/src/main/java/com/kurmashev/moneta/ui/CategoriesScreen.kt

## Import Cycles
- None detected.

## Communities (169 total, 59 thin omitted)

### Community 0 - "SheetFormat"
Cohesion: 0.05
Nodes (21): create(), email(), ensureLayout(), ensureSpreadsheet(), info(), read(), Result, run() (+13 more)

### Community 1 - "PushLogScreen.kt"
Cohesion: 0.26
Nodes (8): PushStatus, Compare(), Field(), kindLabel(), LogRow(), PushLogCardScreen(), statusColor(), statusIcon()

### Community 2 - "Backdrop.kt"
Cohesion: 0.12
Nodes (7): backdrop(), BackdropAnchor, backdropList(), backdropRoot(), rememberSegs(), rootPage(), Segs

### Community 3 - "IconStudio.kt"
Cohesion: 0.07
Nodes (10): AppIconImage(), IconCard(), IconPreview(), PreviewMode, HOME, LIST, LOCK, SPLASH (+2 more)

### Community 4 - "База Room и журнал пушей"
Cohesion: 0.04
Nodes (6): MonetaDao, CatUsage, PushLinkEntity, PushLogEntity, TransferRouteEntity, shownStatus()

### Community 6 - "ReceiptStuckTest.kt"
Cohesion: 0.14
Nodes (21): BudgetBar(), budgetColor(), agoShort(), CategoryRow(), CatSlice, Chip(), CurrencyChips(), DateBox() (+13 more)

### Community 7 - ".clear"
Cohesion: 0.16
Nodes (6): ReceiptAi, AiException, Result, Stats, Tree, ReceiptData

### Community 8 - "ImportTest.kt"
Cohesion: 0.08
Nodes (9): Export, ImpOp, ImportParser, ImportResult, ImpTransfer, ParsedImport, XlsxReader, ImportTest (+1 more)

### Community 9 - "QuickSaveTest"
Cohesion: 0.24
Nodes (3): QuickInput, Template, QuickSaveTest

### Community 10 - "Строки таблицы и счета"
Cohesion: 0.08
Nodes (8): push(), ReceiptTables, SheetRows, CatStats, TripSheet, TripTables, GoogleTest, ReceiptsFromSheetTest

### Community 12 - "DesignSystem.kt"
Cohesion: 0.10
Nodes (23): Privacy, AppIconScreen(), fabVisible(), Haptic, Motion, pressable(), Z, ZC (+15 more)

### Community 13 - ".process"
Cohesion: 0.12
Nodes (8): PushItemEntity, PushProcessor, Reparsed, Trace, TripChoice, Auto, Picked, PushScreen()

### Community 14 - "AccountsV9Test.kt"
Cohesion: 0.10
Nodes (3): leftText(), integrityResult(), OnboardingTest

### Community 15 - "Text"
Cohesion: 0.09
Nodes (38): Country, Text, AddScreen(), BasicField(), CalculatorDialog(), CatCell(), CategoryPicker(), DateChip() (+30 more)

### Community 16 - "CategoryEntity"
Cohesion: 0.19
Nodes (21): classify(), compatible(), contextCategory(), d(), Hint, hintFor(), hints(), MerchantHint (+13 more)

### Community 18 - "CategoryEntity"
Cohesion: 0.09
Nodes (15): AppDb, Budgets, BudgetState, RateBook, BudgetEntity, CategoryEntity, OpType, RateEntity (+7 more)

### Community 20 - ".overview"
Cohesion: 0.11
Nodes (11): Pro, Calc, Group, AVAILABLE, CRYPTO, DEBT, INVEST, OTHER (+3 more)

### Community 21 - "SavedReceipt"
Cohesion: 0.17
Nodes (16): dayTitle(), fullName(), plural(), MerchantField(), Counter(), KeyDialog(), KeySetup(), Photo() (+8 more)

### Community 22 - "KnMerchant"
Cohesion: 0.18
Nodes (13): KnLog, KnMerchant, KnMerchantAlias, KnProductAlias, KnIntegrity, Counts, Issue, Level (+5 more)

### Community 24 - "Коллекция товаров"
Cohesion: 0.29
Nodes (9): KnProduct, ZeniCollection, Price, ProductCard, ProductRow, Stats, StoreCard, StoreCmp (+1 more)

### Community 25 - "ProductSplitTest.kt"
Cohesion: 0.09
Nodes (20): ApiError, call(), classify(), Outcome, API_DISABLED, BAD_KEY, BILLING, EMPTY (+12 more)

### Community 26 - "Доски (Boards)"
Cohesion: 0.18
Nodes (3): Board, Boards, Input

### Community 28 - ".afterSave"
Cohesion: 0.11
Nodes (14): KnText, Measures, MerchantMatcher, Match, Ambiguous, Known, New, Query (+6 more)

### Community 29 - "ReceiptQueue"
Cohesion: 0.19
Nodes (3): AppIcons, Variant, AppIconTest

### Community 32 - "PeriodType"
Cohesion: 0.14
Nodes (16): Candle, Candles, PeriodType, DAY, MONTH, PERIOD, WEEK, YEAR (+8 more)

### Community 33 - "KnowledgeTest"
Cohesion: 0.05
Nodes (12): ControlTotals, MigrationGuard, Gen, Report, BackupSafety, Counts, Head, Slot (+4 more)

### Community 34 - "StatusEngine"
Cohesion: 0.08
Nodes (28): StatusEngine, Check, Group, AI, APP, BACKUP, BANK, DATA (+20 more)

### Community 35 - "GameOverlay.kt"
Cohesion: 0.06
Nodes (9): SaveSummary, Lines, Banner, GameQueue, SaveBanner(), SaveFeedback, Event, SaveSound (+1 more)

### Community 36 - "KnRule"
Cohesion: 0.17
Nodes (12): KnRule, RuleScope, Learning, Decision, ProductChoice, Report, RuleEngine, Decision (+4 more)

### Community 38 - "AppRoot"
Cohesion: 0.17
Nodes (8): balancesInBase(), GameWatcher(), InsightsScreen(), checkUpdate(), AppRoot(), LockScreen(), SplashOverlay(), ZeniBottomBar()

### Community 39 - ".classify"
Cohesion: 0.14
Nodes (3): Classifier, ClassifierTest, KindsTest

### Community 40 - "AppRoot"
Cohesion: 0.16
Nodes (22): startOfDay(), Progress, banner(), AchievementCard(), achievementIcon(), AchievementsBlock(), CalChip(), cellBg() (+14 more)

### Community 41 - "PushLogEntity"
Cohesion: 0.18
Nodes (6): OperationEntity, OpConvert, Preview, ZeniInsights, Insight, OpConvertTest

### Community 43 - "UpdateUi.kt"
Cohesion: 0.26
Nodes (4): UpdateDialog(), UpdateState, Release, Updater

### Community 44 - "MerchantPicker"
Cohesion: 0.20
Nodes (19): Seed, applyBase(), Bullet(), CheckLine(), CurrencyStep(), fieldColors(), Found, GeminiStep() (+11 more)

### Community 45 - ".resolve"
Cohesion: 0.16
Nodes (7): MerchantIdentity, Candidate, Resolution, MerchantName, ReceiptMerchant, RememberSpellingCard(), pickMerchant()

### Community 46 - "ScanScreen.kt"
Cohesion: 0.08
Nodes (3): SyncWorker, chooseMath(), rekey()

### Community 48 - "CatIcon"
Cohesion: 0.14
Nodes (14): AccountKind, rememberBackdropAnchor(), ExportDialog(), AccountDialog(), AccountGroups, AccountRow(), AccountsScreen(), dayShort() (+6 more)

### Community 49 - "MerchantName"
Cohesion: 0.14
Nodes (6): Backdrop, Bg, Cfg, Layout, C, BackdropTest

### Community 50 - "ManualPurchase"
Cohesion: 0.14
Nodes (9): newId(), ManualPurchase, Line, Match, Plan, Result, Error, Saved (+1 more)

### Community 52 - "Boards (модуль)"
Cohesion: 0.09
Nodes (21): Area, ChartSpec, NumFmt, St, BOLD, CARD, CARD_LABEL, CARD_SUB (+13 more)

### Community 53 - "TripScreen.kt"
Cohesion: 0.17
Nodes (9): ReceiptSaver, AddPlan, DeletePlan, Draft, Outcome, AlreadySaved, Error, Saved (+1 more)

### Community 55 - ".norm"
Cohesion: 0.16
Nodes (4): KnStatus, ProductSplit, Result, ProductSplitTest

### Community 57 - ".find"
Cohesion: 0.25
Nodes (3): AccountMatch, Hit, AuditTest

### Community 58 - "CollectionList"
Cohesion: 0.30
Nodes (14): ColChip(), CollectionError(), CollectionList(), CollectionScreen(), day(), deltaColor(), fmtQty(), Head() (+6 more)

### Community 59 - "ReceiptMath"
Cohesion: 0.15
Nodes (8): Currency, ReceiptMath, Check, Option, Status, AMBIGUOUS, MISMATCH, OK

### Community 60 - "PriceIntel"
Cohesion: 0.22
Nodes (9): PriceIntel, Check, Delta, Dir, DOWN, SAME, UP, Price (+1 more)

### Community 61 - "DesignPolishTest (модуль)"
Cohesion: 0.17
Nodes (5): balanceSteps(), BalStep, GroupDigits, OffsetMapping, DesignPolishTest

### Community 63 - "TripEntity"
Cohesion: 0.06
Nodes (19): TripEntity, TripRules, Exclusions, Mode, AUTO, MANUAL, SMART, Suggestion (+11 more)

### Community 64 - "GameLevelsTest"
Cohesion: 0.13
Nodes (7): GameFx, Ev, Ach, Batch, Level, Rank, GameLevelsTest

### Community 65 - "SmartReview.kt"
Cohesion: 0.22
Nodes (13): AnswerRow(), BulkCard(), CheckNewSheet(), ItemDetails(), itemKey(), MathCard(), ProposalCard(), ProposalStyle (+5 more)

### Community 68 - "KnTaxon"
Cohesion: 0.23
Nodes (6): KnTaxon, Taxonomy, AddResult, Added, Duplicate, Invalid

### Community 72 - "Integrity (модуль)"
Cohesion: 0.17
Nodes (8): Integrity, Issue, Level, ERROR, INFO, OK, WARN, Money

### Community 73 - ".add"
Cohesion: 0.15
Nodes (5): ReceiptImage, Added, Duplicate, Ok, Similar

### Community 74 - "ReceiptQueue.kt"
Cohesion: 0.26
Nodes (5): RecurringEntity, Recurring, Suggestion, DueRecurringBanner(), RecurringScreen()

### Community 75 - "MerchantTypes"
Cohesion: 0.17
Nodes (12): MerchantTypes, Ctx, CLOTHING, COSMETICS, ELECTRONICS, FOOD_SERVICE, GROCERY, OTHER (+4 more)

### Community 77 - "Target"
Cohesion: 0.10
Nodes (20): Target, APPEARANCE, BANKS, BATTERY, CURRENCY, DEVICE_SECURITY, GEMINI, GEMINI_RECHECK (+12 more)

### Community 78 - "MerchantName"
Cohesion: 0.12
Nodes (11): Setup, DayPart, DAY, EVENING, MORNING, NIGHT, Flow, COMPLETED (+3 more)

### Community 79 - "Purpose"
Cohesion: 0.16
Nodes (3): Purpose, PurposeDialog(), PurposeDailyTest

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

### Community 91 - "ColorEditor"
Cohesion: 0.19
Nodes (6): Hsv, StudioPrefs, color(), ColorEditor(), Swatches(), Wheel()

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

### Community 96 - "LookIcon"
Cohesion: 0.15
Nodes (13): Contrast, Hsl, argb(), autoGlyph(), backdropOf(), BasicHex(), effShape(), effStyle() (+5 more)

### Community 98 - "TxType"
Cohesion: 0.14
Nodes (16): Parsed, TxKind, CASHBACK, FEE, PLAIN, REFUND, WITHDRAWAL, TxType (+8 more)

### Community 99 - "MerchantPicker"
Cohesion: 0.24
Nodes (9): MerchantDirectory, Entry, Source, BANK, HISTORY, KNOWN, MerchantPick, MerchantPicker() (+1 more)

### Community 100 - "IconLibrary"
Cohesion: 0.29
Nodes (3): IconLibrary, Group, Item

### Community 101 - "assertnull"
Cohesion: 0.40
Nodes (8): AppearanceScreen(), BackdropSection(), Mini(), Preview(), Section(), Segmented(), ThemeCard(), Palette

### Community 102 - "assertnull"
Cohesion: 0.26
Nodes (6): Assortment, Obs, Source, MANUAL, RECEIPT, CollectionPriceChangeTest

### Community 105 - "ReceiptEntity"
Cohesion: 0.30
Nodes (6): ReceiptDup, Level, LIKELY, POSSIBLE, Match, Pair2

### Community 108 - "release-candidate.yml (модуль)"
Cohesion: 0.20
Nodes (10): GH_TOKEN, rc, environment, runs-on, steps, timeout-minutes, env, name (+2 more)

### Community 109 - "rollback.yml (модуль)"
Cohesion: 0.20
Nodes (10): default, description, type, dry_run, to, on, workflow_dispatch, description (+2 more)

### Community 112 - ".cards"
Cohesion: 0.11
Nodes (14): Wrapped, Card, Period, Span, ALL, DAY, MONTH, QUARTER (+6 more)

### Community 113 - "assertnotnull"
Cohesion: 0.14
Nodes (5): HeaderArtCard(), Appearance, HeaderArt, Art, HeaderArtTest

### Community 114 - "release-candidate.yml (модуль)"
Cohesion: 0.22
Nodes (9): with, cache-read-only, distribution, fetch-depth, java-version, name, path, ref (+1 more)

### Community 117 - "AccountEntity"
Cohesion: 0.10
Nodes (13): Backup, Content, AccountEntity, MerchantRuleEntity, ReceiptEntity, ReceiptStatus, Source, SourceRuleEntity (+5 more)

### Community 119 - "Test"
Cohesion: 0.25
Nodes (8): Status, DOWN, FIRST_IN_STORE, NEW_PRODUCT, NO_PRICE, SAME, UNKNOWN_PRODUCT, UP

### Community 120 - ".restore"
Cohesion: 0.09
Nodes (7): Importer, OldLinks, Special, TagsToSubs, baseAmount(), pull(), feeCategory()

### Community 121 - "CategoryScreen"
Cohesion: 0.18
Nodes (9): AnalyticsScreen(), Card(), Stat(), Title(), CategoryScreen(), SortToggle(), OpRow(), PeriodArrows() (+1 more)

### Community 123 - "rootMap"
Cohesion: 0.09
Nodes (18): Analytics, Delta, Merchant, Summary, Retention, calc(), DateRange, evalExpr() (+10 more)

### Community 125 - "BankFxTest"
Cohesion: 0.18
Nodes (3): Fx, Info, BankFxTest

### Community 126 - "CustomIcons.kt"
Cohesion: 0.12
Nodes (7): Art, ArtIcon(), CustomIcon(), IconFiles, L, path(), WalletRedMint()

### Community 127 - "ScanScreen (модуль)"
Cohesion: 0.33
Nodes (6): RFilter, ALL, ARCHIVE, ERR, REVIEW, WORK

### Community 134 - ".onCreate"
Cohesion: 0.11
Nodes (5): Observer, hasPushAccess(), Tab, ZeniActivity, AuthenticationCallback

### Community 138 - "ZeniScreens.kt"
Cohesion: 0.36
Nodes (7): BackHandlerCompat(), ItemRow(), ManualPurchaseScreen(), num(), Pick, plain(), valid()

### Community 140 - "money"
Cohesion: 0.31
Nodes (4): DeletePreview, Effect, Info, DeleteConfirmTest

### Community 146 - "ReceiptItem"
Cohesion: 0.13
Nodes (12): ReceiptItem, build(), Line, mixedTrips(), Mode, CATEGORIES, ITEMS, ONE (+4 more)

### Community 147 - "SubMode"
Cohesion: 0.25
Nodes (6): SubMode, ASK, MERCHANT, NONE, RULES, TYPE

### Community 148 - "MonetaApp"
Cohesion: 0.21
Nodes (3): MonetaApp, Prefs, feeKey()

### Community 150 - "TransferEntity"
Cohesion: 0.20
Nodes (10): Basis, GEMINI, GROUP, HISTORY, MANUAL, MERCHANT, NONE, RULE (+2 more)

### Community 152 - "KnowledgeBackup"
Cohesion: 0.33
Nodes (5): KnowledgeBackup, Check, Entry, Manifest, Report

### Community 155 - "Lvl"
Cohesion: 0.40
Nodes (5): Lvl, BAD, INFO, OK, WARN

### Community 156 - "money"
Cohesion: 0.13
Nodes (23): clean(), Currency, CustomPeriod, isExpression(), money(), moneyRaw(), moneyShort(), signedMoney() (+15 more)

### Community 157 - "Status"
Cohesion: 0.25
Nodes (8): Status, AMBIGUOUS, CONFIRM, DAMAGED, KNOWN, MISSING, RECOGNIZED, UNREADABLE

### Community 158 - "Kind"
Cohesion: 0.25
Nodes (8): Kind, AVG_PURCHASE, BUDGET, CATEGORY_CHANGE, CATEGORY_SHARE, PRICE_CHANGE, RECURRING, WEEKDAY

### Community 159 - "Daily"
Cohesion: 0.11
Nodes (15): Daily, Cell, Day, Line, Mode, ACTIVITY, INCOME, OPS (+7 more)

### Community 160 - "CatIcon"
Cohesion: 0.15
Nodes (15): CategoriesScreen(), CategoryDialog(), CatLine(), EditReq, plural(), toColor(), isCustomIcon(), CatIcon() (+7 more)

### Community 161 - "Fail"
Cohesion: 0.29
Nodes (7): Fail, BAD_KEY, BAD_RESPONSE, MODEL, NETWORK, OVERLOADED, QUOTA

### Community 162 - "DeleteAccountFlow"
Cohesion: 0.35
Nodes (6): Choice(), DeleteAccountFlow(), DeletedAccountsDialog(), restoreAccount(), SwipeToConfirm(), Warn()

### Community 164 - "groupVote"
Cohesion: 0.60
Nodes (5): GroupVote, groupVote(), Agree, Conflict, None

### Community 165 - "CategoryStatus"
Cohesion: 0.50
Nodes (4): CategoryStatus, CONFIRM, KNOWN, PROPOSED

### Community 166 - "StatusScreen"
Cohesion: 0.13
Nodes (15): healthLines(), ReadinessRing(), ringColor(), shortName(), StatusCheckRow(), ActionRow(), ago(), dateTime() (+7 more)

### Community 167 - "ProductStatus"
Cohesion: 0.50
Nodes (4): ProductStatus, AMBIGUOUS, KNOWN, NEW

## Knowledge Gaps
- **224 isolated node(s):** `COMMON`, `RARE`, `EPIC`, `LEGENDARY`, `MYTHIC` (+219 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 614 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **59 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `CategoryEntity` connect `CategoryEntity` to `База Room и журнал пушей`, `ReceiptStuckTest.kt`, `QuickSaveTest`, `Строки таблицы и счета`, `money`, `.process`, `Text`, `CategoryEntity`, `GameRefsTest`, `MerchantSelectorTest`, `RepeatOperationTest`, `.overview`, `SavedReceipt`, `KnMerchant`, `CollectionTest`, `Коллекция товаров`, `assertfalse`, `Доски (Boards)`, `.handle`, `money`, `Daily`, `CatIcon`, `Приёмка и сохранение чеков`, `groupVote`, `PushLogEntity`, `ContextClassificationTest (модуль)`, `OperationEntity`, `ManualPurchase`, `ThailandBankTest (модуль)`, `BankTransferTest.kt`, `KnTaxon`, `BankSafetyTest (модуль)`, `TripEntity`, `GameLevelsTest`, `SmartReview.kt`, `GameBlockTest`, `Integrity (модуль)`, `Purpose`, `Progress (модуль)`, `GameLaddersTest`, `Block5Test`, `FullRestoreTest.kt`, `ReceiptItem`, `ManualPurchaseScreen`, `DailyTest`, `.cards`, `AccountEntity`, `.restore`, `CategoryScreen`, `rootMap`?**
  _High betweenness centrality (0.119) - this node is a cross-community bridge._
- **Are the 31 inferred relationships involving `OperationEntity` (e.g. with `.apply()` and `AddScreen()`) actually correct?**
  _`OperationEntity` has 31 INFERRED edges - model-reasoned connections that need verification._
- **What connects `COMMON`, `RARE`, `EPIC` to the rest of the system?**
  _224 weakly-connected nodes found - possible missing edges._
- **Should `SheetFormat` be split into smaller, more focused modules?**
  _Cohesion score 0.05263157894736842 - nodes in this community are weakly interconnected._
- **Why does `OperationEntity` connect `PushLogEntity` to `База Room и журнал пушей`, `QuickSaveTest`, `Строки таблицы и счета`, `money`, `.process`, `Text`, `GameRefsTest`, `CategoryEntity`, `RepeatOperationTest`, `.overview`, `ReceiptItem`, `CollectionTest`, `Коллекция товаров`, `assertfalse`, `Доски (Boards)`, `money`, `Daily`, `PeriodType`, `Приёмка и сохранение чеков`, `ContextClassificationTest (модуль)`, `OperationEntity`, `ManualPurchase`, `ThailandBankTest (модуль)`, `TripScreen.kt`, `DesignPolishTest (модуль)`, `TripEntity`, `GameLevelsTest`, `GameBlockTest`, `Integrity (модуль)`, `ReceiptQueue.kt`, `Purpose`, `Progress (модуль)`, `GameLaddersTest`, `Block5Test`, `FullRestoreTest.kt`, `ManualPurchaseScreen`, `DailyTest`, `.cards`, `AccountEntity`, `.restore`, `CategoryScreen`, `rootMap`?**
  _High betweenness centrality (0.068) - this node is a cross-community bridge._
- **Are the 36 inferred relationships involving `CategoryEntity` (e.g. with `.run()` and `pull()`) actually correct?**
  _`CategoryEntity` has 36 INFERRED edges - model-reasoned connections that need verification._
- **Should `Backdrop.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.12169312169312169 - nodes in this community are weakly interconnected._