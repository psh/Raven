package raven.compose.ui.graphics.vector

import androidx.compose.runtime.Immutable
import raven.compose.ui.graphics.Brush
import raven.compose.ui.graphics.Color
import raven.compose.ui.graphics.PathFillType
import raven.compose.ui.graphics.StrokeCap
import raven.compose.ui.graphics.StrokeJoin
import raven.compose.ui.unit.Dp

/** A path or a group in a vector. */
@Immutable
public sealed class VectorNode

/** A path of a vector: its commands, how it is filled and stroked, as Compose's. */
@Immutable
public data class VectorPath(
    val name: String = "",
    val pathData: List<PathNode>,
    val pathFillType: PathFillType = PathFillType.NonZero,
    val fill: Brush? = null,
    val fillAlpha: Float = 1f,
    val stroke: Brush? = null,
    val strokeAlpha: Float = 1f,
    val strokeLineWidth: Float = 0f,
    val strokeLineCap: StrokeCap = StrokeCap.Butt,
    val strokeLineJoin: StrokeJoin = StrokeJoin.Miter,
    val strokeLineMiter: Float = 4f,
    val trimPathStart: Float = 0f,
    val trimPathEnd: Float = 1f,
    val trimPathOffset: Float = 0f,
) : VectorNode()

/**
 * A group of a vector's nodes, moved together, as Compose's: scaled and rotated about
 * ([pivotX], [pivotY]), then moved by ([translationX], [translationY]), and clipped to
 * [clipPathData] when it has any.
 */
@Immutable
public data class VectorGroup(
    val name: String = "",
    val rotation: Float = 0f,
    val pivotX: Float = 0f,
    val pivotY: Float = 0f,
    val scaleX: Float = 1f,
    val scaleY: Float = 1f,
    val translationX: Float = 0f,
    val translationY: Float = 0f,
    val clipPathData: List<PathNode> = emptyList(),
    val children: List<VectorNode> = emptyList(),
) : VectorNode()

/**
 * A picture made of paths, as Compose's: [defaultWidth] by [defaultHeight] where it is shown at its
 * own size, its paths in a [viewportWidth] by [viewportHeight] space. compose-raven draws it through
 * Raven's SVG reader, so it is sharp at any size (spec section 6, Drawing and colour). [autoMirror]
 * flips it right to left.
 */
@Immutable
public class ImageVector internal constructor(
    public val name: String,
    public val defaultWidth: Dp,
    public val defaultHeight: Dp,
    public val viewportWidth: Float,
    public val viewportHeight: Float,
    public val root: VectorGroup,
    public val tintColor: Color,
    public val autoMirror: Boolean,
) {
    override fun equals(other: Any?): Boolean =
        other is ImageVector && name == other.name && defaultWidth == other.defaultWidth && defaultHeight == other.defaultHeight &&
            viewportWidth == other.viewportWidth && viewportHeight == other.viewportHeight && root == other.root &&
            tintColor == other.tintColor && autoMirror == other.autoMirror

    override fun hashCode(): Int = ((name.hashCode() * 31 + root.hashCode()) * 31 + viewportWidth.hashCode()) * 31 + autoMirror.hashCode()

    override fun toString(): String = "ImageVector($name, $defaultWidth x $defaultHeight)"

    /** Builds an [ImageVector] node by node, as Compose's: groups nest from [addGroup] to [clearGroup]. */
    public class Builder(
        private val name: String = "",
        private val defaultWidth: Dp,
        private val defaultHeight: Dp,
        private val viewportWidth: Float,
        private val viewportHeight: Float,
        private val tintColor: Color = Color.Unspecified,
        private val autoMirror: Boolean = false,
    ) {
        private class Open(val group: VectorGroup, val children: ArrayList<VectorNode> = ArrayList())

        private val stack = arrayListOf(Open(VectorGroup()))
        private var built = false

        /** Opens a group: the nodes added until [clearGroup] go in it. */
        public fun addGroup(
            name: String = "",
            rotate: Float = 0f,
            pivotX: Float = 0f,
            pivotY: Float = 0f,
            scaleX: Float = 1f,
            scaleY: Float = 1f,
            translationX: Float = 0f,
            translationY: Float = 0f,
            clipPathData: List<PathNode> = emptyList(),
        ): Builder = apply {
            checkOpen()
            stack += Open(VectorGroup(name, rotate, pivotX, pivotY, scaleX, scaleY, translationX, translationY, clipPathData))
        }

        /** Closes the group [addGroup] opened last. */
        public fun clearGroup(): Builder = apply {
            checkOpen()
            check(stack.size > 1) { "no group to close" }
            val open = stack.removeAt(stack.lastIndex)
            stack.last().children += open.group.copy(children = open.children)
        }

        /** Adds a path, as Compose's `addPath`. */
        public fun addPath(
            pathData: List<PathNode>,
            pathFillType: PathFillType = PathFillType.NonZero,
            name: String = "",
            fill: Brush? = null,
            fillAlpha: Float = 1f,
            stroke: Brush? = null,
            strokeAlpha: Float = 1f,
            strokeLineWidth: Float = 0f,
            strokeLineCap: StrokeCap = StrokeCap.Butt,
            strokeLineJoin: StrokeJoin = StrokeJoin.Miter,
            strokeLineMiter: Float = 4f,
            trimPathStart: Float = 0f,
            trimPathEnd: Float = 1f,
            trimPathOffset: Float = 0f,
        ): Builder = apply {
            checkOpen()
            stack.last().children += VectorPath(
                name, pathData, pathFillType, fill, fillAlpha, stroke, strokeAlpha, strokeLineWidth, strokeLineCap, strokeLineJoin,
                strokeLineMiter, trimPathStart, trimPathEnd, trimPathOffset,
            )
        }

        /** The vector; the groups still open are closed. A builder builds once. */
        public fun build(): ImageVector {
            checkOpen()
            while (stack.size > 1) clearGroup()
            built = true
            val root = stack.single()
            return ImageVector(name, defaultWidth, defaultHeight, viewportWidth, viewportHeight, root.group.copy(children = root.children), tintColor, autoMirror)
        }

        private fun checkOpen() = check(!built) { "the ImageVector was built already" }
    }

    public companion object
}

/** Adds a path that [pathBuilder] draws, as Compose's `path { }`. */
public inline fun ImageVector.Builder.path(
    name: String = "",
    fill: Brush? = null,
    fillAlpha: Float = 1f,
    stroke: Brush? = null,
    strokeAlpha: Float = 1f,
    strokeLineWidth: Float = 0f,
    strokeLineCap: StrokeCap = StrokeCap.Butt,
    strokeLineJoin: StrokeJoin = StrokeJoin.Bevel,
    strokeLineMiter: Float = 4f,
    pathFillType: PathFillType = PathFillType.NonZero,
    pathBuilder: PathBuilder.() -> Unit,
): ImageVector.Builder = addPath(
    PathBuilder().apply(pathBuilder).nodes, pathFillType, name, fill, fillAlpha, stroke, strokeAlpha, strokeLineWidth,
    strokeLineCap, strokeLineJoin, strokeLineMiter,
)

/** Adds a group whose nodes [block] adds, as Compose's `group { }`. */
public inline fun ImageVector.Builder.group(
    name: String = "",
    rotate: Float = 0f,
    pivotX: Float = 0f,
    pivotY: Float = 0f,
    scaleX: Float = 1f,
    scaleY: Float = 1f,
    translationX: Float = 0f,
    translationY: Float = 0f,
    clipPathData: List<PathNode> = emptyList(),
    block: ImageVector.Builder.() -> Unit,
): ImageVector.Builder = apply {
    addGroup(name, rotate, pivotX, pivotY, scaleX, scaleY, translationX, translationY, clipPathData)
    block()
    clearGroup()
}
