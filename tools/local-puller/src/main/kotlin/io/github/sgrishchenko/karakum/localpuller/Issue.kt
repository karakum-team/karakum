package io.github.sgrishchenko.karakum.localpuller

import io.github.sgrishchenko.karakum.localpuller.WorkflowState.*

@JvmInline
value class IssueNumber(val value: Int)

@JvmInline
value class IssueLabel(val value: String)

data class IssueSnapshot(
    val number: IssueNumber,
    val title: String,
    val body: String,
    val isOpen: Boolean,
    val labels: Set<IssueLabel>,
)

enum class WorkflowState(val label: IssueLabel) {
    READY(IssueLabel("ai:ready")),
    IMPLEMENTING(IssueLabel("ai:implementing")),
    REVIEW(IssueLabel("ai:review")),
    BLOCKED(IssueLabel("ai:blocked")),
    FAILED(IssueLabel("ai:failed")),
    DONE(IssueLabel("ai:done")),
}

fun IssueSnapshot.hasLabels(vararg expectedLabels: WorkflowState): Boolean {
    val all = WorkflowState.entries
        .map { it.label }
        .toSet()

    val expected = expectedLabels
        .map { it.label }
        .toSet()

    return labels.intersect(all) == expected
}

fun WorkflowState.canTransitionTo(to: WorkflowState): Boolean = when (this) {
    READY -> to == IMPLEMENTING
    IMPLEMENTING -> to in setOf(REVIEW, BLOCKED, FAILED)
    REVIEW -> to == DONE
    BLOCKED, FAILED -> to == READY
    DONE -> false
}
