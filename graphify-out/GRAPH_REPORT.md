# Graph Report - notiflog  (2026-12-17)

## Corpus Check
- 197 files · ~267,496 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 31 file(s) not represented in the graph (top: .xml 22, (none) 2, .properties 2)

## Summary
- 3708 nodes · 11738 edges · 171 communities (106 shown, 65 thin omitted)
- Extraction: 93% EXTRACTED · 7% INFERRED · 0% AMBIGUOUS · INFERRED: 786 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `a9207865`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- SheetFormat
- Recurring
- Backdrop.kt
- AppIconScreen
- База Room и журнал пушей
- ReceiptStuckTest.kt
- DailyScreen
- ImportTest.kt
- QuickSaveTest
- Строки таблицы и счета
- Хранилище знаний
- Text
- .process
- OnboardingTest
- TripEntity
- SmartClassifier.kt
- GoogleSync.kt
- .cards
- Pro-листы таблицы
- AddScreen
- KnowledgeTest
- assertfalse
- Коллекция товаров
- GeminiCheck.kt
- Доски (Boards)
- PushJournalTest.kt
- SmartClassification171Test
- SavedReceipt
- Формат Pro-листов
- Приёмка и сохранение чеков
- PushListener.kt
- BackupSafety
- StatusEngine
- FullRestoreTest.kt
- KnRule
- Репозиторий знаний
- ScanScreen.kt
- .classify
- TripDetail
- .toTransfer
- ContextClassificationTest (модуль)
- StatusScreen (модуль)
- SetupWizard
- .add
- AppDb
- .of
- CatIcon
- BackdropTest
- ManualPurchase
- ThailandBankTest (модуль)
- Boards (модуль)
- .itemsFromJson
- TravelReceiptTest (модуль)
- .norm
- SmartClassificationTest.kt
- AccountMatch (модуль)
- ProductCardView
- ReceiptAi
- PriceIntel
- DesignPolishTest (модуль)
- BankSafetyTest (модуль)
- applicationprovider
- workmanagertestinithelper
- HomeScreen.kt
- RestoreIssues
- ThemesTest.kt
- BankTransferTest.kt
- GameBlockTest
- OperationEntity
- .rate
- Integrity (модуль)
- AnalyticsScreen
- Recurring.kt
- MerchantTypes
- Purpose
- IconStudioTest
- Setup
- ReceiptMath
- ci.yml (модуль)
- release.yml (модуль)
- release.yml (модуль)
- Progress (модуль)
- AppRoot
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
- ManualPurchaseScreen
- TxType
- ReceiptPlan.kt
- ZeniButton
- DailyTest
- assertnull
- IconStudio
- .dupDecisions_persistById_reofferAfterChange_survivesBackup
- PurposeDailyTest.kt
- GoogleScreen
- release-candidate.yml (модуль)
- rollback.yml (модуль)
- assertequals
- TravelStage3Test.kt
- KnowledgeBackup
- .load
- release-candidate.yml (модуль)
- Target
- PriceDiscountTest
- ManualPurchaseTest.kt
- Analysis (модуль)
- Status
- .apply
- .onCreate
- MonetaWidget.kt
- .start
- .observations
- BankFxTest
- ZeniActivity.kt
- ScanScreen (модуль)
- ReceiptDateTest.kt
- RecognitionLog
- PushLogScreen.kt
- PushStep
- IconStudio.kt
- ColorEditor
- money
- backdrop_slices.py
- PrefsBackup
- AppearanceScreen
- .resolve
- IconLibrary
- ReceiptItem
- SubMode
- Backdrop
- SmartClassification171Test.kt
- .restore
- IconLook
- Result
- .afterOpen
- NewTripDialog
- ReceiptDup
- TableVaultTest
- DeleteAccount.kt
- Contrast
- .clear
- Callback
- Basis
- ReceiptQueue.kt
- ConvertOpDialog
- Kind
- .build
- .color
- State
- groupVote
- Outcome
- ProposalStyle

## God Nodes (most connected - your core abstractions)
1. `MonetaDao` - 174 edges
2. `OperationEntity` - 133 edges
3. `CategoryEntity` - 125 edges
4. `AccountEntity` - 107 edges
5. `ReceiptEntity` - 89 edges
6. `ReceiptItem` - 76 edges
7. `money()` - 74 edges
8. `Text` - 62 edges
9. `MonetaApp` - 55 edges
10. `AppDb` - 55 edges

## Surprising Connections (you probably didn't know these)
- `AddScreen()` --calls--> `isExpression()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/AddScreen.kt → moneta/src/main/java/com/kurmashev/moneta/data/Logic.kt
- `ZeniButton()` --calls--> `Text`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/DesignSystem.kt → moneta/src/main/java/com/kurmashev/moneta/data/GeminiCheck.kt
- `ZeniFilterChip()` --calls--> `Text`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/DesignSystem.kt → moneta/src/main/java/com/kurmashev/moneta/data/GeminiCheck.kt
- `ZeniSecondaryButton()` --calls--> `Text`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/DesignSystem.kt → moneta/src/main/java/com/kurmashev/moneta/data/GeminiCheck.kt
- `OpRow()` --calls--> `Text`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/HomeScreen.kt → moneta/src/main/java/com/kurmashev/moneta/data/GeminiCheck.kt

## Import Cycles
- None detected.

## Communities (171 total, 65 thin omitted)

### Community 0 - "SheetFormat"
Cohesion: 0.19
Nodes (4): SheetFormat, Pal, SheetDef, SheetInfo

### Community 1 - "Recurring"
Cohesion: 0.35
Nodes (4): Recurring, Suggestion, DueRecurringBanner(), RecurringScreen()

### Community 2 - "Backdrop.kt"
Cohesion: 0.13
Nodes (7): backdrop(), BackdropAnchor, backdropList(), backdropRoot(), rememberSegs(), rootPage(), Segs

### Community 3 - "AppIconScreen"
Cohesion: 0.22
Nodes (10): AppIconImage(), AppIconScreen(), IconCard(), IconPreview(), PreviewMode, HOME, LIST, LOCK (+2 more)

### Community 4 - "База Room и журнал пушей"
Cohesion: 0.04
Nodes (5): MonetaDao, CatUsage, PushLinkEntity, PushLogEntity, shownStatus()

### Community 7 - "DailyScreen"
Cohesion: 0.24
Nodes (14): Progress, WrappedScreen(), AchievementCard(), achievementIcon(), DailyScreen(), dayWord(), GameSettingsCard(), ProgressScreen() (+6 more)

### Community 8 - "ImportTest.kt"
Cohesion: 0.08
Nodes (9): Export, ImpOp, ImportParser, ImportResult, ImpTransfer, ParsedImport, XlsxReader, ImportTest (+1 more)

### Community 9 - "QuickSaveTest"
Cohesion: 0.12
Nodes (8): QuickInput, Template, SaveSummary, Lines, SaveFeedback, Event, SaveSound, QuickSaveTest

### Community 10 - "Строки таблицы и счета"
Cohesion: 0.09
Nodes (7): pull(), push(), ReceiptTables, SheetRows, CatStats, GoogleTest, ReceiptsFromSheetTest

### Community 11 - "Хранилище знаний"
Cohesion: 0.08
Nodes (4): KnMerchantAlias, KnProductAlias, KnJson, KnowledgeDao

### Community 12 - "Text"
Cohesion: 0.08
Nodes (34): Text, fabVisible(), Haptic, Motion, pressable(), Z, ZC, ZeniAmount() (+26 more)

### Community 13 - ".process"
Cohesion: 0.11
Nodes (10): PushItemEntity, Parsed, PushProcessor, Reparsed, Trace, TripChoice, Auto, Picked (+2 more)

### Community 15 - "TripEntity"
Cohesion: 0.18
Nodes (9): TripEntity, TripStats, Summary, TripStatus, State, ACTIVE, FINISHED, PLANNED (+1 more)

### Community 16 - "SmartClassifier.kt"
Cohesion: 0.23
Nodes (18): classify(), compatible(), contextCategory(), d(), Hint, hintFor(), hints(), MerchantHint (+10 more)

### Community 17 - "GoogleSync.kt"
Cohesion: 0.12
Nodes (16): baseAmount(), create(), email(), ensureLayout(), ensureSpreadsheet(), info(), read(), Result (+8 more)

### Community 18 - ".cards"
Cohesion: 0.15
Nodes (11): Wrapped, Card, Period, Span, ALL, DAY, MONTH, QUARTER (+3 more)

### Community 20 - "Pro-листы таблицы"
Cohesion: 0.10
Nodes (11): Pro, Calc, Group, AVAILABLE, CRYPTO, DEBT, INVEST, OTHER (+3 more)

### Community 21 - "AddScreen"
Cohesion: 0.12
Nodes (23): fullName(), orderByUsage(), rootMap(), AddScreen(), BasicField(), CalculatorDialog(), CatCell(), CategoryPicker() (+15 more)

### Community 22 - "KnowledgeTest"
Cohesion: 0.11
Nodes (3): KnowledgeTest, Callback, Callback

### Community 24 - "Коллекция товаров"
Cohesion: 0.09
Nodes (14): KnProduct, ZeniCollection, Price, ProductCard, ProductRow, Stats, StoreCard, StoreCmp (+6 more)

### Community 25 - "GeminiCheck.kt"
Cohesion: 0.11
Nodes (17): ApiError, call(), classify(), Outcome, API_DISABLED, BAD_KEY, BILLING, EMPTY (+9 more)

### Community 26 - "Доски (Boards)"
Cohesion: 0.14
Nodes (7): Area, Board, Boards, Input, ChartSpec, NumFmt, Styled

### Community 28 - "SmartClassification171Test"
Cohesion: 0.25
Nodes (3): Doc, ItemMoney, SmartClassification171Test

### Community 29 - "SavedReceipt"
Cohesion: 0.10
Nodes (15): dayTitle(), ReceiptQueue, NetworkCallback, ReceiptWorker, plural(), Counter(), KeyDialog(), KeySetup() (+7 more)

### Community 33 - "BackupSafety"
Cohesion: 0.15
Nodes (5): BackupSafety, Counts, Head, Slot, BackupSafetyTest

### Community 34 - "StatusEngine"
Cohesion: 0.11
Nodes (19): StatusEngine, Check, Group, AI, APP, BANK, BASIC, CLOUD (+11 more)

### Community 36 - "KnRule"
Cohesion: 0.09
Nodes (22): KnLog, KnRule, KnTaxon, RuleScope, KnIntegrity, Counts, Issue, Level (+14 more)

### Community 38 - "ScanScreen.kt"
Cohesion: 0.07
Nodes (8): GoogleAuth, SyncWorker, MonetaApp, Prefs, chooseMath(), rekey(), Found, feeKey()

### Community 39 - ".classify"
Cohesion: 0.14
Nodes (3): Classifier, ClassifierTest, KindsTest

### Community 40 - "TripDetail"
Cohesion: 0.19
Nodes (14): tripDates(), TripRow(), TripSheet(), tripStateColor(), ActionRow(), ExclusionsDialog(), flagOf(), MiniStat() (+6 more)

### Community 41 - ".toTransfer"
Cohesion: 0.16
Nodes (4): OpConvert, Preview, TransferRouteEntity, OpConvertTest

### Community 43 - "StatusScreen (модуль)"
Cohesion: 0.15
Nodes (13): ago(), Group(), KnowledgeBlock(), Line(), Lvl, BAD, OK, WARN (+5 more)

### Community 44 - "SetupWizard"
Cohesion: 0.29
Nodes (17): applyBase(), Bullet(), CheckLine(), CurrencyStep(), fieldColors(), GeminiStep(), GoogleStep(), LookStep() (+9 more)

### Community 45 - ".add"
Cohesion: 0.08
Nodes (11): SecretStore, State, ENCRYPTED, NONE, PLAIN_FALLBACK, UNREADABLE, ReceiptImage, Added (+3 more)

### Community 46 - "AppDb"
Cohesion: 0.14
Nodes (11): AppDb, KnMerchant, Knowledge, Learning, Decision, ProductChoice, Report, MerchantIdentity (+3 more)

### Community 47 - ".of"
Cohesion: 0.31
Nodes (4): DeletePreview, Effect, Info, DeleteConfirmTest

### Community 48 - "CatIcon"
Cohesion: 0.14
Nodes (17): AccountKind, rememberBackdropAnchor(), isCustomIcon(), DeletedAccountsDialog(), restoreAccount(), CatIcon(), rememberTotal(), PreviewPlaces() (+9 more)

### Community 49 - "BackdropTest"
Cohesion: 0.20
Nodes (3): Bg, C, BackdropTest

### Community 50 - "ManualPurchase"
Cohesion: 0.26
Nodes (7): ManualPurchase, Line, Match, Plan, Result, Error, Saved

### Community 52 - "Boards (модуль)"
Cohesion: 0.12
Nodes (17): St, BOLD, CARD, CARD_LABEL, CARD_SUB, CARD_VALUE, HEAD, HEAD_R (+9 more)

### Community 53 - ".itemsFromJson"
Cohesion: 0.28
Nodes (4): ReceiptSaver, AddPlan, DeletePlan, RemovePlan

### Community 55 - ".norm"
Cohesion: 0.08
Nodes (18): KnStatus, KnText, Measures, MerchantMatcher, Match, Ambiguous, Known, New (+10 more)

### Community 57 - "AccountMatch (модуль)"
Cohesion: 0.16
Nodes (8): AccountMatch, Hit, PushRouting, Decision, Op, Review, Transfer, AuditTest

### Community 58 - "ProductCardView"
Cohesion: 0.29
Nodes (12): ColChip(), CollectionError(), CollectionScreen(), day(), deltaColor(), fmtQty(), Head(), KV() (+4 more)

### Community 59 - "ReceiptAi"
Cohesion: 0.13
Nodes (13): ReceiptAi, AiException, Fail, BAD_KEY, BAD_RESPONSE, MODEL, NETWORK, OVERLOADED (+5 more)

### Community 60 - "PriceIntel"
Cohesion: 0.16
Nodes (14): PriceIntel, Assortment, Check, Delta, Dir, DOWN, SAME, UP (+6 more)

### Community 61 - "DesignPolishTest (модуль)"
Cohesion: 0.17
Nodes (5): balanceSteps(), BalStep, GroupDigits, OffsetMapping, DesignPolishTest

### Community 64 - "workmanagertestinithelper"
Cohesion: 0.09
Nodes (5): AppIcons, Variant, AccountsV9Test, Callback, AppIconTest

### Community 65 - "HomeScreen.kt"
Cohesion: 0.05
Nodes (11): Cell(), Art, ArtIcon(), CustomIcon(), IconFiles, L, path(), WalletRedMint() (+3 more)

### Community 70 - "OperationEntity"
Cohesion: 0.07
Nodes (30): Content, Budgets, BudgetState, RateBook, AccountEntity, BudgetEntity, CategoryEntity, newId() (+22 more)

### Community 72 - "Integrity (модуль)"
Cohesion: 0.16
Nodes (8): Integrity, Issue, Level, ERROR, INFO, OK, WARN, Money

### Community 73 - "AnalyticsScreen"
Cohesion: 0.19
Nodes (9): Analytics, Delta, Merchant, Summary, DateRange, AnalyticsScreen(), Card(), Stat() (+1 more)

### Community 75 - "MerchantTypes"
Cohesion: 0.16
Nodes (13): MerchantTypes, Ctx, CLOTHING, COSMETICS, ELECTRONICS, FOOD_SERVICE, GROCERY, OTHER (+5 more)

### Community 78 - "Setup"
Cohesion: 0.14
Nodes (6): Setup, DayPart, DAY, EVENING, MORNING, NIGHT

### Community 79 - "ReceiptMath"
Cohesion: 0.16
Nodes (8): Currency, ReceiptMath, Check, Option, Status, AMBIGUOUS, MISMATCH, OK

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

### Community 84 - "AppRoot"
Cohesion: 0.13
Nodes (14): calc(), evalExpr(), BudgetBar(), BudgetCard(), budgetColor(), BudgetDialog(), BudgetsScreen(), ImportScreen() (+6 more)

### Community 88 - "release-candidate.yml (модуль)"
Cohesion: 0.13
Nodes (14): concurrency, cancel-in-progress, group, ref, jobs, name, on, workflow_dispatch (+6 more)

### Community 89 - "TripRules"
Cohesion: 0.18
Nodes (7): TripRules, Exclusions, Mode, AUTO, MANUAL, SMART, Suggestion

### Community 91 - "PeriodType"
Cohesion: 0.15
Nodes (15): Candle, Candles, PeriodType, DAY, MONTH, PERIOD, WEEK, YEAR (+7 more)

### Community 92 - "ci.yml (модуль)"
Cohesion: 0.14
Nodes (14): jobs, tests, if, name, run, uses, with, runs-on (+6 more)

### Community 94 - "rollback.yml (модуль)"
Cohesion: 0.15
Nodes (12): concurrency, cancel-in-progress, group, jobs, rollback, name, permissions, contents (+4 more)

### Community 95 - "rollback.yml (модуль)"
Cohesion: 0.15
Nodes (13): GH_TOKEN, TO, steps, env, if, name, run, uses (+5 more)

### Community 97 - "ManualPurchaseScreen"
Cohesion: 0.43
Nodes (7): BackHandlerCompat(), ItemRow(), ManualPurchaseScreen(), num(), Pick, plain(), valid()

### Community 98 - "TxType"
Cohesion: 0.13
Nodes (11): TxKind, CASHBACK, FEE, PLAIN, REFUND, WITHDRAWAL, TxType, EXPENSE (+3 more)

### Community 99 - "ReceiptPlan.kt"
Cohesion: 0.29
Nodes (8): build(), Line, mixedTrips(), Mode, CATEGORIES, ITEMS, ONE, plain()

### Community 100 - "ZeniButton"
Cohesion: 0.14
Nodes (21): ZeniButton(), ZeniSecondaryButton(), ZeniSheet(), MerchantCard(), MerchantField(), MerchantPick, MerchantPicker(), MerchantProfileSheet() (+13 more)

### Community 103 - "IconStudio"
Cohesion: 0.31
Nodes (3): StudioPrefs, IconStudio(), isCustom()

### Community 107 - "GoogleScreen"
Cohesion: 0.16
Nodes (5): Observer, GoogleScreen(), Info(), PreviewBlock(), hasPushAccess()

### Community 108 - "release-candidate.yml (модуль)"
Cohesion: 0.20
Nodes (10): GH_TOKEN, rc, environment, runs-on, steps, timeout-minutes, env, name (+2 more)

### Community 109 - "rollback.yml (модуль)"
Cohesion: 0.20
Nodes (10): default, description, type, dry_run, to, on, workflow_dispatch, description (+2 more)

### Community 111 - "TravelStage3Test.kt"
Cohesion: 0.20
Nodes (3): isoOfFlag(), zonesOf(), TravelStage3Test

### Community 112 - "KnowledgeBackup"
Cohesion: 0.33
Nodes (5): KnowledgeBackup, Check, Entry, Manifest, Report

### Community 114 - "release-candidate.yml (модуль)"
Cohesion: 0.22
Nodes (9): with, cache-read-only, distribution, fetch-depth, java-version, name, path, ref (+1 more)

### Community 115 - "Target"
Cohesion: 0.12
Nodes (16): Target, APPEARANCE, BANKS, BATTERY, CURRENCY, DEVICE_SECURITY, GEMINI, GOOGLE (+8 more)

### Community 119 - "Status"
Cohesion: 0.25
Nodes (8): Status, DOWN, FIRST_IN_STORE, NEW_PRODUCT, NO_PRICE, SAME, UNKNOWN_PRODUCT, UP

### Community 120 - ".apply"
Cohesion: 0.19
Nodes (3): Special, TagsToSubs, feeCategory()

### Community 121 - ".onCreate"
Cohesion: 0.15
Nodes (4): MonetaTheme(), Tab, ZeniActivity, AuthenticationCallback

### Community 125 - "BankFxTest"
Cohesion: 0.18
Nodes (3): Fx, Info, BankFxTest

### Community 127 - "ScanScreen (модуль)"
Cohesion: 0.33
Nodes (6): RFilter, ALL, ARCHIVE, ERR, REVIEW, WORK

### Community 134 - "PushLogScreen.kt"
Cohesion: 0.26
Nodes (8): PushStatus, Compare(), Field(), kindLabel(), LogRow(), PushLogCardScreen(), statusColor(), statusIcon()

### Community 139 - "ColorEditor"
Cohesion: 0.23
Nodes (9): Hsl, Hsv, BasicHex(), color(), ColorEditor(), Seg(), SliderRow(), Swatches() (+1 more)

### Community 140 - "money"
Cohesion: 0.08
Nodes (31): clean(), Currency, CustomPeriod, isExpression(), money(), moneyShort(), Privacy, range() (+23 more)

### Community 143 - "AppearanceScreen"
Cohesion: 0.27
Nodes (11): AppearanceScreen(), BackdropSection(), HeaderArtCard(), Mini(), Preview(), Section(), Segmented(), ThemeCard() (+3 more)

### Community 144 - ".resolve"
Cohesion: 0.09
Nodes (18): MerchantDirectory, Entry, Source, BANK, HISTORY, KNOWN, MerchantName, Status (+10 more)

### Community 145 - "IconLibrary"
Cohesion: 0.29
Nodes (3): IconLibrary, Group, Item

### Community 146 - "ReceiptItem"
Cohesion: 0.23
Nodes (6): ReceiptItem, Draft, save(), tripOfItem(), itemKey(), ReceiptTest

### Community 147 - "SubMode"
Cohesion: 0.25
Nodes (6): SubMode, ASK, MERCHANT, NONE, RULES, TYPE

### Community 148 - "Backdrop"
Cohesion: 0.26
Nodes (3): Backdrop, Cfg, Layout

### Community 150 - ".restore"
Cohesion: 0.10
Nodes (8): Backup, MerchantRuleEntity, SourceRuleEntity, Importer, OldLinks, RuleIssues, Issue, lastCategory()

### Community 151 - "IconLook"
Cohesion: 0.47
Nodes (9): IconLook, argb(), autoGlyph(), backdropOf(), effShape(), effStyle(), IconStyleSettings(), LookIcon() (+1 more)

### Community 152 - "Result"
Cohesion: 0.18
Nodes (11): CategoryStatus, CONFIRM, KNOWN, PROPOSED, ProductStatus, AMBIGUOUS, KNOWN, NEW (+3 more)

### Community 153 - ".afterOpen"
Cohesion: 0.17
Nodes (4): ControlTotals, MigrationGuard, Gen, Report

### Community 154 - "NewTripDialog"
Cohesion: 0.31
Nodes (4): Country, NewTripDialog(), pickDay(), TripDatesDialog()

### Community 155 - "ReceiptDup"
Cohesion: 0.31
Nodes (6): ReceiptDup, Level, LIKELY, POSSIBLE, Match, Pair2

### Community 157 - "DeleteAccount.kt"
Cohesion: 0.36
Nodes (4): Choice(), DeleteAccountFlow(), SwipeToConfirm(), Warn()

### Community 159 - ".clear"
Cohesion: 0.13
Nodes (17): Daily, Cell, Day, Line, Mode, ACTIVITY, INCOME, OPS (+9 more)

### Community 161 - "Basis"
Cohesion: 0.20
Nodes (10): Basis, GEMINI, GROUP, HISTORY, MANUAL, MERCHANT, NONE, RULE (+2 more)

### Community 163 - "ConvertOpDialog"
Cohesion: 0.44
Nodes (8): CategoryChips(), ConvertLink(), ConvertOpDialog(), ConvertTransferDialog(), Frame(), PreviewBlock(), rateLine(), ZeniFilterChip()

### Community 164 - "Kind"
Cohesion: 0.25
Nodes (8): Kind, AVG_PURCHASE, BUDGET, CATEGORY_CHANGE, CATEGORY_SHARE, PRICE_CHANGE, RECURRING, WEEKDAY

### Community 167 - "State"
Cohesion: 0.40
Nodes (5): State, EMPTY, FUTURE, NO_SPEND, RECORDED

### Community 168 - "groupVote"
Cohesion: 0.60
Nodes (5): GroupVote, groupVote(), Agree, Conflict, None

### Community 169 - "Outcome"
Cohesion: 0.50
Nodes (4): Outcome, AlreadySaved, Error, Saved

## Knowledge Gaps
- **205 isolated node(s):** `OK`, `EMPTY`, `BAD_KEY`, `NO_INTERNET`, `REGION` (+200 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 574 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **65 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `CategoryEntity` connect `OperationEntity` to `База Room и журнал пушей`, `AddScreen.kt`, `QuickSaveTest`, `Строки таблицы и счета`, `Text`, `.process`, `money`, `SmartClassifier.kt`, `.resolve`, `.cards`, `Pro-листы таблицы`, `AddScreen`, `.restore`, `assertfalse`, `Result`, `Коллекция товаров`, `Доски (Boards)`, `PushJournalTest.kt`, `.clear`, `Приёмка и сохранение чеков`, `ConvertOpDialog`, `KnRule`, `.build`, `FullRestoreTest.kt`, `groupVote`, `.toTransfer`, `ContextClassificationTest (модуль)`, `TripDetail`, `AppDb`, `.of`, `ThailandBankTest (модуль)`, `TravelReceiptTest (модуль)`, `SmartClassificationTest.kt`, `BankSafetyTest (модуль)`, `applicationprovider`, `BankTransferTest.kt`, `GameBlockTest`, `AnalyticsScreen`, `Purpose`, `Block5Test`, `TripRules`, `TxType`, `ZeniButton`, `DailyTest`, `PurposeDailyTest.kt`, `assertequals`, `TravelStage3Test.kt`, `ManualPurchaseTest.kt`, `.apply`?**
  _High betweenness centrality (0.100) - this node is a cross-community bridge._
- **Are the 28 inferred relationships involving `OperationEntity` (e.g. with `.apply()` and `.r167_addItem_toBankLinkedReceipt_doesNotIncreaseCharge()`) actually correct?**
  _`OperationEntity` has 28 INFERRED edges - model-reasoned connections that need verification._
- **What connects `OK`, `EMPTY`, `BAD_KEY` to the rest of the system?**
  _205 weakly-connected nodes found - possible missing edges._
- **Should `Backdrop.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.1282051282051282 - nodes in this community are weakly interconnected._
- **Why does `AccountEntity` connect `OperationEntity` to `База Room и журнал пушей`, `PushLogScreen.kt`, `Строки таблицы и счета`, `money`, `.process`, `ReceiptItem`, `Pro-листы таблицы`, `.restore`, `NewTripDialog`, `Доски (Boards)`, `PushJournalTest.kt`, `DeleteAccount.kt`, `Приёмка и сохранение чеков`, `ConvertOpDialog`, `.toTransfer`, `ContextClassificationTest (модуль)`, `AppDb`, `.of`, `CatIcon`, `ManualPurchase`, `ThailandBankTest (модуль)`, `TravelReceiptTest (модуль)`, `SmartClassificationTest.kt`, `AccountMatch (модуль)`, `DesignPolishTest (модуль)`, `BankSafetyTest (модуль)`, `applicationprovider`, `BankTransferTest.kt`, `GameBlockTest`, `Block5Test`, `TripRules`, `TravelStage3Test.kt`, `PriceDiscountTest`, `ManualPurchaseTest.kt`, `BankFxTest`?**
  _High betweenness centrality (0.063) - this node is a cross-community bridge._
- **Are the 31 inferred relationships involving `CategoryEntity` (e.g. with `.run()` and `pull()`) actually correct?**
  _`CategoryEntity` has 31 INFERRED edges - model-reasoned connections that need verification._
- **Should `База Room и журнал пушей` be split into smaller, more focused modules?**
  _Cohesion score 0.04160524160524161 - nodes in this community are weakly interconnected._