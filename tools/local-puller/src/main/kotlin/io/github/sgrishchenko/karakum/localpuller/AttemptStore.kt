package io.github.sgrishchenko.karakum.localpuller

import java.io.DataInputStream
import java.io.DataOutputStream
import java.nio.channels.Channels
import java.nio.channels.FileChannel
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption.CREATE_NEW
import java.nio.file.StandardOpenOption.WRITE
import java.util.UUID

private const val RECORD_VERSION = 2
private const val MAX_LABELS = 1000

data class AttemptRecord(
    val id: UUID,
    val repository: String,
    val snapshot: IssueSnapshot,
)

/** The directory must be persistent and writable only by trusted host principals. */
class AttemptStore(private val directory: Path) {
    fun listIds(): List<UUID> {
        if (!Files.exists(directory)) return emptyList()

        return Files.list(directory).use { paths ->
            paths.map { it.fileName.toString() }
                .filter { it.endsWith(".attempt") }
                .map { UUID.fromString(it.removeSuffix(".attempt")) }
                .sorted()
                .toList()
        }
    }

    fun create(repository: String, snapshot: IssueSnapshot): AttemptRecord {
        require(repository.isNotBlank())
        require(snapshot.number.value > 0)
        require(snapshot.isOpen && snapshot.hasLabels(WorkflowState.IMPLEMENTING))

        val record = AttemptRecord(UUID.randomUUID(), repository, snapshot)
        Files.createDirectories(directory)

        FileChannel.open(path(record.id), CREATE_NEW, WRITE).use { channel ->
            val output = DataOutputStream(Channels.newOutputStream(channel))
            output.writeInt(RECORD_VERSION)
            output.writeUTF(record.repository)
            output.writeInt(snapshot.number.value)
            output.writeUTF(snapshot.title)
            output.writeUTF(snapshot.body)
            output.writeBoolean(snapshot.isOpen)
            require(snapshot.labels.size <= MAX_LABELS)
            output.writeInt(snapshot.labels.size)
            snapshot.labels.sortedBy { it.value }.forEach { output.writeUTF(it.value) }
            output.flush()
            channel.force(true)
        }

        return record
    }

    fun read(id: UUID): AttemptRecord = DataInputStream(Files.newInputStream(path(id))).use { input ->
        require(input.readInt() == RECORD_VERSION) { "Unsupported attempt record version" }
        val repository = input.readUTF()
        val number = input.readInt()
        val title = input.readUTF()
        val body = input.readUTF()
        val isOpen = input.readBoolean()
        val labelCount = input.readInt()
        require(labelCount in 0..MAX_LABELS) { "Invalid label count" }
        val labels = (0 until labelCount).map { IssueLabel(input.readUTF()) }.toSet()
        require(labels.size == labelCount && input.read() == -1) { "Invalid attempt record" }
        require(repository.isNotBlank() && number > 0 && isOpen) { "Invalid attempt record" }
        val snapshot = IssueSnapshot(IssueNumber(number), title, body, isOpen, labels)
        require(snapshot.hasLabels(WorkflowState.IMPLEMENTING)) { "Invalid attempt state" }

        AttemptRecord(id, repository, snapshot)
    }

    private fun path(id: UUID): Path = directory.resolve("$id.attempt")
}
