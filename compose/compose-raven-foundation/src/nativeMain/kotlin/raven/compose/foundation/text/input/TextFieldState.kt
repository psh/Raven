package raven.compose.foundation.text.input

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import raven.compose.ui.text.TextRange
import raven.compose.ui.text.coerceIn
import raven.compose.ui.text.input.TextFieldValue

/**
 * A text field's text and selection, as Compose's: snapshot state, so what reads [text] or
 * [selection] follows the user's typing and moves, changed by the app through [edit]. A field
 * given one (`TextField(state)`, `BasicTextField(state)`) shows it and writes into it.
 */
@Stable
public class TextFieldState(initialText: String = "", initialSelection: TextRange = TextRange(initialText.length)) {
    private var value by mutableStateOf(TextFieldValue(initialText, initialSelection))

    /** The text, as the field shows it. */
    public val text: CharSequence get() = value.text

    /** The selection, the caret where it is collapsed. */
    public val selection: TextRange get() = value.selection

    /** Changes the text and the selection through a [TextFieldBuffer], applied once [block] returns. */
    public inline fun edit(block: TextFieldBuffer.() -> Unit) {
        val buffer = startEdit()
        buffer.block()
        commitEdit(buffer)
    }

    @PublishedApi
    internal fun startEdit(): TextFieldBuffer = TextFieldBuffer(value.text, value.selection)

    @PublishedApi
    internal fun commitEdit(buffer: TextFieldBuffer) {
        value = TextFieldValue(buffer.toString(), buffer.selection)
    }

    /** The field's view of it, and what the field reports back. */
    internal var fieldValue: TextFieldValue
        get() = value
        set(new) {
            value = new
        }

    override fun toString(): String = "TextFieldState(text=\"$text\", selection=$selection)"

    public companion object {
        /** Saves the text and the selection. */
        public val Saver: Saver<TextFieldState, Any> = Saver(
            save = { listOf(it.text.toString(), it.selection.start, it.selection.end) },
            restore = {
                val saved = it as List<*>
                TextFieldState(saved[0] as String, TextRange(saved[1] as Int, saved[2] as Int))
            },
        )
    }
}

/**
 * A copy of a [TextFieldState]'s text being edited, as Compose's: what [TextFieldState.edit]'s block
 * changes, with a [selection] that follows the changes.
 */
public class TextFieldBuffer internal constructor(text: String, selection: TextRange) : CharSequence, Appendable {
    private val builder = StringBuilder(text)

    /** The selection, kept within the text. */
    public var selection: TextRange = selection.coerceIn(0, text.length)
        set(value) {
            field = value.coerceIn(0, builder.length)
        }

    override val length: Int get() = builder.length

    override fun get(index: Int): Char = builder[index]

    override fun subSequence(startIndex: Int, endIndex: Int): CharSequence = builder.subSequence(startIndex, endIndex)

    override fun toString(): String = builder.toString()

    /** The text as it is now. */
    public fun asCharSequence(): CharSequence = builder

    /** Replaces [start] to [end] with [text]; a selection after it moves with it. */
    public fun replace(start: Int, end: Int, text: CharSequence) {
        val from = minOf(start, end).coerceIn(0, builder.length)
        val to = maxOf(start, end).coerceIn(0, builder.length)
        builder.setRange(from, to, text.toString())
        val shift = text.length - (to - from)
        fun moved(offset: Int): Int = when {
            offset >= to -> offset + shift
            offset > from -> from + text.length
            else -> offset
        }
        selection = TextRange(moved(selection.start), moved(selection.end))
    }

    /** Inserts [text] at [index]. */
    public fun insert(index: Int, text: CharSequence): Unit = replace(index, index, text)

    /** Deletes [start] to [end]. */
    public fun delete(start: Int, end: Int): Unit = replace(start, end, "")

    override fun append(value: Char): TextFieldBuffer = apply { replace(length, length, value.toString()) }

    override fun append(value: CharSequence?): TextFieldBuffer = apply { replace(length, length, value ?: "null") }

    override fun append(value: CharSequence?, startIndex: Int, endIndex: Int): TextFieldBuffer =
        apply { replace(length, length, (value ?: "null").subSequence(startIndex, endIndex)) }

    /** Puts the caret at the end. */
    public fun placeCursorAtEnd() {
        selection = TextRange(length)
    }

    /** Puts the caret before the character at [index]. */
    public fun placeCursorBeforeCharAt(index: Int) {
        selection = TextRange(index)
    }

    /** Puts the caret after the character at [index]. */
    public fun placeCursorAfterCharAt(index: Int) {
        selection = TextRange(index + 1)
    }

    /** Selects the whole text. */
    public fun selectAll() {
        selection = TextRange(0, length)
    }

    /** Whether the text is the same as [text]. */
    public fun contentEquals(text: CharSequence): Boolean = builder.toString() == text.toString()
}

/** Replaces the text with [text], the caret at its end. */
public fun TextFieldState.setTextAndPlaceCursorAtEnd(text: String): Unit = edit {
    replace(0, length, text)
    placeCursorAtEnd()
}

/** Replaces the text with [text], all of it selected. */
public fun TextFieldState.setTextAndSelectAll(text: String): Unit = edit {
    replace(0, length, text)
    selectAll()
}

/** Empties the text. */
public fun TextFieldState.clearText(): Unit = edit {
    delete(0, length)
    placeCursorAtEnd()
}

/** A [TextFieldState] with [initialText], the caret as [initialSelection] says, saved and restored. */
@Composable
public fun rememberTextFieldState(initialText: String = "", initialSelection: TextRange = TextRange(initialText.length)): TextFieldState =
    rememberSaveable(saver = TextFieldState.Saver) { TextFieldState(initialText, initialSelection) }

/**
 * How many lines a field shows, as Compose's: compose-raven's fields are single-line, so only
 * [SingleLine] is taken (a `CodeEditor` edits several lines).
 */
public sealed interface TextFieldLineLimits {
    public data object SingleLine : TextFieldLineLimits

    public class MultiLine(public val minHeightInLines: Int = 1, public val maxHeightInLines: Int = Int.MAX_VALUE) : TextFieldLineLimits

    public companion object {
        public val Default: TextFieldLineLimits = MultiLine()
    }
}

/** What a `BasicTextField(state)` draws around its field, as Compose's `TextFieldDecorator`. */
public fun interface TextFieldDecorator {
    @Composable
    public fun Decoration(innerTextField: @Composable () -> Unit)
}
