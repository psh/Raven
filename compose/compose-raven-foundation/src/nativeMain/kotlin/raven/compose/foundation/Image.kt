package raven.compose.foundation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import raven.cinterop.RStretch
import raven.cinterop.R_FALSE
import raven.cinterop.R_ROLE_IMAGE
import raven.cinterop.R_ROLE_NONE
import raven.cinterop.R_STRETCH_COVER
import raven.cinterop.R_STRETCH_FILL
import raven.cinterop.R_STRETCH_FIT
import raven.cinterop.R_STRETCH_NONE
import raven.cinterop.R_TRUE
import raven.cinterop.R_WIDGET_IMAGE
import raven.cinterop.Rid
import raven.cinterop.Rimage_get_frame
import raven.cinterop.Rimage_get_frame_count
import raven.cinterop.Rimage_is_playing
import raven.cinterop.Rimage_pause
import raven.cinterop.Rimage_play
import raven.cinterop.Rimage_set_corner_radius
import raven.cinterop.Rimage_set_frame
import raven.cinterop.Rimage_set_loop_count
import raven.cinterop.Rimage_stop
import raven.cinterop.Rimage_set_region
import raven.cinterop.Rimage_set_stretch
import raven.cinterop.Rimage_set_texture
import raven.cinterop.Rimage_set_tint_color
import raven.cinterop.Rimage_set_tint_text
import raven.cinterop.Rwidget_set_accessible_name
import raven.cinterop.Rwidget_set_accessible_role
import raven.compose.ui.Modifier
import raven.compose.ui.Property
import raven.compose.ui.RavenWidget
import raven.compose.ui.ImageFinished
import raven.compose.ui.WidgetDescriptor
import raven.compose.ui.WidgetFollower
import raven.compose.ui.bind
import raven.compose.ui.bindRegistered
import raven.compose.ui.clipShape
import raven.compose.ui.graphics.Color
import raven.compose.ui.graphics.applyShapeCorners
import raven.compose.ui.graphics.ColorFilter
import raven.compose.ui.graphics.ImageBitmap
import raven.compose.ui.graphics.RectangleShape
import raven.compose.ui.graphics.RoundedCornerShape
import raven.compose.ui.graphics.Shape
import raven.compose.ui.graphics.isSpecified
import raven.compose.ui.graphics.painter.BitmapPainter
import raven.compose.ui.graphics.painter.Painter
import raven.compose.ui.graphics.painter.TextureRegion
import raven.compose.ui.layout.ContentScale
import raven.compose.ui.layoutWarningSink

private val ImageWidget = WidgetDescriptor("Image", R_WIDGET_IMAGE, role = R_ROLE_IMAGE)

/** The texture and the part of it shown; a bitmap's widgets are redrawn by its update. */
private val ImagePainter = Property<Painter> { widget, painter ->
    imageCalls.setTexture(widget, painter.texture, painter.region)
    painter.addViewer(widget)
}

private val ImageContentScale = Property<ContentScale> { widget, scale ->
    imageCalls.setStretch(
        widget,
        when (scale) {
            ContentScale.Fit -> R_STRETCH_FIT
            ContentScale.Crop -> R_STRETCH_COVER
            ContentScale.FillBounds -> R_STRETCH_FILL
            ContentScale.None -> R_STRETCH_NONE
        },
    )
}

/** null is what the file says (-1), 0 for ever. */
private val ImageLoops = Property<Int?> { widget, loops -> Rimage_set_loop_count(widget, loops ?: -1) }

private val ImageColorFilter = Property<ColorFilter?> { widget, filter -> imageCalls.setTint(widget, filter) }

/** A described image is an image to assistive technology; one without a description is decoration. */
private val ImageDescription = Property<String?> { widget, description ->
    Rwidget_set_accessible_role(widget, if (description != null) R_ROLE_IMAGE else R_ROLE_NONE)
    Rwidget_set_accessible_name(widget, description)
}

/** The corners of `Modifier.clip`'s shape. Raven has one radius, so different corners use `topStart`, with a warning. */
private val ImageCorners = Property<Shape?> { widget, shape ->
    if (shape is RoundedCornerShape && setOf(shape.topStart, shape.topEnd, shape.bottomEnd, shape.bottomStart).size > 1) {
        layoutWarningSink("Image: Raven rounds every corner alike, so the shape's topStart ${shape.topStart} is used for all four")
    }
    applyShapeCorners(widget, shape ?: RectangleShape) { r -> imageCalls.setCornerRadius(widget, r[0]) }
}

/**
 * Shows [painter], fitted in the widget by [contentScale], drawn in [colorFilter]'s colour when
 * there is one. A vector of one colour is drawn in that colour, or wholly in the filter's. Without a size of its own, the widget is as large as the image, a pixel a logical
 * unit. [contentDescription] names the image for assistive technology; null makes it decoration.
 * `Modifier.clip(RoundedCornerShape(r))` rounds its corners.
 *
 * An animated GIF or APNG plays as soon as it is shown, [animationLoops] times (null: as many as
 * the file says, 0: for ever), unless the app turned animations off; [animationState] plays,
 * pauses and seeks it, and [onAnimationFinished] is called when it stops after its last play.
 */
@Composable
public fun Image(
    painter: Painter,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
    colorFilter: ColorFilter? = null,
    animationState: AnimatedImageState? = null,
    animationLoops: Int? = null,
    onAnimationFinished: (() -> Unit)? = null,
) {
    require(animationLoops == null || animationLoops >= 0) { "animationLoops is null, 0 (for ever) or a count, not $animationLoops" }
    val corners = modifier.clipShape()
    RavenWidget(ImageWidget, modifier, {
        bind(animationState)
        bind(animationLoops, ImageLoops)
        bindRegistered(onAnimationFinished, ImageFinished)
        bind(painter, ImagePainter)
        bind(contentScale, ImageContentScale)
        // A vector of one colour is its mask: drawn in its colour, unless a filter replaces it.
        bind(colorFilter ?: painter.intrinsicTint.takeIf { it.isSpecified }?.let { ColorFilter.tint(it) }, ImageColorFilter)
        bind(contentDescription, ImageDescription)
        bind(corners, ImageCorners)
    })
}

/**
 * Plays, pauses and seeks an [Image]'s animated GIF or APNG, and follows it: [frame], [frameCount]
 * and [isPlaying], read once a frame. Commands on a state no image shows do nothing.
 */
@Stable
public class AnimatedImageState internal constructor() : WidgetFollower {
    private var image: Rid? = null

    /** The frame shown, from 0. */
    public var frame: Int by mutableStateOf(0)
        private set

    /** The frames of the animation: 1 for a still image, 0 before the image is decoded. */
    public var frameCount: Int by mutableStateOf(0)
        private set

    /** Whether the animation plays. */
    public var isPlaying: Boolean by mutableStateOf(false)
        private set

    /** Plays from the frame shown, from the first again when it had finished. */
    public fun play(): Unit = command(::Rimage_play)

    /** Stops on the frame shown. */
    public fun pause(): Unit = command(::Rimage_pause)

    /** Stops and shows the first frame. */
    public fun stop(): Unit = command(::Rimage_stop)

    /** Shows [frame] (from 0), playing on from it when it plays. */
    public fun showFrame(frame: Int): Unit = command { Rimage_set_frame(it, frame) }

    private inline fun command(action: (Rid) -> Unit) {
        val widget = image ?: return
        action(widget)
        follow(widget)
    }

    override fun attach(widget: Rid) {
        image = widget
        follow(widget)
    }

    override fun follow(widget: Rid) {
        val shown = Rimage_get_frame(widget)
        if (shown != frame) frame = shown
        val count = Rimage_get_frame_count(widget)
        if (count != frameCount) frameCount = count
        val playing = Rimage_is_playing(widget) == R_TRUE
        if (playing != isPlaying) isPlaying = playing
    }

    override fun detach(widget: Rid) {
        if (image == widget) image = null
    }
}

/** An [AnimatedImageState] remembered across recompositions, for an [Image]. */
@Composable
public fun rememberAnimatedImageState(): AnimatedImageState = remember { AnimatedImageState() }

/** Shows the whole of [bitmap], as [Image] with a [BitmapPainter]. */
@Composable
public fun Image(
    bitmap: ImageBitmap,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
    colorFilter: ColorFilter? = null,
) {
    val painter = remember(bitmap) { BitmapPainter(bitmap) }
    Image(painter, contentDescription, modifier, contentScale, colorFilter)
}

/** The Image widget's calls. Raven has no getters for them, so the tests replace [imageCalls] to see them. */
internal open class ImageCalls {
    open fun setTexture(image: Rid, texture: Rid, region: TextureRegion) {
        Rimage_set_texture(image, texture)
        Rimage_set_region(image, region.minU, region.minV, region.maxU, region.maxV)
    }

    open fun setStretch(image: Rid, stretch: RStretch) = Rimage_set_stretch(image, stretch)

    /** No filter is white, which leaves the image as it is. */
    open fun setTint(image: Rid, filter: ColorFilter?) {
        val color = filter?.color ?: Color.White
        Rimage_set_tint_text(image, if (filter != null && !color.isSpecified) R_TRUE else R_FALSE)
        if (color.isSpecified) Rimage_set_tint_color(image, color.red, color.green, color.blue, color.alpha) else Rimage_set_tint_color(image, 1f, 1f, 1f, 1f)
    }

    open fun setCornerRadius(image: Rid, radius: Float) = Rimage_set_corner_radius(image, radius)
}

internal var imageCalls: ImageCalls = ImageCalls()

/**
 * [imageVector] in its own colours, as Compose's: at its default size unless [modifier] gives
 * another, fitted by [contentScale], in [colorFilter]'s colour when there is one. Raven draws the
 * vector again at each size and density, so it stays sharp.
 */
@Composable
public fun Image(
    imageVector: raven.compose.ui.graphics.vector.ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
    colorFilter: ColorFilter? = null,
) {
    val painter = raven.compose.ui.graphics.vector.rememberVectorPainter(imageVector)
    Image(painter, contentDescription, modifier, contentScale, colorFilter)
}
