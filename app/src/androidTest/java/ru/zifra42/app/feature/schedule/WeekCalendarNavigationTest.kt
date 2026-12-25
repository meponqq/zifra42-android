package ru.zifra42.app.feature.schedule

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import ru.zifra42.app.core.designsystem.ZifraTheme
import ru.zifra42.app.core.model.CollegeTime
import ru.zifra42.app.core.model.UserSettings
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class WeekCalendarNavigationTest {
    @get:Rule val ui = createComposeRule()

    @Test
    fun largeTypeOnNarrowWindowWrapsInsteadOfShrinkingTargets_andDateRemainsSelectable() {
        val today = LocalDate.of(2026, 12, 23)
        ui.setContent {
            var selected by remember { mutableStateOf(today) }
            val density = Density(LocalDensity.current.density, fontScale = 1.8f)
            CompositionLocalProvider(LocalDensity provides density) {
                ZifraTheme(settings = UserSettings()) {
                    WeekCalendar(selected, { selected = it }, Modifier.width(272.dp), today)
                }
            }
        }
        val dates = CollegeTime.calendarWeek(today).take(6)
        fun node(date: LocalDate) = ui.onNodeWithContentDescription(
            (if (date == today) "Сегодня, " else "") + CollegeTime.formatFull(date)
        )
        dates.forEach { node(it).assertIsDisplayed().assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp) }
        val first = node(dates[0]).fetchSemanticsNode().boundsInRoot
        val fourth = node(dates[3]).fetchSemanticsNode().boundsInRoot
        assertTrue("Thursday should start on the second row", fourth.top >= first.bottom - 1f)
        node(today).assertIsSelected()
        node(dates[3]).performClick().assertIsSelected()
        node(today).assertIsNotSelected()
    }

    @Test
    fun statusSurvivesWithoutSummary() {
        ui.setContent {
            ZifraTheme(settings = UserSettings()) {
                DateSelector(LocalDate.of(2026, 12, 23), {}, summaryText = null, updateLabel = "Из кэша")
            }
        }
        ui.onNodeWithText("Из кэша").assertIsDisplayed()
    }
}
