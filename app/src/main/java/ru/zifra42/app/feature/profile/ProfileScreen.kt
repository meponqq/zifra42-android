package ru.zifra42.app.feature.profile

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import ru.zifra42.app.BuildConfig
import ru.zifra42.app.core.datastore.SettingsStore
import ru.zifra42.app.core.designsystem.LocalZifraColors
import ru.zifra42.app.core.designsystem.ZifraBrandLogo
import ru.zifra42.app.core.designsystem.ZifraButton
import ru.zifra42.app.core.designsystem.ZifraButtonStyle
import ru.zifra42.app.core.designsystem.ZifraCard
import ru.zifra42.app.core.designsystem.ZifraChoiceGrid
import ru.zifra42.app.core.designsystem.ZifraColors
import ru.zifra42.app.core.designsystem.ZifraDialog
import ru.zifra42.app.core.designsystem.ZifraIcons
import ru.zifra42.app.core.designsystem.ZifraListItem
import ru.zifra42.app.core.designsystem.ZifraSegmentedControl
import ru.zifra42.app.core.designsystem.ZifraShapes
import ru.zifra42.app.core.designsystem.ZifraSpacing
import ru.zifra42.app.core.designsystem.ZifraSwitch
import ru.zifra42.app.core.designsystem.ZifraTypography
import ru.zifra42.app.core.model.CardDensity
import ru.zifra42.app.core.model.ThemeMode
import ru.zifra42.app.core.model.UserSettings
import ru.zifra42.app.core.model.ZifraFont
import ru.zifra42.app.core.model.ZifraPalette
import ru.zifra42.app.core.model.reminderLeadOptions
import ru.zifra42.app.core.notifications.LessonReminderScheduler
import ru.zifra42.app.core.notifications.OngoingLessonNotifier
import ru.zifra42.app.core.security.AuthMethod
import ru.zifra42.app.core.security.AuthSession

private const val GITHUB_URL = "https://github.com/meponqq/zifra42-android"
private const val RELEASES_URL = "https://github.com/meponqq/zifra42-android/releases"
private const val ISSUES_URL = "https://github.com/meponqq/zifra42-android/issues"

/**
 * Профиль, аккаунт, живой предпросмотр оформления и все настройки уведомлений.
 */
@Composable
fun ProfileRoute(
    settings: UserSettings,
    settingsStore: SettingsStore,
    modifier: Modifier = Modifier,
    session: AuthSession = AuthSession(),
    onOpenAuth: () -> Unit = {},
    onLogout: suspend () -> Unit = {},
    onClearScheduleCache: suspend () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showResetDialog by rememberSaveable { mutableStateOf(false) }
    var showClearCacheDialog by rememberSaveable { mutableStateOf(false) }
    var showLogoutDialog by rememberSaveable { mutableStateOf(false) }

    val sendSampleNotification: () -> Unit = {
        LessonReminderScheduler.sendTestNotification(context, settings.group, settings.reminderLeadMinutes)
        Toast.makeText(context, "Тестовое уведомление отправлено", Toast.LENGTH_SHORT).show()
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) sendSampleNotification()
        else Toast.makeText(context, "Разрешите уведомления в настройках системы", Toast.LENGTH_SHORT).show()
    }

    ProfileScreen(
        settings = settings,
        session = session,
        modifier = modifier,
        onOpenAuth = onOpenAuth,
        onRequestLogout = { showLogoutDialog = true },
        onThemeModeChange = { value -> scope.launch { settingsStore.setThemeMode(value) } },
        onPaletteChange = { value -> scope.launch { settingsStore.setPalette(value) } },
        onFontChange = { value -> scope.launch { settingsStore.setFont(value) } },
        onDensityChange = { value -> scope.launch { settingsStore.setDensity(value) } },
        onAnimationsChange = { value -> scope.launch { settingsStore.setAnimations(value) } },
        onHapticsChange = { value -> scope.launch { settingsStore.setHaptics(value) } },
        onTextScaleChange = { value -> scope.launch { settingsStore.setTextScale(value) } },
        onNotifyClassesChange = { value ->
            scope.launch {
                settingsStore.setNotifyClasses(value)
                if (!value) LessonReminderScheduler(context).cancelAll()
            }
        },
        onNotifyChangesChange = { value -> scope.launch { settingsStore.setNotifyChanges(value) } },
        onNotifyDeadlinesChange = { value -> scope.launch { settingsStore.setNotifyDeadlines(value) } },
        onAutoDayRemindersChange = { value -> scope.launch { settingsStore.setAutoDayReminders(value) } },
        onLiveLessonNotificationChange = { value ->
            scope.launch {
                settingsStore.setLiveLessonNotification(value)
                if (!value) OngoingLessonNotifier.cancel(context)
            }
        },
        onReminderLeadMinutesChange = { value ->
            scope.launch { settingsStore.setReminderLeadMinutes(value) }
        },
        onSendTestNotification = {
            val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            if (needsPermission) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                sendSampleNotification()
            }
        },
        onDemoModeChange = { value ->
            if (BuildConfig.DEBUG) scope.launch { settingsStore.setDemoMode(value) }
        },
        onRestartOnboarding = { scope.launch { settingsStore.restartOnboarding() } },
        onResetAppearance = { showResetDialog = true },
        onOpenNotificationSettings = { openNotificationSettings(context) },
        onClearScheduleCache = { showClearCacheDialog = true },
        onOpenUrl = { url -> openUrl(context, url) },
    )
    if (showLogoutDialog) {
        ZifraDialog(
            title = "Выйти из аккаунта?",
            text = "Локальные токены и кэш расписания будут удалены. Настройки оформления сохранятся.",
            confirmLabel = "Выйти",
            onConfirm = {
                showLogoutDialog = false
                scope.launch {
                    onLogout()
                    Toast.makeText(context, "Вы вышли из аккаунта", Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = { showLogoutDialog = false },
        )
    }
    if (showResetDialog) {
        ZifraDialog(
            title = "Сбросить оформление?",
            text = "Тема, палитра, шрифт, плотность и размер текста вернутся к значениям по умолчанию. Выбранная группа и остальные данные сохранятся.",
            confirmLabel = "Сбросить",
            onConfirm = { showResetDialog = false; scope.launch { settingsStore.resetAppearance() } },
            onDismiss = { showResetDialog = false },
        )
    }
    if (showClearCacheDialog) {
        ZifraDialog(
            title = "Очистить сохранённый кэш?",
            text = "Локальные копии загруженных дней и недель будут удалены. Настройки, группа и активные напоминания останутся. Без сети расписание снова будет недоступно до следующей загрузки.",
            confirmLabel = "Очистить",
            onConfirm = {
                showClearCacheDialog = false
                scope.launch {
                    try {
                        onClearScheduleCache()
                        Toast.makeText(context, "Локальный кэш расписания очищен", Toast.LENGTH_SHORT).show()
                    } catch (error: CancellationException) {
                        throw error
                    } catch (_: Throwable) {
                        Toast.makeText(context, "Не удалось очистить кэш", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            onDismiss = { showClearCacheDialog = false },
        )
    }
}

@Composable
fun ProfileScreen(
    settings: UserSettings,
    modifier: Modifier = Modifier,
    session: AuthSession = AuthSession(),
    onOpenAuth: () -> Unit = {},
    onRequestLogout: () -> Unit = {},
    onThemeModeChange: (ThemeMode) -> Unit = {},
    onPaletteChange: (ZifraPalette) -> Unit = {},
    onFontChange: (ZifraFont) -> Unit = {},
    onDensityChange: (CardDensity) -> Unit = {},
    onAnimationsChange: (Boolean) -> Unit = {},
    onHapticsChange: (Boolean) -> Unit = {},
    onTextScaleChange: (Float) -> Unit = {},
    onNotifyClassesChange: (Boolean) -> Unit = {},
    onNotifyChangesChange: (Boolean) -> Unit = {},
    onNotifyDeadlinesChange: (Boolean) -> Unit = {},
    onAutoDayRemindersChange: (Boolean) -> Unit = {},
    onLiveLessonNotificationChange: (Boolean) -> Unit = {},
    onReminderLeadMinutesChange: (Int) -> Unit = {},
    onSendTestNotification: () -> Unit = {},
    onDemoModeChange: (Boolean) -> Unit = {},
    onRestartOnboarding: () -> Unit = {},
    onResetAppearance: () -> Unit = {},
    onOpenNotificationSettings: () -> Unit = {},
    onClearScheduleCache: () -> Unit = {},
    onOpenUrl: (String) -> Unit = {},
) {
    val colors = LocalZifraColors.current
    val systemDark = isSystemInDarkTheme()
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .background(
                Brush.verticalGradient(
                    colors = listOf(colors.scheduleAccent.copy(alpha = 0.08f), Color.Transparent),
                    endY = 260f,
                ),
            ),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 840.dp),
            contentPadding = PaddingValues(
                start = ZifraSpacing.screenHorizontal,
                end = ZifraSpacing.screenHorizontal,
                top = ZifraSpacing.md,
                bottom = ZifraSpacing.xxl,
            ),
            verticalArrangement = Arrangement.spacedBy(ZifraSpacing.lg),
        ) {
            item(key = "title") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Профиль", style = MaterialTheme.typography.headlineLarge, color = colors.textPrimary)
                    Text(
                        "Аккаунт, оформление, уведомления и сведения",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            }
            item(key = "account") {
                AccountCard(
                    session = session,
                    group = settings.group,
                    isDemoMode = settings.demoMode && BuildConfig.DEBUG,
                    onOpenAuth = onOpenAuth,
                    onRequestLogout = onRequestLogout,
                )
            }
            item(key = "appearance") {
                Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm)) {
                    SectionLabel("Оформление")
                    LiveAppearancePreview(settings = settings, systemDark = systemDark)
                    ZifraCard {
                        Column(
                            modifier = Modifier.padding(ZifraSpacing.lg),
                            verticalArrangement = Arrangement.spacedBy(ZifraSpacing.lg),
                        ) {
                            SettingLabel("Тема")
                            ZifraSegmentedControl(
                                options = ThemeMode.entries,
                                selected = settings.themeMode,
                                label = ::themeLabel,
                                onSelect = onThemeModeChange,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            HorizontalDivider(color = colors.divider)
                            SettingLabel("Палитра")
                            PaletteGrid(settings = settings, systemDark = systemDark, onPaletteChange = onPaletteChange)
                            HorizontalDivider(color = colors.divider)
                            SettingLabel("Шрифт")
                            ChoiceGrid(
                                options = ZifraFont.entries,
                                selected = settings.font,
                                label = { it.title },
                                onSelect = onFontChange,
                            )
                            HorizontalDivider(color = colors.divider)
                            SettingLabel("Плотность карточек")
                            ZifraSegmentedControl(
                                options = CardDensity.entries,
                                selected = settings.density,
                                label = { it.title },
                                onSelect = onDensityChange,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            HorizontalDivider(color = colors.divider)
                            SettingLabel("Размер текста")
                            ZifraSegmentedControl(
                                options = listOf(0.9f, 1f, 1.15f),
                                selected = textScaleOption(settings.textScale),
                                label = { when (it) { 0.9f -> "Меньше"; 1f -> "Обычный"; else -> "Больше" } },
                                onSelect = onTextScaleChange,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
            item(key = "notifications") {
                Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm)) {
                    SectionLabel("Поведение и уведомления")
                    ZifraCard {
                        Column {
                            ToggleRow(
                                title = "Анимации",
                                subtitle = "Плавные переходы и отклик интерфейса",
                                checked = settings.animationsEnabled,
                                onCheckedChange = onAnimationsChange,
                            )
                            HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                            ToggleRow(
                                title = "Тактильный отклик",
                                subtitle = "Короткая вибрация при переключении вкладок",
                                checked = settings.hapticsEnabled,
                                onCheckedChange = onHapticsChange,
                            )
                            HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                            ToggleRow(
                                title = "Напоминания о парах",
                                subtitle = "Кнопка «Напомнить за ${settings.reminderLeadMinutes} минут» в карточке занятия",
                                checked = settings.notifyClasses,
                                onCheckedChange = onNotifyClassesChange,
                            )
                            AnimatedVisibility(
                                visible = settings.notifyClasses,
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically(),
                            ) {
                                Column {
                                    HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                                    Column(
                                        modifier = Modifier.padding(horizontal = ZifraSpacing.lg, vertical = ZifraSpacing.md),
                                        verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
                                    ) {
                                        SettingLabel("За сколько напоминать")
                                        ZifraSegmentedControl(
                                            options = reminderLeadOptions,
                                            selected = settings.reminderLeadMinutes,
                                            label = { "$it мин" },
                                            onSelect = onReminderLeadMinutesChange,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                    HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                                    ToggleRow(
                                        title = "Автонапоминания на день",
                                        subtitle = "Ставить уведомления на все будущие пары при загрузке дня",
                                        checked = settings.autoDayReminders,
                                        onCheckedChange = onAutoDayRemindersChange,
                                    )
                                }
                            }
                            HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                            ToggleRow(
                                title = "Живое уведомление пары",
                                subtitle = "Тихий индикатор прогресса и времени в шторке",
                                checked = settings.liveLessonNotification,
                                onCheckedChange = onLiveLessonNotificationChange,
                            )
                            HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                            ToggleRow(
                                title = "Изменения и замены",
                                subtitle = "Оповещать при переносе кабинета, замене или отмене",
                                checked = settings.notifyChanges,
                                onCheckedChange = onNotifyChangesChange,
                            )
                            HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                            ToggleRow(
                                title = "Дедлайны ЭИОС",
                                subtitle = "Предупреждать о скорых сроках сдачи работ",
                                checked = settings.notifyDeadlines,
                                onCheckedChange = onNotifyDeadlinesChange,
                            )
                        }
                    }
                }
            }
            item(key = "data") {
                Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm)) {
                    SectionLabel("Данные и диагностика")
                    ZifraCard {
                        Column {
                            ZifraListItem(
                                title = "Проверить уведомление",
                                subtitle = "Отправить пример напоминания с кнопкой «Отложить»",
                                leadingIcon = ZifraIcons.NotificationsActive,
                                onClick = onSendTestNotification,
                            )
                            HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                            ZifraListItem(
                                title = "Системные уведомления",
                                subtitle = "Разрешения и 4 канала в настройках Android",
                                leadingIcon = ZifraIcons.Bell,
                                onClick = onOpenNotificationSettings,
                            )
                            HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                            ZifraListItem(
                                title = "Сохранённый кэш расписания",
                                subtitle = "Удалить локальные копии загруженных дней и недель",
                                leadingIcon = ZifraIcons.Delete,
                                onClick = onClearScheduleCache,
                            )
                        }
                    }
                }
            }
            if (BuildConfig.DEBUG) {
                item(key = "debug") {
                    Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm)) {
                        SectionLabel("Разработка")
                        ZifraCard {
                            ToggleRow(
                                title = "Демо-режим",
                                subtitle = "Синтетическое расписание для проверки интерфейса. В release недоступно.",
                                checked = settings.demoMode,
                                onCheckedChange = onDemoModeChange,
                            )
                        }
                    }
                }
            }
            item(key = "about") {
                Column(verticalArrangement = Arrangement.spacedBy(ZifraSpacing.sm)) {
                    SectionLabel("О приложении")
                    ZifraCard {
                        Column {
                            ZifraListItem(
                                title = "Zifra 42",
                                subtitle = "Версия ${BuildConfig.VERSION_NAME}",
                                leadingIcon = ZifraIcons.Info,
                            )
                            HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                            ZifraListItem(
                                title = "Знакомство",
                                subtitle = "Посмотреть 3D-экскурсию и пройти 4 шага настройки",
                                leadingIcon = ZifraIcons.Refresh,
                                onClick = onRestartOnboarding,
                            )
                            HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                            ZifraListItem(
                                title = "Исходный код",
                                subtitle = "Открытый Android-клиент на GitHub",
                                leadingIcon = ZifraIcons.Link,
                                onClick = { onOpenUrl(GITHUB_URL) },
                            )
                            HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                            ZifraListItem(
                                title = "Что нового",
                                subtitle = "Список изменений и релизы",
                                leadingIcon = ZifraIcons.Task,
                                onClick = { onOpenUrl(RELEASES_URL) },
                            )
                            HorizontalDivider(color = colors.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                            ZifraListItem(
                                title = "Обратная связь",
                                subtitle = "Сообщить о проблеме или предложить идею",
                                leadingIcon = ZifraIcons.Share,
                                onClick = { onOpenUrl(ISSUES_URL) },
                            )
                        }
                    }
                    ZifraButton(
                        text = "Сбросить оформление",
                        onClick = onResetAppearance,
                        modifier = Modifier.fillMaxWidth(),
                        style = ZifraButtonStyle.GHOST,
                    )
                }
            }
        }
    }
}

@Composable
private fun AccountCard(
    session: AuthSession,
    group: String,
    isDemoMode: Boolean,
    onOpenAuth: () -> Unit,
    onRequestLogout: () -> Unit,
) {
    val colors = LocalZifraColors.current
    ZifraCard {
        Column(
            modifier = Modifier.padding(ZifraSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
            ) {
                ZifraBrandLogo(size = 44.dp, cornerRadius = 13.dp)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (session.isAuthenticated) {
                            session.displayName.ifBlank { "Студент Zifra 42" }
                        } else {
                            if (isDemoMode) "Гостевой демо-режим" else "Не выполнен вход"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = if (session.isAuthenticated) {
                            listOfNotNull(
                                group.takeIf(String::isNotBlank),
                                if (session.telegramLinked) "Telegram" else null,
                                if (session.eiosLinked) "ЭИОС" else null,
                                if (session.method == AuthMethod.DEMO) "демо" else null,
                            ).joinToString(" · ")
                        } else {
                            "Войдите через Telegram-бота или аккаунт ЭИОС"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            }
            if (session.isAuthenticated) {
                ZifraButton(
                    text = "Выйти из аккаунта",
                    onClick = onRequestLogout,
                    modifier = Modifier.fillMaxWidth(),
                    style = ZifraButtonStyle.SECONDARY,
                    leadingIcon = ZifraIcons.Logout,
                )
            } else {
                ZifraButton(
                    text = "Войти через Telegram или ЭИОС",
                    onClick = onOpenAuth,
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = ZifraIcons.Key,
                )
            }
        }
    }
}

/** Живой мини-предпросмотр карточки пары, реагирующий на тему, палитру и шрифт. */
@Composable
private fun LiveAppearancePreview(
    settings: UserSettings,
    systemDark: Boolean,
) {
    val tokens = ZifraColors.tokens(settings.palette, settings.themeMode, systemDark)
    val accent = tokens.scheduleAccent
    val cardPad = if (settings.density == CardDensity.COMPACT) 10.dp else 14.dp
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = ZifraShapes.card,
        color = lerp(tokens.surface, accent, if (tokens.isLight) 0.08f else 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.48f)),
    ) {
        Column(
            modifier = Modifier.padding(cardPad),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    modifier = Modifier
                        .clip(ZifraShapes.tiny)
                        .background(accent)
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = "2 пара · Сейчас",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (tokens.isLight) Color.White else Color(0xFF06090F),
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text = "${settings.palette.title} · ${settings.font.title}",
                    style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall),
                    color = tokens.textSecondary,
                )
            }
            Text(
                text = "Разработка программных модулей",
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textPrimary,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "Романова Е.П. · каб. 228 · 09:55-11:10",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(ZifraShapes.full)
                    .background(tokens.surfaceSelected),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.64f)
                        .fillMaxHeight()
                        .clip(ZifraShapes.full)
                        .background(accent),
                )
            }
        }
    }
}

private fun paletteNote(palette: ZifraPalette): String = when (palette) {
    ZifraPalette.OBSIDIAN -> "OLED-чёрный и лед"
    ZifraPalette.SAPPHIRE -> "Глубокий кобальт"
    ZifraPalette.GRAPHITE -> "Строгий монохром"
    ZifraPalette.EMERALD -> "Мята и хвоя"
    ZifraPalette.TERRACOTTA -> "Тёплый янтарь"
    ZifraPalette.RUBY -> "Глубокий коралл"
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(start = ZifraSpacing.xs),
        style = MaterialTheme.typography.labelLarge,
        color = LocalZifraColors.current.textSecondary,
    )
}

@Composable
private fun SettingLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = LocalZifraColors.current.textPrimary,
    )
}

private fun themeLabel(mode: ThemeMode): String = when (mode) {
    ThemeMode.SYSTEM -> "Авто"
    ThemeMode.LIGHT -> "Светлая"
    ThemeMode.DARK -> "Тёмная"
    ThemeMode.AMOLED -> "OLED"
}

private fun textScaleOption(value: Float): Float = listOf(0.9f, 1f, 1.15f).minBy { kotlin.math.abs(it - value) }

@Composable
private fun PaletteGrid(
    settings: UserSettings,
    systemDark: Boolean,
    onPaletteChange: (ZifraPalette) -> Unit,
) {
    val colors = LocalZifraColors.current
    ZifraChoiceGrid(maxColumns = 2, modifier = Modifier.fillMaxWidth()) {
        ZifraPalette.entries.forEach { palette ->
            val selected = palette == settings.palette
            val preview = ZifraColors.tokens(palette, settings.themeMode, systemDark)
            Surface(
                onClick = { if (!selected) onPaletteChange(palette) },
                modifier = Modifier
                    .heightIn(min = 84.dp)
                    .semantics {
                        contentDescription = "Палитра ${palette.title}${if (selected) ", выбрана" else ""}"
                    },
                shape = ZifraShapes.small,
                color = preview.background,
                contentColor = preview.textPrimary,
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) preview.accent else preview.border,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Миниатюра карточки внутри палитры (как в Mini App StyleView).
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(preview.accent.copy(alpha = 0.14f))
                            .padding(horizontal = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 3.dp, height = 14.dp)
                                .clip(CircleShape)
                                .background(preview.accent),
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.75f)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(preview.textPrimary.copy(alpha = 0.72f)),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.45f)
                                    .height(3.dp)
                                    .clip(CircleShape)
                                    .background(preview.textSecondary.copy(alpha = 0.55f)),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(preview.accent),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = palette.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = preview.textPrimary,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = paletteNote(palette),
                                style = MaterialTheme.typography.labelSmall,
                                color = preview.textSecondary,
                                maxLines = 1,
                            )
                        }
                        if (selected) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(preview.accent),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = ZifraIcons.Check,
                                    contentDescription = null,
                                    tint = preview.onAccent,
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun <T> ChoiceGrid(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
) {
    val colors = LocalZifraColors.current
    ZifraChoiceGrid(maxColumns = 2, modifier = Modifier.fillMaxWidth()) {
        options.forEach { option ->
            val isSelected = option == selected
            Surface(
                onClick = { if (!isSelected) onSelect(option) },
                modifier = Modifier
                    .heightIn(min = ZifraSpacing.touchTarget)
                    .semantics { contentDescription = "${label(option)}${if (isSelected) ", выбран" else ""}" },
                shape = ZifraShapes.control,
                color = if (isSelected) colors.surfaceSelected else colors.surfaceElevated,
                contentColor = colors.textPrimary,
                border = BorderStroke(1.dp, if (isSelected) colors.scheduleAccent.copy(alpha = 0.65f) else colors.border),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = ZifraSpacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
                ) {
                    Text(
                        text = label(option),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textPrimary,
                    )
                    if (isSelected) {
                        Icon(ZifraIcons.Check, contentDescription = null, tint = colors.scheduleAccent, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = LocalZifraColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(horizontal = ZifraSpacing.lg, vertical = ZifraSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }
        ZifraSwitch(checked = checked, onCheckedChange = null)
    }
}

private fun openUrl(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
    } catch (_: ActivityNotFoundException) {
        // На устройстве без браузера кнопка просто ничего не открывает.
    }
}

private fun openNotificationSettings(context: Context) {
    try {
        context.startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
        )
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "Настройки уведомлений недоступны", Toast.LENGTH_SHORT).show()
    }
}
