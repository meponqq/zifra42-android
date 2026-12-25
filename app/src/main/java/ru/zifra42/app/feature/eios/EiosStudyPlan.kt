package ru.zifra42.app.feature.eios

import ru.zifra42.app.core.data.EiosTask
import ru.zifra42.app.core.data.EiosTaskBucket

/** Uses the existing deadline feed, never estimates dates or joins by a subject's title. */
internal enum class StudyTaskState(val label: String) {
    OVERDUE("Просрочено"),
    UPCOMING("Скоро"),
    REVIEW("Уточнить"),
    OPEN("Активно"),
    COMPLETED("Отмечено выполненным"),
}

internal data class StudyTask(val task: EiosTask, val state: StudyTaskState)

internal data class EiosStudyPlan(val items: List<StudyTask>) {
    val pending get() = items.filter { it.state != StudyTaskState.COMPLETED }
    val completedCount get() = items.count { it.state == StudyTaskState.COMPLETED }
    fun count(state: StudyTaskState) = items.count { it.state == state }
}

internal fun buildEiosStudyPlan(tasks: List<EiosTask>): EiosStudyPlan {
    val groups = tasks.withIndex().groupBy { (index, task) ->
        // A post id alone is not proof of identity across rooms; no title-based guesses.
        if (task.roomId != null && task.roomId > 0 && task.postId != null && task.postId > 0) {
            "room:${task.roomId}:post:${task.postId}"
        } else {
            "record:$index"
        }
    }
    val ordered = groups.values.map { group ->
        // Preserve the first server-supplied record for navigation. If duplicate records
        // disagree, ask the learner to check the original instead of assigning urgency.
        val first = group.first().value
        val all = group.map { it.value }
        val conflict = all.any { it.completed != first.completed ||
            (!it.completed && (it.bucket != first.bucket || it.dueLabel.trim() != first.dueLabel.trim())) }
        val state = when {
            conflict -> StudyTaskState.REVIEW
            first.completed -> StudyTaskState.COMPLETED
            first.bucket == EiosTaskBucket.OVERDUE -> StudyTaskState.OVERDUE
            first.bucket == EiosTaskBucket.SOON -> StudyTaskState.UPCOMING
            else -> StudyTaskState.OPEN
        }
        StudyTask(first, state)
    }.sortedBy { it.state.ordinal } // Stable within each priority; do not parse lossy due labels.
    return EiosStudyPlan(ordered)
}
