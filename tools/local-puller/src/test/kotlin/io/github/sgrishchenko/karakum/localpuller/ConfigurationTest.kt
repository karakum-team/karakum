package io.github.sgrishchenko.karakum.localpuller

import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ConfigurationTest {
    @Test
    fun `loads valid configuration`() {
        val expected = Configuration("example/project.name", "main")
        val actual = load(
            """
            repository: example/project.name
            baseBranch: main
            """.trimIndent()
        )

        assertEquals(expected, actual)
    }

    @Test
    fun `rejects missing blank or non-string required values`() {
        listOf(
            "{}",
            """
            repository: example/project
            baseBranch: '  '
            """.trimIndent(),
            """
            repository: 123
            baseBranch: main
            """.trimIndent(),
            "[]",
        ).forEach { yaml ->
            assertFailsWith<IllegalArgumentException>(yaml) {
                load(yaml)
            }
        }
    }

    @Test
    fun `rejects malformed repository identifiers`() {
        listOf(
            "project",
            "/project",
            "owner/",
            "owner/repo/extra",
            "owner/..",
            "owner/repo name",
            "-owner/repo",
        ).forEach { repository ->
            assertFailsWith<IllegalArgumentException>(repository) {
                load(
                    """
                    repository: $repository
                    baseBranch: main
                    """.trimIndent()
                )
            }
        }
    }
}

private fun load(yaml: String): Configuration {
    val path = Files.createTempFile("local-puller-config", ".yaml")

    try {
        Files.writeString(path, yaml)
        return loadConfig(path)
    } finally {
        Files.deleteIfExists(path)
    }
}
