package ru.zifra42.app.feature.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import ru.zifra42.app.MainActivity
import ru.zifra42.app.R
import ru.zifra42.app.core.designsystem.ZifraColorTokens
import ru.zifra42.app.core.model.formatClock

internal data class WidgetPalette(
    val backgroundRes: Int,
    val backgroundTint: Int?,
    val textPrimary: Int,
    val textSecondary: Int,
    val textMuted: Int,
    val accent: Int,
    val warning: Int,
    val divider: Int,
    val progressTrack: Int,
)

internal fun resolveWidgetPalette(
    context: Context,
    theme: WidgetTheme,
    appTokens: ZifraColorTokens? = null,
): WidgetPalette {
    val systemNight = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
        Configuration.UI_MODE_NIGHT_YES
    return when (theme) {
        WidgetTheme.APP -> if (appTokens != null) {
            WidgetPalette(
                backgroundRes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    R.drawable.widget_bg_tintable
                } else if (appTokens.isLight) {
                    R.drawable.widget_bg_light
                } else {
                    R.drawable.widget_bg_graphite
                },
                backgroundTint = appTokens.surface.toArgb(),
                textPrimary = appTokens.textPrimary.toArgb(),
                textSecondary = appTokens.textSecondary.toArgb(),
                textMuted = appTokens.textSecondary.copy(alpha = 0.78f).toArgb(),
                accent = appTokens.accent.toArgb(),
                warning = appTokens.warning.toArgb(),
                divider = appTokens.divider.toArgb(),
                progressTrack = appTokens.surfaceSelected.toArgb(),
            )
        } else {
            resolveWidgetPalette(context, WidgetTheme.SYSTEM, null)
        }
        WidgetTheme.LIGHT -> WidgetPalette(
            backgroundRes = R.drawable.widget_bg_light,
            backgroundTint = null,
            textPrimary = 0xFF141417.toInt(),
            textSecondary = 0xFF52525E.toInt(),
            textMuted = 0xFF6B7280.toInt(),
            accent = 0xFF18181B.toInt(),
            warning = 0xFF9A5B00.toInt(),
            divider = 0xFFDFDFE8.toInt(),
            progressTrack = 0xFFD8D8E4.toInt(),
        )
        WidgetTheme.MONO -> WidgetPalette(
            backgroundRes = R.drawable.widget_bg_mono,
            backgroundTint = null,
            textPrimary = 0xFFF4F4F5.toInt(),
            textSecondary = 0xFFA1A1AA.toInt(),
            textMuted = 0xFF85858F.toInt(),
            accent = 0xFFF4F4F5.toInt(),
            warning = 0xFFE5C07B.toInt(),
            divider = 0xFF26262A.toInt(),
            progressTrack = 0xFF26262A.toInt(),
        )
        WidgetTheme.TRANSPARENT -> WidgetPalette(
            backgroundRes = R.drawable.widget_bg_transparent,
            backgroundTint = null,
            textPrimary = 0xFFF7F7FA.toInt(),
            textSecondary = 0xFFE4E4EC.toInt(),
            textMuted = 0xFFD8D8E2.toInt(),
            accent = 0xFFF4F4F5.toInt(),
            warning = 0xFFFCD34D.toInt(),
            divider = 0x3DFFFFFF,
            progressTrack = 0x45FFFFFF,
        )
        WidgetTheme.SYSTEM -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (!systemNight) {
                WidgetPalette(
                    backgroundRes = R.drawable.widget_bg_tintable,
                    backgroundTint = context.getColor(android.R.color.system_neutral1_50),
                    textPrimary = context.getColor(android.R.color.system_neutral1_900),
                    textSecondary = context.getColor(android.R.color.system_neutral2_700),
                    textMuted = context.getColor(android.R.color.system_neutral2_600),
                    accent = context.getColor(android.R.color.system_accent1_600),
                    warning = 0xFF9A5B00.toInt(),
                    divider = context.getColor(android.R.color.system_neutral2_200),
                    progressTrack = context.getColor(android.R.color.system_neutral2_200),
                )
            } else {
                WidgetPalette(
                    backgroundRes = R.drawable.widget_bg_tintable,
                    backgroundTint = context.getColor(android.R.color.system_neutral1_900),
                    textPrimary = context.getColor(android.R.color.system_neutral1_50),
                    textSecondary = context.getColor(android.R.color.system_neutral2_200),
                    textMuted = context.getColor(android.R.color.system_neutral2_400),
                    accent = context.getColor(android.R.color.system_accent1_200),
                    warning = 0xFFFCD34D.toInt(),
                    divider = context.getColor(android.R.color.system_neutral2_700),
                    progressTrack = context.getColor(android.R.color.system_neutral2_700),
                )
            }
        } else if (!systemNight) {
            resolveWidgetPalette(context, WidgetTheme.LIGHT, null)
        } else {
            resolveWidgetPalette(context, WidgetTheme.DARK, null)
        }
        WidgetTheme.DARK -> WidgetPalette(
            backgroundRes = R.drawable.widget_bg_graphite,
            backgroundTint = null,
            textPrimary = 0xFFF4F4F5.toInt(),
            textSecondary = 0xFFA1A1AA.toInt(),
            textMuted = 0xFF8A8A96.toInt(),
            accent = 0xFFF4F4F5.toInt(),
            warning = 0xFFFCD34D.toInt(),
            divider = 0xFF22222A.toInt(),
            progressTrack = 0xFF26262E.toInt(),
        )
    }
}

private fun formatWidgetRemaining(minutes: Int, compact: Boolean = false): String = when {
    minutes <= 0 -> ""
    compact && minutes < 60 -> "ещё ${minutes}м"
    compact && minutes % 60 == 0 -> "ещё ${minutes / 60}ч"
    compact -> "ещё ${minutes / 60}ч ${minutes % 60}м"
    minutes < 60 -> "ещё $minutes мин"
    minutes % 60 == 0 -> "ещё ${minutes / 60} ч"
    else -> "ещё ${minutes / 60} ч ${minutes % 60} м"
}

internal fun renderWidget(
    context: Context,
    state: WidgetState,
    header: String,
    width: Int,
    height: Int,
    demo: Boolean,
    simple: Boolean = false,
    theme: WidgetTheme = WidgetTheme.APP,
    showGroup: Boolean = true,
    appTokens: ZifraColorTokens? = null,
): RemoteViews {
    val scale = context.resources.configuration.fontScale.coerceAtLeast(1f)
    val available = (height / scale).toInt()
    val size = widgetSize((width / scale).toInt(), available)
    val layout = when (size) {
        WidgetSize.COMPACT -> R.layout.widget_compact
        WidgetSize.LIVE -> R.layout.widget_live
        WidgetSize.DAY -> R.layout.widget_day
        WidgetSize.SQUARE -> R.layout.widget_square
    }
    val palette = resolveWidgetPalette(context, theme, appTokens)
    val views = RemoteViews(context.packageName, layout)
    fun show(id: Int, visible: Boolean) = views.setViewVisibility(id, if (visible) View.VISIBLE else View.GONE)

    // Apply selected widget surface theme (matches active app palette when theme == APP).
    views.setInt(android.R.id.background, "setBackgroundResource", palette.backgroundRes)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (palette.backgroundTint != null) {
            views.setColorStateList(
                android.R.id.background,
                "setBackgroundTintList",
                ColorStateList.valueOf(palette.backgroundTint),
            )
        } else {
            views.setColorStateList(android.R.id.background, "setBackgroundTintList", null)
        }
        views.setColorStateList(
            R.id.widget_progress,
            "setProgressTintList",
            ColorStateList.valueOf(palette.accent),
        )
        views.setColorStateList(
            R.id.widget_progress,
            "setProgressBackgroundTintList",
            ColorStateList.valueOf(palette.progressTrack),
        )
    }

    val open = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(ZifraScheduleWidgetProvider.EXTRA_TARGET, "today")
    }
    val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    views.setOnClickPendingIntent(android.R.id.background, PendingIntent.getActivity(context, 0, open, flags))

    val picked = state.selected
    val isActive = state.phase == WidgetPhase.ACTIVE && picked != null
    val isBreak = state.phase == WidgetPhase.BREAK && picked != null
    val isPrivacy = state.phase == WidgetPhase.PRIVACY
    val place = when {
        isPrivacy -> ""
        picked == null -> ""
        picked.isOnline -> "Онлайн"
        else -> picked.room.removePrefix("каб.").trim()
    }
    val remaining = formatWidgetRemaining(state.remainingMinutes, compact = size == WidgetSize.SQUARE)

    val meta = when {
        size == WidgetSize.SQUARE && picked != null -> when {
            isActive -> remaining.ifBlank { formatClock(picked.startMinutes) }
            isBreak -> "В ${state.time}"
            else -> formatClock(picked.startMinutes)
        }
        size == WidgetSize.SQUARE -> if (state.time.isNotEmpty()) "Завтра ${state.time}" else ""
        picked == null && state.time.isNotEmpty() -> {
            if (size == WidgetSize.COMPACT) {
                listOfNotNull("Завтра ${state.time}", state.detail).joinToString(" · ")
            } else {
                "Следующий учебный день"
            }
        }
        picked == null -> state.detail
        isActive -> listOfNotNull(
            "${formatClock(picked.startMinutes)}-${state.time}",
            remaining.takeIf(String::isNotBlank),
        ).joinToString(" · ")
        isBreak -> listOfNotNull(
            "Перемена · ${picked.pairNumber} пара в ${state.time}",
            remaining.takeIf(String::isNotBlank),
        ).joinToString(" · ")
        else -> "${formatClock(picked.startMinutes)}-${formatClock(picked.endMinutes)} · ${picked.pairNumber} пара"
    }

    views.setTextViewText(R.id.widget_title, state.title)
    views.setTextColor(R.id.widget_title, palette.textPrimary)
    views.setTextViewText(R.id.widget_meta, meta)
    views.setTextColor(
        R.id.widget_meta,
        when {
            isBreak -> palette.warning
            isActive && size == WidgetSize.SQUARE -> palette.accent
            else -> palette.textSecondary
        },
    )
    // Keep the entire lesson name and room visible at the smallest host heights and
    // very large system text. Preserve the time caption unless it cannot fit.
    val compactHasTimeRoom = size != WidgetSize.COMPACT || available >= 44
    show(R.id.widget_meta, meta.isNotEmpty() && compactHasTimeRoom)

    views.setTextViewText(R.id.widget_place, place)
    views.setTextColor(R.id.widget_place, palette.textPrimary)
    show(R.id.widget_place, place.isNotEmpty())

    val showProgress = isActive && state.progress in 0..100 &&
        (size != WidgetSize.COMPACT || available >= 56)
    show(R.id.widget_progress, showProgress)
    if (showProgress) {
        views.setProgressBar(R.id.widget_progress, 100, state.progress, false)
    }

    if (size == WidgetSize.SQUARE) {
        val groupLabel = header.substringBefore(" · ").trim()
            .takeIf { showGroup && !isPrivacy && it.isNotBlank() && it != "Ц42" }
        val subText = when {
            isPrivacy -> "Приватность"
            picked != null && isBreak -> listOfNotNull("Перемена · ${picked.pairNumber} пара", groupLabel).joinToString(" · ")
            picked != null -> listOfNotNull("${formatClock(picked.startMinutes)}-${formatClock(picked.endMinutes)}", groupLabel).joinToString(" · ")
            state.phase == WidgetPhase.OFFLINE -> "Офлайн"
            state.phase == WidgetPhase.EMPTY -> groupLabel ?: "Свободно"
            state.time.isNotEmpty() -> "Завтра"
            else -> groupLabel.orEmpty()
        }
        views.setTextViewText(R.id.widget_square_sub, subText)
        views.setTextColor(R.id.widget_square_sub, if (state.changed) palette.warning else palette.textMuted)
        show(R.id.widget_square_sub, subText.isNotEmpty())
        return views
    }

    if (size == WidgetSize.COMPACT) {
        return views
    }

    // LIVE (4x2) and DAY (4x3)
    val baseHeaderParts = header
        .split("·")
        .map(String::trim)
        .filter { it.isNotBlank() && it != "Демо" && (showGroup || it == "Офлайн" || it.contains("Нет") || it.contains("Обнов")) }
    val cleanHeader = baseHeaderParts.joinToString(" · ")
    val phasePrefix = when {
        isPrivacy -> null
        state.changed && picked != null -> "Замена"
        isActive -> "Сейчас"
        isBreak -> "Перемена"
        state.phase == WidgetPhase.UPCOMING -> "Далее"
        state.phase == WidgetPhase.OFFLINE -> "Офлайн"
        else -> null
    }
    val headerText = when {
        isPrivacy -> "Ц42"
        state.isOffline && !cleanHeader.contains("Офлайн") -> {
            listOfNotNull(phasePrefix, cleanHeader.takeIf(String::isNotBlank), "Офлайн").joinToString(" · ")
        }
        phasePrefix == "Офлайн" && cleanHeader.contains("Офлайн") -> cleanHeader
        phasePrefix != null && cleanHeader.isNotBlank() && !cleanHeader.startsWith(phasePrefix) -> "$phasePrefix · $cleanHeader"
        phasePrefix != null && cleanHeader.isBlank() -> phasePrefix
        cleanHeader.isBlank() -> "Ц42"
        else -> cleanHeader
    }
    views.setTextViewText(R.id.widget_header, headerText)
    views.setTextColor(
        R.id.widget_header,
        when {
            state.changed && picked != null -> palette.warning
            state.isOffline || state.phase == WidgetPhase.OFFLINE -> palette.warning
            isActive -> palette.accent
            else -> palette.textSecondary
        },
    )
    views.setInt(R.id.widget_divider, "setBackgroundColor", palette.divider)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        views.setColorStateList(
            R.id.widget_refresh,
            "setImageTintList",
            ColorStateList.valueOf(palette.textMuted),
        )
    }

    val refresh = Intent(context, ZifraScheduleWidgetProvider::class.java).setAction(WidgetUpdates.REFRESH)
    views.setOnClickPendingIntent(R.id.widget_refresh, PendingIntent.getBroadcast(context, 1, refresh, flags))
    show(R.id.widget_refresh, !isPrivacy)

    views.removeAllViews(R.id.widget_rows)
    // At the shortest LIVE sizes keep the current lesson and the full refresh target.
    // An optional next row should disappear instead of being clipped by the host.
    if (size == WidgetSize.LIVE && available < 134) {
        show(R.id.widget_divider, false)
        show(R.id.widget_rows, false)
        return views
    }
    val expanded = size == WidgetSize.DAY && !simple
    val count = if (expanded) ((available - 144) / 24).coerceIn(1, 6) else 1
    val following = if (isPrivacy) {
        emptyList()
    } else if (expanded) {
        state.lessons.filter { picked != null && it.startMinutes >= picked.endMinutes && it != picked }.take(count)
    } else {
        listOfNotNull(state.next)
    }

    val hasTomorrowRow = !isPrivacy && picked == null && state.time.isNotEmpty() && state.detail.isNotBlank()
    val showFooterFallback = !isPrivacy &&
        following.isEmpty() &&
        !hasTomorrowRow &&
        picked != null &&
        state.footer.isNotBlank() &&
        (!isBreak || size == WidgetSize.DAY)
    val hasRows = following.isNotEmpty() || hasTomorrowRow || showFooterFallback
    show(R.id.widget_divider, hasRows)
    show(R.id.widget_rows, hasRows)

    if (hasTomorrowRow) {
        val row = RemoteViews(context.packageName, R.layout.widget_row)
        row.setViewVisibility(R.id.widget_row_time, View.VISIBLE)
        row.setTextViewText(R.id.widget_row_time, state.time)
        row.setTextViewText(R.id.widget_row, state.detail)
        val roomLabel = state.footer.removePrefix("каб.").trim()
        row.setTextViewText(R.id.widget_room, roomLabel)
        row.setViewVisibility(R.id.widget_room, if (roomLabel.isNotEmpty()) View.VISIBLE else View.GONE)
        row.setTextColor(R.id.widget_row_time, palette.accent)
        row.setTextColor(R.id.widget_row, palette.textSecondary)
        row.setTextColor(R.id.widget_room, palette.textPrimary)
        views.addView(R.id.widget_rows, row)
    } else if (showFooterFallback) {
        val row = RemoteViews(context.packageName, R.layout.widget_row)
        row.setViewVisibility(R.id.widget_row_time, View.GONE)
        row.setTextViewText(R.id.widget_row, state.footer)
        row.setTextColor(R.id.widget_row, palette.textSecondary)
        row.setViewVisibility(R.id.widget_room, View.GONE)
        views.addView(R.id.widget_rows, row)
    }

    val startCounts = following.groupingBy { it.startMinutes }.eachCount()
    following.forEach { lesson ->
        val row = RemoteViews(context.packageName, R.layout.widget_row)
        row.setViewVisibility(R.id.widget_row_time, View.VISIBLE)
        row.setTextViewText(R.id.widget_row_time, formatClock(lesson.startMinutes))
        row.setTextViewText(R.id.widget_row, lesson.discipline)
        val baseRoom = when {
            lesson.isCancelled -> "Отмена"
            lesson.isOnline -> "Онлайн"
            else -> lesson.room.removePrefix("каб.").trim()
        }
        val showSub = lesson.subgroup > 0 && (startCounts[lesson.startMinutes] ?: 0) > 1
        val roomLabel = when {
            showSub && baseRoom.isNotEmpty() -> "${lesson.subgroup} п/г · $baseRoom"
            showSub -> "${lesson.subgroup} п/г"
            else -> baseRoom
        }
        row.setTextViewText(R.id.widget_room, roomLabel)
        row.setViewVisibility(R.id.widget_room, if (roomLabel.isNotEmpty()) View.VISIBLE else View.GONE)
        row.setTextColor(R.id.widget_row_time, if (lesson.isCancelled) palette.warning else palette.textMuted)
        row.setTextColor(R.id.widget_row, if (lesson.isCancelled) palette.warning else palette.textSecondary)
        row.setTextColor(R.id.widget_room, if (lesson.isCancelled) palette.warning else palette.textPrimary)
        views.addView(R.id.widget_rows, row)
    }

    return views
}
