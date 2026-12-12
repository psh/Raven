package raven.compose.foundation.text

import raven.compose.ui.text.input.ImeAction

/** What a [KeyboardActions] callback runs in: it can still do what Enter would have done. */
public interface KeyboardActionScope {
    /** What Enter does with no callback: [ImeAction.Next] and [ImeAction.Previous] move the focus; the others nothing. */
    public fun defaultKeyboardAction(imeAction: ImeAction)
}

/**
 * What a field does when the user presses Enter, as Compose's: the callback that
 * `KeyboardOptions.imeAction` names (`Default`, `None` and `Unspecified` run [onDone]), from
 * Raven's committed callback. With no callback, [ImeAction.Next] and [ImeAction.Previous] move the
 * focus as Tab and Shift+Tab do; the others do nothing.
 */
public class KeyboardActions(
    public val onDone: (KeyboardActionScope.() -> Unit)? = null,
    public val onGo: (KeyboardActionScope.() -> Unit)? = null,
    public val onNext: (KeyboardActionScope.() -> Unit)? = null,
    public val onPrevious: (KeyboardActionScope.() -> Unit)? = null,
    public val onSearch: (KeyboardActionScope.() -> Unit)? = null,
    public val onSend: (KeyboardActionScope.() -> Unit)? = null,
) {
    /** The callback Enter runs under [imeAction], or null for its default. */
    internal fun forAction(imeAction: ImeAction): (KeyboardActionScope.() -> Unit)? = when (imeAction) {
        ImeAction.Go -> onGo
        ImeAction.Next -> onNext
        ImeAction.Previous -> onPrevious
        ImeAction.Search -> onSearch
        ImeAction.Send -> onSend
        else -> onDone
    }

    override fun equals(other: Any?): Boolean = other is KeyboardActions && onDone == other.onDone && onGo == other.onGo &&
        onNext == other.onNext && onPrevious == other.onPrevious && onSearch == other.onSearch && onSend == other.onSend

    override fun hashCode(): Int = listOf(onDone, onGo, onNext, onPrevious, onSearch, onSend).hashCode()

    public companion object {
        /** Enter does its default: nothing, or the focus moved for Next and Previous. */
        public val Default: KeyboardActions = KeyboardActions()
    }
}

/** The same [onAny] for every action, as Compose's. */
public fun KeyboardActions(onAny: KeyboardActionScope.() -> Unit): KeyboardActions =
    KeyboardActions(onAny, onAny, onAny, onAny, onAny, onAny)
