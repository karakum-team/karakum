package io.github.sgrishchenko.karakum.localpuller

import org.kohsuke.github.GHIssue
import org.kohsuke.github.GHIssueState
import org.kohsuke.github.GitHubBuilder

interface ClaimClient {
    fun findReadyIssue(): IssueSnapshot?
    fun readIssue(number: Int): IssueSnapshot
    fun addLabel(number: Int, label: WorkflowState)
    fun removeLabel(number: Int, label: WorkflowState)
}

class GitHubClient(private val repositoryName: String, token: String) : ClaimClient {
    private val github = GitHubBuilder()
        .withOAuthToken(token)
        .build()
    
    private val repository = github.getRepository(repositoryName)

    init {
        val permission = repository.getPermission(github.myself.login)

        check(permission.name in setOf("ADMIN", "MAINTAIN", "WRITE")) {
            "Repository write permission is required"
        }
    }

    override fun findReadyIssue(): IssueSnapshot? {
        val excludedLabels = WorkflowState.entries
            .filter { it != WorkflowState.READY }
            .joinToString(" ") { """-label:"${it.label}"""" }
        val readyLabel = WorkflowState.READY.label
        val query = """repo:$repositoryName is:issue is:open label:"$readyLabel" $excludedLabels sort:created-asc"""
        val result = github.searchIssues()
            .q(query)
            .list()
            .withPageSize(1)
            .firstOrNull() ?: return null
        val issue = repository.getIssue(result.number)

        check(!issue.isPullRequest) { "Search returned a pull request" }

        val snapshot = issue.toSnapshot()

        check(isAuthorized(snapshot)) { "Search result is no longer eligible" }

        return snapshot
    }

    override fun readIssue(number: Int): IssueSnapshot {
        val issue = repository.getIssue(number)

        check(!issue.isPullRequest) { "Issue is a pull request" }

        return issue.toSnapshot()
    }

    override fun addLabel(number: Int, label: WorkflowState) {
        repository.getIssue(number).addLabels(label.label)
    }

    override fun removeLabel(number: Int, label: WorkflowState) {
        repository.getIssue(number).removeLabel(label.label)
    }

    private fun GHIssue.toSnapshot(): IssueSnapshot =
        IssueSnapshot(
            number = number,
            title = title,
            body = body ?: "",
            isOpen = state == GHIssueState.OPEN,
            labels = labels.map { it.name }.toSet(),
        )
}
