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
