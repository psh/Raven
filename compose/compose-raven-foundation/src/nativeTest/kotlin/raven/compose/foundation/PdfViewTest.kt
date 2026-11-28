@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.foundation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.cstr
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.toKString
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.runBlocking
import platform.posix.fclose
import platform.posix.fopen
import platform.posix.fwrite
import platform.posix.mkdtemp
import platform.posix.remove
import platform.posix.rmdir
import raven.cinterop.R_KEY_END
import raven.cinterop.R_KEY_EQUAL
import raven.cinterop.R_MOD_CTRL
import raven.cinterop.R_PDF_FIT_NONE
import raven.cinterop.R_PDF_FIT_WIDTH
import raven.cinterop.R_TRUE
import raven.cinterop.R_FALSE
import raven.cinterop.Rid
import raven.cinterop.Rpdf_is_available
import raven.cinterop.Rpdf_view_get_fit
import raven.cinterop.Rpdf_view_get_page
import raven.cinterop.Rpdf_view_get_zoom
import raven.cinterop.Rwidget_focus
import raven.cinterop.Rwidget_get_window
import raven.cinterop.Rwindow_inject_key
import raven.compose.foundation.layout.size
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * PdfView over Raven's PdfView. Without PDFium (RAVEN_PDFIUM, or the library where the system
 * finds it) only [withoutPdfiumADocumentSaysSo] tests anything: the others return early, saying
 * so, as Raven's test_pdf skips.
 */
class PdfViewTest {
    private val directory = memScoped {
        checkNotNull(mkdtemp("/tmp/compose-raven-XXXXXX".cstr.getPointer(this))) { "no temporary directory" }.toKString()
    }
    private val path = "$directory/plain.pdf"

    @AfterTest
    fun removeFiles() {
        remove(path)
        rmdir(directory)
    }

    private fun writePlain() {
        val file = checkNotNull(fopen(path, "wb")) { "can't write $path" }
        try {
            PlainPdf.usePinned { fwrite(it.addressOf(0), 1.convert(), PlainPdf.size.convert(), file) }
        } finally {
            fclose(file)
        }
    }

    private fun RavenTestScope.view(): Rid = onNodeWithTag("pdf").fetchWidget()

    /** False, saying so, when PDFium can't be loaded. */
    private fun pdfium(): Boolean = (Rpdf_is_available() == R_TRUE).also { if (!it) println("PdfViewTest: PDFium was not found (set RAVEN_PDFIUM): skipped") }

    private fun RavenTestScope.key(key: UInt, modifiers: UInt = 0u) {
        val window = Rwidget_get_window(view())
        Rwindow_inject_key(window, key, R_TRUE, modifiers)
        Rwindow_inject_key(window, key, R_FALSE, modifiers)
        waitForIdle()
    }

    @Test
    fun withoutPdfiumADocumentSaysSo() = runRavenTest {
        val state = PdfViewState()
        var source by mutableStateOf<PdfSource?>(null)
        setContent { PdfView(source, Modifier.size(400.dp, 300.dp).testTag("pdf"), state) }
        assertEquals(PdfStatus.None, state.status)
        source = PdfSource.Bytes(PlainPdf)
        waitForIdle()
        if (Rpdf_is_available() == R_TRUE) {
            assertEquals(PdfStatus.Loaded, state.status)
        } else {
            assertEquals(PdfStatus.NoPdfium, state.status)
            assertEquals(0, state.pageCount)
            assertEquals("", state.pageText(0))
        }
    }

    @Test
    fun aDocumentFromBytesOrAFile() = runRavenTest {
        if (!pdfium()) return@runRavenTest
        writePlain()
        val state = PdfViewState()
        var source by mutableStateOf<PdfSource?>(PdfSource.Bytes(PlainPdf))
        setContent { PdfView(source, Modifier.size(400.dp, 300.dp).testTag("pdf"), state) }
        assertEquals(PdfStatus.Loaded, state.status)
        assertEquals(3, state.pageCount)
        assertEquals("Test document", state.title)
        // Points at 96 logical units per inch.
        state.pageSize(0).let { assertTrue(abs(it.width.value - 200f * 4 / 3) < 1e-3f && abs(it.height.value - 100f * 4 / 3) < 1e-3f, "$it") }
        assertTrue("Second page" in state.pageText(1), state.pageText(1))
        assertEquals("", state.pageText(3))

        source = PdfSource.File(path)
        waitForIdle()
        assertEquals(PdfStatus.Loaded, state.status)
        assertEquals(3, state.pageCount)

        source = PdfSource.Bytes("not a PDF at all".encodeToByteArray())
        waitForIdle()
        assertEquals(PdfStatus.Unreadable, state.status)
        assertEquals(0, state.pageCount)
        assertEquals(1, takeRavenErrors().size, "Raven says it can't read it")

        source = null
        waitForIdle()
        assertEquals(PdfStatus.None, state.status)
        assertEquals("", state.title)
    }

    @Test
    fun aLockedDocumentOpensWithItsPassword() = runRavenTest {
        if (!pdfium()) return@runRavenTest
        val state = PdfViewState()
        var password by mutableStateOf<String?>(null)
        val locked = PdfSource.Bytes(LockedPdf)
        setContent { PdfView(locked, Modifier.size(400.dp, 300.dp).testTag("pdf"), state, password) }
        assertEquals(PdfStatus.NeedsPassword, state.status)
        assertEquals(0, state.pageCount)
        password = "wrong"
        waitForIdle()
        assertEquals(PdfStatus.NeedsPassword, state.status)
        password = "secret"
        waitForIdle()
        assertEquals(PdfStatus.Loaded, state.status)
        assertEquals(2, state.pageCount)
        assertEquals("Locked document", state.title)
        assertTrue("Locked page" in state.pageText(0), state.pageText(0))
    }

    @Test
    fun thePageIsFollowedAndSetAndPutBackAfterALoad() = runRavenTest {
        if (!pdfium()) return@runRavenTest
        // A page asked for before the document: gone to once it has loaded.
        val state = PdfViewState(initialPage = 1)
        var source by mutableStateOf<PdfSource>(PdfSource.Bytes(PlainPdf))
        var password by mutableStateOf<String?>(null)
        setContent { PdfView(source, Modifier.size(400.dp, 300.dp).testTag("pdf"), state, password) }
        frame()
        assertEquals(1, Rpdf_view_get_page(view()))
        assertEquals(1, state.currentPage)

        runBlocking { state.scrollToPage(2) }
        frame()
        assertEquals(2, Rpdf_view_get_page(view()))
        runBlocking { state.scrollToPage(99) }
        assertEquals(2, state.currentPage, "clamped to the pages")

        // The user scrolls: the state follows.
        runBlocking { state.scrollToPage(0) }
        waitForIdle()
        Rwidget_focus(view())
        key(R_KEY_END)
        assertEquals(2, state.currentPage)

        // The same source again (a password given): the page kept; a different one starts at 0.
        password = "unused"
        waitForIdle()
        frame()
        assertEquals(2, Rpdf_view_get_page(view()))
        source = PdfSource.Bytes(LockedPdf)
        waitForIdle()
        assertEquals(0, state.currentPage)
    }

    @Test
    fun theZoomAndTheFitAreFollowedAndSet() = runRavenTest {
        if (!pdfium()) return@runRavenTest
        val state = PdfViewState()
        var source by mutableStateOf<PdfSource>(PdfSource.Bytes(PlainPdf))
        setContent { PdfView(source, Modifier.size(400.dp, 300.dp).testTag("pdf"), state) }
        frame()
        assertEquals(PdfFit.Width, state.fit)
        val fitted = Rpdf_view_get_zoom(view())
        assertEquals(fitted, state.zoom, "the zoom the fit gives")

        // The user zooms in: the fit is left.
        Rwidget_focus(view())
        key(R_KEY_EQUAL, R_MOD_CTRL)
        assertEquals(PdfFit.None, state.fit)
        assertTrue(abs(state.zoom - fitted * 1.25f) < 1e-3f, "${state.zoom}")

        // The app's own fit and zoom. Raven lays out the fit's zoom as the frame is drawn, and
        // reports none of the app's own: the state reads it as the next frame settles.
        state.fit = PdfFit.Width
        frame()
        frame()
        assertEquals(R_PDF_FIT_WIDTH, Rpdf_view_get_fit(view()))
        assertEquals(fitted, state.zoom)
        state.zoom = 2f
        assertEquals(PdfFit.None, state.fit)
        assertEquals(R_PDF_FIT_NONE, Rpdf_view_get_fit(view()))
        assertEquals(2f, Rpdf_view_get_zoom(view()))

        // A different source keeps the zoom and the fit.
        source = PdfSource.Bytes(LockedPdf.copyOf())
        waitForIdle()
        frame()
        assertEquals(2f, Rpdf_view_get_zoom(view()))
        assertEquals(PdfFit.None, state.fit)
    }

    @Test
    fun theStateIsSavedWithItsPageFitAndZoom() {
        val state = PdfViewState(2, PdfFit.None, 1.5f)
        val saved = with(PdfViewState.Saver) { androidx.compose.runtime.saveable.SaverScope { true }.save(state) }!!
        val restored = PdfViewState.Saver.restore(saved)!!
        assertEquals(2, restored.currentPage)
        assertEquals(PdfFit.None, restored.fit)
        assertEquals(1.5f, restored.zoom)
    }
}
