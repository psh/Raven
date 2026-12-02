package raven.compose.ui.graphics

import androidx.compose.runtime.Immutable

/**
 * Where a scale is centred, as Compose's `TransformOrigin`: fractions of the widget's width and
 * height, (0, 0) its top-left and (1, 1) its bottom-right.
 */
@Immutable
public data class TransformOrigin(val pivotFractionX: Float, val pivotFractionY: Float) {
    public companion object {
        /** The middle of the widget. */
        public val Center: TransformOrigin = TransformOrigin(0.5f, 0.5f)
    }
}
