package io.github.sgrishchenko.karakum.localpuller

import org.kohsuke.github.GHIssueState
import org.kohsuke.github.GitHubBuilder

fun readIssue(repositoryName: String, token: String): IssueSnapshot? {
    val github = GitHubBuilder()
        .withOAuthToken(token)
        .build()
    val repository = github.getRepository(repositoryName)
    val permission = repository.getPermission(github.myself.login)

    check(permission.name in setOf("ADMIN", "MAINTAIN", "WRITE")) {
        "Repository write permission is required"
    }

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

    val snapshot = IssueSnapshot(
        number = issue.number,
        title = issue.title,
        body = issue.body ?: "",
        isOpen = issue.state == GHIssueState.OPEN,
        labels = issue.labels.map { it.name }.toSet(),
    )

    check(isAuthorized(snapshot)) { "Search result is no longer eligible" }

    return snapshot
}
