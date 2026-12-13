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

## Invocation lock

All invocations must share the same host and `/tmp` namespace. The Puller holds
an exclusive lock on `/tmp/karakum-local-puller.lock` during GitHub access and
exits without accessing GitHub if another invocation holds it. Do not remove or
replace this file while the Puller is running. The deployment account must be
able to open the file for writing; an inaccessible lock fails the invocation.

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
