package ru.zifra42.app.core.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import ru.zifra42.app.core.model.ThemeMode
import ru.zifra42.app.core.model.ZifraPalette

/**
 * Семантические цвета Zifra. Компоненты используют роли, а не сырые hex-коды:
 * так палитра и тема меняются одновременно во всём приложении.
 */
@Immutable
data class ZifraColorTokens(
    val isLight: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceSelected: Color,
    val surfacePressed: Color,
    val border: Color,
    val divider: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val onAccent: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val onError: Color,
) {
    val scheduleAccent: Color
        get() = if (accent == GraphiteDark.accent || accent == GraphiteLight.accent) {
            if (isLight) Color(0xFF00658B) else Color(0xFF38BDF8)
        } else lerp(accent, textPrimary, 0.22f)
}

/** Начальная палитра Graphite из нового ТЗ. */
val GraphiteDark = ZifraColorTokens(
    isLight = false,
    background = Color(0xFF0A0A0D),
    surface = Color(0xFF141418),
    surfaceElevated = Color(0xFF1C1C21),
    surfaceSelected = Color(0xFF29292F),
    surfacePressed = Color(0xFF34343A),
    border = Color(0xFF2B2B32),
    divider = Color(0xFF242429),
    textPrimary = Color(0xFFF5F5F7),
    textSecondary = Color(0xFFA1A1AA),
    accent = Color(0xFFF2F2F5),
    onAccent = Color(0xFF111114),
    success = Color(0xFF34D399),
    warning = Color(0xFFF5B942),
    error = Color(0xFFFF788A),
    onError = Color(0xFF21090D),
)

val GraphiteLight = ZifraColorTokens(
    isLight = true,
    background = Color(0xFFF4F4F6),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFF8F8FA),
    surfaceSelected = Color(0xFFE7E7ED),
    surfacePressed = Color(0xFFDEDEE6),
    border = Color(0xFFD6D6DF),
    divider = Color(0xFFE5E5EB),
    textPrimary = Color(0xFF161619),
    textSecondary = Color(0xFF5F5F6B),
    accent = Color(0xFF18181B),
    onAccent = Color(0xFFFFFFFF),
    success = Color(0xFF047857),
    warning = Color(0xFF946200),
    error = Color(0xFFC81E3F),
    onError = Color(0xFFFFFFFF),
)

private data class PaletteSeed(
    val palette: ZifraPalette,
    val dark: ZifraColorTokens,
    val light: ZifraColorTokens,
)

private val seeds = listOf(
    PaletteSeed(
        palette = ZifraPalette.OBSIDIAN,
        dark = GraphiteDark.copy(
            background = Color(0xFF030405),
            surface = Color(0xFF0C0E12),
            surfaceElevated = Color(0xFF12151B),
            surfaceSelected = Color(0xFF1E242D),
            surfacePressed = Color(0xFF2A323E),
            border = Color(0xFF242B35),
            divider = Color(0xFF1A2028),
            textPrimary = Color(0xFFF5F7FA),
            textSecondary = Color(0xFFA6AFBC),
            accent = Color(0xFF38BDF8),
            onAccent = Color(0xFF041B26),
        ),
        light = GraphiteLight.copy(
            background = Color(0xFFF3F7FB),
            surface = Color(0xFFFFFFFF),
            surfaceElevated = Color(0xFFF8FBFE),
            surfaceSelected = Color(0xFFDCEAF5),
            surfacePressed = Color(0xFFCEE0EF),
            border = Color(0xFFCFDDE9),
            divider = Color(0xFFE1EAF1),
            textPrimary = Color(0xFF101820),
            textSecondary = Color(0xFF506171),
            accent = Color(0xFF0369A1),
            onAccent = Color(0xFFFFFFFF),
        ),
    ),
    PaletteSeed(
        palette = ZifraPalette.SAPPHIRE,
        dark = GraphiteDark.copy(
            background = Color(0xFF070916),
            surface = Color(0xFF101425),
            surfaceElevated = Color(0xFF161B30),
            surfaceSelected = Color(0xFF202843),
            surfacePressed = Color(0xFF2B3558),
            border = Color(0xFF27304B),
            divider = Color(0xFF1B2138),
            textPrimary = Color(0xFFF2F4FF),
            textSecondary = Color(0xFFA8B0D0),
            accent = Color(0xFF7C8CFF),
            onAccent = Color(0xFF0B0F26),
        ),
        light = GraphiteLight.copy(
            background = Color(0xFFF5F6FC),
            surface = Color(0xFFFFFFFF),
            surfaceElevated = Color(0xFFF9FAFF),
            surfaceSelected = Color(0xFFE3E6FA),
            surfacePressed = Color(0xFFD5DAF5),
            border = Color(0xFFD2D7EC),
            divider = Color(0xFFE4E7F3),
            textPrimary = Color(0xFF12152B),
            textSecondary = Color(0xFF555D7F),
            accent = Color(0xFF4338CA),
            onAccent = Color(0xFFFFFFFF),
        ),
    ),
    PaletteSeed(palette = ZifraPalette.GRAPHITE, dark = GraphiteDark, light = GraphiteLight),
    PaletteSeed(
        palette = ZifraPalette.EMERALD,
        dark = GraphiteDark.copy(
            background = Color(0xFF04100D),
            surface = Color(0xFF0B1915),
            surfaceElevated = Color(0xFF10231D),
            surfaceSelected = Color(0xFF18352B),
            surfacePressed = Color(0xFF20463A),
            border = Color(0xFF214235),
            divider = Color(0xFF163227),
            textPrimary = Color(0xFFF0FBF6),
            textSecondary = Color(0xFF9FBCB1),
            accent = Color(0xFF2DD4BF),
            onAccent = Color(0xFF032A25),
        ),
        light = GraphiteLight.copy(
            background = Color(0xFFF2FAF7),
            surface = Color(0xFFFFFFFF),
            surfaceElevated = Color(0xFFF7FDFA),
            surfaceSelected = Color(0xFFDDF2EA),
            surfacePressed = Color(0xFFC8E9DE),
            border = Color(0xFFC9E3D8),
            divider = Color(0xFFDDEBE5),
            textPrimary = Color(0xFF0D1F19),
            textSecondary = Color(0xFF4D6860),
            accent = Color(0xFF0F766E),
            onAccent = Color(0xFFFFFFFF),
        ),
    ),
    PaletteSeed(
        palette = ZifraPalette.TERRACOTTA,
        dark = GraphiteDark.copy(
            background = Color(0xFF100A06),
            surface = Color(0xFF1B130E),
            surfaceElevated = Color(0xFF251912),
            surfaceSelected = Color(0xFF3A2519),
            surfacePressed = Color(0xFF4D3223),
            border = Color(0xFF432D20),
            divider = Color(0xFF2F2118),
            textPrimary = Color(0xFFFFF7F0),
            textSecondary = Color(0xFFC4AC9A),
            accent = Color(0xFFFB923C),
            onAccent = Color(0xFF2A1204),
        ),
        light = GraphiteLight.copy(
            background = Color(0xFFFCF6F1),
            surface = Color(0xFFFFFFFF),
            surfaceElevated = Color(0xFFFFF9F5),
            surfaceSelected = Color(0xFFF8E5D8),
            surfacePressed = Color(0xFFF1D8C6),
            border = Color(0xFFEDD4C1),
            divider = Color(0xFFF2E3D8),
            textPrimary = Color(0xFF25150D),
            textSecondary = Color(0xFF775E4E),
            accent = Color(0xFFC2410C),
            onAccent = Color(0xFFFFFFFF),
        ),
    ),
    PaletteSeed(
        palette = ZifraPalette.RUBY,
        dark = GraphiteDark.copy(
            background = Color(0xFF110609),
            surface = Color(0xFF1B0D12),
            surfaceElevated = Color(0xFF241118),
            surfaceSelected = Color(0xFF381B25),
            surfacePressed = Color(0xFF4A2431),
            border = Color(0xFF43222E),
            divider = Color(0xFF2D1820),
            textPrimary = Color(0xFFFFF3F5),
            textSecondary = Color(0xFFC9A7AF),
            accent = Color(0xFFFB7185),
            onAccent = Color(0xFF2E0711),
        ),
        light = GraphiteLight.copy(
            background = Color(0xFFFDF4F5),
            surface = Color(0xFFFFFFFF),
            surfaceElevated = Color(0xFFFFF8F9),
            surfaceSelected = Color(0xFFF8DFE4),
            surfacePressed = Color(0xFFF1D1D8),
            border = Color(0xFFEECBD2),
            divider = Color(0xFFF3E0E4),
            textPrimary = Color(0xFF261014),
            textSecondary = Color(0xFF775761),
            accent = Color(0xFFBE123C),
            onAccent = Color(0xFFFFFFFF),
        ),
    ),
)

object ZifraColors {
    fun tokens(
        palette: ZifraPalette,
        mode: ThemeMode,
        systemDark: Boolean = false,
    ): ZifraColorTokens {
        val seed = seeds.first { it.palette == palette }
        val dark = when (mode) {
            ThemeMode.SYSTEM -> systemDark
            ThemeMode.LIGHT -> false
            ThemeMode.DARK, ThemeMode.AMOLED -> true
        }
        val base = if (dark) seed.dark else seed.light
        return if (mode == ThemeMode.AMOLED) {
            base.copy(background = Color.Black)
        } else {
            base
        }
    }

    fun materialScheme(tokens: ZifraColorTokens): ColorScheme =
        if (tokens.isLight) {
            lightColorScheme(
                primary = tokens.accent,
                onPrimary = tokens.onAccent,
                primaryContainer = tokens.surfaceSelected,
                onPrimaryContainer = tokens.textPrimary,
                secondary = tokens.accent,
                onSecondary = tokens.onAccent,
                secondaryContainer = tokens.surfaceSelected,
                onSecondaryContainer = tokens.textPrimary,
                tertiary = tokens.accent,
                onTertiary = tokens.onAccent,
                background = tokens.background,
                onBackground = tokens.textPrimary,
                surface = tokens.surface,
                onSurface = tokens.textPrimary,
                surfaceVariant = tokens.surfaceElevated,
                onSurfaceVariant = tokens.textSecondary,
                outline = tokens.border,
                outlineVariant = tokens.divider,
                error = tokens.error,
                onError = tokens.onError,
                errorContainer = tokens.surfaceElevated,
                onErrorContainer = tokens.error,
                surfaceTint = Color.Transparent,
                scrim = Color.Black,
                inverseSurface = tokens.textPrimary,
                inverseOnSurface = tokens.background,
                inversePrimary = tokens.accent,
                surfaceContainerLowest = tokens.background,
                surfaceContainerLow = tokens.surface,
                surfaceContainer = tokens.surface,
                surfaceContainerHigh = tokens.surfaceElevated,
                surfaceContainerHighest = tokens.surfaceSelected,
            )
        } else {
            darkColorScheme(
                primary = tokens.accent,
                onPrimary = tokens.onAccent,
                primaryContainer = tokens.surfaceSelected,
                onPrimaryContainer = tokens.textPrimary,
                secondary = tokens.accent,
                onSecondary = tokens.onAccent,
                secondaryContainer = tokens.surfaceSelected,
                onSecondaryContainer = tokens.textPrimary,
                tertiary = tokens.accent,
                onTertiary = tokens.onAccent,
                background = tokens.background,
                onBackground = tokens.textPrimary,
                surface = tokens.surface,
                onSurface = tokens.textPrimary,
                surfaceVariant = tokens.surfaceElevated,
                onSurfaceVariant = tokens.textSecondary,
                outline = tokens.border,
                outlineVariant = tokens.divider,
                error = tokens.error,
                onError = tokens.onError,
                errorContainer = tokens.surfaceElevated,
                onErrorContainer = tokens.error,
                surfaceTint = Color.Transparent,
                scrim = Color.Black,
                inverseSurface = tokens.textPrimary,
                inverseOnSurface = tokens.background,
                inversePrimary = tokens.accent,
                surfaceContainerLowest = tokens.background,
                surfaceContainerLow = tokens.surface,
                surfaceContainer = tokens.surface,
                surfaceContainerHigh = tokens.surfaceElevated,
                surfaceContainerHighest = tokens.surfaceSelected,
            )
        }
}

val LocalZifraColors = staticCompositionLocalOf { GraphiteDark }
