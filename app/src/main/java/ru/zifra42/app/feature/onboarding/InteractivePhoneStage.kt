package ru.zifra42.app.feature.onboarding

import android.content.Context
import android.graphics.Bitmap
import android.opengl.Matrix
import android.view.Choreographer
import android.view.Surface
import android.view.TextureView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.createBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.android.filament.Camera
import com.google.android.filament.Engine
import com.google.android.filament.EntityManager
import com.google.android.filament.IndirectLight
import com.google.android.filament.LightManager
import com.google.android.filament.MaterialInstance
import com.google.android.filament.Renderer
import com.google.android.filament.Scene
import com.google.android.filament.SwapChain
import com.google.android.filament.Texture
import com.google.android.filament.TextureSampler
import com.google.android.filament.View
import com.google.android.filament.Viewport
import com.google.android.filament.android.UiHelper
import com.google.android.filament.gltfio.AssetLoader
import com.google.android.filament.gltfio.FilamentAsset
import com.google.android.filament.gltfio.ResourceLoader
import com.google.android.filament.gltfio.UbershaderProvider
import com.google.android.filament.utils.Utils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.zifra42.app.core.designsystem.LocalZifraAnimationsEnabled
import ru.zifra42.app.core.designsystem.LocalZifraColors
import ru.zifra42.app.core.designsystem.LocalZifraPerformanceProfile
import ru.zifra42.app.core.designsystem.ZifraColors
import ru.zifra42.app.core.designsystem.rememberZifraHaptics
import ru.zifra42.app.core.model.UserSettings
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.sign
import kotlin.math.tan
import kotlin.math.tanh

private data class PhonePoseRad(
    val x: Float,
    val y: Float,
    val z: Float,
)

// Exact poses matching Svelte Mini App IntroStage.svelte (radians, YXZ Euler).
private val introPoses = listOf(
    PhonePoseRad(x = -0.065f, y = -0.16f, z = -0.038f),
    PhonePoseRad(x = 0.045f, y = 0.16f, z = 0.028f),
    PhonePoseRad(x = -0.030f, y = -0.105f, z = -0.018f),
    PhonePoseRad(x = -0.055f, y = 0.18f, z = 0.036f),
)

private val hiddenBadgeNodes = setOf("Day", "Schedule", "Journal", "Style")
private val transitionEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

private fun interpolatePose(pagerOffset: Float): PhonePoseRad {
    val clamped = pagerOffset.coerceIn(0f, (introPoses.size - 1).toFloat())
    val i0 = floor(clamped).toInt().coerceIn(0, introPoses.lastIndex)
    val i1 = (i0 + 1).coerceIn(0, introPoses.lastIndex)
    val t = clamped - i0
    val a = introPoses[i0]
    val b = introPoses[i1]
    return PhonePoseRad(
        x = a.x + (b.x - a.x) * t,
        y = a.y + (b.y - a.y) * t,
        z = a.z + (b.z - a.z) * t,
    )
}

/** Rubber-band resistance using remaining angle span (mirrors Mini App gesture.ts). */
private fun elasticPull(origin: Float, distance: Float, limit: Float): Float {
    val span = max(0.001f, limit - sign(distance) * origin)
    return origin + span * tanh(distance / span)
}

/**
 * Real native 3D smartphone stage rendering `assets/intro/cockpit.glb` via Google Filament (Apache-2.0).
 * Uses pooled direct ByteBuffers, on-demand Choreographer scheduling, phase-deferred pose updates,
 * adaptive texture resolution, lifecycle-safe tilt parallax, and analytical 3D raycast hit-testing.
 */
@Composable
fun InteractivePhoneStage(
    step: Int,
    settings: UserSettings,
    modifier: Modifier = Modifier,
    pagerOffsetProvider: () -> Float = { step.toFloat() },
    focusedPairIndex: Int = 0,
    eiosTab: Int = 0,
    showBells: Boolean = false,
    countdownSeconds: Int = 12 * 60 + 48,
    onScreenAction: (PhoneScreenAction, Float, Float) -> Unit = { _, _, _ -> },
    onEdgeTap: (Int) -> Unit = {},
) {
    val context = LocalContext.current
    val colors = LocalZifraColors.current
    val perfProfile = LocalZifraPerformanceProfile.current
    val animationsEnabled = LocalZifraAnimationsEnabled.current
    val inspection = LocalInspectionMode.current
    val systemDark = isSystemInDarkTheme()
    val haptics = rememberZifraHaptics()
    val scope = rememberCoroutineScope()

    val previewTokens = ZifraColors.tokens(settings.palette, settings.themeMode, systemDark)
    val beamColor = if (step == 3) {
        previewTokens.scheduleAccent
    } else if (previewTokens.isLight) {
        Color(0xFF18181B)
    } else {
        Color(0xFFF3F3F5)
    }

    var filamentFailed by remember { mutableStateOf(false) }
    var isHolding by remember { mutableStateOf(false) }
    var stageSize by remember { mutableStateOf(IntSize.Zero) }
    var tapOrigin by remember { mutableStateOf<Pair<Float, Float>?>(null) }
    val tapRipple = remember { Animatable(1f) }

    val (bmpW, bmpH) = remember {
        PhoneScreenCanvas.bitmapDimensions(perfProfile.phoneTextureScale)
    }
    val screenBitmap = remember(bmpW, bmpH) {
        createBitmap(bmpW, bmpH)
    }
    // Only bumped for the 2D fallback Image so Filament updates never force Compose recomposition.
    var fallbackBitmapVersion by remember { mutableIntStateOf(0) }

    val currentDisplay = PhoneDisplayState(
        step = step,
        settings = settings,
        focusedPairIndex = focusedPairIndex,
        eiosTab = eiosTab,
        showBells = showBells,
        countdownSeconds = countdownSeconds,
        systemDark = systemDark,
    )
    var previousDisplay by remember { mutableStateOf<PhoneDisplayState?>(null) }
    var transitionFrom by remember { mutableStateOf<PhoneDisplayState?>(null) }
    val revealProgress = remember { Animatable(1f) }

    val deviceTilt = rememberDeviceTilt(enabled = perfProfile.allowTiltSensor && !inspection)
    val smoothTiltX = remember { Animatable(0f) }
    val smoothTiltY = remember { Animatable(0f) }
    LaunchedEffect(perfProfile.allowTiltSensor, inspection) {
        if (!perfProfile.allowTiltSensor || inspection) {
            smoothTiltX.snapTo(0f)
            smoothTiltY.snapTo(0f)
            return@LaunchedEffect
        }
        snapshotFlow { deviceTilt.value }
            .distinctUntilChanged()
            .collect { tilt ->
                launch { smoothTiltX.animateTo(tilt.x, spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessLow)) }
                launch { smoothTiltY.animateTo(tilt.y, spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessLow)) }
            }
    }

    val dragX = remember { Animatable(0f) }
    val dragY = remember { Animatable(0f) }
    val spinY = remember { Animatable(0f) }
    var spinJob by remember { mutableStateOf<Job?>(null) }
    val holdScale = animateFloatAsState(
        targetValue = if (isHolding && animationsEnabled) 0.976f else 1f,
        animationSpec = if (animationsEnabled) spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium) else snap(),
        label = "phoneHoldScale",
    )
    val holdLiftY = animateFloatAsState(
        targetValue = if (isHolding && animationsEnabled) 0.032f else 0f,
        animationSpec = if (animationsEnabled) spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium) else snap(),
        label = "phoneHoldLift",
    )

    val latestPagerOffset by rememberUpdatedState(pagerOffsetProvider)
    val latestStep by rememberUpdatedState(step)
    val latestFocusedPair by rememberUpdatedState(focusedPairIndex)
    val latestShowBells by rememberUpdatedState(showBells)
    val latestDisplay by rememberUpdatedState(currentDisplay)
    val latestAnimationsEnabled by rememberUpdatedState(animationsEnabled)
    val latestAllow3dTransitions by rememberUpdatedState(perfProfile.allow3dScreenTransitions)
    val latestMinFrameNanos by rememberUpdatedState(1_000_000_000L / perfProfile.targetScreenFps.coerceAtLeast(15))
    val latestOnScreenAction by rememberUpdatedState(onScreenAction)
    val latestOnEdgeTap by rememberUpdatedState(onEdgeTap)
    val latestStageSize by rememberUpdatedState(stageSize)

    val useFilament = !inspection && !filamentFailed
    val rendererHolder = remember { arrayOfNulls<FilamentCockpitRenderer>(1) }
    val glbBytes by produceState<ByteArray?>(initialValue = null, key1 = useFilament) {
        if (!useFilament) return@produceState
        value = withContext(Dispatchers.IO) {
            runCatching { context.assets.open("intro/cockpit.glb").use { it.readBytes() } }.getOrNull()
        }
    }

    fun computePose(): PhonePoseRad {
        val basePose = interpolatePose(latestPagerOffset())
        val tx = smoothTiltX.value
        val ty = smoothTiltY.value
        val tz = deviceTilt.value.z
        val dx = dragX.value
        val dy = dragY.value
        val sy = spinY.value
        return PhonePoseRad(
            x = (basePose.x + tx + dy).coerceIn(-0.48f, 0.48f),
            y = basePose.y + ty + dx + sy,
            z = (basePose.z + tz + dx * 0.06f).coerceIn(-0.14f, 0.14f),
        )
    }

    fun pushBitmapToRenderer() {
        val r = rendererHolder[0]
        if (useFilament && r != null) {
            r.uploadScreenBitmap(screenBitmap)
        } else {
            fallbackBitmapVersion += 1
        }
    }

    // Drive Filament pose straight from snapshot reads at native display refresh rate (0 recompositions).
    LaunchedEffect(useFilament) {
        if (!useFilament) return@LaunchedEffect
        snapshotFlow { computePose() to holdLiftY.value }
            .distinctUntilChanged()
            .collect { (pose, liftY) ->
                rendererHolder[0]?.updatePose(pose.x, pose.y, pose.z, liftY)
            }
    }

    LaunchedEffect(
        step,
        settings.group,
        settings.subgroup,
        settings.palette,
        settings.themeMode,
        systemDark,
        focusedPairIndex,
        eiosTab,
        showBells,
        animationsEnabled,
        perfProfile.allow3dScreenTransitions,
    ) {
        val prev = previousDisplay
        previousDisplay = currentDisplay
        if (
            prev == null ||
            !animationsEnabled ||
            !perfProfile.allow3dScreenTransitions ||
            inspection ||
            prev.structurallyEquals(currentDisplay)
        ) {
            transitionFrom = null
            revealProgress.snapTo(1f)
            PhoneScreenCanvas.renderTransitionInto(
                context, screenBitmap, currentDisplay, currentDisplay, 1f,
                tapOrigin = tapOrigin, tapRippleProgress = tapRipple.value,
            )
            pushBitmapToRenderer()
        } else {
            transitionFrom = prev
            var lastUploadNs = 0L
            revealProgress.snapTo(0f)
            PhoneScreenCanvas.renderTransitionInto(
                context, screenBitmap, prev, currentDisplay, 0f,
                tapOrigin = tapOrigin, tapRippleProgress = tapRipple.value,
            )
            pushBitmapToRenderer()
            revealProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 270, easing = transitionEase),
            ) {
                val now = System.nanoTime()
                if (value >= 0.999f || now - lastUploadNs >= latestMinFrameNanos) {
                    lastUploadNs = now
                    PhoneScreenCanvas.renderTransitionInto(
                        context, screenBitmap, prev, currentDisplay, value,
                        tapOrigin = tapOrigin, tapRippleProgress = tapRipple.value,
                    )
                    pushBitmapToRenderer()
                }
            }
            PhoneScreenCanvas.renderTransitionInto(
                context, screenBitmap, currentDisplay, currentDisplay, 1f,
                tapOrigin = tapOrigin, tapRippleProgress = tapRipple.value,
            )
            pushBitmapToRenderer()
            transitionFrom = null
        }
    }

    LaunchedEffect(countdownSeconds) {
        if (transitionFrom == null && revealProgress.value >= 1f) {
            PhoneScreenCanvas.renderTransitionInto(
                context, screenBitmap, latestDisplay, latestDisplay, 1f,
                tapOrigin = tapOrigin, tapRippleProgress = tapRipple.value,
            )
            pushBitmapToRenderer()
        }
    }

    DisposableEffect(screenBitmap) {
        onDispose {
            if (!screenBitmap.isRecycled) screenBitmap.recycle()
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { stageSize = it }
            .drawWithCache {
                val primaryRadius = size.minDimension * 0.66f
                val secondaryRadius = size.minDimension * 0.46f
                val isAmoledBg = colors.background == Color.Black
                val primaryAlpha = if (isAmoledBg) 0f else if (colors.isLight) 0.05f else 0.045f
                val secondaryAlpha = if (isAmoledBg) 0f else if (colors.isLight) 0.025f else 0.02f
                val primaryBrush = Brush.radialGradient(
                    colors = listOf(
                        beamColor.copy(alpha = primaryAlpha),
                        beamColor.copy(alpha = primaryAlpha * 0.25f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.50f, size.height * 0.46f),
                    radius = primaryRadius,
                )
                val secondaryBrush = Brush.radialGradient(
                    colors = listOf(
                        beamColor.copy(alpha = secondaryAlpha),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.54f, size.height * 0.54f),
                    radius = secondaryRadius,
                )
                val shadowAlpha = if (colors.isLight) 0.20f else 0.55f
                val shadowBrush = Brush.radialGradient(
                    colors = listOf(Color.Black.copy(alpha = shadowAlpha), Color.Transparent),
                    center = Offset(size.width * 0.50f, size.height * 0.94f),
                    radius = size.width * 0.31f,
                )
                onDrawBehind {
                    val visualYaw = computePose().y - spinY.value
                    val auraShiftX = visualYaw * size.width * 0.14f
                    withTransform({ translate(left = auraShiftX) }) {
                        drawCircle(
                            brush = primaryBrush,
                            radius = primaryRadius,
                            center = Offset(size.width * 0.48f, size.height * 0.44f),
                        )
                    }
                    withTransform({ translate(left = -auraShiftX * 0.6f) }) {
                        drawCircle(
                            brush = secondaryBrush,
                            radius = secondaryRadius,
                            center = Offset(size.width * 0.56f, size.height * 0.56f),
                        )
                    }
                    val shadowScale = 1f + (1f - holdScale.value) * 2.2f
                    withTransform({
                        translate(left = visualYaw * size.width * 0.06f)
                        scale(scaleX = shadowScale, scaleY = 1f, pivot = Offset(size.width * 0.50f, size.height * 0.93f))
                    }) {
                        drawOval(
                            brush = shadowBrush,
                            topLeft = Offset(size.width * 0.23f, size.height * 0.89f),
                            size = Size(size.width * 0.54f, size.height * 0.08f),
                        )
                    }
                }
            }
            .graphicsLayer {
                val s = holdScale.value
                scaleX = s
                scaleY = s
            }
            .pointerInput(Unit) {
                var rippleJob: Job? = null
                var lastTapTimeMs = 0L
                var lastTapPos = Offset.Zero
                val doubleTapSlopPx = viewConfiguration.touchSlop * 2f
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val up = waitForUpOrCancellation() ?: return@awaitEachGesture
                    val moveDist = (up.position - down.position).getDistance()
                    if (moveDist > viewConfiguration.touchSlop) return@awaitEachGesture
                    val nowMs = up.uptimeMillis
                    val isDoubleTap = (nowMs - lastTapTimeMs) in 1..260 &&
                        (up.position - lastTapPos).getDistance() <= doubleTapSlopPx
                    lastTapTimeMs = nowMs
                    lastTapPos = up.position

                    if (isDoubleTap && latestAnimationsEnabled) {
                        lastTapTimeMs = 0L
                        haptics.confirm()
                        spinJob?.cancel()
                        spinJob = scope.launch {
                            try {
                                spinY.animateTo(
                                    targetValue = spinY.value + (2.0 * PI).toFloat(),
                                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 95f),
                                )
                            } finally {
                                val twoPi = (2.0 * PI).toFloat()
                                spinY.snapTo(spinY.value % twoPi)
                            }
                        }
                        return@awaitEachGesture
                    }

                    val offset = up.position
                    val sizeNow = latestStageSize
                    val w = sizeNow.width.toFloat()
                    val h = sizeNow.height.toFloat()
                    val pose = computePose()
                    val camZ = computeCockpitCameraZ(w, h, pose.x, pose.y)
                    when (val hit = raycastCockpit(offset.x, offset.y, w, h, pose.x, pose.y, pose.z, camZ)) {
                        is PhoneHit.Screen -> {
                            haptics.click()
                            val origin = hit.u to hit.v
                            tapOrigin = origin
                            if (latestAnimationsEnabled && latestAllow3dTransitions) {
                                rippleJob?.cancel()
                                rippleJob = scope.launch {
                                    var lastRippleNs = 0L
                                    tapRipple.snapTo(0f)
                                    tapRipple.animateTo(
                                        targetValue = 1f,
                                        animationSpec = tween(durationMillis = 320, easing = transitionEase),
                                    ) {
                                        val now = System.nanoTime()
                                        if (value >= 0.999f || now - lastRippleNs >= latestMinFrameNanos) {
                                            lastRippleNs = now
                                            val displayNow = latestDisplay
                                            val from = transitionFrom ?: displayNow
                                            PhoneScreenCanvas.renderTransitionInto(
                                                context, screenBitmap, from, displayNow, revealProgress.value,
                                                tapOrigin = origin, tapRippleProgress = value,
                                            )
                                            pushBitmapToRenderer()
                                        }
                                    }
                                    tapOrigin = null
                                }
                            }
                            val action = resolveScreenAction(latestStep, hit.u, hit.v, latestFocusedPair, latestShowBells)
                            latestOnScreenAction(action, hit.u, hit.v)
                        }
                        PhoneHit.Body -> {
                            haptics.tick()
                            latestOnScreenAction(PhoneScreenAction.CycleDefault, 0.5f, 0.5f)
                        }
                        PhoneHit.Miss -> {
                            if (w > 0f) latestOnEdgeTap(if (offset.x < w * 0.45f) -1 else 1)
                        }
                    }
                }
            }
            .pointerInput(Unit) {
                var originX = 0f
                var originY = 0f
                var rawDragX = 0f
                var rawDragY = 0f
                var settleJob: Job? = null
                val velocityTracker = VelocityTracker()
                detectDragGestures(
                    onDragStart = {
                        settleJob?.cancel()
                        spinJob?.cancel()
                        isHolding = true
                        haptics.gestureStart()
                        velocityTracker.resetTracking()
                        originX = dragX.value
                        originY = dragY.value
                        rawDragX = 0f
                        rawDragY = 0f
                    },
                    onDragEnd = {
                        isHolding = false
                        val v = velocityTracker.calculateVelocity()
                        val scale = (size.width * 0.42f).coerceIn(100f, 165f)
                        val vx = (v.x * 1.12f / scale).coerceIn(-4.5f, 4.5f)
                        val vy = (v.y * 0.62f / scale).coerceIn(-4.5f, 4.5f)
                        rawDragX = 0f
                        rawDragY = 0f
                        settleJob = scope.launch {
                            if (latestAnimationsEnabled) {
                                launch {
                                    dragX.animateTo(
                                        targetValue = 0f,
                                        animationSpec = spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMediumLow),
                                        initialVelocity = vx,
                                    )
                                }
                                launch {
                                    dragY.animateTo(
                                        targetValue = 0f,
                                        animationSpec = spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMediumLow),
                                        initialVelocity = vy,
                                    )
                                }
                            } else {
                                dragX.snapTo(0f)
                                dragY.snapTo(0f)
                            }
                        }
                    },
                    onDragCancel = {
                        isHolding = false
                        rawDragX = 0f
                        rawDragY = 0f
                        settleJob = scope.launch {
                            if (latestAnimationsEnabled) {
                                launch { dragX.animateTo(0f, spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow)) }
                                launch { dragY.animateTo(0f, spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow)) }
                            } else {
                                dragX.snapTo(0f)
                                dragY.snapTo(0f)
                            }
                        }
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        rawDragX += dragAmount.x
                        rawDragY += dragAmount.y
                        val scale = (size.width * 0.42f).coerceIn(100f, 165f)
                        val pulledY = elasticPull(originY, rawDragY * 0.62f / scale, 0.44f)
                        val pulledX = elasticPull(originX, rawDragX * 1.12f / scale, 0.86f)
                        scope.launch {
                            dragX.snapTo(pulledX)
                            dragY.snapTo(pulledY)
                        }
                    },
                )
            }
            .semantics {
                contentDescription = "Интерактивная 3D-модель смартфона Zifra 42. Потяните, чтобы повернуть, дважды нажмите для обзора 360 или нажмите на элемент экрана."
            },
        contentAlignment = Alignment.Center,
    ) {
        if (useFilament && glbBytes != null) {
            val loadedBytes = glbBytes ?: ByteArray(0)
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    val textureView = TextureView(ctx).apply {
                        isOpaque = false
                    }
                    runCatching {
                        val r = FilamentCockpitRenderer(loadedBytes, textureView, bmpW, bmpH) {
                            filamentFailed = true
                        }
                        rendererHolder[0] = r
                        val initialPose = computePose()
                        r.updatePose(initialPose.x, initialPose.y, initialPose.z)
                        r.updateAccent(beamColor)
                        r.uploadScreenBitmap(screenBitmap)
                    }.onFailure {
                        filamentFailed = true
                    }
                    textureView
                },
                update = {
                    val r = rendererHolder[0] ?: return@AndroidView
                    r.updateAccent(beamColor)
                },
            )
            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    val r = rendererHolder[0] ?: return@LifecycleEventObserver
                    when (event) {
                        Lifecycle.Event.ON_RESUME -> r.resume()
                        Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> r.pause()
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                    rendererHolder[0]?.destroy()
                    rendererHolder[0] = null
                }
            }
        } else if (!useFilament) {
            val frameShape = RoundedCornerShape(24.dp)
            Box(
                modifier = Modifier
                    .fillMaxHeight(0.92f)
                    .aspectRatio(0.50f)
                    .graphicsLayer {
                        val pose = computePose()
                        cameraDistance = 14f * this.density
                        rotationX = -(pose.x * 180f / PI.toFloat())
                        rotationY = (pose.y * 180f / PI.toFloat())
                        rotationZ = -(pose.z * 180f / PI.toFloat())
                    }
                    .clip(frameShape)
                    .background(lerp(Color(0xFF1A1D24), beamColor, 0.16f))
                    .border(1.5.dp, Color(0xFF5A6272), frameShape)
                    .padding(4.dp)
                    .clip(RoundedCornerShape(20.dp)),
            ) {
                if (fallbackBitmapVersion >= 0 && !screenBitmap.isRecycled) {
                    Image(
                        bitmap = screenBitmap.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

private class FilamentCockpitRenderer(
    glbBytes: ByteArray,
    private val textureView: TextureView,
    private val texWidth: Int,
    private val texHeight: Int,
    private val onFailure: () -> Unit,
) : Choreographer.FrameCallback {
    private val choreographer = Choreographer.getInstance()
    private val uiHelper = UiHelper(UiHelper.ContextErrorPolicy.DONT_CHECK)
    private var engine: Engine? = null
    private var renderer: Renderer? = null
    private var scene: Scene? = null
    private var view: View? = null
    private var camera: Camera? = null
    private var swapChain: SwapChain? = null
    private var assetLoader: AssetLoader? = null
    private var resourceLoader: ResourceLoader? = null
    private var materialProvider: UbershaderProvider? = null
    private var asset: FilamentAsset? = null
    private var indirectLight: IndirectLight? = null
    private var screenTexture: Texture? = null
    private var displayMaterials: List<MaterialInstance> = emptyList()
    private var accentMaterials: List<MaterialInstance> = emptyList()
    private var keyLightEntity: Int = 0
    private var rimLightEntity: Int = 0
    private var fillLightEntity: Int = 0
    private var cameraEntity: Int = 0

    // Pre-allocated 3-slot direct ByteBuffer ring to eliminate per-frame ~5MB native allocations.
    private val uploadBuffers = Array(3) { ByteBuffer.allocateDirect(texWidth * texHeight * 4) }
    private var uploadSlot = 0

    private var rotX = -0.065f
    private var rotY = -0.16f
    private var rotZ = -0.038f
    private var lastUploadedGeneration = -1
    private var currentAccentColor: Color? = null
    private var viewWidth = 0
    private var viewHeight = 0
    private var baseDistance = 8.4f
    private var destroyed = false
    private var paused = false
    private var dirty = true
    private var frameScheduled = false

    private val screenSampler = TextureSampler(
        TextureSampler.MinFilter.LINEAR,
        TextureSampler.MagFilter.LINEAR,
        TextureSampler.WrapMode.CLAMP_TO_EDGE,
    )
    private val coolTint = Color(0xFFD8DFEA)
    private val neutralTitaniumTint = Color(0xFFE6E6E9)
    private val modelMatrix = FloatArray(16)
    private var currentBitmapHash = 0
    private var rotLiftY = 0f

    init {
        try {
            Utils.init()
            val eng = Engine.create()
            engine = eng
            val ren = eng.createRenderer()
            renderer = ren
            val sc = eng.createScene()
            scene = sc
            val vw = eng.createView()
            view = vw
            cameraEntity = EntityManager.get().create()
            val cam = eng.createCamera(cameraEntity)
            camera = cam

            ren.clearOptions = ren.clearOptions.apply {
                clear = true
                clearColor = doubleArrayOf(0.0, 0.0, 0.0, 0.0)
            }
            sc.skybox = null
            vw.scene = sc
            vw.camera = cam
            vw.blendMode = View.BlendMode.TRANSLUCENT
            vw.isShadowingEnabled = false

            setupLighting(eng, sc)
            loadCockpitGlb(glbBytes, eng, sc)

            uiHelper.isOpaque = false
            uiHelper.renderCallback = object : UiHelper.RendererCallback {
                override fun onNativeWindowChanged(surface: Surface) {
                    val e = engine ?: return
                    swapChain?.let { e.destroySwapChain(it) }
                    swapChain = e.createSwapChain(surface)
                    markDirty()
                }

                override fun onDetachedFromSurface() {
                    val e = engine ?: return
                    swapChain?.let {
                        e.destroySwapChain(it)
                        e.flushAndWait()
                    }
                    swapChain = null
                }

                override fun onResized(width: Int, height: Int) {
                    if (width <= 0 || height <= 0) return
                    viewWidth = width
                    viewHeight = height
                    view?.viewport = Viewport(0, 0, width, height)
                    updateCameraProjection()
                    markDirty()
                }
            }
            uiHelper.attachTo(textureView)
            scheduleFrame()
        } catch (error: Throwable) {
            destroy()
            throw error
        }
    }

    private fun markDirty() {
        dirty = true
        scheduleFrame()
    }

    private fun scheduleFrame() {
        if (destroyed || paused || frameScheduled || swapChain == null) return
        frameScheduled = true
        choreographer.postFrameCallback(this)
    }

    fun pause() {
        if (destroyed || paused) return
        paused = true
        frameScheduled = false
        choreographer.removeFrameCallback(this)
    }

    fun resume() {
        if (destroyed || !paused) return
        paused = false
        if (dirty) scheduleFrame()
    }

    private fun setupLighting(eng: Engine, sc: Scene) {
        val bands = floatArrayOf(
            0.52f, 0.54f, 0.58f,
            0.18f, 0.19f, 0.22f,
            0.26f, 0.27f, 0.30f,
            0.15f, 0.16f, 0.20f,
            0.06f, 0.06f, 0.08f,
            0.08f, 0.08f, 0.10f,
            0.05f, 0.05f, 0.07f,
            0.07f, 0.07f, 0.09f,
            0.04f, 0.04f, 0.06f,
        )
        indirectLight = IndirectLight.Builder()
            .irradiance(3, bands)
            .intensity(32_000f)
            .build(eng)
        sc.indirectLight = indirectLight

        val em = EntityManager.get()
        keyLightEntity = em.create()
        LightManager.Builder(LightManager.Type.DIRECTIONAL)
            .color(1.0f, 0.957f, 0.89f)
            .intensity(92_000f)
            .direction(-0.48f, -0.75f, -0.45f)
            .castShadows(false)
            .build(eng, keyLightEntity)
        sc.addEntity(keyLightEntity)

        rimLightEntity = em.create()
        LightManager.Builder(LightManager.Type.DIRECTIONAL)
            .color(0.847f, 0.875f, 0.918f)
            .intensity(68_000f)
            .direction(0.86f, -0.42f, 0.18f)
            .castShadows(false)
            .build(eng, rimLightEntity)
        sc.addEntity(rimLightEntity)

        fillLightEntity = em.create()
        LightManager.Builder(LightManager.Type.DIRECTIONAL)
            .color(0.847f, 0.875f, 0.918f)
            .intensity(28_000f)
            .direction(-0.30f, 0.90f, -0.14f)
            .castShadows(false)
            .build(eng, fillLightEntity)
        sc.addEntity(fillLightEntity)
    }

    private fun loadCockpitGlb(bytes: ByteArray, eng: Engine, sc: Scene) {
        val buffer = ByteBuffer.allocateDirect(bytes.size).apply {
            put(bytes)
            rewind()
        }
        val provider = UbershaderProvider(eng)
        materialProvider = provider
        val loader = AssetLoader(eng, provider, EntityManager.get())
        assetLoader = loader
        val loaded = loader.createAsset(buffer) ?: error("Unable to parse cockpit.glb")
        asset = loaded

        val resLoader = ResourceLoader(eng)
        resourceLoader = resLoader
        resLoader.loadResources(loaded)
        loaded.releaseSourceData()

        sc.addEntities(loaded.entities)
        for (badgeName in hiddenBadgeNodes) {
            val entity = loaded.getFirstEntityByName(badgeName)
            if (entity != 0) sc.remove(entity)
        }

        val tex = Texture.Builder()
            .width(texWidth)
            .height(texHeight)
            .levels(3)
            .sampler(Texture.Sampler.SAMPLER_2D)
            .format(Texture.InternalFormat.SRGB8_A8)
            .build(eng)
        screenTexture = tex

        val foundDisplay = mutableListOf<MaterialInstance>()
        val foundAccent = mutableListOf<MaterialInstance>()
        val rm = eng.renderableManager
        for (entity in loaded.entities) {
            val ri = rm.getInstance(entity)
            if (ri == 0) continue
            val count = rm.getPrimitiveCount(ri)
            for (p in 0 until count) {
                val mi = rm.getMaterialInstanceAt(ri, p)
                when (mi.name) {
                    "Display" -> {
                        foundDisplay += mi
                        configureDisplayMaterial(mi, tex)
                    }
                    "Accent" -> foundAccent += mi
                }
            }
        }
        displayMaterials = foundDisplay
        accentMaterials = foundAccent
        applyTransform()
    }

    private fun configureDisplayMaterial(mi: MaterialInstance, tex: Texture) {
        val mat = mi.material
        if (mat.hasParameter("baseColorMap")) {
            runCatching { mi.setParameter("baseColorMap", tex, screenSampler) }
        }
        if (mat.hasParameter("emissiveMap")) {
            runCatching { mi.setParameter("emissiveMap", tex, screenSampler) }
        }
        if (mat.hasParameter("baseColorFactor")) {
            runCatching { mi.setParameter("baseColorFactor", 0.0f, 0.0f, 0.0f, 1.0f) }
        }
        if (mat.hasParameter("emissiveFactor")) {
            runCatching { mi.setParameter("emissiveFactor", 1.02f, 1.02f, 1.02f) }
        }
        if (mat.hasParameter("metallicFactor")) {
            runCatching { mi.setParameter("metallicFactor", 0.0f) }
        }
        if (mat.hasParameter("roughnessFactor")) {
            runCatching { mi.setParameter("roughnessFactor", 0.45f) }
        }
    }

    fun updatePose(x: Float, y: Float, z: Float, liftY: Float = 0f) {
        if (destroyed) return
        if (rotX == x && rotY == y && rotZ == z && rotLiftY == liftY) return
        rotX = x
        rotY = y
        rotZ = z
        rotLiftY = liftY
        applyTransform()
        updateCameraDistance()
        markDirty()
    }

    fun updateAccent(color: Color) {
        if (destroyed || color == currentAccentColor) return
        currentAccentColor = color
        val eng = engine ?: return
        val lm = eng.lightManager
        val chroma = maxOf(color.red, color.green, color.blue) - minOf(color.red, color.green, color.blue)
        val tint = if (chroma < 0.04f) neutralTitaniumTint else coolTint
        val rim = lerp(color, tint, 0.66f)
        val edge = lerp(color, tint, 0.82f)
        if (rimLightEntity != 0) {
            val ri = lm.getInstance(rimLightEntity)
            if (ri != 0) lm.setColor(ri, rim.red, rim.green, rim.blue)
        }
        if (fillLightEntity != 0) {
            val fi = lm.getInstance(fillLightEntity)
            if (fi != 0) lm.setColor(fi, edge.red, edge.green, edge.blue)
        }
        for (mi in accentMaterials) {
            val mat = mi.material
            if (mat.hasParameter("baseColorFactor")) {
                runCatching { mi.setParameter("baseColorFactor", color.red, color.green, color.blue, 1.0f) }
            }
            if (mat.hasParameter("emissiveFactor")) {
                runCatching { mi.setParameter("emissiveFactor", color.red * 0.34f, color.green * 0.34f, color.blue * 0.34f) }
            }
        }
        markDirty()
    }

    fun uploadScreenBitmap(bitmap: Bitmap) {
        if (destroyed || bitmap.isRecycled) return
        if (bitmap.width != texWidth || bitmap.height != texHeight) return
        val gen = bitmap.generationId
        val hash = System.identityHashCode(bitmap) xor gen
        if (hash == currentBitmapHash && lastUploadedGeneration == gen) return
        currentBitmapHash = hash
        lastUploadedGeneration = gen
        val buf = uploadBuffers[uploadSlot]
        uploadSlot = (uploadSlot + 1) % uploadBuffers.size
        buf.clear()
        bitmap.copyPixelsToBuffer(buf)
        buf.rewind()
        val tex = screenTexture ?: return
        val eng = engine ?: return
        runCatching {
            val descriptor = Texture.PixelBufferDescriptor(
                buf,
                Texture.Format.RGBA,
                Texture.Type.UBYTE,
            )
            tex.setImage(eng, 0, descriptor)
            markDirty()
        }
    }

    private fun applyTransform() {
        val eng = engine ?: return
        val loaded = asset ?: return
        val tm = eng.transformManager
        val rootInstance = tm.getInstance(loaded.root)
        if (rootInstance == 0) return

        val degX = (rotX * 180.0 / PI).toFloat()
        val degY = (rotY * 180.0 / PI).toFloat()
        val degZ = (rotZ * 180.0 / PI).toFloat()
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, 0f, rotLiftY, 0f)
        Matrix.rotateM(modelMatrix, 0, degY, 0f, 1f, 0f)
        Matrix.rotateM(modelMatrix, 0, degX, 1f, 0f, 0f)
        Matrix.rotateM(modelMatrix, 0, degZ, 0f, 0f, 1f)
        tm.setTransform(rootInstance, modelMatrix)

        val lm = eng.lightManager
        if (keyLightEntity != 0) {
            val ki = lm.getInstance(keyLightEntity)
            if (ki != 0) {
                lm.setDirection(ki, -(3.2f + rotY * 3.0f), -5.0f, -3.0f)
            }
        }
        if (rimLightEntity != 0) {
            val ri = lm.getInstance(rimLightEntity)
            if (ri != 0) {
                lm.setDirection(ri, 4.0f, -(2.2f + rotX * 2.0f), 0.85f)
            }
        }
    }

    private fun updateCameraProjection() {
        val cam = camera ?: return
        if (viewWidth <= 0 || viewHeight <= 0) return
        val aspect = viewWidth.toDouble() / viewHeight.toDouble()
        val fov = 29.0
        baseDistance = (max(4.26, 2.68 / aspect) / (2.0 * tan(fov * PI / 360.0))).toFloat()
        cam.setProjection(fov, aspect, 0.1, 50.0, Camera.Fov.VERTICAL)
        updateCameraDistance()
    }

    private fun updateCameraDistance() {
        val cam = camera ?: return
        val z = baseDistance +
            0.84f * max(0f, abs(rotX) - 0.09f) +
            0.43f * max(0f, abs(rotY) - 0.25f)
        cam.lookAt(
            0.0, 0.0, z.toDouble(),
            0.0, 0.0, 0.0,
            0.0, 1.0, 0.0,
        )
    }

    private var lastFrameNanos = 0L

    override fun doFrame(frameTimeNanos: Long) {
        frameScheduled = false
        if (destroyed || paused) return
        val sc = swapChain ?: return
        val ren = renderer ?: return
        val vw = view ?: return
        if (!dirty || !uiHelper.isReadyToRender) return
        if (lastFrameNanos != 0L && (frameTimeNanos - lastFrameNanos) < 16_000_000L) {
            scheduleFrame()
            return
        }
        try {
            if (ren.beginFrame(sc, frameTimeNanos)) {
                lastFrameNanos = frameTimeNanos
                dirty = false
                ren.render(vw)
                ren.endFrame()
            } else {
                // Renderer busy; retry on next vsync without losing dirty state.
                scheduleFrame()
            }
        } catch (_: Throwable) {
            destroy()
            onFailure()
        }
    }

    fun destroy() {
        if (destroyed) return
        destroyed = true
        frameScheduled = false
        choreographer.removeFrameCallback(this)
        uiHelper.detach()
        runCatching {
            val eng = engine ?: return@runCatching
            asset?.let { assetLoader?.destroyAsset(it) }
            asset = null
            resourceLoader?.destroy()
            resourceLoader = null
            assetLoader?.destroy()
            assetLoader = null
            materialProvider?.destroyMaterials()
            materialProvider?.destroy()
            materialProvider = null
            screenTexture?.let { eng.destroyTexture(it) }
            screenTexture = null
            indirectLight?.let { eng.destroyIndirectLight(it) }
            indirectLight = null
            for (entity in listOf(keyLightEntity, rimLightEntity, fillLightEntity)) {
                if (entity != 0) {
                    scene?.remove(entity)
                    eng.destroyEntity(entity)
                    EntityManager.get().destroy(entity)
                }
            }
            if (cameraEntity != 0) {
                eng.destroyCameraComponent(cameraEntity)
                EntityManager.get().destroy(cameraEntity)
            }
            swapChain?.let { eng.destroySwapChain(it) }
            view?.let { eng.destroyView(it) }
            scene?.let { eng.destroyScene(it) }
            renderer?.let { eng.destroyRenderer(it) }
            eng.destroy()
        }
        engine = null
        renderer = null
        scene = null
        view = null
        camera = null
        swapChain = null
    }
}
