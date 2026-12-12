package raven.compose.ui.test

import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import raven.cinterop.RAccessible
import raven.cinterop.RAccessibleInfo
import raven.cinterop.R_ACCESSIBLE_CHECKABLE
import raven.cinterop.R_ACCESSIBLE_CHECKED
import raven.cinterop.R_INVALID_ID
import raven.cinterop.R_TRUE
import raven.cinterop.Raccessible_describe
import raven.cinterop.Raccessible_get_child
import raven.cinterop.Raccessible_get_child_count
import raven.cinterop.Raccessible_get_root
import raven.cinterop.Rid
import raven.cinterop.Rwidget_get_window
import raven.compose.ui.RavenNode

/**
 * What a screen reader sees of [widget]: its accessible's states (`RAccessibleState`, or-ed), found
 * by walking its window's accessible tree; null when it has none (hidden, or not in a window).
 */
internal fun accessibleStates(widget: Rid): UInt? = memScoped {
    val window = Rwidget_get_window(widget)
    if (window == R_INVALID_ID) return null
    val info = alloc<RAccessibleInfo>()
    fun find(accessible: RAccessible): UInt? {
        if (Raccessible_describe(accessible, info.ptr) == R_TRUE && info.widget == widget && info.item < 0) return info.states
        for (i in 0 until Raccessible_get_child_count(accessible)) find(Raccessible_get_child(accessible, i))?.let { return it }
        return null
    }
    find(Raccessible_get_root(window))
}

/** Whether a screen reader reads [node] as checked or selected (Raven's checked state). */
internal fun isCheckedForScreenReaders(node: RavenNode): Boolean = (accessibleStates(node.widget) ?: 0u) and R_ACCESSIBLE_CHECKED.toUInt() != 0u

/** Whether a screen reader reads [node] as something with a checked state. */
internal fun isCheckableForScreenReaders(node: RavenNode): Boolean = (accessibleStates(node.widget) ?: 0u) and R_ACCESSIBLE_CHECKABLE.toUInt() != 0u
