package ru.zifra42.app.feature.schedule

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import ru.zifra42.app.core.designsystem.ZifraTheme
import ru.zifra42.app.core.model.Lesson
import ru.zifra42.app.core.model.UserSettings
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class ScheduleSheetsParityTest {
    @get:Rule val ui = createComposeRule()

    @Test
    fun bellsShowMyActualLateFirstLessonAndCanSwitchToNeutralCollegeReference() {
        val lesson = Lesson(
            key = "late", pairNumber = 4, startMinutes = 790, endMinutes = 845, timeLabel = "",
            discipline = "Тестовое занятие", teacher = "", room = "1404", subgroup = 0,
            isSubstitution = false, isSelfStudy = false, isOnline = false, isCancelled = false,
            originalDiscipline = null, originalTeacher = null,
        )
        ui.setContent {
            ZifraTheme(settings = UserSettings()) {
                BellsSheet(nowMinutes = 600, nowSecondsOverride = 36_000, onDismiss = {},
                    lessons = listOf(lesson), group = "ИС-251", personalScheduleAvailable = true)
            }
        }
        ui.onNodeWithText("До начала", substring = true).assertIsDisplayed()
        ui.onNodeWithText("Тестовое занятие").assertIsDisplayed()
        ui.onNodeWithText("Все звонки").performClick()
        ui.onNodeWithText("Общая сетка колледжа", substring = true).assertIsDisplayed()
        ui.onNodeWithText("Тестовое занятие").assertDoesNotExist()
        ui.onNodeWithText("Мои пары").performClick()
        ui.onNodeWithText("Тестовое занятие").assertIsDisplayed()
    }

    @Test
    fun calendarWeekQuickActionInvokesCallback() {
        var opened = false
        ui.setContent {
            ZifraTheme(settings = UserSettings()) {
                CalendarSheet(LocalDate.of(2026, 12, 24), {}, {}, onOpenWeek = { opened = true })
            }
        }
        ui.onNodeWithText("Открыть эту неделю").performScrollTo().performClick()
        ui.waitForIdle()
        assertTrue(opened)
    }

    @Test
    fun bellsGroupDuplicateSubgroupDisciplinesKeepingBothRoomsVisible() {
        val sub1 = Lesson(
            key = "lang1", pairNumber = 2, startMinutes = 595, endMinutes = 670, timeLabel = "",
            discipline = "Иностранный язык", teacher = "Белова Н.И.", room = "1204", subgroup = 1,
            isSubstitution = false, isSelfStudy = false, isOnline = false, isCancelled = false,
            originalDiscipline = null, originalTeacher = null,
        )
        val sub2 = sub1.copy(key = "lang2", teacher = "Громова О.П.", room = "1206", subgroup = 2)
        ui.setContent {
            ZifraTheme(settings = UserSettings()) {
                BellsSheet(
                    nowMinutes = 610,
                    nowSecondsOverride = 36_600,
                    onDismiss = {},
                    lessons = listOf(sub1, sub2),
                    group = "ИС-251",
                    personalScheduleAvailable = true,
                )
            }
        }
        assertEquals(1, ui.onAllNodesWithText("Иностранный язык").fetchSemanticsNodes().size)
        ui.onNodeWithText("1204", substring = true).assertIsDisplayed()
        ui.onNodeWithText("1206", substring = true).assertIsDisplayed()
    }

    @Test
    fun calendarSheetFitsCompact320dpAtLargeFontAndSelectsDate() {
        var picked: LocalDate? = null
        ui.setContent {
            ZifraTheme(settings = UserSettings()) {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.5f)) {
                    ru.zifra42.app.core.designsystem.ZifraCalendar(
                        selectedDate = LocalDate.of(2026, 12, 24),
                        onDateSelected = { picked = it },
                        modifier = Modifier.width(320.dp),
                    )
                }
            }
        }
        ui.onNodeWithText("25").performClick()
        ui.waitForIdle()
        assertEquals(LocalDate.of(2026, 12, 25), picked)
    }
}
