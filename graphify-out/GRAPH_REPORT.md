# Graph Report - notiflog  (2026-12-28)

## Corpus Check
- 203 files · ~277,365 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 31 file(s) not represented in the graph (top: .xml 22, (none) 2, .properties 2)

## Summary
- 3879 nodes · 12267 edges · 172 communities (116 shown, 56 thin omitted)
- Extraction: 93% EXTRACTED · 7% INFERRED · 0% AMBIGUOUS · INFERRED: 868 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `a8c4b19b`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- SheetFormat
- PushLogScreen.kt
- Backdrop.kt
- .restore
- База Room и журнал пушей
- ReceiptStuckTest.kt
- .clear
- ImportTest.kt
- assertequals
- Строки таблицы и счета
- Хранилище знаний
- DesignSystem.kt
- .process
- AccountsV9Test.kt
- TripDetail
- CategoryEntity
- KnowledgeTest
- AddScreen
- HomeScreen.kt
- .overview
- SavedReceipt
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
- LogicTest.kt
- BackupSafety
- StatusScreen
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
- MerchantName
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
- CollectionScreen
- SmartClassification171Test.kt
- PriceIntel
- DesignPolishTest (модуль)
- BankSafetyTest (модуль)
- TripRules
- applicationprovider
- ProposalStyle
- .clear
- ThemesTest.kt
- KnTaxon
- GameBlockTest
- TripEntity
- TransferEntity
- Integrity (модуль)
- ReceiptQueue.kt
- MerchantTypes
- .itemsFromJson
- Target
- MerchantName
- Purpose
- ci.yml (модуль)
- release.yml (модуль)
- release.yml (модуль)
- Progress (модуль)
- .clear
- GoogleAuth.kt
- Block5Test
- release-candidate.yml (модуль)
- FullRestoreTest.kt
- ColorEditor
- ci.yml (модуль)
- KeepAliveService.kt
- rollback.yml (модуль)
- rollback.yml (модуль)
- IconStudio.kt
- ManualPurchaseScreen
- TxType
- MerchantPicker
- IconLibrary
- assertnull
- assertnull
- IconStudio
- ReceiptEntity
- IconLook
- MerchantPicker
- release-candidate.yml (модуль)
- rollback.yml (модуль)
- assertequals
- DailyTest
- .cards
- assertnotnull
- release-candidate.yml (модуль)
- .resolve
- TripPicker.kt
- .restore
- Analysis
- Test
- .apply
- TravelStage3Test.kt
- .render
- startOfDay
- ManualPurchaseScreen
- BankFxTest
- CandlesScreen.kt
- ScanScreen (модуль)
- ReceiptDateTest.kt
- ReceiptQueue
- RepeatScreenTest.kt
- .onCreate
- jsonobject
- ZeniScreens.kt
- .restore
- money
- State
- OffsetMapping
- PrefsBackup
- MerchantSelectorTest
- RepeatOperationTest
- ReceiptItem
- SubMode
- Backdrop
- TransferEntity
- PurposeDailyTest.kt
- Contrast
- WrappedPeriodsTest
- NewTripDialog
- Lvl
- money
- State
- .build
- Daily
- CategoryDialog
- DeleteAccountFlow
- .k
- groupVote
- CategoryStatus
- healthLines
- ProductStatus
- IconFiles
- Dir
- Source

## God Nodes (most connected - your core abstractions)
1. `MonetaDao` - 174 edges
2. `OperationEntity` - 140 edges
3. `CategoryEntity` - 130 edges
4. `AccountEntity` - 112 edges
5. `Text` - 105 edges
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
- `CollectionError()` --calls--> `ZeniTop()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/CollectionScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/ZeniScreens.kt
- `CollectionList()` --calls--> `ZeniTop()`  [INFERRED]
  moneta/src/main/java/com/kurmashev/moneta/ui/CollectionScreen.kt → moneta/src/main/java/com/kurmashev/moneta/ui/ZeniScreens.kt

## Import Cycles
- None detected.

## Communities (172 total, 56 thin omitted)

### Community 0 - "SheetFormat"
Cohesion: 0.19
Nodes (4): SheetFormat, Pal, SheetDef, SheetInfo

### Community 1 - "PushLogScreen.kt"
Cohesion: 0.32
Nodes (8): PushStatus, Compare(), Field(), kindLabel(), LogRow(), PushLogCardScreen(), statusColor(), statusIcon()

### Community 2 - "Backdrop.kt"
Cohesion: 0.12
Nodes (7): backdrop(), BackdropAnchor, backdropList(), backdropRoot(), rememberSegs(), rootPage(), Segs

### Community 3 - ".restore"
Cohesion: 0.15
Nodes (9): AppIconImage(), IconCard(), IconPreview(), PreviewMode, HOME, LIST, LOCK, SPLASH (+1 more)

### Community 6 - "ReceiptStuckTest.kt"
Cohesion: 0.15
Nodes (22): CategoryScreen(), SortToggle(), agoShort(), CategoryRow(), CatSlice, CurrencyChips(), DateBox(), DistributionBar() (+14 more)

### Community 7 - ".clear"
Cohesion: 0.13
Nodes (13): ReceiptAi, AiException, Fail, BAD_KEY, BAD_RESPONSE, MODEL, NETWORK, OVERLOADED (+5 more)

### Community 8 - "ImportTest.kt"
Cohesion: 0.08
Nodes (9): Export, ImpOp, ImportParser, ImportResult, ImpTransfer, ParsedImport, XlsxReader, ImportTest (+1 more)

### Community 10 - "Строки таблицы и счета"
Cohesion: 0.11
Nodes (4): SheetRows, CatStats, TripSheet, GoogleTest

### Community 12 - "DesignSystem.kt"
Cohesion: 0.09
Nodes (29): clean(), fabVisible(), Motion, pressable(), Z, ZC, ZeniAmount(), ZeniButton() (+21 more)

### Community 13 - ".process"
Cohesion: 0.08
Nodes (13): OpType, PushItemEntity, Source, Parsed, PushProcessor, Reparsed, Trace, TripChoice (+5 more)

### Community 14 - "AccountsV9Test.kt"
Cohesion: 0.10
Nodes (9): StatusEngine, Check, Inputs, Summary, leftText(), integrityResult(), SectionCard(), sectionIcon() (+1 more)

### Community 15 - "TripDetail"
Cohesion: 0.19
Nodes (14): tripDates(), TripRow(), TripSheet(), tripStateColor(), ActionRow(), ExclusionsDialog(), flagOf(), MiniStat() (+6 more)

### Community 16 - "CategoryEntity"
Cohesion: 0.19
Nodes (21): classify(), compatible(), contextCategory(), d(), Hint, hintFor(), hints(), MerchantHint (+13 more)

### Community 17 - "KnowledgeTest"
Cohesion: 0.11
Nodes (3): KnowledgeTest, Callback, Callback

### Community 18 - "AddScreen"
Cohesion: 0.11
Nodes (22): evalExpr(), QuickInput, Repeat, Template, AddScreen(), CalculatorDialog(), CatCell(), CategoryPicker() (+14 more)

### Community 20 - ".overview"
Cohesion: 0.13
Nodes (4): Budgets, Pro, Calc, ProSheetsTest

### Community 21 - "SavedReceipt"
Cohesion: 0.12
Nodes (21): DupDecisions, dayTitle(), fullName(), BasicField(), Chip(), plural(), OperationsScreen(), PushLogScreen() (+13 more)

### Community 22 - "KnowledgeTest"
Cohesion: 0.13
Nodes (16): baseAmount(), create(), email(), ensureLayout(), ensureSpreadsheet(), info(), read(), Result (+8 more)

### Community 24 - "Коллекция товаров"
Cohesion: 0.18
Nodes (11): KnProduct, ZeniCollection, Price, ProductCard, ProductRow, Stats, StoreCard, StoreCmp (+3 more)

### Community 25 - "ProductSplitTest.kt"
Cohesion: 0.09
Nodes (20): ApiError, call(), classify(), Outcome, API_DISABLED, BAD_KEY, BILLING, EMPTY (+12 more)

### Community 26 - "Доски (Boards)"
Cohesion: 0.14
Nodes (7): Area, Board, Boards, Input, ChartSpec, NumFmt, Styled

### Community 27 - ".handle"
Cohesion: 0.06
Nodes (8): ControlTotals, MigrationGuard, Gen, Report, rateText(), BankTransferTest, PushJournalTest, Callback

### Community 28 - ".afterSave"
Cohesion: 0.11
Nodes (14): KnText, Measures, MerchantMatcher, Match, Ambiguous, Known, New, Query (+6 more)

### Community 29 - "ReceiptQueue"
Cohesion: 0.08
Nodes (11): SecretStore, State, ENCRYPTED, NONE, PLAIN_FALLBACK, UNREADABLE, Observer, Prefs (+3 more)

### Community 32 - "LogicTest.kt"
Cohesion: 0.07
Nodes (25): Retention, Candle, Candles, RateBook, calc(), PeriodType, DAY, MONTH (+17 more)

### Community 33 - "BackupSafety"
Cohesion: 0.15
Nodes (6): BackupSafety, Counts, Head, Slot, Found, BackupSafetyTest

### Community 34 - "StatusScreen"
Cohesion: 0.11
Nodes (19): Group, AI, APP, BACKUP, BANK, DATA, GOOGLE, KNOWLEDGE (+11 more)

### Community 35 - "GameOverlay.kt"
Cohesion: 0.07
Nodes (3): Banner, GameQueue, feeKey()

### Community 36 - "KnRule"
Cohesion: 0.10
Nodes (23): KnLog, KnMerchantAlias, KnProductAlias, KnRule, RuleScope, KnIntegrity, Counts, Issue (+15 more)

### Community 38 - "AppRoot"
Cohesion: 0.14
Nodes (14): AppIconScreen(), Haptic, ZeniSegmented(), Confetti(), GameOverlay(), GameWatcher(), InsightsScreen(), SaveBanner() (+6 more)

### Community 40 - "AppRoot"
Cohesion: 0.17
Nodes (24): Text, Progress, banner(), WrappedScreen(), AchievementCard(), achievementIcon(), AchievementsBlock(), CalChip() (+16 more)

### Community 41 - "PushLogEntity"
Cohesion: 0.13
Nodes (7): OpConvert, Preview, PushLinkEntity, PushLogEntity, TransferRouteEntity, shownStatus(), OpConvertTest

### Community 43 - "UpdateUi.kt"
Cohesion: 0.26
Nodes (4): UpdateDialog(), UpdateState, Release, Updater

### Community 44 - "MerchantPicker"
Cohesion: 0.22
Nodes (18): Seed, applyBase(), Bullet(), CheckLine(), CurrencyStep(), fieldColors(), GeminiStep(), GoogleStep() (+10 more)

### Community 45 - "MerchantName"
Cohesion: 0.15
Nodes (11): MerchantName, Status, AMBIGUOUS, CONFIRM, DAMAGED, KNOWN, MISSING, RECOGNIZED (+3 more)

### Community 46 - "ScanScreen.kt"
Cohesion: 0.14
Nodes (5): GoogleScreen(), Info(), PreviewBlock(), chooseMath(), rekey()

### Community 47 - "OperationEntity"
Cohesion: 0.17
Nodes (3): ColChip(), CollectionList(), CollectionScreenTest

### Community 48 - "CatIcon"
Cohesion: 0.13
Nodes (16): AccountKind, rememberBackdropAnchor(), isCustomIcon(), DeletedAccountsDialog(), restoreAccount(), CatIcon(), AccountDialog(), AccountGroups (+8 more)

### Community 49 - "MerchantName"
Cohesion: 0.20
Nodes (3): Bg, C, BackdropTest

### Community 50 - "ManualPurchase"
Cohesion: 0.12
Nodes (10): newId(), Preview, ManualPurchase, Line, Match, Plan, Result, Error (+2 more)

### Community 52 - "Boards (модуль)"
Cohesion: 0.12
Nodes (17): St, BOLD, CARD, CARD_LABEL, CARD_SUB, CARD_VALUE, HEAD, HEAD_R (+9 more)

### Community 53 - "TripScreen.kt"
Cohesion: 0.16
Nodes (9): OperationEntity, ReceiptSaver, AddPlan, DeletePlan, Outcome, AlreadySaved, Error, Saved (+1 more)

### Community 55 - ".norm"
Cohesion: 0.23
Nodes (4): KnStatus, ProductSplit, Result, ProductSplitTest

### Community 57 - ".decide"
Cohesion: 0.14
Nodes (9): AccountEntity, AccountMatch, Hit, PushRouting, Decision, Op, Review, Transfer (+1 more)

### Community 58 - "CollectionScreen"
Cohesion: 0.48
Nodes (6): CollectionError(), CollectionScreen(), Head(), KV(), loadCollection(), StoreCardView()

### Community 59 - "SmartClassification171Test.kt"
Cohesion: 0.07
Nodes (13): Currency, ReceiptMath, Check, Doc, ItemMoney, Option, Status, AMBIGUOUS (+5 more)

### Community 60 - "PriceIntel"
Cohesion: 0.20
Nodes (12): PriceIntel, Assortment, Check, Delta, Obs, Price, day(), deltaColor() (+4 more)

### Community 61 - "DesignPolishTest (модуль)"
Cohesion: 0.31
Nodes (3): balanceSteps(), BalStep, DesignPolishTest

### Community 63 - "TripRules"
Cohesion: 0.18
Nodes (7): TripRules, Exclusions, Mode, AUTO, MANUAL, SMART, Suggestion

### Community 64 - "applicationprovider"
Cohesion: 0.06
Nodes (10): GameFx, Ev, Ach, Batch, Level, Rank, AccountsV9Test, Callback (+2 more)

### Community 67 - "ThemesTest.kt"
Cohesion: 0.18
Nodes (3): Appearance, themeIdOf(), ThemesTest

### Community 68 - "KnTaxon"
Cohesion: 0.23
Nodes (6): KnTaxon, Taxonomy, AddResult, Added, Duplicate, Invalid

### Community 70 - "TripEntity"
Cohesion: 0.20
Nodes (7): Country, TripEntity, TripTables, NewTripDialog(), pickDay(), TripDatesDialog(), tripDays()

### Community 71 - "TransferEntity"
Cohesion: 0.10
Nodes (9): BaseCurrency, BudgetEntity, RateEntity, RecurringEntity, TransferEntity, balances(), budgetMonths(), Rates (+1 more)

### Community 72 - "Integrity (модуль)"
Cohesion: 0.17
Nodes (8): Integrity, Issue, Level, ERROR, INFO, OK, WARN, Money

### Community 74 - "ReceiptQueue.kt"
Cohesion: 0.22
Nodes (5): Recurring, Suggestion, DueRecurringBanner(), RecurringDialog(), RecurringScreen()

### Community 75 - "MerchantTypes"
Cohesion: 0.17
Nodes (12): MerchantTypes, Ctx, CLOTHING, COSMETICS, ELECTRONICS, FOOD_SERVICE, GROCERY, OTHER (+4 more)

### Community 77 - "Target"
Cohesion: 0.10
Nodes (20): Target, APPEARANCE, BANKS, BATTERY, CURRENCY, DEVICE_SECURITY, GEMINI, GEMINI_RECHECK (+12 more)

### Community 78 - "MerchantName"
Cohesion: 0.08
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
Cohesion: 0.11
Nodes (23): Achievement, historyOps(), HistoryReport, ladder(), LadderDef, Level, level(), Log (+15 more)

### Community 84 - ".clear"
Cohesion: 0.24
Nodes (5): TripStatus, State, ACTIVE, FINISHED, PLANNED

### Community 86 - "Block5Test"
Cohesion: 0.21
Nodes (3): TripStats, Summary, Block5Test

### Community 88 - "release-candidate.yml (модуль)"
Cohesion: 0.13
Nodes (14): concurrency, cancel-in-progress, group, ref, jobs, name, on, workflow_dispatch (+6 more)

### Community 91 - "ColorEditor"
Cohesion: 0.21
Nodes (6): Hsl, Hsv, color(), ColorEditor(), Swatches(), Wheel()

### Community 92 - "ci.yml (модуль)"
Cohesion: 0.14
Nodes (14): jobs, tests, if, name, run, uses, with, runs-on (+6 more)

### Community 94 - "rollback.yml (модуль)"
Cohesion: 0.15
Nodes (12): concurrency, cancel-in-progress, group, jobs, rollback, name, permissions, contents (+4 more)

### Community 95 - "rollback.yml (модуль)"
Cohesion: 0.15
Nodes (13): GH_TOKEN, TO, steps, env, if, name, run, uses (+5 more)

### Community 96 - "IconStudio.kt"
Cohesion: 0.11
Nodes (12): argb(), autoGlyph(), backdropOf(), BasicHex(), effShape(), effStyle(), IconStyleSettings(), LookIcon() (+4 more)

### Community 98 - "TxType"
Cohesion: 0.11
Nodes (11): Classifier, TxKind, CASHBACK, FEE, PLAIN, REFUND, WITHDRAWAL, TxType (+3 more)

### Community 99 - "MerchantPicker"
Cohesion: 0.26
Nodes (9): MerchantDirectory, Entry, Source, BANK, HISTORY, KNOWN, MerchantPick, MerchantPicker() (+1 more)

### Community 100 - "IconLibrary"
Cohesion: 0.29
Nodes (3): IconLibrary, Group, Item

### Community 101 - "assertnull"
Cohesion: 0.27
Nodes (9): AppearanceScreen(), BackdropSection(), Mini(), Preview(), Section(), Segmented(), ThemeCard(), SaveSound (+1 more)

### Community 103 - "IconStudio"
Cohesion: 0.32
Nodes (4): StudioPrefs, IconStudio(), isCustom(), readableColor()

### Community 105 - "ReceiptEntity"
Cohesion: 0.19
Nodes (9): ReceiptEntity, ReceiptStatus, Input, ReceiptDup, Level, LIKELY, POSSIBLE, Match (+1 more)

### Community 108 - "release-candidate.yml (модуль)"
Cohesion: 0.20
Nodes (10): GH_TOKEN, rc, environment, runs-on, steps, timeout-minutes, env, name (+2 more)

### Community 109 - "rollback.yml (модуль)"
Cohesion: 0.20
Nodes (10): default, description, type, dry_run, to, on, workflow_dispatch, description (+2 more)

### Community 110 - "assertequals"
Cohesion: 0.25
Nodes (8): Group, AVAILABLE, CRYPTO, DEBT, INVEST, OTHER, SAVINGS, UNKNOWN

### Community 112 - ".cards"
Cohesion: 0.14
Nodes (12): Wrapped, Card, Period, Span, ALL, DAY, MONTH, QUARTER (+4 more)

### Community 113 - "assertnotnull"
Cohesion: 0.15
Nodes (4): HeaderArtCard(), HeaderArt, Art, HeaderArtTest

### Community 114 - "release-candidate.yml (модуль)"
Cohesion: 0.22
Nodes (9): with, cache-read-only, distribution, fetch-depth, java-version, name, path, ref (+1 more)

### Community 115 - ".resolve"
Cohesion: 0.26
Nodes (5): MerchantIdentity, Candidate, Resolution, ReceiptMerchant, ReceiptMerchantChange

### Community 117 - ".restore"
Cohesion: 0.07
Nodes (11): AppDb, Backup, Content, MerchantRuleEntity, SourceRuleEntity, Importer, OldLinks, RuleIssues (+3 more)

### Community 119 - "Test"
Cohesion: 0.25
Nodes (8): Status, DOWN, FIRST_IN_STORE, NEW_PRODUCT, NO_PRICE, SAME, UNKNOWN_PRODUCT, UP

### Community 120 - ".apply"
Cohesion: 0.15
Nodes (6): CategoryEntity, Special, TagsToSubs, pull(), push(), feeCategory()

### Community 121 - "TravelStage3Test.kt"
Cohesion: 0.20
Nodes (3): isoOfFlag(), zonesOf(), TravelStage3Test

### Community 122 - ".render"
Cohesion: 0.05
Nodes (6): RecurringWorker, SyncWorker, MonetaApp, KeepAliveService, PushListener, MonetaWidget

### Community 123 - "startOfDay"
Cohesion: 0.07
Nodes (30): Analytics, Delta, Merchant, Summary, BudgetState, Currency, CustomPeriod, DateRange (+22 more)

### Community 125 - "BankFxTest"
Cohesion: 0.17
Nodes (3): Fx, Info, BankFxTest

### Community 126 - "CandlesScreen.kt"
Cohesion: 0.07
Nodes (7): SparkMode, Art, ArtIcon(), CustomIcon(), L, path(), WalletRedMint()

### Community 127 - "ScanScreen (модуль)"
Cohesion: 0.33
Nodes (6): RFilter, ALL, ARCHIVE, ERR, REVIEW, WORK

### Community 129 - "ReceiptQueue"
Cohesion: 0.06
Nodes (10): ReceiptImage, ReceiptQueue, Added, Duplicate, Ok, Similar, NetworkCallback, ReceiptSweepWorker (+2 more)

### Community 134 - ".onCreate"
Cohesion: 0.12
Nodes (4): MonetaTheme(), Tab, ZeniActivity, AuthenticationCallback

### Community 137 - "jsonobject"
Cohesion: 0.31
Nodes (3): hasPushAccess(), PushStep(), StatusCenter

### Community 138 - "ZeniScreens.kt"
Cohesion: 0.43
Nodes (7): BackHandlerCompat(), ItemRow(), ManualPurchaseScreen(), num(), Pick, plain(), valid()

### Community 139 - ".restore"
Cohesion: 0.15
Nodes (6): KnJson, KnowledgeBackup, Check, Entry, Manifest, Report

### Community 140 - "money"
Cohesion: 0.36
Nodes (4): DeletePreview, Effect, Info, DeleteConfirmTest

### Community 146 - "ReceiptItem"
Cohesion: 0.13
Nodes (14): ReceiptItem, build(), Line, mixedTrips(), Mode, CATEGORIES, ITEMS, ONE (+6 more)

### Community 147 - "SubMode"
Cohesion: 0.25
Nodes (6): SubMode, ASK, MERCHANT, NONE, RULES, TYPE

### Community 148 - "Backdrop"
Cohesion: 0.36
Nodes (3): Backdrop, Cfg, Layout

### Community 150 - "TransferEntity"
Cohesion: 0.20
Nodes (10): Basis, GEMINI, GROUP, HISTORY, MANUAL, MERCHANT, NONE, RULE (+2 more)

### Community 155 - "Lvl"
Cohesion: 0.40
Nodes (5): Lvl, BAD, INFO, OK, WARN

### Community 156 - "money"
Cohesion: 0.11
Nodes (25): money(), moneyRaw(), moneyShort(), signedMoney(), symbol(), AccountScreen(), BalanceSpark(), dayLabel() (+17 more)

### Community 157 - "State"
Cohesion: 0.18
Nodes (11): State, CHECKING, ERROR, INFO, N_A, NOT_CHECKED, NOT_SET, OFF (+3 more)

### Community 158 - ".build"
Cohesion: 0.27
Nodes (4): SaveSummary, Lines, SaveFeedback, Event

### Community 159 - "Daily"
Cohesion: 0.12
Nodes (15): Daily, Cell, Day, Line, Mode, ACTIVITY, INCOME, OPS (+7 more)

### Community 160 - "CategoryDialog"
Cohesion: 0.28
Nodes (7): CategoriesScreen(), CategoryDialog(), CatLine(), EditReq, plural(), toColor(), icon()

### Community 162 - "DeleteAccountFlow"
Cohesion: 0.53
Nodes (4): Choice(), DeleteAccountFlow(), SwipeToConfirm(), Warn()

### Community 164 - "groupVote"
Cohesion: 0.60
Nodes (5): GroupVote, groupVote(), Agree, Conflict, None

### Community 165 - "CategoryStatus"
Cohesion: 0.50
Nodes (4): CategoryStatus, CONFIRM, KNOWN, PROPOSED

### Community 166 - "healthLines"
Cohesion: 0.24
Nodes (7): healthLines(), ReadinessRing(), ringColor(), ru(), shortName(), StatusCheckRow(), statusSubtitle()

### Community 167 - "ProductStatus"
Cohesion: 0.50
Nodes (4): ProductStatus, AMBIGUOUS, KNOWN, NEW

### Community 169 - "Dir"
Cohesion: 0.50
Nodes (4): Dir, DOWN, SAME, UP

### Community 170 - "Source"
Cohesion: 0.67
Nodes (3): Source, MANUAL, RECEIPT

## Knowledge Gaps
- **224 isolated node(s):** `COMMON`, `RARE`, `EPIC`, `LEGENDARY`, `MYTHIC` (+219 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 613 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **56 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `CategoryEntity` connect `.apply` to `RepeatScreenTest.kt`, `База Room и журнал пушей`, `ScanScreen.kt`, `ReceiptStuckTest.kt`, `assertequals`, `Строки таблицы и счета`, `money`, `.process`, `DesignSystem.kt`, `TripDetail`, `CategoryEntity`, `MerchantSelectorTest`, `AddScreen`, `RepeatOperationTest`, `.overview`, `SavedReceipt`, `assertfalse`, `Коллекция товаров`, `PurposeDailyTest.kt`, `Доски (Boards)`, `.handle`, `money`, `WrappedPeriodsTest`, `.build`, `Daily`, `CategoryDialog`, `Приёмка и сохранение чеков`, `LogicTest.kt`, `KnRule`, `groupVote`, `PushLogEntity`, `ContextClassificationTest (модуль)`, `ManualPurchase`, `ThailandBankTest (модуль)`, `TripScreen.kt`, `TravelReceiptTest (модуль)`, `KnTaxon`, `.decide`, `BankSafetyTest (модуль)`, `TripRules`, `applicationprovider`, `GameBlockTest`, `TripEntity`, `TransferEntity`, `Integrity (модуль)`, `.itemsFromJson`, `Purpose`, `Block5Test`, `FullRestoreTest.kt`, `ManualPurchaseScreen`, `ReceiptEntity`, `DailyTest`, `.cards`, `.resolve`, `.restore`, `TravelStage3Test.kt`, `startOfDay`?**
  _High betweenness centrality (0.103) - this node is a cross-community bridge._
- **Are the 31 inferred relationships involving `OperationEntity` (e.g. with `.apply()` and `AddScreen()`) actually correct?**
  _`OperationEntity` has 31 INFERRED edges - model-reasoned connections that need verification._
- **What connects `COMMON`, `RARE`, `EPIC` to the rest of the system?**
  _224 weakly-connected nodes found - possible missing edges._
- **Should `Backdrop.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.12169312169312169 - nodes in this community are weakly interconnected._
- **Why does `AccountEntity` connect `.decide` to `PushLogScreen.kt`, `RepeatScreenTest.kt`, `База Room и журнал пушей`, `Строки таблицы и счета`, `money`, `.process`, `RepeatOperationTest`, `AddScreen`, `ReceiptItem`, `.overview`, `Доски (Boards)`, `.handle`, `money`, `Приёмка и сохранение чеков`, `LogicTest.kt`, `DeleteAccountFlow`, `PushLogEntity`, `ContextClassificationTest (модуль)`, `CatIcon`, `ManualPurchase`, `ThailandBankTest (модуль)`, `TripScreen.kt`, `TravelReceiptTest (модуль)`, `KnTaxon`, `DesignPolishTest (модуль)`, `BankSafetyTest (модуль)`, `TripRules`, `applicationprovider`, `GameBlockTest`, `TripEntity`, `TransferEntity`, `Integrity (модуль)`, `.itemsFromJson`, `Block5Test`, `ManualPurchaseScreen`, `ReceiptEntity`, `TripPicker.kt`, `.restore`, `.apply`, `TravelStage3Test.kt`, `BankFxTest`?**
  _High betweenness centrality (0.070) - this node is a cross-community bridge._
- **Are the 35 inferred relationships involving `CategoryEntity` (e.g. with `.run()` and `pull()`) actually correct?**
  _`CategoryEntity` has 35 INFERRED edges - model-reasoned connections that need verification._
- **Should `База Room и журнал пушей` be split into smaller, more focused modules?**
  _Cohesion score 0.04992833253702819 - nodes in this community are weakly interconnected._