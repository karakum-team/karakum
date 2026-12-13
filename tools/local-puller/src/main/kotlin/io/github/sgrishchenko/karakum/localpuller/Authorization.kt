package io.github.sgrishchenko.karakum.localpuller

fun isAuthorized(issue: IssueSnapshot): Boolean {
    val workflowLabels = WorkflowState.entries
        .map { it.label }
        .toSet()
    val issueWorkflowLabels = issue.labels.intersect(workflowLabels)

    return issue.isOpen && issueWorkflowLabels == setOf(WorkflowState.READY.label)
}

/** Compares task content captured at claim with a fresh GitHub read. */
fun hasSameTaskContent(claimed: IssueSnapshot, current: IssueSnapshot): Boolean =
    claimed.number == current.number &&
        claimed.title == current.title &&
        claimed.body == current.body
