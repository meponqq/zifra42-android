package ru.zifra42.app.feature.eios

import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import coil3.request.ImageRequest
import coil3.request.crossfade
import java.util.Locale
import kotlin.math.abs
import ru.zifra42.app.core.data.EiosAttachment
import ru.zifra42.app.core.data.attachmentExtension
import ru.zifra42.app.core.data.formatAttachmentBytes
import ru.zifra42.app.core.data.isImageAttachment
import ru.zifra42.app.core.data.isVideoAttachment
import ru.zifra42.app.core.designsystem.LocalZifraAnimationsEnabled
import ru.zifra42.app.core.designsystem.LocalZifraColors
import ru.zifra42.app.core.designsystem.ZifraCard
import ru.zifra42.app.core.designsystem.ZifraIcons
import ru.zifra42.app.core.designsystem.ZifraListItem
import ru.zifra42.app.core.designsystem.ZifraShapes
import ru.zifra42.app.core.designsystem.ZifraSpacing
import ru.zifra42.app.core.designsystem.ZifraTypography
import ru.zifra42.app.feature.materials.ZifraMediaCache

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

/**
 * Deterministic muted tonal avatar circle for contacts and chat threads.
 * Picks one of 6 high-contrast tones from the name hash without harsh borders.
 */
@Composable
fun ContactAvatar(
    initials: String,
    seed: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
) {
    val colors = LocalZifraColors.current
    val palette = if (colors.isLight) {
        listOf(
            Color(0xFF475569) to Color(0xFFEFF2F6), // Slate
            Color(0xFF4338CA) to Color(0xFFEEF2FF), // Indigo
            Color(0xFF047857) to Color(0xFFECFDF5), // Emerald
            Color(0xFF0F766E) to Color(0xFFF0FDFA), // Teal
            Color(0xFFB45309) to Color(0xFFFFFBEB), // Amber
            Color(0xFFBE123C) to Color(0xFFFFF1F2), // Rose
        )
    } else {
        listOf(
            Color(0xFFCBD5E1) to Color(0xFF232730), // Slate
            Color(0xFFA5B4FC) to Color(0xFF1F2338), // Indigo
            Color(0xFF6EE7B7) to Color(0xFF162925), // Emerald
            Color(0xFF5EEAD4) to Color(0xFF162929), // Teal
            Color(0xFFFCD34D) to Color(0xFF2B2418), // Amber
            Color(0xFFFDA4AF) to Color(0xFF2E1E24), // Rose
        )
    }
    val idx = abs(seed.ifBlank { initials }.hashCode()) % palette.size
    val (fg, bg) = palette[idx]
    val fontSize = when {
        size >= 44.dp -> 14.sp
        size >= 38.dp -> 12.sp
        else -> 11.sp
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initials.take(2).uppercase(),
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = fontSize,
                fontWeight = FontWeight.SemiBold,
            ),
            color = fg,
            maxLines = 1,
        )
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
fun ChatAttachmentItem(
    file: EiosAttachment,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when {
        isImageAttachment(file) -> ChatImageAttachmentCard(file = file, onClick = onClick, modifier = modifier)
        isVideoAttachment(file) -> ChatVideoAttachmentCard(file = file, onClick = onClick, modifier = modifier)
        else -> {
            val meta = listOfNotNull(
                file.mime?.takeIf { it.isNotBlank() && it != "application/octet-stream" },
                file.sizeBytes?.takeIf { it > 0L }?.let(::formatAttachmentBytes),
            ).joinToString(" · ").ifBlank { "Вложение" }
            AttachmentPreview(
                fileName = file.name,
                meta = meta,
                modifier = modifier,
                onClick = onClick,
            )
        }
    }
}

@Composable
private fun ChatImageAttachmentCard(
    file: EiosAttachment,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = LocalZifraColors.current
    val animationsEnabled = LocalZifraAnimationsEnabled.current
    val imageLoader = remember(context) { ZifraMediaCache.imageLoader(context) }
    val cachedFile = remember(file.url, file.name) {
        ZifraMediaCache.peekCachedRemoteFile(context, file.url, file.name)
    }
    var painterState by remember(file.url) { mutableStateOf<AsyncImagePainter.State>(AsyncImagePainter.State.Empty) }

    if (painterState is AsyncImagePainter.State.Error) {
        val meta = listOfNotNull(
            file.sizeBytes?.takeIf { it > 0L }?.let(::formatAttachmentBytes),
            "Открыть фото",
        ).joinToString(" · ")
        AttachmentPreview(
            fileName = file.name,
            meta = meta,
            modifier = modifier,
            onClick = onClick,
        )
        return
    }

    val ext = attachmentExtension(file.name)
    val badgeLabel = when {
        ext == "gif" -> "GIF"
        cachedFile != null -> "В кэше"
        file.sizeBytes != null && file.sizeBytes > 0L -> formatAttachmentBytes(file.sizeBytes)
        else -> null
    }
    val model = remember(file.url, cachedFile, animationsEnabled) {
        ImageRequest.Builder(context)
            .data(cachedFile ?: file.url)
            .crossfade(if (animationsEnabled) 150 else 0)
            .build()
    }

    Surface(
        modifier = modifier
            .widthIn(min = 164.dp, max = 252.dp)
            .clip(RoundedCornerShape(14.dp))
            .semantics { contentDescription = "Открыть фото ${file.name}" }
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceElevated,
        border = BorderStroke(0.6.dp, colors.border.copy(alpha = 0.7f)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 128.dp, max = 228.dp),
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                model = model,
                imageLoader = imageLoader,
                contentDescription = file.name,
                contentScale = ContentScale.Crop,
                onState = { painterState = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 128.dp, max = 228.dp),
            )
            if (painterState is AsyncImagePainter.State.Loading || painterState is AsyncImagePainter.State.Empty) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .background(colors.surfaceElevated),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.dp,
                        color = colors.scheduleAccent,
                    )
                }
            }
            if (badgeLabel != null) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.58f),
                ) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatVideoAttachmentCard(
    file: EiosAttachment,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = LocalZifraColors.current
    val cachedFile = remember(file.url, file.name) {
        ZifraMediaCache.peekCachedRemoteFile(context, file.url, file.name)
    }
    val thumbData by produceState<Pair<ImageBitmap, Long?>?>(
        initialValue = null,
        key1 = file.url,
        key2 = file.name,
    ) {
        value = ZifraMediaCache.loadCachedVideoThumbnail(context, file.url, file.name)
    }

    val durationText = thumbData?.second?.takeIf { it > 0L }?.let(::formatVideoDurationShort)
    val metaParts = listOfNotNull(
        durationText,
        file.sizeBytes?.takeIf { it > 0L }?.let(::formatAttachmentBytes),
        if (cachedFile != null) "В кэше" else "Видео",
    ).joinToString(" · ")

    Surface(
        modifier = modifier
            .widthIn(min = 196.dp, max = 256.dp)
            .aspectRatio(16f / 10f)
            .clip(RoundedCornerShape(14.dp))
            .semantics { contentDescription = "Открыть видео ${file.name}" }
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceElevated,
        border = BorderStroke(0.6.dp, colors.border.copy(alpha = 0.7f)),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            val bitmap = thumbData?.first
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = file.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Black.copy(alpha = 0.14f), Color.Black.copy(alpha = 0.62f)),
                            ),
                        ),
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    colors.surfaceSelected,
                                    colors.surfaceElevated,
                                ),
                            ),
                        ),
                )
            }
            Surface(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(44.dp),
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.62f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = ZifraIcons.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = ZifraIcons.Videocam,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.88f),
                    modifier = Modifier.size(14.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = file.name,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = metaParts,
                        style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall).copy(fontSize = 10.sp),
                        color = Color.White.copy(alpha = 0.80f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private fun formatVideoDurationShort(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", min, sec)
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
