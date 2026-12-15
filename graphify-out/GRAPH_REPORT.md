# Graph Report - notiflog  (2026-12-15)

## Corpus Check
- 184 files · ~250,686 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 31 file(s) not represented in the graph (top: .xml 22, (none) 2, .properties 2)

## Summary
- 3427 nodes · 10882 edges · 155 communities (101 shown, 54 thin omitted)
- Extraction: 94% EXTRACTED · 6% INFERRED · 0% AMBIGUOUS · INFERRED: 693 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `fd600633`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- SheetFormat
- OperationEntity
- Kind
- PushJournalTest.kt
- База Room и журнал пушей
- ScanScreen.kt
- GoogleSync.kt
- .clear
- Импорт и аналитика
- SaveFeedback.kt
- Строки таблицы и счета
- Хранилище знаний
- Дизайн-система и продавцы
- Обработка пушей
- GoogleAuth.kt
- TripEntity
- SmartClassifier.kt
- .apply
- CandlesScreen
- Pro-листы таблицы
- AddScreen
- KnowledgeTest
- IconLook
- Коллекция товаров
- Сопоставление текста
- Доски (Boards)
- Тесты знаний
- SmartClassification171Test.kt
- IconStudio
- Формат Pro-листов
- Приёмка и сохранение чеков
- BankTransferTest.kt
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
- .toJson
- ReceiptQueue
- money
- .restore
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
- PushListener.kt
- ReceiptQueue.kt
- .cards
- ThemesTest.kt
- PriceIntelTest (модуль)
- asserttrue
- LogicTest.kt
- Rates (модуль)
- Integrity (модуль)
- ManualPurchaseTest.kt
- MonetaWidget.kt
- MerchantTypes
- ReceiptSaver (модуль)
- FullRestoreTest.kt
- SyncWorker
- ColorEditor
- ci.yml (модуль)
- release.yml (модуль)
- release.yml (модуль)
- Progress (модуль)
- PurposeDailyTest.kt
- ReceiptItem
- Block5Test
- Theme (модуль)
- release-candidate.yml (модуль)
- SmartReview.kt
- CustomIcons.kt
- SheetFormat.kt
- ci.yml (модуль)
- QuickInput (модуль)
- rollback.yml (модуль)
- rollback.yml (модуль)
- DeleteConfirmTest (модуль)
- ScanScreen.kt
- TxType
- KeepAliveService
- PushLogScreen (модуль)
- assertnull
- KnowledgeBackup (модуль)
- CollectionScreen (модуль)
- ReceiptDupScreen
- .items
- TravelStage3Test.kt
- release-candidate.yml (модуль)
- rollback.yml (модуль)
- .onCreate
- AppIcons.kt
- IconStudio.kt
- assertnotnull
- release-candidate.yml (модуль)
- MerchantDirectory
- CandlesScreen.kt
- AccountScreen
- Analysis (модуль)
- Status
- PriceIntel (модуль)
- Recurring
- .onCreate
- .clear
- ManualPurchaseScreen
- BankFxTest
- .onCreate
- ScanScreen (модуль)
- ReceiptDateTest.kt
- ReceiptDup
- AnalyticsScreen
- Contrast
- Basis
- ZeniScreens.kt
- AppRoot
- IconStudioTest
- Classifier
- .deltas
- AppearanceScreen
- AppDb
- Result
- TableVaultTest
- SubMode
- Fx
- PushTest.kt
- SupportSQLiteDatabase
- .k
- groupVote
- Callback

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
- `ScanScreen()` --calls--> `money()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/ScanScreen.kt → moneta/src/main/java/com/kurmashev/moneta/data/Logic.kt
- `AppRoot()` --calls--> `ScanScreen()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/ZeniActivity.kt → moneta/src/main/java/com/kurmashev/moneta/ui/ScanScreen.kt
- `KeySetup()` --calls--> `BasicField()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/ScanScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/AddScreen.kt
- `KeyDialog()` --calls--> `BasicField()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/ScanScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/AddScreen.kt

## Import Cycles
- None detected.

## Communities (155 total, 54 thin omitted)

### Community 0 - "SheetFormat"
Cohesion: 0.22
Nodes (4): sheet(), SheetFormat, Pal, SheetDef

### Community 1 - "OperationEntity"
Cohesion: 0.13
Nodes (17): Budgets, BudgetState, BudgetEntity, CategoryEntity, OperationEntity, OpType, RateEntity, ReceiptStatus (+9 more)

### Community 2 - "Kind"
Cohesion: 0.25
Nodes (8): Kind, AVG_PURCHASE, BUDGET, CATEGORY_CHANGE, CATEGORY_SHARE, PRICE_CHANGE, RECURRING, WEEKDAY

### Community 4 - "База Room и журнал пушей"
Cohesion: 0.05
Nodes (3): MonetaDao, CatUsage, PushLogEntity

### Community 6 - "GoogleSync.kt"
Cohesion: 0.15
Nodes (14): baseAmount(), create(), email(), ensureLayout(), ensureSpreadsheet(), info(), read(), Result (+6 more)

### Community 7 - ".clear"
Cohesion: 0.11
Nodes (22): Daily, Cell, Day, Line, Mode, ACTIVITY, INCOME, OPS (+14 more)

### Community 8 - "Импорт и аналитика"
Cohesion: 0.07
Nodes (9): Export, ImpOp, ImportParser, ImportResult, ImpTransfer, ParsedImport, XlsxReader, ImportTest (+1 more)

### Community 9 - "SaveFeedback.kt"
Cohesion: 0.11
Nodes (8): Settings, SaveSummary, Lines, SaveBanner(), SaveFeedback, Event, SaveSound, SummaryRow()

### Community 10 - "Строки таблицы и счета"
Cohesion: 0.07
Nodes (6): SheetRows, CatStats, TripSheet, AccountsV9Test, Callback, GoogleTest

### Community 11 - "Хранилище знаний"
Cohesion: 0.08
Nodes (3): KnMerchantAlias, KnJson, KnowledgeDao

### Community 12 - "Дизайн-система и продавцы"
Cohesion: 0.14
Nodes (14): Privacy, fabVisible(), Motion, pressable(), Z, ZC, ZeniAmount(), ZeniCard() (+6 more)

### Community 13 - "Обработка пушей"
Cohesion: 0.12
Nodes (10): PushItemEntity, Parsed, PushProcessor, Reparsed, Trace, TripChoice, Auto, Picked (+2 more)

### Community 14 - "GoogleAuth.kt"
Cohesion: 0.15
Nodes (5): await(), GoogleAuth, GoogleScreen(), Info(), PreviewBlock()

### Community 15 - "TripEntity"
Cohesion: 0.06
Nodes (41): Country, TripEntity, rootMap(), TripRules, Exclusions, Mode, AUTO, MANUAL (+33 more)

### Community 16 - "SmartClassifier.kt"
Cohesion: 0.22
Nodes (18): classify(), compatible(), contextCategory(), Hint, hintFor(), MerchantHint, merchantHint(), merchantHistory() (+10 more)

### Community 18 - "CandlesScreen"
Cohesion: 0.17
Nodes (9): Candle, Candles, RateBook, PeriodType, DAY, MONTH, PERIOD, WEEK (+1 more)

### Community 20 - "Pro-листы таблицы"
Cohesion: 0.11
Nodes (11): Pro, Calc, Group, AVAILABLE, CRYPTO, DEBT, INVEST, OTHER (+3 more)

### Community 21 - "AddScreen"
Cohesion: 0.11
Nodes (27): fullName(), isExpression(), orderByUsage(), AddScreen(), BasicField(), CalculatorDialog(), CatCell(), CategoryPicker() (+19 more)

### Community 23 - "IconLook"
Cohesion: 0.25
Nodes (9): IconLook, argb(), autoGlyph(), backdropOf(), effShape(), effStyle(), IconStyleSettings(), LookIcon() (+1 more)

### Community 24 - "Коллекция товаров"
Cohesion: 0.14
Nodes (16): ReceiptEntity, KnMerchant, KnProduct, KnStatus, Counts, ZeniCollection, Price, ProductCard (+8 more)

### Community 25 - "Сопоставление текста"
Cohesion: 0.08
Nodes (18): KnText, Measures, Learning, Decision, ProductChoice, Report, MerchantMatcher, Match (+10 more)

### Community 26 - "Доски (Boards)"
Cohesion: 0.15
Nodes (7): Area, Board, Boards, Input, ChartSpec, NumFmt, Styled

### Community 27 - "Тесты знаний"
Cohesion: 0.20
Nodes (4): ControlTotals, MigrationGuard, Gen, Report

### Community 28 - "SmartClassification171Test.kt"
Cohesion: 0.07
Nodes (15): d(), hints(), Currency, ReceiptMath, Check, Doc, ItemMoney, Option (+7 more)

### Community 29 - "IconStudio"
Cohesion: 0.27
Nodes (3): StudioPrefs, IconStudio(), isCustom()

### Community 31 - "Приёмка и сохранение чеков"
Cohesion: 0.18
Nodes (5): Outcome, AlreadySaved, Error, Saved, AcceptanceTest

### Community 32 - "BankTransferTest.kt"
Cohesion: 0.18
Nodes (3): rateText(), feeKey(), BankTransferTest

### Community 33 - "Безопасность копий"
Cohesion: 0.16
Nodes (6): BackupSafety, Counts, Head, Preview, Slot, BackupSafetyTest

### Community 34 - "HomeScreen.kt"
Cohesion: 0.09
Nodes (25): CategoryScreen(), SortToggle(), agoShort(), BarHint, CategoryRow(), CatSlice, Chip(), CurrencyChips() (+17 more)

### Community 35 - "AppIconTest.kt"
Cohesion: 0.09
Nodes (9): SecretStore, State, ENCRYPTED, NONE, PLAIN_FALLBACK, UNREADABLE, AppIcons, Variant (+1 more)

### Community 36 - "KnRule"
Cohesion: 0.20
Nodes (9): KnLog, KnRule, RuleScope, RuleEngine, Decision, Apply, Conflict, None (+1 more)

### Community 40 - "ReceiptPlan.kt"
Cohesion: 0.29
Nodes (8): build(), Line, mixedTrips(), Mode, CATEGORIES, ITEMS, ONE, plain()

### Community 41 - "OpConvert (модуль)"
Cohesion: 0.12
Nodes (5): OpConvert, Preview, PushLinkEntity, TransferRouteEntity, OpConvertTest

### Community 43 - "StatusScreen (модуль)"
Cohesion: 0.14
Nodes (13): ago(), Group(), KnowledgeBlock(), Line(), Lvl, BAD, OK, WARN (+5 more)

### Community 44 - ".toJson"
Cohesion: 0.20
Nodes (6): MerchantRuleEntity, SourceRuleEntity, Importer, OldLinks, RuleIssues, Issue

### Community 45 - "ReceiptQueue"
Cohesion: 0.05
Nodes (20): dayTitle(), ReceiptImage, ReceiptQueue, Added, Duplicate, Ok, Similar, Progress (+12 more)

### Community 46 - "money"
Cohesion: 0.13
Nodes (20): clean(), Currency, CustomPeriod, money(), moneyShort(), signedMoney(), symbol(), Keypad() (+12 more)

### Community 47 - ".restore"
Cohesion: 0.11
Nodes (5): Backup, Content, TransferEntity, pull(), push()

### Community 48 - "CatIcon"
Cohesion: 0.11
Nodes (18): AccountKind, Choice(), DeleteAccountFlow(), DeletedAccountsDialog(), restoreAccount(), SwipeToConfirm(), Warn(), AccountDialog() (+10 more)

### Community 49 - ".resolve"
Cohesion: 0.18
Nodes (7): MerchantIdentity, Candidate, Resolution, MerchantName, ReceiptMerchant, RememberSpellingCard(), pickMerchant()

### Community 50 - "ManualPurchase (модуль)"
Cohesion: 0.23
Nodes (8): newId(), ManualPurchase, Line, Match, Plan, Result, Error, Saved

### Community 52 - "Boards (модуль)"
Cohesion: 0.12
Nodes (17): St, BOLD, CARD, CARD_LABEL, CARD_SUB, CARD_VALUE, HEAD, HEAD_R (+9 more)

### Community 53 - "PriceIntel (модуль)"
Cohesion: 0.17
Nodes (14): PriceIntel, Assortment, Check, Delta, Dir, DOWN, SAME, UP (+6 more)

### Community 56 - "KnTaxon"
Cohesion: 0.15
Nodes (12): KnTaxon, KnIntegrity, Issue, Level, ERROR, OK, WARN, Taxonomy (+4 more)

### Community 57 - "AccountMatch (модуль)"
Cohesion: 0.14
Nodes (10): AccountEntity, Seed, AccountMatch, Hit, PushRouting, Decision, Op, Review (+2 more)

### Community 59 - "ReceiptAi"
Cohesion: 0.13
Nodes (13): ReceiptAi, AiException, Fail, BAD_KEY, BAD_RESPONSE, MODEL, NETWORK, OVERLOADED (+5 more)

### Community 61 - "DesignPolishTest (модуль)"
Cohesion: 0.17
Nodes (5): balanceSteps(), BalStep, GroupDigits, OffsetMapping, DesignPolishTest

### Community 66 - ".cards"
Cohesion: 0.14
Nodes (12): Wrapped, Card, Period, Span, ALL, DAY, MONTH, QUARTER (+4 more)

### Community 69 - "asserttrue"
Cohesion: 0.05
Nodes (6): PrefsBackup, WrappedImage, GameBlockTest, InsightsTest, ProgressWrappedTest, WrappedPeriodsTest

### Community 70 - "LogicTest.kt"
Cohesion: 0.14
Nodes (10): Retention, calc(), evalExpr(), BudgetTest, CalcTest, CandlesTest, LogicTest, RetentionTest (+2 more)

### Community 72 - "Integrity (модуль)"
Cohesion: 0.17
Nodes (8): Integrity, Issue, Level, ERROR, INFO, OK, WARN, Money

### Community 75 - "MerchantTypes"
Cohesion: 0.16
Nodes (13): MerchantTypes, Ctx, CLOTHING, COSMETICS, ELECTRONICS, FOOD_SERVICE, GROCERY, OTHER (+5 more)

### Community 76 - "ReceiptSaver (модуль)"
Cohesion: 0.28
Nodes (5): ReceiptSaver, AddPlan, DeletePlan, RemovePlan, SavedReceipt()

### Community 79 - "ColorEditor"
Cohesion: 0.24
Nodes (8): Hsl, Hsv, BasicHex(), color(), ColorEditor(), Seg(), Swatches(), Wheel()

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

### Community 85 - "ReceiptItem"
Cohesion: 0.16
Nodes (5): ReceiptItem, Draft, save(), tripOfItem(), ReceiptTest

### Community 87 - "Theme (модуль)"
Cohesion: 0.11
Nodes (3): C, icon(), MonetaTheme()

### Community 88 - "release-candidate.yml (модуль)"
Cohesion: 0.13
Nodes (14): concurrency, cancel-in-progress, group, ref, jobs, name, on, workflow_dispatch (+6 more)

### Community 89 - "SmartReview.kt"
Cohesion: 0.24
Nodes (14): ZeniButton(), ZeniSheet(), BulkCard(), CheckNewSheet(), ItemDetails(), itemKey(), MathCard(), ProposalCard() (+6 more)

### Community 90 - "CustomIcons.kt"
Cohesion: 0.12
Nodes (8): Art, ArtIcon(), CustomIcon(), IconFiles, isCustomIcon(), L, path(), WalletRedMint()

### Community 92 - "ci.yml (модуль)"
Cohesion: 0.14
Nodes (14): jobs, tests, if, name, run, uses, with, runs-on (+6 more)

### Community 93 - "QuickInput (модуль)"
Cohesion: 0.21
Nodes (4): moneyRaw(), QuickInput, Template, QuickSaveTest

### Community 94 - "rollback.yml (модуль)"
Cohesion: 0.15
Nodes (12): concurrency, cancel-in-progress, group, jobs, rollback, name, permissions, contents (+4 more)

### Community 95 - "rollback.yml (модуль)"
Cohesion: 0.15
Nodes (13): GH_TOKEN, TO, steps, env, if, name, run, uses (+5 more)

### Community 96 - "DeleteConfirmTest (модуль)"
Cohesion: 0.35
Nodes (4): DeletePreview, Effect, Info, DeleteConfirmTest

### Community 97 - "ScanScreen.kt"
Cohesion: 0.11
Nodes (4): MonetaApp, Prefs, chooseMath(), rekey()

### Community 98 - "TxType"
Cohesion: 0.14
Nodes (10): TxKind, CASHBACK, FEE, PLAIN, REFUND, WITHDRAWAL, TxType, EXPENSE (+2 more)

### Community 100 - "PushLogScreen (модуль)"
Cohesion: 0.21
Nodes (11): PushStatus, Compare(), Field(), kindLabel(), LogRow(), PushLogCardScreen(), PushLogLink(), PushLogScreen() (+3 more)

### Community 102 - "KnowledgeBackup (модуль)"
Cohesion: 0.17
Nodes (5): KnowledgeBackup, Check, Entry, Manifest, Report

### Community 103 - "CollectionScreen (модуль)"
Cohesion: 0.32
Nodes (14): ColChip(), CollectionError(), CollectionList(), CollectionScreen(), day(), deltaColor(), fmtQty(), Head() (+6 more)

### Community 108 - "release-candidate.yml (модуль)"
Cohesion: 0.20
Nodes (10): GH_TOKEN, rc, environment, runs-on, steps, timeout-minutes, env, name (+2 more)

### Community 109 - "rollback.yml (модуль)"
Cohesion: 0.20
Nodes (10): default, description, type, dry_run, to, on, workflow_dispatch, description (+2 more)

### Community 110 - ".onCreate"
Cohesion: 0.20
Nodes (3): Tab, ZeniActivity, AuthenticationCallback

### Community 111 - "AppIcons.kt"
Cohesion: 0.10
Nodes (10): AppIconImage(), AppIconScreen(), IconCard(), IconPreview(), PreviewMode, HOME, LIST, LOCK (+2 more)

### Community 113 - "assertnotnull"
Cohesion: 0.18
Nodes (4): Appearance, HeaderArt, Art, HeaderArtTest

### Community 114 - "release-candidate.yml (модуль)"
Cohesion: 0.22
Nodes (9): with, cache-read-only, distribution, fetch-depth, java-version, name, path, ref (+1 more)

### Community 115 - "MerchantDirectory"
Cohesion: 0.30
Nodes (6): MerchantDirectory, Entry, Source, BANK, HISTORY, KNOWN

### Community 116 - "CandlesScreen.kt"
Cohesion: 0.12
Nodes (8): SparkMode, CandleChart(), CandlesScreen(), Cell(), label(), StatLine(), usd(), usdShort()

### Community 117 - "AccountScreen"
Cohesion: 0.24
Nodes (5): AccountScreen(), BalanceSpark(), dayLabel(), MiniStat(), Haptic

### Community 119 - "Status"
Cohesion: 0.25
Nodes (8): Status, AMBIGUOUS, CONFIRM, DAMAGED, KNOWN, MISSING, RECOGNIZED, UNREADABLE

### Community 120 - "PriceIntel (модуль)"
Cohesion: 0.25
Nodes (8): Status, DOWN, FIRST_IN_STORE, NEW_PRODUCT, NO_PRICE, SAME, UNKNOWN_PRODUCT, UP

### Community 121 - "Recurring"
Cohesion: 0.35
Nodes (6): RecurringEntity, Recurring, Suggestion, DueRecurringBanner(), RecurringDialog(), RecurringScreen()

### Community 124 - "ManualPurchaseScreen"
Cohesion: 0.43
Nodes (7): BackHandlerCompat(), ItemRow(), ManualPurchaseScreen(), num(), Pick, plain(), valid()

### Community 126 - ".onCreate"
Cohesion: 0.12
Nodes (3): LockScreen(), OnboardingScreen(), SplashOverlay()

### Community 127 - "ScanScreen (модуль)"
Cohesion: 0.33
Nodes (6): RFilter, ALL, ARCHIVE, ERR, REVIEW, WORK

### Community 129 - "ReceiptDup"
Cohesion: 0.31
Nodes (6): ReceiptDup, Level, LIKELY, POSSIBLE, Match, Pair2

### Community 130 - "AnalyticsScreen"
Cohesion: 0.24
Nodes (7): TypeChip(), AnalyticsScreen(), Card(), Stat(), Title(), ExportDialog(), PeriodArrows()

### Community 137 - "Basis"
Cohesion: 0.20
Nodes (10): Basis, GEMINI, GROUP, HISTORY, MANUAL, MERCHANT, NONE, RULE (+2 more)

### Community 138 - "ZeniScreens.kt"
Cohesion: 0.12
Nodes (9): AchievementCard(), achievementIcon(), dayWord(), GameSettingsCard(), ProgressScreen(), rarityColor(), Stat(), StreakCard() (+1 more)

### Community 139 - "AppRoot"
Cohesion: 0.14
Nodes (13): BudgetBar(), BudgetCard(), budgetColor(), BudgetDialog(), BudgetsScreen(), ImportScreen(), InfoCard(), InsightsScreen() (+5 more)

### Community 140 - "IconStudioTest"
Cohesion: 0.18
Nodes (4): IconLibrary, Group, Item, IconStudioTest

### Community 142 - ".deltas"
Cohesion: 0.31
Nodes (5): Analytics, Delta, Merchant, Summary, DateRange

### Community 143 - "AppearanceScreen"
Cohesion: 0.40
Nodes (8): AppearanceScreen(), HeaderArtCard(), Mini(), Preview(), Section(), Segmented(), ThemeCard(), Palette

### Community 144 - "AppDb"
Cohesion: 0.15
Nodes (3): AppDb, Knowledge, lastCategory()

### Community 145 - "Result"
Cohesion: 0.22
Nodes (9): CategoryStatus, CONFIRM, KNOWN, PROPOSED, ProductStatus, AMBIGUOUS, KNOWN, NEW (+1 more)

### Community 147 - "SubMode"
Cohesion: 0.25
Nodes (6): SubMode, ASK, MERCHANT, NONE, RULES, TYPE

### Community 153 - "groupVote"
Cohesion: 0.60
Nodes (5): GroupVote, groupVote(), Agree, Conflict, None

## Knowledge Gaps
- **162 isolated node(s):** `ALL`, `WORK`, `REVIEW`, `ERR`, `ARCHIVE` (+157 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 513 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **54 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `CategoryEntity` connect `OperationEntity` to `PushJournalTest.kt`, `База Room и журнал пушей`, `.clear`, `Строки таблицы и счета`, `IconStudioTest`, `Обработка пушей`, `.deltas`, `TripEntity`, `AppDb`, `.apply`, `SmartClassifier.kt`, `Result`, `Pro-листы таблицы`, `AddScreen`, `PushTest.kt`, `Коллекция товаров`, `groupVote`, `Доски (Boards)`, `SmartClassification171Test.kt`, `Приёмка и сохранение чеков`, `BankTransferTest.kt`, `HomeScreen.kt`, `MerchantSelectorTest`, `OpConvert (модуль)`, `ContextClassificationTest (модуль)`, `.toJson`, `money`, `.restore`, `ThailandBankTest (модуль)`, `TravelReceiptTest (модуль)`, `SmartClassificationTest (модуль)`, `KnTaxon`, `AccountMatch (модуль)`, `BankSafetyTest (модуль)`, `.cards`, `asserttrue`, `LogicTest.kt`, `Integrity (модуль)`, `ManualPurchaseTest.kt`, `FullRestoreTest.kt`, `PurposeDailyTest.kt`, `ReceiptItem`, `Block5Test`, `SmartReview.kt`, `QuickInput (модуль)`, `DeleteConfirmTest (модуль)`, `assertnull`, `.items`, `TravelStage3Test.kt`?**
  _High betweenness centrality (0.092) - this node is a cross-community bridge._
- **Are the 28 inferred relationships involving `OperationEntity` (e.g. with `.apply()` and `.r167_addItem_toBankLinkedReceipt_doesNotIncreaseCharge()`) actually correct?**
  _`OperationEntity` has 28 INFERRED edges - model-reasoned connections that need verification._
- **What connects `ALL`, `WORK`, `REVIEW` to the rest of the system?**
  _162 weakly-connected nodes found - possible missing edges._
- **Should `OperationEntity` be split into smaller, more focused modules?**
  _Cohesion score 0.12682926829268293 - nodes in this community are weakly interconnected._
- **Why does `AccountEntity` connect `AccountMatch (модуль)` to `OperationEntity`, `PushJournalTest.kt`, `База Room и журнал пушей`, `Импорт и аналитика`, `Строки таблицы и счета`, `Обработка пушей`, `TripEntity`, `AppDb`, `Pro-листы таблицы`, `Доски (Boards)`, `SmartClassification171Test.kt`, `Приёмка и сохранение чеков`, `BankTransferTest.kt`, `OpConvert (модуль)`, `ContextClassificationTest (модуль)`, `.toJson`, `money`, `.restore`, `CatIcon`, `ManualPurchase (модуль)`, `ThailandBankTest (модуль)`, `TravelReceiptTest (модуль)`, `SmartClassificationTest (модуль)`, `PriceDiscountTest (модуль)`, `DesignPolishTest (модуль)`, `BankSafetyTest (модуль)`, `asserttrue`, `LogicTest.kt`, `Rates (модуль)`, `Integrity (модуль)`, `ManualPurchaseTest.kt`, `ReceiptItem`, `Block5Test`, `DeleteConfirmTest (модуль)`, `PushLogScreen (модуль)`, `.items`, `TravelStage3Test.kt`, `BankFxTest`?**
  _High betweenness centrality (0.085) - this node is a cross-community bridge._
- **Are the 31 inferred relationships involving `CategoryEntity` (e.g. with `.run()` and `pull()`) actually correct?**
  _`CategoryEntity` has 31 INFERRED edges - model-reasoned connections that need verification._
- **Should `База Room и журнал пушей` be split into smaller, more focused modules?**
  _Cohesion score 0.05337078651685393 - nodes in this community are weakly interconnected._