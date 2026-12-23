package ru.zifra42.app.core.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import ru.zifra42.app.MainActivity
import ru.zifra42.app.R
import ru.zifra42.app.core.model.ScheduleDay
import ru.zifra42.app.core.model.formatClock

sealed interface ScheduleChange {
    val summary: String

    data class Cancelled(val pairNumber: Int, val discipline: String) : ScheduleChange {
        override val summary: String = "Отменена $pairNumber пара: $discipline"
    }

    data class Substitution(val pairNumber: Int, val discipline: String, val oldDiscipline: String?) : ScheduleChange {
        override val summary: String = if (!oldDiscipline.isNullOrBlank()) {
            "Замена на $pairNumber паре: $discipline (вместо $oldDiscipline)"
        } else {
            "Замена на $pairNumber паре: $discipline"
        }
    }

    data class RoomChanged(val pairNumber: Int, val discipline: String, val oldRoom: String, val newRoom: String) : ScheduleChange {
        override val summary: String = "$pairNumber пара ($discipline): $oldRoom -> $newRoom"
    }
}

/**
 * Чистый diff-движок, сравнивающий прежний и новый снимок расписания.
 * Покрывается JVM unit-тестами без Android runtime.
 */
object ScheduleChangeDetector {
    fun diff(previous: ScheduleDay?, current: ScheduleDay): List<ScheduleChange> {
        if (previous == null || !previous.dataAvailable || !current.dataAvailable) return emptyList()
        if (previous.date != current.date || previous.group != current.group) return emptyList()

        val oldBySlot = previous.lessons.associateBy { it.pairNumber to it.subgroup }
        val newBySlot = current.lessons.associateBy { it.pairNumber to it.subgroup }
        val changes = mutableListOf<ScheduleChange>()

        for ((slot, newLesson) in newBySlot) {
            val oldLesson = oldBySlot[slot] ?: continue
            when {
                !oldLesson.isCancelled && newLesson.isCancelled -> {
                    changes += ScheduleChange.Cancelled(newLesson.pairNumber, newLesson.discipline)
                }
                oldLesson.discipline != newLesson.discipline || (!oldLesson.isSubstitution && newLesson.isSubstitution) -> {
                    changes += ScheduleChange.Substitution(
                        pairNumber = newLesson.pairNumber,
                        discipline = newLesson.discipline,
                        oldDiscipline = oldLesson.discipline.takeIf { it != newLesson.discipline },
                    )
                }
                oldLesson.room.isNotBlank() && newLesson.room.isNotBlank() && oldLesson.room != newLesson.room -> {
                    changes += ScheduleChange.RoomChanged(
                        pairNumber = newLesson.pairNumber,
                        discipline = newLesson.discipline,
                        oldRoom = oldLesson.room,
                        newRoom = newLesson.room,
                    )
                }
            }
        }
        return changes
    }
}

object ScheduleChangeNotifier {
    private const val NOTIFICATION_ID = 4280

    fun notifyChanges(context: Context, day: ScheduleDay, changes: List<ScheduleChange>) {
        if (changes.isEmpty()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        ZifraNotificationChannels.ensureCreated(context)
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val inbox = NotificationCompat.InboxStyle()
            .setBigContentTitle("Изменения в расписании (${day.group})")
        changes.take(5).forEach { inbox.addLine(it.summary) }
        if (changes.size > 5) {
            inbox.setSummaryText("И ещё ${changes.size - 5}")
        }
        val title = if (changes.size == 1) {
            "Изменение в расписании"
        } else {
            "Изменения в расписании: ${changes.size}"
        }
        val notification = NotificationCompat.Builder(context, ZifraNotificationChannels.CHANNEL_CHANGES)
            .setSmallIcon(R.drawable.ic_stat_zifra)
            .setColor(ZifraNotificationChannels.BRAND_ACCENT_COLOR)
            .setSubText(day.group.ifBlank { null })
            .setContentTitle(title)
            .setContentText(changes.first().summary)
            .setStyle(inbox)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    /** Отправляет демо-уведомление об изменении для проверки внешнего вида и прав. */
    fun formatLessonTime(startMinutes: Int, endMinutes: Int): String =
        if (startMinutes > 0 && endMinutes > startMinutes) {
            "${formatClock(startMinutes)}-${formatClock(endMinutes)}"
        } else ""
}
