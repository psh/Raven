@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.ui

import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.COpaquePointer
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.staticCFunction
import kotlinx.cinterop.toKString
import raven.cinterop.Rid
import raven.cinterop.Rrich_text_editor_get_markdown
import raven.cinterop.Rrich_text_editor_set_changed_callback
import raven.cinterop.Rrich_text_editor_set_link_callback
import raven.cinterop.Rrich_text_editor_set_markdown
import raven.native.toRavenString

/**
 * A rich text editor's document, as Markdown. Raven gives it back ending with a line break, given
 * one or not, so line breaks at the end don't count: otherwise each check would write it again, and
 * writing clears the history.
 */
@InternalComposeRavenApi
public val RichTextMarkdown: ControlledValue<String> = ControlledValue(
    read = { Rrich_text_editor_get_markdown(it).toRavenString() },
    write = { widget, markdown ->
        // Raven calls the changed callback for its set functions too: not a change of the user's.
        richTextWriting = true
        try {
            Rrich_text_editor_set_markdown(widget, markdown)
        } finally {
            richTextWriting = false
        }
    },
    equals = { a, b -> a.trimEnd('\n') == b.trimEnd('\n') },
)

private var richTextWriting = false

/** The document changed (typing, pasting, undoing, formatting, a command): it, as Markdown. */
@InternalComposeRavenApi
public val RichTextChanged: Event<(String) -> Unit> = Event(marks = RichTextMarkdown) { widget, userData ->
    Rrich_text_editor_set_changed_callback(widget, onRichTextChanged, userData)
}

/**
 * A link followed (Ctrl+click, or a click when read-only): its address. Registered only while there
 * is a handler: without one, Raven opens http, https and mailto links itself.
 */
@InternalComposeRavenApi
public val RichTextLinkClicked: Event<(String) -> Unit> = Event(
    unregisterCallback = { Rrich_text_editor_set_link_callback(it, null, null) },
) { widget, userData ->
    Rrich_text_editor_set_link_callback(widget, onRichTextLinkClicked, userData)
}

private val onRichTextChanged = staticCFunction { editor: Rid, userData: COpaquePointer? ->
    if (!richTextWriting) dispatchEvent(userData, RichTextChanged) { it(Rrich_text_editor_get_markdown(editor).toRavenString()) }
}

private val onRichTextLinkClicked = staticCFunction { _: Rid, url: CPointer<ByteVar>?, userData: COpaquePointer? ->
    dispatchEvent(userData, RichTextLinkClicked) { it(url?.toKString() ?: "") }
}
