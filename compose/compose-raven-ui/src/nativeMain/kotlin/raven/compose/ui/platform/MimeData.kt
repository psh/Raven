package raven.compose.ui.platform

import kotlinx.cinterop.CPointer
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.allocArray
import kotlinx.cinterop.cstr
import kotlinx.cinterop.get
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.pin
import kotlinx.cinterop.ptr
import raven.cinterop.RDataItem

/**
 * One format of a content other applications take, a drag out of the window's or the clipboard's:
 * its [mimeType] ("text/plain", "image/png", "text/uri-list") and its [bytes]. A content is given
 * in one format or several, and each application takes the one it prefers.
 */
public class MimeData(public val mimeType: String, public val bytes: ByteArray) {
    init {
        require(mimeType.isNotEmpty()) { "MimeData: no MIME type" }
    }

    override fun equals(other: Any?): Boolean = other is MimeData && other.mimeType == mimeType && other.bytes.contentEquals(bytes)

    override fun hashCode(): Int = mimeType.hashCode() * 31 + bytes.contentHashCode()

    override fun toString(): String = "MimeData($mimeType, ${bytes.size} bytes)"

    public companion object {
        /** [text] as UTF-8 `text/plain`. */
        public fun text(text: String): MimeData = MimeData("text/plain", text.encodeToByteArray())

        /** Files and folders as a `text/uri-list` of `file://` URIs, which file managers take. */
        public fun files(paths: List<String>): MimeData =
            MimeData("text/uri-list", paths.joinToString("\r\n", postfix = "\r\n") { "file://" + encodePath(it) }.encodeToByteArray())

        // RFC 3986: what isn't unreserved or a '/' is percent-encoded, byte by byte.
        private fun encodePath(path: String): String = buildString {
            for (byte in path.encodeToByteArray()) {
                val c = byte.toInt() and 0xFF
                val ch = c.toChar()
                if (ch.isLetterOrDigit() && c < 0x80 || ch in "-._~/") append(ch) else append('%').append(c.toString(16).uppercase().padStart(2, '0'))
            }
        }
    }
}

/** Gives [items] to Raven as an array of `RDataItem` for the length of [block]: Raven copies them. */
internal inline fun <R> withDataItems(items: List<MimeData>, block: (CPointer<RDataItem>, Int) -> R): R {
    val pinned = items.map { it.bytes.pin() }
    try {
        return memScoped {
            val array = allocArray<RDataItem>(items.size.coerceAtLeast(1))
            items.forEachIndexed { i, item ->
                array[i].mime = item.mimeType.cstr.ptr
                array[i].data = if (item.bytes.isEmpty()) null else pinned[i].addressOf(0)
                array[i].size = item.bytes.size.toULong()
            }
            block(array, items.size)
        }
    } finally {
        pinned.forEach { it.unpin() }
    }
}
