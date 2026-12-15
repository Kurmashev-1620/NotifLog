# Graph Report - notiflog  (2026-12-15)

## Corpus Check
- 183 files · ~249,147 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 31 file(s) not represented in the graph (top: .xml 22, (none) 2, .properties 2)

## Summary
- 3394 nodes · 10789 edges · 147 communities (91 shown, 56 thin omitted)
- Extraction: 94% EXTRACTED · 6% INFERRED · 0% AMBIGUOUS · INFERRED: 692 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `57b2f225`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- Синхронизация Google Sheets
- OperationEntity
- Contrast
- PushJournalTest.kt
- База Room и журнал пушей
- ScanScreen.kt
- PrefsBackup
- Daily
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
- SaveFeedback.kt
- .itemsToJson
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
- HomeScreen
- Иконки приложения
- KnRule
- Репозиторий знаний
- .resolve
- Классификатор
- ReceiptMath
- OpConvert (модуль)
- ContextClassificationTest (модуль)
- StatusScreen (модуль)
- MerchantRuleEntity
- DailyScreen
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
- MonetaApp
- Purpose (модуль)
- BankFxTest (модуль)
- RecognitionLog
- PriceIntelTest (модуль)
- InsightsTest (модуль)
- LogicTest.kt
- Rates (модуль)
- Integrity (модуль)
- SyncWorker (модуль)
- assertfalse
- MerchantRow
- ReceiptSaver (модуль)
- applicationprovider
- ProgressWrappedTest (модуль)
- AccountsV9Test.kt
- ci.yml (модуль)
- release.yml (модуль)
- release.yml (модуль)
- Progress (модуль)
- .cards
- asserttrue
- .fromJson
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
- ReceiptDateTest.kt
- Classifier (модуль)
- FullRestoreTest.kt
- PushLogScreen (модуль)
- GoogleTest
- KnowledgeBackup (модуль)
- CollectionScreen (модуль)
- ScanScreen
- ReceiptPlan (модуль)
- TravelStage3Test.kt
- release-candidate.yml (модуль)
- rollback.yml (модуль)
- .afterSave
- .tween
- IconStudio.kt
- assertnotnull
- release-candidate.yml (модуль)
- IconStudio
- jsonobject
- RestoreIssues (модуль)
- Analysis (модуль)
- MerchantName
- PriceIntel (модуль)
- startOfDay
- PushTest (модуль)
- PreviewMode
- ManualPurchaseScreen
- ColorEditor
- .onCreate
- ScanScreen (модуль)
- ClassifierTest (модуль)
- AcceptanceTest (модуль)
- ThemesTest.kt
- IconLook
- HomeScreen.kt
- Outcome
- IconLibrary
- ProposalStyle
- .deltas
- Basis
- AppearanceScreen
- SubMode
- OffsetMapping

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
- `AppearanceScreen()` --calls--> `AppIconImage()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/AppearanceScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/AppIcons.kt
- `AppearanceScreen()` --calls--> `IconStyleSettings()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/AppearanceScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/IconStudio.kt
- `AppRoot()` --calls--> `AppearanceScreen()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/ZeniActivity.kt → moneta/src/main/java/com/kurmashev/moneta/ui/AppearanceScreen.kt
- `Preview()` --calls--> `CatIcon()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/AppearanceScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/HomeScreen.kt
- `CatCell()` --calls--> `icon()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/AddScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/Theme.kt

## Import Cycles
- None detected.

## Communities (147 total, 56 thin omitted)

### Community 0 - "Синхронизация Google Sheets"
Cohesion: 0.05
Nodes (22): await(), GoogleAuth, baseAmount(), create(), email(), ensureLayout(), ensureSpreadsheet(), info() (+14 more)

### Community 1 - "OperationEntity"
Cohesion: 0.11
Nodes (17): Content, Budgets, RateBook, BudgetEntity, CategoryEntity, OperationEntity, OpType, RateEntity (+9 more)

### Community 7 - "Daily"
Cohesion: 0.10
Nodes (22): Daily, Cell, Day, Line, Mode, ACTIVITY, INCOME, OPS (+14 more)

### Community 8 - "Импорт и аналитика"
Cohesion: 0.08
Nodes (8): Export, ImpOp, ImportParser, ImportResult, ImpTransfer, ParsedImport, XlsxReader, ImportTest

### Community 9 - "ReceiptQueue"
Cohesion: 0.18
Nodes (6): ReceiptQueue, Added, Duplicate, Ok, Similar, ReceiptScreen()

### Community 10 - "Строки таблицы и счета"
Cohesion: 0.15
Nodes (3): SheetRows, CatStats, TripSheet

### Community 12 - "Дизайн-система и продавцы"
Cohesion: 0.12
Nodes (14): Privacy, fabVisible(), Haptic, pressable(), Z, ZC, ZeniAmount(), ZeniCard() (+6 more)

### Community 13 - "Обработка пушей"
Cohesion: 0.12
Nodes (10): PushItemEntity, Parsed, PushProcessor, Reparsed, Trace, TripChoice, Auto, Picked (+2 more)

### Community 14 - "money"
Cohesion: 0.06
Nodes (57): clean(), Currency, CustomPeriod, dayTitle(), fullName(), isExpression(), money(), moneyRaw() (+49 more)

### Community 15 - "TripEntity"
Cohesion: 0.06
Nodes (39): Country, TripEntity, rootMap(), TripRules, Exclusions, Mode, AUTO, MANUAL (+31 more)

### Community 16 - "SmartClassifier.kt"
Cohesion: 0.07
Nodes (45): MerchantTypes, Ctx, CLOTHING, COSMETICS, ELECTRONICS, FOOD_SERVICE, GROCERY, OTHER (+37 more)

### Community 17 - ".restore"
Cohesion: 0.10
Nodes (5): TransferEntity, Special, TagsToSubs, pull(), push()

### Community 18 - "CandlesScreen.kt"
Cohesion: 0.20
Nodes (7): CandleChart(), CandlesScreen(), Cell(), label(), StatLine(), usd(), usdShort()

### Community 20 - "Pro-листы таблицы"
Cohesion: 0.09
Nodes (11): Pro, Calc, Group, AVAILABLE, CRYPTO, DEBT, INVEST, OTHER (+3 more)

### Community 21 - "SaveFeedback.kt"
Cohesion: 0.11
Nodes (8): Settings, SaveSummary, Lines, SaveBanner(), SaveFeedback, Event, SaveSound, SummaryRow()

### Community 24 - "Коллекция товаров"
Cohesion: 0.15
Nodes (11): KnProduct, ZeniCollection, Price, ProductCard, ProductRow, Stats, StoreCard, StoreCmp (+3 more)

### Community 25 - "Сопоставление текста"
Cohesion: 0.12
Nodes (14): KnText, Measures, MerchantMatcher, Match, Ambiguous, Known, New, Query (+6 more)

### Community 26 - "Доски (Boards)"
Cohesion: 0.14
Nodes (7): Area, Board, Boards, Input, ChartSpec, NumFmt, Styled

### Community 27 - "Тесты знаний"
Cohesion: 0.07
Nodes (7): ControlTotals, MigrationGuard, Gen, Report, KnowledgeTest, Callback, Callback

### Community 28 - "SmartClassification171Test.kt"
Cohesion: 0.15
Nodes (3): Doc, ItemMoney, SmartClassification171Test

### Community 33 - "Безопасность копий"
Cohesion: 0.21
Nodes (4): BackupSafety, Head, Slot, BackupSafetyTest

### Community 34 - "HomeScreen"
Cohesion: 0.13
Nodes (20): BudgetBar(), budgetColor(), agoShort(), CategoryRow(), CatSlice, DateBox(), DistributionBar(), Donut() (+12 more)

### Community 35 - "Иконки приложения"
Cohesion: 0.08
Nodes (7): BudgetWatcher, Observer, Prefs, AppIcons, Variant, MonetaWidget, AppIconTest

### Community 36 - "KnRule"
Cohesion: 0.10
Nodes (24): KnMerchantAlias, KnProductAlias, KnRule, KnTaxon, RuleScope, KnIntegrity, Counts, Issue (+16 more)

### Community 38 - ".resolve"
Cohesion: 0.13
Nodes (10): MerchantDirectory, Entry, Source, BANK, HISTORY, KNOWN, MerchantPick, MerchantPicker() (+2 more)

### Community 40 - "ReceiptMath"
Cohesion: 0.15
Nodes (8): Currency, ReceiptMath, Check, Option, Status, AMBIGUOUS, MISMATCH, OK

### Community 41 - "OpConvert (модуль)"
Cohesion: 0.13
Nodes (6): OpConvert, Preview, PushLinkEntity, PushLogEntity, TransferRouteEntity, OpConvertTest

### Community 43 - "StatusScreen (модуль)"
Cohesion: 0.13
Nodes (13): ago(), Group(), KnowledgeBlock(), Line(), Lvl, BAD, OK, WARN (+5 more)

### Community 44 - "MerchantRuleEntity"
Cohesion: 0.19
Nodes (6): MerchantRuleEntity, SourceRuleEntity, Importer, OldLinks, RuleIssues, Issue

### Community 45 - "DailyScreen"
Cohesion: 0.23
Nodes (11): AchievementCard(), achievementIcon(), DailyScreen(), dayWord(), GameSettingsCard(), ProgressScreen(), rarityColor(), Stat() (+3 more)

### Community 46 - "Candles (модуль)"
Cohesion: 0.17
Nodes (10): Candle, Candles, PeriodType, DAY, MONTH, PERIOD, WEEK, YEAR (+2 more)

### Community 47 - "ReceiptDup"
Cohesion: 0.31
Nodes (6): ReceiptDup, Level, LIKELY, POSSIBLE, Match, Pair2

### Community 48 - "CatIcon"
Cohesion: 0.13
Nodes (15): AccountKind, Choice(), DeleteAccountFlow(), DeletedAccountsDialog(), restoreAccount(), SwipeToConfirm(), Warn(), AccountDialog() (+7 more)

### Community 49 - "AppDb"
Cohesion: 0.23
Nodes (8): AppDb, KnMerchant, Knowledge, MerchantIdentity, Candidate, Resolution, MerchantProfileSheet(), pickMerchant()

### Community 50 - "ManualPurchase (модуль)"
Cohesion: 0.14
Nodes (9): newId(), ManualPurchase, Line, Match, Plan, Result, Error, Saved (+1 more)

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
Cohesion: 0.13
Nodes (10): AccountEntity, Seed, AccountMatch, Hit, PushRouting, Decision, Op, Review (+2 more)

### Community 59 - "ReceiptAi"
Cohesion: 0.13
Nodes (13): ReceiptAi, AiException, Fail, BAD_KEY, BAD_RESPONSE, MODEL, NETWORK, OVERLOADED (+5 more)

### Community 61 - "DesignPolishTest (модуль)"
Cohesion: 0.28
Nodes (3): balanceSteps(), BalStep, DesignPolishTest

### Community 63 - "ScanScreen.kt"
Cohesion: 0.19
Nodes (5): chooseMath(), rekey(), save(), tripOfItem(), itemKey()

### Community 64 - "MonetaApp"
Cohesion: 0.05
Nodes (7): RecurringWorker, MonetaApp, KeepAliveService, PushListener, ReceiptWorker, hasPushAccess(), feeKey()

### Community 65 - "Purpose (модуль)"
Cohesion: 0.16
Nodes (3): Purpose, PurposeDialog(), PurposeDailyTest

### Community 66 - "BankFxTest (модуль)"
Cohesion: 0.18
Nodes (3): Fx, Info, BankFxTest

### Community 70 - "LogicTest.kt"
Cohesion: 0.14
Nodes (10): calc(), evalExpr(), AnalyticsTest, BudgetTest, CalcTest, CandlesTest, LogicTest, RetentionTest (+2 more)

### Community 72 - "Integrity (модуль)"
Cohesion: 0.17
Nodes (8): Integrity, Issue, Level, ERROR, INFO, OK, WARN, Money

### Community 73 - "SyncWorker (модуль)"
Cohesion: 0.08
Nodes (5): SyncWorker, GoogleScreen(), Info(), PreviewBlock(), isTab()

### Community 75 - "MerchantRow"
Cohesion: 0.60
Nodes (3): MerchantCard(), MerchantRow(), typeColor()

### Community 76 - "ReceiptSaver (модуль)"
Cohesion: 0.24
Nodes (6): ReceiptSaver, AddPlan, DeletePlan, Draft, RemovePlan, SavedReceipt()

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

### Community 84 - ".cards"
Cohesion: 0.13
Nodes (13): Wrapped, Card, Period, Span, ALL, DAY, MONTH, QUARTER (+5 more)

### Community 86 - ".fromJson"
Cohesion: 0.27
Nodes (3): Backup, Counts, Preview

### Community 87 - "Theme (модуль)"
Cohesion: 0.09
Nodes (13): CategoriesScreen(), CategoryDialog(), CatLine(), EditReq, plural(), toColor(), isCustomIcon(), CatIcon() (+5 more)

### Community 88 - "release-candidate.yml (модуль)"
Cohesion: 0.13
Nodes (14): concurrency, cancel-in-progress, group, ref, jobs, name, on, workflow_dispatch (+6 more)

### Community 89 - "SmartReview.kt"
Cohesion: 0.26
Nodes (12): ZeniButton(), ZeniSheet(), BulkCard(), CheckNewSheet(), ItemDetails(), MathCard(), ProposalCard(), RuleSheet() (+4 more)

### Community 90 - "CustomIcons.kt"
Cohesion: 0.13
Nodes (7): Art, ArtIcon(), CustomIcon(), IconFiles, L, path(), WalletRedMint()

### Community 92 - "ci.yml (модуль)"
Cohesion: 0.14
Nodes (14): jobs, tests, if, name, run, uses, with, runs-on (+6 more)

### Community 93 - "QuickInput (модуль)"
Cohesion: 0.24
Nodes (3): QuickInput, Template, QuickSaveTest

### Community 94 - "rollback.yml (модуль)"
Cohesion: 0.15
Nodes (12): concurrency, cancel-in-progress, group, jobs, rollback, name, permissions, contents (+4 more)

### Community 95 - "rollback.yml (модуль)"
Cohesion: 0.15
Nodes (13): GH_TOKEN, TO, steps, env, if, name, run, uses (+5 more)

### Community 96 - "DeleteConfirmTest (модуль)"
Cohesion: 0.35
Nodes (4): DeletePreview, Effect, Info, DeleteConfirmTest

### Community 98 - "Classifier (модуль)"
Cohesion: 0.17
Nodes (10): TxKind, CASHBACK, FEE, PLAIN, REFUND, WITHDRAWAL, TxType, EXPENSE (+2 more)

### Community 100 - "PushLogScreen (модуль)"
Cohesion: 0.22
Nodes (9): PushStatus, Compare(), Field(), kindLabel(), LogRow(), PushLogCardScreen(), shownStatus(), statusColor() (+1 more)

### Community 102 - "KnowledgeBackup (модуль)"
Cohesion: 0.33
Nodes (5): KnowledgeBackup, Check, Entry, Manifest, Report

### Community 103 - "CollectionScreen (модуль)"
Cohesion: 0.33
Nodes (13): ColChip(), CollectionError(), CollectionList(), CollectionScreen(), day(), deltaColor(), fmtQty(), Head() (+5 more)

### Community 105 - "ScanScreen"
Cohesion: 0.16
Nodes (9): DupDecisions, ReceiptDupScreen(), Counter(), KeyDialog(), KeySetup(), Photo(), ReceiptRow(), receiptStatusText() (+1 more)

### Community 106 - "ReceiptPlan (модуль)"
Cohesion: 0.19
Nodes (10): ReceiptItem, build(), Line, mixedTrips(), Mode, CATEGORIES, ITEMS, ONE (+2 more)

### Community 108 - "release-candidate.yml (модуль)"
Cohesion: 0.20
Nodes (10): GH_TOKEN, rc, environment, runs-on, steps, timeout-minutes, env, name (+2 more)

### Community 109 - "rollback.yml (модуль)"
Cohesion: 0.20
Nodes (10): default, description, type, dry_run, to, on, workflow_dispatch, description (+2 more)

### Community 110 - ".afterSave"
Cohesion: 0.39
Nodes (4): Learning, Decision, ProductChoice, Report

### Community 111 - ".tween"
Cohesion: 0.24
Nodes (9): AppIconImage(), AppIconScreen(), IconCard(), IconPreview(), ZeniLogo(), Motion, LockScreen(), SplashOverlay() (+1 more)

### Community 113 - "assertnotnull"
Cohesion: 0.17
Nodes (5): HeaderArtCard(), Appearance, HeaderArt, Art, HeaderArtTest

### Community 114 - "release-candidate.yml (модуль)"
Cohesion: 0.22
Nodes (9): with, cache-read-only, distribution, fetch-depth, java-version, name, path, ref (+1 more)

### Community 119 - "MerchantName"
Cohesion: 0.17
Nodes (10): MerchantName, Status, AMBIGUOUS, CONFIRM, DAMAGED, KNOWN, MISSING, RECOGNIZED (+2 more)

### Community 120 - "PriceIntel (модуль)"
Cohesion: 0.25
Nodes (8): Status, DOWN, FIRST_IN_STORE, NEW_PRODUCT, NO_PRICE, SAME, UNKNOWN_PRODUCT, UP

### Community 121 - "startOfDay"
Cohesion: 0.11
Nodes (20): BudgetState, RecurringEntity, range(), startOfDay(), Recurring, Suggestion, ZeniInsights, Insight (+12 more)

### Community 123 - "PreviewMode"
Cohesion: 0.40
Nodes (5): PreviewMode, HOME, LIST, LOCK, SPLASH

### Community 124 - "ManualPurchaseScreen"
Cohesion: 0.43
Nodes (7): BackHandlerCompat(), ItemRow(), ManualPurchaseScreen(), num(), Pick, plain(), valid()

### Community 125 - "ColorEditor"
Cohesion: 0.14
Nodes (16): Hsl, Hsv, argb(), autoGlyph(), backdropOf(), BasicHex(), color(), ColorEditor() (+8 more)

### Community 126 - ".onCreate"
Cohesion: 0.14
Nodes (5): MonetaTheme(), OnboardingScreen(), Tab, ZeniActivity, AuthenticationCallback

### Community 127 - "ScanScreen (модуль)"
Cohesion: 0.33
Nodes (6): RFilter, ALL, ARCHIVE, ERR, REVIEW, WORK

### Community 139 - "Outcome"
Cohesion: 0.50
Nodes (4): Outcome, AlreadySaved, Error, Saved

### Community 140 - "IconLibrary"
Cohesion: 0.29
Nodes (3): IconLibrary, Group, Item

### Community 142 - ".deltas"
Cohesion: 0.17
Nodes (10): Analytics, Delta, Merchant, Summary, DateRange, AnalyticsScreen(), Card(), Stat() (+2 more)

### Community 143 - "Basis"
Cohesion: 0.20
Nodes (10): Basis, GEMINI, GROUP, HISTORY, MANUAL, MERCHANT, NONE, RULE (+2 more)

### Community 145 - "AppearanceScreen"
Cohesion: 0.42
Nodes (7): AppearanceScreen(), Mini(), Preview(), Section(), Segmented(), ThemeCard(), Palette

### Community 147 - "SubMode"
Cohesion: 0.25
Nodes (6): SubMode, ASK, MERCHANT, NONE, RULES, TYPE

## Knowledge Gaps
- **162 isolated node(s):** `Auto`, `Picked`, `None`, `New`, `AlreadySaved` (+157 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 512 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **56 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `CategoryEntity` connect `OperationEntity` to `PushJournalTest.kt`, `База Room и журнал пушей`, `ScanScreen.kt`, `PrefsBackup`, `Daily`, `IconLook`, `Строки таблицы и счета`, `Обработка пушей`, `.deltas`, `money`, `TripEntity`, `.restore`, `SmartClassifier.kt`, `Pro-листы таблицы`, `.itemsToJson`, `Коллекция товаров`, `Доски (Boards)`, `Приёмка и сохранение чеков`, `BankTransferTest.kt`, `HomeScreen`, `KnRule`, `.resolve`, `OpConvert (модуль)`, `ContextClassificationTest (модуль)`, `MerchantRuleEntity`, `AppDb`, `ManualPurchase (модуль)`, `ThailandBankTest (модуль)`, `TravelReceiptTest (модуль)`, `SmartClassificationTest (модуль)`, `AccountMatch (модуль)`, `BankSafetyTest (модуль)`, `Purpose (модуль)`, `InsightsTest (модуль)`, `LogicTest.kt`, `Integrity (модуль)`, `assertfalse`, `applicationprovider`, `ProgressWrappedTest (модуль)`, `.cards`, `asserttrue`, `Theme (модуль)`, `SmartReview.kt`, `QuickInput (модуль)`, `DeleteConfirmTest (модуль)`, `FullRestoreTest.kt`, `GoogleTest`, `TravelStage3Test.kt`, `startOfDay`, `PushTest (модуль)`?**
  _High betweenness centrality (0.104) - this node is a cross-community bridge._
- **Are the 28 inferred relationships involving `OperationEntity` (e.g. with `.apply()` and `.r167_addItem_toBankLinkedReceipt_doesNotIncreaseCharge()`) actually correct?**
  _`OperationEntity` has 28 INFERRED edges - model-reasoned connections that need verification._
- **What connects `Auto`, `Picked`, `None` to the rest of the system?**
  _162 weakly-connected nodes found - possible missing edges._
- **Should `Синхронизация Google Sheets` be split into smaller, more focused modules?**
  _Cohesion score 0.050284031138228484 - nodes in this community are weakly interconnected._
- **Why does `AccountEntity` connect `AccountMatch (модуль)` to `OperationEntity`, `PushJournalTest.kt`, `База Room и журнал пушей`, `PrefsBackup`, `Импорт и аналитика`, `Строки таблицы и счета`, `Обработка пушей`, `money`, `TripEntity`, `.restore`, `Pro-листы таблицы`, `.itemsToJson`, `Доски (Boards)`, `Приёмка и сохранение чеков`, `BankTransferTest.kt`, `OpConvert (модуль)`, `ContextClassificationTest (модуль)`, `MerchantRuleEntity`, `CatIcon`, `AppDb`, `ManualPurchase (модуль)`, `ThailandBankTest (модуль)`, `TravelReceiptTest (модуль)`, `SmartClassificationTest (модуль)`, `PriceDiscountTest (модуль)`, `DesignPolishTest (модуль)`, `BankSafetyTest (модуль)`, `BankFxTest (модуль)`, `LogicTest.kt`, `Rates (модуль)`, `Integrity (модуль)`, `ReceiptSaver (модуль)`, `applicationprovider`, `ProgressWrappedTest (модуль)`, `AccountsV9Test.kt`, `DeleteConfirmTest (модуль)`, `FullRestoreTest.kt`, `PushLogScreen (модуль)`, `GoogleTest`, `TravelStage3Test.kt`?**
  _High betweenness centrality (0.098) - this node is a cross-community bridge._
- **Are the 31 inferred relationships involving `CategoryEntity` (e.g. with `.run()` and `pull()`) actually correct?**
  _`CategoryEntity` has 31 INFERRED edges - model-reasoned connections that need verification._
- **Should `OperationEntity` be split into smaller, more focused modules?**
  _Cohesion score 0.10884353741496598 - nodes in this community are weakly interconnected._