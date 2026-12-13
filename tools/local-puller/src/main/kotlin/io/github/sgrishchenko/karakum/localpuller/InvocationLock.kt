package io.github.sgrishchenko.karakum.localpuller

import java.nio.channels.FileChannel
import java.nio.channels.FileLock
import java.nio.channels.OverlappingFileLockException
import java.nio.file.LinkOption
import java.nio.file.Path
import java.nio.file.StandardOpenOption

private val lockPath = Path.of("/tmp/karakum-local-puller.lock")

class InvocationLock private constructor(
    private val channel: FileChannel,
    private val lock: FileLock,
) : AutoCloseable {
    override fun close() {
        try {
            lock.release()
        } finally {
            channel.close()
        }
    }

    companion object {
        fun tryAcquire(path: Path = lockPath): InvocationLock? {
            val channel = FileChannel.open(
                path,
                StandardOpenOption.CREATE,
                StandardOpenOption.WRITE,
                LinkOption.NOFOLLOW_LINKS,
            )

            try {
                val lock = try {
                    channel.tryLock()
                } catch (exception: OverlappingFileLockException) {
                    null
                }

                if (lock == null) {
                    channel.close()
                    return null
                }

                return InvocationLock(channel, lock)
            } catch (exception: Exception) {
                channel.close()
                throw exception
            }
        }
    }
}
