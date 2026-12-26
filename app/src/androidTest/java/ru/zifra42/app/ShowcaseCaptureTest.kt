package ru.zifra42.app

import android.graphics.Bitmap
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import ru.zifra42.app.core.data.DemoData
import ru.zifra42.app.core.designsystem.ZifraAdaptiveScaffold
import ru.zifra42.app.core.designsystem.ZifraIcons
import ru.zifra42.app.core.designsystem.ZifraNavItem
import ru.zifra42.app.core.designsystem.ZifraTheme
import ru.zifra42.app.core.model.BackgroundScaleMode
import ru.zifra42.app.core.model.CustomBackgroundConfig
import ru.zifra42.app.core.model.ThemeMode
import ru.zifra42.app.core.model.UserSettings
import ru.zifra42.app.core.model.ZifraPalette
import ru.zifra42.app.feature.eios.EiosScreen
import ru.zifra42.app.feature.materials.MaterialSource
import ru.zifra42.app.feature.materials.MaterialViewerScreen
import ru.zifra42.app.feature.profile.ProfileScreen
import ru.zifra42.app.feature.schedule.BellsSheet
import ru.zifra42.app.feature.schedule.ScheduleCallbacks
import ru.zifra42.app.feature.schedule.ScheduleScreenContent
import ru.zifra42.app.feature.schedule.ScheduleUiState
import ru.zifra42.app.feature.schedule.ScheduleViewMode
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class ShowcaseCaptureTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val navItems = listOf(
        ZifraNavItem("home", "Главная", ZifraIcons.Home),
        ZifraNavItem("eios", "ЭИОС", ZifraIcons.Eios),
        ZifraNavItem("profile", "Профиль", ZifraIcons.Profile),
    )

    private fun writePng(name: String, raw: Bitmap) {
        val soft = if (raw.config == Bitmap.Config.HARDWARE) {
            raw.copy(Bitmap.Config.ARGB_8888, false)
        } else {
            raw
        }
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        context.openFileOutput(name, 0).use { out ->
            check(soft.compress(Bitmap.CompressFormat.PNG, 100, out)) { "PNG compress failed for $name" }
            out.flush()
        }
        val len = context.getFileStreamPath(name).length()
        check(len > 1000L) { "Empty PNG written for $name ($len B)" }
    }

    private fun saveRoot(name: String) {
        composeRule.waitForIdle()
        Thread.sleep(300)
        writePng(name, composeRule.onRoot().captureToImage().asAndroidBitmap())
    }

    private fun saveWindow(name: String) {
        composeRule.waitForIdle()
        Thread.sleep(500)
        val shot = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
            ?: error("takeScreenshot() returned null for $name")
        writePng(name, shot)
    }

    private fun scheduleState(
        mode: ScheduleViewMode = ScheduleViewMode.DAY,
        date: LocalDate = LocalDate.of(2026, 12, 24),
    ): ScheduleUiState {
        return ScheduleUiState(
            selectedDate = date,
            viewMode = mode,
            group = "ИС-251",
            groups = DemoData.groups,
            isDemo = true,
            day = DemoData.day("ИС-251", date, 0),
            dayLoading = false,
            dayUpdatedAt = "09:15",
            week = DemoData.week("ИС-251", date, 0),
            weekLoading = false,
            weekUpdatedAt = "09:15",
        )
    }

    private fun createSyntheticWallpaper(): java.io.File {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val dir = java.io.File(context.filesDir, "custom_bg").apply { mkdirs() }
        val file = java.io.File(dir, "showcase_wallpaper.png")
        val bmp = Bitmap.createBitmap(720, 1280, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        paint.shader = android.graphics.LinearGradient(
            0f,
            0f,
            720f,
            1280f,
            intArrayOf(
                0xFF1D3557.toInt(),
                0xFF457B9D.toInt(),
                0xFFE07A5F.toInt(),
                0xFF3D405B.toInt(),
            ),
            floatArrayOf(0f, 0.35f, 0.68f, 1f),
            android.graphics.Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, 720f, 1280f, paint)
        paint.shader = null
        paint.color = 0x66F4F1DE
        canvas.drawCircle(540f, 340f, 220f, paint)
        paint.color = 0x55A8DADC
        canvas.drawCircle(160f, 880f, 260f, paint)
        file.outputStream().use { out ->
            check(bmp.compress(Bitmap.CompressFormat.PNG, 95, out))
            out.flush()
        }
        bmp.recycle()
        return file
    }

    @Test
    fun dayBeforeDuringAndAfterClass() {
        var minute by mutableStateOf(333)
        val state = scheduleState(date = LocalDate.of(2026, 12, 25))
        val settings = UserSettings(
            demoMode = true, onboardingCompleted = true, group = state.group,
            themeMode = ThemeMode.DARK, palette = ZifraPalette.GRAPHITE,
        )
        composeRule.setContent {
            ZifraTheme(settings = settings) {
                CompositionLocalProvider(LocalInspectionMode provides true) {
                    ZifraAdaptiveScaffold(items = navItems, selectedKey = "home", onSelect = {}) { padding ->
                        ScheduleScreenContent(
                            state = state, callbacks = ScheduleCallbacks(),
                            modifier = Modifier.fillMaxSize().padding(padding), nowMinutesOverride = minute,
                        )
                    }
                }
            }
        }
        composeRule.onNodeWithText("Математический анализ").assertExists()
        composeRule.onNodeWithText("Спортзал", substring = true).assertExists()
        composeRule.onNodeWithText("Каб. Спортзал", substring = true).assertDoesNotExist()
        saveRoot("day-before.png")
        composeRule.runOnIdle { minute = 615 }
        composeRule.onNodeWithText("Ещё 55\u00A0мин").assertExists()
        composeRule.onNodeWithText("Прошедшие пары · 1").performClick()
        composeRule.onNodeWithText("Математический анализ").assertExists()
        composeRule.onNodeWithText("Скрыть прошедшие").performClick()
        composeRule.runOnIdle { minute = 670 }
        composeRule.onNodeWithText("Ещё 55\u00A0мин").assertDoesNotExist()
        saveRoot("day-gap.png")
        composeRule.runOnIdle { minute = 870 }
        composeRule.onNodeWithText("Прошедшие пары · 3").assertExists()
        saveRoot("day-finished.png")
    }

    @Test
    fun captureAllRealDemoScreens() {
        var screenKey by mutableStateOf("home")
        var settings by mutableStateOf(
            UserSettings(
                demoMode = true,
                onboardingCompleted = true,
                group = "ИС-251",
                themeMode = ThemeMode.DARK,
                palette = ZifraPalette.GRAPHITE,
            ),
        )
        var schedule by mutableStateOf(scheduleState(ScheduleViewMode.DAY))
        var showBells by mutableStateOf(false)
        var bellsMinutes by mutableStateOf(615)
        var showPdf by mutableStateOf(false)
        var inProfileSubScreen by mutableStateOf(false)
        var notifGranted by mutableStateOf(true)

        composeRule.setContent {
            ZifraTheme(settings = settings) {
                CompositionLocalProvider(LocalInspectionMode provides true) {
                    if (showPdf) {
                        MaterialViewerScreen(
                            source = MaterialSource.Asset(
                                path = "demo/lecture_04.pdf",
                                displayName = "Лекция 4. Компьютерные сети.pdf",
                            ),
                            onClose = {},
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        ZifraAdaptiveScaffold(
                            items = navItems,
                            selectedKey = when (screenKey) {
                                "eios" -> "eios"
                                "profile" -> "profile"
                                else -> "home"
                            },
                            showBottomNavigation = screenKey != "profile" || !inProfileSubScreen,
                            onSelect = {},
                        ) { innerPadding ->
                            when (screenKey) {
                                "home" -> ScheduleScreenContent(
                                    state = schedule,
                                    callbacks = ScheduleCallbacks(),
                                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                                    nowMinutesOverride = 615,
                                )
                                "eios" -> EiosScreen(
                                    isDemo = true,
                                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                                )
                                "profile" -> ProfileScreen(
                                    settings = settings,
                                    notificationsGranted = notifGranted,
                                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                                    onSubScreenChange = { inProfileSubScreen = it },
                                )
                            }
                        }
                        if (showBells) {
                            BellsSheet(
                                nowMinutes = bellsMinutes,
                                onDismiss = {},
                                lessons = schedule.day?.lessons.orEmpty(),
                                group = "ИС-251",
                                isToday = true,
                                nowSecondsOverride = bellsMinutes * 60 + 22,
                            )
                        }
                    }
                }
            }
        }

        // 1. Default Graphite Dark (Day) - verify no "Демо" clutter on working screens
        composeRule.onNodeWithText("Демо", substring = true, ignoreCase = true).assertDoesNotExist()
        saveRoot("home-dark.png")
        composeRule.runOnIdle {
            settings = settings.copy(font = ru.zifra42.app.core.model.ZifraFont.INTER)
        }
        saveRoot("home-inter.png")
        composeRule.runOnIdle {
            settings = settings.copy(font = ru.zifra42.app.core.model.ZifraFont.ONEST)
        }

        // 2. Schedule Week Dark (Graphite default)
        composeRule.runOnIdle { schedule = scheduleState(ScheduleViewMode.WEEK) }
        saveRoot("schedule-week-dark.png")

        // 3. Theme variations (Stone, Sage, Light, AMOLED) on clean Day view
        composeRule.runOnIdle {
            schedule = scheduleState(ScheduleViewMode.DAY)
            settings = settings.copy(themeMode = ThemeMode.DARK, palette = ZifraPalette.STONE)
        }
        saveRoot("home-stone.png")

        composeRule.runOnIdle {
            settings = settings.copy(themeMode = ThemeMode.DARK, palette = ZifraPalette.EMERALD)
        }
        saveRoot("home-sage.png")

        composeRule.runOnIdle {
            settings = settings.copy(themeMode = ThemeMode.LIGHT, palette = ZifraPalette.GRAPHITE)
        }
        saveRoot("home-light.png")

        composeRule.runOnIdle {
            settings = settings.copy(themeMode = ThemeMode.AMOLED, palette = ZifraPalette.GRAPHITE)
        }
        saveRoot("home-amoled.png")

        composeRule.runOnIdle {
            settings = settings.copy(themeMode = ThemeMode.DARK, palette = ZifraPalette.SAPPHIRE)
        }
        saveRoot("home-catppuccin.png")

        composeRule.runOnIdle {
            settings = settings.copy(themeMode = ThemeMode.DARK, palette = ZifraPalette.RUBY)
        }
        saveRoot("home-rosepine.png")

        // Back to default Graphite Dark for remaining captures
        composeRule.runOnIdle {
            settings = settings.copy(themeMode = ThemeMode.DARK, palette = ZifraPalette.GRAPHITE)
            bellsMinutes = 615
            showBells = true
        }
        // 4. Bells Sheet modal: active lesson (10:15) and big break (11:25)
        saveWindow("bells-sheet.png")
        composeRule.runOnIdle { bellsMinutes = 685 }
        saveWindow("bells-sheet-break.png")
        composeRule.runOnIdle { showBells = false }

        // 5. EIOS main (verify no "демо" pill)
        composeRule.runOnIdle { screenKey = "eios" }
        composeRule.onNodeWithText("демо", substring = true, ignoreCase = true).assertDoesNotExist()
        saveRoot("eios-dark.png")

        // 6. EIOS Analytics dynamics tab
        composeRule.onNodeWithText("Аналитика успеваемости").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Динамика").performScrollTo().performClick()
        composeRule.waitForIdle()
        runCatching {
            composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Всего:", substring = true))
            composeRule.waitForIdle()
        }
        saveRoot("eios-analytics-dark.png")

        // 6b. EIOS Tasks tab
        try {
            composeRule.onNodeWithText("Задания").performClick()
        } catch (_: Throwable) {
            // Keep screen if tab selector differs
        }
        saveRoot("eios-tasks-dark.png")

        // 7. Profile, Appearance & Notifications (3 real tabs)
        composeRule.runOnIdle {
            screenKey = "profile"
            settings = settings.copy(
                deliveryMode = ru.zifra42.app.core.model.NotificationDeliveryMode.APP_AND_TELEGRAM,
                liveLessonNotification = true,
            )
        }
        saveRoot("profile-dark.png")
        try {
            composeRule.onNodeWithText("Оформление и тема").performScrollTo().performClick()
            saveRoot("profile-appearance.png")
            composeRule.onNodeWithContentDescription("Назад в профиль").performClick()
        } catch (_: Throwable) {
            // Keep screen if layout already navigated
        }
        composeRule.onNodeWithText("Уведомления").performScrollTo().performClick()
        composeRule.waitForIdle()
        saveRoot("settings-notifications.png")
        composeRule.runOnIdle { notifGranted = false }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Включите уведомления на телефоне").assertExists()
        saveRoot("settings-notifications-gate.png")
        composeRule.runOnIdle { notifGranted = true }
        composeRule.waitForIdle()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Предпросмотр уведомлений"))
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Предпросмотр уведомлений").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Сводка").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("TG").performClick()
        composeRule.waitForIdle()
        Thread.sleep(250)
        saveRoot("settings-notifications-tg.png")

        // 7b. Widgets Studio subscreen
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasContentDescription("Назад в профиль"))
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Назад в профиль").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Виджет расписания").performScrollTo().performClick()
        composeRule.waitForIdle()
        saveRoot("profile-widgets.png")
        composeRule.onNodeWithContentDescription("Назад в профиль").performClick()

        // 8. Custom photo background verification (Home + Appearance preview)
        val wallpaper = createSyntheticWallpaper()
        composeRule.runOnIdle {
            showBells = false
            screenKey = "home"
            schedule = scheduleState(ScheduleViewMode.DAY)
            settings = settings.copy(
                themeMode = ThemeMode.DARK,
                palette = ZifraPalette.GRAPHITE,
                customBackground = CustomBackgroundConfig(
                    path = wallpaper.absolutePath,
                    isGif = false,
                    scaleMode = BackgroundScaleMode.CROP,
                    zoom = 1.15f,
                    blurDp = 8f,
                    dimAlpha = 0.70f,
                ),
            )
        }
        Thread.sleep(600)
        saveRoot("custom-bg-home.png")

        composeRule.runOnIdle {
            screenKey = "profile"
            settings = settings.copy(customBackground = CustomBackgroundConfig())
        }
        try {
            composeRule.onNodeWithContentDescription("Назад в профиль").performClick()
        } catch (_: Throwable) {
            // Already on Profile hub
        }
        try {
            composeRule.onNodeWithText("Оформление и тема").performScrollTo().performClick()
            composeRule.runOnIdle {
                settings = settings.copy(
                    customBackground = CustomBackgroundConfig(
                        path = wallpaper.absolutePath,
                        isGif = false,
                        scaleMode = BackgroundScaleMode.CROP,
                        zoom = 1.15f,
                        blurDp = 8f,
                        dimAlpha = 0.70f,
                        glassCards = true,
                        imageLuminance = 0.34f,
                        extractedAccents = listOf("#E07A5F", "#457B9D", "#9ECE6A"),
                    ),
                )
            }
            Thread.sleep(600)
            try {
                composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Редактор обоев"))
                composeRule.waitForIdle()
                composeRule.onNodeWithText("Редактор обоев").performClick()
                Thread.sleep(500)
            } catch (_: Throwable) {
                // Capture current appearance view if editor button unreachable
            }
            Thread.sleep(300)
            saveRoot("custom-bg-appearance.png")
        } catch (_: Throwable) {
            // Leave profile captures intact if navigation skips
        }
        composeRule.runOnIdle { settings = settings.copy(customBackground = CustomBackgroundConfig()) }
        wallpaper.delete()

        // 8b. Real GIF89a import verification (magic bytes, bounds, animated flag, luminance, accent extraction)
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val gifFile = java.io.File(ctx.cacheDir, "tiny_anim_test.gif")
        // Pillow-generated valid 16x16 2-frame looping GIF89a (sky blue #3880FF / coral #FF7A59)
        gifFile.writeBytes(
            android.util.Base64.decode(
                "R0lGODlhEAAQAIEAADiA/wAAAAAAAAAAACH/C05FVFNDQVBFMi4wAwEAAAAh+QQADAAAACwAAAAAEAAQAAAIHQABCBxIsKDBgwgTKlzIsKHDhxAjSpxIsaLFgQEBACH5BAEMAAEALAAAAAAQABAAgf96WQAAAAAAAAAAAAgdAAEIHEiwoMGDCBMqXMiwocOHECNKnEixosWBAQEAOw==",
                android.util.Base64.DEFAULT,
            ),
        )
        val gifSaved = kotlinx.coroutines.runBlocking {
            ru.zifra42.app.core.storage.CustomBackgroundStorage.importFromUri(
                ctx,
                android.net.Uri.fromFile(gifFile),
            ).getOrThrow()
        }
        check(gifSaved.isAnimated) { "GIF89a must be detected as animated" }
        check(gifSaved.imageLuminance in 0f..1f) { "Unexpected luminance: ${gifSaved.imageLuminance}" }
        check(gifSaved.extractedAccents.isNotEmpty()) { "Expected extracted accents from blue/orange GIF" }
        kotlinx.coroutines.runBlocking { ru.zifra42.app.core.storage.CustomBackgroundStorage.clear(ctx) }
        gifFile.delete()

        // 9. PDF Material Viewer
        composeRule.runOnIdle { showPdf = true }
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodes(hasContentDescription("Страница документа", substring = true))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
        saveRoot("material-viewer-page1.png")
    }
}
