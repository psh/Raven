package raven.compose.ui.platform

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.cinterop.IntVar
import kotlinx.cinterop.ULongVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.readBytes
import kotlinx.cinterop.refTo
import kotlinx.cinterop.value
import raven.cinterop.R_TRUE
import raven.cinterop.Rclipboard_get_data
import raven.cinterop.Rclipboard_get_image
import raven.cinterop.Rclipboard_get_text
import raven.cinterop.Rclipboard_has_data
import raven.cinterop.Rclipboard_has_image
import raven.cinterop.Rclipboard_has_text
import raven.cinterop.Rclipboard_set_data
import raven.cinterop.Rclipboard_set_html
import raven.cinterop.Rclipboard_set_image
import raven.cinterop.Rclipboard_set_text
import raven.cinterop.Rmemory_free
import raven.cinterop.Rpixels_free
import raven.compose.ui.graphics.RgbaImage
import raven.native.toRavenString

/**
 * The system clipboard, read and written as an app's copy and paste do. Compose's
 * `ClipboardManager` has the first three members; [setText] also takes an `AnnotatedString`, as
 * its plain text, and [getText] returns a `String`, not an `AnnotatedString` (section 12).
 *
 * The others are Raven's: formatted text, pictures, and any format by its MIME type. An app's or a
 * test's own manager need only give the text: by default the others go through it, as far as text
 * can carry them.
 */
public interface ClipboardManager {
    /** Puts [text] on the clipboard, replacing what was there. */
    public fun setText(text: String)

    /** Puts [annotatedString]'s text on the clipboard, as plain text: its styles don't go. */
    public fun setText(annotatedString: raven.compose.ui.text.AnnotatedString): Unit = setText(annotatedString.text)

    /** The clipboard's text, or null when it holds none. */
    public fun getText(): String?

    /** Whether the clipboard holds text. */
    public fun hasText(): Boolean = !getText().isNullOrEmpty()

    /**
     * Puts one content in two formats on the clipboard: [html] for the programs that paste
     * formatting (word processors, mail, chat), [text] for the others (editors, terminals). Where
     * the window system has no formats, only [text] goes.
     */
    public fun setHtml(text: String, html: String): Unit = setText(text)

    /**
     * Puts one content in several formats on the clipboard, replacing what was there: each
     * program pastes the one it prefers. Returns whether every format went; where the window
     * system takes only text (X11 and Wayland for now), the `text/plain` one still does.
     */
    public fun setData(data: List<MimeData>): Boolean {
        val text = data.firstOrNull { it.mimeType == "text/plain" } ?: return false
        setText(text.bytes.decodeToString())
        return data.size == 1
    }

    /** What the clipboard holds in [mimeType], converted from the system's format when needed (a bitmap as `image/png`), or null. */
    public fun getData(mimeType: String): ByteArray? =
        if (mimeType == "text/plain") getText()?.encodeToByteArray() else null

    /** Whether the clipboard holds [mimeType], or a format it converts to. */
    public fun hasData(mimeType: String): Boolean = if (mimeType == "text/plain") hasText() else false

    /**
     * Puts a picture on the clipboard, as `image/png` and the system's bitmaps, for image editors,
     * documents and mail. Returns whether it went.
     */
    public fun setImage(image: RgbaImage): Boolean = false

    /** The picture on the clipboard, copied from any program (PNG, TIFF, a bitmap), or null. */
    public fun getImage(): RgbaImage? = null

    /** Whether the clipboard holds a picture [getImage] can read. */
    public fun hasImage(): Boolean = getImage() != null
}

/** The [ClipboardManager] of the content: the host's uses Raven's, and an app or a test provides its own. */
public val LocalClipboardManager: ProvidableCompositionLocal<ClipboardManager> = staticCompositionLocalOf { error("no Window") }

/**
 * The host's [ClipboardManager]: Raven's `Rclipboard_*`, the clipboard the text fields' and
 * editors' own copy and paste use. Raven reads an empty clipboard as "", which this reads as null,
 * as Compose does.
 */
internal object RavenClipboardManager : ClipboardManager {
    override fun setText(text: String) {
        Rclipboard_set_text(text)
    }

    override fun getText(): String? = Rclipboard_get_text().toRavenString().ifEmpty { null }

    /** Without reading it: iOS asks the user before an app reads the clipboard. */
    override fun hasText(): Boolean = Rclipboard_has_text() == R_TRUE

    override fun setHtml(text: String, html: String) {
        Rclipboard_set_html(text, html)
    }

    override fun setData(data: List<MimeData>): Boolean {
        require(data.isNotEmpty()) { "setData: no data" }
        return withDataItems(data) { items, count -> Rclipboard_set_data(items, count) == R_TRUE }
    }

    override fun getData(mimeType: String): ByteArray? = memScoped {
        val size = alloc<ULongVar>()
        val bytes = Rclipboard_get_data(mimeType, size.ptr) ?: return null
        try {
            bytes.readBytes(size.value.toInt())
        } finally {
            Rmemory_free(bytes)
        }
    }

    override fun hasData(mimeType: String): Boolean = Rclipboard_has_data(mimeType) == R_TRUE

    @OptIn(ExperimentalUnsignedTypes::class)
    override fun setImage(image: RgbaImage): Boolean =
        Rclipboard_set_image(image.rgba.asUByteArray().refTo(0), image.width, image.height, 0) == R_TRUE

    override fun getImage(): RgbaImage? = memScoped {
        val width = alloc<IntVar>()
        val height = alloc<IntVar>()
        val pixels = Rclipboard_get_image(width.ptr, height.ptr) ?: return null
        try {
            RgbaImage(width.value, height.value, pixels.readBytes(width.value * height.value * 4))
        } finally {
            Rpixels_free(pixels)
        }
    }

    override fun hasImage(): Boolean = Rclipboard_has_image() == R_TRUE
}

/** The host's [Clipboard], over [RavenClipboardManager]. */
internal val RavenClipboard: Clipboard = ManagerClipboard(RavenClipboardManager)
