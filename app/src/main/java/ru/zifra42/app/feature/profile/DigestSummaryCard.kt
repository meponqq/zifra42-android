package ru.zifra42.app.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ru.zifra42.app.core.data.BackendResult
import ru.zifra42.app.core.data.DigestSummaryInfo
import ru.zifra42.app.core.data.ProfileBackendRepository
import ru.zifra42.app.core.designsystem.LocalZifraColors
import ru.zifra42.app.core.designsystem.ZifraCard
import ru.zifra42.app.core.designsystem.ZifraShapes
import ru.zifra42.app.core.designsystem.ZifraSpacing
import ru.zifra42.app.core.designsystem.ZifraTypography

private fun pairsWord(n: Int): String {
    val mod100 = n % 100
    if (mod100 in 11..14) return "$n пар"
    return when (n % 10) {
        1 -> "$n пара"
        2, 3, 4 -> "$n пары"
        else -> "$n пар"
    }
}

/**
 * Compact day & week workload summary card backed by `/api/digest/summary`.
 */
@Composable
fun DigestSummaryCard(
    group: String,
    subgroup: Int,
    repository: ProfileBackendRepository?,
    authenticated: Boolean,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    var summary by remember(group, subgroup) { mutableStateOf<DigestSummaryInfo?>(null) }

    LaunchedEffect(repository, authenticated, group, subgroup) {
        if (repository == null || !authenticated || group.isBlank()) {
            summary = null
            return@LaunchedEffect
        }
        when (val res = repository.loadDigestSummary(group, subgroup)) {
            is BackendResult.Success -> summary = res.value
            else -> Unit
        }
    }

    val data = summary ?: return
    if (data.weekTotal == 0 && data.todayPairs == 0) return

    DigestSummaryCardContent(data = data, modifier = modifier, compact = compact)
}

@Composable
fun DigestSummaryCardContent(
    data: DigestSummaryInfo,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val colors = LocalZifraColors.current
    val maxPairs = remember(data.days) { (data.days.maxOfOrNull { it.pairs } ?: 1).coerceAtLeast(1) }
    val todaySpan = if (!data.todayStart.isNullOrBlank() && !data.todayEnd.isNullOrBlank()) {
        "${data.todayStart}-${data.todayEnd}"
    } else {
        "Свободный день"
    }
    val windowsText = if (data.todayWindows > 0) " · ${data.todayWindows} окн." else ""

    ZifraCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ZifraSpacing.lg, vertical = if (compact) 12.dp else ZifraSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ZifraSpacing.md),
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "СЕГОДНЯ",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textSecondary,
                    )
                    Text(
                        text = if (data.todayPairs > 0) pairsWord(data.todayPairs) else "Пар нет",
                        style = ZifraTypography.tabular(MaterialTheme.typography.titleMedium).copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                    )
                    Text(
                        text = todaySpan + windowsText,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                VerticalDivider(modifier = Modifier.height(36.dp), color = colors.divider)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "НЕДЕЛЯ",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textSecondary,
                    )
                    Text(
                        text = pairsWord(data.weekTotal),
                        style = ZifraTypography.tabular(MaterialTheme.typography.titleMedium).copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "${data.studyDays} уч. · ${data.freeDays} своб.",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (data.days.isNotEmpty()) {
                val trackHeight = if (compact) 30.dp else 38.dp
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    data.days.forEach { day ->
                        val ratio = if (day.pairs > 0) {
                            (day.pairs.toFloat() / maxPairs.toFloat()).coerceIn(0.22f, 1f)
                        } else {
                            0.1f
                        }
                        val fillColor = when {
                            day.isToday -> colors.scheduleAccent
                            day.pairs > 0 -> colors.scheduleAccent.copy(alpha = 0.42f)
                            else -> colors.divider
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = if (day.pairs > 0) day.pairs.toString() else "·",
                                style = ZifraTypography.tabular(MaterialTheme.typography.labelSmall).copy(
                                    fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (day.isToday) colors.scheduleAccent else colors.textSecondary,
                            )
                            Box(
                                modifier = Modifier
                                    .widthIn(max = 28.dp)
                                    .fillMaxWidth()
                                    .height(trackHeight)
                                    .clip(ZifraShapes.tiny)
                                    .background(colors.surfaceElevated),
                                contentAlignment = Alignment.BottomCenter,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(trackHeight * ratio)
                                        .clip(ZifraShapes.tiny)
                                        .background(fillColor),
                                )
                            }
                            Text(
                                text = day.shortLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Normal,
                                ),
                                color = if (day.isToday) colors.textPrimary else colors.textSecondary,
                            )
                        }
                    }
                }
            }
        }
    }
}
