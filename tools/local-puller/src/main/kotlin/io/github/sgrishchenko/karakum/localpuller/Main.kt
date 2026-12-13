package io.github.sgrishchenko.karakum.localpuller

import java.nio.file.Path
import kotlin.system.exitProcess
import org.slf4j.LoggerFactory

private val logger = LoggerFactory.getLogger("LocalPuller")

private enum class Outcome {
    COMPLETED,
    INVALID_ARGUMENTS,
    INVALID_CONFIGURATION,
    GITHUB_FAILURE,
    LOCK_UNAVAILABLE,
    LOCK_FAILURE,
}

fun main(args: Array<String>) {
    if (args.size != 1) {
        logger.atError()
            .addKeyValue("outcome", Outcome.INVALID_ARGUMENTS.name)
            .log("Usage: local-puller <config.yaml>")

        exitProcess(1)
    }

    val config = try {
        loadConfig(Path.of(args[0]))
    } catch (exception: Exception) {
        logger.atError()
            .addKeyValue("outcome", Outcome.INVALID_CONFIGURATION.name)
            .log("Could not load configuration")

        exitProcess(1)
    }

    val lock = try {
        InvocationLock.tryAcquire()
    } catch (exception: Exception) {
        logger.atError()
            .addKeyValue("outcome", Outcome.LOCK_FAILURE.name)
            .log("Could not acquire invocation lock")

        exitProcess(1)
    }

    if (lock == null) {
        logger.atInfo()
            .addKeyValue("outcome", Outcome.LOCK_UNAVAILABLE.name)
            .log("Another Local Puller invocation holds the lock")

        return
    }

    lock.use {
        runInvocation(config)
    }
}

private fun runInvocation(config: Configuration) {
    val selected = try {
        val token = System.getenv("GITHUB_TOKEN")
        require(!token.isNullOrBlank()) { "GITHUB_TOKEN is required" }

        GitHubClient(config.repository, token).findReadyIssue()
    } catch (exception: Exception) {
        logger.atError()
            .addKeyValue("outcome", Outcome.GITHUB_FAILURE.name)
            .log("Could not read GitHub issues or verify repository permissions")

        exitProcess(1)
    }

    logger.atInfo()
        .addKeyValue("repository", config.repository)
        .addKeyValue("selectedIssue", selected?.number?.value ?: "none")
        .addKeyValue("outcome", Outcome.COMPLETED.name)
        .log("Local Puller invocation completed")
}
