[![GitHub Licence](https://img.shields.io/github/license/karakum-team/karakum)](https://github.com/karakum-team/karakum/blob/master/LICENSE)
[![GitHub Workflow Status (with event)](https://img.shields.io/github/actions/workflow/status/karakum-team/karakum/ci.yml)](https://github.com/karakum-team/karakum/actions/workflows/ci.yml)
[![npm](https://img.shields.io/npm/v/karakum)](https://www.npmjs.com/package/karakum)
[![Maven Central](https://img.shields.io/maven-central/v/io.github.sgrishchenko/karakum)](https://central.sonatype.com/artifact/io.github.sgrishchenko/karakum)
[![Gradle Plugin Portal](https://img.shields.io/gradle-plugin-portal/v/io.github.sgrishchenko.karakum)](https://plugins.gradle.org/plugin/io.github.sgrishchenko.karakum)


# Karakum

Generates Kotlin declarations from TypeScript declaration files.

## Installation

Command line tool and JS API:

```shell
npm install karakum typescript -D
```

Gradle plugin for Kotlin Gradle projects:

```kotlin
plugins {
    id("io.github.sgrishchenko.karakum") version "1.0.0-alpha.138"
}
```

## Guides

* [Basic usage](https://github.com/karakum-team/karakum/blob/master/docs/guides/Basic_usage.md)

## Development

Development builds use **JDK 21** and the Gradle wrapper.

### Updating functional test expectations

When a change intentionally affects generated Kotlin declarations, regenerate the functional test expectations from the repository root:

```shell
./gradlew :karakum:allTests -PfunctionalTestUpdate=true
```

This writes the generated expectations to `karakum/src/jsTest/generated` instead of comparing them with the current output. Review the changes, including any obsolete files that may need to be removed, then run the tests normally to verify the expectations:

```shell
./gradlew :karakum:allTests
```

Include the reviewed generated changes with your generation change.
