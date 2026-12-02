@file:OptIn(InternalComposeRavenApi::class)

package raven.sample.pdf

import raven.compose.foundation.PrintResult
import kotlinx.cinterop.cstr
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.toKString
import platform.posix.mkdtemp
import platform.posix.remove
import platform.posix.rmdir
import raven.cinterop.R_PDF_FIT_NONE
import raven.cinterop.R_PDF_FIT_PAGE
import raven.cinterop.R_TRUE
import raven.cinterop.R_WIDGET_FILE_BROWSER
import raven.cinterop.R_WIDGET_TEXT_INPUT
import raven.cinterop.Rfile_browser_select
import raven.cinterop.Rfile_browser_set_directory
import raven.cinterop.Rid
import raven.cinterop.Rlabel_get_text
import raven.cinterop.Rpdf_is_available
import raven.cinterop.Rpdf_view_get_fit
import raven.cinterop.Rpdf_view_get_page
import raven.cinterop.Rpdf_view_get_page_count
import raven.cinterop.Rpdf_view_get_page_text
import raven.cinterop.Rpdf_view_get_zoom
import raven.cinterop.Rtext_input_get_text
import raven.cinterop.Rwidget_focus
import raven.cinterop.Rwidget_get_child
import raven.cinterop.Rwidget_get_child_count
import raven.cinterop.Rwidget_get_type
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.input.key.Key
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.native.toRavenString
import kotlin.math.abs
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * The PDF viewer sample, headless, in its own window. The controls that need pages return early
 * without PDFium (RAVEN_PDFIUM), saying so; saving and opening work without it.
 */
class PdfSampleTest {
    private val directory = memScoped {
        checkNotNull(mkdtemp("/tmp/compose-raven-pdf-XXXXXX".cstr.getPointer(this))) { "no temporary directory" }.toKString()
    }

    @AfterTest
    fun removeFiles() {
        remove("$directory/document.pdf")
        remove("$directory/other.pdf")
        rmdir(directory)
    }

    private fun RavenTestScope.label(tag: String): String = Rlabel_get_text(onNodeWithTag(tag).fetchWidget()).toRavenString()

    private fun RavenTestScope.pdf(): Rid = onNodeWithTag("pdf").fetchWidget()

    private fun pdfium(): Boolean = (Rpdf_is_available() == R_TRUE).also { if (!it) println("PdfSampleTest: PDFium was not found (set RAVEN_PDFIUM): skipped") }

    private fun RavenTestScope.fileBrowser(): Rid = findNodes { Rwidget_get_type(it.widget) == R_WIDGET_FILE_BROWSER }.single().widget

    private fun nameField(browser: Rid, name: String): Rid {
        fun search(widget: Rid): Rid? {
            if (Rwidget_get_type(widget) == R_WIDGET_TEXT_INPUT && Rtext_input_get_text(widget).toRavenString() == name) return widget
            return (0 until Rwidget_get_child_count(widget)).firstNotNullOfOrNull { search(Rwidget_get_child(widget, it)) }
        }
        return search(browser) ?: fail("no name field holds $name")
    }

    @Test
    fun theInvoiceIsWrittenWithThreePages() = runRavenTest {
        setContent {}
        val bytes = invoice()
        assertEquals("%PDF-", bytes.copyOf(5).decodeToString())
        assertTrue("/Count 3" in bytes.decodeToString(), "three pages")
    }

    @Test
    fun theViewerShowsTheInvoiceAndGoesThroughItsPages() = runRavenTest {
        setApplicationContent { PdfApp({}) }
        if (!pdfium()) {
            assertEquals("", label("page"), "no pages without PDFium")
            return@runRavenTest
        }
        val pdf = pdf()
        assertEquals(3, Rpdf_view_get_page_count(pdf))
        assertEquals("Invoice 2026-0117", label("title"))
        assertTrue("INVOICE" in Rpdf_view_get_page_text(pdf, 0).toRavenString())
        assertTrue("Revenue in 2026" in Rpdf_view_get_page_text(pdf, 1).toRavenString())
        assertEquals("Page 1 of 3", label("page"))

        onNodeWithTag("next").performClick()
        waitForIdle()
        assertEquals(1, Rpdf_view_get_page(pdf))
        assertEquals("Page 2 of 3", label("page"))
        onNodeWithTag("previous").performClick()
        waitForIdle()
        assertEquals("Page 1 of 3", label("page"))

        // + and -: a zoom of its own, its percentage beside them.
        frame()
        val fitted = Rpdf_view_get_zoom(pdf)
        onNodeWithTag("in").performClick()
        waitForIdle()
        assertTrue(abs(Rpdf_view_get_zoom(pdf) - fitted * 1.25f) < 1e-3f)
        assertEquals(zoomText(Rpdf_view_get_zoom(pdf), 3), label("zoom"))
        assertEquals(R_PDF_FIT_NONE, Rpdf_view_get_fit(pdf))
        onNodeWithTag("out").performClick()
        waitForIdle()
        assertTrue(abs(Rpdf_view_get_zoom(pdf) - fitted) < 1e-3f)

        onNodeWithTag("fit").performSelection(1)
        waitForIdle()
        assertEquals(R_PDF_FIT_PAGE, Rpdf_view_get_fit(pdf))
    }

    @Test
    fun saveWritesTheDocumentShownAndOpenShowsAFile() = runRavenTest {
        setApplicationContent { PdfApp({}) }
        onNodeWithTag("save").performClick()
        waitForIdle()
        onNodeWithText("Save the PDF").assertExists()
        Rfile_browser_set_directory(fileBrowser(), directory)
        Rwidget_focus(nameField(fileBrowser(), "document.pdf"))
        pressKey(Key.Enter)
        waitForIdle()
        onNodeWithText("Save the PDF").assertDoesNotExist()
        val saved = readFile("$directory/document.pdf")
        assertTrue(saved != null, "written")
        assertEquals("%PDF-", saved.copyOf(5).decodeToString())
        assertTrue("/Count 3" in saved.decodeToString(), "the invoice shown, its three pages")

        // Another document, opened through the dialog.
        val other = raven.compose.foundation.buildPdf(title = "Another") { page { text(50f, 50f, "Hello") } }
        assertTrue(writeFile("$directory/other.pdf", other))
        onNodeWithTag("open").performClick()
        waitForIdle()
        onNodeWithText("Open a PDF").assertExists()
        Rfile_browser_set_directory(fileBrowser(), directory)
        Rfile_browser_select(fileBrowser(), "other.pdf")
        Rwidget_focus(fileBrowser())
        pressKey(Key.Enter)
        waitForIdle()
        onNodeWithText("Open a PDF").assertDoesNotExist()
        if (!pdfium()) return@runRavenTest
        assertEquals("Another", label("title"))
        assertEquals("Page 1 of 1", label("page"))
    }

    @Test
    fun theLabelsAreWrittenAsTheCExampleWritesThem() {
        assertEquals("Page 2 of 3", pageText("2", 3))
        assertEquals("Page iv of 9", pageText("iv", 9))
        assertEquals("", pageText("1", 0))
        assertEquals("125 %", zoomText(1.25f, 3))
        assertEquals("", zoomText(1f, 0))
        assertEquals("1234.50", 1234.5f.fixed(2))
    }

    @Test
    fun theFindFieldCountsAndStepsThroughTheMatches() = runRavenTest {
        assertEquals("", matchText(-1, 0, ""))
        assertEquals("No match", matchText(-1, 0, "zebra"))
        assertEquals("1 of 1 match", matchText(0, 1, "INVOICE"))
        assertEquals("2 of 5 matches", matchText(1, 5, "Revenue"))
        setApplicationContent { PdfApp({}) }
        onNodeWithTag("find").performTextReplacement("Revenue in 2026")
        waitForIdle()
        if (!pdfium()) {
            assertEquals("No match", label("matches"), "nothing to find without PDFium")
            return@runRavenTest
        }
        assertEquals("1 of 1 match", label("matches"))
        assertEquals(1, Rpdf_view_get_page(pdf()), "scrolled to the chart's page")
        onNodeWithTag("match.next").performClick()
        waitForIdle()
        assertEquals("1 of 1 match", label("matches"), "one match wraps to itself")
        onNodeWithTag("find").performTextReplacement("invoice")
        waitForIdle()
        assertTrue(label("matches").endsWith("matches"), "several, whatever the case: ${label("matches")}")
        onNodeWithTag("find").performTextReplacement("zebra")
        waitForIdle()
        assertEquals("No match", label("matches"))
    }

    @Test
    fun theManualHasItsOutlineAndLabels() = runRavenTest {
        setApplicationContent { PdfApp({}) }
        onNodeWithTag("outline").assertDoesNotExist()
        onNodeWithTag("document").performSelection(1)
        waitForIdle()
        if (!pdfium()) return@runRavenTest
        assertEquals("Page i of 5", label("page"))
        onNodeWithTag("outline").assertExists()
        // Down chooses the outline's first item: the first chapter, labelled 1.
        Rwidget_focus(onNodeWithTag("outline").fetchWidget())
        pressKey(Key.DirectionDown)
        waitForIdle()
        assertEquals("Page 1 of 5", label("page"))
        onNodeWithTag("document").performSelection(0)
        waitForIdle()
        onNodeWithTag("outline").assertDoesNotExist()
        assertEquals("Page 1 of 3", label("page"))
    }

    @Test
    fun thePrintsResultIsSaidUnderTheToolbar() {
        assertEquals("Sent to the printer", printText(PrintResult.Sent))
        assertEquals("Printing cancelled", printText(PrintResult.Cancelled))
        assertEquals("Couldn't print: no document", printText(PrintResult.Failed("no document")))
    }
}
