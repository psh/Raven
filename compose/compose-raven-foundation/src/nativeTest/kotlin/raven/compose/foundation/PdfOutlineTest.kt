package raven.compose.foundation

import kotlinx.coroutines.runBlocking
import raven.cinterop.R_TRUE
import raven.cinterop.Rpdf_is_available
import raven.compose.foundation.layout.size
import raven.compose.ui.Modifier
import raven.compose.ui.geometry.Offset
import raven.compose.ui.test.click
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

/** The manual's outline, page labels, information and links, through PdfViewState and PdfView. */
class PdfOutlineTest {
    private fun pdfium(): Boolean = (Rpdf_is_available() == R_TRUE).also { if (!it) println("PdfOutlineTest: PDFium was not found (set RAVEN_PDFIUM): skipped") }

    @Test
    fun pdfDatesAreParsed() {
        assertEquals(Instant.parse("2026-11-15T08:30:00Z"), parsePdfDate("D:20261115093000+01'00'"))
        assertEquals(Instant.parse("2026-12-01T12:00:00Z"), parsePdfDate("D:20261201120000Z"))
        assertEquals(Instant.parse("2026-01-01T00:00:00Z"), parsePdfDate("D:2026"))
        assertEquals(Instant.parse("2026-03-04T05:06:07Z"), parsePdfDate("20260304050607"))
        assertNull(parsePdfDate(""))
        assertNull(parsePdfDate("yesterday"))
        assertNull(parsePdfDate("D:20261399000000"))
    }

    @Test
    fun theManualsOutlineLabelsAndInformation() = runRavenTest {
        val state = PdfViewState()
        setContent { PdfView(PdfSource.Bytes(ManualPdf), Modifier.size(400.dp, 300.dp).testTag("pdf"), state) }
        if (!pdfium()) {
            assertEquals(emptyList(), state.outline)
            assertEquals("1", state.pageLabel(0), "no labels without the document")
            return@runRavenTest
        }
        assertEquals(5, state.pageCount)
        assertEquals(listOf("Getting started", "Reading a document", "Going further"), state.outline.map { it.title })
        assertEquals(listOf("Installing"), state.outline[0].children.map { it.title })
        assertEquals(listOf(2, 3, 4), state.outline.map { it.page })
        assertEquals(2, state.outline[0].children[0].page)
        assertEquals(listOf("i", "ii", "1", "2", "3"), (0 until 5).map(state::pageLabel))
        assertEquals("6", state.pageLabel(5), "past the pages: the number")
        val info = state.metadata
        assertEquals("The Raven authors", info.author)
        assertEquals("Using the PDF viewer", info.subject)
        assertEquals("pdf, viewer, manual", info.keywords)
        assertEquals("pdf-manual.py", info.creator)
        assertEquals("compose-raven tools", info.producer)
        assertEquals(Instant.parse("2026-11-15T08:30:00Z"), info.created)
        assertEquals(Instant.parse("2026-12-01T12:00:00Z"), info.modified)
        runBlocking { state.scrollTo(state.outline[1]) }
        waitForIdle()
        assertEquals(3, state.currentPage)
    }

    @Test
    fun aLinkOutOfTheDocumentReachesOnLinkClickAndOneInsideGoesThere() = runRavenTest {
        if (!pdfium()) return@runRavenTest
        val state = PdfViewState()
        val clicked = mutableListOf<String>()
        setContent { PdfView(PdfSource.Bytes(ManualPdf), Modifier.size(400.dp, 300.dp).testTag("pdf"), state, onLinkClick = { clicked += it }) }
        // Fitted to the width: the pages, 400 points wide, fill the view but for a gap of 12 each side.
        val unit = (400f - 24f) / 400f
        fun point(px: Float, py: Float) = Offset(12f + px * unit, 12f + (500f - py) * unit)
        // The contents page's second line goes to the second chapter.
        runBlocking { state.scrollToPage(1) }
        waitForIdle()
        onNodeWithTag("pdf").performMouseInput { click(point(100f, 375f)) }
        waitForIdle()
        assertEquals(3, state.currentPage)
        assertEquals(emptyList(), clicked, "a link inside isn't the app's")
        // The last chapter's web link.
        runBlocking { state.scrollToPage(4) }
        waitForIdle()
        onNodeWithTag("pdf").performMouseInput { click(point(100f, 405f)) }
        assertEquals(listOf("https://example.com/raven/manual"), clicked)
    }
}
