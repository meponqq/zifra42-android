package ru.zifra42.app.feature.eios

import org.junit.Assert.*
import org.junit.Test
import ru.zifra42.app.core.data.EiosTask
import ru.zifra42.app.core.data.EiosTaskBucket

class EiosStudyPlanTest {
    private fun task(
        room: Long? = 1L,
        post: Long? = 2L,
        bucket: EiosTaskBucket = EiosTaskBucket.ACTIVE,
        completed: Boolean = false,
        dueLabel: String = "12.01.2027",
        title: String = "Контрольная",
    ) = EiosTask("same-display-id", title, "Математика", dueLabel, bucket, completed, post, room)

    @Test fun mergesIdenticalTargetsButNotIndependentPostsOrUnknownTargets() {
        val plan = buildEiosStudyPlan(listOf(
            task(), task(), task(room = 3L), task(post = null), task(post = null),
        ))
        assertEquals(4, plan.items.size)
        assertEquals(4, plan.pending.size)
    }

    @Test fun conflictingCopiesAreFlaggedNotCountedAsOverdueOrComplete() {
        val original = task(bucket = EiosTaskBucket.OVERDUE)
        val completed = original.copy(completed = true)
        val plan = buildEiosStudyPlan(listOf(original, completed, task(room = 3L)))
        assertEquals(StudyTaskState.REVIEW, plan.items.first().state)
        assertEquals(1, plan.count(StudyTaskState.REVIEW))
        assertEquals(0, plan.count(StudyTaskState.OVERDUE))
        assertEquals(0, plan.completedCount)
        assertEquals(original, plan.items.first().task)
    }

    @Test fun conflictingDatesAreNotGuessedAndCompletedIsNeverUrgent() {
        val done = task(room = 4L, completed = true, bucket = EiosTaskBucket.OVERDUE)
        val plan = buildEiosStudyPlan(listOf(
            task(), task(dueLabel = "13.02.2027"), done,
            task(room = 5L, bucket = EiosTaskBucket.SOON),
            task(room = 6L, bucket = EiosTaskBucket.OVERDUE),
        ))
        assertEquals(listOf(StudyTaskState.OVERDUE, StudyTaskState.UPCOMING,
            StudyTaskState.REVIEW, StudyTaskState.COMPLETED), plan.items.map { it.state })
        assertEquals(3, plan.pending.size)
        assertEquals(1, plan.completedCount)
    }
}
