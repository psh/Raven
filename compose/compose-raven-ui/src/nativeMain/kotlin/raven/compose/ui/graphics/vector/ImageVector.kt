package raven.compose.ui.graphics.vector

import androidx.compose.runtime.Immutable
import raven.compose.ui.graphics.Brush
import raven.compose.ui.graphics.Color
import raven.compose.ui.graphics.PathFillType
import raven.compose.ui.graphics.SolidColor
import raven.compose.ui.graphics.StrokeCap
import raven.compose.ui.graphics.StrokeJoin
import raven.compose.ui.graphics.isSpecified
import raven.compose.ui.InternalComposeRavenApi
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
 *
 * A **baked vector** ([ImageVector.Companion.baked], what bundled icons are) carries its drawing as
 * SVG text written when the app was built; its [root] is read from that text the first time it is
 * asked for. Equality is structural, as Compose's: two baked vectors compare by their text, and
 * [hashCode] never reads [root].
 */
@Immutable
public class ImageVector private constructor(
    public val name: String,
    public val defaultWidth: Dp,
    public val defaultHeight: Dp,
    public val viewportWidth: Float,
    public val viewportHeight: Float,
    private val rootValue: Lazy<VectorGroup>,
    public val tintColor: Color,
    public val autoMirror: Boolean,
    /** A baked vector's SVG text, in `currentColor`; null for one built node by node. */
    internal val svg: String?,
    /** The colour a baked vector's `currentColor` stands for. */
    internal val bakedColour: Color,
) {
    internal constructor(
        name: String,
        defaultWidth: Dp,
        defaultHeight: Dp,
        viewportWidth: Float,
        viewportHeight: Float,
        root: VectorGroup,
        tintColor: Color,
        autoMirror: Boolean,
    ) : this(name, defaultWidth, defaultHeight, viewportWidth, viewportHeight, lazyOf(root), tintColor, autoMirror, null, Color.Unspecified)

    /** A baked vector's SVG text, for other modules' tests; null for one built node by node. */
    @InternalComposeRavenApi
    public val bakedSvg: String? get() = svg

    /** The vector's paths and groups; a baked vector's are read from its text the first time. */
    public val root: VectorGroup get() = rootValue.value

    /**
     * The one colour every paint has, when there is one: the [tintColor], a baked vector's colour, or
     * the RGB all its solid paints share (each path keeping its own alpha). [Color.Unspecified] for a
     * vector of several colours, a gradient, or no paint at all. A vector of one colour is drawn as
     * its `currentColor` mask, tinted.
     */
    internal val singleColour: Color by lazy {
        when {
            tintColor.isSpecified -> tintColor
            svg != null -> bakedColour
            else -> root.sharedColour() ?: Color.Unspecified
        }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ImageVector) return false
        if (name != other.name || defaultWidth != other.defaultWidth || defaultHeight != other.defaultHeight ||
            viewportWidth != other.viewportWidth || viewportHeight != other.viewportHeight ||
            tintColor != other.tintColor || autoMirror != other.autoMirror
        ) {
            return false
        }
        val mine = svg
        val theirs = other.svg
        if (mine != null && theirs != null) return mine == theirs && bakedColour == other.bakedColour
        return root == other.root
    }

    // Never the root: a baked vector's would have to be read for it.
    override fun hashCode(): Int {
        var hash = name.hashCode()
        hash = hash * 31 + defaultWidth.hashCode()
        hash = hash * 31 + defaultHeight.hashCode()
        hash = hash * 31 + viewportWidth.hashCode()
        hash = hash * 31 + viewportHeight.hashCode()
        hash = hash * 31 + tintColor.hashCode()
        return hash * 31 + autoMirror.hashCode()
    }

    override fun toString(): String = "ImageVector($name, $defaultWidth x $defaultHeight)"

    public companion object {
        /**
         * A baked vector, for generated code (the bundled icons): [svg] is its drawing written in
         * `currentColor` (`<svg width height viewBox>` and `<path d fill="currentColor">`, with
         * `fill-opacity` and `fill-rule` where needed), and [colour] is the colour it stands for. The
         * text is trusted, not checked; [root] is read from its paths the first time it is asked for.
         */
        @InternalComposeRavenApi
        public fun baked(
            name: String,
            defaultWidth: Dp,
            defaultHeight: Dp,
            viewportWidth: Float,
            viewportHeight: Float,
            svg: String,
            colour: Color,
            autoMirror: Boolean,
        ): ImageVector = ImageVector(
            name, defaultWidth, defaultHeight, viewportWidth, viewportHeight, lazy { readBakedSvg(svg, colour) },
            Color.Unspecified, autoMirror, svg, colour,
        )
    }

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

/** The RGB every solid paint under this group shares, at full alpha; null for several, a gradient or none. */
private fun VectorGroup.sharedColour(): Color? {
    var shared: Color? = null
    var mixed = false
    fun paint(brush: Brush?) {
        if (brush == null || mixed) return
        if (brush !is SolidColor) { mixed = true; return }
        val rgb = brush.value.copy(alpha = 1f)
        if (shared == null) shared = rgb else if (shared != rgb) mixed = true
    }
    fun visit(node: VectorNode) {
        when (node) {
            is VectorGroup -> node.children.forEach { visit(it) }
            is VectorPath -> {
                paint(node.fill)
                if (node.strokeLineWidth > 0f) paint(node.stroke)
            }
        }
    }
    visit(this)
    return if (mixed) null else shared
}

/**
 * A baked vector's paths read back from its text, as `materialPath` writes them: filled in [colour]
 * at each path's `fill-opacity`, with its `fill-rule`, and Material's stroke defaults.
 */
private fun readBakedSvg(svg: String, colour: Color): VectorGroup {
    val attribute = Regex("""([\w-]+)="([^"]*)"""")
    val paths = Regex("""<path\b([^>]*?)/?>""").findAll(svg).map { element ->
        val attrs = attribute.findAll(element.groupValues[1]).associate { it.groupValues[1] to it.groupValues[2] }
        VectorPath(
            pathData = addPathNodes(attrs["d"]),
            pathFillType = if (attrs["fill-rule"] == "evenodd") PathFillType.EvenOdd else PathFillType.NonZero,
            fill = SolidColor(colour),
            fillAlpha = attrs["fill-opacity"]?.toFloat() ?: 1f,
            strokeLineWidth = 1f,
            strokeLineCap = StrokeCap.Butt,
            strokeLineJoin = StrokeJoin.Bevel,
            strokeLineMiter = 1f,
        )
    }.toList()
    return VectorGroup(children = paths)
}
