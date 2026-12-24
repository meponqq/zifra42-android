package ru.zifra42.app.feature.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import androidx.core.content.edit
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import ru.zifra42.app.BuildConfig
import ru.zifra42.app.R
import ru.zifra42.app.ZifraApplication
import ru.zifra42.app.core.data.DemoData
import ru.zifra42.app.core.data.LoadResult
import ru.zifra42.app.core.data.LoadFailureKind
import ru.zifra42.app.core.model.CollegeTime
import ru.zifra42.app.core.model.UserSettings
import java.time.Instant
import java.time.format.DateTimeFormatter

private val UserSettings.hidden get() = biometricLockEnabled || privacyScreenEnabled
private val UserSettings.demo get() = BuildConfig.DEBUG && demoMode

internal object WidgetUpdates {
    const val REFRESH = "ru.zifra42.app.widget.REFRESH"
    const val RENDER = "ru.zifra42.app.widget.RENDER"
    private val lock = Mutex()

    fun ids(context: Context): IntArray = AppWidgetManager.getInstance(context)
        .getAppWidgetIds(ComponentName(context, ZifraScheduleWidgetProvider::class.java))

    fun notify(context: Context, status: String? = null) {
        if (ids(context).isEmpty()) return
        context.sendBroadcast(Intent(context, ZifraScheduleWidgetProvider::class.java)
            .setAction(RENDER).putExtra("status", status))
    }

    fun alarm(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context, 2, Intent(context, ZifraScheduleWidgetProvider::class.java).setAction(RENDER),
        PendingIntent.FLAG_IMMUTABLE,
    )

    suspend fun render(context: Context, status: String?) = lock.withLock {
        val ids = ids(context)
        if (ids.isEmpty()) return@withLock
        val container = (context as ZifraApplication).container
        val now = CollegeTime.now()
        val date = now.toLocalDate()
        val minute = now.hour * 60 + now.minute
        var header = "Ц42"
        var demo = false
        val state = try {
            val settings = container.settingsStore.settings.first()
            demo = settings.demo
            val group = settings.group.trim().ifBlank { if (demo) DemoData.groups.first() else "" }
            val subgroup = settings.subgroup
            when {
                settings.hidden -> WidgetState("Расписание скрыто", "Откройте приложение")
                group.isEmpty() -> WidgetState("Выберите группу", "Откройте приложение")
                demo -> {
                    header = "$group · Демо"
                    widgetState(DemoData.day(group, date, subgroup), DemoData.day(group, date.plusDays(1), subgroup), minute)
                }
                !container.hasScheduleSession() -> WidgetState("Войдите в аккаунт", "Откройте приложение")
                else -> {
                    val cache = container.scheduleCache
                    val today = cache.getDay(group, date, subgroup)
                    val tomorrow = cache.getDay(group, date.plusDays(1), subgroup)
                    val stamp = today?.let {
                        Instant.ofEpochMilli(it.savedAtMillis).atZone(CollegeTime.zone)
                            .format(DateTimeFormatter.ofPattern("dd.MM HH:mm"))
                    }
                    val info = status ?: today?.day?.cacheTime?.takeIf { today.day.isOffline && it.isNotBlank() }
                        ?.let { "Офлайн $it" } ?: stamp?.let { "Кэш $it" }
                    header = listOfNotNull(group, info).joinToString(" · ")
                    widgetState(today?.day, tomorrow?.day, minute)
                }
            }
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) {
            WidgetState("Данные недоступны", "Откройте приложение")
        }
        val manager = AppWidgetManager.getInstance(context)
        val landscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val prefs = context.getSharedPreferences("widget", Context.MODE_PRIVATE)
        ids.forEach { id ->
            val options = manager.getAppWidgetOptions(id)
            val width = options.getInt(if (landscape) AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH
                else AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 280)
            val height = options.getInt(if (landscape) AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT
                else AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 130)
            val views = renderWidget(context, state, header, width, height, demo, prefs.getBoolean("simple$id", false))
            val toggle = Intent(context, ZifraScheduleWidgetProvider::class.java)
                .setAction("toggle").putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            val scale = context.resources.configuration.fontScale.coerceAtLeast(1f)
            if (widgetSize((width / scale).toInt(), (height / scale).toInt()) == WidgetSize.DAY) {
                views.setOnClickPendingIntent(R.id.widget_header,
                    PendingIntent.getBroadcast(context, id, toggle, PendingIntent.FLAG_IMMUTABLE))
                views.setContentDescription(R.id.widget_header, "$header. Показать или скрыть список пар")
            }
            manager.updateAppWidget(id, views)
        }
        val trigger = date.atStartOfDay(CollegeTime.zone).plusMinutes(state.boundary.toLong())
        context.getSystemService(AlarmManager::class.java).set(AlarmManager.RTC, trigger.toInstant().toEpochMilli(), alarm(context))
    }
}

class ZifraScheduleWidgetProvider : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        when (intent.action) {
            WidgetUpdates.REFRESH -> WorkManager.getInstance(app).enqueueUniqueWork(
                "widget-refresh", ExistingWorkPolicy.KEEP, OneTimeWorkRequestBuilder<WidgetRefreshWorker>().build(),
            )
            WidgetUpdates.RENDER, "toggle", AppWidgetManager.ACTION_APPWIDGET_UPDATE,
            AppWidgetManager.ACTION_APPWIDGET_OPTIONS_CHANGED -> {
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        if (intent.action == "toggle") {
                            val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1)
                            val prefs = app.getSharedPreferences("widget", Context.MODE_PRIVATE)
                            prefs.edit { putBoolean("simple$id", !prefs.getBoolean("simple$id", false)) }
                        }
                        withTimeout(8000) { WidgetUpdates.render(app, intent.getStringExtra("status")) }
                    } finally {
                        pending.finish()
                    }
                }
            }
            else -> super.onReceive(context, intent)
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        context.getSharedPreferences("widget", Context.MODE_PRIVATE).edit {
            appWidgetIds.forEach { remove("simple$it") }
        }
    }

    override fun onDisabled(context: Context) {
        context.getSystemService(AlarmManager::class.java).cancel(WidgetUpdates.alarm(context))
        WorkManager.getInstance(context).cancelUniqueWork("widget-refresh")
    }

    companion object {
        const val EXTRA_TARGET = "extra_target"
    }
}

class WidgetRefreshWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as ZifraApplication
        if (WidgetUpdates.ids(app).isEmpty()) return Result.success()
        val container = app.container
        val settings = container.settingsStore.settings.first()
        if (settings.hidden || settings.demo || settings.group.isBlank()) {
            WidgetUpdates.notify(app)
            return Result.success()
        }
        val prefs = app.getSharedPreferences("widget", Context.MODE_PRIVATE)
        val repository = container.remoteScheduleRepository
        val now = System.currentTimeMillis()
        if (now < maxOf(repository.refreshAfterMillis, prefs.getLong("refreshAfter", 0))) {
            WidgetUpdates.notify(app, "Повторите позже")
            return Result.success()
        }
        prefs.edit { putLong("refreshAfter", now + 5000) }
        WidgetUpdates.notify(app, "Обновление…")
        try {
            if (container.authRepository.currentAccessToken().isNullOrBlank()) container.authRepository.restoreSession()
            val result = repository.loadDay(
                settings.group, CollegeTime.now().toLocalDate(), settings.subgroup, force = true,
            )
            if (repository.refreshAfterMillis > now + 5000) {
                prefs.edit { putLong("refreshAfter", repository.refreshAfterMillis) }
            }
            val message = when (result) {
                is LoadResult.Failure -> when (result.kind) {
                    LoadFailureKind.NETWORK, LoadFailureKind.TIMEOUT -> "Нет связи"
                    LoadFailureKind.RATE_LIMITED -> "Повторите позже"
                    LoadFailureKind.NOT_AUTHENTICATED -> "Войдите в профиль"
                    else -> "Не удалось обновить"
                }
                is LoadResult.Success -> if (result.value.pendingConfirmation) "Ждём подтверждения" else null
            }
            WidgetUpdates.notify(app, message)
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) {
            WidgetUpdates.notify(app, "Не удалось обновить")
        }
        return Result.success()
    }
}
