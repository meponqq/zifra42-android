package ru.zifra42.app.core.notifications

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ru.zifra42.app.BuildConfig
import ru.zifra42.app.ZifraApplication
import ru.zifra42.app.core.data.DemoData
import ru.zifra42.app.core.model.CollegeTime
import ru.zifra42.app.core.model.Lesson
import ru.zifra42.app.core.model.LessonState
import ru.zifra42.app.core.model.NotificationDeliveryMode
import ru.zifra42.app.core.model.ScheduleDay
import ru.zifra42.app.core.model.nextLessonKey
import ru.zifra42.app.core.model.timelineFor

internal data class LessonProgressState(val lesson: Lesson?, val percent: Int, val nextMinute: Int)

internal fun lessonProgress(day: ScheduleDay?, minute: Int): LessonProgressState {
    val lessons = day?.takeIf { it.dataAvailable && !it.eiosRequired && !it.pendingConfirmation }
        ?.lessons.orEmpty().filter { it.startMinutes > 0 && it.endMinutes > it.startMinutes }.sortedBy { it.startMinutes }
    val next = nextLessonKey(lessons, minute)
    for (lesson in lessons) {
        val timeline = timelineFor(lesson, minute, next)
        if (timeline.state == LessonState.CURRENT) {
            return LessonProgressState(lesson, (timeline.progress * 100).toInt(), minOf(lesson.endMinutes, minute + 3))
        }
    }
    return LessonProgressState(null, 0, lessons.firstOrNull { it.key == next }?.startMinutes ?: 1440)
}

internal object LessonProgress {
    const val UPDATE = "ru.zifra42.app.action.LESSON_PROGRESS"
    private val lock = Mutex()

    private fun intent(context: Context) = Intent(context, NotificationActionReceiver::class.java).setAction(UPDATE)

    fun request(context: Context) = context.sendBroadcast(intent(context))

    fun allowed(context: Context): Boolean {
        val manager = NotificationManagerCompat.from(context)
        return manager.areNotificationsEnabled() && manager.getNotificationChannel(
            ZifraNotificationChannels.CHANNEL_ONGOING,
        )?.importance != NotificationManager.IMPORTANCE_NONE
    }

    suspend fun sync(context: Context) = lock.withLock {
        val container = (context as ZifraApplication).container
        val alarm = context.getSystemService(AlarmManager::class.java)
        val tick = PendingIntent.getBroadcast(context, 4290, intent(context), PendingIntent.FLAG_IMMUTABLE)
        try {
            val settings = container.settingsStore.settings.first()
            val demo = BuildConfig.DEBUG && settings.demoMode
            val group = settings.group.trim().ifBlank { if (demo) DemoData.groups.first() else "" }
            if (!settings.liveLessonNotification || group.isBlank() ||
                settings.deliveryMode == NotificationDeliveryMode.TELEGRAM_ONLY ||
                settings.biometricLockEnabled || settings.privacyScreenEnabled ||
                !allowed(context)
            ) {
                alarm.cancel(tick)
                OngoingLessonNotifier.cancel(context)
                return@withLock
            }
            val now = CollegeTime.now()
            val date = now.toLocalDate()
            fun timestamp(minute: Int) = date.atStartOfDay(CollegeTime.zone).plusMinutes(minute.toLong())
                .toInstant().toEpochMilli()
            fun publish(day: ScheduleDay?) {
                val state = lessonProgress(day, now.hour * 60 + now.minute)
                val lesson = state.lesson
                val hidden = context.getSharedPreferences("ongoing", Context.MODE_PRIVATE).getLong("hiddenEnd", 0)
                val dismissed = lesson != null && hidden == timestamp(lesson.endMinutes)
                if (lesson == null || dismissed) {
                    OngoingLessonNotifier.cancel(context)
                } else {
                    OngoingLessonNotifier.show(context, group,
                        lesson, state.percent, timestamp(lesson.endMinutes))
                }
                val next = if (dismissed) lesson.endMinutes else state.nextMinute
                alarm.set(AlarmManager.RTC, timestamp(next), tick)
            }
            if (demo) publish(DemoData.day(group, date, settings.subgroup)) else if (
                container.withCachedSchedule(group) {
                    publish(container.scheduleCache.getDay(group, date, settings.subgroup)?.day)
                } == null
            ) {
                alarm.cancel(tick)
                OngoingLessonNotifier.cancel(context)
            }
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) {
            OngoingLessonNotifier.cancel(context)
        }
    }
}
