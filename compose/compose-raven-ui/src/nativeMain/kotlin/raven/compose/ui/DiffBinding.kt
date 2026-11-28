@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.ui

import kotlinx.cinterop.COpaquePointer
import kotlinx.cinterop.staticCFunction
import raven.cinterop.RDiffSide
import raven.cinterop.Rdiff_view_set_line_clicked_callback
import raven.cinterop.Rid

// The diff view's event kind.

/** The user clicked a line, or its number in the gutter: its side, and its number on that side, from 1. */
@InternalComposeRavenApi
public val DiffLineClicked: Event<(side: RDiffSide, line: Int, inGutter: Boolean) -> Unit> = Event { widget, userData ->
    Rdiff_view_set_line_clicked_callback(widget, onDiffLineClicked, userData)
}

private val onDiffLineClicked = staticCFunction { _: Rid, side: RDiffSide, line: Int, inGutter: Int, userData: COpaquePointer? ->
    dispatchEvent(userData, DiffLineClicked) { it(side, line, inGutter != 0) }
}
