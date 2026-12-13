# Local Puller

The Local Puller automates implementation of GitHub issues.

Run it with a YAML configuration file containing `repository` and `baseBranch`,
and a GitHub credential with repository access and write permission. For example,
to use the active GitHub CLI account:

```shell
GITHUB_TOKEN="$(gh auth token)" \
  ./gradlew -p tools/local-puller run --args="src/test/resources/karakum.yaml"
```

Gradle resolves the configuration path from the Local Puller build directory.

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
