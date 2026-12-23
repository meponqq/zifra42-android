package ru.zifra42.app.feature.schedule

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.zifra42.app.core.datastore.lessonNoteKey
import ru.zifra42.app.core.designsystem.LocalZifraColors
import ru.zifra42.app.core.designsystem.ZifraSpacing
import ru.zifra42.app.core.model.CardDensity
import ru.zifra42.app.core.model.Lesson
import ru.zifra42.app.core.model.LessonState
import ru.zifra42.app.core.model.LessonTimeline
import ru.zifra42.app.core.model.nextLessonKey
import ru.zifra42.app.core.model.timelineFor
import java.time.LocalDate

/**
 * Переиспользуемая вертикальная лента пар: карточки, перемены и состояния.
 * Основной экран использует те же карточки в LazyColumn, а этот composable
 * удобен для небольших экранов, превью и UI Gallery.
 */
@Composable
fun ScheduleTimeline(
    lessons: List<Lesson>,
    nowMinutes: Int,
    modifier: Modifier = Modifier,
    density: CardDensity = CardDensity.COMFORTABLE,
    embedded: Boolean = false,
    date: LocalDate? = null,
    notesByKey: Map<String, String> = emptyMap(),
    onLessonClick: (Lesson) -> Unit = {},
) {
    val colors = LocalZifraColors.current
    val nextKey = if (nowMinutes < 0) null else nextLessonKey(lessons, nowMinutes)
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(if (embedded) 0.dp else 2.dp)) {
        lessons.forEachIndexed { index, lesson ->
            val note = date?.let { notesByKey[lessonNoteKey(it, lesson.pairNumber, lesson.discipline)] }
            val timeline = timelineFor(lesson, nowMinutes, nextKey)
            androidx.compose.runtime.key(lesson.key) {
                ZifraLessonCard(
                    lesson = lesson,
                    timeline = timeline,
                    density = density,
                    onClick = { onLessonClick(lesson) },
                    liveProgress = embedded,
                    embedded = embedded,
                    note = note,
                )
            }
            if (index < lessons.lastIndex) {
                val next = lessons[index + 1]
                val gap = next.startMinutes - lesson.endMinutes
                if (gap > 0) {
                    if (!embedded) Spacer(Modifier.height(6.dp))
                    BreakIndicator(
                        gapMinutes = gap,
                        nextPair = next.pairNumber,
                        nowMinutes = nowMinutes,
                        breakEndMinutes = next.startMinutes,
                    )
                } else if (embedded) {
                    if (timeline.state == LessonState.CURRENT ||
                        timelineFor(next, nowMinutes, nextKey).state == LessonState.CURRENT
                    ) {
                        Spacer(Modifier.height(6.dp))
                    } else {
                        HorizontalDivider(
                            modifier = Modifier.fillMaxWidth(),
                            color = colors.divider,
                        )
                    }
                }
            }
            if (!embedded && index < lessons.lastIndex) Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
fun LessonCard(
    lesson: Lesson,
    timeline: LessonTimeline,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    density: CardDensity = CardDensity.COMFORTABLE,
) {
    ZifraLessonCard(lesson = lesson, timeline = timeline, density = density, onClick = onClick, modifier = modifier)
}

@Composable
fun CurrentLessonCard(
    lesson: Lesson,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    density: CardDensity = CardDensity.COMFORTABLE,
    progress: Float = 0.42f,
    minutesLeft: Int = 45,
) {
    ZifraLessonCard(
        lesson = lesson,
        timeline = LessonTimeline(LessonState.CURRENT, progress = progress, minutesLeft = minutesLeft),
        density = density,
        onClick = onClick,
        modifier = modifier,
        liveProgress = false,
    )
}

@Composable
fun NextLessonCard(
    lesson: Lesson,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    density: CardDensity = CardDensity.COMFORTABLE,
    minutesLeft: Int = 35,
) {
    ZifraLessonCard(
        lesson = lesson,
        timeline = LessonTimeline(LessonState.NEXT, minutesLeft = minutesLeft),
        density = density,
        onClick = onClick,
        modifier = modifier,
        liveProgress = false,
    )
}

@Composable
fun BreakIndicator(
    gapMinutes: Int,
    nextPair: Int,
    nowMinutes: Int,
    breakEndMinutes: Int,
    modifier: Modifier = Modifier,
) {
    ZifraBreakRow(
        gapMinutes = gapMinutes,
        nextPair = nextPair,
        nowMinutes = nowMinutes,
        breakEndMinutes = breakEndMinutes,
        modifier = modifier,
    )
}
