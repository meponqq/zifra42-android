package ru.zifra42.app.core.designsystem

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat
import ru.zifra42.app.core.model.ThemeMode
import ru.zifra42.app.core.model.UserSettings
import ru.zifra42.app.core.model.ZifraFont
import ru.zifra42.app.core.model.ZifraPalette

/**
 * Корневая тема Zifra 42.
 *
 * Цвета, шрифт и типографика меняются без перезапуска Activity. Настройки
 * пользователя приходят из DataStore, а системные часы и жесты остаются
 * единственным источником истины для reduce motion.
 */
@Composable
fun ZifraTheme(
    settings: UserSettings,
    content: @Composable () -> Unit,
) {
    ZifraTheme(
        themeMode = settings.themeMode,
        palette = settings.palette,
        font = settings.font,
        textScale = settings.textScale,
        animationsEnabled = settings.animationsEnabled,
        hapticsEnabled = settings.hapticsEnabled,
    ) {
        // Only the app theme owns the window. A nested gallery theme is local.
        val view = LocalView.current
        val light = LocalZifraColors.current.isLight
        if (!view.isInEditMode) {
            SideEffect {
                val window = (view.context as? Activity)?.window ?: return@SideEffect
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = light
                    isAppearanceLightNavigationBars = light
                }
            }
        }
        content()
    }
}

@Composable
fun ZifraTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    palette: ZifraPalette = ZifraPalette.GRAPHITE,
    font: ZifraFont = ZifraFont.ONEST,
    textScale: Float = 1f,
    animationsEnabled: Boolean = true,
    hapticsEnabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val tokens = ZifraColors.tokens(palette, themeMode, systemDark)
    val currentDensity = LocalDensity.current
    val perfProfile = rememberZifraPerformanceProfile(animationsEnabled)
    CompositionLocalProvider(
        LocalZifraColors provides tokens,
        LocalZifraPerformanceProfile provides perfProfile,
        LocalZifraAnimationsEnabled provides perfProfile.animationsEnabled,
        LocalZifraHapticsEnabled provides hapticsEnabled,
        LocalDensity provides Density(
            density = currentDensity.density,
            fontScale = currentDensity.fontScale * textScale.coerceIn(0.8f, 1.4f),
        ),
    ) {
        MaterialExpressiveTheme(
            colorScheme = ZifraColors.materialScheme(tokens),
            motionScheme = MotionScheme.expressive(),
            typography = ZifraTypography.build(font),
            shapes = ZifraShapes.material,
            content = content,
        )
    }
}
