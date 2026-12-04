package raven.compose.ui.test

import kotlinx.cinterop.UByteVar
import kotlinx.cinterop.allocArray
import kotlinx.cinterop.get
import kotlinx.cinterop.memScoped
import platform.posix.fclose
import platform.posix.fopen
import platform.posix.fread
import platform.posix.remove
import raven.compose.foundation.Button
import raven.compose.foundation.Text
import raven.compose.foundation.layout.Column
import raven.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** renderPreview. Where the machine has no Vulkan driver, the tests that need one return early. */
class PreviewTest {
    private val folder = "build/test-previews"

    @Test
    fun writesAPngOfTheWindowsSize() {
        val path = "$folder/notes.png"
        remove(path)
        val written = renderPreview(path, width = 420.dp, height = 260.dp) { Notes() }
        if (!written) return assertEquals(null, pngSize(path), "nothing written without Vulkan")
        assertEquals(420 to 260, pngSize(path))
    }

    @Test
    fun drawsAtTheScaleInTheDarkTheme() {
        val path = "$folder/nested/notes-dark@2x.png"
        remove(path)
        if (!renderPreview(path, width = 420.dp, height = 260.dp, scale = 2f, darkTheme = true) { Notes() }) return
        assertEquals(840 to 520, pngSize(path))
    }

    @Test
    fun failsWhereTheFileCantBeWritten() {
        // A probe first, so a machine without Vulkan skips rather than failing for the wrong reason.
        if (!renderPreview("$folder/probe.png", width = 40.dp, height = 40.dp) { Text("probe") }) return
        val failure = assertFailsWith<AssertionError> { renderPreview("/dev/null/notes.png", width = 40.dp, height = 40.dp) { Text("x") } }
        assertTrue(failure.message.orEmpty().startsWith("renderPreview couldn't write /dev/null/notes.png"), failure.message)
    }

    @Test
    fun skipsWhereTheBackendCantCapture() {
        val path = "$folder/null-backend.png"
        remove(path)
        assertFalse(renderPreview(path, 40.dp, 40.dp, scale = 1f, darkTheme = false, vulkan = false) { Text("x") })
        assertEquals(null, pngSize(path))
    }

    @Test
    fun failsWhenTheContentThrows() {
        if (!renderPreview("$folder/probe.png", width = 40.dp, height = 40.dp) { Text("probe") }) return
        assertFailsWith<IllegalStateException> { renderPreview("$folder/broken.png") { error("broken") } }
    }

    @Test
    fun aTestRunsAfterAPreview() {
        renderPreview("$folder/before-test.png", width = 40.dp, height = 40.dp) { Text("probe") }
        runRavenTest {
            setContent { Text("Hello") }
            onNodeWithText("Hello").assertExists()
        }
    }
}

@androidx.compose.runtime.Composable
private fun Notes() {
    Column {
        Text("Buy milk")
        Text("Call the plumber")
        Button(onClick = {}) { Text("Add") }
    }
}

/** A PNG's width and height from its header, or null when there's no file. */
private fun pngSize(path: String): Pair<Int, Int>? {
    val file = fopen(path, "rb") ?: return null
    try {
        return memScoped {
            val header = allocArray<UByteVar>(24)
            if (fread(header, 1u, 24u, file).toInt() != 24) return@memScoped null
            fun int(at: Int) = (0..3).fold(0) { acc, i -> (acc shl 8) or header[at + i].toInt() }
            int(16) to int(20)
        }
    } finally {
        fclose(file)
    }
}
