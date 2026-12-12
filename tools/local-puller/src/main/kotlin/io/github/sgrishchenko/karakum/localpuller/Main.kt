package io.github.sgrishchenko.karakum.localpuller

import java.nio.file.Path

fun main(args: Array<String>) {
    require(args.size == 1) { "Usage: local-puller <config.yaml>" }
    val config = loadConfig(Path.of(args[0]))
    println("Local Puller starting for ${config.repository} on ${config.baseBranch}")
}
