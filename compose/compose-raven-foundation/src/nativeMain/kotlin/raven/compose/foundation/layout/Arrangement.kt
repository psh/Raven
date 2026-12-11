package raven.compose.foundation.layout

import raven.cinterop.RJustify
import raven.cinterop.R_JUSTIFY_CENTER
import raven.cinterop.R_JUSTIFY_END
import raven.cinterop.R_JUSTIFY_SPACE_AROUND
import raven.cinterop.R_JUSTIFY_SPACE_BETWEEN
import raven.cinterop.R_JUSTIFY_SPACE_EVENLY
import raven.cinterop.R_JUSTIFY_START
import raven.compose.ui.Alignment
import raven.compose.ui.unit.Dp
import raven.compose.ui.unit.dp

/**
 * How a Row, Column, FlowRow or scrolling list places its children along its axis, as Compose's:
 * [spacing] apart, and the room they leave packed at the start ([Start], [Top]), at the [Center]
 * or the end ([End], [Bottom]), or shared out ([SpaceBetween], [SpaceAround], [SpaceEvenly]).
 * compose-raven gives it to Raven as the panel's spacing and justify (spec section 6, Layout,
 * arrangements and sizes), which places what a weighted child leaves, so with a weight there is no
 * room and the arrangement changes nothing, as in Compose. Start and end follow right-to-left.
 */
public object Arrangement {
    /** An arrangement along a horizontal axis: a Row's. */
    public sealed interface Horizontal {
        /** The gap between neighbouring children. */
        public val spacing: Dp get() = 0.dp
    }

    /** An arrangement along a vertical axis: a Column's. */
    public sealed interface Vertical {
        /** The gap between neighbouring children. */
        public val spacing: Dp get() = 0.dp
    }

    /** An arrangement for either axis. */
    public sealed interface HorizontalOrVertical : Horizontal, Vertical {
        override val spacing: Dp get() = 0.dp
    }

    /** Children packed at the start of a Row. */
    public val Start: Horizontal = Arranged(0.dp, Justify.Start, "Start")

    /** Children packed at the end of a Row. */
    public val End: Horizontal = Arranged(0.dp, Justify.End, "End")

    /** Children packed at the top of a Column. */
    public val Top: Vertical = Arranged(0.dp, Justify.Start, "Top")

    /** Children packed at the bottom of a Column. */
    public val Bottom: Vertical = Arranged(0.dp, Justify.End, "Bottom")

    /** Children packed in the middle. */
    public val Center: HorizontalOrVertical = Arranged(0.dp, Justify.Center, "Center")

    /** The first child at the start, the last at the end, equal gaps between. */
    public val SpaceBetween: HorizontalOrVertical = Arranged(0.dp, Justify.SpaceBetween, "SpaceBetween")

    /** Equal room on both sides of each child: half a gap at the ends. */
    public val SpaceAround: HorizontalOrVertical = Arranged(0.dp, Justify.SpaceAround, "SpaceAround")

    /** Equal gaps between the children and at both ends. */
    public val SpaceEvenly: HorizontalOrVertical = Arranged(0.dp, Justify.SpaceEvenly, "SpaceEvenly")

    /** Children packed from the start, [space] apart. */
    public fun spacedBy(space: Dp): HorizontalOrVertical = Arranged(space, Justify.Start, "spacedBy($space)")

    /** Children [space] apart, the group placed in the Row by [alignment]. */
    public fun spacedBy(space: Dp, alignment: Alignment.Horizontal): Horizontal = Arranged(
        space,
        when (alignment) {
            Alignment.CenterHorizontally -> Justify.Center
            Alignment.End, raven.compose.ui.AbsoluteAlignment.Right -> Justify.End
            else -> Justify.Start
        },
        "spacedBy($space, $alignment)",
    )

    /** Children [space] apart, the group placed in the Column by [alignment]. */
    public fun spacedBy(space: Dp, alignment: Alignment.Vertical): Vertical = Arranged(
        space,
        when (alignment) {
            Alignment.CenterVertically -> Justify.Center
            Alignment.Bottom -> Justify.End
            else -> Justify.Start
        },
        "spacedBy($space, $alignment)",
    )

    /** Every arrangement: a spacing and Raven's justify. */
    internal data class Arranged(override val spacing: Dp, val justify: Justify, val name: String) : HorizontalOrVertical {
        override fun toString(): String = "Arrangement#$name"
    }
}

/** Raven's justify (`RJustify`): where the room a panel's children leave goes. */
internal enum class Justify(val raven: RJustify) {
    Start(R_JUSTIFY_START),
    Center(R_JUSTIFY_CENTER),
    End(R_JUSTIFY_END),
    SpaceBetween(R_JUSTIFY_SPACE_BETWEEN),
    SpaceAround(R_JUSTIFY_SPACE_AROUND),
    SpaceEvenly(R_JUSTIFY_SPACE_EVENLY),
}

internal val Arrangement.Horizontal.justify: Justify get() = (this as Arrangement.Arranged).justify
internal val Arrangement.Vertical.justify: Justify get() = (this as Arrangement.Arranged).justify
