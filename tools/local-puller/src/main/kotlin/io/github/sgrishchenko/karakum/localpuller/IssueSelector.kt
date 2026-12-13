package io.github.sgrishchenko.karakum.localpuller

fun selectIssue(issues: Iterable<IssueSnapshot>): IssueSnapshot? = issues
    .filter(::isAuthorized)
    .minByOrNull { it.number.value }
