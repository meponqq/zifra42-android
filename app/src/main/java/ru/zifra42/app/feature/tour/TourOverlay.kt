package ru.zifra42.app.feature.tour

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import ru.zifra42.app.core.designsystem.LocalZifraColors
import ru.zifra42.app.core.designsystem.ZifraButton
import ru.zifra42.app.core.designsystem.ZifraIcons
import ru.zifra42.app.core.designsystem.ZifraShapes
import ru.zifra42.app.core.designsystem.ZifraSpacing
import ru.zifra42.app.core.designsystem.ZifraTypography
import ru.zifra42.app.core.notifications.SystemPermissionHelper
import kotlin.math.roundToInt

/** Реестр экранных координат целевых элементов для spotlight-экскурсии. */
val LocalTourRegistry = staticCompositionLocalOf<SnapshotStateMap<String, Rect>> {
    mutableStateMapOf()
}

/** Регистрирует границы элемента в координатах корневого окна для подсветки в TourOverlay. */
fun Modifier.tourTarget(id: String): Modifier = composed {
    val registry = LocalTourRegistry.current
    onGloballyPositioned { coords ->
        if (coords.isAttached) {
            registry[id] = coords.boundsInRoot()
        }
    }
}

internal data class TourStep(
    val key: String,
    val route: String,
    val title: String,
    val text: String,
    val targetId: String,
    val tabKey: String,
    val showMotionToggle: Boolean = false,
    val showPermissionSetup: Boolean = false,
)

internal val defaultTourSteps: List<TourStep> = listOf(
    TourStep(
        key = "schedule",
        route = "Главная · расписание",
        title = "Расписание и дни",
        text = "Свайпай дни влево-вправо. Нажми на пару, чтобы увидеть корпус, этаж, кабинет и заметки.",
        targetId = "tour_schedule",
        tabKey = "home",
    ),
    TourStep(
        key = "bells",
        route = "Главная · звонки",
        title = "Расписание звонков",
        text = "Нажми на часы сверху, чтобы узнать время колледжа, таймер до звонка и перемены.",
        targetId = "tour_bells",
        tabKey = "home",
    ),
    TourStep(
        key = "eios",
        route = "Вкладка ЭИОС",
        title = "Оценки, задания и чаты",
        text = "Средний балл, аналитика по предметам, отправка файлов по заданиям и переписки.",
        targetId = "tour_tab_eios",
        tabKey = "eios",
    ),
    TourStep(
        key = "notify",
        route = "Уведомления и работа в фоне",
        title = "Включите уведомления",
        text = "Чтобы получать новые оценки, пропуски, замены и напоминания о парах без задержек, разрешите уведомления и фоновую работу.",
        targetId = "tour_tab_profile",
        tabKey = "profile",
        showPermissionSetup = true,
    ),
    TourStep(
        key = "style",
        route = "Профиль · оформление",
        title = "Темы и анимации",
        text = "Меняй палитру и шрифт или полностью отключи анимации в один тап.",
        targetId = "tour_tab_profile",
        tabKey = "profile",
        showMotionToggle = true,
    ),
)

/**
 * Короткая spotlight-экскурсия по основным экранам в стиле Mini App:
 * вырез вокруг целевого элемента, свайпы, кнопка «Пропустить» и быстрое отключение анимаций.
 */
@Composable
fun TourOverlay(
    visible: Boolean,
    animationsEnabled: Boolean,
    onToggleAnimations: (Boolean) -> Unit,
    onSelectTab: (String) -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!visible) return

    val colors = LocalZifraColors.current
    val density = LocalDensity.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val registry = LocalTourRegistry.current
    val steps = defaultTourSteps
    var index by rememberSaveable { mutableIntStateOf(0) }
    val safeIndex = index.coerceIn(0, steps.lastIndex)
    val step = steps[safeIndex]
    val isLast = safeIndex == steps.lastIndex

    var permissions by remember { mutableStateOf(SystemPermissionHelper.readSnapshot(context)) }
    var notificationPromptAttempted by rememberSaveable { mutableStateOf(false) }
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissions = SystemPermissionHelper.readSnapshot(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        permissions = SystemPermissionHelper.readSnapshot(context)
        if (!permissions.notificationsGranted && !granted && notificationPromptAttempted) {
            SystemPermissionHelper.openAppNotificationSettings(context)
        }
        notificationPromptAttempted = true
    }

    fun requestNotificationsFromTour() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationPromptAttempted) {
            notificationPromptAttempted = true
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            SystemPermissionHelper.openAppNotificationSettings(context)
        }
    }

    BackHandler(enabled = visible) {
        index = 0
        onFinish()
    }

    LaunchedEffect(safeIndex, visible) {
        if (visible) {
            onSelectTab(step.tabKey)
        }
    }

    fun finishTour() {
        index = 0
        onFinish()
    }

    fun goNext() {
        if (isLast) finishTour() else index = (safeIndex + 1).coerceAtMost(steps.lastIndex)
    }

    fun goPrev() {
        if (safeIndex > 0) index = safeIndex - 1
    }

    val rawRect = registry[step.targetId]
    val padPx = with(density) { 8.dp.toPx() }
    val cornerPx = with(density) { 16.dp.toPx() }
    val strokePx = with(density) { 1.5.dp.toPx() }
    val gapPx = with(density) { 14.dp.toPx() }
    val edgeMarginPx = with(density) { 16.dp.toPx() }
    val estCardHeightPx = with(density) {
        when {
            step.showPermissionSetup -> 408.dp
            step.showMotionToggle -> 268.dp
            else -> 224.dp
        }.toPx()
    }
    val swipeThresholdPx = with(density) { 48.dp.toPx() }
    val safePadding = WindowInsets.safeDrawing.asPaddingValues()

    val moveSpec = if (animationsEnabled) {
        spring<Float>(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow)
    } else {
        snap()
    }

    val animLeft by animateFloatAsState(
        targetValue = (rawRect?.left ?: 0f) - padPx,
        animationSpec = moveSpec,
        label = "tourSpotLeft",
    )
    val animTop by animateFloatAsState(
        targetValue = (rawRect?.top ?: 0f) - padPx,
        animationSpec = moveSpec,
        label = "tourSpotTop",
    )
    val animWidth by animateFloatAsState(
        targetValue = (rawRect?.width ?: 0f) + padPx * 2f,
        animationSpec = moveSpec,
        label = "tourSpotWidth",
    )
    val animHeight by animateFloatAsState(
        targetValue = (rawRect?.height ?: 0f) + padPx * 2f,
        animationSpec = moveSpec,
        label = "tourSpotHeight",
    )

    val scrimColor = Color.Black.copy(alpha = 0.72f)
    val accentOutline = colors.scheduleAccent.copy(alpha = 0.85f)
    val cardBorderBrush = remember(colors.isLight, colors.border, colors.scheduleAccent) {
        Brush.verticalGradient(
            colors = listOf(
                if (colors.isLight) colors.border else Color.White.copy(alpha = 0.14f),
                colors.border,
            ),
        )
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val containerH = with(density) { maxHeight.toPx() }
        val topInsetPx = with(density) { safePadding.calculateTopPadding().toPx() }
        val bottomInsetPx = with(density) { safePadding.calculateBottomPadding().toPx() }

        // Scrim + cutout spotlight rendered offscreen so BlendMode.Clear punches through cleanly.
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = ::finishTour,
                ),
        ) {
            drawRect(color = scrimColor)
            if (rawRect != null && rawRect.width > 0f && rawRect.height > 0f) {
                val safeLeft = animLeft.coerceAtLeast(4f)
                val safeTop = animTop.coerceAtLeast(4f)
                val safeW = animWidth.coerceAtMost(size.width - safeLeft - 4f).coerceAtLeast(8f)
                val safeH = animHeight.coerceAtMost(size.height - safeTop - 4f).coerceAtLeast(8f)
                drawRoundRect(
                    color = Color.Transparent,
                    topLeft = Offset(safeLeft, safeTop),
                    size = Size(safeW, safeH),
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                    blendMode = BlendMode.Clear,
                )
                drawRoundRect(
                    color = accentOutline,
                    topLeft = Offset(safeLeft, safeTop),
                    size = Size(safeW, safeH),
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                    style = Stroke(width = strokePx),
                )
            }
        }

        val targetCenterY = rawRect?.let { (it.top + it.bottom) / 2f } ?: (containerH * 0.5f)
        val placeBelow = rawRect != null && targetCenterY < containerH * 0.52f
        val rawCardTop = when {
            rawRect == null -> (containerH - estCardHeightPx) / 2f
            placeBelow -> (rawRect.bottom + padPx + gapPx)
            else -> (rawRect.top - padPx - gapPx - estCardHeightPx)
        }
        val minTop = topInsetPx + edgeMarginPx
        val maxTop = (containerH - bottomInsetPx - edgeMarginPx - estCardHeightPx).coerceAtLeast(minTop)
        val cardTopPx = rawCardTop.coerceIn(minTop, maxTop)

        var dragAccum by remember(safeIndex) { mutableFloatStateOf(0f) }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(0, cardTopPx.roundToInt()) }
                .padding(horizontal = ZifraSpacing.lg),
            contentAlignment = Alignment.TopCenter,
        ) {
            Surface(
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .fillMaxWidth()
                    .pointerInput(safeIndex) {
                        detectHorizontalDragGestures(
                            onDragStart = { dragAccum = 0f },
                            onDragCancel = { dragAccum = 0f },
                            onHorizontalDrag = { _, dragAmount -> dragAccum += dragAmount },
                            onDragEnd = {
                                if (dragAccum <= -swipeThresholdPx) {
                                    goNext()
                                } else if (dragAccum >= swipeThresholdPx) {
                                    goPrev()
                                }
                                dragAccum = 0f
                            },
                        )
                    },
                shape = ZifraShapes.card,
                color = colors.surfaceElevated,
                contentColor = colors.textPrimary,
                border = BorderStroke(1.dp, cardBorderBrush),
                shadowElevation = 6.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = step.route,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.scheduleAccent,
                            maxLines = 1,
                        )
                        Text(
                            text = "${safeIndex + 1} / ${steps.size}",
                            style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall),
                            color = colors.textSecondary,
                        )
                        Text(
                            text = "Пропустить",
                            modifier = Modifier
                                .clip(ZifraShapes.tiny)
                                .clickable(role = Role.Button, onClick = ::finishTour)
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textSecondary,
                        )
                    }

                    Text(
                        text = step.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                    )
                    Text(
                        text = step.text,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )

                    if (step.showPermissionSetup) {
                        TourPermissionCard(
                            notificationsGranted = permissions.notificationsGranted,
                            exactAlarmsGranted = permissions.exactAlarmsGranted,
                            ignoringBatteryOptimizations = permissions.ignoringBatteryOptimizations,
                            onEnableNotifications = ::requestNotificationsFromTour,
                            onEnableExactAlarms = { SystemPermissionHelper.openExactAlarmSettings(context) },
                            onEnableBattery = { SystemPermissionHelper.openBatteryOptimizationSettings(context) },
                        )
                    }

                    if (step.showMotionToggle) {
                        val chipTint = if (animationsEnabled) colors.scheduleAccent else colors.textSecondary
                        Row(
                            modifier = Modifier
                                .clip(ZifraShapes.full)
                                .background(chipTint.copy(alpha = 0.14f))
                                .border(1.dp, chipTint.copy(alpha = 0.34f), ZifraShapes.full)
                                .clickable(role = Role.Switch) { onToggleAnimations(!animationsEnabled) }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = ZifraIcons.Sparkle,
                                contentDescription = null,
                                tint = chipTint,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = if (animationsEnabled) "Анимации: Вкл" else "Анимации: Выкл",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary,
                            )
                        }
                    }

                    Spacer(Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            repeat(steps.size) { dot ->
                                val active = dot == safeIndex
                                Box(
                                    modifier = Modifier
                                        .height(6.dp)
                                        .width(if (active) 18.dp else 6.dp)
                                        .clip(CircleShape)
                                        .background(if (active) colors.scheduleAccent else colors.border),
                                )
                            }
                        }
                        if (safeIndex > 0) {
                            TextButton(onClick = ::goPrev) {
                                Text("Назад", color = colors.textSecondary)
                            }
                        }
                        if (step.showPermissionSetup && !permissions.notificationsGranted) {
                            TextButton(onClick = ::goNext) {
                                Text("Позже", color = colors.textSecondary)
                            }
                            ZifraButton(
                                text = "Включить",
                                onClick = ::requestNotificationsFromTour,
                            )
                        } else {
                            ZifraButton(
                                text = if (isLast) "Готово" else "Далее",
                                onClick = ::goNext,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TourPermissionCard(
    notificationsGranted: Boolean,
    exactAlarmsGranted: Boolean,
    ignoringBatteryOptimizations: Boolean,
    onEnableNotifications: () -> Unit,
    onEnableExactAlarms: () -> Unit,
    onEnableBattery: () -> Unit,
) {
    val colors = LocalZifraColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ZifraShapes.small)
            .background(colors.surface)
            .border(1.dp, colors.border, ZifraShapes.small)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        TourPermissionRow(
            title = "Уведомления на телефоне",
            subtitle = "Оценки, пропуски, замены и пары",
            granted = notificationsGranted,
            actionLabel = "Включить",
            onAction = onEnableNotifications,
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            TourPermissionRow(
                title = "Точные напоминания",
                subtitle = "Сигнал перед парой без задержек",
                granted = exactAlarmsGranted,
                actionLabel = "Разрешить",
                onAction = onEnableExactAlarms,
            )
        }
        TourPermissionRow(
            title = "Фоновая работа",
            subtitle = "Не усыплять ЭИОС и доставки пушей",
            granted = ignoringBatteryOptimizations,
            actionLabel = "Разрешить",
            onAction = onEnableBattery,
        )
    }
}

@Composable
private fun TourPermissionRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
) {
    val colors = LocalZifraColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ZifraShapes.tiny)
            .then(if (!granted) Modifier.clickable(role = Role.Button, onClick = onAction) else Modifier)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
            )
        }
        if (granted) {
            Row(
                modifier = Modifier
                    .clip(ZifraShapes.full)
                    .background(colors.success.copy(alpha = 0.14f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = ZifraIcons.Check,
                    contentDescription = null,
                    tint = colors.success,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = "Вкл",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.success,
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .clip(ZifraShapes.full)
                    .background(colors.scheduleAccent.copy(alpha = 0.16f))
                    .border(1.dp, colors.scheduleAccent.copy(alpha = 0.36f), ZifraShapes.full)
                    .padding(horizontal = 9.dp, vertical = 4.dp),
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.scheduleAccent,
                )
            }
        }
    }
}
