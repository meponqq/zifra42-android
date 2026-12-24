package ru.zifra42.app.feature.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import ru.zifra42.app.MainActivity
import ru.zifra42.app.R

internal fun renderWidget(
    context: Context,
    state: WidgetState,
    header: String,
    width: Int,
    height: Int,
    demo: Boolean,
    simple: Boolean = false,
): RemoteViews {
    val scale = context.resources.configuration.fontScale.coerceAtLeast(1f)
    val available = (height / scale).toInt()
    val size = widgetSize((width / scale).toInt(), available)
    val square = size == WidgetSize.SQUARE
    val compact = size == WidgetSize.COMPACT
    val narrow = width < 236 * scale
    val layout = if (square) R.layout.widget_square else R.layout.widget_schedule
    val views = RemoteViews(context.packageName, layout)
    fun show(id: Int, visible: Boolean) = views.setViewVisibility(id, if (visible) View.VISIBLE else View.GONE)
    val open = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(ZifraScheduleWidgetProvider.EXTRA_TARGET, "today")
    }
    val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    views.setOnClickPendingIntent(R.id.widget_root, PendingIntent.getActivity(context, 0, open, flags))
    val picked = state.selected
    val current = picked != null && state.boundary == picked.endMinutes
    val place = when {
        picked == null -> if (state.time.isNotEmpty()) state.footer.removePrefix("каб.").trim() else ""
        picked.isOnline -> "Онлайн"
        else -> picked.room.removePrefix("каб.").trim()
    }
    val status = when {
        picked == null && state.time.isNotEmpty() -> "Завтра в ${state.time} · ${state.detail}"
        picked == null -> state.detail
        current -> "${picked.pairNumber} пара · до ${state.time}"
        else -> "${picked.pairNumber} пара · в ${state.time}"
    }
    views.setTextViewText(R.id.widget_title, state.title)
    val meta = when {
        square && picked != null -> if (current) "До ${state.time}" else "В ${state.time}"
        compact && narrow && place.isNotEmpty() -> place
        else -> status
    }
    views.setTextViewText(R.id.widget_meta, meta)
    views.setTextViewText(R.id.widget_place, place)
    views.setTextColor(R.id.widget_place, 0xFFF4F4F8.toInt())
    show(R.id.widget_place, place.isNotEmpty() && !(compact && narrow))
    if (square) return views

    views.setTextViewTextSize(R.id.widget_title, TypedValue.COMPLEX_UNIT_SP, if (compact) 16f else 18f)
    views.setInt(R.id.widget_title, "setMaxLines", if (available >= 154) 2 else 1)
    show(R.id.widget_top, !compact)
    val caption = when {
        state.changed -> "Изменения"
        current -> "Сейчас"
        picked != null -> "Далее"
        else -> "Сегодня"
    }
    views.setTextViewText(R.id.widget_header, "$caption · $header")
    views.setTextColor(R.id.widget_header, if (state.changed) 0xFFFFCC80.toInt() else 0xFFA1A1AA.toInt())
    val refresh = Intent(context, ZifraScheduleWidgetProvider::class.java).setAction(WidgetUpdates.REFRESH)
    views.setOnClickPendingIntent(R.id.widget_refresh, PendingIntent.getBroadcast(context, 1, refresh, flags))
    views.removeAllViews(R.id.widget_rows)
    val expanded = size == WidgetSize.DAY && !simple
    val count = if (expanded) ((available - 134) / 26).coerceIn(1, 8) else 1
    val following = if (expanded) {
        state.lessons.filter { picked != null && it.startMinutes >= picked.endMinutes && it != picked }.take(count)
    } else listOfNotNull(state.next)
    val showRows = !compact && (following.isNotEmpty() || picked != null)
    show(R.id.widget_divider, showRows)
    show(R.id.widget_rows, showRows)
    if (!compact && following.isEmpty() && picked != null) {
        val row = RemoteViews(context.packageName, R.layout.widget_row)
        row.setTextViewText(R.id.widget_row, state.footer)
        views.addView(R.id.widget_rows, row)
    }
    if (!compact) following.forEach { lesson ->
        val row = RemoteViews(context.packageName, R.layout.widget_row)
        val prefix = if (expanded) "" else "Далее · "
        row.setTextViewText(R.id.widget_row, if (expanded) lesson.summary() else prefix + lesson.discipline)
        row.setTextViewText(R.id.widget_room, when {
            lesson.isCancelled -> "Отмена"
            lesson.isOnline -> "Онлайн"
            else -> lesson.room.removePrefix("каб.").trim()
        })
        row.setTextColor(R.id.widget_row, if (lesson.isCancelled) 0xFFFFCC80.toInt() else 0xFFD2D2DC.toInt())
        row.setTextColor(R.id.widget_room, if (lesson.isCancelled) 0xFFFFCC80.toInt() else 0xFFF4F4F8.toInt())
        views.addView(R.id.widget_rows, row)
    }
    return views
}
