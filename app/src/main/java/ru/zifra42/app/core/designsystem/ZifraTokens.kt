package ru.zifra42.app.core.designsystem

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Сетка 4dp и согласованные поля экранов. */
object ZifraSpacing {
    val xxs: Dp = 2.dp
    val xs: Dp = 4.dp
    val sm: Dp = 8.dp
    val md: Dp = 12.dp
    val lg: Dp = 16.dp
    val xl: Dp = 20.dp
    val xxl: Dp = 24.dp
    val xxxl: Dp = 32.dp
    val screenHorizontal: Dp = 16.dp
    val section: Dp = 24.dp
    val touchTarget: Dp = 48.dp
    val floatingDockHeight: Dp = 58.dp
    val floatingDockGap: Dp = 10.dp
}

/** Радиусы: крупные поверхности 16-24dp, малые элементы 10-14dp. */
object ZifraShapes {
    val tiny = RoundedCornerShape(8.dp)
    val control = RoundedCornerShape(12.dp)
    val small = RoundedCornerShape(14.dp)
    val card = RoundedCornerShape(20.dp)
    val large = RoundedCornerShape(24.dp)
    val dock = RoundedCornerShape(22.dp)
    val sheet = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    val full = RoundedCornerShape(50)

    val material: Shapes = Shapes(
        extraSmall = tiny,
        small = control,
        medium = small,
        large = card,
        extraLarge = large,
    )
}

/** Высоты теней намеренно небольшие: иерархию задают поверхности и границы. */
object ZifraElevation {
    val none: Dp = 0.dp
    val raised: Dp = 2.dp
    val floating: Dp = 6.dp
}

/** Длительности и пружины. Все значения короткие и без постоянного движения. */
object ZifraMotion {
    const val pressMs = 100
    const val smallMs = 180
    const val screenMs = 260
    const val sheetMs = 300
    const val staggerMs = 22

    val standardEase = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val emphasizedEase = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

    fun <T> quick() = tween<T>(durationMillis = smallMs, easing = standardEase)
    fun <T> standard() = tween<T>(durationMillis = screenMs, easing = FastOutSlowInEasing)

    fun <T> settle() = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )

    fun <T> bouncySpring() = spring<T>(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )

    fun <T> slideSpec() = tween<T>(
        durationMillis = screenMs,
        easing = emphasizedEase,
    )
}

/** Единая шкала прозрачности для вторичных слоёв. */
object ZifraAlpha {
    const val disabled = 0.42f
    const val secondary = 0.72f
    const val subtle = 0.08f
    const val hairline = 0.55f
}

/** Пользовательский переключатель анимаций из профиля. */
val LocalZifraAnimationsEnabled = staticCompositionLocalOf { true }
