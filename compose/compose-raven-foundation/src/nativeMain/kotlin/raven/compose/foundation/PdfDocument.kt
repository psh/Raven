@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.foundation

import raven.native.toRavenString
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.CPointerVar
import raven.cinterop.Rerror_get_last
import raven.cinterop.R_PDF_PRINT_CANCELLED
import raven.cinterop.R_PDF_PRINT_SENT
import raven.cinterop.Rpdf_print_get_last_result
import kotlinx.cinterop.CValuesRef
import kotlinx.cinterop.IntVar
import kotlinx.cinterop.MemScope
import kotlinx.cinterop.ULongVar
import kotlinx.cinterop.UByteVar
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.convert
import kotlinx.cinterop.cstr
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.readBytes
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import raven.cinterop.RPdfPrintDesc
import raven.cinterop.R_HALIGN_CENTER
import raven.cinterop.R_HALIGN_LEFT
import raven.cinterop.R_HALIGN_RIGHT
import raven.cinterop.R_INVALID_ID
import raven.cinterop.R_PDF_FILL
import raven.cinterop.R_PDF_PRINT_NO_DIALOG
import raven.cinterop.R_PDF_STROKE
import raven.cinterop.R_PDF_TEXT_BOLD
import raven.cinterop.R_PDF_TEXT_ITALIC
import raven.cinterop.R_PDF_TEXT_UNDERLINE
import raven.cinterop.R_TRUE
import raven.cinterop.Rid
import raven.cinterop.Rimage_decode
import raven.cinterop.Rpixels_free
import raven.cinterop.Rmemory_free
import raven.cinterop.Rpdf_document_add_font
import raven.cinterop.Rpdf_document_add_page
import raven.cinterop.Rpdf_document_create
import raven.cinterop.Rpdf_document_delete
import raven.cinterop.Rpdf_document_draw_ellipse
import raven.cinterop.Rpdf_document_draw_image
import raven.cinterop.Rpdf_document_draw_line
import raven.cinterop.Rpdf_document_draw_paragraph
import raven.cinterop.Rpdf_document_draw_rect
import raven.cinterop.Rpdf_document_draw_text
import raven.cinterop.Rpdf_document_draw_window
import raven.cinterop.Rpdf_document_get_line_height
import raven.cinterop.Rpdf_document_measure_text
import raven.cinterop.Rpdf_document_save_memory
import raven.cinterop.Rpdf_document_set_author
import raven.cinterop.Rpdf_document_set_fill_color
import raven.cinterop.Rpdf_document_set_font
import raven.cinterop.Rpdf_document_set_line_width
import raven.cinterop.Rpdf_document_set_stroke_color
import raven.cinterop.Rpdf_document_set_subject
import raven.cinterop.Rpdf_document_set_title
import raven.cinterop.Rpdf_print
import raven.cinterop.Rpdf_print_file
import raven.cinterop.Rpdf_view_print
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.activeWindow
import raven.compose.ui.awaitNativeDialog
import raven.compose.ui.graphics.Color
import raven.compose.ui.text.TextAlign

/** A font of a PDF document: Raven's [Sans] (Roboto) and [Mono] (Roboto Mono), or one [PdfDocumentScope.addFont] embedded. */
public class PdfFont internal constructor(internal val id: Int) {
    public companion object {
        public val Sans: PdfFont = PdfFont(0)
        public val Mono: PdfFont = PdfFont(1)
    }
}

@DslMarker
public annotation class PdfDsl

/** What [buildPdf]'s block writes: pages, and fonts to embed. */
@PdfDsl
public class PdfDocumentScope internal constructor(private val document: Rid) {
    /** Adds a page of [width] by [height] points (A4 by default; US Letter is 612 by 792) and draws [content] on it. */
    public fun page(width: Float = 595.28f, height: Float = 841.89f, content: PdfPageScope.() -> Unit) {
        require(Rpdf_document_add_page(document, width, height) >= 0) { "a page of $width x $height points can't be made" }
        PdfPageScope(document).content()
    }

    /** Embeds the TrueType font [bytes] (a .ttf) in the document, for scripts Raven's fonts lack. */
    public fun addFont(bytes: ByteArray): PdfFont {
        require(bytes.isNotEmpty()) { "a font has bytes" }
        val id = bytes.usePinned { Rpdf_document_add_font(document, it.addressOf(0), bytes.size.convert()) }
        require(id >= 0) { "not a TrueType font" }
        return PdfFont(id)
    }
}

/**
 * A page of [buildPdf]'s document: shapes, text and pictures, in points from its top-left corner,
 * y going down. Shapes are filled with [fillColor] and outlined with [strokeColor] at [lineWidth];
 * text is drawn in [fillColor] in the [font] set last.
 */
@PdfDsl
public class PdfPageScope internal constructor(private val document: Rid) {
    public var fillColor: Color = Color.Black
        set(value) {
            field = value
            Rpdf_document_set_fill_color(document, value.red, value.green, value.blue, value.alpha)
        }

    public var strokeColor: Color = Color.Black
        set(value) {
            field = value
            Rpdf_document_set_stroke_color(document, value.red, value.green, value.blue, value.alpha)
        }

    /** The width of lines and outlines, in points (1 by default). */
    public var lineWidth: Float = 1f
        set(value) {
            field = value
            Rpdf_document_set_line_width(document, value)
        }

    private fun paint(fill: Boolean, stroke: Boolean): UInt = (if (fill) R_PDF_FILL else 0u) or (if (stroke) R_PDF_STROKE else 0u)

    /** A rectangle, its corners rounded by [radius]. */
    public fun rect(x: Float, y: Float, width: Float, height: Float, radius: Float = 0f, fill: Boolean = true, stroke: Boolean = false): Unit =
        Rpdf_document_draw_rect(document, x, y, width, height, radius, paint(fill, stroke))

    /** The ellipse inside a rectangle. */
    public fun ellipse(x: Float, y: Float, width: Float, height: Float, fill: Boolean = true, stroke: Boolean = false): Unit =
        Rpdf_document_draw_ellipse(document, x, y, width, height, paint(fill, stroke))

    /** A line in [strokeColor]. */
    public fun line(x1: Float, y1: Float, x2: Float, y2: Float): Unit = Rpdf_document_draw_line(document, x1, y1, x2, y2)

    /** The font of the text drawn next, [size] in points. */
    public fun font(font: PdfFont = PdfFont.Sans, size: Float = 12f, bold: Boolean = false, italic: Boolean = false, underline: Boolean = false) {
        val style = (if (bold) R_PDF_TEXT_BOLD else 0u) or (if (italic) R_PDF_TEXT_ITALIC else 0u) or (if (underline) R_PDF_TEXT_UNDERLINE else 0u)
        Rpdf_document_set_font(document, font.id, size, style)
    }

    /** [text], the top of its first line at [y] ('\n' starts a line below); returns where it ends, the x after its widest line. */
    public fun text(x: Float, y: Float, text: String): Float = x + Rpdf_document_draw_text(document, x, y, text)

    /** [text] wrapped at its spaces to fit [width], each line placed by [align]; returns where it ends, the y under it. */
    public fun paragraph(x: Float, y: Float, width: Float, text: String, align: TextAlign = TextAlign.Start): Float {
        val raven = when (align) {
            TextAlign.Center -> R_HALIGN_CENTER
            TextAlign.Right, TextAlign.End -> R_HALIGN_RIGHT
            else -> R_HALIGN_LEFT
        }
        return y + Rpdf_document_draw_paragraph(document, x, y, width, text, raven)
    }

    /** The width of [text] in the current font, in points (of its widest line). */
    public fun measureText(text: String): Float = Rpdf_document_measure_text(document, text)

    /** The distance between two lines of text in the current font. */
    public val lineHeight: Float get() = Rpdf_document_get_line_height(document)

    /**
     * A picture of straight RGBA pixels, [pixelsWidth] by [pixelsHeight], stretched over a
     * rectangle; a [width] or [height] of 0 keeps its proportions, both 0 are 96 pixels per inch.
     */
    public fun image(x: Float, y: Float, width: Float, height: Float, rgba: ByteArray, pixelsWidth: Int, pixelsHeight: Int) {
        require(pixelsWidth > 0 && pixelsHeight > 0 && rgba.size == pixelsWidth * pixelsHeight * 4) {
            "$pixelsWidth x $pixelsHeight pixels are ${pixelsWidth * pixelsHeight * 4} bytes of RGBA, not ${rgba.size}"
        }
        rgba.usePinned { Rpdf_document_draw_image(document, x, y, width, height, it.addressOf(0).reinterpret(), pixelsWidth, pixelsHeight) }
    }

    /** A picture from an image file's [bytes] (PNG, JPEG, ...), decoded by Raven, as [image] of its pixels draws it. */
    public fun image(x: Float, y: Float, width: Float, height: Float, bytes: ByteArray) {
        require(bytes.isNotEmpty()) { "an image has bytes" }
        memScoped {
            val w = alloc<IntVar>()
            val h = alloc<IntVar>()
            val pixels = bytes.usePinned { Rimage_decode(it.addressOf(0), bytes.size.convert(), w.ptr, h.ptr) }
                ?: throw IllegalArgumentException("not an image Raven can decode")
            try {
                Rpdf_document_draw_image(document, x, y, width, height, pixels, w.value, h.value)
            } finally {
                Rpixels_free(pixels)
            }
        }
    }

    /**
     * What the active window shows, captured, as a picture: a report of the screen. A [width] and
     * [height] of 0 are the size it has on the screen. Returns false when it can't be captured.
     */
    public fun window(x: Float = 0f, y: Float = 0f, width: Float = 0f, height: Float = 0f): Boolean =
        Rpdf_document_draw_window(document, activeWindow(), x, y, width, height) == R_TRUE
}

/**
 * A PDF document written by [content], returned as its bytes: [PdfSource.Bytes] shows them,
 * [printPdf] prints them, a file saves them. It runs at once, on the UI thread; [title], [author]
 * and [subject] are its information, shown by readers. There is no document to close.
 */
public fun buildPdf(title: String = "", author: String = "", subject: String = "", content: PdfDocumentScope.() -> Unit): ByteArray {
    val document = Rpdf_document_create()
    check(document != R_INVALID_ID) { "Raven made no PDF document" }
    try {
        if (title.isNotEmpty()) Rpdf_document_set_title(document, title)
        if (author.isNotEmpty()) Rpdf_document_set_author(document, author)
        if (subject.isNotEmpty()) Rpdf_document_set_subject(document, subject)
        PdfDocumentScope(document).content()
        return memScoped {
            val size = alloc<ULongVar>()
            val data = checkNotNull(Rpdf_document_save_memory(document, size.ptr)) { "Raven couldn't write the document" }
            try {
                data.readBytes(size.value.toInt())
            } finally {
                Rmemory_free(data)
            }
        }
    } finally {
        Rpdf_document_delete(document)
    }
}

/** Raven's print description, in [scope]: every field the caller gave, the rest left to Raven. */
private fun MemScope.printDesc(window: Rid, title: String?, printer: String?, copies: Int, dialog: Boolean, output: String?, password: String?): RPdfPrintDesc {
    require(copies >= 1) { "at least one copy, not $copies" }
    return alloc<RPdfPrintDesc>().apply {
        this.window = window
        this.title = title?.cstr?.getPointer(this@printDesc)
        this.printer = printer?.cstr?.getPointer(this@printDesc)
        this.copies = copies
        this.flags = if (dialog) 0u else R_PDF_PRINT_NO_DIALOG
        this.output = output?.cstr?.getPointer(this@printDesc)
        this.password = password?.cstr?.getPointer(this@printDesc)
    }
}

/** How a print ended: [printPdf]'s and [PdfViewState.print]'s answer. */
public sealed interface PrintResult {
    /** Handed to the print system (or written to the output file). */
    public data object Sent : PrintResult

    /** The user cancelled the print dialog. */
    public data object Cancelled : PrintResult

    /** It could not print: [message] says why, as Raven does. */
    public data class Failed(val message: String) : PrintResult
}

/** The result of the print that just ran, from Raven (`Rpdf_print_get_last_result`, its error's detail). */
internal fun lastPrintResult(): PrintResult = when (Rpdf_print_get_last_result()) {
    R_PDF_PRINT_SENT -> PrintResult.Sent
    R_PDF_PRINT_CANCELLED -> PrintResult.Cancelled
    else -> PrintResult.Failed(
        memScoped {
            val text = alloc<CPointerVar<ByteVar>>()
            Rerror_get_last(text.ptr, null)
            text.value.toRavenString()
        }.ifEmpty { "the document could not be printed" },
    )
}

/**
 * Prints the PDF document [source] with the system's print dialog (macOS's panel, Windows' dialog,
 * Raven's own over CUPS elsewhere), Compose drawing on behind it, and tells how it ended: sent,
 * cancelled, or failed with Raven's reason. [title] names the job, [printer] chooses one, [copies]
 * how many; [dialog] false prints at once; [output] writes the job to a file instead (on macOS a PDF
 * the print system makes; elsewhere the document itself). [password] opens a protected one.
 */
public suspend fun printPdf(
    source: PdfSource,
    title: String? = null,
    printer: String? = null,
    copies: Int = 1,
    dialog: Boolean = true,
    output: String? = null,
    password: String? = null,
): PrintResult = awaitNativeDialog { window ->
    memScoped {
        val desc = printDesc(window, title, printer, copies, dialog, output, password)
        when (source) {
            is PdfSource.File -> Rpdf_print_file(desc.ptr, source.path)
            is PdfSource.Bytes -> source.bytes.usePinned {
                // (no bytes: Raven says it isn't a PDF)
                Rpdf_print(desc.ptr, if (source.bytes.isEmpty()) null else it.addressOf(0), source.bytes.size.convert())
            }
        }
        lastPrintResult()
    }
}

/** Prints what [view] shows, its password included, as [printPdf] does. */
internal suspend fun printView(view: Rid, title: String?, printer: String?, copies: Int, dialog: Boolean, output: String?): PrintResult =
    awaitNativeDialog { window ->
        memScoped {
            Rpdf_view_print(view, printDesc(window, title, printer, copies, dialog, output, null).ptr)
            lastPrintResult()
        }
    }
