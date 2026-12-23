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
        assertEquals(ZifraFont.ONEST, fontFromStored(""))
        assertEquals(CardDensity.COMFORTABLE, densityFromStored("huge"))
        assertEquals(10, reminderLeadFromStored(null))
        assertEquals(10, reminderLeadFromStored(999))
        assertEquals(30, reminderLeadFromStored(30))
    }

}
