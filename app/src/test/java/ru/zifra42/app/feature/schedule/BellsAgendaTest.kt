package ru.zifra42.app.feature.schedule

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.zifra42.app.core.model.Lesson

class BellsAgendaTest {
    private fun lesson(
        pair: Int, start: Int, end: Int, subgroup: Int = 0, cancelled: Boolean = false,
    ) = Lesson(
        key = "$pair-$start-$end-$subgroup-$cancelled",
        pairNumber = pair, startMinutes = start, endMinutes = end, timeLabel = "",
        discipline = "Предмет $pair-$subgroup", teacher = "", room = "120$subgroup",
        subgroup = subgroup, isSubstitution = false, isSelfStudy = false, isOnline = false,
        isCancelled = cancelled, originalDiscipline = null, originalTeacher = null,
    )

    @Test
    fun `parallel subjects remain in one slot with their own rooms and subgroup`() {
        val input = listOf(lesson(1, 540, 595, 1), lesson(1, 540, 595, 2),
            lesson(3, 650, 700, cancelled = true))
        val all = personalBellAgenda(input, 0)
        assertEquals(1, all.size)
        assertEquals(listOf("1201", "1202"), all.single().subjects.map { it.room })
        assertEquals(listOf(2), personalBellAgenda(input, 2).single().subjects.map { it.subgroup })
        assertEquals("09:00", all.single().start)
    }

    @Test
    fun `a late first lesson and skipped slots are not fake college lessons`() {
        val slots = personalBellAgenda(listOf(lesson(2, 595, 660), lesson(4, 790, 855)), 0)
        assertTrue(bellAgendaStatus(slots, 570 * 60).title.startsWith("До начала"))
        assertTrue(bellAgendaStatus(slots, 660 * 60).title.startsWith("Окно"))
        assertEquals("13:10", slots[1].start)
        assertEquals(130, bellAgendaGaps(slots).first()!!.minutes)
        assertEquals("Пары закончились", bellAgendaStatus(slots, 855 * 60).title)
    }

    @Test
    fun `overlapping time slots do not introduce a false break`() {
        val slots = personalBellAgenda(listOf(lesson(1, 500, 620), lesson(1, 510, 530),
            lesson(3, 610, 700)), 0)
        assertEquals(listOf(null, null, null), bellAgendaGaps(slots))
        assertEquals("Параллельные занятия", bellAgendaStatus(slots, 515 * 60).title)
        assertNull(bellAgendaStatus(slots, 515 * 60).progress)
    }

    @Test
    fun `invalid ranges use only a known bell fallback and empty days stay empty`() {
        val input = listOf(lesson(1, 0, 0), lesson(99, 0, 0))
        assertEquals("08:30", personalBellAgenda(input, 0).single().start)
        assertEquals("Сегодня пар нет", bellAgendaStatus(emptyList(), 540 * 60).title)
        assertEquals(6, collegeBellAgenda.size)
    }
}
