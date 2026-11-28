@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.ui

import kotlinx.cinterop.COpaquePointer
import kotlinx.cinterop.staticCFunction
import raven.cinterop.RPdfFit
import raven.cinterop.Rid
import raven.cinterop.Rpdf_view_set_page_changed_callback
import raven.cinterop.Rpdf_view_set_zoom_changed_callback

// The PDF view's event kinds.

/** The user scrolled to another page: the current page now, from 0. */
@InternalComposeRavenApi
public val PdfPageChanged: Event<(page: Int) -> Unit> = Event { widget, userData ->
    Rpdf_view_set_page_changed_callback(widget, onPdfPageChanged, userData)
}

/** The user zoomed or fitted the pages, or a fit gave a new zoom: the zoom and the fit now. */
@InternalComposeRavenApi
public val PdfZoomChanged: Event<(zoom: Float, fit: RPdfFit) -> Unit> = Event { widget, userData ->
    Rpdf_view_set_zoom_changed_callback(widget, onPdfZoomChanged, userData)
}

private val onPdfPageChanged = staticCFunction { _: Rid, page: Int, userData: COpaquePointer? ->
    dispatchEvent(userData, PdfPageChanged) { it(page) }
}

private val onPdfZoomChanged = staticCFunction { _: Rid, zoom: Float, fit: RPdfFit, userData: COpaquePointer? ->
    dispatchEvent(userData, PdfZoomChanged) { it(zoom, fit) }
}
