package io.github.sgrishchenko.karakum.localpuller

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import io.mockk.verifyOrder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class ClaimServiceTest {
    private val selected = IssueSnapshot(
        number = IssueNumber(42),
        title = "Title",
        body = "Body",
        isOpen = true,
        labels = setOf(WorkflowState.READY.label, IssueLabel("bug")),
    )
    private val afterAdd = selected.copy(labels = setOf(WorkflowState.READY.label, WorkflowState.IMPLEMENTING.label, IssueLabel("bug")))
    private val confirmed = selected.copy(labels = setOf(WorkflowState.IMPLEMENTING.label, IssueLabel("bug")))
    
    private val client = mockk<ClaimClient>(relaxUnitFun = true)
    private val service = ClaimService(client)

    @Test
    fun `successful claim preserves other labels`() {
        every { client.findReadyIssue() } returns selected
        every { client.readIssue(selected.number) } returnsMany listOf(afterAdd, confirmed)

        assertEquals(confirmed, service.claimNextIssue())
        verifyOrder {
            client.findReadyIssue()
            client.addLabel(selected.number, WorkflowState.IMPLEMENTING)
            client.readIssue(selected.number)
            client.removeLabel(selected.number, WorkflowState.READY)
            client.readIssue(selected.number)
        }
    }

    @Test
    fun `no selected issue is not written`() {
        every { client.findReadyIssue() } returns null

        assertNull(service.claimNextIssue())
        verify(exactly = 0) { client.addLabel(any(), any()) }
    }

    @Test
    fun `partial add is not confirmed`() {
        every { client.findReadyIssue() } returns selected
        every { client.readIssue(selected.number) } returns selected

        assertNull(service.claimNextIssue())
        verify(exactly = 0) { client.removeLabel(any(), any()) }
    }

    @Test
    fun `partial removal is not confirmed`() {
        every { client.findReadyIssue() } returns selected
        every { client.readIssue(selected.number) } returns afterAdd

        assertNull(service.claimNextIssue())
    }

    @Test
    fun `edit during claim prevents ready label removal`() {
        every { client.findReadyIssue() } returns selected
        every { client.readIssue(selected.number) } returns afterAdd.copy(body = "Changed")

        assertNull(service.claimNextIssue())
        verify(exactly = 0) { client.removeLabel(any(), any()) }
    }

    @Test
    fun `read failure does not confirm a claim`() {
        every { client.findReadyIssue() } returns selected
        every { client.readIssue(selected.number) } throws IllegalStateException("Read failed")

        assertFailsWith<IllegalStateException> { service.claimNextIssue() }
        verify(exactly = 0) { client.removeLabel(any(), any()) }
    }
}
