package raven.compose.ui

import kotlin.test.assertSame
import raven.compose.ui.platform.LocalSoftwareKeyboardController
import raven.compose.ui.platform.SoftwareKeyboardController
import raven.compose.ui.platform.getPlainText
import raven.compose.ui.platform.LocalClipboard
import raven.compose.ui.platform.ClipEntry
import raven.compose.ui.platform.Clipboard
import raven.compose.ui.graphics.RgbaImage
import raven.compose.ui.platform.ClipboardManager
import raven.compose.ui.platform.LocalClipboardManager
import raven.compose.ui.platform.MimeData
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The clipboard beyond text (0426): HTML, formats by MIME type, pictures. Raven's headless window system keeps every format given. */
class ClipboardFormatsTest {
    private fun withClipboard(block: (ClipboardManager) -> Unit) {
        var clipboard: ClipboardManager? = null
        withHost({ Window(onCloseRequest = {}) { clipboard = LocalClipboardManager.current } }) { block(clipboard!!) }
    }

    @Test
    fun htmlGoesWithItsText() = withClipboard { clipboard ->
        clipboard.setHtml("bold", "<b>bold</b>")
        assertEquals("bold", clipboard.getText())
        assertEquals("<b>bold</b>", clipboard.getData("text/html")?.decodeToString())
        assertTrue(clipboard.hasData("text/html"))
    }

    @Test
    fun aContentGoesInSeveralFormats() = withClipboard { clipboard ->
        val json = "{\"card\":7}".encodeToByteArray()
        assertTrue(clipboard.setData(listOf(MimeData.text("Card 7"), MimeData("application/x-board-card", json))))
        assertEquals("Card 7", clipboard.getText())
        assertContentEquals(json, clipboard.getData("application/x-board-card"))
        assertTrue(clipboard.hasData("application/x-board-card"))
        assertFalse(clipboard.hasData("image/png"))
        assertNull(clipboard.getData("image/png"))
        assertFalse(clipboard.hasImage())
        assertFailsWith<IllegalArgumentException> { clipboard.setData(emptyList()) }
    }

    @Test
    fun aPictureGoesAsAPngAndComesBack() = withClipboard { clipboard ->
        val image = RgbaImage(3, 2, ByteArray(24) { if (it % 4 == 3) -1 else (it * 10).toByte() })
        assertTrue(clipboard.setImage(image))
        assertTrue(clipboard.hasImage())
        assertTrue(clipboard.hasData("image/png"), "as image/png")
        assertEquals(image, clipboard.getImage())
        assertFalse(clipboard.hasText(), "a picture alone: no text")
    }

    @Test
    fun hasTextDoesntReadTheClipboard() = withClipboard { clipboard ->
        clipboard.setText("")
        assertFalse(clipboard.hasText())
        clipboard.setText("x")
        assertTrue(clipboard.hasText())
    }

    /** An app's or a test's own manager gives only the text: the rest goes through it. */
    @Test
    fun anAppsOwnManagerCarriesWhatTextCan() {
        val own = object : ClipboardManager {
            var text: String? = null

            override fun setText(text: String) {
                this.text = text
            }

            override fun getText(): String? = text
        }
        own.setHtml("plain", "<i>plain</i>")
        assertEquals("plain", own.getText())
        assertFalse(own.setData(listOf(MimeData.text("a"), MimeData("text/html", ByteArray(1)))), "not every format went")
        assertEquals("a", own.getText())
        assertContentEquals("a".encodeToByteArray(), own.getData("text/plain"))
        assertFalse(own.hasData("text/html"))
        assertFalse(own.setImage(RgbaImage(1, 1, ByteArray(4))))
        assertNull(own.getImage())
    }

    private fun withClipboards(block: (Clipboard, ClipboardManager) -> Unit) {
        var clipboard: Clipboard? = null
        var manager: ClipboardManager? = null
        withHost({
            Window(onCloseRequest = {}) {
                clipboard = LocalClipboard.current
                manager = LocalClipboardManager.current
            }
        }) { block(clipboard!!, manager!!) }
    }

    @Test
    fun aClipEntryOfPlainTextGoesAndComesBack() = withClipboards { clipboard, manager ->
        kotlinx.coroutines.runBlocking {
            clipboard.setClipEntry(ClipEntry.withPlainText("copied"))
            assertEquals("copied", manager.getText(), "the clipboard copy and paste use")
            assertEquals("copied", clipboard.getClipEntry()?.getPlainText())
            assertSame(manager, clipboard.nativeClipboard)
        }
    }

    @Test
    fun aClipEntryKeepsItsHtmlAndOtherFormats() = withClipboards { clipboard, manager ->
        kotlinx.coroutines.runBlocking {
            clipboard.setClipEntry(ClipEntry.withHtml("bold", "<b>bold</b>"))
            assertEquals("<b>bold</b>", manager.getData("text/html")?.decodeToString())
            val entry = clipboard.getClipEntry()!!
            assertEquals("bold", entry.getPlainText())
            assertEquals(listOf("text/plain", "text/html"), entry.data.map { it.mimeType })
            val json = "{\"card\":7}".encodeToByteArray()
            clipboard.setClipEntry(ClipEntry(listOf(MimeData.text("Card 7"), MimeData("application/x-board-card", json))))
            assertContentEquals(json, manager.getData("application/x-board-card"))
            clipboard.setClipEntry(null)
            assertNull(clipboard.getClipEntry(), "emptied")
        }
    }

    @Test
    fun anAnnotatedStringGoesAsItsText() = withClipboard { clipboard ->
        clipboard.setText(raven.compose.ui.text.buildAnnotatedString { append("plain ") ; append("text") })
        assertEquals("plain text", clipboard.getText())
    }

    @Test
    fun theSoftwareKeyboardControllerDoesNothingOnTheDesktop() {
        var controller: SoftwareKeyboardController? = null
        withHost({ Window(onCloseRequest = {}) { controller = LocalSoftwareKeyboardController.current } }) {
            controller!!.show()
            controller!!.hide()
        }
        kotlin.test.assertNotNull(controller)
    }
}
