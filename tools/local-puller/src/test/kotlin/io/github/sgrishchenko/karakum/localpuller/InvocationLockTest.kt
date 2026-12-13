package io.github.sgrishchenko.karakum.localpuller

import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class InvocationLockTest {
    @Test
    fun `only one invocation holds the lock and it can be reacquired after release`() {
        val path = Files.createTempFile("local-puller-lock", ".lock")

        try {
            val first = assertNotNull(InvocationLock.tryAcquire(path))

            first.use {
                assertNull(InvocationLock.tryAcquire(path))
            }

            assertNotNull(InvocationLock.tryAcquire(path)).close()
        } finally {
            Files.deleteIfExists(path)
        }
    }
}
