@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.foundation

import raven.compose.foundation.gestures.FlingBehavior
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.ScrollLayerElement

/**
 * Scrolls the rest of the chain up and down when it is taller than the room, following [state],
 * as Compose's: what comes before sizes the view, what comes after scrolls, so in
 * `Column(Modifier.fillMaxSize().verticalScroll(state).padding(16.dp))` the padding scrolls with
 * the content. compose-raven makes it a scroll layer, a Raven ScrollBox around the rest of the
 * chain (spec section 6, Scrolling and lazy lists). With [enabled] false the user can't scroll it,
 * but [state] still can. [flingBehavior] and [reverseScrolling] are taken and ignored.
 */
public fun Modifier.verticalScroll(
    state: ScrollState,
    enabled: Boolean = true,
    flingBehavior: FlingBehavior? = null,
    reverseScrolling: Boolean = false,
): Modifier = this then scrollLayer(vertical = true, state, enabled)

/** As [verticalScroll], left and right. */
public fun Modifier.horizontalScroll(
    state: ScrollState,
    enabled: Boolean = true,
    flingBehavior: FlingBehavior? = null,
    reverseScrolling: Boolean = false,
): Modifier = this then scrollLayer(vertical = false, state, enabled)

private fun scrollLayer(vertical: Boolean, state: ScrollState, enabled: Boolean): ScrollLayerElement =
    ScrollLayerElement(vertical, state, enabled, { ScrollFollower(vertical) }, { (it as ScrollFollower).target = state })
