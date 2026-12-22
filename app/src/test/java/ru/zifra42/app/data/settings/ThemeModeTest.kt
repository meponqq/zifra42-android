package ru.zifra42.app.data.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeModeTest {
    @Test
    fun `known stored value is restored`() {
        assertEquals(ThemeMode.AMOLED, themeModeFromStored("AMOLED"))
        assertEquals(ThemeMode.LIGHT, themeModeFromStored("LIGHT"))
    }

    @Test
    fun `missing or malformed stored value falls back to system`() {
        assertEquals(ThemeMode.SYSTEM, themeModeFromStored(null))
        assertEquals(ThemeMode.SYSTEM, themeModeFromStored("unknown"))
    }
}
