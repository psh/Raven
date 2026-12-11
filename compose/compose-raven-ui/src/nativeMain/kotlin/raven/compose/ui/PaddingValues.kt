package raven.compose.ui

import androidx.compose.runtime.Immutable
import raven.compose.ui.unit.Dp
import raven.compose.ui.unit.LayoutDirection
import raven.compose.ui.unit.dp

/**
 * Space on each side of a widget's content, as a button's `contentPadding`: [start] and [end] are
 * left and right, the other way round right to left (`calculateLeftPadding`).
 */
@Immutable
public class PaddingValues(
    public val start: Dp = 0.dp,
    public val top: Dp = 0.dp,
    public val end: Dp = 0.dp,
    public val bottom: Dp = 0.dp,
) {
    override fun equals(other: Any?): Boolean =
        other is PaddingValues && start == other.start && top == other.top && end == other.end && bottom == other.bottom

    override fun hashCode(): Int = ((start.hashCode() * 31 + top.hashCode()) * 31 + end.hashCode()) * 31 + bottom.hashCode()

    override fun toString(): String = "PaddingValues(start=$start, top=$top, end=$end, bottom=$bottom)"

    /** The padding on the left in [layoutDirection]: the start, or the end right to left. As Compose's. */
    public fun calculateLeftPadding(layoutDirection: LayoutDirection): Dp = if (layoutDirection == LayoutDirection.Ltr) start else end

    /** The padding on the right in [layoutDirection]: the end, or the start right to left. As Compose's. */
    public fun calculateRightPadding(layoutDirection: LayoutDirection): Dp = if (layoutDirection == LayoutDirection.Ltr) end else start

    /** The padding at the top, as Compose's. */
    public fun calculateTopPadding(): Dp = top

    /** The padding at the bottom, as Compose's. */
    public fun calculateBottomPadding(): Dp = bottom
}

/** [all] on every side. */
public fun PaddingValues(all: Dp): PaddingValues = PaddingValues(all, all, all, all)

/** [horizontal] at the start and end, [vertical] at the top and bottom: `PaddingValues(6.dp, 4.dp)`. */
public fun PaddingValues(horizontal: Dp, vertical: Dp): PaddingValues = PaddingValues(horizontal, vertical, horizontal, vertical)
