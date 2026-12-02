package com.kurmashev.moneta.data

data class Country(val name: String, val flag: String, val currency: String)

/** Категории, которые предлагаем создать для поездки (если похожих ещё нет): название, иконка, цвет, похожие названия */
val TRAVEL_CATEGORIES = listOf(
    listOf("Жильё", "hotel", "4E9BE8", "жильё|жилье|проживание|отель|гостиница|дом (суточно)"),
    listOf("Билеты", "ticket", "8C7AE6", "билеты|авиабилеты|перелёт|перелет"),
    listOf("Экскурсии", "tour", "3FC1C9", "экскурсии|экскурсия|туры"),
    listOf("Аренда байка", "bike", "E8774A", "аренда байка|байк|аренда транспорта|аренда"),
    listOf("Развлечения", "fun", "E96A8D", "развлечения|досуг"),
    listOf("Сувениры", "gift", "F2B655", "сувениры|подарки")
)

/** Страны для режима путешествия: название, флаг, местная валюта */
val COUNTRIES = listOf(
    Country("Таиланд", "🇹🇭", "THB"), Country("Вьетнам", "🇻🇳", "VND"), Country("Турция", "🇹🇷", "TRY"),
    Country("ОАЭ", "🇦🇪", "AED"), Country("Грузия", "🇬🇪", "GEL"), Country("Армения", "🇦🇲", "AMD"),
    Country("Азербайджан", "🇦🇿", "AZN"), Country("Узбекистан", "🇺🇿", "UZS"), Country("Кыргызстан", "🇰🇬", "KGS"),
    Country("Казахстан", "🇰🇿", "KZT"), Country("Россия", "🇷🇺", "RUB"), Country("Беларусь", "🇧🇾", "BYN"),
    Country("Бангладеш", "🇧🇩", "BDT"), Country("Китай", "🇨🇳", "CNY"), Country("Япония", "🇯🇵", "JPY"),
    Country("Южная Корея", "🇰🇷", "KRW"), Country("Индия", "🇮🇳", "INR"), Country("Малайзия", "🇲🇾", "MYR"),
    Country("Индонезия (Бали)", "🇮🇩", "IDR"), Country("Великобритания", "🇬🇧", "GBP"), Country("США", "🇺🇸", "USD"),
    Country("Германия", "🇩🇪", "EUR"), Country("Франция", "🇫🇷", "EUR"), Country("Италия", "🇮🇹", "EUR"),
    Country("Испания", "🇪🇸", "EUR"), Country("Черногория", "🇲🇪", "EUR"), Country("Украина", "🇺🇦", "UAH")
)
