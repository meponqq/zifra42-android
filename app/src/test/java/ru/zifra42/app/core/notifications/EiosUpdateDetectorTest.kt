package ru.zifra42.app.core.notifications

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.zifra42.app.core.data.EiosChatThread
import ru.zifra42.app.core.data.EiosGrade
import ru.zifra42.app.core.data.EiosMarkEntry
import ru.zifra42.app.core.data.EiosSnapshot
import ru.zifra42.app.core.data.EiosTask
import ru.zifra42.app.core.data.EiosTaskBucket

class EiosUpdateDetectorTest {
    private fun snapshot(
        grades: List<EiosGrade> = emptyList(),
        tasks: List<EiosTask> = emptyList(),
        unread: Int = 0,
    ) = EiosSnapshot(
        linked = true,
        grades = grades,
        tasks = tasks,
        threads = listOf(EiosChatThread("1", "ИС-251", "msg", "10:00", unread, "ИС")),
    )

    @Test
    fun firstSyncSeedsBaselineWithoutNotifications() {
        val current = snapshot(
            grades = listOf(EiosGrade("БД", "", "5,00", "5", 0, listOf("5"))),
            tasks = listOf(EiosTask("t1", "Лаба 1", "БД", "Завтра", EiosTaskBucket.SOON)),
            unread = 3,
        )
        val notices = EiosUpdateDetector.diff(previous = null, current = current)
        assertTrue(notices.isEmpty())
    }

    @Test
    fun detectsNewGradeDeadlineAndUnreadDelta() {
        val initial = snapshot(
            grades = listOf(EiosGrade("БД", "", "4,00", "4", 0, listOf("4"))),
            tasks = listOf(EiosTask("t1", "Лаба 1", "БД", "Завтра", EiosTaskBucket.SOON)),
            unread = 1,
        )
        val prev = EiosUpdateDetector.fingerprint(initial)
        val next = snapshot(
            grades = listOf(EiosGrade("БД", "", "4,50", "5", 0, listOf("4", "5"))),
            tasks = listOf(
                EiosTask("t1", "Лаба 1", "БД", "Завтра", EiosTaskBucket.SOON),
                EiosTask("t2", "Тест 2", "Сети", "Сегодня", EiosTaskBucket.OVERDUE),
            ),
            unread = 4,
        )

        val notices = EiosUpdateDetector.diff(prev, next)
        assertEquals(3, notices.size)
        assertTrue(notices.any { it is EiosNotice.NewGrades && it.count == 1 })
        assertTrue(notices.any { it is EiosNotice.NewDeadlines && it.count == 1 })
        assertTrue(notices.any { it is EiosNotice.UnreadMessages && it.delta == 3 })
    }

    @Test
    fun ignoresUnchangedOrDecreasedUnreadCount() {
        val initial = snapshot(unread = 5)
        val prev = EiosUpdateDetector.fingerprint(initial)
        val next = snapshot(unread = 2)
        assertTrue(EiosUpdateDetector.diff(prev, next).isEmpty())
    }

    @Test
    fun filtersNoticesByEnabledFlags() {
        val prev = EiosUpdateDetector.fingerprint(snapshot(unread = 1))
        val next = snapshot(
            grades = listOf(EiosGrade("БД", "", "5,00", "5", 0, listOf("5"))),
            tasks = listOf(EiosTask("t1", "Лаба 1", "БД", "Завтра", EiosTaskBucket.SOON)),
            unread = 3,
        )
        val onlyChat = EiosUpdateDetector.diff(
            previous = prev,
            current = next,
            includeMarks = false,
            includeDeadlines = false,
            includeChat = true,
        )
        assertEquals(1, onlyChat.size)
        assertTrue(onlyChat[0] is EiosNotice.UnreadMessages)
    }

    @Test
    fun resolvePreviousFingerprintMatchesSameAccount() {
        val fp = EiosUpdateDetector.resolvePreviousFingerprint(
            storedAccountKey = "acct_alpha_1234",
            currentAccountKey = "acct_alpha_1234",
            hasUnreadBaseline = true,
            gradeKeysRaw = "БД:1:5\nСети:2:4",
            deadlineIdsRaw = "t1\nt2",
            totalUnread = 3,
        )
        assertNotNull(fp)
        assertEquals(setOf("БД:1:5", "Сети:2:4"), fp!!.gradeKeys)
        assertEquals(setOf("t1", "t2"), fp.deadlineIds)
        assertEquals(3, fp.totalUnread)
    }

    @Test
    fun resolvePreviousFingerprintReturnsNullOnAccountSwitch() {
        val fp = EiosUpdateDetector.resolvePreviousFingerprint(
            storedAccountKey = "acct_alpha_1234",
            currentAccountKey = "acct_beta_5678",
            hasUnreadBaseline = true,
            gradeKeysRaw = "БД:1:5",
            deadlineIdsRaw = "t1",
            totalUnread = 3,
        )
        assertNull(fp)
    }

    @Test
    fun resolvePreviousFingerprintReturnsNullWhenStoredAccountKeyMissing() {
        val fp = EiosUpdateDetector.resolvePreviousFingerprint(
            storedAccountKey = null,
            currentAccountKey = "acct_alpha_1234",
            hasUnreadBaseline = true,
            gradeKeysRaw = "БД:1:5",
            deadlineIdsRaw = "t1",
            totalUnread = 3,
        )
        assertNull(fp)
    }

    @Test
    fun detectsNewAbsencesAndRespectsToggle() {
        val initial = snapshot(
            grades = listOf(
                EiosGrade(
                    subject = "БД",
                    teacher = "",
                    average = "4,50",
                    latest = "5",
                    missedHours = 2,
                    history = listOf("5"),
                    marks = listOf(
                        EiosMarkEntry("10.12", "2026-12-10", "нб", null, true, "Лекция", false),
                    ),
                ),
            ),
        )
        val prev = EiosUpdateDetector.fingerprint(initial)
        val next = snapshot(
            grades = listOf(
                EiosGrade(
                    subject = "БД",
                    teacher = "",
                    average = "4,50",
                    latest = "5",
                    missedHours = 4,
                    history = listOf("5"),
                    marks = listOf(
                        EiosMarkEntry("10.12", "2026-12-10", "нб", null, true, "Лекция", false),
                        EiosMarkEntry("11.12", "2026-12-11", "нб", null, true, "Практика", false),
                    ),
                ),
            ),
        )
        val enabledNotices = EiosUpdateDetector.diff(prev, next, includeMarks = true, includeAbsences = true)
        assertEquals(1, enabledNotices.size)
        assertTrue(enabledNotices[0] is EiosNotice.NewAbsences)
        assertEquals("Новый пропуск: БД", enabledNotices[0].summary)

        val suppressed = EiosUpdateDetector.diff(prev, next, includeMarks = true, includeAbsences = false)
        assertTrue(suppressed.isEmpty())
    }

    @Test
    fun skipsOldAbsenceBaselineUntilAbsenceKeysStored() {
        val fp = EiosUpdateDetector.resolvePreviousFingerprint(
            storedAccountKey = "acct_alpha_1234",
            currentAccountKey = "acct_alpha_1234",
            hasUnreadBaseline = true,
            gradeKeysRaw = "БД:1:5",
            deadlineIdsRaw = "",
            totalUnread = 0,
            absenceKeysRaw = null,
        )
        assertNotNull(fp)
        val next = snapshot(
            grades = listOf(EiosGrade("БД", "", "5,00", "5", 4, listOf("5"))),
        )
        val notices = EiosUpdateDetector.diff(fp, next, includeAbsences = true)
        assertTrue(notices.isEmpty())
    }
}
