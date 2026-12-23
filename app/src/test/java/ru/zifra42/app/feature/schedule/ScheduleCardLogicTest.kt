package ru.zifra42.app.feature.schedule

import org.junit.Assert.assertEquals
import org.junit.Test
import ru.zifra42.app.core.model.Lesson

class ScheduleCardLogicTest {
    private fun lesson(pair: Int, subgroup: Int = 0, cancelled: Boolean = false) = Lesson(
        key = "$pair-$subgroup-$cancelled",
        pairNumber = pair,
        startMinutes = 8 * 60 + pair * 45,
        endMinutes = 9 * 60 + pair * 45,
        timeLabel = "",
        discipline = "Тест",
        teacher = "",
        room = "",
        subgroup = subgroup,
        isSubstitution = false,
        isSelfStudy = false,
        isOnline = false,
        isCancelled = cancelled,
        originalDiscipline = null,
        originalTeacher = null,
    )

    @Test
    fun `other day counts distinct pairs regardless of current clock`() {
        val lessons = listOf(
            lesson(pair = 1),
            lesson(pair = 1, subgroup = 1),
            lesson(pair = 2, subgroup = 2),
            lesson(pair = 3, cancelled = true),
        )

        assertEquals(2, activePairCount(lessons))
    }
}
