package com.kurmashev.moneta

import com.kurmashev.moneta.ui.buttonWidths
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Единый вид: экраны не собирают кнопки и шапки вручную, а берут их из дизайн-системы (ui/DesignSystem.kt, ZeniTop) */
class UnifiedLookTest {
    private val ui = listOf("src/main/java/com/kurmashev/moneta/ui", "moneta/src/main/java/com/kurmashev/moneta/ui").map(::File).first { it.isDirectory }
    private fun hits(re: Regex, skip: Set<String>) = ui.listFiles()!!.filter { it.extension == "kt" && it.name !in skip }.flatMap { f ->
        f.readLines().mapIndexedNotNull { i, l -> if (!l.trim().startsWith("import") && re.containsMatchIn(l)) "${f.name}:${i + 1}" else null }
    }

    @Test fun noRawMaterialButtons() {
        assertTrue(ui.listFiles()!!.size > 20)
        assertEquals(emptyList<String>(), hits(Regex("""(?<![A-Za-z.@])(Outlined|FilledTonal|Elevated)?Button\("""), setOf("DesignSystem.kt")))
    }

    /** Своя шапка — только у экранов, где в ней есть ещё и содержимое (иконка счёта, итоги поездки, вкладки, поиск, шаги мастера) */
    @Test fun headersComeFromZeniTop() {
        val own = setOf("ZeniScreens.kt", "AccountScreen.kt", "AddScreen.kt", "CategoriesScreen.kt", "CategoryScreen.kt", "SetupWizard.kt")
        assertEquals("шапка поездки — единственная своя", 1, hits(Regex("""Icon\(Icons\.Filled\.ArrowBack"""), own).size)
    }

    /** Подписи кнопок не рвутся: поровну → по подписи → друг под другом */
    @Test fun buttonRow_neverSquashesLabels() {
        assertEquals(listOf(170, 170), buttonWidths(listOf(100, 160), 350, 10))
        assertEquals(listOf(220, 120), buttonWidths(listOf(200, 100), 350, 10))
        assertEquals(null, buttonWidths(listOf(240, 120), 350, 10))
        assertEquals(listOf(350), buttonWidths(listOf(90), 350, 10))
    }
}
