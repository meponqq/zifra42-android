package ru.zifra42.app.core.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import ru.zifra42.app.core.model.ThemeMode
import ru.zifra42.app.core.model.ZifraPalette

/**
 * Semantic colors for Zifra 42 based on 6 curated palettes
 * (Graphite, Stone, Sage, Ember, Rose Pine, Catppuccin).
 * Backgrounds, surfaces, accents, and status tones stay harmonized in luminance.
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
    val isMonochrome: Boolean = false,
) {
    val scheduleAccent: Color
        get() = accent
}

/** Linear Noir (default monochrome precision). */
val GraphiteDark = ZifraColorTokens(
    isLight = false,
    background = Color(0xFF09090B),
    surface = Color(0xFF131317),
    surfaceElevated = Color(0xFF1B1B21),
    surfaceSelected = Color(0xFF26262E),
    surfacePressed = Color(0xFF32323C),
    border = Color(0xFF22222A),
    divider = Color(0xFF1E1E26),
    textPrimary = Color(0xFFF4F4F5),
    textSecondary = Color(0xFFA1A1AA),
    accent = Color(0xFFF4F4F5),
    onAccent = Color(0xFF09090B),
    success = Color(0xFF4CC39B),
    warning = Color(0xFFFCD34D),
    error = Color(0xFFFDA4AF),
    onError = Color(0xFF2A0911),
    isMonochrome = true,
)

val GraphiteLight = ZifraColorTokens(
    isLight = true,
    background = Color(0xFFEFEFF3),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFE7E7EE),
    surfaceSelected = Color(0xFFDCDCE6),
    surfacePressed = Color(0xFFCFCFD9),
    border = Color(0xFFD4D4DF),
    divider = Color(0xFFE2E2EC),
    textPrimary = Color(0xFF141417),
    textSecondary = Color(0xFF52525E),
    accent = Color(0xFF18181B),
    onAccent = Color(0xFFFFFFFF),
    success = Color(0xFF0F766E),
    warning = Color(0xFF9A5B00),
    error = Color(0xFFBE123C),
    onError = Color(0xFFFFFFFF),
    isMonochrome = true,
)

private data class PaletteSeed(
    val palette: ZifraPalette,
    val dark: ZifraColorTokens,
    val light: ZifraColorTokens,
)

private val seeds = listOf(
    // Graphite (default): crisp achromatic monochrome.
    PaletteSeed(palette = ZifraPalette.GRAPHITE, dark = GraphiteDark, light = GraphiteLight),
    // Stone: warm charcoal monochrome with sand accent.
    PaletteSeed(
        palette = ZifraPalette.STONE,
        dark = ZifraColorTokens(
            isLight = false,
            background = Color(0xFF0C0B0A),
            surface = Color(0xFF161513),
            surfaceElevated = Color(0xFF201E1B),
            surfaceSelected = Color(0xFF2B2824),
            surfacePressed = Color(0xFF37332E),
            border = Color(0xFF262320),
            divider = Color(0xFF201D1A),
            textPrimary = Color(0xFFF5F2ED),
            textSecondary = Color(0xFFACA69D),
            accent = Color(0xFFE6D8C5),
            onAccent = Color(0xFF151310),
            success = Color(0xFF7FD1A0),
            warning = Color(0xFFF0C76E),
            error = Color(0xFFF296A4),
            onError = Color(0xFF280B10),
            isMonochrome = true,
        ),
        light = ZifraColorTokens(
            isLight = true,
            background = Color(0xFFEDE9E2),
            surface = Color(0xFFFFFFFF),
            surfaceElevated = Color(0xFFE8E3DB),
            surfaceSelected = Color(0xFFDCD5CA),
            surfacePressed = Color(0xFFCFC6B8),
            border = Color(0xFFD3CBBF),
            divider = Color(0xFFE2DBD0),
            textPrimary = Color(0xFF1A1815),
            textSecondary = Color(0xFF544E46),
            accent = Color(0xFF4F453A),
            onAccent = Color(0xFFFFFFFF),
            success = Color(0xFF1D6B4F),
            warning = Color(0xFF945800),
            error = Color(0xFFB81D3E),
            onError = Color(0xFFFFFFFF),
            isMonochrome = true,
        ),
    ),
    // Sage (EMERALD enum ID kept for DataStore compatibility): calm muted green on dark neutral base.
    PaletteSeed(
        palette = ZifraPalette.EMERALD,
        dark = ZifraColorTokens(
            isLight = false,
            background = Color(0xFF0A0D0B),
            surface = Color(0xFF131715),
            surfaceElevated = Color(0xFF1B211E),
            surfaceSelected = Color(0xFF252D29),
            surfacePressed = Color(0xFF313B36),
            border = Color(0xFF222925),
            divider = Color(0xFF1C221F),
            textPrimary = Color(0xFFF2F5F3),
            textSecondary = Color(0xFFA3ADA7),
            accent = Color(0xFF86CFA9),
            onAccent = Color(0xFF0A1711),
            success = Color(0xFF7AD9A8),
            warning = Color(0xFFEBCB8B),
            error = Color(0xFFF59AA8),
            onError = Color(0xFF280B12),
        ),
        light = ZifraColorTokens(
            isLight = true,
            background = Color(0xFFECF1EE),
            surface = Color(0xFFFFFFFF),
            surfaceElevated = Color(0xFFE4ECE7),
            surfaceSelected = Color(0xFFD7E3DC),
            surfacePressed = Color(0xFFC8D7CE),
            border = Color(0xFFCBD7D0),
            divider = Color(0xFFDDE6E0),
            textPrimary = Color(0xFF141C18),
            textSecondary = Color(0xFF48574F),
            accent = Color(0xFF1D644B),
            onAccent = Color(0xFFFFFFFF),
            success = Color(0xFF146B4E),
            warning = Color(0xFF945800),
            error = Color(0xFFB81D3E),
            onError = Color(0xFFFFFFFF),
        ),
    ),
    // Raycast Ember: warm obsidian-charcoal with coral-ember accent.
    PaletteSeed(
        palette = ZifraPalette.TERRACOTTA,
        dark = ZifraColorTokens(
            isLight = false,
            background = Color(0xFF121011),
            surface = Color(0xFF1B1819),
            surfaceElevated = Color(0xFF252022),
            surfaceSelected = Color(0xFF322A2D),
            surfacePressed = Color(0xFF40363A),
            border = Color(0xFF2E272A),
            divider = Color(0xFF272124),
            textPrimary = Color(0xFFF6F1EE),
            textSecondary = Color(0xFFB8ACA8),
            accent = Color(0xFFFF917A),
            onAccent = Color(0xFF260D09),
            success = Color(0xFF8FD19A),
            warning = Color(0xFFF4C97A),
            error = Color(0xFFFF8095),
            onError = Color(0xFF2B0B12),
        ),
        light = ZifraColorTokens(
            isLight = true,
            background = Color(0xFFF2ECE8),
            surface = Color(0xFFFFFFFF),
            surfaceElevated = Color(0xFFEDE4DF),
            surfaceSelected = Color(0xFFE4D6CF),
            surfacePressed = Color(0xFFD8C5BC),
            border = Color(0xFFD9C9C1),
            divider = Color(0xFFE8DBD5),
            textPrimary = Color(0xFF261A17),
            textSecondary = Color(0xFF5D4C47),
            accent = Color(0xFF962E1C),
            onAccent = Color(0xFFFFFFFF),
            success = Color(0xFF2F6B3B),
            warning = Color(0xFF8D5600),
            error = Color(0xFFB31D3A),
            onError = Color(0xFFFFFFFF),
        ),
    ),
    // Rose Pine (Main / Dawn): low-saturation plum-velvet editorial palette.
    PaletteSeed(
        palette = ZifraPalette.RUBY,
        dark = ZifraColorTokens(
            isLight = false,
            background = Color(0xFF191724),
            surface = Color(0xFF221F32),
            surfaceElevated = Color(0xFF2B273F),
            surfaceSelected = Color(0xFF383250),
            surfacePressed = Color(0xFF453E61),
            border = Color(0xFF322D48),
            divider = Color(0xFF2C2740),
            textPrimary = Color(0xFFE8E4F3),
            textSecondary = Color(0xFFABA4C4),
            accent = Color(0xFFEBBCBA),
            onAccent = Color(0xFF24161D),
            success = Color(0xFF9CCFD8),
            warning = Color(0xFFF6C177),
            error = Color(0xFFF08CA8),
            onError = Color(0xFF280C16),
        ),
        light = ZifraColorTokens(
            isLight = true,
            background = Color(0xFFFAF4ED),
            surface = Color(0xFFFFFCF8),
            surfaceElevated = Color(0xFFF4ECE5),
            surfaceSelected = Color(0xFFEBDFD7),
            surfacePressed = Color(0xFFE0CFC5),
            border = Color(0xFFE6D9D0),
            divider = Color(0xFFEDE3DC),
            textPrimary = Color(0xFF3A344E),
            textSecondary = Color(0xFF5F5873),
            accent = Color(0xFF883640),
            onAccent = Color(0xFFFFFFFF),
            success = Color(0xFF24667A),
            warning = Color(0xFF8C5A08),
            error = Color(0xFFA82C4C),
            onError = Color(0xFFFFFFFF),
        ),
    ),
    // Catppuccin Mocha / Latte: velvety espresso-purple base, pastel mauve accent.
    PaletteSeed(
        palette = ZifraPalette.SAPPHIRE,
        dark = ZifraColorTokens(
            isLight = false,
            background = Color(0xFF181825),
            surface = Color(0xFF212132),
            surfaceElevated = Color(0xFF2A2A3F),
            surfaceSelected = Color(0xFF363650),
            surfacePressed = Color(0xFF424260),
            border = Color(0xFF303048),
            divider = Color(0xFF2B2B40),
            textPrimary = Color(0xFFCDD6F4),
            textSecondary = Color(0xFFA4ACC9),
            accent = Color(0xFFCFAFF8),
            onAccent = Color(0xFF191326),
            success = Color(0xFFA6E3A1),
            warning = Color(0xFFF9E2AF),
            error = Color(0xFFF38BA8),
            onError = Color(0xFF280D17),
        ),
        light = ZifraColorTokens(
            isLight = true,
            background = Color(0xFFEAECEF),
            surface = Color(0xFFFFFFFF),
            surfaceElevated = Color(0xFFECE9F3),
            surfaceSelected = Color(0xFFDFD8EC),
            surfacePressed = Color(0xFFD2C8E6),
            border = Color(0xFFD2CCE0),
            divider = Color(0xFFE1DCEB),
            textPrimary = Color(0xFF282538),
            textSecondary = Color(0xFF534F6B),
            accent = Color(0xFF6A32B3),
            onAccent = Color(0xFFFFFFFF),
            success = Color(0xFF2E6F2B),
            warning = Color(0xFF8C5500),
            error = Color(0xFFB52248),
            onError = Color(0xFFFFFFFF),
        ),
    ),
)

object ZifraColors {
    private val hexRegex = Regex("^#[0-9A-Fa-f]{6}$")

    fun parseHexColor(hex: String?): Color? {
        val clean = hex?.trim() ?: return null
        if (!hexRegex.matches(clean)) return null
        val rgb = clean.substring(1).toLongOrNull(16) ?: return null
        return Color((0xFF000000L or rgb).toInt())
    }

    /** Relative WCAG contrast ratio between [fg] and [bg]. */
    fun contrastRatio(fg: Color, bg: Color): Float {
        val l1 = fg.luminance()
        val l2 = bg.luminance()
        return (maxOf(l1, l2) + 0.05f) / (minOf(l1, l2) + 0.05f)
    }

    /**
     * Harmonizes a user-picked custom accent color onto [base] while guaranteeing readable
     * `onAccent` and >= 3:1 contrast against `surface`.
     */
    fun applyCustomAccent(base: ZifraColorTokens, accentHex: String?): ZifraColorTokens {
        val raw = parseHexColor(accentHex) ?: return base
        // Nudge lightness toward readable range for dark/light surfaces without mutating hue.
        var adjusted = raw
        val target = if (base.isLight) Color(0xFF101318) else Color(0xFFF4F4F5)
        repeat(6) {
            if (contrastRatio(adjusted, base.surface) < 3.4f) {
                adjusted = lerp(adjusted, target, 0.16f)
            }
        }
        val darkInk = Color(0xFF0D0F14)
        val onAccent = if (contrastRatio(darkInk, adjusted) >= contrastRatio(Color.White, adjusted)) {
            darkInk
        } else {
            Color.White
        }
        return base.copy(
            accent = adjusted,
            onAccent = onAccent,
            isMonochrome = false,
        )
    }

    fun fromDynamicScheme(
        scheme: ColorScheme,
        isLight: Boolean,
        amoled: Boolean,
        customAccentHex: String? = null,
    ): ZifraColorTokens {
        val statusBase = if (isLight) GraphiteLight else GraphiteDark
        val bg = if (amoled && !isLight) Color.Black else scheme.background
        val surface = if (amoled && !isLight) lerp(Color.Black, scheme.surfaceContainerLow, 0.72f) else scheme.surfaceContainerLow
        val elevated = if (amoled && !isLight) lerp(Color.Black, scheme.surfaceContainer, 0.80f) else scheme.surfaceContainer
        val selected = if (amoled && !isLight) lerp(Color.Black, scheme.surfaceContainerHigh, 0.84f) else scheme.surfaceContainerHigh
        val base = ZifraColorTokens(
            isLight = isLight,
            background = bg,
            surface = surface,
            surfaceElevated = elevated,
            surfaceSelected = selected,
            surfacePressed = scheme.surfaceContainerHighest,
            border = scheme.outlineVariant,
            divider = lerp(surface, scheme.outlineVariant, 0.65f),
            textPrimary = scheme.onBackground,
            textSecondary = scheme.onSurfaceVariant,
            accent = scheme.primary,
            onAccent = scheme.onPrimary,
            success = statusBase.success,
            warning = statusBase.warning,
            error = statusBase.error,
            onError = statusBase.onError,
        )
        return applyCustomAccent(base, customAccentHex)
    }

    fun tokens(
        palette: ZifraPalette,
        mode: ThemeMode,
        systemDark: Boolean = false,
        customAccentHex: String? = null,
    ): ZifraColorTokens {
        val seed = seeds.first { it.palette == palette }
        val dark = when (mode) {
            ThemeMode.SYSTEM -> systemDark
            ThemeMode.LIGHT -> false
            ThemeMode.DARK, ThemeMode.AMOLED -> true
        }
        val base = if (dark) seed.dark else seed.light
        val sized = if (mode == ThemeMode.AMOLED) {
            base.copy(
                background = Color.Black,
                surface = lerp(Color.Black, base.surface, 0.68f),
                surfaceElevated = lerp(Color.Black, base.surfaceElevated, 0.76f),
                surfaceSelected = lerp(Color.Black, base.surfaceSelected, 0.80f),
                border = lerp(Color.Black, base.border, 0.55f),
                divider = lerp(Color.Black, base.divider, 0.55f),
            )
        } else {
            base
        }
        return applyCustomAccent(sized, customAccentHex)
    }

    fun materialScheme(tokens: ZifraColorTokens): ColorScheme =
        if (tokens.isLight) {
            lightColorScheme(
                primary = tokens.accent,
                onPrimary = tokens.onAccent,
                primaryContainer = tokens.surfaceSelected,
                onPrimaryContainer = tokens.textPrimary,
                secondary = tokens.surfaceSelected,
                onSecondary = tokens.textPrimary,
                secondaryContainer = tokens.surfaceElevated,
                onSecondaryContainer = tokens.textPrimary,
                tertiary = tokens.scheduleAccent,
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
                secondary = tokens.surfaceSelected,
                onSecondary = tokens.textPrimary,
                secondaryContainer = tokens.surfaceElevated,
                onSecondaryContainer = tokens.textPrimary,
                tertiary = tokens.scheduleAccent,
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
