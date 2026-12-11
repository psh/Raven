package raven.compose.ui.graphics

/** How a line ends, as Compose's: cut at its end point, rounded, or cut half its width past it. */
public enum class StrokeCap { Butt, Round, Square }

/** How a line's corners are drawn, as Compose's: sharp to [miter][Miter], rounded, or cut off. */
public enum class StrokeJoin { Miter, Round, Bevel }

/** Which parts of a path that crosses itself are inside, as Compose's. */
public enum class PathFillType { NonZero, EvenOdd }
