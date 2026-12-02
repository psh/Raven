package raven.compose.foundation

import kotlin.time.Instant
import kotlinx.datetime.toInstant
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.LocalDateTime
import raven.cinterop.Rpdf_view_get_metadata
import raven.cinterop.Rpdf_view_show_outline_item
import raven.cinterop.Rpdf_view_get_outline_page
import raven.cinterop.Rpdf_view_get_outline_depth
import raven.cinterop.Rpdf_view_get_outline_title
import raven.cinterop.Rpdf_view_get_outline_count
import raven.cinterop.Rpdf_view_get_page_label
import raven.compose.ui.platform.LocalUriHandler
import raven.compose.ui.PdfLinkClicked
import androidx.compose.runtime.rememberUpdatedState
import raven.cinterop.R_PDF_FIND_WHOLE_WORD
import raven.cinterop.R_PDF_FIND_MATCH_CASE
import raven.cinterop.Rpdf_view_set_current_match
import raven.cinterop.Rpdf_view_get_match_page
import raven.cinterop.Rpdf_view_find
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.cinterop.FloatVar
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.convert
import kotlinx.cinterop.cstr
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.toKString
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import raven.cinterop.RPdfFit
import raven.cinterop.RPdfStatus
import raven.cinterop.R_PDF_EMPTY
import raven.cinterop.R_PDF_ERROR
import raven.cinterop.R_PDF_FIT_NONE
import raven.cinterop.R_PDF_FIT_PAGE
import raven.cinterop.R_PDF_FIT_WIDTH
import raven.cinterop.R_PDF_LOADED
import raven.cinterop.R_PDF_NEEDS_PASSWORD
import raven.cinterop.R_PDF_UNAVAILABLE
import raven.cinterop.R_TRUE
import raven.cinterop.R_WIDGET_PDF_VIEW
import raven.cinterop.Rid
import raven.cinterop.Rpdf_view_close
import raven.cinterop.Rpdf_view_get_fit
import raven.cinterop.Rpdf_view_get_page
import raven.cinterop.Rpdf_view_get_page_count
import raven.cinterop.Rpdf_view_get_page_size
import raven.cinterop.Rpdf_view_get_page_text
import raven.cinterop.Rpdf_view_get_status
import raven.cinterop.Rpdf_view_get_title
import raven.cinterop.Rpdf_view_get_zoom
import raven.cinterop.Rpdf_view_load_file
import raven.cinterop.Rpdf_view_load_memory
import raven.cinterop.Rpdf_view_set_fit
import raven.cinterop.Rpdf_view_set_page
import raven.cinterop.Rpdf_view_set_zoom
import raven.cinterop.Rwidget_is_valid
import raven.compose.ui.Modifier
import raven.compose.ui.PdfPageChanged
import raven.compose.ui.PdfZoomChanged
import raven.compose.ui.RavenWidget
import raven.compose.ui.WidgetDescriptor
import raven.compose.ui.WidgetFollower
import raven.compose.ui.bind
import raven.compose.ui.unit.DpSize
import raven.compose.ui.unit.dp

/** What a [PdfView] shows: a file, by its path, or a document's bytes. */
public sealed interface PdfSource {
    /** The file at [path]; two files are the same source when their paths are. */
    @Immutable
    public data class File(val path: String) : PdfSource

    /** A document in memory, copied by Raven; two are the same source only when they are the same array. */
    @Immutable
    public class Bytes(public val bytes: ByteArray) : PdfSource
}

/** How a [PdfView] sizes its pages: the widest page fills the [Width], the largest fits whole on the [Page], or a zoom of its own ([None]). */
public enum class PdfFit(internal val raven: RPdfFit) {
    Width(R_PDF_FIT_WIDTH),
    Page(R_PDF_FIT_PAGE),
    None(R_PDF_FIT_NONE),
}

/**
 * What a [PdfView] holds: no document ([None]), one shown ([Loaded]), one that needs its password,
 * or the one given is wrong ([NeedsPassword]), one that can't be read or isn't a PDF ([Unreadable]),
 * or a document while PDFium isn't installed ([NoPdfium]). Raven writes the last three in the view.
 */
public enum class PdfStatus(internal val raven: RPdfStatus) {
    None(R_PDF_EMPTY),
    Loaded(R_PDF_LOADED),
    NeedsPassword(R_PDF_NEEDS_PASSWORD),
    Unreadable(R_PDF_ERROR),
    NoPdfium(R_PDF_UNAVAILABLE),
}

private fun pdfFit(raven: RPdfFit) = PdfFit.entries.firstOrNull { it.raven == raven } ?: PdfFit.Width

private fun pdfStatus(raven: RPdfStatus) = PdfStatus.entries.firstOrNull { it.raven == raven } ?: PdfStatus.Unreadable

/** Logical units per point: 96 per inch, a point 1/72 inch. */
private const val UnitsPerPoint = 96f / 72f

/**
 * A [PdfView]'s document and view: [currentPage] (from 0) follows the user's scrolling, and
 * [scrollToPage] goes to a page; [pageCount], [title] and [status] are the document's; [fit] and
 * [zoom] follow the user (Ctrl + wheel, the keys, a pinch) and a fit's zoom as the view resizes,
 * and set them, a zoom making the fit [PdfFit.None] as Raven does. [pageSize] and [pageText] read
 * a page of the document shown. The page is put back once a document has loaded; a different
 * source starts at page 0, keeping the zoom and the fit. Remember it with [rememberPdfViewState],
 * which saves the page, the fit and the zoom.
 */
@Stable
public class PdfViewState(initialPage: Int = 0, fit: PdfFit = PdfFit.Width, zoom: Float = 1f) {
    init {
        require(initialPage >= 0) { "pages are counted from 0, not $initialPage" }
        require(zoom > 0f) { "a zoom is above 0, not $zoom" }
    }

    /** The current page, from 0: the one a third down the view. */
    public var currentPage: Int by mutableIntStateOf(initialPage)
        private set

    /** How many pages the document shown has; 0 without one. */
    public var pageCount: Int by mutableIntStateOf(0)
        private set

    /** The document's title, from its information; "" when it has none. */
    public var title: String by mutableStateOf("")
        private set

    public var status: PdfStatus by mutableStateOf(PdfStatus.None)
        private set

    private var fitValue by mutableStateOf(fit)
    private var zoomValue by mutableFloatStateOf(zoom)

    /**
     * How the pages are sized. Setting [PdfFit.None] keeps the zoom the pages show at; setting a fit,
     * [zoom] becomes the fit's once Raven has laid it out, a frame later.
     */
    public var fit: PdfFit
        get() = fitValue
        set(value) {
            fitValue = value
            view()?.let { Rpdf_view_set_fit(it, value.raven) }
        }

    /** The zoom the pages show at (1: their printed size), a fit's included. Setting one makes the fit [PdfFit.None]. */
    public var zoom: Float
        get() = zoomValue
        set(value) {
            require(value > 0f) { "a zoom is above 0, not $value" }
            zoomValue = value
            fitValue = PdfFit.None
            view()?.let { Rpdf_view_set_zoom(it, value) }
        }

    private var widget: Rid? = null

    /** The source the view last loaded, to tell a reload of it from a different one. */
    internal var source: PdfSource? = null
    internal var loaded = false

    private fun view(): Rid? = widget?.takeIf { Rwidget_is_valid(it) == R_TRUE }

    /** Goes to the top of [page], clamped to the pages; one asked for before the document has loaded is gone to once it has. */
    public suspend fun scrollToPage(page: Int) {
        val target = if (pageCount > 0) page.coerceIn(0, pageCount - 1) else page.coerceAtLeast(0)
        currentPage = target
        view()?.takeIf { pageCount > 0 }?.let { Rpdf_view_set_page(it, target) }
    }

    /** The size of [page] as it is printed, rotated as it is shown (96 logical units per inch); zero without it. */
    public fun pageSize(page: Int): DpSize {
        val view = view()?.takeIf { page in 0 until pageCount } ?: return DpSize(0.dp, 0.dp)
        return memScoped {
            val width = alloc<FloatVar>()
            val height = alloc<FloatVar>()
            Rpdf_view_get_page_size(view, page, width.ptr, height.ptr)
            DpSize((width.value * UnitsPerPoint).dp, (height.value * UnitsPerPoint).dp)
        }
    }

    /** The document's outline, a tree, read when it loads; empty without one. */
    public var outline: List<PdfOutlineItem> by mutableStateOf(emptyList())
        private set

    /** The document's information, read when it loads. */
    public var metadata: PdfMetadata by mutableStateOf(PdfMetadata())
        private set

    /** The label the document gives [page] ("iv", "A-1"), else its number from 1. */
    public fun pageLabel(page: Int): String {
        val view = view()?.takeIf { page in 0 until pageCount }
        val label = view?.let { Rpdf_view_get_page_label(it, page)?.toKString() }.orEmpty()
        return label.ifEmpty { "${page + 1}" }
    }

    /** Goes to the exact spot [item] points at. */
    public suspend fun scrollTo(item: PdfOutlineItem) {
        val view = view() ?: return
        if (item.index >= Rpdf_view_get_outline_count(view)) return
        Rpdf_view_show_outline_item(view, item.index)
        scrolled(Rpdf_view_get_page(view))
    }

    /** Reads the outline into a tree, by the items' depths, and the information. */
    private fun readDocument(view: Rid) {
        val count = Rpdf_view_get_outline_count(view)
        class Node(val title: String, val page: Int, val index: Int, val depth: Int) {
            val children = ArrayList<Node>()
            fun item(): PdfOutlineItem = PdfOutlineItem(title, page, children.map { it.item() }, index)
        }
        val roots = ArrayList<Node>()
        val path = ArrayList<Node>()
        for (i in 0 until count) {
            val node = Node(Rpdf_view_get_outline_title(view, i)?.toKString().orEmpty(), Rpdf_view_get_outline_page(view, i), i, Rpdf_view_get_outline_depth(view, i))
            while (path.isNotEmpty() && path.last().depth >= node.depth) path.removeAt(path.size - 1)
            if (path.isEmpty()) roots += node else path.last().children += node
            path += node
        }
        outline = roots.map { it.item() }
        fun meta(key: String) = if (status == PdfStatus.Loaded) Rpdf_view_get_metadata(view, key)?.toKString().orEmpty() else ""
        metadata = PdfMetadata(
            meta("Author"), meta("Subject"), meta("Keywords"), meta("Creator"), meta("Producer"),
            parsePdfDate(meta("CreationDate")), parsePdfDate(meta("ModDate")),
        )
    }

    /** How many matches the last [find] has; 0 without one. */
    public var matchCount: Int by mutableIntStateOf(0)
        private set

    /** The current match, from 0, -1 for none: drawn stronger, and scrolled to. */
    public var currentMatch: Int by mutableIntStateOf(-1)
        private set

    /**
     * Finds [query] in every page (Raven's find): every match is highlighted, and the first at or
     * after [currentPage] becomes current and is scrolled into view. An empty query clears them, as
     * a new source does. The query isn't saved with the state.
     */
    public suspend fun find(query: String, matchCase: Boolean = false, wholeWord: Boolean = false) {
        val view = view()?.takeIf { status == PdfStatus.Loaded }
        if (view == null) {
            clearMatches()
            return
        }
        var flags = 0u
        if (matchCase) flags = flags or R_PDF_FIND_MATCH_CASE.toUInt()
        if (wholeWord) flags = flags or R_PDF_FIND_WHOLE_WORD.toUInt()
        matchCount = Rpdf_view_find(view, query, flags)
        if (matchCount == 0) {
            currentMatch = -1
            return
        }
        val first = (0 until matchCount).firstOrNull { Rpdf_view_get_match_page(view, it) >= currentPage } ?: 0
        goToMatch(view, first)
    }

    /** Makes the next match current, after the last the first. */
    public suspend fun nextMatch() {
        val view = view() ?: return
        if (matchCount == 0) return
        goToMatch(view, (currentMatch + 1) % matchCount)
    }

    /** Makes the previous match current, before the first the last. */
    public suspend fun previousMatch() {
        val view = view() ?: return
        if (matchCount == 0) return
        goToMatch(view, if (currentMatch <= 0) matchCount - 1 else currentMatch - 1)
    }

    /** Forgets the matches. */
    public fun clearFind() {
        view()?.let { Rpdf_view_find(it, "", 0u) }
        clearMatches()
    }

    private fun goToMatch(view: Rid, index: Int) {
        Rpdf_view_set_current_match(view, index)
        currentMatch = index
        scrolled(Rpdf_view_get_page(view))
    }

    private fun clearMatches() {
        matchCount = 0
        currentMatch = -1
    }

    /** The text of [page], to search it or copy it; "" without it. */
    public fun pageText(page: Int): String {
        val view = view()?.takeIf { page in 0 until pageCount } ?: return ""
        return Rpdf_view_get_page_text(view, page)?.toKString().orEmpty()
    }

    /**
     * Prints the document shown, its password included, as [printPdf] does: the system's print
     * dialog unless [dialog] is false, [output] a file to write the job to. `Failed("no document")`
     * with nothing loaded.
     */
    public suspend fun print(title: String? = null, printer: String? = null, copies: Int = 1, dialog: Boolean = true, output: String? = null): PrintResult {
        val view = view()?.takeIf { status == PdfStatus.Loaded } ?: return PrintResult.Failed("no document")
        return printView(view, title, printer, copies, dialog, output)
    }

    internal fun attach(view: Rid): Boolean {
        if (widget != null && widget != view) {
            warnSecondScrollable("PdfViewState")
            return false
        }
        widget = view
        // The state's view of the pages before the document comes.
        if (fitValue == PdfFit.None) Rpdf_view_set_zoom(view, zoomValue) else Rpdf_view_set_fit(view, fitValue.raven)
        return true
    }

    internal fun detach(view: Rid) {
        if (widget != view) return
        widget = null
        loaded = false
    }

    /** Loads [source] (null: no document) with [password] into the view, putting the page back unless the source is a different one. */
    internal fun load(view: Rid, source: PdfSource?, password: String?) {
        val same = !loaded || source == this.source
        this.source = source
        loaded = true
        when (source) {
            null -> Rpdf_view_close(view)
            is PdfSource.File -> Rpdf_view_load_file(view, source.path, password)
            // (the bytes and the password both as C strings: see noStringConversion in raven.def)
            is PdfSource.Bytes -> memScoped {
                val secret = password?.cstr?.ptr
                source.bytes.usePinned { pinned ->
                    if (source.bytes.isEmpty()) Rpdf_view_load_memory(view, null, 0.convert(), secret)
                    else Rpdf_view_load_memory(view, pinned.addressOf(0), source.bytes.size.convert(), secret)
                }
            }
        }
        // Raven forgets the matches with the document.
        clearMatches()
        status = pdfStatus(Rpdf_view_get_status(view))
        pageCount = Rpdf_view_get_page_count(view)
        title = Rpdf_view_get_title(view)?.toKString().orEmpty()
        readDocument(view)
        val page = if (same) currentPage.coerceIn(0, (pageCount - 1).coerceAtLeast(0)) else 0
        if (pageCount > 0) Rpdf_view_set_page(view, page)
        currentPage = if (pageCount > 0) page else if (same) currentPage else 0
    }

    /** The user scrolled to [page]. */
    internal fun scrolled(page: Int) {
        if (page != currentPage) currentPage = page
    }

    /** The user zoomed or fitted the pages, or a fit gave a new zoom. */
    internal fun zoomed(zoom: Float, fit: RPdfFit) {
        if (zoom != zoomValue) zoomValue = zoom
        pdfFit(fit).let { if (it != fitValue) fitValue = it }
    }

    /** Once the frame is laid out: the zoom a fit gives, and the page, as Raven has them. */
    internal fun settle(view: Rid) {
        zoomed(Rpdf_view_get_zoom(view), Rpdf_view_get_fit(view))
        if (pageCount > 0) scrolled(Rpdf_view_get_page(view))
    }

    internal companion object {
        /** Saves the page, the fit and the zoom. */
        val Saver: Saver<PdfViewState, List<Any>> = Saver(
            save = { listOf(it.currentPage, it.fit.ordinal, it.zoom) },
            restore = { PdfViewState(it[0] as Int, PdfFit.entries[it[1] as Int], it[2] as Float) },
        )
    }
}

/** A [PdfViewState] at [initialPage] with [fit] and [zoom], saved and restored wherever saveable state is kept. */
@Composable
public fun rememberPdfViewState(initialPage: Int = 0, fit: PdfFit = PdfFit.Width, zoom: Float = 1f): PdfViewState =
    rememberSaveable(saver = PdfViewState.Saver) { PdfViewState(initialPage, fit, zoom) }

/** Points a [PdfViewState] at its view while the view's node holds it; reads the view as each frame settles. */
private class PdfFollower : WidgetFollower {
    private var widget: Rid? = null
    private var attached: PdfViewState? = null

    /** Whether [state] is this view's: false when another view holds it. */
    fun holds(state: PdfViewState) = attached === state

    var state: PdfViewState? = null
        set(value) {
            if (value === field) return
            widget?.let { view ->
                attached?.detach(view)
                attached = value?.takeIf { it.attach(view) }
            }
            field = value
        }

    override fun attach(widget: Rid) {
        this.widget = widget
        attached = state?.takeIf { it.attach(widget) }
    }

    override fun follow(widget: Rid) = Unit

    override fun settle(widget: Rid) {
        attached?.settle(widget)
    }

    override fun detach(widget: Rid) {
        attached?.detach(widget)
        attached = null
        this.widget = null
    }
}

private val PdfWidget = WidgetDescriptor("PdfView", R_WIDGET_PDF_VIEW, events = listOf(PdfPageChanged, PdfZoomChanged, PdfLinkClicked))

/** An item of a document's outline (its bookmarks): its title, the page it goes to (-1: nowhere in it), and the items under it. */
@Immutable
public class PdfOutlineItem internal constructor(
    public val title: String,
    public val page: Int,
    public val children: List<PdfOutlineItem>,
    /** Its place in Raven's flattened outline. */
    internal val index: Int,
) {
    override fun toString(): String = "PdfOutlineItem($title, page $page${if (children.isEmpty()) "" else ", ${children.size} under it"})"
}

/** A document's information. The dates are the document's own, null when absent or unreadable. */
@Immutable
public data class PdfMetadata(
    val author: String = "",
    val subject: String = "",
    val keywords: String = "",
    val creator: String = "",
    val producer: String = "",
    val created: Instant? = null,
    val modified: Instant? = null,
)

/** A PDF date ("D:20261115093000+01'00'", its tail optional) as an instant; null when it isn't one. */
internal fun parsePdfDate(text: String): Instant? {
    val match = Regex("""^(?:D:)?(\d{4})(\d{2})?(\d{2})?(\d{2})?(\d{2})?(\d{2})?([Zz+\-])?(\d{2})?'?(\d{2})?'?$""").matchEntire(text.trim()) ?: return null
    val g = match.groupValues
    fun part(i: Int, default: Int) = g[i].takeIf { it.isNotEmpty() }?.toInt() ?: default
    return try {
        val local = LocalDateTime(part(1, 0), part(2, 1), part(3, 1), part(4, 0), part(5, 0), part(6, 0))
        val sign = when (g[7]) { "-" -> -1; "+" -> 1; else -> 0 }
        val offset = if (sign == 0) UtcOffset.ZERO else UtcOffset(hours = sign * part(8, 0), minutes = sign * part(9, 0))
        local.toInstant(offset)
    } catch (_: IllegalArgumentException) {
        null
    }
}

/**
 * The pages of a PDF document over Raven's PdfView, drawn by PDFium when it is installed (see
 * [PdfStatus.NoPdfium]): [source] is a file or bytes, null for no document, loaded again when it
 * changes (a file compared by its path, bytes by the array) or when [password] does, which is how a
 * document that [PdfStatus.NeedsPassword] is opened. Raven scrolls the pages, zooms them (Ctrl +
 * wheel, Ctrl + = and -, Ctrl + 0 to fit the width, a pinch) and drags them; [state] follows it.
 * A click on a link inside the document goes to its place; one to a web page or a mail goes to
 * [onLinkClick], or with none, web and mail links open through `LocalUriHandler`.
 */
@Composable
public fun PdfView(
    source: PdfSource?,
    modifier: Modifier = Modifier,
    state: PdfViewState = rememberPdfViewState(),
    password: String? = null,
    onLinkClick: ((String) -> Unit)? = null,
) {
    val follower = remember { PdfFollower() }
    val uriHandler by rememberUpdatedState(LocalUriHandler.current)
    RavenWidget(PdfWidget, modifier, {
        bind(follower)
        set(state) { follower.state = it }
        // (a state another view holds isn't loaded into this one)
        set(Triple(state, source, password)) { (state, source, password) -> if (follower.holds(state)) state.load(widget, source, password) }
        bind({ page: Int -> state.scrolled(page) }, PdfPageChanged)
        bind({ zoom: Float, fit: RPdfFit -> state.zoomed(zoom, fit) }, PdfZoomChanged)
        // Raven's callback is always set, so the app decides; null opens web and mail links.
        bind({ uri: String ->
            if (onLinkClick != null) {
                onLinkClick(uri)
            } else if (uri.startsWith("http://") || uri.startsWith("https://") || uri.startsWith("mailto:")) {
                uriHandler.openUri(uri)
            }
        }, PdfLinkClicked)
    })
}
