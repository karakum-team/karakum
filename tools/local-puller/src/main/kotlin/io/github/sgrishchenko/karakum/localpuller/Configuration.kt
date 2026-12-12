package io.github.sgrishchenko.karakum.localpuller

import java.nio.file.Files
import java.nio.file.Path
import org.snakeyaml.engine.v2.api.Load
import org.snakeyaml.engine.v2.api.LoadSettings

data class Configuration(val repository: String, val baseBranch: String)

fun loadConfig(path: Path): Configuration {
    val yaml = Load(LoadSettings.builder().build())
    val values = Files.newBufferedReader(path).use { yaml.loadFromReader(it) as Map<*, *> }
    return Configuration(values["repository"] as String, values["baseBranch"] as String)
}
