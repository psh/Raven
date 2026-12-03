package raven.compose.vulkan

import androidx.compose.runtime.remember
import kotlinx.cinterop.StableRef
import kotlinx.cinterop.refTo
import raven.cinterop.Rtexture_update
import raven.compose.foundation.Viewport
import raven.compose.foundation.layout.size
import raven.compose.ui.Modifier
import raven.compose.ui.RavenHost
import raven.compose.ui.Window
import raven.compose.ui.graphics.ImageBitmap
import raven.compose.ui.unit.dp
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** The queue lock of `application(vulkan = ...)` and `ImageBitmap.invalidate`, headless. */
class QueueLockTest {
    @AfterTest
    fun release() = QueueLocks.release()

    @Test
    fun withQueueLockThrowsOutsideTheModulesApplication() {
        QueueLocks.release()
        val error = assertFailsWith<IllegalStateException> { RavenVulkan.withQueueLock { } }
        assertTrue("application(vulkan" in (error.message ?: ""), error.message)
    }

    @Test
    fun withRavensDeviceItRunsItsBlockUnderTheModulesMutex() {
        QueueLocks.install(VulkanSetup.Raven)
        assertEquals(42, RavenVulkan.withQueueLock { 42 })
        // Released after the block, even when it throws: taken again at once.
        assertFailsWith<IllegalArgumentException> { RavenVulkan.withQueueLock { throw IllegalArgumentException("in the block") } }
        assertEquals("again", RavenVulkan.withQueueLock { "again" })
        QueueLocks.release()
        assertFailsWith<IllegalStateException> { RavenVulkan.withQueueLock { } }
    }

    @Test
    fun withTheAppsDeviceItCallsTheAppsLock() {
        val calls = mutableListOf<String>()
        // (the handles are never given to Raven here: only the lock is installed)
        val handle = StableRef.create(Any())
        try {
            val pointer = handle.asCPointer()
            QueueLocks.install(VulkanSetup.External(pointer, pointer, pointer, pointer, 0u, { calls += "lock" }, { calls += "unlock" }))
            RavenVulkan.withQueueLock { calls += "block" }
            assertEquals(listOf("lock", "block", "unlock"), calls)
            QueueLocks.install(VulkanSetup.External(pointer, pointer, pointer, pointer, 0u))
            assertEquals("no lock given", RavenVulkan.withQueueLock { "no lock given" })
        } finally {
            handle.dispose()
        }
    }

    @Test
    fun invalidateReadsTheImageAgainForItsViewers() {
        val host = RavenHost(headless = true, animationTimeStep = 1.0 / 60, followSystemAccessibility = false)
        var bitmap: ImageBitmap? = null
        try {
            host.start {
                Window(onCloseRequest = {}, title = "invalidate") {
                    val image = remember { ImageBitmap(2, 2, ByteArray(16)) }
                    bitmap = image
                    Viewport(image, Modifier.size(40.dp))
                }
            }
            repeat(3) { host.frame() }
            val image = bitmap!!
            // The texture changed behind the bitmap's back, as a GPU render or a new image view does.
            Rtexture_update(image.texture, UByteArray(4 * 4 * 4).refTo(0), 4, 4)
            assertEquals(2, image.width)
            image.invalidate()
            assertEquals(4, image.width, "the size read again")
            assertEquals(4, image.height)
            assertTrue(host.frame(), "its viewer drawn again")
        } finally {
            host.close()
        }
        host.error?.let { throw it }
    }
}
