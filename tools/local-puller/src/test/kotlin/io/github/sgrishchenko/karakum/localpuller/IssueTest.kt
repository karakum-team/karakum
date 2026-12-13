package io.github.sgrishchenko.karakum.localpuller

import io.github.sgrishchenko.karakum.localpuller.WorkflowState.*
import kotlin.test.Test
import kotlin.test.assertEquals

class IssueTest {
    @Test
    fun `only documented workflow transitions are allowed`() {
        val allowed = setOf(
            READY to IMPLEMENTING,
            IMPLEMENTING to REVIEW,
            IMPLEMENTING to BLOCKED,
            IMPLEMENTING to FAILED,
            REVIEW to DONE,
            BLOCKED to READY,
            FAILED to READY,
        )

        for (from in WorkflowState.entries) {
            for (to in WorkflowState.entries) {
                assertEquals(from to to in allowed, from.canTransitionTo(to), "$from -> $to")
            }
        }
    }
}
