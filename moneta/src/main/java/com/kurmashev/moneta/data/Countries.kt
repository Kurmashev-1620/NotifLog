package com.kurmashev.moneta.data

data class Country(val name: String, val flag: String, val currency: String)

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
