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

    @Test
    fun `room labels preserve named places and existing prefixes`() {
        assertEquals("Каб. 1204", formatRoomLabel(" 1204 ", false))
        assertEquals("Спортзал", formatRoomLabel("Спортзал", false))
        assertEquals("Каб. 1312", formatRoomLabel("Каб. 1312", false))
        assertEquals("Каб. 1312", formatRoomLabel("каб.1312", false))
        assertEquals("Кабинет уточняется", formatRoomLabel("Кабинет уточняется", false))
        assertEquals("Онлайн", formatRoomLabel("1312", true))
        assertEquals("", formatRoomLabel("", false))
    }

    @Test
    fun `cancelled slot cannot keep a finished lesson in the upcoming list`() {
        val slots = groupSubgroupLessons(listOf(lesson(1, cancelled = true), lesson(2), lesson(3)))
        val end = slots[1].primary.endMinutes
        assertEquals(listOf(2, 3), slots.filterNot { it.hasEnded(end - 1) }.map { it.primary.pairNumber })
        assertEquals(listOf(3), slots.filterNot { it.hasEnded(end) }.map { it.primary.pairNumber })
    }

    @Test
    fun `bell pair summary merges subgroups and skips cancelled lessons`() {
        val base = lesson(2, subgroup = 1).copy(discipline = "Иностранный язык", room = "каб. 1204")
        val sub2 = base.copy(key = "2-2", subgroup = 2, room = "каб. 1206")
        assertEquals(
            BellPairSubjectHint("Иностранный язык", "1204, 1206"),
            formatBellPairSubjects(listOf(base, sub2)),
        )

        val pe = lesson(3).copy(discipline = "Физическая культура", room = "Спортзал")
        assertEquals(
            BellPairSubjectHint("Физическая культура", "Спортзал"),
            formatBellPairSubjects(listOf(pe)),
        )

        val online = lesson(4).copy(discipline = "Сети", room = "1418", isOnline = true)
        assertEquals(
            BellPairSubjectHint("Сети", "Онлайн"),
            formatBellPairSubjects(listOf(online)),
        )

        val split = listOf(
            lesson(4, subgroup = 1).copy(discipline = "Разработка ПМ", room = "2228"),
            lesson(4, subgroup = 2).copy(discipline = "Тестирование ПМ", room = "2305"),
            lesson(4, subgroup = 2, cancelled = true).copy(discipline = "Отменённый"),
        )
        assertEquals(
            BellPairSubjectHint("Разработка ПМ / Тестирование ПМ", ""),
            formatBellPairSubjects(split),
        )
    }
}
