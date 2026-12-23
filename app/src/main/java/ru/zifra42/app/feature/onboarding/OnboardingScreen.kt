package ru.zifra42.app.feature.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.zifra42.app.core.datastore.SettingsStore
import ru.zifra42.app.core.designsystem.LocalZifraAnimationsEnabled
import ru.zifra42.app.core.designsystem.LocalZifraColors
import ru.zifra42.app.core.designsystem.ZifraBrandLogo
import ru.zifra42.app.core.designsystem.ZifraButton
import ru.zifra42.app.core.designsystem.ZifraColors
import ru.zifra42.app.core.designsystem.ZifraIcons
import ru.zifra42.app.core.designsystem.ZifraSegmentedControl
import ru.zifra42.app.core.designsystem.ZifraShapes
import ru.zifra42.app.core.designsystem.ZifraSpacing
import ru.zifra42.app.core.designsystem.ZifraTypography
import ru.zifra42.app.core.designsystem.rememberZifraHaptics
import ru.zifra42.app.core.model.ThemeMode
import ru.zifra42.app.core.model.UserSettings
import ru.zifra42.app.core.model.ZifraPalette

private const val STEP_COUNT = 4
private val eiosTabLabels = listOf("Оценки", "Задания", "Курсы", "Чат")
private val eiosTabDetails = listOf(
    "Пример ЭИОС · Средний балл и пропуски",
    "Пример ЭИОС · Что сдать на этой неделе",
    "Пример ЭИОС · Курсы и материалы PDF",
    "Пример ЭИОС · Переписки и вложения",
)

@Composable
fun OnboardingRoute(
    settings: UserSettings,
    settingsStore: SettingsStore,
    groups: List<String>,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    OnboardingScreen(
        settings = settings,
        groups = groups,
        modifier = modifier,
        onGroupSelected = { group -> scope.launch { settingsStore.selectGroup(group) } },
        onSubgroupSelected = { subgroup -> scope.launch { settingsStore.setSubgroup(subgroup) } },
        onPaletteSelected = { palette -> scope.launch { settingsStore.setPalette(palette) } },
        onThemeModeSelected = { mode -> scope.launch { settingsStore.setThemeMode(mode) } },
        onAnimationsChange = { enabled -> scope.launch { settingsStore.setAnimations(enabled) } },
        onSkip = { scope.launch { settingsStore.completeOnboarding() } },
        onFinish = { scope.launch { settingsStore.completeOnboarding() } },
    )
}

@Composable
fun OnboardingScreen(
    settings: UserSettings,
    groups: List<String>,
    modifier: Modifier = Modifier,
    onGroupSelected: (String) -> Unit = {},
    onSubgroupSelected: (Int) -> Unit = {},
    onPaletteSelected: (ZifraPalette) -> Unit = {},
    onThemeModeSelected: (ThemeMode) -> Unit = {},
    onAnimationsChange: (Boolean) -> Unit = {},
    onSkip: () -> Unit = {},
    onFinish: () -> Unit = {},
) {
    val colors = LocalZifraColors.current
    val animationsEnabled = LocalZifraAnimationsEnabled.current
    val inspection = LocalInspectionMode.current
    val density = LocalDensity.current
    val systemDark = isSystemInDarkTheme()
    val isNarrow = with(density) { LocalWindowInfo.current.containerSize.width.toDp() } < 350.dp
    val haptics = rememberZifraHaptics()
    val scope = rememberCoroutineScope()
    val showPhoneStage = density.fontScale < 1.65f
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { STEP_COUNT })
    val step = pagerState.currentPage
    val pagerOffsetProvider: () -> Float = remember(pagerState) {
        { (pagerState.currentPage + pagerState.currentPageOffsetFraction).coerceIn(0f, (STEP_COUNT - 1).toFloat()) }
    }

    // Hoisted interactive state synced 1:1 between the Filament 3D phone and bottom deck.
    var focusedPairIndex by rememberSaveable { mutableIntStateOf(0) }
    var eiosTab by rememberSaveable { mutableIntStateOf(0) }
    var showBells by rememberSaveable { mutableStateOf(false) }
    var countdownSeconds by remember { mutableIntStateOf(12 * 60 + 48) }

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(step, animationsEnabled, inspection, lifecycleOwner) {
        if (step != 0 || !animationsEnabled || inspection) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (countdownSeconds > 0) {
                delay(1000)
                countdownSeconds = (countdownSeconds - 1).coerceAtLeast(0)
            }
        }
    }

    val previewTokens = ZifraColors.tokens(settings.palette, settings.themeMode, systemDark)
    val sceneInk = if (step == 3) {
        previewTokens.scheduleAccent
    } else if (previewTokens.isLight) {
        Color(0xFF18181B)
    } else {
        Color(0xFFF3F3F5)
    }
    val atmosphericBg = animateColorAsState(
        targetValue = when {
            previewTokens.isLight -> colors.background
            step == 3 -> Color(PhoneScreenCanvas.bodyColorForPalette(settings.palette))
            else -> Color(0xFF0D0E11)
        },
        animationSpec = tween(durationMillis = if (animationsEnabled) 380 else 0),
        label = "onboardingBackdrop",
    )
    val atmosphericGlow = animateColorAsState(
        targetValue = sceneInk.copy(alpha = if (step == 3) (if (previewTokens.isLight) 0.12f else 0.18f) else 0.0f),
        animationSpec = tween(durationMillis = if (animationsEnabled) 380 else 0),
        label = "onboardingGlow",
    )

    fun goToStep(target: Int) {
        val clamped = target.coerceIn(0, STEP_COUNT - 1)
        scope.launch {
            if (animationsEnabled) pagerState.animateScrollToPage(clamped)
            else pagerState.scrollToPage(clamped)
        }
    }

    var lastHapticStep by remember { mutableIntStateOf(0) }
    LaunchedEffect(pagerState.settledPage) {
        if (pagerState.settledPage != lastHapticStep) {
            lastHapticStep = pagerState.settledPage
            haptics.tick()
        }
    }
    BackHandler(enabled = step > 0) { goToStep(step - 1) }

    val handleScreenAction: (PhoneScreenAction, Float, Float) -> Unit = { action, _, _ ->
        when (action) {
            is PhoneScreenAction.SelectPair -> focusedPairIndex = action.index.coerceIn(0, PhoneScreenCanvas.demoPairs.lastIndex)
            PhoneScreenAction.ToggleBells -> {
                showBells = !showBells
                haptics.confirm()
            }
            is PhoneScreenAction.SelectEiosTab -> eiosTab = action.tabIndex.coerceIn(0, eiosTabLabels.lastIndex)
            is PhoneScreenAction.SelectPalette -> {
                if (action.palette != settings.palette) onPaletteSelected(action.palette)
            }
            is PhoneScreenAction.JumpToStep -> goToStep(action.step)
            PhoneScreenAction.CycleDefault -> when (step) {
                0, 1 -> focusedPairIndex = (focusedPairIndex + 1) % PhoneScreenCanvas.demoPairs.size
                2 -> eiosTab = (eiosTab + 1) % eiosTabLabels.size
                else -> {
                    val all = ZifraPalette.entries
                    onPaletteSelected(all[(all.indexOf(settings.palette) + 1) % all.size])
                }
            }
        }
    }

    val isAmoled = settings.themeMode == ThemeMode.AMOLED
    val glowEndY = with(density) { 420.dp.toPx() }
    Column(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(if (isAmoled) Color.Black else atmosphericBg.value)
                if (atmosphericGlow.value.alpha > 0.001f) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(atmosphericGlow.value, Color.Transparent),
                            endY = glowEndY,
                        ),
                    )
                }
            }
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = ZifraSpacing.screenHorizontal),
    ) {
        // Story top bar with tappable progress segments.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = ZifraSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
        ) {
            ZifraBrandLogo(size = 26.dp, cornerRadius = 8.dp)
            if (!isNarrow && density.fontScale < 1.3f) {
                Text(
                    text = "Цифра 42",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
            Text(
                text = "${step + 1} / $STEP_COUNT",
                style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall),
                color = colors.textSecondary,
                maxLines = 1,
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp)
                    .semantics { contentDescription = "Шаг ${step + 1} из $STEP_COUNT" },
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(STEP_COUNT) { index ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(28.dp)
                            .clickable(role = Role.Tab) { goToStep(index) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(colors.textPrimary.copy(alpha = 0.16f)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        transformOrigin = TransformOrigin(0f, 0.5f)
                                        scaleX = (pagerOffsetProvider() - index + 1f).coerceIn(0f, 1f)
                                    }
                                    .clip(CircleShape)
                                    .background(sceneInk),
                            )
                        }
                    }
                }
            }
            if (step < STEP_COUNT - 1) {
                TextButton(onClick = onSkip) {
                    Text(
                        text = "Пропустить",
                        color = colors.textSecondary,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                    )
                }
            } else {
                Spacer(Modifier.width(12.dp).height(48.dp))
            }
        }

        // Dominant native 3D Filament stage.
        if (showPhoneStage) {
            InteractivePhoneStage(
                step = step,
                pagerOffsetProvider = pagerOffsetProvider,
                settings = settings,
                focusedPairIndex = focusedPairIndex,
                eiosTab = eiosTab,
                showBells = showBells,
                countdownSeconds = countdownSeconds,
                onScreenAction = handleScreenAction,
                onEdgeTap = { delta -> goToStep(step + delta) },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1.18f)
                    .heightIn(min = 210.dp, max = 420.dp),
            )
        }

        // Synced interactive bottom deck.
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            verticalAlignment = Alignment.Top,
            modifier = Modifier
                .fillMaxWidth()
                .weight(if (showPhoneStage) 0.92f else 1f),
        ) { currentStep ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(top = ZifraSpacing.xs, bottom = ZifraSpacing.xs),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
            ) {
                when (currentStep) {
                    0 -> OnboardingIntroDeck(
                        focusedPairIndex = focusedPairIndex,
                        countdownSeconds = countdownSeconds,
                        onSelectPair = {
                            focusedPairIndex = it
                            haptics.tick()
                        },
                    )
                    1 -> OnboardingGroupDeck(
                        settings = settings,
                        groups = groups,
                        showBells = showBells,
                        onGroupSelected = {
                            onGroupSelected(it)
                            haptics.confirm()
                        },
                        onSubgroupSelected = {
                            onSubgroupSelected(it)
                            haptics.tick()
                        },
                        onToggleBells = {
                            showBells = !showBells
                            haptics.confirm()
                        },
                    )
                    2 -> OnboardingEiosDeck(
                        activeTab = eiosTab,
                        onSelectTab = {
                            eiosTab = it
                            haptics.tick()
                        },
                    )
                    else -> OnboardingAppearanceDeck(
                        settings = settings,
                        onPaletteSelected = {
                            if (it != settings.palette) {
                                onPaletteSelected(it)
                                haptics.tick()
                            }
                        },
                        onThemeModeSelected = {
                            onThemeModeSelected(it)
                            haptics.tick()
                        },
                        onAnimationsChange = {
                            onAnimationsChange(it)
                            haptics.tick()
                        },
                    )
                }
            }
        }

        // Micro-hint + anchored story controls.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = ZifraSpacing.xs, bottom = ZifraSpacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
        ) {
            Text(
                text = when (step) {
                    0 -> "Крути, тапай 3D-экран или 2× тап для обзора 360°"
                    1 -> if (showBells) {
                        "Нажми «Скрыть звонки», чтобы вернуться к парам"
                    } else {
                        "Нажми «Посмотреть звонки»: экран обновится сразу"
                    }
                    2 -> "Переключай разделы прямо на 3D-телефоне или ниже"
                    else -> "Шрифт, плотность и размер текста доступны в профиле"
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
                maxLines = 2,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (step > 0) {
                    Surface(
                        onClick = { goToStep(step - 1) },
                        modifier = Modifier
                            .size(52.dp)
                            .semantics { contentDescription = "Назад" },
                        shape = RoundedCornerShape(16.dp),
                        color = colors.surfaceElevated,
                        contentColor = colors.textPrimary,
                        border = BorderStroke(1.dp, colors.border),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(ZifraIcons.ChevronLeft, contentDescription = null)
                        }
                    }
                }
                ZifraButton(
                    text = if (step == STEP_COUNT - 1) "Начать" else "Далее",
                    onClick = {
                        if (step == STEP_COUNT - 1) {
                            haptics.confirm()
                            onFinish()
                        } else {
                            goToStep(step + 1)
                        }
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                    leadingIcon = if (step == STEP_COUNT - 1) ZifraIcons.Check else null,
                )
            }
        }
    }
}

@Composable
private fun StoryHeading(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.headlineMedium.copy(
            fontSize = 25.sp,
            lineHeight = 29.sp,
            letterSpacing = (-0.5).sp,
            fontWeight = FontWeight.Bold,
        ),
        color = LocalZifraColors.current.textPrimary,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun OnboardingIntroDeck(
    focusedPairIndex: Int,
    countdownSeconds: Int,
    onSelectPair: (Int) -> Unit,
) {
    val colors = LocalZifraColors.current
    val pairs = PhoneScreenCanvas.demoPairs
    val idx = focusedPairIndex.coerceIn(0, pairs.lastIndex)
    val pair = pairs[idx]
    val secs = countdownSeconds.coerceIn(0, 4500)
    val fraction = (1f - secs / 4500f).coerceIn(0.06f, 0.99f)
    val mm = (secs / 60).toString().padStart(2, '0')
    val ss = (secs % 60).toString().padStart(2, '0')

    StoryHeading("Расписание всегда под рукой")

    // Live synced Agenda Detail Card matching Mini App IntroModal.
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.surface.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, colors.scheduleAccent.copy(alpha = 0.34f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Column(
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(colors.scheduleAccent)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = "${pair.num} пара",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onAccent,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
                Text(
                    text = pair.start,
                    style = ZifraTypography.tabular(MaterialTheme.typography.titleMedium),
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = pair.end,
                    style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall),
                    color = colors.textSecondary,
                )
            }
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(64.dp)
                    .background(colors.border),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = pair.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = pair.room,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                    )
                    Text(
                        text = "Осталось $mm:$ss",
                        style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall),
                        color = colors.scheduleAccent,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceSelected),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(colors.scheduleAccent),
                    )
                }
            }
        }
    }

    // 4 circular interactive pair buttons synced with 3D phone.
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        pairs.forEachIndexed { i, slot ->
            val selected = i == idx
            Surface(
                onClick = { onSelectPair(i) },
                modifier = Modifier
                    .size(44.dp)
                    .semantics { contentDescription = "${slot.num}-я пара: ${slot.title}" },
                shape = CircleShape,
                color = if (selected) colors.scheduleAccent else colors.surface,
                contentColor = if (selected) colors.onAccent else colors.textSecondary,
                border = BorderStroke(1.dp, if (selected) colors.scheduleAccent else colors.border),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = slot.num.toString(),
                        style = ZifraTypography.tabular(MaterialTheme.typography.titleSmall),
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OnboardingGroupDeck(
    settings: UserSettings,
    groups: List<String>,
    showBells: Boolean,
    onGroupSelected: (String) -> Unit,
    onSubgroupSelected: (Int) -> Unit,
    onToggleBells: () -> Unit,
) {
    val colors = LocalZifraColors.current
    StoryHeading("Ваша группа")

    if (groups.isEmpty()) {
        Text(
            text = "Список групп станет доступен после входа и загрузки расписания. Сейчас можно продолжить.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
        )
    } else {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            groups.forEach { group ->
                val selected = settings.group == group
                Surface(
                    onClick = { if (!selected) onGroupSelected(group) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .semantics { contentDescription = "Группа $group${if (selected) ", выбрана" else ""}" },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) colors.scheduleAccent.copy(alpha = 0.18f) else colors.surface,
                    contentColor = colors.textPrimary,
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) colors.scheduleAccent else colors.border,
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = group,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) colors.scheduleAccent else colors.textPrimary,
                        )
                        if (selected) {
                            Icon(ZifraIcons.Check, contentDescription = null, tint = colors.scheduleAccent, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }

    if (settings.group.isNotBlank()) {
        ZifraSegmentedControl(
            options = listOf(0, 1, 2),
            selected = settings.subgroup,
            label = {
                when (it) {
                    1 -> "1-я п/г"
                    2 -> "2-я п/г"
                    else -> "Вся группа"
                }
            },
            onSelect = onSubgroupSelected,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    // Live toggle switching the 3D phone sheet between pair details and official college bells.
    Surface(
        onClick = onToggleBells,
        modifier = Modifier.heightIn(min = 44.dp),
        shape = RoundedCornerShape(14.dp),
        color = if (showBells) colors.scheduleAccent.copy(alpha = 0.16f) else colors.surface,
        contentColor = if (showBells) colors.scheduleAccent else colors.textPrimary,
        border = BorderStroke(1.dp, if (showBells) colors.scheduleAccent else colors.border),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(ZifraIcons.Clock, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(
                text = if (showBells) "Скрыть звонки" else "Посмотреть звонки",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun OnboardingEiosDeck(
    activeTab: Int,
    onSelectTab: (Int) -> Unit,
) {
    val colors = LocalZifraColors.current
    val tab = activeTab.coerceIn(0, eiosTabLabels.lastIndex)
    StoryHeading("Больше чем расписание")
    Text(
        text = eiosTabDetails[tab],
        style = MaterialTheme.typography.bodyMedium,
        color = colors.textSecondary,
        textAlign = TextAlign.Center,
    )

    // Interactive 4-segment EIOS rail synced with 3D phone screen.
    ZifraSegmentedControl(
        options = listOf(0, 1, 2, 3),
        selected = tab,
        label = { eiosTabLabels[it] },
        onSelect = onSelectTab,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun OnboardingAppearanceDeck(
    settings: UserSettings,
    onPaletteSelected: (ZifraPalette) -> Unit,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onAnimationsChange: (Boolean) -> Unit,
) {
    val colors = LocalZifraColors.current
    val systemDark = isSystemInDarkTheme()
    StoryHeading("Сделаем по-вашему")
    Text(
        text = "${settings.palette.title} · ${PhoneScreenCanvas.paletteNote(settings.palette)}",
        style = MaterialTheme.typography.bodyMedium,
        color = colors.textSecondary,
        textAlign = TextAlign.Center,
    )

    // 6 centered tactile circular color swatches triggering 3D circular ink-spread wipe.
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ZifraPalette.entries.forEach { palette ->
            val selected = palette == settings.palette
            val preview = ZifraColors.tokens(palette, settings.themeMode, systemDark)
            val swatch = preview.accent
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.RadioButton) { onPaletteSelected(palette) }
                    .semantics {
                        contentDescription = "Палитра ${palette.title}${if (selected) ", выбрана" else ""}"
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(if (selected) 40.dp else 32.dp)
                        .clip(CircleShape)
                        .border(
                            width = if (selected) 2.dp else 0.dp,
                            color = if (selected) colors.textPrimary else Color.Transparent,
                            shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(swatch)
                            .border(1.dp, preview.border.copy(alpha = 0.5f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = ZifraIcons.Check,
                                contentDescription = null,
                                tint = preview.onAccent,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    ZifraSegmentedControl(
        options = listOf(ThemeMode.DARK, ThemeMode.LIGHT, ThemeMode.AMOLED),
        selected = if (settings.themeMode == ThemeMode.SYSTEM) ThemeMode.DARK else settings.themeMode,
        label = {
            when (it) {
                ThemeMode.LIGHT -> "Светлая"
                ThemeMode.AMOLED -> "OLED"
                else -> "Тёмная"
            }
        },
        onSelect = onThemeModeSelected,
        modifier = Modifier.fillMaxWidth(),
    )

    val animTint = if (settings.animationsEnabled) colors.scheduleAccent else colors.textSecondary
    Row(
        modifier = Modifier
            .clip(ZifraShapes.full)
            .background(animTint.copy(alpha = 0.14f))
            .border(1.dp, animTint.copy(alpha = 0.34f), ZifraShapes.full)
            .clickable(role = Role.Switch) { onAnimationsChange(!settings.animationsEnabled) }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = ZifraIcons.Sparkle,
            contentDescription = null,
            tint = animTint,
            modifier = Modifier.size(15.dp),
        )
        Text(
            text = if (settings.animationsEnabled) "Анимации: Вкл" else "Без анимаций",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = colors.textPrimary,
        )
    }
}
