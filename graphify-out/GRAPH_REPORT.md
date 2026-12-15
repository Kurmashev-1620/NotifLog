# Graph Report - notiflog  (2026-12-15)

## Corpus Check
- 186 files · ~252,726 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 31 file(s) not represented in the graph (top: .xml 22, (none) 2, .properties 2)

## Summary
- 3470 nodes · 10995 edges · 135 communities (88 shown, 47 thin omitted)
- Extraction: 94% EXTRACTED · 6% INFERRED · 0% AMBIGUOUS · INFERRED: 693 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `b845b41e`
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
- .matches
- Строки таблицы и счета
- Хранилище знаний
- DesignSystem.kt
- Обработка пушей
- AccountsV9Test.kt
- TripEntity
- CategoryEntity
- .apply
- ProgressWrappedTest
- Pro-листы таблицы
- AddScreen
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
- .add
- .add
- money
- AccountEntity
- CatIcon
- .resolve
- ManualPurchase (модуль)
- ThailandBankTest (модуль)
- Boards (модуль)
- PriceIntel (модуль)
- TravelReceiptTest (модуль)
- SmartClassificationTest (модуль)
- KnTaxon
- AccountMatch (модуль)
- CollectionScreenTest (модуль)
- ReceiptAi
- PriceDiscountTest (модуль)
- DesignPolishTest (модуль)
- BankSafetyTest (модуль)
- Backdrop
- .work
- ReceiptScreen
- .cards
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
- ScanScreen.kt
- NetworkCallback
- ci.yml (модуль)
- release.yml (модуль)
- release.yml (модуль)
- Progress (модуль)
- PurposeDailyTest.kt
- Observer
- Block5Test
- Theme (модуль)
- release-candidate.yml (модуль)
- CandlesScreen.kt
- ci.yml (модуль)
- QuickInput (модуль)
- rollback.yml (модуль)
- rollback.yml (модуль)
- DeleteConfirmTest (модуль)
- MonetaApp
- TxType
- PushLogScreen (модуль)
- assertnull
- KnowledgeBackup (модуль)
- ReceiptEntity
- .items
- release-candidate.yml (модуль)
- rollback.yml (модуль)
- AppIcons.kt
- IconStudio.kt
- assertnotnull
- release-candidate.yml (модуль)
- AccountScreen
- Analysis (модуль)
- Status
- Recurring
- .onCreate
- .clear
- BankFxTest
- ZeniActivity.kt
- ScanScreen (модуль)
- assertequals
- AnalyticsScreen
- Basis
- ZeniScreens.kt
- IconLook
- AppearanceScreen
- AppDb
- SubMode
- Fx
- PushTest.kt
- .k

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
- `AppearanceScreen()` --calls--> `AppIconImage()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/AppearanceScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/AppIcons.kt
- `AppearanceScreen()` --calls--> `IconStyleSettings()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/AppearanceScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/IconStudio.kt
- `AppRoot()` --calls--> `AppearanceScreen()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/ZeniActivity.kt → moneta/src/main/java/com/kurmashev/moneta/ui/AppearanceScreen.kt
- `Preview()` --calls--> `CatIcon()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/AppearanceScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/HomeScreen.kt
- `CollectionScreen()` --calls--> `ManualPurchaseScreen()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/CollectionScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/ManualPurchaseScreen.kt

## Import Cycles
- None detected.

## Communities (135 total, 47 thin omitted)

### Community 0 - "SheetFormat"
Cohesion: 0.05
Nodes (21): await(), GoogleAuth, create(), email(), ensureLayout(), ensureSpreadsheet(), info(), read() (+13 more)

### Community 1 - "startOfDay"
Cohesion: 0.15
Nodes (13): BudgetState, range(), startOfDay(), ZeniInsights, Insight, Kind, AVG_PURCHASE, BUDGET (+5 more)

### Community 2 - "Backdrop.kt"
Cohesion: 0.13
Nodes (3): backdrop(), rememberSegs(), Segs

### Community 7 - ".clear"
Cohesion: 0.12
Nodes (16): Daily, Cell, Day, Line, Mode, ACTIVITY, INCOME, OPS (+8 more)

### Community 8 - "Импорт и аналитика"
Cohesion: 0.09
Nodes (7): ImpOp, ImportParser, ImportResult, ImpTransfer, ParsedImport, XlsxReader, ImportTest

### Community 9 - ".matches"
Cohesion: 0.21
Nodes (6): QuickInput, Template, SaveSummary, Lines, SaveFeedback, Event

### Community 10 - "Строки таблицы и счета"
Cohesion: 0.12
Nodes (4): SheetRows, CatStats, TripSheet, GoogleTest

### Community 11 - "Хранилище знаний"
Cohesion: 0.08
Nodes (5): KnLog, KnMerchantAlias, KnProductAlias, KnowledgeDao, CollectionData

### Community 12 - "DesignSystem.kt"
Cohesion: 0.10
Nodes (28): clean(), fabVisible(), pressable(), Z, ZC, ZeniAmount(), ZeniButton(), ZeniCard() (+20 more)

### Community 13 - "Обработка пушей"
Cohesion: 0.11
Nodes (10): PushItemEntity, Parsed, PushProcessor, Reparsed, Trace, TripChoice, Auto, Picked (+2 more)

### Community 15 - "TripEntity"
Cohesion: 0.05
Nodes (42): Country, TripEntity, rootMap(), TripRules, Exclusions, Mode, AUTO, MANUAL (+34 more)

### Community 16 - "CategoryEntity"
Cohesion: 0.12
Nodes (36): CategoryEntity, CategoryStatus, CONFIRM, KNOWN, PROPOSED, classify(), compatible(), contextCategory() (+28 more)

### Community 20 - "Pro-листы таблицы"
Cohesion: 0.09
Nodes (12): Budgets, Pro, Calc, Group, AVAILABLE, CRYPTO, DEBT, INVEST (+4 more)

### Community 21 - "AddScreen"
Cohesion: 0.10
Nodes (25): Currency, CustomPeriod, fullName(), isExpression(), orderByUsage(), Privacy, AddScreen(), BasicField() (+17 more)

### Community 22 - "KnowledgeTest"
Cohesion: 0.11
Nodes (3): KnowledgeTest, Callback, Callback

### Community 24 - "Коллекция товаров"
Cohesion: 0.15
Nodes (12): KnProduct, KnStatus, ZeniCollection, Price, ProductCard, ProductRow, Stats, StoreCard (+4 more)

### Community 25 - "Сопоставление текста"
Cohesion: 0.11
Nodes (14): KnText, Measures, MerchantMatcher, Match, Ambiguous, Known, New, Query (+6 more)

### Community 26 - "Доски (Boards)"
Cohesion: 0.15
Nodes (7): Area, Board, Boards, Input, ChartSpec, NumFmt, Styled

### Community 27 - ".handle"
Cohesion: 0.06
Nodes (8): ControlTotals, MigrationGuard, Gen, Report, rateText(), BankTransferTest, PushJournalTest, Callback

### Community 28 - "SmartClassification171Test.kt"
Cohesion: 0.06
Nodes (13): Currency, ReceiptMath, Check, Doc, ItemMoney, Option, Status, AMBIGUOUS (+5 more)

### Community 31 - "Приёмка и сохранение чеков"
Cohesion: 0.15
Nodes (6): Outcome, AlreadySaved, Error, Saved, AcceptanceTest, Callback

### Community 33 - "Безопасность копий"
Cohesion: 0.16
Nodes (5): BackupSafety, Counts, Head, Slot, BackupSafetyTest

### Community 34 - "HomeScreen.kt"
Cohesion: 0.10
Nodes (25): agoShort(), BarHint, CategoryRow(), CatSlice, Chip(), CurrencyChips(), DateBox(), DistributionBar() (+17 more)

### Community 35 - "AppIconTest.kt"
Cohesion: 0.09
Nodes (9): SecretStore, State, ENCRYPTED, NONE, PLAIN_FALLBACK, UNREADABLE, AppIcons, Variant (+1 more)

### Community 36 - "KnRule"
Cohesion: 0.16
Nodes (12): KnRule, RuleScope, Learning, Decision, ProductChoice, Report, RuleEngine, Decision (+4 more)

### Community 38 - "MerchantSelectorTest"
Cohesion: 0.12
Nodes (10): MerchantDirectory, Entry, Source, BANK, HISTORY, KNOWN, MerchantPick, MerchantPicker() (+2 more)

### Community 40 - "ReceiptPlan.kt"
Cohesion: 0.29
Nodes (8): build(), Line, mixedTrips(), Mode, CATEGORIES, ITEMS, ONE, plain()

### Community 41 - "OpConvert (модуль)"
Cohesion: 0.14
Nodes (8): OperationEntity, OpConvert, Preview, PushLinkEntity, PushLogEntity, TransferRouteEntity, shownStatus(), OpConvertTest

### Community 43 - "StatusScreen (модуль)"
Cohesion: 0.14
Nodes (13): ago(), Group(), KnowledgeBlock(), Line(), Lvl, BAD, OK, WARN (+5 more)

### Community 45 - ".add"
Cohesion: 0.15
Nodes (5): ReceiptImage, Added, Duplicate, Ok, Similar

### Community 46 - "money"
Cohesion: 0.11
Nodes (28): dayTitle(), money(), moneyShort(), symbol(), Keypad(), BudgetBar(), BudgetCard(), budgetColor() (+20 more)

### Community 47 - "AccountEntity"
Cohesion: 0.08
Nodes (16): Backup, Content, AccountEntity, BudgetEntity, MerchantRuleEntity, OpType, Source, SourceRuleEntity (+8 more)

### Community 48 - "CatIcon"
Cohesion: 0.12
Nodes (17): AccountKind, Choice(), DeleteAccountFlow(), DeletedAccountsDialog(), restoreAccount(), SwipeToConfirm(), Warn(), AccountDialog() (+9 more)

### Community 49 - ".resolve"
Cohesion: 0.17
Nodes (7): ReceiptStatus, MerchantIdentity, Candidate, Resolution, MerchantName, ReceiptMerchant, RememberSpellingCard()

### Community 50 - "ManualPurchase (модуль)"
Cohesion: 0.15
Nodes (15): newId(), ManualPurchase, Line, Match, Plan, Result, Error, Saved (+7 more)

### Community 52 - "Boards (модуль)"
Cohesion: 0.12
Nodes (17): St, BOLD, CARD, CARD_LABEL, CARD_SUB, CARD_VALUE, HEAD, HEAD_R (+9 more)

### Community 53 - "PriceIntel (модуль)"
Cohesion: 0.10
Nodes (22): PriceIntel, Assortment, Check, Delta, Dir, DOWN, SAME, UP (+14 more)

### Community 56 - "KnTaxon"
Cohesion: 0.15
Nodes (13): KnTaxon, KnIntegrity, Counts, Issue, Level, ERROR, OK, WARN (+5 more)

### Community 57 - "AccountMatch (модуль)"
Cohesion: 0.16
Nodes (8): AccountMatch, Hit, PushRouting, Decision, Op, Review, Transfer, AuditTest

### Community 58 - "CollectionScreenTest (модуль)"
Cohesion: 0.12
Nodes (13): ColChip(), CollectionError(), CollectionList(), CollectionScreen(), day(), deltaColor(), fmtQty(), Head() (+5 more)

### Community 59 - "ReceiptAi"
Cohesion: 0.10
Nodes (14): ReceiptAi, AiException, Fail, BAD_KEY, BAD_RESPONSE, MODEL, NETWORK, OVERLOADED (+6 more)

### Community 60 - "PriceDiscountTest (модуль)"
Cohesion: 0.14
Nodes (3): Preview, PriceDiscountTest, PriceIntelTest

### Community 61 - "DesignPolishTest (модуль)"
Cohesion: 0.17
Nodes (5): balanceSteps(), BalStep, GroupDigits, OffsetMapping, DesignPolishTest

### Community 63 - "Backdrop"
Cohesion: 0.29
Nodes (4): Backdrop, Bg, Cfg, Layout

### Community 64 - ".work"
Cohesion: 0.31
Nodes (3): Progress, ReceiptSweepWorker, ReceiptWorker

### Community 65 - "ReceiptScreen"
Cohesion: 0.30
Nodes (8): Counter(), KeyDialog(), KeySetup(), progressLine(), ReceiptRow(), ReceiptScreen(), receiptStatusText(), ScanScreen()

### Community 66 - ".cards"
Cohesion: 0.13
Nodes (13): Wrapped, Card, Period, Span, ALL, DAY, MONTH, QUARTER (+5 more)

### Community 70 - "LogicTest.kt"
Cohesion: 0.06
Nodes (25): Analytics, Delta, Merchant, Summary, Retention, Candle, Candles, Export (+17 more)

### Community 71 - "Rates (модуль)"
Cohesion: 0.15
Nodes (5): BaseCurrency, RateBook, RateEntity, budgetMonths(), Rates

### Community 72 - "Integrity (модуль)"
Cohesion: 0.17
Nodes (8): Integrity, Issue, Level, ERROR, INFO, OK, WARN, Money

### Community 74 - "ReceiptQueue.kt"
Cohesion: 0.05
Nodes (4): RecurringWorker, KeepAliveService, PushListener, MonetaWidget

### Community 75 - "MerchantTypes"
Cohesion: 0.17
Nodes (12): MerchantTypes, Ctx, CLOTHING, COSMETICS, ELECTRONICS, FOOD_SERVICE, GROCERY, OTHER (+4 more)

### Community 76 - "ReceiptSaver (модуль)"
Cohesion: 0.24
Nodes (6): ReceiptSaver, AddPlan, DeletePlan, Draft, RemovePlan, SavedReceipt()

### Community 78 - "ScanScreen.kt"
Cohesion: 0.09
Nodes (7): SyncWorker, GoogleScreen(), Info(), PreviewBlock(), hasPushAccess(), chooseMath(), rekey()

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

### Community 84 - "PurposeDailyTest.kt"
Cohesion: 0.16
Nodes (3): Purpose, PurposeDialog(), PurposeDailyTest

### Community 88 - "release-candidate.yml (модуль)"
Cohesion: 0.13
Nodes (14): concurrency, cancel-in-progress, group, ref, jobs, name, on, workflow_dispatch (+6 more)

### Community 90 - "CandlesScreen.kt"
Cohesion: 0.05
Nodes (17): Settings, CandleChart(), CandlesScreen(), Cell(), label(), StatLine(), usd(), usdShort() (+9 more)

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
Cohesion: 0.36
Nodes (4): DeletePreview, Effect, Info, DeleteConfirmTest

### Community 97 - "MonetaApp"
Cohesion: 0.17
Nodes (3): MonetaApp, Prefs, feeKey()

### Community 98 - "TxType"
Cohesion: 0.11
Nodes (11): Classifier, TxKind, CASHBACK, FEE, PLAIN, REFUND, WITHDRAWAL, TxType (+3 more)

### Community 100 - "PushLogScreen (модуль)"
Cohesion: 0.22
Nodes (10): PushStatus, Compare(), Field(), kindLabel(), LogRow(), PushLogCardScreen(), PushLogLink(), PushLogScreen() (+2 more)

### Community 102 - "KnowledgeBackup (модуль)"
Cohesion: 0.33
Nodes (5): KnowledgeBackup, Check, Entry, Manifest, Report

### Community 105 - "ReceiptEntity"
Cohesion: 0.15
Nodes (10): DupDecisions, ReceiptEntity, ReceiptDup, Level, LIKELY, POSSIBLE, Match, Pair2 (+2 more)

### Community 106 - ".items"
Cohesion: 0.23
Nodes (5): ReceiptTables, ReceiptItem, save(), tripOfItem(), ReceiptsFromSheetTest

### Community 108 - "release-candidate.yml (модуль)"
Cohesion: 0.20
Nodes (10): GH_TOKEN, rc, environment, runs-on, steps, timeout-minutes, env, name (+2 more)

### Community 109 - "rollback.yml (модуль)"
Cohesion: 0.20
Nodes (10): default, description, type, dry_run, to, on, workflow_dispatch, description (+2 more)

### Community 111 - "AppIcons.kt"
Cohesion: 0.10
Nodes (9): AppIconImage(), IconCard(), IconPreview(), PreviewMode, HOME, LIST, LOCK, SPLASH (+1 more)

### Community 113 - "assertnotnull"
Cohesion: 0.17
Nodes (5): HeaderArtCard(), Appearance, HeaderArt, Art, HeaderArtTest

### Community 114 - "release-candidate.yml (модуль)"
Cohesion: 0.22
Nodes (9): with, cache-read-only, distribution, fetch-depth, java-version, name, path, ref (+1 more)

### Community 117 - "AccountScreen"
Cohesion: 0.15
Nodes (14): signedMoney(), AccountScreen(), BalanceSpark(), dayLabel(), MiniStat(), AppIconScreen(), CategoryScreen(), SortToggle() (+6 more)

### Community 119 - "Status"
Cohesion: 0.25
Nodes (8): Status, AMBIGUOUS, CONFIRM, DAMAGED, KNOWN, MISSING, RECOGNIZED, UNREADABLE

### Community 121 - "Recurring"
Cohesion: 0.30
Nodes (6): RecurringEntity, Recurring, Suggestion, DueRecurringBanner(), RecurringDialog(), RecurringScreen()

### Community 126 - "ZeniActivity.kt"
Cohesion: 0.07
Nodes (9): Seed, MonetaTheme(), isTab(), LockScreen(), OnboardingScreen(), SplashOverlay(), Tab, ZeniActivity (+1 more)

### Community 127 - "ScanScreen (модуль)"
Cohesion: 0.33
Nodes (6): RFilter, ALL, ARCHIVE, ERR, REVIEW, WORK

### Community 130 - "AnalyticsScreen"
Cohesion: 0.43
Nodes (4): AnalyticsScreen(), Card(), Stat(), Title()

### Community 137 - "Basis"
Cohesion: 0.20
Nodes (10): Basis, GEMINI, GROUP, HISTORY, MANUAL, MERCHANT, NONE, RULE (+2 more)

### Community 138 - "ZeniScreens.kt"
Cohesion: 0.10
Nodes (18): AchievementCard(), achievementIcon(), CalChip(), cellBg(), dayWord(), FinCalendarScreen(), GameSettingsCard(), heat() (+10 more)

### Community 140 - "IconLook"
Cohesion: 0.06
Nodes (26): Contrast, Hsl, Hsv, IconLook, IconLibrary, Group, Item, StudioPrefs (+18 more)

### Community 143 - "AppearanceScreen"
Cohesion: 0.27
Nodes (9): AppearanceScreen(), BackdropSection(), Mini(), Preview(), Section(), Segmented(), ThemeCard(), SaveSound (+1 more)

### Community 144 - "AppDb"
Cohesion: 0.13
Nodes (4): AppDb, Knowledge, lastCategory(), pickMerchant()

### Community 147 - "SubMode"
Cohesion: 0.25
Nodes (6): SubMode, ASK, MERCHANT, NONE, RULES, TYPE

## Knowledge Gaps
- **162 isolated node(s):** `ALL`, `WORK`, `REVIEW`, `ERR`, `ARCHIVE` (+157 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 510 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **47 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `CategoryEntity` connect `CategoryEntity` to `startOfDay`, `База Room и журнал пушей`, `.clear`, `Строки таблицы и счета`, `DesignSystem.kt`, `Обработка пушей`, `IconLook`, `TripEntity`, `AppDb`, `.apply`, `ProgressWrappedTest`, `Pro-листы таблицы`, `AddScreen`, `PushTest.kt`, `assertfalse`, `Коллекция товаров`, `Доски (Boards)`, `.handle`, `SmartClassification171Test.kt`, `Приёмка и сохранение чеков`, `HomeScreen.kt`, `MerchantSelectorTest`, `OpConvert (модуль)`, `ContextClassificationTest (модуль)`, `money`, `AccountEntity`, `.resolve`, `ThailandBankTest (модуль)`, `TravelReceiptTest (модуль)`, `SmartClassificationTest (модуль)`, `KnTaxon`, `BankSafetyTest (модуль)`, `.cards`, `WrappedPeriodsTest`, `GameBlockTest`, `LogicTest.kt`, `Rates (модуль)`, `Integrity (модуль)`, `ManualPurchaseTest.kt`, `FullRestoreTest.kt`, `Progress (модуль)`, `PurposeDailyTest.kt`, `Block5Test`, `QuickInput (модуль)`, `DeleteConfirmTest (модуль)`, `assertnull`, `.items`?**
  _High betweenness centrality (0.103) - this node is a cross-community bridge._
- **Are the 28 inferred relationships involving `OperationEntity` (e.g. with `.apply()` and `.r167_addItem_toBankLinkedReceipt_doesNotIncreaseCharge()`) actually correct?**
  _`OperationEntity` has 28 INFERRED edges - model-reasoned connections that need verification._
- **What connects `ALL`, `WORK`, `REVIEW` to the rest of the system?**
  _162 weakly-connected nodes found - possible missing edges._
- **Should `SheetFormat` be split into smaller, more focused modules?**
  _Cohesion score 0.05197368421052632 - nodes in this community are weakly interconnected._
- **Why does `AccountEntity` connect `AccountEntity` to `База Room и журнал пушей`, `Строки таблицы и счета`, `Обработка пушей`, `TripEntity`, `AppDb`, `ProgressWrappedTest`, `Pro-листы таблицы`, `Fx`, `Доски (Boards)`, `.handle`, `SmartClassification171Test.kt`, `Приёмка и сохранение чеков`, `OpConvert (модуль)`, `ContextClassificationTest (модуль)`, `money`, `CatIcon`, `ManualPurchase (модуль)`, `ThailandBankTest (модуль)`, `TravelReceiptTest (модуль)`, `SmartClassificationTest (модуль)`, `AccountMatch (модуль)`, `PriceDiscountTest (модуль)`, `DesignPolishTest (модуль)`, `BankSafetyTest (модуль)`, `GameBlockTest`, `LogicTest.kt`, `Rates (модуль)`, `Integrity (модуль)`, `ManualPurchaseTest.kt`, `ReceiptSaver (модуль)`, `Progress (модуль)`, `Block5Test`, `DeleteConfirmTest (модуль)`, `PushLogScreen (модуль)`, `.items`, `BankFxTest`?**
  _High betweenness centrality (0.070) - this node is a cross-community bridge._
- **Are the 31 inferred relationships involving `CategoryEntity` (e.g. with `.run()` and `pull()`) actually correct?**
  _`CategoryEntity` has 31 INFERRED edges - model-reasoned connections that need verification._
- **Should `Backdrop.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.12987012987012986 - nodes in this community are weakly interconnected._