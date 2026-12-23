package ru.zifra42.app.core.data

import ru.zifra42.app.core.model.CollegeBells
import ru.zifra42.app.core.model.Lesson
import ru.zifra42.app.core.model.ScheduleDay
import ru.zifra42.app.core.model.ScheduleWeek
import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.absoluteValue

/**
 * Синтетические данные только для debug demo mode. Совпадения названий
 * дисциплин с учебным планом случайны; ФИО, кабинеты и даты не загружаются
 * из личного профиля.
 */
internal object DemoData {
    val groups = listOf("ИС-251", "ПИ-241", "ЭК-231")

    fun day(group: String, date: LocalDate, subgroup: Int): ScheduleDay {
        val templates = templates(group, date.dayOfWeek)
            .filter { subgroup == 0 || it.subgroup == 0 || it.subgroup == subgroup }
        val mapped = templates.mapIndexed { index, template ->
            val bell = CollegeBells.official.first { it.pair == template.pair }
            Lesson(
                key = "${template.pair}|${template.subgroup}|${template.discipline}|$index",
                pairNumber = template.pair,
                startMinutes = bell.startMinutes,
                endMinutes = bell.endMinutes,
                timeLabel = bell.timeRange,
                discipline = template.discipline,
                teacher = template.teacher,
                room = template.room,
                subgroup = template.subgroup,
                isSubstitution = template.substitution,
                isSelfStudy = template.selfStudy,
                isOnline = template.online,
                isCancelled = template.cancelled,
                originalDiscipline = template.originalDiscipline,
                originalTeacher = template.originalTeacher,
            )
        }.sortedWith(compareBy<Lesson>({ it.startMinutes }, { it.pairNumber }, { it.subgroup }, { it.discipline }))
        return ScheduleDay(
            date = date,
            group = group,
            subgroup = subgroup,
            lessons = mapped,
            dataAvailable = true,
            eiosRequired = false,
            pendingConfirmation = false,
            isOffline = false,
            cacheTime = "демо",
            isChanged = mapped.any { it.isSubstitution },
            academicStatus = null,
        )
    }

    fun week(group: String, date: LocalDate, subgroup: Int): ScheduleWeek {
        val monday = ru.zifra42.app.core.model.CollegeTime.weekStart(date)
        return ScheduleWeek(
            monday = monday,
            group = group,
            subgroup = subgroup,
            days = (0L..5L).map { offset ->
                day(group, monday.plusDays(offset), subgroup)
            },
        )
    }

    private data class Template(
        val pair: Int,
        val discipline: String,
        val teacher: String,
        val room: String,
        val subgroup: Int = 0,
        val substitution: Boolean = false,
        val selfStudy: Boolean = false,
        val online: Boolean = false,
        val cancelled: Boolean = false,
        val originalDiscipline: String? = null,
        val originalTeacher: String? = null,
    )

    private val math = "Математический анализ"
    private val databases = "Основы проектирования баз данных"
    private val modules = "Разработка программных модулей"
    private val testing = "Тестирование программных модулей"
    private val english = "Иностранный язык"
    private val pe = "Физическая культура"
    private val networks = "Компьютерные сети"
    private val hardware = "Архитектура аппаратных средств"

    private fun templates(group: String, dayOfWeek: DayOfWeek): List<Template> {
        val base: List<Template> = when (dayOfWeek) {
            DayOfWeek.MONDAY -> listOf(
                Template(1, math, "Волкова М.С.", "каб. 1312"),
                Template(2, databases, "Лебедев И.А.", "каб. 1410"),
                Template(3, modules, "Романова Е.П.", "каб. 2228", subgroup = 1),
                Template(3, testing, "Кузнецов Д.В.", "каб. 2305", subgroup = 2),
                Template(5, pe, "Орлов С.Н.", "Спортзал"),
            )
            DayOfWeek.TUESDAY -> listOf(
                Template(1, hardware, "Смирнов А.В.", "каб. 1418"),
                Template(2, english, "Белова Н.И.", "каб. 1204", subgroup = 1),
                Template(2, english, "Громова О.П.", "каб. 1206", subgroup = 2),
                Template(4, "Информационные технологии", "Зайцев П.А.", "каб. 1312"),
            )
            DayOfWeek.WEDNESDAY -> listOf(
                Template(2, math, "Волкова М.С.", "каб. 1312"),
                Template(3, databases, "Лебедев И.А.", "каб. 1410"),
                Template(4, modules, "Романова Е.П.", "каб. 2228", subgroup = 1),
                Template(4, testing, "Кузнецов Д.В.", "каб. 2305", subgroup = 2),
            )
            DayOfWeek.THURSDAY -> listOf(
                Template(1, networks, "Смирнов А.В.", "каб. 1418"),
                Template(2, english, "Белова Н.И.", "каб. 1204", subgroup = 1),
                Template(2, english, "Громова О.П.", "каб. 1206", subgroup = 2),
                Template(
                    pair = 4,
                    discipline = "Проектирование информационных систем",
                    teacher = "Зайцев П.А.",
                    room = "каб. 1412",
                    substitution = true,
                    originalDiscipline = databases,
                    originalTeacher = "Лебедев И.А.",
                ),
            )
            DayOfWeek.FRIDAY -> listOf(
                Template(1, math, "Волкова М.С.", "каб. 1312"),
                Template(2, pe, "Орлов С.Н.", "Спортзал"),
                Template(4, modules, "Романова Е.П.", "каб. 2228", subgroup = 1),
                Template(4, testing, "Кузнецов Д.В.", "каб. 2305", subgroup = 2, cancelled = true),
            )
            DayOfWeek.SATURDAY -> listOf(
                Template(1, "Консультация по проекту", "Романова Е.П.", "каб. 2228"),
                Template(2, "Самостоятельная работа", "", "Дистант", selfStudy = true, online = true),
            )
            DayOfWeek.SUNDAY -> emptyList()
        }
        return if (group == "ИС-251") base else base.map { template ->
            template.copy(discipline = renamed(group, template.discipline))
        }
    }

    private fun renamed(group: String, discipline: String): String {
        val map = when (group) {
            "ПИ-241" -> mapOf(
                math to "Линейная алгебра",
                databases to "Веб-технологии",
                modules to "Прикладное программирование",
                testing to "Информационная безопасность",
                hardware to "Операционные системы",
                "Информационные технологии" to "Проектная деятельность",
                networks to "Облачные технологии",
                "Проектирование информационных систем" to "Мобильная разработка",
                "Консультация по проекту" to "Консультация по курсовой",
            )
            "ЭК-231" -> mapOf(
                math to "Экономическая теория",
                databases to "Бухгалтерский учёт",
                modules to "Экономика организации",
                testing to "Финансовая грамотность",
                hardware to "Менеджмент",
                "Информационные технологии" to "Статистика",
                networks to "Правовое обеспечение",
                "Проектирование информационных систем" to "Налоги и налогообложение",
                "Консультация по проекту" to "Консультация по курсовой",
                english to "Деловой иностранный язык",
            )
            else -> emptyMap()
        }
        return map[discipline] ?: discipline
    }
}
