package io.github.sgrishchenko.karakum.localpuller

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AuthorizationTest {
    private val issue = IssueSnapshot(
        number = IssueNumber(42),
        title = "Title",
        body = "Body",
        isOpen = true,
        labels = setOf(WorkflowState.READY.label, IssueLabel("bug")),
    )

    @Test
    fun `open issue with ready as its only workflow label is authorized`() {
        assertTrue(isAuthorized(issue))
        assertTrue(isAuthorized(issue.copy(body = "Edited before claim")))
    }

    @Test
    fun `closed missing or conflicting workflow labels are not authorized`() {
        assertFalse(isAuthorized(issue.copy(isOpen = false)))
        assertFalse(isAuthorized(issue.copy(labels = setOf(IssueLabel("bug")))))
        assertFalse(isAuthorized(issue.copy(labels = setOf(WorkflowState.FAILED.label))))
        assertFalse(isAuthorized(issue.copy(labels = setOf(WorkflowState.READY.label, WorkflowState.FAILED.label))))
    }

    @Test
    fun `publication comparison checks task identity and content only`() {
        val current = issue.copy(labels = setOf(WorkflowState.IMPLEMENTING.label))

        assertTrue(hasSameTaskContent(issue, current))
        assertFalse(hasSameTaskContent(issue, current.copy(number = IssueNumber(43))))
        assertFalse(hasSameTaskContent(issue, current.copy(title = "Changed")))
        assertFalse(hasSameTaskContent(issue, current.copy(body = "Changed")))
    }
}
