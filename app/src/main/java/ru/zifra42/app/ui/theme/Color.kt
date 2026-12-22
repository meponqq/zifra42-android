package ru.zifra42.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Палитра Zifra: холодный темно-бирюзовый акцент и спокойный нейтральный фон.
// Роли ColorScheme заданы явно, чтобы контраст не зависел от wallpaper Android.
// Не использовать эти цвета вне ui/theme без причины.
val LightColors: ColorScheme = lightColorScheme(
    primary = Color(0xFF006A60),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFA7F2E6),
    onPrimaryContainer = Color(0xFF00201C),
    secondary = Color(0xFF4A635F),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCCE8E2),
    onSecondaryContainer = Color(0xFF06201D),
    tertiary = Color(0xFF3F6370),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFC3E8F7),
    onTertiaryContainer = Color(0xFF001F2A),
    background = Color(0xFFF6FBF8),
    onBackground = Color(0xFF171D1B),
    surface = Color(0xFFF6FBF8),
    onSurface = Color(0xFF171D1B),
    surfaceVariant = Color(0xFFDBE5E1),
    onSurfaceVariant = Color(0xFF3F4946),
    outline = Color(0xFF6F7975),
    outlineVariant = Color(0xFFBFC9C5),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF0F5F2),
    surfaceContainer = Color(0xFFEBF1ED),
    surfaceContainerHigh = Color(0xFFE5ECE7),
    surfaceContainerHighest = Color(0xFFDFE6E2),
    inverseSurface = Color(0xFF2C3230),
    inverseOnSurface = Color(0xFFEDF2EF),
    inversePrimary = Color(0xFF66D8C5),
    scrim = Color(0xFF000000),
)

// Темная тема: приподнятые поверхности чуть светлее фона, акцент ярче для AA.
val DarkColors: ColorScheme = darkColorScheme(
    primary = Color(0xFF66D8C5),
    onPrimary = Color(0xFF00382F),
    primaryContainer = Color(0xFF005047),
    onPrimaryContainer = Color(0xFF7FF4E0),
    secondary = Color(0xFFB2CCC6),
    onSecondary = Color(0xFF1C3531),
    secondaryContainer = Color(0xFF334B47),
    onSecondaryContainer = Color(0xFFCEE8E1),
    tertiary = Color(0xFFA6CCDB),
    onTertiary = Color(0xFF073543),
    tertiaryContainer = Color(0xFF264C59),
    onTertiaryContainer = Color(0xFFC1E8F7),
    background = Color(0xFF0E1513),
    onBackground = Color(0xFFDDE5E1),
    surface = Color(0xFF0E1513),
    onSurface = Color(0xFFDDE5E1),
    surfaceVariant = Color(0xFF3F4946),
    onSurfaceVariant = Color(0xFFBEC9C4),
    outline = Color(0xFF89938F),
    outlineVariant = Color(0xFF3F4946),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    surfaceContainerLowest = Color(0xFF090F0D),
    surfaceContainerLow = Color(0xFF161D1B),
    surfaceContainer = Color(0xFF1A211F),
    surfaceContainerHigh = Color(0xFF242C29),
    surfaceContainerHighest = Color(0xFF2F3734),
    inverseSurface = Color(0xFFDDE5E1),
    inverseOnSurface = Color(0xFF2B3230),
    inversePrimary = Color(0xFF006A60),
    scrim = Color(0xFF000000),
)

// AMOLED: чистый черный фон и минимальные светлые поверхности. Акценты те же,
// чтобы контраст и смысл статусов не менялись между темами.
val AmoledColors: ColorScheme = DarkColors.copy(
    background = Color(0xFF000000),
    surface = Color(0xFF000000),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF050A08),
    surfaceContainer = Color(0xFF0A100E),
    surfaceContainerHigh = Color(0xFF111917),
    surfaceContainerHighest = Color(0xFF192320),
)
