package io.github.sgrishchenko.karakum.localpuller

import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertNotEquals

class AttemptStoreTest {
    @Test
    fun `a fresh store reads the exact claimed snapshot`() {
        val directory = Files.createTempDirectory("attempt-store-test")
        val store = AttemptStore(directory)
        val snapshot = IssueSnapshot(
            number = IssueNumber(42),
            title = "Title with spaces",
            body = """
                First line
                Second line ☃ 😀
            """.trimIndent() + '\u0000',
            isOpen = true,
            labels = setOf(WorkflowState.IMPLEMENTING.label, IssueLabel("bug")),
        )
        val first = store.create(repository = "owner/repo", snapshot = snapshot)
        val second = store.create(repository = "owner/repo", snapshot = snapshot)

        assertNotEquals(first.id, second.id)
        assertEquals(setOf(first.id, second.id), AttemptStore(directory).listIds().toSet())
        assertEquals(first, AttemptStore(directory).read(first.id))
        assertEquals(second, AttemptStore(directory).read(second.id))
    }

    @Test
    fun `incomplete records and unconfirmed claims fail closed`() {
        val directory = Files.createTempDirectory("attempt-store-test")
        val store = AttemptStore(directory)
        val snapshot = IssueSnapshot(
            number = IssueNumber(1),
            title = "Title",
            body = "Body",
            isOpen = true,
            labels = setOf(WorkflowState.IMPLEMENTING.label),
        )
        val record = store.create(repository = "owner/repo", snapshot = snapshot)
        Files.write(directory.resolve("${record.id}.attempt"), byteArrayOf(0))

        assertFails { AttemptStore(directory).read(record.id) }
        assertFails { store.create("owner/repo", snapshot.copy(labels = setOf(WorkflowState.READY.label))) }
    }
}
