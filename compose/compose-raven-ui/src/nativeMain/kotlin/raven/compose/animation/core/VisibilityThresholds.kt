package raven.compose.animation.core

import raven.compose.ui.geometry.Offset
import raven.compose.ui.geometry.Rect
import raven.compose.ui.geometry.Size
import raven.compose.ui.unit.Dp
import raven.compose.ui.unit.IntOffset
import raven.compose.ui.unit.IntSize
import raven.compose.ui.unit.dp

// Compose's visibility thresholds: how close a spring comes to its target before it ends, by type.

/** Half a unit, Compose's for an offset. */
public val Offset.Companion.VisibilityThreshold: Offset get() = Offset(0.5f, 0.5f)

/** A tenth of a dp, Compose's for a length. */
public val Dp.Companion.VisibilityThreshold: Dp get() = 0.1.dp

/** One, Compose's for a whole number. */
public val Int.Companion.VisibilityThreshold: Int get() = 1

/** One each way, Compose's for a whole offset. */
public val IntOffset.Companion.VisibilityThreshold: IntOffset get() = IntOffset(1, 1)

/** One each way, Compose's for a whole size. */
public val IntSize.Companion.VisibilityThreshold: IntSize get() = IntSize(1, 1)

/** Half a unit each way, Compose's for a size. */
public val Size.Companion.VisibilityThreshold: Size get() = Size(0.5f, 0.5f)

/** Half a unit each side, Compose's for a rectangle. */
public val Rect.Companion.VisibilityThreshold: Rect get() = Rect(0.5f, 0.5f, 0.5f, 0.5f)
