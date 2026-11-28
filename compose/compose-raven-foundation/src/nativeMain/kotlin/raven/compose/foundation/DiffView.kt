package raven.compose.foundation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.cinterop.toKString
import raven.cinterop.RDiffSide
import raven.cinterop.RDiffViewMode
import raven.cinterop.R_DIFF_IGNORE_CASE
import raven.cinterop.R_DIFF_IGNORE_SPACE
import raven.cinterop.R_DIFF_IGNORE_TRAILING_SPACE
import raven.cinterop.R_DIFF_LEFT
import raven.cinterop.R_DIFF_RIGHT
import raven.cinterop.R_DIFF_VIEW_SPLIT
import raven.cinterop.R_DIFF_VIEW_UNIFIED
import raven.cinterop.R_FALSE
import raven.cinterop.R_TRUE
import raven.cinterop.R_WIDGET_DIFF_VIEW
import raven.cinterop.Rdiff_count_changes
import raven.cinterop.Rdiff_unified
import raven.cinterop.Rdiff_view_add_annotation
import raven.cinterop.Rdiff_view_clear_annotations
import raven.cinterop.Rdiff_view_get_change_count
import raven.cinterop.Rdiff_view_get_current_change
import raven.cinterop.Rdiff_view_get_selected_text
import raven.cinterop.Rdiff_view_go_to_change
import raven.cinterop.Rdiff_view_load_files
import raven.cinterop.Rdiff_view_next_change
import raven.cinterop.Rdiff_view_prev_change
import raven.cinterop.Rdiff_view_set_context
import raven.cinterop.Rdiff_view_set_flags
import raven.cinterop.Rdiff_view_set_language
import raven.cinterop.Rdiff_view_set_line_numbers
import raven.cinterop.Rdiff_view_set_mode
import raven.cinterop.Rdiff_view_set_names
import raven.cinterop.Rdiff_view_set_patch
import raven.cinterop.Rdiff_view_set_texts
import raven.cinterop.Rdiff_view_set_word_diff
import raven.cinterop.Rid
import raven.cinterop.Rmemory_free
import raven.cinterop.Rwidget_is_valid
import raven.compose.ui.DiffLineClicked
import raven.compose.ui.Modifier
import raven.compose.ui.Property
import raven.compose.ui.RavenWidget
import raven.compose.ui.WidgetDescriptor
import raven.compose.ui.WidgetFollower
import raven.compose.ui.bind

/** What a [DiffView] compares, compared by value: a changed one compares again. */
public sealed interface DiffContent {
    /** Two texts, with the names shown over them (their extension choosing the colours of the code). */
    @Immutable
    public data class Texts(val left: String, val right: String, val leftName: String = "", val rightName: String = "") : DiffContent

    /**
     * Two files, read by Raven, shown under [leftName] and [rightName] (empty: their paths); one that
     * can't be read is compared as empty.
     */
    @Immutable
    public data class Files(val leftPath: String, val rightPath: String, val leftName: String = "", val rightName: String = "") : DiffContent

    /** A unified diff (`git diff`, `diff -u`): each file under its names, each hunk under its header. */
    @Immutable
    public data class Patch(val text: String) : DiffContent
}

/** One column, the removed lines then the added ones ([Unified]), or both texts side by side ([Split]). */
public enum class DiffMode(internal val raven: RDiffViewMode) {
    Unified(R_DIFF_VIEW_UNIFIED),
    Split(R_DIFF_VIEW_SPLIT),
}

/** The text before ([Left]: the old one, the lines removed) or after ([Right]: the new one, the lines added). */
public enum class DiffSide(internal val raven: RDiffSide) {
    Left(R_DIFF_LEFT),
    Right(R_DIFF_RIGHT),
}

/** The spaces that don't count when lines are compared: none, those at the ends of lines ([Trailing]), or every one ([All]). */
public enum class DiffWhitespace(internal val flags: UInt) {
    None(0u),
    Trailing(R_DIFF_IGNORE_TRAILING_SPACE),
    All(R_DIFF_IGNORE_SPACE),
}

/** A short note under [line] (from 1) of [side]: a review comment, an error; never folded away. */
@Immutable
public data class DiffAnnotation(val side: DiffSide, val line: Int, val text: String)

private fun diffFlags(whitespace: DiffWhitespace, ignoreCase: Boolean): UInt = whitespace.flags or (if (ignoreCase) R_DIFF_IGNORE_CASE else 0u)

/**
 * A [DiffView]'s changes: [changeCount] and [currentChange] (from 0, -1 before one is gone to),
 * which follows [goToChange], [nextChange] and [previousChange], F7 and Shift + F7 in the view,
 * and each new comparison; not the user's scrolling, which Raven doesn't report. [selectedText] is
 * what the user selected. Remember it with [rememberDiffViewState].
 */
@Stable
public class DiffViewState {
    /** The changes: runs of lines removed and / or added. */
    public var changeCount: Int by mutableIntStateOf(0)
        private set

    /** The change gone to last, from 0; -1 before one is. */
    public var currentChange: Int by mutableIntStateOf(-1)
        private set

    private var widget: Rid? = null

    private fun view(): Rid? = widget?.takeIf { Rwidget_is_valid(it) == R_TRUE }

    /** Scrolls to [change] (from 0) and makes it the current one. */
    public fun goToChange(change: Int) {
        require(change in 0 until changeCount) { "there is no change $change of $changeCount" }
        view()?.let {
            Rdiff_view_go_to_change(it, change)
            read(it)
        }
    }

    /** Goes to the next change (the first before any), and returns it; -1 when there is none. */
    public fun nextChange(): Int = view()?.let { Rdiff_view_next_change(it).also { _ -> read(it) } } ?: -1

    /** Goes to the change before (the last before any), and returns it; -1 when there is none. */
    public fun previousChange(): Int = view()?.let { Rdiff_view_prev_change(it).also { _ -> read(it) } } ?: -1

    /** The text the user selected, one line after another; "" when none. */
    public val selectedText: String
        get() = view()?.let { Rdiff_view_get_selected_text(it)?.toKString() }.orEmpty()

    internal fun attach(view: Rid): Boolean {
        if (widget != null && widget != view) {
            warnSecondScrollable("DiffViewState")
            return false
        }
        widget = view
        read(view)
        return true
    }

    internal fun detach(view: Rid) {
        if (widget == view) widget = null
    }

    /** The count and the current change, as Raven has them now. */
    internal fun read(view: Rid) {
        Rdiff_view_get_change_count(view).let { if (it != changeCount) changeCount = it }
        Rdiff_view_get_current_change(view).let { if (it != currentChange) currentChange = it }
    }
}

/** A [DiffViewState]. */
@Composable
public fun rememberDiffViewState(): DiffViewState = remember { DiffViewState() }

/** Points a [DiffViewState] at its view while the view's node holds it; reads it as each frame settles. */
private class DiffFollower : WidgetFollower {
    private var widget: Rid? = null
    private var attached: DiffViewState? = null

    var state: DiffViewState? = null
        set(value) {
            if (value === field) return
            widget?.let { view ->
                attached?.detach(view)
                attached = value?.takeIf { it.attach(view) }
            }
            field = value
        }

    /** After the comparison changed: the state's count and current change again. */
    fun compared() {
        widget?.let { attached?.read(it) }
    }

    override fun attach(widget: Rid) {
        this.widget = widget
        attached = state?.takeIf { it.attach(widget) }
    }

    override fun follow(widget: Rid) = Unit

    // F7 and Shift + F7 move the current change without a callback.
    override fun settle(widget: Rid) {
        attached?.read(widget)
    }

    override fun detach(widget: Rid) {
        attached?.detach(widget)
        attached = null
        this.widget = null
    }
}

private val DiffWidget = WidgetDescriptor("DiffView", R_WIDGET_DIFF_VIEW, events = listOf(DiffLineClicked))

private fun Boolean.toRaven() = if (this) R_TRUE else R_FALSE

private val Mode = Property<DiffMode> { widget, mode -> Rdiff_view_set_mode(widget, mode.raven) }
private val Context = Property<Int> { widget, lines -> Rdiff_view_set_context(widget, lines) }
private val Flags = Property<UInt> { widget, flags -> Rdiff_view_set_flags(widget, flags) }
private val WordDiff = Property<Boolean> { widget, enabled -> Rdiff_view_set_word_diff(widget, enabled.toRaven()) }
private val LineNumbers = Property<Boolean> { widget, visible -> Rdiff_view_set_line_numbers(widget, visible.toRaven()) }
private val Language = Property<String?> { widget, language -> Rdiff_view_set_language(widget, language) }

private val Annotations = Property<List<DiffAnnotation>> { widget, annotations ->
    Rdiff_view_clear_annotations(widget)
    annotations.forEach { Rdiff_view_add_annotation(widget, it.side.raven, it.line, it.text) }
}

/** Raven's comparison of [content]: names first (a file's path unless it is given one), then the texts or the patch. */
private fun compare(widget: Rid, content: DiffContent) {
    when (content) {
        is DiffContent.Texts -> {
            Rdiff_view_set_names(widget, content.leftName, content.rightName)
            Rdiff_view_set_texts(widget, content.left, content.right)
        }
        is DiffContent.Files -> {
            Rdiff_view_set_names(widget, content.leftName.ifEmpty { content.leftPath }, content.rightName.ifEmpty { content.rightPath })
            Rdiff_view_load_files(widget, content.leftPath, content.rightPath)
        }
        is DiffContent.Patch -> Rdiff_view_set_patch(widget, content.text)
    }
}

/**
 * The differences of [content] over Raven's DiffView: in one column or side by side ([mode]), the
 * unchanged lines folded away but [context] around each change (-1: every line; a click on a fold
 * shows it), compared with [whitespace] and [ignoreCase], the words that changed in a line marked
 * ([wordDiff]), the [lineNumbers] shown, the code coloured as [language] (null: from the names'
 * extension; "None" for plain text). [annotations] are the app's notes under lines; [onLineClick]
 * is told of a click on a line or its number. The text can be selected and copied; F7 and Shift +
 * F7 go to the next and previous change. [state] counts the changes and moves between them.
 */
@Composable
public fun DiffView(
    content: DiffContent,
    modifier: Modifier = Modifier,
    state: DiffViewState = rememberDiffViewState(),
    mode: DiffMode = DiffMode.Unified,
    context: Int = 3,
    whitespace: DiffWhitespace = DiffWhitespace.None,
    ignoreCase: Boolean = false,
    wordDiff: Boolean = true,
    lineNumbers: Boolean = true,
    language: String? = null,
    annotations: List<DiffAnnotation> = emptyList(),
    onLineClick: (side: DiffSide, line: Int, inGutter: Boolean) -> Unit = { _, _, _ -> },
) {
    val follower = remember { DiffFollower() }
    RavenWidget(DiffWidget, modifier, {
        bind(follower)
        set(state) { follower.state = it }
        bind(diffFlags(whitespace, ignoreCase), Flags)
        set(content) {
            compare(widget, it)
            follower.compared()
        }
        bind(mode, Mode)
        bind(context, Context)
        bind(wordDiff, WordDiff)
        bind(lineNumbers, LineNumbers)
        bind(language, Language)
        bind(annotations, Annotations)
        bind({ side: RDiffSide, line: Int, inGutter: Boolean ->
            onLineClick(if (side == R_DIFF_LEFT) DiffSide.Left else DiffSide.Right, line, inGutter)
        }, DiffLineClicked)
    })
}

/**
 * The differences between [left] and [right] as a unified diff (the format of `diff -u` and `git
 * diff`), with [context] unchanged lines around each change, [leftName] and [rightName] after `---`
 * and `+++` ("a" and "b" when empty); "" when the texts are the same. It touches no view: any thread.
 */
public fun unifiedDiff(
    left: String,
    right: String,
    leftName: String = "",
    rightName: String = "",
    context: Int = 3,
    whitespace: DiffWhitespace = DiffWhitespace.None,
    ignoreCase: Boolean = false,
): String {
    val patch = Rdiff_unified(left, right, leftName.ifEmpty { null }, rightName.ifEmpty { null }, context, diffFlags(whitespace, ignoreCase), null)
        ?: return ""
    return try {
        patch.toKString()
    } finally {
        Rmemory_free(patch)
    }
}

/** How many changes (runs of lines removed and / or added) there are between [left] and [right]. Any thread. */
public fun countChanges(left: String, right: String, whitespace: DiffWhitespace = DiffWhitespace.None, ignoreCase: Boolean = false): Int =
    Rdiff_count_changes(left, right, diffFlags(whitespace, ignoreCase))
