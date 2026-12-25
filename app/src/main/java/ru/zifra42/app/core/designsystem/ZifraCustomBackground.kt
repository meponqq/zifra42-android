package ru.zifra42.app.core.designsystem

import android.content.Context
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import coil3.compose.AsyncImage
import coil3.gif.AnimatedImageDecoder
import coil3.gif.GifDecoder
import coil3.request.ImageRequest
import coil3.request.crossfade
import ru.zifra42.app.core.model.BackgroundScaleMode
import ru.zifra42.app.core.model.CustomBackgroundConfig
import java.io.File

/** Current validated photo/GIF/WebP background config (cleared automatically if file is missing). */
val LocalZifraBackground = staticCompositionLocalOf { CustomBackgroundConfig() }

/** Effective card opacity over custom wallpapers (Glass vs Solid). */
fun zifraWallpaperCardAlpha(colors: ZifraColorTokens, glassCards: Boolean): Float = when {
    colors.isLight && glassCards -> 0.86f
    colors.isLight -> 0.94f
    glassCards -> 0.80f
    else -> 0.90f
}

private object ZifraWallpaperImageLoaders {
    @Volatile
    private var animated: ImageLoader? = null

    @Volatile
    private var staticOnly: ImageLoader? = null

    fun get(context: Context, animate: Boolean): ImageLoader {
        val app = context.applicationContext
        return if (animate) {
            animated ?: synchronized(this) {
                animated ?: ImageLoader.Builder(app)
                    .components {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                            add(AnimatedImageDecoder.Factory())
                        } else {
                            add(GifDecoder.Factory())
                        }
                    }
                    .build()
                    .also { animated = it }
            }
        } else {
            staticOnly ?: synchronized(this) {
                staticOnly ?: ImageLoader.Builder(app).build().also { staticOnly = it }
            }
        }
    }
}

/**
 * Renders the user-selected photo, animated WebP, or GIF behind app content with:
 * - scale modes (`Crop`, `Fit` with blurred backdrop fill, `FillBounds`),
 * - safe pan bounds clamped to `(z - 1) * 0.5` (no empty edges at `zoom = 1.0`),
 * - native RenderEffect blur (API 31+, extra scrim fallback below API 31),
 * - luminance-aware scrim floor + top/bottom edge vignette keeping open text crisp.
 */
@Composable
fun ZifraCustomBackgroundLayer(
    config: CustomBackgroundConfig,
    modifier: Modifier = Modifier,
) {
    if (!config.active) return
    val file = remember(config.path) { File(config.path) }
    if (!file.isFile) return

    val context = LocalContext.current
    val colors = LocalZifraColors.current
    val animationsEnabled = LocalZifraAnimationsEnabled.current
    val animate = config.animateGif && animationsEnabled
    val imageLoader = remember(context, animate) { ZifraWallpaperImageLoaders.get(context, animate) }
    val model = remember(context, file, animate) {
        ImageRequest.Builder(context)
            .data(file)
            .crossfade(animate)
            .build()
    }
    val contentScale = when (config.scaleMode) {
        BackgroundScaleMode.CROP -> ContentScale.Crop
        BackgroundScaleMode.FIT -> ContentScale.Fit
        BackgroundScaleMode.STRETCH -> ContentScale.FillBounds
    }
    val clampedBlur = config.blurDp.coerceIn(0f, 28f)
    val blurMod = if (clampedBlur > 0.5f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur(clampedBlur.dp, edgeTreatment = BlurredEdgeTreatment.Rectangle)
    } else {
        Modifier
    }
    // Strengthen scrim gently when photo brightness conflicts with the active theme polarity.
    val polarityBoost = if (config.imageLuminance >= 0f) {
        if (!colors.isLight && config.imageLuminance > 0.58f) (config.imageLuminance - 0.58f) * 0.36f
        else if (colors.isLight && config.imageLuminance < 0.32f) (0.32f - config.imageLuminance) * 0.38f
        else 0f
    } else {
        0f
    }
    val pre31Boost = if (clampedBlur > 0.5f && Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
        (clampedBlur / 28f) * 0.25f
    } else {
        0f
    }
    val effectiveDim = (config.dimAlpha + polarityBoost + pre31Boost).coerceIn(0f, 0.92f)

    Box(modifier = modifier.fillMaxSize().clipToBounds()) {
        if (config.scaleMode == BackgroundScaleMode.FIT) {
            // Soft blurred backdrop eliminates flat letterbox bars behind Fit photos.
            AsyncImage(
                model = model,
                imageLoader = imageLoader,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.12f
                        scaleY = 1.12f
                        alpha = 0.65f
                    }
                    .then(
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Modifier.blur(24.dp, edgeTreatment = BlurredEdgeTreatment.Rectangle)
                        } else {
                            Modifier
                        },
                    ),
            )
        }
        AsyncImage(
            model = model,
            imageLoader = imageLoader,
            contentDescription = null,
            contentScale = contentScale,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val z = config.zoom.coerceIn(1f, 2.2f)
                    scaleX = z
                    scaleY = z
                    val maxShiftX = (size.width * (z - 1f)) * 0.5f
                    val maxShiftY = (size.height * (z - 1f)) * 0.5f
                    translationX = config.offsetX.coerceIn(-1f, 1f) * maxShiftX
                    translationY = config.offsetY.coerceIn(-1f, 1f) * maxShiftY
                }
                .then(blurMod),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background.copy(alpha = effectiveDim)),
        )
        // Edge vignette keeps open top chrome and dock readable across bright photo bands.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to colors.background.copy(alpha = 0.32f),
                        0.26f to Color.Transparent,
                        0.76f to Color.Transparent,
                        1f to colors.background.copy(alpha = 0.36f),
                    ),
                ),
        )
    }
}
