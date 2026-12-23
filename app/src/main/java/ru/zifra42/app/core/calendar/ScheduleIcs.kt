package ru.zifra42.app.core.calendar

import android.content.Intent
import android.provider.CalendarContract
import ru.zifra42.app.core.model.CollegeTime
import ru.zifra42.app.core.model.Lesson
import ru.zifra42.app.core.model.ScheduleDay
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

internal fun lessonEpochRangeMillis(
    date: LocalDate,
    startMinutes: Int,
    endMinutes: Int,
): Pair<Long, Long>? {
    if (startMinutes <= 0 || endMinutes <= startMinutes) return null
    val dayStart = date.atStartOfDay(CollegeTime.zone)
    val startMillis = dayStart.plusMinutes(startMinutes.toLong()).toInstant().toEpochMilli()
    val endMillis = dayStart.plusMinutes(endMinutes.toLong()).toInstant().toEpochMilli()
    return startMillis to endMillis
}

/**
 * Генератор переносимого ICS-календаря из загруженных дней расписания.
 * Время переводится в UTC, поэтому файл одинаково импортируется любым
 * календарём независимо от его часового пояса. Отменённые пары не попадают.
 */
object ScheduleIcs {
    const val MIME_TYPE = "text/calendar"

    private val stampFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC)

    fun build(days: List<ScheduleDay>, now: Instant = Instant.now()): String {
        val lines = mutableListOf(
            "BEGIN:VCALENDAR",
            "VERSION:2.0",
            "PRODID:-//Zifra42//Android timetable//RU",
            "CALSCALE:GREGORIAN",
            "METHOD:PUBLISH",
            "X-WR-CALNAME:Zifra 42",
            "X-WR-TIMEZONE:${CollegeTime.zone.id}",
        )
        val stamp = stampFormatter.format(now)
        days.filter { it.dataAvailable && !it.eiosRequired }.forEach { day ->
            day.lessons
                .filter { !it.isCancelled && it.startMinutes > 0 && it.endMinutes > it.startMinutes }
                .forEach { lesson ->
                    val dayStart = day.date.atStartOfDay(CollegeTime.zone)
                    val start = dayStart.plusMinutes(lesson.startMinutes.toLong()).withZoneSameInstant(ZoneOffset.UTC)
                    val end = dayStart.plusMinutes(lesson.endMinutes.toLong()).withZoneSameInstant(ZoneOffset.UTC)
                    val uid = "zifra-${day.date}-${lesson.key.hashCode().toUInt().toString(16)}@zifra42"
                    val description = listOfNotNull(
                        lesson.pairNumber.takeIf { it > 0 }?.let { "Пара $it" },
                        lesson.teacher.takeIf(String::isNotBlank),
                        lesson.subgroup.takeIf { it > 0 }?.let { "$it-я подгруппа" },
                        "Замена".takeIf { lesson.isSubstitution },
                        "Было: ${lesson.originalDiscipline.orEmpty()}".takeIf {
                            lesson.isSubstitution && !lesson.originalDiscipline.isNullOrBlank()
                        },
                    ).joinToString("; ")
                    lines += "BEGIN:VEVENT"
                    lines += "UID:$uid"
                    lines += "DTSTAMP:$stamp"
                    lines += "DTSTART:${stampFormatter.format(start)}"
                    lines += "DTEND:${stampFormatter.format(end)}"
                    lines += "SUMMARY:${escapeText(lesson.discipline)}"
                    if (lesson.room.isNotBlank()) lines += "LOCATION:${escapeText(lesson.room)}"
                    if (description.isNotBlank()) lines += "DESCRIPTION:${escapeText(description)}"
                    lines += "STATUS:CONFIRMED"
                    lines += "TRANSP:OPAQUE"
                    lines += "END:VEVENT"
                }
        }
        lines += "END:VCALENDAR"
        return lines.joinToString("\r\n") { foldLine(it) } + "\r\n"
    }

    fun buildCalendarInsertIntent(
        lesson: Lesson,
        date: LocalDate,
        group: String = "",
        note: String = "",
    ): Intent? {
        if (lesson.isCancelled) return null
        val (beginMillis, endMillis) = lessonEpochRangeMillis(date, lesson.startMinutes, lesson.endMinutes) ?: return null
        val description = listOfNotNull(
            group.takeIf(String::isNotBlank)?.let { "Группа: $it" },
            lesson.pairNumber.takeIf { it > 0 }?.let { "Пара $it" },
            lesson.teacher.takeIf(String::isNotBlank),
            lesson.subgroup.takeIf { it > 0 }?.let { "$it-я подгруппа" },
            "Замена".takeIf { lesson.isSubstitution },
            note.trim().takeIf(String::isNotBlank)?.let { "Заметка: $it" },
        ).joinToString("\n")
        return Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, beginMillis)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
            putExtra(CalendarContract.Events.TITLE, lesson.discipline)
            if (lesson.room.isNotBlank()) putExtra(CalendarContract.Events.EVENT_LOCATION, lesson.room)
            if (description.isNotBlank()) putExtra(CalendarContract.Events.DESCRIPTION, description)
        }
    }

    private fun escapeText(value: String): String =
        value.replace("\\", "\\\\")
            .replace("\n", "\\n")
            .replace("\r", "")
            .replace(";", "\\;")
            .replace(",", "\\,")

    private fun foldLine(line: String): String {
        if (line.length <= 74) return line
        val builder = StringBuilder()
        var rest = line
        var first = true
        while (rest.length > (if (first) 74 else 73)) {
            val take = if (first) 74 else 73
            builder.append(rest.take(take)).append("\r\n ")
            rest = rest.drop(take)
            first = false
        }
        builder.append(rest)
        return builder.toString()
    }
}
