package raven.compose.foundation.layout

import raven.compose.ui.PaddingValues
import raven.compose.ui.unit.Dp
import raven.compose.ui.unit.LayoutDirection

/** The padding at the start in [layoutDirection]: on the left, or on the right right to left. As Compose's. */
public fun PaddingValues.calculateStartPadding(layoutDirection: LayoutDirection): Dp =
    if (layoutDirection == LayoutDirection.Ltr) calculateLeftPadding(layoutDirection) else calculateRightPadding(layoutDirection)

/** The padding at the end in [layoutDirection]: on the right, or on the left right to left. As Compose's. */
public fun PaddingValues.calculateEndPadding(layoutDirection: LayoutDirection): Dp =
    if (layoutDirection == LayoutDirection.Ltr) calculateRightPadding(layoutDirection) else calculateLeftPadding(layoutDirection)
