package ru.zifra42.app.core.designsystem

import androidx.compose.animation.animateColorAsState
import ru.zifra42.app.feature.tour.tourTarget
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import ru.zifra42.app.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import ru.zifra42.app.core.model.ThemeMode

/**
 * Базовый каркас экранов Zifra. Фон рисует Scaffold, поэтому системные панели
 * остаются прозрачными в edge-to-edge режиме.
 */
@Composable
fun ZifraScaffold(
    modifier: Modifier = Modifier,
    bottomBar: @Composable () -> Unit = {},
    snackbarHostState: SnackbarHostState? = null,
    content: @Composable (PaddingValues) -> Unit,
) {
    val colors = LocalZifraColors.current
    val customBg = LocalZifraBackground.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        if (customBg.active) {
            ZifraCustomBackgroundLayer(config = customBg)
        }
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentColor = colors.textPrimary,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = bottomBar,
        snackbarHost = {
            if (snackbarHostState != null) {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Surface(
                        modifier = Modifier
                            .padding(horizontal = ZifraSpacing.lg, vertical = ZifraSpacing.sm)
                            .widthIn(max = 560.dp),
                        shape = ZifraShapes.small,
                        color = colors.surfaceElevated,
                        contentColor = colors.textPrimary,
                        border = BorderStroke(1.dp, colors.border),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = ZifraSpacing.lg, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
                        ) {
                            Text(
                                text = data.visuals.message,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            data.visuals.actionLabel?.let { action ->
                                TextButton(onClick = data::performAction) {
                                    Text(action, color = colors.accent)
                                }
                            }
                        }
                    }
                }
            }
        },
        content = content,
    )
    }
}

/** Описание вкладки нижней навигации. */
data class ZifraNavItem(
    val key: String,
    val label: String,
    val icon: ImageVector,
)

/** Официальный знак приложения Zifra 42 в аккуратной Graphite-рамке. */
@Composable
fun ZifraBrandLogo(
    modifier: Modifier = Modifier,
    size: Dp = 30.dp,
    cornerRadius: Dp = size * 0.28f,
) {
    val colors = LocalZifraColors.current
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(Color(0xFF060608))
            .border(width = 0.75.dp, color = colors.border, shape = shape)
            .semantics { contentDescription = "Zifra 42" },
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.zifra_logo),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .padding(1.dp)
                .clip(shape),
        )
    }
}

/**
 * Плавающая нижняя панель из трёх разделов с мягким растворением контента.
 * Индикатор один и движется пружиной между ячейками; содержимое экрана
 * получает нижний inset от Scaffold и не перекрывается панелью.
 */
@Composable
fun ZifraBottomNavigation(
    items: List<ZifraNavItem>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return
    val colors = LocalZifraColors.current
    val animationsEnabled = LocalZifraAnimationsEnabled.current
    val largeText = LocalDensity.current.fontScale >= 1.6f
    val selectedIndex = items.indexOfFirst { it.key == selectedKey }.coerceAtLeast(0)
    val customBgActive = LocalZifraBackground.current.active
    val dockShape = RoundedCornerShape(22.dp)
    val pillShape = RoundedCornerShape(18.dp)
    val dockBg = when {
        customBgActive -> colors.surface
        colors.isLight -> colors.surface.copy(alpha = 0.96f)
        else -> colors.surface.copy(alpha = 0.94f)
    }
    val dockBorder = when {
        customBgActive && !colors.isLight -> Color.White.copy(alpha = 0.16f)
        colors.isLight -> colors.border
        else -> Color.White.copy(alpha = 0.10f)
    }
    val fadeBottomColor = if (customBgActive) {
        colors.background.copy(alpha = if (colors.isLight) 0.84f else 0.78f)
    } else {
        colors.background
    }
    val isMonochrome = colors.isMonochrome
    val pillColor = if (isMonochrome && !colors.isLight) {
        colors.surfaceSelected
    } else {
        colors.accent.copy(alpha = 0.14f)
    }
    val activeContentColor = if (isMonochrome && !colors.isLight) colors.textPrimary else colors.accent
    val innerPad = 4.dp
    val itemGap = 4.dp
    val dockHeight = if (largeText) 58.dp else 56.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .drawWithCache {
                val topOffset = -28.dp.toPx()
                val fadeH = size.height + 28.dp.toPx()
                val brush = Brush.verticalGradient(
                    0f to Color.Transparent,
                    0.40f to fadeBottomColor.copy(alpha = fadeBottomColor.alpha * 0.65f),
                    0.72f to fadeBottomColor.copy(alpha = fadeBottomColor.alpha * 0.94f),
                    1f to fadeBottomColor,
                    startY = topOffset,
                    endY = size.height,
                )
                onDrawBehind {
                    drawRect(
                        brush = brush,
                        topLeft = Offset(0f, topOffset),
                        size = androidx.compose.ui.geometry.Size(size.width, fadeH),
                    )
                }
            }
            .navigationBarsPadding()
            .padding(start = 14.dp, end = 14.dp, bottom = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 564.dp),
            shape = dockShape,
            color = dockBg,
            border = BorderStroke(1.dp, dockBorder),
            shadowElevation = if (colors.isLight) 2.dp else 0.dp,
            tonalElevation = 0.dp,
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(innerPad),
            ) {
                val totalGaps = itemGap * (items.size - 1)
                val itemWidth = (maxWidth - totalGaps) / items.size
                val indicatorPos = animateFloatAsState(
                    targetValue = selectedIndex.toFloat(),
                    animationSpec = if (animationsEnabled) {
                        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 520f)
                    } else {
                        snap()
                    },
                    label = "dock-indicator-pos",
                )
                // Full-height sliding capsule wrapping both icon and label cleanly.
                Box(
                    modifier = Modifier
                        .width(itemWidth)
                        .height(dockHeight)
                        .graphicsLayer {
                            translationX = indicatorPos.value * (itemWidth.toPx() + itemGap.toPx())
                        }
                        .clip(pillShape)
                        .background(pillColor),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(dockHeight)
                        .selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(itemGap),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    items.forEach { item ->
                        val selected = item.key == selectedKey
                        val interaction = remember { MutableInteractionSource() }
                        val pressed by interaction.collectIsPressedAsState()
                        val pressScale by animateFloatAsState(
                            targetValue = if (pressed && animationsEnabled) 0.97f else 1f,
                            animationSpec = if (animationsEnabled) tween(durationMillis = ZifraMotion.pressMs, easing = ZifraMotion.standardEase) else snap(),
                            label = "dock-press",
                        )
                        val tint by animateColorAsState(
                            targetValue = if (selected) activeContentColor else colors.textSecondary,
                            animationSpec = if (animationsEnabled) ZifraMotion.quick() else snap(),
                            label = "dock-tint",
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .tourTarget("tour_tab_${item.key}")
                                .graphicsLayer {
                                    scaleX = pressScale
                                    scaleY = pressScale
                                }
                                .clip(pillShape)
                                .selectable(
                                    selected = selected,
                                    interactionSource = interaction,
                                    indication = null,
                                    onClick = { if (!selected) onSelect(item.key) },
                                    role = Role.Tab,
                                )
                                .padding(horizontal = ZifraSpacing.xs),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(if (largeText) 0.dp else 3.dp, Alignment.CenterVertically),
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = if (largeText) item.label else null,
                                tint = tint,
                                modifier = Modifier.size(if (largeText) 24.dp else 21.dp),
                            )
                            if (!largeText) {
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    ),
                                    color = tint,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Боковая навигация для широких окон (>= 600dp). Те же элементы и семантика,
 * что у нижней панели, но вертикально; выбранный раздел остаётся заметным.
 */
@Composable
fun ZifraNavigationRail(
    items: List<ZifraNavItem>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    compactHeight: Boolean,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return
    val colors = LocalZifraColors.current
    val animationsEnabled = LocalZifraAnimationsEnabled.current
    val density = LocalDensity.current
    val largeText = density.fontScale >= 1.6f
    val railWidth = if (largeText) 76.dp else 92.dp
    Surface(
        modifier = modifier.width(railWidth).fillMaxHeight(),
        color = colors.background,
        contentColor = colors.textPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(
                    vertical = if (compactHeight) ZifraSpacing.xs else ZifraSpacing.lg,
                    horizontal = ZifraSpacing.xs,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (!compactHeight) {
                ZifraBrandLogo(size = 42.dp, cornerRadius = 12.dp)
                Spacer(Modifier.height(ZifraSpacing.xl))
            }
            Column(
                modifier = Modifier.fillMaxWidth().selectableGroup(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items.forEach { item ->
                    val selected = item.key == selectedKey
                    val tint by animateColorAsState(
                        targetValue = if (selected) colors.textPrimary else colors.textSecondary,
                        animationSpec = if (animationsEnabled) ZifraMotion.quick() else snap(),
                        label = "rail-tint",
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = if (compactHeight) 52.dp else 64.dp)
                            .tourTarget("tour_tab_${item.key}")
                            .clip(ZifraShapes.small)
                            .background(if (selected) colors.surfaceSelected else Color.Transparent)
                            .selectable(
                                selected = selected,
                                onClick = { if (!selected) onSelect(item.key) },
                                role = Role.Tab,
                            )
                            .padding(horizontal = ZifraSpacing.xs, vertical = if (compactHeight) 4.dp else 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = if (largeText) item.label else null,
                            tint = tint,
                            modifier = Modifier.size(if (largeText) 25.dp else 22.dp),
                        )
                        if (!largeText) {
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                                color = tint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Адаптивный каркас: на телефоне остаётся плавающая нижняя панель, на
 * ширине >= 600dp она заменяется боковым рельсом. Контент получает
 * PaddingValues Scaffold и не перекрывается навигацией.
 */
@Composable
fun ZifraAdaptiveScaffold(
    items: List<ZifraNavItem>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    showBottomNavigation: Boolean = true,
    snackbarHostState: SnackbarHostState? = null,
    content: @Composable (PaddingValues) -> Unit,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val wide = maxWidth >= 600.dp
        val compactHeight = maxHeight < 440.dp
        Row(modifier = Modifier.fillMaxSize()) {
            if (wide) {
                ZifraNavigationRail(
                    compactHeight = compactHeight,
                    items = items,
                    selectedKey = selectedKey,
                    onSelect = onSelect,
                    modifier = Modifier.fillMaxHeight(),
                )
            }
            ZifraScaffold(
                modifier = Modifier.weight(1f),
                bottomBar = {
                    if (!wide && showBottomNavigation) {
                        ZifraBottomNavigation(
                            items = items,
                            selectedKey = selectedKey,
                            onSelect = onSelect,
                        )
                    }
                },
                snackbarHostState = snackbarHostState,
                content = content,
            )
        }
    }
}

/** Unified compositor-only tactile press scale. */
@Composable
fun Modifier.zifraPressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.97f,
    enabled: Boolean = true,
): Modifier {
    val animationsEnabled = LocalZifraAnimationsEnabled.current
    val pressed by interactionSource.collectIsPressedAsState()
    val scale = remember { Animatable(1f) }
    LaunchedEffect(pressed, animationsEnabled, enabled) {
        if (!animationsEnabled || !enabled) {
            scale.snapTo(1f)
            return@LaunchedEffect
        }
        if (pressed) {
            scale.animateTo(
                targetValue = pressedScale,
                animationSpec = tween(durationMillis = ZifraMotion.pressMs, easing = ZifraMotion.standardEase),
            )
        } else {
            scale.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 130, easing = ZifraMotion.standardEase),
            )
        }
    }
    return graphicsLayer {
        val s = scale.value
        scaleX = s
        scaleY = s
    }
}

/** Static indicator dot (zero decorative infinite loops). */
@Composable
fun LiveBreathingDot(
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 6.dp,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(color),
    )
}

/** Минимальный размер интерактивной области - 48dp. */
@Composable
fun ZifraIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = LocalZifraColors.current.textPrimary,
    filled: Boolean = false,
    enabled: Boolean = true,
) {
    val colors = LocalZifraColors.current
    val interaction = remember { MutableInteractionSource() }
    if (filled) {
        Surface(
            onClick = onClick,
            enabled = enabled,
            interactionSource = interaction,
            modifier = modifier
                .size(ZifraSpacing.touchTarget)
                .zifraPressScale(interaction, pressedScale = 0.92f, enabled = enabled),
            shape = CircleShape,
            color = colors.surfaceElevated,
            contentColor = tint,
            border = BorderStroke(1.dp, colors.border),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = contentDescription, modifier = Modifier.size(21.dp))
            }
        }
    } else {
        IconButton(
            onClick = onClick,
            enabled = enabled,
            interactionSource = interaction,
            modifier = modifier
                .size(ZifraSpacing.touchTarget)
                .zifraPressScale(interaction, pressedScale = 0.92f, enabled = enabled),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/** Компактная квадратная кнопка тулбара (38dp скруглённый квадрат внутри 44dp тап-зоны). */
@Composable
fun ZifraToolbarButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = LocalZifraColors.current.textSecondary,
    highlighted: Boolean = false,
    enabled: Boolean = true,
) {
    val colors = LocalZifraColors.current
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
            .clip(shape)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .size(38.dp)
                .zifraPressScale(interaction, pressedScale = 0.92f, enabled = enabled),
            shape = shape,
            color = if (highlighted) colors.scheduleAccent.copy(alpha = 0.14f) else colors.surface,
            border = BorderStroke(
                width = 1.dp,
                color = if (highlighted) colors.scheduleAccent.copy(alpha = 0.4f) else colors.border,
            ),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (highlighted) colors.scheduleAccent else tint,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }
}

enum class ZifraButtonStyle { PRIMARY, SECONDARY, GHOST }

@Composable
fun ZifraButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ZifraButtonStyle = ZifraButtonStyle.PRIMARY,
    enabled: Boolean = true,
    loading: Boolean = false,
    leadingIcon: ImageVector? = null,
) {
    val colors = LocalZifraColors.current
    val interaction = remember { MutableInteractionSource() }
    val shape = ZifraShapes.control
    val padding = PaddingValues(horizontal = ZifraSpacing.xl, vertical = ZifraSpacing.md)
    val content: @Composable RowScope.() -> Unit = {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(17.dp),
                strokeWidth = 2.dp,
                color = if (style == ZifraButtonStyle.PRIMARY) colors.onAccent else colors.textPrimary,
            )
            Spacer(Modifier.width(ZifraSpacing.sm))
        } else if (leadingIcon != null) {
            Icon(leadingIcon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(ZifraSpacing.sm))
        }
        Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    val pressModifier = modifier
        .heightIn(min = ZifraSpacing.touchTarget)
        .zifraPressScale(interaction, pressedScale = 0.97f, enabled = enabled && !loading)
    when (style) {
        ZifraButtonStyle.PRIMARY -> Button(
            onClick = onClick,
            enabled = enabled && !loading,
            modifier = pressModifier,
            shape = shape,
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.accent,
                contentColor = colors.onAccent,
                disabledContainerColor = colors.surfaceSelected,
                disabledContentColor = colors.textSecondary,
            ),
            contentPadding = padding,
            interactionSource = interaction,
            content = content,
        )
        ZifraButtonStyle.SECONDARY -> OutlinedButton(
            onClick = onClick,
            enabled = enabled && !loading,
            modifier = pressModifier,
            shape = shape,
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = colors.surfaceElevated,
                contentColor = colors.textPrimary,
                disabledContainerColor = colors.surface,
                disabledContentColor = colors.textSecondary,
            ),
            border = BorderStroke(1.dp, colors.border),
            contentPadding = padding,
            interactionSource = interaction,
            content = content,
        )
        ZifraButtonStyle.GHOST -> TextButton(
            onClick = onClick,
            enabled = enabled && !loading,
            modifier = pressModifier,
            shape = shape,
            colors = ButtonDefaults.textButtonColors(contentColor = colors.textPrimary),
            contentPadding = padding,
            interactionSource = interaction,
            content = content,
        )
    }
}

/** Keep small sets of choices together, using the actual label and icon widths. */
@Composable
internal fun ZifraChoiceGrid(
    maxColumns: Int,
    modifier: Modifier = Modifier,
    gap: Dp = ZifraSpacing.sm,
    content: @Composable () -> Unit,
) {
    Layout(content = content, modifier = modifier) { items, constraints ->
        if (items.isEmpty()) return@Layout layout(constraints.minWidth, constraints.minHeight) {}
        val spacing = gap.roundToPx()
        val minimum = ZifraSpacing.touchTarget.roundToPx()
        val widths = items.map { it.maxIntrinsicWidth(Constraints.Infinity).coerceAtLeast(minimum) }
        val widest = widths.max()
        val width = constraints.constrainWidth(widest * maxColumns + spacing * (maxColumns - 1))
        val columns = when {
            items.size <= maxColumns && widths.sum() + spacing * (items.size - 1) <= width -> items.size
            items.size % 2 == 0 && maxColumns >= 2 && 2 * widest + spacing <= width -> 2
            else -> 1
        }
        val cellWidth = (width - spacing * (columns - 1)) / columns
        val extra = (width - widths.sum() - spacing * (columns - 1)) / columns
        val cells = items.mapIndexed { index, item ->
            val w = if (columns == items.size && widest > cellWidth) widths[index] + extra else cellWidth
            item.measure(Constraints.fixedWidth(w))
        }
        val rows = cells.chunked(columns)
        val height = rows.sumOf { row -> row.maxOf { it.height } } + (rows.size - 1) * spacing
        layout(width, height) {
            var y = 0
            rows.forEach { row ->
                var x = 0
                val rowHeight = row.maxOf { it.height }
                row.forEach { cell ->
                    cell.placeRelative(x, y + (rowHeight - cell.height) / 2)
                    x += cell.width + spacing
                }
                y += rowHeight + spacing
            }
        }
    }
}

/** Двух- или многопозиционный переключатель со скользящей капсулой. */
@Composable
fun <T> ZifraSegmentedControl(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    continuousPositionProvider: (() -> Float)? = null,
) {
    val colors = LocalZifraColors.current
    val animationsEnabled = LocalZifraAnimationsEnabled.current
    val largeText = LocalDensity.current.fontScale >= 1.45f
    if (options.isEmpty()) return
    if (largeText && options.size > 2) {
        ZifraChoiceGrid(
            maxColumns = options.size,
            gap = ZifraSpacing.xxs,
            modifier = modifier
                .clip(ZifraShapes.small)
                .background(colors.surfaceElevated)
                .border(1.dp, colors.divider, ZifraShapes.small)
                .padding(3.dp)
                .selectableGroup(),
        ) {
            options.forEach { option ->
                val isSelected = option == selected
                val foreground by animateColorAsState(
                    targetValue = if (isSelected) colors.textPrimary else colors.textSecondary,
                    animationSpec = if (animationsEnabled) ZifraMotion.quick() else snap(),
                    label = "segment-foreground",
                )
                Box(
                    modifier = Modifier
                        .heightIn(min = 42.dp)
                        .clip(ZifraShapes.control)
                        .background(if (isSelected) (if (colors.isLight) colors.surface else colors.surfaceSelected) else Color.Transparent)
                        .selectable(
                            selected = isSelected,
                            onClick = { if (!isSelected) onSelect(option) },
                            role = Role.Tab,
                        )
                        .padding(horizontal = ZifraSpacing.sm, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label(option),
                        color = foreground,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        return
    }
    val selectedIndex = options.indexOf(selected).coerceAtLeast(0)
    val thumbColor = if (colors.isLight) colors.surface else colors.surfaceSelected
    // The box starts at the logical leading edge; graphicsLayer uses physical pixels.
    val slideDirection = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
    val slidePos by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = if (animationsEnabled) ZifraMotion.snappy() else snap(),
        label = "segment-thumb",
    )
    Box(
        modifier = modifier
            .height(androidx.compose.foundation.layout.IntrinsicSize.Min)
            .clip(ZifraShapes.small)
            .background(colors.surfaceElevated)
            .border(1.dp, colors.divider, ZifraShapes.small)
            .padding(3.dp)
            .selectableGroup(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(1f / options.size)
                .fillMaxHeight()
                .graphicsLayer {
                    val pos = continuousPositionProvider?.invoke() ?: slidePos
                    translationX = slideDirection * pos * size.width
                }
                .clip(ZifraShapes.control)
                .background(thumbColor),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            options.forEach { option ->
                val isSelected = option == selected
                val foreground by animateColorAsState(
                    targetValue = if (isSelected) colors.textPrimary else colors.textSecondary,
                    animationSpec = if (animationsEnabled) ZifraMotion.quick() else snap(),
                    label = "segment-foreground",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp)
                        .clip(ZifraShapes.control)
                        .selectable(
                            selected = isSelected,
                            onClick = { if (!isSelected) onSelect(option) },
                            role = Role.Tab,
                        )
                        .padding(horizontal = ZifraSpacing.sm, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label(option),
                        color = foreground,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** Готовый переключатель режима темы для экранов персонализации и галереи. */
@Composable
fun ThemeSelector(
    selected: ThemeMode,
    onSelect: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    ZifraSegmentedControl(
        options = ThemeMode.entries,
        selected = selected,
        label = {
            when (it) {
                ThemeMode.SYSTEM -> "Авто"
                ThemeMode.LIGHT -> "Светлая"
                ThemeMode.DARK -> "Тёмная"
                ThemeMode.AMOLED -> "OLED"
            }
        },
        onSelect = onSelect,
        modifier = modifier,
    )
}

@Composable
fun ZifraTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    leadingIcon: ImageVector? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    singleLine: Boolean = true,
    enabled: Boolean = true,
) {
    val colors = LocalZifraColors.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth().defaultMinSize(minHeight = ZifraSpacing.touchTarget),
        enabled = enabled,
        singleLine = singleLine,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it, color = colors.textSecondary.copy(alpha = 0.7f)) } },
        leadingIcon = leadingIcon?.let {
            { Icon(it, contentDescription = null, modifier = Modifier.size(20.dp)) }
        },
        trailingIcon = trailingIcon,
        shape = ZifraShapes.small,
        textStyle = MaterialTheme.typography.bodyLarge,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = colors.textPrimary,
            unfocusedTextColor = colors.textPrimary,
            disabledTextColor = colors.textSecondary,
            cursorColor = colors.accent,
            focusedBorderColor = colors.accent,
            unfocusedBorderColor = colors.border,
            disabledBorderColor = colors.divider,
            focusedLabelColor = colors.accent,
            unfocusedLabelColor = colors.textSecondary,
            focusedLeadingIconColor = colors.textSecondary,
            unfocusedLeadingIconColor = colors.textSecondary,
            focusedTrailingIconColor = colors.textPrimary,
            unfocusedTrailingIconColor = colors.textSecondary,
            focusedContainerColor = colors.surfaceElevated,
            unfocusedContainerColor = colors.surface,
            disabledContainerColor = colors.surface,
            focusedPlaceholderColor = colors.textSecondary,
            unfocusedPlaceholderColor = colors.textSecondary,
        ),
    )
}

@Composable
fun ZifraSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    onDragChange: ((Boolean) -> Unit)? = onCheckedChange,
) {
    val colors = LocalZifraColors.current
    val motion = LocalZifraAnimationsEnabled.current
    val haptics = rememberZifraHaptics()
    val pressed by interactionSource.collectIsPressedAsState()
    val onDrag by rememberUpdatedState(onDragChange)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    var drag by remember(checked) { mutableFloatStateOf(Float.NaN) }
    val resting by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = if (motion) spring(dampingRatio = 0.92f, stiffness = 520f) else snap(),
        label = "switchPosition",
    )
    val position = if (drag.isNaN()) resting else drag
    val held = pressed || !drag.isNaN()
    val width by animateDpAsState(
        targetValue = if (held) 23.dp else 19.dp,
        animationSpec = if (motion) tween(110) else snap(),
        label = "switchPress",
    )
    val checkedBlend = when {
        colors.isLight -> 0.85f
        colors.accent.luminance() > 0.70f -> 0.34f
        else -> 0.44f
    }
    val checkedTrack = lerp(colors.surfaceElevated, colors.accent, checkedBlend)
    val track = lerp(colors.surfaceElevated, checkedTrack, position)
    val trackBorder = lerp(
        colors.border,
        colors.accent.copy(alpha = 0.28f),
        position,
    )
    val checkedThumb = if (checkedTrack.luminance() > 0.36f) {
        colors.onAccent
    } else if (!colors.isLight) {
        Color(0xFFF4F4F5)
    } else {
        lerp(Color.White, colors.accent, 0.08f)
    }
    val offThumb = colors.textSecondary.copy(alpha = 0.62f)
    val thumb = lerp(offThumb, checkedThumb, position)
    val tap = if (onCheckedChange == null) Modifier else Modifier.toggleable(
        value = checked, enabled = enabled, role = Role.Switch,
        interactionSource = interactionSource, indication = null, onValueChange = onCheckedChange,
    )
    val gesture = if (!enabled || onDragChange == null) Modifier else Modifier.pointerInput(checked, rtl) {
        val travel = 18.dp.toPx() * if (rtl) -1 else 1
        var crossed = checked
        detectHorizontalDragGestures(
            onDragStart = {
                drag = if (checked) 1f else 0f
                crossed = checked
            },
            onDragCancel = { drag = Float.NaN },
            onDragEnd = {
                val value = drag >= 0.5f
                drag = Float.NaN
                if (checked != value) onDrag?.invoke(value)
            },
        ) { change, dx ->
            change.consume()
            drag = (drag + dx / travel).coerceIn(0f, 1f)
            val nowOn = drag >= 0.5f
            if (nowOn != crossed) {
                crossed = nowOn
                haptics.tick()
            }
        }
    }
    Box(
        modifier = modifier.size(48.dp, 48.dp).then(tap).then(gesture),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp, 26.dp)
                .clip(CircleShape)
                .background(if (enabled) track else colors.surfaceSelected)
                .border(1.dp, if (enabled) trackBorder else colors.border, CircleShape),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier.offset {
                    IntOffset((3.dp + (38.dp - width) * position).roundToPx(), 0)
                }.size(width, 20.dp).clip(CircleShape)
                    .background(if (enabled) thumb else colors.textSecondary.copy(alpha = 0.5f)),
            )
        }
    }
}

@Composable
fun ZifraCard(
    modifier: Modifier = Modifier,
    shape: Shape = ZifraShapes.card,
    color: Color = LocalZifraColors.current.surface,
    borderColor: Color = Color.Transparent,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalZifraColors.current
    val customBg = LocalZifraBackground.current
    val customBgActive = customBg.active
    val effectiveColor = if (customBgActive && color.alpha >= 0.99f) {
        color.copy(alpha = zifraWallpaperCardAlpha(colors, customBg.glassCards))
    } else {
        color
    }
    val effectiveBorder = when {
        borderColor != Color.Transparent -> BorderStroke(0.75.dp, borderColor)
        customBgActive -> BorderStroke(0.75.dp, colors.border.copy(alpha = 0.72f))
        colors.isLight -> BorderStroke(0.75.dp, colors.border)
        else -> BorderStroke(0.5.dp, colors.border.copy(alpha = 0.52f))
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = effectiveColor,
        contentColor = colors.textPrimary,
        border = effectiveBorder,
        tonalElevation = 0.dp,
        shadowElevation = if (colors.isLight && !customBgActive) 2.dp else 0.dp,
        content = { Column(modifier = Modifier.fillMaxWidth(), content = content) },
    )
}

@Composable
fun ZifraListItem(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leadingIcon: ImageVector? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
) {
    val colors = LocalZifraColors.current
    val interaction = remember { MutableInteractionSource() }
    val clickableModifier = if (onClick != null) {
        Modifier
            .zifraPressScale(interaction, pressedScale = 0.988f, enabled = enabled)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
    } else {
        Modifier
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .then(clickableModifier)
            .padding(horizontal = ZifraSpacing.lg, vertical = ZifraSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
    ) {
        if (leadingIcon != null) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(ZifraShapes.control)
                    .background(colors.surfaceElevated),
                contentAlignment = Alignment.Center,
            ) {
                Icon(leadingIcon, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(19.dp))
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (enabled) colors.textPrimary else colors.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            subtitle?.takeIf(String::isNotBlank)?.let { value ->
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            trailing()
        } else if (onClick != null) {
            Icon(
                imageVector = ZifraIcons.ChevronRight,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
fun ZifraSectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(top = ZifraSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f).semantics { heading() },
            style = MaterialTheme.typography.labelLarge,
            color = LocalZifraColors.current.textSecondary,
        )
        if (action != null && onAction != null) {
            TextButton(onClick = onAction, contentPadding = PaddingValues(horizontal = ZifraSpacing.sm)) {
                Text(action, style = MaterialTheme.typography.labelMedium, color = LocalZifraColors.current.accent)
            }
        }
    }
}

@Composable
fun ZifraEmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = LocalZifraColors.current
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = ZifraSpacing.xxl, vertical = ZifraSpacing.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(ZifraShapes.control)
                .background(colors.surfaceElevated)
                .border(1.dp, colors.border, ZifraShapes.control),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(24.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            ZifraButton(text = actionLabel, onClick = onAction, style = ZifraButtonStyle.SECONDARY)
        }
    }
}

@Composable
fun ZifraErrorState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Не удалось загрузить",
) {
    ZifraEmptyState(
        icon = ZifraIcons.WifiOff,
        title = title,
        message = message,
        modifier = modifier,
        actionLabel = "Повторить",
        onAction = onRetry,
    )
}

@Composable
fun ZifraLoadingState(
    modifier: Modifier = Modifier,
    label: String = "Загрузка",
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(ZifraSpacing.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(24.dp),
            strokeWidth = 2.dp,
            color = LocalZifraColors.current.accent,
        )
        Text(label, style = MaterialTheme.typography.bodySmall, color = LocalZifraColors.current.textSecondary)
    }
}

@Composable
fun ZifraSkeleton(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(8.dp),
) {
    val colors = LocalZifraColors.current
    val animationsEnabled = LocalZifraAnimationsEnabled.current
    val perfProfile = LocalZifraPerformanceProfile.current
    val inspection = LocalInspectionMode.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val shimmerAlpha = remember { Animatable(0.85f) }
    val shouldAnimate = animationsEnabled && perfProfile.tier != PerformanceTier.LOW_POWER && !inspection
    LaunchedEffect(shouldAnimate, lifecycleOwner) {
        if (!shouldAnimate) {
            shimmerAlpha.snapTo(1f)
            return@LaunchedEffect
        }
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                shimmerAlpha.animateTo(0.55f, tween(durationMillis = 850, easing = ZifraMotion.standardEase))
                shimmerAlpha.animateTo(1.0f, tween(durationMillis = 850, easing = ZifraMotion.standardEase))
            }
        }
    }
    Box(
        modifier = modifier
            .graphicsLayer { alpha = shimmerAlpha.value }
            .clip(shape)
            .background(colors.surfaceElevated),
    )
}

@Composable
fun ZifraDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissLabel: String = "Отмена",
) {
    val colors = LocalZifraColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textSecondary,
        shape = ZifraShapes.card,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(text, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(confirmLabel, color = colors.error) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(dismissLabel, color = colors.textSecondary) }
        },
    )
}

/**
 * Precision tactile slider (Linear / Teenage Engineering feel):
 * slim 6dp rounded track, crisp 18dp circular thumb that scales on hold,
 * optional detent haptics, optional custom track brush (e.g. hue spectrum),
 * and deferred `onValueChangeFinished` callback to prevent DataStore spam.
 */
@Composable
fun ZifraSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    onValueChangeFinished: ((Float) -> Unit)? = null,
    detentValues: List<Float> = emptyList(),
    trackBrush: Brush? = null,
    thumbColorOverride: Color? = null,
    enabled: Boolean = true,
) {
    val colors = LocalZifraColors.current
    val haptics = rememberZifraHaptics()
    val animationsEnabled = LocalZifraAnimationsEnabled.current
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val latestOnChange by rememberUpdatedState(onValueChange)
    val latestOnFinish by rememberUpdatedState(onValueChangeFinished)
    val latestDetents by rememberUpdatedState(detentValues)
    val latestRange by rememberUpdatedState(valueRange)
    var dragging by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val thumbScale by animateFloatAsState(
        targetValue = if (dragging && animationsEnabled) 1.18f else 1f,
        animationSpec = if (animationsEnabled) spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium) else snap(),
        label = "zifraSliderThumbScale",
    )
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val thumbFill = thumbColorOverride ?: if (colors.isLight) colors.surface else Color(0xFFF6F7FB)
    val thumbRing = if (thumbColorOverride != null) Color.White else colors.accent

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .semantics(mergeDescendants = true) {
                progressBarRangeInfo = ProgressBarRangeInfo(value.coerceIn(valueRange), valueRange)
                if (enabled) {
                    setProgress { target ->
                        val clamped = target.coerceIn(valueRange)
                        latestOnChange(clamped)
                        latestOnFinish?.invoke(clamped)
                        true
                    }
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                var lastDetent: Float? = null
                // Keep the emitted value for this gesture; a parent may recompose later.
                var lastDragValue: Float? = null
                fun valueAt(x: Float): Float {
                    val w = size.width.coerceAtLeast(1)
                    val pad = 10.dp.toPx()
                    val usable = (w - pad * 2f).coerceAtLeast(1f)
                    val f = ((x - pad) / usable).coerceIn(0f, 1f)
                    val raw = latestRange.start + f * (latestRange.endInclusive - latestRange.start)
                    return raw.coerceIn(latestRange.start, latestRange.endInclusive)
                }
                fun fireDetent(v: Float) {
                    val thresh = (latestRange.endInclusive - latestRange.start) * 0.025f
                    val hit = latestDetents.firstOrNull { kotlin.math.abs(v - it) <= thresh }
                    if (hit != null && hit != lastDetent) {
                        lastDetent = hit
                        haptics.tick()
                    } else if (hit == null) {
                        lastDetent = null
                    }
                }
                detectHorizontalDragGestures(
                    onDragStart = { pos ->
                        dragging = true
                        lastDetent = null
                        val v = valueAt(pos.x)
                        lastDragValue = v
                        fireDetent(v)
                        latestOnChange(v)
                    },
                    onDragCancel = {
                        dragging = false
                        lastDetent = null
                        lastDragValue = null
                    },
                    onDragEnd = {
                        dragging = false
                        lastDetent = null
                        lastDragValue?.let { latestOnFinish?.invoke(it) }
                        lastDragValue = null
                    },
                ) { change, _ ->
                    change.consume()
                    val v = valueAt(change.position.x)
                    lastDragValue = v
                    fireDetent(v)
                    latestOnChange(v)
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { pos ->
                    val w = size.width.coerceAtLeast(1)
                    val pad = 10.dp.toPx()
                    val usable = (w - pad * 2f).coerceAtLeast(1f)
                    val f = ((pos.x - pad) / usable).coerceIn(0f, 1f)
                    val v = (latestRange.start + f * (latestRange.endInclusive - latestRange.start))
                        .coerceIn(latestRange.start, latestRange.endInclusive)
                    haptics.tick()
                    latestOnChange(v)
                    latestOnFinish?.invoke(v)
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        val pad = 10.dp
        val trackWidth = (maxWidth - pad * 2).coerceAtLeast(1.dp)
        // Base track
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = pad)
                .height(6.dp)
                .clip(CircleShape)
                .then(
                    if (trackBrush != null) Modifier.background(trackBrush)
                    else Modifier.background(colors.surfaceSelected),
                ),
        ) {
            if (trackBrush == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(colors.accent),
                )
            }
        }
        // Detent micro-dots on default tracks
        if (trackBrush == null && detentValues.isNotEmpty()) {
            detentValues.forEach { d ->
                val df = ((d - valueRange.start) / span).coerceIn(0f, 1f)
                if (df in 0.04f..0.96f) {
                    Box(
                        modifier = Modifier
                            .offset(x = pad + trackWidth * df - 2.dp)
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(
                                if (df <= fraction) colors.onAccent.copy(alpha = 0.45f)
                                else colors.textSecondary.copy(alpha = 0.45f),
                            ),
                    )
                }
            }
        }
        // Tactile circular thumb
        Box(
            modifier = Modifier
                .offset(x = pad + trackWidth * fraction - 9.dp)
                .size(18.dp)
                .graphicsLayer {
                    scaleX = thumbScale
                    scaleY = thumbScale
                }
                .clip(CircleShape)
                .background(thumbFill)
                .border(2.dp, thumbRing, CircleShape),
        )
    }
}
