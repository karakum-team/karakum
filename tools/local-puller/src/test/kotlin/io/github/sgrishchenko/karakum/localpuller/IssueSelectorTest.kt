package io.github.sgrishchenko.karakum.localpuller

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class IssueSelectorTest {
    private val ready = IssueSnapshot(
        number = IssueNumber(42),
        title = "Title",
        body = "Body",
        isOpen = true,
        labels = setOf(WorkflowState.READY.label, IssueLabel("bug")),
    )

    @Test
    fun `selects the lowest numbered authorized issue from unordered input`() {
        val issues = listOf(
            ready.copy(number = IssueNumber(50)),
            ready.copy(number = IssueNumber(1), isOpen = false),
            ready.copy(number = IssueNumber(2), labels = setOf(WorkflowState.READY.label, WorkflowState.FAILED.label)),
            ready,
        )

        assertEquals(ready, selectIssue(issues))
    }

    @Test
    fun `returns no issue when none are authorized`() {
        val issues = listOf(
            ready.copy(isOpen = false),
            ready.copy(labels = setOf(IssueLabel("bug"))),
            ready.copy(labels = setOf(WorkflowState.READY.label, WorkflowState.IMPLEMENTING.label)),
        )

        assertNull(selectIssue(issues))
        assertNull(selectIssue(emptyList()))
    }
}
