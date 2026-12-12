package raven.compose.ui.platform

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf

/** What is on the clipboard, or goes on it, as Compose's: one content in one or more formats. */
public class ClipEntry(
    /** The formats, by MIME type: `text/plain`, `text/html`, `image/png` and any other. */
    public val data: List<MimeData>,
) {
    init {
        require(data.isNotEmpty()) { "a ClipEntry holds at least one format" }
    }

    public companion object {
        /** Plain text, as Compose Multiplatform's common `ClipEntry.withPlainText`. */
        public fun withPlainText(text: String): ClipEntry = ClipEntry(listOf(MimeData("text/plain", text.encodeToByteArray())))

        /** [text] for the programs that paste plain text, and [html] for those that paste formatting. */
        public fun withHtml(text: String, html: String): ClipEntry =
            ClipEntry(listOf(MimeData("text/plain", text.encodeToByteArray()), MimeData("text/html", html.encodeToByteArray())))
    }

    override fun toString(): String = "ClipEntry(${data.joinToString { it.mimeType }})"
}

/** The entry's plain text, or null when it has none, as Compose Multiplatform's. */
public fun ClipEntry.getPlainText(): String? = data.firstOrNull { it.mimeType == "text/plain" }?.bytes?.decodeToString()

/** What a [Clipboard] works on: compose-raven's [ClipboardManager], with Raven's formats and pictures. */
public typealias NativeClipboard = ClipboardManager

/**
 * The system clipboard, as Compose's: [ClipEntry]s read and written by suspending calls, over the
 * window's [ClipboardManager] (Raven's clipboard, which the text fields' copy and paste use).
 */
public interface Clipboard {
    /** What the clipboard holds: its text, with its HTML when it has some; null when it holds no text. */
    public suspend fun getClipEntry(): ClipEntry?

    /** Puts [clipEntry] on the clipboard, replacing what was there; null empties it. */
    public suspend fun setClipEntry(clipEntry: ClipEntry?)

    public val nativeClipboard: NativeClipboard
}

/** A [Clipboard] over [manager]. */
internal class ManagerClipboard(private val manager: ClipboardManager) : Clipboard {
    override val nativeClipboard: NativeClipboard get() = manager

    override suspend fun getClipEntry(): ClipEntry? {
        val text = manager.getText() ?: return null
        val html = if (manager.hasData("text/html")) manager.getData("text/html") else null
        return if (html != null) ClipEntry.withHtml(text, html.decodeToString()) else ClipEntry.withPlainText(text)
    }

    override suspend fun setClipEntry(clipEntry: ClipEntry?) {
        val data = clipEntry?.data
        when {
            data == null -> manager.setText("")
            data.size == 1 && data[0].mimeType == "text/plain" -> manager.setText(data[0].bytes.decodeToString())
            data.size == 2 && data.any { it.mimeType == "text/plain" } && data.any { it.mimeType == "text/html" } ->
                manager.setHtml(clipEntry.getPlainText()!!, data.first { it.mimeType == "text/html" }.bytes.decodeToString())
            else -> manager.setData(data)
        }
    }
}

/** The [Clipboard] of the content, as Compose's: the window's, over its [LocalClipboardManager]. */
public val LocalClipboard: ProvidableCompositionLocal<Clipboard> = staticCompositionLocalOf { error("no Window") }

/** The software keyboard, as Compose's: on the desktop [show] and [hide] do nothing, as desktop Compose's do. */
public interface SoftwareKeyboardController {
    public fun show()

    public fun hide()
}

private object DesktopKeyboardController : SoftwareKeyboardController {
    override fun show() {}

    override fun hide() {}
}

/** The [SoftwareKeyboardController] of the content, as Compose's. */
public val LocalSoftwareKeyboardController: ProvidableCompositionLocal<SoftwareKeyboardController?> =
    staticCompositionLocalOf { DesktopKeyboardController }
