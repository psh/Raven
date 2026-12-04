package raven.compose.ui.test

import androidx.compose.runtime.Composable
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.convert
import kotlinx.cinterop.staticCFunction
import kotlinx.cinterop.toKString
import platform.posix.mkdir
import raven.cinterop.RError
import raven.cinterop.RSeverity
import raven.cinterop.R_ERROR_BACKEND
import raven.cinterop.R_SEVERITY_ERROR
import raven.cinterop.R_SEVERITY_FATAL
import raven.cinterop.R_TRUE
import raven.cinterop.Rerror_set_callback
import raven.cinterop.Rwindow_save_preview
import raven.compose.ui.RavenHost
import raven.compose.ui.Window
import raven.compose.ui.rememberWindowState
import raven.compose.ui.theme.RavenTheme
import raven.compose.ui.unit.Dp
import raven.compose.ui.unit.DpSize
import raven.compose.ui.unit.dp
import kotlin.test.assertEquals
import kotlin.test.fail

/**
 * Renders [content] in a window of [width] by [height] to a PNG at [path], with no window shown,
 * for looking at: the variants of a screen that the user compares, or a change's before and after.
 * Returns whether it wrote the file.
 *
 * It starts a Raven of its own on headless Vulkan, so it is called from a test, not inside
 * [runRavenTest]. [scale] is device pixels per UI pixel, drawn at that scale rather than resampled,
 * and [darkTheme] picks Raven's dark or light look. The folders [path] is in are made as needed.
 *
 * Without a usable Vulkan driver it writes nothing, prints why, and returns false: a
 * preview is not a check, so a machine that can't draw one doesn't fail the test. It fails as
 * [runRavenTest] does when the content throws or Raven reports an error, and when the file can't
 * be written.
 */
public fun renderPreview(
    path: String,
    width: Dp = 800.dp,
    height: Dp = 600.dp,
    scale: Float = 1f,
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
): Boolean = renderPreview(path, width, height, scale, darkTheme, vulkan = true, content)

/** [renderPreview], on the null backend unless [vulkan]: for testing the skip where it can't capture. */
internal fun renderPreview(
    path: String,
    width: Dp,
    height: Dp,
    scale: Float,
    darkTheme: Boolean,
    vulkan: Boolean,
    content: @Composable () -> Unit,
): Boolean {
    require(scale in 0.25f..4f) { "the scale must be from 0.25 to 4, not $scale" }
    previewErrors.clear()
    Rerror_set_callback(collectPreviewError)
    val host = RavenHost(headless = true, headlessVulkan = vulkan, uiScale = scale, animationTimeStep = 1.0 / 60, liveReload = false)
    try {
        val scope = RavenTestScope(host)
        try {
            scope.setApplicationContent {
                RavenTheme(dark = darkTheme) {
                    Window(
                        onCloseRequest = {},
                        title = "Preview",
                        state = rememberWindowState(size = DpSize(width, height)),
                        resizable = false,
                        content = content,
                    )
                }
            }
        } catch (e: IllegalStateException) {
            // Raven didn't start: no Vulkan driver it can use.
            if (host.windowRoots.isNotEmpty() || !e.message.orEmpty().startsWith("Raven failed to start")) throw e
            println("renderPreview: no preview at $path, since Raven can't start on headless Vulkan here (${e.message})")
            return false
        }
        host.error?.let { throw it }
        assertEquals(emptyList(), previewErrors.map { it.second }, "errors reported by Raven")
        makeFoldersFor(path)
        val written = Rwindow_save_preview(host.singleWindow(), path, scale) == R_TRUE
        if (!written) {
            val reasons = previewErrors.joinToString { it.second }
            // R_ERROR_BACKEND: the backend can't capture. Anything else (the file can't be written) fails.
            if (previewErrors.isEmpty() || previewErrors.any { it.first != R_ERROR_BACKEND }) fail("renderPreview couldn't write $path: $reasons")
            println("renderPreview: no preview at $path, since Raven can't capture the window here ($reasons)")
            previewErrors.clear()
        }
        host.close()
        host.error?.let { throw it }
        assertEquals(emptyList(), previewErrors.map { it.second }, "errors reported by Raven")
        return written
    } finally {
        host.close()
        Rerror_set_callback(null)
    }
}

/** Makes the folders the file at [path] is in, those that don't exist yet. */
private fun makeFoldersFor(path: String) {
    var at = path.indexOf('/', startIndex = 1)
    while (at > 0) {
        mkdir(path.substring(0, at), "755".toInt(8).convert())
        at = path.indexOf('/', startIndex = at + 1)
    }
}

private val previewErrors = mutableListOf<Pair<RError, String>>()

private val collectPreviewError = staticCFunction { code: RError, severity: RSeverity, detail: CPointer<ByteVar>? ->
    if (severity == R_SEVERITY_ERROR || severity == R_SEVERITY_FATAL) previewErrors += code to (detail?.toKString() ?: "?")
}
