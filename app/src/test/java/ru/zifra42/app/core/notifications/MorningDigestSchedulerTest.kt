package ru.zifra42.app.core.notifications

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

class MorningDigestSchedulerTest {
    private val zone = ZoneId.of("Asia/Novokuznetsk")

    @Test
    fun nextMorningDigestDelay_schedulesSameDayWhenBefore0740() {
        val now = ZonedDateTime.of(2026, 12, 23, 7, 10, 0, 0, zone) // Wednesday
        val delayMs = nextMorningDigestDelayMillis(now, setOf(1, 2, 3, 4, 5))
        assertEquals(TimeUnit.MINUTES.toMillis(30), delayMs)
    }

    @Test
    fun nextMorningDigestDelay_skipsSundayAndUnselectedDays() {
        val fridayAfter = ZonedDateTime.of(2026, 12, 25, 8, 0, 0, 0, zone) // Friday 08:00
        val delayMs = nextMorningDigestDelayMillis(fridayAfter, setOf(1, 2, 3, 4, 5))
        // Should jump Sat + Sun straight to Monday 07:40 (71h 40m = 4300 min)
        assertEquals(TimeUnit.MINUTES.toMillis(4300), delayMs)
    }

    @Test
    fun nextWeeklyDigestDelay_targetsSunday1800() {
        val wednesday = ZonedDateTime.of(2026, 12, 23, 18, 0, 0, 0, zone)
        val delayMs = nextWeeklyDigestDelayMillis(wednesday)
        assertEquals(TimeUnit.DAYS.toMillis(4), delayMs)

        val sundayAfter = ZonedDateTime.of(2026, 12, 27, 19, 0, 0, 0, zone)
        val nextWeekMs = nextWeeklyDigestDelayMillis(sundayAfter)
        assertTrue(nextWeekMs > TimeUnit.DAYS.toMillis(6))
    }
}
