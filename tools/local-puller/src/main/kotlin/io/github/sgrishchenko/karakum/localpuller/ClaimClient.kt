package io.github.sgrishchenko.karakum.localpuller

import org.kohsuke.github.GHIssue
import org.kohsuke.github.GHIssueState
import org.kohsuke.github.GitHubBuilder

interface ClaimClient {
    fun findReadyIssue(): IssueSnapshot?
    fun readIssue(number: IssueNumber): IssueSnapshot
    fun addLabel(number: IssueNumber, label: WorkflowState)
    fun removeLabel(number: IssueNumber, label: WorkflowState)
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
            .joinToString(" ") { """-label:"${it.label.value}"""" }
        val readyLabel = WorkflowState.READY.label.value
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

    override fun readIssue(number: IssueNumber): IssueSnapshot {
        val issue = repository.getIssue(number.value)

        check(!issue.isPullRequest) { "Issue is a pull request" }

        return issue.toSnapshot()
    }

    override fun addLabel(number: IssueNumber, label: WorkflowState) {
        repository.getIssue(number.value).addLabels(label.label.value)
    }

    override fun removeLabel(number: IssueNumber, label: WorkflowState) {
        repository.getIssue(number.value).removeLabel(label.label.value)
    }

    private fun GHIssue.toSnapshot(): IssueSnapshot =
        IssueSnapshot(
            number = IssueNumber(value = number),
            title = title,
            body = body ?: "",
            isOpen = state == GHIssueState.OPEN,
            labels = labels.map { IssueLabel(value = it.name) }.toSet(),
        )
}
