package ru.zifra42.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.zifra42.app.core.calendar.ScheduleIcs
import ru.zifra42.app.core.data.DemoData
import ru.zifra42.app.core.datastore.lessonNoteKey
import ru.zifra42.app.core.designsystem.resolvePerformanceProfile
import ru.zifra42.app.core.model.timelineFor
import ru.zifra42.app.feature.onboarding.PhoneHit
import ru.zifra42.app.feature.onboarding.PhoneScreenCanvas
import ru.zifra42.app.feature.onboarding.computeCockpitCameraZ
import ru.zifra42.app.feature.onboarding.raycastCockpit
import ru.zifra42.app.feature.onboarding.resolveScreenAction
import ru.zifra42.app.feature.schedule.computeChronographSnapshot
import java.time.LocalDate

/**
 * High-iteration JVM stress tests guarding numerical stability, determinism,
 * and zero crash/NaN behavior under heavy interaction bursts.
 */
class StressAndLeakGuardTest {

    @Test
    fun raycastAndActionResolutionSurviveTenThousandIterations() {
        var screenHits = 0
        val camZ = computeCockpitCameraZ(1080f, 1200f, 0.08f, -0.16f)
        for (i in 0 until 10_000) {
            val px = ((i * 73) % 1080).toFloat()
            val py = ((i * 137) % 1200).toFloat()
            val rotX = ((i % 41) - 20) * 0.02f
            val rotY = ((i % 61) - 30) * 0.03f
            val rotZ = ((i % 21) - 10) * 0.005f
            val hit = raycastCockpit(px, py, 1080f, 1200f, rotX, rotY, rotZ, camZ)
            if (hit is PhoneHit.Screen) {
                assertTrue(hit.u in 0f..1f)
                assertTrue(hit.v in 0f..1f)
                val step = i % 4
                val showBells = (i and 1) == 0
                resolveScreenAction(step, hit.u, hit.v, i % 4, showBells)
                screenHits += 1
            }
        }
        assertTrue("Expected non-trivial screen hits", screenHits > 1000)
    }

    @Test
    fun motionPolicyAndBitmapDimensionsStayValidUnderStress() {
        val scales = floatArrayOf(-1f, 0f, 0.25f, 0.5f, 1f, 1.25f, 1.5f, 2f, 4f)
        val cores = intArrayOf(1, 2, 4, 6, 8, 12)
        for (i in 0 until 2_000) {
            val profile = resolvePerformanceProfile(
                userAnimationsEnabled = (i % 3) != 0,
                animatorDurationScale = scales[i % scales.size],
                isPowerSaveMode = (i % 5) == 0,
                isLowRamDevice = (i % 7) == 0,
                cpuCores = cores[i % cores.size],
            )
            val (w, h) = PhoneScreenCanvas.bitmapDimensions(profile.phoneTextureScale)
            assertTrue(w >= 394 && w % 2 == 0)
            assertTrue(h >= 786 && h % 2 == 0)
            assertTrue(profile.targetScreenFps in 30..60)
        }
    }

    @Test
    fun lessonNoteKeysTimelineAndIcsStayDeterministic() {
        val baseDate = LocalDate.of(2026, 12, 23)
        val k1 = lessonNoteKey(baseDate, 2, "  Математический   анализ ")
        val k2 = lessonNoteKey(baseDate, 2, "математический анализ")
        assertEquals(k1, k2)

        repeat(500) { idx ->
            val date = baseDate.plusDays((idx % 7).toLong())
            val day = DemoData.day("ИИ-251", date, 0)
            val nextKey = day.lessons.firstOrNull()?.key
            day.lessons.forEach { lesson ->
                val tl = timelineFor(lesson, 600 + (idx % 300), nextKey)
                assertTrue(tl.progress in 0f..1f)
            }
            if (idx < 25) {
                val ics = ScheduleIcs.build(listOf(day))
                assertTrue(ics.startsWith("BEGIN:VCALENDAR"))
                assertTrue(ics.endsWith("END:VCALENDAR\r\n"))
            }
        }
    }

    @Test
    fun chronographSurvivesFullDaySweepForEntireDemoWeek() {
        val baseDate = LocalDate.of(2026, 12, 21)
        for (dayOffset in 0L..6L) {
            val day = DemoData.day("ИС-251", baseDate.plusDays(dayOffset), 0)
            var sec = 0
            while (sec <= 86_400) {
                val snap = computeChronographSnapshot(day.lessons, sec, isToday = true)
                assertTrue(snap.progress.isFinite() && snap.progress in 0f..1f)
                assertTrue(snap.dayProgress.isFinite() && snap.dayProgress in 0f..1f)
                assertEquals(6, snap.slots.size)
                assertTrue(snap.remainingSeconds >= 0)
                assertTrue(snap.completedPairs in 0..snap.totalPairs)
                sec += 37
            }
        }
    }
}
