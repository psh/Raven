package raven.compose.ui.graphics

import androidx.compose.runtime.Immutable

/** What a shape is filled or stroked with, as Compose's: here a [SolidColor]. */
@Immutable
public sealed class Brush

/** One colour all over, as Compose's. */
@Immutable
public data class SolidColor(val value: Color) : Brush()
