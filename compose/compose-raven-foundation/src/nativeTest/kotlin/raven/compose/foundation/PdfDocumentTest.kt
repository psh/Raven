@file:OptIn(InternalComposeRavenApi::class, ExperimentalEncodingApi::class)

package raven.compose.foundation

import kotlin.test.assertIs
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.cstr
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.toKString
import kotlinx.cinterop.usePinned
import platform.posix.SEEK_END
import platform.posix.fclose
import platform.posix.fopen
import platform.posix.fread
import platform.posix.fseek
import platform.posix.ftell
import platform.posix.mkdtemp
import platform.posix.remove
import platform.posix.rewind
import platform.posix.rmdir
import raven.cinterop.R_TRUE
import raven.cinterop.Rpdf_is_available
import raven.compose.foundation.layout.size
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.graphics.Color
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.text.TextAlign
import raven.compose.ui.unit.dp
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** buildPdf, printPdf and PdfViewState.print. */
class PdfDocumentTest {
    private val directory = memScoped {
        checkNotNull(mkdtemp("/tmp/compose-raven-XXXXXX".cstr.getPointer(this))) { "no temporary directory" }.toKString()
    }
    private val printed = "$directory/printed.pdf"
    private val viewPrinted = "$directory/view.pdf"

    @AfterTest
    fun removeFiles() {
        remove(printed)
        remove(viewPrinted)
        rmdir(directory)
    }

    private fun read(path: String): ByteArray? {
        val file = fopen(path, "rb") ?: return null
        try {
            fseek(file, 0, SEEK_END)
            val size = ftell(file).toInt()
            rewind(file)
            val bytes = ByteArray(size)
            if (size > 0) bytes.usePinned { fread(it.addressOf(0), 1.convert(), size.convert(), file) }
            return bytes
        } finally {
            fclose(file)
        }
    }

    /** An invoice of two pages, as `samples/pdf` writes its. */
    private fun invoice(): ByteArray = buildPdf(title = "Invoice 2026-114", author = "Raven", subject = "A test") {
        page {
            fillColor = Color(0xFF5B5BD6)
            rect(40f, 40f, 515f, 60f, radius = 8f)
            fillColor = Color.White
            font(size = 24f, bold = true)
            val end = text(56f, 56f, "Invoice 2026-114")
            assertTrue(end > 56f + 100f, "text gives where it ends: $end")
            fillColor = Color.Black
            font(PdfFont.Mono, 11f)
            assertTrue(measureText("WWWW") > measureText("ii"), "measured in the current font")
            assertTrue(lineHeight > 11f)
            val below = paragraph(56f, 140f, 200f, "A paragraph long enough to wrap at its spaces, more than once, in two hundred points.", TextAlign.Center)
            assertTrue(below > 140f + 2 * lineHeight, "paragraph gives where it ends: $below")
            strokeColor = Color(0xFFE5484D)
            lineWidth = 2f
            line(40f, 300f, 555f, 300f)
            ellipse(40f, 320f, 80f, 40f, fill = false, stroke = true)
            image(140f, 320f, 40f, 40f, ByteArray(2 * 2 * 4) { 0x7F }, 2, 2)
            image(200f, 320f, 40f, 0f, Png)
        }
        page(612f, 792f) {
            font(size = 14f)
            text(56f, 56f, "Second page")
        }
    }

    @Test
    fun aDocumentIsWrittenAsItsBytes() = runRavenTest {
        // (Raven runs once the host has started)
        setContent {}
        val bytes = invoice()
        assertEquals("%PDF-", bytes.copyOf(5).decodeToString())
        val text = bytes.decodeToString()
        assertTrue("/Count 2" in text, "two pages")
        assertTrue("/Title" in text && "/Author" in text && "/Subject" in text, "the information (its text read back where PDFium is)")

        assertFailsWith<IllegalArgumentException> { buildPdf { page { image(0f, 0f, 10f, 10f, ByteArray(3), 1, 1) } } }
        assertFailsWith<IllegalArgumentException> { buildPdf { page(0f, 100f) {} } }
        takeRavenErrors()
    }

    @Test
    fun itsTextIsReadBackWherePdfiumIs() = runRavenTest {
        if (Rpdf_is_available() != R_TRUE) {
            println("PdfDocumentTest: PDFium was not found (set RAVEN_PDFIUM): the text isn't read back")
            return@runRavenTest
        }
        val state = PdfViewState()
        var source by mutableStateOf<PdfSource?>(null)
        setContent { PdfView(source, Modifier.size(400.dp, 300.dp), state) }
        source = PdfSource.Bytes(invoice())
        waitForIdle()
        assertEquals(PdfStatus.Loaded, state.status)
        assertEquals(2, state.pageCount)
        assertEquals("Invoice 2026-114", state.title)
        assertTrue("Invoice 2026-114" in state.pageText(0), state.pageText(0))
        assertTrue("Second page" in state.pageText(1))
        // US Letter, at 96 logical units per inch.
        assertEquals(816f, state.pageSize(1).width.value, 0.5f)
    }

    @Test
    fun printPdfWritesTheJobToAFileWithoutADialog() = runRavenTest {
        var done: PrintResult? = null
        setContent {
            LaunchedEffect(Unit) { done = printPdf(PdfSource.Bytes(invoice()), title = "Invoice", dialog = false, output = printed) }
        }
        waitForIdle()
        assertEquals(PrintResult.Sent, done, "printed")
        val file = read(printed)
        assertTrue(file != null && file.copyOf(5).decodeToString() == "%PDF-", "a PDF in the file")
    }

    @Test
    fun bytesThatArentAPdfFailWithRavensReason() = runRavenTest {
        var done: PrintResult? = null
        setContent {
            LaunchedEffect(Unit) { done = printPdf(PdfSource.Bytes("plain text, not a PDF".encodeToByteArray()), dialog = false, output = printed) }
        }
        waitForIdle()
        val failed = assertIs<PrintResult.Failed>(done)
        assertTrue("not a PDF" in failed.message, failed.message)
        assertEquals(listOf("Rpdf_print: the data is not a PDF document"), takeRavenErrors(), "the reason, as Raven reported it")
    }

    @Test
    fun aPdfViewPrintsWhatItShows() = runRavenTest {
        val state = PdfViewState()
        var source by mutableStateOf<PdfSource?>(null)
        var asked by mutableStateOf(0)
        val answers = mutableListOf<PrintResult>()
        setContent {
            PdfView(source, Modifier.size(400.dp, 300.dp), state)
            LaunchedEffect(asked) { answers += state.print(title = "Shown", dialog = false, output = viewPrinted) }
        }
        waitForIdle()
        assertEquals(listOf<PrintResult>(PrintResult.Failed("no document")), answers, "nothing shown, nothing printed")
        if (Rpdf_is_available() != R_TRUE) {
            println("PdfDocumentTest: PDFium was not found (set RAVEN_PDFIUM): no document to print")
            return@runRavenTest
        }
        source = PdfSource.Bytes(invoice())
        waitForIdle()
        asked++
        waitForIdle()
        assertEquals(listOf(PrintResult.Failed("no document"), PrintResult.Sent), answers)
        assertTrue(read(viewPrinted)?.copyOf(5)?.decodeToString() == "%PDF-")
    }

    private companion object {
        val Png: ByteArray = Base64.decode("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg==")
    }
}
