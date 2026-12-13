@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.ui

import kotlinx.cinterop.COpaquePointer
import kotlinx.cinterop.staticCFunction
import raven.cinterop.R_FALSE
import raven.cinterop.R_TRUE
import raven.cinterop.Rid
import raven.cinterop.Rvideo_view_is_fullscreen
import raven.cinterop.Rvideo_view_set_fullscreen
import raven.cinterop.Rvideo_view_set_fullscreen_callback

/** The state a video view's full screen button shows. */
@InternalComposeRavenApi
public val VideoFullscreen: ControlledValue<Boolean> = ControlledValue(
    read = { Rvideo_view_is_fullscreen(it) == R_TRUE },
    write = { widget, fullscreen ->
        videoFullscreenWriting = true
        try {
            Rvideo_view_set_fullscreen(widget, if (fullscreen) R_TRUE else R_FALSE)
        } finally {
            videoFullscreenWriting = false
        }
    },
)

private var videoFullscreenWriting = false

/**
 * The full screen button clicked: the state asked for. Registered only while there is a handler:
 * without one, the controls have no full screen button.
 */
@InternalComposeRavenApi
public val VideoFullscreenChanged: Event<(Boolean) -> Unit> = Event(
    marks = VideoFullscreen,
    unregisterCallback = { Rvideo_view_set_fullscreen_callback(it, null, null) },
) { widget, userData ->
    Rvideo_view_set_fullscreen_callback(widget, onVideoFullscreen, userData)
}

private val onVideoFullscreen = staticCFunction { _: Rid, fullscreen: Int, userData: COpaquePointer? ->
    if (!videoFullscreenWriting) dispatchEvent(userData, VideoFullscreenChanged) { it(fullscreen == R_TRUE) }
}
