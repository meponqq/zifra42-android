package ru.zifra42.app.previews

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ru.zifra42.app.core.data.DemoData
import ru.zifra42.app.core.data.LoadFailureKind
import ru.zifra42.app.core.designsystem.LocalZifraColors
import ru.zifra42.app.core.designsystem.ZifraAdaptiveScaffold
import ru.zifra42.app.core.designsystem.ZifraCalendar
import ru.zifra42.app.core.designsystem.ZifraIcons
import ru.zifra42.app.core.designsystem.ZifraNavItem
import ru.zifra42.app.core.designsystem.ZifraTheme
import ru.zifra42.app.core.model.CardDensity
import ru.zifra42.app.core.model.ThemeMode
import ru.zifra42.app.core.model.UserSettings
import ru.zifra42.app.core.model.ZifraFont
import ru.zifra42.app.core.model.ZifraPalette
import ru.zifra42.app.feature.eios.EiosScreen
import ru.zifra42.app.feature.profile.ProfileScreen
import ru.zifra42.app.feature.schedule.ScheduleCallbacks
import ru.zifra42.app.feature.schedule.ScheduleScreenContent
import ru.zifra42.app.feature.schedule.ScheduleUiState
import ru.zifra42.app.feature.schedule.ScheduleViewMode
import java.time.LocalDate

private val demoDate = LocalDate.of(2026, 12, 23)

private fun demoState(
    date: LocalDate = demoDate,
    mode: ScheduleViewMode = ScheduleViewMode.DAY,
    density: CardDensity = CardDensity.COMFORTABLE,
): ScheduleUiState {
    val day = DemoData.day("ИС-251", date, 0)
    val week = if (mode == ScheduleViewMode.WEEK) DemoData.week("ИС-251", date, 0) else null
    return ScheduleUiState(
        selectedDate = date,
        viewMode = mode,
        group = "ИС-251",
        groups = DemoData.groups,
        isDemo = true,
        day = day.takeIf { mode == ScheduleViewMode.DAY },
        dayLoading = false,
        dayUpdatedAt = "10:00",
        week = week,
        weekLoading = false,
        weekUpdatedAt = "10:00",
    )
}

@Composable
private fun Themed(
    mode: ThemeMode,
    palette: ZifraPalette = ZifraPalette.GRAPHITE,
    font: ZifraFont = ZifraFont.ONEST,
    content: @Composable () -> Unit,
) {
    ZifraTheme(themeMode = mode, palette = palette, font = font) {
        Box(
            modifier = Modifier.fillMaxSize().background(LocalZifraColors.current.background),
            content = { content() },
        )
    }
}

@Preview(name = "Home Graphite Dark 393", widthDp = 393, heightDp = 850, showBackground = true)
@Composable
fun PreviewHomeDark393() {
    Themed(ThemeMode.DARK) {
        ScheduleScreenContent(demoState(), ScheduleCallbacks(), nowMinutesOverride = 600)
    }
}

@Preview(name = "Home Graphite Light 393", widthDp = 393, heightDp = 850, showBackground = true)
@Composable
fun PreviewHomeLight393() {
    Themed(ThemeMode.LIGHT) {
        ScheduleScreenContent(demoState(), ScheduleCallbacks(), nowMinutesOverride = 600)
    }
}

@Preview(name = "Home Graphite OLED 393", widthDp = 393, heightDp = 850, showBackground = true)
@Composable
fun PreviewHomeOled393() {
    Themed(ThemeMode.AMOLED) {
        ScheduleScreenContent(demoState(), ScheduleCallbacks(), nowMinutesOverride = 650)
    }
}

@Preview(name = "Home Sapphire Dark 393", widthDp = 393, heightDp = 850, showBackground = true)
@Composable
fun PreviewHomeSapphireDark() {
    Themed(ThemeMode.DARK, ZifraPalette.SAPPHIRE) {
        ScheduleScreenContent(demoState(), ScheduleCallbacks(), nowMinutesOverride = 600)
    }
}

@Preview(name = "Home 320 font 1.0", widthDp = 320, heightDp = 840, showBackground = true)
@Composable
fun PreviewHome320() {
    Themed(ThemeMode.DARK) {
        ScheduleScreenContent(demoState(), ScheduleCallbacks(), nowMinutesOverride = 600)
    }
}

@Preview(name = "Home 360 font 1.0", widthDp = 360, heightDp = 850, showBackground = true)
@Composable
fun PreviewHome360() {
    Themed(ThemeMode.DARK) {
        ScheduleScreenContent(demoState(), ScheduleCallbacks(), nowMinutesOverride = 600)
    }
}

@Preview(name = "Home 412 font 1.0", widthDp = 412, heightDp = 850, showBackground = true)
@Composable
fun PreviewHome412() {
    Themed(ThemeMode.DARK) {
        ScheduleScreenContent(demoState(), ScheduleCallbacks(), nowMinutesOverride = 600)
    }
}

@Preview(name = "Home 432 font 1.0", widthDp = 432, heightDp = 850, showBackground = true)
@Composable
fun PreviewHome432() {
    Themed(ThemeMode.DARK) {
        ScheduleScreenContent(demoState(), ScheduleCallbacks(), nowMinutesOverride = 600)
    }
}

@Preview(name = "Home font 1.3", widthDp = 393, heightDp = 900, fontScale = 1.3f, showBackground = true)
@Composable
fun PreviewHomeFont130() {
    Themed(ThemeMode.DARK) {
        ScheduleScreenContent(demoState(), ScheduleCallbacks(), nowMinutesOverride = 600)
    }
}

@Preview(name = "Home font 2.0", widthDp = 360, heightDp = 1000, fontScale = 2.0f, showBackground = true)
@Composable
fun PreviewHomeFont200() {
    Themed(ThemeMode.LIGHT) {
        ScheduleScreenContent(demoState(), ScheduleCallbacks(), nowMinutesOverride = 600)
    }
}

@Preview(name = "Home long text", widthDp = 360, heightDp = 850, showBackground = true)
@Composable
fun PreviewHomeLongText() {
    val base = demoState()
    val day = base.day!!.copy(
        lessons = base.day.lessons.mapIndexed { index, lesson ->
            if (index == 0) lesson.copy(
                discipline = "Организация и управление проектами разработки информационных систем специального назначения",
                teacher = "Константинопольская-Верхнеуральская Мария Александровна",
                room = "учебный корпус № 3, аудитория 412",
                isSubstitution = true,
                originalDiscipline = "Проектирование информационных систем",
                originalTeacher = "Зайцев П.А.",
            ) else lesson
        },
    )
    Themed(ThemeMode.DARK) {
        ScheduleScreenContent(base.copy(day = day), ScheduleCallbacks(), nowMinutesOverride = 650)
    }
}

@Preview(name = "Home empty Sunday", widthDp = 393, heightDp = 850, showBackground = true)
@Composable
fun PreviewHomeEmpty() {
    val date = LocalDate.of(2026, 12, 27)
    val state = demoState(date)
    Themed(ThemeMode.DARK) {
        ScheduleScreenContent(state, ScheduleCallbacks(), nowMinutesOverride = 600)
    }
}

@Preview(name = "Home loading", widthDp = 393, heightDp = 850, showBackground = true)
@Composable
fun PreviewHomeLoading() {
    val state = demoState().copy(day = null, dayLoading = true, dayError = null)
    Themed(ThemeMode.DARK) {
        ScheduleScreenContent(state, ScheduleCallbacks(), nowMinutesOverride = 600)
    }
}

@Preview(name = "Home network error", widthDp = 393, heightDp = 850, showBackground = true)
@Composable
fun PreviewHomeError() {
    val state = demoState().copy(day = null, dayLoading = false, dayError = LoadFailureKind.NETWORK)
    Themed(ThemeMode.DARK) {
        ScheduleScreenContent(state, ScheduleCallbacks(), nowMinutesOverride = 600)
    }
}

@Preview(name = "Home offline cached", widthDp = 393, heightDp = 850, showBackground = true)
@Composable
fun PreviewHomeOfflineCached() {
    val base = demoState()
    val state = base.copy(
        day = base.day!!.copy(isOffline = true),
        dayError = LoadFailureKind.NETWORK,
        dayUpdatedAt = "09:58",
    )
    Themed(ThemeMode.DARK) {
        ScheduleScreenContent(state, ScheduleCallbacks(), nowMinutesOverride = 600)
    }
}

@Preview(name = "Home pending confirmation", widthDp = 393, heightDp = 850, showBackground = true)
@Composable
fun PreviewHomePending() {
    val base = demoState()
    val day = base.day!!.copy(
        lessons = emptyList(),
        dataAvailable = false,
        pendingConfirmation = true,
    )
    Themed(ThemeMode.DARK) {
        ScheduleScreenContent(base.copy(day = day), ScheduleCallbacks(), nowMinutesOverride = 600)
    }
}

@Preview(name = "Home unauthorized", widthDp = 393, heightDp = 850, showBackground = true)
@Composable
fun PreviewHomeUnauthorized() {
    val state = ScheduleUiState(
        selectedDate = demoDate,
        group = "ИС-251",
        day = null,
        dayLoading = false,
        dayError = LoadFailureKind.EIOS_REQUIRED,
    )
    Themed(ThemeMode.DARK) {
        ScheduleScreenContent(state, ScheduleCallbacks(), nowMinutesOverride = 600)
    }
}

@Preview(name = "Home week", widthDp = 393, heightDp = 850, showBackground = true)
@Composable
fun PreviewHomeWeek() {
    Themed(ThemeMode.DARK) {
        ScheduleScreenContent(
            demoState(mode = ScheduleViewMode.WEEK),
            ScheduleCallbacks(),
            nowMinutesOverride = 600,
        )
    }
}

@Preview(name = "Calendar Graphite Dark", widthDp = 393, heightDp = 620, showBackground = true)
@Composable
fun PreviewCalendarDark() {
    Themed(ThemeMode.DARK) {
        ZifraCalendar(
            selectedDate = demoDate,
            onDateSelected = {},
            today = demoDate,
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(name = "Profile Graphite Dark", widthDp = 393, heightDp = 850, showBackground = true)
@Composable
fun PreviewProfileDark() {
    Themed(ThemeMode.DARK) {
        ProfileScreen(settings = UserSettings(demoMode = true))
    }
}

@Preview(name = "Profile Graphite Light", widthDp = 393, heightDp = 850, showBackground = true)
@Composable
fun PreviewProfileLight() {
    Themed(ThemeMode.LIGHT) {
        ProfileScreen(settings = UserSettings(demoMode = true))
    }
}

@Preview(name = "Profile OLED Ruby", widthDp = 393, heightDp = 850, showBackground = true)
@Composable
fun PreviewProfileOledRuby() {
    Themed(ThemeMode.AMOLED, ZifraPalette.RUBY) {
        ProfileScreen(
            settings = UserSettings(
                themeMode = ThemeMode.AMOLED,
                palette = ZifraPalette.RUBY,
                demoMode = true,
            ),
        )
    }
}

@Preview(name = "EIOS Demo Dark", widthDp = 393, heightDp = 850, showBackground = true)
@Composable
fun PreviewEiosDark() {
    Themed(ThemeMode.DARK) {
        EiosScreen(isDemo = true)
    }
}

@Preview(name = "EIOS Demo Light", widthDp = 393, heightDp = 850, showBackground = true)
@Composable
fun PreviewEiosLight() {
    Themed(ThemeMode.LIGHT) {
        EiosScreen(isDemo = true)
    }
}

@Preview(name = "Home Tablet Rail 900", widthDp = 900, heightDp = 720, showBackground = true)
@Composable
fun PreviewHomeTabletRail900() {
    Themed(ThemeMode.DARK) {
        ZifraAdaptiveScaffold(
            items = listOf(
                ZifraNavItem("home", "Главная", ZifraIcons.Home),
                ZifraNavItem("eios", "ЭИОС", ZifraIcons.Eios),
                ZifraNavItem("profile", "Профиль", ZifraIcons.Profile),
                ZifraNavItem("gallery", "Галерея", ZifraIcons.Gallery),
            ),
            selectedKey = "home",
            onSelect = {},
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                ScheduleScreenContent(
                    state = demoState(),
                    callbacks = ScheduleCallbacks(),
                    nowMinutesOverride = 600,
                )
            }
        }
    }
}
