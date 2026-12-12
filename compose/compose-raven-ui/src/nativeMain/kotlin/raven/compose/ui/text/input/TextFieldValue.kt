package raven.compose.ui.text.input

import androidx.compose.runtime.Immutable
import raven.compose.ui.text.TextRange
import raven.compose.ui.text.coerceIn

/**
 * A text field's text and its selection, as Compose's: [selection] is the caret where it is
 * collapsed. A field given one shows its selection, and reports the user's moves of the caret as
 * well as their edits (spec section 6, Text).
 */
@Immutable
public class TextFieldValue(text: String = "", selection: TextRange = TextRange.Zero) {
    public val text: String = text
    public val selection: TextRange = selection.coerceIn(0, text.length)

    public fun copy(text: String = this.text, selection: TextRange = this.selection): TextFieldValue = TextFieldValue(text, selection)

    override fun equals(other: Any?): Boolean = other is TextFieldValue && text == other.text && selection == other.selection

    override fun hashCode(): Int = text.hashCode() * 31 + selection.hashCode()

    override fun toString(): String = "TextFieldValue(text='$text', selection=$selection)"
}

/** The text before the selection, as Compose's (up to [maxChars] of it). */
public fun TextFieldValue.getTextBeforeSelection(maxChars: Int): String = text.substring((selection.min - maxChars).coerceAtLeast(0), selection.min)

/** The text after the selection, as Compose's (up to [maxChars] of it). */
public fun TextFieldValue.getTextAfterSelection(maxChars: Int): String = text.substring(selection.max, (selection.max + maxChars).coerceAtMost(text.length))

/** The selected text, as Compose's. */
public fun TextFieldValue.getSelectedText(): String = text.substring(selection.min, selection.max)
