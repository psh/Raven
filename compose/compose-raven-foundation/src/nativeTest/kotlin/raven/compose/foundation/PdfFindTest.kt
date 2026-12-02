package raven.compose.foundation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.runBlocking
import raven.cinterop.R_TRUE
import raven.cinterop.Rpdf_is_available
import raven.compose.foundation.layout.size
import raven.compose.ui.Modifier
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

/** PdfViewState's find over Raven's: the matches, the current one wrapping round, clearing. */
class PdfFindTest {
    @Test
    fun withoutADocumentNothingIsFound() = runRavenTest {
        val state = PdfViewState()
        setContent { PdfView(PdfSource.Bytes(PlainPdf), Modifier.size(400.dp, 300.dp).testTag("pdf"), state) }
        if (Rpdf_is_available() == R_TRUE) return@runRavenTest
        runBlocking {
            state.find("Raven")
            state.nextMatch()
            state.previousMatch()
        }
        assertEquals(0, state.matchCount)
        assertEquals(-1, state.currentMatch)
        state.clearFind()
    }

    @Test
    fun findNextPreviousAndANewSource() = runRavenTest {
        if (Rpdf_is_available() != R_TRUE) {
            println("PdfFindTest: PDFium was not found (set RAVEN_PDFIUM): skipped")
            return@runRavenTest
        }
        val state = PdfViewState()
        var source by mutableStateOf(PdfSource.Bytes(PlainPdf))
        setContent { PdfView(source, Modifier.size(400.dp, 300.dp).testTag("pdf"), state) }
        runBlocking { state.scrollToPage(2) }
        waitForIdle()
        // "page" is on the second and third pages: the first at or after the third page is current.
        runBlocking { state.find("page") }
        waitForIdle()
        assertEquals(2, state.matchCount)
        assertEquals(1, state.currentMatch)
        runBlocking { state.nextMatch() }
        assertEquals(0, state.currentMatch, "wrapped round")
        waitForIdle()
        assertEquals(1, state.currentPage)
        runBlocking { state.previousMatch() }
        assertEquals(1, state.currentMatch, "wrapped round back")
        runBlocking { state.find("PAGE", matchCase = true) }
        assertEquals(0, state.matchCount)
        assertEquals(-1, state.currentMatch)
        runBlocking { state.find("Raven") }
        assertEquals(1, state.matchCount)
        state.clearFind()
        assertEquals(0, state.matchCount)
        runBlocking { state.find("Raven") }
        source = PdfSource.Bytes(PlainPdf.copyOf())
        waitForIdle()
        assertEquals(0, state.matchCount, "a new source clears them")
        assertEquals(-1, state.currentMatch)
    }
}
