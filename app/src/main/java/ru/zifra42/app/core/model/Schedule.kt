package ru.zifra42.app.core.model

import kotlinx.serialization.Serializable
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

/**
 * Часовой пояс колледжа. Все подписи и состояния пар считаются по нему, а не
 * по часовому поясу устройства.
 */
object CollegeTime {
    val zone: ZoneId = ZoneId.of("Asia/Novokuznetsk")

    private val months = listOf(
        "января", "февраля", "марта", "апреля", "мая", "июня",
        "июля", "августа", "сентября", "октября", "ноября", "декабря",
    )
    private val weekdaysShort = listOf("пн", "вт", "ср", "чт", "пт", "сб", "вс")
    private val weekdaysFull = listOf(
        "понедельник", "вторник", "среда", "четверг", "пятница", "суббота", "воскресенье",
    )

    fun now(clock: Clock = Clock.systemUTC()): ZonedDateTime =
        ZonedDateTime.now(clock).withZoneSameInstant(zone)

    /**
     * Умная дата по умолчанию: в воскресенье открываем понедельник, а после
     * последней пары - следующий учебный день. Выходные не считаются учебными.
     */
    fun smartDefaultDate(now: ZonedDateTime): LocalDate {
        val today = now.toLocalDate()
        if (now.dayOfWeek == DayOfWeek.SUNDAY) return today.plusDays(1)
        if (now.hour * 60 + now.minute >= 17 * 60 + 50) {
            return if (now.dayOfWeek == DayOfWeek.SATURDAY) today.plusDays(2) else today.plusDays(1)
        }
        return today
    }

    fun weekStart(date: LocalDate): LocalDate =
        date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    fun studyWeek(date: LocalDate): List<LocalDate> {
        val monday = weekStart(date)
        return (0L..5L).map(monday::plusDays)
    }

    /** Недельная лента селектора включает воскресенье, чтобы его можно было выбрать. */
    fun calendarWeek(date: LocalDate): List<LocalDate> {
        val monday = weekStart(date)
        return (0L..6L).map(monday::plusDays)
    }

    fun formatDayMonth(date: LocalDate): String =
        "${date.dayOfMonth} ${months[date.monthValue - 1]}"

    fun formatDayMonthWeekday(date: LocalDate): String =
        "${formatDayMonth(date)}, ${weekdaysShort[date.dayOfWeek.value - 1]}"

    fun formatFull(date: LocalDate): String =
        "${date.dayOfMonth} ${months[date.monthValue - 1]}, ${weekdaysFull[date.dayOfWeek.value - 1]}"

    fun weekdayShort(date: LocalDate): String = weekdaysShort[date.dayOfWeek.value - 1]

    fun weekdayShortCapital(date: LocalDate): String =
        weekdayShort(date).replaceFirstChar(Char::titlecase)

    private val monthHeading = DateTimeFormatter.ofPattern("LLLL yyyy", Locale.forLanguageTag("ru"))

    fun monthTitle(yearMonth: java.time.YearMonth): String =
        yearMonth.format(monthHeading).replaceFirstChar(Char::titlecase)

    fun minutesOfDay(value: ZonedDateTime): Int = value.hour * 60 + value.minute
}

fun formatDayMonth(date: LocalDate): String = CollegeTime.formatDayMonth(date)

fun formatDayMonthWeekday(date: LocalDate): String = CollegeTime.formatDayMonthWeekday(date)

/** Официальная сетка звонков. На сервере она также отдаётся через /api/bells. */
data class ScheduleBell(
    val pair: Int,
    val start: String,
    val end: String,
    val breakAfter: Int,
    val nextStart: String?,
) {
    val startMinutes: Int get() = parseClock(start)
    val endMinutes: Int get() = parseClock(end)
    val nextStartMinutes: Int? get() = nextStart?.let(::parseClock)
    val timeRange: String get() = "$start-$end"
}

/** Резервная сетка из контракта Mini App. Актуальные значения приходят из API. */
object CollegeBells {
    val official: List<ScheduleBell> = listOf(
        ScheduleBell(1, "08:30", "09:45", 10, "09:55"),
        ScheduleBell(2, "09:55", "11:10", 40, "11:50"),
        ScheduleBell(3, "11:50", "13:05", 10, "13:15"),
        ScheduleBell(4, "13:15", "14:30", 40, "15:10"),
        ScheduleBell(5, "15:10", "16:25", 10, "16:35"),
        ScheduleBell(6, "16:35", "17:50", 0, null),
    )
}

fun parseClock(raw: String): Int {
    val parts = raw.trim().split(':')
    if (parts.size < 2) return 0
    val hour = parts[0].toIntOrNull() ?: return 0
    val minute = parts[1].take(2).toIntOrNull() ?: return 0
    if (hour !in 0..23 || minute !in 0..59) return 0
    return hour * 60 + minute
}

fun formatClock(minutes: Int): String {
    val safe = minutes.coerceIn(0, 24 * 60 - 1)
    return "%02d:%02d".format(safe / 60, safe % 60)
}

@Serializable
data class HealthResponse(
    val status: String = "",
    val engine: String = "",
    val time: String = "",
)

@Serializable
data class AcademicStatusDto(
    val code: String = "study",
    val title: String? = null,
    val short_title: String? = null,
    val description: String? = null,
    val start_date: String? = null,
    val end_date: String? = null,
)

data class AcademicStatus(
    val code: String,
    val title: String,
    val shortTitle: String,
    val description: String,
    val startDate: LocalDate?,
    val endDate: LocalDate?,
)

@Serializable
data class ScheduleLessonDto(
    val pair: Int? = null,
    val num: Int? = null,
    val time: String? = null,
    val discipline: String? = null,
    val raw_discipline: String? = null,
    val teacher: String? = null,
    val resolved_teacher: String? = null,
    val raw_teacher: String? = null,
    val classroom: String? = null,
    val room: String? = null,
    val cabinet: String? = null,
    val subgroup: Int? = null,
    val is_substitution: Boolean? = null,
    val substitution: Boolean? = null,
    val is_self_study: Boolean? = null,
    val is_online: Boolean? = null,
    val is_cancelled: Boolean? = null,
    val original_discipline: String? = null,
    val original_teacher: String? = null,
)

@Serializable
data class ScheduleDayDto(
    val group: String? = null,
    val date: String? = null,
    val subgroup: Int? = null,
    val weekday: String? = null,
    val is_offline: Boolean = false,
    val data_available: Boolean = false,
    val eios_required: Boolean = false,
    val phone_offline: Boolean = false,
    val is_changed: Boolean = false,
    val cache_time: String? = null,
    val rate_limited: Boolean = false,
    val cooldown_seconds: Int? = null,
    val retry_after: Int? = null,
    val eios_restricted: Boolean = false,
    val items: List<ScheduleLessonDto> = emptyList(),
    val pending_confirmation: Boolean = false,
    val academic_status: AcademicStatusDto? = null,
    val pending_reason: String? = null,
)

@Serializable
data class WeekDto(
    val group: String? = null,
    val subgroup: Int? = null,
    val monday: String? = null,
    val rate_limited: Boolean = false,
    val cooldown_seconds: Int? = null,
    val phone_offline: Boolean = false,
    val days: List<ScheduleDayDto> = emptyList(),
)

@Serializable
data class BellsResponse(val bells: List<BellDto> = emptyList())

@Serializable
data class BellDto(
    val pair: Int = 0,
    val start: String = "",
    val end: String = "",
    val break_after: Int = 0,
    val next_start: String? = null,
)

@Serializable
data class GroupSubgroupsDto(
    val ids: List<Int> = emptyList(),
)

@Serializable
data class GroupMetaDto(
    val subgroups: GroupSubgroupsDto? = null,
)

@Serializable
data class GroupsResponse(
    val all_groups: List<String> = emptyList(),
    val default_group: String? = null,
    val schedule_access_required: Boolean = false,
    val group_meta: Map<String, GroupMetaDto> = emptyMap(),
)

@Serializable
data class Lesson(
    val key: String,
    val pairNumber: Int,
    val startMinutes: Int,
    val endMinutes: Int,
    val timeLabel: String,
    val discipline: String,
    val teacher: String,
    val room: String,
    val subgroup: Int,
    val isSubstitution: Boolean,
    val isSelfStudy: Boolean,
    val isOnline: Boolean,
    val isCancelled: Boolean,
    val originalDiscipline: String?,
    val originalTeacher: String?,
)

enum class LessonState {
    PAST,
    CURRENT,
    NEXT,
    UPCOMING,
    CANCELLED,
}

data class LessonTimeline(
    val state: LessonState,
    val progress: Float = 0f,
    val minutesLeft: Int = 0,
)

data class ScheduleDay(
    val date: LocalDate,
    val group: String,
    val subgroup: Int,
    val lessons: List<Lesson>,
    val dataAvailable: Boolean,
    val eiosRequired: Boolean,
    val pendingConfirmation: Boolean,
    val isOffline: Boolean,
    val cacheTime: String?,
    val isChanged: Boolean,
    val academicStatus: AcademicStatus?,
)

data class ScheduleWeek(
    val monday: LocalDate,
    val group: String,
    val subgroup: Int,
    val days: List<ScheduleDay>,
)

fun ScheduleDayDto.toDomain(requestedDate: LocalDate, bells: List<ScheduleBell>): ScheduleDay {
    val parsedDate = date?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: requestedDate
    val mapped = items.mapIndexed { index, dto ->
        val pairNumber = dto.pair ?: dto.num ?: 0
        val bell = bells.firstOrNull { it.pair == pairNumber }
        // Сервер может вернуть диапазон с дефисом или типографским тире.
        val timeParts = dto.time.orEmpty().split(Regex("\\s*[-\\u2013\\u2014]\\s*"), limit = 2)
        val fallbackStart = timeParts.getOrNull(0).orEmpty().trim()
        val fallbackEnd = timeParts.getOrNull(1).orEmpty().trim()
        val start = bell?.startMinutes?.takeIf { it > 0 }
            ?: parseClock(fallbackStart).takeIf { it > 0 }
            ?: parseClock(dto.time.orEmpty().take(5))
        val end = bell?.endMinutes?.takeIf { it > 0 }
            ?: parseClock(fallbackEnd).takeIf { it > 0 }
            ?: (start + 75).takeIf { start > 0 } ?: 0
        val discipline = dto.discipline?.trim().orEmpty().ifBlank {
            dto.raw_discipline?.trim().orEmpty().ifBlank { "Занятие" }
        }
        val room = dto.classroom?.trim().orEmpty().ifBlank {
            dto.room?.trim().orEmpty().ifBlank { dto.cabinet?.trim().orEmpty() }
        }
        val online = dto.is_online == true || room.contains("дистант", ignoreCase = true) ||
            room.contains("онлайн", ignoreCase = true) || discipline.contains("дистант", ignoreCase = true)
        val selfStudy = dto.is_self_study == true || discipline.startsWith("СР ", ignoreCase = true)
        val roomLabel = when {
            online && room.isBlank() -> "Дистант"
            room.isBlank() -> "Кабинет уточняется"
            else -> room
        }
        val key = "$pairNumber|${dto.subgroup ?: 0}|$discipline|$roomLabel|${dto.is_substitution == true || dto.substitution == true}|$index"
        Lesson(
            key = key,
            pairNumber = pairNumber,
            startMinutes = start,
            endMinutes = end,
            timeLabel = dto.time?.trim().orEmpty().ifBlank {
                if (start > 0 && end > start) "${formatClock(start)}-${formatClock(end)}" else ""
            },
            discipline = discipline,
            teacher = dto.resolved_teacher?.trim().orEmpty().ifBlank {
                dto.teacher?.trim().orEmpty().ifBlank { dto.raw_teacher?.trim().orEmpty() }
            },
            room = roomLabel,
            subgroup = dto.subgroup ?: 0,
            isSubstitution = dto.is_substitution == true || dto.substitution == true,
            isSelfStudy = selfStudy,
            isOnline = online,
            isCancelled = dto.is_cancelled == true,
            originalDiscipline = dto.original_discipline?.trim()?.takeIf(String::isNotBlank),
            originalTeacher = dto.original_teacher?.trim()?.takeIf(String::isNotBlank),
        )
    }.sortedWith(compareBy<Lesson>({ it.startMinutes }, { it.pairNumber }, { it.subgroup }, { it.discipline }))
    return ScheduleDay(
        date = parsedDate,
        group = group.orEmpty(),
        subgroup = subgroup ?: 0,
        lessons = mapped,
        dataAvailable = data_available,
        eiosRequired = eios_required,
        pendingConfirmation = pending_confirmation,
        isOffline = is_offline,
        cacheTime = cache_time,
        isChanged = is_changed,
        academicStatus = academic_status?.toDomain(),
    )
}

fun AcademicStatusDto.toDomain(): AcademicStatus = AcademicStatus(
    code = code,
    title = title.orEmpty().ifBlank { short_title.orEmpty() },
    shortTitle = short_title.orEmpty().ifBlank { title.orEmpty() },
    description = description.orEmpty(),
    startDate = start_date?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
    endDate = end_date?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
)

fun List<BellDto>.toDomain(): List<ScheduleBell> = mapNotNull { bell ->
    if (bell.pair <= 0 || bell.start.isBlank() || bell.end.isBlank()) return@mapNotNull null
    ScheduleBell(bell.pair, bell.start, bell.end, bell.break_after, bell.next_start)
}.sortedBy(ScheduleBell::pair)

/**
 * Рассчитывает временное состояние каждого занятия. Следующей считается
 * только первая будущая неотменённая пара. Истёкшее занятие никогда не
 * становится текущим из-за минутного округления.
 */
internal fun scheduleMinute(date: LocalDate, today: LocalDate, minute: Int): Int = when {
    date.isBefore(today) -> 24 * 60
    date.isAfter(today) -> -1
    else -> minute
}

fun timelineFor(lesson: Lesson, nowMinutes: Int, nextKey: String?): LessonTimeline {
    if (lesson.isCancelled) return LessonTimeline(LessonState.CANCELLED)
    val duration = (lesson.endMinutes - lesson.startMinutes).coerceAtLeast(1)
    return when {
        nowMinutes < 0 -> LessonTimeline(LessonState.UPCOMING)
        nowMinutes >= lesson.endMinutes -> LessonTimeline(LessonState.PAST)
        nowMinutes >= lesson.startMinutes -> LessonTimeline(
            state = LessonState.CURRENT,
            progress = ((nowMinutes - lesson.startMinutes).toFloat() / duration).coerceIn(0f, 1f),
            minutesLeft = lesson.endMinutes - nowMinutes,
        )
        lesson.key == nextKey -> LessonTimeline(
            state = LessonState.NEXT,
            minutesLeft = lesson.startMinutes - nowMinutes,
        )
        else -> LessonTimeline(LessonState.UPCOMING)
    }
}

fun nextLessonKey(lessons: List<Lesson>, nowMinutes: Int): String? =
    lessons.filter { !it.isCancelled && it.startMinutes > nowMinutes }
        .minWithOrNull(compareBy<Lesson> { it.startMinutes }.thenBy { it.pairNumber })
        ?.key

private val fourDigitRoomRegex = Regex("""(?:^|\D)([1-9])(\d)(\d{2})(?!\d)""")

/** Decodes a 4-digit Zifra 42 room code like "каб. 1418" into "1 корпус · 4 этаж · каб. 18". */
fun decodeCollegeRoom(rawRoom: String): String? {
    val match = fourDigitRoomRegex.find(rawRoom.trim()) ?: return null
    val building = match.groupValues[1]
    val floor = match.groupValues[2]
    val roomNum = match.groupValues[3].trimStart('0').ifEmpty { "0" }
    return "$building корпус · $floor этаж · каб. $roomNum"
}
