package io.github.sgrishchenko.karakum.localpuller

import io.github.sgrishchenko.karakum.localpuller.WorkflowState.*

data class IssueSnapshot(
    val number: Int,
    val title: String,
    val body: String,
    val isOpen: Boolean,
    val labels: Set<String>,
)

enum class WorkflowState(val label: String) {
    READY("ai:ready"),
    IMPLEMENTING("ai:implementing"),
    REVIEW("ai:review"),
    BLOCKED("ai:blocked"),
    FAILED("ai:failed"),
    DONE("ai:done"),
}

fun WorkflowState.canTransitionTo(to: WorkflowState): Boolean = when (this) {
    READY -> to == IMPLEMENTING
    IMPLEMENTING -> to in setOf(REVIEW, BLOCKED, FAILED)
    REVIEW -> to == DONE
    BLOCKED, FAILED -> to == READY
    DONE -> false
}
