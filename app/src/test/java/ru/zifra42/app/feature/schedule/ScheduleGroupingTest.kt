package ru.zifra42.app.feature.schedule

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.zifra42.app.core.model.Lesson

class ScheduleGroupingTest {
    private fun lesson(
        key: String,
        pair: Int,
        start: Int,
        end: Int,
        discipline: String,
        subgroup: Int = 0,
        room: String = "каб. 1204",
        teacher: String = "Преподаватель",
        cancelled: Boolean = false,
    ) = Lesson(
        key = key,
        pairNumber = pair,
        startMinutes = start,
        endMinutes = end,
        timeLabel = "09:55-11:10",
        discipline = discipline,
        teacher = teacher,
        room = room,
        subgroup = subgroup,
        isSubstitution = false,
        isSelfStudy = false,
        isOnline = false,
        isCancelled = cancelled,
        originalDiscipline = null,
        originalTeacher = null,
    )

    @Test
    fun mergesTwoSubgroupsOfSamePairAndDiscipline() {
        val input = listOf(
            lesson("p1", 1, 510, 585, "Компьютерные сети", subgroup = 0, room = "каб. 1418"),
            lesson("p2s2", 2, 595, 670, "Иностранный язык", subgroup = 2, room = "каб. 1206", teacher = "Громова О.П."),
            lesson("p2s1", 2, 595, 670, "Иностранный язык", subgroup = 1, room = "каб. 1204", teacher = "Белова Н.И."),
            lesson("p4", 4, 795, 870, "Проектирование информационных систем", subgroup = 0, room = "каб. 1412"),
        )

        val slots = groupSubgroupLessons(input)
        assertEquals(3, slots.size)
        assertFalse(slots[0].isMergedSubgroups)
        assertTrue(slots[1].isMergedSubgroups)
        assertEquals(listOf(1, 2), slots[1].lessons.map { it.subgroup })
        assertFalse(slots[2].isMergedSubgroups)
    }

    @Test
    fun keepsDistinctDisciplinesAndCancelledStateSeparate() {
        val input = listOf(
            lesson("a", 3, 710, 785, "Разработка модулей", subgroup = 1),
            lesson("b", 3, 710, 785, "Тестирование модулей", subgroup = 2),
            lesson("c", 2, 595, 670, "Иностранный язык", subgroup = 1, cancelled = false),
            lesson("d", 2, 595, 670, "Иностранный язык", subgroup = 2, cancelled = true),
        )

        val slots = groupSubgroupLessons(input)
        assertEquals(4, slots.size)
        assertTrue(slots.none { it.isMergedSubgroups })
    }

    @Test
    fun classifiesWindowGapsCorrectly() {
        assertTrue(isWindowGap(gapMinutes = 125, prevPair = 2, nextPair = 4))
        assertTrue(isWindowGap(gapMinutes = 60, prevPair = 2, nextPair = 3))
        assertTrue(isWindowGap(gapMinutes = 50, prevPair = 2, nextPair = 4))
        assertFalse(isWindowGap(gapMinutes = 40, prevPair = 2, nextPair = 3))
        assertFalse(isWindowGap(gapMinutes = 10, prevPair = 1, nextPair = 2))
    }
}
