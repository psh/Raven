package raven.compose.foundation.text

import raven.compose.ui.text.input.ImeAction
import raven.compose.ui.text.input.KeyboardCapitalization
import raven.compose.ui.text.input.KeyboardType

/**
 * How a field takes its text, as Compose's: [keyboardType] is Raven's input type (a password type
 * hides the text), [imeAction] its return key and the [KeyboardActions] callback Enter runs, and
 * [autoCorrectEnabled] its spell checking (null leaves the field's own). [capitalization] is taken
 * and ignored: Raven has none.
 */
public class KeyboardOptions(
    public val capitalization: KeyboardCapitalization = KeyboardCapitalization.Unspecified,
    public val autoCorrectEnabled: Boolean? = null,
    public val keyboardType: KeyboardType = KeyboardType.Unspecified,
    public val imeAction: ImeAction = ImeAction.Unspecified,
) {
    /** These options with some changed. */
    public fun copy(
        capitalization: KeyboardCapitalization = this.capitalization,
        autoCorrectEnabled: Boolean? = this.autoCorrectEnabled,
        keyboardType: KeyboardType = this.keyboardType,
        imeAction: ImeAction = this.imeAction,
    ): KeyboardOptions = KeyboardOptions(capitalization, autoCorrectEnabled, keyboardType, imeAction)

    override fun equals(other: Any?): Boolean = other is KeyboardOptions && capitalization == other.capitalization &&
        autoCorrectEnabled == other.autoCorrectEnabled && keyboardType == other.keyboardType && imeAction == other.imeAction

    override fun hashCode(): Int = ((capitalization.hashCode() * 31 + autoCorrectEnabled.hashCode()) * 31 + keyboardType.hashCode()) * 31 + imeAction.hashCode()

    override fun toString(): String = "KeyboardOptions(capitalization=$capitalization, autoCorrectEnabled=$autoCorrectEnabled, keyboardType=$keyboardType, imeAction=$imeAction)"

    public companion object {
        /** Text, Enter done, the field's own spell checking. */
        public val Default: KeyboardOptions = KeyboardOptions()
    }
}
