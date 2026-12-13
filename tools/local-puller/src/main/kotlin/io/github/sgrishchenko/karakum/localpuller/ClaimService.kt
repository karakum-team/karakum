package io.github.sgrishchenko.karakum.localpuller

class ClaimService(private val client: ClaimClient) {
    fun claimNextIssue(): IssueSnapshot? {
        val selected = client.findReadyIssue() ?: return null

        client.addLabel(selected.number, WorkflowState.IMPLEMENTING)

        val afterAdd = client.readIssue(selected.number)

        if (!matchesClaimState(selected, afterAdd, WorkflowState.READY, WorkflowState.IMPLEMENTING)) return null

        client.removeLabel(selected.number, WorkflowState.READY)

        val confirmed = client.readIssue(selected.number)

        return confirmed.takeIf { matchesClaimState(selected, it, WorkflowState.IMPLEMENTING) }
    }

    private fun matchesClaimState(selected: IssueSnapshot, current: IssueSnapshot, vararg expectedLabels: WorkflowState): Boolean =
        current.isOpen &&
            hasSameTaskContent(selected, current) &&
            current.hasLabels(*expectedLabels)
}
