package io.github.sgrishchenko.karakum.localpuller

import java.nio.file.Files
import java.nio.file.Path
import org.snakeyaml.engine.v2.api.Load
import org.snakeyaml.engine.v2.api.LoadSettings

private val ownerPattern = Regex("[A-Za-z0-9](?:[A-Za-z0-9-]{0,37}[A-Za-z0-9])?")
private val repositoryPattern = Regex("[A-Za-z0-9_.-]{1,100}")

data class Configuration(val repository: String, val baseBranch: String)

fun loadConfig(path: Path): Configuration {
    val yaml = Load(LoadSettings.builder().build())
    val values = Files.newBufferedReader(path).use { yaml.loadFromReader(it) }

    require(values is Map<*, *>) { "Configuration must be a YAML mapping" }

    val repository = requiredString(values, "repository")
    val baseBranch = requiredString(values, "baseBranch")
    val parts = repository.split('/')

    require(parts.size == 2) { "repository must be in owner/repository format" }
    require(parts[0].matches(ownerPattern)) { "invalid repository owner" }
    require(!parts[0].contains("--")) { "repository owner must not contain consecutive hyphens" }
    require(parts[1].matches(repositoryPattern)) { "invalid repository name" }
    require(parts[1] != ".") { "repository name must not be ." }
    require(parts[1] != "..") { "repository name must not be .." }

    return Configuration(repository, baseBranch)
}

private fun requiredString(values: Map<*, *>, name: String): String {
    val value = values[name]

    require(value is String) { "$name must be a string" }
    require(value.isNotBlank()) { "$name must not be blank" }

    return value
}
