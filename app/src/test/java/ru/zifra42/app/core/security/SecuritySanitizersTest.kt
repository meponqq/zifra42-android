package ru.zifra42.app.core.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.zifra42.app.core.calendar.ScheduleIcs
import ru.zifra42.app.core.model.Lesson
import ru.zifra42.app.core.model.ScheduleDay
import ru.zifra42.app.core.notifications.reminderDelayMillis
import ru.zifra42.app.core.update.isAllowedUpdateUrl
import ru.zifra42.app.core.update.sanitizeUpdateFileName
import ru.zifra42.app.feature.materials.isTrustedMaterialUrl
import ru.zifra42.app.feature.materials.sanitizeMaterialFileName
import java.time.Instant
import java.time.LocalDate

class SecuritySanitizersTest {
    @Test
    fun materialAndUpdaterFileNamesStripTraversal() {
        assertEquals("evil.pdf", sanitizeMaterialFileName("../../etc/evil.pdf"))
        assertEquals("file.pdf", sanitizeMaterialFileName("..\\..\\file.pdf"))
        assertEquals("material.pdf", sanitizeMaterialFileName(".."))
        assertEquals("material.pdf", sanitizeMaterialFileName("."))

        assertEquals("app.apk", sanitizeUpdateFileName("../../app.apk"))
        assertEquals("zifra42-update.apk", sanitizeUpdateFileName(".."))
        assertEquals("zifra42-update.apk", sanitizeUpdateFileName("."))
        assertEquals("release.apk", sanitizeUpdateFileName("release"))
    }

    @Test
    fun updaterAllowsOnlyHttpsGitHubHosts() {
        assertTrue(isAllowedUpdateUrl("https://github.com/meponqq/zifra42-android/releases/download/v0.1.0/app.apk"))
        assertTrue(isAllowedUpdateUrl("https://objects.githubusercontent.com/some/path/app.apk"))
        assertTrue(isAllowedUpdateUrl("https://release-assets.githubusercontent.com/some/path/app.apk"))
        assertFalse(isAllowedUpdateUrl("http://github.com/meponqq/zifra42-android/releases/download/v0.1.0/app.apk"))
        assertFalse(isAllowedUpdateUrl("https://evil.example.com/app.apk"))
        assertFalse(isAllowedUpdateUrl("https://github.com.evil.example/app.apk"))
    }

    @Test
    fun materialRemoteAllowsOnlyTrustedHttpsHost() {
        val base = "https://zifra42.dpdns.org/"
        assertTrue(isTrustedMaterialUrl("https://zifra42.dpdns.org/api/eios/download?file_id=1", base))
        assertFalse(isTrustedMaterialUrl("http://zifra42.dpdns.org/api/eios/download?file_id=1", base))
        assertFalse(isTrustedMaterialUrl("https://evil.example.com/api/eios/download?file_id=1", base))
        assertFalse(isTrustedMaterialUrl("https://user:pass@zifra42.dpdns.org/api/eios/download?file_id=1", base))
        assertFalse(isTrustedMaterialUrl("https://zifra42.dpdns.org.evil.example/file.pdf", base))
    }

    @Test
    fun lateLessonAfterMidnightDoesNotCrashIcsOrReminder() {
        val date = LocalDate.of(2026, 12, 23)
        val lesson = Lesson(
            key = "late-6",
            pairNumber = 6,
            startMinutes = 23 * 60 + 30,
            endMinutes = 24 * 60 + 45,
            timeLabel = "23:30-00:45",
            discipline = "Ночная консультация",
            teacher = "Тестов Т.Т.",
            room = "101",
            subgroup = 0,
            isSubstitution = false,
            isSelfStudy = false,
            isOnline = false,
            isCancelled = false,
            originalDiscipline = null,
            originalTeacher = null,
        )
        val day = ScheduleDay(
            date = date,
            group = "ИС-251",
            subgroup = 0,
            lessons = listOf(lesson),
            dataAvailable = true,
            eiosRequired = false,
            pendingConfirmation = false,
            isOffline = false,
            cacheTime = null,
            isChanged = false,
            academicStatus = null,
        )
        val ics = ScheduleIcs.build(listOf(day), Instant.parse("2026-12-23T00:00:00Z"))
        assertTrue(ics.contains("BEGIN:VEVENT"))
        assertTrue(ics.contains("END:VEVENT"))

        val delay = reminderDelayMillis(
            lesson = lesson,
            date = date,
            nowMillis = Instant.parse("2026-12-23T16:00:00Z").toEpochMilli(),
            leadMinutes = 10,
        )
        assertTrue(delay != null && delay > 0L)
    }
}
