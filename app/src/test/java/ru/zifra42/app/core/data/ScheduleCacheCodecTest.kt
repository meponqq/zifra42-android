package ru.zifra42.app.core.data

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import ru.zifra42.app.core.model.AcademicStatus
import java.time.LocalDate

class ScheduleCacheCodecTest {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val date = LocalDate.of(2026, 12, 23)

    @Test
    fun `day payload roundtrips lessons flags and academic status`() {
        val source = DemoData.day("ИС-251", date, 0).copy(
            isOffline = true,
            cacheTime = "09:45",
            academicStatus = AcademicStatus(
                code = "session",
                title = "Сессия",
                shortTitle = "Сессия",
                description = "Период сессии",
                startDate = LocalDate.of(2026, 12, 20),
                endDate = LocalDate.of(2027, 1, 20),
            ),
        )

        val encoded = encodeCachedDay(source, json)
        val restored = decodeCachedDay(encoded, json)

        assertEquals(source, restored)
    }

    @Test
    fun `week payload roundtrips all days`() {
        val source = DemoData.week("ИС-251", date, 0)

        val restored = decodeCachedWeek(encodeCachedWeek(source, json), json)

        assertEquals(source, restored)
    }

    @Test
    fun `malformed cached payload is ignored`() {
        assertNull(decodeCachedDay("{not-json", json))
        assertNull(decodeCachedWeek("[]", json))
    }
}
