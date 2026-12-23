package ru.zifra42.app.feature.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ru.zifra42.app.core.data.DemoData
import ru.zifra42.app.core.designsystem.LocalZifraColors
import ru.zifra42.app.core.designsystem.ThemeSelector
import ru.zifra42.app.core.designsystem.ZifraBottomSheet
import ru.zifra42.app.core.designsystem.ZifraButton
import ru.zifra42.app.core.designsystem.ZifraButtonStyle
import ru.zifra42.app.core.designsystem.ZifraCalendar
import ru.zifra42.app.core.designsystem.ZifraCard
import ru.zifra42.app.core.designsystem.ZifraEmptyState
import ru.zifra42.app.core.designsystem.ZifraErrorState
import ru.zifra42.app.core.designsystem.ZifraIconButton
import ru.zifra42.app.core.designsystem.ZifraIcons
import ru.zifra42.app.core.designsystem.ZifraLoadingState
import ru.zifra42.app.core.designsystem.ZifraSegmentedControl
import ru.zifra42.app.core.designsystem.ZifraShapes
import ru.zifra42.app.core.designsystem.ZifraSkeleton
import ru.zifra42.app.core.designsystem.ZifraSpacing
import ru.zifra42.app.core.designsystem.ZifraSwitch
import ru.zifra42.app.core.designsystem.ZifraTextField
import ru.zifra42.app.core.designsystem.ZifraTheme
import ru.zifra42.app.core.model.CardDensity
import ru.zifra42.app.core.model.LessonState
import ru.zifra42.app.core.model.LessonTimeline
import ru.zifra42.app.core.model.ThemeMode
import ru.zifra42.app.core.model.ZifraFont
import ru.zifra42.app.core.model.ZifraPalette
import ru.zifra42.app.feature.eios.AssignmentCard
import ru.zifra42.app.feature.eios.AttachmentPreview
import ru.zifra42.app.feature.eios.ChatBubble
import ru.zifra42.app.feature.eios.CourseCard
import ru.zifra42.app.feature.eios.DeadlineTone
import ru.zifra42.app.feature.eios.GradeCard
import ru.zifra42.app.feature.eios.NotificationCard
import ru.zifra42.app.feature.eios.SettingsItem
import ru.zifra42.app.feature.schedule.BreakIndicator
import ru.zifra42.app.feature.schedule.CurrentLessonCard
import ru.zifra42.app.feature.schedule.DateSelector
import ru.zifra42.app.feature.schedule.LessonCard
import ru.zifra42.app.feature.schedule.NextLessonCard
import ru.zifra42.app.feature.schedule.ScheduleTimeline
import ru.zifra42.app.feature.schedule.WeekCalendar
import ru.zifra42.app.feature.materials.MaterialSource
import ru.zifra42.app.feature.materials.MaterialViewerDialog
import java.time.LocalDate

/**
 * Debug-only витрина дизайн-системы. В production-навигацию не попадает:
 * вкладка добавляется только когда BuildConfig.DEBUG == true.
 */
@Composable
fun UIGalleryScreen(modifier: Modifier = Modifier) {
    var themeMode by rememberSaveable { mutableStateOf(ThemeMode.DARK) }
    var palette by rememberSaveable { mutableStateOf(ZifraPalette.GRAPHITE) }
    var font by rememberSaveable { mutableStateOf(ZifraFont.ONEST) }
    var textScale by rememberSaveable { mutableFloatStateOf(1f) }
    var previewWidth by rememberSaveable { mutableIntStateOf(393) }
    var sheetOpen by rememberSaveable { mutableStateOf(false) }
    var materialOpen by rememberSaveable { mutableStateOf(false) }
    var switchOn by rememberSaveable { mutableStateOf(true) }
    var query by rememberSaveable { mutableStateOf("") }

    ZifraTheme(
        themeMode = themeMode,
        palette = palette,
        font = font,
        textScale = textScale,
    ) {
        val colors = LocalZifraColors.current
        Box(modifier.fillMaxSize().background(colors.background)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = ZifraSpacing.screenHorizontal,
                    end = ZifraSpacing.screenHorizontal,
                    top = ZifraSpacing.md,
                    bottom = ZifraSpacing.xxl,
                ),
                verticalArrangement = Arrangement.spacedBy(ZifraSpacing.lg),
            ) {
                item(key = "gallery-heading") {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("UI Gallery", style = MaterialTheme.typography.displayLarge, color = colors.textPrimary)
                        Text(
                            "Debug-витрина · тема меняется только внутри галереи",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                }
                item(key = "gallery-controls") {
                    GalleryControls(
                        themeMode = themeMode,
                        onThemeMode = { themeMode = it },
                        palette = palette,
                        onPalette = { palette = it },
                        font = font,
                        onFont = { font = it },
                        textScale = textScale,
                        onTextScale = { textScale = it },
                        previewWidth = previewWidth,
                        onPreviewWidth = { previewWidth = it },
                    )
                }
                item(key = "gallery-canvas") {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    ) {
                        Column(
                            modifier = Modifier
                                .width(previewWidth.dp)
                                .padding(end = ZifraSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(ZifraSpacing.xxl),
                        ) {
                            TypographyShowcase()
                            ScheduleShowcase()
                            CalendarShowcase()
                            EiosShowcase(onOpenMaterial = { materialOpen = true })
                            StatesShowcase()
                            ControlsShowcase(
                                switchOn = switchOn,
                                onSwitch = { switchOn = it },
                                query = query,
                                onQuery = { query = it },
                                onOpenSheet = { sheetOpen = true },
                            )
                        }
                    }
                }
            }
        }

        if (sheetOpen) {
            ZifraBottomSheet(onDismissRequest = { sheetOpen = false }) {
                Text("Интерактивная шторка", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                Spacer(Modifier.height(ZifraSpacing.sm))
                Text(
                    "Свайп вниз, затемнение и системный Back закрывают её штатно. Содержимое не перекрывает нижнюю навигацию.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
                Spacer(Modifier.height(ZifraSpacing.lg))
                ZifraButton(
                    text = "Закрыть",
                    onClick = { sheetOpen = false },
                    modifier = Modifier.fillMaxWidth(),
                    style = ZifraButtonStyle.SECONDARY,
                )
            }
        }

        if (materialOpen) {
            MaterialViewerDialog(
                source = MaterialSource.Asset(
                    path = "demo/lecture_04.pdf",
                    displayName = "Лекция_04.pdf",
                ),
                onDismiss = { materialOpen = false },
            )
        }
    }
}

@Composable
private fun GalleryControls(
    themeMode: ThemeMode,
    onThemeMode: (ThemeMode) -> Unit,
    palette: ZifraPalette,
    onPalette: (ZifraPalette) -> Unit,
    font: ZifraFont,
    onFont: (ZifraFont) -> Unit,
    textScale: Float,
    onTextScale: (Float) -> Unit,
    previewWidth: Int,
    onPreviewWidth: (Int) -> Unit,
) {
    val colors = LocalZifraColors.current
    ZifraCard {
        Column(modifier = Modifier.padding(ZifraSpacing.lg), verticalArrangement = Arrangement.spacedBy(ZifraSpacing.md)) {
            Text("Тема", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
            ThemeSelector(selected = themeMode, onSelect = onThemeMode, modifier = Modifier.fillMaxWidth())
            Text("Палитра", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
            ) {
                ZifraPalette.entries.forEach { item ->
                    val selected = item == palette
                    val swatch = ru.zifra42.app.core.designsystem.ZifraColors.tokens(item, themeMode, false)
                    Surface(
                        onClick = { onPalette(item) },
                        shape = ZifraShapes.control,
                        color = if (selected) colors.surfaceSelected else colors.surfaceElevated,
                        contentColor = colors.textPrimary,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (selected) colors.accent.copy(alpha = 0.65f) else colors.border,
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = ZifraSpacing.sm),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(Modifier.size(18.dp).clip(CircleShape).background(swatch.background)) {
                                Box(Modifier.size(8.dp).align(Alignment.Center).clip(CircleShape).background(swatch.accent))
                            }
                            Text(item.title, style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                        }
                    }
                }
            }
            Text("Шрифт", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
            ZifraSegmentedControl(
                options = ZifraFont.entries,
                selected = font,
                label = { it.title },
                onSelect = onFont,
                modifier = Modifier.fillMaxWidth(),
            )
            Text("Масштаб текста", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
            ZifraSegmentedControl(
                options = listOf(1f, 1.3f, 1.5f),
                selected = textScale,
                label = { "${(it * 100).toInt()}%" },
                onSelect = onTextScale,
                modifier = Modifier.fillMaxWidth(),
            )
            Text("Ширина области предпросмотра, dp", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
            ZifraSegmentedControl(
                options = listOf(320, 360, 393, 412),
                selected = previewWidth,
                label = { it.toString() },
                onSelect = onPreviewWidth,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun SectionHeading(title: String, subtitle: String? = null) {
    val colors = LocalZifraColors.current
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
        subtitle?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary) }
    }
}

@Composable
private fun TypographyShowcase() {
    val colors = LocalZifraColors.current
    Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm)) {
        SectionHeading("Типографика", "Onest, Manrope, Inter и Montserrat")
        ZifraCard {
            Column(modifier = Modifier.padding(ZifraSpacing.lg), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Display 28 / Bold", style = MaterialTheme.typography.displayLarge, color = colors.textPrimary)
                Text("Headline 24 / Bold", style = MaterialTheme.typography.headlineLarge, color = colors.textPrimary)
                Text("Title 20 / SemiBold", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                Text("Body 16 / Regular", style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
                Text("Body 15 / Regular", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                Text("Label 14 / Medium", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                Text("Caption 12 / Regular", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                Text("09:55-11:10 · табулярные цифры", style = ru.zifra42.app.core.designsystem.ZifraTypography.tabular(MaterialTheme.typography.titleMedium), color = colors.textPrimary)
            }
        }
    }
}

@Composable
private fun ScheduleShowcase() {
    val colors = LocalZifraColors.current
    val date = LocalDate.of(2026, 12, 23)
    val day = DemoData.day("ИС-251", date, 0)
    val current = day.lessons.firstOrNull { it.pairNumber == 2 } ?: return
    val next = day.lessons.firstOrNull { it.pairNumber == 3 } ?: current
    val upcoming = day.lessons.lastOrNull() ?: current
    val longLesson = upcoming.copy(
        key = "gallery-long",
        discipline = "Организация и управление проектами разработки информационных систем специального назначения",
        teacher = "Константинопольская-Верхнеуральская Мария Александровна",
        room = "учебный корпус № 3, аудитория 412",
        isSubstitution = true,
        originalDiscipline = "Проектирование информационных систем",
        originalTeacher = "Зайцев П.А.",
    )
    Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm)) {
        SectionHeading("Расписание", "Все состояния LessonCard и переиспользуемые обёртки")
        CurrentLessonCard(lesson = current, onClick = {}, progress = 0.46f, minutesLeft = 40)
        NextLessonCard(lesson = next, onClick = {}, minutesLeft = 28)
        LessonCard(
            lesson = upcoming.copy(key = "gallery-past"),
            timeline = LessonTimeline(LessonState.PAST),
            onClick = {},
        )
        LessonCard(
            lesson = upcoming.copy(key = "gallery-cancelled", isCancelled = true),
            timeline = LessonTimeline(LessonState.CANCELLED),
            onClick = {},
        )
        LessonCard(
            lesson = longLesson,
            timeline = LessonTimeline(LessonState.UPCOMING),
            onClick = {},
        )
        BreakIndicator(
            gapMinutes = 40,
            nextPair = 3,
            nowMinutes = 680,
            breakEndMinutes = 710,
        )
        SectionHeading("ScheduleTimeline", "Компактная лента с переменой и обратным отсчётом")
        ScheduleTimeline(
            lessons = day.lessons.take(2),
            nowMinutes = 680,
            density = CardDensity.COMFORTABLE,
        )
        SectionHeading("DateSelector и WeekCalendar")
        ZifraCard {
            Column(modifier = Modifier.padding(ZifraSpacing.md)) {
                DateSelector(selectedDate = date, onCalendarClick = {})
                Spacer(Modifier.height(ZifraSpacing.sm))
                WeekCalendar(selectedDate = date, onDateSelected = {})
            }
        }
    }
}

@Composable
private fun CalendarShowcase() {
    val colors = LocalZifraColors.current
    val date = LocalDate.of(2026, 12, 23)
    Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm)) {
        SectionHeading("ZifraCalendar", "Месячная сетка, сегодня и выбранный день")
        ZifraCard {
            ZifraCalendar(
                selectedDate = date,
                onDateSelected = {},
                today = date,
                modifier = Modifier.padding(ZifraSpacing.md),
            )
        }
        Text(
            "Все интерактивные элементы имеют текстовое состояние для TalkBack.",
            style = MaterialTheme.typography.labelSmall,
            color = colors.textSecondary,
        )
    }
}

@Composable
private fun EiosShowcase(onOpenMaterial: () -> Unit = {}) {
    Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm)) {
        SectionHeading("ЭИОС", "GradeCard, AssignmentCard, CourseCard, ChatBubble и вложения")
        GradeCard(
            subject = "Основы проектирования баз данных",
            teacher = "Лебедев И.А.",
            average = "4,50",
            latest = 5,
            history = listOf(4, 5),
        )
        AssignmentCard(
            title = "Практическая работа № 4",
            subject = "Основы проектирования баз данных",
            dueLabel = "до 25 декабря",
            tone = DeadlineTone.SOON,
        )
        AssignmentCard(
            title = "Лабораторная работа № 3",
            subject = "Разработка программных модулей",
            dueLabel = "до 27 декабря",
            tone = DeadlineTone.NEUTRAL,
        )
        CourseCard(
            title = "Основы проектирования баз данных",
            meta = "14 материалов · 3 раздела",
            progress = 0.72f,
        )
        ChatBubble(text = "Завтра консультация в 15:10, кабинет 228.", timeLabel = "10:42", isMine = false)
        ChatBubble(text = "Спасибо, буду.", timeLabel = "10:43", isMine = true)
        ChatBubble(text = "", timeLabel = "10:44", isMine = false, attachment = "Схема_базы_данных.pdf")
        AttachmentPreview(fileName = "Лекция_04.pdf", meta = "PDF · 2 стр.", onClick = onOpenMaterial)
        NotificationCard(
            title = "Расписание изменилось",
            message = "Пара в 11:50 перенесена в кабинет 412.",
            timeLabel = "сейчас",
        )
        ZifraCard {
            SettingsItem(
                title = "Уведомления о парах",
                subtitle = "Напомнить за 10 минут до начала",
                leadingIcon = ZifraIcons.Bell,
                onClick = {},
            )
        }
    }
}

@Composable
private fun StatesShowcase() {
    Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm)) {
        SectionHeading("Состояния", "Empty, error, loading и skeleton")
        ZifraCard {
            ZifraEmptyState(
                icon = ZifraIcons.Task,
                title = "Заданий нет",
                message = "В этой выборке пока ничего нет. Выберите другой фильтр.",
            )
        }
        ZifraCard {
            ZifraErrorState(
                message = "Нет соединения с сервером. Проверьте интернет и попробуйте снова.",
                onRetry = {},
            )
        }
        ZifraCard {
            Column(modifier = Modifier.padding(ZifraSpacing.lg), verticalArrangement = Arrangement.spacedBy(ZifraSpacing.md)) {
                ZifraLoadingState(label = "Загружаем расписание")
                ZifraSkeleton(Modifier.fillMaxWidth().height(88.dp), ZifraShapes.control)
                ZifraSkeleton(Modifier.fillMaxWidth(0.72f).height(14.dp))
                ZifraSkeleton(Modifier.fillMaxWidth(0.48f).height(14.dp))
            }
        }
    }
}

@Composable
private fun ControlsShowcase(
    switchOn: Boolean,
    onSwitch: (Boolean) -> Unit,
    query: String,
    onQuery: (String) -> Unit,
    onOpenSheet: () -> Unit,
) {
    val colors = LocalZifraColors.current
    Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm)) {
        SectionHeading("Компоненты", "Кнопки, поля, переключатели и шторка")
        ZifraCard {
            Column(modifier = Modifier.padding(ZifraSpacing.lg), verticalArrangement = Arrangement.spacedBy(ZifraSpacing.md)) {
                Row(horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm)) {
                    ZifraButton("Основная", onClick = {}, modifier = Modifier.weight(1f))
                    ZifraButton("Вторая", onClick = {}, modifier = Modifier.weight(1f), style = ZifraButtonStyle.SECONDARY)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.md)) {
                    ZifraSwitch(checked = switchOn, onCheckedChange = onSwitch)
                    Text(if (switchOn) "Анимации включены" else "Анимации выключены", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    Spacer(Modifier.weight(1f))
                    ZifraIconButton(ZifraIcons.Settings, "Настройки", onClick = {}, tint = colors.textSecondary)
                }
                ZifraTextField(
                    value = query,
                    onValueChange = onQuery,
                    label = "Поиск",
                    placeholder = "Например, базы данных",
                    leadingIcon = ZifraIcons.Search,
                )
                ZifraButton(
                    text = "Открыть шторку",
                    onClick = onOpenSheet,
                    modifier = Modifier.fillMaxWidth(),
                    style = ZifraButtonStyle.SECONDARY,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.md)) {
                    ZifraIcons.Home.let { Icon(it, null, tint = colors.textPrimary, modifier = Modifier.size(20.dp)) }
                    ZifraIcons.Eios.let { Icon(it, null, tint = colors.textPrimary, modifier = Modifier.size(20.dp)) }
                    ZifraIcons.Profile.let { Icon(it, null, tint = colors.textPrimary, modifier = Modifier.size(20.dp)) }
                    ZifraIcons.Calendar.let { Icon(it, null, tint = colors.textPrimary, modifier = Modifier.size(20.dp)) }
                    ZifraIcons.Bell.let { Icon(it, null, tint = colors.textPrimary, modifier = Modifier.size(20.dp)) }
                }
            }
        }
    }
}
