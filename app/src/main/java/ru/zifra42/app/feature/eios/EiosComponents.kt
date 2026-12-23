package ru.zifra42.app.feature.eios

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ru.zifra42.app.core.designsystem.LocalZifraColors
import ru.zifra42.app.core.designsystem.ZifraCard
import ru.zifra42.app.core.designsystem.ZifraIcons
import ru.zifra42.app.core.designsystem.ZifraListItem
import ru.zifra42.app.core.designsystem.ZifraShapes
import ru.zifra42.app.core.designsystem.ZifraSpacing
import ru.zifra42.app.core.designsystem.ZifraTypography

enum class DeadlineTone { NEUTRAL, SOON, OVERDUE, DONE }

/** Карточка дисциплины с оценкой, историей и средним баллом. */
@Composable
fun GradeCard(
    subject: String,
    teacher: String,
    average: String,
    latest: Int?,
    history: List<Int>,
    modifier: Modifier = Modifier,
) {
    val colors = LocalZifraColors.current
    ZifraCard(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(ZifraSpacing.lg)
                .semantics { stateDescription = "Средний балл $average" },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(subject, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Text(teacher, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                if (history.isNotEmpty()) {
                    Text(
                        "История: " + history.joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    average,
                    style = ZifraTypography.tabular(MaterialTheme.typography.titleLarge),
                    color = colors.textPrimary,
                )
                Text("средний", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                latest?.let {
                    Text(
                        "Последняя: $it",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.success,
                    )
                }
            }
        }
    }
}

/** Компактный индикатор срока: цвет всегда дублируется текстом статуса. */
@Composable
fun DeadlineIndicator(
    label: String,
    tone: DeadlineTone,
    modifier: Modifier = Modifier,
) {
    val colors = LocalZifraColors.current
    val color = when (tone) {
        DeadlineTone.NEUTRAL -> colors.textSecondary
        DeadlineTone.SOON -> colors.warning
        DeadlineTone.OVERDUE -> colors.error
        DeadlineTone.DONE -> colors.success
    }
    Text(
        text = label,
        modifier = modifier,
        style = MaterialTheme.typography.labelSmall,
        color = color,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
fun AssignmentCard(
    title: String,
    subject: String,
    dueLabel: String,
    tone: DeadlineTone,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val colors = LocalZifraColors.current
    val content: @Composable () -> Unit = {
        Column(modifier = Modifier.padding(ZifraSpacing.lg), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    subject,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                DeadlineIndicator(
                    label = when (tone) {
                        DeadlineTone.SOON -> "Скоро"
                        DeadlineTone.OVERDUE -> "Просрочено"
                        DeadlineTone.DONE -> "Выполнено"
                        DeadlineTone.NEUTRAL -> dueLabel
                    },
                    tone = tone,
                )
            }
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Text(dueLabel, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }
    }
    if (onClick != null) {
        ZifraCard(modifier = modifier) {
            Surface(onClick = onClick, color = Color.Transparent, modifier = Modifier.fillMaxWidth()) { content() }
        }
    } else {
        ZifraCard(modifier = modifier) { content() }
    }
}

@Composable
fun CourseCard(
    title: String,
    meta: String,
    progress: Float,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val colors = LocalZifraColors.current
    val body: @Composable () -> Unit = {
        Column(modifier = Modifier.padding(ZifraSpacing.lg), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                Spacer(Modifier.width(ZifraSpacing.sm))
                Text(
                    "${(progress.coerceIn(0f, 1f) * 100).toInt()}%",
                    style = ZifraTypography.tabular(MaterialTheme.typography.labelLarge),
                    color = colors.textPrimary,
                )
            }
            Text(meta, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(ZifraShapes.full)
                    .background(colors.surfaceSelected),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .background(colors.accent),
                )
            }
        }
    }
    if (onClick != null) {
        ZifraCard(modifier = modifier) {
            Surface(onClick = onClick, color = Color.Transparent, modifier = Modifier.fillMaxWidth()) { body() }
        }
    } else {
        ZifraCard(modifier = modifier) { body() }
    }
}

@Composable
fun ChatBubble(
    text: String,
    timeLabel: String,
    isMine: Boolean,
    modifier: Modifier = Modifier,
    attachment: String? = null,
) {
    val colors = LocalZifraColors.current
    val shape = RoundedCornerShape(
        topStart = 16.dp,
        topEnd = 16.dp,
        bottomStart = if (isMine) 16.dp else 5.dp,
        bottomEnd = if (isMine) 5.dp else 16.dp,
    )
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 300.dp)
                .clip(shape)
                .background(if (isMine) colors.accent else colors.surfaceElevated)
                .padding(horizontal = ZifraSpacing.md, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            if (attachment != null) {
                AttachmentPreview(fileName = attachment, meta = "Вложение", modifier = Modifier.widthIn(max = 250.dp))
            }
            if (text.isNotBlank()) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isMine) colors.onAccent else colors.textPrimary,
                )
            }
            Text(
                text = timeLabel,
                modifier = Modifier.align(Alignment.End),
                style = MaterialTheme.typography.labelSmall,
                color = if (isMine) colors.onAccent.copy(alpha = 0.68f) else colors.textSecondary,
            )
        }
    }
}

@Composable
fun AttachmentPreview(
    fileName: String,
    meta: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val colors = LocalZifraColors.current
    ZifraCard(
        modifier = modifier,
        shape = ZifraShapes.control,
        color = colors.surface,
        borderColor = colors.border,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (onClick != null) {
                        Modifier
                            .semantics { contentDescription = "Открыть вложение $fileName" }
                            .clickable(onClick = onClick)
                    } else Modifier,
                )
                .padding(horizontal = ZifraSpacing.md, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
        ) {
            Icon(ZifraIcons.Link, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(19.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(fileName, style = MaterialTheme.typography.labelLarge, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(meta, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
            }
        }
    }
}

@Composable
fun NotificationCard(
    title: String,
    message: String,
    timeLabel: String,
    modifier: Modifier = Modifier,
) {
    val colors = LocalZifraColors.current
    ZifraCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(ZifraSpacing.md),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.sm),
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 5.dp)
                    .size(7.dp)
                    .clip(RoundedCornerShape(50))
                    .background(colors.accent),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                    Text(timeLabel, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                }
                Text(message, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            }
        }
    }
}

@Composable
fun SettingsItem(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leadingIcon: ImageVector? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    ZifraListItem(
        title = title,
        modifier = modifier,
        subtitle = subtitle,
        leadingIcon = leadingIcon,
        trailing = trailing,
        onClick = onClick,
    )
}
