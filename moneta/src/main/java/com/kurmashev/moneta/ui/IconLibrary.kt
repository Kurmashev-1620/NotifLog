package com.kurmashev.moneta.ui

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.ui.graphics.vector.ImageVector
import com.kurmashev.moneta.data.IconLook

/**
 * ICON-001: библиотека иконок ZENI Icon Studio.
 *
 * Символы — Material Icons (Google, лицензия Apache 2.0), пакет material-icons-extended уже входит в приложение
 * целиком (сжатие кода выключено), поэтому библиотека не увеличивает APK. Каждый символ есть в двух вариантах:
 * заполненный и контурный. Ключ в базе — «m:ИмяMaterial»; для 52 прежних иконок остаются старые ключи
 * («cart», «cafe», …), так что уже выбранные иконки не меняются и подсвечиваются в студии.
 */
object IconLibrary {
    data class Item(val key: String, val name: String, val words: String)
    data class Group(val id: String, val title: String, val items: List<Item>)

    /** Прежние ключи → имя символа Material (для контурного варианта и подсветки) */
    val LEGACY: Map<String, String> = linkedMapOf(
        "cart" to "ShoppingCart", "store" to "Storefront", "restaurant" to "Restaurant", "cafe" to "LocalCafe",
        "taxi" to "LocalTaxi", "car" to "DirectionsCar", "fuel" to "LocalGasStation", "home" to "Home", "hotel" to "Hotel",
        "ticket" to "ConfirmationNumber", "tour" to "Tour", "bike" to "TwoWheeler", "fun" to "Attractions", "beach" to "BeachAccess",
        "wifi" to "Wifi", "phone" to "PhoneAndroid", "health" to "LocalHospital", "clothes" to "Checkroom", "package" to "LocalShipping",
        "game" to "SportsEsports", "gift" to "CardGiftcard", "flower" to "LocalFlorist", "beauty" to "Spa", "school" to "School",
        "sport" to "FitnessCenter", "pet" to "Pets", "hobby" to "Palette", "drone" to "FlightTakeoff", "travel" to "Flight",
        "tools" to "Build", "electronics" to "Devices", "chemistry" to "CleaningServices", "kids" to "ChildCare", "credit" to "CreditScore",
        "bills" to "Receipt", "salary" to "Work", "work" to "Handyman", "bank" to "AccountBalance", "refund" to "Replay",
        "help" to "VolunteerActivism", "savings" to "Savings", "wallet" to "AccountBalanceWallet", "card" to "CreditCard",
        "invest" to "Insights", "crypto" to "Paid", "transfer" to "SwapHoriz", "fee" to "Percent", "other" to "MoreHoriz"
    )
    private val legacyByName = LEGACY.entries.associate { it.value to it.key }

    /** Имя символа Material по ключу иконки (или null для своих рисунков и фото) */
    fun nameOf(glyph: String): String? = when {
        glyph.startsWith("m:") -> glyph.substring(2)
        else -> LEGACY[glyph]
    }

    fun keyOf(name: String): String = legacyByName[name] ?: "m:$name"

    private val cache = HashMap<String, ImageVector?>()

    /** Символ Material по имени; null — нет такого в этой версии библиотеки */
    fun material(name: String, outlined: Boolean): ImageVector? = cache.getOrPut((if (outlined) "o:" else "f:") + name) {
        try {
            val holder: Any = if (outlined) Icons.Outlined else Icons.Filled
            val pkg = if (outlined) "outlined" else "filled"
            val cls = Class.forName("androidx.compose.material.icons.$pkg.${name}Kt")
            cls.getMethod("get$name", holder.javaClass).invoke(null, holder) as? ImageVector
        } catch (_: Throwable) { null }
    }

    /** Вектор для ключа: прежние ключи — как раньше; новые — из библиотеки. Контурный — если просили и он есть */
    fun vector(glyph: String, outlined: Boolean = false): ImageVector? {
        if (!outlined) ICONS[glyph]?.let { return it }
        val n = nameOf(glyph) ?: return null
        return material(n, outlined) ?: material(n, false) ?: ICONS[glyph]
    }

    /** Имена, которых нет в этой версии библиотеки Material, — их просто не показываем */
    internal val dropped = mutableListOf<String>()

    private fun exists(name: String): Boolean = try {
        Class.forName("androidx.compose.material.icons.filled.${name}Kt"); true
    } catch (_: Throwable) { false }

    private fun g(id: String, title: String, data: String) = Group(id, title, data.lines().map { it.trim() }.filter { it.isNotEmpty() }.mapNotNull { line ->
        val name = line.substringBefore(' ')
        if (!exists(name)) { synchronized(dropped) { dropped += name }; return@mapNotNull null }
        Item(keyOf(name), name, line.substringAfter(' ', "").lowercase())
    })

    /** Имя Material «LocalPizza» → «local pizza» — для поиска по-английски */
    fun english(name: String): String = name.replace(Regex("([a-z])([A-Z0-9])"), "$1 $2").replace(Regex("([A-Z])([A-Z][a-z])"), "$1 $2").lowercase()

    val GROUPS: List<Group> by lazy { listOf(
        g("food", "Продукты и напитки", """
            ShoppingCart корзина продукты супермаркет покупки
            LocalGroceryStore продукты магазин бакалея
            ShoppingBasket корзинка рынок базар
            Kitchen холодильник кухня
            Egg яйца яйцо
            EggAlt яичница завтрак
            BakeryDining хлеб выпечка пекарня круассан
            BreakfastDining тост завтрак хлеб
            Cookie печенье сладости
            Cake торт кондитерская
            Icecream мороженое десерт
            LocalDrink вода напитки стакан
            WaterDrop вода капля
            Liquor алкоголь спиртное бутылка
            WineBar вино бокал
            SportsBar пиво бар
            EmojiFoodBeverage чай напиток
            Coffee кофе чашка
            CoffeeMaker кофеварка кофемашина
            Blender блендер смузи
            Microwave микроволновка
            SetMeal рыба морепродукты обед
            OutdoorGrill гриль шашлык барбекю мясо
            FoodBank продукты помощь склад
            NoFood диета без еды
        """.trimIndent()),
        g("cafe", "Кафе и рестораны", """
            Restaurant ресторан еда вилка нож
            LocalCafe кафе кофейня кофе
            RestaurantMenu меню ресторан
            LocalDining столовая обед ужин
            Fastfood фастфуд бургер шаурма
            LocalPizza пицца пиццерия
            LunchDining бургер обед
            DinnerDining ужин паста макароны
            BrunchDining бранч завтрак
            RamenDining лапша рамен суп азиатская
            KebabDining кебаб шашлык
            RiceBowl рис плов азиатская кухня
            TakeoutDining еда навынос ланчбокс
            DeliveryDining доставка еды курьер
            Tapas закуски тапас
            LocalBar бар коктейль
            SoupKitchen суп столовая
            Nightlife клуб вечеринка бар
            Celebration праздник банкет
        """.trimIndent()),
        g("transport", "Транспорт", """
            LocalTaxi такси
            DirectionsBus автобус маршрутка
            DirectionsSubway метро
            Subway метро подземка
            Train поезд электричка
            Tram трамвай
            DirectionsTransit общественный транспорт
            DirectionsBoat паром лодка катер
            Sailing парусник яхта
            DirectionsBike велосипед
            PedalBike велосипед прокат
            ElectricScooter самокат электросамокат
            ElectricBike электровелосипед
            Moped мопед скутер
            AirportShuttle шаттл трансфер микроавтобус
            Commute дорога на работу проезд
            DirectionsWalk пешком прогулка
            LocalParking парковка стоянка
            Traffic пробка светофор
            Navigation навигация
            Map карта
            Route маршрут
            DepartureBoard расписание табло
            Hail вызов такси
            Toll платная дорога проезд
            Agriculture трактор
            Snowmobile снегоход
        """.trimIndent()),
        g("auto", "Автомобили и мотоциклы", """
            DirectionsCar машина автомобиль авто
            LocalGasStation бензин топливо заправка азс
            TwoWheeler мотоцикл байк
            ElectricMoped электромопед
            CarRental аренда авто прокат
            CarRepair ремонт авто сто автосервис
            CarCrash авария дтп страховка
            MinorCrash мелкая авария
            Garage гараж
            LocalCarWash автомойка мойка
            TireRepair шины шиномонтаж
            EvStation зарядка электромобиль
            ElectricCar электромобиль
            Speed скорость штраф
            OilBarrel масло нефть
            FireTruck пожарная
            RvHookup автодом кемпинг
            AltRoute объезд дорога
            DirectionsCarFilled машина
        """.trimIndent()),
        g("travel", "Путешествия", """
            Flight самолёт авиабилеты перелёт
            FlightLand прилёт посадка
            AirplaneTicket билет на самолёт авиабилет
            ConfirmationNumber билет бронь
            Luggage багаж чемодан
            Hotel отель гостиница жильё
            BeachAccess пляж зонт отпуск
            Tour экскурсия тур
            TravelExplore путешествие поиск
            Public мир страна
            Language язык страна
            Hiking поход горы треккинг
            Pool бассейн
            HotTub джакузи сауна
            Castle замок достопримечательность
            Museum музей
            TempleBuddhist храм буддийский таиланд
            TempleHindu храм индуистский
            Mosque мечеть
            Church церковь собор
            Landscape горы пейзаж
            Cabin домик база отдыха
            Cottage коттедж дача
            Houseboat плавучий дом
            Villa вилла
            Festival фестиваль
            NightsStay ночёвка ночь
            Park парк
            Forest лес
            LocalSee достопримечательность фото
        """.trimIndent()),
        g("electronics", "Электроника", """
            Devices электроника гаджеты
            PhoneAndroid телефон смартфон
            PhoneIphone айфон телефон
            Smartphone смартфон
            Tablet планшет
            TabletAndroid планшет
            Watch часы смарт-часы
            Headphones наушники
            Headset гарнитура
            Speaker колонка
            Tv телевизор
            Radio радио
            Videocam видеокамера
            Cable кабель провод
            Power питание розетка
            BatteryFull батарея аккумулятор
            BatteryChargingFull зарядка
            Bluetooth блютуз
            Router роутер
            Wifi интернет вайфай
            SdCard карта памяти
            SimCard сим-карта симка
            Usb флешка usb
            Lightbulb лампочка свет
            Cast трансляция
            Earbuds беспроводные наушники
            SettingsRemote пульт
            Flashlight фонарик
        """.trimIndent()),
        g("computers", "Компьютеры", """
            Computer компьютер пк
            Laptop ноутбук
            LaptopMac макбук ноутбук
            DesktopMac монитор мак
            DesktopWindows компьютер windows
            Monitor монитор экран
            Keyboard клавиатура
            Mouse мышь
            Print принтер печать
            Scanner сканер
            Dns сервер хостинг
            Storage накопитель диск
            Cloud облако
            CloudDownload загрузка облако
            CloudUpload облако хранилище
            Save сохранение дискета
            Backup резервная копия
            Hub хаб
            Lan сеть
            SettingsEthernet сеть кабель
            Memory процессор чип память
        """.trimIndent()),
        g("code", "Программирование", """
            Code код программирование
            Terminal терминал консоль
            DataObject json объект
            DataArray массив данные
            Javascript javascript
            Html html сайт
            Css css стили
            Php php
            Api api интерфейс
            BugReport баг ошибка отладка
            IntegrationInstructions документация
            DeveloperMode режим разработчика
            Webhook вебхук
            Http http протокол
            AccountTree дерево структура
            Schema схема
            Functions функция формула
            Commit коммит git
            GitHub гитхаб
            Android андроид приложение
            Apps приложения
        """.trimIndent()),
        g("robots", "Робототехника", """
            SmartToy робот
            PrecisionManufacturing манипулятор производство
            DeveloperBoard плата ардуино esp32
            SettingsInputComponent разъём компоненты
            SettingsInputAntenna антенна
            Sensors датчик сенсор
            ElectricalServices электрика провода
            ElectricBolt электричество
            Bolt молния энергия
            SmartButton кнопка
            Biotech биотехнологии
            Science наука опыт лаборатория
            Engineering инженер шестерёнка
            Satellite спутник
            SatelliteAlt спутник связь
            RocketLaunch ракета запуск
            Rocket ракета
            Radar радар
            Memory микросхема
            Polyline схема соединения
        """.trimIndent()),
        g("tools", "Инструменты", """
            Build инструменты ключ
            Handyman мастер ремонт
            Hardware молоток
            Carpenter пила столяр
            Plumbing сантехника
            FormatPaint покраска валик
            Brush кисть
            Straighten линейка
            SquareFoot угольник площадь
            HomeRepairService ящик инструментов
            ContentCut ножницы
            Gavel молоток суд
            Settings настройки шестерня
            Tune регулировка
            Iron утюг
            Scale весы
            Hvac вентиляция кондиционер
            ColorLens палитра
        """.trimIndent()),
        g("build", "Строительство", """
            Construction стройка ремонт каска
            Foundation фундамент
            Roofing крыша кровля
            Fence забор ограждение
            Architecture архитектура чертёж
            Apartment квартира многоэтажка
            Domain здание офис
            Factory завод фабрика
            Warehouse склад
            Window окно
            DoorFront дверь
            Stairs лестница
            Elevator лифт
            Countertops столешница
            Deck терраса
            Balcony балкон
            Grass газон
            Landslide оползень
            Business бизнес здание
            Engineering инженерия
        """.trimIndent()),
        g("work", "Работа", """
            Work работа зарплата портфель
            BusinessCenter бизнес офис
            Badge пропуск бейдж
            Groups команда коллеги
            Assignment задание
            Description документ
            Folder папка
            Article статья документ
            Event событие
            CalendarMonth календарь
            Schedule график время
            Timer таймер
            Inventory инвентарь
            Inventory2 коробка
            MeetingRoom переговорная
            Handshake сделка договор
            EditNote заметка
            Task задача
            TaskAlt выполнено
            Summarize отчёт
            CoPresent презентация
            WorkHistory стаж
            Approval согласование печать
            FactCheck проверка
            Assessment отчёт показатели
            Rule правила
            AttachFile вложение
            Draw подпись
        """.trimIndent()),
        g("edu", "Образование", """
            School школа учёба образование
            MenuBook книга учебник
            AutoStories книги чтение
            LocalLibrary библиотека
            Book книга
            Class занятие класс
            HistoryEdu история перо
            Calculate калькулятор
            Psychology психология
            Translate перевод язык
            Quiz тест викторина
            EmojiObjects идея
            Create ручка писать
            Edit карандаш
            BorderColor маркер
            CastForEducation онлайн-курс
            Grade оценка
            WorkspacePremium сертификат диплом
            Abc алфавит
            Calculate счёт
        """.trimIndent()),
        g("health", "Здоровье", """
            LocalHospital больница здоровье врач
            MedicalServices медицина аптечка
            Medication лекарства таблетки
            MedicationLiquid лекарство сироп
            Vaccines прививка шприц
            Healing лечение пластырь
            HealthAndSafety страховка здоровье
            MonitorHeart анализы сердце
            Favorite сердце любовь
            Bloodtype кровь анализ
            Coronavirus вирус
            Masks маска
            Sanitizer антисептик
            Elderly пожилые
            Accessible инвалидность
            LocalPharmacy аптека
            Emergency скорая помощь
            SelfImprovement медитация йога
            Visibility зрение очки
            Hearing слух
            Spa спа массаж
        """.trimIndent()),
        g("beauty", "Косметика", """
            Face лицо уход
            FaceRetouchingNatural макияж косметика
            Dry сушка рук
            Shower душ
            Bathtub ванна
            Soap мыло
            CleanHands гигиена руки
            Wash стирка мытьё
            Diamond украшения бриллиант
            AutoAwesome блеск
            Woman женщина
            Man мужчина
        """.trimIndent()),
        g("clothes", "Одежда", """
            Checkroom одежда вешалка
            DryCleaning химчистка
            LocalLaundryService прачечная стирка
            ShoppingBag покупки пакет
            Style стиль мода
            Backpack рюкзак
            Umbrella зонт
            Steps обувь кроссовки шаги
        """.trimIndent()),
        g("home", "Дом", """
            Home дом квартира жильё
            House дом
            Bed кровать
            KingBed спальня
            SingleBed кровать
            Chair стул мебель
            Weekend диван
            Living гостиная
            Bathroom ванная
            Light светильник
            Blinds жалюзи
            Curtains шторы
            Yard двор сад
            Fireplace камин
            Thermostat отопление термостат
            AcUnit кондиционер холод
            Air вентилятор воздух
            WaterDamage протечка
            CleaningServices бытовая химия уборка
            Bungalow бунгало
            HomeWork работа из дома
            Key ключ аренда
            VpnKey ключ
            Lock замок
            ElectricMeter счётчик электричество свет
            GasMeter газ счётчик
            Propane газ баллон
            PropaneTank баллон
            Crib детская кроватка
            TableBar стол
            Chair кресло
            Kitchen кухня
            Wallpaper обои
            Lightbulb свет
        """.trimIndent()),
        g("family", "Семья", """
            FamilyRestroom семья
            ChildCare дети ребёнок
            ChildFriendly коляска
            Stroller коляска
            BabyChangingStation пеленальный
            Toys игрушки
            PregnantWoman беременность
            Groups люди
            People люди друзья
            Person человек
            Boy мальчик
            Girl девочка
            Wc туалет
            EscalatorWarning ребёнок за руку
            Cake день рождения
            Diversity3 сообщество
            Diversity1 близкие
        """.trimIndent()),
        g("gifts", "Подарки", """
            CardGiftcard подарок подарки
            Redeem подарок сертификат
            VolunteerActivism помощь благотворительность
            LocalFlorist цветы букет
            Loyalty бонусы лояльность
            Stars звёзды
            Celebration праздник
            Cake торт
            Favorite любовь
            EmojiNature цветок
            Interests интересы
        """.trimIndent()),
        g("hobby", "Хобби", """
            Palette хобби рисование краски
            FlightTakeoff дрон fpv квадрокоптер
            MusicNote музыка
            LibraryMusic музыка
            Piano пианино синтезатор
            Album альбом пластинка
            PhotoCamera фотоаппарат фото
            CameraRoll плёнка
            Camera камера
            Movie кино монтаж видео
            TheaterComedy театр
            Extension пазл конструктор
            Draw рисование
            Gesture рисунок
            Brush кисть
            ColorLens цвет
            Agriculture огород
            Yard сад
            Phishing рыбалка
            Sailing яхта
            Kitesurfing кайт
            Paragliding параплан
            Mic микрофон
            Videocam съёмка
            Piano музыка
        """.trimIndent()),
        g("sport", "Спорт", """
            FitnessCenter спорт фитнес зал
            SportsSoccer футбол
            SportsBasketball баскетбол
            SportsVolleyball волейбол
            SportsTennis теннис
            SportsFootball американский футбол
            SportsBaseball бейсбол
            SportsGolf гольф
            SportsHockey хоккей
            SportsMma единоборства мма бокс
            SportsKabaddi борьба
            SportsHandball гандбол
            SportsMotorsports мотоспорт
            SportsCricket крикет
            SportsRugby регби
            Sports спорт
            DirectionsRun бег
            Pool плавание бассейн
            Kayaking каяк сплав
            Rowing гребля
            Skateboarding скейт
            Snowboarding сноуборд
            DownhillSkiing лыжи горнолыжка
            IceSkating коньки
            NordicWalking скандинавская ходьба
            Surfing сёрфинг
            ScubaDiving дайвинг
            Sledding санки
            SportsScore счёт матч
            EmojiEvents кубок награда
        """.trimIndent()),
        g("games", "Игры", """
            SportsEsports игры джойстик консоль
            Gamepad геймпад
            VideogameAsset видеоигра
            Casino казино кубик
            Games игры
            Extension головоломка
            MilitaryTech медаль
            Leaderboard рейтинг
            SmartToy робот игрушка
            Toys игрушки
            Quiz викторина
            Castle замок
            Diamond кристалл
            Stadia игры облако
        """.trimIndent()),
        g("finance", "Финансы", """
            AttachMoney деньги доллар
            Payments деньги наличные платёж
            Money деньги
            Paid оплачено монета
            Savings копилка накопления
            AccountBalanceWallet кошелёк
            Wallet кошелёк
            Receipt чек счёт квитанция
            ReceiptLong чек длинный
            RequestQuote смета счёт
            PriceCheck цена проверка
            PriceChange изменение цены
            Percent комиссия процент
            Discount скидка
            LocalOffer скидка акция ценник
            Sell продажа
            PointOfSale касса
            Euro евро
            EuroSymbol евро
            CurrencyExchange обмен валюты
            CurrencyRuble рубль
            CurrencyLira лира
            CurrencyPound фунт
            CurrencyRupee рупия
            CurrencyYen иена
            CurrencyYuan юань
            CurrencyFranc франк
            MoneyOff без денег
            CreditScore кредит рейтинг
            Balance баланс весы
            Replay возврат
            SwapHoriz перевод
            Calculate калькулятор
            Handshake долг заём
            AccountBalance налоги
            Receipt коммунальные
        """.trimIndent()),
        g("banks", "Банки", """
            AccountBalance банк
            CreditCard карта банковская
            AddCard новая карта
            Payment оплата картой
            Contactless бесконтактная оплата
            LocalAtm банкомат снятие
            Atm банкомат
            QrCode qr-код оплата
            QrCodeScanner сканер qr
            Security безопасность
            VerifiedUser проверено
            Shield защита
            Fingerprint отпечаток
            Password пароль
            Pin пин-код
            Lock блокировка
            AccountBox счёт
            Store отделение
            CreditCardOff карта заблокирована
        """.trimIndent()),
        g("invest", "Инвестиции", """
            Insights инвестиции аналитика
            TrendingUp рост
            TrendingDown падение
            ShowChart график акции
            StackedLineChart графики
            CandlestickChart свечи биржа
            BarChart столбцы
            PieChart диаграмма
            DonutLarge кольцо доли
            Analytics аналитика
            QueryStats статистика
            Timeline динамика
            MultilineChart графики
            Equalizer показатели
            AutoGraph тренд
            Leaderboard рейтинг
            Diamond драгоценности
            Apartment недвижимость
            Business компания акции
        """.trimIndent()),
        g("crypto", "Криптовалюты", """
            CurrencyBitcoin биткоин крипта
            Token токен
            Hub блокчейн
            Link цепочка
            Hexagon блок
            Toll монета
            Key ключ кошелька
            Memory майнинг
            Polyline сеть
            Paid монета
        """.trimIndent()),
        g("subs", "Подписки", """
            Subscriptions подписки
            Autorenew автопродление
            Repeat повтор регулярный
            EventRepeat ежемесячно
            Update обновление
            Loop цикл
            Notifications уведомления
            Mail почта
            Email email
            Sms смс
            Chat чат мессенджер
            Forum форум
            Phone связь звонки
            Call звонок
            LiveTv тв онлайн
            OndemandVideo видео стриминг
            PlayCircle плеер
            Podcasts подкасты
            LibraryBooks книги онлайн
            Newspaper газета новости
            RssFeed новости
            SmartDisplay стриминг
            CloudQueue облако подписка
            VpnLock vpn
            Tv телевидение
            Headphones музыка подписка
        """.trimIndent()),
        g("shops", "Интернет-магазины", """
            LocalShipping доставка посылка
            Storefront магазин
            Store магазин
            Shop магазин
            ShopTwo магазин
            LocalMall торговый центр
            ShoppingBag покупка
            AddShoppingCart в корзину
            ShoppingCartCheckout оформление заказа
            RemoveShoppingCart отмена заказа
            Inventory2 посылка коробка
            LocalPostOffice почта
            MarkunreadMailbox почтовый ящик
            Unarchive получение посылки
            TrackChanges отслеживание
            Sell продажа
            LocalOffer распродажа
            Redeem промокод
            Language сайт
        """.trimIndent()),
        g("animals", "Животные", """
            Pets животные питомцы кот собака
            CrueltyFree кролик
            EmojiNature пчела бабочка
            PestControl насекомые
            PestControlRodent грызуны
            Phishing рыба
            SetMeal корм рыба
            Egg птица
            Water аквариум
            Grass корм
        """.trimIndent()),
        g("nature", "Природа", """
            Park парк дерево
            Forest лес
            Grass трава
            Nature природа
            NaturePeople на природе
            Eco экология лист
            WbSunny солнце погода
            NightsStay ночь луна
            Thunderstorm гроза
            Water вода
            Waves море волны
            Terrain горы
            Landscape пейзаж
            Volcano вулкан
            Air ветер
            Agriculture сельское хозяйство
            Compost компост
            Recycling переработка
            SolarPower солнечная энергия
            WindPower ветряк
            EnergySavingsLeaf экономия энергии
            AcUnit снег зима
            Umbrella дождь
        """.trimIndent()),
        g("fun", "Развлечения", """
            Attractions развлечения аттракционы
            TheaterComedy театр комедия
            Movie кино
            LocalMovies кинотеатр
            Theaters кинотеатр
            Festival фестиваль
            Nightlife клуб
            Mic караоке
            Stadium стадион концерт
            LocalActivity билет мероприятие
            Celebration вечеринка
            Casino казино
            Liquor бар
            Toys парк развлечений
            MusicNote концерт
            ConfirmationNumber билеты
        """.trimIndent()),
        g("other", "Прочее", """
            MoreHoriz прочее другое
            Info информация
            HelpOutline вопрос
            Star звезда
            Bookmark закладка
            Flag флаг цель
            Label метка
            PushPin закреп
            Category категория
            Apps приложения
            Circle круг
            Square квадрат
            Bolt энергия
            Whatshot огонь
            LocalFireDepartment пожар
            Sync синхронизация
            Block запрет
            Warning внимание
            Report жалоба
            QuestionMark неизвестно
            Interests интересы
            Widgets виджеты
            Dashboard панель
            Gavel штраф суд
            Policy правовое
            SmokingRooms сигареты курение
            SmokeFree не курю
            Delete мусор
            Recycling вторсырьё
            Lightbulb идея
        """.trimIndent())
    ).map { gr -> gr.copy(items = gr.items.distinctBy { it.key }) } }

    /** Все иконки без повторов (иконка может быть в нескольких группах) */
    val ALL: List<Item> by lazy {
        GROUPS.flatMap { it.items }.groupBy { it.key }.map { (_, list) ->
            list.first().copy(words = list.joinToString(" ") { it.words })
        }
    }

    /** Поиск по русским и английским названиям и синонимам */
    fun search(q: String): List<Item> {
        val t = q.trim().lowercase()
        if (t.isEmpty()) return emptyList()
        val parts = t.split(Regex("\\s+"))
        fun hay(i: Item) = i.words + " " + english(i.name) + " " + i.key.lowercase() + " " +
            GROUPS.filter { g -> g.items.any { it.key == i.key } }.joinToString(" ") { it.title.lowercase() }
        return ALL.map { it to hay(it) }.filter { (_, h) -> parts.all { p -> h.contains(p) } }
            .sortedByDescending { (i, _) -> i.words.split(' ').any { w -> w.startsWith(parts.first()) } }
            .map { it.first }
    }
}

/** Избранные и недавние иконки и цвета Icon Studio (настройки интерфейса, не финансовые данные) */
object StudioPrefs {
    private fun p(ctx: Context) = ctx.getSharedPreferences("iconstudio", Context.MODE_PRIVATE)
    private fun list(ctx: Context, k: String) = p(ctx).getString(k, "")!!.split('|').filter { it.isNotEmpty() }
    private fun put(ctx: Context, k: String, v: List<String>) = p(ctx).edit().putString(k, v.joinToString("|")).apply()

    fun favIcons(ctx: Context) = list(ctx, "favIcons")
    fun recentIcons(ctx: Context) = list(ctx, "recentIcons")
    fun favColors(ctx: Context) = list(ctx, "favColors").mapNotNull { IconLook.unhex(it) }
    fun recentColors(ctx: Context) = list(ctx, "recentColors").mapNotNull { IconLook.unhex(it) }

    fun toggleFavIcon(ctx: Context, glyph: String) {
        val l = favIcons(ctx); put(ctx, "favIcons", if (glyph in l) l - glyph else listOf(glyph) + l)
    }
    fun toggleFavColor(ctx: Context, c: Long) {
        val h = IconLook.hex(c); val l = list(ctx, "favColors"); put(ctx, "favColors", if (h in l) l - h else (listOf(h) + l).take(24))
    }
    fun used(ctx: Context, look: IconLook, color: Long) {
        put(ctx, "recentIcons", (listOf(look.glyph) + recentIcons(ctx).filter { it != look.glyph }).take(18))
        val cs = listOfNotNull(color, look.color2, look.color3, look.glyphColor).map { IconLook.hex(it) }
        put(ctx, "recentColors", (cs + list(ctx, "recentColors").filter { it !in cs }).take(16))
    }
}
