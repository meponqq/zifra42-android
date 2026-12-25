package ru.zifra42.app.core.designsystem

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import ru.zifra42.app.core.model.CustomBackgroundConfig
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
        customBackground = settings.customBackground,
        customAccentHex = settings.customAccentHex,
        dynamicColorEnabled = settings.dynamicColorEnabled,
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
    customBackground: CustomBackgroundConfig = CustomBackgroundConfig(),
    customAccentHex: String? = null,
    dynamicColorEnabled: Boolean = false,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val context = LocalContext.current
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
    }
    val tokens = if (dynamicColorEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val dynamicScheme = if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        ZifraColors.fromDynamicScheme(
            scheme = dynamicScheme,
            isLight = !darkTheme,
            amoled = themeMode == ThemeMode.AMOLED,
            customAccentHex = customAccentHex,
        )
    } else {
        ZifraColors.tokens(palette, themeMode, systemDark, customAccentHex)
    }
    val currentDensity = LocalDensity.current
    val perfProfile = rememberZifraPerformanceProfile(animationsEnabled)
    val inInspection = LocalInspectionMode.current
    val validBackground by produceState(
        initialValue = if (customBackground.active) customBackground else CustomBackgroundConfig(),
        key1 = customBackground,
        key2 = inInspection,
    ) {
        value = if (!customBackground.active) {
            CustomBackgroundConfig()
        } else if (inInspection) {
            customBackground
        } else {
            val exists = withContext(Dispatchers.IO) { File(customBackground.path).isFile }
            if (exists) customBackground else CustomBackgroundConfig()
        }
    }
    val colorScheme = remember(tokens) { ZifraColors.materialScheme(tokens) }
    val typography = remember(font) { ZifraTypography.build(font) }
    CompositionLocalProvider(
        LocalZifraColors provides tokens,
        LocalZifraBackground provides validBackground,
        LocalZifraPerformanceProfile provides perfProfile,
        LocalZifraAnimationsEnabled provides perfProfile.animationsEnabled,
        LocalZifraHapticsEnabled provides hapticsEnabled,
        LocalDensity provides Density(
            density = currentDensity.density,
            fontScale = currentDensity.fontScale * textScale.coerceIn(0.8f, 1.4f),
        ),
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.standard(),
            typography = typography,
            shapes = ZifraShapes.material,
            content = content,
        )
    }
}
