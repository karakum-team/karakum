# Local Puller

The Local Puller automates implementation of GitHub issues.

Run it with an explicit YAML configuration file containing `repository` and
`baseBranch`, for example:

```shell
./gradlew -p tools/local-puller run --args="src/test/resources/config.yaml"
```

The path is resolved from the Local Puller build directory when using Gradle.

## Prerequisites

Install [Docker Sandboxes (`sbx`)](https://docs.docker.com/ai/sandboxes/install/) on the host.

Initialize a global network policy before creating local sandboxes. For the most restrictive starting point:

```shell
sbx policy init deny-all
```

## Planned Codex authentication

The planned executor will support the current ChatGPT account and, as an explicitly selected alternative, a custom OpenAI API key supplied separately as a secret. API-key usage is billed separately from ChatGPT; no automatic fallback between modes is planned. Neither mode is implemented or validated by this CLI yet. See the [implementation steps](../../docs/automation/Local_puller_steps.md) for the required authentication and isolation checks.
