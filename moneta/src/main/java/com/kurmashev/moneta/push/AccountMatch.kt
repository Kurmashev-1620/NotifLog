package com.kurmashev.moneta.push

import com.kurmashev.moneta.data.AccountEntity

/*
 * Поиск своих счетов в тексте уведомления (ZENI-003).
 *
 * Сравниваем не подстроки, а целые слова — после приведения к одному виду:
 * нижний регистр, кириллица → латиница, «c/q» → «k», только буквы и цифры.
 * Так «Kaspi Gold», «KaspiGold», «Каспи Голд», «Caspi Gold» совпадают, а «Gold» внутри «Goldman» — нет.
 * Слова из названия должны идти подряд (или слитно: «KaspiGold» = «kaspi»+«gold»).
 * Свои варианты названий пользователь задаёт в счёте («Как называется в уведомлениях»), там же — последние цифры карты.
 */
object AccountMatch {

    data class Hit(val account: AccountEntity, val start: Int, val end: Int)

    private val TR = mapOf(
        'а' to "a", 'б' to "b", 'в' to "v", 'г' to "g", 'д' to "d", 'е' to "e", 'ё' to "e", 'ж' to "zh", 'з' to "z",
        'и' to "i", 'й' to "i", 'к' to "k", 'л' to "l", 'м' to "m", 'н' to "n", 'о' to "o", 'п' to "p", 'р' to "r",
        'с' to "s", 'т' to "t", 'у' to "u", 'ф' to "f", 'х' to "h", 'ц' to "ts", 'ч' to "ch", 'ш' to "sh", 'щ' to "sch",
        'ъ' to "", 'ы' to "y", 'ь' to "", 'э' to "e", 'ю' to "yu", 'я' to "ya",
        'ә' to "a", 'ғ' to "g", 'қ' to "k", 'ң' to "n", 'ө' to "o", 'ұ' to "u", 'ү' to "u", 'һ' to "h", 'і' to "i"
    )

    /** Одно слово → сравнимый вид */
    fun norm(word: String): String {
        val sb = StringBuilder()
        for (ch in word.lowercase()) {
            val t = TR[ch]
            when {
                t != null -> sb.append(t)
                ch in 'a'..'z' || ch in '0'..'9' -> sb.append(ch)
            }
        }
        return sb.toString().replace('c', 'k').replace('q', 'k')
    }

    /** Слова текста с позициями в исходной строке */
    fun words(text: String): List<Triple<String, Int, Int>> =
        Regex("[\\p{L}\\p{N}]+").findAll(text).mapNotNull { m ->
            val n = norm(m.value); if (n.isEmpty()) null else Triple(n, m.range.first, m.range.last + 1)
        }.toList()

    /** Слова, которые есть почти в любом уведомлении — счёт с таким названием по тексту не узнать */
    private val GENERIC = setOf("karta", "kartа", "kard", "kart", "skhet", "schet", "shet", "nalichnye", "koshelek", "kosheljek",
        "wallet", "kash", "kard", "akkount", "akkaunt", "bank", "depozit", "deposit", "osnovnoi", "osnovnaya", "zp")
        .map { norm(it) }.toSet()

    /** Все варианты названия счёта (название + псевдонимы), каждый — список слов */
    fun names(a: AccountEntity): List<List<String>> {
        val own = a.aliases.split(',', ';', '\n').map { it.trim() }.filter { it.isNotEmpty() }
        return (listOf(a.name) + own)
            .map { n -> words(n).map { it.first } }
            .filter { it.isNotEmpty() && it.joinToString("").length >= 3 }   // «ЗП» в одиночку слишком общее
            // «Карта», «Наличные», «Депозит» — общие слова; узнаём такой счёт только по своим псевдонимам
            .filter { ws -> ws.any { it !in GENERIC && !it.all(Char::isDigit) || it.all(Char::isDigit) && it.length >= 4 } }
            .distinct()
    }

    /** Все найденные в тексте собственные счета (каждый — по первому месту в тексте) */
    fun find(text: String, accounts: List<AccountEntity>): List<Hit> {
        val w = words(text)
        val hits = ArrayList<Hit>()
        for (a in accounts) {
            var best: Hit? = null
            for (name in names(a)) {
                val h = locate(w, name) ?: continue
                if (best == null || h.first < best.start) best = Hit(a, h.first, h.second)
            }
            if (best != null) hits += best
        }
        // «Kaspi» и «Kaspi Gold» в одном месте — оставляем более длинное (точное) совпадение
        val out = hits.filter { h -> hits.none { o -> o !== h && o.start <= h.start && o.end >= h.end && (o.end - o.start) > (h.end - h.start) } }
        return out.sortedBy { it.start }
    }

    /** Позиция последовательности слов name в тексте: подряд или слитно в одном слове */
    private fun locate(w: List<Triple<String, Int, Int>>, name: List<String>): Pair<Int, Int>? {
        val joined = name.joinToString("")
        for (i in w.indices) {
            if (w[i].first == joined) return w[i].second to w[i].third          // «KaspiGold»
            if (i + name.size <= w.size && name.indices.all { w[i + it].first == name[it] })
                return w[i].second to w[i + name.size - 1].third
        }
        return null
    }

    /**
     * Для перевода между двумя своими счетами — какой откуда, какой куда.
     * Смотрим слова перед названием: «с/со/from/списание» — откуда, «на/to/зачисление/→» — куда.
     * Если подсказок нет — первый упомянутый считаем источником («Kaspi Gold → Депозит»).
     */
    fun direction(text: String, a: Hit, b: Hit): Pair<Hit, Hit> {
        fun before(h: Hit) = text.substring(maxOf(0, h.start - 14), h.start).lowercase()
        val toWords = Regex("(\\bна\\b|\\bto\\b|→|->|зачислен|пополнен|\\bв\\b)\\s*\\S*\\s*$")
        val fromWords = Regex("(\\bс\\b|\\bсо\\b|\\bfrom\\b|списан|\\bиз\\b)\\s*\\S*\\s*$")
        return when {
            toWords.containsMatchIn(before(a)) && !toWords.containsMatchIn(before(b)) -> b to a
            fromWords.containsMatchIn(before(b)) && !fromWords.containsMatchIn(before(a)) -> b to a
            else -> a to b
        }
    }
}
