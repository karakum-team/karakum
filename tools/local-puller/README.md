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

## Codex authentication setup

Authenticate Docker Sandboxes on the host before creating a Codex sandbox:

```shell
sbx secret set openai --oauth
```

This stores a global OAuth credential for Docker Sandboxes, not just for the Puller.
