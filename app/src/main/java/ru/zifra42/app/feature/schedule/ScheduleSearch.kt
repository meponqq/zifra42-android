package ru.zifra42.app.feature.schedule

import ru.zifra42.app.core.model.Lesson
import ru.zifra42.app.core.model.ScheduleDay
import java.time.LocalDate

data class ScheduleSearchHit(
    val date: LocalDate,
    val lesson: Lesson,
    val matchedField: String,
)

/**
 * Мгновенный поиск по загруженным дням (текущий день и неделя).
 * Все слова запроса должны встречаться в предмете, преподавателе, кабинете
 * или исходной дисциплине замены (без учёта регистра).
 */
fun searchScheduleLessons(
    query: String,
    day: ScheduleDay?,
    weekDays: List<ScheduleDay>,
    maxResults: Int = 40,
): List<ScheduleSearchHit> {
    val cleanQuery = query.trim().lowercase()
    if (cleanQuery.isEmpty() || maxResults <= 0) return emptyList()
    val tokens = cleanQuery.split(Regex("\\s+")).filter(String::isNotBlank)
    if (tokens.isEmpty()) return emptyList()

    val merged = linkedMapOf<LocalDate, ScheduleDay>()
    weekDays.forEach { candidate ->
        merged[candidate.date] = candidate
    }
    if (day != null) {
        val existing = merged[day.date]
        if (existing == null || (!existing.dataAvailable && day.dataAvailable) || (existing.lessons.isEmpty() && day.lessons.isNotEmpty())) {
            merged[day.date] = day
        }
    }

    val hits = mutableListOf<ScheduleSearchHit>()
    merged.entries
        .sortedBy { it.key }
        .forEach { (date, scheduleDay) ->
            scheduleDay.lessons
                .sortedWith(compareBy<Lesson> { it.pairNumber }.thenBy { it.startMinutes })
                .forEach { lesson ->
                    val discipline = lesson.discipline.lowercase()
                    val teacher = lesson.teacher.lowercase()
                    val room = lesson.room.lowercase()
                    val original = lesson.originalDiscipline.orEmpty().lowercase()
                    val combined = "$discipline $teacher $room $original"
                    if (tokens.all { token -> combined.contains(token) }) {
                        val firstToken = tokens.first()
                        val matchedField = when {
                            discipline.contains(firstToken) -> "Предмет"
                            teacher.contains(firstToken) -> "Преподаватель"
                            room.contains(firstToken) -> "Кабинет"
                            else -> "Замена"
                        }
                        hits += ScheduleSearchHit(date = date, lesson = lesson, matchedField = matchedField)
                        if (hits.size >= maxResults) return hits
                    }
                }
        }
    return hits
}
