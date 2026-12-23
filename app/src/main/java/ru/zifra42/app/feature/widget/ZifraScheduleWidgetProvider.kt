package ru.zifra42.app.feature.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import ru.zifra42.app.BuildConfig
import ru.zifra42.app.MainActivity
import ru.zifra42.app.R
import ru.zifra42.app.ZifraApplication
import ru.zifra42.app.core.data.DemoData
import ru.zifra42.app.core.model.CollegeTime
import ru.zifra42.app.core.model.LessonState
import ru.zifra42.app.core.model.formatClock
import ru.zifra42.app.core.model.nextLessonKey
import ru.zifra42.app.core.model.timelineFor

/**
 * Battery-friendly native AppWidget displaying the current or next lesson from
 * Room cache (or debug demo schedule). Uses OS-batched 30-minute updates with zero
 * wake-locks or background polling loops, and cancels its bounded coroutine cleanly in finally.
 */
class ZifraScheduleWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        updateWidgetsAsync(context, appWidgetManager, appWidgetIds)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, ZifraScheduleWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                updateWidgetsAsync(context, manager, ids)
            }
        }
    }

    private fun updateWidgetsAsync(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope.launch {
            try {
                val content = loadWidgetContent(appContext)
                for (id in appWidgetIds) {
                    appWidgetManager.updateAppWidget(id, buildRemoteViews(appContext, content))
                }
            } finally {
                scope.cancel()
                pendingResult.finish()
            }
        }
    }

    private data class WidgetContent(
        val group: String,
        val status: String,
        val title: String,
        val meta: String,
    )

    private suspend fun loadWidgetContent(context: Context): WidgetContent {
        val container = (context.applicationContext as? ZifraApplication)?.container
        val settings = runCatching {
            container?.settingsStore?.settings?.first()
        }.getOrNull()
        val group = settings?.group?.ifBlank { "ИИ-251" } ?: "ИИ-251"
        val subgroup = settings?.subgroup ?: 0
        val now = CollegeTime.now()
        val today = now.toLocalDate()
        val nowMinutes = now.hour * 60 + now.minute

        val cachedDay = runCatching {
            container?.scheduleCache?.getDay(group, today, subgroup)?.day
        }.getOrNull()
        val day = cachedDay ?: if (BuildConfig.DEBUG && settings?.demoMode == true) {
            DemoData.day(group, today, subgroup)
        } else {
            null
        }

        if (day == null || !day.dataAvailable) {
            return WidgetContent(
                group = group,
                status = "Zifra 42",
                title = "Откройте приложение",
                meta = "Чтобы обновить расписание",
            )
        }

        val activeLessons = day.lessons.filter { !it.isCancelled }
        if (activeLessons.isEmpty()) {
            return WidgetContent(
                group = group,
                status = "Сегодня",
                title = "Пар нет - свободный день",
                meta = CollegeTime.formatDayMonth(today),
            )
        }

        val nextKey = nextLessonKey(activeLessons, nowMinutes)
        val current = activeLessons.firstOrNull { timelineFor(it, nowMinutes, nextKey).state == LessonState.CURRENT }
        val next = activeLessons.firstOrNull { it.key == nextKey }
        val picked = current ?: next

        return if (picked != null) {
            val tl = timelineFor(picked, nowMinutes, nextKey)
            val status = when (tl.state) {
                LessonState.CURRENT -> "Сейчас · осталось ${tl.minutesLeft} мин"
                else -> "Далее · ${formatClock(picked.startMinutes)}"
            }
            val timeRange = if (picked.startMinutes > 0 && picked.endMinutes > 0) {
                "${formatClock(picked.startMinutes)}-${formatClock(picked.endMinutes)}"
            } else {
                picked.timeLabel
            }
            val meta = listOf(timeRange, picked.room).filter(String::isNotBlank).joinToString(" · ")
            WidgetContent(group = group, status = status, title = picked.discipline, meta = meta)
        } else {
            WidgetContent(
                group = group,
                status = "На сегодня всё",
                title = "Пары закончились",
                meta = "${activeLessons.size} пар · ${CollegeTime.formatDayMonth(today)}",
            )
        }
    }

    private fun buildRemoteViews(context: Context, content: WidgetContent): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_schedule)
        views.setTextViewText(R.id.widget_group, content.group)
        views.setTextViewText(R.id.widget_status, content.status)
        views.setTextViewText(R.id.widget_title, content.title)
        views.setTextViewText(R.id.widget_meta, content.meta)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_TARGET, "today")
        }
        val openPending = PendingIntent.getActivity(
            context,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        views.setOnClickPendingIntent(R.id.widget_root, openPending)

        val refreshIntent = Intent(context, ZifraScheduleWidgetProvider::class.java).apply {
            action = ACTION_REFRESH
        }
        val refreshPending = PendingIntent.getBroadcast(
            context,
            1,
            refreshIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        views.setOnClickPendingIntent(R.id.widget_refresh, refreshPending)
        return views
    }

    companion object {
        val ACTION_REFRESH: String = "${BuildConfig.APPLICATION_ID}.WIDGET_REFRESH"
        const val EXTRA_TARGET = "extra_target"
    }
}
