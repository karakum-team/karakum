package io.github.sgrishchenko.karakum.localpuller

fun isAuthorized(issue: IssueSnapshot): Boolean =
    issue.isOpen && issue.hasLabels(WorkflowState.READY)

/** Compares task content captured at claim with a fresh GitHub read. */
fun hasSameTaskContent(claimed: IssueSnapshot, current: IssueSnapshot): Boolean =
    claimed.number == current.number &&
        claimed.title == current.title &&
        claimed.body == current.body
