package ru.zifra42.app.core.datastore

import org.junit.Assert.assertEquals
import org.junit.Test
import ru.zifra42.app.core.model.CardDensity
import ru.zifra42.app.core.model.ThemeMode
import ru.zifra42.app.core.model.ZifraFont
import ru.zifra42.app.core.model.ZifraPalette

class SettingsParsingTest {
    @Test
    fun `known values are restored`() {
        assertEquals(ThemeMode.AMOLED, themeModeFromStored("AMOLED"))
        assertEquals(ZifraPalette.TERRACOTTA, paletteFromStored("TERRACOTTA"))
        assertEquals(ZifraFont.MONTSERRAT, fontFromStored("MONTSERRAT"))
        assertEquals(CardDensity.COMPACT, densityFromStored("COMPACT"))
    }

    @Test
    fun `missing or malformed values keep safe defaults`() {
        assertEquals(ThemeMode.DARK, themeModeFromStored(null))
        assertEquals(ThemeMode.DARK, themeModeFromStored("unknown"))
        assertEquals(ZifraPalette.GRAPHITE, paletteFromStored(null))
        assertEquals(ZifraPalette.GRAPHITE, paletteFromStored("OBSIDIAN"))
        assertEquals(ZifraFont.ONEST, fontFromStored(""))
        assertEquals(CardDensity.COMFORTABLE, densityFromStored("huge"))
        assertEquals(10, reminderLeadFromStored(null))
        assertEquals(10, reminderLeadFromStored(999))
        assertEquals(30, reminderLeadFromStored(30))
    }

    @Test
    fun `favorite groups trim deduplicate drop blanks and cap at twelve`() {
        assertEquals(emptyList<String>(), favoriteGroupsFromStored(null))
        assertEquals(
            listOf("ИС-251", "ПИ-241"),
            favoriteGroupsFromStored("  ИС-251 | | ПИ-241 | ИС-251  "),
        )
        val raw = (1..20).joinToString("|") { "ГР-$it" }
        val parsed = favoriteGroupsFromStored(raw)
        assertEquals(12, parsed.size)
        assertEquals("ГР-1", parsed.first())
        assertEquals("ГР-12", parsed.last())
    }

}
