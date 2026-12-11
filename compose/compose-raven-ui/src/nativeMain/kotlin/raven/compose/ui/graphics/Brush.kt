package raven.compose.ui.graphics

import androidx.compose.runtime.Immutable
import raven.compose.ui.geometry.Offset

/**
 * What a shape is filled or stroked with, as Compose's: a [SolidColor], or a linear gradient from
 * [Brush.linearGradient], [Brush.horizontalGradient] or [Brush.verticalGradient]. compose-raven
 * draws brushes through Raven's SVG reader (spec section 6, Drawing and colour); radial, sweep and
 * shader brushes aren't offered.
 */
@Immutable
public sealed class Brush {
    public companion object {
        /** [colors] evenly from [start] to [end]; an infinite end is the far side of what is drawn. */
        public fun linearGradient(
            colors: List<Color>,
            start: Offset = Offset.Zero,
            end: Offset = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
            tileMode: TileMode = TileMode.Clamp,
        ): Brush = LinearGradient(colors, null, start, end, tileMode)

        /** Colours at their stops (0 to 1) from [start] to [end]. */
        public fun linearGradient(
            vararg colorStops: Pair<Float, Color>,
            start: Offset = Offset.Zero,
            end: Offset = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
            tileMode: TileMode = TileMode.Clamp,
        ): Brush = LinearGradient(colorStops.map { it.second }, colorStops.map { it.first }, start, end, tileMode)

        /** [colors] evenly across, from [startX] to [endX]. */
        public fun horizontalGradient(
            colors: List<Color>,
            startX: Float = 0f,
            endX: Float = Float.POSITIVE_INFINITY,
            tileMode: TileMode = TileMode.Clamp,
        ): Brush = LinearGradient(colors, null, Offset(startX, 0f), Offset(endX, 0f), tileMode)

        /** Colours at their stops across, from [startX] to [endX]. */
        public fun horizontalGradient(
            vararg colorStops: Pair<Float, Color>,
            startX: Float = 0f,
            endX: Float = Float.POSITIVE_INFINITY,
            tileMode: TileMode = TileMode.Clamp,
        ): Brush = LinearGradient(colorStops.map { it.second }, colorStops.map { it.first }, Offset(startX, 0f), Offset(endX, 0f), tileMode)

        /** [colors] evenly down, from [startY] to [endY]. */
        public fun verticalGradient(
            colors: List<Color>,
            startY: Float = 0f,
            endY: Float = Float.POSITIVE_INFINITY,
            tileMode: TileMode = TileMode.Clamp,
        ): Brush = LinearGradient(colors, null, Offset(0f, startY), Offset(0f, endY), tileMode)

        /** Colours at their stops down, from [startY] to [endY]. */
        public fun verticalGradient(
            vararg colorStops: Pair<Float, Color>,
            startY: Float = 0f,
            endY: Float = Float.POSITIVE_INFINITY,
            tileMode: TileMode = TileMode.Clamp,
        ): Brush = LinearGradient(colorStops.map { it.second }, colorStops.map { it.first }, Offset(0f, startY), Offset(0f, endY), tileMode)
    }
}

/** One colour all over, as Compose's. */
@Immutable
public data class SolidColor(val value: Color) : Brush()

/**
 * A gradient along the line from [start] to [end], [colors] at [stops] (evenly when null), as
 * Compose's. An infinite coordinate is the far side of what is drawn; [tileMode] says what lies
 * beyond the ends.
 */
@Immutable
public data class LinearGradient internal constructor(
    val colors: List<Color>,
    val stops: List<Float>?,
    val start: Offset,
    val end: Offset,
    val tileMode: TileMode,
) : Brush() {
    init {
        require(colors.size >= 2) { "a gradient takes two colours at least, not ${colors.size}" }
        require(stops == null || stops.size == colors.size) { "a stop for each colour: ${stops?.size} stops, ${colors.size} colours" }
    }
}

/** What a gradient does beyond its ends, as Compose's. */
public enum class TileMode { Clamp, Repeated, Mirror, Decal }
