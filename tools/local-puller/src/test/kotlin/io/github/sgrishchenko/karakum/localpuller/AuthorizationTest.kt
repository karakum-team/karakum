package io.github.sgrishchenko.karakum.localpuller

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AuthorizationTest {
    private val issue = IssueSnapshot(
        number = 42,
        title = "Title",
        body = "Body",
        isOpen = true,
        labels = setOf("ai:ready", "bug"),
    )

    @Test
    fun `open issue with ready as its only workflow label is authorized`() {
        assertTrue(isAuthorized(issue))
        assertTrue(isAuthorized(issue.copy(body = "Edited before claim")))
    }

    @Test
    fun `closed missing or conflicting workflow labels are not authorized`() {
        assertFalse(isAuthorized(issue.copy(isOpen = false)))
        assertFalse(isAuthorized(issue.copy(labels = setOf("bug"))))
        assertFalse(isAuthorized(issue.copy(labels = setOf("ai:failed"))))
        assertFalse(isAuthorized(issue.copy(labels = setOf("ai:ready", "ai:failed"))))
    }

    @Test
    fun `publication comparison checks task identity and content only`() {
        val current = issue.copy(labels = setOf("ai:implementing"))

        assertTrue(hasSameTaskContent(issue, current))
        assertFalse(hasSameTaskContent(issue, current.copy(number = 43)))
        assertFalse(hasSameTaskContent(issue, current.copy(title = "Changed")))
        assertFalse(hasSameTaskContent(issue, current.copy(body = "Changed")))
    }
}
