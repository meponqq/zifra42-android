package ru.zifra42.app.feature.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import ru.zifra42.app.core.datastore.SettingsStore
import ru.zifra42.app.core.designsystem.LocalZifraAnimationsEnabled
import ru.zifra42.app.core.designsystem.LocalZifraColors
import ru.zifra42.app.core.designsystem.ZifraBrandLogo
import ru.zifra42.app.core.designsystem.ZifraButton
import ru.zifra42.app.core.designsystem.ZifraButtonStyle
import ru.zifra42.app.core.designsystem.ZifraCard
import ru.zifra42.app.core.designsystem.ZifraChoiceGrid
import ru.zifra42.app.core.designsystem.ZifraColors
import ru.zifra42.app.core.designsystem.ZifraIcons
import ru.zifra42.app.core.designsystem.ZifraSegmentedControl
import ru.zifra42.app.core.designsystem.ZifraShapes
import ru.zifra42.app.core.designsystem.ZifraSpacing
import ru.zifra42.app.core.model.ThemeMode
import ru.zifra42.app.core.model.UserSettings
import ru.zifra42.app.core.model.ZifraPalette

private const val STEP_COUNT = 4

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
    onSkip: () -> Unit = {},
    onFinish: () -> Unit = {},
) {
    val colors = LocalZifraColors.current
    val animationsEnabled = LocalZifraAnimationsEnabled.current
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val showPhoneStage = density.fontScale < 1.65f
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { STEP_COUNT })
    val step = pagerState.currentPage
    val pagerOffset = (pagerState.currentPage + pagerState.currentPageOffsetFraction).coerceIn(0f, (STEP_COUNT - 1).toFloat())

    fun goToStep(target: Int) {
        val clamped = target.coerceIn(0, STEP_COUNT - 1)
        scope.launch {
            if (animationsEnabled) pagerState.animateScrollToPage(clamped)
            else pagerState.scrollToPage(clamped)
        }
    }

    LaunchedEffect(pagerState.settledPage) {
        if (settings.hapticsEnabled && pagerState.settledPage > 0) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }
    BackHandler(enabled = step > 0) { goToStep(step - 1) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        colors.scheduleAccent.copy(alpha = 0.14f),
                        Color.Transparent,
                    ),
                    endY = with(density) { 360.dp.toPx() },
                ),
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = ZifraSpacing.screenHorizontal),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = ZifraSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
        ) {
            ZifraBrandLogo(size = 28.dp, cornerRadius = 8.dp)
            Text(
                text = "ZIFRA 42",
                style = MaterialTheme.typography.labelLarge,
                color = colors.textPrimary,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.6.sp,
            )
            Spacer(Modifier.weight(1f))
            if (step < STEP_COUNT - 1) {
                TextButton(onClick = onSkip) {
                    Text("Пропустить", color = colors.textSecondary)
                }
            } else {
                Spacer(Modifier.height(48.dp))
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = "Шаг ${step + 1} из $STEP_COUNT" },
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            repeat(STEP_COUNT) { index ->
                val fill by animateColorAsState(
                    targetValue = if (index <= step) colors.scheduleAccent else colors.border,
                    animationSpec = tween(220),
                    label = "stepFill",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(fill),
                )
            }
        }
        Spacer(Modifier.height(ZifraSpacing.sm))

        if (showPhoneStage) {
            InteractivePhoneStage(
                step = step,
                pagerOffset = pagerOffset,
                settings = settings,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (step == 0) 324.dp else 248.dp),
            )
        }

        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) { currentStep ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(top = ZifraSpacing.sm, bottom = ZifraSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
            ) {
                when (currentStep) {
                    0 -> OnboardingIntro()
                    1 -> OnboardingGroupStep(
                        settings = settings,
                        groups = groups,
                        onGroupSelected = onGroupSelected,
                        onSubgroupSelected = onSubgroupSelected,
                    )
                    2 -> OnboardingFeaturesStep()
                    else -> OnboardingAppearanceStep(
                        settings = settings,
                        onPaletteSelected = onPaletteSelected,
                        onThemeModeSelected = onThemeModeSelected,
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = ZifraSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
        ) {
            if (step > 0) {
                ZifraButton(
                    text = "Назад",
                    onClick = { goToStep(step - 1) },
                    modifier = Modifier.weight(1f),
                    style = ZifraButtonStyle.SECONDARY,
                    leadingIcon = ZifraIcons.ChevronLeft,
                )
            }
            ZifraButton(
                text = if (step == STEP_COUNT - 1) "Начать" else "Далее",
                onClick = { if (step == STEP_COUNT - 1) onFinish() else goToStep(step + 1) },
                modifier = Modifier.weight(if (step > 0) 1.4f else 1f),
                leadingIcon = if (step == STEP_COUNT - 1) ZifraIcons.Check else null,
            )
        }
    }
}

@Composable
private fun OnboardingStepTitle(eyebrow: String, title: String, text: String) {
    val colors = LocalZifraColors.current
    Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.xs)) {
        Text(
            text = eyebrow.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = colors.scheduleAccent,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.2.sp,
        )
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = colors.textPrimary,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
        )
    }
}

@Composable
private fun OnboardingIntro() {
    val colors = LocalZifraColors.current
    OnboardingStepTitle(
        eyebrow = "Расписание",
        title = "Расписание всегда под рукой",
        text = "День или неделя, замены, звонки и перемены. Покрутите телефон выше или нажмите на пару, чтобы попробовать.",
    )
    ZifraCard {
        Row(
            modifier = Modifier.padding(ZifraSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(ZifraShapes.control)
                    .background(colors.scheduleAccent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(ZifraIcons.Sparkle, contentDescription = null, tint = colors.scheduleAccent, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Живой статус пары",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Прогресс занятия, обратный отсчёт и быстрый просмотр кабинета.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun OnboardingGroupStep(
    settings: UserSettings,
    groups: List<String>,
    onGroupSelected: (String) -> Unit,
    onSubgroupSelected: (Int) -> Unit,
) {
    val colors = LocalZifraColors.current
    OnboardingStepTitle(
        eyebrow = "Группа",
        title = "Ваша группа",
        text = "Выберите группу и подгруппу, чтобы сразу открывать нужное расписание.",
    )
    if (groups.isEmpty()) {
        ZifraCard {
            Text(
                text = "Список групп станет доступен после входа и загрузки расписания. Сейчас можно продолжить без выбора.",
                modifier = Modifier.padding(ZifraSpacing.lg),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm)) {
            groups.forEach { group ->
                val selected = settings.group == group
                Surface(
                    onClick = { if (!selected) onGroupSelected(group) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = ZifraSpacing.touchTarget)
                        .semantics { contentDescription = "Группа $group${if (selected) ", выбрана" else ""}" },
                    shape = ZifraShapes.control,
                    color = if (selected) colors.surfaceSelected else colors.surface,
                    contentColor = colors.textPrimary,
                    border = BorderStroke(
                        1.dp,
                        if (selected) colors.scheduleAccent.copy(alpha = 0.72f) else colors.border,
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = ZifraSpacing.lg, vertical = ZifraSpacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(group, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                if (selected) "Выбрана" else "Демо-группа",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) colors.scheduleAccent else colors.textSecondary,
                            )
                        }
                        if (selected) {
                            Icon(ZifraIcons.Check, contentDescription = null, tint = colors.scheduleAccent)
                        }
                    }
                }
            }
            if (settings.group.isNotBlank()) {
                Spacer(Modifier.height(ZifraSpacing.xs))
                Text(
                    text = "Подгруппа",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary,
                )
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
        }
    }
}

@Composable
private fun OnboardingFeaturesStep() {
    OnboardingStepTitle(
        eyebrow = "ЭИОС",
        title = "Больше чем расписание",
        text = "Оценки, задания, курсы, чат и умные напоминания в одном приложении.",
    )
    OnboardingFeature(
        icon = ZifraIcons.Calendar,
        title = "Вход через Telegram или ЭИОС",
        text = "Один профиль учебного аккаунта: подтвердите вход в боте или введите данные ЭИОС.",
    )
    OnboardingFeature(
        icon = ZifraIcons.Eios,
        title = "Учебный журнал и материалы",
        text = "Средний балл, посещаемость, сроки работ и встроенный просмотр PDF.",
    )
    OnboardingFeature(
        icon = ZifraIcons.NotificationsActive,
        title = "Умные уведомления",
        text = "Напоминание за 5-30 минут с кнопкой «Отложить», замены и прогресс текущей пары.",
    )
}

@Composable
private fun OnboardingFeature(icon: ImageVector, title: String, text: String) {
    val colors = LocalZifraColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
        verticalAlignment = Alignment.Top,
    ) {
        Surface(
            modifier = Modifier.size(40.dp),
            shape = ZifraShapes.control,
            color = colors.scheduleAccent.copy(alpha = 0.14f),
            contentColor = colors.scheduleAccent,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = colors.scheduleAccent)
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
            Text(text, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }
    }
}

@Composable
private fun OnboardingAppearanceStep(
    settings: UserSettings,
    onPaletteSelected: (ZifraPalette) -> Unit,
    onThemeModeSelected: (ThemeMode) -> Unit,
) {
    val colors = LocalZifraColors.current
    val systemDark = isSystemInDarkTheme()
    OnboardingStepTitle(
        eyebrow = "Стиль",
        title = "Сделаем по-вашему",
        text = "Тема и палитра сразу обновляют макет сверху и всё приложение.",
    )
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
    ZifraChoiceGrid(maxColumns = 2, modifier = Modifier.fillMaxWidth()) {
        ZifraPalette.entries.forEach { palette ->
            val selected = palette == settings.palette
            val preview = ZifraColors.tokens(palette, settings.themeMode, systemDark)
            Surface(
                onClick = { if (!selected) onPaletteSelected(palette) },
                modifier = Modifier
                    .heightIn(min = 56.dp)
                    .semantics {
                        contentDescription = "Палитра ${palette.title}${if (selected) ", выбрана" else ""}"
                    },
                shape = ZifraShapes.small,
                color = if (selected) colors.surfaceSelected else colors.surfaceElevated,
                contentColor = colors.textPrimary,
                border = BorderStroke(1.dp, if (selected) colors.scheduleAccent.copy(alpha = 0.72f) else colors.border),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(preview.background)
                            .border(1.dp, preview.border, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(preview.accent),
                        )
                    }
                    Text(
                        text = palette.title,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textPrimary,
                    )
                    if (selected) {
                        Icon(ZifraIcons.Check, contentDescription = null, tint = colors.scheduleAccent, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
    Text(
        text = if (settings.onboardingCompleted) "Настройки сохранены." else "Шрифт, плотность и размер текста можно настроить в профиле.",
        style = MaterialTheme.typography.bodySmall,
        color = colors.textSecondary,
        textAlign = TextAlign.Start,
    )
}
