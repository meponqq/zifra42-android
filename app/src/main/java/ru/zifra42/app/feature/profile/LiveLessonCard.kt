package ru.zifra42.app.feature.profile

import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import ru.zifra42.app.core.designsystem.LocalZifraColors
import ru.zifra42.app.core.designsystem.ZifraCard
import ru.zifra42.app.core.designsystem.ZifraListItem
import ru.zifra42.app.core.designsystem.ZifraSpacing
import ru.zifra42.app.core.model.UserSettings
import ru.zifra42.app.core.notifications.LessonProgress
import ru.zifra42.app.core.notifications.ZifraNotificationChannels

@Composable
internal fun LiveLessonCard(
    settings: UserSettings,
    granted: Boolean,
    onToggle: (Boolean) -> Unit,
    openSettings: () -> Unit,
) {
    val context = LocalContext.current
    val manager = context.getSystemService(NotificationManager::class.java)
    var allowed by remember { mutableStateOf(false) }
    var promoted by remember { mutableStateOf(false) }
    LifecycleResumeEffect(granted) {
        allowed = granted && LessonProgress.allowed(context)
        promoted = Build.VERSION.SDK_INT >= 36 && manager.canPostPromotedNotifications()
        onPauseOrDispose { }
    }
    val hidden = settings.biometricLockEnabled || settings.privacyScreenEnabled
    ZifraCard {
        Column {
            ToggleRow(
                title = "Ход пары в уведомлениях",
                subtitle = when {
                    hidden -> "Скрыто настройками конфиденциальности"
                    !settings.liveLessonNotification -> "Предмет, кабинет и полоска прогресса до звонка"
                    !allowed -> "Android блокирует уведомления"
                    settings.group.isBlank() -> "Сначала войдите в аккаунт ЭИОС"
                    promoted -> "Во время пары Android может закрепить карточку сверху"
                    else -> "Появится во время пары и исчезнет со звонком"
                },
                checked = settings.liveLessonNotification,
                onCheckedChange = onToggle,
            )
            if (!hidden && settings.liveLessonNotification && (!allowed || (Build.VERSION.SDK_INT >= 36 && !promoted))) {
                HorizontalDivider(color = LocalZifraColors.current.divider, modifier = Modifier.padding(horizontal = ZifraSpacing.lg))
                ZifraListItem(
                    title = if (allowed) "Разрешить Live Updates" else "Открыть разрешения Android",
                    subtitle = if (allowed) "Показывать прогресс вверху шторки" else "Проверьте канал «Текущая пара»",
                    onClick = {
                        val action = when {
                            !granted -> Settings.ACTION_APP_NOTIFICATION_SETTINGS
                            allowed && Build.VERSION.SDK_INT >= 36 -> Settings.ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS
                            else -> Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS
                        }
                        try {
                            context.startActivity(Intent(action)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                .putExtra(Settings.EXTRA_CHANNEL_ID, ZifraNotificationChannels.CHANNEL_ONGOING))
                        } catch (_: ActivityNotFoundException) {
                            openSettings()
                        }
                    },
                )
            }
        }
    }
}
