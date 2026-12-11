package raven.compose.foundation.layout

import androidx.compose.runtime.Composable
import raven.cinterop.R_WIDGET_HBOX
import raven.cinterop.R_WIDGET_OVERLAY
import raven.cinterop.R_WIDGET_VBOX
import raven.cinterop.R_WIDGET_WRAP_BOX
import raven.cinterop.RVAlign
import raven.cinterop.R_VALIGN_BOTTOM
import raven.cinterop.R_VALIGN_CENTER
import raven.cinterop.R_VALIGN_TOP
import raven.cinterop.Rpanel_set_justify
import raven.cinterop.Rpanel_set_spacing
import raven.cinterop.Rwrap_box_set_line_alignment
import raven.cinterop.Rwrap_box_set_line_spacing
import raven.compose.ui.AlignElement
import raven.compose.ui.Alignment
import raven.compose.ui.ChildKind
import raven.compose.ui.LayoutAxis
import raven.compose.ui.MatchParentSizeElement
import raven.compose.ui.Modifier
import raven.compose.ui.PanelLayout
import raven.compose.ui.Property
import raven.compose.ui.RavenWidget
import raven.compose.ui.WeightElement
import raven.compose.ui.WidgetDescriptor
import raven.compose.ui.bind
import raven.compose.ui.unit.Dp

/** What Column's children can say about their place in it. */
public interface ColumnScope {
    /**
     * A share of the height left once the other children have theirs. With [fill] false it takes
     * at most that share and otherwise its own height, the rest going to the arrangement.
     */
    public fun Modifier.weight(weight: Float, fill: Boolean = true): Modifier = this then WeightElement(weight, fill)

    /** Where the child sits across the Column, instead of the Column's `horizontalAlignment`. */
    public fun Modifier.align(alignment: Alignment.Horizontal): Modifier = this then AlignElement(alignment, null)
}

/** What Row's children can say about their place in it. */
public interface RowScope {
    /**
     * A share of the width left once the other children have theirs. With [fill] false it takes
     * at most that share and otherwise its own width, the rest going to the arrangement.
     */
    public fun Modifier.weight(weight: Float, fill: Boolean = true): Modifier = this then WeightElement(weight, fill)

    /** Where the child sits across the Row, instead of the Row's `verticalAlignment`. */
    public fun Modifier.align(alignment: Alignment.Vertical): Modifier = this then AlignElement(null, alignment)
}

/** What Box's children can say about their place in it. */
public interface BoxScope {
    /** Where the child sits in the Box, instead of the Box's `contentAlignment`. */
    public fun Modifier.align(alignment: Alignment): Modifier = this then AlignElement(alignment.horizontal, alignment.vertical)

    /**
     * The Box's size, as its other children make it: the child fills the Box but is left out of
     * its measuring, so it never makes the Box larger (a background, a scrim, a ripple behind).
     */
    public fun Modifier.matchParentSize(): Modifier = this then MatchParentSizeElement
}

internal object ColumnScopeInstance : ColumnScope
internal object RowScopeInstance : RowScope
internal object BoxScopeInstance : BoxScope

private val ColumnWidget = WidgetDescriptor("Column", R_WIDGET_VBOX, ChildKind.Many)
private val RowWidget = WidgetDescriptor("Row", R_WIDGET_HBOX, ChildKind.Many)
private val BoxWidget = WidgetDescriptor("Box", R_WIDGET_OVERLAY, ChildKind.Many)
private val FlowRowWidget = WidgetDescriptor("FlowRow", R_WIDGET_WRAP_BOX, ChildKind.Many)

internal val PanelSpacing = Property<Dp> { widget, spacing -> Rpanel_set_spacing(widget, spacing.value) }
internal val PanelJustify = Property<Justify> { widget, justify -> Rpanel_set_justify(widget, justify.raven) }
private val LineSpacing = Property<Dp> { widget, spacing -> Rwrap_box_set_line_spacing(widget, spacing.value) }
private val LineAlignment = Property<RVAlign> { widget, align -> Rwrap_box_set_line_alignment(widget, align) }

/**
 * Places its children top to bottom, [verticalArrangement] apart, each aligned across it by
 * [horizontalAlignment] unless its Modifier aligns it.
 */
@Composable
public fun Column(
    modifier: Modifier = Modifier,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    content: @Composable ColumnScope.() -> Unit,
) {
    RavenWidget(ColumnWidget, modifier, {
        bind(PanelLayout(LayoutAxis.Vertical, horizontal = horizontalAlignment))
        bind(verticalArrangement.spacing, PanelSpacing)
        bind(verticalArrangement.justify, PanelJustify)
    }) { ColumnScopeInstance.content() }
}

/**
 * Places its children left to right, [horizontalArrangement] apart, each aligned across it by
 * [verticalAlignment] unless its Modifier aligns it.
 */
@Composable
public fun Row(
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    verticalAlignment: Alignment.Vertical = Alignment.Top,
    content: @Composable RowScope.() -> Unit,
) {
    RavenWidget(RowWidget, modifier, {
        bind(PanelLayout(LayoutAxis.Horizontal, vertical = verticalAlignment))
        bind(horizontalArrangement.spacing, PanelSpacing)
        bind(horizontalArrangement.justify, PanelJustify)
    }) { RowScopeInstance.content() }
}

/** Stacks its children, each placed by [contentAlignment] unless its Modifier aligns it. */
@Composable
public fun Box(
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit = {},
) {
    RavenWidget(BoxWidget, modifier, {
        bind(PanelLayout(LayoutAxis.None, contentAlignment.horizontal, contentAlignment.vertical))
    }) { BoxScopeInstance.content() }
}

/**
 * Places its children left to right, each at its own size, and goes on to a new line when the
 * width runs out, as Compose's: [horizontalArrangement] spaces and places the items of each line,
 * [verticalArrangement]'s spacing is the gap between lines, and [itemVerticalAlignment] is where an
 * item shorter than its line sits in it. Raven's wrap box (its justify, line spacing and line
 * alignment) lays it out.
 */
@Composable
public fun FlowRow(
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    itemVerticalAlignment: Alignment.Vertical = Alignment.Top,
    content: @Composable () -> Unit,
) {
    RavenWidget(FlowRowWidget, modifier, {
        bind(horizontalArrangement.spacing, PanelSpacing)
        bind(horizontalArrangement.justify, PanelJustify)
        bind(verticalArrangement.spacing, LineSpacing)
        bind(
            when (itemVerticalAlignment) {
                Alignment.CenterVertically -> R_VALIGN_CENTER
                Alignment.Bottom -> R_VALIGN_BOTTOM
                else -> R_VALIGN_TOP
            },
            LineAlignment,
        )
    }, content)
}
